package com.teach.teach.security;

import com.teach.teach.utils.TokenBlacklistUtil;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jodd.util.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;


import java.io.IOException;

@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;
    private final TokenBlacklistUtil tokenBlacklistUtil;

    public JwtAuthenticationFilter(JwtUtils jwtUtils,
                                   UserDetailsService userDetailsService,
                                   TokenBlacklistUtil tokenBlacklistUtil) {
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
        this.tokenBlacklistUtil = tokenBlacklistUtil;
    }
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            //1：从 header 中提取 token
            String token = extractTokenFromRequest(request);

            if (StringUtils.hasText(token)) {
                //2：检查 token 是否在黑名单中（关键！）
                if (tokenBlacklistUtil.isTokenBlacklisted(token)) {
                    log.warn("用户尝试使用已注销的 token");
                    // token 已被注销，不设置认证信息
                    // 后续的权限检查将因为缺少认证信息而拒绝访问
                    filterChain.doFilter(request, response);
                    return;
                }

                // 3：验证 token 有效性
                if (jwtUtils.validateToken(token)) {
                    // 4：提取用户信息
                    String username = jwtUtils.getUsernameFromToken(token);

                    if (StringUtils.hasText(username) && SecurityContextHolder.getContext().getAuthentication() == null) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                        // 5：创建认证令牌
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        userDetails, null, userDetails.getAuthorities());
                        authentication.setDetails(
                                new WebAuthenticationDetailsSource().buildDetails(request));

                        // 6：设置认证信息
                        SecurityContextHolder.getContext().setAuthentication(authentication);

                        log.debug("用户 {} 认证成功", username);
                    }
                } else {
                    log.warn("Token 验证失败");
                    // token 无效，不设置认证信息
                }
            }
        } catch (Exception e) {
            log.error("JWT 认证过滤器发生异常: {}", e.getMessage(), e);
            // 异常不影响过滤链继续执行
        }

        // 继续过滤链
        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // 异步 dispatch（SseEmitter 完成时 Tomcat 的内部 dispatch）不携带 JWT，需要跳过
        return request.getDispatcherType() == DispatcherType.ASYNC;
    }

    /**
     * 从请求中提取 JWT token
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        try {
            String bearerToken = request.getHeader("Authorization");
            if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer ")) {
                return bearerToken.substring(7);
            }
        } catch (Exception e) {
            log.debug("提取 token 时出错: {}", e.getMessage());
        }
        return null;
    }

    public String getJwtFromRequest(HttpServletRequest request){
        String bearerToken = request.getHeader("Authorization");
        if(StringUtils.hasText(bearerToken)&&bearerToken.startsWith("Bearer ")){
            return bearerToken.substring(7);
        }
        return null;
    }
}

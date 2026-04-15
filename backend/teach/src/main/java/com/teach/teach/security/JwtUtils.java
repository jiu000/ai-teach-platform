package com.teach.teach.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;


@Component
@Slf4j
public class JwtUtils {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private Long expiration;

    @Value("${jwt.refresh-expiration:604800000}")
    private Long refreshExpiration;

    private Key key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes());
    }

    /**
     * 生成token
     */

    public String generateToken(String username){
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }



    /**
     * 从Authentication对象中生成Access Token（短期令牌）
     * @param authentication Spring Security认证对象
     * @return Access Token字符串
     */
    public String creatToken(Authentication authentication){
        if(authentication==null||authentication.getPrincipal()==null){
            throw new IllegalArgumentException("Authentication 不能为空");
        }
        String username = authentication.getName();
        return Jwts.builder()
                .setSubject(username)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshExpiration))
                .signWith(key,SignatureAlgorithm.HS256)
                .compact();
    }


    /**
     * 生成Refresh Token（长期令牌）
     * 用于在Access Token过期时重新获取新的Access Token
     * @param authentication Spring Security认证对象
     * @return Refresh Token字符串
     */
    public String createRefreshToken(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new IllegalArgumentException("Authentication 不能为空");
        }
        String username = authentication.getName();
        long refreshExpirationMs = refreshExpiration;

        return Jwts.builder()
                .setSubject(username)
                .claim("token_type", "refresh")  // 标记这是个刷新令牌
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + refreshExpirationMs))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 从token中获取用户名
     */
    public String getUsernameFromToken(String token){
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody()
                .getSubject();
    }
    /**
     * 校验token是否有效
     */
    public boolean validateToken(String token){
        try{
            Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token);
            return true;
        }catch (JwtException|IllegalArgumentException e){
            log.info("token已失效");
            return false;
        }

    }

    /**
     * 获取Access Token的过期时间（毫秒）
     * @return Token过期时间值（毫秒）
     */
    public long getExpiration() {
        return expiration;
    }

    /**
     * 获取Refresh Token的过期时间（毫秒）
     * @return Refresh Token过期时间值（毫秒）
     */
    public long getRefreshExpiration() {
        return refreshExpiration;
    }

    /**
     * 获取token的过期时间
     * @param token
     * @return
     */
    public Long getExpirationTimeInMillis(String token){
        try {
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(key)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            Date expirationDate = claims.getExpiration();
            if (expirationDate == null) {
                log.warn("Token 中不存在过期时间");
                return null;
            }

            long expirationTime = expirationDate.getTime();

            log.debug("Token 过期时间: {}ms", expirationTime);

            return expirationTime;

        } catch (ExpiredJwtException e) {
            // Token 已过期，仍然可以获取过期时间
            long expirationTime = e.getClaims().getExpiration().getTime();
            log.debug("Token 已过期，过期时间: {}ms", expirationTime);
            return expirationTime;

        } catch (JwtException e) {
            log.error("解析 token 过期时间失败: {}", e.getMessage());
            return null;

        } catch (Exception e) {
            log.error("获取 token 过期时间时出错: {}", e.getMessage());
            return null;
        }
    }


    /**
     * 获取 token 的剩余有效期（秒）
     *
     * @param token JWT token
     * @return 剩余有效期（秒），如果已过期返回 0
     */
    public long getRemainingExpirationSeconds(String token) {
        Long expirationTime = getExpirationTimeInMillis(token);
        if (expirationTime == null) {
            return 0;
        }

        long now = System.currentTimeMillis();
        long remainingMillis = expirationTime - now;

        if (remainingMillis <= 0) {
            return 0;
        }

        return remainingMillis / 1000;
    }

}

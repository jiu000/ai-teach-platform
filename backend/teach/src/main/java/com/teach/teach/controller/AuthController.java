package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.dto.*;
import com.teach.teach.dto.UserDTO.UserRegisterDTO;
import com.teach.teach.entity.User;
import com.teach.teach.security.JwtUtils;
import com.teach.teach.service.UserDetailsService;
import com.teach.teach.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@Slf4j
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth",description = "用户认证管理接口")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtils jwtUtils;
    private final UserService userService;

    /**
     * 发送邮箱验证码
     * @param request
     * @return
     */
    @PostMapping("/code/send")
    @Operation(summary = "发送邮箱验证码",description = "支持注册和找回密码业务")
    public R<Void> sendCode(@Valid @RequestBody SendCodeRequestDTO request){
        log.info("请求发送验证码: 邮箱={}, 类型={}", request.email(), request.type());
        userDetailsService.sendVerificationCode(request.email(), request.type());
        return R.success();
    }


    /**
     * 用户注册
     * @param dto
     * @return
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册",description = "使用邮箱验证码完成用户注册")
    public R<Void> register(@Valid @RequestBody UserRegisterDTO dto){
        log.info("用户注册请求: 用户名={}, 邮箱={}", dto.username(), dto.email());
        userDetailsService.register(dto);
        return R.success();
    }

    /**
     * 用户登陆
     */
    @PostMapping("login")
    @Operation(summary = "用户登陆",description = "验证用户名密码并返回jwt令牌")
    public R<TokenResponseDTO> login(@Valid @RequestBody LoginRequestDTO dto){
        log.info("用户登陆请求：用户名{}",dto.username());
        //1.检查用户状态
        userDetailsService.checkAccountStatus(dto.username());

        // 2. 提交认证（AuthenticationManager 会调用 UserDetailsService.loadUserByUsername）
        UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(dto.username(), dto.password());

        try{
            Authentication authentication = authenticationManager.authenticate(authenticationToken);
            SecurityContextHolder.getContext().setAuthentication(authentication);
            //3.生成令牌
            String accessToken = jwtUtils.creatToken(authentication);
            String refreshToken = jwtUtils.createRefreshToken(authentication);
            long expiresIn = jwtUtils.getExpiration();

            //4.重置登陆失败记录
            userDetailsService.resetLoginFailures(dto.username());

            User user = userService.getUserFromCacheOrDb(dto.username());
            user.setLastLoginAt(LocalDateTime.now());
            userService.updateById(user);

            return R.success(TokenResponseDTO.of(accessToken,refreshToken,expiresIn));

        }catch (Exception e){
            userDetailsService.recordLoginFailure(dto.username());
            throw e;
        }
    }

    @PostMapping("/reset-password")
    @Operation(summary = "找回密码",description = "验证邮箱验证码找回密码")
    public R<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO dto){
        log.info("用户找回密码请求：邮箱为{}",dto.email());
        userDetailsService.resetPassword(dto.email(), dto.verificationCode(), dto.newPassword(), dto.confirmPassword());
        return R.success();
    }
}

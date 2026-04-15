# 用户认证控制器 (AuthController) 与安全体系集成开发指南

## 1. 文档概述

本指南旨在为 AI 教学平台的认证模块提供详尽的开发方案。认证模块是系统的安全基石，不仅负责用户的登录与注册，还深度集成了验证码防刷、JWT 令牌签发、异步邮件发送以及 Spring Security 6.x 的最新安全特性。

---

## 2. 核心技术栈说明

*   **Spring Security 6.2+**: 采用 Lambda 风格配置，移除过时的 `WebSecurityConfigurerAdapter`。
*   **JWT (jjwt 0.11.5)**: 无状态令牌机制。
*   **Redis**: 存储验证码、登录失败计数、Token 黑名单。
*   **RabbitMQ**: 解耦邮件发送任务，提高系统响应速度。
*   **Jakarta Validation**: 声明式参数校验。

---

## 3. 认证 DTO 定义 (Record 格式)

为了保持代码的简洁性和不可变性，我们全面采用 Java 17 的 `record` 关键字。

### 3.1 登录请求对象 (LoginRequestDTO)

```java
package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/**
 * 用户登录请求对象
 */
@Schema(description = "用户登录请求对象")
public record LoginRequestDTO(
    @Schema(description = "用户名", example = "zhangsan", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "用户名不能为空")
    String username,

    @Schema(description = "密码", example = "Admin@123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "密码不能为空")
    String password,

    @Schema(description = "是否保持登录（长效Token）", example = "false")
    boolean rememberMe
) {}
```

### 3.2 令牌响应对象 (TokenResponseDTO)

```java
package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 认证成功后的令牌响应对象
 */
@Schema(description = "认证令牌响应对象")
public record TokenResponseDTO(
    @Schema(description = "访问令牌")
    String accessToken,

    @Schema(description = "刷新令牌")
    String refreshToken,

    @Schema(description = "令牌类型")
    String tokenType,

    @Schema(description = "过期时间（秒）")
    long expiresIn
) {
    public static TokenResponseDTO of(String accessToken, String refreshToken, long expiresIn) {
        return new TokenResponseDTO(accessToken, refreshToken, "Bearer", expiresIn);
    }
}
```

### 3.3 验证码发送请求 (SendCodeRequestDTO)

```java
package com.teach.teach.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 验证码发送请求对象
 */
@Schema(description = "验证码发送请求对象")
public record SendCodeRequestDTO(
    @Schema(description = "邮箱地址", example = "user@example.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank(message = "邮箱不能为空")
    @Email(message = "邮箱格式不正确")
    String email,

    @Schema(description = "业务类型", example = "REGISTRATION", allowableValues = {"REGISTRATION", "FORGOT_PASSWORD"})
    @NotBlank(message = "业务类型不能为空")
    @Pattern(regexp = "^(REGISTRATION|FORGOT_PASSWORD)$", message = "无效的业务类型")
    String type
) {}
```

---

## 4. 认证控制器实现 (AuthController)

`AuthController` 是系统的入口，负责协调 `AuthenticationManager` 和 `UserDetailsService`。

```java
package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.dto.*;
import com.teach.teach.dto.UserDTO.UserRegisterDTO;
import com.teach.teach.security.JwtUtils;
import com.teach.teach.service.UserDetailsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * 用户认证接口
 */
@Slf4j
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "用户认证管理接口")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserDetailsService userDetailsService;
    private final JwtUtils jwtUtils;

    /**
     * 发送邮箱验证码
     */
    @PostMapping("/code/send")
    @Operation(summary = "发送邮箱验证码", description = "支持注册和找回密码业务")
    public R<Void> sendCode(@Valid @RequestBody SendCodeRequestDTO request) {
        log.info("请求发送验证码: 邮箱={}, 类型={}", request.email(), request.type());
        userDetailsService.sendVerificationCode(request.email(), request.type());
        return R.success();
    }

    /**
     * 用户注册
     */
    @PostMapping("/register")
    @Operation(summary = "用户注册", description = "使用邮箱验证码完成账号注册")
    public R<Void> register(@Valid @RequestBody UserRegisterDTO dto) {
        log.info("用户注册请求: 用户名={}, 邮箱={}", dto.username(), dto.email());
        userDetailsService.register(dto);
        return R.success();
    }

    /**
     * 用户登录
     */
    @PostMapping("/login")
    @Operation(summary = "用户登录", description = "验证用户名密码并返回 JWT 令牌")
    public R<TokenResponseDTO> login(@Valid @RequestBody LoginRequestDTO request) {
        log.info("用户登录请求: 用户名={}", request.username());

        // 1. 账号状态预检查 (锁定/禁用)
        userDetailsService.checkAccountStatus(request.username());

        // 2. 提交认证（AuthenticationManager 会调用 UserDetailsService.loadUserByUsername）
        UsernamePasswordAuthenticationToken authenticationToken =
                new UsernamePasswordAuthenticationToken(request.username(), request.password());

        try {
            Authentication authentication = authenticationManager.authenticate(authenticationToken);
            SecurityContextHolder.getContext().setAuthentication(authentication);

            // 3. 生成令牌
            String accessToken = jwtUtils.createToken(authentication);
            String refreshToken = jwtUtils.createRefreshToken(authentication);
            long expiresIn = jwtUtils.getExpiration();

            // 4. 重置登录失败记录
            userDetailsService.resetLoginFailures(request.username());

            return R.success(TokenResponseDTO.of(accessToken, refreshToken, expiresIn));
        } catch (Exception e) {
            // 登录失败处理，记录次数
            userDetailsService.recordLoginFailure(request.username());
            throw e;
        }
    }

    /**
     * 找回密码/重置密码
     */
    @PostMapping("/reset-password")
    @Operation(summary = "找回密码", description = "验证邮箱验证码并重置密码")
    public R<Void> resetPassword(@Valid @RequestBody ResetPasswordDTO dto) {
        userDetailsService.resetPassword(dto.email(), dto.code(), dto.newPassword());
        return R.success();
    }

    /**
     * 刷新令牌
     */
    @PostMapping("/refresh")
    @Operation(summary = "刷新令牌", description = "使用 RefreshToken 获取新的 AccessToken")
    public R<TokenResponseDTO> refreshToken(@RequestParam String refreshToken) {
        if (!jwtUtils.validateRefreshToken(refreshToken)) {
            return R.error(2001, "刷新令牌已失效");
        }
        String username = jwtUtils.getUsernameFromToken(refreshToken);
        // 此处逻辑需根据具体业务补充
        return R.success();
    }
}
```

---

## 5. 安全过滤链配置 (SecurityConfig)

这是串联所有组件的核心配置文件。

```java
package com.teach.teach.config;

import com.teach.teach.security.JwtAuthenticationFilter;
import com.teach.teach.service.UserDetailsService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Security 配置
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final UserDetailsService userDetailsService;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider();
        authProvider.setUserDetailsService(userDetailsService);
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 禁用 CSRF（无状态 API 不需要）
            .csrf(AbstractHttpConfigurer::disable)
            // 禁用 HTTP Basic 和 Form Login
            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            // 设置会话管理为无状态
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            // 路径授权规则
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/**").permitAll()           // 认证接口全部放行
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**").permitAll() // Swagger 文档放行
                .anyRequest().authenticated()                          // 其它请求需认证
            )
            // 添加 JWT 过滤器
            .authenticationProvider(authenticationProvider())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
```

---

## 6. 异步邮件消费者 (EmailConsumer) 实现

基于 RabbitMQ 的异步处理，确保注册接口的高可用。

```java
package com.teach.teach.mq;

import com.teach.teach.config.RabbitMqConfig;
import com.teach.teach.dto.EmailMsgDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * 邮件消息消费者
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailConsumer {

    private final JavaMailSender mailSender;

    @RabbitListener(queues = RabbitMqConfig.EMAIL_QUEUE)
    public void handleEmailSend(EmailMsgDTO message) {
        log.info("收到邮件发送任务: To={}, Type={}", message.to(), message.type());
        
        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setFrom("no-reply@aiteach.com");
            mailMessage.setTo(message.to());
            mailMessage.setSubject(message.subject());
            
            // 根据不同业务类型构造内容
            String content = buildContent(message);
            mailMessage.setText(content);

            mailSender.send(mailMessage);
            log.info("邮件发送成功: {}", message.to());
        } catch (Exception e) {
            log.error("邮件发送失败: {}", e.getMessage(), e);
            // 此处可引入死信队列或重试机制
        }
    }

    private String buildContent(EmailMsgDTO msg) {
        if ("REGISTRATION".equals(msg.type())) {
            return String.format("【AI教学平台】您正在进行注册，验证码为：%s，5分钟内有效。", msg.content());
        } else if ("FORGOT_PASSWORD".equals(msg.type())) {
            return String.format("【AI教学平台】您正在找回密码，验证码为：%s，请尽快操作。", msg.content());
        }
        return msg.content();
    }
}
```

---

## 7. 异常处理联动说明

得益于之前配置的 `GlobalExceptionHandler`，在 `AuthController` 中发生的认证失败或业务异常将自动转换为标准响应：

1.  **用户名不存在**：`UserDetailsService` 抛出 `UsernameNotFoundException` -> 拦截并返回 `1007` (账号不存在)。
2.  **账号锁定**：`checkAccountStatus` 抛出 `BusinessException(RC.USER_ACCOUNT_LOCKED)` -> 返回 `1006`。
3.  **密码错误**：`authenticationManager.authenticate` 抛出 `BadCredentialsException` -> 拦截并返回 `1003` (用户名或密码错误)。
4.  **验证码过期**：`userDetailsService.register` 校验失败 -> 返回 `400` 参数错误及具体消息。

---

## 8. 开发自测 CheckList

*   [ ] **验证码防刷**：连续请求发送验证码，是否触发了 60s 的频率限制？
*   [ ] **唯一性校验**：使用已注册的邮箱进行注册，是否返回“账号已存在”？
*   [ ] **登录保护**：连续输错 5 次密码，Redis 中是否出现了 `auth:lock:{username}` 键？再次登录是否提示锁定？
*   [ ] **JWT 解析**：登录获取 Token 后，访问受保护接口（如 `/api/user/me`），`SecurityContext` 是否能正确获取用户信息？
*   [ ] **异步链路**：MQ 消费者挂掉时，注册接口是否依然能正常响应（虽然邮件发不出，但接口不应超时）？

---

## 9. 扩展建议：安全审计

随着系统的发展，建议在 `AuthController` 的登录逻辑中引入 `OperationLogService`，记录每一次登录的 IP 地址、设备信息和成功与否。这对于后续排查异地登录告警、批量爆破等安全事件至关重要。

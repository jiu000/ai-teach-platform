package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.ChangePasswordDTO;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.security.JwtUtils;
import com.teach.teach.service.UserService;
import com.teach.teach.utils.PermissionCheckUtil;
import com.teach.teach.utils.TokenBlacklistUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.teach.teach.dto.UserDTO.UserQueryDTO;

@RestController
@Slf4j
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User", description = "用户账户管理接口")
public class UserController {

    private final UserService userService;
    private final PermissionCheckUtil permissionCheckUtil;
    private final TokenBlacklistUtil tokenBlacklistUtil;
    private final JwtUtils jwtUtils;

    private static final String LOG_PREFIX = "[UserController]";

    /**
     * 分页获取用户列表（仅管理员）
     */
    @PostMapping("/page")
    @Operation(summary = "分页获取用户列表", description = "仅管理员可调用")
    public R<Page<UserInfoDTO>> getUserPage(@RequestBody UserQueryDTO queryDTO) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        
        // 简单权限检查：必须是管理员或超级管理员
        UserInfoDTO currentUser = userService.getUserInfo(username);
        if (currentUser.userType() != UserType.ADMIN && currentUser.userType() != UserType.SUPER_ADMIN) {
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        return R.success(userService.getPage(queryDTO));
    }


    /**
     * 获取当前登陆用户信息
     */

    @GetMapping("/info")
    @Operation(summary = "获取当前登陆用户信息", description = "返回当前认证用户的详细信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "成功获取用户信息",
                    content = @Content(schema = @Schema(implementation = UserInfoDTO.class))),
            @ApiResponse(responseCode = "401", description = "未认证或 Token 已过期"),
            @ApiResponse(responseCode = "404", description = "用户不存在")
    })
    public R<UserInfoDTO>getCurrentUser(){
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String username = authentication.getName();
        log.info("{}获取用户信息请求，用户名: {}", LOG_PREFIX, username);
        UserInfoDTO userInfo = userService.getUserInfo(username);
        log.info("{}用户 {} 信息获取成功", LOG_PREFIX, username);
        return R.success(userInfo);
    }

    /**
     * 根据用户 ID 获取用户信息
     * 仅允许获取自己或被授权获取他人信息（管理员）
     *
     * @param userId 用户ID
     * @return 用户信息 DTO
     */
    @GetMapping("/{userId}")
    @Operation(summary = "获取指定用户信息", description = "根据用户ID获取用户详细信息，需要权限检查")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "成功获取用户信息"),
            @ApiResponse(responseCode = "403", description = "无权限访问"),
            @ApiResponse(responseCode = "404", description = "用户不存在")
    })
    public R<UserInfoDTO> getUserById(
            @Parameter(description = "用户ID", required = true, example = "1")
            @PathVariable Long userId) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();

        log.info("{}用户 {} 查询用户ID为 {} 的信息", LOG_PREFIX, currentUsername, userId);

        // 权限检查：只能查看自己或被授权的用户
        if (!canViewUser(userId, currentUsername)) {
            log.warn("{}用户 {} 无权查看用户ID为 {} 的信息", LOG_PREFIX, currentUsername, userId);
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        UserInfoDTO userInfo = userService.getUserInfoById(userId);
        return R.success(userInfo);
    }

    /***
     * 修改用户的信息
     * @param dto
     * @return
     */
    @PostMapping("/update")
    @Operation(summary = "修改用户信息", description = "修改用户的非敏感信息")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "成功修改用户信息"),
            @ApiResponse(responseCode = "400", description = "参数验证失败"),
            @ApiResponse(responseCode = "403", description = "无权修改他人信息"),
            @ApiResponse(responseCode = "404", description = "用户不存在")
    })
    public R<Void> UpdateUserInfo(@Valid @RequestBody UserUpdateDTO dto){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();
        log.info("{}用户 {} 请求修改用户ID为 {} 的信息", LOG_PREFIX, currentUsername, dto.id());

        if(!canModifyUser(dto.id(), currentUsername)){
            log.warn("{}用户 {} 无权修改用户ID为 {} 的信息", LOG_PREFIX, currentUsername, dto.id());
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
        userService.updateUserInfo(dto);
        log.info("{}用户 {} 信息更新成功", LOG_PREFIX, currentUsername);
        return R.success();
    }

    @PostMapping("/change-password")
    @Operation(summary = "修改密码", description = "通过验证旧密码并修改为新密码")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "密码修改成功"),
            @ApiResponse(responseCode = "400", description = "参数验证失败或密码格式不正确"),
            @ApiResponse(responseCode = "401", description = "旧密码错误"),
            @ApiResponse(responseCode = "404", description = "用户不存在")
    })
    public R<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        log.info("{}用户 {} 请求修改密码", LOG_PREFIX, username);
        userService.changePassword(username,dto);

        log.info("{}用户 {} 密码修改成功，已清除登录令牌", LOG_PREFIX, username);
        return R.success();
    }

    /**
     * 用户登出
     * @param request
     * @return
     */
    @PostMapping("/logout")
    @Operation(summary = "用户登出",description = "清除登陆状态和令牌")
    @ApiResponse(responseCode = "200",description = "成功登出")
    public R<Void> logout(HttpServletRequest request){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        String ipAddress = getClientIpAddress(request);
        log.info("{}用户 {} 执行登出操作，IP: {}", LOG_PREFIX, username, ipAddress);
        try {
            // 1：提取 token
            String token = extractTokenFromRequest(request);

            if (token != null && !token.isEmpty()) {
                //  2：获取 token 过期时间
                Long expirationTime = jwtUtils.getExpirationTimeInMillis(token);

                // 3：将 token 加入黑名单（关键！）
                if (expirationTime != null) {
                    tokenBlacklistUtil.addToBlacklist(token, expirationTime);
                    log.info("{}用户 {} 的 Access Token 已加入黑名单",
                            LOG_PREFIX, username);
                }
            }

            // ✅ 步骤 4：清除 Refresh Token
            userService.clearRefreshTokenFromRedis(username);
            log.debug("{}用户 {} 的 Refresh Token 已清除", LOG_PREFIX, username);

            // ✅ 步骤 5：清除本地认证上下文
            SecurityContextHolder.clearContext();
            log.debug("{}用户 {} 的认证上下文已清除", LOG_PREFIX, username);

            log.info("{}用户 {} 已完整登出", LOG_PREFIX, username);
            return R.success();

        } catch (Exception e) {
            log.error("{}用户 {} 登出时发生异常: {}", LOG_PREFIX, username, e.getMessage(), e);
            // 登出失败不影响整个流程，仍然返回成功
            // 防止异常导致登出接口返回 500 错误
            return R.success();
        }
    }

    /**
     * 检查用户名是否存在
     * @param username
     * @return
     */
    @GetMapping("/check-username")
    @Operation(summary = "检查用户名是否存在",description = "用于前端实时验证用户名是否一致")
    public R<Boolean> checkUsernameExists(
            @Parameter(name = "username",description = "要检查的用户名",required = true,example = "zhangsan")
            @RequestParam(value = "username") String username){
        log.debug("{}检查用户名 {} 是否存在", LOG_PREFIX, username);
        boolean exists = userService.usernameExists(username);
        return R.success(exists);
    }

    @GetMapping("/check-email")
    @Operation(summary = "检查邮箱是否存在",description = "用于前端实时验证邮箱唯一性")
    public R<Boolean> checkEmailExists(
            @Parameter(name = "email",description = "要检查的邮箱",required = true,example = "123456@example.com")
            @RequestParam(value = "email")String email
    ){
        log.debug("{}检查邮箱 {} 是否存在", LOG_PREFIX, email);
        boolean exists = userService.emailExists(email);
        return R.success(exists);
    }

    /**
     * 删除用户
     */
    @DeleteMapping("/{userId}")
    @Operation(summary = "删除用户",description = "管理员删除用户")
    public R<Void> deleteUser(
            @PathVariable Long userId
    ) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();
        Long operatorId = userService.getUserInfo(currentUsername).id();
        try {
            log.info("{}用户 {} 请求删除用户 {}", LOG_PREFIX, currentUsername, userId);
            userService.deleteUserWithPermissionCheck(userId, operatorId);
            log.info("{}用户 {} 成功删除用户 {}", LOG_PREFIX, currentUsername, userId);
            return R.success();
        } catch (BusinessException e) {
            log.warn("{}用户删除失败: {}", LOG_PREFIX, e.getMessage());
            return R.error(e.getCode(), e.getMessage());
        }catch (Exception e){
            log.error("{}删除用户异常: {}", LOG_PREFIX, e.getMessage(), e);
            return R.error(RC.SYSTEM_ERROR.getCode(), "删除用户失败");
        }
    }

    /**
     * 禁用用户
     */
    @PostMapping("/{userId}/disable")
    @Operation(summary = "禁用用户",description = "禁用用户账号")
    public R<Void> disableUser(
            @PathVariable Long userId,
            @RequestBody(required = false) DisableUserRequest request
    ){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();
        Long operatorId = userService.getUserInfo(currentUsername).id();
        try{
            String reason = request!=null?request.reason:"管理员禁用";
            log.info("{}用户 {} 请求禁用用户 {}, 原因: {}", LOG_PREFIX, currentUsername, userId, reason);
            userService.disableUserWithPermissionCheck(userId,operatorId,reason);
            log.info("{}用户 {} 成功禁用用户 {}", LOG_PREFIX, currentUsername, userId);
            return R.success();
        } catch (BusinessException e) {
            log.warn("{}用户禁用失败: {}", LOG_PREFIX, e.getMessage());
            return R.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("{}禁用用户异常: {}", LOG_PREFIX, e.getMessage(), e);
            return R.error(RC.SYSTEM_ERROR.getCode(), "禁用用户失败");
        }
    }

    /**
     * 启用用户
     * @param userId
     * @return
     */
    @PostMapping("/{userId}/enable")
    @Operation(summary = "启用用户", description = "启用已禁用的用户账户")
    public R<Void> enableUser(
            @PathVariable Long userId) {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();
        Long operatorId = userService.getUserInfo(currentUsername).id();

        try {
            log.info("{}用户 {} 请求启用用户 {}", LOG_PREFIX, currentUsername, userId);
            userService.enableUserWithPermissionCheck(userId, operatorId);
            log.info("{}用户 {} 成功启用用户 {}", LOG_PREFIX, currentUsername, userId);
            return R.success();
        } catch (BusinessException e) {
            log.warn("{}用户启用失败: {}", LOG_PREFIX, e.getMessage());
            return R.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("{}启用用户异常: {}", LOG_PREFIX, e.getMessage(), e);
            return R.error(RC.SYSTEM_ERROR.getCode(), "启用用户失败");
        }
    }

    @PostMapping("/{userId}/set-type")
    @Operation(summary = "设定用户职位",description = "修改用户的职位类型{user_type}")
    public R<Void> setUserType(@PathVariable Long userId,
                               @Valid @RequestBody SetUserTypeRequest request){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();
        Long operatorId = userService.getUserInfo(currentUsername).id();
        try{
            log.info("{}用户 {} 请求设定用户 {} 的职位为: {}", LOG_PREFIX, currentUsername, userId, request.userType);
            userService.setUserTypeWithPermissionCheck(userId,request.userType,operatorId);
            log.info("{}用户 {} 成功设定用户 {} 的职位", LOG_PREFIX, currentUsername, userId);
            return R.success();
        } catch (BusinessException e) {
            log.warn("{}设定用户职位失败: {}", LOG_PREFIX, e.getMessage());
            return R.error(e.getCode(), e.getMessage());
        } catch (Exception e) {
            log.error("{}设定用户职位异常: {}", LOG_PREFIX, e.getMessage(), e);
            return R.error(RC.SYSTEM_ERROR.getCode(), "设定用户职位失败");
        }
    }




    /*----------辅助方法------------------*/

    @Data
    public static class DisableUserRequest{
        /**
         * 禁用原因
         */
        private String reason;
    }

    @Data
    public static class SetUserTypeRequest{
        /**
         * 新的用户类型
         */
        @NotNull(message = "用户类型不能为空")
        private UserType userType;
    }

    /**
     *
     * @param userId
     * @param currentUsername
     * @return
     */
    private boolean canViewUser(Long userId, String currentUsername) {
        // 获取当前用户信息
        UserInfoDTO userInfo = userService.getUserInfo(currentUsername);

        // 情况1：查看自己的信息
        if (userId.equals(userInfo.id())) {
            return true;
        }

        // 情况2：调用权限检查工具，根据 RBAC 权限系统进行权限检查
        // 权限检查失败会直接抛出 BusinessException(RC.PERMISSION_DENIED)
        try {
            permissionCheckUtil.checkViewUserPermission(userId);
            return true;
        } catch (BusinessException e) {
            if (e.getCode().equals(RC.PERMISSION_DENIED.getCode())) {
                return false;
            }
            throw e;  // 其他异常继续抛出
        }
    }

    private boolean canModifyUser(Long userId, String currentUsername) {
        // 获取当前用户信息
        UserInfoDTO userInfo = userService.getUserInfo(currentUsername);

        // 情况1：修改自己的信息
        if (userId.equals(userInfo.id())) {
            return true;
        }

        // 情况2：调用权限检查工具，根据 RBAC 权限系统进行权限检查
        // 高权限可以修改低权限用户信息
        try {
            permissionCheckUtil.checkViewUserPermission(userId);
            return true;
        } catch (BusinessException e) {
            if (e.getCode().equals(RC.PERMISSION_DENIED.getCode())) {
                return false;
            }
            throw e;  // 其他异常继续抛出
        }
    }


    private String getClientIpAddress(HttpServletRequest request) {
        // 1. 尝试获取 X-Forwarded-For 头（代理链中的原始 IP）
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress != null && !ipAddress.isEmpty()) {
            // 如果包含多个 IP，取第一个（最原始的客户端 IP）
            if (ipAddress.contains(",")) {
                ipAddress = ipAddress.split(",")[0].trim();
            }
            return ipAddress;
        }

        // 2. 尝试获取 Proxy-Client-IP 头
        ipAddress = request.getHeader("Proxy-Client-IP");
        if (ipAddress != null && !ipAddress.isEmpty()) {
            return ipAddress;
        }

        // 3. 尝试获取 WL-Proxy-Client-IP 头（WebLogic）
        ipAddress = request.getHeader("WL-Proxy-Client-IP");
        if (ipAddress != null && !ipAddress.isEmpty()) {
            return ipAddress;
        }

        // 4. 直接获取连接的 IP
        ipAddress = request.getRemoteAddr();

        // 5. 处理 IPv6 本地回环地址
        if ("0:0:0:0:0:0:0:1".equals(ipAddress)) {
            ipAddress = "127.0.0.1";
        }

        return ipAddress;
    }

    /**
     * 从请求中提取 JWT token
     *
     * 处理步骤：
     * 1. 获取 Authorization 请求头
     * 2. 检查是否以 "Bearer " 前缀开头
     * 3. 移除前缀，返回 token
     *
     * @param request HTTP 请求对象
     * @return token 字符串，如果不存在返回 null
     */
    private String extractTokenFromRequest(HttpServletRequest request) {
        try {
            String bearerToken = request.getHeader("Authorization");

            if (bearerToken == null || bearerToken.isEmpty()) {
                log.debug("Authorization 头不存在");
                return null;
            }

            // 检查 Bearer 前缀
            if (!bearerToken.startsWith("Bearer ")) {
                log.warn("Authorization 头格式错误，不以 'Bearer ' 开头");
                return null;
            }

            // 移除 "Bearer " 前缀（长度为 7）
            String token = bearerToken.substring(7);

            log.debug("成功提取 token，长度: {}", token.length());
            return token;

        } catch (Exception e) {
            log.error("提取 token 时出错: {}", e.getMessage());
            return null;
        }
    }

}

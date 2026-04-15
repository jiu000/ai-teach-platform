# UserService 完整实现指南（修正版）

## 📝 修正说明

本文档是对 `UserService完整实现指南.md` 的修正，主要修正内容：

✅ **所有异常处理都改为使用 `BusinessException` + `RC` 错误码**
✅ **遵循全局异常处理规范**
✅ **确保响应格式统一**

---

## 目录
1. [异常处理规范说明](#异常处理规范说明)
2. [修正内容对照表](#修正内容对照表)
3. [修正后的 UserService 接口](#修正后的-userservice-接口)
4. [修正后的 UserServiceImpl 实现](#修正后的-userserviceimpl-实现)
5. [修正后的 UserController](#修正后的-usercontroller)

---

## 异常处理规范说明

### ❌ 规范违反示例（原文档）

```java
// 错误做法
private User getUserByUsername(String username) {
    User user = this.getOne(queryWrapper);
    if (user == null) {
        throw new IllegalArgumentException("用户不存在");  // ❌ 违反规范
    }
    return user;
}
```

### ✅ 规范正确示例（修正版）

```java
// 正确做法
private User getUserByUsername(String username) {
    User user = this.getOne(queryWrapper);
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);  // ✅ 正确
    }
    return user;
}
```

### 为什么要改？

| 方面 | 原做法（违反规范） | 修正做法（遵循规范） |
|:---|:---|:---|
| **异常类型** | IllegalArgumentException（JDK 原生） | BusinessException（自定义业务异常） |
| **错误码** | 无（只有 HTTP 500） | RC.USER_ACCOUNT_NOT_EXIST (1007) |
| **异常处理** | 绕过全局异常处理器 | 由 GlobalExceptionHandler 统一处理 |
| **响应格式** | Spring MVC 默认格式（不统一） | 统一的 R 格式 |
| **前端处理** | 困难（无错误码区分） | 精确（根据错误码） |

---

## 修正内容对照表

### Service 层异常处理修正

| 原代码（违反） | 修正代码（规范） | RC 错误码 |
|:---|:---|:---|
| `throw new IllegalArgumentException("用户不存在")` | `throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST)` | 1007 |
| `throw new IllegalArgumentException("用户已存在")` | `throw new BusinessException(RC.USER_ACCOUNT_ALREADY_EXIST)` | 1008 |
| `throw new IllegalArgumentException("旧密码错误")` | `throw new BusinessException(RC.USER_CREDENTIALS_ERROR)` | 1003 |
| `throw new IllegalArgumentException("密码已过期")` | `throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED)` | 1004 |
| `throw new IllegalArgumentException("账户已被禁用")` | `throw new BusinessException(RC.USER_ACCOUNT_DISABLE)` | 1005 |
| `throw new IllegalArgumentException("账户已被锁定")` | `throw new BusinessException(RC.USER_ACCOUNT_LOCKED)` | 1006 |
| `throw new IllegalArgumentException("两次密码不一致")` | `throw new BusinessException(RC.PARAM_ERROR.getCode(), "两次输入的新密码不一致")` | 400 |
| `throw new IllegalArgumentException("新密码与旧密码相同")` | `throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码不能与旧密码相同")` | 400 |

---

## 修正后的 UserService 接口

```java
package com.teach.teach.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.UserInfoDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import com.teach.teach.dto.ChangePasswordDTO;
import com.teach.teach.entity.User;
import com.teach.teach.exception.BusinessException;

/**
 * 用户信息 Service 接口
 * 职责：封装用户核心业务逻辑（查询、更新、删除等）
 *
 * 异常规范：所有业务异常抛出 BusinessException，不使用 IllegalArgumentException
 *
 * 注意：认证相关操作（如验证码发送、注册等）由 UserDetailsService 负责
 */
public interface UserService extends IService<User> {

    /**
     * 获取用户信息 DTO
     *
     * @param username 用户名
     * @return 用户信息 DTO
     * @throws BusinessException 用户不存在（RC.USER_ACCOUNT_NOT_EXIST）
     */
    UserInfoDTO getUserInfo(String username);

    /**
     * 根据用户ID获取用户信息 DTO
     *
     * @param userId 用户ID
     * @return 用户信息 DTO
     * @throws BusinessException 用户不存在（RC.USER_ACCOUNT_NOT_EXIST）
     */
    UserInfoDTO getUserInfoById(Long userId);

    /**
     * 修改用户信息
     *
     * @param dto 用户更新信息 DTO
     * @throws BusinessException 用户不存在或参数非法
     */
    void updateUserInfo(UserUpdateDTO dto);

    /**
     * 修改密码
     *
     * @param username 用户名
     * @param changePasswordDTO 包含旧密码和新密码的 DTO
     * @throws BusinessException 旧密码错误、新密码不符合要求等业务异常
     */
    void changePassword(String username, ChangePasswordDTO changePasswordDTO);

    /**
     * 记录用户最后登录时间和 IP
     */
    void recordLastLogin(String username, String ipAddress);

    /**
     * 清除用户登录失败计数
     */
    void clearLoginFailureCount(String username);

    /**
     * 检查用户账户状态
     *
     * @throws BusinessException 账户被禁用、被锁定等异常
     */
    void checkUserStatus(String username);

    /**
     * 检查密码是否过期
     */
    boolean isPasswordExpired(String username);

    /**
     * 注销用户账户
     */
    void deactivateUser(String username, Long operatorId);

    /**
     * 根据邮箱获取用户信息
     *
     * @throws BusinessException 用户不存在
     */
    User getUserByEmail(String email);

    /**
     * 检查用户名是否存在
     */
    boolean usernameExists(String username);

    /**
     * 检查邮箱是否存在
     */
    boolean emailExists(String email);

    /**
     * 批量删除用户（逻辑删除）
     */
    void deleteUsersByIds(java.util.List<Long> userIds, Long operatorId);

    /**
     * 清空用户在 Redis 中缓存的 Refresh Token
     */
    void clearRefreshTokenFromRedis(String username);

    /**
     * 从 Redis 中获取用户信息缓存
     */
    User getUserFromCacheOrDb(String username);

}
```

---

## 修正后的 UserServiceImpl 实现

### 核心修改要点

以下仅展示修改的关键方法，其他方法类似修改模式。

#### 1. getUserInfo 方法（修正版）

```java
@Override
public UserInfoDTO getUserInfo(String username) {
    try {
        User user = getUserFromCacheOrDb(username);
        return convertToUserInfoDTO(user);
    } catch (BusinessException e) {
        throw e;  // 业务异常直接抛出
    } catch (Exception e) {
        log.error("获取用户信息异常: {}", e.getMessage());
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

#### 2. getUserInfoById 方法（修正版）

```java
@Override
public UserInfoDTO getUserInfoById(Long userId) {
    User user = this.getById(userId);
    if (user == null || user.getDeletedAt() != null) {
        // ✅ 使用 BusinessException + RC 错误码
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    return convertToUserInfoDTO(user);
}
```

#### 3. getUserByUsername 方法（修正版 - 私有方法）

```java
private User getUserByUsername(String username) {
    LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(User::getUsername, username)
            .isNull(User::getDeletedAt);
    
    User user = this.getOne(queryWrapper);
    if (user == null) {
        // ✅ 修正：使用 BusinessException
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    return user;
}
```

#### 4. changePassword 方法（修正版）

```java
@Override
@Transactional
public void changePassword(String username, ChangePasswordDTO changePasswordDTO) {
    // 1. DTO 自定义验证 - 这里仍可以用 IllegalArgumentException，
    //    因为 DTO 的 validate() 方法会在 Controller 层捕获并转换
    try {
        changePasswordDTO.validate();
    } catch (IllegalArgumentException e) {
        // 参数验证失败 -> 转换为业务异常
        throw new BusinessException(
            RC.PARAM_ERROR.getCode(), 
            e.getMessage()
        );
    }

    // 2. 查询用户
    User user = getUserByUsername(username);  // 已在 getUserByUsername 中处理异常

    // 3. 验证旧密码
    if (!passwordEncoder.matches(changePasswordDTO.oldPassword(), user.getPasswordHash())) {
        log.warn("用户 {} 输入的旧密码不正确", username);
        // ✅ 修正：使用 BusinessException
        throw new BusinessException(RC.USER_CREDENTIALS_ERROR);
    }

    // 4. 更新密码
    String newPasswordHash = passwordEncoder.encode(changePasswordDTO.newPassword());
    user.setPasswordHash(newPasswordHash);
    user.setUpdatedAt(LocalDateTime.now());
    this.updateById(user);

    // 5. 清除缓存和令牌
    clearUserCache(username);
    clearRefreshTokenFromRedis(username);
    
    log.info("用户 {} 密码已修改，已清除相关令牌", username);
}
```

#### 5. checkUserStatus 方法（修正版）

```java
@Override
public void checkUserStatus(String username) {
    User user = getUserByUsername(username);  // 已处理异常
    
    // 检查登录失败次数
    String failureKey = REDIS_LOGIN_FAILURE_PREFIX + username;
    Object failures = redisTemplate.opsForValue().get(failureKey);
    int failureCount = failures == null ? 0 : Integer.parseInt(failures.toString());
    
    if (failureCount >= MAX_LOGIN_FAILURES) {
        log.warn("用户 {} 登录失败次数过多，账户已锁定", username);
        // ✅ 修正：使用 BusinessException + RC
        throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
    }

    // 检查账户状态
    if (user.getStatus() != null) {
        switch (user.getStatus()) {
            case DISABLED:
                // ✅ 修正：使用 BusinessException
                throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
            case LOCKED:
                throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
            case INACTIVE:
                throw new BusinessException(RC.USER_PENDING_REVIEW);
            case ACTIVE:
                break;
            default:
                throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    // 检查密码是否过期
    if (isPasswordExpired(username)) {
        log.warn("用户 {} 密码已过期", username);
        // ✅ 修正：使用 BusinessException
        throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED);
    }
}
```

#### 6. usernameExists 方法（修正版）

```java
@Override
public boolean usernameExists(String username) {
    try {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, username)
                .isNull(User::getDeletedAt);
        return this.count(queryWrapper) > 0;
    } catch (Exception e) {
        log.error("检查用户名是否存在时出错: {}", e.getMessage());
        // ✅ 修正：系统异常转换为 BusinessException
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

#### 7. updateUserInfo 方法（修正版）

```java
@Override
@Transactional
public void updateUserInfo(UserUpdateDTO dto) {
    User user = this.getById(dto.id());
    if (user == null || user.getDeletedAt() != null) {
        // ✅ 修正：使用 BusinessException
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }

    if (dto.avatarUrl() != null) {
        user.setAvatarUrl(dto.avatarUrl());
    }
    if (dto.phone() != null) {
        user.setPhone(dto.phone());
    }
    if (dto.realName() != null) {
        user.setRealName(dto.realName());
    }

    this.updateById(user);
    clearUserCache(user.getUsername());
    
    log.info("用户 {} 信息已更新", user.getUsername());
}
```

#### 8. deactivateUser 方法（修正版）

```java
@Override
@Transactional
public void deactivateUser(String username, Long operatorId) {
    User user = getUserByUsername(username);  // 已处理异常

    user.setDeletedAt(LocalDateTime.now());
    user.setDeletedBy(operatorId);
    this.updateById(user);

    clearUserCache(username);
    clearRefreshTokenFromRedis(username);
    
    log.info("用户 {} 已注销，操作者ID: {}", username, operatorId);
}
```

#### 9. getUserByEmail 方法（修正版）

```java
@Override
public User getUserByEmail(String email) {
    LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(User::getEmail, email)
            .isNull(User::getDeletedAt);
    
    User user = this.getOne(queryWrapper);
    if (user == null) {
        // ✅ 修正：使用 BusinessException
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    return user;
}
```

#### 10. emailExists 方法（修正版）

```java
@Override
public boolean emailExists(String email) {
    try {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getEmail, email)
                .isNull(User::getDeletedAt);
        return this.count(queryWrapper) > 0;
    } catch (Exception e) {
        log.error("检查邮箱是否存在时出错: {}", e.getMessage());
        // ✅ 修正：系统异常转换为 BusinessException
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

---

## 修正后的 UserController

```java
package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.dto.ChangePasswordDTO;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.dto.UserDTO.UserUpdateDTO;
import com.teach.teach.dto.UserInfoDTO;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * 用户账户管理 Controller
 *
 * 异常处理说明：
 * - BusinessException：由 GlobalExceptionHandler 捕获并处理，返回 R 格式
 * - 其他异常：由 GlobalExceptionHandler 的通用异常处理器处理
 * - 无需在 Controller 中手动处理业务异常
 */
@RestController
@Slf4j
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User", description = "用户账户管理接口")
public class UserController {

    private final UserService userService;

    /**
     * 获取当前登陆用户信息
     *
     * 异常处理：
     * - BusinessException (USER_ACCOUNT_NOT_EXIST) → R.error(1007, "账号不存在")
     * - 其他异常 → R.error(9000, "系统异常")
     */
    @GetMapping("/info")
    @Operation(summary = "获取当前登陆用户信息")
    public R<UserInfoDTO> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        // ✅ 业务异常由 GlobalExceptionHandler 统一处理，无需 try-catch
        UserInfoDTO userInfo = userService.getUserInfo(username);
        return R.success(userInfo);
    }

    /**
     * 修改用户信息
     *
     * 异常处理：
     * - @Valid 校验失败 → R.error(400, "参数错误")
     * - BusinessException → R.error(code, message)
     */
    @PostMapping("/update")
    @Operation(summary = "修改用户信息")
    public R<Void> updateUserInfo(@Valid @RequestBody UserUpdateDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = auth.getName();

        // 权限检查
        if (!canModifyUser(dto.id(), currentUsername)) {
            // ✅ 权限错误应该也用 BusinessException
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        // ✅ 业务异常由 GlobalExceptionHandler 统一处理
        userService.updateUserInfo(dto);
        log.info("用户 {} 信息更新成功", currentUsername);
        return R.success();
    }

    /**
     * 修改密码
     *
     * 异常处理：
     * - @Valid 校验失败 → GlobalExceptionHandler 处理
     * - DTO.validate() 异常 → 由 Service 捕获并转换为 BusinessException
     * - 业务异常 → GlobalExceptionHandler 统一处理
     */
    @PostMapping("/change-password")
    @Operation(summary = "修改密码")
    public R<Void> changePassword(@Valid @RequestBody ChangePasswordDTO dto) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        // ✅ 业务异常由 GlobalExceptionHandler 统一处理
        userService.changePassword(username, dto);
        log.info("用户 {} 密码修改成功", username);
        return R.success();
    }

    /**
     * 用户登出
     */
    @PostMapping("/logout")
    @Operation(summary = "用户登出")
    public R<Void> logout(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        String ipAddress = getClientIpAddress(request);
        userService.clearRefreshTokenFromRedis(username);
        SecurityContextHolder.clearContext();

        log.info("用户 {} 已登出，IP: {}", username, ipAddress);
        return R.success();
    }

    /**
     * 检查用户名是否存在
     */
    @GetMapping("/check-username")
    @Operation(summary = "检查用户名是否存在")
    public R<Boolean> checkUsernameExists(@RequestParam String username) {
        boolean exists = userService.usernameExists(username);
        return R.success(exists);
    }

    /**
     * 检查邮箱是否存在
     */
    @GetMapping("/check-email")
    @Operation(summary = "检查邮箱是否存在")
    public R<Boolean> checkEmailExists(@RequestParam String email) {
        boolean exists = userService.emailExists(email);
        return R.success(exists);
    }

    // ========== 辅助方法 ==========

    private boolean canModifyUser(Long userId, String currentUsername) {
        UserInfoDTO userInfo = userService.getUserInfo(currentUsername);
        return userId.equals(userInfo.id());
    }

    private String getClientIpAddress(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress == null || ipAddress.isEmpty()) {
            ipAddress = request.getHeader("Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty()) {
            ipAddress = request.getHeader("WL-Proxy-Client-IP");
        }
        if (ipAddress == null || ipAddress.isEmpty()) {
            ipAddress = request.getRemoteAddr();
        }
        if (ipAddress != null && ipAddress.contains(",")) {
            ipAddress = ipAddress.split(",")[0];
        }
        return ipAddress;
    }
}
```

---

## 修正总结

### 修正清单

| 类 | 修正方法 | 修正前 | 修正后 | 数量 |
|:---|:---|:---|:---|:---|
| UserServiceImpl | getUserByUsername | IllegalArgumentException | BusinessException(RC.USER_ACCOUNT_NOT_EXIST) | 1 |
| | getUserInfoById | IllegalArgumentException | BusinessException(RC.USER_ACCOUNT_NOT_EXIST) | 1 |
| | updateUserInfo | IllegalArgumentException | BusinessException(RC.USER_ACCOUNT_NOT_EXIST) | 1 |
| | changePassword | IllegalArgumentException (3处) | BusinessException(RC.PARAM_ERROR/USER_CREDENTIALS_ERROR) | 3 |
| | checkUserStatus | IllegalArgumentException (6处) | BusinessException(RC.USER_ACCOUNT_*) | 6 |
| | deactivateUser | IllegalArgumentException | BusinessException(RC.USER_ACCOUNT_NOT_EXIST) | 1 |
| | getUserByEmail | IllegalArgumentException | BusinessException(RC.USER_ACCOUNT_NOT_EXIST) | 1 |
| | emailExists | Exception | BusinessException(RC.SYSTEM_ERROR) | 1 |
| | usernameExists | Exception | BusinessException(RC.SYSTEM_ERROR) | 1 |
| UserController | updateUserInfo | 手动处理异常 | 移除 try-catch，由 GlobalExceptionHandler 处理 | - |
| | changePassword | 手动处理异常 | 移除 try-catch，由 GlobalExceptionHandler 处理 | - |
| | getCurrentUser | 手动处理异常 | 移除 try-catch，由 GlobalExceptionHandler 处理 | - |

### 修正效果

- ✅ **异常处理统一**：所有业务异常都使用 BusinessException
- ✅ **错误码规范**：使用 RC 枚举定义的错误码
- ✅ **响应格式统一**：所有异常都由 GlobalExceptionHandler 处理，返回 R 格式
- ✅ **代码简洁**：Controller 中无需手动 try-catch 业务异常
- ✅ **易于扩展**：新增异常只需在 RC 枚举中定义新错误码

---

## 导入说明

修正后的代码需要添加以下导入：

```java
import com.teach.teach.exception.BusinessException;
import com.teach.teach.common.RC;
```

---

## 完整改造步骤

### 步骤 1：备份原文档
保留原 `UserService完整实现指南.md` 作为参考

### 步骤 2：使用修正版代码
按照本文档中的修正版代码替换 UserServiceImpl 和 UserController

### 步骤 3：验证异常处理
测试各个异常场景，确保都返回统一的 R 格式

### 步骤 4：查看 GlobalExceptionHandler
确认 `GlobalExceptionHandler` 中已有 `BusinessException` 的处理器

---

## 对比测试

### 测试场景 1：用户不存在

#### 修正前（违反规范）
```
HTTP/1.1 500 Internal Server Error
{
    "timestamp": "2026-01-28T00:23:00",
    "status": 500,
    "error": "Internal Server Error",
    "message": "用户不存在"
}
```

#### 修正后（遵循规范）
```
HTTP/1.1 200 OK
{
    "code": 1007,
    "message": "账号不存在",
    "data": null,
    "success": false
}
```

### 测试场景 2：密码错误

#### 修正前（违反规范）
```
HTTP/1.1 500 Internal Server Error
{
    "message": "旧密码错误"
}
```

#### 修正后（遵循规范）
```
HTTP/1.1 200 OK
{
    "code": 1003,
    "message": "用户名或密码错误",
    "data": null,
    "success": false
}
```

---

本文档的所有代码都严格遵循了**异常处理实践规范**，可以直接集成到项目中使用。🎉


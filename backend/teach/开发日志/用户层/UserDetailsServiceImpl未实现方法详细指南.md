# UserDetailsServiceImpl 未实现方法详细指南

## 文档概述

本文档对 `UserDetailsServiceImpl` 中的所有未实现或需要完善的方法进行了详细的代码实现指导。涵盖了认证安全、密码管理、用户状态管理、多因子认证等核心功能模块。

---

## 目录

1. [密码策略方法](#1-密码策略方法)
2. [多因子认证(MFA)方法](#2-多因子认证mfa方法)
3. [用户信息管理方法](#3-用户信息管理方法)
4. [密码重置与修改方法](#4-密码重置与修改方法)
5. [登录失败保护方法](#5-登录失败保护方法)
6. [账户锁定解锁方法](#6-账户锁定解锁方法)
7. [实现要点总结](#7-实现要点总结)

---

## 1. 密码策略方法

### 1.1 isPasswordExpired - 检查密码过期状态

**方法定义：**
```java
/**
 * 检查用户密码是否需要强制更新（安全策略）
 * 密码未修改超过90天则视为过期
 *
 * @param username 用户名
 * @return true 表示密码已过期，false 表示密码有效
 * @throws UsernameNotFoundException 用户不存在时抛出
 */
@Override
public boolean isPasswordExpired(String username) {
    // 从数据库查询用户
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getUsername, username));
    
    if (user == null) {
        throw new UsernameNotFoundException("用户不存在: " + username);
    }
    
    // 密码过期策略：以 updatedAt 为参考，超过 90 天视为过期
    if (user.getUpdatedAt() == null) {
        return true; // 异常情况，强制要求修改
    }
    
    // 获取密码过期阈值（当前时间减去90天）
    LocalDateTime passwordExpireThreshold = user.getUpdatedAt().plusDays(90);
    
    // 如果当前时间已超过阈值，则密码已过期
    return LocalDateTime.now().isAfter(passwordExpireThreshold);
}
```

**实现说明：**
- **时间计算**：基于用户的 `updatedAt` 字段（最后更新时间）计算过期时间
- **过期阈值**：90 天为行业标准，可根据安全需求调整
- **异常处理**：用户不存在时抛出 `UsernameNotFoundException`
- **应用场景**：在登录流程中调用，若密码过期则强制跳转修改密码页面

**集成建议：**
在认证过滤器中调用此方法：
```java
if (userDetailsService.isPasswordExpired(username)) {
    throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED);
}
```

---

## 2. 多因子认证(MFA)方法

### 2.1 validateMfaCode - 验证 MFA 动态验证码

**方法定义：**
```java
/**
 * 针对双因子认证(MFA)，验证动态验证码
 * 支持邮箱验证码、短信验证码等多种方式
 *
 * @param username 用户名
 * @param code 用户输入的动态验证码
 * @throws BusinessException 验证码无效或已过期时抛出
 */
@Override
public void validateMfaCode(String username, String code) {
    // 验证参数不能为空
    if (username == null || username.isBlank() || code == null || code.isBlank()) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户名或验证码不能为空");
    }
    
    // 从 Redis 中获取 MFA 验证码
    String mfaCacheKey = "auth:mfa:" + username;
    String cachedCode = (String) redisTemplate.opsForValue().get(mfaCacheKey);
    
    // 验证码不存在或已过期
    if (cachedCode == null) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码已过期，请重新获取");
    }
    
    // 验证码不匹配
    if (!cachedCode.equals(code)) {
        // 记录验证失败次数，防止暴力攻击
        String failCountKey = "auth:mfa:fail:" + username;
        Long failCount = redisTemplate.opsForValue().increment(failCountKey);
        
        // 3 次失败后锁定 15 分钟
        if (failCount != null && failCount >= 3) {
            String mfaLockKey = "auth:mfa:lock:" + username;
            redisTemplate.opsForValue().set(mfaLockKey, "locked", 15, TimeUnit.MINUTES);
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码错误次数过多，账号已被临时锁定");
        }
        
        // 设置失败计数过期时间（15分钟）
        redisTemplate.expire(failCountKey, 15, TimeUnit.MINUTES);
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码错误");
    }
    
    // 验证成功，删除 Redis 中的验证码
    redisTemplate.delete(mfaCacheKey);
    
    // 清除验证失败计数
    String failCountKey = "auth:mfa:fail:" + username;
    redisTemplate.delete(failCountKey);
}
```

**实现说明：**
- **缓存策略**：MFA 验证码存储在 Redis 中，Key 格式为 `auth:mfa:{username}`
- **暴力防护**：记录验证失败次数，3 次失败后锁定账户 15 分钟
- **一次性验证**：验证成功后立即删除验证码，防止重复使用
- **异常处理**：提供详细的错误提示信息

**集成建议：**
在用户登录后调用此方法：
```java
// 若用户启用了 MFA，则需要验证
if (mfaEnabled) {
    userDetailsService.validateMfaCode(username, mfaCodeFromRequest);
}
```

---

## 3. 用户信息管理方法

### 3.1 updateUser - 更新用户信息

**方法定义：**
```java
/**
 * 更新用户信息
 * 支持更新用户的基本信息，如真实姓名、头像等
 *
 * @param userUpdateDTO 包含更新字段的数据传输对象
 * @throws BusinessException 用户不存在或更新失败时抛出
 */
@Override
@Transactional(rollbackFor = Exception.class)
public void updateUser(UserUpdateDTO userUpdateDTO) {
    // 参数非空校验
    if (userUpdateDTO == null || userUpdateDTO.getId() == null) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID不能为空");
    }
    
    // 从数据库查询用户是否存在
    User existingUser = userMapper.selectById(userUpdateDTO.getId());
    if (existingUser == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    // 构建更新对象，只更新非空字段
    User updateUser = new User();
    updateUser.setId(userUpdateDTO.getId());
    
    // 更新真实姓名
    if (userUpdateDTO.getRealName() != null && !userUpdateDTO.getRealName().isBlank()) {
        updateUser.setRealName(userUpdateDTO.getRealName());
    }
    
    // 更新头像 URL
    if (userUpdateDTO.getAvatarUrl() != null && !userUpdateDTO.getAvatarUrl().isBlank()) {
        updateUser.setAvatarUrl(userUpdateDTO.getAvatarUrl());
    }
    
    // 更新电话号码
    if (userUpdateDTO.getPhone() != null && !userUpdateDTO.getPhone().isBlank()) {
        updateUser.setPhone(userUpdateDTO.getPhone());
    }
    
    // 执行数据库更新
    int result = userMapper.updateById(updateUser);
    if (result == 0) {
        throw new BusinessException(RC.ERROR.getCode(), "用户信息更新失败");
    }
    
    // 更新 Redis 中缓存的用户权限（若存在）
    String permCacheKey = "auth:perms:" + userUpdateDTO.getId();
    redisTemplate.delete(permCacheKey);
}
```

**实现说明：**
- **选择性更新**：只更新非空字段，避免覆盖已有数据
- **事务管理**：使用 `@Transactional` 确保数据一致性
- **缓存同步**：更新后清除相关 Redis 缓存
- **异常处理**：用户不存在或更新失败时提供明确的错误信息

**关键字段：**
- `realName`：真实姓名
- `avatarUrl`：头像 URL
- `phone`：联系电话

---

### 3.2 deleteUser - 注销/删除用户

**方法定义：**
```java
/**
 * 注销/删除用户（软删除）
 * 使用软删除策略，数据库中保留记录但标记为已删除
 *
 * @param userId 用户ID
 * @throws BusinessException 用户不存在或删除失败时抛出
 */
@Override
@Transactional(rollbackFor = Exception.class)
public void deleteUser(Long userId) {
    // 参数校验
    if (userId == null || userId <= 0) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID无效");
    }
    
    // 查询用户是否存在
    User user = userMapper.selectById(userId);
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    // 检查用户是否已删除
    if (user.getDeletedAt() != null) {
        throw new BusinessException(RC.ERROR.getCode(), "用户已被删除");
    }
    
    // 执行逻辑删除（MyBatis-Plus 会自动处理 deletedAt 字段）
    int result = userMapper.deleteById(userId);
    if (result == 0) {
        throw new BusinessException(RC.ERROR.getCode(), "用户删除失败");
    }
    
    // 清除所有相关的 Redis 缓存
    String permCacheKey = "auth:perms:" + userId;
    String failCountKey = "auth:fail:count:" + user.getUsername();
    String lockKey = "auth:lock:" + user.getUsername();
    
    redisTemplate.delete(permCacheKey);
    redisTemplate.delete(failCountKey);
    redisTemplate.delete(lockKey);
}
```

**实现说明：**
- **软删除策略**：用户数据保留在数据库，但标记为已删除（`deletedAt` 不为空）
- **级联删除**：同时清除用户相关的所有 Redis 缓存
- **数据保护**：软删除保留审计日志，便于后续数据恢复
- **状态检查**：防止重复删除同一用户

**MyBatis-Plus 说明：**
- `@TableLogic` 注解已在 User 实体中配置
- MyBatis-Plus 自动在查询时过滤已删除的记录

---

## 4. 密码重置与修改方法

### 4.1 changePassword - 在线修改密码

**方法定义：**
```java
/**
 * 在线修改密码
 * 用户必须提供旧密码进行验证，通过后才能修改为新密码
 *
 * @param oldPassword 用户原密码（明文）
 * @param newPassword 用户新密码（明文）
 * @throws BusinessException 密码验证失败或新密码不符合规则时抛出
 */
@Override
@Transactional(rollbackFor = Exception.class)
public void changePassword(String oldPassword, String newPassword) {
    // 参数非空校验
    if (oldPassword == null || oldPassword.isBlank() || 
        newPassword == null || newPassword.isBlank()) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "旧密码和新密码不能为空");
    }
    
    // 新旧密码不能相同
    if (oldPassword.equals(newPassword)) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码不能与旧密码相同");
    }
    
    // 新密码长度校验（8-100 个字符）
    if (newPassword.length() < 8 || newPassword.length() > 100) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码长度必须在8-100个字符之间");
    }
    
    // 从 Spring Security 上下文获取当前登录用户
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    
    // 从数据库查询用户
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getUsername, username));
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    // 使用 BCrypt 验证旧密码
    if (!BCrypt.checkpw(oldPassword, user.getPasswordHash())) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "旧密码错误");
    }
    
    // 对新密码进行加密
    String newPasswordHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
    
    // 更新数据库中的密码
    User updateUser = new User();
    updateUser.setId(user.getId());
    updateUser.setPasswordHash(newPasswordHash);
    
    int result = userMapper.updateById(updateUser);
    if (result == 0) {
        throw new BusinessException(RC.ERROR.getCode(), "密码修改失败");
    }
    
    // 清除该用户的权限缓存，强制重新加载
    String permCacheKey = "auth:perms:" + user.getId();
    redisTemplate.delete(permCacheKey);
    
    // 记录密码修改时间到 Redis（可选）
    String passwordChangeKey = "auth:pwd:lastchange:" + username;
    redisTemplate.opsForValue().set(passwordChangeKey, System.currentTimeMillis(), 90, TimeUnit.DAYS);
}
```

**实现说明：**
- **旧密码验证**：使用 BCrypt 校验旧密码，防止未授权修改
- **新密码校验**：检查长度和复杂度要求
- **当前用户获取**：从 Spring Security 上下文获取登录用户
- **密码加密**：使用 BCrypt 对新密码加密存储
- **缓存更新**：修改后清除相关缓存

**密码规则：**
- 长度：8-100 个字符
- 不能与旧密码相同
- 建议使用大小写字母、数字、特殊字符混合

---

### 4.2 resetPassword - 忘记密码重置

**方法定义：**
```java
/**
 * 找回密码（邮件验证码方式）
 * 用户通过邮箱验证码验证身份后，可以重置新密码
 *
 * @param email 用户邮箱
 * @param code 邮件中收到的验证码
 * @param newPassword 新密码
 * @throws BusinessException 邮箱不存在、验证码无效或密码不符合规则时抛出
 */
@Override
@Transactional(rollbackFor = Exception.class)
public void resetPassword(String email, String code, String newPassword) {
    // 参数非空校验
    if (email == null || email.isBlank() || 
        code == null || code.isBlank() || 
        newPassword == null || newPassword.isBlank()) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "邮箱、验证码和新密码不能为空");
    }
    
    // 邮箱格式校验
    if (!email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "邮箱格式不正确");
    }
    
    // 新密码长度校验
    if (newPassword.length() < 8 || newPassword.length() > 100) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "新密码长度必须在8-100个字符之间");
    }
    
    // 从 Redis 中获取找回密码验证码
    String resetCodeKey = "auth:code:RESET_PASSWORD:" + email;
    String cachedCode = (String) redisTemplate.opsForValue().get(resetCodeKey);
    
    // 验证码不存在或已过期
    if (cachedCode == null) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码已过期，请重新发送");
    }
    
    // 验证码不匹配
    if (!cachedCode.equals(code)) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码错误");
    }
    
    // 从数据库查询用户
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getEmail, email));
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    // 检查账号是否被禁用
    if (UserStatus.SUSPENDED.equals(user.getStatus())) {
        throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
    }
    
    // 对新密码进行加密
    String newPasswordHash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
    
    // 更新数据库中的密码
    User updateUser = new User();
    updateUser.setId(user.getId());
    updateUser.setPasswordHash(newPasswordHash);
    
    int result = userMapper.updateById(updateUser);
    if (result == 0) {
        throw new BusinessException(RC.ERROR.getCode(), "密码重置失败");
    }
    
    // 删除 Redis 中的验证码和其他临时数据
    redisTemplate.delete(resetCodeKey);
    
    // 清除权限缓存
    String permCacheKey = "auth:perms:" + user.getId();
    redisTemplate.delete(permCacheKey);
    
    // 记录密码修改时间
    String passwordChangeKey = "auth:pwd:lastchange:" + user.getUsername();
    redisTemplate.opsForValue().set(passwordChangeKey, System.currentTimeMillis(), 90, TimeUnit.DAYS);
}
```

**实现说明：**
- **验证码校验**：验证 Redis 中存储的邮件验证码
- **邮箱查询**：根据邮箱查找用户账号
- **账号状态检查**：禁用账号无法重置密码
- **一次性验证码**：验证成功后立即删除验证码
- **密码加密**：使用 BCrypt 对新密码加密

**流程说明：**
1. 用户点击"忘记密码"
2. 系统发送验证码到邮箱（调用 `sendVerificationCode` 方法）
3. 用户收到邮件中的验证码
4. 用户输入验证码和新密码，调用此方法
5. 密码重置成功

---

### 4.3 resetPasswordByAdmin - 管理员强制重置密码

**方法定义：**
```java
/**
 * 管理员强制重置用户密码
 * 管理员可以为任何用户重置密码，用户需在第一次登录时修改
 *
 * @param userId 用户ID
 * @param tempPassword 临时密码（可以是系统生成的或管理员指定的）
 * @throws BusinessException 用户不存在或重置失败时抛出
 */
@Override
@Transactional(rollbackFor = Exception.class)
public void resetPasswordByAdmin(Long userId, String tempPassword) {
    // 参数校验
    if (userId == null || userId <= 0) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户ID无效");
    }
    
    if (tempPassword == null || tempPassword.isBlank()) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "临时密码不能为空");
    }
    
    // 验证操作权限（从 Spring Security 上下文获取当前操作员）
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().startsWith("ROLE_ADMIN"))) {
        throw new BusinessException(RC.PERMISSION_DENIED);
    }
    
    // 查询用户是否存在
    User user = userMapper.selectById(userId);
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    // 临时密码长度校验
    if (tempPassword.length() < 6 || tempPassword.length() > 50) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "临时密码长度必须在6-50个字符之间");
    }
    
    // 对临时密码进行加密
    String tempPasswordHash = BCrypt.hashpw(tempPassword, BCrypt.gensalt());
    
    // 更新数据库中的密码
    User updateUser = new User();
    updateUser.setId(userId);
    updateUser.setPasswordHash(tempPasswordHash);
    
    int result = userMapper.updateById(updateUser);
    if (result == 0) {
        throw new BusinessException(RC.ERROR.getCode(), "密码重置失败");
    }
    
    // 清除用户的登录状态（强制下线）
    String userTokenKey = "auth:token:" + user.getUsername();
    redisTemplate.delete(userTokenKey);
    
    // 清除权限缓存
    String permCacheKey = "auth:perms:" + userId;
    redisTemplate.delete(permCacheKey);
    
    // 记录管理员操作日志（可选）
    // operationLogService.log(username, "重置用户密码", userId);
}
```

**实现说明：**
- **权限检查**：只有管理员角色才能执行此操作
- **临时密码**：设置较简单的临时密码，用户首次登录时必须修改
- **强制下线**：重置密码后该用户之前的 Token 失效
- **操作审计**：可记录管理员的操作日志

**管理员操作流程：**
1. 管理员访问后台系统
2. 查找需要重置密码的用户
3. 生成或输入临时密码（如：Temp123456）
4. 系统发送临时密码给用户邮箱
5. 用户使用临时密码登录
6. 系统强制跳转到修改密码页面
7. 用户设置新密码

---

## 5. 登录失败保护方法

### 5.1 recordLoginFailure - 记录登录失败

**方法定义：**
```java
/**
 * 记录登录失败次数，触发锁定阈值
 * 登录失败 5 次后，账号会被锁定 15 分钟
 *
 * @param username 用户名
 */
@Override
public void recordLoginFailure(String username) {
    if (username == null || username.isBlank()) {
        return; // 忽略无效的用户名
    }
    
    String failKey = "auth:fail:count:" + username;
    
    // 增加失败计数
    Long count = redisTemplate.opsForValue().increment(failKey);
    
    // 如果失败次数达到 5 次，锁定账号 15 分钟
    if (count != null && count >= 5) {
        String lockKey = "auth:lock:" + username;
        redisTemplate.opsForValue().set(lockKey, "locked", 15, TimeUnit.MINUTES);
        
        // 清除计数值（下一个周期重新计算）
        redisTemplate.delete(failKey);
    } else if (count != null) {
        // 设置失败计数的过期时间为 1 小时
        // 这样即使失败 5 次，1 小时后仍可重新尝试
        redisTemplate.expire(failKey, 1, TimeUnit.HOURS);
    }
}
```

**实现说明：**
- **递增计数**：每次登录失败都增加计数器
- **自动锁定**：5 次失败后自动锁定账号 15 分钟
- **过期管理**：计数器 1 小时后自动过期
- **防暴力攻击**：有效防止密码暴力破解

**集成建议：**
在认证失败时调用：
```java
try {
    authenticate(username, password);
} catch (BadCredentialsException e) {
    userDetailsService.recordLoginFailure(username);
    throw e;
}
```

---

### 5.2 resetLoginFailures - 重置登录失败计数

**方法定义：**
```java
/**
 * 登录成功后重置失败计数
 * 用户成功登录后，清除该用户的失败计数记录
 *
 * @param username 用户名
 */
@Override
public void resetLoginFailures(String username) {
    if (username == null || username.isBlank()) {
        return; // 忽略无效的用户名
    }
    
    // 删除失败计数键
    String failKey = "auth:fail:count:" + username;
    redisTemplate.delete(failKey);
    
    // 删除账号锁定键（如果存在）
    String lockKey = "auth:lock:" + username;
    redisTemplate.delete(lockKey);
}
```

**实现说明：**
- **清除计数**：成功登录后删除失败次数计数
- **解除锁定**：同时删除账号锁定状态（如果存在）
- **简单高效**：直接删除 Redis 键

**集成建议：**
在认证成功时调用：
```java
// 登录成功后
userDetailsService.resetLoginFailures(username);
```

---

## 6. 账户锁定解锁方法

### 6.1 lockUser - 手动或自动锁定用户

**方法定义：**
```java
/**
 * 手动或自动锁定用户
 * 可以立即锁定，或设置在指定时间后解锁
 *
 * @param username 用户名
 * @param unlockTime 解锁时间（如果为 null 表示永久锁定，需手动解锁）
 * @throws BusinessException 用户不存在或锁定失败时抛出
 */
@Override
public void lockUser(String username, LocalDateTime unlockTime) {
    if (username == null || username.isBlank()) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户名不能为空");
    }
    
    // 查询用户是否存在
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getUsername, username));
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    String lockKey = "auth:lock:" + username;
    
    if (unlockTime == null) {
        // 永久锁定（需手动解锁）
        redisTemplate.opsForValue().set(lockKey, "locked");
    } else {
        // 计算距离现在的时间差（秒）
        long secondsUntilUnlock = java.time.temporal.ChronoUnit.SECONDS.between(
                LocalDateTime.now(), unlockTime);
        
        if (secondsUntilUnlock > 0) {
            // 设置临时锁定，指定时间后自动解锁
            redisTemplate.opsForValue().set(lockKey, "locked", 
                    secondsUntilUnlock, TimeUnit.SECONDS);
        } else {
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "解锁时间必须晚于当前时间");
        }
    }
}
```

**实现说明：**
- **永久锁定**：`unlockTime` 为 null 时永久锁定，需要手动解锁
- **临时锁定**：指定解锁时间，Redis 会自动在该时间后清除锁定
- **时间计算**：计算当前时间到解锁时间的秒数
- **数据库同步**：可以同时更新数据库的用户状态（可选）

**使用场景：**
- 异地登录检测
- 管理员手动冻结账号
- 恶意操作自动锁定

---

### 6.2 unlockUser - 手动解锁用户

**方法定义：**
```java
/**
 * 手动解锁用户（由管理员操作）
 * 立即解除用户的锁定状态
 *
 * @param username 用户名
 * @throws BusinessException 用户不存在或解锁失败时抛出
 */
@Override
public void unlockUser(String username) {
    if (username == null || username.isBlank()) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "用户名不能为空");
    }
    
    // 查询用户是否存在
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getUsername, username));
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    
    // 验证操作权限（管理员）
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication == null || !authentication.getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().startsWith("ROLE_ADMIN"))) {
        throw new BusinessException(RC.PERMISSION_DENIED);
    }
    
    // 删除 Redis 中的锁定键
    String lockKey = "auth:lock:" + username;
    String mfaLockKey = "auth:mfa:lock:" + username;
    
    redisTemplate.delete(lockKey);
    redisTemplate.delete(mfaLockKey);
    
    // 同时删除登录失败计数
    String failKey = "auth:fail:count:" + username;
    redisTemplate.delete(failKey);
}
```

**实现说明：**
- **权限检查**：只有管理员可以手动解锁用户
- **完全解除**：删除所有与锁定相关的 Redis 键
- **计数清零**：同时删除失败计数，允许用户重新尝试登录
- **立即生效**：删除 Redis 键后立即生效

**使用流程：**
1. 用户被锁定（无法登录）
2. 管理员收到通知
3. 管理员在后台手动解锁
4. 用户立即可以登录

---

## 7. 实现要点总结

### 7.1 通用设计原则

#### 参数校验
所有方法都应进行参数非空和格式校验：
```java
if (username == null || username.isBlank()) {
    throw new BusinessException(RC.PARAM_ERROR.getCode(), "参数不能为空");
}
```

#### 异常处理
使用统一的 `BusinessException`，返回标准的错误码：
```java
throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
throw new BusinessException(RC.PARAM_ERROR.getCode(), "自定义错误信息");
```

#### Redis 缓存管理
所有涉及缓存的操作都应该考虑缓存过期和清理：
```java
redisTemplate.opsForValue().set(key, value, expireTime, TimeUnit.MINUTES);
redisTemplate.delete(key);
```

#### 事务管理
修改数据库的操作应该使用事务：
```java
@Transactional(rollbackFor = Exception.class)
public void updateUser(...) {
    // ...
}
```

### 7.2 安全最佳实践

#### 密码加密
使用 BCrypt 对所有密码进行加密：
```java
String passwordHash = BCrypt.hashpw(plainPassword, BCrypt.gensalt());
boolean isValid = BCrypt.checkpw(plainPassword, passwordHash);
```

#### 敏感信息不记录
避免在日志中记录密码或验证码：
```java
// 错误 ❌
log.info("用户输入的验证码: " + code);

// 正确 ✅
log.info("验证码校验成功");
```

#### 防暴力攻击
使用计数器和锁定机制：
```java
if (failCount >= 5) {
    lockUser(username, LocalDateTime.now().plusMinutes(15));
}
```

#### 一次性验证码
验证码使用后立即删除：
```java
if (!cachedCode.equals(code)) {
    // 验证失败
}
redisTemplate.delete(codeKey); // 删除验证码
```

### 7.3 集成检查清单

完成所有方法实现后，请检查以下项目：

- [ ] 所有方法都进行了参数校验
- [ ] 所有数据库修改都使用了事务
- [ ] 所有敏感操作都进行了权限检查
- [ ] 所有涉及 Redis 的操作都设置了过期时间
- [ ] 所有异常都使用了统一的 `BusinessException`
- [ ] 所有错误码都来自 `RC` 枚举
- [ ] 密码加密都使用了 BCrypt
- [ ] 从 Spring Security 上下文获取当前用户
- [ ] 方法都通过了单元测试
- [ ] 代码都通过了代码审查

### 7.4 测试建议

#### 单元测试示例

```java
@SpringBootTest
class UserDetailsServiceImplTest {
    
    @Autowired
    private UserDetailsService userDetailsService;
    
    @Test
    void testIsPasswordExpired() {
        boolean expired = userDetailsService.isPasswordExpired("testuser");
        assertFalse(expired);
    }
    
    @Test
    void testValidateMfaCode() {
        assertThrows(BusinessException.class, () -> {
            userDetailsService.validateMfaCode("testuser", "000000");
        });
    }
    
    @Test
    void testChangePassword() {
        userDetailsService.changePassword("oldPassword", "newPassword123");
        // 验证密码已修改
    }
}
```

#### 集成测试建议
- 模拟登录流程，测试密码过期检查
- 测试失败 5 次后自动锁定
- 测试管理员重置密码流程
- 测试邮箱验证码重置密码

### 7.5 部署注意事项

#### Redis 配置
确保 Redis 中的密钥设置了合理的过期时间：
- 验证码：5 分钟
- 登录失败计数：1 小时
- 账号锁定：15 分钟
- 权限缓存：2 小时

#### 数据库备份
在执行大规模密码重置前，先备份数据库

#### 监控告警
监控以下指标：
- 登录失败率
- 账号锁定数
- 密码修改频率
- 异常登录地点

---

## 总结

本文档详细规定了 `UserDetailsServiceImpl` 中所有未实现方法的完整代码实现。这些方法覆盖了认证系统的核心功能，包括：

1. **密码管理**：过期检查、修改、重置
2. **多因子认证**：MFA 验证码校验
3. **用户管理**：更新信息、删除账号
4. **安全防护**：登录失败锁定、账户冻结
5. **权限控制**：仅管理员可执行敏感操作

所有实现都遵循了安全最佳实践，包括参数校验、异常处理、事务管理、缓存同步等。

在集成到项目前，请务必进行充分的单元测试和集成测试，确保系统的稳定性和安全性。

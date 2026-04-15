# 用户认证服务接口方法定义实现

本文件详细提供了 `用户认证服务接口方法定义.md` 中所有方法的具体代码实现参考。这些代码逻辑深度集成了项目中的 Redis、RabbitMQ 以及 MyBatis-Plus。

---

## 1. 核心认证方法实现 (Core Authentication)

### 1.1 `loadUserByUsername`
```java
@Override
public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getUsername, username));
    if (user == null) {
        throw new UsernameNotFoundException("用户不存在: " + username);
    }
    return new SecurityUser(user);
}
```

### 1.2 `loadUserByEmail`
```java
@Override
public UserDetails loadUserByEmail(String email) throws UsernameNotFoundException {
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
            .eq(User::getEmail, email));
    if (user == null) {
        throw new UsernameNotFoundException("邮箱未注册: " + email);
    }
    return new SecurityUser(user);
}
```

---

## 2. 账号安全状态校验实现 (Security Status Checks)

### 2.1 `checkAccountStatus` (集成 Redis 锁定检查)
```java
@Override
public void checkAccountStatus(String username) {
    // 1. 检查 Redis 锁定记录
    String lockKey = "auth:lock:" + username;
    if (Boolean.TRUE.equals(redisTemplate.hasKey(lockKey))) {
        throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
    }

    // 2. 检查数据库状态
    User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
    if (user != null && UserStatus.SUSPENDED.equals(user.getStatus())) {
        throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
    }
}
```

---

## 3. 账号管理与业务安全流程实现 (Section 3)

### 3.1 `sendVerificationCode` (集成 Redis + RabbitMQ)
```java
@Override
public void sendVerificationCode(String email, String type) {
    // 1. 频率限制检查 (60秒内不允许重发)
    String limitKey = "auth:code:limit:" + email;
    if (Boolean.TRUE.equals(redisTemplate.hasKey(limitKey))) {
        throw new BusinessException(RC.AI_REVIEW_BUSY);
    }

    // 2. 生成 6 位随机验证码
    String code = String.valueOf((int)((Math.random() * 9 + 1) * 100000));

    // 3. 存入 Redis (有效期 5 分钟)
    String codeKey = "auth:code:" + type + ":" + email;
    redisTemplate.opsForValue().set(codeKey, code, 5, TimeUnit.MINUTES);
    
    // 4. 设置频率限制键
    redisTemplate.opsForValue().set(limitKey, "1", 60, TimeUnit.SECONDS);

    // 5. 通过 RabbitMQ 异步发送邮件
    EmailMsgDTO emailMsg = EmailMsgDTO.builder()
            .to(email)
            .subject("AI教学平台 - 验证码")
            .content(code)
            .type(type)
            .build();
    rabbitTemplate.convertAndSend(RabbitMqConfig.AUTH_EXCHANGE, RabbitMqConfig.EMAIL_ROUTING_KEY, emailMsg);
}
```

### 3.2 `register`
```java
@Override
@Transactional(rollbackFor = Exception.class)
public void register(UserRegisterDTO dto) {
    // 1. 验证码校验
    String codeKey = "auth:code:REGISTRATION:" + dto.email();
    String cacheCode = (String) redisTemplate.opsForValue().get(codeKey);
    if (cacheCode == null || !cacheCode.equals(dto.verificationCode())) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "验证码错误或已过期");
    }

    // 2. 两次密码一致性校验
    if (!dto.password().equals(dto.confirmPassword())) {
        throw new BusinessException(RC.PARAM_ERROR.getCode(), "两次输入的密码不一致");
    }

    // 3. 账号唯一性检查
    if (userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, dto.username())) > 0) {
        throw new BusinessException(RC.USER_ACCOUNT_ALREADY_EXIST);
    }

    // 4. 保存用户
    User user = new User();
    user.setUsername(dto.username());
    user.setEmail(dto.email());
    user.setPasswordHash(passwordEncoder.encode(dto.password()));
    user.setStatus(UserStatus.ACTIVE);
    // 这里可以设置默认 UserType，或从 DTO 获取
    user.setUserType(UserType.STUDENT); 
    userMapper.insert(user);

    // 5. 分配角色
    UserRole userRole = new UserRole();
    userRole.setUserId(user.getId());
    userRole.setRoleId(getDefaultRoleId(user.getUserType())); 
    userRoleMapper.insert(userRole);

    // 6. 销毁验证码
    redisTemplate.delete(codeKey);
}
```

---

## 4. 登录保护与锁定逻辑实现 (Section 4)

### 4.1 `recordLoginFailure` (使用 Redis 计数)
```java
@Override
public void recordLoginFailure(String username) {
    String failKey = "auth:fail:count:" + username;
    Long count = redisTemplate.opsForValue().increment(failKey);
    
    if (count != null && count >= 5) {
        // 达到 5 次，锁定 15 分钟
        redisTemplate.opsForValue().set("auth:lock:" + username, "locked", 15, TimeUnit.MINUTES);
        redisTemplate.delete(failKey); // 清除计数值
    } else {
        // 设置 1 小时过期
        redisTemplate.expire(failKey, 1, TimeUnit.HOURS);
    }
}
```

---

## 5. 权限与角色动态加载实现 (Section 5)

### 5.1 `loadUserAuthorities` (支持 Redis 缓存)
```java
@Override
public Collection<? extends GrantedAuthority> loadUserAuthorities(Long userId) {
    String cacheKey = "auth:perms:" + userId;
    // 1. 尝试从缓存获取
    List<String> perms = (List<String>) redisTemplate.opsForValue().get(cacheKey);
    
    if (perms == null) {
        // 2. 缓存未命中，查数据库 (此处为示意逻辑，需自定义多表联查)
        perms = userMapper.selectUserPermissions(userId); 
        // 3. 写入缓存
        redisTemplate.opsForValue().set(cacheKey, perms, 2, TimeUnit.HOURS);
    }

    return perms.stream()
            .map(SimpleGrantedAuthority::new)
            .collect(Collectors.toList());
}
```

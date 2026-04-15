# Redis 集成与安全缓存实现指导

在 AI 教学平台中，Redis 不仅作为缓存，更承担了**安全状态机**的角色。

## 1. Redis 键名命名空间规范
为了保证代码可维护性，必须使用统一的 Key 前缀：

| 功能模块 | Key 格式 | 有效期 |
| :--- | :--- | :--- |
| 注册/找回验证码 | `auth:code:{type}:{email}` | 5 min |
| 发送频率限制 | `auth:code:limit:{email}` | 60 sec |
| 登录错误计数 | `auth:fail:count:{username}` | 1 hour |
| 账号锁定状态 | `auth:lock:{username}` | 15 min |
| 权限数据缓存 | `auth:perms:{userId}` | 2 hours |

## 2. 核心方法实现指导

### 2.1 验证码存储与校验
**技术点**：`StringRedisTemplate`
- **保存**：`redisTemplate.opsForValue().set(key, code, 5, TimeUnit.MINUTES);`
- **校验**：读取值并对比，成功后立即执行 `redisTemplate.delete(key)` 以防二次使用。

### 2.2 频率限制 (分布式限流)
**实现逻辑**：
在发送验证码方法的第一行执行：
```java
Boolean isLimited = redisTemplate.hasKey("auth:code:limit:" + email);
if (Boolean.TRUE.equals(isLimited)) {
    throw new BusinessException(RC.AI_REVIEW_BUSY); // 复用繁忙状态码
}
```

### 2.3 登录失败锁定
**实现逻辑**：
```java
// 记录失败
Long count = redisTemplate.opsForValue().increment("auth:fail:count:" + username);
if (count >= 5) {
    redisTemplate.opsForValue().set("auth:lock:" + username, "locked", 15, TimeUnit.MINUTES);
}
```

## 3. 性能优化：权限缓存
在 `JwtAuthenticationFilter` 中，每次请求都需要加载权限。
- **流程**：先查 Redis -> 命中则转换返回 -> 未命中查数据库 -> 写入 Redis。
- **注意**：当用户在管理后台被修改角色时，必须发送消息或调用服务清除该用户的 `auth:perms:{userId}`。

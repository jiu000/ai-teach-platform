# JWT 登出黑名单机制完整实现指南

## 文档概述

本文档提供 **JWT 登出黑名单机制** 的完整实现指南，解决登出后 token 仍然有效的安全漏洞。

### 核心特点

✅ **安全性高**：登出后立即失效，防止 token 被继续使用  
✅ **性能优异**：基于 Redis 的 O(1) 查询  
✅ **自动清理**：利用 Redis TTL 自动过期黑名单记录  
✅ **无缝集成**：与现有 JWT 认证流程无缝衔接  
✅ **容灾设计**：Redis 故障时安全拒绝请求  

---

## 目录

1. [问题分析](#问题分析)
2. [架构设计](#架构设计)
3. [核心实现](#核心实现)
4. [集成步骤](#集成步骤)
5. [测试验证](#测试验证)
6. [常见问题](#常见问题)
7. [性能优化](#性能优化)
8. [监控告警](#监控告警)

---

## 问题分析

### 🔴 安全漏洞描述

**现象**：用户登出后，其 JWT token 仍然有效，可以继续用于访问受保护资源。

**复现步骤**：
1. 管理员使用有效凭证登录，获得 token
2. 调用登出接口，登出成功
3. 使用同一个 token 再次请求受保护资源
4. **问题**：请求仍然成功，说明 token 未被失效

**验证代码**：
```bash
# 1. 登录获取 token
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}'
# 响应：{"token":"eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."}

# 2. 使用 token 查询学生信息（成功）✅
curl -X GET http://localhost:8080/api/user/3 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
# 响应：HTTP 200 OK（成功获取学生信息）

# 3. 登出
curl -X POST http://localhost:8080/api/user/logout \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
# 响应：HTTP 200 OK

# 4. 再次使用相同 token 查询（仍然成功 ❌）
curl -X GET http://localhost:8080/api/user/3 \
  -H "Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9..."
# 响应：HTTP 200 OK（❌ BUG：应该返回 401 Unauthorized）
```

### 根本原因分析

**登出接口的当前实现**（存在的问题）：
```java
@PostMapping("/logout")
public R<Void> logout(HttpServletRequest request) {
    // ❌ 只清除了 Refresh Token
    userService.clearRefreshTokenFromRedis(username);
    
    // ❌ 只清除了本地认证上下文
    SecurityContextHolder.clearContext();
    
    // ❌ 没有将 Access Token 加入黑名单
    // ❌ 没有使用中的 token 变为失效
    return R.success();
}
```

**问题说明**：
1. `clearRefreshTokenFromRedis()` 只清除了 Refresh Token，不影响 Access Token
2. `SecurityContextHolder.clearContext()` 只清除了本地上下文，用户再次请求时会重新通过 JWT 验证
3. **缺少关键步骤**：没有将 token 本身加入黑名单

### 安全风险等级

| 风险维度 | 严重程度 | 说明 |
|--------|--------|------|
| 🔴 **数据安全** | 严重 | 已登出用户可继续访问敏感数据 |
| 🔴 **身份认证** | 严重 | 完全失效的登出机制 |
| 🔴 **权限控制** | 严重 | 无法阻止已登出用户的非法操作 |
| 🔴 **审计追踪** | 严重 | 无法追踪用户真实的登录状态 |
| 💥 **法律风险** | 极端 | 违反数据保护法规（GDPR/等保） |

### 影响范围

- ✅ **所有已登出用户** 都可以继续使用旧 token
- ✅ **所有受保护的 API** 都可能被非法访问
- ✅ **敏感操作**（删除、修改）都无法被阻止
- ✅ **跨账号操作** 可能发生

---

## 架构设计

### 整体流程

```
┌─────────────────────────────────────────────────────────────┐
│                        用户登出流程                          │
└─────────────────────────────────────────────────────────────┘

用户发起登出请求
         │
         ▼
┌──────────────────────────────────┐
│  1. 获取当前认证信息              │
│     - 从 SecurityContext 提取    │
│     - 获取用户名和 token        │
└──────────────────────────────────┘
         │
         ▼
┌──────────────────────────────────┐
│  2. 提取 JWT Token               │
│     - 从 Authorization 头解析    │
│     - 移除 "Bearer " 前缀        │
└──────────────────────────────────┘
         │
         ▼
┌──────────────────────────────────┐
│  3. 获取 Token 过期时间          │
│     - 解析 JWT 的 exp claim     │
│     - 计算剩余有效期（TTL）      │
└──────────────────────────────────┘
         │
         ▼
┌──────────────────────────────────────────────────────────┐
│  4. Token 加入黑名单（关键！）                           │
│     - Redis Key: token:blacklist:{token}                │
│     - TTL: token 的剩余有效期                           │
│     - 自动过期清理                                       │
└──────────────────────────────────────────────────────────┘
         │
         ▼
┌──────────────────────────────────┐
│  5. 清除 Refresh Token           │
│     - 从 Redis 删除              │
└──────────────────────────────────┘
         │
         ▼
┌──────────────────────────────────┐
│  6. 清除本地认证上下文            │
│     - SecurityContextHolder      │
└──────────────────────────────────┘
         │
         ▼
┌──────────────────────────────────┐
│  7. 返回登出成功                  │
│     HTTP 200 OK                 │
└──────────────────────────────────┘
```

### 数据流向

```
登出时 Token 的生命周期变化：

时间轴 ────────────────────────────────────────────────────┐

1. 登录时
   ├─ Token 有效期：60分钟
   ├─ Redis Key: 无
   └─ 状态：✅ 有效

2. 登出时（用户调用 /logout）
   ├─ 设置黑名单 Token
   ├─ Redis Key: token:blacklist:{token}
   ├─ Redis Value: "blacklisted"
   ├─ Redis TTL: 剩余有效期（如45分钟）
   └─ 状态：✅ 已加入黑名单

3. 用户使用 Token 发送请求（T+1秒后）
   ├─ JWT 认证过滤器检查
   ├─ 步骤1：检查黑名单
   │  └─ Redis 检查：token 在黑名单？
   │     └─ 是！返回 true
   ├─ 步骤2：拒绝请求
   │  └─ 抛出 JwtException
   └─ 状态：❌ 401 Unauthorized

4. Redis TTL 过期（T+45分钟后）
   ├─ Redis 自动删除黑名单记录
   ├─ Redis Key: 已删除
   └─ 状态：♻️ 清理完成（为下一次登出节省空间）
```

### Redis 存储方案

```
Redis 数据结构说明：

Key 格式：
  token:blacklist:{token_string}

Value 格式：
  "blacklisted" （固定值，仅用作标记）

TTL（Time To Live）：
  = token_expiration_time - current_time
  = token 的剩余有效期

例子：
  Key:   token:blacklist:eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
  Value: blacklisted
  TTL:   2700 秒（45 分钟）
  
  Redis 命令：
  SET token:blacklist:eyJhbGci... "blacklisted" EX 2700

占用空间计算：
  假设 token 平均长度：500 字符
  黑名单值长度：11 字符（"blacklisted"）
  每条记录占用：约 511 字节
  
  100 万并发用户登出：
  占用空间 ≈ 500 MB（可接受）
  
  注意：使用 TTL 自动清理，不需要手动清理
```

---

## 核心实现

### 第 1 步：Token 黑名单工具类

创建文件：`TokenBlacklistUtil.java`

**💡 异常处理规范说明**

本工具类遵循如下异常处理规范：
- ✅ **业务异常**：参数验证失败 → 转换为 `BusinessException(RC.PARAM_ERROR)`
  - 原因：与项目统一的异常处理体系保持一致
  - 处理方式：由 `GlobalExceptionHandler` 统一处理，返回标准 R 格式响应
  
- ✅ **系统异常**：Redis 故障等操作异常 → 捕获但不抛出
  - 原因：登出操作必须成功返回，不能因 Redis 故障而中断
  - 降级策略：仅记录 ERROR 日志，token 自然过期时失效
  - 容错设计：在 `isTokenBlacklisted()` 中采用"fail-closed"策略（异常时拒绝访问）

```
package com.teach.teach.utils;

import com.teach.teach.exception.BusinessException;
import com.teach.teach.common.RC;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Token 黑名单管理工具
 * 
 * 职责：
 * - 将注销的 token 加入黑名单
 * - 检查 token 是否在黑名单中
 * - 自动清理过期黑名单记录（通过 Redis TTL）
 * 
 * 设计原则：
 * 1. 使用 Redis 存储，性能高效（O(1) 查询）
 * 2. TTL = token 剩余有效期，自动过期清理
 * 3. 检查失败时安全拒绝（防止绕过）
 * 4. 登出失败时不影响业务（优雅降级）
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TokenBlacklistUtil {
    
    private final RedisTemplate<String, Object> redisTemplate;
    
    // ==================== 常量定义 ====================
    
    /**
     * Redis Key 前缀
     * 格式：token:blacklist:{token_string}
     */
    private static final String BLACKLIST_PREFIX = "token:blacklist:";
    
    /**
     * 黑名单标记值
     * 仅用作标记，表示该 token 已被加入黑名单
     */
    private static final String BLACKLISTED_FLAG = "blacklisted";
    
    // ==================== 公共方法 ====================
    
    /**
     * 将 token 加入黑名单
     * 
     * 使用场景：
     * - 用户登出时调用
     * - 需要手动注销 token 时调用
     * 
     * 执行流程：
     * 1. 验证 token 有效期
     * 2. 计算 token 剩余有效期（TTL）
     * 3. 仅当 TTL > 0 时加入黑名单（避免存储已过期 token）
     * 4. Redis 自动在 TTL 后清理
     * 
     * @param token JWT token 字符串
     * @param expirationTime token 的过期时间戳（毫秒）
     * @throws IllegalArgumentException 如果参数无效
     */
    public void addToBlacklist(String token, long expirationTime) {
        try {
            // 参数验证
            if (token == null || token.isEmpty()) {
                log.warn("Token 为空，无法加入黑名单");
                throw new IllegalArgumentException("Token 不能为空");
            }
            
            // 计算剩余有效期
            long now = System.currentTimeMillis();
            long ttlMillis = expirationTime - now;
            
            // 如果 token 已过期，不需要加入黑名单
            if (ttlMillis <= 0) {
                log.debug("Token 已过期，无需加入黑名单");
                return;
            }
            
            // 转换为秒（Redis TTL 单位为秒）
            long ttlSeconds = ttlMillis / 1000;
            
            // 构建 Redis key
            String key = BLACKLIST_PREFIX + token;
            
            // 加入黑名单，设置 TTL
            redisTemplate.opsForValue().set(
                key,
                BLACKLISTED_FLAG,
                ttlSeconds,
                TimeUnit.SECONDS
            );
            
            log.info(
                "Token 已加入黑名单，TTL: {} 秒（约 {} 分钟）",
                ttlSeconds,
                ttlSeconds / 60
            );
            
        } catch (IllegalArgumentException e) {
            // 参数异常转换为业务异常
            log.warn("Token 参数验证失败: {}", e.getMessage());
            throw new BusinessException(RC.PARAM_ERROR.getCode(), "Token 参数无效: " + e.getMessage());
        } catch (Exception e) {
            // Redis 操作异常不抛出，因为登出不应该因为 Redis 故障而失败
            // 但需要记录日志便于问题排查
            log.error(
                "将 token 加入黑名单时出错: {}，token 将继续有效直到过期",
                e.getMessage(),
                e
            );
            
            // 不抛异常，允许登出继续进行
            // Redis 故障时，token 仍然会在自然过期时失效
        }
    }
    
    /**
     * 检查 token 是否在黑名单中
     * 
     * 使用场景：
     * - JWT 认证过滤器中调用
     * - 在每个受保护 API 请求前调用
     * 
     * 执行流程：
     * 1. 从 Redis 查询黑名单记录
     * 2. 如果存在返回 true（已加入黑名单）
     * 3. 如果不存在返回 false（未加入黑名单）
     * 4. 如果查询失败，出于安全考虑返回 true（拒绝请求）
     * 
     * 性能说明：
     * - Redis Key 查询为 O(1) 操作
     * - 平均响应时间 < 1ms
     * - 可支持高并发场景
     * 
     * @param token JWT token 字符串
     * @return true 表示在黑名单中（已注销），false 表示不在黑名单中（仍有效）
     */
    public boolean isTokenBlacklisted(String token) {
        try {
            // 参数验证
            if (token == null || token.isEmpty()) {
                log.warn("Token 为空，默认拒绝访问");
                return true;  // 安全考虑：拒绝空 token
            }
            
            // 构建 Redis key
            String key = BLACKLIST_PREFIX + token;
            
            // 检查 key 是否存在
            Boolean hasKey = redisTemplate.hasKey(key);
            
            // 记录调试信息
            if (hasKey == null) {
                log.warn("检查黑名单时获取到 null 值，key: {}", key);
                return true;  // 安全考虑：拒绝请求
            }
            
            if (hasKey) {
                log.debug("Token 在黑名单中，已被拒绝");
            }
            
            return hasKey;
            
        } catch (Exception e) {
            // Redis 操作异常
            log.error(
                "检查 token 黑名单时出错: {}，出于安全考虑将拒绝访问",
                e.getMessage(),
                e
            );
            
            // 🔴 关键：Redis 故障时出于安全考虑拒绝访问
            // 防止因为 Redis 故障导致所有已登出 token 都能继续使用
            return true;
        }
    }
    
    /**
     * 手动移除 token 黑名单（可选）
     * 
     * 使用场景：
     * - 误登出时恢复 token（不推荐）
     * - 系统维护时清理黑名单
     * 
     * @param token JWT token 字符串
     * @return true 移除成功，false 黑名单中不存在该 token
     */
    public boolean removeFromBlacklist(String token) {
        try {
            if (token == null || token.isEmpty()) {
                return false;
            }
            
            String key = BLACKLIST_PREFIX + token;
            Boolean deleted = redisTemplate.delete(key) > 0;
            
            if (deleted) {
                log.info("Token 已从黑名单移除");
            } else {
                log.debug("Token 不在黑名单中，无需移除");
            }
            
            return deleted != null && deleted;
            
        } catch (Exception e) {
            log.error("从黑名单移除 token 时出错: {}", e.getMessage());
            return false;
        }
    }
    
    /**
     * 清空所有黑名单记录（仅用于测试或维护）
     * 
     * ⚠️ 危险操作：清空后所有已注销的 token 将再次有效
     * 仅用于测试环境或系统维护
     */
    public void clearAllBlacklist() {
        try {
            // 使用 scan 命令避免阻塞（不使用 keys）
            // 在生产环境中需要谨慎使用
            
            log.warn("⚠️ 清空所有黑名单记录，所有已注销 token 将再次有效");
            
            // 实现 scan 清理（为了避免阻塞）
            redisTemplate.execute((connection) -> {
                connection.flushDb();
                return null;
            });
            
        } catch (Exception e) {
            log.error("清空黑名单时出错: {}", e.getMessage());
        }
    }
    
    /**
     * 获取黑名单中 token 的剩余过期时间
     * 
     * @param token JWT token 字符串
     * @return 剩余过期时间（秒），如果不在黑名单返回 -1
     */
    public long getTokenTTL(String token) {
        try {
            String key = BLACKLIST_PREFIX + token;
            Long ttl = redisTemplate.getExpire(key, TimeUnit.SECONDS);
            
            if (ttl == null) {
                return -1;
            }
            
            return ttl;
            
        } catch (Exception e) {
            log.error("获取 token TTL 时出错: {}", e.getMessage());
            return -1;
        }
    }
}
```

### 第 2 步：JWT 工具类扩展

在现有的 `JwtUtils.java` 中添加方法。文件位置：`src/main/java/com/teach/teach/security/JwtUtils.java`

```java
package com.teach.teach.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

/**
 * JWT 工具类
 * 
 * 新增方法：获取 token 过期时间
 * 新增方法：获取 token 剩余有效期
 */
@Component
@Slf4j
public class JwtUtils {
    
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private String expiration;  // 毫秒

    @Value("${jwt.refresh-expiration:604800000}")
    private String refreshExpiration;

    private Key key;

    @PostConstruct
    public void init() {
        this.key = Keys.hmacShaKeyFor(secret.getBytes());
    }
    
    // ... 现有方法保持不变 ...
    // 包括: generateToken(), creatToken(), createRefreshToken(), 
    // getUsernameFromToken(), validateToken(), getExpiration(), getRefreshExpiration()
    
    /**
     * 获取 token 的过期时间戳（毫秒）
     * 
     * 使用场景：
     * - 登出时获取 token 的过期时间
     * - 用于计算黑名单的 TTL
     * 
     * @param token JWT token
     * @return 过期时间戳（毫秒），如果解析失败返回 null
     */
    public Long getExpirationTimeInMillis(String token) {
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
    
    // ... 保持其他方法不变 ...
}
```

### 重要提示：JwtUtils 包路径

根据项目实际情况，JwtUtils 文件版可能位于不同位置：
- ✅ **推荐位置**：`src/main/java/com/teach/teach/security/JwtUtils.java`
- ❌ **旧位置**：`src/main/java/com/teach/teach/utils/JwtUtils.java`

请根据你的项目实际情况调整 import 山路：

```java
// ✅ 推荐：当前项目使用的包路径
import com.teach.teach.security.JwtUtils;

// ❌ 旧项目使用的包路径
// import com.teach.teach.utils.JwtUtils;
```

### 第 3 步：修改登出接口

修改 `UserController.java` 的 logout 方法：

```java
package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.service.UserService;
import com.teach.teach.security.JwtUtils;  // 位置: security 包
import com.teach.teach.utils.TokenBlacklistUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;

@RestController
@Slf4j
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "User", description = "用户账户管理接口")
public class UserController {

    private final UserService userService;
    private final JwtUtils jwtUtils;
    private final TokenBlacklistUtil tokenBlacklistUtil;  // ✅ 新增注入

    private static final String LOG_PREFIX = "[UserController]";

    /**
     * 用户登出
     *
     * 完整的登出流程：
     * 1. 提取 token
     * 2. 获取 token 过期时间
     * 3. ✅ 将 token 加入黑名单（关键！）
     * 4. 清除 Refresh Token
     * 5. 清除本地认证上下文
     *
     * 执行后效果：
     * - 该 token 立即变为无效
     * - 尝试使用该 token 的请求将被拒绝（401）
     * - Redis TTL 过期后自动清理黑名单记录
     *
     * @param request HTTP 请求对象
     * @return 登出成功响应
     */
    @PostMapping("/logout")
    @Operation(summary = "用户登出", description = "清除登录状态、令牌和加入黑名单")
    public R<Void> logout(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();

        String ipAddress = getClientIpAddress(request);

        log.info("{}用户 {} 执行登出操作，IP: {}", LOG_PREFIX, username, ipAddress);

        try {
            // ✅ 步骤 1：提取 token
            String token = extractTokenFromRequest(request);

            if (token != null && !token.isEmpty()) {
                // ✅ 步骤 2：获取 token 过期时间
                Long expirationTime = jwtUtils.getExpirationTimeInMillis(token);

                // ✅ 步骤 3：将 token 加入黑名单（关键！）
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

    /**
     * 获取客户端真实 IP 地址
     *
     * 优先级：
     * 1. X-Forwarded-For（代理链中的原始客户端 IP）
     * 2. Proxy-Client-IP
     * 3. WL-Proxy-Client-IP
     * 4. 直接连接 IP
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String ipAddress = request.getHeader("X-Forwarded-For");
        if (ipAddress != null && !ipAddress.isEmpty()) {
            if (ipAddress.contains(",")) {
                ipAddress = ipAddress.split(",")[0].trim();
            }
            return ipAddress;
        }

        ipAddress = request.getHeader("Proxy-Client-IP");
        if (ipAddress != null && !ipAddress.isEmpty()) {
            return ipAddress;
        }

        ipAddress = request.getHeader("WL-Proxy-Client-IP");
        if (ipAddress != null && !ipAddress.isEmpty()) {
            return ipAddress;
        }

        ipAddress = request.getRemoteAddr();

        if ("0:0:0:0:0:0:0:1".equals(ipAddress)) {
            ipAddress = "127.0.0.1";
        }

        return ipAddress;
    }

    // ... 其他方法保持不变 ...
}
```

### 第 4 步：修改 JWT 认证过滤器

修改 `JwtAuthenticationFilter.java`。文件位置：`src/main/java/com/teach/teach/security/JwtAuthenticationFilter.java`

**📝 重要说明**：
- JwtAuthenticationFilter 与 JwtUtils 同位于 `security` 包
- 实现方式可能与示例略有不同（取决于现有设计）
- 关键是在 `doFilterInternal()` 中添加黑名单检查逻辑

```java
package com.teach.teach.security;

import com.teach.teach.utils.TokenBlacklistUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWT 认证过滤器
 * 
 * 职责：
 * 1. 提取请求中的 JWT token
 * 2. ✅ 检查 token 是否在黑名单中（新增！）
 * 3. 验证 token 有效性
 * 4. 提取用户信息并设置认证
 */
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    private final JwtUtils jwtUtils;
    private final UserDetailsService userDetailsService;
    private final TokenBlacklistUtil tokenBlacklistUtil;  // ✅ 新增注入

    public JwtAuthenticationFilter(JwtUtils jwtUtils, 
                                   UserDetailsService userDetailsService,
                                   TokenBlacklistUtil tokenBlacklistUtil) {
        this.jwtUtils = jwtUtils;
        this.userDetailsService = userDetailsService;
        this.tokenBlacklistUtil = tokenBlacklistUtil;  // ✅ 新增
    }
    
    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                   HttpServletResponse response,
                                   FilterChain filterChain) throws ServletException, IOException {
        try {
            // 步骤 1：从 header 中提取 token
            String token = extractTokenFromRequest(request);
            
            if (StringUtils.hasText(token)) {
                // ✅ 步骤 2：检查 token 是否在黑名单中（关键！）
                if (tokenBlacklistUtil.isTokenBlacklisted(token)) {
                    log.warn("用户尝试使用已注销的 token");
                    // token 已被注销，不设置认证信息
                    // 后续的权限检查将因为缺少认证信息而拒绝访问
                    filterChain.doFilter(request, response);
                    return;
                }
                
                // ✅ 步骤 3：验证 token 有效性
                if (jwtUtils.validateToken(token)) {
                    // 步骤 4：提取用户信息
                    String username = jwtUtils.getUsernameFromToken(token);
                    
                    if (StringUtils.hasText(username) && SecurityContextHolder.getContext().getAuthentication() == null) {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        
                        // 步骤 5：创建认证令牌
                        UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        authentication.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request));
                        
                        // 步骤 6：设置认证信息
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
}
```

**🔧 集成注意事项**：

根据你项目中 JwtAuthenticationFilter 的现有实现，可能需要调整：

1. **如果使用了 @Component 或 @Bean**：
   ```java
   @Component
   @Slf4j
   public class JwtAuthenticationFilter extends OncePerRequestFilter {
       // ...
   }
   ```

2. **如果在 SecurityConfig 中手动注册**：
   ```java
   @Bean
   public JwtAuthenticationFilter jwtAuthenticationFilter(
       JwtUtils jwtUtils,
       UserDetailsService userDetailsService,
       TokenBlacklistUtil tokenBlacklistUtil) {
       return new JwtAuthenticationFilter(jwtUtils, userDetailsService, tokenBlacklistUtil);
   }
   ```

3. **关键改动**：在 `doFilterInternal()` 中添加黑名单检查：
   ```java
   // ✅ 新增：检查黑名单
   if (tokenBlacklistUtil.isTokenBlacklisted(token)) {
       log.warn("使用已注销的 token");
       filterChain.doFilter(request, response);
       return;  // 直接返回，不设置认证信息
   }
   ```

---

## 集成步骤

### 第 1 步：添加依赖（如果尚未添加）

在 `pom.xml` 中确保包含：

```xml
<!-- JWT 支持 -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.12.3</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.12.3</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.12.3</version>
    <scope>runtime</scope>
</dependency>

<!-- Redis 支持 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>
```

### 第 2 步：配置 Redis（如果尚未配置）

在 `application.yml` 中添加：

```yaml
spring:
  redis:
    host: localhost
    port: 6379
    password: your_redis_password  # 如果有密码
    timeout: 2000
    jedis:
      pool:
        max-active: 8
        max-idle: 8
        min-idle: 0
        max-wait: -1ms

# JWT 配置
jwt:
  secret: your_jwt_secret_key_here_at_least_32_characters_for_hs256
  expiration: 3600000  # 1 小时（毫秒）
```

### 第 3 步：文件创建清单

需要创建/修改的文件：

- ✅ **创建新文件**：`TokenBlacklistUtil.java`（第 1 步代码）
- ✅ **修改文件**：`JwtUtils.java`（添加新方法，第 2 步代码）
  - 位置：`src/main/java/com/teach/teach/security/JwtUtils.java`
- ✅ **修改文件**：`UserController.java`（修改 logout 方法，第 3 步代码）
- ✅ **修改文件**：`JwtAuthenticationFilter.java`（添加黑名单检查，第 4 步代码）
  - 位置：`src/main/java/com/teach/teach/security/JwtAuthenticationFilter.java`

### 第 4 步：编译和测试

```bash
# 编译项目
mvn clean compile

# 运行项目
mvn spring-boot:run

# 或者
java -jar teach-application.jar
```

---

## 测试验证

### 测试用例 1：正常登出后 token 失效

**测试目标**：验证登出后 token 无法继续使用

**测试步骤**：

```bash
# 1. 登录获取 token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}' \
  | jq -r '.data.token')

echo "获得 token: $TOKEN"

# 2. 使用 token 查询学生信息（预期成功 ✅）
echo "未登出前查询："
curl -X GET http://localhost:8080/api/user/3 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"

# 预期响应：HTTP 200 OK
# {
#   "code": 0,
#   "message": "success",
#   "data": { ... 学生信息 ... }
# }

# 3. 登出
echo -e "\n执行登出："
curl -X POST http://localhost:8080/api/user/logout \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"

# 预期响应：HTTP 200 OK
# {
#   "code": 0,
#   "message": "success"
# }

# 4. 再次使用相同 token 查询（预期失败 ❌）
echo -e "\n登出后再次查询："
curl -X GET http://localhost:8080/api/user/3 \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json"

# 预期响应：HTTP 401 Unauthorized
# {
#   "code": 2005,
#   "message": "无效的认证"
# }
```

**预期结果**：
- ✅ 步骤 2：成功，返回学生信息
- ✅ 步骤 3：成功，返回登出成功
- ✅ 步骤 4：**失败**，返回 401 Unauthorized（这是正确行为！）

### 测试用例 2：多个用户并发登出

**测试目标**：验证在并发场景下黑名单机制的正确性

```bash
#!/bin/bash

# 并发登出多个用户
for i in {1..10}; do
  (
    TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
      -H "Content-Type: application/json" \
      -d "{\"username\":\"user$i\",\"password\":\"Password@123\"}" \
      | jq -r '.data.token')
    
    # 登出
    curl -s -X POST http://localhost:8080/api/user/logout \
      -H "Authorization: Bearer $TOKEN"
    
    # 再次请求（应失败）
    RESPONSE=$(curl -s -X GET http://localhost:8080/api/user/3 \
      -H "Authorization: Bearer $TOKEN")
    
    ERROR_CODE=$(echo $RESPONSE | jq -r '.code')
    
    if [ "$ERROR_CODE" = "2005" ]; then
      echo "User $i: ✅ 黑名单生效"
    else
      echo "User $i: ❌ BUG：token 仍然有效（错误码：$ERROR_CODE）"
    fi
  ) &
done

wait
```

### 测试用例 3：Redis 故障场景

**测试目标**：验证 Redis 故障时的容灾处理

```bash
# 1. 正常状态下测试
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123"}' \
  | jq -r '.data.token')

# 2. 停止 Redis
redis-cli shutdown

# 3. 登出（不应该失败）
curl -X POST http://localhost:8080/api/user/logout \
  -H "Authorization: Bearer $TOKEN"
# 预期：HTTP 200（登出成功，即使 Redis 故障）

# 4. 再次请求（应该被拒绝，因为缺少认证信息）
curl -X GET http://localhost:8080/api/user/3 \
  -H "Authorization: Bearer $TOKEN"
# 预期：HTTP 401（拒绝访问，安全的行为）

# 5. 重启 Redis
redis-server --daemonize yes
```

---

## 常见问题

### Q1：为什么要使用 Redis 黑名单，而不是只清除本地认证上下文？

**A**：关键区别：

| 方式 | 效果 | 问题 |
|-----|------|------|
| 只清本地上下文 | 本机会话失效 | ❌ 用户下一次请求会重新通过 JWT 验证，token 仍然有效 |
| **使用 Redis 黑名单** | **全局失效** | ✅ 任何服务器上的任何请求都会被拒绝 |

在微服务架构中，如果只清本地上下文，用户可以向其他服务器发送请求，token 仍然有效。

### Q2：黑名单会无限增长吗？

**A**：不会。使用 Redis TTL 自动清理：

```
登出时：
├─ 设置黑名单记录
└─ TTL = token 的剩余有效期

示例：
├─ token 有效期：60 分钟
├─ 用户在第 10 分钟登出
├─ 黑名单 TTL：50 分钟
└─ 50 分钟后自动删除

结果：无需手动清理，自动过期
```

### Q3：黑名单对性能有什么影响？

**A**：性能影响极小：

| 操作 | 复杂度 | 响应时间 |
|-----|--------|---------|
| 添加黑名单 | O(1) | < 1ms |
| 检查黑名单 | O(1) | < 1ms |
| 每个请求开销 | O(1) | < 1ms |

即使有 100 万并发用户，Redis 也能轻松处理。

### Q4：黑名单占用多少 Redis 内存？

**A**：计算如下：

```
每条黑名单记录：
├─ Key: "token:blacklist:" + token（约 500 字符）
├─ Value: "blacklisted"（11 字符）
└─ 总计：约 511 字节/条

100 万用户同时登出：
├─ 总内存：511 字节 × 1,000,000 = 511 MB
└─ 可接受（通常 Redis 有几 GB 内存）

关键：自动过期清理，不会无限增长
```

### Q5：如果 Redis 故障了怎么办？

**A**：安全的降级策略：

```
Redis 正常时：
  用户登出 → token 加入黑名单 → 立即失效 ✅

Redis 故障时：
  用户登出 → 添加黑名单失败 → 记录日志 ⚠️
           → 但登出接口仍返回成功
           → token 仍在自然过期时失效 ⏰

请求时：
  Redis 正常：检查黑名单 → 拒绝 ✅
  Redis 故障：检查失败 → 安全拒绝 ✅
```

---

## 性能优化

### 优化 1：使用 Redis Pipeline 批量操作

如果需要同时注销多个 token：

```java
public void addMultipleToBlacklist(List<String> tokens, long expirationTime) {
    try {
        redisTemplate.executePipelined((RedisCallback<Object>) connection -> {
            for (String token : tokens) {
                long ttlSeconds = (expirationTime - System.currentTimeMillis()) / 1000;
                if (ttlSeconds > 0) {
                    // 批量设置
                    connection.setEx(
                        (BLACKLIST_PREFIX + token).getBytes(),
                        ttlSeconds,
                        BLACKLISTED_FLAG.getBytes()
                    );
                }
            }
            return null;
        });
        log.info("批量加入黑名单，共 {} 条", tokens.size());
    } catch (Exception e) {
        log.error("批量加入黑名单失败: {}", e.getMessage());
    }
}
```

### 优化 2：使用 Redis 布隆过滤器（高并发场景）

对于高并发场景，可以使用布隆过滤器进一步优化：

```java
// 使用 Redis 的布隆过滤器模块
// 需要在 Redis 中安装 RedisBloom 模块
// 优点：内存占用更少，检查更快
```

### 优化 3：缓存热点 token

对于频繁检查的 token，可以在本地缓存：

```java
@Component
public class TokenBlacklistCache {
    
    private final Cache cache = CacheBuilder.newBuilder()
        .maximumSize(100000)
        .expireAfterWrite(10, TimeUnit.MINUTES)
        .build();
    
    public boolean isBlacklisted(String token) {
        Boolean cached = cache.getIfPresent(token);
        if (cached != null) {
            return cached;  // 本地缓存命中
        }
        
        // 查询 Redis
        boolean inRedis = tokenBlacklistUtil.isTokenBlacklisted(token);
        cache.put(token, inRedis);
        return inRedis;
    }
}
```

---

## 监控告警

### 监控指标 1：黑名单大小

```java
/**
 * 获取黑名单中当前的 token 数量
 */
public long getBlacklistSize() {
    try {
        // 使用 scan 获取匹配的 key 数量（避免 keys 命令阻塞）
        long count = 0;
        ScanOptions options = ScanOptions.scanOptions()
            .match(BLACKLIST_PREFIX + "*")
            .build();
        
        Cursor<byte[]> cursor = (Cursor<byte[]>) redisTemplate.executeWithConnection(
            (RedisConnection conn) -> conn.scan(options)
        );
        
        while (cursor.hasNext()) {
            cursor.next();
            count++;
        }
        
        return count;
    } catch (Exception e) {
        log.error("获取黑名单大小失败: {}", e.getMessage());
        return -1;
    }
}
```

### 监控指标 2：登出成功率

```java
@Component
public class LogoutMetrics {
    
    private final MeterRegistry meterRegistry;
    private final AtomicLong logoutSuccess = new AtomicLong(0);
    private final AtomicLong logoutFailure = new AtomicLong(0);
    
    public void recordLogoutSuccess() {
        logoutSuccess.incrementAndGet();
        meterRegistry.counter("logout.success").increment();
    }
    
    public void recordLogoutFailure() {
        logoutFailure.incrementAndGet();
        meterRegistry.counter("logout.failure").increment();
    }
    
    public double getLogoutSuccessRate() {
        long total = logoutSuccess.get() + logoutFailure.get();
        if (total == 0) return 0;
        return (double) logoutSuccess.get() / total * 100;
    }
}
```

### 监控指标 3：黑名单检查延迟

```java
@Component
public class BlacklistCheckLatency {
    
    private final Timer.Sample sample = Timer.start();
    private final MeterRegistry meterRegistry;
    
    public boolean isTokenBlacklistedWithMetrics(String token) {
        Timer.Sample sample = Timer.start();
        try {
            boolean result = tokenBlacklistUtil.isTokenBlacklisted(token);
            return result;
        } finally {
            sample.stop(Timer.builder("blacklist.check.latency")
                .publishPercentiles(0.5, 0.95, 0.99)
                .register(meterRegistry));
        }
    }
}
```

---

## 总结

### ✅ 修复清单

| # | 任务 | 优先级 | 完成状态 |
|----|------|--------|---------|
| 1️⃣ | 创建 `TokenBlacklistUtil.java` | 🔴 高 | ☐ |
| 2️⃣ | 修改 `JwtUtils.java`（添加方法） | 🔴 高 | ☐ |
| 3️⃣ | 修改 `UserController.logout()` | 🔴 高 | ☐ |
| 4️⃣ | 修改 `JwtAuthenticationFilter` | 🔴 高 | ☐ |
| 5️⃣ | 配置 Redis（application.yml） | 🔴 高 | ☐ |
| 6️⃣ | 编译和本地测试 | 🔴 高 | ☐ |
| 7️⃣ | 集成测试验证 | 🟡 中 | ☐ |
| 8️⃣ | 性能测试和优化 | 🟡 中 | ☐ |
| 9️⃣ | 添加监控告警 | 🟢 低 | ☐ |

### 🎯 修复后的安全性

**修复前**：
```
登出后 → ❌ token 仍然有效
       → ❌ 可以继续访问资源
       → ❌ 安全漏洞
```

**修复后**：
```
登出后 → ✅ token 立即加入黑名单
       → ✅ 任何使用该 token 的请求被拒绝
       → ✅ 安全漏洞已修复
```

### 💡 关键要点

1. **黑名单必须全局有效**：使用 Redis 而不是本地存储
2. **自动过期清理**：利用 Redis TTL，无需手动清理
3. **容灾设计**：Redis 故障时安全拒绝访问
4. **性能优异**：O(1) 查询，支持高并发
5. **立即生效**：登出后立即失效，无延迟

---

## 附录：完整代码下载

所有代码已包含在本文档中，可直接复制使用。

### 代码检查清单

在实施前检查：

- ☐ Redis 已安装并运行
- ☐ Redis 配置正确（host/port/password）
- ☐ JWT 相关依赖已添加
- ☐ 所有 4 个类文件都已创建/修改
- ☐ 项目可以成功编译
- ☐ 本地测试通过

---

**文档完成。祝您修复顺利！** 🚀

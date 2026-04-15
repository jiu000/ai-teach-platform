# 异常处理规范与 UserService 改造指南

## 目录
1. [问题分析](#问题分析)
2. [异常处理架构](#异常处理架构)
3. [为什么要使用 BusinessException](#为什么要使用-businessexception)
4. [改造后的 UserService 实现](#改造后的-userservice-实现)
5. [常见场景对应的异常和错误码](#常见场景对应的异常和错误码)
6. [集成指南](#集成指南)

---

## 问题分析

### ❌ 当前问题

在之前生成的 `UserService` 实现中，异常处理方式如下：

```java
throw new IllegalArgumentException("用户不存在");
```

这种做法存在以下问题：

| 问题 | 影响 |
|:---|:---|
| **没有状态码** | 前端无法区分不同的错误类型（参数错误 vs 业务错误） |
| **绕过全局异常处理** | 异常直接抛出给 Spring MVC，由默认异常处理器处理 |
| **丢失业务语义** | 仅返回通用的 HTTP 500 错误，无法精确定位问题 |
| **无法统一响应格式** | 不同的异常类型返回格式不统一 |
| **不利于前端处理** | 前端无法根据错误码进行不同的 UI 提示 |

### 响应对比

#### ❌ 使用 IllegalArgumentException

```
请求：GET /api/user/info
响应（500 Internal Server Error）：
{
    "timestamp": "2026-01-28T00:21:00",
    "status": 500,
    "error": "Internal Server Error",
    "message": "用户不存在"
}
```

**问题**：
- 前端无法识别这是"用户不存在"还是"系统错误"
- HTTP 状态码是 500（服务器错误），但实际是业务错误

#### ✅ 使用 BusinessException

```
请求：GET /api/user/info
响应（200 OK）：
{
    "code": 1007,
    "message": "账号不存在",
    "data": null
}
```

**优点**：
- 返回统一的 R 格式
- 包含业务错误码 1007
- HTTP 200 表示请求处理完成（无网络/系统错误）
- 前端可根据 code 做针对性处理

---

## 异常处理架构

### 整体流程图

```
┌─────────────────────────────────────────────────┐
│              Controller Layer                   │
│  调用 Service 方法                              │
└────────────────────┬────────────────────────────┘
                     │
        ┌────────────┴────────────┐
        │                         │
        ▼                         ▼
    正常返回                  抛出异常
        │                         │
        ├─ R.success()        ┌───┴───┐
        │                    │         │
        │             IllegalArg   BusinessException
        │             Exception    │
        │             (❌ 旧方式)  (✅ 新方式)
        │                    │         │
        │                    ▼         ▼
        │              全局异常处理器
        │              GlobalExceptionHandler
        │                    │
        │                    ├─ 返回 R.error()
        │                    │
        └────────┬───────────┘
                 │
                 ▼
        前端接收到统一 R 格式响应
```

### 全局异常处理器工作流程

```
异常被抛出
    │
    ▼
GlobalExceptionHandler 捕获
    │
    ├─ BusinessException? 
    │  │  ├─ YES → 返回 R.error(code, message)
    │  │  └─ NO  → 继续检查
    │  │
    │  ├─ BadCredentialsException?
    │  │  ├─ YES → 返回 R.error(RC.USER_CREDENTIALS_ERROR)
    │  │  └─ NO  → 继续检查
    │  │
    │  ├─ AuthenticationException?
    │  │  ├─ YES → 返回 R.error(RC.USER_NOT_LOGIN)
    │  │  └─ NO  → 继续检查
    │  │
    │  ├─ MethodArgumentNotValidException?
    │  │  ├─ YES → 返回 R.error(RC.PARAM_ERROR)
    │  │  └─ NO  → 继续检查
    │  │
    │  └─ Exception (默认)
    │     └─ 返回 R.error(RC.SYSTEM_ERROR)
    │
    ▼
返回给前端统一格式的 R<Void>
```

---

## 为什么要使用 BusinessException

### 1. 【错误码管理】统一的错误码系统

**BusinessException 支持**：

```java
// 方式一：使用 RC 枚举（推荐）
throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);

// 方式二：使用自定义错误码
throw new BusinessException(1007, "账号不存在");

// 方式三：使用消息（自动使用 RC.ERROR 错误码）
throw new BusinessException("账号不存在");
```

**全局异常处理器会自动提取并返回**：

```java
@ExceptionHandler(BusinessException.class)
public R<Void> handleBusinessException(BusinessException e) {
    log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
    return R.error(e.getCode(), e.getMessage());
}
```

### 2. 【响应规范化】所有异常都返回统一的 R 格式

**使用 IllegalArgumentException 的问题**：

```
HTTP Response:
HTTP/1.1 500 Internal Server Error
Content-Type: application/json

{
    "timestamp": "2026-01-28T00:21:00.000Z",
    "status": 500,
    "error": "Internal Server Error",
    "message": "用户不存在",
    "path": "/api/user/info"
}
```

**使用 BusinessException 的好处**：

```
HTTP Response:
HTTP/1.1 200 OK
Content-Type: application/json

{
    "code": 1007,
    "message": "账号不存在",
    "data": null,
    "success": false
}
```

### 3. 【前端处理】便于前端针对不同错误进行处理

**前端可以根据错误码做不同的处理**：

```javascript
// 前端 TypeScript 示例
axios.post('/api/user/info').then(response => {
    const { code, message, data } = response.data;
    
    if (code === 1007) {
        // 账号不存在 → 显示"请先注册"提示，跳转到注册页面
        showToast('账号不存在，请先注册');
        router.push('/register');
    } else if (code === 1003) {
        // 用户名或密码错误 → 显示"密码错误"提示
        showToast('密码错误，请重试');
    } else if (code === 2002) {
        // Token 过期 → 自动刷新 Token
        refreshToken();
    } else if (code === 1005) {
        // 账号被禁用 → 显示"账号异常"提示
        showToast('账号已被禁用，请联系管理员');
    }
});
```

### 4. 【日志记录】更好的错误日志追踪

**BusinessException 支持链式异常信息**：

```java
try {
    // 数据库操作
    User user = userMapper.selectById(userId);
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
} catch (DataAccessException dae) {
    log.error("数据库访问错误", dae);
    throw new BusinessException("数据库异常", dae);
}
```

**全局异常处理器会记录**：

```
[WARN] 业务异常: code=1007, message=账号不存在
[ERROR] 系统不可预知异常: java.sql.SQLException: ...
```

### 5. 【一致性】与现有系统设计保持一致

您的项目已经有：
- ✅ `BusinessException` 异常类
- ✅ `GlobalExceptionHandler` 全局异常处理器
- ✅ `RC` 错误码枚举
- ✅ `R` 统一响应格式

**为什么还要用 IllegalArgumentException？** ❌ 不一致！

---

## 改造后的 UserService 实现

### 第一步：导入相关类

```java
import com.teach.teach.exception.BusinessException;
import com.teach.teach.common.RC;
```

### 第二步：修改异常抛出方式

#### 原始代码（❌ 不推荐）

```java
@Override
public UserInfoDTO getUserInfo(String username) {
    User user = getUserFromCacheOrDb(username);
    if (user == null) {
        throw new IllegalArgumentException("用户不存在");
    }
    return convertToUserInfoDTO(user);
}
```

#### 改造后的代码（✅ 推荐）

```java
@Override
public UserInfoDTO getUserInfo(String username) {
    User user = getUserFromCacheOrDb(username);
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    return convertToUserInfoDTO(user);
}
```

### 完整的异常处理规范

#### 【用户不存在】场景

```java
private User getUserByUsername(String username) {
    LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(User::getUsername, username)
            .isNull(User::getDeletedAt);
    
    User user = this.getOne(queryWrapper);
    if (user == null) {
        // ✅ 使用 BusinessException + RC.USER_ACCOUNT_NOT_EXIST
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    return user;
}
```

#### 【用户已存在】场景

```java
@Override
public boolean usernameExists(String username) {
    LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(User::getUsername, username)
            .isNull(User::getDeletedAt);
    
    long count = this.count(queryWrapper);
    if (count > 0) {
        // ✅ 使用 BusinessException + RC.USER_ACCOUNT_ALREADY_EXIST
        throw new BusinessException(RC.USER_ACCOUNT_ALREADY_EXIST);
    }
    return count > 0;
}
```

#### 【密码错误】场景

```java
@Override
@Transactional
public void changePassword(String username, ChangePasswordDTO changePasswordDTO) {
    changePasswordDTO.validate();
    
    User user = getUserByUsername(username);
    
    if (!passwordEncoder.matches(changePasswordDTO.oldPassword(), user.getPasswordHash())) {
        log.warn("用户 {} 输入的旧密码不正确", username);
        // ✅ 这里应该使用什么错误码？
        // 选项1：RC.USER_CREDENTIALS_ERROR（与登录失败一致）
        // 选项2：自定义新错误码（如 OLD_PASSWORD_ERROR）
        throw new BusinessException(RC.USER_CREDENTIALS_ERROR);
    }
    
    // ... 其他逻辑
}
```

#### 【账户被禁用】场景

```java
@Override
public void checkUserStatus(String username) {
    User user = getUserByUsername(username);
    
    if (user.getStatus() != null) {
        switch (user.getStatus()) {
            case DISABLED:
                // ✅ RC.USER_ACCOUNT_DISABLE
                throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
            case LOCKED:
                // ✅ RC.USER_ACCOUNT_LOCKED
                throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
            case INACTIVE:
                // ✅ RC.USER_PENDING_REVIEW（或自定义）
                throw new BusinessException(RC.USER_PENDING_REVIEW);
            case ACTIVE:
                break;
            default:
                // ✅ RC.SYSTEM_ERROR
                throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }
}
```

#### 【密码过期】场景

```java
@Override
public void checkUserStatus(String username) {
    User user = getUserByUsername(username);
    
    if (isPasswordExpired(username)) {
        log.warn("用户 {} 密码已过期", username);
        // ✅ RC.USER_CREDENTIALS_EXPIRED
        throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED);
    }
}
```

---

## 常见场景对应的异常和错误码

### UserService 中的异常映射表

| 场景 | 错误码 | 使用方式 | 说明 |
|:---|:---|:---|:---|
| 用户不存在 | `USER_ACCOUNT_NOT_EXIST` (1007) | `new BusinessException(RC.USER_ACCOUNT_NOT_EXIST)` | 查询用户时未找到 |
| 用户已存在 | `USER_ACCOUNT_ALREADY_EXIST` (1008) | `new BusinessException(RC.USER_ACCOUNT_ALREADY_EXIST)` | 注册/创建用户时重复 |
| 密码错误 | `USER_CREDENTIALS_ERROR` (1003) | `new BusinessException(RC.USER_CREDENTIALS_ERROR)` | 修改密码时旧密码不匹配 |
| 密码过期 | `USER_CREDENTIALS_EXPIRED` (1004) | `new BusinessException(RC.USER_CREDENTIALS_EXPIRED)` | 登陆/操作前检查密码有效期 |
| 账户被禁用 | `USER_ACCOUNT_DISABLE` (1005) | `new BusinessException(RC.USER_ACCOUNT_DISABLE)` | 账户状态检查 |
| 账户被锁定 | `USER_ACCOUNT_LOCKED` (1006) | `new BusinessException(RC.USER_ACCOUNT_LOCKED)` | 登陆失败次数过多 |
| 参数校验失败 | `PARAM_ERROR` (400) | `throw new IllegalArgumentException(...)` | 验证 DTO 内容时 |
| 邮箱已被注册 | `EMAIL_EXIST` (3002) | `new BusinessException(RC.EMAIL_EXIST)` | 检查邮箱重复时 |
| 系统异常 | `SYSTEM_ERROR` (9000) | `new BusinessException(RC.SYSTEM_ERROR)` | 数据库异常等系统级错误 |

---

## 改造后的完整 UserServiceImpl

### 核心改造要点

以下是需要修改的关键方法：

#### 1. getUserInfo 方法

```java
@Override
public UserInfoDTO getUserInfo(String username) {
    try {
        User user = getUserFromCacheOrDb(username);
        return convertToUserInfoDTO(user);
    } catch (BusinessException e) {
        throw e;  // 业务异常直接抛出，由全局异常处理器处理
    } catch (Exception e) {
        log.error("获取用户信息异常: {}", e.getMessage());
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

#### 2. getUserByUsername 方法（私有辅助方法）

```java
private User getUserByUsername(String username) {
    LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
    queryWrapper.eq(User::getUsername, username)
            .isNull(User::getDeletedAt);
    
    User user = this.getOne(queryWrapper);
    if (user == null) {
        throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    }
    return user;
}
```

#### 3. changePassword 方法

```java
@Override
@Transactional
public void changePassword(String username, ChangePasswordDTO changePasswordDTO) {
    try {
        changePasswordDTO.validate();
    } catch (IllegalArgumentException e) {
        // 数据校验异常，由全局异常处理器处理
        throw new BusinessException(RC.PARAM_ERROR.getCode(), e.getMessage());
    }
    
    User user = getUserByUsername(username);  // 已在 getUserByUsername 中抛出异常
    
    if (!passwordEncoder.matches(changePasswordDTO.oldPassword(), user.getPasswordHash())) {
        log.warn("用户 {} 输入的旧密码不正确", username);
        throw new BusinessException(RC.USER_CREDENTIALS_ERROR);
    }
    
    String newPasswordHash = passwordEncoder.encode(changePasswordDTO.newPassword());
    user.setPasswordHash(newPasswordHash);
    user.setUpdatedAt(LocalDateTime.now());
    this.updateById(user);
    
    clearUserCache(username);
    clearRefreshTokenFromRedis(username);
    
    log.info("用户 {} 密码已修改，已清除相关令牌", username);
}
```

#### 4. checkUserStatus 方法

```java
@Override
public void checkUserStatus(String username) {
    User user = getUserByUsername(username);
    
    // 检查登录失败次数
    String failureKey = REDIS_LOGIN_FAILURE_PREFIX + username;
    Object failures = redisTemplate.opsForValue().get(failureKey);
    int failureCount = failures == null ? 0 : Integer.parseInt(failures.toString());
    
    if (failureCount >= MAX_LOGIN_FAILURES) {
        log.warn("用户 {} 登录失败次数过多，账户已锁定", username);
        throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
    }
    
    // 检查账户状态
    if (user.getStatus() != null) {
        switch (user.getStatus()) {
            case DISABLED:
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
        throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED);
    }
}
```

#### 5. usernameExists 方法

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
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

#### 6. emailExists 方法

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
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

---

## 集成指南

### 步骤 1：在原 UserService 实现中进行修改

需要修改的文件：`src/main/java/com/teach/teach/service/impl/UserServiceImpl.java`

**变更清单**：

```diff
import com.teach.teach.exception.BusinessException;  // ← 新增导入
import com.teach.teach.common.RC;                    // ← 新增导入

// 将所有的 IllegalArgumentException 改为 BusinessException

❌ throw new IllegalArgumentException("用户不存在");
✅ throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);

❌ throw new IllegalArgumentException("用户已存在");
✅ throw new BusinessException(RC.USER_ACCOUNT_ALREADY_EXIST);

❌ throw new IllegalArgumentException("旧密码错误");
✅ throw new BusinessException(RC.USER_CREDENTIALS_ERROR);

❌ throw new IllegalArgumentException("密码已过期");
✅ throw new BusinessException(RC.USER_CREDENTIALS_EXPIRED);

❌ throw new IllegalArgumentException("账户已被禁用");
✅ throw new BusinessException(RC.USER_ACCOUNT_DISABLE);

❌ throw new IllegalArgumentException("账户已被锁定");
✅ throw new BusinessException(RC.USER_ACCOUNT_LOCKED);
```

### 步骤 2：验证全局异常处理器

确保 `GlobalExceptionHandler` 中已有 `BusinessException` 的处理器：

```java
@ExceptionHandler(BusinessException.class)
public R<Void> handleBusinessException(BusinessException e) {
    log.warn("业务异常: code={}, message={}", e.getCode(), e.getMessage());
    return R.error(e.getCode(), e.getMessage());
}
```

### 步骤 3：测试验证

#### 测试用例 1：用户不存在

```bash
# 请求
curl -X GET "http://localhost:8080/api/user/info" \
  -H "Authorization: Bearer <token>" \

# 预期响应
{
    "code": 1007,
    "message": "账号不存在",
    "data": null,
    "success": false
}
```

#### 测试用例 2：密码错误

```bash
# 请求
curl -X POST "http://localhost:8080/api/user/change-password" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "oldPassword": "wrongpassword",
    "newPassword": "NewPassword@123",
    "confirmPassword": "NewPassword@123"
  }'

# 预期响应
{
    "code": 1003,
    "message": "用户名或密码错误",
    "data": null,
    "success": false
}
```

#### 测试用例 3：参数校验失败

```bash
# 请求（新密码格式不符）
curl -X POST "http://localhost:8080/api/user/change-password" \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <token>" \
  -d '{
    "oldPassword": "CurrentPassword@123",
    "newPassword": "123",
    "confirmPassword": "123"
  }'

# 预期响应（由 GlobalExceptionHandler 的 @Valid 检查处理）
{
    "code": 400,
    "message": "新密码长度需在8-20个字符之间",
    "data": null,
    "success": false
}
```

---

## 常见问题

### Q1：为什么有些地方还要用 IllegalArgumentException？

**A**：在 DTO 校验时仍可使用 `IllegalArgumentException`，因为 `@Valid` 注解会自动捕获并由 `GlobalExceptionHandler` 处理。

```java
public record ChangePasswordDTO(...) {
    public void validate() {
        if (!newPassword.equals(confirmPassword)) {
            // 这里用 IllegalArgumentException 可以
            throw new IllegalArgumentException("两次输入的新密码不一致");
        }
    }
}
```

**但推荐改为**：

```java
throw new BusinessException(
    RC.PARAM_ERROR.getCode(), 
    "两次输入的新密码不一致"
);
```

### Q2：如何自定义新的错误码？

**A**：在 `RC` 枚举中添加新的错误码。

```java
@Getter
public enum RC {
    // ... 现有错误码 ...
    
    // 新增：用户相关
    OLD_PASSWORD_ERROR(1011, "旧密码错误"),
    NEW_PASSWORD_SAME_AS_OLD(1012, "新密码不能与旧密码相同"),
    
    // 新增：邮件相关
    EMAIL_SEND_FAILED(5001, "邮件发送失败"),
    VERIFICATION_CODE_EXPIRED(5002, "验证码已过期"),
}
```

### Q3：如何在 catch 块中处理异常？

**A**：业务异常直接抛出，系统异常转换为 BusinessException。

```java
@Override
public void someMethod() {
    try {
        // 业务操作
        doSomething();
    } catch (BusinessException e) {
        // 业务异常直接抛出，让全局异常处理器处理
        throw e;
    } catch (DataAccessException e) {
        // 系统异常转换
        log.error("数据库异常", e);
        throw new BusinessException(RC.DATABASE_ERROR);
    } catch (Exception e) {
        // 未知异常
        log.error("未知异常", e);
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

### Q4：UserDetailsService 中的异常也要改吗？

**A**：**是的，也要改**。UserDetailsService 中的异常处理应该与 UserService 保持一致。

```java
@Override
public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
    User user = userMapper.selectOne(
        new LambdaQueryWrapper<User>()
            .eq(User::getUsername, username)
            .isNull(User::getDeletedAt)
    );
    
    if (user == null) {
        // ✅ 使用 UsernameNotFoundException（Spring Security 规范）
        throw new UsernameNotFoundException("用户不存在");
    }
    
    // 或者使用 BusinessException（如果需要统一处理）
    // throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
    
    return convertToUserDetails(user);
}
```

> **注意**：`UserDetailsService.loadUserByUsername()` 的规范是抛出 `UsernameNotFoundException`，所以这里不改为 `BusinessException`。但如果您想统一，可以在 `GlobalExceptionHandler` 中添加对 `UsernameNotFoundException` 的处理。

---

## 总结

### 改造前后对比

| 方面 | 改造前 ❌ | 改造后 ✅ |
|:---|:---|:---|
| **异常类型** | IllegalArgumentException | BusinessException |
| **错误码** | 无（只有 HTTP 500） | RC 枚举定义的错误码 |
| **响应格式** | Spring MVC 默认格式 | 统一的 R 格式 |
| **HTTP 状态码** | 500（服务器错误） | 200（正常处理） |
| **前端处理** | 难以区分错误类型 | 根据错误码精确处理 |
| **日志记录** | 低效 | 清晰的业务异常日志 |
| **系统一致性** | 不统一 | 与现有系统一致 |

### 立即行动清单

- [ ] 1. 在 UserServiceImpl 中添加导入：`BusinessException` 和 `RC`
- [ ] 2. 将所有 `IllegalArgumentException` 改为 `BusinessException`
- [ ] 3. 为每个异常选择合适的 `RC` 错误码
- [ ] 4. 运行单元测试验证异常处理
- [ ] 5. 在 Apifox 中测试各个异常场景
- [ ] 6. 更新 API 文档中的响应示例

---

这样改造后，您的 UserService 就能完美集成到现有的异常处理体系中，提供更好的用户体验和开发体验！ 🎉


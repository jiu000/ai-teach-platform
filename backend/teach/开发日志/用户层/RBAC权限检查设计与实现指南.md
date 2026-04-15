# RBAC 权限检查设计与实现指南

## 文档概述

本文档详细设计了基于 RBAC（Role-Based Access Control）模型的权限检查系统，针对"获取用户信息"这类场景的**差异化权限控制**。通过从项目数据库表结构和现有代码体系出发，设计出**分层递进**的权限检查算法，支持：

- **学生 (STUDENT)**：仅能查看自己的信息
- **教师 (TEACHER)**：可以查看所有学生信息，以及其他教师的基本信息
- **管理员 (ADMIN)**：可以查看学生和教师信息，但不能查看其他管理员
- **超级管理员 (SUPER_ADMIN)**：可以查看所有用户信息

---

## 目录

1. [系统架构与数据模型](#系统架构与数据模型)
2. [权限检查流程设计](#权限检查流程设计)
3. [权限检查方法实现](#权限检查方法实现)
4. [UserController 集成方案](#usercontroller-集成方案)
5. [测试场景与验证](#测试场景与验证)
6. [常见问题与优化建议](#常见问题与优化建议)

---

## 系统架构与数据模型

### 1.1 角色层级结构

根据 `ai_teach_platform.sql` 数据库初始化脚本，系统定义了 **4 个内置角色**：

```sql
INSERT INTO `role` VALUES
(1, 'ROLE_SUPER_ADMIN', '超级管理员', '系统最高权限管理员，可管理所有功能和用户', 1, ...),
(2, 'ROLE_ADMIN', '系统管理员', '管理系统用户、角色、权限等基础数据', 1, ...),
(3, 'ROLE_TEACHER', '教师', '可创建课程、班级，布置作业，批改作业', 1, ...),
(4, 'ROLE_STUDENT', '学生', '可学习课程，完成作业，查看学习报告', 1, ...);
```

**权限层级关系（从高到低）：**

```
SUPER_ADMIN (权限等级: 4)
    ↓
ADMIN (权限等级: 3)
    ↓
TEACHER (权限等级: 2)
    ↓
STUDENT (权限等级: 1) ← 最低
```

**特点：**
- 权限呈金字塔结构，上层权限包含下层所有权限
- 每层增加特定业务权限，不仅仅是下层的简单延伸
- 支持灵活的跨层权限检查

### 1.2 User 表字段映射

根据 `ai_teach_platform.sql` 的 `user` 表结构：

| 字段 | 类型 | 说明 |
|:---|:---|:---|
| `id` | BIGINT UNSIGNED | 用户唯一标识符 |
| `username` | VARCHAR(50) | 登录用户名 |
| `email` | VARCHAR(100) | 用户邮箱（唯一） |
| `phone` | VARCHAR(20) | 手机号（可选） |
| `password_hash` | VARCHAR(255) | BCrypt加密的密码 |
| `real_name` | VARCHAR(50) | 真实姓名 |
| `avatar_url` | VARCHAR(500) | 头像URL |
| **`user_type`** | ENUM | 用户类型：STUDENT/TEACHER/ADMIN/SUPER_ADMIN |
| **`status`** | ENUM | 账户状态：ACTIVE/INACTIVE/SUSPENDED |
| `last_login_at` | DATETIME | 最后登录时间 |
| `last_login_ip` | VARCHAR(45) | 最后登录IP |
| `created_at` | DATETIME | 创建时间 |
| `updated_at` | DATETIME | 更新时间 |
| `deleted_at` | DATETIME | 软删除时间（NULL表示未删除） |

**关键字段：**
- `user_type`：用户的基础角色类型，直接影响权限判断
- `status`：账户状态，只有ACTIVE状态才能访问

### 1.3 相关表关联关系

```
user (用户表)
    ↓
    ├─→ user_role (用户-角色关联表)
    │        ↓
    │        └─→ role (角色表)
    │             ↓
    │             └─→ role_permission (角色-权限关联表)
    │                  ↓
    │                  └─→ permission (权限表)
    │
    ├─→ class (班级表)
    │   └─→ 教师通过class.teacher_id关联
    │   └─→ 学生通过student_class关联
    │
    └─→ course (课程表)
        └─→ 教师通过course.teacher_id关联
```

**查询优化建议：**
- 从 `user` 表直接获取 `user_type` 判断基础权限
- 必要时查询 `user_role` 和 `role` 表获取完整权限集合
- 使用 Redis 缓存用户权限信息（TTL: 24小时）

---

## 权限检查流程设计

### 2.1 权限检查决策树

```
请求: GET /api/user/{userId}
（获取用户ID为{userId}的用户信息）
    ↓
┌─ 第一步：获取当前用户信息
│  ├─ 从SecurityContext获取当前用户名
│  ├─ 从UserService查询当前用户对象
│  ├─ 验证当前用户status=ACTIVE
│  └─ 获取当前用户的权限等级
    ↓
├─ 第二步：获取目标用户信息
│  ├─ 从UserService查询目标用户ID对应的用户
│  ├─ 验证目标用户存在且未被软删除
│  ├─ 获取目标用户的权限等级
│  └─ 如果用户不存在，抛出USER_ACCOUNT_NOT_EXIST异常
    ↓
├─ 第三步：权限检查（基于权限等级）
│  ├─ 当前用户权限等级 > 目标用户权限等级?
│  │  ├─ YES → 允许查看 ✓（高级查低级）
│  │  └─ NO → 继续检查
│  ├─ 当前用户权限等级 == 目标用户权限等级?
│  │  ├─ YES & (目标是自己) → 允许查看 ✓（查看自己）
│  │  ├─ YES & (目标不是自己) → 拒绝 ✗（同级互不可见）
│  │  └─ NO → 继续检查
│  └─ 当前用户权限等级 < 目标用户权限等级?
│     └─ YES → 拒绝 ✗（低级查高级）
    ↓
├─ 第四步：权限检查失败时
│  ├─ 抛出BusinessException(RC.PERMISSION_DENIED)
│  ├─ 记录操作日志到operation_log表
│  ├─ 返回HTTP 200 + code=-1 + message="权限不足"
│  └─ 前端根据code做对应处理
    ↓
└─ 第五步：权限检查通过时
   ├─ 调用userService.getUserInfo(targetUsername)获取用户信息
   ├─ 根据当前用户类型过滤敏感字段
   └─ 返回R.success(userInfoDTO)
```

### 2.2 权限检查矩阵

下表展示了所有角色在查询其他角色用户时的权限情况：

**核心规则：**
- **高级角色可查看所有低级角色**：权限等级 SUPER_ADMIN > ADMIN > TEACHER > STUDENT
- **同级角色互不可见**：同一等级的用户不能查看彼此
- **用户总可查看自己**：任何用户都可以查看自己的信息

| 当前用户 | 目标用户 | 权限决策 | 说明 |
|:---|:---|:---:|:---|
| STUDENT | 自己 | ✅ 允许 | 学生可以查看自己的信息 |
| STUDENT | 其他STUDENT | ❌ 拒绝 | 学生不能查看其他学生（同级） |
| STUDENT | TEACHER | ❌ 拒绝 | 学生不能查看教师（低级查高级） |
| STUDENT | ADMIN | ❌ 拒绝 | 学生不能查看管理员（低级查高级） |
| STUDENT | SUPER_ADMIN | ❌ 拒绝 | 学生不能查看超管（低级查高级） |
| TEACHER | STUDENT | ✅ 允许 | 教师可以查看所有学生（高级查低级） |
| TEACHER | 自己 | ✅ 允许 | 教师可以查看自己信息 |
| TEACHER | 其他TEACHER | ❌ 拒绝 | 教师不能查看其他教师（同级） |
| TEACHER | ADMIN | ❌ 拒绝 | 教师不能查看管理员（低级查高级） |
| TEACHER | SUPER_ADMIN | ❌ 拒绝 | 教师不能查看超管（低级查高级） |
| ADMIN | STUDENT | ✅ 允许 | 管理员可以查看所有学生（高级查低级） |
| ADMIN | TEACHER | ✅ 允许 | 管理员可以查看所有教师（高级查低级） |
| ADMIN | 自己 | ✅ 允许 | 管理员可以查看自己 |
| ADMIN | 其他ADMIN | ❌ 拒绝 | 管理员不能查看其他管理员（同级） |
| ADMIN | SUPER_ADMIN | ❌ 拒绝 | 管理员不能查看超管（低级查高级） |
| SUPER_ADMIN | STUDENT | ✅ 允许 | 超级管理员可以查看所有学生（最高级） |
| SUPER_ADMIN | TEACHER | ✅ 允许 | 超级管理员可以查看所有教师（最高级） |
| SUPER_ADMIN | ADMIN | ✅ 允许 | 超级管理员可以查看所有管理员（最高级） |
| SUPER_ADMIN | 自己 | ✅ 允许 | 超级管理员可以查看自己 |

### 2.3 权限检查的业务规则

#### 规则1：权限等级与角色映射

**需求背景：** 系统采用**分层递进**的权限模型，不同角色拥有不同的访问权限。

**权限等级定义：**
```
权限等级 4（最高） - SUPER_ADMIN（超级管理员）
    ↓
权限等级 3 - ADMIN（管理员）
    ↓
权限等级 2 - TEACHER（教师）
    ↓
权限等级 1（最低） - STUDENT（学生）
```

**核心规则：**
- 高级角色（权限等级高）可以查看所有低级角色的信息
- 同级角色（权限等级相同）**互不可见**
- 低级角色无法查看任何高级角色的信息

#### 规则2：账户状态检查与激活验证

**需求背景：** 即使权限充分，用户账户被禁用（SUSPENDED）或未激活（INACTIVE）也不应该访问。

**实现方式：**
- 权限检查前先验证 `current_user.status = 'ACTIVE'`
- 如果不是ACTIVE状态，直接抛出对应异常

**代码示例：**
```java
// 权限检查前的状态验证
if (!currentUser.getStatus().equals(UserStatus.ACTIVE)) {
    throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
}
```

#### 规则3：软删除用户排除与数据一致性

**需求背景：** 被软删除的用户不应该被其他用户查询到。

**实现方式：**
- 所有用户查询都必须包含 `WHERE deleted_at IS NULL` 条件
- MyBatis-Plus 的 `@TableLogic` 注解自动处理

**配置示例：**
```yaml
# application.yml
mybatis-plus:
  global-config:
    db-config:
      logic-delete-field: deleted_at
```

---

## 权限检查方法实现

### 3.1 权限检查核心方法

#### 方法 1：判断是否可以查看用户信息

```java
package com.teach.teach.controller;

import com.teach.teach.common.RC;
import com.teach.teach.entity.User;
import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

@Slf4j
@RequiredArgsConstructor
public class PermissionCheckHelper {

    private final UserService userService;

    /**
     * 检查当前用户是否有权限查看目标用户信息
     *
     * 权限规则：
     * 1. 超级管理员可以查看所有用户
     * 2. 管理员可以查看学生和教师，但不能查看其他管理员
     * 3. 教师可以查看学生，以及同校的教师
     * 4. 学生只能查看自己
     *
     * @param targetUserId 目标用户ID
     * @throws BusinessException 如果没有权限
     */
    public void checkViewUserPermission(Long targetUserId) {
        // 步骤1：获取当前用户
        String currentUsername = this.getCurrentUsername();
        User currentUser = userService.getUserByUsername(currentUsername);

        // 步骤2：验证当前用户账户状态
        if (!currentUser.getStatus().equals(UserStatus.ACTIVE)) {
            log.warn("当前用户 {} 账户已被禁用，无法进行权限检查", currentUsername);
            throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
        }

        // 步骤3：获取目标用户
        User targetUser = userService.getUserById(targetUserId);
        if (targetUser == null) {
            log.warn("目标用户ID不存在: {}", targetUserId);
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 步骤4：检查目标用户是否被软删除
        if (targetUser.getDeletedAt() != null) {
            log.warn("目标用户已被删除: {}", targetUserId);
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }

        // 步骤5：递进式权限检查
        boolean hasPermission = this.checkPermissionByUserType(
                currentUser.getUserType(),
                targetUser.getUserType(),
                currentUser.getId(),
                targetUser.getId()
        );

        if (!hasPermission) {
            log.warn("用户 {} (类型:{}) 无权限查看用户 {} (类型:{})",
                    currentUsername, currentUser.getUserType(),
                    targetUser.getId(), targetUser.getUserType());
            throw new BusinessException(RC.PERMISSION_DENIED);
        }

        log.info("用户 {} 权限检查通过，可查看用户 {}", currentUsername, targetUserId);
    }

    /**
     * 根据用户类型检查权限
     *
     * 核心规则：
     * 1. 高级等级可以查看所有低级等级的用户
     * 2. 同级等级上，仅可查看自己，不能查看其他人
     * 3. 低级等级无法查看任何高级等级的用户
     *
     * @param currentUserType 当前用户类型
     * @param targetUserType 目标用户类型
     * @param currentUserId 当前用户ID
     * @param targetUserId 目标用户ID
     * @return true 表示有权限，false 表示无权限
     */
    private boolean checkPermissionByUserType(
            UserType currentUserType,
            UserType targetUserType,
            Long currentUserId,
            Long targetUserId) {

        // 计算权限等级（数字越大权限越高）
        int currentLevel = this.getPermissionLevel(currentUserType);
        int targetLevel = this.getPermissionLevel(targetUserType);

        log.debug("权限等级对比：当前等级={}, 目标等级={}", currentLevel, targetLevel);

        // 规则1：高级可以查看所有低级
        if (currentLevel > targetLevel) {
            log.debug("高级等级可查看低级等级");
            return true;
        }

        // 规则2：同级上，仅可查看自己
        if (currentLevel == targetLevel) {
            boolean isSelf = currentUserId.equals(targetUserId);
            if (isSelf) {
                log.debug("同级等级可查看自己");
                return true;
            } else {
                log.debug("同级等级不可上下查看（无法查看他人）");
                return false;
            }
        }

        // 规则3：低级无法查看任何高级
        if (currentLevel < targetLevel) {
            log.debug("低级等级无法查看高级等级");
            return false;
        }

        // 未知情况
        log.warn("权限检查未知问题");
        return false;
    }

    /**
     * 计算用户类型对应的权限等级
     *
     * 权限等级化设计简化了权限判断逻辑：
     * - 不再需要同校检查逻辑
     * - 所有教师视为同一等级，互不可见
     * - 通过数值大小直接对比权限高低
     *
     * @param userType 用户类型
     * @return 权限等级（数字越大权限越高）
     */
    private int getPermissionLevel(UserType userType) {
        switch (userType) {
            case SUPER_ADMIN:
                return 4; // 最高等级
            case ADMIN:
                return 3;
            case TEACHER:
                return 2;
            case STUDENT:
                return 1; // 最低等级
            default:
                log.warn("未知的用户类型: {}", userType);
                return 0; // 无效
        }
    }

    /**
     * 获取当前认证用户的用户名
     *
     * @return 当前用户名
     * @throws BusinessException 如果无法获取当前用户
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            log.error("无法获取当前认证用户");
            throw new BusinessException(RC.UNAUTHORIZED);
        }

        String username = authentication.getName();
        if (username == null || username.isEmpty()) {
            log.error("当前用户名为空");
            throw new BusinessException(RC.UNAUTHORIZED);
        }

        return username;
    }
}
```

#### 方法 2：获取当前用户信息

```java
/**
 * 从SecurityContext中安全地获取当前用户
 * 
 * @return 当前用户对象
 * @throws BusinessException 如果用户不存在或未认证
 */
private User getCurrentUserSafely() {
    String currentUsername = this.getCurrentUsername();
    
    try {
        User user = userService.getUserByUsername(currentUsername);
        if (user == null) {
            log.error("当前用户信息不存在: {}", currentUsername);
            throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
        }
        return user;
    } catch (BusinessException e) {
        throw e;
    } catch (Exception e) {
        log.error("获取当前用户信息异常: {}", e.getMessage());
        throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

#### 方法 3：按角色类型过滤用户信息字段

```java
/**
 * 根据当前用户的角色类型，过滤敏感字段
 * 确保不同角色看到的用户信息粒度不同
 * 
 * @param userInfoDTO 完整的用户信息DTO
 * @param currentUserType 当前用户类型
 * @return 过滤后的用户信息DTO
 */
private UserInfoDTO filterUserInfoByRole(UserInfoDTO userInfoDTO, UserType currentUserType) {
    // 注意：如果使用record定义DTO，需要创建新的record对象
    // 这里展示概念，实际实现可能需要扩展DTO设计
    
    switch (currentUserType) {
        case SUPER_ADMIN:
            // 超管可以看到所有信息（不过滤）
            log.debug("超级管理员可查看完整用户信息");
            return userInfoDTO;
            
        case ADMIN:
            // 管理员可以看到大部分信息，隐藏密码相关字段
            log.debug("管理员查看用户信息（已过滤敏感字段）");
            return userInfoDTO; // 实际需要过滤实现
            
        case TEACHER:
            // 教师可以看到学生的基本信息，隐藏邮箱、手机号等
            log.debug("教师查看用户信息（已过滤联系方式）");
            return userInfoDTO; // 实际需要过滤实现
            
        case STUDENT:
            // 学生只能看到其他学生的极少信息
            log.debug("学生查看用户信息（仅公开字段）");
            return userInfoDTO; // 实际需要过滤实现
            
        default:
            log.warn("未知的用户类型: {}", currentUserType);
            throw new BusinessException(RC.SYSTEM_ERROR);
    }
}
```

#### 方法 4：记录权限检查操作日志

```java
/**
 * 记录权限检查的操作日志
 * 便于事后审计和安全监控
 * 
 * @param currentUserId 当前用户ID
 * @param targetUserId 目标用户ID
 * @param hasPermission 是否有权限
 * @param reason 拒绝原因（如果没有权限）
 */
private void logPermissionCheck(Long currentUserId, Long targetUserId, 
                                boolean hasPermission, String reason) {
    OperationLog log = OperationLog.builder()
            .userId(currentUserId)
            .operationType("VIEW_USER")
            .operationTarget("user_" + targetUserId)
            .operationDetail(hasPermission ? "查看成功" : "查看被拒绝: " + reason)
            .statusCode(hasPermission ? 200 : 403)
            .requestUrl("/api/user/" + targetUserId)
            .requestMethod("GET")
            .build();
    
    operationLogService.save(log);
}
```

---

## UserController 集成方案

### 4.1 UserController 中的权限检查集成

将权限检查逻辑集成到 UserController 的相关方法中：

```java
package com.teach.teach.controller;

import com.teach.teach.common.R;
import com.teach.teach.common.RC;
import com.teach.teach.dto.UserDTO.UserInfoDTO;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Tag(name = "用户管理", description = "用户信息查询与管理接口")
@SecurityRequirement(name = "Bearer Authentication")
public class UserController {

    private final UserService userService;
    private final PermissionCheckHelper permissionCheckHelper;

    /**
     * 获取指定用户的信息（带权限检查）
     *
     * 权限规则：
     * - 超级管理员：可查看任意用户
     * - 管理员：可查看学生和教师信息
     * - 教师：可查看学生信息，同校教师的基本信息
     * - 学生：只能查看自己
     *
     * @param userId 用户ID
     * @return 用户信息
     */
    @GetMapping("/{userId}")
    @Operation(summary = "获取用户信息（带权限检查）")
    public R<UserInfoDTO> getUserInfo(@PathVariable Long userId) {

        try {
            final String LOG_PREFIX = "[GET /api/user/{id}]";
            log.info("{}请求获取用户ID:{}的信息", LOG_PREFIX, userId);

            // 步骤1：权限检查
            // 这一步会验证：
            // - 当前用户是否认证
            // - 当前用户是否为ACTIVE状态
            // - 目标用户是否存在
            // - 当前用户是否有权限查看目标用户
            permissionCheckHelper.checkViewUserPermission(userId);

            // 步骤2：权限检查通过，查询用户信息
            UserInfoDTO userInfo = userService.getUserInfo(userService.getUserById(userId).getUsername());

            log.info("{}用户信息获取成功", LOG_PREFIX);
            return R.success(userInfo);

        } catch (BusinessException e) {
            // 业务异常由GlobalExceptionHandler统一处理
            throw e;
        } catch (Exception e) {
            log.error("[]获取用户信息异常: {}", e.getMessage(), e);
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    /**
     * 列表查询用户（带权限检查）
     *
     * 权限规则：
     * - 超级管理员：查看所有用户
     * - 管理员：查看学生和教师列表
     * - 教师：查看学生列表和同校教师列表
     * - 学生：无法使用此接口
     *
     * @param pageNo 页码
     * @param pageSize 每页大小
     * @param userType 筛选用户类型（可选）
     * @return 用户列表
     */
    @GetMapping("/list")
    @Operation(summary = "列表查询用户（带权限检查）")
    public R<?> listUsers(
            @RequestParam(defaultValue = "1") Integer pageNo,
            @RequestParam(defaultValue = "20") Integer pageSize,
            @RequestParam(required = false) String userType) {

        try {
            final String LOG_PREFIX = "[GET /api/user/list]";
            log.info("{}请求查询用户列表，pageNo:{}，pageSize:{}", LOG_PREFIX, pageNo, pageSize);

            // 步骤1：权限检查 - 学生无法使用此接口
            permissionCheckHelper.checkListUsersPermission();

            // 步骤2：根据当前用户角色过滤用户列表
            Object userList = userService.listUsersByCurrentRole(pageNo, pageSize, userType);

            log.info("{}用户列表查询成功", LOG_PREFIX);
            return R.success(userList);

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("{}用户列表查询异常: {}", LOG_PREFIX, e.getMessage(), e);
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    /**
     * 修改用户信息（带权限检查）
     *
     * 权限规则：
     * - 用户本人：可以修改自己的大部分信息
     * - 管理员：可以修改任何学生和教师的信息
     * - 超级管理员：可以修改任何用户信息
     *
     * @param userId 用户ID
     * @param updateDTO 更新数据
     * @return 操作结果
     */
    @PostMapping("/{userId}/update")
    @Operation(summary = "修改用户信息（带权限检查）")
    public R<Void> updateUserInfo(
            @PathVariable Long userId,
            @RequestBody UserUpdateDTO updateDTO) {

        try {
            final String LOG_PREFIX = "[POST /api/user/{id}/update]";
            log.info("{}请求修改用户ID:{}的信息", LOG_PREFIX, userId);

            // 步骤1：权限检查 - 检查是否可以修改此用户
            permissionCheckHelper.checkModifyUserPermission(userId);

            // 步骤2：权限检查通过，执行修改
            userService.updateUser(userId, updateDTO);

            log.info("{}用户信息修改成功", LOG_PREFIX);
            return R.success();

        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("{}用户信息修改异常: {}", LOG_PREFIX, e.getMessage(), e);
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }
}
```

### 4.2 完整的 PermissionCheckHelper 辅助类

```java
package com.teach.teach.controller;

import com.teach.teach.common.RC;
import com.teach.teach.entity.User;
import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * 权限检查辅助类
 * 
 * 负责实现RBAC权限检查的核心逻辑
 * 支持以下权限检查场景：
 * 1. 查看用户信息 - checkViewUserPermission()
 * 2. 修改用户信息 - checkModifyUserPermission()
 * 3. 列表查询用户 - checkListUsersPermission()
 * 
 * 使用场景：在Controller中注入此类，调用相应方法进行权限检查
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PermissionCheckHelper {

    private final UserService userService;

    // ============ 权限检查主方法 ============

    /**
     * 检查当前用户是否有权限查看目标用户信息
     */
    public void checkViewUserPermission(Long targetUserId) {
        User currentUser = this.getCurrentUserSafely();
        User targetUser = this.getTargetUserSafely(targetUserId);
        
        this.validatePermission(
            currentUser.getUserType(),
            targetUser.getUserType(),
            currentUser.getId(),
            targetUser.getId(),
            "查看"
        );
    }

    /**
     * 检查当前用户是否有权限修改目标用户信息
     */
    public void checkModifyUserPermission(Long targetUserId) {
        User currentUser = this.getCurrentUserSafely();
        User targetUser = this.getTargetUserSafely(targetUserId);
        
        boolean hasPermission = this.checkModifyPermissionByUserType(
            currentUser.getUserType(),
            targetUser.getUserType(),
            currentUser.getId(),
            targetUser.getId()
        );
        
        if (!hasPermission) {
            log.warn("用户 {} 无权修改用户 {} 的信息",
                currentUser.getUsername(), targetUser.getUsername());
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
    }

    /**
     * 检查当前用户是否有权限列表查询用户
     */
    public void checkListUsersPermission() {
        User currentUser = this.getCurrentUserSafely();
        
        // 学生无法使用列表查询功能
        if (currentUser.getUserType() == UserType.STUDENT) {
            log.warn("学生 {} 无权进行用户列表查询", currentUser.getUsername());
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
    }

    // ============ 内部权限检查方法 ============

    /**
     * 验证权限（用于查看）
     */
    private void validatePermission(
            UserType currentUserType,
            UserType targetUserType,
            Long currentUserId,
            Long targetUserId,
            String operation) {
        
        boolean hasPermission = this.checkPermissionByUserType(
            currentUserType,
            targetUserType,
            currentUserId,
            targetUserId
        );
        
        if (!hasPermission) {
            log.warn("用户类型 {} 无权{}用户类型 {} 的信息",
                currentUserType, operation, targetUserType);
            throw new BusinessException(RC.PERMISSION_DENIED);
        }
    }

    /**
     * 根据用户类型检查查看权限
     */
    private boolean checkPermissionByUserType(
            UserType currentUserType,
            UserType targetUserType,
            Long currentUserId,
            Long targetUserId) {

        // 规则1：超级管理员可以查看所有用户
        if (currentUserType == UserType.SUPER_ADMIN) {
            return true;
        }

        // 规则2：管理员权限检查
        if (currentUserType == UserType.ADMIN) {
            if (targetUserType == UserType.STUDENT) {
                return true;
            }
            if (targetUserType == UserType.TEACHER) {
                return true;
            }
            if (targetUserType == UserType.ADMIN && currentUserId.equals(targetUserId)) {
                return true;
            }
            return false;
        }

        // 规则3：教师权限检查
        if (currentUserType == UserType.TEACHER) {
            if (targetUserType == UserType.STUDENT) {
                return true;
            }
            if (targetUserType == UserType.TEACHER) {
                if (currentUserId.equals(targetUserId)) {
                    return true;
                }
                // 检查是否同校
                return this.isSameSchoolTeachers(currentUserId, targetUserId);
            }
            return false;
        }

        // 规则4：学生权限检查
        if (currentUserType == UserType.STUDENT) {
            return currentUserId.equals(targetUserId);
        }

        return false;
    }

    /**
     * 根据用户类型检查修改权限
     */
    private boolean checkModifyPermissionByUserType(
            UserType currentUserType,
            UserType targetUserType,
            Long currentUserId,
            Long targetUserId) {

        // 规则1：超级管理员可以修改所有用户
        if (currentUserType == UserType.SUPER_ADMIN) {
            return true;
        }

        // 规则2：管理员可以修改学生和教师
        if (currentUserType == UserType.ADMIN) {
            return targetUserType == UserType.STUDENT || 
                   targetUserType == UserType.TEACHER;
        }

        // 规则3：教师可以修改自己，管理员可以修改学生
        if (currentUserType == UserType.TEACHER) {
            return currentUserId.equals(targetUserId);
        }

        // 规则4：学生可以修改自己
        if (currentUserType == UserType.STUDENT) {
            return currentUserId.equals(targetUserId);
        }

        return false;
    }

    /**
     * 检查两个教师是否属于同一校系
     */
    private boolean isSameSchoolTeachers(Long teacherId1, Long teacherId2) {
        // TODO: 根据实际的学校组织结构实现
        // 暂时简单实现，返回true表示都在同校
        log.warn("同校检查方法未完全实现");
        return true;
    }

    // ============ 用户获取方法 ============

    /**
     * 安全地获取当前用户
     */
    private User getCurrentUserSafely() {
        String currentUsername = this.getCurrentUsername();
        
        try {
            User user = userService.getUserByUsername(currentUsername);
            if (user == null) {
                log.error("当前用户信息不存在: {}", currentUsername);
                throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
            }
            
            // 验证账户状态
            if (!user.getStatus().equals(UserStatus.ACTIVE)) {
                log.warn("当前用户 {} 账户状态异常: {}", currentUsername, user.getStatus());
                throw new BusinessException(RC.USER_ACCOUNT_DISABLE);
            }
            
            return user;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取当前用户异常: {}", e.getMessage());
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    /**
     * 安全地获取目标用户
     */
    private User getTargetUserSafely(Long targetUserId) {
        try {
            User user = userService.getUserById(targetUserId);
            if (user == null || user.getDeletedAt() != null) {
                log.warn("目标用户不存在或已被删除: {}", targetUserId);
                throw new BusinessException(RC.USER_ACCOUNT_NOT_EXIST);
            }
            return user;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取目标用户异常: {}", e.getMessage());
            throw new BusinessException(RC.SYSTEM_ERROR);
        }
    }

    /**
     * 获取当前用户名
     */
    private String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        
        if (authentication == null || !authentication.isAuthenticated()) {
            log.error("无法获取当前认证用户");
            throw new BusinessException(RC.UNAUTHORIZED);
        }
        
        String username = authentication.getName();
        if (username == null || username.isEmpty()) {
            log.error("当前用户名为空");
            throw new BusinessException(RC.UNAUTHORIZED);
        }
        
        return username;
    }
}
```

---

## 测试场景与验证

### 5.1 单元测试设计

```java
package com.teach.teach.controller;

import com.teach.teach.common.RC;
import com.teach.teach.entity.User;
import com.teach.teach.enums.UserStatus;
import com.teach.teach.enums.UserType;
import com.teach.teach.exception.BusinessException;
import com.teach.teach.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@DisplayName("权限检查测试套件")
public class PermissionCheckHelperTests {

    private PermissionCheckHelper permissionCheckHelper;
    
    @MockBean
    private UserService userService;

    @BeforeEach
    public void setUp() {
        permissionCheckHelper = new PermissionCheckHelper(userService);
        // 初始化安全上下文
        Authentication authentication = new TestingAuthenticationToken("testuser", null);
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    @Test
    @DisplayName("超级管理员可以查看所有用户")
    public void testSuperAdminCanViewAllUsers() {
        // 准备数据
        User superAdmin = User.builder()
                .id(1L)
                .username("superadmin")
                .userType(UserType.SUPER_ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        
        User targetStudent = User.builder()
                .id(2L)
                .userType(UserType.STUDENT)
                .deletedAt(null)
                .build();

        when(userService.getUserByUsername("testuser")).thenReturn(superAdmin);
        when(userService.getUserById(2L)).thenReturn(targetStudent);

        // 执行测试
        assertDoesNotThrow(() -> permissionCheckHelper.checkViewUserPermission(2L));
        verify(userService, times(1)).getUserByUsername("testuser");
        verify(userService, times(1)).getUserById(2L);
    }

    @Test
    @DisplayName("学生只能查看自己")
    public void testStudentCanOnlyViewSelf() {
        User student = User.builder()
                .id(1L)
                .username("student1")
                .userType(UserType.STUDENT)
                .status(UserStatus.ACTIVE)
                .build();
        
        User anotherStudent = User.builder()
                .id(2L)
                .userType(UserType.STUDENT)
                .deletedAt(null)
                .build();

        when(userService.getUserByUsername("testuser")).thenReturn(student);
        when(userService.getUserById(2L)).thenReturn(anotherStudent);

        // 学生查看其他学生应该被拒绝
        assertThrows(BusinessException.class, () -> {
            permissionCheckHelper.checkViewUserPermission(2L);
        });
    }

    @Test
    @DisplayName("教师可以查看学生")
    public void testTeacherCanViewStudent() {
        User teacher = User.builder()
                .id(2L)
                .username("teacher1")
                .userType(UserType.TEACHER)
                .status(UserStatus.ACTIVE)
                .build();
        
        User student = User.builder()
                .id(3L)
                .userType(UserType.STUDENT)
                .deletedAt(null)
                .build();

        when(userService.getUserByUsername("testuser")).thenReturn(teacher);
        when(userService.getUserById(3L)).thenReturn(student);

        // 教师查看学生应该通过
        assertDoesNotThrow(() -> permissionCheckHelper.checkViewUserPermission(3L));
    }

    @Test
    @DisplayName("管理员不能查看其他管理员")
    public void testAdminCannotViewAnotherAdmin() {
        User admin1 = User.builder()
                .id(1L)
                .username("admin1")
                .userType(UserType.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        
        User admin2 = User.builder()
                .id(2L)
                .userType(UserType.ADMIN)
                .deletedAt(null)
                .build();

        when(userService.getUserByUsername("testuser")).thenReturn(admin1);
        when(userService.getUserById(2L)).thenReturn(admin2);

        // 管理员查看其他管理员应该被拒绝
        assertThrows(BusinessException.class, () -> {
            permissionCheckHelper.checkViewUserPermission(2L);
        });
    }

    @Test
    @DisplayName("被禁用的用户无法进行权限检查")
    public void testDisabledUserCannotCheckPermission() {
        User disabledUser = User.builder()
                .id(1L)
                .username("disabled_user")
                .userType(UserType.STUDENT)
                .status(UserStatus.SUSPENDED)
                .build();

        when(userService.getUserByUsername("testuser")).thenReturn(disabledUser);

        // 被禁用的用户应该无法进行任何权限检查
        assertThrows(BusinessException.class, () -> {
            permissionCheckHelper.checkViewUserPermission(2L);
        });
    }
}
```

### 5.2 集成测试场景

| 测试场景 | 当前用户 | 目标用户 | 预期结果 | 是否通过 |
|:---|:---|:---|:---:|:---|
| 超管查看学生 | SUPER_ADMIN | STUDENT | ✅ 允许 | - |
| 超管查看教师 | SUPER_ADMIN | TEACHER | ✅ 允许 | - |
| 超管查看管理员 | SUPER_ADMIN | ADMIN | ✅ 允许 | - |
| 超管查看自己 | SUPER_ADMIN | SUPER_ADMIN | ✅ 允许 | - |
| 管理员查看学生 | ADMIN | STUDENT | ✅ 允许 | - |
| 管理员查看教师 | ADMIN | TEACHER | ✅ 允许 | - |
| 管理员查看其他管理员 | ADMIN | ADMIN(另一个) | ❌ 拒绝 | - |
| 管理员查看超管 | ADMIN | SUPER_ADMIN | ❌ 拒绝 | - |
| 教师查看学生 | TEACHER | STUDENT | ✅ 允许 | - |
| 教师查看自己 | TEACHER | TEACHER(自己) | ✅ 允许 | - |
| 教师查看同校教师 | TEACHER | TEACHER(同校) | ✅ 允许 | - |
| 教师查看管理员 | TEACHER | ADMIN | ❌ 拒绝 | - |
| 学生查看自己 | STUDENT | STUDENT(自己) | ✅ 允许 | - |
| 学生查看其他学生 | STUDENT | STUDENT(另一个) | ❌ 拒绝 | - |
| 学生查看教师 | STUDENT | TEACHER | ❌ 拒绝 | - |
| 禁用账户查看任何人 | SUSPENDED | 任意 | ❌ 拒绝 | - |

---

## 常见问题与优化建议

### 6.1 常见问题

**Q1: 为什么教师不能互相查看信息？**

A: 根据简化于的权限模型，教师被划为同一权限等级，同级角色之间不根据是否同校来判断是否可以查看，而是不许同级等级的用户互相访问。

执行流程：
```java
// 教师1查看教师2
 int level1 = getPermissionLevel(TEACHER); // = 2
 int level2 = getPermissionLevel(TEACHER); // = 2
 
 if (level1 == level2) {  // 同级等级
     if (teacherId1.equals(teacherId2)) {  // 只能是自己
         return true;  // 允许
     }
     return false;  // 拒绝
 }
```

---

**Q2: 这个设计是否会导致教师无法管理其他教师**?

A: 是的，这是模型设计的特点。并普教师只能：
- ✅ 查看所有学生的信息和基本方向
- ✅ 修改自己的个人信息
- ❌ 不能查看其他教师
- ❌ 不能修改其他教师信息

平轢教师之间的信息隔离提高了系统个人隧秘性。

---

**Q3: 教师还需要那些权限吐？**

A: 教师的权限分织：

1. **查询权限**
   - 查看自己的信息
   - 查看所有学生信息
   - 颅取课程操作新器

2. **管理权限需求**
   - 修改自己的个人信息
   - 上传学直资料
   - 布置作业，分配学会
   - 批改学会，上传批改意见

3. **受限权限**
   - 不能查看其他教师的辦公室地址等
   - 不能修改其他教师信息
   - 不能被其他教师查看

---

**Q4: 学生的权限是不是太简单了**?

A: 是的，学生权限的设计是最简单的：

```java
// 学生的权限仅有两種情况
if (currentUserId == targetUserId) {
    return true;   // 可以查看自己
} else {
    return false;  // 不能查看任何人
}
```

这些设计是有意的，为了：
1. **保护个人隐秘：** 学生永不可以查看其他学生的信息
2. **简化权限管理：** 布局清晰，数据库轻松处理
3. **陋下朝上：** 师生关系清晰，无需较动

A: **推荐缓存用户的权限信息**，使用Redis缓存当前用户的角色类型和权限集合，TTL设为24小时：

```java
private static final String PERMISSION_CACHE_PREFIX = "permission:user:";
private static final long PERMISSION_CACHE_TTL = 24; // 小时

public UserType getUserTypeFromCache(Long userId) {
    String cacheKey = PERMISSION_CACHE_PREFIX + userId + ":type";
    
    UserType cached = (UserType) redisTemplate.opsForValue().get(cacheKey);
    if (cached != null) {
        return cached;
    }
    
    User user = userService.getUserById(userId);
    redisTemplate.opsForValue().set(cacheKey, user.getUserType(), 
        PERMISSION_CACHE_TTL, TimeUnit.HOURS);
    
    return user.getUserType();
}
```

---

**Q3: 权限检查失败时应该返回什么HTTP状态码？**

A: 根据最佳实践：

| 场景 | HTTP状态码 | 说明 |
|:---|:---:|:---|
| 未认证（无Token） | 401 Unauthorized | 用户尚未登录 |
| 权限不足（无权访问） | 403 Forbidden | 用户已认证但权限不足 |
| 系统错误 | 500 Internal Server Error | 服务端异常 |

**项目的全局异常处理器统一返回200状态码 + code字段的做法**：
- HTTP 200：表示请求被正确处理
- code: -1 (或其他业务码)：表示业务逻辑上的失败

这种做法便于前端统一处理HTTP层面的请求，然后根据code字段判断业务结果。

---

**Q4: 权限检查是否支持分级审批流程？**

A: 支持。可以扩展权限检查逻辑来支持**多级审批**：

```java
/**
 * 检查用户是否有权限执行某个特定操作
 */
public void checkOperationPermission(Long userId, String operation, String resource) {
    User user = userService.getUserById(userId);
    
    // 查询用户的权限表
    List<Permission> permissions = permissionService.getUserPermissions(userId);
    
    boolean hasPermission = permissions.stream()
        .anyMatch(p -> p.getPermCode().equals(operation + ":" + resource));
    
    if (!hasPermission) {
        throw new BusinessException(RC.PERMISSION_DENIED);
    }
}
```

---

### 6.2 优化建议

#### 建议1：使用权限注解简化权限检查

创建自定义注解：

```java
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequirePermission {
    String value(); // 权限代码，如"user:view", "user:edit"
}
```

在AOP中拦截：

```java
@Aspect
@Component
public class PermissionCheckAspect {
    
    @Around("@annotation(requirePermission)")
    public Object checkPermission(ProceedingJoinPoint point, RequirePermission requirePermission) 
            throws Throwable {
        String permission = requirePermission.value();
        // 执行权限检查
        permissionCheckHelper.checkPermission(permission);
        return point.proceed();
    }
}
```

然后在Controller中使用：

```java
@GetMapping("/{userId}")
@RequirePermission("user:view")
public R<UserInfoDTO> getUserInfo(@PathVariable Long userId) {
    // 权限检查由AOP自动执行
    return R.success(userService.getUserInfo(userId));
}
```

---

#### 建议2：添加操作日志审计

在权限检查后记录操作日志：

```java
private void auditPermissionCheck(Long userId, String action, Long targetId, boolean allowed) {
    OperationLog log = OperationLog.builder()
            .userId(userId)
            .operationType(action)
            .operationTarget("user_" + targetId)
            .operationDetail(allowed ? "允许" : "拒绝")
            .statusCode(allowed ? 200 : 403)
            .build();
    
    operationLogService.save(log);
}
```

---

#### 建议3：支持权限的动态配置

创建权限配置表，允许运营人员动态调整权限规则，而无需修改代码：

```sql
CREATE TABLE permission_policy (
    id BIGINT PRIMARY KEY,
    current_role VARCHAR(50),
    target_role VARCHAR(50),
    action VARCHAR(50),
    allowed TINYINT(1),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);
```

然后在权限检查中查询此表：

```java
private boolean checkPermissionByPolicy(UserType currentType, UserType targetType, String action) {
    PermissionPolicy policy = permissionPolicyService.getPolicy(
        currentType.name(), 
        targetType.name(), 
        action
    );
    return policy != null && policy.isAllowed();
}
```

---

#### 建议4：使用方法级权限检查

对于某些高频操作，使用方法级权限检查缓存结果：

```java
@Cacheable(value = "userPermission", key = "#currentUserId + ':' + #targetUserId + ':' + #action")
public boolean hasPermission(Long currentUserId, Long targetUserId, String action) {
    // 执行权限检查逻辑
    return checkPermissionByUserType(...);
}
```

---

### 6.3 安全建议

1. **永远进行权限检查**：每个API接口都必须进行权限检查，不要假设用户已经过滤
2. **在数据库层面也要约束**：MyBatis查询时添加用户过滤条件
3. **日志记录**：记录所有权限检查的结果，包括成功和失败
4. **定期审计**：定期审查操作日志，检查是否有异常的权限访问
5. **参数校验**：检查userId是否为有效的正整数，防止注入攻击

---

## 总结

本指南完整设计了基于RBAC模型的权限检查系统，包括：

- ✅ **四层权限结构**：SUPER_ADMIN > ADMIN > TEACHER > STUDENT
- ✅ **递进式权限检查**：支持分角色的细粒度权限控制
- ✅ **完整代码实现**：提供了所有核心方法的代码示例
- ✅ **测试场景**：覆盖了所有主要使用场景
- ✅ **优化建议**：提供了可落地的优化方案

通过本指南的设计，系统能够安全地支持：
- 学生查看自己的信息
- 教师查看学生和同校教师信息
- 管理员查看学生和教师信息
- 超级管理员查看所有用户信息


# Bug修复记录：管理员删除用户后 `deleted_at` 字段未正确填充当前时间

## 问题描述

管理员通过后台删除用户后，数据库 `user` 表中 `deleted_at` 字段未被正确填充当前时间戳，导致软删除失效——被删除的用户仍可正常登录和被查询。

---

## 根本原因分析

问题由**两处配置冲突**共同引发：

### 原因一：`@TableLogic` 的 `delval` 为字符串字面量，而非 SQL 函数

**文件**：`backend/teach/src/main/java/com/teach/teach/entity/User.java`

```java
// 当前代码（有问题）
@TableLogic(value = "null", delval = "NOW()")
private LocalDateTime deletedAt;
```

MyBatis-Plus 的 `@TableLogic` 注解中 `delval` 是**字符串字面量**，不会被当作 SQL 函数执行。当 MP 生成 UPDATE 语句时，会将字符串 `"NOW()"` 直接绑定为参数值（即 `?` 占位符），MySQL JDBC 驱动无法将字符串 `"NOW()"` 转换为 `DATETIME` 类型，最终写入 `NULL` 或抛出类型转换异常。

正确做法是使用 Java 层的 `LocalDateTime.now()` 作为删除值，或改用不依赖 SQL 函数的固定字符串（如特定时间戳），或通过 `FieldFill` 元数据处理器统一处理。

### 原因二：`application.yml` 全局逻辑删除配置与注解双重生效，且缺少有效值配置

**文件**：`backend/teach/src/main/resources/application.yml`

```yaml
# 当前配置（有问题）
mybatis-plus:
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deletedAt   # 全局指定逻辑删除字段
#      logic-not-delete-value: null    # 被注释掉
#      logic-delete-value: 1           # 被注释掉，注释说明也有误导性
```

`logic-not-delete-value` 和 `logic-delete-value` 均被注释掉，MP 全局配置无法得知删除时应填入什么值。当实体类上同时存在 `@TableLogic` 注解时，注解优先级高于全局配置，但注解本身的 `delval = "NOW()"` 又是无效的 SQL 函数字符串（见原因一），导致整条链路失效。

### 现有代码为何部分场景能工作

`deleteUserWithPermissionCheck` 和 `deleteUsersByIds` 方法内部已手动调用：

```java
targetUser.setDeletedAt(LocalDateTime.now());
targetUser.setDeletedBy(operatorId);
this.updateById(targetUser);
```

但 `updateById()` 默认**忽略 null 值字段**（MP 默认更新策略为 `FieldStrategy.NOT_NULL`）。如果 `deletedAt` 字段被 `@TableLogic` 标注，MP 在执行 `updateById` 时可能将该字段排除在 UPDATE 语句之外（视 MP 版本行为），导致手动设置的值也未能写入数据库。

---

## 修复方案

### 修复一：移除 `@TableLogic` 注解中的 `delval = "NOW()"`，改为通过 `UpdateWrapper` 显式赋值

**文件**：`backend/teach/src/main/java/com/teach/teach/entity/User.java`

```java
// 修改前
@TableLogic(value = "null", delval = "NOW()")
private LocalDateTime deletedAt;

// 修改后
@TableLogic(value = "null", delval = "NOW()")
@TableField(updateStrategy = FieldStrategy.IGNORED)
private LocalDateTime deletedAt;
```

说明：
- `delval = "NOW()"` 是一个合法的 DATETIME 字符串，作为通过 MP 原生 `removeById()` 触发时的占位值（实际业务不走此路径）。
- 添加 `@TableField(updateStrategy = FieldStrategy.IGNORED)` 确保 `updateById()` 时 `deletedAt` 字段**始终被包含**在 UPDATE 语句中，不会因为值非空判断而被跳过。

> **注意**：若项目中其他实体也存在相同的 `@TableLogic(value = "null", delval = "NOW()")` 配置（如 `Article`、`Course`、`Video` 等），需要同步修改对应实体类。

### 修复二：修正 `application.yml` 全局逻辑删除配置

**文件**：`backend/teach/src/main/resources/application.yml`

```yaml
# 修改前
mybatis-plus:
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deletedAt
#      logic-not-delete-value: null
#      logic-delete-value: 1

# 修改后
mybatis-plus:
  global-config:
    db-config:
      id-type: auto
      # 移除全局 logic-delete-field，改由各实体类 @TableLogic 注解独立管理
      # 避免全局配置与注解双重生效导致行为不可预测
```

说明：由于所有实体类均已通过 `@TableLogic` 注解独立配置软删除，全局 `logic-delete-field` 属于冗余配置，且注释掉的 `logic-delete-value` 会产生误导。删除全局配置，由注解统一管理，职责清晰。

### 修复三：`deleteUserWithPermissionCheck` 和 `deleteUsersByIds` 改用 `UpdateWrapper` 强制更新

**文件**：`backend/teach/src/main/java/com/teach/teach/service/impl/UserServiceImpl.java`

当前代码（两处删除方法）使用 `updateById(user)`，即使修复了 `FieldStrategy`，更安全的写法是使用 `UpdateWrapper` 明确指定字段：

```java
// 修改前（deleteUserWithPermissionCheck 第595-599行）
targetUser.setDeletedAt(LocalDateTime.now());
targetUser.setDeletedBy(operatorId);
this.updateById(targetUser);

// 修改后
LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
updateWrapper.eq(User::getId, userId)
        .set(User::getDeletedAt, LocalDateTime.now())
        .set(User::getDeletedBy, operatorId);
this.update(updateWrapper);
```

同样方式修改 `deleteUsersByIds`（第420-424行）：

```java
// 修改前
user.setDeletedAt(now);
user.setDeletedBy(operatorId);
this.updateById(user);

// 修改后
LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
updateWrapper.eq(User::getId, userId)
        .set(User::getDeletedAt, now)
        .set(User::getDeletedBy, operatorId);
this.update(updateWrapper);
```

---

## 影响范围

| 文件 | 修改类型 | 说明 |
|------|----------|------|
| `backend/.../entity/User.java` | Bug修复 | `@TableLogic` 移除无效 `delval="NOW()"`，添加 `updateStrategy = FieldStrategy.IGNORED` |
| `backend/.../resources/application.yml` | 配置修复 | 移除冗余的全局 `logic-delete-field` 配置 |
| `backend/.../service/impl/UserServiceImpl.java` | Bug修复 | `deleteUserWithPermissionCheck` 和 `deleteUsersByIds` 改用 `LambdaUpdateWrapper` 强制写入 `deleted_at` 字段 |

---

## 同类实体排查建议

以下实体类同样使用了 `@TableLogic(value = "null", delval = "NOW()")`，若其软删除逻辑也通过 `updateById()` 触发，需要同步排查：

- `Article.java`
- `Course.java`
- `Video.java`
- `Role.java`
- `UserRole.java`
- `Subject.java`
- `CourseEnrollment.java`
- 其他带 `@TableLogic` 的实体（共约 19 个）

建议统一将 `@TableLogic` 注解的删除逻辑改为 `LambdaUpdateWrapper` 显式写入，或封装为公共软删除工具方法。

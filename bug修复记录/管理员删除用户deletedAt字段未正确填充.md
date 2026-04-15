# Bug修复记录：管理员删除用户后 `deleted_at` 字段未正确填充当前时间

## 问题描述

管理员通过后台删除用户后，数据库 `user` 表中 `deleted_at` 字段未被正确填充当前时间戳，导致软删除失效——被删除的用户仍可正常登录和被查询。

---

## 根本原因分析

问题由**两处配置冲突**共同引发：

### 原因一：`@TableLogic` 的 `delval` 为字符串字面量，而非 SQL 函数

MyBatis-Plus 的 `@TableLogic` 注解中 `delval` 是**字符串字面量**，不会被当作 SQL 函数执行。当 MP 生成 UPDATE 语句时，会将字符串 `"NOW()"` 直接绑定为参数值（即 `?` 占位符），MySQL JDBC 驱动无法将字符串 `"NOW()"` 转换为 `DATETIME` 类型，最终写入 `NULL` 或抛出类型转换异常。

### 原因二：`updateById()` 默认跳过 `deletedAt` 字段

`updateById()` 默认更新策略为 `FieldStrategy.NOT_NULL`，当 `@TableLogic` 标注的字段被 MP 内部处理时，可能被排除在 UPDATE 语句之外，导致手动调用 `setDeletedAt()` 后值也未能写入数据库。

### 原因三：`application.yml` 全局逻辑删除配置冗余且注释混乱

`logic-delete-field` 全局配置与实体注解双重生效，且 `logic-delete-value` 被注释掉，全局配置链路断裂。

---

## 实际修改内容

### 1. 所有实体类（20个）：修复 `@TableLogic` 注解

**修改模式**（适用于以下所有实体）：

```java
// 修改前
@TableLogic(value = "null", delval = "NOW()")
private LocalDateTime deletedAt;

// 修改后
@TableField(updateStrategy = FieldStrategy.ALWAYS)
@TableLogic(value = "null", delval = "2000-01-01 00:00:00")
private LocalDateTime deletedAt;
```

**涉及文件**：

| 文件 | 原注解 | 修改后 |
|------|--------|--------|
| `entity/User.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/Article.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/Video.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/Course.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/Subject.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/Role.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/UserRole.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/CourseEnrollment.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/FileRecord.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/Permission.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/RolePermission.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/StudentClass.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/TeachClass.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/UserVideoInteraction.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/ExerciseQuestion.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/ProgrammingQuestion.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/QuestionTestCase.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/CodeReviewReport.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/CodeSubmission.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |
| `entity/StudentCompetencyProfile.java` | `delval = "NOW()"` | `delval = "2000-01-01 00:00:00"` + `FieldStrategy.ALWAYS` |

> **说明**：`FieldStrategy.ALWAYS` 确保 `updateById()` 时 `deletedAt` 字段**始终被包含**在 UPDATE 语句中，不会因为 null 值判断而被跳过。`delval = "2000-01-01 00:00:00"` 是通过 MP 原生 `removeById()` 触发时的占位值（实际业务不走此路径，均通过 `LambdaUpdateWrapper` 显式写入）。

---

### 2. `application.yml`：清理冗余全局逻辑删除配置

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
      # 软删除由各实体类 @TableLogic 注解独立管理，此处不设置全局 logic-delete-field
```

---

### 3. `UserServiceImpl.java`：三处软删除方法改用 `LambdaUpdateWrapper`

**文件**：`backend/teach/src/main/java/com/teach/teach/service/impl/UserServiceImpl.java`

#### `deactivateUser` 方法（约第337行）

```java
// 修改前
user.setDeletedAt(LocalDateTime.now());
user.setDeletedBy(operatorId);
this.updateById(user);

// 修改后
LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<>();
updateWrapper.eq(User::getId, user.getId())
        .set(User::getDeletedAt, LocalDateTime.now())
        .set(User::getDeletedBy, operatorId);
this.update(updateWrapper);
```

#### `deleteUsersByIds` 方法（约第422行）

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

#### `deleteUserWithPermissionCheck` 方法（约第597行）

```java
// 修改前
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

---

## 修改文件汇总

| 文件 | 修改类型 | 说明 |
|------|----------|------|
| `entity/User.java` 等共20个实体类 | Bug修复 | `@TableLogic` 移除 `delval="NOW()"`，改为合法占位值；添加 `@TableField(updateStrategy = FieldStrategy.ALWAYS)` |
| `resources/application.yml` | 配置清理 | 移除冗余 `logic-delete-field` 全局配置 |
| `service/impl/UserServiceImpl.java` | Bug修复 | 三处软删除方法（`deactivateUser`、`deleteUsersByIds`、`deleteUserWithPermissionCheck`）改用 `LambdaUpdateWrapper` 显式写入 `deleted_at` |

## 修复原则

软删除统一规范：所有软删除操作**不依赖** `updateById(entity)` 触发 `@TableLogic` 的 `delval`，而是通过 `LambdaUpdateWrapper` 显式 `.set(Entity::getDeletedAt, LocalDateTime.now())` 写入，确保 Java 层时间值准确写入数据库。

# AI教学平台后端API接口完整对照文档

## 文档信息
- **项目名称**: AI教学平台后端服务
- **API版本**: v1.0.0
- **文档生成时间**: 2026-02-01
- **技术栈**: Java 17 + Spring Boot 3.2 + MyBatis-Plus + JWT
- **认证方式**: Bearer Token (JWT)
- **前置要求**: 所有接口（除认证模块外）均需要在请求头中携带有效的JWT令牌

---

## 目录

1. [通用规范](#1-通用规范)
2. [认证模块 (/api/auth)](#2-认证模块-api_auth)
3. [用户模块 (/api/user)](#3-用户模块-api_user)
4. [学科模块 (/api/subjects)](#4-学科模块-api_subjects)
5. [文章模块 (/api/articles)](#5-文章模块-api_articles)
6. [视频模块 (/api/videos)](#6-视频模块-api_videos)
7. [错误码参考](#7-错误码参考)
8. [枚举值参考](#8-枚举值参考)

---

## 1. 通用规范

### 1.1 基础URL
- **开发环境**: `http://localhost:8080`
- **生产环境**: `https://api.your-domain.com`

### 1.2 认证方式
所有接口（除认证模块外）均需要在HTTP请求头中携带Bearer Token：

```
Authorization: Bearer <access_token>
```

**示例**:
```
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJ6aGFuZ3NhbiIsImV4cCI6MTczMDAwMDAwMH0.abc123xyz789
```

### 1.3 通用请求头
| 请求头 | 必填 | 说明 |
|--------|------|------|
| Content-Type | 是 | 提交数据时为 `application/json` |
| Authorization | 是 | Bearer Token认证（除认证模块外） |
| Accept | 否 | 建议填写 `application/json` |

### 1.4 通用响应结构
所有接口返回统一的JSON格式：

```json
{
  "code": 200,
  "message": "操作成功",
  "data": { ... }
}
```

### 1.5 通用响应字段说明
| 字段 | 类型 | 说明 |
|------|------|------|
| code | Integer | 状态码，200表示成功，其他表示失败 |
| message | String | 返回消息，成功时为"操作成功"，失败时为具体错误信息 |
| data | Object/Array | 返回的数据，根据不同接口返回不同结构 |
| timestamp | Long | 响应时间戳（部分接口返回） |

### 1.6 分页查询通用参数
分页查询接口通用的请求参数：

| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码，从1开始 |
| size | Integer | 否 | 10 | 每页显示数量 |

### 1.7 分页响应通用结构
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [...],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

**分页响应字段说明**：
| 字段 | 类型 | 说明 |
|------|------|------|
| records | Array | 当前页的数据列表 |
| total | Long | 总记录数 |
| size | Long | 每页显示数量 |
| current | Long | 当前页码 |
| pages | Long | 总页数 |

---

## 2. 认证模块 (/api/auth)

认证模块提供用户登录、注册、验证码发送和密码重置等功能。此模块的接口**无需认证**即可访问。

### 2.1 发送邮箱验证码

**接口地址**: `POST /api/auth/code/send`

**接口说明**: 向指定邮箱发送验证码，支持注册和找回密码两种业务场景。

**请求参数**:
```json
{
  "email": "user@example.com",
  "type": "REGISTRATION"
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| email | String | 是 | 邮箱格式 | 目标邮箱地址 |
| type | String | 是 | REGISTRATION / FORGOT_PASSWORD | 业务类型 |

**type字段枚举值**:
| 值 | 说明 |
|------|------|
| REGISTRATION | 注册验证码 |
| FORGOT_PASSWORD | 找回密码验证码 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**响应失败**:
```json
{
  "code": 4001,
  "message": "验证码发送频繁",
  "data": null
}
```

**业务规则**:
- 每个邮箱每60秒内只能发送一次验证码
- 验证码有效期为5分钟
- 验证码为6位随机数字

---

### 2.2 用户注册

**接口地址**: `POST /api/auth/register`

**接口说明**: 使用邮箱验证码完成用户注册。新注册用户默认为STUDENT角色。

**请求参数**:
```json
{
  "username": "zhangsan",
  "email": "zhangsan@example.com",
  "password": "Admin@123",
  "confirmPassword": "Admin@123",
  "verificationCode": "123456"
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| username | String | 是 | 3-50字符，仅字母数字下划线连字符 | 用户名 |
| email | String | 是 | 邮箱格式 | 邮箱地址 |
| password | String | 是 | 8-100字符 | 密码 |
| confirmPassword | String | 是 | 必须与password一致 | 确认密码 |
| verificationCode | String | 是 | 6位数字 | 邮箱验证码 |

**请求参数详细说明**:
- **username**: 用户名长度3-50个字符，只能包含字母、数字、下划线和连字符
- **password**: 密码长度8-100个字符，建议包含大小写字母、数字和特殊字符
- **verificationCode**: 必须与发送验证码接口收到的验证码一致

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**响应失败**:
```json
{
  "code": 400,
  "message": "参数错误",
  "data": null
}
```

或
```json
{
  "code": 1008,
  "message": "账号已存在",
  "data": null
}
```

**业务规则**:
- 用户名不能重复
- 邮箱不能重复
- 验证码必须正确且未过期
- 两次密码输入必须一致

---

### 2.3 用户登录

**接口地址**: `POST /api/auth/login`

**接口说明**: 验证用户名密码并返回JWT访问令牌和刷新令牌。

**请求参数**:
```json
{
  "username": "zhangsan",
  "password": "Admin@123",
  "rememberMe": false
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| username | String | 是 | - | 用户名 |
| password | String | 是 | - | 密码 |
| rememberMe | Boolean | 否 | 默认false | 是否保持长期登陆 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400
  }
}
```

**响应字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| accessToken | String | 访问令牌，用于后续API请求认证 |
| refreshToken | String | 刷新令牌，用于刷新访问令牌 |
| tokenType | String | 令牌类型，固定为"Bearer" |
| expiresIn | Long | 访问令牌过期时间（秒） |

**响应失败**:
```json
{
  "code": 1003,
  "message": "用户名或密码错误",
  "data": null
}
```

或
```json
{
  "code": 1005,
  "message": "账号已被禁用",
  "data": null
}
```

**业务规则**:
- 登录失败5次后账号会被锁定5分钟
- 密码错误会记录登录失败次数
- 登录成功会清除登录失败计数
- 默认情况下，访问令牌有效期为24小时

---

### 2.4 重置密码

**接口地址**: `POST /api/auth/reset-password`

**接口说明**: 通过邮箱验证码重置用户密码。用于用户忘记密码时的密码找回。

**请求参数**:
```json
{
  "email": "zhangsan@example.com",
  "newPassword": "NewPassword@123",
  "confirmPassword": "NewPassword@123",
  "verificationCode": "123456"
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| email | String | 是 | 邮箱格式 | 注册时使用的邮箱 |
| newPassword | String | 是 | 8-100字符 | 新密码 |
| confirmPassword | String | 是 | 必须与newPassword一致 | 确认新密码 |
| verificationCode | String | 是 | 6位数字 | 邮箱验证码 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**响应失败**:
```json
{
  "code": 400,
  "message": "参数错误",
  "data": null
}
```

或
```json
{
  "code": 1007,
  "message": "账号不存在",
  "data": null
}
```

**业务规则**:
- 邮箱必须已注册
- 验证码必须正确且未过期
- 新密码不能与旧密码相同
- 密码修改后需要重新登录

---

## 3. 用户模块 (/api/user)

用户模块提供用户信息查询、信息修改、密码修改、登出等功能。此模块的接口**需要认证**才能访问。

### 3.1 获取当前登录用户信息

**接口地址**: `GET /api/user/info`

**接口说明**: 返回当前认证用户的详细信息。

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "phone": "13800138000",
    "realName": "张三",
    "avatarUrl": "https://example.com/avatar.jpg",
    "userType": "STUDENT",
    "status": "ACTIVE",
    "lastLoginAt": "2026-01-15T10:30:00",
    "lastLoginIp": "192.168.1.100",
    "createdAt": "2025-12-01T08:00:00",
    "updatedAt": "2026-01-15T10:30:00"
  }
}
```

**响应字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 用户ID |
| username | String | 用户名 |
| email | String | 邮箱地址 |
| phone | String | 手机号（可能为空） |
| realName | String | 真实姓名（可能为空） |
| avatarUrl | String | 头像URL（可能为空） |
| userType | String | 用户类型 |
| status | String | 账户状态 |
| lastLoginAt | DateTime | 最后登录时间 |
| lastLoginIp | String | 最后登录IP |
| createdAt | DateTime | 账户创建时间 |
| updatedAt | DateTime | 账户最后更新时间 |

**响应失败**:
```json
{
  "code": 1001,
  "message": "用户未登录",
  "data": null
}
```

---

### 3.2 获取指定用户信息

**接口地址**: `GET /api/user/{userId}`

**接口说明**: 根据用户ID获取用户详细信息。需要权限检查，只有用户自己或管理员可以查看。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| userId | Long | 是 | 用户ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "phone": "13800138000",
    "realName": "张三",
    "avatarUrl": "https://example.com/avatar.jpg",
    "userType": "STUDENT",
    "status": "ACTIVE",
    "lastLoginAt": "2026-01-15T10:30:00",
    "lastLoginIp": "192.168.1.100",
    "createdAt": "2025-12-01T08:00:00",
    "updatedAt": "2026-01-15T10:30:00"
  }
}
```

**响应失败**:
```json
{
  "code": 2004,
  "message": "权限不足",
  "data": null
}
```

或
```json
{
  "code": 1007,
  "message": "账号不存在",
  "data": null
}
```

**权限规则**:
- 用户可以查看自己的信息
- 管理员可以查看学生和教师信息
- 超级管理员可以查看所有用户信息
- 学生不能查看其他学生的详细信息（同级互不可见）

---

### 3.3 修改用户信息

**接口地址**: `POST /api/user/update`

**接口说明**: 修改用户的非敏感信息（头像、手机号、真实姓名）。敏感信息（如密码）通过专门接口修改。

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "id": 1,
  "avatarUrl": "https://example.com/new-avatar.jpg",
  "phone": "13900139000",
  "realName": "张三丰"
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | - | 用户ID |
| avatarUrl | String | 否 | URL格式 | 头像URL |
| phone | String | 否 | 中国手机号格式 | 手机号 |
| realName | String | 否 | 2-50字符 | 真实姓名 |

**请求参数详细说明**:
- **phone**: 必须是有效的中国手机号格式（1开头的11位数字）
- **realName**: 2-50个字符
- **avatarUrl**: 必须是有效的URL格式

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**响应失败**:
```json
{
  "code": 2004,
  "message": "权限不足",
  "data": null
}
```

或
```json
{
  "code": 400,
  "message": "参数错误",
  "data": null
}
```

**权限规则**:
- 用户只能修改自己的信息
- 管理员可以修改学生和教师的信息

---

### 3.4 修改密码

**接口地址**: `POST /api/user/change-password`

**接口说明**: 通过验证旧密码并修改为新密码。

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "oldPassword": "OldPassword@123",
  "newPassword": "NewPassword@456",
  "confirmPassword": "NewPassword@456"
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| oldPassword | String | 是 | 8-20字符 | 旧密码 |
| newPassword | String | 是 | 8-20字符 | 新密码 |
| confirmPassword | String | 是 | 必须与newPassword一致 | 确认新密码 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**响应失败**:
```json
{
  "code": 1003,
  "message": "用户名或密码错误",
  "data": null
}
```

或
```json
{
  "code": 400,
  "message": "参数错误",
  "data": null
}
```

**业务规则**:
- 旧密码必须正确
- 新密码不能与旧密码相同
- 两次密码输入必须一致
- 密码修改后需要重新登录

---

### 3.5 用户登出

**接口地址**: `POST /api/user/logout`

**接口说明**: 清除登录状态和令牌，使当前令牌失效。

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**业务规则**:
- 登出后当前令牌将失效
- Refresh Token将被清除
- 用户需要重新登录才能继续访问需要认证的接口

---

### 3.6 分页获取用户列表

**接口地址**: `POST /api/user/page`

**接口说明**: 分页获取用户列表，仅管理员可调用。

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "page": 1,
  "size": 10,
  "keyword": "张三"
}
```

| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| page | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | - | 搜索关键词（匹配用户名/邮箱/真实姓名） |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 1,
        "username": "zhangsan",
        "email": "zhangsan@example.com",
        "phone": "13800138000",
        "realName": "张三",
        "avatarUrl": "https://example.com/avatar.jpg",
        "userType": "STUDENT",
        "status": "ACTIVE",
        "lastLoginAt": "2026-01-15T10:30:00",
        "lastLoginIp": "192.168.1.100",
        "createdAt": "2025-12-01T08:00:00",
        "updatedAt": "2026-01-15T10:30:00"
      }
    ],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

### 3.7 检查用户名是否存在

**接口地址**: `GET /api/user/check-username`

**接口说明**: 检查指定用户名是否已被注册。用于前端实时验证。

**查询参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| username | String | 是 | 要检查的用户名 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": true
}
```

**响应说明**:
- `data: true` 表示用户名已存在
- `data: false` 表示用户名可用

---

### 3.8 检查邮箱是否存在

**接口地址**: `GET /api/user/check-email`

**接口说明**: 检查指定邮箱是否已被注册。用于前端实时验证。

**查询参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| email | String | 是 | 要检查的邮箱 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": true
}
```

---

### 3.9 删除用户

**接口地址**: `DELETE /api/user/{userId}`

**接口说明**: 管理员删除用户账号（软删除）。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| userId | Long | 是 | 要删除的用户ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**响应失败**:
```json
{
  "code": 2004,
  "message": "权限不足",
  "data": null
}
```

**权限说明**: 
- 仅ADMIN和SUPER_ADMIN角色可访问
- 管理员不能删除自己
- 管理员不能删除比自身权限等级高或相等的用户

---

### 3.10 禁用用户

**接口地址**: `POST /api/user/{userId}/disable`

**接口说明**: 禁用用户账号，使其无法登录。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| userId | Long | 是 | 要禁用的用户ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数** (可选):
```json
{
  "reason": "违规操作"
}
```

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| reason | String | 否 | 禁用原因 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

### 3.11 启用用户

**接口地址**: `POST /api/user/{userId}/enable`

**接口说明**: 启用已禁用的用户账户，使其可以正常登录。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| userId | Long | 是 | 要启用的用户ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

### 3.12 设定用户职位

**接口地址**: `POST /api/user/{userId}/set-type`

**接口说明**: 修改用户的职位类型（user_type）。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| userId | Long | 是 | 要修改的用户ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "userType": "TEACHER"
}
```

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| userType | String | 是 | 新的用户类型 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

**业务规则**:
- 管理员不能将自己或比自己权限等级高的用户设为管理员或超级管理员
- 管理员只能将用户设为STUDENT或TEACHER
- 超级管理员可以将用户设为任何类型

---

## 4. 学科模块 (/api/subjects)

学科模块提供学科（课程）的查询、创建、修改和删除功能。

### 4.1 分页查询学科

**接口地址**: `POST /api/subjects/page`

**接口说明**: 分页查询学科列表，仅管理员可访问。

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "page": 1,
  "size": 10,
  "keyword": "数学"
}
```

| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| page | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | - | 搜索关键词（匹配名称/代码/描述） |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 1,
        "subjectName": "高等数学",
        "subjectCode": "MATH001",
        "description": "大学高等数学课程",
        "createdAt": "2025-12-01T08:00:00"
      }
    ],
    "total": 20,
    "size": 10,
    "current": 1,
    "pages": 2
  }
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

### 4.2 获取所有活跃学科

**接口地址**: `GET /api/subjects/active`

**接口说明**: 获取所有已激活的学科列表。此接口为公开接口，**无需认证**即可访问。

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "subjectName": "高等数学",
      "subjectCode": "MATH001",
      "description": "大学高等数学课程"
    },
    {
      "subjectName": "程序设计",
      "subjectCode": "CS101",
      "description": "计算机程序设计基础"
    }
  ]
}
```

**使用场景**: 用户选择练习题、观看视频时展示学科列表

---

### 4.3 根据学科代码获取学科详情

**接口地址**: `GET /api/subjects/code/{code}`

**接口说明**: 根据学科代码获取学科详细信息。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| code | String | 是 | 学科代码 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "subjectName": "高等数学",
    "subjectCode": "MATH001",
    "description": "大学高等数学课程"
  }
}
```

**响应失败**:
```json
{
  "code": 3402,
  "message": "学科不存在",
  "data": null
}
```

---

### 4.4 创建学科

**接口地址**: `POST /api/subjects`

**接口说明**: 创建新的学科。

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "subjectName": "人工智能",
  "subjectCode": "AI001",
  "description": "人工智能基础课程"
}
```

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| subjectName | String | 是 | 学科名称 |
| subjectCode | String | 是 | 学科代码（唯一） |
| description | String | 否 | 学科描述 |

**响应成功**:
```json
{
  "code": 200,
  "message": "学科创建成功",
  "data": 3
}
```

**响应失败**:
```json
{
  "code": 3401,
  "message": "学科代码已存在",
  "data": null
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

### 4.5 更新学科

**接口地址**: `PUT /api/subjects/{id}`

**接口说明**: 更新学科信息。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 学科ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "subjectName": "人工智能导论",
  "subjectCode": "AI001",
  "description": "人工智能导论课程"
}
```

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| subjectName | String | 否 | 学科名称 |
| subjectCode | String | 否 | 学科代码（唯一） |
| description | String | 否 | 学科描述 |

**响应成功**:
```json
{
  "code": 200,
  "message": "学科更新成功",
  "data": null
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

### 4.6 删除学科

**接口地址**: `DELETE /api/subjects/{id}`

**接口说明**: 删除学科（逻辑删除）。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 学科ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "学科删除成功",
  "data": null
}
```

**权限说明**: 仅ADMIN和SUPER_ADMIN角色可访问

---

## 5. 文章模块 (/api/articles)

文章模块提供文章的创建、查询、更新、删除等功能。

### 5.1 创建文章

**接口地址**: `POST /api/articles`

**接口说明**: 创建新的文章。

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "title": "如何学习Java编程",
  "content": "<p>本文介绍如何学习Java编程...</p>",
  "summary": "本文介绍学习Java编程的方法和技巧",
  "coverUrl": "https://example.com/cover.jpg",
  "subjectId": 1,
  "tags": ["Java", "编程入门", "教程"],
  "status": "PUBLISHED"
}
```

| 参数名 | 类型 | 必填 | 格式/约束 | 说明 |
|--------|------|------|-----------|------|
| title | String | 是 | 最多255字符 | 文章标题 |
| content | String | 是 | - | 文章内容（支持HTML） |
| summary | String | 否 | 最多500字符 | 文章摘要 |
| coverUrl | String | 否 | URL格式 | 封面图片URL |
| subjectId | Long | 是 | - | 所属学科ID |
| tags | Array | 否 | 最多5个标签 | 文章标签列表 |
| status | String | 是 | 见下方说明 | 发布状态 |

**status字段枚举值**:
| 值 | 说明 |
|------|------|
| DRAFT | 草稿 |
| PUBLISHED | 已发布 |
| ARCHIVED | 已归档 |

**响应成功**:
```json
{
  "code": 200,
  "message": "文章创建成功",
  "data": 1
}
```

**响应字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| data | Long | 创建的文章ID |

**权限说明**: 建议添加权限控制（TEACHER、ADMIN、SUPER_ADMIN）

---

### 5.2 获取文章详情

**接口地址**: `GET /api/articles/{id}`

**接口说明**: 根据文章ID获取文章详细信息。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文章ID |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "title": "如何学习Java编程",
    "summary": "本文介绍学习Java编程的方法和技巧",
    "coverUrl": "https://example.com/cover.jpg",
    "authorName": "张三",
    "subjectName": "程序设计",
    "viewCount": 100,
    "tags": ["Java", "编程入门"],
    "createdAt": "2026-01-10T08:00:00"
  }
}
```

**响应字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 文章ID |
| title | String | 文章标题 |
| summary | String | 文章摘要 |
| coverUrl | String | 封面图片URL |
| authorName | String | 作者名 |
| subjectName | String | 学科名称 |
| viewCount | Long | 浏览量 |
| tags | Array | 标签列表 |
| createdAt | DateTime | 创建时间 |

**响应失败**:
```json
{
  "code": 3101,
  "message": "文章已消失在星辰大海",
  "data": null
}
```

---

### 5.3 获取热门文章

**接口地址**: `GET /api/articles/hot`

**接口说明**: 获取浏览量最高的文章列表。

**查询参数**:
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| limit | Integer | 否 | 10 | 返回数量限制 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 1,
      "title": "如何学习Java编程",
      "summary": "本文介绍学习Java编程的方法和技巧",
      "coverUrl": "https://example.com/cover.jpg",
      "authorName": "张三",
      "subjectName": "程序设计",
      "viewCount": 1000,
      "tags": ["Java", "编程入门"],
      "createdAt": "2026-01-10T08:00:00"
    }
  ]
}
```

---

### 5.4 分页查询文章

**接口地址**: `POST /api/articles/page`

**接口说明**: 分页查询文章列表，支持多条件筛选。

**请求参数**:
```json
{
  "current": 1,
  "size": 10,
  "keyword": "Java",
  "subjectId": 1,
  "status": "PUBLISHED",
  "authorId": 1,
  "startTime": "2026-01-01T00:00:00",
  "endTime": "2026-01-31T23:59:59"
}
```

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| current | Integer | 否 | 当前页码，默认1 |
| size | Integer | 否 | 每页数量，默认10 |
| keyword | String | 否 | 关键词（匹配标题） |
| subjectId | Long | 否 | 学科ID筛选 |
| status | String | 否 | 文章状态 |
| authorId | Long | 否 | 作者ID筛选 |
| startTime | DateTime | 否 | 创建时间范围起始 |
| endTime | DateTime | 否 | 创建时间范围结束 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 1,
        "title": "如何学习Java编程",
        "summary": "本文介绍学习Java编程的方法和技巧",
        "coverUrl": "https://example.com/cover.jpg",
        "authorName": "张三",
        "subjectName": "程序设计",
        "viewCount": 100,
        "tags": ["Java", "编程入门"],
        "createdAt": "2026-01-10T08:00:00"
      }
    ],
    "total": 50,
    "size": 10,
    "current": 1,
    "pages": 5
  }
}
```

---

### 5.5 更新文章

**接口地址**: `PUT /api/articles/{id}`

**接口说明**: 更新文章信息。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文章ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**请求参数**:
```json
{
  "title": "如何学习Java编程（更新版）",
  "content": "<p>更新后的内容...</p>",
  "summary": "更新后的摘要",
  "coverUrl": "https://example.com/new-cover.jpg",
  "subjectId": 1,
  "tags": ["Java", "进阶教程"],
  "status": "PUBLISHED"
}
```

| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| title | String | 否 | 文章标题 |
| content | String | 否 | 文章内容 |
| summary | String | 否 | 文章摘要 |
| coverUrl | String | 否 | 封面图片URL |
| subjectId | Long | 否 | 所属学科ID |
| tags | Array | 否 | 文章标签 |
| status | String | 否 | 发布状态 |

**响应成功**:
```json
{
  "code": 200,
  "message": "文章更新成功",
  "data": null
}
```

**权限说明**: 建议只有文章作者和管理员可以修改

---

### 5.6 删除文章

**接口地址**: `DELETE /api/articles/{id}`

**接口说明**: 删除文章（逻辑删除）。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 文章ID |

**请求头**:
```
Authorization: Bearer <access_token>
```

**响应成功**:
```json
{
  "code": 200,
  "message": "文章删除成功",
  "data": null
}
```

**权限说明**: 建议只有文章作者和管理员可以删除

---

## 6. 视频模块 (/api/videos)

视频模块提供视频资源的查询和管理功能。

### 6.1 分页查询视频

**接口地址**: `POST /api/videos/page`

**接口说明**: 分页查询视频列表，支持关键词和学科筛选。

**请求参数**:
```json
{
  "current": 1,
  "size": 10,
  "keyword": "Java教程",
  "subjectId": 1
}
```

| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | - | 搜索关键词 |
| subjectId | Long | 否 | - | 学科ID筛选 |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 1,
        "title": "Java基础教程",
        "description": "Java编程语言入门教程",
        "videoUrl": "https://example.com/video.mp4",
        "coverUrl": "https://example.com/cover.jpg",
        "uploaderName": "张三",
        "subjectName": "程序设计",
        "viewCount": 1000,
        "duration": 1800,
        "status": "PUBLISHED",
        "createdAt": "2026-01-10T08:00:00"
      }
    ],
    "total": 50,
    "size": 10,
    "current": 1,
    "pages": 5
  }
}
```

**响应字段说明**:
| 字段 | 类型 | 说明 |
|------|------|------|
| id | Long | 视频ID |
| title | String | 视频标题 |
| description | String | 视频描述 |
| videoUrl | String | 视频播放地址 |
| coverUrl | String | 封面图片地址 |
| uploaderName | String | 上传者名称 |
| subjectName | String | 学科名称 |
| viewCount | Long | 播放量 |
| duration | Integer | 时长（秒） |
| status | String | 视频状态 |
| createdAt | DateTime | 上传时间 |

---

### 6.2 获取视频详情

**接口地址**: `GET /api/videos/{id}`

**接口说明**: 根据视频ID获取视频详细信息。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 视频ID |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "title": "Java基础教程",
    "description": "Java编程语言入门教程",
    "videoUrl": "https://example.com/video.mp4",
    "coverUrl": "https://example.com/cover.jpg",
    "uploaderName": "张三",
    "subjectName": "程序设计",
    "viewCount": 1000,
    "duration": 1800,
    "status": "PUBLISHED",
    "createdAt": "2026-01-10T08:00:00"
  }
}
```

---

### 6.3 增加播放量

**接口地址**: `POST /api/videos/{id}/view`

**接口说明**: 增加视频的播放量统计。

**路径参数**:
| 参数名 | 类型 | 必填 | 说明 |
|--------|------|------|------|
| id | Long | 是 | 视频ID |

**响应成功**:
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**业务规则**: 每次调用播放量+1，建议前端在用户实际观看视频时调用

---

## 7. 错误码参考

### 7.1 通用状态码 (200)
| 错误码 | 说明 |
|--------|------|
| 200 | 操作成功 |
| 500 | 操作失败 |

### 7.2 参数相关 (400-499)
| 错误码 | 说明 |
|--------|------|
| 400 | 参数错误 |
| 401 | 参数为空 |
| 402 | 参数类型错误 |
| 403 | 参数缺失 |

### 7.3 用户相关 (1000-1999)
| 错误码 | 说明 |
|--------|------|
| 1001 | 用户未登录 |
| 1002 | 账号已过期 |
| 1003 | 用户名或密码错误 |
| 1004 | 密码过期 |
| 1005 | 账号已被禁用 |
| 1006 | 账号已被锁定 |
| 1007 | 账号不存在 |
| 1008 | 账号已存在 |
| 1009 | 账号正在被其他人使用 |
| 1010 | 账号待审核 |

### 7.4 认证相关 (2000-2999)
| 错误码 | 说明 |
|--------|------|
| 2001 | 无效的token |
| 2002 | token已过期 |
| 2003 | token缺失 |
| 2004 | 权限不足 |
| 2005 | 无效的认证 |

### 7.5 业务相关 (3000-3999)
| 错误码 | 说明 |
|--------|------|
| 3001 | 用户名已存在 |
| 3002 | 邮箱已被注册 |
| 3003 | 手机号已被注册 |
| 3004 | 商品库存不足 |
| 3101 | 文章不存在 |
| 3102 | 非本人文章，无权修改 |
| 3103 | 当前状态不允许此操作 |
| 3201 | 订单不存在 |
| 3301 | 资源不存在 |
| 3401 | 学科代码已存在 |
| 3402 | 学科不存在 |
| 3501 | 文章标签过多（最多5个） |
| 3502 | 标签不合法 |
| 4001 | 验证码发送频繁 |

### 7.6 系统相关 (9000-9999)
| 错误码 | 说明 |
|--------|------|
| 9000 | 系统异常 |
| 9001 | 网络异常 |
| 9002 | 数据库异常 |
| 9003 | 文件上传失败 |

---

## 8. 枚举值参考

### 8.1 用户类型 (UserType)
| 枚举值 | 说明 | 权限等级 |
|--------|------|----------|
| STUDENT | 学生 | 1 |
| TEACHER | 教师 | 2 |
| ADMIN | 管理员 | 3 |
| SUPER_ADMIN | 超级管理员 | 4 |

### 8.2 用户状态 (UserStatus)
| 枚举值 | 说明 |
|--------|------|
| ACTIVE | 正常 |
| SUSPENDED | 已禁用 |
| LOCKED | 已锁定 |
| INACTIVE | 待审核 |

### 8.3 文章状态 (ArticleStatus)
| 枚举值 | 说明 |
|--------|------|
| DRAFT | 草稿 |
| PUBLISHED | 已发布 |
| ARCHIVED | 已归档 |

### 8.4 视频状态 (VideoStatus)
| 枚举值 | 说明 |
|--------|------|
| PENDING | 待审核 |
| PUBLISHED | 已发布 |
| REJECTED | 已拒绝 |
| ARCHIVED | 已归档 |

### 8.5 验证码类型
| 类型值 | 说明 |
|--------|------|
| REGISTRATION | 注册验证码 |
| FORGOT_PASSWORD | 找回密码验证码 |

---

## 附录

### A. 错误处理建议

**前端错误处理建议**:
1. 收到401错误时，跳转到登录页面
2. 收到403错误时，显示"无权限访问"提示
3. 收到400错误时，显示具体的参数验证错误信息
4. 收到500错误时，显示"系统异常，请稍后重试"
5. 对于业务错误（如1003、1008等），显示对应的用户友好的提示信息

### B. 认证流程

1. **登录流程**:
   - 调用 `POST /api/auth/login` 获取accessToken和refreshToken
   - 将accessToken存储在本地（如localStorage或内存中）
   - 后续请求在Header中携带 `Authorization: Bearer <accessToken>`

2. **令牌刷新**:
   - 当accessToken过期时，使用refreshToken调用刷新接口获取新的accessToken
   - （注：当前版本refreshToken刷新功能需要单独实现）

3. **登出流程**:
   - 调用 `POST /api/user/logout` 清除服务端令牌
   - 清除本地存储的令牌信息
   - 跳转到登录页面

### C. 权限检查

**前端权限控制建议**:
1. 根据用户userType判断可以访问的菜单和功能
2. 管理员可以看到所有管理功能
3. 普通用户只能看到普通功能
4. 敏感操作（如删除用户）需要二次确认

---

## 修订历史

| 版本 | 日期 | 修改内容 | 修改人 |
|------|------|----------|--------|
| 1.0.0 | 2026-02-01 | 初始版本 | AI助手 |

---

**文档结束**

---

## 9. 前端集成详细指南

### 9.1 Axios请求封装示例

```javascript
// api/request.js
import axios from 'axios';

const request = axios.create({
  baseURL: process.env.VUE_APP_BASE_API || '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json'
  }
});

// 请求拦截器
request.interceptors.request.use(
  (config) => {
    // 从本地存储获取token
    const token = localStorage.getItem('access_token');
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

// 响应拦截器
request.interceptors.response.use(
  (response) => {
    const res = response.data;
    if (res.code === 200) {
      return res;
    }
    // 处理业务错误
    return Promise.reject(new Error(res.message || '请求失败'));
  },
  (error) => {
    // 处理HTTP错误
    if (error.response) {
      const { status, data } = error.response;
      switch (status) {
        case 401:
          // token过期或无效，清除本地存储并跳转登录
          localStorage.removeItem('access_token');
          localStorage.removeItem('refresh_token');
          window.location.href = '/login';
          break;
        case 403:
          ElMessage.error('无权限访问');
          break;
        case 404:
          ElMessage.error('请求的资源不存在');
          break;
        case 500:
          ElMessage.error('服务器错误');
          break;
        default:
          ElMessage.error(data.message || '请求失败');
      }
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时');
    } else {
      ElMessage.error('网络错误');
    }
    return Promise.reject(error);
  }
);

export default request;
```

### 9.2 API接口模块封装

```javascript
// api/auth.js
import request from '@/api/request';

/**
 * 发送验证码
 * @param {string} email - 邮箱地址
 * @param {string} type - 业务类型 REGISTRATION | FORGOT_PASSWORD
 */
export function sendCode(email, type) {
  return request({
    url: '/auth/code/send',
    method: 'post',
    data: { email, type }
  });
}

/**
 * 用户注册
 * @param {Object} data - 注册参数
 * @param {string} data.username - 用户名
 * @param {string} data.email - 邮箱
 * @param {string} data.password - 密码
 * @param {string} data.confirmPassword - 确认密码
 * @param {string} data.verificationCode - 验证码
 */
export function register(data) {
  return request({
    url: '/auth/register',
    method: 'post',
    data
  });
}

/**
 * 用户登录
 * @param {string} username - 用户名
 * @param {string} password - 密码
 * @param {boolean} rememberMe - 是否记住登录
 */
export function login(username, password, rememberMe = false) {
  return request({
    url: '/auth/login',
    method: 'post',
    data: { username, password, rememberMe }
  });
}

/**
 * 重置密码
 * @param {Object} data - 重置参数
 */
export function resetPassword(data) {
  return request({
    url: '/auth/reset-password',
    method: 'post',
    data
  });
}
```

```javascript
// api/user.js
import request from '@/api/request';

/**
 * 获取当前用户信息
 */
export function getCurrentUser() {
  return request({
    url: '/user/info',
    method: 'get'
  });
}

/**
 * 获取指定用户信息
 * @param {number} userId - 用户ID
 */
export function getUserById(userId) {
  return request({
    url: `/user/${userId}`,
    method: 'get'
  });
}

/**
 * 分页获取用户列表
 * @param {Object} params - 查询参数
 */
export function getUserPage(params) {
  return request({
    url: '/user/page',
    method: 'post',
    data: params
  });
}

/**
 * 修改用户信息
 * @param {Object} data - 用户信息
 */
export function updateUser(data) {
  return request({
    url: '/user/update',
    method: 'post',
    data
  });
}

/**
 * 修改密码
 * @param {Object} data - 密码信息
 */
export function changePassword(data) {
  return request({
    url: '/user/change-password',
    method: 'post',
    data
  });
}

/**
 * 用户登出
 */
export function logout() {
  return request({
    url: '/user/logout',
    method: 'post'
  });
}

/**
 * 检查用户名是否存在
 * @param {string} username - 用户名
 */
export function checkUsername(username) {
  return request({
    url: '/user/check-username',
    method: 'get',
    params: { username }
  });
}

/**
 * 检查邮箱是否存在
 * @param {string} email - 邮箱
 */
export function checkEmail(email) {
  return request({
    url: '/user/check-email',
    method: 'get',
    params: { email }
  });
}

/**
 * 删除用户
 * @param {number} userId - 用户ID
 */
export function deleteUser(userId) {
  return request({
    url: `/user/${userId}`,
    method: 'delete'
  });
}

/**
 * 禁用用户
 * @param {number} userId - 用户ID
 * @param {string} reason - 禁用原因
 */
export function disableUser(userId, reason) {
  return request({
    url: `/user/${userId}/disable`,
    method: 'post',
    data: { reason }
  });
}

/**
 * 启用用户
 * @param {number} userId - 用户ID
 */
export function enableUser(userId) {
  return request({
    url: `/user/${userId}/enable`,
    method: 'post'
  });
}

/**
 * 设置用户类型
 * @param {number} userId - 用户ID
 * @param {string} userType - 用户类型
 */
export function setUserType(userId, userType) {
  return request({
    url: `/user/${userId}/set-type`,
    method: 'post',
    data: { userType }
  });
}
```

```javascript
// api/subject.js
import request from '@/api/request';

/**
 * 获取所有活跃学科
 */
export function getActiveSubjects() {
  return request({
    url: '/subjects/active',
    method: 'get'
  });
}

/**
 * 根据代码获取学科详情
 * @param {string} code - 学科代码
 */
export function getSubjectByCode(code) {
  return request({
    url: `/subjects/code/${code}`,
    method: 'get'
  });
}

/**
 * 分页查询学科
 * @param {Object} params - 查询参数
 */
export function getSubjectPage(params) {
  return request({
    url: '/subjects/page',
    method: 'post',
    data: params
  });
}

/**
 * 创建学科
 * @param {Object} data - 学科信息
 */
export function createSubject(data) {
  return request({
    url: '/subjects',
    method: 'post',
    data
  });
}

/**
 * 更新学科
 * @param {number} id - 学科ID
 * @param {Object} data - 学科信息
 */
export function updateSubject(id, data) {
  return request({
    url: `/subjects/${id}`,
    method: 'put',
    data
  });
}

/**
 * 删除学科
 * @param {number} id - 学科ID
 */
export function deleteSubject(id) {
  return request({
    url: `/subjects/${id}`,
    method: 'delete'
  });
}
```

```javascript
// api/article.js
import request from '@/api/request';

/**
 * 创建文章
 * @param {Object} data - 文章信息
 */
export function createArticle(data) {
  return request({
    url: '/articles',
    method: 'post',
    data
  });
}

/**
 * 获取文章详情
 * @param {number} id - 文章ID
 */
export function getArticleDetail(id) {
  return request({
    url: `/articles/${id}`,
    method: 'get'
  });
}

/**
 * 获取热门文章
 * @param {number} limit - 返回数量
 */
export function getHotArticles(limit = 10) {
  return request({
    url: '/articles/hot',
    method: 'get',
    params: { limit }
  });
}

/**
 * 分页查询文章
 * @param {Object} params - 查询参数
 */
export function getArticlePage(params) {
  return request({
    url: '/articles/page',
    method: 'post',
    data: params
  });
}

/**
 * 更新文章
 * @param {number} id - 文章ID
 * @param {Object} data - 文章信息
 */
export function updateArticle(id, data) {
  return request({
    url: `/articles/${id}`,
    method: 'put',
    data
  });
}

/**
 * 删除文章
 * @param {number} id - 文章ID
 */
export function deleteArticle(id) {
  return request({
    url: `/articles/${id}`,
    method: 'delete'
  });
}
```

```javascript
// api/video.js
import request from '@/api/request';

/**
 * 分页查询视频
 * @param {Object} params - 查询参数
 */
export function getVideoPage(params) {
  return request({
    url: '/videos/page',
    method: 'post',
    data: params
  });
}

/**
 * 获取视频详情
 * @param {number} id - 视频ID
 */
export function getVideoDetail(id) {
  return request({
    url: `/videos/${id}`,
    method: 'get'
  });
}

/**
 * 增加播放量
 * @param {number} id - 视频ID
 */
export function incrementViewCount(id) {
  return request({
    url: `/videos/${id}/view`,
    method: 'post'
  });
}
```

### 9.3 Vue组件集成示例

```vue
<!-- views/login/Login.vue -->
<template>
  <div class="login-container">
    <el-card class="login-card">
      <template #header>
        <h2>用户登录</h2>
      </template>
      
      <el-form
        ref="loginFormRef"
        :model="loginForm"
        :rules="loginRules"
        label-width="0"
      >
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="用户名"
            prefix-icon="User"
          />
        </el-form-item>
        
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="密码"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        
        <el-form-item>
          <el-checkbox v-model="loginForm.rememberMe">
            记住登录
          </el-checkbox>
        </el-form-item>
        
        <el-form-item>
          <el-button
            type="primary"
            :loading="loading"
            @click="handleLogin"
            class="login-button"
          >
            登录
          </el-button>
        </el-form-item>
        
        <div class="login-footer">
          <el-link type="primary" @click="$router.push('/register')">
            立即注册
          </el-link>
          <el-link type="info" @click="$router.push('/forgot-password')">
            忘记密码？
          </el-link>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue';
import { useRouter } from 'vue-router';
import { ElMessage } from 'element-plus';
import { login } from '@/api/auth';

const router = useRouter();
const loginFormRef = ref(null);
const loading = ref(false);

const loginForm = reactive({
  username: '',
  password: '',
  rememberMe: false
});

const loginRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '用户名长度在3-50个字符', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, message: '密码长度至少8个字符', trigger: 'blur' }
  ]
};

const handleLogin = async () => {
  if (!loginFormRef.value) return;
  
  await loginFormRef.value.validate(async (valid) => {
    if (!valid) return;
    
    loading.value = true;
    try {
      const res = await login(
        loginForm.username,
        loginForm.password,
        loginForm.rememberMe
      );
      
      // 保存token
      localStorage.setItem('access_token', res.data.accessToken);
      localStorage.setItem('refresh_token', res.data.refreshToken);
      
      ElMessage.success('登录成功');
      router.push('/');
    } catch (error) {
      ElMessage.error(error.message || '登录失败');
    } finally {
      loading.value = false;
    }
  });
};
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 400px;
}

.login-button {
  width: 100%;
}

.login-footer {
  display: flex;
  justify-content: space-between;
}
</style>
```

```vue
<!-- views/user/UserProfile.vue -->
<template>
  <div class="user-profile">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>个人信息</span>
          <el-button type="primary" @click="editMode = true" v-if="!editMode">
            编辑
          </el-button>
        </div>
      </template>
      
      <el-form
        ref="formRef"
        :model="userInfo"
        :rules="formRules"
        label-width="100px"
        :disabled="!editMode"
      >
        <el-form-item label="用户ID">
          <span>{{ userInfo.id }}</span>
        </el-form-item>
        
        <el-form-item label="用户名">
          <span>{{ userInfo.username }}</span>
        </el-form-item>
        
        <el-form-item label="邮箱">
          <span>{{ userInfo.email }}</span>
        </el-form-item>
        
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="userInfo.phone" placeholder="请输入手机号" />
        </el-form-item>
        
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="userInfo.realName" placeholder="请输入真实姓名" />
        </el-form-item>
        
        <el-form-item label="头像">
          <el-upload
            class="avatar-uploader"
            action="/api/upload/avatar"
            :show-file-list="false"
            :on-success="handleAvatarSuccess"
          >
            <img v-if="userInfo.avatarUrl" :src="userInfo.avatarUrl" class="avatar" />
            <el-icon v-else class="avatar-uploader-icon"><Plus /></el-icon>
          </el-upload>
        </el-form-item>
        
        <el-form-item label="用户类型">
          <el-tag>{{ formatUserType(userInfo.userType) }}</el-tag>
        </el-form-item>
        
        <el-form-item label="账户状态">
          <el-tag :type="userInfo.status === 'ACTIVE' ? 'success' : 'danger'">
            {{ formatStatus(userInfo.status) }}
          </el-tag>
        </el-form-item>
        
        <el-form-item v-if="editMode">
          <el-button type="primary" @click="handleSave" :loading="saving">
            保存
          </el-button>
          <el-button @click="cancelEdit">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { ElMessage } from 'element-plus';
import { getCurrentUser, updateUser } from '@/api/user';

const editMode = ref(false);
const saving = ref(false);
const formRef = ref(null);

const userInfo = reactive({
  id: null,
  username: '',
  email: '',
  phone: '',
  realName: '',
  avatarUrl: '',
  userType: '',
  status: ''
});

const originalInfo = JSON.parse(JSON.stringify(userInfo));

const formRules = {
  phone: [
    { pattern: /^1[3-9]\d{9}$/, message: '手机号码格式不正确', trigger: 'blur' }
  ],
  realName: [
    { min: 2, max: 50, message: '真实姓名长度在2-50个字符', trigger: 'blur' }
  ]
};

const formatUserType = (type) => {
  const map = {
    STUDENT: '学生',
    TEACHER: '教师',
    ADMIN: '管理员',
    SUPER_ADMIN: '超级管理员'
  };
  return map[type] || type;
};

const formatStatus = (status) => {
  const map = {
    ACTIVE: '正常',
    SUSPENDED: '已禁用',
    LOCKED: '已锁定',
    INACTIVE: '待审核'
  };
  return map[status] || status;
};

const loadUserInfo = async () => {
  try {
    const res = await getCurrentUser();
    Object.assign(userInfo, res.data);
    Object.assign(originalInfo, res.data);
  } catch (error) {
    ElMessage.error('获取用户信息失败');
  }
};

const handleSave = async () => {
  if (!formRef.value) return;
  
  await formRef.value.validate(async (valid) => {
    if (!valid) return;
    
    saving.value = true;
    try {
      await updateUser(userInfo);
      ElMessage.success('保存成功');
      editMode.value = false;
    } catch (error) {
      ElMessage.error(error.message || '保存失败');
    } finally {
      saving.value = false;
    }
  });
};

const cancelEdit = () => {
  Object.assign(userInfo, originalInfo);
  editMode.value = false;
};

const handleAvatarSuccess = (res) => {
  userInfo.avatarUrl = res.data.url;
};

onMounted(() => {
  loadUserInfo();
});
</script>
```

### 9.4 状态管理集成

```javascript
// store/modules/user.js
import { login, logout, getCurrentUser } from '@/api/auth';
import { getUserPage, deleteUser, disableUser, enableUser } from '@/api/user';
import { resetRouter } from '@/router';

const state = {
  token: localStorage.getItem('access_token') || '',
  user: null,
  userType: '',
  permissions: []
};

const mutations = {
  SET_TOKEN: (state, token) => {
    state.token = token;
  },
  SET_USER: (state, user) => {
    state.user = user;
    state.userType = user?.userType || '';
  },
  SET_PERMISSIONS: (state, permissions) => {
    state.permissions = permissions;
  },
  RESET_STATE: (state) => {
    state.token = '';
    state.user = null;
    state.userType = '';
    state.permissions = [];
  }
};

const actions = {
  // 登录
  async login({ commit }, { username, password, rememberMe }) {
    try {
      const res = await login(username, password, rememberMe);
      const { accessToken, refreshToken } = res.data;
      
      // 保存token
      localStorage.setItem('access_token', accessToken);
      localStorage.setItem('refresh_token', refreshToken);
      commit('SET_TOKEN', accessToken);
      
      // 获取用户信息
      await dispatch('getUserInfo');
      
      return res;
    } catch (error) {
      throw error;
    }
  },
  
  // 获取用户信息
  async getUserInfo({ commit }) {
    try {
      const res = await getCurrentUser();
      commit('SET_USER', res.data);
      return res.data;
    } catch (error) {
      throw error;
    }
  },
  
  // 登出
  async logout({ commit }) {
    try {
      await logout();
    } finally {
      // 无论是否成功，都清除本地状态
      localStorage.removeItem('access_token');
      localStorage.removeItem('refresh_token');
      commit('RESET_STATE');
      resetRouter();
    }
  },
  
  // 清除token
  resetToken({ commit }) {
    localStorage.removeItem('access_token');
    localStorage.removeItem('refresh_token');
    commit('RESET_STATE');
  }
};

const getters = {
  isLoggedIn: (state) => !!state.token,
  userType: (state) => state.userType,
  isAdmin: (state) => ['ADMIN', 'SUPER_ADMIN'].includes(state.userType),
  isSuperAdmin: (state) => state.userType === 'SUPER_ADMIN',
  user: (state) => state.user
};

export default {
  namespaced: true,
  state,
  mutations,
  actions,
  getters
};
```

### 9.5 路由守卫示例

```javascript
// router/index.js
import { createRouter, createWebHistory } from 'vue-router';
import { useUserStore } from '@/store/modules/user';

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/Login.vue'),
    meta: { public: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: () => import('@/views/register/Register.vue'),
    meta: { public: true }
  },
  {
    path: '/',
    component: () => import('@/layout/Layout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/Dashboard.vue')
      },
      {
        path: 'profile',
        name: 'Profile',
        component: () => import('@/views/user/Profile.vue')
      }
    ]
  },
  {
    path: '/admin',
    component: () => import('@/layout/AdminLayout.vue'),
    redirect: '/admin/users',
    meta: { roles: ['ADMIN', 'SUPER_ADMIN'] },
    children: [
      {
        path: 'users',
        name: 'UserManagement',
        component: () => import('@/views/admin/UserManagement.vue')
      },
      {
        path: 'subjects',
        name: 'SubjectManagement',
        component: () => import('@/views/admin/SubjectManagement.vue')
      }
    ]
  }
];

const router = createRouter({
  history: createWebHistory(),
  routes
});

// 路由守卫
router.beforeEach(async (to, from, next) => {
  const userStore = useUserStore();
  const hasToken = !!localStorage.getItem('access_token');
  
  // 判断是否为公开路由
  if (to.meta.public) {
    // 已登录用户访问公开路由，跳转到首页
    if (hasToken && ['/login', '/register'].includes(to.path)) {
      next({ path: '/' });
    } else {
      next();
    }
    return;
  }
  
  // 需要认证的路由
  if (hasToken) {
    // 获取用户信息
    if (!userStore.user) {
      try {
        await userStore.getUserInfo();
      } catch (error) {
        // 获取失败，清除token并跳转到登录页
        userStore.resetToken();
        next(`/login?redirect=${to.path}`);
        return;
      }
    }
    
    // 检查角色权限
    if (to.meta.roles) {
      const hasPermission = to.meta.roles.includes(userStore.userType);
      if (!hasPermission) {
        next({ path: '/403' });
        return;
      }
    }
    
    next();
  } else {
    // 未登录，跳转到登录页
    next(`/login?redirect=${to.path}`);
  }
});

export default router;
```

### 9.6 完整请求示例

#### 9.6.1 注册流程示例

```javascript
// 1. 发送验证码
async function handleSendCode() {
  try {
    await sendCode(email.value, 'REGISTRATION');
    ElMessage.success('验证码已发送，请注意查收');
    
    // 启动倒计时
    countdown.value = 60;
    timer = setInterval(() => {
      countdown.value--;
      if (countdown.value <= 0) {
        clearInterval(timer);
      }
    }, 1000);
  } catch (error) {
    ElMessage.error(error.message);
  }
}

// 2. 提交注册
async function handleRegister() {
  if (!validateForm()) return;
  
  loading.value = true;
  try {
    await register({
      username: username.value,
      email: email.value,
      password: password.value,
      confirmPassword: confirmPassword.value,
      verificationCode: verificationCode.value
    });
    
    ElMessage.success('注册成功，请登录');
    router.push('/login');
  } catch (error) {
    ElMessage.error(error.message || '注册失败');
  } finally {
    loading.value = false;
  }
}
```

#### 9.6.2 文章分页查询示例

```javascript
// ArticleList.vue
<template>
  <div class="article-list">
    <!-- 筛选条件 -->
    <el-card class="filter-card">
      <el-form :model="filterForm" inline>
        <el-form-item label="关键词">
          <el-input
            v-model="filterForm.keyword"
            placeholder="搜索标题"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="学科">
          <el-select v-model="filterForm.subjectId" clearable>
            <el-option
              v-for="subject in subjects"
              :key="subject.id"
              :label="subject.subjectName"
              :value="subject.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filterForm.status" clearable>
            <el-option label="草稿" value="DRAFT" />
            <el-option label="已发布" value="PUBLISHED" />
            <el-option label="已归档" value="ARCHIVED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>
    
    <!-- 文章列表 -->
    <el-card>
      <el-table
        :data="articleList"
        v-loading="loading"
        stripe
      >
        <el-table-column prop="title" label="标题" min-width="200">
          <template #default="{ row }">
            <el-link type="primary" @click="viewArticle(row.id)">
              {{ row.title }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column prop="authorName" label="作者" width="120" />
        <el-table-column prop="subjectName" label="学科" width="120" />
        <el-table-column prop="viewCount" label="浏览量" width="100" align="center" />
        <el-table-column prop="createdAt" label="发布时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="editArticle(row.id)">
              编辑
            </el-button>
            <el-button type="danger" link @click="deleteArticle(row.id)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      
      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.current"
          v-model:page-size="pagination.size"
          :page-sizes="[10, 20, 50, 100]"
          :total="pagination.total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { getArticlePage, deleteArticle } from '@/api/article';
import { getActiveSubjects } from '@/api/subject';

const loading = ref(false);
const articleList = ref([]);
const subjects = ref([]);

const filterForm = reactive({
  keyword: '',
  subjectId: null,
  status: null
});

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
});

const loadData = async () => {
  loading.value = true;
  try {
    const res = await getArticlePage({
      current: pagination.current,
      size: pagination.size,
      ...filterForm
    });
    
    articleList.value = res.data.records;
    pagination.total = res.data.total;
  } catch (error) {
    ElMessage.error('加载文章列表失败');
  } finally {
    loading.value = false;
  }
};

const loadSubjects = async () => {
  try {
    const res = await getActiveSubjects();
    subjects.value = res.data;
  } catch (error) {
    console.error('加载学科列表失败', error);
  }
};

const handleSearch = () => {
  pagination.current = 1;
  loadData();
};

const handleReset = () => {
  filterForm.keyword = '';
  filterForm.subjectId = null;
  filterForm.status = null;
  handleSearch();
};

const viewArticle = (id) => {
  // 跳转到文章详情页
  window.open(`/article/${id}`, '_blank');
};

const editArticle = (id) => {
  // 跳转到编辑页
};

const deleteArticle = async (id) => {
  try {
    await ElMessageBox.confirm('确定要删除这篇文章吗？', '提示', {
      type: 'warning'
    });
    
    await deleteArticle(id);
    ElMessage.success('删除成功');
    loadData();
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除失败');
    }
  }
};

onMounted(() => {
  loadData();
  loadSubjects();
});
</script>
```

---

## 10. 数据类型详细说明

### 10.1 日期时间格式

所有日期时间字段均采用ISO 8601格式：

```
YYYY-MM-DDTHH:mm:ss
```

**示例**:
```
2026-01-15T10:30:00
2026-01-15T10:30:00.123
2026-01-15T10:30:00+08:00  (带时区)
```

### 10.2 分页参数格式

#### 请求格式
```json
{
  "current": 1,
  "size": 10
}
```

#### 响应格式
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [],
    "total": 100,
    "size": 10,
    "current": 1,
    "pages": 10
  }
}
```

### 10.3 文件上传格式

文件上传接口（如果存在）应使用`multipart/form-data`格式：

```
Content-Type: multipart/form-data; boundary=----WebKitFormBoundary

------WebKitFormBoundary
Content-Disposition: form-data; name="file"; filename="avatar.jpg"
Content-Type: image/jpeg

[文件二进制数据]
------WebKitFormBoundary--
```

### 10.4 布尔值格式

JSON中的布尔值使用小写形式：

```json
{
  "rememberMe": true,
  "isActive": false
}
```

### 10.5 枚举值格式

枚举值在JSON中使用字符串表示：

```json
{
  "userType": "STUDENT",
  "status": "ACTIVE",
  "articleStatus": "PUBLISHED"
}
```

---

## 11. 接口兼容性说明

### 11.1 版本控制
当前API版本为v1，所有接口路径不包含版本号，后续如需升级API将在路径中添加版本号：
```
/api/v1/articles  // v1版本
/api/v2/articles  // v2版本（未来）
```

### 11.2 向下兼容
- 新增的请求参数均为可选，不影响已有功能
- 响应数据只会新增字段，不会删除或修改已有字段
- 错误码保持稳定，不会修改已有错误码的含义

### 11.3 弃用策略
- 如需废弃某个接口，会提前通知并保留至少6个月的过渡期
- 废弃的接口会在响应头中返回`Deprecation: true`
- 废弃接口的文档会有明确标注

---

## 12. 安全建议

### 12.1 前端安全
1. **令牌存储**: 建议使用内存存储accessToken，refreshToken可存储在httpOnly cookie中
2. **XSS防护**: 对用户输入的内容进行转义处理
3. **CSRF防护**: 后端已禁用CSRF，前端无需特殊处理
4. **敏感信息**: 不要在URL中传递敏感信息
5. ** HTTPS**: 生产环境必须使用HTTPS

### 12.2 错误处理
1. 不要在前端暴露后端技术细节
2. 记录错误日志便于排查问题
3. 对用户显示友好的错误提示
4. 避免显示完整的堆栈信息

### 12.3 性能优化
1. 合理使用分页，避免一次请求过多数据
2. 对静态资源使用CDN加速
3. 启用Gzip压缩
4. 使用请求缓存减少重复请求

---

## 13. 常见问题解答（FAQ）

**Q1: 登录时提示"用户名或密码错误"怎么办？**
A: 请确认用户名和密码是否正确，注意密码区分大小写。如果连续5次输入错误，账号会被锁定5分钟。

**Q2: 验证码收不到怎么办？**
A: 请检查以下几点：
1. 确认邮箱地址是否正确
2. 检查垃圾邮件箱
3. 确认60秒内没有重复发送
4. 尝试重新获取验证码

**Q3: token过期怎么办？**
A: 当收到401错误时，表示token已过期。此时应该：
1. 清除本地存储的token
2. 跳转到登录页面
3. 提示用户重新登录

**Q4: 无权限访问怎么办？**
A: 403错误表示无权限访问。可能原因：
1. 当前账号权限不足
2. 尝试访问其他用户受保护的资源
3. 账号已被禁用

**Q5: 如何切换账号？**
A: 先调用登出接口，然后重新登录新账号。

**Q6: 忘记密码怎么办？**
A: 使用"找回密码"功能，输入注册邮箱，获取验证码后重置密码。

**Q7: 注册时提示"用户名已存在"怎么办？
A: 该用户名已被注册，请尝试其他用户名，或使用忘记密码功能。

**Q8: 如何判断当前用户角色？**
A: 调用`GET /api/user/info`接口，查看返回的`userType`字段。

**Q9: 分页查询失败怎么办？**
A: 请检查：
1. current和size是否为有效数字
2. size值不要超过100
3. 检查网络连接

**Q10: 接口响应速度慢怎么办？**
A: 建议：
1. 使用分页减少单次请求数据量
2. 避免在循环中发送请求
3. 使用请求缓存

---

## 14. 完整Request/Response示例库

### 14.1 认证模块完整示例

#### 14.1.1 发送验证码请求示例

**请求**:
```http
POST /api/auth/code/send HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "email": "student@example.com",
  "type": "REGISTRATION"
}
```

**成功响应**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

**失败响应 - 邮箱格式错误**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 400,
  "message": "邮箱格式不正确",
  "data": null
}
```

**失败响应 - 发送过于频繁**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 4001,
  "message": "验证码发送频繁",
  "data": null
}
```

#### 14.1.2 用户注册请求示例

**请求**:
```http
POST /api/auth/register HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "username": "zhangsan",
  "email": "zhangsan@example.com",
  "password": "Password123!",
  "confirmPassword": "Password123!",
  "verificationCode": "123456"
}
```

**成功响应**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 200,
  "message": "操作成功",
  "data": null
}
```

#### 14.1.3 用户登录请求示例

**请求**:
```http
POST /api/auth/login HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "username": "admin",
  "password": "Admin123!",
  "rememberMe": false
}
```

**成功响应**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 200,
  "message": "操作成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJhZG1pbiIsImV4cCI6MTczMDAwMDAwMH0.xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiJhZG1pbiIsImV4cCI6MTczODAwMDAwMH0.yyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyyy",
    "tokenType": "Bearer",
    "expiresIn": 86400
  }
}
```

#### 14.1.4 重置密码请求示例

**请求**:
```http
POST /api/auth/reset-password HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "email": "zhangsan@example.com",
  "newPassword": "NewPassword456!",
  "confirmPassword": "NewPassword456!",
  "verificationCode": "654321"
}
```

### 14.2 用户模块完整示例

#### 14.2.1 获取当前用户信息请求示例

**请求**:
```http
GET /api/user/info HTTP/1.1
Host: localhost:8080
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...
```

**成功响应**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 1,
    "username": "zhangsan",
    "email": "zhangsan@example.com",
    "phone": "13800138000",
    "realName": "张三",
    "avatarUrl": "https://example.com/avatars/user1.jpg",
    "userType": "STUDENT",
    "status": "ACTIVE",
    "lastLoginAt": "2026-01-15T10:30:00",
    "lastLoginIp": "192.168.1.100",
    "createdAt": "2025-12-01T08:00:00",
    "updatedAt": "2026-01-15T10:30:00"
  }
}
```

#### 14.2.2 分页获取用户列表请求示例

**请求**:
```http
POST /api/user/page HTTP/1.1
Host: localhost:8080
Content-Type: application/json
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

{
  "page": 1,
  "size": 10,
  "keyword": "张"
}
```

### 14.3 学科模块完整示例

#### 14.3.1 获取所有活跃学科请求示例

**请求**:
```http
GET /api/subjects/active HTTP/1.1
Host: localhost:8080
```

**成功响应**:
```http
HTTP/1.1 200 OK
Content-Type: application/json

{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "subjectName": "高等数学",
      "subjectCode": "MATH001",
      "description": "大学高等数学课程"
    },
    {
      "subjectName": "程序设计基础",
      "subjectCode": "CS101",
      "description": "计算机程序设计入门课程"
    }
  ]
}
```

#### 14.3.2 创建学科请求示例

**请求**:
```http
POST /api/subjects HTTP/1.1
Host: localhost:8080
Content-Type: application/json
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

{
  "subjectName": "机器学习",
  "subjectCode": "ML001",
  "description": "机器学习算法与应用"
}
```

### 14.4 文章模块完整示例

#### 14.4.1 创建文章请求示例

**请求**:
```http
POST /api/articles HTTP/1.1
Host: localhost:8080
Content-Type: application/json
Authorization: Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...

{
  "title": "如何高效学习Java编程",
  "content": "<h2>前言</h2><p>学习Java编程需要掌握正确的方法...</p>",
  "summary": "本文分享学习Java编程的高效方法和技巧",
  "coverUrl": "https://example.com/covers/java-learning.jpg",
  "subjectId": 2,
  "tags": ["Java", "编程入门", "学习技巧"],
  "status": "PUBLISHED"
}
```

#### 14.4.2 获取文章详情请求示例

**请求**:
```http
GET /api/articles/15 HTTP/1.1
Host: localhost:8080
```

#### 14.4.3 获取热门文章请求示例

**请求**:
```http
GET /api/articles/hot?limit=5 HTTP/1.1
Host: localhost:8080
```

### 14.5 视频模块完整示例

#### 14.5.1 分页查询视频请求示例

**请求**:
```http
POST /api/videos/page HTTP/1.1
Host: localhost:8080
Content-Type: application/json

{
  "current": 1,
  "size": 10,
  "keyword": "Java教程",
  "subjectId": 2
}
```

#### 14.5.2 获取视频详情请求示例

**请求**:
```http
GET /api/videos/1 HTTP/1.1
Host: localhost:8080
```

---

## 15. 术语表

| 术语 | 说明 |
|------|------|
| API | 应用程序编程接口 |
| JWT | JSON Web Token，一种用于身份验证的开放标准 |
| Token | 令牌，用于身份验证的凭证 |
| DTO | 数据传输对象 |
| VO | 视图对象 |
| CRUD | Create、Read、Update、Delete，四个基本数据操作 |
| RBAC | 基于角色的访问控制 |
| REST | 表述性状态传递，一种软件架构风格 |
| CORS | 跨域资源共享 |
| CSRF | 跨站请求伪造 |
| XSS | 跨站脚本攻击 |
| HTTPS | 安全超文本传输协议 |
| URL | 统一资源定位符 |
| JSON | 一种数据交换格式 |
| HTTP | 超文本传输协议 |
| IP | 网际协议 |
| ORM | 对象关系映射 |
| SQL | 结构化查询语言 |
| Pagination | 分页 |
| Query Parameter | 查询参数 |
| Path Parameter | 路径参数 |
| Request Body | 请求体 |
| Response Body | 响应体 |
| Header | 请求头/响应头 |
| Status Code | 状态码 |
| Error Code | 错误码 |
| Middleware | 中间件 |
| Interceptor | 拦截器 |
| Filter | 过滤器 |
| Annotation | 注解 |
| Dependency Injection | 依赖注入 |
| Singleton | 单例模式 |
| Factory | 工厂模式 |
| Strategy | 策略模式 |
| Observer | 观察者模式 |
| MVC | 模型-视图-控制器模式 |
| ACID | 原子性、一致性、隔离性、持久性 |
| CAP | 一致性、可用性、分区容错性 |
| Load Balancer | 负载均衡 |
| Rate Limiting | 限流 |
| Cache | 缓存 |
| Session | 会话 |
| Cookie | 小型文本文件 |
| Local Storage | 本地存储 |
| Session Storage | 会话存储 |
| Refresh Token | 刷新令牌 |
| Access Token | 访问令牌 |
| Authorization | 授权 |
| Authentication | 认证 |
| Encryption | 加密 |
| Decryption | 解密 |
| Hash | 哈希 |
| Salt | 盐值 |
| BCrypt | 一种密码哈希算法 |
| OAuth | 开放授权协议 |
| SSO | 单点登录 |
| MFA | 多因素认证 |
| SSL/TLS | 安全传输层协议 |
| WAF | Web应用防火墙 |
| IDS | 入侵检测系统 |
| IPS | 入侵防御系统 |
| VPN | 虚拟专用网络 |
| Firewall | 防火墙 |
| Proxy | 代理服务器 |
| Gateway | 网关 |
| CDN | 内容分发网络 |
| DNS | 域名系统 |
| Domain | 域名 |
| Subdomain | 子域名 |
| URL Rewrite | URL重写 |
| Redirect | 重定向 |

---

## 16. 接口调用流程图

### 16.1 用户登录流程

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   前端页面   │ ──▶ │  登录接口   │ ──▶ │  后端验证   │ ──▶ │  返回Token  │
│             │     │ /auth/login │     │             │     │             │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
       │                   │                   │                   │
       │                   │                   │                   │
       ▼                   ▼                   ▼                   ▼
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│  保存Token  │     │ 验证用户名  │     │ 验证密码    │     │  生成JWT    │
│  到本地存储 │     │  密码       │     │  状态       │     │             │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
```

### 16.2 带认证请求流程

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   前端发起   │ ──▶ │ 提取Token  │ ──▶ │  验证Token  │ ──▶ │  处理业务   │ ──▶ │  返回结果   │
│   请求      │     │ 从Header    │     │  有效性     │     │  逻辑       │     │             │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
```

### 16.3 Token刷新流程

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│ AccessToken │ ──▶ │  请求接口   │ ──▶ │ Token过期   │ ──▶ │ 使用Refresh │
│   过期      │     │             │     │  返回401    │     │ Token换取   │
└─────────────┘     └─────────────┘     └─────────────┘     │ 新的Token   │
       │                                                      └─────────────┘
       │                                                             │
       ▼                                                             ▼
┌─────────────┐                                               ┌─────────────┐
│ 跳转登录页  │ ◀────────────────────────────────────────────── │  保存新Token│
└─────────────┘                                               └─────────────┘
```

### 16.4 用户注册流程

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│  获取验证码  │ ──▶ │  发送验证码  │ ──▶ │  填写注册   │ ──▶ │  提交注册   │
│             │     │             │     │  信息       │     │  信息       │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
       │                   │                   │                   │
       ▼                   ▼                   ▼                   ▼
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│ 用户输入    │     │ 发送到邮箱  │     │ 用户名      │     │ 后端验证    │
│  邮箱      │     │  6位数字    │     │ 密码        │     │ 创建账号    │
└─────────────┘     └─────────────┘     │ 验证码      │     └─────────────┘
                                        └─────────────┘
```

### 16.5 文章发布流程

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│  填写文章   │ ──▶ │  提交文章   │ ──▶ │  后端验证   │ ──▶ │  保存文章   │
│  信息      │     │  数据      │     │  参数       │     │  返回ID     │
└─────────────┘     └─────────────┘     └─────────────┘     └─────────────┘
```

---

## 17. 开发环境配置指南

### 17.1 本地开发环境要求

| 组件 | 最低版本 | 推荐版本 |
|------|----------|----------|
| JDK | 17 | 21 |
| Node.js | 16 | 20 |
| MySQL | 8.0 | 8.0.35 |
| Redis | 6.0 | 7.0 |
| Maven | 3.8 | 3.9.6 |
| npm | 8.0 | 10.0 |

### 17.2 后端配置

**application-dev.yml**:
```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/ai_teach_platform?useSSL=false
    username: root
    password: your_password
  data:
    redis:
      host: localhost
      port: 6379
```

### 17.3 前端配置

**.env.development**:
```
VUE_APP_BASE_API=http://localhost:8080/api
```

**.env.production**:
```
VUE_APP_BASE_API=https://your-domain.com/api
```

### 17.4 数据库初始化

```sql
-- 创建数据库
CREATE DATABASE ai_teach_platform DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- 导入初始数据
source database/ai_teach_platform.sql
```

### 17.5 启动项目

**后端启动**:
```bash
cd teach
mvn spring-boot:run
```

**前端启动**:
```bash
cd frontend
npm install
npm run dev
```

---

## 18. 测试用例示例

### 18.1 认证模块测试用例

#### 测试用例TC001 - 正常登录

**前置条件**: 用户已注册，账号状态正常

**测试步骤**:
1. 输入正确的用户名和密码
2. 点击登录按钮

**预期结果**:
- 返回200状态码
- 返回包含accessToken和refreshToken的响应
- 用户能正常访问需要认证的接口

#### 测试用例TC002 - 密码错误

**前置条件**: 用户已注册

**测试步骤**:
1. 输入正确的用户名
2. 输入错误的密码
3. 点击登录按钮

**预期结果**:
- 返回1003错误码
- 提示"用户名或密码错误"
- 登录失败计数增加

#### 测试用例TC003 - 账号锁定

**前置条件**: 用户密码错误5次

**测试步骤**:
1. 输入正确的用户名和错误密码5次
2. 第6次输入正确的密码

**预期结果**:
- 返回1006错误码
- 提示"账号已被锁定"
- 5分钟后自动解锁

### 18.2 用户模块测试用例

#### 测试用例TC004 - 获取当前用户信息

**前置条件**: 用户已登录

**测试步骤**:
1. 调用GET /api/user/info接口
2. 携带有效的Authorization头

**预期结果**:
- 返回200状态码
- 返回当前用户的详细信息

#### 测试用例TC005 - 修改密码

**前置条件**: 用户已登录，知道旧密码

**测试步骤**:
1. 输入正确的旧密码
2. 输入符合规则的新密码
3. 确认新密码与新密码一致

**预期结果**:
- 返回200状态码
- 密码修改成功
- 需要重新登录

#### 测试用例TC006 - 无权限访问

**前置条件**: 学生用户登录

**测试步骤**:
1. 调用GET /api/user/page接口

**预期结果**:
- 返回2004错误码
- 提示"权限不足"

### 18.3 学科模块测试用例

#### 测试用例TC007 - 获取活跃学科列表

**前置条件**: 无

**测试步骤**:
1. 调用GET /api/subjects/active接口

**预期结果**:
- 返回200状态码
- 返回所有活跃学科列表

#### 测试用例TC008 - 创建学科

**前置条件**: 管理员用户登录

**测试步骤**:
1. 输入学科名称、代码、描述
2. 提交创建请求

**预期结果**:
- 返回200状态码
- 返回新创建的学科ID
- 数据库中新增学科记录

### 18.4 文章模块测试用例

#### 测试用例TC009 - 创建文章

**前置条件**: 用户已登录

**测试步骤**:
1. 填写文章标题、内容、摘要
2. 选择学科、设置标签
3. 设置发布状态
4. 提交创建请求

**预期结果**:
- 返回200状态码
- 返回新创建的文章ID
- 数据库中新增文章记录

#### 测试用例TC010 - 分页查询文章

**前置条件**: 系统中有多个文章

**测试步骤**:
1. 设置分页参数
2. 设置筛选条件（可选）
3. 提交查询请求

**预期结果**:
- 返回200状态码
- 返回分页后的文章列表
- 总记录数正确

---

## 19. 性能优化建议

### 19.1 后端性能优化

#### 19.1.1 数据库优化
1. 为常用查询字段添加索引
2. 使用分页查询减少数据量
3. 避免N+1查询问题
4. 使用连接池管理数据库连接

#### 19.1.2 缓存优化
1. 热点数据使用Redis缓存
2. 合理设置缓存过期时间
3. 使用缓存预热
4. 实现缓存更新策略

#### 19.1.3 接口优化
1. 减少接口响应数据量
2. 使用Gzip压缩
3. 启用HTTP缓存
4. 异步处理耗时操作

### 19.2 前端性能优化

#### 19.2.1 资源优化
1. 使用路由懒加载
2. 组件按需引入
3. 图片压缩和懒加载
4. 使用CDN加速

#### 19.2.2 请求优化
1. 合并请求
2. 请求缓存
3. 取消重复请求
4. 请求重试机制

#### 19.2.3 构建优化
1. 代码分割
2. Tree Shaking
3. 产物压缩
4. 开启Gzip

---

## 20. 监控与日志

### 20.1 日志规范

#### 20.1.1 日志级别使用规范
| 级别 | 使用场景 |
|------|----------|
| ERROR | 系统错误、异常捕获 |
| WARN | 警告信息、边界条件 |
| INFO | 重要操作记录 |
| DEBUG | 调试信息、开发环境 |
| TRACE | 详细追踪信息 |

#### 20.1.2 日志格式规范
```
[时间戳] [级别] [类名] [方法名] - 消息内容
[2026-01-15 10:30:00] [INFO] [UserController] [login] - 用户登录成功: zhangsan
```

### 20.2 监控指标

#### 20.2.1 接口监控
- 接口响应时间（P50、P95、P99）
- 接口请求量（QPS）
- 接口错误率
- 接口可用性

#### 20.2.2 系统监控
- CPU使用率
- 内存使用率
- 磁盘使用率
- 网络带宽使用率

#### 20.2.3 业务监控
- 用户注册数
- 活跃用户数
- 文章发布数
- 视频播放量

---

## 21. 部署指南

### 21.1 生产环境部署

#### 21.1.1 服务器要求
| 配置 | 最低 | 推荐 |
|------|------|------|
| CPU | 2核 | 4核 |
| 内存 | 4GB | 8GB |
| 磁盘 | 50GB | 100GB SSD |
| 带宽 | 5Mbps | 10Mbps |

#### 21.1.2 部署步骤
1. 安装JDK 17+
2. 安装MySQL 8.0+
3. 安装Redis 7.0+
4. 打包后端应用
5. 配置Nginx
6. 启动应用

#### 21.1.3 Nginx配置示例
```nginx
server {
    listen 80;
    server_name your-domain.com;

    location / {
        root /usr/share/nginx/html;
        index index.html;
    }

    location /api {
        proxy_pass http://localhost:8080;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
    }
}
```

### 21.2 Docker部署

#### 21.2.1 Dockerfile
```dockerfile
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/teach-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

#### 21.2.2 docker-compose.yml
```yaml
version: '3.8'
services:
  backend:
    build: .
    ports:
      - "8080:8080"
    depends_on:
      - mysql
      - redis
    environment:
      - SPRING_PROFILES_ACTIVE=prod

  mysql:
    image: mysql:8.0
    ports:
      - "3306:3306"

  redis:
    image: redis:7-alpine
    ports:
      - "6379:6379"
```

---

**文档结束**


---

**文档版本**: 1.0.0
**最后更新**: 2026-02-01
**维护团队**: AI教学平台开发团队
**联系方式**: dev@ai-teach.example.com

# API 对接文档

本文档详细描述前端项目与后端 API 的对接情况。

## 认证 API (Auth API)

### 1. 发送验证码
- **接口**: `POST /api/auth/code/send`
- **前端文件**: `src/api/auth.ts` - `authApi.sendCode()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface SendCodeRequest {
  email: string          // 邮箱
  type: 'REGISTRATION' | 'FORGOT_PASSWORD'  // 类型
}
```

**响应**: `R<Void>`

---

### 2. 用户注册
- **接口**: `POST /api/auth/register`
- **前端文件**: `src/api/auth.ts` - `authApi.register()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface UserRegisterRequest {
  username: string       // 用户名
  email: string         // 邮箱
  password: string      // 密码
  confirmPassword: string // 确认密码
  verificationCode: string // 验证码
}
```

**响应**: `R<Void>`

---

### 3. 用户登录
- **接口**: `POST /api/auth/login`
- **前端文件**: `src/api/auth.ts` - `authApi.login()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface LoginRequest {
  username: string      // 用户名
  password: string      // 密码
  rememberMe?: boolean  // 记住我
}
```

**响应**: `R<TokenResponse>`

---

### 4. 重置密码
- **接口**: `POST /api/auth/reset-password`
- **前端文件**: `src/api/auth.ts` - `authApi.resetPassword()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface ResetPasswordRequest {
  email: string          // 邮箱
  newPassword: string   // 新密码
  confirmPassword: string // 确认新密码
  verificationCode: string // 验证码
}
```

**响应**: `R<Void>`

---

## 用户 API (User API)

### 5. 获取当前用户信息
- **接口**: `GET /api/user/info`
- **前端文件**: `src/api/user.ts` - `userApi.getCurrentUserInfo()`
- **对接状态**: ✅ 已对接

**响应**: `R<UserInfo>`

---

### 6. 根据ID获取用户信息
- **接口**: `GET /api/user/{userId}`
- **前端文件**: `src/api/user.ts` - `userApi.getUserById()`
- **对接状态**: ✅ 已对接

**响应**: `R<UserInfo>`

---

### 7. 更新用户信息
- **接口**: `POST /api/user/update`
- **前端文件**: `src/api/user.ts` - `userApi.updateUser()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface UserUpdateRequest {
  id: number            // 用户ID
  avatarUrl?: string   // 头像URL
  phone?: string       // 手机号
  realName?: string    // 真实姓名
}
```

**响应**: `R<Void>`

---

### 8. 修改密码
- **接口**: `POST /api/user/change-password`
- **前端文件**: `src/api/user.ts` - `userApi.changePassword()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface ChangePasswordRequest {
  oldPassword: string  // 旧密码
  newPassword: string  // 新密码
  confirmPassword: string // 确认新密码
}
```

**响应**: `R<Void>`

---

### 9. 退出登录
- **接口**: `POST /api/user/logout`
- **前端文件**: `src/api/user.ts` - `userApi.logout()`
- **对接状态**: ✅ 已对接

**响应**: `R<Void>`

---

### 10. 检查用户名是否存在
- **接口**: `GET /api/user/check-username`
- **前端文件**: `src/api/user.ts` - `userApi.checkUsername()`
- **对接状态**: ✅ 已对接

**请求参数**: `username` (查询参数)

**响应**: `R<Boolean>`

---

### 11. 检查邮箱是否存在
- **接口**: `GET /api/user/check-email`
- **前端文件**: `src/api/user.ts` - `userApi.checkEmail()`
- **对接状态**: ✅ 已对接

**请求参数**: `email` (查询参数)

**响应**: `R<Boolean>`

---

### 12. 删除用户
- **接口**: `DELETE /api/user/{userId}`
- **前端文件**: `src/api/user.ts` - `userApi.deleteUser()`
- **对接状态**: ✅ 已对接

**响应**: `R<Void>`

---

### 13. 禁用用户
- **接口**: `POST /api/user/{userId}/disable`
- **前端文件**: `src/api/user.ts` - `userApi.disableUser()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface DisableUserRequest {
  reason: string  // 禁用原因
}
```

**响应**: `R<Void>`

---

### 14. 启用用户
- **接口**: `POST /api/user/{userId}/enable`
- **前端文件**: `src/api/user.ts` - `userApi.enableUser()`
- **对接状态**: ✅ 已对接

**响应**: `R<Void>`

---

### 15. 设置用户类型
- **接口**: `POST /api/user/{userId}/set-type`
- **前端文件**: `src/api/user.ts` - `userApi.setUserType()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface SetUserTypeRequest {
  userType: UserType  // 用户类型
}
```

**响应**: `R<Void>`

---

## 学科 API (Subject API)

### 16. 获取所有活跃学科
- **接口**: `GET /api/subjects/active`
- **前端文件**: `src/api/subject.ts` - `subjectApi.getActiveSubjects()`
- **对接状态**: ✅ 已对接

**响应**: `R<List<Subject>>`

---

### 17. 根据代码获取学科详情
- **接口**: `GET /api/subjects/code/{code}`
- **前端文件**: `src/api/subject.ts` - `subjectApi.getSubjectByCode()`
- **对接状态**: ✅ 已对接

**响应**: `R<Subject>`

---

### 18. 创建学科
- **接口**: `POST /api/subjects`
- **前端文件**: `src/api/subject.ts` - `subjectApi.createSubject()`
- **对接状态**: ✅ 已对接

**请求参数**:
```typescript
interface Subject {
  subjectName: string   // 学科名称
  subjectCode: string  // 学科代码
  description: string   // 描述
}
```

**响应**: `R<Long>` (返回学科ID)

---

### 19. 更新学科
- **接口**: `PUT /api/subjects/{id}`
- **前端文件**: `src/api/subject.ts` - `subjectApi.updateSubject()`
- **对接状态**: ✅ 已对接

**请求参数**: `Subject`

**响应**: `R<Void>`

---

## 待对接接口

以下接口后端暂未实现，前端已预留对接位置：

### 20. 用户列表分页查询
- **预期接口**: `GET /api/user/list?page=1&size=20&keyword=`
- **前端位置**: `src/views/admin/UserManagement.vue` - `fetchUsers()`
- **对接状态**: ⏳ 等待后端实现

### 21. 删除学科
- **预期接口**: `DELETE /api/subjects/{id}`
- **前端位置**: `src/views/admin/SubjectManagement.vue` - `handleDelete()`
- **对接状态**: ⏳ 等待后端实现

---

## 通用响应格式

所有 API 接口统一使用以下响应格式：

```typescript
interface ApiResponse<T> {
  code: number      // 响应状态码 (200表示成功)
  message: string   // 响应消息
  data: T          // 响应数据
  timestamp: number // 响应时间戳
}
```

---

## 认证机制

### JWT Token 认证
- 登录成功后返回 `accessToken` 和 `refreshToken`
- 后续请求需要在 `Authorization` 头中携带 `Bearer {accessToken}`
- Token 自动存储在 `localStorage` 或 `sessionStorage` 中（根据"记住我"选项）

### Token 处理
- 请求拦截器自动添加 Token 到请求头
- 响应拦截器处理 401 未授权状态，自动跳转登录页
- 退出登录时清除本地 Token 并调用后端注销接口

---

## 错误处理

统一的错误处理机制：

| HTTP状态码 | 说明 | 处理方式 |
|-----------|------|---------|
| 200 | 成功 | 正常处理 |
| 401 | 未授权 | 跳转登录页 |
| 403 | 无权限 | 显示错误提示 |
| 404 | 资源不存在 | 显示错误提示 |
| 500 | 服务器错误 | 显示服务器返回的错误消息 |

所有错误信息通过 Element Plus 的 `ElMessage` 组件展示。

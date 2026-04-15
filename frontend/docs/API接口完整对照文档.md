**# AI Teach 智慧教学平台 API 接口完整对照文档

> **文档版本**: v1.0.0  
> **最后更新**: 2026-02-01  
> **适用前端**: Vue3/React/小程序等前端框架  
> **文档描述**: 本文档为AI Teach智慧教学平台后端API接口的完整对照文档，包含所有模块的接口定义、请求参数、响应结果、错误码说明、枚举值参考、前端集成示例等内容，旨在帮助前端开发团队快速理解和对接后端接口。

---

## 目录

1. [通用规范](#1-通用规范)
   - [1.1 认证方式](#11-认证方式)
   - [1.2 请求格式](#12-请求格式)
   - [1.3 响应格式](#13-响应格式)
   - [1.4 状态码说明](#14-状态码说明)
   - [1.5 分页参数规范](#15-分页参数规范)
   - [1.6 日期时间格式](#16-日期时间格式)
2. [认证模块](#2-认证模块)
   - [2.1 发送邮箱验证码](#21-发送邮箱验证码)
   - [2.2 用户注册](#22-用户注册)
   - [2.3 用户登录](#23-用户登录)
   - [2.4 找回密码](#24-找回密码)
3. [用户模块](#3-用户模块)
   - [3.1 获取当前用户信息](#31-获取当前用户信息)
   - [3.2 获取指定用户信息](#32-获取指定用户信息)
   - [3.3 分页获取用户列表](#33-分页获取用户列表)
   - [3.4 修改用户信息](#34-修改用户信息)
   - [3.5 修改密码](#35-修改密码)
   - [3.6 用户登出](#36-用户登出)
   - [3.7 检查用户名是否存在](#37-检查用户名是否存在)
   - [3.8 检查邮箱是否存在](#38-检查邮箱是否存在)
   - [3.9 删除用户](#39-删除用户)
   - [3.10 禁用用户](#310-禁用用户)
   - [3.11 启用用户](#311-启用用户)
   - [3.12 设置用户类型](#312-设置用户类型)
4. [学科模块](#4-学科模块)
   - [4.1 获取所有活跃学科](#41-获取所有活跃学科)
   - [4.2 根据学科代码获取学科详情](#42-根据学科代码获取学科详情)
   - [4.3 分页查询学科](#43-分页查询学科)
   - [4.4 创建学科](#44-创建学科)
   - [4.5 更新学科](#45-更新学科)
   - [4.6 删除学科](#46-删除学科)
5. [文章模块](#5-文章模块)
   - [5.1 创建文章](#51-创建文章)
   - [5.2 更新文章](#52-更新文章)
   - [5.3 删除文章](#53-删除文章)
   - [5.4 获取文章详情](#54-获取文章详情)
   - [5.5 获取热门文章](#55-获取热门文章)
   - [5.6 分页查询文章](#56-分页查询文章)
6. [视频模块](#6-视频模块)
   - [6.1 分页查询视频](#61-分页查询视频)
   - [6.2 获取视频详情](#62-获取视频详情)
   - [6.3 增加播放量](#63-增加播放量)
7. [错误码参考](#7-错误码参考)
   - [7.1 通用状态码](#71-通用状态码)
   - [7.2 参数相关](#72-参数相关)
   - [7.3 用户相关](#73-用户相关)
   - [7.4 认证相关](#74-认证相关)
   - [7.5 业务相关](#75-业务相关)
   - [7.6 系统相关](#76-系统相关)
8. [枚举值参考](#8-枚举值参考)
   - [8.1 用户类型](#81-用户类型)
   - [8.2 用户状态](#82-用户状态)
   - [8.3 文章状态](#83-文章状态)
   - [8.4 视频状态](#84-视频状态)
9. [前端集成指南](#9-前端集成指南)
   - [9.1 Axios封装](#91-axios封装)
   - [9.2 Vue3组合式API示例](#92-vue3组合式api示例)
   - [9.3 Pinia状态管理](#93-pinia状态管理)
   - [9.4 路由守卫](#94-路由守卫)
   - [9.5 错误处理](#95-错误处理)
10. [完整Request/Response示例库](#10-完整requestresponse示例库)
11. [术语表](#11-术语表)
12. [接口调用流程图](#12-接口调用流程图)
13. [开发环境配置指南](#13-开发环境配置指南)
14. [测试用例示例](#14-测试用例示例)
15. [性能优化建议](#15-性能优化建议)
16. [监控与日志](#16-监控与日志)
17. [部署指南](#17-部署指南)

---

## 1. 通用规范

### 1.1 认证方式

本系统采用JWT（JSON Web Token）进行用户认证。所有需要认证的接口都需要在请求头中携带有效的Access Token。

**认证头格式**：
```
Authorization: Bearer {accessToken}
```

**Token说明**：
- Access Token：用于日常接口访问，有效期通常为24小时
- Refresh Token：用于刷新Access Token，有效期通常为7天
- 令牌类型：Bearer（RFC 6750标准）

**认证流程**：
```
1. 用户登录 → 获取Access Token和Refresh Token
2. 携带Access Token访问需要认证的接口
3. Access Token过期 → 使用Refresh Token获取新的Access Token
4. Refresh Token也过期 → 重新登录
```

**安全建议**：
- Access Token应存储在内存中（如Vuex/Pinia状态），而非localStorage
- Refresh Token可存储在HttpOnly Cookie中或加密后存储在localStorage
- 敏感操作建议二次验证用户密码

### 1.2 请求格式

**基础URL**：
```
开发环境: http://localhost:8080
生产环境: https://api.example.com
```

**Content-Type**：
- POST/PUT/PATCH请求：`application/json`
- GET/DELETE请求：查询参数自动编码

**请求头通用配置**：
```javascript
{
  "Content-Type": "application/json",
  "Authorization": "Bearer {accessToken}",
  "Accept-Language": "zh-CN"  // 可选，支持多语言
}
```

### 1.3 响应格式

所有接口均采用统一的响应格式：

**成功响应**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    // 业务数据
  },
  "timestamp": 1672531200000
}
```

**失败响应**：
```json
{
  "code": 500,
  "message": "操作失败",
  "data": null,
  "timestamp": 1672531200000
}
```

**分页响应**：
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
  },
  "timestamp": 1672531200000
}
```

### 1.4 状态码说明

**HTTP状态码**：
| 状态码 | 说明 |
|--------|------|
| 200 | 请求成功 |
| 201 | 创建成功 |
| 400 | 请求参数错误 |
| 401 | 未认证或Token无效 |
| 403 | 无权限访问 |
| 404 | 资源不存在 |
| 500 | 服务器内部错误 |

**业务状态码（code字段）**：
| 状态码 | 说明 |
|--------|------|
| 200 | 操作成功 |
| 500 | 操作失败 |
| 400-499 | 参数相关错误 |
| 1000-1999 | 用户相关错误 |
| 2000-2999 | 认证相关错误 |
| 3000-3999 | 业务相关错误 |
| 9000-9999 | 系统相关错误 |

### 1.5 分页参数规范

**请求参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码，从1开始 |
| size | Integer | 否 | 10 | 每页记录数 |

**响应参数**：
| 参数名 | 类型 | 说明 |
|--------|------|------|
| records | Array | 当前页的记录列表 |
| total | Long | 总记录数 |
| size | Integer | 每页大小 |
| current | Integer | 当前页码 |
| pages | Long | 总页数 |

### 1.6 日期时间格式

**ISO 8601格式**：
```json
{
  "createdAt": "2026-02-01T10:30:00",
  "updatedAt": "2026-02-01T10:30:00",
  "lastLoginAt": "2026-02-01T12:00:00"
}
```

**时区说明**：
- 所有日期时间均使用UTC时区存储
- 前端可根据用户本地时区进行转换
- 建议使用ISO 8601格式处理日期

---

## 2. 认证模块

认证模块负责用户身份验证相关操作，包括发送验证码、用户注册、登录、找回密码等功能。

### 2.1 发送邮箱验证码

发送邮箱验证码用于注册和找回密码场景。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/auth/code/send` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| email | String | 是 | `user@example.com` | 邮箱地址 |
| type | String | 是 | `REGISTRATION` 或 `FORGOT_PASSWORD` | 业务类型 |

**请求示例**：
```json
{
  "email": "user@example.com",
  "type": "REGISTRATION"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码，200表示成功 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数错误（邮箱格式不正确、业务类型无效） |
| 4001 | 验证码发送频繁（限流） |
| 3002 | 邮箱已被注册（仅REGISTRATION类型） |
| 500 | 系统异常 |

**前端调用示例（Vue3）**：
```javascript
import axios from 'axios';

async function sendVerificationCode(email, type) {
  try {
    const response = await axios.post('/api/auth/code/send', {
      email,
      type
    });
    if (response.data.code === 200) {
      // 发送成功
      return { success: true };
    }
    return { success: false, message: response.data.message };
  } catch (error) {
    console.error('发送验证码失败:', error);
    return { success: false, message: error.response?.data?.message || '发送失败' };
  }
}

// 使用示例
sendVerificationCode('user@example.com', 'REGISTRATION');
```

### 2.2 用户注册

使用邮箱验证码完成用户注册。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/auth/register` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| username | String | 是 | 3-50字符，仅字母、数字、下划线、连字符 | 用户名 |
| email | String | 是 | 有效邮箱格式 | 邮箱地址 |
| password | String | 是 | 8-100字符 | 密码，需包含大小写字母和数字 |
| confirmPassword | String | 是 | 与password一致 | 确认密码 |
| verificationCode | String | 是 | 6位数字 | 邮箱验证码 |

**请求示例**：
```json
{
  "username": "zhangsan",
  "email": "zhangsan@example.com",
  "password": "Admin@123",
  "confirmPassword": "Admin@123",
  "verificationCode": "123456"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数验证失败 |
| 3001 | 用户名已存在 |
| 3002 | 邮箱已被注册 |
| 500 | 系统异常 |

**密码规则**：
- 长度：8-100个字符
- 必须包含：大小写字母、数字
- 可选包含：特殊字符
- 建议格式：`Admin@123456`

**前端调用示例**：
```javascript
import axios from 'axios';

async function register(username, email, password, confirmPassword, verificationCode) {
  try {
    const response = await axios.post('/api/auth/register', {
      username,
      email,
      password,
      confirmPassword,
      verificationCode
    });
    if (response.data.code === 200) {
      return { success: true };
    }
    return { success: false, message: response.data.message };
  } catch (error) {
    return { 
      success: false, 
      message: error.response?.data?.message || '注册失败' 
    };
  }
}
```

### 2.3 用户登录

验证用户名密码并返回JWT令牌。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/auth/login` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| username | String | 是 | `zhangsan` | 用户名 |
| password | String | 是 | `admin123` | 密码 |
| rememberMe | Boolean | 否 | `false` | 是否记住登录状态（暂未启用） |

**请求示例**：
```json
{
  "username": "zhangsan",
  "password": "Admin@123",
  "rememberMe": false
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 令牌信息对象 |
| data.accessToken | String | 访问令牌 |
| data.refreshToken | String | 刷新令牌 |
| data.tokenType | String | 令牌类型，固定为 "Bearer" |
| data.expiresIn | Long | 过期时间（秒） |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
    "tokenType": "Bearer",
    "expiresIn": 86400
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数错误 |
| 1003 | 用户名或密码错误 |
| 1005 | 账号已被禁用 |
| 1006 | 账号已被锁定 |
| 500 | 系统异常 |

**登录失败限制**：
- 连续登录失败5次，账号锁定30分钟
- 失败次数在Redis中计数

**前端调用示例**：
```javascript
import axios from 'axios';

async function login(username, password) {
  try {
    const response = await axios.post('/api/auth/login', {
      username,
      password
    });
    
    if (response.data.code === 200) {
      const { accessToken, refreshToken, expiresIn } = response.data.data;
      
      // 存储Token
      localStorage.setItem('accessToken', accessToken);
      localStorage.setItem('refreshToken', refreshToken);
      
      // 配置Axios默认头
      axios.defaults.headers.common['Authorization'] = `Bearer ${accessToken}`;
      
      return { success: true, expiresIn };
    }
    return { success: false, message: response.data.message };
  } catch (error) {
    return { 
      success: false, 
      message: error.response?.data?.message || '登录失败' 
    };
  }
}
```

### 2.4 找回密码

通过邮箱验证码重置密码。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/auth/reset-password` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| email | String | 是 | 有效邮箱格式 | 注册邮箱 |
| newPassword | String | 是 | 8-100字符 | 新密码 |
| confirmPassword | String | 是 | 与newPassword一致 | 确认新密码 |
| verificationCode | String | 是 | 6位数字 | 邮箱验证码 |

**请求示例**：
```json
{
  "email": "user@example.com",
  "newPassword": "NewPassword@123",
  "confirmPassword": "NewPassword@123",
  "verificationCode": "654321"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数验证失败 |
| 2001 | 验证码无效或已过期 |
| 500 | 系统异常 |

**前端调用示例**：
```javascript
async function resetPassword(email, newPassword, confirmPassword, verificationCode) {
  try {
    const response = await axios.post('/api/auth/reset-password', {
      email,
      newPassword,
      confirmPassword,
      verificationCode
    });
    
    if (response.data.code === 200) {
      return { success: true, message: '密码重置成功' };
    }
    return { success: false, message: response.data.message };
  } catch (error) {
    return { 
      success: false, 
      message: error.response?.data?.message || '密码重置失败' 
    };
  }
}
```

---

## 3. 用户模块

用户模块负责用户信息的查询、修改、管理等操作。

### 3.1 获取当前用户信息

返回当前已认证用户的详细信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/info` |
| 请求方法 | GET |
| 是否认证 | 是 |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求示例**：
```
GET /api/user/info HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 用户信息对象 |
| data.id | Long | 用户ID |
| data.username | String | 用户名 |
| data.email | String | 邮箱地址 |
| data.phone | String | 手机号 |
| data.realName | String | 真实姓名 |
| data.avatarUrl | String | 头像URL |
| data.userType | String | 用户类型枚举值 |
| data.status | String | 用户状态枚举值 |
| data.lastLoginAt | DateTime | 最后登录时间 |
| data.lastLoginIp | String | 最后登录IP |
| data.createdAt | DateTime | 账户创建时间 |
| data.updatedAt | DateTime | 账户更新时间 |
| timestamp | Long | 时间戳 |

**响应示例**：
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
    "lastLoginAt": "2026-02-01T10:30:00",
    "lastLoginIp": "192.168.1.100",
    "createdAt": "2026-01-15T08:00:00",
    "updatedAt": "2026-02-01T10:30:00"
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 1007 | 用户不存在 |
| 500 | 系统异常 |

**前端调用示例（Vue3 Composition API）**：
```javascript
import { ref } from 'vue';
import axios from 'axios';

function useUserInfo() {
  const userInfo = ref(null);
  const loading = ref(false);
  const error = ref(null);

  const fetchUserInfo = async () => {
    loading.value = true;
    error.value = null;
    
    try {
      const response = await axios.get('/api/user/info');
      if (response.data.code === 200) {
        userInfo.value = response.data.data;
      } else {
        error.value = response.data.message;
      }
    } catch (err) {
      error.value = err.response?.data?.message || '获取用户信息失败';
    } finally {
      loading.value = false;
    }
  };

  return {
    userInfo,
    loading,
    error,
    fetchUserInfo
  };
}

// 在组件中使用
export default {
  setup() {
    const { userInfo, loading, error, fetchUserInfo } = useUserInfo();
    
    onMounted(() => {
      fetchUserInfo();
    });
    
    return { userInfo, loading, error };
  }
}
```

### 3.2 获取指定用户信息

根据用户ID获取用户详细信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/{userId}` |
| 请求方法 | GET |
| 是否认证 | 是 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| userId | Long | 是 | `1` | 用户ID |

**请求示例**：
```
GET /api/user/1 HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
```

**权限说明**：
- 用户可以查看自己的信息
- 管理员可以查看所有用户信息

**响应结果**：
同"获取当前用户信息"接口

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 2,
    "username": "lisi",
    "email": "lisi@example.com",
    "phone": "13900139000",
    "realName": "李四",
    "avatarUrl": "https://example.com/avatar2.jpg",
    "userType": "TEACHER",
    "status": "ACTIVE",
    "lastLoginAt": "2026-02-01T09:00:00",
    "lastLoginIp": "192.168.1.101",
    "createdAt": "2026-01-20T10:00:00",
    "updatedAt": "2026-02-01T09:00:00"
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 2004 | 无权限访问 |
| 1007 | 用户不存在 |
| 500 | 系统异常 |

### 3.3 分页获取用户列表

仅管理员可调用，分页查询用户列表。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/page` |
| 请求方法 | POST |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| page | Integer | 否 | 1 | 页码，从1开始 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | 空 | 搜索关键词（用户名/邮箱/真实姓名） |

**请求示例**：
```json
{
  "page": 1,
  "size": 10,
  "keyword": "张"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 分页结果对象 |
| data.records | Array | 用户信息列表 |
| data.total | Long | 总记录数 |
| data.size | Integer | 每页大小 |
| data.current | Integer | 当前页码 |
| data.pages | Long | 总页数 |
| timestamp | Long | 时间戳 |

**响应示例**：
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
        "lastLoginAt": "2026-02-01T10:30:00",
        "lastLoginIp": "192.168.1.100",
        "createdAt": "2026-01-15T08:00:00",
        "updatedAt": "2026-02-01T10:30:00"
      },
      {
        "id": 3,
        "username": "zhangwei",
        "email": "zhangwei@example.com",
        "phone": "13700137000",
        "realName": "张伟",
        "avatarUrl": "https://example.com/avatar3.jpg",
        "userType": "TEACHER",
        "status": "ACTIVE",
        "lastLoginAt": "2026-02-01T08:00:00",
        "lastLoginIp": "192.168.1.102",
        "createdAt": "2026-01-10T12:00:00",
        "updatedAt": "2026-02-01T08:00:00"
      }
    ],
    "total": 50,
    "size": 10,
    "current": 1,
    "pages": 5
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 2004 | 权限不足（非管理员） |
| 500 | 系统异常 |

### 3.4 修改用户信息

修改用户的非敏感信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/update` |
| 请求方法 | POST |
| 是否认证 | 是 |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `1` | 用户ID |
| avatarUrl | String | 否 | 有效URL | 头像URL |
| phone | String | 否 | 11位手机号 | 手机号 |
| realName | String | 否 | 2-50字符 | 真实姓名 |

**请求示例**：
```json
{
  "id": 1,
  "avatarUrl": "https://example.com/new-avatar.jpg",
  "phone": "13800138000",
  "realName": "张三丰"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数格式错误（手机号格式不正确） |
| 401 | 未认证或Token无效 |
| 2004 | 无权限修改他人信息 |
| 500 | 系统异常 |

**权限规则**：
- 用户可以修改自己的信息
- 管理员可以修改所有用户信息

### 3.5 修改密码

通过验证旧密码并修改为新密码。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/change-password` |
| 请求方法 | POST |
| 是否认证 | 是 |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| oldPassword | String | 是 | 8-20字符 | 旧密码 |
| newPassword | String | 是 | 8-20字符 | 新密码（不能与旧密码相同） |
| confirmPassword | String | 是 | 与newPassword一致 | 确认新密码 |

**请求示例**：
```json
{
  "oldPassword": "OldPassword@123",
  "newPassword": "NewPassword@456",
  "confirmPassword": "NewPassword@456"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数验证失败（密码格式、两次密码不一致） |
| 401 | 未认证或Token无效 |
| 1003 | 旧密码错误 |
| 500 | 系统异常 |

**密码规则**：
- 长度：8-20个字符
- 新密码不能与旧密码相同

### 3.6 用户登出

清除登录状态和令牌。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/logout` |
| 请求方法 | POST |
| 是否认证 | 是 |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求示例**：
```
POST /api/user/logout HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
Content-Type: application/json
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**登出处理**：
- Access Token加入黑名单（在JWT过期前不可再次使用）
- Refresh Token从Redis中清除
- 清除Spring Security认证上下文

**前端调用示例**：
```javascript
async function logout() {
  try {
    const response = await axios.post('/api/user/logout');
    
    // 清除本地存储的Token
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    
    // 清除Axios默认头
    delete axios.defaults.headers.common['Authorization'];
    
    if (response.data.code === 200) {
      // 跳转到登录页
      window.location.href = '/login';
      return { success: true };
    }
    return { success: false, message: response.data.message };
  } catch (error) {
    // 即使请求失败，也清除本地状态
    localStorage.removeItem('accessToken');
    localStorage.removeItem('refreshToken');
    return { success: true }; // 登出始终视为成功
  }
}
```

### 3.7 检查用户名是否存在

用于前端实时验证用户名是否可用。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/check-username` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| username | String | 是 | `zhangsan` | 要检查的用户名 |

**请求示例**：
```
GET /api/user/check-username?username=zhangsan HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Boolean | true=已存在，false=不存在 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": true,
  "timestamp": 1672531200000
}
```

**前端调用示例（表单验证）**：
```javascript
// Vue3 + VeeValidate 示例
import { useField } from 'vee-validate';
import * as yup from 'yup';
import axios from 'axios';

const validationSchema = yup.object({
  username: yup
    .string()
    .required('用户名不能为空')
    .min(3, '用户名至少3个字符')
    .matches(/^[a-zA-Z0-9_-]+$/, '用户名只能包含字母、数字、下划线和连字符')
    .test('username-available', '用户名已存在', async (value) => {
      if (!value) return true;
      const response = await axios.get('/api/user/check-username', {
        params: { username: value }
      });
      return response.data.data === false;
    })
});

// 在表单中使用
const { value: username, errorMessage: usernameError } = useField('username');
```

### 3.8 检查邮箱是否存在

用于前端实时验证邮箱唯一性。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/check-email` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| email | String | 是 | `user@example.com` | 要检查的邮箱 |

**请求示例**：
```
GET /api/user/check-email?email=user@example.com HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Boolean | true=已存在，false=不存在 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": false,
  "timestamp": 1672531200000
}
```

### 3.9 删除用户

管理员删除用户（软删除）。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/{userId}` |
| 请求方法 | DELETE |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| userId | Long | 是 | `1` | 要删除的用户ID |

**请求示例**：
```
DELETE /api/user/2 HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 2004 | 权限不足 |
| 500 | 系统异常 |

**注意事项**：
- 删除为软删除，实际设置deletedAt时间戳
- 用户数据仍存在于数据库中，只是标记为已删除

### 3.10 禁用用户

管理员禁用用户账号。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/{userId}/disable` |
| 请求方法 | POST |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| userId | Long | 是 | `1` | 要禁用的用户ID |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| reason | String | 否 | "违规操作" | 禁用原因 |

**请求示例**：
```json
{
  "reason": "违规操作"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 2004 | 权限不足 |
| 500 | 系统异常 |

**禁用效果**：
- 用户状态变为SUSPENDED
- 用户无法登录系统
- 用户的所有Token失效

### 3.11 启用用户

管理员启用已禁用的用户账户。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/{userId}/enable` |
| 请求方法 | POST |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| userId | Long | 是 | `1` | 要启用的用户ID |

**请求示例**：
```
POST /api/user/1/enable HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

### 3.12 设置用户类型

管理员修改用户的职位类型。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/user/{userId}/set-type` |
| 请求方法 | POST |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| userId | Long | 是 | `1` | 用户ID |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| userType | String | 是 | STUDENT/TEACHER/ADMIN/SUPER_ADMIN | 用户类型 |

**请求示例**：
```json
{
  "userType": "TEACHER"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数错误 |
| 401 | 未认证或Token无效 |
| 2004 | 权限不足 |
| 500 | 系统异常 |

**权限层级**：
- SUPER_ADMIN可以设置任何用户类型
- ADMIN可以设置STUDENT/TEACHER/ADMIN
- 不能设置高于自己权限的用户类型

---

## 4. 学科模块

学科模块负责学科（课程/专业）的CRUD操作。

### 4.1 获取所有活跃学科

获取所有状态为活跃的学科列表。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/subjects/active` |
| 请求方法 | GET |
| 是否认证 | 否 |

**请求示例**：
```
GET /api/subjects/active HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Array | 学科列表 |
| data[].subjectName | String | 学科名称 |
| data[].subjectCode | String | 学科代码 |
| data[].description | String | 学科描述 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "subjectName": "计算机科学",
      "subjectCode": "CS",
      "description": "计算机科学与技术专业课程"
    },
    {
      "subjectName": "数学",
      "subjectCode": "MATH",
      "description": "高等数学相关课程"
    },
    {
      "subjectName": "英语",
      "subjectCode": "ENGLISH",
      "description": "英语语言学习课程"
    }
  ],
  "timestamp": 1672531200000
}
```

**缓存说明**：
- 该接口结果会被缓存到Redis
- 缓存有效期为1小时
- 学科数据变更时会自动刷新缓存

### 4.2 根据学科代码获取学科详情

根据学科代码获取学科详细信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/subjects/code/{code}` |
| 请求方法 | GET |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| code | String | 是 | `CS` | 学科代码 |

**请求示例**：
```
GET /api/subjects/code/CS HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 学科信息对象 |
| data.subjectName | String | 学科名称 |
| data.subjectCode | String | 学科代码 |
| data.description | String | 学科描述 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "subjectName": "计算机科学",
    "subjectCode": "CS",
    "description": "计算机科学与技术专业课程"
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 3402 | 学科不存在 |

### 4.3 分页查询学科

管理员分页查询学科列表。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/subjects/page` |
| 请求方法 | POST |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| page | Integer | 否 | 1 | 页码，从1开始 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | 空 | 搜索关键词（名称/代码/描述） |

**请求示例**：
```json
{
  "page": 1,
  "size": 10,
  "keyword": "计算机"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 分页结果对象 |
| data.records | Array | 学科列表 |
| data.records[].id | Long | 学科ID |
| data.records[].subjectName | String | 学科名称 |
| data.records[].subjectCode | String | 学科代码 |
| data.records[].description | String | 学科描述 |
| data.records[].createdAt | DateTime | 创建时间 |
| data.records[].updatedAt | DateTime | 更新时间 |
| data.total | Long | 总记录数 |
| data.size | Integer | 每页大小 |
| data.current | Integer | 当前页码 |
| data.pages | Long | 总页数 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 1,
        "subjectName": "计算机科学",
        "subjectCode": "CS",
        "description": "计算机科学与技术专业课程",
        "createdAt": "2026-01-01T00:00:00",
        "updatedAt": "2026-01-15T10:00:00"
      }
    ],
    "total": 10,
    "size": 10,
    "current": 1,
    "pages": 1
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 2004 | 权限不足 |

### 4.4 创建学科

管理员创建新学科。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/subjects` |
| 请求方法 | POST |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| subjectName | String | 是 | 1-100字符 | 学科名称 |
| subjectCode | String | 是 | 2-20字符，大写字母 | 学科代码，唯一标识 |
| description | String | 否 | 0-500字符 | 学科描述 |

**请求示例**：
```json
{
  "subjectName": "人工智能",
  "subjectCode": "AI",
  "description": "人工智能相关课程"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Long | 新创建的学科ID |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "学科创建成功",
  "data": 11,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数错误 |
| 3401 | 学科代码已存在 |
| 500 | 系统异常 |

### 4.5 更新学科

管理员更新学科信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/subjects/{id}` |
| 请求方法 | PUT |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `1` | 学科ID |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| subjectName | String | 否 | 1-100字符 | 学科名称 |
| subjectCode | String | 否 | 2-20字符，大写字母 | 学科代码 |
| description | String | 否 | 0-500字符 | 学科描述 |

**请求示例**：
```json
{
  "subjectName": "计算机科学与技术",
  "subjectCode": "CS",
  "description": "计算机科学与技术专业课程体系"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "学科更新成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数错误 |
| 3401 | 学科代码已存在（被其他学科使用） |
| 3402 | 学科不存在 |
| 500 | 系统异常 |

### 4.6 删除学科

管理员删除学科（软删除）。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/subjects/{id}` |
| 请求方法 | DELETE |
| 是否认证 | 是（需ADMIN或SUPER_ADMIN权限） |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `1` | 学科ID |

**请求示例**：
```
DELETE /api/subjects/1 HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "学科删除成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 2004 | 权限不足 |
| 3402 | 学科不存在 |
| 500 | 系统异常 |

**级联影响**：
- 删除学科后，该学科下的文章、视频等资源不会自动删除
- 前端应根据学科ID查询时自行过滤已删除的学科

---

## 5. 文章模块

文章模块负责文章的创建、更新、删除、查询等操作。

### 5.1 创建文章

创建新文章。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/articles` |
| 请求方法 | POST |
| 是否认证 | 是 |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| title | String | 是 | 1-255字符 | 文章标题 |
| content | String | 是 | - | 文章内容（HTML或Markdown格式） |
| summary | String | 否 | 0-500字符 | 文章摘要 |
| coverUrl | String | 否 | 有效URL | 封面图片URL |
| subjectId | Long | 是 | `1` | 所属学科ID |
| tags | Array[String] | 否 | ["Java", "Spring"] | 文章标签，最多5个 |
| status | String | 是 | DRAFT/PUBLISHED/OFFLINE | 发布状态 |

**请求示例**：
```json
{
  "title": "Spring Boot入门指南",
  "content": "<p>Spring Boot是Spring框架的简化版本...</p>",
  "summary": "本文介绍Spring Boot的基础知识和快速入门方法",
  "coverUrl": "https://example.com/cover.jpg",
  "subjectId": 1,
  "tags": ["Java", "Spring Boot", "后端开发"],
  "status": "DRAFT"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Long | 新创建的文章ID |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "文章创建成功",
  "data": 100,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数验证失败（标题为空、标签超过5个等） |
| 401 | 未认证或Token无效 |
| 500 | 系统异常 |

**标签限制**：
- 最多5个标签
- 标签名长度2-20字符
- 标签名不能包含特殊字符

### 5.2 更新文章

更新已有文章。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/articles/{id}` |
| 请求方法 | PUT |
| 是否认证 | 是 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**请求头**：
| 参数名 | 必填 | 说明 |
|--------|------|------|
| Authorization | 是 | Bearer {accessToken} |

**请求参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| title | String | 否 | 1-255字符 | 文章标题 |
| content | String | 否 | - | 文章内容 |
| summary | String | 否 | 0-500字符 | 文章摘要 |
| coverUrl | String | 否 | 有效URL | 封面图片URL |
| subjectId | Long | 否 | `1` | 所属学科ID |
| tags | Array[String] | 否 | ["Java", "Spring"] | 文章标签 |
| status | String | 否 | DRAFT/PUBLISHED/OFFLINE | 发布状态 |

**请求示例**：
```json
{
  "title": "Spring Boot进阶指南",
  "content": "<p>本文介绍Spring Boot的高级特性...</p>",
  "status": "PUBLISHED"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "文章更新成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**权限规则**：
- 文章作者可以修改自己的文章
- 管理员可以修改所有文章

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 400 | 参数验证失败 |
| 401 | 未认证或Token无效 |
| 3102 | 非本人文章，无权修改 |
| 500 | 系统异常 |

### 5.3 删除文章

删除文章（软删除）。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/articles/{id}` |
| 请求方法 | DELETE |
| 是否认证 | 是 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**请求示例**：
```
DELETE /api/articles/100 HTTP/1.1
Host: localhost:8080
Authorization: Bearer {accessToken}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | null | 无返回数据 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "文章删除成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**权限规则**：
- 文章作者可以删除自己的文章
- 管理员可以删除所有文章

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 401 | 未认证或Token无效 |
| 3102 | 非本人文章，无权删除 |
| 500 | 系统异常 |

### 5.4 获取文章详情

获取文章的详细信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/articles/{id}` |
| 请求方法 | GET |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**请求示例**：
```
GET /api/articles/100 HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 文章详情对象 |
| data.id | Long | 文章ID |
| data.title | String | 文章标题 |
| data.summary | String | 文章摘要 |
| data.coverUrl | String | 封面图片URL |
| data.content | String | 文章内容 |
| data.authorName | String | 作者用户名 |
| data.subjectName | String | 学科名称 |
| data.viewCount | Long | 浏览量 |
| data.tags | Array[String] | 标签列表 |
| data.createdAt | DateTime | 创建时间 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 100,
    "title": "Spring Boot入门指南",
    "summary": "本文介绍Spring Boot的基础知识和快速入门方法",
    "coverUrl": "https://example.com/cover.jpg",
    "content": "<p>Spring Boot是Spring框架的简化版本...</p>",
    "authorName": "zhangsan",
    "subjectName": "计算机科学",
    "viewCount": 1234,
    "tags": ["Java", "Spring Boot"],
    "createdAt": "2026-02-01T10:00:00"
  },
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 3101 | 文章不存在 |

### 5.5 获取热门文章

获取热门文章列表（按浏览量排序）。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/articles/hot` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| limit | Integer | 否 | 10 | 返回数量限制 |

**请求示例**：
```
GET /api/articles/hot?limit=5 HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Array | 热门文章列表 |
| data[].id | Long | 文章ID |
| data[].title | String | 文章标题 |
| data[].summary | String | 文章摘要 |
| data[].coverUrl | String | 封面图片URL |
| data[].authorName | String | 作者用户名 |
| data[].viewCount | Long | 浏览量 |
| data[].tags | Array[String] | 标签列表 |
| data[].createdAt | DateTime | 创建时间 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 100,
      "title": "Spring Boot入门指南",
      "summary": "本文介绍Spring Boot的基础知识",
      "coverUrl": "https://example.com/cover.jpg",
      "authorName": "zhangsan",
      "viewCount": 1234,
      "tags": ["Java", "Spring Boot"],
      "createdAt": "2026-02-01T10:00:00"
    },
    {
      "id": 99,
      "title": "Vue3 组合式API详解",
      "summary": "Vue3组合式API的全面解析",
      "coverUrl": "https://example.com/cover2.jpg",
      "authorName": "lisi",
      "viewCount": 987,
      "tags": ["Vue", "前端"],
      "createdAt": "2026-01-30T15:00:00"
    }
  ],
  "timestamp": 1672531200000
}
```

### 5.6 分页查询文章

分页查询文章列表，支持多条件筛选。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/articles/page` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | 空 | 搜索关键词（标题/内容） |
| subjectId | Long | 否 | 空 | 学科ID筛选 |
| status | String | 否 | 空 | 文章状态（DRAFT/PUBLISHED/OFFLINE） |
| authorId | Long | 否 | 空 | 作者ID筛选 |
| startTime | DateTime | 否 | 空 | 创建时间起始 |
| endTime | DateTime | 否 | 空 | 创建时间结束 |

**请求示例**：
```json
{
  "current": 1,
  "size": 10,
  "keyword": "Spring",
  "subjectId": 1,
  "status": "PUBLISHED"
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 分页结果对象 |
| data.records | Array | 文章列表 |
| data.total | Long | 总记录数 |
| data.size | Integer | 每页大小 |
| data.current | Integer | 当前页码 |
| data.pages | Long | 总页数 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 100,
        "title": "Spring Boot入门指南",
        "summary": "本文介绍Spring Boot的基础知识",
        "coverUrl": "https://example.com/cover.jpg",
        "authorName": "zhangsan",
        "subjectName": "计算机科学",
        "viewCount": 1234,
        "tags": ["Java", "Spring Boot"],
        "createdAt": "2026-02-01T10:00:00"
      }
    ],
    "total": 50,
    "size": 10,
    "current": 1,
    "pages": 5
  },
  "timestamp": 1672531200000
}
```

**前端调用示例（Vue3）**：
```javascript
import { ref, reactive } from 'vue';
import axios from 'axios';

function useArticles() {
  const articles = ref([]);
  const pagination = reactive({
    current: 1,
    size: 10,
    total: 0,
    pages: 0
  });
  const loading = ref(false);

  const fetchArticles = async (query = {}) => {
    loading.value = true;
    try {
      const response = await axios.post('/api/articles/page', {
        current: pagination.current,
        size: pagination.size,
        ...query
      });
      
      if (response.data.code === 200) {
        const { records, total, pages } = response.data.data;
        articles.value = records;
        pagination.total = total;
        pagination.pages = pages;
      }
    } catch (error) {
      console.error('获取文章列表失败:', error);
    } finally {
      loading.value = false;
    }
  };

  const changePage = (page) => {
    pagination.current = page;
    fetchArticles();
  };

  return {
    articles,
    pagination,
    loading,
    fetchArticles,
    changePage
  };
}
```

---

## 6. 视频模块

视频模块负责视频资源的查询和播放统计。

### 6.1 分页查询视频

分页查询视频列表。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/videos/page` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | 空 | 搜索关键词（标题/描述） |
| subjectId | Long | 否 | 空 | 学科ID筛选 |

**请求示例**：
```json
{
  "current": 1,
  "size": 10,
  "keyword": "Java",
  "subjectId": 1
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 分页结果对象 |
| data.records | Array | 视频列表 |
| data.total | Long | 总记录数 |
| data.size | Integer | 每页大小 |
| data.current | Integer | 当前页码 |
| data.pages | Long | 总页数 |
| timestamp | Long | 时间戳 |

**视频列表字段**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | Long | 视频ID |
| title | String | 视频标题 |
| description | String | 视频描述 |
| videoUrl | String | 视频播放URL |
| coverUrl | String | 封面图片URL |
| uploaderName | String | 上传者用户名 |
| subjectName | String | 学科名称 |
| viewCount | Long | 播放量 |
| duration | Integer | 时长（秒） |
| status | String | 视频状态 |
| createdAt | DateTime | 创建时间 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "records": [
      {
        "id": 10,
        "title": "Java入门教程",
        "description": "Java编程语言入门教程",
        "videoUrl": "https://example.com/video1.mp4",
        "coverUrl": "https://example.com/video-cover.jpg",
        "uploaderName": "teacher1",
        "subjectName": "计算机科学",
        "viewCount": 5000,
        "duration": 3600,
        "status": "PUBLISHED",
        "createdAt": "2026-01-15T10:00:00"
      }
    ],
    "total": 20,
    "size": 10,
    "current": 1,
    "pages": 2
  },
  "timestamp": 1672531200000
}
```

### 6.2 获取视频详情

获取视频的详细信息。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/videos/{id}` |
| 请求方法 | GET |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `10` | 视频ID |

**请求示例**：
```
GET /api/videos/10 HTTP/1.1
Host: localhost:8080
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| code | Integer | 状态码 |
| message | String | 响应消息 |
| data | Object | 视频详情对象 |
| data.id | Long | 视频ID |
| data.title | String | 视频标题 |
| data.description | String | 视频描述 |
| data.videoUrl | String | 视频播放URL |
| data.coverUrl | String | 封面图片URL |
| data.uploaderName | String | 上传者用户名 |
| data.subjectName | String | 学科名称 |
| data.viewCount | Long | 播放量 |
| data.duration | Integer | 时长（秒） |
| data.status | String | 视频状态 |
| data.createdAt | DateTime | 创建时间 |
| timestamp | Long | 时间戳 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 10,
    "title": "Java入门教程",
    "description": "Java编程语言入门教程，从零开始学习Java",
    "videoUrl": "https://example.com/video1.mp4",
    "coverUrl": "https://example.com/video-cover.jpg",
    "uploaderName": "teacher1",
    "subjectName": "计算机科学",
    "viewCount": 5000,
    "duration": 3600,
    "status": "PUBLISHED",
    "createdAt": "2026-01-15T10:00:00"
  },
  "timestamp": 1672531200000
}
```

### 6.3 增加播放量

增加视频播放量统计。

**接口信息**：
| 项目 | 说明 |
|------|------|
| 请求路径 | `/api/videos**
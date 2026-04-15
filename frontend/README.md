# AI Teaching Platform Frontend

基于 Vue 3 + TypeScript + Element Plus 的 AI 教学平台前端项目。

## 技术栈

- **Vue 3** - 渐进式 JavaScript 框架
- **TypeScript** - JavaScript 的超集，提供类型安全
- **Vite** - 下一代前端构建工具
- **Vue Router** - Vue.js 官方路由
- **Pinia** - Vue 状态管理库
- **Element Plus** - 基于 Vue 3 的组件库
- **Axios** - HTTP 客户端
- **Day.js** - 轻量级日期处理库

## 项目结构

```
frontend/
├── public/                 # 静态资源
├── src/
│   ├── api/               # API 请求模块
│   │   ├── auth.ts        # 认证相关 API
│   │   ├── user.ts        # 用户相关 API
│   │   ├── subject.ts     # 学科相关 API
│   │   └── index.ts       # API 统一导出
│   ├── assets/            # 资源文件
│   ├── components/        # 公共组件
│   │   └── MainLayout.vue # 主布局组件
│   ├── router/            # 路由配置
│   │   └── index.ts       # 路由定义
│   ├── stores/            # Pinia 状态管理
│   │   └── user.ts        # 用户状态
│   ├── types/             # TypeScript 类型定义
│   │   └── index.ts       # 类型统一导出
│   ├── utils/             # 工具函数
│   │   └── request.ts     # Axios 封装
│   ├── views/             # 页面组件
│   │   ├── admin/         # 管理后台页面
│   │   │   ├── Layout.vue
│   │   │   ├── UserManagement.vue
│   │   │   └── SubjectManagement.vue
│   │   ├── auth/          # 认证页面
│   │   │   ├── Login.vue
│   │   │   ├── Register.vue
│   │   │   └── ForgotPassword.vue
│   │   ├── user/          # 用户页面
│   │   │   ├── Profile.vue
│   │   │   └── ChangePassword.vue
│   │   ├── Home.vue       # 首页
│   │   └── NotFound.vue   # 404页面
│   ├── App.vue            # 根组件
│   ├── main.ts            # 入口文件
│   ├── env.d.ts           # 环境变量类型声明
│   └── shims-vue.d.ts     # Vue 类型声明
├── index.html             # HTML 模板
├── package.json           # 项目依赖
├── tsconfig.json          # TypeScript 配置
├── vite.config.ts         # Vite 配置
└── .env                   # 环境变量
```

## 功能模块

### 1. 认证模块
- **登录** (`/login`) - 用户名密码登录，支持记住我功能
- **注册** (`/register`) - 邮箱验证码注册，实时检查用户名/邮箱是否已存在
- **忘记密码** (`/forgot-password`) - 邮箱验证码重置密码

### 2. 用户模块
- **个人资料** (`/profile`) - 查看和修改用户信息
- **修改密码** (`/change-password`) - 修改当前用户密码

### 3. 首页
- 显示欢迎信息和用户信息
- 展示活跃学科列表
- 快捷统计展示

### 4. 管理后台 (需要管理员权限)
- **用户管理** (`/admin/users`)
  - 用户列表展示
  - 搜索用户
  - 设置用户类型
  - 禁用/启用用户
  - 删除用户
- **学科管理** (`/admin/subjects`)
  - 学科列表展示
  - 添加新学科
  - 编辑学科信息

## API 对接

项目已完整对接以下后端 API：

### 认证 API (`/api/auth`)
| 方法 | 路径 | 功能 |
|------|------|------|
| POST | `/auth/code/send` | 发送验证码 |
| POST | `/auth/register` | 用户注册 |
| POST | `/auth/login` | 用户登录 |
| POST | `/auth/reset-password` | 重置密码 |

### 用户 API (`/api/user`)
| 方法 | 路径 | 功能 |
|------|------|------|
| GET | `/user/info` | 获取当前用户信息 |
| GET | `/user/{userId}` | 根据ID获取用户信息 |
| POST | `/user/update` | 更新用户信息 |
| POST | `/user/change-password` | 修改密码 |
| POST | `/user/logout` | 退出登录 |
| GET | `/user/check-username` | 检查用户名是否存在 |
| GET | `/user/check-email` | 检查邮箱是否存在 |
| DELETE | `/user/{userId}` | 删除用户 |
| POST | `/user/{userId}/disable` | 禁用用户 |
| POST | `/user/{userId}/enable` | 启用用户 |
| POST | `/user/{userId}/set-type` | 设置用户类型 |

### 学科 API (`/api/subjects`)
| 方法 | 路径 | 功能 |
|------|------|------|
| GET | `/subjects/active` | 获取所有活跃学科 |
| GET | `/subjects/code/{code}` | 根据代码获取学科 |
| POST | `/subjects` | 创建学科 |
| PUT | `/subjects/{id}` | 更新学科 |

## 快速开始

### 安装依赖
```bash
npm install
```

### 启动开发服务器
```bash
npm run dev
```

### 构建生产版本
```bash
npm run build
```

### 预览生产构建
```bash
npm run preview
```

## 环境变量

| 变量名 | 说明 | 默认值 |
|--------|------|--------|
| VITE_API_BASE_URL | API 基础路径 | http://localhost:8080 |

## 注意事项

1. **后端要求**: 项目需要后端服务运行在 `http://localhost:8080`
2. **未实现接口**:
   - 用户列表分页查询接口 (`GET /api/user/list`)
   - 删除学科接口
   以上接口前端已预留位置，等待后端实现

## 开发规范

- 使用 TypeScript 进行类型检查
- 遵循 Vue 3 Composition API 风格
- 使用 Element Plus 组件库保持UI一致性
- API 请求统一通过 `src/api` 目录下的模块发起
- 状态管理统一使用 Pinia

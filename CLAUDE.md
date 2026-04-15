# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

AI Teaching Platform (AI教学平台) — a full-stack web application for online education with AI-assisted features. The platform supports four user roles: `STUDENT`, `TEACHER`, `ADMIN`, `SUPER_ADMIN`. All UI text, comments, and documentation are in Chinese (zh-CN).

## Tech Stack

- **Backend**: Java 17, Spring Boot 3.2, MyBatis-Plus 3.5.4, Lombok, Spring Security + JWT (jjwt 0.11.5), Spring AI (Aliyun DashScope, model: `qwen-vl-plus`, OpenAI-compatible API), Thymeleaf (email templates), JavaCV (video frame extraction), WebSocket
- **Frontend**: Vue 3, TypeScript 5.3, Vite 5, Pinia, Vue Router 4, Element Plus, Axios, marked v17 (Markdown rendering), dayjs
- **Infrastructure**: MySQL 8.0+, Redis 6.0+ (with Redisson 3.24), RabbitMQ 3.8+, Tencent Cloud COS (file storage)
- **Runtime**: JDK 17+, Node.js 18+ (20 LTS recommended), Python 3 for the Bilibili scraper

## Common Commands

### Frontend (`frontend/`)
```bash
npm install
npm run dev          # Dev server on port 3000, proxies /api → localhost:8080
npm run build        # vue-tsc type-check then Vite build (output: dist/)
npm run lint         # ESLint auto-fix (.vue, .ts, .tsx, .js)
npm run preview      # Preview built frontend
```

### Backend (`backend/teach/`)
```bash
# Linux/macOS
./mvnw clean package -DskipTests              # Build JAR → target/teach-1.0.0.jar
./mvnw test                                   # Run all tests
./mvnw test -Dtest=ClassName                  # Run a single test class
./mvnw spring-boot:run                        # Run backend in dev profile

# Windows（使用 mvnw.cmd）
mvnw.cmd clean package -DskipTests
mvnw.cmd test
mvnw.cmd spring-boot:run

# 运行打包后的应用
java -jar target/teach-1.0.0.jar              # 默认使用 dev profile
java -jar target/teach-1.0.0.jar --spring.profiles.active=prod
```

### Database
```bash
mysql -u root -p ai_teach_platform < database/init.sql   # Initialize schema + seed data
```

### Python Scraper (`爬虫/`)
```bash
pip install yt-dlp
# ffmpeg must be on PATH (or auto-discovered by the script)
```

## Development Environment

- Frontend dev server: `http://localhost:3000`
- Backend API: `http://localhost:8080`
- Frontend uses Vite proxy for `/api/*` → backend
- Backend dev/prod configuration lives in `backend/teach/src/main/resources/application-*.yml`
- Local infrastructure and credential details should be read from local config files rather than copied into docs

### Configuration Files

- `application.yml` — 公共配置（JWT secret/过期时间、MyBatis-Plus、文件上传限制 100MB）
- `application-dev.yml` — 开发环境配置（MySQL、Redis、RabbitMQ、COS、邮件、AI API 连接信息）
- **注意：目前 resources 中没有 `application-prod.yml`**，生产部署需自行创建或通过命令行参数覆盖
- `redisson-config.yml` — Redisson 单节点 Redis 连接配置
- 项目引入了 `spring-dotenv`（me.paulschwarz:spring-dotenv:2.5.4），支持通过根目录 `.env` 文件管理敏感配置
- Frontend env files: `frontend/.env`, `.env.development`, `.env.production` — control `VITE_API_BASE_URL` (defaults to `http://localhost:8080`)

## Architecture

### Big Picture

The repository is split into three cooperating parts:

- `frontend/` — Vue 3 SPA for students, teachers, and admins
- `backend/teach/` — Spring Boot API and async processing backend
- `爬虫/` — Python Bilibili crawler invoked by the backend via `ProcessBuilder`

The dominant application flow is:

1. Frontend calls backend APIs through Axios modules under `frontend/src/api/`
2. Backend controllers return a unified `R<T>` response envelope
3. Authentication is JWT-based, enforced by Spring Security and mirrored by frontend route guards
4. Some backend work is asynchronous through RabbitMQ consumers and scheduled tasks
5. Video import from Bilibili crosses the Java/Python boundary through the scraper scripts

### Backend (`backend/teach/src/main/java/com/teach/teach/`)

This is a conventional Spring Boot layered application:

- `controller/` exposes `/api/**` REST endpoints
- `service/` and `service/impl/` contain business logic
- `mapper/` uses MyBatis-Plus for persistence
- `entity/`, `dto/`, and `vo/` separate persistence models, request payloads, and response shapes
- `common/` defines the shared response wrapper `R<T>` and response code enum `RC`
- `exception/` centralizes error handling so controllers and security failures are normalized into `R<T>` responses
- `security/` and `config/SecurityConfig` implement stateless JWT auth
- `mq/` and `task/` handle asynchronous processing outside the request/response path
- `utils/` contains cross-cutting helpers such as COS upload, token blacklisting, permission checks, and video frame extraction
- `enums/` defines typed enumerations for domain statuses (`UserType`, `UserStatus`, `ArticleStatus`, `VideoStatus`, `CourseStatus`, `CourseEnrollmentStatus`, `FileType`, `FileModule`, `NotificationLevel`, etc.)

Important backend behaviors that are easy to miss without reading multiple files:

- **Every endpoint should return `R<T>`**. Frontend code expects `response.data.code === 200` rather than raw HTTP success semantics.
- **Security is split across Spring Security and app-level permission checks**. `SecurityConfig` handles coarse route protection, while `PermissionCheckUtil` handles hierarchical role checks where needed.
- **Logout is stateful even though auth is JWT-based**. Tokens are blacklisted in Redis via `TokenBlacklistUtil`.
- **Async dispatch is intentionally permitted** in security config to support SSE/streaming style responses.
- **MyBatis-Plus adds protection and pagination globally** via configured interceptors, including full-table update/delete protection.
- **Soft delete uses `deletedAt` with `@TableLogic`**, so deletion behavior is not simple physical deletion.
- **Lombok is used throughout** for `@Data`, `@Getter`, `@Setter`, `@Builder`, etc. on entities, DTOs, and VOs. Ensure Lombok annotation processing is enabled in your IDE.
- **No MyBatis XML mappers exist** — all persistence uses MyBatis-Plus annotation-based mappers (despite `mapper-locations` being configured in `application.yml`).

#### Error Handling Pattern

业务错误统一通过 `BusinessException` 抛出，由 `GlobalExceptionHandler`（`@RestControllerAdvice`）捕获并转为 `R<T>` 响应。新增业务校验时应遵循此模式：

```java
// 在 Service 中抛出
throw new BusinessException("用户名已存在");            // 默认 code = RC.ERROR
throw new BusinessException(RC.USER_NOT_FOUND);         // 使用 RC 枚举
throw new BusinessException(1001, "自定义错误码和消息");  // 指定 code

// GlobalExceptionHandler 已统一处理的异常类型：
// BusinessException, BadCredentialsException, AccessDeniedException,
// AuthenticationException, MethodArgumentNotValidException, BindException,
// HttpMessageNotReadableException, 以及兜底的 Exception
```

### Frontend (`frontend/src/`)

The frontend is a Vue 3 SPA organized around route areas and shared infrastructure:

- `api/` wraps backend endpoints and routes all requests through `utils/request.ts`
- `utils/request.ts` attaches `Authorization: Bearer <token>`, unwraps the backend `R<T>` response, and redirects to `/login` on HTTP 401
- `stores/user.ts` is the source of truth for auth state, token persistence, and current user loading
- `router/index.ts` uses `meta.requiresAuth` and `meta.roles` for navigation control
- `views/` is organized by role/public area (`auth/`, `admin/`, `teacher/`, `user/`, plus public pages)
- `components/` contains reusable layout and feature components

Important frontend behaviors:

- **The frontend assumes the backend's wrapped response format**; if backend handlers return a different shape, requests will fail in the Axios interceptor path.
- **Role enforcement happens in the router as well as the backend**. Unauthorized frontend routes are redirected away silently for role mismatches.
- **User session restoration happens on startup** through `stores/user.ts`, pulling tokens from `localStorage` or `sessionStorage` depending on "remember me".
- **Path alias `@` maps to `src/`** in the Vite config.
- **深色主题默认强制启用**：`main.ts` 中通过 `initTheme()` 初始化，使用 Element Plus dark 命名空间。
- **Markdown 渲染使用 `marked` 库**（v17），文章内容在前端通过 marked 解析为 HTML 展示。
- **Axios 全局超时 15 秒**，响应拦截器按 `data.code === 200` 判断成功，401 自动跳转登录页并清除本地 token。
- **TypeScript strict mode is enabled** (`noUnusedLocals`, `noUnusedParameters`, `noFallthroughCasesInSwitch`) — `vue-tsc` type-checking runs before every production build.

### Authentication and Roles

- Public backend endpoints include `/api/auth/**` and username/email availability checks
- `/api/admin/**` requires `ROLE_ADMIN` or `ROLE_SUPER_ADMIN`
- Most other backend routes require authentication
- Role values are `STUDENT`, `TEACHER`, `ADMIN`, `SUPER_ADMIN`
- Frontend route metadata mirrors these role checks to shape the UI and navigation

#### RBAC 现状（重要）

数据库中已建好 `role`、`permission`、`user_role`、`role_permission` 四张 RBAC 表，对应的 Entity 也已存在，**但目前并未在业务中启用**。当前权限控制仍使用 `user.userType` 字段 + `PermissionCheckUtil` 工具类进行硬编码式角色判断。完整的 RBAC 迁移方案详见 `RBAC实现方案.md`，计划分 4 阶段实施（数据初始化 → SecurityUser 改造 → Controller 迁移 → 前端指令接入）。

### Async and Integration Boundaries

- **RabbitMQ** is used for email sending and video processing
- **`VideoProcessConsumer`** extracts a video frame, uploads the generated cover to COS, then publishes the video
- **Scheduled tasks** sync Redis-backed video interaction/view data back into MySQL periodically
- **Bilibili import** is implemented as a Java service calling Python scripts, so failures can come from either Java code or the local Python/ffmpeg/yt-dlp environment

### Redis Caching Architecture

Redis 缓存使用 TTL + 随机抖动防止缓存雪崩，关键缓存键模式：

| 用途 | Key 模式 | TTL |
|------|----------|-----|
| 课程详情 | `course:detail:{id}` | 30min + 随机抖动 |
| 课程列表页 | `course:page:{hash}` | 10min + 随机抖动 |
| 文章详情 | `article:detail:{id}` | 30min + 随机抖动 |
| 文章列表页 | `article:page:{hash}` | 10min + 随机抖动 |
| 视频详情 | `video:detail:{id}` | 30min + 随机抖动 |
| 视频观看量 | `video:views:{id}` | 定时任务同步回 MySQL |
| 视频互动计数 | `video:interactions:{id}` | 定时任务同步回 MySQL |
| Token 黑名单 | `token:blacklist:{token}` | 与 token 剩余有效期一致 |

**缓存失效策略**：增删改操作时主动清除相关缓存（详情缓存 + 列表页缓存）。

### Python Scraper (`爬虫/`)

The scraper is not a standalone subsystem; it is part of the course/video import flow:

- `爬虫/bilibili_api.py` is the CLI entrypoint used by the Java backend
- `--action list` fetches collection metadata
- `--action download` downloads a specific video to a target path
- `爬虫/视频/export_cookies.py` prepares cookies for authenticated downloads

When debugging import issues, check both the backend service/controller path and the Python runtime/tooling requirements.

### Testing

Backend tests are minimal — only a context-loads smoke test exists (`TeachApplicationTests.java`). The backend requires MySQL, Redis, and RabbitMQ to be running for `@SpringBootTest` tests to pass. Frontend has no test framework configured.

### Default Credentials (from `database/init.sql`)

- Superadmin: username `superadmin`, password `Admin123456`

## API Response Contract

All backend endpoints are expected to return:

```json
{ "code": 200, "message": "操作成功", "data": ..., "timestamp": 1234567890 }
```

Response code groups in `RC` matter to frontend behavior and debugging:

- `200` — success
- `400-403` — param errors
- `1000-1999` — user/account
- `2000-2999` — auth/token
- `3000-3999` — business logic
  - `3100-3199` — articles (文章)
  - `3200-3299` — orders (订单)
  - `3300-3399` — resources (资源)
  - `3400-3499` — subjects (学科)
  - `3500-3599` — tags (标签)
  - `3600-3699` — videos (视频)
  - `3700-3799` — courses (课程)
  - `3710-3729` — course enrollment (选课申请)
  - `3800-3899` — notifications (站内信)
- `4000-4999` — AI review
- `9000-9999` — system errors

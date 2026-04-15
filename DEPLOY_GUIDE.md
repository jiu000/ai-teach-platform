# AI教学平台部署指南

本指南详细说明了如何部署AI教学平台的前端和后端服务。

## 1. 环境要求

*   **操作系统**: Linux (Ubuntu 20.04+ / CentOS 7+) 或 Windows Server
*   **Java**: JDK 17+
*   **Node.js**: Node.js 18+ (推荐 20 LTS)
*   **Database**: MySQL 8.0+
*   **Redis**: Redis 6.0+
*   **RabbitMQ**: RabbitMQ 3.8+ (可选，用于异步处理)

## 2. 数据库部署

1.  安装 MySQL 8.0+。
2.  创建数据库 `ai_teach_platform`。
3.  执行 `database/init.sql` 脚本初始化表结构和基础数据。
    ```bash
    mysql -u root -p ai_teach_platform < database/init.sql
    ```
4.  (可选) 如果有更新脚本，请按顺序执行。

## 3. 后端部署 (Spring Boot)

1.  **配置修改**:
    *   修改 `backend/teach/src/main/resources/application.yml` (或 `application-prod.yml`)。
    *   配置数据库连接信息 (`spring.datasource.url`, `username`, `password`)。
    *   配置 Redis 连接信息 (`spring.data.redis.host`, `password`)。
    *   配置 RabbitMQ 连接信息 (如果使用)。
    *   配置文件存储 (COS/OSS) 密钥。

2.  **构建**:
    ```bash
    cd backend/teach
    ./mvnw clean package -DskipTests
    ```

3.  **运行**:
    *   构建完成后，会在 `target` 目录下生成 `teach-0.0.1-SNAPSHOT.jar`。
    *   使用以下命令启动服务：
        ```bash
        java -jar target/teach-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
        ```
    *   建议使用 `systemd` 或 `supervisor` 管理服务进程。

## 4. 前端部署 (Vue 3)

1.  **配置修改**:
    *   修改 `frontend/.env.production`。
    *   设置后端 API 地址: `VITE_API_URL=http://your-backend-api.com/api`。

2.  **安装依赖**:
    ```bash
    cd frontend
    npm install
    # 或
    pnpm install
    ```

3.  **构建**:
    ```bash
    npm run build
    ```
    构建完成后，会在 `dist` 目录下生成静态文件。

4.  **Web 服务器配置 (Nginx)**:
    *   安装 Nginx。
    *   配置 Nginx 虚拟主机，指向 `dist` 目录。
    *   配置 API 反向代理。

    **Nginx 配置示例**:
    ```nginx
    server {
        listen 80;
        server_name your-domain.com;

        location / {
            root /path/to/frontend/dist;
            index index.html;
            try_files $uri $uri/ /index.html;
        }

        location /api/ {
            proxy_pass http://localhost:8080/api/;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
        }
    }
    ```

## 5. 验证部署

1.  访问前端域名，应能看到登录页面。
2.  使用超级管理员账号登录:
    *   用户名: `superadmin`
    *   密码: `Admin123456` (初始密码，请及时修改)
3.  进入管理后台，检查用户管理、文章管理、视频管理等功能是否正常。
4.  使用教师账号登录，检查教师工作台是否正常。

## 6. 常见问题

*   **跨域问题**: 确保 Nginx 配置了正确的反向代理，或者后端开启了 CORS 支持。
*   **404 错误**: 前端是 SPA 应用，Nginx 必须配置 `try_files $uri $uri/ /index.html;`。
*   **上传失败**: 检查后端文件上传配置及目录权限，或云存储配置是否正确。

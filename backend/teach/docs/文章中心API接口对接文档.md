# 文章中心 API 接口对接文档

> **文档版本**: v1.0.0  
> **最后更新**: 2026-02-01  
> **模块路径**: `/api/articles`  
> **适用前端**: Vue3/React/小程序等前端框架  
> **文档描述**: 文章中心完整API接口文档，包含所有接口的请求参数、响应结果、错误码处理和前端对接示例。

---

## 目录

1. [通用规范](#1-通用规范)
2. [核心CRUD接口](#2-核心crud接口)
   - [2.1 创建文章](#21-创建文章)
   - [2.2 更新文章](#22-更新文章)
   - [2.3 删除文章](#23-删除文章)
   - [2.4 批量删除文章](#24-批量删除文章)
   - [2.5 获取文章详情](#25-获取文章详情)
   - [2.6 获取热门文章](#26-获取热门文章)
   - [2.7 分页查询文章](#27-分页查询文章)
3. [搜索与推荐](#3-搜索与推荐)
   - [3.1 搜索文章](#31-搜索文章)
   - [3.2 获取文章推荐](#32-获取文章推荐)
   - [3.3 增加浏览量](#33-增加浏览量)
4. [状态管理](#4-状态管理)
   - [4.1 更新文章状态](#41-更新文章状态)
   - [4.2 发布文章](#42-发布文章)
   - [4.3 下架文章](#43-下架文章)
5. [统计功能](#5-统计功能)
   - [5.1 获取文章统计](#51-获取文章统计)
   - [5.2 获取用户文章数](#52-获取用户文章数)
   - [5.3 获取当前用户文章数](#53-获取当前用户文章数)
   - [5.4 获取当前用户的文章列表](#54-获取当前用户的文章列表)
6. [标签功能](#6-标签功能)
   - [6.1 搜索标签](#61-搜索标签)
   - [6.2 获取热门标签](#62-获取热门标签)
   - [6.3 获取文章标签](#63-获取文章标签)
7. [管理员接口](#7-管理员接口)
   - [7.1 清理文章缓存](#71-清理文章缓存)
   - [7.2 清理所有缓存](#72-清理所有缓存)
   - [7.3 同步浏览量](#73-同步浏览量)
8. [数据类型定义](#8-数据类型定义)
9. [错误码参考](#9-错误码参考)
10. [前端AI修改提示词](#10-前端ai修改提示词)

---

## 1. 通用规范

### 1.1 认证方式

- **需要认证的接口**: 在请求头中携带 `Authorization: Bearer {token}`
- **无需认证的接口**: 公开接口，可直接访问

### 1.2 响应格式

```json
{
  "code": 200,
  "message": "操作成功",
  "data": {},
  "timestamp": 1672531200000
}
```

### 1.3 公共请求头

所有接口建议携带：
```http
Content-Type: application/json
Accept-Language: zh-CN
```

---

## 2. 核心CRUD接口

### 2.1 创建文章

创建一篇新文章。

**接口信息**：

| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles` |
| 请求方法 | POST |
| 是否认证 | 是 |
| 权限要求 | 登录用户 |

**请求参数**：

| 字段名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| title | String | 是 | `"Spring Boot入门指南"` | 文章标题，1-255字符 |
| content | String | 是 | `"<p>内容...</p>"` | 文章内容，支持HTML/Markdown |
| summary | String | 否 | `"本文介绍..."` | 文章摘要，0-500字符 |
| coverUrl | String | 否 | `"https://..."` | 封面图片URL |
| subjectId | Long | 是 | `1` | 所属学科ID |
| tags | Array[String] | 否 | `["Java", "Spring"]` | 标签列表，最多5个 |
| status | String | 是 | `"DRAFT"` 或 `"PUBLISHED"` | 发布状态 |

**ArticleStatus枚举值**：

| 值 | 说明 |
|----|------|
| DRAFT | 草稿 |
| PUBLISHED | 已发布 |
| OFFLINE | 已下架 |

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
| message | String | 消息 |
| data | Long | 新创建的文章ID |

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
| 400 | 参数验证失败 |
| 401 | 未登录 |
| 500 | 系统异常 |

---

### 2.2 更新文章

更新指定文章的内容。

**接口信息**：

| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}` |
| 请求方法 | PUT |
| 是否认证 | 是 |
| 权限要求 | 文章作者或管理员 |

**路径参数**：

| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**请求参数**：

| 字段名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| title | String | 否 | `"Spring Boot进阶指南"` | 文章标题 |
| content | String | 否 | `"<p>新内容...</p>"` | 文章内容 |
| summary | String | 否 | `"新摘要"` | 文章摘要 |
| coverUrl | String | 否 | `"https://..."` | 封面图片URL |
| subjectId | Long | 否 | `1` | 所属学科ID |
| tags | Array[String] | 否 | `["Java"]` | 标签列表 |
| status | String | 否 | `"PUBLISHED"` | 发布状态 |

**请求示例**：
```json
{
  "title": "Spring Boot进阶指南",
  "content": "<p>本文介绍Spring Boot的高级特性...</p>",
  "status": "PUBLISHED"
}
```

**响应示例**：
```json
{
  "code": 200,
  "message": "文章更新成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**错误码**：
| 错误码 | 说明 |
|--------|------|
| 403 | 无权限修改（非本人文章） |
| 404 | 文章不存在 |

---

### 2.3 删除文章

删除指定文章。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}` |
| 请求方法 | DELETE |
| 是否认证 | 是 |
| 权限要求 | 文章作者或管理员 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**响应示例**：
```json
{
  "code": 200,
  "message": "文章删除成功",
  "data": null,
  "timestamp": 1672531200000
}
```

---

### 2.4 批量删除文章

批量删除指定文章列表。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/batch` |
| 请求方法 | DELETE |
| 是否认证 | 是 |
| 权限要求 | ADMIN/SUPER_ADMIN |

**请求参数**：
| 字段名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| [ ] | Array[Long] | 是 | `[1, 2, 3]` | 文章ID列表 |

**请求示例**：
```json
[1, 2, 3]
```

**响应示例**：
```json
{
  "code": 200,
  "message": "批量删除成功",
  "data": null,
  "timestamp": 1672531200000
}
```

---

### 2.5 获取文章详情

获取指定文章的详细信息。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}` |
| 请求方法 | GET |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| id | Long | 文章ID |
| title | String | 文章标题 |
| summary | String | 文章摘要 |
| coverUrl | String | 封面图片URL |
| content | String | 文章内容 |
| authorName | String | 作者用户名 |
| subjectName | String | 学科名称 |
| viewCount | Long | 浏览量 |
| tags | Array[String] | 标签列表 |
| createdAt | String | 创建时间 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": {
    "id": 100,
    "title": "Spring Boot入门指南",
    "summary": "本文介绍Spring Boot的基础知识",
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

---

### 2.6 获取热门文章

获取浏览量最高的文章列表。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/hot` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| limit | Integer | 否 | 10 | 返回数量限制 |

**请求示例**：
```
GET /api/articles/hot?limit=5
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| [].id | Long | 文章ID |
| [].title | String | 文章标题 |
| [].summary | String | 文章摘要 |
| [].coverUrl | String | 封面图片URL |
| [].authorName | String | 作者用户名 |
| [].viewCount | Long | 浏览量 |
| [].tags | Array[String] | 标签列表 |
| [].createdAt | String | 创建时间 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "id": 100,
      "title": "Spring Boot入门指南",
      "summary": "本文介绍...",
      "coverUrl": "https://example.com/cover.jpg",
      "authorName": "zhangsan",
      "viewCount": 1234,
      "tags": ["Java", "Spring Boot"],
      "createdAt": "2026-02-01T10:00:00"
    }
  ],
  "timestamp": 1672531200000
}
```

---

### 2.7 分页查询文章

分页查询文章列表，支持多条件筛选。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/page` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 字段名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| keyword | String | 否 | 空 | 搜索关键词 |
| subjectId | Long | 否 | 空 | 学科ID |
| status | String | 否 | 空 | 文章状态 |
| authorId | Long | 否 | 空 | 作者ID |
| startTime | String | 否 | 空 | 创建时间起始 |
| endTime | String | 否 | 空 | 创建时间结束 |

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
| records | Array | 当前页文章列表 |
| total | Long | 总记录数 |
| size | Integer | 每页大小 |
| current | Integer | 当前页码 |
| pages | Long | 总页数 |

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
        "summary": "本文介绍...",
        "coverUrl": "https://example.com/cover.jpg",
        "authorName": "zhangsan",
        "viewCount": 1234,
        "tags": ["Java"],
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

---

## 3. 搜索与推荐

### 3.1 搜索文章

根据关键词搜索文章。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/search` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| keyword | String | 是 | - | 搜索关键词 |
| current | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |

**请求示例**：
```
GET /api/articles/search?keyword=Spring&current=1&size=10
```

**响应格式**：同分页查询接口

---

### 3.2 获取文章推荐

根据当前文章智能推荐相关内容。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{articleId}/recommend` |
| 请求方法 | GET |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| articleId | Long | 是 | `100` | 当前文章ID |

**查询参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| limit | Integer | 否 | 5 | 返回数量限制 |

**请求示例**：
```
GET /api/articles/100/recommend?limit=5
```

**响应格式**：同热门文章接口

---

### 3.3 增加浏览量

增加指定文章的浏览量。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}/view` |
| 请求方法 | POST |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": null,
  "timestamp": 1672531200000
}
```

**使用建议**：在文章详情页加载完成后调用此接口。

---

## 4. 状态管理

### 4.1 更新文章状态

更新指定文章的状态。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}/status` |
| 请求方法 | PUT |
| 是否认证 | 是 |
| 权限要求 | 文章作者或管理员 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| id | Long | 是 | `100` | 文章ID |

**查询参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| status | String | 是 | `"PUBLISHED"` | 新状态 |

**请求示例**：
```
PUT /api/articles/100/status?status=PUBLISHED
```

**响应示例**：
```json
{
  "code": 200,
  "message": "状态更新成功",
  "data": null,
  "timestamp": 1672531200000
}
```

---

### 4.2 发布文章

将草稿状态的文章发布。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}/publish` |
| 请求方法 | POST |
| 是否认证 | 是 |
| 权限要求 | 文章作者或管理员 |

**请求示例**：
```
POST /api/articles/100/publish
```

---

### 4.3 下架文章

将已发布的文章下架。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}/offline` |
| 请求方法 | POST |
| 是否认证 | 是 |
| 权限要求 | 文章作者或管理员 |

**请求示例**：
```
POST /api/articles/100/offline
```

---

## 5. 统计功能

### 5.1 获取文章统计

获取各学科的文章数量和浏览量统计。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/stats` |
| 请求方法 | GET |
| 是否认证 | 否 |

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| [].subjectId | Long | 学科ID |
| [].subjectName | String | 学科名称 |
| [].articleCount | Long | 文章数量 |
| [].totalViews | Long | 总浏览量 |

**响应示例**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": [
    {
      "subjectId": 1,
      "subjectName": "计算机科学",
      "articleCount": 50,
      "totalViews": 10000
    }
  ],
  "timestamp": 1672531200000
}
```

---

### 5.2 获取用户文章数

获取指定用户的文章数量。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/count` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| authorId | Long | 是 | `1` | 用户ID |

**请求示例**：
```
GET /api/articles/count?authorId=1
```

**响应结果**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": 10,
  "timestamp": 1672531200000
}
```

---

### 5.3 获取当前用户文章数

获取当前登录用户的文章数量。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/my-count` |
| 请求方法 | GET |
| 是否认证 | 是 |

---

### 5.4 获取当前用户的文章列表

获取当前登录用户的文章列表。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/my-articles` |
| 请求方法 | GET |
| 是否认证 | 是 |

**查询参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| current | Integer | 否 | 1 | 当前页码 |
| size | Integer | 否 | 10 | 每页数量 |
| status | String | 否 | 空 | 文章状态筛选 |

**请求示例**：
```
GET /api/articles/my-articles?current=1&size=10&status=DRAFT
```

**响应格式**：同分页查询接口

---

## 6. 标签功能

### 6.1 搜索标签

根据关键词搜索文章标签。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/tags/search` |
| 请求方法 | POST |
| 是否认证 | 否 |

**请求参数**：
| 字段名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| keyword | String | 是 | `"Java"` | 搜索关键词 |
| limit | Integer | 否 | 10 | 返回数量限制 |

**请求示例**：
```json
{
  "keyword": "Java",
  "limit": 10
}
```

**响应结果**：
| 字段名 | 类型 | 说明 |
|--------|------|------|
| [].tagName | String | 标签名称 |
| [].count | Integer | 使用次数 |
| [].weight | Double | 权重（用于标签云） |

---

### 6.2 获取热门标签

获取使用频率最高的标签列表。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/tags/hot` |
| 请求方法 | GET |
| 是否认证 | 否 |

**查询参数**：
| 参数名 | 类型 | 必填 | 默认值 | 说明 |
|--------|------|------|--------|------|
| limit | Integer | 否 | 10 | 返回数量限制 |

**请求示例**：
```
GET /api/articles/tags/hot?limit=10
```

**响应结果**：同搜索标签接口

---

### 6.3 获取文章标签

获取指定文章的标签列表。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{articleId}/tags` |
| 请求方法 | GET |
| 是否认证 | 否 |

**路径参数**：
| 参数名 | 类型 | 必填 | 格式/示例 | 说明 |
|--------|------|------|-----------|------|
| articleId | Long | 是 | `100` | 文章ID |

**响应结果**：
```json
{
  "code": 200,
  "message": "操作成功",
  "data": ["Java", "Spring Boot", "后端开发"],
  "timestamp": 1672531200000
}
```

---

## 7. 管理员接口

### 7.1 清理文章缓存

清理指定文章的缓存。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/{id}/clear-cache` |
| 请求方法 | POST |
| 是否认证 | 是 |
| 权限要求 | ADMIN/SUPER_ADMIN |

---

### 7.2 清理所有缓存

清理所有文章的缓存。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/clear-all-cache` |
| 请求方法 | POST |
| 是否认证 | 是 |
| 权限要求 | ADMIN/SUPER_ADMIN |

---

### 7.3 同步浏览量

将Redis中的浏览量同步到数据库。

**接口信息**：
| 项目 | 值 |
|------|-----|
| 请求路径 | `/api/articles/sync-view-count` |
| 请求方法 | POST |
| 是否认证 | 是 |
| 权限要求 | ADMIN/SUPER_ADMIN |

---

## 8. 数据类型定义

### 8.1 ArticleCreateDTO（创建文章请求）

```typescript
interface ArticleCreateDTO {
  title: string;           // 文章标题，1-255字符
  content: string;         // 文章内容
  summary?: string;        // 文章摘要，0-500字符
  coverUrl?: string;       // 封面图片URL
  subjectId: number;       // 所属学科ID
  tags?: string[];         // 标签列表，最多5个
  status: 'DRAFT' | 'PUBLISHED' | 'OFFLINE';  // 发布状态
}
```

### 8.2 ArticleUpdateDTO（更新文章请求）

```typescript
interface ArticleUpdateDTO {
  title?: string;
  content?: string;
  summary?: string;
  coverUrl?: string;
  subjectId?: number;
  tags?: string[];
  status?: 'DRAFT' | 'PUBLISHED' | 'OFFLINE';
}
```

### 8.3 ArticleQueryDTO（查询请求）

```typescript
interface ArticleQueryDTO {
  current?: number;        // 当前页码，默认1
  size?: number;           // 每页数量，默认10
  keyword?: string;        // 搜索关键词
  subjectId?: number;      // 学科ID
  status?: string;         // 文章状态
  authorId?: number;       // 作者ID
  startTime?: string;      // 创建时间起始
  endTime?: string;        // 创建时间结束
}
```

### 8.4 ArticleVO（文章展示对象）

```typescript
interface ArticleVO {
   id: number
   title: string
   summary: string
   coverUrl: string
   content: string
   authorName: string      // 作者名（真实姓名）
   subjectId: number       // 学科ID（新增）
   subjectName: string     // 学科名（真实名称）
   viewCount: number
   tags: string[]
   status: ArticleStatus
   createdAt: string
}
```

### 8.5 ArticleStatsVO（统计对象）

```typescript
interface ArticleStatsVO {
  subjectId: number;
  subjectName: string;
  articleCount: number;
  totalViews: number;
}
```

### 8.6 TagVO（标签对象）

```typescript
interface TagVO {
  tagName: string;   // 标签名称
  count: number;     // 使用次数
  weight: number;    // 权重
}
```

---

## 9. 错误码参考

| 错误码 | 说明 |
|--------|------|
| 200 | 操作成功 |
| 400 | 参数错误 |
| 401 | 未认证或Token无效 |
| 403 | 无权限访问 |
| 404 | 资源不存在 |
| 500 | 系统异常 |
| 3101 | 文章不存在 |
| 3102 | 非本人文章，无权操作 |

---

## 10. 前端AI修改提示词

以下是给AI助手使用的提示词，用于快速修改前端项目对接文章中心API：

```
你是一个Vue3前端开发专家。请根据以下API文档，修改现有的前端文章模块代码：

## 项目背景
- 项目名称：AI Teach智慧教学平台
- 前端框架：Vue3 + TypeScript + Pinia
- 网络请求：Axios

## 需要对接的文章中心API

### 基础CRUD接口
1. 创建文章 POST /api/articles
   - 需要Authorization头
   - 请求体包含title, content, summary, coverUrl, subjectId, tags, status

2. 更新文章 PUT /api/articles/{id}
   - 需要Authorization头
   - 权限：文章作者或管理员

3. 删除文章 DELETE /api/articles/{id}
   - 需要Authorization头

4. 批量删除 DELETE /api/articles/batch
   - 需要ADMIN/SUPER_ADMIN权限
   - 请求体：文章ID数组

5. 获取详情 GET /api/articles/{id}
   - 无需认证
   - 响应包含content字段

6. 热门文章 GET /api/articles/hot?limit=10
   - 无需认证
   - 按浏览量排序

7. 分页查询 POST /api/articles/page
   - 请求体包含current, size, keyword, subjectId, status等筛选条件

### 搜索推荐
- 搜索文章 GET /api/articles/search?keyword=xxx
- 文章推荐 GET /api/articles/{id}/recommend
- 增加浏览量 POST /api/articles/{id}/view

### 状态管理
- 更新状态 PUT /api/articles/{id}/status?status=PUBLISHED
- 发布文章 POST /api/articles/{id}/publish
- 下架文章 POST /api/articles/{id}/offline

### 用户文章
- 我的文章列表 GET /api/articles/my-articles
- 我的文章数 GET /api/articles/my-count

### 标签
- 热门标签 GET /api/articles/tags/hot
- 搜索标签 POST /api/articles/tags/search

## 请执行以下修改

1. 更新api/article.ts中的接口定义，添加所有新接口
2. 添加ArticleCreateDTO和ArticleUpdateDTO的类型定义
3. 修改文章列表页面的请求参数，适配新的分页查询接口
4. 添加文章状态筛选功能（草稿/已发布/已下架）
5. 在文章详情页加载完成后调用增加浏览量接口
6. 添加热门文章组件的接口调用
7. 添加标签搜索和热门标签功能
8. 实现当前用户文章的查询功能

## 注意事项
- 所有写操作接口需要携带Authorization头
- 响应格式统一为：{code, message, data, timestamp}
- 错误处理：code !== 200时显示错误提示
- 使用Pinia管理文章列表状态
- 实现下拉刷新和上拉加载更多功能
```

---

## 附录：完整接口列表

| 序号 | 接口路径 | 方法 | 认证 | 权限 | 功能 |
|------|---------|------|------|------|------|
| 1 | /api/articles | POST | 是 | 登录用户 | 创建文章 |
| 2 | /api/articles/{id} | PUT | 是 | 作者/管理员 | 更新文章 |
| 3 | /api/articles/{id} | DELETE | 是 | 作者/管理员 | 删除文章 |
| 4 | /api/articles/batch | DELETE | 是 | ADMIN | 批量删除 |
| 5 | /api/articles/{id} | GET | 否 | - | 获取详情 |
| 6 | /api/articles/hot | GET | 否 | - | 热门文章 |
| 7 | /api/articles/page | POST | 否 | - | 分页查询 |
| 8 | /api/articles/search | GET | 否 | - | 搜索文章 |
| 9 | /api/articles/{id}/recommend | GET | 否 | - | 文章推荐 |
| 10 | /api/articles/{id}/view | POST | 否 | - | 增加浏览量 |
| 11 | /api/articles/{id}/status | PUT | 是 | 作者/管理员 | 更新状态 |
| 12 | /api/articles/{id}/publish | POST | 是 | 作者/管理员 | 发布文章 |
| 13 | /api/articles/{id}/offline | POST | 是 | 作者/管理员 | 下架文章 |
| 14 | /api/articles/stats | GET | 否 | - | 统计信息 |
| 15 | /api/articles/count | GET | 否 | - | 用户文章数 |
| 16 | /api/articles/my-count | GET | 是 | 登录用户 | 我的文章数 |
| 17 | /api/articles/my-articles | GET | 是 | 登录用户 | 我的文章 |
| 18 | /api/articles/tags/search | POST | 否 | - | 搜索标签 |
| 19 | /api/articles/tags/hot | GET | 否 | - | 热门标签 |
| 20 | /api/articles/{id}/tags | GET | 否 | - | 文章标签 |
| 21 | /api/articles/{id}/clear-cache | POST | 是 | ADMIN | 清理缓存 |
| 22 | /api/articles/clear-all-cache | POST | 是 | ADMIN | 清理所有缓存 |
| 23 | /api/articles/sync-view-count | POST | 是 | ADMIN | 同步浏览量 |

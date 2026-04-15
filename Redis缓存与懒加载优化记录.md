# Redis缓存与前端懒加载优化记录

> 更新日期：2026-03-26

## 一、优化概述

本次优化主要针对文章、视频、课程三大模块，从后端Redis缓存和前端图片懒加载两个维度进行性能提升：

- **后端**：对高频读取的接口引入Redis缓存 + Redisson分布式锁，减少数据库查询压力
- **前端**：为列表页图片添加浏览器原生懒加载（`loading="lazy"`）和Element Plus的`lazy`属性，减少首屏资源加载量；移除不必要的人为延迟

---

## 二、后端更改详情

### 2.1 文章模块 — `ArticleServiceImpl.java`

**文件路径**：`backend/teach/src/main/java/com/teach/teach/service/impl/ArticleServiceImpl.java`

#### 2.1.1 新增缓存常量

```java
private static final String ARTICLE_PAGE_CACHE_PREFIX = "article:page:";
private static final String ARTICLE_RECOMMEND_CACHE_PREFIX = "article:recommend:";
private static final String HOT_TAGS_CACHE_KEY = "article:hot:tags";
```

| 常量 | 用途 |
|------|------|
| `ARTICLE_PAGE_CACHE_PREFIX` | 文章分页列表缓存前缀 |
| `ARTICLE_RECOMMEND_CACHE_PREFIX` | 推荐文章缓存前缀 |
| `HOT_TAGS_CACHE_KEY` | 热门标签缓存Key |

#### 2.1.2 `listArticlePage()` — 文章分页查询增加Redis缓存

**改动点**：
- 仅对前台公开查询（`status=PUBLISHED`、无`authorId`、无时间范围）使用缓存，后台管理查询不缓存
- 缓存Key根据页码、每页数量、学科ID、关键词hashCode组合生成（Key: `article:page:{current}:{size}:s:{subjectId}:k:{keyword.hashCode}`）
- TTL：5分钟 + 随机1分钟抖动
- 原查询逻辑提取为私有方法`doListArticlePage()`

**改动前**：每次分页请求都直接查询数据库。

**改动后**：前台公开浏览走Redis缓存，5分钟过期；教师/管理员后台筛选仍直接查库保证实时性。

#### 2.1.3 `getRecommendedArticles()` — 推荐文章增加Redis缓存

**改动点**：
- 查询前先读取Redis缓存（Key: `article:recommend:{articleId}:{limit}`）
- 缓存命中直接返回，未命中时查询数据库并写入缓存
- TTL：30分钟 + 随机5分钟抖动，防止缓存雪崩

**改动前**：每次请求推荐文章都直接查询数据库，按同学科筛选。

**改动后**：优先从Redis读取缓存结果，未命中时才查询数据库，并将结果缓存30分钟。

#### 2.1.4 `getHotTags()` — 热门标签增加Redis缓存

**改动点**：
- 查询前先读取Redis缓存（Key: `article:hot:tags:{limit}`）
- 缓存命中直接返回，未命中时查询数据库并写入缓存
- TTL：1小时 + 随机10分钟抖动

**改动前**：每次请求热门标签都调用`articleTagService.listHtoTags()`查询数据库。

**改动后**：优先从Redis读取缓存结果，减少标签聚合查询的数据库压力。

#### 2.1.5 `clearArticleCache()` / `clearAllArticleCache()` — 缓存清除范围扩大

**改动点**：
- 清除单篇文章缓存时，同时清除该文章的推荐缓存、分页缓存、热门标签缓存
- 清除全部缓存时，额外清除推荐文章缓存和热门标签缓存

**改动前**：仅清除文章详情缓存和热门排行Key。

**改动后**：级联清除所有关联缓存，确保数据一致性。

---

### 2.2 工具类 — `JsonUtil.java`

**文件路径**：`backend/teach/src/main/java/com/teach/teach/utils/JsonUtil.java`

#### 2.2.1 新增 `parseParametricObject()` — 支持泛型参数化类型反序列化

**改动点**：
- 新增静态方法 `parseParametricObject(String json, Class<?> parametricClass, Class<?> elementClass)`
- 使用 Jackson 的 `constructParametricType` 构建完整的参数化类型（如 `Page<ArticleVO>`）
- 解决直接使用 `parseObject(json, Page.class)` 丢失泛型信息导致 `records` 内元素被反序列化为 `LinkedHashMap` 的问题

**改动前**：仅支持 `parseObject(json, Class)` 和 `parseList(json, Class)` 两种反序列化方式，无法处理 `Page<ArticleVO>` 等参数化泛型。

**改动后**：新增方法支持任意参数化类型反序列化，供分页缓存等场景使用。

---

### 2.3 课程模块 — `CourseServiceImpl.java`

**文件路径**：`backend/teach/src/main/java/com/teach/teach/service/impl/CourseServiceImpl.java`

#### 2.3.1 `getCourseDetail()` — 课程详情增加Redis缓存 + Redisson分布式锁

**改动点**：
- 查询前先读取Redis缓存（Key: `course::detail:{courseId}`）
- 缓存未命中时，使用Redisson分布式锁（`lock:course:detail:{courseId}`）防止缓存击穿
- 获取锁后Double Check缓存，防止并发重复写入
- 从数据库获取成功后调用`setCourseCache()`写入缓存（TTL: 1小时 + 随机抖动）
- 权限检查（`hasAccess`）每次实时判断，不缓存权限结果

**改动前**：每次请求课程详情都直接查询数据库。

**改动后**：
1. 优先从Redis读取课程基础信息缓存
2. 缓存未命中时加Redisson分布式锁，防止高并发下的缓存击穿
3. 获取到锁后Double Check，确保不重复查询
4. 权限检查实时进行，不影响缓存的多用户共享

#### 2.3.2 `pageCourses()` — 课程分页查询增加Redis缓存

**改动点**：
- 仅对前台公开查询（`status=PUBLISHED`、无`teacherId`）使用缓存，教师/管理员后台查询不缓存
- 缓存Key根据页码、每页数量、学科名hashCode、关键词hashCode组合生成（Key: `course::page:{pageNum}:{pageSize}:s:{subject.hashCode}:k:{keyword.hashCode}`）
- TTL：5分钟 + 随机1分钟抖动
- 原查询逻辑提取为私有方法`doPageCourses()`

**改动前**：每次分页请求都直接查询数据库。

**改动后**：前台公开浏览走Redis缓存，5分钟过期；教师/管理员后台查询仍直接查库保证实时性。

#### 2.3.3 `evictCourseCache()` — 缓存清除范围扩大

**改动点**：
- 清除课程缓存时，额外清除所有课程分页缓存（`course::page:*`）

**改动前**：仅清除课程详情和集数缓存。

**改动后**：级联清除分页缓存，确保课程发布/归档/删除后列表数据一致。

---

### 2.4 视频模块 — `VideoServiceImpl.java`

**文件路径**：`backend/teach/src/main/java/com/teach/teach/service/impl/VideoServiceImpl.java`

#### 2.4.1 `listVideoPage()` — 视频分页查询增加Redis缓存

**改动点**：
- 仅对前台公开查询（无`uploaderId`、非管理员视角）使用缓存
- 缓存Key根据页码、每页数量、学科ID、关键词hashCode组合生成（Key: `video:page:{current}:{size}:s:{subjectId}:k:{keyword.hashCode}`）
- TTL：5分钟 + 随机1分钟抖动
- 原查询逻辑提取为私有方法`doListVideoPage()`

**改动前**：每次分页请求都直接查询数据库。

**改动后**：前台公开浏览走Redis缓存，5分钟过期；教师查询自己的视频、管理员后台筛选仍直接查库。

#### 2.4.2 新增 `clearVideoPageCache()` 私有方法

清除所有视频分页缓存（`video:page:*`），在以下方法中调用：
- `updateVideo()` — 更新视频后清除分页缓存
- `deleteVideo()` — 删除视频后清除分页缓存
- `auditVideo()` — 审核视频后清除分页缓存（视频上架/下架影响列表）

---

### 2.5 选课模块 — `CourseEnrollmentServiceImpl.java`

**文件路径**：`backend/teach/src/main/java/com/teach/teach/service/impl/CourseEnrollmentServiceImpl.java`

#### 2.5.1 新增依赖注入

```java
private static final String KEY_ENROLLMENT_ACCESS = "enrollment:access:";
private final RedisTemplate<String, Object> redisTemplate;
```

#### 2.5.2 `hasAccess()` — 选课权限检查增加Redis缓存

**改动点**：
- 查询前先读取Redis缓存（Key: `enrollment:access:{courseId}:{studentId}`）
- 缓存命中直接返回布尔值，未命中查询数据库并写入缓存
- TTL：30分钟

**改动前**：每次访问课程集数或视频时，都会调用`hasAccess()`查询`course_enrollment`表，对高频访问的课程造成数据库压力。

**改动后**：将权限查询结果缓存30分钟，显著减少每次播放/切集时的数据库查询。

#### 2.5.3 `review()` — 审批后清除权限缓存

**改动点**：
- 教师审批选课申请后，主动删除该学生对该课程的权限缓存
- 确保审批结果立即生效

**改动前**：审批后不清除缓存（因为之前没有缓存）。

**改动后**：审批后立即删除 `enrollment:access:{courseId}:{studentId}` 缓存，让学生下次访问时读取最新权限状态。

---

## 三、前端更改详情

### 3.1 Articles.vue — 文章列表页图片懒加载

**文件路径**：`frontend/src/views/Articles.vue`

**改动点**：为文章封面图片`<img>`标签添加`loading="lazy"`属性。

```html
<!-- 改动前 -->
<img :src="article.coverUrl" alt="cover" />

<!-- 改动后 -->
<img :src="article.coverUrl" alt="cover" loading="lazy" />
```

**效果**：文章列表滚动时，仅当封面图片进入视口附近才开始加载，减少首屏请求数量。

---

### 3.2 Videos.vue — 视频列表页图片懒加载

**文件路径**：`frontend/src/views/Videos.vue`

**改动点**：为视频封面`<el-image>`组件添加`lazy`属性。

```html
<!-- 改动前 -->
<el-image :src="video.coverUrl || defaultCover" fit="cover" class="video-cover">

<!-- 改动后 -->
<el-image :src="video.coverUrl || defaultCover" fit="cover" class="video-cover" lazy>
```

**效果**：利用Element Plus的内置懒加载机制，视频封面图片进入可视区域时才加载。

---

### 3.3 Courses.vue — 课程列表页图片懒加载

**文件路径**：`frontend/src/views/Courses.vue`

**改动点**：为课程封面图片`<img>`标签添加`loading="lazy"`属性。

```html
<!-- 改动前 -->
<img v-if="course.coverImage" :src="course.coverImage" alt="cover" />

<!-- 改动后 -->
<img v-if="course.coverImage" :src="course.coverImage" alt="cover" loading="lazy" />
```

**效果**：课程网格中的封面图片按需加载，提升首屏渲染速度。

---

### 3.4 FrontendHome.vue — 首页综合优化

**文件路径**：`frontend/src/views/FrontendHome.vue`

#### 3.4.1 所有内容板块图片添加懒加载

**改动点**：为文章封面、视频封面、课程封面三类图片统一添加`loading="lazy"`属性。

涉及模板位置：
- 文章卡片：`<img v-if="article.coverUrl" ... loading="lazy" />`
- 视频卡片：`<img :src="video.coverUrl" ... loading="lazy" />`
- 课程卡片：`<img v-if="course.coverImage" ... loading="lazy" />`

#### 3.4.2 移除文章/视频点击时的500ms人为延迟

**改动前**：
```javascript
const handleArticleClick = async (articleId) => {
  await articleApi.getArticleDetail(articleId)    // 预加载
  await new Promise(resolve => setTimeout(resolve, 500))  // 人为等待500ms
  router.push(`/article/${articleId}`)
}
```

**改动后**：
```javascript
const handleArticleClick = (articleId) => {
  router.push(`/article/${articleId}`)  // 直接跳转，依赖后端Redis缓存加速
}
```

**效果**：后端已有Redis缓存机制加速详情页数据加载，无需在前端人为增加500ms等待时间。此改动同时应用于`handleArticleClick`和`handleVideoClick`两个方法，用户点击后即刻跳转，感知延迟大幅降低。

---

## 四、Redis缓存Key汇总

| 模块 | Redis Key | 数据类型 | TTL | 说明 |
|------|-----------|----------|-----|------|
| 文章 | `article:detail:{id}` | String(JSON) | 1天 | 文章详情（已有） |
| 文章 | `article:hot:list` | ZSet | 持久 | 热门文章排行（已有） |
| 文章 | `article:view_count:{id}` | String(数字) | 持久 | 浏览计数（已有） |
| 文章 | `article:page:{current}:{size}:s:{subjectId}:k:{keyword}` | String(JSON) | 5分钟+随机抖动 | **新增**：公开分页查询缓存 |
| 文章 | `article:recommend:{id}:{limit}` | String(JSON) | 30分钟+随机抖动 | **新增**：推荐文章列表 |
| 文章 | `article:hot:tags:{limit}` | String(JSON) | 1小时+随机抖动 | **新增**：热门标签 |
| 视频 | `video:detail:{id}` | String(JSON) | 已有 | 视频详情（已有） |
| 视频 | `video:hot:rank` | ZSet | 已有 | 热门视频排行（已有） |
| 视频 | `video:related:{id}` | String(JSON) | 1天 | 相关视频列表（已有） |
| 视频 | `video:page:{current}:{size}:s:{subjectId}:k:{keyword}` | String(JSON) | 5分钟+随机抖动 | **新增**：公开分页查询缓存 |
| 课程 | `course::detail:{id}` | Object(JSON) | 1小时+随机抖动 | **新增**：课程详情缓存+Redisson锁 |
| 课程 | `course::episodes:{id}` | Object(JSON) | 30分钟+随机抖动 | 课程集数列表（已有） |
| 课程 | `course::page:{pageNum}:{pageSize}:s:{subject}:k:{keyword}` | String(JSON) | 5分钟+随机抖动 | **新增**：公开分页查询缓存 |
| 选课 | `enrollment:access:{courseId}:{studentId}` | Object(Boolean) | 30分钟 | **新增**：选课权限缓存 |

---

## 五、改动文件清单

| 文件路径 | 改动类型 | 改动内容 |
|---------|---------|---------|
| `backend/.../service/impl/ArticleServiceImpl.java` | 后端缓存 | 分页查询缓存、推荐文章缓存、热门标签缓存、缓存清除范围扩大 |
| `backend/.../utils/JsonUtil.java` | 工具类 | 新增`parseParametricObject()`支持`Page<ArticleVO>`等泛型反序列化 |
| `backend/.../service/impl/VideoServiceImpl.java` | 后端缓存 | 分页查询缓存、更新/删除/审核后清除分页缓存 |
| `backend/.../service/impl/CourseServiceImpl.java` | 后端缓存 | 课程详情Redis缓存+Redisson锁、分页查询缓存、缓存清除范围扩大 |
| `backend/.../service/impl/CourseEnrollmentServiceImpl.java` | 后端缓存 | 选课权限hasAccess缓存、审批后缓存失效 |
| `frontend/src/views/Articles.vue` | 前端懒加载 | 文章封面图片添加`loading="lazy"` |
| `frontend/src/views/Videos.vue` | 前端懒加载 | 视频封面el-image添加`lazy`属性 |
| `frontend/src/views/Courses.vue` | 前端懒加载 | 课程封面图片添加`loading="lazy"` |
| `frontend/src/views/FrontendHome.vue` | 前端懒加载+优化 | 三类封面图片添加`loading="lazy"`；移除500ms人为延迟 |

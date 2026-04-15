# 修改说明文档

## 概述

本次修改涉及两个功能点：
1. **补全课程集数编辑后的缓存清除逻辑**
2. **修复前端页面刷新后跳转到文章页的问题**

---

## 一、后端：课程/文章/视频缓存清除逻辑

### 现状分析

经过代码审查，各模块缓存清除情况如下：

| 操作 | 文件 | 是否清除缓存 |
|------|------|--------------|
| 更新课程信息 (`updateCourse`) | `CourseServiceImpl.java` | ✅ 调用 `evictCourseCache` |
| 删除课程 (`deleteCourse`) | `CourseServiceImpl.java` | ✅ 调用 `evictCourseCache` |
| 发布课程 (`publishCourse`) | `CourseServiceImpl.java` | ✅ 调用 `evictCourseCache` |
| 归档课程 (`archiveCourse`) | `CourseServiceImpl.java` | ✅ 调用 `evictCourseCache` |
| 添加集数 (`addEpisode`) | `CourseServiceImpl.java` | ✅ 调用 `evictCourseCache` |
| 删除集数 (`removeEpisode`) | `CourseServiceImpl.java` | ✅ 调用 `evictCourseCache` |
| **更新集数 (`updateEpisode`)** | `CourseServiceImpl.java` | ❌ **缺少缓存清除（已修复）** |
| 更新文章 (`updateArticle`) | `ArticleServiceImpl.java` | ✅ 调用 `clearArticleCache` |
| 删除文章 (`deleteArticle`) | `ArticleServiceImpl.java` | ✅ 调用 `clearArticleCache` |
| 更新文章状态 (`updateStatus`) | `ArticleServiceImpl.java` | ✅ 调用 `clearArticleCache` |
| 更新视频 (`updateVideo`) | `VideoServiceImpl.java` | ✅ 删除 `KEY_VIDEO_DETAIL` + `clearVideoPageCache` |
| 删除视频 (`deleteVideo`) | `VideoServiceImpl.java` | ✅ 删除 `KEY_VIDEO_DETAIL` + `clearVideoPageCache` |
| 审核视频 (`auditVideo`) | `VideoServiceImpl.java` | ✅ 删除 `KEY_VIDEO_DETAIL` + `clearVideoPageCache` |

### 修改内容

**文件**: `backend/teach/src/main/java/com/teach/teach/service/impl/CourseServiceImpl.java`

**位置**: `updateEpisode` 方法（约第 396-416 行）

**修改**：在 `courseEpisodeService.updateById(episode)` 之后添加缓存清除调用：

```java
// 更新集数后清除课程缓存
evictCourseCache(courseId);
```

`evictCourseCache` 会清除以下 Redis 缓存：
- `course::detail:{courseId}` — 课程详情缓存
- `course::episodes:{courseId}` — 课程集数列表缓存
- `course::page:*` — 所有课程分页缓存

### 缓存架构说明

#### 课程缓存 (Redis Key)

| Key 前缀 | 说明 | TTL |
|----------|------|-----|
| `course::detail:{id}` | 课程详情（含VO对象） | 3600s + 随机抖动 |
| `course::episodes:{id}` | 课程集数列表 | 1800s + 随机抖动 |
| `course::page:{...}` | 课程分页查询结果 | 300s + 随机抖动 |

#### 文章缓存 (Redis Key)

| Key 前缀 | 说明 | TTL |
|----------|------|-----|
| `article:detail:{id}` | 文章详情 | 1天 |
| `article:page:{...}` | 文章分页查询 | 300s + 随机抖动 |
| `article:recommend:{id}:*` | 推荐文章 | 1800s + 随机抖动 |
| `article:hot:list` | 热门文章排行 | — |
| `article:hot:tags:*` | 热门标签 | — |

#### 视频缓存 (Redis Key)

| Key 前缀 | 说明 | TTL |
|----------|------|-----|
| `video:detail:{id}` | 视频详情 | — |
| `video:page:*` | 视频分页查询 | — |

---

## 二、前端：页面刷新后保持当前 Tab

### 问题描述

用户在视频页或课程页刷新浏览器后，页面会跳回文章页，而不是保持当前 tab。

### 根本原因

`FrontendLayout.vue` 中 `activeTab` 初始值硬编码为 `'articles'`：

```ts
// 修复前
const activeTab = ref('articles')
```

`FrontendHome.vue` 的 `onMounted` 也始终只调用 `loadArticles()`：

```ts
// 修复前
onMounted(() => {
  loadArticles()
})
```

### 修改内容

#### 1. `frontend/src/components/FrontendLayout.vue`

**修改点 1**：引入 `watch`

```ts
// 修复前
import { ref, onMounted, computed } from 'vue'
// 修复后
import { ref, onMounted, computed, watch } from 'vue'
```

**修改点 2**：`activeTab` 初始值从 `sessionStorage` 恢复

```ts
// 修复前
const activeTab = ref('articles')

// 修复后
const savedTab = sessionStorage.getItem('activeTab')
const activeTab = ref<'articles' | 'videos' | 'courses'>(savedTab as any || 'articles')
```

**修改点 3**：监听 `activeTab` 变化并持久化到 `sessionStorage`

```ts
// 新增 watch，每次切换 tab 时保存到 sessionStorage
watch(activeTab, (val) => {
  sessionStorage.setItem('activeTab', val)
})
```

#### 2. `frontend/src/views/FrontendHome.vue`

**修改点**：`onMounted` 根据当前 `activeTab` 加载对应数据

```ts
// 修复前
onMounted(() => {
  loadArticles()
})

// 修复后
onMounted(() => {
  if (activeTab.value === 'videos') {
    loadVideos()
  } else if (activeTab.value === 'courses') {
    loadCourses()
  } else {
    loadArticles()
  }
})
```

### 工作原理

1. 用户点击切换到视频/课程 tab 时，`FrontendLayout.vue` 的 `watch` 将当前 tab 值写入 `sessionStorage`
2. 用户刷新页面时，`activeTab` 从 `sessionStorage` 读取上次保存的值，恢复到对应 tab
3. `FrontendHome.vue` 的 `onMounted` 根据恢复的 `activeTab` 值，调用对应的数据加载函数
4. `sessionStorage` 在关闭标签页/浏览器后自动清除，不会影响新开标签页的默认行为

---

## 修改文件汇总

| 文件 | 修改类型 | 说明 |
|------|----------|------|
| `backend/.../service/impl/CourseServiceImpl.java` | Bug修复 | `updateEpisode` 方法补加 `evictCourseCache` 调用 |
| `frontend/src/components/FrontendLayout.vue` | Bug修复 | `activeTab` 从 `sessionStorage` 恢复；添加 `watch` 持久化 |
| `frontend/src/views/FrontendHome.vue` | Bug修复 | `onMounted` 根据 `activeTab` 加载对应数据 |

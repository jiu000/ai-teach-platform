# UI/UX 改进文档

## 设计系统

基于 ui-ux-pro-max 技能生成的 Glassmorphism 设计系统。

### 核心设计参数

| 参数 | 值 | 说明 |
|------|-----|------|
| 设计风格 | Glassmorphism | 毛玻璃效果、透明背景、模糊滤镜 |
| 主色调 | #6366F1 (Indigo) | 主品牌颜色 |
| 辅助色 | #818CF8, #A78BFA | 渐变紫色系 |
| 背景渐变 | #667eea → #764ba2 → #6366F1 → #8B5CF6 → #A78BFA | 动态紫色渐变 |
| 字体 | Plus Jakarta Sans | 现代、友好的 SaaS 字体 |
| 模糊效果 | 10-20px backdrop-filter | 玻璃模糊滤镜 |
| 圆角 | 12-32px | 柔和的圆角设计 |
| 阴影 | 多层紫色阴影 | 增加深度感 |

### CSS 变量系统

```css
:root {
  /* 主色 */
  --color-primary: #6366F1;
  --color-primary-light: #818CF8;
  --color-primary-dark: #4F46E5;

  /* 背景 */
  --color-bg-glass: rgba(255, 255, 255, 0.7);
  --color-bg-glass-dark: rgba(255, 255, 255, 0.5);

  /* 文字 */
  --color-text-primary: #1E1B4B;
  --color-text-secondary: #475569;

  /* 阴影 */
  --shadow-md: 0 4px 16px rgba(99, 102, 241, 0.1);
  --shadow-lg: 0 8px 32px rgba(99, 102, 241, 0.15);
  --shadow-xl: 0 20px 60px rgba(99, 102, 241, 0.2);

  /* 圆角 */
  --radius-sm: 8px;
  --radius-md: 12px;
  --radius-lg: 16px;
  --radius-xl: 24px;

  /* 模糊 */
  --blur-sm: 8px;
  --blur-md: 12px;
  --blur-lg: 20px;
}
```

---

## 已改进的文件

### 1. 全局样式系统
**文件**: `src/styles/global.css`

**新增特性**:
- ✅ 动态渐变背景动画 (15秒循环)
- ✅ 三个浮动光球装饰元素
- ✅ 玻璃卡片组件样式 (`.glass-card`)
- ✅ 玻璃输入框样式 (`.glass-input`)
- ✅ 玻璃按钮样式 (`.glass-btn`, `.glass-btn-outline`)
- ✅ 渐变文字效果 (`.text-gradient`, `.text-gradient-2`)
- ✅ 自定义滚动条样式
- ✅ 响应式字体缩放
- ✅ 减少动画支持 (`prefers-reduced-motion`)

### 2. 应用根组件
**文件**: `src/App.vue`

**新增特性**:
- ✅ 动态渐变背景层
- ✅ 三个浮动装饰光球
- ✅ 用户 Store 初始化

### 3. 主布局组件
**文件**: `src/components/MainLayout.vue`

**新增特性**:
- ✅ 玻璃导航栏 (固定位置、16px 边距)
- ✅ 渐变 Logo
- ✅ 导航链接悬停效果
- ✅ 用户头像带渐变边框
- ✅ 用户信息展示 (真实姓名 + 用户类型标签)
- ✅ 玻璃下拉菜单
- ✅ 下拉箭头旋转动画
- ✅ 响应式设计 (移动端隐藏部分元素)

### 4. 登录页面
**文件**: `src/views/auth/Login.vue`

**新增特性**:
- ✅ 渐变标题 "欢迎回来"
- ✅ 玻璃输入框带图标
- ✅ 玻璃登录按钮 (带加载状态)
- ✅ 浮动装饰卡片 (三个图标卡片)
- ✅ 页面淡入向上动画
- ✅ 悬停效果和过渡动画

### 5. 首页
**文件**: `src/views/Home.vue`

**新增特性**:
- ✅ 欢迎区域 (用户名渐变 + 天气图标)
- ✅ 四个统计卡片 (活跃学科、学习资源、完成课程、学习时长)
- ✅ 学科列表网格布局
- ✅ 学科卡片玻璃效果
- ✅ 渐变统计数值
- ✅ 卡片悬停上浮效果
- ✅ 刷新按钮动画

### 6. 404 页面
**文件**: `src/views/NotFound.vue`

**新增特性**:
- ✅ 巨大渐变 404 数字
- ✅ 玻璃警告图标 (带脉冲动画)
- ✅ 渐变错误标题
- ✅ 双操作按钮布局
- ✅ 浮动光球装饰
- ✅ 页面淡入动画

---

## 动画效果

### 1. 背景渐变动画
```css
@keyframes gradientShift {
  0%, 100% { background-position: 0% 50%; }
  25% { background-position: 100% 50%; }
  50% { background-position: 100% 100%; }
  75% { background-position: 0% 100%; }
}
```

### 2. 浮动动画
```css
@keyframes float {
  0%, 100% { transform: translate(0, 0) scale(1); }
  25% { transform: translate(30px, -30px) scale(1.05); }
  50% { transform: translate(-20px, 20px) scale(0.95); }
  75% { transform: translate(-30px, -20px) scale(1.02); }
}
```

### 3. 淡入向上动画
```css
@keyframes fadeInUp {
  from {
    opacity: 0;
    transform: translateY(30px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
```

### 4. 下滑动画
```css
@keyframes slideDown {
  from {
    opacity: 0;
    transform: translateY(-20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
```

### 5. 脉冲动画
```css
@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.05); }
}
```

---

## Glassmorphism 组件类

### 玻璃卡片
```css
.glass-card {
  background: rgba(255, 255, 255, 0.7);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(99, 102, 241, 0.15);
  transition: all 250ms ease;
}
```

### 玻璃输入框
```css
.glass-input {
  background: rgba(255, 255, 255, 0.5);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.3);
  border-radius: 12px;
  transition: all 150ms ease;
}
```

### 玻璃按钮
```css
.glass-btn {
  background: linear-gradient(135deg, #6366F1 0%, #4F46E5 100%);
  color: white;
  border: none;
  border-radius: 12px;
  padding: 12px 24px;
  box-shadow: 0 4px 16px rgba(99, 102, 241, 0.3);
  transition: all 250ms ease;
}
```

---

## 颜色方案

### 主渐变
```
#6366F1 → #8B5CF6 → #A78BFA
```

### 状态颜色
- 主色: `#6366F1` (Indigo)
- 成功: `#10B981` (Emerald)
- 警告: `#F59E0B` (Amber)
- 危险: `#EF4444` (Red)
- 信息: `#6366F1` (Indigo)

---

## 响应式断点

| 断点 | 说明 |
|-------|------|
| 375px | 小屏手机 |
| 768px | 平板/大屏手机 |
| 1024px | 小屏笔记本 |
| 1440px | 大屏桌面 |

---

## 交互规范

| 交互类型 | 效果 |
|---------|--------|
| 按钮悬停 | 上浮 2px + 阴影增强 |
| 卡片悬停 | 上浮 2-4px + 背景变亮 |
| 输入框聚焦 | 边框变色 + 外部光晕 |
| 下拉箭头 | 旋转 180 度 |
| 图标脉冲 | 缩放 1.05 倍 |

---

## 性能优化

- ✅ 使用 `transform` 而非 `width/height` 进行动画
- ✅ 动画时长控制在 150-350ms
- ✅ 支持 `prefers-reduced-motion`
- ✅ 背景元素使用 `pointer-events: none` 避免交互

---

## 可访问性

- ✅ 文字对比度 > 4.5:1
- ✅ 焦点状态可见
- ✅ 键盘导航支持
- ✅ 语义化 HTML 结构
- ✅ 适当的颜色指示器（非仅颜色）

---

## 待改进页面

以下页面尚未应用新设计系统，可根据需要进行更新：

- [ ] 注册页 (`src/views/auth/Register.vue`)
- [ ] 忘记密码页 (`src/views/auth/ForgotPassword.vue`)
- [ ] 个人资料页 (`src/views/user/Profile.vue`)
- [ ] 修改密码页 (`src/views/user/ChangePassword.vue`)
- [ ] 管理后台布局 (`src/views/admin/Layout.vue`)
- [ ] 用户管理页 (`src/views/admin/UserManagement.vue`)
- [ ] 学科管理页 (`src/views/admin/SubjectManagement.vue`)

---

## 使用说明

### 全局样式引用
```typescript
import './styles/global.css'
```

### 应用玻璃效果
```html
<div class="glass-card">
  内容
</div>
```

### 应用渐变文字
```html
<span class="text-gradient">文字内容</span>
```

### 应用玻璃按钮
```html
<button class="glass-btn">按钮文字</button>
<button class="glass-btn glass-btn-outline">轮廓按钮</button>
```

---

## 浏览器兼容性

| 特性 | Chrome | Firefox | Safari | Edge |
|-------|---------|----------|--------|-------|
| backdrop-filter | ✅ | ✅ | ✅ | ✅ |
| CSS 变量 | ✅ | ✅ | ✅ | ✅ |
| 渐变文字 | ✅ | ✅ | ✅ | ✅ |
| 关键帧动画 | ✅ | ✅ | ✅ | ✅ |

**注意**: Safari 需要 `-webkit-backdrop-filter` 前缀。

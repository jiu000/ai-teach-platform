import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
import { useUserStore } from '@/stores/user'
import '@/styles/global.css'
import { initTheme } from '@/utils/themeManager'

const app = createApp(App)
const pinia = createPinia()

// Register Element Plus icons
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.use(pinia)
app.use(router)
app.use(ElementPlus)

// 初始化主题（强制深色主题）
initTheme()

// 初始化用户状态（从本地存储恢复登录状态）
const userStore = useUserStore()
userStore.init().then(() => {
  app.mount('#app')
})

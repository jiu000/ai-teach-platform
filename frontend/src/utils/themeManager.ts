/**
 * 主题管理工具 - 仅支持深色主题和星空背景
 */

export type Theme = 'dark' // 强制使用深色主题

// 主题配置 - 仅保留深色主题配置
export const THEME_CONFIG = {
  dark: {
    name: '深色主题',
    className: 'dark',
    particlesColor: '#A78BFA', // 紫色辅助色
    particlesLineColor: '#8B5CF6',
    backgroundGradient: 'radial-gradient(ellipse at bottom, #1B2735 0%, #090A0F 100%)'
  }
} as const

/**
 * 获取当前主题 - 始终返回深色主题
 */
export function getCurrentTheme(): Theme {
  return 'dark'
}

/**
 * 设置主题 - 强制设置为深色主题
 */
export function setTheme(theme: Theme): void {
  // 始终设置为深色主题
  localStorage.setItem('theme', 'dark')
  
  // 更新 HTML class
  document.documentElement.className = 'dark'
  
  // 触发自定义事件
  window.dispatchEvent(new CustomEvent('theme-change', { detail: 'dark' }))
}

/**
 * 初始化主题 - 强制初始化为深色主题
 */
export function initTheme(): void {
  // 强制设置为深色主题
  setTheme('dark')
}

/**
 * 获取主题配置 - 仅返回深色主题配置
 */
export function getThemeConfig(theme: Theme = getCurrentTheme()) {
  return THEME_CONFIG.dark
}

/**
 * 更新 particles.js 配置以适配星空背景
 */
export function updateParticlesConfig() {
  const config = getThemeConfig()
  
  // 如果页面中有 particles.js 实例，更新其配置
  if (typeof window !== 'undefined' && (window as any).Particles) {
    try {
      // 销毁现有实例
      if ((window as any).particlesInstance) {
        (window as any).particlesInstance.destroy()
      }
      
      // 重新初始化
      (window as any).particlesInstance = (window as any).Particles.init({
        selector: '.particles-js-canvas-el',
        maxParticles: 100,
        sizeVariations: 3,
        speed: 0.5,
        color: config.particlesColor,
        minDistance: 120,
        connectParticles: true,
        responsive: [
          {
            breakpoint: 768,
            options: {
              maxParticles: 50,
              minDistance: 80
            }
          }
        ]
      })
    } catch (error) {
      console.warn('Failed to update particles config:', error)
    }
  }
}

/**
 * 应用星空背景到页面
 */
export function applyThemeBackground() {
  const config = getThemeConfig()
  
  // 更新 body 背景为星空背景
  document.body.style.background = config.backgroundGradient
  
  // 如果有星空元素，也更新它们
  const starrySky = document.getElementById('starry-sky')
  if (starrySky) {
    starrySky.style.background = 'radial-gradient(ellipse at bottom, #1B2735 0%, #090A0F 100%)'
  }
}

// 初始化
if (typeof window !== 'undefined') {
  // 页面加载完成后初始化星空背景
  window.addEventListener('DOMContentLoaded', () => {
    initTheme()
    applyThemeBackground()
    updateParticlesConfig()
  })
  
  // 监听主题变化事件（虽然主题不会变，但保留事件监听以兼容现有代码）
  window.addEventListener('theme-change', () => {
    applyThemeBackground()
    updateParticlesConfig()
  })
}
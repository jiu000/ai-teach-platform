<template>
  <div class="app">
    <div id="starry-sky"></div>
    <router-view />
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'

// Starry sky effect initialization
const initStarrySky = () => {
  const sky = document.getElementById('starry-sky')
  if (!sky) return

  // Create stars
  const starCount = 200
  for (let i = 0; i < starCount; i++) {
    const star = document.createElement('div')
    star.className = 'star'
    
    // Random position
    const x = Math.random() * 100
    const y = Math.random() * 100
    
    // Random size
    const size = Math.random() * 2 + 1
    
    // Random animation duration and delay
    const duration = Math.random() * 3 + 2
    const delay = Math.random() * 5
    
    star.style.left = `${x}%`
    star.style.top = `${y}%`
    star.style.width = `${size}px`
    star.style.height = `${size}px`
    star.style.animation = `twinkle ${duration}s infinite ${delay}s`
    
    sky.appendChild(star)
  }

  // Create shooting stars
  const createShootingStar = () => {
    const shootingStar = document.createElement('div')
    shootingStar.className = 'shooting-star'
    
    // Random starting position (top or right side)
    const startX = Math.random() * window.innerWidth + 200
    const startY = Math.random() * window.innerHeight * 0.5 - 200
    
    shootingStar.style.left = `${startX}px`
    shootingStar.style.top = `${startY}px`
    
    sky.appendChild(shootingStar)
    
    // Remove after animation
    setTimeout(() => {
      shootingStar.remove()
    }, 2000)
  }

  // Random shooting star interval
  setInterval(() => {
    if (Math.random() > 0.7) { // 30% chance every check
      createShootingStar()
    }
  }, 2000)
}

onMounted(() => {
  initStarrySky()
})
</script>

<style>
/* Global styles are imported in main.ts */
</style>

<template>
  <div class="icon-btn" :title="isDark ? '切换到亮色' : '切换到暗色'" @click="toggleDark">
    <transition name="spin" mode="out-in">
      <el-icon v-if="isDark" key="m" :size="19"><Moon /></el-icon>
      <el-icon v-else key="s" :size="19"><Sunny /></el-icon>
    </transition>
  </div>
</template>

<script setup>
import { isDark, toggleDark } from '@/stores/app'
</script>

<style scoped>
.icon-btn {
  width: 38px; height: 38px; border-radius: 10px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; color: var(--c-text-2); transition: background 0.2s;
}
.icon-btn:hover { background: var(--c-card-2); color: var(--c-primary); }
.spin-enter-active, .spin-leave-active { transition: all 0.25s; }
.spin-enter-from { transform: rotate(-90deg) scale(0.5); opacity: 0; }
.spin-leave-to { transform: rotate(90deg) scale(0.5); opacity: 0; }
</style>

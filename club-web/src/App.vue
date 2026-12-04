<template>
  <router-view />
</template>

<script setup>
import { isDark } from '@/stores/app'
// 引用一次以初始化主题
void isDark
</script>

<style>
::view-transition-old(root),
::view-transition-new(root) {
  animation: none;
  mix-blend-mode: normal;
}
</style>

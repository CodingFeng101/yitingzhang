<template>
  <div class="err">
    <div class="code grad-text">404</div>
    <h2>页面走丢了</h2>
    <p>你访问的页面不存在或已被删除</p>
    <el-button type="primary" round size="large" @click="back">返回首页</el-button>
  </div>
</template>

<script setup>
import { useUserStore } from '@/stores/user'
const router = useRouter()
const back = () => router.replace(useUserStore().homePath)
</script>

<style scoped>
.err { min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px; text-align: center; padding: 24px; }
.code { font-size: 140px; font-weight: 900; line-height: 1; letter-spacing: 8px; }
h2 { font-size: 24px; }
p { color: var(--c-text-3); margin-bottom: 12px; }
</style>

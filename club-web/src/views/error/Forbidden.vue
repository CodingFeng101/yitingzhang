<template>
  <div class="err">
    <div class="code grad-text">403</div>
    <h2>没有访问权限</h2>
    <p>当前账号无权访问该页面，如有需要请联系管理员</p>
    <div class="btns">
      <el-button round size="large" @click="router.back()">返回上一页</el-button>
      <el-button type="primary" round size="large" @click="router.replace(userStore.homePath)">回到首页</el-button>
    </div>
  </div>
</template>

<script setup>
import { useUserStore } from '@/stores/user'
const router = useRouter()
const userStore = useUserStore()
</script>

<style scoped>
.err { min-height: 100vh; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 12px; text-align: center; padding: 24px; }
.code { font-size: 140px; font-weight: 900; line-height: 1; letter-spacing: 8px; }
h2 { font-size: 24px; }
p { color: var(--c-text-3); margin-bottom: 12px; }
.btns { display: flex; gap: 12px; }
</style>

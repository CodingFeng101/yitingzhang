<template>
  <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" class="pwd-form">
    <el-form-item label="原密码" prop="oldPassword"><el-input v-model="form.oldPassword" type="password" show-password /></el-form-item>
    <el-form-item label="新密码" prop="newPassword"><el-input v-model="form.newPassword" type="password" show-password placeholder="6-20 位" /></el-form-item>
    <el-form-item label="确认密码" prop="confirm"><el-input v-model="form.confirm" type="password" show-password /></el-form-item>
    <el-form-item label="密码强度">
      <div class="strength"><i v-for="i in 3" :key="i" :class="{ on: level >= i }" :data-level="level" /><span>{{ ['', '弱', '中', '强'][level] }}</span></div>
    </el-form-item>
    <el-form-item><el-button type="primary" :loading="loading" @click="save">修改密码</el-button></el-form-item>
  </el-form>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirm: '' })
const rules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [{ required: true, message: '请输入新密码', trigger: 'blur' }, { min: 6, max: 20, message: '6-20 位', trigger: 'blur' }],
  confirm: [{ validator: (_, v, cb) => (v === form.newPassword ? cb() : cb(new Error('两次输入不一致'))), trigger: 'blur' }]
}
const level = computed(() => {
  const p = form.newPassword
  if (!p) return 0
  let s = 0
  if (/[a-z]/i.test(p)) s++
  if (/\d/.test(p)) s++
  if (/[^a-z\d]/i.test(p) || p.length >= 12) s++
  return Math.max(1, s)
})
async function save() {
  await formRef.value.validate()
  loading.value = true
  try {
    await authApi.updatePassword({ oldPassword: form.oldPassword, newPassword: form.newPassword })
    ElMessage.success('密码已修改，请重新登录')
    userStore.clear()
    router.replace('/login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.pwd-form { max-width: 460px; }
.strength { display: flex; align-items: center; gap: 6px;
  i { width: 48px; height: 6px; border-radius: 6px; background: var(--c-border); transition: background 0.2s; }
  i.on[data-level='1'] { background: #EF4444; } i.on[data-level='2'] { background: #F59E0B; } i.on[data-level='3'] { background: #22C55E; }
  span { font-size: 12px; color: var(--c-text-3); margin-left: 6px; } }
</style>

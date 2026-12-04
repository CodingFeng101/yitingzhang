<template>
  <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" class="profile-form">
    <el-form-item label="头像">
      <ImageUpload v-model="form.avatar" biz-type="avatar" shape="circle" width="96px" tip="上传头像" />
    </el-form-item>
    <el-row :gutter="16">
      <el-col :md="12"><el-form-item label="账号"><el-input :model-value="user?.username" disabled /></el-form-item></el-col>
      <el-col :md="12"><el-form-item label="学号"><el-input :model-value="user?.studentNo || '-'" disabled /></el-form-item></el-col>
      <el-col :md="12"><el-form-item label="真实姓名" prop="realName"><el-input v-model="form.realName" /></el-form-item></el-col>
      <el-col :md="12">
        <el-form-item label="性别">
          <el-radio-group v-model="form.gender"><el-radio :value="1">男</el-radio><el-radio :value="2">女</el-radio><el-radio :value="0">保密</el-radio></el-radio-group>
        </el-form-item>
      </el-col>
      <el-col :md="12"><el-form-item label="手机号" prop="phone"><el-input v-model="form.phone" /></el-form-item></el-col>
      <el-col :md="12"><el-form-item label="邮箱" prop="email"><el-input v-model="form.email" /></el-form-item></el-col>
      <el-col :md="12"><el-form-item label="学院"><el-input v-model="form.college" /></el-form-item></el-col>
      <el-col :md="12"><el-form-item label="专业"><el-input v-model="form.major" /></el-form-item></el-col>
    </el-row>
    <el-form-item label="个人简介"><el-input v-model="form.bio" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="介绍一下自己吧" /></el-form-item>
    <el-form-item><el-button type="primary" :loading="loading" @click="save">保存修改</el-button></el-form-item>
  </el-form>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'
import ImageUpload from './ImageUpload.vue'

const userStore = useUserStore()
const user = computed(() => userStore.user)
const formRef = ref()
const loading = ref(false)
const pickForm = () => {
  const u = user.value || {}
  return { avatar: u.avatar, realName: u.realName, gender: u.gender ?? 0, phone: u.phone, email: u.email, college: u.college, major: u.major, bio: u.bio }
}
const form = reactive(pickForm())
const rules = {
  realName: [{ required: true, message: '请填写真实姓名', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}
async function save() {
  await formRef.value.validate()
  loading.value = true
  try {
    userStore.user = await authApi.updateProfile({ ...form })
    ElMessage.success('资料已更新')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.profile-form { max-width: 760px; }
</style>

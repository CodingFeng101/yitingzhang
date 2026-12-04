<template>
  <div class="admin-page">
    <div class="card search-card">
      <el-form :model="query" inline>
        <el-form-item label="关键字"><el-input v-model="query.keyword" placeholder="账号 / 姓名 / 学号" clearable style="width: 200px" @keyup.enter="search" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.role" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="(r, k) in ROLE" :key="k" :label="r.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px">
            <el-option label="正常" :value="1" /><el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card table-card">
      <div class="table-toolbar">
        <span class="title">用户列表 <span class="text-3">（共 {{ total }} 人）</span></span>
        <el-button type="primary" :icon="Plus" @click="openForm()">新增用户</el-button>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="u">
              <UserAvatar :src="row.avatar" :name="row.realName" :size="36" />
              <div><div class="n">{{ row.realName }}</div><div class="s">{{ row.username }}</div></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="studentNo" label="学号" min-width="120"><template #default="{ row }">{{ row.studentNo || '-' }}</template></el-table-column>
        <el-table-column label="学院 / 专业" min-width="180" show-overflow-tooltip>
          <template #default="{ row }">{{ row.college || '-' }}<span v-if="row.major" class="text-3"> / {{ row.major }}</span></template>
        </el-table-column>
        <el-table-column label="角色" width="120"><template #default="{ row }"><StatusTag type="role" :value="row.role" /></template></el-table-column>
        <el-table-column label="负责社团" min-width="130" show-overflow-tooltip><template #default="{ row }">{{ row.clubName || '-' }}</template></el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-switch :model-value="row.status === 1" :disabled="row.id === userStore.user?.id" @change="toggle(row)" />
          </template>
        </el-table-column>
        <el-table-column label="最后登录" width="150"><template #default="{ row }">{{ fmt(row.lastLoginTime) }}</template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button link type="warning" @click="resetPwd(row)">重置密码</el-button>
            <el-button link type="danger" :disabled="row.role === 'ADMIN'" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-dialog v-model="visible" :title="editing ? '编辑用户' : '新增用户'" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-row :gutter="12">
          <el-col :span="12"><el-form-item label="账号" prop="username"><el-input v-model="form.username" :disabled="!!editing" /></el-form-item></el-col>
          <el-col v-if="!editing" :span="12"><el-form-item label="密码" prop="password"><el-input v-model="form.password" type="password" show-password placeholder="默认 123456" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="姓名" prop="realName"><el-input v-model="form.realName" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="学号"><el-input v-model="form.studentNo" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="性别"><el-radio-group v-model="form.gender"><el-radio :value="1">男</el-radio><el-radio :value="2">女</el-radio></el-radio-group></el-form-item></el-col>
          <el-col v-if="!editing" :span="12">
            <el-form-item label="角色"><el-select v-model="form.role"><el-option label="学生" value="STUDENT" /><el-option label="管理员" value="ADMIN" /></el-select></el-form-item>
          </el-col>
          <el-col :span="12"><el-form-item label="学院"><el-input v-model="form.college" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="专业"><el-input v-model="form.major" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="手机"><el-input v-model="form.phone" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item></el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { adminUserApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { useTable } from '@/composables/useTable'
import { ROLE } from '@/constants/dict'
import { fmt } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import StatusTag from '@/components/StatusTag.vue'

const userStore = useUserStore()
const { query, list, total, loading, load, search, reset } = useTable(adminUserApi.page)
const visible = ref(false)
const editing = ref(null)
const saving = ref(false)
const formRef = ref()
const form = reactive({})
const rules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }, { pattern: /^\w{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }]
}

function openForm(row) {
  editing.value = row || null
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row ? { ...row } : { username: '', password: '', realName: '', studentNo: '', gender: 1, role: 'STUDENT', college: '', major: '', phone: '', email: '' })
  visible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    if (editing.value) {
      const { realName, studentNo, gender, college, major, phone, email } = form
      await adminUserApi.update(editing.value.id, { realName, studentNo: studentNo || null, gender, college, major, phone, email })
    } else {
      await adminUserApi.create({ ...form, password: form.password || '123456', studentNo: form.studentNo || null })
    }
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function toggle(row) {
  const to = row.status === 1 ? 0 : 1
  if (to === 0) await ElMessageBox.confirm(`禁用后「${row.realName}」将无法登录，确定禁用吗？`, '禁用账号', { type: 'warning' })
  await adminUserApi.setStatus(row.id, to)
  row.status = to
  ElMessage.success(to ? '已启用' : '已禁用')
}
async function resetPwd(row) {
  await ElMessageBox.confirm(`确定将「${row.realName}」的密码重置为 123456 吗？`, '重置密码', { type: 'warning' })
  await adminUserApi.resetPassword(row.id)
  ElMessage.success('密码已重置为 123456')
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除用户「${row.realName}」吗？将同时移除其社团成员关系，历史报名记录保留。`, '删除用户', { type: 'error', confirmButtonText: '删除' })
  await adminUserApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}
</script>

<style scoped>
.u { display: flex; align-items: center; gap: 10px; }
.n { font-weight: 600; }
.s { font-size: 12px; color: var(--c-text-3); }
</style>

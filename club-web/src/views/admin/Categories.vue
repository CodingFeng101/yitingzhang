<template>
  <div class="admin-page">
    <div class="card table-card">
      <div class="table-toolbar">
        <span class="title">社团分类 <span class="text-3">（共 {{ list.length }} 个）</span></span>
        <el-button type="primary" :icon="Plus" @click="openForm()">新增分类</el-button>
      </div>
      <div v-loading="loading" class="grid">
        <div v-for="c in list" :key="c.id" class="cat">
          <div class="ci" :style="{ background: `linear-gradient(135deg, ${categoryColor(c.name, c.id)}, ${categoryColor(c.name, c.id)}AA)` }">
            <el-icon :size="26"><component :is="c.icon || 'Star'" /></el-icon>
          </div>
          <div class="cb">
            <div class="cn">{{ c.name }}</div>
            <div class="cs">{{ c.clubCount }} 个社团 · 排序 {{ c.sort }}</div>
          </div>
          <div class="ops">
            <el-button circle size="small" :icon="Edit" @click="openForm(c)" />
            <el-button circle size="small" type="danger" plain :icon="Delete" @click="remove(c)" />
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="visible" :title="form.id ? '编辑分类' : '新增分类'" width="460px">
      <el-form ref="formRef" :model="form" :rules="{ name: [{ required: true, message: '请输入名称', trigger: 'blur' }] }" label-width="70px">
        <el-form-item label="名称" prop="name"><el-input v-model="form.name" maxlength="16" /></el-form-item>
        <el-form-item label="图标">
          <div class="icons">
            <div v-for="i in CATEGORY_ICONS" :key="i" class="ic" :class="{ on: form.icon === i }" @click="form.icon = i"><el-icon :size="20"><component :is="i" /></el-icon></div>
          </div>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sort" :min="0" :max="999" /></el-form-item>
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
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import { categoryApi } from '@/api'
import { categoryColor, CATEGORY_ICONS } from '@/constants/dict'

const list = ref([])
const loading = ref(false)
const visible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({ id: null, name: '', icon: 'Star', sort: 0 })

async function load() {
  loading.value = true
  try { list.value = await categoryApi.list() } finally { loading.value = false }
}
function openForm(c) {
  Object.assign(form, c ? { id: c.id, name: c.name, icon: c.icon || 'Star', sort: c.sort } : { id: null, name: '', icon: 'Star', sort: list.value.length + 1 })
  visible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const d = { name: form.name, icon: form.icon, sort: form.sort }
    form.id ? await categoryApi.update(form.id, d) : await categoryApi.create(d)
    ElMessage.success('保存成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function remove(c) {
  await ElMessageBox.confirm(`确定删除分类「${c.name}」吗？`, '删除分类', { type: 'warning' })
  await categoryApi.remove(c.id)
  ElMessage.success('已删除')
  load()
}
onMounted(load)
</script>

<style scoped lang="scss">
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 16px; min-height: 120px; }
.cat { display: flex; align-items: center; gap: 14px; padding: 18px; border-radius: 16px; border: 1px solid var(--c-border); transition: all 0.2s;
  &:hover { box-shadow: var(--shadow-hover); transform: translateY(-2px); .ops { opacity: 1; } }
  .ci { width: 56px; height: 56px; border-radius: 16px; color: #fff; display: flex; align-items: center; justify-content: center; }
  .cb { flex: 1; } .cn { font-size: 16px; font-weight: 700; } .cs { font-size: 12px; color: var(--c-text-3); margin-top: 4px; }
  .ops { opacity: 0; transition: opacity 0.2s; display: flex; gap: 4px; } }
.icons { display: flex; flex-wrap: wrap; gap: 8px; }
.ic { width: 40px; height: 40px; border-radius: 10px; border: 1.5px solid var(--c-border); display: flex; align-items: center; justify-content: center; cursor: pointer; color: var(--c-text-2);
  &:hover { border-color: var(--c-primary); } &.on { background: var(--c-grad); color: #fff; border-color: transparent; } }
</style>

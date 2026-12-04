<template>
  <div class="page-container apply">
    <div class="head">
      <h1>创建社团</h1>
      <p>填写社团信息并提交，管理员审核通过后你将成为社团负责人</p>
    </div>

    <div class="layout">
      <div class="card form-card">
        <el-alert v-if="userStore.isLeader" type="info" :closable="false" show-icon title="你已经是社团负责人，一个负责人只能负责一个社团。" class="mb-16" />
        <el-alert v-else-if="pending" type="warning" :closable="false" show-icon :title="`「${pending.name}」正在审核中，请耐心等待`" class="mb-16" />
        <template v-else>
          <el-alert v-if="editing" type="error" :closable="false" show-icon class="mb-16"
                    :title="`正在修改被驳回的申请「${editing.name}」`" :description="`驳回原因：${editing.auditReason}`" />
          <el-steps :active="step" align-center finish-status="success" class="steps">
            <el-step title="基本信息" :icon="Postcard" />
            <el-step title="社团介绍" :icon="Document" />
            <el-step title="申请理由" :icon="EditPen" />
          </el-steps>

          <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" class="form">
            <div v-show="step === 0">
              <el-form-item label="社团 Logo">
                <ImageUpload v-model="form.logo" biz-type="logo" width="110px" tip="上传 Logo" />
              </el-form-item>
              <el-form-item label="社团名称" prop="name"><el-input v-model="form.name" maxlength="20" show-word-limit placeholder="例如：光影摄影社" /></el-form-item>
              <el-form-item label="社团分类" prop="categoryId">
                <div class="cat-pick">
                  <div v-for="c in categories" :key="c.id" class="cp" :class="{ active: form.categoryId === c.id }"
                       :style="form.categoryId === c.id ? { borderColor: categoryColor(c.name, c.id), color: categoryColor(c.name, c.id), background: categoryColor(c.name, c.id) + '14' } : null"
                       @click="form.categoryId = c.id">
                    <el-icon :size="20"><component :is="c.icon || 'Star'" /></el-icon>{{ c.name }}
                  </div>
                </div>
              </el-form-item>
              <el-form-item label="一句话简介" prop="intro"><el-input v-model="form.intro" maxlength="50" show-word-limit placeholder="用一句话介绍你的社团" /></el-form-item>
            </div>
            <div v-show="step === 1">
              <el-form-item label="详细介绍" prop="description">
                <RichEditor v-model="form.description" height="300px" placeholder="介绍社团的宗旨、计划开展的活动、指导老师等…" />
              </el-form-item>
            </div>
            <div v-show="step === 2">
              <el-form-item label="申请理由" prop="applyReason">
                <el-input v-model="form.applyReason" type="textarea" :rows="6" maxlength="500" show-word-limit placeholder="说明成立社团的原因、已有的资源（场地、指导老师、成员）等" />
              </el-form-item>
            </div>
          </el-form>

          <div class="btns">
            <el-button v-if="step > 0" size="large" @click="step--">上一步</el-button>
            <el-button v-if="step < 2" type="primary" size="large" @click="next">下一步</el-button>
            <el-button v-else type="primary" size="large" :loading="submitting" @click="submit">{{ editing ? '重新提交' : '提交申请' }}</el-button>
          </div>
        </template>
      </div>

      <div class="side">
        <div class="card preview">
          <div class="pv-title">卡片预览</div>
          <ClubCard :club="previewClub" :show-action="false" class="no-click" />
        </div>
        <div class="card records">
          <div class="pv-title">我的申请记录</div>
          <div v-for="a in apps" :key="a.id" class="rec">
            <img :src="a.logo || genLogo(a.name, a.name)" />
            <div class="rb">
              <div class="rn">{{ a.name }} <StatusTag type="club" :value="a.status" size="small" /></div>
              <div class="rt">{{ fmt(a.createTime) }}</div>
              <div v-if="a.status === 2" class="reason">驳回原因：{{ a.auditReason }}</div>
              <el-button v-if="a.status === 2 && !userStore.isLeader" link type="primary" size="small" @click="edit(a)">修改后重新提交</el-button>
            </div>
          </div>
          <EmptyState v-if="!apps.length" text="还没有申请记录" compact />
        </div>
        <div class="card tips">
          <div class="pv-title">审核流程</div>
          <ol>
            <li>提交社团创建申请</li>
            <li>校团委管理员审核（一般 1-3 个工作日）</li>
            <li>审核通过后自动成为社团负责人，可进入管理后台</li>
          </ol>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { Postcard, Document, EditPen } from '@element-plus/icons-vue'
import { clubApi, categoryApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { categoryColor } from '@/constants/dict'
import { genLogo } from '@/utils/placeholder'
import { fmt } from '@/utils/format'
import ImageUpload from '@/components/ImageUpload.vue'
import RichEditor from '@/components/RichEditor.vue'
import ClubCard from '@/components/ClubCard.vue'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'

const userStore = useUserStore()
const formRef = ref()
const step = ref(0)
const submitting = ref(false)
const categories = ref([])
const apps = ref([])
const editing = ref(null)
const pending = computed(() => apps.value.find((a) => a.status === 0))
const blank = () => ({ name: '', categoryId: null, logo: '', intro: '', description: '', applyReason: '' })
const form = reactive(blank())
const rules = {
  name: [{ required: true, message: '请填写社团名称', trigger: 'blur' }, { min: 2, max: 20, message: '2-20 个字', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择社团分类', trigger: 'change' }],
  intro: [{ required: true, message: '请填写一句话简介', trigger: 'blur' }],
  applyReason: [{ required: true, message: '请填写申请理由', trigger: 'blur' }, { min: 10, message: '至少 10 个字', trigger: 'blur' }]
}
const previewClub = computed(() => {
  const cat = categories.value.find((c) => c.id === form.categoryId)
  return { id: 0, name: form.name || '社团名称', logo: form.logo, intro: form.intro || '一句话简介会显示在这里', categoryName: cat?.name || '分类', categoryId: form.categoryId, memberCount: 1, activityCount: 0 }
})

async function next() {
  if (step.value === 0) await formRef.value.validateField(['name', 'categoryId', 'intro'])
  step.value++
}
async function submit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    if (editing.value) await clubApi.reapply(editing.value.id, { ...form })
    else await clubApi.apply({ ...form })
    ElMessage.success('申请已提交，请等待管理员审核')
    Object.assign(form, blank())
    editing.value = null
    step.value = 0
    loadApps()
  } finally {
    submitting.value = false
  }
}
function edit(a) {
  editing.value = a
  Object.assign(form, { name: a.name, categoryId: a.categoryId, logo: a.logo, intro: a.intro, description: a.description, applyReason: a.applyReason })
  step.value = 0
  window.scrollTo({ top: 0, behavior: 'smooth' })
}
const loadApps = async () => (apps.value = await clubApi.myApplications())
onMounted(async () => {
  categories.value = await categoryApi.list()
  loadApps()
})
</script>

<style scoped lang="scss">
.head { margin-bottom: 20px; h1 { font-size: 26px; font-weight: 800; } p { color: var(--c-text-3); margin-top: 6px; } }
.layout { display: grid; grid-template-columns: 1fr 340px; gap: 20px; align-items: start; }
.form-card { padding: 28px 32px; }
.steps { margin-bottom: 28px; }
.form { min-height: 320px; }
.cat-pick { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; width: 100%; }
.cp { display: flex; align-items: center; justify-content: center; gap: 8px; padding: 12px; border-radius: 12px; border: 1.5px solid var(--c-border);
  cursor: pointer; font-size: 14px; color: var(--c-text-2); transition: all 0.2s; &:hover { border-color: var(--c-primary); } &.active { font-weight: 600; } }
.btns { display: flex; justify-content: flex-end; gap: 12px; margin-top: 12px; }
.side { display: flex; flex-direction: column; gap: 16px; }
.side .card { padding: 18px; }
.pv-title { font-weight: 700; margin-bottom: 12px; font-size: 15px; }
.no-click { pointer-events: none; box-shadow: none; }
.rec { display: flex; gap: 12px; padding: 10px 0; border-bottom: 1px dashed var(--c-border); &:last-child { border: none; }
  img { width: 42px; height: 42px; border-radius: 12px; }
  .rb { flex: 1; min-width: 0; }
  .rn { font-weight: 600; font-size: 14px; display: flex; align-items: center; gap: 6px; }
  .rt { font-size: 12px; color: var(--c-text-3); margin-top: 2px; }
  .reason { font-size: 12px; color: var(--c-danger); margin-top: 6px; line-height: 1.5; } }
.tips ol { margin: 0; padding-left: 18px; color: var(--c-text-2); font-size: 13px; line-height: 2; }
@media (max-width: 1000px) { .layout { grid-template-columns: 1fr; } }
</style>

<template>
  <div class="admin-page">
    <div class="card search-card">
      <el-form :model="query" inline>
        <el-form-item label="关键字"><el-input v-model="query.keyword" placeholder="活动名称 / 地点" clearable style="width: 200px" @keyup.enter="search" /></el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="o in toOptions(ACTIVITY_STATUS)" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="活动阶段">
          <el-select v-model="query.phase" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="o in toOptions(PHASE)" :key="o.value" :label="o.label" :value="o.value" />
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
        <span class="title">活动管理 <span class="text-3">（共 {{ total }} 个）</span></span>
        <el-button type="primary" :icon="Plus" @click="openForm()">发布活动</el-button>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="活动" min-width="260">
          <template #default="{ row }">
            <div class="act">
              <CoverImg :src="row.cover" :seed="row.title" ratio="16 / 10" radius="8px" class="thumb" />
              <div class="ab">
                <div class="n ellipsis">{{ row.title }}</div>
                <div class="s"><el-icon><Location /></el-icon>{{ row.location }}</div>
                <div v-if="row.status === 2" class="reject ellipsis" :title="row.auditReason">驳回：{{ row.auditReason }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="活动时间" min-width="170"><template #default="{ row }">{{ timeRange(row.startTime, row.endTime) }}</template></el-table-column>
        <el-table-column label="报名" width="150">
          <template #default="{ row }">
            <el-progress :percentage="row.maxParticipants ? Math.min(100, Math.round((row.signupCount / row.maxParticipants) * 100)) : 100" :stroke-width="6" :show-text="false" />
            <span class="small text-3">{{ row.signupCount }} / {{ row.maxParticipants || '不限' }} · 签到 {{ row.checkedInCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><StatusTag type="activity" :value="row.status" /></template></el-table-column>
        <el-table-column label="阶段" width="110"><template #default="{ row }"><StatusTag type="phase" :value="row.phase" /></template></el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 1">
              <el-button link type="primary" @click="router.push(`/leader/activities/${row.id}/signups`)">报名名单</el-button>
              <el-button link type="success" :disabled="row.phase === 'ENDED'" @click="openCheckin(row)">签到</el-button>
            </template>
            <template v-else-if="[0, 2].includes(row.status)">
              <el-button link type="primary" @click="openForm(row)">编辑</el-button>
              <el-button link type="danger" @click="remove(row)">删除</el-button>
            </template>
            <el-dropdown trigger="click" @command="(c) => more(c, row)">
              <el-button link type="primary">更多<el-icon class="el-icon--right"><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="view" :icon="View">查看详情</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 1" command="photos" :icon="Picture">活动照片</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 1" command="export" :icon="Download">导出名单</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 1 && row.phase !== 'ENDED'" command="cancel" :icon="CircleClose" divided>取消活动</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 3 || (row.status === 1 && !row.signupCount)" command="delete" :icon="Delete" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="search" />
      </div>
    </div>

    <!-- 发布 / 编辑 -->
    <el-drawer v-model="visible" :title="form.id ? '编辑活动' : '发布活动'" size="860px" destroy-on-close class="act-drawer">
      <el-alert v-if="editingReason" type="error" :closable="false" show-icon :title="`驳回原因：${editingReason}`" description="修改后将重新提交审核" class="mb-16" />
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="group">
          <div class="gt"><span>1</span>基本信息</div>
          <el-row :gutter="20">
            <el-col :span="9">
              <el-form-item label="活动封面"><ImageUpload v-model="form.cover" biz-type="cover" shape="cover" width="100%" tip="上传封面（16:9）" /></el-form-item>
            </el-col>
            <el-col :span="15">
              <el-form-item label="活动标题" prop="title"><el-input v-model="form.title" maxlength="40" show-word-limit /></el-form-item>
              <el-form-item label="活动简介" prop="summary"><el-input v-model="form.summary" maxlength="100" show-word-limit placeholder="一句话介绍，会显示在活动卡片上" /></el-form-item>
              <el-form-item label="活动地点" prop="location"><el-input v-model="form.location" :prefix-icon="Location" /></el-form-item>
            </el-col>
          </el-row>
        </div>
        <div class="group">
          <div class="gt"><span>2</span>时间与名额</div>
          <el-form-item label="活动时间" prop="actRange">
            <el-date-picker v-model="form.actRange" type="datetimerange" range-separator="至" start-placeholder="开始时间" end-placeholder="结束时间"
                            value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm" :default-time="[new Date(2000, 1, 1, 14), new Date(2000, 1, 1, 17)]" style="width: 100%" />
          </el-form-item>
          <el-form-item label="报名时间" prop="signupRange">
            <el-date-picker v-model="form.signupRange" type="datetimerange" range-separator="至" start-placeholder="报名开始" end-placeholder="报名截止"
                            value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm" :default-time="[new Date(2000, 1, 1, 8), new Date(2000, 1, 1, 23, 59, 59)]" style="width: 100%" />
            <div class="hint">报名截止时间不能晚于活动开始时间 <el-button link type="primary" size="small" :disabled="!form.actRange" @click="autoSignup">一键设置：提前 7 天开放、前一天截止</el-button></div>
          </el-form-item>
          <el-form-item label="名额限制">
            <el-radio-group v-model="limited" class="mr-12"><el-radio-button :value="false">不限</el-radio-button><el-radio-button :value="true">限制名额</el-radio-button></el-radio-group>
            <el-input-number v-if="limited" v-model="form.maxParticipants" :min="1" :max="5000" /> <span v-if="limited" class="text-3">&nbsp;人</span>
          </el-form-item>
        </div>
        <div class="group">
          <div class="gt"><span>3</span>详情与附件</div>
          <el-form-item label="活动详情"><RichEditor v-model="form.content" height="320px" placeholder="介绍活动内容、流程安排、注意事项等…" /></el-form-item>
          <el-form-item label="活动方案（附件）"><FileUpload v-model:url="form.planFileUrl" v-model:name="form.planFileName" /></el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ form.id ? '保存并重新提交审核' : '提交审核' }}</el-button>
      </template>
    </el-drawer>

    <!-- 发起签到 -->
    <el-dialog v-model="ckVisible" title="发起签到" width="440px">
      <p class="text-2">为「{{ ckRow?.title }}」发起线上签到，生成 6 位签到码和二维码，同学们输入签到码或扫码即可签到。</p>
      <el-form label-width="90px" class="mt-16">
        <el-form-item label="签到时长">
          <el-segmented v-model="duration" :options="[5, 10, 15, 30, 60].map((v) => ({ label: v + ' 分钟', value: v }))" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="goScreen(false)">仅查看签到状态</el-button>
        <el-button type="primary" @click="goScreen(true)"><el-icon><Monitor /></el-icon>&nbsp;开始签到并打开大屏</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="pvVisible" title="活动详情" size="560px"><ActivityPreview v-if="pvRow" :key="pvRow.id" :activity="pvRow" /></el-drawer>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Location, View, Picture, Download, CircleClose, Delete } from '@element-plus/icons-vue'
import { leaderActivityApi, activityApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { ACTIVITY_STATUS, PHASE, toOptions } from '@/constants/dict'
import { timeRange, dayjs } from '@/utils/format'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import ImageUpload from '@/components/ImageUpload.vue'
import FileUpload from '@/components/FileUpload.vue'
import RichEditor from '@/components/RichEditor.vue'
import ActivityPreview from '@/components/ActivityPreview.vue'

const route = useRoute()
const router = useRouter()
const { query, list, total, loading, load, search, reset } = useTable(leaderActivityApi.page)

/* 表单 */
const visible = ref(false)
const saving = ref(false)
const formRef = ref()
const limited = ref(true)
const editingReason = ref('')
const blank = () => ({ id: null, title: '', cover: '', summary: '', content: '', location: '', actRange: null, signupRange: null, maxParticipants: 50, planFileUrl: null, planFileName: null })
const form = reactive(blank())
const F = 'YYYY-MM-DD HH:mm:ss'
const rules = {
  title: [{ required: true, message: '请填写活动标题', trigger: 'blur' }],
  location: [{ required: true, message: '请填写活动地点', trigger: 'blur' }],
  actRange: [{ required: true, message: '请选择活动时间', trigger: 'change' }],
  signupRange: [
    { required: true, message: '请选择报名时间', trigger: 'change' },
    { validator: (_, v, cb) => (!v || !form.actRange || v[1] <= form.actRange[0] ? cb() : cb(new Error('报名截止时间不能晚于活动开始时间'))), trigger: 'change' }
  ]
}
function openForm(row) {
  Object.assign(form, blank())
  editingReason.value = ''
  if (row) {
    Object.assign(form, {
      id: row.id, title: row.title, cover: row.cover, summary: row.summary, location: row.location,
      actRange: [row.startTime, row.endTime], signupRange: [row.signupStart, row.signupEnd],
      maxParticipants: row.maxParticipants || 50, planFileUrl: row.planFileUrl, planFileName: row.planFileName, content: ''
    })
    limited.value = row.maxParticipants > 0
    editingReason.value = row.status === 2 ? row.auditReason : ''
    activityApi.detail(row.id).then((d) => (form.content = d.content || ''))
  } else limited.value = true
  visible.value = true
}
function autoSignup() {
  const s = dayjs(form.actRange[0])
  let start = s.subtract(7, 'day').hour(8).minute(0).second(0)
  if (start.isBefore(dayjs())) start = dayjs().add(10, 'minute').second(0)
  form.signupRange = [start.format(F), s.subtract(1, 'day').hour(23).minute(59).second(59).format(F)]
  formRef.value.validateField('signupRange')
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const d = {
      title: form.title, cover: form.cover || null, summary: form.summary, content: form.content, location: form.location,
      startTime: form.actRange[0], endTime: form.actRange[1], signupStart: form.signupRange[0], signupEnd: form.signupRange[1],
      maxParticipants: limited.value ? form.maxParticipants : 0, planFileUrl: form.planFileUrl, planFileName: form.planFileName
    }
    form.id ? await leaderActivityApi.update(form.id, d) : await leaderActivityApi.create(d)
    ElMessage.success('已提交，等待管理员审核')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}

/* 操作 */
async function remove(row) {
  await ElMessageBox.confirm(`确定删除活动「${row.title}」吗？`, '删除活动', { type: 'warning' })
  await leaderActivityApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}
const pvVisible = ref(false)
const pvRow = ref(null)
async function more(cmd, row) {
  if (cmd === 'view') { pvRow.value = row; pvVisible.value = true }
  if (cmd === 'photos') router.push(`/leader/activities/${row.id}/photos`)
  if (cmd === 'export') leaderActivityApi.exportSignups(row.id, row.title)
  if (cmd === 'delete') remove(row)
  if (cmd === 'cancel') {
    await ElMessageBox.confirm(`取消后已报名的 ${row.signupCount} 位同学将收到通知，此操作不可撤销。确定取消「${row.title}」吗？`, '取消活动', { type: 'error', confirmButtonText: '确定取消活动' })
    await leaderActivityApi.cancel(row.id)
    ElMessage.success('活动已取消')
    load()
  }
}

/* 签到 */
const ckVisible = ref(false)
const ckRow = ref(null)
const duration = ref(10)
const openCheckin = (row) => { ckRow.value = row; ckVisible.value = true }
async function goScreen(start) {
  if (start) await leaderActivityApi.startCheckin(ckRow.value.id, duration.value)
  ckVisible.value = false
  const url = router.resolve(`/leader/activities/${ckRow.value.id}/checkin`).href
  window.open(url, '_blank')
}

onMounted(() => { if (route.query.create) openForm() })
</script>

<style scoped lang="scss">
.act { display: flex; align-items: center; gap: 12px; min-width: 0; .thumb { width: 80px; flex-shrink: 0; } .ab { min-width: 0; }
  .n { font-weight: 600; } .s { font-size: 12px; color: var(--c-text-3); display: flex; align-items: center; gap: 3px; margin-top: 2px; }
  .reject { font-size: 12px; color: var(--c-danger); margin-top: 2px; max-width: 200px; } }
.small { font-size: 12px; }
.group { padding: 18px 20px 4px; border-radius: 16px; background: var(--c-card-2); margin-bottom: 16px;
  .gt { display: flex; align-items: center; gap: 10px; font-weight: 700; margin-bottom: 14px;
    span { width: 24px; height: 24px; border-radius: 8px; background: var(--c-grad); color: #fff; font-size: 13px; display: flex; align-items: center; justify-content: center; } } }
.hint { font-size: 12px; color: var(--c-text-3); margin-top: 4px; display: flex; align-items: center; gap: 8px; }
.mr-12 { margin-right: 12px; }
</style>

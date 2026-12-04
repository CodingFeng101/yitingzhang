<template>
  <div class="admin-page">
    <div v-if="a" class="card head">
      <CoverImg :src="a.cover" :seed="a.title" ratio="16 / 10" radius="12px" class="cover" />
      <div class="info">
        <el-button link class="back" @click="router.push('/leader/activities')"><el-icon><ArrowLeft /></el-icon>&nbsp;返回活动列表</el-button>
        <h2>{{ a.title }} <StatusTag type="phase" :value="a.phase" /></h2>
        <div class="meta"><span><el-icon><Clock /></el-icon>{{ timeRange(a.startTime, a.endTime) }}</span><span><el-icon><Location /></el-icon>{{ a.location }}</span></div>
      </div>
      <div class="stats">
        <div class="st"><b class="num">{{ a.signupCount }}</b><span>报名人数{{ a.maxParticipants ? ' / ' + a.maxParticipants : '' }}</span></div>
        <div class="st"><b class="num ok">{{ a.checkedInCount }}</b><span>已签到</span></div>
        <el-progress type="circle" :percentage="rate" :width="76" :stroke-width="8" color="#22C55E"><template #default><b class="num">{{ rate }}%</b><div class="pl">签到率</div></template></el-progress>
      </div>
    </div>

    <div class="card table-card">
      <div class="table-toolbar">
        <div class="flex gap-12">
          <el-input v-model="query.keyword" placeholder="姓名 / 学号" clearable style="width: 200px" :prefix-icon="Search" @keyup.enter="search" @clear="search" />
          <el-segmented v-model="ck" :options="[{ label: '全部', value: '' }, { label: '已签到', value: 1 }, { label: '未签到', value: 0 }]" @change="(v) => { query.checkedIn = v === '' ? undefined : v; search() }" />
        </div>
        <div class="flex gap-8">
          <el-button :icon="Monitor" :disabled="a?.phase === 'ENDED'" @click="openScreen">签到大屏</el-button>
          <el-button type="primary" :icon="Download" :loading="exporting" @click="doExport">导出 Excel</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column type="index" label="#" width="56" :index="(i) => (query.pageNum - 1) * query.pageSize + i + 1" />
        <el-table-column label="姓名" min-width="150">
          <template #default="{ row }"><div class="u"><UserAvatar :src="row.avatar" :name="row.realName" :size="32" /><div><div class="n">{{ row.realName }}</div><div class="s">{{ row.studentNo }}</div></div></div></template>
        </el-table-column>
        <el-table-column label="学院 / 专业" min-width="180" show-overflow-tooltip><template #default="{ row }">{{ row.college }}<span class="text-3"> / {{ row.major }}</span></template></el-table-column>
        <el-table-column prop="phone" label="手机" width="130" />
        <el-table-column label="报名时间" width="150"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip><template #default="{ row }">{{ row.remark || '-' }}</template></el-table-column>
        <el-table-column label="签到" width="170">
          <template #default="{ row }">
            <template v-if="row.checkedIn">
              <el-tag type="success" round effect="light"><el-icon><Select /></el-icon> {{ row.checkinType === 2 ? '补签' : '已签到' }}</el-tag>
              <div class="s">{{ fmt(row.checkinTime, 'MM-DD HH:mm') }}</div>
            </template>
            <el-tag v-else type="info" round effect="plain">未签到</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.checkedIn" link type="primary" :disabled="!['ONGOING', 'ENDED', 'SIGNUP_CLOSED'].includes(a?.phase)" @click="manual(row)">手动补签</el-button>
            <span v-else class="text-3">-</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50, 100]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="search" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Download, Monitor } from '@element-plus/icons-vue'
import { leaderActivityApi, activityApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { fmt, timeRange } from '@/utils/format'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const a = ref(null)
const ck = ref('')
const exporting = ref(false)
const { query, list, total, loading, load, search } = useTable((q) => leaderActivityApi.signups(id, q), {}, { pageSize: 20 })
const rate = computed(() => (a.value?.signupCount ? Math.round((a.value.checkedInCount / a.value.signupCount) * 100) : 0))

const loadAct = async () => (a.value = await activityApi.detail(id))
async function manual(row) {
  await ElMessageBox.confirm(`确定为 ${row.realName} 手动补签吗？`, '手动补签', { type: 'info' })
  await leaderActivityApi.manualCheckin(row.id)
  ElMessage.success('补签成功')
  load(); loadAct()
}
async function doExport() {
  exporting.value = true
  try { await leaderActivityApi.exportSignups(id, a.value?.title) } finally { exporting.value = false }
}
const openScreen = () => window.open(router.resolve(`/leader/activities/${id}/checkin`).href, '_blank')
onMounted(loadAct)
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; gap: 20px; padding: 18px 24px;
  .cover { width: 150px; flex-shrink: 0; }
  .info { flex: 1; min-width: 0; .back { color: var(--c-text-3); padding: 0; height: auto; }
    h2 { font-size: 20px; font-weight: 800; margin-top: 6px; display: flex; align-items: center; gap: 10px; }
    .meta { display: flex; gap: 18px; margin-top: 8px; font-size: 13px; color: var(--c-text-2); span { display: inline-flex; align-items: center; gap: 5px; } } }
  .stats { display: flex; align-items: center; gap: 28px;
    .st { text-align: center; b { display: block; font-size: 28px; color: var(--c-primary); } b.ok { color: var(--c-success); } span { font-size: 12px; color: var(--c-text-3); } }
    .pl { font-size: 11px; color: var(--c-text-3); } } }
.u { display: flex; align-items: center; gap: 10px; } .n { font-weight: 600; } .s { font-size: 12px; color: var(--c-text-3); margin-top: 2px; }
@media (max-width: 1000px) { .head { flex-wrap: wrap; } }
</style>

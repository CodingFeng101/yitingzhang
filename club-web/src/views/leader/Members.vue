<template>
  <div class="admin-page">
    <div class="card table-card">
      <el-tabs v-model="tab" @tab-change="onTab">
        <el-tab-pane name="joined">
          <template #label><span>已加入成员 <el-tag size="small" round>{{ counts.joined }}</el-tag></span></template>
        </el-tab-pane>
        <el-tab-pane name="pending">
          <template #label><span>入社申请 <el-tag size="small" type="danger" round effect="dark" v-if="counts.pending">{{ counts.pending }}</el-tag></span></template>
        </el-tab-pane>
        <el-tab-pane name="rejected" label="已驳回" />
      </el-tabs>

      <div class="table-toolbar">
        <div class="flex gap-12">
          <el-input v-model="query.keyword" placeholder="姓名 / 学号" clearable style="width: 200px" :prefix-icon="Search" @keyup.enter="search" @clear="search" />
          <el-select v-if="tab === 'joined'" v-model="query.position" placeholder="全部职务" clearable style="width: 130px" @change="search">
            <el-option v-for="p in POSITIONS" :key="p" :label="p" :value="p" />
          </el-select>
        </div>
        <div class="flex gap-8">
          <template v-if="tab === 'pending' && selected.length">
            <el-button type="success" :icon="Check" @click="batch(1)">批量通过 ({{ selected.length }})</el-button>
            <el-button type="danger" plain :icon="Close" @click="batch(2)">批量驳回</el-button>
          </template>
          <el-button v-if="tab === 'joined'" :icon="Download" :loading="exporting" @click="doExport">导出成员名单</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" stripe @selection-change="(v) => (selected = v)">
        <el-table-column v-if="tab === 'pending'" type="selection" width="44" />
        <el-table-column label="成员" min-width="180">
          <template #default="{ row }">
            <div class="u"><UserAvatar :src="row.avatar" :name="row.realName" :size="36" />
              <div><div class="n">{{ row.realName }} <el-icon v-if="row.gender" :color="row.gender === 1 ? '#3B82F6' : '#EC4899'"><component :is="row.gender === 1 ? 'Male' : 'Female'" /></el-icon></div><div class="s">{{ row.studentNo }}</div></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="学院 / 专业" min-width="180" show-overflow-tooltip><template #default="{ row }">{{ row.college }}<span class="text-3"> / {{ row.major }}</span></template></el-table-column>
        <el-table-column prop="phone" label="手机" width="130" />
        <el-table-column v-if="tab === 'joined'" label="职务" width="150">
          <template #default="{ row }">
            <span v-if="row.position === '社长'" class="lead">社长</span>
            <el-select v-else :model-value="row.position" size="small" style="width: 110px" @change="(v) => setPos(row, v)">
              <el-option v-for="p in POSITIONS.filter((x) => x !== '社长')" :key="p" :label="p" :value="p" />
            </el-select>
          </template>
        </el-table-column>
        <el-table-column v-if="tab !== 'joined'" prop="applyReason" label="申请理由" min-width="200" show-overflow-tooltip />
        <el-table-column :label="tab === 'joined' ? '入社时间' : '申请时间'" width="160">
          <template #default="{ row }">{{ fmt(tab === 'joined' ? row.joinTime : row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="tab === 'pending'">
              <el-button link type="success" @click="audit(row, 1)">通过</el-button>
              <el-button link type="danger" @click="audit(row, 2)">驳回</el-button>
            </template>
            <el-button v-else-if="tab === 'joined' && row.position !== '社长'" link type="danger" @click="remove(row)">移除</el-button>
            <span v-else class="text-3">-</span>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="search" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Check, Close, Download } from '@element-plus/icons-vue'
import { leaderClubApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { POSITIONS } from '@/constants/dict'
import { fmt } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const STATUS = { joined: 1, pending: 0, rejected: 2 }
const tab = ref(route.query.tab === 'pending' ? 'pending' : 'joined')
const selected = ref([])
const exporting = ref(false)
const counts = reactive({ joined: 0, pending: 0 })
const { query, list, total, loading, load, search } = useTable(leaderClubApi.members, { status: STATUS[tab.value] })

async function loadCounts() {
  const [a, b] = await Promise.all([leaderClubApi.members({ status: 1, pageSize: 1 }), leaderClubApi.members({ status: 0, pageSize: 1 })])
  counts.joined = a.total
  counts.pending = b.total
}
function onTab(t) {
  query.status = STATUS[t]
  query.position = undefined
  selected.value = []
  search()
}
const refresh = () => { load(); loadCounts() }
async function audit(row, status) {
  if (status === 2) await ElMessageBox.confirm(`确定驳回 ${row.realName} 的入社申请吗？`, '驳回申请', { type: 'warning' })
  await leaderClubApi.auditMember(row.id, status)
  ElMessage.success(status === 1 ? `已通过，欢迎 ${row.realName} 加入！` : '已驳回')
  refresh()
}
async function batch(status) {
  await ElMessageBox.confirm(`确定${status === 1 ? '通过' : '驳回'}选中的 ${selected.value.length} 条申请吗？`, '批量操作', { type: 'warning' })
  for (const m of selected.value) await leaderClubApi.auditMember(m.id, status)
  ElMessage.success('批量操作完成')
  refresh()
}
async function setPos(row, position) {
  await leaderClubApi.setPosition(row.id, position)
  row.position = position
  ElMessage.success(`已将 ${row.realName} 设为${position}`)
}
async function remove(row) {
  await ElMessageBox.confirm(`确定将 ${row.realName} 移出社团吗？对方会收到通知。`, '移除成员', { type: 'error', confirmButtonText: '移除' })
  await leaderClubApi.removeMember(row.id)
  ElMessage.success('已移除')
  refresh()
}
async function doExport() {
  exporting.value = true
  try { await leaderClubApi.exportMembers() } finally { exporting.value = false }
}
onMounted(loadCounts)
</script>

<style scoped>
.u { display: flex; align-items: center; gap: 10px; }
.n { font-weight: 600; display: flex; align-items: center; gap: 4px; }
.s { font-size: 12px; color: var(--c-text-3); }
.lead { font-size: 12px; padding: 2px 12px; border-radius: 999px; background: linear-gradient(135deg, #F59E0B, #F97316); color: #fff; }
</style>

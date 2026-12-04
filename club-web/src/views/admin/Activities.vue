<template>
  <div class="admin-page">
    <div class="card search-card">
      <el-form :model="query" inline>
        <el-form-item label="关键字"><el-input v-model="query.keyword" placeholder="活动名称 / 地点" clearable style="width: 200px" @keyup.enter="search" /></el-form-item>
        <el-form-item label="社团">
          <el-select v-model="query.clubId" placeholder="全部" clearable filterable style="width: 160px">
            <el-option v-for="c in clubs" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 110px">
            <el-option v-for="o in toOptions(ACTIVITY_STATUS)" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="阶段">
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
      <div class="table-toolbar"><span class="title">活动列表 <span class="text-3">（共 {{ total }} 个）</span></span></div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="活动" min-width="260">
          <template #default="{ row }">
            <div class="act">
              <CoverImg :src="row.cover" :seed="row.title" ratio="16 / 10" radius="8px" class="thumb" />
              <div class="ab"><div class="n ellipsis">{{ row.title }}</div><div class="s">{{ row.clubName }}</div></div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="活动时间" min-width="170"><template #default="{ row }">{{ timeRange(row.startTime, row.endTime) }}</template></el-table-column>
        <el-table-column prop="location" label="地点" min-width="120" show-overflow-tooltip />
        <el-table-column label="报名进度" width="150">
          <template #default="{ row }">
            <el-progress :percentage="row.maxParticipants ? Math.min(100, Math.round((row.signupCount / row.maxParticipants) * 100)) : 100" :stroke-width="6" :show-text="false" />
            <span class="text-3 small">{{ row.signupCount }} / {{ row.maxParticipants || '不限' }} · 签到 {{ row.checkedInCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100"><template #default="{ row }"><StatusTag type="activity" :value="row.status" /></template></el-table-column>
        <el-table-column label="阶段" width="110"><template #default="{ row }"><StatusTag type="phase" :value="row.phase" /></template></el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="detail(row)">详情</el-button>
            <el-button v-if="row.status === 0" link type="warning" @click="router.push('/admin/activity-audit')">去审核</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="活动详情" size="560px">
      <ActivityPreview v-if="cur" :key="cur.id" :activity="cur" />
    </el-drawer>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { adminActivityApi, adminClubApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { ACTIVITY_STATUS, PHASE, toOptions } from '@/constants/dict'
import { timeRange } from '@/utils/format'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import ActivityPreview from '@/components/ActivityPreview.vue'

const router = useRouter()
const clubs = ref([])
const { query, list, total, loading, load, search, reset } = useTable(adminActivityApi.page)
const drawer = ref(false)
const cur = ref(null)
const detail = (row) => { cur.value = row; drawer.value = true }
async function remove(row) {
  await ElMessageBox.confirm(`确定删除活动「${row.title}」吗？删除后门户和统计中将不再展示。`, '删除活动', { type: 'error', confirmButtonText: '删除' })
  await adminActivityApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}
onMounted(async () => (clubs.value = (await adminClubApi.page({ pageSize: 200, status: 1 })).records))
</script>

<style scoped lang="scss">
.act { display: flex; align-items: center; gap: 12px; min-width: 0; .thumb { width: 72px; flex-shrink: 0; } .ab { min-width: 0; } .n { font-weight: 600; } .s { font-size: 12px; color: var(--c-text-3); } }
.small { font-size: 12px; }
</style>

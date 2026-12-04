<template>
  <div class="dash">
    <div class="welcome card">
      <div>
        <h2>{{ greeting() }}，{{ userStore.user?.realName }} 👋</h2>
        <p>今天是 {{ dayjs().format('YYYY年M月D日 dddd') }}，欢迎回到社团管理中心</p>
        <div class="todo">
          <div class="td" :class="{ hot: o.pendingClubCount }" @click="router.push('/admin/club-audit')">
            <el-icon><Stamp /></el-icon><b>{{ o.pendingClubCount ?? 0 }}</b> 个社团待审核
          </div>
          <div class="td" :class="{ hot: o.pendingActivityCount }" @click="router.push('/admin/activity-audit')">
            <el-icon><DocumentChecked /></el-icon><b>{{ o.pendingActivityCount ?? 0 }}</b> 个活动待审核
          </div>
        </div>
      </div>
      <svg class="illus" viewBox="0 0 220 140" fill="none">
        <rect x="20" y="30" width="120" height="90" rx="14" fill="#fff" opacity=".18" />
        <rect x="34" y="78" width="14" height="30" rx="4" fill="#fff" opacity=".8" /><rect x="56" y="62" width="14" height="46" rx="4" fill="#fff" opacity=".8" />
        <rect x="78" y="70" width="14" height="38" rx="4" fill="#fff" opacity=".8" /><rect x="100" y="48" width="14" height="60" rx="4" fill="#fff" />
        <circle cx="170" cy="56" r="30" fill="#fff" opacity=".2" /><path d="M170 26a30 30 0 0 1 30 30h-30z" fill="#fff" opacity=".85" />
        <path d="M34 52l22-10 22 8 22-14" stroke="#FFD56B" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" />
      </svg>
    </div>

    <el-row :gutter="16">
      <el-col v-for="c in cards" :key="c.title" :xs="12" :sm="8" :lg="4">
        <StatCard v-bind="c" solid class="mb-16" />
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :lg="16">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">活动与报名趋势</div><span class="text-3">近 6 个月</span></div>
          <BaseChart :option="trendOpt" height="320px" />
        </div>
      </el-col>
      <el-col :lg="8">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">社团分类分布</div></div>
          <BaseChart :option="catOpt" height="320px" />
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :lg="10">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">社团人数排行</div><span class="text-3">TOP 10</span></div>
          <BaseChart :option="rankOpt" height="340px" />
        </div>
      </el-col>
      <el-col :lg="14">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">活动报名 / 签到排行</div><span class="text-3">TOP 10</span></div>
          <BaseChart :option="signupOpt" height="340px" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { statsApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { greeting, dayjs, percent } from '@/utils/format'
import StatCard from '@/components/StatCard.vue'
import BaseChart from '@/components/BaseChart.vue'

const router = useRouter()
const userStore = useUserStore()
const o = ref({})
const trend = ref([])
const cats = ref([])
const rank = ref([])
const signups = ref([])

const cards = computed(() => [
  { title: '注册用户', value: o.value.userCount, icon: 'User', color: '#5B6CFF', color2: '#8E6CFF', desc: `今日新增 ${o.value.todayNewUserCount ?? 0}` },
  { title: '正常社团', value: o.value.clubCount, icon: 'OfficeBuilding', color: '#06B6D4', color2: '#3B82F6', desc: `负责人 ${o.value.leaderCount ?? 0} 位` },
  { title: '已发布活动', value: o.value.activityCount, icon: 'Calendar', color: '#22C55E', color2: '#10B981', desc: '累计' },
  { title: '报名人次', value: o.value.signupCount, icon: 'Tickets', color: '#F59E0B', color2: '#F97316', desc: '累计' },
  { title: '签到率', value: (o.value.checkinRate || 0) * 100, decimals: 1, suffix: '%', icon: 'Select', color: '#EC4899', color2: '#A855F7', desc: '已结束活动' },
  { title: '学生人数', value: o.value.studentCount, icon: 'School', color: '#8E6CFF', color2: '#5B6CFF', desc: '不含负责人' }
])

const trendOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['活动数', '报名人次'], top: 0, right: 0 },
  grid: { left: 40, right: 40, top: 40, bottom: 30 },
  xAxis: { type: 'category', data: trend.value.map((t) => t.month) },
  yAxis: [{ type: 'value', name: '活动', minInterval: 1 }, { type: 'value', name: '人次', splitLine: { show: false } }],
  series: [
    { name: '活动数', type: 'bar', barWidth: 22, data: trend.value.map((t) => t.activityCount),
      itemStyle: { borderRadius: [8, 8, 0, 0], color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: '#8E6CFF' }, { offset: 1, color: '#5B6CFF' }] } } },
    { name: '报名人次', type: 'line', yAxisIndex: 1, smooth: true, symbolSize: 8, data: trend.value.map((t) => t.signupCount),
      lineStyle: { width: 3, color: '#22C55E' }, itemStyle: { color: '#22C55E' },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(34,197,94,.25)' }, { offset: 1, color: 'rgba(34,197,94,0)' }] } } }
  ]
}))
const catOpt = computed(() => ({
  tooltip: { trigger: 'item', formatter: (p) => `${p.name}<br/>社团 ${p.value} 个 · 成员 ${p.data.memberCount} 人` },
  legend: { bottom: 0, icon: 'circle', itemWidth: 8 },
  series: [{
    type: 'pie', radius: ['48%', '72%'], center: ['50%', '44%'], itemStyle: { borderRadius: 8, borderColor: 'transparent', borderWidth: 3 },
    label: { show: true, formatter: '{b}\n{c}', fontSize: 12 },
    data: cats.value.map((c) => ({ name: c.name, value: c.clubCount, memberCount: c.memberCount })),
    color: ['#5B6CFF', '#EC4899', '#F97316', '#22C55E', '#06B6D4', '#A855F7']
  }]
}))
const rankOpt = computed(() => {
  const d = [...rank.value].reverse()
  return {
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    grid: { left: 110, right: 40, top: 10, bottom: 20 },
    xAxis: { type: 'value', minInterval: 1 },
    yAxis: { type: 'category', data: d.map((r) => r.name), axisLabel: { width: 100, overflow: 'truncate' } },
    series: [{ type: 'bar', barWidth: 14, data: d.map((r) => r.memberCount), label: { show: true, position: 'right' },
      itemStyle: { borderRadius: 7, color: { type: 'linear', x: 0, y: 0, x2: 1, y2: 0, colorStops: [{ offset: 0, color: '#06B6D4' }, { offset: 1, color: '#5B6CFF' }] } } }]
  }
})
const signupOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' },
    formatter: (ps) => `${signups.value[ps[0].dataIndex]?.title}<br/>${ps.map((p) => `${p.marker}${p.seriesName}：${p.value}`).join('<br/>')}<br/>签到率：${percent(ps[1]?.value / (ps[0]?.value || 1), 1)}` },
  legend: { data: ['报名', '签到'], top: 0, right: 0 },
  grid: { left: 40, right: 20, top: 40, bottom: 60 },
  xAxis: { type: 'category', data: signups.value.map((s) => s.title), axisLabel: { interval: 0, rotate: 28, width: 90, overflow: 'truncate' } },
  yAxis: { type: 'value', minInterval: 1 },
  series: [
    { name: '报名', type: 'bar', barGap: '10%', barWidth: 14, data: signups.value.map((s) => s.signupCount), itemStyle: { borderRadius: [6, 6, 0, 0], color: '#5B6CFF' } },
    { name: '签到', type: 'bar', barWidth: 14, data: signups.value.map((s) => s.checkedInCount), itemStyle: { borderRadius: [6, 6, 0, 0], color: '#22C55E' } }
  ]
}))

onMounted(async () => {
  const [a, b, c, d, e] = await Promise.all([
    statsApi.adminOverview(), statsApi.activityTrend(6), statsApi.categoryDistribution(), statsApi.clubMemberRank(10), statsApi.activitySignupRank(10)
  ])
  o.value = a; trend.value = b; cats.value = c; rank.value = d; signups.value = e
})
</script>

<style scoped lang="scss">
.welcome { display: flex; justify-content: space-between; align-items: center; padding: 26px 32px; margin-bottom: 16px; border: none; overflow: hidden; position: relative;
  background: linear-gradient(120deg, #5B6CFF 0%, #8E6CFF 60%, #B07CFF 100%); color: #fff;
  h2 { font-size: 24px; font-weight: 800; } p { opacity: 0.85; margin-top: 6px; }
  .todo { display: flex; gap: 12px; margin-top: 18px; flex-wrap: wrap; }
  .td { display: inline-flex; align-items: center; gap: 6px; padding: 8px 16px; border-radius: 999px; background: rgba(255,255,255,.16); cursor: pointer; font-size: 14px; transition: background 0.2s;
    b { font-size: 18px; } &:hover { background: rgba(255,255,255,.28); }
    &.hot { background: rgba(255,255,255,.95); color: #EF4444; } }
  .illus { width: 220px; flex-shrink: 0; }
}
.chart-card { padding: 18px 20px 10px; .ch { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; font-size: 12px; } }
@media (max-width: 768px) { .welcome .illus { display: none; } }
</style>

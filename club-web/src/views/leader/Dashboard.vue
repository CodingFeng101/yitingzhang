<template>
  <div class="dash">
    <div v-if="club" class="banner card">
      <CoverImg :src="club.cover" :seed="club.name + 'cover'" ratio="auto" class="bg" />
      <div class="shade" />
      <div class="inner">
        <img :src="club.logo || genLogo(club.name, club.name)" class="logo" />
        <div class="info">
          <h2>{{ club.name }} <StatusTag type="club" :value="club.status" effect="dark" size="small" /></h2>
          <p>{{ greeting() }}，{{ userStore.user?.realName }}社长 · {{ club.intro }}</p>
        </div>
        <div class="btns">
          <el-button round @click="router.push('/leader/activities?create=1')"><el-icon><Plus /></el-icon>&nbsp;发布活动</el-button>
          <el-button round @click="router.push('/leader/notices')"><el-icon><Notification /></el-icon>&nbsp;发布公告</el-button>
          <el-button round @click="router.push(`/portal/clubs/${club.id}`)"><el-icon><View /></el-icon>&nbsp;社团主页</el-button>
        </div>
      </div>
    </div>
    <el-alert v-if="club?.status === 3" type="error" show-icon :closable="false" title="社团已被管理员停用，暂时无法进行管理操作，如有疑问请联系校团委。" class="mb-16" />

    <el-row :gutter="16">
      <el-col v-for="c in cards" :key="c.title" :xs="12" :sm="8" :lg="4">
        <StatCard v-bind="c" class="mb-16 clickable" @click="c.to && router.push(c.to)" />
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :lg="16">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">各活动报名与签到</div><span class="text-3">最近 10 个已发布活动</span></div>
          <BaseChart :option="actOpt" height="330px" />
        </div>
      </el-col>
      <el-col :lg="8">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">职务分布</div></div>
          <BaseChart :option="posOpt" height="330px" />
        </div>
      </el-col>
    </el-row>
    <el-row :gutter="16">
      <el-col :lg="14">
        <div class="card chart-card mb-16">
          <div class="ch"><div class="section-title">成员增长趋势</div><span class="text-3">近 6 个月</span></div>
          <BaseChart :option="trendOpt" height="300px" />
        </div>
      </el-col>
      <el-col :lg="10">
        <div class="card chart-card mb-16 pending">
          <div class="ch">
            <div class="section-title">待审批入社申请</div>
            <el-link type="primary" underline="never" @click="router.push('/leader/members?tab=pending')">全部 <el-icon><ArrowRight /></el-icon></el-link>
          </div>
          <div v-for="m in pending" :key="m.id" class="pm">
            <UserAvatar :src="m.avatar" :name="m.realName" :size="38" />
            <div class="pb"><div class="pn">{{ m.realName }} <span class="text-3">{{ m.college }}</span></div><div class="pr ellipsis">{{ m.applyReason }}</div></div>
            <el-button circle type="success" plain size="small" :icon="Check" @click="audit(m, 1)" />
            <el-button circle type="danger" plain size="small" :icon="Close" @click="audit(m, 2)" />
          </div>
          <EmptyState v-if="!pending.length" text="没有待审批的申请" compact />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { Check, Close } from '@element-plus/icons-vue'
import { statsApi, leaderClubApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { genLogo } from '@/utils/placeholder'
import { greeting, percent } from '@/utils/format'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import StatCard from '@/components/StatCard.vue'
import BaseChart from '@/components/BaseChart.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
const userStore = useUserStore()
const club = ref(null)
const o = ref({})
const acts = ref([])
const trend = ref([])
const positions = ref([])
const pending = ref([])

const cards = computed(() => [
  { title: '社团成员', value: o.value.memberCount, icon: 'User', color: '#5B6CFF', color2: '#8E6CFF', to: '/leader/members' },
  { title: '待审批', value: o.value.pendingMemberCount, icon: 'Bell', color: '#F59E0B', color2: '#F97316', to: '/leader/members?tab=pending' },
  { title: '已发布活动', value: o.value.activityCount, icon: 'Calendar', color: '#22C55E', color2: '#10B981', desc: `${o.value.pendingActivityCount ?? 0} 个待审核`, to: '/leader/activities' },
  { title: '累计报名', value: o.value.signupTotal, icon: 'Tickets', color: '#06B6D4', color2: '#3B82F6' },
  { title: '签到率', value: (o.value.checkinRate || 0) * 100, decimals: 1, suffix: '%', icon: 'Select', color: '#EC4899', color2: '#A855F7' },
  { title: '平均评分', value: o.value.avgRating || 0, decimals: 1, suffix: '分', icon: 'StarFilled', color: '#F59E0B', color2: '#FACC15' }
])
const actOpt = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' },
    formatter: (ps) => { const a = acts.value[ps[0].dataIndex]; return `${a.title}<br/>报名 ${a.signupCount}${a.maxParticipants ? ' / ' + a.maxParticipants : ''}<br/>签到 ${a.checkedInCount}（${percent(a.checkedInCount / (a.signupCount || 1), 1)}）` } },
  legend: { data: ['报名', '签到'], top: 0, right: 0 },
  grid: { left: 40, right: 20, top: 40, bottom: 60 },
  xAxis: { type: 'category', data: acts.value.map((a) => a.title), axisLabel: { interval: 0, rotate: 25, width: 90, overflow: 'truncate' } },
  yAxis: { type: 'value', minInterval: 1 },
  series: [
    { name: '报名', type: 'bar', barWidth: 16, data: acts.value.map((a) => a.signupCount),
      itemStyle: { borderRadius: [6, 6, 0, 0], color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: '#8E6CFF' }, { offset: 1, color: '#5B6CFF' }] } } },
    { name: '签到', type: 'line', smooth: true, symbolSize: 8, data: acts.value.map((a) => a.checkedInCount), lineStyle: { width: 3, color: '#22C55E' }, itemStyle: { color: '#22C55E' } }
  ]
}))
const posOpt = computed(() => ({
  tooltip: { trigger: 'item' },
  legend: { bottom: 0, icon: 'circle', itemWidth: 8 },
  series: [{ type: 'pie', radius: ['45%', '70%'], center: ['50%', '45%'], roseType: 'radius', itemStyle: { borderRadius: 8 },
    label: { formatter: '{b} {c}' }, data: positions.value.map((p) => ({ name: p.position, value: p.count })),
    color: ['#F97316', '#5B6CFF', '#22C55E', '#06B6D4', '#A855F7'] }]
}))
const trendOpt = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['新增成员', '成员总数'], top: 0, right: 0 },
  grid: { left: 40, right: 40, top: 40, bottom: 30 },
  xAxis: { type: 'category', data: trend.value.map((t) => t.month), boundaryGap: false },
  yAxis: [{ type: 'value', minInterval: 1 }, { type: 'value', minInterval: 1, splitLine: { show: false } }],
  series: [
    { name: '新增成员', type: 'bar', barWidth: 18, data: trend.value.map((t) => t.newCount), itemStyle: { borderRadius: [6, 6, 0, 0], color: '#06B6D4' } },
    { name: '成员总数', type: 'line', yAxisIndex: 1, smooth: true, data: trend.value.map((t) => t.totalCount), lineStyle: { width: 3, color: '#8E6CFF' }, itemStyle: { color: '#8E6CFF' },
      areaStyle: { color: { type: 'linear', x: 0, y: 0, x2: 0, y2: 1, colorStops: [{ offset: 0, color: 'rgba(142,108,255,.3)' }, { offset: 1, color: 'rgba(142,108,255,0)' }] } } }
  ]
}))

async function loadPending() {
  pending.value = (await leaderClubApi.members({ status: 0, pageSize: 5 })).records
}
async function audit(m, status) {
  await leaderClubApi.auditMember(m.id, status)
  ElMessage.success(status === 1 ? `已通过 ${m.realName} 的申请` : '已驳回')
  loadPending()
  o.value = await statsApi.leaderOverview()
}
onMounted(async () => {
  const [c, ov, a, t, p] = await Promise.all([
    leaderClubApi.myClub(), statsApi.leaderOverview(), statsApi.leaderActivitySignups(10), statsApi.leaderMemberTrend(6), statsApi.leaderPositions()
  ])
  club.value = c; o.value = ov; acts.value = a; trend.value = t; positions.value = p
  loadPending()
})
</script>

<style scoped lang="scss">
.banner { position: relative; overflow: hidden; height: 150px; margin-bottom: 16px; border: none; color: #fff;
  .bg { position: absolute; inset: 0; height: 100%; }
  .shade { position: absolute; inset: 0; background: linear-gradient(90deg, rgba(15,18,40,.85), rgba(15,18,40,.35)); }
  .inner { position: relative; height: 100%; display: flex; align-items: center; gap: 20px; padding: 0 28px; }
  .logo { width: 80px; height: 80px; border-radius: 20px; border: 3px solid rgba(255,255,255,.85); }
  .info { flex: 1; min-width: 0; h2 { font-size: 24px; font-weight: 800; display: flex; align-items: center; gap: 10px; } p { opacity: 0.85; margin-top: 6px; } }
  .btns { display: flex; gap: 8px; flex-wrap: wrap;
    .el-button { background: rgba(255,255,255,.15); color: #fff; border-color: rgba(255,255,255,.3); backdrop-filter: blur(6px); &:hover { background: rgba(255,255,255,.28); } } }
}
.clickable { cursor: pointer; }
.chart-card { padding: 18px 20px 10px; .ch { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; font-size: 12px; } }
.pending { min-height: 360px; }
.pm { display: flex; align-items: center; gap: 12px; padding: 12px 0; border-bottom: 1px dashed var(--c-border); &:last-of-type { border: none; }
  .pb { flex: 1; min-width: 0; } .pn { font-weight: 600; font-size: 14px; span { font-weight: 400; font-size: 12px; } } .pr { font-size: 12px; color: var(--c-text-3); margin-top: 3px; } }
@media (max-width: 900px) { .banner { height: auto; .inner { flex-wrap: wrap; padding: 20px; } } }
</style>

<template>
  <div class="page-container me-page">
    <div class="profile card">
      <div class="pbg" />
      <div class="pinner">
        <UserAvatar :src="user?.avatar" :name="user?.realName" :size="96" class="avatar" />
        <div class="pinfo">
          <div class="name">{{ user?.realName }} <StatusTag type="role" :value="user?.role" size="small" /></div>
          <div class="line">
            <span><el-icon><Postcard /></el-icon>{{ user?.studentNo || '-' }}</span>
            <span><el-icon><School /></el-icon>{{ user?.college || '未填写学院' }} {{ user?.major ? '· ' + user.major : '' }}</span>
          </div>
          <div class="bio">{{ user?.bio || '这个人很懒，还没有写个人简介～' }}</div>
        </div>
        <div class="pstats">
          <div><b class="num">{{ stats.joinedClubCount ?? 0 }}</b><span>加入社团</span></div>
          <div><b class="num">{{ stats.signupCount ?? 0 }}</b><span>报名活动</span></div>
          <div><b class="num">{{ stats.checkedInCount ?? 0 }}</b><span>签到次数</span></div>
          <div><b class="num">{{ stats.commentCount ?? 0 }}</b><span>发表评价</span></div>
        </div>
      </div>
    </div>

    <div class="card tabs-card">
      <el-tabs v-model="tab">
        <el-tab-pane name="clubs">
          <template #label><span class="tl"><el-icon><OfficeBuilding /></el-icon>我的社团</span></template>
          <div v-loading="clubLoading" class="clubs">
            <div v-for="c in clubs" :key="c.id" class="club-row" @click="router.push(`/portal/clubs/${c.id}`)">
              <img :src="c.logo || genLogo(c.name, c.name)" />
              <div class="cb">
                <div class="cn">{{ c.name }} <span class="pos" :class="{ lead: c.position === '社长' }">{{ c.position }}</span></div>
                <div class="cs">{{ c.categoryName }} · {{ c.memberCount }} 名成员 · {{ fmtDate(c.joinTime) }} 加入</div>
              </div>
              <el-icon><ArrowRight /></el-icon>
            </div>
            <EmptyState v-if="!clubLoading && !clubs.length" text="还没有加入任何社团">
              <el-button type="primary" round @click="router.push('/portal/clubs')">去社团广场看看</el-button>
            </EmptyState>
          </div>
        </el-tab-pane>

        <el-tab-pane name="signups">
          <template #label><span class="tl"><el-icon><Tickets /></el-icon>我的报名</span></template>
          <el-segmented v-model="sQuery.phase" :options="phaseOpts" class="mb-16" @change="sSearch" />
          <div v-loading="sLoading" class="signups">
            <div v-for="a in sList" :key="a.id" class="srow" @click="router.push(`/portal/activities/${a.id}`)">
              <CoverImg :src="a.cover" :seed="a.title" :text="a.title" ratio="16 / 10" radius="10px" class="scover" />
              <div class="sb">
                <div class="st">{{ a.title }}</div>
                <div class="sm"><el-icon><Clock /></el-icon>{{ timeRange(a.startTime, a.endTime) }}<el-icon><Location /></el-icon>{{ a.location }}</div>
                <div class="sm2">{{ a.clubName }} · 报名于 {{ fmt(a.signupTime) }}</div>
              </div>
              <div class="sr">
                <StatusTag v-if="a.status === 1" type="phase" :value="a.phase" />
                <StatusTag v-else type="activity" :value="a.status" />
                <el-tag v-if="a.myCheckedIn" type="success" round effect="plain"><el-icon><Select /></el-icon> 已签到</el-tag>
                <el-tag v-else-if="a.phase === 'ENDED'" type="info" round effect="plain">未签到</el-tag>
                <el-button v-if="a.phase === 'ENDED' && a.myCheckedIn && !a.myCommented" size="small" type="primary" round @click.stop="router.push(`/portal/activities/${a.id}#comments`)">去评价</el-button>
              </div>
            </div>
            <EmptyState v-if="!sLoading && !sList.length" text="暂无报名记录">
              <el-button type="primary" round @click="router.push('/portal/activities')">去活动中心</el-button>
            </EmptyState>
          </div>
          <div v-if="sTotal > sQuery.pageSize" class="pager">
            <el-pagination v-model:current-page="sQuery.pageNum" :page-size="sQuery.pageSize" :total="sTotal" layout="prev, pager, next" background @current-change="sLoad" />
          </div>
        </el-tab-pane>

        <el-tab-pane name="profile">
          <template #label><span class="tl"><el-icon><EditPen /></el-icon>基本资料</span></template>
          <ProfileForm />
        </el-tab-pane>

        <el-tab-pane name="password">
          <template #label><span class="tl"><el-icon><Lock /></el-icon>修改密码</span></template>
          <PasswordForm />
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { clubApi, activityApi, statsApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { useTable } from '@/composables/useTable'
import { genLogo } from '@/utils/placeholder'
import { fmt, fmtDate, timeRange } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import StatusTag from '@/components/StatusTag.vue'
import CoverImg from '@/components/CoverImg.vue'
import EmptyState from '@/components/EmptyState.vue'
import ProfileForm from '@/components/ProfileForm.vue'
import PasswordForm from '@/components/PasswordForm.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const user = computed(() => userStore.user)
const tab = ref(route.query.tab || 'clubs')
const stats = ref({})
const clubs = ref([])
const clubLoading = ref(true)
const phaseOpts = [
  { label: '全部', value: '' }, { label: '报名中', value: 'SIGNING_UP' }, { label: '待开始', value: 'SIGNUP_CLOSED' },
  { label: '进行中', value: 'ONGOING' }, { label: '已结束', value: 'ENDED' }
]
const { query: sQuery, list: sList, total: sTotal, loading: sLoading, load: sLoad, search: sSearch } = useTable(activityApi.mySignups, { phase: '' }, { pageSize: 8 })

onMounted(async () => {
  stats.value = await statsApi.me()
  try { clubs.value = await clubApi.joined() } finally { clubLoading.value = false }
})
</script>

<style scoped lang="scss">
.me-page { display: flex; flex-direction: column; gap: 20px; }
.profile { overflow: hidden; position: relative;
  .pbg { height: 120px; background: var(--c-grad); position: relative;
    &::after { content: ''; position: absolute; inset: 0; background: radial-gradient(circle at 80% 0%, rgba(255,255,255,.25), transparent 40%), radial-gradient(circle at 10% 100%, rgba(255,255,255,.15), transparent 40%); } }
  .pinner { display: flex; align-items: flex-end; gap: 24px; padding: 0 32px 24px; margin-top: -48px; position: relative; flex-wrap: wrap; }
  .avatar { border: 4px solid var(--c-card); box-shadow: var(--shadow); border-radius: 50%; }
  .pinfo { flex: 1; min-width: 240px; }
  .name { font-size: 24px; font-weight: 800; display: flex; align-items: center; gap: 10px; }
  .line { display: flex; gap: 18px; margin-top: 6px; font-size: 13px; color: var(--c-text-2); flex-wrap: wrap; span { display: inline-flex; align-items: center; gap: 5px; } }
  .bio { margin-top: 6px; font-size: 13px; color: var(--c-text-3); }
  .pstats { display: flex; gap: 8px;
    div { text-align: center; padding: 10px 18px; border-radius: 14px; background: var(--c-card-2); min-width: 86px; }
    b { display: block; font-size: 22px; color: var(--c-primary); } span { font-size: 12px; color: var(--c-text-3); } }
}
.tabs-card { padding: 8px 24px 24px; }
.tl { display: inline-flex; align-items: center; gap: 6px; }
.clubs { display: grid; grid-template-columns: repeat(auto-fill, minmax(320px, 1fr)); gap: 14px; min-height: 120px; }
.club-row { display: flex; align-items: center; gap: 14px; padding: 14px 16px; border-radius: 14px; border: 1px solid var(--c-border); cursor: pointer; transition: all 0.2s;
  &:hover { box-shadow: var(--shadow); border-color: transparent; transform: translateY(-2px); }
  img { width: 50px; height: 50px; border-radius: 14px; }
  .cb { flex: 1; min-width: 0; } .cn { font-weight: 700; display: flex; align-items: center; gap: 8px; }
  .pos { font-size: 11px; font-weight: 500; padding: 1px 8px; border-radius: 999px; background: var(--c-grad-soft); color: var(--c-primary);
    &.lead { background: linear-gradient(135deg,#F59E0B,#F97316); color: #fff; } }
  .cs { font-size: 12px; color: var(--c-text-3); margin-top: 4px; } }
.signups { display: flex; flex-direction: column; gap: 12px; min-height: 120px; }
.srow { display: flex; align-items: center; gap: 16px; padding: 12px; border-radius: 14px; border: 1px solid var(--c-border); cursor: pointer; transition: all 0.2s;
  &:hover { box-shadow: var(--shadow); border-color: transparent; }
  .scover { width: 140px; flex-shrink: 0; }
  .sb { flex: 1; min-width: 0; }
  .st { font-weight: 700; font-size: 15px; }
  .sm { display: flex; align-items: center; gap: 4px; font-size: 12px; color: var(--c-text-2); margin-top: 8px; .el-icon:nth-of-type(2) { margin-left: 12px; } }
  .sm2 { font-size: 12px; color: var(--c-text-3); margin-top: 6px; }
  .sr { display: flex; flex-direction: column; align-items: flex-end; gap: 6px; } }
.pager { display: flex; justify-content: center; margin-top: 20px; }
@media (max-width: 700px) { .srow { flex-wrap: wrap; .scover { width: 100%; } .sr { flex-direction: row; } } }
</style>

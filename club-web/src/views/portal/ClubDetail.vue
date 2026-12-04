<template>
  <div v-loading="loading" class="club-detail">
    <template v-if="club">
      <div class="hero">
        <CoverImg :src="club.cover" :seed="club.name + 'cover'" ratio="auto" class="hero-bg" />
        <div class="hero-shade" />
        <div class="hero-inner page-container">
          <img :src="club.logo || genLogo(club.name, club.name)" class="logo" />
          <div class="info">
            <div class="name-row">
              <h1>{{ club.name }}</h1>
              <span class="cat" :style="{ background: color }">{{ club.categoryName }}</span>
              <StatusTag v-if="club.status !== 1" type="club" :value="club.status" effect="dark" />
            </div>
            <p class="intro">{{ club.intro }}</p>
            <div class="meta">
              <span><UserAvatar :src="club.leaderAvatar" :name="club.leaderName" :size="22" />社长：{{ club.leaderName }}</span>
              <span><el-icon><Timer /></el-icon>成立于 {{ fmtDate(club.auditTime || club.createTime) }}</span>
            </div>
          </div>
          <div class="side">
            <div class="nums">
              <div><b class="num">{{ club.memberCount }}</b><span>成员</span></div>
              <div><b class="num">{{ club.activityCount }}</b><span>活动</span></div>
            </div>
            <template v-if="club.leaderId === userStore.user?.id">
              <el-button type="primary" size="large" round @click="router.push('/leader/club')"><el-icon><Setting /></el-icon>&nbsp;管理社团</el-button>
            </template>
            <template v-else-if="club.myStatus === 1">
              <el-button size="large" round class="joined" @click="quit"><el-icon><Select /></el-icon>&nbsp;已加入 · 退出</el-button>
            </template>
            <el-button v-else-if="club.myStatus === 0" size="large" round disabled>申请审批中…</el-button>
            <el-button v-else type="primary" size="large" round class="join-btn" @click="join">
              <el-icon><Plus /></el-icon>&nbsp;{{ club.myStatus === 2 ? '重新申请加入' : '申请加入' }}
            </el-button>
          </div>
        </div>
      </div>

      <div class="page-container body">
        <el-tabs v-model="tab" class="tabs">
          <el-tab-pane label="社团简介" name="intro">
            <div class="card card-pad">
              <div v-if="club.description" class="rich-view" v-html="club.description" />
              <EmptyState v-else text="社团还没有填写详细介绍" />
            </div>
          </el-tab-pane>

          <el-tab-pane :label="`社团活动 (${club.activityCount})`" name="activities">
            <div v-loading="actLoading" class="timeline card card-pad">
              <el-timeline v-if="activities.length">
                <el-timeline-item v-for="a in activities" :key="a.id" :timestamp="fmt(a.startTime)" placement="top"
                                  :color="a.phase === 'ENDED' ? '#CBD5E1' : '#5B6CFF'" :hollow="a.phase === 'ENDED'">
                  <div class="tl-item" @click="router.push(`/portal/activities/${a.id}`)">
                    <CoverImg :src="a.cover" :seed="a.title" :text="a.title" ratio="16 / 10" radius="10px" class="tl-cover" />
                    <div class="tl-body">
                      <div class="tl-title">{{ a.title }} <StatusTag type="phase" :value="a.phase" size="small" /></div>
                      <div class="tl-sub ellipsis">{{ a.summary }}</div>
                      <div class="tl-meta"><span><el-icon><Location /></el-icon>{{ a.location }}</span><span><el-icon><User /></el-icon>{{ a.signupCount }} 人报名</span></div>
                    </div>
                  </div>
                </el-timeline-item>
              </el-timeline>
              <EmptyState v-else-if="!actLoading" text="社团还没有举办过活动" />
            </div>
          </el-tab-pane>

          <el-tab-pane :label="`社团成员 (${members.length})`" name="members">
            <div class="card card-pad">
              <div class="member-grid">
                <div v-for="m in members" :key="m.id" class="mem" :class="{ core: ['社长', '副社长'].includes(m.position) }">
                  <UserAvatar :src="m.avatar" :name="m.realName" :size="52" />
                  <div class="mn">{{ m.realName }}</div>
                  <div class="mp" :class="'p-' + m.position">{{ m.position }}</div>
                  <div class="mc ellipsis">{{ m.college }}</div>
                </div>
              </div>
            </div>
          </el-tab-pane>

          <el-tab-pane label="社团公告" name="notices">
            <div class="card card-pad">
              <div v-for="n in notices" :key="n.id" class="notice" @click="router.push(`/portal/notices/${n.id}`)">
                <div class="nt"><el-tag v-if="n.isTop" type="danger" size="small" round effect="dark">置顶</el-tag> {{ n.title }}</div>
                <div class="ns ellipsis-2">{{ n.summary }}</div>
                <div class="nm">{{ fmt(n.createTime) }} · {{ n.viewCount }} 次浏览</div>
              </div>
              <EmptyState v-if="!notices.length" :text="club.myStatus === 1 || club.leaderId === userStore.user?.id ? '暂无社团公告' : '加入社团后即可查看社团内部公告'" />
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </template>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { clubApi, noticeApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { categoryColor } from '@/constants/dict'
import { genLogo } from '@/utils/placeholder'
import { fmt, fmtDate } from '@/utils/format'
import { joinClub } from '@/composables/useClubJoin'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const id = route.params.id
const loading = ref(true)
const club = ref(null)
const tab = ref('intro')
const members = ref([])
const activities = ref([])
const actLoading = ref(false)
const notices = ref([])
const color = computed(() => categoryColor(club.value?.categoryName, club.value?.categoryId))

async function load() {
  loading.value = true
  try {
    club.value = await clubApi.detail(id)
    members.value = await clubApi.members(id)
    notices.value = (await noticeApi.page({ clubId: id, scope: 1, pageSize: 50 })).records
  } finally {
    loading.value = false
  }
}
async function loadActivities() {
  actLoading.value = true
  try { activities.value = (await clubApi.activities(id, { pageSize: 50 })).records } finally { actLoading.value = false }
}
watch(tab, (t) => t === 'activities' && !activities.value.length && loadActivities())

async function join() {
  try { await joinClub(club.value); load() } catch { /* 取消 */ }
}
async function quit() {
  await ElMessageBox.confirm(`确定要退出「${club.value.name}」吗？退出后需要重新申请才能加入。`, '退出社团', { type: 'warning', confirmButtonText: '确定退出' })
  await clubApi.quit(id)
  ElMessage.success('已退出社团')
  load()
}
onMounted(load)
</script>

<style scoped lang="scss">
.club-detail { min-height: 60vh; }
.hero { position: relative; height: 300px; overflow: hidden; color: #fff;
  .hero-bg { position: absolute; inset: 0; height: 100%; }
  .hero-shade { position: absolute; inset: 0; background: linear-gradient(180deg, rgba(15, 18, 40, 0.15) 0%, rgba(15, 18, 40, 0.85) 100%); }
  .hero-inner { position: relative; height: 100%; display: flex; align-items: flex-end; gap: 24px; padding-bottom: 32px; }
  .logo { width: 112px; height: 112px; border-radius: 28px; border: 4px solid rgba(255,255,255,.9); box-shadow: 0 12px 32px rgba(0,0,0,.3); flex-shrink: 0; object-fit: cover; background: #fff; }
  .info { flex: 1; min-width: 0; }
  .name-row { display: flex; align-items: center; gap: 12px; flex-wrap: wrap; h1 { font-size: 32px; font-weight: 800; } }
  .cat { font-size: 12px; padding: 3px 12px; border-radius: 999px; font-weight: 600; }
  .intro { margin-top: 8px; opacity: 0.88; font-size: 15px; }
  .meta { display: flex; gap: 20px; margin-top: 12px; font-size: 13px; opacity: 0.85; span { display: inline-flex; align-items: center; gap: 6px; } }
  .side { display: flex; flex-direction: column; align-items: flex-end; gap: 14px; }
  .nums { display: flex; gap: 28px; div { text-align: center; } b { display: block; font-size: 28px; } span { font-size: 12px; opacity: 0.8; } }
  .joined { background: rgba(255,255,255,.15); color: #fff; border-color: rgba(255,255,255,.4); backdrop-filter: blur(6px); }
  .join-btn { box-shadow: 0 8px 20px rgba(91,108,255,.45); }
}
.body { padding-top: 8px; }
.tabs :deep(.el-tabs__item) { font-size: 15px; height: 48px; }
.tl-item { display: flex; gap: 16px; padding: 12px; border-radius: 14px; cursor: pointer; background: var(--c-card-2); transition: all 0.2s;
  &:hover { box-shadow: var(--shadow); transform: translateX(4px); }
  .tl-cover { width: 160px; flex-shrink: 0; }
  .tl-body { min-width: 0; flex: 1; display: flex; flex-direction: column; justify-content: center; gap: 8px; }
  .tl-title { font-weight: 700; font-size: 15px; display: flex; align-items: center; gap: 8px; }
  .tl-sub { font-size: 13px; color: var(--c-text-2); }
  .tl-meta { font-size: 12px; color: var(--c-text-3); display: flex; gap: 16px; span { display: inline-flex; align-items: center; gap: 4px; } }
}
.member-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(120px, 1fr)); gap: 16px; }
.mem { text-align: center; padding: 18px 8px; border-radius: 14px; border: 1px solid var(--c-border); display: flex; flex-direction: column; align-items: center; transition: all 0.2s;
  &:hover { box-shadow: var(--shadow); transform: translateY(-3px); }
  &.core { background: var(--c-grad-soft); border-color: transparent; }
  .mn { font-weight: 600; margin-top: 10px; font-size: 14px; }
  .mp { font-size: 11px; margin-top: 6px; padding: 1px 10px; border-radius: 999px; background: var(--c-card-2); color: var(--c-text-2);
    &.p-社长 { background: linear-gradient(135deg,#F59E0B,#F97316); color: #fff; }
    &.p-副社长 { background: var(--c-grad); color: #fff; }
    &.p-部长 { background: #22C55E22; color: #16A34A; } }
  .mc { font-size: 11px; color: var(--c-text-3); margin-top: 6px; max-width: 100%; }
}
.notice { padding: 16px 4px; border-bottom: 1px dashed var(--c-border); cursor: pointer;
  &:last-child { border: none; } &:hover .nt { color: var(--c-primary); }
  .nt { font-weight: 600; font-size: 15px; } .ns { font-size: 13px; color: var(--c-text-2); margin-top: 6px; line-height: 1.6; }
  .nm { font-size: 12px; color: var(--c-text-3); margin-top: 8px; } }
@media (max-width: 768px) {
  .hero { height: auto; .hero-inner { flex-direction: column; align-items: flex-start; padding-top: 60px; } .side { align-items: flex-start; } }
  .tl-item .tl-cover { width: 100px; }
}
</style>

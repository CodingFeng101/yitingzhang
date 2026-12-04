<template>
  <div class="page-container home">
    <!-- 顶部：轮播 + 个人卡片 -->
    <div class="top">
      <div class="banner card">
        <el-skeleton v-if="loading" animated style="height: 100%"><template #template><el-skeleton-item variant="image" style="height: 380px" /></template></el-skeleton>
        <el-carousel v-else-if="data.banners?.length" height="380px" :interval="5000" indicator-position="none" arrow="hover">
          <el-carousel-item v-for="b in data.banners" :key="b.id">
            <div class="slide" @click="router.push(`/portal/activities/${b.id}`)">
              <CoverImg :src="b.cover" :seed="b.title" ratio="auto" class="bg" />
              <div class="shade" />
              <div class="slide-info">
                <StatusTag type="phase" :value="b.phase" effect="dark" />
                <h2>{{ b.title }}</h2>
                <p>{{ b.summary }}</p>
                <div class="meta">
                  <span><el-icon><Clock /></el-icon>{{ timeRange(b.startTime, b.endTime) }}</span>
                  <span><el-icon><Location /></el-icon>{{ b.location }}</span>
                  <span><el-icon><User /></el-icon>{{ b.signupCount }}{{ b.maxParticipants ? '/' + b.maxParticipants : '' }} 人已报名</span>
                </div>
                <el-button type="primary" round size="large" class="cta">
                  {{ b.mySignedUp ? '查看详情' : b.phase === 'SIGNING_UP' ? '立即报名' : '查看详情' }}<el-icon class="el-icon--right"><ArrowRight /></el-icon>
                </el-button>
              </div>
            </div>
          </el-carousel-item>
        </el-carousel>
        <EmptyState v-else text="暂时没有推荐活动" />
      </div>

      <div class="me card">
        <div class="hello">
          <UserAvatar :src="user?.avatar" :name="user?.realName" :size="54" />
          <div>
            <div class="g">{{ greeting() }}，{{ user?.realName }}</div>
            <div class="s">{{ user?.college || '欢迎来到社团家' }} <template v-if="user?.major">· {{ user.major }}</template></div>
          </div>
        </div>
        <div class="my-stats">
          <div @click="router.push('/portal/me?tab=clubs')"><b class="num">{{ me.joinedClubCount ?? '-' }}</b><span>我的社团</span></div>
          <div @click="router.push('/portal/me?tab=signups')"><b class="num">{{ me.signupCount ?? '-' }}</b><span>报名活动</span></div>
          <div @click="router.push('/portal/me?tab=signups')"><b class="num">{{ me.checkedInCount ?? '-' }}</b><span>已签到</span></div>
        </div>
        <div class="quick">
          <div class="q" @click="router.push('/portal/activities?phase=SIGNING_UP')"><div class="qi" style="--c:#22C55E"><el-icon><Tickets /></el-icon></div>报名中</div>
          <div class="q" @click="router.push('/portal/clubs')"><div class="qi" style="--c:#5B6CFF"><el-icon><OfficeBuilding /></el-icon></div>找社团</div>
          <div class="q" @click="router.push('/portal/messages')"><div class="qi" style="--c:#F59E0B"><el-badge :value="me.unreadMessageCount" :hidden="!me.unreadMessageCount"><el-icon><Bell /></el-icon></el-badge></div>消息</div>
          <div class="q" @click="router.push(userStore.isLeader ? '/leader/dashboard' : '/portal/club-apply')"><div class="qi" style="--c:#EC4899"><el-icon><component :is="userStore.isLeader ? 'Monitor' : 'CirclePlus'" /></el-icon></div>{{ userStore.isLeader ? '管理后台' : '创建社团' }}</div>
        </div>
      </div>
    </div>

    <!-- 数据条 -->
    <div class="strip card">
      <div v-for="s in strip" :key="s.label" class="si">
        <div class="si-icon" :style="{ background: s.color }"><el-icon><component :is="s.icon" /></el-icon></div>
        <div><CountTo :value="data[s.key] || 0" class="v" /><div class="l">{{ s.label }}</div></div>
      </div>
    </div>

    <!-- 分类 -->
    <div class="cats">
      <div v-for="c in categories" :key="c.id" class="cat card hover-lift" @click="router.push(`/portal/clubs?categoryId=${c.id}`)">
        <div class="ci" :style="{ background: `linear-gradient(135deg, ${categoryColor(c.name, c.id)}, ${categoryColor(c.name, c.id)}AA)` }">
          <el-icon :size="22"><component :is="c.icon || 'Star'" /></el-icon>
        </div>
        <div class="cn">{{ c.name }}</div>
        <div class="cc">{{ c.clubCount }} 个社团</div>
      </div>
    </div>

    <!-- 热门社团 -->
    <div class="block">
      <div class="flex-between mb-16">
        <div class="section-title">热门社团</div>
        <el-link underline="never" type="primary" @click="router.push('/portal/clubs')">全部社团 <el-icon><ArrowRight /></el-icon></el-link>
      </div>
      <div class="grid-3">
        <template v-if="loading"><div v-for="i in 3" :key="i" class="card" style="padding:16px"><el-skeleton :rows="4" animated /></div></template>
        <ClubCard v-for="c in data.hotClubs" v-else :key="c.id" :club="c" @joined="load" />
      </div>
    </div>

    <!-- 活动 + 公告 -->
    <div class="two-col">
      <div class="block">
        <div class="flex-between mb-16">
          <div class="section-title">近期活动</div>
          <el-link underline="never" type="primary" @click="router.push('/portal/activities')">更多活动 <el-icon><ArrowRight /></el-icon></el-link>
        </div>
        <div class="grid-2">
          <ActivityCard v-for="a in data.upcomingActivities" :key="a.id" :activity="a" />
        </div>
        <EmptyState v-if="!loading && !data.upcomingActivities?.length" text="近期没有活动" />
      </div>
      <div class="block">
        <div class="flex-between mb-16">
          <div class="section-title">通知公告</div>
          <el-link underline="never" type="primary" @click="router.push('/portal/notices')">更多 <el-icon><ArrowRight /></el-icon></el-link>
        </div>
        <div class="notice-list card">
          <div v-for="n in data.latestNotices" :key="n.id" class="ni" @click="router.push(`/portal/notices/${n.id}`)">
            <div class="nd"><b>{{ dayjs(n.createTime).format('DD') }}</b><span>{{ dayjs(n.createTime).format('YYYY.MM') }}</span></div>
            <div class="nb">
              <div class="nt ellipsis"><el-tag v-if="n.isTop" type="danger" size="small" effect="dark" round>置顶</el-tag> {{ n.title }}</div>
              <div class="ns ellipsis">{{ n.clubName || '校团委' }} · {{ n.summary }}</div>
            </div>
          </div>
          <EmptyState v-if="!loading && !data.latestNotices?.length" text="暂无公告" compact />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { statsApi, categoryApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { categoryColor } from '@/constants/dict'
import { dayjs, greeting, timeRange } from '@/utils/format'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import CountTo from '@/components/CountTo.vue'
import ClubCard from '@/components/ClubCard.vue'
import ActivityCard from '@/components/ActivityCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
const userStore = useUserStore()
const user = computed(() => userStore.user)
const loading = ref(true)
const data = ref({})
const me = ref({})
const categories = ref([])
const strip = [
  { key: 'clubCount', label: '活跃社团', icon: 'OfficeBuilding', color: 'linear-gradient(135deg,#5B6CFF,#8E6CFF)' },
  { key: 'activityCount', label: '精彩活动', icon: 'Calendar', color: 'linear-gradient(135deg,#22C55E,#06B6D4)' },
  { key: 'studentCount', label: '注册同学', icon: 'User', color: 'linear-gradient(135deg,#F59E0B,#F97316)' },
  { key: 'signupCount', label: '报名人次', icon: 'Tickets', color: 'linear-gradient(135deg,#EC4899,#A855F7)' }
]

async function load() {
  try {
    const [p, m, c] = await Promise.all([statsApi.portal(), statsApi.me(), categoryApi.list()])
    data.value = p
    me.value = m
    categories.value = c
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style scoped lang="scss">
.home { display: flex; flex-direction: column; gap: 24px; }
.top { display: grid; grid-template-columns: 1fr 340px; gap: 20px; }
.banner { overflow: hidden; height: 380px; }
.slide { position: relative; height: 100%; cursor: pointer;
  .bg { position: absolute; inset: 0; height: 100%; }
  .shade { position: absolute; inset: 0; background: linear-gradient(90deg, rgba(15, 18, 40, 0.82) 0%, rgba(15, 18, 40, 0.45) 55%, rgba(15, 18, 40, 0.05) 100%); }
  .slide-info { position: absolute; left: 40px; bottom: 36px; right: 40%; color: #fff;
    h2 { font-size: 30px; font-weight: 800; margin: 14px 0 10px; line-height: 1.3; text-shadow: 0 2px 12px rgba(0,0,0,.25); }
    p { font-size: 15px; opacity: 0.85; }
    .meta { display: flex; flex-wrap: wrap; gap: 16px; margin-top: 16px; font-size: 13px; opacity: 0.9;
      span { display: inline-flex; align-items: center; gap: 5px; } }
    .cta { margin-top: 22px; padding: 0 26px; }
  }
}
.me { padding: 22px; display: flex; flex-direction: column;
  .hello { display: flex; align-items: center; gap: 14px;
    .g { font-size: 18px; font-weight: 700; }
    .s { font-size: 12px; color: var(--c-text-3); margin-top: 4px; } }
  .my-stats { display: grid; grid-template-columns: repeat(3, 1fr); margin: 22px 0; padding: 16px 0; border-radius: 14px; background: var(--c-grad-soft);
    div { text-align: center; cursor: pointer; }
    b { display: block; font-size: 24px; color: var(--c-primary); }
    span { font-size: 12px; color: var(--c-text-2); } }
  .quick { display: grid; grid-template-columns: repeat(4, 1fr); gap: 8px; margin-top: auto; }
  .q { display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 12px; color: var(--c-text-2); cursor: pointer;
    &:hover .qi { transform: translateY(-3px); } }
  .qi { width: 46px; height: 46px; border-radius: 14px; display: flex; align-items: center; justify-content: center; font-size: 20px;
    color: var(--c); background: color-mix(in srgb, var(--c) 14%, transparent); transition: transform 0.2s; }
}
.strip { display: grid; grid-template-columns: repeat(4, 1fr); padding: 20px 10px;
  .si { display: flex; align-items: center; justify-content: center; gap: 14px; border-right: 1px solid var(--c-border); &:last-child { border: none; } }
  .si-icon { width: 46px; height: 46px; border-radius: 14px; color: #fff; display: flex; align-items: center; justify-content: center; font-size: 20px; }
  .v { font-size: 26px; font-weight: 800; color: var(--c-text); }
  .l { font-size: 12px; color: var(--c-text-3); }
}
.cats { display: grid; grid-template-columns: repeat(6, 1fr); gap: 16px;
  .cat { padding: 18px 10px; text-align: center; cursor: pointer; }
  .ci { width: 50px; height: 50px; margin: 0 auto; border-radius: 16px; display: flex; align-items: center; justify-content: center; color: #fff; box-shadow: 0 8px 18px rgba(0,0,0,.1); }
  .cn { font-weight: 600; margin-top: 10px; font-size: 14px; }
  .cc { font-size: 12px; color: var(--c-text-3); margin-top: 2px; }
}
.grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 20px; }
.grid-2 { display: grid; grid-template-columns: repeat(2, 1fr); gap: 20px; }
.two-col { display: grid; grid-template-columns: 1fr 360px; gap: 24px; align-items: start; }
.notice-list { padding: 6px 0;
  .ni { display: flex; gap: 14px; padding: 14px 18px; cursor: pointer; transition: background 0.2s; border-bottom: 1px dashed var(--c-border);
    &:last-child { border: none; } &:hover { background: var(--c-card-2); .nt { color: var(--c-primary); } } }
  .nd { width: 52px; height: 52px; border-radius: 12px; background: var(--c-grad-soft); flex-shrink: 0; display: flex; flex-direction: column; align-items: center; justify-content: center;
    b { font-size: 20px; color: var(--c-primary); line-height: 1.1; } span { font-size: 10px; color: var(--c-text-3); } }
  .nb { min-width: 0; flex: 1; display: flex; flex-direction: column; justify-content: center; }
  .nt { font-size: 14px; font-weight: 600; transition: color 0.2s; }
  .ns { font-size: 12px; color: var(--c-text-3); margin-top: 6px; }
}
@media (max-width: 1100px) {
  .top, .two-col { grid-template-columns: 1fr; }
  .cats { grid-template-columns: repeat(3, 1fr); }
}
@media (max-width: 768px) {
  .grid-3, .grid-2 { grid-template-columns: 1fr; }
  .strip { grid-template-columns: repeat(2, 1fr); gap: 16px; .si { border: none; } }
  .slide .slide-info { right: 24px; left: 24px; h2 { font-size: 22px; } }
}
</style>

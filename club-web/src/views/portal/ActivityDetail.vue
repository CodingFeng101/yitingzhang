<template>
  <div v-loading="loading" class="page-container detail">
    <template v-if="a">
      <el-breadcrumb separator="/" class="crumb">
        <el-breadcrumb-item :to="'/portal/activities'">活动中心</el-breadcrumb-item>
        <el-breadcrumb-item>{{ a.title }}</el-breadcrumb-item>
      </el-breadcrumb>

      <el-alert v-if="a.status !== 1" :type="a.status === 2 ? 'error' : a.status === 0 ? 'warning' : 'info'" :closable="false" show-icon class="mb-16"
                :title="`该活动${ACTIVITY_STATUS[a.status].label}（仅负责人和管理员可见）`" :description="a.auditReason ? '驳回原因：' + a.auditReason : ''" />

      <div class="layout">
        <div class="main">
          <div class="card cover-card">
            <CoverImg :src="a.cover" :seed="a.title" :text="a.title" ratio="21 / 9" />
            <div class="title-area">
              <div class="tags">
                <StatusTag type="phase" :value="a.phase" />
                <el-tag effect="plain" round>{{ a.clubName }}</el-tag>
                <span class="views"><el-icon><View /></el-icon>{{ a.viewCount }} 次浏览</span>
              </div>
              <h1>{{ a.title }}</h1>
              <p class="summary">{{ a.summary }}</p>
            </div>
          </div>

          <div class="card card-pad">
            <div class="section-title mb-16">活动详情</div>
            <div class="rich-view" v-html="a.content" />
            <div v-if="a.planFileName" class="attach">
              <div class="ai"><el-icon :size="20"><Document /></el-icon></div>
              <div class="an"><div>{{ a.planFileName }}</div><span>活动方案附件</span></div>
              <el-button type="primary" plain round size="small" @click="openPlan"><el-icon><Download /></el-icon>&nbsp;下载</el-button>
            </div>
          </div>

          <div v-if="photos.length" class="card card-pad">
            <div class="section-title mb-16">活动照片 <span class="cnt">{{ photos.length }}</span></div>
            <div class="photos">
              <el-image v-for="(p, i) in photos" :key="p.id" :src="p.url" fit="cover" :preview-src-list="photos.map((x) => x.url)" :initial-index="i" preview-teleported class="ph" />
            </div>
          </div>

          <div id="comments" class="card card-pad">
            <div class="flex-between mb-16">
              <div class="section-title">活动评价 <span class="cnt">{{ cTotal }}</span></div>
              <div v-if="avgRating" class="avg"><b class="num">{{ avgRating }}</b><el-rate :model-value="avgRating" disabled allow-half /></div>
            </div>
            <div v-if="canComment" class="write">
              <div class="wl">你参加了这次活动，来评价一下吧</div>
              <el-rate v-model="cForm.rating" :texts="['很差', '较差', '一般', '不错', '超赞']" show-text size="large" />
              <el-input v-model="cForm.content" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="分享你的参与感受…" class="mt-8" />
              <div class="wr"><el-button type="primary" round :loading="cLoading" @click="submitComment">发表评价</el-button></div>
            </div>
            <div v-for="c in comments" :key="c.id" class="cm">
              <UserAvatar :src="c.avatar" :name="c.realName" :size="38" />
              <div class="cb">
                <div class="ch"><b>{{ c.realName }}</b><el-rate :model-value="c.rating" disabled size="small" /><span class="ct">{{ fromNow(c.createTime) }}</span></div>
                <p>{{ c.content || '（未填写评语）' }}</p>
              </div>
            </div>
            <EmptyState v-if="!comments.length" :text="a.phase === 'ENDED' ? '还没有人评价' : '活动结束后，签到的同学可以评价'" compact />
            <div v-if="cTotal > comments.length" class="more"><el-button link type="primary" @click="loadComments(true)">加载更多</el-button></div>
          </div>
        </div>

        <aside class="side">
          <div class="card info-card">
            <div class="cap">
              <el-progress type="dashboard" :percentage="pct" :width="130" :stroke-width="10" :color="pctColor">
                <template #default>
                  <div class="cap-num num">{{ a.signupCount }}</div>
                  <div class="cap-l">{{ a.maxParticipants ? `/ ${a.maxParticipants} 名额` : '不限名额' }}</div>
                </template>
              </el-progress>
            </div>

            <div v-if="countdownTarget" class="countdown">
              <div class="cd-label">{{ countdownLabel }}</div>
              <div class="cd">
                <span><b class="num">{{ parts.d }}</b>天</span><span><b class="num">{{ pad(parts.h) }}</b>时</span>
                <span><b class="num">{{ pad(parts.m) }}</b>分</span><span><b class="num">{{ pad(parts.s) }}</b>秒</span>
              </div>
            </div>

            <div class="rows">
              <div class="row"><el-icon><Clock /></el-icon><div><span>活动时间</span>{{ fmt(a.startTime) }} 至 {{ fmt(a.endTime, sameDay ? 'HH:mm' : 'YYYY-MM-DD HH:mm') }}</div></div>
              <div class="row"><el-icon><Location /></el-icon><div><span>活动地点</span>{{ a.location }}</div></div>
              <div class="row"><el-icon><Tickets /></el-icon><div><span>报名时间</span>{{ fmt(a.signupStart, 'MM-DD HH:mm') }} 至 {{ fmt(a.signupEnd, 'MM-DD HH:mm') }}</div></div>
              <div class="row"><el-icon><Select /></el-icon><div><span>已签到</span>{{ a.checkedInCount }} 人</div></div>
            </div>

            <div class="action">
              <template v-if="a.status !== 1"><el-button size="large" disabled class="w">{{ ACTIVITY_STATUS[a.status].label }}</el-button></template>
              <template v-else-if="userStore.isAdmin"><el-button size="large" disabled class="w">管理员预览</el-button></template>
              <template v-else-if="a.myCheckedIn">
                <el-button v-if="canComment" type="primary" size="large" class="w" @click="scrollTo('comments')"><el-icon><EditPen /></el-icon>&nbsp;去评价</el-button>
                <el-button v-else size="large" class="w ok" disabled><el-icon><CircleCheckFilled /></el-icon>&nbsp;已签到{{ a.myCommented ? ' · 已评价' : '' }}</el-button>
              </template>
              <template v-else-if="a.mySignedUp">
                <el-button v-if="a.phase === 'ONGOING'" type="primary" size="large" class="w" @click="checkinVisible = true"><el-icon><Iphone /></el-icon>&nbsp;立即签到</el-button>
                <template v-else-if="a.phase === 'SIGNING_UP'">
                  <el-button size="large" class="w ok" disabled><el-icon><CircleCheckFilled /></el-icon>&nbsp;已报名</el-button>
                  <el-button link type="danger" class="cancel" @click="cancel">取消报名</el-button>
                </template>
                <el-button v-else-if="a.phase === 'SIGNUP_CLOSED'" size="large" class="w ok" disabled><el-icon><CircleCheckFilled /></el-icon>&nbsp;已报名 · 等待活动开始</el-button>
                <el-button v-else size="large" class="w" disabled>未签到</el-button>
              </template>
              <template v-else>
                <el-button v-if="a.phase === 'SIGNING_UP' && isFull" size="large" class="w" disabled>名额已满</el-button>
                <el-button v-else-if="a.phase === 'SIGNING_UP'" type="primary" size="large" class="w pulse-btn" @click="signupVisible = true"><el-icon><Promotion /></el-icon>&nbsp;立即报名</el-button>
                <el-button v-else size="large" class="w" disabled>{{ { NOT_STARTED: '报名尚未开始', SIGNUP_CLOSED: '报名已截止', ONGOING: '活动进行中', ENDED: '活动已结束' }[a.phase] }}</el-button>
              </template>
            </div>
          </div>

          <div class="card club-card" @click="router.push(`/portal/clubs/${a.clubId}`)">
            <img :src="a.clubLogo || genLogo(a.clubName, a.clubName)" />
            <div class="cb"><div class="cn">{{ a.clubName }}</div><div class="cs">主办社团 · 发布人 {{ a.publisherName }}</div></div>
            <el-icon><ArrowRight /></el-icon>
          </div>
        </aside>
      </div>
    </template>

    <el-dialog v-model="signupVisible" title="确认报名" width="420px">
      <div class="dlg-info"><b>{{ a?.title }}</b><span>{{ a && timeRange(a.startTime, a.endTime) }} · {{ a?.location }}</span></div>
      <el-input v-model="remark" type="textarea" :rows="3" maxlength="100" show-word-limit placeholder="报名备注（选填），例如：可能晚到 10 分钟" />
      <template #footer>
        <el-button @click="signupVisible = false">取消</el-button>
        <el-button type="primary" :loading="acting" @click="signup">确认报名</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="checkinVisible" title="活动签到" width="420px" align-center>
      <p class="ck-tip">请输入负责人在现场公布的 6 位签到码</p>
      <CodeInput v-model="code" @complete="checkin" />
      <template #footer>
        <el-button type="primary" class="w" :loading="acting" :disabled="code.length !== 6" @click="checkin">确认签到</el-button>
      </template>
    </el-dialog>

    <SuccessBurst v-model="burst" :title="burstTitle" :desc="burstDesc" />
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { activityApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { ACTIVITY_STATUS } from '@/constants/dict'
import { genLogo } from '@/utils/placeholder'
import { fmt, fromNow, timeRange, dayjs } from '@/utils/format'
import { useCountdown } from '@/composables/useCountdown'
import CoverImg from '@/components/CoverImg.vue'
import StatusTag from '@/components/StatusTag.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyState from '@/components/EmptyState.vue'
import SuccessBurst from '@/components/SuccessBurst.vue'
import CodeInput from '@/components/CodeInput.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const id = route.params.id
const loading = ref(true)
const a = ref(null)
const photos = ref([])
const comments = ref([])
const cTotal = ref(0)
const cPage = ref(1)
const avgRating = ref(null)
const cForm = reactive({ rating: 5, content: '' })
const cLoading = ref(false)
const signupVisible = ref(false)
const checkinVisible = ref(false)
const remark = ref('')
const code = ref('')
const acting = ref(false)
const burst = ref(false)
const burstTitle = ref('')
const burstDesc = ref('')

const pad = (n) => String(n).padStart(2, '0')
const sameDay = computed(() => a.value && dayjs(a.value.startTime).isSame(a.value.endTime, 'day'))
const isFull = computed(() => a.value?.maxParticipants > 0 && a.value.signupCount >= a.value.maxParticipants)
const pct = computed(() => {
  if (!a.value) return 0
  if (!a.value.maxParticipants) return a.value.signupCount ? 100 : 0
  return Math.min(100, Math.round((a.value.signupCount / a.value.maxParticipants) * 100))
})
const pctColor = [{ color: '#5B6CFF', percentage: 60 }, { color: '#F59E0B', percentage: 90 }, { color: '#EF4444', percentage: 100 }]
const canComment = computed(() => a.value?.phase === 'ENDED' && a.value.myCheckedIn && !a.value.myCommented)
const countdownTarget = computed(() => {
  const p = a.value?.phase
  if (p === 'NOT_STARTED') return a.value.signupStart
  if (p === 'SIGNING_UP') return a.value.signupEnd
  if (p === 'SIGNUP_CLOSED') return a.value.startTime
  if (p === 'ONGOING') return a.value.endTime
  return null
})
const countdownLabel = computed(() => ({ NOT_STARTED: '距离报名开始', SIGNING_UP: '距离报名截止', SIGNUP_CLOSED: '距离活动开始', ONGOING: '距离活动结束' }[a.value?.phase]))
const { parts, diff } = useCountdown(countdownTarget)
watch(diff, (v, old) => { if (old > 0 && v === 0) load(false) })

async function load(showLoading = true) {
  if (showLoading) loading.value = true
  try {
    a.value = await activityApi.detail(id)
    photos.value = await activityApi.photos(id)
  } finally {
    loading.value = false
  }
}
async function loadComments(more = false) {
  cPage.value = more ? cPage.value + 1 : 1
  const r = await activityApi.comments(id, { pageNum: cPage.value, pageSize: 5 })
  comments.value = more ? [...comments.value, ...r.records] : r.records
  cTotal.value = r.total
  avgRating.value = r.avgRating
}
async function signup() {
  acting.value = true
  try {
    await activityApi.signup(id, remark.value)
    signupVisible.value = false
    burstTitle.value = '报名成功'
    burstDesc.value = `活动将于 ${fmt(a.value.startTime)} 开始，记得准时参加并签到哦`
    burst.value = true
    load(false)
  } finally {
    acting.value = false
  }
}
async function cancel() {
  await ElMessageBox.confirm('确定要取消报名吗？名额将释放给其他同学。', '取消报名', { type: 'warning', confirmButtonText: '确定取消' })
  await activityApi.cancelSignup(id)
  ElMessage.success('已取消报名')
  load(false)
}
async function checkin() {
  if (code.value.length !== 6 || acting.value) return
  acting.value = true
  try {
    await activityApi.checkin(id, code.value)
    checkinVisible.value = false
    burstTitle.value = '签到成功'
    burstDesc.value = '活动结束后别忘了来评价哦'
    burst.value = true
    load(false)
  } catch {
    code.value = ''
  } finally {
    acting.value = false
  }
}
async function submitComment() {
  if (!cForm.rating) return ElMessage.warning('请选择评分')
  cLoading.value = true
  try {
    await activityApi.comment(id, { ...cForm })
    ElMessage.success('感谢你的评价！')
    cForm.content = ''
    await load(false)
    loadComments()
  } finally {
    cLoading.value = false
  }
}
function openPlan() {
  if (!a.value.planFileUrl || a.value.planFileUrl === '#') return ElMessage.info('演示数据中的附件仅作展示')
  window.open(a.value.planFileUrl, '_blank')
}
const scrollTo = (el) => document.getElementById(el)?.scrollIntoView({ behavior: 'smooth' })

onMounted(() => { load(); loadComments() })
</script>

<style scoped lang="scss">
.crumb { margin-bottom: 16px; }
.layout { display: grid; grid-template-columns: 1fr 340px; gap: 20px; align-items: start; }
.main { display: flex; flex-direction: column; gap: 20px; min-width: 0; }
.cover-card { overflow: hidden;
  .title-area { padding: 20px 24px 24px; }
  .tags { display: flex; align-items: center; gap: 8px; }
  .views { margin-left: auto; font-size: 12px; color: var(--c-text-3); display: inline-flex; align-items: center; gap: 4px; }
  h1 { font-size: 26px; font-weight: 800; margin-top: 12px; line-height: 1.4; }
  .summary { color: var(--c-text-2); margin-top: 8px; }
}
.cnt { font-size: 13px; color: var(--c-text-3); font-weight: 500; }
.attach { display: flex; align-items: center; gap: 12px; margin-top: 20px; padding: 14px 16px; border-radius: 14px; background: var(--c-card-2); border: 1px dashed var(--c-border);
  .ai { width: 40px; height: 40px; border-radius: 12px; background: var(--c-grad); color: #fff; display: flex; align-items: center; justify-content: center; }
  .an { flex: 1; font-size: 14px; font-weight: 600; span { display: block; font-size: 12px; color: var(--c-text-3); font-weight: 400; } } }
.photos { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; .ph { aspect-ratio: 4/3; width: 100%; border-radius: 12px; cursor: zoom-in; } }
.avg { display: flex; align-items: center; gap: 8px; b { font-size: 24px; color: #f59e0b; } }
.write { padding: 16px; border-radius: 14px; background: var(--c-grad-soft); margin-bottom: 16px;
  .wl { font-weight: 600; margin-bottom: 8px; } .wr { text-align: right; margin-top: 10px; } }
.mt-8 { margin-top: 8px; }
.cm { display: flex; gap: 12px; padding: 14px 0; border-bottom: 1px dashed var(--c-border); &:last-of-type { border: none; }
  .cb { flex: 1; } .ch { display: flex; align-items: center; gap: 10px; b { font-size: 14px; } }
  .ct { margin-left: auto; font-size: 12px; color: var(--c-text-3); }
  p { margin-top: 6px; font-size: 14px; color: var(--c-text-2); line-height: 1.6; } }
.more { text-align: center; margin-top: 8px; }
.side { display: flex; flex-direction: column; gap: 16px; position: sticky; top: calc(var(--header-h) + 16px); }
.info-card { padding: 22px;
  .cap { display: flex; justify-content: center; .cap-num { font-size: 30px; font-weight: 800; color: var(--c-text); } .cap-l { font-size: 12px; color: var(--c-text-3); } }
  .countdown { text-align: center; margin: 4px 0 16px; padding: 12px; border-radius: 14px; background: var(--c-card-2);
    .cd-label { font-size: 12px; color: var(--c-text-3); }
    .cd { display: flex; justify-content: center; gap: 6px; margin-top: 6px; font-size: 12px; color: var(--c-text-3);
      b { display: inline-block; min-width: 34px; padding: 4px 0; margin-right: 2px; border-radius: 8px; background: var(--c-grad); color: #fff; font-size: 17px; } } }
  .rows { display: flex; flex-direction: column; gap: 14px; }
  .row { display: flex; gap: 10px; font-size: 14px; .el-icon { margin-top: 3px; color: var(--c-primary); } span { display: block; font-size: 12px; color: var(--c-text-3); } }
  .action { margin-top: 20px; display: flex; flex-direction: column; align-items: center; gap: 6px; }
  .w { width: 100%; height: 46px; font-size: 16px; border-radius: 12px; }
  .ok { color: var(--c-success) !important; background: rgba(34, 197, 94, 0.1) !important; border-color: transparent !important; opacity: 1; }
  .pulse-btn { animation: glow 2s infinite; }
}
@keyframes glow { 0%, 100% { box-shadow: 0 0 0 0 rgba(91, 108, 255, 0.45); } 50% { box-shadow: 0 0 0 10px rgba(91, 108, 255, 0); } }
.club-card { display: flex; align-items: center; gap: 12px; padding: 16px; cursor: pointer; &:hover { box-shadow: var(--shadow-hover); }
  img { width: 46px; height: 46px; border-radius: 12px; } .cb { flex: 1; } .cn { font-weight: 700; } .cs { font-size: 12px; color: var(--c-text-3); margin-top: 2px; } }
.dlg-info { padding: 12px 14px; border-radius: 12px; background: var(--c-card-2); margin-bottom: 14px; b { display: block; } span { font-size: 12px; color: var(--c-text-3); } }
.ck-tip { text-align: center; color: var(--c-text-2); margin-bottom: 20px; }
.w { width: 100%; }
@media (max-width: 1000px) { .layout { grid-template-columns: 1fr; } .side { position: static; } .photos { grid-template-columns: repeat(2, 1fr); } }
</style>

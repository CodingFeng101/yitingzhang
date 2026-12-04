<template>
  <div class="screen">
    <div class="glow g1" /><div class="glow g2" />
    <header>
      <div class="brand"><img src="@/assets/logo.svg" />社团家 · 活动签到</div>
      <div class="clock num">{{ clock }}</div>
      <div class="hb">
        <div class="icon" title="全屏" @click="toggleFull"><el-icon><FullScreen /></el-icon></div>
        <div class="icon" title="关闭" @click="closeScreen"><el-icon><Close /></el-icon></div>
      </div>
    </header>

    <div v-if="a" class="title">
      <h1>{{ a.title }}</h1>
      <p>{{ a.clubName }} · {{ timeRange(a.startTime, a.endTime) }} · {{ a.location }}</p>
    </div>

    <main>
      <section class="left glass">
        <template v-if="session">
          <div class="label">签到码</div>
          <div class="code">
            <span v-for="(c, i) in session.code.split('')" :key="i" :style="{ animationDelay: i * 0.08 + 's' }">{{ c }}</span>
          </div>
          <div class="qr-wrap">
            <div class="qr"><img v-if="qr" :src="qr" /></div>
            <div class="ring">
              <svg viewBox="0 0 120 120">
                <circle cx="60" cy="60" r="52" class="bg" />
                <circle cx="60" cy="60" r="52" class="fg" :style="{ strokeDashoffset: 327 * (1 - ratio) }" />
              </svg>
              <div class="rt"><b class="num">{{ mm }}:{{ ss }}</b><span>剩余时间</span></div>
            </div>
          </div>
          <div class="tip">打开「社团家」→ 活动详情 → 立即签到，输入签到码<br />或使用手机扫描二维码</div>
          <div class="ops">
            <el-button round @click="restart">重新生成签到码</el-button>
            <el-button round type="danger" @click="stop">结束签到</el-button>
          </div>
        </template>
        <template v-else>
          <div class="idle">
            <div class="idle-icon"><el-icon :size="46"><Iphone /></el-icon></div>
            <h2>{{ started ? '签到已结束' : '尚未发起签到' }}</h2>
            <p>选择签到时长，开始后将生成 6 位签到码和二维码</p>
            <el-segmented v-model="duration" :options="[5, 10, 15, 30, 60].map((v) => ({ label: v + ' 分钟', value: v }))" class="seg" />
            <el-button type="primary" size="large" round class="start" :loading="starting" @click="start">
              <el-icon><VideoPlay /></el-icon>&nbsp;{{ started ? '再次发起签到' : '开始签到' }}
            </el-button>
          </div>
        </template>
      </section>

      <section class="right">
        <div class="glass count">
          <div class="label">已签到</div>
          <div class="big"><CountTo :value="checkedIn" :duration="600" /><span>/ {{ signupCount }}</span></div>
          <div class="bar"><div class="inner" :style="{ width: rate + '%' }" /></div>
          <div class="rate">签到率 <b class="num">{{ rate }}%</b></div>
        </div>
        <div class="glass recent">
          <div class="label">最新签到 <span class="live"><i />实时</span></div>
          <transition-group name="slide" tag="div" class="list">
            <div v-for="r in recent" :key="r.realName + r.checkinTime" class="ri">
              <UserAvatar :src="r.avatar" :name="r.realName" :size="36" />
              <div class="rn">{{ r.realName }}</div>
              <div class="rtm">{{ fmt(r.checkinTime, 'HH:mm:ss') }}</div>
            </div>
          </transition-group>
          <div v-if="!recent.length" class="empty">等待同学签到…</div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import QRCode from 'qrcode'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useFullscreen } from '@vueuse/core'
import { leaderActivityApi, activityApi } from '@/api'
import { fmt, timeRange, dayjs } from '@/utils/format'
import CountTo from '@/components/CountTo.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const a = ref(null)
const session = ref(null)
const signupCount = ref(0)
const checkedIn = ref(0)
const recent = ref([])
const qr = ref('')
const duration = ref(10)
const starting = ref(false)
const started = ref(false)
const remain = ref(0)
const total = ref(1)
const clock = ref(dayjs().format('HH:mm:ss'))
const { toggle: toggleFull } = useFullscreen()

const rate = computed(() => (signupCount.value ? Math.round((checkedIn.value / signupCount.value) * 100) : 0))
const ratio = computed(() => Math.max(0, Math.min(1, remain.value / total.value)))
const mm = computed(() => String(Math.floor(remain.value / 60)).padStart(2, '0'))
const ss = computed(() => String(remain.value % 60).padStart(2, '0'))

async function poll() {
  try {
    const r = await leaderActivityApi.checkinStatus(id)
    signupCount.value = r.signupCount
    checkedIn.value = r.checkedInCount
    recent.value = r.recent || []
    const s = r.session
    if (s && (!session.value || session.value.code !== s.code)) {
      total.value = Math.max(1, dayjs(s.expireTime).diff(dayjs(s.startTime), 'second'))
      const url = `${location.origin}${location.pathname}#/portal/checkin?activityId=${id}&code=${s.code}`
      qr.value = await QRCode.toDataURL(url, { width: 360, margin: 1, color: { dark: '#1E1B4B', light: '#FFFFFF' } })
    }
    if (s) { started.value = true; remain.value = s.remainSeconds }
    session.value = s
  } catch { /* 忽略轮询错误 */ }
}
async function start() {
  starting.value = true
  try {
    await leaderActivityApi.startCheckin(id, duration.value)
    session.value = null
    await poll()
    ElMessage.success('签到已开始')
  } finally {
    starting.value = false
  }
}
async function restart() {
  await ElMessageBox.confirm('重新生成后旧签到码立即失效，确定吗？', '重新生成', { type: 'warning' })
  duration.value = Math.max(5, Math.ceil(remain.value / 60))
  await start()
}
async function stop() {
  await ElMessageBox.confirm('结束后同学将无法继续签到（可在报名名单中手动补签），确定结束吗？', '结束签到', { type: 'warning' })
  await leaderActivityApi.stopCheckin(id)
  session.value = null
  ElMessage.success('签到已结束')
}
function closeScreen() {
  if (window.opener) window.close()
  else router.push(`/leader/activities/${id}/signups`)
}

let t1, t2
onMounted(async () => {
  a.value = await activityApi.detail(id)
  await poll()
  t1 = setInterval(poll, 3000)
  t2 = setInterval(() => {
    clock.value = dayjs().format('HH:mm:ss')
    if (remain.value > 0) remain.value--
    else if (session.value) poll()
  }, 1000)
})
onBeforeUnmount(() => { clearInterval(t1); clearInterval(t2) })
</script>

<style scoped lang="scss">
.screen { min-height: 100vh; color: #fff; position: relative; overflow: hidden; padding: 24px 40px 40px;
  background: radial-gradient(ellipse at top, #2a2470 0%, #12123a 55%, #0a0a24 100%); }
.glow { position: absolute; border-radius: 50%; filter: blur(90px); opacity: 0.5; pointer-events: none; }
.g1 { width: 520px; height: 520px; background: #5b6cff; left: -160px; top: -160px; }
.g2 { width: 460px; height: 460px; background: #c04cff; right: -120px; bottom: -160px; }
header { position: relative; display: flex; align-items: center; justify-content: space-between;
  .brand { display: flex; align-items: center; gap: 10px; font-weight: 700; font-size: 18px; img { width: 34px; } }
  .clock { font-size: 22px; opacity: 0.8; letter-spacing: 2px; }
  .hb { display: flex; gap: 8px; } .icon { width: 38px; height: 38px; border-radius: 10px; background: rgba(255,255,255,.1); display: flex; align-items: center; justify-content: center; cursor: pointer; &:hover { background: rgba(255,255,255,.2); } } }
.title { position: relative; text-align: center; margin: 22px 0 26px; h1 { font-size: 40px; font-weight: 800; letter-spacing: 2px; } p { opacity: 0.7; margin-top: 8px; font-size: 16px; } }
main { position: relative; display: grid; grid-template-columns: 1.4fr 1fr; gap: 28px; max-width: 1400px; margin: 0 auto; }
.glass { background: rgba(255,255,255,.07); border: 1px solid rgba(255,255,255,.14); border-radius: 28px; backdrop-filter: blur(16px); }
.label { font-size: 15px; opacity: 0.7; letter-spacing: 2px; display: flex; align-items: center; justify-content: center; gap: 10px; }
.left { padding: 34px; text-align: center; display: flex; flex-direction: column; justify-content: center; min-height: 560px; }
.code { display: flex; justify-content: center; gap: 14px; margin: 18px 0 28px;
  span { width: 92px; height: 116px; border-radius: 22px; background: linear-gradient(160deg, rgba(255,255,255,.95), rgba(220,224,255,.9)); color: #2a1f8f;
    font-size: 72px; font-weight: 900; display: flex; align-items: center; justify-content: center; font-family: 'DIN Alternate', 'Bahnschrift', sans-serif;
    box-shadow: 0 16px 40px rgba(0,0,0,.35); animation: pop 0.5s cubic-bezier(.34,1.56,.64,1) both; } }
@keyframes pop { from { transform: scale(0.4) translateY(20px); opacity: 0; } to { transform: none; opacity: 1; } }
.qr-wrap { display: flex; align-items: center; justify-content: center; gap: 48px; }
.qr { width: 210px; height: 210px; padding: 12px; background: #fff; border-radius: 22px; box-shadow: 0 16px 40px rgba(0,0,0,.3); img { width: 100%; height: 100%; } }
.ring { position: relative; width: 190px; height: 190px;
  svg { width: 100%; height: 100%; transform: rotate(-90deg); }
  circle { fill: none; stroke-width: 9; } .bg { stroke: rgba(255,255,255,.12); }
  .fg { stroke: url(#none); stroke: #7cf3c0; stroke-linecap: round; stroke-dasharray: 327; transition: stroke-dashoffset 1s linear; }
  .rt { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; b { font-size: 40px; } span { font-size: 13px; opacity: 0.7; } } }
.tip { margin-top: 26px; opacity: 0.7; line-height: 1.8; font-size: 15px; }
.ops { margin-top: 20px; display: flex; justify-content: center; gap: 12px;
  .el-button:not(.el-button--danger) { background: rgba(255,255,255,.12); color: #fff; border-color: rgba(255,255,255,.25); } }
.idle { display: flex; flex-direction: column; align-items: center; gap: 14px;
  .idle-icon { width: 100px; height: 100px; border-radius: 30px; background: linear-gradient(135deg, #5b6cff, #a66cff); display: flex; align-items: center; justify-content: center; box-shadow: 0 20px 50px rgba(91,108,255,.5); }
  h2 { font-size: 30px; font-weight: 800; margin-top: 10px; } p { opacity: 0.7; }
  .seg { margin-top: 10px; }
  .start { height: 52px; padding: 0 40px; font-size: 18px; margin-top: 10px; } }
.right { display: flex; flex-direction: column; gap: 24px; }
.count { padding: 30px; text-align: center;
  .big { font-size: 110px; font-weight: 900; line-height: 1.1; margin-top: 8px; background: linear-gradient(135deg, #fff, #b9c1ff); -webkit-background-clip: text; background-clip: text; color: transparent;
    font-family: 'DIN Alternate', 'Bahnschrift', sans-serif; span { font-size: 40px; color: rgba(255,255,255,.5); -webkit-text-fill-color: rgba(255,255,255,.5); margin-left: 8px; } }
  .bar { height: 10px; border-radius: 10px; background: rgba(255,255,255,.12); overflow: hidden; margin-top: 14px; .inner { height: 100%; border-radius: 10px; background: linear-gradient(90deg, #7cf3c0, #5b6cff); transition: width 0.8s; } }
  .rate { margin-top: 12px; opacity: 0.8; b { font-size: 22px; color: #7cf3c0; } } }
.recent { padding: 24px; flex: 1; min-height: 260px;
  .live { font-size: 12px; padding: 2px 10px; border-radius: 999px; background: rgba(124,243,192,.15); color: #7cf3c0; display: inline-flex; align-items: center; gap: 6px; letter-spacing: 0;
    i { width: 6px; height: 6px; border-radius: 50%; background: #7cf3c0; animation: blink 1.2s infinite; } }
  .list { margin-top: 14px; display: flex; flex-direction: column; gap: 8px; max-height: 360px; overflow: hidden; }
  .ri { display: flex; align-items: center; gap: 12px; padding: 10px 14px; border-radius: 14px; background: rgba(255,255,255,.06); }
  .rn { flex: 1; font-size: 16px; font-weight: 600; } .rtm { opacity: 0.6; font-size: 14px; font-family: 'DIN Alternate', sans-serif; }
  .empty { text-align: center; opacity: 0.5; margin-top: 60px; } }
@keyframes blink { 50% { opacity: 0.3; } }
.slide-enter-active { transition: all 0.5s ease; }
.slide-enter-from { opacity: 0; transform: translateX(-30px); }
.slide-move { transition: transform 0.5s; }
@media (max-width: 1100px) { main { grid-template-columns: 1fr; } .code span { width: 64px; height: 84px; font-size: 48px; } .qr-wrap { flex-direction: column; gap: 20px; } }
</style>

<template>
  <div class="checkin-page">
    <div class="ck card">
      <template v-if="!activityId">
        <EmptyState text="缺少活动信息，请扫描现场二维码或从活动详情页进入签到" />
      </template>
      <template v-else-if="done">
        <svg class="check" viewBox="0 0 80 80"><circle cx="40" cy="40" r="36" class="c" /><path d="M24 41l11 11 21-23" class="p" /></svg>
        <h2>签到成功</h2>
        <p class="sub">{{ a?.title }}</p>
        <p class="time">{{ fmt(new Date(), 'YYYY-MM-DD HH:mm:ss') }}</p>
        <el-button type="primary" round size="large" class="w" @click="router.push(`/portal/activities/${activityId}`)">查看活动</el-button>
      </template>
      <template v-else>
        <div class="badge"><el-icon :size="30"><Iphone /></el-icon></div>
        <h2>活动签到</h2>
        <div v-if="a" class="act">
          <CoverImg :src="a.cover" :seed="a.title" :text="a.title" ratio="16 / 7" radius="12px" />
          <b>{{ a.title }}</b>
          <span>{{ timeRange(a.startTime, a.endTime) }} · {{ a.location }}</span>
        </div>
        <el-alert v-if="a && !a.mySignedUp" type="warning" :closable="false" show-icon title="你还没有报名该活动，无法签到" class="mb-16" />
        <el-alert v-else-if="a?.myCheckedIn" type="success" :closable="false" show-icon title="你已经签到过了" class="mb-16" />
        <template v-else>
          <p class="tip">输入现场大屏上的 6 位签到码</p>
          <CodeInput v-model="code" @complete="submit" />
          <el-button type="primary" round size="large" class="w mt-24" :loading="loading" :disabled="code.length !== 6" @click="submit">确认签到</el-button>
        </template>
      </template>
    </div>
  </div>
</template>

<script setup>
import { activityApi } from '@/api'
import { fmt, timeRange } from '@/utils/format'
import CodeInput from '@/components/CodeInput.vue'
import CoverImg from '@/components/CoverImg.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const activityId = route.query.activityId
const code = ref(String(route.query.code || ''))
const a = ref(null)
const loading = ref(false)
const done = ref(false)

async function submit() {
  if (code.value.length !== 6 || loading.value) return
  loading.value = true
  try {
    await activityApi.checkin(activityId, code.value)
    done.value = true
  } catch {
    code.value = ''
  } finally {
    loading.value = false
  }
}
onMounted(async () => {
  if (!activityId) return
  a.value = await activityApi.detail(activityId)
})
</script>

<style scoped lang="scss">
.checkin-page { min-height: calc(100vh - 200px); display: flex; align-items: center; justify-content: center; padding: 32px 16px;
  background: radial-gradient(circle at 20% 20%, rgba(91,108,255,.12), transparent 40%), radial-gradient(circle at 80% 80%, rgba(142,108,255,.12), transparent 40%); }
.ck { width: 100%; max-width: 440px; padding: 36px 28px; text-align: center;
  h2 { font-size: 24px; font-weight: 800; margin-top: 12px; }
  .badge { width: 64px; height: 64px; border-radius: 20px; margin: 0 auto; background: var(--c-grad); color: #fff; display: flex; align-items: center; justify-content: center; box-shadow: 0 12px 28px rgba(91,108,255,.35); }
  .act { margin: 20px 0; display: flex; flex-direction: column; gap: 6px; text-align: left; b { margin-top: 8px; font-size: 16px; } span { font-size: 13px; color: var(--c-text-3); } }
  .tip { color: var(--c-text-2); margin: 8px 0 18px; }
  .w { width: 100%; height: 46px; }
  .sub { color: var(--c-text-2); margin-top: 8px; }
  .time { color: var(--c-text-3); font-size: 13px; margin: 6px 0 24px; }
}
.check { width: 96px; height: 96px;
  .c { fill: none; stroke: #22C55E; stroke-width: 4; stroke-dasharray: 230; stroke-dashoffset: 230; animation: draw 0.6s ease forwards; }
  .p { fill: none; stroke: #22C55E; stroke-width: 5; stroke-linecap: round; stroke-linejoin: round; stroke-dasharray: 60; stroke-dashoffset: 60; animation: draw 0.4s 0.5s ease forwards; } }
@keyframes draw { to { stroke-dashoffset: 0; } }
</style>

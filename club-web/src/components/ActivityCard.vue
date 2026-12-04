<template>
  <div class="activity-card card hover-lift" :class="{ horizontal }" @click="go">
    <CoverImg :src="a.cover" :seed="a.title" :text="a.title" :ratio="horizontal ? '4 / 3' : '16 / 9'" class="cover">
      <div class="phase"><StatusTag type="phase" :value="a.phase" effect="dark" size="small" /></div>
      <div v-if="a.mySignedUp" class="signed"><el-icon><Select /></el-icon>{{ a.myCheckedIn ? '已签到' : '已报名' }}</div>
    </CoverImg>
    <div class="body">
      <h3 class="title ellipsis-2">{{ a.title }}</h3>
      <div class="info">
        <div><el-icon><Clock /></el-icon>{{ timeRange(a.startTime, a.endTime) }}</div>
        <div class="ellipsis"><el-icon><Location /></el-icon>{{ a.location }}</div>
      </div>
      <div class="progress">
        <div class="bar"><div class="inner" :style="{ width: pct + '%' }" /></div>
        <span class="num">{{ a.signupCount }}<template v-if="a.maxParticipants">/{{ a.maxParticipants }}</template> 人</span>
      </div>
      <div class="club">
        <img :src="a.clubLogo || genLogo(a.clubName, a.clubName)" />
        <span class="ellipsis">{{ a.clubName }}</span>
        <span v-if="a.avgRating" class="rating"><el-icon><StarFilled /></el-icon>{{ a.avgRating }}</span>
      </div>
    </div>
  </div>
</template>

<script setup>
import CoverImg from './CoverImg.vue'
import StatusTag from './StatusTag.vue'
import { genLogo } from '@/utils/placeholder'
import { timeRange } from '@/utils/format'

const props = defineProps({
  activity: { type: Object, required: true },
  horizontal: Boolean
})
const a = computed(() => props.activity)
const router = useRouter()
const go = () => router.push(`/portal/activities/${a.value.id}`)
const pct = computed(() => {
  if (!a.value.maxParticipants) return Math.min(100, a.value.signupCount * 2)
  return Math.min(100, Math.round((a.value.signupCount / a.value.maxParticipants) * 100))
})
</script>

<style scoped lang="scss">
.activity-card {
  overflow: hidden; cursor: pointer; display: flex; flex-direction: column;
  &:hover :deep(.cover img) { transform: scale(1.06); }
  .phase { position: absolute; left: 12px; top: 12px; }
  .signed {
    position: absolute; right: 12px; top: 12px; font-size: 12px; color: #fff; padding: 2px 10px; border-radius: 999px;
    background: rgba(34, 197, 94, 0.9); display: inline-flex; align-items: center; gap: 3px;
  }
  .body { padding: 14px 16px 16px; display: flex; flex-direction: column; flex: 1; }
  .title { font-size: 15px; font-weight: 700; line-height: 1.5; min-height: 45px; }
  .info { margin-top: 8px; font-size: 12px; color: var(--c-text-3); display: flex; flex-direction: column; gap: 4px;
    div { display: flex; align-items: center; gap: 5px; } }
  .progress { display: flex; align-items: center; gap: 10px; margin-top: 12px; font-size: 12px; color: var(--c-text-2);
    .bar { flex: 1; height: 6px; border-radius: 6px; background: var(--c-card-2); overflow: hidden; }
    .inner { height: 100%; border-radius: 6px; background: var(--c-grad); transition: width 0.6s; } }
  .club { display: flex; align-items: center; gap: 8px; margin-top: 12px; padding-top: 12px; border-top: 1px dashed var(--c-border); font-size: 12px; color: var(--c-text-2);
    img { width: 22px; height: 22px; border-radius: 6px; }
    .rating { margin-left: auto; color: #f59e0b; display: inline-flex; align-items: center; gap: 2px; font-weight: 600; } }

  &.horizontal {
    flex-direction: row;
    .cover { width: 220px; flex-shrink: 0; }
    .title { min-height: auto; }
  }
}
@media (max-width: 640px) {
  .activity-card.horizontal { flex-direction: column; .cover { width: 100%; } }
}
</style>

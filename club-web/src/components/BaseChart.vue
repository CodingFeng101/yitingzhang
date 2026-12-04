<template>
  <div class="base-chart" :style="{ height }">
    <v-chart v-if="option" :option="option" :theme="isDark ? 'club-dark' : 'club-light'" autoresize />
  </div>
</template>

<script setup>
import * as echarts from 'echarts'
import VChart from 'vue-echarts'
import { isDark } from '@/stores/app'

defineProps({
  option: Object,
  height: { type: String, default: '320px' }
})

const palette = ['#5B6CFF', '#22C55E', '#F59E0B', '#EC4899', '#06B6D4', '#A855F7', '#F97316', '#14B8A6']
const mk = (text, sub, line, split, tipBg) => ({
  color: palette,
  backgroundColor: 'transparent',
  textStyle: { color: sub, fontFamily: 'PingFang SC, Microsoft YaHei, sans-serif' },
  title: { textStyle: { color: text } },
  legend: { textStyle: { color: sub } },
  categoryAxis: { axisLine: { lineStyle: { color: line } }, axisTick: { show: false }, axisLabel: { color: sub }, splitLine: { show: false } },
  valueAxis: { axisLine: { show: false }, axisLabel: { color: sub }, splitLine: { lineStyle: { color: split, type: 'dashed' } } },
  tooltip: { backgroundColor: tipBg, borderColor: split, textStyle: { color: text }, extraCssText: 'border-radius:10px;box-shadow:0 6px 24px rgba(0,0,0,.12);' }
})
registerThemes(mk)
</script>

<script>
let registered = false
function registerThemes(mk) {
  if (registered) return
  echarts.registerTheme('club-light', mk('#1E293B', '#64748B', '#E2E8F0', '#EEF0F6', '#FFFFFF'))
  echarts.registerTheme('club-dark', mk('#E2E8F0', '#8B95AD', '#2C3250', '#262B42', '#1E2338'))
  registered = true
}
</script>

<style scoped>
.base-chart { width: 100%; }
</style>

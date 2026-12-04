<template>
  <span class="num">{{ display }}</span>
</template>

<script setup>
const props = defineProps({
  value: { type: Number, default: 0 },
  decimals: { type: Number, default: 0 },
  duration: { type: Number, default: 1200 },
  suffix: { type: String, default: '' }
})
const current = ref(0)
let raf
function run(from, to) {
  cancelAnimationFrame(raf)
  const start = performance.now()
  const step = (t) => {
    const p = Math.min(1, (t - start) / props.duration)
    const eased = 1 - Math.pow(1 - p, 3)
    current.value = from + (to - from) * eased
    if (p < 1) raf = requestAnimationFrame(step)
  }
  raf = requestAnimationFrame(step)
}
watch(() => props.value, (v, old) => run(old || 0, Number(v) || 0), { immediate: true })
onBeforeUnmount(() => cancelAnimationFrame(raf))
const display = computed(() => current.value.toLocaleString('zh-CN', { minimumFractionDigits: props.decimals, maximumFractionDigits: props.decimals }) + props.suffix)
</script>

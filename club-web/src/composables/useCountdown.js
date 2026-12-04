import dayjs from 'dayjs'

// 倒计时：target 为时间字符串的 ref/getter
export function useCountdown(target) {
  const now = ref(Date.now())
  const timer = setInterval(() => (now.value = Date.now()), 1000)
  onBeforeUnmount(() => clearInterval(timer))
  const diff = computed(() => {
    const t = toValue(target)
    return t ? Math.max(0, dayjs(t).valueOf() - now.value) : 0
  })
  const parts = computed(() => {
    let s = Math.floor(diff.value / 1000)
    const d = Math.floor(s / 86400); s %= 86400
    const h = Math.floor(s / 3600); s %= 3600
    const m = Math.floor(s / 60); s %= 60
    return { d, h, m, s }
  })
  return { diff, parts }
}

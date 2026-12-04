import dayjs from 'dayjs'
import relativeTime from 'dayjs/plugin/relativeTime'
import 'dayjs/locale/zh-cn'

dayjs.extend(relativeTime)
dayjs.locale('zh-cn')

export { dayjs }

export const fmt = (t, f = 'YYYY-MM-DD HH:mm') => (t ? dayjs(t).format(f) : '-')
export const fmtDate = (t) => fmt(t, 'YYYY-MM-DD')
export const fromNow = (t) => (t ? dayjs(t).fromNow() : '-')
export const nowStr = () => dayjs().format('YYYY-MM-DD HH:mm:ss')

// 活动时间段：同一天显示 "12月10日 14:00-17:00"
export function timeRange(start, end) {
  if (!start) return '-'
  const s = dayjs(start)
  const e = dayjs(end)
  if (s.isSame(e, 'day')) return `${s.format('M月D日 HH:mm')} - ${e.format('HH:mm')}`
  return `${s.format('M月D日 HH:mm')} - ${e.format('M月D日 HH:mm')}`
}

export function percent(v, digits = 0) {
  if (v === null || v === undefined || isNaN(v)) return '0%'
  return (v * 100).toFixed(digits) + '%'
}

export function fileSize(b) {
  if (!b) return '0B'
  if (b < 1024) return b + 'B'
  if (b < 1024 * 1024) return (b / 1024).toFixed(1) + 'KB'
  return (b / 1024 / 1024).toFixed(1) + 'MB'
}

export function greeting() {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 11) return '早上好'
  if (h < 13) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
}

export const stripHtml = (html = '') => html.replace(/<[^>]+>/g, '').replace(/&nbsp;/g, ' ').trim()

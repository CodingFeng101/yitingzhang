import { defineStore } from 'pinia'
import { useDark, useToggle } from '@vueuse/core'
import { messageApi } from '@/api'

export const isDark = useDark({ storageKey: 'club-theme' })
const toggle = useToggle(isDark)

// 带圆形扩散动画的主题切换
export function toggleDark(e) {
  if (!document.startViewTransition || !e) return toggle()
  const x = e.clientX
  const y = e.clientY
  const r = Math.hypot(Math.max(x, innerWidth - x), Math.max(y, innerHeight - y))
  const t = document.startViewTransition(() => toggle())
  t.ready.then(() => {
    document.documentElement.animate(
      { clipPath: [`circle(0px at ${x}px ${y}px)`, `circle(${r}px at ${x}px ${y}px)`] },
      { duration: 450, easing: 'ease-in-out', pseudoElement: '::view-transition-new(root)' }
    )
  })
}

export const useAppStore = defineStore('app', {
  state: () => ({
    collapsed: false,
    tabs: [], // 管理端标签页 { path, title }
    unread: 0
  }),
  actions: {
    addTab(route) {
      if (!route.meta?.title || route.meta.noTab) return
      if (!this.tabs.some((t) => t.path === route.path)) {
        this.tabs.push({ path: route.path, title: route.meta.title })
      }
    },
    removeTab(path) {
      this.tabs = this.tabs.filter((t) => t.path !== path)
    },
    async refreshUnread() {
      try { this.unread = await messageApi.unreadCount() } catch { /* 忽略 */ }
    }
  },
  persist: { pick: ['collapsed'] }
})

import { defineStore } from 'pinia'
import { authApi } from '@/api'

export const HOME_BY_ROLE = {
  ADMIN: '/admin/dashboard',
  LEADER: '/leader/dashboard',
  STUDENT: '/portal/home'
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: '',
    user: null,
    fetched: false // 本次打开页面后是否已刷新过用户信息（不持久化）
  }),
  getters: {
    role: (s) => s.user?.role,
    isAdmin: (s) => s.user?.role === 'ADMIN',
    isLeader: (s) => s.user?.role === 'LEADER',
    isStudent: (s) => s.user?.role === 'STUDENT',
    homePath: (s) => HOME_BY_ROLE[s.user?.role] || '/login'
  },
  actions: {
    async login(form) {
      const res = await authApi.login(form)
      this.token = res.token
      this.user = res.user
      this.fetched = true
      return res.user
    },
    async fetchMe() {
      this.user = await authApi.me()
      this.fetched = true
      return this.user
    },
    async logout() {
      try { await authApi.logout() } catch { /* 忽略 */ }
      this.clear()
    },
    clear() {
      this.token = ''
      this.user = null
      this.fetched = false
    }
  },
  persist: { pick: ['token', 'user'] }
})

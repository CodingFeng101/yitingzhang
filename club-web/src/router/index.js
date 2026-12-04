import { createRouter, createWebHashHistory } from 'vue-router'
import NProgress from 'nprogress'
import { useUserStore } from '@/stores/user'

NProgress.configure({ showSpinner: false })

const PortalLayout = () => import('@/layouts/PortalLayout.vue')
const AdminLayout = () => import('@/layouts/AdminLayout.vue')

// meta.menu: 出现在管理端侧边菜单；meta.icon: 菜单图标；meta.group: 菜单分组
export const adminChildren = [
  { path: 'dashboard', component: () => import('@/views/admin/Dashboard.vue'), meta: { title: '数据看板', icon: 'DataAnalysis', menu: true, affix: true } },
  { path: 'users', component: () => import('@/views/admin/Users.vue'), meta: { title: '用户管理', icon: 'User', menu: true, group: '基础管理' } },
  { path: 'categories', component: () => import('@/views/admin/Categories.vue'), meta: { title: '社团分类', icon: 'Grid', menu: true, group: '基础管理' } },
  { path: 'club-audit', component: () => import('@/views/admin/ClubAudit.vue'), meta: { title: '社团审核', icon: 'Stamp', menu: true, group: '社团管理', badge: 'club' } },
  { path: 'clubs', component: () => import('@/views/admin/Clubs.vue'), meta: { title: '社团列表', icon: 'OfficeBuilding', menu: true, group: '社团管理' } },
  { path: 'activity-audit', component: () => import('@/views/admin/ActivityAudit.vue'), meta: { title: '活动审核', icon: 'DocumentChecked', menu: true, group: '活动管理', badge: 'activity' } },
  { path: 'activities', component: () => import('@/views/admin/Activities.vue'), meta: { title: '活动列表', icon: 'Calendar', menu: true, group: '活动管理' } },
  { path: 'notices', component: () => import('@/views/common/NoticeManage.vue'), props: { mode: 'admin' }, meta: { title: '公告管理', icon: 'Notification', menu: true, group: '内容管理' } },
  { path: 'messages', component: () => import('@/views/common/Messages.vue'), meta: { title: '消息中心', icon: 'Bell' } },
  { path: 'profile', component: () => import('@/views/common/Profile.vue'), meta: { title: '个人设置', icon: 'Setting' } }
]

export const leaderChildren = [
  { path: 'dashboard', component: () => import('@/views/leader/Dashboard.vue'), meta: { title: '社团看板', icon: 'DataAnalysis', menu: true, affix: true } },
  { path: 'club', component: () => import('@/views/leader/Club.vue'), meta: { title: '社团资料', icon: 'OfficeBuilding', menu: true, group: '社团管理' } },
  { path: 'members', component: () => import('@/views/leader/Members.vue'), meta: { title: '成员管理', icon: 'User', menu: true, group: '社团管理', badge: 'member' } },
  { path: 'activities', component: () => import('@/views/leader/Activities.vue'), meta: { title: '活动管理', icon: 'Calendar', menu: true, group: '活动管理' } },
  { path: 'activities/:id/signups', component: () => import('@/views/leader/Signups.vue'), meta: { title: '报名名单', activeMenu: '/leader/activities' } },
  { path: 'activities/:id/photos', component: () => import('@/views/leader/Photos.vue'), meta: { title: '活动照片', activeMenu: '/leader/activities' } },
  { path: 'notices', component: () => import('@/views/common/NoticeManage.vue'), props: { mode: 'leader' }, meta: { title: '社团公告', icon: 'Notification', menu: true, group: '内容管理' } },
  { path: 'messages', component: () => import('@/views/common/Messages.vue'), meta: { title: '消息中心', icon: 'Bell' } },
  { path: 'profile', component: () => import('@/views/common/Profile.vue'), meta: { title: '个人设置', icon: 'Setting' } }
]

const routes = [
  { path: '/', redirect: '/login' },
  { path: '/login', component: () => import('@/views/auth/Login.vue'), meta: { public: true, title: '登录' } },
  { path: '/register', component: () => import('@/views/auth/Login.vue'), meta: { public: true, title: '注册' } },
  {
    path: '/portal',
    component: PortalLayout,
    redirect: '/portal/home',
    meta: { roles: ['STUDENT', 'LEADER'] },
    children: [
      { path: 'home', component: () => import('@/views/portal/Home.vue'), meta: { title: '首页' } },
      { path: 'clubs', component: () => import('@/views/portal/Clubs.vue'), meta: { title: '社团广场' } },
      { path: 'clubs/:id', component: () => import('@/views/portal/ClubDetail.vue'), meta: { title: '社团详情', nav: '/portal/clubs' } },
      { path: 'club-apply', component: () => import('@/views/portal/ClubApply.vue'), meta: { title: '创建社团', nav: '/portal/clubs' } },
      { path: 'activities', component: () => import('@/views/portal/Activities.vue'), meta: { title: '活动中心' } },
      { path: 'activities/:id', component: () => import('@/views/portal/ActivityDetail.vue'), meta: { title: '活动详情', nav: '/portal/activities' } },
      { path: 'checkin', component: () => import('@/views/portal/Checkin.vue'), meta: { title: '活动签到' } },
      { path: 'notices', component: () => import('@/views/portal/Notices.vue'), meta: { title: '通知公告' } },
      { path: 'notices/:id', component: () => import('@/views/portal/NoticeDetail.vue'), meta: { title: '公告详情', nav: '/portal/notices' } },
      { path: 'messages', component: () => import('@/views/common/Messages.vue'), meta: { title: '消息中心' } },
      { path: 'me', component: () => import('@/views/portal/Me.vue'), meta: { title: '个人中心' } }
    ]
  },
  { path: '/admin', component: AdminLayout, redirect: '/admin/dashboard', meta: { roles: ['ADMIN'] }, children: adminChildren },
  { path: '/leader', component: AdminLayout, redirect: '/leader/dashboard', meta: { roles: ['LEADER'] }, children: leaderChildren },
  { path: '/leader/activities/:id/checkin', component: () => import('@/views/leader/CheckinScreen.vue'), meta: { roles: ['LEADER'], title: '签到大屏' } },
  { path: '/403', component: () => import('@/views/error/Forbidden.vue'), meta: { public: true, title: '无权访问' } },
  { path: '/:pathMatch(.*)*', component: () => import('@/views/error/NotFound.vue'), meta: { public: true, title: '页面不存在' } }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes,
  scrollBehavior: (to, from, saved) => saved || { top: 0 }
})

router.beforeEach(async (to) => {
  NProgress.start()
  const userStore = useUserStore()

  if (to.meta.public) {
    if (userStore.token && ['/login', '/register'].includes(to.path)) return userStore.homePath
    return true
  }
  if (!userStore.token) return { path: '/login', query: { redirect: to.fullPath } }

  if (!userStore.fetched) {
    try {
      await userStore.fetchMe()
    } catch {
      userStore.clear()
      return { path: '/login', query: { redirect: to.fullPath } }
    }
  }

  const need = [...to.matched].reverse().find((r) => r.meta.roles)?.meta.roles
  if (need && !need.includes(userStore.role)) return '/403'
  return true
})

router.afterEach((to) => {
  NProgress.done()
  document.title = `${to.meta.title ? to.meta.title + ' · ' : ''}校园社团活动管理系统`
})

router.onError(() => NProgress.done())

export default router

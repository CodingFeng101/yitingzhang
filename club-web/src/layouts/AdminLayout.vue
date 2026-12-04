<template>
  <div class="admin-layout" :class="{ collapsed: app.collapsed }">
    <aside class="aside">
      <div class="logo" @click="router.push(base + '/dashboard')">
        <img src="@/assets/logo.svg" />
        <transition name="fade"><span v-show="!app.collapsed" class="t">社团家 · {{ isAdmin ? '管理中心' : '社团后台' }}</span></transition>
      </div>
      <div v-if="!isAdmin && user?.clubName && !app.collapsed" class="club-chip">
        <el-icon><OfficeBuilding /></el-icon><span class="ellipsis">{{ user.clubName }}</span>
      </div>
      <el-scrollbar class="menu-scroll">
        <el-menu :default-active="activeMenu" :collapse="app.collapsed" :collapse-transition="false" router class="menu">
          <template v-for="g in menuGroups" :key="g.name">
            <div v-if="g.name && !app.collapsed" class="group-title">{{ g.name }}</div>
            <el-menu-item v-for="m in g.items" :key="m.path" :index="m.path">
              <el-icon><component :is="m.icon" /></el-icon>
              <template #title>
                <span>{{ m.title }}</span>
                <span v-if="badges[m.badge]" class="m-badge">{{ badges[m.badge] }}</span>
              </template>
            </el-menu-item>
          </template>
        </el-menu>
      </el-scrollbar>
      <div class="aside-foot" @click="app.collapsed = !app.collapsed">
        <el-icon><component :is="app.collapsed ? 'Expand' : 'Fold'" /></el-icon>
        <span v-show="!app.collapsed">收起菜单</span>
      </div>
    </aside>

    <section class="right">
      <header class="topbar">
        <div class="left">
          <div class="icon-btn" @click="app.collapsed = !app.collapsed"><el-icon :size="18"><component :is="app.collapsed ? 'Expand' : 'Fold'" /></el-icon></div>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="base + '/dashboard'">{{ isAdmin ? '管理中心' : '社团后台' }}</el-breadcrumb-item>
            <el-breadcrumb-item v-if="route.meta.title && !route.meta.affix">{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="right-actions">
          <el-button v-if="!isAdmin" round class="portal-btn" @click="router.push('/portal/home')">
            <el-icon><HomeFilled /></el-icon>&nbsp;返回门户
          </el-button>
          <div class="icon-btn" title="全屏" @click="toggleFull"><el-icon :size="18"><FullScreen /></el-icon></div>
          <MessageBell :base="base" />
          <ThemeToggle />
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user">
              <UserAvatar :src="user?.avatar" :name="user?.realName" :size="32" />
              <div class="uinfo">
                <div class="n">{{ user?.realName }}</div>
                <div class="r">{{ isAdmin ? '系统管理员' : '社团负责人' }}</div>
              </div>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item :command="base + '/profile'" :icon="Setting">个人设置</el-dropdown-item>
                <el-dropdown-item :command="base + '/messages'" :icon="Bell">消息中心</el-dropdown-item>
                <el-dropdown-item v-if="!isAdmin" command="/portal/home" :icon="HomeFilled">返回门户</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </header>

      <div class="tabs">
        <el-scrollbar>
          <div class="tabs-inner">
            <router-link v-for="t in app.tabs" :key="t.path" :to="t.path" class="tab" :class="{ active: t.path === route.path }">
              <span>{{ t.title }}</span>
              <el-icon v-if="t.path !== base + '/dashboard'" class="close" @click.prevent.stop="closeTab(t.path)"><Close /></el-icon>
            </router-link>
          </div>
        </el-scrollbar>
      </div>

      <main class="content">
        <router-view v-slot="{ Component, route: r }">
          <transition name="fade-up" mode="out-in">
            <component :is="Component" :key="r.fullPath" />
          </transition>
        </router-view>
      </main>
    </section>
  </div>
</template>

<script setup>
import { ElMessageBox } from 'element-plus'
import { Setting, Bell, HomeFilled, SwitchButton } from '@element-plus/icons-vue'
import { useFullscreen, useEventListener } from '@vueuse/core'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { adminChildren, leaderChildren } from '@/router'
import { statsApi } from '@/api'
import MessageBell from '@/components/MessageBell.vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import UserAvatar from '@/components/UserAvatar.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const app = useAppStore()
const user = computed(() => userStore.user)
const isAdmin = computed(() => userStore.isAdmin)
const base = computed(() => (isAdmin.value ? '/admin' : '/leader'))
const { toggle: toggleFull } = useFullscreen()

const menuGroups = computed(() => {
  const children = isAdmin.value ? adminChildren : leaderChildren
  const groups = []
  children.filter((c) => c.meta?.menu).forEach((c) => {
    const name = c.meta.group || ''
    let g = groups.find((x) => x.name === name)
    if (!g) groups.push((g = { name, items: [] }))
    g.items.push({ path: `${base.value}/${c.path}`, title: c.meta.title, icon: c.meta.icon, badge: c.meta.badge })
  })
  return groups
})
const activeMenu = computed(() => route.meta.activeMenu || route.path)

// 菜单角标：待审核数量
const badges = reactive({ club: 0, activity: 0, member: 0 })
async function loadBadges() {
  try {
    if (isAdmin.value) {
      const o = await statsApi.adminOverview()
      badges.club = o.pendingClubCount
      badges.activity = o.pendingActivityCount
    } else {
      const o = await statsApi.leaderOverview()
      badges.member = o.pendingMemberCount
    }
  } catch { /* 忽略 */ }
}
useEventListener(window, 'club:badges', loadBadges)

// 标签页
function initTabs() {
  const home = (isAdmin.value ? adminChildren : leaderChildren)[0]
  const homePath = `${base.value}/dashboard`
  app.tabs = app.tabs.filter((t) => t.path.startsWith(base.value))
  if (!app.tabs.some((t) => t.path === homePath)) app.tabs.unshift({ path: homePath, title: home.meta.title })
}
function closeTab(path) {
  const idx = app.tabs.findIndex((t) => t.path === path)
  app.removeTab(path)
  if (route.path === path) router.push(app.tabs[Math.max(0, idx - 1)]?.path || base.value)
}
watch(() => route.path, () => {
  if (route.path.startsWith(base.value)) app.addTab(route)
  loadBadges()
}, { immediate: true })
initTabs()

async function onCommand(cmd) {
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    app.tabs = []
    router.replace('/login')
  } else router.push(cmd)
}
</script>

<style scoped lang="scss">
$aside: 232px;
$aside-c: 68px;
.admin-layout { display: flex; min-height: 100vh; }
.aside {
  position: fixed; left: 0; top: 0; bottom: 0; width: $aside; z-index: 20;
  background: var(--c-card); border-right: 1px solid var(--c-border);
  display: flex; flex-direction: column; transition: width 0.25s;
  .logo {
    height: 64px; display: flex; align-items: center; gap: 10px; padding: 0 18px; cursor: pointer; flex-shrink: 0;
    img { width: 34px; height: 34px; flex-shrink: 0; }
    .t { font-weight: 800; font-size: 16px; white-space: nowrap; background: var(--c-grad); -webkit-background-clip: text; background-clip: text; color: transparent; }
  }
  .club-chip {
    margin: 0 14px 8px; padding: 8px 12px; border-radius: 10px; background: var(--c-grad-soft); color: var(--c-primary);
    font-size: 13px; font-weight: 600; display: flex; align-items: center; gap: 6px;
  }
  .menu-scroll { flex: 1; }
  .menu { border-right: none; padding: 4px 10px; background: transparent;
    :deep(.el-menu-item) {
      height: 44px; border-radius: 10px; margin: 2px 0; color: var(--c-text-2);
      &:hover { background: var(--c-card-2); color: var(--c-primary); }
      &.is-active { background: var(--c-grad); color: #fff; box-shadow: 0 6px 16px rgba(91, 108, 255, 0.3); .m-badge { background: #fff; color: var(--c-primary); } }
    }
    &.el-menu--collapse { width: 100%; :deep(.el-menu-item) { padding: 0 !important; justify-content: center; } }
  }
  .group-title { font-size: 12px; color: var(--c-text-3); padding: 14px 12px 6px; }
  .m-badge { margin-left: auto; background: var(--c-danger); color: #fff; font-size: 11px; line-height: 18px; min-width: 18px; padding: 0 5px; border-radius: 9px; text-align: center; }
  .aside-foot {
    height: 48px; border-top: 1px solid var(--c-border); display: flex; align-items: center; justify-content: center; gap: 8px;
    color: var(--c-text-3); font-size: 13px; cursor: pointer; &:hover { color: var(--c-primary); }
  }
}
.right { flex: 1; margin-left: $aside; min-width: 0; transition: margin-left 0.25s; display: flex; flex-direction: column; }
.collapsed .aside { width: $aside-c; .logo { padding: 0 17px; } }
.collapsed .right { margin-left: $aside-c; }

.topbar {
  height: 64px; position: sticky; top: 0; z-index: 10; display: flex; align-items: center; justify-content: space-between;
  padding: 0 20px; background: color-mix(in srgb, var(--c-card) 85%, transparent); backdrop-filter: blur(12px);
  border-bottom: 1px solid var(--c-border);
  .left { display: flex; align-items: center; gap: 12px; }
  .right-actions { display: flex; align-items: center; gap: 6px; }
}
.icon-btn {
  width: 38px; height: 38px; border-radius: 10px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; color: var(--c-text-2); &:hover { background: var(--c-card-2); color: var(--c-primary); }
}
.portal-btn { margin-right: 6px; }
.user {
  display: flex; align-items: center; gap: 10px; cursor: pointer; padding: 4px 8px 4px 4px; border-radius: 12px; margin-left: 4px;
  &:hover { background: var(--c-card-2); }
  .n { font-size: 14px; font-weight: 600; color: var(--c-text); line-height: 1.2; }
  .r { font-size: 11px; color: var(--c-text-3); }
}
.tabs {
  background: var(--c-card); border-bottom: 1px solid var(--c-border); padding: 0 16px;
  .tabs-inner { display: flex; gap: 6px; padding: 8px 0; white-space: nowrap; }
  .tab {
    display: inline-flex; align-items: center; gap: 6px; padding: 5px 12px; border-radius: 8px; font-size: 13px;
    color: var(--c-text-2); background: var(--c-card-2); border: 1px solid transparent; transition: all 0.2s;
    &:hover { color: var(--c-primary); }
    &.active { color: var(--c-primary); background: var(--el-color-primary-light-9); border-color: var(--el-color-primary-light-7); font-weight: 500; }
    .close { font-size: 12px; border-radius: 50%; padding: 1px; &:hover { background: var(--c-danger); color: #fff; } }
  }
}
.content { padding: 20px; flex: 1; }
.fade-enter-active, .fade-leave-active { transition: opacity 0.2s; }
.fade-enter-from, .fade-leave-to { opacity: 0; }

@media (max-width: 900px) {
  .uinfo, .portal-btn { display: none; }
}
</style>

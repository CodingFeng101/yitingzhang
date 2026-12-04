<template>
  <div class="portal">
    <header class="header" :class="{ scrolled }">
      <div class="inner">
        <router-link to="/portal/home" class="brand">
          <img src="@/assets/logo.svg" />
          <div>
            <div class="name">社团家</div>
            <div class="sub">校园社团活动平台</div>
          </div>
        </router-link>

        <nav class="nav">
          <router-link v-for="n in navs" :key="n.path" :to="n.path" class="nav-item" :class="{ active: isActive(n.path) }">
            <el-icon><component :is="n.icon" /></el-icon>{{ n.label }}
          </router-link>
        </nav>

        <div class="actions">
          <el-input v-model="kw" class="search" placeholder="搜索活动…" :prefix-icon="Search" clearable @keyup.enter="search" />
          <MessageBell base="/portal" />
          <ThemeToggle />
          <el-dropdown trigger="click" @command="onCommand">
            <div class="user">
              <UserAvatar :src="user?.avatar" :name="user?.realName" :size="34" />
              <span class="uname">{{ user?.realName }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <div class="dd-head">
                  <div class="n">{{ user?.realName }}</div>
                  <StatusTag type="role" :value="user?.role" size="small" />
                </div>
                <el-dropdown-item command="/portal/me" :icon="UserIcon">个人中心</el-dropdown-item>
                <el-dropdown-item command="/portal/me?tab=signups" :icon="Tickets">我的报名</el-dropdown-item>
                <el-dropdown-item command="/portal/messages" :icon="Bell">消息中心</el-dropdown-item>
                <el-dropdown-item v-if="userStore.isLeader" command="/leader/dashboard" :icon="Monitor" divided>进入管理后台</el-dropdown-item>
                <el-dropdown-item command="logout" :icon="SwitchButton" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
          <div class="menu-btn" @click="drawer = true"><el-icon :size="22"><Menu /></el-icon></div>
        </div>
      </div>
    </header>

    <main class="main">
      <router-view v-slot="{ Component, route }">
        <transition name="fade-up" mode="out-in">
          <component :is="Component" :key="route.fullPath" />
        </transition>
      </router-view>
    </main>

    <footer class="footer">
      <div class="inner">
        <div class="f-brand"><img src="@/assets/logo.svg" /> 社团家 · 大学生校园社团活动管理系统</div>
        <div class="text-3">发现热爱，遇见同好 · © {{ new Date().getFullYear() }} 校团委社团管理中心</div>
      </div>
    </footer>

    <el-drawer v-model="drawer" direction="rtl" size="260px" title="导航">
      <div class="m-nav">
        <router-link v-for="n in navs" :key="n.path" :to="n.path" class="m-item" @click="drawer = false">
          <el-icon><component :is="n.icon" /></el-icon>{{ n.label }}
        </router-link>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ElMessageBox } from 'element-plus'
import { Search, User as UserIcon, Tickets, Bell, Monitor, SwitchButton } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import MessageBell from '@/components/MessageBell.vue'
import ThemeToggle from '@/components/ThemeToggle.vue'
import UserAvatar from '@/components/UserAvatar.vue'
import StatusTag from '@/components/StatusTag.vue'

const userStore = useUserStore()
const user = computed(() => userStore.user)
const route = useRoute()
const router = useRouter()
const kw = ref('')
const drawer = ref(false)
const scrolled = ref(false)

const navs = [
  { path: '/portal/home', label: '首页', icon: 'HomeFilled' },
  { path: '/portal/clubs', label: '社团广场', icon: 'OfficeBuilding' },
  { path: '/portal/activities', label: '活动中心', icon: 'Calendar' },
  { path: '/portal/notices', label: '通知公告', icon: 'Notification' }
]
const isActive = (p) => route.path === p || route.meta.nav === p

function search() {
  router.push({ path: '/portal/activities', query: kw.value ? { keyword: kw.value } : {} })
}
async function onCommand(cmd) {
  if (cmd === 'logout') {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', { type: 'warning' })
    await userStore.logout()
    router.replace('/login')
  } else router.push(cmd)
}
const onScroll = () => (scrolled.value = window.scrollY > 10)
onMounted(() => window.addEventListener('scroll', onScroll, { passive: true }))
onBeforeUnmount(() => window.removeEventListener('scroll', onScroll))
</script>

<style scoped lang="scss">
.portal { min-height: 100vh; display: flex; flex-direction: column; }
.header {
  position: sticky; top: 0; z-index: 100; height: var(--header-h);
  background: var(--c-card); border-bottom: 1px solid var(--c-border); transition: all 0.3s;
  &.scrolled { background: color-mix(in srgb, var(--c-card) 78%, transparent); backdrop-filter: saturate(180%) blur(14px); box-shadow: var(--shadow); }
  .inner { max-width: 1280px; margin: 0 auto; height: 100%; padding: 0 24px; display: flex; align-items: center; gap: 28px; }
}
.brand {
  display: flex; align-items: center; gap: 10px; flex-shrink: 0;
  img { width: 38px; height: 38px; }
  .name { font-size: 18px; font-weight: 800; background: var(--c-grad); -webkit-background-clip: text; background-clip: text; color: transparent; line-height: 1.2; }
  .sub { font-size: 11px; color: var(--c-text-3); }
}
.nav { display: flex; gap: 4px; }
.nav-item {
  display: flex; align-items: center; gap: 6px; padding: 8px 14px; border-radius: 10px; font-size: 15px; color: var(--c-text-2);
  transition: all 0.2s; position: relative;
  &:hover { color: var(--c-primary); background: var(--c-card-2); }
  &.active { color: var(--c-primary); font-weight: 600; background: var(--c-grad-soft); }
}
.actions { margin-left: auto; display: flex; align-items: center; gap: 6px; }
.search { width: 200px; margin-right: 6px; :deep(.el-input__wrapper) { border-radius: 999px; background: var(--c-card-2); box-shadow: none; } }
.user {
  display: flex; align-items: center; gap: 8px; cursor: pointer; padding: 4px 8px 4px 4px; border-radius: 999px; transition: background 0.2s; margin-left: 4px;
  &:hover { background: var(--c-card-2); }
  .uname { font-size: 14px; color: var(--c-text); max-width: 80px; }
}
.dd-head { padding: 8px 16px 10px; border-bottom: 1px solid var(--c-border); margin-bottom: 4px; display: flex; align-items: center; gap: 8px; .n { font-weight: 600; } }
.menu-btn { display: none; cursor: pointer; padding: 6px; color: var(--c-text-2); }
.main { flex: 1; }
.footer {
  margin-top: 40px; border-top: 1px solid var(--c-border); background: var(--c-card);
  .inner { max-width: 1280px; margin: 0 auto; padding: 24px; display: flex; justify-content: space-between; align-items: center; font-size: 13px; flex-wrap: wrap; gap: 8px; }
  .f-brand { display: flex; align-items: center; gap: 8px; font-weight: 600; color: var(--c-text-2); img { width: 22px; } }
}
.m-nav { display: flex; flex-direction: column; gap: 4px; }
.m-item { display: flex; align-items: center; gap: 10px; padding: 12px 14px; border-radius: 10px; color: var(--c-text-2);
  &.router-link-active { background: var(--c-grad-soft); color: var(--c-primary); } }

@media (max-width: 1024px) { .search { display: none; } }
@media (max-width: 860px) {
  .nav, .uname { display: none; }
  .menu-btn { display: block; }
  .header .inner { padding: 0 14px; }
}
</style>

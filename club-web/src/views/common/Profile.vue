<template>
  <div class="profile-page">
    <div class="card left">
      <div class="bg" />
      <UserAvatar :src="user?.avatar" :name="user?.realName" :size="88" class="av" />
      <div class="n">{{ user?.realName }}</div>
      <StatusTag type="role" :value="user?.role" />
      <div class="rows">
        <div><span>账号</span>{{ user?.username }}</div>
        <div v-if="user?.clubName"><span>负责社团</span>{{ user.clubName }}</div>
        <div><span>手机</span>{{ user?.phone || '-' }}</div>
        <div><span>邮箱</span>{{ user?.email || '-' }}</div>
        <div><span>注册时间</span>{{ fmtDate(user?.createTime) }}</div>
        <div><span>上次登录</span>{{ fmt(user?.lastLoginTime) }}</div>
      </div>
    </div>
    <div class="card right">
      <el-tabs v-model="tab">
        <el-tab-pane label="基本资料" name="profile"><ProfileForm /></el-tab-pane>
        <el-tab-pane label="修改密码" name="password"><PasswordForm /></el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>

<script setup>
import { useUserStore } from '@/stores/user'
import { fmt, fmtDate } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import StatusTag from '@/components/StatusTag.vue'
import ProfileForm from '@/components/ProfileForm.vue'
import PasswordForm from '@/components/PasswordForm.vue'

const userStore = useUserStore()
const user = computed(() => userStore.user)
const tab = ref('profile')
</script>

<style scoped lang="scss">
.profile-page { display: grid; grid-template-columns: 300px 1fr; gap: 20px; align-items: start; }
.left { overflow: hidden; text-align: center; padding-bottom: 20px;
  .bg { height: 90px; background: var(--c-grad); }
  .av { margin-top: -44px; border: 4px solid var(--c-card); border-radius: 50%; }
  .n { font-size: 20px; font-weight: 800; margin: 8px 0 6px; }
  .rows { text-align: left; margin: 18px 20px 0; display: flex; flex-direction: column; gap: 12px; font-size: 14px;
    div { display: flex; justify-content: space-between; gap: 8px; } span { color: var(--c-text-3); } }
}
.right { padding: 8px 24px 24px; }
@media (max-width: 900px) { .profile-page { grid-template-columns: 1fr; } }
</style>

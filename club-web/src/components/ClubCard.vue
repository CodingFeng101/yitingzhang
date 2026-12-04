<template>
  <div class="club-card card hover-lift" @click="go">
    <CoverImg :src="club.cover" :seed="club.name + 'cover'" ratio="16 / 7" class="cover" />
    <div class="logo-wrap">
      <img :src="club.logo || genLogo(club.name, club.name)" class="logo" />
    </div>
    <div class="body">
      <div class="name-row">
        <h3 class="name ellipsis">{{ club.name }}</h3>
        <span class="cat" :style="{ color, background: color + '1A' }">{{ club.categoryName }}</span>
      </div>
      <p class="intro ellipsis-2">{{ club.intro || '这个社团还没有简介～' }}</p>
      <div class="foot">
        <div class="meta">
          <span><el-icon><User /></el-icon>{{ club.memberCount }} 成员</span>
          <span><el-icon><Calendar /></el-icon>{{ club.activityCount }} 活动</span>
        </div>
        <template v-if="showAction">
          <el-tag v-if="club.myStatus === 1" type="success" round effect="light">已加入</el-tag>
          <el-tag v-else-if="club.myStatus === 0" type="warning" round effect="light">审批中</el-tag>
          <el-button v-else type="primary" size="small" round @click.stop="join">申请加入</el-button>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup>
import CoverImg from './CoverImg.vue'
import { genLogo } from '@/utils/placeholder'
import { categoryColor } from '@/constants/dict'
import { joinClub } from '@/composables/useClubJoin'

const props = defineProps({
  club: { type: Object, required: true },
  showAction: { type: Boolean, default: true }
})
const emit = defineEmits(['joined'])
const router = useRouter()
const color = computed(() => categoryColor(props.club.categoryName, props.club.categoryId))
const go = () => router.push(`/portal/clubs/${props.club.id}`)
async function join() {
  try {
    await joinClub(props.club)
    emit('joined')
  } catch { /* 取消 */ }
}
</script>

<style scoped lang="scss">
.club-card {
  overflow: hidden; cursor: pointer; position: relative;
  &:hover :deep(.cover img) { transform: scale(1.06); }
  .logo-wrap { position: relative; height: 0; padding-left: 18px; }
  .logo {
    position: absolute; top: -30px; width: 60px; height: 60px; border-radius: 16px;
    border: 3px solid var(--c-card); box-shadow: var(--shadow); object-fit: cover; background: var(--c-card);
  }
  .body { padding: 38px 18px 16px; }
  .name-row { display: flex; align-items: center; gap: 8px; }
  .name { font-size: 16px; font-weight: 700; flex: 1; min-width: 0; }
  .cat { font-size: 12px; padding: 2px 10px; border-radius: 999px; flex-shrink: 0; font-weight: 500; }
  .intro { margin-top: 8px; font-size: 13px; color: var(--c-text-2); line-height: 1.6; min-height: 42px; }
  .foot { display: flex; align-items: center; justify-content: space-between; margin-top: 14px; }
  .meta { display: flex; gap: 14px; font-size: 12px; color: var(--c-text-3);
    span { display: inline-flex; align-items: center; gap: 4px; } }
}
</style>

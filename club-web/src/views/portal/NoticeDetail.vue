<template>
  <div v-loading="loading" class="page-container nd">
    <article v-if="n" class="card article">
      <el-button link class="back" @click="router.back()"><el-icon><ArrowLeft /></el-icon>&nbsp;返回</el-button>
      <div class="tags">
        <el-tag v-if="n.isTop" type="danger" effect="dark" round size="small">置顶</el-tag>
        <StatusTag type="notice" :value="n.scope" size="small" />
      </div>
      <h1>{{ n.title }}</h1>
      <div class="meta">
        <span><el-icon><OfficeBuilding /></el-icon>{{ n.clubName || '校团委社团管理中心' }}</span>
        <span><el-icon><User /></el-icon>{{ n.publisherName }}</span>
        <span><el-icon><Clock /></el-icon>{{ fmt(n.createTime) }}</span>
        <span><el-icon><View /></el-icon>{{ n.viewCount }} 次浏览</span>
      </div>
      <el-divider />
      <div class="rich-view" v-html="n.content" />
    </article>
  </div>
</template>

<script setup>
import { noticeApi } from '@/api'
import { fmt } from '@/utils/format'
import StatusTag from '@/components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const n = ref(null)
const loading = ref(true)
onMounted(async () => {
  try { n.value = await noticeApi.detail(route.params.id) } finally { loading.value = false }
})
</script>

<style scoped lang="scss">
.nd { max-width: 880px; min-height: 50vh; }
.article { padding: 32px 48px 48px;
  .back { margin-bottom: 16px; color: var(--c-text-3); }
  .tags { display: flex; gap: 8px; }
  h1 { font-size: 28px; font-weight: 800; margin-top: 12px; line-height: 1.4; }
  .meta { display: flex; flex-wrap: wrap; gap: 20px; margin-top: 14px; font-size: 13px; color: var(--c-text-3); span { display: inline-flex; align-items: center; gap: 5px; } }
  .rich-view { font-size: 16px; }
}
@media (max-width: 640px) { .article { padding: 20px; } }
</style>

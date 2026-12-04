<template>
  <div class="page-container notices">
    <aside class="card side">
      <div class="st">公告分类</div>
      <div v-for="t in tabs" :key="t.label" class="si" :class="{ active: query.scope === t.value }" @click="setScope(t.value)">
        <el-icon><component :is="t.icon" /></el-icon>{{ t.label }}
      </div>
    </aside>
    <section class="main">
      <div class="card toolbar">
        <div class="section-title">通知公告</div>
        <el-input v-model="query.keyword" placeholder="搜索公告" :prefix-icon="Search" clearable style="width: 260px" @keyup.enter="search" @clear="search" />
      </div>
      <div v-loading="loading" class="list">
        <div v-for="n in list" :key="n.id" class="item card hover-lift" @click="router.push(`/portal/notices/${n.id}`)">
          <div class="date"><b>{{ dayjs(n.createTime).format('DD') }}</b><span>{{ dayjs(n.createTime).format('YYYY-MM') }}</span></div>
          <div class="body">
            <div class="title">
              <el-tag v-if="n.isTop" type="danger" effect="dark" size="small" round>置顶</el-tag>
              <StatusTag type="notice" :value="n.scope" size="small" />
              <span class="ellipsis">{{ n.title }}</span>
            </div>
            <p class="ellipsis-2">{{ n.summary }}</p>
            <div class="meta">
              <span><el-icon><OfficeBuilding /></el-icon>{{ n.clubName || '校团委社团管理中心' }}</span>
              <span><el-icon><User /></el-icon>{{ n.publisherName }}</span>
              <span><el-icon><View /></el-icon>{{ n.viewCount }}</span>
            </div>
          </div>
          <el-icon class="arrow"><ArrowRight /></el-icon>
        </div>
        <EmptyState v-if="!loading && !list.length" text="暂无公告" />
      </div>
      <div v-if="total > query.pageSize" class="pager">
        <el-pagination v-model:current-page="query.pageNum" :page-size="query.pageSize" :total="total" layout="prev, pager, next" background @current-change="load" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { Search } from '@element-plus/icons-vue'
import { noticeApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { dayjs } from '@/utils/format'
import StatusTag from '@/components/StatusTag.vue'
import EmptyState from '@/components/EmptyState.vue'

const router = useRouter()
const tabs = [
  { label: '全部公告', value: undefined, icon: 'Notification' },
  { label: '全局公告', value: 0, icon: 'Promotion' },
  { label: '我的社团', value: 1, icon: 'OfficeBuilding' }
]
const { query, list, total, loading, load, search } = useTable(noticeApi.page, {})
const setScope = (v) => { query.scope = v; search() }
</script>

<style scoped lang="scss">
.notices { display: grid; grid-template-columns: 200px 1fr; gap: 20px; align-items: start; }
.side { padding: 14px; position: sticky; top: calc(var(--header-h) + 16px);
  .st { font-size: 13px; font-weight: 700; margin: 4px 8px 10px; }
  .si { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 10px; cursor: pointer; color: var(--c-text-2); font-size: 14px;
    &:hover { background: var(--c-card-2); } &.active { background: var(--c-grad-soft); color: var(--c-primary); font-weight: 600; } } }
.toolbar { display: flex; justify-content: space-between; align-items: center; padding: 14px 20px; margin-bottom: 16px; }
.list { display: flex; flex-direction: column; gap: 14px; min-height: 200px; }
.item { display: flex; align-items: center; gap: 20px; padding: 18px 22px; cursor: pointer;
  .date { width: 64px; height: 64px; flex-shrink: 0; border-radius: 16px; background: var(--c-grad); color: #fff; display: flex; flex-direction: column; align-items: center; justify-content: center;
    b { font-size: 24px; line-height: 1.1; } span { font-size: 11px; opacity: 0.85; } }
  .body { flex: 1; min-width: 0; }
  .title { display: flex; align-items: center; gap: 8px; font-size: 16px; font-weight: 700; }
  p { margin-top: 8px; font-size: 13px; color: var(--c-text-2); line-height: 1.6; }
  .meta { display: flex; gap: 18px; margin-top: 10px; font-size: 12px; color: var(--c-text-3); span { display: inline-flex; align-items: center; gap: 4px; } }
  .arrow { color: var(--c-text-3); transition: transform 0.2s; }
  &:hover .arrow { transform: translateX(4px); color: var(--c-primary); }
}
.pager { display: flex; justify-content: center; margin-top: 24px; }
@media (max-width: 800px) { .notices { grid-template-columns: 1fr; } .side { position: static; } }
</style>

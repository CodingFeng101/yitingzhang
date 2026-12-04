<template>
  <div class="page-container acts">
    <aside class="filters card">
      <div class="fg">
        <div class="ft">活动阶段</div>
        <div v-for="p in phases" :key="p.value ?? 'all'" class="fi" :class="{ active: query.phase === p.value }" @click="set('phase', p.value)">
          <span class="dot" :style="{ background: p.color }" />{{ p.label }}
        </div>
      </div>
      <div class="fg">
        <div class="ft">社团分类</div>
        <div class="fi" :class="{ active: !query.categoryId }" @click="set('categoryId', undefined)"><el-icon><Grid /></el-icon>全部分类</div>
        <div v-for="c in categories" :key="c.id" class="fi" :class="{ active: query.categoryId === c.id }" @click="set('categoryId', c.id)">
          <el-icon :style="{ color: categoryColor(c.name, c.id) }"><component :is="c.icon || 'Star'" /></el-icon>{{ c.name }}
        </div>
      </div>
      <div class="fg">
        <div class="ft">主办社团</div>
        <el-select v-model="query.clubId" placeholder="全部社团" clearable filterable style="width: 100%" @change="search">
          <el-option v-for="c in clubs" :key="c.id" :label="c.name" :value="c.id" />
        </el-select>
      </div>
    </aside>

    <section class="main">
      <div class="toolbar card">
        <el-input v-model="query.keyword" placeholder="搜索活动名称、地点" :prefix-icon="Search" clearable class="kw" @keyup.enter="search" @clear="search" />
        <el-segmented v-model="query.sort" :options="sorts" @change="search" />
        <div class="views">
          <div :class="{ on: view === 'grid' }" @click="view = 'grid'"><el-icon><Grid /></el-icon></div>
          <div :class="{ on: view === 'list' }" @click="view = 'list'"><el-icon><List /></el-icon></div>
        </div>
      </div>
      <div class="result-tip">共找到 <b>{{ total }}</b> 个活动</div>
      <div v-loading="loading" :class="view === 'grid' ? 'grid' : 'list'">
        <ActivityCard v-for="a in list" :key="a.id" :activity="a" :horizontal="view === 'list'" />
      </div>
      <EmptyState v-if="!loading && !list.length" text="没有找到符合条件的活动" />
      <div v-if="total > query.pageSize" class="pager">
        <el-pagination v-model:current-page="query.pageNum" :page-size="query.pageSize" :total="total" layout="prev, pager, next" background @current-change="load" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { Search } from '@element-plus/icons-vue'
import { activityApi, categoryApi, clubApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { categoryColor } from '@/constants/dict'
import ActivityCard from '@/components/ActivityCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const view = ref('grid')
const categories = ref([])
const clubs = ref([])
const phases = [
  { label: '全部活动', value: undefined, color: '#94A3B8' },
  { label: '报名中', value: 'SIGNING_UP', color: '#22C55E' },
  { label: '未开始报名', value: 'NOT_STARTED', color: '#64748B' },
  { label: '报名截止', value: 'SIGNUP_CLOSED', color: '#F59E0B' },
  { label: '进行中', value: 'ONGOING', color: '#5B6CFF' },
  { label: '已结束', value: 'ENDED', color: '#CBD5E1' }
]
const sorts = [{ label: '最新', value: 'latest' }, { label: '最热', value: 'hot' }, { label: '即将开始', value: 'upcoming' }]
const { query, list, total, loading, load, search } = useTable(activityApi.page, {
  sort: 'latest',
  keyword: route.query.keyword || undefined,
  phase: route.query.phase || undefined,
  categoryId: route.query.categoryId ? Number(route.query.categoryId) : undefined
}, { pageSize: 12 })
const set = (k, v) => { query[k] = v; search() }

onMounted(async () => {
  categories.value = await categoryApi.list()
  clubs.value = (await clubApi.page({ pageSize: 100 })).records
})
</script>

<style scoped lang="scss">
.acts { display: grid; grid-template-columns: 230px 1fr; gap: 20px; align-items: start; }
.filters { padding: 16px; position: sticky; top: calc(var(--header-h) + 16px);
  .fg + .fg { margin-top: 18px; padding-top: 16px; border-top: 1px solid var(--c-border); }
  .ft { font-size: 13px; font-weight: 700; color: var(--c-text); margin-bottom: 8px; }
  .fi { display: flex; align-items: center; gap: 10px; padding: 8px 12px; border-radius: 10px; font-size: 14px; color: var(--c-text-2); cursor: pointer; transition: all 0.2s;
    &:hover { background: var(--c-card-2); }
    &.active { background: var(--c-grad-soft); color: var(--c-primary); font-weight: 600; } }
  .dot { width: 8px; height: 8px; border-radius: 50%; }
}
.toolbar { display: flex; align-items: center; gap: 12px; padding: 12px 16px;
  .kw { flex: 1; max-width: 360px; }
  .views { margin-left: auto; display: flex; gap: 4px; background: var(--c-card-2); padding: 3px; border-radius: 10px;
    div { width: 32px; height: 28px; display: flex; align-items: center; justify-content: center; border-radius: 8px; cursor: pointer; color: var(--c-text-3);
      &.on { background: var(--c-card); color: var(--c-primary); box-shadow: var(--shadow); } } }
}
.result-tip { margin: 14px 2px; font-size: 13px; color: var(--c-text-3); b { color: var(--c-primary); } }
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); gap: 20px; min-height: 200px; }
.list { display: flex; flex-direction: column; gap: 16px; min-height: 200px; }
.pager { display: flex; justify-content: center; margin-top: 28px; }
@media (max-width: 900px) { .acts { grid-template-columns: 1fr; } .filters { position: static; } }
</style>

<template>
  <div class="page-container">
    <div class="page-hero">
      <div>
        <h1>社团广场</h1>
        <p>{{ total }} 个社团等你加入，总有一个适合你</p>
      </div>
      <el-button v-if="!userStore.isLeader" type="primary" size="large" round @click="router.push('/portal/club-apply')">
        <el-icon><CirclePlus /></el-icon>&nbsp;我要创建社团
      </el-button>
    </div>

    <div class="filter card">
      <div class="chips">
        <div class="chip" :class="{ active: !query.categoryId }" @click="setCat(undefined)">全部</div>
        <div v-for="c in categories" :key="c.id" class="chip" :class="{ active: query.categoryId === c.id }"
             :style="query.categoryId === c.id ? { background: categoryColor(c.name, c.id), borderColor: categoryColor(c.name, c.id) } : null"
             @click="setCat(c.id)">
          <el-icon><component :is="c.icon || 'Star'" /></el-icon>{{ c.name }}<span class="cnt">{{ c.clubCount }}</span>
        </div>
      </div>
      <div class="right">
        <el-input v-model="query.keyword" placeholder="搜索社团名称或简介" :prefix-icon="Search" clearable style="width: 240px" @keyup.enter="search" @clear="search" />
        <el-segmented v-model="query.sort" :options="[{ label: '最热', value: 'hot' }, { label: '最新', value: 'new' }]" @change="search" />
      </div>
    </div>

    <div v-loading="loading" class="grid">
      <ClubCard v-for="c in list" :key="c.id" :club="c" @joined="load" />
    </div>
    <EmptyState v-if="!loading && !list.length" text="没有找到相关社团" />
    <div v-if="total > query.pageSize" class="pager">
      <el-pagination v-model:current-page="query.pageNum" :page-size="query.pageSize" :total="total" layout="prev, pager, next" background @current-change="load" />
    </div>
  </div>
</template>

<script setup>
import { Search } from '@element-plus/icons-vue'
import { clubApi, categoryApi } from '@/api'
import { useUserStore } from '@/stores/user'
import { useTable } from '@/composables/useTable'
import { categoryColor } from '@/constants/dict'
import ClubCard from '@/components/ClubCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const categories = ref([])
const { query, list, total, loading, load, search } = useTable(clubApi.page, {
  sort: 'hot',
  categoryId: route.query.categoryId ? Number(route.query.categoryId) : undefined
}, { pageSize: 12 })
const setCat = (id) => { query.categoryId = id; search() }
onMounted(async () => (categories.value = await categoryApi.list()))
</script>

<style scoped lang="scss">
.page-hero {
  display: flex; justify-content: space-between; align-items: center; padding: 32px 36px; border-radius: 20px; margin-bottom: 20px;
  background: var(--c-grad); color: #fff; position: relative; overflow: hidden;
  &::after { content: ''; position: absolute; right: -60px; top: -80px; width: 260px; height: 260px; border-radius: 50%; background: rgba(255,255,255,.12); }
  h1 { font-size: 28px; font-weight: 800; }
  p { margin-top: 8px; opacity: 0.85; }
  .el-button { background: #fff !important; color: var(--c-primary) !important; position: relative; z-index: 1; font-weight: 600; }
}
.filter { display: flex; justify-content: space-between; align-items: center; gap: 16px; padding: 14px 18px; margin-bottom: 20px; flex-wrap: wrap;
  .chips { display: flex; flex-wrap: wrap; gap: 8px; }
  .chip { display: inline-flex; align-items: center; gap: 5px; padding: 6px 14px; border-radius: 999px; border: 1px solid var(--c-border);
    font-size: 13px; cursor: pointer; color: var(--c-text-2); transition: all 0.2s; background: var(--c-card);
    &:hover { border-color: var(--c-primary); color: var(--c-primary); }
    &.active { background: var(--c-primary); border-color: var(--c-primary); color: #fff; .cnt { background: rgba(255,255,255,.25); color: #fff; } }
    .cnt { font-size: 11px; padding: 0 6px; border-radius: 8px; background: var(--c-card-2); color: var(--c-text-3); } }
  .right { display: flex; gap: 10px; align-items: center; }
}
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(280px, 1fr)); gap: 20px; min-height: 200px; }
.pager { display: flex; justify-content: center; margin-top: 28px; }
</style>

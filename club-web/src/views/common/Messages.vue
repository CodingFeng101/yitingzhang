<template>
  <div :class="inPortal ? 'page-container' : ''" class="messages">
    <aside class="card side">
      <div class="st">消息分类</div>
      <div class="si" :class="{ active: !query.type }" @click="setType(undefined)"><el-icon><Message /></el-icon>全部消息</div>
      <div v-for="(t, k) in MESSAGE_TYPE" :key="k" class="si" :class="{ active: query.type === k }" @click="setType(k)">
        <el-icon :style="{ color: t.color }"><component :is="t.icon" /></el-icon>{{ t.label }}
      </div>
    </aside>
    <section class="card main">
      <div class="toolbar">
        <el-segmented v-model="readFilter" :options="[{ label: '全部', value: '' }, { label: '未读', value: 0 }, { label: '已读', value: 1 }]" @change="onRead" />
        <el-button :disabled="!app.unread" round @click="readAll"><el-icon><Finished /></el-icon>&nbsp;全部标为已读</el-button>
      </div>
      <div v-loading="loading" class="list">
        <transition-group name="fade-up">
          <div v-for="m in list" :key="m.id" class="item" :class="{ unread: !m.isRead }" @click="open(m)">
            <div class="ico" :style="{ background: (MESSAGE_TYPE[m.type]?.color || '#5B6CFF') + '1F', color: MESSAGE_TYPE[m.type]?.color }">
              <el-icon :size="20"><component :is="MESSAGE_TYPE[m.type]?.icon || 'Bell'" /></el-icon>
            </div>
            <div class="body">
              <div class="t"><span class="ellipsis">{{ m.title }}</span><el-tag size="small" round effect="plain">{{ MESSAGE_TYPE[m.type]?.label }}</el-tag></div>
              <p>{{ m.content }}</p>
              <div class="time">{{ fmt(m.createTime) }} · {{ fromNow(m.createTime) }}</div>
            </div>
            <div class="ops" @click.stop>
              <el-button v-if="!m.isRead" link type="primary" @click="read(m)">标为已读</el-button>
              <el-button link type="danger" @click="remove(m)">删除</el-button>
            </div>
          </div>
        </transition-group>
        <EmptyState v-if="!loading && !list.length" text="暂无消息" />
      </div>
      <div v-if="total > query.pageSize" class="pager">
        <el-pagination v-model:current-page="query.pageNum" :page-size="query.pageSize" :total="total" layout="total, prev, pager, next" background @current-change="load" />
      </div>
    </section>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { messageApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { useTable } from '@/composables/useTable'
import { MESSAGE_TYPE } from '@/constants/dict'
import { fmt, fromNow } from '@/utils/format'
import { messageLink } from '@/utils/messageLink'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const app = useAppStore()
const inPortal = computed(() => route.path.startsWith('/portal'))
const readFilter = ref('')
const { query, list, total, loading, load, search } = useTable(messageApi.page, {})
const setType = (t) => { query.type = t; search() }
const onRead = (v) => { query.isRead = v === '' ? undefined : v; search() }

async function read(m) {
  await messageApi.read(m.id)
  m.isRead = 1
  app.refreshUnread()
}
async function readAll() {
  await messageApi.readAll()
  list.value.forEach((m) => (m.isRead = 1))
  app.unread = 0
  ElMessage.success('已全部标为已读')
}
async function remove(m) {
  await messageApi.remove(m.id)
  list.value = list.value.filter((x) => x.id !== m.id)
  total.value--
  app.refreshUnread()
}
async function open(m) {
  if (!m.isRead) await read(m)
  const link = messageLink(m)
  if (link) router.push(link)
}
</script>

<style scoped lang="scss">
.messages { display: grid; grid-template-columns: 210px 1fr; gap: 20px; align-items: start; }
.side { padding: 14px;
  .st { font-size: 13px; font-weight: 700; margin: 4px 8px 10px; }
  .si { display: flex; align-items: center; gap: 10px; padding: 10px 12px; border-radius: 10px; cursor: pointer; color: var(--c-text-2); font-size: 14px;
    &:hover { background: var(--c-card-2); } &.active { background: var(--c-grad-soft); color: var(--c-primary); font-weight: 600; } } }
.main { padding: 16px 20px 20px; min-height: 400px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; }
.item { display: flex; gap: 14px; padding: 16px 12px; border-bottom: 1px solid var(--c-border); cursor: pointer; border-radius: 12px; transition: background 0.2s; position: relative;
  &:hover { background: var(--c-card-2); .ops { opacity: 1; } }
  &.unread .t span { font-weight: 700; color: var(--c-text); }
  &.unread::before { content: ''; position: absolute; left: 2px; top: 22px; width: 6px; height: 6px; border-radius: 50%; background: var(--c-danger); }
  .ico { width: 44px; height: 44px; border-radius: 12px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
  .body { flex: 1; min-width: 0; }
  .t { display: flex; align-items: center; gap: 8px; font-size: 15px; color: var(--c-text-2); }
  p { margin-top: 6px; font-size: 13px; color: var(--c-text-2); line-height: 1.6; }
  .time { margin-top: 6px; font-size: 12px; color: var(--c-text-3); }
  .ops { opacity: 0; transition: opacity 0.2s; display: flex; align-items: center; }
}
.pager { display: flex; justify-content: flex-end; margin-top: 16px; }
@media (max-width: 800px) { .messages { grid-template-columns: 1fr; } .item .ops { opacity: 1; } }
</style>

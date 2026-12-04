<template>
  <el-popover v-model:visible="visible" placement="bottom-end" :width="340" trigger="click" popper-class="msg-popper" @show="load">
    <template #reference>
      <div class="icon-btn" title="消息">
        <el-badge :value="app.unread" :hidden="!app.unread" :max="99">
          <el-icon :size="19"><Bell /></el-icon>
        </el-badge>
      </div>
    </template>
    <div class="msg-pop">
      <div class="head">
        <span>消息通知</span>
        <el-button link type="primary" size="small" :disabled="!app.unread" @click="readAll">全部已读</el-button>
      </div>
      <div v-loading="loading" class="list">
        <div v-for="m in list" :key="m.id" class="item" :class="{ unread: !m.isRead }" @click="open(m)">
          <div class="ico" :style="{ background: (MESSAGE_TYPE[m.type]?.color || '#5B6CFF') + '1F', color: MESSAGE_TYPE[m.type]?.color }">
            <el-icon><component :is="MESSAGE_TYPE[m.type]?.icon || 'Bell'" /></el-icon>
          </div>
          <div class="txt">
            <div class="t ellipsis">{{ m.title }}</div>
            <div class="c ellipsis">{{ m.content }}</div>
            <div class="time">{{ fromNow(m.createTime) }}</div>
          </div>
        </div>
        <EmptyState v-if="!loading && !list.length" text="暂无消息" compact />
      </div>
      <div class="foot" @click="goAll">查看全部消息 <el-icon><ArrowRight /></el-icon></div>
    </div>
  </el-popover>
</template>

<script setup>
import { messageApi } from '@/api'
import { useAppStore } from '@/stores/app'
import { MESSAGE_TYPE } from '@/constants/dict'
import { fromNow } from '@/utils/format'
import { messageLink } from '@/utils/messageLink'
import EmptyState from './EmptyState.vue'

const props = defineProps({ base: { type: String, default: '/portal' } })
const app = useAppStore()
const router = useRouter()
const visible = ref(false)
const loading = ref(false)
const list = ref([])

async function load() {
  loading.value = true
  try {
    list.value = (await messageApi.page({ pageNum: 1, pageSize: 5 })).records
  } finally {
    loading.value = false
  }
}
async function readAll() {
  await messageApi.readAll()
  list.value.forEach((m) => (m.isRead = 1))
  app.unread = 0
}
async function open(m) {
  if (!m.isRead) {
    await messageApi.read(m.id)
    m.isRead = 1
    app.refreshUnread()
  }
  visible.value = false
  const link = messageLink(m)
  if (link) router.push(link)
}
function goAll() {
  visible.value = false
  router.push(`${props.base}/messages`)
}

let timer
onMounted(() => {
  app.refreshUnread()
  timer = setInterval(() => app.refreshUnread(), 60000)
})
onBeforeUnmount(() => clearInterval(timer))
</script>

<style scoped lang="scss">
.icon-btn {
  width: 38px; height: 38px; border-radius: 10px; display: flex; align-items: center; justify-content: center;
  cursor: pointer; color: var(--c-text-2); transition: background 0.2s;
  &:hover { background: var(--c-card-2); color: var(--c-primary); }
}
.msg-pop {
  margin: -12px;
  .head { display: flex; justify-content: space-between; align-items: center; padding: 12px 16px; font-weight: 600; border-bottom: 1px solid var(--c-border); }
  .list { max-height: 360px; overflow-y: auto; min-height: 80px; }
  .item {
    display: flex; gap: 12px; padding: 12px 16px; cursor: pointer; transition: background 0.2s; position: relative;
    &:hover { background: var(--c-card-2); }
    &.unread .t { font-weight: 600; color: var(--c-text); }
    &.unread::after { content: ''; position: absolute; right: 14px; top: 18px; width: 7px; height: 7px; border-radius: 50%; background: var(--c-danger); }
  }
  .ico { width: 36px; height: 36px; border-radius: 10px; display: flex; align-items: center; justify-content: center; flex-shrink: 0; }
  .txt { min-width: 0; flex: 1; padding-right: 10px; }
  .t { font-size: 14px; color: var(--c-text-2); }
  .c { font-size: 12px; color: var(--c-text-3); margin-top: 2px; }
  .time { font-size: 11px; color: var(--c-text-3); margin-top: 4px; }
  .foot { text-align: center; padding: 10px; font-size: 13px; color: var(--c-primary); cursor: pointer; border-top: 1px solid var(--c-border); display: flex; align-items: center; justify-content: center; gap: 4px; }
}
</style>

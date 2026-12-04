<template>
  <div class="admin-page">
    <div class="card table-card">
      <div class="table-toolbar">
        <span class="title">待审核的活动 <el-badge :value="total" :hidden="!total" type="danger" /></span>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
      </div>
      <div v-loading="loading" class="grid">
        <div v-for="a in list" :key="a.id" class="item">
          <CoverImg :src="a.cover" :seed="a.title" :text="a.title" ratio="16 / 8" />
          <div class="body">
            <div class="t ellipsis">{{ a.title }}</div>
            <div class="club"><img :src="a.clubLogo || genLogo(a.clubName, a.clubName)" />{{ a.clubName }} · {{ a.publisherName }}</div>
            <div class="info">
              <div><el-icon><Clock /></el-icon>{{ timeRange(a.startTime, a.endTime) }}</div>
              <div><el-icon><Location /></el-icon>{{ a.location }}</div>
              <div><el-icon><User /></el-icon>名额 {{ a.maxParticipants || '不限' }}</div>
            </div>
            <div class="foot">
              <span class="text-3">提交于 {{ fromNow(a.createTime) }}</span>
              <el-button type="primary" round @click="open(a)">审核</el-button>
            </div>
          </div>
        </div>
      </div>
      <EmptyState v-if="!loading && !list.length" text="没有待审核的活动 🎉" />
    </div>

    <AuditDialog v-model="visible" title="活动审核" :on-submit="submit" :reasons="reasons" @done="load">
      <ActivityPreview v-if="cur" :key="cur.id" :activity="cur" />
    </AuditDialog>
  </div>
</template>

<script setup>
import { Refresh } from '@element-plus/icons-vue'
import { adminActivityApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { genLogo } from '@/utils/placeholder'
import { fromNow, timeRange } from '@/utils/format'
import CoverImg from '@/components/CoverImg.vue'
import EmptyState from '@/components/EmptyState.vue'
import AuditDialog from '@/components/AuditDialog.vue'
import ActivityPreview from '@/components/ActivityPreview.vue'

const { list, total, loading, load } = useTable(adminActivityApi.page, { status: 0 }, { pageSize: 50 })
const visible = ref(false)
const cur = ref(null)
const reasons = ['活动地点未确认，请补充场地借用证明', '活动时间与其他大型活动冲突', '活动内容描述不清晰', '请上传活动方案']
const open = (a) => { cur.value = a; visible.value = true }
const submit = (d) => adminActivityApi.audit(cur.value.id, d)
</script>

<style scoped lang="scss">
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 16px; }
.item { border-radius: 16px; border: 1px solid var(--c-border); overflow: hidden; transition: all 0.2s; &:hover { box-shadow: var(--shadow-hover); }
  .body { padding: 14px 16px; }
  .t { font-weight: 700; font-size: 16px; }
  .club { display: flex; align-items: center; gap: 6px; font-size: 12px; color: var(--c-text-2); margin-top: 6px; img { width: 18px; height: 18px; border-radius: 5px; } }
  .info { margin-top: 10px; font-size: 12px; color: var(--c-text-3); display: flex; flex-direction: column; gap: 4px; div { display: flex; align-items: center; gap: 5px; } }
  .foot { display: flex; justify-content: space-between; align-items: center; margin-top: 12px; font-size: 12px; } }
</style>

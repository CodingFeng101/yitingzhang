<template>
  <div class="admin-page">
    <div class="card table-card">
      <div class="table-toolbar">
        <span class="title">待审核的社团申请 <el-badge :value="total" :hidden="!total" type="danger" /></span>
        <el-button :icon="Refresh" @click="load">刷新</el-button>
      </div>
      <div v-loading="loading" class="grid">
        <div v-for="c in list" :key="c.id" class="apply">
          <div class="top">
            <img :src="c.logo || genLogo(c.name, c.name)" />
            <div class="tb">
              <div class="name">{{ c.name }}</div>
              <span class="cat" :style="{ color: categoryColor(c.categoryName, c.categoryId), background: categoryColor(c.categoryName, c.categoryId) + '1A' }">{{ c.categoryName }}</span>
            </div>
            <span class="time">{{ fromNow(c.createTime) }}</span>
          </div>
          <p class="intro">{{ c.intro }}</p>
          <div class="reason"><b>申请理由：</b>{{ c.applyReason }}</div>
          <div class="foot">
            <div class="applicant"><UserAvatar :src="c.leaderAvatar" :name="c.leaderName" :size="26" />申请人：{{ c.leaderName }}</div>
            <el-button type="primary" round @click="open(c)">审核</el-button>
          </div>
        </div>
      </div>
      <EmptyState v-if="!loading && !list.length" text="太棒了，没有待审核的社团申请 🎉" />
    </div>

    <AuditDialog v-model="visible" title="社团创建审核" :on-submit="submit" :reasons="reasons" @done="load">
      <template v-if="cur">
        <div class="pv-head">
          <img :src="cur.logo || genLogo(cur.name, cur.name)" />
          <div><h3>{{ cur.name }}</h3><div class="text-3">{{ cur.categoryName }} · 申请人 {{ cur.leaderName }} · {{ fmt(cur.createTime) }}</div></div>
        </div>
        <el-descriptions :column="1" border class="mt-16">
          <el-descriptions-item label="一句话简介">{{ cur.intro }}</el-descriptions-item>
          <el-descriptions-item label="申请理由">{{ cur.applyReason }}</el-descriptions-item>
        </el-descriptions>
        <div class="pv-desc">
          <div class="text-3 mb-8">详细介绍</div>
          <div class="rich-view" v-html="cur.description || '<p>（未填写）</p>'" />
        </div>
      </template>
    </AuditDialog>
  </div>
</template>

<script setup>
import { Refresh } from '@element-plus/icons-vue'
import { adminClubApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { categoryColor } from '@/constants/dict'
import { genLogo } from '@/utils/placeholder'
import { fmt, fromNow } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import EmptyState from '@/components/EmptyState.vue'
import AuditDialog from '@/components/AuditDialog.vue'

const { list, total, loading, load } = useTable(adminClubApi.page, { status: 0 }, { pageSize: 50 })
const visible = ref(false)
const cur = ref(null)
const reasons = ['社团简介和申请理由过于简单，请补充活动规划', '与现有社团定位重复', '请补充指导老师信息', '社团名称不规范']
const open = (c) => { cur.value = c; visible.value = true }
const submit = (d) => adminClubApi.audit(cur.value.id, d)
</script>

<style scoped lang="scss">
.grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(340px, 1fr)); gap: 16px; }
.apply { padding: 18px; border-radius: 16px; border: 1px solid var(--c-border); display: flex; flex-direction: column; transition: all 0.2s;
  &:hover { box-shadow: var(--shadow-hover); }
  .top { display: flex; gap: 12px; align-items: center; img { width: 52px; height: 52px; border-radius: 14px; } .tb { flex: 1; } }
  .name { font-weight: 700; font-size: 16px; margin-bottom: 4px; }
  .cat { font-size: 12px; padding: 1px 10px; border-radius: 999px; }
  .time { font-size: 12px; color: var(--c-text-3); align-self: flex-start; }
  .intro { margin-top: 12px; font-size: 14px; color: var(--c-text-2); }
  .reason { margin-top: 10px; padding: 10px 12px; border-radius: 10px; background: var(--c-card-2); font-size: 13px; color: var(--c-text-2); line-height: 1.6; flex: 1; }
  .foot { display: flex; justify-content: space-between; align-items: center; margin-top: 14px; }
  .applicant { display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--c-text-2); } }
.pv-head { display: flex; gap: 14px; align-items: center; img { width: 64px; height: 64px; border-radius: 16px; } h3 { font-size: 18px; margin-bottom: 4px; } }
.pv-desc { margin-top: 16px; padding: 14px; border-radius: 12px; background: var(--c-card-2); }
.mb-8 { margin-bottom: 8px; }
</style>

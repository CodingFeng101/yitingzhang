<template>
  <div class="ap">
    <CoverImg :src="a.cover" :seed="a.title" :text="a.title" ratio="21 / 9" radius="14px" />
    <h3>{{ a.title }}</h3>
    <div class="tags">
      <el-tag round effect="plain">{{ a.clubName }}</el-tag>
      <StatusTag type="activity" :value="a.status" />
      <StatusTag v-if="a.phase" type="phase" :value="a.phase" />
    </div>
    <el-descriptions :column="2" border class="mt-16" size="small">
      <el-descriptions-item label="活动时间" :span="2">{{ fmt(a.startTime) }} 至 {{ fmt(a.endTime) }}</el-descriptions-item>
      <el-descriptions-item label="报名时间" :span="2">{{ fmt(a.signupStart) }} 至 {{ fmt(a.signupEnd) }}</el-descriptions-item>
      <el-descriptions-item label="地点">{{ a.location }}</el-descriptions-item>
      <el-descriptions-item label="名额">{{ a.maxParticipants || '不限' }}</el-descriptions-item>
      <el-descriptions-item label="发布人">{{ a.publisherName }}</el-descriptions-item>
      <el-descriptions-item label="报名 / 签到">{{ a.signupCount }} / {{ a.checkedInCount }}</el-descriptions-item>
      <el-descriptions-item label="简介" :span="2">{{ a.summary || '-' }}</el-descriptions-item>
      <el-descriptions-item v-if="a.auditReason" label="驳回原因" :span="2"><span class="danger">{{ a.auditReason }}</span></el-descriptions-item>
      <el-descriptions-item label="方案附件" :span="2">
        <el-link v-if="a.planFileName" type="primary" :href="a.planFileUrl && a.planFileUrl !== '#' ? a.planFileUrl : undefined" target="_blank"><el-icon><Document /></el-icon>&nbsp;{{ a.planFileName }}</el-link>
        <span v-else class="text-3">未上传</span>
      </el-descriptions-item>
    </el-descriptions>
    <div v-loading="loading" class="content">
      <div class="text-3 mb-8">活动详情</div>
      <div class="rich-view" v-html="content || '<p>（未填写）</p>'" />
    </div>
  </div>
</template>

<script setup>
import { activityApi } from '@/api'
import { fmt } from '@/utils/format'
import CoverImg from './CoverImg.vue'
import StatusTag from './StatusTag.vue'

const props = defineProps({ activity: { type: Object, required: true } })
const a = computed(() => props.activity)
const content = ref(props.activity.content || '')
const loading = ref(false)
onMounted(async () => {
  if (content.value) return
  loading.value = true
  try { content.value = (await activityApi.detail(props.activity.id)).content } finally { loading.value = false }
})
</script>

<style scoped lang="scss">
.ap h3 { font-size: 20px; font-weight: 800; margin-top: 14px; }
.tags { display: flex; gap: 8px; margin-top: 8px; }
.content { margin-top: 16px; padding: 14px; border-radius: 12px; background: var(--c-card-2); min-height: 80px; }
.mb-8 { margin-bottom: 8px; }
.danger { color: var(--c-danger); }
</style>

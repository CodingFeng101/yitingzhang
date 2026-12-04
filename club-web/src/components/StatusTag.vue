<template>
  <el-tag v-if="item" :type="item.type" :effect="effect" :size="size" round class="status-tag">
    <span v-if="item.pulse" class="pulse-dot" />{{ item.label }}
  </el-tag>
  <span v-else class="text-3">-</span>
</template>

<script setup>
import { ROLE, USER_STATUS, CLUB_STATUS, MEMBER_STATUS, ACTIVITY_STATUS, PHASE, NOTICE_SCOPE } from '@/constants/dict'

const props = defineProps({
  type: { type: String, required: true }, // role|user|club|member|activity|phase|notice
  value: { type: [String, Number], default: null },
  effect: { type: String, default: 'light' },
  size: { type: String, default: 'default' }
})
const MAP = { role: ROLE, user: USER_STATUS, club: CLUB_STATUS, member: MEMBER_STATUS, activity: ACTIVITY_STATUS, phase: PHASE, notice: NOTICE_SCOPE }
const item = computed(() => (props.value === null || props.value === undefined ? null : MAP[props.type]?.[props.value]))
</script>

<style scoped>
.status-tag { font-weight: 500; }
</style>

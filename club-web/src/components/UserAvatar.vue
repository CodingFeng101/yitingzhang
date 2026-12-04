<template>
  <el-avatar v-if="src" :src="src" :size="size" class="user-avatar" />
  <div v-else class="user-avatar fallback" :style="style">{{ (name || '?').slice(0, 1) }}</div>
</template>

<script setup>
import { avatarColor } from '@/utils/placeholder'

const props = defineProps({
  src: String,
  name: String,
  size: { type: Number, default: 36 }
})
const style = computed(() => {
  const [a, b] = avatarColor(props.name || '')
  return {
    width: props.size + 'px', height: props.size + 'px', fontSize: Math.round(props.size * 0.42) + 'px',
    background: `linear-gradient(135deg, ${a}, ${b})`
  }
})
</script>

<style scoped>
.user-avatar { flex-shrink: 0; }
.fallback {
  border-radius: 50%;
  color: #fff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-weight: 600;
  user-select: none;
}
</style>

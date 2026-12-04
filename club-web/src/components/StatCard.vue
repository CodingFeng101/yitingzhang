<template>
  <div class="stat-card card hover-lift" :class="{ solid }" :style="solid ? { background: grad } : null" @click="$emit('click')">
    <div class="icon" :style="solid ? null : { background: grad }">
      <el-icon :size="22"><component :is="icon" /></el-icon>
    </div>
    <div class="body">
      <div class="title">{{ title }}</div>
      <div class="value">
        <CountTo :value="Number(value) || 0" :decimals="decimals" />
        <span v-if="suffix" class="suffix">{{ suffix }}</span>
      </div>
      <div v-if="desc || $slots.desc" class="desc"><slot name="desc">{{ desc }}</slot></div>
    </div>
    <div class="bubble" />
  </div>
</template>

<script setup>
import CountTo from './CountTo.vue'

const props = defineProps({
  title: String,
  value: { type: [Number, String], default: 0 },
  icon: { type: String, default: 'DataLine' },
  color: { type: String, default: '#5B6CFF' },
  color2: { type: String, default: '' },
  suffix: String,
  desc: String,
  decimals: { type: Number, default: 0 },
  solid: Boolean
})
defineEmits(['click'])
const grad = computed(() => `linear-gradient(135deg, ${props.color} 0%, ${props.color2 || props.color + 'B3'} 100%)`)
</script>

<style scoped lang="scss">
.stat-card {
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px 22px;
  cursor: default;
  .icon {
    width: 50px; height: 50px; border-radius: 14px; flex-shrink: 0;
    display: flex; align-items: center; justify-content: center; color: #fff;
    box-shadow: 0 8px 18px rgba(91, 108, 255, 0.25);
  }
  .title { font-size: 13px; color: var(--c-text-3); }
  .value { font-size: 28px; font-weight: 700; color: var(--c-text); line-height: 1.3; margin-top: 2px; }
  .suffix { font-size: 14px; margin-left: 4px; font-weight: 500; color: var(--c-text-3); }
  .desc { font-size: 12px; color: var(--c-text-3); margin-top: 2px; }
  .bubble { position: absolute; right: -30px; top: -30px; width: 110px; height: 110px; border-radius: 50%; background: currentColor; opacity: 0.04; }

  &.solid {
    border: none; color: #fff;
    .icon { background: rgba(255, 255, 255, 0.2); box-shadow: none; backdrop-filter: blur(4px); }
    .title, .desc, .suffix { color: rgba(255, 255, 255, 0.85); }
    .value { color: #fff; }
    .bubble { opacity: 0.12; background: #fff; width: 140px; height: 140px; }
  }
}
</style>

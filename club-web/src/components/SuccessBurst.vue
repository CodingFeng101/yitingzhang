<template>
  <teleport to="body">
    <transition name="burst">
      <div v-if="modelValue" class="burst-mask" @click="close">
        <div class="burst-card" @click.stop>
          <div class="confetti">
            <i v-for="i in 18" :key="i" :style="piece(i)" />
          </div>
          <svg class="check" viewBox="0 0 80 80">
            <circle cx="40" cy="40" r="36" class="c" />
            <path d="M24 41l11 11 21-23" class="p" />
          </svg>
          <h3>{{ title }}</h3>
          <p v-if="desc">{{ desc }}</p>
          <el-button type="primary" round @click="close">好的</el-button>
        </div>
      </div>
    </transition>
  </teleport>
</template>

<script setup>
const props = defineProps({ modelValue: Boolean, title: String, desc: String })
const emit = defineEmits(['update:modelValue'])
const close = () => emit('update:modelValue', false)
const colors = ['#5B6CFF', '#8E6CFF', '#22C55E', '#F59E0B', '#EC4899', '#06B6D4']
const piece = (i) => {
  const angle = (i / 18) * Math.PI * 2
  const dist = 90 + (i % 3) * 30
  return {
    '--x': `${Math.cos(angle) * dist}px`, '--y': `${Math.sin(angle) * dist}px`,
    background: colors[i % colors.length], animationDelay: `${(i % 4) * 0.03}s`,
    borderRadius: i % 2 ? '50%' : '2px'
  }
}
watch(() => props.modelValue, (v) => { if (v) setTimeout(() => props.modelValue && close(), 3500) })
</script>

<style scoped lang="scss">
.burst-mask { position: fixed; inset: 0; z-index: 3000; background: rgba(15, 18, 32, 0.45); backdrop-filter: blur(3px); display: flex; align-items: center; justify-content: center; }
.burst-card { position: relative; width: 300px; padding: 36px 24px 26px; border-radius: 24px; background: var(--c-card); text-align: center; box-shadow: 0 24px 60px rgba(0,0,0,.25);
  h3 { font-size: 20px; font-weight: 800; margin-top: 14px; }
  p { color: var(--c-text-3); font-size: 14px; margin: 8px 0 0; line-height: 1.6; }
  .el-button { margin-top: 20px; width: 120px; }
}
.check { width: 84px; height: 84px;
  .c { fill: none; stroke: #22C55E; stroke-width: 4; stroke-dasharray: 230; stroke-dashoffset: 230; animation: draw 0.6s ease forwards; }
  .p { fill: none; stroke: #22C55E; stroke-width: 5; stroke-linecap: round; stroke-linejoin: round; stroke-dasharray: 60; stroke-dashoffset: 60; animation: draw 0.4s 0.5s ease forwards; }
}
@keyframes draw { to { stroke-dashoffset: 0; } }
.confetti { position: absolute; left: 50%; top: 78px; i { position: absolute; width: 8px; height: 8px; opacity: 0; animation: fly 0.9s 0.4s ease-out forwards; } }
@keyframes fly { 0% { transform: translate(0, 0) scale(0.4); opacity: 1; } 100% { transform: translate(var(--x), var(--y)) scale(1) rotate(200deg); opacity: 0; } }
.burst-enter-active, .burst-leave-active { transition: opacity 0.25s; .burst-card { transition: transform 0.3s cubic-bezier(.34,1.56,.64,1); } }
.burst-enter-from, .burst-leave-to { opacity: 0; .burst-card { transform: scale(0.8); } }
</style>

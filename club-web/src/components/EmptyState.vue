<template>
  <div class="empty-state" :style="{ padding: compact ? '24px 0' : '56px 0' }">
    <svg :width="compact ? 120 : 180" viewBox="0 0 200 150" fill="none" xmlns="http://www.w3.org/2000/svg">
      <ellipse cx="100" cy="132" rx="70" ry="8" fill="var(--c-primary)" opacity=".08" />
      <rect x="45" y="40" width="110" height="80" rx="14" fill="var(--c-card-2)" stroke="var(--c-border)" stroke-width="2" />
      <path d="M45 62h110" stroke="var(--c-border)" stroke-width="2" />
      <circle cx="58" cy="51" r="3.5" fill="#EF4444" opacity=".6" /><circle cx="70" cy="51" r="3.5" fill="#F59E0B" opacity=".6" /><circle cx="82" cy="51" r="3.5" fill="#22C55E" opacity=".6" />
      <rect x="62" y="76" width="56" height="8" rx="4" fill="var(--c-primary)" opacity=".25" />
      <rect x="62" y="92" width="76" height="8" rx="4" fill="var(--c-primary)" opacity=".12" />
      <circle cx="150" cy="38" r="16" fill="url(#eg)" /><path d="M144 38l4 4 8-8" stroke="#fff" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" />
      <path d="M30 30l3 6 6 3-6 3-3 6-3-6-6-3 6-3z" fill="#8E6CFF" opacity=".5" />
      <path d="M172 92l2 4 4 2-4 2-2 4-2-4-4-2 4-2z" fill="#5B6CFF" opacity=".5" />
      <defs><linearGradient id="eg" x1="134" y1="22" x2="166" y2="54"><stop stop-color="#5B6CFF" /><stop offset="1" stop-color="#8E6CFF" /></linearGradient></defs>
    </svg>
    <p class="text">{{ text }}</p>
    <div v-if="$slots.default" class="actions"><slot /></div>
  </div>
</template>

<script setup>
defineProps({
  text: { type: String, default: '暂无数据' },
  compact: Boolean
})
</script>

<style scoped>
.empty-state { display: flex; flex-direction: column; align-items: center; justify-content: center; }
.text { margin-top: 12px; color: var(--c-text-3); font-size: 14px; }
.actions { margin-top: 16px; }
</style>

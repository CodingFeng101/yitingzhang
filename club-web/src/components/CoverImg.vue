<template>
  <div class="cover-img" :style="{ aspectRatio: ratio, borderRadius: radius }">
    <img :src="realSrc" :alt="text" loading="lazy" @error="failed = true" />
    <slot />
  </div>
</template>

<script setup>
import { genCover } from '@/utils/placeholder'

const props = defineProps({
  src: String,
  seed: { type: [String, Number], default: '' },
  text: { type: String, default: '' },
  ratio: { type: String, default: '16 / 9' },
  radius: { type: String, default: '0' }
})
const failed = ref(false)
watch(() => props.src, () => (failed.value = false))
const realSrc = computed(() => (props.src && !failed.value ? props.src : genCover(String(props.seed || props.text), props.text)))
</script>

<style scoped>
.cover-img { position: relative; overflow: hidden; width: 100%; background: var(--c-card-2); }
.cover-img img { width: 100%; height: 100%; object-fit: cover; transition: transform 0.5s ease; }
</style>

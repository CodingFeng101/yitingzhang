<template>
  <div class="code-input" @click="focus">
    <div v-for="i in 6" :key="i" class="cell" :class="{ filled: modelValue[i - 1], active: focused && modelValue.length === i - 1 }">
      {{ modelValue[i - 1] || '' }}
    </div>
    <input ref="inputRef" :value="modelValue" class="hidden" inputmode="numeric" maxlength="6" autocomplete="one-time-code"
           @input="onInput" @focus="focused = true" @blur="focused = false" />
  </div>
</template>

<script setup>
const props = defineProps({ modelValue: { type: String, default: '' }, autofocus: { type: Boolean, default: true } })
const emit = defineEmits(['update:modelValue', 'complete'])
const inputRef = ref()
const focused = ref(false)
const focus = () => inputRef.value?.focus()
function onInput(e) {
  const v = e.target.value.replace(/\D/g, '').slice(0, 6)
  e.target.value = v
  emit('update:modelValue', v)
  if (v.length === 6) emit('complete', v)
}
onMounted(() => props.autofocus && nextTick(focus))
</script>

<style scoped lang="scss">
.code-input { position: relative; display: flex; justify-content: center; gap: 10px; cursor: text; }
.cell {
  width: 48px; height: 58px; border-radius: 14px; border: 2px solid var(--c-border); background: var(--c-card-2);
  display: flex; align-items: center; justify-content: center; font-size: 26px; font-weight: 800; color: var(--c-text);
  font-family: 'DIN Alternate', 'Bahnschrift', sans-serif; transition: all 0.2s;
  &.filled { border-color: var(--el-color-primary-light-5); background: var(--c-card); }
  &.active { border-color: var(--c-primary); box-shadow: 0 0 0 4px var(--el-color-primary-light-8); }
}
.hidden { position: absolute; opacity: 0; inset: 0; width: 100%; height: 100%; font-size: 16px; }
</style>

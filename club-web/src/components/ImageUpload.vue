<template>
  <el-upload
    class="image-upload"
    :class="[shape]"
    :style="boxStyle"
    :show-file-list="false"
    :http-request="doUpload"
    :before-upload="before"
    accept="image/jpeg,image/png,image/gif,image/webp"
  >
    <div class="box">
      <img v-if="modelValue" :src="modelValue" class="preview" />
      <div v-else class="placeholder">
        <el-icon :size="26"><Plus /></el-icon>
        <span>{{ tip }}</span>
      </div>
      <div v-if="modelValue && !loading" class="mask">
        <el-icon :size="20"><Camera /></el-icon><span>更换</span>
      </div>
      <div v-if="loading" class="mask show">
        <el-progress type="circle" :percentage="progress" :width="48" :stroke-width="4" color="#fff" />
      </div>
    </div>
  </el-upload>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { fileApi } from '@/api'

const props = defineProps({
  modelValue: String,
  bizType: { type: String, default: 'cover' },
  shape: { type: String, default: 'square' }, // square | circle | cover
  width: { type: String, default: '120px' },
  tip: { type: String, default: '上传图片' }
})
const emit = defineEmits(['update:modelValue'])
const loading = ref(false)
const progress = ref(0)

const boxStyle = computed(() => ({ width: props.width }))

function before(file) {
  if (!file.type.startsWith('image/')) {
    ElMessage.error('只能上传图片')
    return false
  }
  if (file.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return false
  }
  return true
}
async function doUpload({ file }) {
  loading.value = true
  progress.value = 0
  try {
    const res = await fileApi.upload(file, props.bizType, (p) => (progress.value = p))
    emit('update:modelValue', res.url)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.image-upload {
  :deep(.el-upload) { width: 100%; display: block; }
  .box {
    position: relative; width: 100%; aspect-ratio: 1; border-radius: 14px; overflow: hidden;
    border: 1.5px dashed var(--el-border-color); background: var(--c-card-2); transition: border-color 0.2s;
    &:hover { border-color: var(--c-primary); }
  }
  &.circle .box { border-radius: 50%; }
  &.cover .box { aspect-ratio: 16 / 9; }
  .preview { width: 100%; height: 100%; object-fit: cover; }
  .placeholder {
    position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center;
    gap: 6px; color: var(--c-text-3); font-size: 12px;
  }
  .mask {
    position: absolute; inset: 0; background: rgba(15, 18, 32, 0.5); color: #fff; display: flex; flex-direction: column;
    align-items: center; justify-content: center; gap: 4px; font-size: 12px; opacity: 0; transition: opacity 0.2s;
    &.show { opacity: 1; }
  }
  .box:hover .mask { opacity: 1; }
}
</style>

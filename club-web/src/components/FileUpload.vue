<template>
  <div class="file-upload">
    <div v-if="url" class="file-item">
      <div class="file-icon"><el-icon :size="20"><Document /></el-icon></div>
      <div class="file-name ellipsis">{{ name || '附件' }}</div>
      <el-button link type="danger" @click="clear"><el-icon><Delete /></el-icon></el-button>
    </div>
    <el-upload v-else drag :show-file-list="false" :http-request="doUpload" :before-upload="before" :accept="accept" class="dragger">
      <el-icon :size="30" class="up-icon"><UploadFilled /></el-icon>
      <div class="hint">将文件拖到此处，或 <em>点击上传</em></div>
      <div class="sub">支持 pdf / doc / ppt / xls / zip，不超过 20MB</div>
      <el-progress v-if="loading" :percentage="progress" :stroke-width="4" class="mt-8" />
    </el-upload>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { fileApi } from '@/api'

const props = defineProps({ url: String, name: String })
const emit = defineEmits(['update:url', 'update:name'])
const accept = '.pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.zip,.rar'
const loading = ref(false)
const progress = ref(0)

function before(file) {
  const ext = file.name.split('.').pop().toLowerCase()
  if (!accept.includes('.' + ext)) { ElMessage.error('不支持该文件格式'); return false }
  if (file.size > 20 * 1024 * 1024) { ElMessage.error('文件不能超过 20MB'); return false }
  return true
}
async function doUpload({ file }) {
  loading.value = true
  try {
    const res = await fileApi.upload(file, 'plan', (p) => (progress.value = p))
    emit('update:url', res.url)
    emit('update:name', res.name)
  } finally {
    loading.value = false
  }
}
function clear() {
  emit('update:url', null)
  emit('update:name', null)
}
void props
</script>

<style scoped lang="scss">
.file-upload { width: 100%; }
.dragger :deep(.el-upload-dragger) { padding: 20px; border-radius: 14px; background: var(--c-card-2); }
.up-icon { color: var(--c-primary); }
.hint { font-size: 14px; color: var(--c-text-2); em { color: var(--c-primary); font-style: normal; } }
.sub { font-size: 12px; color: var(--c-text-3); margin-top: 4px; }
.file-item {
  display: flex; align-items: center; gap: 12px; padding: 10px 14px; border-radius: 12px;
  border: 1px solid var(--c-border); background: var(--c-card-2);
}
.file-icon { width: 36px; height: 36px; border-radius: 10px; background: var(--c-grad); color: #fff; display: flex; align-items: center; justify-content: center; }
.file-name { flex: 1; font-size: 14px; }
.mt-8 { margin-top: 8px; }
</style>

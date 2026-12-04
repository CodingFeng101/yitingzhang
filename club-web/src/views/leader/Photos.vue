<template>
  <div class="admin-page">
    <div class="card table-card">
      <div class="table-toolbar">
        <div>
          <el-button link class="back" @click="router.push('/leader/activities')"><el-icon><ArrowLeft /></el-icon>&nbsp;返回</el-button>
          <span class="title">{{ a?.title }} · 活动照片 <span class="text-3">（{{ photos.length }} 张）</span></span>
        </div>
      </div>
      <el-upload drag multiple :show-file-list="false" :http-request="upload" :before-upload="before" accept="image/*" class="dragger">
        <el-icon :size="40" class="up"><UploadFilled /></el-icon>
        <div class="t">拖拽照片到这里，或 <em>点击选择</em>（可多选）</div>
        <div class="s">支持 jpg / png / webp，单张不超过 5MB；照片会展示在活动详情页的照片墙中</div>
        <el-progress v-if="uploading" :percentage="Math.round((done / uploading) * 100)" :stroke-width="6" class="pg" />
      </el-upload>
      <div v-loading="loading" class="wall">
        <div v-for="(p, i) in photos" :key="p.id" class="ph">
          <el-image :src="p.url" fit="cover" :preview-src-list="photos.map((x) => x.url)" :initial-index="i" preview-teleported />
          <div class="del" @click="remove(p)"><el-icon><Delete /></el-icon></div>
        </div>
      </div>
      <EmptyState v-if="!loading && !photos.length" text="还没有上传活动照片" />
    </div>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { activityApi, leaderActivityApi, fileApi } from '@/api'
import EmptyState from '@/components/EmptyState.vue'

const route = useRoute()
const router = useRouter()
const id = route.params.id
const a = ref(null)
const photos = ref([])
const loading = ref(true)
const uploading = ref(0)
const done = ref(0)
let pending = []
let timer

const load = async () => {
  try { photos.value = await activityApi.photos(id) } finally { loading.value = false }
}
function before(file) {
  if (!file.type.startsWith('image/')) { ElMessage.error('只能上传图片'); return false }
  if (file.size > 5 * 1024 * 1024) { ElMessage.error(`${file.name} 超过 5MB`); return false }
  uploading.value++
  return true
}
// 多张图片先逐个上传，全部完成后一次性保存
async function upload({ file }) {
  try {
    const r = await fileApi.upload(file, 'photo')
    pending.push(r.url)
  } finally {
    done.value++
    clearTimeout(timer)
    timer = setTimeout(flush, 300)
  }
}
async function flush() {
  if (done.value < uploading.value) return
  const urls = pending
  pending = []
  uploading.value = 0
  done.value = 0
  if (!urls.length) return
  await leaderActivityApi.addPhotos(id, urls)
  ElMessage.success(`成功上传 ${urls.length} 张照片`)
  load()
}
async function remove(p) {
  await ElMessageBox.confirm('确定删除这张照片吗？', '删除照片', { type: 'warning' })
  await leaderActivityApi.removePhoto(p.id)
  photos.value = photos.value.filter((x) => x.id !== p.id)
}
onMounted(async () => { a.value = await activityApi.detail(id); load() })
</script>

<style scoped lang="scss">
.back { color: var(--c-text-3); margin-right: 8px; }
.dragger :deep(.el-upload-dragger) { padding: 30px; border-radius: 16px; background: var(--c-card-2); }
.up { color: var(--c-primary); }
.t { font-size: 15px; color: var(--c-text-2); margin-top: 6px; em { color: var(--c-primary); font-style: normal; } }
.s { font-size: 12px; color: var(--c-text-3); margin-top: 6px; }
.pg { max-width: 360px; margin: 12px auto 0; }
.wall { columns: 4 220px; column-gap: 14px; margin-top: 20px; min-height: 100px; }
.ph { break-inside: avoid; margin-bottom: 14px; position: relative; border-radius: 14px; overflow: hidden;
  .el-image { width: 100%; display: block; cursor: zoom-in; }
  .del { position: absolute; right: 8px; top: 8px; width: 30px; height: 30px; border-radius: 50%; background: rgba(239,68,68,.9); color: #fff;
    display: flex; align-items: center; justify-content: center; cursor: pointer; opacity: 0; transition: opacity 0.2s; }
  &:hover .del { opacity: 1; } }
</style>

<template>
  <div v-loading="loading" class="club-edit">
    <div class="card form-card">
      <div class="table-toolbar"><span class="title">社团资料</span><StatusTag v-if="club" type="club" :value="club.status" /></div>
      <el-form v-if="club" ref="formRef" :model="form" label-width="90px">
        <el-form-item label="社团名称"><el-input :model-value="club.name" disabled><template #append>名称不可修改</template></el-input></el-form-item>
        <el-form-item label="社团 Logo"><ImageUpload v-model="form.logo" biz-type="logo" width="110px" tip="上传 Logo" /></el-form-item>
        <el-form-item label="封面横幅"><ImageUpload v-model="form.cover" biz-type="cover" shape="cover" width="360px" tip="上传封面（建议 16:9）" /></el-form-item>
        <el-form-item label="社团分类">
          <el-select v-model="form.categoryId" style="width: 220px"><el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" /></el-select>
        </el-form-item>
        <el-form-item label="一句话简介"><el-input v-model="form.intro" maxlength="50" show-word-limit /></el-form-item>
        <el-form-item label="详细介绍"><RichEditor v-model="form.description" height="360px" /></el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" :loading="saving" :disabled="club.status === 3" @click="save">保存修改</el-button>
          <el-button size="large" @click="router.push(`/portal/clubs/${club.id}`)">查看社团主页</el-button>
        </el-form-item>
      </el-form>
    </div>
    <div class="side">
      <div class="card pv">
        <div class="pt">门户卡片实时预览</div>
        <ClubCard v-if="club" :club="preview" :show-action="false" class="no-click" />
      </div>
      <div v-if="club" class="card pv">
        <div class="pt">社团信息</div>
        <div class="rows">
          <div><span>社长</span>{{ club.leaderName }}</div>
          <div><span>成员数</span>{{ club.memberCount }}</div>
          <div><span>活动数</span>{{ club.activityCount }}</div>
          <div><span>成立时间</span>{{ fmtDate(club.auditTime) }}</div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ElMessage } from 'element-plus'
import { leaderClubApi, categoryApi } from '@/api'
import { fmtDate } from '@/utils/format'
import ImageUpload from '@/components/ImageUpload.vue'
import RichEditor from '@/components/RichEditor.vue'
import ClubCard from '@/components/ClubCard.vue'
import StatusTag from '@/components/StatusTag.vue'

const router = useRouter()
const loading = ref(true)
const saving = ref(false)
const club = ref(null)
const categories = ref([])
const form = reactive({ logo: '', cover: '', intro: '', description: '', categoryId: null })
const preview = computed(() => ({ ...club.value, ...form, categoryName: categories.value.find((c) => c.id === form.categoryId)?.name }))

async function save() {
  saving.value = true
  try {
    club.value = await leaderClubApi.update({ ...form })
    ElMessage.success('社团资料已更新')
  } finally {
    saving.value = false
  }
}
onMounted(async () => {
  try {
    const [c, cats] = await Promise.all([leaderClubApi.myClub(), categoryApi.list()])
    club.value = c
    categories.value = cats
    Object.assign(form, { logo: c.logo, cover: c.cover, intro: c.intro, description: c.description, categoryId: c.categoryId })
  } finally {
    loading.value = false
  }
})
</script>

<style scoped lang="scss">
.club-edit { display: grid; grid-template-columns: 1fr 320px; gap: 16px; align-items: start; }
.form-card { padding: 18px 24px; }
.side { display: flex; flex-direction: column; gap: 16px; position: sticky; top: 140px; }
.pv { padding: 16px; .pt { font-weight: 700; margin-bottom: 12px; } }
.no-click { pointer-events: none; box-shadow: none; }
.rows { display: flex; flex-direction: column; gap: 10px; font-size: 14px; div { display: flex; justify-content: space-between; } span { color: var(--c-text-3); } }
@media (max-width: 1100px) { .club-edit { grid-template-columns: 1fr; } .side { position: static; } }
</style>

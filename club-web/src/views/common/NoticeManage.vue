<template>
  <div class="admin-page">
    <div class="card search-card">
      <el-form :model="query" inline>
        <el-form-item label="标题"><el-input v-model="query.keyword" placeholder="搜索公告标题" clearable style="width: 220px" @keyup.enter="search" /></el-form-item>
        <el-form-item v-if="mode === 'admin'" label="范围">
          <el-select v-model="query.scope" placeholder="全部" clearable style="width: 130px">
            <el-option label="全局公告" :value="0" /><el-option label="社团公告" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card table-card">
      <div class="table-toolbar">
        <span class="title">{{ mode === 'admin' ? '公告管理' : '社团公告' }} <span class="text-3">（共 {{ total }} 条）</span></span>
        <el-button type="primary" :icon="Plus" @click="openForm()">{{ mode === 'admin' ? '发布全局公告' : '发布社团公告' }}</el-button>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="标题" min-width="280">
          <template #default="{ row }">
            <div class="t"><el-tag v-if="row.isTop" type="danger" size="small" effect="dark" round>置顶</el-tag><span class="ellipsis">{{ row.title }}</span></div>
            <div class="s ellipsis">{{ row.summary }}</div>
          </template>
        </el-table-column>
        <el-table-column label="范围" width="150">
          <template #default="{ row }"><StatusTag type="notice" :value="row.scope" /><div v-if="row.clubName" class="s">{{ row.clubName }}</div></template>
        </el-table-column>
        <el-table-column prop="publisherName" label="发布人" width="110" />
        <el-table-column prop="viewCount" label="浏览" width="80" align="center" />
        <el-table-column label="发布时间" width="160"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="preview(row)">预览</el-button>
            <el-button v-if="mode === 'leader' || row.scope === 0" link type="primary" @click="openForm(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" layout="total, prev, pager, next" background @current-change="load" />
      </div>
    </div>

    <el-drawer v-model="visible" :title="form.id ? '编辑公告' : '发布公告'" size="760px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="公告标题" prop="title"><el-input v-model="form.title" maxlength="50" show-word-limit size="large" /></el-form-item>
        <el-form-item label="公告内容" prop="content"><RichEditor v-model="form.content" height="400px" /></el-form-item>
        <el-form-item label="置顶"><el-switch v-model="form.isTop" :active-value="1" :inactive-value="0" active-text="置顶显示" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">{{ form.id ? '保存修改' : '立即发布' }}</el-button>
      </template>
    </el-drawer>

    <el-dialog v-model="pv" :title="cur?.title" width="720px">
      <div class="text-3 mb-16">{{ cur?.clubName || '校团委社团管理中心' }} · {{ cur?.publisherName }} · {{ fmt(cur?.createTime) }}</div>
      <div class="rich-view" v-html="cur?.content" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus } from '@element-plus/icons-vue'
import { noticeApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { fmt, stripHtml } from '@/utils/format'
import StatusTag from '@/components/StatusTag.vue'
import RichEditor from '@/components/RichEditor.vue'

const props = defineProps({ mode: { type: String, default: 'admin' } })
const api = props.mode === 'admin'
  ? { page: noticeApi.adminPage, create: noticeApi.adminCreate, update: noticeApi.adminUpdate, remove: noticeApi.adminRemove }
  : { page: noticeApi.leaderPage, create: noticeApi.leaderCreate, update: noticeApi.leaderUpdate, remove: noticeApi.leaderRemove }
const { query, list, total, loading, load, search, reset } = useTable(async (q) => {
  const r = await api.page(q)
  r.records.forEach((n) => (n.summary = n.summary || stripHtml(n.content || '').slice(0, 80)))
  return r
})
const visible = ref(false)
const saving = ref(false)
const formRef = ref()
const form = reactive({ id: null, title: '', content: '', isTop: 0 })
const rules = {
  title: [{ required: true, message: '请填写标题', trigger: 'blur' }],
  content: [{ validator: (_, v, cb) => (stripHtml(v || '') || (v || '').includes('<img') ? cb() : cb(new Error('请填写公告内容'))), trigger: 'change' }]
}
const pv = ref(false)
const cur = ref(null)
const preview = (row) => { cur.value = row; pv.value = true }

function openForm(row) {
  Object.assign(form, row ? { id: row.id, title: row.title, content: row.content, isTop: row.isTop } : { id: null, title: '', content: '', isTop: 0 })
  visible.value = true
}
async function save() {
  await formRef.value.validate()
  saving.value = true
  try {
    const d = { title: form.title, content: form.content, isTop: form.isTop }
    form.id ? await api.update(form.id, d) : await api.create(d)
    ElMessage.success(form.id ? '已保存' : '发布成功')
    visible.value = false
    load()
  } finally {
    saving.value = false
  }
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除公告', { type: 'warning' })
  await api.remove(row.id)
  ElMessage.success('已删除')
  load()
}
</script>

<style scoped>
.t { display: flex; align-items: center; gap: 8px; font-weight: 600; }
.s { font-size: 12px; color: var(--c-text-3); margin-top: 4px; }
</style>

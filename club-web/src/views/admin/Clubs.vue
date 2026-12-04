<template>
  <div class="admin-page">
    <div class="card search-card">
      <el-form :model="query" inline>
        <el-form-item label="关键字"><el-input v-model="query.keyword" placeholder="社团名称 / 负责人" clearable style="width: 200px" @keyup.enter="search" /></el-form-item>
        <el-form-item label="分类">
          <el-select v-model="query.categoryId" placeholder="全部" clearable style="width: 140px">
            <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option v-for="o in toOptions(CLUB_STATUS)" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="search">搜索</el-button>
          <el-button :icon="Refresh" @click="reset">重置</el-button>
        </el-form-item>
      </el-form>
    </div>

    <div class="card table-card">
      <div class="table-toolbar"><span class="title">社团列表 <span class="text-3">（共 {{ total }} 个）</span></span></div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="社团" min-width="220">
          <template #default="{ row }">
            <div class="club"><img :src="row.logo || genLogo(row.name, row.name)" /><div><div class="n">{{ row.name }}</div><div class="s ellipsis">{{ row.intro }}</div></div></div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="110">
          <template #default="{ row }"><span class="cat" :style="{ color: categoryColor(row.categoryName, row.categoryId), background: categoryColor(row.categoryName, row.categoryId) + '1A' }">{{ row.categoryName }}</span></template>
        </el-table-column>
        <el-table-column label="负责人" width="130">
          <template #default="{ row }"><div class="club"><UserAvatar :src="row.leaderAvatar" :name="row.leaderName" :size="26" />{{ row.leaderName }}</div></template>
        </el-table-column>
        <el-table-column prop="memberCount" label="成员" width="80" align="center" />
        <el-table-column prop="activityCount" label="活动" width="80" align="center" />
        <el-table-column label="状态" width="100"><template #default="{ row }"><StatusTag type="club" :value="row.status" /></template></el-table-column>
        <el-table-column label="创建时间" width="150"><template #default="{ row }">{{ fmt(row.createTime) }}</template></el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="detail(row)">详情</el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="setStatus(row, 3)">停用</el-button>
            <el-button v-if="row.status === 3" link type="success" @click="setStatus(row, 1)">启用</el-button>
            <el-button v-if="row.status === 0" link type="primary" @click="router.push('/admin/club-audit')">去审核</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination v-model:current-page="query.pageNum" v-model:page-size="query.pageSize" :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" background @current-change="load" @size-change="search" />
      </div>
    </div>

    <el-drawer v-model="drawer" title="社团详情" size="520px">
      <template v-if="cur">
        <CoverImg :src="cur.cover" :seed="cur.name + 'cover'" ratio="16 / 6" radius="14px" />
        <div class="dh">
          <img :src="cur.logo || genLogo(cur.name, cur.name)" />
          <div><h3>{{ cur.name }} <StatusTag type="club" :value="cur.status" size="small" /></h3><div class="text-3">{{ cur.intro }}</div></div>
        </div>
        <el-descriptions :column="2" border class="mt-16">
          <el-descriptions-item label="分类">{{ cur.categoryName }}</el-descriptions-item>
          <el-descriptions-item label="负责人">{{ cur.leaderName }}</el-descriptions-item>
          <el-descriptions-item label="成员数">{{ cur.memberCount }}</el-descriptions-item>
          <el-descriptions-item label="活动数">{{ cur.activityCount }}</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{ fmt(cur.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="审核时间">{{ fmt(cur.auditTime) }}</el-descriptions-item>
          <el-descriptions-item v-if="cur.auditReason" label="驳回原因" :span="2">{{ cur.auditReason }}</el-descriptions-item>
          <el-descriptions-item label="申请理由" :span="2">{{ cur.applyReason || '-' }}</el-descriptions-item>
        </el-descriptions>
        <div class="desc"><div class="rich-view" v-html="cur.description || '<p>（未填写详细介绍）</p>'" /></div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { adminClubApi, categoryApi } from '@/api'
import { useTable } from '@/composables/useTable'
import { CLUB_STATUS, categoryColor, toOptions } from '@/constants/dict'
import { genLogo } from '@/utils/placeholder'
import { fmt } from '@/utils/format'
import UserAvatar from '@/components/UserAvatar.vue'
import StatusTag from '@/components/StatusTag.vue'
import CoverImg from '@/components/CoverImg.vue'

const router = useRouter()
const categories = ref([])
const { query, list, total, loading, load, search, reset } = useTable(adminClubApi.page)
const drawer = ref(false)
const cur = ref(null)
const detail = (row) => { cur.value = row; drawer.value = true }

async function setStatus(row, status) {
  if (status === 3) await ElMessageBox.confirm(`停用后「${row.name}」将不在门户展示，负责人也无法进行管理操作。确定停用吗？`, '停用社团', { type: 'warning' })
  await adminClubApi.setStatus(row.id, status)
  ElMessage.success(status === 3 ? '已停用' : '已启用')
  load()
}
async function remove(row) {
  await ElMessageBox.confirm(`确定删除「${row.name}」吗？社团下的活动和公告将一并删除，负责人将恢复为学生身份，此操作不可恢复。`, '删除社团', { type: 'error', confirmButtonText: '删除' })
  await adminClubApi.remove(row.id)
  ElMessage.success('已删除')
  load()
}
onMounted(async () => (categories.value = await categoryApi.list()))
</script>

<style scoped lang="scss">
.club { display: flex; align-items: center; gap: 10px; min-width: 0; img { width: 40px; height: 40px; border-radius: 10px; flex-shrink: 0; } .n { font-weight: 600; } .s { font-size: 12px; color: var(--c-text-3); max-width: 200px; } }
.cat { font-size: 12px; padding: 2px 10px; border-radius: 999px; }
.dh { display: flex; gap: 14px; align-items: center; margin-top: -28px; padding: 0 12px; position: relative;
  img { width: 72px; height: 72px; border-radius: 18px; border: 3px solid var(--c-card); box-shadow: var(--shadow); }
  h3 { margin-top: 26px; display: flex; align-items: center; gap: 8px; } }
.desc { margin-top: 16px; padding: 14px; border-radius: 12px; background: var(--c-card-2); }
</style>

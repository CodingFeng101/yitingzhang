<template>
  <el-dialog :model-value="modelValue" :title="title" width="640px" destroy-on-close @update:model-value="$emit('update:modelValue', $event)">
    <div class="audit-body"><slot /></div>
    <el-divider />
    <el-form label-width="80px">
      <el-form-item label="审核结果">
        <el-radio-group v-model="status">
          <el-radio-button :value="1"><el-icon><CircleCheck /></el-icon> 通过</el-radio-button>
          <el-radio-button :value="2"><el-icon><CircleClose /></el-icon> 驳回</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item v-if="status === 2" label="驳回原因" required>
        <div class="w-full">
          <div class="quick">
            <el-tag v-for="r in reasons" :key="r" class="chip" effect="plain" @click="reason = r">{{ r }}</el-tag>
          </div>
          <el-input v-model="reason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="请填写驳回原因，申请人会收到通知" />
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="$emit('update:modelValue', false)">取消</el-button>
      <el-button :type="status === 1 ? 'primary' : 'danger'" :loading="loading" @click="submit">
        确认{{ status === 1 ? '通过' : '驳回' }}
      </el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ElMessage } from 'element-plus'

const props = defineProps({
  modelValue: Boolean,
  title: { type: String, default: '审核' },
  reasons: { type: Array, default: () => ['信息填写不完整', '内容不符合社团管理规定', '请补充相关证明材料'] },
  onSubmit: Function // async ({status, auditReason}) => void
})
const emit = defineEmits(['update:modelValue', 'done'])
const status = ref(1)
const reason = ref('')
const loading = ref(false)

watch(() => props.modelValue, (v) => { if (v) { status.value = 1; reason.value = '' } })

async function submit() {
  if (status.value === 2 && !reason.value.trim()) return ElMessage.warning('请填写驳回原因')
  loading.value = true
  try {
    await props.onSubmit?.({ status: status.value, auditReason: status.value === 2 ? reason.value.trim() : null })
    ElMessage.success(status.value === 1 ? '已通过' : '已驳回')
    emit('update:modelValue', false)
    emit('done')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.audit-body { max-height: 52vh; overflow-y: auto; padding-right: 4px; }
.w-full { width: 100%; }
.quick { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 8px; }
.chip { cursor: pointer; }
</style>

import { ElMessage, ElMessageBox } from 'element-plus'
import { clubApi } from '@/api'

// 申请加入社团（弹框填写申请理由）
export async function joinClub(club) {
  const { value } = await ElMessageBox.prompt(`向「${club.name}」负责人说说你为什么想加入吧`, '申请加入社团', {
    confirmButtonText: '提交申请',
    cancelButtonText: '取消',
    inputType: 'textarea',
    inputPlaceholder: '例如：对社团活动很感兴趣，有相关基础…',
    inputValidator: (v) => (!!v && v.trim().length >= 2) || '请填写申请理由（至少 2 个字）'
  })
  await clubApi.join(club.id, value.trim())
  ElMessage.success('申请已提交，请等待负责人审批')
  return true
}

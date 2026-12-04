// 枚举字典，与 docs/02-数据库设计.md 保持一致

export const ROLE = {
  ADMIN: { label: '管理员', type: 'danger' },
  LEADER: { label: '社团负责人', type: 'warning' },
  STUDENT: { label: '学生', type: 'primary' }
}

export const USER_STATUS = {
  1: { label: '正常', type: 'success' },
  0: { label: '禁用', type: 'info' }
}

export const GENDER = { 0: '未知', 1: '男', 2: '女' }

export const CLUB_STATUS = {
  0: { label: '待审核', type: 'warning' },
  1: { label: '正常', type: 'success' },
  2: { label: '已驳回', type: 'danger' },
  3: { label: '已停用', type: 'info' }
}

export const MEMBER_STATUS = {
  0: { label: '待审批', type: 'warning' },
  1: { label: '已加入', type: 'success' },
  2: { label: '已驳回', type: 'danger' }
}

export const ACTIVITY_STATUS = {
  0: { label: '待审核', type: 'warning' },
  1: { label: '已发布', type: 'primary' },
  2: { label: '已驳回', type: 'danger' },
  3: { label: '已取消', type: 'info' }
}

export const PHASE = {
  NOT_STARTED: { label: '未开始报名', type: 'info' },
  SIGNING_UP: { label: '报名中', type: 'success', pulse: true },
  SIGNUP_CLOSED: { label: '报名截止', type: 'warning' },
  ONGOING: { label: '进行中', type: 'primary', pulse: true },
  ENDED: { label: '已结束', type: 'info' }
}

export const NOTICE_SCOPE = {
  0: { label: '全局公告', type: 'primary' },
  1: { label: '社团公告', type: 'success' }
}

export const POSITIONS = ['社长', '副社长', '部长', '干事', '成员']

export const MESSAGE_TYPE = {
  CLUB_AUDIT: { label: '社团审核', icon: 'OfficeBuilding', color: '#5B6CFF' },
  MEMBER_AUDIT: { label: '入社审批', icon: 'User', color: '#22C55E' },
  ACTIVITY_AUDIT: { label: '活动审核', icon: 'Calendar', color: '#F59E0B' },
  ACTIVITY_CANCEL: { label: '活动取消', icon: 'CircleClose', color: '#EF4444' },
  MEMBER_REMOVED: { label: '成员变动', icon: 'Remove', color: '#64748B' },
  SYSTEM: { label: '系统通知', icon: 'Bell', color: '#8E6CFF' }
}

export const CATEGORY_COLORS = {
  学术科技: '#5B6CFF',
  文化艺术: '#EC4899',
  体育竞技: '#F97316',
  公益实践: '#22C55E',
  创新创业: '#06B6D4',
  兴趣爱好: '#A855F7'
}
const FALLBACK = ['#5B6CFF', '#EC4899', '#F97316', '#22C55E', '#06B6D4', '#A855F7']
export function categoryColor(name, id = 0) {
  return CATEGORY_COLORS[name] || FALLBACK[(Number(id) || 0) % FALLBACK.length]
}

export const CATEGORY_ICONS = ['Cpu', 'Brush', 'Basketball', 'Sunny', 'Promotion', 'Camera', 'Reading', 'Microphone', 'Trophy', 'Star']

export const toOptions = (dict) =>
  Object.entries(dict).map(([value, v]) => ({ value: isNaN(value) ? value : Number(value), label: v.label ?? v }))

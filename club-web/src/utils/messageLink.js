import { useUserStore } from '@/stores/user'

// 根据消息类型决定点击后跳转的页面
export function messageLink(m) {
  const role = useUserStore().role
  if (!m.relatedId) return null
  switch (m.type) {
    case 'CLUB_AUDIT':
      if (role === 'ADMIN') return '/admin/club-audit'
      return m.title.includes('通过') ? '/portal/clubs/' + m.relatedId : '/portal/club-apply'
    case 'MEMBER_AUDIT':
    case 'MEMBER_REMOVED':
      return '/portal/clubs/' + m.relatedId
    case 'ACTIVITY_AUDIT':
      return role === 'LEADER' ? '/leader/activities' : '/portal/activities/' + m.relatedId
    case 'ACTIVITY_CANCEL':
      return '/portal/activities/' + m.relatedId
    case 'SYSTEM':
      if (role === 'ADMIN') return m.title.includes('活动') ? '/admin/activity-audit' : '/admin/club-audit'
      if (role === 'LEADER' && m.title.includes('入社')) return '/leader/members'
      if (m.title.includes('活动')) return '/portal/activities/' + m.relatedId
      return null
    default:
      return null
  }
}

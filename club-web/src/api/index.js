// 所有接口，与 docs/03-接口文档.md 一一对应
import service, { get, post, put, del, download } from '@/utils/request'

export const authApi = {
  register: (d) => post('/api/auth/register', d),
  login: (d) => post('/api/auth/login', d),
  logout: () => post('/api/auth/logout'),
  me: () => get('/api/auth/me'),
  updateProfile: (d) => put('/api/user/profile', d),
  updatePassword: (d) => put('/api/user/password', d)
}

export const fileApi = {
  upload: (file, bizType = 'other', onProgress) => {
    const fd = new FormData()
    fd.append('file', file)
    fd.append('bizType', bizType)
    return service.post('/api/files/upload', fd, {
      onUploadProgress: (e) => onProgress && e.total && onProgress(Math.round((e.loaded / e.total) * 100))
    })
  }
}

export const adminUserApi = {
  page: (p) => get('/api/admin/users', p),
  create: (d) => post('/api/admin/users', d),
  update: (id, d) => put(`/api/admin/users/${id}`, d),
  setStatus: (id, status) => put(`/api/admin/users/${id}/status`, { status }),
  resetPassword: (id) => put(`/api/admin/users/${id}/reset-password`),
  remove: (id) => del(`/api/admin/users/${id}`)
}

export const categoryApi = {
  list: () => get('/api/categories'),
  create: (d) => post('/api/admin/categories', d),
  update: (id, d) => put(`/api/admin/categories/${id}`, d),
  remove: (id) => del(`/api/admin/categories/${id}`)
}

export const clubApi = {
  page: (p) => get('/api/clubs', p),
  detail: (id) => get(`/api/clubs/${id}`),
  members: (id) => get(`/api/clubs/${id}/members`),
  activities: (id, p) => get(`/api/clubs/${id}/activities`, p),
  apply: (d) => post('/api/clubs/apply', d),
  reapply: (id, d) => put(`/api/clubs/apply/${id}`, d),
  myApplications: () => get('/api/clubs/my-applications'),
  joined: () => get('/api/clubs/joined'),
  join: (id, applyReason) => post(`/api/clubs/${id}/join`, { applyReason }),
  quit: (id) => post(`/api/clubs/${id}/quit`)
}

export const leaderClubApi = {
  myClub: () => get('/api/leader/club'),
  update: (d) => put('/api/leader/club', d),
  members: (p) => get('/api/leader/members', p),
  auditMember: (id, status) => put(`/api/leader/members/${id}/audit`, { status }),
  setPosition: (id, position) => put(`/api/leader/members/${id}/position`, { position }),
  removeMember: (id) => del(`/api/leader/members/${id}`),
  exportMembers: () => download('/api/leader/members/export', {}, '成员名单.xlsx')
}

export const adminClubApi = {
  page: (p) => get('/api/admin/clubs', p),
  audit: (id, d) => put(`/api/admin/clubs/${id}/audit`, d),
  setStatus: (id, status) => put(`/api/admin/clubs/${id}/status`, { status }),
  remove: (id) => del(`/api/admin/clubs/${id}`)
}

export const activityApi = {
  page: (p) => get('/api/activities', p),
  detail: (id) => get(`/api/activities/${id}`),
  signup: (id, remark) => post(`/api/activities/${id}/signup`, { remark }),
  cancelSignup: (id) => del(`/api/activities/${id}/signup`),
  mySignups: (p) => get('/api/activities/my-signups', p),
  checkin: (id, code) => post(`/api/activities/${id}/checkin`, { code }),
  photos: (id) => get(`/api/activities/${id}/photos`),
  comments: (id, p) => get(`/api/activities/${id}/comments`, p),
  comment: (id, d) => post(`/api/activities/${id}/comments`, d)
}

export const leaderActivityApi = {
  page: (p) => get('/api/leader/activities', p),
  create: (d) => post('/api/leader/activities', d),
  update: (id, d) => put(`/api/leader/activities/${id}`, d),
  remove: (id) => del(`/api/leader/activities/${id}`),
  cancel: (id) => put(`/api/leader/activities/${id}/cancel`),
  signups: (id, p) => get(`/api/leader/activities/${id}/signups`, p),
  exportSignups: (id, title) => download(`/api/leader/activities/${id}/signups/export`, {}, `${title || '活动'}-报名名单.xlsx`),
  manualCheckin: (signupId) => put(`/api/leader/signups/${signupId}/checkin`),
  startCheckin: (id, durationMinutes) => post(`/api/leader/activities/${id}/checkin-session`, { durationMinutes }),
  checkinStatus: (id) => get(`/api/leader/activities/${id}/checkin-session`, null, { silent: true }),
  stopCheckin: (id) => del(`/api/leader/activities/${id}/checkin-session`),
  addPhotos: (id, urls) => post(`/api/leader/activities/${id}/photos`, { urls }),
  removePhoto: (photoId) => del(`/api/leader/photos/${photoId}`)
}

export const adminActivityApi = {
  page: (p) => get('/api/admin/activities', p),
  audit: (id, d) => put(`/api/admin/activities/${id}/audit`, d),
  remove: (id) => del(`/api/admin/activities/${id}`)
}

export const noticeApi = {
  page: (p) => get('/api/notices', p),
  detail: (id) => get(`/api/notices/${id}`),
  adminPage: (p) => get('/api/admin/notices', p),
  adminCreate: (d) => post('/api/admin/notices', d),
  adminUpdate: (id, d) => put(`/api/admin/notices/${id}`, d),
  adminRemove: (id) => del(`/api/admin/notices/${id}`),
  leaderPage: (p) => get('/api/leader/notices', p),
  leaderCreate: (d) => post('/api/leader/notices', d),
  leaderUpdate: (id, d) => put(`/api/leader/notices/${id}`, d),
  leaderRemove: (id) => del(`/api/leader/notices/${id}`)
}

export const messageApi = {
  page: (p) => get('/api/messages', p),
  unreadCount: () => get('/api/messages/unread-count', null, { silent: true }),
  read: (id) => put(`/api/messages/${id}/read`),
  readAll: () => put('/api/messages/read-all'),
  remove: (id) => del(`/api/messages/${id}`)
}

export const statsApi = {
  adminOverview: () => get('/api/admin/stats/overview'),
  activityTrend: (months = 6) => get('/api/admin/stats/activity-trend', { months }),
  clubMemberRank: (limit = 10) => get('/api/admin/stats/club-member-rank', { limit }),
  categoryDistribution: () => get('/api/admin/stats/category-distribution'),
  activitySignupRank: (limit = 10) => get('/api/admin/stats/activity-signup-rank', { limit }),
  leaderOverview: () => get('/api/leader/stats/overview'),
  leaderActivitySignups: (limit = 10) => get('/api/leader/stats/activity-signups', { limit }),
  leaderMemberTrend: (months = 6) => get('/api/leader/stats/member-trend', { months }),
  leaderPositions: () => get('/api/leader/stats/position-distribution'),
  me: () => get('/api/stats/me'),
  portal: () => get('/api/stats/portal')
}

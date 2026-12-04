/**
 * 浏览器内的模拟后端：严格按 docs/03-接口文档.md 实现，数据保存在 localStorage。
 * 仅在 VITE_USE_MOCK=true 时加载；后端完成后关闭即可切换到真实接口。
 */
import dayjs from 'dayjs'
import { createSeed } from './seed'

const F = 'YYYY-MM-DD HH:mm:ss'
const KEY = 'club-mock-db-v2'

let db = load()
function load() {
  try {
    const raw = localStorage.getItem(KEY)
    if (raw) return JSON.parse(raw)
  } catch { /* 忽略 */ }
  const d = createSeed()
  persist(d)
  return d
}
function persist(d = db) {
  try { localStorage.setItem(KEY, JSON.stringify(d)) } catch (e) { console.warn('[mock] 保存失败', e) }
}
export function resetMock() {
  db = createSeed()
  persist()
}
if (typeof window !== 'undefined') window.__resetMock = resetMock

/* ---------------- 工具 ---------------- */
class Biz extends Error {
  constructor(code, msg) { super(msg); this.code = code }
}
class FileResult {
  constructor(blob, filename) { this.blob = blob; this.filename = filename }
}
const fail = (msg, code = 400) => { throw new Biz(code, msg) }
const now = () => dayjs().format(F)
const nextId = (t) => db.seq[t]++
const has = (v) => v !== undefined && v !== null && v !== ''
const num = (v) => (has(v) ? Number(v) : undefined)
const byDesc = (k) => (a, b) => (a[k] < b[k] ? 1 : a[k] > b[k] ? -1 : 0)
const byAsc = (k) => (a, b) => (a[k] > b[k] ? 1 : a[k] < b[k] ? -1 : 0)
function page(list, q) {
  const pageNum = Number(q.pageNum) || 1
  const pageSize = Number(q.pageSize) || 10
  return { records: list.slice((pageNum - 1) * pageSize, pageNum * pageSize), total: list.length, pageNum, pageSize }
}
const match = (kw, ...vals) => !has(kw) || vals.some((v) => String(v ?? '').toLowerCase().includes(String(kw).toLowerCase()))
const stripHtml = (h = '') => h.replace(/<[^>]+>/g, '').replace(/&nbsp;/g, ' ').trim()

const users = () => db.users.filter((u) => !u.deleted)
const userById = (id) => db.users.find((u) => u.id === Number(id))
const clubs = () => db.clubs.filter((c) => !c.deleted)
const clubById = (id) => clubs().find((c) => c.id === Number(id))
const acts = () => db.activities.filter((a) => !a.deleted)
const actById = (id) => acts().find((a) => a.id === Number(id))
const notices = () => db.notices.filter((n) => !n.deleted)

function sendMsg(userId, type, title, content, relatedId = null) {
  db.messages.push({ id: nextId('messages'), userId, type, title, content, relatedId, isRead: 0, createTime: now() })
}
const admins = () => users().filter((u) => u.role === 'ADMIN')

function ledClub(user) {
  return clubs().find((c) => c.leaderId === user.id && (c.status === 1 || c.status === 3))
}
function leaderClub(user, write = false) {
  const c = ledClub(user)
  if (!c) fail('您还没有负责的社团', 403)
  if (write && c.status === 3) fail('社团已停用')
  return c
}

/* ---------------- VO ---------------- */
function userVO(u) {
  if (!u) return null
  const { password, deleted, ...rest } = u
  const c = u.role === 'LEADER' ? ledClub(u) : null
  return { ...rest, clubId: c?.id ?? null, clubName: c?.name ?? null }
}

const joinedMembers = (clubId) => db.members.filter((m) => m.clubId === clubId && m.status === 1)
function clubVO(c, me, withDesc = true) {
  const cat = db.categories.find((x) => x.id === c.categoryId)
  const leader = userById(c.leaderId)
  const mine = me && db.members.find((m) => m.clubId === c.id && m.userId === me.id)
  const vo = {
    id: c.id, name: c.name, categoryId: c.categoryId, categoryName: cat?.name ?? null,
    logo: c.logo, cover: c.cover, intro: c.intro,
    leaderId: c.leaderId, leaderName: leader?.realName, leaderAvatar: leader?.avatar ?? null,
    applyReason: c.applyReason, status: c.status, auditReason: c.auditReason, auditTime: c.auditTime,
    memberCount: joinedMembers(c.id).length,
    activityCount: acts().filter((a) => a.clubId === c.id && a.status === 1).length,
    myStatus: mine ? mine.status : null,
    createTime: c.createTime
  }
  if (withDesc) vo.description = c.description
  return vo
}

function memberVO(m, hidePhone = false) {
  const u = userById(m.userId) || {}
  return {
    id: m.id, clubId: m.clubId, userId: m.userId, username: u.username, realName: u.realName,
    studentNo: u.studentNo, avatar: u.avatar, gender: u.gender, college: u.college, major: u.major,
    phone: hidePhone ? null : u.phone, position: m.position, applyReason: m.applyReason, status: m.status,
    joinTime: m.joinTime, createTime: m.createTime
  }
}

export function phaseOf(a) {
  if (a.status !== 1) return null
  const n = dayjs()
  if (n.isBefore(a.signupStart)) return 'NOT_STARTED'
  if (!n.isAfter(a.signupEnd)) return 'SIGNING_UP'
  if (n.isBefore(a.startTime)) return 'SIGNUP_CLOSED'
  if (!n.isAfter(a.endTime)) return 'ONGOING'
  return 'ENDED'
}

function activityVO(a, me, withContent = false) {
  const club = db.clubs.find((c) => c.id === a.clubId) || {}
  const sus = db.signups.filter((s) => s.activityId === a.id)
  const cms = db.comments.filter((c) => c.activityId === a.id)
  const mySu = me && sus.find((s) => s.userId === me.id)
  const vo = {
    id: a.id, clubId: a.clubId, clubName: club.name, clubLogo: club.logo,
    title: a.title, cover: a.cover, summary: a.summary, location: a.location,
    startTime: a.startTime, endTime: a.endTime, signupStart: a.signupStart, signupEnd: a.signupEnd,
    maxParticipants: a.maxParticipants, signupCount: sus.length, checkedInCount: sus.filter((s) => s.checkedIn).length,
    planFileUrl: a.planFileUrl, planFileName: a.planFileName,
    status: a.status, phase: phaseOf(a), auditReason: a.auditReason,
    viewCount: a.viewCount,
    avgRating: cms.length ? Math.round((cms.reduce((s, c) => s + c.rating, 0) / cms.length) * 10) / 10 : null,
    commentCount: cms.length,
    publisherName: userById(a.publisherId)?.realName,
    mySignedUp: !!mySu, myCheckedIn: !!mySu?.checkedIn,
    myCommented: !!(me && cms.some((c) => c.userId === me.id)),
    createTime: a.createTime
  }
  if (withContent) vo.content = a.content
  return vo
}

function signupVO(s) {
  const u = userById(s.userId) || {}
  return {
    id: s.id, activityId: s.activityId, userId: s.userId, username: u.username, realName: u.realName,
    studentNo: u.studentNo, avatar: u.avatar, college: u.college, major: u.major, phone: u.phone,
    remark: s.remark, checkedIn: s.checkedIn, checkinTime: s.checkinTime, checkinType: s.checkinType, createTime: s.createTime
  }
}

function noticeVO(n, withContent = false) {
  const vo = {
    id: n.id, title: n.title, scope: n.scope, clubId: n.clubId, clubName: n.clubId ? clubById(n.clubId)?.name ?? null : null,
    publisherId: n.publisherId, publisherName: userById(n.publisherId)?.realName, isTop: n.isTop,
    viewCount: n.viewCount, createTime: n.createTime, summary: stripHtml(n.content).slice(0, 100)
  }
  if (withContent) vo.content = n.content
  return vo
}

function commentVO(c) {
  const u = userById(c.userId) || {}
  return { id: c.id, activityId: c.activityId, userId: c.userId, realName: u.realName, avatar: u.avatar, rating: c.rating, content: c.content, createTime: c.createTime }
}

const sortClubsHot = (list) => list.sort((a, b) => joinedMembers(b.id).length - joinedMembers(a.id).length)

/* ---------------- 校验 ---------------- */
function validateUserFields(b, isCreate) {
  if (isCreate) {
    if (!/^\w{4,20}$/.test(b.username || '')) fail('用户名需为 4-20 位字母、数字或下划线')
    if (!b.password || b.password.length < 6 || b.password.length > 20) fail('密码长度需为 6-20 位')
    if (db.users.some((u) => u.username === b.username && !u.deleted)) fail('用户名已存在')
  }
  if (isCreate && !b.realName) fail('请填写真实姓名')
}
function validateActivity(b) {
  for (const [k, n] of [['title', '活动标题'], ['location', '活动地点'], ['startTime', '开始时间'], ['endTime', '结束时间'], ['signupStart', '报名开始时间'], ['signupEnd', '报名截止时间']]) {
    if (!has(b[k])) fail(`请填写${n}`)
  }
  if (!(b.signupStart < b.signupEnd)) fail('报名开始时间必须早于报名截止时间')
  if (!(b.signupEnd <= b.startTime)) fail('报名截止时间不能晚于活动开始时间')
  if (!(b.startTime < b.endTime)) fail('活动开始时间必须早于结束时间')
  if (b.maxParticipants < 0) fail('名额不能为负数')
}

/* ---------------- 路由表 ---------------- */
const routes = []
const R = (method, path, opts, fn) => {
  if (typeof opts === 'function') { fn = opts; opts = {} }
  const keys = []
  const re = new RegExp('^' + path.replace(/:(\w+)/g, (_, k) => { keys.push(k); return '([^/]+)' }) + '$')
  routes.push({ method, re, keys, fn, ...opts })
}
const ADMIN = { roles: ['ADMIN'] }
const LEADER = { roles: ['LEADER'] }
const PUBLIC = { public: true }

/* ===== 认证 ===== */
R('POST', '/api/auth/register', PUBLIC, ({ body: b }) => {
  validateUserFields(b, true)
  if (b.studentNo && db.users.some((u) => u.studentNo === b.studentNo && !u.deleted)) fail('学号已被注册')
  db.users.push({
    id: nextId('users'), username: b.username, password: b.password, realName: b.realName, studentNo: b.studentNo || null,
    gender: b.gender ?? 0, avatar: null, phone: b.phone || null, email: null, college: b.college || null, major: b.major || null,
    bio: null, role: 'STUDENT', status: 1, lastLoginTime: null, createTime: now(), deleted: 0
  })
  return null
})
R('POST', '/api/auth/login', PUBLIC, ({ body: b }) => {
  const u = users().find((x) => x.username === b.username)
  if (!u || u.password !== b.password) fail('用户名或密码错误')
  if (u.status === 0) fail('账号已被禁用，请联系管理员')
  u.lastLoginTime = now()
  return { token: `mock-token-${u.id}`, user: userVO(u) }
})
R('POST', '/api/auth/logout', () => null)
R('GET', '/api/auth/me', ({ me }) => userVO(me))
R('PUT', '/api/user/profile', ({ me, body: b }) => {
  for (const k of ['realName', 'gender', 'avatar', 'phone', 'email', 'college', 'major', 'bio']) if (b[k] !== undefined) me[k] = b[k]
  return userVO(me)
})
R('PUT', '/api/user/password', ({ me, body: b }) => {
  if (me.password !== b.oldPassword) fail('原密码错误')
  if (!b.newPassword || b.newPassword.length < 6) fail('新密码长度需为 6-20 位')
  me.password = b.newPassword
  return null
})

/* ===== 文件 ===== */
const IMG_EXT = ['jpg', 'jpeg', 'png', 'gif', 'webp']
const DOC_EXT = ['pdf', 'doc', 'docx', 'ppt', 'pptx', 'xls', 'xlsx', 'zip', 'rar']
R('POST', '/api/files/upload', async ({ me, body }) => {
  const file = body.get('file')
  const bizType = body.get('bizType') || 'other'
  if (!file) fail('请选择文件')
  const ext = (file.name.split('.').pop() || '').toLowerCase()
  if (['avatar', 'logo', 'cover', 'photo'].includes(bizType)) {
    if (!IMG_EXT.includes(ext)) fail('只能上传 jpg/png/gif/webp 图片')
    if (file.size > 5 * 1024 * 1024) fail('图片不能超过 5MB')
  } else if (bizType === 'plan') {
    if (!DOC_EXT.includes(ext)) fail('不支持该文件格式')
    if (file.size > 20 * 1024 * 1024) fail('文件不能超过 20MB')
  }
  let url
  if (IMG_EXT.includes(ext) && file.size < 600 * 1024) {
    url = await new Promise((resolve) => { const r = new FileReader(); r.onload = () => resolve(r.result); r.readAsDataURL(file) })
  } else {
    url = URL.createObjectURL(file) // 大文件仅本次会话有效
  }
  db.files.push({ id: nextId('files'), originalName: file.name, url: url.slice(0, 64), size: file.size, contentType: file.type, bizType, uploaderId: me.id, createTime: now() })
  return { url, name: file.name, size: file.size }
})

/* ===== 管理员：用户 ===== */
R('GET', '/api/admin/users', ADMIN, ({ query: q }) => {
  const list = users()
    .filter((u) => match(q.keyword, u.username, u.realName, u.studentNo))
    .filter((u) => !has(q.role) || u.role === q.role)
    .filter((u) => !has(q.status) || u.status === num(q.status))
    .sort(byDesc('createTime'))
  return page(list.map(userVO), q)
})
R('POST', '/api/admin/users', ADMIN, ({ body: b }) => {
  validateUserFields(b, true)
  if (b.role === 'LEADER') fail('负责人只能通过社团审核产生')
  db.users.push({ id: nextId('users'), ...b, role: b.role || 'STUDENT', status: 1, gender: b.gender ?? 0, avatar: null, createTime: now(), deleted: 0 })
  return null
})
R('PUT', '/api/admin/users/:id', ADMIN, ({ params, body: b }) => {
  const u = userById(params.id) || fail('用户不存在', 404)
  for (const k of ['realName', 'gender', 'avatar', 'phone', 'email', 'college', 'major', 'bio', 'studentNo']) if (b[k] !== undefined) u[k] = b[k]
  return userVO(u)
})
R('PUT', '/api/admin/users/:id/status', ADMIN, ({ me, params, body }) => {
  const u = userById(params.id) || fail('用户不存在', 404)
  if (u.id === me.id) fail('不能禁用自己')
  u.status = body.status
  return null
})
R('PUT', '/api/admin/users/:id/reset-password', ADMIN, ({ params }) => {
  const u = userById(params.id) || fail('用户不存在', 404)
  u.password = '123456'
  return null
})
R('DELETE', '/api/admin/users/:id', ADMIN, ({ params }) => {
  const u = userById(params.id) || fail('用户不存在', 404)
  if (u.role === 'ADMIN') fail('不能删除管理员')
  if (u.role === 'LEADER' && clubs().some((c) => c.leaderId === u.id && [1, 3].includes(c.status))) fail('该用户仍在负责社团，请先处理社团后再删除')
  // 见接口变更记录：移除成员关系、关闭待审社团申请
  db.members = db.members.filter((m) => m.userId !== u.id)
  clubs().filter((c) => c.leaderId === u.id && c.status === 0).forEach((c) => { c.status = 2; c.auditReason = '申请人账号已删除' })
  u.deleted = 1
  return null
})

/* ===== 分类 ===== */
R('GET', '/api/categories', PUBLIC, () =>
  [...db.categories].sort(byAsc('sort')).map((c) => ({ ...c, clubCount: clubs().filter((x) => x.categoryId === c.id && x.status === 1).length }))
)
R('POST', '/api/admin/categories', ADMIN, ({ body: b }) => {
  if (!b.name) fail('请填写分类名称')
  if (db.categories.some((c) => c.name === b.name)) fail('分类名称已存在')
  db.categories.push({ id: nextId('categories'), name: b.name, icon: b.icon || 'Star', sort: b.sort ?? 0, createTime: now() })
  return null
})
R('PUT', '/api/admin/categories/:id', ADMIN, ({ params, body: b }) => {
  const c = db.categories.find((x) => x.id === Number(params.id)) || fail('分类不存在', 404)
  if (b.name && db.categories.some((x) => x.name === b.name && x.id !== c.id)) fail('分类名称已存在')
  Object.assign(c, { name: b.name ?? c.name, icon: b.icon ?? c.icon, sort: b.sort ?? c.sort })
  return null
})
R('DELETE', '/api/admin/categories/:id', ADMIN, ({ params }) => {
  if (clubs().some((c) => c.categoryId === Number(params.id))) fail('该分类下还有社团，无法删除')
  db.categories = db.categories.filter((c) => c.id !== Number(params.id))
  return null
})

/* ===== 社团（门户） ===== */
R('GET', '/api/clubs', ({ me, query: q }) => {
  let list = clubs().filter((c) => c.status === 1)
    .filter((c) => match(q.keyword, c.name, c.intro))
    .filter((c) => !has(q.categoryId) || c.categoryId === num(q.categoryId))
  list = q.sort === 'new' ? list.sort(byDesc('createTime')) : sortClubsHot(list)
  return page(list.map((c) => clubVO(c, me, false)), q)
})
R('GET', '/api/clubs/my-applications', ({ me }) =>
  clubs().filter((c) => c.leaderId === me.id).sort(byDesc('createTime')).map((c) => clubVO(c, me))
)
R('GET', '/api/clubs/joined', ({ me }) =>
  db.members.filter((m) => m.userId === me.id && m.status === 1)
    .map((m) => ({ m, c: clubById(m.clubId) })).filter((x) => x.c && x.c.status === 1)
    .map(({ m, c }) => ({ ...clubVO(c, me, false), position: m.position, joinTime: m.joinTime }))
)
R('GET', '/api/clubs/:id', ({ me, params }) => {
  const c = clubById(params.id) || fail('社团不存在', 404)
  if (c.status !== 1 && me.role !== 'ADMIN' && c.leaderId !== me.id) fail('社团不存在', 404)
  return clubVO(c, me)
})
R('GET', '/api/clubs/:id/members', ({ params }) => {
  const order = ['社长', '副社长', '部长', '干事', '成员']
  return joinedMembers(Number(params.id))
    .sort((a, b) => order.indexOf(a.position) - order.indexOf(b.position) || (a.joinTime > b.joinTime ? 1 : -1))
    .map((m) => memberVO(m, true))
})
R('GET', '/api/clubs/:id/activities', ({ me, params, query: q }) =>
  page(acts().filter((a) => a.clubId === Number(params.id) && a.status === 1).sort(byDesc('startTime')).map((a) => activityVO(a, me)), q)
)
function checkClubForm(b, ignoreId) {
  if (!b.name) fail('请填写社团名称')
  if (!b.categoryId) fail('请选择社团分类')
  if (clubs().some((c) => c.name === b.name && c.id !== ignoreId)) fail('社团名称已存在')
}
R('POST', '/api/clubs/apply', ({ me, body: b }) => {
  if (me.role !== 'STUDENT') fail(me.role === 'LEADER' ? '您已负责一个社团' : '管理员无需申请社团')
  if (clubs().some((c) => c.leaderId === me.id && c.status === 0)) fail('您已有待审核的社团申请')
  checkClubForm(b)
  const c = { id: nextId('clubs'), name: b.name, categoryId: b.categoryId, logo: b.logo || null, cover: null, intro: b.intro, description: b.description, leaderId: me.id, applyReason: b.applyReason, status: 0, auditReason: null, auditTime: null, createTime: now(), deleted: 0 }
  db.clubs.push(c)
  admins().forEach((a) => sendMsg(a.id, 'SYSTEM', '新的社团申请待审核', `「${c.name}」提交了创建申请，请及时审核。`, c.id))
  return clubVO(c, me)
})
R('PUT', '/api/clubs/apply/:id', ({ me, params, body: b }) => {
  const c = clubById(params.id)
  if (!c || c.leaderId !== me.id) fail('申请不存在', 404)
  if (c.status !== 2) fail('只有被驳回的申请可以修改')
  checkClubForm(b, c.id)
  Object.assign(c, { name: b.name, categoryId: b.categoryId, logo: b.logo, intro: b.intro, description: b.description, applyReason: b.applyReason, status: 0, auditReason: null })
  admins().forEach((a) => sendMsg(a.id, 'SYSTEM', '社团申请重新提交', `「${c.name}」修改后重新提交了申请。`, c.id))
  return clubVO(c, me)
})
R('POST', '/api/clubs/:id/join', ({ me, params, body }) => {
  const c = clubById(params.id)
  if (!c || c.status !== 1) fail('社团不存在或未开放')
  if (me.role === 'ADMIN') fail('管理员不能加入社团')
  const m = db.members.find((x) => x.clubId === c.id && x.userId === me.id)
  if (m?.status === 1) fail('您已是该社团成员')
  if (m?.status === 0) fail('申请正在审批中')
  if (m) Object.assign(m, { status: 0, applyReason: body.applyReason, createTime: now() })
  else db.members.push({ id: nextId('members'), clubId: c.id, userId: me.id, position: '成员', applyReason: body.applyReason, status: 0, joinTime: null, createTime: now() })
  sendMsg(c.leaderId, 'SYSTEM', '新的入社申请', `${me.realName} 申请加入「${c.name}」，请及时审批。`, c.id)
  return null
})
R('POST', '/api/clubs/:id/quit', ({ me, params }) => {
  const m = db.members.find((x) => x.clubId === Number(params.id) && x.userId === me.id && x.status === 1)
  if (!m) fail('您不是该社团成员')
  if (m.position === '社长') fail('社长不能退出社团')
  db.members = db.members.filter((x) => x !== m)
  return null
})

/* ===== 负责人：社团与成员 ===== */
R('GET', '/api/leader/club', LEADER, ({ me }) => clubVO(leaderClub(me), me))
R('PUT', '/api/leader/club', LEADER, ({ me, body: b }) => {
  const c = leaderClub(me, true)
  for (const k of ['logo', 'cover', 'intro', 'description', 'categoryId']) if (b[k] !== undefined) c[k] = b[k]
  return clubVO(c, me)
})
R('GET', '/api/leader/members', LEADER, ({ me, query: q }) => {
  const c = leaderClub(me)
  const order = ['社长', '副社长', '部长', '干事', '成员']
  const list = db.members.filter((m) => m.clubId === c.id)
    .filter((m) => !has(q.status) || m.status === num(q.status))
    .filter((m) => !has(q.position) || m.position === q.position)
    .filter((m) => { const u = userById(m.userId); return match(q.keyword, u?.realName, u?.studentNo) })
    .sort((a, b) => (num(q.status) === 1 ? order.indexOf(a.position) - order.indexOf(b.position) : 0) || (a.createTime < b.createTime ? 1 : -1))
  return page(list.map((m) => memberVO(m)), q)
})
const myMember = (me, id, write = true) => {
  const c = leaderClub(me, write)
  const m = db.members.find((x) => x.id === Number(id))
  if (!m) fail('成员不存在', 404)
  if (m.clubId !== c.id) fail('无权操作', 403)
  return { c, m }
}
R('PUT', '/api/leader/members/:id/audit', LEADER, ({ me, params, body }) => {
  const { c, m } = myMember(me, params.id)
  if (m.status !== 0) fail('该申请已处理')
  m.status = body.status
  if (body.status === 1) m.joinTime = now()
  sendMsg(m.userId, 'MEMBER_AUDIT', body.status === 1 ? '入社申请已通过' : '入社申请未通过',
    body.status === 1 ? `恭喜！您已成功加入「${c.name}」。` : `很遗憾，您加入「${c.name}」的申请未通过。`, c.id)
  return null
})
R('PUT', '/api/leader/members/:id/position', LEADER, ({ me, params, body }) => {
  const { m } = myMember(me, params.id)
  if (m.position === '社长') fail('不能修改社长的职务')
  if (body.position === '社长') fail('一个社团只能有一位社长')
  m.position = body.position
  return null
})
R('DELETE', '/api/leader/members/:id', LEADER, ({ me, params }) => {
  const { c, m } = myMember(me, params.id)
  if (m.userId === me.id) fail('不能移除自己')
  db.members = db.members.filter((x) => x !== m)
  if (m.status === 1) sendMsg(m.userId, 'MEMBER_REMOVED', '您已被移出社团', `您已被移出「${c.name}」。`, c.id)
  return null
})
R('GET', '/api/leader/members/export', LEADER, ({ me }) => {
  const c = leaderClub(me)
  const rows = joinedMembers(c.id).map((m) => { const u = userById(m.userId); return [u.realName, u.studentNo, ['未知', '男', '女'][u.gender], u.college, u.major, u.phone, m.position, m.joinTime] })
  return csv(['姓名', '学号', '性别', '学院', '专业', '手机', '职务', '入社时间'], rows, `${c.name}-成员名单.csv`)
})

/* ===== 管理员：社团 ===== */
R('GET', '/api/admin/clubs', ADMIN, ({ me, query: q }) => {
  const list = clubs()
    .filter((c) => match(q.keyword, c.name, c.intro, userById(c.leaderId)?.realName))
    .filter((c) => !has(q.categoryId) || c.categoryId === num(q.categoryId))
    .filter((c) => !has(q.status) || c.status === num(q.status))
    .sort(byDesc('createTime'))
  return page(list.map((c) => clubVO(c, me)), q)
})
R('PUT', '/api/admin/clubs/:id/audit', ADMIN, ({ params, body: b }) => {
  const c = clubById(params.id) || fail('社团不存在', 404)
  if (c.status !== 0) fail('该社团已审核')
  if (b.status === 2 && !b.auditReason) fail('请填写驳回原因')
  c.status = b.status
  c.auditTime = now()
  c.auditReason = b.status === 2 ? b.auditReason : null
  if (b.status === 1) {
    const u = userById(c.leaderId)
    if (u.role === 'LEADER' && ledClub(u) && ledClub(u).id !== c.id) fail('申请人已负责其他社团')
    u.role = 'LEADER'
    const exist = db.members.find((m) => m.clubId === c.id && m.userId === u.id)
    if (exist) Object.assign(exist, { position: '社长', status: 1, joinTime: now() })
    else db.members.push({ id: nextId('members'), clubId: c.id, userId: u.id, position: '社长', applyReason: null, status: 1, joinTime: now(), createTime: now() })
    sendMsg(u.id, 'CLUB_AUDIT', '社团申请已通过', `恭喜！您申请的「${c.name}」已通过审核，您已成为社团负责人，重新进入系统即可使用管理后台。`, c.id)
  } else {
    sendMsg(c.leaderId, 'CLUB_AUDIT', '社团申请被驳回', `您申请的「${c.name}」未通过审核：${b.auditReason}`, c.id)
  }
  return null
})
R('PUT', '/api/admin/clubs/:id/status', ADMIN, ({ params, body }) => {
  const c = clubById(params.id) || fail('社团不存在', 404)
  if (![1, 3].includes(c.status)) fail('只能停用或启用已通过的社团')
  c.status = body.status
  sendMsg(c.leaderId, 'SYSTEM', body.status === 3 ? '社团已被停用' : '社团已恢复', `「${c.name}」${body.status === 3 ? '已被管理员停用，如有疑问请联系校团委' : '已恢复正常运营'}。`, c.id)
  return null
})
R('DELETE', '/api/admin/clubs/:id', ADMIN, ({ params }) => {
  const c = clubById(params.id) || fail('社团不存在', 404)
  c.deleted = 1
  // 见接口变更记录：同时删除旗下活动和公告
  db.activities.filter((a) => a.clubId === c.id).forEach((a) => (a.deleted = 1))
  db.notices.filter((n) => n.clubId === c.id).forEach((n) => (n.deleted = 1))
  const u = userById(c.leaderId)
  if (u && u.role === 'LEADER' && !ledClub(u)) u.role = 'STUDENT'
  return null
})

/* ===== 活动（门户） ===== */
R('GET', '/api/activities', ({ me, query: q }) => {
  let list = acts().filter((a) => a.status === 1 && clubById(a.clubId)?.status === 1)
    .filter((a) => match(q.keyword, a.title, a.summary, a.location))
    .filter((a) => !has(q.clubId) || a.clubId === num(q.clubId))
    .filter((a) => !has(q.categoryId) || clubById(a.clubId)?.categoryId === num(q.categoryId))
    .filter((a) => !has(q.phase) || phaseOf(a) === q.phase)
  if (q.sort === 'hot') list.sort((a, b) => db.signups.filter((s) => s.activityId === b.id).length - db.signups.filter((s) => s.activityId === a.id).length)
  else if (q.sort === 'upcoming') list = list.filter((a) => phaseOf(a) !== 'ENDED').sort(byAsc('startTime'))
  else list.sort(byDesc('startTime'))
  return page(list.map((a) => activityVO(a, me)), q)
})
R('GET', '/api/activities/my-signups', ({ me, query: q }) => {
  const list = db.signups.filter((s) => s.userId === me.id)
    .map((s) => ({ s, a: actById(s.activityId) })).filter((x) => x.a)
    .filter((x) => !has(q.phase) || phaseOf(x.a) === q.phase)
    .sort((x, y) => (x.a.startTime < y.a.startTime ? 1 : -1))
    .map(({ s, a }) => ({ ...activityVO(a, me), signupTime: s.createTime }))
  return page(list, q)
})
R('GET', '/api/activities/:id', ({ me, params }) => {
  const a = actById(params.id) || fail('活动不存在', 404)
  const club = db.clubs.find((c) => c.id === a.clubId)
  if (a.status !== 1 && me.role !== 'ADMIN' && club?.leaderId !== me.id) fail('活动不存在', 404)
  a.viewCount++
  return activityVO(a, me, true)
})
R('POST', '/api/activities/:id/signup', ({ me, params, body }) => {
  const a = actById(params.id)
  if (!a || a.status !== 1) fail('活动不存在或未发布')
  if (me.role === 'ADMIN') fail('管理员不能报名活动')
  if (phaseOf(a) !== 'SIGNING_UP') fail('不在报名时间内')
  const sus = db.signups.filter((s) => s.activityId === a.id)
  if (sus.some((s) => s.userId === me.id)) fail('您已报名该活动')
  if (a.maxParticipants > 0 && sus.length >= a.maxParticipants) fail('报名人数已满')
  db.signups.push({ id: nextId('signups'), activityId: a.id, userId: me.id, remark: body?.remark || null, checkedIn: 0, checkinTime: null, checkinType: null, createTime: now() })
  return null
})
R('DELETE', '/api/activities/:id/signup', ({ me, params }) => {
  const a = actById(params.id) || fail('活动不存在', 404)
  const s = db.signups.find((x) => x.activityId === a.id && x.userId === me.id)
  if (!s) fail('您未报名该活动')
  if (s.checkedIn) fail('已签到，不能取消报名')
  if (dayjs().isAfter(a.signupEnd)) fail('报名已截止，不能取消')
  db.signups = db.signups.filter((x) => x !== s)
  return null
})
function activeSession(activityId) {
  const ss = db.sessions.find((x) => x.activityId === activityId && x.status === 1)
  if (ss && dayjs().isAfter(ss.expireTime)) ss.status = 0
  return ss && ss.status === 1 ? ss : null
}
R('POST', '/api/activities/:id/checkin', ({ me, params, body }) => {
  const a = actById(params.id) || fail('活动不存在', 404)
  const s = db.signups.find((x) => x.activityId === a.id && x.userId === me.id)
  if (!s) fail('您未报名该活动')
  if (s.checkedIn) fail('您已签到')
  const ss = activeSession(a.id)
  if (!ss) fail('当前没有进行中的签到')
  if (String(body.code) !== ss.code) fail('签到码错误')
  Object.assign(s, { checkedIn: 1, checkinTime: now(), checkinType: 1 })
  return null
})
R('GET', '/api/activities/:id/photos', ({ params }) =>
  db.photos.filter((p) => p.activityId === Number(params.id)).sort(byDesc('createTime')).map(({ uploaderId, ...p }) => p)
)
R('GET', '/api/activities/:id/comments', ({ params, query: q }) => {
  const list = db.comments.filter((c) => c.activityId === Number(params.id)).sort(byDesc('createTime'))
  const avg = list.length ? Math.round((list.reduce((s, c) => s + c.rating, 0) / list.length) * 10) / 10 : null
  return { ...page(list.map(commentVO), q), avgRating: avg }
})
R('POST', '/api/activities/:id/comments', ({ me, params, body: b }) => {
  const a = actById(params.id) || fail('活动不存在', 404)
  if (phaseOf(a) !== 'ENDED') fail('活动结束后才能评价')
  const s = db.signups.find((x) => x.activityId === a.id && x.userId === me.id)
  if (!s?.checkedIn) fail('签到后才能评价')
  if (db.comments.some((c) => c.activityId === a.id && c.userId === me.id)) fail('您已评价过该活动')
  if (!(b.rating >= 1 && b.rating <= 5)) fail('请选择 1-5 星评分')
  db.comments.push({ id: nextId('comments'), activityId: a.id, userId: me.id, rating: b.rating, content: b.content || '', createTime: now() })
  return null
})

/* ===== 负责人：活动 ===== */
const myAct = (me, id, write = true) => {
  const c = leaderClub(me, write)
  const a = actById(id) || fail('活动不存在', 404)
  if (a.clubId !== c.id) fail('无权操作', 403)
  return { c, a }
}
R('GET', '/api/leader/activities', LEADER, ({ me, query: q }) => {
  const c = leaderClub(me)
  const list = acts().filter((a) => a.clubId === c.id)
    .filter((a) => match(q.keyword, a.title, a.location))
    .filter((a) => !has(q.status) || a.status === num(q.status))
    .filter((a) => !has(q.phase) || phaseOf(a) === q.phase)
    .sort(byDesc('createTime'))
  return page(list.map((a) => activityVO(a, me)), q)
})
const ACT_FIELDS = ['title', 'cover', 'summary', 'content', 'location', 'startTime', 'endTime', 'signupStart', 'signupEnd', 'maxParticipants', 'planFileUrl', 'planFileName']
R('POST', '/api/leader/activities', LEADER, ({ me, body: b }) => {
  const c = leaderClub(me, true)
  validateActivity(b)
  const a = { id: nextId('activities'), clubId: c.id, status: 0, auditReason: null, auditTime: null, publisherId: me.id, viewCount: 0, createTime: now(), deleted: 0, maxParticipants: 0 }
  ACT_FIELDS.forEach((k) => b[k] !== undefined && (a[k] = b[k]))
  db.activities.push(a)
  admins().forEach((ad) => sendMsg(ad.id, 'SYSTEM', '新的活动待审核', `「${a.title}」（${c.name}）等待审核。`, a.id))
  return activityVO(a, me, true)
})
R('PUT', '/api/leader/activities/:id', LEADER, ({ me, params, body: b }) => {
  const { a } = myAct(me, params.id)
  if (![0, 2].includes(a.status)) fail('只有待审核或被驳回的活动可以修改')
  validateActivity(b)
  ACT_FIELDS.forEach((k) => b[k] !== undefined && (a[k] = b[k]))
  a.status = 0
  a.auditReason = null
  return activityVO(a, me, true)
})
R('DELETE', '/api/leader/activities/:id', LEADER, ({ me, params }) => {
  const { a } = myAct(me, params.id)
  const cnt = db.signups.filter((s) => s.activityId === a.id).length
  if (a.status === 1 && cnt > 0) fail('已有同学报名，不能删除，可以取消活动')
  a.deleted = 1
  return null
})
R('PUT', '/api/leader/activities/:id/cancel', LEADER, ({ me, params }) => {
  const { a } = myAct(me, params.id)
  if (a.status !== 1) fail('只能取消已发布的活动')
  if (phaseOf(a) === 'ENDED') fail('活动已结束，不能取消')
  a.status = 3
  db.signups.filter((s) => s.activityId === a.id).forEach((s) => sendMsg(s.userId, 'ACTIVITY_CANCEL', '活动已取消', `很抱歉，您报名的「${a.title}」已被主办方取消。`, a.id))
  return null
})
R('GET', '/api/leader/activities/:id/signups/export', LEADER, ({ me, params }) => {
  const { a } = myAct(me, params.id, false)
  const rows = db.signups.filter((s) => s.activityId === a.id).map((s, i) => { const v = signupVO(s); return [i + 1, v.realName, v.studentNo, v.college, v.major, v.phone, v.createTime, v.checkedIn ? '是' : '否', v.checkinTime || '', v.remark || ''] })
  return csv(['序号', '姓名', '学号', '学院', '专业', '手机', '报名时间', '是否签到', '签到时间', '备注'], rows, `${a.title}-报名名单.csv`)
})
R('GET', '/api/leader/activities/:id/signups', LEADER, ({ me, params, query: q }) => {
  const { a } = myAct(me, params.id, false)
  const list = db.signups.filter((s) => s.activityId === a.id)
    .filter((s) => !has(q.checkedIn) || s.checkedIn === num(q.checkedIn))
    .filter((s) => { const u = userById(s.userId); return match(q.keyword, u?.realName, u?.studentNo) })
    .sort(byDesc('createTime'))
  return page(list.map(signupVO), q)
})
R('PUT', '/api/leader/signups/:signupId/checkin', LEADER, ({ me, params }) => {
  const s = db.signups.find((x) => x.id === Number(params.signupId)) || fail('报名记录不存在', 404)
  myAct(me, s.activityId)
  if (s.checkedIn) fail('该同学已签到')
  Object.assign(s, { checkedIn: 1, checkinTime: now(), checkinType: 2 })
  return null
})
function checkinStatus(a) {
  const ss = activeSession(a.id)
  const sus = db.signups.filter((s) => s.activityId === a.id)
  return {
    session: ss ? { ...ss, remainSeconds: Math.max(0, dayjs(ss.expireTime).diff(dayjs(), 'second')) } : null,
    signupCount: sus.length,
    checkedInCount: sus.filter((s) => s.checkedIn).length,
    recent: sus.filter((s) => s.checkedIn).sort(byDesc('checkinTime')).slice(0, 10)
      .map((s) => { const u = userById(s.userId); return { realName: u?.realName, avatar: u?.avatar, checkinTime: s.checkinTime } })
  }
}
R('POST', '/api/leader/activities/:id/checkin-session', LEADER, ({ me, params, body }) => {
  const { a } = myAct(me, params.id)
  if (a.status !== 1) fail('活动未发布')
  const d = Number(body.durationMinutes)
  if (!(d >= 1 && d <= 120)) fail('签到时长需为 1-120 分钟')
  db.sessions.filter((x) => x.activityId === a.id && x.status === 1).forEach((x) => (x.status = 0))
  const code = String(Math.floor(100000 + Math.random() * 900000))
  const ss = { id: nextId('sessions'), activityId: a.id, code, startTime: now(), expireTime: dayjs().add(d, 'minute').format(F), status: 1, createTime: now() }
  db.sessions.push(ss)
  return { ...ss, remainSeconds: d * 60 }
})
R('GET', '/api/leader/activities/:id/checkin-session', LEADER, ({ me, params }) => checkinStatus(myAct(me, params.id, false).a))
R('DELETE', '/api/leader/activities/:id/checkin-session', LEADER, ({ me, params }) => {
  const { a } = myAct(me, params.id)
  db.sessions.filter((x) => x.activityId === a.id && x.status === 1).forEach((x) => (x.status = 0))
  return null
})
R('POST', '/api/leader/activities/:id/photos', LEADER, ({ me, params, body }) => {
  const { a } = myAct(me, params.id)
  const added = (body.urls || []).map((url) => ({ id: nextId('photos'), activityId: a.id, url, uploaderId: me.id, createTime: now() }))
  db.photos.push(...added)
  return added.map(({ uploaderId, ...p }) => p)
})
R('DELETE', '/api/leader/photos/:photoId', LEADER, ({ me, params }) => {
  const p = db.photos.find((x) => x.id === Number(params.photoId)) || fail('照片不存在', 404)
  myAct(me, p.activityId)
  db.photos = db.photos.filter((x) => x !== p)
  return null
})

/* ===== 管理员：活动 ===== */
R('GET', '/api/admin/activities', ADMIN, ({ me, query: q }) => {
  const list = acts()
    .filter((a) => match(q.keyword, a.title, a.location))
    .filter((a) => !has(q.clubId) || a.clubId === num(q.clubId))
    .filter((a) => !has(q.status) || a.status === num(q.status))
    .filter((a) => !has(q.phase) || phaseOf(a) === q.phase)
    .sort(byDesc('createTime'))
  return page(list.map((a) => ({ ...activityVO(a, me), content: num(q.status) === 0 ? a.content : undefined })), q)
})
R('PUT', '/api/admin/activities/:id/audit', ADMIN, ({ params, body: b }) => {
  const a = actById(params.id) || fail('活动不存在', 404)
  if (a.status !== 0) fail('该活动已审核')
  if (b.status === 2 && !b.auditReason) fail('请填写驳回原因')
  a.status = b.status
  a.auditTime = now()
  a.auditReason = b.status === 2 ? b.auditReason : null
  sendMsg(a.publisherId, 'ACTIVITY_AUDIT', b.status === 1 ? '活动审核通过' : '活动审核未通过',
    b.status === 1 ? `您发布的「${a.title}」已通过审核，已在活动中心展示。` : `您发布的「${a.title}」未通过审核：${b.auditReason}`, a.id)
  return null
})
R('DELETE', '/api/admin/activities/:id', ADMIN, ({ params }) => {
  const a = actById(params.id) || fail('活动不存在', 404)
  a.deleted = 1
  return null
})

/* ===== 公告 ===== */
const noticeSort = (l) => l.sort((a, b) => b.isTop - a.isTop || (a.createTime < b.createTime ? 1 : -1))
R('GET', '/api/notices', ({ me, query: q }) => {
  const myClubs = db.members.filter((m) => m.userId === me.id && m.status === 1).map((m) => m.clubId)
  const list = noticeSort(notices()
    .filter((n) => n.scope === 0 || me.role === 'ADMIN' || myClubs.includes(n.clubId))
    .filter((n) => !has(q.scope) || n.scope === num(q.scope))
    .filter((n) => !has(q.clubId) || n.clubId === num(q.clubId))
    .filter((n) => match(q.keyword, n.title, stripHtml(n.content))))
  return page(list.map((n) => noticeVO(n)), q)
})
R('GET', '/api/notices/:id', ({ params }) => {
  const n = notices().find((x) => x.id === Number(params.id)) || fail('公告不存在', 404)
  n.viewCount++
  return noticeVO(n, true)
})
R('GET', '/api/admin/notices', ADMIN, ({ query: q }) => {
  const list = noticeSort(notices()
    .filter((n) => !has(q.scope) || n.scope === num(q.scope))
    .filter((n) => !has(q.clubId) || n.clubId === num(q.clubId))
    .filter((n) => match(q.keyword, n.title)))
  return page(list.map((n) => noticeVO(n, true)), q)
})
const checkNotice = (b) => { if (!b.title) fail('请填写公告标题'); if (!stripHtml(b.content || '') && !(b.content || '').includes('<img')) fail('请填写公告内容') }
R('POST', '/api/admin/notices', ADMIN, ({ me, body: b }) => {
  checkNotice(b)
  db.notices.push({ id: nextId('notices'), title: b.title, content: b.content, scope: 0, clubId: null, publisherId: me.id, isTop: b.isTop ? 1 : 0, viewCount: 0, createTime: now(), updateTime: now(), deleted: 0 })
  return null
})
R('PUT', '/api/admin/notices/:id', ADMIN, ({ params, body: b }) => {
  const n = notices().find((x) => x.id === Number(params.id)) || fail('公告不存在', 404)
  checkNotice(b)
  Object.assign(n, { title: b.title, content: b.content, isTop: b.isTop ? 1 : 0, updateTime: now() })
  return null
})
R('DELETE', '/api/admin/notices/:id', ADMIN, ({ params }) => {
  const n = notices().find((x) => x.id === Number(params.id)) || fail('公告不存在', 404)
  n.deleted = 1
  return null
})
R('GET', '/api/leader/notices', LEADER, ({ me, query: q }) => {
  const c = leaderClub(me)
  return page(noticeSort(notices().filter((n) => n.clubId === c.id).filter((n) => match(q.keyword, n.title))).map((n) => noticeVO(n, true)), q)
})
const myNotice = (me, id) => {
  const c = leaderClub(me, true)
  const n = notices().find((x) => x.id === Number(id)) || fail('公告不存在', 404)
  if (n.clubId !== c.id) fail('无权操作', 403)
  return n
}
R('POST', '/api/leader/notices', LEADER, ({ me, body: b }) => {
  const c = leaderClub(me, true)
  checkNotice(b)
  db.notices.push({ id: nextId('notices'), title: b.title, content: b.content, scope: 1, clubId: c.id, publisherId: me.id, isTop: b.isTop ? 1 : 0, viewCount: 0, createTime: now(), updateTime: now(), deleted: 0 })
  return null
})
R('PUT', '/api/leader/notices/:id', LEADER, ({ me, params, body: b }) => {
  const n = myNotice(me, params.id)
  checkNotice(b)
  Object.assign(n, { title: b.title, content: b.content, isTop: b.isTop ? 1 : 0, updateTime: now() })
  return null
})
R('DELETE', '/api/leader/notices/:id', LEADER, ({ me, params }) => {
  myNotice(me, params.id).deleted = 1
  return null
})

/* ===== 消息 ===== */
R('GET', '/api/messages', ({ me, query: q }) => {
  const list = db.messages.filter((m) => m.userId === me.id)
    .filter((m) => !has(q.isRead) || m.isRead === num(q.isRead))
    .filter((m) => !has(q.type) || m.type === q.type)
    .sort(byDesc('createTime'))
  return page(list.map(({ userId, ...m }) => m), q)
})
R('GET', '/api/messages/unread-count', ({ me }) => db.messages.filter((m) => m.userId === me.id && !m.isRead).length)
R('PUT', '/api/messages/read-all', ({ me }) => { db.messages.filter((m) => m.userId === me.id).forEach((m) => (m.isRead = 1)); return null })
R('PUT', '/api/messages/:id/read', ({ me, params }) => {
  const m = db.messages.find((x) => x.id === Number(params.id) && x.userId === me.id) || fail('消息不存在', 404)
  m.isRead = 1
  return null
})
R('DELETE', '/api/messages/:id', ({ me, params }) => {
  db.messages = db.messages.filter((x) => !(x.id === Number(params.id) && x.userId === me.id))
  return null
})

/* ===== 统计 ===== */
const monthsBack = (n) => Array.from({ length: n }, (_, i) => dayjs().subtract(n - 1 - i, 'month').format('YYYY-MM'))
const endedSignupRate = (actList) => {
  const ended = actList.filter((a) => phaseOf(a) === 'ENDED')
  const sus = db.signups.filter((s) => ended.some((a) => a.id === s.activityId))
  return sus.length ? Math.round((sus.filter((s) => s.checkedIn).length / sus.length) * 10000) / 10000 : 0
}
R('GET', '/api/admin/stats/overview', ADMIN, () => {
  const us = users()
  const today = dayjs().format('YYYY-MM-DD')
  return {
    userCount: us.length, studentCount: us.filter((u) => u.role === 'STUDENT').length, leaderCount: us.filter((u) => u.role === 'LEADER').length,
    clubCount: clubs().filter((c) => c.status === 1).length,
    activityCount: acts().filter((a) => a.status === 1).length,
    signupCount: db.signups.length,
    checkinRate: endedSignupRate(acts().filter((a) => a.status === 1)),
    pendingClubCount: clubs().filter((c) => c.status === 0).length,
    pendingActivityCount: acts().filter((a) => a.status === 0).length,
    todayNewUserCount: us.filter((u) => u.createTime?.startsWith(today)).length
  }
})
R('GET', '/api/admin/stats/activity-trend', ADMIN, ({ query: q }) =>
  monthsBack(Number(q.months) || 6).map((month) => {
    const list = acts().filter((a) => a.status === 1 && a.startTime.startsWith(month))
    return { month, activityCount: list.length, signupCount: db.signups.filter((s) => list.some((a) => a.id === s.activityId)).length }
  })
)
R('GET', '/api/admin/stats/club-member-rank', ADMIN, ({ query: q }) =>
  sortClubsHot(clubs().filter((c) => c.status === 1)).slice(0, Number(q.limit) || 10).map((c) => ({ clubId: c.id, name: c.name, memberCount: joinedMembers(c.id).length }))
)
R('GET', '/api/admin/stats/category-distribution', ADMIN, () =>
  [...db.categories].sort(byAsc('sort')).map((cat) => {
    const cs = clubs().filter((c) => c.categoryId === cat.id && c.status === 1)
    return { name: cat.name, clubCount: cs.length, memberCount: cs.reduce((s, c) => s + joinedMembers(c.id).length, 0) }
  })
)
R('GET', '/api/admin/stats/activity-signup-rank', ADMIN, ({ query: q }) =>
  acts().filter((a) => a.status === 1).map((a) => {
    const sus = db.signups.filter((s) => s.activityId === a.id)
    return { activityId: a.id, title: a.title, clubName: clubById(a.clubId)?.name, signupCount: sus.length, checkedInCount: sus.filter((s) => s.checkedIn).length }
  }).sort((a, b) => b.signupCount - a.signupCount).slice(0, Number(q.limit) || 10)
)
R('GET', '/api/leader/stats/overview', LEADER, ({ me }) => {
  const c = leaderClub(me)
  const list = acts().filter((a) => a.clubId === c.id)
  const pub = list.filter((a) => a.status === 1)
  const cms = db.comments.filter((x) => pub.some((a) => a.id === x.activityId))
  return {
    memberCount: joinedMembers(c.id).length,
    pendingMemberCount: db.members.filter((m) => m.clubId === c.id && m.status === 0).length,
    activityCount: pub.length,
    pendingActivityCount: list.filter((a) => a.status === 0).length,
    signupTotal: db.signups.filter((s) => pub.some((a) => a.id === s.activityId)).length,
    checkinRate: endedSignupRate(pub),
    avgRating: cms.length ? Math.round((cms.reduce((s, x) => s + x.rating, 0) / cms.length) * 10) / 10 : null
  }
})
R('GET', '/api/leader/stats/activity-signups', LEADER, ({ me, query: q }) => {
  const c = leaderClub(me)
  return acts().filter((a) => a.clubId === c.id && a.status === 1).sort(byDesc('startTime')).slice(0, Number(q.limit) || 10).reverse()
    .map((a) => { const sus = db.signups.filter((s) => s.activityId === a.id); return { activityId: a.id, title: a.title, signupCount: sus.length, checkedInCount: sus.filter((s) => s.checkedIn).length, maxParticipants: a.maxParticipants } })
})
R('GET', '/api/leader/stats/member-trend', LEADER, ({ me, query: q }) => {
  const c = leaderClub(me)
  const ms = joinedMembers(c.id)
  return monthsBack(Number(q.months) || 6).map((month) => ({
    month,
    newCount: ms.filter((m) => m.joinTime?.startsWith(month)).length,
    totalCount: ms.filter((m) => m.joinTime && m.joinTime.slice(0, 7) <= month).length
  }))
})
R('GET', '/api/leader/stats/position-distribution', LEADER, ({ me }) => {
  const ms = joinedMembers(leaderClub(me).id)
  return ['社长', '副社长', '部长', '干事', '成员'].map((position) => ({ position, count: ms.filter((m) => m.position === position).length })).filter((x) => x.count)
})
R('GET', '/api/stats/me', ({ me }) => {
  const sus = db.signups.filter((s) => s.userId === me.id)
  return {
    joinedClubCount: db.members.filter((m) => m.userId === me.id && m.status === 1 && clubById(m.clubId)?.status === 1).length,
    signupCount: sus.length, checkedInCount: sus.filter((s) => s.checkedIn).length,
    commentCount: db.comments.filter((c) => c.userId === me.id).length,
    unreadMessageCount: db.messages.filter((m) => m.userId === me.id && !m.isRead).length
  }
})
R('GET', '/api/stats/portal', ({ me }) => {
  const pub = acts().filter((a) => a.status === 1 && clubById(a.clubId)?.status === 1)
  const upcoming = pub.filter((a) => ['SIGNING_UP', 'NOT_STARTED', 'SIGNUP_CLOSED', 'ONGOING'].includes(phaseOf(a))).sort(byAsc('startTime'))
  const myClubs = db.members.filter((m) => m.userId === me.id && m.status === 1).map((m) => m.clubId)
  return {
    clubCount: clubs().filter((c) => c.status === 1).length,
    activityCount: pub.length,
    studentCount: users().filter((u) => u.role !== 'ADMIN').length,
    signupCount: db.signups.length,
    banners: upcoming.filter((a) => a.cover).slice(0, 5).map((a) => activityVO(a, me)),
    hotClubs: sortClubsHot(clubs().filter((c) => c.status === 1)).slice(0, 6).map((c) => clubVO(c, me, false)),
    upcomingActivities: upcoming.slice(0, 6).map((a) => activityVO(a, me)),
    latestNotices: noticeSort(notices().filter((n) => n.scope === 0 || myClubs.includes(n.clubId))).slice(0, 5).map((n) => noticeVO(n))
  }
})

/* ---------------- 导出（mock 中生成 CSV，真实后端为 xlsx） ---------------- */
function csv(header, rows, filename) {
  const esc = (v) => `"${String(v ?? '').replace(/"/g, '""')}"`
  const text = '﻿' + [header, ...rows].map((r) => r.map(esc).join(',')).join('\r\n')
  return new FileResult(new Blob([text], { type: 'text/csv;charset=utf-8' }), filename)
}

/* ---------------- axios 适配器 ---------------- */
const delay = (ms) => new Promise((r) => setTimeout(r, ms))

export async function mockAdapter(config) {
  await delay(100 + Math.random() * 200)
  const method = (config.method || 'get').toUpperCase()
  const url = new URL(config.url, 'http://mock')
  const query = Object.fromEntries(url.searchParams)
  Object.entries(config.params || {}).forEach(([k, v]) => { if (v !== undefined && v !== null) query[k] = v })
  let body = config.data
  if (typeof body === 'string') { try { body = JSON.parse(body) } catch { /* 原样 */ } }
  body = body ?? {}
  const auth = (config.headers?.get?.('Authorization') ?? config.headers?.Authorization ?? '').replace('Bearer ', '')

  const resp = (data, extra = {}) => ({ data, status: 200, statusText: 'OK', headers: {}, config, request: {}, ...extra })
  const route = routes.find((r) => r.method === method && r.re.test(url.pathname))
  if (!route) return resp({ code: 404, msg: `接口不存在：${method} ${url.pathname}`, data: null })

  const params = {}
  const m = url.pathname.match(route.re)
  route.keys.forEach((k, i) => (params[k] = decodeURIComponent(m[i + 1])))

  try {
    let me = null
    if (!route.public) {
      const id = Number(auth.replace('mock-token-', ''))
      me = users().find((u) => u.id === id)
      if (!me) return resp({ code: 401, msg: '登录已过期，请重新登录', data: null })
      if (me.status === 0) return resp({ code: 401, msg: '账号已被禁用', data: null })
      if (route.roles && !route.roles.includes(me.role)) return resp({ code: 403, msg: '无权访问', data: null })
    }
    const result = await route.fn({ me, params, query, body })
    if (method !== 'GET') persist()
    if (result instanceof FileResult) {
      return resp(result.blob, { headers: { 'content-disposition': `attachment; filename*=UTF-8''${encodeURIComponent(result.filename)}` } })
    }
    persist() // GET 中也可能有浏览数等变更
    return resp({ code: 200, msg: 'success', data: JSON.parse(JSON.stringify(result ?? null)) })
  } catch (e) {
    if (e instanceof Biz) return resp({ code: e.code, msg: e.message, data: null })
    console.error('[mock]', e)
    return resp({ code: 500, msg: '服务器异常', data: null })
  }
}

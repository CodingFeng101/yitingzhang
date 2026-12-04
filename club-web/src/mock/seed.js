// 演示数据（时间相对“现在”生成，任何时候打开都有 报名中/进行中 的活动）
import dayjs from 'dayjs'
import { genCover, genLogo } from '@/utils/placeholder'

const F = 'YYYY-MM-DD HH:mm:ss'
const at = (days, hour = null, minute = 0) => {
  let d = dayjs().add(days, 'day')
  if (hour !== null) d = d.hour(hour).minute(minute).second(0)
  return d.format(F)
}

// 可复现的伪随机
let s = 20261203
const rand = () => ((s = (s * 1103515245 + 12345) % 2147483648) / 2147483648)
const pick = (arr) => arr[Math.floor(rand() * arr.length)]
const shuffle = (arr) => [...arr].sort(() => rand() - 0.5)

const COLLEGES = [
  ['计算机学院', '软件工程'], ['计算机学院', '计算机科学与技术'], ['电子信息学院', '通信工程'],
  ['经济管理学院', '工商管理'], ['文学院', '汉语言文学'], ['艺术学院', '视觉传达设计'],
  ['外国语学院', '英语'], ['数学学院', '统计学'], ['机械工程学院', '机械设计制造'], ['体育学院', '运动训练']
]
const SURNAMES = '王李张刘陈杨黄赵吴周徐孙马朱胡郭何林罗高郑梁谢宋唐许韩冯邓曹彭曾萧田董潘袁蔡蒋余于杜叶程魏苏吕丁任沈'.split('')
const GIVEN = ['子涵', '欣怡', '梓轩', '雨桐', '浩宇', '诗琪', '一诺', '思远', '佳怡', '俊熙', '若汐', '宇航', '可欣', '博文', '语嫣', '天佑', '梦瑶', '泽宇', '心悦', '明轩', '书瑶', '嘉豪', '静怡', '睿哲', '晨曦', '景行', '安琪', '昊然', '芷若', '奕辰']

export function createSeed() {
  s = 20261203
  const users = []
  const pwd = '123456' // mock 中明文保存，仅用于演示
  const baseUser = (id, username, realName, role, i, extra = {}) => {
    const [college, major] = COLLEGES[i % COLLEGES.length]
    return {
      id, username, password: pwd, realName, role, status: 1,
      studentNo: role === 'ADMIN' ? null : `2023${String(10000 + id).slice(-5)}`,
      gender: i % 2 ? 2 : 1, avatar: null,
      phone: `13${String(800000000 + id * 7919).slice(0, 9)}`,
      email: `${username}@campus.edu.cn`, college: role === 'ADMIN' ? '校团委' : college, major: role === 'ADMIN' ? null : major,
      bio: null, lastLoginTime: at(-Math.floor(rand() * 10), 9 + Math.floor(rand() * 10)),
      createTime: at(-200 + id, 10), deleted: 0, ...extra
    }
  }
  users.push(baseUser(1, 'admin', '系统管理员', 'ADMIN', 0, { bio: '校团委社团管理中心' }))
  const leaders = [
    ['leader1', '林嘉怡', 0], ['leader2', '陈思远', 5], ['leader3', '王浩然', 9],
    ['leader4', '赵雨桐', 6], ['leader5', '周明轩', 3], ['leader6', '苏晚晴', 5]
  ]
  leaders.forEach(([u, n, ci], i) => users.push(baseUser(2 + i, u, n, 'LEADER', ci, { bio: '热爱社团工作，欢迎大家加入！' })))
  const students = ['张晓明', '李若曦', '刘子轩', '黄诗涵', '周俊杰', '吴欣然', '徐梓豪', '孙雅琪', '马一鸣', '朱婉清', '胡天宇', '郭可馨']
  students.forEach((n, i) => users.push(baseUser(8 + i, `student${i + 1}`, n, 'STUDENT', i)))
  users[7].bio = '软件工程大三，喜欢写代码和打篮球 🏀'
  // 额外的普通学生（不提供登录演示，让列表与统计更真实）
  for (let i = 0; i < 48; i++) {
    const id = 20 + i
    users.push(baseUser(id, `stu${id}`, pick(SURNAMES) + pick(GIVEN), 'STUDENT', i + 3))
  }

  const categories = [
    { id: 1, name: '学术科技', icon: 'Cpu', sort: 1 },
    { id: 2, name: '文化艺术', icon: 'Brush', sort: 2 },
    { id: 3, name: '体育竞技', icon: 'Basketball', sort: 3 },
    { id: 4, name: '公益实践', icon: 'Sunny', sort: 4 },
    { id: 5, name: '创新创业', icon: 'Promotion', sort: 5 },
    { id: 6, name: '兴趣爱好', icon: 'Camera', sort: 6 }
  ].map((c) => ({ ...c, createTime: at(-300) }))

  const clubDefs = [
    [1, '编程爱好者协会', 1, 2, '用代码改变世界，一起刷题、做项目、打比赛', '<p>编程爱好者协会成立于 2015 年，是学校规模最大的技术类社团之一。</p><p>我们定期举办 <b>算法训练营</b>、<b>前端/后端工作坊</b>、<b>Hackathon</b> 等活动，并组织会员参加 ACM-ICPC、蓝桥杯、互联网+ 等竞赛。</p><blockquote>无论你是零基础还是竞赛老手，这里都有适合你的成长路线。</blockquote>'],
    [2, '墨韵书画社', 2, 3, '笔墨传情，丹青寄意，传承中华书画艺术', '<p>墨韵书画社致力于传承和弘扬中国传统书画艺术，定期开设书法、国画体验课，举办书画展览与笔会。</p><p>社内有专业指导老师，零基础也能快速入门。</p>'],
    [3, '疾风篮球社', 3, 4, '热爱篮球的你，球场见！', '<p>疾风篮球社是学校最有活力的体育社团，每周三、周六固定训练，承办新生杯、冬季联赛等赛事。</p>'],
    [4, '青年志愿者协会', 4, 5, '奉献、友爱、互助、进步', '<p>青年志愿者协会组织社区服务、支教、环保宣传、大型赛会志愿服务等公益活动，累计服务时长超过 3 万小时。</p>'],
    [5, '星火创业联盟', 5, 6, '点燃创业梦想，链接创新资源', '<p>星火创业联盟为有创业想法的同学提供项目孵化、导师辅导、路演训练和比赛对接等支持。</p>'],
    [6, '光影摄影社', 6, 7, '用镜头记录校园的每一个瞬间', '<p>光影摄影社定期组织外拍、后期教学、摄影比赛和作品展览，器材不限，手机也能拍大片。</p>']
  ]
  const clubs = clubDefs.map(([id, name, categoryId, leaderId, intro, description]) => ({
    id, name, categoryId, leaderId, intro, description,
    logo: genLogo(name, name), cover: genCover(name + 'cover', ''),
    applyReason: '希望为同学们提供一个交流与成长的平台。', status: 1, auditReason: null,
    auditTime: at(-260 + id * 5), createTime: at(-262 + id * 5), deleted: 0
  }))
  clubs.push({
    id: 7, name: '创客空间', categoryId: 5, leaderId: 10, intro: '动手创造，3D 打印、Arduino、机器人',
    description: '<p>面向对硬件制作感兴趣的同学，计划开展 3D 打印、Arduino 和机器人制作等活动。</p>',
    logo: genLogo('创客空间', '创'), cover: genCover('创客空间cover'), applyReason: '学校目前缺少硬件创客类社团，已联系到指导老师和实验室场地。',
    status: 0, auditReason: null, auditTime: null, createTime: at(-2, 15), deleted: 0
  })
  clubs.push({
    id: 8, name: '桌游推理社', categoryId: 6, leaderId: 12, intro: '剧本杀、狼人杀、桌游爱好者聚集地',
    description: '<p>一起玩桌游吧。</p>', logo: genLogo('桌游推理社', '桌'), cover: null,
    applyReason: '想玩桌游。', status: 2, auditReason: '社团简介和申请理由过于简单，请补充活动规划和指导老师信息后重新提交。',
    auditTime: at(-5, 11), createTime: at(-7, 20), deleted: 0
  })

  // 成员
  const members = []
  let mid = 1
  const studentIds = users.filter((u) => u.role === 'STUDENT').map((u) => u.id)
  clubs.filter((c) => c.status === 1).forEach((c) => {
    members.push({ id: mid++, clubId: c.id, userId: c.leaderId, position: '社长', applyReason: null, status: 1, joinTime: c.auditTime, createTime: c.auditTime })
    const pool = shuffle(studentIds)
    const n = 12 + Math.floor(rand() * 14)
    const chosen = pool.slice(0, n)
    if (c.id === 1 || c.id === 3) if (!chosen.includes(8)) chosen.push(8) // student1 加入编程协会和篮球社
    chosen.forEach((uid, i) => {
      const daysAgo = Math.floor(rand() * 170) + 3
      const pos = i === 0 ? '副社长' : i < 3 ? '部长' : i < 5 ? '干事' : '成员'
      members.push({ id: mid++, clubId: c.id, userId: uid, position: pos, applyReason: '对社团活动很感兴趣，希望加入！', status: 1, joinTime: at(-daysAgo, 14), createTime: at(-daysAgo - 1, 20) })
    })
    // 待审批
    pool.slice(n, n + 2).forEach((uid, i) => {
      members.push({ id: mid++, clubId: c.id, userId: uid, position: '成员', applyReason: ['想认识更多志同道合的朋友', '之前有相关基础，希望在社团里继续提升'][i], status: 0, joinTime: null, createTime: at(-i - 1, 21) })
    })
  })
  // student1 申请加入摄影社（待审批）
  if (!members.some((m) => m.clubId === 6 && m.userId === 8)) {
    members.push({ id: mid++, clubId: 6, userId: 8, position: '成员', applyReason: '刚买了相机，想学习摄影～', status: 0, joinTime: null, createTime: at(-1, 22) })
  }

  // 活动：[clubId, 标题, 地点, 开始(天), 开始小时, 时长(小时), status, 名额, 摘要, auditReason]
  const actDefs = [
    [1, 'ACM 算法训练营·第一期', '理科楼 A301', -150, 14, 3, 1, 60, '从零开始系统学习算法与数据结构'],
    [2, '迎新书画笔会', '艺术楼展厅', -140, 15, 2, 1, 40, '新老社员以笔会友，现场挥毫泼墨'],
    [3, '新生杯篮球赛', '东区篮球场', -122, 16, 4, 1, 0, '一年一度新生篮球盛会'],
    [4, '社区敬老院探访', '阳光敬老院', -100, 9, 4, 1, 30, '陪伴老人，传递温暖'],
    [1, '前端开发入门工作坊', '图书馆研讨室 2', -76, 19, 2, 1, 40, 'HTML/CSS/JS 到 Vue 快速入门'],
    [6, '秋日校园摄影大赛', '全校园', -60, 8, 10, 1, 0, '记录校园最美秋色'],
    [5, '创业计划书分享会', '经管楼 B105', -45, 19, 2, 1, 80, '优秀创业团队分享计划书撰写经验'],
    [3, '三人篮球挑战赛', '西区篮球场', -30, 15, 4, 1, 48, '3V3 斗牛，谁是王者'],
    [4, '垃圾分类宣传周', '学生活动中心广场', -20, 10, 6, 1, 25, '走进宿舍与食堂宣传垃圾分类'],
    [2, '国风书法体验课', '艺术楼 204', -8, 14, 2, 1, 30, '零基础体验毛笔书法之美'],
    [1, 'Hackathon 24 小时编程马拉松', '创新创业中心', 0, null, 24, 1, 80, '24 小时组队开发，挑战创意极限'],
    [6, '初冬人像外拍', '镜湖公园', 4, 14, 3, 1, 30, '专业摄影师带队，教你拍出氛围感人像'],
    [1, 'AI 大模型应用讲座', '学术报告厅', 6, 19, 2, 1, 120, '大模型原理、应用开发与职业机会'],
    [3, '冬季篮球联赛', '体育馆', 10, 18, 3, 1, 64, '以学院为单位组队参赛'],
    [4, '爱心义卖市集', '学生活动中心广场', 0.6, 10, 6, 1, 50, '义卖所得全部捐赠给山区小学'],
    [5, '创新创业沙龙·第三期', '经管楼 B105', 25, 19, 2, 1, 60, '与投资人面对面，聊聊大学生创业'],
    [2, '新年春联义写', '学生食堂门口', 20, 10, 4, 0, 20, '为师生免费书写新春对联'],
    [6, '夜景延时摄影教学', '图书馆天台', 15, 19, 3, 0, 20, '学习夜景与延时摄影的拍摄与后期'],
    [3, '篮球裁判培训', '体育馆会议室', 12, 14, 2, 2, 30, '学习篮球规则与裁判手势', '活动地点未确认，请补充场地借用证明后重新提交。'],
    [5, '路演训练营', '创新创业中心', -10, 14, 3, 3, 40, '路演技巧专项训练']
  ]
  const activities = actDefs.map(([clubId, title, location, d, h, dur, status, max, summary, auditReason], i) => {
    const id = i + 1
    let start
    if (h === null) start = dayjs().subtract(2, 'hour').minute(0).second(0) // 进行中
    else start = dayjs().add(Math.floor(d), 'day').add((d % 1) * 24, 'hour').hour(h).minute(0).second(0)
    if (d > 0 && d < 1) start = dayjs().add(14, 'hour').minute(0).second(0) // 报名已截止，明天开始
    const end = start.add(dur, 'hour')
    const signupEnd = d > 0 && d < 1 ? dayjs().subtract(3, 'hour') : start.subtract(1, 'day').hour(23).minute(59).second(59)
    const signupStart = start.subtract(d >= 20 ? 10 : 12, 'day').hour(8).minute(0).second(0)
    const club = clubs.find((c) => c.id === clubId)
    return {
      id, clubId, title, location, summary,
      cover: genCover(title, ''),
      content: `<h3>活动介绍</h3><p>${summary}。本次活动由<b>${club.name}</b>主办，欢迎全校同学报名参加！</p><h3>活动安排</h3><ul><li>签到入场（请提前 10 分钟到达）</li><li>主题环节</li><li>互动交流与合影</li></ul><h3>注意事项</h3><blockquote>请按时参加，活动开始后由负责人发起线上签到，签到后可在活动结束后进行评价。</blockquote>`,
      startTime: start.format(F), endTime: end.format(F),
      signupStart: signupStart.format(F), signupEnd: signupEnd.format(F),
      maxParticipants: max,
      planFileUrl: i % 3 === 0 ? '#' : null, planFileName: i % 3 === 0 ? `${title}-活动方案.pdf` : null,
      status, auditReason: auditReason || null, auditTime: status === 0 ? null : signupStart.subtract(1, 'day').format(F),
      publisherId: club.leaderId, viewCount: 30 + Math.floor(rand() * 400),
      createTime: signupStart.subtract(2, 'day').format(F), deleted: 0
    }
  })

  // 报名、签到、评价、照片
  const signups = []
  const comments = []
  const photos = []
  let sid = 1, cid = 1, pid = 1
  const allSignable = users.filter((u) => u.role !== 'ADMIN').map((u) => u.id)
  const COMMENTS = ['组织得非常好，收获满满！', '学长学姐讲得很细致，下次还来', '氛围很棒，认识了很多新朋友', '时间安排稍微有点紧，但整体很不错', '非常有意义的一次活动 👍', '希望以后多举办类似的活动', '内容很干货，强烈推荐', '场地有点小，不过体验很好']
  activities.forEach((a) => {
    if (a.status !== 1 && a.status !== 3) return
    const now = dayjs()
    const started = dayjs(a.signupStart).isBefore(now)
    if (!started) return
    const ended = dayjs(a.endTime).isBefore(now)
    const ongoing = !ended && dayjs(a.startTime).isBefore(now)
    const cap = a.maxParticipants || 70
    const ratio = ended || ongoing ? 0.55 + rand() * 0.4 : 0.25 + rand() * 0.4
    let n = Math.min(cap, Math.floor(cap * ratio), allSignable.length)
    if (a.id === 15) n = Math.min(cap, 47) // 爱心义卖市集接近满员
    let pool = shuffle(allSignable).filter((u) => u !== 8)
    if ([1, 3, 5, 8, 10, 11, 12, 13].includes(a.id)) pool = [8, ...pool] // student1 的报名
    pool.slice(0, n).forEach((uid) => {
      const checkRate = ended ? 0.6 + rand() * 0.35 : 0
      let checked = (ended && rand() < checkRate + 0.15) || (ongoing && rand() < 0.6) || (uid === 8 && ended)
      if (a.status !== 1 || (a.id === 11 && uid === 8)) checked = false // 留给 student1 演示签到
      const st = dayjs(a.signupStart).add(Math.floor(rand() * 3 * 24), 'hour')
      signups.push({
        id: sid++, activityId: a.id, userId: uid, remark: rand() < 0.15 ? '可能会晚到 10 分钟' : null,
        checkedIn: checked ? 1 : 0,
        checkinTime: checked ? dayjs(a.startTime).add(Math.floor(rand() * 15), 'minute').format(F) : null,
        checkinType: checked ? (rand() < 0.9 ? 1 : 2) : null,
        createTime: (st.isAfter(now) ? now : st).format(F)
      })
    })
    if (ended && a.status === 1) {
      signups.filter((x) => x.activityId === a.id && x.checkedIn).slice(0, 4 + Math.floor(rand() * 6)).forEach((x) => {
        if (x.userId === 8 && a.id === 10) return // 留一个给 student1 演示评价
        comments.push({ id: cid++, activityId: a.id, userId: x.userId, rating: rand() < 0.75 ? 5 : 4, content: pick(COMMENTS), createTime: dayjs(a.endTime).add(Math.floor(rand() * 48) + 1, 'hour').format(F) })
      })
      for (let k = 0; k < 6; k++) photos.push({ id: pid++, activityId: a.id, url: genCover(`${a.title}-p${k}`, ''), uploaderId: a.publisherId, createTime: a.endTime })
    }
  })

  const notices = [
    { id: 1, title: '关于开展 2026 年度社团年审工作的通知', scope: 0, clubId: null, publisherId: 1, isTop: 1, content: '<p>各社团：</p><p>为进一步规范社团管理，现启动 2026 年度社团年审工作。请各社团负责人于 <b>12 月 20 日前</b> 在系统中完善社团资料，并提交年度活动总结。</p><p>年审结果将作为优秀社团评选的重要依据。</p><p style="text-align:right">校团委社团管理中心</p>' },
    { id: 2, title: '社团活动线上签到功能上线啦', scope: 0, clubId: null, publisherId: 1, isTop: 0, content: '<p>即日起，社团活动支持 <b>线上签到</b>：负责人在活动开始后发起签到，同学们输入 6 位签到码或扫描大屏二维码即可完成签到。</p><p>签到记录将用于第二课堂学分认定。</p>' },
    { id: 3, title: '冬季校园安全提示', scope: 0, clubId: null, publisherId: 1, isTop: 0, content: '<p>冬季气温较低，请各社团组织户外活动时注意防寒保暖，大型活动需提前报备。</p>' },
    { id: 4, title: '编程协会 Hackathon 组队须知', scope: 1, clubId: 1, publisherId: 2, isTop: 1, content: '<p>每队 3-4 人，请在报名备注中填写队名。比赛期间提供夜宵和休息区。</p>' },
    { id: 5, title: '篮球社本周训练时间调整', scope: 1, clubId: 3, publisherId: 4, isTop: 0, content: '<p>因体育馆检修，本周六训练改到东区室外场，时间不变。</p>' },
    { id: 6, title: '志愿者协会志愿时长认定说明', scope: 1, clubId: 4, publisherId: 5, isTop: 0, content: '<p>参加活动并完成签到即可认定志愿时长，请务必签到。</p>' },
    { id: 7, title: '摄影社器材借用规则', scope: 1, clubId: 6, publisherId: 7, isTop: 0, content: '<p>社员可在社团活动室借用相机与镜头，需提前一天登记。</p>' },
    { id: 8, title: '书画社笔墨纸砚领取通知', scope: 1, clubId: 2, publisherId: 3, isTop: 0, content: '<p>新社员请于周四下午到艺术楼 204 领取练习用笔墨纸砚。</p>' }
  ].map((n, i) => ({ ...n, viewCount: 20 + Math.floor(rand() * 300), createTime: at(-(i * 4 + 1), 10), updateTime: at(-(i * 4 + 1), 10), deleted: 0 }))

  let msgId = 1
  const messages = [
    [8, 'MEMBER_AUDIT', '入社申请已通过', '恭喜！您已成功加入「疾风篮球社」。', 3, 0, -1],
    [8, 'SYSTEM', '活动即将开始', '您报名的「AI 大模型应用讲座」将于近期开始，请准时参加。', 13, 0, -0.5],
    [8, 'ACTIVITY_CANCEL', '活动已取消', '很抱歉，您报名的「路演训练营」已被主办方取消。', 20, 1, -9],
    [8, 'MEMBER_AUDIT', '入社申请已通过', '恭喜！您已成功加入「编程爱好者协会」。', 1, 1, -100],
    [2, 'SYSTEM', '新的入社申请', '有同学申请加入「编程爱好者协会」，请及时审批。', 1, 0, -1],
    [2, 'ACTIVITY_AUDIT', '活动审核通过', '您发布的「AI 大模型应用讲座」已通过审核。', 13, 0, -6],
    [2, 'CLUB_AUDIT', '社团年审提醒', '请于 12 月 20 日前完善社团资料。', 1, 1, -3],
    [12, 'CLUB_AUDIT', '社团申请被驳回', '您申请的「桌游推理社」未通过审核：社团简介和申请理由过于简单。', 8, 0, -5],
    [1, 'SYSTEM', '新的社团申请待审核', '「创客空间」提交了创建申请，请及时审核。', 7, 0, -2],
    [1, 'SYSTEM', '新的活动待审核', '「新年春联义写」等待审核。', 17, 0, -1]
  ].map(([userId, type, title, content, relatedId, isRead, d]) => ({ id: msgId++, userId, type, title, content, relatedId, isRead, createTime: dayjs().add(d, 'day').format(F) }))

  return {
    users, categories, clubs, members, activities, signups, sessions: [], photos, comments, notices, messages, files: [],
    seq: {
      users: users.length + 1, categories: 7, clubs: 9, members: mid, activities: activities.length + 1,
      signups: sid, sessions: 1, photos: pid, comments: cid, notices: notices.length + 1, messages: msgId, files: 1
    }
  }
}

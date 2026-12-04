<template>
  <div class="auth">
    <div class="theme"><ThemeToggle /></div>

    <section class="hero">
      <div class="blob b1" /><div class="blob b2" /><div class="blob b3" />
      <div class="hero-inner">
        <div class="brand"><img src="@/assets/logo.svg" /><span>社团家</span></div>
        <h1>发现热爱，<br />遇见同好。</h1>
        <p class="slogan">大学生校园社团活动管理平台 —— 社团申请、活动报名、线上签到、数据统计，一站搞定。</p>
        <div class="float-cards">
          <div class="fc fc1"><div class="ic" style="background:#5B6CFF"><el-icon><Cpu /></el-icon></div><div><b>编程爱好者协会</b><span>128 位成员</span></div></div>
          <div class="fc fc2"><div class="ic" style="background:#22C55E"><el-icon><Calendar /></el-icon></div><div><b>AI 大模型讲座</b><span>报名中 · 86/120</span></div></div>
          <div class="fc fc3"><div class="ic" style="background:#F59E0B"><el-icon><Select /></el-icon></div><div><b>签到成功</b><span>14:03 · 疾风篮球社</span></div></div>
        </div>
        <div class="features">
          <div><el-icon><OfficeBuilding /></el-icon>社团管理</div>
          <div><el-icon><Calendar /></el-icon>活动报名</div>
          <div><el-icon><Iphone /></el-icon>扫码签到</div>
          <div><el-icon><TrendCharts /></el-icon>数据统计</div>
        </div>
      </div>
    </section>

    <section class="panel">
      <div class="form-card">
        <transition name="fade-up" mode="out-in">
          <!-- 登录 -->
          <div v-if="mode === 'login'" key="login">
            <h2>欢迎回来 👋</h2>
            <p class="sub">登录你的账号，继续探索校园社团</p>
            <el-form ref="loginRef" :model="loginForm" :rules="loginRules" size="large" @keyup.enter="doLogin">
              <el-form-item prop="username">
                <el-input v-model="loginForm.username" placeholder="请输入账号" :prefix-icon="User" clearable />
              </el-form-item>
              <el-form-item prop="password">
                <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" :prefix-icon="Lock" show-password />
              </el-form-item>
              <div class="row">
                <el-checkbox v-model="remember">记住账号</el-checkbox>
                <el-link type="primary" underline="never" @click="forgot">忘记密码？</el-link>
              </div>
              <el-button type="primary" class="submit" :loading="loading" @click="doLogin">登 录</el-button>
            </el-form>
            <div class="demo">
              <div class="demo-title"><span>演示账号一键登录</span></div>
              <div class="demo-list">
                <div v-for="d in demos" :key="d.u" class="demo-item" @click="fill(d)">
                  <div class="di" :style="{ background: d.c }"><el-icon><component :is="d.i" /></el-icon></div>
                  <div class="dn">{{ d.n }}</div>
                  <div class="du">{{ d.u }}</div>
                </div>
              </div>
            </div>
            <p class="switch">还没有账号？<el-link type="primary" underline="never" @click="go('register')">立即注册</el-link></p>
          </div>

          <!-- 注册 -->
          <div v-else key="register">
            <h2>创建账号 ✨</h2>
            <p class="sub">注册后即可加入社团、报名活动</p>
            <el-steps :active="step" finish-status="success" simple class="steps">
              <el-step title="账号信息" />
              <el-step title="个人信息" />
            </el-steps>
            <el-form ref="regRef" :model="reg" :rules="regRules" size="large" label-position="top">
              <template v-if="step === 0">
                <el-form-item prop="username"><el-input v-model="reg.username" placeholder="账号：4-20 位字母、数字或下划线" :prefix-icon="User" /></el-form-item>
                <el-form-item prop="password"><el-input v-model="reg.password" type="password" show-password placeholder="密码：6-20 位" :prefix-icon="Lock" /></el-form-item>
                <el-form-item prop="confirm"><el-input v-model="reg.confirm" type="password" show-password placeholder="确认密码" :prefix-icon="Lock" /></el-form-item>
                <el-button type="primary" class="submit" @click="nextStep">下一步</el-button>
              </template>
              <template v-else>
                <el-row :gutter="12">
                  <el-col :span="14"><el-form-item prop="realName"><el-input v-model="reg.realName" placeholder="真实姓名" :prefix-icon="Avatar" /></el-form-item></el-col>
                  <el-col :span="10"><el-form-item><el-radio-group v-model="reg.gender"><el-radio-button :value="1">男</el-radio-button><el-radio-button :value="2">女</el-radio-button></el-radio-group></el-form-item></el-col>
                </el-row>
                <el-form-item prop="studentNo"><el-input v-model="reg.studentNo" placeholder="学号" :prefix-icon="Postcard" /></el-form-item>
                <el-row :gutter="12">
                  <el-col :span="12"><el-form-item><el-input v-model="reg.college" placeholder="学院" /></el-form-item></el-col>
                  <el-col :span="12"><el-form-item><el-input v-model="reg.major" placeholder="专业" /></el-form-item></el-col>
                </el-row>
                <el-form-item prop="phone"><el-input v-model="reg.phone" placeholder="手机号（选填）" :prefix-icon="Iphone" /></el-form-item>
                <div class="btns">
                  <el-button size="large" @click="step = 0">上一步</el-button>
                  <el-button type="primary" size="large" class="grow" :loading="loading" @click="doRegister">注 册</el-button>
                </div>
              </template>
            </el-form>
            <p class="switch">已有账号？<el-link type="primary" underline="never" @click="go('login')">返回登录</el-link></p>
          </div>
        </transition>
      </div>
      <p class="copy">© {{ new Date().getFullYear() }} 校团委社团管理中心<span v-if="USE_MOCK"> · 演示模式（模拟数据）</span></p>
    </section>
  </div>
</template>

<script setup>
import { ElMessage, ElMessageBox } from 'element-plus'
import { User, Lock, Avatar, Postcard, Iphone } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { authApi } from '@/api'
import { USE_MOCK } from '@/utils/request'
import ThemeToggle from '@/components/ThemeToggle.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const mode = computed(() => (route.path === '/register' ? 'register' : 'login'))
const go = (m) => router.replace('/' + m)

/* 登录 */
const loginRef = ref()
const loading = ref(false)
const remember = ref(!!localStorage.getItem('club-remember'))
const loginForm = reactive({ username: localStorage.getItem('club-remember') || '', password: '' })
const loginRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}
const demos = [
  { n: '管理员', u: 'admin', i: 'Management', c: 'linear-gradient(135deg,#EF4444,#F97316)' },
  { n: '社团负责人', u: 'leader1', i: 'Medal', c: 'linear-gradient(135deg,#F59E0B,#FACC15)' },
  { n: '学生', u: 'student1', i: 'User', c: 'linear-gradient(135deg,#5B6CFF,#8E6CFF)' }
]
function fill(d) {
  loginForm.username = d.u
  loginForm.password = '123456'
  doLogin()
}
async function doLogin() {
  await loginRef.value?.validate()
  loading.value = true
  try {
    const u = await userStore.login(loginForm)
    remember.value ? localStorage.setItem('club-remember', loginForm.username) : localStorage.removeItem('club-remember')
    ElMessage.success(`欢迎回来，${u.realName}`)
    const redirect = route.query.redirect
    // 回跳地址需当前角色有权访问，否则进入角色首页（避免切换账号后跳到 403）
    let target = userStore.homePath
    if (redirect && !String(redirect).startsWith('/login')) {
      const r = router.resolve(String(redirect))
      const need = [...r.matched].reverse().find((m) => m.meta.roles)?.meta.roles
      if (r.matched.length && (!need || need.includes(userStore.user?.role))) target = redirect
    }
    router.replace(target)
  } finally {
    loading.value = false
  }
}
function forgot() {
  ElMessageBox.alert('请联系校团委社团管理中心（管理员）为你重置密码，重置后的初始密码为 123456。', '忘记密码', { confirmButtonText: '知道了' })
}

/* 注册 */
const regRef = ref()
const step = ref(0)
const reg = reactive({ username: '', password: '', confirm: '', realName: '', gender: 1, studentNo: '', college: '', major: '', phone: '' })
const regRules = {
  username: [{ required: true, message: '请输入账号', trigger: 'blur' }, { pattern: /^\w{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }, { min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' }],
  confirm: [{ validator: (_, v, cb) => (v === reg.password ? cb() : cb(new Error('两次输入的密码不一致'))), trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  studentNo: [{ required: true, message: '请输入学号', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }]
}
async function nextStep() {
  await regRef.value.validateField(['username', 'password', 'confirm'])
  step.value = 1
}
async function doRegister() {
  await regRef.value.validate()
  loading.value = true
  try {
    const { confirm, ...data } = reg
    await authApi.register(data)
    ElMessage.success('注册成功，请登录')
    loginForm.username = reg.username
    loginForm.password = ''
    step.value = 0
    go('login')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.auth { min-height: 100vh; display: flex; background: var(--c-bg); position: relative; }
.theme { position: absolute; right: 20px; top: 16px; z-index: 5; }

.hero {
  flex: 1.2; position: relative; overflow: hidden; color: #fff;
  background: linear-gradient(135deg, #4f5ef7 0%, #7b5cff 55%, #a66cff 100%);
  display: flex; align-items: center; justify-content: center; padding: 48px;
  .blob { position: absolute; border-radius: 50%; filter: blur(60px); opacity: 0.55; animation: float 14s ease-in-out infinite; }
  .b1 { width: 420px; height: 420px; background: #ff7ac6; top: -120px; left: -80px; }
  .b2 { width: 360px; height: 360px; background: #38e1ff; bottom: -100px; right: -60px; animation-delay: -5s; }
  .b3 { width: 260px; height: 260px; background: #ffd56b; top: 40%; left: 55%; opacity: 0.35; animation-delay: -9s; }
  .hero-inner { position: relative; max-width: 520px; width: 100%; }
  .brand { display: flex; align-items: center; gap: 10px; font-size: 22px; font-weight: 800; img { width: 44px; height: 44px; filter: drop-shadow(0 4px 10px rgba(0,0,0,.15)); } }
  h1 { font-size: 48px; line-height: 1.25; margin-top: 40px; font-weight: 800; letter-spacing: 2px; }
  .slogan { margin-top: 18px; font-size: 16px; line-height: 1.8; opacity: 0.88; }
  .float-cards { position: relative; height: 190px; margin-top: 30px; }
  .fc {
    position: absolute; display: flex; align-items: center; gap: 12px; padding: 12px 16px; border-radius: 16px;
    background: rgba(255, 255, 255, 0.16); border: 1px solid rgba(255, 255, 255, 0.28); backdrop-filter: blur(14px);
    box-shadow: 0 12px 30px rgba(30, 20, 90, 0.2); animation: bob 6s ease-in-out infinite;
    b { display: block; font-size: 14px; } span { font-size: 12px; opacity: 0.8; }
    .ic { width: 38px; height: 38px; border-radius: 11px; display: flex; align-items: center; justify-content: center; font-size: 18px; }
  }
  .fc1 { left: 0; top: 10px; }
  .fc2 { left: 200px; top: 70px; animation-delay: -2s; }
  .fc3 { left: 40px; top: 130px; animation-delay: -4s; }
  .features { display: flex; gap: 22px; margin-top: 20px; font-size: 14px; opacity: 0.9; flex-wrap: wrap;
    div { display: flex; align-items: center; gap: 6px; } }
}
@keyframes float { 0%, 100% { transform: translate(0, 0) scale(1); } 33% { transform: translate(40px, -30px) scale(1.08); } 66% { transform: translate(-30px, 30px) scale(0.95); } }
@keyframes bob { 0%, 100% { transform: translateY(0); } 50% { transform: translateY(-10px); } }

.panel { flex: 1; display: flex; flex-direction: column; align-items: center; justify-content: center; padding: 40px 24px; }
.form-card {
  width: 100%; max-width: 420px; padding: 40px 36px; border-radius: 24px;
  background: var(--c-card); box-shadow: 0 20px 60px rgba(91, 108, 255, 0.12); border: 1px solid var(--c-border);
  h2 { font-size: 26px; font-weight: 800; }
  .sub { color: var(--c-text-3); margin: 8px 0 28px; font-size: 14px; }
  .row { display: flex; justify-content: space-between; align-items: center; margin: -4px 0 20px; }
  .submit { width: 100%; height: 46px; font-size: 16px; border-radius: 12px; letter-spacing: 2px; }
  .switch { text-align: center; margin-top: 22px; font-size: 14px; color: var(--c-text-3); }
  .steps { margin-bottom: 20px; border-radius: 10px; }
  .btns { display: flex; gap: 12px; .grow { flex: 1; } }
  :deep(.el-input__wrapper) { border-radius: 12px; }
}
.demo {
  margin-top: 26px;
  .demo-title { display: flex; align-items: center; gap: 10px; font-size: 12px; color: var(--c-text-3);
    &::before, &::after { content: ''; flex: 1; height: 1px; background: var(--c-border); } }
  .demo-list { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-top: 14px; }
  .demo-item {
    display: flex; flex-direction: column; align-items: center; padding: 12px 6px; border-radius: 14px; cursor: pointer;
    border: 1px solid var(--c-border); transition: all 0.2s;
    &:hover { border-color: var(--c-primary); transform: translateY(-2px); box-shadow: var(--shadow); }
    .di { width: 34px; height: 34px; border-radius: 10px; color: #fff; display: flex; align-items: center; justify-content: center; }
    .dn { font-size: 13px; font-weight: 600; margin-top: 6px; }
    .du { font-size: 11px; color: var(--c-text-3); }
  }
}
.copy { margin-top: 20px; font-size: 12px; color: var(--c-text-3); }

@media (max-width: 960px) {
  .hero { display: none; }
}
</style>

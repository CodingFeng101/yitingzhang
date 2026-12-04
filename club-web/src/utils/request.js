import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import router from '@/router'

export const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'

const service = axios.create({ baseURL: '', timeout: 20000 })

// Mock 模式：用浏览器内的模拟后端替换网络请求（按需加载）
if (USE_MOCK) {
  service.defaults.adapter = async (config) => {
    const { mockAdapter } = await import('@/mock')
    return mockAdapter(config)
  }
}

service.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.token) config.headers.Authorization = `Bearer ${userStore.token}`
  return config
})

let redirecting = false
function handleUnauthorized(msg) {
  const userStore = useUserStore()
  userStore.clear()
  if (!redirecting) {
    redirecting = true
    ElMessage.warning(msg || '登录已过期，请重新登录')
    const current = router.currentRoute.value
    router.replace({ path: '/login', query: current.meta?.public ? {} : { redirect: current.fullPath } })
      .finally(() => setTimeout(() => (redirecting = false), 1000))
  }
}

service.interceptors.response.use(
  async (res) => {
    const config = res.config
    // 文件下载
    if (config.responseType === 'blob') {
      const blob = res.data
      const isJson = !(blob instanceof Blob) || (blob.type && blob.type.includes('application/json'))
      if (isJson) {
        const body = blob instanceof Blob ? JSON.parse(await blob.text()) : blob
        if (body.code === 401) handleUnauthorized(body.msg)
        if (body.code !== 200) {
          ElMessage.error(body.msg || '导出失败')
          return Promise.reject(new Error(body.msg))
        }
      }
      return res
    }
    const { code, msg, data } = res.data || {}
    if (code === 200) {
      // 审核类写操作成功后通知管理端刷新菜单角标
      if (config.method !== 'get' && /\/audit\b/.test(config.url || '')) window.dispatchEvent(new Event('club:badges'))
      return data
    }
    if (code === 401) {
      handleUnauthorized(msg)
    } else if (!config.silent) {
      ElMessage.error(code === 500 ? '服务器开小差了，请稍后再试' : msg || '请求失败')
    }
    const err = new Error(msg)
    err.code = code
    return Promise.reject(err)
  },
  (error) => {
    if (error.response?.status === 401) handleUnauthorized()
    else if (!error.config?.silent) ElMessage.error(error.code === 'ECONNABORTED' ? '请求超时' : '网络异常，请检查后端服务是否启动')
    return Promise.reject(error)
  }
)

export const get = (url, params, cfg = {}) => service.get(url, { params, ...cfg })
export const post = (url, data, cfg = {}) => service.post(url, data, cfg)
export const put = (url, data, cfg = {}) => service.put(url, data, cfg)
export const del = (url, params, cfg = {}) => service.delete(url, { params, ...cfg })

// 下载文件（导出 Excel）
export async function download(url, params, fallbackName = '导出.xlsx') {
  const res = await service.get(url, { params, responseType: 'blob' })
  let name = fallbackName
  const cd = res.headers?.['content-disposition'] || ''
  const m = cd.match(/filename\*=UTF-8''([^;]+)/i) || cd.match(/filename="?([^";]+)"?/i)
  if (m) name = decodeURIComponent(m[1])
  const href = URL.createObjectURL(res.data)
  const a = document.createElement('a')
  a.href = href
  a.download = name
  a.click()
  URL.revokeObjectURL(href)
}

export default service

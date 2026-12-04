import { useUserStore } from '@/stores/user'

// v-role="['ADMIN']" 按角色显示元素
const role = {
  mounted(el, { value }) {
    const roles = Array.isArray(value) ? value : [value]
    if (!roles.includes(useUserStore().role)) el.parentNode?.removeChild(el)
  }
}

export default {
  install(app) {
    app.directive('role', role)
  }
}

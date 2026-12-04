// 分页列表通用逻辑
export function useTable(fetcher, defaults = {}, { pageSize = 10, immediate = true } = {}) {
  const query = reactive({ pageNum: 1, pageSize, ...defaults })
  const list = ref([])
  const total = ref(0)
  const loading = ref(false)
  const raw = ref({})

  const clean = (q) => Object.fromEntries(Object.entries(q).filter(([, v]) => v !== '' && v !== null && v !== undefined))

  async function load() {
    loading.value = true
    try {
      const res = await fetcher(clean(query))
      raw.value = res || {}
      list.value = res?.records || []
      total.value = res?.total || 0
    } finally {
      loading.value = false
    }
  }
  function search() {
    query.pageNum = 1
    return load()
  }
  function reset() {
    Object.keys(query).forEach((k) => {
      if (!['pageNum', 'pageSize'].includes(k)) query[k] = defaults[k] ?? undefined
    })
    return search()
  }
  if (immediate) onMounted(load)
  return { query, list, total, loading, raw, load, search, reset }
}

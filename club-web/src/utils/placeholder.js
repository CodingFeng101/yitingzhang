// 本地生成的渐变占位图（离线可用），用于封面/Logo 为空或演示数据
const PALETTES = [
  ['#5B6CFF', '#8E6CFF'],
  ['#EC4899', '#F97316'],
  ['#06B6D4', '#3B82F6'],
  ['#22C55E', '#06B6D4'],
  ['#F59E0B', '#EF4444'],
  ['#A855F7', '#EC4899'],
  ['#14B8A6', '#5B6CFF'],
  ['#F97316', '#FACC15']
]

export function hash(s) {
  let h = 0
  for (const c of String(s)) h = (h * 31 + c.charCodeAt(0)) | 0
  return Math.abs(h)
}

const esc = (t) => String(t).replace(/[<>&"]/g, (c) => ({ '<': '&lt;', '>': '&gt;', '&': '&amp;', '"': '&quot;' }[c]))
const uri = (svg) => 'data:image/svg+xml;charset=utf-8,' + encodeURIComponent(svg)

export function genCover(seed, text = '', w = 800, h = 450) {
  const [a, b] = PALETTES[hash(seed) % PALETTES.length]
  const r = hash(seed + '#')
  const circles = Array.from({ length: 6 }, (_, i) => {
    const cx = ((r >> (i * 3)) % 100) / 100 * w
    const cy = ((r >> (i * 2 + 1)) % 100) / 100 * h
    const rad = 40 + ((r >> i) % 140)
    return `<circle cx="${cx}" cy="${cy}" r="${rad}" fill="#fff" opacity="${0.06 + (i % 3) * 0.04}"/>`
  }).join('')
  const label = text ? `<text x="48" y="${h - 56}" font-family="PingFang SC,Microsoft YaHei,sans-serif" font-size="44" font-weight="700" fill="#fff" opacity=".92">${esc(text.slice(0, 14))}</text>` : ''
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="0 0 ${w} ${h}"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${a}"/><stop offset="1" stop-color="${b}"/></linearGradient></defs><rect width="100%" height="100%" fill="url(#g)"/>${circles}<path d="M0 ${h * 0.78} Q ${w * 0.3} ${h * 0.62} ${w * 0.6} ${h * 0.8} T ${w} ${h * 0.72} V ${h} H 0 Z" fill="#fff" opacity=".1"/>${label}</svg>`
  return uri(svg)
}

export function genLogo(seed, text = '') {
  const [a, b] = PALETTES[hash(seed) % PALETTES.length]
  const ch = esc((text || '社').slice(0, 1))
  const svg = `<svg xmlns="http://www.w3.org/2000/svg" width="200" height="200" viewBox="0 0 200 200"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="${a}"/><stop offset="1" stop-color="${b}"/></linearGradient></defs><rect width="200" height="200" rx="48" fill="url(#g)"/><circle cx="160" cy="40" r="50" fill="#fff" opacity=".12"/><text x="100" y="128" text-anchor="middle" font-family="PingFang SC,Microsoft YaHei,sans-serif" font-size="92" font-weight="700" fill="#fff">${ch}</text></svg>`
  return uri(svg)
}

export function avatarColor(name = '') {
  return PALETTES[hash(name) % PALETTES.length]
}

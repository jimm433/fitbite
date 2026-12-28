// 對戰畫面的動畫：背景、角色、招式特效、大招特寫都畫在同一張畫布上。
// 每一格只由「演到第幾毫秒」決定，和 Android 版的 ArenaArt.kt 用同一套算式。
import { FIGHTERS, FINAL } from './battle.js'

/** 每個屬性三種顏色：亮、主色、深。 */
export const COLORS = {
  FIRE: ['#FFF0B8', '#FF8A2A', '#E5341F'],
  WATER: ['#E6FBFF', '#45B8FF', '#1F5BFF'],
  GRASS: ['#F2FFC9', '#7EDB57', '#1E9A55'],
  EARTH: ['#FFEBC8', '#E0A458', '#8E5A2C'],
  BOLT: ['#FFFFFF', '#FFE14D', '#9A5BFF'],
  NONE: ['#FFFFFF', '#FFE9A8', '#FFB85C'],
}
/** 有十六格對戰動作的角色；還沒有的用平常的姿勢代替。圖由 tools/mascot/gen_pixel.py 產生。 */
export const DRAWN = ['CAT', 'SHIBA']
const POSES = { idle: 0, attack: 1, cast: 2, help: 3, hurt: 4, down: 5, win: 2 }
const ROWS = { attack: 0, cast: 4, help: 4, hurt: 8, down: 12 }
/** 現在該用左邊數來第幾張。[n] 是四格裡的第幾格。 */
export function frameOf(pet, pose, n = 0) {
  if (!DRAWN.includes(pet)) return POSES[pose]
  return pose === 'idle' ? 7 : pose === 'win' ? 16 : ROWS[pose] + n
}
/** 一張圖裡有三種大小：[從上面第幾列開始, 幾格寬高]。 */
export const SIZES = { cut: [0, 72], big: [72, 64], small: [136, 52] }
const SHEET = 188
export const sheetUrl = (pet) => `mascot/pixel/${pet.toLowerCase()}.png`
/** 腳底在圖的多高。 */
const FOOT = 0.915
/** 演到第幾格：過了幾個時間點。 */
const step = (ms, ...marks) => marks.filter((m) => ms >= m).length

/** 一段演出要多久、第幾毫秒打到。 */
export function timing(event) {
  if (event.type === 'item') return { hit: 250, end: 850 }
  if (event.type === 'turn') return { hit: 0, end: 0 }
  if (event.type === 'swap') return { hit: 300, end: 700 }
  if (event.type === 'end') return { hit: 0, end: 900 }
  return [{ hit: 320, end: 1000 }, { hit: 640, end: 1350 }, { hit: 380, end: 1050 }, { hit: 1750, end: 2700 }][event.move]
}
const CUT = 1000
/** 絕招特寫還在畫面上。 */
export const cuttingIn = (event, at) => event?.move === 3 && at < CUT + 120

const rnd = (i, k = 0) => { const v = Math.sin(i * 12.9898 + k * 78.233) * 43758.5453; return v - Math.floor(v) }
const clamp = (v) => Math.min(1, Math.max(0, v))
const mix = (a, b, t) => a + (b - a) * t
const out = (t) => 1 - (1 - t) ** 3
const TAU = Math.PI * 2

const cache = new Map()
function sprite(pet) {
  const url = sheetUrl(pet)
  if (!cache.has(url)) {
    const s = { img: new Image(), white: null }
    s.img.onload = () => {
      const c = Object.assign(document.createElement('canvas'), { width: s.img.naturalWidth, height: s.img.naturalHeight })
      const g = c.getContext('2d')
      g.drawImage(s.img, 0, 0)
      g.globalCompositeOperation = 'source-in'
      g.fillStyle = '#fff'
      g.fillRect(0, 0, c.width, c.height)
      s.white = c
    }
    s.img.src = url
    cache.set(url, s)
  }
  return cache.get(url)
}
/** 先把兩隻的圖讀好，開打才不會閃。 */
export const preload = (pets, element) => { cache.clear(); const f = element.toLowerCase(); plain(f); plain(`${f}_cloud`); pets.forEach(sprite) }

// ---- 基本圖形 ----
function dot(g, x, y, r, color, alpha) {
  if (r <= 0 || alpha <= 0) return
  g.globalAlpha = clamp(alpha)
  g.fillStyle = color
  g.beginPath()
  g.arc(x, y, r, 0, TAU)
  g.fill()
}
function glow(g, x, y, r, color, alpha) {
  if (r <= 0 || alpha <= 0) return
  const f = g.createRadialGradient(x, y, 0, x, y, r)
  f.addColorStop(0, color)
  f.addColorStop(1, `${color}00`)
  g.globalAlpha = clamp(alpha)
  g.fillStyle = f
  g.fillRect(x - r, y - r, r * 2, r * 2)
}
function ring(g, x, y, r, width, color, alpha, squash = 1) {
  if (r <= 0 || width <= 0 || alpha <= 0) return
  g.globalAlpha = clamp(alpha)
  g.strokeStyle = color
  g.lineWidth = width
  g.beginPath()
  g.ellipse(x, y, r, r * squash, 0, 0, TAU)
  g.stroke()
}
function shape(g, points, color, alpha) {
  if (alpha <= 0) return
  g.globalAlpha = clamp(alpha)
  g.fillStyle = color
  g.beginPath()
  points.forEach(([x, y], i) => (i ? g.lineTo(x, y) : g.moveTo(x, y)))
  g.closePath()
  g.fill()
}
function line(g, points, width, color, alpha) {
  if (alpha <= 0) return
  g.globalAlpha = clamp(alpha)
  g.strokeStyle = color
  g.lineWidth = width
  g.lineJoin = 'round'
  g.lineCap = 'round'
  g.beginPath()
  points.forEach(([x, y], i) => (i ? g.lineTo(x, y) : g.moveTo(x, y)))
  g.stroke()
}
const poly = (x, y, r, n, turn, rough = 0, seed = 0) => Array.from({ length: n }, (_, i) => {
  const a = turn + (i / n) * TAU
  const q = r * (1 - rough * rnd(seed, i))
  return [x + q * Math.cos(a), y + q * Math.sin(a)]
})
const starry = (x, y, r, n, inner, turn) => Array.from({ length: n * 2 }, (_, i) => {
  const a = turn + (i / (n * 2)) * TAU
  const q = i % 2 ? r * inner : r
  return [x + q * Math.cos(a), y + q * Math.sin(a)]
})
const leaf = (x, y, r, a) => [[-1, 0], [-0.45, -0.42], [0.25, -0.4], [1, 0], [0.25, 0.4], [-0.45, 0.42]].map(([u, v]) => [x + r * (u * Math.cos(a) - v * Math.sin(a)), y + r * (u * Math.sin(a) + v * Math.cos(a))])

// ---- 招式特效。[p] 0 到 1 是飛過去，[u] 0 到 1 是打中之後 ----
const FX = {
  NONE(g, c, from, to, s, p, u) {
    if (u <= 0) return
    shape(g, starry(to.x, to.y, s * 0.62 * out(u), 9, 0.45, 0.2), c[1], (1 - u) * 0.95)
    shape(g, starry(to.x, to.y, s * 0.4 * out(u), 9, 0.45, 0.5), c[0], 1 - u)
  },
  FIRE(g, c, from, to, s, p, u, big) {
    if (p > 0 && u <= 0) for (let i = 0; i < 34 * big; i++) {
      const q = p - i * 0.013
      if (q < 0) continue
      const wave = Math.sin(q * 9 + i) * s * 0.07
      const x = mix(from.x, to.x, q) + wave
      const y = mix(from.y, to.y, q) - Math.sin(q * Math.PI) * s * 0.35 + wave
      const k = 1 - i / (34 * big)
      glow(g, x, y, s * (0.1 + 0.2 * k), i < 3 ? c[0] : i < 14 ? c[1] : c[2], 0.12 + 0.3 * k)
    }
    if (u > 0) {
      glow(g, to.x, to.y, s * (0.5 + out(u) * 0.7), c[2], (1 - u) * 0.8)
      for (let i = 0; i < 46 * big; i++) {
        const a = rnd(i, 1) * TAU
        const far = s * (0.15 + 0.6 * rnd(i, 2)) * out(u)
        const x = to.x + Math.cos(a) * far
        const y = to.y + Math.sin(a) * far * 0.7 - u * u * s * (0.3 + 0.7 * rnd(i, 3))
        glow(g, x, y, s * 0.2 * (1 - u) * (0.5 + rnd(i, 4)), c[i % 5 ? 1 + (i % 2) : 0], (1 - u) * 0.6)
      }
      ring(g, to.x, to.y, s * 0.85 * out(u), s * 0.07 * (1 - u), c[0], 1 - u)
    }
  },
  WATER(g, c, from, to, s, p, u, big) {
    if (p > 0 && u <= 0) for (let k = 0; k < 2; k++) for (let i = 0; i < 30 * big; i++) {
      const q = p - i * 0.016
      if (q < 0) continue
      const side = Math.sin(q * 13 + k * Math.PI) * s * 0.13
      const x = mix(from.x, to.x, q) + side
      const y = mix(from.y, to.y, q) - Math.sin(q * Math.PI) * s * 0.18 + side * 0.6
      glow(g, x, y, s * 0.13, c[2], 0.5)
      dot(g, x, y, s * 0.05 * (1 - i / (40 * big)), i % 4 ? c[1] : c[0], 0.95)
    }
    if (u > 0) {
      for (let k = 0; k < 3; k++) ring(g, to.x, to.y + s * 0.2, s * (0.35 + k * 0.28) * out(clamp(u * 1.4 - k * 0.15)), s * 0.055 * (1 - u), k ? c[1] : c[0], 1 - u, 0.42)
      for (let i = 0; i < 40 * big; i++) {
        const a = -Math.PI / 2 + (rnd(i, 1) - 0.5) * 2.4
        const v = s * (0.7 + 1.1 * rnd(i, 2))
        const x = to.x + Math.cos(a) * v * u
        const y = to.y + s * 0.15 + Math.sin(a) * v * u + s * 1.7 * u * u
        dot(g, x, y, s * 0.055 * (1 - u * 0.6) * (0.4 + rnd(i, 3)), c[i % 2], 1 - u * u)
      }
      glow(g, to.x, to.y, s * 0.8, c[1], (1 - u) * 0.6)
    }
  },
  GRASS(g, c, from, to, s, p, u, big) {
    if (p > 0 && u <= 0) for (let i = 0; i < 16 * big; i++) {
      const q = clamp(p * 1.25 - rnd(i, 1) * 0.25)
      const a = q * 11 + i * 1.7
      const x = mix(from.x, to.x, q) + Math.cos(a) * s * 0.2
      const y = mix(from.y, to.y, q) + Math.sin(a) * s * 0.2
      shape(g, leaf(x, y, s * 0.11, a + 1), c[1 + (i % 2)], 0.95)
      line(g, [[x - Math.cos(a + 1) * s * 0.09, y - Math.sin(a + 1) * s * 0.09], [x + Math.cos(a + 1) * s * 0.09, y + Math.sin(a + 1) * s * 0.09]], s * 0.01, c[0], 0.9)
    }
    if (u > 0) {
      for (let k = 0; k < 3 * big; k++) {
        const w = clamp(u * 2.2 - k * 0.22)
        if (w <= 0 || w >= 1) continue
        const a = -0.7 + (k % 3) * 0.75
        const r = s * 0.72
        shape(g, [[-1, 0], [0, -0.09], [1, 0], [0, 0.09]].map(([x, y]) => [to.x + r * (x * Math.cos(a) - y * Math.sin(a) * (1 - w)), to.y + r * (x * Math.sin(a) + y * Math.cos(a) * (1 - w))]), c[0], 1 - w * w)
      }
      for (let i = 0; i < 26 * big; i++) {
        const a = rnd(i, 1) * TAU
        const far = s * (0.3 + 0.8 * rnd(i, 2)) * out(u)
        shape(g, leaf(to.x + Math.cos(a) * far, to.y + Math.sin(a) * far + u * u * s * 0.4, s * 0.09 * (1.2 - u), a + u * 7), c[1 + (i % 2)], 1 - u * u)
      }
      glow(g, to.x, to.y, s * 0.8, c[1], (1 - u) * 0.7)
    }
  },
  EARTH(g, c, from, to, s, p, u, big) {
    if (p > 0) for (let i = 0; i < 5 * big; i++) {
      const q = clamp((p - rnd(i, 1) * 0.35) / 0.65)
      if (u > 0 || q <= 0) continue
      const x = to.x + (rnd(i, 2) - 0.5) * s * 0.9
      const y = mix(to.y - s * 2.1, to.y + s * 0.15, q * q)
      const r = s * (0.13 + 0.12 * rnd(i, 3))
      shape(g, poly(x, y, r, 7, q * 4 + i, 0.3, i), c[2], 1)
      shape(g, poly(x - r * 0.15, y - r * 0.2, r * 0.62, 7, q * 4 + i, 0.3, i), c[1], 1)
    }
    if (u > 0) {
      const ground = to.y + s * 0.42
      for (let i = 0; i < 9; i++) {
        const a = (i / 9) * Math.PI
        const h = s * (0.3 + 0.4 * rnd(i, 5)) * Math.sin(Math.PI * clamp(u * 1.3))
        const x = to.x - Math.cos(a) * s * 0.72
        shape(g, [[x - s * 0.09, ground], [x + (rnd(i, 6) - 0.5) * s * 0.12, ground - h], [x + s * 0.09, ground]], c[1 + (i % 2)], 1 - u * u)
      }
      for (let i = 0; i < 30 * big; i++) {
        const a = -Math.PI * rnd(i, 1)
        const v = s * (0.6 + 1.2 * rnd(i, 2))
        const x = to.x + Math.cos(a) * v * u
        const y = ground + Math.sin(a) * v * u + s * 1.5 * u * u
        shape(g, poly(x, y, s * 0.06 * (0.5 + rnd(i, 3)), 5, u * 8 + i, 0.3, i), c[i % 3], 1 - u * u)
      }
      ring(g, to.x, ground, s * 1.05 * out(u), s * 0.12 * (1 - u), c[0], (1 - u) * 0.8, 0.3)
    }
  },
  BOLT(g, c, from, to, s, p, u, big) {
    if (p > 0 && u <= 0) {
      ring(g, from.x, from.y, s * 0.7 * (1 - p), s * 0.035, c[1], p)
      for (let i = 0; i < 14 * big; i++) {
        const a = rnd(i, 1) * TAU
        const far = s * 0.75 * (1 - clamp(p * 1.3 - rnd(i, 2) * 0.3))
        line(g, [[from.x + Math.cos(a) * far, from.y + Math.sin(a) * far], [from.x + Math.cos(a) * far * 0.75, from.y + Math.sin(a) * far * 0.75]], s * 0.025, c[i % 3], 0.9)
      }
    }
    if (u > 0) {
      const frame = Math.floor(u * 9)
      if (u < 0.6) for (let k = 0; k < 2 * big; k++) {
        const top = to.x + (rnd(k, frame) - 0.5) * s * (k ? 1.9 : 0.5)
        const pts = Array.from({ length: 10 }, (_, i) => [mix(top, to.x + (k ? (rnd(k, 9) - 0.5) * s * 0.6 : 0), i / 9) + (i && i < 9 ? (rnd(i + k * 10, frame + 3) - 0.5) * s * 0.34 : 0), mix(to.y - s * 2.6, to.y + s * 0.35, i / 9)])
        line(g, pts, s * 0.15 / Math.sqrt(big), c[2], 0.5 * (1 - u))
        line(g, pts, s * 0.06 / big, c[1], 0.8 * (1 - u))
        line(g, pts, s * 0.025 / big, c[0], 1)
      }
      for (let i = 0; i < 22 * big; i++) {
        const a = rnd(i, 1) * TAU
        const near = s * (0.2 + 0.6 * rnd(i, 2)) * out(u)
        const bend = a + (rnd(i, 4) - 0.5) * 1.2
        const x = to.x + Math.cos(a) * near
        const y = to.y + Math.sin(a) * near
        line(g, [[x, y], [x + Math.cos(bend) * s * 0.13, y + Math.sin(bend) * s * 0.13], [x + Math.cos(a) * s * 0.24, y + Math.sin(a) * s * 0.24]], s * 0.025, c[i % 3], 1 - u)
      }
      glow(g, to.x, to.y, s * 0.95, c[2], (1 - u) * 0.8)
      ring(g, to.x, to.y + s * 0.35, s * 0.9 * out(u), s * 0.05 * (1 - u), c[1], 1 - u, 0.35)
    }
  },
}

/** 輔助技能與道具：在自己身上亮起來。 */
function helpFx(g, kind, at, s, u) {
  if (u <= 0 || u >= 1) return
  const c = { HEAL: COLORS.GRASS, ORANGE: COLORS.GRASS, FOCUS: COLORS.FIRE, CHILI: COLORS.FIRE, GUARD: COLORS.WATER, BUBBLE: COLORS.WATER, TEA: COLORS.BOLT, NUMB: COLORS.BOLT }[kind]
  glow(g, at.x, at.y, s * 0.9, c[1], Math.sin(u * Math.PI) * 0.7)
  for (let k = 0; k < 2; k++) ring(g, at.x, at.y + s * 0.42 - s * 0.9 * clamp(u * 1.3 - k * 0.25), s * 0.55, s * 0.035, c[k], Math.sin(u * Math.PI), 0.3)
  for (let i = 0; i < 20; i++) {
    const x = at.x + (rnd(i, 1) - 0.5) * s * 1.1
    const y = at.y + s * 0.45 - s * (0.5 + rnd(i, 2)) * u
    const r = s * 0.06 * (0.5 + rnd(i, 3))
    const a = Math.sin(clamp(u * 1.2 - rnd(i, 4) * 0.2) * Math.PI)
    if (kind === 'HEAL' || kind === 'ORANGE') { shape(g, [[x - r, y - r * 0.32], [x + r, y - r * 0.32], [x + r, y + r * 0.32], [x - r, y + r * 0.32]], c[0], a); shape(g, [[x - r * 0.32, y - r], [x + r * 0.32, y - r], [x + r * 0.32, y + r], [x - r * 0.32, y + r]], c[0], a) } else shape(g, starry(x, y, r, 4, 0.35, 0), c[i % 2], a)
  }
}

// ---- 場地：像素風。先畫在一格一點的小畫布上，再放大，不要平滑 ----
const HORIZON = 80 // 地景圖裡地平線在第幾列
const MARGIN = 8 // 畫面晃動時邊緣多留幾格
/** 腳下圓台的顏色：面、亮邊、側面、影子；和飄在空中的東西。 */
const FIELDS = {
  GRASS: { pad: ['#A8E878', '#D4FA9C', '#5C9C44', '#3E7A34'], bits: ['#FFFFFF', '#D4FA9C', '#FFB8D0'], rise: false },
  FIRE: { pad: ['#8C5450', '#C07C68', '#4A2230', '#2A1020'], bits: ['#FFD24A', '#FF8A2A', '#FF5A24'], rise: true },
  WATER: { pad: ['#FFF0C4', '#FFFFFF', '#D0AC70', '#A88450'], bits: ['#FFFFFF', '#C4F2F8', '#8CE0F0'], rise: true },
  EARTH: { pad: ['#F0C080', '#FFE0A8', '#AC7440', '#7C4C2C'], bits: ['#FFE8B8', '#F0C080', '#C88C50'], rise: false },
  BOLT: { pad: ['#7460B8', '#A890E8', '#32265E', '#1A1238'], bits: ['#FFF6B0', '#FFD83D', '#C8A0FF'], rise: true },
}
/** 蓋上一張圖；[white] 是受傷時閃白的程度。 */
function stamp(g, pet, frame, size, at, alpha, white) {
  const { img, white: mask } = sprite(pet)
  if (!mask) return
  const [top, n] = SIZES[size]
  g.globalAlpha = alpha
  g.drawImage(img, frame * n, top, n, n, ...at)
  if (white) { g.globalAlpha = white; g.drawImage(mask, frame * n, top, n, n, ...at) }
}
/** 絕招卡上的角色特寫，每種絕招用不同的動作，翻成朝右。 */
export function castStyle(pet, ult = 0) {
  const n = SIZES.cut[1]
  const cols = n * (DRAWN.includes(pet) ? 17 : 6)
  return { backgroundImage: `url(${sheetUrl(pet)})`, '--cols': cols, '--rows': SHEET, '--y': ult === 2 && DRAWN.includes(pet) ? 24 : 9, '--x': frameOf(pet, ...(ult === 1 ? [DRAWN.includes(pet) ? 'win' : 'help', 0] : ult === 2 ? ['attack', 0] : ['cast', 2])) * n }
}
/** 對戰海報上的像素夥伴：背景圖的樣式，寬度是 [width] 的一格。 */
export function posterStyle(pet, width) {
  const [top, n] = SIZES.big
  const k = width / n
  const cols = SIZES.cut[1] * (DRAWN.includes(pet) ? 17 : 6)
  return {
    width: `${width}px`, height: `${width}px`, imageRendering: 'pixelated', backgroundImage: `url(${sheetUrl(pet)})`,
    backgroundSize: `${cols * k}px ${SHEET * k}px`, backgroundPosition: `${-frameOf(pet, 'idle') * n * k}px ${-top * k}px`,
  }
}
const plain = (name) => {
  const url = `mascot/field/${name}.png`
  if (!cache.has(url)) { const s = { img: new Image() }; s.img.src = url; cache.set(url, s) }
  return cache.get(url).img
}
const BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]].map((r) => r.map((v) => v / 16))
const layers = [0, 1].map(() => ({ canvas: null, g: null }))
/** 小畫布；[c] 是一格多大。 */
function low(i, w, h, c) {
  const l = layers[i]
  l.canvas ??= document.createElement('canvas')
  const cols = Math.ceil(w / c) + MARGIN * 2
  const rows = Math.ceil(h / c) + MARGIN * 2
  if (l.canvas.width !== cols || l.canvas.height !== rows) { l.canvas.width = cols; l.canvas.height = rows }
  l.g = l.canvas.getContext('2d')
  l.g.setTransform(1, 0, 0, 1, 0, 0)
  l.g.globalAlpha = 1
  l.g.globalCompositeOperation = 'source-over'
  l.g.clearRect(0, 0, cols, rows)
  l.g.imageSmoothingEnabled = false
  return l
}
/** 透明度收成三階，中間用網點過渡，邊緣才會是一格一格的。 */
function crisp(l) {
  const { width, height } = l.canvas
  const px = l.g.getImageData(0, 0, width, height)
  const d = px.data
  for (let i = 3, n = 0; i < d.length; i += 4, n++) if (d[i]) d[i] = Math.floor((d[i] / 255) * 2 + BAYER[Math.floor(n / width) % 4][(n % width) % 4]) * 127.5
  l.g.putImageData(px, 0, 0)
}
function blow(g, l, c) {
  g.globalAlpha = 1
  g.imageSmoothingEnabled = false
  g.drawImage(l.canvas, -MARGIN * c, -MARGIN * c, l.canvas.width * c, l.canvas.height * c)
  g.imageSmoothingEnabled = true
}
function field(g, w, h, ms, element, spots, c) {
  const l = low(0, w, h, c)
  const q = l.g
  const { width: cols, height: rows } = l.canvas
  const art = FIELDS[element]
  const name = element.toLowerCase()
  const left = Math.floor((cols - 200) / 2)
  const top = Math.round((h * 0.42) / c) + MARGIN - HORIZON
  const land = plain(name)
  const sky = plain(`${name}_cloud`)
  if (land.complete && land.naturalWidth) {
    q.drawImage(land, 0, 0, 200, 1, left, 0, 200, Math.max(0, top)) // 天空往上補滿
    q.drawImage(land, left, top)
  }
  if (sky.complete && sky.naturalWidth) {
    const x = (left - Math.floor(ms / 260) % 200) % 200
    for (let k = 0; k < 3; k++) q.drawImage(sky, x + k * 200, top + 6)
  }
  for (const p of spots) pad(q, p, c, art.pad)
  for (let i = 0; i < 18; i++) {
    const t = (rnd(i, 1) + ms / (6000 + 5000 * rnd(i, 2))) % 1
    const x = Math.round(cols * rnd(i, 3) + Math.sin(ms / 900 + i) * 3)
    const y = Math.round(rows * (art.rise ? 1 - t * 0.75 : 0.25 + t * 0.75))
    q.fillStyle = art.bits[i % 3]
    q.fillRect(x, y, 1 + (i % 4 === 0), 1)
  }
  blow(g, l, c)
}
/** 一列一列疊出來的圓台。 */
function pad(q, p, c, [face, light, side, dark]) {
  const cx = Math.round(p.x / c) + MARGIN
  const cy = Math.round(p.foot / c) + MARGIN
  const rx = Math.round((p.s * 0.44) / c)
  const ry = Math.round((p.s * 0.1) / c)
  const oval = (dy, grow, color) => {
    q.fillStyle = color
    for (let y = -ry - grow; y <= ry + grow; y++) {
      const half = Math.round((rx + grow) * Math.sqrt(Math.max(0, 1 - (y / (ry + grow + 0.5)) ** 2)))
      q.fillRect(cx - half, cy + y + dy, half * 2, 1)
    }
  }
  oval(5, 1, dark)
  for (let d = 4; d > 0; d--) oval(d, 0, side)
  oval(0, 0, light)
  oval(1, -1, face)
}

/** 兩隻面對面站在哪裡、多大；[k] 是一點有幾個實際像素。 */
export function arenaSpots(w, h, boss, k = 1) {
  // 一格多大：場地要鋪滿、角色大約半個畫面寬，再對齊螢幕的實際像素。
  const c = Math.round(Math.max(Math.min(w, h * 0.8) / 128, w / 184, (h * 0.42) / 72, (h * 0.58) / 100) * k) / k
  // 放不下就用小一號的圖；關主比平常大一號。
  const fits = SIZES.big[1] * c <= Math.min(w * 0.64, h * 0.6)
  const size = { me: fits ? 'big' : 'small', foe: fits ? (boss ? 'cut' : 'big') : boss ? 'big' : 'small' }
  // 頭上要留位置放體力和下一招；寬螢幕的標題在中間，可以放得比較高。
  const room = h * 0.79 - (w < 600 ? 128 : 96)
  while (size.foe !== 'small' && SIZES[size.foe][1] * c * 0.76 > room) size.foe = size.foe === 'cut' ? 'big' : 'small'
  const far = Math.min(w * 0.25, SIZES.big[1] * c)
  return {
    c, size,
    me: { x: w / 2 - far, foot: h * 0.86, s: SIZES[size.me][1] * c },
    foe: { x: w / 2 + far, foot: h * 0.79, s: SIZES[size.foe][1] * c },
  }
}

/**
 * 畫一格。[scene]：me、foe 是現在顯示的狀態，boss 是不是關主，event 是正在演的事、at 是演到第幾毫秒。
 * [ms] 是一直往前走的時間，[calm] 是使用者關掉動態效果。
 */
export function drawArena(g, w, h, ms, scene, calm) {
  const { event, at = 0, boss } = scene
  const { c, size, ...spot } = arenaSpots(w, h, boss, g.getTransform().a)
  for (const p of Object.values(spot)) p.y = p.foot - p.s * 0.4
  const time = event ? timing(event) : null
  /** 特效也畫成一格一格的。 */
  const pixels = (draw, soft = true) => {
    const l = low(1, w, h, c)
    l.g.setTransform(1 / c, 0, 0, 1 / c, MARGIN, MARGIN)
    draw(l.g)
    if (soft) crisp(l)
    blow(g, l, c)
  }
  const attack = event?.type === 'move' && !(event.move === 2 && event.damage === 0 && !event.blocked)
  const other = event?.who === 'me' ? 'foe' : 'me'
  const ult = event?.type === 'move' && event.move === 3
  const after = time ? at - time.hit : 0
  const hit = attack && after >= 0

  g.save()
  if (hit && !calm) {
    const power = [5, 9, 4, 22][event.move] * (event.crit ? 1.6 : 1) * Math.max(0, 1 - after / 420)
    g.translate((rnd(Math.floor(at / 30), 1) - 0.5) * power * 2, (rnd(Math.floor(at / 30), 2) - 0.5) * power * 2)
  }
  field(g, w, h, calm ? 0 : ms, scene.field ?? FIGHTERS[scene.foe.pet].element, [spot.foe, spot.me], c)

  for (const who of ['foe', 'me']) {
    const f = scene[who]
    const p = spot[who]
    const toward = who === 'me' ? 1 : -1
    const acting = event?.who === who && event.type === 'move'
    const drawn = DRAWN.includes(f.pet)
    let pose = 'idle'
    let n = 0
    let dx = 0, dy = 0, tilt = 0, fade = 1
    let sy = calm ? 1 : 1 + 0.018 * Math.sin(ms / 420 + (who === 'me' ? 0 : 2))
    let white = 0
    if (acting) {
      const go = event.move === 0 || (event.move === 2 && attack)
      if (go) {
        // 往後縮、撲過去、彈回來。
        const q = at < 140 ? -0.12 * (at / 140) : at < time.hit ? mix(-0.12, 0.72, ((at - 140) / (time.hit - 140)) ** 2) : 0.72 * (1 - out(clamp(after / 380)))
        dx = (spot[other].x - p.x) * q
        dy = (spot[other].foot - p.foot) * q - Math.max(0, q) * p.s * 0.12
        pose = (drawn ? after < 380 : at > 90 && after < 260) ? 'attack' : 'idle'
        n = step(at, 140, time.hit - 40, time.hit + 180)
      } else if (after < 420 && (!ult || at > CUT)) {
        pose = event.move === 2 ? 'help' : 'cast'
        n = ult ? step(at, CUT + 130, CUT + 300, time.hit + 330) : event.move === 2 ? step(at, 500) * 3 : step(at, 100, 230, time.hit + 260)
        const q = clamp((at - (ult ? CUT : 0)) / 260)
        dy = -Math.sin(q * Math.PI) * p.s * 0.14
        sy *= 1 + 0.06 * Math.sin(q * TAU)
        pixels((l) => glow(l, p.x, p.y, p.s * 0.75, COLORS[FIGHTERS[f.pet].element][1], 0.6 * q * clamp(1 - after / 420)))
      }
    }
    if (hit && who === other && event.damage > 0) {
      const q = clamp(after / 450)
      dx -= toward * p.s * 0.16 * Math.sin(q * Math.PI) * (ult ? 1.6 : 1)
      if (!calm) dx += Math.sin(at / 16) * p.s * 0.03 * (1 - q)
      tilt = -toward * 0.13 * Math.sin(q * Math.PI)
      white = after < 90 ? 0.9 : after < 260 && Math.floor(after / 45) % 2 ? 0.6 : 0
      if (after < (drawn ? 700 : 520)) pose = 'hurt'
      n = step(after, 70, 240, 440)
      if (drawn) tilt *= 0.4 // 圖裡已經往後倒了
    }
    if (f.hp <= 0 && event?.type === 'end') {
      const q = clamp(at / 600)
      pose = 'down'
      n = step(at, 170, 360, 560)
      if (!drawn) dy = -Math.sin(q * Math.PI) * p.s * 0.1
      fade = 1 - (drawn ? 0.15 : 0.35) * q
    } else if (f.hp <= 0 && (!event || event.type === 'swap' || event.who !== who && event.type !== 'move')) { pose = 'down'; n = 3; fade = drawn ? 0.85 : 0.65 } else if (scene.over && f.hp > 0 && (!event || event.type === 'end')) {
      pose = 'win'
      if (!calm) dy = -Math.abs(Math.sin(ms / 210)) * p.s * 0.1
    }
    if (event?.type === 'swap' && event.who === who) {
      // 舊的退到畫面外，新的跳進來。
      const q = at < time.hit ? (at / time.hit) ** 2 : 1 - out(clamp(after / 360))
      dx = -toward * w * 0.55 * q
      if (at >= time.hit && !calm) dy = -Math.sin(clamp(after / 360) * Math.PI) * p.s * 0.22
    }
    if (f.focus > 0 && !calm) pixels((l) => {
      for (let i = 0; i < 10; i++) {
        const q = (rnd(i, 1) + ms / 900) % 1
        dot(l, p.x + dx + (rnd(i, 2) - 0.5) * p.s * 0.8, p.foot + dy - q * p.s * 0.95, p.s * 0.06 * (1 - q), COLORS.FIRE[1 + (i % 2)], 1)
      }
    })
    // 和場地畫在同樣大小的格子上，移動也是一格一格的。
    pixels((l) => {
      l.translate(Math.round((p.x + dx) / c) * c, Math.round((p.foot + dy) / c) * c)
      l.rotate(tilt)
      // 圖都朝左，我方翻過來朝右。
      l.scale(who === 'me' ? -1 : 1, 1)
      l.scale(2 - sy, sy)
      const at = [-p.s / 2, -Math.round((p.s * FOOT) / c) * c, p.s, p.s]
      stamp(l, f.pet, frameOf(f.pet, pose, n), size[who], at, fade, white)
    }, false)
    const mid = { x: p.x + dx, y: p.y + dy }
    if (f.guard || f.bubble) pixels((g) => {
      const tones = f.bubble ? COLORS.WATER : COLORS.EARTH
      const r = p.s * 0.52
      g.globalAlpha = 0.16
      g.fillStyle = tones[1]
      g.beginPath()
      if (f.bubble) g.arc(mid.x, mid.y, r, 0, TAU)
      else poly(mid.x, mid.y, r, 6, Math.PI / 6).forEach(([x, y], i) => (i ? g.lineTo(x, y) : g.moveTo(x, y)))
      g.closePath()
      g.fill()
      g.globalAlpha = 0.65 + (calm ? 0 : 0.25 * Math.sin(ms / 300))
      g.strokeStyle = tones[0]
      g.lineWidth = 2.5
      g.stroke()
    })
    if (f.numb > 0) pixels((g) => { for (let i = 0; i < 4; i++) {
      const k = Math.floor(ms / 130) + i * 7
      if (!calm && rnd(k, 3) < 0.45) continue
      const x = mid.x + (rnd(k, 1) - 0.5) * p.s * 0.8
      const y = mid.y + (rnd(k, 2) - 0.5) * p.s * 0.8
      line(g, [[x, y], [x + p.s * 0.05, y + p.s * 0.05], [x, y + p.s * 0.08], [x + p.s * 0.06, y + p.s * 0.14]], 2.5, COLORS.BOLT[1], 0.95)
    } })
  }

  if (event?.type === 'move') {
    const f = FIGHTERS[scene[event.who].pet]
    const from = spot[event.who]
    const to = spot[other]
    const start = ult ? CUT + 200 : 160
    const u = clamp(after / (time.end - time.hit))
    if (attack) {
      const kind = event.move === 1 || ult ? f.element : 'NONE'
      if (ult && !calm) { g.globalAlpha = 0.5 * clamp((at - CUT) / 200) * clamp(1 - after / 500); g.fillStyle = '#05040F'; g.fillRect(-40, -40, w + 80, h + 80) }
      pixels((q) => {
        FX[kind](q, COLORS[kind], from, to, to.s * (event.ult === FINAL ? 2.3 : ult ? 1.7 : 1), clamp((at - start) / (time.hit - start)), u, ult ? 2 : 1)
        if (hit && event.match > 1) for (let i = 0; i < 16; i++) { const a = (i / 16) * TAU; const r = to.s * (0.5 + 0.7 * out(u)); line(q, [[to.x + Math.cos(a) * r, to.y + Math.sin(a) * r], [to.x + Math.cos(a) * r * 1.25, to.y + Math.sin(a) * r * 1.25]], 3, '#FFFFFF', 1 - u) }
      })
      if (hit && after < 130 && !calm) { g.globalAlpha = (ult ? 0.85 : event.move === 1 ? 0.35 : 0.15) * (1 - after / 130); g.fillStyle = '#fff'; g.fillRect(-40, -40, w + 80, h + 80) }
    }
    if (event.move === 2) pixels((q) => helpFx(q, f.trait, from, from.s, clamp((at - 120) / (time.end - 320))))
  }
  if (event?.type === 'item') pixels((q) => helpFx(q, event.item, spot.me, spot.me.s, clamp(at / 800)))
  if (event && at >= time.hit) number(g, event, spot, other, after)
  g.restore()
  if (ult && at < CUT + 120 && !calm) cutIn(g, w, h, at, c, scene[event.who].pet, event)
  g.globalAlpha = 1
}

function text(g, words, x, y, size, color, alpha, edge = '#120D26') {
  g.globalAlpha = clamp(alpha)
  g.font = `${Math.round(size / 6) * 6}px "Fusion Pixel", system-ui, "PingFang TC", "Noto Sans TC", sans-serif`
  g.textAlign = 'center'
  g.textBaseline = 'middle'
  g.lineJoin = 'round'
  g.lineWidth = size * 0.22
  g.strokeStyle = edge
  g.strokeText(words, x, y)
  g.fillStyle = color
  g.fillText(words, x, y)
}
/** 跳出來的數字：傷害、回復、擋下。 */
function number(g, event, spot, other, after) {
  const q = clamp(after / 680)
  const pop = q < 0.18 ? mix(0.4, 1.25, q / 0.18) : q < 0.3 ? mix(1.25, 1, (q - 0.18) / 0.12) : 1
  const alpha = q < 0.75 ? 1 : 1 - (q - 0.75) / 0.25
  const show = (p, words, color, size, up = 0) => text(g, words, p.x, p.y - p.s * (0.16 * out(q) - 0.02) - up, size * pop, color, alpha)
  if (event.heal > 0) show(spot[event.who], `+${event.heal}`, '#8DF08A', 30)
  if (event.blocked) show(spot[other], '擋下了', '#9BE3FF', 26)
  else if (event.damage > 0) {
    show(spot[other], String(event.damage), event.crit ? '#FFD83D' : '#FFFFFF', event.move === 3 ? 52 : event.crit ? 42 : 34)
    const words = event.crit ? '會心一擊' : event.match > 1 ? '效果絕佳' : event.match < 1 ? '效果不好' : null
    if (words) show(spot[other], words, event.match < 1 && !event.crit ? '#B9B4D0' : '#FFD83D', 19, event.move === 3 ? 44 : 34)
  }
}
/** 絕招特寫：斜斜的色帶、速度線、角色滑進來。 */
function cutIn(g, w, h, at, size, pet, { who, ult, name }) {
  // 必殺技是金色的。
  const c = ult === FINAL ? ['#FFFFFF', '#FFC81E', '#D86A00'] : COLORS[FIGHTERS[pet].element]
  const open = out(clamp(at / 180)) * (1 - clamp((at - 900) / 200) ** 2)
  if (open <= 0) return
  g.save()
  g.globalAlpha = 0.72 * open
  g.fillStyle = '#05040F'
  g.fillRect(0, 0, w, h)
  const dir = who === 'me' ? 1 : -1
  const mid = h * 0.48
  const tall = h * 0.25 * open
  const lean = h * 0.09 * dir
  // 色帶一直條一直條往下錯開，看起來就是階梯狀的斜邊。
  const l = low(1, w, h, size)
  const q = l.g
  const { width: cols } = l.canvas
  for (let x = 0; x < cols; x++) {
    const t = (x - MARGIN) / (cols - MARGIN * 2)
    const top = Math.round((mid - tall + lean * (1 - 2 * t)) / size) + MARGIN
    const long = Math.round((tall * 2) / size)
    const deep = dir > 0 ? t : 1 - t
    q.fillStyle = c[0]
    q.fillRect(x, top - 2, 1, long + 4)
    for (let y = 0; y < long; y++) {
      // 深色到亮色用網點過渡。
      q.fillStyle = deep > 0.25 + 0.6 * BAYER[y % 4][x % 4] ? c[1] : c[2]
      q.fillRect(x, top + y, 1, 1)
    }
  }
  q.globalCompositeOperation = 'source-atop'
  q.fillStyle = c[0]
  for (let i = 0; i < 22; i++) {
    const y = Math.round((mid - tall * 1.3 + rnd(i, 1) * tall * 2.6) / size) + MARGIN
    const x = ((rnd(i, 2) + (at / 260) * (0.6 + rnd(i, 3))) % 1.6 - 0.3) * cols
    q.globalAlpha = 0.7
    q.fillRect(Math.round(dir > 0 ? cols - x : x), y, Math.round(cols * (0.12 + 0.25 * rnd(i, 4))), i % 3 ? 1 : 2)
  }
  blow(g, l, size)
  const s = SIZES.cut[1] * size
  const slide = at < 220 ? mix(0.9, 0, out(at / 220)) : at < 820 ? -0.05 * ((at - 220) / 600) : -0.05 - 1.2 * ((at - 820) / 200) ** 2
  g.save()
  g.translate(Math.round((w * (dir > 0 ? 0.27 : 0.73) - dir * slide * w) / size) * size, Math.round((mid + s * 0.1) / size) * size)
  g.scale(-dir, 1)
  g.imageSmoothingEnabled = false
  stamp(g, pet, frameOf(pet, 'cast', at < 320 ? 1 : 2), 'cut', [-s / 2, -s / 2, s, s], 1, 0)
  g.restore()
  const t = out(clamp((at - 120) / 200))
  text(g, name, w * (dir > 0 ? 0.68 : 0.32) + dir * (1 - t) * w * 0.6, mid + tall * 0.3, Math.min(w * 0.44 / name.length * 1.12, 46), '#FFFFFF', t, '#1A1030')
  g.restore()
}

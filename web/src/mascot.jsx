// 寵物動畫。原圖與補間圖沿用 Android 版 core/mascot 的素材，播放規則和 MascotClip.kt、PixelArt.kt 一致。
import { useEffect, useRef } from 'preact/hooks'
import { MASCOTS } from './domain.js'

const CLIPS = {
  WAVE: [['wave_0', 1100], ['wave_1', 170], ['wave_2', 230], ['wave_3', 230], ['wave_2', 230], ['wave_3', 230], ['wave_1', 170]],
  MEAL: [['meal_0', 580], ['meal_1', 290], ['meal_2', 390], ['meal_3', 650]],
  WATER: [['water_0', 600], ['water_1', 310], ['water_2', 750], ['water_3', 750]],
  WALK: [['walk_0', 205], ['walk_1', 205], ['walk_2', 205], ['walk_3', 205]],
  SLEEP: [['sleep_0', 1100], ['sleep_1', 690], ['sleep_2', 680], ['sleep_3', 970], ['sleep_2', 650], ['sleep_1', 620]],
  CHEER: [['wave_0', 740], ['laugh', 230], ['cheer', 500], ['laugh', 200], ['cheer', 600], ['laugh', 300]],
  FRUIT: [['wave_0', 530], ['surprise', 330], ['apple', 980], ['laugh', 320], ['apple', 1100]],
}
const TWEENS = 7
const MOVE_MS = 280
// 建置時檢查過的補間圖清單，例如 "wave_0-wave_1"。
const PAIRS = new Set(__TWEEN_PAIRS__)

export const poseUrl = (mascot, pose) => `mascot/${mascot.toLowerCase()}/${pose}.webp`

function timeline(mascot, action) {
  const keys = CLIPS[action]
  return keys.flatMap(([pose, ms], i) => {
    const next = keys[(i + 1) % keys.length][0]
    const forward = PAIRS.has(`${pose}-${next}`)
    if (!forward && !PAIRS.has(`${next}-${pose}`)) return [[poseUrl(mascot, pose), ms]]
    const move = Math.min(ms, MOVE_MS)
    const step = move / (TWEENS + 1)
    const tweens = Array.from({ length: TWEENS }, (_, k) =>
      [poseUrl(mascot, forward ? `${pose}-${next}-${k + 1}` : `${next}-${pose}-${TWEENS - k}`), step])
    return [[poseUrl(mascot, pose), ms - move + step], ...tweens]
  })
}

function load(url) {
  return new Promise((resolve, reject) => {
    const img = new Image()
    img.onload = () => resolve(img)
    img.onerror = reject
    img.src = url
  })
}

const SOURCE = 384
const CELL = 6
const SMOOTH = 280
const canvasOf = (size) => Object.assign(document.createElement('canvas'), { width: size, height: size })

/** 每 6×6 平均成一個方塊、減少顏色、外圍描深色。[previous] 讓沒在動的方塊不閃。 */
function pixelate(img, previous) {
  const big = canvasOf(SOURCE)
  const g = big.getContext('2d', { willReadFrequently: true })
  g.drawImage(img, 0, 0, SOURCE, SOURCE)
  const src = g.getImageData(0, 0, SOURCE, SOURCE).data
  const n = SOURCE / CELL
  const small = new Uint8ClampedArray(n * n * 4)
  for (let i = 0; i < n * n; i++) {
    let a = 0, r = 0, gr = 0, b = 0
    const x0 = (i % n) * CELL
    const y0 = Math.floor(i / n) * CELL
    for (let y = y0; y < y0 + CELL; y++) {
      for (let x = x0; x < x0 + CELL; x++) {
        const p = (y * SOURCE + x) * 4
        const alpha = src[p + 3]
        a += alpha; r += src[p] * alpha; gr += src[p + 1] * alpha; b += src[p + 2] * alpha
      }
    }
    const c = a ? [r / a, gr / a, b / a, a / (CELL * CELL)] : [0, 0, 0, 0]
    const old = previous?.subarray(i * 4, i * 4 + 4)
    small.set(old && c.every((v, k) => Math.abs(v - old[k]) < 14) ? old : c, i * 4)
  }
  const out = canvasOf(n)
  const image = new ImageData(n, n)
  const solid = (x, y) => x >= 0 && y >= 0 && x < n && y < n && small[(y * n + x) * 4 + 3] >= 128
  for (let y = 0; y < n; y++) {
    for (let x = 0; x < n; x++) {
      const p = (y * n + x) * 4
      if (solid(x, y)) image.data.set([...fewerColors(small[p], small[p + 1], small[p + 2]), 255], p)
      else if (solid(x + 1, y) || solid(x - 1, y) || solid(x, y + 1) || solid(x, y - 1)) image.data.set([0x24, 0x1a, 0x14, 255], p)
    }
  }
  out.getContext('2d').putImageData(image, 0, 0)
  return [out, small]
}
function fewerColors(r, g, b) {
  const max = Math.max(r, g, b)
  const d = max - Math.min(r, g, b)
  let h = d === 0 ? 0 : max === r ? ((g - b) / d) % 6 : max === g ? (b - r) / d + 2 : (r - g) / d + 4
  h = (Math.round((((h * 60) + 360) % 360) / 12) * 12) % 360
  const s = Math.round(Math.min(1, (max ? d / max : 0) * 1.1) * 5) / 5
  const v = Math.round(Math.min(1, Math.max(0, (max / 255 - 0.5) * 1.25 + 0.52)) * 6) / 6
  const f = (n) => { const k = (n + h / 60) % 6; return Math.round(255 * (v - v * s * Math.max(0, Math.min(k, 4 - k, 1)))) }
  return [f(5), f(3), f(1)]
}

const clips = new Map()
/** 準備好一段動畫的所有畫格；留最近用過的 3 段，免得 iPhone 記憶體不夠。 */
function clip(mascot, action, pixel) {
  const key = `${mascot}/${action}/${pixel}`
  const cached = clips.get(key)
  if (cached) { clips.delete(key); clips.set(key, cached); return cached }
  const made = (async () => {
    const steps = timeline(mascot, action)
    const urls = [...new Set(steps.map(([u]) => u))]
    const images = new Map(await Promise.all(urls.map(async (u) => [u, await load(u)])))
    const drawn = new Map()
    let previous = null
    let worked = performance.now()
    for (const url of urls) {
      if (pixel) {
        const [canvas, small] = pixelate(images.get(url), previous)
        previous = small
        drawn.set(url, canvas)
      } else {
        const c = canvasOf(SMOOTH)
        c.getContext('2d').drawImage(images.get(url), 0, 0, SMOOTH, SMOOTH)
        drawn.set(url, c)
      }
      // 分段做，不要卡住畫面。
      if (performance.now() - worked > 10) { await new Promise((r) => setTimeout(r)); worked = performance.now() }
    }
    return steps.map(([u, ms]) => [drawn.get(u), ms])
  })()
  clips.set(key, made)
  made.catch(() => clips.delete(key))
  if (clips.size > 3) clips.delete(clips.keys().next().value)
  return made
}

export function Mascot({ mascot, action = 'WAVE', pixel = false, size = 128 }) {
  const ref = useRef()
  useEffect(() => {
    const canvas = ref.current
    const g = canvas.getContext('2d')
    let raf = 0
    let alive = true
    const draw = (frame) => { g.clearRect(0, 0, canvas.width, canvas.height); g.drawImage(frame, 0, 0, canvas.width, canvas.height) }
    clip(mascot, action, pixel).then((frames) => {
      if (!alive) return
      draw(frames[0][0])
      if (matchMedia('(prefers-reduced-motion: reduce)').matches) return
      let i = 0
      let until = performance.now() + frames[0][1]
      const tick = (now) => {
        if (now - until > 500) until = now
        const before = i
        while (now >= until) { i = (i + 1) % frames.length; until += frames[i][1] }
        if (i !== before) draw(frames[i][0])
        raf = requestAnimationFrame(tick)
      }
      raf = requestAnimationFrame(tick)
    }, () => {})
    return () => { alive = false; cancelAnimationFrame(raf) }
  }, [mascot, action, pixel])
  const inner = pixel ? SOURCE / CELL : SMOOTH
  return <canvas ref={ref} width={inner} height={inner} class={pixel ? 'mascot pixel' : 'mascot'} style={{ width: `${size}px`, height: `${size}px` }} role="img" aria-label={MASCOTS[mascot]} />
}
export const MascotHead = ({ mascot, size = 48 }) =>
  <img src={poseUrl(mascot, 'wave_0')} width={size} height={size} alt={MASCOTS[mascot]} loading="lazy" />

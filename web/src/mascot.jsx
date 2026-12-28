// 寵物動畫。圖沿用 Android 版 core/mascot 的素材，播放規則和 MascotClip.kt、PixelArt.kt 一致。
import { useEffect, useRef } from 'preact/hooks'
import { lookName, SCARVES } from './domain.js'

const CLIPS = {
  WAVE: [['wave_0', 1100], ['wave_1', 170], ['wave_2', 230], ['wave_3', 230], ['wave_2', 230], ['wave_3', 230], ['wave_1', 170]],
  MEAL: [['meal_0', 580], ['meal_1', 290], ['meal_2', 390], ['meal_3', 650]],
  WATER: [['water_0', 600], ['water_1', 310], ['water_2', 750], ['water_3', 750]],
  WALK: [['walk_0', 205], ['walk_1', 205], ['walk_2', 205], ['walk_3', 205]],
  SLEEP: [['sleep_0', 1100], ['sleep_1', 690], ['sleep_2', 680], ['sleep_3', 970], ['sleep_2', 650], ['sleep_1', 620]],
  CHEER: [['wave_0', 740], ['laugh', 230], ['cheer', 500], ['laugh', 200], ['cheer', 600], ['laugh', 300]],
  FRUIT: [['wave_0', 530], ['surprise', 330], ['apple', 980], ['laugh', 320], ['apple', 1100]],
  REWARD: [['wave_0', 550], ['surprise', 320], ['cheer', 540], ['crown', 1600]],
}
/** 糯糯和企企每個動作都是自己的四張。 */
const four = (pose, ...ms) => ms.map((t, i) => [`${pose}_${i}`, t])
const OWN = {
  WAVE: four('wave', 750, 200, 360, 290), MEAL: four('meal', 450, 265, 400, 660), WATER: four('water', 490, 280, 620, 540),
  WALK: four('walk', 230, 205, 230, 205), SLEEP: four('sleep', 870, 690, 720, 910), CHEER: four('cheer', 530, 200, 560, 450),
}
const OWN_CLIPS = {
  MOCHI: { ...OWN, FRUIT: four('fruit', 270, 300, 890, 340), REWARD: four('reward', 450, 300, 760, 600) },
  PENGUIN: { ...OWN, FRUIT: [['other_0', 270], ['other_1', 300], ['other_2', 890], ['other_1', 340]], REWARD: [['other_0', 450], ['cheer_1', 300], ['cheer_2', 760], ['other_3', 600]] },
}
const stepsOf = (mascot, action) => (OWN_CLIPS[mascot] ?? CLIPS)[action]

// 帽子位置 [x, y, 帽口半徑, 角度, 朝側面]；戴皇冠的畫格沒有，就不另外戴帽子。
const HAT_ANCHORS = __HAT_ANCHORS__

export const eggUrl = (name) => `mascot/egg/${name}.webp`
// 糯糯和企企沒有其他角色的單張表情，貼圖用動作裡最像的那一張。
const OWN_POSE = { MOCHI: { cheer: 'cheer_2', apple: 'fruit_2' }, PENGUIN: { cheer: 'cheer_2', apple: 'other_2' } }
/** [mascot] 可以是角色或異色。 */
export const poseUrl = (mascot, pose) => `mascot/${mascot.toLowerCase()}/${OWN_POSE[mascot]?.[pose] ?? pose}.webp`

function timeline(mascot, action, look) {
  const anchors = HAT_ANCHORS[mascot.toLowerCase()]
  return stepsOf(mascot, action).map(([pose, ms]) => [poseUrl(look, pose), ms, anchors[pose]])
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

/** 每 6×6 平均成一個方塊、減少顏色、外圍描深色。 */
function pixelate(img) {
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
    small.set(c, i * 4)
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
  return out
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

// ---- 裝扮，畫法和 Android 版的 DressUp.kt 一致 ----
const DROP = 12
const ART_UNITS = 3.6
const HAT_BASE = 0.78
const PROP_BASE = 0.94
const SINK = 0.24
/** 帽子的圖名、大小、離頭頂的距離（以帽口半徑為單位）與傾斜。 */
const HAT_STYLES = {
  FLOWER: { art: 'flower', scale: 0.62, right: 0.85, down: -0.02, tilt: 14 }, STRAW: { art: 'straw' }, BEANIE: { art: 'beanie' }, CHEF: { art: 'chef', scale: 0.9 },
  PARTY: { art: 'party' }, BERET: { art: 'beret' }, GRADUATION: { art: 'grad' }, HALO: { art: 'halo', shadow: false }, HORNS: { art: 'horns' },
}
const PROP_STYLES = {
  BALL: { size: 150 }, PLANT: { size: 160 }, BASKET: { size: 140 },
  // 線的尾端藏在身後，看起來像夥伴牽著。
  BALLOON: { size: 190, x: 112, y: 274, tilt: -15, behind: true },
}
export const hatUrl = (hat, side = false) => `mascot/outfit/hat_${HAT_STYLES[hat].art}${side ? '_side' : ''}.webp`
export const propUrl = (prop) => `mascot/outfit/prop_${prop.toLowerCase()}.webp`
const isPlain = (o) => !o || (o.hat === 'NONE' && o.scarf === 'GREEN' && o.prop === 'NONE')

const ramp = (v, from, to) => { const t = Math.min(1, Math.max(0, (v - from) / (to - from))); return t * t * (3 - 2 * t) }
/** 依「像不像綠領巾」的程度混入新顏色，邊緣和陰影才會平順。 */
function dyeScarf(px, [, , hue, saturation, brightness]) {
  const tone = (n) => { const k = (n + hue / 60) % 6; return 1 - saturation * Math.max(0, Math.min(k, 4 - k, 1)) }
  const tint = [tone(5), tone(3), tone(1)]
  for (let i = 0; i < px.length; i += 4) {
    const r = px[i], g = px[i + 1], b = px[i + 2]
    if (g - r <= -16 || g <= 45 || g >= 226 || (g - b) * 10 <= g) continue
    const weight = ramp(g - r, -16, -6) * ramp((g - b) / g, 0.1, 0.17) * ramp(g, 45, 75) * (1 - ramp(g, 208, 226))
    const light = Math.min(255, Math.max(r, g) * brightness)
    for (let c = 0; c < 3; c++) px[i + c] += (light * tint[c] - px[i + c]) * weight
  }
}
async function wardrobe({ hat, scarf, prop }) {
  const [front, side, thing] = await Promise.all([hat !== 'NONE' && load(hatUrl(hat)), hat !== 'NONE' && load(hatUrl(hat, true)), prop !== 'NONE' && load(propUrl(prop))])
  return { front, side, thing, hat: HAT_STYLES[hat], prop: PROP_STYLES[prop], scarf: scarf === 'GREEN' ? null : SCARVES[scarf] }
}
/** 把圖縮放到寬 [size]，讓圖裡 (0.5, base) 那一點落在 (x, y)，再繞著它轉。 */
function drawArt(g, img, base, size, x, y, angle) {
  g.save()
  g.translate(x, y)
  g.rotate((angle * Math.PI) / 180)
  const height = (size * img.height) / img.width
  g.drawImage(img, -size / 2, -height * base, size, height)
  g.restore()
}
/** 畫上帽子、領巾顏色與道具。[lying] 是趴著睡覺，道具放到身後才不會擋住臉。 */
function dress(img, anchor, w, lying) {
  const body = canvasOf(SOURCE)
  const b = body.getContext('2d', { willReadFrequently: true })
  b.drawImage(img, 0, 0, SOURCE, SOURCE)
  if (w.scarf) { const data = b.getImageData(0, 0, SOURCE, SOURCE); dyeScarf(data.data, w.scarf); b.putImageData(data, 0, 0) }
  let place = null
  if (w.hat && anchor) {
    const [ax, ay, radius, angle, side] = anchor
    const { scale = 1, right = 0, down = 0, tilt = 0, shadow = true } = w.hat
    const turn = (angle * Math.PI) / 180
    const dx = right * radius
    const dy = (SINK + down) * radius
    const x = ax + dx * Math.cos(turn) - dy * Math.sin(turn)
    const y = ay + dx * Math.sin(turn) + dy * Math.cos(turn)
    place = [side ? w.side : w.front, HAT_BASE, radius * scale * ART_UNITS, x, y + DROP, angle + tilt]
    if (shadow) {
      // 帽子壓在毛上的淡淡陰影，只畫在角色身上。Safari 的畫布沒有模糊，用漸層代替。
      const r = radius * scale
      b.save()
      b.globalCompositeOperation = 'source-atop'
      b.translate(x, y)
      b.rotate(turn)
      b.translate(0, r * 0.11)
      b.scale(1, (r * 0.31 + 10) / (r * 1.08 + 10))
      const fade = b.createRadialGradient(0, 0, r * 0.75, 0, 0, r * 1.08 + 10)
      fade.addColorStop(0, 'rgba(40,20,10,.35)')
      fade.addColorStop(1, 'rgba(40,20,10,0)')
      b.fillStyle = fade
      b.fillRect(-r * 2, -r * 2, r * 4, r * 4)
      b.restore()
    }
  }
  const out = canvasOf(SOURCE)
  const g = out.getContext('2d')
  const prop = () => { const { size, x = 66, y = 362, tilt = 0 } = w.prop; drawArt(g, w.thing, PROP_BASE, size, x, y, tilt) }
  const behind = w.prop?.behind || lying
  if (w.prop && behind) prop()
  g.drawImage(body, 0, DROP)
  if (place) drawArt(g, ...place)
  if (w.prop && !behind) prop()
  return out
}

const clips = new Map()
/** 準備好一段動畫的所有畫格；留最近用過的 3 段，免得 iPhone 記憶體不夠。 */
function clip(mascot, action, pixel, outfit) {
  const look = outfit?.look ?? mascot
  const plain = isPlain(outfit)
  const key = `${look}/${action}/${pixel}/${plain ? '' : [outfit.hat, outfit.scarf, outfit.prop]}`
  const cached = clips.get(key)
  if (cached) { clips.delete(key); clips.set(key, cached); return cached }
  const made = (async () => {
    const steps = timeline(mascot, action, look)
    const urls = [...new Set(steps.map(([u]) => u))]
    const images = new Map(await Promise.all(urls.map(async (u) => [u, await load(u)])))
    const clothes = plain ? null : await wardrobe(outfit)
    const anchors = new Map(steps.map(([u, , a]) => [u, a]))
    const drawn = new Map()
    let worked = performance.now()
    for (const url of urls) {
      const image = clothes ? dress(images.get(url), anchors.get(url), clothes, action === 'SLEEP') : images.get(url)
      if (pixel) {
        drawn.set(url, pixelate(image))
      } else {
        const c = canvasOf(SMOOTH)
        c.getContext('2d').drawImage(image, 0, 0, SMOOTH, SMOOTH)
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

export function Mascot({ mascot, action = 'WAVE', pixel = false, size = 128, outfit = null }) {
  const ref = useRef()
  useEffect(() => {
    const canvas = ref.current
    const g = canvas.getContext('2d')
    let raf = 0
    let alive = true
    const draw = (frame) => { g.clearRect(0, 0, canvas.width, canvas.height); g.drawImage(frame, 0, 0, canvas.width, canvas.height) }
    clip(mascot, action, pixel, outfit).then((frames) => {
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
  }, [mascot, action, pixel, outfit?.look, outfit?.hat, outfit?.scarf, outfit?.prop])
  const inner = pixel ? SOURCE / CELL : SMOOTH
  return <canvas ref={ref} width={inner} height={inner} class={pixel ? 'mascot pixel' : 'mascot'} style={{ width: `${size}px`, height: `${size}px` }} role="img" aria-label={lookName(outfit?.look ?? mascot)} />
}
export const MascotHead = ({ mascot, size = 48 }) =>
  <img src={poseUrl(mascot, 'wave_0')} width={size} height={size} alt={lookName(mascot)} loading="lazy" />

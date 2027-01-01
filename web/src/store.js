// 使用者的紀錄只存在這支手機的瀏覽器裡（localStorage），體重與熱量不會上傳。
import { useEffect, useState } from 'preact/hooks'
import { ACTIVITY, clock, GOALS, MASCOTS, MEALS } from './domain.js'
import { validFasting } from './fasting.js'
import { validRewards } from './rewards.js'

const PREFIX = 'fitbite.'
const DEFAULTS = {
  profile: null,
  diet: { type: 'ANY', avoid: [], dislikes: [] },
  diary: [],
  water: {},
  weights: {},
  foods: [],
  templates: [],
  plan: [],
  shopping: [],
  pantry: [],
  // sent、friends 給徽章用；sentDay、now 給今天的小任務用。
  social: { sent: 0, friends: 0, sentDay: null, now: 0 },
  goalWeight: null,
  metrics: {},
  routine: { startHour: 0, trips: [] },
  quests: [],
  // 斷食時間：問題的答案、{ hours, open }、先不斷食到什麼時候（毫秒）。規則在 fasting.js。
  fasting: { answers: null, plan: null, rest: null },
  // 點數、道具與對戰進度，規則在 rewards.js；null 是還沒開始用。
  rewards: null,
  // 上次讀到的官方活動 { at, events }，規則在 events.js。
  events: { at: 0, events: [] },
  advice: {},
  // hatched：以前記第一顆蛋孵了沒，現在記在 rewards；fighter：對戰派誰上場，沒選就是現在的夥伴；coats：換上哪些異色。
  pet: { mascot: 'KAKA', pixel: true, days: [], outfit: null, hidden: false, hatched: false, fighter: null, coats: [] },
  settings: { theme: 'auto', style: 'BENTO', installSeen: false, budget: null },
}
export const BACKUP_KEYS = Object.keys(DEFAULTS).filter((k) => k !== 'events')

const cache = {}
const listeners = new Set()

function read(key) {
  try {
    const text = localStorage.getItem(PREFIX + key)
    return text == null ? DEFAULTS[key] : JSON.parse(text)
  } catch {
    return DEFAULTS[key]
  }
}
export const get = (key) => (key in cache ? cache[key] : (cache[key] = read(key)))

/** [value] 可以是新值，或 (舊值) => 新值。存不進去（空間滿了）時丟出錯誤，不假裝成功。 */
export function set(key, value) {
  // 先重讀，別的分頁剛寫的才不會被蓋掉。
  const next = typeof value === 'function' ? value(read(key)) : value
  localStorage.setItem(PREFIX + key, JSON.stringify(next))
  cache[key] = next
  listeners.forEach((f) => f())
}
export function subscribe(f) { listeners.add(f); return () => listeners.delete(f) }

// 作息要最先套用，後面重畫時「今天」才會是對的。
const applyRoutine = () => { Object.assign(clock, get('routine')) }
applyRoutine()
subscribe(applyRoutine)

/** 畫面用：任何資料變動就重畫。 */
export function useStore() {
  const [, tick] = useState(0)
  useEffect(() => subscribe(() => tick((n) => n + 1)), [])
  return get
}
window.addEventListener('storage', (e) => {
  if (!e.key?.startsWith(PREFIX)) return
  delete cache[e.key.slice(PREFIX.length)]
  listeners.forEach((f) => f())
})

// ---- 本機的小標記（不進備份） ----
export const flag = {
  get: (key) => { try { return JSON.parse(localStorage.getItem(`${PREFIX}flag.${key}`)) } catch { return null } },
  set: (key, value) => (value == null ? localStorage.removeItem(`${PREFIX}flag.${key}`) : localStorage.setItem(`${PREFIX}flag.${key}`, JSON.stringify(value))),
}

// ---- 備份 ----
export const exportBackup = () =>
  JSON.stringify({ app: 'fitbite-web', version: 1, savedAt: new Date().toISOString(), data: Object.fromEntries(BACKUP_KEYS.map((k) => [k, get(k)])) })

const isObject = (v) => v && typeof v === 'object' && !Array.isArray(v)
const oneOf = (all, key) => Object.hasOwn(all, key)
const finite = (v) => typeof v === 'number' && Number.isFinite(v)
/** 檢查備份檔內容，格式不對就整份不還原。 */
export function parseBackup(text) {
  let file
  try { file = JSON.parse(text) } catch { throw new Error('這個檔案不是 FitBite 網頁版的備份') }
  if (file?.app !== 'fitbite-web' || !isObject(file.data)) throw new Error('這個檔案不是 FitBite 網頁版的備份')
  const d = file.data
  const ok = (d.profile === null || (isObject(d.profile) && finite(d.profile.weightKg) && finite(d.profile.heightCm) && finite(d.profile.birthYear)
    && oneOf(ACTIVITY, d.profile.activity) && oneOf(GOALS, d.profile.goal)))
    && Array.isArray(d.diary) && d.diary.every((e) => finite(e?.day) && finite(e.kcal) && typeof e.name === 'string' && oneOf(MEALS, e.meal)
      && [e.grams, e.protein, e.carb, e.fat].every((v) => v == null || finite(v)))
    && Array.isArray(d.foods) && d.foods.every((f) => finite(f?.kcal) && typeof f.name === 'string' && typeof f.id === 'string')
    // 舊備份沒有常用組合、飲食計畫和互動次數。
    && (d.goalWeight == null || (finite(d.goalWeight.start) && finite(d.goalWeight.goal)))
    && (d.metrics === undefined || (isObject(d.metrics) && Object.values(d.metrics).every((m) => isObject(m) && Object.values(m).every(finite))))
    && (d.routine === undefined || (finite(d.routine?.startHour) && d.routine.startHour >= 0 && d.routine.startHour < 24 && Array.isArray(d.routine.trips) && d.routine.trips.every((t) => Array.isArray(t) && t.length === 2 && t.every(finite))))
    && (d.quests === undefined || (Array.isArray(d.quests) && d.quests.every(finite)))
    && (d.rewards == null || validRewards(d.rewards))
    && (d.fasting === undefined || validFasting(d.fasting))
    && (d.advice === undefined || isObject(d.advice))
    && (d.social === undefined || (finite(d.social?.sent) && finite(d.social.friends)))
    && [d.plan, d.shopping, d.pantry].every((l) => l === undefined || (Array.isArray(l) && l.every((i) => typeof i?.name === 'string')))
    && (d.plan ?? []).every((s) => finite(s.day) && finite(s.kcal))
    && (d.templates === undefined || (Array.isArray(d.templates) && d.templates.every((t) => typeof t?.name === 'string' && Array.isArray(t.items) && t.items.every((i) => finite(i?.kcal) && typeof i.name === 'string'))))
    && isObject(d.water) && Object.values(d.water).every(finite)
    && isObject(d.weights) && Object.values(d.weights).every(finite)
    && isObject(d.diet) && Array.isArray(d.diet.avoid) && Array.isArray(d.diet.dislikes)
    && isObject(d.pet) && oneOf(MASCOTS, d.pet.mascot) && Array.isArray(d.pet.days) && isObject(d.settings)
  if (!ok) throw new Error('備份檔的內容不完整，沒有還原')
  return d
}
export function restoreBackup(data) {
  const before = Object.fromEntries(BACKUP_KEYS.map((k) => [k, get(k)]))
  try {
    BACKUP_KEYS.forEach((k) => set(k, data[k] ?? DEFAULTS[k]))
  } catch (e) {
    BACKUP_KEYS.forEach((k) => set(k, before[k]))
    throw e
  }
}
export function eraseAll() {
  Object.keys(localStorage).filter((k) => k.startsWith(PREFIX)).forEach((k) => localStorage.removeItem(k))
  BACKUP_KEYS.forEach((k) => delete cache[k])
  listeners.forEach((f) => f())
}

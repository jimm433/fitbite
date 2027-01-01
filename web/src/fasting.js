// 斷食時間的推薦與倒數。規則和 Android 版的 Fasting.kt 一致：只有 12、14、16 小時，不統計時數、不比賽、不換點數。
import { epochDay, isRestricted, clock } from './domain.js'

export const DAY_MIN = 1440
export const HOURS = [12, 14, 16]
export const SHIFTS = { DAY: '固定作息', NIGHT: '上夜班', ROTATING: '輪班' }
export const BREAKFAST = { DAILY: ['每天都吃', '不吃早餐會沒精神'], SOMETIMES: ['有時候吃', '看時間或看心情'], NEVER: ['幾乎不吃', '常常中午才吃第一餐'] }
export const LATE = { RARELY: ['很少', '晚餐後通常就不吃了'], SOMETIMES: ['一週幾次', '嘴饞或晚睡的時候'], OFTEN: ['幾乎每天', '睡前習慣吃點東西'] }
export const EXPERIENCE = { NEW: ['沒試過', '從最輕鬆的開始'], TRIED: ['試過，不太習慣', '這次換短一點的'], USED: ['試過，覺得還可以', '大約 16 小時不吃也沒問題'] }
export const CONDITIONS = { PREGNANT: ['懷孕或哺乳中'], EATING_DISORDER: ['有過飲食失調', '例如厭食或暴食'], DIABETES: ['有糖尿病'], CHRONIC: ['腸胃、腎臟或心臟的疾病'], MEDICINE: ['固定在吃藥'] }
export const DEFAULT_ANSWERS = { wake: 420, sleep: 1380, shift: 'DAY', breakfast: 'DAILY', late: 'RARELY', experience: 'NEW', conditions: [] }
export const DAY_HOURS = { wake: 420, sleep: 1380 }
export const NIGHT_HOURS = { wake: 960, sleep: 480 }
const BLOCKS = {
  MINOR: '未滿 18 歲還在長大，三餐規律吃最好。',
  PREGNANT: '懷孕或哺乳時需要比較多營養，現在不適合斷食。',
  UNDERWEIGHT: '你現在的體重偏輕，先把每一餐吃夠比較重要。',
  EATING_DISORDER: '有過飲食失調的話，限制吃東西的時間可能讓情況變差。規律吃三餐比較安心，需要時可以找醫師或營養師聊聊。',
}

const mod = (a, n) => ((a % n) + n) % n
export const wrap = (m) => mod(m, DAY_MIN)
const half = (m) => Math.floor(m / 30) * 30
const two = (n) => String(n).padStart(2, '0')
export const hm = (m) => `${two(Math.floor(wrap(m) / 60))}:${two(wrap(m) % 60)}`
export const minuteOf = (at) => at.getHours() * 60 + at.getMinutes()
export const duration = (m) => (m < 60 ? `${m} 分鐘` : m % 60 ? `${Math.floor(m / 60)} 小時 ${m % 60} 分` : `${m / 60} 小時`)
const awakeOf = (a) => { const m = wrap(a.sleep - a.wake); return m >= 480 ? m : 960 }

/** 不建議斷食的原因；沒有就是 null。 */
export function blockOf(profile, conditions = [], year = new Date().getFullYear()) {
  const key = year - profile.birthYear < 18 ? 'MINOR'
    : isRestricted(profile, year) || conditions.includes('PREGNANT') ? 'PREGNANT'
      : conditions.includes('EATING_DISORDER') ? 'EATING_DISORDER'
        : profile.weightKg / (profile.heightCm / 100) ** 2 < 18.5 ? 'UNDERWEIGHT' : null
  return key && BLOCKS[key]
}

/** plan 是 { hours, open }；其他都算得出來。 */
export const eatMinutes = (p) => DAY_MIN - p.hours * 60
export const closeOf = (p) => wrap(p.open + eatMinutes(p))
export const planLabel = (p) => `${hm(p.open)}–${hm(closeOf(p))}`
export const isTwoMeals = (p) => p.hours >= 16
export function mealsOf(p) {
  const last = eatMinutes(p) - 90
  const list = isTwoMeals(p) ? [['LUNCH', 0], ['DINNER', last]] : [['BREAKFAST', 0], ['LUNCH', half(Math.trunc(last * 0.43))], ['DINNER', last]]
  return list.map(([meal, offset]) => ({ meal, offset, minute: wrap(p.open + offset) }))
}

/** 換時數時依作息重新排開始的時間，盡量在睡前 3 小時吃完。 */
export function openFor(hours, a) {
  const wanted = hours <= 12 ? 60 : hours >= 16 ? 300 : a.breakfast === 'DAILY' ? 120 : 180
  const latest = awakeOf(a) - 180 - (DAY_MIN - hours * 60)
  return wrap(half(a.wake + Math.min(wanted, Math.max(0, latest))))
}
export function regularMeals(a) {
  const dinner = Math.min(690, awakeOf(a) - 210)
  return [['BREAKFAST', 60], ['LUNCH', 60 + Math.trunc(((dinner - 60) * 43) / 100)], ['DINNER', dinner]].map(([meal, offset]) => ({ meal, minute: wrap(half(a.wake + offset)) }))
}

export function advise(a, profile, year = new Date().getFullYear()) {
  const block = blockOf(profile, a.conditions, year)
  if (block) return { plan: null, block, reasons: [block], askDoctor: false, maxHours: 0 }
  const askDoctor = a.conditions.length > 0
  const old = year - profile.birthYear >= 65
  const gaining = profile.goal === 'GAIN'
  const [hours, why] = askDoctor ? [12, '身體狀況要先顧好，所以用最短的 12 小時。']
    : old ? [12, '65 歲以上要留住肌肉，時間短一點、三餐都吃到比較好。']
      : gaining ? [12, '你的目標是增重，不吃的時間太長會吃不夠。']
        : a.shift === 'ROTATING' ? [12, '輪班的睡覺時間會變，短一點比較好調整。']
          : a.breakfast === 'NEVER' && a.experience === 'USED' && a.late !== 'OFTEN' ? [16, '你本來就不太吃早餐，也試過斷食，照平常的習慣就做得到。']
            : a.late !== 'RARELY' ? [14, '你會吃宵夜，先把宵夜停下來最有感。']
              : a.breakfast === 'NEVER' ? [14, '你本來就不太吃早餐，晚一點開始吃很順。']
                : [12, a.experience === 'USED' ? '你習慣吃早餐，這樣三餐都留得住。' : '先從最輕鬆的開始，三餐都吃得到。']
  const plan = { hours, open: openFor(hours, a) }
  const reasons = [why]
  const gap = wrap(a.sleep - closeOf(plan))
  if (gap >= 120 && gap <= 360) reasons.push(`最後一口離睡覺大約 ${duration(gap)}，肚子比較舒服。`)
  if (a.shift === 'NIGHT') reasons.push('時間是照你起床算的，不用硬配合白天的三餐。')
  return { plan, block: null, reasons, askDoctor, maxHours: askDoctor || old || gaining ? 12 : 16 }
}

/** 現在真的在用的時間。個人資料改了（懷孕、體重變輕）就先停下來。 */
export const activePlan = (saved, profile) => (saved.plan && profile && !blockOf(profile, saved.answers?.conditions) ? saved.plan : null)

/** 現在走到哪。[rest] 以前是「這次先不斷食」，單位是毫秒。 */
export function nowOf(plan, at, rest = null) {
  const start = new Date(at).setSeconds(0, 0)
  const passed = wrap(minuteOf(at) - plan.open)
  const eat = eatMinutes(plan)
  const after = (m) => new Date(start + m * 60_000)
  const nextOpen = after(DAY_MIN - passed)
  const one = (phase, left, fraction) => ({ plan, phase, left, until: after(left), fraction, nextOpen })
  if (rest && +at < rest && rest <= +nextOpen) return one('RESTING', Math.round((rest - start) / 60_000), 0)
  return passed < eat ? one('EATING', eat - passed, passed / eat) : one('FASTING', DAY_MIN - passed, (passed - eat) / (plan.hours * 60))
}

/** 「今天」還沒吃的正餐；null 表示照一般時間推薦。 */
export function fastingMeals(now, at, logged) {
  if (now.phase === 'RESTING') return null
  const meals = mealsOf(now.plan)
  const rest = meals.slice(meals.findLastIndex((m) => logged.has(m.meal)) + 1)
  const dayOf = (d) => epochDay(new Date(+d - clock.startHour * 3_600_000))
  if (now.phase === 'FASTING') return dayOf(now.nextOpen) === dayOf(at) ? rest.map((m) => m.meal) : []
  const passed = eatMinutes(now.plan) - now.left
  // 過了兩餐中間點，就換推薦下一餐。
  return rest.filter((m) => { const next = meals[meals.indexOf(m) + 1]; return !next || passed < Math.trunc((m.offset + next.offset) / 2) }).map((m) => m.meal)
}

const finite = (v) => Number.isFinite(v)
const minute = (v) => Number.isInteger(v) && v >= 0 && v < DAY_MIN
/** 備份檔裡的內容看得懂才還原。 */
export const validFasting = (f) => f && typeof f === 'object'
  && (f.plan == null || (HOURS.includes(f.plan.hours) && minute(f.plan.open)))
  && (f.rest == null || finite(f.rest))
  && (f.answers == null || (minute(f.answers.wake) && minute(f.answers.sleep) && Object.hasOwn(SHIFTS, f.answers.shift) && Object.hasOwn(BREAKFAST, f.answers.breakfast)
    && Object.hasOwn(LATE, f.answers.late) && Object.hasOwn(EXPERIENCE, f.answers.experience) && Array.isArray(f.answers.conditions) && f.answers.conditions.every((c) => Object.hasOwn(CONDITIONS, c))))

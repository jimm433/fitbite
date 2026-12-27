// 目標調整、吃太少提醒、目標體重、每日小任務與匯出。規則和 Android 版的 TargetAdjust、GoalWeight、DailyQuests、DiaryExport 一致。
import { byPortion, dailyTarget, dayToDate, effectiveGoal, isRestricted, MEALS, minimumKcal } from './domain.js'
import { METRICS } from './metrics.js'

const mean = (list) => list.reduce((s, v) => s + v, 0) / list.length
export const COOLDOWN = 7
const MAX_OFFSET = 300
const byDay = (diary) => {
  const days = new Map()
  for (const e of diary) { const d = days.get(e.day) ?? { kcal: 0, meals: new Set() }; d.kcal += e.kcal; d.meals.add(e.meal); days.set(e.day, d) }
  return days
}

/**
 * 每週目標調整：比較最近 7 天和前 7 天的平均體重。掉太快一定建議多吃；
 * 建議少吃要有足夠紀錄，而且真的照目標吃了還是沒變化。只是建議，要同意才會改。
 */
export function proposeTarget({ profile, weights, diary, today, last }) {
  if (isRestricted(profile) || (last != null && today - last < COOLDOWN)) return null
  const pick = (from, to) => Object.entries(weights).filter(([d]) => +d >= from && +d <= to).map(([, kg]) => kg)
  const recent = pick(today - 6, today)
  const before = pick(today - 13, today - 7)
  if (recent.length < 3 || before.length < 3) return null
  const base = mean(before)
  const rate = mean(recent) - base
  const target = dailyTarget(profile).kcal
  // 今天還沒吃完，不算進平均。
  const logged = [...byDay(diary)].filter(([d]) => d >= today - 14 && d < today).map(([, v]) => v.kcal)
  const followed = logged.length >= 10 && Math.abs(mean(logged) - target) <= target * 0.1
  const [delta, reason] = {
    LOSE: () => (rate < -base * 0.01 ? [150, '掉得比建議的速度快，多吃一點比較能維持肌肉和體力'] : followed && rate > -0.1 ? [-100, '照目標吃了兩週，體重沒什麼變化'] : []),
    MAINTAIN: () => (rate < -0.4 ? [100, '想維持體重，但最近一直在變輕'] : followed && rate > 0.4 ? [-100, '想維持體重，但最近慢慢往上'] : []),
    GAIN: () => (followed && rate < 0.05 ? [100, '照目標吃了兩週，體重沒有增加'] : followed && rate > base * 0.005 ? [-100, '增加得有點快，放慢一點比較不會都長成脂肪'] : []),
  }[effectiveGoal(profile)]()
  if (!delta) return null
  const offset = Math.min(MAX_OFFSET, Math.max(-MAX_OFFSET, (profile.kcalOffset ?? 0) + delta))
  const kcal = dailyTarget({ ...profile, kcalOffset: offset }).kcal
  // 已經到上限或每日最低熱量就不建議。
  return (kcal - target) * delta <= 0 ? null : { offset, kcal, delta, reason }
}
/** 連續 3 天（不含今天）吃得比每日最低熱量少，回傳平均。一天至少記兩餐才算，避免把忘了記當成吃太少。 */
export function lowIntake({ profile, diary, today, last }) {
  if (last != null && today - last < COOLDOWN) return null
  const days = byDay(diary)
  const three = [3, 2, 1].map((n) => days.get(today - n))
  if (three.some((d) => !d || d.meals.size < 2 || d.kcal >= minimumKcal(profile.sex))) return null
  return Math.round(mean(three.map((d) => d.kcal)))
}

export const healthyRange = (heightCm) => [18.5, 24].map((bmi) => bmi * (heightCm / 100) ** 2)
/** 用每週約 0.5 公斤的健康速度估算。方向相反時進度是 0，跨過目標算達成。 */
export function goalProgress({ start, goal }, current) {
  const total = goal - start
  const left = goal - current
  const reached = Math.abs(left) < 0.3 || (total !== 0 && left / total <= 0)
  return {
    reached, left: reached ? 0 : Math.abs(left), weeks: reached ? 0 : Math.ceil(Math.abs(left) / 0.5),
    fraction: reached ? 1 : total === 0 ? 0 : Math.min(1, Math.max(0, 1 - left / total)),
    suggested: reached ? 'MAINTAIN' : left < 0 ? 'LOSE' : 'GAIN',
  }
}

export const quests = ({ entries, waterDone, hasFriends, sent }) => {
  const meals = new Set(entries.map((e) => e.meal))
  return [['breakfast', '記錄早餐', meals.has('BREAKFAST')], ['two_meals', '記錄至少兩餐', meals.size >= 2], ['water', '喝水達標', waterDone], ...(hasFriends ? [['friend', '幫一位朋友加油', sent]] : [])].map(([id, title, done]) => ({ id, title, done }))
}
export function questHeadline(list) {
  const done = list.filter((q) => q.done).length
  return done === list.length ? '今天的小任務都完成了！' : done ? `今天的小任務 ${done} / ${list.length}` : '今天的小任務'
}

/** 開頭加 BOM，Excel 打開才不會亂碼。名稱開頭是 = + - @ 時加單引號，避免被當成公式。店家沒公布重量的品項，克數留空。 */
export function toCsv({ diary, weights, metrics = {} }) {
  const date = (day) => dayToDate(day).toLocaleDateString('sv')
  const quote = (s) => `"${(/^[=+\-@\t\r]/.test(s) ? `'${s}` : s).replaceAll('"', '""')}"`
  const g = (v, n = 1) => (v == null ? '' : v.toFixed(n))
  return `\uFEFF${[
    '類型,日期,餐別,名稱,克數,熱量(大卡),蛋白質(g),碳水(g),脂肪(g),糖(g),膳食纖維(g),鈉(mg),花費(元)',
    ...[...diary].sort((a, b) => a.day - b.day).map((e) => ['飲食', date(e.day), MEALS[e.meal], quote(e.name), byPortion(e.foodId) ? '' : g(e.grams, 0), g(e.kcal, 0), g(e.protein), g(e.carb), g(e.fat), g(e.sugar), g(e.fiber), g(e.sodium, 0), e.price ?? ''].join(',')),
    ...Object.entries(weights).sort(([a], [b]) => a - b).map(([d, kg]) => `體重,${date(+d)},,"${kg} kg",,,,,,,,,`),
    ...Object.entries(METRICS).flatMap(([k, { label, unit }]) => Object.entries(metrics[k] ?? {}).sort(([a], [b]) => a - b).map(([d, v]) => `${label},${date(+d)},,"${v} ${unit}",,,,,,,,,`)),
  ].join('\n')}\n`
}

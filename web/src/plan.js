// 七日計畫、採購清單、冰箱與報表的計算。規則和 Android 版的 WeekPlanner、ShoppingList、Recipes、WeeklyReport、NutritionReport 一致。
import { missingMacros, conflicts, DIETS, isWeekend, MAIN_MEALS, MEALS, newId, totals } from './domain.js'

// ---- 七日計畫 ----
export const STYLES = { EAT_OUT: '外食', COOK: '自己煮', MIXED: '平日外食、假日煮' }
const SHARE = { BREAKFAST: 0.25, LUNCH: 0.4, DINNER: 0.35 }
const BREAKFAST = ['早餐', '麵包']
const MAIN = ['飯類', '麵類', '便當', '日式', '韓式', '異國', '粥']
const REPEAT_GAP = 3

/** 現有計畫是哪一種排法，重新排時先選好同一種。 */
export const styleOf = (plan) => (plan.every((s) => !s.recipe) ? 'EAT_OUT' : plan.every((s) => s.recipe) ? 'COOK' : 'MIXED')

export function recipeAllowed(recipe, diet) {
  const excluded = [...DIETS[diet.type][1], ...diet.avoid]
  return !recipe.tags.some((t) => excluded.includes(t)) && !diet.dislikes.some((d) => recipe.name.includes(d) || recipe.ingredients.some(([n]) => n.includes(d)))
}
export function planOptions({ day, meal, style, foods, recipes, diet }) {
  if (style === 'COOK' || (style === 'MIXED' && isWeekend(day))) {
    return recipes.filter((r) => r.breakfast === (meal === 'BREAKFAST') && recipeAllowed(r, diet))
      .map((r) => ({ day, meal, name: r.name, foodId: null, grams: null, kcal: r.kcal, protein: r.protein, carb: r.carb, fat: r.fat, recipe: true }))
  }
  const kinds = meal === 'BREAKFAST' ? BREAKFAST : MAIN
  const part = (v, g) => (v == null ? null : (v * g) / 100)
  return foods.filter((f) => f.source === 'COMMON' && f.serving && kinds.includes(f.category) && !conflicts(f, diet).length)
    .map((f) => ({ day, meal, name: f.name, foodId: f.id, grams: f.serving, kcal: Math.round((f.kcal * f.serving) / 100), protein: part(f.protein, f.serving), carb: part(f.carb, f.serving), fat: part(f.fat, f.serving), recipe: false }))
    // 單獨一片吐司、一碗白飯不算一餐。
    .filter((s) => s.kcal >= 200)
}
function mix(name, day, seed) {
  let h = 0
  for (const c of name) h = (Math.imul(h, 31) + c.codePointAt(0)) | 0
  h = (Math.imul(h, 31) + Math.imul(day, 1_000_003) + Math.imul(seed, 7919)) | 0
  h = Math.imul(h ^ (h >>> 15), -0x7a143589)
  return (h ^ (h >>> 13)) & 0x7fffffff
}
/** 同一道菜隔 3 天以上；先看熱量合不合，再依日期和種子輪流挑。 */
function pick(options, used, day, budget, seed) {
  const recent = new Set(used.filter((s) => Math.abs(s.day - day) <= REPEAT_GAP).map((s) => s.name))
  const unused = options.filter((o) => !recent.has(o.name))
  const fresh = unused.length ? unused : options
  const near = fresh.filter((o) => o.kcal >= Math.round(budget * 0.75) && o.kcal <= Math.round(budget * 1.1))
  const close = near.length ? near : [...fresh].sort((a, b) => Math.abs(a.kcal - budget) - Math.abs(b.kcal - budget)).slice(0, 5)
  return close.sort((a, b) => mix(a.name, day, seed) - mix(b.name, day, seed))[0]
}
/** 找不到符合的菜時那一餐會空著，不會塞進有過敏原的東西。 */
export function makePlan({ start, target, seed, days = 7, kept = [], ...rest }) {
  const result = [...kept]
  for (let day = start; day < start + days; day++) {
    for (const meal of MAIN_MEALS) {
      if (kept.some((s) => s.day === day && s.meal === meal)) continue
      const slot = pick(planOptions({ day, meal, ...rest }), result, day, Math.round(target * SHARE[meal]), seed)
      if (slot) result.push({ ...slot, id: newId(), done: false })
    }
  }
  return result
}
export function swapSlot(current, plan, { target, seed, ...rest }) {
  const options = planOptions({ day: current.day, meal: current.meal, ...rest }).filter((o) => o.name !== current.name)
  const slot = pick(options, plan.filter((s) => s.id !== current.id), current.day, Math.round(target * SHARE[current.meal]), seed)
  return slot && { ...slot, id: current.id, done: false }
}

// ---- 採購與冰箱 ----
/** 「鮭魚」和「鮭魚切片」視為同一樣。 */
export function sameItem(a, b) {
  const [x, y] = [a.trim(), b.trim()]
  return !!x && !!y && (x === y || (Math.min(x.length, y.length) >= 2 && (x.includes(y) || y.includes(x))))
}
/** 同名食材相加；單位不同或寫「半根」這種的分開列在後面。 */
export function mergeItems(items) {
  const byName = new Map()
  for (const [name, amount] of items) {
    const line = byName.get(name) ?? { units: new Map(), other: [] }
    const m = amount.trim().match(/^([\d.]+)\s*([^/\s].*)$/)
    if (m && Number.isFinite(+m[1])) line.units.set(m[2].trim(), (line.units.get(m[2].trim()) ?? 0) + +m[1])
    else line.other.push(amount.trim())
    byName.set(name, line)
  }
  return [...byName].map(([name, { units, other }]) => ({ name, amount: [...[...units].map(([u, v]) => `${Math.round(v * 10) / 10} ${u}`), ...other].join('＋') }))
}
export const shoppingFor = (recipes, pantry) => mergeItems(recipes.flatMap((r) => r.ingredients)).filter((l) => !pantry.some((p) => sameItem(p, l.name)))
/** 冰箱裡的東西能做什麼：至少要有一半的食材，缺最少的排前面。 */
export const cookable = (recipes, pantry, diet, limit = 3) => recipes.filter((r) => recipeAllowed(r, diet))
  .map((recipe) => ({ recipe, missing: recipe.ingredients.filter(([n]) => !pantry.some((p) => sameItem(p, n))) }))
  .filter(({ recipe, missing }) => missing.length * 2 <= recipe.ingredients.length)
  .sort((a, b) => a.missing.length - b.missing.length).slice(0, limit)

// ---- 花費 ----
/** 一餐花掉每日預算一半以上就算太貴，不再推薦；看每種食物最近一次記的價錢。 */
export function tooExpensive(diary, budget) {
  const last = new Map()
  if (budget) for (const e of diary) if (e.foodId && e.price && (last.get(e.foodId)?.at ?? 0) <= e.at) last.set(e.foodId, e)
  return new Set([...last.values()].filter((e) => e.price > Math.trunc(budget / 2)).map((e) => e.foodId))
}
/** 只算有填價錢的紀錄。平均是有記花費的日子平均。沒有就回傳 null。 */
export function spending(diary, { today, span, budget }) {
  const priced = diary.filter((e) => e.price && e.day > today - span && e.day <= today)
  if (!priced.length) return null
  const days = new Map()
  for (const e of priced) days.set(e.day, (days.get(e.day) ?? 0) + e.price)
  const all = [...days.values()]
  const total = all.reduce((s, v) => s + v, 0)
  return {
    total, days: days.size, average: Math.round(total / days.size), today: days.get(today) ?? 0,
    over: budget ? all.filter((v) => v > budget).length : 0,
    meals: Object.keys(MEALS).map((meal) => [meal, priced.filter((e) => e.meal === meal).reduce((s, e) => s + e.price, 0)]).filter(([, v]) => v > 0),
  }
}

// ---- 報表 ----
const LOW = 0.85
const HIGH = 1.05
const mean = (list) => (list.length ? Math.round(list.reduce((s, v) => s + v, 0) / list.length) : 0)
/** 今天還沒吃完，有其他日子可以算時不算進平均。達標是目標的 85%～105%，吃太少不算。沒有紀錄回傳 null。 */
export function report(diary, { today, span, target, water, waterGoal }) {
  const from = today - span + 1
  const entries = diary.filter((e) => e.day >= from && e.day <= today)
  if (!entries.length) return null
  const byDay = new Map()
  for (const e of entries) byDay.set(e.day, [...(byDay.get(e.day) ?? []), e])
  const days = Array.from({ length: span }, (_, i) => ({ day: from + i, logged: byDay.has(from + i), kcal: totals(byDay.get(from + i) ?? []).kcal }))
  const logged = days.filter((d) => d.logged)
  const past = logged.filter((d) => d.day !== today)
  const finished = past.length ? past : logged
  const counted = entries.filter((e) => finished.some((d) => d.day === e.day))
  const n = finished.length
  const sum = totals(counted)
  const all = counted.reduce((s, e) => s + e.kcal, 0)
  const macros = [['protein', '蛋白質'], ['carb', '碳水化合物'], ['fat', '脂肪']].map(([k, label]) => ({ label, average: Math.round(sum[k] / n), partial: sum.partial[k], target: target[k] }))
  const meals = Object.keys(MEALS).map((meal) => {
    const kcal = counted.filter((e) => e.meal === meal).reduce((s, e) => s + e.kcal, 0)
    return { meal, percent: all > 0 ? Math.round((kcal * 100) / all) : 0, average: Math.round(kcal / n) }
  })
  const breakfasts = new Set(counted.filter((e) => e.meal === 'BREAKFAST').map((e) => e.day)).size
  const protein = Math.round((macros[0].average * 100) / Math.max(1, macros[0].target))
  // 很多熱量不知道含多少蛋白質時，不能說吃得不夠。
  const proteinKnown = counted.filter((e) => e.protein == null).reduce((s, e) => s + e.kcal, 0) <= all * 0.1
  const times = new Map()
  for (const e of entries) times.set(e.name.trim(), (times.get(e.name.trim()) ?? 0) + 1)
  // 90 天改成每週一根長條，最後一根到今天。
  const bars = span <= 31 ? days : Array.from({ length: Math.ceil(span / 7) }, (_, i) => days.slice(Math.max(0, span - (i + 1) * 7), span - i * 7)).reverse()
    .map((week) => { const l = week.filter((d) => d.logged); return { day: week.at(-1).day, logged: l.length > 0, kcal: mean(l.map((d) => d.kcal)) } })
  const waters = days.map((d) => water[d.day] ?? 0).filter((ml) => ml > 0)
  return {
    days, bars, macros, missing: missingMacros(counted), meals, loggedDays: n, withoutToday: past.length > 0 && past.length < logged.length,
    average: mean(finished.map((d) => d.kcal)),
    inRange: logged.filter((d) => d.kcal >= target.kcal * LOW && d.kcal <= target.kcal * HIGH).length,
    tooLow: past.filter((d) => d.kcal < target.kcal * LOW).length,
    over: (d) => d.kcal > target.kcal * HIGH,
    water: waters.length ? { average: mean(waters), goalDays: waters.filter((ml) => ml >= waterGoal).length } : null,
    top: [...times].filter(([, c]) => c >= 2).sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0])).slice(0, 5),
    // 提醒只往「吃夠」的方向。
    tips: [
      n >= 3 && proteinKnown && macros[0].target > 0 && protein < 80 && `蛋白質平均只有目標的 ${protein}%，每餐加一份豆魚蛋肉會更有飽足感`,
      n >= 3 && breakfasts * 2 < n && '早餐常常沒記到，早上吃一點東西，下午比較不會餓過頭',
    ].filter(Boolean),
  }
}

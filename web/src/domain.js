// 計算規則，和 Android 版 core:domain 一致。改其中一邊時，另一邊也要改。
import { BRANDS, SYNONYM_GROUPS, TAG_KEYWORDS, NOT_MEAT, NOT_MILK, NOT_MOLLUSK, FOOD_TAGS } from './fooddata.js'

const round = Math.round
const clamp = (v, lo, hi) => Math.min(hi, Math.max(lo, v))
const mod = (a, n) => ((a % n) + n) % n

// ---- 日子 ----
const DAY = 86_400_000
/** 作息設定，由 store.js 載入：一天從幾點開始，以及旅行的日子 [[第一天, 最後一天]]。 */
export const clock = { startHour: 0, trips: [] }
/** 本地日期換算成 epoch day，和 Java 的 LocalDate.toEpochDay() 相同。不給日期就是今天，換日時間照作息設定。 */
export const epochDay = (d = new Date(Date.now() - clock.startHour * 3_600_000)) => Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()) / DAY
export const dayToDate = (day) => { const u = new Date(day * DAY); return new Date(u.getUTCFullYear(), u.getUTCMonth(), u.getUTCDate()) }
export const isWeekend = (day) => [0, 6].includes(new Date(day * DAY).getUTCDay())
/** 現在是一般作息的幾點。夜班（中午以後才開始一天）把起床當作早上 6 點，其他照原本的時間。 */
export const routineHour = (hour = new Date().getHours()) => (clock.startHour < 12 ? hour : mod(hour - clock.startHour + 6, 24))
export const currentTrip = (day = epochDay()) => clock.trips.find(([from, to]) => day >= from && day <= to)
/** 今天以前的旅行留著，連續天數才接得起來；還沒結束的算到昨天。 */
export const endTrip = (trips, today) => trips.map(([from, to]) => [from, Math.min(to, today - 1)]).filter(([from, to]) => to >= from)
export const startTrip = (trips, today, days) => [...endTrip(trips, today), [today, today + days - 1]]

// ---- 餐別 ----
export const MEALS = { BREAKFAST: '早餐', LUNCH: '午餐', DINNER: '晚餐', SNACK: '點心', LATE_NIGHT: '宵夜' }
export const MAIN_MEALS = ['BREAKFAST', 'LUNCH', 'DINNER']
export function defaultMeal(hour) {
  if (hour >= 5 && hour <= 9) return 'BREAKFAST'
  if (hour >= 10 && hour <= 13) return 'LUNCH'
  if (hour >= 17 && hour <= 20) return 'DINNER'
  return hour >= 21 || hour <= 4 ? 'LATE_NIGHT' : 'SNACK'
}

// ---- 每日目標 ----
export const ACTIVITY = {
  SEDENTARY: [1.2, '久坐', '幾乎不運動，多數時間坐著'],
  LIGHT: [1.375, '輕度活動', '每週運動 1～3 天'],
  MODERATE: [1.55, '中度活動', '每週運動 3～5 天'],
  ACTIVE: [1.725, '高度活動', '每週運動 6～7 天'],
  VERY_ACTIVE: [1.9, '非常活躍', '體力勞動，或一天訓練兩次'],
}
export const GOALS = { LOSE: '減重', MAINTAIN: '維持', GAIN: '增重' }

/** 未滿 18 歲、懷孕或哺乳中：不提供減重或增重目標。 */
export const isRestricted = (p, year = new Date().getFullYear()) => !!p.restricted || year - p.birthYear < 18
/** 旅行時先維持體重。 */
export const effectiveGoal = (p, year) => (isRestricted(p, year) || currentTrip() ? 'MAINTAIN' : p.goal)

export function bmr(p, year = new Date().getFullYear()) {
  const base = 10 * p.weightKg + 6.25 * p.heightCm - 5 * Math.max(0, year - p.birthYear)
  return p.sex === 'MALE' ? base + 5 : base - 161
}
export const tdee = (p, year) => bmr(p, year) * ACTIVITY[p.activity][0]

/** 每日最低熱量。 */
export const minimumKcal = (sex) => (sex === 'MALE' ? 1500 : 1200)

export function dailyTarget(p, year = new Date().getFullYear()) {
  const goal = effectiveGoal(p, year)
  const burn = tdee(p, year)
  // 每週最多減體重的 1%，而且不低於安全下限。
  const maxDeficit = (p.weightKg * 0.01 * 7700) / 7
  const planned = goal === 'LOSE' ? burn - Math.min(500, maxDeficit) : goal === 'GAIN' ? burn + 300 : burn
  // 每週微調後仍不能超過減重速度上限。
  const kcal = Math.max(round(Math.max(planned + (isRestricted(p, year) || currentTrip() ? 0 : p.kcalOffset ?? 0), burn - maxDeficit)), minimumKcal(p.sex))
  const protein = round(p.weightKg * (goal === 'MAINTAIN' ? 1.2 : 1.6))
  const fat = round((kcal * 0.25) / 9)
  return { kcal, protein, fat, carb: Math.max(0, round((kcal - protein * 4 - fat * 9) / 4)) }
}

export const CUP_ML = 250
export const waterGoal = (weightKg) => clamp(round((weightKg * 30) / 50) * 50, 1500, 4000)

// ---- 紀錄 ----
const NUTRIENTS = ['kcal', 'protein', 'carb', 'fat', 'sugar', 'fiber', 'sodium']
const scale = (v, f) => (v == null ? null : v * f)

/** [filled] 是使用者自己補的營養素（這個份量的量），只補資料裡沒有的。 */
export function entryFor(food, grams, meal, day, filled = {}) {
  const e = { id: newId(), day, meal, foodId: food.id, name: food.name, grams, at: Date.now() }
  for (const k of NUTRIENTS) e[k] = scale(food[k], grams / 100) ?? filled[k] ?? null
  return e
}
/** 自己輸入熱量；知道的營養素放 nutrients，沒填的是 null（不知道），不是 0。 */
export const quickEntry = (name, kcal, meal, day, nutrients = {}) =>
  ({ id: newId(), day, meal, foodId: null, name: name.trim() || '自訂熱量', grams: null, kcal, protein: null, carb: null, fat: null, ...nutrients, at: Date.now() })

/** 自己填營養素的欄位：名稱、單位、上限。前三個一定顯示。 */
export const NUTRIENT_FIELDS = [['protein', '蛋白質', 'g', 1000], ['carb', '碳水', 'g', 1000], ['fat', '脂肪', 'g', 1000], ['sugar', '糖', 'g', 1000], ['fiber', '纖維', 'g', 1000], ['sodium', '鈉', 'mg', 20_000]]
export const nutrientTexts = (entry = {}) => Object.fromEntries(NUTRIENT_FIELDS.map(([k]) => [k, entry[k] == null ? '' : String(Math.round(entry[k] * 10) / 10)]))
/** [edits] 是動過的欄位文字，有欄位填錯時是 null。沒改過的沿用原本的數字，不會被四捨五入。 */
export function parseNutrients(edits, original = {}) {
  const shown = nutrientTexts(original)
  const out = {}
  for (const [k, , , max] of NUTRIENT_FIELDS) {
    const text = (edits[k] ?? shown[k]).trim()
    const value = text === '' ? null : Number(text)
    if (value != null && !(value >= 0 && value <= max)) return null
    out[k] = text === shown[k] ? original[k] ?? null : value
  }
  return out
}
/** 任何一份資料缺的欄位；蛋白質、碳水、脂肪都齊全時不必請人補填。 */
export function missingFields(...known) {
  const list = NUTRIENT_FIELDS.filter(([k]) => known.some((n) => n[k] == null))
  return list.some(([k]) => ['protein', 'carb', 'fat'].includes(k)) ? list : []
}
/** 有熱量、但蛋白質／碳水／脂肪沒有填齊的筆數：加總會比實際少。 */
export const missingMacros = (entries) => entries.filter((e) => e.kcal > 0 && [e.protein, e.carb, e.fat].some((v) => v == null)).length

/** 改份量：有克數就依克數等比例換算，沒有就直接換熱量。 */
export function rescale(entry, { grams, kcal, meal }) {
  const f = entry.grams ? grams / entry.grams : entry.kcal > 0 ? kcal / entry.kcal : 1
  const next = { ...entry, meal, grams: entry.grams ? grams : null }
  for (const k of NUTRIENTS) next[k] = scale(entry[k], f)
  if (!entry.grams) next.kcal = kcal
  return next
}
export function totals(entries) {
  const sum = (k) => round(entries.reduce((s, e) => s + (e[k] ?? 0), 0))
  const partial = Object.fromEntries(['protein', 'carb', 'fat'].map((k) => [k, entries.some((e) => e.kcal > 0 && e[k] == null)]))
  return { kcal: sum('kcal'), protein: sum('protein'), carb: sum('carb'), fat: sum('fat'), partial }
}
/** 加總的寫法：只有一部分有資料的寫「30+」，全都不知道的寫「—」，不寫成 0。 */
export const amount = (value, partial) => (!partial ? `${value}` : value ? `${value}+` : '—')
/** 糖、膳食纖維、鈉。不是每種食物都有資料：都沒有時是 null，只有部分有時 partial 是 true。 */
export function micros(entries) {
  const of = (k) => { const known = entries.filter((e) => e[k] != null); return known.length ? round(known.reduce((s, e) => s + e[k], 0)) : null }
  return { fiber: of('fiber'), sodium: of('sodium'), sugar: of('sugar'), partial: entries.some((e) => e.fiber == null || e.sodium == null || e.sugar == null) }
}
let counter = 0
export const newId = () => `${Date.now().toString(36)}${(counter++ % 1296).toString(36)}${Math.random().toString(36).slice(2, 6)}`

/** 連續記錄天數；今天還沒記不算中斷，每 7 天可以有一天休息日。旅行的日子沒記也不中斷，但不算天數。 */
export function streak(days, today, trips = clock.trips) {
  let day = days.has(today) ? today : today - 1
  let count = 0
  let lastRest = null
  for (;;) {
    if (days.has(day)) count++
    else if (trips.some(([from, to]) => day >= from && day <= to)) { /* 旅行中，跳過 */ }
    else if (days.has(day - 1) && (lastRest === null || lastRest - day >= 7)) lastRest = day
    else return count
    day--
  }
}
/** 喝水達標連續天數，沒有休息日。 */
export function plainStreak(days, today) {
  let day = days.has(today) ? today : today - 1
  let count = 0
  while (days.has(day)) { count++; day-- }
  return count
}

// ---- 份量 ----
const countLabel = (n) => (n === 0.5 ? '½' : String(round(n * 10) / 10))
export const defaultGrams = (food) => food.serving ?? 100
/** 店家只公布「一份」的營養、沒有公布重量：只能選幾份，一份當成 100 g 換算。 */
export const byPortion = (foodId) => !!foodId?.startsWith('BP')
/** 紀錄的份量文字；不是用份量記的回空字串。 */
export const amountText = (e) => (!e.grams ? '' : byPortion(e.foodId) ? `${countLabel(e.grams / 100)} 份` : `${round(e.grams).toLocaleString('en-US')} g`)
export const portionOptions = (food) => (food.serving && food.unit
  ? (byPortion(food.id) ? [0.5, 1, 1.5, 2, 3] : [0.5, 1, 1.5, 2]).map((n) => [`${countLabel(n)} ${food.unit}`, food.serving * n])
  : [50, 100, 150, 200, 300].map((g) => [`${g} g`, g]))
export const portionText = (food) => (food.serving && food.unit
  ? `1 ${food.unit}${byPortion(food.id) ? ' ' : `（${round(food.serving)} g）`}${round((food.kcal * food.serving) / 100)} 大卡`
  : `100 g ${round(food.kcal)} 大卡`)

// ---- 飲食偏好 ----
const MEATS = ['BEEF', 'PORK', 'POULTRY', 'LAMB']
const SEAFOOD = ['FISH', 'CRUSTACEAN', 'MOLLUSK']
export const DIETS = {
  ANY: ['都吃', []],
  PESCO: ['海鮮素', MEATS],
  OVO_LACTO: ['蛋奶素', [...MEATS, ...SEAFOOD]],
  VEGAN: ['全素', [...MEATS, ...SEAFOOD, 'MILK', 'EGG']],
}
const without = (text, words) => words.reduce((t, w) => t.replaceAll(w, ' '), text)

/** 食物可能含有的成分。外食有人工標示，其他的從名稱與分類推測，寧可多避開。 */
export function tagsOf(food) {
  if (food.source === 'COMMON') return new Set(food.tags)
  // 品牌名稱裡的字（麥當勞的麥、漢堡王的漢堡）不是成分。
  const name = food.source === 'BRAND' ? shortName(food) : `${food.name} ${food.alias ?? ''}`
  const meat = without(name, NOT_MEAT)
  const texts = {
    PORK: meat.replace(/[牛羊雞鴨鵝]絞?肉/g, ' '), BEEF: meat, POULTRY: meat, LAMB: meat, FISH: meat,
    MILK: without(name, NOT_MILK), MOLLUSK: without(name, NOT_MOLLUSK),
  }
  const tags = new Set(food.tags ?? [])
  for (const [tag, words] of Object.entries(TAG_KEYWORDS)) {
    if (words.some((w) => (texts[tag] ?? name).includes(w))) tags.add(tag)
  }
  const add = (list) => list.forEach((t) => tags.add(t))
  if (food.category === '肉類' && !MEATS.some((t) => tags.has(t))) add(MEATS)
  if (food.category === '魚貝類' && !SEAFOOD.some((t) => tags.has(t))) add(['FISH'])
  if (food.category === '蛋類') add(['EGG'])
  if (food.category === '乳品類') add(['MILK'])
  if (food.category === '糕餅點心類') add(['GLUTEN', 'EGG', 'MILK'])
  if (/素食|素肉|素雞|素菜|素沙茶/.test(name)) [...MEATS, ...SEAFOOD].forEach((t) => tags.delete(t))
  return tags
}
/** 和偏好衝突的原因；沒有衝突是空陣列。 */
export function conflicts(food, diet) {
  const excluded = new Set([...DIETS[diet.type][1], ...diet.avoid])
  if (!excluded.size && !diet.dislikes.length) return []
  const tags = tagsOf(food)
  const text = `${food.name} ${food.alias ?? ''}`.toLowerCase()
  return [
    ...Object.keys(FOOD_TAGS).filter((t) => excluded.has(t) && tags.has(t)).map((t) => FOOD_TAGS[t][1]),
    ...diet.dislikes.filter((d) => text.includes(d.toLowerCase())).map((d) => `不喜歡的「${d}」`),
  ]
}
export const parseDislikes = (text) =>
  [...new Set(text.split(/[、，,;；\s]+/).filter(Boolean))].slice(0, 30)

// ---- 食物搜尋 ----
const normalizeQuery = (q) => q.replace(/[\uFF01-\uFF5E]/g, (c) => String.fromCharCode(c.charCodeAt(0) - 0xfee0)).replaceAll('\u3000', ' ').trim()
const BRAND_NAMES = BRANDS.flatMap((b) => [...new Set([...b.aliases, b.label, b.prefix])].filter(Boolean).map((n) => [n.toLowerCase(), b]))
  .sort(([a], [b]) => b.length - a.length)
const brandNamed = (w) => BRAND_NAMES.find(([n]) => n === w.toLowerCase())?.[1]
export const brandOf = (food) => (food.source === 'BRAND' ? BRANDS.find((b) => food.category.startsWith(`${b.label}・`)) : null)
export const brandGroup = (food) => food.category.split('・')[1]
/** 不含品牌的品名：「麥當勞 大麥克」→「大麥克」。 */
export const shortName = (food) => {
  const prefix = brandOf(food)?.prefix
  return prefix && food.name.startsWith(`${prefix} `) ? food.name.slice(prefix.length + 1) : food.name
}
/** 品牌和品名黏在一起時分開：「711鮪魚御飯糰」→「711」「鮪魚御飯糰」。 */
function splitBrand(w) {
  if (w.startsWith('全家福')) return [w]
  const name = BRAND_NAMES.find(([n]) => w.toLowerCase().startsWith(n))?.[0]
  if (!name || name.length === w.length || /^[a-z]{2}$/i.test(w.slice(name.length - 1, name.length + 1))) return [w]
  return [w.slice(0, name.length), w.slice(name.length)]
}
export function expandTerms(query) {
  const words = [...new Set(query.split(/[ ,，]+/).flatMap(splitBrand).filter(Boolean))].slice(0, 4)
  return words.map((w) => [...new Set([w, ...variants(w)])])
}
function variants(w) {
  const brand = brandNamed(w)
  if (brand) return [brand.prefix]
  // 超商的品名多半寫「飯糰」，不寫「御飯糰」。
  return [...(SYNONYM_GROUPS.findLast((g) => g.includes(w)) ?? []), ...(w.includes('御飯糰') ? [w.replace('御飯糰', '飯糰')] : [])]
}
const aliasList = (f) => (f.alias ?? '').split(/[,、，;]/).map((s) => s.trim()).filter(Boolean)
const baseName = (name) => name.split(/[（(]/)[0].replace(/平均值$/, '').trim()

/** [eaten] 是吃過的食物 id，最近的在前。 */
export function searchFoods(foods, rawQuery, eaten = [], limit = 50) {
  const q = normalizeQuery(rawQuery)
  const terms = expandTerms(q)
  if (!terms.length) return []
  const lower = terms.map((vs) => vs.map((v) => v.toLowerCase()))
  const hits = foods.filter((f) => {
    const text = `${f.name}\n${f.alias ?? ''}\n${f.en ?? ''}`.toLowerCase()
    return lower.every((vs) => vs.some((v) => text.includes(v)))
  })
  const eatenRank = new Map(eaten.map((id, i) => [id, i]))
  // 打了品牌時（711鮪魚飯糰），品牌只用來篩選，比對品名用後面的字。
  const named = terms.filter(([w]) => !brandNamed(w))
  const term = named[0] ?? terms[0]
  const whole = named.length === terms.length || !named.length ? q : named.map(([w]) => w).join('')
  const key = (f) => {
    const name = shortName(f)
    const base = baseName(name)
    const exact = name === whole || f.name === whole ? 0
      : base === whole || term.includes(base) || (f.source !== 'TFDA' && aliasList(f).includes(whole)) ? 1 : 2
    const pos = f.name.startsWith(term[0]) || name.startsWith(term[0]) ? 0 : f.name.includes(term[0]) ? 1 : 2
    return [exact, eatenRank.get(f.id) ?? Infinity, f.source === 'TFDA' || f.source === 'BRAND' ? 1 : 0, pos, f.source === 'USER' ? 0 : 1, f.name.length]
  }
  const found = hits.map((f) => [key(f), f])
  found.sort(([a], [b]) => { for (let i = 0; i < a.length; i++) if (a[i] !== b[i]) return a[i] < b[i] ? -1 : 1; return 0 })
  return found.slice(0, limit).map(([, f]) => f)
}

function editDistance(a, b) {
  const d = Array.from({ length: a.length + 1 }, (_, i) => [i])
  for (let j = 0; j <= b.length; j++) d[0][j] = j
  for (let i = 1; i <= a.length; i++) {
    for (let j = 1; j <= b.length; j++) {
      d[i][j] = Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (a[i - 1] === b[j - 1] ? 0 : 1))
      if (i > 1 && j > 1 && a[i - 1] === b[j - 2] && a[i - 2] === b[j - 1]) d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1)
    }
  }
  return d[a.length][b.length]
}
const cleanName = (s) => s.replace(/[\s（）()，,、·-]/g, '').toLowerCase()
function fuzzyScore(query, name) {
  const q = cleanName(query)
  const n = cleanName(name)
  if (q.length < 2 || !n) return 0
  let best = 0
  for (let i = 0; i <= Math.max(0, n.length - q.length); i++) {
    const part = n.slice(i, i + q.length)
    best = Math.max(best, 1 - editDistance(q, part) / Math.max(q.length, part.length))
  }
  return best * (1 - 0.02 * clamp(n.length - q.length, 0, 10))
}
/** 打錯字時找最像的食物，一般搜尋沒有結果才用。 */
export function similarFoods(foods, query, limit = 8) {
  const q = normalizeQuery(query)
  return foods.map((f) => [Math.max(...[f.name, ...aliasList(f)].map((n) => fuzzyScore(q, n))), f])
    .filter(([s]) => s >= 0.5).sort(([a], [b]) => b - a).slice(0, limit).map(([, f]) => f)
}

// ---- 下一餐 ----
/** 常見原型食物的食藥署 id 與口語名稱。 */
const STAPLES = {
  I0402402: '雞胸肉', K0100101: '雞蛋', R4700901: '傳統豆腐', R5000101: '豆漿', I0306101: '豬小里肌', I0108301: '牛腱',
  H1100101: '毛豆仁', L0322101: '原味優格', L0106101: '低脂鮮奶', B0400401: '地瓜', A0800101: '燕麥', D08001: '香蕉',
  D32004: '蘋果', D15002: '芭樂', E5800101: '花椰菜',
}
const MEAL_UNTIL = [['BREAKFAST', 10], ['LUNCH', 14], ['DINNER', 22]]
const MIN_MEAL_KCAL = 350
const BREAKFAST_KINDS = ['早餐', '麵包', '超商']
const MEAL_KINDS = ['飯類', '麵類', '便當', '小吃', '日式', '韓式', '異國', '速食', '粥', '點心']

/** 今天還沒吃的正餐，最近的在前。[logged] 是記過的餐別。 */
export function mealsAhead(hour, logged = new Set()) {
  const last = MEAL_UNTIL.findLastIndex(([m]) => logged.has(m))
  return MEAL_UNTIL.filter(([, until], i) => i > last && hour < until).map(([m]) => m)
}
const javaHash = (s) => [...s].reduce((h, c) => (Math.imul(31, h) + c.charCodeAt(0)) | 0, 0)
/** 前 [keep] 個依日子輪替，好選擇仍優先但每天換花樣。 */
function rotated(list, keep, seed, id) {
  const rank = (x) => mod(javaHash(id(x)) - seed, 4)
  return [...list.slice(0, keep).sort((a, b) => rank(a) - rank(b)), ...list.slice(keep)]
}
const onePerKind = (list) => list.filter((x, i) => list.findIndex((y) => y.food.category === x.food.category) === i)

const STORE_EXTRAS = ['無糖豆漿', '鮮奶', '低脂鮮奶', '美式咖啡', '拿鐵', '香蕉', '蘋果', '芭樂', '小番茄']
/** 便利商店組合：一樣主食配一樣小東西，合計落在這餐預算 6～10 成，蛋白質多的優先。 */
export function storeCombos(foods, budget, seed) {
  const items = foods.filter((f) => f.source === 'COMMON' && f.serving && (f.category === '超商' || (['水果', '飲料'].includes(f.category) && STORE_EXTRAS.includes(f.name))))
    .map((food) => ({ food, kcal: round((food.kcal * food.serving) / 100), protein: round(((food.protein ?? 0) * food.serving) / 100) }))
  const id = (x) => x.food.id
  const best = items.filter((m) => m.food.category === '超商' && m.kcal >= 180).flatMap((m) => {
    const sides = items.filter((s) => s.kcal >= 1 && s.kcal <= 170 && id(s) !== id(m) && m.kcal + s.kcal >= round(budget * 0.6) && m.kcal + s.kcal <= budget)
    const [side] = rotated(sides.sort((a, b) => b.protein - a.protein), 4, seed, id)
    return side ? [{ food: m.food, side: side.food, label: `${m.food.name}＋${side.food.name}`, kcal: m.kcal + side.kcal, protein: m.protein + side.protein }] : []
  }).sort((a, b) => b.protein / b.kcal - a.protein / a.kcal)
  const list = rotated(best, 10, seed, id)
  return list.filter((x, i) => list.findIndex((y) => y.side.id === x.side.id) === i).slice(0, 2)
}

/** 依今天剩下的熱量推薦下一餐。過敏原與飲食型態衝突的一律不推薦。 */
export function nextMeal({ foods, remaining, proteinGap, hour, logged, diet, recent = new Set(), tooExpensive = new Set(), day, shift = 0, fasting = null, twoMeals = false }) {
  const usable = (list) => {
    const ok = list.filter((f) => !tooExpensive.has(f.id) && !conflicts(f, diet).length)
    const fresh = ok.filter((f) => !recent.has(f.id))
    return fresh.length ? fresh : ok
  }
  // 斷食的人今天還能吃的正餐（fasting.js）；沒有斷食時照鐘點判斷。
  const ahead = fasting ?? mealsAhead(hour, logged)
  const light = !ahead.length
  const share = light ? remaining : Math.trunc(remaining / ahead.length)
  const budget = light ? clamp(share, 100, 200) : clamp(share, MIN_MEAL_KCAL, twoMeals ? 900 : 700)
  const seed = day + shift

  const items = usable(foods.filter((f) => STAPLES[f.id]))
    .filter((f) => f.kcal > 0 && f.protein != null)
    .map((food) => {
      const grams = Math.max(30, round(clamp(((budget * 0.45) / food.kcal) * 100, 30, 250) / 10) * 10)
      return { food, label: STAPLES[food.id], grams, kcal: round((food.kcal * grams) / 100), protein: round((food.protein * grams) / 100), text: `${grams} g` }
    })
    .sort((a, b) => (proteinGap > 10 && !light ? b.food.protein / b.food.kcal - a.food.protein / a.food.kcal : a.food.kcal - b.food.kcal))

  let meals = []
  if (!light) {
    const kinds = ahead[0] === 'BREAKFAST' ? BREAKFAST_KINDS : MEAL_KINDS
    meals = usable(foods.filter((f) => f.source === 'COMMON'))
      .filter((f) => f.serving && kinds.includes(f.category))
      .map((food) => ({ food, label: food.name, grams: food.serving, kcal: round((food.kcal * food.serving) / 100), protein: round(((food.protein ?? 0) * food.serving) / 100), text: `1 ${food.unit}` }))
      .filter((m) => m.kcal >= round(budget * 0.6) && m.kcal <= budget)
      .sort((a, b) => (proteinGap > 10 ? b.protein / Math.max(1, b.kcal) - a.protein / Math.max(1, a.kcal) : b.kcal - a.kcal))
  }
  const id = (x) => x.food.id
  return {
    meal: ahead[0] ?? null, light, budget, gentle: !light && share < MIN_MEAL_KCAL,
    meals: onePerKind(rotated(meals, 24, seed, id)).slice(0, 3),
    items: onePerKind(rotated(items, 8, seed, id)).slice(0, 3),
    stores: light ? [] : storeCombos(usable(foods.filter((f) => f.source === 'COMMON')), budget, seed),
  }
}

// ---- 寵物 ----
export const MASCOTS = { KAKA: '卡卡', CAT: '咪咪', SHIBA: '小柴', PENGUIN: '企企', BUNNY: '兔兔', BEAR: '熊熊', FOX: '狐狐', PANDA: '圓圓', MOCHI: '糯糯' }
/** 寵物的稀有度。chance 是驚喜蛋孵到這一種的機率（%）；只影響好不好抽和出場效果，能力都一樣。和 Android 版的 Rarity.kt 一致。 */
export const RARITIES = { COMMON: { name: '常見', chance: 55 }, RARE: { name: '稀有', chance: 30 }, SUPER: { name: '超稀有', chance: 12 }, LEGEND: { name: '傳說', chance: 3 } }
export const rarityOf = (mascot) => ({ MOCHI: 'RARE' })[mascot] ?? 'COMMON'
/** 用點數抽到的異色，只有樣子不同。和 Android 版的 Coat.kt 一致。 */
export const COATS = { SNOW: { pet: 'KAKA', name: '雪白卡卡' }, MILKTEA: { pet: 'SHIBA', name: '奶茶小柴' }, BLUEBERRY: { pet: 'BEAR', name: '藍莓熊熊' }, SAKURA: { pet: 'FOX', name: '櫻花狐狐' } }
/** 自己的 [mascot] 現在的樣子：換上的異色，沒有就是牠自己。[pet] 是存起來的夥伴資料。 */
export const lookOf = (pet, mascot = pet.mascot) => pet.coats?.find((c) => COATS[c]?.pet === mascot) ?? mascot
export const lookName = (look) => COATS[look]?.name ?? MASCOTS[look]
/** 換成 [look]：一隻一次只有一種樣子。 */
export const changeLook = (coats = [], mascot, look) => [...coats.filter((c) => COATS[c]?.pet !== mascot), ...(look === mascot ? [] : [look])]
/** 裝扮：[名稱, 解鎖等級]。等級只看有記錄的天數。和 Android 版的 Outfit.kt 一致。 */
export const HATS = { NONE: ['不戴', 1], FLOWER: ['小花', 1], STRAW: ['草帽', 2], BEANIE: ['毛帽', 3], CHEF: ['廚師帽', 4], PARTY: ['派對帽', 5], BERET: ['貝雷帽', 6], GRADUATION: ['學士帽', 7], HALO: ['光環', 8], HORNS: ['魔王角', 1] }
/** 打贏活動的大魔王才有的帽子，拿到以前衣櫃裡看不到。 */
export const PRIZE_HATS = ['HORNS']
/** 領巾多了 [色相, 飽和度, 和原本綠領巾相比的明暗]。 */
export const SCARVES = { GREEN: ['原本的綠', 1, 72, 0.28, 1], CORAL: ['珊瑚紅', 1, 8, 0.56, 1.3], BLUE: ['天空藍', 2, 210, 0.46, 1.22], YELLOW: ['檸檬黃', 3, 43, 0.62, 1.55], PURPLE: ['葡萄紫', 4, 268, 0.36, 1.18], PINK: ['櫻花粉', 5, 345, 0.34, 1.5] }
export const PROPS = { NONE: ['不放', 1], BALL: ['海灘球', 2], PLANT: ['小盆栽', 3], BALLOON: ['氣球', 4], BASKET: ['野餐籃', 6] }
/** 讀存起來的裝扮；沒有或不認得的就當沒穿。 */
export const outfitOf = (pet) => ({
  look: lookOf(pet),
  hat: HATS[pet.outfit?.hat] ? pet.outfit.hat : 'NONE',
  scarf: SCARVES[pet.outfit?.scarf] ? pet.outfit.scarf : 'GREEN',
  prop: PROPS[pet.outfit?.prop] ? pet.outfit.prop : 'NONE',
})
export const MOVES = { WAVE: '揮手', MEAL: '吃飯', WATER: '喝水', WALK: '散步', SLEEP: '睡覺', CHEER: '歡呼', FRUIT: '抱蘋果', REWARD: '戴皇冠' }
const LEVELS = [0, 3, 7, 14, 30, 60, 100, 180, 270, 365]
/** 只看有記錄的天數，不看吃多吃少。 */
export function petLevel(loggedDays) {
  const i = LEVELS.findLastIndex((d) => loggedDays >= d)
  return { level: i + 1, toNext: LEVELS[i + 1] == null ? null : LEVELS[i + 1] - loggedDays, fraction: LEVELS[i + 1] == null ? 1 : (loggedDays - LEVELS[i]) / (LEVELS[i + 1] - LEVELS[i]) }
}
const BONDS = [[0, '剛認識'], [3, '熟起來了'], [10, '好朋友'], [30, '好麻吉'], [100, '像家人一樣']]
export function petBond(days) {
  const i = BONDS.findLastIndex(([d]) => days >= d)
  return { stage: BONDS[i][1], hearts: i, toNext: BONDS[i + 1] ? BONDS[i + 1][0] - days : null }
}
/** 早上的一句昨天回顧：只說記了幾餐、喝水有沒有達標，不提熱量。 */
export function yesterdayLine(meals, waterDone, hour) {
  if (hour < 5 || hour > 10) return null
  const n = MAIN_MEALS.filter((m) => meals.includes(m)).length
  const parts = [n === 3 ? '昨天三餐都有記錄' : n > 0 && `昨天記錄了 ${n} 餐`, waterDone && '喝水也達標了'].filter(Boolean)
  return parts.length ? `${parts.join('，')}，今天也一起加油！` : '昨天休息了一天，今天從早餐開始就好'
}
export function petMood(hour, kcal, target) {
  const ratio = target > 0 ? kcal / target : 0
  if (hour >= 23 || hour < 5) return ['SLEEP', '很晚了，早點休息，明天再一起加油。']
  if (ratio > 1.05) return ['WALK', '今天吃得比較多，飯後一起散步走走吧。']
  if (ratio >= 0.8) return ['CHEER', '今天的目標快完成了，做得很好！']
  if (hour >= 20 && kcal === 0) return ['MEAL', '今天還沒有紀錄，吃過的話補記一下就好。']
  if (hour >= 20 && ratio < 0.5) return ['MEAL', '今天吃得有點少，肚子餓就吃點東西，吃夠身體才有力氣。']
  if (hour >= 6 && hour <= 9) return ['WAVE', '早安！記得吃早餐，給身體一點能量。']
  if ((hour >= 11 && hour <= 13) || (hour >= 17 && hour <= 19)) return ['MEAL', '吃飯時間到了，記得把這餐記下來。']
  if (hour >= 14 && hour <= 16) return ['WATER', '下午了，起來喝杯水吧。']
  return ['FRUIT', '嘴饞的話，來點水果是不錯的選擇。']
}
/** 夥伴頁上的話：睡覺或什麼都不缺時說心情，不然說缺什麼。 */
export function petMessage(name, [mood, moodLine], hour, mainMeals, waterMl, waterGoalMl) {
  const hungry = mainMeals < 3
  const thirsty = waterMl < waterGoalMl
  if (mood === 'SLEEP') return moodLine
  if (!hungry && !thirsty) return '今天被照顧得好好的，謝謝你'
  if (hungry && thirsty && hour < 10) return '早安！今天也一起好好吃飯、多喝水喔'
  return hungry ? `${name}肚子有點空空的，記得好好吃飯、把這餐記下來` : `${name}有點口渴，一起去喝杯水吧`
}
const PET_LINES = ['嘿嘿，好舒服～', '謝謝你今天也來看我！', '最喜歡你了', '今天也一起慢慢來就好', '被摸摸好開心！']
export const strokeLine = (day) => PET_LINES[day % PET_LINES.length]
/** 電子寵物機螢幕上的短句。 */
export function petLine(sleeping, mainMeals, waterMl, waterGoalMl) {
  if (sleeping) return '睡著了'
  if (mainMeals < 3) return '肚子餓了'
  return waterMl < waterGoalMl ? '口渴了' : '好滿足'
}

// ---- 體重 ----
/** 近 4 週每週掉超過體重 1% 時，回傳每週公斤數。[history] 是 [day, kg]，由舊到新。 */
export function losingTooFast(history) {
  const last = history.at(-1)
  if (!last) return null
  const recent = history.filter(([d]) => d >= last[0] - 28)
  const first = recent[0]
  const span = last[0] - first[0]
  if (recent.length < 3 || span < 14) return null
  const perWeek = ((first[1] - last[1]) / span) * 7
  return (perWeek / first[1]) * 100 > 1 ? perWeek : null
}

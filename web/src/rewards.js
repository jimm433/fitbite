// 小任務點數與對戰進度。規則和 Android 版的 Rewards.kt 一致，兩邊要一起改。
// 只看小任務有沒有做到，不看吃多少、也不看體重。拿到的點數不會收回，只用來換遊戲裡的東西。
import { BOSS_POINTS, GEAR, isBoss, ITEMS, myStats, ULTS, WIN_POINTS } from './battle.js'

export const PER_QUEST = 10
export const FULL_DAY = 40
export const LOOK_BACK_DAYS = 6
/** 每種道具最多帶幾個。 */
export const BAG_MAX = 9
const ALL = 'all'

const GAME = { bonus: 0, spent: 0, items: {}, gear: [], worn: null, stage: 0, wonDay: 0, won: 0, claimed: [], ults: {} }
/** 第一次用：以前全部完成的日子補點數。 */
export const startRewards = (today, questDays) => ({ start: today, past: questDays.filter((d) => d < today).length, earned: {}, ...GAME })
/** 舊版是換自己訂的獎勵；現在改成遊戲道具，換掉的點數都還回來。 */
export const upgrade = ({ start, past, earned, ...s }) => ({ start, past, earned, ...Object.fromEntries(Object.entries(GAME).map(([k, v]) => [k, s[k] ?? v])) })

export const pointsOf = (s) => s.past * FULL_DAY + Object.values(s.earned).reduce((n, ids) => n + ids.length, 0) * PER_QUEST + s.bonus - s.spent
export const earnedOn = (s, day) => (s.earned[day]?.length ?? 0) * PER_QUEST

/** 記下那天完成的小任務；沒有新的就原封不動。 */
export function settle(s, day, quests) {
  if (day < s.start) return s
  const done = quests.filter((q) => q.done).map((q) => q.id)
  const before = s.earned[day] ?? []
  const after = [...new Set([...before, ...done, ...(quests.length && done.length === quests.length ? [ALL] : [])])]
  return after.length === before.length ? s : { ...s, earned: { ...s.earned, [day]: after } }
}

const count = (s, id) => Object.values(s.earned).filter((ids) => ids.includes(id)).length
export const waterDays = (s) => s.past + count(s, 'water')
export const mealQuests = (s) => s.past * 2 + count(s, 'breakfast') + count(s, 'two_meals')
export const statsOf = (s) => myStats(waterDays(s), mealQuests(s))

/** 今天還能過幾關：每天 1 關，完成一件小任務多 1 關。輸了不算。 */
export const chances = (s, day) => Math.max(0, 1 + (s.earned[day] ?? []).filter((i) => i !== ALL).length - (s.wonDay === day ? s.won : 0))
export const stagePoints = (stage) => (isBoss(stage) ? BOSS_POINTS : WIN_POINTS)
/** 過了現在這一關。 */
export function clearStage(s, day) {
  if (!chances(s, day)) return s
  const stage = s.stage + 1
  return { ...s, stage, bonus: s.bonus + stagePoints(stage), wonDay: day, won: (s.wonDay === day ? s.won : 0) + 1 }
}

/** 點數不夠、帶滿了就不動。 */
export function buyItem(s, item) {
  const { price } = ITEMS[item]
  const have = s.items[item] ?? 0
  return price > pointsOf(s) || have >= BAG_MAX ? s : { ...s, spent: s.spent + price, items: { ...s.items, [item]: have + 1 } }
}
/** 買了就直接戴上。 */
export function buyGear(s, gear) {
  const { price } = GEAR[gear]
  return price > pointsOf(s) || s.gear.includes(gear) ? s : { ...s, spent: s.spent + price, gear: [...s.gear, gear], worn: gear }
}
/** 帶哪個絕招；等級不夠就先用第一個。 */
export const ultOf = (s, pet, level) => { const i = s.ults[pet] ?? 0; return ULTS[i]?.level <= level ? i : 0 }
export const equip = (s, pet, i) => ({ ...s, ults: { ...s.ults, [pet]: i } })
export const wear = (s, gear) => (gear === null || s.gear.includes(gear) ? { ...s, worn: gear } : s)
export const spendItem = (s, item) => (s.items[item] > 0 ? { ...s, items: { ...s.items, [item]: s.items[item] - 1 } } : s)

/** 官方寄來的信，新的放最前面；每封附一份禮物，領過的 id 記在 claimed。 */
export const MOCHI_EGG = 'mochi_egg'
export const MAILS = [
  { id: MOCHI_EGG, title: '送你一顆寵物蛋', text: '謝謝你在這裡好好記錄生活。這顆蛋送給你，領了之後想什麼時候孵都可以。' },
]
export const newMail = (s) => MAILS.filter((m) => !s.claimed.includes(m.id)).length
export const claim = (s, id) => (s.claimed.includes(id) || !MAILS.some((m) => m.id === id) ? s : { ...s, claimed: [...s.claimed, id] })

/** 備份檔裡的內容對不對；舊版備份沒有對戰的欄位。 */
export function validRewards(s) {
  const whole = (v) => Number.isInteger(v) && v >= 0
  const optional = (v, ok) => v === undefined || ok(v)
  return whole(s?.start) && whole(s.past) && !!s.earned && typeof s.earned === 'object'
    && Object.values(s.earned).every((ids) => Array.isArray(ids) && ids.every((i) => typeof i === 'string'))
    && ['bonus', 'spent', 'stage', 'wonDay', 'won'].every((k) => optional(s[k], whole))
    && optional(s.items, (o) => !!o && typeof o === 'object' && Object.entries(o).every(([k, n]) => Object.hasOwn(ITEMS, k) && whole(n)))
    && optional(s.gear, (l) => Array.isArray(l) && l.every((g) => Object.hasOwn(GEAR, g)))
    && optional(s.claimed, (l) => Array.isArray(l) && l.every((i) => typeof i === 'string'))
    && (s.worn == null || Object.hasOwn(GEAR, s.worn))
}

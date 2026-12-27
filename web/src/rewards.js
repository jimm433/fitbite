// 獎勵點數：完成小任務拿點數，換自己訂的獎勵。規則和 Android 版的 Rewards.kt 一致。
// 只看小任務有沒有做到，不看吃多少、也不看體重。拿到的點數不會收回。
export const PER_QUEST = 10
export const FULL_DAY = 40
export const LOOK_BACK_DAYS = 6
export const TITLE_MAX = 20
export const COSTS = [100, 300, 500, 1000]
export const IDEAS = ['看一場電影', '買一本書', '泡個熱水澡', '去按摩', '買件新衣服', '睡到自然醒']
const ALL = 'all'

/** 第一次用：以前全部完成的日子補點數。 */
export const startRewards = (today, questDays) => ({ start: today, past: questDays.filter((d) => d < today).length, earned: {}, list: [], redeemed: [] })
export const pointsOf = (s) => s.past * FULL_DAY + Object.values(s.earned).reduce((n, ids) => n + ids.length, 0) * PER_QUEST - s.redeemed.reduce((n, r) => n + r.cost, 0)
export const earnedOn = (s, day) => (s.earned[day]?.length ?? 0) * PER_QUEST
/** 點數已經夠換的獎勵裡，最貴的那個。 */
export const readyReward = (s) => s.list.filter((r) => r.cost <= pointsOf(s)).sort((a, b) => b.cost - a.cost)[0] ?? null

/** 記下那天完成的小任務；沒有新的就原封不動。 */
export function settle(s, day, quests) {
  if (day < s.start) return s
  const done = quests.filter((q) => q.done).map((q) => q.id)
  const before = s.earned[day] ?? []
  const after = [...new Set([...before, ...done, ...(quests.length && done.length === quests.length ? [ALL] : [])])]
  return after.length === before.length ? s : { ...s, earned: { ...s.earned, [day]: after } }
}

export const cleanTitle = (text) => [...text.trim().replace(/\s+/g, ' ')].slice(0, TITLE_MAX).join('')
const nextId = (list) => Math.max(0, ...list.map((r) => r.id)) + 1
export function saveReward(s, id, text, cost) {
  const title = cleanTitle(text)
  if (!title || !(cost > 0)) return s
  return { ...s, list: id == null ? [...s.list, { id: nextId(s.list), title, cost }] : s.list.map((r) => (r.id === id ? { id, title, cost } : r)) }
}
export const removeReward = (s, id) => ({ ...s, list: s.list.filter((r) => r.id !== id) })
/** 點數不夠時不動。 */
export function redeem(s, id, day) {
  const r = s.list.find((x) => x.id === id)
  if (!r || r.cost > pointsOf(s)) return s
  return { ...s, redeemed: [...s.redeemed, { id: nextId(s.redeemed), title: r.title, cost: r.cost, day }] }
}
export const undoRedeem = (s, id) => ({ ...s, redeemed: s.redeemed.filter((r) => r.id !== id) })
export const daysFor = (cost) => Math.ceil(cost / FULL_DAY)

/** 備份檔裡的內容對不對。 */
export function validRewards(s) {
  const num = Number.isFinite
  const item = (r) => num(r?.id) && typeof r.title === 'string' && num(r.cost) && r.cost > 0
  return num(s?.start) && num(s.past) && Array.isArray(s.list) && s.list.every(item) && Array.isArray(s.redeemed) && s.redeemed.every((r) => item(r) && num(r.day))
    && !!s.earned && typeof s.earned === 'object' && Object.values(s.earned).every((ids) => Array.isArray(ids) && ids.every((i) => typeof i === 'string'))
}

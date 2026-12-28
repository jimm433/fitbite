// 官方活動：EGG 做滿幾件平常的每日小任務送一顆寵物蛋、BOSS 打贏大魔王拿點數、DOUBLE 小任務點數加倍。規則和 Android 版的 PetEvent.kt 一致，兩邊要一起改。
// 內容寫在 public/events.json，App 和網頁版都從那裡讀。
import { FIGHTERS } from './battle.js'
import { HATS, PRIZE_HATS } from './domain.js'
import { ALL, EGG_POOL, EGG_PRICE, EVENT_POINTS, FROM_EGG, gotEgg, rollEgg } from './rewards.js'

/** 不認得的夥伴、玩法（要更新程式才有）和寫壞的活動略過；整份讀不懂就是 null。start、end 是第一天和最後一天。 */
export function parseEvents(data) {
  if (!Array.isArray(data?.events)) return null
  return data.events.flatMap((e) => {
    const start = Date.parse(`${e?.start}T00:00:00Z`) / 864e5
    const kind = e?.kind ?? 'EGG'
    const plays = kind === 'EGG' ? e?.tasks >= 1 && FROM_EGG.includes(e.pet) : ['BOSS', 'DOUBLE'].includes(kind) && Object.hasOwn(FIGHTERS, e.pet)
    const ok = plays && Number.isInteger(start) && e.days >= 1 && [e.id, e.title, e.text].every((t) => typeof t === 'string')
    return ok ? [{ id: e.id, kind, pet: e.pet, title: e.title, text: e.text, start, end: start + e.days - 1, tasks: e.tasks ?? 0, hat: PRIZE_HATS.includes(e.hat) ? e.hat : null }] : []
  })
}
export const isOn = (e, day) => day >= e.start && day <= e.end
/** 活動期間完成了幾件；全部完成的加分不算一件。 */
export const progress = (e, s) => Math.min(e.tasks, Object.entries(s.earned).reduce((n, [day, ids]) => n + (isOn(e, +day) ? ids.filter((i) => i !== ALL).length : 0), 0))
/** 做滿了就一直可以領，活動結束也不會收回。 */
export const canClaim = (e, s) => e.kind === 'EGG' && !s.claimed.includes(e.id) && progress(e, s) >= e.tasks
export const isShown = (e, s, today) => isOn(e, today) || canClaim(e, s) || s.claimed.includes(e.id)
/** 獎勵已經拿到，不用再提醒。 */
const isDone = (e, s) => s.claimed.includes(e.id)
const seenId = (e) => `seen_${e.id}`
/** 要不要亮紅點：可以領了，或是新活動還沒看過。 */
export const isFresh = (e, s, today) => canClaim(e, s) || (isOn(e, today) && !s.claimed.includes(seenId(e)) && !isDone(e, s))
/** 活動的蛋孵得出 e.pet；已經有牠了就改送驚喜蛋，全部都有了就送換一顆蛋的點數。 */
export function claimEgg(s, e, pool = EGG_POOL, luck = Math.random) {
  if (!canClaim(e, s)) return s
  const pet = gotEgg(s, e.pet) ? rollEgg(s, pool, luck) : e.pet
  const got = { ...s, claimed: [...s.claimed, e.id] }
  return pet ? { ...got, eggs: [...s.eggs, pet] } : { ...got, bonus: s.bonus + EGG_PRICE }
}
/** 打贏大魔王拿到什麼。 */
export const prizeOf = (e) => `${EVENT_POINTS} 點${e.hat ? `和${HATS[e.hat][0]}` : ''}`
/** 打贏活動的大魔王，點數只有第一次才有；以前打贏時還沒有帽子的，再打贏一次就補上。 */
export function beatEvent(s, e) {
  if (e.kind !== 'BOSS') return s
  const won = e.hat && !s.hats.includes(e.hat) ? { ...s, hats: [...s.hats, e.hat] } : s
  return s.claimed.includes(e.id) ? won : { ...won, claimed: [...s.claimed, e.id], bonus: s.bonus + EVENT_POINTS }
}
/** 記下到今天為止有加倍活動的日子；晚點才讀到活動也補得回來。 */
export function doubleDays(s, events, today) {
  const days = new Set(s.doubled)
  for (const e of events) if (e.kind === 'DOUBLE') for (let d = Math.max(e.start, s.start); d <= Math.min(e.end, today); d++) days.add(d)
  return days.size === s.doubled.length ? s : { ...s, doubled: [...days] }
}
/** 看過信箱，新活動就不再提醒。 */
export function see(s, events, today) {
  const seen = events.filter((e) => isOn(e, today)).map(seenId).filter((i) => !s.claimed.includes(i))
  return seen.length ? { ...s, claimed: [...s.claimed, ...seen] } : s
}

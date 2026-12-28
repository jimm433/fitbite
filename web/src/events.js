// 官方活動：期間內完成幾件平常的每日小任務，就送一顆寵物蛋。規則和 Android 版的 PetEvent.kt 一致，兩邊要一起改。
// 內容寫在 public/events.json，App 和網頁版都從那裡讀。
import { ALL, FROM_EGG } from './rewards.js'

/** 不認得的夥伴（要更新程式才有）和寫壞的活動略過；整份讀不懂就是 null。start、end 是第一天和最後一天。 */
export function parseEvents(data) {
  if (!Array.isArray(data?.events)) return null
  return data.events.flatMap((e) => {
    const start = Date.parse(`${e?.start}T00:00:00Z`) / 864e5
    const ok = Number.isInteger(start) && e.days >= 1 && e.tasks >= 1 && FROM_EGG.includes(e.pet) && [e.id, e.title, e.text].every((t) => typeof t === 'string')
    return ok ? [{ id: e.id, pet: e.pet, title: e.title, text: e.text, start, end: start + e.days - 1, tasks: e.tasks }] : []
  })
}
const gotEgg = (s, pet) => s.eggs.includes(pet) || s.hatched.includes(pet)
export const isOn = (e, day) => day >= e.start && day <= e.end
/** 活動期間完成了幾件；全部完成的加分不算一件。 */
export const progress = (e, s) => Math.min(e.tasks, Object.entries(s.earned).reduce((n, [day, ids]) => n + (isOn(e, +day) ? ids.filter((i) => i !== ALL).length : 0), 0))
/** 做滿了就一直可以領，活動結束也不會收回。 */
export const canClaim = (e, s) => !gotEgg(s, e.pet) && progress(e, s) >= e.tasks
export const isShown = (e, s, today) => isOn(e, today) || canClaim(e, s) || s.claimed.includes(e.id)
const seenId = (e) => `seen_${e.id}`
/** 要不要亮紅點：可以領了，或是新活動還沒看過。 */
export const isFresh = (e, s, today) => canClaim(e, s) || (isOn(e, today) && !s.claimed.includes(seenId(e)) && !gotEgg(s, e.pet))
export const claimEgg = (s, e) => (canClaim(e, s) ? { ...s, claimed: [...s.claimed, e.id], eggs: [...s.eggs, e.pet] } : s)
/** 看過信箱，新活動就不再提醒。 */
export function see(s, events, today) {
  const seen = events.filter((e) => isOn(e, today)).map(seenId).filter((i) => !s.claimed.includes(i))
  return seen.length ? { ...s, claimed: [...s.claimed, ...seen] } : s
}

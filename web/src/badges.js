// 成就徽章：和 Android 版 Achievements 同名同條件，只放網頁版拿得到的。只獎勵持續記錄和關心朋友，不看吃多吃少。
import { MAIN_MEALS } from './domain.js'

const LIST = [
  ['第一口', '記下第一筆飲食', 'entries', 1], ['好的開始', '累積記錄 3 天', 'days', 3], ['一週不間斷', '連續記錄 7 天', 'run', 7],
  ['早餐好朋友', '有 7 天記錄早餐', 'breakfasts', 7], ['量體重', '記錄體重 4 次', 'weighs', 4], ['打聲招呼', '送出第一個好友互動', 'sent', 1],
  ['第一位好友', '加入第一位好友', 'friends', 1], ['兩週習慣', '連續記錄 14 天', 'run', 14], ['記錄達人', '累積 100 筆飲食', 'entries', 100],
  ['任務達人', '有 7 天完成所有每日小任務', 'quests', 7], ['好友啦啦隊', '送出 30 次好友互動', 'sent', 30], ['三五好友', '同時有 3 位好友', 'friends', 3], ['好好吃飯', '有 7 天早午晚餐都有記錄', 'threeMeals', 7],
  ['一個月', '連續記錄 30 天', 'run', 30], ['穩定追蹤', '記錄體重 12 次', 'weighs', 12], ['百日紀錄', '累積記錄 100 天', 'days', 100],
  ['暖心朋友', '送出 100 次好友互動', 'sent', 100], ['熱鬧小隊', '同時有 8 位好友', 'friends', 8], ['百日不間斷', '連續記錄 100 天', 'run', 100],
  ['三餐規律', '有 30 天早午晚餐都有記錄', 'threeMeals', 30], ['一整年', '累積記錄 365 天', 'days', 365],
]
/** 最長連續天數，中間不能斷。 */
export function longestRun(days) {
  let best = 0
  for (const d of days) {
    if (days.has(d - 1)) continue
    let n = 1
    while (days.has(d + n)) n++
    best = Math.max(best, n)
  }
  return best
}
export function badges({ diary, weights, social, quests = [] }) {
  const meals = new Map()
  for (const e of diary) meals.set(e.day, (meals.get(e.day) ?? new Set()).add(e.meal))
  const count = (test) => [...meals.values()].filter(test).length
  const stats = {
    entries: diary.length, days: meals.size, run: longestRun(new Set(meals.keys())), weighs: Object.keys(weights).length,
    breakfasts: count((m) => m.has('BREAKFAST')), threeMeals: count((m) => MAIN_MEALS.every((x) => m.has(x))),
    quests: quests.length, sent: social.sent, friends: social.friends,
  }
  return LIST.map(([title, text, key, goal]) => ({ title, text, goal, current: Math.min(stats[key], goal), unlocked: stats[key] >= goal }))
}

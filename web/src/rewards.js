// 小任務點數與對戰進度。規則和 Android 版的 Rewards.kt 一致，兩邊要一起改。
// 只看小任務有沒有做到，不看吃多少、也不看體重。拿到的點數不會收回，只用來換遊戲裡的東西。
import { COATS, PRIZE_HATS, RARITIES, rarityOf } from './domain.js'
import { BOSS_POINTS, FIGHTERS, GEAR, isBoss, ITEMS, myStats, TEAM_POINTS, TEAM_SIZE, ULTS, WIN_POINTS } from './battle.js'

export const PER_QUEST = 10
export const FULL_DAY = 40
export const LOOK_BACK_DAYS = 6
/** 每種道具最多帶幾個。 */
export const BAG_MAX = 9
/** 抽一次異色要幾點。只能用點數，沒抽過的機會都一樣，抽過的不會再出現。 */
export const COAT_PRICE = 200
/** 第一次打贏活動的大魔王拿幾點。 */
export const EVENT_POINTS = 50
export const ALL = 'all'
/** 只能從蛋裡孵出來的夥伴。 */
export const FROM_EGG = ['MOCHI']
/** 驚喜蛋會孵出誰；糯糯是信箱送的，不用抽。 */
export const EGG_POOL = FROM_EGG.filter((p) => p !== 'MOCHI')
/** 換一顆驚喜蛋要幾點。只能用點數，孵過的不會再出現。 */
export const EGG_PRICE = 300

/** doubled 是點數加倍的日子；記下來就一直算兩倍，活動結束也不收回。 */
const GAME = { doubled: [], bonus: 0, spent: 0, items: {}, gear: [], worn: null, stage: 0, stars: {}, claimed: [], coats: [], hats: [], eggs: [], hatched: [], ults: {}, team: [], teams: 0 }
/** 第一次用：以前全部完成的日子補點數。 */
export const startRewards = (today, questDays) => ({ start: today, past: questDays.filter((d) => d < today).length, earned: {}, ...GAME })
/** 舊版是換自己訂的獎勵；現在改成遊戲道具，換掉的點數都還回來。更早只有第一顆蛋，[born] 是那顆孵了沒。 */
export function upgrade({ start, past, earned, ...s }, born = false) {
  const first = s.eggs || !s.claimed?.includes(MOCHI_EGG) ? {} : { [born ? 'hatched' : 'eggs']: ['MOCHI'] }
  return { start, past, earned, ...Object.fromEntries(Object.entries(GAME).map(([k, v]) => [k, s[k] ?? first[k] ?? v])) }
}

export const pointsOf = (s) => s.past * FULL_DAY + Object.keys(s.earned).reduce((n, day) => n + earnedOn(s, +day), 0) + s.bonus - s.spent
export const perQuest = (s, day) => (s.doubled.includes(day) ? PER_QUEST * 2 : PER_QUEST)
export const earnedOn = (s, day) => (s.earned[day]?.length ?? 0) * perQuest(s, day)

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

export const stagePoints = (stage) => (isBoss(stage) ? BOSS_POINTS : WIN_POINTS)
/** 記下過了第 [stage] 關和拿到的星星；點數只有第一次過關才有。 */
export function clearStage(s, stage, stars) {
  if (stage > s.stage + 1 || !stars[0]) return s
  const first = stage === s.stage + 1
  const mask = stars.reduce((m, on, i) => (on ? m | (1 << i) : m), s.stars[stage] ?? 0)
  return { ...s, stage: Math.max(s.stage, stage), bonus: s.bonus + (first ? stagePoints(stage) : 0), stars: { ...s.stars, [stage]: mask } }
}
/** 第 [stage] 關的三顆星拿到了沒。 */
export const starsAt = (s, stage) => [0, 1, 2].map((i) => ((s.stars[stage] ?? 0) >> i) & 1)
export const starCount = (s) => Object.keys(s.stars).reduce((n, k) => n + starsAt(s, k).filter(Boolean).length, 0)

/** 三對三：打贏第 [n] 支隊伍，點數只有第一次才有。 */
export const clearTeam = (s, n) => (n === s.teams + 1 ? { ...s, teams: n, bonus: s.bonus + TEAM_POINTS } : s)
/** 上場的三隻：先照選過的，不夠就從 [pets] 前面補。 */
export const teamOf = (s, pets) => [...new Set([...s.team.filter((p) => pets.includes(p)), ...pets])].slice(0, TEAM_SIZE)
/** 第 [at] 個位置換成 [pet]；已經在隊裡就兩隻對調。 */
export const putInTeam = (team, at, pet) => team.map((p, i) => (i === at ? pet : p === pet ? team[at] : p))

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
const coatsLeft = (s) => Object.keys(COATS).filter((c) => !s.coats.includes(c))
export const canDraw = (s) => pointsOf(s) >= COAT_PRICE && coatsLeft(s).length > 0
/** 抽一隻還沒有的異色；[luck] 是 0 到 1。點數不夠或都有了就不動。 */
export function drawCoat(s, luck = Math.random()) {
  const left = coatsLeft(s)
  return canDraw(s) ? { ...s, spent: s.spent + COAT_PRICE, coats: [...s.coats, left[Math.floor(luck * left.length)]] } : s
}
/** 學會了沒：夥伴等級到了，或闖關的星星夠了。 */
export const knows = (s, i, level) => i < ULTS.length && (ULTS[i].level <= level || starCount(s) >= ULTS[i].stars)
/** 帶哪個絕招；等級不夠就先用第一個。 */
export const ultOf = (s, pet, level) => { const i = s.ults[pet] ?? 0; return knows(s, i, level) ? i : 0 }
export const equip = (s, pet, i) => ({ ...s, ults: { ...s.ults, [pet]: i } })
export const wear = (s, gear) => (gear === null || s.gear.includes(gear) ? { ...s, worn: gear } : s)
export const spendItem = (s, item) => (s.items[item] > 0 ? { ...s, items: { ...s.items, [item]: s.items[item] - 1 } } : s)

/** 官方寄來的信，新的放最前面；每封附一份禮物，領過的 id 記在 claimed。 */
export const MOCHI_EGG = 'mochi_egg'
export const MAILS = [
  { id: MOCHI_EGG, egg: 'MOCHI', title: '送你一顆寵物蛋', text: '謝謝你在這裡好好記錄生活。這顆蛋送給你，領了之後想什麼時候孵都可以。' },
]
export const newMail = (s) => MAILS.filter((m) => !s.claimed.includes(m.id)).length
export function claim(s, id) {
  const mail = MAILS.find((m) => m.id === id)
  return s.claimed.includes(id) || !mail ? s : { ...s, claimed: [...s.claimed, id], eggs: [...s.eggs, mail.egg] }
}
export const gotEgg = (s, pet) => s.eggs.includes(pet) || s.hatched.includes(pet)
const eggsLeft = (s, pool) => pool.filter((p) => !gotEgg(s, p))
/** 還抽得到的稀有度，從常見排到傳說。 */
const kindsOf = (left) => Object.keys(RARITIES).filter((r) => left.some((p) => rarityOf(p) === r))
const chances = (kinds) => kinds.reduce((n, r) => n + RARITIES[r].chance, 0)
/** 驚喜蛋現在的機率（%）[稀有度, 機率]；某個稀有度都有了，就照比例分給剩下的。 */
export const eggOdds = (s, pool = EGG_POOL) => { const kinds = kindsOf(eggsLeft(s, pool)); return kinds.map((r) => [r, (RARITIES[r].chance * 100) / chances(kinds)]) }
/** 先抽稀有度，再從那一種還沒有的裡面抽一隻；都有了就是 null。[luck] 每次給 0 到 1。 */
export function rollEgg(s, pool = EGG_POOL, luck = Math.random) {
  const left = eggsLeft(s, pool)
  const kinds = kindsOf(left)
  if (!kinds.length) return null
  let at = luck() * chances(kinds)
  const kind = kinds.find((r) => (at -= RARITIES[r].chance) < 0)
  const some = left.filter((p) => rarityOf(p) === kind)
  return some[Math.floor(luck() * some.length)]
}
export const canBuyEgg = (s, pool = EGG_POOL) => pointsOf(s) >= EGG_PRICE && eggsLeft(s, pool).length > 0
/** 換一顆驚喜蛋。裡面是誰現在就決定，孵到一半離開也不會變；畫面上要到孵出來才說。 */
export const buyEgg = (s, pool = EGG_POOL, luck = Math.random) => (canBuyEgg(s, pool) ? { ...s, spent: s.spent + EGG_PRICE, eggs: [...s.eggs, rollEgg(s, pool, luck)] } : s)
export const hatch = (s, pet) => (s.eggs.includes(pet) ? { ...s, eggs: s.eggs.filter((p) => p !== pet), hatched: [...s.hatched, pet] } : s)

/** 備份檔裡的內容對不對；舊版備份沒有對戰的欄位。 */
export function validRewards(s) {
  const whole = (v) => Number.isInteger(v) && v >= 0
  const optional = (v, ok) => v === undefined || ok(v)
  return whole(s?.start) && whole(s.past) && !!s.earned && typeof s.earned === 'object'
    && Object.values(s.earned).every((ids) => Array.isArray(ids) && ids.every((i) => typeof i === 'string'))
    && ['bonus', 'spent', 'stage', 'teams'].every((k) => optional(s[k], whole))
    && optional(s.doubled, (l) => Array.isArray(l) && l.every(whole))
    && optional(s.items, (o) => !!o && typeof o === 'object' && Object.entries(o).every(([k, n]) => Object.hasOwn(ITEMS, k) && whole(n)))
    && optional(s.gear, (l) => Array.isArray(l) && l.every((g) => Object.hasOwn(GEAR, g)))
    && optional(s.coats, (l) => Array.isArray(l) && l.every((c) => Object.hasOwn(COATS, c)))
    && optional(s.hats, (l) => Array.isArray(l) && l.every((h) => PRIZE_HATS.includes(h)))
    && ['eggs', 'hatched'].every((k) => optional(s[k], (l) => Array.isArray(l) && l.every((p) => FROM_EGG.includes(p))))
    && optional(s.claimed, (l) => Array.isArray(l) && l.every((i) => typeof i === 'string'))
    && optional(s.team, (l) => Array.isArray(l) && l.every((p) => Object.hasOwn(FIGHTERS, p)))
    && optional(s.stars, (o) => !!o && typeof o === 'object' && Object.values(o).every(whole))
    && (s.worn == null || Object.hasOwn(GEAR, s.worn))
}

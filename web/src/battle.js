// 寵物對戰的規則：屬性、技能、道具與傷害。和 Android 版的 Battle.kt 一致，兩邊要一起改。
// 對戰只算數字，不碰畫面；同樣的種子和選擇一定打出同樣的結果。

/** 屬性一個剋一個：火→草→土→雷→水→火。 */
export const ELEMENTS = {
  FIRE: { name: '火', beats: 'GRASS' },
  GRASS: { name: '草', beats: 'EARTH' },
  EARTH: { name: '土', beats: 'BOLT' },
  BOLT: { name: '雷', beats: 'WATER' },
  WATER: { name: '水', beats: 'FIRE' },
}
export const STRONG = 1.4
export const WEAK = 0.75
export const matchup = (attack, defend) => (ELEMENTS[attack].beats === defend ? STRONG : ELEMENTS[defend].beats === attack ? WEAK : 1)

export const MAX_ENERGY = 5
/** 輔助技能：花費與說明。 */
export const TRAITS = {
  GUARD: { cost: 1, short: '擋住傷害', text: '下一次受到的傷害少 65%' },
  HEAL: { cost: 2, short: '回復體力', text: '回復 28% 體力' },
  FOCUS: { cost: 1, short: '攻擊提升', text: '3 回合內攻擊多 40%' },
  NUMB: { cost: 1, short: '對手變弱', text: '小小打一下，對手 2 回合內攻擊少 35%' },
}
/** 每隻夥伴的屬性、三招（普通、屬性、輔助）和四個絕招，絕招照 ULTS 的順序，一次帶一個。 */
export const FIGHTERS = {
  KAKA: { element: 'WATER', trait: 'HEAL', moves: ['肚肚撞', '溫泉水柱', '泡湯休息'], ults: ['大湧泉', '暖泉擁抱', '水花連打', '卡卡大海嘯'] },
  CAT: { element: 'BOLT', trait: 'NUMB', moves: ['貓貓拳', '靜電毛毛', '呼嚕電波'], ults: ['九命閃電', '貓薄荷時光', '閃電貓步', '萬雷貓王'] },
  SHIBA: { element: 'FIRE', trait: 'FOCUS', moves: ['頭槌', '熱血衝刺', '搖尾打氣'], ults: ['烈焰柴柴', '太陽曬毛', '烈火三連咬', '柴犬流星雨'] },
  PENGUIN: { element: 'WATER', trait: 'GUARD', moves: ['滑冰撞', '冰水噴射', '冰磚牆'], ults: ['南極大浪', '冰涼特飲', '滑壘突擊', '冰河世紀'] },
  BUNNY: { element: 'GRASS', trait: 'HEAL', moves: ['兔子踢', '蘿蔔飛彈', '啃啃青草'], ults: ['月光花海', '花蜜午茶', '蹦蹦連踢', '滿月花神'] },
  BEAR: { element: 'EARTH', trait: 'GUARD', moves: ['熊抱', '落石滾滾', '蜂蜜護甲'], ults: ['大地震', '冬眠補眠', '岩石重拳', '山神之怒'] },
  FOX: { element: 'FIRE', trait: 'NUMB', moves: ['尾巴掃', '狐火', '迷惑眨眼'], ults: ['千狐火雨', '溫暖狐燈', '幻影快攻', '九尾天火'] },
  PANDA: { element: 'GRASS', trait: 'FOCUS', moves: ['翻滾', '竹葉飛刀', '竹林冥想'], ults: ['萬竹齊發', '竹筍大餐', '竹節連打', '翠竹神龍'] },
  MOCHI: { element: 'BOLT', trait: 'GUARD', moves: ['黏黏彈', '麻麻電', '軟Q防護'], ults: ['雷神大麻薯', '奶油充電', '彈彈衝撞', '超級麻糬雷'] },
}
/** 絕招的四種打法。level 是夥伴幾級學會，星星夠了也會；夥伴等級只看記錄了幾天。必殺技一場只能放一次，放完換回第一個絕招。 */
export const ULTS = [
  { level: 1, stars: 0, cost: 5, power: 3.4, short: '威力強大', text: '威力強大的一擊' },
  { level: 2, stars: 10, cost: 4, power: 2.1, short: '打完補血', text: '打出多少傷害，就回復一半的體力' },
  { level: 4, stars: 40, cost: 3, power: 2.4, short: '無視防護', text: '花的能量少，擋住傷害和泡泡盾都沒用' },
  { level: 6, stars: 100, cost: 5, power: 5, short: '一場一次', text: '必殺技，最強的一擊，一場只能放一次' },
]
export const FINAL = 3
export const moveName = (side, i) => (i === 3 ? FIGHTERS[side.pet].ults[side.ult] : FIGHTERS[side.pet].moves[i])
export const moveCost = (side, i) => [0, 2, TRAITS[FIGHTERS[side.pet].trait].cost, ULTS[side.ult].cost][i]
const POWER = [1, 1.8, 0.5]

/** 對戰中用的道具，每回合可以用一個，用了還能出招。 */
export const ITEMS = {
  ORANGE: { name: '元氣橘子', price: 30, short: '回復體力', text: '回復 40% 體力' },
  TEA: { name: '能量茶', price: 40, short: '能量加 3', text: '能量加 3 格' },
  CHILI: { name: '辣椒醬', price: 40, short: '攻擊提升', text: '3 回合內攻擊多 40%' },
  BUBBLE: { name: '泡泡盾', price: 50, short: '擋下一招', text: '完全擋下一次攻擊' },
}
export const ITEMS_PER_BATTLE = 2
/** 買一次就一直有的裝備，一次戴一件。 */
export const GEAR = {
  BRACELET: { name: '暖暖手環', price: 300, text: '體力多 15%' },
  CLIP: { name: '尖尖髮夾', price: 300, text: '攻擊多 10%' },
  BELL: { name: '閃電鈴鐺', price: 400, text: '開場多 2 格能量' },
  CLOVER: { name: '四葉草', price: 500, text: '每回合回復 3% 體力' },
}

/** 五個世界照順序闖，每個 10 關；五個都過了，再來一輪困難的。第 5、10 關是關主。 */
export const WORLDS = [
  { name: '青青草原', element: 'GRASS', foes: ['BUNNY', 'CAT', 'PANDA', 'KAKA', 'BUNNY', 'SHIBA', 'PANDA', 'BEAR', 'BUNNY', 'PANDA'] },
  { name: '浪花海灘', element: 'WATER', foes: ['KAKA', 'PENGUIN', 'BUNNY', 'KAKA', 'PENGUIN', 'CAT', 'KAKA', 'FOX', 'PENGUIN', 'KAKA'] },
  { name: '落日荒漠', element: 'EARTH', foes: ['BEAR', 'SHIBA', 'PANDA', 'BEAR', 'PENGUIN', 'CAT', 'BEAR', 'FOX', 'KAKA', 'BEAR'] },
  { name: '閃電夜原', element: 'BOLT', foes: ['CAT', 'FOX', 'BUNNY', 'CAT', 'PENGUIN', 'BEAR', 'CAT', 'PANDA', 'SHIBA', 'CAT'] },
  { name: '火山之心', element: 'FIRE', foes: ['SHIBA', 'FOX', 'BEAR', 'SHIBA', 'FOX', 'KAKA', 'SHIBA', 'CAT', 'FOX', 'SHIBA'] },
]
export const PER_WORLD = 10
export const LAST_STAGE = WORLDS.length * PER_WORLD * 2
/** 第幾關在哪裡：world 是第幾個世界、at 是裡面第幾關（從 0 算）、hard 是第二輪。 */
export const placeOf = (stage) => ({ world: Math.floor((stage - 1) / PER_WORLD) % WORLDS.length, at: (stage - 1) % PER_WORLD, hard: stage > LAST_STAGE / 2 })
/** 每關的特別規則。 */
export const RULES = {
  CHARGED: { name: '蓄勢待發', text: '對手一開始能量就是滿的' },
  NO_ITEM: { name: '空手上陣', text: '不能用道具' },
  SHIELD: { name: '銅牆鐵壁', text: '對手每 3 回合張開一次防護' },
  LIMIT: { name: '限時挑戰', text: '10 回合內要打贏' },
  REGEN: { name: '越睡越飽', text: '對手每回合回復 4% 體力' },
  DRY: { name: '從零開始', text: '你一開始沒有能量' },
  RAGE: { name: '絕地反擊', text: '對手體力剩一半時，攻擊多 40%' },
}
const TURN_LIMIT = 10
const STAGE_RULES = [null, 'CHARGED', 'NO_ITEM', 'SHIELD', null, 'LIMIT', 'REGEN', 'DRY', 'RAGE', null]
export const BOSS_EVERY = 5
export const isBoss = (stage) => stage % BOSS_EVERY === 0
export const WIN_POINTS = 5
export const BOSS_POINTS = 20
/** 三顆星：打贏、8 回合內、體力剩一半以上。拿過的星星會留著，不用一次拿齊。 */
export const STARS = ['打贏', '8 回合內打贏', '體力剩一半以上']
export const starsOf = (b) => (b.over === 'win' ? [true, b.turn <= 8, b.me.hp * 2 >= b.me.max] : [false, false, false])

/** 體力看喝水達標的天數，攻擊看記錄三餐的小任務次數。 */
export const myStats = (waterDays, mealQuests) => ({ hp: 150 + 3 * Math.min(waterDays, 100), atk: 20 + Math.floor(Math.min(mealQuests, 200) / 5) })
export const friendStats = (level) => ({ hp: 150 + 27 * level, atk: 18 + 3 * level })
export function stageFoe(stage) {
  const { world, at, hard } = placeOf(stage)
  const boss = isBoss(stage)
  const last = at === PER_WORLD - 1
  return {
    pet: WORLDS[world].foes[at], boss, rule: STAGE_RULES[at], field: WORLDS[world].element,
    ult: last ? FINAL : boss ? 1 + (world % 2) : hard ? at % 3 : 0,
    hp: Math.floor((105 + 3.7 * stage) * (boss ? 1.2 : 1)), atk: Math.floor((12 + 0.36 * stage) * (boss ? 1.05 : 1)),
  }
}

/** 活動的大魔王：和打到第 [stage] 關的人差不多強，剛開始玩的人也打得贏。 */
export function eventFoe(pet, stage) {
  const at = Math.min(LAST_STAGE, Math.max(5, stage))
  return { pet, boss: true, field: FIGHTERS[pet].element, ult: FINAL, hp: Math.floor((105 + 3.7 * at) * 1.2), atk: Math.floor((12 + 0.36 * at) * 1.05) }
}

/** 三對三：十支隊伍照順序打，打完再來更強的。最後一隻是隊長。 */
export const TEAM_SIZE = 3
export const TEAMS = [
  { name: '草地好朋友', pets: ['PANDA', 'KAKA', 'BUNNY'] },
  { name: '海灘派對', pets: ['BUNNY', 'PENGUIN', 'KAKA'] },
  { name: '山林守護隊', pets: ['PANDA', 'FOX', 'BEAR'] },
  { name: '夜貓俱樂部', pets: ['PENGUIN', 'MOCHI', 'CAT'] },
  { name: '熱血三人組', pets: ['BEAR', 'FOX', 'SHIBA'] },
  { name: '點心聯盟', pets: ['KAKA', 'BEAR', 'MOCHI'] },
  { name: '冰上冒險隊', pets: ['CAT', 'KAKA', 'PENGUIN'] },
  { name: '竹林道場', pets: ['SHIBA', 'BUNNY', 'PANDA'] },
  { name: '月夜狐火', pets: ['CAT', 'SHIBA', 'FOX'] },
  { name: '五湖四海隊', pets: ['SHIBA', 'BEAR', 'KAKA'] },
]
export const LAST_TEAM = TEAMS.length * 3
export const TEAM_POINTS = 10
export const TEAM_ITEMS = 3
/** 第 [n] 支隊伍（從 1 算）的三隻夥伴。 */
export const teamFoes = (n) => TEAMS[(n - 1) % TEAMS.length].pets.map((pet, i) => ({
  pet, ult: i === TEAM_SIZE - 1 ? FINAL : (n + i) % 3,
  hp: Math.floor((115 + 4.5 * n) * (i === TEAM_SIZE - 1 ? 1.2 : 1)), atk: Math.floor(15 + 0.85 * n),
}))
export const teamField = (n) => FIGHTERS[TEAMS[(n - 1) % TEAMS.length].pets[TEAM_SIZE - 1]].element

// ---- 進行中的對戰 ----
/** mulberry32：回傳 [新種子, 0 到 1 的數]。 */
function roll(seed) {
  const next = (seed + 0x6d2b79f5) | 0
  let t = Math.imul(next ^ (next >>> 15), 1 | next)
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t
  return [next, ((t ^ (t >>> 14)) >>> 0) / 4294967296]
}

const side = (pet, { hp, atk, ult = 0 }, gear) => {
  const max = gear === 'BRACELET' ? Math.floor(hp * 1.15) : hp
  return { pet, ult, max, hp: max, atk: gear === 'CLIP' ? Math.floor(atk * 1.1) : atk, energy: gear === 'BELL' ? 4 : 2, guard: false, bubble: false, focus: 0, numb: 0, gear: gear ?? null }
}

/** [me]、[foe] 是 { pet, hp, atk, ult }，ult 是帶第幾個絕招。對手下一招會先亮出來。 */
export function startBattle(me, foe, seed, gear = null, rule = null) {
  const mine = side(me.pet, me, gear)
  const theirs = side(foe.pet, foe, null)
  if (rule === 'DRY') mine.energy = 0
  if (rule === 'CHARGED') theirs.energy = MAX_ENERGY
  return plan({ seed: seed | 0, turn: 1, me: mine, foe: theirs, bench: [], foes: [], rule, next: 0, items: ITEMS_PER_BATTLE, used: 0, usedNow: false, swapped: false, over: null })
}
/** 三對三：[mine]、[theirs] 的第一隻先上場，其他的在旁邊等。能量整隊共用。 */
export function startTeams(mine, theirs, seed, gear = null) {
  const b = startBattle(mine[0], theirs[0], seed, gear)
  return { ...b, bench: mine.slice(1).map((e) => side(e.pet, e, gear)), foes: theirs.slice(1).map((e) => side(e.pet, e, null)), items: TEAM_ITEMS }
}

/** 決定對手這回合要出什麼。 */
function plan(b) {
  const [seed, r] = roll(b.seed)
  const f = b.foe
  const trait = FIGHTERS[f.pet].trait
  const helps = trait === 'HEAL' ? f.hp < f.max * 0.6 : trait === 'FOCUS' ? f.focus === 0 : trait === 'NUMB' ? b.me.numb === 0 : !f.guard
  let next = 0
  if (f.energy >= moveCost(f, 3)) next = 3
  else if (helps && f.energy >= TRAITS[trait].cost && r < 0.2) next = 2
  else if (f.energy >= 2 && r < 0.55) next = 1
  return { ...b, seed, next }
}

export const canUse = (b, i) => !b.over && b.me.hp > 0 && b.me.energy >= moveCost(b.me, i)
export const canItem = (b) => !b.over && b.me.hp > 0 && b.rule !== 'NO_ITEM' && b.used < b.items && !b.usedNow

/** 用道具，不佔這回合的出招。回傳 [新狀態, 事件]。 */
export function useItem(b, item) {
  if (!canItem(b)) return [b, []]
  const me = { ...b.me }
  const before = me.hp
  if (item === 'ORANGE') me.hp = Math.min(me.max, me.hp + Math.floor(me.max * 0.4))
  if (item === 'TEA') me.energy = Math.min(MAX_ENERGY, me.energy + 3)
  if (item === 'CHILI') me.focus = 3
  if (item === 'BUBBLE') me.bubble = true
  const next = { ...b, me, used: b.used + 1, usedNow: true }
  return [next, [{ type: 'item', who: 'me', item, heal: me.hp - before, after: next }]]
}

/** 換人不佔出招，每回合一次；倒下時不算次數。 */
export const canSwap = (b, i) => !b.over && b.bench[i]?.hp > 0 && (b.me.hp <= 0 || !b.swapped)
/** 和旁邊第 [i] 隻交換：能量跟著隊伍走，身上的效果會消失。 */
function enter(b, who, i) {
  const list = who === 'me' ? 'bench' : 'foes'
  const off = { ...b[who], guard: false, bubble: false, focus: 0, numb: 0 }
  return { ...b, [who]: { ...b[list][i], energy: off.energy }, [list]: b[list].map((x, k) => (k === i ? off : x)) }
}
export function swapIn(b, i) {
  if (!canSwap(b, i)) return [b, []]
  const next = { ...enter(b, 'me', i), swapped: b.swapped || b.me.hp > 0 }
  return [next, [{ type: 'swap', who: 'me', after: next }]]
}

/** [who] 出第 [i] 招；事件裡的 after 是打完那一刻的狀態，畫面照著演。 */
function act(b, who, i, events) {
  const other = who === 'me' ? 'foe' : 'me'
  const a = { ...b[who] }
  const d = { ...b[other] }
  const { element, trait } = FIGHTERS[a.pet]
  a.energy = Math.min(MAX_ENERGY, a.energy - moveCost(a, i) + (i === 0 ? 1 : 0))
  const ult = i === 3 ? a.ult : null
  const event = { type: 'move', who, move: i, ult, name: moveName(a, i), damage: 0, heal: 0, crit: false, match: 1, blocked: false }
  let seed = b.seed
  if (i === 2 && trait === 'GUARD') a.guard = true
  if (i === 2 && trait === 'FOCUS') a.focus = 3
  if (i === 2 && trait === 'HEAL') {
    event.heal = Math.min(a.max - a.hp, Math.floor(a.max * 0.28))
    a.hp += event.heal
  }
  if (i !== 2 || trait === 'NUMB') {
    let r
    ;[seed, r] = roll(seed)
    const spread = 0.92 + 0.16 * r
    ;[seed, r] = roll(seed)
    event.crit = r < 0.1
    event.match = i === 1 || i === 3 ? matchup(element, FIGHTERS[d.pet].element) : 1
    // 快攻型的絕招直接穿過防護，防護會留著。
    const pierce = ult === 2
    event.blocked = d.bubble && !pierce
    const raw = a.atk * (ult === null ? POWER[i] : ULTS[ult].power) * event.match * spread * (event.crit ? 1.5 : 1) * (a.focus > 0 ? 1.4 : 1) * (b.rule === 'RAGE' && who === 'foe' && a.hp * 2 <= a.max ? 1.4 : 1) * (a.numb > 0 ? 0.65 : 1) * (d.guard && !pierce ? 0.35 : 1)
    event.damage = event.blocked ? 0 : Math.min(d.hp, Math.max(1, Math.floor(raw)))
    d.hp -= event.damage
    if (event.blocked) d.bubble = false
    else if (!pierce) d.guard = false
    if (ult === 1) {
      event.heal = Math.min(a.max - a.hp, Math.floor(event.damage / 2))
      a.hp += event.heal
    }
    if (ult === FINAL) a.ult = 0
    if (i === 2 && !event.blocked) d.numb = 2
  }
  // 打完才扣自己的回合數；剛用的這一招不算。
  if (!(i === 2 && trait === 'FOCUS')) a.focus = Math.max(0, a.focus - 1)
  a.numb = Math.max(0, a.numb - 1)
  const next = { ...b, seed, [who]: a, [other]: d }
  const left = who === 'me' ? b.foes : b.bench
  next.over = d.hp <= 0 && left.every((x) => x.hp <= 0) ? (who === 'me' ? 'win' : 'lose') : null
  events.push({ ...event, after: next })
  return next
}

/** 我方出第 [i] 招，接著對手出招、進入下一回合。能量不夠就不動。 */
export function takeTurn(b, i) {
  if (!canUse(b, i)) return [b, []]
  const events = []
  let s = act(b, 'me', i, events)
  if (!s.over && s.foe.hp <= 0) {
    // 對手倒下就換下一隻上來，這回合不出招。
    s = enter(s, 'foe', s.foes.findIndex((x) => x.hp > 0))
    events.push({ type: 'swap', who: 'foe', after: s })
  } else if (!s.over) s = act(s, 'foe', s.next, events)
  if (s.over) return [s, events]
  // 限時的關卡，時間到了就輸。
  if (s.rule === 'LIMIT' && s.turn >= TURN_LIMIT) {
    s = { ...s, over: 'lose' }
    events.push({ type: 'turn', after: s })
    return [s, events]
  }
  const rest = (x) => ({ ...x, energy: Math.min(MAX_ENERGY, x.energy + 1), hp: x.gear === 'CLOVER' && x.hp > 0 ? Math.min(x.max, x.hp + Math.floor(x.max * 0.03)) : x.hp })
  const foe = rest(s.foe)
  if (s.rule === 'REGEN') foe.hp = Math.min(foe.max, foe.hp + Math.floor(foe.max * 0.04))
  if (s.rule === 'SHIELD' && (s.turn + 1) % 3 === 0) foe.guard = true
  s = plan({ ...s, turn: s.turn + 1, me: rest(s.me), foe, usedNow: false, swapped: false })
  events.push({ type: 'turn', after: s })
  return [s, events]
}

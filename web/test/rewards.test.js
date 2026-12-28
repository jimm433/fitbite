import test from 'node:test'
import assert from 'node:assert/strict'
import { quests } from '../src/advice.js'
import { COATS, changeLook, lookName, lookOf } from '../src/domain.js'
import { BAG_MAX, buyEgg, buyGear, buyItem, claim, clearStage, drawCoat, EGG_PRICE, eggOdds, equip, hatch, MOCHI_EGG, newMail, pointsOf, rollEgg, settle, spendItem, starCount, startRewards, statsOf, ultOf, upgrade, validRewards, wear } from '../src/rewards.js'

const list = (meals, waterDone) => quests({ entries: meals.map((meal) => ({ meal })), waterDone, hasFriends: false })
const full = list(['BREAKFAST', 'LUNCH'], true)
const day = 20000

test('點數：一件 10 點、全部完成再加 10 點，不會重複或收回', () => {
  const one = settle(startRewards(day, []), day, list(['BREAKFAST'], false))
  assert.equal(pointsOf(one), 10)
  const all = settle(one, day, full)
  assert.equal(pointsOf(all), 40)
  assert.equal(settle(all, day, list([], false)), all)
})
test('以前全部完成的日子補一次', () => {
  const s = startRewards(day, [day - 5, day - 1, day])
  assert.equal(pointsOf(s), 80)
  assert.equal(settle(s, day - 1, full), s)
})
test('道具扣點、有上限；裝備買一次就戴上', () => {
  const s = startRewards(day, Array.from({ length: 10 }, (_, i) => i)) // 400 點
  const one = buyItem(s, 'ORANGE')
  assert.equal(pointsOf(one), 370)
  assert.equal(one.items.ORANGE, 1)
  assert.equal(spendItem(one, 'ORANGE').items.ORANGE, 0)
  assert.equal(spendItem(one, 'TEA'), one)
  let full = s
  for (let i = 0; i < 20; i++) full = buyItem(full, 'ORANGE')
  assert.equal(full.items.ORANGE, BAG_MAX)
  const geared = buyGear(s, 'CLIP')
  assert.equal(geared.worn, 'CLIP')
  assert.equal(pointsOf(geared), 100)
  assert.equal(buyGear(geared, 'CLIP'), geared)
  assert.equal(buyGear(geared, 'BELL'), geared)
  assert.equal(wear(geared, 'BELL'), geared)
  assert.equal(wear(geared, null).worn, null)
})
test('闖關：不限次數，點數只給第一次，星星會累積', () => {
  let s = clearStage(startRewards(day, []), 1, [true, true, false])
  assert.deepEqual([s.stage, pointsOf(s), starCount(s)], [1, 5, 2])
  s = clearStage(s, 1, [true, false, true])
  assert.deepEqual([s.stage, pointsOf(s), starCount(s)], [1, 5, 3])
  assert.equal(clearStage(s, 3, [true, true, true]), s)
  assert.equal(clearStage(s, 2, [false, false, false]), s)
  for (const n of [2, 3, 4]) s = clearStage(s, n, [true, true, true])
  // 第 5 關是關主。
  assert.equal(pointsOf(clearStage(s, 5, [true, false, false])), pointsOf(s) + 20)
  assert.equal(starCount(s), 12)
  assert.deepEqual([ultOf(equip(s, 'CAT', 1), 'CAT', 1), ultOf(equip(s, 'CAT', 2), 'CAT', 1)], [1, 0])
})
test('喝水加體力、記三餐加攻擊', () => {
  const s = settle(startRewards(day, [1, 2]), day, full)
  assert.deepEqual(statsOf(s), { hp: 159, atk: 21 })
})
test('舊版換掉的點數還回來，備份檢查得過', () => {
  const old = { start: day, past: 3, earned: {}, list: [{ id: 1, title: '看電影', cost: 100 }], redeemed: [{ id: 1, title: '看電影', cost: 100, day }] }
  assert.equal(validRewards(old), true)
  const s = upgrade(old)
  assert.equal(pointsOf(s), 120)
  assert.equal('list' in s, false)
  assert.equal(validRewards(JSON.parse(JSON.stringify(buyItem(s, 'TEA')))), true)
  assert.equal(validRewards({ ...s, items: { NOPE: 1 } }), false)
  assert.equal(validRewards({ ...s, spent: -1 }), false)
})
test('信箱的禮物領一次就好', () => {
  const s = startRewards(day, [])
  assert.equal(newMail(s), 1)
  const got = claim(s, MOCHI_EGG)
  assert.equal(newMail(got), 0)
  assert.equal(claim(got, MOCHI_EGG), got)
  assert.equal(claim(s, 'nope'), s)
  assert.equal(newMail(upgrade({ start: day, past: 0, earned: {} })), 1)
  assert.equal(validRewards(got), true)
  assert.deepEqual(got.eggs, ['MOCHI'])
  const out = hatch(got, 'MOCHI')
  assert.deepEqual([out.eggs, out.hatched], [[], ['MOCHI']])
  assert.equal(hatch(out, 'MOCHI'), out)
  // 以前只記第一顆蛋孵了沒。
  const old = { start: day, past: 0, earned: {}, claimed: [MOCHI_EGG] }
  assert.deepEqual([upgrade(old).eggs, upgrade(old).hatched], [['MOCHI'], []])
  assert.deepEqual([upgrade(old, true).eggs, upgrade(old, true).hatched], [[], ['MOCHI']])
  assert.deepEqual(upgrade(out, true).hatched, ['MOCHI'])
})

test('驚喜蛋：不會重複，機率和寫的一樣', () => {
  const pool = ['CAT', 'BEAR', 'MOCHI']
  const s = { ...startRewards(day, []), past: 30 } // 1200 點，夠換四顆
  assert.deepEqual(eggOdds(s, pool), [['COMMON', (55 * 100) / 85], ['RARE', (30 * 100) / 85]])
  let all = s
  for (let i = 0; i < 5; i++) all = buyEgg(all, pool)
  assert.deepEqual([...all.eggs].sort(), [...pool].sort())
  assert.equal(pointsOf(all), 1200 - 3 * EGG_PRICE)
  assert.deepEqual(eggOdds(all, pool), [])
  const poor = { ...s, past: 7 }
  assert.equal(buyEgg(poor, pool), poor)
  const luck = (...n) => () => n.shift()
  assert.deepEqual([rollEgg(s, pool, luck(0.64, 0)), rollEgg(s, pool, luck(0.65, 0)), rollEgg(s, pool, luck(0, 0.99))], ['CAT', 'MOCHI', 'BEAR'])
})
test('抽異色：不會重複，點數不夠或都有了就不動', () => {
  let s = startRewards(day, Array.from({ length: 21 }, (_, i) => i)) // 840 點
  for (const luck of [0.99, 0, 0.5, 0.99, 0.3]) s = drawCoat(s, luck)
  assert.deepEqual([...s.coats].sort(), Object.keys(COATS).sort())
  assert.equal(pointsOf(s), 40)
  const rich = { ...s, past: 100 }
  assert.equal(drawCoat(rich), rich)
  const poor = startRewards(day, [1, 2, 3, 4])
  assert.equal(drawCoat(poor), poor)
  assert.ok(validRewards(s))
  assert.ok(!validRewards({ ...s, coats: ['NOPE'] }))
  assert.deepEqual(upgrade({ start: day, past: 0, earned: {} }).coats, [])
})
test('換異色：一隻一種樣子，隨時換得回來', () => {
  const coats = changeLook(changeLook([], 'KAKA', 'SNOW'), 'FOX', 'SAKURA')
  assert.equal(lookOf({ mascot: 'KAKA', coats }), 'SNOW')
  assert.equal(lookOf({ mascot: 'KAKA', coats }, 'CAT'), 'CAT')
  assert.equal(lookName('SNOW'), '雪白卡卡')
  assert.deepEqual(changeLook(coats, 'KAKA', 'KAKA'), ['SAKURA'])
  assert.equal(lookOf({ mascot: 'KAKA' }), 'KAKA')
})

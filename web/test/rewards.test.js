import test from 'node:test'
import assert from 'node:assert/strict'
import { quests } from '../src/advice.js'
import { BAG_MAX, buyGear, buyItem, chances, claim, clearStage, MOCHI_EGG, newMail, pointsOf, settle, spendItem, startRewards, statsOf, upgrade, validRewards, wear } from '../src/rewards.js'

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
test('闖關：每天 1 關，完成一件小任務多 1 關，關主給比較多點', () => {
  let s = startRewards(day, [])
  assert.equal(chances(s, day), 1)
  s = clearStage(s, day)
  assert.deepEqual([s.stage, pointsOf(s), chances(s, day)], [1, 5, 0])
  assert.equal(clearStage(s, day), s)
  s = settle(s, day, full)
  assert.equal(chances(s, day), 3)
  s = clearStage(clearStage(clearStage(s, day), day), day)
  assert.equal(chances(s, day + 1), 1)
  assert.equal(pointsOf(clearStage(s, day + 1)), pointsOf(s) + 20)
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
})

import test from 'node:test'
import assert from 'node:assert/strict'
import { quests } from '../src/advice.js'
import { daysFor, pointsOf, readyReward, redeem, removeReward, saveReward, settle, startRewards, undoRedeem, validRewards } from '../src/rewards.js'

const list = (meals, waterDone) => quests({ entries: meals.map((meal) => ({ meal })), waterDone, hasFriends: false })
const day = 20000

test('點數：一件 10 點、全部完成再加 10 點，不會重複或收回', () => {
  const one = settle(startRewards(day, []), day, list(['BREAKFAST'], false))
  assert.equal(pointsOf(one), 10)
  const all = settle(one, day, list(['BREAKFAST', 'LUNCH'], true))
  assert.equal(pointsOf(all), 40)
  assert.equal(settle(all, day, list([], false)), all)
})
test('以前全部完成的日子補一次', () => {
  const s = startRewards(day, [day - 5, day - 1, day])
  assert.equal(pointsOf(s), 80)
  assert.equal(settle(s, day - 1, list(['BREAKFAST', 'LUNCH'], true)), s)
})
test('兌換會扣點，復原會還回來', () => {
  let s = saveReward(startRewards(day, [1, 2, 3]), null, ' 看一場  電影 ', 100)
  s = saveReward(s, null, '去按摩', 300)
  assert.equal(readyReward(s).title, '看一場 電影')
  assert.equal(redeem(s, 2, day), s)
  const used = redeem(s, 1, day)
  assert.equal(pointsOf(used), 20)
  assert.equal(readyReward(used), null)
  assert.equal(pointsOf(removeReward(used, 1)), 20)
  assert.equal(pointsOf(undoRedeem(used, 1)), 120)
  assert.equal(validRewards(JSON.parse(JSON.stringify(used))), true)
  assert.equal(validRewards({ ...used, list: [{}] }), false)
  assert.equal(saveReward(s, null, '  ', 100), s)
  assert.equal(daysFor(1000), 25)
})

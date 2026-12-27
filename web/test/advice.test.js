import test from 'node:test'
import assert from 'node:assert/strict'
import { dailyTarget } from '../src/domain.js'
import * as A from '../src/advice.js'

const profile = { sex: 'FEMALE', birthYear: 1996, heightCm: 162, weightKg: 62, activity: 'MODERATE', goal: 'LOSE', restricted: false }
const today = 20814
const target = dailyTarget(profile).kcal
const eat = (kcal, days = 14) => Array.from({ length: days }, (_, i) => ['LUNCH', 'DINNER'].map((meal) => ({ day: today - 1 - i, meal, kcal: kcal / 2, name: '飯' }))).flat()
const weigh = (before, now) => Object.fromEntries([...[8, 10, 12].map((d) => [today - d, before]), ...[0, 2, 4].map((d) => [today - d, now])])

test('目標調整：掉太快建議多吃，沒變化要照目標吃才建議少吃', () => {
  const base = { profile, today, diary: [] }
  const fast = A.proposeTarget({ ...base, weights: weigh(62, 61) })
  assert.equal(fast.kcal, target + 150)
  assert.equal(dailyTarget({ ...profile, kcalOffset: fast.offset }).kcal, fast.kcal)
  assert.equal(A.proposeTarget({ ...base, weights: weigh(62, 62) }), null)
  assert.equal(A.proposeTarget({ ...base, diary: eat(target), weights: weigh(62, 62) }).delta, -100)
  assert.equal(A.proposeTarget({ ...base, weights: weigh(62, 61), last: today - 3 }), null)
  assert.equal(A.proposeTarget({ ...base, profile: { ...profile, restricted: true }, weights: weigh(62, 61) }), null)
  assert.equal(A.proposeTarget({ ...base, profile: { ...profile, kcalOffset: 300 }, weights: weigh(62, 61) }), null)
})
test('微調也不會低於每日最低熱量', () => {
  assert.ok(dailyTarget({ ...profile, weightKg: 40, activity: 'SEDENTARY', kcalOffset: -300 }).kcal >= 1200)
})
test('吃太少：連續 3 天、每天至少記兩餐', () => {
  assert.equal(A.lowIntake({ profile, today, diary: eat(900) }), 900)
  assert.equal(A.lowIntake({ profile, today, diary: eat(900, 2) }), null)
  assert.equal(A.lowIntake({ profile, today, diary: eat(900).filter((e) => e.meal === 'LUNCH') }), null)
})
test('目標體重進度與小任務', () => {
  const p = A.goalProgress({ start: 64, goal: 60 }, 62)
  assert.deepEqual([p.fraction, p.weeks, p.suggested, p.reached], [0.5, 4, 'LOSE', false])
  assert.equal(A.goalProgress({ start: 64, goal: 60 }, 59.5).reached, true)
  assert.equal(A.goalProgress({ start: 64, goal: 60 }, 66).fraction, 0)
  assert.equal(A.questHeadline(A.quests({ entries: [{ meal: 'BREAKFAST' }], waterDone: true, hasFriends: false })), '今天的小任務 2 / 3')
})
test('匯出：引號、公式開頭都處理好', () => {
  const csv = A.toCsv({ diary: [{ day: today, meal: 'LUNCH', name: '=1+1 "大"', kcal: 500 }, { day: today, meal: 'LUNCH', foodId: 'BP1', grams: 100, name: '漢堡', kcal: 300 }], weights: { [today]: 62.4 }, metrics: { WAIST: { [today]: 78 } } })
  assert.ok(csv.includes('腰圍,2026-12-27,,"78 cm"'))
  assert.ok(csv.startsWith('\uFEFF類型'))
  assert.ok(csv.includes(`飲食,2026-12-27,午餐,"'=1+1 ""大""",,500,,,,,,`))
  assert.ok(csv.includes('"漢堡",,300,'))
  assert.ok(csv.includes('體重,2026-12-27,,"62.4 kg"'))
})

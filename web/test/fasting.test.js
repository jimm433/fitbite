import test from 'node:test'
import assert from 'node:assert/strict'
import * as F from '../src/fasting.js'
import { clock, nextMeal } from '../src/domain.js'

const Y = 2026
const woman = { sex: 'FEMALE', birthYear: Y - 30, heightCm: 160, weightKg: 60, activity: 'LIGHT', goal: 'LOSE' }
const base = F.DEFAULT_ANSWERS
const skipper = { ...base, breakfast: 'NEVER', experience: 'USED' }
const at = (h, m = 0, d = 4) => new Date(2027, 0, d, h, m)
const label = (a, p = woman) => { const { plan } = F.advise(a, p, Y); return plan && `${plan.hours} ${F.planLabel(plan)}` }
const noon = { hours: 16, open: 720 }

test('推薦和 Android 版相同', () => {
  assert.equal(label(base), '12 08:00–20:00')
  assert.equal(label({ ...base, late: 'OFTEN' }), '14 09:00–19:00')
  assert.equal(label({ ...base, late: 'SOMETIMES', breakfast: 'SOMETIMES' }), '14 10:00–20:00')
  assert.equal(label(skipper), '16 12:00–20:00')
  assert.equal(label({ ...skipper, experience: 'NEW' }), '14 10:00–20:00')
  assert.equal(label({ ...skipper, shift: 'ROTATING' }), '12 08:00–20:00')
  assert.equal(label({ ...base, ...F.NIGHT_HOURS, shift: 'NIGHT' }), '12 17:00–05:00')
})
test('不適合的人改三餐規律，有病史的人最多 12 小時', () => {
  assert.equal(label(skipper, { ...woman, birthYear: Y - 17 }), null)
  assert.equal(label(skipper, { ...woman, restricted: true }), null)
  assert.equal(label(skipper, { ...woman, weightKg: 45 }), null)
  for (const c of ['PREGNANT', 'EATING_DISORDER']) assert.equal(label({ ...skipper, conditions: [c] }), null)
  for (const c of ['DIABETES', 'CHRONIC', 'MEDICINE']) {
    const r = F.advise({ ...skipper, conditions: [c] }, woman, Y)
    assert.deepEqual([r.askDoctor, r.plan.hours, r.maxHours], [true, 12, 12])
  }
  assert.equal(F.advise(skipper, { ...woman, birthYear: Y - 65 }, Y).maxHours, 12)
  assert.deepEqual(F.regularMeals(base).map((m) => F.hm(m.minute)), ['08:00', '12:30', '18:30'])
  assert.equal(F.activePlan({ plan: noon, answers: base }, { ...woman, restricted: true }), null)
})
test('倒數與先不斷食', () => {
  const eating = F.nowOf(noon, at(16, 40))
  assert.deepEqual([eating.phase, eating.left, +eating.until], ['EATING', 200, +at(20)])
  assert.equal(F.nowOf(noon, at(20)).phase, 'FASTING')
  const late = F.nowOf(noon, at(23))
  assert.deepEqual([late.phase, late.left], ['FASTING', 780])
  const rest = +late.nextOpen
  assert.equal(rest, +at(12, 0, 5))
  assert.equal(F.nowOf(noon, at(8, 0, 5), rest).phase, 'RESTING')
  assert.equal(F.nowOf(noon, at(12, 0, 5), rest).phase, 'EATING')
  assert.equal(F.nowOf({ hours: 12, open: 1020 }, at(3)).left, 120)
})
test('下一餐跟著時間走', () => {
  const ahead = (t, ...logged) => F.fastingMeals(F.nowOf(noon, t), t, new Set(logged))
  assert.deepEqual(ahead(at(9)), ['LUNCH', 'DINNER'])
  assert.deepEqual(ahead(at(13), 'LUNCH', 'SNACK'), ['DINNER'])
  assert.deepEqual(ahead(at(16)), ['DINNER'])
  assert.deepEqual(ahead(at(21)), [])
  assert.deepEqual(ahead(at(1)), ['LUNCH', 'DINNER'])
  assert.equal(F.fastingMeals(F.nowOf(noon, at(9), +at(12)), at(9), new Set()), null)
  const night = { hours: 12, open: 1020 }
  clock.startHour = 14
  assert.deepEqual(F.fastingMeals(F.nowOf(night, at(2)), at(2), new Set(['BREAKFAST', 'LUNCH'])), ['DINNER'])
  assert.deepEqual(F.fastingMeals(F.nowOf(night, at(6)), at(6), new Set()), [])
  clock.startHour = 0
  const diet = { type: 'ANY', avoid: [], dislikes: [] }
  assert.equal(nextMeal({ foods: [], remaining: 1850, proteinGap: 0, hour: 9, logged: new Set(), diet, day: 1, fasting: ['LUNCH', 'DINNER'], twoMeals: true }).budget, 900)
})
test('備份只收看得懂的內容', () => {
  assert.ok(F.validFasting({ answers: skipper, plan: noon, rest: null }))
  assert.ok(F.validFasting({ answers: null, plan: null, rest: null }))
  assert.ok(!F.validFasting({ plan: { hours: 20, open: 0 } }))
  assert.ok(!F.validFasting({ answers: { ...base, late: '?' } }))
})

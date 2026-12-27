import test from 'node:test'
import assert from 'node:assert/strict'
import { clock, dailyTarget, endTrip, epochDay, routineHour, startTrip, streak, tdee } from '../src/domain.js'

const profile = { sex: 'FEMALE', birthYear: 1996, heightCm: 162, weightKg: 62, activity: 'MODERATE', goal: 'LOSE', restricted: false, kcalOffset: 100 }
test.afterEach(() => { clock.startHour = 0; clock.trips = [] })

test('換日時間：夜班半夜吃的算在同一天，餐別照起床時間算', (t) => {
  t.mock.timers.enable({ apis: ['Date'], now: new Date(2026, 11, 27, 3) })
  const today = epochDay()
  clock.startHour = 4
  assert.equal(epochDay(), today - 1)
  assert.equal(routineHour(3), 3)
  clock.startHour = 14
  assert.equal(epochDay(), today - 1)
  assert.deepEqual([14, 20, 3].map((h) => routineHour(h)), [6, 12, 19])
})
test('旅行：先維持體重，連續天數不中斷也不多算，提早結束算到昨天', () => {
  const today = epochDay()
  const normal = dailyTarget(profile).kcal
  clock.trips = startTrip([], today, 5)
  assert.deepEqual(clock.trips, [[today, today + 4]])
  assert.equal(dailyTarget(profile).kcal, Math.round(tdee(profile)))
  assert.equal(dailyTarget(profile).protein, Math.round(62 * 1.2))
  assert.deepEqual(endTrip([[today - 9, today - 7], [today - 2, today + 2]], today), [[today - 9, today - 7], [today - 2, today - 1]])
  assert.deepEqual(endTrip(clock.trips, today), [])
  clock.trips = []
  assert.equal(dailyTarget(profile).kcal, normal)
  const days = new Set([10, 11, 16, 17])
  assert.equal(streak(days, 17), 2)
  assert.equal(streak(days, 17, [[12, 15]]), 4)
})

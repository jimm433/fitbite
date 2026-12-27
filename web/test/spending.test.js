import test from 'node:test'
import assert from 'node:assert/strict'
import { micros, storeCombos } from '../src/domain.js'
import { spending, tooExpensive } from '../src/plan.js'

test('花費：只算有填價錢的，太貴的看最近一次', () => {
  const e = (day, price, at, foodId = 'A') => ({ day, meal: 'LUNCH', price, at, foodId })
  const diary = [e(10, 200, 5), e(9, 80, 1), e(9, null, 2), e(1, 999, 0, 'B')]
  const s = spending(diary, { today: 10, span: 7, budget: 150 })
  assert.deepEqual([s.total, s.average, s.today, s.days, s.over], [280, 140, 200, 2, 1])
  assert.deepEqual([...tooExpensive(diary, 300)], ['A', 'B'])
  assert.deepEqual([...tooExpensive([e(1, 200, 1), e(2, 90, 2)], 300)], [])
  assert.equal(tooExpensive(diary, null).size, 0)
})
test('微量營養：沒資料是 null，部分有資料要標示', () => {
  const m = micros([{ sodium: 700, sugar: null }, { sodium: 100, sugar: 5 }])
  assert.deepEqual([m.sodium, m.sugar, m.fiber, m.partial], [800, 5, null, true])
})
test('便利商店組合：一主一副，熱量在預算內', () => {
  const f = (id, kcal, protein, category = '超商', name = id) => ({ id, name, category, kcal, protein, serving: 100, source: 'COMMON' })
  const list = storeCombos([f('飯糰', 200, 5), f('三明治', 300, 12), f('茶葉蛋', 75, 7), f('x', 130, 9, '飲料', '無糖豆漿'), f('y', 160, 0, '飲料', '可樂')], 450, 3)
  assert.ok(list.length >= 1)
  for (const c of list) { assert.ok(c.kcal >= 270 && c.kcal <= 450); assert.ok(!c.label.includes('可樂')) }
})

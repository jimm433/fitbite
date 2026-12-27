import assert from 'node:assert/strict'
import { test } from 'node:test'
import * as D from '../src/domain.js'
import { report } from '../src/plan.js'

const blank = D.nutrientTexts()
test('自己填的營養素會加總，沒填的是不知道', () => {
  const n = D.parseNutrients({ ...blank, protein: '30', carb: '80.5', sugar: '0' })
  assert.deepEqual(n, { protein: 30, carb: 80.5, fat: null, sugar: 0, fiber: null, sodium: null })
  const e = D.quickEntry('便當', 700, 'LUNCH', 1, n)
  assert.deepEqual(D.totals([e]), { kcal: 700, protein: 30, carb: 81, fat: 0, partial: { protein: false, carb: false, fat: true } })
  assert.equal(D.missingMacros([e, { ...e, fat: 10 }, { ...e, kcal: 0 }]), 1)
})
test('填錯不能存，沒改的欄位不會被四捨五入', () => {
  assert.equal(D.parseNutrients({ ...blank, fat: '1001' }), null)
  assert.equal(D.parseNutrients({ ...blank, fat: 'abc' }), null)
  const old = { protein: 12.3456, fat: 5 }
  assert.equal(D.parseNutrients(D.nutrientTexts(old), old).protein, 12.3456)
  assert.equal(D.parseNutrients({ ...D.nutrientTexts(old), protein: '' }, old).protein, null)
})
test('店家沒公布的營養素寫成不知道，自己補的只補缺的', () => {
  const tea = { id: 'BPx', name: '奶茶', kcal: 400, protein: null, carb: null, fat: null, sugar: 40, fiber: null, sodium: null, serving: 100 }
  const plain = D.totals([D.entryFor(tea, 100, 'SNACK', 1)])
  assert.equal(D.amount(plain.protein, plain.partial.protein), '—')
  assert.equal(D.amount(30, true), '30+')
  assert.equal(D.amount(0, false), '0')
  const e = D.entryFor(tea, 200, 'SNACK', 1, { protein: 6, sugar: 1 })
  assert.deepEqual([e.protein, e.sugar, e.fat], [6, 80, null])
  assert.equal(D.missingFields(tea).length, 5)
  assert.equal(D.missingFields({ protein: 1, carb: 1, fat: 1 }).length, 0)
})
test('沒填蛋白質的日子不會說蛋白質不足', () => {
  const diary = [7, 8, 9].map((day) => D.quickEntry('早餐', 600, 'BREAKFAST', day))
  const r = report(diary, { today: 10, span: 7, target: { kcal: 1800, protein: 90, carb: 200, fat: 60 }, water: {}, waterGoal: 2000 })
  assert.equal(r.missing, 3)
  assert.deepEqual(r.tips, [])
})

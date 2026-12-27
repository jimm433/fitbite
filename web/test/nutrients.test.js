import assert from 'node:assert/strict'
import { test } from 'node:test'
import * as D from '../src/domain.js'
import { report } from '../src/plan.js'

const blank = D.nutrientTexts()
test('自己填的營養素會加總，沒填的是不知道', () => {
  const n = D.parseNutrients({ ...blank, protein: '30', carb: '80.5', sugar: '0' })
  assert.deepEqual(n, { protein: 30, carb: 80.5, fat: null, sugar: 0, fiber: null, sodium: null })
  const e = D.quickEntry('便當', 700, 'LUNCH', 1, n)
  assert.deepEqual(D.totals([e]), { kcal: 700, protein: 30, carb: 81, fat: 0 })
  assert.equal(D.missingMacros([e, { ...e, fat: 10 }, { ...e, kcal: 0 }]), 1)
})
test('填錯不能存，沒改的欄位不會被四捨五入', () => {
  assert.equal(D.parseNutrients({ ...blank, fat: '1001' }), null)
  assert.equal(D.parseNutrients({ ...blank, fat: 'abc' }), null)
  const old = { protein: 12.3456, fat: 5 }
  assert.equal(D.parseNutrients(D.nutrientTexts(old), old).protein, 12.3456)
  assert.equal(D.parseNutrients({ ...D.nutrientTexts(old), protein: '' }, old).protein, null)
})
test('沒填蛋白質的日子不會說蛋白質不足', () => {
  const diary = [7, 8, 9].map((day) => D.quickEntry('早餐', 600, 'BREAKFAST', day))
  const r = report(diary, { today: 10, span: 7, target: { kcal: 1800, protein: 90, carb: 200, fat: 60 }, water: {}, waterGoal: 2000 })
  assert.equal(r.missing, 3)
  assert.deepEqual(r.tips, [])
})

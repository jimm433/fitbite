import test from 'node:test'
import assert from 'node:assert/strict'
import { isProductCode, parseServing, toFood } from '../src/barcode.js'

test('條碼：長度和檢查碼都要對', () => {
  assert.deepEqual(['4710088412345', '4006381333931', '96385074', '036000291452'].map(isProductCode), [false, true, true, true])
  assert.deepEqual(['4006381333932', '123', '40063813339a1', ''].map(isProductCode), [false, false, false, false])
})
test('條碼：營養標示換算成每 100 g 的食物', () => {
  const f = toFood('4006381333931', { product_name: 'Cookie', 'product_name_zh-TW': '餅乾', brands: '義美,其他', serving_size: '1 包 (45g)', nutriments: { 'energy-kj_100g': 2092, sodium_100g: 0.4, fat_100g: '20' } })
  assert.deepEqual([f.id, f.name, f.alias, f.kcal, f.sodium, f.fat, f.protein, f.serving, f.unit], ['B4006381333931', '餅乾', '義美', 500, 400, 20, null, 45, '份'])
  assert.equal(toFood('1', { nutriments: {} }), null)
  assert.equal(toFood('1', { nutriments: { 'energy-kcal_100g': 5000 } }), null)
  assert.equal(toFood('1', { nutriments: { 'energy-kcal_100g': 0 } }).kcal, 0)
  assert.equal(toFood('1', undefined), null)
  assert.equal(parseServing('30 公克'), 30)
  assert.equal(parseServing(undefined), null)
})

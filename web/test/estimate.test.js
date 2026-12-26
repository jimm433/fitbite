import test from 'node:test'
import assert from 'node:assert/strict'
import { drink, eatOut } from '../src/estimate.js'

test('手搖飲：熱量、名稱與三大營養素加總一致', () => {
  const d = drink({ base: 'FRESH_MILK_TEA', sugar: 'HALF', ice: 'LESS', size: 'LARGE', toppings: ['PEARL'] })
  assert.equal(d.kcal, Math.round((210 + 96) * 1.1 + 150))
  assert.equal(d.name, '珍珠鮮奶茶（大杯・半糖・少冰）')
  assert.ok(Math.abs(d.protein * 4 + d.carb * 4 + d.fat * 9 - d.kcal) < 1)
  assert.equal(drink({ base: 'TEA', sugar: 'NONE', ice: 'NONE', size: 'MEDIUM', toppings: [] }).kcal, 0)
})
test('外食：火鍋湯底另外算，其他種類不受影響', () => {
  const hotpot = { label: '火鍋', entryName: '火鍋', items: [['pork', '豬肉片', '盤', 300, 16, 0, 26], ['soup', '喝湯', '碗', 0, 0, 0, 0]] }
  const e = eatOut(hotpot, { pork: 2, soup: 1 }, 'SPICY')
  assert.equal(e.kcal, 750)
  assert.equal(e.name, '火鍋・麻辣（豬肉片 2 盤、喝湯 1 碗）')
  const buffet = { label: '自助餐', entryName: '自助餐', items: [['fried', '炸物（排骨、雞腿）', '份', 300, 18, 15, 19], ['soup', '湯', '碗', 50, 2, 5, 2]] }
  assert.equal(eatOut(buffet, { fried: 1, soup: 1 }, 'SPICY').kcal, 350)
  assert.equal(eatOut(buffet, { fried: 1 }).name, '自助餐（炸物 1 份）')
})

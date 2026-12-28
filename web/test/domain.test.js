import test from 'node:test'
import assert from 'node:assert/strict'
import * as D from '../src/domain.js'

const Y = 2026
const woman = { sex: 'FEMALE', birthYear: Y - 30, heightCm: 160, weightKg: 60, activity: 'LIGHT', goal: 'LOSE' }
const food = (id, category, kcal, protein, extra = {}) => ({ id, name: id, alias: '', category, kcal, protein, carb: null, fat: null, source: 'TFDA', ...extra })
const ANY = { type: 'ANY', avoid: [], dislikes: [] }

test('基礎代謝與每日目標和 Android 版相同', () => {
  assert.equal(D.bmr(woman, Y), 1289)
  assert.equal(D.bmr({ ...woman, sex: 'MALE' }, Y), 1455)
  assert.ok(Math.abs(D.dailyTarget(woman, Y).kcal - (1289 * 1.375 - 500)) <= 1)
  assert.equal(D.dailyTarget(woman, Y).protein, 96)
})
test('目標不低於安全下限，減重速度有上限', () => {
  const small = { ...woman, heightCm: 150, weightKg: 45, activity: 'SEDENTARY' }
  assert.equal(D.dailyTarget(small, Y).kcal, 1200)
  assert.equal(D.dailyTarget({ ...small, sex: 'MALE' }, Y).kcal, 1500)
  const light = { ...woman, weightKg: 40, activity: 'VERY_ACTIVE' }
  assert.ok(Math.abs(D.dailyTarget(light, Y).kcal - (D.tdee(light, Y) - 440)) <= 1)
})
test('未滿 18 歲與孕期不給減重目標', () => {
  assert.equal(D.effectiveGoal({ ...woman, birthYear: Y - 16 }, Y), 'MAINTAIN')
  assert.equal(D.effectiveGoal({ ...woman, restricted: true }, Y), 'MAINTAIN')
})
test('epoch day 與 Java 相同', () => {
  assert.equal(D.epochDay(new Date(1970, 0, 1, 23, 59)), 0)
  assert.equal(D.epochDay(new Date(2026, 11, 27, 0, 0)), 20814)
  assert.equal(D.epochDay(D.dayToDate(20814)), 20814)
})
test('連續天數有休息日', () => {
  assert.equal(D.streak(new Set([10, 9, 8]), 11), 3)
  assert.equal(D.streak(new Set([10, 8, 7]), 10), 3)
  assert.equal(D.streak(new Set([10, 8, 6]), 10), 2)
  assert.equal(D.streak(new Set([10, 7]), 10), 1)
  assert.equal(D.streak(new Set(), 10), 0)
})
test('下一餐', () => {
  assert.deepEqual(D.mealsAhead(8), ['BREAKFAST', 'LUNCH', 'DINNER'])
  assert.deepEqual(D.mealsAhead(12, new Set(['LUNCH'])), ['DINNER'])
  assert.deepEqual(D.mealsAhead(22), [])
  const rice = food('便當A', '便當', 200, 10, { source: 'COMMON', serving: 250, unit: '個', tags: ['PEANUT'] })
  const args = { foods: [rice], remaining: 1200, proteinGap: 30, hour: 12, logged: new Set(), diet: ANY, day: 1 }
  assert.equal(D.nextMeal(args).budget, 600)
  assert.equal(D.nextMeal(args).meals[0].kcal, 500)
  assert.equal(D.nextMeal({ ...args, diet: { ...ANY, avoid: ['PEANUT'] } }).meals.length, 0)
  const over = D.nextMeal({ ...args, remaining: -200, hour: 18 })
  assert.equal(over.budget, 350)
  assert.ok(over.gentle)
})
test('過敏原從名稱推測', () => {
  assert.ok(D.tagsOf(food('花生糖', '')).has('PEANUT'))
  assert.ok(!D.tagsOf(food('牛奶', '')).has('BEEF'))
  assert.ok(!D.tagsOf(food('豆奶', '')).has('MILK'))
  assert.ok(!D.tagsOf(food('杏鮑菇', '')).has('MOLLUSK'))
  assert.ok(!D.tagsOf(food('牛肉片', '肉類')).has('PORK'))
})
test('搜尋：同名優先、同義詞、錯字', () => {
  const foods = [food('牛奶果', '水果', 60, 1), food('全脂鮮乳', '乳品類', 63, 3), food('牛奶', '乳品類', 63, 3), food('雞胸肉', '肉類', 104, 22)]
  const hits = D.searchFoods(foods, '牛奶').map((f) => f.name)
  assert.equal(hits[0], '牛奶')
  assert.ok(hits.includes('全脂鮮乳'))
  assert.equal(D.searchFoods(foods, '雞胸肋').length, 0)
  assert.equal(D.similarFoods(foods, '雞胸肋')[0].name, '雞胸肉')
})
test('改份量等比例換算', () => {
  const e = D.entryFor(food('x', '', 100, 10), 200, 'LUNCH', 1)
  const r = D.rescale(e, { grams: 100, meal: 'DINNER' })
  assert.deepEqual([r.kcal, r.protein, r.carb, r.meal], [100, 10, null, 'DINNER'])
  const q = D.rescale(D.quickEntry('', 300, 'LUNCH', 1), { kcal: 450, meal: 'LUNCH' })
  assert.equal(q.kcal, 450)
})
test('體重掉太快才提醒', () => {
  assert.equal(D.losingTooFast([[0, 60], [7, 59.8], [14, 59.5]]), null)
  assert.ok(D.losingTooFast([[0, 60], [7, 58.5], [14, 57]]) > 1)
})
test('不認得的裝扮當作沒穿，舊備份沒有裝扮也能用', () => {
  assert.deepEqual(D.outfitOf({ mascot: 'CAT' }), { look: 'CAT', hat: 'NONE', scarf: 'GREEN', prop: 'NONE' })
  assert.deepEqual(D.outfitOf({ mascot: 'FOX', coats: ['SAKURA'], outfit: { hat: 'BERET', scarf: 'X', prop: 'BALL' } }), { look: 'SAKURA', hat: 'BERET', scarf: 'GREEN', prop: 'BALL' })
})
test('昨天回顧只在早上出現，不提熱量', () => {
  assert.equal(D.yesterdayLine(['LUNCH'], true, 12), null)
  assert.equal(D.yesterdayLine(['LUNCH', 'SNACK'], true, 8), '昨天記錄了 1 餐，喝水也達標了，今天也一起加油！')
  assert.equal(D.yesterdayLine([], false, 8), '昨天休息了一天，今天從早餐開始就好')
})

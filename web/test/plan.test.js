import test from 'node:test'
import assert from 'node:assert/strict'
import * as P from '../src/plan.js'

const ANY = { type: 'ANY', avoid: [], dislikes: [] }
const food = (i, category, kcal, tags = []) => ({ id: `C${i}`, name: `${category}${i}`, alias: '', category, kcal, protein: 5, carb: 10, fat: 3, serving: 100, unit: '份', source: 'COMMON', tags })
const foods = [...Array(12)].flatMap((_, i) => [food(i, '早餐', 350 + i * 5), food(i + 20, '便當', 560 + i * 8, i % 2 ? ['PORK'] : [])])
const recipes = [{ name: '番茄炒蛋飯', breakfast: false, kcal: 490, protein: 20, carb: 64, fat: 17, tags: ['EGG'], ingredients: [['雞蛋', '2 顆'], ['番茄', '200 g']], steps: '炒' }]
const base = { start: 20814, target: 1600, style: 'EAT_OUT', foods, recipes, diet: ANY, seed: 7 }

test('七日計畫：排滿 21 餐，同一道菜隔 3 天以上', () => {
  const plan = P.makePlan(base)
  assert.equal(plan.length, 21)
  for (const a of plan) for (const b of plan) if (a !== b && a.name === b.name) assert.ok(Math.abs(a.day - b.day) > 3)
})
test('七日計畫不會排進過敏原，也不動已經吃過的', () => {
  const diet = { ...ANY, avoid: ['PORK'] }
  const kept = [{ id: 'x', day: 20814, meal: 'LUNCH', name: '已經吃的', kcal: 500, done: true }]
  const plan = P.makePlan({ ...base, diet, kept })
  assert.equal(plan.filter((s) => s.day === 20814 && s.meal === 'LUNCH').length, 1)
  assert.ok(plan.filter((s) => s.foodId).every((s) => !foods.find((f) => f.id === s.foodId).tags.includes('PORK')))
  assert.deepEqual(P.makePlan({ ...base, style: 'COOK', diet: { ...ANY, avoid: ['EGG'] } }), [])
})
test('採購清單：同單位相加、扣掉冰箱已有的', () => {
  assert.deepEqual(P.mergeItems([['香蕉', '1 根'], ['香蕉', '半根'], ['香蕉', '2 根']]), [{ name: '香蕉', amount: '3 根＋半根' }])
  assert.deepEqual(P.shoppingFor(recipes, ['牛番茄']).map((l) => l.name), ['雞蛋'])
})
test('報表：平均不含今天，吃太少不算達標', () => {
  const e = (day, kcal, meal = 'LUNCH') => ({ day, kcal, meal, name: '飯', protein: 10, carb: 10, fat: 10 })
  const target = { kcal: 1600, protein: 100, carb: 200, fat: 50 }
  const opts = { today: 100, span: 7, target, water: { 99: 2000 }, waterGoal: 1800 }
  const r = P.report([e(100, 300), e(99, 1600), e(98, 1000), e(97, 1600)], opts)
  assert.equal(r.average, 1400)
  assert.deepEqual([r.inRange, r.tooLow, r.withoutToday, r.water.goalDays], [2, 1, true, 1])
  assert.equal(r.tips.length, 2)
  assert.equal(P.report([], opts), null)
  assert.equal(P.report([e(100, 300)], opts).average, 300)
  assert.equal(P.report([e(99, 1600)], { ...opts, span: 90 }).bars.length, 13)
})

import test from 'node:test'
import assert from 'node:assert/strict'
import { readFile } from 'node:fs/promises'
import * as D from '../src/domain.js'
import { BRANDS } from '../src/fooddata.js'

const ROOT = new URL('../../', import.meta.url)
const kt = await readFile(new URL('core/domain/src/main/kotlin/app/fitbite/core/domain/FoodBrand.kt', ROOT), 'utf8')
const [, ...lines] = (await readFile(new URL('app/src/main/assets/foods_brand.csv', ROOT), 'utf8')).trim().split('\n')
const foods = lines.map((l) => l.match(/("[^"]*"|[^,]*)(,|$)/g).map((c) => c.replace(/,$/, '').replaceAll('"', '')))
  .map(([id, name, alias, category, unit, grams, kcal]) => {
    const serving = +grams || 100
    return { id, name, alias, category, unit, serving, kcal: (+kcal * 100) / serving, source: 'BRAND', tags: [] }
  })
const first = (q) => D.searchFoods(foods, q)[0]?.name

test('品牌清單和 Android 版一致', () => {
  for (const b of BRANDS) for (const text of [b.label, b.prefix, b.note, ...b.aliases]) assert.ok(kt.includes(`"${text}"`), text)
  assert.ok(foods.every((f) => D.brandOf(f)))
})
test('常見打法找得到品牌品項', () => {
  assert.equal(first('711鮪魚御飯糰'), '7-ELEVEN 雙蔬鮪魚飯糰')
  assert.equal(first('麥當勞 大麥克'), '麥當勞 大麥克')
  assert.equal(first('麥當勞大薯'), '麥當勞 薯條（大）')
  assert.ok(first('711 起司熱狗').endsWith('起司熱狗'))
  assert.equal(first('摩斯漢堡'), '摩斯漢堡')
  assert.deepEqual(D.expandTerms('全家福'), [['全家福']])
})
test('現做飲料分杯型冰熱都找得到', () => {
  assert.equal(first('711大杯冰拿鐵'), '7-ELEVEN 大冰拿鐵')
  assert.equal(first('全家大杯冰拿鐵'), '全家 大冰拿鐵')
  assert.equal(first('萊爾富 中杯熱美式'), '萊爾富 中熱美式')
  assert.ok(first('citycafe拿鐵').startsWith('7-ELEVEN '))
  assert.ok(first('711珍奶').endsWith('珍珠奶茶'))
  assert.ok(!D.tagsOf(foods.find((f) => f.name.includes('這不是豬血糕'))).has('PORK'))
})
test('品牌名稱不算成分', () => {
  assert.equal(D.tagsOf(foods.find((f) => f.name === '麥當勞 可口可樂（大）')).size, 0)
  assert.ok(D.tagsOf(foods.find((f) => f.name === '7-ELEVEN 爆汁起司熱狗')).has('PORK'))
})
test('沒有重量的品項只寫份數', () => {
  const whopper = foods.find((f) => f.name === '漢堡王 華堡')
  assert.equal(D.portionText(whopper), '1 個 630 大卡')
  assert.equal(D.amountText(D.entryFor(whopper, 150, 'LUNCH', 1)), '1.5 份')
})

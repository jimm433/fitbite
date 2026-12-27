import test from 'node:test'
import assert from 'node:assert/strict'
import { sparkOf } from '../src/spark.js'

test('火花：兩邊同一天都有傳才算，今天沒續先留著，漏一天就歸零', () => {
  const past = [97, 98, 99]
  assert.deepEqual(sparkOf([...past, 100], [...past, 100], 100), { days: 4, lit: true, shown: true, hint: '今天續上了' })
  assert.equal(sparkOf(past, [...past, 100], 100).hint, '今天傳一則就能續')
  assert.equal(sparkOf([...past, 100], past, 100).hint, '等對方回你就續上')
  assert.equal(sparkOf([97, 98], past, 100).days, 0)
  assert.equal(sparkOf([98, 99], [98, 99], 100).hint, '再連續互傳 1 天就會點亮')
})

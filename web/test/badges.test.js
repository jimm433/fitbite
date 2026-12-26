import test from 'node:test'
import assert from 'node:assert/strict'
import { badges, longestRun } from '../src/badges.js'

test('徽章：連續天數、三餐與好友', () => {
  assert.equal(longestRun(new Set([1, 2, 3, 7, 8])), 3)
  const diary = [...Array(7)].flatMap((_, d) => ['BREAKFAST', 'LUNCH', 'DINNER'].map((meal) => ({ day: d, meal })))
  const list = badges({ diary, weights: { 1: 60 }, social: { sent: 0, friends: 3 } })
  const open = list.filter((b) => b.unlocked).map((b) => b.title)
  assert.deepEqual(open, ['第一口', '好的開始', '一週不間斷', '早餐好朋友', '第一位好友', '三五好友', '好好吃飯'])
  assert.equal(new Set(list.map((b) => b.title)).size, list.length)
})

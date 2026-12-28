import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { quests } from '../src/advice.js'
import { beatEvent, canClaim, claimEgg, doubleDays, isFresh, isShown, parseEvents, progress, see } from '../src/events.js'
import { earnedOn, EGG_PRICE, EVENT_POINTS, hatch, pointsOf, settle, startRewards } from '../src/rewards.js'

const row = { id: 'mochi1', pet: 'MOCHI', title: '標題', text: '說明', start: '2027-01-04', days: 14, tasks: 6 }
const [event] = parseEvents({ events: [row] })
const day = event.start
const full = quests({ entries: ['BREAKFAST', 'LUNCH'].map((meal) => ({ meal })), waterDone: true, hasFriends: false })

test('活動檔：不認得的夥伴和寫壞的略過', () => {
  assert.equal(new Date(day * 864e5).toISOString().slice(0, 10), '2027-01-04')
  assert.equal(event.end, day + 13)
  assert.equal(parseEvents({ events: [row, { ...row, pet: 'NOPE' }, { ...row, start: '一月' }, { id: 'c' }, null] }).length, 1)
  assert.equal(parseEvents('<html>'), null)
})
test('放上網的活動檔，每一個都讀得懂，代號不重複', () => {
  const data = JSON.parse(readFileSync(new URL('../public/events.json', import.meta.url), 'utf8'))
  assert.equal(parseEvents(data).length, data.events.length)
  assert.equal(new Set(data.events.map((e) => e.id)).size, data.events.length)
})
test('做滿小任務拿一顆蛋，結束以後還是可以領', () => {
  const s = startRewards(day, [])
  assert.ok(isFresh(event, s, day))
  assert.ok(!isFresh(event, see(s, [event], day), day))
  assert.ok(!isFresh(event, s, day - 1))
  assert.ok(!isShown(event, s, day + 14))
  // 全部完成的加分不算一件；活動前後做的不算。
  const some = settle(settle(s, day, full), day + 14, full)
  assert.equal(progress(event, some), full.length)
  assert.equal(claimEgg(some, event), some)
  const done = settle(some, day + 13, full)
  assert.ok(canClaim(event, done) && isShown(event, done, day + 40))
  const egg = claimEgg(done, event)
  assert.deepEqual(egg.eggs, ['MOCHI'])
  assert.equal(claimEgg(egg, event), egg)
  const out = hatch(egg, 'MOCHI')
  // 已經有牠了：改送驚喜蛋；全部都有了就送點數。
  const again = { ...event, id: 'mochi2' }
  assert.deepEqual(claimEgg(out, again, ['CAT']).eggs, ['CAT'])
  assert.equal(pointsOf(claimEgg(out, again, ['MOCHI'])), pointsOf(out) + EGG_PRICE)
})

const [boss, twice] = parseEvents({ events: [
  { ...row, id: 'boss1', kind: 'BOSS', pet: 'BEAR', hat: 'HORNS', tasks: undefined },
  { ...row, id: 'twice1', kind: 'DOUBLE', pet: 'KAKA', days: 2, tasks: undefined },
  { ...row, id: 'new1', kind: 'LATER' },
] })
test('大魔王：點數只拿一次，打贏後不再提醒', () => {
  const s = startRewards(day, [])
  assert.ok(isFresh(boss, s, day) && !canClaim(boss, s))
  const won = beatEvent(s, boss)
  assert.equal(pointsOf(won), EVENT_POINTS)
  assert.equal(beatEvent(won, boss), won)
  // 只有大魔王的帽子能當獎品；沒帽子時打贏過的，之後補得到，點數不會多給。
  assert.deepEqual(won.hats, ['HORNS'])
  assert.equal(parseEvents({ events: [{ ...row, kind: 'BOSS', hat: 'STRAW' }] })[0].hat, null)
  const later = beatEvent(beatEvent(s, { ...boss, hat: null }), boss)
  assert.deepEqual([later.hats, pointsOf(later)], [['HORNS'], EVENT_POINTS])
  assert.ok(!isFresh(boss, won, day) && isShown(boss, won, day + 40))
  assert.equal(beatEvent(s, event), s)
})
test('點數加倍：只有活動那幾天，晚點才讀到也補得回來，活動結束不收回', () => {
  const s = settle(settle(startRewards(day, []), day + 1, full), day + 2, full)
  const more = doubleDays(s, [event, twice], day + 5)
  assert.equal(earnedOn(more, day + 1), earnedOn(s, day + 1) * 2)
  assert.equal(earnedOn(more, day + 2), earnedOn(s, day + 2))
  assert.equal(pointsOf(more), pointsOf(s) + earnedOn(s, day + 1))
  assert.equal(doubleDays(more, [], day + 6), more)
  assert.equal(doubleDays(more, [twice], day + 6), more)
  assert.deepEqual(doubleDays(startRewards(day, []), [twice], day).doubled, [day])
})

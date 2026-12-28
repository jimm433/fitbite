import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { quests } from '../src/advice.js'
import { canClaim, claimEgg, isFresh, isShown, parseEvents, progress, see } from '../src/events.js'
import { hatch, settle, startRewards } from '../src/rewards.js'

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
  assert.equal(claimEgg(out, { ...event, id: 'mochi2' }), out)
})

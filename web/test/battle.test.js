import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { canItem, canUse, ELEMENTS, FIGHTERS, matchup, stageFoe, startBattle, takeTurn, TRAITS, ULTS, useItem } from '../src/battle.js'
import { play } from './battle.sample.mjs'

const me = (pet, hp = 200, atk = 30) => ({ pet, hp, atk })

test('五個屬性剛好繞一圈', () => {
  let e = 'FIRE'
  const seen = []
  for (let i = 0; i < 5; i++) { seen.push(e); assert.equal(matchup(e, ELEMENTS[e].beats), 1.4); assert.equal(matchup(ELEMENTS[e].beats, e), 0.75); e = ELEMENTS[e].beats }
  assert.equal(e, 'FIRE')
  assert.equal(new Set(seen).size, 5)
  for (const f of Object.values(FIGHTERS)) assert.ok(ELEMENTS[f.element] && TRAITS[f.trait] && f.moves.length === 3 && f.ults.length === ULTS.length)
})
test('能量不夠不能出招，絕招要滿', () => {
  const b = startBattle(me('KAKA'), me('BEAR'), 1)
  assert.equal(b.me.energy, 2)
  assert.equal(canUse(b, 1), true)
  assert.equal(canUse(b, 3), false)
  assert.deepEqual(takeTurn(b, 3), [b, []])
})
test('道具每回合一個、每場兩個，不佔出招', () => {
  let b = startBattle(me('KAKA'), me('BEAR'), 1)
  ;[b] = useItem(b, 'TEA')
  assert.equal(b.me.energy, 5)
  assert.equal(canItem(b), false)
  ;[b] = takeTurn(b, 0)
  ;[b] = useItem(b, 'BUBBLE')
  const [after, events] = takeTurn(b, 0)
  const hit = events.find((e) => e.who === 'foe')
  if (hit.move !== 2) assert.equal(hit.damage, 0)
  assert.equal(canItem(after), false)
})
test('護盾只擋下一次攻擊', () => {
  let b = startBattle(me('BEAR'), me('CAT', 200, 30), 3)
  let events
  ;[b, events] = takeTurn(b, 2)
  const hit = events.find((e) => e.who === 'foe')
  assert.ok(hit.damage < 40)
  assert.equal(b.me.guard, hit.move === 2 && hit.damage === 0)
})
test('必殺技一場一次，快攻穿過防護，補血的回復一半', () => {
  const fight = (ult) => {
    const b = startBattle({ ...me('CAT'), ult }, me('PENGUIN', 900, 1), 5)
    return takeTurn({ ...b, me: { ...b.me, energy: 5, hp: 50 }, foe: { ...b.foe, guard: true } }, 3)
  }
  assert.equal(fight(3)[0].me.ult, 0)
  assert.equal(fight(3)[1][0].name, '萬雷貓王')
  const drain = fight(1)[1][0]
  assert.equal(drain.heal, Math.floor(drain.damage / 2))
  assert.equal(fight(2)[1][0].after.foe.guard, true)
  assert.ok(fight(2)[1][0].damage > fight(0)[1][0].damage)
})
test('關主每 5 關一次，第 100 關以後不再變強', () => {
  assert.equal(stageFoe(5).boss, true)
  assert.equal(stageFoe(6).boss, false)
  assert.equal(stageFoe(101).atk, stageFoe(199).atk)
  assert.ok(stageFoe(1).hp < stageFoe(20).hp)
})
test('和 Android 版打出一樣的結果', () => {
  assert.equal(play(), readFileSync(new URL('./battle.sample.txt', import.meta.url), 'utf8').trim())
})

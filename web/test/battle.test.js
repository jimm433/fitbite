import test from 'node:test'
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { canItem, canUse, ELEMENTS, FIGHTERS, matchup, stageFoe, startBattle, startTeams, swapIn, canSwap, takeTurn, teamFoes, TRAITS, ULTS, useItem } from '../src/battle.js'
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
test('關主每 5 關一次，越後面越強', () => {
  assert.equal(stageFoe(5).boss, true)
  assert.equal(stageFoe(6).boss, false)
  assert.equal(stageFoe(100).ult, 3)
  assert.ok(stageFoe(1).hp < stageFoe(20).hp)
})
test('和 Android 版打出一樣的結果', () => {
  assert.equal(play(), readFileSync(new URL('./battle.sample.txt', import.meta.url), 'utf8').trim())
})
test('每關的特別規則', () => {
  const at = (rule, b = {}) => ({ ...startBattle(me('KAKA', 900, 10), me('BEAR', 900, 1), 1, null, rule), ...b })
  assert.equal(at('DRY').me.energy, 0)
  assert.equal(at('CHARGED').next, 3)
  assert.equal(canItem(at('NO_ITEM')), false)
  assert.equal(takeTurn(at('LIMIT', { turn: 10 }), 0)[0].over, 'lose')
  assert.equal(takeTurn(at('LIMIT', { turn: 9 }), 0)[0].over, null)
  assert.equal(takeTurn(at('SHIELD', { turn: 2 }), 0)[0].foe.guard, true)
  assert.ok(takeTurn(at('REGEN'), 0)[0].foe.hp > takeTurn(at(null), 0)[0].foe.hp)
})
test('三對三：換人、倒下、三隻都倒才輸', () => {
  const b = startTeams([me('KAKA', 100, 20), me('CAT', 100, 20), me('BEAR', 100, 20)], teamFoes(1), 1)
  const [swapped] = swapIn({ ...b, me: { ...b.me, energy: 4, focus: 2 } }, 0)
  assert.deepEqual([swapped.me.pet, swapped.me.energy, swapped.bench[0].focus], ['CAT', 4, 0])
  assert.equal(canSwap(swapped, 1), false)
  const down = { ...b, me: { ...b.me, hp: 0 } }
  assert.equal(canUse(down, 0), false)
  const [up] = swapIn(down, 1)
  assert.deepEqual([canSwap(up, 0), canSwap(up, 1)], [true, false])
  const [next, events] = takeTurn({ ...b, foe: { ...b.foe, hp: 1 } }, 0)
  assert.equal(next.over, null)
  assert.equal(next.foe.pet, b.foes[0].pet)
  assert.equal(events[1].type, 'swap')
})

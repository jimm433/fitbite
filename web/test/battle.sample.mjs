// 用固定的種子打很多場，結果寫成文字；Android 版的 BattleTest 會打同樣的場次來比對。
// 改了對戰規則就重跑：node test/battle.sample.mjs > test/battle.sample.txt
import { pathToFileURL } from 'node:url'
import { canItem, canSwap, canUse, FIGHTERS, GEAR, ITEMS, stageFoe, startBattle, startTeams, swapIn, takeTurn, teamFoes, useItem } from '../src/battle.js'

export function play() {
  const lines = []
  const pets = Object.keys(FIGHTERS)
  const items = Object.keys(ITEMS)
  const gear = [null, ...Object.keys(GEAR)]
  for (let n = 0; n < 60; n++) {
    let b = startBattle({ pet: pets[n % pets.length], hp: 150 + n * 3, atk: 20 + Math.floor(n / 2), ult: Math.floor(n / 9) % 4 }, { ...stageFoe(n + 1), ult: n % 4 }, n * 7919 + 13, gear[n % gear.length], stageFoe(n + 1).rule)
    while (!b.over && b.turn <= 40) {
      if (b.turn % 3 === 2 && canItem(b)) [b] = useItem(b, items[(n + b.turn) % items.length])
      const pick = [3, 1, 2, 0].slice((n + b.turn) % 3).find((i) => canUse(b, i))
      ;[b] = takeTurn(b, pick)
    }
    lines.push([n, b.turn, b.over, b.me.hp, b.foe.hp, b.seed].join(' '))
  }
  // 三對三：倒下就換下一隻，每四回合主動換一次。
  for (let n = 0; n < 30; n++) {
    const mine = [0, 1, 2].map((i) => ({ pet: pets[(n + i * 2) % pets.length], hp: 160 + n * 5, atk: 22 + n, ult: (n + i) % 4 }))
    let b = startTeams(mine, teamFoes(n + 1), n * 104729 + 7, gear[n % gear.length])
    while (!b.over && b.turn <= 90) {
      const to = [n % 2, 1 - (n % 2)].find((i) => canSwap(b, i))
      if (to !== undefined && (b.me.hp <= 0 || b.turn % 4 === 0)) [b] = swapIn(b, to)
      if (b.turn % 5 === 2 && canItem(b)) [b] = useItem(b, items[(n + b.turn) % items.length])
      const pick = [3, 1, 2, 0].slice((n + b.turn) % 3).find((i) => canUse(b, i))
      ;[b] = takeTurn(b, pick)
    }
    lines.push(['T', n, b.turn, b.over, b.me.pet, b.me.hp, ...b.bench.map((x) => x.hp), b.foe.hp, ...b.foes.map((x) => x.hp), b.seed].join(' '))
  }
  return lines.join('\n')
}
if (import.meta.url === pathToFileURL(process.argv[1]).href) console.log(play())

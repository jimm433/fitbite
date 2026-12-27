import assert from 'node:assert/strict'
import { readdirSync, readFileSync } from 'node:fs'
import test from 'node:test'

const RES = new URL('../../core/mascot/src/main/res/drawable-nodpi/', import.meta.url)

test('有對戰圖的角色都登記了，而且四個動作各四張', () => {
  const listed = readFileSync(new URL('../src/arena.js', import.meta.url), 'utf8').match(/DRAWN = \[(.*?)\]/)[1].match(/\w+/g)
  const files = readdirSync(RES).filter((f) => f.startsWith('battle_'))
  assert.deepEqual([...new Set(files.map((f) => f.split('_')[1].toUpperCase()))].sort(), listed.sort())
  for (const pet of listed) for (const move of ['attack', 'cast', 'hurt', 'down']) for (let i = 0; i < 4; i++) assert.ok(files.includes(`battle_${pet.toLowerCase()}_${move}_${i}.webp`))
})

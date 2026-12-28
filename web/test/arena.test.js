import assert from 'node:assert/strict'
import { COATS } from '../src/domain.js'
import { readdirSync, readFileSync } from 'node:fs'
import test from 'node:test'
import { FIGHTERS } from '../src/battle.js'
import { FRAMES, frameOf } from '../src/arena.js'

const RES = new URL('../../core/mascot/src/main/res/drawable-nodpi/', import.meta.url)
const ART = new URL('../../tools/mascot/battle/', import.meta.url)

test('每隻的四個動作都有四張對戰圖', () => {
  const files = readdirSync(ART)
  for (const pet of Object.keys(FIGHTERS)) for (const move of ['attack', 'cast', 'hurt', 'down']) for (let i = 0; i < 4; i++) assert.ok(files.includes(`battle_${pet.toLowerCase()}_${move}_${i}.webp`))
})

test('每隻都有像素圖，每個動作都在圖裡', () => {
  for (const pet of [...Object.keys(FIGHTERS), ...Object.keys(COATS)]) {
    // PNG 的寬高寫在第 16 到 23 個位元組。
    const png = readFileSync(new URL(`pixel_${pet.toLowerCase()}.png`, RES))
    assert.equal(png.readUInt32BE(16), 72 * FRAMES)
    assert.equal(png.readUInt32BE(20), 72 + 64 + 52 + 44)
    for (const pose of ['idle', 'attack', 'cast', 'help', 'hurt', 'down', 'win']) for (let n = 0; n < 4; n++) assert.ok(frameOf(pose, n) < FRAMES)
  }
})

test('對戰會用到的字，像素字型都有', () => {
  const have = new Set(readFileSync(new URL('./pixel-font.txt', import.meta.url), 'utf8'))
  const texts = ['battle.js', 'battle.jsx'].map((f) => readFileSync(new URL(`../src/${f}`, import.meta.url), 'utf8')).join('').replace(/\/\*[^]*?\*\/|\/\/ .*/g, '')
  const names = Object.values(COATS).map((c) => c.name).join('')
  const missing = [...new Set((texts + names).match(/[\u4e00-\u9fff]/g))].filter((c) => !have.has(c))
  assert.deepEqual(missing, [], '重跑 tools/font/gen_pixel_font.py')
})

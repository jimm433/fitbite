// 建置網頁版到 dist/。食物資料、寵物圖、圖示都直接取自 Android 專案，不另外存一份。
import { build } from 'esbuild'
import { cp, mkdir, readFile, readdir, rm, writeFile } from 'node:fs/promises'
import { createHash } from 'node:crypto'
import { FOOD_TAGS } from './src/fooddata.js'

const ROOT = new URL('../', import.meta.url)
const OUT = new URL('./dist/', import.meta.url)
const EMULATOR = process.env.FITBITE_EMULATOR === '1'
const read = (path) => readFile(new URL(path, ROOT), 'utf8')

function parseCsv(text) {
  const rows = [[]]
  let cell = ''
  let quoted = false
  for (let i = 0; i < text.length; i++) {
    const c = text[i]
    if (quoted) {
      if (c === '"' && text[i + 1] === '"') { cell += '"'; i++ } else if (c === '"') quoted = false
      else cell += c
    } else if (c === '"') quoted = true
    else if (c === ',') { rows.at(-1).push(cell); cell = '' }
    else if (c === '\n') { rows.at(-1).push(cell); cell = ''; rows.push([]) }
    else if (c !== '\r') cell += c
  }
  if (cell || rows.at(-1).length) rows.at(-1).push(cell)
  const [header, ...body] = rows.filter((r) => r.length > 1)
  return body.map((r) => Object.fromEntries(header.map((h, i) => [h, r[i] ?? ''])))
}

/** 每列：id, 名稱, 俗名, 英文, 分類, 每 100 g 熱量, 蛋白質, 碳水, 脂肪, 糖, 纖維, 鈉, 一份幾克, 單位, 成分。0 是食藥署、1 是常見外食、2 是品牌品項。 */
async function foods() {
  const num = (t, f = 1) => (t === '' || Number.isNaN(+t) ? null : Math.round(+t * f * 1000) / 1000)
  const tagKey = Object.fromEntries(Object.entries(FOOD_TAGS).map(([k, [token]]) => [token, k]))
  const tfda = parseCsv(await read('app/src/main/assets/foods_tfda.csv')).filter((r) => r.kcal !== '')
    .map((r) => [r.id, r.name_zh, r.alias, r.name_en, r.category, num(r.kcal), num(r.protein_g), num(r.carb_g), num(r.fat_g), num(r.sugar_g), num(r.fiber_g), num(r.sodium_mg)])
  const servings = async (file) => parseCsv(await read(`app/src/main/assets/${file}`))
    // 店家沒公布重量的品項（id 是 BP 開頭），一份當成 100 g 換算。
    .map((r) => (r.id.startsWith('BP') ? { ...r, serving_g: '100' } : r))
    .filter((r) => +r.serving_g > 0 && r.kcal !== '')
    .map((r) => {
      const f = 100 / +r.serving_g
      const tags = r.tags.split(';').filter(Boolean).map((t) => tagKey[t.trim()] ?? (() => { throw new Error(`不認得的成分：${t}`) })())
      return [r.id, r.name_zh, r.alias, '', r.category, num(r.kcal, f), num(r.protein_g, f), num(r.carb_g, f), num(r.fat_g, f), num(r.sugar_g, f), num(r.fiber_g ?? '', f), num(r.sodium_mg, f), +r.serving_g, r.unit, tags]
    })
  const common = await servings('foods_common.csv')
  const brand = await servings('foods_brand.csv')
  if (tfda.length < 1000 || common.length < 300 || brand.length < 2000) throw new Error('食物資料筆數不對')
  return JSON.stringify([tfda, common, brand])
}

async function icons() {
  const dir = 'core/designsystem/src/main/res/drawable/'
  const out = {}
  for (const file of await readdir(new URL(dir, ROOT))) {
    const name = file.match(/^ic_([a-z_]+)\.xml$/)?.[1]
    if (name) out[name] = [...(await read(dir + file)).matchAll(/android:pathData="([^"]+)"/g)].map((m) => m[1]).join('')
  }
  return out
}

const COLORS = 'core/designsystem/src/main/java/app/fitbite/core/designsystem/theme/Color.kt'
/** 四個主題的用色，直接讀 Android 版的 Color.kt，兩邊才會一樣。 */
async function themes() {
  const text = await read(COLORS)
  const out = {}
  for (const [, name, mode, body] of text.matchAll(/val (\w+?)(Light|Dark) = BrandPalette\(([\s\S]*?)\n    \)/g)) {
    const p = Object.fromEntries([...body.matchAll(/(\w+) = Color\(0x(\w\w)(\w{6})\)/g)].map(([, k, a, rgb]) => [k, `#${rgb}${a === 'FF' ? '' : a}`.toLowerCase()]))
    p.border = `${body.match(/cardBorder = (\d+)\.dp/)[1]}px`
    p.layout = body.match(/HomeLayout\.(\w+)/)?.[1] ?? 'BENTO'
    // 沒寫的用 BrandPalette 的預設值。
    const defaults = { badge: 'primaryContainer', onBadge: 'onPrimaryContainer', sideCell: 'container', onSideCell: 'ink', mealsCell: 'surface', onMealsCell: 'ink' }
    for (const [k, from] of Object.entries(defaults)) p[k] ??= p[from]
    out[name.toUpperCase()] = { ...out[name.toUpperCase()], [mode.toLowerCase()]: p }
  }
  if (Object.values(out).filter((t) => t.light && t.dark).length !== 4) throw new Error('Color.kt 的主題讀不出來')
  return out
}
const VARS = {
  bg: 'background', surface: 'surface', container: 'container', high: 'containerHigh', line: 'outline', ink: 'ink', soft: 'inkSoft',
  primary: 'primary', 'on-primary': 'onPrimary', chip: 'primaryContainer', 'on-chip': 'onPrimaryContainer', yellow: 'highlight',
  'hero-start': 'heroStart', hero: 'heroEnd', 'on-hero': 'onHero', bar: 'heroRing', error: 'error', rim: 'rim', border: 'border',
  badge: 'badge', 'on-badge': 'onBadge', side: 'sideCell', 'on-side': 'onSideCell', meals: 'mealsCell', 'on-meals': 'onMealsCell',
}
function themeCss(all) {
  const block = (p, scheme) => `${Object.entries(VARS).map(([v, k]) => `--${v}:${p[k]}`).join(';')};color-scheme:${scheme}`
  return Object.entries(all).map(([name, { light, dark }]) => {
    const root = name === 'BENTO' ? ':root' : `:root[data-style=${name}]`
    return `${root}{${block(light, 'light')}}@media(prefers-color-scheme:dark){${root}:not([data-theme=light]){${block(dark, 'dark')}}}${root}[data-theme=dark]{${block(dark, 'dark')}}`
  }).join('\n')
}

/** 每個畫格的帽子位置 [x, y, 帽口半徑, 角度, 是否朝側面]，取自 Android 版的 HatAnchors.kt。 */
async function hatAnchors() {
  const text = await read('core/mascot/src/main/kotlin/app/fitbite/core/mascot/HatAnchors.kt')
  const out = {}
  for (const [, pet, pose, x, y, r, angle, side] of text.matchAll(/daily_([a-z]+)_(\w+) to HatAnchor\((-?\d+), (-?\d+), (\d+), (-?\d+), (true|false)\)/g)) {
    (out[pet] ??= {})[pose] = [+x, +y, +r, +angle, side === 'true' ? 1 : 0]
  }
  if (Object.keys(out).length !== 9) throw new Error('HatAnchors.kt 讀不出來')
  return out
}

/** 外食估算的品項，直接讀 Android 版的 EatOutEstimator.kt。 */
async function eatOut() {
  const text = await read('core/domain/src/main/kotlin/app/fitbite/core/domain/EatOutEstimator.kt')
  const modes = [...text.matchAll(/\n        [A-Z]+\(\n\s+"([^"]+)",\n\s+"([^"]+)",\n\s+listOf\(([\s\S]*?)\n            \),/g)].map(([, label, entryName, body]) => ({
    label, entryName,
    items: [...body.matchAll(/item\("(\w+)", "([^"]+)", "([^"]+)", ([\d.]+), ([\d.]+), ([\d.]+), ([\d.]+)\)/g)].map(([, key, name, unit, ...n]) => [key, name, unit, ...n.map(Number)]),
  }))
  const count = text.match(/\bitem\("/g).length
  if (!modes.length || modes.reduce((n, m) => n + m.items.length, 0) !== count) throw new Error('EatOutEstimator.kt 讀不出來')
  return modes
}

/** 家常菜食譜，直接讀 Android 版的 Recipes.kt。 */
async function recipes() {
  const text = await read('core/domain/src/main/kotlin/app/fitbite/core/domain/Recipes.kt')
  const list = [...text.matchAll(/Recipe\(\s+"([^"]+)", (true|false), (\d+), (\d+), (\d+), (\d+), (?:setOf\(([A-Z_, ]*)\)|emptySet\(\)),\s+listOf\(([^\n]+)\),\n\s+"([^"]+)",/g)]
    .map(([, name, breakfast, kcal, protein, fat, carb, tags = '', items, steps]) => ({
      name, breakfast: breakfast === 'true', kcal: +kcal, protein: +protein, fat: +fat, carb: +carb, steps,
      tags: tags.split(/, */).filter(Boolean), ingredients: [...items.matchAll(/"([^"]+)" to "([^"]+)"/g)].map(([, n, a]) => [n, a]),
    }))
  if (!list.length || list.length !== text.match(/^ {8}Recipe\($/gm).length || list.some((r) => !r.ingredients.length || r.tags.some((t) => !FOOD_TAGS[t]))) throw new Error('Recipes.kt 讀不出來')
  return list
}

const hash = (data) => createHash('sha256').update(data).digest('hex').slice(0, 10)

await rm(OUT, { recursive: true, force: true })
await mkdir(OUT, { recursive: true })
await cp(new URL('./public/', import.meta.url), OUT, { recursive: true })

// 寵物圖。
const POSES = 'core/mascot/src/main/res/drawable-nodpi/'
for (const file of await readdir(new URL(POSES, ROOT))) {
  const m = file.match(/^daily_([a-z]+)_(.+\.webp)$/)
  if (m) await cp(new URL(POSES + file, ROOT), new URL(`mascot/${m[1]}/${m[2]}`, OUT))
  // 異色和角色一樣，一種一個資料夾。
  const coat = file.match(/^coat_([a-z]+)_(.+\.webp)$/)
  if (coat) await cp(new URL(POSES + file, ROOT), new URL(`mascot/${coat[1]}/${coat[2]}`, OUT))
  if (file === 'battle_icons.png') await cp(new URL(POSES + file, ROOT), new URL('mascot/pixel/icons.png', OUT))
  if (file.startsWith('pixel_')) await cp(new URL(POSES + file, ROOT), new URL(`mascot/pixel/${file.slice(6)}`, OUT))
  if (file.startsWith('field_')) await cp(new URL(POSES + file, ROOT), new URL(`mascot/field/${file.slice(6)}`, OUT))
  if (file.startsWith('egg_')) await cp(new URL(POSES + file, ROOT), new URL(`mascot/egg/${file.slice(4)}`, OUT))
  const outfit = file.match(/^outfit_(.+\.webp)$/)
  if (outfit) await cp(new URL(POSES + file, ROOT), new URL(`mascot/outfit/${outfit[1]}`, OUT))
}

const foodJson = await foods()
const foodFile = `foods-${hash(foodJson)}.json`
await writeFile(new URL(foodFile, OUT), foodJson)

const palettes = await themes()
const themePlugin = {
  name: 'themes',
  setup(b) {
    b.onResolve({ filter: /^themes\.css$/ }, () => ({ path: 'themes.css', namespace: 'themes' }))
    b.onLoad({ filter: /.*/, namespace: 'themes' }, () => ({ contents: themeCss(palettes), loader: 'css' }))
  },
}
const result = await build({
  external: ['*.woff2', './mascot/*'],
  plugins: [themePlugin],
  entryPoints: { app: 'src/app.jsx', style: 'src/style.css' },
  absWorkingDir: new URL('.', import.meta.url).pathname,
  outdir: 'dist', bundle: true, loader: { '.wasm': 'file' }, assetNames: '[name]-[hash]', format: 'esm', splitting: true, minify: true, metafile: true,
  entryNames: '[name]-[hash]', chunkNames: 'chunk-[hash]', target: ['safari15.4'],
  jsx: 'automatic', jsxImportSource: 'preact', legalComments: 'none',
  define: {
    __EMULATOR__: String(EMULATOR), __FOOD_FILE__: JSON.stringify(foodFile),
    __ICONS__: JSON.stringify(await icons()), __THEMES__: JSON.stringify(palettes), __EAT_OUT__: JSON.stringify(await eatOut()), __RECIPES__: JSON.stringify(await recipes()), __HAT_ANCHORS__: JSON.stringify(await hatAnchors()),
  },
})
const outputs = Object.keys(result.metafile.outputs).map((f) => f.replace(/^dist\//, ''))
const pick = (re) => outputs.find((f) => re.test(f))
const html = (await readFile(new URL('./index.html', import.meta.url), 'utf8'))
  .replace('%APP%', pick(/^app-.*\.js$/)).replace('%STYLE%', pick(/^style-.*\.css$/))
  .replace('%EMULATOR%', EMULATOR ? 'http://127.0.0.1:9099 http://127.0.0.1:8080' : '')
await writeFile(new URL('index.html', OUT), html)

// 條碼辨識要用到才下載。
const shell = ['./', ...outputs.filter((f) => !f.endsWith('.wasm')), foodFile, 'manifest.webmanifest', 'icon-180.png', 'icon-192.png']
const sw = (await readFile(new URL('./src/sw.js', import.meta.url), 'utf8')).replace('__SHELL__', JSON.stringify(shell))
const { INTERACTIONS } = await import('./src/interactions.js')
const say = JSON.stringify(Object.fromEntries(Object.entries(INTERACTIONS).map(([k, [, text]]) => [k, text])))
await writeFile(new URL('sw.js', OUT), sw.replace('__SAY__', () => say).replace('__VERSION__', JSON.stringify(hash(html + sw + say))))
for (const [f, o] of Object.entries(result.metafile.outputs)) if (o.bytes > 1000) console.log(f, `${Math.round(o.bytes / 1024)} KB`)

// 「記一筆」的快速記錄方式：外食快選、手搖飲、常用組合。
import { useState } from 'preact/hooks'
import { brandGroup, defaultGrams, entryFor, MEALS, newId, portionText, searchFoods, shortName, totals } from './domain.js'
import { BRANDS } from './fooddata.js'
import { useFoods } from './foods.js'
import { DRINKS, drink, eatOut, ICES, SIZES, SOUPS, SUGARS, TOPPINGS } from './estimate.js'
import { addEntries, MealPicker, Nutrition, Warning } from './record.jsx'
import { get, set, useStore } from './store.js'
import { close, Field, fmt, Grid, Icon, notice, open, Segments, Sheet } from './ui.jsx'

const EAT_OUT = __EAT_OUT__
const entryOf = (food, meal, day) => ({ id: newId(), day, meal, foodId: null, grams: null, at: Date.now(), ...food })
const names = (table) => Object.entries(table).map(([k, [label]]) => [k, label])

const WAYS = [['eatout', '外食快選', 'hamburger'], ['drink', '手搖飲', 'pint_glass'], ['quick', '輸入熱量', 'calculator'], ['templates', '常用組合', 'stack']]
export const QuickWays = ({ meal, day }) => (
  <div class="ways">{WAYS.map(([view, label, icon]) => (
    <button key={view} onClick={() => (view === 'templates' && !get('templates').length
      ? notice('還沒有常用組合。在日記裡，一餐記了兩樣以上就能存成組合')
      : open(view, { meal, day, name: '' }))}><i><Icon icon={icon} size={28} /></i>{label}</button>
  ))}</div>
)

export function DrinkSheet({ meal: firstMeal, day }) {
  const [meal, setMeal] = useState(firstMeal)
  const [pick, setPick] = useState({ base: 'FRESH_MILK_TEA', sugar: 'HALF', ice: 'LESS', size: 'LARGE', toppings: [] })
  const choose = (k) => (v) => setPick({ ...pick, [k]: v })
  const topping = (k) => choose('toppings')(pick.toppings.includes(k) ? pick.toppings.filter((x) => x !== k) : [...pick.toppings, k])
  const result = drink(pick)
  return (
    <Sheet title="手搖飲計算器" footer={<><Nutrition entry={result} /><button class="btn" onClick={() => addEntries([entryOf(result, meal, day)]) && close(true)}>加入{MEALS[meal]}</button></>}>
      <h3>飲料</h3><Grid label="飲料" options={names(DRINKS)} selected={(k) => pick.base === k} onPick={choose('base')} />
      <h3>甜度</h3><Segments label="甜度" options={names(SUGARS)} value={pick.sugar} onChange={choose('sugar')} />
      <h3>冰塊</h3><Segments label="冰塊" options={names(ICES)} value={pick.ice} onChange={choose('ice')} />
      <h3>杯量</h3><Segments label="杯量" options={names(SIZES)} value={pick.size} onChange={choose('size')} />
      <h3>加料（可複選）</h3><Grid label="加料" cols={4} options={names(TOPPINGS)} selected={(k) => pick.toppings.includes(k)} onPick={topping} />
      <h3>餐別</h3><MealPicker value={meal} onChange={setMeal} />
      <p class="soft-text small">依一般連鎖店估算，各店會有差異。想少一點，先從降一級甜度開始就好。</p>
    </Sheet>
  )
}

const EATOUT_TABS = [['brand', '品牌品項'], ['estimate', '估算一餐']]
/** 外食快選：照品牌點品項，或用份數估一整餐。 */
export function EatOutSheet({ meal: firstMeal, day }) {
  const [tab, setTab] = useState('brand')
  const [meal, setMeal] = useState(firstMeal)
  const Body = tab === 'brand' ? BrandMenu : Estimate
  return <Body meal={meal} setMeal={setMeal} day={day} tabs={<Segments label="方式" options={EATOUT_TABS} value={tab} onChange={setTab} />} />
}

/** 選品牌、選分組，再按「＋」加品項；也可以直接打字找。每樣各記一筆。 */
function BrandMenu({ meal, setMeal, day, tabs }) {
  const { foods, ready, failed, retry } = useFoods()
  const [brand, setBrand] = useState(BRANDS[0].label)
  const [picked, setPicked] = useState(null)
  const [query, setQuery] = useState('')
  const [limit, setLimit] = useState(20)
  const [counts, setCounts] = useState({})
  const all = foods.filter((f) => f.source === 'BRAND')
  const mine = all.filter((f) => f.category.startsWith(`${brand}・`))
  const groups = [...new Set(mine.map(brandGroup))]
  const group = picked ?? groups[0]
  const typed = query.trim()
  const items = typed ? searchFoods(all, typed, [], 200) : mine.filter((f) => brandGroup(f) === group)
  const reset = (fn) => (v) => { fn(v); setLimit(20) }
  const add = (id, n) => setCounts({ ...counts, [id]: Math.min(20, Math.max(0, (counts[id] ?? 0) + n)) })
  const entries = all.filter((f) => counts[f.id]).map((f) => entryFor(f, defaultGrams(f) * counts[f.id], meal, day))
  const save = () => addEntries(entries, `已記到${MEALS[meal]}：${entries[0].name}${entries.length > 1 ? ` 等 ${entries.length} 項` : ''}`) && close(true)
  return (
    <Sheet title="外食快選" footer={<><Nutrition entry={entries.length ? totals(entries) : null} /><button class="btn" disabled={!entries.length} onClick={save}>加入{MEALS[meal]}</button></>}>
      {tabs}
      <div class="search"><Icon icon="magnifying_glass" /><input type="search" placeholder="找品項，例如 711 起司熱狗" aria-label="找品項" value={query} onInput={(e) => reset(setQuery)(e.currentTarget.value)} /></div>
      {!typed && <>
        <Grid label="品牌" cols={4} options={BRANDS.map((b) => [b.label, b.label])} selected={(k) => k === brand} onPick={(k) => { reset(setBrand)(k); setPicked(null) }} />
        {groups.length > 1 && <Grid label="分類" cols={4} options={groups.map((g) => [g, g])} selected={(k) => k === group} onPick={reset(setPicked)} />}
      </>}
      {failed ? <button class="btn soft" onClick={retry}>食物資料沒有載入成功，再試一次</button>
        : !ready ? <p class="soft-text">讀取食物資料中…</p>
          : !items.length && <p class="soft-text">找不到「{typed}」。試試更短的字，或回上一頁自己新增。</p>}
      <div class="card list">{items.slice(0, limit).map((f) => {
        const name = typed ? f.name : shortName(f)
        return (
          <div class="row" key={f.id}><span class="row-text"><b>{name}</b><small>{portionText(f)}</small><Warning food={f} /></span>
            <span class="stepper">{counts[f.id] > 0 && <><button aria-label={`${name} 少一份`} onClick={() => add(f.id, -1)}>−</button><b aria-live="polite">{counts[f.id]}</b></>}<button aria-label={`${name} 多一份`} onClick={() => add(f.id, 1)}>+</button></span></div>
        )
      })}</div>
      {items.length > limit && <button class="btn soft" onClick={() => setLimit(limit + 40)}>再看更多（還有 {items.length - limit} 項）</button>}
      <h3>餐別</h3><MealPicker value={meal} onChange={setMeal} />
      {BRANDS.filter((b) => (typed ? items.slice(0, limit).some((f) => f.category.startsWith(`${b.label}・`)) : b.label === brand)).map((b) => <p class="soft-text small" key={b.label}>{typed && `${b.label}　`}{b.note}</p>)}
    </Sheet>
  )
}

function Estimate({ meal, setMeal, day, tabs }) {
  const [index, setIndex] = useState(0)
  const [counts, setCounts] = useState({})
  const [soup, setSoup] = useState('CLEAR')
  const mode = EAT_OUT[index]
  const hotpot = mode.label === '火鍋'
  const result = eatOut(mode, counts, soup)
  const some = Object.values(counts).some((n) => n > 0)
  const add = (key, n) => setCounts({ ...counts, [key]: Math.min(20, Math.max(0, (counts[key] ?? 0) + n)) })
  return (
    <Sheet title="外食快選" footer={<><Nutrition entry={some ? result : null} /><button class="btn" disabled={!some} onClick={() => addEntries([entryOf(result, meal, day)]) && close(true)}>加入{MEALS[meal]}</button></>}>
      {tabs}
      <p class="soft-text">選你吃了哪些、各幾份</p>
      <Grid label="種類" cols={4} options={EAT_OUT.map((m, i) => [i, m.label])} selected={(i) => i === index} onPick={(i) => { setIndex(i); setCounts({}) }} />
      {hotpot && <><h3>湯底</h3><Grid label="湯底" options={names(SOUPS)} selected={(k) => k === soup} onPick={setSoup} /></>}
      <h3>吃了幾份</h3>
      <div class="card list">{mode.items.map(([key, label, unit, kcal]) => (
        <div class="row" key={key}><span class="row-text"><b>{label}</b><small>1 {unit}約 {hotpot && key === 'soup' ? SOUPS[soup][1] : kcal} 大卡</small></span>
          <span class="stepper"><button aria-label={`${label}少一${unit}`} disabled={!counts[key]} onClick={() => add(key, -1)}>−</button><b aria-live="polite">{counts[key] ?? 0}</b><button aria-label={`${label}多一${unit}`} onClick={() => add(key, 1)}>+</button></span></div>
      ))}</div>
      <h3>餐別</h3><MealPicker value={meal} onChange={setMeal} />
      <p class="soft-text small">份量依一般店家估算。偶爾吃一頓沒關係，下一餐清淡一點就好。</p>
    </Sheet>
  )
}

// ---- 常用組合：把一餐存起來，之後一次記錄 ----
export function TemplatesSheet({ meal: firstMeal, day }) {
  useStore()
  const [meal, setMeal] = useState(firstMeal)
  const list = get('templates')
  const add = (t) => addEntries(t.items.map((item) => entryOf(item, meal, day)), `已把「${t.name}」加入${MEALS[meal]}`) && close(true)
  const remove = (t) => { set('templates', (all) => all.filter((x) => x.id !== t.id)); notice(`已刪除「${t.name}」`, () => set('templates', (all) => [...all, t])) }
  return (
    <Sheet title="常用組合">
      <MealPicker value={meal} onChange={setMeal} />
      {list.length ? <div class="card list">{list.map((t) => (
        <div class="row" key={t.id}><button class="row-text plain" aria-label={`把${t.name}加到${MEALS[meal]}`} onClick={() => add(t)}><b>{t.name}</b><small>{t.items.length} 項 · {fmt(totals(t.items).kcal)} 大卡 · {t.items.map((i) => i.name).join('、')}</small></button>
          <button class="icon-btn" aria-label={`刪除 ${t.name}`} onClick={() => remove(t)}><Icon icon="trash" size={20} /></button><button class="add quiet" aria-label={`加入 ${t.name}`} onClick={() => add(t)}><Icon icon="plus" size={20} /></button></div>
      ))}</div> : <p class="soft-text">還沒有常用組合。在日記裡，一餐記了兩樣以上就能存成組合。</p>}
    </Sheet>
  )
}
export function SaveTemplateSheet({ meal, entries }) {
  const [name, setName] = useState(`我的${MEALS[meal]}`)
  const save = () => {
    const items = entries.map(({ foodId, name: n, grams, kcal, protein, carb, fat, sugar, fiber, sodium }) => ({ foodId, name: n, grams, kcal, protein, carb, fat, sugar, fiber, sodium }))
    try { set('templates', (all) => [...all, { id: newId(), name: name.trim(), items }]) } catch { notice('手機空間不夠，沒有存進去'); return }
    close()
    notice(`已存成常用組合「${name.trim()}」`)
  }
  return (
    <Sheet title="存成常用組合" footer={<button class="btn" disabled={!name.trim()} onClick={save}>儲存</button>}>
      <Field label="名稱" maxLength={30} value={name} onInput={setName} />
      <p class="soft-text">{entries.map((e) => e.name).join('、')}</p>
      <p class="soft-text small">之後按「＋」再選「常用組合」，就能一次記錄這些食物。</p>
    </Sheet>
  )
}

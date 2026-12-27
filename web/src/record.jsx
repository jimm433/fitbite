// 記一筆：搜尋、最近吃過、輸入熱量、自訂食物，以及改份量。
import { useState } from 'preact/hooks'
import { barcodeId } from './barcode.js'
import { amountText, brandOf, byPortion, MEALS, conflicts, defaultGrams, defaultMeal, entryFor, epochDay, newId, missingFields, NUTRIENT_FIELDS, nutrientTexts, parseNutrients, portionOptions, portionText, quickEntry, rescale, routineHour, searchFoods, similarFoods } from './domain.js'
import { eatenIds, useFoods } from './foods.js'
import { get, set, useStore } from './store.js'
import { close, Field, fmt, Icon, notice, number, open, Page, Segments, Sheet, swap } from './ui.jsx'
import { QuickWays } from './ways.jsx'

/** 一次記下幾筆，可以一起復原。 */
export const addEntries = (entries, message = `已記到${MEALS[entries[0].meal]}：${entries[0].name}`) => {
  const ids = new Set(entries.map((e) => e.id))
  try { set('diary', (d) => [...d, ...entries]) } catch { notice('手機空間不夠，沒有存進去'); return false }
  notice(message, () => set('diary', (d) => d.filter((e) => !ids.has(e.id))))
  return true
}
const addEntry = (entry) => addEntries([entry])
export function removeEntry(entry) {
  set('diary', (d) => d.filter((e) => e.id !== entry.id))
  notice(`已刪除 ${entry.name}`, () => set('diary', (d) => [...d, entry]))
}
export const MealPicker = ({ value, onChange }) => <Segments label="餐別" options={Object.entries(MEALS)} value={value} onChange={onChange} />
export const Warning = ({ food }) => {
  const hits = conflicts(food, get('diet'))
  return hits.length ? <small class="warn">可能含有：{hits.join('、')}</small> : null
}

export function RecordPage({ meal: firstMeal, day = epochDay() }) {
  const { foods, ready, failed, retry } = useFoods()
  const [meal, setMeal] = useState(firstMeal ?? defaultMeal(routineHour()))
  const [query, setQuery] = useState('')
  const eaten = eatenIds()
  const typed = query.trim()
  const hits = typed ? searchFoods(foods, typed, eaten) : []
  const guesses = typed && ready && !hits.length ? similarFoods(foods, typed) : []
  const pick = (food) => open('portion', { food, meal, day })
  // 最近吃過：同一樣食物只列最近那次，按＋照上次的份量再記一次。
  const seen = new Set()
  const recent = typed ? [] : [...get('diary')].sort((a, b) => b.at - a.at)
    .filter((e) => { const k = e.foodId ?? e.name; return seen.has(k) ? false : seen.add(k) }).slice(0, 12)
  const again = (e) => addEntry({ ...e, id: newId(), day, meal, at: Date.now() }) && close()
  return (
    <Page title="記一筆">
      <MealPicker value={meal} onChange={setMeal} />
      <div class="search"><Icon icon="magnifying_glass" /><input type="search" enterkeyhint="search" placeholder="搜尋食物，例如 雞腿便當" aria-label="搜尋食物" value={query} onInput={(e) => setQuery(e.currentTarget.value)} /><button class="icon-btn" aria-label="掃條碼" onClick={() => open('scan', { meal, day })}><Icon icon="barcode" /></button></div>
      {failed && <div class="card center"><p>食物資料沒有載入成功</p><button class="btn soft" onClick={retry}>再試一次</button></div>}
      {typed ? (
        <div class="card list">
          {!ready && !failed && <p class="soft-text">讀取食物資料中…</p>}
          {guesses.length > 0 && <p class="soft-text">找不到「{typed}」，你是不是要找：</p>}
          {[...hits, ...guesses].map((f) => (
            <button class="row" key={f.id} onClick={() => pick(f)}><span class="row-text"><b>{f.name}</b><small>{portionText(f)}{f.source === 'COMMON' && ' · 估算值'}{f.source === 'USER' && ' · 我新增的'}</small><Warning food={f} /></span><Icon icon="plus" size={20} /></button>
          ))}
          {ready && !hits.length && !guesses.length && <p class="soft-text">找不到「{typed}」。可以自己新增，或自己輸入熱量。</p>}
        </div>
      ) : <>
        <QuickWays meal={meal} day={day} />
        {recent.length > 0 && <>
          <h2 class="label">最近吃過</h2>
          <div class="card list">{recent.map((e) => (
            <button class="row" key={e.id} aria-label={`再記一次 ${e.name}`} onClick={() => again(e)}><span class="row-text"><b>{e.name}</b><small>{e.grams ? `${amountText(e)} · ` : ''}{fmt(e.kcal)} 大卡</small></span><Icon icon="plus" size={20} /></button>
          ))}</div>
        </>}
      </>}
      <div class={typed ? 'row2' : undefined}>
        {typed && <button class="btn soft" onClick={() => open('quick', { meal, day, name: typed })}>自己輸入熱量</button>}
        <button class="btn soft" onClick={() => open('food', { meal, day, name: typed })}>新增食物</button>
      </div>
      <p class="soft-text small">超商、速食店的品項用店家公布的熱量，食材來自食藥署食品營養成分資料庫；其他外食是估算值，實際會因店家而不同。</p>
    </Page>
  )
}

/** 花費可以不填；填了報表會加總。 */
const Price = ({ value, onInput }) => <Field label="花費（可以不填）" unit="元" inputMode="numeric" value={value} onInput={onInput} error={value && !toPrice(value) ? '請填 1～100000' : null} />
const toPrice = (text) => { const v = number(text, 1, 100_000); return v && Math.round(v) }
const withPrice = (entry, text) => (toPrice(text) ? { ...entry, price: toPrice(text) } : entry)

export function PortionSheet({ food, meal: firstMeal, day, grams: firstGrams }) {
  const [meal, setMeal] = useState(firstMeal)
  const [text, setText] = useState(String(Math.round((firstGrams ?? defaultGrams(food)) * 10) / 10))
  const [price, setPrice] = useState('')
  const [edits, setEdits] = useState({})
  const missing = missingFields(food)
  const filled = parseNutrients(edits)
  const grams = number(text, 1, 5000)
  const preview = grams && entryFor(food, grams, meal, day, filled ?? {})
  return (
    <Sheet title={food.name} footer={<button class="btn" disabled={!grams || !filled || (!!price && !toPrice(price))} onClick={() => addEntry(withPrice(preview, price)) && close(true)}>記到{MEALS[meal]}</button>}>
      <Warning food={food} />
      <div class="grid" role="group" aria-label="份量" style={{ gridTemplateColumns: `repeat(${portionOptions(food).length}, 1fr)` }}>
        {portionOptions(food).map(([label, g]) => <button class="pill" key={label} aria-pressed={grams === Math.round(g * 10) / 10} onClick={() => setText(String(Math.round(g * 10) / 10))}>{label}</button>)}
      </div>
      {!byPortion(food.id) && <Field label="份量" unit="g" inputMode="decimal" value={text} onInput={setText} error={text && !grams ? '請填 1～5000' : null} />}
      <MealPicker value={meal} onChange={setMeal} />
      <Nutrition entry={preview} />
      {missing.length > 0 && <NutrientFields fields={missing} title="資料裡沒有的營養素（可以不填）" texts={{ ...nutrientTexts(), ...edits }} onChange={setEdits} />}
      <Price value={price} onInput={setPrice} />
      {food.category === '包裝食品' && <p class="soft-text small">資料來源：Open Food Facts，請對照包裝。</p>}
      {brandOf(food) && <p class="soft-text small">{brandOf(food).note}</p>}
    </Sheet>
  )
}
export const Nutrition = ({ entry }) => (
  <div class="nutrition"><strong>{entry ? fmt(entry.kcal) : '—'}<small> 大卡</small></strong>
    {[['protein', '蛋白質'], ['carb', '碳水'], ['fat', '脂肪']].map(([k, label]) => <span key={k}>{label}<b>{entry?.[k] == null || (entry.partial?.[k] && !entry[k]) ? '—' : `${Math.round(entry[k] * 10) / 10}${entry.partial?.[k] ? '+' : ''} g`}</b></span>)}</div>
)

/** 自己填營養素：前三個直接看得到，糖、纖維、鈉收起來，已經有數字就先打開。 */
function NutrientFields({ texts, onChange, fields = NUTRIENT_FIELDS, title = '營養素（可以不填，沒填的當作不知道）' }) {
  const extra = fields.filter((f) => NUTRIENT_FIELDS.indexOf(f) > 2)
  const [all, setAll] = useState(extra.some(([k]) => texts[k]))
  return (
    <>
      <p class="soft-text">{title}</p>
      <div class="fields3">{fields.filter((f) => all || !extra.includes(f)).map(([k, label, unit, max]) => (
        <Field key={k} label={label} unit={unit} inputMode="decimal" value={texts[k]} onInput={(v) => onChange((old) => ({ ...old, [k]: v }))} error={texts[k].trim() && number(texts[k], 0, max) == null ? `0～${max}` : null} />
      ))}</div>
      {!all && extra.length > 0 && <button class="btn soft" onClick={() => setAll(true)}>再填{extra.map(([, label]) => label).join('、')}</button>}
    </>
  )
}

export function QuickSheet({ meal: firstMeal, day, name: firstName }) {
  const [meal, setMeal] = useState(firstMeal)
  const [name, setName] = useState(firstName)
  const [kcal, setKcal] = useState('')
  const [price, setPrice] = useState('')
  const [texts, setTexts] = useState(nutrientTexts())
  const nutrients = parseNutrients(texts)
  const value = number(kcal, 1, 5000)
  return (
    <Sheet title="輸入熱量" footer={<button class="btn" disabled={!value || !nutrients || (!!price && !toPrice(price))} onClick={() => addEntry(withPrice(quickEntry(name, value, meal, day, nutrients), price)) && close(true)}>記到{MEALS[meal]}</button>}>
      <Field label="熱量" unit="大卡" inputMode="numeric" value={kcal} onInput={setKcal} error={kcal && !value ? '請填 1～5000' : null} />
      <NutrientFields texts={texts} onChange={setTexts} />
      <Field label="名稱（可以不填）" maxLength={40} value={name} onInput={setName} />
      <MealPicker value={meal} onChange={setMeal} />
      <Price value={price} onInput={setPrice} />
    </Sheet>
  )
}

const EXTRA = ['protein', 'carb', 'fat', 'sugar', 'sodium']
/** 新增或修改自訂食物。填的是一份的量，存的時候換算成每 100 g。 */
export function FoodSheet({ meal, day, name: firstName = '', food, code }) {
  const per = (k) => (food?.[k] == null ? '' : String(Math.round(food[k] * ((food.serving ?? 100) / 100) * 10) / 10))
  const [form, setForm] = useState({ name: food?.name ?? firstName, grams: String(food ? food.serving ?? 100 : ''), kcal: per('kcal'), protein: per('protein'), carb: per('carb'), fat: per('fat'), sugar: per('sugar'), sodium: per('sodium') })
  const field = (k) => ({ value: form[k], onInput: (v) => setForm({ ...form, [k]: v }) })
  const grams = number(form.grams, 1, 5000)
  const kcal = number(form.kcal, 0, 5000)
  const macro = (k) => number(form[k], 0, k === 'sodium' ? 20_000 : 1000)
  const badMacro = EXTRA.some((k) => form[k].trim() && macro(k) == null)
  const save = () => {
    const f = 100 / grams
    const saved = { id: food?.id ?? (code ? barcodeId(code) : `U${newId()}`), name: form.name.trim(), alias: '', category: '', source: 'USER', serving: grams, unit: '份', kcal: kcal * f }
    for (const k of EXTRA) saved[k] = macro(k) == null ? null : macro(k) * f
    try { set('foods', (list) => [saved, ...list.filter((x) => x.id !== saved.id)]) } catch { notice('手機空間不夠，沒有存進去'); return }
    if (food) { close(); notice('改好了') } else swap('portion', { food: saved, meal, day })
  }
  return (
    <Sheet title={food ? '修改食物' : '新增食物'} footer={<button class="btn" disabled={!form.name.trim() || !grams || kcal == null || badMacro} onClick={save}>{food ? '儲存' : '儲存並選份量'}</button>}>
      <Field label="名稱" maxLength={40} {...field('name')} />
      <p class="soft-text">照包裝上的營養標示，填「一份」的量。</p>
      <div class="fields2"><Field label="一份" unit="g" inputMode="decimal" {...field('grams')} /><Field label="熱量" unit="大卡" inputMode="decimal" {...field('kcal')} /></div>
      <div class="fields3"><Field label="蛋白質" unit="g" inputMode="decimal" {...field('protein')} /><Field label="碳水" unit="g" inputMode="decimal" {...field('carb')} /><Field label="脂肪" unit="g" inputMode="decimal" {...field('fat')} /></div>
      <div class="fields2"><Field label="糖" unit="g" inputMode="decimal" {...field('sugar')} /><Field label="鈉" unit="mg" inputMode="decimal" {...field('sodium')} /></div>
      <p class="soft-text small">熱量以外的都可以不填。</p>
    </Sheet>
  )
}

export function EntrySheet({ entry }) {
  const [meal, setMeal] = useState(entry.meal)
  // 店家沒公布重量的用份數改，一份存成 100。
  const per = entry.grams && byPortion(entry.foodId) ? 100 : 1
  const [text, setText] = useState(String(Math.round(((entry.grams ?? entry.kcal) / per) * 10) / 10))
  const amount = per === 1 ? number(text, 1, 5000) : number(text, 0.1, 50)
  const value = amount && amount * per
  const [price, setPrice] = useState(String(entry.price ?? ''))
  const { foods } = useFoods()
  const food = foods.find((f) => f.id === entry.foodId)
  // 有克數的只補資料裡沒有的（店家沒公布）；補過的下次還能改。
  const fields = entry.grams ? missingFields(entry, food ?? entry) : NUTRIENT_FIELDS
  const [edits, setEdits] = useState({})
  // 沒有克數的改熱量時，營養素不會自己變；按「一起調整」才等比例換算。
  const [scaled, setScaled] = useState(entry)
  const base = !value ? entry : entry.grams ? rescale(entry, { grams: value, meal }) : scaled
  const nutrients = parseNutrients(edits, base)
  const scale = () => { setScaled(rescale(entry, { kcal: value, meal })); setEdits({}) }
  const canScale = !entry.grams && value && value !== Math.round(scaled.kcal * 10) / 10 && Object.values(nutrientTexts(entry)).some(Boolean)
  const next = { ...base, meal, kcal: entry.grams ? base.kcal : value, ...nutrients }
  const save = () => { set('diary', (d) => d.map((e) => (e.id === entry.id ? { ...next, price: toPrice(price) ?? null } : e))); close(); notice('改好了', () => set('diary', (d) => d.map((e) => (e.id === entry.id ? entry : e)))) }
  return (
    <Sheet title={entry.name} footer={<div class="row2"><button class="btn soft" onClick={() => { close(); removeEntry(entry) }}>刪除</button><button class="btn" disabled={!value || !nutrients || (!!price && !toPrice(price))} onClick={save}>儲存</button></div>}>
      <Field label={entry.grams ? '份量' : '熱量'} unit={per === 100 ? '份' : entry.grams ? 'g' : '大卡'} inputMode="decimal" value={text} onInput={setText} error={text && !value ? `請填 ${per === 100 ? '0.1～50' : '1～5000'}` : null} />
      {fields.length > 0 && <NutrientFields key={String(scaled.kcal)} fields={fields} title={entry.grams ? '資料裡沒有的營養素（可以不填）' : undefined} texts={{ ...nutrientTexts(base), ...edits }} onChange={setEdits} />}
      {canScale && <button class="btn soft" onClick={scale}>營養素跟著熱量一起調整</button>}
      <MealPicker value={meal} onChange={setMeal} />
      {entry.grams && <Nutrition entry={value && next} />}
      <Price value={price} onInput={setPrice} />
    </Sheet>
  )
}

export function MyFoodsPage() {
  useStore()
  const foods = get('foods')
  const remove = (food) => { set('foods', (l) => l.filter((f) => f.id !== food.id)); notice(`已刪除 ${food.name}`, () => set('foods', (l) => [food, ...l])) }
  return (
    <Page title="我新增的食物">
      {foods.length ? <div class="card list">{foods.map((f) => (
        <div class="row" key={f.id}><button class="row-text plain" onClick={() => open('food', { food: f })}><b>{f.name}</b><small>{portionText(f)}</small></button><button class="icon-btn" aria-label={`刪除 ${f.name}`} onClick={() => remove(f)}><Icon icon="trash" size={20} /></button></div>
      ))}</div> : <p class="soft-text">還沒有。記一筆時找不到的食物，可以按「新增食物」自己加。</p>}
      <p class="soft-text small">刪掉食物不會影響已經記好的紀錄。</p>
    </Page>
  )
}

// 飲食計畫：七日計畫、採購清單、冰箱。
import { useState } from 'preact/hooks'
import { dailyTarget, dayToDate, entryFor, epochDay, MAIN_MEALS, MEALS, newId } from './domain.js'
import { useFoods } from './foods.js'
import { cookable, makePlan, shoppingFor, STYLES, styleOf, swapSlot } from './plan.js'
import { get, set, useStore } from './store.js'
import { close, Field, fmt, Icon, notice, number, open, Page, Segments, Sheet } from './ui.jsx'

const RECIPES = __RECIPES__
const recipeOf = (slot) => (slot.recipe ? RECIPES.find((r) => r.name === slot.name) : null)
const DAYS = 7
const upcoming = (today) => get('plan').filter((s) => s.day >= today && s.day < today + DAYS)
/** 改掉一份清單，並給一個復原的提示。 */
function change(key, next, message) {
  const before = get(key)
  try { set(key, next) } catch { notice('手機空間不夠，沒有存進去'); return }
  if (message) notice(message, () => set(key, before))
}
/** 照計畫吃了：記進日記並打勾。資料庫裡有的食物照資料庫的營養記。 */
export function eatPlanned(slot, foods) {
  const food = slot.foodId && foods.find((f) => f.id === slot.foodId)
  const { day, meal, foodId, name, grams, kcal, protein, carb, fat } = slot
  const entry = food ? entryFor(food, grams, meal, day) : { id: newId(), day, meal, foodId, name, grams, kcal, protein, carb, fat, at: Date.now() }
  const done = (value) => set('plan', (p) => p.map((s) => (s.id === slot.id ? { ...s, done: value } : s)))
  try { set('diary', (d) => [...d, entry]) } catch { notice('手機空間不夠，沒有存進去'); return }
  done(true)
  notice(`已把${name}記到${MEALS[meal]}`, () => { set('diary', (d) => d.filter((e) => e.id !== entry.id)); done(false) })
}
function addShopping(lines) {
  // 同名又還沒買的用新的份量取代，不會重複出現。
  set('shopping', (list) => [...list.filter((i) => i.checked || !lines.some((l) => l.name === i.name)), ...lines.map((l) => ({ ...l, id: newId(), checked: false }))])
}

export function PlannerPage() {
  useStore()
  const [tab, setTab] = useState('plan')
  const View = { plan: PlanTab, shopping: ShoppingTab, pantry: PantryTab }[tab]
  return (
    <Page title="飲食計畫">
      <Segments label="分頁" options={[['plan', '七日計畫'], ['shopping', '採購清單'], ['pantry', '冰箱']]} value={tab} onChange={setTab} />
      <View go={setTab} />
    </Page>
  )
}

const useContext = () => {
  const { foods, ready } = useFoods()
  return { ready, foods, recipes: RECIPES, diet: get('diet'), target: dailyTarget(get('profile')).kcal }
}
function PlanTab({ go }) {
  const context = useContext()
  const today = epochDay()
  const plan = upcoming(today)
  const [style, setStyle] = useState(plan.length ? styleOf(plan) : 'EAT_OUT')
  const [arranging, setArranging] = useState(false)
  const arrange = () => {
    const next = makePlan({ ...context, start: today, style, seed: Math.floor(Math.random() * 1e6), kept: plan.filter((s) => s.done) })
    // 過去的計畫用不到了，順便清掉。
    change('plan', next, plan.length ? '重新排好了，已經吃過的留著' : null)
    setArranging(false)
  }
  const shop = () => {
    const lines = shoppingFor(plan.filter((s) => !s.done).map(recipeOf).filter(Boolean), get('pantry').map((p) => p.name))
    if (lines.length) { addShopping(lines); go('shopping') }
    notice(lines.length ? `加了 ${lines.length} 樣到採購清單` : '食材冰箱都有了')
  }
  const days = [...new Set(plan.map((s) => s.day))].sort((a, b) => a - b)
  const label = (d) => { const date = dayToDate(d).toLocaleDateString('zh-TW', { month: 'numeric', day: 'numeric', weekday: 'long' }); return d === today ? `今天 · ${date}` : d === today + 1 ? `明天 · ${date}` : date }
  return (
    <>
      {plan.length > 0 && <div class="chips"><button class="chip" onClick={() => setArranging(!arranging)}>{arranging ? '先不排' : '重新排'}</button>{plan.some((s) => s.recipe && !s.done) && <button class="chip" onClick={shop}>列出要買的食材</button>}</div>}
      {(!plan.length || arranging) && <div class="card">
        <b>{plan.length ? '重新排接下來 7 天' : '幫你排接下來 7 天'}</b>
        <p class="soft-text">依每天約 {fmt(context.target)} 大卡分配三餐，避開你不吃的東西，同一道菜隔 3 天以上。{plan.length > 0 && '已經吃過的會留著；只想換一餐的話，點那一餐就好。'}</p>
        <Segments label="排法" options={Object.entries(STYLES)} value={style} onChange={setStyle} />
        <button class="btn" disabled={!context.ready} onClick={arrange}>排計畫</button>
      </div>}
      {days.map((d) => {
        const slots = plan.filter((s) => s.day === d).sort((a, b) => MAIN_MEALS.indexOf(a.meal) - MAIN_MEALS.indexOf(b.meal))
        return (
          <section class="card list" key={d}>
            <div class="plan-day"><b>{label(d)}</b><small>約 {fmt(slots.reduce((n, s) => n + s.kcal, 0))} 大卡</small></div>
            {slots.map((s) => (
              <div class="row" key={s.id}>
                <button class="row-text plain" onClick={() => open('slot', { id: s.id })}><small>{MEALS[s.meal]}</small><b>{s.name}</b></button><span>{fmt(s.kcal)}</span>
                {s.done ? <small>已記錄</small> : d === today ? <button class="chip" disabled={!context.ready} onClick={() => eatPlanned(s, context.foods)}>吃了</button> : <Icon icon="caret_right" size={18} />}
              </div>
            ))}
          </section>
        )
      })}
    </>
  )
}

const RecipeBody = ({ recipe }) => (
  <>
    <p>1 人份約 {recipe.kcal} 大卡 · 蛋白質 {recipe.protein} g · 碳水 {recipe.carb} g · 脂肪 {recipe.fat} g</p>
    <ul class="ticks">{recipe.ingredients.map(([n, a]) => <li key={n}>{n} {a}</li>)}</ul>
    <p>{recipe.steps}</p>
    <p class="soft-text small">營養是用食材估算的，調味多寡會有差。</p>
  </>
)
export const RecipeSheet = ({ name }) => <Sheet title={name}><RecipeBody recipe={RECIPES.find((r) => r.name === name)} /></Sheet>
/** 計畫裡的一餐：自己煮的看作法，也可以換一道或移除。 */
export function SlotSheet({ id }) {
  useStore()
  const context = useContext()
  const plan = get('plan')
  const slot = plan.find((s) => s.id === id)
  if (!slot) return null
  const recipe = recipeOf(slot)
  const swap = () => {
    const next = swapSlot(slot, plan, { ...context, style: slot.recipe ? 'COOK' : 'EAT_OUT', seed: Math.floor(Math.random() * 1e6) })
    if (next) set('plan', (p) => p.map((s) => (s.id === id ? next : s)))
    else notice('沒有別的可以換了')
  }
  return (
    <Sheet title={slot.name} footer={!slot.done && <div class="row2"><button class="btn soft" onClick={() => { close(); change('plan', (p) => p.filter((s) => s.id !== id), `已移除${slot.name}`) }}>移除</button><button class="btn" disabled={!context.ready} onClick={swap}>換一道</button></div>}>
      {recipe ? <RecipeBody recipe={recipe} /> : <p>{MEALS[slot.meal]}，約 {fmt(slot.kcal)} 大卡{slot.protein != null && ` · 蛋白質 ${Math.round(slot.protein)} g`}</p>}
    </Sheet>
  )
}

function AddRow({ label, onAdd }) {
  const [name, setName] = useState('')
  const [amount, setAmount] = useState('')
  const submit = (e) => { e.preventDefault(); if (!name.trim()) return; onAdd(name.trim(), amount.trim()); setName(''); setAmount('') }
  return (
    <form class="add-row" onSubmit={submit}>
      <span class="box"><input aria-label={label} placeholder={label} maxLength={20} value={name} onInput={(e) => setName(e.currentTarget.value)} /></span>
      <span class="box"><input aria-label="數量" placeholder="數量" maxLength={12} value={amount} onInput={(e) => setAmount(e.currentTarget.value)} /></span>
      <button class="btn" disabled={!name.trim()}>加入</button>
    </form>
  )
}
const Remove = ({ from, item }) => <button class="icon-btn" aria-label={`刪除 ${item.name}`} onClick={() => change(from, (l) => l.filter((i) => i.id !== item.id), `已刪除 ${item.name}`)}><span class="x" /></button>

function ShoppingTab() {
  const items = [...get('shopping')].sort((a, b) => a.checked - b.checked)
  const check = (item) => set('shopping', (l) => l.map((i) => (i.id === item.id ? { ...i, checked: !i.checked } : i)))
  const store = () => {
    const bought = items.filter((i) => i.checked)
    set('pantry', (p) => [...p, ...bought.map(({ name, amount }) => ({ id: newId(), name, amount, expires: null }))])
    set('shopping', (l) => l.filter((i) => !i.checked))
    notice('已放進冰箱')
  }
  return (
    <>
      <AddRow label="要買什麼" onAdd={(name, amount) => addShopping([{ name, amount }])} />
      {items.length ? <div class="card list">{items.map((i) => (
        <div class="row" key={i.id}><label class="check"><input type="checkbox" checked={i.checked} onChange={() => check(i)} /><span class={i.checked ? 'struck' : undefined}>{i.name}</span><small>{i.amount}</small></label><Remove from="shopping" item={i} /></div>
      ))}</div> : <p class="soft-text">清單是空的。可以自己加，或到「七日計畫」排自己煮的菜，再按「列出要買的食材」。</p>}
      {items.some((i) => i.checked) && <button class="btn" onClick={store}>買好的放進冰箱</button>}
    </>
  )
}

const daysLeft = (left) => (left == null ? '點一下設定到期日' : left < 0 ? `過期 ${-left} 天了，丟掉比較安全` : left === 0 ? '今天到期' : `還有 ${left} 天到期`)
function PantryTab() {
  const today = epochDay()
  // 快到期的在前，沒填日期的在後。
  const items = [...get('pantry')].sort((a, b) => (a.expires ?? Infinity) - (b.expires ?? Infinity) || 0)
  const dishes = items.length ? cookable(RECIPES, items.map((i) => i.name), get('diet')) : []
  return (
    <>
      <AddRow label="冰箱裡有什麼" onAdd={(name, amount) => set('pantry', (p) => [...p, { id: newId(), name, amount, expires: null }])} />
      {dishes.length > 0 && <div class="card list"><p class="label">現在可以煮</p>{dishes.map(({ recipe, missing }) => (
        <div class="row" key={recipe.name}><button class="row-text plain" onClick={() => open('recipe', { name: recipe.name })}><b>{recipe.name}（{recipe.kcal} 大卡）</b><small>{missing.length ? `還缺 ${missing.map(([n]) => n).join('、')}` : '食材都有了'}</small></button>
          {missing.length > 0 && <button class="chip" onClick={() => { addShopping(missing.map(([name, amount]) => ({ name, amount }))); notice('缺的食材已加到採購清單') }}>加到採購</button>}</div>
      ))}</div>}
      {items.length ? <div class="card list">{items.map((i) => {
        const left = i.expires == null ? null : i.expires - today
        return <div class="row" key={i.id}><button class="row-text plain" onClick={() => open('expiry', { item: i })}><b>{i.name}</b><small class={left != null && left <= 2 ? 'warn' : undefined}>{daysLeft(left)}</small></button><small>{i.amount}</small><Remove from="pantry" item={i} /></div>
      })}</div> : <p class="soft-text">把冰箱裡的食材加進來，就會告訴你能煮什麼，快到期的也會排在最前面。</p>}
    </>
  )
}
export function ExpirySheet({ item }) {
  const today = epochDay()
  const [text, setText] = useState(item.expires == null ? '' : String(Math.max(0, item.expires - today)))
  const days = number(text, 0, 9999)
  const save = () => { set('pantry', (p) => p.map((i) => (i.id === item.id ? { ...i, expires: days == null ? null : today + Math.round(days) } : i))); close() }
  return (
    <Sheet title={`${item.name}還能放幾天？`} footer={<button class="btn" disabled={!!text && days == null} onClick={save}>儲存</button>}>
      <div class="chips">{[3, 7, 14].map((d) => <button key={d} class="chip" onClick={() => setText(String(d))}>{d} 天</button>)}</div>
      <Field label="天數（留空就不設定）" unit="天" inputMode="numeric" value={text} onInput={setText} />
    </Sheet>
  )
}

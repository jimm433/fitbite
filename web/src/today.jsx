import { useEffect, useState } from 'preact/hooks'
import { CUP_ML, dailyTarget, dayToDate, MAIN_MEALS, MASCOTS, MEALS, nextMeal, petBond, petLine, petMood, plainStreak, totals, waterGoal } from './domain.js'
import { useFoods } from './foods.js'
import { Mascot } from './mascot.jsx'
import { get, set, useStore } from './store.js'
import { Bar, fmt, Icon, notice, open } from './ui.jsx'
import { InstallBanner } from './install.jsx'

export const longDate = (day) => dayToDate(day).toLocaleDateString('zh-TW', { month: 'long', day: 'numeric', weekday: 'long' })
const MEAL_ICONS = { BREAKFAST: { icon: 'egg_crack' }, LUNCH: { icon: 'bowl_food' }, DINNER: { icon: 'bowl_steam' }, SNACK: { icon: 'cookie' }, LATE_NIGHT: { icon: 'moon' } }
export const mealIcon = (meal) => MEAL_ICONS[meal].icon

/** 加一杯或減一杯水，可以復原。 */
function changeWater(day, delta) {
  const before = get('water')[day] ?? 0
  const after = Math.max(0, before + delta)
  if (after !== before) set('water', (w) => ({ ...w, [day]: after }))
}
/** 摸摸：一天算一次親密度。 */
export const petOnce = (day) => { if (!get('pet').days.includes(day)) set('pet', (p) => ({ ...p, days: [...p.days, day] })) }

const Cells = ({ icon, filled, total, label }) => (
  <span class="cells" role="img" aria-label={label}><Icon icon={icon} size={13} />{Array.from({ length: total }, (_, i) => <i key={i} class={i < filled ? 'on' : ''} />)}</span>
)

/** 電子寵物機：上面三個狀態跟著今天的記錄走，下面三顆按鈕是最常做的事。 */
export function PetDevice({ day, hour, entries, target, water, goal }) {
  const pet = get('pet')
  const [reaction, setReaction] = useState(null)
  useEffect(() => { if (reaction) { const t = setTimeout(() => setReaction(null), 3500); return () => clearTimeout(t) } }, [reaction])
  const [mood] = petMood(hour, totals(entries).kcal, target.kcal)
  const main = MAIN_MEALS.filter((m) => entries.some((e) => e.meal === m)).length
  const bond = petBond(pet.days.length)
  return (
    <div class="cell device">
      <button class={pet.pixel ? 'screen lcd' : 'screen meadow'} aria-label={`看${MASCOTS[pet.mascot]}`} onClick={() => open('pet')}>
        <span class="status"><Cells icon="bowl_food_fill" filled={main} total={3} label={`三餐記了 ${main} 餐`} /><Cells icon="drop_fill" filled={Math.min(4, Math.floor((water * 4) / goal))} total={4} label={`喝水 ${water} ml`} /><Cells icon="heart_fill" filled={bond.hearts} total={4} label={`親密度 ${bond.hearts}／4`} /></span>
        <span class="bubble">{reaction?.line ?? petLine(mood === 'SLEEP', main, water, goal)}</span>
        <Mascot mascot={pet.mascot} action={reaction?.action ?? mood} pixel={pet.pixel} size={128} />
      </button>
      <div class="keys">
        <button onClick={() => open('record', { day })}><i><Icon icon="fork_knife_fill" size={20} /></i>餵飯</button>
        <button onClick={() => { changeWater(day, CUP_ML); setReaction({ action: 'WATER', line: '咕嚕咕嚕' }) }}><i><Icon icon="drop_fill" size={20} /></i>喝水</button>
        <button onClick={() => { petOnce(day); setReaction({ action: 'CHEER', line: '好開心' }) }}><i><Icon icon="hand_palm_fill" size={20} /></i>摸摸</button>
      </div>
    </div>
  )
}

export function Today({ day, hour }) {
  useStore()
  const profile = get('profile')
  const target = dailyTarget(profile)
  const diary = get('diary')
  const entries = diary.filter((e) => e.day === day)
  const sum = totals(entries)
  const left = target.kcal - sum.kcal
  const water = get('water')[day] ?? 0
  const goal = waterGoal(profile.weightKg)
  const waterStreak = plainStreak(new Set(Object.entries(get('water')).filter(([, ml]) => ml >= goal).map(([d]) => +d)), day)
  return (
    <main class="tab">
      <header class="tab-head"><h1>今天</h1><span>{longDate(day)}</span></header>
      <InstallBanner />
      <div class="bento">
        <button class="cell energy" onClick={() => open('goal')}>
          <span class="soft-text">{left >= 0 ? '還可以吃（大卡）' : '今天吃得比目標多（大卡）'}</span>
          <span class="energy-row"><strong class="big">{fmt(Math.abs(left))}</strong>
            {[['protein', '蛋白質'], ['carb', '碳水'], ['fat', '脂肪']].map(([k, label]) => <span class="macro" key={k}><small>{label}</small><Bar value={sum[k] / target[k]} /><b>{sum[k]}/{target[k]}</b></span>)}</span>
          <span class="hero-bar"><Bar value={sum.kcal / target.kcal} /></span>
          <span class="soft-text">已吃 {fmt(sum.kcal)}，目標 {fmt(target.kcal)}</span>
        </button>
        <PetDevice {...{ day, hour, entries, target, water, goal }} />
        <div class="cell water">
          <small>{waterStreak ? `喝水連 ${waterStreak} 天` : '喝水'}</small>
          <strong>{fmt(water)}</strong><small>/ {fmt(goal)} ml</small>
          <span class="cups" aria-hidden="true">{Array.from({ length: 8 }, (_, i) => <i key={i} class={i < Math.floor((water * 8) / goal) ? 'on' : ''} />)}</span>
          <span class="pm"><button aria-label="少一杯水" disabled={!water} onClick={() => changeWater(day, -CUP_ML)}>−</button><button aria-label="多一杯水" onClick={() => changeWater(day, CUP_ML)}>+</button></span>
        </div>
        <div class="cell meals">{MAIN_MEALS.map((m) => {
          const list = entries.filter((e) => e.meal === m)
          return <button key={m} aria-label={`記${MEALS[m]}`} onClick={() => open('record', { meal: m, day })}><Icon icon={mealIcon(m)} /><small>{MEALS[m]}</small>{list.length ? <b>{fmt(totals(list).kcal)}</b> : <i class="dot-plus"><Icon icon="plus" size={14} /></i>}</button>
        })}</div>
        <NextMeal {...{ day, hour, entries, left, gap: target.protein - sum.protein, diary }} />
      </div>
    </main>
  )
}

function NextMeal({ day, hour, entries, left, gap, diary }) {
  const { foods, ready } = useFoods()
  const [shift, setShift] = useState(0)
  if (!ready) return null
  const plan = nextMeal({
    foods, remaining: left, proteinGap: gap, hour, day, shift, diet: get('diet'),
    logged: new Set(entries.map((e) => e.meal)),
    recent: new Set(diary.filter((e) => e.day > day - 3 && e.foodId).map((e) => e.foodId)),
  })
  const picks = plan.light ? plan.items : [...plan.meals.slice(0, 2), ...plan.items].slice(0, 3)
  const meal = plan.meal ?? 'SNACK'
  return (
    <div class="cell next">
      <div class="next-head"><span><small>{plan.light ? '嘴饞的話可以吃' : `${MEALS[plan.meal]}可以吃`}</small>{plan.gentle && <small>今天吃得差不多了，這餐清淡一點，但還是要吃。</small>}</span><button class="chip" onClick={() => setShift(shift + 1)}>換一批</button></div>
      {picks.length ? <div class="list">{picks.map((p) => (
        <button class="row" key={p.food.id} onClick={() => open('portion', { food: p.food, meal, day, grams: p.grams })}><span class="row-text"><b>{p.label}</b><small>{p.text} · {fmt(p.kcal)} 大卡 · 蛋白質 {p.protein} g</small></span><Icon icon="plus" size={20} /></button>
      ))}</div> : <p class="soft-text">依你的飲食偏好找不到合適的，可以到「我的 → 飲食偏好」調整。</p>}
      {(get('diet').type !== 'ANY' || get('diet').avoid.length > 0) && <p class="soft-text small">成分是從資料與名稱推測的，過敏的人請再確認。</p>}
    </div>
  )
}

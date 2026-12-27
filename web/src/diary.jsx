import { useState } from 'preact/hooks'
import { amount, missingMacros, amountText, dailyTarget, dayToDate, MEALS, micros, newId, totals, waterGoal } from './domain.js'
import { report, spending } from './plan.js'
import { addEntries, removeEntry } from './record.jsx'
import { get, set, useStore } from './store.js'
import { longDate, mealIcon } from './today.jsx'
import { Bar, close, Field, fmt, Icon, notice, number, open, Segments, Sheet } from './ui.jsx'

export function Diary({ day: today }) {
  useStore()
  const [view, setView] = useState('day')
  return (
    <main class="tab">
      <header class="tab-head"><h1>日記</h1></header>
      <Segments label="檢視" options={[['day', '每天'], ['report', '報表']]} value={view} onChange={setView} />
      {view === 'day' ? <Day today={today} /> : <Report today={today} />}
    </main>
  )
}

function Day({ today }) {
  const [back, setBack] = useState(0)
  const day = today - back
  const entries = get('diary').filter((e) => e.day === day).sort((a, b) => a.at - b.at)
  const sum = totals(entries)
  const missing = missingMacros(entries)
  const target = dailyTarget(get('profile'))
  const title = back === 0 ? '今天' : back === 1 ? '昨天' : `${back} 天前`
  return (
    <>
      <div class="day-nav"><span><small>{longDate(day)}</small><h2>{title}</h2></span>
        <button class="icon-btn" aria-label="前一天" onClick={() => setBack(back + 1)}><Icon icon="arrow_left" /></button>
        <button class="icon-btn flip" aria-label="後一天" disabled={!back} onClick={() => setBack(back - 1)}><Icon icon="arrow_left" /></button></div>
      <div class="card hero"><span><small>已攝取</small><strong>{fmt(sum.kcal)} 大卡</strong><small>目標 {fmt(target.kcal)}{day === today && sum.kcal < target.kcal ? `，還可以吃 ${fmt(target.kcal - sum.kcal)}` : ''}</small>{missing > 0 && <small>有 {missing} 筆營養素不齊，實際會再多一點</small>}</span>
        <span class="right">蛋白質 {amount(sum.protein, sum.partial.protein)} g<br />碳水 {amount(sum.carb, sum.partial.carb)} g<br />脂肪 {amount(sum.fat, sum.partial.fat)} g</span></div>
      <div class="card list">{Object.keys(MEALS).map((m) => {
        const list = entries.filter((e) => e.meal === m)
        const before = list.length ? [] : get('diary').filter((e) => e.day === day - 1 && e.meal === m)
        const copy = () => addEntries(before.map((e) => ({ ...e, id: newId(), day, at: Date.now() })), `已加入${MEALS[m]}`)
        return (
          <section class="meal" key={m}>
            <div class="row static"><span class="badge"><Icon icon={mealIcon(m)} /></span><span class="row-text"><b>{MEALS[m]}</b><small>{list.length ? `${fmt(totals(list).kcal)} 大卡` : '還沒記'}</small></span><button class="add" aria-label={`記${MEALS[m]}`} onClick={() => open('record', { meal: m, day })}><Icon icon="plus" size={18} /></button></div>
            {list.map((e) => (
              <div class="entry" key={e.id}><button onClick={() => open('entry', { entry: e })}><span>{e.name}<small>{amountText(e) || '手動輸入'}{e.protein != null && ` · 蛋白質 ${Math.round(e.protein * 10) / 10} g`}</small></span><b>{fmt(e.kcal)}</b></button><button class="icon-btn" aria-label={`刪除 ${e.name}`} onClick={() => removeEntry(e)}><span class="x" /></button></div>
            ))}
            {before.length > 0 && <button class="meal-link" onClick={copy}>照前一天的，{before.length} 項 {fmt(totals(before).kcal)} 大卡</button>}
            {list.length > 1 && <button class="meal-link" onClick={() => open('saveTemplate', { meal: m, entries: list })}>存成常用組合</button>}
          </section>
        )
      })}</div>
      {entries.length > 0 && <Micros entries={entries} />}
    </>
  )
}

function Micros({ entries }) {
  const m = micros(entries)
  const show = (v, unit) => (v == null ? '—' : `${fmt(v)} ${unit}`)
  return (
    <div class="card">
      <div class="micros"><span><small>膳食纖維</small><b>{show(m.fiber, 'g')}</b><small>建議 25 g 以上</small></span><span><small>鈉</small><b>{show(m.sodium, 'mg')}</b><small>建議 2,400 mg 內</small></span><span><small>糖</small><b>{show(m.sugar, 'g')}</b><small>含天然的糖</small></span></div>
      {m.partial && <small>有些食物沒有這幾項資料，實際會再多一點</small>}
    </div>
  )
}

function Spending({ today, span }) {
  const { budget } = get('settings')
  const s = spending(get('diary'), { today, span, budget })
  return (
    <div class="card">
      <div class="plan-day"><b>飲食花費</b><button class="chip" onClick={() => open('budget')}>{budget ? `預算 ${fmt(budget)} 元／天` : '設定每日預算'}</button></div>
      {!s ? <p class="soft-text">記錄食物時填上花費，這裡就會幫你加總。已經記的，點那筆紀錄也能補填。</p> : <>
        <b>今天花了 {fmt(s.today)} 元{budget > 0 && (s.today <= budget ? `，預算還有 ${fmt(budget - s.today)} 元` : `，比預算多 ${fmt(s.today - budget)} 元`)}</b>
        {budget > 0 && <Bar value={s.today / budget} />}
        <p class="soft-text">近 {span} 天共 {fmt(s.total)} 元，平均每天 {fmt(s.average)} 元（有記花費的 {s.days} 天）{s.over > 0 && `，${s.over} 天超過預算`}</p>
        <small>{s.meals.map(([m, v]) => `${MEALS[m]} ${fmt(v)}`).join(' · ')}</small>
      </>}
    </div>
  )
}
export function BudgetSheet() {
  const { budget } = get('settings')
  const [text, setText] = useState(String(budget ?? ''))
  const value = number(text, 1, 100_000)
  const save = (v) => { set('settings', (s) => ({ ...s, budget: v })); close(); notice(v ? '預算設好了' : '已取消預算') }
  return (
    <Sheet title="每日飲食預算" footer={<div class={budget ? 'row2' : undefined}>{budget && <button class="btn soft" onClick={() => save(null)}>不設預算</button>}<button class="btn" disabled={!value} onClick={() => save(Math.round(value))}>儲存</button></div>}>
      <Field label="每天大約" unit="元" inputMode="numeric" placeholder="300" value={text} onInput={setText} error={text && !value ? '請填 1～100000' : null} />
      <p class="soft-text">花掉一半以上預算的東西，下一餐就不會推薦。</p>
    </Sheet>
  )
}

function Report({ today }) {
  const [span, setSpan] = useState(7)
  const profile = get('profile')
  const target = dailyTarget(profile)
  const r = report(get('diary'), { today, span, target, water: get('water'), waterGoal: waterGoal(profile.weightKg) })
  const short = (d) => dayToDate(d).toLocaleDateString('zh-TW', { month: 'numeric', day: 'numeric' })
  const picker = <Segments label="期間" options={[[7, '近 7 天'], [30, '30 天'], [90, '90 天']]} value={span} onChange={setSpan} />
  if (!r) return <>{picker}<div class="card center"><p class="soft-text">這段時間還沒有紀錄。記錄幾餐之後，這裡會有熱量和營養的趨勢。</p></div></>
  const top = Math.max(target.kcal * 1.2, ...r.bars.map((b) => b.kcal))
  const marks = span === 7 ? r.days.map((d) => dayToDate(d.day).toLocaleDateString('zh-TW', { weekday: 'narrow' })) : [0, Math.floor(span / 2), span - 1].map((i) => short(r.days[i].day))
  return (
    <>
      {picker}
      <div class="card">
        <div class="report-top"><span><small>{r.withoutToday ? '平均（不含今天）' : '平均'}</small><strong>{fmt(r.average)} 大卡</strong></span><span class="right"><small>在目標範圍內</small><strong>{r.inRange} / {span} 天</strong></span></div>
        <div class="chart" role="img" aria-label={`近 ${span} 天的熱量，平均 ${fmt(r.average)} 大卡，目標 ${fmt(target.kcal)} 大卡`}>
          <i class="goal-line" style={{ bottom: `${(target.kcal / top) * 100}%` }} />
          {r.bars.map((b) => <span key={b.day} class={!b.logged ? 'none' : r.over(b) ? 'over' : undefined} style={{ height: b.logged ? `${Math.max(3, (b.kcal / top) * 100)}%` : '4px' }} />)}
        </div>
        <div class={span === 7 ? 'chart-labels week' : 'chart-labels'}>{marks.map((m, i) => <span key={i}>{m}</span>)}</div>
        <small>虛線是目標 {fmt(target.kcal)} 大卡{span > 31 && '，每根長條是一週的平均'}</small>
        {r.tooLow > 0 && <p class="soft-text">有 {r.tooLow} 天吃得比目標少很多。吃太少會讓身體更難瘦，記得吃飽喔。</p>}
      </div>
      <div class="card">
        <p class="label">營養素（有記錄的 {r.loggedDays} 天平均）</p>
        {r.macros.map((m) => <span class="macro-line" key={m.label}><span>{m.label}</span><small>{amount(m.average, m.partial)} / {m.target} g</small><Bar value={m.average / m.target} /></span>)}
        {r.missing > 0 && <small>有 {r.missing} 筆營養素不齊，實際會再多一點。點那筆紀錄可以補填。</small>}
        <p class="label">三餐熱量分布（平均大卡）</p>
        <div class="shares">{r.meals.map((m) => <span key={m.meal}><b>{m.percent}%</b><small>{MEALS[m.meal]}</small><small>{fmt(m.average)}</small></span>)}</div>
        {r.tips.map((t) => <p class="soft-text" key={t}>{t}</p>)}
      </div>
      {r.water && <div class="card report-top"><span><small>每天喝水（有資料的日子平均）</small><strong>{fmt(r.water.average)} ml</strong></span><span class="right"><small>達標</small><strong>{r.water.goalDays} 天</strong></span></div>}
      <Spending today={today} span={span} />
      {r.top.length > 0 && <div class="card"><p class="label">最常吃</p>{r.top.map(([name, times], i) => <div class="top-food" key={name}><span>{i + 1}. {name}</span><small>{times} 次</small></div>)}</div>}
    </>
  )
}

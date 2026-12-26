import { useState } from 'preact/hooks'
import { dailyTarget, dayToDate, MEALS, newId, totals } from './domain.js'
import { addEntries, removeEntry } from './record.jsx'
import { get, useStore } from './store.js'
import { longDate, mealIcon } from './today.jsx'
import { fmt, Icon, open, Segments } from './ui.jsx'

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
  const target = dailyTarget(get('profile'))
  const title = back === 0 ? '今天' : back === 1 ? '昨天' : `${back} 天前`
  return (
    <>
      <div class="day-nav"><span><small>{longDate(day)}</small><h2>{title}</h2></span>
        <button class="icon-btn" aria-label="前一天" onClick={() => setBack(back + 1)}><Icon icon="arrow_left" /></button>
        <button class="icon-btn flip" aria-label="後一天" disabled={!back} onClick={() => setBack(back - 1)}><Icon icon="arrow_left" /></button></div>
      <div class="card hero"><span><small>已攝取</small><strong>{fmt(sum.kcal)} 大卡</strong><small>目標 {fmt(target.kcal)}{day === today && sum.kcal < target.kcal ? `，還可以吃 ${fmt(target.kcal - sum.kcal)}` : ''}</small></span>
        <span class="right">蛋白質 {sum.protein} g<br />碳水 {sum.carb} g<br />脂肪 {sum.fat} g</span></div>
      <div class="card list">{Object.keys(MEALS).map((m) => {
        const list = entries.filter((e) => e.meal === m)
        const before = list.length ? [] : get('diary').filter((e) => e.day === day - 1 && e.meal === m)
        const copy = () => addEntries(before.map((e) => ({ ...e, id: newId(), day, at: Date.now() })), `已加入${MEALS[m]}`)
        return (
          <section class="meal" key={m}>
            <div class="row static"><span class="badge"><Icon icon={mealIcon(m)} /></span><span class="row-text"><b>{MEALS[m]}</b><small>{list.length ? `${fmt(totals(list).kcal)} 大卡` : '還沒記'}</small></span><button class="add" aria-label={`記${MEALS[m]}`} onClick={() => open('record', { meal: m, day })}><Icon icon="plus" size={18} /></button></div>
            {list.map((e) => (
              <div class="entry" key={e.id}><button onClick={() => open('entry', { entry: e })}><span>{e.name}<small>{e.grams ? `${fmt(e.grams)} g` : '手動輸入'}{e.protein != null && ` · 蛋白質 ${Math.round(e.protein * 10) / 10} g`}</small></span><b>{fmt(e.kcal)}</b></button><button class="icon-btn" aria-label={`刪除 ${e.name}`} onClick={() => removeEntry(e)}><span class="x" /></button></div>
            ))}
            {before.length > 0 && <button class="meal-link" onClick={copy}>照前一天的，{before.length} 項 {fmt(totals(before).kcal)} 大卡</button>}
            {list.length > 1 && <button class="meal-link" onClick={() => open('saveTemplate', { meal: m, entries: list })}>存成常用組合</button>}
          </section>
        )
      })}</div>
    </>
  )
}

function Report({ today }) {
  const [span, setSpan] = useState(7)
  const target = dailyTarget(get('profile'))
  const byDay = Map.groupBy ? Map.groupBy(get('diary'), (e) => e.day) : get('diary').reduce((m, e) => m.set(e.day, [...(m.get(e.day) ?? []), e]), new Map())
  // 平均不含還沒吃完的今天。
  const days = Array.from({ length: span }, (_, i) => today - span + i)
  const logged = days.filter((d) => byDay.has(d)).map((d) => totals(byDay.get(d)))
  const avg = (k) => Math.round(logged.reduce((s, t) => s + t[k], 0) / logged.length)
  const kcal = days.map((d) => (byDay.has(d) ? totals(byDay.get(d)).kcal : 0))
  const top = Math.max(target.kcal * 1.2, ...kcal)
  const label = (d) => dayToDate(d).toLocaleDateString('zh-TW', { month: 'numeric', day: 'numeric' })
  return (
    <>
      <Segments label="期間" options={[[7, '7 天'], [30, '30 天']]} value={span} onChange={setSpan} />
      {logged.length ? <>
        <div class="card">
          <small class="soft-text">平均每天（有記錄的 {logged.length} 天，不含今天）</small>
          <strong class="mid">{fmt(avg('kcal'))} 大卡</strong>
          <div class="chart" role="img" aria-label={`過去 ${span} 天的熱量，平均 ${fmt(avg('kcal'))} 大卡，目標 ${fmt(target.kcal)} 大卡`}>
            <i class="goal-line" style={{ bottom: `${(target.kcal / top) * 100}%` }} />
            {kcal.map((v, i) => <span key={days[i]} style={{ height: `${(v / top) * 100}%` }} />)}
          </div>
          <div class="chart-labels"><span>{label(days[0])}</span><span>虛線是目標 {fmt(target.kcal)}</span><span>{label(today - 1)}</span></div>
        </div>
        <div class="card three">{[['protein', '蛋白質'], ['carb', '碳水'], ['fat', '脂肪']].map(([k, name]) => <span key={k}><small>{name}</small><b>{avg(k)} g</b><small>目標 {target[k]} g</small></span>)}</div>
      </> : <div class="card center"><p class="soft-text">這段時間還沒有紀錄。今天記的，明天就會出現在這裡。</p></div>}
    </>
  )
}

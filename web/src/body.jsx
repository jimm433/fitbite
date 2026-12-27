// 體脂率與腰圍，一天一筆。
import { useState } from 'preact/hooks'
import { dayToDate, epochDay } from './domain.js'
import { METRICS } from './metrics.js'
import { get, set } from './store.js'
import { Field, Icon, notice, number, Segments } from './ui.jsx'

export const shortDate = (d) => dayToDate(d).toLocaleDateString('zh-TW', { month: 'numeric', day: 'numeric' })
/** [history] 由舊到新的 [日子, 數字]。 */
export function LineChart({ history, label, unit }) {
  if (history.length < 2) return null
  const [first, last] = [history[0], history.at(-1)]
  const values = history.map(([, v]) => v)
  const lo = Math.min(...values) - 0.5
  const hi = Math.max(...values) + 0.5
  const points = history.map(([d, v]) => [6 + ((d - first[0]) / (last[0] - first[0])) * 288, 94 - ((v - lo) / (hi - lo)) * 88])
  return <><svg class="line" viewBox="0 0 300 100" role="img" aria-label={`${label}從 ${first[1]} 到 ${last[1]} ${unit}`}><polyline points={points.map((p) => p.join()).join(' ')} fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" /><circle cx={points.at(-1)[0]} cy={points.at(-1)[1]} r="4" fill="currentColor" /></svg><div class="chart-labels"><span>{shortDate(first[0])}　{first[1]} {unit}</span><span>{shortDate(last[0])}　{last[1]} {unit}</span></div></>
}

export function BodyMetrics() {
  const [metric, setMetric] = useState('BODY_FAT')
  const [text, setText] = useState('')
  const today = epochDay()
  const { label, unit, range, hint } = METRICS[metric]
  const all = get('metrics')
  const change = (list) => set('metrics', (m) => ({ ...m, [metric]: list }))
  const history = Object.entries(all[metric] ?? {}).map(([d, v]) => [+d, v]).filter(([d]) => d >= today - 180).sort(([a], [b]) => a - b)
  const latest = history.at(-1)
  const value = number(text, ...range)
  const diff = latest && Math.round((latest[1] - history[0][1]) * 10) / 10
  const undo = (message) => notice(message, () => set('metrics', all))
  return (
    <div class="card">
      <Segments label="項目" options={Object.entries(METRICS).map(([k, m]) => [k, m.label])} value={metric} onChange={(m) => { setMetric(m); setText('') }} />
      {latest && <b>最近 {latest[1]} {unit}{history.length > 1 && `，半年內${diff ? `${diff < 0 ? '少' : '多'}了 ${Math.abs(diff).toFixed(1)}` : '沒有變化'}`}</b>}
      <LineChart {...{ history, label, unit }} />
      <Field label={`今天的${label}`} unit={unit} inputMode="decimal" placeholder={String(latest?.[1] ?? hint)} value={text} onInput={setText} error={text && !value ? `請填 ${range.join('～')}` : null} />
      <button class="btn soft" disabled={!value} onClick={() => { change({ ...all[metric], [today]: Math.round(value * 10) / 10 }); setText(''); undo('記好了') }}>記下來</button>
      {history.length > 0 && <div class="list">{[...history].reverse().slice(0, 5).map(([d, v]) => <div class="row static" key={d}><span class="row-text"><b>{v} {unit}</b><small>{shortDate(d)}</small></span><button class="icon-btn" aria-label={`刪除 ${shortDate(d)} 的${label}`} onClick={() => { const { [d]: _, ...rest } = all[metric]; change(rest); undo('已刪除') }}><Icon icon="trash" size={20} /></button></div>)}</div>}
    </div>
  )
}

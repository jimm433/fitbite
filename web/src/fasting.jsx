// 斷食時間：問幾題、推薦適合的時間，開始後看一整天的時鐘。和 Android 版的 FastingScreen、FastingDial、FastingStrip 一致。
import { useEffect, useState } from 'preact/hooks'
import { MEALS } from './domain.js'
import { activePlan, advise, blockOf, BREAKFAST, closeOf, CONDITIONS, DAY_HOURS, DAY_MIN, DEFAULT_ANSWERS, duration, eatMinutes, EXPERIENCE, hm, HOURS, LATE, mealsOf, minuteOf, NIGHT_HOURS, nowOf, openFor, planLabel, regularMeals, SHIFTS, wrap } from './fasting.js'
import { get, set, useStore } from './store.js'
import { Bar, close, Icon, notice, open, Page, Row, Segments, Toggle } from './ui.jsx'

const MEAL_ICONS = { BREAKFAST: 'egg_crack', LUNCH: 'bowl_food', DINNER: 'bowl_steam' }
const save = (x) => set('fasting', (f) => ({ ...f, ...x }))

/** 每分鐘更新的現在時間。 */
export function useMinute() {
  const [now, setNow] = useState(() => new Date())
  useEffect(() => {
    let t
    const tick = () => { setNow(new Date()); clearTimeout(t); t = setTimeout(tick, 60_000 - (Date.now() % 60_000)) }
    t = setTimeout(tick, 60_000 - (Date.now() % 60_000))
    document.addEventListener('visibilitychange', tick)
    return () => { clearTimeout(t); document.removeEventListener('visibilitychange', tick) }
  }, [])
  return now
}
/** 現在的斷食狀態；沒開是 null。 */
export function fastingNow(at) {
  const f = get('fasting')
  const plan = activePlan(f, get('profile'))
  return plan && nowOf(plan, at, f.rest)
}
export const fastingSummary = () => { const p = activePlan(get('fasting'), get('profile')); return p ? `${planLabel(p)} 吃東西` : '回答幾題，幫你挑適合的吃飯時間' }

// ---- 首頁的一行 ----
export function FastingStrip() {
  const now = fastingNow(useMinute())
  if (!now) return null
  const until = hm(minuteOf(now.until))
  const [title, text] = {
    EATING: [`還有 ${duration(now.left)}可以吃`, `吃到 ${until}`],
    FASTING: [`再 ${duration(now.left)}可以吃`, `${until} 開始，餓了可以先吃`],
    RESTING: ['這次先不斷食', `想吃就吃，${until} 再照常開始`],
  }[now.phase]
  const length = 2 * Math.PI * 18
  return (
    <button class="fast-strip" onClick={() => open('fasting')}>
      <span class="fast-ring"><svg viewBox="0 0 40 40" width="40" height="40" aria-hidden="true"><circle cx="20" cy="20" r="18" />{now.phase !== 'RESTING' && <circle class="on" cx="20" cy="20" r="18" stroke-dasharray={`${length * (1 - now.fraction)} ${length}`} />}</svg><Icon icon={now.phase === 'FASTING' ? 'moon' : 'fork_knife'} size={18} /></span>
      <span class="row-text"><b>{title}</b><small>{text}</small></span><Icon icon="caret_right" size={18} />
    </button>
  )
}

// ---- 一天的時鐘 ----
const C = 136
const R = 119
const angle = (m) => ((m - 720) / DAY_MIN) * 2 * Math.PI - Math.PI / 2
const point = (m, r = R) => [C + r * Math.cos(angle(m)), C + r * Math.sin(angle(m))]
function arc(from, minutes) {
  const [x1, y1] = point(from)
  const [x2, y2] = point(from + minutes)
  return `M${x1} ${y1}A${R} ${R} 0 ${minutes > DAY_MIN / 2 ? 1 : 0} 1 ${x2} ${y2}`
}
/** 圓頭多出來的半個線寬換算成分鐘，扣掉才會剛好停在時間上。 */
const CAP = (13 / R / (2 * Math.PI)) * DAY_MIN
/** 中午在上、半夜在下。粗的一段可以吃，小點是用餐時間，月亮是睡覺，圓鈕是現在。 */
function Dial({ plan, meals, answers, at, faded, children }) {
  const asleep = answers.wake - wrap(answers.wake - answers.sleep) / 2
  const now = at && minuteOf(at)
  const near = at && Math.abs(wrap(now - asleep + 720) - 720) <= 75
  const [mx, my] = point(asleep)
  const label = `${plan ? `${hm(plan.open)} 到 ${hm(closeOf(plan))} 吃東西。` : ''}${meals.map((m) => `${MEALS[m.meal]} ${hm(m.minute)}`).join('，')}`
  return (
    <div class="dial">
      <svg viewBox="0 0 272 272" role="img" aria-label={label}>
        <circle class="track" cx={C} cy={C} r={R} />
        {plan && <path class={faded ? 'eat faded' : 'eat'} d={arc(plan.open + CAP, eatMinutes(plan) - CAP * 2)} />}
        {meals.map((m) => { const [x, y] = point(m.minute + (plan?.open === m.minute ? 24 : 0)); return <circle key={m.meal} class={plan ? 'meal' : 'meal alone'} cx={x} cy={y} r="5" /> })}
        {Array.from({ length: 12 }, (_, i) => { const h = i * 2; const big = h % 6 === 0; const [a, b] = point(h * 60, R - 19); const [c, d] = point(h * 60, R - 19 - (big ? 6 : 3)); return <line key={h} class={big ? 'big' : ''} x1={a} y1={b} x2={c} y2={d} /> })}
        {[[12, 0], [18, 0], [0, 0], [6, 0]].map(([h]) => { const [x, y] = point(h * 60, R - 36); return <text key={h} x={x} y={y}>{h}</text> })}
        {at && (() => { const [x, y] = point(now); return <><circle class="knob" cx={x} cy={y} r="17" /><circle class="knob-in" cx={x} cy={y} r="13" /></> })()}
      </svg>
      {!near && <span class="sleep" style={{ left: `${(mx / 272) * 100}%`, top: `${(my / 272) * 100}%` }}><Icon icon="moon" size={18} /></span>}
      <div class="dial-text">{children}</div>
    </div>
  )
}
const MealTimes = ({ title, meals }) => (
  <>
    <h3>{title}</h3>
    <div class="card meal-times">{meals.map((m) => <span key={m.meal}><Icon icon={MEAL_ICONS[m.meal]} size={26} /><small>{MEALS[m.meal]}</small><b>{hm(m.minute)}</b></span>)}</div>
    <p class="soft-text">中間餓了可以吃點心，不用忍。</p>
  </>
)
const Stepper = ({ title, value, onChange }) => (
  <div class="stepper"><b>{title}</b>
    <button class="add quiet" aria-label={`${title}早半小時`} onClick={() => onChange(wrap(value - 30))}>−</button>
    <input type="time" aria-label={`${title}時間`} value={hm(value)} onChange={(e) => { const [h, m] = e.currentTarget.value.split(':').map(Number); if (Number.isFinite(h) && Number.isFinite(m)) onChange(h * 60 + m) }} />
    <button class="add quiet" aria-label={`${title}晚半小時`} onClick={() => onChange(wrap(value + 30))}>＋</button>
  </div>
)

// ---- 問題 ----
/** 一次只問一題，單選的點了就到下一題。[adjust]：直接調整現在的時間。 */
export function FastingAskPage({ step = 0, answers = DEFAULT_ANSWERS, reached = 0 }) {
  const [a, setA] = useState(answers)
  const [none, setNone] = useState(reached > 4 && !answers.conditions.length)
  const steps = blockOf(get('profile')) ? 1 : 5
  const answered = step < reached
  // 每一題是自己的一頁，往右滑就回上一題。
  const next = (x = a) => {
    setA(x)
    const seen = Math.max(reached, step + 1)
    if (step + 1 < steps) open('fastingAsk', { step: step + 1, answers: x, reached: seen })
    else open('fastingResult', { answers: x })
  }
  const choices = (all, key) => <div class="choices" role="group">{Object.entries(all).map(([k, [title, text]]) => <button key={k} aria-pressed={answered && a[key] === k} onClick={() => next({ ...a, [key]: k })}><b>{title}</b><small>{text}</small></button>)}</div>
  const pickShift = (shift) => {
    const untouched = [DAY_HOURS, NIGHT_HOURS].some((h) => h.wake === a.wake && h.sleep === a.sleep)
    setA({ ...a, shift, ...(untouched && (shift === 'NIGHT' ? NIGHT_HOURS : DAY_HOURS)) })
  }
  const footer = step === 0 ? <button class="btn" onClick={() => next()}>{steps === 1 ? '看適合我的時間' : '下一題'}</button>
    : step === 4 ? <button class="btn" disabled={!none && !a.conditions.length} onClick={() => next()}>看適合我的時間</button> : null
  return (
    <Page title="斷食時間" footer={footer}>
      {steps > 1 && <><Bar value={(step + 1) / steps} /><small>{step + 1} / {steps}</small></>}
      {step === 0 && <>
        <h2 class="question">你平常幾點起床、幾點睡？</h2>
        <p class="soft-text">回答幾題，幫你挑適合的吃飯時間。斷食的減重效果和每天少吃一點差不多，好處是規則簡單，不用一直算。</p>
        <Segments label="作息" options={Object.entries(SHIFTS)} value={a.shift} onChange={pickShift} />
        <div class="card steppers"><Stepper title="起床" value={a.wake} onChange={(wake) => setA({ ...a, wake })} /><Stepper title="睡覺" value={a.sleep} onChange={(sleep) => setA({ ...a, sleep })} /></div>
        {a.shift === 'ROTATING' && <p class="soft-text">輪班的話，填最近比較常上的那一班就好，之後隨時可以調。</p>}
      </>}
      {step === 1 && <><h2 class="question">你會吃早餐嗎？</h2>{choices(BREAKFAST, 'breakfast')}</>}
      {step === 2 && <><h2 class="question">多久吃一次宵夜？</h2>{choices(LATE, 'late')}</>}
      {step === 3 && <><h2 class="question">以前試過斷食嗎？</h2>{choices(EXPERIENCE, 'experience')}</>}
      {step === 4 && <>
        <h2 class="question">有下面這些情況嗎？</h2>
        <p class="soft-text">可以多選。這些只存在你的手機裡，用來避開不適合你的方法。</p>
        <div class="card">
          {Object.entries(CONDITIONS).map(([k, [title, text]]) => <Toggle key={k} title={title} text={text} checked={a.conditions.includes(k)} onChange={(on) => { setNone(false); setA({ ...a, conditions: on ? [...a.conditions, k] : a.conditions.filter((c) => c !== k) }) }} />)}
          <Toggle title="都沒有" checked={none} onChange={(on) => { setNone(on); if (on) setA({ ...a, conditions: [] }) }} />
        </div>
      </>}
    </Page>
  )
}

/** 推薦結果；[current] 是正在用的時間，只做調整。 */
export function FastingResultPage({ answers, current }) {
  const advice = advise(answers, get('profile'))
  const best = advice.plan
  const [plan, setPlan] = useState(current && current.hours <= advice.maxHours ? current : best)
  const [asked, setAsked] = useState(!!current)
  // 問題和結果都關掉，只留斷食時間那一頁。
  const start = (p) => { save({ answers, plan: p && { hours: p.hours, open: p.open }, rest: null }); close(true); setTimeout(() => open('fasting'), 150) }
  if (!best) return <Page title="斷食時間" footer={<button class="btn" onClick={() => start(null)}>看我的三餐時間</button>}><div class="card hero-card center"><h2>三餐規律比較適合你</h2><p>{advice.block}</p></div></Page>
  const isBest = plan.hours === best.hours && plan.open === best.open
  const gap = wrap(answers.sleep - closeOf(plan))
  return (
    <Page title="斷食時間" footer={<button class="btn" disabled={advice.askDoctor && !asked} onClick={() => start(plan)}>{current ? '儲存' : '就用這個時間'}</button>}>
      <div class="card hero-card center"><Dial plan={plan} meals={mealsOf(plan)} answers={answers}><small>{!current && isBest ? '最適合你的是' : '不吃東西'}</small><b>{plan.hours} 小時</b><small>{planLabel(plan)}</small></Dial></div>
      {!current && <><h3>為什麼是這個</h3>{advice.reasons.map((r) => <p class="soft-text" key={r}>{r}</p>)}</>}
      {advice.askDoctor && <div class="card"><Toggle title="我問過醫師，可以這樣吃" text="血糖、吃藥時間都可能受影響，先問過再開始" checked={asked} onChange={setAsked} /></div>}
      {advice.maxHours > 12 && <h2 class="label">幾小時不吃東西</h2>}
      {advice.maxHours > 12 && <Segments label="幾小時不吃東西" options={HOURS.map((h) => [h, h === best.hours ? `${h}（推薦）` : h])} value={plan.hours} onChange={(hours) => setPlan(hours === best.hours ? best : { hours, open: openFor(hours, answers) })} />}
      <div class="card steppers"><Stepper title="開始吃" value={plan.open} onChange={(o) => setPlan({ ...plan, open: o })} /></div>
      <p class="soft-text">{plan.hours > best.hours ? '比推薦的久一點。先用推薦的過一兩週，習慣了再加比較不會餓過頭。' : gap < 120 ? '最後一口離睡覺有點近，往前挪半小時會比較好睡。' : '每天的熱量目標不變，只是集中在這段時間吃。'}</p>
      <MealTimes title="大概這樣吃" meals={mealsOf(plan)} />
    </Page>
  )
}

// ---- 開始以後 ----
export function FastingPage() {
  useStore()
  const at = useMinute()
  const f = get('fasting')
  const answers = f.answers ?? DEFAULT_ANSWERS
  const now = fastingNow(at)
  const again = () => open('fastingAsk', { answers, reached: f.answers ? 5 : 0 })
  if (!f.answers) return <FastingAskPage />
  if (!now) {
    const block = blockOf(get('profile'), answers.conditions)
    const meals = regularMeals(answers)
    return (
      <Page title="斷食時間">
        <div class="card hero-card center"><Dial plan={null} meals={meals} answers={answers}><small>現在</small><b>三餐規律吃</b><small>{block ? '最適合你' : '沒有斷食'}</small></Dial>{block && <p>{block}</p>}</div>
        <MealTimes title="照你的作息排的三餐" meals={meals} />
        <div class="card list">{block ? <Row title="重新回答問題" text="作息或身體狀況變了，再看一次" onClick={again} /> : <Row title="打開斷食" text="重新挑一次適合的時間" onClick={again} />}</div>
      </Page>
    )
  }
  const { plan, phase } = now
  const until = hm(minuteOf(now.until))
  const rest = () => { save({ rest: +now.nextOpen }); notice('好，想吃就吃，不影響連續記錄', () => save({ rest: null })) }
  const stop = () => { save({ plan: null, rest: null }); notice('斷食關掉了', () => save({ plan })) }
  return (
    <Page title="斷食時間">
      <div class="card hero-card center">
        <Dial plan={plan} meals={mealsOf(plan)} answers={answers} at={at} faded={phase === 'RESTING'}>
          <small>{{ EATING: '還可以吃', FASTING: '再等', RESTING: '這次' }[phase]}</small><b>{phase === 'RESTING' ? '先不斷食' : duration(now.left)}</b><small>{phase === 'EATING' ? `到 ${until}` : `${until} 開始吃`}</small>
        </Dial>
        <p>{{ EATING: '好好吃，不用刻意少吃。', FASTING: '水、無糖茶、黑咖啡都可以喝。', RESTING: '想吃就吃，不影響連續記錄。' }[phase]}</p>
        {phase === 'EATING' ? <button class="btn small hero-btn" onClick={rest}>這次先不斷食</button> : phase === 'FASTING' ? <button class="btn small" onClick={rest}>餓了，現在就吃</button> : <button class="btn small hero-btn" onClick={() => save({ rest: null })}>繼續斷食</button>}
      </div>
      <MealTimes title="大概這樣吃" meals={mealsOf(plan)} />
      <div class="card list"><Row title="調整時間" text={`${plan.hours} 小時不吃，${planLabel(plan)} 吃東西`} onClick={() => open('fastingResult', { answers, current: plan })} /><Row title="重新回答問題" text="作息或身體狀況變了，再挑一次" onClick={again} /></div>
      <p class="soft-text">頭暈、發抖、心悸時先吃東西。不舒服、懷孕或開始吃新的藥，就先停下來問醫師。</p>
      <button class="btn soft" onClick={stop}>關掉斷食</button>
    </Page>
  )
}

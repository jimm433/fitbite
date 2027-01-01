import { useEffect, useState } from 'preact/hooks'
import { amount, CUP_ML, dailyTarget, dayToDate, entryFor, MAIN_MEALS, lookName, lookOf, MEALS, nextMeal, outfitOf, petBond, petLine, petMood, plainStreak, totals, waterGoal, yesterdayLine } from './domain.js'
import { lowIntake, proposeTarget, questHeadline, quests } from './advice.js'
import { useFoods } from './foods.js'
import { Mascot } from './mascot.jsx'
import { get, set, useStore } from './store.js'
import { Bar, fmt, goTab, Icon, notice, open, useTheme } from './ui.jsx'
import { fastingMeals, hm, isTwoMeals } from './fasting.js'
import { fastingNow, FastingStrip, useMinute } from './fasting.jsx'
import { InstallBanner } from './install.jsx'
import { tooExpensive } from './plan.js'
import { eatPlanned } from './plan.jsx'
import { addEntries } from './record.jsx'
import { game, MailButton } from './battle.jsx'
import { doubleDays } from './events.js'
import { LOOK_BACK_DAYS, PER_QUEST, perQuest, pointsOf, settle } from './rewards.js'

export const longDate = (day) => dayToDate(day).toLocaleDateString('zh-TW', { month: 'long', day: 'numeric', weekday: 'long' })
const MEAL_ICONS = { BREAKFAST: 'egg_crack', LUNCH: 'bowl_food', DINNER: 'bowl_steam', SNACK: 'cookie', LATE_NIGHT: 'moon' }
export const mealIcon = (meal) => MEAL_ICONS[meal]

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
function PetDevice({ day, mood, entries, water, goal }) {
  const pet = get('pet')
  const [reaction, setReaction] = useState(null)
  useEffect(() => { if (reaction) { const t = setTimeout(() => setReaction(null), 3500); return () => clearTimeout(t) } }, [reaction])
  const main = MAIN_MEALS.filter((m) => entries.some((e) => e.meal === m)).length
  const bond = petBond(pet.days.length)
  return (
    <div class="cell device">
      <button class={pet.pixel ? 'screen lcd' : 'screen meadow'} aria-label={`看${lookName(lookOf(pet))}`} onClick={() => open('pet')}>
        <span class="status"><Cells icon="bowl_food_fill" filled={main} total={3} label={`三餐記了 ${main} 餐`} /><Cells icon="drop_fill" filled={Math.min(4, Math.floor((water * 4) / goal))} total={4} label={`喝水 ${water} ml`} /><Cells icon="heart_fill" filled={bond.hearts} total={4} label={`親密度 ${bond.hearts}／4`} /></span>
        <span class="bubble">{reaction?.line ?? petLine(mood === 'SLEEP', main, water, goal)}</span>
        <Mascot mascot={pet.mascot} action={reaction?.action ?? mood} pixel={pet.pixel} outfit={outfitOf(pet)} size={136} />
      </button>
      <div class="keys">
        <button onClick={() => open('record', { day })}><i><Icon icon="fork_knife_fill" size={20} /></i>餵飯</button>
        <button onClick={() => { changeWater(day, CUP_ML); setReaction({ action: 'WATER', line: '咕嚕咕嚕' }) }}><i><Icon icon="drop_fill" size={20} /></i>喝水</button>
        <button onClick={() => { petOnce(day); setReaction({ action: 'CHEER', line: '好開心' }) }}><i><Icon icon="hand_palm_fill" size={20} /></i>摸摸</button>
      </div>
    </div>
  )
}

const Macros = ({ sum, target }) => [['protein', '蛋白質'], ['carb', '碳水'], ['fat', '脂肪']].map(([k, label]) => (
  <span class="macro" key={k}><small>{label}</small><Bar value={sum[k] / target[k]} /><b>{amount(sum[k], sum.partial[k])}/{target[k]}</b></span>
))
/** 三餐固定顯示，點心和宵夜有記才出現。沒記的點了去記，記過的點了看日記。 */
const mealsOf = (entries) => Object.keys(MEALS).map((meal) => ({ meal, list: entries.filter((e) => e.meal === meal) })).filter(({ meal, list }) => MAIN_MEALS.includes(meal) || list.length)
const openMeal = (meal, day, list) => (list.length ? goTab('diary') : open('record', { meal, day }))

/** 首頁。版面跟著主題換，內容都一樣。 */
export function Today({ day, hour }) {
  useStore()
  const { layout } = useTheme()
  const profile = get('profile')
  const pet = get('pet')
  const target = dailyTarget(profile)
  const diary = get('diary')
  const entries = diary.filter((e) => e.day === day)
  const sum = totals(entries)
  const water = get('water')[day] ?? 0
  const goal = waterGoal(profile.weightKg)
  const s = {
    day, hour, target, diary, entries, sum, water, goal, pet,
    left: target.kcal - sum.kcal,
    mood: petMood(hour, sum.kcal, target.kcal)[0],
    waterStreak: plainStreak(new Set(Object.entries(get('water')).filter(([, ml]) => ml >= goal).map(([d]) => +d)), day),
    recap: yesterdayLine(diary.filter((e) => e.day === day - 1).map((e) => e.meal), (get('water')[day - 1] ?? 0) >= goal, hour),
  }
  if (layout === 'BENTO') return <BentoHome {...s} />
  return (
    <main class="tab home">
      {!pet.hidden && <MailButton over />}
      {layout === 'PLAIN' ? <PlainHero {...s} /> : <><OnsenScene {...s} /><div class="macros"><Macros {...s} /></div></>}
      <FastingStrip />
      <InstallBanner />
      <Advice {...s} />
      <TodayList {...s} />
      <NextMeal {...s} boxed />
      <Quests {...s} />
    </main>
  )
}

/** 一次最多一則：吃太少的提醒優先，再來是每週目標調整。 */
function Advice({ day, diary, target }) {
  const profile = get('profile')
  const handled = get('advice')
  const answer = (x) => set('advice', (a) => ({ ...a, ...x }))
  const fasting = fastingNow(new Date())
  const low = lowIntake({ profile, diary, today: day, last: handled.low })
  if (low) {
    return <div class="card advice"><b>最近吃得有點少，還好嗎？</b><p class="soft-text">這 3 天平均約 {fmt(low)} 大卡，比身體每天需要的少。今天多加一份主食或豆魚蛋肉吧。{fasting && '斷食先停一下，三餐都吃到比較好。'}如果是沒胃口或身體不舒服，建議找醫師或營養師聊聊。</p>{fasting ? <div class="row2"><button class="btn soft" onClick={() => answer({ low: day })}>知道了</button><button class="btn" onClick={() => { set('fasting', (f) => ({ ...f, plan: null, rest: null })); answer({ low: day }) }}>先關掉斷食</button></div> : <button class="btn soft" onClick={() => answer({ low: day })}>知道了</button>}</div>
  }
  const p = proposeTarget({ profile, weights: get('weights'), diary, today: day, last: handled.adjust })
  // 剛提醒過吃太少的那幾天，不建議再少吃。
  if (!p || (p.delta < 0 && lowIntake({ profile, diary, today: day }))) return null
  const accept = () => { set('profile', { ...profile, kcalOffset: p.offset }); answer({ adjust: day }); notice('每日目標調整好了', () => set('profile', profile)) }
  return <div class="card advice"><b>要調整每日目標嗎？</b><p class="soft-text">{p.reason}。建議從 {fmt(target.kcal)} 改成 {fmt(p.kcal)} 大卡，下週再看看。</p><div class="row2"><button class="btn soft" onClick={() => answer({ adjust: day })}>先不用</button><button class="btn" onClick={accept}>調整</button></div></div>
}

/** 剛拿到點數時先顯示加了多少，再變回總點數。 */
function PointsPill({ points }) {
  const [shown, setShown] = useState(points)
  useEffect(() => { const t = setTimeout(() => setShown(points), points > shown ? 2500 : 0); return () => clearTimeout(t) }, [points])
  const gained = points - shown
  return <button class={gained > 0 ? 'points gained' : 'points'} aria-label={`${points} 點，去商店`} onClick={() => open('shop')}>{gained > 0 ? `+${gained}` : points} 點</button>
}

/** 每日小任務：平常只佔一行，點開才看每一項。完成一件拿 10 點，可以買對戰道具。 */
function Quests({ day, diary, entries, water, goal }) {
  useStore() // 首頁自己的訂閱比這裡的 effect 晚，剛打開時給的點數要自己聽才會重畫。
  const [more, setMore] = useState(false)
  const social = get('social')
  const { events } = get('events')
  const list = quests({ entries, waterDone: water >= goal, hasFriends: social.now > 0, sent: social.sentDay === day })
  const all = list.every((q) => q.done)
  const done = list.filter((q) => q.done).length
  useEffect(() => { if (all && !get('quests').includes(day)) set('quests', (d) => [...d, day]) }, [all, day])
  useEffect(() => {
    // 前幾天補記的也算。「幫朋友加油」沒有留下日期，只看當天記到的。
    const hasFriends = social.now > 0
    const before = get('rewards')
    let next = game()
    const start = next
    for (let d = day - LOOK_BACK_DAYS; d < day; d++) next = settle(next, d, quests({ entries: diary.filter((e) => e.day === d), waterDone: (get('water')[d] ?? 0) >= goal, hasFriends, sent: !!next.earned[d]?.includes('friend') }))
    next = doubleDays(settle(next, day, list), events, day)
    if (next !== start || !before) set('rewards', next)
  }, [done, list.length, day, diary, goal, events])
  const pet = get('pet')
  const each = perQuest(game(), day)
  return (
    <div class="card quests">
      <div class="quest-top"><button class="quest-head" aria-expanded={more} onClick={() => setMore(!more)}><b>{questHeadline(list)}</b><Icon icon="caret_down" size={18} /></button>{!pet.hidden && <PointsPill points={pointsOf(game())} />}</div>
      {more && <><ul class="quest-list">{list.map((q) => <li key={q.id} class={q.done ? 'done' : undefined}><i /><span>{q.title}</span><small>{q.done ? '完成，' : ''}+{each} 點</small></li>)}</ul><p class="soft-text">全部完成再加 {each} 點{each > PER_QUEST && '，今天點數加倍'}</p></>}
    </div>
  )
}

function BentoHome(s) {
  const { day, target, entries, sum, left, water, goal, waterStreak, pet, recap } = s
  const cups = Math.min(10, Math.max(1, Math.ceil(goal / CUP_ML)))
  const filled = water >= goal ? cups : Math.floor((water * cups) / goal)
  return (
    <main class="tab">
      <header class="tab-head"><h1>今天</h1><span>{longDate(day)}</span>{!pet.hidden && <MailButton />}</header>
      {recap && <p class="soft-text sub">{recap}</p>}
      <InstallBanner />
      <Advice {...s} />
      <div class="bento">
        <button class="cell energy" onClick={() => open('goal')}>
          <span class="soft-text">{left >= 0 ? '還可以吃（大卡）' : '已超過（大卡）'}</span>
          <span class="energy-row"><strong class="big">{fmt(Math.abs(left))}</strong><Macros {...s} /></span>
          <span class="hero-bar"><Bar value={sum.kcal / target.kcal} /></span>
          <span class="soft-text">已吃 {fmt(sum.kcal)}，目標 {fmt(target.kcal)}</span>
        </button>
        {fastingNow(new Date()) && <div class="cell fast-cell"><FastingStrip /></div>}
        {!pet.hidden && <PetDevice {...s} />}
        <div class={pet.hidden ? 'cell water wide' : 'cell water'}>
          <small>{waterStreak >= 2 ? `喝水連 ${waterStreak} 天` : '喝水'}</small>
          <strong>{fmt(water)}</strong><small>/ {fmt(goal)} ml</small>
          <span class="cups" aria-hidden="true" style={{ gridTemplateColumns: `repeat(${cups}, 1fr)` }}>{Array.from({ length: cups }, (_, i) => <i key={i} class={i < filled ? 'on' : ''} />)}</span>
          <span class="pm"><button aria-label="少一杯水" disabled={!water} onClick={() => changeWater(day, -CUP_ML)}>−</button><button aria-label="多一杯水" onClick={() => changeWater(day, CUP_ML)}>+</button></span>
        </div>
        <div class="cell meals">{mealsOf(entries).map(({ meal, list }) => (
          <button key={meal} aria-label={list.length ? `${MEALS[meal]}，看今天的日記` : `記${MEALS[meal]}`} onClick={() => openMeal(meal, day, list)}><Icon icon={mealIcon(meal)} /><small>{MEALS[meal]}</small>{list.length ? <b>{fmt(totals(list).kcal)}</b> : <i class="dot-plus"><Icon icon="plus" size={14} /></i>}</button>
        ))}</div>
        <NextMeal {...s} />
      </div>
      <Quests {...s} />
    </main>
  )
}

const BigNumber = ({ left, target }) => <><span>{left >= 0 ? '還可以吃' : '已超過'}</span><strong>{fmt(Math.abs(left))}</strong><small style={{ color: 'inherit' }}>大卡，目標 {fmt(target.kcal)}</small></>
const HomePet = ({ pet, mood, size }) => !pet.hidden && (
  <button aria-label={`看${lookName(lookOf(pet))}`} onClick={() => open('pet')}><Mascot mascot={pet.mascot} action={mood} outfit={outfitOf(pet)} size={size} /></button>
)
/** 「留白」的上半：日期、大字、夥伴、一條進度。 */
const PlainHero = (s) => (
  <>
    <p class="soft-text">{longDate(s.day)}{s.recap && <><br />{s.recap}</>}</p>
    <div class="plain-top"><div class="huge"><BigNumber {...s} /></div><HomePet {...s} size={140} /></div>
    <div class={s.left < 0 ? 'plain-bar over' : 'plain-bar'}><Bar value={s.sum.kcal / s.target.kcal} /></div>
    <div class="macros"><Macros {...s} /></div>
  </>
)
/** 「卡卡湯屋」：夥伴泡在溫泉裡，背景是山和天空。圖和 Android 版的 HomeLayouts.kt 一樣。 */
function OnsenScene(s) {
  const box = { viewBox: '0 0 390 316', preserveAspectRatio: 'none', 'aria-hidden': 'true' }
  return (
    <div class="onsen">
      <svg {...box}>
        <defs>
          <linearGradient id="sky" x1="0" y1="0" x2="0" y2=".8"><stop offset="0" stop-color="var(--sky1)" /><stop offset="1" stop-color="var(--sky2)" /></linearGradient>
          <linearGradient id="pool" gradientUnits="userSpaceOnUse" x1="0" y1="238" x2="0" y2="330"><stop offset="0" stop-color="var(--water1)" /><stop offset="1" stop-color="var(--water2)" /></linearGradient>
        </defs>
        <path fill="url(#sky)" d="M0 0H390V316H0Z" />
        <path fill="var(--far)" d="M0 175C60 110 120 120 170 165C230 90 310 80 390 150V330H0Z" />
        <path fill="var(--near)" d="M0 222C70 175 150 200 210 222C280 172 340 178 390 198V330H0Z" />
        <path fill="url(#pool)" d="M0 250C90 238 300 238 390 250V340H0Z" />
      </svg>
      <div class="huge"><p>{longDate(s.day)}{s.recap && <><br />{s.recap}</>}</p><BigNumber {...s} /></div>
      <HomePet {...s} size={204} />
      <svg {...box}>
        <path fill="var(--front)" d="M0 252C60 244 180 260 250 250S350 246 390 252V340H0Z" />
        <path fill="none" stroke="var(--ripple)" stroke-width="3" stroke-linecap="round" d="M196 262q62 14 124 0M30 278q30 8 62 0M300 284q24 6 48 0" />
      </svg>
      <i class="shore" />
    </div>
  )
}

/** 「留白」和「卡卡湯屋」共用的清單：三餐、喝水。 */
const TodayList = ({ day, entries, water, goal, waterStreak }) => (
  <div class="home-list">
    {mealsOf(entries).map(({ meal, list }) => (
      <div class="row" key={meal}>
        <button aria-label={list.length ? `${MEALS[meal]}，看今天的日記` : undefined} onClick={() => openMeal(meal, day, list)}><span class="badge"><Icon icon={mealIcon(meal)} /></span><span class="row-text"><b>{MEALS[meal]}</b><small>{list.map((e) => e.name).join('、') || '還沒記'}</small></span></button>
        {list.length ? <b>{fmt(totals(list).kcal)}</b> : <button class="add" aria-label={`記${MEALS[meal]}`} onClick={() => open('record', { meal, day })}><Icon icon="plus" size={20} /></button>}
      </div>
    ))}
    <div class="row">
      <span class="badge"><Icon icon="drop_fill" /></span><span class="row-text"><b>喝水 {fmt(water)} ml</b><small>目標 {fmt(goal)}{waterStreak >= 2 && `，連 ${waterStreak} 天`}</small></span>
      <button class="icon-btn" aria-label="少一杯水" disabled={!water} onClick={() => changeWater(day, -CUP_ML)}><span style={{ fontSize: '22px' }}>−</span></button>
      <button class="chip" onClick={() => changeWater(day, CUP_ML)}>＋1 杯</button>
    </div>
  </div>
)

/** 下一餐：平常只給一個選擇，想多看再展開；按「＋」直接記下來，點名稱可以先調份量。 */
function NextMeal({ day, hour, entries, left, sum, target, diary, boxed }) {
  const { foods, ready } = useFoods()
  const [shift, setShift] = useState(0)
  const [more, setMore] = useState(false)
  const at = useMinute()
  if (!ready) return null
  const fast = fastingNow(at)
  const loggedMeals = new Set(entries.map((e) => e.meal))
  const diet = get('diet')
  const gap = target.protein - sum.protein
  const plan = nextMeal({
    foods, remaining: left, proteinGap: gap, hour, day, shift, diet,
    logged: loggedMeals,
    fasting: fast && fastingMeals(fast, at, loggedMeals),
    twoMeals: !!fast && fast.phase !== 'RESTING' && isTwoMeals(fast.plan),
    tooExpensive: tooExpensive(diary, get('settings').budget),
    recent: new Set(diary.filter((e) => e.day > day - 3 && e.foodId).map((e) => e.foodId)),
  })
  const [top] = [...plan.meals, ...plan.items]
  const buy = (c) => addEntries([c.food, c.side].map((f) => entryFor(f, f.serving, meal, day)), `已把${c.label}記到${MEALS[meal]}`)
  const meal = plan.meal ?? 'SNACK'
  // 還沒到可以吃的時間，就說幾點之後；真的餓了也照樣推薦。
  const later = fast?.phase === 'FASTING' ? `${hm(fast.plan.open)} 之後，` : ''
  const planned = get('plan').find((s) => s.day === day && s.meal === plan.meal && !s.done)
  const eat = (p) => {
    const entry = entryFor(p.food, p.grams, meal, day)
    set('diary', (d) => [...d, entry])
    notice(`已把${p.label}記到${MEALS[meal]}`, () => set('diary', (d) => d.filter((e) => e.id !== entry.id)))
  }
  const pick = (p, title) => (
    <div class="next-pick" key={p.food.id}>
      <button onClick={() => open('portion', { food: p.food, meal, day, grams: p.grams })}>{title && <small class="soft-text">{title}</small>}<b>{p.label}</b><small class="soft-text">{p.text} · {fmt(p.kcal)} 大卡 · 蛋白質 {p.protein} g</small></button>
      <button class="add quiet" aria-label={`吃了${p.label}，記下來`} onClick={() => eat(p)}><Icon icon="plus" size={20} /></button>
    </div>
  )
  const choices = (title, list) => { const rest = list.filter((p) => planned || p !== top); return rest.length > 0 && <><h3>{title}</h3>{rest.map((p) => pick(p))}</> }
  return (
    <div class={boxed ? 'cell next boxed' : 'cell next'}>
      {planned ? <div class="next-pick"><button onClick={() => open('slot', { id: planned.id })}><small class="soft-text">{later}計畫好的{MEALS[planned.meal]}</small><b>{planned.name}</b><small class="soft-text">約 {fmt(planned.kcal)} 大卡</small></button><button class="add quiet" aria-label={`吃了${planned.name}，記下來`} onClick={() => eatPlanned(planned, foods)}><Icon icon="plus" size={20} /></button></div>
        : top ? pick(top, plan.light ? (later ? '真的餓了，可以先吃' : '想吃點東西的話') : `${later}${MEALS[plan.meal]}可以吃`) : <p class="soft-text">依你的飲食偏好找不到合適的，可以到「我的 → 飲食偏好」調整。</p>}
      {plan.gentle && !planned && <p class="soft-text">今天已經吃得差不多了，這餐清淡一點就好，不用跳過。</p>}
      {more && <>
        <p class="soft-text">{plan.light ? '現在' : MEALS[plan.meal]}大約 {plan.budget} 大卡{gap > 10 && !sum.partial.protein && !plan.light && `，蛋白質今天還差 ${gap} g`}。</p>
        {choices('外食可以點', plan.meals)}{choices('自己準備', plan.items)}
        {plan.stores.length > 0 && <><h3>便利商店</h3>{plan.stores.map((c) => (
          <div class="next-pick" key={c.label}><span><b>{c.label}</b><small class="soft-text">{fmt(c.kcal)} 大卡 · 蛋白質 {c.protein} g</small></span><button class="add quiet" aria-label={`吃了${c.label}，記下來`} onClick={() => buy(c)}><Icon icon="plus" size={20} /></button></div>
        ))}</>}
      </>}
      {(diet.type !== 'ANY' || diet.avoid.length > 0) && <p class="soft-text small">已依你的偏好挑選。成分是從資料與名稱推測的，過敏的人請再確認。</p>}
      <div class="links">{top && (!planned || more) && <button onClick={() => setShift(shift + 1)}>換一批</button>}<button onClick={() => setMore(!more)}>{more ? '收起' : '更多選擇'}</button><button onClick={() => open('planner')}>{planned ? '看七日計畫' : '排一週的三餐'}</button></div>
    </div>
  )
}

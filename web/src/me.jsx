import { useRef, useState } from 'preact/hooks'
import { BodyMetrics, LineChart, shortDate } from './body.jsx'
import { ACTIVITY, currentTrip, dailyTarget, dayToDate, DIETS, changeLook, effectiveGoal, epochDay, GOALS, HATS, PRIZE_HATS, isRestricted, losingTooFast, MAIN_MEALS, lookName, lookOf, MOVES, outfitOf, parseDislikes, petBond, petLevel, petMessage, petMood, PROPS, routineHour, SCARVES, streak, strokeLine, totals, waterGoal } from './domain.js'
import { goalProgress, healthyRange, toCsv } from './advice.js'
import { badges } from './badges.js'
import { FOOD_TAGS } from './fooddata.js'
import { InstallSteps, isInstalled } from './install.jsx'
import { eggUrl, hatUrl, Mascot, MascotHead, propUrl } from './mascot.jsx'
import { game, hasEgg, myLooks } from './battle.jsx'
import { eraseAll, exportBackup, flag, get, parseBackup, restoreBackup, set, useStore } from './store.js'
import { Bar, close, Field, fmt, Grid, Icon, notice, number, open, Page, Row, Segments, Sheet, STYLES, THEMES, Toggle, useTheme } from './ui.jsx'
import { petOnce } from './today.jsx'
import { buildReport } from './pdf.js'
import { clearPhotos } from './photos.js'
import { lockOn } from './lock.jsx'
import { tripEnd } from './routine.jsx'
import { fastingSummary } from './fasting.jsx'

export function Me() {
  useStore()
  const p = get('profile')
  const look = lookOf(get('pet'))
  return (
    <main class="tab">
      <header class="tab-head"><h1>我的</h1></header>
      <div class="bento">
        <button class="cell pet-row" onClick={() => open('pet')}><MascotHead mascot={look} size={72} /><span><b>{lookName(look)}</b><small>照顧、裝扮、換夥伴</small></span><Icon icon="caret_right" size={18} /></button>
        <div class="cell three"><span><small>體重</small><b>{p.weightKg} kg</b></span><span><small>每日目標</small><b>{fmt(dailyTarget(p).kcal)} 大卡</b></span><span><small>方向</small><b>{GOALS[effectiveGoal(p)]}</b></span></div>
        <div class="cell list">
          <Row icon="scales" title="體重" text="體重、體脂率、腰圍" onClick={() => open('weight')} />
          <Row icon="camera" title="身體照片" text="只存在這支手機" onClick={() => open('photos')} />
          <Row icon="target" title="身體資料與目標" text="活動量、目標、每日熱量" onClick={() => open('goal')} />
          <Row icon="calendar_dots" title="飲食計畫" text="七日計畫、採購、冰箱" onClick={() => open('planner')} />
          <Row icon="sun_horizon" title="作息與旅行" text={currentTrip() ? `旅行中，到 ${tripEnd(currentTrip())} 為止` : '夜班換日時間、旅行模式'} onClick={() => open('routine')} />
          <Row icon="orange" title="飲食偏好" text="吃素、過敏、不喜歡的" onClick={() => open('diet')} />
          <Row icon="fork_knife" title="斷食時間" text={fastingSummary()} onClick={() => open('fasting')} />
          {!get('pet').hidden && <Row icon="trophy" title="寵物對戰" text="闖關、和朋友練習、買道具" onClick={() => open('battle')} />}
          <Row icon="medal" title="成就徽章" text="持續記錄和關心朋友就會解鎖" onClick={() => open('badges')} />
          <Row icon="tag" title="我新增的食物" text="修改或刪除" onClick={() => open('myfoods')} />
          <Row icon="gear_six" title="設定" text="主題、App 鎖、備份" onClick={() => open('settings')} />
        </div>
      </div>
    </main>
  )
}

export function BadgesPage() {
  useStore()
  const list = badges({ diary: get('diary'), weights: get('weights'), social: get('social'), quests: get('quests') })
  const unlocked = list.filter((b) => b.unlocked).length
  return (
    <Page title="成就徽章">
      <div class="card"><p class="big-line"><b>{unlocked}</b> / {list.length} 個已解鎖</p><Bar value={unlocked / list.length} /><small>只看有沒有持續記錄、有沒有關心朋友，不看吃多吃少。</small></div>
      <div class="badges">{list.map((b) => (
        <div class={b.unlocked ? 'card badge-card on' : 'card badge-card'} key={b.title}>
          <i><Icon icon={b.unlocked ? 'medal' : 'lock'} size={28} /></i><b>{b.title}</b><small>{b.text}</small>
          <span class="badge-foot">{b.unlocked ? <small>已解鎖</small> : <><Bar value={b.current / b.goal} /><small>{b.current} / {b.goal}</small></>}</span>
        </div>
      ))}</div>
    </Page>
  )
}

// ---- 身體資料與第一次使用 ----
function useProfileForm(p) {
  const [form, setForm] = useState({ sex: p?.sex ?? 'FEMALE', birthYear: String(p?.birthYear ?? ''), heightCm: String(p?.heightCm ?? ''), weightKg: String(p?.weightKg ?? ''), activity: p?.activity ?? 'LIGHT', goal: p?.goal ?? 'LOSE', restricted: p?.restricted ?? false })
  const year = new Date().getFullYear()
  const birthYear = number(form.birthYear, year - 110, year - 10)
  const heightCm = number(form.heightCm, 100, 230)
  const weightKg = number(form.weightKg, 25, 300)
  const profile = birthYear && Number.isInteger(birthYear) && heightCm && weightKg
    // 換了目標或活動量，之前的微調就不算了。
    ? { ...form, birthYear, heightCm, weightKg, kcalOffset: p?.goal === form.goal && p.activity === form.activity ? p.kcalOffset ?? 0 : 0 } : null
  return { form, patch: (x) => setForm({ ...form, ...x }), profile }
}
function ProfileFields({ form, patch }) {
  const field = (k) => ({ value: form[k], onInput: (v) => patch({ [k]: v }) })
  const restricted = isRestricted({ ...form, birthYear: +form.birthYear || 1990 })
  return (
    <>
      <h3>生理性別</h3><Segments label="生理性別" options={[['FEMALE', '女'], ['MALE', '男']]} value={form.sex} onChange={(sex) => patch({ sex })} />
      <div class="fields3"><Field label="出生年" placeholder="1995" inputMode="numeric" {...field('birthYear')} /><Field label="身高" unit="cm" placeholder="160" inputMode="decimal" {...field('heightCm')} /><Field label="體重" unit="kg" placeholder="55" inputMode="decimal" {...field('weightKg')} /></div>
      <h3>平常的活動量</h3>
      <div class="choices" role="group" aria-label="活動量">{Object.entries(ACTIVITY).map(([k, [, title, text]]) => <button key={k} aria-pressed={form.activity === k} onClick={() => patch({ activity: k })}><b>{title}</b><small>{text}</small></button>)}</div>
      <h3>目標</h3>
      <Segments label="目標" disabled={restricted} options={Object.entries(GOALS)} value={restricted ? 'MAINTAIN' : form.goal} onChange={(goal) => patch({ goal })} />
      {restricted && !form.restricted && <p class="soft-text">未滿 18 歲只記錄飲食，不設定減重或增重。</p>}
      <Toggle title="我目前懷孕或哺乳中" text="只記錄飲食，不設定減重或增重目標" checked={form.restricted} onChange={(v) => patch({ restricted: v })} />
    </>
  )
}
const TargetPreview = ({ profile }) => {
  if (!profile) return <p class="soft-text center">填完出生年、身高與體重，就會算出每日目標</p>
  const t = dailyTarget(profile)
  return <div class="target"><span><small>每日目標</small><strong>{fmt(t.kcal)} 大卡</strong></span><small>蛋白質 {t.protein} g · 碳水 {t.carb} g · 脂肪 {t.fat} g</small>{currentTrip() && <small>旅行中，先用維持體重的熱量。</small>}</div>
}
const saveProfile = (profile) => {
  const changed = get('profile')?.weightKg !== profile.weightKg
  set('profile', profile)
  if (changed) set('weights', (w) => ({ ...w, [epochDay()]: profile.weightKg }))
}

export function Onboarding() {
  const { form, patch, profile } = useProfileForm(null)
  const [diet, setDiet] = useState(get('diet'))
  const [skipped, setSkipped] = useState(isInstalled)
  const invite = flag.get('invite')
  if (!skipped) {
    return (
      <main class="onboard">
        <Mascot mascot="KAKA" action="WAVE" size={168} />
        <h1>嗨，我是卡卡！</h1>
        <p>先把 FitBite 加到主畫面，就能像 App 一樣打開，紀錄也比較不會不見。</p>
        <div class="card"><InstallSteps /></div>
        {invite && <p class="card">朋友邀請你加好友，先記下代碼：<b class="code-inline">{invite}</b></p>}
        <button class="btn soft" onClick={() => setSkipped(true)}>先在這裡試用</button>
      </main>
    )
  }
  return (
    <main class="onboard form">
      <div class="card hero-card friend-top"><Mascot mascot="KAKA" action="WAVE" size={88} /><p>嗨，我是卡卡！先告訴我一點點關於你的事，我幫你算出剛剛好的每日目標。</p></div>
      <p class="soft-text">這些資料和飲食紀錄只存在這支手機裡。</p>
      <ProfileFields {...{ form, patch }} />
      <DietFields {...{ diet, setDiet }} />
      <div class="onboard-foot"><TargetPreview profile={profile} /><button class="btn" disabled={!profile} onClick={() => { set('diet', diet); saveProfile(profile); navigator.storage?.persist?.(); scrollTo(0, 0) }}>開始使用</button></div>
    </main>
  )
}
export function GoalPage() {
  const { form, patch, profile } = useProfileForm(get('profile'))
  return <Page title="身體資料與目標" footer={<><TargetPreview profile={profile} /><button class="btn" disabled={!profile} onClick={() => { saveProfile(profile); close(); notice('存好了') }}>儲存</button></>}><ProfileFields {...{ form, patch }} /></Page>
}

function DietFields({ diet, setDiet }) {
  const toggle = (t) => setDiet({ ...diet, avoid: diet.avoid.includes(t) ? diet.avoid.filter((x) => x !== t) : [...diet.avoid, t] })
  return (
    <>
      <h3>飲食型態</h3><Segments label="飲食型態" options={Object.entries(DIETS).map(([k, [t]]) => [k, t])} value={diet.type} onChange={(type) => setDiet({ ...diet, type })} />
      <h3>過敏或不吃的</h3><Grid label="過敏或不吃的" options={Object.entries(FOOD_TAGS).map(([k, [, t]]) => [k, t])} selected={(k) => diet.avoid.includes(k)} onPick={toggle} />
    </>
  )
}
export function DietPage() {
  const [diet, setDiet] = useState(get('diet'))
  const [dislikes, setDislikes] = useState(get('diet').dislikes.join('、'))
  const save = () => { set('diet', { ...diet, dislikes: parseDislikes(dislikes) }); close(); notice('存好了') }
  return (
    <Page title="飲食偏好" footer={<button class="btn" onClick={save}>儲存</button>}>
      <DietFields {...{ diet, setDiet }} />
      <Field label="不喜歡的食物" placeholder="香菜、苦瓜" value={dislikes} onInput={setDislikes} />
      <p class="soft-text small">推薦會避開這些，搜尋時也會提醒。成分是從資料與名稱推測的，不能保證沒有過敏原，請再確認。</p>
    </Page>
  )
}

/** 目標體重：只接受健康範圍內的目標。 */
function GoalWeightCard({ profile }) {
  const goal = get('goalWeight')
  const [editing, setEditing] = useState(false)
  const [text, setText] = useState('')
  const [lo, hi] = healthyRange(profile.heightCm)
  if (goal && !editing) {
    const p = goalProgress(goal, profile.weightKg)
    const eta = new Date(Date.now() + p.weeks * 7 * 86_400_000).getMonth() + 1
    const mine = profile.goal
    return (
      <div class="card">
        <p class="label">目標體重</p>
        <b>{goal.start.toFixed(1)} kg → {goal.goal.toFixed(1)} kg</b><Bar value={p.fraction} />
        <p class="soft-text">{p.reached ? '達成目標了！接下來維持住就好。' : `還差 ${p.left.toFixed(1)} kg。照每週約 0.5 kg 的健康速度，大約 ${p.weeks} 週（${eta} 月左右）。不用急，穩穩來比較不會復胖。`}</p>
        {mine !== p.suggested && <><p>你的每日熱量目標現在是「{GOALS[mine]}」，跟這個目標體重方向不一樣。</p><button class="btn soft" onClick={() => { set('profile', { ...profile, goal: p.suggested, kcalOffset: 0 }); notice(`每日目標改成${GOALS[p.suggested]}了`, () => set('profile', profile)) }}>每日目標改成「{GOALS[p.suggested]}」</button></>}
        <div class="row2"><button class="btn soft" onClick={() => { set('goalWeight', null); notice('已清除目標體重', () => set('goalWeight', goal)) }}>清除</button><button class="btn soft" onClick={() => { setText(goal.goal.toFixed(1)); setEditing(true) }}>修改</button></div>
      </div>
    )
  }
  const kg = number(text, 25, 300)
  const range = `${Math.ceil(lo)}～${Math.floor(hi)} kg`
  const ok = kg && kg >= lo && kg <= hi
  return (
    <div class="card">
      <Field label="目標體重" unit="kg" inputMode="decimal" value={text} onInput={setText} error={text && !ok ? (kg && kg < lo ? `低於你身高的健康範圍，建議 ${range}` : `請設在健康範圍 ${range}`) : null} />
      {(!text || ok) && <small>健康範圍約 {range}。</small>}
      <button class="btn soft" disabled={!ok} onClick={() => { set('goalWeight', { start: profile.weightKg, goal: kg }); setEditing(false); notice('目標設好了') }}>設定目標</button>
    </div>
  )
}

export function WeightPage() {
  useStore()
  const today = epochDay()
  const history = Object.entries(get('weights')).map(([d, kg]) => [+d, kg]).sort(([a], [b]) => a - b)
  const [text, setText] = useState('')
  const kg = number(text, 25, 300)
  const fast = losingTooFast(history)
  const latest = history.at(-1)
  const save = () => {
    const before = get('weights')
    const profile = get('profile')
    if (latest && Math.abs(kg - latest[1]) >= 4 && today - latest[0] <= 30 && !flag.get('weightSure')) { flag.set('weightSure', true); notice(`和上次差了 ${Math.abs(kg - latest[1]).toFixed(1)} kg，沒打錯的話再按一次`); return }
    flag.set('weightSure', null)
    set('weights', { ...before, [today]: kg })
    set('profile', { ...profile, weightKg: kg })
    setText('')
    notice('記好了', () => { set('weights', before); set('profile', profile) })
  }
  const recent = history.slice(-30)
  return (
    <Page title="體重">
      <div class="card"><Field label="今天的體重" unit="kg" inputMode="decimal" placeholder={latest ? String(latest[1]) : ''} value={text} onInput={setText} error={text && !kg ? '請填 25～300' : null} /><button class="btn" disabled={!kg} onClick={save}>記下來</button></div>
      {fast && <p class="card hero-card">這幾週每週大約掉 {fast.toFixed(1)} kg，有點快。慢慢來比較好，記得吃夠；不舒服的話請找醫師或營養師聊聊。</p>}
      {!isRestricted(get('profile')) && <GoalWeightCard profile={get('profile')} />}
      {recent.length > 1 && <div class="card"><LineChart history={recent} label="體重" unit="kg" /></div>}
      <div class="card list">{[...history].reverse().slice(0, 30).map(([d, v]) => <div class="row static" key={d}><span class="row-text"><b>{v} kg</b><small>{shortDate(d)}</small></span><button class="icon-btn" aria-label={`刪除 ${shortDate(d)} 的體重`} onClick={() => { const before = get('weights'); const { [d]: _, ...rest } = before; set('weights', rest); notice('已刪除', () => set('weights', before)) }}><Icon icon="trash" size={20} /></button></div>)}</div>
      <h2 class="label">體脂與腰圍</h2>
      <BodyMetrics />
      <p class="soft-text small">這些數字只存在這支手機，不會給好友看到。</p>
    </Page>
  )
}

const myLevel = () => petLevel(new Set(get('diary').map((e) => e.day)).size)
const changePet = (x) => set('pet', (p) => ({ ...p, ...x }))

export function PetPage() {
  useStore()
  const { layout } = useTheme()
  const [tapped, setTapped] = useState(null)
  const [said, setSaid] = useState(null)
  const pet = get('pet')
  const name = lookName(lookOf(pet))
  const day = epochDay()
  const hour = routineHour()
  const profile = get('profile')
  const diary = get('diary')
  const today = diary.filter((e) => e.day === day)
  const level = myLevel()
  const bond = petBond(pet.days.length)
  const mood = petMood(hour, totals(today).kcal, dailyTarget(profile).kcal)
  const main = MAIN_MEALS.filter((m) => today.some((e) => e.meal === m)).length
  const water = get('water')[day] ?? 0
  const goal = waterGoal(profile.weightKg)
  const days = streak(new Set(diary.map((e) => e.day)), day)
  const action = tapped ?? mood[0]
  const moves = Object.keys(MOVES)
  return (
    <Page title={name}>
      <div class="pet-stage">
        <button aria-label="換個動作" onClick={() => { setSaid(null); setTapped(moves[(moves.indexOf(action) + 1) % moves.length]) }}><Mascot mascot={pet.mascot} action={action} outfit={outfitOf(pet)} size={220} /></button>
        <p aria-live="polite">{said ?? (tapped ? `${name}正在${MOVES[action]}。` : petMessage(name, mood, hour, main, water, goal))}</p>
        <div class="row2"><button class="btn" onClick={() => { petOnce(day); setTapped('CHEER'); setSaid(strokeLine(day)) }}>{pet.days.includes(day) ? '再摸一下' : `摸摸${name}`}</button><button class="btn soft" onClick={() => open('wardrobe')}>裝扮</button></div>
      </div>
      <div class="card">
        <div class="needs">{[['bowl_food_fill', '飽飽', main / 3, `三餐記了 ${main} 餐`], ['drop_fill', '水水', water / goal, `喝了 ${water} / ${goal} ml`]].map(([icon, label, value, text]) => <span key={label}><b><Icon icon={icon} size={18} />{label}</b><Bar value={value} /><small>{text}</small></span>)}</div>
        <span><b>Lv.{level.level}</b><Bar value={level.fraction} /><small>{level.toNext ? `再記 ${level.toNext} 天升級` : '最高等級'}</small></span>
        <span><b>親密度：{bond.stage}</b><br /><small>摸摸 {pet.days.length} 天{bond.toNext ? `，再 ${bond.toNext} 天升一階` : '，已經是最親的了'}</small></span>
        {days > 0 && <b>連續記錄 {days} 天</b>}
      </div>
      <div class="card list"><Row icon="trophy" title="寵物對戰" text="闖關、和朋友練習、買道具" onClick={() => open('battle')} /></div>
      <h3>換夥伴</h3>
      <div class="pets" role="group" aria-label="換夥伴">{myLooks().map(([k, look]) => <button key={look} aria-pressed={lookOf(pet) === look} onClick={() => { setTapped(null); setSaid(null); changePet({ mascot: k, coats: changeLook(pet.coats, k, look) }) }}><MascotHead mascot={look} size={64} />{lookName(look)}</button>)}{hasEgg() && <button onClick={() => open('egg')}><img src={eggUrl('idle_0')} width="64" height="64" alt="" />孵蛋</button>}</div>
      <Toggle title={`在首頁顯示${name}`} checked={!pet.hidden} onChange={(on) => changePet({ hidden: !on })} />
      {!pet.hidden && layout === 'BENTO' && <><h3>首頁寵物機裡的樣子</h3><Segments label="首頁寵物機裡的樣子" options={[[true, '像素'], [false, '毛絨']]} value={pet.pixel} onChange={(pixel) => changePet({ pixel })} /></>}
    </Page>
  )
}

/** 三角領巾，顏色和夥伴戴起來的一樣。 */
function Bandana({ scarf }) {
  const [, , hue, saturation, brightness] = SCARVES[scarf]
  const shade = (value) => { const v = Math.min(1, value * brightness); const l = v * (1 - saturation / 2); return `hsl(${hue} ${l && l < 1 ? ((v - l) / Math.min(l, 1 - l)) * 100 : 0}% ${l * 100}%)` }
  return (
    <svg viewBox="0 0 100 100" width="52" height="52" fill="none" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
      <path d="M80 30 94 16M80 30 94 46" stroke={shade(0.56)} stroke-width="13" />
      <path d="M10 30Q42 44 76 30L44 82Z" fill={shade(0.64)} stroke={shade(0.64)} stroke-width="10" />
      <circle cx="80" cy="30" r="8.5" fill={shade(0.6)} />
    </svg>
  )
}
const Nothing = () => <svg viewBox="0 0 28 28" width="28" height="28" fill="none" stroke="currentColor" stroke-width="2" opacity=".5" aria-hidden="true"><circle cx="14" cy="14" r="12" /><path d="M6.7 21.3 21.3 6.7" /></svg>
const RACKS = { hat: ['帽子', HATS, hatUrl], scarf: ['領巾', SCARVES], prop: ['道具', PROPS, propUrl] }

/** 衣櫃：帽子、領巾顏色與道具，點了立刻換上。 */
export function WardrobeSheet() {
  useStore()
  const { layout } = useTheme()
  const [rack, setRack] = useState('hat')
  const pet = get('pet')
  const outfit = outfitOf(pet)
  const { level } = myLevel()
  const [, items, url] = RACKS[rack]
  return (
    <Sheet title={`${lookName(lookOf(pet))}的衣櫃`}>
      <div class="dress-stage"><Mascot mascot={pet.mascot} outfit={outfit} size={180} />{pet.pixel && !pet.hidden && layout === 'BENTO' && <Mascot mascot={pet.mascot} outfit={outfit} pixel size={116} />}</div>
      <Segments label="種類" options={Object.entries(RACKS).map(([k, [label]]) => [k, label])} value={rack} onChange={setRack} />
      <div class="tiles" role="group" aria-label={RACKS[rack][0]}>{Object.entries(items).filter(([k]) => !PRIZE_HATS.includes(k) || game().hats.includes(k)).map(([k, [label, needs]]) => (
        <button key={k} aria-pressed={outfit[rack] === k} disabled={level < needs} aria-label={level < needs ? `${label}，等級 ${needs} 解鎖` : label} onClick={() => changePet({ outfit: { ...outfit, [rack]: k } })}>
          <i>{rack === 'scarf' ? <Bandana scarf={k} /> : k === 'NONE' ? <Nothing /> : <img src={url(k)} alt="" />}</i>{level < needs ? `等級 ${needs}` : label}
        </button>
      ))}</div>
      <p class="soft-text small">現在是等級 {level}。有記錄的日子越多，等級越高，跟吃多吃少沒有關係。</p>
    </Sheet>
  )
}

/** 用幾個色塊畫出那個主題的首頁。座標和 Android 版的 ThemePicker.kt 一樣。 */
function MiniHome({ p }) {
  const W = 100
  const H = W / 0.62
  const block = (fill, x, y, w, h, r = 0.06) => <rect fill={fill} x={x * W} y={y * H} width={w * W} height={h * H} rx={r * W} />
  const lines = (from) => [0, 1, 2].map((i) => { const y = from + i * 0.12; return <>{block(p.badge, 0.12, y, 0.13, 0.08, 0.04)}{block(p.containerHigh, 0.31, y + 0.02, 0.4, 0.035)}{block(p.primary, 0.79, y + 0.01, 0.1, 0.06, 0.05)}</> })
  return (
    <svg viewBox={`0 0 ${W} ${H}`} aria-hidden="true">
      {block(p.background, 0, 0, 1, 1, 0)}
      {p.layout === 'BENTO' && <>{block(p.rim, 0.09, 0.1, 0.82, 0.8, 0.12)}{block(p.surface, 0.13, 0.13, 0.74, 0.2, 0.08)}{block(p.ink, 0.19, 0.17, 0.28, 0.07, 0.02)}{block(p.highlight, 0.19, 0.27, 0.5, 0.025)}{block(p.highlight, 0.13, 0.355, 0.44, 0.25, 0.08)}{block('#dfe8cf', 0.18, 0.385, 0.34, 0.14, 0.04)}{block(p.sideCell, 0.61, 0.355, 0.26, 0.25, 0.08)}{block(p.mealsCell, 0.13, 0.63, 0.74, 0.11, 0.08)}{block(p.surface, 0.13, 0.765, 0.74, 0.11, 0.08)}</>}
      {p.layout === 'PLAIN' && <>{block(p.ink, 0.12, 0.16, 0.42, 0.12, 0.03)}<circle fill="#c98350" r="13" cx="75" cy={0.22 * H} />{block(p.containerHigh, 0.12, 0.35, 0.76, 0.035)}{block(p.highlight, 0.12, 0.35, 0.45, 0.035)}{lines(0.48)}</>}
      {p.layout === 'ONSEN' && <>{block(p.heroStart, 0, 0, 1, 0.42, 0)}<circle fill="#c98350" r="17" cx="72" cy={0.3 * H} />{block(p.highlight, 0, 0.33, 1, 0.1, 0)}{block(p.onHero, 0.12, 0.12, 0.34, 0.1, 0.03)}{lines(0.52)}</>}
    </svg>
  )
}

/** 交給系統分享；不支援時直接下載。 */
export async function share(name, content, type) {
  const f = new File([content], name, { type })
  if (navigator.canShare?.({ files: [f] })) {
    try { await navigator.share({ files: [f] }); return } catch (e) { if (e.name === 'AbortError') return }
  }
  const a = Object.assign(document.createElement('a'), { href: URL.createObjectURL(f), download: name })
  a.click()
  setTimeout(() => URL.revokeObjectURL(a.href), 60_000)
}

export function SettingsPage() {
  useStore()
  const file = useRef()
  const [, redraw] = useState(0)
  const { style, theme, dark } = useTheme()
  const change = (x) => set('settings', (s) => ({ ...s, ...x }))
  const stamp = new Date().toLocaleDateString('sv')
  const backup = () => share(`FitBite備份-${stamp}.json`, exportBackup(), 'application/json')
  const csv = () => share(`FitBite紀錄-${stamp}.csv`, toCsv({ diary: get('diary'), weights: get('weights'), metrics: get('metrics') }), 'text/csv')
  const restore = async (e) => {
    const [f] = e.currentTarget.files
    e.currentTarget.value = ''
    if (!f) return
    try {
      const data = parseBackup(await f.text())
      open('confirm', { title: '用備份取代現在的紀錄？', text: `備份裡有 ${data.diary.length} 筆飲食紀錄。這支手機現在的 ${get('diary').length} 筆會被取代。`, action: '還原', onConfirm: () => { try { restoreBackup(data); notice('還原好了') } catch { notice('沒有還原成功，原本的紀錄還在') } } })
    } catch (err) { notice(err.message) }
  }
  return (
    <Page title="設定">
      <h3>主題</h3>
      <div class="themes" role="group" aria-label="主題">{STYLES.map(([k, label]) => <button key={k} aria-pressed={style === k} onClick={() => change({ style: k })}><MiniHome p={THEMES[k][dark ? 'dark' : 'light']} />{label}</button>)}</div>
      <Segments label="深淺色" options={[['auto', '跟著手機'], ['light', '淺色'], ['dark', '深色']]} value={theme} onChange={(t) => change({ theme: t })} />
      <div class="card"><Toggle title="App 鎖" text="打開時要輸入密碼或用 Face ID" checked={lockOn()} onChange={(on) => { if (on) open('lock'); else { flag.set('lock', null); notice('App 鎖關掉了') }; redraw((n) => n + 1) }} /></div>
      <div class="card list">
        <Row icon="folder_simple" title="備份" text="把紀錄存成檔案，換手機時用" onClick={backup} />
        <Row icon="arrows_down_up" title="還原備份" text="從備份檔讀回來" onClick={() => file.current.click()} />
        <Row icon="chart_bar" title="PDF 報告" text="看診或給營養師看" onClick={() => open('pdf')} />
        <Row icon="folder_simple" title="匯出紀錄" text="飲食和體重存成 Excel 能開的檔案" onClick={csv} />
        {!isInstalled && <Row icon="house" title="加到主畫面" text="像 App 一樣打開" onClick={() => open('install')} />}
      </div>
      <input ref={file} type="file" accept="application/json,.json" hidden onChange={restore} />
      <p class="soft-text small">紀錄只存在這支手機。刪掉主畫面的 FitBite 會一起刪掉紀錄，記得偶爾備份。</p>
      <button class="btn soft danger-text" onClick={() => open('confirm', { title: '清除這支手機的紀錄？', text: '飲食、喝水、體重、照片和夥伴都會刪掉，不能復原。好友帳號不受影響。', action: '全部清除', onConfirm: () => { close(true); eraseAll(); clearPhotos().catch(() => notice('照片沒有刪乾淨，請再試一次')) } })}>清除所有紀錄</button>
      <p class="soft-text small">食物資料：衛生福利部食品藥物管理署「食品營養成分資料集」（政府資料開放授權條款第 1 版）。超商與速食店品項整理自各品牌公布的營養標示。圖示：Phosphor Icons（MIT）。對戰字型：Fusion Pixel（SIL OFL）。每日目標是估算，不能代替醫師或營養師的建議。</p>
    </Page>
  )
}

/** 先做好檔案，再按一次分享：iPhone 只允許按下按鈕的當下打開分享。 */
export function PdfSheet() {
  const [span, setSpan] = useState(30)
  const [file, setFile] = useState(null)
  const [busy, setBusy] = useState(false)
  const today = epochDay()
  const pick = (v) => { setSpan(v); setFile(null) }
  const make = async () => {
    setBusy(true)
    try {
      const profile = get('profile')
      const blob = await buildReport({ diary: get('diary'), weights: get('weights'), metrics: get('metrics'), water: get('water'), profile, waterGoal: waterGoal(profile.weightKg), today, span })
      if (blob) setFile(blob); else notice('這段時間還沒有紀錄')
    } catch { notice('報告沒有做成功，請再試一次') }
    setBusy(false)
  }
  return (
    <Sheet title="PDF 報告" footer={file ? <button class="btn" onClick={() => share(`FitBite報告-${new Date().toLocaleDateString('sv')}.pdf`, file, 'application/pdf')}>分享或儲存</button> : <button class="btn" disabled={busy} onClick={make}>{busy ? '製作中…' : '做一份報告'}</button>}>
      <Segments label="期間" options={[[7, '近 7 天'], [30, '30 天'], [90, '90 天']]} value={span} onChange={pick} />
      <p class="soft-text">{file ? '報告做好了。' : '包含每日熱量、營養素、體重變化和每天吃了什麼。只在這支手機上製作，不會上傳。'}</p>
    </Sheet>
  )
}

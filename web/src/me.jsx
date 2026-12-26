import { useRef, useState } from 'preact/hooks'
import { ACTIVITY, DIETS, GOALS, MASCOTS, dailyTarget, dayToDate, effectiveGoal, epochDay, isRestricted, losingTooFast, parseDislikes, petBond, petLevel, petMood, totals, waterGoal } from './domain.js'
import { FOOD_TAGS } from './fooddata.js'
import { InstallSteps, isInstalled } from './install.jsx'
import { Mascot, MascotHead } from './mascot.jsx'
import { eraseAll, exportBackup, flag, get, parseBackup, restoreBackup, set, useStore } from './store.js'
import { Bar, close, Field, fmt, Grid, Icon, notice, number, open, Page, Row, Segments, Toggle } from './ui.jsx'

export function Me() {
  useStore()
  const p = get('profile')
  const { mascot } = get('pet')
  return (
    <main class="tab">
      <header class="tab-head"><h1>我的</h1></header>
      <div class="bento">
        <button class="cell pet-row" onClick={() => open('pet')}><MascotHead mascot={mascot} size={72} /><span><b>{MASCOTS[mascot]}</b><small>照顧、換夥伴</small></span><Icon icon="caret_right" size={18} /></button>
        <div class="cell three"><span><small>體重</small><b>{p.weightKg} kg</b></span><span><small>每日目標</small><b>{fmt(dailyTarget(p).kcal)} 大卡</b></span><span><small>方向</small><b>{GOALS[effectiveGoal(p)]}</b></span></div>
        <div class="cell list">
          <Row icon="scales" title="體重" text="記體重、看變化" onClick={() => open('weight')} />
          <Row icon="target" title="身體資料與目標" text="活動量、目標、每日熱量" onClick={() => open('goal')} />
          <Row icon="orange" title="飲食偏好" text="吃素、過敏、不喜歡的" onClick={() => open('diet')} />
          <Row icon="tag" title="我新增的食物" text="修改或刪除" onClick={() => open('myfoods')} />
          <Row icon="gear_six" title="設定" text="外觀、備份、加到主畫面" onClick={() => open('settings')} />
        </div>
      </div>
    </main>
  )
}

// ---- 身體資料與第一次使用 ----
function useProfileForm(p) {
  const [form, setForm] = useState({ sex: p?.sex ?? 'FEMALE', birthYear: String(p?.birthYear ?? ''), heightCm: String(p?.heightCm ?? ''), weightKg: String(p?.weightKg ?? ''), activity: p?.activity ?? 'LIGHT', goal: p?.goal ?? 'LOSE', restricted: p?.restricted ?? false })
  const year = new Date().getFullYear()
  const birthYear = number(form.birthYear, year - 110, year - 10)
  const heightCm = number(form.heightCm, 100, 230)
  const weightKg = number(form.weightKg, 25, 300)
  const profile = birthYear && Number.isInteger(birthYear) && heightCm && weightKg ? { ...form, birthYear, heightCm, weightKg } : null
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
  return <div class="target"><span><small>每日目標</small><strong>{fmt(t.kcal)} 大卡</strong></span><small>蛋白質 {t.protein} g · 碳水 {t.carb} g · 脂肪 {t.fat} g</small></div>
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
  const lo = Math.min(...recent.map(([, v]) => v)) - 0.5
  const hi = Math.max(...recent.map(([, v]) => v)) + 0.5
  const span = Math.max(1, (recent.at(-1)?.[0] ?? 0) - (recent[0]?.[0] ?? 0))
  const points = recent.map(([d, v]) => [6 + ((d - recent[0][0]) / span) * 288, 94 - ((v - lo) / (hi - lo)) * 88])
  const date = (d) => dayToDate(d).toLocaleDateString('zh-TW', { month: 'numeric', day: 'numeric' })
  return (
    <Page title="體重">
      <div class="card"><Field label="今天的體重" unit="kg" inputMode="decimal" placeholder={latest ? String(latest[1]) : ''} value={text} onInput={setText} error={text && !kg ? '請填 25～300' : null} /><button class="btn" disabled={!kg} onClick={save}>記下來</button></div>
      {fast && <p class="card hero-card">這幾週每週大約掉 {fast.toFixed(1)} kg，有點快。慢慢來比較好，記得吃夠；不舒服的話請找醫師或營養師聊聊。</p>}
      {recent.length > 1 && <div class="card"><svg class="line" viewBox="0 0 300 100" role="img" aria-label={`體重從 ${recent[0][1]} 到 ${latest[1]} 公斤`}><polyline points={points.map((p) => p.join()).join(' ')} fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round" /><circle cx={points.at(-1)[0]} cy={points.at(-1)[1]} r="4" fill="currentColor" /></svg><div class="chart-labels"><span>{date(recent[0][0])}　{recent[0][1]} kg</span><span>{date(latest[0])}　{latest[1]} kg</span></div></div>}
      <div class="card list">{[...history].reverse().slice(0, 30).map(([d, v]) => <div class="row static" key={d}><span class="row-text"><b>{v} kg</b><small>{date(d)}</small></span><button class="icon-btn" aria-label={`刪除 ${date(d)} 的體重`} onClick={() => { const before = get('weights'); const { [d]: _, ...rest } = before; set('weights', rest); notice('已刪除', () => set('weights', before)) }}><Icon icon="trash" size={20} /></button></div>)}</div>
      <p class="soft-text small">體重只存在這支手機，不會給好友看到。</p>
    </Page>
  )
}

export function PetPage() {
  useStore()
  const pet = get('pet')
  const day = epochDay()
  const diary = get('diary')
  const level = petLevel(new Set(diary.map((e) => e.day)).size)
  const bond = petBond(pet.days.length)
  const [action, line] = petMood(new Date().getHours(), totals(diary.filter((e) => e.day === day)).kcal, dailyTarget(get('profile')).kcal)
  const change = (x) => set('pet', (p) => ({ ...p, ...x }))
  return (
    <Page title={MASCOTS[pet.mascot]}>
      <div class="card hero-card center"><Mascot mascot={pet.mascot} action={action} pixel={pet.pixel} size={192} /><p>{line}</p></div>
      <div class="card"><b>Lv.{level.level}</b><Bar value={level.fraction} /><small class="soft-text">{level.toNext ? `再記錄 ${level.toNext} 天升級，只看有沒有記，不看吃多少` : '已經滿級了'}</small></div>
      <div class="card"><b>{bond.stage}</b><small class="soft-text">摸過 {pet.days.length} 天{bond.toNext ? `，再 ${bond.toNext} 天會更熟` : ''}</small></div>
      <h3>樣子</h3><Segments label="樣子" options={[[true, '像素'], [false, '毛絨']]} value={pet.pixel} onChange={(pixel) => change({ pixel })} />
      <h3>換夥伴</h3>
      <div class="pets" role="group" aria-label="換夥伴">{Object.entries(MASCOTS).map(([k, name]) => <button key={k} aria-pressed={pet.mascot === k} onClick={() => change({ mascot: k })}><MascotHead mascot={k} size={64} />{name}</button>)}</div>
    </Page>
  )
}

export function SettingsPage() {
  useStore()
  const file = useRef()
  const settings = get('settings')
  const backup = async () => {
    const name = `FitBite備份-${new Date().toLocaleDateString('sv')}.json`
    const f = new File([exportBackup()], name, { type: 'application/json' })
    if (navigator.canShare?.({ files: [f] })) {
      try { await navigator.share({ files: [f] }); return } catch (e) { if (e.name === 'AbortError') return }
    }
    const a = Object.assign(document.createElement('a'), { href: URL.createObjectURL(f), download: name })
    a.click()
    setTimeout(() => URL.revokeObjectURL(a.href), 60_000)
  }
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
      <h3>外觀</h3><Segments label="外觀" options={[['auto', '跟著手機'], ['light', '淺色'], ['dark', '深色']]} value={settings.theme} onChange={(theme) => set('settings', (s) => ({ ...s, theme }))} />
      <div class="card list">
        <Row icon="folder_simple" title="備份" text="把紀錄存成檔案，換手機時用" onClick={backup} />
        <Row icon="arrows_down_up" title="還原備份" text="從備份檔讀回來" onClick={() => file.current.click()} />
        {!isInstalled && <Row icon="house" title="加到主畫面" text="像 App 一樣打開" onClick={() => open('install')} />}
      </div>
      <input ref={file} type="file" accept="application/json,.json" hidden onChange={restore} />
      <p class="soft-text small">紀錄只存在這支手機。刪掉主畫面的 FitBite 會一起刪掉紀錄，記得偶爾備份。</p>
      <button class="btn soft danger-text" onClick={() => open('confirm', { title: '清除這支手機的紀錄？', text: '飲食、喝水、體重和夥伴都會刪掉，不能復原。好友帳號不受影響。', action: '全部清除', onConfirm: () => { close(true); eraseAll() } })}>清除所有紀錄</button>
      <p class="soft-text small">食物資料：衛生福利部食品藥物管理署「食品營養成分資料集」（政府資料開放授權條款第 1 版）。圖示：Phosphor Icons（MIT）。每日目標是估算，不能代替醫師或營養師的建議。</p>
    </Page>
  )
}

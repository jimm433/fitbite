import { useEffect, useRef, useState } from 'preact/hooks'
import { epochDay, isWeekend, routineHour, MASCOTS, MEALS, petBond, petLevel } from './domain.js'
import { FIREBASE, SITE } from './config.js'
import { INTERACTIONS } from './interactions.js'
import { InstallSteps, isInAppBrowser, isInstalled, isIos } from './install.jsx'
import { MascotHead } from './mascot.jsx'
import { startSignIn } from './signin.js'
import { flag, get, useStore } from './store.js'
import { petOnce } from './today.jsx'
import { Bar, close, ConfirmSheet, copyText, Field, Grid, Icon, notice, open, Page, Segments, Sheet, Toggle, useAction } from './ui.jsx'

export const cloudReady = __EMULATOR__ || !!FIREBASE.apiKey
let cloud = null
export const loadCloud = () => import('./cloud.js').then((m) => (cloud = m))
const explain = (e) => (cloud ? cloud.explain(e) : '網路好像不通，等一下再試')

/** 好友資料；第一次用到才載入雲端程式。 */
export function useCloud() {
  const [state, setState] = useState(cloud?.snapshot() ?? null)
  const [failed, setFailed] = useState(false)
  useEffect(() => {
    if (!cloudReady) return
    let stop = () => {}
    let alive = true
    loadCloud().then((c) => { if (alive) stop = c.watch(setState) }, () => alive && setFailed(true))
    return () => { alive = false; stop() }
  }, [])
  return { state, failed }
}
export const unreadCount = (s) => (s ? s.inbox.filter((m) => !m.read).length + s.incoming.length : 0)

const SNACKS = { APPLE: '🍎 蘋果', STRAWBERRY: '🍓 草莓', BANANA: '🍌 香蕉', CARROT: '🥕 紅蘿蔔', WATERMELON: '🍉 西瓜', CORN: '🌽 玉米' }
const MOODS = { GREAT: '😄 很棒', OK: '🙂 還不錯', TIRED: '😪 有點累', STRESSED: '😣 壓力大', HUNGRY: '🤤 好餓' }
export const CHALLENGES = { LOG: ['一起記錄', '有記錄就打勾'], WATER: ['一起喝水', '喝水達標就打勾'], MEALS: ['規律三餐', '三餐都有記就打勾'], BREAKFAST: ['好好早餐', '有記早餐就打勾'], STEPS: ['一起走路', '網頁版讀不到步數'] }

function inboxText(m) {
  if (m.type === 'RECOMMEND' && m.food) return `推薦你：${m.food}`
  if (m.type === 'SNACK') return `送你的夥伴一份${SNACKS[m.snack] ? ` ${SNACKS[m.snack]}` : '點心'}`
  return INTERACTIONS[m.type]?.[1] ?? '跟你打了招呼'
}
const activeStreak = (f, today) => (f.lastLoggedDay >= today - 2 ? f.streak ?? 0 : 0)
function summary(f, today) {
  if (f.paused) return '暫停分享中'
  return [
    f.lastLoggedDay === today ? '今天記錄了' : '今天還沒記錄',
    activeStreak(f, today) > 0 && `連續 ${f.streak} 天`,
    f.waterDoneDay === today && '喝水達標',
    f.moodDay === today && MOODS[f.mood] && `心情 ${MOODS[f.mood]}`,
  ].filter(Boolean).join(' · ')
}

// ---- 可以送的互動，分類和 Android 版的 FriendActions 一致 ----
const greeting = (hour) => (hour >= 6 && hour <= 9 ? 'GOOD_MORNING' : hour >= 21 ? 'GOODNIGHT' : 'HELLO')
const mealInvite = (hour) => (hour >= 5 && hour <= 13 ? 'LUNCH' : hour >= 14 && hour <= 19 ? 'DINNER' : 'MORNING')
const actionGroups = (day, hour) => [
  ['打氣', ['CHEER', 'HUG', 'VISIT']],
  ['關心', [greeting(hour), 'POKE', 'WATER']],
  ['一起吃', [mealInvite(hour), 'SNACK', 'RECOMMEND']],
  ['一起動', [isWeekend(day) && hour >= 8 && hour <= 17 ? 'WEEKEND_WALK' : 'EVENING_WALK', 'STRETCH', 'CHALLENGE']],
]
/** 好友卡上最多兩個互動，送過的不換成別的。 */
function cardActions(f, day, hour) {
  const list = []
  if (!f.paused && f.moodDay === day && ['TIRED', 'STRESSED'].includes(f.mood)) list.push('HUG')
  if (!f.paused && f.lastLoggedDay !== day) list.push('POKE')
  if (greeting(hour) !== 'HELLO') list.push(greeting(hour))
  if (!f.paused && f.waterDoneDay !== day) list.push('WATER')
  return [...list, 'CHEER', 'VISIT'].slice(0, 2)
}
function useSend() {
  const [busy, run] = useAction(explain)
  const send = (f, type, extra) => {
    if (type === 'SNACK' && !extra) return open('snack', { friend: f })
    if (type === 'RECOMMEND' && !extra) return open('recommend', { friend: f })
    if (type === 'CHALLENGE') return open('challenge', { only: f.uid })
    return run(() => cloud.send(f.uid, type, type === 'MORNING' ? { wakeDay: epochDay() + 1 } : extra), `已送給 ${f.name}：${INTERACTIONS[type][0]}`)
  }
  return [busy, send]
}
const labelOf = (type) => (type === 'CHALLENGE' ? '發起挑戰' : INTERACTIONS[type][0])

// ---- 分頁 ----
export function Friends({ day, hour }) {
  const { state, failed } = useCloud()
  const [view, setView] = useState('friends')
  let body
  if (!cloudReady) body = <div class="card center"><p class="soft-text">好友功能還沒開通。</p></div>
  else if (failed) body = <div class="card center"><p>好友功能沒有載入成功</p><button class="btn soft" onClick={() => location.reload()}>重新整理</button></div>
  else if (!state?.ready) body = <p class="soft-text">載入中…</p>
  else if (!state.uid) body = <SignIn />
  else {
    body = <>
      <Segments label="檢視" options={[['friends', '好友'], ['challenges', '挑戰']]} value={view} onChange={setView} />
      {state.error && <p class="warn">{state.error}</p>}
      {view === 'friends' ? <FriendList {...{ state, day, hour }} /> : <ChallengeList {...{ state, day }} />}
    </>
  }
  return <main class="tab"><header class="tab-head"><h1>好友</h1></header>{body}</main>
}

function SignIn() {
  const code = flag.get('invite')
  const blocked = isInAppBrowser
  return (
    <>
      <PetFriend />
      <div class="card hero-card">
        <h2>找個朋友一起記錄</h2>
        <p>用 Google 登入後會有自己的好友代碼，iPhone 和 Android 都能互加。</p>
        {code && <p>朋友的代碼：<b class="code-inline">{code}</b> <button class="chip light" onClick={() => copyText(code)}>複製</button></p>}
        <ul class="ticks"><li>好友看得到：名字、夥伴、有沒有記錄、連續天數、喝水達標</li><li>好友看不到：體重、熱量、你吃了什麼</li></ul>
      </div>
      {blocked || (isIos && !isInstalled) ? <div class="card"><h3>先加到主畫面，再登入</h3><p class="soft-text">主畫面版要另外登入一次，直接在那邊登入比較省事。</p><InstallSteps /></div> : null}
      {!blocked && <button class="btn google" onClick={() => startSignIn().catch(() => notice('沒有打開登入頁，請再按一次'))}>用 Google 登入</button>}
    </>
  )
}

/** 每個人預設都有一位好友：自己的夥伴。 */
function PetFriend() {
  useStore()
  const pet = get('pet')
  const day = epochDay()
  const level = petLevel(new Set(get('diary').map((e) => e.day)).size)
  const done = pet.days.includes(day)
  return (
    <div class="card friend"><button class="friend-main" onClick={() => open('pet')}><MascotHead mascot={pet.mascot} /><span><b>{MASCOTS[pet.mascot]}</b><small>你的夥伴 · Lv.{level.level} · {petBond(pet.days.length).stage}</small></span></button>
      <button class="btn small" disabled={done} onClick={() => { petOnce(day); notice(`${MASCOTS[pet.mascot]}：好開心`) }}>{done ? '摸過了' : '摸摸'}</button></div>
  )
}

function FriendList({ state, day, hour }) {
  const [busy, run] = useAction(explain)
  const [sending, send] = useSend()
  const { account, friends, incoming, outgoing, inbox } = state
  const recent = inbox.slice(0, 3)
  // 看過這一頁就算讀過；先記住哪些是新的，畫面上才標得出來。
  const fresh = useRef(new Set())
  inbox.forEach((m) => { if (!m.read) fresh.current.add(m.id) })
  useEffect(() => { if (inbox.some((m) => !m.read)) cloud.markInboxRead().catch(() => {}) }, [inbox])
  return (
    <>
      {incoming.map((l) => (
        <div class="card hero-card" key={l.id}><b>{l.name} 想加你好友</b><div class="row2"><button class="btn soft" disabled={busy} onClick={() => run(() => cloud.removeLink(l.id), '已婉拒')}>婉拒</button><button class="btn" disabled={busy} onClick={() => run(() => cloud.accept(l.id), `你和 ${l.name} 是好友了`)}>接受</button></div></div>
      ))}
      {recent.length > 0 && <>
        <h2 class="label">收到的互動</h2>
        <div class="card list">{recent.map((m) => <InboxRow key={m.id} m={m} fresh={fresh.current.has(m.id)} />)}
          {inbox.length > 3 && <button class="btn soft small" onClick={() => open('inbox')}>看全部 {inbox.length} 則</button>}</div>
      </>}
      <h2 class="label">我的好友</h2>
      <PetFriend />
      {friends.map((f) => (
        <div class="card friend-card" key={f.uid}>
          <button class="friend-main" onClick={() => open('friend', { uid: f.uid })}><MascotHead mascot={cloud.mascotOf(f.mascot)} /><span><b>{f.name}</b><small>{f.paused ? '' : `Lv.${f.petLevel} · `}{summary(f, day)}</small></span><Icon icon="caret_right" size={18} /></button>
          <div class="row2">{cardActions(f, day, hour).map((t) => { const sent = cloud.sentToday(f.uid, t); return <button key={t} class="btn soft small" disabled={sending || sent} onClick={() => send(f, t)}>{sent ? '已送出' : labelOf(t)}</button> })}</div>
        </div>
      ))}
      <AddFriend account={account} />
      {outgoing.length > 0 && <><h2 class="label">等對方接受</h2><div class="card list">{outgoing.map((l) => <div class="row static" key={l.id}><span class="row-text"><b>{l.name}</b></span><button class="chip" disabled={busy} onClick={() => run(() => cloud.removeLink(l.id), '已取消邀請')}>取消</button></div>)}</div></>}
      <button class="btn soft" onClick={() => open('account')}>我的好友帳號設定</button>
    </>
  )
}
const InboxRow = ({ m, fresh }) => (
  <div class="row static"><MascotHead mascot={cloud.mascotOf(m.fromMascot)} size={36} /><span class="row-text"><b>{m.fromName}</b><small>{inboxText(m)}</small></span>{fresh && <span class="new">新</span>}</div>
)
export function InboxPage() {
  const { state } = useCloud()
  return <Page title="收到的互動"><div class="card list">{state?.inbox.map((m) => <InboxRow key={m.id} m={m} />)}</div></Page>
}

function AddFriend({ account }) {
  const [text, setText] = useState(flag.get('invite') ?? '')
  const [busy, run] = useAction(explain)
  const code = account?.friendCode
  const share = async () => {
    const url = `${SITE}?add=${code}&openExternalBrowser=1`
    const message = `一起用 FitBite 記錄飲食吧！我的好友代碼是 ${code}。\niPhone 打開這個連結就能用：${url}`
    if (!navigator.share) return copyText(message)
    try { await navigator.share({ text: message }) } catch (e) { if (e.name !== 'AbortError') copyText(message) }
  }
  const add = () => run(() => cloud.addFriend(text), (name) => { flag.set('invite', null); setText(''); return `已送出邀請給 ${name}` })
  return (
    <div class="card">
      <h3>加好友</h3>
      <div class="my-code"><span><small>我的代碼</small><b>{code ?? '產生中…'}</b></span><button class="btn small" disabled={!code} onClick={share}>邀請朋友</button></div>
      <Field label="朋友的代碼" placeholder="輸入或貼上 6 碼代碼" autoCapitalize="characters" autoComplete="off" autoCorrect="off" spellcheck={false} value={text} onInput={setText} />
      <button class="btn" disabled={busy || !text.trim()} onClick={add}>送出邀請</button>
    </div>
  )
}

export function FriendPage({ uid }) {
  const { state } = useCloud()
  const [busy, send] = useSend()
  const [, run] = useAction(explain)
  const day = epochDay()
  const hour = routineHour()
  const f = state?.friends.find((x) => x.uid === uid)
  if (!f) return <Page title="好友"><p class="soft-text">{state?.ready ? '你們現在不是好友。' : '載入中…'}</p></Page>
  const tile = (label, value) => <span><small>{label}</small><b>{value}</b></span>
  return (
    <Page title={f.name}>
      <div class="card hero-card friend-top"><MascotHead mascot={cloud.mascotOf(f.mascot)} size={96} /><span><b>{MASCOTS[cloud.mascotOf(f.mascot)]}{f.paused ? '' : ` Lv.${f.petLevel}`}</b><small>{summary(f, day)}</small></span></div>
      {!f.paused && <div class="card three">{tile('今天', f.lastLoggedDay === day ? '記錄了' : '還沒記')}{tile('連續', `${activeStreak(f, day)} 天`)}{tile('喝水', f.waterDoneDay === day ? '達標' : '還沒')}</div>}
      <button class="btn" onClick={() => open('chat', { uid, name: f.name })}>聊天</button>
      {actionGroups(day, hour).map(([title, types]) => (
        <section key={title}><h2 class="label">{title}</h2>
          <Grid label={title} selected={() => false} onPick={(t) => send(f, t)} options={types.map((t) => { const sent = t !== 'CHALLENGE' && cloud.sentToday(uid, t); return [t, sent ? '已送出' : labelOf(t), busy || sent] })} /></section>
      ))}
      <button class="btn soft danger-text" onClick={() => open('confirm', { title: `和 ${f.name} 解除好友？`, text: '你們會看不到對方的狀態，聊天內容會永久刪除，你們互相發起的挑戰也會分開。之後可以用代碼重新加。', action: '解除好友', onConfirm: () => run(() => cloud.unfriend(uid), '已解除好友').then((ok) => ok && close()) })}>解除好友</button>
    </Page>
  )
}

export function SnackSheet({ friend }) {
  const [busy, send] = useSend()
  return <Sheet title={`送 ${friend.name} 的夥伴點心`}><Grid label="點心" options={Object.entries(SNACKS).map(([k, v]) => [k, v, busy])} selected={() => false} onPick={(snack) => send(friend, 'SNACK', { snack }).then((ok) => ok && close())} /></Sheet>
}
export function RecommendSheet({ friend }) {
  const [busy, send] = useSend()
  const foods = [...new Map([...get('diary')].sort((a, b) => b.at - a.at).filter((e) => e.foodId && !/^(U|B\d)/.test(e.foodId)).map((e) => [e.foodId, e.name]))].slice(0, 12)
  return (
    <Sheet title={`推薦食物給 ${friend.name}`}>
      {foods.length ? <><p class="soft-text">從你最近吃過的選一樣，只會送出名稱。</p><Grid cols={2} label="食物" options={foods.map(([id, name]) => [id, name, busy])} selected={() => false} onPick={(id) => send(friend, 'RECOMMEND', { food: foods.find(([k]) => k === id)[1].slice(0, 100), foodId: id }).then((ok) => ok && close())} /></>
        : <p class="soft-text">先記幾筆吃過的食物，就能從裡面挑來推薦。</p>}
    </Sheet>
  )
}

const QUICK = ['加油！', '今天吃什麼？', '我記錄了 ✓', '一起去走走？', '記得喝水', '晚安～']
export function ChatPage({ uid, name }) {
  const { state } = useCloud()
  const [messages, setMessages] = useState(null)
  const [error, setError] = useState(null)
  const [text, setText] = useState('')
  const [busy, run] = useAction(explain)
  const end = useRef()
  const signedIn = !!state?.uid
  useEffect(() => { if (signedIn) return cloud.watchMessages(uid, setMessages, setError) }, [uid, signedIn])
  useEffect(() => { end.current?.scrollIntoView({ block: 'end' }) }, [messages?.length])
  const send = (t) => run(() => cloud.sendMessage(uid, t)).then((ok) => ok && t === text && setText(''))
  const time = (d) => d.toLocaleString('zh-TW', { month: 'numeric', day: 'numeric', hour: '2-digit', minute: '2-digit', hour12: false })
  return (
    <Page title={name} footer={<form class="chat-box" onSubmit={(e) => { e.preventDefault(); if (text.trim()) send(text) }}><input aria-label="訊息" placeholder="說點什麼" maxLength={200} value={text} onInput={(e) => setText(e.currentTarget.value)} /><button class="btn small" disabled={busy || !text.trim()}>送出</button></form>}>
      {error && <p class="warn">{error}</p>}
      {messages?.length === 0 && <p class="soft-text center">還沒有訊息，打個招呼吧。</p>}
      <div class="chat">{messages?.map((m) => (
        <div key={m.id} class={m.mine ? 'msg mine' : 'msg'}><p>{m.text}</p><small>{time(m.at)}{m.mine && <button onClick={() => run(() => cloud.deleteMessage(uid, m.id), '已收回')}>收回</button>}</small></div>
      ))}<span ref={end} /></div>
      <div class="quick">{QUICK.map((q) => <button class="chip" key={q} disabled={busy} onClick={() => send(q)}>{q}</button>)}</div>
    </Page>
  )
}

// ---- 挑戰 ----
function ChallengeList({ state, day }) {
  const active = state.challenges.filter((c) => day < c.startDay + c.days)
  const ended = state.challenges.filter((c) => day >= c.startDay + c.days).slice(0, 5)
  return (
    <>
      <button class="btn" onClick={() => open('challenge')}>發起挑戰</button>
      {!state.challenges.length && <div class="card center"><p class="soft-text">挑戰是一起完成，不排名。記錄或喝水達標後會自動打勾。</p></div>}
      {active.map((c) => <Challenge key={c.id} {...{ c, day, uid: state.uid }} />)}
      {ended.length > 0 && <h2 class="label">已結束</h2>}
      {ended.map((c) => <Challenge key={c.id} {...{ c, day, uid: state.uid }} />)}
    </>
  )
}
function Challenge({ c, day, uid }) {
  const [busy, run] = useAction(explain)
  const over = day >= c.startDay + c.days
  const done = (u) => new Set((c.progress?.[u] ?? []).filter((d) => d >= c.startDay && d < c.startDay + c.days))
  const total = c.memberUids.reduce((s, u) => s + done(u).size, 0) / (c.memberUids.length * c.days)
  return (
    <div class="card">
      <div class="next-head"><span><b>{CHALLENGES[c.type]?.[0] ?? '挑戰'}</b><small>{over ? '結束了' : `第 ${Math.max(1, day - c.startDay + 1)} 天，共 ${c.days} 天`} · 全隊完成 {Math.floor(total * 100)}%</small></span>
        {c.owner !== uid && !over && <button class="chip" disabled={busy} onClick={() => open('confirm', { title: '退出這個挑戰？', text: '你的名字和進度會從挑戰裡移除，其他人可以繼續。', action: '退出', onConfirm: () => run(() => cloud.leaveChallenge(c.id), '已退出挑戰') })}>退出</button>}
        {c.owner === uid && <button class="icon-btn" aria-label="刪除挑戰" disabled={busy} onClick={() => open('confirm', { title: '刪除這個挑戰？', text: '所有成員都會看不到，不能復原。', action: '刪除', onConfirm: () => run(() => cloud.deleteChallenge(c.id), '已刪除挑戰') })}><Icon icon="trash" size={20} /></button>}</div>
      {c.note && <p>{c.note}</p>}
      <Bar value={total} />
      {c.memberUids.map((u) => <div class="member" key={u}><span>{u === uid ? '我' : c.names?.[u] ?? '朋友'}</span><span class="soft-text">{done(u).size} / {c.days} 天</span>{!over && <span class={done(u).has(day) ? 'tick on' : 'tick'}>{done(u).has(day) ? '今天完成' : '今天還沒'}</span>}</div>)}
      {c.type === 'STEPS' && !over && <p class="soft-text small">走路要從 Android App 讀步數，網頁版沒辦法打勾。</p>}
    </div>
  )
}
export function ChallengeSheet({ only }) {
  const { state } = useCloud()
  const friends = (state?.friends ?? []).filter((f) => !f.paused)
  const [type, setType] = useState('LOG')
  const [days, setDays] = useState(7)
  const [picked, setPicked] = useState(only ? [only] : [])
  const [busy, run] = useAction(explain)
  const chosen = friends.filter((f) => picked.includes(f.uid))
  const create = () => run(() => cloud.createChallenge(type, days, chosen), '挑戰開始了').then((ok) => ok && close())
  return (
    <Sheet title="發起挑戰" footer={<button class="btn" disabled={busy || !chosen.length} onClick={create}>從今天開始</button>}>
      <Grid cols={2} label="挑戰" options={['LOG', 'WATER', 'MEALS', 'BREAKFAST'].map((k) => [k, CHALLENGES[k][0]])} selected={(k) => k === type} onPick={setType} />
      <p class="soft-text">{CHALLENGES[type][1]}，只看有沒有做到，不看吃多少。</p>
      <Segments label="天數" options={[[7, '7 天'], [14, '14 天'], [21, '21 天']]} value={days} onChange={setDays} />
      <h3>找誰一起（最多 9 位）</h3>
      {friends.length ? <Grid cols={2} label="好友" options={friends.map((f) => [f.uid, f.name, !picked.includes(f.uid) && chosen.length >= 9])} selected={(u) => picked.includes(u)} onPick={(u) => setPicked(picked.includes(u) ? picked.filter((x) => x !== u) : [...picked, u])} /> : <p class="soft-text">先加一位好友，就能一起挑戰。</p>}
    </Sheet>
  )
}

// ---- 好友帳號 ----
export function AccountPage() {
  const { state } = useCloud()
  const account = state?.account
  const [name, setName] = useState(null)
  const [busy, run] = useAction(explain)
  if (!account) return <Page title="好友帳號設定"><p class="soft-text">{state?.ready ? '還沒登入。' : '載入中…'}</p></Page>
  const value = name ?? account.name
  const remove = () => {
    if (cloud.justConfirmed()) return run(() => cloud.deleteCloudData(), '已刪除好友帳號').then((ok) => ok && close())
    cloud.startConfirming()
    return startSignIn().catch(() => notice('沒有打開登入頁，請再按一次'))
  }
  return (
    <Page title="好友帳號設定">
      {cloud.appOwnsStatus(account) && <p class="card soft-text">這個帳號也在用 Android App，好友看到的進度以 App 的紀錄為準，網頁版不會蓋掉它。</p>}
      <div class="card"><Field label="好友看到的名字" maxLength={20} value={value} onInput={setName} /><button class="btn" disabled={busy || !value.trim() || value.trim() === account.name} onClick={() => run(() => cloud.rename(value), '名字改好了').then((ok) => ok && setName(null))}>儲存</button></div>
      <div class="card"><Toggle title="暫停分享" text="好友只看得到你的名字和夥伴，挑戰也不會打勾" checked={!!account.paused} onChange={(v) => run(() => cloud.setPaused(v), v ? '已暫停分享' : '已恢復分享')} /></div>
      <button class="btn soft" onClick={() => run(() => cloud.signOut(), '已登出').then((ok) => ok && close())}>登出</button>
      <button class="btn soft danger-text" disabled={busy} onClick={() => open('confirm', { title: '刪除好友帳號？', text: `好友、聊天、挑戰、代碼和登入帳號都會從雲端刪掉，不能復原。${cloud.appOwnsStatus(account) ? 'Android App 的好友也會一起消失。' : ''}這支手機裡的飲食紀錄會留著。${cloud.justConfirmed() ? '' : '為了確認是你本人，要先用同一個 Google 帳號登入一次。'}`, action: cloud.justConfirmed() ? '刪除' : '登入確認', onConfirm: remove })}>刪除好友帳號</button>
    </Page>
  )
}

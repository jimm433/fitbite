import { useEffect, useRef, useState } from 'preact/hooks'
import { epochDay, isWeekend, routineHour, MASCOTS, MEALS, petBond, petLevel } from './domain.js'
import { FIREBASE, SITE } from './config.js'
import { INTERACTIONS, MIRROR } from './interactions.js'
import { InstallSteps, isInAppBrowser, isInstalled, isIos } from './install.jsx'
import { MascotHead, poseUrl } from './mascot.jsx'
import { startSignIn } from './signin.js'
import { flag, get, useStore } from './store.js'
import { Bar, close, copyText, Field, Grid, Icon, notice, open, Page, Row, Segments, Sheet, swap, Toggle, useAction } from './ui.jsx'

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
/** 對戰練習用：好友現在的夥伴和等級；暫停分享的不列。 */
export function useFriendPets() {
  const { state } = useCloud()
  return (state?.friends ?? []).filter((f) => !f.paused).map((f) => ({ uid: f.uid, name: f.name, mascot: cloud.mascotOf(f.mascot), petLevel: Math.min(10, Math.max(1, Math.floor(f.petLevel) || 1)) }))
}
/** 有新東西的好友人數，加上等我回覆的邀請。 */
export const unreadCount = (s) => (s ? s.friends.filter((f) => unreadFrom(s, f.uid) > 0).length + s.groups.filter((g) => cloud.unreadChat(g.id)).length + s.incoming.length : 0)
const unreadFrom = (s, uid) => s.inbox.filter((m) => m.from === uid && !m.read).length + (cloud.unreadChat(uid) ? 1 : 0)

const SNACKS = { APPLE: '🍎 蘋果', STRAWBERRY: '🍓 草莓', BANANA: '🍌 香蕉', CARROT: '🥕 紅蘿蔔', WATERMELON: '🍉 西瓜', CORN: '🌽 玉米' }
const MOODS = { GREAT: '😄 很棒', OK: '🙂 還不錯', TIRED: '😪 有點累', STRESSED: '😣 壓力大', HUNGRY: '🤤 好餓' }
export const CHALLENGES = { LOG: ['一起記錄', '有記錄就打勾'], WATER: ['一起喝水', '喝水達標就打勾'], MEALS: ['規律三餐', '三餐都有記就打勾'], BREAKFAST: ['好好早餐', '有記早餐就打勾'], STEPS: ['一起走路', '網頁版讀不到步數'] }

function interactionText(m) {
  if (m.type === 'RECOMMEND' && m.food) return `推薦你：${m.food}`
  if (m.type === 'SNACK') return `送你的夥伴一份${SNACKS[m.snack] ? ` ${SNACKS[m.snack]}` : '點心'}`
  return INTERACTIONS[m.type]?.[1] ?? '跟你打了招呼'
}
/** 自己送出的互動，在聊天裡用按鈕的名稱。 */
function sentText(m) {
  if (m.type === 'RECOMMEND' && m.food) return `推薦食物：${m.food}`
  if (m.type === 'SNACK' && SNACKS[m.snack]) return `送點心：${SNACKS[m.snack]}`
  if (m.type === 'THANKS') return '謝謝你！'
  return INTERACTIONS[m.type]?.[0] ?? '打招呼'
}

// ---- 夥伴貼圖，存成一行文字，格式和 Android 版的 ChatSticker 一致 ----
const STICKERS = { WAVE: ['揮手', 'wave_2'], CHEER: ['歡呼', 'cheer'], MEAL: ['吃飯', 'meal_2'], WATER: ['喝水', 'water_2'], WALK: ['散步', 'walk_1'], SLEEP: ['睡覺', 'sleep_2'], FRUIT: ['抱蘋果', 'apple'] }
function parseSticker(text) {
  const [, action, mascot] = text.trim().match(/^〔貼圖:([A-Z_]+):([A-Z_]+)〕$/) ?? []
  return Object.hasOwn(STICKERS, action ?? '') && Object.hasOwn(MASCOTS, mascot) ? { action, mascot, label: `${MASCOTS[mascot]}${STICKERS[action][0]}` } : null
}
const messageText = (text) => { const s = parseSticker(text); return s ? `傳了貼圖：${s.label}` : text }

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
/** 現在最適合送的，最多兩個；送過的不換成別的。 */
function suggestions(f, day, hour) {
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

// ---- 分頁：一個清單，點誰就打開跟誰的對話 ----
export function Friends({ day }) {
  const { state, failed } = useCloud()
  const signedIn = !!state?.uid
  let body
  if (!cloudReady) body = <div class="card center"><p class="soft-text">好友功能還沒開通。</p></div>
  else if (failed) body = <div class="card center"><p>好友功能沒有載入成功</p><button class="btn soft" onClick={() => location.reload()}>重新整理</button></div>
  else if (!state?.ready) body = <p class="soft-text">載入中…</p>
  else if (!signedIn) body = <SignIn />
  else body = <>{state.error && <p class="warn">{state.error}</p>}<PushCard /><FriendList {...{ state, day }} /></>
  return (
    <main class="tab">
      <header class="tab-head friends-head"><h1>好友</h1>{signedIn && <span>
        <button class="icon-btn" aria-label="加好友" onClick={() => open('addfriend')}><Icon icon="user_plus" size={24} /></button>
        <button class="icon-btn" aria-label="我的好友設定" onClick={() => open('account')}><Icon icon="gear_six" size={24} /></button></span>}</header>
      {body}
    </main>
  )
}

function SignIn() {
  const code = flag.get('invite')
  const blocked = isInAppBrowser
  return (
    <>
      <div class="card list"><PetRow /></div>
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

const DAY_MS = 86_400_000
/** 清單右邊的時間：今天寫幾點，之前寫日期。 */
function shortTime(at) {
  const d = new Date(at)
  if (d.toDateString() === new Date().toDateString()) return d.toLocaleTimeString('zh-TW', { hour: '2-digit', minute: '2-digit', hour12: false })
  return `${d.getMonth() + 1}/${d.getDate()}`
}
const Avatar = ({ mascot, done, size = 52 }) => <span class="avatar"><MascotHead mascot={mascot} size={size} />{done && <i title="今天記錄了" />}</span>

/** 每個人預設都有一位好友：自己的夥伴。 */
function PetRow() {
  useStore()
  const pet = get('pet')
  const level = petLevel(new Set(get('diary').map((e) => e.day)).size)
  return <button class="row person" onClick={() => open('pet')}><Avatar mascot={pet.mascot} /><span class="row-text"><b>{MASCOTS[pet.mascot]}</b><small>{pet.days.includes(epochDay()) ? '今天摸過了，很開心' : '在等你摸摸'}</small></span><small>你的夥伴 Lv.{level.level}</small></button>
}

/** 和這位好友最近一件事：留言、收到的、送出的，取最新的。 */
function latest(state, uid) {
  const m = state.last[uid]
  const got = state.inbox.find((x) => x.from === uid)
  const sent = cloud.sentHistory().findLast((x) => x.to === uid)
  return [
    m && { at: m.at.getTime(), text: (m.mine ? '你：' : '') + messageText(m.text) },
    got && { at: got.createdAt?.toMillis?.() ?? 0, text: interactionText(got) },
    sent && { at: sent.at, text: `你：${sentText(sent)}` },
  ].filter(Boolean).sort((a, b) => b.at - a.at)[0]
}

/** 名字後面接火花：今天續上了是橘色，還沒續是灰色。 */
const NameWithSpark = ({ name, spark }) => <span class="name-spark"><span>{name}</span>{spark.shown && <span class={spark.lit ? 'spark lit' : 'spark'} role="img" aria-label={`火花 ${spark.days} 天，${spark.hint}`}><Icon icon="flame_fill" size={18} />{spark.days}</span>}</span>

function PersonRow({ f, state, day }) {
  const news = unreadFrom(state, f.uid)
  const last = latest(state, f.uid)
  // 兩天以前的事就不佔位置，改看對方今天的狀態。
  const recent = last && (news > 0 || last.at > Date.now() - 2 * DAY_MS)
  return (
    <button class={news ? 'row person unread' : 'row person'} onClick={() => open('friend', { uid: f.uid })}>
      <Avatar mascot={cloud.mascotOf(f.mascot)} done={!f.paused && f.lastLoggedDay === day} />
      <span class="row-text"><b><NameWithSpark name={f.name} spark={cloud.spark(f.uid)} /></b><small>{recent ? last.text : summary(f, day)}</small></span>
      <span class="row-end">{recent && <small>{shortTime(last.at)}</small>}{news > 0 && <em aria-label={`${news} 則新的`}>{news}</em>}</span>
    </button>
  )
}

/** 群組裡一個人的名字：好友用現在的名字，不是好友的用加入時的。 */
const memberName = (state, g, uid) => (uid === state.uid ? '我' : state.friends.find((f) => f.uid === uid)?.name ?? g.names[uid] ?? '已離開的成員')
const memberMascot = (state, uid) => (uid === state.uid ? get('pet').mascot : cloud.mascotOf(state.friends.find((f) => f.uid === uid)?.mascot))
const GroupAvatar = ({ size = 52 }) => <span class="avatar group" style={{ width: `${size}px`, height: `${size}px` }}><Icon icon="users_three" size={size * 0.54} /></span>
function GroupRow({ g, state }) {
  const last = state.last[g.id]
  const unread = cloud.unreadChat(g.id)
  return (
    <button class={unread ? 'row person unread' : 'row person'} onClick={() => open('group', { id: g.id })}>
      <GroupAvatar />
      <span class="row-text"><b>{g.name}（{g.members.length}）</b><small>{last ? `${last.mine ? '你' : memberName(state, g, last.from)}：${messageText(last.text)}` : '還沒有人說話'}</small></span>
      <span class="row-end">{last && <small>{shortTime(last.at)}</small>}{unread && <em aria-label="有新留言">新</em>}</span>
    </button>
  )
}

function FriendList({ state, day }) {
  const [busy, run] = useAction(explain)
  const { friends, incoming, outgoing, inbox } = state
  // 已經不是好友的人送來的，不會出現在任何對話裡，直接算看過。
  useEffect(() => {
    if (!friends.length) return
    const known = new Set(friends.map((f) => f.uid))
    cloud.markInboxRead((m) => !known.has(m.from)).catch(() => {})
  }, [inbox, friends.length])
  const order = [
    ...friends.map((f) => [f, unreadFrom(state, f.uid) > 0, latest(state, f.uid)?.at ?? 0]),
    ...state.groups.map((g) => [g, cloud.unreadChat(g.id), state.last[g.id]?.at.getTime() ?? 0]),
  ].sort((a, b) => b[1] - a[1] || b[2] - a[2] || a[0].name.localeCompare(b[0].name, 'zh-TW')).map(([x]) => x)
  const sharing = friends.filter((f) => !f.paused)
  const logged = sharing.filter((f) => f.lastLoggedDay === day).length
  const active = state.challenges.filter((c) => day < c.startDay + c.days)
  return (
    <>
      {incoming.map((l) => (
        <div class="card hero-card" key={l.id}><b>{l.name} 想加你好友</b><div class="row2"><button class="btn soft" disabled={busy} onClick={() => run(() => cloud.removeLink(l.id), '已婉拒')}>婉拒</button><button class="btn" disabled={busy} onClick={() => run(() => cloud.accept(l.id), `你和 ${l.name} 是好友了`)}>接受</button></div></div>
      ))}
      <div class="card list">
        {outgoing.map((l) => <div class="row person" key={l.id}><Avatar mascot="KAKA" /><span class="row-text"><b>{l.name}</b><small>邀請送出了，等對方接受</small></span><button class="chip" disabled={busy} onClick={() => run(() => cloud.removeLink(l.id), '已取消邀請')}>取消</button></div>)}
        {order.map((x) => (x.members ? <GroupRow key={x.id} {...{ g: x, state }} /> : <PersonRow key={x.uid} {...{ f: x, state, day }} />))}
        <PetRow />
        {friends.length > 1 && <Row icon="plus" title="建立群組" text="和幾位好友一起聊天" onClick={() => open('newgroup')} />}
      </div>
      {sharing.length > 1 && <p class="soft-text sub-line">今天 {logged} / {sharing.length} 位好友記錄了</p>}
      {friends.length === 0
        ? <><h2 class="label">找朋友一起</h2><AddFriend account={state.account} /></>
        : <>
          <h2 class="label">一起挑戰</h2>
          <div class="card list">
            {active.map((c) => <ChallengeRow key={c.id} {...{ c, day }} />)}
            <Row icon="plus" title="約朋友一起挑戰" text="一起連續記錄、喝水或好好吃三餐" onClick={() => open('challenge')} />
            {state.challenges.length > active.length && <Row icon="medal" title="結束的挑戰" onClick={() => open('challenges')} />}
          </div>
        </>}
    </>
  )
}

export function AddFriendPage() {
  const { state } = useCloud()
  return <Page title="加好友"><AddFriend account={state?.account} /></Page>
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
    <>
      <div class="card"><h3>把我的代碼給朋友</h3><b class="big-code">{code ? `${code.slice(0, 3)} ${code.slice(3)}` : '產生中…'}</b><button class="btn" disabled={!code} onClick={share}>傳給朋友</button></div>
      <div class="card">
        <h3>朋友給我代碼</h3>
        <Field label="輸入代碼，或貼上朋友傳來的整段訊息" placeholder="6 碼代碼" autoCapitalize="characters" autoComplete="off" autoCorrect="off" spellcheck={false} value={text} onInput={setText} />
        <button class={text.trim() ? 'btn' : 'btn soft'} disabled={busy || !text.trim()} onClick={add}>送出邀請</button>
      </div>
    </>
  )
}

// ---- 和一位好友的對話：留言和互動照時間排在一起 ----
export function FriendPage({ uid }) {
  const { state } = useCloud()
  const [busy, send] = useSend()
  const [messages, setMessages] = useState(null)
  const [error, setError] = useState(null)
  const reads = useReads(uid, state)
  const day = epochDay()
  const f = state?.friends.find((x) => x.uid === uid)
  const signedIn = !!state?.uid
  useEffect(() => { if (signedIn) return cloud.watchMessages(uid, setMessages, setError) }, [uid, signedIn])
  // 打開對話就算看過。
  useEffect(() => { if (signedIn) { cloud.markInboxRead((m) => m.from === uid).catch(() => {}); cloud.markChatRead(uid) } }, [uid, signedIn, state?.inbox, state?.last[uid]?.id])
  const got = (state?.inbox ?? []).filter((m) => m.from === uid).map((m) => ({ key: `i${m.id}`, at: m.createdAt?.toDate?.() ?? new Date(), got: m }))
  const sent = signedIn ? cloud.sentHistory().filter((m) => m.to === uid).map((m) => ({ key: `s${m.at}`, at: new Date(m.at), sent: m })) : []
  const items = [...(messages ?? []).map((m) => ({ key: m.id, at: m.at, message: m })), ...got, ...sent].sort((a, b) => a.at - b.at)
  useSeen(uid, items.findLast((x) => !(x.sent || x.message?.mine))?.at, !!f)
  if (!f) return <Page title="好友"><p class="soft-text">{state?.ready ? '你們現在不是好友。' : '載入中…'}</p></Page>
  const mascot = cloud.mascotOf(f.mascot)
  const spark = cloud.spark(uid)
  return (
    <Page title={f.name} fit
      head={<div class="talk-head"><Avatar mascot={mascot} size={44} done={!f.paused && f.lastLoggedDay === day} /><span><h1><NameWithSpark name={f.name} spark={spark} /></h1><small>{spark.shown && !spark.lit ? `火花 ${spark.days} 天，${spark.hint}` : summary(f, day)}</small></span></div>}
      end={<button class="icon-btn" aria-label={`${f.name} 的資料與設定`} onClick={() => open('frienddetail', { uid })}><Icon icon="dots_three" size={26} /></button>}
      footer={<Composer {...{ chat: uid, f, busy, send, onError: setError }} />}>
      {error && <p class="warn">{error}</p>}
      {messages && !items.length && <div class="talk-empty"><MascotHead mascot={mascot} size={120} /><p class="soft-text">還沒說過話，先打個招呼吧</p></div>}
      <Talk items={items} bubble={(x) => <Bubble {...{ x, chat: uid, mascot, busy, onReply: canReply(x, items, f) && (() => send(f, replyType(x.got.type))), read: reads[uid] >= x.at ? '已讀' : '' }} />} />
    </Page>
  )
}
/** 照時間排的對話，換日時寫日期。 */
function Talk({ items, bubble }) {
  const ref = useRef()
  // 停在最新一則：有新的、鍵盤打開、下面的按鈕變多時都跟著捲；往回看舊的時不動。
  useEffect(() => {
    const body = ref.current.closest('.page-body')
    let stuck = true
    const down = () => { body.scrollTop = body.scrollHeight }
    const onScroll = () => { stuck = body.scrollHeight - body.scrollTop - body.clientHeight < 40 }
    const watch = new ResizeObserver(() => stuck && down())
    watch.observe(body)
    watch.observe(ref.current)
    body.addEventListener('scroll', onScroll, { passive: true })
    return () => { watch.disconnect(); body.removeEventListener('scroll', onScroll) }
  }, [])
  useEffect(() => { const body = ref.current.closest('.page-body'); body.scrollTop = body.scrollHeight }, [items.length])
  return (
    <div class="chat" ref={ref}>{items.map((x, i) => (
      <div key={x.key} class="chat-item">
        {(i === 0 || items[i - 1].at.toDateString() !== x.at.toDateString()) && <p class="chat-day">{dayLabel(x.at)}</p>}
        {bubble(x)}
      </div>
    ))}</div>
  )
}
/** 其他人看到什麼時候。 */
function useReads(chat, state) {
  const [reads, setReads] = useState({})
  const known = chat.startsWith('g:') ? state?.groups.some((g) => g.id === chat) : state?.friends.some((f) => f.uid === chat)
  useEffect(() => { if (known) return cloud.watchReads(chat, setReads) }, [chat, known])
  return reads
}
/** 畫面真的開著時，才讓對方看到「已讀」。 */
function useSeen(chat, at, ready) {
  const time = at?.getTime()
  useEffect(() => {
    if (!ready || !time) return
    const mark = () => document.visibilityState === 'visible' && cloud.markSeen(chat, time)
    mark()
    document.addEventListener('visibilitychange', mark)
    return () => document.removeEventListener('visibilitychange', mark)
  }, [chat, time, ready])
}

/** 群組聊天。 */
export function GroupPage({ id }) {
  const { state } = useCloud()
  const [messages, setMessages] = useState(null)
  const [error, setError] = useState(null)
  const reads = useReads(id, state)
  const g = state?.groups.find((x) => x.id === id)
  const here = !!g
  useEffect(() => { if (here) return cloud.watchMessages(id, setMessages, setError) }, [id, here])
  useEffect(() => { if (here) cloud.markChatRead(id) }, [id, here, state?.last[id]?.id])
  const items = (messages ?? []).map((m) => ({ key: m.id, at: m.at, message: m }))
  useSeen(id, items.findLast((x) => !x.message.mine)?.at, here)
  if (!g) return <Page title="群組"><p class="soft-text">{state?.ready ? '你不在這個群組裡。' : '載入中…'}</p></Page>
  const others = g.members.filter((u) => u !== state.uid)
  const readBy = (at) => others.filter((u) => reads[u] >= at).length
  return (
    <Page title={g.name} fit
      head={<div class="talk-head"><GroupAvatar size={44} /><span><h1>{g.name}</h1><small>{others.map((u) => memberName(state, g, u)).join('、') || '只剩你一個人'}</small></span></div>}
      end={<button class="icon-btn" aria-label="群組成員與設定" onClick={() => open('groupdetail', { id })}><Icon icon="dots_three" size={26} /></button>}
      footer={<Composer {...{ chat: id, onError: setError }} />}>
      {error && <p class="warn">{error}</p>}
      {messages && !items.length && <div class="talk-empty"><MascotHead mascot={get('pet').mascot} size={120} /><p class="soft-text">群組建好了，跟大家打個招呼吧</p></div>}
      <Talk items={items} bubble={(x) => <Bubble {...{ x, chat: id, read: readBy(x.at) ? `已讀 ${readBy(x.at)}` : '', sender: !x.message.mine && { name: memberName(state, g, x.message.from), mascot: memberMascot(state, x.message.from) } }} />} />
    </Page>
  )
}
/** 勾選好友。 */
const Pick = ({ friends, picked, onPick, full }) => (
  <div class="card list">{friends.map((f) => { const on = picked.includes(f.uid); return <button key={f.uid} class="row person" role="checkbox" aria-checked={on} disabled={!on && full} onClick={() => onPick(on ? picked.filter((u) => u !== f.uid) : [...picked, f.uid])}><Avatar mascot={cloud.mascotOf(f.mascot)} size={44} /><span class="row-text"><b>{f.name}</b></span><span class={on ? 'pick on' : 'pick'} /></button> })}</div>
)
export function NewGroupPage() {
  const { state } = useCloud()
  const [name, setName] = useState('')
  const [picked, setPicked] = useState([])
  const [busy, run] = useAction(explain)
  const friends = state?.friends ?? []
  const chosen = friends.filter((f) => picked.includes(f.uid))
  const create = () => run(() => cloud.createGroup(name, chosen).then((id) => swap('group', { id })))
  return (
    <Page title="建立群組" footer={<button class="btn" disabled={busy || !chosen.length} onClick={create}>{chosen.length ? `建立（連你 ${chosen.length + 1} 人）` : '先選好友'}</button>}>
      <div class="card"><Field label="群組名稱" placeholder="例如 吃貨小隊（不填就用大家的名字）" maxLength={20} value={name} onInput={setName} /></div>
      <h2 class="label">選好友，最多 9 位</h2>
      <Pick {...{ friends, picked, onPick: setPicked, full: picked.length >= 9 }} />
    </Page>
  )
}
export function GroupDetailPage({ id }) {
  const { state } = useCloud()
  const [busy, run] = useAction(explain)
  const [name, setName] = useState(null)
  const g = state?.groups.find((x) => x.id === id)
  if (!g) return <Page title="群組"><p class="soft-text">{state?.ready ? '你不在這個群組裡。' : '載入中…'}</p></Page>
  const outside = state.friends.filter((f) => !g.members.includes(f.uid))
  const changed = name != null && name.trim() && name.trim() !== g.name
  return (
    <Page title={g.name}>
      <div class="card"><Field label="群組名稱" maxLength={20} value={name ?? g.name} onInput={setName} />{changed && <button class="btn" disabled={busy} onClick={() => run(() => cloud.renameGroup(id, name), '改好了').then((ok) => ok && setName(null))}>儲存名稱</button>}</div>
      <h2 class="label">成員（{g.members.length}）</h2>
      <div class="card list">{g.members.map((u) => <div class="row person" key={u}><Avatar mascot={memberMascot(state, u)} size={44} /><span class="row-text"><b>{memberName(state, g, u)}</b></span></div>)}</div>
      {outside.length > 0 && g.members.length < cloud.GROUP_MAX && <>
        <h2 class="label">加好友進來</h2>
        <div class="card list">{outside.map((f) => <div class="row person" key={f.uid}><Avatar mascot={cloud.mascotOf(f.mascot)} size={44} /><span class="row-text"><b>{f.name}</b></span><button class="chip" disabled={busy} onClick={() => run(() => cloud.addToGroup(id, f), `${f.name} 加入群組了`)}>加入</button></div>)}</div>
        <p class="soft-text small">新成員看得到以前的留言。</p>
      </>}
      <button class="btn soft danger-text" onClick={() => open('confirm', { title: `退出「${g.name}」？`, text: g.members.length > 1 ? '你會看不到這個群組，之前說的話會留著。想回來要請群組裡的好友再加你。' : '你是最後一個人，整段聊天會一起刪掉。', action: '退出', onConfirm: () => run(() => cloud.leaveGroup(id), '已退出群組').then((ok) => ok && close(true)) })}>退出群組</button>
    </Page>
  )
}
const replyType = (type) => (MIRROR[type] ? type : 'THANKS')
/** 兩天內收到、還沒回過的可以直接回；同一種回覆只留最新的那一則有按鈕。 */
function canReply(x, items, f) {
  if (!x.got || x.got.type === 'THANKS' || Date.now() - x.at >= 2 * 86_400_000) return false
  const reply = replyType(x.got.type)
  return !cloud.sentToday(f.uid, reply) && !items.some((o) => o.at > x.at && (o.sent?.type === reply || (o.got && o.got.type !== 'THANKS' && replyType(o.got.type) === reply)))
}
function dayLabel(d) {
  const ago = epochDay(new Date()) - epochDay(d)
  return ago === 0 ? '今天' : ago === 1 ? '昨天' : `${d.getMonth() + 1}月${d.getDate()}日`
}
const clockTime = (d) => d.toLocaleTimeString('zh-TW', { hour: '2-digit', minute: '2-digit', hour12: false })

function Bubble({ x, chat, mascot, busy, onReply, read, sender }) {
  const [working, run] = useAction(explain)
  const { message, got, sent } = x
  const mine = !!sent || !!message?.mine
  const sticker = message && parseSticker(message.text)
  return (
    <div class={mine ? 'msg mine' : 'msg'}>
      {sender && <span class="sender"><MascotHead mascot={sender.mascot} size={26} />{sender.name}</span>}
      {sticker ? <img class="sticker" src={poseUrl(sticker.mascot, STICKERS[sticker.action][1])} width="112" height="112" alt={`貼圖：${sticker.label}`} />
        : <p class={message ? undefined : 'act'}>{!message && <MascotHead mascot={mine ? get('pet').mascot : mascot} size={34} />}<span>{message ? message.text : got ? interactionText(got) : sentText(sent)}</span></p>}
      {onReply && <button class="chip reply" disabled={busy} onClick={onReply}>{MIRROR[got.type] ?? '謝謝你'}</button>}
      <small>{mine && read && `${read} · `}{clockTime(x.at)}{message?.mine && <button disabled={working} onClick={() => run(() => cloud.deleteMessage(chat, message.id), '已收回')}>收回</button>}</small>
    </div>
  )
}

/** 下面的輸入列：平常只有打字和一兩個建議，笑臉打開才是全部互動和貼圖。群組（沒有 f）只有貼圖。 */
function Composer({ chat, f, busy, send, onError }) {
  const [text, setText] = useState('')
  const [panel, setPanel] = useState(null)
  const [sending, run] = useAction(explain)
  const day = epochDay()
  const hour = routineHour()
  const [typing, setTyping] = useState(false)
  const box = useRef(null)
  const say = (t) => run(() => cloud.sendMessage(chat, t)).then((ok) => { if (ok) onError(null); return ok })
  // 先清空輸入框，鍵盤留著可以接著打；沒送出去再把字放回來。
  const submit = (e) => {
    e.preventDefault()
    const t = text
    if (!t.trim() || sending) return
    setText('')
    box.current?.focus()
    say(t).then((ok) => { if (!ok) setText((now) => now || t) })
  }
  const groups = [...(f ? actionGroups(day, hour) : []), ['貼圖', null]]
  const types = groups.find(([name]) => name === panel)?.[1]
  const hints = !f ? [] : suggestions(f, day, hour).filter((t) => !cloud.sentToday(f.uid, t))
  const pet = get('pet').mascot
  return (
    <>
      {panel ? <div class="talk-panel">
        {f && <Segments label="種類" options={groups.map(([name]) => [name, name])} value={panel} onChange={setPanel} />}
        {types ? <Grid label={panel} selected={() => false} onPick={(t) => { send(f, t); if (t !== 'CHALLENGE') setPanel(null) }} options={types.map((t) => { const done = t !== 'CHALLENGE' && cloud.sentToday(f.uid, t); return [t, done ? '今天送過了' : labelOf(t), busy || done] })} />
          : <div class="stickers">{Object.entries(STICKERS).map(([k, [name, pose]]) => <button key={k} disabled={sending} aria-label={`傳貼圖：${name}`} onClick={() => { say(`〔貼圖:${k}:${pet}〕`); setPanel(null) }}><img src={poseUrl(pet, pose)} width="64" height="64" alt="" /></button>)}</div>}
      </div>
        : !text && !typing && hints.length > 0 && <div class="row2">{hints.map((t) => <button class="chip" key={t} disabled={busy} onClick={() => send(f, t)}>{labelOf(t)}</button>)}</div>}
      <form class="chat-box" onSubmit={submit}>
        <button type="button" class="icon-btn" aria-label={panel ? (f ? '收起互動和貼圖' : '收起貼圖') : f ? '互動和貼圖' : '貼圖'} aria-expanded={!!panel} onClick={() => setPanel(panel ? null : groups[0][0])}><Icon icon={panel ? 'caret_down' : 'smiley'} size={26} /></button>
        <input ref={box} enterkeyhint="send" aria-label="訊息" placeholder="說點什麼" maxLength={200} value={text} onFocus={() => { setPanel(null); setTyping(true) }} onBlur={() => setTyping(false)} onInput={(e) => setText(e.currentTarget.value)} />
        <button class="send" aria-label="送出" onMouseDown={(e) => e.preventDefault()} disabled={sending || !text.trim()}><Icon icon="paper_plane_right" size={22} /></button>
      </form>
    </>
  )
}

/** 還沒開通知時，在好友分頁問一次。 */
function PushCard() {
  const [busy, run] = useAction(explain)
  const [asked, setAsked] = useState(flag.get('pushAsked'))
  if (asked || cloud.pushOn()) return null
  const later = <button class="btn soft small" onClick={() => { flag.set('pushAsked', true); setAsked(true); notice('之後可以在好友設定裡打開') }}>先不要</button>
  // iPhone 要從主畫面打開才能收通知。
  if (isIos && !isInstalled) return <div class="card banner"><span><b>想收到訊息通知？</b><small>先把 FitBite 加到主畫面，再從那個圖示打開。</small></span><span class="row2">{later}<button class="btn small" onClick={() => open('install')}>看做法</button></span></div>
  if (!cloud.canPush) return null
  return <div class="card banner"><span><b>朋友傳訊息時通知你</b><small>有新訊息或互動，馬上跳通知。</small></span><span class="row2">{later}<button class="btn small" disabled={busy} onClick={() => run(() => cloud.turnOnPush(), '通知開好了')}>開啟通知</button></span></div>
}

/** 對方的資料和不常用的設定。 */
export function FriendDetailPage({ uid }) {
  const { state } = useCloud()
  const [, run] = useAction(explain)
  const day = epochDay()
  const f = state?.friends.find((x) => x.uid === uid)
  if (!f) return <Page title="好友"><p class="soft-text">{state?.ready ? '你們現在不是好友。' : '載入中…'}</p></Page>
  const mascot = cloud.mascotOf(f.mascot)
  const spark = cloud.spark(uid)
  const tile = (label, value) => <span><small>{label}</small><b>{value}</b></span>
  return (
    <Page title={f.name}>
      <div class="card hero-card friend-top"><MascotHead mascot={mascot} size={96} /><span><b>{MASCOTS[mascot]}{f.paused ? '' : ` Lv.${f.petLevel}`}</b><small>{summary(f, day)}</small></span></div>
      {!f.paused && <div class="card three">{tile('今天', f.lastLoggedDay === day ? '記錄了' : '還沒記')}{tile('連續', `${activeStreak(f, day)} 天`)}{tile('喝水', f.waterDoneDay === day ? '達標' : '還沒')}</div>}
      <div class="card list"><div class="row"><span class="badge"><Icon icon="flame_fill" /></span><span class="row-text"><b>{spark.shown ? `火花 ${spark.days} 天` : '還沒有火花'}</b><small>{spark.hint}</small></span></div></div>
      <button class="btn soft danger-text" onClick={() => open('confirm', { title: `和 ${f.name} 解除好友？`, text: '你們會看不到對方的狀態，聊天內容會永久刪除，你們互相發起的挑戰也會分開。之後可以用代碼重新加。', action: '解除好友', onConfirm: () => run(() => cloud.unfriend(uid), '已解除好友').then((ok) => ok && close(true)) })}>解除好友</button>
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

// ---- 挑戰 ----
const doneDays = (c, u) => new Set((c.progress?.[u] ?? []).filter((d) => d >= c.startDay && d < c.startDay + c.days))
/** 清單上的一列；點開才看每個人的進度。 */
function ChallengeRow({ c, day }) {
  const today = c.memberUids.filter((u) => doneDays(c, u).has(day)).length
  return <Row icon="trophy" title={CHALLENGES[c.type]?.[0] ?? '挑戰'} text={`第 ${Math.max(1, day - c.startDay + 1)} 天，共 ${c.days} 天 · 今天 ${today} / ${c.memberUids.length} 人完成`} onClick={() => open('challenges', { id: c.id })} />
}
/** 一個挑戰的進度；沒指定就列出已經結束的。 */
export function ChallengesPage({ id }) {
  const { state } = useCloud()
  const day = epochDay()
  const list = (state?.challenges ?? []).filter((c) => (id ? c.id === id : day >= c.startDay + c.days)).slice(0, 10)
  return (
    <Page title={id ? CHALLENGES[list[0]?.type]?.[0] ?? '挑戰' : '結束的挑戰'}>
      {list.map((c) => <Challenge key={c.id} {...{ c, day, uid: state.uid }} />)}
      {!list.length && <p class="soft-text">{state?.ready ? '這個挑戰已經不在了。' : '載入中…'}</p>}
    </Page>
  )
}
function Challenge({ c, day, uid }) {
  const [busy, run] = useAction(explain)
  const over = day >= c.startDay + c.days
  const done = (u) => doneDays(c, u)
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
  if (!account) return <Page title="我的好友設定"><p class="soft-text">{state?.ready ? '還沒登入。' : '載入中…'}</p></Page>
  const value = name ?? account.name
  const remove = () => {
    if (cloud.justConfirmed()) return run(() => cloud.deleteCloudData(), '已刪除好友帳號').then((ok) => ok && close())
    cloud.startConfirming()
    return startSignIn().catch(() => notice('沒有打開登入頁，請再按一次'))
  }
  return (
    <Page title="我的好友設定">
      {cloud.appOwnsStatus(account) && <p class="card soft-text">這個帳號也在用 Android App，好友看到的進度以 App 的紀錄為準，網頁版不會蓋掉它。</p>}
      <div class="card"><Field label="好友看到的名字" maxLength={20} value={value} onInput={setName} /><button class="btn" disabled={busy || !value.trim() || value.trim() === account.name} onClick={() => run(() => cloud.rename(value), '名字改好了').then((ok) => ok && setName(null))}>儲存</button></div>
      <div class="card"><Toggle title="暫停分享" text="好友只看得到你的名字和夥伴，挑戰也不會打勾" checked={!!account.paused} onChange={(v) => run(() => cloud.setPaused(v), v ? '已暫停分享' : '已恢復分享')} /></div>
      {cloud.canPush ? <div class="card"><Toggle title="訊息通知" text="好友傳訊息或跟你互動時，馬上通知你" checked={cloud.pushOn()} onChange={(v) => run(() => (v ? cloud.turnOnPush() : cloud.turnOffPush()), v ? '通知開好了' : '已關閉通知')} /></div>
        : isIos && !isInstalled && <button class="card soft-text" onClick={() => open('install')}>想收到訊息通知，要先把 FitBite 加到主畫面。點這裡看做法。</button>}
      <button class="btn soft" onClick={() => run(() => cloud.signOut(), '已登出').then((ok) => ok && close())}>登出</button>
      <button class="btn soft danger-text" disabled={busy} onClick={() => open('confirm', { title: '刪除好友帳號？', text: `好友、聊天、挑戰、代碼和登入帳號都會從雲端刪掉，不能復原。${cloud.appOwnsStatus(account) ? 'Android App 的好友也會一起消失。' : ''}這支手機裡的飲食紀錄會留著。${cloud.justConfirmed() ? '' : '為了確認是你本人，要先用同一個 Google 帳號登入一次。'}`, action: cloud.justConfirmed() ? '刪除' : '登入確認', onConfirm: remove })}>刪除好友帳號</button>
    </Page>
  )
}

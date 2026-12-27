// 好友功能的雲端存取，資料格式和 Android 版的 FriendsRepository、firebase/firestore.rules 一致。
// 規則有欄位白名單：要新增欄位時，先改規則並發布，否則寫入會被拒。
import { initializeApp } from 'firebase/app'
import { initializeAuth, indexedDBLocalPersistence, browserLocalPersistence, connectAuthEmulator, OAuthProvider, GoogleAuthProvider, onAuthStateChanged, reauthenticateWithCredential, signInWithCredential, signOut as authSignOut, deleteUser } from 'firebase/auth'
import {
  getFirestore, connectFirestoreEmulator, collection, doc, getDoc, getDocs, setDoc, updateDoc, deleteDoc, addDoc, onSnapshot,
  query, where, orderBy, limit, writeBatch, serverTimestamp, deleteField, arrayUnion, arrayRemove,
} from 'firebase/firestore'
import { FIREBASE, PUSH_URL } from './config.js'
import { epochDay, petLevel, streak, waterGoal, MAIN_MEALS, MASCOTS } from './domain.js'
import { get, set, flag } from './store.js'
import { sparkOf } from './spark.js'

const app = initializeApp(__EMULATOR__ ? { ...FIREBASE, apiKey: 'emulator' } : FIREBASE)
const auth = initializeAuth(app, { persistence: [indexedDBLocalPersistence, browserLocalPersistence] })
const db = getFirestore(app)
if (__EMULATOR__) {
  connectAuthEmulator(auth, 'http://127.0.0.1:9099', { disableWarnings: true })
  connectFirestoreEmulator(db, '127.0.0.1', 8080)
}

export class FriendError extends Error {}
const fail = (message) => { throw new FriendError(message) }
/** 給使用者看的錯誤說明。 */
export const explain = (e) => (e instanceof FriendError ? e.message
  : e?.code === 'permission-denied' ? '沒有權限，可能已經不是好友了'
    : /network|unavailable|offline/.test(e?.code ?? '') ? '網路好像不通，等一下再試' : '沒有成功，等一下再試')

const users = (uid) => doc(db, 'users', uid)
const me = () => auth.currentUser ?? fail('請先登入')
const pairId = (a, b) => (a < b ? `${a}_${b}` : `${b}_${a}`)

// ---- 畫面看的狀態 ----
const EMPTY = { ready: false, uid: null, account: null, friends: [], incoming: [], outgoing: [], inbox: [], challenges: [], groups: [], last: {}, error: null }
let state = EMPTY
const watchers = new Set()
const update = (patch) => { state = { ...state, ...patch }; watchers.forEach((f) => f(state)) }
export const snapshot = () => state
export function watch(f) { watchers.add(f); f(state); return () => watchers.delete(f) }

let stops = []
const friendStops = new Map()
const groupStops = new Map()
const stopAll = () => { [...stops, ...friendStops.values(), ...groupStops.values()].forEach((f) => f()); stops = []; friendStops.clear(); groupStops.clear() }

// ---- 看過哪些聊天，只記在這支手機 ----
const readKey = (uid) => `chatRead.${state.uid}.${uid}`
/** 和這位好友的最後一則留言還沒看過。沒開過聊天的，只把一天內的當成新的。 */
export const unreadChat = (uid) => {
  const m = state.last[uid]
  return !!m && !m.mine && m.at.getTime() > (flag.get(readKey(uid)) ?? Date.now() - 86_400_000)
}
export function markChatRead(uid) {
  const at = state.last[uid]?.at.getTime()
  if (!at || at <= (flag.get(readKey(uid)) ?? 0)) return
  flag.set(readKey(uid), at)
  update({})
}

onAuthStateChanged(auth, (user) => {
  stopAll()
  flag.set('signedIn', user ? true : null)
  state = EMPTY
  update({ ready: true, uid: user?.uid ?? null })
  if (user) { listen(user); refreshPush() }
})

function listen(user) {
  const uid = user.uid
  const onError = (e) => update({ error: explain(e) })
  const watchQuery = (q, f) => stops.push(onSnapshot(q, f, onError))
  stops.push(onSnapshot(users(uid), (s) => {
    const before = state.account
    update({ account: { name: user.displayName || '朋友', ...s.data({ serverTimestamps: 'estimate' }), uid }, error: null })
    if (!before) publishSoon()
  }, onError))

  let links = []
  const profiles = new Map()
  const refresh = () => update({
    friends: links.filter((l) => l.accepted).map((l) => ({ mascot: 'KAKA', petLevel: 1, ...profiles.get(l.uid), uid: l.uid, name: profiles.get(l.uid)?.name ?? l.name, linkId: l.id })),
    incoming: links.filter((l) => !l.accepted && l.incoming),
    outgoing: links.filter((l) => !l.accepted && !l.incoming),
  })
  watchQuery(query(collection(db, 'friendships'), where('members', 'array-contains', uid)), (s) => {
    links = s.docs.map((d) => {
      const f = d.data()
      const other = f.members.find((m) => m !== uid)
      return { id: d.id, uid: other, name: f.names?.[other] ?? '朋友', accepted: f.status === 'accepted', incoming: f.requester !== uid }
    })
    // 徽章看的是同時有過最多幾位好友。
    const count = links.filter((l) => l.accepted).length
    if (count !== get('social').now) set('social', (x) => ({ ...x, now: count, friends: Math.max(x.friends, count) }))
    const accepted = new Set(links.filter((l) => l.accepted).map((l) => l.uid))
    for (const [id, stop] of friendStops) if (!accepted.has(id)) { stop(); friendStops.delete(id); profiles.delete(id); const { [id]: gone, ...last } = state.last; update({ last }) }
    for (const id of accepted) {
      if (friendStops.has(id)) continue
      // 剛解除好友時會先收到「沒有權限」，等好友清單更新就會消失。
      const stopProfile = onSnapshot(users(id), (p) => { profiles.set(id, p.data()); refresh() }, () => { friendStops.delete(id) })
      // 清單上顯示最後一則留言。
      const stopLast = onSnapshot(query(messagesOf(id), orderBy('createdAt', 'desc'), limit(1)), (q) => { const last = q.docs.map((d) => readMessage(d, uid)); noteMessages(uid, id, last); update({ last: { ...state.last, [id]: last[0] } }) }, () => {})
      friendStops.set(id, () => { stopProfile(); stopLast() })
    }
    refresh()
  })
  watchQuery(query(collection(db, 'users', uid, 'inbox'), orderBy('createdAt', 'desc'), limit(30)), (s) => {
    const today = epochDay()
    const hour = new Date().getHours()
    for (const d of s.docs) { const m = d.data({ serverTimestamps: 'estimate' }); if (m.createdAt) noteSpark(uid, m.from, { got: [calendarDay(m.createdAt.toMillis())] }) }
    update({
      inbox: s.docs.map((d) => ({ id: d.id, ...d.data({ serverTimestamps: 'estimate' }) }))
        // 早安叫醒要到約好的早上 7 點才出現。
        .filter((m) => m.type !== 'MORNING' || m.wakeDay == null || m.wakeDay < today || (m.wakeDay === today && hour >= 7)),
    })
  })
  // 群組；剛建立、雲端還沒存好的先不列，留言才讀得到。
  stops.push(onSnapshot(query(collection(db, 'groups'), where('memberUids', 'array-contains', uid)), (s) => {
    const groups = s.docs.filter((d) => d.data().createdAt).map((d) => ({ id: groupChat(d.id), name: d.data().name, members: d.data().memberUids, names: d.data().names ?? {} }))
    const ids = new Set(groups.map((g) => g.id))
    for (const [id, stop] of groupStops) if (!ids.has(id)) { stop(); groupStops.delete(id); const { [id]: gone, ...last } = state.last; update({ last }) }
    for (const id of ids) {
      if (groupStops.has(id)) continue
      groupStops.set(id, onSnapshot(query(messagesOf(id), orderBy('createdAt', 'desc'), limit(1)), (q) => update({ last: { ...state.last, [id]: q.docs.map((d) => readMessage(d, uid))[0] } }), () => {}))
    }
    update({ groups })
  }, () => {}))
  let known = ''
  watchQuery(query(collection(db, 'challenges'), where('memberUids', 'array-contains', uid)), (s) => {
    const challenges = s.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => b.startDay - a.startDay)
    update({ challenges })
    const ids = challenges.map((c) => c.id).sort().join()
    if (ids !== known) { known = ids; publishSoon() }
  })
}

// ---- 帳號 ----
export async function signIn({ idToken, nonce }) {
  const credential = __EMULATOR__ && !nonce
    ? GoogleAuthProvider.credential(idToken)
    : new OAuthProvider('google.com').credential({ idToken, rawNonce: nonce })
  await auth.authStateReady()
  const confirming = flag.get('confirming')
  flag.set('confirming', null)
  if (confirming && confirming === auth.currentUser?.uid) {
    await reauthenticateWithCredential(auth.currentUser, credential).catch((e) => fail(e.code === 'auth/user-mismatch' ? '這不是原本的帳號，請選同一個 Google 帳號' : '沒有確認成功，請再試一次'))
    confirmedAt = Date.now()
    return true
  }
  await signInWithCredential(auth, credential)
  confirmedAt = Date.now()
  await ensureAccount()
  return false
}
// 登入太久時 Firebase 不讓刪登入帳號，所以刪除前要剛登入過。
let confirmedAt = 0
export const justConfirmed = () => Date.now() - confirmedAt < 4 * 60_000
/** 接下來的 Google 登入是為了確認身分，不是換帳號。 */
export const startConfirming = () => flag.set('confirming', me().uid)
export async function signOut() {
  await turnOffPush().catch(() => {})
  await authSignOut(auth)
}

// ---- 即時通知 ----
export const canPush = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
const pushOff = () => flag.get('pushOff') === true
export const pushOn = () => canPush && Notification.permission === 'granted' && !pushOff()
const pushDoc = () => {
  if (!flag.get('device')) flag.set('device', crypto.randomUUID())
  return doc(db, 'users', me().uid, 'push', flag.get('device'))
}
/** 拿這支手機的通知代碼，存到自己的雲端資料。 */
async function savePush() {
  if (__EMULATOR__) return setDoc(pushDoc(), { token: 'emulator', at: serverTimestamp() })
  const { getMessaging, getToken } = await import('firebase/messaging')
  const token = await getToken(getMessaging(app), { serviceWorkerRegistration: await navigator.serviceWorker.ready })
  await setDoc(pushDoc(), { token, at: serverTimestamp() })
}
/** 要從按鈕呼叫，iPhone 才會跳出詢問。 */
export async function turnOnPush() {
  if ((await Notification.requestPermission()) !== 'granted') fail('通知沒有打開，可以到手機的設定裡打開 FitBite 的通知')
  flag.set('pushOff', null)
  await savePush()
  update({})
}
export async function turnOffPush() {
  if (!pushOn()) return
  flag.set('pushOff', true)
  update({})
  await deleteDoc(pushDoc())
}
/** 代碼偶爾會換，打開時更新一次。 */
function refreshPush() { if (pushOn()) savePush().catch(() => {}) }

/** 請小程式通知對方。沒通知到不影響訊息，對方打開還是看得到。 */
async function ring(chat, id, inbox = false) {
  try {
    const token = await me().getIdToken()
    await fetch(PUSH_URL, { method: 'POST', mode: 'no-cors', keepalive: true, body: JSON.stringify({ token, chat, id, inbox }) })
  } catch { /* 網路斷了就算了 */ }
}

const CODE_CHARS = '23456789ABCDEFGHJKMNPQRSTUVWXYZ'
const newCode = () => {
  let code = ''
  while (code.length < 6) { const [b] = crypto.getRandomValues(new Uint8Array(1)); if (b < 248) code += CODE_CHARS[b % 31] }
  return code
}
const validCode = (text) => { const c = text.toUpperCase().replace(/[\s-]/g, ''); return c.length === 6 && [...c].every((x) => CODE_CHARS.includes(x)) ? c : null }
/** 從整段貼上的邀請訊息找出 6 碼代碼。 */
export const findCode = (text) =>
  validCode(text) ?? text.match(/[?&]add=([A-Za-z0-9]{6})/)?.[1]?.toUpperCase()
  ?? [...text.matchAll(/(?<![A-Za-z0-9])[A-Za-z0-9]{3}[ -]?[A-Za-z0-9]{3}(?![A-Za-z0-9])/g)].map((m) => validCode(m[0])).filter(Boolean).at(-1) ?? null

/** 第一次登入時建立公開資料與好友代碼。 */
async function ensureAccount() {
  const user = me()
  const data = (await getDoc(users(user.uid))).data() ?? {}
  const name = data.name ?? ((user.displayName || '朋友').slice(0, 20))
  if (data.friendCode) return name
  for (let i = 0; i < 5; i++) {
    const code = newCode()
    const ref = doc(db, 'friendCodes', code)
    if ((await getDoc(ref)).exists()) continue
    await setDoc(ref, { uid: user.uid, name })
    await setDoc(users(user.uid), { name, friendCode: code }, { merge: true })
    return name
  }
  return fail('好友代碼沒有產生成功，請再試一次')
}

export async function rename(text) {
  const name = text.trim().slice(0, 20) || fail('名字不能空白')
  const { uid } = me()
  await setDoc(users(uid), { name }, { merge: true })
  const code = state.account?.friendCode
  if (code) await setDoc(doc(db, 'friendCodes', code), { uid, name })
}

// ---- 同步好友看得到的狀態 ----
/**
 * 同一個 Google 帳號也在用 Android 版時，手機 App 的紀錄才是完整的，網頁版不去蓋掉它。
 * 網頁寫入時 updatedAt 與 webAt 會是同一個時間；updatedAt 比較新就表示是 App 寫的。
 */
export function appOwnsStatus(account) {
  const at = account?.updatedAt?.toMillis?.()
  if (!at || at <= (account.webAt?.toMillis?.() ?? 0)) return false
  return Date.now() - at < 7 * 86_400_000
}

let timer
export function publishSoon() { clearTimeout(timer); timer = setTimeout(() => publish().catch(() => {}), 1500) }

async function publish() {
  const { account, uid } = state
  const profile = get('profile')
  if (!uid || !account || !profile || appOwnsStatus(account)) return
  const today = epochDay()
  const diary = get('diary')
  const days = new Set(diary.map((e) => e.day))
  const waterDone = (get('water')[today] ?? 0) >= waterGoal(profile.weightKg)
  const questsDone = get('quests').includes(today)
  const { mascot } = get('pet')
  const status = account.paused ? { mascot } : {
    mascot,
    petLevel: petLevel(days.size).level,
    streak: streak(days, today),
    lastLoggedDay: days.size ? Math.max(...days) : deleteField(),
    ...(waterDone ? { waterDoneDay: today } : {}),
    ...(questsDone ? { questsDay: today } : {}),
  }
  const key = JSON.stringify([uid, account.paused, mascot, days.size, Math.max(0, ...days), waterDone, questsDone, today])
  if (flag.get('published') !== key) {
    await setDoc(users(uid), { ...status, updatedAt: serverTimestamp(), webAt: serverTimestamp() }, { merge: true })
    flag.set('published', key)
  }
  // 暫停分享時，挑戰也不打勾。
  if (state.uid === uid && !account.paused) await syncChallenges(uid, days, waterDone, new Set(diary.filter((e) => e.day === today).map((e) => e.meal)), today)
}

async function syncChallenges(uid, loggedDays, waterDone, meals, today) {
  for (const c of state.challenges) {
    if (today < c.startDay || today >= c.startDay + c.days) continue
    const mine = new Set(c.progress?.[uid] ?? [])
    const done = c.type === 'LOG' ? [...loggedDays].filter((d) => d >= c.startDay && d < c.startDay + c.days)
      : (c.type === 'WATER' && waterDone) || (c.type === 'MEALS' && MAIN_MEALS.every((m) => meals.has(m))) || (c.type === 'BREAKFAST' && meals.has('BREAKFAST')) ? [today] : []
    const added = done.filter((d) => !mine.has(d))
    if (added.length) await updateDoc(doc(db, 'challenges', c.id), { [`progress.${uid}`]: arrayUnion(...added) })
  }
}

const SHARED = ['streak', 'lastLoggedDay', 'waterDoneDay', 'petLevel', 'mood', 'moodDay', 'meals', 'mealsDay', 'answer', 'answerDay', 'weekGoal', 'weekGoalDay', 'questsDay', 'badge', 'badgeDay', 'birthday']
/** 暫停分享：清掉好友看得到的進度，只留名稱與夥伴。生日先收在手機裡，恢復時放回去。 */
export async function setPaused(paused) {
  const { uid } = me()
  const birthday = state.account?.birthday
  if (paused && birthday) flag.set(`birthday.${uid}`, birthday)
  const kept = flag.get(`birthday.${uid}`)
  await setDoc(users(uid), paused
    ? { paused: true, ...Object.fromEntries(SHARED.map((k) => [k, deleteField()])) }
    : { paused: false, ...(kept ? { birthday: kept } : {}) }, { merge: true })
  if (!paused) flag.set(`birthday.${uid}`, null)
  flag.set('published', null)
  publishSoon()
}

// ---- 好友 ----
export async function addFriend(text) {
  const { uid } = me()
  const code = findCode(text) ?? fail('代碼是 6 碼英數字，再確認一下')
  const target = (await getDoc(doc(db, 'friendCodes', code))).data() ?? fail('找不到這個代碼')
  if (target.uid === uid) fail('這是你自己的代碼')
  const link = [...state.friends, ...state.incoming, ...state.outgoing].find((l) => l.uid === target.uid)
  if (link) fail(state.friends.includes(link) ? '你們已經是好友了' : state.incoming.includes(link) ? `${target.name} 已經邀請你了，按「接受」就好` : '已經送過邀請了，等對方接受')
  const name = await ensureAccount()
  await setDoc(doc(db, 'friendships', pairId(uid, target.uid)), {
    members: [uid, target.uid].sort(), requester: uid, status: 'pending', names: { [uid]: name, [target.uid]: target.name }, createdAt: serverTimestamp(),
  })
  return target.name
}
export const accept = (id) => updateDoc(doc(db, 'friendships', id), { status: 'accepted', since: serverTimestamp() })
/** 婉拒、取消邀請。 */
export const removeLink = (id) => deleteDoc(doc(db, 'friendships', id))

const BATCH = 500
/** 解除好友：共同的挑戰和整段聊天一起處理掉。中途失敗可以再按一次。 */
export async function unfriend(friendUid) {
  const { uid } = me()
  const shared = await getDocs(query(collection(db, 'challenges'), where('memberUids', 'array-contains', uid)))
  for (const c of shared.docs) {
    const { owner, memberUids } = c.data()
    if (!memberUids.includes(friendUid)) continue
    if (owner === friendUid) await leaveChallenge(c.id)
    else if (owner === uid) await (memberUids.length > 2 ? dropMember(c.id, friendUid) : deleteDoc(c.ref))
  }
  await dropChat(doc(db, 'friendships', pairId(uid, friendUid)), uid)
}
/** 刪掉整段聊天（好友關係或只剩自己的群組）。別人的留言只能和它在同一批刪掉；一批放不下時，先刪自己的。 */
async function dropChat(ref, uid) {
  let messages = (await getDocs(query(collection(ref, 'messages'), orderBy('createdAt', 'desc')))).docs
  const reads = (await getDocs(collection(ref, 'reads'))).docs
  const room = BATCH - 1 - reads.length
  if (messages.length > room) {
    const mine = messages.filter((m) => m.data().from === uid)
    for (let i = 0; i < mine.length; i += BATCH) {
      const part = writeBatch(db)
      mine.slice(i, i + BATCH).forEach((m) => part.delete(m.ref))
      await part.commit()
    }
    messages = messages.filter((m) => m.data().from !== uid).slice(0, room)
  }
  const batch = writeBatch(db)
  ;[...messages, ...reads].forEach((m) => batch.delete(m.ref))
  batch.delete(ref)
  await batch.commit()
}

// ---- 火花：記下和每位好友哪幾天你傳過、哪幾天對方傳過 ----
const sparkKey = (uid) => `spark.${uid}`
const calendarDay = (at) => epochDay(new Date(at))
function noteSpark(uid, friendUid, { sent = [], got = [] }) {
  const log = flag.get(sparkKey(uid)) ?? {}
  const old = log[friendUid] ?? { sent: [], got: [] }
  const add = (known, days) => [...new Set([...known, ...days])].sort((a, b) => a - b).slice(-1000)
  const next = { sent: add(old.sent, sent), got: add(old.got, got) }
  if (next.sent.length !== old.sent.length || next.got.length !== old.got.length) flag.set(sparkKey(uid), { ...log, [friendUid]: next })
}
const noteMessages = (uid, friendUid, list) => noteSpark(uid, friendUid, { sent: list.filter((m) => m.mine).map((m) => calendarDay(m.at)), got: list.filter((m) => !m.mine).map((m) => calendarDay(m.at)) })
export function spark(friendUid) {
  const { sent, got } = flag.get(sparkKey(state.uid))?.[friendUid] ?? { sent: [], got: [] }
  return sparkOf(sent, got, calendarDay(Date.now()))
}

const HISTORY_MS = 14 * 86_400_000
const historyKey = (uid) => `sentHistory.${uid}`
/** 兩週內從這支手機送出的互動，和收到的一起排在聊天裡。 */
export const sentHistory = () => flag.get(historyKey(state.uid)) ?? []
const sentKey = (uid) => `sent.${uid}`
/** 每種互動對同一個人一天限送一次。 */
export const sentToday = (friendUid, type) => flag.get(sentKey(state.uid))?.[`${friendUid}/${type}`] === epochDay()
export async function send(friendUid, type, extra = {}) {
  const { uid } = me()
  if (sentToday(friendUid, type)) fail('今天已經送過了，明天再來')
  const fromName = state.account?.name ?? (await ensureAccount())
  const { id } = await addDoc(collection(db, 'users', friendUid, 'inbox'), {
    from: uid, fromName, fromMascot: get('pet').mascot, type, createdAt: serverTimestamp(), read: false, ...extra,
  })
  ring(friendUid, id, true)
  const today = epochDay()
  const log = Object.entries(flag.get(sentKey(uid)) ?? {}).filter(([, d]) => d === today)
  flag.set(sentKey(uid), { ...Object.fromEntries(log), [`${friendUid}/${type}`]: today })
  flag.set(historyKey(uid), [...sentHistory().filter((s) => s.at > Date.now() - HISTORY_MS).slice(-99), { to: friendUid, type, at: Date.now(), ...extra }])
  noteSpark(uid, friendUid, { sent: [calendarDay(Date.now())] })
  set('social', (x) => ({ ...x, sent: x.sent + 1, sentDay: today }))
  update({})
}
/** 把符合條件的互動標成看過。 */
export async function markInboxRead(which = () => true) {
  const { uid } = me()
  const unread = state.inbox.filter((m) => !m.read && which(m))
  if (!unread.length) return
  const batch = writeBatch(db)
  unread.forEach((m) => batch.update(doc(db, 'users', uid, 'inbox', m.id), { read: true }))
  await batch.commit()
}

// ---- 聊天 ----
// 聊天的代號：好友是對方的 uid，群組是「g:」加群組 id。
const groupChat = (id) => `g:${id}`
const isGroup = (chat) => chat.startsWith('g:')
const chatDoc = (chat) => (isGroup(chat) ? doc(db, 'groups', chat.slice(2)) : doc(db, 'friendships', pairId(me().uid, chat)))
const messagesOf = (chat) => collection(chatDoc(chat), 'messages')
const readMessage = (d, uid) => {
  const m = d.data({ serverTimestamps: 'estimate' })
  return { id: d.id, from: m.from, mine: m.from === uid, text: m.text, at: m.createdAt?.toDate() ?? new Date() }
}
export function watchMessages(chat, f, onError) {
  const { uid } = me()
  const q = query(messagesOf(chat), orderBy('createdAt', 'desc'), limit(50))
  return onSnapshot(q, (s) => { const list = s.docs.map((d) => readMessage(d, uid)).reverse(); if (!isGroup(chat)) noteMessages(uid, chat, list); f(list) }, (e) => onError(explain(e)))
}
export async function sendMessage(chat, text) {
  const { uid } = me()
  const clean = text.trim().slice(0, 200)
  if (!clean) return
  const { id } = await addDoc(messagesOf(chat), { from: uid, text: clean, createdAt: serverTimestamp() })
  ring(chat, id)
}
export const deleteMessage = (chat, id) => deleteDoc(doc(messagesOf(chat), id))

// ---- 已讀：每個人在聊天底下記自己最後看到什麼時候 ----
/** 其他人看到什麼時候：{ uid: 毫秒 }。 */
export function watchReads(chat, f) {
  const { uid } = me()
  return onSnapshot(collection(chatDoc(chat), 'reads'), (s) => f(Object.fromEntries(s.docs.filter((d) => d.id !== uid).map((d) => [d.id, d.data().at?.toMillis() ?? 0]))), () => {})
}
/** 告訴對方我看到 [at] 這則了；同一則只記一次。暫停分享時不記。 */
export async function markSeen(chat, at) {
  const { uid } = me()
  const key = `seen.${uid}.${chat}`
  if (!at || at <= (flag.get(key) ?? 0) || state.account?.paused) return
  flag.set(key, at)
  await setDoc(doc(chatDoc(chat), 'reads', uid), { at: serverTimestamp() }).catch(() => flag.set(key, null))
}

// ---- 群組 ----
export const GROUP_MAX = 10
export async function createGroup(name, friends) {
  const { uid } = me()
  if (!friends.length) fail('至少選一位好友')
  const mine = state.account?.name ?? (await ensureAccount())
  const ref = await addDoc(collection(db, 'groups'), {
    name: name.trim().slice(0, 20) || [mine, ...friends.map((f) => f.name)].join('、').slice(0, 20),
    memberUids: [uid, ...friends.map((f) => f.uid)], names: { [uid]: mine, ...Object.fromEntries(friends.map((f) => [f.uid, f.name])) }, createdAt: serverTimestamp(),
  })
  return groupChat(ref.id)
}
export const renameGroup = (chat, name) => updateDoc(chatDoc(chat), { name: name.trim().slice(0, 20) || fail('名稱不能空白') })
export const addToGroup = (chat, friend) => updateDoc(chatDoc(chat), { memberUids: arrayUnion(friend.uid), [`names.${friend.uid}`]: friend.name })
/** 退出群組；最後一個人離開時整段聊天一起刪掉。 */
export async function leaveGroup(chat) {
  const { uid } = me()
  const ref = chatDoc(chat)
  const data = (await getDoc(ref)).data()
  if (data.memberUids.length === 1) return dropChat(ref, uid)
  await deleteDoc(doc(ref, 'reads', uid))
  await updateDoc(ref, { memberUids: arrayRemove(uid), [`names.${uid}`]: deleteField() })
}

// ---- 挑戰 ----
export async function createChallenge(type, days, friends) {
  const { uid } = me()
  if (!friends.length) fail('至少選一位好友')
  const name = state.account?.name ?? (await ensureAccount())
  const uids = [uid, ...friends.map((f) => f.uid)]
  await addDoc(collection(db, 'challenges'), {
    type, startDay: epochDay(), days, owner: uid, memberUids: uids,
    names: { [uid]: name, ...Object.fromEntries(friends.map((f) => [f.uid, f.name])) },
    progress: Object.fromEntries(uids.map((u) => [u, []])), note: '', createdAt: serverTimestamp(),
  })
}
export const deleteChallenge = (id) => deleteDoc(doc(db, 'challenges', id))
const dropMember = (id, uid) => updateDoc(doc(db, 'challenges', id), { memberUids: arrayRemove(uid), [`names.${uid}`]: deleteField(), [`progress.${uid}`]: deleteField() })
/** 退出別人發起的挑戰，名稱和進度一起移除。 */
export const leaveChallenge = (id) => dropMember(id, me().uid)

/** 刪除雲端上所有屬於我的好友資料和登入帳號。中途失敗可以再按一次。 */
export async function deleteCloudData() {
  const user = me()
  const { uid } = user
  if (!justConfirmed()) fail('請先重新登入一次，再刪除')
  clearTimeout(timer)
  // 先停止同步，刪到一半才不會又寫回去。
  stopAll()
  try {
    const links = await getDocs(query(collection(db, 'friendships'), where('members', 'array-contains', uid)))
    for (const f of links.docs) await (f.data().status === 'accepted' ? dropChat(f.ref, uid) : deleteDoc(f.ref))
    const challenges = await getDocs(query(collection(db, 'challenges'), where('memberUids', 'array-contains', uid)))
    for (const c of challenges.docs) await (c.data().owner === uid ? deleteDoc(c.ref) : leaveChallenge(c.id))
    for (const g of (await getDocs(query(collection(db, 'groups'), where('memberUids', 'array-contains', uid)))).docs) {
      for (const m of (await getDocs(query(collection(g.ref, 'messages'), where('from', '==', uid)))).docs) await deleteDoc(m.ref)
      await leaveGroup(groupChat(g.id))
    }
    for (const m of (await getDocs(collection(db, 'users', uid, 'inbox'))).docs) await deleteDoc(m.ref)
    for (const d of (await getDocs(collection(db, 'users', uid, 'push'))).docs) await deleteDoc(d.ref)
    const code = (await getDoc(users(uid))).data()?.friendCode
    if (code) await deleteDoc(doc(db, 'friendCodes', code))
    await deleteDoc(users(uid))
    flag.set('published', null)
    await deleteUser(user)
  } catch (e) {
    if (auth.currentUser) listen(user)
    throw e
  }
}

export const mascotOf = (key) => (Object.hasOwn(MASCOTS, key) ? key : 'KAKA')

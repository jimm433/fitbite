/**
 * FitBite 即時通知（Google Apps Script，免費）。
 *
 * 傳訊息的人送出後呼叫這裡，只說「哪段聊天的哪一則」。這裡自己去雲端確認那一則真的是他傳的，
 * 再通知對方的手機。App 收到後自己去讀內容；網頁版直接顯示這裡給的名字和文字。
 */
const PROJECT = 'fitbiteapp-234a4'
const DOCS = `projects/${PROJECT}/databases/(default)/documents`
const STORE = 'https://firestore.googleapis.com/v1/'
const FCM = `https://fcm.googleapis.com/v1/projects/${PROJECT}/messages:send`
const ID = /^[A-Za-z0-9_-]{1,128}$/
const FRESH_MS = 5 * 60 * 1000

function doPost(e) {
  let sent = 0
  try { sent = notify(JSON.parse(e.postData.contents)) } catch (err) { console.error(String(err && err.stack || err)) }
  return ContentService.createTextOutput(JSON.stringify({ sent })).setMimeType(ContentService.MimeType.JSON)
}

/** token：登入憑證；chat：好友的 uid 或「g:群組」；id：留言或互動的代號；inbox：是不是互動。 */
function notify({ token, chat, id, inbox }) {
  const me = uidOf(token)
  const group = chat.startsWith('g:') ? chat.slice(2) : null
  if (!me || !ID.test(group || chat) || !ID.test(id) || (inbox && group)) return 0
  const cache = CacheService.getScriptCache()
  const key = `${chat}/${id}`
  if (cache.get(key)) return 0

  // 用對方自己的憑證讀這段聊天：憑證是假的，或他不在這段聊天裡，雲端就會拒絕。
  const room = group ? `${DOCS}/groups/${group}` : `${DOCS}/friendships/${me < chat ? `${me}_${chat}` : `${chat}_${me}`}`
  const talk = read(room, token)
  if (!talk || (!group && talk.status !== 'accepted')) return 0
  const item = read(inbox ? `${DOCS}/users/${chat}/inbox/${id}` : `${room}/messages/${id}`)
  if (!item || item.from !== me || Date.now() - Date.parse(item.createdAt) > FRESH_MS) return 0
  // 預約明天早上的叫醒，由 App 到時候再通知。
  if (item.type === 'MORNING') return 0
  cache.put(key, '1', 600)

  const data = { chat: group ? chat : me, who: (talk.names || {})[me] || item.fromName || '朋友', id }
  if (group) data.group = talk.name || '群組'
  if (inbox) data.type = item.type
  else data.text = item.text
  const people = group ? talk.memberUids.filter((u) => u !== me) : [chat]
  return push(people.flatMap(devices), data)
}

/** 憑證裡的 uid。這裡只看格式和期限；真假由上面的雲端讀取決定。 */
function uidOf(token) {
  const part = String(token).split('.')[1]
  const claims = JSON.parse(Utilities.newBlob(Utilities.base64DecodeWebSafe(part)).getDataAsString())
  return claims.aud === PROJECT && claims.exp * 1000 > Date.now() && ID.test(claims.sub) ? claims.sub : null
}

/** 讀一份文件；沒有給憑證時用擁有者的權限。讀不到回 null。 */
function read(name, token) {
  const r = UrlFetchApp.fetch(STORE + name, auth(token))
  return r.getResponseCode() === 200 ? plain(JSON.parse(r.getContentText()).fields) : null
}
function devices(uid) {
  const r = UrlFetchApp.fetch(`${STORE}${DOCS}/users/${uid}/push?pageSize=10`, auth())
  if (r.getResponseCode() !== 200) return []
  return (JSON.parse(r.getContentText()).documents || []).map((d) => ({ name: d.name, token: plain(d.fields).token }))
}
const auth = (token) => ({ headers: { Authorization: `Bearer ${token || ScriptApp.getOAuthToken()}` }, muteHttpExceptions: true })

function push(targets, data) {
  if (!targets.length) return 0
  const answers = UrlFetchApp.fetchAll(targets.map(({ token }) => ({
    ...auth(),
    url: FCM,
    method: 'post',
    contentType: 'application/json',
    payload: JSON.stringify({
      message: {
        token,
        data,
        android: { priority: 'HIGH', ttl: '86400s' },
        webpush: { headers: { Urgency: 'high', TTL: '86400' } },
      },
    }),
  })))
  let sent = 0
  answers.forEach((r, i) => {
    const code = r.getResponseCode()
    if (code === 200) sent++
    // App 移除了或網頁關掉通知：這個裝置不用再送。
    else if (code === 404) UrlFetchApp.fetch(STORE + targets[i].name, { ...auth(), method: 'delete' })
    else console.error(`FCM ${code} ${r.getContentText().slice(0, 300)}`)
  })
  return sent
}

/** Firestore REST 的欄位格式轉成一般物件。 */
function plain(fields) {
  const value = (v) => {
    if (v.mapValue) return plain(v.mapValue.fields)
    if (v.arrayValue) return (v.arrayValue.values || []).map(value)
    return Object.values(v)[0]
  }
  return Object.fromEntries(Object.entries(fields || {}).map(([k, v]) => [k, value(v)]))
}

/** 在編輯器按「執行」用：第一次會跳出授權畫面，也確認權限真的能用。 */
function check() {
  // 授權時若漏勾項目，這裡會再跳一次要求補勾。
  ScriptApp.requireAllScopes(ScriptApp.AuthMode.FULL)
  const store = UrlFetchApp.fetch(`${STORE}${DOCS}/friendships?pageSize=1`, auth()).getResponseCode()
  const fcm = UrlFetchApp.fetch(FCM, { ...auth(), method: 'post', contentType: 'application/json', payload: JSON.stringify({ validate_only: true, message: { topic: 'check', data: { a: '1' } } }) })
  console.log(`Firestore ${store}，FCM ${fcm.getResponseCode()} ${fcm.getResponseCode() === 200 ? '' : fcm.getContentText().slice(0, 300)}`)
}

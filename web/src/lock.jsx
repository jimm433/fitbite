// App 鎖：打開時、或離開超過一分鐘再回來，要輸入密碼或用 Face ID。
// 這是擋住順手打開的人，資料本身沒有加密。設定不進備份。
import { useEffect, useRef, useState } from 'preact/hooks'
import { clearPhotos } from './photos.js'
import { eraseAll, flag } from './store.js'
import { close, Field, notice, Sheet, Toggle } from './ui.jsx'

const GRACE = 60_000
const TRIES = 5
const WAIT = 30_000
const LEFT = 'fitbite.leftAt'
const isPin = (s) => /^\d{4}$/.test(s)

const encode = (bytes) => btoa(String.fromCharCode(...new Uint8Array(bytes)))
const decode = (text) => Uint8Array.from(atob(text), (c) => c.charCodeAt(0))
const random = (n) => crypto.getRandomValues(new Uint8Array(n))
async function digest(pin, salt) {
  const key = await crypto.subtle.importKey('raw', new TextEncoder().encode(pin), 'PBKDF2', false, ['deriveBits'])
  return encode(await crypto.subtle.deriveBits({ name: 'PBKDF2', hash: 'SHA-256', salt: decode(salt), iterations: 200_000 }, key, 256))
}
export const lockOn = () => !!flag.get('lock')
const checkPin = async (pin) => { const l = flag.get('lock'); return (await digest(pin, l.salt)) === l.hash }

// ---- Face ID / Touch ID：用系統的通行密鑰確認是本人，不經過任何伺服器 ----
const canFace = async () => { try { return await PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable() } catch { return false } }
async function addFace() {
  const c = await navigator.credentials.create({ publicKey: {
    challenge: random(32), rp: { name: 'FitBite' }, user: { id: random(16), name: 'FitBite App 鎖', displayName: 'FitBite App 鎖' },
    pubKeyCredParams: [{ type: 'public-key', alg: -7 }, { type: 'public-key', alg: -257 }],
    authenticatorSelection: { authenticatorAttachment: 'platform', userVerification: 'required' },
  } })
  flag.set('lock', { ...flag.get('lock'), face: encode(c.rawId) })
}
async function checkFace() {
  const id = flag.get('lock').face
  const c = await navigator.credentials.get({ publicKey: { challenge: random(32), userVerification: 'required', allowCredentials: [{ type: 'public-key', id: decode(id), transports: ['internal'] }] } })
  return !!c && encode(c.rawId) === id
}

/** 重新整理或登入跳轉回來，一分鐘內不用再解鎖一次。 */
const away = () => { const left = Number(sessionStorage.getItem(LEFT)); return !left || Date.now() - left > GRACE }
/** 回傳 [鎖住了嗎, 要不要先蓋住畫面, 解鎖]。 */
export function useLock() {
  const [locked, setLocked] = useState(() => lockOn() && away())
  const [covered, setCovered] = useState(false)
  const now = useRef(locked)
  now.current = locked
  useEffect(() => {
    const onChange = () => {
      if (document.hidden) {
        // 切換 App 的畫面裡不要露出內容。
        setCovered(lockOn())
        if (!now.current) sessionStorage.setItem(LEFT, Date.now())
      } else {
        setCovered(false)
        if (lockOn() && away()) setLocked(true)
      }
    }
    document.addEventListener('visibilitychange', onChange)
    return () => document.removeEventListener('visibilitychange', onChange)
  }, [])
  return [locked, covered, () => { sessionStorage.removeItem(LEFT); setLocked(false) }]
}

const Pin = ({ label, value, onInput, error, ...rest }) => <Field label={label} type="password" inputMode="numeric" autocomplete="off" maxLength={4} value={value} onInput={(v) => onInput(v.replace(/\D/g, ''))} error={error} {...rest} />

export function LockScreen({ onUnlock }) {
  const { face } = flag.get('lock') ?? {}
  const [pin, setPin] = useState('')
  const [error, setError] = useState(null)
  const [forgot, setForgot] = useState(false)
  const [busy, setBusy] = useState(false)
  const enter = async (v) => {
    setPin(v)
    setError(null)
    if (!isPin(v) || busy) return
    const { count = 0, until = 0 } = flag.get('lockTries') ?? {}
    const left = Math.ceil((until - Date.now()) / 1000)
    if (left > 0) { setPin(''); setError(`錯太多次了，請等 ${left} 秒再試`); return }
    setBusy(true)
    const ok = await checkPin(v)
    setBusy(false)
    if (ok) { flag.set('lockTries', null); onUnlock(); return }
    const wrong = count + 1
    flag.set('lockTries', wrong >= TRIES ? { count: 0, until: Date.now() + WAIT } : { count: wrong })
    setPin('')
    setError(wrong >= TRIES ? '錯太多次了，請等 30 秒再試' : '密碼不對，再試一次')
  }
  const useFace = async () => {
    setError(null)
    try { if (await checkFace()) onUnlock() } catch { setError('沒有成功，請再試一次或輸入密碼') }
  }
  const reset = async () => {
    setBusy(true)
    try {
      // 連好友帳號一起登出，撿到手機的人才看不到聊天。
      if (flag.get('signedIn')) await (await import('./cloud.js')).signOut()
      await clearPhotos()
      eraseAll()
      onUnlock()
    } catch { setBusy(false); setError('沒有清除成功，請再試一次') }
  }
  return (
    <main class="onboard lock">
      <h1>FitBite 已上鎖</h1>
      {forgot ? <>
        <p>密碼沒辦法找回來。只能清除這支手機上的紀錄重新開始：飲食、體重、照片和夥伴都會刪掉，不能復原。好友帳號會登出，之後可以再登入。</p>
        {error && <p class="warn" role="alert">{error}</p>}
        <button class="btn soft" disabled={busy} onClick={() => setForgot(false)}>返回</button>
        <button class="btn danger" disabled={busy} onClick={reset}>清除紀錄並解鎖</button>
      </> : <>
        <Pin label="4 位數密碼" value={pin} onInput={enter} error={error} />
        {face && <button class="btn" onClick={useFace}>用 Face ID 或指紋解鎖</button>}
        <button class="btn soft" onClick={() => { setError(null); setForgot(true) }}>忘記密碼</button>
      </>}
    </main>
  )
}

export function LockSheet() {
  const [pin, setPin] = useState('')
  const [again, setAgain] = useState('')
  const [face, setFace] = useState(false)
  const [offer, setOffer] = useState(false)
  const [busy, setBusy] = useState(false)
  useEffect(() => { canFace().then(setOffer) }, [])
  const same = pin === again
  const save = async () => {
    setBusy(true)
    try {
      const salt = encode(random(16))
      const hash = await digest(pin, salt)
      flag.set('lock', { salt, hash })
    } catch { setBusy(false); notice('沒有設定成功，請再試一次'); return }
    let message = 'App 鎖打開了'
    if (face) { try { await addFace() } catch { message = 'App 鎖打開了，但 Face ID 沒有設定成功，先用密碼解鎖' } }
    close()
    notice(message)
  }
  return (
    <Sheet title="打開 App 鎖" footer={<button class="btn" disabled={busy || !isPin(pin) || !same} onClick={save}>打開 App 鎖</button>}>
      <Pin label="設一個 4 位數密碼" value={pin} onInput={setPin} />
      <Pin label="再輸入一次" value={again} onInput={setAgain} error={isPin(again) && !same ? '兩次不一樣' : null} />
      {offer && <Toggle title="也可以用 Face ID 或指紋" text="手機會問要不要儲存通行密鑰，按繼續就好" checked={face} onChange={setFace} />}
      <p class="soft-text">打開 FitBite、或離開超過一分鐘再回來時要解鎖。密碼只存在這支手機，忘記的話只能清除紀錄重來，建議先備份。</p>
    </Sheet>
  )
}

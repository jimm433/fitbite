// Google 登入：整頁跳去 Google 再跳回來。iPhone 主畫面 App 不能可靠地用彈出視窗，所以不用 Firebase 內建的方式。
import { GOOGLE_CLIENT_ID } from './config.js'
import { flag } from './store.js'

const random = () => [...crypto.getRandomValues(new Uint8Array(24))].map((b) => b.toString(16).padStart(2, '0')).join('')
const sha256 = async (text) =>
  [...new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(text)))].map((b) => b.toString(16).padStart(2, '0')).join('')

const pageUrl = () => location.origin + location.pathname.replace(/index\.html$/, '')

export async function startSignIn() {
  const nonce = random()
  const state = random()
  flag.set('signin', { nonce, state, at: Date.now() })
  const params = new URLSearchParams({
    client_id: GOOGLE_CLIENT_ID,
    redirect_uri: pageUrl(),
    response_type: 'id_token',
    scope: 'openid email profile',
    nonce: await sha256(nonce),
    state,
    prompt: 'select_account',
  })
  location.assign(`https://accounts.google.com/o/oauth2/v2/auth?${params}`)
}

/** 從 Google 回來時，取出登入結果並立刻把它從網址拿掉。不是登入回來就回 null。 */
export function takeSignInResult() {
  const params = new URLSearchParams(location.hash.slice(1))
  if (!params.has('state') || !(params.has('id_token') || params.has('error'))) return null
  history.replaceState(null, '', location.pathname)
  const started = flag.get('signin')
  flag.set('signin', null)
  if (!started || started.state !== params.get('state') || Date.now() - started.at > 15 * 60_000) return { error: '登入逾時了，請再按一次登入' }
  if (params.has('error')) return { error: params.get('error') === 'access_denied' ? '你取消了登入' : 'Google 登入沒有成功，請再試一次' }
  return { idToken: params.get('id_token'), nonce: started.nonce }
}

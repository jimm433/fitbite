import { get, set, useStore } from './store.js'
import { close, copyText, open, Page } from './ui.jsx'
import { SITE } from './config.js'

const ua = navigator.userAgent
export const isIos = /iPhone|iPad|iPod/.test(ua) || (/Macintosh/.test(ua) && navigator.maxTouchPoints > 1)
export const isInstalled = navigator.standalone === true || matchMedia('(display-mode: standalone)').matches
/** LINE、IG、FB 裡面打開的網頁：不能加到主畫面，Google 也不給登入。 */
export const isInAppBrowser = /\bLine\/|FBAN|FBAV|Instagram|Threads/i.test(ua)

export function InstallSteps() {
  if (isInAppBrowser) {
    return (
      <>
        <p>你現在是在 LINE、IG 或 FB 裡面打開的，要先換到 Safari。</p>
        <ol class="steps"><li>複製下面的網址</li><li>打開 Safari，貼到網址列</li></ol>
        <button class="btn" onClick={() => copyText(SITE)}>複製網址</button>
      </>
    )
  }
  return isIos ? (
    <ol class="steps">
      <li>用 Safari 打開這個網頁</li>
      <li>按「分享」<ShareIcon />（畫面上沒看到的話，先按「⋯」）</li>
      <li>往下滑，按「加入主畫面」，再按「新增」</li>
      <li>回到桌面，從 FitBite 圖示打開</li>
    </ol>
  ) : <p>在瀏覽器的選單裡按「安裝」或「加到主畫面」。</p>
}
const ShareIcon = () => <svg class="share" viewBox="0 0 24 24" width="20" height="20" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 15V3m-4 4 4-4 4 4M7 10H5v11h14V10h-2" /></svg>

export function InstallBanner() {
  useStore()
  if (isInstalled || get('settings').installSeen) return null
  return (
    <div class="card banner"><span><b>加到主畫面再開始用</b><small>主畫面版和瀏覽器的紀錄是分開的，之後不會自動搬過去。</small></span>
      <span class="row2"><button class="btn soft small" onClick={() => set('settings', (s) => ({ ...s, installSeen: true }))}>不用了</button><button class="btn small" onClick={() => open('install')}>看做法</button></span></div>
  )
}
export const InstallPage = () => (
  <Page title="加到主畫面" footer={<button class="btn" onClick={() => close()}>知道了</button>}>
    <InstallSteps />
    <p class="soft-text">加到主畫面後會像一般 App 一樣全螢幕打開，紀錄也比較不會被 Safari 清掉。瀏覽器裡的紀錄不會自動搬過去，已經記了一些的話，可以用「我的 → 設定」的備份搬。</p>
  </Page>
)

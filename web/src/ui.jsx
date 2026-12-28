import { useEffect, useRef, useState } from 'preact/hooks'
import { get } from './store.js'

const ICONS = __ICONS__
export const Icon = ({ icon, size = 22 }) =>
  <svg viewBox="0 0 256 256" width={size} height={size} fill="currentColor" aria-hidden="true"><path d={ICONS[icon]} /></svg>

// ---- 主題：四種，用色在建置時讀 Android 版的 Color.kt ----
export const THEMES = __THEMES__
export const STYLES = [['BENTO', '黑白黃便當'], ['LUNCHBOX', '彩色便當'], ['PLAIN', '留白'], ['ONSEN', '卡卡湯屋']]
const night = matchMedia('(prefers-color-scheme: dark)')
/** 現在的主題：style、深淺色與首頁版面。 */
export function useTheme() {
  const { theme, style: saved } = get('settings')
  const [system, setSystem] = useState(night.matches)
  useEffect(() => { const f = () => setSystem(night.matches); night.addEventListener('change', f); return () => night.removeEventListener('change', f) }, [])
  const style = Object.hasOwn(THEMES, saved) ? saved : 'BENTO'
  const dark = theme === 'dark' || (theme === 'auto' && system)
  return { style, theme, dark, layout: THEMES[style].light.layout }
}

export const fmt = (n) => Math.round(n).toLocaleString('en-US')

// ---- 分頁與視窗：用瀏覽紀錄記住，iPhone 往右滑就能返回 ----
let nav = { tab: 'today', stack: [] }
const navWatchers = new Set()
const setNav = (next) => { nav = next; navWatchers.forEach((f) => f(nav)) }
export function useNav() {
  const [value, setValue] = useState(nav)
  useEffect(() => { navWatchers.add(setValue); return () => navWatchers.delete(setValue) }, [])
  return value
}
let skipPop = 0
/** 每個視窗一個號碼，換成同一種視窗時（例如下一關）才會重新開始。 */
let views = 0
export function open(name, props = {}) {
  notify(null) // 舊的提示不要蓋住新的視窗
  setNav({ ...nav, stack: [...nav.stack, { name, props, id: views++ }] })
  history.pushState({ depth: nav.stack.length }, '')
}
/** 換掉最上面的視窗，例如從搜尋結果到份量。 */
export const swap = (name, props = {}) => setNav({ ...nav, stack: [...nav.stack.slice(0, -1), { name, props, id: views++ }] })
export function close(all = false) {
  const count = all ? nav.stack.length : Math.min(1, nav.stack.length)
  if (!count) return
  setNav({ ...nav, stack: nav.stack.slice(0, nav.stack.length - count) })
  skipPop++
  history.go(-count)
}
export function goTab(tab) { close(true); setNav({ tab, stack: [] }); scrollTo(0, 0) }
addEventListener('popstate', (e) => {
  if (skipPop) { skipPop--; return }
  setNav({ ...nav, stack: nav.stack.slice(0, e.state?.depth ?? 0) })
})

// ---- 小提示 ----
let pending = null
let notify = (n) => { pending = n } // 畫面還沒準備好時先留著
/** 下方的小提示；給 [undo] 就會有「復原」。 */
export const notice = (text, undo) => notify({ text, undo, id: Math.random() })
export function NoticeHost() {
  const [n, setN] = useState(null)
  useEffect(() => { notify = setN; if (pending) { setN(pending); pending = null } }, [])
  useEffect(() => {
    if (!n) return
    const t = setTimeout(() => setN(null), n.undo ? 6000 : 3500)
    return () => clearTimeout(t)
  }, [n])
  return <div class="notice-host" role="status">{n && (
    <div class="notice">
      <span>{n.text}</span>
      {n.undo && <button onClick={() => { n.undo(); setN(null) }}>復原</button>}
    </div>
  )}</div>
}
/** 執行一個可能失敗的動作；進行中會回報 busy，失敗用小提示說明。 */
export function useAction(explain = (e) => e.message || '沒有成功，等一下再試') {
  const [busy, setBusy] = useState(false)
  const run = async (action, done) => {
    if (busy) return
    setBusy(true)
    try { const r = await action(); if (done) notice(typeof done === 'function' ? done(r) : done); return true } catch (e) { notice(explain(e)); return false } finally { setBusy(false) }
  }
  return [busy, run]
}

// ---- 共用元件 ----
/** [fit]：鍵盤打開時縮到鍵盤上面，標題才不會被推出畫面（iPhone 只縮看得到的範圍，不縮網頁）。 */
export function Page({ title, children, footer, head, end, fit }) {
  const ref = useRef()
  useEffect(() => { ref.current.focus() }, [])
  useEffect(() => {
    const view = window.visualViewport
    if (!fit || !view) return
    const page = ref.current
    const resize = () => {
      const keyboard = view.scale < 1.05 && innerHeight - view.height > 120
      page.classList.toggle('typing', keyboard)
      page.style.top = keyboard ? `${view.offsetTop}px` : ''
      page.style.height = keyboard ? `${view.height}px` : ''
    }
    resize()
    view.addEventListener('resize', resize)
    view.addEventListener('scroll', resize)
    return () => { view.removeEventListener('resize', resize); view.removeEventListener('scroll', resize) }
  }, [fit])
  return (
    <section class="page" role="dialog" aria-modal="true" aria-label={title} tabIndex={-1} ref={ref}>
      <header class="page-head"><button class="icon-btn" aria-label="返回" onClick={() => close()}><Icon icon="arrow_left" /></button>{head ?? <h1>{title}</h1>}{end}</header>
      <div class="page-body">{children}</div>
      {footer && <footer class="page-foot">{footer}</footer>}
    </section>
  )
}
export function Sheet({ title, children, footer }) {
  const ref = useRef()
  useEffect(() => {
    const before = document.activeElement
    ref.current.focus()
    const onKey = (e) => e.key === 'Escape' && close()
    addEventListener('keydown', onKey)
    return () => { removeEventListener('keydown', onKey); before?.focus?.() }
  }, [])
  return (
    <div class="scrim" onClick={(e) => e.target === e.currentTarget && close()}>
      <section class="sheet" role="dialog" aria-modal="true" aria-label={title} tabIndex={-1} ref={ref}>
        <header><h2>{title}</h2><button class="icon-btn" aria-label="關閉" onClick={() => close()}><span class="x" /></button></header>
        <div class="sheet-body">{children}</div>
        {footer && <footer>{footer}</footer>}
      </section>
    </div>
  )
}
export function ConfirmSheet({ title, text, action, onConfirm }) {
  return (
    <Sheet title={title} footer={<div class="row2"><button class="btn soft" onClick={() => close()}>取消</button><button class="btn danger" onClick={() => { close(); onConfirm() }}>{action}</button></div>}>
      <p class="soft-text">{text}</p>
    </Sheet>
  )
}
export const Segments = ({ options, value, onChange, disabled, label }) => (
  <div class="segments" role="group" aria-label={label} style={{ gridTemplateColumns: `repeat(${options.length}, 1fr)` }}>
    {options.map(([key, text]) => <button key={key} aria-pressed={key === value} disabled={disabled} onClick={() => onChange(key)}>{text}</button>)}
  </div>
)
/** 一樣寬的選項格子。 */
export const Grid = ({ options, selected, onPick, cols = 3, label }) => (
  <div class="grid" role="group" aria-label={label} style={{ gridTemplateColumns: `repeat(${cols}, 1fr)` }}>
    {options.map(([key, text, disabled]) => <button key={key} class="pill" aria-pressed={selected(key)} disabled={disabled} onClick={() => onPick(key)}>{text}</button>)}
  </div>
)
export const Field = ({ label, unit, value, onInput, error, ...rest }) => (
  <label class={error ? 'field error' : 'field'}>
    <span>{label}</span>
    <span class="box"><input value={value} onInput={(e) => onInput(e.currentTarget.value)} {...rest} />{unit && <em>{unit}</em>}</span>
    {error && <small>{error}</small>}
  </label>
)
export const Toggle = ({ title, text, checked, onChange }) => (
  <label class="toggle"><span><b>{title}</b>{text && <small>{text}</small>}</span><input type="checkbox" role="switch" checked={checked} onChange={(e) => onChange(e.currentTarget.checked)} /></label>
)
export const Row = ({ icon, title, text, onClick, end }) => (
  <button class="row" onClick={onClick}>
    {icon && <span class="badge"><Icon icon={icon} /></span>}
    <span class="row-text"><b>{title}</b>{text && <small>{text}</small>}</span>
    {end ?? <Icon icon="caret_right" size={18} />}
  </button>
)
export const Bar = ({ value }) => <div class="bar"><i style={{ width: `${Math.min(100, Math.max(0, value * 100))}%` }} /></div>
/** 讀數字輸入；空白或超出範圍是 null。 */
export const number = (text, min, max) => { const n = Number(String(text).trim()); return String(text).trim() !== '' && n >= min && n <= max ? n : null }
export async function copyText(text) {
  try { await navigator.clipboard.writeText(text); notice('複製好了') } catch { notice('沒有複製成功，請長按文字自己複製') }
}

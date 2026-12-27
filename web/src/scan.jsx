// 掃條碼：用相機對準，或自己輸入數字。畫面只在手機上辨識，不會上傳。
import { useEffect, useRef, useState } from 'preact/hooks'
import { barcodeId, isProductCode, lookup } from './barcode.js'
import { get, set } from './store.js'
import { Field, notice, Page, swap } from './ui.jsx'

const EVERY = 150
const PROBLEMS = {
  NotAllowedError: '沒有相機權限。可以在 Safari 網址列旁的選單允許相機，或直接輸入條碼數字。',
  NotFoundError: '這台裝置沒有相機，請輸入條碼數字。',
}

export function ScanPage({ meal, day }) {
  const video = useRef()
  const busy = useRef(false)
  const [problem, setProblem] = useState(null)
  const [looking, setLooking] = useState(false)
  const [text, setText] = useState('')
  const alive = useRef(true)
  useEffect(() => () => { alive.current = false }, [])

  const find = async (code) => {
    if (busy.current) return
    busy.current = true
    setLooking(true)
    try {
      let food = get('foods').find((f) => f.id === barcodeId(code))
      if (!food) {
        food = await lookup(code)
        if (!alive.current) return
        if (food) set('foods', (l) => [food, ...l.filter((f) => f.id !== food.id)])
      }
      if (food) swap('portion', { food, meal, day })
      else { swap('food', { meal, day, code }); notice('資料庫裡還沒有這個商品。照包裝填一次，下次掃就認得') }
    } catch {
      if (!alive.current) return
      notice('連不上食品資料庫，等一下再掃一次')
      setTimeout(() => { busy.current = false }, 3000) // 還對著同一個條碼時，不要馬上又查。
      setLooking(false)
    }
  }

  useEffect(() => {
    let run = 0
    let stream = null
    const stop = () => { run++; stream?.getTracks().forEach((t) => t.stop()); stream = null }
    const start = async () => {
      const mine = ++run
      try {
        const [decoder, media] = await Promise.all([
          import('./decoder.js').then(async (d) => { await d.ready(); return d }),
          navigator.mediaDevices.getUserMedia({ audio: false, video: { facingMode: 'environment', width: { ideal: 1280 }, height: { ideal: 720 } } })
            .then((m) => { if (mine === run) stream = m; else m.getTracks().forEach((t) => t.stop()); return m }),
        ])
        if (mine !== run) return
        video.current.srcObject = media
        await video.current.play()
        setProblem(null)
        const ctx = document.createElement('canvas').getContext('2d', { willReadFrequently: true })
        let last = null
        while (mine === run) {
          const { videoWidth: w, videoHeight: h } = video.current
          if (w && !busy.current) {
            // 只看畫面中間，和框框差不多大。
            const [cw, ch] = [Math.round(w * 0.9), Math.round(h * 0.6)]
            Object.assign(ctx.canvas, { width: cw, height: ch })
            ctx.drawImage(video.current, (w - cw) / 2, (h - ch) / 2, cw, ch, 0, 0, cw, ch)
            const code = await decoder.decode(ctx.getImageData(0, 0, cw, ch))
            if (mine !== run) return
            // 連續兩次一樣才算，避免認錯。
            if (code && code === last && isProductCode(code)) { last = null; find(code) } else last = code
          }
          await new Promise((r) => setTimeout(r, EVERY))
        }
      } catch (e) {
        if (mine !== run) return
        stop()
        setProblem(PROBLEMS[e?.name] ?? '相機打不開，請輸入條碼數字。')
      }
    }
    // 切到別的 App 就關掉相機，回來再打開。
    const onVisible = () => (document.hidden ? stop() : start())
    document.addEventListener('visibilitychange', onVisible)
    start()
    return () => { document.removeEventListener('visibilitychange', onVisible); stop() }
  }, [])

  const code = text.replace(/\s/g, '')
  return (
    <Page title="掃條碼">
      {problem ? <p class="card">{problem}</p> : <div class="scan"><video ref={video} muted playsInline aria-label="相機畫面" /><i /></div>}
      <p class="soft-text center" role="status">{looking ? '查詢中…' : problem ? '' : '把包裝上的條碼對準框框'}</p>
      <form class="card" onSubmit={(e) => { e.preventDefault(); if (isProductCode(code)) find(code) }}>
        <Field label="或輸入條碼下面的數字" inputMode="numeric" autocomplete="off" maxLength={16} value={text} onInput={setText} error={/\D/.test(code) || code.length > 13 || ([8, 12, 13].includes(code.length) && !isProductCode(code)) ? '數字不太對，請再看一次' : null} />
        <button class="btn soft" disabled={looking || !isProductCode(code)}>查詢</button>
      </form>
      <p class="soft-text small">相機畫面只在這支手機上辨識，不會上傳。商品資料來自 Open Food Facts（ODbL），由世界各地的人一起填寫，只會送出條碼數字。</p>
    </Page>
  )
}

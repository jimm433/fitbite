// 飲食與體重報告（PDF）。文字先畫在畫布上再放進 PDF，中文不必另外帶字型，也不用套件。
import { amount, dailyTarget, dayToDate, MEALS, totals } from './domain.js'
import { METRICS } from './metrics.js'
import { report } from './plan.js'

const [W, H, M] = [595, 842, 48]
const SCALE = 2
const INK = '#1b1c1e'
const SOFT = '#666a70'

/** 每頁一張 JPEG，組成 PDF。 */
export function imagesToPdf(pages) {
  const chunks = []
  const offsets = []
  let size = 0
  const push = (x) => { const b = typeof x === 'string' ? new TextEncoder().encode(x) : x; chunks.push(b); size += b.length }
  const object = (n, ...parts) => { offsets[n] = size; push(`${n} 0 obj\n`); parts.forEach(push); push('\nendobj\n') }
  push('%PDF-1.4\n')
  object(1, '<< /Type /Catalog /Pages 2 0 R >>')
  object(2, `<< /Type /Pages /Count ${pages.length} /Kids [${pages.map((_, i) => `${3 + i * 3} 0 R`).join(' ')}] >>`)
  pages.forEach(({ jpeg, width, height }, i) => {
    const n = 3 + i * 3
    const draw = `q ${W} 0 0 ${H} 0 0 cm /I Do Q`
    object(n, `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 ${W} ${H}] /Resources << /XObject << /I ${n + 1} 0 R >> >> /Contents ${n + 2} 0 R >>`)
    object(n + 1, `<< /Type /XObject /Subtype /Image /Width ${width} /Height ${height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.length} >>\nstream\n`, jpeg, '\nendstream')
    object(n + 2, `<< /Length ${draw.length} >>\nstream\n${draw}\nendstream`)
  })
  const start = size
  push(`xref\n0 ${offsets.length}\n0000000000 65535 f \n${offsets.slice(1).map((o) => `${String(o).padStart(10, '0')} 00000 n \n`).join('')}trailer\n<< /Size ${offsets.length} /Root 1 0 R >>\nstartxref\n${start}\n%%EOF\n`)
  return new Blob(chunks, { type: 'application/pdf' })
}

/** 沒有紀錄時回傳 null。 */
export async function buildReport({ diary, weights, metrics = {}, water, profile, waterGoal, today, span }) {
  const target = dailyTarget(profile)
  const r = report(diary, { today, span, target, water, waterGoal })
  if (!r) return null
  const from = today - span + 1
  const date = (d) => dayToDate(d).toLocaleDateString('zh-TW')
  const pages = []
  let ctx, y
  const finish = async () => {
    if (!ctx) return
    ctx.fillStyle = SOFT; ctx.font = '9px sans-serif'; ctx.fillText(String(pages.length + 1), W / 2, H - 20)
    const blob = await new Promise((done) => ctx.canvas.toBlob(done, 'image/jpeg', 0.88))
    pages.push({ jpeg: new Uint8Array(await blob.arrayBuffer()), width: W * SCALE, height: H * SCALE })
  }
  const page = async () => {
    await finish()
    ctx = Object.assign(document.createElement('canvas'), { width: W * SCALE, height: H * SCALE }).getContext('2d')
    ctx.scale(SCALE, SCALE); ctx.fillStyle = '#fff'; ctx.fillRect(0, 0, W, H); y = M
  }
  const need = async (h) => { if (y + h > H - M) await page() }
  const text = async (s, size, color = INK, { bold, indent = 0 } = {}) => {
    const font = `${bold ? '600 ' : ''}${size}px -apple-system, "PingFang TC", "Noto Sans TC", sans-serif`
    let rest = [...s]
    while (rest.length) {
      await need(size * 1.6)
      ctx.font = font; ctx.fillStyle = color
      let n = rest.length
      while (n > 1 && ctx.measureText(rest.slice(0, n).join('')).width > W - M * 2 - indent) n--
      y += size * 1.2; ctx.fillText(rest.slice(0, n).join(''), M + indent, y); y += size * 0.4
      rest = rest.slice(n)
    }
  }
  const heading = async (s) => { await need(60); y += 14; await text(s, 14, INK, { bold: true }); y += 4 }

  await page()
  await text('FitBite 飲食與體重報告', 20, INK, { bold: true })
  await text(`${date(from)} ～ ${date(today)}（${span} 天）`, 11, SOFT)
  await heading('重點')
  await text(`有記錄 ${r.days.filter((d) => d.logged).length} 天，平均每天 ${r.average} 大卡（目標約 ${target.kcal} 大卡）`, 11)
  await text(`平均每天：${r.macros.map((m) => `${m.label} ${amount(m.average, m.partial)} g`).join('、')}${r.missing ? '（有些食物沒有這幾項資料，實際會更多）' : ''}`, 11)
  await text(`落在目標範圍 ${r.inRange} 天，吃得偏少 ${r.tooLow} 天`, 11)
  if (r.water) await text(`有記喝水的日子平均 ${r.water.average} ml，達標 ${r.water.goalDays} 天`, 11)
  const kgs = Object.entries(weights).map(([d, kg]) => [+d, kg]).filter(([d]) => d >= from && d <= today).sort(([a], [b]) => a - b)
  if (kgs.length > 1) { const diff = kgs.at(-1)[1] - kgs[0][1]; await text(`體重 ${kgs[0][1].toFixed(1)} kg → ${kgs.at(-1)[1].toFixed(1)} kg（${diff > 0 ? '+' : ''}${diff.toFixed(1)} kg）`, 11) }
  for (const [k, { label, unit }] of Object.entries(METRICS)) {
    const list = Object.entries(metrics[k] ?? {}).filter(([d]) => +d >= from && +d <= today).sort(([a], [b]) => a - b)
    if (list.length) await text(`${label} ${list[0][1]} → ${list.at(-1)[1]} ${unit}`, 11)
  }

  await heading('每日熱量')
  if (span > 31) await text('每根是 7 天的平均', 9, SOFT)
  await need(130)
  const top = Math.max(target.kcal * 1.2, ...r.bars.map((b) => b.kcal))
  const step = (W - M * 2) / r.bars.length
  r.bars.forEach((b, i) => { const h = (b.kcal / top) * 110; ctx.fillStyle = r.over(b) ? '#9a9da3' : INK; ctx.fillRect(M + i * step + 1, y + 110 - h, step - 2, h) })
  const line = y + 110 - (target.kcal / top) * 110
  ctx.strokeStyle = SOFT; ctx.setLineDash([4, 3]); ctx.beginPath(); ctx.moveTo(M, line); ctx.lineTo(W - M, line); ctx.stroke(); ctx.setLineDash([])
  y += 116
  await text(`虛線是目標 ${target.kcal} 大卡`, 9, SOFT)
  if (kgs.length > 1) {
    await heading('體重變化')
    await need(100)
    const values = kgs.map(([, v]) => v)
    const [lo, hi] = [Math.min(...values) - 0.3, Math.max(...values) + 0.3]
    ctx.strokeStyle = INK; ctx.lineWidth = 1.5; ctx.beginPath()
    kgs.forEach(([d, v], i) => ctx[i ? 'lineTo' : 'moveTo'](M + 36 + ((d - kgs[0][0]) / (kgs.at(-1)[0] - kgs[0][0])) * (W - M * 2 - 40), y + 80 - ((v - lo) / (hi - lo)) * 76))
    ctx.stroke(); ctx.lineWidth = 1
    ctx.font = '9px sans-serif'; ctx.fillStyle = SOFT; ctx.fillText(hi.toFixed(1), M, y + 8); ctx.fillText(lo.toFixed(1), M, y + 80)
    y += 90
  }
  await heading('每天吃了什麼')
  for (let d = today; d >= from; d--) {
    const list = diary.filter((e) => e.day === d)
    if (!list.length) continue
    await need(44)
    await text(`${date(d)}　${totals(list).kcal} 大卡`, 11, INK, { bold: true })
    for (const [meal, label] of Object.entries(MEALS)) {
      const eaten = list.filter((e) => e.meal === meal)
      if (eaten.length) await text(`${label}：${eaten.map((e) => `${e.name} ${Math.round(e.kcal)}`).join('、')}`, 10, SOFT, { indent: 10 })
    }
    y += 4
  }
  y += 10
  await text('熱量與營養素為估算值，僅供參考，不能取代醫療或營養專業建議。', 9, SOFT)
  await finish()
  return imagesToPdf(pages)
}

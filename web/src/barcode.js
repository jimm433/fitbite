// 用條碼查包裝食品的營養標示。規則和 Android 版的 BarcodeFood、BarcodeLookup 一致。
// 資料來自 Open Food Facts（公開的食品資料庫），只送出條碼本身。

/** 商品條碼（EAN-8、UPC-A、EAN-13），而且最後一碼的檢查碼要對。 */
export function isProductCode(code) {
  if (!/^(\d{8}|\d{12}|\d{13})$/.test(code)) return false
  const sum = [...code].reverse().reduce((s, c, i) => s + +c * (i % 2 ? 3 : 1), 0)
  return sum % 10 === 0
}
/** 同一個條碼只會存一筆。 */
export const barcodeId = (code) => `B${code}`

const num = (v) => (v == null || v === '' || !Number.isFinite(+v) ? null : +v)
const positive = (v) => (num(v) != null && +v >= 0 ? +v : null)
export function parseServing(text) {
  const m = /(\d+(?:\.\d+)?)\s*(g|公克|克|ml|毫升)/i.exec(text ?? '')
  return m ? +m[1] : null
}
/** 資料庫的商品轉成 App 的食物（每 100 g）；沒有合理的熱量就是 null。 */
export function toFood(code, p) {
  const n = p?.nutriments ?? {}
  const kj = positive(n['energy-kj_100g']) ?? positive(n.energy_100g)
  const kcal = positive(n['energy-kcal_100g']) ?? (kj == null ? null : kj / 4.184)
  if (kcal == null || kcal > 900) return null
  const sodium = positive(n.sodium_100g)
  const serving = num(p.serving_quantity) ?? parseServing(p.serving_size)
  const ok = serving > 0 && serving <= 2000
  const name = [p['product_name_zh-TW'], p.product_name_zh, p.product_name].find((s) => typeof s === 'string' && s.trim())
  return {
    id: barcodeId(code), name: (name?.trim() ?? `包裝食品 ${code}`).slice(0, 80), alias: String(p.brands ?? '').split(',')[0].trim(), category: '包裝食品', source: 'USER',
    kcal, protein: positive(n.proteins_100g), carb: positive(n.carbohydrates_100g), fat: positive(n.fat_100g), sugar: positive(n.sugars_100g), fiber: positive(n.fiber_100g),
    sodium: sodium == null ? null : sodium * 1000, serving: ok ? serving : null, unit: ok ? '份' : null,
  }
}

const FIELDS = 'product_name,product_name_zh,product_name_zh-TW,brands,serving_size,serving_quantity,nutriments'
/** 找到回傳食物，資料庫沒有回傳 null，連不上就丟出錯誤。 */
export async function lookup(code) {
  const r = await fetch(`https://world.openfoodfacts.org/api/v2/product/${code}.json?fields=${FIELDS}`, { referrerPolicy: 'no-referrer', credentials: 'omit', signal: AbortSignal.timeout?.(8000) })
  if (r.status === 404) return null
  if (!r.ok) throw new Error(r.status)
  const body = await r.json()
  return body.status === 1 ? toFood(code, body.product) : null
}

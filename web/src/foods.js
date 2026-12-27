import { useEffect, useState } from 'preact/hooks'
import { get, useStore } from './store.js'

const row = (source) => ([id, name, alias, en, category, kcal, protein, carb, fat, sugar, fiber, sodium, serving, unit, tags]) =>
  ({ id, name, alias, en, category, kcal, protein, carb, fat, sugar, fiber, sodium, serving, unit, tags, source })

let builtIn = []
let loading = null
function loadFoods() {
  return (loading ??= fetch(__FOOD_FILE__).then((r) => {
    if (!r.ok) throw new Error(r.status)
    return r.json()
  }).then(([tfda, common, brand]) => { builtIn = [...common.map(row('COMMON')), ...brand.map(row('BRAND')), ...tfda.map(row('TFDA'))] })
    .catch((e) => { loading = null; throw e }))
}
/** 內建食物加上自訂食物。還沒讀好時 ready 是 false。 */
export function useFoods() {
  useStore()
  const [status, setStatus] = useState(builtIn.length ? 'ready' : 'loading')
  const load = () => loadFoods().then(() => setStatus('ready'), () => setStatus('failed'))
  useEffect(() => { load() }, [])
  return { foods: [...get('foods'), ...builtIn], ready: status === 'ready', failed: status === 'failed', retry: load }
}
/** 吃過的食物 id，最近的在前。 */
export const eatenIds = () => [...new Set(get('diary').filter((e) => e.foodId).sort((a, b) => b.at - a.at).map((e) => e.foodId))]

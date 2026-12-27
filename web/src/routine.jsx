// 作息與旅行：夜班的換日時間、旅行模式。
import { useState } from 'preact/hooks'
import { currentTrip, dayToDate, endTrip, epochDay, startTrip } from './domain.js'
import { get, set, useStore } from './store.js'
import { notice, Page, Segments } from './ui.jsx'

const HOURS = [[0, '半夜 12 點'], [4, '凌晨 4 點']]
const NIGHT = [[12, '中午 12 點'], [14, '下午 2 點'], [16, '下午 4 點']]
export const tripEnd = (trip) => dayToDate(trip[1]).toLocaleDateString('zh-TW', { month: 'numeric', day: 'numeric' })

export function RoutinePage() {
  useStore()
  const [days, setDays] = useState(5)
  const routine = get('routine')
  const trip = currentTrip()
  const setTrips = (trips, message) => { set('routine', { ...routine, trips }); notice(message, () => set('routine', routine)) }
  return (
    <Page title="作息與旅行">
      <div class="card">
        <h2 class="label">我的一天從幾點開始</h2>
        {[HOURS, NIGHT].map((options) => <Segments key={options} label="我的一天從幾點開始" options={options} value={routine.startHour} onChange={(startHour) => set('routine', { ...routine, startHour })} />)}
        <p class="soft-text">{routine.startHour === 0 ? '一般作息。常常過了 12 點才吃宵夜，可以選凌晨 4 點；上夜班就選你大約起床的時間。'
          : routine.startHour === 4 ? '凌晨 4 點前吃的東西，都算在前一天。' : '夜班作息：起床後第一餐當早餐，隔天早上下班前吃的都算同一天。'}</p>
      </div>
      <div class="card">
        <h2 class="label">旅行模式</h2>
        {trip ? <>
          <b>旅行中，到 {tripEnd(trip)} 為止</b>
          <p class="soft-text">這段時間熱量目標先改成維持體重，沒記錄也不會中斷連續天數。時間跟著手機的當地時間走。</p>
          <button class="btn soft" onClick={() => setTrips(endTrip(routine.trips, epochDay()), '歡迎回來')}>提早結束旅行</button>
        </> : <>
          <Segments label="旅行幾天" options={[3, 5, 7, 14].map((n) => [n, `${n} 天`])} value={days} onChange={setDays} />
          <p class="soft-text">出去玩就好好玩：熱量目標先改成維持體重，沒記錄也不會中斷連續天數。天數到了會自動恢復。</p>
          <button class="btn" onClick={() => setTrips(startTrip(routine.trips, epochDay(), days), '旅途愉快')}>從今天開始</button>
        </>}
      </div>
    </Page>
  )
}

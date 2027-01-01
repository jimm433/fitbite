import { render } from 'preact'
import { useEffect, useLayoutEffect, useState } from 'preact/hooks'
import { defaultMeal, epochDay, routineHour } from './domain.js'
import { BudgetSheet, Diary } from './diary.jsx'
import { AccountPage, AddFriendPage, ChallengeSheet, ChallengesPage, cloudReady, FriendDetailPage, FriendPage, Friends, GroupDetailPage, GroupPage, loadCloud, NewGroupPage, RecommendSheet, SnackSheet, unreadCount } from './friends.jsx'
import { InstallPage } from './install.jsx'
import { LockScreen, LockSheet, useLock } from './lock.jsx'
import { PhotoSheet, PhotosPage } from './photos.jsx'
import { BadgesPage, PdfSheet, DietPage, GoalPage, Me, Onboarding, PetPage, SettingsPage, WardrobeSheet, WeightPage } from './me.jsx'
import { ArenaPage, BattlePage, CoatSheet, EggPage, MailPage, ShopPage, StagesPage, TeamPage } from './battle.jsx'
import { FastingAskPage, FastingPage, FastingResultPage } from './fasting.jsx'
import { RoutinePage } from './routine.jsx'
import { ScanPage } from './scan.jsx'
import { EntrySheet, FoodSheet, MyFoodsPage, PortionSheet, QuickSheet, RecordPage } from './record.jsx'
import { takeSignInResult } from './signin.js'
import { flag, get, subscribe, useStore } from './store.js'
import { Today } from './today.jsx'
import { ExpirySheet, PlannerPage, RecipeSheet, SlotSheet } from './plan.jsx'
import { DrinkSheet, EatOutSheet, SaveTemplateSheet, TemplatesSheet } from './ways.jsx'
import { ConfirmSheet, goTab, Icon, notice, NoticeHost, open, THEMES, useNav, useTheme } from './ui.jsx'

const VIEWS = {
  record: RecordPage, portion: PortionSheet, quick: QuickSheet, food: FoodSheet, entry: EntrySheet, myfoods: MyFoodsPage,
  scan: ScanPage, routine: RoutinePage, fasting: FastingPage, fastingAsk: FastingAskPage, fastingResult: FastingResultPage, lock: LockSheet,
  photos: PhotosPage, photo: PhotoSheet, pdf: PdfSheet, budget: BudgetSheet, badges: BadgesPage, battle: BattlePage, shop: ShopPage, arena: ArenaPage, stages: StagesPage, team: TeamPage, egg: EggPage, coat: CoatSheet, mail: MailPage, planner: PlannerPage, slot: SlotSheet, recipe: RecipeSheet, expiry: ExpirySheet, drink: DrinkSheet, eatout: EatOutSheet, templates: TemplatesSheet, saveTemplate: SaveTemplateSheet,
  goal: GoalPage, diet: DietPage, weight: WeightPage, pet: PetPage, wardrobe: WardrobeSheet, settings: SettingsPage, install: InstallPage,
  friend: FriendPage, group: GroupPage, groupdetail: GroupDetailPage, newgroup: NewGroupPage, frienddetail: FriendDetailPage, addfriend: AddFriendPage, challenges: ChallengesPage, snack: SnackSheet, recommend: RecommendSheet, challenge: ChallengeSheet, account: AccountPage,
  confirm: ConfirmSheet,
}
const TABS = [['today', '今天', 'house'], ['diary', '日記', 'notebook'], null, ['friends', '好友', 'users'], ['me', '我的', 'user']]

/** 現在的日子和鐘點；跨日或從背景回來時更新。 */
function useNow() {
  const read = () => ({ day: epochDay(), hour: routineHour() })
  const [now, setNow] = useState(read)
  useEffect(() => {
    const check = () => setNow((old) => { const n = read(); return n.day === old.day && n.hour === old.hour ? old : n })
    const t = setInterval(check, 30_000)
    document.addEventListener('visibilitychange', check)
    const stop = subscribe(check) // 改了作息設定
    return () => { stop(); clearInterval(t); document.removeEventListener('visibilitychange', check) }
  }, [])
  return now
}
function useUnread() {
  const [n, setN] = useState(0)
  useEffect(() => {
    if (!cloudReady) return
    let stop = () => {}
    const start = () => loadCloud().then((c) => { stop(); stop = c.watch((s) => setN(unreadCount(s))) }, () => {})
    // 登入過才在背景載入雲端程式，沒用好友功能的人不必下載。
    if (flag.get('signedIn')) start()
    addEventListener('fitbite-signed-in', start)
    return () => { stop(); removeEventListener('fitbite-signed-in', start) }
  }, [])
  return n
}

function App() {
  useStore()
  const { tab, stack } = useNav()
  const now = useNow()
  const unread = useUnread()
  const [locked, covered, unlock] = useLock()
  const { style, theme, dark, layout } = useTheme()
  const sky = tab === 'today' && !stack.length && layout === 'ONSEN' && get('profile')
  useLayoutEffect(() => {
    Object.assign(document.documentElement.dataset, { style, theme })
    // 瀏覽器上緣的顏色跟著畫面；湯屋的首頁是天空。
    const color = sky ? (dark ? '#14303d' : '#8fd0e6') : THEMES[style][dark ? 'dark' : 'light'].background
    document.querySelectorAll('meta[name=theme-color]').forEach((m) => { m.content = color })
  }, [style, theme, dark, sky])
  useEffect(() => { document.body.classList.toggle('locked', stack.length > 0) }, [stack.length])
  if (locked) return <LockScreen onUnlock={unlock} />
  if (!get('profile')) return <><Onboarding /><NoticeHost /></>
  const Tab = { today: Today, diary: Diary, friends: Friends, me: Me }[tab]
  return (
    <>
      <div inert={stack.length > 0}>
        <Tab {...now} />
        <nav class="tabs" aria-label="主選單">{TABS.map((t) => (t
          ? <button key={t[0]} aria-current={tab === t[0] ? 'page' : undefined} onClick={() => goTab(t[0])}><Icon icon={tab === t[0] ? `${t[2]}_fill` : t[2]} /><span>{t[1]}</span>{t[0] === 'friends' && unread > 0 && <em aria-label={`${unread} 個新的`}>{unread}</em>}</button>
          : <button key="add" class="record" aria-label="記一筆" onClick={() => open('record', { meal: defaultMeal(now.hour), day: now.day })}><Icon icon="plus" size={24} /></button>))}</nav>
      </div>
      {stack.map(({ name, props, id }, i) => { const View = VIEWS[name]; return <div key={id} inert={i < stack.length - 1}><View {...props} /></div> })}
      <NoticeHost />
      {covered && <div class="cover" />}
    </>
  )
}

// 朋友分享的連結帶著代碼：先記下來，登入後自動填好。
const invite = new URLSearchParams(location.search).get('add')
if (/^[A-Za-z0-9]{6}$/.test(invite ?? '')) flag.set('invite', invite.toUpperCase())
const signIn = takeSignInResult()
const fromPush = new URLSearchParams(location.search).get('chat')
if (location.search) history.replaceState(null, '', location.pathname)
history.replaceState({ depth: 0 }, '')

render(<App />, document.getElementById('app'))

if (signIn) {
  goTab('friends')
  if (signIn.error) notice(signIn.error)
  else {
    loadCloud().then(async (c) => {
      try { const confirmed = await c.signIn(signIn); dispatchEvent(new Event('fitbite-signed-in')); if (confirmed) open('account'); notice(confirmed ? '確認好了，請再按一次「刪除好友帳號」' : '登入好了') } catch (e) { notice(c.explain(e)) }
    }, () => notice('網路好像不通，等一下再登入'))
  }
}
// 紀錄有變動時，同步好友看得到的狀態。
if (cloudReady) subscribe(() => { if (flag.get('signedIn')) loadCloud().then((c) => c.publishSoon(), () => {}) })
if (__EMULATOR__) window.fitbiteTestSignIn = (idToken) => loadCloud().then((c) => c.signIn({ idToken }))
// 點通知進來，直接打開那段對話。
function openChat(chat) {
  goTab('friends')
  // 等關頁面的上一頁動作做完，再打開對話。
  setTimeout(() => (chat.startsWith('g:') ? open('group', { id: chat }) : open('friend', { uid: chat })), 150)
}
if (fromPush) openChat(fromPush)
navigator.serviceWorker?.addEventListener('message', (e) => { if (e.data?.chat) openChat(e.data.chat) })
if ('serviceWorker' in navigator && !__EMULATOR__) navigator.serviceWorker.register('sw.js').catch(() => {})

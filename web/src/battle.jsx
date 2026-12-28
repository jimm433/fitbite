// 寵物對戰：闖關、朋友練習賽、道具商店、孵蛋。規則在 battle.js，畫面動畫在 arena.js。
import { useEffect, useRef, useState } from 'preact/hooks'
import { arenaSpots, castStyle, COLORS, cuttingIn, drawArena, posterStyle, preload, timing } from './arena.js'
import { canItem, canSwap, canUse, ELEMENTS, eventFoe, FIGHTERS, FINAL, friendStats, GEAR, isBoss, ITEMS, ITEMS_PER_BATTLE, LAST_STAGE, LAST_TEAM, matchup, MAX_ENERGY, moveCost, moveName, PER_WORLD, placeOf, RULES, stageFoe, STARS, starsOf, startBattle, startTeams, STRONG, swapIn, takeTurn, TEAM_ITEMS, TEAM_POINTS, TEAM_SIZE, teamField, teamFoes, TEAMS, TRAITS, ULTS, useItem, WEAK, WORLDS } from './battle.js'
import { changeLook, COATS, dayToDate, epochDay, HATS, lookName, lookOf, MASCOTS, petLevel, RARITIES, rarityOf } from './domain.js'
import { beatEvent, canClaim, claimEgg, isFresh, isOn, isShown, parseEvents, prizeOf, progress, see } from './events.js'
import { useFriendPets } from './friends.jsx'
import { eggUrl, hatUrl, Mascot, MascotHead, poseUrl } from './mascot.jsx'
import { BAG_MAX, buyEgg, buyGear, buyItem, canBuyEgg, canDraw, claim, clearStage, clearTeam, COAT_PRICE, drawCoat, earnedOn, EGG_POOL, EGG_PRICE, eggOdds, equip, EVENT_POINTS, FROM_EGG, gotEgg, hatch, MAILS, mealQuests, knows, newMail, PER_QUEST, perQuest, pointsOf, putInTeam, spendItem, stagePoints, starCount, starsAt, startRewards, statsOf, teamOf, ultOf, upgrade, waterDays, wear } from './rewards.js'
import { get, set, useStore } from './store.js'
import { Bar, close, Icon, notice, open, Page, Row, Sheet, swap } from './ui.jsx'

export const game = () => { const s = get('rewards'); return s ? upgrade(s, get('pet').hatched) : startRewards(epochDay(), get('quests')) }
const change = (f) => set('rewards', f(game()))
/** 領了蛋、還沒孵。 */
export const hasEgg = () => game().eggs.length > 0
/** 可以上場的夥伴：有些要先從蛋裡孵出來。 */
const myPets = () => { const { hatched } = game(); return Object.keys(MASCOTS).filter((k) => !FROM_EGG.includes(k) || hatched.includes(k)) }
/** 可以選的樣子 [角色, 樣子]：抽到的異色排在原本那隻後面。 */
export const myLooks = () => myPets().flatMap((k) => [[k, k], ...game().coats.filter((c) => COATS[c].pet === k).map((c) => [k, c])])
/** 自己的夥伴在對戰裡的樣子和名字；對手一律是原本的樣子。 */
const look = (pet) => lookOf(get('pet'), pet)
const nameOfMine = (pet) => lookName(look(pet))
const fighterOf = () => { const { fighter, mascot } = get('pet'); return myPets().includes(fighter) ? fighter : mascot }

/** 夥伴等級只看記錄了幾天。 */
const growth = () => petLevel(new Set(get('diary').map((e) => e.day)).size)

const ELEMENT_ICONS = { FIRE: 'flame_fill', WATER: 'drop_fill', GRASS: 'leaf_fill', EARTH: 'mountains_fill', BOLT: 'lightning_fill' }
const TRAIT_ICONS = { GUARD: 'shield_fill', HEAL: 'heart_fill', FOCUS: 'sword_fill', NUMB: 'lightning_slash_fill' }
const ITEM_ICONS = { ORANGE: 'orange_fill', TEA: 'coffee_fill', CHILI: 'pepper_fill', BUBBLE: 'shield_fill' }
const GEAR_ICONS = { BRACELET: 'heart_fill', CLIP: 'star_fill', BELL: 'bell_fill', CLOVER: 'clover_fill' }
const moveIcon = (pet, i) => ['paw_print', ELEMENT_ICONS[FIGHTERS[pet].element], TRAIT_ICONS[FIGHTERS[pet].trait], 'crown_simple_fill'][i]
/** 對戰用的像素圖示，排在同一張圖裡。 */
const PIXEL_ICONS = ['PAW', 'FIRE', 'WATER', 'GRASS', 'EARTH', 'BOLT', 'GUARD', 'HEAL', 'FOCUS', 'NUMB', 'ORANGE', 'TEA', 'CHILI', 'BUBBLE', 'BAG', 'GEM', 'CLOSE', 'STAR', 'LOCK', 'BACK']
const Pixel = ({ icon, size = 1, name = '' }) => <i class={`pix ${name}`} aria-hidden="true" style={{ '--n': PIXEL_ICONS.indexOf(icon), '--s': size }} />
const movePixel = (pet, i) => ['PAW', FIGHTERS[pet].element, FIGHTERS[pet].trait, FIGHTERS[pet].element][i]
/** 補血和快攻的卡片右下角多一個記號。 */
const ULT_ICONS = [null, 'HEAL', 'FOCUS', null]
const tint = (element) => ({ '--el': COLORS[element][1], '--deep': COLORS[element][2] })

const ElementTag = ({ element }) => <span class="element" style={tint(element)}><Icon icon={ELEMENT_ICONS[element]} size={14} />{ELEMENTS[element].name}</span>
const RarityTag = ({ pet }) => <span class={`rarity ${rarityOf(pet).toLowerCase()}`}>{RARITIES[rarityOf(pet)].name}</span>
/** 我方打這個對手有沒有優勢。 */
const Fighter = ({ pet, width = 128 }) => <span class="fighter" style={posterStyle(pet, width)} />
function Edge({ mine, theirs }) {
  const attack = matchup(FIGHTERS[mine].element, FIGHTERS[theirs].element)
  const defend = matchup(FIGHTERS[theirs].element, FIGHTERS[mine].element)
  return attack === STRONG ? <b class="edge good">屬性有利</b> : defend === STRONG ? <b class="edge bad">屬性不利</b> : null
}

/** 第幾關的名字，例如「青青草原 1-3」。 */
function stageName(stage) {
  const { world, at, hard } = placeOf(stage)
  return `${hard ? '困難' : WORLDS[world].name} ${world + 1}-${at + 1}`
}
/** 三對三第幾支隊伍的名字；打完一輪會再遇到更強的。 */
const teamName = (n) => TEAMS[(n - 1) % TEAMS.length].name
/** 上場的三隻，沒選過就從平常派的那隻開始。 */
const myTeam = () => teamOf(game(), [...new Set([fighterOf(), ...myPets()])])

// ---- 對戰大廳 ----
export function BattlePage() {
  useStore()
  const s = game()
  const me = fighterOf()
  const stats = statsOf(s)
  const stage = Math.min(s.stage + 1, LAST_STAGE)
  const foe = stageFoe(stage)
  const friends = useFriendPets()
  return (
    <Page title="寵物對戰" end={<button class="points shop-link" aria-label={`${pointsOf(s)} 點，去商店`} onClick={() => open('shop')}>{pointsOf(s)} 點</button>}>
      <div class="versus" style={{ '--a': COLORS[FIGHTERS[me].element][2], '--b': COLORS[FIGHTERS[foe.pet].element][2] }}>
        <span class="stage-name"><b>{stageName(stage)}</b>{foe.boss && <em>關主</em>}</span>
        <div class="versus-pets">
          <span class="mine"><Fighter pet={look(me)} /><b>{nameOfMine(me)}</b><ElementTag element={FIGHTERS[me].element} /></span>
          <i>VS</i>
          <span><Fighter pet={foe.pet} /><b>{MASCOTS[foe.pet]}</b><ElementTag element={FIGHTERS[foe.pet].element} /></span>
        </div>
        <Edge mine={me} theirs={foe.pet} />
        <div class="row2"><button class="btn fight" onClick={() => open('arena', { stage, me })}>開始對戰</button><button class="btn map" onClick={() => open('stages', { me })}>闖關地圖</button></div>
        <small>{foe.rule ? `${RULES[foe.rule].name}：${RULES[foe.rule].text}` : s.stage >= LAST_STAGE ? '全部過關了，可以再打一次拿星星' : `第一次過關拿 ${stagePoints(stage)} 點`}</small>
      </div>
      {get('events').events.filter((e) => e.kind === 'BOSS' && isOn(e, epochDay())).map((e) => (
        <button key={e.id} class="team-banner" onClick={() => open('arena', { raid: e, me })}>
          <Sprite pet={e.pet} width={64} />
          <span><b>限時大魔王</b><small>{s.claimed.includes(e.id) ? '打贏過了，活動期間還可以再打' : `打贏${MASCOTS[e.pet]}拿 ${prizeOf(e)}`}</small></span>
        </button>
      ))}
      <button class="team-banner" onClick={() => open('team')}>
        <span class="trio">{myTeam().map((k) => <Fighter key={k} pet={look(k)} width={64} />)}</span>
        <span><b>三對三</b><small>派三隻上場，隨時換人</small></span>
      </button>
      <h3>派誰上場</h3>
      <div class="pets" role="group" aria-label="派誰上場">{myLooks().map(([k, as]) => (
        <button key={as} aria-pressed={me === k && look(k) === as} onClick={() => set('pet', (p) => ({ ...p, fighter: k, coats: changeLook(p.coats, k, as) }))}><MascotHead mascot={as} size={60} /><span>{lookName(as)}</span><span class="tags"><ElementTag element={FIGHTERS[k].element} /><RarityTag pet={k} /></span></button>
      ))}{hasEgg() && <button onClick={() => open('egg')}><img src={eggUrl('idle_0')} width="60" height="60" alt="" /><span>還在蛋裡</span></button>}</div>
      <div class="card">
        <div class="stat-line"><span><small>體力</small><b>{stats.hp}</b></span><span><small>攻擊</small><b>{stats.atk}</b></span></div>
        <p class="soft-text">喝水達標每多一天，體力加 3。記錄三餐的小任務每完成 5 件，攻擊加 1。每隻夥伴共用。</p>
        <Moves pet={me} />
      </div>
      <Ults pet={me} s={s} />
      <div class="card"><b>屬性相剋</b><Wheel /><p class="soft-text">箭頭指到的會被剋。剋到對手傷害多 40%，被剋的少 25%，只有屬性技和絕招會算。</p></div>
      {friends.length > 0 && <>
        <h3>和朋友的夥伴練習</h3>
        <div class="card list">{friends.map((f) => <Row key={f.uid} title={f.name} text={`${MASCOTS[f.mascot]} Lv.${f.petLevel}`} onClick={() => open('arena', { friend: f, me })} />)}</div>
        <p class="soft-text">練習不限次數，沒有點數，也不能用道具。朋友的夥伴由手機代打。</p>
      </>}
    </Page>
  )
}
const Moves = ({ pet }) => (
  <div class="move-list">{FIGHTERS[pet].moves.map((name, i) => (
    <span key={name}><i style={i === 1 ? tint(FIGHTERS[pet].element) : null}><Icon icon={moveIcon(pet, i)} size={18} /></i><span><b>{name}</b><small>{moveText(pet, i)}</small></span><small>{i ? `能量 ${moveCost({ pet, ult: 0 }, i)}` : '不用能量'}</small></span>
  ))}</div>
)
const moveText = (pet, i) => [`一般攻擊，多回復 1 格能量`, `${ELEMENTS[FIGHTERS[pet].element].name}屬性攻擊`, TRAITS[FIGHTERS[pet].trait].text][i]
/** 四張絕招卡，點一張就帶上；還沒學會的看得到要幾級。 */
function Ults({ pet, s }) {
  const { level } = growth()
  const worn = ultOf(s, pet, level)
  const [seen, setSeen] = useState(null)
  const i = seen ?? worn
  const u = ULTS[i]
  const locked = !knows(s, i, level)
  useEffect(() => setSeen(null), [pet])
  const pick = (k) => { setSeen(k); if (knows(s, k, level)) change((x) => equip(x, pet, k)) }
  return <>
    <h3>帶哪個絕招</h3>
    <div class="deck">
      <div class="hand" role="group" aria-label="帶哪個絕招">{ULTS.map((x, k) => (
        <BattleCard key={k} at={k} of={4} pet={pet} ult={k} field={FIGHTERS[pet].element.toLowerCase()} name={FIGHTERS[pet].ults[k]} cost={x.cost}
          text={!knows(s, k, level) ? `Lv.${x.level} 學會` : k === worn ? '帶著' : x.short} chosen={k === i} locked={!knows(s, k, level)} onClick={() => pick(k)} />
      ))}</div>
      <p><b>{FIGHTERS[pet].ults[i]}</b>{u.text}{locked && `。夥伴 Lv.${u.level} 或闖關 ${u.stars} 顆星就會`}</p>
    </div>
    <p class="soft-text">夥伴等級看你記錄了幾天，和吃多少沒有關係。</p>
  </>
}
/** 五個屬性排成一圈，照順序剋下一個。 */
function Wheel() {
  const order = ['FIRE', 'GRASS', 'EARTH', 'BOLT', 'WATER']
  const at = (i) => { const a = -Math.PI / 2 + (i / 5) * Math.PI * 2; return [130 + Math.cos(a) * 82, 104 + Math.sin(a) * 78] }
  return (
    <svg viewBox="0 0 260 208" class="wheel" role="img" aria-label="火剋草，草剋土，土剋雷，雷剋水，水剋火">
      <defs><marker id="tip" viewBox="0 0 10 10" refX="7" refY="5" markerWidth="5" markerHeight="5" orient="auto"><path d="M0 0 10 5 0 10z" fill="var(--soft)" /></marker></defs>
      {order.map((_, i) => { const [x1, y1] = at(i); const [x2, y2] = at(i + 1); const d = Math.hypot(x2 - x1, y2 - y1); const k = 29 / d; return <line key={i} x1={x1 + (x2 - x1) * k} y1={y1 + (y2 - y1) * k} x2={x2 - (x2 - x1) * k} y2={y2 - (y2 - y1) * k} stroke="var(--soft)" stroke-width="3" marker-end="url(#tip)" /> })}
      {order.map((k, i) => { const [x, y] = at(i); return <g key={k}><circle cx={x} cy={y} r="24" fill={COLORS[k][2]} /><text x={x} y={y + 6} text-anchor="middle" font-size="17" font-weight="700" fill="#fff">{ELEMENTS[k].name}</text></g> })}
    </svg>
  )
}

// ---- 闖關地圖 ----
/** 十關在地圖上的位置（百分比），從左下繞到上面的關主。App 版的 ROAD 一樣。 */
const ROAD = [[14, 92], [40, 90], [66, 92], [88, 76], [62, 70], [34, 72], [12, 56], [36, 48], [66, 50], [50, 28]]
const Sprite = ({ pet, width, mine }) => <i class={mine ? 'sprite mine' : 'sprite'} style={posterStyle(pet, width)} />
export function StagesPage({ me, at }) {
  useStore()
  const s = game()
  const now = Math.min(s.stage + 1, LAST_STAGE)
  const [pick, setPick] = useState(at ?? now)
  const page = Math.floor((pick - 1) / PER_WORLD)
  const first = page * PER_WORLD + 1
  const { world, hard } = placeOf(pick)
  const { name, element } = WORLDS[world]
  const shut = first > now
  const root = useRef()
  useEffect(() => { root.current.focus() }, [])
  /** 換世界時停在那裡能打的最後一關。 */
  const turn = (d) => { const f = first + d * PER_WORLD; setPick(Math.max(f, Math.min(now, f + PER_WORLD - 1))) }
  const got = Array.from({ length: PER_WORLD }, (_, i) => starsAt(s, first + i))
  const foe = stageFoe(pick)
  const edge = matchup(FIGHTERS[me].element, FIGHTERS[foe.pet].element)
  return (
    <section class="arena" role="dialog" aria-modal="true" aria-label="闖關地圖" tabIndex={-1} ref={root}>
      <div class={shut ? 'map-view shut' : 'map-view'} style={{ backgroundImage: `url(mascot/field/${element.toLowerCase()}.png)` }}>
        <header class="map-head">
          <button class="corner" aria-label="回大廳" onClick={() => close()}><Pixel icon="CLOSE" size={2} /></button>
          <button class="corner" aria-label="上一個世界" disabled={page === 0} onClick={() => turn(-1)}><Pixel icon="BACK" size={2} /></button>
          <h1>{name}<small>{hard && '困難 '}<Pixel icon="STAR" name="on" />{got.flat().filter(Boolean).length} / {PER_WORLD * 3}</small></h1>
          <button class="corner flip" aria-label="下一個世界" disabled={first + PER_WORLD > LAST_STAGE} onClick={() => turn(1)}><Pixel icon="BACK" size={2} /></button>
          <span class="corner" />
        </header>
        <div class="map-road">
          {ROAD.slice(1).flatMap(([x, y], i) => [1, 2, 3, 4].map((k) => {
            const [a, b] = ROAD[i]
            return <i key={`${i}-${k}`} class={first + i < now ? 'dot' : 'dot far'} style={{ '--x': `${a + ((x - a) * k) / 5}%`, '--y': `${b + ((y - b) * k) / 5}%` }} />
          }))}
          {ROAD.map(([x, y], i) => {
            const stage = first + i
            const { boss, pet } = stageFoe(stage)
            const open = stage <= now
            return (
              <button key={i} class={`stop ${boss ? 'boss' : ''} ${stage === now ? 'now' : stage < now ? 'done' : ''}`} style={{ '--x': `${x}%`, '--y': `${y}%` }} disabled={!open} aria-pressed={stage === pick}
                aria-label={`第 ${i + 1} 關${boss ? '，關主' : ''}${open ? `，${got[i].filter(Boolean).length} 顆星` : '，還沒開'}`} onClick={() => setPick(stage)}>
                {boss ? <Sprite pet={pet} width={i === 9 ? 128 : 96} /> : stage === now ? <Sprite pet={look(me)} width={64} mine /> : i + 1}
                {stage < now && <span class="got">{got[i].map((on, k) => <Pixel key={k} icon="STAR" name={on ? 'on' : ''} />)}</span>}
              </button>
            )
          })}
        </div>
      </div>
      <div class="arena-panel">
        <div class="stage-info">
          <div class="about">
            <span class="foe-art" style={{ backgroundImage: `url(mascot/field/${element.toLowerCase()}.png)` }}><Sprite pet={foe.pet} width={128} /><b>{MASCOTS[foe.pet]}</b></span>
            <div>
              <h2>{world + 1}-{(pick - 1) % PER_WORLD + 1} {foe.rule ? RULES[foe.rule].name : foe.boss ? '關主登場' : '小試身手'}</h2>
              <p>{shut ? '先打贏上一個世界的關主' : foe.rule ? RULES[foe.rule].text : edge === STRONG ? '你的屬性有利' : edge === WEAK ? '你的屬性不利，可以換夥伴' : '正面對決'}</p>
              <div class="goals">{STARS.map((t, k) => <span key={t}><Pixel icon="STAR" name={starsAt(s, pick)[k] ? 'on' : ''} />{t}</span>)}</div>
            </div>
          </div>
          <button class="key gold" disabled={shut} onClick={() => swap('arena', { stage: pick, me })}>{shut ? '還沒開' : '開始對戰'}</button>
        </div>
      </div>
    </section>
  )
}

// ---- 三對三：選隊伍 ----
export function TeamPage({ at }) {
  useStore()
  const s = game()
  const now = Math.min(s.teams + 1, LAST_TEAM)
  const [n, setN] = useState(at ?? now)
  const [slot, setSlot] = useState(0)
  const team = myTeam()
  const foes = teamFoes(n)
  const shut = n > now
  const root = useRef()
  useEffect(() => { root.current.focus() }, [])
  /** 剋得過對面同一個位置的標出來，好決定派誰。 */
  const good = (pet) => matchup(FIGHTERS[pet].element, FIGHTERS[foes[slot].pet].element) === STRONG
  return (
    <section class="arena" role="dialog" aria-modal="true" aria-label="三對三" tabIndex={-1} ref={root}>
      <div class={shut ? 'map-view shut' : 'map-view'} style={{ backgroundImage: `url(mascot/field/${teamField(n).toLowerCase()}.png)` }}>
        <header class="map-head">
          <button class="corner" aria-label="回大廳" onClick={() => close()}><Pixel icon="CLOSE" size={2} /></button>
          <button class="corner" aria-label="上一隊" disabled={n === 1} onClick={() => setN(n - 1)}><Pixel icon="BACK" size={2} /></button>
          <h1>{teamName(n)}<small>第 {n} 隊{n <= s.teams && '，贏過了'}</small></h1>
          <button class="corner flip" aria-label="下一隊" disabled={n >= Math.min(now + 1, LAST_TEAM)} onClick={() => setN(n + 1)}><Pixel icon="BACK" size={2} /></button>
          <span class="corner" />
        </header>
        <div class="lineup">
          <div class="trio">{foes.map((f) => <span key={f.pet}><Sprite pet={f.pet} width={96} /><b><Pixel icon={FIGHTERS[f.pet].element} />{MASCOTS[f.pet]}</b></span>)}</div>
          <i>VS</i>
          <div class="trio mine" role="group" aria-label="我的隊伍">{team.map((k, i) => (
            <button key={i} aria-pressed={slot === i} aria-label={`第 ${i + 1} 個上場：${nameOfMine(k)}，點了可以換`} onClick={() => setSlot(i)}><Sprite pet={look(k)} width={96} mine /><b><Pixel icon={FIGHTERS[k].element} />{nameOfMine(k)}</b></button>
          ))}</div>
        </div>
      </div>
      <div class="arena-panel">
        <div class="stage-info">
          <p>{shut ? '先打贏前一隊' : `第 ${slot + 1} 個上場，換成誰？`}</p>
          <div class="roster" role="group" aria-label="換成誰">{myPets().map((k) => (
            <button key={k} aria-pressed={team[slot] === k} class={team.includes(k) ? 'in' : ''} aria-label={`${nameOfMine(k)}，${ELEMENTS[FIGHTERS[k].element].name}屬性${good(k) ? '，有利' : ''}`} onClick={() => change((x) => ({ ...x, team: putInTeam(team, slot, k) }))}>
              <Sprite pet={look(k)} width={64} /><Pixel icon={FIGHTERS[k].element} />{good(k) && <em>有利</em>}
            </button>
          ))}</div>
          <button class="key gold" disabled={shut} onClick={() => { change((x) => ({ ...x, team })); swap('arena', { team: n }) }}>{shut ? '還沒開' : '開始對戰'}</button>
        </div>
      </div>
    </section>
  )
}

// ---- 道具商店 ----
export function ShopPage() {
  useStore()
  const s = game()
  const points = pointsOf(s)
  const today = earnedOn(s, epochDay())
  const each = perQuest(s, epochDay())
  const drawOne = () => { change(drawCoat); const now = game().coats; if (now.length > s.coats.length) open('coat', { coat: now.at(-1) }) }
  const buy = (f, name) => { change(f); notice(`買好${name}了`) }
  return (
    <Page title="道具商店">
      <div class="card hero-card"><p class="big-line"><b>{points}</b> 點{today > 0 && `，今天拿到 ${today} 點`}</p><small>完成一件小任務 {each} 點，當天全部完成再加 {each} 點，對戰過關也有。只看有沒有做到，不看吃多吃少。</small></div>
      {EGG_POOL.length > 0 && <>
        <h3>驚喜蛋</h3>
        <EggShop s={s} />
        <p class="soft-text">孵出來才知道是誰，孵過的不會再出現。每隻能力一樣，只能用點數換，不用花錢。</p>
      </>}
      <h3>抽異色</h3>
      <div class="card coats">
        <div>{Object.entries(COATS).map(([k, c]) => { const mine = s.coats.includes(k); return <span key={k}><img class={mine ? '' : 'shade'} src={poseUrl(k, 'wave_0')} width="68" height="68" alt={mine ? '' : '還沒抽到'} />{mine ? c.name : '？'}</span> })}</div>
        {s.coats.length === Object.keys(COATS).length ? <p class="soft-text">都抽到了，在夥伴頁可以隨時換。</p> : <button class="btn" disabled={!canDraw(s)} onClick={drawOne}>抽一隻，{COAT_PRICE} 點</button>}
      </div>
      <p class="soft-text">每隻機會一樣，抽過的不會再出現。只能用點數抽，不用花錢。</p>
      <h3>對戰道具</h3>
      <div class="card list">{Object.entries(ITEMS).map(([k, t]) => {
        const have = s.items[k] ?? 0
        return <Goods key={k} icon={ITEM_ICONS[k]} title={t.name} text={`${t.text}${have ? `，有 ${have} 個` : ''}`} button={have >= BAG_MAX ? '帶滿了' : `${t.price} 點`} label={`買${t.name}`} disabled={have >= BAG_MAX || t.price > points} onClick={() => buy((x) => buyItem(x, k), t.name)} />
      })}</div>
      <p class="soft-text">每場對戰最多用 {ITEMS_PER_BATTLE} 個，三對三 {TEAM_ITEMS} 個，用了還能出招。</p>
      <h3>裝備</h3>
      <div class="card list">{Object.entries(GEAR).map(([k, t]) => {
        const mine = s.gear.includes(k)
        const worn = s.worn === k
        return <Goods key={k} icon={GEAR_ICONS[k]} title={t.name} text={worn ? `${t.text}，戴著` : t.text} button={worn ? '拿下' : mine ? '戴上' : `${t.price} 點`} label={`${worn ? '拿下' : mine ? '戴上' : '買'}${t.name}`} quiet={mine} disabled={!mine && t.price > points} onClick={() => (mine ? change((x) => wear(x, worn ? null : k)) : buy((x) => buyGear(x, k), t.name))} />
      })}</div>
      <p class="soft-text">裝備買一次就一直有，一次戴一件。</p>
    </Page>
  )
}
/** 用點數換一顆不知道是誰的蛋；還沒孵的先孵。 */
function EggShop({ s }) {
  const odds = eggOdds(s)
  const buy = () => { change((x) => buyEgg(x)); const pet = game().eggs.at(-1); if (pet) open('egg', { pet }) }
  return (
    <div class="card egg-shop">
      <img src={eggUrl('idle_0')} width="120" height="120" alt="" />
      {odds.length > 0 && <div class="odds">{odds.map(([r, n]) => <span key={r}><i class={`rarity ${r.toLowerCase()}`}>{RARITIES[r].name}</i>{+n.toFixed(1)}%</span>)}</div>}
      {odds.length > 0 ? <button class="btn" disabled={!canBuyEgg(s)} onClick={buy}>換一顆蛋，{EGG_PRICE} 點</button> : s.eggs.length === 0 && <p class="soft-text">現在的夥伴都孵出來了，等新的加進來。</p>}
      {s.eggs.length > 0 && <button class="btn soft" onClick={() => open('egg')}>還有 {s.eggs.length} 顆蛋沒孵</button>}
    </div>
  )
}
/** 抽到了：影子晃兩下，再看到是誰。 */
export function CoatSheet({ coat }) {
  const { pet, name } = COATS[coat]
  const [shown, setShown] = useState(false)
  useEffect(() => { const t = setTimeout(() => { setShown(true); navigator.vibrate?.(40) }, 900); return () => clearTimeout(t) }, [])
  const take = () => { set('pet', (p) => ({ ...p, mascot: pet, fighter: pet, coats: changeLook(p.coats, pet, coat) })); close(); notice(`換上${name}了`) }
  return (
    <Sheet title={shown ? `是${name}！` : '會是誰呢…'} footer={<div class="row2"><button class="btn" disabled={!shown} onClick={take}>換上牠</button><button class="btn soft" disabled={!shown} onClick={() => close()}>先不換</button></div>}>
      <div class="new-coat">{shown ? <Mascot mascot={pet} action="CHEER" outfit={{ look: coat, hat: 'NONE', scarf: 'GREEN', prop: 'NONE' }} size={220} /> : <img class="shade wobble" src={poseUrl(coat, 'wave_0')} width="220" height="220" alt="" />}
        <p class="soft-text">能力和原本的{shown ? MASCOTS[pet] : '夥伴'}一樣，在夥伴頁可以隨時換回來。</p></div>
    </Sheet>
  )
}
const Goods = ({ icon, title, text, button, label, disabled, quiet, onClick }) => (
  <div class="reward"><span class="badge"><Icon icon={icon} /></span><span class="row-text"><b>{title}</b><small>{text}</small></span><button class={quiet ? 'points quiet' : 'points'} aria-label={label} disabled={disabled} onClick={onClick}>{button}</button></div>
)

// ---- 官方信箱 ----
/** 太久沒看才去問有沒有新活動；沒網路就用上次讀到的。 */
async function refreshEvents() {
  const age = Date.now() - get('events').at
  if (age >= 0 && age < 6 * 3600e3) return
  try {
    const events = parseEvents(await (await fetch('events.json', { cache: 'no-cache' })).json())
    if (events) set('events', { at: Date.now(), events })
  } catch { /* 下次再問 */ }
}
/** 今天頁右上角的信封，有東西可以領就亮紅點。 */
export function MailButton({ over }) {
  useStore()
  const day = epochDay()
  const s = game()
  const n = newMail(s) + get('events').events.filter((e) => isFresh(e, s, day)).length
  useEffect(() => { refreshEvents() }, [])
  return <button class={over ? 'icon-btn mail-btn over' : 'icon-btn mail-btn'} aria-label={n ? `信箱，有 ${n} 件新的` : '信箱'} onClick={() => open('mail')}><Icon icon="envelope_simple" size={24} />{n > 0 && <i />}</button>
}
export function MailPage() {
  useStore()
  const s = game()
  const day = epochDay()
  const { events } = get('events')
  useEffect(() => { refreshEvents() }, [])
  useEffect(() => { if (see(s, events, day) !== s) change((x) => see(x, events, day)) }, [events])
  const hatchIt = (pet) => <><button class="btn" onClick={() => swap('egg', { pet })}>現在孵化</button><small>先不孵也可以，蛋會放在夥伴頁。</small></>
  return (
    <Page title="信箱">
      {events.filter((e) => isShown(e, s, day)).sort((x, y) => y.start - x.start).map((e) => {
        const done = progress(e, s)
        const end = dayToDate(e.end)
        const until = `到 ${end.getMonth() + 1} 月 ${end.getDate()} 日。`
        return (
          <div class="card mail" key={e.id}>
            <img src={poseUrl(e.pet, 'wave_0')} width="120" height="120" alt={MASCOTS[e.pet]} />
            <b>{e.title}</b><p class="soft-text">{e.text}</p>
            {e.kind === 'DOUBLE' ? <small>{until}每件小任務 {PER_QUEST * 2} 點。</small>
              : e.kind === 'BOSS' ? (s.claimed.includes(e.id) ? <small>打贏了，拿到 {prizeOf(e)}{e.hat && '。帽子在衣櫃裡。'}</small> : <>{e.hat && <img src={hatUrl(e.hat)} width="72" height="72" alt={HATS[e.hat][0]} />}<button class="btn" onClick={() => open('arena', { raid: e, me: fighterOf() })}>去挑戰</button><small>{until}打贏拿 {prizeOf(e)}，輸了可以重來。</small></>)
              : s.claimed.includes(e.id) ? (s.eggs.length ? hatchIt() : <small>領過了</small>) : <>
              <Bar value={done / e.tasks} /><b>{done} / {e.tasks} 件小任務</b>
              {canClaim(e, s) ? <button class="btn" onClick={() => change((x) => claimEgg(x, e))}>領取蛋</button> : <small>{until}平常的每日小任務都算。</small>}
              {gotEgg(s, e.pet) && <small>你已經有{MASCOTS[e.pet]}，會改送{eggOdds(s).length ? '一顆驚喜蛋' : ` ${EGG_PRICE} 點`}。</small>}
            </>}
          </div>
        )
      })}
      {MAILS.map((m) => (
        <div class="card mail" key={m.id}>
          <img src={s.hatched.includes(m.egg) ? poseUrl(m.egg, 'wave_0') : eggUrl('idle_0')} width="120" height="120" alt="" />
          <b>{m.title}</b><p class="soft-text">{m.text}</p>
          {!s.claimed.includes(m.id) ? <button class="btn" onClick={() => change((x) => claim(x, m.id))}>領取</button> : s.eggs.includes(m.egg) ? hatchIt(m.egg) : <small>已經孵出{MASCOTS[m.egg]}了</small>}
        </div>
      ))}
    </Page>
  )
}

// ---- 孵蛋 ----
const frames = (name, ...ms) => ms.map((t, i) => [`${name}_${i}`, t])
const IDLE = frames('idle', 950, 220, 220, 340)
const CARE = frames('care', 230, 260, 420, 260)
/** 孵出來時的介紹；和 Android 版的 INTROS 一致。 */
const INTROS = { MOCHI: '白白軟軟的麻薯，貪吃又愛撒嬌。雷屬性，全身麻麻的。' }
/** 照顧三次就孵出 [pet]：拍拍、保暖、再拍拍。每一格是 [圖, 停幾毫秒]，和 Android 版的 eggCares 一致。 */
const caresOf = (pet) => [
  { label: '拍拍蛋', show: CARE },
  { label: '幫蛋保暖', show: frames('warm', 280, 290, 520, 300) },
  { label: '再拍拍蛋', show: [...CARE, ...frames('crack', 520, 490, 450, 230), ...frames(pet.toLowerCase(), 480, 560, 290, 1000)] },
]
const STARS_AT = Array.from({ length: 8 }, (_, i) => [150 + Math.cos((i * Math.PI) / 4) * 134, 150 + Math.sin((i * Math.PI) / 4) * 134])
/** 孵出來時背後的光：稀有是一圈光，超稀有多了星星，傳說再加上放射的光。App 版的 Glow 一樣。 */
const Glow = ({ rarity }) => (!rarity || rarity === 'COMMON' ? null : (
  <svg class={`glow ${rarity.toLowerCase()}`} viewBox="0 0 300 300" aria-hidden="true">
    <defs><radialGradient id="glow"><stop offset=".3" stop-color="currentColor" stop-opacity=".75" /><stop offset="1" stop-color="currentColor" stop-opacity="0" /></radialGradient></defs>
    {rarity === 'LEGEND' && <g class="turn" opacity=".5">{STARS_AT.map((_, i) => <path key={i} d="M150 150 128 0h44z" fill="url(#glow)" transform={`rotate(${i * 45} 150 150)`} />)}</g>}
    <circle cx="150" cy="150" r="150" fill="url(#glow)" />
    {rarity !== 'RARE' && <g class="turn back" fill="currentColor">{STARS_AT.map(([x, y], i) => { const r = i % 2 ? 7 : 12; const k = r * 0.28; return <path key={i} d={`M${x} ${y - r}L${x + k} ${y - k} ${x + r} ${y} ${x + k} ${y + k} ${x} ${y + r} ${x - k} ${y + k} ${x - r} ${y} ${x - k} ${y - k}z`} /> })}</g>}
  </svg>
))
/** 沒說要孵哪顆，就孵先拿到的那顆。 */
export function EggPage({ pet: which }) {
  const [pet] = useState(() => which ?? game().eggs[0] ?? 'MOCHI')
  const name = MASCOTS[pet]
  const CARES = caresOf(pet)
  // 照顧到第幾次、這一次演到第幾格（-1 是在等下一次照顧）。
  const [{ round, step }, go] = useState({ round: game().hatched.includes(pet) ? CARES.length : 0, step: -1 })
  const [idle, setIdle] = useState(0)
  useEffect(() => { [...IDLE, ...CARES.flatMap((c) => c.show)].forEach(([f]) => { new Image().src = eggUrl(f) }) }, [])
  const done = round >= CARES.length
  useEffect(() => {
    if (done || step >= 0) return
    const t = setTimeout(() => setIdle((i) => (i + 1) % 4), IDLE[idle][1])
    return () => clearTimeout(t)
  }, [done, step, idle])
  useEffect(() => {
    if (step < 0) return
    const { show } = CARES[round]
    const t = setTimeout(() => {
      if (step < show.length - 1) return go({ round, step: step + 1 })
      if (round === CARES.length - 1) change((x) => hatch(x, pet))
      setIdle(0)
      go({ round: round + 1, step: -1 })
    }, show[step][1])
    return () => clearTimeout(t)
  }, [round, step])
  // 最後八格是蛋裂開和孵出來，越稀有背後的光越華麗；傳說的先看到影子。
  const left = step < 0 ? 99 : CARES[round].show.length - step
  const glow = done || (round === CARES.length - 1 && left <= 7) ? rarityOf(pet) : null
  const care = () => go({ round, step: 0 })
  const now = done ? '' : (step < 0 ? IDLE[idle] : CARES[round].show[step])[0]
  const pick = () => { set('pet', (p) => ({ ...p, mascot: pet, fighter: pet })); close(); notice(`${name}現在是你的夥伴了`) }
  return (
    <Page title={done ? `認識${name}` : '孵蛋'}>
      <div class="egg-stage">
        <div class="egg-art"><Glow rarity={glow} />{done ? <Mascot mascot={pet} action="WAVE" size={260} /> : <button aria-label={CARES[round].label} disabled={step >= 0} onClick={care}><img key={now.startsWith('crack') ? now : 'egg'} class={now.startsWith('crack') ? 'shake' : glow === 'LEGEND' && left > 2 && left <= 4 ? 'silhouette' : ''} src={eggUrl(now)} width="260" height="260" alt="" /></button>}</div>
        <h2 aria-live="polite">{done ? `是${name}！` : step < 0 ? '蛋在動了' : now.startsWith('care') ? '蛋很開心' : now.startsWith('warm') ? '暖呼呼的' : '要出來了…'}</h2>
        {done && <RarityTag pet={pet} />}
        <p class="soft-text">{done ? INTROS[pet] : `再照顧 ${CARES.length - round} 次就會孵出來。`}</p>
        {done ? <div class="row2"><button class="btn" onClick={pick}>帶{name}走</button><button class="btn soft" onClick={() => close()}>先不換</button></div> : <button class="btn" disabled={step >= 0} onClick={care}>{CARES[round].label}</button>}
      </div>
    </Page>
  )
}

// ---- 對戰 ----
const wait = (ms) => new Promise((r) => setTimeout(r, ms))
/** [team] 是三對三的第幾隊；[raid] 是有大魔王的活動；不然就是一對一的闖關或朋友練習。 */
export function ArenaPage({ stage, friend, team, raid, me: single }) {
  const foe = team ? { boss: false, field: teamField(team) } : friend ? { pet: friend.mascot, ...friendStats(friend.petLevel), boss: false } : raid ? eventFoe(raid.pet, game().stage) : stageFoe(stage)
  const nameOf = (pet) => (friend ? `${friend.name}的${MASCOTS[pet]}` : MASCOTS[pet])
  const entrant = (pet) => ({ pet, ...statsOf(game()), ult: ultOf(game(), pet, growth().level) })
  const begin = () => {
    const seed = (Math.random() * 2 ** 31) | 0
    return team ? startTeams(myTeam().map(entrant), teamFoes(team), seed, game().worn) : startBattle(entrant(single), foe, seed, game().worn, foe.rule)
  }
  const [battle, setBattle] = useState(begin)
  const [shown, setShown] = useState(battle)
  const [busy, setBusy] = useState(false)
  const [line, setLine] = useState(foe.rule ? RULES[foe.rule].text : team ? `${teamName(team)}來了` : `${nameOf(foe.pet)}出現了`)
  const [bag, setBag] = useState(false)
  const [result, setResult] = useState(null)
  const canvas = useRef()
  const view = useRef()
  const [played, setPlayed] = useState(null)
  const scene = useRef({})
  const alive = useRef(true)
  const root = useRef()
  scene.current.state = shown
  const pet = shown.me.pet
  const foeName = nameOf(shown.foe.pet)
  /** 倒下了，要選下一隻。 */
  const down = !busy && !battle.over && battle.me.hp <= 0

  useEffect(() => {
    root.current.focus()
    preload([...[shown.me, ...shown.bench].map((x) => look(x.pet)), ...[shown.foe, ...shown.foes].map((x) => x.pet)], foe.field ?? FIGHTERS[foe.pet].element)
    const calm = matchMedia('(prefers-reduced-motion: reduce)').matches
    const c = canvas.current
    const g = c.getContext('2d')
    let raf = 0
    const draw = (now) => {
      if (!view.current) return // 離開後可能還剩一格沒畫。
      const w = c.clientWidth
      const h = c.clientHeight
      const k = Math.min(devicePixelRatio || 1, 2)
      if (c.width !== Math.round(w * k) || c.height !== Math.round(h * k)) {
        c.width = Math.round(w * k)
        c.height = Math.round(h * k)
        // 對手的體力和下一招放在牠頭上。
        const { foe: at } = arenaSpots(w, h, foe.boss, k)
        view.current.style.setProperty('--foe-x', `${w - at.x}px`)
        view.current.style.setProperty('--foe-head', `${h - at.foot + at.s * 0.76}px`)
      }
      g.setTransform(k, 0, 0, k, 0, 0)
      const { state, event, from } = scene.current
      view.current.classList.toggle('cut', cuttingIn(event, now - from))
      drawArena(g, w, h, now, { look, me: state.me, foe: state.foe, over: state.over, boss: foe.boss, field: foe.field, event, at: event ? now - from : 0 }, calm)
      raf = requestAnimationFrame(draw)
    }
    raf = requestAnimationFrame(draw)
    return () => { alive.current = false; cancelAnimationFrame(raf) }
  }, [])

  /** 一件一件演：打到的那一刻才扣血。 */
  async function play(events, last) {
    setBusy(true)
    setBag(false)
    for (const e of events) {
      if (e.type === 'turn') { setShown(e.after); continue }
      const { hit, end } = timing(e)
      setLine(say(e))
      Object.assign(scene.current, { event: e, from: performance.now() })
      await wait(hit)
      if (!alive.current) return
      setShown(e.after)
      if (e.damage > 0) navigator.vibrate?.(e.move === 3 ? 60 : 20)
      await wait(end - hit)
      if (!alive.current) return
      scene.current.event = null
      // 三對三有人倒下，但還沒打完：先演倒下。
      if (!last.over && e.type === 'move' && (e.after.me.hp <= 0 || e.after.foe.hp <= 0)) {
        Object.assign(scene.current, { event: { type: 'end' }, from: performance.now() })
        await wait(700)
        if (!alive.current) return
        scene.current.event = null
      }
    }
    setBattle(last)
    if (last.over) {
      Object.assign(scene.current, { event: { type: 'end' }, from: performance.now() })
      await wait(900)
      if (!alive.current) return
      scene.current.event = null
      finish(last)
    } else setLine(last.me.hp <= 0 ? '換誰上場？' : last.usedNow || last.swapped ? '還可以出招' : '換你出招')
    setPlayed(null)
    setBusy(false)
  }
  const say = (e) => {
    if (e.type === 'item') return `使用${ITEMS[e.item].name}`
    const name = e.who === 'me' ? nameOfMine(e.after.me.pet) : nameOf(e.after.foe.pet)
    if (e.type === 'swap') return `${name}上場`
    return `${name}使出${e.name}`
  }
  function finish(b) {
    const win = b.over === 'win'
    const stars = starsOf(b)
    const points = !win || friend ? 0 : team ? (game().teams === team - 1 ? TEAM_POINTS : 0) : raid ? (game().claimed.includes(raid.id) ? 0 : EVENT_POINTS) : game().stage === stage - 1 ? stagePoints(stage) : 0
    if (win && !friend) change((s) => (team ? clearTeam(s, team) : raid ? beatEvent(s, raid) : clearStage(s, stage, stars)))
    setLine('')
    setResult({ win, points, stars, late: b.rule === 'LIMIT' && b.me.hp > 0 && !win })
  }
  const attack = (i) => { if (busy || !canUse(battle, i)) return; const [next, events] = takeTurn(battle, i); setPlayed(i); play(events, next) }
  const use = (item) => {
    if (busy || !canItem(battle) || !(game().items[item] > 0)) return
    change((s) => spendItem(s, item))
    const [next, events] = useItem(battle, item)
    play(events, next)
  }
  const trade = (i) => { if (busy || !canSwap(battle, i)) return; const [next, events] = swapIn(battle, i); play(events, next) }
  const again = () => { const b = begin(); setBattle(b); setShown(b); setResult(null); setLine('再來一次') }
  const leave = () => (friend || raid ? close() : team ? swap('team', { at: team }) : swap('stages', { me: single, at: stage }))
  const next = () => swap('arena', team ? { team: team + 1 } : { stage: stage + 1, me: single })
  const items = Object.keys(ITEMS).filter((k) => game().items[k] > 0)
  const { element } = FIGHTERS[battle.me.pet]
  const edge = matchup(element, FIGHTERS[shown.foe.pet].element)
  const power = edge === STRONG ? '剋對手' : edge === WEAK ? '效果較差' : `${ELEMENTS[element].name}屬性`
  return (
    <section class="arena" role="dialog" aria-modal="true" aria-label="對戰" tabIndex={-1} ref={root}>
      <div class="arena-view" ref={view}>
        <canvas ref={canvas} aria-hidden="true" />
        <header>
          <button class="corner" aria-label="離開對戰" onClick={leave}><Pixel icon="CLOSE" size={2} /></button>
          <h1>{friend ? '練習賽' : raid ? '限時大魔王' : team ? teamName(team) : stageName(stage)}{foe.boss && <em>關主</em>}<small>第 {shown.turn}{foe.rule === 'LIMIT' && ' / 10'} 回合</small></h1>
          {friend ? <span class="corner" /> : <button class="corner" aria-label={bag ? '收起道具' : '道具'} aria-expanded={bag} disabled={busy || !canItem(battle) || !items.length} onClick={() => setBag(!bag)}><Pixel icon="BAG" size={2} /></button>}
        </header>
        {team && <div class="bench" role="group" aria-label="換人">{shown.bench.map((x, i) => (
          <button key={i} class={x.hp > 0 ? '' : 'out'} disabled={busy || !!result || !canSwap(battle, i)} aria-label={`換${nameOfMine(x.pet)}上場，體力 ${x.hp}`} onClick={() => trade(i)}>
            <span><Sprite pet={look(x.pet)} width={64} mine /></span><Pixel icon={FIGHTERS[x.pet].element} /><i style={{ width: `${(x.hp / x.max) * 100}%` }} />
          </button>
        ))}</div>}
        <div class="life foe">
          {team && <span class="pips" role="img" aria-label={`對手還有 ${[shown.foe, ...shown.foes].filter((x) => x.hp > 0).length} 隻`}>{Array.from({ length: TEAM_SIZE }, (_, i) => <i key={i} class={i < [shown.foe, ...shown.foes].filter((x) => x.hp > 0).length ? 'on' : ''} />)}</span>}
          <Life side={shown.foe} name={foeName} />
          <p class={`plan ${battle.next === 3 ? 'danger' : ''} ${result || busy || down ? 'gone' : ''}`}><Pixel icon={movePixel(battle.foe.pet, battle.next)} />準備放{moveName(battle.foe, battle.next)}</p>
        </div>
        <div class="life me"><Life side={shown.me} name={nameOfMine(pet)} /></div>
        <span class="orbs" role="img" aria-label={`能量 ${shown.me.energy}，最多 ${MAX_ENERGY}`}>{Array.from({ length: MAX_ENERGY }, (_, i) => <i key={i} class={i < shown.me.energy ? 'on' : ''} />)}</span>
      </div>
      <div class="arena-panel">
        {result ? <div class="result">
          <div class="won"><h2 class={result.win ? 'win' : ''}>{result.win ? '勝利' : result.late ? '時間到' : '再接再厲'}</h2>{result.win && !friend && !team && !raid && result.stars.map((on, i) => <Pixel key={i} icon="STAR" size={2} name={on ? 'on' : ''} />)}</div>
          <p>{result.win ? (raid ? (result.points ? `打贏大魔王，拿到 ${prizeOf(raid)}` : '又打贏大魔王了') : result.points ? `第一次過關，拿到 ${result.points} 點` : friend ? '贏了練習賽' : team ? '贏了這一隊' : '這關過了') : team ? '換個隊伍或順序，再來一次' : friend ? '換個屬性再試試看' : '換個屬性或絕招，再來一次'}</p>
          <div class="row2">{result.win && !friend && !raid && (team ? team < LAST_TEAM : stage < LAST_STAGE) ? <button class="key gold" onClick={next}>下一關</button> : <button class="key gold" onClick={again}>再打一次</button>}<button class="key" onClick={leave}>{friend ? '回大廳' : raid ? '離開' : team ? '換隊伍' : '回地圖'}</button></div>
        </div> : <>
          <p class="arena-line" role="status">{line}</p>
          <div class={busy ? 'hand away' : 'hand'} key={down ? 'bench' : bag ? 'bag' : `moves${battle.me.pet}`}>{down
            ? battle.bench.map((x, i) => x.hp > 0 && <BattleCard key={i} at={i} of={2} pet={x.pet} ult={0} field={FIGHTERS[x.pet].element.toLowerCase()} name={nameOfMine(x.pet)} text={`體力 ${x.hp}`} onClick={() => trade(i)} />)
            : bag
            ? items.map((k, i) => <BattleCard key={k} at={i} of={items.length} icon={k} field="grass" name={ITEMS[k].name} text={ITEMS[k].short} count={game().items[k]} onClick={() => use(k)} />)
            : [0, 1, 2, 3].map((i) => (
              <BattleCard key={i} at={i} of={4} icon={movePixel(battle.me.pet, i)} pet={i === 3 ? battle.me.pet : null} ult={battle.me.ult} name={moveName(battle.me, i)} cost={moveCost(battle.me, i)} played={played === i}
                field={i === 1 || i === 3 ? element.toLowerCase() : element === (i ? 'GRASS' : 'EARTH') ? 'water' : i ? 'grass' : 'earth'}
                text={i === 0 ? '回復能量' : i === 2 ? TRAITS[FIGHTERS[battle.me.pet].trait].short : power} off={!canUse(battle, i)} onClick={() => attack(i)} />
            ))}</div>
        </>}
      </div>
    </section>
  )
}
/** 一張手牌：場地當底圖，中間是圖示，絕招是角色特寫。左上角的水晶是要花的能量，道具是剩幾個。 */
function BattleCard({ at, of, icon, pet, ult, field, name, text, cost, count, played, off, chosen, locked, onClick }) {
  const mid = at - (of - 1) / 2
  return (
    <button class={`card3 ${pet ? 'ult' : ''} ${played ? 'played' : ''} ${chosen ? 'chosen' : ''} ${locked ? 'locked' : ''}`} aria-pressed={chosen} style={{ '--turn': `${mid * 2}deg`, '--drop': Math.abs(mid) ** 2 * 2 }} disabled={off} onClick={onClick}
      aria-label={`${name}，${text}，${count ? `有 ${count} 個` : cost === undefined ? '換上場' : cost ? `能量 ${cost}` : '不用能量'}`}>
      <span class={pet && ult === FINAL ? 'art rays' : 'art'} style={pet && ult === FINAL ? null : { backgroundImage: `url(mascot/field/${field}.png)` }}>{pet ? <><i class="cast" style={castStyle(look(pet), ult)} />{ULT_ICONS[ult] && <Pixel icon={ULT_ICONS[ult]} size={2} />}</> : <Pixel icon={icon} size={3} />}</span>
      <b class={name.length > 4 ? 'long' : ''}>{name}</b><small>{text}</small>
      {(count ?? cost) !== undefined && <em class={count ? 'count' : ''}>{count ?? cost}</em>}
    </button>
  )
}
/** 名字、屬性和體力。 */
function Life({ side, name }) {
  const hp = side.hp / side.max
  return <>
    <span><Pixel icon={FIGHTERS[side.pet].element} /><b>{name}</b>{side.hp}</span>
    <div class="hp" role="img" aria-label={`${ELEMENTS[FIGHTERS[side.pet].element].name}屬性，體力 ${side.hp} / ${side.max}`}><i class="ghost" style={{ width: `${hp * 100}%` }} /><i class={hp > 0.5 ? '' : hp > 0.2 ? 'mid' : 'low'} style={{ width: `${hp * 100}%` }} /></div>
  </>
}

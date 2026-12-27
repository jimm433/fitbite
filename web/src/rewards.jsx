// 「獎勵」：小任務拿到的點數，換自己訂的獎勵。
import { useState } from 'preact/hooks'
import { shortDate } from './body.jsx'
import { epochDay } from './domain.js'
import { COSTS, daysFor, earnedOn, IDEAS, PER_QUEST, pointsOf, redeem, removeReward, saveReward, startRewards, TITLE_MAX, undoRedeem } from './rewards.js'
import { get, set, useStore } from './store.js'
import { Bar, close, Field, Grid, notice, open, Page, Sheet } from './ui.jsx'

const current = () => get('rewards') ?? startRewards(epochDay(), get('quests'))
const change = (f) => set('rewards', f(current()))

export function RewardsPage() {
  useStore()
  const [limit, setLimit] = useState(5)
  const s = current()
  const points = pointsOf(s)
  const today = earnedOn(s, epochDay())
  const take = (r) => {
    change((x) => redeem(x, r.id, epochDay()))
    const done = current().redeemed.at(-1)
    if (done && !s.redeemed.some((x) => x.id === done.id)) notice(`換好「${r.title}」了，好好享受吧`, () => change((x) => undoRedeem(x, done.id)))
  }
  return (
    <Page title="獎勵">
      <div class="card hero-card"><p class="big-line"><b>{points}</b> 點{today > 0 && `，今天拿到 ${today} 點`}</p><small>完成一件小任務 {PER_QUEST} 點，當天全部完成再加 {PER_QUEST} 點。只看有沒有做到，不看吃多吃少。</small></div>
      {s.list.length === 0 ? <>
        <h3>想給自己什麼獎勵？</h3>
        <Grid label="獎勵" cols={2} options={IDEAS.map((t) => [t, t])} selected={() => false} onPick={(title) => open('reward', { title })} />
        <button class="btn" onClick={() => open('reward')}>自己寫一個</button>
      </> : <>
        <div class="card list">{[...s.list].sort((a, b) => a.cost - b.cost).map((r) => (
          <div class="reward" key={r.id}>
            <button aria-label={`修改 ${r.title}`} onClick={() => open('reward', r)}><b>{r.title}</b><Bar value={points / r.cost} /><small>{r.cost} 點{points < r.cost && `，還差 ${r.cost - points} 點`}</small></button>
            {points >= r.cost && <button class="points" aria-label={`兌換 ${r.title}`} onClick={() => take(r)}>兌換</button>}
          </div>
        ))}</div>
        <button class="btn soft" onClick={() => open('reward')}>新增獎勵</button>
      </>}
      {s.redeemed.length > 0 && <>
        <h2 class="label">換過的獎勵</h2>
        <div class="card list">{[...s.redeemed].reverse().slice(0, limit).map((r) => <div class="row static" key={r.id}><span class="row-text"><b>{r.title}</b><small>{shortDate(r.day)}</small></span><small>{r.cost} 點</small></div>)}</div>
        {s.redeemed.length > limit && <button class="btn soft" onClick={() => setLimit(limit + 20)}>看更早的</button>}
      </>}
    </Page>
  )
}

export function RewardSheet({ id = null, title: first = '', cost: was = COSTS[0] }) {
  const [title, setTitle] = useState(first)
  const [cost, setCost] = useState(was)
  const save = () => { change((s) => saveReward(s, id, title, cost)); close() }
  const remove = () => {
    const before = current().list
    change((s) => removeReward(s, id))
    close()
    notice(`已刪除「${first}」`, () => change((s) => ({ ...s, list: before })))
  }
  return (
    <Sheet title={id == null ? '新增獎勵' : '修改獎勵'} footer={<><button class="btn" disabled={!title.trim()} onClick={save}>儲存</button>{id != null && <button class="btn soft" onClick={remove}>刪除這個獎勵</button>}</>}>
      <Field label="獎勵" placeholder="例如：看一場電影" maxLength={TITLE_MAX} value={title} onInput={setTitle} />
      <h3>要存幾點</h3>
      <Grid label="要存幾點" cols={4} options={COSTS.map((c) => [c, `${c} 點`])} selected={(c) => c === cost} onPick={setCost} />
      <p class="soft-text">每天都完成小任務的話，大約 {daysFor(cost)} 天。</p>
    </Sheet>
  )
}

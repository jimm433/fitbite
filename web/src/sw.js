// 離線也能打開：程式與食物資料先存好，寵物圖看過就留著。
const CACHE = `fitbite-${__VERSION__}`
const MASCOT = 'fitbite-mascot-1'
const SHELL = __SHELL__

self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(SHELL.map((u) => new Request(u, { cache: 'reload' })))).then(() => self.skipWaiting()))
})
self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys()
    .then((keys) => Promise.all(keys.filter((k) => k.startsWith('fitbite-') && k !== CACHE && k !== MASCOT).map((k) => caches.delete(k))))
    .then(() => self.clients.claim()))
})
self.addEventListener('fetch', (e) => {
  const url = new URL(e.request.url)
  if (e.request.method !== 'GET' || !url.href.startsWith(self.registration.scope)) return
  // 官方活動要拿最新的，拿不到時程式會用上次讀到的。
  if (url.pathname.endsWith('/events.json')) return
  if (e.request.mode === 'navigate') e.respondWith(page(e.request))
  else e.respondWith(cached(e.request, url.pathname.includes('/mascot/') ? MASCOT : CACHE))
})
// ---- 即時通知 ----
const SAY = __SAY__
self.addEventListener('push', (e) => {
  const d = e.data?.json()?.data
  if (d) e.waitUntil(tell(d))
})
async function tell({ chat, who, group, text, type }) {
  const said = type ? SAY[type] ?? '跟你互動了一下' : /^〔貼圖:/.test(text) ? '傳了一張貼圖' : text
  // iPhone 規定收到就一定要顯示；正開著 FitBite 的話，顯示後馬上收掉。
  await self.registration.showNotification(group ?? who, { body: group ? `${who}：${said}` : said, tag: chat, renotify: true, icon: 'icon-192.png', data: { chat } })
  const pages = await self.clients.matchAll({ type: 'window' })
  if (pages.some((c) => c.focused)) for (const n of await self.registration.getNotifications({ tag: chat })) n.close()
}
self.addEventListener('notificationclick', (e) => {
  e.notification.close()
  const { chat } = e.notification.data
  e.waitUntil(self.clients.matchAll({ type: 'window' }).then(async ([page]) => {
    if (!page) return self.clients.openWindow(`./?chat=${encodeURIComponent(chat)}`)
    await page.focus()
    page.postMessage({ chat })
  }))
})

/** 開頁面先拿最新的；3 秒內拿不到就用存好的。 */
async function page(request) {
  const saved = await caches.match('./', { cacheName: CACHE })
  const fresh = fetch(request).then((r) => (r.ok ? r : saved ?? r))
  if (!saved) return fresh
  return Promise.race([fresh.catch(() => saved), new Promise((r) => setTimeout(r, 3000, saved))]).then((r) => r.clone())
}
async function cached(request, name) {
  const hit = await caches.match(request)
  if (hit) return hit
  const response = await fetch(request)
  if (response.ok) (await caches.open(name)).put(request, response.clone())
  return response
}

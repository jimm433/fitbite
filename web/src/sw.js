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
  if (e.request.mode === 'navigate') e.respondWith(page(e.request))
  else e.respondWith(cached(e.request, url.pathname.includes('/mascot/') ? MASCOT : CACHE))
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

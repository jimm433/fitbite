// 身體照片：只放在這支手機的 IndexedDB，不上傳，也不在備份檔裡。
const MAX_SIDE = 1280
const open = () => new Promise((resolve, reject) => {
  const r = indexedDB.open('fitbite-photos', 1)
  r.onupgradeneeded = () => r.result.createObjectStore('photos', { keyPath: 'id' })
  r.onsuccess = () => resolve(r.result)
  r.onerror = () => reject(r.error)
})
async function run(mode, action) {
  const db = await open()
  try {
    return await new Promise((resolve, reject) => {
      const t = db.transaction('photos', mode)
      const r = action(t.objectStore('photos'))
      t.oncomplete = () => resolve(r.result)
      t.onerror = t.onabort = () => reject(t.error)
    })
  } finally { db.close() }
}
/** 由舊到新。圖片存成位元組，舊版 iOS 存 Blob 會出錯。 */
export const listPhotos = async () => (await run('readonly', (s) => s.getAll())).sort((a, b) => a.day - b.day || a.at - b.at)
export const deletePhoto = (id) => run('readwrite', (s) => s.delete(id))
export const clearPhotos = () => run('readwrite', (s) => s.clear())
/** 縮小後重新編碼，拍攝地點等資訊會一起拿掉。 */
export async function addPhoto(file, { id, day, kg }) {
  const url = URL.createObjectURL(file)
  try {
    const img = new Image()
    img.src = url
    await img.decode()
    const f = Math.min(1, MAX_SIDE / Math.max(img.naturalWidth, img.naturalHeight))
    const canvas = Object.assign(document.createElement('canvas'), { width: Math.round(img.naturalWidth * f), height: Math.round(img.naturalHeight * f) })
    canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height)
    const blob = await new Promise((r) => canvas.toBlob(r, 'image/jpeg', 0.85))
    const bytes = await blob.arrayBuffer()
    await run('readwrite', (s) => s.put({ id, day, kg, bytes, at: Date.now() }))
  } finally { URL.revokeObjectURL(url) }
}

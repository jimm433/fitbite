import { useEffect, useRef, useState } from 'preact/hooks'
import { dayToDate, epochDay, newId } from './domain.js'
import { addPhoto, deletePhoto, listPhotos } from './photos.js'
import { get } from './store.js'
import { close, notice, open, Page, Sheet } from './ui.jsx'

const caption = (p) => `${dayToDate(p.day).toLocaleDateString('zh-TW')}${p.kg ? ` · ${p.kg.toFixed(1)} kg` : ''}`
/** 照片的網址用完要收掉，不然會一直佔記憶體。 */
function Photo({ photo }) {
  const [url, setUrl] = useState(null)
  useEffect(() => { const u = URL.createObjectURL(new Blob([photo.bytes], { type: 'image/jpeg' })); setUrl(u); return () => URL.revokeObjectURL(u) }, [photo.id])
  return url && <img src={url} alt={`${caption(photo)} 的照片`} />
}
export function PhotosPage() {
  const [photos, setPhotos] = useState(null)
  const camera = useRef()
  const album = useRef()
  const load = () => listPhotos().then(setPhotos, () => { setPhotos([]); notice('照片讀不出來，請重新打開再試') })
  useEffect(() => { load() }, [])
  const add = async (e) => {
    const [file] = e.currentTarget.files
    e.currentTarget.value = ''
    if (!file) return
    const day = epochDay()
    try { await addPhoto(file, { id: newId(), day, kg: get('weights')[day] ?? null }); notice('存好了') } catch { notice('這張照片存不進去，換一張試試') }
    load()
  }
  const cell = (p) => <button class="photo" key={p.id} onClick={() => open('photo', { photo: p, onDelete: load })}><Photo photo={p} /><small>{caption(p)}</small></button>
  const [first, last] = [photos?.[0], photos?.at(-1)]
  return (
    <Page title="身體照片">
      <p class="soft-text">照片只存在這支手機的 FitBite 裡，不會進相簿、不會上傳，也不在備份檔裡；移除 FitBite 就會一起刪除。</p>
      <div class="row2"><button class="btn" onClick={() => camera.current.click()}>拍一張</button><button class="btn soft" onClick={() => album.current.click()}>從相簿選</button></div>
      <input ref={camera} type="file" accept="image/*" capture="environment" hidden onChange={add} /><input ref={album} type="file" accept="image/*" hidden onChange={add} />
      {photos?.length > 1 && <><h3>最早和最近{last.day > first.day && `，相隔 ${last.day - first.day} 天`}</h3><div class="photos">{cell(first)}{cell(last)}</div></>}
      {photos?.length > 0 ? <><h3>全部</h3><div class="photos">{[...photos].reverse().map(cell)}</div></>
        : photos && <p class="soft-text">每 2～4 週拍一張，同樣的角度和光線最好比較。體重沒動的時候，照片常常看得出變化。</p>}
    </Page>
  )
}
export function PhotoSheet({ photo, onDelete }) {
  const [sure, setSure] = useState(false)
  const remove = async () => { try { await deletePhoto(photo.id) } catch { notice('沒有刪掉，請再試一次'); return } close(); onDelete(); notice('已刪除照片') }
  return (
    <Sheet title={caption(photo)} footer={sure ? <><p class="soft-text">刪除後沒辦法找回來。</p><div class="row2"><button class="btn soft" onClick={() => setSure(false)}>取消</button><button class="btn" onClick={remove}>刪除</button></div></> : <button class="btn soft" onClick={() => setSure(true)}>刪除這張照片</button>}>
      <div class="photo-full"><Photo photo={photo} /></div>
    </Sheet>
  )
}

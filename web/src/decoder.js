// iPhone 的 Safari 沒有內建條碼辨識，用 ZXing 在手機上認；要掃的時候才下載。
import { prepareZXingModule, readBarcodes } from 'zxing-wasm/reader'
import wasm from 'zxing-wasm/reader/zxing_reader.wasm'

export const ready = () => prepareZXingModule({ overrides: { locateFile: () => new URL(wasm, import.meta.url).href }, fireImmediately: true })
export async function decode(image) {
  const [hit] = await readBarcodes(image, { formats: ['EAN13', 'EAN8', 'UPCA'], maxNumberOfSymbols: 1 })
  return hit?.text ?? null
}

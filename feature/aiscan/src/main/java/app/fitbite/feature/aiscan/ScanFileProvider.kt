package app.fitbite.feature.aiscan

import androidx.core.content.FileProvider

/** 拍照暫存用。另外取名，才不會和匯出功能的 FileProvider 在 manifest 合併時衝突。 */
class ScanFileProvider : FileProvider(R.xml.scan_paths)

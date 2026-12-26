package app.fitbite

import android.app.backup.BackupAgent
import android.app.backup.BackupDataInput
import android.app.backup.BackupDataOutput
import android.app.backup.FullBackupDataOutput
import android.os.ParcelFileDescriptor
import app.fitbite.core.data.CloudBackupStore

/**
 * 系統的 Google 雲端備份。預設什麼都不送，使用者在「我的 → 資料」打開才備份；
 * 換手機的直接搬移（不經過雲端）不受這個開關影響。
 *
 * 備份時系統不會建立 FitBiteApplication，這裡只能讀設定檔，不能碰資料庫。
 */
class FitBiteBackupAgent : BackupAgent() {

    override fun onFullBackup(data: FullBackupDataOutput) {
        val direct = data.transportFlags and FLAG_DEVICE_TO_DEVICE_TRANSFER != 0
        if (direct || CloudBackupStore.isEnabled(this)) super.onFullBackup(data)
    }

    // 只用完整備份，鍵值備份不需要做事。
    override fun onBackup(old: ParcelFileDescriptor?, data: BackupDataOutput?, new: ParcelFileDescriptor?) = Unit

    override fun onRestore(data: BackupDataInput?, appVersionCode: Int, new: ParcelFileDescriptor?) = Unit
}

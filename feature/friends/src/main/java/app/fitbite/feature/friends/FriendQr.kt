package app.fitbite.feature.friends

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import app.fitbite.core.domain.FriendCode
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.ScanOptions

/** 掃描朋友 QR code 的設定。 */
internal fun friendScanOptions(): ScanOptions = ScanOptions()
    .setDesiredBarcodeFormats(ScanOptions.QR_CODE)
    .setPrompt("對準朋友 FitBite 裡的 QR code")
    .setBeepEnabled(false)
    .setOrientationLocked(false)

/** 面對面加好友：顯示我的代碼 QR code。 */
@Composable
internal fun MyQrDialog(code: String, onDismiss: () -> Unit) {
    val matrix = remember(code) {
        QRCodeWriter().encode(
            FriendCode.qrPayload(code),
            BarcodeFormat.QR_CODE,
            0,
            0,
            mapOf(EncodeHintType.MARGIN to 1),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("讓朋友掃這個") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // QR code 一律白底黑點，深色模式也掃得到。
                Box(modifier = Modifier.background(Color.White).padding(12.dp)) {
                    QrImage(matrix, Modifier.size(220.dp))
                }
                Text(
                    "朋友在「好友」分頁點右上角的加好友，再點「掃描 QR code」就能送出邀請。代碼：${code.chunked(3).joinToString(" ")}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("完成") } },
    )
}

@Composable
private fun QrImage(matrix: BitMatrix, modifier: Modifier) {
    Canvas(modifier = modifier) {
        val cell = size.width / matrix.width
        for (y in 0 until matrix.height) {
            for (x in 0 until matrix.width) {
                if (matrix[x, y]) {
                    drawRect(Color.Black, topLeft = Offset(x * cell, y * cell), size = Size(cell + 0.5f, cell + 0.5f))
                }
            }
        }
    }
}

package app.fitbite.feature.friends

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val HELP = listOf(
    "第一個好友" to "你的夥伴一開始就在好友清單裡，摸摸牠會增加親密度。牠不算進好友人數。",
    "加好友" to "把你的好友代碼或 QR code 給朋友，對方送出邀請後你會收到通知。",
    "朋友看得到什麼" to "連續記錄天數、今天有沒有記錄、夥伴等級、喝水有沒有達標、每日小任務有沒有完成，還有你自己分享的心情、餐點名稱、今日一問、生日（只有月日）、這週的小目標和最近的徽章。體重和熱量永遠不會分享。",
    "互動" to "好友卡上會放現在最適合的一兩個互動，例如生日祝福、提醒記錄或說晚安。想做別的，點好友卡打開對方的頁面，裡面分成打氣、關心、一起吃、一起動四類。同一種互動每天可以送一次。",
    "一次跟大家互動" to "好友清單上方可以一次跟好幾位好友打招呼、提醒記錄或加油。選了分組，就只會送給那一組。",
    "回覆好友" to "收到的互動可以在「今天」分頁、通知或首頁直接回覆，也可以一次全部回覆。",
    "聊天" to "在好友卡按「聊天」就能留言，也能傳夥伴貼圖。長按自己的留言可以收回。",
    "挑戰" to "在「挑戰」分頁約好友一起連續記錄、喝水、規律三餐、好好吃早餐或走路，大家的進度都看得到。不想繼續可以按「退出」。",
    "這週的小目標" to "選一個這週想培養的小習慣，好友看得到，也可以跟你選一樣的。下週一會自動清掉。",
    "通知太多？" to "按你名字右邊的齒輪，在「好友通知」可以關掉不想收的類別、讓今天先安靜，或打開夜間勿擾。只想安靜一位好友，就在對方的頁面打開「靜音」。",
    "只有你看得到" to "暱稱、備註、分組、置頂和靜音都只存在你的手機，朋友不會知道。",
    "想休息一下" to "按你名字右邊的齒輪，打開「暫停分享」，朋友只會看到你的名稱和夥伴，挑戰也不會打勾。",
)

/** 好友功能的玩法說明。 */
@Composable
internal fun FriendsHelpDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("好友玩法") },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                HELP.forEach { (title, body) ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } },
    )
}

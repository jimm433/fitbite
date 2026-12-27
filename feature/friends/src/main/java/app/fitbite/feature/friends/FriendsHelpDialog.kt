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
    "第一個好友" to "你的夥伴一開始就在好友清單裡，點牠就到夥伴的頁面。牠不算進好友人數。",
    "加好友" to "點右上角的加好友，把你的代碼或 QR code 給朋友，或輸入朋友給你的代碼。對方接受後就會出現在清單裡。",
    "朋友看得到什麼" to "連續記錄天數、今天有沒有記錄、夥伴等級、喝水有沒有達標、每日小任務有沒有完成，還有你自己分享的心情、餐點名稱、今日一問、生日（只有月日）、這週的小目標和最近的徽章。體重和熱量永遠不會分享。",
    "互動" to "點好友打開你們的對話，下面會放現在最適合的一兩個互動，例如生日祝福、提醒記錄或說晚安。想做別的就點笑臉，裡面分成打氣、關心、一起吃、一起動和貼圖。同一種互動每天可以送一次。",
    "一次跟大家互動" to "點清單下面的「大家的今天」，可以一次跟好幾位好友打招呼、提醒記錄或加油。選了分組，就只會送給那一組。",
    "回覆好友" to "收到的互動會出現在你們的對話裡，直接按下面的按鈕就能回。在通知或首頁也可以回覆。",
    "聊天" to "留言和互動照時間排在同一個對話裡。長按自己的留言可以收回，長按收到的互動可以刪掉。對方看過後，你的留言旁邊會寫「已讀」；你開著「暫停分享」時，不會讓對方看到你讀了沒。",
    "群組" to "好友有兩位以上時，清單最下面可以建立群組，最多 10 人。每個人都能改名稱、加自己的好友進來，也能自己退出。",
    "火花" to "你和好友同一天都有傳留言、貼圖或互動，就算一天。連續 3 天名字旁邊會出現火花和天數，今天續上了是橘色，還沒續是灰色。有一天沒互傳就會熄掉。",
    "挑戰" to "在好友頁下面的「一起挑戰」約好友一起連續記錄、喝水、規律三餐、好好吃早餐或走路，大家的進度都看得到。不想繼續可以按「退出」。",
    "這週的小目標" to "按好友頁右上角的齒輪，選一個這週想培養的小習慣，好友看得到，也可以跟你選一樣的。下週一會自動清掉。",
    "通知太多？" to "按好友頁右上角的齒輪，在「好友通知」可以關掉不想收的類別、讓今天先安靜，或打開夜間勿擾。只想安靜一位好友，就打開對話、點上面的名字，再打開「靜音」。",
    "只有你看得到" to "暱稱、備註、分組、置頂和靜音都只存在你的手機，朋友不會知道。",
    "想休息一下" to "按好友頁右上角的齒輪，打開「暫停分享」，朋友只會看到你的名稱和夥伴，挑戰也不會打勾。",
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

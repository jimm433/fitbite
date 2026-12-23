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
    "加好友" to "把你的好友代碼或 QR code 給朋友，對方送出邀請後你會收到通知，只有一個邀請時可以直接在通知上按「接受」。對方接受你的邀請時也會通知你，能直接「打招呼」。",
    "朋友看得到什麼" to "連續記錄天數、今天有沒有記錄、卡卡等級、喝水有沒有達標，還有你自己按分享的心情、餐點名稱、今日一問、生日（只有月日）和最近解鎖的徽章名稱。體重和熱量永遠不會分享。",
    "互動" to "在好友卡上送加油、戳一下、喝水提醒、擊掌、抱抱；對方心情很棒時可以「一起開心」，說好餓時可以提醒「好好吃一餐」；對方分享了餐點或回答，還能按讚。收到互動可以在通知上或首頁的來訪橫幅直接「回謝」；被戳一下的通知能直接「去記錄」，被提醒喝水的通知能直接記「喝了一杯」。好友卡的「⋮」還能推薦食物、送點心給夥伴、預約明天早上叫對方吃早餐、送今天的打氣句。你們今天都喝水達標時，可以互相「乾杯」。好友再記錄一天就到連續里程碑時，會多一顆「快到了」可以幫忙加油，晚上 7 點的提醒通知只有一位時也能直接加油；上午 10 點到中午可以「揪午餐」，傍晚 5 點到 8 點可以「揪晚餐」，晚上 9 點後可以「說晚安」（對方說累了的話 7 點就可以），週末白天可以「揪散步」，週日下午可以「謝謝這週」，好友解鎖新徽章當天可以送「恭喜徽章」。好一陣子沒互動的好友，好友卡會提醒你，還能一鍵「打招呼」。「⋮」裡的「我們的小檔案」可以看你們成為好友幾天、一起記錄了多久，還能「分享給對方」（備註不會被分享），上次互動是幾天前、一起參加過幾個挑戰，紀念日快到時也會倒數。好友隔了幾天又回來記錄時，會收到「回來記錄了」通知，可以直接「歡迎回來」，動態、聊天和好友小工具（名字旁的 👋）也會提醒你歡迎對方（不會提到對方空了幾天）。每週三晚上，如果有好友好一陣子沒互動，會提醒你打聲招呼（只有一位時，通知上就能直接「打招呼」）。「⋮」也可以直接「約對方一起挑戰」。好友分頁的圖示上會顯示還沒看的互動數，「我的卡片」會告訴你今天送出幾次關心。",
    "聊天" to "好友卡的「聊天」可以留言，聊天視窗上方會顯示對方今天的狀態，快速回覆會依時間和好友的心情換句子（好友喝水達標、拿到新徽章、到連續記錄里程碑或差一天、隔了幾天回來記錄、紀念日當天或前一天也會有對應的一句）；有新留言時按鈕會標「新留言」，通知上也能直接回覆；點某位好友的留言或互動通知、或在好友小工具點對方那一行，都會直接打開跟對方的聊天。你幫好友寫的備註也會顯示在聊天視窗上方，只有你看得到。長按自己的留言可以收回，按「🐾 貼圖」可以傳會動的夥伴貼圖。",
    "生日" to "在我的卡片「⋮」設定生日，好友生日前一週會看到提醒，前一晚 8 點和當天早上都會收到通知（只有一位壽星時，前一晚的通知能直接「預祝生日」、點開就是跟對方的聊天，當天的通知能直接送生日快樂），可以送「生日快樂」。好友生日前 1–3 天可以先「預祝生日」，好友小工具上名字旁也會出現 🎁。",
    "這週的小目標" to "在我的卡片選一個這週想培養的小習慣（喝夠水、三餐都記錄、多吃蔬菜、好好吃早餐、走走路、早點睡），好友卡會顯示，好友可以按「小目標加油」，聊天也有對應的快速回覆，好友小工具寬版會顯示圖示。好友設定時你會收到通知；選得跟你一樣時動態會整週提醒你們互相打氣，好友卡「⋮」也能一鍵「跟對方一起」設一樣的。我的卡片會告訴你這週有幾位好友幫你加油，幫好友加油 3 次能拿到「小目標啦啦隊」徽章。只能從這些習慣挑，下週一會自動清掉。",
    "挑戰" to "在「挑戰」分頁約好友一起連續記錄、喝水、規律三餐、好好吃早餐或走路，大家的進度都看得到，結束後可以「再約一次」。收到挑戰邀請的通知可以直接回邀請的人「一起加油」，全員完成當天或挑戰結束時，通知上能一鍵跟大家擊掌。也可以在好友卡「⋮」直接「約對方一起挑戰」。挑戰最後一天會標「最後一天 💪」，早上也會提醒你一起撐完；晚上的挑戰提醒和一起記錄快斷的通知，可以直接「去記錄」或「喝了一杯」。",
    "一起記錄" to "你和好友同一天都有記錄，就會累積「你們一起記錄 N 天」，還有專屬徽章；到 3、7、14 天這些里程碑時會收到通知，只有一位時可以直接「擊掌」。每天互相送或收到互動，好友卡會顯示「你們連續 N 天有互動」。今日一問回答跟好友一樣時，動態也會特別標出來。我的卡片會顯示這週最常互動的好友，以及這 7 天最常關心你的人。好友今天記了而你還沒記時，動態會提醒你記一下好延續一起記錄的天數，晚上 8 點後還沒記也會通知一次。成為好友第 7、30、100 天或滿週年的前一晚和當天早上都會通知你（只有一位時，通知上就能直接送紀念日快樂），小工具也會顯示 🎉；成為好友滿 30 天、100 天還有徽章。",
    "只有你看得到" to "暱稱、備註、分組、置頂、排序都只存在你的手機，朋友不會知道。好友卡「⋮」可以把好友分成家人、朋友、同事、同學，清單上方就能依分組篩選；選了分組會看到這組今天幾位記錄了，也能一次提醒這組還沒記錄的人、邀還沒喝夠水的人一起喝水、幫今天記錄的人加油，或約整組一起挑戰；某組全員都記錄的那天會收到「全員到齊」通知，通知上能一鍵幫大家加油，還能拿到同名徽章。好友卡「⋮」可以寫備註（例如不吃辣），會顯示在「我們的小檔案」；排序選「好久沒聊」可以找出最久沒互動的好友，選「老朋友」則是認識最久的排前面。",
    "想休息一下" to "我的卡片右上角可以「暫停分享我的狀態」，朋友只會看到你在休息。",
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

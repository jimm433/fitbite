package app.fitbite.feature.friends

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Badge
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.ChatSticker
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.PetFriend
import app.fitbite.core.domain.Spark
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Mascot
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val LoggedGreen = Color(0xFF2E9E5B)
private val UnreadRed = Color(0xFFD93025)
private val SparkOrange = Color(0xFFF26B1D)
private val Clock = DateTimeFormatter.ofPattern("HH:mm")
private val MonthDay = DateTimeFormatter.ofPattern("M/d")

internal fun mascotOf(key: String?): Mascot = Mascot.entries.firstOrNull { it.name == key } ?: Mascot.KAKA

private fun localTime(millis: Long) = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())

/** 幾點幾分。 */
internal fun clockTime(millis: Long): String = localTime(millis).format(Clock)

/** 今天寫幾點，之前寫日期。 */
private fun shortTime(millis: Long): String =
    localTime(millis).let { if (it.toLocalDate() == LocalDate.now()) it.format(Clock) else it.format(MonthDay) }

/** 圓形頭像；[done] 是今天記錄了，右下角有綠色勾勾。 */
@Composable
internal fun FriendAvatar(mascot: Mascot, modifier: Modifier = Modifier, size: Dp = 52.dp, done: Boolean = false) {
    Box(modifier.size(size)) {
        Image(
            painterResource(mascotPortrait(mascot)),
            contentDescription = null,
            modifier = Modifier.size(size).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer),
        )
        if (done) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .background(LoggedGreen, CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Check, contentDescription = "今天記錄了", modifier = Modifier.size(11.dp), tint = Color.White)
            }
        }
    }
}

/** 名字後面接火花：今天續上了是橘色，還沒續是灰色。 */
@Composable
internal fun NameWithSpark(name: String, spark: Spark?) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(name, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (spark?.shown == true) {
            Row(
                Modifier.clearAndSetSemantics { contentDescription = "火花 ${spark.days} 天，${spark.hint}" },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                FitIcon(FitIcons.FlameFill, Modifier.size(18.dp), tint = if (spark.lit) SparkOrange else colors.onSurfaceVariant.copy(alpha = 0.6f))
                Text("${spark.days}", style = MaterialTheme.typography.labelLarge, color = if (spark.lit) colors.onSurface else colors.onSurfaceVariant)
            }
        }
    }
}

/** 清單裡的一個人：頭像、名字、一行字，右邊放時間或按鈕。 */
@Composable
private fun PersonRow(
    /** null 是群組。 */
    mascot: Mascot?,
    name: String,
    line: String?,
    onClick: (() -> Unit)?,
    done: Boolean = false,
    strong: Boolean = false,
    spark: Spark? = null,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 76.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (mascot != null) FriendAvatar(mascot, done = done) else GroupAvatar()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            NameWithSpark(name, spark)
            if (line != null) {
                Text(
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (strong) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (strong) FontWeight.SemiBold else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing()
    }
}

/** 一位好友；有新的留言或互動時字會變粗，右邊有數字。 */
@Composable
internal fun FriendRow(friend: FriendStatus, today: Long, news: FriendNews?, unread: Int, spark: Spark?, onClick: () -> Unit) {
    val recent = news?.takeIf { unread > 0 || FriendTimeline.isRecent(it, System.currentTimeMillis()) }
    PersonRow(
        mascot = mascotOf(friend.mascot),
        name = friend.name,
        line = recent?.text ?: friend.summary(today),
        onClick = onClick,
        done = !friend.paused && friend.loggedOn(today),
        strong = unread > 0,
        spark = spark,
    ) {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            recent?.let {
                Text(shortTime(it.atMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (unread > 0) {
                Badge(containerColor = UnreadRed, contentColor = Color.White) { Text("$unread", style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

/** 每個人預設都有一位好友：自己的夥伴。 */
@Composable
internal fun PetRow(pet: PetFriend, onClick: () -> Unit) {
    PersonRow(pet.mascot, pet.mascot.nameZh, pet.line, onClick) {
        Text("你的夥伴", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 自己送出、還在等對方接受的邀請。 */
@Composable
internal fun OutgoingRow(friendship: Friendship, busy: Boolean, onCancel: () -> Unit) {
    PersonRow(Mascot.KAKA, friendship.otherName, "邀請送出了，等對方接受", onClick = null) {
        PillButton("取消", onCancel, enabled = !busy)
    }
}

/** 群組的圓形圖示。 */
@Composable
internal fun GroupAvatar(modifier: Modifier = Modifier, size: Dp = 52.dp) {
    val brand = LocalBrandPalette.current
    Box(modifier.size(size).background(brand.badge, CircleShape), contentAlignment = Alignment.Center) {
        FitIcon(FitIcons.UsersThree, Modifier.size(size * 0.54f), tint = brand.onBadge)
    }
}

/** 一個群組；最後一則留言前面寫是誰說的。 */
@Composable
internal fun GroupRow(group: FriendGroup, last: ChatMessage?, senderName: String, unread: Boolean, onClick: () -> Unit) {
    PersonRow(
        mascot = null,
        name = "${group.name}（${group.members.size}）",
        line = last?.let { "$senderName：${ChatSticker.preview(it.text)}" } ?: "還沒有人說話",
        onClick = onClick,
        strong = unread,
    ) {
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            last?.let {
                Text(shortTime(it.createdAtMillis), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (unread) Badge(containerColor = UnreadRed, contentColor = Color.White) { Text("新", style = MaterialTheme.typography.labelMedium) }
        }
    }
}

/** 群組裡的一個人。 */
@Composable
internal fun MemberRow(name: String, mascot: Mascot, trailing: @Composable () -> Unit = {}) =
    PersonRow(mascot, name, line = null, onClick = null, trailing = trailing)

/** 可以勾選的好友。 */
@Composable
internal fun PickRow(friend: FriendStatus, picked: Boolean, enabled: Boolean, onToggle: () -> Unit) {
    PersonRow(mascotOf(friend.mascot), friend.name, line = null, onClick = if (enabled) onToggle else null) {
        Checkbox(checked = picked, onCheckedChange = { onToggle() }, enabled = enabled)
    }
}

/** 對齊名字開頭的細線。 */
@Composable
internal fun PersonDivider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 80.dp, end = 16.dp))
}

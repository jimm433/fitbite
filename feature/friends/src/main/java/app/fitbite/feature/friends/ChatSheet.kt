package app.fitbite.feature.friends

import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.TextButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.domain.ChatQuickLines
import app.fitbite.core.domain.ChatSticker
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.domain.FriendStatus
import kotlinx.coroutines.launch

/** 和一位好友的留言板。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChatSheet(
    friendUid: String,
    friendName: String,
    onDismiss: () -> Unit,
    onError: (String) -> Unit,
    friend: FriendStatus? = null,
    lastInteraction: Long? = null,
    myWeekGoal: app.fitbite.core.domain.WeekGoal? = null,
    challenges: List<app.fitbite.core.domain.Challenge> = emptyList(),
    myAnswer: String? = null,
    myMood: app.fitbite.core.domain.Mood? = null,
    receivedToday: List<app.fitbite.core.domain.FriendInteraction> = emptyList(),
    myMeals: List<String> = emptyList(),
    mutualDays: Int = 0,
    mutualStreak: Int = 0,
) {
    val context = LocalContext.current
    val repo = remember { FriendsRepository.getInstance(context) }
    val messages by remember(friendUid) { repo.messages(friendUid) }.collectAsStateWithLifecycle(initialValue = emptyList())
    var text by rememberSaveable { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var unsending by remember { mutableStateOf<ChatMessage?>(null) }
    var showStickers by rememberSaveable { mutableStateOf(false) }
    val myPet by remember { MascotRepository.getInstance(context).preference }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(messages.size) {
        ChatReadState.markRead(context, friendUid)
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    val send: (String) -> Unit = { body ->
        if (!sending && body.isNotBlank()) {
            sending = true
            scope.launch {
                try {
                    repo.sendMessage(friendUid, body)
                    if (ChatSticker.parse(body) != null) app.fitbite.core.data.SocialStats.recordSent(context, "STICKER")
                    if (body in ChatQuickLines.REACTIONS) app.fitbite.core.data.SocialStats.recordSent(context, "EMOJI_REPLY")
                    if (body == text) text = ""
                } catch (e: FriendError) {
                    onError(e.message ?: "送出失敗")
                } catch (_: Exception) {
                    onError("連線失敗，請稍後再試")
                } finally {
                    sending = false
                }
            }
        }
    }

    unsending?.let { m ->
        AlertDialog(
            onDismissRequest = { unsending = null },
            title = { Text("收回這則留言？") },
            text = { Text("「${ChatSticker.preview(m.text).take(40)}」會從你們兩人的聊天裡刪掉。") },
            confirmButton = {
                TextButton(onClick = {
                    unsending = null
                    scope.launch {
                        try {
                            repo.unsendMessage(friendUid, m.id)
                        } catch (_: Exception) {
                            onError("收回失敗，請稍後再試")
                        }
                    }
                }) { Text("收回") }
            },
            dismissButton = { TextButton(onClick = { unsending = null }) { Text("取消") } },
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("和 $friendName 聊聊", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 8.dp))
            friend?.let { f ->
                val today = remember { java.time.LocalDate.now().toEpochDay() }
                Text(
                    f.summary(today),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            val note = remember(friendUid) { app.fitbite.core.data.FriendNotes.get(context, friendUid) }
            app.fitbite.core.domain.FriendNote.line(note)?.let {
                Text(
                    "$it（只有你看得到）",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (messages.isEmpty()) {
                    item {
                        Text(
                            "還沒有留言，打個招呼吧！",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
                items(messages, key = { it.id }) { m -> Bubble(m, onLongPress = { if (m.mine) unsending = m }) }
            }
            val quick = remember(friend, lastInteraction, myWeekGoal, challenges, myAnswer, myMood, receivedToday, myMeals, mutualDays, mutualStreak) {
                val now = java.time.LocalDateTime.now()
                val day = now.toLocalDate().toEpochDay()
                val back = friend?.uid?.let { it in app.fitbite.core.data.WelcomeBackDays.today(context, day) } == true
                ChatQuickLines.forFriend(friend, day, now.hour, lastInteraction, welcomedBack = back, myWeekGoal = myWeekGoal, challenges = challenges, myAnswer = myAnswer, myMood = myMood, receivedToday = receivedToday, myMeals = myMeals, mutualDays = mutualDays, mutualStreak = mutualStreak,
                    myQuestsDone = day in app.fitbite.core.data.SocialStats.questCompleteDays(context))
            }
            val pet = myPet?.takeIf { it.visible }
            if (showStickers && pet != null) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChatSticker.choices) { action ->
                        MascotAnimation(
                            pet.mascot,
                            action,
                            modifier = Modifier
                                .size(64.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                                .clickable(enabled = !sending) {
                                    send(ChatSticker.encode(pet.mascot, action))
                                    showStickers = false
                                }
                                .padding(6.dp),
                            contentDescription = "傳貼圖：${pet.mascot.nameZh}${action.labelZh}",
                        )
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (pet != null) {
                    item {
                        AssistChip(
                            onClick = { showStickers = !showStickers },
                            label = { Text(if (showStickers) "收起貼圖" else "🐾 貼圖") },
                        )
                    }
                }
                items(ChatQuickLines.reactionsFor(messages.lastOrNull()?.let { !it.mine })) { emoji ->
                    AssistChip(onClick = { send(emoji) }, label = { Text(emoji) }, enabled = !sending)
                }
                items(quick) { line ->
                    AssistChip(onClick = { send(line) }, label = { Text(line) }, enabled = !sending)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(200) },
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                    maxLines = 4,
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (text.isEmpty()) {
                                Text("說點什麼…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            inner()
                        }
                    },
                )
                IconButton(onClick = { send(text) }, enabled = !sending && text.isNotBlank()) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "送出")
                }
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage, onLongPress: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(m.id) { detectTapGestures(onLongPress = { onLongPress() }) },
        horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start,
    ) {
        Column(horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start) {
            val sticker = remember(m.text) { ChatSticker.parse(m.text) }
            if (sticker != null) {
                MascotAnimation(
                    sticker.mascot,
                    sticker.action,
                    modifier = Modifier.size(96.dp),
                    contentDescription = "貼圖：${sticker.label}",
                )
            } else Text(
                m.text,
                style = MaterialTheme.typography.bodyLarge,
                color = if (m.mine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .widthIn(max = 260.dp)
                    .background(
                        if (m.mine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        MaterialTheme.shapes.medium,
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            )
            Text(
                DateUtils.getRelativeTimeSpanString(m.createdAtMillis).toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

package app.fitbite.feature.friends

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.SocialStats
import app.fitbite.core.designsystem.component.EvenGrid
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.LocalBarInset
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.ChatQuickLines
import app.fitbite.core.domain.ChatSticker
import app.fitbite.core.domain.FriendActions
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.Spark
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.mascot.mascotFrames
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Mascot
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** 對話頁上能做的事。 */
class FriendTalkActions(
    val onBack: () -> Unit = {},
    val onDetails: () -> Unit = {},
    val onSay: (String) -> Unit = {},
    val onSend: (FriendInteraction) -> Unit = {},
    val onReply: (InboxItem) -> Unit = {},
    val onSaveFood: (InboxItem) -> Unit = {},
    val onUnsend: (ChatMessage) -> Unit = {},
    val onDeleteInbox: (InboxItem) -> Unit = {},
    val onSnack: () -> Unit = {},
    val onRecommend: () -> Unit = {},
    val onChallenge: () -> Unit = {},
    val onMorningCall: () -> Unit = {},
)

/** 打開和一位好友的對話：讀留言、送留言。[notice] 是疊在上面的小提示。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FriendTalkSheet(
    friend: FriendStatus,
    today: Long,
    hour: Int,
    inbox: List<InboxItem>,
    sent: List<SentItem>,
    busy: Boolean,
    sentToday: (FriendInteraction) -> Boolean,
    suggestions: List<FriendInteraction>,
    actions: FriendTalkActions,
    spark: Spark?,
    onError: (String) -> Unit,
    notice: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val repo = remember { FriendsRepository.getInstance(context) }
    val messages by remember(friend.uid) { repo.messages(friend.uid) }.collectAsStateWithLifecycle(initialValue = null)
    val myPet by remember { MascotRepository.getInstance(context).preference }.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()
    var sending by remember { mutableStateOf(false) }
    // 留言送出去了才清空輸入框，失敗時字還在。
    var text by rememberSaveable(friend.uid) { mutableStateOf("") }

    LaunchedEffect(friend.uid, messages?.lastOrNull()?.id) { ChatReadState.markRead(context, friend.uid) }

    fun say(body: String) {
        if (sending || body.isBlank()) return
        sending = true
        scope.launch {
            try {
                repo.sendMessage(friend.uid, body)
                if (ChatSticker.parse(body) != null) SocialStats.recordSent(context, "STICKER")
                if (body.trim() in ChatQuickLines.REACTIONS) SocialStats.recordSent(context, "EMOJI_REPLY")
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

    ModalBottomSheet(
        onDismissRequest = actions.onBack,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RectangleShape,
        dragHandle = null,
        // 往回看舊留言時不要不小心把整頁拉掉，用返回離開。
        sheetGesturesEnabled = false,
    ) {
        Box(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
            FriendTalk(
                friend = friend,
                today = today,
                hour = hour,
                items = messages?.let { list ->
                    remember(list, inbox, sent, sentToday) {
                        FriendTimeline.of(friend.uid, list, inbox, sent, System.currentTimeMillis(), sentToday)
                    }
                },
                text = text,
                onText = { text = it },
                actions = FriendTalkActions(
                    onBack = actions.onBack,
                    onDetails = actions.onDetails,
                    onSay = ::say,
                    onSend = actions.onSend,
                    onReply = actions.onReply,
                    onSaveFood = actions.onSaveFood,
                    onUnsend = { m ->
                        scope.launch {
                            try {
                                repo.unsendMessage(friend.uid, m.id)
                            } catch (_: Exception) {
                                onError("收回失敗，請稍後再試")
                            }
                        }
                    },
                    onDeleteInbox = actions.onDeleteInbox,
                    onSnack = actions.onSnack,
                    onRecommend = actions.onRecommend,
                    onChallenge = actions.onChallenge,
                    onMorningCall = actions.onMorningCall,
                ),
                suggestions = suggestions,
                myMascot = myPet?.mascot ?: Mascot.KAKA,
                busy = busy,
                sending = sending,
                sentToday = sentToday,
                spark = spark,
            )
            // 小提示放在輸入列上面。
            CompositionLocalProvider(LocalBarInset provides 128.dp) { notice() }
        }
    }
}

/** 和一位好友的對話：留言和互動照時間排在一起，下面是輸入列。[items] 是 null 表示還在載入。 */
@Composable
fun FriendTalk(
    friend: FriendStatus,
    today: Long,
    hour: Int,
    items: List<TalkItem>?,
    text: String,
    onText: (String) -> Unit,
    actions: FriendTalkActions,
    modifier: Modifier = Modifier,
    suggestions: List<FriendInteraction> = emptyList(),
    myMascot: Mascot = Mascot.KAKA,
    busy: Boolean = false,
    sending: Boolean = false,
    sentToday: (FriendInteraction) -> Boolean = { false },
    startWithPanel: Boolean = false,
    spark: Spark? = null,
) {
    val mascot = mascotOf(friend.mascot)
    var removing by remember { mutableStateOf<TalkItem?>(null) }
    removing?.let { item ->
        val said = item as? TalkItem.Said
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(if (said != null) "收回這則留言？" else "刪除這則互動？") },
            text = { Text(if (said != null) "會從你們兩人的對話裡刪掉。" else "只會從你的對話裡刪掉，不能復原。") },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    if (said != null) actions.onUnsend(said.message)
                    if (item is TalkItem.Got) actions.onDeleteInbox(item.item)
                }) { Text(if (said != null) "收回" else "刪除") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("取消") } },
        )
    }

    Column(modifier.fillMaxSize()) {
        TalkHeader(friend, mascot, today, spark, actions)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (items != null && items.isEmpty()) {
                Column(
                    Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(painterResource(mascotPortrait(mascot)), contentDescription = null, modifier = Modifier.size(112.dp))
                    Text("還沒說過話，先打個招呼吧", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            val newestFirst = remember(items) { items.orEmpty().asReversed() }
            val listState = rememberLazyListState()
            LaunchedEffect(newestFirst.firstOrNull()?.key) { listState.animateScrollToItem(0) }
            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                itemsIndexed(newestFirst, key = { _, item -> item.key }) { i, item ->
                    val before = newestFirst.getOrNull(i + 1)
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (before == null || dayOf(before.atMillis) != dayOf(item.atMillis)) {
                            Text(
                                dayLabel(item.atMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                            )
                        }
                        TalkBubble(item, mascot, myMascot, busy, actions) { removing = item }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Composer(friend, today, hour, text, onText, actions, suggestions, myMascot, busy, sending, sentToday, startWithPanel)
    }
}

@Composable
private fun TalkHeader(friend: FriendStatus, mascot: Mascot, today: Long, spark: Spark?, actions: FriendTalkActions) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = actions.onBack) { FitIcon(FitIcons.ArrowLeft, description = "返回") }
        Row(
            Modifier
                .weight(1f)
                .clip(MaterialTheme.shapes.medium)
                .clickable(onClickLabel = "看 ${friend.name} 的資料", onClick = actions.onDetails)
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FriendAvatar(mascot, size = 44.dp, done = !friend.paused && friend.loggedOn(today))
            Column {
                NameWithSpark(friend.name, spark)
                Text(
                    // 火花今天還沒續上時，先說差什麼。
                    if (spark != null && spark.shown && !spark.lit) "火花 ${spark.days} 天，${spark.hint}" else friend.summary(today),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        IconButton(onClick = actions.onDetails) { FitIcon(FitIcons.DotsThree, description = "${friend.name} 的資料與設定") }
    }
}

private fun dayOf(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate()

private fun dayLabel(millis: Long): String {
    val day = dayOf(millis)
    val now = LocalDate.now()
    return when (day) {
        now -> "今天"
        now.minusDays(1) -> "昨天"
        else -> "${day.monthValue}月${day.dayOfMonth}日"
    }
}

/** 一則留言或互動：對方的靠左、自己的靠右；互動前面有夥伴的頭像。 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TalkBubble(item: TalkItem, mascot: Mascot, myMascot: Mascot, busy: Boolean, actions: FriendTalkActions, onLongPress: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val said = (item as? TalkItem.Said)?.message
    val got = item as? TalkItem.Got
    val mine = item is TalkItem.Sent || said?.mine == true
    val sticker = remember(said?.text) { said?.let { ChatSticker.parse(it.text) } }
    // 自己的留言可以收回，收到的互動可以刪掉。
    val hold = if (said?.mine == true || got != null) {
        Modifier.combinedClickable(onLongClickLabel = if (said != null) "收回" else "刪除", onLongClick = onLongPress, onClick = {})
    } else {
        Modifier
    }
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (sticker != null) {
            MascotAnimation(
                sticker.mascot,
                sticker.action,
                modifier = Modifier.size(112.dp).clip(MaterialTheme.shapes.medium).then(hold),
                contentDescription = "貼圖：${sticker.label}",
            )
        } else {
            val shape = RoundedCornerShape(20.dp, 20.dp, if (mine) 6.dp else 20.dp, if (mine) 20.dp else 6.dp)
            Row(
                Modifier
                    .widthIn(max = 300.dp)
                    .clip(shape)
                    .background(
                        when {
                            !mine -> colors.surfaceContainer
                            said != null -> colors.primary
                            else -> colors.primaryContainer
                        },
                    )
                    .then(hold)
                    .padding(start = if (said == null) 8.dp else 14.dp, end = 14.dp, top = if (said == null) 6.dp else 10.dp, bottom = if (said == null) 6.dp else 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (said == null) {
                    Image(painterResource(mascotPortrait(if (mine) myMascot else mascot)), contentDescription = null, modifier = Modifier.size(34.dp))
                }
                Text(
                    when (item) {
                        is TalkItem.Said -> item.message.text
                        is TalkItem.Got -> item.item.shortText
                        is TalkItem.Sent -> item.item.text
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = when {
                        !mine -> colors.onSurface
                        said != null -> colors.onPrimary
                        else -> colors.onPrimaryContainer
                    },
                )
            }
        }
        if (got != null) {
            val food = got.item.type == FriendInteraction.RECOMMEND && FriendInteraction.canFavorite(got.item.foodId)
            if (got.canReply || food) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (got.canReply) ReplyChip(FriendInteraction.mirrorLabel(got.item.type) ?: "謝謝你", !busy) { actions.onReply(got.item) }
                    if (food) ReplyChip("收藏", !busy) { actions.onSaveFood(got.item) }
                }
            }
        }
        Text(
            clockTime(item.atMillis),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

@Composable
private fun ReplyChip(text: String, enabled: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = colors.background,
        contentColor = colors.onBackground,
        border = BorderStroke(1.5.dp, colors.onSurfaceVariant),
        modifier = Modifier.alpha(if (enabled) 1f else 0.5f),
    ) {
        Box(Modifier.heightIn(min = 40.dp).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** 下面的輸入列：平常只有打字和一兩個建議，笑臉打開才是全部互動和貼圖。 */
@Composable
private fun Composer(
    friend: FriendStatus,
    today: Long,
    hour: Int,
    text: String,
    onText: (String) -> Unit,
    actions: FriendTalkActions,
    suggestions: List<FriendInteraction>,
    myMascot: Mascot,
    busy: Boolean,
    sending: Boolean,
    sentToday: (FriendInteraction) -> Boolean,
    startWithPanel: Boolean,
) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    var panel by rememberSaveable { mutableStateOf(startWithPanel) }
    // null 是貼圖。
    var group by rememberSaveable { mutableStateOf<FriendActions.Group?>(FriendActions.Group.CHEER) }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (panel) {
            SegmentedSelector(FriendActions.Group.entries.map<FriendActions.Group, Pair<FriendActions.Group?, String>> { it to it.label } + (null to "貼圖"), group, { group = it })
            val picked = group
            if (picked != null) {
                InteractionTiles(picked, friend, today, hour, actions, busy, sentToday) { panel = false }
            } else {
                EvenGrid(maxColumns = 4) {
                    ChatSticker.choices.forEach { action ->
                        Box(
                            Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .clickable(enabled = !sending, onClickLabel = "傳貼圖：${action.labelZh}") {
                                    actions.onSay(ChatSticker.encode(myMascot, action))
                                    panel = false
                                }
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            val frames = remember(myMascot, action) { mascotFrames(myMascot, action) }
                            Image(painterResource(frames[frames.size / 2].resId), contentDescription = action.labelZh, modifier = Modifier.size(64.dp))
                        }
                    }
                }
            }
        } else {
            val hints = suggestions.filterNot(sentToday)
            if (text.isEmpty() && hints.isNotEmpty()) {
                EvenGrid(maxColumns = FriendActions.CARD_LIMIT) {
                    hints.forEach { type -> PillButton(type.label, { actions.onSend(type) }, enabled = !busy) }
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    panel = !panel
                    if (panel) focus.clearFocus()
                },
            ) { FitIcon(if (panel) FitIcons.CaretDown else FitIcons.Smiley, description = if (panel) "收起互動和貼圖" else "互動和貼圖") }
            BasicTextField(
                value = text,
                onValueChange = { onText(it.take(200)) },
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.secondary),
                maxLines = 4,
                modifier = Modifier.weight(1f).padding(horizontal = 6.dp).onFocusChanged { if (it.isFocused) panel = false },
                decorationBox = { inner ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .background(colors.surfaceContainer, RoundedCornerShape(24.dp))
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (text.isEmpty()) Text("說點什麼", style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant)
                        inner()
                    }
                },
            )
            val ready = !sending && text.isNotBlank()
            Surface(
                onClick = { actions.onSay(text) },
                enabled = ready,
                shape = CircleShape,
                color = colors.primary,
                contentColor = colors.onPrimary,
                modifier = Modifier.size(48.dp).alpha(if (ready) 1f else 0.45f),
            ) {
                Box(contentAlignment = Alignment.Center) { FitIcon(FitIcons.PaperPlaneRight, Modifier.size(22.dp), "送出") }
            }
        }
    }
}

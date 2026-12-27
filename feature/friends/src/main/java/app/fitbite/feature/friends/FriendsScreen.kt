package app.fitbite.feature.friends

import app.fitbite.core.designsystem.component.LinkRow
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.RowDivider
import java.time.LocalTime
import app.fitbite.core.domain.FriendActions
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.SingleColumnWidth
import app.fitbite.core.designsystem.component.centered
import app.fitbite.core.designsystem.component.EvenGrid
import app.fitbite.core.designsystem.component.LocalBarInset
import androidx.compose.foundation.layout.widthIn
import app.fitbite.core.designsystem.component.ThinBar
import app.fitbite.core.designsystem.component.NoticeHost
import androidx.compose.foundation.lazy.rememberLazyListState
import app.fitbite.core.designsystem.component.TextBox
import app.fitbite.core.designsystem.component.OnHero
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.heroBackground
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import com.journeyapps.barcodescanner.ScanContract
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.FitIcon
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.DuoDays
import app.fitbite.core.data.HiddenChallenges
import app.fitbite.core.data.FriendNicknames
import app.fitbite.core.data.PinnedFriends
import app.fitbite.core.data.SocialStats
import app.fitbite.core.data.SparkDays
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.Birthday
import app.fitbite.core.domain.Challenge
import app.fitbite.core.domain.FriendCode
import app.fitbite.core.domain.DuoStreak
import app.fitbite.core.domain.FriendDays
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.FriendNickname
import app.fitbite.core.domain.FriendFeed
import app.fitbite.core.domain.FriendSquad
import app.fitbite.core.domain.Mood
import app.fitbite.core.domain.PetFriend
import app.fitbite.core.domain.PetSnack
import app.fitbite.core.domain.InteractionStreak
import app.fitbite.core.domain.MealShare
import app.fitbite.core.domain.StreakRanking
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.Spark
import app.fitbite.core.model.DiaryEntry
import android.util.Log
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun FriendsRoute(
    modifier: Modifier = Modifier,
    onOpenPet: () -> Unit = {},
    viewModel: FriendsViewModel = viewModel(factory = FriendsViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val sentVersion by viewModel.sentVersion.collectAsStateWithLifecycle()
    val recentFoods by viewModel.recentFoods.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pet by remember { petFriendFlow(context.applicationContext) }.collectAsStateWithLifecycle(initialValue = null)
    var signInError by rememberSaveable { mutableStateOf<String?>(null) }
    var signingIn by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            // 還沒登入時，錯誤直接寫在登入按鈕下面，不只閃一下。
            if (!viewModel.uiState.value.signedIn && msg != SIGNED_IN_MESSAGE) signInError = msg
            snackbar.showSnackbar(msg)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            !viewModel.available -> NotConfigured(pet)
            state.loading -> Unit
            !state.signedIn -> SignIn(pet = pet, busy = busy || signingIn, error = signInError) {
                signInError = null
                scope.launch {
                    val clientId = viewModel.webClientId
                    if (clientId == null) {
                        signInError = "Firebase 還沒啟用 Google 登入（設定檔裡沒有網頁用戶端 ID）"
                        return@launch
                    }
                    signingIn = true
                    val token = try {
                        googleIdToken(context, clientId) { signInError = it }
                    } finally {
                        signingIn = false
                    }
                    token?.let(viewModel::onGoogleIdToken)
                }
            }
            else -> FriendsScreen(
                state = state,
                pet = pet,
                busy = busy,
                sentVersion = sentVersion,
                sentToday = viewModel::sentToday,
                onAdd = viewModel::addFriend,
                onAccept = viewModel::accept,
                onDecline = { viewModel.remove(it, "已婉拒") },
                onCancel = { viewModel.remove(it, "已取消邀請") },
                onRemoveFriend = viewModel::unfriend,
                onSend = viewModel::send,
                onShareCode = { shareCode(context, it) },
                onShareApp = {
                    scope.launch {
                        try {
                            context.startActivity(AppShare.shareIntent(context, state.account?.code))
                        } catch (_: Exception) {
                            viewModel.showError("無法分享安裝檔")
                        }
                    }
                },
                onRename = viewModel::rename,
                onSetBirthday = viewModel::setBirthday,
                onSignOut = viewModel::signOut,
                onDeleteCloud = {
                    // 刪除前先用同一個 Google 帳號確認身分。
                    scope.launch {
                        viewModel.webClientId?.let { googleIdToken(context, it, viewModel::showError) }?.let(viewModel::deleteCloudData)
                    }
                },
                onInboxSeen = viewModel::markRead,
                onDeleteInbox = viewModel::deleteInbox,
                onCreateChallenge = viewModel::createChallenge,
                onThank = viewModel::thank,
                onSetPaused = viewModel::setPaused,
                onError = viewModel::showError,
                onDeleteChallenge = viewModel::deleteChallenge,
                onLeaveChallenge = viewModel::leaveChallenge,
                onPokeAll = viewModel::pokeAll,
                onWaterAll = viewModel::waterAll,
                onCheerAll = viewModel::cheerAll,
                onHighFiveAll = viewModel::highFiveAll,
                onHugAll = viewModel::hugAll,
                onGreetAll = viewModel::greetAll,
                onLikeAllAnswers = viewModel::likeAllAnswers,
                onAskAllAnswers = viewModel::askAllAnswers,
                onSetMood = viewModel::setMood,
                onSetWeekGoal = viewModel::setWeekGoal,
                onShareMeals = viewModel::shareMeals,
                onUnshareMeals = viewModel::unshareMeals,
                recentFoods = recentFoods,
                onRecommend = viewModel::recommend,
                onSendSnack = viewModel::sendSnack,
                onMorningCall = viewModel::sendMorningCall,
                onSetNickname = viewModel::setNickname,
                onSaveFood = viewModel::saveRecommendedFood,
                onAnswerQuestion = viewModel::answerQuestion,
                onCreateGroup = viewModel::createGroup,
                onRenameGroup = viewModel::renameGroup,
                onAddToGroup = viewModel::addToGroup,
                onLeaveGroup = viewModel::leaveGroup,
                onOpenPet = onOpenPet,
                notice = { NoticeHost(snackbar) },
            )
        }
        NoticeHost(snackbar)
    }
}

private suspend fun googleIdToken(context: Context, clientId: String, onError: (String) -> Unit): String? {
    // 用「Sign in with Google」按鈕流程：每次都會跳出帳號選擇，不會因為之前關掉過而被系統冷卻、默默沒反應。
    val option = GetSignInWithGoogleOption.Builder(clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
    return try {
        val credential = CredentialManager.create(context).getCredential(context, request).credential
        if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            GoogleIdTokenCredential.createFrom(credential.data).idToken
        } else {
            onError("登入方式不支援（${credential.type}）")
            null
        }
    } catch (e: GetCredentialCancellationException) {
        Log.w(TAG, "Google sign-in cancelled", e)
        onError("登入已取消。如果你沒有按取消，請確認手機有登入 Google 帳號，再試一次。")
        null
    } catch (e: NoCredentialException) {
        Log.w(TAG, "No Google credential", e)
        onError("這支手機找不到可用的 Google 帳號，請先到「設定 → 帳戶」加入 Google 帳號。")
        null
    } catch (e: GetCredentialException) {
        Log.w(TAG, "Google sign-in failed", e)
        onError("登入失敗（${e.type}）：${e.errorMessage ?: e.javaClass.simpleName}")
        null
    } catch (e: Exception) {
        Log.w(TAG, "Google sign-in failed", e)
        onError("登入失敗：${e.message ?: e.javaClass.simpleName}")
        null
    }
}

private const val TAG = "FitBiteSignIn"

private fun shareCode(context: Context, code: String) {
    val text = "一起用 FitBite 記錄吃什麼吧！打開「好友」輸入我的代碼：$code"
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "分享好友代碼"))
}

@Composable
private fun NotConfigured(pet: PetFriend?) {
    CenterMessage(
        pet = pet,
        title = "好友功能準備中",
        body = "跟朋友連動需要先開通雲端帳號。開通後，這裡就能加好友、互相加油、一起挑戰。",
    )
}

@Composable
private fun SignIn(pet: PetFriend?, busy: Boolean, error: String?, onSignIn: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp).padding(bottom = LocalBarInset.current),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // 還沒登入也有第一個好友：自己的夥伴。
        pet?.let { PetFriendCard(it) }
        Text("和朋友一起", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
        Text(
            "互相加油、提醒喝水、看看彼此今天有沒有記錄。\n朋友只看得到連續天數和夥伴等級，看不到你的體重和熱量。",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 16.dp),
        )
        PrimaryButton(text = if (busy) "登入中…" else "用 Google 登入", enabled = !busy, onClick = onSignIn)
        if (error != null) {
            Text(
                error,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
    }
}

@Composable
private fun CenterMessage(pet: PetFriend?, title: String, body: String) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp).padding(bottom = LocalBarInset.current),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        pet?.let { PetFriendCard(it) }
        Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp))
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** 好友分頁：一個清單，點誰就打開跟誰的對話；其他的收在右上角和「大家的今天」。 */
@Composable
fun FriendsScreen(
    state: FriendsUiState,
    busy: Boolean,
    sentVersion: Int,
    sentToday: (String, FriendInteraction) -> Boolean,
    onAdd: (String) -> Unit,
    onAccept: (Friendship) -> Unit,
    onDecline: (Friendship) -> Unit,
    onCancel: (Friendship) -> Unit,
    onRemoveFriend: (Friendship) -> Unit,
    onSend: (FriendStatus, FriendInteraction) -> Unit,
    onShareCode: (String) -> Unit,
    onRename: (String) -> Unit,
    onSetBirthday: (String) -> Boolean = { true },
    onSignOut: () -> Unit,
    onDeleteCloud: () -> Unit,
    onInboxSeen: (List<InboxItem>) -> Unit,
    onDeleteInbox: (InboxItem) -> Unit,
    modifier: Modifier = Modifier,
    onCreateChallenge: (Challenge.Type, Int, List<FriendStatus>, String) -> Unit = { _, _, _, _ -> },
    onDeleteChallenge: (Challenge) -> Unit = {},
    onLeaveChallenge: (Challenge) -> Unit = {},
    onThank: (InboxItem) -> Unit = {},
    onSetPaused: (Boolean) -> Unit = {},
    onError: (String) -> Unit = {},
    onShareApp: () -> Unit = {},
    onPokeAll: (List<String>) -> Unit = {},
    onWaterAll: (List<String>) -> Unit = {},
    onCheerAll: (List<String>) -> Unit = {},
    onHighFiveAll: (List<String>) -> Unit = {},
    onHugAll: (List<String>) -> Unit = {},
    onGreetAll: (List<String>, FriendInteraction) -> Unit = { _, _ -> },
    onLikeAllAnswers: (List<String>) -> Unit = {},
    onAskAllAnswers: (List<String>) -> Unit = {},
    onSetMood: (Mood?) -> Unit = {},
    onSetWeekGoal: (app.fitbite.core.domain.WeekGoal?) -> Unit = {},
    onShareMeals: () -> Unit = {},
    onUnshareMeals: () -> Unit = {},
    recentFoods: List<DiaryEntry> = emptyList(),
    onRecommend: (FriendStatus, DiaryEntry) -> Unit = { _, _ -> },
    onSendSnack: (FriendStatus, PetSnack) -> Unit = { _, _ -> },
    onMorningCall: (FriendStatus) -> Unit = {},
    onSaveFood: (InboxItem) -> Unit = {},
    onAnswerQuestion: (String) -> Unit = {},
    onSetNickname: (String, String?) -> Unit = { _, _ -> },
    pet: PetFriend? = null,
    onCreateGroup: (String, List<FriendStatus>, (String) -> Unit) -> Unit = { _, _, _ -> },
    onRenameGroup: (FriendGroup, String) -> Unit = { _, _ -> },
    onAddToGroup: (FriendGroup, FriendStatus) -> Unit = { _, _ -> },
    onLeaveGroup: (FriendGroup) -> Unit = {},
    onOpenPet: () -> Unit = {},
    /** 疊在對話頁上的小提示；對話頁會蓋住後面畫面上的。 */
    notice: @Composable () -> Unit = {},
) {
    val today = LocalDate.now().toEpochDay()
    val hour = LocalTime.now().hour
    val appContext = LocalContext.current.applicationContext
    var settings by rememberSaveable { mutableStateOf(false) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var everyone by rememberSaveable { mutableStateOf(false) }
    // 打開哪位好友的對話、資料。
    var talkWith by rememberSaveable { mutableStateOf<String?>(null) }
    var detailOf by rememberSaveable { mutableStateOf<String?>(null) }
    // 打開哪個群組、群組設定；建立群組。
    var groupTalk by rememberSaveable { mutableStateOf<String?>(null) }
    var groupDetails by rememberSaveable { mutableStateOf(false) }
    var creatingGroup by rememberSaveable { mutableStateOf(false) }
    // 打開哪個挑戰；結束的挑戰另外列在一頁。
    var openedChallenge by rememberSaveable { mutableStateOf<String?>(null) }
    var pastChallenges by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var settingBirthday by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Friendship?>(null) }
    var creatingChallenge by remember { mutableStateOf(false) }
    var challengeWith by remember { mutableStateOf<String?>(null) }
    var challengeGroup by remember { mutableStateOf<Set<String>?>(null) }
    var recommendTo by remember { mutableStateOf<FriendStatus?>(null) }
    var snackTo by remember { mutableStateOf<FriendStatus?>(null) }
    var memoriesOf by remember { mutableStateOf<FriendStatus?>(null) }
    var nicknaming by remember { mutableStateOf<FriendStatus?>(null) }
    var noting by remember { mutableStateOf<FriendStatus?>(null) }
    var noteVersion by remember { mutableStateOf(0) }
    var grouping by remember { mutableStateOf<FriendStatus?>(null) }
    var groupVersion by remember { mutableStateOf(0) }
    var groupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var pinned by remember { mutableStateOf(PinnedFriends.get(appContext)) }
    var muted by remember { mutableStateOf(app.fitbite.core.data.MutedFriends.get(appContext)) }
    val groups = remember(groupVersion) { app.fitbite.core.data.FriendGroupStore.all(appContext) }
    val groupOptions = app.fitbite.core.domain.FriendGroups.filterOptions(groups)
    val activeGroup = groupFilter?.takeIf { it in groupOptions }
    // 從通知點進來：好友清單載入後直接打開那位的對話。
    val pendingChat by PendingChat.uid.collectAsStateWithLifecycle()
    LaunchedEffect(pendingChat, state.friends, state.groups) {
        val uid = pendingChat ?: return@LaunchedEffect
        if (state.friends.any { it.uid == uid }) {
            detailOf = null
            groupTalk = null
            talkWith = uid
            PendingChat.uid.value = null
        } else if (state.groups.any { it.id == uid }) {
            talkWith = null
            detailOf = null
            groupDetails = false
            groupTalk = uid
            PendingChat.uid.value = null
        }
    }
    // 看過聊天時 readVersion 會變，未讀數字跟著更新。
    val readVersion by ChatReadState.version.collectAsStateWithLifecycle()
    val unread = remember(state.friends, state.inbox, state.lastMessages, readVersion) {
        val now = System.currentTimeMillis()
        state.friends.associate { f ->
            val chat = FriendTimeline.isUnread(state.lastMessages[f.uid], ChatReadState.readAt(appContext, f.uid), now)
            f.uid to state.inbox.count { it.fromUid == f.uid && !it.read } + (if (chat) 1 else 0)
        }
    }
    val news = remember(state.friends, state.inbox, state.lastMessages, state.sent) {
        state.friends.associate { it.uid to FriendTimeline.latest(it.uid, state.lastMessages[it.uid], state.inbox, state.sent) }
    }

    val sparkVersion by SparkDays.version.collectAsStateWithLifecycle()
    val sparks = remember(state.friends, sparkVersion, today) {
        state.friends.associate { it.uid to Spark.of(SparkDays.sent(appContext, it.uid), SparkDays.got(appContext, it.uid), today) }
    }

    nicknaming?.let { f ->
        val ctx = LocalContext.current
        val current = remember(f.uid) { FriendNicknames.getInstance(ctx).get(f.uid).orEmpty() }
        NicknameDialog(
            current = current,
            originalName = state.friendshipByUid[f.uid]?.otherName,
            onDismiss = { nicknaming = null },
            onSave = {
                onSetNickname(f.uid, it)
                nicknaming = null
            },
        )
    }

    noting?.let { f ->
        val ctx = LocalContext.current
        val current = remember(f.uid) { app.fitbite.core.data.FriendNotes.get(ctx, f.uid).orEmpty() }
        NoteDialog(
            friendName = f.name,
            current = current,
            onDismiss = { noting = null },
            onSave = {
                app.fitbite.core.data.FriendNotes.set(ctx, f.uid, it)
                noteVersion++
                noting = null
            },
        )
    }

    grouping?.let { f ->
        val ctx = LocalContext.current
        val current = remember(f.uid, groupVersion) { app.fitbite.core.data.FriendGroupStore.all(ctx)[f.uid] }
        GroupDialog(
            friendName = f.name,
            current = current,
            onDismiss = { grouping = null },
            onSave = {
                app.fitbite.core.data.FriendGroupStore.set(ctx, f.uid, it)
                groupVersion++
                grouping = null
            },
        )
    }

    memoriesOf?.let { f ->
        val ctx = LocalContext.current
        val duo = remember(f, today) { DuoDays.get(ctx, f.uid) }
        val talked = remember(f, today, state.inbox) {
            app.fitbite.core.data.InteractionDays.get(ctx, f.uid) +
                state.inbox.filter { it.fromUid == f.uid }.map { it.receivedDay() }
        }
        val lines = remember(f, today, talked, noteVersion, state.challenges, state.account, state.inbox, sparkVersion) {
            val sent = SparkDays.sent(ctx, f.uid)
            val got = SparkDays.got(ctx, f.uid)
            listOfNotNull(
                app.fitbite.core.domain.FriendNote.line(app.fitbite.core.data.FriendNotes.get(ctx, f.uid)),
                app.fitbite.core.domain.MutualCare.line(sent, got, today),
                app.fitbite.core.domain.MutualCare.streakLine(sent, got, today),
                app.fitbite.core.domain.MutualCare.bestLine(
                    app.fitbite.core.data.SocialStats.bestMutualStreakWith(ctx, f.uid),
                    app.fitbite.core.domain.MutualCare.streak(sent, got, today),
                ),
            ) +
                app.fitbite.core.domain.FriendMemories.lines(
                    f, today, duo, talked, state.challenges,
                    myWeekGoal = state.account?.let { app.fitbite.core.domain.WeekGoal.current(it.weekGoal, it.weekGoalDay, today) },
                    myUid = state.account?.uid,
                    sameAnswers = SocialStats.sameAnswers(ctx, f.uid),
                ) +
                listOfNotNull(
                    app.fitbite.core.domain.DailyQuests.bothDoneLine(today in SocialStats.questCompleteDays(ctx), f, today),
                    app.fitbite.core.domain.FriendMemories.topReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.kindsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                )
        }
        val calendar = remember(duo, today) { app.fitbite.core.domain.DuoCalendar.weeks(duo, today) }
        MemoriesDialog(
            friendName = f.name,
            lines = lines,
            calendar = calendar,
            onDismiss = { memoriesOf = null },
            onShare = {
                val text = app.fitbite.core.domain.FriendMemories.shareText(f.name, lines)
                ctx.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, text)
                        },
                        "分享我們的小檔案",
                    ),
                )
            },
            onChat = {
                memoriesOf = null
                detailOf = null
                talkWith = f.uid
            },
        )
    }

    snackTo?.let { f ->
        SnackDialog(
            friendName = f.name,
            alreadySent = sentToday(f.uid, FriendInteraction.SNACK),
            onDismiss = { snackTo = null },
            onPick = { snack ->
                onSendSnack(f, snack)
                snackTo = null
            },
        )
    }

    recommendTo?.let { f ->
        RecommendFoodDialog(
            friendName = f.name,
            foods = recentFoods,
            onDismiss = { recommendTo = null },
            onPick = { entry ->
                onRecommend(f, entry)
                recommendTo = null
            },
        )
    }

    if (creatingChallenge) {
        CreateChallengeDialog(
            friends = state.friends,
            onDismiss = { creatingChallenge = false; challengeWith = null; challengeGroup = null },
            onCreate = { type, days, friends, note ->
                onCreateChallenge(type, days, friends, note)
                creatingChallenge = false
                challengeWith = null
                challengeGroup = null
            },
            only = challengeWith,
            group = challengeGroup,
        )
    }

    LaunchedEffect(state.friends.size, today) {
        SocialStats.recordFriendCount(appContext, state.friends.size)
        SocialStats.recordFriendshipDays(appContext, app.fitbite.core.domain.FriendDays.longest(state.friends.map { it.friendSinceDay }, today))
    }
    // 有進行中的「一起走路」挑戰時，打開好友頁就讀一次今天步數。
    val hasStepsChallenge = state.challenges.any { it.type == Challenge.Type.STEPS && it.isActive(today) }
    LaunchedEffect(hasStepsChallenge) {
        if (hasStepsChallenge) StepsChallengeSync.run(appContext)
    }
    // 今天我和好友都記錄了，就記一天「一起記錄」。
    var hiddenChallenges by remember { mutableStateOf(HiddenChallenges.get(appContext)) }
    var duoVersion by remember { mutableStateOf(0) }
    LaunchedEffect(state.friends, state.account?.lastLoggedDay, today) {
        if (state.account?.lastLoggedDay == today) {
            state.friends.filter { it.loggedOn(today) }.forEach { DuoDays.record(appContext, it.uid, today) }
            duoVersion++
        }
    }
    val duoStreaks = remember(state.friends, today, duoVersion) {
        state.friends.associate { it.uid to DuoStreak.of(DuoDays.get(appContext, it.uid), today) }
    }
    val lastInteractions = remember(state.friends, sparkVersion) {
        state.friends.associate {
            it.uid to InteractionStreak.lastDay(SparkDays.sent(appContext, it.uid), SparkDays.got(appContext, it.uid))
        }
    }
    val duoWeeks = remember(state.friends, today, duoVersion) {
        state.friends.associate { it.uid to DuoStreak.week(DuoDays.get(appContext, it.uid), today) }
    }
    // 每日一問和好友回答一樣：記下來給「我們的小檔案」用。
    LaunchedEffect(state.friends, state.account) {
        val mine = state.account?.answerOn(today) ?: return@LaunchedEffect
        SocialStats.recordSameAnswers(
            appContext,
            state.friends.filter { f -> f.answerOn(today)?.let { FriendFeed.sameAnswer(it, mine) } == true }.map { it.uid },
            today,
        )
    }
    // 記下跟好友的火花最長幾天（「天天惦記」徽章）。
    LaunchedEffect(sparks) {
        state.friends.maxOfOrNull { f ->
            (sparks[f.uid]?.days ?: 0).also { SocialStats.recordMutualStreakWith(appContext, f.uid, it) }
        }?.let { SocialStats.recordMutualStreak(appContext, it) }
    }
    LaunchedEffect(state.challenges) {
        SocialStats.recordChallengesFinished(appContext, state.challenges.filter { it.isFinished(today) }.map { it.id })
    }
    // 打開對話就算看過；已經不是好友的人送來的不會出現在任何對話裡，直接算看過。
    LaunchedEffect(state.inbox, state.friendshipByUid, talkWith) {
        if (state.friendshipByUid.isEmpty()) return@LaunchedEffect
        val seen = state.inbox.filter { !it.read && (it.fromUid == talkWith || it.fromUid !in state.friendshipByUid) }
        if (seen.isNotEmpty()) onInboxSeen(seen)
    }
    // 跟好友互相揪了同一種好習慣：記下這一天（徽章「好習慣默契」用）。
    LaunchedEffect(state.inbox, sentVersion, today) {
        val habits = app.fitbite.core.domain.WeeklyRecap.HABIT_TYPES
        if (state.inbox.any { it.type in habits && it.receivedOn(today) && sentToday(it.fromUid, it.type) }) {
            SocialStats.recordHabitTogether(appContext, today)
        }
    }

    if (settingBirthday) {
        BirthdayDialog(
            current = state.account?.birthday,
            onDismiss = { settingBirthday = false },
            onSave = { onSetBirthday(it) },
            onSaved = { settingBirthday = false },
        )
    }

    if (renaming) {
        RenameDialog(
            initial = state.account?.name.orEmpty(),
            onDismiss = { renaming = false },
            onSave = {
                onRename(it)
                renaming = false
            },
        )
    }
    removing?.let { f ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text("移除 ${f.otherName}？") },
            text = { Text("移除後雙方都看不到彼此的狀態，聊天內容會永久刪除，你們互相發起的挑戰也會分開。之後可以再用代碼加回來。") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveFriend(f)
                    removing = null
                    detailOf = null
                    talkWith = null
                }) { Text("移除") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("取消") } },
        )
    }

    talkWith?.let { uid -> state.friends.firstOrNull { it.uid == uid } }?.let { friend ->
        val suggestions = remember(friend, today, hour, state.challenges, lastInteractions) {
            FriendActions.forCard(
                friend, today, hour,
                milestone = FriendSquad.milestoneOf(friend, today) != null,
                challengePending = app.fitbite.core.domain.ChallengeTogether.friendPending(state.challenges, friend.uid, today),
                longTime = InteractionStreak.wantsHello(lastInteractions[friend.uid], today),
            )
        }
        FriendTalkSheet(
            friend = friend,
            today = today,
            hour = hour,
            inbox = state.inbox,
            sent = state.sent,
            busy = busy,
            // sentVersion 變動時重新讀取「今天送過了沒」。
            sentToday = remember(sentVersion, friend.uid) { { type -> sentToday(friend.uid, type) } },
            suggestions = suggestions,
            spark = sparks[friend.uid],
            onError = onError,
            notice = notice,
            actions = FriendTalkActions(
                onBack = { talkWith = null },
                onDetails = { detailOf = friend.uid },
                onSend = { onSend(friend, it) },
                onReply = onThank,
                onSaveFood = onSaveFood,
                onDeleteInbox = onDeleteInbox,
                onSnack = { snackTo = friend },
                onRecommend = { recommendTo = friend },
                onChallenge = {
                    challengeWith = friend.uid
                    creatingChallenge = true
                },
                onMorningCall = { onMorningCall(friend) },
            ),
        )
    }

    groupTalk?.let { id -> state.groups.firstOrNull { it.id == id } }?.let { group ->
        GroupTalkSheet(
            group = group,
            friends = state.friends,
            myUid = state.account?.uid,
            onBack = { groupTalk = null },
            onDetails = { groupDetails = true },
            onError = onError,
            notice = notice,
        )
        if (groupDetails) {
            FriendsSheet(onDismiss = { groupDetails = false }, notice = notice) {
                GroupDetails(
                    group = group,
                    friends = state.friends,
                    myUid = state.account?.uid,
                    busy = busy,
                    onRename = { onRenameGroup(group, it) },
                    onAdd = { onAddToGroup(group, it) },
                    onLeave = {
                        groupDetails = false
                        onLeaveGroup(group)
                    },
                    myMascot = pet?.mascot ?: app.fitbite.core.model.Mascot.KAKA,
                )
            }
        }
    }
    if (creatingGroup) {
        FriendsSheet(onDismiss = { creatingGroup = false }, notice = notice) {
            NewGroup(state.friends, busy, onCreate = { name, friends ->
                onCreateGroup(name, friends) { id ->
                    creatingGroup = false
                    groupDetails = false
                    groupTalk = id
                }
            })
        }
    }

    detailOf?.let { uid -> state.friends.firstOrNull { it.uid == uid } }?.let { friend ->
        val myGoal = state.account?.let { app.fitbite.core.domain.WeekGoal.current(it.weekGoal, it.weekGoalDay, today) }
        FriendsSheet(onDismiss = { detailOf = null }) {
            FriendProfile(
                friend = friend,
                today = today,
                busy = busy,
                duoStreak = duoStreaks[friend.uid] ?: 0,
                news = listOfNotNull(
                    Mood.sameLine(state.account?.takeIf { !it.paused }?.let { Mood.today(it.mood, it.moodDay, today) }, friend.moodOn(today)),
                    friend.mealsOn(today).takeIf { it.isNotEmpty() }?.let(MealShare::summary),
                    InteractionStreak.missLine(lastInteractions[friend.uid], today),
                    DuoStreak.weekLine(duoWeeks[friend.uid].orEmpty()),
                    app.fitbite.core.domain.ChallengeTogether.cardLine(state.challenges, friend.uid, today).takeIf { !friend.paused },
                ),
                myWeekGoal = myGoal,
                note = remember(friend.uid, noteVersion) { app.fitbite.core.data.FriendNotes.get(appContext, friend.uid) },
                group = groups[friend.uid],
                pinned = friend.uid in pinned,
                muted = friend.uid in muted,
                spark = sparks[friend.uid],
                actions = FriendProfileActions(
                    onMemories = { memoriesOf = friend },
                    onJoinGoal = { goal ->
                        onSetWeekGoal(goal)
                        if (!sentToday(friend.uid, FriendInteraction.GOAL_CHEER)) onSend(friend, FriendInteraction.GOAL_CHEER)
                    },
                    onNickname = { nicknaming = friend },
                    onNote = { noting = friend },
                    onGroup = { grouping = friend },
                    onTogglePin = { pinned = PinnedFriends.toggle(appContext, friend.uid) },
                    onToggleMute = { muted = app.fitbite.core.data.MutedFriends.toggle(appContext, friend.uid) },
                    onRemove = { state.friendshipByUid[friend.uid]?.let { removing = it } },
                ),
            )
        }
    }

    // 選了分組就只看那一組，一次互動也只送給那一組。
    val shown = app.fitbite.core.domain.FriendGroups.filter(state.friends, groups, activeGroup)
    val groupName = activeGroup?.takeIf { it != app.fitbite.core.domain.FriendGroups.ALL }
    if (everyone) {
        // 今天送過的、暫停分享的不算。
        fun reachable(type: FriendInteraction, wanted: (FriendStatus) -> Boolean = { true }) =
            shown.filter { !it.paused && wanted(it) && !sentToday(it.uid, type) }.map { it.uid }
        val greeting = FriendActions.greeting(hour)
        val actions = remember(sentVersion, shown, greeting) {
            listOf(
                TogetherAction(FriendActions.Action.GREET, greeting.label, reachable(greeting)) { onGreetAll(it, greeting) },
                TogetherAction(FriendActions.Action.POKE, "提醒記錄", reachable(FriendInteraction.POKE) { !it.loggedOn(today) }, onPokeAll),
                TogetherAction(FriendActions.Action.WATER, "提醒喝水", reachable(FriendInteraction.WATER) { !it.waterDoneOn(today) }, onWaterAll),
                TogetherAction(FriendActions.Action.CHEER, "幫忙加油", reachable(FriendInteraction.CHEER) { it.loggedOn(today) }, onCheerAll),
                TogetherAction(
                    FriendActions.Action.HUG,
                    "抱抱",
                    reachable(FriendInteraction.HUG) { it.moodOn(today) in setOf(Mood.TIRED, Mood.STRESSED) },
                    onHugAll,
                ),
                TogetherAction(FriendActions.Action.CHALLENGE, "一起挑戰", shown.filter { !it.paused }.map { it.uid }) {
                    everyone = false
                    challengeGroup = groupName?.let { _ -> it.toSet() }
                    creatingChallenge = true
                },
            )
        }
        FriendsSheet(onDismiss = { everyone = false }) {
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("大家的今天", style = MaterialTheme.typography.headlineSmall)
                val squad = remember(state.friends, today) { FriendSquad.of(state.friends, today) }
                SquadCard(squad)
                QuestionCard(
                    today = today,
                    myAnswer = state.account?.answerOn(today),
                    friends = state.friends,
                    busy = busy,
                    onAnswer = onAnswerQuestion,
                    likedToday = { sentToday(it, FriendInteraction.ANSWER_LIKE) },
                    onLike = { onSend(it, FriendInteraction.ANSWER_LIKE) },
                    onLikeAll = onLikeAllAnswers,
                    askedToday = { sentToday(it, FriendInteraction.ASK_ANSWER) },
                    onAskAll = onAskAllAnswers,
                )
                TogetherActions(groupName, actions, busy = busy)
                RankingCard(remember(state.account, state.friends, today) { StreakRanking.of(state.account?.asStatus(), state.friends, today) })
            }
        }
    }

    val visibleChallenges = state.challenges.filter { it.endDay >= today - 7 && it.id !in hiddenChallenges }
    val (finished, active) = visibleChallenges.partition { it.isFinished(today) }
    LaunchedEffect(finished.isEmpty()) { if (finished.isEmpty()) pastChallenges = false }
    val openChallenges = if (pastChallenges) finished else active.filter { it.id == openedChallenge }
    if (openChallenges.isNotEmpty()) {
        FriendsSheet(onDismiss = { openedChallenge = null; pastChallenges = false }) {
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(if (pastChallenges) "結束的挑戰" else "一起挑戰", style = MaterialTheme.typography.headlineSmall)
                openChallenges.forEach { c ->
                    val reminderType = if (c.type == Challenge.Type.WATER) FriendInteraction.WATER else FriendInteraction.POKE
                    val remindable = remember(c, sentVersion, state.friendshipByUid) {
                        c.pendingToday(today, state.account?.uid).map { it.uid }
                            .filter { it in state.friendshipByUid && !sentToday(it, reminderType) }
                    }
                    val highFivable = remember(c, sentVersion, state.friendshipByUid) {
                        c.highFiveTargets(today, state.account?.uid, state.friendshipByUid.keys)
                            .filterNot { sentToday(it, FriendInteraction.HIGH_FIVE) }
                    }
                    ChallengeCard(
                        c,
                        today,
                        state.account?.uid,
                        onDelete = { onDeleteChallenge(c) },
                        onLeave = { onLeaveChallenge(c) },
                        remindable = remindable,
                        busy = busy,
                        onRemind = { uids -> if (c.type == Challenge.Type.WATER) onWaterAll(uids) else onPokeAll(uids) },
                        highFivable = highFivable,
                        onHighFive = onHighFiveAll,
                        onAgain = run {
                            val again = state.friends.filter { f -> c.members.any { it.uid == f.uid } }
                            if (again.isEmpty()) null else ({ onCreateChallenge(c.type, c.days, again, c.note) })
                        },
                        onHide = {
                            hiddenChallenges = HiddenChallenges.hide(appContext, c.id, state.challenges.map { it.id })
                        },
                    )
                }
            }
        }
    }

    if (settings) {
        MySettingsSheet(
            account = state.account,
            today = today,
            busy = busy,
            friendGoalCounts = remember(state.friends, today) {
                app.fitbite.core.domain.WeekGoal.counts(state.friends.map { it.weekGoalOn(today) })
            },
            mutedNames = state.friends.filter { it.uid in muted }.associate { it.uid to it.name },
            onUnmute = { uid -> muted = app.fitbite.core.data.MutedFriends.toggle(appContext, uid) },
            onDismiss = { settings = false },
            onRename = { renaming = true },
            onBirthday = { settingBirthday = true },
            onSetPaused = onSetPaused,
            onSignOut = onSignOut,
            onDeleteCloud = onDeleteCloud,
            onSetMood = onSetMood,
            onSetWeekGoal = onSetWeekGoal,
            onShareMeals = onShareMeals,
            onUnshareMeals = onUnshareMeals,
            notice = notice,
        )
    }
    if (adding) {
        FriendsSheet(onDismiss = { adding = false }) {
            Column(
                Modifier.padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("加好友", style = MaterialTheme.typography.headlineSmall)
                AddFriendCards(
                    state.account?.code, busy, onShareCode, onShareApp, onError,
                    // 收起來才看得到「等對方接受」和小提示。
                    onAdd = {
                        adding = false
                        onAdd(it)
                    },
                )
            }
        }
    }

    // 送出邀請後捲回最上面，馬上看得到「等對方接受」。
    val listState = rememberLazyListState()
    var invited by remember { mutableStateOf(state.outgoing.size) }
    LaunchedEffect(state.outgoing.size) {
        if (state.outgoing.size > invited) listState.animateScrollToItem(0)
        invited = state.outgoing.size
    }

    // 置頂和有新消息的在前面，接著是最近有往來的。
    val people = shown.sortedWith(
        compareByDescending<FriendStatus> { it.uid in pinned }
            .thenByDescending { (unread[it.uid] ?: 0) > 0 }
            .thenByDescending { news[it.uid]?.atMillis ?: 0L }
            .thenBy { it.name },
    )
    val groupUnread = remember(state.groups, state.lastMessages, readVersion) {
        val now = System.currentTimeMillis()
        state.groups.filter { FriendTimeline.isUnread(state.lastMessages[it.id], ChatReadState.readAt(appContext, it.id), now) }.map { it.id }.toSet()
    }
    // 群組和好友排在同一份名單；選了好友分組時只看那一組的人。
    val chats: List<Any> = (people + if (groupName == null) state.groups else emptyList()).sortedWith(
        compareByDescending<Any> { it is FriendStatus && it.uid in pinned }
            .thenByDescending { if (it is FriendStatus) (unread[it.uid] ?: 0) > 0 else (it as FriendGroup).id in groupUnread }
            .thenByDescending {
                (if (it is FriendStatus) news[it.uid]?.atMillis else state.lastMessages[(it as FriendGroup).id]?.createdAtMillis) ?: 0L
            },
    )
    LazyColumn(
        state = listState,
        modifier = modifier.centered(SingleColumnWidth),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp + LocalBarInset.current),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("好友", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                IconButton(onClick = { adding = true }) { FitIcon(FitIcons.UserPlus, description = "加好友") }
                IconButton(onClick = { settings = true }) { FitIcon(FitIcons.GearSix, description = "我的好友設定") }
            }
        }
        if (state.incoming.isNotEmpty()) {
            item(key = "invites") { InvitesCard(state.incoming, busy, onAccept, onDecline) }
        }
        // 有好友之後才問通知，一個人用時不打擾。
        if (state.friends.isNotEmpty()) item { NotificationPermissionCard() }
        if (groupOptions.isNotEmpty()) {
            item {
                SegmentedSelector(groupOptions.map { it to it }, activeGroup ?: app.fitbite.core.domain.FriendGroups.ALL, { groupFilter = it })
            }
        }
        if (chats.isNotEmpty() || state.outgoing.isNotEmpty() || pet != null) {
            item(key = "people") {
                GroupCard {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        val rows: List<@Composable () -> Unit> = buildList {
                            state.outgoing.forEach { f -> add { OutgoingRow(f, busy) { onCancel(f) } } }
                            chats.forEach { chat ->
                                if (chat is FriendStatus) {
                                    add { FriendRow(chat, today, news[chat.uid], unread[chat.uid] ?: 0, sparks[chat.uid]) { talkWith = chat.uid } }
                                } else if (chat is FriendGroup) {
                                    val last = state.lastMessages[chat.id]
                                    val sender = if (last?.mine == true) "你" else chat.memberName(last?.from.orEmpty(), state.friends, state.account?.uid)
                                    add { GroupRow(chat, last, sender, chat.id in groupUnread) { groupTalk = chat.id } }
                                }
                            }
                            // 預設好友：自己的夥伴，不算進好友人數。
                            if (pet != null) add { PetRow(pet, onOpenPet) }
                            if (state.friends.size > 1) {
                                add { LinkRow(FitIcons.Plus, "建立群組", "和幾位好友一起聊天") { creatingGroup = true } }
                            }
                        }
                        rows.forEachIndexed { i, row ->
                            if (i > 0) PersonDivider()
                            row()
                        }
                    }
                }
            }
        }
        if (state.friends.isEmpty()) {
            item { SectionLabel("找朋友一起") }
            item { AddFriendCards(state.account?.code, busy, onShareCode, onShareApp, onError, onAdd) }
        } else {
            item {
                GroupCard {
                    LinkRow(FitIcons.UsersThree, "大家的今天", FriendSquad.of(state.friends, today).headline()) { everyone = true }
                }
            }
            item { SectionLabel("一起挑戰") }
            item {
                GroupCard {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        active.forEach { c ->
                            LinkRow(
                                FitIcons.Trophy,
                                "${c.type.label} ${c.days} 天",
                                "${c.dayLabel(today)} · 今天 ${c.doneTodayCount(today)} / ${c.members.size} 人完成",
                            ) { openedChallenge = c.id }
                            RowDivider()
                        }
                        LinkRow(FitIcons.Plus, "約朋友一起挑戰", "一起連續記錄、喝水或好好吃三餐") { creatingChallenge = true }
                        if (finished.isNotEmpty()) {
                            RowDivider()
                            LinkRow(FitIcons.Medal, "結束的挑戰", "看看成果，或再約一次") { pastChallenges = true }
                        }
                    }
                }
            }
        }
    }
}

/** 別人想加你的好友邀請，放在最上面才不會漏看。 */
@Composable
private fun InvitesCard(
    incoming: List<Friendship>,
    busy: Boolean,
    onAccept: (Friendship) -> Unit,
    onDecline: (Friendship) -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    Box(Modifier.fillMaxWidth().cardShadow(shape).heroBackground(shape)) {
        OnHero {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionLabel("好友邀請")
                incoming.forEach { f ->
                    Text("${f.otherName} 想加你好友", style = MaterialTheme.typography.titleMedium)
                    EvenGrid(maxColumns = 2) {
                        PillButton("婉拒", { onDecline(f) }, enabled = !busy)
                        PillButton("接受", { onAccept(f) }, filled = true, enabled = !busy)
                    }
                }
            }
        }
    }
}

/** 右上角齒輪打開的頁面：今天想分享的事，和帳號設定。 */
@Composable
private fun MySettingsSheet(
    account: MyAccount?,
    today: Long,
    busy: Boolean,
    friendGoalCounts: Map<app.fitbite.core.domain.WeekGoal, Int>,
    mutedNames: Map<String, String>,
    onUnmute: (String) -> Unit,
    onDismiss: () -> Unit,
    onRename: () -> Unit,
    onBirthday: () -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onDeleteCloud: () -> Unit,
    onSetMood: (Mood?) -> Unit,
    onSetWeekGoal: (app.fitbite.core.domain.WeekGoal?) -> Unit,
    onShareMeals: () -> Unit,
    onUnshareMeals: () -> Unit,
    notice: @Composable () -> Unit,
) {
    var help by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var notifySettings by remember { mutableStateOf(false) }
    FriendsSheet(onDismiss = onDismiss, notice = notice) {
        MyFriendSettings(
            account = account,
            busy = busy,
            onRename = onRename,
            onBirthday = onBirthday,
            onNotify = { notifySettings = true },
            onHelp = { help = true },
            onSetPaused = onSetPaused,
            onSignOut = {
                onDismiss()
                onSignOut()
            },
            onDeleteCloud = { deleting = true },
            sharing = {
                if (account != null) MySharing(account, today, busy, friendGoalCounts, onSetMood, onSetWeekGoal, onShareMeals, onUnshareMeals)
            },
        )
    }
    if (help) FriendsHelpDialog(onDismiss = { help = false })
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("刪除雲端好友資料？") },
            text = { Text("好友關係、聊天、收到的互動、你發起的挑戰和登入帳號都會永久刪除。手機裡的飲食紀錄不受影響。按下後要先用同一個 Google 帳號登入，確認是你本人。") },
            confirmButton = {
                TextButton(onClick = { deleting = false; onDismiss(); onDeleteCloud() }) {
                    Text("永久刪除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("取消") } },
        )
    }
    if (notifySettings) FriendNotifyDialog(onDismiss = { notifySettings = false }, mutedNames = mutedNames, onUnmute = onUnmute)
}

/** 自己決定要不要讓好友看到的事：心情、這週的小目標、今天吃了什麼。 */
@Composable
private fun MySharing(
    account: MyAccount,
    today: Long,
    busy: Boolean,
    friendGoalCounts: Map<app.fitbite.core.domain.WeekGoal, Int>,
    onSetMood: (Mood?) -> Unit,
    onSetWeekGoal: (app.fitbite.core.domain.WeekGoal?) -> Unit,
    onShareMeals: () -> Unit,
    onUnshareMeals: () -> Unit,
) {
    GroupCard {
        Column(Modifier.padding(16.dp)) {
            val current = Mood.today(account.mood, account.moodDay, today)
            Text(
                if (current == null) "今天心情如何？分享給好友" else "今天的心情：${current.emoji} ${current.label}",
                style = MaterialTheme.typography.bodyMedium,
            )
            ChipGroup(
                options = Mood.entries.map { it to "${it.emoji} ${it.label}" },
                selected = setOfNotNull(current),
                onToggle = { onSetMood(if (it == current) null else it) },
                modifier = Modifier.padding(top = 8.dp),
                enabled = { !busy },
            )
            val goal = app.fitbite.core.domain.WeekGoal.current(account.weekGoal, account.weekGoalDay, today)
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
            Text(
                if (goal == null) "這週想培養什麼小習慣？選一個讓好友幫你加油" else "這週的小目標：${goal.text}",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (friendGoalCounts.isNotEmpty()) {
                Text("數字是這週也選了這個的好友人數", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ChipGroup(
                options = app.fitbite.core.domain.WeekGoal.entries.map { it to app.fitbite.core.domain.WeekGoal.chipLabel(it, friendGoalCounts[it] ?: 0) },
                selected = setOfNotNull(goal),
                onToggle = { onSetWeekGoal(if (it == goal) null else it) },
                modifier = Modifier.padding(top = 8.dp),
                enabled = { !busy },
            )
            val sharedMeals = if (account.mealsDay == today) account.meals else emptyList()
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
            Text(
                if (sharedMeals.isEmpty()) "想讓好友看看你今天吃什麼嗎？只會分享餐點名稱，不含熱量。"
                else MealShare.summary(sharedMeals),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                PillButton(if (sharedMeals.isEmpty()) "分享今天的餐點" else "更新分享", onShareMeals, enabled = !busy)
                if (sharedMeals.isNotEmpty()) {
                    TextButton(onClick = onUnshareMeals, enabled = !busy) { Text("取消分享") }
                }
            }
        }
    }
}

/** 兩張卡：把我的代碼給朋友，或輸入朋友給的代碼。 */
@Composable
fun AddFriendCards(
    myCode: String?,
    busy: Boolean,
    onShare: (String) -> Unit,
    onShareApp: () -> Unit,
    onError: (String) -> Unit,
    onAdd: (String) -> Unit,
) {
    var typed by rememberSaveable { mutableStateOf("") }
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@rememberLauncherForActivityResult
        val scanned = FriendCode.fromQr(contents)
        if (scanned == null) onError("這不是 FitBite 的好友 QR code") else onAdd(scanned)
    }
    var showQr by remember { mutableStateOf(false) }
    if (showQr && myCode != null) MyQrDialog(myCode, onDismiss = { showQr = false })
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FriendsPanel {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("把我的代碼給朋友", style = MaterialTheme.typography.titleMedium)
                Text(
                    myCode?.chunked(3)?.joinToString(" ") ?: "產生中…",
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                PrimaryButton(text = "傳給朋友", enabled = myCode != null, onClick = { myCode?.let(onShare) })
                EvenGrid(maxColumns = 2) {
                    PillButton("顯示 QR code", { showQr = true }, enabled = myCode != null)
                    PillButton("傳 App 安裝檔", onShareApp)
                }
            }
        }
        FriendsPanel {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("朋友給我代碼", style = MaterialTheme.typography.titleMedium)
                TextBox(
                    value = typed,
                    // 直接貼上朋友傳來的整段邀請訊息也可以，會自動抓出代碼。
                    onValueChange = { input ->
                        typed = if (input.length > 8) FriendCode.extract(input) ?: input.uppercase().take(8) else input.uppercase()
                    },
                    placeholder = "輸入代碼，或貼上整段訊息",
                )
                EvenGrid(maxColumns = 2) {
                    PillButton("掃描 QR code", { scanner.launch(friendScanOptions()) }, enabled = !busy)
                    PillButton(
                        "送出邀請",
                        {
                            onAdd(typed)
                            typed = ""
                        },
                        filled = true,
                        enabled = !busy && typed.isNotBlank(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SquadCard(squad: FriendSquad) {
    val brand = app.fitbite.core.designsystem.theme.LocalBrandPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow()
            .then(Modifier.heroBackground(MaterialTheme.shapes.large)),
    ) {
        OnHero {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("今日好友小隊", style = MaterialTheme.typography.labelLarge, color = brand.onHero.copy(alpha = 0.7f))
                Text(squad.headline(), style = MaterialTheme.typography.titleLarge, color = brand.onHero, modifier = Modifier.padding(top = 4.dp))
                if (squad.sharing > 0) {
                    ThinBar(squad.logged.toFloat() / squad.sharing, Modifier.padding(vertical = 10.dp), track = brand.heroRingTrack)
                    Text(
                        squad.detailLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun RankingCard(ranking: List<StreakRanking.Entry>) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) ranking else ranking.take(5)
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("連續記錄排行", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "比的是習慣，不是吃多少",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            shown.forEach { e ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RankMark(e)
                    Text(
                        if (e.isMe) "${e.name}（我）" else e.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (e.isMe) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (e.streak > 0) "${e.streak} 天" else "重新開始",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (ranking.size > 5) {
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "收起" else "看全部 ${ranking.size} 位") }
            }
        }
    }
}

/** 名次：前三名用獎牌圖示；還沒開始連續記錄的人沒有名次。 */
@Composable
private fun RankMark(entry: StreakRanking.Entry) {
    Box(modifier = Modifier.padding(end = 8.dp).widthIn(min = 28.dp), contentAlignment = Alignment.Center) {
        when {
            entry.streak <= 0 -> Text("–", color = MaterialTheme.colorScheme.onSurfaceVariant)
            entry.rank <= 3 -> Text(listOf("🥇", "🥈", "🥉")[entry.rank - 1])
            else -> Text("${entry.rank}", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun RenameDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("朋友看到的名稱") },
        text = { TextBox(value = name, onValueChange = { name = it.take(20) }, placeholder = "暱稱") },
        confirmButton = { TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text("儲存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun GroupDialog(friendName: String, current: String?, onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    var picked by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("$friendName 的分組") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "只有你看得到，分組後可以在好友清單上方篩選。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SegmentedSelector(
                    (listOf<String?>(null) + app.fitbite.core.domain.FriendGroups.PRESETS).map { it to (it ?: "不分組") },
                    picked,
                    { picked = it },
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(picked) }) { Text("儲存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun NoteDialog(friendName: String, current: String, onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    var note by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("給 $friendName 的備註") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "只有你看得到，例如「不吃辣」「喜歡珍奶」。會顯示在「我們的小檔案」。留空就刪掉。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextBox(value = note, onValueChange = { note = it.take(app.fitbite.core.domain.FriendNote.MAX) }, placeholder = "備註")
            }
        },
        confirmButton = { TextButton(onClick = { onSave(note) }) { Text("儲存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun NicknameDialog(current: String, originalName: String?, onDismiss: () -> Unit, onSave: (String?) -> Unit) {
    // 從目前的暱稱開始；沒有暱稱就留空，避免把對方現在的名稱存成暱稱、之後對方改名卻看不到。
    var name by rememberSaveable { mutableStateOf(current) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("幫好友取暱稱") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "暱稱只有你看得到${originalName?.let { "，對方自己取的名稱是「$it」" } ?: ""}。留空就用回原本的名稱。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextBox(value = name, onValueChange = { name = it.take(FriendNickname.MAX) }, placeholder = originalName ?: "暱稱")
            }
        },
        confirmButton = { TextButton(onClick = { onSave(name) }) { Text("儲存") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
internal fun FriendsPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

@Composable
private fun BirthdayDialog(current: String?, onDismiss: () -> Unit, onSave: (String) -> Boolean, onSaved: () -> Unit) {
    val start = Birthday.parse(current)?.let { "${it.monthValue}/${it.dayOfMonth}" }.orEmpty()
    var text by rememberSaveable { mutableStateOf(start) }
    var error by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("我的生日") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "只存月份和日期，不存年份。生日當天好友會看到提醒，可以跟你說生日快樂。留空就清除。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextBox(value = text, onValueChange = { text = it.take(10); error = false }, placeholder = "例如 3/14")
                if (error) {
                    Text(
                        "看不懂這個日期，請用「月/日」，例如 3/14",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (onSave(text)) onSaved() else error = true }) { Text("儲存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

private fun InboxItem.receivedOn(today: Long): Boolean = receivedDay() == today

internal fun InboxItem.receivedDay(): Long =
    java.time.Instant.ofEpochMilli(createdAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()

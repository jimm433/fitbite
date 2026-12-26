package app.fitbite.feature.friends

import app.fitbite.core.designsystem.component.OnHero
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.heroBackground
import android.content.Context
import android.content.Intent
import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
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
import app.fitbite.core.mascot.mascotPortrait
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.ui.Modifier
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.FitIcon
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.SolidColor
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
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.FriendNicknames
import app.fitbite.core.data.PinnedFriends
import app.fitbite.core.data.SocialStats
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
import app.fitbite.core.domain.FriendSort
import app.fitbite.core.domain.FriendFeed
import app.fitbite.core.domain.FriendSquad
import app.fitbite.core.domain.Mood
import app.fitbite.core.domain.PetFriend
import app.fitbite.core.domain.PetSnack
import app.fitbite.core.domain.InteractionStreak
import app.fitbite.core.domain.ReceivedWeek
import app.fitbite.core.domain.MealShare
import app.fitbite.core.domain.StreakRanking
import app.fitbite.core.domain.WeeklyWarmth
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import android.util.Log
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun FriendsRoute(
    modifier: Modifier = Modifier,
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
                onRemoveFriend = { viewModel.remove(it, "已移除好友") },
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
                onDeleteCloud = viewModel::deleteCloudData,
                onInboxSeen = viewModel::markRead,
                onDeleteInbox = viewModel::deleteInbox,
                onCreateChallenge = viewModel::createChallenge,
                onThank = viewModel::thank,
                onThankAll = viewModel::thankAll,
                onSetPaused = viewModel::setPaused,
                onError = viewModel::showError,
                onDeleteChallenge = viewModel::deleteChallenge,
                onPokeAll = viewModel::pokeAll,
                onWaterAll = viewModel::waterAll,
                onCheerAll = viewModel::cheerAll,
                onHighFiveAll = viewModel::highFiveAll,
                onHugAll = viewModel::hugAll,
                onHappyAll = viewModel::happyAll,
                onEatWellAll = viewModel::eatWellAll,
                onGreetAll = viewModel::greetAll,
                onLikeAllAnswers = viewModel::likeAllAnswers,
                onAskAllAnswers = viewModel::askAllAnswers,
                onLikeAllMeals = viewModel::likeAllMeals,
                onSetMood = viewModel::setMood,
                onSetWeekGoal = viewModel::setWeekGoal,
                onShareMeals = viewModel::shareMeals,
                onUnshareMeals = viewModel::unshareMeals,
                recentFoods = recentFoods,
                onRecommend = viewModel::recommend,
                onSendSnack = viewModel::sendSnack,
                onMorningCall = viewModel::sendMorningCall,
                onQuote = viewModel::sendQuote,
                onSetNickname = viewModel::setNickname,
                onSaveFood = viewModel::saveRecommendedFood,
                onAnswerQuestion = viewModel::answerQuestion,
            )
        }
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp),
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
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 32.dp),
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
    onThank: (InboxItem) -> Unit = {},
    onThankAll: (List<InboxItem>) -> Unit = {},
    onSetPaused: (Boolean) -> Unit = {},
    onError: (String) -> Unit = {},
    onShareApp: () -> Unit = {},
    onPokeAll: (List<String>) -> Unit = {},
    onWaterAll: (List<String>) -> Unit = {},
    onCheerAll: (List<String>) -> Unit = {},
    onHighFiveAll: (List<String>) -> Unit = {},
    onHugAll: (List<String>) -> Unit = {},
    onHappyAll: (List<String>) -> Unit = {},
    onEatWellAll: (List<String>) -> Unit = {},
    onGreetAll: (List<String>, FriendInteraction) -> Unit = { _, _ -> },
    onLikeAllAnswers: (List<String>) -> Unit = {},
    onAskAllAnswers: (List<String>) -> Unit = {},
    onLikeAllMeals: (List<String>) -> Unit = {},
    onSetMood: (Mood?) -> Unit = {},
    onSetWeekGoal: (app.fitbite.core.domain.WeekGoal?) -> Unit = {},
    onShareMeals: () -> Unit = {},
    onUnshareMeals: () -> Unit = {},
    recentFoods: List<DiaryEntry> = emptyList(),
    onRecommend: (FriendStatus, DiaryEntry) -> Unit = { _, _ -> },
    onSendSnack: (FriendStatus, PetSnack) -> Unit = { _, _ -> },
    onMorningCall: (FriendStatus) -> Unit = {},
    onQuote: (FriendStatus) -> Unit = {},
    onSaveFood: (InboxItem) -> Unit = {},
    onAnswerQuestion: (String) -> Unit = {},
    onSetNickname: (String, String?) -> Unit = { _, _ -> },
    pet: PetFriend? = null,
) {
    val today = LocalDate.now().toEpochDay()
    var renaming by remember { mutableStateOf(false) }
    var settingBirthday by remember { mutableStateOf(false) }
    var removing by remember { mutableStateOf<Friendship?>(null) }
    var creatingChallenge by remember { mutableStateOf(false) }
    var challengeWith by remember { mutableStateOf<String?>(null) }
    var challengeGroup by remember { mutableStateOf<Set<String>?>(null) }
    var chatWith by remember { mutableStateOf<FriendStatus?>(null) }
    // 從留言通知點進來：好友清單載入後直接打開那位的聊天。
    val pendingChat by PendingChat.uid.collectAsStateWithLifecycle()
    LaunchedEffect(pendingChat, state.friends) {
        val uid = pendingChat ?: return@LaunchedEffect
        state.friends.firstOrNull { it.uid == uid }?.let {
            chatWith = it
            PendingChat.uid.value = null
        }
    }
    var recommendTo by remember { mutableStateOf<FriendStatus?>(null) }
    var snackTo by remember { mutableStateOf<FriendStatus?>(null) }
    var memoriesOf by remember { mutableStateOf<FriendStatus?>(null) }
    var nicknaming by remember { mutableStateOf<FriendStatus?>(null) }
    var noting by remember { mutableStateOf<FriendStatus?>(null) }
    var noteVersion by remember { mutableStateOf(0) }
    var grouping by remember { mutableStateOf<FriendStatus?>(null) }
    var groupVersion by remember { mutableStateOf(0) }
    var groupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var pickedSection by rememberSaveable { mutableStateOf<FriendsSection?>(null) }
    var sort by rememberSaveable { mutableStateOf(FriendSort.NAME) }
    var together by rememberSaveable { mutableStateOf(false) }
    // 還沒選過時：有好友先看「今天」，沒好友先看「好友」去加人。
    val section = pickedSection ?: if (state.friends.isEmpty()) FriendsSection.FRIENDS else FriendsSection.TODAY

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
        val lines = remember(f, today, talked, noteVersion, state.challenges, state.account, state.inbox) {
            listOfNotNull(
                app.fitbite.core.domain.FriendNote.line(app.fitbite.core.data.FriendNotes.get(ctx, f.uid)),
                app.fitbite.core.domain.MutualCare.line(
                    app.fitbite.core.data.InteractionDays.get(ctx, f.uid),
                    state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                    today,
                ),
                app.fitbite.core.domain.MutualCare.streakLine(
                    app.fitbite.core.data.InteractionDays.get(ctx, f.uid),
                    state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                    today,
                ),
                app.fitbite.core.domain.MutualCare.bestLine(
                    app.fitbite.core.data.SocialStats.bestMutualStreakWith(ctx, f.uid),
                    app.fitbite.core.domain.MutualCare.streak(
                        app.fitbite.core.data.InteractionDays.get(ctx, f.uid),
                        state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                        today,
                    ),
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
                    app.fitbite.core.domain.FriendMemories.habitsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.warmUpsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.coolDownsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.goodLucksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.yearThanksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.wellDonesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.newWeeksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.veggiesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.eveningWalksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.brunchesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.mealPrepsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.slowEatsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.cooksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.stairsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.tryNewReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.picnicsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.warmSoupsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.teaBreaksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.bedtimeStretchesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.waterBottlesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.eyeRestsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.groceriesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.restDaysReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.bentosReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.posturesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.songsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.familyCallsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.lunchNapsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.sunsetsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.journalsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.freshAirsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.tidyUpsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.hobbiesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.plantCaresReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.praisesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.readPagesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.stargazesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.funniesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.recipesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.thinkingOfYouReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.smilesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.puzzlesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.weatherTalksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.colorTalksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.scentTalksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.breakfastTalksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.discoveriesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.animalTalksReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.smallWinsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.seasonsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.lifeTipsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.childhoodsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.hometownsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.quotesSharedReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.kindActsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.comfortItemsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.placesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.gratefulsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.dreamsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.photosReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.lookForwardsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.learnNewReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.showRecsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.weekendPlansReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.sceneriesReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.kindsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.topReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                    app.fitbite.core.domain.FriendMemories.clapsReceived(state.inbox.filter { it.fromUid == f.uid }.map { it.type }),
                ) +
                app.fitbite.core.domain.FriendMemories.recentReceived(
                    state.inbox.filter { it.fromUid == f.uid }.sortedByDescending { it.createdAtMillis }.map { it.receivedDay() to it.text },
                    today,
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
                chatWith = f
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

    chatWith?.let { f ->
        ChatSheet(friendUid = f.uid, friendName = f.name, onDismiss = { chatWith = null }, onError = onError, friend = f,
            lastInteraction = InteractionStreak.lastDay(
                app.fitbite.core.data.InteractionDays.get(LocalContext.current, f.uid),
                state.inbox.filter { it.fromUid == f.uid }.map { it.receivedDay() }.toSet(),
            ),
            myWeekGoal = state.account?.let {
                app.fitbite.core.domain.WeekGoal.current(it.weekGoal, it.weekGoalDay, java.time.LocalDate.now().toEpochDay())
            },
            challenges = state.challenges,
            myAnswer = state.account?.answerOn(java.time.LocalDate.now().toEpochDay()),
            myMood = state.account?.takeIf { !it.paused }?.let { Mood.today(it.mood, it.moodDay, java.time.LocalDate.now().toEpochDay()) },
            myMeals = state.account?.takeIf { it.mealsDay == java.time.LocalDate.now().toEpochDay() && !it.paused }?.meals.orEmpty(),
            receivedToday = state.inbox.filter { it.fromUid == f.uid && it.receivedDay() == java.time.LocalDate.now().toEpochDay() }.map { it.type },
            mutualDays = app.fitbite.core.domain.MutualCare.days(
                app.fitbite.core.data.InteractionDays.get(LocalContext.current, f.uid),
                state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                java.time.LocalDate.now().toEpochDay(),
            ),
            mutualStreak = app.fitbite.core.domain.MutualCare.streak(
                app.fitbite.core.data.InteractionDays.get(LocalContext.current, f.uid),
                state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                java.time.LocalDate.now().toEpochDay(),
            ),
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

    val appContext = LocalContext.current.applicationContext
    var pinned by remember { mutableStateOf(PinnedFriends.get(appContext)) }
    var muted by remember { mutableStateOf(app.fitbite.core.data.MutedFriends.get(appContext)) }
    val groups = remember(groupVersion) { app.fitbite.core.data.FriendGroupStore.all(appContext) }
    val groupOptions = app.fitbite.core.domain.FriendGroups.filterOptions(groups)
    val activeGroup = groupFilter?.takeIf { it in groupOptions }
    // 關掉聊天或好友狀態更新時重新看一次有沒有新留言。
    val unreadChats = remember(chatWith, state.friends) { ChatReadState.unreadUids(appContext) }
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
    val interactionStreaks = remember(state.friends, state.inbox, today, sentVersion) {
        val received = state.inbox.groupBy({ it.fromUid }, { it.receivedDay() })
        state.friends.associate {
            it.uid to InteractionStreak.of(
                app.fitbite.core.data.InteractionDays.get(appContext, it.uid),
                received[it.uid].orEmpty().toSet(),
                today,
            )
        }
    }
    val lastInteractions = remember(state.friends, state.inbox, sentVersion) {
        val received = state.inbox.groupBy({ it.fromUid }, { it.receivedDay() })
        state.friends.associate {
            it.uid to InteractionStreak.lastDay(
                app.fitbite.core.data.InteractionDays.get(appContext, it.uid),
                received[it.uid].orEmpty().toSet(),
            )
        }
    }
    val weeklyBuddy = remember(state.friends, state.inbox, today, sentVersion) {
        val received = state.inbox.groupBy({ it.fromUid }, { it.receivedDay() })
        app.fitbite.core.domain.WeeklyBuddy.line(
            state.friends.associate {
                it.name to app.fitbite.core.domain.WeeklyBuddy.daysWithin(
                    app.fitbite.core.data.InteractionDays.get(appContext, it.uid) + received[it.uid].orEmpty(),
                    today,
                )
            },
        )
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
    // 記下跟好友連續互相關心最長幾天（「天天惦記」徽章）。
    LaunchedEffect(state.friends, state.inbox, today) {
        state.friends.maxOfOrNull { f ->
            app.fitbite.core.domain.MutualCare.streak(
                app.fitbite.core.data.InteractionDays.get(appContext, f.uid),
                state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                today,
            ).also { SocialStats.recordMutualStreakWith(appContext, f.uid, it) }
        }?.let { SocialStats.recordMutualStreak(appContext, it) }
    }
    LaunchedEffect(state.challenges) {
        SocialStats.recordChallengesFinished(appContext, state.challenges.filter { it.isFinished(today) }.map { it.id })
    }
    // 切到「今天」看得到收到的互動時才算已讀。
    LaunchedEffect(state.inbox, section) {
        if (section != FriendsSection.TODAY) return@LaunchedEffect
        delay(2_000)
        onInboxSeen(state.inbox)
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
            text = { Text("移除後雙方都看不到彼此的狀態，之後可以再用代碼加回來。") },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveFriend(f)
                    removing = null
                }) { Text("移除") }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text("取消") } },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { Text("好友", style = MaterialTheme.typography.headlineMedium) }
        item {
            val unreadCount = state.inbox.count { !it.read }
            SegmentedSelector(
                listOf(
                    FriendsSection.TODAY to if (unreadCount > 0) "今天（$unreadCount）" else "今天",
                    FriendsSection.FRIENDS to "好友",
                    FriendsSection.CHALLENGES to "挑戰",
                ),
                section,
                { pickedSection = it },
            )
        }
        // 有好友之後才問通知，一個人用時不打擾。
        if (section == FriendsSection.TODAY && state.friends.isNotEmpty()) item { NotificationPermissionCard() }
        item {
            MyCard(
                mutedNames = state.friends.filter { it.uid in muted }.associate { it.uid to it.name },
                onUnmute = { uid -> muted = app.fitbite.core.data.MutedFriends.toggle(appContext, uid) },
                account = state.account,
                onShare = onShareCode,
                onRename = { renaming = true },
                onBirthday = { settingBirthday = true },
                onSignOut = onSignOut,
                onDeleteCloud = onDeleteCloud,
                onSetPaused = onSetPaused,
                today = today,
                busy = busy,
                onSetMood = onSetMood,
                onSetWeekGoal = onSetWeekGoal,
                onShareMeals = onShareMeals,
                onUnshareMeals = onUnshareMeals,
                holidayLine = FriendInteraction.seasonalWishOn(today)?.let { h ->
                    FriendInteraction.holidayReceivedLine(h, state.inbox.count { it.type == h && it.receivedOn(today) })
                },
                birthdayWishes = state.inbox.count { it.type == FriendInteraction.BIRTHDAY && it.receivedOn(today) },
                friendGoalCounts = remember(state.friends, today) {
                    app.fitbite.core.domain.WeekGoal.counts(state.friends.map { it.weekGoalOn(today) })
                },
                goalCheerers = state.inbox
                    .filter { it.type == FriendInteraction.GOAL_CHEER && it.receivedDay() >= app.fitbite.core.domain.WeekGoal.weekStart(today) }
                    .map { it.fromUid }
                    .toSet().size,
                snacksToday = state.inbox.filter { it.type == FriendInteraction.SNACK && it.receivedOn(today) }.map { it.snack },
                likesLine = listOfNotNull(
                    app.fitbite.core.domain.CareHint.likesLine(
                        state.inbox.count { (it.type == FriendInteraction.MEAL_LIKE || it.type == FriendInteraction.ANSWER_LIKE) && it.receivedOn(today) },
                    ),
                    app.fitbite.core.domain.CareHint.happyLine(
                        state.inbox.filter { it.type == FriendInteraction.HAPPY_TOO && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.invitesLine(
                        state.inbox.filter { (it.type == FriendInteraction.LUNCH || it.type == FriendInteraction.DINNER) && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                        state.inbox.filter { it.type == FriendInteraction.WEEKEND_WALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.stretchLine(
                        state.inbox.filter { it.type == FriendInteraction.STRETCH && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.pendingLine(
                        state.inbox
                            .filter { (FriendFeed.inviteLine(it.type) != null || it.type == FriendInteraction.STRETCH) && it.receivedOn(today) }
                            .filterNot { sentToday(it.fromUid, it.type) || sentToday(it.fromUid, FriendInteraction.THANKS) }
                            .map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.phoneDownLine(
                        state.inbox.filter { it.type == FriendInteraction.PHONE_DOWN && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.habitWeekLine(
                        SocialStats.habitInvitesBetween(appContext, app.fitbite.core.domain.CareHint.weekStart(today), today),
                    ),
                    FriendInteraction.holidayEveLine(today),
                    app.fitbite.core.domain.CareHint.yearEndLine(today, SocialStats.interactionsSent(appContext), SocialStats.receivedTotal(appContext)),
                    app.fitbite.core.domain.CareHint.clapLine(
                        state.inbox.filter { it.type == FriendInteraction.QUEST_CLAP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.newWeekLine(
                        state.inbox.filter { it.type == FriendInteraction.NEW_WEEK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.wellDoneLine(
                        state.inbox.filter { it.type == FriendInteraction.WELL_DONE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.mealPrepLine(
                        state.inbox.filter { it.type == FriendInteraction.MEAL_PREP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.slowEatLine(
                        state.inbox.filter { it.type == FriendInteraction.SLOW_EAT && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.cookLine(
                        state.inbox.filter { it.type == FriendInteraction.COOK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.stairsLine(
                        state.inbox.filter { it.type == FriendInteraction.STAIRS && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.tryNewLine(
                        state.inbox.filter { it.type == FriendInteraction.TRY_NEW && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.picnicLine(
                        state.inbox.filter { it.type == FriendInteraction.PICNIC && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.warmSoupLine(
                        state.inbox.filter { it.type == FriendInteraction.WARM_SOUP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.teaBreakLine(
                        state.inbox.filter { it.type == FriendInteraction.TEA_BREAK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.bedtimeStretchLine(
                        state.inbox.filter { it.type == FriendInteraction.BEDTIME_STRETCH && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.waterBottleLine(
                        state.inbox.filter { it.type == FriendInteraction.WATER_BOTTLE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.eyeRestLine(
                        state.inbox.filter { it.type == FriendInteraction.EYE_REST && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.groceryLine(
                        state.inbox.filter { it.type == FriendInteraction.GROCERY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.restDayLine(
                        state.inbox.filter { it.type == FriendInteraction.REST_DAY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.bentoLine(
                        state.inbox.filter { it.type == FriendInteraction.BENTO && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.postureLine(
                        state.inbox.filter { it.type == FriendInteraction.POSTURE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.songLine(
                        state.inbox.filter { it.type == FriendInteraction.SONG && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.callFamilyLine(
                        state.inbox.filter { it.type == FriendInteraction.CALL_FAMILY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.lunchNapLine(
                        state.inbox.filter { it.type == FriendInteraction.LUNCH_NAP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.sunsetLine(
                        state.inbox.filter { it.type == FriendInteraction.SUNSET && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.journalLine(
                        state.inbox.filter { it.type == FriendInteraction.JOURNAL && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.freshAirLine(
                        state.inbox.filter { it.type == FriendInteraction.FRESH_AIR && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.tidyUpLine(
                        state.inbox.filter { it.type == FriendInteraction.TIDY_UP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.hobbyLine(
                        state.inbox.filter { it.type == FriendInteraction.HOBBY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.plantCareLine(
                        state.inbox.filter { it.type == FriendInteraction.PLANT_CARE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.praiseLine(
                        state.inbox.filter { it.type == FriendInteraction.PRAISE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.readPagesLine(
                        state.inbox.filter { it.type == FriendInteraction.READ_PAGES && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.stargazeLine(
                        state.inbox.filter { it.type == FriendInteraction.STARGAZE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.funnyLine(
                        state.inbox.filter { it.type == FriendInteraction.FUNNY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.recipeLine(
                        state.inbox.filter { it.type == FriendInteraction.RECIPE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.thinkingOfYouLine(
                        state.inbox.filter { it.type == FriendInteraction.THINKING_OF_YOU && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.smileLine(
                        state.inbox.filter { it.type == FriendInteraction.SEND_SMILE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.puzzleLine(
                        state.inbox.filter { it.type == FriendInteraction.PUZZLE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.weatherTalkLine(
                        state.inbox.filter { it.type == FriendInteraction.WEATHER_TALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.colorTalkLine(
                        state.inbox.filter { it.type == FriendInteraction.COLOR_TALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.scentTalkLine(
                        state.inbox.filter { it.type == FriendInteraction.SCENT_TALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.breakfastTalkLine(
                        state.inbox.filter { it.type == FriendInteraction.BREAKFAST_TALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.discoveryLine(
                        state.inbox.filter { it.type == FriendInteraction.DISCOVERY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.animalTalkLine(
                        state.inbox.filter { it.type == FriendInteraction.ANIMAL_TALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.smallWinLine(
                        state.inbox.filter { it.type == FriendInteraction.SMALL_WIN && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.seasonLine(
                        state.inbox.filter { it.type == FriendInteraction.SEASON && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.lifeTipLine(
                        state.inbox.filter { it.type == FriendInteraction.LIFE_TIP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.childhoodLine(
                        state.inbox.filter { it.type == FriendInteraction.CHILDHOOD && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.hometownLine(
                        state.inbox.filter { it.type == FriendInteraction.HOMETOWN && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.shareQuoteLine(
                        state.inbox.filter { it.type == FriendInteraction.SHARE_QUOTE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.kindActLine(
                        state.inbox.filter { it.type == FriendInteraction.KIND_ACT && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.comfortItemLine(
                        state.inbox.filter { it.type == FriendInteraction.COMFORT_ITEM && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.placeLine(
                        state.inbox.filter { it.type == FriendInteraction.DREAM_PLACE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.gratefulLine(
                        state.inbox.filter { it.type == FriendInteraction.GRATEFUL && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.dreamLine(
                        state.inbox.filter { it.type == FriendInteraction.DREAM && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.photoLine(
                        state.inbox.filter { it.type == FriendInteraction.SHARE_PHOTO && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.lookForwardLine(
                        state.inbox.filter { it.type == FriendInteraction.LOOK_FORWARD && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.learnNewLine(
                        state.inbox.filter { it.type == FriendInteraction.LEARN_NEW && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.showRecLine(
                        state.inbox.filter { it.type == FriendInteraction.SHOW_REC && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.weekendPlanLine(
                        state.inbox.filter { it.type == FriendInteraction.WEEKEND_PLAN && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.sceneryLine(
                        state.inbox.filter { it.type == FriendInteraction.SCENERY && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.brunchLine(
                        state.inbox.filter { it.type == FriendInteraction.BRUNCH && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.eveningWalkLine(
                        state.inbox.filter { it.type == FriendInteraction.EVENING_WALK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.veggieLine(
                        state.inbox.filter { it.type == FriendInteraction.VEGGIE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.goodLuckLine(
                        state.inbox.filter { it.type == FriendInteraction.GOOD_LUCK && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.coolDownLine(
                        state.inbox.filter { it.type == FriendInteraction.COOL_DOWN && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.warmUpLine(
                        state.inbox.filter { it.type == FriendInteraction.WARM_UP && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.goodThingLine(
                        state.inbox.filter { it.type == FriendInteraction.GOOD_THING && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.sunshineLine(
                        state.inbox.filter { it.type == FriendInteraction.SUNSHINE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.breatheLine(
                        state.inbox.filter { it.type == FriendInteraction.BREATHE && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.fruitLine(
                        state.inbox.filter { it.type == FriendInteraction.FRUIT && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.weekendLine(
                        state.inbox.filter { it.type == FriendInteraction.HAPPY_WEEKEND && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                    ),
                    app.fitbite.core.domain.CareHint.eatWellLine(
                        state.inbox.filter { it.type == FriendInteraction.EAT_WELL && it.receivedOn(today) }.map { it.fromUid }.distinct().size,
                        state.account?.takeIf { !it.paused }?.let { Mood.today(it.mood, it.moodDay, today) },
                    ),
                    remember(state.friends, state.inbox, today) {
                        app.fitbite.core.domain.MutualCare.myCardLine(
                            state.friends.count { f ->
                                app.fitbite.core.domain.MutualCare.streak(
                                    app.fitbite.core.data.InteractionDays.get(appContext, f.uid),
                                    state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                                    today,
                                ) >= 3
                            },
                        )
                    },
                    remember(state.friends, state.inbox, today) {
                        app.fitbite.core.domain.MutualCare.topFriendLine(
                            state.friends.map { f ->
                                f.name to app.fitbite.core.domain.MutualCare.days(
                                    app.fitbite.core.data.InteractionDays.get(appContext, f.uid),
                                    state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                                    today,
                                )
                            },
                        )
                    },
                ).joinToString("\n").ifEmpty { null },
                hugsLine = app.fitbite.core.domain.CareHint.receivedLine(
                    state.inbox.count { it.type == FriendInteraction.HUG && it.receivedOn(today) },
                    state.account?.takeIf { !it.paused }?.let { Mood.today(it.mood, it.moodDay, today) },
                ),
                receivedWeek = ReceivedWeek.line(state.inbox.filter { it.receivedWithin(today, 7) }.map { it.type }),
                weeklyBuddy = weeklyBuddy,
                topSender = remember(state.inbox, today) {
                    val nick = app.fitbite.core.data.FriendNicknames.getInstance(appContext)
                    ReceivedWeek.topSender(
                        state.inbox.filter { it.receivedWithin(today, 7) && it.type != FriendInteraction.THANKS }
                            .map { nick.display(it.fromUid, it.fromName) },
                    )
                },
                nextAnniversary = remember(state.friends, today) {
                    app.fitbite.core.domain.FriendDays.nextLine(state.friends, today)
                },
                careToday = remember(today, sentVersion) {
                    app.fitbite.core.domain.CareToday.line(app.fitbite.core.data.SocialStats.sentBetween(appContext, today, today))
                },
            )
        }
        if (state.incoming.isNotEmpty()) {
            item { SectionLabel("好友邀請") }
            items(state.incoming, key = { "in-${it.id}" }) { f ->
                FriendsPanel {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${f.otherName} 想加你好友", modifier = Modifier.weight(1f))
                        TextButton(onClick = { onDecline(f) }, enabled = !busy) { Text("婉拒") }
                        FilledTonalButton(onClick = { onAccept(f) }, enabled = !busy) { Text("接受") }
                    }
                }
            }
        }
        if (section == FriendsSection.TODAY && state.friends.isEmpty() && state.inbox.isEmpty()) {
            item {
                FriendsEmptyCard(
                    title = "這裡還很安靜",
                    body = "加好友之後，這裡會出現大家今天的動態、今日一問和收到的互動。",
                    action = MascotAction.WAVE,
                )
            }
        }
        if (section == FriendsSection.TODAY && state.friends.isNotEmpty()) {
            item {
                val squad = remember(state.friends, today) { FriendSquad.of(state.friends, today) }
                val pokeable = remember(sentVersion, squad) {
                    squad.notLoggedUids.filterNot { sentToday(it, FriendInteraction.POKE) }
                }
                val waterable = remember(sentVersion, squad) {
                    squad.notWaterUids.filterNot { sentToday(it, FriendInteraction.WATER) }
                }
                SquadCard(
                    squad,
                    busy = busy,
                    pokeable = pokeable.size,
                    onPokeAll = { onPokeAll(pokeable) },
                    waterable = waterable.size,
                    onWaterAll = { onWaterAll(waterable) },
                )
            }
            item {
                val ranking = remember(state.account, state.friends, today) {
                    StreakRanking.of(state.account?.asStatus(), state.friends, today)
                }
                RankingCard(ranking)
            }
            item {
                val myMood = state.account?.takeIf { !it.paused }?.let { Mood.today(it.mood, it.moodDay, today) }
                val myAnswer = state.account?.answerOn(today)
                val myWaterDone = state.account?.waterDoneOn(today) == true
                val iLoggedToday = state.account?.asStatus()?.loggedOn(today) ?: true
                val welcomedBack = remember(state.friends, today) { app.fitbite.core.data.WelcomeBackDays.today(appContext, today) }
                val myGoal = state.account?.takeIf { !it.paused }?.let { app.fitbite.core.domain.WeekGoal.current(it.weekGoal, it.weekGoalDay, today) }
                val feed = remember(state.friends, today, duoStreaks, myMood, myAnswer, myWaterDone, interactionStreaks, lastInteractions, iLoggedToday, welcomedBack, myGoal, state.challenges, sentVersion, state.inbox) {
                    FriendFeed.today(state.friends, today, duoStreaks, myMood, myAnswer, myWaterDone, interactionStreaks, lastInteractions, iLoggedToday, welcomedBack, myGoal, challenges = state.challenges,
                        hugged = state.friends.filter { sentToday(it.uid, FriendInteraction.HUG) }.map { it.uid }.toSet(),
                        ateWellSent = state.friends.filter { sentToday(it.uid, FriendInteraction.EAT_WELL) }.map { it.uid }.toSet(),
                        happySent = state.friends.filter { sentToday(it.uid, FriendInteraction.HAPPY_TOO) }.map { it.uid }.toSet(),
                        myMeals = state.account?.takeIf { it.mealsDay == today && !it.paused }?.meals.orEmpty(),
                        mutualStreaksToKeep = state.friends.mapNotNull { f ->
                            val sent = app.fitbite.core.data.InteractionDays.get(appContext, f.uid)
                            if (today in sent) return@mapNotNull null
                            val streak = app.fitbite.core.domain.MutualCare.streak(
                                sent,
                                state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet(),
                                today,
                            )
                            if (streak > 0) f.uid to streak else null
                        }.toMap(),
                        mutualStreaksToday = state.friends.mapNotNull { f ->
                            val sent = app.fitbite.core.data.InteractionDays.get(appContext, f.uid)
                            val received = state.inbox.filter { it.fromUid == f.uid && it.type != FriendInteraction.THANKS }.map { it.receivedDay() }.toSet()
                            if (today !in sent || today !in received) return@mapNotNull null
                            f.uid to app.fitbite.core.domain.MutualCare.streak(sent, received, today)
                        }.toMap(),
                        weekendWishesToReturn = state.inbox
                            .filter { it.type == FriendInteraction.HAPPY_WEEKEND && it.receivedOn(today) }
                            .map { it.fromUid }
                            .filterNot { sentToday(it, FriendInteraction.HAPPY_WEEKEND) }
                            .toSet(),
                        stretchesToAnswer = state.inbox
                            .filter { it.type == FriendInteraction.STRETCH && it.receivedOn(today) }
                            .map { it.fromUid }
                            .filterNot { sentToday(it, FriendInteraction.STRETCH) || sentToday(it, FriendInteraction.THANKS) }
                            .toSet(),
                        invitesToAnswer = state.inbox
                            .filter { FriendFeed.inviteLine(it.type) != null && it.receivedOn(today) }
                            .filterNot { sentToday(it.fromUid, it.type) || sentToday(it.fromUid, FriendInteraction.THANKS) }
                            .associate { it.fromUid to it.type },
                        habitsTogether = state.inbox
                            .filter { it.type in app.fitbite.core.domain.WeeklyRecap.HABIT_TYPES && it.receivedOn(today) }
                            .filter { sentToday(it.fromUid, it.type) }
                            .associate { it.fromUid to it.type })
                }
                // 跟好友互相揪了同一種好習慣：記下這一天（徽章「好習慣默契」用）。
                LaunchedEffect(feed, today) {
                    if (feed.any { it.text.startsWith(FriendFeed.HABIT_TOGETHER_PREFIX) }) {
                        SocialStats.recordHabitTogether(appContext, today)
                    }
                }
                if (feed.isNotEmpty()) {
                    FeedCard(feed) { uid -> chatWith = state.friends.firstOrNull { it.uid == uid } }
                }
                // 好幾位好友今天分享了餐點：一次幫大家按讚。
                val mealLikable = remember(state.friends, sentVersion, today) {
                    app.fitbite.core.domain.MealShare.likable(state.friends, today) { sentToday(it, FriendInteraction.MEAL_LIKE) }
                }
                if (mealLikable.size >= 2) {
                    TextButton(onClick = { onLikeAllMeals(mealLikable) }, enabled = !busy) {
                        Text("幫今天分享餐點的 ${mealLikable.size} 位按讚 👍")
                    }
                }
            }
            item {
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
            }
        }
        if (section == FriendsSection.TODAY && (state.friends.isNotEmpty() || state.inbox.isNotEmpty())) {
            item {
                val warmth = remember(state.inbox, sentVersion, today) {
                    WeeklyWarmth.line(
                        WeeklyWarmth.of(
                            received = state.inbox.map { WeeklyWarmth.Received(it.fromName, it.createdAtMillis) },
                            sent = SocialStats.sentBetween(appContext, today - 6, today),
                            nowMillis = System.currentTimeMillis(),
                            limit = 30,
                        ),
                    )
                }
                warmth?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        }
        val unread = state.inbox.filter { !it.read }
        if (section == FriendsSection.TODAY && state.inbox.isNotEmpty()) {
            item {
                // 還沒回的互動（每位好友每種回覆只算一次）：可以一次全部回。
                val toReply = remember(state.inbox, state.friendshipByUid, sentVersion) {
                    groupInbox(state.inbox).take(10).map { it.first() }
                        .filter { it.type != FriendInteraction.THANKS && it.fromUid in state.friendshipByUid }
                        .filterNot { i ->
                            val reply = if (FriendInteraction.mirrorLabel(i.type) != null) i.type else FriendInteraction.THANKS
                            sentToday(i.fromUid, reply)
                        }
                        .distinctBy { i -> i.fromUid to (if (FriendInteraction.mirrorLabel(i.type) != null) i.type else FriendInteraction.THANKS) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel(
                        if (unread.isEmpty()) "收到的互動" else "收到的互動（${unread.size} 則新的）",
                        modifier = Modifier.weight(1f),
                    )
                    if (toReply.size >= 2) {
                        TextButton(onClick = { onThankAll(toReply) }, enabled = !busy) { Text("全部回覆（${toReply.size}）") }
                    }
                }
            }
            items(groupInbox(state.inbox).take(10), key = { "inbox-${it.first().id}" }) { group ->
                val item = group.first().copy(read = group.all { it.read })
                val replyType = if (FriendInteraction.mirrorLabel(item.type) != null) item.type else FriendInteraction.THANKS
                val thanked = remember(sentVersion, item.fromUid, replyType) { sentToday(item.fromUid, replyType) }
                val canThank = item.type != FriendInteraction.THANKS &&
                    item.fromUid in state.friendshipByUid && !thanked
                InboxRow(
                    item,
                    count = group.size,
                    onDelete = { group.forEach(onDeleteInbox) },
                    onThank = if (canThank && !busy) ({ onThank(item) }) else null,
                    onSaveFood = if (item.type == FriendInteraction.RECOMMEND && FriendInteraction.canFavorite(item.foodId)) {
                        { onSaveFood(item) }
                    } else {
                        null
                    },
                    // 邀你分享好事：直接打開聊天，說說今天的小確幸。
                    onChat = if (app.fitbite.core.domain.FriendFeed.opensChat(item.type)) {
                        state.friends.firstOrNull { it.uid == item.fromUid }?.let { f -> { chatWith = f } }
                    } else {
                        null
                    },
                )
            }
        }
        if (section == FriendsSection.CHALLENGES) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("一起挑戰", modifier = Modifier.weight(1f))
                    if (state.friends.isNotEmpty()) {
                        TextButton(onClick = { creatingChallenge = true }, enabled = !busy) { Text("發起挑戰") }
                    }
                }
            }
            val visible = state.challenges.filter { it.endDay >= today - 7 && it.id !in hiddenChallenges }
            if (visible.isEmpty()) {
                item {
                    Text(
                        if (state.friends.isEmpty()) {
                            "先加好友，就能約大家一起連續記錄、喝水、吃三餐或走路。"
                        } else {
                            "約好友一起連續記錄 7 天，或一起每天喝水達標。"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(visible, key = { "c-${it.id}" }) { c ->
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
        if (section == FriendsSection.FRIENDS) {
            item {
                SectionLabel(
                    when {
                        state.friends.isNotEmpty() -> "我的好友（${state.friends.size}）"
                        pet != null -> "我的好友"
                        else -> "還沒有好友"
                    },
                )
            }
            // 預設好友：自己的夥伴固定排第一，不算進好友人數。
            if (pet != null) item(key = "pet") { PetFriendCard(pet) }
            if (state.friends.isEmpty()) {
                item {
                    FriendsEmptyCard(
                        title = "找個朋友一起記錄吧",
                        body = "把你的代碼分享給朋友，或輸入朋友的代碼。朋友也要先安裝 FitBite 並用 Google 登入。",
                        action = MascotAction.CHEER,
                    )
                }
            }
            if (state.friends.size >= 3) {
                item {
                    // 排序選項多，用會換行的小膠囊，避免擠成一排看不清楚。
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FriendSort.entries.forEach { s ->
                            FilterChip(selected = s == sort, onClick = { sort = s }, label = { Text(s.label) })
                        }
                    }
                }
            }
            // 一次對很多人做的事收在一起，要用再展開。
            if (state.friends.size >= 2) {
                item {
                    TextButton(onClick = { together = !together }) { Text(if (together) "收起" else "一次跟大家互動") }
                }
            }
            if (together) {
                app.fitbite.core.domain.CareHint.line(state.friends, today)?.let { hint ->
                    item {
                        // 點一下就把需要關心的好友排到最前面；也可以一次抱抱大家。
                        val huggable = remember(state.friends, sentVersion) {
                            app.fitbite.core.domain.CareHint.uids(state.friends, today)
                                .filterNot { sentToday(it, FriendInteraction.HUG) }
                        }
                        Column {
                            TextButton(onClick = { sort = FriendSort.CARE }) { Text(hint) }
                            if (huggable.isNotEmpty()) {
                                OutlinedButton(onClick = { onHugAll(huggable) }, enabled = !busy) {
                                    Text("一次抱抱 ${huggable.size} 位 🤗")
                                }
                            }
                            // 說有壓力的好友不只一位：也能一次陪大家深呼吸。
                            val breathable = remember(state.friends, sentVersion) {
                                app.fitbite.core.domain.CareHint.stressedUids(state.friends, today)
                                    .filterNot { sentToday(it, FriendInteraction.BREATHE) }
                            }
                            if (breathable.size >= 2) {
                                OutlinedButton(onClick = { onGreetAll(breathable, FriendInteraction.BREATHE) }, enabled = !busy) {
                                    Text("陪 ${breathable.size} 位一起深呼吸 🍃")
                                }
                            }
                        }
                    }
                }
                // 兩位以上好友今天心情很棒：一次跟大家一起開心。
                item {
                    val happyable = remember(state.friends, sentVersion) {
                        Mood.greatUids(state.friends, today).filterNot { sentToday(it, FriendInteraction.HAPPY_TOO) }
                    }
                    if (happyable.size >= 2) {
                        OutlinedButton(onClick = { onHappyAll(happyable) }, enabled = !busy) {
                            Text("跟心情很好的 ${happyable.size} 位一起開心 😄")
                        }
                    }
                    // 兩位以上好友說好餓：一次提醒大家好好吃一餐。
                    val hungry = remember(state.friends, sentVersion) {
                        Mood.hungryUids(state.friends, today).filterNot { sentToday(it, FriendInteraction.EAT_WELL) }
                    }
                    if (hungry.size >= 2) {
                        OutlinedButton(onClick = { onEatWellAll(hungry) }, enabled = !busy) {
                            Text("提醒說好餓的 ${hungry.size} 位好好吃一餐 🍚")
                        }
                    }
                }
                FriendInteraction.greetAllOf(java.time.LocalTime.now().hour, today)?.let { greet ->
                    // 早上一次說早安、晚上一次說晚安（暫停分享的好友和今天說過的不算）。
                    item {
                        val greetable = remember(state.friends, sentVersion, greet) {
                            state.friends.filter { !it.paused && !sentToday(it.uid, greet) }.map { it.uid }
                        }
                        if (greetable.size >= 2) {
                            val emoji = when (greet) {
                                FriendInteraction.GOODNIGHT -> "🌙"
                                FriendInteraction.STRETCH -> "🙆"
                                FriendInteraction.HAPPY_WEEKEND -> "🎉"
                                FriendInteraction.FRUIT -> "🍎"
                                FriendInteraction.SUNSHINE -> "🌤️"
                                FriendInteraction.GOOD_THING -> "🌟"
                                else -> "☀️"
                            }
                            OutlinedButton(onClick = { onGreetAll(greetable, greet) }, enabled = !busy) {
                                Text(
                                    if (greet == FriendInteraction.HAPPY_WEEKEND) "祝大家週末愉快 $emoji（${greetable.size} 位）"
                                    else if (greet == FriendInteraction.FRUIT) "揪大家吃水果 $emoji（${greetable.size} 位）"
                                    else if (greet == FriendInteraction.SUNSHINE) "揪大家午休曬太陽 $emoji（${greetable.size} 位）"
                                    else if (greet == FriendInteraction.GOOD_THING) "邀大家分享今天的好事 $emoji（${greetable.size} 位）"
                                    else "跟大家${greet.label.removePrefix("說")} $emoji（${greetable.size} 位）",
                                )
                            }
                        }
                    }
                }
                FriendInteraction.extraGreetAllOf(java.time.LocalTime.now().hour, today)?.let { extra ->
                    item {
                        val reachable = remember(state.friends, sentVersion, extra) {
                            state.friends.filter { !it.paused && !sentToday(it.uid, extra) }.map { it.uid }
                        }
                        if (reachable.size >= 2) {
                            OutlinedButton(onClick = { onGreetAll(reachable, extra) }, enabled = !busy) {
                                Text(FriendInteraction.extraGreetAllText(extra, reachable.size))
                            }
                        }
                    }
                }
                // 今天小任務都完成、我還沒拍拍手的好友，2 位以上可以一次拍拍手。
                item {
                    val clappable = remember(state.friends, sentVersion, today) {
                        state.friends.filter { it.questsDoneOn(today) && !sentToday(it.uid, FriendInteraction.QUEST_CLAP) }.map { it.uid }
                    }
                    if (clappable.size >= 2) {
                        OutlinedButton(onClick = { onGreetAll(clappable, FriendInteraction.QUEST_CLAP) }, enabled = !busy) {
                            Text(FriendInteraction.extraGreetAllText(FriendInteraction.QUEST_CLAP, clappable.size))
                        }
                    }
                }
            }
            if (groupOptions.isNotEmpty()) {
                item {
                    SegmentedSelector(groupOptions.map { it to it }, activeGroup ?: app.fitbite.core.domain.FriendGroups.ALL, { groupFilter = it })
                }
                if (activeGroup != null && activeGroup != app.fitbite.core.domain.FriendGroups.ALL) {
                    item {
                        OutlinedButton(
                            onClick = {
                                challengeGroup = groups.filterValues { it == activeGroup }.keys
                                creatingChallenge = true
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("約「$activeGroup」一起挑戰") }
                    }
                    // 這組裡今天還沒記錄、也還沒被我提醒過的人，可以一次提醒（讀 sentVersion：送出後重算）。
                    val groupPokeable = sentVersion.let {
                        app.fitbite.core.domain.FriendGroups.filter(state.friends, groups, activeGroup)
                            .filter { !it.paused && !it.loggedOn(today) }
                            .map { it.uid }
                            .filterNot { sentToday(it, FriendInteraction.POKE) }
                    }
                    if (groupPokeable.isNotEmpty()) {
                        item {
                            OutlinedButton(
                                onClick = { onPokeAll(groupPokeable) },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("提醒「$activeGroup」還沒記錄的 ${groupPokeable.size} 位") }
                        }
                    }
                    val groupWaterable = sentVersion.let {
                        app.fitbite.core.domain.FriendGroups.filter(state.friends, groups, activeGroup)
                            .filter { !it.paused && !it.waterDoneOn(today) }
                            .map { it.uid }
                            .filterNot { sentToday(it, FriendInteraction.WATER) }
                    }
                    if (groupWaterable.isNotEmpty()) {
                        item {
                            OutlinedButton(
                                onClick = { onWaterAll(groupWaterable) },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("邀「$activeGroup」還沒喝夠水的 ${groupWaterable.size} 位一起喝水") }
                        }
                    }
                    // 今天已經記錄的人，一次幫他們加油。
                    val groupCheerable = sentVersion.let {
                        app.fitbite.core.domain.FriendGroups.filter(state.friends, groups, activeGroup)
                            .filter { !it.paused && it.loggedOn(today) }
                            .map { it.uid }
                            .filterNot { sentToday(it, FriendInteraction.CHEER) }
                    }
                    if (groupCheerable.isNotEmpty()) {
                        item {
                            OutlinedButton(
                                onClick = { onCheerAll(groupCheerable) },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text("幫「$activeGroup」今天記錄的 ${groupCheerable.size} 位加油") }
                        }
                    }
                }
            }
            val shown = app.fitbite.core.domain.FriendGroups.filter(state.friends, groups, activeGroup)
            app.fitbite.core.domain.FriendGroups.todayLine(shown, today, activeGroup)?.let { line ->
                item {
                    Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Mood.boardLine(shown, today)?.let { line ->
                item {
                    if (Mood.boardHasCare(shown, today)) {
                        // 有人累了：點一下把需要關心的排到前面。
                        TextButton(onClick = { sort = FriendSort.CARE }) { Text("$line（看看誰需要關心）") }
                    } else {
                        Text(line, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            items(sort.apply(shown, today, pinned, lastInteractions, state.challenges), key = { "f-${it.uid}" }) { friend ->
                FriendCard(
                    friend = friend,
                    today = today,
                    busy = busy,
                    sentVersion = sentVersion,
                    sentToday = sentToday,
                    onSend = { onSend(friend, it) },
                    onRemove = { state.friendshipByUid[friend.uid]?.let { removing = it } },
                    onChat = { chatWith = friend },
                    unreadChat = friend.uid in unreadChats,
                    duoStreak = duoStreaks[friend.uid] ?: 0,
                    duoWeek = duoWeeks[friend.uid].orEmpty(),
                    interactionStreak = interactionStreaks[friend.uid] ?: 0,
                    lastInteraction = lastInteractions[friend.uid],
                    note = remember(friend.uid, noteVersion) { app.fitbite.core.data.FriendNotes.get(appContext, friend.uid) },
                    myMeals = state.account?.takeIf { it.mealsDay == today && !it.paused }?.meals.orEmpty(),
                    iAnswered = state.account?.takeIf { !it.paused }?.answerOn(today) != null,
                    myMood = state.account?.takeIf { !it.paused }?.let { Mood.today(it.mood, it.moodDay, today) },
                    myWaterDone = state.account?.waterDoneOn(today) == true,
                    milestone = FriendSquad.milestoneOf(friend, today),
                    onRecommend = { recommendTo = friend },
                    onSnack = { snackTo = friend },
                    onMemories = { memoriesOf = friend },
                    onMorningCall = { onMorningCall(friend) },
                    onQuote = { onQuote(friend) },
                    onNickname = { nicknaming = friend },
                    onNote = { noting = friend },
                    onGroup = { grouping = friend },
                    group = groups[friend.uid],
                    onChallenge = { challengeWith = friend.uid; creatingChallenge = true },
                    challengeLine = app.fitbite.core.domain.ChallengeTogether.cardLine(state.challenges, friend.uid, today),
                    challengePending = app.fitbite.core.domain.ChallengeTogether.friendPending(state.challenges, friend.uid, today),
                    myWeekGoal = state.account?.let { app.fitbite.core.domain.WeekGoal.current(it.weekGoal, it.weekGoalDay, today) },
                    onJoinGoal = { goal ->
                        onSetWeekGoal(goal)
                        if (!sentToday(friend.uid, FriendInteraction.GOAL_CHEER)) onSend(friend, FriendInteraction.GOAL_CHEER)
                    },
                    pinned = friend.uid in pinned,
                    onTogglePin = { pinned = PinnedFriends.toggle(appContext, friend.uid) },
                    muted = friend.uid in muted,
                    onToggleMute = { muted = app.fitbite.core.data.MutedFriends.toggle(appContext, friend.uid) },
                )
            }
        }
        if (section == FriendsSection.FRIENDS) {
            item { AddFriendCard(busy = busy, onAdd = onAdd, onError = onError) }
            item {
                OutlinedButton(onClick = onShareApp, modifier = Modifier.fillMaxWidth()) {
                    Text("朋友還沒裝？直接把 App 傳給對方")
                }
            }
        }
        if (section == FriendsSection.FRIENDS && state.outgoing.isNotEmpty()) {
            items(state.outgoing, key = { "out-${it.id}" }) { f ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "等待 ${f.otherName} 接受邀請",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { onCancel(f) }, enabled = !busy) { Text("取消") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MyCard(
    account: MyAccount?,
    onShare: (String) -> Unit,
    onRename: () -> Unit,
    onBirthday: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteCloud: () -> Unit,
    onSetPaused: (Boolean) -> Unit,
    today: Long = 0,
    busy: Boolean = false,
    onSetMood: (Mood?) -> Unit = {},
    onSetWeekGoal: (app.fitbite.core.domain.WeekGoal?) -> Unit = {},
    onShareMeals: () -> Unit = {},
    onUnshareMeals: () -> Unit = {},
    birthdayWishes: Int = 0,
    holidayLine: String? = null,
    goalCheerers: Int = 0,
    friendGoalCounts: Map<app.fitbite.core.domain.WeekGoal, Int> = emptyMap(),
    snacksToday: List<String?> = emptyList(),
    hugsLine: String? = null,
    likesLine: String? = null,
    receivedWeek: String? = null,
    topSender: String? = null,
    weeklyBuddy: String? = null,
    careToday: String? = null,
    mutedNames: Map<String, String> = emptyMap(),
    onUnmute: (String) -> Unit = {},
    nextAnniversary: String? = null,
) {
    // 平常只佔一行，好友才是這頁的主角。
    var expanded by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var help by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var notifySettings by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    // 用自己選的夥伴；在設定裡隱藏夥伴時就不出現。
    val myPet by remember { MascotRepository.getInstance(ctx).preference }
        .collectAsStateWithLifecycle(initialValue = null)
    if (help) FriendsHelpDialog(onDismiss = { help = false })
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text("刪除雲端好友資料？") },
            text = { Text("好友關係、你傳的留言、收到的互動和你發起的挑戰都會永久刪除，並且登出。手機裡的飲食紀錄不受影響。") },
            confirmButton = {
                TextButton(onClick = { deleting = false; onDeleteCloud() }) {
                    Text("永久刪除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { deleting = false }) { Text("取消") } },
        )
    }
    if (notifySettings) FriendNotifyDialog(onDismiss = { notifySettings = false }, mutedNames = mutedNames, onUnmute = onUnmute)
    // 設定視窗關掉時重新讀一次，讓「今天先安靜」的提示跟著更新。
    var snoozed by remember(notifySettings) { mutableStateOf(FriendNotifyPrefs.snoozedToday(ctx)) }
    FriendsPanel {
        Column(modifier = Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClickLabel = if (expanded) "收起" else "展開") { expanded = !expanded },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(account?.name.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        FitIcon(FitIcons.CaretDown, Modifier.size(16.dp).rotate(if (expanded) 180f else 0f))
                    }
                    Text(
                        when {
                            account?.paused == true -> "暫停分享中"
                            expanded -> "我的好友代碼"
                            else -> "我的代碼、心情、本週小目標"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "更多") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("修改名稱") }, onClick = { menu = false; onRename() })
                        DropdownMenuItem(
                            text = { Text(if (account?.birthday == null) "設定生日" else "修改生日") },
                            onClick = { menu = false; onBirthday() },
                        )
                        DropdownMenuItem(text = { Text("好友玩法說明") }, onClick = { menu = false; help = true })
                        DropdownMenuItem(text = { Text("好友通知設定") }, onClick = { menu = false; notifySettings = true })
                        val paused = account?.paused == true
                        DropdownMenuItem(
                            text = { Text(if (paused) "恢復分享我的狀態" else "暫停分享我的狀態") },
                            onClick = { menu = false; onSetPaused(!paused) },
                        )
                        DropdownMenuItem(text = { Text("登出") }, onClick = { menu = false; onSignOut() })
                        DropdownMenuItem(text = { Text("刪除雲端好友資料") }, onClick = { menu = false; deleting = true })
                    }
                }
            }
            if (!expanded) return@Column
            val code = account?.code
            Text(
                text = code?.chunked(3)?.joinToString(" ") ?: "產生中…",
                style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(vertical = 8.dp),
            )
            if (account != null && Birthday.isToday(account.birthday, today)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    myPet?.takeIf { it.visible }?.let { MascotAnimation(it.mascot, MascotAction.REWARD, modifier = Modifier.size(40.dp)) }
                    Text(
                        Birthday.myLine(birthdayWishes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
            holidayLine?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            hugsLine?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
            }
            likesLine?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(bottom = 8.dp))
            }
            PetSnack.receivedLine(snacksToday)?.let {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
                    myPet?.takeIf { it.visible }?.let { MascotAnimation(it.mascot, MascotAction.FRUIT, modifier = Modifier.size(40.dp)) }
                    Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 8.dp))
                }
            }
            if (snoozed) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 4.dp)) {
                    Text(
                        "🔕 今天先安靜中，好友通知明天恢復",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { FriendNotifyPrefs.setSnoozedToday(ctx, false); snoozed = false }) { Text("現在恢復") }
                }
            }
            listOfNotNull(careToday, receivedWeek, topSender, weeklyBuddy, nextAnniversary).forEach {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (account?.paused == true) {
                Text(
                    "暫停分享中：好友只看得到你的名稱和夥伴",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (code != null) {
                var showQr by remember { mutableStateOf(false) }
                if (showQr) MyQrDialog(code, onDismiss = { showQr = false })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onShare(code) }) { Text("分享代碼") }
                    OutlinedButton(onClick = { showQr = true }) { Text("顯示 QR code") }
                }
            }
            if (account != null && !account.paused) {
                val current = Mood.today(account.mood, account.moodDay, today)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    if (current == null) "今天心情如何？分享給好友" else "今天的心情：${current.emoji} ${current.label}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Mood.entries.forEach { m ->
                        FilterChip(
                            selected = m == current,
                            enabled = !busy,
                            onClick = { onSetMood(if (m == current) null else m) },
                            label = { Text("${m.emoji} ${m.label}") },
                        )
                    }
                }
                val goal = app.fitbite.core.domain.WeekGoal.current(account.weekGoal, account.weekGoalDay, today)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    if (goal == null) "這週想培養什麼小習慣？選一個讓好友幫你加油" else "這週的小目標：${goal.text}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (friendGoalCounts.isNotEmpty()) {
                    Text("數字是這週也選了這個的好友人數", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (goal != null) {
                    app.fitbite.core.domain.WeekGoal.cheersLine(goalCheerers)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    app.fitbite.core.domain.WeekGoal.entries.forEach { g ->
                        FilterChip(
                            selected = g == goal,
                            enabled = !busy,
                            onClick = { onSetWeekGoal(if (g == goal) null else g) },
                            label = { Text(app.fitbite.core.domain.WeekGoal.chipLabel(g, friendGoalCounts[g] ?: 0)) },
                        )
                    }
                }
                val sharedMeals = if (account.mealsDay == today) account.meals else emptyList()
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 12.dp))
                Text(
                    if (sharedMeals.isEmpty()) "想讓好友看看你今天吃什麼嗎？只會分享餐點名稱，不含熱量。"
                    else MealShare.summary(sharedMeals),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    OutlinedButton(onClick = onShareMeals, enabled = !busy) {
                        Text(if (sharedMeals.isEmpty()) "分享今天的餐點" else "更新分享")
                    }
                    if (sharedMeals.isNotEmpty()) {
                        TextButton(onClick = onUnshareMeals, enabled = !busy) { Text("取消分享") }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddFriendCard(busy: Boolean, onAdd: (String) -> Unit, onError: (String) -> Unit = {}) {
    var code by rememberSaveable { mutableStateOf("") }
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val contents = result.contents ?: return@rememberLauncherForActivityResult
        val scanned = FriendCode.fromQr(contents)
        if (scanned == null) onError("這不是 FitBite 的好友 QR code") else onAdd(scanned)
    }
    FriendsPanel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("加好友", style = MaterialTheme.typography.titleMedium)
            TextBox(
                value = code,
                // 直接貼上朋友傳來的整段邀請訊息也可以，會自動抓出代碼。
                onValueChange = { input ->
                    code = if (input.length > 8) FriendCode.extract(input) ?: input.uppercase().take(8) else input.uppercase()
                },
                placeholder = "輸入或貼上朋友的代碼",
            )
            PrimaryButton(
                text = "送出邀請",
                enabled = !busy && code.isNotBlank(),
                onClick = {
                    onAdd(code)
                    code = ""
                },
            )
            OutlinedButton(
                onClick = { scanner.launch(friendScanOptions()) },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("掃描朋友的 QR code") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FriendCard(
    friend: FriendStatus,
    today: Long,
    busy: Boolean,
    sentVersion: Int,
    sentToday: (String, FriendInteraction) -> Boolean,
    onSend: (FriendInteraction) -> Unit,
    onRemove: () -> Unit,
    onChat: () -> Unit = {},
    unreadChat: Boolean = false,
    myMeals: List<String> = emptyList(),
    iAnswered: Boolean = false,
    myMood: Mood? = null,
    myWaterDone: Boolean = false,
    duoStreak: Int = 0,
    duoWeek: List<Boolean> = emptyList(),
    interactionStreak: Int = 0,
    lastInteraction: Long? = null,
    note: String? = null,
    milestone: Int? = null,
    onRecommend: () -> Unit = {},
    onSnack: () -> Unit = {},
    onMemories: () -> Unit = {},
    onNote: () -> Unit = {},
    onChallenge: () -> Unit = {},
    myWeekGoal: app.fitbite.core.domain.WeekGoal? = null,
    onJoinGoal: (app.fitbite.core.domain.WeekGoal) -> Unit = {},
    onMorningCall: () -> Unit = {},
    onQuote: () -> Unit = {},
    onNickname: () -> Unit = {},
    pinned: Boolean = false,
    group: String? = null,
    onGroup: () -> Unit = {},
    onTogglePin: () -> Unit = {},
    muted: Boolean = false,
    onToggleMute: () -> Unit = {},
    challengeLine: String? = null,
    challengePending: Boolean = false,
) {
    val mascot = Mascot.entries.firstOrNull { it.name == friend.mascot } ?: Mascot.KAKA
    val action = remember(friend, today) { app.fitbite.core.domain.FriendPetAction.of(friend, today, java.time.LocalTime.now().hour) }
    var menu by remember { mutableStateOf(false) }
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MascotAnimation(mascot, action, modifier = Modifier.size(56.dp))
                Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(
                        friend.name + (group?.let { " · $it" } ?: "") + (if (pinned) " · 置頂" else "") + if (muted) " · 🔕" else "",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val seen = friend.updatedAtMillis?.takeIf { !friend.paused }?.let {
                        " · " + DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)
                    }.orEmpty()
                    Text(
                        "${mascot.nameZh} Lv.${friend.petLevel}$seen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    challengeLine?.takeIf { !friend.paused }?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
                TextButton(onClick = onChat) { Text(if (unreadChat) "聊天 · 新留言" else "聊天") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "更多") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("設定暱稱") }, onClick = { menu = false; onNickname() })
                        DropdownMenuItem(text = { Text("寫備註") }, onClick = { menu = false; onNote() })
                        DropdownMenuItem(text = { Text("設定分組") }, onClick = { menu = false; onGroup() })
                        if (!friend.paused) {
                            DropdownMenuItem(text = { Text("約 ${friend.name} 一起挑戰") }, onClick = { menu = false; onChallenge() })
                            // 對方這週有小目標、跟自己的不一樣：一鍵跟著設一樣的，順便幫對方加油。
                            friend.weekGoalOn(today)?.takeIf { it != myWeekGoal }?.let { goal ->
                                DropdownMenuItem(
                                    text = { Text("跟 ${friend.name} 一起「${goal.label}」") },
                                    onClick = { menu = false; onJoinGoal(goal) },
                                )
                            }
                        }
                        DropdownMenuItem(
                            text = { Text(if (pinned) "取消置頂" else "置頂這位好友") },
                            onClick = { menu = false; onTogglePin() },
                        )
                        DropdownMenuItem(
                            text = { Text(if (muted) "恢復這位好友的通知" else "靜音這位好友的通知") },
                            onClick = { menu = false; onToggleMute() },
                        )
                        DropdownMenuItem(text = { Text("推薦食物給 ${friend.name}") }, onClick = { menu = false; onRecommend() })
                        DropdownMenuItem(text = { Text("送點心給夥伴") }, onClick = { menu = false; onSnack() })
                        val quoted = remember(sentVersion) { sentToday(friend.uid, FriendInteraction.QUOTE) }
                        DropdownMenuItem(
                            text = { Text(if (quoted) "今天的打氣句已送出 ✓" else "送今天的打氣句") },
                            enabled = !quoted && !busy,
                            onClick = { menu = false; onQuote() },
                        )
                        DropdownMenuItem(text = { Text("我們的小檔案") }, onClick = { menu = false; onMemories() })
                        val called = remember(sentVersion) { sentToday(friend.uid, FriendInteraction.MORNING) }
                        DropdownMenuItem(
                            text = { Text(if (called) "明天早上會叫 ${friend.name} ✓" else "明天早上叫 ${friend.name} 吃早餐") },
                            enabled = !called && !busy,
                            onClick = { menu = false; onMorningCall() },
                        )
                        DropdownMenuItem(text = { Text("移除好友") }, onClick = { menu = false; onRemove() })
                    }
                }
            }
            Text(
                friend.summary(today),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Birthday.friendLine(friend.name, friend.birthday, today)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = if (Birthday.isToday(friend.birthday, today)) FontWeight.Medium else null,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Mood.sameLine(myMood, friend.moodOn(today))?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            val meals = friend.mealsOn(today)
            if (meals.isNotEmpty()) {
                Text(
                    MealShare.summary(meals),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                MealShare.commonLine(MealShare.common(myMeals, meals))?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            val days = FriendDays.daysTogether(friend.friendSinceDay, today)
            FriendDays.label(days)?.let { text ->
                val special = FriendDays.isAnniversary(days)
                Text(
                    text,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (special) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (special) FontWeight.Medium else null,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            DuoStreak.label(duoStreak)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            app.fitbite.core.domain.FriendNote.line(note)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            (InteractionStreak.line(interactionStreak) ?: InteractionStreak.missLine(lastInteraction, today))?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            DuoStreak.weekLine(duoWeek)?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            if (milestone != null) {
                Text(
                    "🎉 今天達成連續 $milestone 天！送個擊掌慶祝吧",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 12.dp),
            ) {
                val extra = buildList {
                    if (MealShare.common(myMeals, friend.mealsOn(today)).isNotEmpty()) add(FriendInteraction.SAME_MEAL)
                    if (myWaterDone && !friend.paused && friend.waterDoneOn(today)) add(FriendInteraction.WATER_CHEERS)
                    if (!friend.paused && InteractionStreak.wantsHello(lastInteraction, today)) add(FriendInteraction.HELLO)
                    if (!friend.paused && challengePending) add(FriendInteraction.CHALLENGE_CHEER)
                    if (app.fitbite.core.domain.DailyQuestion.canAsk(iAnswered, friend, today)) add(FriendInteraction.ASK_ANSWER)
                }
                (FriendInteraction.suggestedFor(friend, today, java.time.LocalTime.now().hour) + extra).forEachIndexed { i, type ->
                    // sentVersion 變動時重新讀取「今天送過了沒」。
                    val sent = remember(sentVersion, type, friend.uid) { sentToday(friend.uid, type) }
                    PillButton(
                        text = if (sent) "${type.label} ✓" else type.label,
                        onClick = { onSend(type) },
                        enabled = !busy && !sent,
                        filled = i == 0 && !sent,
                    )
                }
            }
        }
    }
}

@Composable
private fun SquadCard(
    squad: FriendSquad,
    busy: Boolean,
    pokeable: Int,
    onPokeAll: () -> Unit,
    waterable: Int = 0,
    onWaterAll: () -> Unit = {},
) {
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
                    LinearProgressIndicator(
                        progress = { squad.logged.toFloat() / squad.sharing },
                        color = brand.heroRing,
                        trackColor = brand.heroRingTrack,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                    )
                    Text(
                        squad.detailLine(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (pokeable > 0) {
                    FilledTonalButton(
                        onClick = onPokeAll,
                        enabled = !busy,
                        modifier = Modifier.padding(top = 10.dp),
                    ) { Text("一鍵提醒還沒記錄的 $pokeable 位") }
                }
                if (waterable > 0) {
                    OutlinedButton(
                        onClick = onWaterAll,
                        enabled = !busy,
                        modifier = Modifier.padding(top = 6.dp),
                    ) { Text("邀還沒喝夠水的 $waterable 位一起喝水") }
                }
            }
        }
    }
}

@Composable
private fun FeedCard(feed: List<FriendFeed.Item>, onOpen: (String) -> Unit = {}) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shown = if (expanded) feed else feed.take(6)
    FriendsPanel {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("好友今天的動態", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("點一則就能跟他聊聊", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            shown.forEach { item ->
                val mascot = Mascot.entries.firstOrNull { it.name == item.mascot } ?: Mascot.KAKA
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(item.uid) }
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(mascotPortrait(mascot)),
                        contentDescription = null,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(
                        item.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 8.dp, end = 6.dp),
                    )
                    Text(
                        item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (item.highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (feed.size > 6) {
                TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "收起" else "看全部 ${feed.size} 則") }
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
                    val medal = when (e.rank) {
                        1 -> "🥇"
                        2 -> "🥈"
                        3 -> "🥉"
                        else -> "${e.rank}."
                    }
                    Text(medal, modifier = Modifier.padding(end = 8.dp))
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

@Composable
private fun InboxRow(
    item: InboxItem,
    count: Int = 1,
    onDelete: () -> Unit,
    onThank: (() -> Unit)? = null,
    onSaveFood: (() -> Unit)? = null,
    onChat: (() -> Unit)? = null,
) {
    val thankLabel = FriendInteraction.mirrorLabel(item.type) ?: "回謝"
    FriendsPanel {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!item.read) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small),
                )
            }
            Column(modifier = Modifier.weight(1f).padding(start = if (item.read) 0.dp else 10.dp)) {
                Text(if (count > 1) "${item.text} ×$count" else item.text, style = MaterialTheme.typography.bodyMedium)
                Text(
                    DateUtils.getRelativeTimeSpanString(item.createdAtMillis).toString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onSaveFood != null) {
                TextButton(onClick = onSaveFood) { Text("收藏") }
            }
            if (onChat != null) {
                TextButton(onClick = onChat) { Text("聊聊") }
            }
            if (onThank != null) {
                TextButton(onClick = onThank) { Text(thankLabel) }
            }
            IconButton(onClick = onDelete) { Icon(Icons.Filled.Close, contentDescription = "刪除") }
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
internal fun TextBox(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty()) {
                    Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                inner()
            }
        },
    )
}

@Composable
internal fun FriendsPanel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

/** 好友分頁的三個區塊。 */
internal enum class FriendsSection { TODAY, FRIENDS, CHALLENGES }

/** 同一位好友連續送的同一種互動合成一則（推薦食物各自保留）。 */
internal fun groupInbox(items: List<InboxItem>): List<List<InboxItem>> {
    val groups = mutableListOf<MutableList<InboxItem>>()
    items.forEach { item ->
        val last = groups.lastOrNull()?.first()
        if (last != null && last.fromUid == item.fromUid && last.type == item.type && item.type != FriendInteraction.RECOMMEND) {
            groups.last().add(item)
        } else {
            groups.add(mutableListOf(item))
        }
    }
    return groups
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

/** 最近 [days] 天內（含今天）收到的。 */
private fun InboxItem.receivedWithin(today: Long, days: Int): Boolean = receivedDay() in (today - days + 1)..today

/** 好友頁的空狀態：卡卡打招呼＋一段說明，用品牌漸層卡。 */
@Composable
private fun FriendsEmptyCard(title: String, body: String, action: MascotAction) {
    val brand = app.fitbite.core.designsystem.theme.LocalBrandPalette.current
    val shape = MaterialTheme.shapes.extraLarge
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(shape)
            .heroBackground(shape)
            .padding(16.dp),
    ) {
        MascotAnimation(Mascot.KAKA, action, modifier = Modifier.size(84.dp))
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = brand.onHero)
            Text(body, style = MaterialTheme.typography.bodySmall, color = brand.onHero.copy(alpha = 0.78f))
        }
    }
}

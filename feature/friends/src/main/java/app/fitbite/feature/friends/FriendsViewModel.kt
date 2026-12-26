package app.fitbite.feature.friends

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.fitbite.core.domain.Birthday
import app.fitbite.core.domain.Challenge
import app.fitbite.core.domain.DailyQuote
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.MorningCall
import app.fitbite.core.domain.PetSnack
import app.fitbite.core.domain.FriendNickname
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.Mood
import app.fitbite.core.domain.MealShare
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.FavoriteRepository
import app.fitbite.core.data.FriendNicknames
import app.fitbite.core.model.DiaryEntry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FriendsUiState(
    val loading: Boolean = true,
    val signedIn: Boolean = false,
    val account: MyAccount? = null,
    val friends: List<FriendStatus> = emptyList(),
    val incoming: List<Friendship> = emptyList(),
    val outgoing: List<Friendship> = emptyList(),
    val friendshipByUid: Map<String, Friendship> = emptyMap(),
    val inbox: List<InboxItem> = emptyList(),
    val challenges: List<Challenge> = emptyList(),
)

internal const val SIGNED_IN_MESSAGE = "登入完成"

class FriendsViewModel(
    private val repo: FriendsRepository,
    private val diary: DiaryRepository? = null,
    private val favorites: FavoriteRepository? = null,
    private val nicknames: FriendNicknames? = null,
) : ViewModel() {

    val available: Boolean = repo.available
    val webClientId: String? = repo.webClientId

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages

    /** 送出後讓按鈕立即變成「已送」，不用等重組。 */
    private val _sentVersion = MutableStateFlow(0)
    val sentVersion: StateFlow<Int> = _sentVersion.asStateFlow()

    val uiState: StateFlow<FriendsUiState> = combine(
        repo.account,
        repo.friendships,
        repo.friendStatuses.combine(nicknames?.all ?: flowOf(emptyMap())) { statuses, nick ->
            statuses.map { s -> s.copy(name = FriendNickname.display(s.name, nick[s.uid])) }
        },
        repo.inbox.combine(nicknames?.all ?: flowOf(emptyMap())) { inbox, nick ->
            inbox.map { i -> i.copy(fromName = FriendNickname.display(i.fromName, nick[i.fromUid])) }
        },
        repo.challenges,
    ) { account, friendships, statuses, inbox, challenges ->
        FriendsUiState(
            loading = false,
            signedIn = account != null,
            account = account,
            friends = statuses.sortedBy { it.name },
            incoming = friendships.filter { !it.accepted && it.incoming },
            outgoing = friendships.filter { !it.accepted && !it.incoming },
            friendshipByUid = friendships.filter { it.accepted }.associateBy { it.otherUid },
            inbox = inbox,
            challenges = challenges,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FriendsUiState(loading = available))

    fun sentToday(uid: String, type: FriendInteraction) = repo.sentToday(uid, type)

    /** 只存在自己手機的暱稱；空白代表清掉。 */
    fun setNickname(uid: String, nickname: String?) {
        nicknames?.set(uid, nickname)
        _messages.tryEmit(if (FriendNickname.clean(nickname) == null) "已清除暱稱" else "已設定暱稱")
    }

    /** 推薦食物時可以挑的最近吃過的食物。 */
    val recentFoods: StateFlow<List<DiaryEntry>> = (diary?.recentFoods(12) ?: flowOf(emptyList()))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun sendMorningCall(friend: FriendStatus) {
        run("明天早上 ${MorningCall.HOUR} 點後會叫 ${friend.name} 吃早餐") {
            repo.send(
                friend.uid,
                FriendInteraction.MORNING,
                mapOf("wakeDay" to MorningCall.wakeDayFor(java.time.LocalDate.now().toEpochDay())),
            )
            _sentVersion.value++
        }
    }

    fun sendQuote(friend: FriendStatus) {
        val today = java.time.LocalDate.now().toEpochDay()
        run("已把今天的打氣句送給 ${friend.name}") {
            repo.send(friend.uid, FriendInteraction.QUOTE, mapOf("quote" to DailyQuote.indexFor(today).toLong()))
            _sentVersion.value++
        }
    }

    fun sendSnack(friend: FriendStatus, snack: PetSnack) {
        run("已送 ${snack.display} 給 ${friend.name} 的夥伴") {
            repo.send(friend.uid, FriendInteraction.SNACK, mapOf("snack" to snack.name))
            _sentVersion.value++
        }
    }

    fun recommend(friend: FriendStatus, entry: DiaryEntry) {
        val name = FriendInteraction.cleanFoodName(entry.name)
        run("已推薦 $name 給 ${friend.name}") {
            repo.send(
                friend.uid,
                FriendInteraction.RECOMMEND,
                buildMap {
                    put("food", name)
                    entry.foodId?.let { put("foodId", it) }
                },
            )
            _sentVersion.value++
        }
    }

    fun saveRecommendedFood(item: InboxItem) {
        val id = item.foodId ?: return
        run("已收藏 ${item.food}") { favorites?.set(id, 100.0) }
    }

    fun onGoogleIdToken(token: String) = run(SIGNED_IN_MESSAGE) {
        try {
            repo.signInWithGoogleIdToken(token)
        } catch (e: FriendError) {
            throw e
        } catch (e: Exception) {
            // 例如 Firebase 沒開 Google 登入、SHA-1 沒登記：把原因顯示出來方便排查。
            throw FriendError("Firebase 登入失敗：${e.message ?: e.javaClass.simpleName}")
        }
    }

    fun signOut() = repo.signOut()

    fun deleteCloudData() = run("雲端的好友資料已刪除") { repo.deleteCloudData() }

    fun addFriend(code: String) = runMsg { "已送出邀請給 ${repo.sendRequest(code)}" }

    fun accept(f: Friendship) = run("你和 ${f.otherName} 成為好友了") { repo.accept(f.id) }

    fun remove(f: Friendship, done: String) = run(done) { repo.remove(f.id) }

    fun setPaused(paused: Boolean) =
        run(if (paused) "已暫停分享，好友只看得到你的名稱和夥伴" else "已恢復分享") { repo.setPaused(paused) }

    fun setWeekGoal(goal: app.fitbite.core.domain.WeekGoal?) =
        run(if (goal == null) "已清除這週的小目標" else "這週的小目標：${goal.text}") {
            repo.setWeekGoal(goal, java.time.LocalDate.now().toEpochDay())
        }

    fun setMood(mood: Mood?) = run(if (mood == null) "已清除今天的心情" else "已分享心情：${mood.emoji} ${mood.label}") {
        repo.setMood(mood, java.time.LocalDate.now().toEpochDay())
    }

    fun answerQuestion(answer: String) = run(if (answer.isBlank()) "已清除今天的回答" else "已分享你的回答") {
        repo.setAnswer(answer, java.time.LocalDate.now().toEpochDay())
    }

    /** 分享今天記錄的餐點名稱給好友（不含熱量）。 */
    fun shareMeals() = runMsg {
        val today = java.time.LocalDate.now().toEpochDay()
        val names = MealShare.names(diary?.entriesFor(today)?.first().orEmpty().map { it.name })
        if (names.isEmpty()) throw FriendError("今天還沒有記錄餐點")
        repo.setMeals(names, today)
        "已分享給好友：${names.joinToString("、")}"
    }

    fun unshareMeals() = run("已取消分享今天的餐點") {
        repo.setMeals(emptyList(), java.time.LocalDate.now().toEpochDay())
    }

    fun rename(name: String) = run("已更新名稱") { repo.rename(name) }

    /** 回傳 false 代表格式不對。空字串＝清除。 */
    fun setBirthday(raw: String): Boolean {
        if (raw.isBlank()) {
            run("已清除生日") { repo.setBirthday(null) }
            return true
        }
        val md = Birthday.parse(raw) ?: return false
        run("已設定生日：${Birthday.label(md)}") { repo.setBirthday(md) }
        return true
    }

    fun send(friend: FriendStatus, type: FriendInteraction) = run("已送給 ${friend.name}：${type.label}") {
        repo.send(friend.uid, type)
        _sentVersion.value++
    }

    /** 一次戳所有今天還沒記錄、今天還沒戳過的好友。 */
    fun pokeAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.POKE) }
        if (targets.isEmpty()) return
        run("已提醒 ${targets.size} 位好友記得記錄") {
            targets.forEach { repo.send(it, FriendInteraction.POKE) }
            _sentVersion.value++
        }
    }

    /** 一次提醒所有今天喝水還沒達標、今天還沒提醒過的好友。 */
    fun waterAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.WATER) }
        if (targets.isEmpty()) return
        run("已提醒 ${targets.size} 位好友喝水") {
            targets.forEach { repo.send(it, FriendInteraction.WATER) }
            _sentVersion.value++
        }
    }

    /** 一次幫一群好友加油（今天已經送過加油的跳過）。 */
    fun cheerAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.CHEER) }
        if (targets.isEmpty()) return
        run("已幫 ${targets.size} 位好友加油") {
            targets.forEach { repo.send(it, FriendInteraction.CHEER) }
            _sentVersion.value++
        }
    }

    /** 一次幫今天分享餐點的好友按讚（今天按過的跳過）。 */
    fun likeAllMeals(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.MEAL_LIKE) }
        if (targets.isEmpty()) return
        run("已幫 ${targets.size} 位好友的餐點按讚 👍") {
            targets.forEach { repo.send(it, FriendInteraction.MEAL_LIKE) }
            _sentVersion.value++
        }
    }

    /** 今日一問：一次幫大家的回答按讚（今天按過的跳過）。 */
    fun likeAllAnswers(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.ANSWER_LIKE) }
        if (targets.isEmpty()) return
        run("已幫 ${targets.size} 位好友的回答按讚 👍") {
            targets.forEach { repo.send(it, FriendInteraction.ANSWER_LIKE) }
            _sentVersion.value++
        }
    }

    /** 你回答了今日一問：一次問問還沒回答的好友（今天問過的跳過）。 */
    fun askAllAnswers(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.ASK_ANSWER) }
        if (targets.isEmpty()) return
        run("已問問 ${targets.size} 位好友 💭") {
            targets.forEach { repo.send(it, FriendInteraction.ASK_ANSWER) }
            _sentVersion.value++
        }
    }

    /** 一次跟大家說早安或晚安（今天說過的跳過）。 */
    fun greetAll(uids: List<String>, type: FriendInteraction) {
        val targets = uids.filterNot { repo.sentToday(it, type) }
        if (targets.isEmpty()) return
        run("已跟 ${targets.size} 位好友${type.label.removePrefix("說")}") {
            targets.forEach { repo.send(it, type) }
            _sentVersion.value++
        }
    }

    /** 一次抱抱今天累了或有壓力的好友（今天抱過的跳過）。 */
    fun hugAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.HUG) }
        if (targets.isEmpty()) return
        run("已抱抱 ${targets.size} 位好友 🤗") {
            targets.forEach { repo.send(it, FriendInteraction.HUG) }
            _sentVersion.value++
        }
    }

    /** 一次跟今天心情很好的好友「一起開心」（今天送過的跳過）。 */
    fun happyAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.HAPPY_TOO) }
        if (targets.isEmpty()) return
        run("已跟 ${targets.size} 位好友一起開心 😄") {
            targets.forEach { repo.send(it, FriendInteraction.HAPPY_TOO) }
            _sentVersion.value++
        }
    }

    /** 一次提醒今天說好餓的好友「好好吃一餐」（今天送過的跳過）。 */
    fun eatWellAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.EAT_WELL) }
        if (targets.isEmpty()) return
        run("已提醒 ${targets.size} 位好友好好吃一餐 🍚") {
            targets.forEach { repo.send(it, FriendInteraction.EAT_WELL) }
            _sentVersion.value++
        }
    }

    /** 挑戰全員完成或剛結束：一次跟大家擊掌（今天已經擊掌過的跳過）。 */
    fun highFiveAll(uids: List<String>) {
        val targets = uids.filterNot { repo.sentToday(it, FriendInteraction.HIGH_FIVE) }
        if (targets.isEmpty()) return
        run("已跟 ${targets.size} 位好友擊掌 ✋") {
            targets.forEach { repo.send(it, FriendInteraction.HIGH_FIVE) }
            _sentVersion.value++
        }
    }

    fun createChallenge(type: Challenge.Type, days: Int, friends: List<FriendStatus>, note: String) =
        run("挑戰開始了！${type.label} $days 天") { repo.createChallenge(type, days, friends, note) }

    fun deleteChallenge(c: Challenge) = run("已刪除挑戰") { repo.deleteChallenge(c.id) }

    fun thank(item: InboxItem) = run(
        if (FriendInteraction.mirrorLabel(item.type) != null) "已回送給 ${item.fromName}" else "已回謝 ${item.fromName}",
    ) {
        // 晚安、擊掌、打招呼、節日祝福：回送同一種。
        val type = if (FriendInteraction.mirrorLabel(item.type) != null) item.type else FriendInteraction.THANKS
        repo.send(item.fromUid, type)
        _sentVersion.value++
    }

    /** 一次回覆多則互動：晚安、擊掌這類回送同一種，其他回謝。 */
    fun thankAll(items: List<InboxItem>) = run("已回覆 ${items.size} 則互動") {
        items.forEach { item ->
            val type = if (FriendInteraction.mirrorLabel(item.type) != null) item.type else FriendInteraction.THANKS
            repo.send(item.fromUid, type)
        }
        _sentVersion.value++
    }

    fun markRead(items: List<InboxItem>) {
        val ids = items.filter { !it.read }.map { it.id }
        if (ids.isEmpty()) return
        viewModelScope.launch {
            try {
                repo.markRead(ids)
            } catch (_: Exception) {
                // 下次打開再標記。
            }
        }
    }

    fun deleteInbox(item: InboxItem) {
        viewModelScope.launch {
            try {
                repo.deleteInbox(item.id)
            } catch (_: Exception) {
                _messages.emit("刪除失敗，請稍後再試")
            }
        }
    }

    fun showError(message: String) {
        _messages.tryEmit(message)
    }

    private fun run(success: String, block: suspend () -> Unit) = runMsg { block(); success }

    private fun runMsg(block: suspend () -> String) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                _messages.emit(block())
            } catch (e: FriendError) {
                _messages.emit(e.message ?: "發生錯誤")
            } catch (_: Exception) {
                _messages.emit("連線失敗，請稍後再試")
            } finally {
                _busy.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as Application
                FriendsViewModel(
                    FriendsRepository.getInstance(app),
                    DiaryRepository.getInstance(app),
                    FavoriteRepository.getInstance(app),
                    FriendNicknames.getInstance(app),
                )
            }
        }
    }
}

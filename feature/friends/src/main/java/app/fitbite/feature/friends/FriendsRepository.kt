package app.fitbite.feature.friends

import android.content.Context
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.SocialStats
import app.fitbite.core.data.SparkDays
import app.fitbite.core.domain.Birthday
import app.fitbite.core.domain.Challenge
import app.fitbite.core.domain.DailyQuote
import app.fitbite.core.domain.FriendCode
import app.fitbite.core.domain.DailyQuestion
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.PetSnack
import app.fitbite.core.domain.FriendStatus
import app.fitbite.core.domain.Mood
import app.fitbite.core.domain.MorningCall
import app.fitbite.core.domain.friendshipId
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.MonthDay

data class MyAccount(
    val uid: String,
    val name: String,
    val code: String?,
    val paused: Boolean = false,
    val streak: Int = 0,
    val lastLoggedDay: Long? = null,
    val mood: String? = null,
    val moodDay: Long? = null,
    val meals: List<String> = emptyList(),
    val mealsDay: Long? = null,
    val answer: String? = null,
    val answerDay: Long? = null,
    /** 生日（MM-DD）。 */
    val birthday: String? = null,
    /** 喝水達標的那天（epoch day）。 */
    val waterDoneDay: Long? = null,
    /** 這週的小目標（WeekGoal 名稱）與設定的日子。 */
    val weekGoal: String? = null,
    val weekGoalDay: Long? = null,
) {
    fun waterDoneOn(today: Long): Boolean = !paused && waterDoneDay == today

    fun answerOn(today: Long): String? = if (answerDay == today) answer?.takeIf { it.isNotBlank() } else null

    /** 用來和好友放在一起排行的自己。 */
    fun asStatus(): FriendStatus = FriendStatus(uid, name, "KAKA", 1, streak, lastLoggedDay, null)
}

data class Friendship(
    val id: String,
    val otherUid: String,
    val otherName: String,
    val accepted: Boolean,
    /** 對方送來、等我接受的邀請。 */
    val incoming: Boolean,
    /** 接受邀請的日子（epoch day）。 */
    val sinceDay: Long? = null,
)

/** 背景檢查抓到的新留言：誰（uid、名稱）說了什麼。 */
data class IncomingMessage(val fromUid: String, val fromName: String, val message: ChatMessage)

data class InboxItem(
    val id: String,
    val fromUid: String,
    val fromName: String,
    /** 對方的夥伴（拜訪時顯示）。 */
    val fromMascot: String?,
    val type: FriendInteraction,
    val createdAtMillis: Long,
    val read: Boolean,
    /** 推薦食物時的食物名稱與 id。 */
    val food: String? = null,
    val foodId: String? = null,
    /** 送點心時的點心（PetSnack 名稱）。 */
    val snack: String? = null,
    /** 早安叫醒：要出現的日子（epoch day）。 */
    val wakeDay: Long? = null,
    /** 打氣句編號（DailyQuote）。 */
    val quote: Long? = null,
) {
    val text: String
        get() = if (type == FriendInteraction.RECOMMEND && !food.isNullOrBlank()) {
            "$fromName 推薦你：$food"
        } else if (type == FriendInteraction.SNACK) {
            PetSnack.line(fromName, PetSnack.fromKey(snack))
        } else if (type == FriendInteraction.QUOTE && DailyQuote.at(quote) != null) {
            "$fromName 送你一句：${DailyQuote.at(quote)}"
        } else {
            "$fromName ${type.message}"
        }
}

/** [from] 是說話的人的 uid，群組裡用來顯示名字。 */
data class ChatMessage(val id: String, val mine: Boolean, val text: String, val createdAtMillis: Long, val from: String = "")

/** 群組聊天。[id] 是聊天代號（「g:」加群組 id），[names] 是每個人加入時的名字。 */
data class FriendGroup(val id: String, val name: String, val members: List<String>, val names: Map<String, String>) {
    companion object {
        const val MAX = 10
        const val NAME_MAX = 20
        private const val PREFIX = "g:"

        fun chatId(groupId: String) = PREFIX + groupId
        fun isGroup(chatId: String) = chatId.startsWith(PREFIX)
        fun groupId(chatId: String) = chatId.removePrefix(PREFIX)

        /** 沒取名字時用大家的名字。 */
        fun nameOr(name: String, members: List<String>): String =
            name.trim().ifEmpty { members.joinToString("、") }.take(NAME_MAX)
    }
}

class FriendError(message: String) : Exception(message)

/** 好友功能的雲端存取（Firebase Auth + Firestore）。未設定 Firebase 時 [available] 為 false。 */
class FriendsRepository private constructor(private val context: Context) {

    private val config = FirebaseSetup.init(context)
    val available: Boolean get() = config != null
    val webClientId: String? get() = config?.webClientId

    private val auth: FirebaseAuth? get() = if (available) FirebaseAuth.getInstance() else null
    private val db: FirebaseFirestore? get() = if (available) FirebaseFirestore.getInstance() else null
    private val sentLog = context.getSharedPreferences("friends_sent", Context.MODE_PRIVATE)

    private val ringing = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private val devicePrefs = context.getSharedPreferences("friends_device", Context.MODE_PRIVATE)
    private val seenLog = context.getSharedPreferences("friends_seen", Context.MODE_PRIVATE)
    /** 兩週內從這支手機送出的互動，依登入的帳號分開存。 */
    private val sentHistoryPrefs = context.getSharedPreferences("friends_sent_history", Context.MODE_PRIVATE)
    private val sentHistoryVersion = MutableStateFlow(0)
    /** 暫停分享期間，生日先收在手機裡（uid → 月-日），恢復分享時再放回去。 */
    private val hiddenBirthday = context.getSharedPreferences("hidden_birthday", Context.MODE_PRIVATE)

    /** 登入狀態。 */
    val user: Flow<FirebaseUser?> = auth?.let { a ->
        callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser) }
            a.addAuthStateListener(listener)
            awaitClose { a.removeAuthStateListener(listener) }
        }
    } ?: flowOf(null)

    suspend fun signInWithGoogleIdToken(idToken: String) {
        val a = auth ?: throw FriendError("好友功能尚未開通")
        a.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
        ensureAccount()
    }

    /** 登入後拿這支手機的通知代碼。沒有 Google Play 服務的手機拿不到，就只靠定時檢查。 */
    suspend fun refreshPushToken() {
        if (!available) return
        val token = try {
            com.google.firebase.messaging.FirebaseMessaging.getInstance().token.await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        savePushToken(token)
    }

    /** 存到自己的雲端資料，通知小程式才知道要叫醒哪支手機。 */
    suspend fun savePushToken(token: String) {
        val u = auth?.currentUser ?: return
        val device = devicePrefs.getString("id", null)
            ?: java.util.UUID.randomUUID().toString().also { devicePrefs.edit().putString("id", it).apply() }
        try {
            db!!.collection("users").document(u.uid).collection("push").document(device)
                .set(mapOf("token" to token, "at" to FieldValue.serverTimestamp())).await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // 下次打開 App 再存。
        }
    }

    /** 請通知小程式（push/Code.js）叫醒對方。沒叫到不影響訊息，對方晚點還是會收到。 */
    private fun ring(chatId: String, id: String, inbox: Boolean = false) {
        val u = auth?.currentUser ?: return
        ringing.launch {
            try {
                val token = u.getIdToken(false).await().token ?: return@launch
                val body = org.json.JSONObject(mapOf("token" to token, "chat" to chatId, "id" to id, "inbox" to inbox))
                val link = java.net.URL(PUSH_URL).openConnection() as java.net.HttpURLConnection
                try {
                    link.requestMethod = "POST"
                    link.connectTimeout = 15_000
                    link.readTimeout = 30_000
                    // 小程式跑完會轉到結果頁，不用看。
                    link.instanceFollowRedirects = false
                    link.doOutput = true
                    link.outputStream.use { it.write(body.toString().toByteArray()) }
                    link.responseCode
                } finally {
                    link.disconnect()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // 網路斷了：對方的定時檢查會補上。
            }
        }
    }

    fun signOut() {
        auth?.signOut()
    }

    /**
     * 刪除雲端上所有屬於我的好友資料和登入帳號。中途失敗可以再按一次，已刪的不會有影響。
     * 登入太久時 Firebase 不讓刪登入帳號，所以先用剛拿到的 [idToken] 確認身分。
     */
    suspend fun deleteCloudData(idToken: String) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        try {
            u.reauthenticate(GoogleAuthProvider.getCredential(idToken, null)).await()
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            throw FriendError("這不是原本的帳號，請選同一個 Google 帳號")
        }
        val store = db!!
        val me = store.collection("users").document(u.uid)
        store.collection("friendships").whereArrayContains("members", u.uid).get().await().documents.forEach { f ->
            // 還沒接受的邀請沒有留言，規則也不給讀。
            if (f.getString("status") == "accepted") dropChat(f.reference, u.uid) else f.reference.delete().await()
        }
        store.collection("challenges").whereArrayContains("memberUids", u.uid).get().await().documents.forEach { c ->
            if (c.getString("owner") == u.uid) c.reference.delete().await() else dropMember(c.reference, u.uid)
        }
        store.collection("groups").whereArrayContains("memberUids", u.uid).get().await().documents.forEach { g ->
            g.reference.collection("messages").whereEqualTo("from", u.uid).get().await().documents.forEach { it.reference.delete().await() }
            leaveGroup(FriendGroup.chatId(g.id))
        }
        listOf("inbox", "push").forEach { name ->
            me.collection(name).get().await().documents.forEach { it.reference.delete().await() }
        }
        me.get().await().getString("friendCode")?.let { store.collection("friendCodes").document(it).delete().await() }
        me.delete().await()
        hiddenBirthday.edit().remove(u.uid).apply()
        sentHistoryPrefs.edit().remove(u.uid).apply()
        u.delete().await()
        auth?.signOut()
    }

    /** 第一次登入時建立公開資料與好友代碼。 */
    suspend fun ensureAccount(): MyAccount {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        val store = db!!
        val ref = store.collection("users").document(u.uid)
        val snap = ref.get().await()
        val name = snap.getString("name") ?: (u.displayName?.takeIf { it.isNotBlank() } ?: "朋友")
        var code = snap.getString("friendCode")
        if (code == null) {
            repeat(5) {
                if (code != null) return@repeat
                val candidate = FriendCode.generate()
                val codeRef = store.collection("friendCodes").document(candidate)
                if (!codeRef.get().await().exists()) {
                    codeRef.set(mapOf("uid" to u.uid, "name" to name)).await()
                    code = candidate
                }
            }
            ref.set(mapOf("name" to name, "friendCode" to code), SetOptions.merge()).await()
        }
        return MyAccount(u.uid, name, code)
    }

    /** 我的帳號資料（名稱、代碼）。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val account: Flow<MyAccount?> = user.flatMapLatest { u ->
        if (u == null) flowOf(null) else docFlow("users", u.uid) { snap ->
            MyAccount(
                u.uid,
                snap?.getString("name") ?: u.displayName ?: "朋友",
                snap?.getString("friendCode"),
                snap?.getBoolean("paused") == true,
                snap?.getLong("streak")?.toInt() ?: 0,
                snap?.getLong("lastLoggedDay"),
                snap?.getString("mood"),
                snap?.getLong("moodDay"),
                snap.stringList("meals"),
                snap?.getLong("mealsDay"),
                snap?.getString("answer"),
                snap?.getLong("answerDay"),
                snap?.getString("birthday") ?: hiddenBirthday.getString(u.uid, null),
                snap?.getLong("waterDoneDay"),
                snap?.getString("weekGoal"),
                snap?.getLong("weekGoalDay"),
            )
        }
    }

    suspend fun rename(newName: String) {
        val u = auth?.currentUser ?: return
        val name = newName.trim().take(20).ifEmpty { return }
        val store = db!!
        store.collection("users").document(u.uid).set(mapOf("name" to name), SetOptions.merge()).await()
        store.collection("users").document(u.uid).get().await().getString("friendCode")?.let { code ->
            store.collection("friendCodes").document(code).set(mapOf("uid" to u.uid, "name" to name)).await()
        }
    }

    /** 更新好友看得到的狀態。 */
    suspend fun publish(status: Map<String, Any?>) {
        val u = auth?.currentUser ?: return
        db!!.collection("users").document(u.uid)
            .set(status + ("updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
            .await()
    }

    /** 今天的每日小任務都完成了：讓好友看到（暫停分享時不送）。 */
    suspend fun publishQuestsDone(today: Long) {
        if (account.first()?.paused == true) return
        publish(mapOf("questsDay" to today))
    }

    /** 設定這週的小目標；傳 null 清除。 */
    suspend fun setWeekGoal(goal: app.fitbite.core.domain.WeekGoal?, today: Long) {
        val u = auth?.currentUser ?: return
        val update: Map<String, Any?> = if (goal == null) {
            mapOf("weekGoal" to FieldValue.delete(), "weekGoalDay" to FieldValue.delete())
        } else {
            mapOf("weekGoal" to goal.name, "weekGoalDay" to today)
        }
        db!!.collection("users").document(u.uid).set(update, SetOptions.merge()).await()
    }

    /** 分享今天的心情；傳 null 清除。 */
    suspend fun setMood(mood: Mood?, today: Long) {
        val u = auth?.currentUser ?: return
        val update: Map<String, Any?> = if (mood == null) {
            mapOf("mood" to FieldValue.delete(), "moodDay" to FieldValue.delete())
        } else {
            mapOf("mood" to mood.name, "moodDay" to today)
        }
        db!!.collection("users").document(u.uid).set(update, SetOptions.merge()).await()
    }

    /** 分享今天吃了什麼（只有名稱）；傳空清單取消分享。 */
    suspend fun setMeals(names: List<String>, today: Long) {
        val u = auth?.currentUser ?: return
        val update: Map<String, Any?> = if (names.isEmpty()) {
            mapOf("meals" to FieldValue.delete(), "mealsDay" to FieldValue.delete())
        } else {
            mapOf("meals" to names, "mealsDay" to today)
        }
        db!!.collection("users").document(u.uid).set(update, SetOptions.merge()).await()
    }

    /** 設定生日（只存月-日）；傳 null 清除。 */
    suspend fun setBirthday(md: MonthDay?) {
        val u = auth?.currentUser ?: return
        val ref = db!!.collection("users").document(u.uid)
        val key = md?.let(Birthday::key)
        val paused = ref.get().await().getBoolean("paused") == true
        // 暫停分享中只改手機裡的，恢復分享時才讓好友看到。
        hiddenBirthday.edit().apply { if (paused && key != null) putString(u.uid, key) else remove(u.uid) }.apply()
        // 暫停時雲端也要寫一次（清掉），畫面才會跟著更新。
        val value: Any = key?.takeIf { !paused } ?: FieldValue.delete()
        ref.set(mapOf("birthday" to value, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge()).await()
    }

    /** 回答今日一問；傳空字串取消。 */
    suspend fun setAnswer(answer: String, today: Long) {
        val u = auth?.currentUser ?: return
        val clean = DailyQuestion.cleanAnswer(answer)
        val update: Map<String, Any?> = if (clean.isEmpty()) {
            mapOf("answer" to FieldValue.delete(), "answerDay" to FieldValue.delete())
        } else {
            mapOf("answer" to clean, "answerDay" to today)
        }
        db!!.collection("users").document(u.uid).set(update, SetOptions.merge()).await()
        if (clean.isNotEmpty()) SocialStats.recordAnswerDay(context, today)
    }

    /** 暫停分享：清掉好友看得到的進度，只留名稱與夥伴。 */
    suspend fun setPaused(paused: Boolean) {
        val u = auth?.currentUser ?: return
        val ref = db!!.collection("users").document(u.uid)
        if (paused) {
            ref.get().await().getString("birthday")?.let { hiddenBirthday.edit().putString(u.uid, it).commit() }
        }
        val update: Map<String, Any?> = if (paused) {
            mapOf(
                "paused" to true,
                "streak" to FieldValue.delete(),
                "lastLoggedDay" to FieldValue.delete(),
                "waterDoneDay" to FieldValue.delete(),
                "petLevel" to FieldValue.delete(),
                "mood" to FieldValue.delete(),
                "moodDay" to FieldValue.delete(),
                "meals" to FieldValue.delete(),
                "mealsDay" to FieldValue.delete(),
                "answer" to FieldValue.delete(),
                "answerDay" to FieldValue.delete(),
                "weekGoal" to FieldValue.delete(),
                "weekGoalDay" to FieldValue.delete(),
                "questsDay" to FieldValue.delete(),
                "badge" to FieldValue.delete(),
                "badgeDay" to FieldValue.delete(),
                "birthday" to FieldValue.delete(),
            )
        } else {
            buildMap {
                put("paused", false)
                hiddenBirthday.getString(u.uid, null)?.let { put("birthday", it) }
            }
        }
        ref.set(update, SetOptions.merge()).await()
        if (!paused) hiddenBirthday.edit().remove(u.uid).apply()
    }

    /** 暫停分享中，雲端若還留著生日或徽章就收起來；不會改動暫停狀態本身。 */
    suspend fun hideLeftovers() {
        val u = auth?.currentUser ?: return
        val ref = db!!.collection("users").document(u.uid)
        val snap = ref.get().await()
        if (snap.getBoolean("paused") != true) return
        val birthday = snap.getString("birthday")
        if (birthday == null && !snap.contains("badge")) return
        birthday?.let { hiddenBirthday.edit().putString(u.uid, it).commit() }
        val clear = listOf("birthday", "badge", "badgeDay").associateWith { FieldValue.delete() }
        ref.set(clear, SetOptions.merge()).await()
    }

    /** 用代碼送出好友邀請，回傳對方名稱。 */
    suspend fun sendRequest(rawCode: String): String {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        val code = FriendCode.normalize(rawCode) ?: throw FriendError("代碼是 6 碼英數字，再確認一下")
        val store = db!!
        val target = store.collection("friendCodes").document(code).get().await()
        val otherUid = target.getString("uid") ?: throw FriendError("找不到這個代碼")
        if (otherUid == u.uid) throw FriendError("這是你自己的代碼")
        val otherName = target.getString("name") ?: "朋友"
        val myName = ensureAccount().name
        val id = friendshipId(u.uid, otherUid)
        val ref = store.collection("friendships").document(id)
        val existing = try {
            ref.get().await()
        } catch (_: Exception) {
            null // 沒有權限讀＝文件不存在
        }
        if (existing?.exists() == true) {
            throw FriendError(if (existing.getString("status") == "accepted") "你們已經是好友了" else "已經有一筆邀請了")
        }
        ref.set(
            mapOf(
                "members" to listOf(u.uid, otherUid).sorted(),
                "requester" to u.uid,
                "status" to "pending",
                "names" to mapOf(u.uid to myName, otherUid to otherName),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        return otherName
    }

    suspend fun accept(id: String) {
        db?.collection("friendships")?.document(id)
            ?.update(mapOf("status" to "accepted", "since" to FieldValue.serverTimestamp()))?.await()
    }

    /** 婉拒、取消邀請。 */
    suspend fun remove(id: String) {
        db?.collection("friendships")?.document(id)?.delete()?.await()
    }

    /** 解除好友：共同的挑戰和整段聊天一起處理掉。中途失敗可以再按一次。 */
    suspend fun unfriend(friendUid: String) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        val store = db!!
        store.collection("challenges").whereArrayContains("memberUids", u.uid).get().await().documents.forEach { c ->
            val members = c.stringList("memberUids")
            if (friendUid !in members) return@forEach
            when (c.getString("owner")) {
                friendUid -> dropMember(c.reference, u.uid)
                u.uid -> if (members.size > 2) dropMember(c.reference, friendUid) else c.reference.delete().await()
            }
        }
        dropChat(store.collection("friendships").document(friendshipId(u.uid, friendUid)), u.uid)
    }

    /** 刪掉整段聊天（好友關係或只剩自己的群組）。別人的留言只能和它在同一批刪掉（規則這樣限制）；一批放不下時，先刪自己的。 */
    private suspend fun dropChat(ref: DocumentReference, myUid: String) {
        val all = ref.collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).get().await().documents
        val reads = ref.collection("reads").get().await().documents
        val room = BATCH - 1 - reads.size
        val last = if (all.size <= room) all else {
            val (mine, theirs) = all.partition { it.getString("from") == myUid }
            mine.chunked(BATCH).forEach { part ->
                db!!.batch().apply { part.forEach { delete(it.reference) } }.commit().await()
            }
            theirs.take(room)
        }
        db!!.batch().apply {
            (last + reads).forEach { delete(it.reference) }
            delete(ref)
        }.commit().await()
    }

    private suspend fun dropMember(challenge: DocumentReference, uid: String) {
        challenge.update(
            mapOf(
                "memberUids" to FieldValue.arrayRemove(uid),
                "names.$uid" to FieldValue.delete(),
                "progress.$uid" to FieldValue.delete(),
            ),
        ).await()
    }

    /** 退出別人發起的挑戰，名稱和進度一起移除。 */
    suspend fun leaveChallenge(id: String) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        dropMember(db!!.collection("challenges").document(id), u.uid)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val friendships: Flow<List<Friendship>> = user.flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else queryFlow(
            db!!.collection("friendships").whereArrayContains("members", u.uid),
        ) { docs ->
            docs.mapNotNull { it.toFriendship(u.uid) }
        }
    }

    /** 背景檢查用：一次性讀取所有好友關係（含還沒接受的邀請）。 */
    suspend fun friendshipsOnce(): List<Friendship> {
        val u = auth?.currentUser ?: return emptyList()
        return db!!.collection("friendships").whereArrayContains("members", u.uid).get().await()
            .documents.mapNotNull { it.toFriendship(u.uid) }
    }

    private fun com.google.firebase.firestore.DocumentSnapshot.toFriendship(myUid: String): Friendship? {
        @Suppress("UNCHECKED_CAST")
        val members = get("members") as? List<String> ?: return null
        val other = members.firstOrNull { it != myUid } ?: return null
        @Suppress("UNCHECKED_CAST")
        val names = get("names") as? Map<String, String>
        return Friendship(
            id = id,
            otherUid = other,
            otherName = names?.get(other) ?: "朋友",
            accepted = getString("status") == "accepted",
            incoming = getString("requester") != myUid,
            sinceDay = getTimestamp("since")?.toDate()?.toInstant()
                ?.atZone(java.time.ZoneId.systemDefault())?.toLocalDate()?.toEpochDay(),
        )
    }

    /** 已接受好友的即時狀態。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val friendStatuses: Flow<List<FriendStatus>> = friendships.flatMapLatest { list ->
        val friends = list.filter { it.accepted }
        if (friends.isEmpty()) flowOf(emptyList()) else combine(
            friends.map { f ->
                docFlow("users", f.otherUid) { snap ->
                    FriendStatus(
                        uid = f.otherUid,
                        name = snap?.getString("name") ?: f.otherName,
                        mascot = snap?.getString("mascot") ?: "KAKA",
                        petLevel = snap?.getLong("petLevel")?.toInt() ?: 1,
                        streak = snap?.getLong("streak")?.toInt() ?: 0,
                        lastLoggedDay = snap?.getLong("lastLoggedDay"),
                        waterDoneDay = snap?.getLong("waterDoneDay"),
                        paused = snap?.getBoolean("paused") == true,
                        mood = snap?.getString("mood"),
                        moodDay = snap?.getLong("moodDay"),
                        meals = snap.stringList("meals"),
                        mealsDay = snap?.getLong("mealsDay"),
                        friendSinceDay = f.sinceDay,
                        answer = snap?.getString("answer"),
                        answerDay = snap?.getLong("answerDay"),
                        updatedAtMillis = snap?.getTimestamp("updatedAt")?.toDate()?.time,
                        birthday = snap?.getString("birthday"),
                        weekGoal = snap?.getString("weekGoal"),
                        weekGoalDay = snap?.getLong("weekGoalDay"),
                        badge = snap?.getString("badge"),
                        badgeDay = snap?.getLong("badgeDay"),
                        questsDay = snap?.getLong("questsDay"),
                    )
                }
            },
        ) { it.toList() }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val inbox: Flow<List<InboxItem>> = user.flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else queryFlow(
            db!!.collection("users").document(u.uid).collection("inbox")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(30),
        ) { docs ->
            val now = java.time.LocalDateTime.now()
            docs.mapNotNull { it.toInboxItem() }.also(::noteReceived).filter {
                it.type != FriendInteraction.MORNING || MorningCall.isDue(it.wakeDay, now.toLocalDate().toEpochDay(), now.hour)
            }
        }
    }

    /** 還沒讀的早安叫醒（背景檢查用；只用 type 篩選，不需要複合索引）。 */
    suspend fun morningCalls(): List<InboxItem> {
        val u = auth?.currentUser ?: return emptyList()
        val snap = db!!.collection("users").document(u.uid).collection("inbox")
            .whereEqualTo("type", FriendInteraction.MORNING.name).limit(10).get().await()
        return snap.documents.mapNotNull { it.toInboxItem() }.filter { !it.read }
    }

    /** 最近收到的互動（背景檢查用，一次性讀取）。 */
    suspend fun recentInbox(): List<InboxItem> {
        val u = auth?.currentUser ?: return emptyList()
        val snap = db!!.collection("users").document(u.uid).collection("inbox")
            .orderBy("createdAt", Query.Direction.DESCENDING).limit(10).get().await()
        return snap.documents.mapNotNull { it.toInboxItem() }.also(::noteReceived)
    }

    /** 收到的互動算進火花。 */
    private fun noteReceived(items: List<InboxItem>) = items.groupBy { it.fromUid }.forEach { (uid, list) ->
        SparkDays.record(context, uid, got = list.map { it.receivedDay() }.toSet())
    }

    /** 和一位好友的留言算進火花。 */
    private fun noteMessages(friendUid: String, messages: List<ChatMessage>) {
        val (mine, theirs) = messages.partition { it.mine }
        SparkDays.record(context, friendUid, sent = mine.map { it.day() }.toSet(), got = theirs.map { it.day() }.toSet())
    }

    private fun ChatMessage.day(): Long =
        java.time.Instant.ofEpochMilli(createdAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()

    val signedIn: Boolean get() = auth?.currentUser != null

    /** 今天有沒有送出任何好友互動。 */
    fun sentAnyToday(): Boolean {
        val today = LocalDate.now().toEpochDay()
        return sentLog.all.values.any { it == today }
    }

    fun sentToday(friendUid: String, type: FriendInteraction): Boolean =
        sentLog.getLong("$friendUid/${type.name}", -1) == LocalDate.now().toEpochDay()

    suspend fun send(friendUid: String, type: FriendInteraction, extra: Map<String, Any> = emptyMap()) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        if (sentToday(friendUid, type)) throw FriendError("今天已經送過了，明天再來")
        val myName = ensureAccount().name
        val sent = db!!.collection("users").document(friendUid).collection("inbox").add(
            mapOf(
                "from" to u.uid,
                "fromName" to myName,
                "fromMascot" to MascotRepository.getInstance(context).preference.first().mascot.name,
                "type" to type.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "read" to false,
            ) + extra,
        ).await()
        ring(friendUid, sent.id, inbox = true)
        sentLog.edit().putLong("$friendUid/${type.name}", LocalDate.now().toEpochDay()).apply()
        addSentHistory(u.uid, SentItem(friendUid, type, System.currentTimeMillis(), extra["food"] as? String, extra["snack"] as? String))
        SocialStats.recordSent(context, type.name)
        app.fitbite.core.data.InteractionDays.record(context, friendUid, LocalDate.now().toEpochDay())
        SparkDays.record(context, friendUid, sent = setOf(LocalDate.now().toEpochDay()))
    }

    val sentHistory: Flow<List<SentItem>> = user.combine(sentHistoryVersion) { u, _ -> u?.let { readSentHistory(it.uid) }.orEmpty() }

    private fun readSentHistory(myUid: String): List<SentItem> {
        val saved = JSONArray(sentHistoryPrefs.getString(myUid, null) ?: return emptyList())
        return (0 until saved.length()).mapNotNull { i ->
            val o = saved.getJSONObject(i)
            val type = FriendInteraction.entries.firstOrNull { it.name == o.getString("type") } ?: return@mapNotNull null
            SentItem(
                o.getString("to"), type, o.getLong("at"),
                food = o.optString("food").ifEmpty { null },
                snack = o.optString("snack").ifEmpty { null },
            )
        }
    }

    private fun addSentHistory(myUid: String, item: SentItem) {
        val kept = readSentHistory(myUid).filter { it.atMillis > item.atMillis - SENT_HISTORY_MILLIS }.takeLast(SENT_HISTORY_MAX - 1)
        val json = JSONArray()
        (kept + item).forEach {
            json.put(JSONObject().put("to", it.toUid).put("type", it.type.name).put("at", it.atMillis).put("food", it.food).put("snack", it.snack))
        }
        sentHistoryPrefs.edit().putString(myUid, json.toString()).apply()
        sentHistoryVersion.value++
    }

    suspend fun markRead(ids: List<String>) {
        val u = auth?.currentUser ?: return
        val store = db!!
        if (ids.isEmpty()) return
        val batch = store.batch()
        ids.forEach { batch.update(store.collection("users").document(u.uid).collection("inbox").document(it), "read", true) }
        batch.commit().await()
    }

    suspend fun deleteInbox(id: String) {
        val u = auth?.currentUser ?: return
        db!!.collection("users").document(u.uid).collection("inbox").document(id).delete().await()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val challenges: Flow<List<Challenge>> = user.flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else queryFlow(
            db!!.collection("challenges").whereArrayContains("memberUids", u.uid),
        ) { docs -> docs.mapNotNull { it.toChallenge() }.sortedByDescending { it.startDay } }
    }

    /** 發起挑戰：從今天開始，自己加上選的好友。 */
    suspend fun createChallenge(type: Challenge.Type, days: Int, friends: List<FriendStatus>, note: String = "") {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        if (friends.isEmpty()) throw FriendError("至少選一位好友")
        val me = ensureAccount()
        val uids = listOf(u.uid) + friends.map { it.uid }
        db!!.collection("challenges").add(
            mapOf(
                "type" to type.name,
                "startDay" to LocalDate.now().toEpochDay(),
                "days" to days,
                "owner" to u.uid,
                "memberUids" to uids,
                "names" to (mapOf(u.uid to me.name) + friends.associate { it.uid to it.name }),
                "progress" to uids.associateWith { emptyList<Long>() },
                "note" to Challenge.cleanNote(note),
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun deleteChallenge(id: String) {
        db?.collection("challenges")?.document(id)?.delete()?.await()
    }

    /** 更新自己在進行中挑戰的進度。 */
    suspend fun syncChallengeProgress(
        loggedDays: Set<Long>,
        waterDoneToday: Boolean,
        threeMealsToday: Boolean,
        breakfastToday: Boolean = false,
    ) {
        val u = auth?.currentUser ?: return
        val store = db!!
        val today = LocalDate.now().toEpochDay()
        val snap = store.collection("challenges").whereArrayContains("memberUids", u.uid).get().await()
        snap.documents.mapNotNull { it.toChallenge() }.filter { it.isActive(today) }.forEach { c ->
            val ref = store.collection("challenges").document(c.id)
            when (c.type) {
                Challenge.Type.LOG -> {
                    val days = Challenge.logDaysInWindow(loggedDays, c.startDay, c.days)
                    val current = c.members.firstOrNull { it.uid == u.uid }?.doneDays.orEmpty()
                    if (days.toSet() != current) ref.update("progress.${u.uid}", days).await()
                }
                Challenge.Type.WATER -> if (waterDoneToday) {
                    val current = c.members.firstOrNull { it.uid == u.uid }?.doneDays.orEmpty()
                    if (today !in current) ref.update("progress.${u.uid}", FieldValue.arrayUnion(today)).await()
                }
                Challenge.Type.MEALS -> if (threeMealsToday) {
                    val current = c.members.firstOrNull { it.uid == u.uid }?.doneDays.orEmpty()
                    if (today !in current) ref.update("progress.${u.uid}", FieldValue.arrayUnion(today)).await()
                }
                Challenge.Type.BREAKFAST -> if (breakfastToday) {
                    val current = c.members.firstOrNull { it.uid == u.uid }?.doneDays.orEmpty()
                    if (today !in current) ref.update("progress.${u.uid}", FieldValue.arrayUnion(today)).await()
                }
                // 步數由 markStepsDoneToday 另外更新。
                Challenge.Type.STEPS -> Unit
            }
        }
    }

    /** 今天步數達標：把進行中的「一起走路」挑戰打勾。 */
    suspend fun markStepsDoneToday() {
        val u = auth?.currentUser ?: return
        val store = db!!
        // 暫停分享時，挑戰也不打勾。
        if (store.collection("users").document(u.uid).get().await().getBoolean("paused") == true) return
        val today = LocalDate.now().toEpochDay()
        val snap = store.collection("challenges").whereArrayContains("memberUids", u.uid).get().await()
        snap.documents.mapNotNull { it.toChallenge() }
            .filter { it.type == Challenge.Type.STEPS && it.isActive(today) }
            .filter { c -> today !in c.members.firstOrNull { it.uid == u.uid }?.doneDays.orEmpty() }
            .forEach { c ->
                store.collection("challenges").document(c.id)
                    .update("progress.${u.uid}", FieldValue.arrayUnion(today)).await()
            }
    }

    /** 聊天在雲端的位置；[chatId] 是好友的 uid 或 [FriendGroup.id]。 */
    private fun chatRef(myUid: String, chatId: String): DocumentReference =
        if (FriendGroup.isGroup(chatId)) db!!.collection("groups").document(FriendGroup.groupId(chatId))
        else db!!.collection("friendships").document(friendshipId(myUid, chatId))

    /** 和某位好友或群組的留言（最近 50 則，舊到新）。 */
    fun messages(chatId: String): Flow<List<ChatMessage>> {
        val u = auth?.currentUser ?: return flowOf(emptyList())
        return queryFlow(
            chatRef(u.uid, chatId).collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(50),
        ) { docs ->
            docs.map { it.toChatMessage(u.uid) }.reversed().also { if (!FriendGroup.isGroup(chatId)) noteMessages(chatId, it) }
        }
    }

    private fun DocumentSnapshot.toChatMessage(myUid: String) = ChatMessage(
        id = id,
        mine = getString("from") == myUid,
        text = getString("text").orEmpty(),
        createdAtMillis = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        from = getString("from").orEmpty(),
    )

    /** 其他人看到什麼時候（uid → 毫秒），「已讀」用。 */
    fun reads(chatId: String): Flow<Map<String, Long>> {
        val u = auth?.currentUser ?: return flowOf(emptyMap())
        return queryFlow(chatRef(u.uid, chatId).collection("reads")) { docs ->
            docs.filter { it.id != u.uid }.associate { it.id to (it.getTimestamp("at")?.toDate()?.time ?: 0L) }
        }
    }

    /** 告訴對方我看到 [atMillis] 這則了；同一則只記一次。暫停分享時不記。 */
    suspend fun markSeen(chatId: String, atMillis: Long) {
        val u = auth?.currentUser ?: return
        val key = "${u.uid}/$chatId"
        if (atMillis <= seenLog.getLong(key, 0L) || account.first()?.paused == true) return
        seenLog.edit().putLong(key, atMillis).apply()
        try {
            chatRef(u.uid, chatId).collection("reads").document(u.uid).set(mapOf("at" to FieldValue.serverTimestamp())).await()
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            // 沒記到，下次打開再記。
            seenLog.edit().remove(key).apply()
        }
    }

    /** 我在的群組。剛建立、雲端還沒存好的先不列，留言才讀得到。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val groups: Flow<List<FriendGroup>> = user.flatMapLatest { u ->
        if (u == null) flowOf(emptyList()) else queryFlow(
            db!!.collection("groups").whereArrayContains("memberUids", u.uid),
        ) { docs -> docs.filter { it.getTimestamp("createdAt") != null }.map { it.toGroup() } }
            // 群組讀不到時，好友頁照樣顯示。
            .onStart { emit(emptyList()) }
    }

    private fun DocumentSnapshot.toGroup() = FriendGroup(
        id = FriendGroup.chatId(id),
        name = getString("name").orEmpty(),
        members = stringList("memberUids"),
        names = (get("names") as? Map<*, *>).orEmpty().entries.associate { "${it.key}" to "${it.value}" },
    )

    /** 建立群組，回傳聊天代號。 */
    suspend fun createGroup(name: String, friends: List<Pair<String, String>>): String {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        if (friends.isEmpty()) throw FriendError("至少選一位好友")
        if (friends.size >= FriendGroup.MAX) throw FriendError("群組最多 ${FriendGroup.MAX} 人")
        val myName = ensureAccount().name
        val names = mapOf(u.uid to myName) + friends
        val ref = db!!.collection("groups").add(
            mapOf(
                "name" to FriendGroup.nameOr(name, names.values.toList()),
                "memberUids" to names.keys.toList(),
                "names" to names,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
        return FriendGroup.chatId(ref.id)
    }

    suspend fun renameGroup(chatId: String, name: String) {
        val clean = name.trim().take(FriendGroup.NAME_MAX).ifEmpty { throw FriendError("名稱不能空白") }
        db!!.collection("groups").document(FriendGroup.groupId(chatId)).update("name", clean).await()
    }

    suspend fun addToGroup(chatId: String, uid: String, name: String) {
        db!!.collection("groups").document(FriendGroup.groupId(chatId))
            .update(mapOf("memberUids" to FieldValue.arrayUnion(uid), "names.$uid" to name)).await()
    }

    /** 退出群組；最後一個人離開時整段聊天一起刪掉。 */
    suspend fun leaveGroup(chatId: String) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        val ref = chatRef(u.uid, chatId)
        if (ref.get().await().stringList("memberUids").size <= 1) return dropChat(ref, u.uid)
        ref.collection("reads").document(u.uid).delete().await()
        ref.update(mapOf("memberUids" to FieldValue.arrayRemove(u.uid), "names.${u.uid}" to FieldValue.delete())).await()
    }

    /** 每位好友和每個群組的最後一則留言，好友清單和未讀數字用。 */
    @OptIn(ExperimentalCoroutinesApi::class)
    val lastMessages: Flow<Map<String, ChatMessage>> = user.flatMapLatest { u ->
        if (u == null) return@flatMapLatest flowOf(emptyMap())
        combine(friendships, groups) { list, mine ->
            (list.filter { it.accepted }.map { it.otherUid } + mine.map { it.id }).toSet()
        }.distinctUntilChanged().flatMapLatest { uids ->
            if (uids.isEmpty()) return@flatMapLatest flowOf(emptyMap())
            combine(
                uids.map { uid ->
                    queryFlow(
                        chatRef(u.uid, uid).collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(1),
                    ) { docs -> docs.firstOrNull()?.toChatMessage(u.uid)?.also { if (!FriendGroup.isGroup(uid)) noteMessages(uid, listOf(it)) }?.let { uid to it } }
                        // 有一位讀不到時，其他人的照樣顯示。
                        .onStart { emit(null) }
                },
            ) { it.filterNotNull().toMap() }
        }
    }

    /** 小工具用：一次讀取好友狀態。 */
    suspend fun friendStatusesOnce(): List<FriendStatus> {
        val u = auth?.currentUser ?: return emptyList()
        val store = db!!
        val friendships = store.collection("friendships").whereArrayContains("members", u.uid).get().await()
        return friendships.documents.filter { it.getString("status") == "accepted" }.mapNotNull { f ->
            @Suppress("UNCHECKED_CAST")
            val other = (f.get("members") as? List<String>)?.firstOrNull { it != u.uid } ?: return@mapNotNull null
            @Suppress("UNCHECKED_CAST")
            val fallbackName = (f.get("names") as? Map<String, String>)?.get(other) ?: "朋友"
            val snap = try {
                store.collection("users").document(other).get().await()
            } catch (_: Exception) {
                null
            }
            FriendStatus(
                uid = other,
                name = snap?.getString("name") ?: fallbackName,
                mascot = snap?.getString("mascot") ?: "KAKA",
                petLevel = snap?.getLong("petLevel")?.toInt() ?: 1,
                streak = snap?.getLong("streak")?.toInt() ?: 0,
                lastLoggedDay = snap?.getLong("lastLoggedDay"),
                waterDoneDay = snap?.getLong("waterDoneDay"),
                paused = snap?.getBoolean("paused") == true,
                mood = snap?.getString("mood"),
                moodDay = snap?.getLong("moodDay"),
                birthday = snap?.getString("birthday"),
                weekGoal = snap?.getString("weekGoal"),
                weekGoalDay = snap?.getLong("weekGoalDay"),
                badge = snap?.getString("badge"),
                badgeDay = snap?.getLong("badgeDay"),
                questsDay = snap?.getLong("questsDay"),
            )
        }.sortedBy { it.name }
    }

    /** 背景檢查用：各好友傳來、時間晚於 [sinceMillis] 的留言（對方名稱 to 內容）。 */
    suspend fun newMessagesSince(sinceMillis: Long): List<IncomingMessage> {
        val u = auth?.currentUser ?: return emptyList()
        val store = db!!
        val friendships = store.collection("friendships").whereArrayContains("members", u.uid).get().await()
        return friendships.documents.filter { it.getString("status") == "accepted" }.flatMap { f ->
            @Suppress("UNCHECKED_CAST")
            val names = f.get("names") as? Map<String, String>
            @Suppress("UNCHECKED_CAST")
            val other = (f.get("members") as? List<String>)?.firstOrNull { it != u.uid }
            val name = other?.let { names?.get(it) } ?: "朋友"
            f.reference.collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(5).get().await()
                .documents.also { docs -> other?.let { uid -> noteMessages(uid, docs.map { it.toChatMessage(u.uid) }) } }
                .mapNotNull { d ->
                    val at = d.getTimestamp("createdAt")?.toDate()?.time ?: return@mapNotNull null
                    if (d.getString("from") == u.uid || at <= sinceMillis) return@mapNotNull null
                    IncomingMessage(other.orEmpty(), name, ChatMessage(d.id, false, d.getString("text").orEmpty(), at))
                }
        }.plus(newGroupMessagesSince(u.uid, sinceMillis)).sortedBy { it.message.createdAtMillis }
    }

    /** 群組的新留言：誰（uid 是群組的聊天代號）說了什麼。 */
    private suspend fun newGroupMessagesSince(myUid: String, sinceMillis: Long): List<IncomingMessage> = try {
        db!!.collection("groups").whereArrayContains("memberUids", myUid).get().await().documents.flatMap { d ->
            val group = d.toGroup()
            d.reference.collection("messages").orderBy("createdAt", Query.Direction.DESCENDING).limit(5).get().await()
                .documents.map { it.toChatMessage(myUid) }
                .filter { !it.mine && it.createdAtMillis > sinceMillis }
                .map { IncomingMessage(group.id, "${group.names[it.from] ?: "朋友"}（${group.name}）", it) }
        }
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        // 群組讀不到時，好友的留言照樣通知。
        emptyList()
    }

    /** [chatId] 是好友的 uid 或群組的聊天代號。 */
    suspend fun sendMessage(chatId: String, text: String) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        val clean = text.trim().take(200)
        if (clean.isEmpty()) return
        val sent = chatRef(u.uid, chatId).collection("messages").add(
            mapOf("from" to u.uid, "text" to clean, "createdAt" to FieldValue.serverTimestamp()),
        ).await()
        ring(chatId, sent.id)
        if (!FriendGroup.isGroup(chatId)) SparkDays.record(context, chatId, sent = setOf(LocalDate.now().toEpochDay()))
    }

    /** 收回自己的留言（規則只允許刪自己的）。 */
    suspend fun unsendMessage(chatId: String, messageId: String) {
        val u = auth?.currentUser ?: throw FriendError("請先登入")
        chatRef(u.uid, chatId).collection("messages")
            .document(messageId).delete().await()
    }

    /** 背景檢查用：最近 [withinDays] 天內結束的挑戰。 */
    suspend fun recentlyFinishedChallenges(today: Long, withinDays: Int = 3): List<Challenge> {
        val u = auth?.currentUser ?: return emptyList()
        val snap = db!!.collection("challenges").whereArrayContains("memberUids", u.uid).get().await()
        return snap.documents.mapNotNull { it.toChallenge() }
            .filter { it.isFinished(today) && today - it.endDay <= withinDays }
    }

    /** 進行中的挑戰（背景通知用，一次性讀取）。 */
    suspend fun activeChallengesOnce(today: Long): List<Challenge> {
        val u = auth?.currentUser ?: return emptyList()
        val snap = db!!.collection("challenges").whereArrayContains("memberUids", u.uid).get().await()
        return snap.documents.mapNotNull { it.toChallenge() }.filter { it.isActive(today) }
    }

    val myUid: String? get() = auth?.currentUser?.uid

    private fun DocumentSnapshot?.stringList(field: String): List<String> =
        (this?.get(field) as? List<*>)?.filterIsInstance<String>().orEmpty()

    private fun DocumentSnapshot.toChallenge(): Challenge? {
        val type = Challenge.Type.fromKey(getString("type")) ?: return null
        @Suppress("UNCHECKED_CAST")
        val uids = get("memberUids") as? List<String> ?: return null
        @Suppress("UNCHECKED_CAST")
        val names = get("names") as? Map<String, String> ?: emptyMap()
        @Suppress("UNCHECKED_CAST")
        val progress = get("progress") as? Map<String, List<Number>> ?: emptyMap()
        return Challenge(
            id = id,
            type = type,
            startDay = getLong("startDay") ?: return null,
            days = getLong("days")?.toInt() ?: 7,
            ownerUid = getString("owner").orEmpty(),
            members = uids.map { uid ->
                Challenge.Member(uid, names[uid] ?: "朋友", progress[uid].orEmpty().map { it.toLong() }.toSet())
            },
            note = Challenge.cleanNote(getString("note").orEmpty()),
        )
    }

    private fun DocumentSnapshot.toInboxItem(): InboxItem? = InboxItem(
        id = id,
        fromUid = getString("from").orEmpty(),
        fromName = getString("fromName") ?: "朋友",
        fromMascot = getString("fromMascot"),
        type = FriendInteraction.fromKey(getString("type")) ?: return null,
        createdAtMillis = getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis(),
        read = getBoolean("read") == true,
        food = getString("food")?.let(FriendInteraction::cleanFoodName),
        foodId = getString("foodId"),
        snack = getString("snack"),
        wakeDay = getLong("wakeDay"),
        quote = getLong("quote"),
    )

    private fun <T> docFlow(collection: String, id: String, map: (DocumentSnapshot?) -> T): Flow<T> = callbackFlow {
        val reg = db!!.collection(collection).document(id).addSnapshotListener { snap, _ ->
            trySend(map(snap?.takeIf { it.exists() }))
        }
        awaitClose { reg.remove() }
    }

    private fun <T> queryFlow(query: Query, map: (List<DocumentSnapshot>) -> T): Flow<T> = callbackFlow {
        val reg = query.addSnapshotListener { snap, _ ->
            if (snap != null) trySend(map(snap.documents))
        }
        awaitClose { reg.remove() }
    }

    companion object {
        /** Firestore 一批最多幾個寫入。 */
        private const val BATCH = 500

        /** 即時通知的小程式（push/Code.js）。 */
        private const val PUSH_URL = "https://script.google.com/macros/s/AKfycbwBzjGxP24qnLJnqwxzX2EfCsiB_WKexIGcVSbAaTZ1GzWEIgEEAT9aX-HcFknE24q7/exec"

        private const val SENT_HISTORY_MILLIS = 14L * 86_400_000
        private const val SENT_HISTORY_MAX = 100

        @Volatile private var instance: FriendsRepository? = null

        fun getInstance(context: Context): FriendsRepository =
            instance ?: synchronized(this) {
                instance ?: FriendsRepository(context.applicationContext).also { instance = it }
            }
    }
}

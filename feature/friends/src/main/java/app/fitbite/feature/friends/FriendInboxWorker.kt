package app.fitbite.feature.friends

import app.fitbite.core.data.SparkDays
import app.fitbite.core.domain.Challenge
import app.fitbite.core.domain.FriendInteraction
import app.fitbite.core.domain.MorningCall
import app.fitbite.core.domain.FriendSquad
import app.fitbite.core.domain.FriendStatus
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.content.pm.PackageManager
import kotlinx.coroutines.flow.first
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * 檢查有沒有新的好友互動和留言，有就跳通知。
 * 平常由即時通知叫醒（[PushService]）；另外每 15 分鐘看一次，即時通知沒送到時也不會漏。
 */
class FriendInboxWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = FriendsRepository.getInstance(applicationContext)
        if (!repo.available || !repo.signedIn) return Result.success()
        val items = try {
            repo.recentInbox()
        } catch (_: Exception) {
            return Result.retry()
        }
        val prefs = applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastSeen = prefs.getLong(KEY_LAST, 0L)
        // 早安叫醒另外在隔天早上通知。
        val fresh = items.filter { !it.read && it.createdAtMillis > lastSeen && it.type != FriendInteraction.MORNING }
        val nick = app.fitbite.core.data.FriendNicknames.getInstance(applicationContext)
        // 靜音的好友：不跳通知，App 裡照樣看得到。
        val muted = app.fitbite.core.data.MutedFriends.get(applicationContext)
        if (fresh.isNotEmpty()) {
            val audible = fresh.filter { it.fromUid !in muted }
            if (audible.isNotEmpty()) notify(applicationContext, audible.map { it.copy(fromName = nick.display(it.fromUid, it.fromName)) })
            prefs.edit().putLong(KEY_LAST, fresh.maxOf { it.createdAtMillis }).apply()
            // 一週回顧用：回謝不算（那是對方回你的）。
            app.fitbite.core.data.SocialStats.recordReceived(
                applicationContext,
                fresh.filter { it.type != FriendInteraction.THANKS }.map {
                    java.time.Instant.ofEpochMilli(it.createdAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
                },
            )
            app.fitbite.core.data.SocialStats.recordReceivedTypes(
                applicationContext,
                // 回謝也記下來（「暖心好友」徽章用），其他徽章只看各自的種類。
                fresh.map { it.type.name },
            )
        }
        // 順便更新好友小工具。
        try {
            FriendsWidget.refreshAll(applicationContext)
        } catch (_: Exception) {
            // 小工具更新失敗不影響通知。
        }
        // 好友留言：第一次執行只記下時間，不把舊留言全部跳出來。
        val lastMsg = prefs.getLong(KEY_LAST_MSG, 0L)
        if (lastMsg == 0L) {
            prefs.edit().putLong(KEY_LAST_MSG, System.currentTimeMillis()).apply()
        } else {
            val messages = try {
                repo.newMessagesSince(lastMsg)
            } catch (_: Exception) {
                emptyList()
            }
            if (messages.isNotEmpty()) {
                // 靜音的，和已經在對話裡看到的，都不跳。
                val audible = messages.filter {
                    it.fromUid !in muted && it.message.createdAtMillis > ChatReadState.readAt(applicationContext, it.fromUid)
                }
                if (audible.isNotEmpty()) notifyMessages(applicationContext, audible.map { it.copy(fromName = nick.display(it.fromUid, it.fromName)) })
                prefs.edit().putLong(KEY_LAST_MSG, messages.maxOf { it.message.createdAtMillis }).apply()
            }
        }
        // 即時通知只急著看留言和互動，其他等定時檢查。
        if (inputData.getBoolean(KEY_NOW, false)) return Result.success()
        notifyMorningCalls(repo, prefs)
        notifyFinishedChallenges(repo, prefs)
        notifyFriendMilestones(repo, prefs)
        notifyTeamDoneToday(repo, prefs)
        notifyChallengeInvites(repo, prefs)
        notifyChallengeLastDay(repo, prefs)
        nudgeMyChallenges(repo, prefs)
        notifyFriendRequests(repo, prefs)
        StepsChallengeSync.run(applicationContext)
        return Result.success()
    }

    /** 好友前一晚預約的早安叫醒：當天早上 7 點後通知一次。 */
    private suspend fun notifyMorningCalls(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val now = java.time.LocalDateTime.now()
        val today = now.toLocalDate().toEpochDay()
        val calls = try {
            repo.morningCalls()
        } catch (_: Exception) {
            return
        }
        val notified = prefs.getStringSet(KEY_MORNING, emptySet()).orEmpty()
        val due = calls.filter { MorningCall.shouldNotify(it.wakeDay, today, now.hour) && it.id !in notified }
        if (due.isEmpty()) return
        val nick = app.fitbite.core.data.FriendNicknames.getInstance(applicationContext)
        val names = due.map { nick.display(it.fromUid, it.fromName) }.distinct().joinToString("、")
        post(applicationContext, MORNING_NOTIFICATION_ID, "早安 ☀️ $names 叫你起床吃早餐", "好好吃頓早餐，記得記錄喔")
        // 只留最近的，避免越存越多。
        prefs.edit().putStringSet(KEY_MORNING, (calls.map { it.id }.toSet() intersect notified) + due.map { it.id }).apply()
    }

    /** 挑戰結束後通知一次總結。 */
    private suspend fun notifyFinishedChallenges(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val today = java.time.LocalDate.now().toEpochDay()
        val finished = try {
            repo.recentlyFinishedChallenges(today)
        } catch (_: Exception) {
            return
        }
        app.fitbite.core.data.SocialStats.recordChallengesFinished(applicationContext, finished.map { it.id })
        val notified = prefs.getStringSet(KEY_CHALLENGES, emptySet()).orEmpty()
        val fresh = finished.filter { it.id !in notified }
        if (fresh.isEmpty()) return
        val c = fresh.first()
        val mates = c.members.map { it.uid }.filter { it != repo.myUid }
        val highFive = sendAllAction(applicationContext, mates, CHALLENGE_NOTIFICATION_ID, FriendInteraction.HIGH_FIVE, "跟大家擊掌 ✋")
        post(applicationContext, CHALLENGE_NOTIFICATION_ID, "挑戰完成 🎉", c.finishMessage(repo.myUid), highFive)
        prefs.edit().putStringSet(KEY_CHALLENGES, notified + fresh.map { it.id }).apply()
    }

    /** 晚上 8 點後，進行中的挑戰我今天還沒打勾：每天溫和提醒一次（步數挑戰不提醒，因為不一定走得到）。 */
    private suspend fun nudgeMyChallenges(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val now = java.time.LocalDateTime.now()
        if (now.hour < 20) return
        val today = now.toLocalDate().toEpochDay()
        if (prefs.getLong(KEY_NUDGE_DAY, -1L) == today) return
        val myUid = repo.myUid ?: return
        val active = try {
            repo.activeChallengesOnce(today)
        } catch (_: Exception) {
            return
        }
        val pending = active.filter { it.type != Challenge.Type.STEPS && it.myPendingToday(today, myUid) }
        if (pending.isEmpty()) return
        val c = pending.first()
        val others = c.doneTodayCount(today)
        val text = if (others > 0) "已經有 $others 人打勾了，${c.type.verb}就完成今天 ✓" else "${c.type.verb}就能打勾，大家一起加油"
        // 喝水挑戰直接記一杯；走路要靠步數，不放按鈕；其他打開記錄頁。
        val quick = when (c.type) {
            Challenge.Type.WATER -> drinkAction(applicationContext, NUDGE_NOTIFICATION_ID)
            Challenge.Type.STEPS -> null
            else -> goLogAction(applicationContext)
        }
        post(applicationContext, NUDGE_NOTIFICATION_ID, "今天的「${c.type.label}」還差你一個", text, quick)
        prefs.edit().putLong(KEY_NUDGE_DAY, today).apply()
    }

    /** 好友把我加進新挑戰時通知一次；第一次執行只記下現有挑戰，不補發舊的。 */
    private suspend fun notifyChallengeInvites(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val today = java.time.LocalDate.now().toEpochDay()
        val myUid = repo.myUid ?: return
        val active = try {
            repo.activeChallengesOnce(today)
        } catch (_: Exception) {
            return
        }
        val firstRun = !prefs.contains(KEY_INVITES)
        val known = prefs.getStringSet(KEY_INVITES, emptySet()).orEmpty()
        val fresh = active.filter { it.id !in known && it.ownerUid != myUid }
        if (!firstRun && fresh.isNotEmpty()) {
            val c = fresh.first()
            val owner = c.members.firstOrNull { it.uid == c.ownerUid }?.name ?: "好友"
            val note = c.note.takeIf { it.isNotBlank() }?.let { "：「$it」" }.orEmpty()
            // 通知上直接回邀請的人一聲加油，點通知照樣打開挑戰。
            val reply = c.ownerUid.takeIf { it.isNotBlank() }?.let {
                sendAction(applicationContext, it, INVITE_NOTIFICATION_ID, FriendInteraction.CHEER, "一起加油 💪")
            }
            post(applicationContext, INVITE_NOTIFICATION_ID, "$owner 邀你一起挑戰", "${c.type.label} ${c.days} 天$note", reply)
        }
        // 只留進行中的，避免越存越多。
        prefs.edit().putStringSet(KEY_INVITES, active.map { it.id }.toSet()).apply()
    }

    /** 晚上 8 點後：好友今天記了、自己還沒，一起記錄的天數快斷了，提醒一次。 */
    private fun notifyDuoAtRisk(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 20) return
        if (prefs.getLong(KEY_DUO_RISK_DAY, -1L) == today) return
        val best = friends.filter { !it.paused && it.loggedOn(today) }
            .map { it to app.fitbite.core.domain.DuoStreak.of(app.fitbite.core.data.DuoDays.get(applicationContext, it.uid), today) }
            .maxByOrNull { it.second } ?: return
        val text = app.fitbite.core.domain.DuoStreak.atRiskLine(best.first.name, best.second) ?: return
        post(applicationContext, DUO_RISK_NOTIFICATION_ID, "一起記錄快接不上了", text, goLogAction(applicationContext))
        prefs.edit().putLong(KEY_DUO_RISK_DAY, today).apply()
    }

    /** 挑戰最後一天：早上 9 點後提醒一次。 */
    private suspend fun notifyChallengeLastDay(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 9) return
        val today = java.time.LocalDate.now().toEpochDay()
        if (prefs.getLong(KEY_LAST_DAY, -1L) == today) return
        val active = try {
            repo.activeChallengesOnce(today)
        } catch (_: Exception) {
            return
        }
        val text = Challenge.lastDayNotice(active, today) ?: return
        post(applicationContext, LAST_DAY_NOTIFICATION_ID, "挑戰最後一天", text)
        prefs.edit().putLong(KEY_LAST_DAY, today).apply()
    }

    /** 某個分組今天全員都記錄了：每組每天通知一次。 */
    private fun notifyGroupAllLogged(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val groups = app.fitbite.core.data.FriendGroupStore.all(applicationContext)
        if (groups.isEmpty()) return
        val notified = prefs.getStringSet(KEY_GROUP_ALL, emptySet()).orEmpty()
            .filter { it.substringAfterLast('@').toLongOrNull()?.let { d -> d >= today - 7 } == true }
            .toSet()
        val allLogged = app.fitbite.core.domain.FriendGroups.allLoggedGroups(friends, groups, today)
        if (allLogged.isNotEmpty()) app.fitbite.core.data.SocialStats.recordGroupAllDay(applicationContext, today)
        val fresh = allLogged
            .filter { "$it@$today" !in notified }
        if (fresh.isEmpty()) return
        val names = fresh.joinToString("、")
        // 通知上直接幫這幾組的人一起加油。
        val members = friends
            .filter { !it.paused && it.uid.isNotBlank() && groups[it.uid] in fresh }
            .map { it.uid }
            .toTypedArray()
        val cheer = if (members.isNotEmpty()) {
            val intent = Intent(applicationContext, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UIDS, members)
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, GROUP_ALL_NOTIFICATION_ID)
                .putExtra(ThankReceiver.EXTRA_TYPE, FriendInteraction.CHEER.name)
            val pending = PendingIntent.getBroadcast(
                applicationContext,
                GROUP_ALL_NOTIFICATION_ID,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            NotificationCompat.Action(0, "幫大家加油 📣", pending)
        } else {
            null
        }
        post(applicationContext, GROUP_ALL_NOTIFICATION_ID, "全員到齊 🎉", "${names}今天全員都記錄了，一起加油的感覺真好", cheer)
        prefs.edit().putStringSet(KEY_GROUP_ALL, notified + fresh.map { "$it@$today" }).apply()
    }

    /** 和某位好友一起記錄到 3、7、14… 天時通知一次。 */
    private fun notifyDuoMilestones(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val notified = prefs.getStringSet(KEY_DUO, emptySet()).orEmpty()
            .filter { it.substringAfterLast('@').toLongOrNull()?.let { d -> d >= today - 7 } == true }
            .toSet()
        val fresh = friends.mapNotNull { f ->
            val n = app.fitbite.core.domain.DuoStreak.of(app.fitbite.core.data.DuoDays.get(applicationContext, f.uid), today)
            if (app.fitbite.core.domain.DuoStreak.isMilestone(n) && "${f.uid}@$today" !in notified) f to n else null
        }
        if (fresh.isEmpty()) return
        val (f, n) = fresh.first()
        val text = if (fresh.size == 1) "你和 ${f.name} 一起記錄 $n 天了！送個擊掌吧" else "你和 ${f.name} 等 ${fresh.size} 位好友都一起記錄到新里程碑了"
        val highFive = if (fresh.size == 1 && f.uid.isNotBlank()) {
            sendAction(applicationContext, f.uid, DUO_NOTIFICATION_ID, FriendInteraction.HIGH_FIVE, "擊掌 ✋")
        } else {
            null
        }
        post(applicationContext, DUO_NOTIFICATION_ID, "一起記錄 $n 天 🤝", text, highFive)
        prefs.edit().putStringSet(KEY_DUO, notified + fresh.map { "${it.first.uid}@$today" }).apply()
    }

    /** 好友今天生日：早上 8 點後通知一次，提醒去說生日快樂。 */
    private fun notifyBirthdays(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 8) return
        val notified = prefs.getStringSet(KEY_BIRTHDAYS, emptySet()).orEmpty()
            .filter { it.substringAfterLast('@').toLongOrNull()?.let { d -> d >= today - 7 } == true }
            .toSet()
        val fresh = friends.filter { app.fitbite.core.domain.Birthday.isToday(it.birthday, today) && "${it.uid}@$today" !in notified }
        if (fresh.isEmpty()) return
        val names = fresh.joinToString("、") { it.name }
        // 只有一位壽星時，通知上直接放「送生日快樂」。
        val wish = fresh.singleOrNull()?.takeIf { it.uid.isNotBlank() }?.let { f ->
            val intent = Intent(applicationContext, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UID, f.uid)
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, BIRTHDAY_NOTIFICATION_ID)
                .putExtra(ThankReceiver.EXTRA_TYPE, FriendInteraction.BIRTHDAY.name)
            val pending = PendingIntent.getBroadcast(
                applicationContext,
                ("bday" + f.uid).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            NotificationCompat.Action(0, "送生日快樂 🎂", pending)
        }
        post(applicationContext, BIRTHDAY_NOTIFICATION_ID, "今天是 $names 的生日 🎂", "去好友分頁說聲生日快樂吧", wish)
        prefs.edit().putStringSet(KEY_BIRTHDAYS, notified + fresh.map { "${it.uid}@$today" }).apply()
    }

    /** 好友空了幾天沒記錄、今天又記錄了：通知一次，提醒歡迎對方回來。第一次執行只記下目前狀態。 */
    private fun notifyWelcomeBack(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val firstRun = !prefs.contains(KEY_LAST_SEEN)
        val seen = prefs.getStringSet(KEY_LAST_SEEN, emptySet()).orEmpty()
            .mapNotNull { e -> e.substringAfterLast('=').toLongOrNull()?.let { e.substringBeforeLast('=') to it } }
            .toMap()
        val back = if (firstRun) {
            emptyList()
        } else {
            friends.filter { f ->
                !f.paused && f.uid.isNotBlank() &&
                    app.fitbite.core.domain.WelcomeBack.gapDays(seen[f.uid], f.lastLoggedDay, today) != null
            }
        }
        val snapshot = seen + friends.mapNotNull { f -> f.lastLoggedDay?.let { f.uid to it } }
        prefs.edit().putStringSet(KEY_LAST_SEEN, snapshot.map { (uid, day) -> "$uid=$day" }.toSet()).apply()
        app.fitbite.core.data.WelcomeBackDays.record(applicationContext, back.map { it.uid }, today)
        val (title, text) = app.fitbite.core.domain.WelcomeBack.notice(back.map { it.name }) ?: return
        val single = back.singleOrNull()?.uid
        val cheer = single?.let {
            sendAction(applicationContext, it, WELCOME_NOTIFICATION_ID, FriendInteraction.CHEER, "歡迎回來 💪")
        }
        post(applicationContext, WELCOME_NOTIFICATION_ID, title, text, cheer, chatUid = single)
    }

    /** 週日晚上：這週的小目標辛苦了（每週一次）。 */
    private suspend fun notifyGoalWeekEnd(repo: FriendsRepository, today: Long, prefs: android.content.SharedPreferences) {
        val week = app.fitbite.core.domain.WeekGoal.weekStart(today)
        if (!app.fitbite.core.domain.WeekGoal.isWeekEndTime(today, java.time.LocalTime.now().hour)) return
        if (prefs.getLong(KEY_GOAL_WEEK_END, -1L) == week) return
        val me = try {
            repo.account.first()
        } catch (_: Exception) {
            return
        } ?: return
        prefs.edit().putLong(KEY_GOAL_WEEK_END, week).apply()
        if (me.paused) return
        val goal = app.fitbite.core.domain.WeekGoal.current(me.weekGoal, me.weekGoalDay, today) ?: return
        val cheerers = try {
            repo.inbox.first()
                .filter { it.type == FriendInteraction.GOAL_CHEER &&
                    java.time.Instant.ofEpochMilli(it.createdAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay() >= week }
                .map { it.fromUid }.toSet().size
        } catch (_: Exception) {
            0
        }
        val (title, text) = app.fitbite.core.domain.WeekGoal.weekEndNotice(goal, cheerers)
        post(applicationContext, GOAL_WEEK_END_NOTIFICATION_ID, title, text)
    }

    /** 我和好友這週都選「早點睡」：晚上 10 點提醒一次，一鍵跟大家說晚安。 */
    private suspend fun notifySleepTogether(repo: FriendsRepository, friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour != 22 || prefs.getLong(KEY_SLEEP_DAY, -1L) == today) return
        if (friends.none { it.weekGoalOn(today) == app.fitbite.core.domain.WeekGoal.SLEEP }) return
        val me = try {
            repo.account.first()
        } catch (_: Exception) {
            return
        } ?: return
        if (me.paused) return
        val mine = app.fitbite.core.domain.WeekGoal.current(me.weekGoal, me.weekGoalDay, today)
        val buddies = app.fitbite.core.domain.WeekGoal.sleepBuddies(mine, friends, today)
        val (title, text) = app.fitbite.core.domain.WeekGoal.sleepNotice(buddies.map { it.name }) ?: return
        prefs.edit().putLong(KEY_SLEEP_DAY, today).apply()
        val action = sendAllAction(applicationContext, buddies.map { it.uid }, SLEEP_NOTIFICATION_ID, FriendInteraction.GOODNIGHT, "說晚安 🌙")
        post(applicationContext, SLEEP_NOTIFICATION_ID, title, text, action, buddies.singleOrNull()?.uid)
    }

    /** 一般節日（聖誕／新年／春節／元宵／端午／中秋／冬至／兒童節／教師節／父親節／母親節／植樹節）早上 9 點起提醒一次，可以一鍵祝所有好友。 */
    private fun notifyHoliday(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val type = FriendInteraction.holidayOn(today) ?: return
        if (friends.isEmpty() || java.time.LocalTime.now().hour !in 9..21) return
        if (prefs.getLong(KEY_HOLIDAY_DAY, -1L) == today) return
        prefs.edit().putLong(KEY_HOLIDAY_DAY, today).apply()
        val title = "${type.label} ${FriendInteraction.holidayEmoji(today) ?: ""}".trim()
        val action = sendAllAction(applicationContext, friends.map { it.uid }, HOLIDAY_NOTIFICATION_ID, type, "祝大家${type.label}")
        post(applicationContext, HOLIDAY_NOTIFICATION_ID, title, "送個祝福給好友吧", action)
    }

    /** 年末（12/26–12/30）晚上提醒一次，一鍵謝謝所有好友今年的陪伴。 */
    /** 我今天完成了每日小任務、也有好友完成時，一天通知一次，可以直接幫對方拍拍手。 */
    private fun notifyQuestsTogether(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (prefs.getLong(KEY_QUESTS_TOGETHER_DAY, -1L) == today) return
        if (today !in app.fitbite.core.data.SocialStats.questCompleteDays(applicationContext)) return
        val done = friends.filter { it.questsDoneOn(today) }
        val text = app.fitbite.core.domain.DailyQuests.togetherNotice(done.map { it.name }) ?: return
        prefs.edit().putLong(KEY_QUESTS_TOGETHER_DAY, today).apply()
        val action = sendAllAction(applicationContext, done.map { it.uid }, QUESTS_TOGETHER_NOTIFICATION_ID, FriendInteraction.QUEST_CLAP, "拍拍手 👏")
        post(applicationContext, QUESTS_TOGETHER_NOTIFICATION_ID, "一起完成小任務 🤝", text, action)
    }

    private fun notifyYearThanks(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val last = prefs.getInt(KEY_YEAR_THANKS_YEAR, -1).takeIf { it >= 0 }
        if (!FriendInteraction.shouldRemindYearThanks(today, java.time.LocalTime.now().hour, friends.size, last)) return
        prefs.edit().putInt(KEY_YEAR_THANKS_YEAR, java.time.LocalDate.ofEpochDay(today).year).apply()
        val type = FriendInteraction.YEAR_THANKS
        val action = sendAllAction(applicationContext, friends.map { it.uid }, YEAR_THANKS_NOTIFICATION_ID, type, "謝謝大家 🙏")
        post(applicationContext, YEAR_THANKS_NOTIFICATION_ID, "今年辛苦了 🙏", "謝謝今年陪你一起好好吃飯的好友吧", action)
    }

    /** 晚上好友說累了或有壓力、今天還沒抱過：提醒一次，可以直接送抱抱。 */
    /** 晚上：好友回答了今日一問、自己還沒回答時提醒一次。 */
    private suspend fun notifyQuestion(repo: FriendsRepository, friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val last = prefs.getLong(KEY_QUESTION_DAY, -1L).takeIf { it >= 0 }
        val answered = friends.count { it.answerOn(today) != null }
        val hour = java.time.LocalTime.now().hour
        if (!app.fitbite.core.domain.DailyQuestion.shouldNotify(hour, today, last, iAnswered = false, friendsAnswered = answered)) return
        val me = try {
            repo.account.first()
        } catch (_: Exception) {
            return
        } ?: return
        if (me.paused) return
        prefs.edit().putLong(KEY_QUESTION_DAY, today).apply()
        if (me.answerOn(today) != null) return
        post(applicationContext, QUESTION_NOTIFICATION_ID, "今日一問", app.fitbite.core.domain.DailyQuestion.notice(answered, today))
    }

    /** 好友今天的回答跟你一樣：每位好友每天最多通知一次。 */
    private suspend fun notifySameAnswer(repo: FriendsRepository, friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (friends.none { it.answerOn(today) != null }) return
        val me = try {
            repo.account.first()
        } catch (_: Exception) {
            return
        } ?: return
        if (me.paused) return
        val mine = me.answerOn(today) ?: return
        val notified = prefs.getStringSet(KEY_SAME_ANSWER, emptySet()).orEmpty()
        val fresh = friends.filter {
            "${it.uid}@$today" !in notified && app.fitbite.core.domain.FriendFeed.sameAnswer(it.answerOn(today), mine)
        }
        if (fresh.isEmpty()) return
        // 只留今天的紀錄，避免越存越多。
        val kept = notified.filter { it.endsWith("@$today") }.toSet()
        prefs.edit().putStringSet(KEY_SAME_ANSWER, kept + fresh.map { "${it.uid}@$today" }).apply()
        val text = app.fitbite.core.domain.DailyQuestion.sameNotice(fresh.map { it.name }, mine) ?: return
        val action = if (fresh.size == 1) {
            sendAction(applicationContext, fresh[0].uid, SAME_ANSWER_NOTIFICATION_ID, FriendInteraction.ANSWER_LIKE, "讚回答 👍")
        } else {
            null
        }
        post(applicationContext, SAME_ANSWER_NOTIFICATION_ID, "心有靈犀", text, action, chatUid = fresh.singleOrNull()?.uid)
    }

    private fun notifyCare(repo: FriendsRepository, friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val last = prefs.getLong(KEY_CARE_DAY, -1L).takeIf { it >= 0 }
        if (!app.fitbite.core.domain.CareHint.shouldNotify(java.time.LocalTime.now().hour, today, last)) return
        val uids = app.fitbite.core.domain.CareHint.uids(friends, today).filterNot { repo.sentToday(it, FriendInteraction.HUG) }
        val targets = friends.filter { it.uid in uids }
        val text = app.fitbite.core.domain.CareHint.notice(targets.map { it.name }) ?: return
        prefs.edit().putLong(KEY_CARE_DAY, today).apply()
        val action = if (targets.size == 1) {
            sendAction(applicationContext, targets[0].uid, CARE_NOTIFICATION_ID, FriendInteraction.HUG, "抱抱 🤗")
        } else {
            sendAllAction(applicationContext, targets.map { it.uid }, CARE_NOTIFICATION_ID, FriendInteraction.HUG, "全部抱抱 🤗")
        }
        post(applicationContext, CARE_NOTIFICATION_ID, "好友需要一點溫暖", text, action)
    }

    /** 晚上提醒續火花：連續互傳 3 天以上、今天還沒傳給對方的好友。前面已經讀過最近的互動和留言。 */
    private fun notifyMutualKeep(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val last = prefs.getLong(KEY_MUTUAL_KEEP_DAY, -1L).takeIf { it >= 0 }
        if (!app.fitbite.core.domain.MutualCare.shouldNotifyKeep(java.time.LocalTime.now().hour, today, last)) return
        val targets = friends.filterNot { it.paused }.mapNotNull { f ->
            val sent = SparkDays.sent(applicationContext, f.uid)
            if (today in sent) return@mapNotNull null
            val streak = app.fitbite.core.domain.MutualCare.streak(sent, SparkDays.got(applicationContext, f.uid), today)
            if (streak >= 3) f to streak else null
        }
        val text = app.fitbite.core.domain.MutualCare.keepNotice(targets.map { it.first.name to it.second }) ?: return
        prefs.edit().putLong(KEY_MUTUAL_KEEP_DAY, today).apply()
        val single = targets.singleOrNull()?.first
        val action = single?.let { sendAction(applicationContext, it.uid, MUTUAL_KEEP_NOTIFICATION_ID, FriendInteraction.CHEER, "加油 💪") }
        post(applicationContext, MUTUAL_KEEP_NOTIFICATION_ID, "續火花", text, action, chatUid = single?.uid)
    }

    /** 火花到 7、14、30 天那天通知一次（每位好友每天最多一次）。 */
    private fun notifyMutualMilestones(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val candidates = friends.filter { today in SparkDays.sent(applicationContext, it.uid) }
        if (candidates.isEmpty()) return
        val notified = prefs.getStringSet(KEY_MUTUAL_MILESTONES, emptySet()).orEmpty().filter { it.endsWith("@$today") }.toSet()
        val fresh = candidates.mapNotNull { f ->
            val got = SparkDays.got(applicationContext, f.uid)
            if (today !in got) return@mapNotNull null
            val streak = app.fitbite.core.domain.MutualCare.streak(SparkDays.sent(applicationContext, f.uid), got, today)
            if (streak in app.fitbite.core.domain.FriendFeed.MUTUAL_MILESTONES && "${f.uid}@$today" !in notified) f to streak else null
        }
        val text = app.fitbite.core.domain.MutualCare.milestoneNotice(fresh.map { it.first.name to it.second }) ?: return
        prefs.edit().putStringSet(KEY_MUTUAL_MILESTONES, notified + fresh.map { "${it.first.uid}@$today" }).apply()
        val single = fresh.singleOrNull()?.first
        val action = single?.let { sendAction(applicationContext, it.uid, MUTUAL_MILESTONE_NOTIFICATION_ID, FriendInteraction.HIGH_FIVE, "擊掌 ✋") }
        post(applicationContext, MUTUAL_MILESTONE_NOTIFICATION_ID, "火花里程碑", text, action, chatUid = single?.uid)
    }

    /** 12/31 晚上的「今年和好友」小回顧（一年一次）。 */
    private fun notifyYearRecap(friendCount: Int, today: Long, prefs: android.content.SharedPreferences) {
        val last = prefs.getInt(KEY_YEAR_RECAP_YEAR, -1).takeIf { it >= 0 }
        if (!app.fitbite.core.domain.YearRecap.shouldShow(today, java.time.LocalTime.now().hour, friendCount, last)) return
        prefs.edit().putInt(KEY_YEAR_RECAP_YEAR, java.time.LocalDate.ofEpochDay(today).year).apply()
        val ctx = applicationContext
        val (title, text) = app.fitbite.core.domain.YearRecap.notice(
            app.fitbite.core.data.SocialStats.interactionsSent(ctx),
            friendCount,
            app.fitbite.core.data.SocialStats.longestFriendship(ctx),
            app.fitbite.core.data.DuoDays.daysBetween(ctx, java.time.LocalDate.ofEpochDay(today).withDayOfYear(1).toEpochDay(), today),
        )
        post(ctx, YEAR_RECAP_NOTIFICATION_ID, title, text)
    }

    /** 週一早上提醒自己選這週的小目標（每週最多一次）。 */
    private suspend fun nudgeWeekGoal(repo: FriendsRepository, friendCount: Int, today: Long, prefs: android.content.SharedPreferences) {
        val hour = java.time.LocalTime.now().hour
        val last = prefs.getLong(KEY_GOAL_NUDGE_WEEK, -1L).takeIf { it >= 0 }
        if (!app.fitbite.core.domain.WeekGoal.shouldNudge(today, hour, hasGoal = false, friendCount, last)) return
        val me = try {
            repo.account.first()
        } catch (_: Exception) {
            return
        } ?: return
        if (me.paused) return
        prefs.edit().putLong(KEY_GOAL_NUDGE_WEEK, today).apply()
        if (app.fitbite.core.domain.WeekGoal.current(me.weekGoal, me.weekGoalDay, today) != null) return
        post(applicationContext, GOAL_NUDGE_NOTIFICATION_ID, "新的一週 🌱", "選個這週的小目標，讓好友幫你加油吧")
    }

    /** 好友今天設了這週的小目標：每位好友每週最多通知一次，提醒幫忙加油。 */
    private fun notifyWeekGoals(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        val week = app.fitbite.core.domain.WeekGoal.weekStart(today)
        val notified = prefs.getStringSet(KEY_WEEK_GOALS, emptySet()).orEmpty()
            .filter { it.substringAfterLast('@').toLongOrNull() == week }
            .toSet()
        val fresh = friends.filter { f ->
            f.uid.isNotBlank() && f.weekGoalDay == today && f.weekGoalOn(today) != null && "${f.uid}@$week" !in notified
        }
        if (fresh.isEmpty()) return
        prefs.edit().putStringSet(KEY_WEEK_GOALS, notified + fresh.map { "${it.uid}@$week" }).apply()
        val first = fresh.first()
        val goal = first.weekGoalOn(today) ?: return
        val title = if (fresh.size == 1) "${first.name} 這週的小目標：${goal.text}" else "${first.name} 等 ${fresh.size} 位好友設了這週的小目標"
        val single = fresh.singleOrNull()?.uid
        val cheer = single?.let {
            sendAction(applicationContext, it, WEEK_GOAL_NOTIFICATION_ID, FriendInteraction.GOAL_CHEER, "小目標加油 🌱")
        }
        post(applicationContext, WEEK_GOAL_NOTIFICATION_ID, title, "幫忙加個油，一起養成好習慣吧", cheer, chatUid = single)
    }

    /** 明天是好友紀念日：前一晚 20 點後通知一次。 */
    private fun notifyAnniversaryEve(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 20) return
        if (prefs.getLong(KEY_ANNIV_EVE, -1L) == today) return
        val title = app.fitbite.core.domain.FriendDays.eveTitle(
            friends.map { it.name to app.fitbite.core.domain.FriendDays.daysTogether(it.friendSinceDay, today + 1) },
        ) ?: return
        // 只有一位時，點通知直接打開跟對方的聊天。
        val single = friends.filter {
            app.fitbite.core.domain.FriendDays.isAnniversary(
                app.fitbite.core.domain.FriendDays.daysTogether(it.friendSinceDay, today + 1),
            )
        }.singleOrNull()?.uid?.takeIf { it.isNotBlank() }
        post(applicationContext, ANNIV_EVE_NOTIFICATION_ID, title, "可以先想想明天要跟對方說什麼", chatUid = single)
        prefs.edit().putLong(KEY_ANNIV_EVE, today).apply()
    }

    /** 好友明天生日：前一晚 20 點後通知一次。 */
    private fun notifyBirthdayEve(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 20) return
        if (prefs.getLong(KEY_BIRTHDAY_EVE, -1L) == today) return
        val tomorrow = friends.filter { app.fitbite.core.domain.Birthday.daysUntil(it.birthday, today) == 1 }
        val names = tomorrow.map { it.name }
        val text = app.fitbite.core.domain.Birthday.eveNotice(names) ?: return
        // 只有一位時，通知上直接「預祝生日」，點通知打開跟對方的聊天。
        val single = tomorrow.singleOrNull()?.takeIf { it.uid.isNotBlank() }
        val early = single?.let {
            sendAction(applicationContext, it.uid, BIRTHDAY_EVE_NOTIFICATION_ID, FriendInteraction.BIRTHDAY_SOON, "預祝生日 🎁")
        }
        post(applicationContext, BIRTHDAY_EVE_NOTIFICATION_ID, "明天有好友生日", text, early, chatUid = single?.uid)
        prefs.edit().putLong(KEY_BIRTHDAY_EVE, today).apply()
    }

    /** 好友紀念日（第 7、30、100… 天或滿週年）：早上 9 點後通知一次。 */
    private fun notifyAnniversaries(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 9) return
        if (prefs.getLong(KEY_ANNIV_DAY, -1L) == today) return
        val title = app.fitbite.core.domain.FriendDays.noticeTitle(
            friends.map { it.name to app.fitbite.core.domain.FriendDays.daysTogether(it.friendSinceDay, today) },
        ) ?: return
        // 只有一位好友是紀念日時，通知上直接放「送紀念日快樂」。
        val only = friends.filter {
            app.fitbite.core.domain.FriendDays.isAnniversary(app.fitbite.core.domain.FriendDays.daysTogether(it.friendSinceDay, today))
        }.singleOrNull()?.takeIf { it.uid.isNotBlank() }
        val wish = only?.let { f ->
            val intent = Intent(applicationContext, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UID, f.uid)
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, ANNIV_NOTIFICATION_ID)
                .putExtra(ThankReceiver.EXTRA_TYPE, FriendInteraction.ANNIVERSARY.name)
            val pending = PendingIntent.getBroadcast(
                applicationContext,
                ("anniv" + f.uid).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            NotificationCompat.Action(0, "送紀念日快樂 🎉", pending)
        }
        post(applicationContext, ANNIV_NOTIFICATION_ID, title, "去好友分頁傳句話給對方吧", wish)
        prefs.edit().putLong(KEY_ANNIV_DAY, today).apply()
    }

    /** 晚上 7 點後，好友還差今天一天就到連續里程碑時提醒一次，讓你可以送個「快到了」。 */
    private fun notifyNearMilestones(friends: List<FriendStatus>, today: Long, prefs: android.content.SharedPreferences) {
        if (java.time.LocalTime.now().hour < 19) return
        if (prefs.getLong(KEY_NEAR_DAY, -1L) == today) return
        val near = friends.mapNotNull { f -> app.fitbite.core.domain.FriendSquad.nearMilestoneOf(f, today)?.let { f to it } }
        if (near.isEmpty()) return
        val nick = app.fitbite.core.data.FriendNicknames.getInstance(applicationContext)
        val (f, days) = near.first()
        val name = nick.display(f.uid, f.name)
        val title = if (near.size == 1) "$name 今天記錄就連續 $days 天了" else "$name 等 ${near.size} 位好友快到連續里程碑"
        // 只有一位時，通知上直接送「快到了」。
        val cheer = if (near.size == 1 && f.uid.isNotBlank()) {
            val intent = Intent(applicationContext, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UID, f.uid)
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, NEAR_NOTIFICATION_ID)
                .putExtra(ThankReceiver.EXTRA_TYPE, FriendInteraction.ALMOST.name)
            val pending = PendingIntent.getBroadcast(
                applicationContext,
                ("almost" + f.uid).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            NotificationCompat.Action(0, "幫對方加油 🔥", pending)
        } else {
            null
        }
        post(applicationContext, NEAR_NOTIFICATION_ID, title, "去好友分頁送個「快到了」幫忙加油吧 🔥", cheer)
        prefs.edit().putLong(KEY_NEAR_DAY, today).apply()
    }

    /** 每週三晚上：提醒有哪些好友 5–60 天沒互動了（只用本機紀錄和最近收件匣）。 */
    private suspend fun notifyMissYou(
        repo: FriendsRepository,
        friends: List<FriendStatus>,
        today: Long,
        prefs: android.content.SharedPreferences,
    ) {
        val last = prefs.getLong(KEY_MISS_DAY, -1L).takeIf { it >= 0 }
        if (!app.fitbite.core.domain.MissYouNudge.shouldSend(today, java.time.LocalTime.now().hour, last)) return
        val received = try {
            repo.recentInbox()
        } catch (_: Exception) {
            return
        }.groupBy({ it.fromUid }, {
            java.time.Instant.ofEpochMilli(it.createdAtMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        })
        val missed = friends.filter { f ->
            !f.paused && app.fitbite.core.domain.InteractionStreak.wantsHello(
                app.fitbite.core.domain.InteractionStreak.lastDay(
                    SparkDays.sent(applicationContext, f.uid),
                    received[f.uid].orEmpty().toSet() + SparkDays.got(applicationContext, f.uid),
                ),
                today,
            )
        }
        prefs.edit().putLong(KEY_MISS_DAY, today).apply()
        val text = app.fitbite.core.domain.MissYouNudge.message(missed.map { it.name }) ?: return
        // 只有一位時，通知上直接「打招呼」。
        val hello = missed.singleOrNull()?.takeIf { it.uid.isNotBlank() }?.let { f ->
            val intent = Intent(applicationContext, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UID, f.uid)
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, MISS_NOTIFICATION_ID)
                .putExtra(ThankReceiver.EXTRA_TYPE, FriendInteraction.HELLO.name)
            val pending = PendingIntent.getBroadcast(
                applicationContext,
                ("hello" + f.uid).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            NotificationCompat.Action(0, "打招呼 👋", pending)
        }
        post(applicationContext, MISS_NOTIFICATION_ID, "好久不見的好友", text, hello)
    }

    /** 有人想加我好友、或對方接受了我的邀請時通知（第一次執行只記錄）。 */
    private suspend fun notifyFriendRequests(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val all = try {
            repo.friendshipsOnce()
        } catch (_: Exception) {
            return
        }
        val firstRun = !prefs.contains(KEY_REQUESTS)
        val known = prefs.getStringSet(KEY_REQUESTS, emptySet()).orEmpty()
        val keys = all.map { "${it.id}:${if (it.accepted) "ok" else "wait"}" }.toSet()
        if (!firstRun) {
            val nick = app.fitbite.core.data.FriendNicknames.getInstance(applicationContext)
            val asking = all.filter { !it.accepted && it.incoming && "${it.id}:wait" !in known }
            val accepted = all.filter { it.accepted && !it.incoming && "${it.id}:ok" !in known && "${it.id}:wait" in known }
            when {
                asking.size == 1 -> {
                    // 只有一個邀請時，通知上直接放「接受」按鈕。
                    val intent = Intent(applicationContext, AcceptReceiver::class.java)
                        .putExtra(AcceptReceiver.EXTRA_FRIENDSHIP_ID, asking[0].id)
                        .putExtra(AcceptReceiver.EXTRA_NOTIFICATION_ID, REQUEST_NOTIFICATION_ID)
                    val pending = PendingIntent.getBroadcast(
                        applicationContext,
                        asking[0].id.hashCode(),
                        intent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    )
                    post(
                        applicationContext,
                        REQUEST_NOTIFICATION_ID,
                        "${asking[0].otherName} 想加你好友",
                        "按「接受」就成為好友，一起記錄吧",
                        NotificationCompat.Action(0, "接受", pending),
                    )
                }
                asking.size > 1 -> post(applicationContext, REQUEST_NOTIFICATION_ID, "${asking.size} 個好友邀請", "打開 FitBite 看看是誰")
                accepted.isNotEmpty() -> {
                    val name = app.fitbite.core.domain.FriendNickname.display(accepted[0].otherName, nick.get(accepted[0].otherUid))
                    val text = if (accepted.size == 1) "$name 接受了你的好友邀請" else "$name 等 ${accepted.size} 位接受了你的好友邀請"
                    // 只有一位時，通知上直接打招呼，點通知打開跟對方的聊天。
                    val single = accepted.singleOrNull()?.otherUid?.takeIf { it.isNotBlank() }
                    val hello = single?.let {
                        sendAction(applicationContext, it, REQUEST_NOTIFICATION_ID, FriendInteraction.HELLO, "打招呼 👋")
                    }
                    post(applicationContext, REQUEST_NOTIFICATION_ID, "多了新朋友 🎉", text, hello, chatUid = single)
                }
            }
        }
        prefs.edit().putStringSet(KEY_REQUESTS, keys).apply()
    }

    /** 挑戰裡今天全員都完成時通知一次（每個挑戰每天最多一次）。 */
    private suspend fun notifyTeamDoneToday(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val today = java.time.LocalDate.now().toEpochDay()
        val active = try {
            repo.activeChallengesOnce(today)
        } catch (_: Exception) {
            return
        }
        val notified = prefs.getStringSet(KEY_TEAM_DONE, emptySet()).orEmpty()
            .filter { it.substringAfterLast('@').toLongOrNull() == today }
            .toSet()
        // 記下最長的全員連續到齊天數（徽章「默契小隊」用）。
        active.filter { it.members.size >= 2 }.maxOfOrNull { it.allDoneStreak(today) }
            ?.let { app.fitbite.core.data.SocialStats.recordTeamStreak(applicationContext, it) }
        if (active.any { it.members.size >= 2 && it.everyoneDone(today) }) {
            app.fitbite.core.data.SocialStats.recordTeamDoneDay(applicationContext, today)
        }
        val fresh = active.filter { it.members.size >= 2 && it.everyoneDone(today) }
            .map { it to "${it.id}@$today" }
            .filter { it.second !in notified }
        if (fresh.isEmpty()) return
        val text = fresh.joinToString("、") { (c, _) -> c.teamDoneFragment(today) } +
            " 今天全員都完成了！"
        val myUid = repo.myUid
        val mates = fresh.flatMap { (c, _) -> c.members.map { it.uid } }.filter { it != myUid }
        val highFive = sendAllAction(applicationContext, mates, TEAM_DONE_NOTIFICATION_ID, FriendInteraction.HIGH_FIVE, "跟大家擊掌 ✋")
        post(applicationContext, TEAM_DONE_NOTIFICATION_ID, "大家一起做到了 🙌", text, highFive)
        prefs.edit().putStringSet(KEY_TEAM_DONE, notified + fresh.map { it.second }).apply()
    }

    /** 好友今天達成連續記錄里程碑時通知一次，提醒去擊掌。 */
    private suspend fun notifyFriendMilestones(repo: FriendsRepository, prefs: android.content.SharedPreferences) {
        val today = java.time.LocalDate.now().toEpochDay()
        val nick = app.fitbite.core.data.FriendNicknames.getInstance(applicationContext)
        val allFriends = try {
            repo.friendStatusesOnce().map { it.copy(name = nick.display(it.uid, it.name)) }
        } catch (_: Exception) {
            return
        }
        app.fitbite.core.data.SocialStats.recordFriendCount(applicationContext, allFriends.size)
        app.fitbite.core.data.SocialStats.recordFriendshipDays(
            applicationContext,
            app.fitbite.core.domain.FriendDays.longest(allFriends.map { it.friendSinceDay }, today),
        )
        // 靜音的好友不跳生日、里程碑等通知。
        val muted = app.fitbite.core.data.MutedFriends.get(applicationContext)
        val friends = allFriends.filter { it.uid !in muted }
        notifyBirthdays(friends, today, prefs)
        notifyBirthdayEve(friends, today, prefs)
        notifyAnniversaryEve(friends, today, prefs)
        notifyAnniversaries(friends, today, prefs)
        notifyGroupAllLogged(friends, today, prefs)
        notifyNearMilestones(friends, today, prefs)
        notifyMissYou(repo, friends, today, prefs)
        notifyWelcomeBack(friends, today, prefs)
        notifyWeekGoals(friends, today, prefs)
        nudgeWeekGoal(repo, friends.size, today, prefs)
        notifyHoliday(friends, today, prefs)
        notifyYearThanks(friends, today, prefs)
        notifyQuestsTogether(friends, today, prefs)
        notifyYearRecap(allFriends.size, today, prefs)
        notifyCare(repo, friends, today, prefs)
        notifyMutualKeep(friends, today, prefs)
        notifyMutualMilestones(friends, today, prefs)
        notifyQuestion(repo, friends, today, prefs)
        notifySameAnswer(repo, friends, today, prefs)
        notifySleepTogether(repo, friends, today, prefs)
        notifyGoalWeekEnd(repo, today, prefs)
        val iLogged = try {
            today in app.fitbite.core.data.DiaryRepository.getInstance(applicationContext).loggedDays(today).first()
        } catch (_: Exception) {
            false
        }
        if (iLogged) {
            val together = friends.filter { it.loggedOn(today) }
            together.forEach { app.fitbite.core.data.DuoDays.record(applicationContext, it.uid, today) }
            notifyDuoMilestones(together, today, prefs)
        } else {
            notifyDuoAtRisk(friends, today, prefs)
        }
        val notified = prefs.getStringSet(KEY_MILESTONES, emptySet()).orEmpty()
            .filter { it.substringAfterLast('@').toLongOrNull()?.let { d -> d >= today - 7 } == true }
            .toSet()
        val fresh = friends.mapNotNull { f ->
            FriendSquad.milestoneOf(f, today)?.let { days -> Triple(f, days, "${f.uid}@$today") }
        }.filter { it.third !in notified }
        if (fresh.isEmpty()) return
        val text = fresh.joinToString("、") { (f, days, _) -> "${f.name} 連續記錄 $days 天" } + "！去好友分頁跟他們擊掌吧"
        val single = fresh.singleOrNull()?.first?.takeIf { it.uid.isNotBlank() }
        val highFive = single?.let {
            sendAction(applicationContext, it.uid, MILESTONE_NOTIFICATION_ID, FriendInteraction.HIGH_FIVE, "擊掌 ✋")
        }
        post(applicationContext, MILESTONE_NOTIFICATION_ID, "好友達成里程碑 🎉", text, highFive)
        prefs.edit().putStringSet(KEY_MILESTONES, notified + fresh.map { it.third }).apply()
    }

    companion object {
        private const val KEY_INVITES = "challenge_invites"
        private const val INVITE_NOTIFICATION_ID = 4105
        private const val KEY_TEAM_DONE = "team_done"
        private const val TEAM_DONE_NOTIFICATION_ID = 4104
        private const val KEY_MILESTONES = "friend_milestones"
        private const val MILESTONE_NOTIFICATION_ID = 4103
        private const val KEY_CHALLENGES = "finished_challenges"
        private const val CHALLENGE_NOTIFICATION_ID = 4102
        private const val WORK_NAME = "friend-inbox"
        private const val CHANNEL_ID = "friends"
        private const val PREFS = "friends_notify"
        private const val KEY_LAST = "last_notified"
        private const val KEY_LAST_MSG = "last_message"
        private const val MESSAGE_NOTIFICATION_ID = 4101
        private const val REQUEST_NOTIFICATION_ID = 4106
        private const val DUO_NOTIFICATION_ID = 4107
        private const val KEY_DUO = "duo_milestones"
        private const val NUDGE_NOTIFICATION_ID = 4110
        private const val NEAR_NOTIFICATION_ID = 4111
        private const val MISS_NOTIFICATION_ID = 4112
        private const val ANNIV_NOTIFICATION_ID = 4113
        private const val LAST_DAY_NOTIFICATION_ID = 4114
        private const val DUO_RISK_NOTIFICATION_ID = 4115
        private const val GROUP_ALL_NOTIFICATION_ID = 4116
        private const val BIRTHDAY_EVE_NOTIFICATION_ID = 4117
        private const val KEY_BIRTHDAY_EVE = "birthday_eve_day"
        private const val ANNIV_EVE_NOTIFICATION_ID = 4118
        private const val WELCOME_NOTIFICATION_ID = 4119
        private const val WEEK_GOAL_NOTIFICATION_ID = 4120
        private const val GOAL_NUDGE_NOTIFICATION_ID = 4121
        private const val HOLIDAY_NOTIFICATION_ID = 4122
        private const val YEAR_THANKS_NOTIFICATION_ID = 4125
        private const val YEAR_RECAP_NOTIFICATION_ID = 4126
        private const val CARE_NOTIFICATION_ID = 4127
        private const val KEY_CARE_DAY = "care_notify_day"
        private const val KEY_QUESTION_DAY = "question_notify_day"
        private const val QUESTION_NOTIFICATION_ID = 4128
        private const val KEY_SAME_ANSWER = "same_answer_notified"
        private const val SAME_ANSWER_NOTIFICATION_ID = 4129
        private const val MUTUAL_KEEP_NOTIFICATION_ID = 4130
        private const val KEY_MUTUAL_KEEP_DAY = "mutual_keep_day"
        private const val MUTUAL_MILESTONE_NOTIFICATION_ID = 4131
        private const val QUESTS_TOGETHER_NOTIFICATION_ID = 4132
        private const val KEY_QUESTS_TOGETHER_DAY = "quests_together_notify_day"
        private const val KEY_MUTUAL_MILESTONES = "mutual_milestones"
        private const val KEY_YEAR_RECAP_YEAR = "year_recap_year"
        private const val KEY_YEAR_THANKS_YEAR = "year_thanks_year"
        private const val SLEEP_NOTIFICATION_ID = 4123
        private const val GOAL_WEEK_END_NOTIFICATION_ID = 4124
        private const val KEY_ANNIV_EVE = "anniversary_eve_day"
        private const val KEY_GROUP_ALL = "group_all_logged"
        private const val KEY_DUO_RISK_DAY = "duo_risk_day"
        private const val KEY_LAST_DAY = "challenge_last_day"
        private const val KEY_ANNIV_DAY = "anniversary_day"
        private const val KEY_MISS_DAY = "miss_you_day"
        private const val KEY_NEAR_DAY = "near_milestone_day"
        private const val KEY_LAST_SEEN = "friend_last_logged_seen"
        private const val KEY_WEEK_GOALS = "week_goals_notified"
        private const val KEY_GOAL_NUDGE_WEEK = "week_goal_nudge_week"
        private const val KEY_HOLIDAY_DAY = "holiday_notified_day"
        private const val KEY_SLEEP_DAY = "sleep_together_day"
        private const val KEY_GOAL_WEEK_END = "goal_week_end_week"
        private const val KEY_NUDGE_DAY = "challenge_nudge_day"
        private const val MORNING_NOTIFICATION_ID = 4109
        private const val KEY_MORNING = "morning_calls"
        private const val BIRTHDAY_NOTIFICATION_ID = 4108
        private const val KEY_BIRTHDAYS = "birthdays"
        private const val KEY_REQUESTS = "friend_requests"
        private const val NOTIFICATION_ID = 4100
        private const val WORK_NOW = "friend_inbox_now"
        private const val KEY_NOW = "now"
        private const val MESSAGE_CHANNEL_ID = "friend_messages"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<FriendInboxWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        /** 即時通知來了，馬上檢查。前一次還在跑就接在後面，才不會漏掉剛到的。 */
        fun checkNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<FriendInboxWorker>()
                .setInputData(workDataOf(KEY_NOW to true))
                // Android 11 以前的加急工作要掛常駐通知，不值得；一般工作通常也會馬上跑。
                .apply { if (Build.VERSION.SDK_INT >= 31) setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST) }
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(WORK_NOW, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun notifyMessages(context: Context, messages: List<IncomingMessage>) {
            val last = messages.last()
            val name = last.fromName
            val senders = messages.map { it.fromName }.distinct()
            // 同一個群組裡好幾個人說話，也算同一段對話。
            val oneChat = messages.all { it.fromUid == last.fromUid }
            val title = when {
                senders.size == 1 -> "$name 留言給你"
                oneChat -> "群組有 ${messages.size} 則新留言"
                else -> "${senders.size} 位好友留言給你"
            }
            val text = if (messages.size == 1) {
                app.fitbite.core.domain.ChatSticker.preview(last.message.text)
            } else {
                messages.takeLast(3).joinToString("\n") { "${it.fromName}：${app.fitbite.core.domain.ChatSticker.preview(it.message.text)}" }
            }
            // 只有一段對話有新留言時，通知上可以直接回覆。
            val reply = if (oneChat && last.fromUid.isNotBlank()) {
                val intent = Intent(context, ReplyReceiver::class.java)
                    .putExtra(ReplyReceiver.EXTRA_UID, last.fromUid)
                    .putExtra(ReplyReceiver.EXTRA_NOTIFICATION_ID, MESSAGE_NOTIFICATION_ID)
                // RemoteInput 需要可變的 PendingIntent；intent 指定了元件，不會被別的 App 攔截。
                val pending = PendingIntent.getBroadcast(
                    context,
                    last.fromUid.hashCode() + 1,
                    intent,
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                val input = androidx.core.app.RemoteInput.Builder(ReplyReceiver.KEY_TEXT).setLabel("回覆 $name").build()
                NotificationCompat.Action.Builder(0, "回覆", pending).addRemoteInput(input).setAllowGeneratedReplies(true).build()
            } else {
                null
            }
            post(context, MESSAGE_NOTIFICATION_ID, title, text, reply, chatUid = last.fromUid.takeIf { oneChat })
        }

        private fun notify(context: Context, items: List<InboxItem>) {
            val latest = items.maxBy { it.createdAtMillis }
            val title = if (items.size == 1) latest.fromName else "${items.size} 則好友互動"
            val text = if (items.size == 1) latest.text.removePrefix(latest.fromName).trim() else items.joinToString("、") { "${it.fromName}${it.type.label}" }
            // 只有一則、而且不是對方的回謝時，通知上直接放「回謝」按鈕。
            // 收到節日祝福、晚安、擊掌、打招呼時，按鈕改成回送同一種。
            val mirror = FriendInteraction.mirrorLabel(latest.type)
            val thank = if (items.size == 1 && latest.type != FriendInteraction.THANKS && latest.fromUid.isNotBlank()) {
                val intent = Intent(context, ThankReceiver::class.java)
                    .putExtra(ThankReceiver.EXTRA_UID, latest.fromUid)
                    .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, NOTIFICATION_ID)
                if (mirror != null) intent.putExtra(ThankReceiver.EXTRA_TYPE, latest.type.name)
                val pending = PendingIntent.getBroadcast(
                    context,
                    latest.fromUid.hashCode(),
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                NotificationCompat.Action(0, mirror ?: "回謝", pending)
            } else {
                null
            }
            // 只有一位好友送的時候，點通知直接打開跟對方的聊天，方便回句話。
            val single = items.map { it.fromUid }.distinct().singleOrNull()?.takeIf { it.isNotBlank() }
            // 被戳一下提醒記錄時，多一個「去記錄」直接打開記錄頁。
            val goLog = if (items.size == 1 && latest.type == FriendInteraction.POKE) {
                goLogAction(context)
            } else if (items.size == 1 && latest.type == FriendInteraction.WATER) {
                // 被提醒喝水時，多一個「喝了一杯」直接記一杯水。
                drinkAction(context, NOTIFICATION_ID)
            } else if (items.size == 1 && latest.type == FriendInteraction.ASK_ANSWER) {
                // 被問問今日一問時，多一個「去回答」直接打開好友分頁。
                goAnswerAction(context)
            } else {
                null
            }
            post(context, NOTIFICATION_ID, title, text, thank, chatUid = single, action2 = goLog)
        }

        /** 通知上的「去記錄」：打開記錄頁。 */
        private fun goLogAction(context: Context): NotificationCompat.Action? =
            context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?.putExtra("app.fitbite.OPEN_TAB", "diary")
                ?.let { PendingIntent.getActivity(context, 43, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
                ?.let { NotificationCompat.Action(0, "去記錄", it) }

        /** 通知上的「去回答」：打開好友分頁的今日一問。 */
        private fun goAnswerAction(context: Context): NotificationCompat.Action? =
            context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?.putExtra("app.fitbite.OPEN_TAB", "friends")
                ?.let { PendingIntent.getActivity(context, 47, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
                ?.let { NotificationCompat.Action(0, "去回答 💭", it) }

        /** 通知上的「喝了一杯」：直接記一杯水並收起這則通知。 */
        /** 通知上直接送某種互動給一位好友。 */
        private fun sendAction(
            context: Context,
            uid: String,
            notificationId: Int,
            type: FriendInteraction,
            label: String,
        ): NotificationCompat.Action {
            val intent = Intent(context, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UID, uid)
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                .putExtra(ThankReceiver.EXTRA_TYPE, type.name)
            val pending = PendingIntent.getBroadcast(
                context,
                (type.name + uid + notificationId).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Action(0, label, pending)
        }

        /** 通知上一次送某種互動給多位好友；沒有人就不給按鈕。 */
        private fun sendAllAction(
            context: Context,
            uids: List<String>,
            notificationId: Int,
            type: FriendInteraction,
            label: String,
        ): NotificationCompat.Action? {
            val targets = uids.filter { it.isNotBlank() }.distinct()
            if (targets.isEmpty()) return null
            val intent = Intent(context, ThankReceiver::class.java)
                .putExtra(ThankReceiver.EXTRA_UIDS, targets.toTypedArray())
                .putExtra(ThankReceiver.EXTRA_NOTIFICATION_ID, notificationId)
                .putExtra(ThankReceiver.EXTRA_TYPE, type.name)
            val pending = PendingIntent.getBroadcast(
                context,
                (type.name + "all" + notificationId).hashCode(),
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Action(0, label, pending)
        }

        private fun drinkAction(context: Context, notificationId: Int): NotificationCompat.Action {
            val drink = Intent(context, DrinkReceiver::class.java)
                .putExtra(DrinkReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            val pending = PendingIntent.getBroadcast(
                context,
                44 + notificationId,
                drink,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            return NotificationCompat.Action(0, "喝了一杯 💧", pending)
        }

        private fun post(
            context: Context,
            id: Int,
            title: String,
            text: String,
            action: NotificationCompat.Action? = null,
            chatUid: String? = null,
            action2: NotificationCompat.Action? = null,
        ) {
            // 使用者在「好友通知」裡關掉的類型就不發。
            if (!FriendNotifyPrefs.allows(context, id)) return
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            // 留言像聊天軟體一樣從上面跳出來，其他安靜一點。
            val channel = if (id == MESSAGE_NOTIFICATION_ID) MESSAGE_CHANNEL_ID else CHANNEL_ID
            manager.createNotificationChannel(
                NotificationChannel(MESSAGE_CHANNEL_ID, "好友訊息", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "朋友或群組傳訊息時通知你"
                },
            )
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "好友互動", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "朋友加油、提醒喝水時通知你"
                },
            )
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
                ?.putExtra("app.fitbite.OPEN_TAB", "friends")
                ?.apply { if (!chatUid.isNullOrBlank()) putExtra(PendingChat.EXTRA_UID, chatUid) }
            // 留言通知用不同的 requestCode，才不會和其他通知共用同一個 PendingIntent 而弄丟要開的聊天。
            val requestCode = if (chatUid.isNullOrBlank()) 41 else id
            val content = launch?.let {
                PendingIntent.getActivity(context, requestCode, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val notification = NotificationCompat.Builder(context, channel)
                .setSmallIcon(R.drawable.ic_stat_friends)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(content)
                .setAutoCancel(true)
                // 安靜時段照樣收得到，只是不出聲、不震動。
                .setSilent(app.fitbite.core.data.NotificationRules.getInstance(context).isQuietNow())
                .apply { action?.let { addAction(it) } }
                .apply { action2?.let { addAction(it) } }
                .build()
            NotificationManagerCompat.from(context).notify(id, notification)
        }
    }
}

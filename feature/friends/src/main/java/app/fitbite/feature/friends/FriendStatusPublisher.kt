package app.fitbite.feature.friends

import app.fitbite.core.model.DayClock
import android.content.Context
import app.fitbite.core.data.BadgeProgress
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.Challenge
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.PetGrowth
import app.fitbite.core.domain.Streak
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 登入後，紀錄或喝水有變動就把「好友看得到的狀態」同步上去。 */
object FriendStatusPublisher {

    @OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
    fun start(context: Context, scope: CoroutineScope) {
        val repo = FriendsRepository.getInstance(context)
        if (!repo.available) return
        val diary = DiaryRepository.getInstance(context)
        val water = WaterRepository.getInstance(context)
        val mascot = MascotRepository.getInstance(context)
        val profile = ProfileRepository.getInstance(context)
        // 登入就排背景檢查好友互動，登出就取消。
        scope.launch {
            repo.user.map { it != null }.distinctUntilChanged().collect { signedIn ->
                if (signedIn) {
                    FriendInboxWorker.schedule(context)
                    repo.refreshPushToken()
                } else {
                    FriendInboxWorker.cancel(context)
                }
            }
        }
        scope.launch {
            repo.user.flatMapLatest { u ->
                if (u == null) flowOf(null) else combine(
                    diary.loggedDays(0),
                    water.changes,
                    mascot.preference,
                    // 新的挑戰加入時也要同步一次自己的進度。
                    repo.challenges.map { list -> list.map { it.id }.toSet() }.distinctUntilChanged(),
                    repo.account.map { it?.paused == true }.distinctUntilChanged(),
                ) { days, _, pref, _, paused -> Triple(days, pref.mascot, paused) }
            }
                .debounce(1500)
                .collect { data ->
                    val (days, pet, paused) = data ?: return@collect
                    val today = DayClock.today().toEpochDay()
                    val weight = profile.profile.first()?.weightKg ?: 60.0
                    val waterDone = water.mlFor(today).first() >= Hydration.goalMl(weight)
                    val mealTypes = diary.entriesFor(today).first().map { it.mealType }
                    val threeMeals = Challenge.threeMealsLogged(mealTypes)
                    val breakfast = Challenge.breakfastLogged(mealTypes)
                    val status = if (paused) mapOf("mascot" to pet.name) else buildMap<String, Any?> {
                        put("mascot", pet.name)
                        put("petLevel", PetGrowth.of(days.size).level)
                        put("streak", Streak.current(days, today))
                        put("lastLoggedDay", days.maxOrNull())
                        if (waterDone) put("waterDoneDay", today)
                        BadgeProgress.latestForFriends(context, today)?.let { (title, day) ->
                            put("badge", title)
                            put("badgeDay", day)
                        }
                    }
                    try {
                        // 舊版暫停時沒清掉的欄位，在這裡補清。
                        if (paused) repo.hideLeftovers()
                        repo.publish(status)
                        // 暫停分享時，挑戰也不打勾。
                        if (!paused) repo.syncChallengeProgress(days, waterDone, threeMeals, breakfast)
                    } catch (_: Exception) {
                        // 離線或權限問題：下次變動再同步。
                    }
                }
        }
    }
}

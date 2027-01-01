package app.fitbite

import android.app.Application
import app.fitbite.core.data.BackupManager
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.FastingStore
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ReminderRepository
import app.fitbite.core.data.RoutineStore
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.NotificationPolicy
import app.fitbite.feature.friends.FriendStatusPublisher
import app.fitbite.feature.friends.FriendsWidget
import app.fitbite.feature.health.HealthWriter
import app.fitbite.feature.reminder.FastingReminders
import app.fitbite.feature.reminder.MealReminders
import app.fitbite.feature.reminder.PetEventWorker
import app.fitbite.feature.reminder.WaterReminderWorker
import app.fitbite.feature.reminder.BadgeUnlockWorker
import app.fitbite.feature.reminder.WeeklyRecapWorker
import app.fitbite.feature.reminder.WeightReminderWorker
import app.fitbite.feature.widget.TodayWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class FitBiteApplication : Application() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @OptIn(FlowPreview::class)
    override fun onCreate() {
        super.onCreate()
        // 必須在任何資料庫或設定被打開之前。
        BackupManager.applyPendingRestore(this)
        // 換日時間與旅行期間要在算「今天」之前載入。
        RoutineStore.getInstance(this)
        val appearance = AppearanceRepository.getInstance(this)
        val theme = combine(appearance.brandStyle, appearance.themeMode) { style, mode -> style to mode }.distinctUntilChanged()
        // 換主題時，好友小工具也換色。
        scope.launch {
            theme.drop(1).debounce(500).collect {
                try {
                    FriendsWidget.refreshAll(this@FitBiteApplication)
                } catch (_: Exception) {
                    // 小工具更新失敗不影響 App。
                }
            }
        }
        // 紀錄、個人資料、夥伴或主題變動時，讓桌面小工具跟著更新。
        scope.launch {
            combine(
                DiaryRepository.getInstance(this@FitBiteApplication).changes,
                ProfileRepository.getInstance(this@FitBiteApplication).profile,
                MascotRepository.getInstance(this@FitBiteApplication).preference,
                WaterRepository.getInstance(this@FitBiteApplication).changes,
                appearance.widgetPrivacy,
            ) { _, _, _, _, _ -> }
                .combine(theme) { _, _ -> }
                .combine(OutfitStore.getInstance(this@FitBiteApplication).outfit) { _, _ -> }
                .drop(1)
                .debounce(500)
                .collect {
                    try {
                        TodayWidget.refresh(this@FitBiteApplication)
                    } catch (_: Exception) {
                        // 小工具更新失敗不影響 App。
                    }
                }
        }
        // 喝水提醒開關。
        scope.launch {
            ReminderRepository.getInstance(this@FitBiteApplication).waterEnabled
                .distinctUntilChanged()
                .collect { on ->
                    if (on) WaterReminderWorker.schedule(this@FitBiteApplication)
                    else WaterReminderWorker.cancel(this@FitBiteApplication)
                }
        }
        // 一週回顧開關。
        scope.launch {
            ReminderRepository.getInstance(this@FitBiteApplication).weeklyEnabled
                .distinctUntilChanged()
                .collect { on ->
                    if (on) WeeklyRecapWorker.schedule(this@FitBiteApplication)
                    else WeeklyRecapWorker.cancel(this@FitBiteApplication)
                }
        }
        // 量體重提醒。
        scope.launch {
            NotificationRules.getInstance(this@FitBiteApplication).state
                .map { it.weight != NotificationPolicy.WeightReminder.OFF }
                .distinctUntilChanged()
                .collect { on ->
                    if (on) WeightReminderWorker.schedule(this@FitBiteApplication)
                    else WeightReminderWorker.cancel(this@FitBiteApplication)
                }
        }
        // 新解鎖的成就徽章通知。
        BadgeUnlockWorker.schedule(this)
        // 官方活動開始的通知。
        PetEventWorker.schedule(this)
        // 登入好友功能後，同步好友看得到的狀態（未開通時什麼都不做）。
        FriendStatusPublisher.start(this, scope)
        // 使用者開啟「寫回 Health Connect」時，把飲食與喝水同步過去。
        HealthWriter.start(this, scope)
        // 斷食時間、提醒開關或個人資料改變：重新排下一則，關掉就取消。
        scope.launch {
            combine(
                FastingStore.getInstance(this@FitBiteApplication).state.map { Triple(it.plan, it.remind, it.answers?.conditions) },
                ProfileRepository.getInstance(this@FitBiteApplication).profile,
                ::Pair,
            ).distinctUntilChanged().collect { FastingReminders.sync(this@FitBiteApplication) }
        }
        // 用餐提醒開關或時間改變：打開就（重新）排下一次，關掉就取消。
        scope.launch {
            val reminders = ReminderRepository.getInstance(this@FitBiteApplication)
            combine(reminders.enabled, reminders.times) { on, times -> on to times }
                .distinctUntilChanged()
                .collect { (on, _) ->
                    if (on) MealReminders.scheduleNext(this@FitBiteApplication)
                    else MealReminders.cancel(this@FitBiteApplication)
                }
        }
    }
}

package app.fitbite.feature.widget

import app.fitbite.core.model.DayClock
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.glance.ImageProvider
import androidx.glance.color.ColorProvider
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.mascot.dressFrame
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.Hydration
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.domain.DailyQuests
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.model.MealType
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.domain.Streak
import app.fitbite.core.mascot.mascotFrames
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.time.Year

/** 開啟 App 的指定分頁（MainActivity 讀這個 extra）。 */
internal object WidgetActions {
    const val EXTRA_OPEN_TAB = "app.fitbite.OPEN_TAB"

    fun openIntent(context: Context, tab: String? = null): Intent {
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(context.packageName)
        return launch.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            if (tab != null) putExtra(EXTRA_OPEN_TAB, tab)
        }
    }
}

/** 三種小工具共用的今日資料。 */
internal data class WidgetData(
    val hasProfile: Boolean,
    val consumed: DiaryMath.Totals,
    val targetKcal: Int,
    val targetProtein: Int,
    val targetCarb: Int,
    val targetFat: Int,
    val mascot: Mascot,
    val action: MascotAction,
    val message: String,
    val streakDays: Int,
    val waterMl: Int = 0,
    val waterGoalMl: Int = Hydration.goalMl(60.0),
    /** 每日小任務（小工具不含好友任務）。 */
    val quests: List<DailyQuests.Quest> = emptyList(),
    /** 隱私模式：桌面上不顯示熱量與營養素數字。 */
    val privacy: Boolean = false,
    val mealsLogged: Int = 0,
    val dressed: Bitmap? = null,
) {
    val kcalLabel: String
        get() = when {
            !hasProfile -> "先完成設定"
            privacy -> "今天記了"
            remaining >= 0 -> "還可以吃"
            else -> "已超過"
        }
    val kcalNumber: String
        get() = when {
            !hasProfile -> "—"
            privacy -> "$mealsLogged 餐"
            else -> "%,d".format(kotlin.math.abs(remaining))
        }
    val kcalProgress: Float
        get() = if (targetKcal <= 0) 0f else (consumed.kcal.toFloat() / targetKcal).coerceIn(0f, 1f)

    /** 動作畫格挑中間那張，姿勢通常最明顯。 */
    val frame: Int get() = mascotFrames(mascot, action).let { it[it.size / 2].resId }

    /** 有裝扮時用畫好的點陣圖，沒有就直接用內建圖片。 */
    fun mascotImage(): ImageProvider = dressed?.let { ImageProvider(it) } ?: ImageProvider(frame)
    val remaining: Int get() = targetKcal - consumed.kcal
}

internal suspend fun loadWidgetData(context: Context): WidgetData {
    val now = LocalDateTime.now()
    val today = DayClock.dayOf(now).toEpochDay()
    val settings = ProfileRepository.getInstance(context).profile.first()
    val pref = MascotRepository.getInstance(context).preference.first()
    val diary = DiaryRepository.getInstance(context)
    val entries = diary.entriesFor(today).first()
    val totals = DiaryMath.totals(entries)
    val streak = Streak.current(diary.loggedDays(today - 400).first(), today)
    val target = settings?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)) }
    val water = WaterRepository.getInstance(context).mlFor(today).first()
    val waterGoal = Hydration.goalMl(settings?.weightKg ?: 60.0)
    val mood = MascotMood.pick(DayClock.routineHour(now.hour), totals.kcal, target?.kcal ?: 0)
    val data = WidgetData(
        hasProfile = settings != null,
        consumed = totals,
        targetKcal = target?.kcal ?: 0,
        targetProtein = target?.proteinG ?: 0,
        targetCarb = target?.carbG ?: 0,
        targetFat = target?.fatG ?: 0,
        mascot = pref.mascot,
        action = mood.action,
        message = mood.message,
        streakDays = streak,
        waterMl = water,
        waterGoalMl = waterGoal,
        privacy = AppearanceRepository.getInstance(context).widgetPrivacy.first(),
        mealsLogged = entries.map { it.mealType }.distinct().size,
        quests = DailyQuests.of(
            loggedBreakfast = entries.any { it.mealType == MealType.BREAKFAST },
            loggedMeals = entries.map { it.mealType }.distinct().size,
            waterDone = water >= waterGoal,
            sentFriendInteraction = false,
            hasFriends = false,
        ),
    )
    val outfit = OutfitStore.getInstance(context).outfit.value
    if (outfit.isPlain) return data
    // 小工具能帶的圖片大小有限，縮小一點再送。
    val dressed = withContext(Dispatchers.Default) { Bitmap.createScaledBitmap(dressFrame(context, data.frame, outfit), 240, 240, true) }
    return data.copy(dressed = dressed)
}

internal val WidgetBg = ColorProvider(day = Color(0xFFFFFBF6), night = Color(0xFF241F1C))
internal val WidgetInk = ColorProvider(day = Color(0xFF2B2622), night = Color(0xFFF6EEE6))
internal val WidgetInkSoft = ColorProvider(day = Color(0xFF7A6F66), night = Color(0xFFBDB1A7))
internal val WidgetTrack = ColorProvider(day = Color(0xFFF3E4D6), night = Color(0xFF39322E))
internal val WidgetSage = ColorProvider(day = Color(0xFFD5694B), night = Color(0xFFF29A7F))
internal val WidgetSageContainer = ColorProvider(day = Color(0xFFFCE6DC), night = Color(0xFF4A2A1F))
internal val WidgetOnSage = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF3A170B))

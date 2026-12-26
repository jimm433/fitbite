package app.fitbite.feature.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.NotificationRules
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.SocialStats
import app.fitbite.core.data.ReminderRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.domain.Challenge
import app.fitbite.core.domain.Hydration
import app.fitbite.core.domain.Streak
import app.fitbite.core.domain.WeeklyRecap
import kotlinx.coroutines.flow.first
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** 週日晚上送一則一週回顧（記錄天數、喝水達標天數、連續天數）。 */
class WeeklyRecapWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!ReminderRepository.getInstance(ctx).weeklyEnabled.first()) return Result.success()
        val now = LocalDateTime.now()
        val today = now.toLocalDate().toEpochDay()
        val dayOfWeek = now.dayOfWeek.value
        val weekStart = today - (dayOfWeek - 1)
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val lastSent = prefs.getLong(KEY_LAST_WEEK, -1L).takeIf { it >= 0 }
        if (!WeeklyRecap.shouldSend(dayOfWeek, now.hour, weekStart, lastSent)) return Result.success()

        val days = DiaryRepository.getInstance(ctx).loggedDays(weekStart - 400).first()
        val logged = days.count { it in weekStart..today }
        val water = WaterRepository.getInstance(ctx)
        val goal = Hydration.goalMl(ProfileRepository.getInstance(ctx).profile.first()?.weightKg ?: 60.0)
        val waterDays = (weekStart..today).count { water.mlFor(it).first() >= goal }
        val mascot = MascotRepository.getInstance(ctx).preference.first().mascot
        val cheers = SocialStats.sentBetween(ctx, weekStart, today)
        val duo = app.fitbite.core.data.DuoDays.daysBetween(ctx, weekStart, today)
        val diary = DiaryRepository.getInstance(ctx)
        val threeMealDays = (weekStart..today).count { day ->
            Challenge.threeMealsLogged(diary.entriesFor(day).first().map { it.mealType })
        }
        val careDays = app.fitbite.core.data.InteractionDays.allDays(ctx).count { it in weekStart..today }
        val friendsCared = app.fitbite.core.data.InteractionDays.friendsBetween(ctx, weekStart, today)
        val groupAll = app.fitbite.core.data.SocialStats.groupAllDaysBetween(ctx, weekStart, today)
        val back = app.fitbite.core.data.WelcomeBackDays.friendsBetween(ctx, weekStart, today)
        val receivedDays = SocialStats.receivedDaysBetween(ctx, weekStart, today)
        val mutualDays = app.fitbite.core.data.InteractionDays.allDays(ctx).count { it in receivedDays }
        val text = WeeklyRecap.message(logged, waterDays, Streak.current(days, today), cheers, duo, threeMealDays, careDays, friendsCared, groupAll, back,
            SocialStats.teamDoneDaysBetween(ctx, weekStart, today), SocialStats.receivedBetween(ctx, weekStart, today),
            SocialStats.answerDaysBetween(ctx, weekStart, today),
            sameAnswers = SocialStats.sameAnswersBetween(ctx, weekStart, today),
            mutualDays = mutualDays,
            habitInvites = SocialStats.habitInvitesBetween(ctx, weekStart, today),
            habitTogetherDays = SocialStats.habitTogetherDays(ctx).count { it in weekStart..today },
            questsTogetherDays = SocialStats.questsTogetherDays(ctx).count { it in weekStart..today },
            claps = SocialStats.clapsBetween(ctx, weekStart, today),
            veggies = SocialStats.veggiesBetween(ctx, weekStart, today),
            eveningWalks = SocialStats.eveningWalksBetween(ctx, weekStart, today),
            brunches = SocialStats.brunchesBetween(ctx, weekStart, today),
            mealPreps = SocialStats.mealPrepsBetween(ctx, weekStart, today),
            slowEats = SocialStats.slowEatsBetween(ctx, weekStart, today),
            cooks = SocialStats.cooksBetween(ctx, weekStart, today),
            stairs = SocialStats.stairsBetween(ctx, weekStart, today),
            tryNew = SocialStats.tryNewBetween(ctx, weekStart, today),
            picnics = SocialStats.picnicsBetween(ctx, weekStart, today),
            warmSoups = SocialStats.warmSoupsBetween(ctx, weekStart, today),
            teaBreaks = SocialStats.teaBreaksBetween(ctx, weekStart, today),
            bedtimeStretches = SocialStats.bedtimeStretchesBetween(ctx, weekStart, today),
            waterBottles = SocialStats.waterBottlesBetween(ctx, weekStart, today),
            eyeRests = SocialStats.eyeRestsBetween(ctx, weekStart, today),
            groceries = SocialStats.groceriesBetween(ctx, weekStart, today),
            restDays = SocialStats.restDaysBetween(ctx, weekStart, today),
            bentos = SocialStats.bentosBetween(ctx, weekStart, today),
            postures = SocialStats.posturesBetween(ctx, weekStart, today),
            songs = SocialStats.songsBetween(ctx, weekStart, today),
            familyCalls = SocialStats.familyCallsBetween(ctx, weekStart, today),
            lunchNaps = SocialStats.lunchNapsBetween(ctx, weekStart, today),
            sunsets = SocialStats.sunsetsBetween(ctx, weekStart, today),
            journals = SocialStats.journalsBetween(ctx, weekStart, today),
            freshAirs = SocialStats.freshAirsBetween(ctx, weekStart, today),
            tidyUps = SocialStats.tidyUpsBetween(ctx, weekStart, today),
            hobbies = SocialStats.hobbiesBetween(ctx, weekStart, today),
            plantCares = SocialStats.plantCaresBetween(ctx, weekStart, today),
            praises = SocialStats.praisesBetween(ctx, weekStart, today),
            readPages = SocialStats.readPagesBetween(ctx, weekStart, today),
            stargazes = SocialStats.stargazesBetween(ctx, weekStart, today),
            funnies = SocialStats.funniesBetween(ctx, weekStart, today),
            recipes = SocialStats.recipesBetween(ctx, weekStart, today),
            thinkingOfYous = SocialStats.thinkingOfYousBetween(ctx, weekStart, today),
            sceneries = SocialStats.sceneriesBetween(ctx, weekStart, today),
            smiles = SocialStats.smilesBetween(ctx, weekStart, today),
            weekendPlans = SocialStats.weekendPlansBetween(ctx, weekStart, today),
            showRecs = SocialStats.showRecsBetween(ctx, weekStart, today),
            learnNews = SocialStats.learnNewBetween(ctx, weekStart, today),
            lookForwards = SocialStats.lookForwardsBetween(ctx, weekStart, today),
            sharePhotos = SocialStats.sharePhotosBetween(ctx, weekStart, today),
            puzzles = SocialStats.puzzlesBetween(ctx, weekStart, today),
            dreams = SocialStats.dreamsBetween(ctx, weekStart, today),
            gratefuls = SocialStats.gratefulsBetween(ctx, weekStart, today),
            places = SocialStats.placesBetween(ctx, weekStart, today),
            comfortItems = SocialStats.comfortItemsBetween(ctx, weekStart, today),
            kindActs = SocialStats.kindActsBetween(ctx, weekStart, today),
            quotesShared = SocialStats.quotesSharedBetween(ctx, weekStart, today),
            hometowns = SocialStats.hometownsBetween(ctx, weekStart, today),
            childhoods = SocialStats.childhoodsBetween(ctx, weekStart, today),
            lifeTips = SocialStats.lifeTipsBetween(ctx, weekStart, today),
            seasons = SocialStats.seasonsBetween(ctx, weekStart, today),
            smallWins = SocialStats.smallWinsBetween(ctx, weekStart, today),
            animalTalks = SocialStats.animalTalksBetween(ctx, weekStart, today),
            discoveries = SocialStats.discoveriesBetween(ctx, weekStart, today),
            breakfastTalks = SocialStats.breakfastTalksBetween(ctx, weekStart, today),
            scentTalks = SocialStats.scentTalksBetween(ctx, weekStart, today),
            colorTalks = SocialStats.colorTalksBetween(ctx, weekStart, today),
            weatherTalks = SocialStats.weatherTalksBetween(ctx, weekStart, today))
        if (notify(ctx, "${mascot.nameZh}的一週回顧", text)) {
            prefs.edit().putLong(KEY_LAST_WEEK, weekStart).apply()
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "weekly-recap"
        private const val CHANNEL_ID = "weekly_recap"
        private const val NOTIFICATION_ID = 4300
        private const val PREFS = "weekly_recap"
        private const val KEY_LAST_WEEK = "last_week_start"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WeeklyRecapWorker>(3, TimeUnit.HOURS, 1, TimeUnit.HOURS).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }

        private fun notify(context: Context, title: String, text: String): Boolean {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
            val manager = context.getSystemService(NotificationManager::class.java) ?: return false
            if (!NotificationRules.getInstance(context).takeSlot()) return false
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "一週回顧", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    description = "週日晚上回顧這週的記錄與喝水"
                },
            )
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
            val content = launch?.let {
                PendingIntent.getActivity(context, 43, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            }
            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_fitbite)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(content)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            return true
        }
    }
}

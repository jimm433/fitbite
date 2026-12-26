package app.fitbite.feature.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.MealType as HealthMealType
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.metadata.Metadata
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.health.connect.client.units.Energy
import androidx.health.connect.client.units.Mass
import androidx.health.connect.client.units.Volume
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.MealType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * 把飲食與喝水寫回 Health Connect，讓 Samsung Health 之類的 App 也看得到。
 * 預設關閉。只會新增、更新或刪除 FitBite 自己寫的資料。
 */
class HealthWriter(private val context: Context) {
    private val settings = HealthSettings.getInstance(context)

    companion object {
        val permissions: Set<String> = setOf(
            HealthPermission.getWritePermission(NutritionRecord::class),
            HealthPermission.getWritePermission(HydrationRecord::class),
        )

        /** 往回同步幾天（補記或修改前幾天的紀錄也會更新）。 */
        private const val DAYS = 7L

        /** App 啟動時呼叫：紀錄有變動就同步，沒開啟時什麼都不做。 */
        @OptIn(FlowPreview::class)
        fun start(context: Context, scope: CoroutineScope) {
            val app = context.applicationContext
            val writer = HealthWriter(app)
            scope.launch {
                combine(
                    DiaryRepository.getInstance(app).changes,
                    WaterRepository.getInstance(app).changes,
                    writer.settings.state,
                ) { _, _, s -> s.writeOn }
                    .debounce(5_000)
                    .collect { on ->
                        if (!on) return@collect
                        try {
                            writer.sync()
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // 權限被收回或服務忙碌：下次有變動時再試。
                        }
                    }
            }
        }
    }

    private suspend fun sync() {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
        val client = HealthConnectClient.getOrCreate(context)
        if (!client.permissionController.getGrantedPermissions().containsAll(permissions)) return
        val diary = DiaryRepository.getInstance(context)
        val water = WaterRepository.getInstance(context)
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now().toEpochDay()
        (today - DAYS + 1..today).forEach { day ->
            val entries = diary.entriesFor(day).first()
            val ml = water.mlFor(day).first()
            val fingerprint = (entries to ml).hashCode()
            if (settings.writtenFingerprint(day) == fingerprint) return@forEach
            val start = LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant()
            val end = LocalDate.ofEpochDay(day + 1).atStartOfDay(zone).toInstant()
            val records = buildList<Record> {
                entries.forEach { add(nutrition(it, day, zone)) }
                if (ml > 0) add(hydration(ml, day, zone))
            }
            // 時間範圍刪除只會刪到 FitBite 自己寫的。
            val range = TimeRangeFilter.between(start, end)
            client.deleteRecords(NutritionRecord::class, range)
            client.deleteRecords(HydrationRecord::class, range)
            if (records.isNotEmpty()) client.insertRecords(records)
            settings.setWritten(day, fingerprint, oldestDay = today - DAYS)
        }
        settings.markWritten()
    }

    /** 記錄時間：當天記的用實際時間，補記的用那一餐的大概時間；不能是未來。 */
    private fun timeOf(entry: DiaryEntry, day: Long, zone: ZoneId): Instant {
        val created = Instant.ofEpochMilli(entry.createdAtMillis)
        val time = if (created.atZone(zone).toLocalDate().toEpochDay() == day) {
            created
        } else {
            val typical = when (entry.mealType) {
                MealType.BREAKFAST -> LocalTime.of(8, 0)
                MealType.LUNCH -> LocalTime.of(12, 0)
                MealType.SNACK -> LocalTime.of(15, 0)
                MealType.DINNER -> LocalTime.of(18, 30)
                MealType.LATE_NIGHT -> LocalTime.of(22, 0)
            }
            LocalDate.ofEpochDay(day).atTime(typical).atZone(zone).toInstant()
        }
        // 剛過午夜記的不能算到前一天，不然下次同步會刪不到、變成重複。
        val dayStart = LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant()
        return minOf(time, Instant.now().minusSeconds(60)).coerceAtLeast(dayStart)
    }

    private fun nutrition(entry: DiaryEntry, day: Long, zone: ZoneId): NutritionRecord {
        val start = timeOf(entry, day, zone)
        val end = start.plusSeconds(1)
        return NutritionRecord(
            startTime = start,
            startZoneOffset = zone.rules.getOffset(start),
            endTime = end,
            endZoneOffset = zone.rules.getOffset(end),
            metadata = Metadata.manualEntry(),
            energy = Energy.kilocalories(entry.kcal),
            protein = entry.proteinG?.let { Mass.grams(it) },
            totalCarbohydrate = entry.carbG?.let { Mass.grams(it) },
            totalFat = entry.fatG?.let { Mass.grams(it) },
            sugar = entry.sugarG?.let { Mass.grams(it) },
            dietaryFiber = entry.fiberG?.let { Mass.grams(it) },
            sodium = entry.sodiumMg?.let { Mass.milligrams(it) },
            name = entry.name,
            mealType = when (entry.mealType) {
                MealType.BREAKFAST -> HealthMealType.MEAL_TYPE_BREAKFAST
                MealType.LUNCH -> HealthMealType.MEAL_TYPE_LUNCH
                MealType.DINNER -> HealthMealType.MEAL_TYPE_DINNER
                MealType.SNACK, MealType.LATE_NIGHT -> HealthMealType.MEAL_TYPE_SNACK
            },
        )
    }

    /** 喝水只記每天合計，寫成當天一筆。 */
    private fun hydration(ml: Int, day: Long, zone: ZoneId): HydrationRecord {
        val dayStart = LocalDate.ofEpochDay(day).atStartOfDay(zone).toInstant()
        val end = minOf(LocalDate.ofEpochDay(day).atTime(21, 0).atZone(zone).toInstant(), Instant.now())
            .coerceAtLeast(dayStart.plusSeconds(1))
        val start = maxOf(dayStart, end.minusSeconds(60)).let { if (it < end) it else end.minusMillis(1) }
        return HydrationRecord(
            startTime = start,
            startZoneOffset = zone.rules.getOffset(start),
            endTime = end,
            endZoneOffset = zone.rules.getOffset(end),
            volume = Volume.milliliters(ml.toDouble()),
            metadata = Metadata.manualEntry(),
        )
    }
}

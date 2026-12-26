package app.fitbite.feature.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 今天從 Health Connect 讀到的活動資料。 */
data class HealthToday(
    val steps: Long,
    val activeKcal: Int,
    val latestWeightKg: Double?,
    /** 最近一筆體重是哪一天量的（epochDay）。 */
    val latestWeightDay: Long? = null,
    val bodyFatPercent: Double? = null,
    /** 昨晚到今天的睡眠分鐘數。 */
    val sleepMinutes: Int? = null,
    /** 今天的運動分鐘數。 */
    val exerciseMinutes: Int? = null,
    val distanceKm: Double? = null,
    /** 今天的平均心率。 */
    val averageBpm: Int? = null,
    /** 還有沒授權的項目（睡眠、運動、體脂…）。 */
    val canGrantMore: Boolean = false,
)

sealed interface HealthState {
    /** 手機沒有 Health Connect（或版本太舊需要更新）。 */
    data object Unavailable : HealthState
    data object NeedsPermission : HealthState
    /** 有授權但這次讀取失敗（服務忙碌或剛更新），再試一次通常就好。 */
    data object Failed : HealthState
    data class Connected(val today: HealthToday) : HealthState
}

/** 讀取健康資料；寫入在 [HealthWriter]。Samsung Health 需在其設定中開啟與 Health Connect 同步。 */
class HealthRepository(private val context: Context) {

    private val stepsPermission = HealthPermission.getReadPermission(StepsRecord::class)

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    /** 授權了才會顯示的項目，沒授權也不影響基本功能。 */
    private val optionalPermissions: Set<String> = setOf(
        HealthPermission.getReadPermission(BodyFatRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
        HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        HealthPermission.getReadPermission(DistanceRecord::class),
        HealthPermission.getReadPermission(HeartRateRecord::class),
    )

    val allPermissions: Set<String> = permissions + optionalPermissions

    fun permissionContract() = PermissionController.createRequestPermissionResultContract()

    /** 讀今天的資料；失敗時回傳 [HealthState.Failed]，不會丟例外。 */
    suspend fun load(): HealthState = try {
        read()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        HealthState.Failed
    }

    /** 寫回需要的權限還在不在。 */
    suspend fun canWrite(): Boolean = optional {
        HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE &&
            HealthConnectClient.getOrCreate(context).permissionController.getGrantedPermissions().containsAll(HealthWriter.permissions)
    } ?: false

    /** 其中一項讀不到時當成沒有，不要連步數都看不到。 */
    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private suspend fun read(): HealthState {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return HealthState.Unavailable
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        // 步數是最基本的；熱量、體重沒授權就只是不顯示。
        if (stepsPermission !in granted) return HealthState.NeedsPermission

        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant()
        val now = Instant.now()
        fun can(permission: String) = permission in granted
        val range = TimeRangeFilter.between(start, now)
        val steps = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), range))
        val extraMetrics = buildSet<AggregateMetric<*>> {
            if (can(HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class))) add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
            if (can(HealthPermission.getReadPermission(ExerciseSessionRecord::class))) add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
            if (can(HealthPermission.getReadPermission(DistanceRecord::class))) add(DistanceRecord.DISTANCE_TOTAL)
            if (can(HealthPermission.getReadPermission(HeartRateRecord::class))) add(HeartRateRecord.BPM_AVG)
        }
        val totals = if (extraMetrics.isEmpty()) null else optional { client.aggregate(AggregateRequest(extraMetrics, range)) }
        val weightRecord = if (!can(HealthPermission.getReadPermission(WeightRecord::class))) null else optional {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = WeightRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(now.minus(90, ChronoUnit.DAYS), now),
                    ascendingOrder = false,
                    pageSize = 1,
                ),
            ).records.firstOrNull()
        }
        val weight = weightRecord?.weight?.inKilograms
        val weightDay = weightRecord?.time?.atZone(zone)?.toLocalDate()?.toEpochDay()

        val bodyFat = if (!can(HealthPermission.getReadPermission(BodyFatRecord::class))) null else optional {
            client.readRecords(
                ReadRecordsRequest(
                    recordType = BodyFatRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(now.minus(90, ChronoUnit.DAYS), now),
                    ascendingOrder = false,
                    pageSize = 1,
                ),
            ).records.firstOrNull()?.percentage?.value
        }
        // 從昨天傍晚 6 點算起，跨午夜的睡眠才完整。
        val sleep = if (!can(HealthPermission.getReadPermission(SleepSessionRecord::class))) null else optional {
            client.aggregate(
                AggregateRequest(
                    metrics = setOf(SleepSessionRecord.SLEEP_DURATION_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(start.minus(6, ChronoUnit.HOURS), now),
                ),
            )[SleepSessionRecord.SLEEP_DURATION_TOTAL]
        }

        HealthSettings.getInstance(context).markRead()
        return HealthState.Connected(
            HealthToday(
                steps = steps[StepsRecord.COUNT_TOTAL] ?: 0L,
                activeKcal = totals?.get(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)?.inKilocalories?.toInt() ?: 0,
                latestWeightKg = weight,
                latestWeightDay = weightDay,
                bodyFatPercent = bodyFat,
                sleepMinutes = sleep?.toMinutes()?.toInt()?.takeIf { it > 0 },
                exerciseMinutes = totals?.get(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)?.toMinutes()?.toInt()?.takeIf { it > 0 },
                distanceKm = totals?.get(DistanceRecord.DISTANCE_TOTAL)?.inKilometers?.takeIf { it > 0 },
                averageBpm = totals?.get(HeartRateRecord.BPM_AVG)?.toInt()?.takeIf { it > 0 },
                canGrantMore = !granted.containsAll(allPermissions),
            ),
        )
    }

    /** 每天的步數（報表用），沒授權或讀不到時是空的。Health Connect 只給得到授權前 30 天以後的資料。 */
    suspend fun dailySteps(fromEpochDay: Long, toEpochDay: Long): Map<Long, Long> {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return emptyMap()
        val client = HealthConnectClient.getOrCreate(context)
        if (HealthPermission.getReadPermission(StepsRecord::class) !in client.permissionController.getGrantedPermissions()) return emptyMap()
        return client.aggregateGroupByPeriod(
            AggregateGroupByPeriodRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(
                    LocalDate.ofEpochDay(fromEpochDay).atStartOfDay(),
                    LocalDate.ofEpochDay(toEpochDay + 1).atStartOfDay(),
                ),
                timeRangeSlicer = Period.ofDays(1),
            ),
        ).associate { it.startTime.toLocalDate().toEpochDay() to (it.result[StepsRecord.COUNT_TOTAL] ?: 0L) }
    }
}

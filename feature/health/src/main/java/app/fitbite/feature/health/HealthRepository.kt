package app.fitbite.feature.health

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** 今天從 Health Connect 讀到的活動資料。 */
data class HealthToday(
    val steps: Long,
    val activeKcal: Int,
    val latestWeightKg: Double?,
    /** 最近一筆體重是哪一天量的（epochDay）。 */
    val latestWeightDay: Long? = null,
)

sealed interface HealthState {
    /** 手機沒有 Health Connect（或版本太舊需要更新）。 */
    data object Unavailable : HealthState
    data object NeedsPermission : HealthState
    data class Connected(val today: HealthToday) : HealthState
}

/** 只讀取，不寫入。Samsung Health 需在其設定中開啟與 Health Connect 同步。 */
class HealthRepository(private val context: Context) {

    val permissions: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
        HealthPermission.getReadPermission(WeightRecord::class),
    )

    fun permissionContract() = PermissionController.createRequestPermissionResultContract()

    suspend fun load(): HealthState {
        if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) {
            return HealthState.Unavailable
        }
        val client = HealthConnectClient.getOrCreate(context)
        val granted = client.permissionController.getGrantedPermissions()
        if (!granted.containsAll(permissions)) return HealthState.NeedsPermission

        val zone = ZoneId.systemDefault()
        val start = LocalDate.now().atStartOfDay(zone).toInstant()
        val now = Instant.now()
        val totals = client.aggregate(
            AggregateRequest(
                metrics = setOf(StepsRecord.COUNT_TOTAL, ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL),
                timeRangeFilter = TimeRangeFilter.between(start, now),
            ),
        )
        val weightRecord = client.readRecords(
            ReadRecordsRequest(
                recordType = WeightRecord::class,
                timeRangeFilter = TimeRangeFilter.between(now.minus(90, ChronoUnit.DAYS), now),
                ascendingOrder = false,
                pageSize = 1,
            ),
        ).records.firstOrNull()
        val weight = weightRecord?.weight?.inKilograms
        val weightDay = weightRecord?.time?.atZone(zone)?.toLocalDate()?.toEpochDay()

        return HealthState.Connected(
            HealthToday(
                steps = totals[StepsRecord.COUNT_TOTAL] ?: 0L,
                activeKcal = totals[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.inKilocalories?.toInt() ?: 0,
                latestWeightKg = weight,
                latestWeightDay = weightDay,
            ),
        )
    }
}

package app.fitbite.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.RoutineStore
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.model.DayClock
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** 「我的 → 作息與旅行」：夜班的換日時間、旅行模式。 */
@Composable
fun RoutineRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { RoutineStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    var days by rememberSaveable { mutableStateOf(5) }
    val today = DayClock.today().toEpochDay()
    val trip = state.trips.firstOrNull { today in it }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Column(modifier = Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            Text("作息與旅行", style = MaterialTheme.typography.headlineLarge)
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("我的一天從幾點開始")
                    SegmentedSelector(
                        options = listOf(0 to "半夜 12 點", 4 to "凌晨 4 點"),
                        selected = state.dayStartHour,
                        onSelect = store::setDayStart,
                    )
                    SegmentedSelector(
                        options = listOf(12 to "中午 12 點", 14 to "下午 2 點", 16 to "下午 4 點"),
                        selected = state.dayStartHour,
                        onSelect = store::setDayStart,
                    )
                    Hint(
                        when (state.dayStartHour) {
                            0 -> "一般作息。常常過了 12 點才吃宵夜，可以選凌晨 4 點；上夜班就選你大約起床的時間。"
                            4 -> "凌晨 4 點前吃的東西，都算在前一天。"
                            else -> "夜班作息：起床後第一餐當早餐，隔天早上下班前吃的都算同一天。用餐提醒的時間要自己到「我的 → 提醒」調整。"
                        },
                    )
                }
            }
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("旅行模式")
                    if (trip != null) {
                        Text(
                            "旅行中，到 ${LocalDate.ofEpochDay(trip.last).format(DateTimeFormatter.ofPattern("M/d"))} 為止",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Hint("這段時間熱量目標先改成維持體重，沒記錄也不會中斷連續天數。時間跟著手機的當地時間走。")
                        PillButton("提早結束旅行", store::endTrip)
                    } else {
                        SegmentedSelector(
                            options = listOf(3, 5, 7, 14).map { it to "$it 天" },
                            selected = days,
                            onSelect = { days = it },
                        )
                        Hint("出去玩就好好玩：熱量目標先改成維持體重，沒記錄也不會中斷連續天數。天數到了會自動恢復。")
                        PillButton("從今天開始", { store.startTrip(days) }, filled = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

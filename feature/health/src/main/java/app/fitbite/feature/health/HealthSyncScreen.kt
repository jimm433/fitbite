package app.fitbite.feature.health

import app.fitbite.core.designsystem.component.BackHeader
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.collectAsState
import app.fitbite.core.designsystem.component.OnHero
import app.fitbite.core.designsystem.component.cardShadow
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.heroBackground
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.HealthConnectClient
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.ToggleRow
import kotlinx.coroutines.launch

private const val SAMSUNG_HEALTH_PACKAGE = "com.sec.android.app.shealth"
private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

/** 「我的 → 健康資料同步」：連接狀態，以及把 Samsung Health 資料同步進來的步驟。 */
@Composable
fun HealthSyncRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { HealthRepository(context.applicationContext) }
    val weights = remember { app.fitbite.core.data.WeightRepository.getInstance(context.applicationContext) }
    val profile = remember { app.fitbite.core.data.ProfileRepository.getInstance(context.applicationContext) }
    val history by remember { weights.history(java.time.LocalDate.now().toEpochDay() - 120) }
        .collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val settings = remember { HealthSettings.getInstance(context) }
    val sync by settings.state.collectAsState()
    var state by remember { mutableStateOf<HealthState?>(null) }
    // 按過授權但還是沒拿到：系統拒絕兩次後就不再跳出畫面，要改去設定裡開。
    var asked by remember { mutableStateOf(false) }
    var writeDenied by remember { mutableStateOf(false) }
    val reload: () -> Unit = {
        scope.launch {
            state = repository.load()
            // 權限在別處被收回時，開關要跟著關，不要看起來還在同步。
            if (settings.state.value.writeOn && !repository.canWrite()) settings.setWriteOn(false)
        }
    }
    val permissionLauncher = rememberLauncherForActivityResult(repository.permissionContract()) {
        asked = true
        reload()
    }
    val writeLauncher = rememberLauncherForActivityResult(repository.permissionContract()) { granted ->
        val ok = granted.containsAll(HealthWriter.permissions)
        writeDenied = !ok
        settings.setWriteOn(ok)
    }
    LifecycleResumeEffect(Unit) {
        reload()
        onPauseOrDispose { }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        BackHeader("健康資料同步", onBack)
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            HealthStatusCard(
                state = state,
                lastReadMillis = sync.lastReadMillis,
                history = history,
                onInstall = { openPlayStore(context) },
                onGrant = { permissionLauncher.launch(repository.allPermissions) },
                stillMissing = asked,
                onOpenSettings = { openHealthConnect(context) },
                onRetry = reload,
                onSaveWeight = { day, kg ->
                    scope.launch {
                        val rounded = kotlin.math.round(kg * 10) / 10
                        weights.record(day, rounded)
                        // 是最新的一筆才同步個人資料，每日目標跟著重算。
                        if (history.none { it.epochDay > day }) {
                            profile.profile.first()?.let { p -> profile.save(p.copy(weightKg = rounded)) }
                        }
                    }
                },
            )

            if (state is HealthState.Connected) {
                Panel {
                    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
                        ToggleRow(
                            title = "寫回 Health Connect",
                            description = "把你記的飲食和喝水同步過去，讓 Samsung Health 也看得到",
                            checked = sync.writeOn,
                            onCheckedChange = { on -> if (on) writeLauncher.launch(HealthWriter.permissions) else settings.setWriteOn(false) },
                        )
                        if (writeDenied && !sync.writeOn) MissingPermission { openHealthConnect(context) }
                        if (sync.writeOn) {
                            Text(
                                text = sync.lastWriteMillis?.let { "上次寫入：${it.asTime()}" } ?: "幾秒後就會開始寫入",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            SectionLabel("讓 Samsung Health 的資料進來")
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Step(
                        number = 1,
                        title = "在 Samsung Health 開啟同步",
                        body = "打開 Samsung Health → 右上角選單 → 設定 → Health Connect，" +
                            "允許 Samsung Health 寫入「步數」「活動消耗熱量」「體重」「睡眠」「運動」「體脂」。",
                    )
                    Step(
                        number = 2,
                        title = "允許 FitBite 讀取",
                        body = "在上面按「授權讀取」，或到 Health Connect 的「應用程式權限」裡找到 FitBite 打開。",
                    )
                    Step(
                        number = 3,
                        title = "等一下再回來看",
                        body = "Samsung Health 通常每隔幾分鐘才同步一次；回到 FitBite 首頁時會重新讀取。",
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(text = "開啟 Samsung Health", onClick = { openSamsungHealth(context) }, filled = true)
                        PillButton(text = "Health Connect 設定", onClick = { openHealthConnect(context) })
                    }
                }
            }

            Text(
                text = "健康資料只在這支手機上使用，不上傳。寫回功能預設關閉，只會更新或刪除 FitBite 自己寫的紀錄。" +
                    "活動消耗只供參考，不會加進每日熱量目標。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** 重點卡片：有沒有連上，以及今天讀到的數字。 */
@Composable
fun HealthStatusCard(
    state: HealthState?,
    lastReadMillis: Long?,
    history: List<app.fitbite.core.data.WeighIn>,
    onInstall: () -> Unit,
    onGrant: () -> Unit,
    onSaveWeight: (Long, Double) -> Unit,
    /** 已經按過授權，但還有項目沒拿到。 */
    stillMissing: Boolean = false,
    onOpenSettings: () -> Unit = {},
    onRetry: () -> Unit = {},
) {
    val heroShape = MaterialTheme.shapes.extraLarge
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(heroShape)
            .heroBackground(heroShape),
    ) {
        OnHero {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("目前狀態")
                when (val s = state) {
                    null -> Text("讀取中…", style = MaterialTheme.typography.bodyLarge)
                    HealthState.Unavailable -> {
                        Text("這支手機還沒有 Health Connect", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Android 14 以上已內建；較舊的系統可以從 Play 商店安裝。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PrimaryButton(text = "前往安裝", onClick = onInstall)
                    }
                    HealthState.NeedsPermission -> {
                        Text("還沒授權 FitBite 讀取", style = MaterialTheme.typography.titleMedium)
                        PrimaryButton(
                            text = "授權讀取",
                            onClick = onGrant,
                        )
                        if (stillMissing) MissingPermission(onOpenSettings)
                    }
                    HealthState.Failed -> {
                        Text("這次沒讀到資料", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "多半是 Health Connect 正在忙或剛更新，等一下再試一次。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PrimaryButton(text = "再試一次", onClick = onRetry)
                    }
                    is HealthState.Connected -> {
                        Text("已連接", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("今天步數", "%,d".format(s.today.steps), Modifier.weight(1f))
                            StatTile("活動消耗", "${s.today.activeKcal} 大卡", Modifier.weight(1f))
                        }
                        val more = listOfNotNull(
                            s.today.sleepMinutes?.let { "昨晚睡眠" to "${it / 60} 小時 ${it % 60} 分" },
                            s.today.exerciseMinutes?.let { "今天運動" to "$it 分鐘" },
                            s.today.distanceKm?.let { "今天距離" to "%.1f 公里".format(it) },
                            s.today.averageBpm?.let { "平均心率" to "$it 下／分" },
                            s.today.bodyFatPercent?.let { "最近體脂" to "%.1f%%".format(it) },
                        )
                        more.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { (label, value) -> StatTile(label, value, Modifier.weight(1f)) }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                        if (s.today.canGrantMore) {
                            PillButton(
                                text = "顯示更多（睡眠、運動、體重）",
                                onClick = onGrant,
                            )
                            if (stillMissing) MissingPermission(onOpenSettings)
                        }
                        lastReadMillis?.let {
                            Text(
                                text = "上次讀取：${it.asTime()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        s.today.latestWeightKg?.let { kg ->
                            val day = s.today.latestWeightDay
                            val dayLabel = day?.let {
                                java.time.LocalDate.ofEpochDay(it).let { d -> "（${d.monthValue}/${d.dayOfMonth}）" }
                            } ?: ""
                            Text(
                                text = "最近體重 %.1f kg%s".format(kg, dayLabel),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (day != null) {
                                val saved = history.any { it.epochDay == day && kotlin.math.abs(it.kg - kg) < 0.05 }
                                if (saved) {
                                    Text(
                                        text = "已在 FitBite 的體重紀錄裡",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    PillButton(
                                        text = "記進 FitBite 體重紀錄",
                                        onClick = { onSaveWeight(day, kg) },
                                    )
                                }
                            }
                        }
                        if (s.today.steps == 0L && s.today.activeKcal == 0) {
                            Text(
                                text = "數字都是 0？多半是 Samsung Health 還沒把資料同步到 Health Connect，照下面的步驟檢查一下。",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissingPermission(onOpenSettings: () -> Unit) {
    Text(
        text = "還有權限沒打開。如果沒有跳出授權畫面，請到 Health Connect 的「應用程式權限」找到 FitBite 打開。",
        style = MaterialTheme.typography.bodyMedium,
    )
    PillButton(text = "Health Connect 設定", onClick = onOpenSettings)
}

private fun Long.asTime(): String =
    java.time.Instant.ofEpochMilli(this).atZone(java.time.ZoneId.systemDefault())
        .format(java.time.format.DateTimeFormatter.ofPattern("M/d HH:mm"))

@Composable
private fun Step(number: Int, title: String, body: String) {
    Row {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
        ) {
            Text(
                text = "$number",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surface, modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

private fun Context.tryStart(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

private fun openSamsungHealth(context: Context) {
    val launch = context.packageManager.getLaunchIntentForPackage(SAMSUNG_HEALTH_PACKAGE)
    if (launch == null || !context.tryStart(launch)) {
        context.tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$SAMSUNG_HEALTH_PACKAGE")))
    }
}

private fun openHealthConnect(context: Context) {
    if (!context.tryStart(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))) openPlayStore(context)
}

private fun openPlayStore(context: Context) {
    context.tryStart(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$HEALTH_CONNECT_PACKAGE")))
}

package app.fitbite.feature.health

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import kotlinx.coroutines.launch

private const val SAMSUNG_HEALTH_PACKAGE = "com.sec.android.app.shealth"
private const val HEALTH_CONNECT_PACKAGE = "com.google.android.apps.healthdata"

/** 「我的 → 健康資料同步」：連接狀態，以及把 Samsung Health 資料同步進來的步驟。 */
@Composable
fun HealthSyncRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { HealthRepository(context.applicationContext) }
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<HealthState?>(null) }
    val reload: () -> Unit = { scope.launch { state = runCatching { repository.load() }.getOrNull() } }
    val permissionLauncher = rememberLauncherForActivityResult(repository.permissionContract()) { reload() }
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
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(text = "健康資料同步", style = MaterialTheme.typography.headlineLarge)

            Panel {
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
                            PrimaryButton(text = "前往安裝", onClick = { openPlayStore(context) })
                        }
                        HealthState.NeedsPermission -> {
                            Text("還沒授權 FitBite 讀取", style = MaterialTheme.typography.titleMedium)
                            PrimaryButton(
                                text = "授權讀取",
                                onClick = { permissionLauncher.launch(repository.permissions) },
                            )
                        }
                        is HealthState.Connected -> {
                            Text("已連接", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "今天 %,d 步 · 活動消耗 %d 大卡".format(s.today.steps, s.today.activeKcal) +
                                    (s.today.latestWeightKg?.let { " · 最近體重 %.1f kg".format(it) } ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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

            SectionLabel("讓 Samsung Health 的資料進來")
            Panel {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Step(
                        number = 1,
                        title = "在 Samsung Health 開啟同步",
                        body = "打開 Samsung Health → 右上角選單 → 設定 → Health Connect，" +
                            "允許 Samsung Health 寫入「步數」「活動消耗熱量」「體重」。",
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
                        TextButton(onClick = { openSamsungHealth(context) }) { Text("開啟 Samsung Health") }
                        TextButton(onClick = { openHealthConnect(context) }) { Text("Health Connect 設定") }
                    }
                }
            }

            Text(
                text = "FitBite 只讀取今天的步數、活動消耗和最近一次體重，不寫入、不上傳。" +
                    "活動消耗只供參考，不會加進每日熱量目標。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Step(number: Int, title: String, body: String) {
    Row {
        Text(
            text = "$number",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
        )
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
private fun Panel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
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

package app.fitbite.feature.health

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.theme.FitBiteTheme

/** 說明 FitBite 讀取哪些健康資料、怎麼用。Health Connect 規定要有這個畫面。 */
class HealthRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitBiteTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    Column(
                        modifier = Modifier.safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Text("FitBite 如何使用健康資料", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "FitBite 讀取 Health Connect 裡今天的步數、距離、活動消耗、運動時間、心率、昨晚的睡眠，" +
                                "以及最近一次體重與體脂，用來顯示在 App 裡。這些資料只在你的手機上使用，不會上傳。",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            "只有你打開「寫回 Health Connect」時，FitBite 才會把你在 App 裡記的飲食和喝水寫進去，" +
                                "而且只會更新或刪除自己寫的資料。",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            "你可以隨時在 Health Connect 的設定裡關閉這些權限。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PrimaryButton(text = "我知道了", onClick = { finish() })
                    }
                }
            }
        }
    }
}

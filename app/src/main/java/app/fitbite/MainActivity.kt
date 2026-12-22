package app.fitbite

import app.fitbite.core.designsystem.theme.BrandStyle
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.model.ProfileSettings
import app.fitbite.feature.onboarding.OnboardingRoute
import app.fitbite.navigation.FitBiteApp
import kotlinx.coroutines.flow.map

/** 與 feature:widget 的 WidgetActions.EXTRA_OPEN_TAB 相同。 */
private const val EXTRA_OPEN_TAB = "app.fitbite.OPEN_TAB"

/** 啟動狀態：讀取中、需要引導、已完成設定。 */
private sealed interface LaunchState {
    data object Loading : LaunchState
    data object NeedsOnboarding : LaunchState
    data object Ready : LaunchState
}

class MainActivity : ComponentActivity() {

    /** 小工具指定要打開的分頁，例如 "search"。 */
    private val requestedTab = mutableStateOf<String?>(null)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        requestedTab.value = intent.getStringExtra(EXTRA_OPEN_TAB)
        app.fitbite.feature.friends.PendingChat.takeFrom(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            requestedTab.value = intent?.getStringExtra(EXTRA_OPEN_TAB)
            app.fitbite.feature.friends.PendingChat.takeFrom(intent)
        }
        enableEdgeToEdge()
        val launchState = ProfileRepository.getInstance(this).profile.map<ProfileSettings?, LaunchState> {
            if (it == null) LaunchState.NeedsOnboarding else LaunchState.Ready
        }
        setContent {
            val themeMode by AppearanceRepository.getInstance(this).themeMode
                .collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val styleName by AppearanceRepository.getInstance(this).brandStyle
                .collectAsStateWithLifecycle(initialValue = null)
            val style = BrandStyle.entries.firstOrNull { it.name == styleName } ?: BrandStyle.WARM
            FitBiteTheme(darkTheme = dark, style = style) {
                val state by launchState.collectAsStateWithLifecycle(initialValue = LaunchState.Loading)
                // Surface 會同時設定背景與預設文字顏色，避免深色模式出現黑字。
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    when (state) {
                        LaunchState.Loading -> Unit
                        LaunchState.NeedsOnboarding -> OnboardingRoute(
                            onFinished = {},
                            modifier = Modifier.statusBarsPadding(),
                        )
                        LaunchState.Ready -> FitBiteApp(
                            requestedTab = requestedTab.value,
                            onTabOpened = { requestedTab.value = null },
                        )
                    }
                }
            }
        }
    }
}

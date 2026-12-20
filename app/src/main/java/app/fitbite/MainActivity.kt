package app.fitbite

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.model.ProfileSettings
import app.fitbite.feature.onboarding.OnboardingRoute
import app.fitbite.navigation.FitBiteApp
import kotlinx.coroutines.flow.map

/** 啟動狀態：讀取中、需要引導、已完成設定。 */
private sealed interface LaunchState {
    data object Loading : LaunchState
    data object NeedsOnboarding : LaunchState
    data object Ready : LaunchState
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val launchState = ProfileRepository.getInstance(this).profile.map<ProfileSettings?, LaunchState> {
            if (it == null) LaunchState.NeedsOnboarding else LaunchState.Ready
        }
        setContent {
            FitBiteTheme {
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
                        LaunchState.Ready -> FitBiteApp()
                    }
                }
            }
        }
    }
}

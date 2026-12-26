package app.fitbite

import app.fitbite.core.designsystem.theme.BrandStyle
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.AppLockStore
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ThemeMode
import androidx.compose.foundation.isSystemInDarkTheme
import app.fitbite.core.designsystem.theme.FitBiteTheme
import app.fitbite.core.model.ProfileSettings
import app.fitbite.feature.onboarding.OnboardingRoute
import app.fitbite.lock.AppLock
import app.fitbite.lock.LockScreen
import app.fitbite.navigation.FitBiteApp
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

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
        val lock = AppLock(this)
        lifecycle.addObserver(lock)
        // 開了 App 鎖，最近使用的 App 畫面裡也不顯示內容。
        lifecycleScope.launch {
            AppLockStore.getInstance(this@MainActivity).enabled.collect { on ->
                if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            }
        }
        val launchState = ProfileRepository.getInstance(this).profile.map<ProfileSettings?, LaunchState> {
            if (it == null) LaunchState.NeedsOnboarding else LaunchState.Ready
        }
        val appearance = AppearanceRepository.getInstance(this)
        val look = appearance.themeMode.combine(appearance.brandStyle, ::Pair)
        var ready = false
        holdFirstFrame { ready }
        setContent {
            // 主題還沒讀到就先不畫，免得一打開先閃一下預設的顏色。
            val (themeMode, styleName) = look.collectAsStateWithLifecycle(initialValue = null).value ?: return@setContent
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // 狀態列圖示的深淺跟著 App 的深淺色，不是手機的。
            LaunchedEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            val style = BrandStyle.of(styleName)
            FitBiteTheme(darkTheme = dark, style = style) {
                val state by launchState.collectAsStateWithLifecycle(initialValue = LaunchState.Loading)
                SideEffect { if (state != LaunchState.Loading) ready = true }
                // Surface 會同時設定背景與預設文字顏色，避免深色模式出現黑字。
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.onBackground,
                ) {
                    val holder = rememberSaveableStateHolder()
                    if (lock.locked.value) {
                        LockScreen(onUnlock = lock::prompt)
                    } else when (state) {
                        LaunchState.Loading -> Unit
                        LaunchState.NeedsOnboarding -> OnboardingRoute(
                            onFinished = {},
                            modifier = Modifier.statusBarsPadding(),
                        )
                        LaunchState.Ready -> holder.SaveableStateProvider("app") {
                            FitBiteApp(
                                requestedTab = requestedTab.value,
                                onTabOpened = { requestedTab.value = null },
                            )
                        }
                    }
                }
            }
        }
    }

    /** 啟動畫面留到內容準備好才換掉；最多等 [MAX_HOLD_MS]，讀取出問題也不會卡住。 */
    private fun holdFirstFrame(isReady: () -> Boolean) {
        val content = findViewById<View>(android.R.id.content)
        val deadline = SystemClock.uptimeMillis() + MAX_HOLD_MS
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!isReady() && SystemClock.uptimeMillis() < deadline) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
    }

    private companion object {
        const val MAX_HOLD_MS = 1_500L
    }
}

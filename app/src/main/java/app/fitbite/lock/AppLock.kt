package app.fitbite.lock

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import app.fitbite.core.data.AppLockStore
import app.fitbite.core.designsystem.component.PrimaryButton

/** App 鎖：打開 App、或離開超過一分鐘再回來時，要用指紋、臉部或螢幕鎖解開。 */
class AppLock(private val activity: ComponentActivity) : DefaultLifecycleObserver {
    private val store = AppLockStore.getInstance(activity)
    val locked = mutableStateOf(mustLock())
    private var prompting = false

    private val confirm = activity.registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        prompting = false
        if (result.resultCode == android.app.Activity.RESULT_OK) unlock()
    }

    override fun onStart(owner: LifecycleOwner) {
        if (mustLock()) locked.value = true
    }

    override fun onStop(owner: LifecycleOwner) {
        // 轉螢幕方向不算離開。
        if (!locked.value && !activity.isChangingConfigurations) leftAt = SystemClock.elapsedRealtime()
    }

    private fun mustLock(): Boolean {
        if (!store.enabled.value || !canLock(activity)) return false
        val left = leftAt
        return !unlockedOnce || (left != null && SystemClock.elapsedRealtime() - left > GRACE_MS)
    }

    private fun unlock() {
        unlockedOnce = true
        leftAt = null
        locked.value = false
    }

    fun prompt() {
        if (prompting || !locked.value) return
        // 螢幕鎖被關掉就沒有東西可以驗證，直接放行，不要把人鎖在外面。
        if (!canLock(activity)) return unlock()
        prompting = true
        if (Build.VERSION.SDK_INT >= 30) {
            BiometricPrompt.Builder(activity)
                .setTitle("解鎖 FitBite")
                .setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
                .build()
                .authenticate(
                    CancellationSignal(),
                    activity.mainExecutor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                            prompting = false
                            unlock()
                        }

                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                            prompting = false
                        }
                    },
                )
        } else {
            @Suppress("DEPRECATION")
            val intent = activity.getSystemService(KeyguardManager::class.java)
                ?.createConfirmDeviceCredentialIntent("解鎖 FitBite", null)
            if (intent == null) {
                prompting = false
                unlock()
            } else {
                confirm.launch(intent)
            }
        }
    }

    companion object {
        private const val GRACE_MS = 60_000L

        // 跟著程序走：Activity 重建（轉方向、換深色模式）不必重新解鎖。
        private var unlockedOnce = false
        private var leftAt: Long? = null

        fun canLock(context: Context): Boolean = context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    }
}

@Composable
fun LockScreen(onUnlock: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("FitBite 已上鎖", style = MaterialTheme.typography.headlineMedium)
        PrimaryButton(text = "解鎖", onClick = onUnlock)
    }
}

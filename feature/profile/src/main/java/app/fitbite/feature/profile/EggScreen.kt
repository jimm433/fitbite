package app.fitbite.feature.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.mascot.EggHatch
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 送給每個人的第一顆蛋，敲一敲孵出糯糯。 */
@Composable
fun EggRoute(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val scope = rememberCoroutineScope()
    val state by store.state.collectAsStateWithLifecycle()
    EggScreen(
        hatched = state.hatched,
        onBack = onBack,
        onHatched = { store.update { it.copy(hatched = true) } },
        onTake = {
            scope.launch {
                store.update { it.copy(fighter = Mascot.MOCHI) }
                MascotRepository.getInstance(context).setMascot(Mascot.MOCHI)
                onBack()
            }
        },
    )
}

@Composable
fun EggScreen(hatched: Boolean, onBack: () -> Unit = {}, onHatched: () -> Unit = {}, onTake: () -> Unit = {}) {
    // -1 是還沒敲，走完 EggHatch 就孵出來了。
    var step by rememberSaveable { mutableIntStateOf(if (hatched) EggHatch.size else -1) }
    var frame by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    val done = step >= EggHatch.size
    LaunchedEffect(step) {
        if (step < 0) {
            // 動四下就停一下，不要一直晃。
            repeat(12) {
                delay(420)
                frame = (frame + 1) % EggIdle.size
            }
            return@LaunchedEffect
        }
        val (_, ms) = EggHatch.getOrNull(step) ?: return@LaunchedEffect
        if (step in CRACKS) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            launch { listOf(-5f, 5f, 0f).forEach { shake.animateTo(it, tween(80)) } }
        }
        delay(ms.toLong())
        if (step == EggHatch.lastIndex) onHatched()
        step++
    }
    Column(Modifier.fillMaxSize()) {
        BackHeader(if (done) "認識糯糯" else "孵蛋", onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
        ) {
            if (done) {
                MascotAnimation(Mascot.MOCHI, MascotAction.WAVE, Modifier.size(260.dp))
            } else {
                Image(
                    painterResource(EggHatch.getOrNull(step)?.first ?: EggIdle[frame]),
                    contentDescription = "蛋",
                    modifier = Modifier
                        .size(260.dp)
                        .rotate(shake.value)
                        .clickable(remember { MutableInteractionSource() }, indication = null, enabled = step < 0, onClickLabel = "敲敲蛋") { step = 0 },
                )
            }
            Text(
                if (done) "是糯糯！" else if (step < 0) "蛋在動了" else if (step < WARM) "蛋很開心" else "要出來了…",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                if (done) "白白軟軟的麻薯，貪吃又愛撒嬌。雷屬性，全身麻麻的。" else "敲一敲，看看是誰。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (done) {
                PrimaryButton("帶糯糯走", onTake)
                PillButton("先不換", onBack, Modifier.fillMaxWidth())
            } else {
                PrimaryButton("敲敲蛋", { step = 0 }, enabled = step < 0)
            }
        }
    }
}

/** 開始發光、裂開的那幾格。 */
private const val WARM = 3
private val CRACKS = 6..8

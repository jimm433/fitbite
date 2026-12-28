package app.fitbite.feature.profile

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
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
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.EGG_HATCH
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.mascot.eggCares
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Rarity
import app.fitbite.core.model.rarity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 孵蛋，照顧三次就出來。[pick] 是要孵誰，空的就孵先拿到的那顆。 */
@Composable
fun EggRoute(pick: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val scope = rememberCoroutineScope()
    val state by store.state.collectAsStateWithLifecycle()
    // 進來時就決定孵哪一顆，孵出來以後不會跳到下一顆。
    val name = rememberSaveable { pick.ifEmpty { (state.eggs.firstOrNull() ?: Mascot.MOCHI).name } }
    val pet = Rewards.FROM_EGG.firstOrNull { it.name == name } ?: Mascot.MOCHI
    EggScreen(
        pet = pet,
        hatched = pet in state.hatched,
        onBack = onBack,
        onHatched = { store.update { it.hatch(pet) } },
        onTake = {
            scope.launch {
                store.update { it.copy(fighter = pet) }
                MascotRepository.getInstance(context).setMascot(pet)
                onBack()
            }
        },
    )
}

@Composable
fun EggScreen(hatched: Boolean, pet: Mascot = Mascot.MOCHI, onBack: () -> Unit = {}, onHatched: () -> Unit = {}, onTake: () -> Unit = {}) {
    val cares = remember(pet) { eggCares(pet) }
    val name = pet.nameZh
    // 照顧到第幾次、這一次演到第幾格（-1 是在等下一次照顧）。
    var round by rememberSaveable { mutableIntStateOf(if (hatched) cares.size else 0) }
    var step by rememberSaveable { mutableIntStateOf(-1) }
    var idle by remember { mutableIntStateOf(0) }
    val haptic = LocalHapticFeedback.current
    val shake = remember { Animatable(0f) }
    val done = round >= cares.size
    // 最後八格是蛋裂開和孵出來，越稀有背後的光越華麗；傳說的先看到影子。
    val left = if (step < 0) Int.MAX_VALUE else cares[round].size - step
    val glow = done || (round == cares.lastIndex && left <= 7)
    val shadow = pet.rarity == Rarity.LEGEND && round == cares.lastIndex && left in 3..4
    LaunchedEffect(round, step) {
        if (done) return@LaunchedEffect
        if (step < 0) {
            // 動三輪就停一下，不要一直晃。
            repeat(EggIdle.size * 3) {
                delay(EggIdle[idle].second.toLong())
                idle = (idle + 1) % EggIdle.size
            }
            return@LaunchedEffect
        }
        val frames = cares[round]
        if (step == 0 || frames.size - step in CRACKS) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (frames.size - step in CRACKS) launch { listOf(-5f, 5f, 0f).forEach { shake.animateTo(it, tween(80)) } }
        delay(frames[step].second.toLong())
        if (step < frames.lastIndex) {
            step++
        } else {
            if (round == cares.lastIndex) onHatched()
            idle = 0
            step = -1
            round++
        }
    }
    Column(Modifier.fillMaxSize()) {
        BackHeader(if (done) "認識$name" else "孵蛋", onBack)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 32.dp, vertical = 24.dp),
        ) {
            Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
                Glow(pet.rarity, glow, Modifier.requiredSize(300.dp))
                if (done) {
                    MascotAnimation(pet, MascotAction.WAVE, Modifier.size(260.dp))
                } else {
                    Image(
                        painterResource((if (step < 0) EggIdle[idle] else cares[round][step]).first),
                        contentDescription = "蛋",
                        colorFilter = if (shadow) ColorFilter.tint(Color(0xFF333333)) else null,
                        modifier = Modifier
                            .size(260.dp)
                            .rotate(shake.value)
                            .clickable(remember { MutableInteractionSource() }, indication = null, enabled = step < 0, onClickLabel = CARES[round]) { step = 0 },
                    )
                }
            }
            Text(
                when {
                    done -> "是$name！"
                    step < 0 -> "蛋在動了"
                    cares[round].size - step <= EGG_HATCH -> "要出來了…"
                    round == 1 -> "暖呼呼的"
                    else -> "蛋很開心"
                },
                style = MaterialTheme.typography.headlineSmall,
            )
            if (done) RarityTag(pet.rarity)
            Text(
                if (done) INTROS[pet].orEmpty() else "再照顧 ${cares.size - round} 次就會孵出來。",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (done) {
                PrimaryButton("帶${name}走", onTake)
                PillButton("先不換", onBack, Modifier.fillMaxWidth())
            } else {
                PrimaryButton(CARES[round], { step = 0 }, enabled = step < 0)
            }
        }
    }
}

/** 孵出來時的介紹；和網頁版的 battle.jsx 一致。 */
private val INTROS = mapOf(Mascot.MOCHI to "白白軟軟的麻薯，貪吃又愛撒嬌。雷屬性，全身麻麻的。")
private val CARES = listOf("拍拍蛋", "幫蛋保暖", "再拍拍蛋")

/** 蛋裂開的那三格，從最後面數過來。 */
private val CRACKS = 6..8

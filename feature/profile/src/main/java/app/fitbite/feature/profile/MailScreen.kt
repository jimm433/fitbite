package app.fitbite.feature.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.PetEventStore
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.domain.PetEvent
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.mascot.outfitThumbnail
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import java.time.LocalDate

/** 官方信箱：禮物和活動在這裡，領了蛋再自己選時間孵。[onFight] 去打活動的大魔王，[onHatch] 收到要孵誰。 */
@Composable
fun MailRoute(onBack: () -> Unit, onFight: (PetEvent) -> Unit, onHatch: (Mascot) -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val eventStore = remember { PetEventStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val events by eventStore.events.collectAsStateWithLifecycle()
    val today = DayClock.today().toEpochDay()
    LaunchedEffect(Unit) { eventStore.refresh() }
    LaunchedEffect(events) { store.update { it.see(events, today) } }
    MailScreen(
        state, events, today, onBack,
        onClaim = { mail -> store.update { it.claim(mail) } },
        onClaimEvent = { event -> store.update { it.claim(event) } },
        onFight = onFight,
        onHatch = onHatch,
    )
}

@Composable
fun MailScreen(
    state: Rewards.State,
    events: List<PetEvent> = emptyList(),
    today: Long = 0,
    onBack: () -> Unit = {},
    onClaim: (Rewards.Mail) -> Unit = {},
    onClaimEvent: (PetEvent) -> Unit = {},
    onFight: (PetEvent) -> Unit = {},
    onHatch: (Mascot) -> Unit = {},
) {
    Column(Modifier.fillMaxSize()) {
        BackHeader("信箱", onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            events.filter { it.shown(state, today) }.sortedByDescending { it.start }.forEach { event ->
                val pet = event.pet
                Letter(mascotPortrait(pet), event.title, event.text) {
                    val end = LocalDate.ofEpochDay(event.end)
                    val until = "到 ${end.monthValue} 月 ${end.dayOfMonth} 日。"
                    when {
                        event.kind == PetEvent.Kind.DOUBLE -> Hint("${until}每件小任務 ${Rewards.PER_QUEST * 2} 點。")
                        event.kind == PetEvent.Kind.BOSS && event.id in state.claimed -> Hint("打贏了，拿到 ${event.prizeZh}" + if (event.hat != null) "。帽子在衣櫃裡。" else "")
                        event.kind == PetEvent.Kind.BOSS -> {
                            event.hat?.let(::outfitThumbnail)?.let { Image(painterResource(it), contentDescription = event.hat?.labelZh, modifier = Modifier.size(72.dp)) }
                            PrimaryButton("去挑戰", { onFight(event) })
                            Hint("${until}打贏拿 ${event.prizeZh}，輸了可以重來。")
                        }
                        event.id in state.claimed -> if (state.eggs.isEmpty()) Hint("領過了") else Hatch { onHatch(state.eggs.first()) }
                        else -> {
                            val done = event.progress(state)
                            LinearProgressIndicator(
                                progress = { done.toFloat() / event.tasks }, modifier = Modifier.fillMaxWidth().height(10.dp),
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh, drawStopIndicator = {},
                            )
                            Text("$done / ${event.tasks} 件小任務", style = MaterialTheme.typography.titleSmall)
                            if (event.canClaim(state)) {
                                PrimaryButton("領取蛋", { onClaimEvent(event) })
                            } else {
                                Hint("${until}平常的每日小任務都算。")
                            }
                            if (state.gotEgg(pet)) Hint("你已經有${pet.nameZh}，會改送${if (state.eggOdds().isEmpty()) " ${Rewards.EGG_PRICE} 點" else "一顆驚喜蛋"}。")
                        }
                    }
                }
            }
            Rewards.Mail.entries.forEach { mail ->
                Letter(if (mail.egg in state.hatched) mascotPortrait(mail.egg) else EggIdle.first().first, mail.title, mail.text) {
                    when {
                        mail.id !in state.claimed -> PrimaryButton("領取", { onClaim(mail) })
                        mail.egg in state.eggs -> Hatch { onHatch(mail.egg) }
                        else -> Hint("已經孵出${mail.egg.nameZh}了")
                    }
                }
            }
        }
    }
}

/** 一封信：圖、標題、說明，下面 [action] 是能做的事。 */
@Composable
private fun Letter(image: Int, title: String, text: String, action: @Composable () -> Unit) = GroupCard {
    Column(
        Modifier.fillMaxWidth().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Image(painterResource(image), contentDescription = null, modifier = Modifier.size(120.dp))
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        action()
    }
}

@Composable
private fun Hatch(onClick: () -> Unit) {
    PrimaryButton("現在孵化", onClick)
    Hint("先不孵也可以，蛋會放在夥伴頁。")
}

package app.fitbite.feature.profile

import androidx.compose.foundation.Image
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Mascot

/** 官方信箱：禮物在這裡領，領了蛋再自己選時間孵。 */
@Composable
fun MailRoute(onBack: () -> Unit, onHatch: () -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    MailScreen(state, onBack, onClaim = { mail -> store.update { it.claim(mail) } }, onHatch = onHatch)
}

@Composable
fun MailScreen(state: Rewards.State, onBack: () -> Unit = {}, onClaim: (Rewards.Mail) -> Unit = {}, onHatch: () -> Unit = {}) {
    Column(Modifier.fillMaxSize()) {
        BackHeader("信箱", onBack)
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Rewards.Mail.entries.forEach { mail ->
                GroupCard {
                    Column(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Image(
                            painterResource(if (state.hatched) mascotPortrait(Mascot.MOCHI) else EggIdle.first().first),
                            contentDescription = null, modifier = Modifier.size(120.dp),
                        )
                        Text(mail.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            mail.text, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                        )
                        when {
                            mail.id !in state.claimed -> PrimaryButton("領取", { onClaim(mail) })
                            state.hasEgg -> {
                                PrimaryButton("現在孵化", onHatch)
                                Hint("先不孵也可以，蛋會放在夥伴頁。")
                            }
                            else -> Hint("已經孵出糯糯了")
                        }
                    }
                }
            }
        }
    }
}

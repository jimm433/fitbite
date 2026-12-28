package app.fitbite.feature.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.MascotPreference
import app.fitbite.core.data.MascotRepository
import app.fitbite.core.data.RewardStore
import app.fitbite.core.domain.Battle
import app.fitbite.core.domain.Rewards
import app.fitbite.core.mascot.R
import app.fitbite.core.mascot.pixelSheet
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.nameIn

private val Leaf = Color(0xFF2A9850)
private val Violet = Color(0xFF3A2E5C)

/** 三對三選隊伍。[at] 是一開始停在第幾隊，0 是還沒贏過的那一隊。 */
@Composable
fun TeamRoute(at: Int, onBack: () -> Unit, onFight: (Int) -> Unit) {
    val context = LocalContext.current
    val store = remember { RewardStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val preference by remember { MascotRepository.getInstance(context).preference }
        .collectAsStateWithLifecycle<MascotPreference?>(initialValue = null)
    val first = state.fighterOr((preference ?: return).mascot)
    DarkBars()
    WithCoats { TeamScreen(state, first, at, onBack, onChoose = { slot, pet -> store.update { it.putInTeam(first, slot, pet) } }, onFight = onFight) }
}

@Composable
fun TeamScreen(state: Rewards.State, first: Mascot, at: Int = 0, onBack: () -> Unit = {}, onChoose: (Int, Mascot) -> Unit = { _, _ -> }, onFight: (Int) -> Unit = {}) {
    val now = minOf(state.teams + 1, Battle.LAST_TEAM)
    var n by rememberSaveable { mutableIntStateOf(if (at > 0) at else now) }
    var slot by rememberSaveable { mutableIntStateOf(0) }
    val team = state.teamOr(first)
    val foes = Battle.teamAt(n)
    val shut = n > now
    val field = fieldImages(Battle.teamField(n)).first()
    val coats = LocalCoats.current
    val images = rememberPixels(remember(field, coats) { Mascot.entries.flatMap { listOf(pixelSheet(it), pixelSheet(it, coats)) }.toSet() + field + R.drawable.battle_icons })
    CompositionLocalProvider(LocalContentColor provides Color.White, LocalTextStyle provides Normal, LocalPixels provides images) {
        BoxWithConstraints(Modifier.fillMaxSize().background(ArenaBackground)) {
            val short = maxHeight < 640.dp
            val narrow = maxWidth < 340.dp
            val tall = if (short) 64.dp else 96.dp
            Column {
                Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                    FieldArt(field, Modifier.fillMaxSize(), top = 0.3f)
                    Canvas(Modifier.fillMaxSize()) {
                        drawRect(Brush.verticalGradient(listOf(ArenaBackground.copy(alpha = 0.9f), Color.Transparent), endY = 130.dp.toPx()))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, ArenaBackground), startY = size.height - 40.dp.toPx()))
                        if (shut) drawRect(ArenaBackground, alpha = 0.65f)
                    }
                    Column(
                        Modifier.fillMaxSize().padding(top = if (short) 66.dp else 76.dp, bottom = if (short) 6.dp else 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) { foes.pets.forEach { Standing(it, tall) } }
                        Lined("VS", style = Large, color = Gold)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            team.forEachIndexed { i, pet ->
                                Standing(
                                    pet, tall, mirror = true, chosen = i == slot,
                                    modifier = Modifier.clickable(role = Role.Button) { slot = i }
                                        .semantics { contentDescription = "第 ${i + 1} 個上場：${pet.nameIn(coats)}"; selected = i == slot },
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Corner(PixelIcon.CLOSE, "回大廳", onClick = onBack)
                        Corner(PixelIcon.BACK, "上一隊", enabled = n > 1) { n-- }
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Lined(foes.name, style = if (narrow) Normal else Large, color = Butter)
                            Lined("第 $n 隊${if (n <= state.teams) "，贏過了" else ""}")
                        }
                        Corner(PixelIcon.BACK, "下一隊", Modifier.scale(-1f, 1f), enabled = n < minOf(now + 1, Battle.LAST_TEAM)) { n++ }
                        Box(Modifier.size(48.dp))
                    }
                }
                Column(
                    Modifier.align(Alignment.CenterHorizontally).widthIn(max = 640.dp).fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 23.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (short) 14.dp else 20.dp),
                ) {
                    Text(if (shut) "先打贏前一隊" else "第 ${slot + 1} 個上場，換成誰？", color = Butter)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        state.pets.forEach { pet ->
                            Candidate(pet, rival = foes.pets[slot], chosen = team[slot] == pet, inTeam = pet in team) { onChoose(slot, pet) }
                        }
                    }
                    Box(
                        Modifier.padding(top = 3.dp).fillMaxWidth().alpha(if (shut) 0.5f else 1f).framed(Gold)
                            .clickable(enabled = !shut, role = Role.Button) { onFight(n) }.heightIn(min = 51.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(if (shut) "還沒開" else "開始對戰", color = Cocoa) }
                }
            }
        }
    }
}

/** 站在場地上的一隻，下面是屬性和名字；選到的名牌是黃色。 */
@Composable
private fun Standing(pet: Mascot, tall: Dp, modifier: Modifier = Modifier, mirror: Boolean = false, chosen: Boolean = false) =
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Sprite(pet, Modifier.size(tall), mirror)
        Row(
            Modifier.background(if (chosen) Gold else ArenaBackground.copy(alpha = 0.9f)).padding(start = 5.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Pixel(PixelIcon.valueOf(Battle.fighter(pet).element.name))
            Text(if (mirror) pet.nameIn(LocalCoats.current) else pet.nameZh, style = Small, color = if (chosen) Cocoa else Color.White)
        }
    }

/** 可以換上的夥伴；已經在隊裡的是綠底，剋得過對面同一個位置的標「有利」。 */
@Composable
private fun Candidate(pet: Mascot, rival: Mascot, chosen: Boolean, inTeam: Boolean, onClick: () -> Unit) {
    val element = Battle.fighter(pet).element
    val name = pet.nameIn(LocalCoats.current)
    val good = Battle.matchup(element, Battle.fighter(rival).element) > 1
    Box(
        Modifier.size(50.dp).framed(if (inTeam) Leaf else Violet, if (chosen) Gold else Far).clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = "$name，${element.nameZh}屬性${if (good) "，有利" else ""}"; selected = chosen },
    ) {
        Box(Modifier.size(50.dp).clipToBounds()) { Sprite(pet, Modifier.align(Alignment.Center).requiredSize(64.dp).offset(y = 2.dp), mine = true) }
        Pixel(PixelIcon.valueOf(element.name), Modifier.align(Alignment.BottomStart).offset((-3).dp, 3.dp))
        if (good) Text("有利", Modifier.align(Alignment.TopEnd).background(Gold).padding(horizontal = 2.dp), Cocoa, style = Small)
    }
}

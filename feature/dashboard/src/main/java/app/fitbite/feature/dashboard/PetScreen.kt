package app.fitbite.feature.dashboard

import app.fitbite.core.designsystem.component.ThinBar
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.OutfitStore
import app.fitbite.core.data.RewardStore
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.LinkRow
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.theme.HomeLayout
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.MascotMood
import app.fitbite.core.domain.PetCare
import app.fitbite.core.domain.PetGrowth
import app.fitbite.core.mascot.EggIdle
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.Coat
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit
import app.fitbite.core.model.nameIn
import app.fitbite.core.model.of
import app.fitbite.feature.health.HealthState
import kotlinx.coroutines.launch

/** 夥伴自己的頁面：互動、照顧、裝扮、換夥伴都在這裡，首頁只留一個入口。 */
@Composable
fun PetRoute(
    onBack: () -> Unit,
    onOpenBattle: () -> Unit,
    onOpenEgg: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val healthState = rememberHealthState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appearance = remember { AppearanceRepository.getInstance(context) }
    val rewards by remember { RewardStore.getInstance(context) }.state.collectAsStateWithLifecycle()
    val pixelPet by appearance.pixelPet.collectAsStateWithLifecycle(initialValue = true)
    Column(modifier = modifier.fillMaxSize()) {
        val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
        BackHeader(state?.mascot?.nameIn(outfit.coats).orEmpty(), onBack)
        state?.let {
            PetScreen(
                state = it,
                needs = petNeeds(it, healthState),
                onPet = viewModel::petMascot,
                onChooseMascot = viewModel::chooseMascot,
                onVisibleChange = viewModel::setMascotVisible,
                pixelPet = pixelPet,
                onPixelPetChange = { on -> scope.launch { appearance.setPixelPet(on) } },
                pets = rewards.pets,
                coats = rewards.coats,
                hats = rewards.hats,
                hasEgg = rewards.eggs.isNotEmpty(),
                onOpenBattle = onOpenBattle,
                onOpenEgg = onOpenEgg,
            )
        }
    }
}

internal fun petNeeds(state: DashboardUiState, health: HealthState?): List<PetCare.Need> = PetCare.needs(
    mealsLogged = state.mealsLogged,
    waterMl = state.waterMl,
    waterGoalMl = state.waterGoalMl,
    steps = (health as? HealthState.Connected)?.today?.steps,
)

/** 夥伴現在想說的話。 */
internal fun petMessage(mascot: Mascot, mood: MascotMood.Mood, needs: List<PetCare.Need>, hour: Int): String =
    if (mood.action == MascotAction.SLEEP || needs.isEmpty()) mood.message else PetCare.line(mascot.nameZh, needs, hour)

@Composable
fun PetScreen(
    state: DashboardUiState,
    needs: List<PetCare.Need>,
    onPet: () -> Unit = {},
    onChooseMascot: (Mascot) -> Unit = {},
    onVisibleChange: (Boolean) -> Unit = {},
    pixelPet: Boolean = true,
    onPixelPetChange: (Boolean) -> Unit = {},
    pets: List<Mascot> = Mascot.entries,
    coats: Set<Coat> = emptySet(),
    hats: Set<Outfit.Hat> = emptySet(),
    hasEgg: Boolean = false,
    onOpenBattle: () -> Unit = {},
    onOpenEgg: () -> Unit = {},
) {
    val mascot = state.mascot
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val wardrobe = remember { OutfitStore.getInstance(context) }
    val outfit by wardrobe.outfit.collectAsStateWithLifecycle()
    // 點角色可以看其他動作；換角色或時段改變時回到預設動作。
    var tappedAction by remember(mascot, state.mood.action) { mutableStateOf<MascotAction?>(null) }
    var petLine by remember(mascot) { mutableStateOf<String?>(null) }
    var dressing by rememberSaveable { mutableStateOf(false) }
    val name = mascot.nameIn(outfit.coats)
    val action = tappedAction ?: state.mood.action
    val bond = PetCare.bond(state.petDays)

    if (dressing) {
        WardrobeSheet(
            mascot = mascot,
            outfit = outfit,
            level = state.growth.level,
            hats = hats,
            onWear = wardrobe::wear,
            onDismiss = { dressing = false },
            pixelPet = pixelPet && LocalBrandPalette.current.layout == HomeLayout.BENTO,
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            MascotAnimation(
                mascot = mascot,
                action = action,
                outfit = outfit,
                modifier = Modifier
                    .size(220.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(onClickLabel = "換個動作") {
                        haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                        petLine = null
                        val all = MascotAction.entries
                        tappedAction = all[(all.indexOf(action) + 1) % all.size]
                    },
            )
            Text(
                text = petLine
                    ?: tappedAction?.let { "${name}正在${action.labelZh}。" }
                    ?: petMessage(mascot, state.mood, needs, state.hour),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PillButton(
                    text = if (state.pettedToday) "再摸一下" else "摸摸$name",
                    filled = true,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        tappedAction = MascotAction.CHEER
                        petLine = PetCare.petLine(DayClock.today().toEpochDay())
                        onPet()
                    },
                )
                PillButton(text = "裝扮", onClick = { dressing = true })
            }
        }

        GroupCard {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                if (needs.isNotEmpty()) PetNeedsRow(needs)
                GrowthLine(state.growth)
                Column {
                    Text("親密度：${bond.stage}", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = bond.toNext?.let { "摸摸 ${bond.days} 天，再 $it 天升一階" } ?: "摸摸 ${bond.days} 天，已經是最親的了",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.streakDays > 0) Text("連續記錄 ${state.streakDays} 天", style = MaterialTheme.typography.labelLarge)
            }
        }

        GroupCard { LinkRow(FitIcons.Trophy, "寵物對戰", "闖關、和朋友練習、買道具", onOpenBattle) }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel("換夥伴")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasEgg) {
                    item {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.surfaceContainer)
                                .clickable(onClick = onOpenEgg)
                                .padding(8.dp),
                        ) {
                            Image(painterResource(EggIdle.first().first), contentDescription = null, modifier = Modifier.size(60.dp))
                            Text("孵蛋", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                // 異色排在原本那隻後面，點了就換。
                items(pets.flatMap { pet -> listOf(pet to null) + coats.filter { it.pet == pet }.map { pet to it } }) { (option, coat) ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .background(
                                if (option == mascot && coat == outfit.coats.of(option)) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceContainer,
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                wardrobe.wear(outfit.with(option, coat))
                                onChooseMascot(option)
                            }
                            .padding(8.dp),
                    ) {
                        Image(
                            painter = painterResource(mascotPortrait(option, setOfNotNull(coat))),
                            contentDescription = null,
                            modifier = Modifier.size(60.dp),
                        )
                        Text(coat?.nameZh ?: option.nameZh, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("在首頁顯示$name", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = state.mascotVisible, onCheckedChange = onVisibleChange)
        }
        // 只有便當盒主題的首頁有寵物機。
        if (state.mascotVisible && LocalBrandPalette.current.layout == HomeLayout.BENTO) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("首頁寵物機裡的樣子")
                SegmentedSelector(
                    options = listOf(true to "像素", false to "毛絨"),
                    selected = pixelPet,
                    onSelect = onPixelPetChange,
                )
            }
        }
    }
}

@Composable
private fun GrowthLine(growth: PetGrowth.Level) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Lv.${growth.level}",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(8.dp))
        ThinBar(growth.fraction, Modifier.weight(1f), fill = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(
            text = growth.daysToNext?.let { "再記 $it 天升級" } ?: "最高等級",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 夥伴今天的三個小需求：飽飽、水水、動動（有連健康資料才有）。 */
@Composable
private fun PetNeedsRow(needs: List<PetCare.Need>, modifier: Modifier = Modifier) {
    val fill = LocalBrandPalette.current.heroRing
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        needs.forEach { need ->
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val icon = when (need.key) {
                        "meal" -> FitIcons.BowlFoodFill
                        "water" -> FitIcons.DropFill
                        else -> FitIcons.SneakerMoveFill
                    }
                    FitIcon(icon, Modifier.size(18.dp))
                    Text("${need.label}${if (need.done) " ✓" else ""}", style = MaterialTheme.typography.labelLarge)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(6.dp)) {
                    val r = CornerRadius(size.height / 2)
                    drawRoundRect(color = track, size = size, cornerRadius = r)
                    val w = size.width * need.fraction.coerceIn(0f, 1f)
                    if (w > 0f) drawRoundRect(color = fill, size = Size(w, size.height), cornerRadius = r)
                }
                Text(
                    text = need.detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

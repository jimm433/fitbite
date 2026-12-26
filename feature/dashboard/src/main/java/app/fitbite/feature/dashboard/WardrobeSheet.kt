package app.fitbite.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.Outfit

/** 夥伴的衣櫃：帽子、領巾顏色與道具，點了立刻換上。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WardrobeSheet(
    mascot: Mascot,
    outfit: Outfit,
    level: Int,
    onWear: (Outfit) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("${mascot.nameZh}的衣櫃", style = MaterialTheme.typography.headlineMedium)
            MascotAnimation(
                mascot = mascot,
                action = MascotAction.WAVE,
                outfit = outfit,
                modifier = Modifier.size(180.dp).align(Alignment.CenterHorizontally),
            )
            Choices("帽子", Outfit.Hat.entries, outfit.hat, level, { it.labelZh }, { it.level }) { onWear(outfit.copy(hat = it)) }
            Choices("領巾", Outfit.Scarf.entries, outfit.scarf, level, { it.labelZh }, { it.level }) { onWear(outfit.copy(scarf = it)) }
            Choices("道具", Outfit.Prop.entries, outfit.prop, level, { it.labelZh }, { it.level }) { onWear(outfit.copy(prop = it)) }
            Text(
                "現在是等級 $level。有記錄的日子越多，等級越高，跟吃多吃少沒有關係。睡覺和戴皇冠的時候會先把帽子拿下來。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> Choices(
    title: String,
    options: List<T>,
    selected: T,
    level: Int,
    label: (T) -> String,
    needs: (T) -> Int,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SectionLabel(title)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            options.forEach { option ->
                val unlocked = level >= needs(option)
                FilterChip(
                    selected = option == selected,
                    enabled = unlocked,
                    onClick = { onSelect(option) },
                    label = { Text(if (unlocked) label(option) else "${label(option)}（等級 ${needs(option)}）") },
                )
            }
        }
    }
}

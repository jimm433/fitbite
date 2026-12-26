package app.fitbite.feature.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.DietRepository
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.DietCheck
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.DietType
import app.fitbite.core.model.FoodTag
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 「我的 → 飲食偏好」：過敏原、飲食型態與不喜歡的食物。 */
@Composable
fun DietRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { DietRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var prefs by remember { mutableStateOf<DietPrefs?>(null) }
    var dislikes by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val saved = repository.prefs.first()
        dislikes = saved.dislikes.joinToString("、")
        prefs = saved
    }
    val current = prefs ?: return

    Column(modifier = modifier.fillMaxSize().imePadding()) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("飲食偏好", style = MaterialTheme.typography.headlineLarge)
                Text(
                    "推薦下一餐時會避開這些，搜尋到時也會提醒你。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel("飲食型態")
                SegmentedSelector(
                    options = DietType.entries.map { it to it.labelZh },
                    selected = current.type,
                    onSelect = { prefs = current.copy(type = it) },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                SectionLabel("過敏或不吃的（可多選）")
                ChipGroup(
                    options = FoodTag.entries.map { it to it.labelZh },
                    selected = current.avoid,
                    onToggle = { tag ->
                        prefs = current.copy(avoid = if (tag in current.avoid) current.avoid - tag else current.avoid + tag)
                    },
                )
            }
            OutlinedTextField(
                value = dislikes,
                onValueChange = { dislikes = it },
                label = { Text("不喜歡的食物") },
                placeholder = { Text("例如：苦瓜、茄子") },
                supportingText = { Text("用頓號或空格分開，名稱裡有這些字的就不推薦") },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                "成分是依常見做法和食物名稱判斷的，不能保證完全不含過敏原。有嚴重過敏時，請以店家說明或包裝標示為準。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PrimaryButton(
            text = "儲存",
            onClick = {
                scope.launch {
                    repository.save(current.copy(dislikes = DietCheck.parseDislikes(dislikes)))
                    onBack()
                }
            },
            modifier = Modifier.padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 16.dp),
        )
    }
}

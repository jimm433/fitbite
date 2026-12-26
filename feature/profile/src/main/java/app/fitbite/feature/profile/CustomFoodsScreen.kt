package app.fitbite.feature.profile

import app.fitbite.core.designsystem.component.BackHeader
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.fitbite.core.data.FavoriteRepository
import app.fitbite.core.data.FoodRepository
import app.fitbite.core.domain.Portion
import app.fitbite.core.model.Food
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** 「我的 → 自訂食物」：看自己新增過的食物，點一下修改，不要的可以刪掉。 */
@Composable
fun CustomFoodsRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** 修改食物的表單，和「記一筆」共用，由 App 放進來。 */
    editor: @Composable (food: Food, onDismiss: () -> Unit, onSave: (Food) -> Unit) -> Unit = { _, _, _ -> },
) {
    val context = LocalContext.current
    val foods = remember { FoodRepository.getInstance(context) }
    val favorites = remember { FavoriteRepository.getInstance(context) }
    val scope = rememberCoroutineScope()
    var version by remember { mutableIntStateOf(0) }
    var list by remember { mutableStateOf<List<Food>?>(null) }
    var editing by remember { mutableStateOf<Food?>(null) }
    var deleting by remember { mutableStateOf<Food?>(null) }
    LaunchedEffect(version) { list = foods.customFoods() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        BackHeader("自訂食物", onBack)
        Column(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            val items = list
            when {
                items == null -> Unit
                items.isEmpty() -> Text(
                    text = "還沒有自訂食物。按「＋」找不到想要的食物時，可以照包裝上的營養標示新增。",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                else -> Panel {
                    Column {
                        items.forEachIndexed { i, food ->
                            if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClickLabel = "修改") { editing = food }
                                    .padding(start = 20.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(food.nameZh, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = perServing(food),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { deleting = food }) {
                                    Icon(Icons.Filled.Close, contentDescription = "刪除 ${food.nameZh}")
                                }
                            }
                        }
                    }
                }
            }
            Text(
                text = "點食物可以修改。修改或刪除都不會影響已經記錄過的紀錄。",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    editing?.let { food ->
        editor(food, { editing = null }) { edited ->
            editing = null
            scope.launch {
                foods.saveCustom(edited)
                version++
            }
        }
    }

    deleting?.let { food ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("刪除「${food.nameZh}」？") },
            confirmButton = {
                TextButton(onClick = {
                    deleting = null
                    scope.launch {
                        foods.deleteCustom(food.id)
                        favorites.remove(food.id)
                        version++
                    }
                }) { Text("刪除") }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("取消") } },
        )
    }
}

/** 有一般份量就寫一份的熱量，和包裝上看到的數字一樣；沒有才寫每 100 g。 */
private fun perServing(food: Food): String {
    val grams = food.servingG ?: return "每 100 g ${food.kcalPer100g.roundToInt()} 大卡"
    return "${Portion.describe(food, grams)} ${Portion.kcalPerServing(food)} 大卡"
}

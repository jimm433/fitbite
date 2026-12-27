package app.fitbite.feature.diary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.TextBox
import app.fitbite.core.domain.BrandMenu
import app.fitbite.core.domain.DietCheck
import app.fitbite.core.domain.FoodBrand
import app.fitbite.core.domain.Portion
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food

private const val PAGE = 20

/** 選品牌、選分組，再按「＋」加品項；也可以直接打字找。[counts] 是食物 id → 幾份。 */
@Composable
internal fun BrandMenuPicker(foods: List<Food>, counts: Map<String, Int>, diet: DietPrefs, onCount: (Food, Int) -> Unit) {
    var brand by rememberSaveable { mutableStateOf(FoodBrand.SEVEN) }
    var group by rememberSaveable(brand) { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val searching = query.isNotBlank()
    val groups = remember(foods, brand) { BrandMenu.groups(foods, brand) }
    val shownGroup = group ?: groups.firstOrNull()
    val items = remember(foods, brand, shownGroup, query) {
        if (searching) BrandMenu.search(foods, query) else BrandMenu.items(foods, brand, shownGroup)
    }
    var limit by remember(brand, shownGroup, query) { mutableIntStateOf(PAGE) }

    TextBox(query, { query = it }, placeholder = "找品項，例如 711 起司熱狗")
    if (!searching) {
        ChipGroup(FoodBrand.entries.map { it to it.label }, setOf(brand), { brand = it }, maxColumns = 4)
        if (groups.size > 1) ChipGroup(groups.map { it to it }, setOfNotNull(shownGroup), { group = it }, maxColumns = 4)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (foods.isNotEmpty() && items.isEmpty()) {
            Text(
                "找不到「$query」。試試更短的字，或回上一頁自己新增。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items.take(limit).forEach { food ->
            MenuRow(food, if (searching) food.nameZh else FoodBrand.shortName(food), counts[food.id] ?: 0, DietCheck.warning(food, diet)) { onCount(food, it) }
        }
        if (items.size > limit) TextButton(onClick = { limit += PAGE * 2 }) { Text("再看更多（還有 ${items.size - limit} 項）") }
    }
    val sources = if (searching) items.take(limit).mapNotNull { FoodBrand.of(it) }.distinct() else listOf(brand)
    sources.forEach {
        Text(
            text = if (sources.size > 1) "${it.label}　${it.sourceNote}" else it.sourceNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun MenuRow(food: Food, name: String, count: Int, warning: String?, onCount: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.bodyLarge)
            Text(
                "${Portion.describe(food, Portion.defaultGrams(food))} · ${Portion.kcalPerServing(food)} 大卡",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (warning != null) Text(warning, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (count > 0) {
            OutlinedButton(onClick = { onCount(count - 1) }, modifier = Modifier.semantics { contentDescription = "$name 少一份" }) { Text("−") }
            Text(
                "$count",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 36.dp),
            )
        }
        OutlinedButton(
            onClick = { onCount((count + 1).coerceAtMost(20)) },
            modifier = Modifier.semantics { contentDescription = "$name 多一份" },
        ) { Text("+") }
    }
}

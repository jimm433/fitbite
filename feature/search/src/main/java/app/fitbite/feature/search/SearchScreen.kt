package app.fitbite.feature.search

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.domain.Portion
import app.fitbite.core.domain.BarcodeFood
import app.fitbite.core.data.BarcodeLookup
import androidx.activity.compose.rememberLauncherForActivityResult
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import app.fitbite.core.domain.DietCheck
import app.fitbite.core.domain.FoodFilter
import app.fitbite.core.domain.MealRoulette
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.designsystem.component.cardShadow
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SearchRoute(
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val isSimilar by viewModel.isSimilar.collectAsStateWithLifecycle()
    val diet by viewModel.diet.collectAsStateWithLifecycle()
    var selected by remember { mutableStateOf<RecentFood?>(null) }
    var creating by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var scanning by remember { mutableStateOf(false) }
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val code = result.contents?.trim() ?: return@rememberLauncherForActivityResult
        if (!BarcodeFood.isProductCode(code)) {
            scope.launch { snackbar.showSnackbar("這不是商品條碼，請掃包裝上的條碼") }
            return@rememberLauncherForActivityResult
        }
        scanning = true
        viewModel.lookupBarcode(code) { r ->
            scanning = false
            when (r) {
                is BarcodeLookup.Result.Found -> selected = RecentFood(r.food, Portion.defaultGrams(r.food))
                BarcodeLookup.Result.NotFound -> {
                    creating = true
                    scope.launch { snackbar.showSnackbar("資料庫裡還沒有這個商品，照包裝上的營養標示填一次就好") }
                }
                BarcodeLookup.Result.Offline -> scope.launch { snackbar.showSnackbar("連不上網路，等等再掃一次") }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        SearchScreen(
            query = query,
            results = results,
            onQueryChange = viewModel::onQueryChange,
            onFoodClick = {
                viewModel.onResultPicked()
                selected = RecentFood(it, Portion.defaultGrams(it))
            },
            recent = recent,
            favorites = favorites,
            onRecentClick = { selected = it },
            onCreateCustom = { creating = true },
            onScan = { if (!scanning) scanner.launch(barcodeScanOptions()) },
            scanning = scanning,
            diet = diet,
            filters = filters,
            onToggleFilter = viewModel::toggleFilter,
            history = history,
            onClearHistory = viewModel::clearHistory,
            isSimilar = isSimilar,
        )
        SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp))
    }

    if (creating) {
        CustomFoodSheet(
            initialName = query,
            onDismiss = { creating = false },
            onSave = { food, grams ->
                creating = false
                viewModel.saveCustom(food, grams) { selected = it }
            },
        )
    }

    selected?.let { pick ->
        val food = pick.food
        AddFoodSheet(
            food = food,
            initialGrams = pick.lastGrams,
            dietWarning = DietCheck.warning(food, diet),
            isFavorite = favorites.any { it.food.id == food.id },
            onFavoriteChange = { fav, grams ->
                viewModel.setFavorite(food, grams, fav)
                scope.launch { snackbar.showSnackbar(if (fav) "已收藏 ${food.nameZh}（${grams.roundToInt()} g）" else "已取消收藏") }
            },
            onDismiss = { selected = null },
            onAdd = { grams, meal, price ->
                viewModel.addToDiary(food, grams, meal, price)
                selected = null
                scope.launch { snackbar.showSnackbar("已把 ${food.nameZh} 加入${meal.labelZh}") }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    results: List<Food>,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onFoodClick: (Food) -> Unit = {},
    recent: List<RecentFood> = emptyList(),
    favorites: List<RecentFood> = emptyList(),
    onRecentClick: (RecentFood) -> Unit = {},
    onCreateCustom: () -> Unit = {},
    onScan: () -> Unit = {},
    scanning: Boolean = false,
    diet: DietPrefs = DietPrefs(),
    filters: Set<FoodFilter> = emptySet(),
    onToggleFilter: (FoodFilter) -> Unit = {},
    history: List<String> = emptyList(),
    onClearHistory: () -> Unit = {},
    /** 結果是打錯字猜的。 */
    isSimilar: Boolean = false,
) {
    Column(modifier = modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "搜尋食物", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.weight(1f))
            PillButton(text = if (scanning) "查詢中…" else "📷 掃條碼", onClick = onScan)
        }
        SearchField(
            query = query,
            onQueryChange = onQueryChange,
            modifier = Modifier.padding(top = 16.dp, bottom = 12.dp),
        )
        if (query.isNotBlank()) {
            ChipGroup(
                options = FoodFilter.entries.map { it to it.labelZh },
                selected = filters,
                onToggle = onToggleFilter,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        } else if (history.isNotEmpty()) {
            SearchHistoryRow(history, onPick = onQueryChange, onClear = onClearHistory)
        }
        when {
            query.isBlank() && (recent.isNotEmpty() || favorites.isNotEmpty()) -> LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
            ) {
                item {
                    var last by remember { mutableStateOf<RecentFood?>(null) }
                    PillButton(
                        text = "🎲 不知道吃什麼？幫我挑一個",
                        onClick = {
                            MealRoulette.pick((favorites + recent).distinctBy { it.food.id }.filter { DietCheck.allowed(it.food, diet) }, last)?.let {
                                last = it
                                onRecentClick(it)
                            }
                        },
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (favorites.isNotEmpty()) {
                    item { ListLabel("收藏") }
                    items(favorites, key = { "fav-" + it.food.id }) { r ->
                        FoodRow(r.food, onClick = { onRecentClick(r) }, lastGrams = r.lastGrams, gramsPrefix = "常用", warning = DietCheck.warning(r.food, diet))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                if (recent.isNotEmpty()) item {
                    Text(
                        text = "最近吃過",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    )
                }
                items(recent, key = { "recent-" + it.food.id }) { r ->
                    FoodRow(r.food, onClick = { onRecentClick(r) }, lastGrams = r.lastGrams, warning = DietCheck.warning(r.food, diet))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
            query.isBlank() -> Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                MascotHint(
                    action = MascotAction.MEAL,
                    title = "今天想吃什麼？",
                    body = "輸入食物名稱就能查熱量，也可以先點下面常吃的。",
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QUICK_PICKS.forEach { PillButton(text = it, onClick = { onQueryChange(it) }) }
                }
                Hint("外食、便當、早餐店這類常見餐點以一般份量估算（例如 1 碗、1 個）；食材以每 100 公克計，資料來自衛福部食藥署食品營養成分資料庫。包裝食品可以按右上角掃條碼。")
            }
            results.isEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MascotHint(
                    action = MascotAction.WAVE,
                    title = if (filters.isEmpty()) "找不到「$query」" else "篩選後沒有「$query」",
                    body = if (filters.isNotEmpty()) "把上面的篩選關掉再試試。" else "試試更短的關鍵字，例如「雞肉」；包裝食品可以掃條碼，或自己新增一個。",
                )
                PillButton(text = "新增自訂食物「$query」", onClick = onCreateCustom, filled = true)
            }
            else -> LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                if (isSimilar) item { ListLabel("沒有「$query」，你是不是要找：") }
                items(results, key = { it.id }) { food ->
                    FoodRow(food, onClick = { onFoodClick(food) }, warning = DietCheck.warning(food, diet))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                item {
                    TextButton(onClick = onCreateCustom, modifier = Modifier.padding(top = 8.dp)) {
                        Text("找不到想要的？新增自訂食物")
                    }
                }
            }
        }
    }
}

/** 最近搜尋過的關鍵字，可以左右滑。 */
@Composable
private fun SearchHistoryRow(history: List<String>, onPick: (String) -> Unit, onClear: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 8.dp)) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            history.forEach { PillButton(text = it, onClick = { onPick(it) }) }
        }
        TextButton(onClick = onClear) { Text("清除") }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .cardShadow(androidx.compose.foundation.shape.CircleShape)
                    .background(MaterialTheme.colorScheme.surface, androidx.compose.foundation.shape.CircleShape)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("雞胸肉、地瓜、無糖豆漿", style = MaterialTheme.typography.bodyLarge, color = muted)
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Clear, contentDescription = "清除", tint = muted)
                    }
                }
            }
        },
    )
}

@Composable
private fun FoodRow(
    food: Food,
    onClick: () -> Unit,
    lastGrams: Double? = null,
    gramsPrefix: String = "上次",
    warning: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "加入紀錄", onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = food.nameZh, style = MaterialTheme.typography.titleMedium)
            val sub = listOfNotNull(
                lastGrams?.let { "$gramsPrefix ${Portion.describe(food, it)}" },
                food.alias.takeIf { it.isNotBlank() && it != food.nameZh },
                food.category.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (sub.isNotEmpty()) {
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "蛋白質 ${food.proteinG.fmt()} · 碳水 ${food.carbG.fmt()} · 脂肪 ${food.fatG.fmt()}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (warning != null) {
                Text(text = "⚠️ $warning", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            val perServing = Portion.kcalPerServing(food)
            Text(text = "${perServing ?: food.kcalPer100g.roundToInt()}", style = MaterialTheme.typography.titleLarge)
            Text(
                text = if (perServing != null) "大卡／1 ${food.servingUnit}" else "大卡／100 g",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ListLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
    )
}

private val QUICK_PICKS = listOf("滷肉飯", "雞腿飯", "牛肉麵", "水餃", "蛋餅", "白飯", "茶葉蛋", "地瓜", "香蕉", "燙青菜")

@Composable
private fun MascotHint(action: MascotAction, title: String, body: String) {
    val brand = LocalBrandPalette.current
    val shape = MaterialTheme.shapes.extraLarge
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow(shape)
            .heroBackground(shape)
            .padding(16.dp),
    ) {
        MascotAnimation(Mascot.KAKA, action, modifier = Modifier.size(80.dp))
        Spacer(Modifier.width(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = brand.onHero)
            Text(body, style = MaterialTheme.typography.bodySmall, color = brand.inkSoft)
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun Double?.fmt(): String = if (this == null) "—" else "${"%.1f".format(this).removeSuffix(".0")} g"

private fun barcodeScanOptions(): ScanOptions = ScanOptions()
    .setDesiredBarcodeFormats(ScanOptions.EAN_13, ScanOptions.EAN_8, ScanOptions.UPC_A)
    .setPrompt("對準包裝上的條碼")
    .setBeepEnabled(false)
    .setOrientationLocked(false)

package app.fitbite.feature.search

import androidx.compose.foundation.verticalScroll
import app.fitbite.core.designsystem.component.PillGrid
import app.fitbite.core.designsystem.component.NoticeHost
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.data.BarcodeLookup
import app.fitbite.core.designsystem.component.AddButton
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.ChipGroup
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.domain.BarcodeFood
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.DietCheck
import app.fitbite.core.domain.FoodFilter
import app.fitbite.core.domain.MealRoulette
import app.fitbite.core.domain.Portion
import app.fitbite.core.mascot.MascotAnimation
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.DietPrefs
import app.fitbite.core.model.Food
import app.fitbite.core.model.FoodSource
import app.fitbite.core.model.Mascot
import app.fitbite.core.model.MascotAction
import app.fitbite.core.model.MealType
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import java.time.LocalDate
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
fun SearchRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** 要記到哪一餐；沒指定就看現在幾點。 */
    initialMeal: MealType? = null,
    /** 要記到哪一天。 */
    day: LocalDate = DayClock.today(),
    /** 搜尋以外的快速記錄方式（外食、手搖飲、輸入熱量、常用組合）。 */
    quickWays: @Composable (meal: MealType, onMessage: (message: String, undo: (() -> Unit)?) -> Unit) -> Unit = { _, _ -> },
    viewModel: SearchViewModel = viewModel(factory = SearchViewModel.Factory),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val results by viewModel.results.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val recentQuick by viewModel.recentQuick.collectAsStateWithLifecycle()
    val searching by viewModel.searching.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val isSimilar by viewModel.isSimilar.collectAsStateWithLifecycle()
    val diet by viewModel.diet.collectAsStateWithLifecycle()
    // 停在這頁時又從提醒點進來，餐別要換成提醒的那一餐。
    var meal by rememberSaveable(initialMeal) { mutableStateOf(initialMeal ?: DiaryMath.defaultMealType(DayClock.routineHour())) }
    var selected by remember { mutableStateOf<RecentFood?>(null) }
    var creating by remember { mutableStateOf(false) }
    // 掃了但查不到的條碼：自己填好後記在這個條碼上，下次掃就認得。
    var newBarcode by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<RecentFood?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // 加好後可以復原，按錯不用跑去日記刪。
    val onAdded: (String, MealType, Long) -> Unit = { name, chosen, id ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar("已把 $name 加入${chosen.labelZh}", actionLabel = "復原", duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) viewModel.undoAdd(id)
        }
    }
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
                    newBarcode = code
                    creating = true
                    scope.launch { snackbar.showSnackbar("資料庫裡還沒有這個商品，照包裝上的營養標示填一次，下次掃就認得") }
                }
                BarcodeLookup.Result.Offline -> scope.launch { snackbar.showSnackbar("連不上網路，等等再掃一次") }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().imePadding()) {
        SearchScreen(
            onBack = onBack,
            meal = meal,
            onMealChange = { meal = it },
            dayLabel = if (day == DayClock.today()) null else "${day.monthValue} 月 ${day.dayOfMonth} 日",
            quickWays = {
                quickWays(meal) { message, undo ->
                    scope.launch {
                        snackbar.currentSnackbarData?.dismiss()
                        val result = snackbar.showSnackbar(message, actionLabel = if (undo != null) "復原" else null, duration = SnackbarDuration.Short)
                        if (result == SnackbarResult.ActionPerformed) undo?.invoke()
                    }
                }
            },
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
            onRepeat = { r ->
                viewModel.addToDiary(r.food, r.lastGrams, meal, r.lastPrice, day, r.lastNutrients) { onAdded(r.food.nameZh, meal, it) }
            },
            recentQuick = recentQuick,
            onRepeatQuick = { e -> viewModel.repeatQuick(e, meal, day) { onAdded(e.name, meal, it) } },
            searching = searching,
            onCreateCustom = {
                newBarcode = null
                creating = true
            },
            onScan = { if (!scanning) scanner.launch(barcodeScanOptions()) },
            scanning = scanning,
            diet = diet,
            filters = filters,
            onToggleFilter = viewModel::toggleFilter,
            history = history,
            onClearHistory = viewModel::clearHistory,
            isSimilar = isSimilar,
        )
        NoticeHost(snackbar)
    }

    if (creating) {
        CustomFoodSheet(
            initialName = query,
            onDismiss = { creating = false },
            onSave = { food, grams ->
                creating = false
                viewModel.saveCustom(food.copy(id = newBarcode?.let(BarcodeFood::idFor).orEmpty()), grams) { selected = it }
            },
        )
    }

    editing?.let { pick ->
        CustomFoodSheet(
            initialName = pick.food.nameZh,
            editing = pick.food,
            onDismiss = {
                editing = null
                selected = pick
            },
            onSave = { food, grams ->
                editing = null
                viewModel.saveCustom(food, grams) { selected = it.copy(lastPrice = pick.lastPrice) }
            },
        )
    }

    selected?.let { pick ->
        val food = pick.food
        AddFoodSheet(
            food = food,
            initialGrams = pick.lastGrams,
            initialMeal = meal,
            initialPrice = pick.lastPrice,
            dietWarning = DietCheck.warning(food, diet),
            isFavorite = favorites.any { it.food.id == food.id },
            onFavoriteChange = { fav, grams ->
                viewModel.setFavorite(food, grams, fav)
                scope.launch { snackbar.showSnackbar(if (fav) "已收藏 ${food.nameZh}（${Portion.describe(food, grams)}）" else "已取消收藏") }
            },
            onEdit = if (food.source == FoodSource.USER) {
                {
                    selected = null
                    editing = pick
                }
            } else {
                null
            },
            onDismiss = { selected = null },
            initialNutrients = pick.lastNutrients,
            onAdd = { grams, chosenMeal, price, filled ->
                viewModel.addToDiary(food, grams, chosenMeal, price, day, filled) { onAdded(food.nameZh, chosenMeal, it) }
                selected = null
                // 同一餐常常不只一樣：留在這頁，清掉關鍵字接著找下一樣。
                viewModel.onQueryChange("")
            },
        )
    }
}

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
    /** 照上次的份量直接再記一次。 */
    onRepeat: (RecentFood) -> Unit = {},
    recentQuick: List<DiaryEntry> = emptyList(),
    onRepeatQuick: (DiaryEntry) -> Unit = {},
    /** 還在找，先不要說找不到。 */
    searching: Boolean = false,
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
    onBack: () -> Unit = {},
    meal: MealType = MealType.LUNCH,
    onMealChange: (MealType) -> Unit = {},
    /** 記到過去某一天時，標題要說清楚是哪天。 */
    dayLabel: String? = null,
    quickWays: @Composable () -> Unit = {},
) {
    BackHandler(enabled = query.isNotEmpty()) { onQueryChange("") }
    val eaten = remember(recent, recentQuick, favorites) { Eaten.merge(recent, recentQuick, favorites) }
    Column(modifier = modifier.fillMaxSize()) {
        BackHeader(title = if (dayLabel == null) "記一筆" else "記到 $dayLabel", onBack = onBack) {
            MealPicker(meal, onMealChange)
        }
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            SearchField(
                query = query,
                onQueryChange = onQueryChange,
                onScan = onScan,
                scanning = scanning,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            if (query.isBlank()) Box(modifier = Modifier.padding(bottom = 12.dp)) { quickWays() }
            if (query.isNotBlank()) {
                ChipGroup(
                    options = FoodFilter.entries.map { it to it.labelZh },
                    selected = filters,
                    onToggle = onToggleFilter,
                    maxColumns = 5,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            } else if (history.isNotEmpty()) {
                SearchHistoryRow(history, onPick = onQueryChange, onClear = onClearHistory)
            }
            when {
                query.isBlank() && (recent.isNotEmpty() || favorites.isNotEmpty() || recentQuick.isNotEmpty()) -> LazyColumn(
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    if (recent.isNotEmpty() || favorites.isNotEmpty()) item {
                        var last by remember { mutableStateOf<RecentFood?>(null) }
                        PillButton(
                            text = "不知道吃什麼？幫我挑一個",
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
                            RecentFoodRow(r, "常用", DietCheck.warning(r.food, diet), onClick = { onRecentClick(r) }, onRepeat = { onRepeat(r) })
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    if (eaten.isNotEmpty()) item { ListLabel("最近吃過，按＋照上次的份量再記一次") }
                    items(eaten, key = { it.key }) { row ->
                        when (row) {
                            is Eaten.FromFood -> RecentFoodRow(
                                row.recent, "上次", DietCheck.warning(row.recent.food, diet),
                                onClick = { onRecentClick(row.recent) },
                                onRepeat = { onRepeat(row.recent) },
                            )
                            is Eaten.Quick -> RepeatRow(row.entry.name, "自己記的", row.entry.kcal, null, onClick = null) { onRepeatQuick(row.entry) }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
                query.isBlank() -> Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    MascotHint(
                        action = MascotAction.MEAL,
                        title = "今天想吃什麼？",
                        body = "輸入食物名稱，或點下面常吃的。",
                    )
                    PillGrid(QUICK_PICKS, onClick = { onQueryChange(QUICK_PICKS[it]) })
                    Hint("超商、速食店的品項用店家公布的熱量，其他外食是一般估算，食材來自衛福部食藥署。")
                }
                results.isEmpty() && searching -> Unit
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
}

/** 右上角的餐別，點了可以改。 */
@Composable
private fun MealPicker(meal: MealType, onChange: (MealType) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        PillButton(text = "${meal.labelZh} ▾", onClick = { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            MealType.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option.labelZh) },
                    leadingIcon = { FitIcon(FitIcons.of(option)) },
                    onClick = {
                        onChange(option)
                        open = false
                    },
                )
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
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onScan: () -> Unit,
    scanning: Boolean,
    modifier: Modifier = Modifier,
) {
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
                        Text("找食物，例如牛肉麵", style = MaterialTheme.typography.bodyLarge, color = muted)
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Clear, contentDescription = "清除", tint = muted)
                    }
                } else {
                    IconButton(onClick = onScan, enabled = !scanning) {
                        if (scanning) CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        else FitIcon(FitIcons.Barcode, description = "掃條碼", tint = onSurface)
                    }
                }
            }
        },
    )
}

@Composable
private fun FoodRow(food: Food, onClick: () -> Unit, warning: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "加入紀錄", onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = food.nameZh, style = MaterialTheme.typography.titleMedium)
            val sub = listOfNotNull(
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
                Text(text = warning, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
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

/** 「最近吃過」的一列：資料庫的食物，或自己手動記的。 */
private sealed interface Eaten {
    val key: String
    val at: Long

    data class FromFood(val recent: RecentFood) : Eaten {
        override val key get() = "recent-" + recent.food.id
        override val at get() = recent.lastAt
    }

    data class Quick(val entry: DiaryEntry) : Eaten {
        override val key get() = "quick-" + entry.name
        override val at get() = entry.createdAtMillis
    }

    companion object {
        /** 兩種混在一起，最近的在前；收藏的已經列在上面，不再重複。 */
        fun merge(foods: List<RecentFood>, quick: List<DiaryEntry>, favorites: List<RecentFood>): List<Eaten> {
            val listed = favorites.map { it.food.id }.toSet()
            return (foods.filter { it.food.id !in listed }.map(::FromFood) + quick.map(::Quick)).sortedByDescending { it.at }
        }
    }
}

@Composable
private fun RecentFoodRow(recent: RecentFood, prefix: String, warning: String?, onClick: () -> Unit, onRepeat: () -> Unit) = RepeatRow(
    name = recent.food.nameZh,
    detail = "$prefix ${Portion.describe(recent.food, recent.lastGrams)}",
    kcal = recent.food.kcalPer100g * recent.lastGrams / 100,
    warning = warning,
    onClick = onClick,
    onRepeat = onRepeat,
)

/** 吃過的一列：熱量是上次那個份量的，右邊「＋」一按就記好；點其他地方可以改份量。 */
@Composable
private fun RepeatRow(name: String, detail: String, kcal: Double, warning: String?, onClick: (() -> Unit)?, onRepeat: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClickLabel = "改份量再加", onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = name, style = MaterialTheme.typography.titleMedium)
            Text(text = detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (warning != null) {
                Text(text = warning, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(text = "${kcal.roundToInt()}", style = MaterialTheme.typography.titleLarge)
            Text(text = "大卡", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        AddButton("再記一次 $name", onRepeat, filled = false)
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
            Text(body, style = MaterialTheme.typography.bodySmall, color = brand.onHero.copy(alpha = 0.78f))
        }
    }
}

@Composable
private fun Hint(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

private fun Double?.fmt(): String = if (this == null) "—" else "${"%.1f".format(this).removeSuffix(".0")} g"

private fun barcodeScanOptions(): ScanOptions = ScanOptions()
    .setDesiredBarcodeFormats(ScanOptions.EAN_13, ScanOptions.EAN_8, ScanOptions.UPC_A)
    .setPrompt("對準包裝上的條碼")
    .setBeepEnabled(false)
    .setOrientationLocked(false)

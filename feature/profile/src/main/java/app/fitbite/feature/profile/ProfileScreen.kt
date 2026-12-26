package app.fitbite.feature.profile

import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import java.time.format.DateTimeFormatter
import java.time.LocalTime
import app.fitbite.core.model.MealType
import app.fitbite.core.domain.ReminderSchedule
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.RadioButton
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.ThemeMode
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.GroupCard
import app.fitbite.core.designsystem.component.LinkRow
import app.fitbite.core.designsystem.component.RowDivider
import app.fitbite.core.designsystem.component.SectionLabel
import androidx.compose.foundation.layout.navigationBarsPadding
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import app.fitbite.core.mascot.mascotPortrait
import app.fitbite.core.model.ActivityLevel
import app.fitbite.core.model.GoalType
import app.fitbite.core.model.Sex

/** 「我的」分成一個總覽和四個子頁，每頁只放同一類的東西。 */
enum class ProfileSection(val title: String) {
    HUB("我的"),
    BODY("身體與目標"),
    FOOD("飲食偏好"),
    REMINDERS("提醒"),
    SETTINGS("設定"),
}

@Composable
fun ProfileRoute(
    section: ProfileSection = ProfileSection.HUB,
    onBack: () -> Unit = {},
    onOpenSection: (ProfileSection) -> Unit = {},
    onOpenPet: () -> Unit = {},
    onEditBody: () -> Unit = {},
    onOpenWeight: () -> Unit = {},
    onOpenHealthSync: () -> Unit = {},
    onOpenCustomFoods: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onOpenDiet: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
    onOpenPlanner: () -> Unit = {},
    onOpenPhotos: () -> Unit = {},
    onOpenRoutine: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ProfileViewModel = viewModel(factory = ProfileViewModel.Factory),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val appearance = remember { AppearanceRepository.getInstance(context) }
    val themeMode by appearance.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val widgetPrivacy by appearance.widgetPrivacy.collectAsStateWithLifecycle(initialValue = false)
    val styleName by appearance.brandStyle.collectAsStateWithLifecycle(initialValue = null)
    val brandStyle = BrandStyle.entries.firstOrNull { it.name == styleName } ?: BrandStyle.WARM
    val dietSummary by remember { DietRepository.getInstance(context).prefs.map { it.summary } }
        .collectAsStateWithLifecycle(initialValue = "")
    val scope = rememberCoroutineScope()
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setRemindersOn(granted)
    }
    val waterPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setWaterRemindersOn(granted)
    }
    val weeklyPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        viewModel.setWeeklyRecapOn(granted)
    }
    val needsNotificationPermission: () -> Boolean = {
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    }
    state?.let {
        ProfileScreen(
            state = it,
            section = section,
            onBack = onBack,
            onOpenSection = onOpenSection,
            onOpenPet = onOpenPet,
            onEditBody = onEditBody,
            onOpenWeight = onOpenWeight,
            onOpenHealthSync = onOpenHealthSync,
            onOpenCustomFoods = onOpenCustomFoods,
            onOpenBadges = onOpenBadges,
            onOpenDiet = onOpenDiet,
            onOpenNotifications = onOpenNotifications,
            onOpenPlanner = onOpenPlanner,
            onOpenPhotos = onOpenPhotos,
            onOpenRoutine = onOpenRoutine,
            widgetPrivacy = widgetPrivacy,
            onWidgetPrivacyChange = { on -> scope.launch { appearance.setWidgetPrivacy(on) } },
            dietSummary = dietSummary,
            themeMode = themeMode,
            onThemeModeChange = { mode -> scope.launch { appearance.setThemeMode(mode) } },
            brandStyle = brandStyle,
            onBrandStyleChange = { style -> scope.launch { appearance.setBrandStyle(style.name) } },
            onMascotVisibleChange = viewModel::setMascotVisible,
            onReminderTimeChange = viewModel::setReminderTime,
            onRemindersChange = { on ->
                val needsPermission = on && Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
                if (needsPermission) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setRemindersOn(on)
                }
            },
            onWaterRemindersChange = { on ->
                if (on && needsNotificationPermission()) {
                    waterPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setWaterRemindersOn(on)
                }
            },
            onWeeklyRecapChange = { on ->
                if (on && needsNotificationPermission()) {
                    weeklyPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.setWeeklyRecapOn(on)
                }
            },
            modifier = modifier,
        )
    }
}

@Composable
fun ProfileScreen(
    state: ProfileUiState,
    section: ProfileSection,
    onBack: () -> Unit,
    onOpenSection: (ProfileSection) -> Unit,
    onOpenPet: () -> Unit,
    onEditBody: () -> Unit,
    onMascotVisibleChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    onRemindersChange: (Boolean) -> Unit = {},
    onWaterRemindersChange: (Boolean) -> Unit = {},
    onWeeklyRecapChange: (Boolean) -> Unit = {},
    onReminderTimeChange: (MealType, LocalTime) -> Unit = { _, _ -> },
    onOpenWeight: () -> Unit = {},
    onOpenHealthSync: () -> Unit = {},
    onOpenCustomFoods: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onOpenDiet: () -> Unit = {},
    dietSummary: String = "",
    onOpenNotifications: () -> Unit = {},
    onOpenPlanner: () -> Unit = {},
    onOpenPhotos: () -> Unit = {},
    onOpenRoutine: () -> Unit = {},
    widgetPrivacy: Boolean = false,
    onWidgetPrivacyChange: (Boolean) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    brandStyle: BrandStyle = BrandStyle.WARM,
    onBrandStyleChange: (BrandStyle) -> Unit = {},
) {
    val s = state.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingMeal by remember { mutableStateOf<MealType?>(null) }
    var choosingTheme by remember { mutableStateOf(false) }
    if (choosingTheme) {
        AlertDialog(
            onDismissRequest = { choosingTheme = false },
            title = { Text("外觀") },
            text = {
                Column {
                    SectionLabel("風格")
                    BrandStyle.entries.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onBrandStyleChange(style) }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = style == brandStyle, onClick = null)
                            Text(style.label, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                    SectionLabel("深淺色", modifier = Modifier.padding(top = 8.dp))
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeModeChange(mode)
                                    choosingTheme = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = mode == themeMode, onClick = null)
                            Text(mode.label, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosingTheme = false }) { Text("關閉") } },
        )
    }
    editingMeal?.let { meal ->
        ReminderTimeDialog(
            meal = meal,
            initial = state.reminderTimes[meal] ?: ReminderSchedule.defaultTimes.getValue(meal),
            onDismiss = { editingMeal = null },
            onConfirm = {
                onReminderTimeChange(meal, it)
                editingMeal = null
            },
        )
    }
    Column(modifier = modifier.fillMaxSize()) {
        if (section != ProfileSection.HUB) BackHeader(section.title, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = if (section == ProfileSection.HUB) 16.dp else 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (section) {
                ProfileSection.HUB -> Hub(state, dietSummary, onOpenSection, onOpenPet, onOpenPlanner, onOpenBadges)
                ProfileSection.BODY -> {
                    TargetCard(state)
                    Panel {
                        Column {
                            NavRow(
                                title = "身體資料",
                                value = "${if (s.sex == Sex.MALE) "男" else "女"} · ${state.age} 歲 · ${s.heightCm.clean()} cm · ${s.weightKg.clean()} kg",
                                onClick = onEditBody,
                            )
                            Divider()
                            NavRow(title = "活動量", value = activityLabel(s.activityLevel), onClick = onEditBody)
                            Divider()
                            NavRow(title = "目標", value = goalLabel(s.goalType, s.weightGoalRestricted), onClick = onEditBody)
                        }
                    }
                    Panel {
                        Column {
                            NavRow(title = "體重紀錄", value = "記錄體重、看趨勢", onClick = onOpenWeight)
                            Divider()
                            NavRow(title = "身體照片", value = "只存在這支手機，看得出體重看不到的變化", onClick = onOpenPhotos)
                            Divider()
                            NavRow(title = "健康資料同步", value = "Samsung Health／Health Connect", onClick = onOpenHealthSync)
                        }
                    }
                }
                ProfileSection.FOOD -> Panel {
                    Column {
                        NavRow(
                            title = "過敏原與不吃的食物",
                            value = dietSummary.ifEmpty { "過敏原、素食、不喜歡的食物" },
                            onClick = onOpenDiet,
                        )
                        Divider()
                        NavRow(title = "自訂食物", value = "查看或刪除自己新增的食物", onClick = onOpenCustomFoods)
                    }
                }
                ProfileSection.REMINDERS -> Panel {
                    Column {
                        SwitchRow(
                            title = "用餐提醒",
                            description = "那一餐還沒記錄才提醒",
                            checked = state.remindersOn,
                            onCheckedChange = onRemindersChange,
                        )
                        if (state.remindersOn) {
                            ReminderSchedule.meals.forEach { meal ->
                                Divider()
                                NavRow(
                                    title = "${meal.labelZh}提醒",
                                    value = state.reminderTimes[meal]?.format(TIME_FORMAT).orEmpty(),
                                    onClick = { editingMeal = meal },
                                )
                            }
                        }
                        Divider()
                        SwitchRow(
                            title = "喝水提醒",
                            description = "9:00～21:00 之間，喝水進度落後才提醒",
                            checked = state.waterRemindersOn,
                            onCheckedChange = onWaterRemindersChange,
                        )
                        Divider()
                        SwitchRow(
                            title = "一週回顧",
                            description = "週日晚上回顧這週記錄與喝水的天數",
                            checked = state.weeklyRecapOn,
                            onCheckedChange = onWeeklyRecapChange,
                        )
                        Divider()
                        NavRow(title = "通知規則", value = "安靜時段、每天最多幾則、量體重提醒", onClick = onOpenNotifications)
                        Divider()
                        NavRow(title = "作息與旅行", value = "夜班換日時間、旅行模式", onClick = onOpenRoutine)
                    }
                }
                ProfileSection.SETTINGS -> {
                    SectionLabel("外觀與隱私")
                    Panel {
                        Column {
                            AppLockRow()
                            Divider()
                            SwitchRow(
                                title = "小工具隱私模式",
                                description = "桌面小工具不顯示熱量數字",
                                checked = widgetPrivacy,
                                onCheckedChange = onWidgetPrivacyChange,
                            )
                            Divider()
                            SwitchRow(
                                title = "在首頁顯示夥伴",
                                description = "目前的夥伴：${state.mascot.mascot.nameZh}，點「我的」最上面可以換",
                                checked = state.mascot.visible,
                                onCheckedChange = onMascotVisibleChange,
                            )
                            Divider()
                            NavRow(title = "外觀", value = "${brandStyle.label} · ${themeMode.label}", onClick = { choosingTheme = true })
                        }
                    }
                    SectionLabel("資料")
                    Panel {
                        Column {
                            PdfReportRow()
                            Divider()
                            NavRow(
                                title = "匯出紀錄（CSV）",
                                value = "飲食與體重，可用 Excel 開啟",
                                onClick = {
                                    scope.launch {
                                        runCatching { DiaryExport.shareIntent(context) }
                                            .onSuccess { context.startActivity(it) }
                                    }
                                },
                            )
                            Divider()
                            BackupRows(divider = { Divider() })
                            Divider()
                            EraseRow()
                        }
                    }
                    SectionLabel("關於")
                    val versionName = remember {
                        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
                    }
                    val uriHandler = LocalUriHandler.current
                    Panel {
                        Column {
                            NavRow(
                                title = "更新 App",
                                value = "目前版本 ${versionName ?: "—"}，點這裡下載最新版",
                                onClick = { uriHandler.openUri(LATEST_APK_URL) },
                            )
                            Divider()
                            PrivacyRow()
                            Divider()
                            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(text = "資料都存在這支手機，記得偶爾備份", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    text = "食物營養資料來自衛福部食藥署「食品營養成分資料庫」（政府資料開放授權條款第 1 版）。字型為 Noto Sans TC（SIL OFL），圖示為 Phosphor Icons（MIT）。",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 「我的」總覽：夥伴、兩個最常看的數字、六個分類。 */
@Composable
private fun Hub(
    state: ProfileUiState,
    dietSummary: String,
    onOpenSection: (ProfileSection) -> Unit,
    onOpenPet: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenBadges: () -> Unit,
) {
    val s = state.settings
    val mascot = state.mascot.mascot
    Text(ProfileSection.HUB.title, style = MaterialTheme.typography.headlineLarge)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .cardShadow()
            .heroBackground(MaterialTheme.shapes.large)
            .clip(MaterialTheme.shapes.large)
            .clickable(onClickLabel = "看${mascot.nameZh}", onClick = onOpenPet)
            .padding(16.dp),
    ) {
        Image(painter = painterResource(mascotPortrait(mascot)), contentDescription = null, modifier = Modifier.size(84.dp))
        Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(mascot.nameZh, style = MaterialTheme.typography.titleLarge)
            Text(
                "照顧、裝扮、換夥伴",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        FitIcon(FitIcons.CaretRight, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        HubStat("體重", s.weightKg.clean(), "kg", Modifier.weight(1f))
        HubStat("每日目標", "%,d".format(state.target.kcal), "大卡", Modifier.weight(1f))
        HubStat("方向", goalLabel(s.goalType, s.weightGoalRestricted), "", Modifier.weight(1f))
    }
    GroupCard {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            LinkRow(FitIcons.Scales, "身體與目標", "體重、照片、健康同步") { onOpenSection(ProfileSection.BODY) }
            RowDivider()
            LinkRow(FitIcons.CalendarDots, "飲食計畫", "七日計畫、採購、冰箱", onOpenPlanner)
            RowDivider()
            LinkRow(FitIcons.Orange, "飲食偏好", dietSummary.ifEmpty { "過敏原、自訂食物" }) { onOpenSection(ProfileSection.FOOD) }
            RowDivider()
            LinkRow(FitIcons.Medal, "成就徽章", "累積了哪些好習慣", onOpenBadges)
            RowDivider()
            LinkRow(FitIcons.Bell, "提醒", "三餐、喝水、回顧、作息") { onOpenSection(ProfileSection.REMINDERS) }
            RowDivider()
            LinkRow(FitIcons.GearSix, "設定", "外觀、隱私、備份、更新") { onOpenSection(ProfileSection.SETTINGS) }
        }
    }
}

@Composable
private fun HubStat(label: String, value: String, unit: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            if (unit.isNotEmpty()) {
                Text(
                    unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 3.dp),
                )
            }
        }
    }
}

@Composable
private fun TargetCard(state: ProfileUiState) {
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel("每日目標")
            Row(verticalAlignment = Alignment.Bottom) {
                Text(text = "%,d".format(state.target.kcal), style = MaterialTheme.typography.displaySmall)
                Text(
                    text = " 大卡",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Macro("蛋白質", state.target.proteinG)
                Macro("碳水", state.target.carbG)
                Macro("脂肪", state.target.fatG)
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = description,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.secondary,
                checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
            ),
        )
    }
}

@Composable
internal fun NavRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Divider() {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 20.dp))
}

@Composable
private fun Macro(label: String, grams: Int) {
    Column {
        Text(text = "$grams g", style = MaterialTheme.typography.titleMedium)
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun Panel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.cardShadow().fillMaxWidth(),
        content = content,
    )
}

private fun goalLabel(goal: GoalType, restricted: Boolean): String = when {
    restricted -> "維持體重"
    goal == GoalType.LOSE -> "減重"
    goal == GoalType.GAIN -> "增重"
    else -> "維持體重"
}

private fun activityLabel(level: ActivityLevel): String = when (level) {
    ActivityLevel.SEDENTARY -> "久坐"
    ActivityLevel.LIGHT -> "輕度活動"
    ActivityLevel.MODERATE -> "中度活動"
    ActivityLevel.ACTIVE -> "高度活動"
    ActivityLevel.VERY_ACTIVE -> "非常活躍"
}

private fun Double.clean(): String = if (this % 1.0 == 0.0) toInt().toString() else "%.1f".format(this)

private const val LATEST_APK_URL = "https://github.com/jimm433/fitbite/releases/latest/download/FitBite.apk"

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderTimeDialog(
    meal: MealType,
    initial: LocalTime,
    onDismiss: () -> Unit,
    onConfirm: (LocalTime) -> Unit,
) {
    val pickerState = rememberTimePickerState(initialHour = initial.hour, initialMinute = initial.minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${meal.labelZh}提醒時間") },
        text = { TimePicker(state = pickerState) },
        confirmButton = {
            TextButton(onClick = { onConfirm(LocalTime.of(pickerState.hour, pickerState.minute)) }) { Text("確定") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

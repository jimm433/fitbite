package app.fitbite.feature.profile

import app.fitbite.core.data.OutfitStore
import app.fitbite.core.designsystem.component.isLargeText
import app.fitbite.core.designsystem.component.centered
import app.fitbite.core.designsystem.component.SingleColumnWidth
import app.fitbite.core.designsystem.component.TwoColumnWidth
import app.fitbite.core.designsystem.component.LocalBarInset
import app.fitbite.core.designsystem.component.LocalWindowShape
import app.fitbite.core.designsystem.theme.BrandStyle
import app.fitbite.core.designsystem.component.cardShadow
import app.fitbite.core.designsystem.component.heroBackground
import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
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
import app.fitbite.core.model.nameIn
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
import app.fitbite.core.data.AppearanceRepository
import app.fitbite.core.data.DietRepository
import app.fitbite.core.data.FastingStore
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
import app.fitbite.core.designsystem.component.BentoBox
import app.fitbite.core.designsystem.component.BentoCell
import app.fitbite.core.designsystem.theme.LocalBrandPalette
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.LinkRow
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
    onOpenBattle: () -> Unit = {},
    onOpenDiet: () -> Unit = {},
    onOpenFasting: () -> Unit = {},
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
    val brandStyle = BrandStyle.of(styleName)
    val dietSummary by remember { DietRepository.getInstance(context).prefs.map { it.summary } }
        .collectAsStateWithLifecycle(initialValue = "")
    val fasting by remember { FastingStore.getInstance(context) }.state.collectAsStateWithLifecycle()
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
            onOpenBattle = onOpenBattle,
            onOpenDiet = onOpenDiet,
            onOpenFasting = onOpenFasting,
            fastingSummary = fasting.activePlan(it.settings)?.run { "$label 吃東西" }.orEmpty(),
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
    onOpenBattle: () -> Unit = {},
    onOpenDiet: () -> Unit = {},
    dietSummary: String = "",
    onOpenFasting: () -> Unit = {},
    fastingSummary: String = "",
    onOpenNotifications: () -> Unit = {},
    onOpenPlanner: () -> Unit = {},
    onOpenPhotos: () -> Unit = {},
    onOpenRoutine: () -> Unit = {},
    widgetPrivacy: Boolean = false,
    onWidgetPrivacyChange: (Boolean) -> Unit = {},
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    brandStyle: BrandStyle = BrandStyle.BENTO,
    onBrandStyleChange: (BrandStyle) -> Unit = {},
) {
    val s = state.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var editingMeal by remember { mutableStateOf<MealType?>(null) }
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
    val wideHub = section == ProfileSection.HUB && LocalWindowShape.current.wide
    Column(modifier = modifier.centered(if (wideHub) TwoColumnWidth else SingleColumnWidth)) {
        if (section != ProfileSection.HUB) BackHeader(section.title, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = if (section == ProfileSection.HUB) 16.dp else 4.dp, bottom = 24.dp + LocalBarInset.current),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            when (section) {
                ProfileSection.HUB -> Hub(state, dietSummary, onOpenSection, onOpenPet, onOpenPlanner, onOpenBadges, onOpenBattle)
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
                        NavRow(
                            title = "斷食時間",
                            value = fastingSummary.ifEmpty { "回答幾題，幫你挑適合的吃飯時間" },
                            onClick = onOpenFasting,
                        )
                        Divider()
                        NavRow(title = "自訂食物", value = "修改或刪除自己新增的食物", onClick = onOpenCustomFoods)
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
                    SectionLabel("通知")
                    Panel { SystemNotificationRow() }
                    SectionLabel("主題")
                    ThemePicker(brandStyle, onBrandStyleChange, themeMode, onThemeModeChange)
                    SectionLabel("首頁與隱私")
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
                                    text = "食物營養資料來自衛福部食藥署「食品營養成分資料庫」（政府資料開放授權條款第 1 版），超商與速食店品項整理自各品牌公布的營養標示。字型為 Noto Sans TC、粉圓與 Fusion Pixel（SIL OFL），圖示為 Phosphor Icons（MIT）。",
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
    onOpenBattle: () -> Unit,
) {
    val s = state.settings
    val mascot = state.mascot.mascot
    Text(ProfileSection.HUB.title, style = MaterialTheme.typography.headlineLarge)
    val brand = LocalBrandPalette.current
    val context = LocalContext.current
    val outfit by remember { OutfitStore.getInstance(context) }.outfit.collectAsStateWithLifecycle()
    val pet: @Composable () -> Unit = {
        BentoCell(modifier = Modifier.fillMaxWidth(), color = brand.heroEnd, contentColor = brand.onHero, onClick = onOpenPet) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(16.dp)) {
                Image(painter = painterResource(mascotPortrait(mascot, outfit.coats)), contentDescription = null, modifier = Modifier.size(84.dp))
                Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    Text(mascot.nameIn(outfit.coats), style = MaterialTheme.typography.titleLarge)
                    Text("照顧、裝扮、換夥伴", style = MaterialTheme.typography.bodyMedium)
                }
                FitIcon(FitIcons.CaretRight, modifier = Modifier.size(18.dp))
            }
        }
    }
    val stats: @Composable () -> Unit = {
        BentoCell(modifier = Modifier.fillMaxWidth()) {
            val weight = s.weightKg.clean()
            val kcal = "%,d".format(state.target.kcal)
            val goal = goalLabel(s.goalType, s.weightGoalRestricted)
            if (isLargeText()) {
                // 字體放大時一行一項，數字和單位才不會被拆開。
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HubLine("體重", "$weight kg")
                    HubLine("每日目標", "$kcal 大卡")
                    HubLine("方向", goal)
                }
            } else {
                Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    HubStat("體重", weight, "kg", Modifier.weight(1f))
                    HubStat("每日目標", kcal, "大卡", Modifier.weight(1.2f))
                    HubStat("方向", goal, "", Modifier.weight(1f))
                }
            }
        }
    }
    val links: @Composable () -> Unit = {
        BentoCell(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                LinkRow(FitIcons.Scales, "身體與目標", "體重、照片、健康同步") { onOpenSection(ProfileSection.BODY) }
                LinkRow(FitIcons.CalendarDots, "飲食計畫", "七日計畫、採購、冰箱", onOpenPlanner)
                LinkRow(FitIcons.Orange, "飲食偏好", dietSummary.ifEmpty { "過敏原、斷食時間、自訂食物" }) { onOpenSection(ProfileSection.FOOD) }
                if (state.mascot.visible) LinkRow(FitIcons.Trophy, "寵物對戰", "闖關、和朋友練習、買道具", onOpenBattle)
                LinkRow(FitIcons.Medal, "成就徽章", "累積了哪些好習慣", onOpenBadges)
                LinkRow(FitIcons.Bell, "提醒", "三餐、喝水、回顧、作息") { onOpenSection(ProfileSection.REMINDERS) }
                LinkRow(FitIcons.GearSix, "設定", "通知、主題、隱私、備份、更新") { onOpenSection(ProfileSection.SETTINGS) }
            }
        }
    }
    if (LocalWindowShape.current.wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Column(modifier = Modifier.weight(1f)) { BentoBox { pet(); stats() } }
            Column(modifier = Modifier.weight(1f)) { BentoBox { links() } }
        }
    } else {
        BentoBox { pet(); stats(); links() }
    }
}

@Composable
private fun HubLine(label: String, value: String) {
    Column {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleMedium)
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
internal fun SwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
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

/** 跳到手機系統裡 FitBite 的通知設定；從那邊回來時，開關狀態跟著更新。 */
@Composable
fun SystemNotificationRow() {
    val context = LocalContext.current
    val manager = remember { NotificationManagerCompat.from(context) }
    var on by remember { mutableStateOf(manager.areNotificationsEnabled()) }
    LifecycleResumeEffect(Unit) {
        on = manager.areNotificationsEnabled()
        onPauseOrDispose {}
    }
    NavRow(
        title = "手機的通知設定",
        value = if (on) "通知已開啟，點這裡調整聲音和種類" else "通知是關的，點這裡打開",
        onClick = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
    )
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

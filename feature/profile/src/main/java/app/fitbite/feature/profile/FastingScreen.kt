package app.fitbite.feature.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.FastingStore
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.ReminderRepository
import app.fitbite.core.designsystem.component.BackHeader
import app.fitbite.core.designsystem.component.FitIcon
import app.fitbite.core.designsystem.component.FitIcons
import app.fitbite.core.designsystem.component.NoticeHost
import app.fitbite.core.designsystem.component.OnHero
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.designsystem.component.SelectableCard
import app.fitbite.core.designsystem.component.ThinBar
import app.fitbite.core.designsystem.component.ToggleRow
import app.fitbite.core.designsystem.component.heroBackground
import app.fitbite.core.domain.Fasting
import app.fitbite.core.domain.Fasting.Answers
import app.fitbite.core.domain.Fasting.Body
import app.fitbite.core.domain.Fasting.Phase
import app.fitbite.core.domain.Fasting.Plan
import app.fitbite.core.model.ProfileSettings
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.Year
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 這一頁現在在做什麼。 */
private enum class FastingMode { HOME, ASK, RESULT, ADJUST }

private val AnswersSaver = Saver<Answers, String>(save = { it.encode() }, restore = { Answers.decode(it) })

/** 「我的 → 飲食偏好 → 斷食時間」：問幾題、推薦適合的時間，開始後看一整天的時鐘。 */
@Composable
fun FastingRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { FastingStore.getInstance(context) }
    val state by store.state.collectAsStateWithLifecycle()
    val profile by remember { ProfileRepository.getInstance(context).profile }.collectAsStateWithLifecycle<ProfileSettings?>(initialValue = null)
    val body = Body.of(profile ?: return, Year.now().value)
    var mode by rememberSaveable { mutableStateOf(if (state.answers == null) FastingMode.ASK else FastingMode.HOME) }
    var step by rememberSaveable { mutableStateOf(0) }
    // 回答到第幾題；回上一題時才看得到剛剛選的。
    var reached by rememberSaveable { mutableStateOf(0) }
    var draft by rememberSaveable(stateSaver = AnswersSaver) { mutableStateOf(state.answers ?: Answers()) }
    val now = rememberMinute()
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val notify: (String, (() -> Unit)?) -> Unit = { message, undo ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val result = snackbar.showSnackbar(message, actionLabel = undo?.let { "復原" }, duration = SnackbarDuration.Short)
            if (result == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }
    // 要通知權限的動作先記著，同意了才做。
    var afterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) afterPermission?.invoke() else notify("沒有通知權限，就不提醒了", null)
        afterPermission = null
    }
    val withPermission: (() -> Unit) -> Unit = { action ->
        val missing = Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (missing) {
            afterPermission = action
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    // 已經知道不適合的人只問作息，排三餐的時間就好。
    val steps = if (Fasting.block(body) != null) 1 else ASK_STEPS
    val leave: () -> Unit = {
        when {
            mode == FastingMode.ASK && step > 0 -> step--
            mode == FastingMode.RESULT -> mode = FastingMode.ASK
            mode == FastingMode.HOME || state.answers == null -> onBack()
            else -> mode = FastingMode.HOME
        }
    }
    BackHandler(enabled = mode != FastingMode.HOME, onBack = leave)

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            BackHeader("斷食時間", leave)
            when (mode) {
                FastingMode.ASK -> key(step) {
                    FastingQuestions(
                        step = step.coerceAtMost(steps - 1),
                        steps = steps,
                        answers = draft,
                        onChange = { draft = it },
                        onNext = {
                            reached = maxOf(reached, step + 1)
                            if (step + 1 < steps) step++ else mode = FastingMode.RESULT
                        },
                        answered = step < reached,
                    )
                }

                FastingMode.RESULT, FastingMode.ADJUST -> {
                    val adjusting = mode == FastingMode.ADJUST
                    FastingResult(
                        answers = draft,
                        body = body,
                        current = if (adjusting) state.plan else null,
                        onStart = { plan ->
                            store.start(draft, plan)
                            step = 0
                            mode = FastingMode.HOME
                        },
                    )
                }

                FastingMode.HOME -> {
                    val answers = state.answers ?: Answers()
                    val plan = state.activePlan(profile)
                    val again = {
                        draft = answers
                        step = 0
                        reached = steps
                        mode = FastingMode.ASK
                    }
                    if (plan != null) {
                        val current = Fasting.now(plan, now, state.restUntil)
                        FastingHome(
                            now = current,
                            at = now,
                            answers = answers,
                            remind = state.remind,
                            onRest = {
                                store.rest(current.nextOpen)
                                notify("好，想吃就吃，不影響連續記錄") { store.rest(null) }
                            },
                            onResume = { store.rest(null) },
                            onRemind = { on -> if (on) withPermission { store.setRemind(true) } else store.setRemind(false) },
                            onAdjust = {
                                draft = answers
                                mode = FastingMode.ADJUST
                            },
                            onAskAgain = again,
                            onStop = {
                                store.stop()
                                notify("斷食關掉了") { store.start(answers, plan) }
                            },
                        )
                    } else {
                        RegularMeals(
                            answers = answers,
                            block = Fasting.block(body, answers.conditions),
                            onRemind = {
                                withPermission {
                                    scope.launch {
                                        val reminders = ReminderRepository.getInstance(context)
                                        Fasting.regularMeals(answers).forEach { reminders.setTime(it.type, LocalTime.of(it.minute / 60, it.minute % 60)) }
                                        reminders.setEnabled(true)
                                        notify("用餐提醒設好了", null)
                                    }
                                }
                            },
                            onAskAgain = again,
                        )
                    }
                }
            }
        }
        NoticeHost(snackbar)
    }
}

/** 現在的時間，每分鐘更新；回到畫面時馬上更新。 */
@Composable
private fun rememberMinute(): LocalDateTime {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            now = LocalDateTime.now()
        }
    }
    LifecycleResumeEffect(Unit) {
        now = LocalDateTime.now()
        onPauseOrDispose { }
    }
    return now
}

internal const val ASK_STEPS = 5

/** 上面可以捲、下面的按鈕固定。 */
@Composable
private fun ColumnScope.PageBody(footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        content = content,
    )
    if (footer != null) Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp)) { footer() }
}

/** 一次只問一題。單選的點了就到下一題。 */
@Composable
fun ColumnScope.FastingQuestions(step: Int, steps: Int, answers: Answers, onChange: (Answers) -> Unit, onNext: () -> Unit, answered: Boolean = false) {
    // 第一次看到時不預選，免得以為已經回答了。
    var none by rememberSaveable { mutableStateOf(answered && answers.conditions.isEmpty()) }
    val last = step == steps - 1
    PageBody(
        footer = when (step) {
            0 -> ({ PrimaryButton(if (last) "看適合我的時間" else "下一題", onNext) })
            4 -> ({ PrimaryButton("看適合我的時間", onNext, enabled = none || answers.conditions.isNotEmpty()) })
            else -> null
        },
    ) {
        if (steps > 1) {
            ThinBar((step + 1f) / steps)
            SectionLabel("${step + 1} / $steps")
        }
        when (step) {
            0 -> {
                Question("你平常幾點起床、幾點睡？", "回答幾題，幫你挑適合的吃飯時間。斷食的減重效果和每天少吃一點差不多，好處是規則簡單，不用一直算。")
                SegmentedSelector(
                    options = Fasting.Shift.entries.map { it to it.labelZh },
                    selected = answers.shift,
                    onSelect = { shift ->
                        // 剛選夜班時先換成常見的夜班作息，再自己調。
                        val night = shift == Fasting.Shift.NIGHT
                        val untouched = answers.wake to answers.sleep in listOf(DAY_HOURS, NIGHT_HOURS)
                        val (wake, sleep) = if (night) NIGHT_HOURS else DAY_HOURS
                        onChange(if (untouched) answers.copy(shift = shift, wake = wake, sleep = sleep) else answers.copy(shift = shift))
                    },
                )
                Panel {
                    Column {
                        TimeStepper("起床", answers.wake) { onChange(answers.copy(wake = it)) }
                        HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        TimeStepper("睡覺", answers.sleep) { onChange(answers.copy(sleep = it)) }
                    }
                }
                if (answers.shift == Fasting.Shift.ROTATING) Hint("輪班的話，填最近比較常上的那一班就好，之後隨時可以調。")
            }

            1 -> {
                Question("你會吃早餐嗎？")
                Fasting.Breakfast.entries.forEach { o ->
                    SelectableCard(o.labelZh, o.note, answered && answers.breakfast == o, { onChange(answers.copy(breakfast = o)); onNext() })
                }
            }

            2 -> {
                Question("多久吃一次宵夜？")
                Fasting.LateNight.entries.forEach { o ->
                    SelectableCard(o.labelZh, o.note, answered && answers.lateNight == o, { onChange(answers.copy(lateNight = o)); onNext() })
                }
            }

            3 -> {
                Question("以前試過斷食嗎？")
                Fasting.Experience.entries.forEach { o ->
                    SelectableCard(o.labelZh, o.note, answered && answers.experience == o, { onChange(answers.copy(experience = o)); onNext() })
                }
            }

            else -> {
                Question("有下面這些情況嗎？", "可以多選。這些只存在你的手機裡，用來避開不適合你的方法。")
                Panel {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                        Fasting.Condition.entries.forEach { c ->
                            val on = c in answers.conditions
                            ToggleRow(c.labelZh, c.note, on, {
                                none = false
                                onChange(answers.copy(conditions = if (on) answers.conditions - c else answers.conditions + c))
                            })
                        }
                        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        ToggleRow("都沒有", "", none, {
                            none = it
                            if (it) onChange(answers.copy(conditions = emptySet()))
                        })
                    }
                }
            }
        }
    }
}

private val DAY_HOURS = 7 * 60 to 23 * 60
private val NIGHT_HOURS = 16 * 60 to 8 * 60

@Composable
private fun Question(title: String, text: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (text != null) Hint(text)
    }
}

/** 一行時間：點中間直接選，左右一次半小時。 */
@Composable
private fun TimeStepper(title: String, minute: Int, onChange: (Int) -> Unit) {
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        MinutePickerDialog("${title}時間", minute, onDismiss = { picking = false }, onConfirm = {
            picking = false
            onChange(it)
        })
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        StepButton("−", "${title}早半小時") { onChange((minute - 30).mod(Fasting.DAY)) }
        TextButton(onClick = { picking = true }) {
            Text(minute.asClock(), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
        StepButton("＋", "${title}晚半小時") { onChange((minute + 30).mod(Fasting.DAY)) }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.size(44.dp).semantics { contentDescription = description },
    ) {
        Box(contentAlignment = Alignment.Center) { Text(symbol, style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics { }) }
    }
}

/** 推薦結果，也用來調整現在的時間（[current]）。 */
@Composable
fun ColumnScope.FastingResult(answers: Answers, body: Body, current: Plan?, onStart: (Plan?) -> Unit) {
    val advice = remember(answers, body) { Fasting.advise(answers, body) }
    val best = advice.plan
    if (best == null) {
        PageBody(footer = { PrimaryButton("看我的三餐時間", { onStart(null) }) }) {
            FastingHero {
                Text("三餐規律比較適合你", style = MaterialTheme.typography.headlineSmall)
                Text(advice.reasons.first(), style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }
    val first = current?.takeIf { it.fastHours <= advice.maxHours } ?: best
    var hours by rememberSaveable { mutableStateOf(first.fastHours) }
    var open by rememberSaveable { mutableStateOf(first.open) }
    // 已經在用的人之前確認過了。
    var asked by rememberSaveable { mutableStateOf(current != null) }
    val plan = Plan(hours, open)
    PageBody(
        footer = { PrimaryButton(if (current == null) "就用這個時間" else "儲存", { onStart(plan) }, enabled = !advice.askDoctor || asked) },
    ) {
        FastingHero {
            FastingDial(
                plan, plan.meals, answers,
                small = if (current != null) "不吃東西" else if (plan == best) "最適合你的是" else "不吃東西",
                big = "$hours 小時",
                below = plan.label,
            )
        }
        if (current == null) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("為什麼是這個", style = MaterialTheme.typography.titleMedium)
                advice.reasons.forEach { Hint(it) }
            }
        }
        if (advice.askDoctor) {
            Panel {
                ToggleRow(
                    "我問過醫師，可以這樣吃", "血糖、吃藥時間都可能受影響，先問過再開始", asked, { asked = it },
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (advice.maxHours > 12) {
                SectionLabel("幾小時不吃東西")
                SegmentedSelector(
                    options = Fasting.HOURS.filter { it <= advice.maxHours }.map { it to if (it == best.fastHours) "$it（推薦）" else "$it" },
                    selected = hours,
                    onSelect = {
                        hours = it
                        open = if (it == best.fastHours) best.open else Fasting.openFor(it, answers)
                    },
                )
            }
            Panel { TimeStepper("開始吃", open) { open = it } }
            Hint(
                when {
                    hours > best.fastHours -> "比推薦的久一點。先用推薦的過一兩週，習慣了再加比較不會餓過頭。"
                    (answers.sleep - plan.close).mod(Fasting.DAY) < 120 -> "最後一口離睡覺有點近，往前挪半小時會比較好睡。"
                    else -> "每天的熱量目標不變，只是集中在這段時間吃。"
                },
            )
        }
        MealTimes("大概這樣吃", plan.meals)
    }
}

/** 開始以後的頁面：一整天的時鐘、現在該做什麼。 */
@Composable
fun ColumnScope.FastingHome(
    now: Fasting.Now,
    at: LocalDateTime,
    answers: Answers,
    remind: Boolean,
    onRest: () -> Unit,
    onResume: () -> Unit,
    onRemind: (Boolean) -> Unit,
    onAdjust: () -> Unit,
    onAskAgain: () -> Unit,
    onStop: () -> Unit,
) {
    val until = Fasting.clock(now.until)
    val left = Fasting.duration(now.minutesLeft)
    PageBody {
        FastingHero {
            FastingDial(
                now.plan, now.plan.meals, answers,
                small = when (now.phase) {
                    Phase.EATING -> "還可以吃"
                    Phase.FASTING -> "再等"
                    Phase.RESTING -> "這次"
                },
                big = if (now.phase == Phase.RESTING) "先不斷食" else left,
                below = when (now.phase) {
                    Phase.EATING -> "到 $until"
                    else -> "$until 開始吃"
                },
                nowMinute = at.hour * 60 + at.minute,
                faded = now.phase == Phase.RESTING,
            )
            Text(
                when (now.phase) {
                    Phase.EATING -> "好好吃，不用刻意少吃。"
                    Phase.FASTING -> "水、無糖茶、黑咖啡都可以喝。"
                    Phase.RESTING -> "想吃就吃，不影響連續記錄。"
                },
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            when (now.phase) {
                Phase.EATING -> PillButton("這次先不斷食", onRest)
                Phase.FASTING -> PillButton("餓了，現在就吃", onRest, filled = true)
                Phase.RESTING -> PillButton("繼續斷食", onResume)
            }
        }
        MealTimes("大概這樣吃", now.plan.meals)
        Panel {
            Column {
                SwitchRow("時間到提醒我", "可以吃的時候，和最後一小時", remind, onRemind)
                RowLine()
                NavRow("調整時間", "${now.plan.fastHours} 小時不吃，${now.plan.label} 吃東西", onAdjust)
                RowLine()
                NavRow("重新回答問題", "作息或身體狀況變了，再挑一次", onAskAgain)
            }
        }
        Hint("頭暈、發抖、心悸時先吃東西。不舒服、懷孕或開始吃新的藥，就先停下來問醫師。")
        TextButton(onClick = onStop, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("關掉斷食") }
    }
}

/** 不適合斷食、或關掉以後的頁面：三餐規律的時間。 */
@Composable
fun ColumnScope.RegularMeals(answers: Answers, block: Fasting.Block?, onRemind: () -> Unit, onAskAgain: () -> Unit) {
    val meals = remember(answers) { Fasting.regularMeals(answers) }
    PageBody {
        FastingHero {
            FastingDial(null, meals, answers, small = "現在", big = "三餐規律吃", below = if (block == null) "沒有斷食" else "最適合你")
            if (block != null) Text(block.reason, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
        MealTimes("照你的作息排的三餐", meals)
        PrimaryButton("照這些時間提醒我吃飯", onRemind)
        Panel {
            if (block == null) NavRow("打開斷食", "重新挑一次適合的時間", onAskAgain)
            else NavRow("重新回答問題", "作息或身體狀況變了，再看一次", onAskAgain)
        }
    }
}

@Composable
private fun RowLine() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(start = 20.dp))

/** 品牌色的大卡片。 */
@Composable
private fun FastingHero(content: @Composable ColumnScope.() -> Unit) = OnHero {
    Column(
        modifier = Modifier.fillMaxWidth().heroBackground(MaterialTheme.shapes.large).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/** 每一餐的時間，並排的格子。 */
@Composable
private fun MealTimes(title: String, meals: List<Fasting.Meal>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Panel {
            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                meals.forEach { meal ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        FitIcon(FitIcons.of(meal.type), Modifier.size(26.dp))
                        Hint(meal.type.labelZh)
                        Text(Fasting.clock(meal.minute), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
        Hint("中間餓了可以吃點心，不用忍。")
    }
}

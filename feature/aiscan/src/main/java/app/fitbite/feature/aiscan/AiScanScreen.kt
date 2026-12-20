package app.fitbite.feature.aiscan

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.fitbite.core.designsystem.component.PrimaryButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.designsystem.component.SegmentedSelector
import app.fitbite.core.domain.MealScan
import app.fitbite.core.model.MealType
import kotlin.math.roundToInt

private const val KEY_PAGE = "https://aistudio.google.com/apikey"

/** 拍照辨識：拍一張或從相簿選，AI 估算熱量，勾選後加入紀錄。 */
@Composable
fun AiScanRoute(
    onBack: () -> Unit,
    onOpenDiary: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AiScanViewModel = viewModel(factory = AiScanViewModel.Factory),
) {
    val context = LocalContext.current
    val apiKey by viewModel.apiKey.collectAsStateWithLifecycle()
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val photo by viewModel.photo.collectAsStateWithLifecycle()
    val meal by viewModel.meal.collectAsStateWithLifecycle()
    var captureUri by rememberSaveable { mutableStateOf<Uri?>(null) }

    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = captureUri
        if (ok && uri != null) viewModel.analyze(uri)
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) viewModel.analyze(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 32.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        Column(
            modifier = Modifier.padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(text = "拍照記錄", style = MaterialTheme.typography.headlineLarge)

            when (apiKey) {
                null -> Unit
                "" -> KeySetup(onSave = viewModel::saveKey)
                else -> {
                    photo?.let { PhotoPreview(it) }
                    when (val p = phase) {
                        ScanPhase.Idle -> CaptureButtons(
                            onCamera = {
                                val uri = PhotoLoader.newCaptureUri(context)
                                captureUri = uri
                                takePicture.launch(uri)
                            },
                            onGallery = {
                                pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                        )
                        ScanPhase.Working -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.padding(4.dp))
                            Text("正在看你吃了什麼…", style = MaterialTheme.typography.bodyLarge)
                        }
                        is ScanPhase.Result -> ResultPanel(
                            result = p,
                            meal = meal,
                            onMealChange = { viewModel.meal.value = it },
                            onToggle = viewModel::toggle,
                            onAdd = viewModel::addToDiary,
                            onRetry = viewModel::reset,
                        )
                        is ScanPhase.Failed -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(p.message, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.error)
                            PrimaryButton(text = "再試一次", onClick = viewModel::reset)
                            if (p.message.contains("金鑰")) {
                                TextButton(onClick = viewModel::clearKey) { Text("重新設定 API 金鑰") }
                            }
                        }
                        is ScanPhase.Saved -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                "已把 ${p.count} 項加入今天的${p.meal.labelZh}。份量不對的話，到「紀錄」點那一筆就能改。",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            PrimaryButton(text = "看今天的紀錄", onClick = onOpenDiary)
                            TextButton(onClick = viewModel::reset) { Text("再拍一張") }
                        }
                    }
                    Text(
                        text = "照片會送到 Google Gemini 估算熱量，結果僅供參考。" +
                            "免費方案下 Google 可能用這些資料改進服務，不想上傳的餐點請改用搜尋。",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (phase == ScanPhase.Idle) {
                        TextButton(onClick = viewModel::clearKey) { Text("更換 API 金鑰") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CaptureButtons(onCamera: () -> Unit, onGallery: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "拍下整份餐點，盡量從正上方、光線充足。AI 會分開估算每一樣食物。",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        PrimaryButton(text = "拍照", onClick = onCamera)
        TextButton(onClick = onGallery) { Text("從相簿選一張") }
    }
}

@Composable
private fun PhotoPreview(bitmap: Bitmap) {
    Image(
        bitmap = bitmap.asImageBitmap(),
        contentDescription = "餐點照片",
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 240.dp)
            .clip(MaterialTheme.shapes.large),
    )
}

@Composable
private fun ResultPanel(
    result: ScanPhase.Result,
    meal: MealType,
    onMealChange: (MealType) -> Unit,
    onToggle: (Int) -> Unit,
    onAdd: () -> Unit,
    onRetry: () -> Unit,
) {
    val total = result.items.filterIndexed { i, _ -> i in result.selected }.sumOf { it.kcal }
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Panel {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                result.items.forEachIndexed { i, item ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ItemRow(item, checked = i in result.selected, onToggle = { onToggle(i) })
                }
            }
        }
        SectionLabel("加到哪一餐")
        SegmentedSelector(
            options = MealType.entries.map { it to it.labelZh },
            selected = meal,
            onSelect = onMealChange,
        )
        PrimaryButton(
            text = "加入紀錄（約 ${total.roundToInt()} 大卡）",
            onClick = onAdd,
            enabled = result.selected.isNotEmpty(),
        )
        TextButton(onClick = onRetry) { Text("重拍") }
    }
}

@Composable
private fun ItemRow(item: MealScan.Item, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onToggle() })
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = listOfNotNull(
                    item.grams?.let { "約 ${it.roundToInt()} g" },
                    item.proteinG?.let { "蛋白質 ${it.roundToInt()} g" },
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text("${item.kcal.roundToInt()} 大卡", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(end = 12.dp))
    }
}

@Composable
private fun KeySetup(onSave: (String) -> Unit) {
    var key by rememberSaveable { mutableStateOf("") }
    val uriHandler = LocalUriHandler.current
    Panel {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("先設定 Gemini API 金鑰", style = MaterialTheme.typography.titleMedium)
            Text(
                "拍照辨識用 Google 的 Gemini。到 Google AI Studio 用你的 Google 帳號免費建立一把 API 金鑰，" +
                    "複製後貼到下面。金鑰只存在這支手機。",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = { uriHandler.openUri(KEY_PAGE) }) { Text("開啟 Google AI Studio") }
            BasicTextField(
                value = key,
                onValueChange = { key = it.trim() },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.secondary),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                decorationBox = { inner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .background(MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.shapes.medium)
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (key.isEmpty()) {
                            Text(
                                "貼上 API 金鑰",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        inner()
                    }
                },
            )
            PrimaryButton(text = "儲存", onClick = { onSave(key) }, enabled = key.length >= 20)
        }
    }
}

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
        content = content,
    )
}

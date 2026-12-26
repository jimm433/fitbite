package app.fitbite.feature.profile

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.fitbite.core.data.BodyPhoto
import app.fitbite.core.data.BodyPhotoStore
import app.fitbite.core.data.WeighIn
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.designsystem.component.PillButton
import app.fitbite.core.designsystem.component.SectionLabel
import app.fitbite.core.model.DayClock
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val PHOTO_DATE = DateTimeFormatter.ofPattern("yyyy/M/d")

/** 身體照片時間軸：最早與最近並排，其他依日期往下排。 */
@Composable
fun BodyPhotosRoute(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { BodyPhotoStore.getInstance(context) }
    val photos by store.photos.collectAsStateWithLifecycle()
    val weights by remember { WeightRepository.getInstance(context).history(0) }.collectAsStateWithLifecycle(emptyList())
    var viewing by remember { mutableStateOf<BodyPhoto?>(null) }
    val shot = remember { File(File(context.cacheDir, "exports"), "body_shot.jpg") }

    fun save(uri: Uri, then: () -> Unit = {}) {
        scope.launch {
            val ok = runCatching { store.add(uri, DayClock.today().toEpochDay()) }.isSuccess
            then()
            if (!ok) context.toast("這張照片讀不到，換一張試試")
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        if (taken) save(Uri.fromFile(shot)) { shot.delete() } else shot.delete()
    }
    val launchCamera = {
        shot.parentFile?.mkdirs()
        runCatching { camera.launch(FileProvider.getUriForFile(context, "${context.packageName}.export", shot)) }
            .onFailure { context.toast("找不到相機 App") }
        Unit
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) launchCamera() else context.toast("沒有相機權限，可以改從相簿選")
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { save(it) } }

    viewing?.let { photo ->
        PhotoDialog(
            photo = photo,
            caption = caption(photo, weights),
            store = store,
            onDismiss = { viewing = null },
            onDelete = {
                viewing = null
                scope.launch { store.delete(photo) }
            },
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("身體照片", style = MaterialTheme.typography.headlineLarge)
                    Text(
                        "照片只存在這支手機的 FitBite 裡，不會進相簿、不會上傳，也不在備份檔裡；移除 App 就會一起刪除。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillButton(
                            "拍一張",
                            {
                                val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                                    PackageManager.PERMISSION_GRANTED
                                if (granted) launchCamera() else cameraPermission.launch(Manifest.permission.CAMERA)
                            },
                            filled = true,
                        )
                        PillButton(
                            "從相簿選",
                            { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        )
                    }
                    if (photos.size >= 2) {
                        val days = photos.first().epochDay - photos.last().epochDay
                        SectionLabel(if (days > 0) "最早和最近，相隔 $days 天" else "最早和最近")
                    }
                }
            }
            if (photos.size >= 2) {
                items(listOf(photos.last(), photos.first())) { PhotoCell(it, caption(it, weights), store) { viewing = it } }
                item(span = { GridItemSpan(maxLineSpan) }) { SectionLabel("全部", modifier = Modifier.padding(top = 8.dp)) }
            }
            if (photos.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        "每 2～4 週拍一張，同樣的角度和光線最好比較。體重沒動的時候，照片常常看得出變化。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
            items(photos, key = { it.file.name }) { PhotoCell(it, caption(it, weights), store) { viewing = it } }
        }
    }
}

/** 日期，加上那天或之前 7 天內最近一次的體重。 */
private fun caption(photo: BodyPhoto, weights: List<WeighIn>): String {
    val kg = weights.filter { it.epochDay in photo.epochDay - 7..photo.epochDay }.maxByOrNull { it.epochDay }?.kg
    return LocalDate.ofEpochDay(photo.epochDay).format(PHOTO_DATE) + (kg?.let { " · %.1f kg".format(it) } ?: "")
}

@Composable
private fun rememberPhoto(photo: BodyPhoto, store: BodyPhotoStore, maxSide: Int): Bitmap? {
    val bitmap by produceState<Bitmap?>(null, photo.file, maxSide) { value = store.load(photo, maxSide) }
    return bitmap
}

@Composable
private fun PhotoCell(photo: BodyPhoto, caption: String, store: BodyPhotoStore, onClick: () -> Unit) {
    val bitmap = rememberPhoto(photo, store, 600)
    Column(
        modifier = Modifier.clickable(onClickLabel = "放大", onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        ) {
            bitmap?.let {
                Image(it.asImageBitmap(), contentDescription = "$caption 的照片", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
        Text(caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PhotoDialog(photo: BodyPhoto, caption: String, store: BodyPhotoStore, onDismiss: () -> Unit, onDelete: () -> Unit) {
    val bitmap = rememberPhoto(photo, store, 1600)
    var confirming by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (confirming) "刪除這張照片？" else caption) },
        text = {
            if (confirming) {
                Text("刪除後沒辦法找回來。")
            } else {
                bitmap?.let {
                    Image(it.asImageBitmap(), contentDescription = "$caption 的照片", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (confirming) onDelete() else onDismiss() }) { Text(if (confirming) "刪除" else "關閉") }
        },
        dismissButton = {
            TextButton(onClick = { confirming = !confirming }) { Text(if (confirming) "取消" else "刪除") }
        },
    )
}

private fun Context.toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

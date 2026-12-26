package app.fitbite.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

data class BodyPhoto(val file: File, val epochDay: Long)

/**
 * 身體照片：只存在 App 自己的資料夾，不進相簿、不上傳，也不放進備份檔。
 * 重新壓縮時會一併去掉原圖的拍攝地點等資訊。
 */
class BodyPhotoStore private constructor(private val context: Context) {
    private val dir = File(context.filesDir, "body_photos")
    private val _photos = MutableStateFlow(read())

    /** 新的在前。 */
    val photos: StateFlow<List<BodyPhoto>> = _photos.asStateFlow()

    private fun read(): List<BodyPhoto> = dir.listFiles().orEmpty()
        .filter { it.extension == "jpg" }
        .mapNotNull { f -> f.name.substringBefore('_').toLongOrNull()?.let { BodyPhoto(f, it) } }
        .sortedByDescending { it.file.name }

    suspend fun add(uri: Uri, epochDay: Long) = withContext(Dispatchers.IO) {
        val bitmap = decode(ImageDecoder.createSource(context.contentResolver, uri), MAX_SIDE)
        dir.mkdirs()
        val temp = File(dir, "new.tmp")
        try {
            temp.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            check(temp.renameTo(File(dir, "${epochDay}_${System.currentTimeMillis()}.jpg")))
        } finally {
            temp.delete()
        }
        _photos.value = read()
    }

    suspend fun load(photo: BodyPhoto, maxSide: Int): Bitmap? = withContext(Dispatchers.IO) {
        runCatching { decode(ImageDecoder.createSource(photo.file), maxSide) }.getOrNull()
    }

    suspend fun delete(photo: BodyPhoto) = withContext(Dispatchers.IO) {
        photo.file.delete()
        _photos.value = read()
    }

    private fun decode(source: ImageDecoder.Source, maxSide: Int): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val longest = max(info.size.width, info.size.height)
            if (longest > maxSide) {
                val scale = maxSide.toFloat() / longest
                decoder.setTargetSize(
                    (info.size.width * scale).roundToInt().coerceAtLeast(1),
                    (info.size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }

    companion object {
        private const val MAX_SIDE = 1600

        @Volatile
        private var instance: BodyPhotoStore? = null

        fun getInstance(context: Context): BodyPhotoStore =
            instance ?: synchronized(this) { instance ?: BodyPhotoStore(context.applicationContext).also { instance = it } }
    }
}

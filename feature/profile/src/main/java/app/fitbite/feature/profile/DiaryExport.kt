package app.fitbite.feature.profile

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import app.fitbite.core.data.BodyMetricRepository
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.model.DiaryEntry
import app.fitbite.core.model.Food
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate

/** 把飲食與體重紀錄匯出成 CSV（UTF-8 BOM，Excel 打開不會亂碼），再交給系統分享。 */
internal object DiaryExport {

    suspend fun shareIntent(context: Context): Intent = withContext(Dispatchers.IO) {
        val entries = DiaryRepository.getInstance(context).all()
        val weights = WeightRepository.getInstance(context).history(0).first()
        val metrics = BodyMetricRepository.getInstance(context).history(0).first()
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "fitbite-${LocalDate.now()}.csv")
        file.bufferedWriter(Charsets.UTF_8).use { w ->
            w.write("\uFEFF")
            w.write("類型,日期,餐別,名稱,克數,熱量(大卡),蛋白質(g),碳水(g),脂肪(g),糖(g),膳食纖維(g),鈉(mg),花費(元)\n")
            entries.forEach { w.write(row(it)) }
            // 體重列：名稱欄放「體重」，克數欄留空，數值放在名稱後的備註。
            weights.forEach { w.write("體重,${LocalDate.ofEpochDay(it.epochDay)},,\"${it.kg} kg\",,,,,,,,,\n") }
            metrics.forEach {
                w.write("${it.metric.labelZh},${LocalDate.ofEpochDay(it.epochDay)},,\"${it.value} ${it.metric.unit}\",,,,,,,,,\n")
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.export", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "FitBite 紀錄匯出")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(send, "匯出紀錄")
    }

    private fun row(e: DiaryEntry): String = listOf(
        "飲食",
        LocalDate.ofEpochDay(e.epochDay).toString(),
        e.mealType.labelZh,
        quote(e.name),
        e.grams?.takeUnless { Food.isByPortion(e.foodId) }?.let { "%.0f".format(it) }.orEmpty(),
        "%.0f".format(e.kcal),
        e.proteinG?.let { "%.1f".format(it) }.orEmpty(),
        e.carbG?.let { "%.1f".format(it) }.orEmpty(),
        e.fatG?.let { "%.1f".format(it) }.orEmpty(),
        e.sugarG?.let { "%.1f".format(it) }.orEmpty(),
        e.fiberG?.let { "%.1f".format(it) }.orEmpty(),
        e.sodiumMg?.let { "%.0f".format(it) }.orEmpty(),
        e.price?.toString().orEmpty(),
    ).joinToString(",") + "\n"

    private fun quote(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
}

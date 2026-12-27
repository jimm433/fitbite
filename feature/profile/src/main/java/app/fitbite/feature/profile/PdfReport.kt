package app.fitbite.feature.profile

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import app.fitbite.core.data.BodyMetricRepository
import app.fitbite.core.data.DiaryRepository
import app.fitbite.core.data.ProfileRepository
import app.fitbite.core.data.WaterRepository
import app.fitbite.core.data.WeighIn
import app.fitbite.core.data.WeightRepository
import app.fitbite.core.domain.DiaryMath
import app.fitbite.core.domain.NutritionCalculator
import app.fitbite.core.domain.WeeklyReport
import app.fitbite.core.model.DayClock
import app.fitbite.core.model.DiaryEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.Year
import java.time.format.DateTimeFormatter

/** 把一段期間的紀錄做成 A4 的 PDF，可以列印或給醫師、營養師看。 */
internal object PdfReport {
    private const val W = 595
    private const val H = 842
    private const val MARGIN = 40f
    private val INK = Color.rgb(43, 38, 34)
    private val SOFT = Color.rgb(122, 111, 102)
    private val ACCENT = Color.rgb(200, 96, 63)
    private val LINE = Color.rgb(228, 216, 204)
    private val DATE = DateTimeFormatter.ofPattern("yyyy/M/d")
    private val SHORT = DateTimeFormatter.ofPattern("M/d")

    suspend fun shareIntent(context: Context, length: Int): Intent = withContext(Dispatchers.IO) {
        val end = DayClock.today().toEpochDay()
        val start = end - (length - 1)
        val entries = DiaryRepository.getInstance(context).between(start, end)
        val byDay = entries.groupBy { it.epochDay }
        val weights = WeightRepository.getInstance(context).history(start).first().filter { it.epochDay <= end }.sortedBy { it.epochDay }
        val metrics = BodyMetricRepository.getInstance(context).history(start).first()
        val water = WaterRepository.getInstance(context).range(start, end).first()
        val target = ProfileRepository.getInstance(context).profile.first()
            ?.let { NutritionCalculator.dailyTarget(it.toUserProfile(Year.now().value)).kcal } ?: 0
        val kcalByDay = byDay.mapValues { (_, list) -> list.sumOf { it.kcal } }
        val summary = WeeklyReport.summarize(kcalByDay, end, target, length)

        val doc = PdfDocument()
        val file = File(File(context.cacheDir, "exports").apply { mkdirs() }, "fitbite-report-${LocalDate.ofEpochDay(end)}.pdf")
        try {
            val pen = Pen(doc)
            pen.text("FitBite 飲食與體重報告", 20f, INK, bold = true)
            pen.text("${start.date()} ～ ${end.date()}（$length 天）", 11f, SOFT)
            pen.gap(10f)

            pen.heading("重點")
            pen.text("有記錄 ${summary.loggedDays} 天，平均每天 ${summary.averageKcal?.let { "$it 大卡" } ?: "—"}" + if (target > 0) "（目標約 $target 大卡）" else "", 11f, INK)
            if (summary.loggedDays > 0) {
                val finished = WeeklyReport.finishedDays(byDay.keys, end)
                val totals = DiaryMath.totals(entries.filter { it.epochDay in finished })
                val n = finished.size
                pen.text(
                    "平均每天：蛋白質 ${DiaryMath.amount(totals.proteinG / n, totals.partial.protein)} g、碳水 ${DiaryMath.amount(totals.carbG / n, totals.partial.carb)} g、脂肪 ${DiaryMath.amount(totals.fatG / n, totals.partial.fat)} g" +
                        if (totals.partial == DiaryMath.PartialMacros()) "" else "（有些食物沒有這幾項資料，實際會更多）",
                    11f, INK,
                )
                if (target > 0) pen.text("落在目標範圍 ${summary.daysInRange} 天，吃得偏少 ${summary.daysTooLow} 天", 11f, INK)
            }
            water.values.filter { it > 0 }.takeIf { it.isNotEmpty() }?.let {
                pen.text("有記喝水 ${it.size} 天，平均 ${it.average().toInt()} ml", 11f, INK)
            }
            if (weights.isNotEmpty()) {
                val change = weights.last().kg - weights.first().kg
                pen.text(
                    "體重 %.1f kg → %.1f kg（%+.1f kg）".format(weights.first().kg, weights.last().kg, change), 11f, INK,
                )
            }
            metrics.groupBy { it.metric }.forEach { (metric, list) ->
                val sorted = list.sortedBy { it.epochDay }
                pen.text("${metric.labelZh} ${sorted.first().value} → ${sorted.last().value} ${metric.unit}", 11f, INK)
            }

            if (summary.loggedDays > 0) {
                pen.heading("每日熱量")
                pen.bars(if (length > 31) WeeklyReport.weeklyBars(summary.days) else summary.days, target)
                if (length > 31) pen.text("每根是 7 天的平均", 9f, SOFT)
            }
            if (weights.size >= 2) {
                pen.heading("體重變化")
                pen.line(weights)
            }
            if (byDay.isNotEmpty()) {
                pen.heading("每天吃了什麼")
                byDay.toSortedMap(reverseOrder()).forEach { (day, list) -> pen.day(day, list) }
            }
            pen.gap(12f)
            pen.text("熱量與營養素為估算值，僅供參考，不能取代醫療或營養專業建議。", 9f, SOFT)
            pen.finish()
            file.outputStream().use { doc.writeTo(it) }
        } finally {
            doc.close()
        }

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.export", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "FitBite 報告")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        Intent.createChooser(send, "分享 PDF 報告")
    }

    private fun Long.date(): String = LocalDate.ofEpochDay(this).format(DATE)
    private fun Long.short(): String = LocalDate.ofEpochDay(this).format(SHORT)

    /** 由上往下寫，寫滿自動換頁。 */
    private class Pen(private val doc: PdfDocument) {
        private var number = 1
        private var page = newPage()
        private val canvas: Canvas get() = page.canvas
        private var y = MARGIN
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private fun newPage() = doc.startPage(PdfDocument.PageInfo.Builder(W, H, number).create())

        private fun need(height: Float) {
            if (y + height <= H - MARGIN) return
            finish()
            number++
            page = newPage()
            y = MARGIN
        }

        fun finish() {
            set(9f, SOFT)
            canvas.drawText("$number", W / 2f, H - 20f, paint)
            doc.finishPage(page)
        }

        private fun set(size: Float, color: Int, bold: Boolean = false) {
            paint.style = Paint.Style.FILL
            paint.textSize = size
            paint.color = color
            paint.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        fun gap(height: Float) {
            y += height
        }

        fun text(text: String, size: Float, color: Int, bold: Boolean = false, indent: Float = 0f) {
            val width = W - MARGIN * 2 - indent
            var rest = text
            while (rest.isNotEmpty()) {
                need(size * 1.6f)
                set(size, color, bold)
                val n = paint.breakText(rest, true, width, null).coerceAtLeast(1)
                y += size * 1.2f
                canvas.drawText(rest.take(n), MARGIN + indent, y, paint)
                y += size * 0.4f
                rest = rest.drop(n)
            }
        }

        fun heading(text: String) {
            gap(14f)
            need(60f)
            text(text, 14f, ACCENT, bold = true)
            gap(4f)
        }

        fun bars(days: List<WeeklyReport.Day>, target: Int) {
            val height = 110f
            need(height + 24f)
            val top = y
            val bottom = y + height
            val max = maxOf(days.maxOf { it.kcal }, target, 1) * 1.1f
            val slot = (W - MARGIN * 2) / days.size
            val labelEvery = (days.size / 8).coerceAtLeast(1)
            days.forEachIndexed { i, d ->
                val left = MARGIN + slot * i
                set(8f, ACCENT)
                if (d.logged) canvas.drawRect(left + slot * 0.18f, bottom - height * d.kcal / max, left + slot * 0.82f, bottom, paint)
                set(8f, SOFT)
                if (i % labelEvery == 0) canvas.drawText(d.epochDay.short(), left, bottom + 12f, paint)
            }
            paint.color = LINE
            canvas.drawLine(MARGIN, bottom, W - MARGIN, bottom, paint)
            if (target > 0) {
                val t = bottom - height * target / max
                paint.color = SOFT
                canvas.drawLine(MARGIN, t, W - MARGIN, t, paint)
                canvas.drawText("目標 $target", W - MARGIN - 48f, maxOf(t - 3f, top + 6f), paint)
            }
            y = bottom + 20f
        }

        fun line(weights: List<WeighIn>) {
            val height = 90f
            need(height + 24f)
            val top = y + 8f
            val bottom = top + height
            val low = weights.minOf { it.kg } - 0.5
            val high = weights.maxOf { it.kg } + 0.5
            val from = weights.first().epochDay
            val span = (weights.last().epochDay - from).coerceAtLeast(1)
            fun x(w: WeighIn) = MARGIN + 36f + (W - MARGIN * 2 - 40f) * (w.epochDay - from) / span
            fun yOf(kg: Double) = (bottom - height * (kg - low) / (high - low)).toFloat()
            set(8f, SOFT)
            canvas.drawText("%.1f".format(high), MARGIN, top + 6f, paint)
            canvas.drawText("%.1f".format(low), MARGIN, bottom, paint)
            canvas.drawText(from.short(), MARGIN + 36f, bottom + 12f, paint)
            canvas.drawText(weights.last().epochDay.short(), W - MARGIN - 24f, bottom + 12f, paint)
            paint.color = LINE
            canvas.drawLine(MARGIN + 36f, bottom, W - MARGIN, bottom, paint)
            val path = Path()
            weights.forEachIndexed { i, w -> if (i == 0) path.moveTo(x(w), yOf(w.kg)) else path.lineTo(x(w), yOf(w.kg)) }
            paint.color = ACCENT
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.6f
            canvas.drawPath(path, paint)
            paint.strokeWidth = 0f
            y = bottom + 20f
        }

        fun day(day: Long, entries: List<DiaryEntry>) {
            need(40f)
            text("${day.date()}　${entries.sumOf { it.kcal }.toInt()} 大卡", 11f, INK, bold = true)
            entries.groupBy { it.mealType }.toSortedMap().forEach { (meal, list) ->
                text("${meal.labelZh}：" + list.joinToString("、") { "${it.name} ${it.kcal.toInt()}" }, 10f, SOFT, indent = 10f)
            }
            gap(5f)
        }
    }
}

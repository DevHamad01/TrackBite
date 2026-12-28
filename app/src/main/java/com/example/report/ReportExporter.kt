package com.example.report

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.util.Log
import com.example.util.Units
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.time.LocalDate

object ReportExporter {
    /** Writes the report to the cache folder shared through FileProvider; null if that fails. */
    suspend fun export(context: Context, report: Report, pdf: Boolean): File? = withContext(Dispatchers.IO) {
        runCatching {
            val folder = File(context.cacheDir, "exports").apply { mkdirs() }
            val extension = if (pdf) "pdf" else "csv"
            val file = File(folder, "TrackBite_Report_${report.options.start}_to_${report.options.end}.$extension")
            // The byte order mark makes Excel read the CSV as UTF-8.
            if (pdf) file.outputStream().use { PdfWriter(report).write(it) }
            else file.writeText("\uFEFF" + ReportBuilder.toCsv(report))
            file
        }.onFailure { Log.e("TrackBite", "Export failed", it) }.getOrNull()
    }
}

private class PdfWriter(private val report: Report) {
    private val document = PdfDocument()
    private var pageNumber = 0
    private lateinit var page: PdfDocument.Page
    private var y = 0f

    private val title = paint("#2E7D32", 22f, true)
    private val muted = paint("#808080", 11f)
    private val section = paint("#000000", 15f, true)
    private val header = paint("#000000", 11f, true)
    private val body = paint("#444444", 11f)
    private val line = Paint().apply { color = Color.LTGRAY; strokeWidth = 1f }

    private fun paint(hex: String, size: Float, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor(hex); textSize = size; isFakeBoldText = bold
    }

    fun write(out: OutputStream) {
        try {
            startPage()
            draw()
            finishPage()
            document.writeTo(out)
        } finally {
            document.close()
        }
    }

    private fun startPage() {
        page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create())
        y = 50f
    }

    private fun finishPage() {
        page.canvas.drawLine(40f, 800f, 555f, 800f, line)
        page.canvas.drawText("TrackBite report, created ${LocalDate.now()}   Page $pageNumber", 40f, 818f, muted)
        document.finishPage(page)
    }

    private fun text(value: String, paint: Paint, height: Float = 16f) {
        room(height)
        page.canvas.drawText(value, 40f, y, paint)
        y += height
    }

    private fun room(height: Float): Boolean {
        if (y + height <= 790f) return false
        finishPage()
        startPage()
        return true
    }

    private fun columns(paint: Paint, vararg cells: String) {
        val x = floatArrayOf(40f, 120f, 320f, 400f, 460f, 515f)
        cells.forEachIndexed { i, cell -> page.canvas.drawText(cell, x[i], y, paint) }
        y += 16f
    }

    private fun fit(value: String, width: Float): String {
        val single = value.replace(Regex("\\s+"), " ")
        val count = body.breakText(single, true, width, null)
        return if (count >= single.length) single else single.take((count - 1).coerceAtLeast(0)) + "…"
    }

    private fun draw() {
        val options = report.options
        val profile = report.profile
        text("TrackBite Nutrition & Health Report", title, 20f)
        text("Date range: ${options.start} to ${options.end}", muted, 25f)
        text("Daily target", section, 18f)
        text(
            "${profile.targetCalories} kcal  |  Carbs ${profile.targetCarbs}g  |  " +
                "Protein ${profile.targetProtein}g  |  Fat ${profile.targetFat}g", body, 26f
        )
        if (options.summary) {
            val t = report.totals
            val days = report.daysTracked.coerceAtLeast(1)
            text("Nutrient summary (${report.daysTracked} days tracked)", section, 18f)
            text("Food ${t.food} kcal  |  Exercise ${t.exercise} kcal", body)
            text("Total: carbs ${t.carbs}g, protein ${t.protein}g, fat ${t.fat}g", body)
            text(
                "Daily average: ${t.food / days} kcal, carbs ${t.carbs / days}g, " +
                    "protein ${t.protein / days}g, fat ${t.fat / days}g", body, 26f
            )
        }
        if (options.food || options.exercise) {
            text("Logged entries", section, 18f)
            if (report.entries.isEmpty()) {
                text("No entries recorded for this date range.", body, 26f)
            } else {
                val heading = arrayOf("Date", "Name", "Calories", "Carbs", "Protein", "Fat")
                room(16f)
                columns(header, *heading)
                report.entries.forEach {
                    if (room(16f)) columns(header, *heading)
                    columns(
                        body, it.date, fit(it.originalPrompt, 190f), "${it.totalCalories}", "${it.totalCarbs}g",
                        "${it.totalProtein}g", "${it.totalFat}g"
                    )
                }
                y += 10f
            }
        }
        if (options.weight) {
            text("Weight logs", section, 18f)
            if (report.weights.isEmpty()) text("No weight records in this date range.", body)
            report.weights.forEach { text("${it.dateString}: ${Units.formatWeight(it.weightKg, profile.weightUnit)}", body) }
        }
    }
}

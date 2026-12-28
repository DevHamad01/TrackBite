package com.example.report

import com.example.data.model.MealEntry
import com.example.data.model.UserProfile
import com.example.data.model.WeightLog
import com.example.domain.DayTotals
import com.example.domain.NutritionCalculator
import com.example.util.AppDates
import com.example.util.Units
import java.time.LocalDate

data class ReportOptions(
    val start: LocalDate,
    val end: LocalDate,
    val food: Boolean = true,
    val exercise: Boolean = true,
    val weight: Boolean = true,
    val summary: Boolean = true
)

data class Report(
    val options: ReportOptions,
    val profile: UserProfile,
    val entries: List<MealEntry>,
    val weights: List<WeightLog>,
    val totals: DayTotals,
    val daysTracked: Int
)

/** Picks the data for an export. The PDF and the CSV both print this, so they always agree. */
object ReportBuilder {
    fun build(profile: UserProfile, meals: List<MealEntry>, weights: List<WeightLog>, options: ReportOptions): Report {
        fun inRange(text: String) = AppDates.parse(text)?.let { it in options.start..options.end } ?: false

        val entries = meals
            .filter { it.isConfirmed && !it.isAnalyzing && inRange(it.date) }
            .filter { entry ->
                val (food, exercise) = NutritionCalculator.foodAndExercise(entry)
                val isExercise = exercise > 0
                (options.exercise && isExercise) || (options.food && (food > 0 || !isExercise))
            }
            .sortedWith(compareBy({ AppDates.parse(it.date) }, { it.formattedTime }, { it.id }))
        return Report(
            options, profile, entries,
            if (options.weight) weights.filter { inRange(it.dateString) }.sortedBy { it.timestamp } else emptyList(),
            NutritionCalculator.totals(entries),
            entries.map { it.date }.distinct().size
        )
    }

    fun toCsv(report: Report): String = buildString {
        row("Type", "Date", "Time", "Name", "Calories", "Carbs(g)", "Protein(g)", "Fat(g)", "Weight(kg)")
        report.entries.forEach {
            row(
                if (it.totalCalories < 0) "Exercise" else "Meal", it.date, it.formattedTime, it.originalPrompt,
                it.totalCalories, it.totalCarbs, it.totalProtein, it.totalFat, ""
            )
        }
        report.weights.forEach { row("Weight", it.dateString, "", "", "", "", "", "", Units.weightNumber(it.weightKg, Units.KILOGRAM)) }
        if (report.options.summary) {
            val t = report.totals
            row("Total", "", "", "${report.daysTracked} days tracked", t.food - t.exercise, t.carbs, t.protein, t.fat, "")
        }
    }

    private fun StringBuilder.row(vararg cells: Any) {
        append(cells.joinToString(",") { cell(it) }).append("\r\n")
    }

    private fun cell(value: Any): String {
        if (value !is String) return value.toString()
        // A leading = + - @ would be run as a formula by spreadsheet apps.
        val text = if (value.firstOrNull() in setOf('=', '+', '-', '@')) "'$value" else value
        return if (text.any { it in ",\"\r\n" }) "\"${text.replace("\"", "\"\"")}\"" else text
    }
}

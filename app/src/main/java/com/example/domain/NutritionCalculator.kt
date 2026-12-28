package com.example.domain

import com.example.data.model.FoodItem
import com.example.data.model.MealEntry
import com.example.data.model.ai.SmartNutritionParser
import com.example.util.AppDates
import java.time.LocalDate

data class DayTotals(
    val food: Int = 0,
    val exercise: Int = 0,
    val carbs: Int = 0,
    val protein: Int = 0,
    val fat: Int = 0,
    val hasEntries: Boolean = false
) {
    fun remaining(target: Int) = target + exercise - food
}

data class WeekSummary(val start: LocalDate, val days: List<Pair<LocalDate, DayTotals>>, val target: Int) {
    private val tracked = days.map { it.second }.filter { it.hasEntries }
    val end: LocalDate = start.plusDays(6)
    val daysTracked = tracked.size
    val food = tracked.sumOf { it.food }
    val exercise = tracked.sumOf { it.exercise }
    val carbs = tracked.sumOf { it.carbs }
    val protein = tracked.sumOf { it.protein }
    val fat = tracked.sumOf { it.fat }

    /** Positive = under budget. Days without entries are unknown, so they are not counted. */
    val underBudget = tracked.sumOf { it.remaining(target) }
    val averageFood = if (daysTracked == 0) 0 else food / daysTracked
}

/** Every total in the app comes from here, so screens cannot disagree. */
object NutritionCalculator {

    fun totals(entries: List<MealEntry>): DayTotals {
        val counted = entries.filter { it.isConfirmed && !it.isAnalyzing }
        val split = counted.map(::foodAndExercise)
        return DayTotals(
            food = split.sumOf { it.first },
            exercise = split.sumOf { it.second },
            carbs = counted.sumOf { it.totalCarbs },
            protein = counted.sumOf { it.totalProtein },
            fat = counted.sumOf { it.totalFat },
            hasEntries = counted.isNotEmpty()
        )
    }

    /** Food and exercise calories of one entry, both positive. */
    fun foodAndExercise(entry: MealEntry): Pair<Int, Int> {
        val items = SmartNutritionParser.fromJson(entry.itemsJson)
        if (items.size > 1 && items.sumOf { it.calories } == entry.totalCalories) {
            return items.filter { it.calories > 0 }.sumOf { it.calories } to
                -items.filter { it.calories < 0 }.sumOf { it.calories }
        }
        return if (entry.totalCalories >= 0) entry.totalCalories to 0 else 0 to -entry.totalCalories
    }

    fun week(entries: List<MealEntry>, start: LocalDate, target: Int): WeekSummary {
        val byDate = entries.groupBy { it.date }
        val days = (0L..6L).map { offset ->
            val date = start.plusDays(offset)
            date to totals(byDate[AppDates.format(date)].orEmpty())
        }
        return WeekSummary(start, days, target)
    }

    /** Consecutive logged days ending today, or yesterday while today has no entry yet. */
    fun currentStreak(dates: Set<LocalDate>, today: LocalDate): Int {
        val last = if (today in dates) today else today.minusDays(1)
        return generateSequence(last) { it.minusDays(1) }.takeWhile { it in dates }.count()
    }

    fun longestStreak(dates: Set<LocalDate>, today: LocalDate): Int {
        var best = 0
        var run = 0
        var previous: LocalDate? = null
        dates.filter { !it.isAfter(today) }.sorted().forEach { date ->
            run = if (previous?.plusDays(1) == date) run + 1 else 1
            best = maxOf(best, run)
            previous = date
        }
        return best
    }

    /** Grams of carbs, protein and fat for a calorie goal split by percentages. */
    fun macroGrams(calories: Int, carbsPct: Int, proteinPct: Int, fatPct: Int): Triple<Int, Int, Int> =
        Triple(calories * carbsPct / 400, calories * proteinPct / 400, calories * fatPct / 900)

    /** Makes the item breakdown add up to totals the user typed in. */
    fun rescaleItems(
        items: List<FoodItem>, name: String, calories: Int, carbs: Int, protein: Int, fat: Int
    ): List<FoodItem> {
        val mixed = items.any { it.calories < 0 } && items.any { it.calories > 0 }
        if (items.isEmpty() || (mixed && items.sumOf { it.calories } != calories)) {
            return listOf(FoodItem(name.ifBlank { "Entry" }, "1 serving", calories, carbs, protein, fat))
        }
        val cals = distribute(items.map { it.calories }, calories)
        val carb = distribute(items.map { it.carbsGrams }, carbs)
        val prot = distribute(items.map { it.proteinGrams }, protein)
        val fats = distribute(items.map { it.fatGrams }, fat)
        return items.mapIndexed { i, item ->
            item.copy(calories = cals[i], carbsGrams = carb[i], proteinGrams = prot[i], fatGrams = fats[i])
        }
    }

    private fun distribute(values: List<Int>, total: Int): List<Int> {
        val sum = values.sumOf { it.toLong() }
        if (sum == total.toLong()) return values
        if (sum == 0L) return values.indices.map { if (it == 0) total else 0 }
        val shares = values.map { (it * total.toLong() / sum).toInt() }.toMutableList()
        val largest = values.indices.maxBy { kotlin.math.abs(values[it]) }
        shares[largest] += total - shares.sum()
        return shares
    }
}

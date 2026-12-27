package com.example

import com.example.data.model.FoodItem
import com.example.data.model.MealEntry
import com.example.data.model.ai.SmartNutritionParser
import com.example.domain.GoalCalculator
import com.example.domain.NutritionCalculator
import com.example.domain.WeightGoal
import com.example.util.AppDates
import com.example.util.Limits
import com.example.util.Units
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.TimeZone

fun meal(date: LocalDate, calories: Int, carbs: Int = 0, protein: Int = 0, fat: Int = 0, items: List<FoodItem> = emptyList()) =
    MealEntry(
        date = AppDates.format(date), originalPrompt = "test", formattedTime = "12:00",
        itemsJson = if (items.isEmpty()) "" else SmartNutritionParser.toJson(items),
        totalCalories = calories, totalCarbs = carbs, totalProtein = protein, totalFat = fat
    )

class CalculationsTest {
    private val monday = LocalDate.of(2026, 12, 28)

    // --- Dates ---

    @Test fun `dates are zero padded and old unpadded dates still parse`() {
        assertEquals("05 Dec 2026", AppDates.format(LocalDate.of(2026, 12, 5)))
        assertEquals(LocalDate.of(2026, 12, 5), AppDates.parse("5 Dec 2026"))
        assertEquals(LocalDate.of(2026, 12, 5), AppDates.parse("05 Dec 2026"))
        assertNull(AppDates.parse("garbage"))
    }

    @Test fun `picker dates survive in every time zone`() {
        val original = TimeZone.getDefault()
        try {
            listOf("Asia/Karachi", "America/Los_Angeles", "Pacific/Kiritimati", "UTC").forEach {
                TimeZone.setDefault(TimeZone.getTimeZone(it))
                assertEquals(it, monday, AppDates.fromPickerMillis(AppDates.toPickerMillis(monday)))
            }
            assertEquals(1798416000000L, AppDates.toPickerMillis(monday))
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test fun `titles`() {
        assertEquals("Today", AppDates.title(monday, monday))
        assertEquals("Yesterday", AppDates.title(monday.minusDays(1), monday))
        assertEquals("26 Dec 2026", AppDates.title(monday.minusDays(2), monday))
    }

    @Test fun `week start follows the setting`() {
        val sunday = LocalDate.of(2026, 12, 27)
        assertEquals(LocalDate.of(2026, 12, 21), AppDates.weekStart(sunday, AppDates.firstDay("Monday")))
        assertEquals(sunday, AppDates.weekStart(sunday, AppDates.firstDay("Sunday")))
    }

    @Test fun `calendar grid covers the month in whole weeks`() {
        listOf(DayOfWeek.MONDAY, DayOfWeek.SUNDAY).forEach { first ->
            (1..12).forEach { month ->
                val ym = YearMonth.of(2028, month) // leap year
                val grid = AppDates.calendarGrid(ym, first)
                assertTrue(grid.all { it.size == 7 && it[0].dayOfWeek == first })
                assertEquals(ym.lengthOfMonth(), grid.flatten().count { YearMonth.from(it) == ym })
            }
        }
    }

    // --- Totals ---

    @Test fun `exercise adds to the remaining calories`() {
        val totals = NutritionCalculator.totals(listOf(meal(monday, 600, 50, 30, 20), meal(monday, -200)))
        assertEquals(600, totals.food)
        assertEquals(200, totals.exercise)
        assertEquals(1600, totals.remaining(2000))
        assertEquals(50, totals.carbs)
    }

    @Test fun `food and exercise in one entry are both counted`() {
        val items = listOf(FoodItem("Burger", "1", 580, 42, 32, 28), FoodItem("Run", "30 min", -300, 0, 0, 0))
        val totals = NutritionCalculator.totals(listOf(meal(monday, 280, 42, 32, 28, items)))
        assertEquals(580, totals.food)
        assertEquals(300, totals.exercise)
    }

    @Test fun `unfinished entries are not counted`() {
        val totals = NutritionCalculator.totals(listOf(meal(monday, 500).copy(isAnalyzing = true)))
        assertEquals(0, totals.food)
        assertFalse(totals.hasEntries)
    }

    @Test fun `going over the goal gives a negative remainder`() {
        assertEquals(-18_000, NutritionCalculator.totals(listOf(meal(monday, Limits.MAX_CALORIES))).remaining(2000))
    }

    @Test fun `week counts only tracked days`() {
        val week = NutritionCalculator.week(
            listOf(meal(monday, 1500), meal(monday.plusDays(1), 2100), meal(monday.minusDays(1), 9000)), monday, 2000
        )
        assertEquals(2, week.daysTracked)
        assertEquals(3600, week.food)
        assertEquals(400, week.underBudget)
        assertEquals(1800, week.averageFood)
        assertEquals(LocalDate.of(2027, 1, 3), week.end)
    }

    @Test fun `empty week`() {
        val week = NutritionCalculator.week(emptyList(), monday, 2000)
        assertEquals(0, week.underBudget)
        assertEquals(0, week.averageFood)
    }

    @Test fun `streaks`() {
        val dates = setOf(1L, 2L, 3L, 10L, 11L, 12L, 13L).map { monday.minusDays(it) }.toSet()
        assertEquals("yesterday keeps the streak", 3, NutritionCalculator.currentStreak(dates, monday))
        assertEquals(4, NutritionCalculator.currentStreak(dates + monday, monday))
        assertEquals("a missed day ends it", 0, NutritionCalculator.currentStreak(dates, monday.plusDays(1)))
        assertEquals(4, NutritionCalculator.longestStreak(dates, monday))
        assertEquals(0, NutritionCalculator.longestStreak(emptySet(), monday))
        assertEquals("over new year", 2, NutritionCalculator.currentStreak(
            setOf(LocalDate.of(2026, 12, 31), LocalDate.of(2027, 1, 1)), LocalDate.of(2027, 1, 1)))
    }

    @Test fun `macro grams`() {
        assertEquals(Triple(250, 125, 55), NutritionCalculator.macroGrams(2000, 50, 25, 25))
    }

    @Test fun `rescaled items always match the typed totals`() {
        val items = listOf(FoodItem("A", "1", 100, 10, 0, 3), FoodItem("B", "1", 233, 7, 0, 3))
        listOf(1000, 7, 0, -450, Limits.MAX_CALORIES).forEach { calories ->
            val scaled = NutritionCalculator.rescaleItems(items, "x", calories, 91, 13, 5)
            assertEquals(calories, scaled.sumOf { it.calories })
            assertEquals(91, scaled.sumOf { it.carbsGrams })
            assertEquals("protein had no split before", 13, scaled.sumOf { it.proteinGrams })
            assertEquals(5, scaled.sumOf { it.fatGrams })
        }
        assertEquals(50, NutritionCalculator.rescaleItems(emptyList(), "x", 50, 0, 0, 0).single().calories)
    }

    @Test fun `mixed food and exercise collapses when its total is changed`() {
        val items = listOf(FoodItem("A", "1", 100, 0, 0, 0), FoodItem("Run", "1", -99, 0, 0, 0))
        assertEquals(500, NutritionCalculator.rescaleItems(items, "x", 500, 1, 1, 1).single().calories)
    }

    // --- Goal calculator ---

    @Test fun `goal calories`() {
        // Mifflin-St Jeor: 800 + 1125 - 150 + 5 = 1780; x 1.375 = 2447.5
        fun calories(goal: WeightGoal) = GoalCalculator.dailyCalories(goal, 80f, 180f, 30, true, 0.5f)
        assertEquals(2448, calories(WeightGoal.MAINTAIN))
        assertEquals(1898, calories(WeightGoal.LOSE))
        assertEquals(2998, calories(WeightGoal.GAIN))
        assertEquals(1200, GoalCalculator.dailyCalories(WeightGoal.LOSE, 40f, 150f, 80, false, 1f))
    }

    @Test fun `target weight checks`() {
        assertFalse(GoalCalculator.isTargetValid(WeightGoal.LOSE, 70f, 75f))
        assertTrue(GoalCalculator.isTargetValid(WeightGoal.GAIN, 70f, 75f))
        assertFalse(GoalCalculator.isTargetValid(WeightGoal.GAIN, 70f, 70f))
        val range = GoalCalculator.healthyWeightKg(GoalCalculator.heightCm(5, 8))
        assertEquals(55.2f, range.start, 0.1f)
        assertEquals(74.3f, range.endInclusive, 0.1f)
        assertEquals(monday.plusWeeks(10), GoalCalculator.goalDate(monday, 70f, 75f, 0.5f))
    }

    // --- Units and input ---

    @Test fun `weight units`() {
        assertEquals("154.3 lb", Units.formatWeight(70f, Units.POUND))
        assertEquals("70.0 kg", Units.formatWeight(70f, Units.KILOGRAM))
        assertEquals(70f, Units.parseWeightKg("154.3", Units.POUND)!!, 0.05f)
        assertEquals(72.5f, Units.parseWeightKg("72,5", Units.KILOGRAM)!!, 0f)
        listOf("", "abc", "0", "-70", "99999", "NaN", "1e30").forEach {
            assertNull(it, Units.parseWeightKg(it, Units.KILOGRAM))
        }
    }

    @Test fun `liquid units`() {
        assertEquals("0.25L", Units.formatLiquid(1, Units.LITRE))
        assertEquals("2L", Units.formatLiquid(8, Units.LITRE))
        assertEquals("0L", Units.formatLiquid(0, Units.LITRE))
        assertEquals("68 fl oz", Units.formatLiquid(8, Units.FLUID_OUNCE))
    }

    @Test fun `typed numbers outside the limits are rejected`() {
        listOf("", " ", "abc", "-5", "1.5", "20001", "99999999999999").forEach { assertNull(it, Limits.parseCalories(it)) }
        assertEquals(20_000, Limits.parseCalories(" 20000 "))
        assertNull(Limits.parseGoalCalories("499"))
        assertNull(Limits.parsePercent("101"))
    }
}

package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.roundToInt

object Units {
    const val KILOGRAM = "Kilogram (kg)"
    const val POUND = "Pound (lb)"
    const val LITRE = "Litre (L)"
    const val FLUID_OUNCE = "Fluid Ounce (fl oz)"

    private const val LB_PER_KG = 2.2046226f
    private const val LITRES_PER_CUP = 0.25
    private const val OUNCES_PER_CUP = 8.4535

    const val MIN_WEIGHT_KG = 20f
    const val MAX_WEIGHT_KG = 500f

    fun weightLabel(unit: String) = if (unit == POUND) "lb" else "kg"

    fun fromKg(kg: Float, unit: String) = if (unit == POUND) kg * LB_PER_KG else kg

    fun toKg(value: Float, unit: String) = if (unit == POUND) value / LB_PER_KG else value

    fun weightNumber(kg: Float, unit: String): String = String.format(Locale.US, "%.1f", fromKg(kg, unit))

    fun formatWeight(kg: Float, unit: String) = "${weightNumber(kg, unit)} ${weightLabel(unit)}"

    /** Typed weight in the user's unit, as kg; null when it is not a believable weight. */
    fun parseWeightKg(text: String, unit: String): Float? =
        parseDecimal(text)?.let { toKg(it, unit) }?.takeIf { it in MIN_WEIGHT_KG..MAX_WEIGHT_KG }

    fun formatLiquid(cups: Int, unit: String): String =
        if (unit == FLUID_OUNCE) {
            "${(cups * OUNCES_PER_CUP).roundToInt()} fl oz"
        } else {
            val litres = BigDecimal(cups * LITRES_PER_CUP).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
            "${litres.toPlainString()}L"
        }

    fun parseDecimal(text: String): Float? =
        text.trim().replace(',', '.').toFloatOrNull()?.takeIf { it.isFinite() }
}

/** Limits for anything the user or the AI can put into an entry. */
object Limits {
    const val MAX_CALORIES = 20_000
    const val MAX_MACRO_GRAMS = 5_000
    const val MIN_GOAL_CALORIES = 500
    const val MAX_WATER_CUPS = 100
    const val MAX_PROMPT_LENGTH = 1_000

    fun parseCalories(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 0..MAX_CALORIES }
    fun parseMacro(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 0..MAX_MACRO_GRAMS }
    fun parseGoalCalories(text: String): Int? =
        text.trim().toIntOrNull()?.takeIf { it in MIN_GOAL_CALORIES..MAX_CALORIES }
    fun parsePercent(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 0..100 }
}

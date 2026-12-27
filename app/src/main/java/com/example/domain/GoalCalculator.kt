package com.example.domain

import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class WeightGoal(val label: String) { LOSE("Lose Weight"), MAINTAIN("Maintain Weight"), GAIN("Gain Weight") }

/** Mifflin-St Jeor with a lightly active factor; 7700 kcal per kg of body weight. */
object GoalCalculator {
    const val MIN_CALORIES = 1200
    private const val ACTIVITY = 1.375f
    private const val KCAL_PER_KG = 7700f

    fun heightCm(feet: Int, inches: Int) = feet * 30.48f + inches * 2.54f

    fun dailyCalories(
        goal: WeightGoal, weightKg: Float, heightCm: Float, age: Int, male: Boolean, kgPerWeek: Float
    ): Int {
        val bmr = 10 * weightKg + 6.25f * heightCm - 5 * age + if (male) 5 else -161
        val change = kgPerWeek * KCAL_PER_KG / 7
        val calories = bmr * ACTIVITY + when (goal) {
            WeightGoal.LOSE -> -change
            WeightGoal.MAINTAIN -> 0f
            WeightGoal.GAIN -> change
        }
        return calories.roundToInt().coerceAtLeast(MIN_CALORIES)
    }

    /** Weight range for a BMI of 18.5 to 24.9. */
    fun healthyWeightKg(heightCm: Float): ClosedFloatingPointRange<Float> {
        val m2 = (heightCm / 100) * (heightCm / 100)
        return (18.5f * m2)..(24.9f * m2)
    }

    fun isTargetValid(goal: WeightGoal, currentKg: Float, targetKg: Float) = when (goal) {
        WeightGoal.LOSE -> targetKg < currentKg
        WeightGoal.GAIN -> targetKg > currentKg
        WeightGoal.MAINTAIN -> true
    }

    fun goalDate(today: LocalDate, currentKg: Float, targetKg: Float, kgPerWeek: Float): LocalDate =
        today.plusDays(ceil(abs(targetKg - currentKg) / kgPerWeek * 7).toLong())
}

package com.example.data.model.ai

import com.example.data.model.FoodItem
import com.example.util.Limits
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.Locale
import kotlin.math.roundToInt

/** Offline estimates, used when Gemini is not configured or cannot be reached. */
object SmartNutritionParser {

    private val adapter = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        .adapter<List<FoodItem>>(Types.newParameterizedType(List::class.java, FoodItem::class.java))

    data class ParsedMealResult(
        val items: List<FoodItem>,
        val totalCalories: Int,
        val totalCarbs: Int,
        val totalProtein: Int,
        val totalFat: Int
    )

    fun totalsOf(items: List<FoodItem>) = ParsedMealResult(
        items = items,
        totalCalories = items.sumOf { it.calories },
        totalCarbs = items.sumOf { it.carbsGrams },
        totalProtein = items.sumOf { it.proteinGrams },
        totalFat = items.sumOf { it.fatGrams }
    )

    /** Values are for one [unit]; [grams] is what one unit weighs. */
    private class Food(
        words: String, val name: String, val unit: String, val grams: Int,
        val calories: Int, val carbs: Int, val protein: Int, val fat: Int
    ) {
        val pattern = Regex("\\b(?:$words)\\b")
    }

    private class Exercise(words: String, val name: String, val perMinute: Double, val perKm: Double) {
        val pattern = Regex("\\b(?:$words)\\b")
    }

    // The first match wins, so specific dishes come before general ingredients.
    private val foods = listOf(
        Food("chicken parath[ae]s?", "Chicken Paratha", "paratha", 130, 260, 28, 14, 10),
        Food("aloo parath[ae]s?", "Aloo Paratha", "paratha", 130, 240, 35, 6, 9),
        Food("parath[ae]s?", "Paratha", "paratha", 80, 200, 30, 5, 7),
        Food("rotis?|chapatt?is?|phulkas?|naans?", "Roti", "roti", 50, 150, 20, 5, 4),
        Food("biryani", "Chicken Biryani", "plate", 300, 450, 55, 22, 14),
        Food("arbi", "Arbi Ka Salan", "serving", 200, 180, 15, 4, 8),
        Food("salan|curry", "Curry", "serving", 200, 220, 10, 14, 14),
        Food("daa?ls?|lentils?", "Daal", "plate", 200, 180, 25, 12, 3),
        Food("shami|kababs?|kebabs?", "Shami Kabab", "piece", 60, 140, 8, 12, 6),
        Food("burgers?", "Beef Burger", "burger", 220, 580, 42, 32, 28),
        Food("pizzas?", "Pizza", "slice", 110, 280, 32, 12, 11),
        Food("sundaes?|ice ?creams?", "Ice Cream", "cup", 130, 280, 42, 4, 11),
        Food("cake rusks?|rusks?", "Cake Rusk", "piece", 15, 60, 10, 1, 2),
        Food("cakes?", "Tea Cake", "piece", 45, 150, 25, 3, 5),
        Food("nimko", "Nimko", "serving", 25, 120, 12, 2, 7),
        Food("lassi", "Lassi", "glass", 250, 150, 18, 4, 6),
        Food("coke|colas?|pepsi|sodas?", "Cola", "glass", 330, 140, 35, 0, 0),
        Food("raita|yogh?urt", "Yogurt", "serving", 100, 60, 5, 4, 3),
        Food("oats|oatmeal|porridge", "Oatmeal", "bowl", 240, 180, 32, 6, 3),
        Food("(?:full )?fr(?:y|ied) eggs?|eggs? fry|omelett?es?", "Fried Egg", "egg", 50, 90, 1, 6, 7),
        Food("eggs?", "Egg", "egg", 50, 75, 1, 6, 5),
        Food("bread|toasts?", "Bread", "slice", 28, 70, 13, 3, 1),
        Food("fries", "French Fries", "serving", 115, 360, 47, 4, 17),
        Food("chicken", "Chicken", "serving", 100, 165, 0, 31, 4),
        Food("steaks?|beef|mutton|lamb", "Meat", "serving", 100, 250, 0, 26, 17),
        Food("fish|salmon|tuna", "Fish", "serving", 100, 180, 0, 23, 9),
        Food("rice", "Rice", "plate", 200, 260, 56, 5, 1),
        Food("pasta|spaghetti|noodles", "Pasta", "plate", 200, 310, 62, 12, 2),
        Food("salads?", "Salad", "bowl", 150, 60, 9, 3, 2),
        Food("bananas?", "Banana", "piece", 118, 105, 27, 1, 0),
        Food("mango(?:e?s)?", "Mango", "piece", 200, 120, 28, 1, 1),
        Food("oranges?", "Orange", "piece", 130, 62, 15, 1, 0),
        Food("apples?", "Apple", "piece", 150, 80, 20, 0, 0),
        Food("coffees?|lattes?|cappuccinos?", "Coffee", "cup", 240, 60, 8, 2, 2),
        Food("teas?|chai", "Tea", "cup", 200, 40, 5, 1, 1),
        Food("milk", "Milk", "glass", 250, 150, 12, 8, 8),
        Food("juices?", "Juice", "glass", 250, 110, 26, 1, 0),
        Food("water", "Water", "glass", 250, 0, 0, 0, 0)
    )

    private val exercises = listOf(
        Exercise("runs?|ran|running|jog(?:s|ged|ging)?", "Running", 10.0, 62.0),
        Exercise("walk(?:s|ed|ing)?|steps", "Walking", 4.0, 50.0),
        Exercise("cycl(?:e|ed|ing)|bik(?:e|ed|ing)", "Cycling", 7.0, 25.0),
        Exercise("sw[ia]m(?:ming)?", "Swimming", 8.0, 250.0),
        Exercise("yoga|stretching", "Yoga", 3.0, 0.0),
        Exercise("gym|weights|weightlifting|push ?ups?|cricket|football|badminton", "Workout", 6.0, 0.0),
        Exercise("cardio|exercised?|exercising|workouts?", "Cardio Exercise", 5.0, 0.0)
    )

    private val numberWords = mapOf(
        "a" to 1.0, "an" to 1.0, "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0,
        "six" to 6.0, "seven" to 7.0, "eight" to 8.0, "nine" to 9.0, "ten" to 10.0, "half" to 0.5
    )

    private val separators = Regex("\\r?\\n|,(?!\\d{3}\\b)|\\s+and\\s+|\\s+with\\s+|\\s*(?:\\+|&)\\s*", RegexOption.IGNORE_CASE)
    private const val NUM = "(\\d+(?:\\.\\d+)?)"
    private val statedCalories = Regex("$NUM\\s*(?:k?cals?|calories)\\b")
    private val minutes = Regex("$NUM\\s*-?\\s*(?:minutes?|mins?|m)\\b")
    private val hours = Regex("$NUM\\s*-?\\s*(?:hours?|hrs?|h)\\b")
    private val km = Regex("$NUM\\s*(?:km|kms|kilomet(?:er|re)s?)\\b")
    private val steps = Regex("$NUM\\s*steps\\b")
    private val weight = Regex("$NUM\\s*(kg|kilos?|grams?|gms?|g|millilit(?:er|re)s?|ml|lit(?:er|re)s?|l)\\b")
    private val fraction = Regex("^(\\d+)\\s*/\\s*([1-9]\\d*)\\s*")

    // "2% milk", "5 pm" and "7up" are not amounts.
    private const val NOT_AMOUNT = "(?![\\d.]|\\s*(?:%|[ap]m\\b)|up\\b)"
    private val count = Regex("^$NUM$NOT_AMOUNT\\s*x?\\s*")
    private val countInside = Regex("(?<![\\w.])$NUM$NOT_AMOUNT\\s*x?\\s+(?=\\p{L})")
    private val countAfter = Regex("\\bx\\s*$NUM$NOT_AMOUNT\\b")
    private val countWord = Regex("^(${numberWords.keys.joinToString("|")})\\s+(?:an?\\s+)?")
    private val countWordInside = Regex("\\b(${numberWords.keys.filter { it.length > 2 }.joinToString("|")})\\s+")

    fun parsePrompt(prompt: String): ParsedMealResult {
        val items = prompt.split(separators).map { it.trim() }.filter { it.isNotEmpty() }.map(::estimate)
        return totalsOf(items.ifEmpty { listOf(unknown(prompt, 1.0)) })
    }

    private fun estimate(segment: String): FoodItem {
        val text = segment.lowercase(Locale.US).replace(Regex("(?<=\\d),(?=\\d{3}\\b)"), "")
        val exercise = exercises.firstOrNull { it.pattern.containsMatchIn(text) }
        val burned = Regex("\\bburn(?:ed|t)?\\b").containsMatchIn(text)
        val food = foods.firstOrNull { it.pattern.containsMatchIn(text) }

        statedCalories.find(text)?.let { match ->
            val sign = if (exercise != null || burned) -1 else 1
            val name = segment.replaceFirstChar { it.uppercase() }
            return item(name, "1 serving", sign * match.number(), 0.0, 0.0, 0.0)
        }
        if (exercise != null) return exerciseItem(exercise, text)

        weight.find(text)?.let { match ->
            val unit = match.groupValues[2]
            val big = unit.startsWith("k") || unit == "l" || unit.startsWith("lit")
            val grams = match.number() * if (big) 1000 else 1
            val shownUnit = if (unit == "l" || unit.startsWith("lit") || unit.startsWith("m")) "ml" else "g"
            val serving = "${grams.roundToInt()} $shownUnit"
            return if (food != null) food.toItem(serving, grams / food.grams) else unknown(segment, grams / 100, serving)
        }

        val quantity = quantityOf(text)
        return if (food != null) {
            food.toItem("${show(quantity)} ${food.unit}${if (quantity > 1) "s" else ""}", quantity)
        } else {
            unknown(segment, quantity)
        }
    }

    private fun exerciseItem(exercise: Exercise, text: String): FoodItem {
        val distance = km.find(text)?.number() ?: steps.find(text)?.let { it.number() / 1300 }
        if (distance != null && exercise.perKm > 0) {
            val serving = String.format(Locale.US, "%.1f km", distance)
            return item(exercise.name, serving, -distance * exercise.perKm, 0.0, 0.0, 0.0)
        }
        val stated = (hours.find(text)?.number() ?: 0.0) * 60 + (minutes.find(text)?.number() ?: 0.0)
        val duration = if (stated > 0) stated else 30.0
        return item(exercise.name, "${duration.roundToInt()} min", -duration * exercise.perMinute, 0.0, 0.0, 0.0)
    }

    private fun quantityOf(text: String): Double {
        fraction.find(text)?.let { return it.groupValues[1].toDouble() / it.groupValues[2].toDouble() }
        count.find(text)?.let { return it.number() }
        countWord.find(text)?.let { return numberWords.getValue(it.groupValues[1]) }
        // "I had 2 eggs", "eggs x2", "about two eggs"
        (countInside.find(text) ?: countAfter.find(text))?.let { return it.number() }
        return countWordInside.find(text)?.let { numberWords[it.groupValues[1]] } ?: 1.0
    }

    private fun Food.toItem(serving: String, factor: Double) =
        item(name, serving, calories * factor, carbs * factor, protein * factor, fat * factor)

    private fun unknown(segment: String, factor: Double, serving: String = "${show(factor)} serving"): FoodItem {
        val name = segment.trim().replace(count, "").ifBlank { segment.trim() }.ifBlank { "Food Item" }
        return item(name.replaceFirstChar { it.uppercase() }, serving, 150 * factor, 20 * factor, 5 * factor, 4 * factor)
    }

    private fun item(name: String, serving: String, calories: Double, carbs: Double, protein: Double, fat: Double): FoodItem {
        val maxCalories = Limits.MAX_CALORIES.toDouble()
        val maxGrams = Limits.MAX_MACRO_GRAMS.toDouble()
        return FoodItem(
            name = name,
            serving = serving,
            calories = calories.coerceIn(-maxCalories, maxCalories).roundToInt(),
            carbsGrams = carbs.coerceIn(0.0, maxGrams).roundToInt(),
            proteinGrams = protein.coerceIn(0.0, maxGrams).roundToInt(),
            fatGrams = fat.coerceIn(0.0, maxGrams).roundToInt()
        )
    }

    private fun MatchResult.number() = groupValues[1].toDouble()

    private fun show(value: Double) =
        if (value % 1.0 == 0.0 && value < 1e9) value.toLong().toString() else String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')

    fun toJson(items: List<FoodItem>): String = adapter.toJson(items)

    fun fromJson(json: String): List<FoodItem> =
        if (json.isBlank()) emptyList() else runCatching { adapter.fromJson(json) }.getOrNull() ?: emptyList()
}

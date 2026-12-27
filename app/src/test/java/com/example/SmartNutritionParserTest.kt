package com.example

import com.example.data.model.ai.SmartNutritionParser
import com.example.util.Limits
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartNutritionParserTest {
    private fun parse(text: String) = SmartNutritionParser.parsePrompt(text)
    private fun name(text: String) = parse(text).items.first().name

    @Test fun `several foods with counts`() {
        val result = parse("2 boiled eggs with toast")
        assertEquals(listOf("Egg", "Bread"), result.items.map { it.name })
        assertEquals(2 * 75 + 70, result.totalCalories)
        assertEquals("2 eggs", result.items[0].serving)
    }

    @Test fun `minutes are not a count`() {
        assertEquals(-300, parse("30 min run").totalCalories)
        assertEquals(-300, parse("ran for 30 minutes").totalCalories)
        assertEquals(-240, parse("1 hour walk").totalCalories)
        assertEquals(-310, parse("5 km run").totalCalories)
        assertEquals(-385, parse("10,000 steps").totalCalories)
    }

    @Test fun `weights are not a count`() {
        assertEquals(330, parse("200g chicken").totalCalories)
        assertEquals(330, parse("0.2 kg chicken").totalCalories)
        assertEquals(150, parse("250 ml milk").totalCalories)
    }

    @Test fun `fractions, decimals and words`() {
        assertEquals(75, parse("1/2 roti").totalCalories)
        assertEquals(75, parse("half a roti").totalCalories)
        assertEquals(375, parse("2.5 roti").totalCalories)
        assertEquals(450, parse("three rotis").totalCalories)
    }

    @Test fun `the amount can follow other words`() {
        listOf("I had 2 eggs", "about two eggs", "eggs x2", "boiled 2 x eggs", "Breakfast: 2 eggs").forEach {
            assertEquals(it, 150, parse(it).totalCalories)
        }
        assertEquals(Limits.MAX_CALORIES, parse("ate 999999 bananas").totalCalories)
    }

    @Test fun `percentages and times are not amounts`() {
        assertEquals(parse("milk").totalCalories, parse("2% milk").totalCalories)
        assertEquals(parse("milk").totalCalories, parse("12% milk").totalCalories)
        assertEquals(75, parse("egg at 5 pm").totalCalories)
        assertEquals(75, parse("5 pm egg").totalCalories)
    }

    @Test fun `stated calories win`() {
        assertEquals(500, parse("500 calories").totalCalories)
        assertEquals(650, parse("burger 650 kcal").totalCalories)
        assertEquals(-300, parse("burned 300 calories").totalCalories)
    }

    @Test fun `only whole words match`() {
        assertEquals("Meat", name("steak"))
        assertEquals("Eggplant", name("eggplant"))
        assertEquals("Pineapple", name("pineapple"))
        assertTrue(parse("prunes").totalCalories > 0)
        assertEquals("Rice", name("rice"))
        assertEquals("Chicken Biryani", name("chicken biryani"))
    }

    @Test fun `odd input stays within limits`() {
        listOf("", "   ", ",,,", "🍕🍕", "999999999999 burgers", "9".repeat(400) + " eggs", "0 eggs", "\n\n", "1/0 egg").forEach {
            val result = parse(it)
            assertTrue(it.take(20), result.items.isNotEmpty())
            assertTrue(it.take(20), result.totalCalories in 0..Limits.MAX_CALORIES)
        }
    }

    @Test fun `items survive a json round trip and bad json is empty`() {
        val items = parse("2 eggs, \"quoted\" soup").items
        assertEquals(items, SmartNutritionParser.fromJson(SmartNutritionParser.toJson(items)))
        listOf("", "null", "{", "[1,2]").forEach { assertTrue(it, SmartNutritionParser.fromJson(it).isEmpty()) }
    }
}

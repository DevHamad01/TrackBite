package com.example

import android.app.Application
import android.app.Dialog
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.MealEntry
import com.example.data.model.UserProfile
import com.example.data.model.ai.AnalysisIssue
import com.example.data.model.ai.MealAnalysis
import com.example.data.model.ai.MealAnalyzer
import com.example.data.model.ai.SmartNutritionParser
import com.example.data.repository.JournableRepository
import com.example.ui.theme.JournableTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.JournableViewModel
import com.example.util.AppDates
import com.example.util.Units
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.time.LocalDate
import java.time.LocalDateTime

/** Drives the real screens, ViewModel and database together. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class AppUiTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var db: AppDatabase
    private lateinit var repository: JournableRepository
    private lateinit var vm: JournableViewModel
    private var analyzer = MealAnalyzer { MealAnalysis(SmartNutritionParser.parsePrompt(it)) }
    private val today = LocalDate.now()
    private val mainThread = Handler(Looper.getMainLooper())

    @Before fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        repository = JournableRepository(db)
        vm = JournableViewModel(app, repository, { analyzer.analyze(it) }, { }, { LocalDateTime.now() })
        mainThread.post(dialogSizer)
        rule.setContent { JournableTheme { TrackBiteApp(vm) } }
    }

    /**
     * Robolectric measures a wrap-content dialog window twice per pass. With a text field inside, Compose's test
     * loop then never settles, which does not happen on a real device. A fixed window width avoids it.
     */
    private val dialogSizer = object : Runnable {
        private var last: Dialog? = null

        override fun run() {
            val dialog = ShadowDialog.getLatestDialog()
            if (dialog !== last) dialog?.window?.setLayout(1000, ViewGroup.LayoutParams.WRAP_CONTENT)
            last = dialog
            mainThread.postDelayed(this, 1)
        }
    }

    @After fun tearDown() {
        mainThread.removeCallbacks(dialogSizer)
        vm.viewModelScope.cancel()
        db.close()
    }

    private fun waitForText(text: String, substring: Boolean = false) = rule.waitUntil(10_000) {
        rule.onAllNodesWithText(text, substring).fetchSemanticsNodes().isNotEmpty()
    }

    /** The test runs on the main thread, so the ViewModel only makes progress when the main queue is run here. */
    private fun waitUntil(condition: () -> Boolean) = rule.waitUntil(10_000) {
        shadowOf(Looper.getMainLooper()).idle()
        condition()
    }

    private fun waitForMeals(condition: (List<MealEntry>) -> Boolean) = waitUntil { condition(meals()) }
    private fun waitForProfile(condition: (UserProfile) -> Boolean) =
        waitUntil { condition(runBlocking { repository.profileOnce() }) }

    private fun meals() = runBlocking { repository.allMealEntries.first() }
    private fun tap(text: String) = rule.onNodeWithText(text).performClick()
    private fun tapIcon(description: String) = rule.onNodeWithContentDescription(description).performClick()
    private fun back() = rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    private fun open(screen: AppScreen) = rule.runOnUiThread { vm.currentScreen.value = screen }

    private fun log(text: String) {
        val before = meals().size
        rule.onNode(hasSetTextAction()).performTextInput(text)
        tapIcon("Send")
        waitForMeals { it.size == before + 1 && it.none(MealEntry::isAnalyzing) }
    }

    @Test fun `log, edit, adjust, move and delete a meal`() {
        waitForText("🥗 No entries for", substring = true)
        log("2 eggs with toast")
        waitForText("Egg (2 eggs)")
        waitForText("Bread (1 slice)")

        tapIcon("Entry Options")
        tap("Adjust Calories & Macros")
        rule.onNode(hasText("Calories") and hasSetTextAction()).performTextReplacement("")
        rule.onNodeWithText("Submit").assertIsNotEnabled()
        rule.onNode(hasText("Calories") and hasSetTextAction()).performTextReplacement("440")
        rule.onNodeWithText("Submit").performScrollTo().assertIsEnabled().performClick()
        waitForMeals { it.single().totalCalories == 440 }

        tapIcon("Entry Options")
        tap("Edit Entry")
        rule.onNode(hasText("Meal Prompt") and hasSetTextAction()).performTextReplacement("3 eggs")
        tap("Save Changes")
        waitForMeals { it.single().totalCalories == 225 }

        tapIcon("Edit Entry")
        rule.onNode(hasText("3 eggs") and hasSetTextAction()).performTextReplacement("4 eggs")
        tapIcon("Save Edit")
        waitForMeals { it.single().totalCalories == 300 }

        waitForText("Egg (4 eggs)")
        tapIcon("Entry Options")
        tap("Change Date & Time")
        rule.onNodeWithText("${today.year}", substring = true).assertIsDisplayed()
        tap("Submit")
        waitForText("Egg (4 eggs)")

        tapIcon("Entry Options")
        tap("Delete")
        waitForMeals { it.isEmpty() }
        waitForText("🥗 No entries for", substring = true)
    }

    @Test fun `type dropdown turns a meal into exercise`() {
        log("something unusual")
        waitForText("Something unusual (1 serving)")
        tapIcon("Entry Options")
        tap("Adjust Calories & Macros")
        rule.onNode(androidx.compose.ui.test.SemanticsMatcher("select type action") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.label == "Select type"
        }).performClick()
        rule.onAllNodesWithText("Exercise").onLast().performClick()
        rule.onNodeWithText("Submit").performScrollTo().performClick()
        waitForMeals { it.single().totalCalories == -150 }
    }

    @Test fun `date fields open the pickers`() {
        log("tea")
        waitForText("Tea (1 cup)")
        tapIcon("Entry Options")
        tap("Change Date & Time")
        val expected = today.format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", java.util.Locale.US))
        rule.onNodeWithText(expected).assertExists()
        rule.onNode(androidx.compose.ui.test.SemanticsMatcher("select date action") {
            it.config.getOrElseNullable(androidx.compose.ui.semantics.SemanticsActions.OnClick) { null }?.label == "Select Date"
        }).performClick()
        waitForText("OK")
        tap("OK")
        rule.onNodeWithText(expected).assertExists()
    }

    @Test fun `every drawer screen opens and Back returns`() {
        listOf(
            "Daily Goals" to AppScreen.DAILY_GOALS, "Weekly Summary" to AppScreen.WEEKLY_SUMMARY,
            "Weight Tracker" to AppScreen.WEIGHT_TRACKER, "Reminders" to AppScreen.REMINDERS,
            "Water Tracker" to AppScreen.WATER_TRACKER, "Account" to AppScreen.ACCOUNT, "Settings" to AppScreen.SETTINGS
        ).forEach { (title, screen) ->
            tapIcon("Open Drawer Menu")
            tap(title)
            rule.waitForIdle()
            assertEquals(screen, vm.currentScreen.value)
            back()
            rule.waitForIdle()
            assertEquals(AppScreen.DASHBOARD, vm.currentScreen.value)
        }
        tapIcon("Open Drawer Menu")
        tap("Feedback & Support")
        waitForText("Your Message / Feedback")
        tap("Cancel")
        tapIcon("Streak Lightning")
        waitForText("Current Streak")
        rule.onNodeWithText("View Weekly Summary").performScrollTo().performClick()
        waitForText("This week")
        tap("Last week")
        rule.onAllNodesWithText("No entries this week").onFirst().assertExists()
        tapIcon("Share")
        waitForText("Export Report")
    }

    @Test fun `every settings page opens, saves and returns`() {
        open(AppScreen.SETTINGS)
        tap("Liquid Measurement Unit"); tap(Units.FLUID_OUNCE)
        waitForProfile { it.liquidUnit == Units.FLUID_OUNCE }
        tap("Weight Measurement Unit"); tap(Units.POUND)
        waitForProfile { it.weightUnit == Units.POUND }
        tap("First Day of the Week"); tap("Sunday")
        waitForProfile { it.firstDayOfWeek == "Sunday" }
        tap("Notifications"); rule.onNodeWithText("Weekly Report").assertIsDisplayed(); back()
        tap("Upgrade to Premium")
        rule.onNodeWithText("Terms & Privacy").performScrollTo().performClick()
        tap("Privacy Policy"); waitForText("stored on this phone", substring = true); tap("Close")
        tap("Terms of Use"); waitForText("not medical advice", substring = true); tap("Close")
        back()
        rule.onNodeWithText("Export Report").performScrollTo().performClick()
        waitForText("Export PDF")
        tap("Cancel")
        open(AppScreen.DASHBOARD)
        waitForText("Water: 0 fl oz")
    }

    @Test fun `goals save only valid values`() {
        open(AppScreen.DAILY_GOALS)
        fun field(value: String) = rule.onNode(hasText(value) and hasSetTextAction())
        field("2523").performTextReplacement("")
        waitForText("Not saved.", substring = true)
        field("50").performTextReplacement("40")
        rule.waitForIdle()
        assertEquals(2523, runBlocking { repository.profileOnce() }.targetCalories)
        rule.onAllNodesWithText("Not saved.", substring = true).onLast().assertExists()
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextReplacement("2000")
        rule.onAllNodesWithText("25").onFirst().performTextReplacement("35")
        waitForProfile { it.targetCalories == 2000 && it.carbsPct == 40 && it.proteinPct == 35 && it.targetCarbs == 200 }
        back()
        rule.waitForIdle()
        open(AppScreen.DAILY_GOALS)
        waitForText("Carbohydrates 200g")
    }

    @Test fun `goal calculator runs through every step`() {
        open(AppScreen.GOAL_CALCULATOR)
        tap("Lose Weight"); tap("Next")
        waitForText("What's your weight?"); tap("Next")
        waitForText("What's your gender?"); tap("Next")
        waitForText("How tall are you?"); tap("Next")
        waitForText("Recommended range: 55-74 kg")
        rule.onNodeWithText("Next").assertIsNotEnabled() // target equals current weight
        repeat(4) { back(); rule.waitForIdle() }
        waitForText("What's your goal?")
        tap("Maintain Weight")
        repeat(4) { tap("Next") }
        waitForText("How old are you?"); tap("Next")
        waitForText("Daily Calorie Goal")
        rule.onAllNodesWithText("1 million", substring = true).fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }
        tap("Finish")
        waitForProfile { it.targetCalories != 2523 }
        waitForText("Daily Goals")
    }

    @Test fun `weight log and target`() {
        open(AppScreen.WEIGHT_TRACKER)
        rule.onNodeWithText("--").assertExists()
        tapIcon("Add Weight Entry")
        rule.onNodeWithText("Save").assertIsNotEnabled()
        rule.onNode(hasSetTextAction()).performTextReplacement("72.5")
        tap("Save")
        waitForText("72.5 kg")
        tap("Target Weight")
        rule.onNode(hasSetTextAction()).performTextReplacement("68")
        tap("Save")
        waitForText("68.0 kg")
        listOf("Week", "Month", "Year", "All time").forEach { tap(it) }
        rule.onNodeWithContentDescription("Delete weight entry").performScrollTo().performClick()
        waitForText("No entries yet.", substring = true)
    }

    @Test fun `water counts and goal`() {
        waitForText("8 Cups Remaining")
        repeat(3) { tapIcon("Increase Water Intake") }
        waitForText("3 Cups")
        waitForText("Water: 0.75L")
        open(AppScreen.WATER_TRACKER)
        rule.onNode(hasSetTextAction()).performTextReplacement("")
        waitForText("Not saved.", substring = true)
        rule.onNode(hasSetTextAction()).performTextReplacement("10")
        waitForText("Water Goal (2.5L)")
        back()
        waitForText("7 Cups Remaining")
        open(AppScreen.WATER_TRACKER)
        tap("Enable Water Tracker")
        waitForProfile { !it.waterTrackerEnabled }
        back()
        rule.waitForIdle()
        assertTrue(rule.onAllNodesWithText("3 Cups").fetchSemanticsNodes().isEmpty())
    }

    @Test fun `account is saved and a bad address is refused`() {
        open(AppScreen.ACCOUNT)
        rule.onAllNodes(hasSetTextAction()).onFirst().performTextInput("Test Person")
        rule.onAllNodes(hasSetTextAction()).onLast().performTextInput("nope")
        rule.onNodeWithText("Submit").assertIsNotEnabled()
        rule.onAllNodes(hasSetTextAction()).onLast().performTextReplacement("a@example.com")
        tap("Submit")
        waitForProfile { it.fullName == "Test Person" && it.email == "a@example.com" }
        open(AppScreen.ACCOUNT)
        rule.onNodeWithText("Test Person").assertExists()
        tap("To permanently delete your account and all associated data, click here.")
        tap("Cancel")
    }

    @Test fun `calendar opens a past day and logs to it`() {
        val day = today.withDayOfMonth(1).minusDays(1).withDayOfMonth(5)
        tapIcon("Toggle Calendar Dropdown")
        rule.waitForIdle()
        rule.runOnUiThread { vm.visibleMonth.value = java.time.YearMonth.from(day) }
        rule.waitForIdle()
        rule.onAllNodesWithText("5").onFirst().performClick()
        waitForText(AppDates.format(day))
        log("tea")
        assertEquals(AppDates.format(day), meals().single().date)
        tapIcon("Back to Today")
        waitForText("Today")
        assertEquals(today, vm.selectedDate.value)
    }

    @Test fun `saved entries sheet`() {
        log("tea")
        tapIcon("Saved Entries")
        waitForText("Recent Entries")
        tapIcon("Save entry")
        waitUntil { runBlocking { repository.savedEntries.first() }.size == 1 }
        waitUntil {
            rule.onAllNodes(hasContentDescription("Remove from saved entries")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onAllNodesWithText("tea").onLast().performClick()
        waitForMeals { it.size == 2 && it.none(MealEntry::isAnalyzing) }
    }

    @Test fun `offline estimates are labelled`() {
        analyzer = MealAnalyzer { MealAnalysis(SmartNutritionParser.parsePrompt(it), AnalysisIssue.OFFLINE) }
        log("2 eggs")
        waitForText("Offline estimate", substring = true)
    }
}

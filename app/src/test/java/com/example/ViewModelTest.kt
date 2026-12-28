package com.example

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.AnalysisSource
import com.example.data.model.MealEntry
import com.example.data.model.UserProfile
import com.example.data.model.ai.AnalysisIssue
import com.example.data.model.ai.MealAnalysis
import com.example.data.model.ai.MealAnalyzer
import com.example.data.model.ai.SmartNutritionParser
import com.example.data.repository.JournableRepository
import com.example.reminders.Reminder
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.JournableViewModel
import com.example.util.Units
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewModelTest {
    private lateinit var db: AppDatabase
    private lateinit var repository: JournableRepository
    private var clock = LocalDateTime.of(2026, 12, 31, 23, 50)
    private var analyzer = MealAnalyzer { MealAnalysis(SmartNutritionParser.parsePrompt(it)) }
    private var analyses = 0
    private val synced = mutableListOf<UserProfile>()
    private val models = mutableListOf<JournableViewModel>()

    @Before fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase::class.java)
            .allowMainThreadQueries().build()
        repository = JournableRepository(db)
    }

    @After fun tearDown() {
        models.forEach { it.viewModelScope.cancel() }
        db.close()
        Dispatchers.resetMain()
    }

    private fun model() = JournableViewModel(
        ApplicationProvider.getApplicationContext<Application>(), repository,
        { analyses++; analyzer.analyze(it) }, { synced += it }, { clock }
    ).also { models += it }

    private fun <T> Flow<T>.await(condition: (T) -> Boolean): T = runBlocking { withTimeout(10_000) { first(condition) } }

    private fun JournableViewModel.log(text: String): MealEntry {
        val before = allMealEntries.await { true }.size.let { runBlocking { repository.allMealEntries.first().size } }
        inputText.value = text
        submitInput()
        val rows = repository.allMealEntries.await { it.size == before + 1 && it.none(MealEntry::isAnalyzing) }
        isProcessingAi.await { !it }
        return rows.first()
    }

    @Test fun `logging updates the day's totals and clears the input`() {
        val vm = model()
        vm.log("2 eggs")
        vm.log("30 min run")
        val metrics = vm.summaryMetrics.await { it.foodCalories == 150 && it.exerciseCalories == 300 }
        assertEquals(metrics.targetCalories + 150, metrics.remainingCalories)
        assertEquals("", vm.inputText.value)
        assertEquals(1, vm.streak.await { it.current == 1 }.longest)
        assertEquals(150, vm.currentWeek.await { it.daysTracked == 1 && it.exercise == 300 }.food)
    }

    @Test fun `blank input logs nothing`() {
        val vm = model()
        vm.inputText.value = "  \n "
        vm.submitInput()
        assertFalse(vm.isProcessingAi.value)
        assertTrue(runBlocking { repository.allMealEntries.first() }.isEmpty())
    }

    @Test fun `goals and settings survive an app restart`() {
        val first = model()
        first.saveGoals(1800, 40, 30, 30)
        first.updateSettings { it.copy(weightUnit = Units.POUND, waterGoalCups = 12) }
        repository.userProfile.await { it.waterGoalCups == 12 && it.targetCalories == 1800 }

        val second = model()
        val profile = second.userProfile.await { it.targetCalories == 1800 }
        assertEquals(180, profile.targetCarbs)
        assertEquals(135, profile.targetProtein)
        assertEquals(60, profile.targetFat)
        assertEquals(Units.POUND, profile.weightUnit)
        assertEquals(12, second.waterLogForSelectedDate.await { it.targetCups == 12 }.targetCups)
    }

    @Test fun `the day rolls over at midnight`() {
        val vm = model()
        vm.log("2 eggs")
        clock = LocalDateTime.of(2027, 1, 1, 0, 5)
        vm.refreshToday()
        assertEquals(LocalDate.of(2027, 1, 1), vm.selectedDate.value)
        assertEquals("Today", vm.displayDateTitle.await { true })
        assertTrue(vm.entriesForSelectedDate.await { it != null && it.isEmpty() }!!.isEmpty())
        assertEquals("yesterday still counts", 1, vm.streak.await { it.current == 1 }.current)
        assertEquals("01 Jan 2027", vm.log("tea").date)
        assertEquals(LocalDate.of(2027, 1, 1), vm.weekDaysStrip.await { it.lastOrNull()?.isSelected == true }.last().date)
    }

    @Test fun `browsing an old day is not interrupted at midnight`() {
        val vm = model()
        val old = LocalDate.of(2026, 12, 5)
        vm.selectDate(old)
        clock = clock.plusHours(1)
        vm.refreshToday()
        assertEquals(old, vm.selectedDate.value)
        assertEquals("05 Dec 2026", vm.log("2 eggs").date)
        vm.selectDate(LocalDate.of(2027, 1, 5))
        assertEquals("future days are refused", old, vm.selectedDate.value)
    }

    @Test fun `editing, moving and deleting an old entry`() {
        val vm = model()
        vm.selectDate(LocalDate.of(2026, 12, 5))
        val entry = vm.log("2 eggs with toast")
        vm.updateMealMacros(entry, 500, 50, 20, 10)
        val edited = repository.allMealEntries.await { it.single().totalCalories == 500 }.single()
        assertEquals(500, SmartNutritionParser.fromJson(edited.itemsJson).sumOf { it.calories })
        assertEquals(AnalysisSource.MANUAL, edited.analysisSource)

        vm.updateMealDateTime(entry, LocalDate.of(2026, 12, 7), LocalTime.of(7, 5))
        val moved = repository.allMealEntries.await { it.single().date == "07 Dec 2026" }.single()
        assertEquals("07:05", moved.formattedTime)
        assertEquals("the stale copy did not undo the edit", 500, moved.totalCalories)

        vm.openEntryOptions(moved)
        vm.deleteActiveOptionEntry()
        repository.allMealEntries.await { it.isEmpty() }
        assertNull(vm.activeOptionEntry.value)
    }

    @Test fun `edit dialog analyses new text but keeps typed numbers`() {
        val vm = model()
        val entry = vm.log("2 eggs")
        vm.saveEditedEntry(entry, "3 eggs", 150, entry.totalCarbs, entry.totalProtein, entry.totalFat)
        val renamed = repository.allMealEntries.await { it.single().totalCalories == 225 }.single()
        vm.saveEditedEntry(renamed, "omelette", 400, 1, 2, 3)
        val typed = repository.allMealEntries.await { it.single().totalCalories == 400 }.single()
        assertEquals("omelette", SmartNutritionParser.fromJson(typed.itemsJson).single().name)
    }

    @Test fun `a repeated meal reuses the corrected numbers`() {
        val vm = model()
        vm.updateMealMacros(vm.log("my breakfast"), 777, 7, 7, 7)
        repository.allMealEntries.await { it.single().totalCalories == 777 }
        val before = analyses
        assertEquals(777, vm.log("My Breakfast").totalCalories)
        assertEquals(before, analyses)
        assertEquals(1, vm.recentEntriesList.await { it.isNotEmpty() }.size)
    }

    @Test fun `AI failure is reported, labelled and can be retried`() {
        analyzer = MealAnalyzer { MealAnalysis(SmartNutritionParser.parsePrompt(it), AnalysisIssue.OFFLINE) }
        val vm = model()
        val entry = vm.log("2 eggs")
        assertEquals(AnalysisSource.OFFLINE, entry.analysisSource)
        assertEquals(AnalysisIssue.OFFLINE.message, vm.messages.await { true })
        analyzer = MealAnalyzer { MealAnalysis(SmartNutritionParser.parsePrompt("3 eggs")) }
        vm.reanalyzeMealEntry(entry, entry.originalPrompt)
        assertEquals(225, repository.allMealEntries.await { it.single().analysisSource == AnalysisSource.AI }.single().totalCalories)
    }

    @Test fun `an unexpected error frees the send button and is reported`() {
        analyzer = MealAnalyzer { error("boom") }
        val vm = model()
        vm.inputText.value = "2 eggs"
        vm.submitInput()
        assertTrue(vm.messages.await { true }.contains("went wrong"))
        assertFalse(vm.isProcessingAi.await { !it })
    }

    @Test fun `analysis cut off by a restart is finished`() {
        analyzer = MealAnalyzer { CompletableDeferred<MealAnalysis>().await() }
        val first = model()
        first.inputText.value = "2 eggs"
        first.submitInput()
        repository.allMealEntries.await { it.size == 1 }
        first.viewModelScope.cancel()
        analyzer = MealAnalyzer { MealAnalysis(SmartNutritionParser.parsePrompt(it)) }
        model()
        assertEquals(150, repository.allMealEntries.await { !it.single().isAnalyzing }.single().totalCalories)
    }

    @Test fun `changes made during analysis are kept`() {
        val gate = CompletableDeferred<Unit>()
        analyzer = MealAnalyzer { gate.await(); MealAnalysis(SmartNutritionParser.parsePrompt(it)) }
        val vm = model()
        vm.inputText.value = "2 eggs"
        vm.submitInput()
        val pending = repository.allMealEntries.await { it.size == 1 }.single()
        vm.updateMealDateTime(pending, LocalDate.of(2026, 12, 1), LocalTime.NOON)
        repository.allMealEntries.await { it.single().date == "01 Dec 2026" }
        gate.complete(Unit)
        val done = repository.allMealEntries.await { !it.single().isAnalyzing }.single()
        assertEquals("01 Dec 2026", done.date)
        assertEquals(150, done.totalCalories)
    }

    @Test fun `entries are listed by time`() {
        val vm = model()
        val late = vm.log("2 eggs")
        vm.log("tea")
        vm.updateMealDateTime(late, LocalDate.of(2026, 12, 31), LocalTime.of(23, 59))
        vm.entriesForSelectedDate.await { it?.firstOrNull()?.formattedTime == "23:59" }
    }

    @Test fun `saving is a toggle and never duplicates`() {
        val vm = model()
        vm.openEntryOptions(vm.log("2 eggs"))
        vm.toggleActiveOptionEntrySaved()
        val saved = repository.allMealEntries.await { it.single().isSaved }.single()
        vm.setSaved("2 EGGS", true)
        assertEquals(1, vm.savedEntriesList.await { it.singleOrNull()?.promptText == "2 EGGS" }.size)
        assertTrue(vm.log("2 eggs").isSaved)
        vm.openEntryOptions(saved)
        vm.toggleActiveOptionEntrySaved()
        repository.allMealEntries.await { rows -> rows.none { it.isSaved } }
        vm.savedEntriesList.await { it.isEmpty() }
    }

    @Test fun `fast water taps all count and stay in range`() {
        val vm = model()
        runBlocking { (1..30).map { async(Dispatchers.IO) { repository.addWater("31 Dec 2026", 1) } }.awaitAll() }
        vm.waterLogForSelectedDate.await { it.cups == 30 }
        repeat(35) { vm.decrementWater() }
        assertEquals(0, vm.waterLogForSelectedDate.await { it.cups == 0 }.cups)
        runBlocking { repository.addWater("31 Dec 2026", 5000) }
        vm.waterLogForSelectedDate.await { it.cups == 100 }
    }

    @Test fun `a back-dated weigh-in is not the current weight`() {
        val vm = model()
        vm.addWeightLog(80f, LocalDate.of(2026, 12, 31), LocalTime.of(8, 0))
        vm.addWeightLog(90f, LocalDate.of(2026, 12, 1), LocalTime.of(8, 0))
        val logs = vm.weightLogs.await { it.size == 2 }
        assertEquals(80f, logs.first().weightKg)
        vm.deleteWeightLog(logs.first().id)
        vm.weightLogs.await { it.singleOrNull()?.weightKg == 90f }
    }

    @Test fun `goal calculator keeps the macro split and saves the target weight`() {
        val vm = model()
        vm.saveGoals(2000, 40, 40, 20)
        vm.currentScreen.value = AppScreen.GOAL_CALCULATOR
        vm.finishGoalCalculator(3000, 65f)
        val profile = repository.userProfile.await { it.targetCalories == 3000 }
        assertEquals(300, profile.targetCarbs)
        assertEquals(66, profile.targetFat)
        assertEquals(65f, profile.targetWeightKg)
        vm.currentScreen.await { it == AppScreen.DAILY_GOALS }
    }

    @Test fun `reminders are stored and scheduled`() {
        val vm = model()
        vm.setReminder(Reminder.EVENING, true)
        repository.userProfile.await { it.reminderEvening }
        vm.setFirstDayOfWeek("Sunday")
        repository.userProfile.await { it.firstDayOfWeek == "Sunday" }
        runBlocking { withTimeout(10_000) { while (synced.lastOrNull()?.firstDayOfWeek != "Sunday") kotlinx.coroutines.delay(10) } }
        assertTrue(synced.last().reminderEvening)
    }

    @Test fun `delete everything resets to defaults`() {
        val vm = model()
        vm.log("2 eggs")
        vm.saveGoals(1800, 40, 30, 30)
        repository.userProfile.await { it.targetCalories == 1800 }
        vm.clearAllUserData()
        repository.userProfile.await { it == UserProfile() }
        assertTrue(runBlocking { repository.allMealEntries.first() }.isEmpty())
        assertTrue(runBlocking { repository.recentEntries.first() }.isEmpty())
    }

    @Test fun `every screen leads back to the dashboard`() {
        AppScreen.entries.filter { it != AppScreen.LOGIN }.forEach { screen ->
            val path = generateSequence(screen) { it.parent }.toList()
            assertEquals(AppScreen.DASHBOARD, path.last())
            assertTrue(path.size <= 3)
        }
    }
}

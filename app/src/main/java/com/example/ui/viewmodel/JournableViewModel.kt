package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.AnalysisSource
import com.example.data.model.MealEntry
import com.example.data.model.SavedEntry
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog
import com.example.data.model.WeightLog
import com.example.data.model.ai.GeminiAiService
import com.example.data.model.ai.MealAnalyzer
import com.example.data.model.ai.SmartNutritionParser
import com.example.data.repository.JournableRepository
import com.example.domain.NutritionCalculator
import com.example.domain.WeekSummary
import com.example.reminders.AlarmReminderScheduler
import com.example.reminders.Reminder
import com.example.reminders.ReminderScheduler
import com.example.util.AppDates
import com.example.util.Limits
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class DateInfo(
    val date: LocalDate,
    val dayOfWeek: String, // e.g. "Sat"
    val dayOfMonth: String, // e.g. "28"
    val isSelected: Boolean
)

data class SummaryMetrics(
    val foodCalories: Int = 0,
    val exerciseCalories: Int = 0,
    val targetCalories: Int = 2523,
    val remainingCalories: Int = 2523,
    val carbsGrams: Int = 0,
    val targetCarbsGrams: Int = 315,
    val proteinGrams: Int = 0,
    val targetProteinGrams: Int = 157,
    val fatGrams: Int = 0,
    val targetFatGrams: Int = 70
)

data class StreakStats(val current: Int = 0, val longest: Int = 0, val loggedDates: Set<LocalDate> = emptySet())

enum class AppScreen {
    DASHBOARD,
    DAILY_GOALS,
    GOAL_CALCULATOR,
    WEEKLY_SUMMARY,
    WEIGHT_TRACKER,
    STREAK,
    ACCOUNT,
    REMINDERS,
    SETTINGS,
    SETTINGS_LIQUID_UNIT,
    SETTINGS_WEIGHT_UNIT,
    SETTINGS_FIRST_DAY,
    SETTINGS_NOTIFICATIONS,
    SETTINGS_TERMS_PRIVACY,
    WATER_TRACKER,
    LOGIN,
    ADJUST_MACROS,
    CHANGE_DATE_TIME;

    /** Where Back goes; null means leave the app. */
    val parent: AppScreen?
        get() = when (this) {
            DASHBOARD, LOGIN -> null
            GOAL_CALCULATOR -> DAILY_GOALS
            SETTINGS_LIQUID_UNIT, SETTINGS_WEIGHT_UNIT, SETTINGS_FIRST_DAY, SETTINGS_NOTIFICATIONS,
            SETTINGS_TERMS_PRIVACY -> SETTINGS
            else -> DASHBOARD
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class JournableViewModel(
    application: Application,
    private val repository: JournableRepository,
    private val analyzer: MealAnalyzer,
    private val reminders: ReminderScheduler,
    private val now: () -> LocalDateTime
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application,
        JournableRepository(AppDatabase.getInstance(application)),
        GeminiAiService(),
        AlarmReminderScheduler(application),
        { LocalDateTime.now() }
    )

    private fun <T> Flow<T>.state(initial: T): StateFlow<T> =
        stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), initial)

    private val messageChannel = Channel<String>(Channel.BUFFERED)

    /** One-off texts for the user. */
    val messages: Flow<String> = messageChannel.receiveAsFlow()

    private fun launchSafely(block: suspend () -> Unit): Job = viewModelScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("TrackBite", "Operation failed", e)
            messageChannel.trySend("Something went wrong and the change was not saved. Please try again.")
        }
    }

    // --- Dates ---

    private val todayState = MutableStateFlow(now().toLocalDate())
    val today: StateFlow<LocalDate> = todayState.asStateFlow()
    val selectedDate = MutableStateFlow(todayState.value)
    val visibleMonth = MutableStateFlow(YearMonth.from(todayState.value))

    /** Called while the app is visible, so the day rolls over at midnight. */
    fun refreshToday() {
        val current = now().toLocalDate()
        val previous = todayState.value
        if (current == previous) return
        todayState.value = current
        if (selectedDate.value == previous || selectedDate.value.isAfter(current)) selectDate(current)
    }

    val displayDateTitle: StateFlow<String> = combine(selectedDate, today, AppDates::title).state("Today")

    fun selectDate(date: LocalDate) {
        if (date.isAfter(todayState.value)) return
        selectedDate.value = date
        visibleMonth.value = YearMonth.from(date)
    }

    fun resetToToday() {
        refreshToday()
        selectDate(todayState.value)
        isCalendarExpanded.value = false
    }

    // --- Data ---

    val userProfile: StateFlow<UserProfile> = repository.userProfile.state(UserProfile())
    val weightLogs: StateFlow<List<WeightLog>> = repository.weightLogs.state(emptyList())
    val allMealEntries: StateFlow<List<MealEntry>> = repository.allMealEntries.state(emptyList())
    val savedEntriesList: StateFlow<List<SavedEntry>> = repository.savedEntries.state(emptyList())
    val recentEntriesList: StateFlow<List<SavedEntry>> = repository.recentEntries.state(emptyList())

    /** Null until the first read from the database. */
    val entriesForSelectedDate: StateFlow<List<MealEntry>?> = selectedDate
        .flatMapLatest { repository.getEntriesForDate(AppDates.format(it)) }
        .map<List<MealEntry>, List<MealEntry>?> { it }
        .state(null)

    val waterLogForSelectedDate: StateFlow<WaterLog> = combine(
        selectedDate.flatMapLatest { date ->
            val key = AppDates.format(date)
            repository.getWaterLogForDate(key).map { it ?: WaterLog(key) }
        },
        userProfile
    ) { log, profile -> log.copy(targetCups = profile.waterGoalCups) }.state(WaterLog(""))

    val loggedDates: StateFlow<Set<LocalDate>> = repository.loggedDates
        .map { dates -> dates.mapNotNull(AppDates::parse).toSet() }.state(emptySet())

    val streak: StateFlow<StreakStats> = combine(loggedDates, today) { dates, day ->
        StreakStats(NutritionCalculator.currentStreak(dates, day), NutritionCalculator.longestStreak(dates, day), dates)
    }.state(StreakStats())

    val currentWeek: StateFlow<WeekSummary> = combine(allMealEntries, userProfile, today) { entries, profile, day ->
        weekOf(entries, profile, day)
    }.state(weekOf(emptyList(), UserProfile(), todayState.value))

    private fun weekOf(entries: List<MealEntry>, profile: UserProfile, day: LocalDate) = NutritionCalculator.week(
        entries, AppDates.weekStart(day, AppDates.firstDay(profile.firstDayOfWeek)), profile.targetCalories
    )

    val summaryMetrics: StateFlow<SummaryMetrics> = combine(entriesForSelectedDate, userProfile) { entries, profile ->
        val totals = NutritionCalculator.totals(entries.orEmpty())
        SummaryMetrics(
            foodCalories = totals.food,
            exerciseCalories = totals.exercise,
            targetCalories = profile.targetCalories,
            remainingCalories = totals.remaining(profile.targetCalories),
            carbsGrams = totals.carbs,
            targetCarbsGrams = profile.targetCarbs,
            proteinGrams = totals.protein,
            targetProteinGrams = profile.targetProtein,
            fatGrams = totals.fat,
            targetFatGrams = profile.targetFat
        )
    }.state(SummaryMetrics())

    /** Seven days ending today. */
    val weekDaysStrip: StateFlow<List<DateInfo>> = combine(selectedDate, today) { selected, day ->
        (6L downTo 0L).map { back ->
            val date = day.minusDays(back)
            DateInfo(date, date.format(DAY_NAME), date.format(DAY_NUMBER), date == selected)
        }
    }.state(emptyList())

    // --- Navigation and overlays ---

    val currentScreen = MutableStateFlow(AppScreen.DASHBOARD) // Auth flow hidden for now
    val isCalendarExpanded = MutableStateFlow(false)
    val isSavedEntriesSheetOpen = MutableStateFlow(false)
    val activeOptionEntry = MutableStateFlow<MealEntry?>(null)
    val editEntryDialogTarget = MutableStateFlow<MealEntry?>(null)
    val selectedMealEntryForEdit = MutableStateFlow<MealEntry?>(null)
    val showFeedbackDialog = MutableStateFlow(false)
    val isLoggedIn = MutableStateFlow(true)

    fun goBack() {
        currentScreen.value = currentScreen.value.parent ?: return
    }

    fun loginUser(email: String) {
        if (email.isNotBlank()) launchSafely { repository.updateProfile { it.copy(email = email.trim()) } }
        isLoggedIn.value = true
        currentScreen.value = AppScreen.DASHBOARD
    }

    // --- Logging ---

    /** Compose state, not a flow: a text field fed by a flow lags behind and doubles or drops letters. */
    val inputText = mutableStateOf("")
    val isProcessingAi = MutableStateFlow(false)

    init {
        launchSafely {
            repository.ensureProfile()
            reminders.sync(repository.profileOnce())
        }
        // Entries whose analysis was cut off when the app was closed.
        launchSafely { repository.pendingEntries().forEach { analyze(it.id, it.originalPrompt) } }
    }

    fun submitInput() {
        if (isProcessingAi.value) return
        val text = inputText.value
        inputText.value = ""
        logPrompt(text)
    }

    fun logSavedOrRecentEntry(promptText: String) {
        isSavedEntriesSheetOpen.value = false
        logPrompt(promptText)
    }

    private fun logPrompt(text: String) {
        val prompt = text.trim().take(Limits.MAX_PROMPT_LENGTH)
        if (prompt.isEmpty()) return
        refreshToday()
        val date = AppDates.format(selectedDate.value)
        val time = AppDates.formatTime(now().toLocalTime())
        isProcessingAi.value = true
        launchSafely {
            try {
                val known = repository.lastTrusted(prompt)
                val isSaved = repository.isFavorite(prompt)
                if (known != null) {
                    repository.insertMealEntry(
                        known.copy(id = 0, date = date, formattedTime = time, originalPrompt = prompt, isSaved = isSaved)
                    )
                } else {
                    val id = repository.insertMealEntry(
                        MealEntry(
                            date = date, originalPrompt = prompt, formattedTime = time, itemsJson = "",
                            totalCalories = 0, totalCarbs = 0, totalProtein = 0, totalFat = 0,
                            isSaved = isSaved, isAnalyzing = true
                        )
                    )
                    analyze(id, prompt)
                }
            } finally {
                isProcessingAi.value = false
            }
        }
    }

    private suspend fun analyze(id: Long, prompt: String) {
        val analysis = analyzer.analyze(prompt)
        if (repository.completeAnalysis(id, prompt, analysis)) {
            analysis.issue?.message?.let { messageChannel.trySend(it) }
        }
    }

    /** Analyses an entry again. Unchanged text is only worth retrying after an offline estimate. */
    fun reanalyzeMealEntry(entry: MealEntry, newPrompt: String) {
        val prompt = newPrompt.trim().take(Limits.MAX_PROMPT_LENGTH)
        if (prompt.isEmpty()) return
        if (prompt == entry.originalPrompt && entry.analysisSource != AnalysisSource.OFFLINE) return
        launchSafely {
            repository.modifyMeal(entry.id) { it.copy(originalPrompt = prompt, isAnalyzing = true) }
            analyze(entry.id, prompt)
        }
    }

    // --- Editing entries ---

    fun openEntryOptions(entry: MealEntry) {
        activeOptionEntry.value = entry
    }

    fun closeEntryOptions() {
        activeOptionEntry.value = null
    }

    fun deleteActiveOptionEntry() {
        val target = activeOptionEntry.value ?: return
        activeOptionEntry.value = null
        launchSafely { repository.deleteMealEntry(target.id) }
    }

    fun toggleActiveOptionEntrySaved() {
        val target = activeOptionEntry.value ?: return
        activeOptionEntry.value = null
        setSaved(target.originalPrompt, !target.isSaved)
    }

    fun setSaved(prompt: String, saved: Boolean) {
        launchSafely { if (saved) repository.saveFavorite(prompt) else repository.removeFavorite(prompt) }
    }

    fun openEditEntryDialog(entry: MealEntry) {
        editEntryDialogTarget.value = entry
        activeOptionEntry.value = null
    }

    /** New text alone is analysed again; numbers the user typed always win. */
    fun saveEditedEntry(entry: MealEntry, newPrompt: String, calories: Int, carbs: Int, protein: Int, fat: Int) {
        editEntryDialogTarget.value = null
        val prompt = newPrompt.trim().ifEmpty { entry.originalPrompt }
        val sameNumbers = calories == entry.totalCalories && carbs == entry.totalCarbs &&
            protein == entry.totalProtein && fat == entry.totalFat
        when {
            sameNumbers && prompt == entry.originalPrompt -> Unit
            sameNumbers -> reanalyzeMealEntry(entry, prompt)
            else -> setNumbers(entry.id, prompt, calories, carbs, protein, fat)
        }
    }

    fun updateMealMacros(entry: MealEntry, calories: Int, carbs: Int, protein: Int, fat: Int) =
        setNumbers(entry.id, entry.originalPrompt, calories, carbs, protein, fat)

    private fun setNumbers(id: Long, prompt: String, calories: Int, carbs: Int, protein: Int, fat: Int) {
        launchSafely {
            repository.modifyMeal(id) { row ->
                // Items describing other text would be misleading.
                val items = if (prompt == row.originalPrompt) SmartNutritionParser.fromJson(row.itemsJson) else emptyList()
                row.copy(
                    originalPrompt = prompt,
                    itemsJson = SmartNutritionParser.toJson(
                        NutritionCalculator.rescaleItems(items, prompt, calories, carbs, protein, fat)
                    ),
                    totalCalories = calories,
                    totalCarbs = carbs,
                    totalProtein = protein,
                    totalFat = fat,
                    analysisSource = AnalysisSource.MANUAL,
                    isAnalyzing = false
                )
            }
        }
    }

    fun updateMealDateTime(entry: MealEntry, date: LocalDate, time: LocalTime) {
        launchSafely {
            repository.modifyMeal(entry.id) {
                it.copy(date = AppDates.format(date), formattedTime = AppDates.formatTime(time))
            }
        }
    }

    // --- Goals, water, weight ---

    fun saveGoals(calories: Int, carbsPct: Int, proteinPct: Int, fatPct: Int) {
        launchSafely { repository.updateProfile { it.withGoals(calories, carbsPct, proteinPct, fatPct) } }
    }

    fun finishGoalCalculator(calories: Int, targetWeightKg: Float?) {
        launchSafely {
            repository.updateProfile {
                it.withGoals(calories, it.carbsPct, it.proteinPct, it.fatPct)
                    .copy(targetWeightKg = targetWeightKg ?: it.targetWeightKg)
            }
            currentScreen.value = AppScreen.DAILY_GOALS
        }
    }

    private fun UserProfile.withGoals(calories: Int, carbs: Int, protein: Int, fat: Int): UserProfile {
        val grams = NutritionCalculator.macroGrams(calories, carbs, protein, fat)
        return copy(
            targetCalories = calories, carbsPct = carbs, proteinPct = protein, fatPct = fat,
            targetCarbs = grams.first, targetProtein = grams.second, targetFat = grams.third
        )
    }

    fun incrementWater() = changeWater(1)
    fun decrementWater() = changeWater(-1)

    private fun changeWater(change: Int) {
        val date = AppDates.format(selectedDate.value)
        launchSafely { repository.addWater(date, change) }
    }

    fun addWeightLog(weightKg: Float, date: LocalDate, time: LocalTime) {
        val millis = date.atTime(time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        launchSafely {
            repository.insertWeightLog(
                WeightLog(weightKg = weightKg, dateString = AppDates.format(date), timestamp = millis)
            )
        }
    }

    fun deleteWeightLog(logId: Long) {
        launchSafely { repository.deleteWeightLog(logId) }
    }

    // --- Settings ---

    fun updateSettings(change: (UserProfile) -> UserProfile) {
        launchSafely { repository.updateProfile(change) }
    }

    fun setReminder(reminder: Reminder, enabled: Boolean) = updateReminders {
        when (reminder) {
            Reminder.MORNING -> it.copy(reminderMorning = enabled)
            Reminder.AFTERNOON -> it.copy(reminderAfternoon = enabled)
            Reminder.EVENING -> it.copy(reminderEvening = enabled)
            Reminder.WEEKLY -> it.copy(weeklyReport = enabled)
        }
    }

    /** The weekly report follows the first day of the week. */
    fun setFirstDayOfWeek(day: String) = updateReminders { it.copy(firstDayOfWeek = day) }

    private fun updateReminders(change: (UserProfile) -> UserProfile) {
        launchSafely {
            repository.updateProfile(change)
            reminders.sync(repository.profileOnce())
        }
    }

    fun clearAllUserData() {
        launchSafely {
            repository.clearAllData()
            reminders.sync(repository.profileOnce())
            currentScreen.value = AppScreen.DASHBOARD
        }
    }

    private companion object {
        val DAY_NAME: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE", Locale.US)
        val DAY_NUMBER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd", Locale.US)
    }
}

package com.example.ui.screens

import com.example.util.AppDates
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.BottomInputBar
import com.example.ui.components.CalendarOverlaySheet
import com.example.ui.components.DateSelectorStrip
import com.example.ui.components.DrawerMenu
import com.example.ui.components.EditEntryDialog
import com.example.ui.components.EntryOptionsBottomSheet
import com.example.ui.components.ExportReportDialog
import com.example.ui.components.FeedbackDialog
import com.example.ui.components.MealCard
import com.example.ui.components.SavedEntriesBottomSheet
import com.example.ui.components.SummaryCarouselCard
import com.example.ui.components.TopAppBarZone
import com.example.ui.components.WaterTrackingCard
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CleanBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.JournableViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: JournableViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val selectedDate by viewModel.selectedDate.collectAsState()
    val displayDateTitle by viewModel.displayDateTitle.collectAsState()
    val loggedDates by viewModel.loggedDates.collectAsState()
    val weekDays by viewModel.weekDaysStrip.collectAsState()
    val isCalendarExpanded by viewModel.isCalendarExpanded.collectAsState()
    val visibleMonth by viewModel.visibleMonth.collectAsState()

    val entries by viewModel.entriesForSelectedDate.collectAsState()
    val waterLog by viewModel.waterLogForSelectedDate.collectAsState()
    val userProfile by viewModel.userProfile.collectAsState()
    val summaryMetrics by viewModel.summaryMetrics.collectAsState()
    val today by viewModel.today.collectAsState()
    val streak by viewModel.streak.collectAsState()
    val isLoggedIn by viewModel.isLoggedIn.collectAsState()
    val allMealEntries by viewModel.allMealEntries.collectAsState()
    val weightLogs by viewModel.weightLogs.collectAsState()

    val showFeedbackDialog by viewModel.showFeedbackDialog.collectAsState()

    var showExportDialog by remember { mutableStateOf(false) }

    val savedEntries by viewModel.savedEntriesList.collectAsState()
    val recentEntries by viewModel.recentEntriesList.collectAsState()

    val activeOptionEntry by viewModel.activeOptionEntry.collectAsState()
    val editEntryDialogTarget by viewModel.editEntryDialogTarget.collectAsState()
    val isSavedEntriesSheetOpen by viewModel.isSavedEntriesSheetOpen.collectAsState()

    val inputText by viewModel.inputText.collectAsState()
    val isProcessingAi by viewModel.isProcessingAi.collectAsState()

    BackHandler(enabled = isCalendarExpanded) { viewModel.isCalendarExpanded.value = false }
    BackHandler(enabled = drawerState.isOpen) { coroutineScope.launch { drawerState.close() } }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerMenu(
                onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                onNavigateToDailyGoals = {
                    viewModel.currentScreen.value = AppScreen.DAILY_GOALS
                },
                onNavigateToWeeklySummary = {
                    viewModel.currentScreen.value = AppScreen.WEEKLY_SUMMARY
                },
                onNavigateToWeightTracker = {
                    viewModel.currentScreen.value = AppScreen.WEIGHT_TRACKER
                },
                onNavigateToReminders = {
                    viewModel.currentScreen.value = AppScreen.REMINDERS
                },
                onNavigateToAccount = {
                    viewModel.currentScreen.value = AppScreen.ACCOUNT
                },
                onNavigateToSettings = {
                    viewModel.currentScreen.value = AppScreen.SETTINGS
                },
                onNavigateToWaterTracker = {
                    viewModel.currentScreen.value = AppScreen.WATER_TRACKER
                },
                onFeedbackClick = {
                    coroutineScope.launch { drawerState.close() }
                    viewModel.showFeedbackDialog.value = true
                },
                isLoggedIn = isLoggedIn,
                onLogoutClick = {
                    viewModel.currentScreen.value = AppScreen.LOGIN
                }
            )
        }
    ) {
        Scaffold(
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CleanBackground)
                        .statusBarsPadding()
                ) {
                    TopAppBarZone(
                        selectedDate = displayDateTitle,
                        isCalendarExpanded = isCalendarExpanded,
                        streakCount = streak.current,
                        onMenuClick = { coroutineScope.launch { drawerState.open() } },
                        onDateToggleClick = { viewModel.isCalendarExpanded.value = !isCalendarExpanded },
                        onResetTodayClick = { viewModel.resetToToday() },
                        onShareClick = { showExportDialog = true },
                        onStreakClick = { viewModel.currentScreen.value = AppScreen.STREAK }
                    )

                    // Calendar Overlay Dropdown Sheet
                    CalendarOverlaySheet(
                        isVisible = isCalendarExpanded,
                        selectedDate = selectedDate,
                        visibleMonth = visibleMonth,
                        today = today,
                        firstDayOfWeek = AppDates.firstDay(userProfile.firstDayOfWeek),
                        loggedDates = loggedDates,
                        onMonthSelect = { viewModel.visibleMonth.value = it },
                        onDaySelect = { date ->
                            viewModel.selectDate(date)
                            viewModel.isCalendarExpanded.value = false
                        }
                    )

                    // 7-day Horizontal Selector Strip
                    DateSelectorStrip(
                        dates = weekDays,
                        onDateSelect = { viewModel.selectDate(it) }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    // Sticky Summary Carousel Card (Calories & Macros)
                    SummaryCarouselCard(metrics = summaryMetrics)

                    Spacer(modifier = Modifier.height(4.dp))
                }
            },
            bottomBar = {
                BottomInputBar(
                    inputText = inputText,
                    isProcessingAi = isProcessingAi,
                    onInputTextChange = { viewModel.inputText.value = it },
                    onSubmit = { viewModel.submitInput() },
                    onSavedEntriesClick = { viewModel.isSavedEntriesSheetOpen.value = true },
                )
            },
            containerColor = CleanBackground,
            modifier = modifier.fillMaxSize()
        ) { paddingValues ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                // Water Tracker Card
                if (userProfile.waterTrackerEnabled) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        WaterTrackingCard(
                            waterLog = waterLog,
                            liquidUnit = userProfile.liquidUnit,
                            onIncrement = { viewModel.incrementWater() },
                            onDecrement = { viewModel.decrementWater() }
                        )
                    }
                }

                // Zone 3: Logged Daily Feed
                val confirmedEntries = entries?.filter { it.isConfirmed }

                if (confirmedEntries == null) {
                    // Still loading
                } else if (confirmedEntries.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardBorder)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "🥗 No entries for ${AppDates.format(selectedDate)}",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Add your meals or workouts below using text or saved templates to stay on track.",
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    items(confirmedEntries, key = { it.id }) { mealEntry ->
                        MealCard(
                            mealEntry = mealEntry,
                            goals = userProfile,
                            onOptionsClick = { viewModel.openEntryOptions(it) },
                            onSaveInlineEdit = { entry, newText ->
                                viewModel.reanalyzeMealEntry(entry, newText)
                            }
                        )
                    }
                }
            }
        }
    }

    // State 1: Entry Options Bottom Sheet (Image 1)
    EntryOptionsBottomSheet(
        entry = activeOptionEntry,
        onDismiss = { viewModel.closeEntryOptions() },
        onEditEntry = { viewModel.openEditEntryDialog(it) },
        onAdjustMacros = { entry ->
            viewModel.selectedMealEntryForEdit.value = entry
            viewModel.closeEntryOptions()
            viewModel.currentScreen.value = AppScreen.ADJUST_MACROS
        },
        onChangeDateTime = { entry ->
            viewModel.selectedMealEntryForEdit.value = entry
            viewModel.closeEntryOptions()
            viewModel.currentScreen.value = AppScreen.CHANGE_DATE_TIME
        },
        onToggleSaved = { viewModel.toggleActiveOptionEntrySaved() },
        onDeleteEntry = { viewModel.deleteActiveOptionEntry() }
    )

    // State 2: Saved / Recent Entries Bottom Sheet (Image 7)
    SavedEntriesBottomSheet(
        isOpen = isSavedEntriesSheetOpen,
        savedEntries = savedEntries,
        recentEntries = recentEntries,
        onDismiss = { viewModel.isSavedEntriesSheetOpen.value = false },
        onSelectEntryPrompt = { prompt -> viewModel.logSavedOrRecentEntry(prompt) },
        onSetSaved = viewModel::setSaved
    )

    // Edit Entry Dialog
    EditEntryDialog(
        targetEntry = editEntryDialogTarget,
        onDismiss = { viewModel.editEntryDialogTarget.value = null },
        onSave = { entry, prompt, cals, carbs, protein, fat ->
            viewModel.saveEditedEntry(entry, prompt, cals, carbs, protein, fat)
        }
    )

    // Export Report Modal Dialog
    if (showExportDialog) {
        ExportReportDialog(
            userProfile = userProfile,
            mealEntries = allMealEntries,
            weightLogs = weightLogs,
            onDismiss = { showExportDialog = false }
        )
    }

    // Feedback Dialog
    if (showFeedbackDialog) {
        FeedbackDialog(
            initialEmail = userProfile.email,
            onDismiss = { viewModel.showFeedbackDialog.value = false }
        )
    }
}

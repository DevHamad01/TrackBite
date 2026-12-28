package com.example

import android.Manifest
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.reminders.Notifications
import com.example.reminders.Reminder
import com.example.ui.components.ExportReportDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdjustMacrosScreen
import com.example.ui.screens.ChangeDateTimeScreen
import com.example.ui.screens.DailyGoalCalculatorScreen
import com.example.ui.screens.DailyGoalsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.FirstDayOfWeekScreen
import com.example.ui.screens.LiquidUnitScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotificationsSettingsScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StreakScreen
import com.example.ui.screens.TermsAndPrivacyScreen
import com.example.ui.screens.WaterTrackerScreen
import com.example.ui.screens.WeeklySummaryScreen
import com.example.ui.screens.WeightTrackerScreen
import com.example.ui.screens.WeightUnitScreen
import com.example.ui.theme.JournableTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.JournableViewModel
import com.example.util.Units
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The design is light, so the system bar icons must stay dark in dark mode too.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setContent {
            JournableTheme { TrackBiteApp(viewModel()) }
        }
    }
}

@Composable
fun TrackBiteApp(viewModel: JournableViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val today by viewModel.today.collectAsStateWithLifecycle()
    val mealEntries by viewModel.allMealEntries.collectAsStateWithLifecycle()
    val weightLogs by viewModel.weightLogs.collectAsStateWithLifecycle()
    val selectedEntry by viewModel.selectedMealEntryForEdit.collectAsStateWithLifecycle()
    var showExportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refreshToday()
                delay(10_000)
            }
        }
    }
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { Toast.makeText(context, it, Toast.LENGTH_LONG).show() }
    }
    BackHandler(enabled = currentScreen.parent != null) { viewModel.goBack() }

    val setReminder = rememberReminderToggle(viewModel::setReminder)
    val goBack = viewModel::goBack
    fun open(screen: AppScreen) {
        viewModel.currentScreen.value = screen
    }

    val modifier = Modifier.fillMaxSize()
    when (currentScreen) {
        AppScreen.LOGIN -> LoginScreen(
            onLoginSuccess = viewModel::loginUser,
            onBackClick = { open(AppScreen.DASHBOARD) },
            modifier = modifier
        )
        AppScreen.DASHBOARD -> DashboardScreen(viewModel = viewModel, modifier = modifier)
        AppScreen.ADJUST_MACROS -> selectedEntry?.let { entry ->
            AdjustMacrosScreen(
                mealEntry = entry,
                onSave = viewModel::updateMealMacros,
                onBackClick = goBack,
                modifier = modifier
            )
        }
        AppScreen.CHANGE_DATE_TIME -> selectedEntry?.let { entry ->
            ChangeDateTimeScreen(
                mealEntry = entry,
                onSave = viewModel::updateMealDateTime,
                onBackClick = goBack,
                modifier = modifier
            )
        }
        AppScreen.DAILY_GOALS -> DailyGoalsScreen(
            userProfile = profile,
            onBackClick = goBack,
            onOpenCalculatorClick = { open(AppScreen.GOAL_CALCULATOR) },
            onSaveGoals = viewModel::saveGoals,
            modifier = modifier
        )
        AppScreen.GOAL_CALCULATOR -> DailyGoalCalculatorScreen(
            weightUnit = profile.weightUnit,
            initialWeightKg = weightLogs.firstOrNull()?.weightKg,
            initialTargetKg = profile.targetWeightKg,
            onBackClick = goBack,
            onFinish = viewModel::finishGoalCalculator,
            modifier = modifier
        )
        AppScreen.WEEKLY_SUMMARY -> WeeklySummaryScreen(
            userProfile = profile,
            mealEntries = mealEntries,
            today = today,
            onBackClick = goBack,
            onExportClick = { showExportDialog = true },
            modifier = modifier
        )
        AppScreen.WEIGHT_TRACKER -> WeightTrackerScreen(
            userProfile = profile,
            weightLogs = weightLogs,
            onAddWeightLog = viewModel::addWeightLog,
            onDeleteWeightLog = viewModel::deleteWeightLog,
            onUpdateTargetWeight = { kg -> viewModel.updateSettings { it.copy(targetWeightKg = kg) } },
            today = today,
            onBackClick = goBack,
            modifier = modifier
        )
        AppScreen.STREAK -> {
            val streak by viewModel.streak.collectAsStateWithLifecycle()
            val week by viewModel.currentWeek.collectAsStateWithLifecycle()
            StreakScreen(
                streak = streak,
                week = week,
                today = today,
                currentWeight = weightLogs.firstOrNull()?.let { Units.formatWeight(it.weightKg, profile.weightUnit) } ?: "--",
                onBackClick = goBack,
                onNavigateToWeeklySummary = { open(AppScreen.WEEKLY_SUMMARY) },
                modifier = modifier
            )
        }
        AppScreen.ACCOUNT -> AccountScreen(
            userProfile = profile,
            onBackClick = goBack,
            onSubmit = { name, email ->
                viewModel.updateSettings { it.copy(fullName = name, email = email) }
                goBack()
            },
            onDeleteAccount = viewModel::clearAllUserData,
            modifier = modifier
        )
        AppScreen.REMINDERS -> RemindersScreen(
            userProfile = profile,
            onReminderChange = setReminder,
            onBackClick = goBack,
            modifier = modifier
        )
        AppScreen.SETTINGS -> SettingsScreen(
            onBackClick = goBack,
            onNavigateToLiquidUnit = { open(AppScreen.SETTINGS_LIQUID_UNIT) },
            onNavigateToWeightUnit = { open(AppScreen.SETTINGS_WEIGHT_UNIT) },
            onNavigateToFirstDay = { open(AppScreen.SETTINGS_FIRST_DAY) },
            onNavigateToNotifications = { open(AppScreen.SETTINGS_NOTIFICATIONS) },
            onNavigateToTermsPrivacy = { open(AppScreen.SETTINGS_TERMS_PRIVACY) },
            onUpgradeClick = { Toast.makeText(context, "All features are already free.", Toast.LENGTH_SHORT).show() },
            onExportClick = { showExportDialog = true },
            liquidUnit = profile.liquidUnit,
            weightUnit = profile.weightUnit,
            firstDayOfWeek = profile.firstDayOfWeek,
            modifier = modifier
        )
        AppScreen.SETTINGS_LIQUID_UNIT -> LiquidUnitScreen(
            currentUnit = profile.liquidUnit,
            onUnitSelected = { unit ->
                viewModel.updateSettings { it.copy(liquidUnit = unit) }
                goBack()
            },
            onBackClick = goBack,
            modifier = modifier
        )
        AppScreen.SETTINGS_WEIGHT_UNIT -> WeightUnitScreen(
            currentUnit = profile.weightUnit,
            onUnitSelected = { unit ->
                viewModel.updateSettings { it.copy(weightUnit = unit) }
                goBack()
            },
            onBackClick = goBack,
            modifier = modifier
        )
        AppScreen.SETTINGS_FIRST_DAY -> FirstDayOfWeekScreen(
            currentDay = profile.firstDayOfWeek,
            onDaySelected = {
                viewModel.setFirstDayOfWeek(it)
                goBack()
            },
            onBackClick = goBack,
            modifier = modifier
        )
        AppScreen.SETTINGS_NOTIFICATIONS -> NotificationsSettingsScreen(
            weeklyReport = profile.weeklyReport,
            onWeeklyReportChange = { setReminder(Reminder.WEEKLY, it) },
            onBackClick = goBack,
            modifier = modifier
        )
        AppScreen.SETTINGS_TERMS_PRIVACY -> TermsAndPrivacyScreen(onBackClick = goBack, modifier = modifier)
        AppScreen.WATER_TRACKER -> WaterTrackerScreen(
            isEnabled = profile.waterTrackerEnabled,
            waterGoalCups = profile.waterGoalCups,
            liquidUnit = profile.liquidUnit,
            onEnabledChange = { enabled -> viewModel.updateSettings { it.copy(waterTrackerEnabled = enabled) } },
            onGoalCupsChange = { cups -> viewModel.updateSettings { it.copy(waterGoalCups = cups) } },
            onBackClick = goBack,
            modifier = modifier
        )
    }

    if (showExportDialog) {
        ExportReportDialog(
            userProfile = profile,
            mealEntries = mealEntries,
            weightLogs = weightLogs,
            onDismiss = { showExportDialog = false }
        )
    }
}

/** Turns reminders on only when Android will show them, asking for permission first if needed. */
@Composable
private fun rememberReminderToggle(onChange: (Reminder, Boolean) -> Unit): (Reminder, Boolean) -> Unit {
    val context = LocalContext.current
    var waiting by remember { mutableStateOf<Reminder?>(null) }
    fun enable(reminder: Reminder) {
        if (Notifications.allowed(context)) {
            onChange(reminder, true)
        } else {
            Toast.makeText(context, "Allow notifications for TrackBite in the phone's settings first.", Toast.LENGTH_LONG).show()
        }
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        waiting?.let(::enable)
        waiting = null
    }
    return { reminder, enabled ->
        when {
            !enabled -> onChange(reminder, false)
            Notifications.allowed(context) || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU -> enable(reminder)
            else -> {
                waiting = reminder
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

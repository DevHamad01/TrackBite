package com.example.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.UserProfile
import com.example.data.repository.JournableRepository
import com.example.domain.NutritionCalculator
import com.example.domain.WeekSummary
import com.example.util.AppDates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

enum class Reminder(val time: LocalTime, val title: String, val text: String) {
    MORNING(LocalTime.of(9, 0), "Good morning", "Log your breakfast to start the day on track."),
    AFTERNOON(LocalTime.of(13, 0), "Lunch time", "Don't forget to log your lunch."),
    EVENING(LocalTime.of(19, 0), "How was your day?", "Log your dinner and any exercise."),
    WEEKLY(LocalTime.of(9, 0), "Your weekly report", "");

    fun isEnabled(profile: UserProfile) = when (this) {
        MORNING -> profile.reminderMorning
        AFTERNOON -> profile.reminderAfternoon
        EVENING -> profile.reminderEvening
        WEEKLY -> profile.weeklyReport
    }

    /** The weekly report arrives on the first day of the week and covers the week before. */
    fun nextTrigger(now: LocalDateTime, firstDayOfWeek: String): LocalDateTime {
        if (this == WEEKLY) {
            val candidate = AppDates.weekStart(now.toLocalDate(), AppDates.firstDay(firstDayOfWeek)).atTime(time)
            return if (candidate.isAfter(now)) candidate else candidate.plusWeeks(1)
        }
        val candidate = now.toLocalDate().atTime(time)
        return if (candidate.isAfter(now)) candidate else candidate.plusDays(1)
    }
}

fun interface ReminderScheduler {
    /** Makes the phone's alarms match the profile. Safe to call at any time. */
    fun sync(profile: UserProfile)
}

class AlarmReminderScheduler(private val context: Context) : ReminderScheduler {
    override fun sync(profile: UserProfile) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        Reminder.entries.forEach { reminder ->
            val intent = Intent(context, ReminderReceiver::class.java).setAction(reminder.name)
            val pending = PendingIntent.getBroadcast(
                context, reminder.ordinal, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (reminder.isEnabled(profile)) {
                val at = reminder.nextTrigger(LocalDateTime.now(), profile.firstDayOfWeek)
                val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                // Before Android 12 an inexact alarm can be hours late, and an exact one needs no permission.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
                } else {
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pending)
                }
            } else {
                alarms.cancel(pending)
            }
        }
    }
}

/** Shows a reminder and sets the next one; also restores alarms after a reboot, update or clock change. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminder = Reminder.entries.firstOrNull { it.name == intent.action }
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = JournableRepository(AppDatabase.getInstance(context))
                val profile = repository.profileOnce()
                if (reminder != null && reminder.isEnabled(profile)) {
                    Notifications.show(context, reminder, textFor(reminder, repository, profile))
                }
                AlarmReminderScheduler(context).sync(profile)
            } catch (e: Exception) {
                Log.e("TrackBite", "Reminder failed", e)
            } finally {
                result.finish()
            }
        }
    }

    private suspend fun textFor(reminder: Reminder, repository: JournableRepository, profile: UserProfile): String {
        if (reminder != Reminder.WEEKLY) return reminder.text
        val lastWeek = AppDates.weekStart(LocalDate.now(), AppDates.firstDay(profile.firstDayOfWeek)).minusWeeks(1)
        return weeklyText(
            NutritionCalculator.week(repository.allMealEntries.first(), lastWeek, profile.targetCalories)
        )
    }

    companion object {
        fun weeklyText(week: WeekSummary): String = when {
            week.daysTracked == 0 -> "No entries last week. A new week is a good time to start."
            week.underBudget >= 0 ->
                "${week.daysTracked} of 7 days tracked, ${week.underBudget} calories under budget."
            else -> "${week.daysTracked} of 7 days tracked, ${-week.underBudget} calories over budget."
        }
    }
}

object Notifications {
    private const val CHANNEL = "reminders"

    fun allowed(context: Context): Boolean {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || ContextCompat.checkSelfPermission(
            context, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        return granted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun show(context: Context, reminder: Reminder, text: String) {
        if (!allowed(context)) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL, "Reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(reminder.ordinal, notification)
        } catch (e: SecurityException) {
            Log.w("TrackBite", "Notification permission was withdrawn", e)
        }
    }
}

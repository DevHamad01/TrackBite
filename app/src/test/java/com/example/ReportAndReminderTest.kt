package com.example

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.model.UserProfile
import com.example.data.model.WeightLog
import com.example.domain.NutritionCalculator
import com.example.reminders.AlarmReminderScheduler
import com.example.reminders.Reminder
import com.example.reminders.ReminderReceiver
import com.example.report.ReportBuilder
import com.example.report.ReportExporter
import com.example.report.ReportOptions
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.time.LocalDateTime

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReportAndReminderTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val day = LocalDate.of(2026, 12, 28)
    private val meals = listOf(
        meal(day, 500, 50, 20, 10).copy(id = 1, originalPrompt = "rice, \"special\"\nand tea"),
        meal(day, -300).copy(id = 2, originalPrompt = "run"),
        meal(day.minusDays(1), 100).copy(id = 3, originalPrompt = "=SUM(A1)"),
        meal(day.minusDays(10), 900).copy(id = 4)
    )
    private val weights = listOf(WeightLog(1, 70f, "28 Dec 2026", 1), WeightLog(2, 71f, "01 Dec 2026", 2))

    private fun report(options: ReportOptions) = ReportBuilder.build(UserProfile(), meals, weights, options)

    @Test fun `report respects the dates and options`() {
        val all = report(ReportOptions(day.minusDays(1), day))
        assertEquals(listOf(3L, 1L, 2L), all.entries.map { it.id })
        assertEquals(1, all.weights.size)
        assertEquals(2, all.daysTracked)
        assertEquals(600, all.totals.food)
        assertEquals(300, all.totals.exercise)
        assertEquals(listOf(2L), report(ReportOptions(day, day, food = false)).entries.map { it.id })
        assertEquals(listOf(1L), report(ReportOptions(day, day, exercise = false)).entries.map { it.id })
        assertTrue(report(ReportOptions(day, day, weight = false)).weights.isEmpty())
    }

    @Test fun `csv is escaped`() {
        val csv = ReportBuilder.toCsv(report(ReportOptions(day.minusDays(1), day)))
        assertTrue(csv.contains("\"rice, \"\"special\"\"\nand tea\",500,50,20,10,"))
        assertTrue(csv.contains("'=SUM(A1)"))
        assertTrue(csv.contains("Weight,28 Dec 2026,,,,,,,70.0"))
        assertTrue(csv.contains("Total,,,2 days tracked,300,50,20,10,"))
        assertFalse(ReportBuilder.toCsv(report(ReportOptions(day, day, summary = false))).contains("Total"))
    }

    @Test fun `csv file is written`() = runBlocking {
        val file = ReportExporter.export(app, report(ReportOptions(day, day)), pdf = false)!!
        assertTrue(file.name.endsWith(".csv") && file.length() > 50)
    }

    @Test fun `reminder times`() {
        val morning = LocalDateTime.of(2026, 12, 31, 8, 59)
        assertEquals(morning.plusMinutes(1), Reminder.MORNING.nextTrigger(morning, "Monday"))
        assertEquals(LocalDateTime.of(2027, 1, 1, 9, 0), Reminder.MORNING.nextTrigger(morning.plusMinutes(1), "Monday"))
        assertEquals(LocalDateTime.of(2027, 1, 4, 9, 0), Reminder.WEEKLY.nextTrigger(morning, "Monday"))
        assertEquals(LocalDateTime.of(2027, 1, 3, 9, 0), Reminder.WEEKLY.nextTrigger(morning, "Sunday"))
        assertEquals(day.atTime(9, 0), Reminder.WEEKLY.nextTrigger(day.atTime(8, 0), "Monday"))
    }

    @Test fun `alarms follow the profile`() {
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        AlarmReminderScheduler(app).sync(UserProfile(reminderMorning = true, weeklyReport = true))
        assertEquals(2, alarms.scheduledAlarms.size)
        AlarmReminderScheduler(app).sync(UserProfile(reminderMorning = true, weeklyReport = true))
        assertEquals("no duplicates", 2, alarms.scheduledAlarms.size)
        AlarmReminderScheduler(app).sync(UserProfile())
        assertEquals(0, alarms.scheduledAlarms.size)
    }

    @Test fun `an enabled reminder shows a notification and sets the next alarm`() {
        shadowOf(app).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
        runBlocking { AppDatabase.getInstance(app).userProfileDao().modify { it.copy(reminderMorning = true) } }
        val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
        listOf(Reminder.EVENING, Reminder.MORNING).forEach {
            app.sendBroadcast(Intent(app, ReminderReceiver::class.java).setAction(it.name))
            shadowOf(android.os.Looper.getMainLooper()).idle()
        }
        val deadline = System.currentTimeMillis() + 10_000
        while (notifications.size() == 0 && System.currentTimeMillis() < deadline) Thread.sleep(20)
        Thread.sleep(300)
        assertEquals("only the enabled one", 1, notifications.size())
        assertEquals(1, shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.size)
    }

    @Test fun `weekly text`() {
        val start = day.minusWeeks(1)
        fun text(vararg calories: Int) = ReminderReceiver.weeklyText(
            NutritionCalculator.week(calories.mapIndexed { i, c -> meal(start.plusDays(i.toLong()), c) }, start, 2000)
        )
        assertTrue(text().startsWith("No entries"))
        assertEquals("2 of 7 days tracked, 500 calories under budget.", text(1500, 2000))
        assertEquals("1 of 7 days tracked, 100 calories over budget.", text(2100))
    }
}

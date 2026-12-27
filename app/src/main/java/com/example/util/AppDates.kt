package com.example.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** The only place that converts dates. Rows are keyed by "dd MMM yyyy" with a zero-padded day. */
object AppDates {
    private val storage = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.US)
    private val lenient = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    private val time = DateTimeFormatter.ofPattern("HH:mm", Locale.US)

    fun format(date: LocalDate): String = date.format(storage)

    fun parse(text: String): LocalDate? = runCatching { LocalDate.parse(text.trim(), lenient) }.getOrNull()

    fun formatTime(value: LocalTime): String = value.format(time)

    fun parseTime(text: String): LocalTime? = runCatching { LocalTime.parse(text, time) }.getOrNull()

    fun title(date: LocalDate, today: LocalDate): String = when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> format(date)
    }

    fun firstDay(setting: String): DayOfWeek =
        if (setting.equals("Sunday", ignoreCase = true)) DayOfWeek.SUNDAY else DayOfWeek.MONDAY

    fun weekStart(date: LocalDate, firstDay: DayOfWeek): LocalDate =
        date.with(TemporalAdjusters.previousOrSame(firstDay))

    /** Whole weeks covering [month], including the neighbouring months' days. */
    fun calendarGrid(month: YearMonth, firstDay: DayOfWeek): List<List<LocalDate>> {
        val start = weekStart(month.atDay(1), firstDay)
        val end = weekStart(month.atEndOfMonth(), firstDay).plusDays(6)
        return generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList().chunked(7)
    }

    // Material date pickers always work in UTC millis, whatever the phone's zone is.
    fun toPickerMillis(date: LocalDate): Long = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun fromPickerMillis(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
}

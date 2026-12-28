package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CleanBackground
import com.example.ui.theme.GreenActivePill
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppDates
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun CalendarOverlaySheet(
    isVisible: Boolean,
    selectedDate: LocalDate,
    visibleMonth: YearMonth,
    today: LocalDate,
    firstDayOfWeek: DayOfWeek,
    loggedDates: Set<LocalDate>,
    onMonthSelect: (YearMonth) -> Unit,
    onDaySelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    LaunchedEffect(isVisible) {
        if (isVisible) scrollState.scrollTo(scrollState.maxValue)
    }

    AnimatedVisibility(visible = isVisible, enter = expandVertically(), exit = shrinkVertically()) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .background(CleanBackground)
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                (0L..6L).forEach { offset ->
                    Text(
                        text = firstDayOfWeek.plus(offset).getDisplayName(TextStyle.NARROW, Locale.US),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(36.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val weeks = remember(visibleMonth, firstDayOfWeek) { AppDates.calendarGrid(visibleMonth, firstDayOfWeek) }
            weeks.forEach { week ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    week.forEach { date ->
                        DayCell(
                            date = date,
                            isInMonth = YearMonth.from(date) == visibleMonth,
                            isSelected = date == selectedDate,
                            hasMeal = date in loggedDates,
                            isFuture = date.isAfter(today),
                            onClick = { onDaySelect(date) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Months from 2023 up to the current one, with a label before each year
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState)
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                (2023..today.year).forEach { year ->
                    Text(
                        text = "$year",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    val lastMonth = if (year == today.year) today.monthValue else 12
                    (1..lastMonth).forEach { month ->
                        val entry = YearMonth.of(year, month)
                        MonthPill(entry, isActive = entry == visibleMonth, onClick = { onMonthSelect(entry) })
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(color = CardBorder, thickness = 1.dp)
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    isInMonth: Boolean,
    isSelected: Boolean,
    hasMeal: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit
) {
    val isHighlighted = isInMonth && (isSelected || hasMeal)
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isHighlighted) GreenActivePill else Color.Transparent)
            .border(
                width = if (isHighlighted) 1.dp else 0.dp,
                color = when {
                    !isHighlighted -> Color.Transparent
                    isSelected -> GreenPrimary
                    else -> Color(0xFFC4E5C6)
                },
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = !isFuture, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "${date.dayOfMonth}",
            fontSize = 14.5.sp,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
            color = when {
                !isInMonth || isFuture -> TextMuted.copy(alpha = 0.35f)
                isHighlighted -> GreenPrimary
                else -> TextPrimary
            }
        )
    }
}

@Composable
private fun MonthPill(month: YearMonth, isActive: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) Color(0xFFD6EBF8) else Color.Transparent)
            .border(1.dp, if (isActive) Color.Transparent else CardBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = month.month.getDisplayName(TextStyle.SHORT, Locale.US),
            fontSize = 13.5.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
            color = TextPrimary
        )
    }
}

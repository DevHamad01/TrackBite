package com.example.ui.screens

import com.example.util.AppDates
import com.example.domain.NutritionCalculator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MealEntry
import com.example.data.model.UserProfile
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklySummaryScreen(
    userProfile: UserProfile,
    mealEntries: List<MealEntry> = emptyList(),
    today: LocalDate,
    onBackClick: () -> Unit,
    onExportClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTabItem by rememberSaveable { mutableIntStateOf(0) }
    val tabs = listOf(
        "This week",
        "Last week",
        "2 weeks ago",
        "3 weeks ago",
        "4 weeks ago",
        "5 weeks ago",
        "6 weeks ago",
        "7 weeks ago"
    )

    val buttonBlue = GreenPrimary
    val successGreen = GreenPrimary

    val thisWeek = AppDates.weekStart(today, AppDates.firstDay(userProfile.firstDayOfWeek))
    val start = thisWeek.minusWeeks(selectedTabItem.toLong())
    val week = remember(mealEntries, start, userProfile.targetCalories) {
        NutritionCalculator.week(mealEntries, start, userProfile.targetCalories)
    }

    val dateRangeFormatter = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)
    val dateRangeText = "${week.start.format(dateRangeFormatter)} - ${week.end.format(dateRangeFormatter)}"
    val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)
    val dateFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    val daysOfWeek = week.days.map { (date, totals) -> Triple(date.format(dayFormatter), date.format(dateFormatter), totals) }
    val budgetDifference = week.underBudget

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Weekly Summary",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onExportClick) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                modifier = Modifier.statusBarsPadding()
            )
        },
        containerColor = Color(0xFFF9FAFC),
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Week Tabs
            ScrollableTabRow(
                selectedTabIndex = selectedTabItem,
                containerColor = Color.White,
                contentColor = buttonBlue,
                edgePadding = 16.dp,
                indicator = { tabPositions ->
                    if (selectedTabItem < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTabItem]),
                            height = 3.dp,
                            color = buttonBlue
                        )
                    }
                },
                divider = { HorizontalDivider(color = Color(0xFFEAEAEA)) }
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTabItem == index,
                        onClick = { selectedTabItem = index },
                        text = {
                            Text(
                                text = title,
                                fontSize = 15.sp,
                                fontWeight = if (selectedTabItem == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (selectedTabItem == index) buttonBlue else TextMuted
                            )
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top Summary Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = dateRangeText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (week.daysTracked == 0) "No entries this week" else if (budgetDifference >= 0) "$budgetDifference calories under budget this week" else "${-budgetDifference} calories over budget this week",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (budgetDifference >= 0) successGreen else Color(0xFFE53935)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${week.daysTracked} out of 7 days tracked this week",
                            fontSize = 14.sp,
                            color = TextMuted
                        )
                    }
                }

                // Calories Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Calories",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.weight(1.3f))
                            Text(text = "Food", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "Exercise", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "Remaining", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }

                        HorizontalDivider(color = Color(0xFFF0F0F0))

                        // Daily Rows
                        daysOfWeek.forEach { (dayName, dateStr, summary) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1.3f)) {
                                    Text(text = dayName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(text = dateStr, fontSize = 14.sp, color = TextSecondary)
                                }
                                Text(
                                    text = if (summary.hasEntries) "${summary.food}" else "-",
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (summary.hasEntries && summary.exercise > 0) "${summary.exercise}" else "-",
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (summary.hasEntries) "${summary.remaining(userProfile.targetCalories)}" else "-",
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = Color(0xFFF7F7F7))
                        }

                        // Total Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Total", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1.3f))
                            Text(text = "${week.food}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "${week.exercise}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "$budgetDifference", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }

                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "* Based on a daily goal of ${userProfile.targetCalories} calories. Days without entries are not counted.",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }

                // Macronutrients Card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Macronutrients",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        // Table Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Spacer(modifier = Modifier.weight(1.3f))
                            Text(text = "Carbs (g)", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "Protein (g)", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "Fat (g)", fontSize = 12.sp, color = TextMuted, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }

                        HorizontalDivider(color = Color(0xFFF0F0F0))

                        // Daily Rows
                        daysOfWeek.forEach { (dayName, dateStr, summary) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1.3f)) {
                                    Text(text = dayName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(text = dateStr, fontSize = 14.sp, color = TextSecondary)
                                }
                                Text(
                                    text = if (summary.hasEntries) "${summary.carbs}" else "-",
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (summary.hasEntries) "${summary.protein}" else "-",
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (summary.hasEntries) "${summary.fat}" else "-",
                                    fontSize = 14.sp,
                                    color = TextPrimary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            HorizontalDivider(color = Color(0xFFF7F7F7))
                        }

                        // Total Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Total", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextPrimary, modifier = Modifier.weight(1.3f))
                            Text(text = "${week.carbs}g", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "${week.protein}g", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            Text(text = "${week.fat}g", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

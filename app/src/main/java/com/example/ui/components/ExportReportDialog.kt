package com.example.ui.components

import com.example.util.AppDates
import com.example.report.ReportBuilder
import com.example.report.ReportExporter
import com.example.report.ReportOptions
import androidx.compose.material3.MaterialTheme
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MealEntry
import com.example.data.model.UserProfile
import com.example.data.model.WeightLog
import com.example.ui.theme.CardBorder
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportReportDialog(
    userProfile: UserProfile,
    mealEntries: List<MealEntry> = emptyList(),
    weightLogs: List<WeightLog> = emptyList(),
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var datePreset by remember { mutableStateOf("This Week") } // "This Week", "Last 30 Days", "This Month", "Custom"
    
    val today = remember { LocalDate.now() }
    val weekStart = AppDates.weekStart(today, AppDates.firstDay(userProfile.firstDayOfWeek))
    var startDate by remember { mutableStateOf(weekStart) }
    var endDate by remember { mutableStateOf(today) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var includeFood by remember { mutableStateOf(true) }
    var includeExercise by remember { mutableStateOf(true) }
    var includeWeight by remember { mutableStateOf(true) }
    var includeNutrientsSummary by remember { mutableStateOf(true) }

    var selectedFormat by remember { mutableStateOf("PDF") } // "PDF" or "CSV"
    var isGenerating by remember { mutableStateOf(false) }

    val isRangeValid = !startDate.isAfter(endDate)

    AlertDialog(
        onDismissRequest = { if (!isGenerating) onDismiss() },
        modifier = modifier.fillMaxWidth(0.95f),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        confirmButton = {},
        dismissButton = {},
        text = {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 20.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFE8F5E9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PictureAsPdf,
                                    contentDescription = "PDF Report",
                                    tint = GreenPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Export Report",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Generate downloadable summary",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            }
                        }

                        IconButton(onClick = onDismiss, enabled = !isGenerating) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextMuted
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = CardBorder)
                    Spacer(modifier = Modifier.height(16.dp))

                    // 1. Date Range Presets
                    Text(
                        text = "Date Range",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val presets = listOf("This Week", "Last 30 Days", "This Month", "Custom")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { preset ->
                            val isSelected = datePreset == preset
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) GreenPrimary else Color(0xFFF2F4F7))
                                    .clickable {
                                        datePreset = preset
                                        when (preset) {
                                            "This Week" -> {
                                                startDate = weekStart
                                                endDate = today
                                            }
                                            "Last 30 Days" -> {
                                                startDate = today.minusDays(29)
                                                endDate = today
                                            }
                                            "This Month" -> {
                                                startDate = today.withDayOfMonth(1)
                                                endDate = today
                                            }
                                        }
                                    }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = preset,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else TextPrimary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Date range picker input display
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Start date
                        PickerField(
                            value = AppDates.format(startDate),
                            label = "From",
                            icon = Icons.Default.CalendarMonth,
                            iconTint = GreenPrimary,
                            textStyle = TextStyle(fontSize = 13.sp, color = TextPrimary), // the full date must fit narrow phones
                            description = "Select Start Date",
                            onClick = {
                                datePreset = "Custom"
                                showStartDatePicker = true
                            },
                            modifier = Modifier.weight(1f)
                        )

                        // End date
                        PickerField(
                            value = AppDates.format(endDate),
                            label = "To",
                            icon = Icons.Default.CalendarMonth,
                            iconTint = GreenPrimary,
                            textStyle = TextStyle(fontSize = 13.sp, color = TextPrimary), // the full date must fit narrow phones
                            description = "Select End Date",
                            onClick = {
                                datePreset = "Custom"
                                showEndDatePicker = true
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!isRangeValid) {
                        Text(text = "\"From\" must not be after \"To\"", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 2. Data Types Selection
                    Text(
                        text = "Data to Include",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        ExportCheckboxRow(
                            title = "Food Entries & Calories",
                            subtitle = "Logged meals, dishes, and nutrient breakdown",
                            checked = includeFood,
                            onCheckedChange = { includeFood = it }
                        )
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        ExportCheckboxRow(
                            title = "Exercise & Workouts",
                            subtitle = "Calorie burn activities and duration",
                            checked = includeExercise,
                            onCheckedChange = { includeExercise = it }
                        )
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        ExportCheckboxRow(
                            title = "Weight Tracking Logs",
                            subtitle = "Weight progression history & goals",
                            checked = includeWeight,
                            onCheckedChange = { includeWeight = it }
                        )
                        HorizontalDivider(color = Color(0xFFF0F0F0))
                        ExportCheckboxRow(
                            title = "Nutrient & Macro Summary",
                            subtitle = "Carbs, Protein, and Fat statistics",
                            checked = includeNutrientsSummary,
                            onCheckedChange = { includeNutrientsSummary = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 3. Format Selection
                    Text(
                        text = "Export Format",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selectedFormat == "PDF") 2.dp else 1.dp,
                                    color = if (selectedFormat == "PDF") GreenPrimary else CardBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedFormat = "PDF" }
                                .padding(horizontal = 4.dp, vertical = 12.dp)
                        ) {
                            RadioButton(
                                selected = selectedFormat == "PDF",
                                onClick = { selectedFormat = "PDF" },
                                colors = RadioButtonDefaults.colors(selectedColor = GreenPrimary)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("PDF Document", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Printable report", fontSize = 11.sp, color = TextMuted)
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selectedFormat == "CSV") 2.dp else 1.dp,
                                    color = if (selectedFormat == "CSV") GreenPrimary else CardBorder,
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedFormat = "CSV" }
                                .padding(horizontal = 4.dp, vertical = 12.dp)
                        ) {
                            RadioButton(
                                selected = selectedFormat == "CSV",
                                onClick = { selectedFormat = "CSV" },
                                colors = RadioButtonDefaults.colors(selectedColor = GreenPrimary)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text("CSV Spreadsheet", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                                Text("Excel data", fontSize = 11.sp, color = TextMuted)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            enabled = !isGenerating,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel", color = TextMuted, fontSize = 15.sp)
                        }

                        Button(
                            onClick = {
                                isGenerating = true
                                coroutineScope.launch {
                                    val options = ReportOptions(
                                        startDate, endDate, includeFood, includeExercise, includeWeight, includeNutrientsSummary
                                    )
                                    val report = ReportBuilder.build(userProfile, mealEntries, weightLogs, options)
                                    val file = ReportExporter.export(context, report, pdf = selectedFormat == "PDF")
                                    isGenerating = false

                                    if (file != null) {
                                        shareOrOpenFile(context, file, selectedFormat)
                                        onDismiss()
                                    } else {
                                        Toast.makeText(context, "Error generating report file", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            enabled = !isGenerating && isRangeValid && (includeFood || includeExercise || includeWeight || includeNutrientsSummary),
                            colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1.5f)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Generating...", fontSize = 14.sp, color = Color.White)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.FileDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export $selectedFormat", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    )

    if (showStartDatePicker) {
        PastDatePickerDialog(startDate, onDismiss = { showStartDatePicker = false }) { startDate = it }
    }
    if (showEndDatePicker) {
        PastDatePickerDialog(endDate, onDismiss = { showEndDatePicker = false }) { endDate = it }
    }
}

@Composable
private fun ExportCheckboxRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(checkedColor = GreenPrimary)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Text(text = subtitle, fontSize = 11.sp, color = TextMuted)
        }
    }
}

private fun shareOrOpenFile(context: Context, file: File, format: String) {
    try {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = if (format == "PDF") "application/pdf" else "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "TrackBite Health & Nutrition Export")
            putExtra(Intent.EXTRA_TEXT, "Attached is your exported TrackBite report.")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        context.startActivity(Intent.createChooser(intent, "Share TrackBite Report"))
    } catch (e: Exception) {
        Toast.makeText(context, "The report could not be shared.", Toast.LENGTH_LONG).show()
    }
}

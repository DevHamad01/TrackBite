package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.MaterialTheme
import com.example.domain.GoalCalculator
import com.example.domain.WeightGoal
import com.example.util.Units
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyGoalCalculatorScreen(
    weightUnit: String,
    initialWeightKg: Float?,
    initialTargetKg: Float,
    onBackClick: () -> Unit,
    onFinish: (targetCalories: Int, targetWeightKg: Float?) -> Unit,
    modifier: Modifier = Modifier
) {
    var step by rememberSaveable { mutableIntStateOf(1) }

    // User responses
    var selectedGoal by rememberSaveable { mutableStateOf("Gain Weight") } // Lose Weight, Maintain Weight, Gain Weight
    var currentWeightKg by rememberSaveable { mutableFloatStateOf((initialWeightKg ?: 70f).coerceIn(MIN_KG, MAX_KG)) }
    var targetWeightKg by rememberSaveable { mutableFloatStateOf(initialTargetKg.coerceIn(MIN_KG, MAX_KG)) }
    var selectedGender by rememberSaveable { mutableStateOf("Male") } // Male, Female
    var heightFeet by rememberSaveable { mutableIntStateOf(5) }
    var heightInches by rememberSaveable { mutableIntStateOf(8) }
    var ageYears by rememberSaveable { mutableIntStateOf(22) }
    var weeklyRateKg by rememberSaveable { mutableFloatStateOf(0.5f) } // 0.25, 0.5, 1.0

    val totalSteps = 8
    val progress = step.toFloat() / totalSteps.toFloat()

    val heightCm = GoalCalculator.heightCm(heightFeet, heightInches)
    val goal = WeightGoal.entries.first { it.label == selectedGoal }
    val calculatedCalories = GoalCalculator.dailyCalories(
        goal, currentWeightKg, heightCm, ageYears, selectedGender == "Male", weeklyRateKg
    )
    val isTargetValid = GoalCalculator.isTargetValid(goal, currentWeightKg, targetWeightKg)

    // Keeping the same weight needs neither a target (step 5) nor a pace (step 7).
    fun move(direction: Int) {
        step += direction
        if (goal == WeightGoal.MAINTAIN && (step == 5 || step == 7)) step += direction
    }

    BackHandler(enabled = step > 1) { move(-1) }

    val buttonBlue = GreenPrimary

    Scaffold(
        topBar = {
            Column(modifier = Modifier.statusBarsPadding()) {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(onClick = {
                            if (step > 1) {
                                move(-1)
                            } else {
                                onBackClick()
                            }
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
                )
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = buttonBlue,
                    trackColor = Color(0xFFE3EBF3)
                )
            }
        },
        containerColor = Color.White,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            when (step) {
                1 -> {
                    // Step 1: What's your goal?
                    Text(
                        text = "What's your goal?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
                    )

                    val goals = listOf("Lose Weight", "Maintain Weight", "Gain Weight")
                    goals.forEach { goalOption ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (selectedGoal == goalOption),
                                    onClick = { selectedGoal = goalOption }
                                )
                                .padding(vertical = 12.dp)
                        ) {
                            RadioButton(
                                selected = (selectedGoal == goalOption),
                                onClick = { selectedGoal = goalOption },
                                colors = RadioButtonDefaults.colors(selectedColor = buttonBlue)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = goalOption,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                2 -> {
                    // Step 2: What's your weight?
                    Text(
                        text = "What's your weight?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${Units.fromKg(currentWeightKg, weightUnit).roundToInt()}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = Units.weightLabel(weightUnit),
                            fontSize = 18.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Slider(
                        value = Units.fromKg(currentWeightKg, weightUnit),
                            onValueChange = { currentWeightKg = Units.toKg(it.roundToInt().toFloat(), weightUnit) },
                            valueRange = Units.fromKg(MIN_KG, weightUnit)..Units.fromKg(MAX_KG, weightUnit),
                        colors = SliderDefaults.colors(
                            thumbColor = buttonBlue,
                            activeTrackColor = buttonBlue,
                            inactiveTrackColor = Color(0xFFE3EBF3)
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                3 -> {
                    // Step 3: What's your gender?
                    Text(
                        text = "What's your gender?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
                    )

                    val genders = listOf("Male", "Female")
                    genders.forEach { genderOption ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (selectedGender == genderOption),
                                    onClick = { selectedGender = genderOption }
                                )
                                .padding(vertical = 12.dp)
                        ) {
                            RadioButton(
                                selected = (selectedGender == genderOption),
                                onClick = { selectedGender = genderOption },
                                colors = RadioButtonDefaults.colors(selectedColor = buttonBlue)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(
                                text = genderOption,
                                fontSize = 18.sp,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                4 -> {
                    // Step 4: How tall are you?
                    Text(
                        text = "How tall are you?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
                    )

                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${heightFeet}'  ${heightInches}\"",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "ft",
                            fontSize = 18.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Row(
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Feet", fontSize = 14.sp, color = TextMuted)
                            Slider(
                                value = heightFeet.toFloat(),
                                onValueChange = { heightFeet = it.roundToInt() },
                                valueRange = 4f..7f,
                                steps = 2,
                                colors = SliderDefaults.colors(thumbColor = buttonBlue, activeTrackColor = buttonBlue),
                                modifier = Modifier.width(120.dp)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Inches", fontSize = 14.sp, color = TextMuted)
                            Slider(
                                value = heightInches.toFloat(),
                                onValueChange = { heightInches = it.roundToInt() },
                                valueRange = 0f..11f,
                                steps = 10,
                                colors = SliderDefaults.colors(thumbColor = buttonBlue, activeTrackColor = buttonBlue),
                                modifier = Modifier.width(120.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                5 -> {
                    // Step 5: What is your target weight?
                    Text(
                        text = "What is your target weight?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp)
                    )

                    Text(
                        text = GoalCalculator.healthyWeightKg(heightCm).let {
                            "Recommended range: ${Units.fromKg(it.start, weightUnit).roundToInt()}-" +
                                "${Units.fromKg(it.endInclusive, weightUnit).roundToInt()} ${Units.weightLabel(weightUnit)}"
                        },
                        fontSize = 14.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 8.dp, bottom = 32.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${Units.fromKg(targetWeightKg, weightUnit).roundToInt()}",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = Units.weightLabel(weightUnit),
                            fontSize = 18.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Slider(
                        value = Units.fromKg(targetWeightKg, weightUnit),
                            onValueChange = { targetWeightKg = Units.toKg(it.roundToInt().toFloat(), weightUnit) },
                            valueRange = Units.fromKg(MIN_KG, weightUnit)..Units.fromKg(MAX_KG, weightUnit),
                        colors = SliderDefaults.colors(
                            thumbColor = buttonBlue,
                            activeTrackColor = buttonBlue,
                            inactiveTrackColor = Color(0xFFE3EBF3)
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    if (!isTargetValid) {
                        Text(
                            text = if (goal == WeightGoal.LOSE) "To lose weight, choose a target below your current weight."
                            else "To gain weight, choose a target above your current weight.",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Button(
                        enabled = isTargetValid,
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                6 -> {
                    // Step 6: How old are you?
                    Text(
                        text = "How old are you?",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$ageYears",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "years",
                            fontSize = 18.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Slider(
                        value = ageYears.toFloat(),
                        onValueChange = { ageYears = it.roundToInt() },
                        valueRange = 12f..90f,
                        colors = SliderDefaults.colors(
                            thumbColor = buttonBlue,
                            activeTrackColor = buttonBlue,
                            inactiveTrackColor = Color(0xFFE3EBF3)
                        ),
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                7 -> {
                    // Step 7: How quickly do you want to gain/lose weight? (Matching reference screenshot)
                    val rateTitle = when (selectedGoal) {
                        "Gain Weight" -> "How quickly do you want to gain weight?"
                        "Lose Weight" -> "How quickly do you want to lose weight?"
                        else -> "What is your target pace?"
                    }

                    Text(
                        text = rateTitle,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 24.dp, bottom = 32.dp)
                    )

                    val actionType = if (selectedGoal == "Lose Weight") "Loss" else "Gain"
                    val rates = listOf(
                        Triple(0.25f, "Mild Weight $actionType (0.25 kg/week)", goalDateText(currentWeightKg, targetWeightKg, 0.25f)),
                        Triple(0.5f, "Weight $actionType (0.5 kg/week)", goalDateText(currentWeightKg, targetWeightKg, 0.5f)),
                        Triple(1.0f, "Fast Weight $actionType (1 kg/week)", goalDateText(currentWeightKg, targetWeightKg, 1.0f))
                    )

                    rates.forEach { (rateValue, label, dateStr) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = (weeklyRateKg == rateValue),
                                    onClick = { weeklyRateKg = rateValue }
                                )
                                .padding(vertical = 14.dp)
                        ) {
                            RadioButton(
                                selected = (weeklyRateKg == rateValue),
                                onClick = { weeklyRateKg = rateValue },
                                colors = RadioButtonDefaults.colors(selectedColor = buttonBlue)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = label,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Reach your goal by $dateStr",
                                    fontSize = 14.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { move(1) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Next", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                8 -> {
                    // Step 8: Final Calculated Daily Goal (Matching reference screenshot)
                    Text(
                        text = "Daily Calorie Goal",
                        fontSize = 16.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(top = 16.dp)
                    )

                    Text(
                        text = "$calculatedCalories kcal",
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                        modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
                    )

                    val actionText = when (selectedGoal) {
                        "Gain Weight" -> "gain $weeklyRateKg kg per week"
                        "Lose Weight" -> "lose $weeklyRateKg kg per week"
                        else -> "maintain your weight"
                    }

                    Text(
                        text = "This is the number of calories you would need to consume to $actionText" +
                            if (calculatedCalories == GoalCalculator.MIN_CALORIES) ". It is the lowest goal suggested here, so your pace may be slower." else "",
                        fontSize = 15.sp,
                        color = TextSecondary,
                        lineHeight = 22.sp
                    )

                    Spacer(modifier = Modifier.height(28.dp))
                    HorizontalDivider(color = Color(0xFFEAEAEA), thickness = 1.dp)
                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Good luck on your health journey! 🌿",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Spacer(modifier = Modifier.weight(1f))

                    Button(
                        onClick = { onFinish(calculatedCalories, targetWeightKg.takeIf { goal != WeightGoal.MAINTAIN }) },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = buttonBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Text(text = "Finish", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }
            }
        }
    }
}

private const val MIN_KG = 30f
private const val MAX_KG = 200f

private fun goalDateText(currentKg: Float, targetKg: Float, kgPerWeek: Float): String =
    GoalCalculator.goalDate(LocalDate.now(), currentKg, targetKg, kgPerWeek)
        .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH))

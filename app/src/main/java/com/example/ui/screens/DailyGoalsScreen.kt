package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import com.example.util.Limits
import com.example.domain.NutritionCalculator
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.UserProfile
import com.example.ui.theme.CardBorder
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyGoalsScreen(
    userProfile: UserProfile,
    onBackClick: () -> Unit,
    onOpenCalculatorClick: () -> Unit,
    onSaveGoals: (calories: Int, carbsPct: Int, proteinPct: Int, fatPct: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    // Null until the user types: the fields follow the saved goals, and only real edits are saved.
    var caloriesEdit by rememberSaveable { mutableStateOf<String?>(null) }
    var carbsEdit by rememberSaveable { mutableStateOf<String?>(null) }
    var proteinEdit by rememberSaveable { mutableStateOf<String?>(null) }
    var fatEdit by rememberSaveable { mutableStateOf<String?>(null) }

    val caloriesStr = caloriesEdit ?: userProfile.targetCalories.toString()
    val carbsPctStr = carbsEdit ?: userProfile.carbsPct.toString()
    val proteinPctStr = proteinEdit ?: userProfile.proteinPct.toString()
    val fatPctStr = fatEdit ?: userProfile.fatPct.toString()

    val calories = Limits.parseGoalCalories(caloriesStr)
    val percents = listOf(carbsPctStr, proteinPctStr, fatPctStr).map(Limits::parsePercent)
    val percentTotal = percents.sumOf { it ?: 0 }
    val arePercentsValid = percents.all { it != null } && percentTotal == 100
    val (carbsGrams, proteinGrams, fatGrams) = NutritionCalculator.macroGrams(
        calories ?: userProfile.targetCalories, percents[0] ?: 0, percents[1] ?: 0, percents[2] ?: 0
    )

    LaunchedEffect(caloriesEdit, carbsEdit, proteinEdit, fatEdit) {
        val isEdited = listOf(caloriesEdit, carbsEdit, proteinEdit, fatEdit).any { it != null }
        if (isEdited && calories != null && arePercentsValid) {
            onSaveGoals(calories, percents[0]!!, percents[1]!!, percents[2]!!)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Daily Goals",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White),
                modifier = Modifier.statusBarsPadding()
            )
        },
        containerColor = Color.White,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Calories section
            Text(
                text = "Calories",
                fontSize = 14.sp,
                color = TextMuted
            )

            TextField(
                value = caloriesStr,
                onValueChange = { caloriesEdit = it },
                isError = calories == null,
                supportingText = if (calories != null) null else ({
                    Text("Not saved. Enter ${Limits.MIN_GOAL_CALORIES} to ${Limits.MAX_CALORIES} calories")
                }),
                textStyle = androidx.compose.ui.text.TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    errorContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.DarkGray,
                    unfocusedIndicatorColor = CardBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Use daily calorie goal calculator link
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { onOpenCalculatorClick() }
                    .padding(vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Calculate,
                    contentDescription = null,
                    tint = GreenPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Use daily calorie goal calculator",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GreenPrimary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Carbohydrates section
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Carbohydrates ${carbsGrams}g",
                    fontSize = 15.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = carbsPctStr,
                    onValueChange = { carbsEdit = it },
                    isError = !arePercentsValid,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 18.sp,
                        color = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.DarkGray,
                        unfocusedIndicatorColor = CardBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "%",
                    fontSize = 18.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Protein section
            Text(
                text = "Protein ${proteinGrams}g",
                fontSize = 15.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = proteinPctStr,
                    onValueChange = { proteinEdit = it },
                    isError = !arePercentsValid,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 18.sp,
                        color = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.DarkGray,
                        unfocusedIndicatorColor = CardBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "%",
                    fontSize = 18.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Fat section
            Text(
                text = "Fat ${fatGrams}g",
                fontSize = 15.sp,
                color = TextPrimary,
                fontWeight = FontWeight.Medium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = fatPctStr,
                    onValueChange = { fatEdit = it },
                    isError = !arePercentsValid,
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 18.sp,
                        color = TextPrimary
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        errorContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.DarkGray,
                        unfocusedIndicatorColor = CardBorder
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "%",
                    fontSize = 18.sp,
                    color = TextMuted,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            if (!arePercentsValid) {
                Text(
                    text = "Not saved. The three percentages must add up to 100 (now $percentTotal)",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }
    }
}

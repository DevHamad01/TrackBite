package com.example.ui.screens

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import com.example.util.Limits
import com.example.ui.components.PickerField
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MealEntry
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdjustMacrosScreen(
    mealEntry: MealEntry,
    onSave: (entry: MealEntry, calories: Int, carbs: Int, protein: Int, fat: Int) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var entryType by rememberSaveable { mutableStateOf(if (mealEntry.totalCalories < 0) "Exercise" else "Food") }
    var isDropdownExpanded by remember { mutableStateOf(false) }

    var caloriesText by rememberSaveable { mutableStateOf(Math.abs(mealEntry.totalCalories).toString()) }
    var carbsText by rememberSaveable { mutableStateOf(mealEntry.totalCarbs.toString()) }
    var proteinText by rememberSaveable { mutableStateOf(mealEntry.totalProtein.toString()) }
    var fatText by rememberSaveable { mutableStateOf(mealEntry.totalFat.toString()) }

    val calories = Limits.parseCalories(caloriesText)
    val carbs = Limits.parseMacro(carbsText)
    val protein = Limits.parseMacro(proteinText)
    val fat = Limits.parseMacro(fatText)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Adjust Calories & Macros",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Entry Type Dropdown
            Text(
                text = "Entry type",
                fontSize = 13.sp,
                color = TextMuted,
                modifier = Modifier.padding(bottom = 4.dp)
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                PickerField(
                    value = entryType,
                    icon = Icons.Default.ArrowDropDown,
                    description = "Select type",
                    onClick = { isDropdownExpanded = true },
                    showBorder = false,
                    modifier = Modifier.fillMaxWidth()
                )

                DropdownMenu(
                    expanded = isDropdownExpanded,
                    onDismissRequest = { isDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Food") },
                        onClick = {
                            entryType = "Food"
                            isDropdownExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Exercise") },
                        onClick = {
                            entryType = "Exercise"
                            isDropdownExpanded = false
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Calories
            OutlinedTextField(
                value = caloriesText,
                onValueChange = { caloriesText = it },
                label = { Text("Calories") },
                isError = calories == null,
                supportingText = if (calories != null) null else ({ Text("Enter a whole number from 0 to ${Limits.MAX_CALORIES}") }),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Carbohydrates
            OutlinedTextField(
                value = carbsText,
                onValueChange = { carbsText = it },
                label = { Text("Carbohydrates") },
                isError = carbs == null,
                supportingText = if (carbs != null) null else ({ Text("Enter a whole number from 0 to ${Limits.MAX_MACRO_GRAMS}") }),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Protein
            OutlinedTextField(
                value = proteinText,
                onValueChange = { proteinText = it },
                label = { Text("Protein") },
                isError = protein == null,
                supportingText = if (protein != null) null else ({ Text("Enter a whole number from 0 to ${Limits.MAX_MACRO_GRAMS}") }),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Fat
            OutlinedTextField(
                value = fatText,
                onValueChange = { fatText = it },
                label = { Text("Fat") },
                isError = fat == null,
                supportingText = if (fat != null) null else ({ Text("Enter a whole number from 0 to ${Limits.MAX_MACRO_GRAMS}") }),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(28.dp))

            // Submit Button
            Button(
                enabled = listOf(calories, carbs, protein, fat).all { it != null },
                onClick = {
                    val signed = if (entryType == "Food") calories!! else -calories!!
                    onSave(mealEntry, signed, carbs!!, protein!!, fat!!)
                    onBackClick()
                },
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEFF3F8)),
                modifier = Modifier.padding(start = 0.dp)
            ) {
                Text(
                    text = "Submit",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF336699),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 2.dp)
                )
            }
        }
    }
}

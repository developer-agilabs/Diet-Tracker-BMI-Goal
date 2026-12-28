package com.developer.agilabs.nutrilocal.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FreeBreakfast
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.developer.agilabs.nutrilocal.app.domain.HealthCalculator
import com.developer.agilabs.nutrilocal.app.model.ActivityEntry
import com.developer.agilabs.nutrilocal.app.model.MealEntry
import com.developer.agilabs.nutrilocal.app.model.MealType
import com.developer.agilabs.nutrilocal.app.ui.AppUiState
import com.developer.agilabs.nutrilocal.app.ui.components.CalorieRing
import com.developer.agilabs.nutrilocal.app.ui.components.MacroProgressBar
import com.developer.agilabs.nutrilocal.app.ui.theme.CarbsAmber
import com.developer.agilabs.nutrilocal.app.ui.theme.CoralAccent
import com.developer.agilabs.nutrilocal.app.ui.theme.FatRose
import com.developer.agilabs.nutrilocal.app.ui.theme.FiberGreen
import com.developer.agilabs.nutrilocal.app.ui.theme.ProteinBlue
import com.developer.agilabs.nutrilocal.app.ui.theme.WaterSky
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    state: AppUiState,
    onSelectDate: (LocalDate) -> Unit,
    onAddMeal: (MealType) -> Unit,
    onDeleteMeal: (Long) -> Unit,
    onAdjustWater: (Int) -> Unit,
    onAdjustSteps: (Int) -> Unit,
    onLogActivity: (name: String, durationMin: Int, met: Double) -> Unit,
    onDeleteActivity: (Long) -> Unit,
    onRequestStepPermission: () -> Unit,
    onOpenNutrientsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = LocalDate.now()
    val dateLabel = when (state.selectedDate) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> state.selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM"))
    }
    val greeting = if (state.profile.name.isNotBlank()) "Hi, ${state.profile.name}" else "NutriLocal"
    val groupedMeals = state.meals.groupBy { it.mealType }
    var showLogActivity by remember { mutableStateOf(false) }

    val stepBurnKcal = HealthCalculator.estimateStepCalories(state.steps, state.profile.currentWeightKg)
    val workoutBurnKcal = state.activities.sumOf { it.burnedKcal }
    val totalBurnedKcal = stepBurnKcal + workoutBurnKcal
    val distanceKm = HealthCalculator.estimateStepDistanceKm(state.steps, state.profile.heightCm)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header + Date Switcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Stored locally on device",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    ) {
                        IconButton(
                            onClick = { onSelectDate(state.selectedDate.minusDays(1)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronLeft, "Previous day", modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { onSelectDate(state.selectedDate.plusDays(1)) },
                            enabled = state.selectedDate.isBefore(today),
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.ChevronRight, "Next day", modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }

        // Calorie + Macro Summary Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CalorieRing(
                            consumedKcal = state.dayTotals.kcal,
                            targetKcal = state.plan.targetKcal,
                            burnedKcal = totalBurnedKcal,
                            includeBurnInBudget = state.profile.includeBurnInBudget,
                            size = 148.dp,
                            strokeWidth = 13.dp
                        )
                        Spacer(Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CalorieMiniRow("Daily Goal", "${state.plan.targetKcal.roundToInt()} kcal")
                            CalorieMiniRow("Food Eaten", "${state.dayTotals.kcal.roundToInt()} kcal")
                            CalorieMiniRow(
                                "Active Burn",
                                "-${totalBurnedKcal.roundToInt()} kcal",
                                valueColor = if (totalBurnedKcal > 0) CoralAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroProgressBar("Protein", state.dayTotals.proteinG, state.plan.proteinGoalG, ProteinBlue, Modifier.weight(1f))
                        MacroProgressBar("Carbs", state.dayTotals.carbsG, state.plan.carbsGoalG, CarbsAmber, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        MacroProgressBar("Fat", state.dayTotals.fatG, state.plan.fatGoalG, FatRose, Modifier.weight(1f))
                        MacroProgressBar("Fiber", state.dayTotals.fiberG, state.plan.fiberGoalG, FiberGreen, Modifier.weight(1f))
                    }
                }
            }
        }

        // Steps & Physical Activity Card
        item {
            ActivityTrackerCard(
                steps = state.steps,
                stepGoal = state.profile.dailyStepGoal,
                distanceKm = distanceKm,
                stepBurnKcal = stepBurnKcal,
                activities = state.activities,
                hasSensor = state.hasStepSensor,
                permissionGranted = state.stepPermissionGranted,
                isToday = state.selectedDate == today,
                onRequestPermission = onRequestStepPermission,
                onAdjustSteps = onAdjustSteps,
                onAddActivity = { showLogActivity = true },
                onDeleteActivity = onDeleteActivity
            )
        }

        // Water Tracker Card
        item {
            WaterTrackerCard(
                waterMl = state.waterMl,
                goalMl = state.plan.waterGoalMl,
                onAdjust = onAdjustWater
            )
        }

        // 4 Meal Cards
        MealType.entries.forEach { mealType ->
            item(key = mealType.name) {
                MealSectionCard(
                    mealType = mealType,
                    recommendedKcal = (state.plan.targetKcal * mealType.recommendedShare).roundToInt(),
                    entries = groupedMeals[mealType].orEmpty(),
                    onAddClick = { onAddMeal(mealType) },
                    onDeleteEntry = onDeleteMeal
                )
            }
        }

        // Micronutrient Snapshot Card
        item {
            val highlights = HealthCalculator.buildNutrientTargets(
                state.dayTotals, state.profile.gender, state.plan.targetKcal
            ).filter { it.key in listOf("iron", "calcium", "vit_c", "sodium") }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenNutrientsTab() },
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Micronutrient Snapshot", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = onOpenNutrientsTab, contentPadding = PaddingValues(0.dp)) {
                            Text("All 26 →", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        highlights.forEach { t ->
                            val pct = ((t.value / t.target.coerceAtLeast(0.1)) * 100).roundToInt()
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (t.isUpperLimit && pct > 100) Color(0xFFDC2626) else MaterialTheme.colorScheme.primary
                                )
                                Text(t.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLogActivity) {
        LogActivityDialog(
            weightKg = state.profile.currentWeightKg,
            onDismiss = { showLogActivity = false },
            onLog = { name, durationMin, met ->
                onLogActivity(name, durationMin, met)
                showLogActivity = false
            }
        )
    }
}

@Composable
private fun CalorieMiniRow(
    label: String,
    value: String,
    valueColor: Color = Color.Unspecified
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (valueColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else valueColor
        )
    }
}

@Composable
private fun ActivityTrackerCard(
    steps: Int,
    stepGoal: Int,
    distanceKm: Double,
    stepBurnKcal: Double,
    activities: List<ActivityEntry>,
    hasSensor: Boolean,
    permissionGranted: Boolean,
    isToday: Boolean,
    onRequestPermission: () -> Unit,
    onAdjustSteps: (Int) -> Unit,
    onAddActivity: () -> Unit,
    onDeleteActivity: (Long) -> Unit
) {
    val ratio by animateFloatAsState(
        targetValue = (steps.toFloat() / stepGoal.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(450),
        label = "stepsRatio"
    )
    val workoutKcal = activities.sumOf { it.burnedKcal }
    val totalBurn = stepBurnKcal + workoutKcal

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CoralAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.DirectionsWalk,
                            null,
                            tint = CoralAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Steps & Activity", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$steps / $stepGoal steps • ${"%.2f".format(distanceKm)} km",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Rounded.LocalFireDepartment,
                        null,
                        tint = CoralAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(2.dp))
                    Text(
                        "${totalBurn.roundToInt()} kcal",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CoralAccent
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CoralAccent.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(CoralAccent)
                )
            }

            // Sensor permission banner (only shown on today if permission missing & sensor exists)
            if (isToday && hasSensor && !permissionGranted) {
                Spacer(Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enable Live Hardware Step Counter")
                }
            } else if (isToday && !hasSensor) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "No hardware step sensor detected — use +500 or log workouts manually.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAdjustSteps(-500) },
                    enabled = steps > 0,
                    modifier = Modifier.weight(0.9f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("-500", style = MaterialTheme.typography.labelLarge)
                }
                OutlinedButton(
                    onClick = { onAdjustSteps(500) },
                    modifier = Modifier.weight(0.9f),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("+500", style = MaterialTheme.typography.labelLarge)
                }
                FilledTonalButton(
                    onClick = onAddActivity,
                    modifier = Modifier.weight(1.45f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.FitnessCenter, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Workout", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (activities.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                activities.forEachIndexed { idx, a ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                            modifier = Modifier.padding(vertical = 5.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                a.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "${a.durationMin} min • MET ${"%.1f".format(a.met)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            "-${a.burnedKcal.roundToInt()} kcal",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = CoralAccent
                        )
                        IconButton(
                            onClick = { onDeleteActivity(a.id) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove workout",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogActivityDialog(
    weightKg: Double,
    onDismiss: () -> Unit,
    onLog: (name: String, durationMin: Int, met: Double) -> Unit
) {
    val presets = HealthCalculator.activityPresets
    var selectedPreset by remember { mutableStateOf(presets[1]) } // Default: Brisk Walk
    var customName by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("30") }

    val duration = (durationText.toIntOrNull() ?: 30).coerceIn(1, 600)
    val estBurn = HealthCalculator.estimateActivityCalories(selectedPreset.met, weightKg, duration)
    val finalName = if (customName.isNotBlank()) customName.trim() else selectedPreset.label

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Physical Activity") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Pick an activity (calories calculated using MET × ${"%.1f".format(weightKg)} kg):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = selectedPreset.id == preset.id,
                            onClick = { selectedPreset = preset },
                            label = { Text(preset.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = durationText,
                    onValueChange = { durationText = it.filter(Char::isDigit).take(3) },
                    label = { Text("Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customName,
                    onValueChange = { customName = it },
                    label = { Text("Custom label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    color = CoralAccent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Estimated Burn", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${estBurn.roundToInt()} kcal",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = CoralAccent
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = (durationText.toIntOrNull() ?: 0) in 1..600,
                onClick = { onLog(finalName, duration, selectedPreset.met) }
            ) { Text("Log Workout") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun WaterTrackerCard(
    waterMl: Int,
    goalMl: Int,
    onAdjust: (Int) -> Unit
) {
    val ratio by animateFloatAsState(
        targetValue = (waterMl.toFloat() / goalMl.coerceAtLeast(1)).coerceIn(0f, 1f),
        animationSpec = tween(400),
        label = "waterRatio"
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(WaterSky.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.WaterDrop, null, tint = WaterSky, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Water Intake", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${waterMl} ml / ${goalMl} ml (${(waterMl / 250)} glasses)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilledTonalIconButton(
                        onClick = { onAdjust(-250) },
                        enabled = waterMl > 0,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Remove, "Remove glass", modifier = Modifier.size(18.dp))
                    }
                    FilledTonalIconButton(
                        onClick = { onAdjust(250) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Rounded.Add, "Add 250ml glass", modifier = Modifier.size(18.dp))
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(WaterSky.copy(alpha = 0.16f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(WaterSky)
                )
            }
        }
    }
}

@Composable
private fun MealSectionCard(
    mealType: MealType,
    recommendedKcal: Int,
    entries: List<MealEntry>,
    onAddClick: () -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    val mealKcal = entries.sumOf { it.nutrients.kcal }.roundToInt()
    val icon: ImageVector = when (mealType) {
        MealType.BREAKFAST -> Icons.Rounded.FreeBreakfast
        MealType.LUNCH -> Icons.Rounded.LunchDining
        MealType.SNACK -> Icons.Rounded.Fastfood
        MealType.DINNER -> Icons.Rounded.NightlightRound
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(mealType.label, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "$mealKcal / $recommendedKcal kcal",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                FilledTonalIconButton(
                    onClick = onAddClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Rounded.Add, "Add to ${mealType.label}", modifier = Modifier.size(20.dp))
                }
            }

            if (entries.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                entries.forEachIndexed { idx, e ->
                    if (idx > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = e.foodName,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${formatQty(e.quantity)} × ${e.servingLabel} • P ${e.nutrients.proteinG.roundToInt()}g C ${e.nutrients.carbsG.roundToInt()}g F ${e.nutrients.fatG.roundToInt()}g",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${e.nutrients.kcal.roundToInt()}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { onDeleteEntry(e.id) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatQty(q: Double): String =
    if (q == q.roundToInt().toDouble()) "${q.roundToInt()}" else "%.1f".format(q)

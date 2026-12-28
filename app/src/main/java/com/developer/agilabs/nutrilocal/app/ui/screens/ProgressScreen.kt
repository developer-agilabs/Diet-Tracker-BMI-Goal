package com.developer.agilabs.nutrilocal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.developer.agilabs.nutrilocal.app.domain.HealthCalculator
import com.developer.agilabs.nutrilocal.app.ui.AppUiState
import com.developer.agilabs.nutrilocal.app.ui.components.BmiGauge
import com.developer.agilabs.nutrilocal.app.ui.components.CalorieAdherenceChart
import com.developer.agilabs.nutrilocal.app.ui.components.StepsBarChart
import com.developer.agilabs.nutrilocal.app.ui.components.WeightTrendChart
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(
    state: AppUiState,
    onLogWeight: (Double, String) -> Unit,
    onDeleteWeight: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showLogDialog by remember { mutableStateOf(false) }
    var show30Days by remember { mutableStateOf(false) }

    val startW = state.profile.startWeightKg
    val currentW = state.profile.currentWeightKg
    val targetW = state.profile.targetWeightKg
    val totalToMove = max(abs(startW - targetW), 0.1)
    val moved = if (startW >= targetW) startW - currentW else currentW - startW
    val progressFrac = (moved / totalToMove).toFloat().coerceIn(0f, 1f)
    val remainingKg = abs(currentW - targetW)

    val calPoints = if (show30Days) state.calorieHistory30d else state.calorieHistory7d
    val loggedDays = calPoints.filter { it.kcal > 0 }
    val avgKcal = if (loggedDays.isNotEmpty()) loggedDays.map { it.kcal }.average().roundToInt() else 0

    val stepPoints = if (show30Days) state.stepHistory30d else state.stepHistory7d
    val activeDays = stepPoints.filter { it.steps > 0 || it.burnedKcal > 0 }
    val avgSteps = if (activeDays.isNotEmpty()) activeDays.map { it.steps }.average().roundToInt() else 0
    val totalBurned = stepPoints.sumOf { it.burnedKcal }.roundToInt()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Progress & BMI", style = MaterialTheme.typography.headlineMedium)
                    Text(
                        "Healthy, sustainable weight tracking",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showLogDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Weight")
                }
            }
        }

        // Goal Progress Hero Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatBlock("Start", "${"%.1f".format(startW)} kg")
                        StatBlock("Current", "${"%.1f".format(currentW)} kg", highlight = true)
                        StatBlock("Target", "${"%.1f".format(targetW)} kg")
                    }
                    Spacer(Modifier.height(14.dp))
                    LinearProgressIndicator(
                        progress = { progressFrac },
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp))
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (remainingKg < 0.2) "Goal weight reached!"
                            else "${"%.1f".format(remainingKg)} kg to goal (${(progressFrac * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        state.plan.estimatedDaysToGoal?.let { days ->
                            Text(
                                text = "Est. ${HealthCalculator.formatDuration(days)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // BMI Gauge Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Body Mass Index", style = MaterialTheme.typography.titleMedium)
                        Text(
                            state.plan.bmiCategory,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    BmiGauge(bmi = state.plan.bmi)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Healthy range (${"%.0f".format(state.profile.heightCm)} cm): ${"%.1f".format(state.plan.healthyMinWeightKg)} – ${"%.1f".format(state.plan.healthyMaxWeightKg)} kg",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "ICMR Asian-Indian cutoff: ${state.plan.bmiCategoryIndian} (normal 18.5 – 22.9)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Weight Trend Chart
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Weight Trend", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    WeightTrendChart(
                        logs = state.weightLogs,
                        targetWeightKg = state.profile.targetWeightKg
                    )
                }
            }
        }

        // Calorie Adherence Chart
        item {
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
                        Column {
                            Text("Calorie Adherence", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (loggedDays.isEmpty()) "No meals logged yet"
                                else "Avg $avgKcal kcal / goal ${state.plan.targetKcal.roundToInt()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !show30Days, onClick = { show30Days = false }, label = { Text("7D") })
                            FilterChip(selected = show30Days, onClick = { show30Days = true }, label = { Text("30D") })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    CalorieAdherenceChart(points = calPoints, targetKcal = state.plan.targetKcal)
                }
            }
        }

        // Steps & Active Burn Chart
        item {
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
                        Column {
                            Text("Steps & Active Burn", style = MaterialTheme.typography.titleMedium)
                            Text(
                                if (activeDays.isEmpty()) "No steps or workouts logged yet"
                                else "Avg $avgSteps steps/day • $totalBurned kcal burnt",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = !show30Days, onClick = { show30Days = false }, label = { Text("7D") })
                            FilterChip(selected = show30Days, onClick = { show30Days = true }, label = { Text("30D") })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    StepsBarChart(points = stepPoints, stepGoal = state.profile.dailyStepGoal)
                }
            }
        }

        // Weight History List
        if (state.weightLogs.isNotEmpty()) {
            item {
                Text(
                    "Weight History",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            val reversed = state.weightLogs.reversed().take(15)
            items(reversed, key = { it.date }) { w ->
                val prettyDate = runCatching {
                    LocalDate.parse(w.date).format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy"))
                }.getOrDefault(w.date)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(prettyDate, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                            if (w.note.isNotBlank()) {
                                Text(w.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text(
                            "${"%.1f".format(w.weightKg)} kg",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        IconButton(onClick = { onDeleteWeight(w.date) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showLogDialog) {
        var weightText by remember { mutableStateOf("%.1f".format(state.profile.currentWeightKg)) }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Log Today's Weight") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = weightText,
                        onValueChange = { weightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note (optional, e.g., morning)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = (weightText.toDoubleOrNull() ?: 0.0) in 25.0..260.0,
                    onClick = {
                        weightText.toDoubleOrNull()?.let { onLogWeight(it, noteText) }
                        showLogDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLogDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StatBlock(label: String, value: String, highlight: Boolean = false) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = if (highlight) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

package com.developer.agilabs.nutrilocal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.developer.agilabs.nutrilocal.app.model.ActivityLevel
import com.developer.agilabs.nutrilocal.app.model.Gender
import com.developer.agilabs.nutrilocal.app.model.UserProfile
import com.developer.agilabs.nutrilocal.app.ui.AppUiState
import kotlin.math.roundToInt

@Composable
fun ProfileScreen(
    state: AppUiState,
    onUpdateProfile: (UserProfile) -> Unit,
    onDeleteCustomFood: (Long) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditGoal by remember { mutableStateOf(false) }
    var showCustomFoods by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Profile & Privacy", style = MaterialTheme.typography.headlineMedium)
        }

        // Offline Privacy Guarantee Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "100% On-Device Privacy",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "NutriLocal requests zero internet permissions and disables cloud backups. All logs stay strictly on your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }

        // Goal & Metabolism Card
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
                        Text("Your Goals", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showEditGoal = true }) {
                            Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit")
                        }
                    }
                    DetailRow("Name", state.profile.name.ifBlank { "Not set" })
                    DetailRow("Age / Sex", "${state.profile.age} yrs • ${state.profile.gender.label}")
                    DetailRow("Height", "${"%.0f".format(state.profile.heightCm)} cm")
                    DetailRow("Current → Target", "${"%.1f".format(state.profile.currentWeightKg)} → ${"%.1f".format(state.profile.targetWeightKg)} kg")
                    DetailRow("Activity", state.profile.activityLevel.label)
                    DetailRow("BMR / TDEE", "${state.plan.bmrKcal.roundToInt()} / ${state.plan.tdeeKcal.roundToInt()} kcal")
                    DetailRow("Daily Calorie Goal", "${state.plan.targetKcal.roundToInt()} kcal")
                    DetailRow("Daily Step Goal", "${state.profile.dailyStepGoal} steps")
                    DetailRow("Add Burn to Budget", if (state.profile.includeBurnInBudget) "Enabled" else "Off")
                    DetailRow("Macros (P / C / F)", "${state.plan.proteinGoalG}g / ${state.plan.carbsGoalG}g / ${state.plan.fatGoalG}g")
                }
            }
        }

        // Custom Foods Manager
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("My Custom Foods", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${state.customFoods.size} saved locally",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(onClick = { showCustomFoods = true }, shape = RoundedCornerShape(12.dp)) {
                        Text("Manage")
                    }
                }
            }
        }

        // Local Backup & Restore
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Local Backup (JSON)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Export or restore your history using files you control—no cloud account required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onExportBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export")
                        }
                        OutlinedButton(
                            onClick = onImportBackup,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                }
            }
        }

        // Offline Food Database Coverage & Attribution
        state.dbMeta?.let { meta ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Storage, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text("Offline Food Database", style = MaterialTheme.typography.titleMedium)
                        }
                        DetailRow("Total Bundled Items", "${meta.totalFoods} foods & recipes")
                        DetailRow("Indian (INDB / IFCT)", "${meta.indbCount} items")
                        DetailRow("USDA SR Legacy", "${meta.usdaSrLegacyCount} items")
                        DetailRow("USDA Foundation (2025)", "${meta.usdaFoundationCount} items")
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                        Text(meta.attributionIndb, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(meta.attributionUsda, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Danger zone
        item {
            OutlinedButton(
                onClick = { showClearConfirm = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Erase All Local Data")
            }
        }
    }

    if (showEditGoal) {
        EditGoalDialog(
            initial = state.profile,
            onDismiss = { showEditGoal = false },
            onSave = { updated ->
                onUpdateProfile(updated)
                showEditGoal = false
            }
        )
    }

    if (showCustomFoods) {
        AlertDialog(
            onDismissRequest = { showCustomFoods = false },
            title = { Text("My Custom Foods") },
            text = {
                if (state.customFoods.isEmpty()) {
                    Text("You haven't created any custom foods yet. Tap '+ Custom Food' in the food search screen.")
                } else {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        state.customFoods.forEach { f ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(f.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        "${(f.per100g.kcal * f.defaultServingGrams / 100.0).roundToInt()} kcal / ${f.defaultServingLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onDeleteCustomFood(f.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete")
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showCustomFoods = false }) { Text("Done") } }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Erase All Local Data?") },
            text = { Text("This permanently removes your profile, meals, water logs, weight history, and custom foods from this device. Export a JSON backup first if you want to keep a copy.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    }
                ) { Text("Erase Everything") }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun EditGoalDialog(
    initial: UserProfile,
    onDismiss: () -> Unit,
    onSave: (UserProfile) -> Unit
) {
    var name by remember { mutableStateOf(initial.name) }
    var ageText by remember { mutableStateOf("${initial.age}") }
    var gender by remember { mutableStateOf(initial.gender) }
    var heightText by remember { mutableStateOf("${"%.0f".format(initial.heightCm)}") }
    var currentText by remember { mutableStateOf("${"%.1f".format(initial.currentWeightKg)}") }
    var targetText by remember { mutableStateOf("${"%.1f".format(initial.targetWeightKg)}") }
    var activity by remember { mutableStateOf(initial.activityLevel) }
    var weeklyRate by remember { mutableDoubleStateOf(initial.weeklyGoalKg) }
    var stepGoalText by remember { mutableStateOf("${initial.dailyStepGoal}") }
    var includeBurn by remember { mutableStateOf(initial.includeBurnInBudget) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile & Goals") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(ageText, { ageText = it.filter(Char::isDigit).take(3) }, label = { Text("Age") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(heightText, { heightText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, label = { Text("Height cm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(currentText, { currentText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, label = { Text("Current kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(targetText, { targetText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, label = { Text("Target kg") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Gender.entries.forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.label) })
                    }
                }
                Text("Activity Level", style = MaterialTheme.typography.labelLarge)
                ActivityLevel.entries.forEach { lvl ->
                    FilterChip(selected = activity == lvl, onClick = { activity = lvl }, label = { Text(lvl.label) })
                }
                Text("Weekly Pace: ${"%.2f".format(weeklyRate)} kg/wk", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = weeklyRate.toFloat(),
                    onValueChange = { weeklyRate = (it * 4).roundToInt() / 4.0 },
                    valueRange = 0.25f..1.0f,
                    steps = 2
                )
                OutlinedTextField(
                    stepGoalText,
                    { stepGoalText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Daily Step Goal") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Add burned kcal to daily budget",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = includeBurn, onCheckedChange = { includeBurn = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            age = (ageText.toIntOrNull() ?: initial.age).coerceIn(13, 100),
                            gender = gender,
                            heightCm = (heightText.toDoubleOrNull() ?: initial.heightCm).coerceIn(100.0, 240.0),
                            currentWeightKg = (currentText.toDoubleOrNull() ?: initial.currentWeightKg).coerceIn(25.0, 260.0),
                            targetWeightKg = (targetText.toDoubleOrNull() ?: initial.targetWeightKg).coerceIn(25.0, 260.0),
                            activityLevel = activity,
                            weeklyGoalKg = weeklyRate,
                            dailyStepGoal = (stepGoalText.toIntOrNull() ?: initial.dailyStepGoal).coerceIn(1000, 50000),
                            includeBurnInBudget = includeBurn
                        )
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

package com.developer.agilabs.nutrilocal.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.developer.agilabs.nutrilocal.app.model.ActivityLevel
import com.developer.agilabs.nutrilocal.app.model.Gender
import com.developer.agilabs.nutrilocal.app.model.UserProfile
import com.developer.agilabs.nutrilocal.app.ui.theme.BmiHealthy
import com.developer.agilabs.nutrilocal.app.ui.theme.CoralAccent
import kotlin.math.roundToInt

@Composable
fun OnboardingScreen(
    onComplete: (UserProfile) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var ageText by remember { mutableStateOf("28") }
    var gender by remember { mutableStateOf(Gender.MALE) }
    var heightText by remember { mutableStateOf("172") }
    var currentWeightText by remember { mutableStateOf("78") }
    var targetWeightText by remember { mutableStateOf("70") }
    var activityLevel by remember { mutableStateOf(ActivityLevel.LIGHT) }
    var weeklyRate by remember { mutableDoubleStateOf(0.5) }

    val draftProfile = UserProfile(
        name = name,
        age = (ageText.toIntOrNull() ?: 28).coerceIn(13, 100),
        gender = gender,
        heightCm = (heightText.toDoubleOrNull() ?: 172.0).coerceIn(100.0, 240.0),
        startWeightKg = (currentWeightText.toDoubleOrNull() ?: 78.0).coerceIn(30.0, 250.0),
        currentWeightKg = (currentWeightText.toDoubleOrNull() ?: 78.0).coerceIn(30.0, 250.0),
        targetWeightKg = (targetWeightText.toDoubleOrNull() ?: 70.0).coerceIn(30.0, 250.0),
        activityLevel = activityLevel,
        weeklyGoalKg = weeklyRate
    )
    val plan = remember(draftProfile) { HealthCalculator.calculatePlan(draftProfile) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Spacer(Modifier.height(6.dp))

        // Privacy pill
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(50.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "100% Offline • Zero data leaves your device",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(18.dp))
        Text(
            text = when (step) {
                0 -> "Welcome to NutriLocal"
                1 -> "Your Body & Goal"
                else -> "Healthy Weight-Loss Plan"
            },
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = when (step) {
                0 -> "Tell us a little about yourself to calculate your safe daily calorie target."
                1 -> "We use BMI & Mifflin-St Jeor equations to design a sustainable plan."
                else -> "Pick an activity level and a comfortable weekly pace."
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { (step + 1) / 3f },
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
        )
        Spacer(Modifier.height(24.dp))

        when (step) {
            0 -> {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Your name (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { if (it.length <= 3) ageText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Age (years)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(18.dp))
                Text("Biological sex (for BMR accuracy)", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Gender.entries.forEach { g ->
                        FilterChip(
                            selected = gender == g,
                            onClick = { gender = g },
                            label = { Text(g.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            1 -> {
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                    label = { Text("Height (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = currentWeightText,
                        onValueChange = { currentWeightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Current (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = targetWeightText,
                        onValueChange = { targetWeightText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(5) },
                        label = { Text("Target (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                Spacer(Modifier.height(20.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Current BMI", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${"%.1f".format(plan.bmi)} • ${plan.bmiCategory}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Healthy range for your height: ${"%.1f".format(plan.healthyMinWeightKg)} – ${"%.1f".format(plan.healthyMaxWeightKg)} kg",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "ICMR Asian-Indian category: ${plan.bmiCategoryIndian}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            else -> {
                Text("Activity Level", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                ActivityLevel.entries.forEach { level ->
                    val selected = activityLevel == level
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { activityLevel = level },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = if (selected) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                            Text(
                                level.label,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                level.subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (plan.isLossGoal || plan.isGainGoal) {
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Weekly Pace", style = MaterialTheme.typography.labelLarge)
                        Text(
                            "${"%.2f".format(weeklyRate)} kg / week",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (weeklyRate > 0.75) CoralAccent else MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = weeklyRate.toFloat(),
                        onValueChange = { weeklyRate = (it * 4).roundToInt() / 4.0 },
                        valueRange = 0.25f..1.0f,
                        steps = 2
                    )
                    Text(
                        text = "Recommended healthy pace: 0.25 – 0.50 kg/week",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(18.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(Modifier.padding(18.dp)) {
                        Text("Your Daily Target", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "${plan.targetKcal.roundToInt()} kcal / day",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            MiniStat("Protein", "${plan.proteinGoalG}g")
                            MiniStat("Carbs", "${plan.carbsGoalG}g")
                            MiniStat("Fat", "${plan.fatGoalG}g")
                            MiniStat("Water", "${"%.1f".format(plan.waterGoalMl / 1000.0)}L")
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "BMR: ${plan.bmrKcal.roundToInt()} kcal • TDEE: ${plan.tdeeKcal.roundToInt()} kcal" +
                                (plan.estimatedDaysToGoal?.let { " • Est. ${HealthCalculator.formatDuration(it)}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        plan.safetyNote?.let { note ->
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                color = CoralAccent.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.WarningAmber, null, tint = CoralAccent, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(note, style = MaterialTheme.typography.bodyMedium, color = CoralAccent)
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f).height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back")
                }
            }
            Button(
                onClick = {
                    if (step < 2) step++ else onComplete(draftProfile)
                },
                modifier = Modifier.weight(1.4f).height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (step < 2) "Continue" else "Start My Plan")
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (step < 2) Icons.AutoMirrored.Rounded.ArrowForward else Icons.Rounded.CheckCircle,
                    null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = BmiHealthy)
    }
}

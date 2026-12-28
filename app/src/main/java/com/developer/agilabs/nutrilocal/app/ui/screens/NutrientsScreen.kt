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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.developer.agilabs.nutrilocal.app.domain.HealthCalculator
import com.developer.agilabs.nutrilocal.app.model.NutrientGroup
import com.developer.agilabs.nutrilocal.app.model.NutrientTarget
import com.developer.agilabs.nutrilocal.app.ui.AppUiState
import com.developer.agilabs.nutrilocal.app.ui.theme.BmiHealthy
import com.developer.agilabs.nutrilocal.app.ui.theme.CarbsAmber
import com.developer.agilabs.nutrilocal.app.ui.theme.CoralAccent
import com.developer.agilabs.nutrilocal.app.ui.theme.FatRose
import com.developer.agilabs.nutrilocal.app.ui.theme.ProteinBlue
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun NutrientsScreen(
    state: AppUiState,
    modifier: Modifier = Modifier
) {
    val targets = remember(state.dayTotals, state.profile.gender, state.plan.targetKcal) {
        HealthCalculator.buildNutrientTargets(
            state.dayTotals, state.profile.gender, state.plan.targetKcal
        )
    }
    val grouped = remember(targets) { targets.groupBy { it.group } }

    val pCal = state.dayTotals.proteinG * 4.0
    val cCal = state.dayTotals.carbsG * 4.0
    val fCal = state.dayTotals.fatG * 9.0
    val totalMacroCal = max(pCal + cCal + fCal, 1.0)
    val pPct = ((pCal / totalMacroCal) * 100).roundToInt()
    val cPct = ((cCal / totalMacroCal) * 100).roundToInt()
    val fPct = if (pCal + cCal + fCal < 1) 0 else (100 - pPct - cPct).coerceAtLeast(0)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Macro & Micronutrients", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Daily intake vs recommended targets (tailored for ${state.profile.gender.label})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Macro Calorie Split Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Energy Breakdown", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (pCal + cCal + fCal > 1) {
                            Box(Modifier.weight(max(pCal, 0.01).toFloat()).height(12.dp).background(ProteinBlue))
                            Box(Modifier.weight(max(cCal, 0.01).toFloat()).height(12.dp).background(CarbsAmber))
                            Box(Modifier.weight(max(fCal, 0.01).toFloat()).height(12.dp).background(FatRose))
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LegendPill("Protein", "$pPct% (${state.dayTotals.proteinG.roundToInt()}g)", ProteinBlue)
                        LegendPill("Carbs", "$cPct% (${state.dayTotals.carbsG.roundToInt()}g)", CarbsAmber)
                        LegendPill("Fat", "$fPct% (${state.dayTotals.fatG.roundToInt()}g)", FatRose)
                    }
                }
            }
        }

        NutrientGroup.entries.forEach { group ->
            val items = grouped[group].orEmpty()
            if (items.isNotEmpty()) {
                item(key = group.name) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(group.label, style = MaterialTheme.typography.titleMedium)
                            items.forEach { t ->
                                NutrientRow(t)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendPill(label: String, value: String, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.SemiBold)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun NutrientRow(t: NutrientTarget) {
    val ratio = (t.value / max(t.target, 0.01)).toFloat()
    val pct = (ratio * 100).roundToInt()
    val barColor = when {
        t.isUpperLimit && ratio > 1.0f -> Color(0xFFDC2626)
        t.isUpperLimit && ratio > 0.8f -> CoralAccent
        !t.isUpperLimit && ratio >= 0.75f -> BmiHealthy
        else -> MaterialTheme.colorScheme.primary
    }
    val valStr = if (t.value >= 10) "%.0f".format(t.value) else "%.1f".format(t.value)
    val tgtStr = if (t.target >= 10) "%.0f".format(t.target) else "%.1f".format(t.target)

    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (t.isUpperLimit) "${t.label} (limit)" else t.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "$valStr / $tgtStr ${t.unit} ($pct%)",
                style = MaterialTheme.typography.labelSmall,
                color = if (t.isUpperLimit && ratio > 1f) Color(0xFFDC2626) else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(barColor.copy(alpha = 0.16f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(ratio.coerceIn(0f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

package com.developer.agilabs.nutrilocal.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.developer.agilabs.nutrilocal.app.domain.HealthCalculator
import com.developer.agilabs.nutrilocal.app.model.FoodFilter
import com.developer.agilabs.nutrilocal.app.model.FoodItem
import com.developer.agilabs.nutrilocal.app.model.FoodPortion
import com.developer.agilabs.nutrilocal.app.model.Gender
import com.developer.agilabs.nutrilocal.app.model.MealType
import com.developer.agilabs.nutrilocal.app.ui.AppUiState
import com.developer.agilabs.nutrilocal.app.ui.theme.CarbsAmber
import com.developer.agilabs.nutrilocal.app.ui.theme.FatRose
import com.developer.agilabs.nutrilocal.app.ui.theme.ProteinBlue
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodSearchScreen(
    state: AppUiState,
    initialMealType: MealType,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (FoodFilter) -> Unit,
    onFoodClick: (FoodItem) -> Unit,
    onDismissDetail: () -> Unit,
    onLogFood: (MealType, FoodItem, String, Double, Double) -> Unit,
    onCreateCustomFood: (
        name: String, category: String, servingLabel: String, servingGrams: Double,
        kcal: Double, protein: Double, carbs: Double, fat: Double,
        fiber: Double, sugar: Double, sodium: Double, calcium: Double, iron: Double, vitC: Double
    ) -> Unit
) {
    var selectedMeal by remember { mutableStateOf(initialMealType) }
    var showCreateCustom by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add to ${selectedMeal.label}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateCustom = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Custom Food", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Meal slot pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { m ->
                    FilterChip(
                        selected = selectedMeal == m,
                        onClick = { selectedMeal = m },
                        label = { Text(m.shortLabel) }
                    )
                }
            }

            // Search input
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Search dal, roti, dosa, banana, chicken...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            // Source / Cuisine filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FoodFilter.entries.forEach { f ->
                    FilterChip(
                        selected = state.searchFilter == f,
                        onClick = { onFilterChange(f) },
                        label = { Text(f.label) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 92.dp, top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.searchQuery.isBlank() && state.searchFilter == FoodFilter.ALL && state.recentFoods.isNotEmpty()) {
                    item {
                        Text(
                            "Recently Logged",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                    }
                    items(state.recentFoods.take(4), key = { "rec_${it.code}" }) { item ->
                        FoodResultRow(item = item, onClick = { onFoodClick(item) })
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Popular & Staple Foods",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }
                }

                if (state.searchResults.isEmpty() && !state.isSearching) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (state.searchFilter == FoodFilter.CUSTOM) "No custom foods yet"
                                    else "No foods matched \"${state.searchQuery}\"",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Tap + Custom Food below to add your own dish or recipe.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(state.searchResults, key = { it.code }) { item ->
                        FoodResultRow(item = item, onClick = { onFoodClick(item) })
                    }
                }
            }
        }
    }

    // Detail Modal Sheet
    state.activeFoodDetail?.let { food ->
        FoodDetailSheet(
            food = food,
            mealType = selectedMeal,
            gender = state.profile.gender,
            targetKcal = state.plan.targetKcal,
            onDismiss = onDismissDetail,
            onLog = { meal, label, qty, grams ->
                onLogFood(meal, food, label, qty, grams)
            }
        )
    }

    if (showCreateCustom) {
        CreateCustomFoodDialog(
            onDismiss = { showCreateCustom = false },
            onSave = { name, cat, sLabel, sGrams, kcal, p, c, f, fib, sug, sod, cal, iron, vitC ->
                onCreateCustomFood(name, cat, sLabel, sGrams, kcal, p, c, f, fib, sug, sod, cal, iron, vitC)
                showCreateCustom = false
            }
        )
    }
}

@Composable
private fun FoodResultRow(item: FoodItem, onClick: () -> Unit) {
    val servingFactor = item.defaultServingGrams / 100.0
    val kcal = (item.per100g.kcal * servingFactor).roundToInt()
    val p = item.per100g.proteinG * servingFactor
    val c = item.per100g.carbsG * servingFactor
    val f = item.per100g.fatG * servingFactor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = if (item.cuisine == "Indian") MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = if (item.isCustom) "Custom" else if (item.cuisine == "Indian") "Indian" else "USDA",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.cuisine == "Indian") MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = item.defaultServingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "P ${"%.1f".format(p)}g  •  C ${"%.1f".format(c)}g  •  F ${"%.1f".format(f)}g",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$kcal",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("kcal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodDetailSheet(
    food: FoodItem,
    mealType: MealType,
    gender: Gender,
    targetKcal: Double,
    onDismiss: () -> Unit,
    onLog: (MealType, String, Double, Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val portions = remember(food) {
        food.portions.ifEmpty { listOf(FoodPortion(food.defaultServingLabel, food.defaultServingGrams)) }
    }
    var selectedPortionIdx by remember { mutableIntStateOf(0) }
    var portionMenuOpen by remember { mutableStateOf(false) }
    var quantity by remember { mutableDoubleStateOf(1.0) }
    var chosenMeal by remember { mutableStateOf(mealType) }

    val portion = portions[selectedPortionIdx.coerceIn(0, portions.lastIndex)]
    val totalGrams = portion.grams * quantity
    val scaled = food.per100g.scale(totalGrams / 100.0)
    val targets = remember(scaled, gender, targetKcal) {
        HealthCalculator.buildNutrientTargets(scaled, gender, targetKcal)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = food.name,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${food.category} • ${food.source}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(16.dp))

            // Meal selector pills
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MealType.entries.forEach { m ->
                    FilterChip(
                        selected = chosenMeal == m,
                        onClick = { chosenMeal = m },
                        label = { Text(m.shortLabel) }
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Portion + Quantity row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1.3f)) {
                    OutlinedButton(
                        onClick = { portionMenuOpen = true },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "${portion.label} (${portion.grams.roundToInt()}g)",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    DropdownMenu(
                        expanded = portionMenuOpen,
                        onDismissRequest = { portionMenuOpen = false }
                    ) {
                        portions.forEachIndexed { idx, p ->
                            DropdownMenuItem(
                                text = { Text("${p.label} (${p.grams.roundToInt()}g)") },
                                onClick = {
                                    selectedPortionIdx = idx
                                    portionMenuOpen = false
                                }
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = { quantity = (quantity - 0.5).coerceAtLeast(0.5) },
                        modifier = Modifier.size(38.dp)
                    ) { Icon(Icons.Rounded.Remove, null) }
                    Text(
                        text = if (quantity == quantity.roundToInt().toDouble()) "${quantity.roundToInt()}" else "%.1f".format(quantity),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    )
                    FilledTonalIconButton(
                        onClick = { quantity = (quantity + 0.5).coerceAtMost(20.0) },
                        modifier = Modifier.size(38.dp)
                    ) { Icon(Icons.Rounded.Add, null) }
                }
            }

            Spacer(Modifier.height(16.dp))

            // Scaled Macro Summary Box
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(vertical = 14.dp, horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                MacroTile("Calories", "${scaled.kcal.roundToInt()}", "kcal", MaterialTheme.colorScheme.primary)
                MacroTile("Protein", "%.1f".format(scaled.proteinG), "g", ProteinBlue)
                MacroTile("Carbs", "%.1f".format(scaled.carbsG), "g", CarbsAmber)
                MacroTile("Fat", "%.1f".format(scaled.fatG), "g", FatRose)
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = { onLog(chosenMeal, portion.label, quantity, portion.grams) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Log ${scaled.kcal.roundToInt()} kcal to ${chosenMeal.label}", fontWeight = FontWeight.SemiBold)
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "Full Nutrient Composition (${totalGrams.roundToInt()}g)",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(8.dp))

            val nonZeroTargets = targets.filter { it.value > 0.001 }
            if (nonZeroTargets.isEmpty()) {
                Text(
                    "Only basic macro nutrients were recorded for this entry.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                nonZeroTargets.forEach { t ->
                    val dv = ((t.value / t.target.coerceAtLeast(0.01)) * 100).roundToInt()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(t.label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${if (t.value >= 10) "%.0f".format(t.value) else "%.1f".format(t.value)} ${t.unit}  ($dv% DV)",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                }
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun MacroTile(label: String, value: String, unit: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = color)
        Text("$label ($unit)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onSave: (
        name: String, category: String, servingLabel: String, servingGrams: Double,
        kcal: Double, protein: Double, carbs: Double, fat: Double,
        fiber: Double, sugar: Double, sodium: Double, calcium: Double, iron: Double, vitC: Double
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var servingLabel by remember { mutableStateOf("1 bowl") }
    var servingGrams by remember { mutableStateOf("150") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("") }
    var sugar by remember { mutableStateOf("") }
    var sodium by remember { mutableStateOf("") }
    var calcium by remember { mutableStateOf("") }
    var iron by remember { mutableStateOf("") }
    var vitC by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom Food") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Enter nutrition per serving (saved only on this device).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(name, { name = it }, label = { Text("Food / Recipe Name *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(servingLabel, { servingLabel = it }, label = { Text("Serving") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(servingGrams, { servingGrams = it }, label = { Text("Grams") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(kcal, { kcal = it }, label = { Text("Calories *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(protein, { protein = it }, label = { Text("Protein (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(carbs, { carbs = it }, label = { Text("Carbs (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(fat, { fat = it }, label = { Text("Fat (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Text("Optional Micronutrients", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(fiber, { fiber = it }, label = { Text("Fiber (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(sugar, { sugar = it }, label = { Text("Sugar (g)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(sodium, { sodium = it }, label = { Text("Sodium (mg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(calcium, { calcium = it }, label = { Text("Calcium (mg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(iron, { iron = it }, label = { Text("Iron (mg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(vitC, { vitC = it }, label = { Text("Vit C (mg)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && (kcal.toDoubleOrNull() ?: -1.0) >= 0.0,
                onClick = {
                    onSave(
                        name, "My Foods", servingLabel, servingGrams.toDoubleOrNull() ?: 100.0,
                        kcal.toDoubleOrNull() ?: 0.0, protein.toDoubleOrNull() ?: 0.0,
                        carbs.toDoubleOrNull() ?: 0.0, fat.toDoubleOrNull() ?: 0.0,
                        fiber.toDoubleOrNull() ?: 0.0, sugar.toDoubleOrNull() ?: 0.0,
                        sodium.toDoubleOrNull() ?: 0.0, calcium.toDoubleOrNull() ?: 0.0,
                        iron.toDoubleOrNull() ?: 0.0, vitC.toDoubleOrNull() ?: 0.0
                    )
                }
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

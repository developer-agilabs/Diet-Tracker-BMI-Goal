package com.developer.agilabs.nutrilocal.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.developer.agilabs.nutrilocal.app.model.MealType
import com.developer.agilabs.nutrilocal.app.ui.MainViewModel
import com.developer.agilabs.nutrilocal.app.ui.screens.FoodSearchScreen
import com.developer.agilabs.nutrilocal.app.ui.screens.NutrientsScreen
import com.developer.agilabs.nutrilocal.app.ui.screens.OnboardingScreen
import com.developer.agilabs.nutrilocal.app.ui.screens.ProfileScreen
import com.developer.agilabs.nutrilocal.app.ui.screens.ProgressScreen
import com.developer.agilabs.nutrilocal.app.ui.screens.TodayScreen
import com.developer.agilabs.nutrilocal.app.ui.theme.NutriLocalTheme
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime

private enum class AppTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Home),
    NUTRIENTS("Nutrients", Icons.Rounded.Analytics),
    PROGRESS("Progress", Icons.AutoMirrored.Rounded.ShowChart),
    PROFILE("Profile", Icons.Rounded.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NutriLocalTheme {
                NutriLocalRoot()
            }
        }
    }
}

@Composable
private fun NutriLocalRoot(vm: MainViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeTab by remember { mutableIntStateOf(0) }
    var searchOpenMeal by remember { mutableStateOf<MealType?>(null) }

    // Runtime permission for hardware step counter (Android 10+)
    val activityPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        vm.syncStepSensorState()
        scope.launch {
            snackbarHostState.showSnackbar(
                if (granted) "Live hardware step counter enabled"
                else "Step sensor permission denied — you can still log steps manually"
            )
        }
    }

    // SAF Local Backup Export / Import (zero internet permission needed!)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = vm.exportBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("Backup saved locally")
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Export failed: ${e.message}")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: ""
                    vm.importBackupJson(json)
                } catch (e: Exception) {
                    snackbarHostState.showSnackbar("Restore failed: ${e.message}")
                }
            }
        }
    }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            vm.clearMessage()
        }
    }

    if (state.isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    if (!state.profile.onboardingDone) {
        OnboardingScreen(onComplete = vm::completeOnboarding)
        return
    }

    // Full-screen Food Search Overlay when logging a meal
    searchOpenMeal?.let { mealType ->
        FoodSearchScreen(
            state = state,
            initialMealType = mealType,
            onBack = {
                searchOpenMeal = null
                vm.onSearchQueryChange("")
            },
            onQueryChange = vm::onSearchQueryChange,
            onFilterChange = vm::onSearchFilterChange,
            onFoodClick = vm::openFoodDetail,
            onDismissDetail = vm::closeFoodDetail,
            onLogFood = { chosenMeal, food, label, qty, grams ->
                vm.logMeal(chosenMeal, food, label, qty, grams)
                searchOpenMeal = null
            },
            onCreateCustomFood = { name, cat, sLabel, sGrams, kcal, p, c, f, fib, sug, sod, cal, iron, vitC ->
                vm.createCustomFood(name, cat, sLabel, sGrams, kcal, p, c, f, fib, sug, sod, cal, iron, vitC)
            }
        )
        return
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTab == AppTab.TODAY.ordinal) {
                FloatingActionButton(
                    onClick = { searchOpenMeal = suggestedMealForNow() },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(Icons.Rounded.Add, "Log food")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                AppTab.entries.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = activeTab == idx,
                        onClick = { activeTab = idx },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        when (AppTab.entries[activeTab]) {
            AppTab.TODAY -> TodayScreen(
                state = state,
                onSelectDate = vm::selectDate,
                onAddMeal = { mealType -> searchOpenMeal = mealType },
                onDeleteMeal = vm::deleteMeal,
                onAdjustWater = vm::adjustWater,
                onAdjustSteps = vm::adjustSteps,
                onLogActivity = vm::logActivity,
                onDeleteActivity = vm::deleteActivity,
                onRequestStepPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        activityPermLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                    } else {
                        vm.syncStepSensorState()
                    }
                },
                onOpenNutrientsTab = { activeTab = AppTab.NUTRIENTS.ordinal },
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.NUTRIENTS -> NutrientsScreen(
                state = state,
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.PROGRESS -> ProgressScreen(
                state = state,
                onLogWeight = { kg, note -> vm.logWeight(kg, note) },
                onDeleteWeight = vm::deleteWeightLog,
                modifier = Modifier.padding(innerPadding)
            )
            AppTab.PROFILE -> ProfileScreen(
                state = state,
                onUpdateProfile = vm::updateProfile,
                onDeleteCustomFood = vm::deleteCustomFood,
                onExportBackup = {
                    exportLauncher.launch("nutrilocal-backup-${LocalDate.now()}.json")
                },
                onImportBackup = {
                    importLauncher.launch(arrayOf("application/json", "*/*"))
                },
                onClearAllData = {
                    activeTab = 0
                    vm.clearAllData()
                },
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

private fun suggestedMealForNow(): MealType {
    val hour = LocalTime.now().hour
    return when {
        hour in 5..10 -> MealType.BREAKFAST
        hour in 11..15 -> MealType.LUNCH
        hour in 16..18 -> MealType.SNACK
        else -> MealType.DINNER
    }
}

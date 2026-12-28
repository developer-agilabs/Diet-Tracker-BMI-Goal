package com.developer.agilabs.nutrilocal.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.developer.agilabs.nutrilocal.app.NutriLocalApp
import com.developer.agilabs.nutrilocal.app.data.StepSensorTracker
import com.developer.agilabs.nutrilocal.app.domain.HealthCalculator
import com.developer.agilabs.nutrilocal.app.model.ActivityEntry
import com.developer.agilabs.nutrilocal.app.model.DailyCaloriePoint
import com.developer.agilabs.nutrilocal.app.model.DailyStepPoint
import com.developer.agilabs.nutrilocal.app.model.DatabaseMeta
import com.developer.agilabs.nutrilocal.app.model.FoodFilter
import com.developer.agilabs.nutrilocal.app.model.FoodItem
import com.developer.agilabs.nutrilocal.app.model.HealthyGoalPlan
import com.developer.agilabs.nutrilocal.app.model.MealEntry
import com.developer.agilabs.nutrilocal.app.model.MealType
import com.developer.agilabs.nutrilocal.app.model.NutrientTotals
import com.developer.agilabs.nutrilocal.app.model.UserProfile
import com.developer.agilabs.nutrilocal.app.model.WeightLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class AppUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile = UserProfile(),
    val plan: HealthyGoalPlan = HealthCalculator.calculatePlan(UserProfile()),
    val selectedDate: LocalDate = LocalDate.now(),
    val meals: List<MealEntry> = emptyList(),
    val dayTotals: NutrientTotals = NutrientTotals(),
    val waterMl: Int = 0,
    val steps: Int = 0,
    val activities: List<ActivityEntry> = emptyList(),
    val stepHistory7d: List<DailyStepPoint> = emptyList(),
    val stepHistory30d: List<DailyStepPoint> = emptyList(),
    val hasStepSensor: Boolean = false,
    val stepPermissionGranted: Boolean = false,
    val weightLogs: List<WeightLog> = emptyList(),
    val calorieHistory7d: List<DailyCaloriePoint> = emptyList(),
    val calorieHistory30d: List<DailyCaloriePoint> = emptyList(),
    val customFoods: List<FoodItem> = emptyList(),
    val recentFoods: List<FoodItem> = emptyList(),
    val searchQuery: String = "",
    val searchFilter: FoodFilter = FoodFilter.ALL,
    val searchResults: List<FoodItem> = emptyList(),
    val isSearching: Boolean = false,
    val activeFoodDetail: FoodItem? = null,
    val dbMeta: DatabaseMeta? = null,
    val statusMessage: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as NutriLocalApp).repository

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    private val stepTracker = StepSensorTracker(application) { totalSinceBoot ->
        val todayStr = LocalDate.now().toString()
        viewModelScope.launch {
            val updatedSteps = repo.recordSensorSteps(todayStr, totalSinceBoot)
            val weight = _uiState.value.profile.currentWeightKg
            val isViewingToday = _uiState.value.selectedDate == LocalDate.now()
            _uiState.update {
                it.copy(
                    steps = if (isViewingToday) updatedSteps else it.steps,
                    stepHistory7d = repo.getDailyStepHistory(7, weight),
                    stepHistory30d = repo.getDailyStepHistory(30, weight)
                )
            }
        }
    }

    init {
        loadInitial()
        syncStepSensorState()
    }

    fun syncStepSensorState() {
        val granted = stepTracker.hasPermission()
        val hasSensor = stepTracker.hasHardwareSensor
        _uiState.update {
            it.copy(hasStepSensor = hasSensor, stepPermissionGranted = granted)
        }
        if (granted && hasSensor) {
            stepTracker.start()
        } else {
            stepTracker.stop()
        }
    }

    override fun onCleared() {
        stepTracker.stop()
        super.onCleared()
    }

    private fun loadInitial() {
        viewModelScope.launch {
            val profile = repo.getProfile()
            val plan = HealthCalculator.calculatePlan(profile)
            val dateStr = LocalDate.now().toString()
            val meals = repo.getMealsForDate(dateStr)
            val water = repo.getWaterMl(dateStr)
            val stepLog = repo.getStepLog(dateStr)
            val acts = repo.getActivitiesForDate(dateStr)
            val sh7 = repo.getDailyStepHistory(7, profile.currentWeightKg)
            val sh30 = repo.getDailyStepHistory(30, profile.currentWeightKg)
            val weights = repo.getWeightLogs()
            val h7 = repo.getDailyCalorieHistory(7)
            val h30 = repo.getDailyCalorieHistory(30)
            val customs = repo.getCustomFoods()
            val recents = repo.getRecentFoods()
            val meta = repo.getDatabaseMeta()
            val initialFoods = repo.searchFoods("", FoodFilter.ALL)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    profile = profile,
                    plan = plan,
                    meals = meals,
                    dayTotals = sumMeals(meals),
                    waterMl = water,
                    steps = stepLog.steps,
                    activities = acts,
                    stepHistory7d = sh7,
                    stepHistory30d = sh30,
                    hasStepSensor = stepTracker.hasHardwareSensor,
                    stepPermissionGranted = stepTracker.hasPermission(),
                    weightLogs = weights,
                    calorieHistory7d = h7,
                    calorieHistory30d = h30,
                    customFoods = customs,
                    recentFoods = recents,
                    dbMeta = meta,
                    searchResults = initialFoods
                )
            }
        }
    }

    fun refreshAll() {
        viewModelScope.launch {
            val dateStr = _uiState.value.selectedDate.toString()
            val profile = repo.getProfile()
            val meals = repo.getMealsForDate(dateStr)
            _uiState.update {
                it.copy(
                    profile = profile,
                    plan = HealthCalculator.calculatePlan(profile),
                    meals = meals,
                    dayTotals = sumMeals(meals),
                    waterMl = repo.getWaterMl(dateStr),
                    steps = repo.getStepLog(dateStr).steps,
                    activities = repo.getActivitiesForDate(dateStr),
                    stepHistory7d = repo.getDailyStepHistory(7, profile.currentWeightKg),
                    stepHistory30d = repo.getDailyStepHistory(30, profile.currentWeightKg),
                    weightLogs = repo.getWeightLogs(),
                    calorieHistory7d = repo.getDailyCalorieHistory(7),
                    calorieHistory30d = repo.getDailyCalorieHistory(30),
                    customFoods = repo.getCustomFoods(),
                    recentFoods = repo.getRecentFoods()
                )
            }
        }
    }

    fun selectDate(date: LocalDate) {
        if (date.isAfter(LocalDate.now())) return
        _uiState.update { it.copy(selectedDate = date) }
        viewModelScope.launch {
            val dateStr = date.toString()
            val meals = repo.getMealsForDate(dateStr)
            val water = repo.getWaterMl(dateStr)
            val stepLog = repo.getStepLog(dateStr)
            val acts = repo.getActivitiesForDate(dateStr)
            _uiState.update {
                it.copy(
                    meals = meals,
                    dayTotals = sumMeals(meals),
                    waterMl = water,
                    steps = stepLog.steps,
                    activities = acts
                )
            }
        }
    }

    fun completeOnboarding(profile: UserProfile) {
        val saved = profile.copy(
            startWeightKg = profile.currentWeightKg,
            onboardingDone = true
        )
        viewModelScope.launch {
            repo.saveProfile(saved)
            repo.upsertWeightLog(LocalDate.now().toString(), saved.currentWeightKg, "Starting weight")
            refreshAll()
        }
    }

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            repo.saveProfile(profile.copy(onboardingDone = true))
            refreshAll()
            postMessage("Goals updated")
        }
    }

    // --- Water ---
    fun adjustWater(deltaMl: Int) {
        val current = _uiState.value.waterMl
        val next = (current + deltaMl).coerceIn(0, 8000)
        val dateStr = _uiState.value.selectedDate.toString()
        _uiState.update { it.copy(waterMl = next) }
        viewModelScope.launch {
            repo.setWaterMl(dateStr, next)
        }
    }

    // --- Steps & Activities ---
    fun adjustSteps(deltaSteps: Int) {
        val dateStr = _uiState.value.selectedDate.toString()
        val weight = _uiState.value.profile.currentWeightKg
        viewModelScope.launch {
            val next = repo.adjustManualSteps(dateStr, deltaSteps)
            _uiState.update {
                it.copy(
                    steps = next,
                    stepHistory7d = repo.getDailyStepHistory(7, weight),
                    stepHistory30d = repo.getDailyStepHistory(30, weight)
                )
            }
        }
    }

    fun logActivity(name: String, durationMin: Int, met: Double) {
        val dateStr = _uiState.value.selectedDate.toString()
        val weight = _uiState.value.profile.currentWeightKg
        val burned = HealthCalculator.estimateActivityCalories(met, weight, durationMin)
        viewModelScope.launch {
            repo.addActivityEntry(dateStr, name, durationMin, met, burned)
            _uiState.update {
                it.copy(
                    activities = repo.getActivitiesForDate(dateStr),
                    stepHistory7d = repo.getDailyStepHistory(7, weight),
                    stepHistory30d = repo.getDailyStepHistory(30, weight)
                )
            }
            postMessage("Logged $name (-${burned.toInt()} kcal)")
        }
    }

    fun deleteActivity(id: Long) {
        val dateStr = _uiState.value.selectedDate.toString()
        val weight = _uiState.value.profile.currentWeightKg
        viewModelScope.launch {
            repo.deleteActivityEntry(id)
            _uiState.update {
                it.copy(
                    activities = repo.getActivitiesForDate(dateStr),
                    stepHistory7d = repo.getDailyStepHistory(7, weight),
                    stepHistory30d = repo.getDailyStepHistory(30, weight)
                )
            }
        }
    }

    // --- Food Search ---
    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query, isSearching = true) }
        triggerSearch(query, _uiState.value.searchFilter)
    }

    fun onSearchFilterChange(filter: FoodFilter) {
        _uiState.update { it.copy(searchFilter = filter, isSearching = true) }
        triggerSearch(_uiState.value.searchQuery, filter)
    }

    private fun triggerSearch(query: String, filter: FoodFilter) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            if (query.isNotBlank()) delay(140)
            val results = repo.searchFoods(query, filter)
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun openFoodDetail(item: FoodItem) {
        viewModelScope.launch {
            val full = repo.getFoodDetails(item)
            _uiState.update { it.copy(activeFoodDetail = full) }
        }
    }

    fun closeFoodDetail() {
        _uiState.update { it.copy(activeFoodDetail = null) }
    }

    fun logMeal(
        mealType: MealType,
        food: FoodItem,
        servingLabel: String,
        quantity: Double,
        gramsPerServing: Double
    ) {
        val dateStr = _uiState.value.selectedDate.toString()
        viewModelScope.launch {
            repo.addMealEntry(dateStr, mealType, food, servingLabel, quantity, gramsPerServing)
            _uiState.update { it.copy(activeFoodDetail = null) }
            val meals = repo.getMealsForDate(dateStr)
            _uiState.update {
                it.copy(
                    meals = meals,
                    dayTotals = sumMeals(meals),
                    calorieHistory7d = repo.getDailyCalorieHistory(7),
                    calorieHistory30d = repo.getDailyCalorieHistory(30),
                    recentFoods = repo.getRecentFoods()
                )
            }
            postMessage("Added ${food.name.take(28)} to ${mealType.shortLabel}")
        }
    }

    fun deleteMeal(id: Long) {
        val dateStr = _uiState.value.selectedDate.toString()
        viewModelScope.launch {
            repo.deleteMealEntry(id)
            val meals = repo.getMealsForDate(dateStr)
            _uiState.update {
                it.copy(
                    meals = meals,
                    dayTotals = sumMeals(meals),
                    calorieHistory7d = repo.getDailyCalorieHistory(7),
                    calorieHistory30d = repo.getDailyCalorieHistory(30)
                )
            }
        }
    }

    // --- Custom Food ---
    fun createCustomFood(
        name: String,
        category: String,
        servingLabel: String,
        servingGrams: Double,
        kcal: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        fiber: Double,
        sugar: Double,
        sodiumMg: Double,
        calciumMg: Double,
        ironMg: Double,
        vitCMg: Double,
        onCreated: (FoodItem?) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = repo.addCustomFood(
                name, category, servingLabel, servingGrams,
                kcal, protein, carbs, fat, fiber, sugar,
                sodiumMg, calciumMg, ironMg, vitCMg
            )
            val customs = repo.getCustomFoods()
            _uiState.update { it.copy(customFoods = customs) }
            triggerSearch(_uiState.value.searchQuery, _uiState.value.searchFilter)
            postMessage("Saved custom food \"$name\"")
            onCreated(customs.firstOrNull { it.id == -id })
        }
    }

    fun deleteCustomFood(customNegativeId: Long) {
        viewModelScope.launch {
            repo.deleteCustomFood(customNegativeId)
            val customs = repo.getCustomFoods()
            _uiState.update { it.copy(customFoods = customs) }
            triggerSearch(_uiState.value.searchQuery, _uiState.value.searchFilter)
        }
    }

    // --- Weight Logs ---
    fun logWeight(weightKg: Double, note: String, date: LocalDate = LocalDate.now()) {
        viewModelScope.launch {
            repo.upsertWeightLog(date.toString(), weightKg, note)
            refreshAll()
            postMessage("Logged ${"%.1f".format(weightKg)} kg")
        }
    }

    fun deleteWeightLog(date: String) {
        viewModelScope.launch {
            repo.deleteWeightLog(date)
            refreshAll()
        }
    }

    // --- Backup / Reset ---
    suspend fun exportBackupJson(): String = repo.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            try {
                repo.importBackupJson(json)
                refreshAll()
                postMessage("Local backup restored successfully")
            } catch (e: Exception) {
                postMessage("Import failed: ${e.message ?: "invalid file"}")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repo.clearAllUserData()
            refreshAll()
            postMessage("All local data erased")
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun postMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun sumMeals(meals: List<MealEntry>): NutrientTotals {
        var total = NutrientTotals()
        for (m in meals) total += m.nutrients
        return total
    }
}

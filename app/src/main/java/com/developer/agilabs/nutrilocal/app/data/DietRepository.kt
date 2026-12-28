package com.developer.agilabs.nutrilocal.app.data

import android.content.Context
import com.developer.agilabs.nutrilocal.app.model.ActivityEntry
import com.developer.agilabs.nutrilocal.app.model.DailyCaloriePoint
import com.developer.agilabs.nutrilocal.app.model.DailyStepPoint
import com.developer.agilabs.nutrilocal.app.model.DatabaseMeta
import com.developer.agilabs.nutrilocal.app.model.FoodFilter
import com.developer.agilabs.nutrilocal.app.model.FoodItem
import com.developer.agilabs.nutrilocal.app.model.MealEntry
import com.developer.agilabs.nutrilocal.app.model.MealType
import com.developer.agilabs.nutrilocal.app.model.StepLog
import com.developer.agilabs.nutrilocal.app.model.UserProfile
import com.developer.agilabs.nutrilocal.app.model.WeightLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class DietRepository(context: Context) {

    private val foodDb = FoodDatabaseHelper(context.applicationContext)
    private val userDb = UserDatabaseHelper(context.applicationContext)

    suspend fun getDatabaseMeta(): DatabaseMeta = withContext(Dispatchers.IO) {
        foodDb.getMeta()
    }

    suspend fun getProfile(): UserProfile = withContext(Dispatchers.IO) {
        userDb.getProfile()
    }

    suspend fun saveProfile(profile: UserProfile) = withContext(Dispatchers.IO) {
        userDb.saveProfile(profile)
    }

    suspend fun searchFoods(query: String, filter: FoodFilter): List<FoodItem> =
        withContext(Dispatchers.IO) {
            when (filter) {
                FoodFilter.CUSTOM -> userDb.getCustomFoods(query)
                FoodFilter.ALL -> {
                    val custom = userDb.getCustomFoods(query)
                    val bundled = foodDb.searchFoods(query, FoodFilter.ALL)
                    custom + bundled
                }
                else -> foodDb.searchFoods(query, filter)
            }
        }

    suspend fun getFoodDetails(item: FoodItem): FoodItem = withContext(Dispatchers.IO) {
        if (item.isCustom) {
            item
        } else {
            foodDb.getFoodWithPortions(item.id) ?: item
        }
    }

    suspend fun getRecentFoods(limit: Int = 8): List<FoodItem> = withContext(Dispatchers.IO) {
        val codes = userDb.getRecentFoodCodes(limit)
        if (codes.isEmpty()) return@withContext emptyList()
        val items = foodDb.getFoodsByCodes(codes).associateBy { it.code }
        codes.mapNotNull { items[it] }
    }

    suspend fun getMealsForDate(date: String): List<MealEntry> = withContext(Dispatchers.IO) {
        userDb.getMealsForDate(date)
    }

    suspend fun addMealEntry(
        date: String,
        mealType: MealType,
        food: FoodItem,
        servingLabel: String,
        quantity: Double,
        gramsPerServing: Double
    ): Long = withContext(Dispatchers.IO) {
        userDb.addMealEntry(date, mealType, food, servingLabel, quantity, gramsPerServing)
    }

    suspend fun deleteMealEntry(id: Long) = withContext(Dispatchers.IO) {
        userDb.deleteMealEntry(id)
    }

    suspend fun getWaterMl(date: String): Int = withContext(Dispatchers.IO) {
        userDb.getWaterMl(date)
    }

    suspend fun setWaterMl(date: String, totalMl: Int) = withContext(Dispatchers.IO) {
        userDb.setWaterMl(date, totalMl)
    }

    // --- Steps & Activities ---
    suspend fun getStepLog(date: String): StepLog = withContext(Dispatchers.IO) {
        userDb.getStepLog(date)
    }

    suspend fun recordSensorSteps(date: String, totalSinceBoot: Long): Int =
        withContext(Dispatchers.IO) {
            userDb.recordSensorSteps(date, totalSinceBoot)
        }

    suspend fun adjustManualSteps(date: String, deltaSteps: Int): Int =
        withContext(Dispatchers.IO) {
            userDb.adjustManualSteps(date, deltaSteps)
        }

    suspend fun getDailyStepHistory(days: Int, weightKg: Double): List<DailyStepPoint> =
        withContext(Dispatchers.IO) {
            userDb.getDailyStepHistory(days, weightKg)
        }

    suspend fun getActivitiesForDate(date: String): List<ActivityEntry> =
        withContext(Dispatchers.IO) {
            userDb.getActivitiesForDate(date)
        }

    suspend fun addActivityEntry(
        date: String,
        name: String,
        durationMin: Int,
        met: Double,
        burnedKcal: Double
    ): Long = withContext(Dispatchers.IO) {
        userDb.addActivityEntry(date, name, durationMin, met, burnedKcal)
    }

    suspend fun deleteActivityEntry(id: Long) = withContext(Dispatchers.IO) {
        userDb.deleteActivityEntry(id)
    }

    suspend fun getWeightLogs(): List<WeightLog> = withContext(Dispatchers.IO) {
        userDb.getWeightLogs()
    }

    suspend fun upsertWeightLog(date: String, weightKg: Double, note: String = "") =
        withContext(Dispatchers.IO) {
            userDb.upsertWeightLog(date, weightKg, note)
        }

    suspend fun deleteWeightLog(date: String) = withContext(Dispatchers.IO) {
        userDb.deleteWeightLog(date)
    }

    suspend fun getDailyCalorieHistory(days: Int): List<DailyCaloriePoint> =
        withContext(Dispatchers.IO) {
            userDb.getDailyCalorieHistory(days)
        }

    suspend fun getCustomFoods(): List<FoodItem> = withContext(Dispatchers.IO) {
        userDb.getCustomFoods("")
    }

    suspend fun addCustomFood(
        name: String,
        category: String,
        servingLabel: String,
        servingGrams: Double,
        kcalPerServing: Double,
        proteinPerServing: Double,
        carbsPerServing: Double,
        fatPerServing: Double,
        fiberPerServing: Double,
        sugarPerServing: Double,
        sodiumMgPerServing: Double,
        calciumMgPerServing: Double,
        ironMgPerServing: Double,
        vitCMgPerServing: Double
    ): Long = withContext(Dispatchers.IO) {
        userDb.addCustomFood(
            name = name,
            category = category,
            servingLabel = servingLabel,
            servingGrams = servingGrams,
            kcalPerServing = kcalPerServing,
            proteinPerServing = proteinPerServing,
            carbsPerServing = carbsPerServing,
            fatPerServing = fatPerServing,
            fiberPerServing = fiberPerServing,
            sugarPerServing = sugarPerServing,
            sodiumMgPerServing = sodiumMgPerServing,
            calciumMgPerServing = calciumMgPerServing,
            ironMgPerServing = ironMgPerServing,
            vitCMgPerServing = vitCMgPerServing
        )
    }

    suspend fun deleteCustomFood(customNegativeId: Long) = withContext(Dispatchers.IO) {
        userDb.deleteCustomFood(-customNegativeId)
    }

    suspend fun exportBackupJson(): String = withContext(Dispatchers.IO) {
        userDb.exportToJson()
    }

    suspend fun importBackupJson(json: String) = withContext(Dispatchers.IO) {
        userDb.importFromJson(json)
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        userDb.clearAllUserData()
    }
}

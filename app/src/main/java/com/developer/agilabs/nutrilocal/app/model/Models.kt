package com.developer.agilabs.nutrilocal.app.model

enum class Gender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other");

    companion object {
        fun from(value: String?): Gender = entries.firstOrNull { it.name == value } ?: OTHER
    }
}

enum class ActivityLevel(val label: String, val subtitle: String, val multiplier: Double) {
    SEDENTARY("Sedentary", "Desk job, little or no exercise", 1.2),
    LIGHT("Lightly Active", "Light exercise 1–3 days/week", 1.375),
    MODERATE("Moderately Active", "Exercise 3–5 days/week", 1.55),
    ACTIVE("Very Active", "Hard exercise 6–7 days/week", 1.725),
    EXTRA("Extra Active", "Physical job or athlete training", 1.9);

    companion object {
        fun from(value: String?): ActivityLevel =
            entries.firstOrNull { it.name == value } ?: SEDENTARY
    }
}

enum class MealType(val label: String, val shortLabel: String, val recommendedShare: Double) {
    BREAKFAST("Breakfast", "Breakfast", 0.25),
    LUNCH("Lunch", "Lunch", 0.32),
    SNACK("Evening Snack", "Snack", 0.13),
    DINNER("Dinner", "Dinner", 0.30);

    companion object {
        fun from(value: String?): MealType = entries.firstOrNull { it.name == value } ?: BREAKFAST
    }
}

enum class FoodFilter(val label: String) {
    ALL("All"),
    INDIAN("Indian"),
    RECIPES("Indian Dishes"),
    GLOBAL("Global"),
    CUSTOM("My Foods")
}

data class UserProfile(
    val name: String = "",
    val age: Int = 28,
    val gender: Gender = Gender.MALE,
    val heightCm: Double = 172.0,
    val startWeightKg: Double = 80.0,
    val currentWeightKg: Double = 80.0,
    val targetWeightKg: Double = 70.0,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val weeklyGoalKg: Double = 0.5, // Positive = desired kg/week change (always healthy direction)
    val dailyStepGoal: Int = 8000,
    val includeBurnInBudget: Boolean = true,
    val onboardingDone: Boolean = false
)

data class HealthyGoalPlan(
    val bmi: Double,
    val bmiCategory: String,
    val bmiCategoryIndian: String,
    val healthyMinWeightKg: Double,
    val healthyMaxWeightKg: Double,
    val bmrKcal: Double,
    val tdeeKcal: Double,
    val rawTargetKcal: Double,
    val targetKcal: Double,
    val minSafeFloorKcal: Double,
    val isLossGoal: Boolean,
    val isGainGoal: Boolean,
    val effectiveWeeklyRateKg: Double,
    val clampedForSafety: Boolean,
    val safetyNote: String?,
    val proteinGoalG: Int,
    val carbsGoalG: Int,
    val fatGoalG: Int,
    val fiberGoalG: Int,
    val waterGoalMl: Int,
    val estimatedDaysToGoal: Int?
)

data class FoodPortion(
    val label: String,
    val grams: Double
)

data class NutrientTotals(
    val kcal: Double = 0.0,
    val proteinG: Double = 0.0,
    val carbsG: Double = 0.0,
    val fatG: Double = 0.0,
    val fiberG: Double = 0.0,
    val sugarG: Double = 0.0,
    val satFatG: Double = 0.0,
    val mufaG: Double = 0.0,
    val pufaG: Double = 0.0,
    val cholesterolMg: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val copperMg: Double = 0.0,
    val manganeseMg: Double = 0.0,
    val seleniumUg: Double = 0.0,
    val vitAUg: Double = 0.0,
    val vitCMg: Double = 0.0,
    val vitDUg: Double = 0.0,
    val vitEMg: Double = 0.0,
    val vitKUg: Double = 0.0,
    val vitB1Mg: Double = 0.0,
    val vitB2Mg: Double = 0.0,
    val vitB3Mg: Double = 0.0,
    val vitB5Mg: Double = 0.0,
    val vitB6Mg: Double = 0.0,
    val folateUg: Double = 0.0,
    val vitB12Ug: Double = 0.0
) {
    operator fun plus(other: NutrientTotals): NutrientTotals = NutrientTotals(
        kcal = kcal + other.kcal,
        proteinG = proteinG + other.proteinG,
        carbsG = carbsG + other.carbsG,
        fatG = fatG + other.fatG,
        fiberG = fiberG + other.fiberG,
        sugarG = sugarG + other.sugarG,
        satFatG = satFatG + other.satFatG,
        mufaG = mufaG + other.mufaG,
        pufaG = pufaG + other.pufaG,
        cholesterolMg = cholesterolMg + other.cholesterolMg,
        sodiumMg = sodiumMg + other.sodiumMg,
        potassiumMg = potassiumMg + other.potassiumMg,
        calciumMg = calciumMg + other.calciumMg,
        ironMg = ironMg + other.ironMg,
        magnesiumMg = magnesiumMg + other.magnesiumMg,
        phosphorusMg = phosphorusMg + other.phosphorusMg,
        zincMg = zincMg + other.zincMg,
        copperMg = copperMg + other.copperMg,
        manganeseMg = manganeseMg + other.manganeseMg,
        seleniumUg = seleniumUg + other.seleniumUg,
        vitAUg = vitAUg + other.vitAUg,
        vitCMg = vitCMg + other.vitCMg,
        vitDUg = vitDUg + other.vitDUg,
        vitEMg = vitEMg + other.vitEMg,
        vitKUg = vitKUg + other.vitKUg,
        vitB1Mg = vitB1Mg + other.vitB1Mg,
        vitB2Mg = vitB2Mg + other.vitB2Mg,
        vitB3Mg = vitB3Mg + other.vitB3Mg,
        vitB5Mg = vitB5Mg + other.vitB5Mg,
        vitB6Mg = vitB6Mg + other.vitB6Mg,
        folateUg = folateUg + other.folateUg,
        vitB12Ug = vitB12Ug + other.vitB12Ug
    )

    fun scale(factor: Double): NutrientTotals = NutrientTotals(
        kcal = kcal * factor,
        proteinG = proteinG * factor,
        carbsG = carbsG * factor,
        fatG = fatG * factor,
        fiberG = fiberG * factor,
        sugarG = sugarG * factor,
        satFatG = satFatG * factor,
        mufaG = mufaG * factor,
        pufaG = pufaG * factor,
        cholesterolMg = cholesterolMg * factor,
        sodiumMg = sodiumMg * factor,
        potassiumMg = potassiumMg * factor,
        calciumMg = calciumMg * factor,
        ironMg = ironMg * factor,
        magnesiumMg = magnesiumMg * factor,
        phosphorusMg = phosphorusMg * factor,
        zincMg = zincMg * factor,
        copperMg = copperMg * factor,
        manganeseMg = manganeseMg * factor,
        seleniumUg = seleniumUg * factor,
        vitAUg = vitAUg * factor,
        vitCMg = vitCMg * factor,
        vitDUg = vitDUg * factor,
        vitEMg = vitEMg * factor,
        vitKUg = vitKUg * factor,
        vitB1Mg = vitB1Mg * factor,
        vitB2Mg = vitB2Mg * factor,
        vitB3Mg = vitB3Mg * factor,
        vitB5Mg = vitB5Mg * factor,
        vitB6Mg = vitB6Mg * factor,
        folateUg = folateUg * factor,
        vitB12Ug = vitB12Ug * factor
    )
}

data class FoodItem(
    val id: Long,
    val code: String,
    val name: String,
    val category: String,
    val cuisine: String,
    val source: String,
    val isRecipe: Boolean,
    val isCustom: Boolean,
    val per100g: NutrientTotals,
    val defaultServingLabel: String,
    val defaultServingGrams: Double,
    val portions: List<FoodPortion> = emptyList()
)

data class MealEntry(
    val id: Long,
    val date: String, // yyyy-MM-dd
    val mealType: MealType,
    val foodCode: String,
    val foodName: String,
    val cuisine: String,
    val servingLabel: String,
    val quantity: Double,
    val totalGrams: Double,
    val nutrients: NutrientTotals,
    val loggedAtMillis: Long
)

data class WeightLog(
    val date: String, // yyyy-MM-dd
    val weightKg: Double,
    val note: String = ""
)

data class DailyCaloriePoint(
    val date: String,
    val kcal: Double
)

data class DailyStepPoint(
    val date: String,
    val steps: Int,
    val burnedKcal: Double
)

data class ActivityPreset(
    val id: String,
    val label: String,
    val met: Double
)

data class ActivityEntry(
    val id: Long,
    val date: String, // yyyy-MM-dd
    val name: String,
    val durationMin: Int,
    val met: Double,
    val burnedKcal: Double,
    val loggedAtMillis: Long
)

data class StepLog(
    val date: String,
    val steps: Int,
    val sensorBaseline: Long?,
    val sensorLast: Long?,
    val manualOffset: Int
)

enum class NutrientGroup(val label: String) {
    FATS_SUGAR("Fats, Sugar & Sodium"),
    MINERALS("Essential Minerals"),
    VITAMINS("Essential Vitamins")
}

data class NutrientTarget(
    val key: String,
    val label: String,
    val unit: String,
    val value: Double,
    val target: Double,
    val isUpperLimit: Boolean,
    val group: NutrientGroup
)

data class DatabaseMeta(
    val totalFoods: Int,
    val indbCount: Int,
    val usdaFoundationCount: Int,
    val usdaSrLegacyCount: Int,
    val attributionIndb: String,
    val attributionUsda: String
)

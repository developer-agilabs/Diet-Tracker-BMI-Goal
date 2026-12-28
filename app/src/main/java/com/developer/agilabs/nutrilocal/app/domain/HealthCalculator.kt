package com.developer.agilabs.nutrilocal.app.domain

import com.developer.agilabs.nutrilocal.app.model.ActivityPreset
import com.developer.agilabs.nutrilocal.app.model.Gender
import com.developer.agilabs.nutrilocal.app.model.HealthyGoalPlan
import com.developer.agilabs.nutrilocal.app.model.NutrientGroup
import com.developer.agilabs.nutrilocal.app.model.NutrientTarget
import com.developer.agilabs.nutrilocal.app.model.NutrientTotals
import com.developer.agilabs.nutrilocal.app.model.UserProfile
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object HealthCalculator {

    private const val KCAL_PER_KG = 7700.0
    private const val MIN_FLOOR_FEMALE = 1200.0
    private const val MIN_FLOOR_MALE = 1500.0
    private const val MIN_FLOOR_OTHER = 1350.0
    private const val MAX_SAFE_LOSS_KG_WEEK = 1.0

    /** Evidence-based MET values (Compendium of Physical Activities) for common workouts. */
    val activityPresets = listOf(
        ActivityPreset("walk_easy", "Casual Walk", 2.8),
        ActivityPreset("walk_brisk", "Brisk Walk", 4.3),
        ActivityPreset("jog", "Jogging / Running", 8.0),
        ActivityPreset("cycling", "Cycling (Moderate)", 6.8),
        ActivityPreset("strength", "Gym / Strength Training", 5.0),
        ActivityPreset("yoga", "Yoga / Stretching", 3.0),
        ActivityPreset("hiit", "HIIT / Cardio", 9.0),
        ActivityPreset("swimming", "Swimming", 7.0),
        ActivityPreset("badminton", "Badminton", 5.5),
        ActivityPreset("cricket", "Cricket / Football", 6.0),
        ActivityPreset("dance", "Dancing / Aerobics", 5.5),
        ActivityPreset("stairs", "Stair Climbing", 8.0),
        ActivityPreset("housework", "Active Housework", 3.3)
    )

    /** Net active kcal burned from walking steps (scaled by body weight). */
    fun estimateStepCalories(steps: Int, weightKg: Double): Double {
        if (steps <= 0) return 0.0
        // ~0.5 net kcal per kg per 1,000 steps (conservative to avoid inflating budget)
        return steps * weightKg.coerceAtLeast(30.0) * 0.0005
    }

    /** Estimated distance walked in kilometers from height-derived stride length. */
    fun estimateStepDistanceKm(steps: Int, heightCm: Double): Double {
        if (steps <= 0) return 0.0
        val strideM = (heightCm.coerceIn(120.0, 220.0) * 0.415) / 100.0
        return (steps * strideM) / 1000.0
    }

    /** Calories burned for a timed workout using the standard MET formula. */
    fun estimateActivityCalories(met: Double, weightKg: Double, durationMin: Int): Double {
        if (durationMin <= 0 || met <= 0.0) return 0.0
        return met * weightKg.coerceAtLeast(30.0) * (durationMin / 60.0)
    }

    fun calculatePlan(profile: UserProfile): HealthyGoalPlan {
        val heightM = (profile.heightCm / 100.0).coerceAtLeast(1.0)
        val weight = profile.currentWeightKg.coerceAtLeast(25.0)
        val targetWeight = profile.targetWeightKg.coerceAtLeast(25.0)
        val bmi = weight / (heightM * heightM)

        val bmiCategory = when {
            bmi < 18.5 -> "Underweight"
            bmi < 25.0 -> "Healthy"
            bmi < 30.0 -> "Overweight"
            else -> "Obese"
        }

        // Asian-Indian clinical cutoffs (ICMR / Ministry of Health)
        val bmiCategoryIndian = when {
            bmi < 18.5 -> "Underweight"
            bmi < 23.0 -> "Healthy"
            bmi < 25.0 -> "Overweight"
            else -> "Obese"
        }

        val healthyMin = 18.5 * heightM * heightM
        val healthyMax = 24.9 * heightM * heightM

        val sexConstant = when (profile.gender) {
            Gender.MALE -> 5.0
            Gender.FEMALE -> -161.0
            Gender.OTHER -> -78.0
        }

        // Mifflin-St Jeor Equation
        val bmr = (10.0 * weight) + (6.25 * profile.heightCm) - (5.0 * profile.age) + sexConstant
        val tdee = bmr * profile.activityLevel.multiplier

        val diff = weight - targetWeight // > 0 means weight loss
        val isLoss = diff > 0.3
        val isGain = diff < -0.3

        val minFloor = when (profile.gender) {
            Gender.MALE -> MIN_FLOOR_MALE
            Gender.FEMALE -> MIN_FLOOR_FEMALE
            Gender.OTHER -> MIN_FLOOR_OTHER
        }

        val desiredRate = profile.weeklyGoalKg.coerceIn(0.1, 1.5)
        var clamped = false
        var safetyNote: String? = null

        val rawTarget = when {
            isLoss -> tdee - (desiredRate * KCAL_PER_KG / 7.0)
            isGain -> tdee + (min(desiredRate, 0.75) * KCAL_PER_KG / 7.0)
            else -> tdee
        }

        var targetKcal = rawTarget
        if (isLoss && desiredRate > MAX_SAFE_LOSS_KG_WEEK) {
            targetKcal = tdee - (MAX_SAFE_LOSS_KG_WEEK * KCAL_PER_KG / 7.0)
            clamped = true
            safetyNote = "Capped at 1.0 kg/week for healthy, sustainable weight loss and muscle preservation."
        }
        if (isLoss && targetKcal < minFloor) {
            targetKcal = minFloor
            clamped = true
            safetyNote = "Adjusted up to ${minFloor.roundToInt()} kcal/day — the minimum safe daily intake to prevent nutrient deficiency."
        } else if (isLoss && desiredRate > 0.75 && safetyNote == null) {
            safetyNote = "Aggressive pace selected. Aiming for 0.5 kg/week helps sustain energy and lean muscle."
        }

        val finalKcal = (targetKcal / 10.0).roundToInt() * 10.0

        // Effective weekly rate after safety adjustments
        val dailyDelta = tdee - finalKcal
        val effectiveRate = if (isLoss || isGain) {
            abs(dailyDelta * 7.0 / KCAL_PER_KG)
        } else {
            0.0
        }

        val daysToGoal = if ((isLoss && dailyDelta > 50) || (isGain && dailyDelta < -50)) {
            ((abs(diff) / effectiveRate.coerceAtLeast(0.05)) * 7.0).roundToInt()
        } else {
            null
        }

        // Balanced healthy macros (preserve lean mass during deficit)
        val proteinByWeight = (if (isLoss) targetWeight else weight) * 1.4
        val proteinByPct = (finalKcal * 0.25) / 4.0
        val proteinG = max(proteinByWeight, proteinByPct).coerceAtMost(finalKcal * 0.35 / 4.0).roundToInt()
        val fatG = ((finalKcal * 0.26) / 9.0).roundToInt()
        val remainingKcal = max(finalKcal - (proteinG * 4.0) - (fatG * 9.0), 0.0)
        val carbsG = (remainingKcal / 4.0).roundToInt()
        val fiberG = max(25, ((finalKcal / 1000.0) * 14.0).roundToInt())
        val waterMl = ((weight * 35.0) / 100.0).roundToInt() * 100

        return HealthyGoalPlan(
            bmi = bmi,
            bmiCategory = bmiCategory,
            bmiCategoryIndian = bmiCategoryIndian,
            healthyMinWeightKg = healthyMin,
            healthyMaxWeightKg = healthyMax,
            bmrKcal = bmr,
            tdeeKcal = tdee,
            rawTargetKcal = rawTarget,
            targetKcal = finalKcal,
            minSafeFloorKcal = minFloor,
            isLossGoal = isLoss,
            isGainGoal = isGain,
            effectiveWeeklyRateKg = effectiveRate,
            clampedForSafety = clamped,
            safetyNote = safetyNote,
            proteinGoalG = proteinG,
            carbsGoalG = carbsG,
            fatGoalG = fatG,
            fiberGoalG = fiberG,
            waterGoalMl = waterMl.coerceIn(1800, 4200),
            estimatedDaysToGoal = daysToGoal
        )
    }

    fun buildNutrientTargets(
        totals: NutrientTotals,
        gender: Gender,
        targetKcal: Double
    ): List<NutrientTarget> {
        val isMale = gender == Gender.MALE
        val satFatLimit = (targetKcal * 0.10) / 9.0
        val sugarLimit = (targetKcal * 0.10) / 4.0

        return listOf(
            // Fats, Sugar & Sodium
            NutrientTarget("fiber", "Dietary Fiber", "g", totals.fiberG, max(25.0, targetKcal / 1000.0 * 14.0), false, NutrientGroup.FATS_SUGAR),
            NutrientTarget("sugar", "Total / Free Sugar", "g", totals.sugarG, sugarLimit, true, NutrientGroup.FATS_SUGAR),
            NutrientTarget("sat_fat", "Saturated Fat", "g", totals.satFatG, satFatLimit, true, NutrientGroup.FATS_SUGAR),
            NutrientTarget("cholesterol", "Cholesterol", "mg", totals.cholesterolMg, 300.0, true, NutrientGroup.FATS_SUGAR),
            NutrientTarget("sodium", "Sodium", "mg", totals.sodiumMg, 2300.0, true, NutrientGroup.FATS_SUGAR),

            // Minerals
            NutrientTarget("calcium", "Calcium", "mg", totals.calciumMg, 1000.0, false, NutrientGroup.MINERALS),
            NutrientTarget("iron", "Iron", "mg", totals.ironMg, if (isMale) 8.0 else 18.0, false, NutrientGroup.MINERALS),
            NutrientTarget("potassium", "Potassium", "mg", totals.potassiumMg, if (isMale) 3400.0 else 2600.0, false, NutrientGroup.MINERALS),
            NutrientTarget("magnesium", "Magnesium", "mg", totals.magnesiumMg, if (isMale) 420.0 else 320.0, false, NutrientGroup.MINERALS),
            NutrientTarget("phosphorus", "Phosphorus", "mg", totals.phosphorusMg, 700.0, false, NutrientGroup.MINERALS),
            NutrientTarget("zinc", "Zinc", "mg", totals.zincMg, if (isMale) 11.0 else 8.0, false, NutrientGroup.MINERALS),
            NutrientTarget("copper", "Copper", "mg", totals.copperMg, 0.9, false, NutrientGroup.MINERALS),
            NutrientTarget("manganese", "Manganese", "mg", totals.manganeseMg, if (isMale) 2.3 else 1.8, false, NutrientGroup.MINERALS),
            NutrientTarget("selenium", "Selenium", "µg", totals.seleniumUg, 55.0, false, NutrientGroup.MINERALS),

            // Vitamins
            NutrientTarget("vit_a", "Vitamin A", "µg", totals.vitAUg, if (isMale) 900.0 else 700.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_c", "Vitamin C", "mg", totals.vitCMg, if (isMale) 90.0 else 75.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_d", "Vitamin D", "µg", totals.vitDUg, 15.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_e", "Vitamin E", "mg", totals.vitEMg, 15.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_k", "Vitamin K", "µg", totals.vitKUg, if (isMale) 120.0 else 90.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_b1", "Thiamin (B1)", "mg", totals.vitB1Mg, if (isMale) 1.2 else 1.1, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_b2", "Riboflavin (B2)", "mg", totals.vitB2Mg, if (isMale) 1.3 else 1.1, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_b3", "Niacin (B3)", "mg", totals.vitB3Mg, if (isMale) 16.0 else 14.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_b5", "Pantothenic Acid (B5)", "mg", totals.vitB5Mg, 5.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_b6", "Vitamin B6", "mg", totals.vitB6Mg, 1.3, false, NutrientGroup.VITAMINS),
            NutrientTarget("folate", "Folate (B9)", "µg", totals.folateUg, 400.0, false, NutrientGroup.VITAMINS),
            NutrientTarget("vit_b12", "Vitamin B12", "µg", totals.vitB12Ug, 2.4, false, NutrientGroup.VITAMINS),
        )
    }

    fun formatDuration(days: Int): String {
        if (days <= 0) return "Goal reached"
        val months = days / 30
        val remWeeks = (days % 30) / 7
        return when {
            days < 14 -> "$days days"
            days < 60 -> "${(days / 7.0).roundToInt()} weeks"
            remWeeks == 0 -> "$months mo"
            else -> "$months mo $remWeeks wk"
        }
    }
}

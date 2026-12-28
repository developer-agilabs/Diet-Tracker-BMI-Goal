package com.developer.agilabs.nutrilocal.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.developer.agilabs.nutrilocal.app.model.ActivityEntry
import com.developer.agilabs.nutrilocal.app.model.ActivityLevel
import com.developer.agilabs.nutrilocal.app.model.DailyCaloriePoint
import com.developer.agilabs.nutrilocal.app.model.DailyStepPoint
import com.developer.agilabs.nutrilocal.app.model.FoodItem
import com.developer.agilabs.nutrilocal.app.model.FoodPortion
import com.developer.agilabs.nutrilocal.app.model.Gender
import com.developer.agilabs.nutrilocal.app.model.MealEntry
import com.developer.agilabs.nutrilocal.app.model.MealType
import com.developer.agilabs.nutrilocal.app.model.NutrientTotals
import com.developer.agilabs.nutrilocal.app.model.StepLog
import com.developer.agilabs.nutrilocal.app.model.UserProfile
import com.developer.agilabs.nutrilocal.app.model.WeightLog
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * 100% local SQLite storage for all personal data:
 * profile, meal logs (with full nutrient snapshots), water logs, weight history,
 * step logs, physical activity logs, and custom foods.
 */
class UserDatabaseHelper(context: Context) : SQLiteOpenHelper(context, "user_data.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE user_profile (
                id INTEGER PRIMARY KEY CHECK (id = 1),
                name TEXT NOT NULL,
                age INTEGER NOT NULL,
                gender TEXT NOT NULL,
                height_cm REAL NOT NULL,
                start_weight_kg REAL NOT NULL,
                current_weight_kg REAL NOT NULL,
                target_weight_kg REAL NOT NULL,
                activity_level TEXT NOT NULL,
                weekly_goal_kg REAL NOT NULL,
                daily_step_goal INTEGER NOT NULL DEFAULT 8000,
                include_burn_in_budget INTEGER NOT NULL DEFAULT 1,
                onboarding_done INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE meal_entries (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                meal_type TEXT NOT NULL,
                food_code TEXT NOT NULL,
                food_name TEXT NOT NULL,
                cuisine TEXT NOT NULL,
                serving_label TEXT NOT NULL,
                quantity REAL NOT NULL,
                total_grams REAL NOT NULL,
                kcal REAL NOT NULL,
                protein_g REAL NOT NULL,
                carbs_g REAL NOT NULL,
                fat_g REAL NOT NULL,
                fiber_g REAL NOT NULL DEFAULT 0,
                sugar_g REAL NOT NULL DEFAULT 0,
                sat_fat_g REAL NOT NULL DEFAULT 0,
                mufa_g REAL NOT NULL DEFAULT 0,
                pufa_g REAL NOT NULL DEFAULT 0,
                cholesterol_mg REAL NOT NULL DEFAULT 0,
                sodium_mg REAL NOT NULL DEFAULT 0,
                potassium_mg REAL NOT NULL DEFAULT 0,
                calcium_mg REAL NOT NULL DEFAULT 0,
                iron_mg REAL NOT NULL DEFAULT 0,
                magnesium_mg REAL NOT NULL DEFAULT 0,
                phosphorus_mg REAL NOT NULL DEFAULT 0,
                zinc_mg REAL NOT NULL DEFAULT 0,
                copper_mg REAL NOT NULL DEFAULT 0,
                manganese_mg REAL NOT NULL DEFAULT 0,
                selenium_ug REAL NOT NULL DEFAULT 0,
                vit_a_ug REAL NOT NULL DEFAULT 0,
                vit_c_mg REAL NOT NULL DEFAULT 0,
                vit_d_ug REAL NOT NULL DEFAULT 0,
                vit_e_mg REAL NOT NULL DEFAULT 0,
                vit_k_ug REAL NOT NULL DEFAULT 0,
                vit_b1_mg REAL NOT NULL DEFAULT 0,
                vit_b2_mg REAL NOT NULL DEFAULT 0,
                vit_b3_mg REAL NOT NULL DEFAULT 0,
                vit_b5_mg REAL NOT NULL DEFAULT 0,
                vit_b6_mg REAL NOT NULL DEFAULT 0,
                folate_ug REAL NOT NULL DEFAULT 0,
                vit_b12_ug REAL NOT NULL DEFAULT 0,
                logged_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_meals_date ON meal_entries(date)")

        db.execSQL(
            """
            CREATE TABLE water_logs (
                date TEXT PRIMARY KEY,
                total_ml INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE weight_logs (
                date TEXT PRIMARY KEY,
                weight_kg REAL NOT NULL,
                note TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE custom_foods (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                code TEXT UNIQUE NOT NULL,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                serving_label TEXT NOT NULL,
                serving_grams REAL NOT NULL,
                kcal_100g REAL NOT NULL,
                protein_100g REAL NOT NULL,
                carbs_100g REAL NOT NULL,
                fat_100g REAL NOT NULL,
                fiber_100g REAL NOT NULL DEFAULT 0,
                sugar_100g REAL NOT NULL DEFAULT 0,
                sodium_100g REAL NOT NULL DEFAULT 0,
                calcium_100g REAL NOT NULL DEFAULT 0,
                iron_100g REAL NOT NULL DEFAULT 0,
                vit_c_100g REAL NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        createActivityAndStepTables(db)
    }

    private fun createActivityAndStepTables(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS step_logs (
                date TEXT PRIMARY KEY,
                sensor_steps INTEGER NOT NULL DEFAULT 0,
                sensor_baseline INTEGER,
                sensor_last INTEGER,
                manual_offset INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS activity_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                date TEXT NOT NULL,
                name TEXT NOT NULL,
                duration_min INTEGER NOT NULL,
                met REAL NOT NULL,
                burned_kcal REAL NOT NULL,
                logged_at_millis INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_activity_date ON activity_logs(date)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            runCatching {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN daily_step_goal INTEGER NOT NULL DEFAULT 8000")
            }
            runCatching {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN include_burn_in_budget INTEGER NOT NULL DEFAULT 1")
            }
            createActivityAndStepTables(db)
        }
    }

    // --- Profile ---
    fun getProfile(): UserProfile {
        readableDatabase.rawQuery("SELECT * FROM user_profile WHERE id = 1", null).use { c ->
            if (!c.moveToFirst()) return UserProfile()
            val stepGoalIdx = c.getColumnIndex("daily_step_goal")
            val budgetIdx = c.getColumnIndex("include_burn_in_budget")
            return UserProfile(
                name = c.getString(c.getColumnIndexOrThrow("name")),
                age = c.getInt(c.getColumnIndexOrThrow("age")),
                gender = Gender.from(c.getString(c.getColumnIndexOrThrow("gender"))),
                heightCm = c.getDouble(c.getColumnIndexOrThrow("height_cm")),
                startWeightKg = c.getDouble(c.getColumnIndexOrThrow("start_weight_kg")),
                currentWeightKg = c.getDouble(c.getColumnIndexOrThrow("current_weight_kg")),
                targetWeightKg = c.getDouble(c.getColumnIndexOrThrow("target_weight_kg")),
                activityLevel = ActivityLevel.from(c.getString(c.getColumnIndexOrThrow("activity_level"))),
                weeklyGoalKg = c.getDouble(c.getColumnIndexOrThrow("weekly_goal_kg")),
                dailyStepGoal = if (stepGoalIdx >= 0 && !c.isNull(stepGoalIdx)) c.getInt(stepGoalIdx) else 8000,
                includeBurnInBudget = if (budgetIdx >= 0 && !c.isNull(budgetIdx)) c.getInt(budgetIdx) == 1 else true,
                onboardingDone = c.getInt(c.getColumnIndexOrThrow("onboarding_done")) == 1
            )
        }
    }

    fun saveProfile(profile: UserProfile) {
        val cv = ContentValues().apply {
            put("id", 1)
            put("name", profile.name.trim())
            put("age", profile.age)
            put("gender", profile.gender.name)
            put("height_cm", profile.heightCm)
            put("start_weight_kg", profile.startWeightKg)
            put("current_weight_kg", profile.currentWeightKg)
            put("target_weight_kg", profile.targetWeightKg)
            put("activity_level", profile.activityLevel.name)
            put("weekly_goal_kg", profile.weeklyGoalKg)
            put("daily_step_goal", profile.dailyStepGoal.coerceIn(1000, 50000))
            put("include_burn_in_budget", if (profile.includeBurnInBudget) 1 else 0)
            put("onboarding_done", if (profile.onboardingDone) 1 else 0)
        }
        writableDatabase.insertWithOnConflict("user_profile", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // --- Meal Entries ---
    fun addMealEntry(
        date: String,
        mealType: MealType,
        food: FoodItem,
        servingLabel: String,
        quantity: Double,
        gramsPerServing: Double
    ): Long {
        val totalGrams = gramsPerServing * quantity
        val n = food.per100g.scale(totalGrams / 100.0)
        val cv = ContentValues().apply {
            put("date", date)
            put("meal_type", mealType.name)
            put("food_code", food.code)
            put("food_name", food.name)
            put("cuisine", food.cuisine)
            put("serving_label", servingLabel)
            put("quantity", quantity)
            put("total_grams", totalGrams)
            putNutrients(this, n)
            put("logged_at_millis", System.currentTimeMillis())
        }
        return writableDatabase.insert("meal_entries", null, cv)
    }

    fun deleteMealEntry(id: Long) {
        writableDatabase.delete("meal_entries", "id = ?", arrayOf(id.toString()))
    }

    fun getMealsForDate(date: String): List<MealEntry> {
        val list = mutableListOf<MealEntry>()
        readableDatabase.rawQuery(
            "SELECT * FROM meal_entries WHERE date = ? ORDER BY logged_at_millis ASC",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) {
                list.add(readMealRow(c))
            }
        }
        return list
    }

    fun getRecentFoodCodes(limit: Int = 12): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery(
            """
            SELECT food_code, MAX(logged_at_millis) AS last_ts
            FROM meal_entries
            WHERE food_code NOT LIKE 'CUSTOM_%'
            GROUP BY food_code
            ORDER BY last_ts DESC
            LIMIT ?
            """.trimIndent(),
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) {
                list.add(c.getString(0))
            }
        }
        return list
    }

    fun getDailyCalorieHistory(days: Int): List<DailyCaloriePoint> {
        val end = LocalDate.now()
        val start = end.minusDays((days - 1).toLong())
        val map = mutableMapOf<String, Double>()
        readableDatabase.rawQuery(
            "SELECT date, SUM(kcal) FROM meal_entries WHERE date >= ? AND date <= ? GROUP BY date",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getDouble(1)
            }
        }
        return (0 until days).map { offset ->
            val d = start.plusDays(offset.toLong()).toString()
            DailyCaloriePoint(d, map[d] ?: 0.0)
        }
    }

    // --- Water ---
    fun getWaterMl(date: String): Int {
        readableDatabase.rawQuery("SELECT total_ml FROM water_logs WHERE date = ?", arrayOf(date)).use { c ->
            return if (c.moveToFirst()) c.getInt(0) else 0
        }
    }

    fun setWaterMl(date: String, totalMl: Int) {
        val cv = ContentValues().apply {
            put("date", date)
            put("total_ml", totalMl.coerceAtLeast(0))
        }
        writableDatabase.insertWithOnConflict("water_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    // --- Steps (reboot-safe hardware counter + manual offset) ---
    fun getStepLog(date: String): StepLog {
        readableDatabase.rawQuery(
            "SELECT date, sensor_steps, sensor_baseline, sensor_last, manual_offset FROM step_logs WHERE date = ?",
            arrayOf(date)
        ).use { c ->
            if (!c.moveToFirst()) return StepLog(date, 0, null, null, 0)
            val sensorSteps = c.getInt(1)
            val baseline = if (c.isNull(2)) null else c.getLong(2)
            val last = if (c.isNull(3)) null else c.getLong(3)
            val manual = c.getInt(4)
            return StepLog(date, (sensorSteps + manual).coerceAtLeast(0), baseline, last, manual)
        }
    }

    /**
     * Records a raw cumulative reading from Android's hardware Sensor.TYPE_STEP_COUNTER.
     * Handles both first-ever reading of the day and mid-day device reboots without losing steps.
     */
    fun recordSensorSteps(date: String, currentTotalSinceBoot: Long): Int {
        val db = writableDatabase
        var sensorSteps = 0
        var baseline: Long? = null
        var last: Long? = null
        var manualOffset = 0

        db.rawQuery(
            "SELECT sensor_steps, sensor_baseline, sensor_last, manual_offset FROM step_logs WHERE date = ?",
            arrayOf(date)
        ).use { c ->
            if (c.moveToFirst()) {
                sensorSteps = c.getInt(0)
                baseline = if (c.isNull(1)) null else c.getLong(1)
                last = if (c.isNull(2)) null else c.getLong(2)
                manualOffset = c.getInt(3)
            }
        }

        if (baseline == null || last == null) {
            // If we have a previous day's last sensor value <= currentTotalSinceBoot,
            // count steps taken since we last closed the app? Only safe if same boot session.
            // To avoid overcounting previous days on first install, start today's baseline at current reading.
            baseline = currentTotalSinceBoot
            last = currentTotalSinceBoot
        } else if (currentTotalSinceBoot < last!!) {
            // Phone rebooted since last reading — preserve already counted steps and start from 0.
            sensorSteps = sensorSteps.coerceAtLeast(0)
            baseline = 0L
            last = currentTotalSinceBoot
            sensorSteps += currentTotalSinceBoot.toInt().coerceAtLeast(0)
        } else {
            val delta = (currentTotalSinceBoot - last!!).toInt().coerceAtLeast(0)
            sensorSteps += delta
            last = currentTotalSinceBoot
        }

        val cv = ContentValues().apply {
            put("date", date)
            put("sensor_steps", sensorSteps.coerceAtLeast(0))
            put("sensor_baseline", baseline)
            put("sensor_last", last)
            put("manual_offset", manualOffset)
        }
        db.insertWithOnConflict("step_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return (sensorSteps + manualOffset).coerceAtLeast(0)
    }

    fun adjustManualSteps(date: String, deltaSteps: Int): Int {
        val db = writableDatabase
        var sensorSteps = 0
        var baseline: Long? = null
        var last: Long? = null
        var manualOffset = 0

        db.rawQuery(
            "SELECT sensor_steps, sensor_baseline, sensor_last, manual_offset FROM step_logs WHERE date = ?",
            arrayOf(date)
        ).use { c ->
            if (c.moveToFirst()) {
                sensorSteps = c.getInt(0)
                baseline = if (c.isNull(1)) null else c.getLong(1)
                last = if (c.isNull(2)) null else c.getLong(2)
                manualOffset = c.getInt(3)
            }
        }

        val nextTotal = (sensorSteps + manualOffset + deltaSteps).coerceAtLeast(0)
        val nextManual = nextTotal - sensorSteps

        val cv = ContentValues().apply {
            put("date", date)
            put("sensor_steps", sensorSteps)
            if (baseline != null) put("sensor_baseline", baseline) else putNull("sensor_baseline")
            if (last != null) put("sensor_last", last) else putNull("sensor_last")
            put("manual_offset", nextManual)
        }
        db.insertWithOnConflict("step_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        return nextTotal
    }

    fun getDailyStepHistory(days: Int, weightKg: Double): List<DailyStepPoint> {
        val end = LocalDate.now()
        val start = end.minusDays((days - 1).toLong())
        val stepMap = mutableMapOf<String, Int>()
        readableDatabase.rawQuery(
            "SELECT date, sensor_steps + manual_offset FROM step_logs WHERE date >= ? AND date <= ?",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            while (c.moveToNext()) {
                stepMap[c.getString(0)] = c.getInt(1).coerceAtLeast(0)
            }
        }
        val actMap = mutableMapOf<String, Double>()
        readableDatabase.rawQuery(
            "SELECT date, SUM(burned_kcal) FROM activity_logs WHERE date >= ? AND date <= ? GROUP BY date",
            arrayOf(start.toString(), end.toString())
        ).use { c ->
            while (c.moveToNext()) {
                actMap[c.getString(0)] = c.getDouble(1)
            }
        }
        return (0 until days).map { offset ->
            val d = start.plusDays(offset.toLong()).toString()
            val s = stepMap[d] ?: 0
            val burned = (s * weightKg.coerceAtLeast(30.0) * 0.0005) + (actMap[d] ?: 0.0)
            DailyStepPoint(d, s, burned)
        }
    }

    // --- Activity / Workouts ---
    fun addActivityEntry(
        date: String,
        name: String,
        durationMin: Int,
        met: Double,
        burnedKcal: Double
    ): Long {
        val cv = ContentValues().apply {
            put("date", date)
            put("name", name.trim())
            put("duration_min", durationMin.coerceAtLeast(1))
            put("met", met)
            put("burned_kcal", burnedKcal.coerceAtLeast(0.0))
            put("logged_at_millis", System.currentTimeMillis())
        }
        return writableDatabase.insert("activity_logs", null, cv)
    }

    fun deleteActivityEntry(id: Long) {
        writableDatabase.delete("activity_logs", "id = ?", arrayOf(id.toString()))
    }

    fun getActivitiesForDate(date: String): List<ActivityEntry> {
        val list = mutableListOf<ActivityEntry>()
        readableDatabase.rawQuery(
            "SELECT id, date, name, duration_min, met, burned_kcal, logged_at_millis FROM activity_logs WHERE date = ? ORDER BY logged_at_millis ASC",
            arrayOf(date)
        ).use { c ->
            while (c.moveToNext()) {
                list.add(
                    ActivityEntry(
                        id = c.getLong(0),
                        date = c.getString(1),
                        name = c.getString(2),
                        durationMin = c.getInt(3),
                        met = c.getDouble(4),
                        burnedKcal = c.getDouble(5),
                        loggedAtMillis = c.getLong(6)
                    )
                )
            }
        }
        return list
    }

    // --- Weight Logs ---
    fun upsertWeightLog(date: String, weightKg: Double, note: String = "") {
        val cv = ContentValues().apply {
            put("date", date)
            put("weight_kg", weightKg)
            put("note", note.trim())
        }
        writableDatabase.insertWithOnConflict("weight_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)

        // Keep profile current_weight_kg synced with latest log
        val latest = getWeightLogs().lastOrNull()
        if (latest != null) {
            val u = ContentValues().apply { put("current_weight_kg", latest.weightKg) }
            writableDatabase.update("user_profile", u, "id = 1", null)
        }
    }

    fun deleteWeightLog(date: String) {
        writableDatabase.delete("weight_logs", "date = ?", arrayOf(date))
        val latest = getWeightLogs().lastOrNull()
        if (latest != null) {
            val u = ContentValues().apply { put("current_weight_kg", latest.weightKg) }
            writableDatabase.update("user_profile", u, "id = 1", null)
        }
    }

    fun getWeightLogs(): List<WeightLog> {
        val list = mutableListOf<WeightLog>()
        readableDatabase.rawQuery("SELECT date, weight_kg, note FROM weight_logs ORDER BY date ASC", null).use { c ->
            while (c.moveToNext()) {
                list.add(WeightLog(c.getString(0), c.getDouble(1), c.getString(2)))
            }
        }
        return list
    }

    // --- Custom Foods ---
    fun addCustomFood(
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
    ): Long {
        val factor = if (servingGrams > 0) 100.0 / servingGrams else 1.0
        val code = "CUSTOM_${System.currentTimeMillis()}"
        val cv = ContentValues().apply {
            put("code", code)
            put("name", name.trim())
            put("category", category.ifBlank { "My Foods" })
            put("serving_label", servingLabel.ifBlank { "1 serving" })
            put("serving_grams", servingGrams.coerceAtLeast(1.0))
            put("kcal_100g", kcalPerServing * factor)
            put("protein_100g", proteinPerServing * factor)
            put("carbs_100g", carbsPerServing * factor)
            put("fat_100g", fatPerServing * factor)
            put("fiber_100g", fiberPerServing * factor)
            put("sugar_100g", sugarPerServing * factor)
            put("sodium_100g", sodiumMgPerServing * factor)
            put("calcium_100g", calciumMgPerServing * factor)
            put("iron_100g", ironMgPerServing * factor)
            put("vit_c_100g", vitCMgPerServing * factor)
        }
        return writableDatabase.insert("custom_foods", null, cv)
    }

    fun deleteCustomFood(id: Long) {
        writableDatabase.delete("custom_foods", "id = ?", arrayOf(id.toString()))
    }

    fun getCustomFoods(query: String = ""): List<FoodItem> {
        val list = mutableListOf<FoodItem>()
        val trimmed = query.trim().lowercase()
        val sql = if (trimmed.isEmpty()) {
            "SELECT * FROM custom_foods ORDER BY id DESC"
        } else {
            "SELECT * FROM custom_foods WHERE LOWER(name) LIKE ? ORDER BY name ASC"
        }
        val args = if (trimmed.isEmpty()) null else arrayOf("%$trimmed%")
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                val grams = c.getDouble(c.getColumnIndexOrThrow("serving_grams"))
                val lbl = c.getString(c.getColumnIndexOrThrow("serving_label"))
                list.add(
                    FoodItem(
                        id = -c.getLong(c.getColumnIndexOrThrow("id")), // Negative ID distinguishes custom
                        code = c.getString(c.getColumnIndexOrThrow("code")),
                        name = c.getString(c.getColumnIndexOrThrow("name")),
                        category = c.getString(c.getColumnIndexOrThrow("category")),
                        cuisine = "Custom",
                        source = "My Custom Food",
                        isRecipe = false,
                        isCustom = true,
                        per100g = NutrientTotals(
                            kcal = c.getDouble(c.getColumnIndexOrThrow("kcal_100g")),
                            proteinG = c.getDouble(c.getColumnIndexOrThrow("protein_100g")),
                            carbsG = c.getDouble(c.getColumnIndexOrThrow("carbs_100g")),
                            fatG = c.getDouble(c.getColumnIndexOrThrow("fat_100g")),
                            fiberG = c.getDouble(c.getColumnIndexOrThrow("fiber_100g")),
                            sugarG = c.getDouble(c.getColumnIndexOrThrow("sugar_100g")),
                            sodiumMg = c.getDouble(c.getColumnIndexOrThrow("sodium_100g")),
                            calciumMg = c.getDouble(c.getColumnIndexOrThrow("calcium_100g")),
                            ironMg = c.getDouble(c.getColumnIndexOrThrow("iron_100g")),
                            vitCMg = c.getDouble(c.getColumnIndexOrThrow("vit_c_100g"))
                        ),
                        defaultServingLabel = "$lbl (${grams.toInt()}g)",
                        defaultServingGrams = grams,
                        portions = listOf(
                            FoodPortion(lbl, grams),
                            FoodPortion("100 g", 100.0)
                        )
                    )
                )
            }
        }
        return list
    }

    // --- Backup / Restore JSON ---
    fun exportToJson(): String {
        val root = JSONObject()
        root.put("app", "NutriLocal")
        root.put("format_version", 1)
        root.put("exported_at", LocalDate.now().toString())

        val p = getProfile()
        root.put(
            "profile",
            JSONObject().apply {
                put("name", p.name)
                put("age", p.age)
                put("gender", p.gender.name)
                put("height_cm", p.heightCm)
                put("start_weight_kg", p.startWeightKg)
                put("current_weight_kg", p.currentWeightKg)
                put("target_weight_kg", p.targetWeightKg)
                put("activity_level", p.activityLevel.name)
                put("weekly_goal_kg", p.weeklyGoalKg)
                put("daily_step_goal", p.dailyStepGoal)
                put("include_burn_in_budget", p.includeBurnInBudget)
                put("onboarding_done", p.onboardingDone)
            }
        )

        val mealsArr = JSONArray()
        readableDatabase.rawQuery("SELECT * FROM meal_entries ORDER BY date ASC, logged_at_millis ASC", null).use { c ->
            while (c.moveToNext()) {
                val m = readMealRow(c)
                mealsArr.put(JSONObject().apply {
                    put("date", m.date)
                    put("meal_type", m.mealType.name)
                    put("food_code", m.foodCode)
                    put("food_name", m.foodName)
                    put("cuisine", m.cuisine)
                    put("serving_label", m.servingLabel)
                    put("quantity", m.quantity)
                    put("total_grams", m.totalGrams)
                    put("logged_at_millis", m.loggedAtMillis)
                    put("kcal", m.nutrients.kcal)
                    put("protein_g", m.nutrients.proteinG)
                    put("carbs_g", m.nutrients.carbsG)
                    put("fat_g", m.nutrients.fatG)
                    put("fiber_g", m.nutrients.fiberG)
                    put("sugar_g", m.nutrients.sugarG)
                    put("sat_fat_g", m.nutrients.satFatG)
                    put("mufa_g", m.nutrients.mufaG)
                    put("pufa_g", m.nutrients.pufaG)
                    put("cholesterol_mg", m.nutrients.cholesterolMg)
                    put("sodium_mg", m.nutrients.sodiumMg)
                    put("potassium_mg", m.nutrients.potassiumMg)
                    put("calcium_mg", m.nutrients.calciumMg)
                    put("iron_mg", m.nutrients.ironMg)
                    put("magnesium_mg", m.nutrients.magnesiumMg)
                    put("phosphorus_mg", m.nutrients.phosphorusMg)
                    put("zinc_mg", m.nutrients.zincMg)
                    put("copper_mg", m.nutrients.copperMg)
                    put("manganese_mg", m.nutrients.manganeseMg)
                    put("selenium_ug", m.nutrients.seleniumUg)
                    put("vit_a_ug", m.nutrients.vitAUg)
                    put("vit_c_mg", m.nutrients.vitCMg)
                    put("vit_d_ug", m.nutrients.vitDUg)
                    put("vit_e_mg", m.nutrients.vitEMg)
                    put("vit_k_ug", m.nutrients.vitKUg)
                    put("vit_b1_mg", m.nutrients.vitB1Mg)
                    put("vit_b2_mg", m.nutrients.vitB2Mg)
                    put("vit_b3_mg", m.nutrients.vitB3Mg)
                    put("vit_b5_mg", m.nutrients.vitB5Mg)
                    put("vit_b6_mg", m.nutrients.vitB6Mg)
                    put("folate_ug", m.nutrients.folateUg)
                    put("vit_b12_ug", m.nutrients.vitB12Ug)
                })
            }
        }
        root.put("meal_entries", mealsArr)

        val waterArr = JSONArray()
        readableDatabase.rawQuery("SELECT date, total_ml FROM water_logs ORDER BY date ASC", null).use { c ->
            while (c.moveToNext()) {
                waterArr.put(JSONObject().apply {
                    put("date", c.getString(0))
                    put("total_ml", c.getInt(1))
                })
            }
        }
        root.put("water_logs", waterArr)

        val weightArr = JSONArray()
        getWeightLogs().forEach { w ->
            weightArr.put(JSONObject().apply {
                put("date", w.date)
                put("weight_kg", w.weightKg)
                put("note", w.note)
            })
        }
        root.put("weight_logs", weightArr)

        val customArr = JSONArray()
        readableDatabase.rawQuery("SELECT * FROM custom_foods", null).use { c ->
            while (c.moveToNext()) {
                customArr.put(JSONObject().apply {
                    put("code", c.getString(c.getColumnIndexOrThrow("code")))
                    put("name", c.getString(c.getColumnIndexOrThrow("name")))
                    put("category", c.getString(c.getColumnIndexOrThrow("category")))
                    put("serving_label", c.getString(c.getColumnIndexOrThrow("serving_label")))
                    put("serving_grams", c.getDouble(c.getColumnIndexOrThrow("serving_grams")))
                    put("kcal_100g", c.getDouble(c.getColumnIndexOrThrow("kcal_100g")))
                    put("protein_100g", c.getDouble(c.getColumnIndexOrThrow("protein_100g")))
                    put("carbs_100g", c.getDouble(c.getColumnIndexOrThrow("carbs_100g")))
                    put("fat_100g", c.getDouble(c.getColumnIndexOrThrow("fat_100g")))
                    put("fiber_100g", c.getDouble(c.getColumnIndexOrThrow("fiber_100g")))
                    put("sugar_100g", c.getDouble(c.getColumnIndexOrThrow("sugar_100g")))
                    put("sodium_100g", c.getDouble(c.getColumnIndexOrThrow("sodium_100g")))
                    put("calcium_100g", c.getDouble(c.getColumnIndexOrThrow("calcium_100g")))
                    put("iron_100g", c.getDouble(c.getColumnIndexOrThrow("iron_100g")))
                    put("vit_c_100g", c.getDouble(c.getColumnIndexOrThrow("vit_c_100g")))
                })
            }
        }
        root.put("custom_foods", customArr)

        val stepsArr = JSONArray()
        readableDatabase.rawQuery("SELECT date, sensor_steps, manual_offset FROM step_logs ORDER BY date ASC", null).use { c ->
            while (c.moveToNext()) {
                stepsArr.put(JSONObject().apply {
                    put("date", c.getString(0))
                    put("sensor_steps", c.getInt(1))
                    put("manual_offset", c.getInt(2))
                })
            }
        }
        root.put("step_logs", stepsArr)

        val actArr = JSONArray()
        readableDatabase.rawQuery("SELECT date, name, duration_min, met, burned_kcal, logged_at_millis FROM activity_logs ORDER BY date ASC", null).use { c ->
            while (c.moveToNext()) {
                actArr.put(JSONObject().apply {
                    put("date", c.getString(0))
                    put("name", c.getString(1))
                    put("duration_min", c.getInt(2))
                    put("met", c.getDouble(3))
                    put("burned_kcal", c.getDouble(4))
                    put("logged_at_millis", c.getLong(5))
                })
            }
        }
        root.put("activity_logs", actArr)
        return root.toString(2)
    }

    fun importFromJson(jsonStr: String) {
        val root = JSONObject(jsonStr)
        require(root.optString("app") == "NutriLocal") { "Not a valid NutriLocal backup file." }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("meal_entries", null, null)
            db.delete("water_logs", null, null)
            db.delete("weight_logs", null, null)
            db.delete("custom_foods", null, null)
            db.delete("step_logs", null, null)
            db.delete("activity_logs", null, null)

            root.optJSONObject("profile")?.let { p ->
                val cv = ContentValues().apply {
                    put("id", 1)
                    put("name", p.optString("name"))
                    put("age", p.optInt("age", 28))
                    put("gender", p.optString("gender", Gender.MALE.name))
                    put("height_cm", p.optDouble("height_cm", 172.0))
                    put("start_weight_kg", p.optDouble("start_weight_kg", 80.0))
                    put("current_weight_kg", p.optDouble("current_weight_kg", 80.0))
                    put("target_weight_kg", p.optDouble("target_weight_kg", 70.0))
                    put("activity_level", p.optString("activity_level", ActivityLevel.LIGHT.name))
                    put("weekly_goal_kg", p.optDouble("weekly_goal_kg", 0.5))
                    put("daily_step_goal", p.optInt("daily_step_goal", 8000))
                    put("include_burn_in_budget", if (p.optBoolean("include_burn_in_budget", true)) 1 else 0)
                    put("onboarding_done", if (p.optBoolean("onboarding_done", true)) 1 else 0)
                }
                db.insertWithOnConflict("user_profile", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
            }

            root.optJSONArray("meal_entries")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("date", o.getString("date"))
                        put("meal_type", o.getString("meal_type"))
                        put("food_code", o.optString("food_code"))
                        put("food_name", o.getString("food_name"))
                        put("cuisine", o.optString("cuisine", "Global"))
                        put("serving_label", o.optString("serving_label", "1 serving"))
                        put("quantity", o.optDouble("quantity", 1.0))
                        put("total_grams", o.optDouble("total_grams", 100.0))
                        put("logged_at_millis", o.optLong("logged_at_millis", System.currentTimeMillis()))
                        put("kcal", o.optDouble("kcal", 0.0))
                        put("protein_g", o.optDouble("protein_g", 0.0))
                        put("carbs_g", o.optDouble("carbs_g", 0.0))
                        put("fat_g", o.optDouble("fat_g", 0.0))
                        put("fiber_g", o.optDouble("fiber_g", 0.0))
                        put("sugar_g", o.optDouble("sugar_g", 0.0))
                        put("sat_fat_g", o.optDouble("sat_fat_g", 0.0))
                        put("mufa_g", o.optDouble("mufa_g", 0.0))
                        put("pufa_g", o.optDouble("pufa_g", 0.0))
                        put("cholesterol_mg", o.optDouble("cholesterol_mg", 0.0))
                        put("sodium_mg", o.optDouble("sodium_mg", 0.0))
                        put("potassium_mg", o.optDouble("potassium_mg", 0.0))
                        put("calcium_mg", o.optDouble("calcium_mg", 0.0))
                        put("iron_mg", o.optDouble("iron_mg", 0.0))
                        put("magnesium_mg", o.optDouble("magnesium_mg", 0.0))
                        put("phosphorus_mg", o.optDouble("phosphorus_mg", 0.0))
                        put("zinc_mg", o.optDouble("zinc_mg", 0.0))
                        put("copper_mg", o.optDouble("copper_mg", 0.0))
                        put("manganese_mg", o.optDouble("manganese_mg", 0.0))
                        put("selenium_ug", o.optDouble("selenium_ug", 0.0))
                        put("vit_a_ug", o.optDouble("vit_a_ug", 0.0))
                        put("vit_c_mg", o.optDouble("vit_c_mg", 0.0))
                        put("vit_d_ug", o.optDouble("vit_d_ug", 0.0))
                        put("vit_e_mg", o.optDouble("vit_e_mg", 0.0))
                        put("vit_k_ug", o.optDouble("vit_k_ug", 0.0))
                        put("vit_b1_mg", o.optDouble("vit_b1_mg", 0.0))
                        put("vit_b2_mg", o.optDouble("vit_b2_mg", 0.0))
                        put("vit_b3_mg", o.optDouble("vit_b3_mg", 0.0))
                        put("vit_b5_mg", o.optDouble("vit_b5_mg", 0.0))
                        put("vit_b6_mg", o.optDouble("vit_b6_mg", 0.0))
                        put("folate_ug", o.optDouble("folate_ug", 0.0))
                        put("vit_b12_ug", o.optDouble("vit_b12_ug", 0.0))
                    }
                    db.insert("meal_entries", null, cv)
                }
            }

            root.optJSONArray("water_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("date", o.getString("date"))
                        put("total_ml", o.getInt("total_ml"))
                    }
                    db.insertWithOnConflict("water_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }

            root.optJSONArray("weight_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("date", o.getString("date"))
                        put("weight_kg", o.getDouble("weight_kg"))
                        put("note", o.optString("note", ""))
                    }
                    db.insertWithOnConflict("weight_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }

            root.optJSONArray("custom_foods")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("code", o.getString("code"))
                        put("name", o.getString("name"))
                        put("category", o.optString("category", "My Foods"))
                        put("serving_label", o.optString("serving_label", "1 serving"))
                        put("serving_grams", o.optDouble("serving_grams", 100.0))
                        put("kcal_100g", o.optDouble("kcal_100g", 0.0))
                        put("protein_100g", o.optDouble("protein_100g", 0.0))
                        put("carbs_100g", o.optDouble("carbs_100g", 0.0))
                        put("fat_100g", o.optDouble("fat_100g", 0.0))
                        put("fiber_100g", o.optDouble("fiber_100g", 0.0))
                        put("sugar_100g", o.optDouble("sugar_100g", 0.0))
                        put("sodium_100g", o.optDouble("sodium_100g", 0.0))
                        put("calcium_100g", o.optDouble("calcium_100g", 0.0))
                        put("iron_100g", o.optDouble("iron_100g", 0.0))
                        put("vit_c_100g", o.optDouble("vit_c_100g", 0.0))
                    }
                    db.insertWithOnConflict("custom_foods", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }

            root.optJSONArray("step_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("date", o.getString("date"))
                        put("sensor_steps", o.optInt("sensor_steps", 0))
                        put("manual_offset", o.optInt("manual_offset", 0))
                    }
                    db.insertWithOnConflict("step_logs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }

            root.optJSONArray("activity_logs")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val cv = ContentValues().apply {
                        put("date", o.getString("date"))
                        put("name", o.getString("name"))
                        put("duration_min", o.optInt("duration_min", 30))
                        put("met", o.optDouble("met", 4.0))
                        put("burned_kcal", o.optDouble("burned_kcal", 0.0))
                        put("logged_at_millis", o.optLong("logged_at_millis", System.currentTimeMillis()))
                    }
                    db.insert("activity_logs", null, cv)
                }
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearAllUserData() {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("meal_entries", null, null)
            db.delete("water_logs", null, null)
            db.delete("weight_logs", null, null)
            db.delete("custom_foods", null, null)
            db.delete("step_logs", null, null)
            db.delete("activity_logs", null, null)
            db.delete("user_profile", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun putNutrients(cv: ContentValues, n: NutrientTotals) {
        cv.put("kcal", n.kcal)
        cv.put("protein_g", n.proteinG)
        cv.put("carbs_g", n.carbsG)
        cv.put("fat_g", n.fatG)
        cv.put("fiber_g", n.fiberG)
        cv.put("sugar_g", n.sugarG)
        cv.put("sat_fat_g", n.satFatG)
        cv.put("mufa_g", n.mufaG)
        cv.put("pufa_g", n.pufaG)
        cv.put("cholesterol_mg", n.cholesterolMg)
        cv.put("sodium_mg", n.sodiumMg)
        cv.put("potassium_mg", n.potassiumMg)
        cv.put("calcium_mg", n.calciumMg)
        cv.put("iron_mg", n.ironMg)
        cv.put("magnesium_mg", n.magnesiumMg)
        cv.put("phosphorus_mg", n.phosphorusMg)
        cv.put("zinc_mg", n.zincMg)
        cv.put("copper_mg", n.copperMg)
        cv.put("manganese_mg", n.manganeseMg)
        cv.put("selenium_ug", n.seleniumUg)
        cv.put("vit_a_ug", n.vitAUg)
        cv.put("vit_c_mg", n.vitCMg)
        cv.put("vit_d_ug", n.vitDUg)
        cv.put("vit_e_mg", n.vitEMg)
        cv.put("vit_k_ug", n.vitKUg)
        cv.put("vit_b1_mg", n.vitB1Mg)
        cv.put("vit_b2_mg", n.vitB2Mg)
        cv.put("vit_b3_mg", n.vitB3Mg)
        cv.put("vit_b5_mg", n.vitB5Mg)
        cv.put("vit_b6_mg", n.vitB6Mg)
        cv.put("folate_ug", n.folateUg)
        cv.put("vit_b12_ug", n.vitB12Ug)
    }

    private fun readMealRow(c: Cursor): MealEntry {
        fun d(col: String) = c.getDouble(c.getColumnIndexOrThrow(col))
        return MealEntry(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            date = c.getString(c.getColumnIndexOrThrow("date")),
            mealType = MealType.from(c.getString(c.getColumnIndexOrThrow("meal_type"))),
            foodCode = c.getString(c.getColumnIndexOrThrow("food_code")),
            foodName = c.getString(c.getColumnIndexOrThrow("food_name")),
            cuisine = c.getString(c.getColumnIndexOrThrow("cuisine")),
            servingLabel = c.getString(c.getColumnIndexOrThrow("serving_label")),
            quantity = d("quantity"),
            totalGrams = d("total_grams"),
            nutrients = NutrientTotals(
                kcal = d("kcal"),
                proteinG = d("protein_g"),
                carbsG = d("carbs_g"),
                fatG = d("fat_g"),
                fiberG = d("fiber_g"),
                sugarG = d("sugar_g"),
                satFatG = d("sat_fat_g"),
                mufaG = d("mufa_g"),
                pufaG = d("pufa_g"),
                cholesterolMg = d("cholesterol_mg"),
                sodiumMg = d("sodium_mg"),
                potassiumMg = d("potassium_mg"),
                calciumMg = d("calcium_mg"),
                ironMg = d("iron_mg"),
                magnesiumMg = d("magnesium_mg"),
                phosphorusMg = d("phosphorus_mg"),
                zincMg = d("zinc_mg"),
                copperMg = d("copper_mg"),
                manganeseMg = d("manganese_mg"),
                seleniumUg = d("selenium_ug"),
                vitAUg = d("vit_a_ug"),
                vitCMg = d("vit_c_mg"),
                vitDUg = d("vit_d_ug"),
                vitEMg = d("vit_e_mg"),
                vitKUg = d("vit_k_ug"),
                vitB1Mg = d("vit_b1_mg"),
                vitB2Mg = d("vit_b2_mg"),
                vitB3Mg = d("vit_b3_mg"),
                vitB5Mg = d("vit_b5_mg"),
                vitB6Mg = d("vit_b6_mg"),
                folateUg = d("folate_ug"),
                vitB12Ug = d("vit_b12_ug")
            ),
            loggedAtMillis = c.getLong(c.getColumnIndexOrThrow("logged_at_millis"))
        )
    }
}

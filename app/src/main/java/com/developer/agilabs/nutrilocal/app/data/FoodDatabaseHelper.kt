package com.developer.agilabs.nutrilocal.app.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.developer.agilabs.nutrilocal.app.model.DatabaseMeta
import com.developer.agilabs.nutrilocal.app.model.FoodFilter
import com.developer.agilabs.nutrilocal.app.model.FoodItem
import com.developer.agilabs.nutrilocal.app.model.FoodPortion
import com.developer.agilabs.nutrilocal.app.model.NutrientTotals
import java.io.FileOutputStream

/**
 * Read-only access to the bundled offline SQLite food database (food_database.db)
 * containing 10,116+ Indian & global foods with full macro + micronutrient composition.
 */
class FoodDatabaseHelper(private val context: Context) {

    private val dbName = "food_database.db"
    private val expectedVersion = "1"
    private var db: SQLiteDatabase? = null

    @Synchronized
    private fun getDatabase(): SQLiteDatabase {
        db?.let { if (it.isOpen) return it }
        val dbFile = context.getDatabasePath(dbName)
        var needsCopy = !dbFile.exists()
        if (!needsCopy) {
            try {
                SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY).use { existing ->
                    existing.rawQuery("SELECT value FROM db_meta WHERE key = 'schema_version'", null).use { c ->
                        if (!c.moveToFirst() || c.getString(0) != expectedVersion) {
                            needsCopy = true
                        }
                    }
                }
            } catch (_: Exception) {
                needsCopy = true
            }
        }
        if (needsCopy) {
            dbFile.parentFile?.mkdirs()
            context.assets.open(dbName).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            }
        }
        val opened = SQLiteDatabase.openDatabase(dbFile.path, null, SQLiteDatabase.OPEN_READONLY)
        db = opened
        return opened
    }

    fun getMeta(): DatabaseMeta {
        val database = getDatabase()
        val map = mutableMapOf<String, String>()
        database.rawQuery("SELECT key, value FROM db_meta", null).use { c ->
            while (c.moveToNext()) {
                map[c.getString(0)] = c.getString(1)
            }
        }
        return DatabaseMeta(
            totalFoods = map["total_foods"]?.toIntOrNull() ?: 0,
            indbCount = map["indb_count"]?.toIntOrNull() ?: 0,
            usdaFoundationCount = map["usda_foundation_count"]?.toIntOrNull() ?: 0,
            usdaSrLegacyCount = map["usda_sr_legacy_count"]?.toIntOrNull() ?: 0,
            attributionIndb = map["attribution_indb"] ?: "INDB 2024 (CC BY)",
            attributionUsda = map["attribution_usda"] ?: "USDA FoodData Central (CC0 1.0)"
        )
    }

    fun searchFoods(query: String, filter: FoodFilter, limit: Int = 60): List<FoodItem> {
        if (filter == FoodFilter.CUSTOM) return emptyList()
        val database = getDatabase()
        val trimmed = query.trim()

        val filterClause = when (filter) {
            FoodFilter.ALL -> ""
            FoodFilter.INDIAN -> "AND f.cuisine = 'Indian'"
            FoodFilter.RECIPES -> "AND f.is_recipe = 1"
            FoodFilter.GLOBAL -> "AND f.cuisine = 'Global'"
            FoodFilter.CUSTOM -> return emptyList()
        }

        if (trimmed.isEmpty()) {
            // Curated everyday Indian & global staples for immediate one-tap logging
            val sql = """
                SELECT f.* FROM foods f
                WHERE 1=1 $filterClause
                ORDER BY
                    CASE
                        WHEN f.name IN ('Chapati/Roti','Idli','Masala dosa','Sambar','Poha','Plain parantha/paratha','Kidney bean curry (Rajmah curry)','Vegetable biryani/biriyani','Semolina upma (Suji/Rava upma)','Plain dal','Egg, whole, raw, fresh','Banana, raw','Oats, raw') THEN 0
                        WHEN f.is_recipe = 1 AND LENGTH(f.name) < 35 THEN 1
                        WHEN f.cuisine = 'Indian' THEN 2
                        ELSE 3
                    END,
                    LENGTH(f.name) ASC
                LIMIT ?
            """.trimIndent()
            return database.rawQuery(sql, arrayOf(limit.toString())).use { cursor ->
                readFoodList(cursor)
            }
        }

        // Build safe FTS4 prefix query: sanitize special punctuation
        val tokens = trimmed
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 }
            .take(5)

        val ftsResults = if (tokens.isNotEmpty()) {
            val ftsQuery = tokens.joinToString(" ") { "$it*" }
            val sql = """
                SELECT f.* FROM foods_fts ft
                JOIN foods f ON ft.rowid = f.id
                WHERE foods_fts MATCH ? $filterClause
                ORDER BY
                    CASE WHEN LOWER(f.name) LIKE ? THEN 0
                         WHEN LOWER(f.name) LIKE ? THEN 1
                         ELSE 2 END,
                    f.is_recipe DESC,
                    CASE WHEN f.cuisine = 'Indian' THEN 0 ELSE 1 END,
                    LENGTH(f.name) ASC
                LIMIT ?
            """.trimIndent()
            val lower = trimmed.lowercase()
            try {
                database.rawQuery(
                    sql,
                    arrayOf(ftsQuery, "$lower%", "%$lower%", limit.toString())
                ).use { readFoodList(it) }
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        if (ftsResults.isNotEmpty()) return ftsResults

        // Fallback LIKE search (handles short 1-char queries or unusual spellings)
        val likeSql = """
            SELECT f.* FROM foods f
            WHERE LOWER(f.name) LIKE ? $filterClause
            ORDER BY f.is_recipe DESC, LENGTH(f.name) ASC
            LIMIT ?
        """.trimIndent()
        return database.rawQuery(likeSql, arrayOf("%${trimmed.lowercase()}%", limit.toString())).use {
            readFoodList(it)
        }
    }

    fun getFoodWithPortions(foodId: Long): FoodItem? {
        val database = getDatabase()
        val item = database.rawQuery("SELECT * FROM foods WHERE id = ?", arrayOf(foodId.toString())).use { c ->
            if (c.moveToFirst()) readFoodRow(c) else null
        } ?: return null

        val portions = mutableListOf<FoodPortion>()
        database.rawQuery(
            "SELECT label, grams FROM food_portions WHERE food_id = ? ORDER BY id ASC",
            arrayOf(foodId.toString())
        ).use { c ->
            while (c.moveToNext()) {
                portions.add(FoodPortion(c.getString(0), c.getDouble(1)))
            }
        }
        if (portions.none { it.label.equals("100 g", ignoreCase = true) }) {
            portions.add(FoodPortion("100 g", 100.0))
        }
        return item.copy(portions = portions)
    }

    fun getFoodsByCodes(codes: List<String>): List<FoodItem> {
        if (codes.isEmpty()) return emptyList()
        val database = getDatabase()
        val placeholders = codes.joinToString(",") { "?" }
        return database.rawQuery(
            "SELECT * FROM foods WHERE code IN ($placeholders)",
            codes.toTypedArray()
        ).use { readFoodList(it) }
    }

    private fun readFoodList(c: Cursor): List<FoodItem> {
        val list = ArrayList<FoodItem>(c.count)
        while (c.moveToNext()) {
            list.add(readFoodRow(c))
        }
        return list
    }

    private fun Cursor.optDouble(col: String): Double {
        val idx = getColumnIndex(col)
        return if (idx >= 0 && !isNull(idx)) getDouble(idx) else 0.0
    }

    private fun readFoodRow(c: Cursor): FoodItem {
        return FoodItem(
            id = c.getLong(c.getColumnIndexOrThrow("id")),
            code = c.getString(c.getColumnIndexOrThrow("code")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            category = c.getString(c.getColumnIndexOrThrow("category")),
            cuisine = c.getString(c.getColumnIndexOrThrow("cuisine")),
            source = c.getString(c.getColumnIndexOrThrow("source")),
            isRecipe = c.getInt(c.getColumnIndexOrThrow("is_recipe")) == 1,
            isCustom = false,
            per100g = NutrientTotals(
                kcal = c.optDouble("kcal"),
                proteinG = c.optDouble("protein_g"),
                carbsG = c.optDouble("carbs_g"),
                fatG = c.optDouble("fat_g"),
                fiberG = c.optDouble("fiber_g"),
                sugarG = c.optDouble("sugar_g"),
                satFatG = c.optDouble("sat_fat_g"),
                mufaG = c.optDouble("mufa_g"),
                pufaG = c.optDouble("pufa_g"),
                cholesterolMg = c.optDouble("cholesterol_mg"),
                sodiumMg = c.optDouble("sodium_mg"),
                potassiumMg = c.optDouble("potassium_mg"),
                calciumMg = c.optDouble("calcium_mg"),
                ironMg = c.optDouble("iron_mg"),
                magnesiumMg = c.optDouble("magnesium_mg"),
                phosphorusMg = c.optDouble("phosphorus_mg"),
                zincMg = c.optDouble("zinc_mg"),
                copperMg = c.optDouble("copper_mg"),
                manganeseMg = c.optDouble("manganese_mg"),
                seleniumUg = c.optDouble("selenium_ug"),
                vitAUg = c.optDouble("vit_a_ug"),
                vitCMg = c.optDouble("vit_c_mg"),
                vitDUg = c.optDouble("vit_d_ug"),
                vitEMg = c.optDouble("vit_e_mg"),
                vitKUg = c.optDouble("vit_k_ug"),
                vitB1Mg = c.optDouble("vit_b1_mg"),
                vitB2Mg = c.optDouble("vit_b2_mg"),
                vitB3Mg = c.optDouble("vit_b3_mg"),
                vitB5Mg = c.optDouble("vit_b5_mg"),
                vitB6Mg = c.optDouble("vit_b6_mg"),
                folateUg = c.optDouble("folate_ug"),
                vitB12Ug = c.optDouble("vit_b12_ug")
            ),
            defaultServingLabel = c.getString(c.getColumnIndexOrThrow("default_serving_label")),
            defaultServingGrams = c.getDouble(c.getColumnIndexOrThrow("default_serving_grams"))
        )
    }
}

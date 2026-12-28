# NutriLocal — Architecture

## 1. Design Principles

1. **Privacy by Construction:** Zero `INTERNET` permission in `AndroidManifest.xml` guarantees at the Android OS boundary that no user health data can leave the device. Cloud auto-backup and device-transfer extraction rules explicitly exclude all app domains.
2. **Offline-First Performance:** A pre-populated SQLite food database with an **FTS4** external-content index ships directly inside `assets/`, giving sub-5 ms food search with zero network latency or API keys.
3. **Minimal Build Complexity:** Uses Android's native `SQLiteOpenHelper` + coroutine-backed repository + `StateFlow` rather than annotation-processor codegen, keeping AGP 9 / Gradle 9 builds fast and deterministic.
4. **Immutable Historical Logs:** Every logged meal stores a **snapshot** of all 32 macro and micronutrient values at log time, so editing or deleting a custom food never corrupts past nutrition totals.

---

## 2. High-Level Architecture

```mermaid
flowchart TD
    UI["Jetpack Compose UI (Material 3)<br/>Onboarding • Today • FoodSearch • Nutrients • Progress • Profile"]
    VM["MainViewModel<br/>StateFlow&lt;AppUiState&gt;"]
    Domain["HealthCalculator<br/>BMR / TDEE / Safe Deficit / BMI / MET / RDA"]
    Repo["DietRepository<br/>Coroutines (Dispatchers.IO)"]
    FoodDB["FoodDatabaseHelper<br/>assets/food_database.db (read-only + FTS4)"]
    UserDB["UserDatabaseHelper<br/>user_data.db (v2, read-write)"]
    Sensor["StepSensorTracker<br/>Hardware Sensor.TYPE_STEP_COUNTER"]
    SAF["Android SAF<br/>Local JSON Export / Restore"]

    UI --> VM
    UI -.-> SAF
    SAF --> VM
    VM --> Domain
    VM --> Repo
    Sensor --> VM
    Repo --> FoodDB
    Repo --> UserDB
```

---

## 3. Tech Stack

| Layer | Choice | Notes |
| :--- | :--- | :--- |
| Language | Kotlin (`2.2.10` built-in via AGP) | Target JVM 17 |
| Build | AGP `9.4.1`, Gradle `9.8.2` | `compileSdk = 37`, `targetSdk = 37`, `minSdk = 26` |
| UI | Jetpack Compose + Material 3 | Compose BOM `2026.06.01`, Navigation Compose `2.9.8` |
| State | `AndroidViewModel` + `StateFlow` | Lifecycle-aware collection via `collectAsStateWithLifecycle` |
| Storage | Dual SQLite databases | Read-only catalog (`food_database.db`) + read-write user DB (`user_data.db` v2) |
| Charts | Custom Jetpack Compose `Canvas` | Zero third-party charting dependencies |
| Sensors | `SensorManager` (`TYPE_STEP_COUNTER`) | Low-power hardware sensor hub; no GPS |
| Backups | `org.json` + SAF (`CreateDocument`/`OpenDocument`) | User-selected local JSON files |

---

## 4. Database Schemas

### 4.1 Read-Only Catalog: `food_database.db`

Copied once from `app/src/main/assets/food_database.db` on first open (version-checked via `db_meta.schema_version`).

- **`foods`**: 10,116 items (`id`, `code`, `name`, `category`, `cuisine`, `source`, `is_recipe`, macros & 23+ micros per 100g, `default_serving_label`, `default_serving_grams`)
- **`food_portions`**: 25,094 household portions linked via `food_id`
- **`foods_fts`**: `VIRTUAL TABLE ... USING fts4(content='foods', name, category, cuisine, tokenize=unicode61)` for instant prefix search
- **`db_meta`**: Schema version, build timestamp, source item counts, and CC BY / CC0 attribution texts

Search ranking order:
1. Exact prefix match on `name`
2. Substring match on `name`
3. Cooked Indian recipes (`is_recipe = 1`) before raw ingredients
4. Indian items prioritized alongside global matches, then shortest name

### 4.2 Read-Write Personal Store: `user_data.db` (Schema Version 2)

| Table | Primary Key | Purpose |
| :--- | :--- | :--- |
| `user_profile` | `id` (singleton `= 1`) | Profile metrics, goals, activity level, `daily_step_goal`, `include_burn_in_budget`, `onboarding_done` |
| `meal_entries` | `id` (autoincrement) | Date-indexed meal logs with full 32-nutrient snapshot at log time |
| `water_logs` | `date` (`yyyy-MM-dd`) | Daily water intake in ml |
| `weight_logs` | `date` (`yyyy-MM-dd`) | Weight entries in kg + optional note (keeps `user_profile.current_weight_kg` synced) |
| `custom_foods` | `id` (autoincrement) | User-created foods/recipes normalized per 100g (exposed with negative IDs to avoid collisions with catalog IDs) |
| `step_logs` | `date` (`yyyy-MM-dd`) | `sensor_steps`, `sensor_baseline`, `sensor_last`, `manual_offset` (reboot-safe) |
| `activity_logs` | `id` (autoincrement) | Timed workout logs (`name`, `duration_min`, `met`, `burned_kcal`) |

Migrations live in `UserDatabaseHelper.onUpgrade()` — upgrading from `v1 → v2` adds `daily_step_goal`, `include_burn_in_budget`, `step_logs`, and `activity_logs` non-destructively.

---

## 5. Hardware Step Counter State Machine

Android's `Sensor.TYPE_STEP_COUNTER` reports cumulative steps **since the last device reboot**, not since midnight.

`UserDatabaseHelper.recordSensorSteps(date, currentTotalSinceBoot)` handles three cases:

1. **First reading for a date (`baseline == null`):** Stores `baseline = last = currentTotalSinceBoot` so prior days' steps aren't double-counted on first launch.
2. **Normal monotonic reading (`current >= last`):** Adds `delta = current - last` to `sensor_steps` and updates `last = current`.
3. **Device reboot detected (`current < last`):** Preserves already accumulated `sensor_steps`, resets `baseline = 0`, adds `current` (steps since reboot), and updates `last = current`.

Total displayed daily steps = `max(0, sensor_steps + manual_offset)`.

> **Battery trade-off:** The app currently avoids a persistent foreground service. Because the hardware sensor hub keeps counting even while the app is closed, steps accumulate automatically and sync whenever NutriLocal is opened.

---

## 6. Health & Energy Calculations (`HealthCalculator.kt`)

- **BMR (Mifflin-St Jeor):**
  - Male: `10 × kg + 6.25 × cm − 5 × age + 5`
  - Female: `10 × kg + 6.25 × cm − 5 × age − 161`
  - Other: midpoint constant (`−78`)
- **TDEE:** `BMR × activityMultiplier` (`1.2`, `1.375`, `1.55`, `1.725`, `1.9`)
- **Healthy Deficit Guardrails:**
  - `7,700 kcal ≈ 1 kg` body weight (`dailyDelta = weeklyRate × 1,100`)
  - Loss pace capped at `1.0 kg/week`
  - Minimum safe daily intake floor: `1,200 kcal` (Female) / `1,500 kcal` (Male) / `1,350 kcal` (Other)
- **Active Calories Burnt:**
  - Steps (net active estimate): `steps × weightKg × 0.0005` kcal
  - Distance: `steps × (heightCm × 0.415 / 100) / 1000` km
  - Timed workout (MET): `MET × weightKg × (durationMin / 60)` kcal
- **BMI:**
  - Standard WHO: Underweight `< 18.5`, Healthy `18.5–24.9`, Overweight `25.0–29.9`, Obese `≥ 30.0`
  - ICMR Asian-Indian cutoffs: Healthy `18.5–22.9`, Overweight `23.0–24.9`, Obese `≥ 25.0`

---

## 7. Security, Privacy & Release Readiness

- **Manifest audit:** Only `android.permission.ACTIVITY_RECOGNITION` (and AndroidX internal `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). Zero network permissions.
- **No cloud backups:** `android:allowBackup="false"`, `android:fullBackupContent="false"`, and `res/xml/data_extraction_rules.xml` excludes all domains.
- **Signing hygiene:** Keystores (`*.jks`, `*.keystore`), `keystore.properties`, and Play Store service account JSON files are gitignored.
- **Next step for CI & Play Store:** Add `.github/workflows/` to run `./gradlew lint testDebugUnitTest assembleDebug`, then a signed release workflow building `bundleRelease` (`.aab`) using GitHub Actions Secrets for Play Console Internal Testing deployment.

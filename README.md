# NutriLocal

A **100% offline, privacy-first Android diet, calorie, micronutrient, step, and BMI tracker** inspired by HealthifyMe — built with Kotlin, Jetpack Compose, Material 3, and on-device SQLite storage.

> **Privacy Guarantee:** NutriLocal declares **zero `INTERNET` permission** and disables Android cloud backups (`android:allowBackup="false"`). Your profile, meal logs, weight history, water intake, steps, and workouts never leave your phone.

---

## Features

- **Healthy Weight-Loss Planning**
  - Guided 3-step onboarding calculating BMR/TDEE via **Mifflin-St Jeor**
  - Safe calorie deficit guardrails (caps rate at `1.0 kg/week` and enforces minimum safe floor of `1,200 kcal` F / `1,500 kcal` M / `1,350 kcal` Other)
  - Balanced macro targets (protein-preserving during deficit), fiber goal (`14g / 1,000 kcal`), and hydration target (`35 ml/kg`)
  - **WHO + ICMR Asian-Indian BMI cutoffs** and projected goal timeline
- **Offline Food Database (10,116 foods & recipes)**
  - Fast **SQLite FTS4** prefix search with filters (`All`, `Indian`, `Indian Dishes`, `Global`, `My Foods`)
  - **25,094 household portion sizes** (`bowl`, `plate`, `chapati`, `dosa`, `idli`, `cup`, `tbsp`, `100 g`)
  - Tracks **32 nutrient fields** (calories, protein, carbs, fat, fiber, sugar, fatty acids, cholesterol, sodium, 9 minerals, 12 vitamins)
  - Full **`% DV` nutrient preview** before logging + **Create Custom Food** manager
- **Step Counter & Physical Activity Tracker**
  - Uses Android's low-power hardware `Sensor.TYPE_STEP_COUNTER` (no GPS, no network)
  - Reboot-safe step tracking with manual `±500` step adjustments
  - **13 MET-based workout presets** (Walking, Brisk Walk, Jogging, Cycling, Strength, Yoga, HIIT, Swimming, Badminton, Cricket/Football, Dancing, Stairs, Housework)
  - Optional toggle to add active calories burnt into the daily calorie budget
- **Analytics & Progress Charts**
  - Interactive semi-circular **BMI gauge**
  - **Weight trend** curve vs target weight line
  - **7D / 30D Calorie Adherence** & **Steps / Active Burn** bar charts
- **User-Owned Local Backups**
  - Export and restore complete history as JSON via Android's Storage Access Framework (no cloud account needed)

---

## Public Food Database Sources

| Dataset | License | Included Items | Role |
| :--- | :--- | ---: | :--- |
| [Anuvaad INDB 2024](https://www.anuvaad.org.in/) *(ICMR-NIN IFCT 2017/2004, UK CoFID, USDA, cooked recipes)* | Open Access (CC BY) | 1,983 *(126 oil outliers filtered)* | Raw Indian ingredients & cooked Indian recipes with serving units |
| [USDA FoodData Central — SR Legacy (2018-04)](https://fdc.nal.usda.gov/) | Public Domain (CC0 1.0) | 7,793 | Global whole foods, ingredients, meats, dairy, fruits & vegetables |
| [USDA FoodData Central — Foundation Foods (2025-04-24)](https://fdc.nal.usda.gov/) | Public Domain (CC0 1.0) | 340 | Modern lab-analyzed staple foods with micronutrient profiles |

See [docs/DATA_PIPELINE.md](docs/DATA_PIPELINE.md) for ETL details, outlier filtering, and how to regenerate `app/src/main/assets/food_database.db`.

---

## Permissions

| Permission | Purpose |
| :--- | :--- |
| `android.permission.ACTIVITY_RECOGNITION` | Optional runtime permission (Android 10+) for reading the hardware step counter sensor |

No `INTERNET`, `ACCESS_NETWORK_STATE`, `LOCATION`, `CAMERA`, or external storage permissions are requested.

---

## Project Structure

```text
├── app/
│   └── src/main/
│       ├── assets/food_database.db        # Pre-bundled offline food DB (5.64 MB, FTS4 indexed)
│       ├── java/com/developer/agilabs/nutrilocal/app/
│       │   ├── data/                      # FoodDatabaseHelper, UserDatabaseHelper, StepSensorTracker, DietRepository
│       │   ├── domain/                    # HealthCalculator (BMR/TDEE/BMI/MET/RDA)
│       │   ├── model/                     # Immutable domain models
│       │   └── ui/
│       │       ├── components/            # Canvas CalorieRing, BmiGauge, Trend & Bar charts
│       │       ├── screens/               # Onboarding, Today, FoodSearch, Nutrients, Progress, Profile
│       │       ├── theme/                 # Material 3 light/dark emerald-teal theme
│       │       └── MainViewModel.kt       # Reactive StateFlow state holder
│       └── res/                           # Adaptive icons, strings, backup exclusion rules
├── data_pipeline/
│   └── build_food_db.py                   # Python ETL script building food_database.db
└── docs/
    ├── ARCHITECTURE.md                    # System design, DB schemas, step sensor & privacy model
    └── DATA_PIPELINE.md                   # Dataset licensing, schema mapping & data hygiene
```

---

## Build Locally

**Requirements:** JDK 17+ (or Android Studio bundled JBR), Android SDK `37`, Build-Tools `36.0.0`.

```bash
# Build debug APK
./gradlew assembleDebug

# Output:
# app/build/outputs/apk/debug/app-debug.apk

# Install onto a connected device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows PowerShell:
```powershell
.\gradlew.bat assembleDebug
```

---

## Documentation

- [Architecture Overview](docs/ARCHITECTURE.md)
- [Food Data Pipeline](docs/DATA_PIPELINE.md)

## Roadmap

- [ ] GitHub Actions CI workflow (automated build, lint, unit tests, APK/AAB artifacts)
- [ ] Google Play Store release signing & Internal Testing upload pipeline
- [ ] Multi-ingredient home recipe builder
- [ ] Optional foreground step-tracking notification for exact midnight rollovers
- [ ] Optional CSV export summaries

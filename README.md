# TrackBite

**TrackBite** is a modern Android nutrition, meal, workout, and calorie tracking application built with **Kotlin** and **Jetpack Compose (Material 3)**. It combines natural-language AI meal parsing (via Gemini API with an intelligent offline fallback) with local **Room** persistence, daily macro tracking, water and weight logging, weekly summaries, and PDF/CSV report exports.

---

## Features

- **Natural-Language Meal & Workout Logging**
  - Log meals or exercises directly from the bottom input bar (e.g., `"2 boiled eggs with toast"` or `"30 min run"`).
  - Powered by **Gemini (`gemini-1.5-flash`)** via `GeminiAiService` when a `GEMINI_API_KEY` is configured, with automatic fallback to `SmartNutritionParser` for offline/instant parsing (including common everyday and South Asian meals, multi-item prompts, quantities, and exercise calorie deductions).
- **Daily Calorie & Macro Dashboard**
  - Interactive `SummaryCarouselCard` tracking target, consumed, exercise, and remaining calories alongside **Carbohydrates**, **Protein**, and **Fat** targets.
- **Calendar & 7-Day Date Strip**
  - Switch days using the horizontal `DateSelectorStrip` or expand the full `CalendarOverlaySheet` to view logged dates and jump back to **Today**.
- **Meal Editing & Saved Templates**
  - Edit meal text with inline AI re-analysis, manually adjust macros (`AdjustMacrosScreen`), update date/time (`ChangeDateTimeScreen`), or bookmark frequently eaten meals in `SavedEntriesBottomSheet`.
- **Water & Weight Tracking**
  - Toggleable daily water cup tracker (`WaterTrackingCard` & `WaterTrackerScreen`) and weight progression logger with target weight management (`WeightTrackerScreen`).
- **Daily Goal Calculator & Weekly Insights**
  - Customize calorie and macro targets (`DailyGoalsScreen`), calculate daily goals (`DailyGoalCalculatorScreen`), track streaks (`StreakScreen`), and review weekly progress (`WeeklySummaryScreen`).
- **PDF & CSV Report Export**
  - Generate and share A4 **PDF** nutrition reports (`PdfDocument`) or **CSV** spreadsheets for preset or custom date ranges via Android's `FileProvider`.
- **Customizable Preferences**
  - Configure liquid units, weight units, first day of the week, notification preferences, and reminders.

---

## Tech Stack

- **Language:** Kotlin (`2.2.10`)
- **UI Framework:** Jetpack Compose (BOM `2024.09.00`) & Material Design 3
- **Architecture:** MVVM with `AndroidViewModel`, `StateFlow`, and Kotlin Coroutines/Flow
- **Local Persistence:** Room Database (`2.7.0` with KSP `2.3.5`) — `trackbite_db`
- **Networking & Serialization:** OkHttp (`4.10.0`), Retrofit (`2.12.0`), Moshi (`1.15.2`)
- **Image Loading:** Coil Compose (`2.7.0`)
- **Secrets Management:** Secrets Gradle Plugin (`2.0.1`) reading `.env` / `.env.example`
- **Testing:** JUnit 4, Robolectric (`4.16.1`), Roborazzi (`1.59.0`), Compose UI Test

---

## Project Structure

```text
├── app/
│   ├── build.gradle.kts
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml
│           ├── java/com/example/
│           │   ├── MainActivity.kt                  # App entry point & screen routing
│           │   ├── data/
│           │   │   ├── local/                       # Room database & DAOs
│           │   │   ├── model/                       # Entities & Gemini/offline parsers
│           │   │   └── repository/                  # JournableRepository
│           │   └── ui/
│           │       ├── components/                  # Reusable Compose cards, sheets, dialogs
│           │       ├── screens/                     # App screens (Dashboard, Goals, Summary, etc.)
│           │       ├── theme/                       # Material 3 colors, typography & theme
│           │       └── viewmodel/                   # JournableViewModel & UI state
│           └── res/                                 # Drawables, adaptive launcher icons, strings, XML
├── gradle/
│   └── libs.versions.toml                           # Version catalog
├── build.gradle.kts
├── settings.gradle.kts
├── .env.example
└── metadata.json
```

---

## Getting Started

### Prerequisites

- **Android Studio** (Ladybug or newer recommended) with **JDK 11+**
- **Android SDK** (`compileSdk` 36, `minSdk` 24, `targetSdk` 36)
- *(Optional)* A **Gemini API key** for cloud-based meal analysis

### Setup & Configuration

1. **Clone the repository**
   ```bash
   git clone <your-repository-url>
   cd <repository-folder>
   ```

2. **Configure environment variables (Optional for Gemini AI)**

   Copy `.env.example` to `.env` in the project root and add your Gemini API key:
   ```env
   GEMINI_API_KEY=your_gemini_api_key_here
   ```
   > **Note:** `.env` is ignored by Git (`.gitignore`). If no valid `GEMINI_API_KEY` is provided, TrackBite automatically falls back to its built-in local `SmartNutritionParser` so meal logging continues to work offline.

3. **Build & Run**
   - Open the project in **Android Studio**, let Gradle sync, and run the `app` configuration on an emulator or physical Android device (API 24+).
   - Or build from the command line using Gradle:
     ```bash
     gradle assembleDebug
     ```

### Running Tests

Run local JVM unit and Robolectric tests with:

```bash
gradle :app:testDebugUnitTest
```

---

## App Configuration Highlights

- **Application ID:** `com.aistudio.trackbite.tracker`
- **Minimum SDK:** Android 7.0 (API 24)
- **Target / Compile SDK:** API 36
- **Permissions Used:**
  - `INTERNET` — Used for Gemini API meal analysis requests.
  - `RECORD_AUDIO` — Declared in `AndroidManifest.xml` for voice-input support.

---

## Notes

- Authentication UI (`LoginScreen.kt` and auth state in `JournableViewModel.kt`) is currently hidden by default (`currentScreen` starts on `AppScreen.DASHBOARD` and `showAuthFlow = false` in `DrawerMenu.kt`) while keeping the implementation intact for future activation.

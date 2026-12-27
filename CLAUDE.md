# TrackBite

Personal Android calorie tracker (Kotlin, Jetpack Compose, Room). One module, `app`. Application id `com.aistudio.trackbite.tracker`, code package `com.example`.

## Commands (no Android Studio needed)

The toolchain is in `D:\Android` (`jdk`, `sdk`). `local.properties` points Gradle at the SDK. Set the JDK first:

```powershell
$env:JAVA_HOME = 'D:\Android\jdk\jdk-21.0.13.1+2'
.\gradlew.bat :app:assembleDebug            # app/build/outputs/apk/debug/app-debug.apk
.\gradlew.bat :app:testDebugUnitTest        # all tests, on the PC (Robolectric)
.\gradlew.bat :app:testDebugUnitTest --tests "com.example.MigrationTest"
D:\Android\sdk\platform-tools\adb.exe devices
D:\Android\sdk\platform-tools\adb.exe install -r app\build\outputs\apk\debug\app-debug.apk
```

Emulator for risky tests (close Gradle first, memory is tight): `$env:ANDROID_AVD_HOME='D:\Android\avd'; D:\Android\sdk\emulator\emulator.exe -avd tb`

## Structure

- `MainActivity.kt`: `TrackBiteApp` picks the screen from `viewModel.currentScreen`; Back goes to `AppScreen.parent`
- `ui/viewmodel/JournableViewModel.kt`: all UI state and actions
- `ui/screens`, `ui/components`, `ui/theme`: Compose UI, light design only
- `domain/`: every total, week, streak and goal formula
- `data/local`: Room database, DAOs, `Migrations.kt`; `data/repository`: the only way to the database
- `data/model/ai`: `GeminiAiService` (online) and `SmartNutritionParser` (offline estimates)
- `reminders/`: alarms and notifications; `report/`: PDF and CSV export; `util/`: dates, units, input limits
- `app/schemas`: exported Room schemas, committed

## Rules

- Never uninstall the app from the phone or clear its data without the user's permission. On a signature mismatch, stop and ask.
- Never run `connectedAndroidTest` or `installDebugAndroidTest` against the phone: Gradle uninstalls the app afterwards, which deletes the food log.
- Never use destructive migrations. A schema change needs a new version, a migration, a test in `MigrationTest` and the exported schema.
- The database is the single source of truth. Screens read flows; they do not keep their own copies.
- Dates are stored as `dd MMM yyyy`. Convert only through `AppDates`. Exercise is stored as negative calories.
- Totals come only from `NutritionCalculator`.
- Keep the current UI design. Do not add features the UI does not imply.
- Secrets live in `.env` (ignored by git), never in code. Keep `debug.keystore` safe: updates only install when signed with the same key.
- Never delete, skip or weaken a test to make it pass.
- On the phone, use clearly named test entries and delete only those.
- Record progress in `AUDIT.md` and decisions in `DECISIONS.md`.

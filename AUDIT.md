# TrackBite audit and progress

Resume here if a session is interrupted. Status: `OPEN` → `FIXED` (code written) → `TESTED` (covered by a passing automated test) → `PHONE` (seen working on the phone). `BLOCKED` items carry a reason.

## Phase checklist

- [x] 1. Toolchain (JDK 21, Android SDK 36.1, Gradle wrapper 9.7.1) in `D:\Android`
- [x] 1. Baseline build committed
- [ ] 2. Audit
- [ ] 3. Fixes
- [ ] 4. Automated tests
- [ ] 4. Phone tests
- [ ] 5. Install and report

## Findings

| # | Screen | Feature | Cause | Fix | Status |
|---|---|---|---|---|---|
| 1 | All | Goals and profile reset at every launch | `seedInitialDataIfNeeded` REPLACEs the profile row on start | Insert defaults only when no row exists | OPEN |
| 2 | All | A schema change would wipe all data | `fallbackToDestructiveMigration()` | Real migrations 1/2/3 → 4; destructive fallback removed | OPEN |
| 3 | All | "Today" is wrong after midnight | Date computed once when the ViewModel is created | Observable today, refreshed while visible and on resume | OPEN |
| 4 | All | System Back closes the app from any screen | No back handling | Back returns to the parent screen; closes calendar and drawer first | OPEN |
| 5 | All | Typed text is invisible when the phone is in dark mode | Dark theme colours on hardcoded white screens | Always use the light design | OPEN |
| 6 | All | Crash risk on Android 7 (API 24/25) | `java.time` without desugaring, minSdk 24 | Core library desugaring | OPEN |
| 7 | All | Date pickers open on the wrong day east of UTC and return the wrong day west of it | Material pickers use UTC millis; code used the local zone | One UTC conversion helper | OPEN |
| 8 | Dashboard | AI analysis never works | `gemini-1.5-flash` is no longer listed by Google; no key in the project | `gemini-flash-latest`; key from `.env` | OPEN |
| 9 | Dashboard | AI failures are hidden and replaced with made-up numbers | Every error silently falls back; missing fields default to 150 kcal | Strict response parsing; message; "Offline estimate" label on the entry | OPEN |
| 10 | Dashboard | Entry stuck on "Analysing.." if the app is killed | Nothing resumes it | Pending entries are finished on next start | OPEN |
| 11 | Dashboard | "30 min run" = -4500 kcal, "200g rice" = 90,000 kcal | Offline parser treats every number as a count | Units, minutes, km, grams, decimals, fractions | OPEN |
| 12 | Dashboard | "steak" logged as tea, "eggplant" as egg, "prunes" as running | Substring matching | Whole-word matching | OPEN |
| 13 | Dashboard | Percentages under each meal ignore the goals | Hardcoded 2523/316/158/71 | Use the saved goals | OPEN |
| 14 | Dashboard | Food + exercise in one entry are netted off | Food/exercise split by entry total | Split per item in one shared calculator | OPEN |
| 15 | Dashboard | Artificial 1.5-1.8 s wait on each entry | `delay()` for "perception" | Removed | OPEN |
| 16 | Dashboard | Send button stuck on a spinner after an error | Flag not reset on exceptions | `finally` | OPEN |
| 17 | Dashboard | Keyboard covers the input bar | No IME insets | `imePadding`, `adjustResize` | OPEN |
| 18 | Dashboard | Meals not in time order after changing the time | Sorted by row id | Sort by time | OPEN |
| 19 | Dashboard | "No entries" flashes before data loads | Empty list used as loading state | Separate loading state | OPEN |
| 20 | Entry options | Edits made during analysis are overwritten | Final update writes a stale copy | Update only analysis fields on the current row | OPEN |
| 21 | Edit entry | Saving replaces the food items with offline guesses that do not match the totals | Local parser re-run on save | New text re-analyses; changed numbers rescale the items | OPEN |
| 22 | Adjust macros | Food items still show the old numbers | Only totals updated | Items rescaled to the totals | OPEN |
| 23 | Adjust macros | Food/Exercise dropdown does not open | `clickable` on a text field never fires | Tap overlay | OPEN |
| 24 | Adjust macros, Edit | Empty or invalid numbers saved as 0; huge values accepted | No validation | Validation with error text | OPEN |
| 25 | Change date & time | Opens on today instead of the entry's date, so Submit moves the entry | `LocalDate.now()` | Entry's own date | OPEN |
| 26 | Change date & time | Tapping the date/time fields does nothing; future dates allowed | As 23 | Tap overlay; future dates disabled | OPEN |
| 27 | Calendar | Days 1-9 save and read under a different key ("5 Dec" vs "05 Dec") | Day not zero-padded | Shared formatter; existing rows repaired in the migration | OPEN |
| 28 | Calendar | Month/year out of step after "back to today"; future days selectable | Year kept in the composable, month name in the ViewModel | One `YearMonth` in the ViewModel | OPEN |
| 29 | Calendar, weekly, streak | "First day of week" ignored | Monday hardcoded | Shared week calculation | OPEN |
| 30 | Saved entries | Bookmark icons do nothing; no way to remove one | Icons not clickable | Save / remove on tap | OPEN |
| 31 | Saved entries | Recents fill with duplicates; saving twice duplicates | Always inserts | De-duplicate | OPEN |
| 32 | Saved entries | Long list cannot scroll | Plain column above a lazy list | One lazy list | OPEN |
| 33 | Saved entries | Re-logging a meal re-guesses it and loses corrections | Only text is stored | Reuse the last analysed values | OPEN |
| 34 | Daily goals | Opening the screen, clearing a field or typing overwrites goals | Saves on every composition; blanks become 2000 | Save only valid user edits | OPEN |
| 35 | Daily goals | Percentages always show 50/25/25; need not add to 100 | Not stored or validated | Stored; must total 100 | OPEN |
| 36 | Goal calculator | Finishing resets macros to 316/158/71 | Default arguments | Grams from the saved percentages | OPEN |
| 37 | Goal calculator | Recommended weight always "61-74 kg" | Hardcoded | BMI 18.5-24.9 from height; target step moved after height | OPEN |
| 38 | Goal calculator | Pace too low; impossible goals accepted; pace asked for "maintain" | 1000 instead of 1100 kcal/day per kg/week; no checks | 7700 kcal/kg; validation; steps skipped | OPEN |
| 39 | Goal calculator | False claims ("1 million people", "4.8, 100K+ reviews") | Hardcoded | Removed | OPEN |
| 40 | Goal calculator | Target weight lost; weight unit ignored | Not passed on | Saved to the profile; unit respected | OPEN |
| 41 | Weekly summary | "Under budget" counts days with nothing logged, including future days | target × 7 | Only tracked days | OPEN |
| 42 | Streak | Every number is fake | Hardcoded values | Computed from entries and weight logs | OPEN |
| 43 | Dashboard | Streak counter always 0 | Stored constant | Computed | OPEN |
| 44 | Weight | Target always shows 75 | Hardcoded; never reads the profile | Saved target | OPEN |
| 45 | Weight | Week/Month/Year filter does nothing | Not applied | Filters the chart | OPEN |
| 46 | Weight | Chosen time ignored; an old weigh-in becomes the current weight | Timestamp is always "now" | Timestamp from date + time; old rows repaired | OPEN |
| 47 | Weight | Invalid input saved as 70 or 75; decimals dropped; fake 70 kg shown | Defaults | Validation; "--" when empty | OPEN |
| 48 | Weight, streak | Weight unit setting ignored | kg hardcoded | kg/lb conversion | OPEN |
| 49 | Water | Goal setting ignored on the dashboard | `targetCups = 8` | Uses the saved goal | OPEN |
| 50 | Water | Fast taps lost; liquid unit ignored; 0.25 L rounds to 0.3 L | Stale read-then-write; fixed format | Atomic update; L / fl oz | OPEN |
| 51 | Settings | Units, week start, water options lost on restart | In memory only | Stored in the database | OPEN |
| 52 | Settings | "Upgrade to Premium" does nothing | Empty click | Says everything is free | OPEN |
| 53 | Settings | Terms and Privacy links do nothing | Empty click | Shows the text | OPEN |
| 54 | Settings | Weekly report toggle does nothing | Local state | Stored; real weekly notification | OPEN |
| 55 | Reminders | Toggles do nothing and are not saved | Local state | Stored; real notifications; survive reboot | OPEN |
| 56 | Account | Name and email not saved; fake address shown | Local state | Stored; email checked | OPEN |
| 57 | Feedback | Says "Feedback recorded" when nothing was sent | Wrong message | Honest message | OPEN |
| 58 | Export | CSV ignores date range and options; quotes break rows | No filter or escaping | Shared report builder | OPEN |
| 59 | Export | PDF drops everything after 20 meals; options ignored | `take(20)`, one page | Multi-page; options applied | OPEN |
| 60 | Export | "This Week" covers 8 days; From can be after To; date fields not tappable | Wrong preset; no check | Calendar week; validation; tap overlay | OPEN |
| 61 | Forms | Fields hidden behind the keyboard | No scrolling | Scroll + IME padding | OPEN |
| 62 | Manifest | Microphone permission requested but unused | Leftover | Removed | OPEN |
| 63 | Build | Existing tests do not compile or assert template values | References to code that does not exist | Pointed at the real app | OPEN |
| 64 | Code | Unreachable confirmation card and unused state | Never triggered | Removed | OPEN |
| 65 | Login | Hidden on purpose (README) | - | Left as is | FIXED |

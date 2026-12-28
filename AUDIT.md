# TrackBite audit and progress

Resume here if a session is interrupted. Status: `OPEN`, `FIXED` (code checked, not seen running), `TESTED` (passing automated test), `EMULATOR` (seen working on an Android 16 emulator), `PHONE` (seen working on the phone). `BLOCKED` items carry a reason.

## Phase checklist

- [x] 1. Toolchain (JDK 21, Android SDK 36.1, Gradle wrapper 9.7.1) in `D:\Android`
- [x] 1. Baseline build committed
- [x] 2. Audit
- [x] 3. Fixes
- [x] 4. Automated tests (85 pass)
- [x] 4. Emulator tests, including an upgrade from the original app with data
- [ ] 4. Phone tests (blocked: phone not connected)
- [ ] 5. Install (blocked: phone not connected)

## Findings

| # | Screen | Feature | Cause | Fix | Status |
|---|---|---|---|---|---|
| 1 | All | Goals and profile reset at every launch | `seedInitialDataIfNeeded` REPLACEs the profile row on start | Insert defaults only when no row exists | TESTED |
| 2 | All | A schema change would wipe all data | `fallbackToDestructiveMigration()` | Real migrations 1/2/3 → 4; destructive fallback removed | TESTED, EMULATOR |
| 3 | All | "Today" is wrong after midnight | Date computed once when the ViewModel is created | Observable today, refreshed while visible and on resume | TESTED |
| 4 | All | System Back closes the app from any screen | No back handling | Back returns to the parent screen; closes calendar and drawer first | TESTED, EMULATOR |
| 5 | All | Typed text is invisible when the phone is in dark mode | Dark theme colours on hardcoded white screens | Always use the light design | EMULATOR |
| 6 | All | Crash risk on Android 7 (API 24/25) | `java.time` without desugaring, minSdk 24 | Core library desugaring | FIXED (no Android 7 device to try it on) |
| 7 | All | Date pickers open on the wrong day east of UTC and return the wrong day west of it | Material pickers use UTC millis; code used the local zone | One UTC conversion helper | TESTED |
| 8 | Dashboard | AI analysis never works | `gemini-1.5-flash` is no longer listed by Google; no key in the project | `gemini-flash-lite-latest`, then `gemini-4-hydrogen`; key from `.env` | TESTED, EMULATOR (real key) |
| 9 | Dashboard | AI failures are hidden and replaced with made-up numbers | Every error silently falls back; missing fields default to 150 kcal | Strict response parsing; message; "Offline estimate" label on the entry | TESTED, EMULATOR |
| 10 | Dashboard | Entry stuck on "Analysing.." if the app is killed | Nothing resumes it | Pending entries are finished on next start | TESTED |
| 11 | Dashboard | "30 min run" = -4500 kcal, "200g rice" = 90,000 kcal | Offline parser treats every number as a count | Units, minutes, km, grams, decimals, fractions | TESTED, EMULATOR |
| 12 | Dashboard | "steak" logged as tea, "eggplant" as egg, "prunes" as running | Substring matching | Whole-word matching | TESTED |
| 13 | Dashboard | Percentages under each meal ignore the goals | Hardcoded 2523/316/158/71 | Use the saved goals | EMULATOR |
| 14 | Dashboard | Food + exercise in one entry are netted off | Food/exercise split by entry total | Split per item in one shared calculator | TESTED, EMULATOR |
| 15 | Dashboard | Artificial 1.5-1.8 s wait on each entry | `delay()` for "perception" | Removed | FIXED |
| 16 | Dashboard | Send button stuck on a spinner after an error | Flag not reset on exceptions | `finally` | TESTED |
| 17 | Dashboard | Keyboard covers the input bar | No IME insets | `imePadding`, `adjustResize` | EMULATOR |
| 18 | Dashboard | Meals not in time order after changing the time | Sorted by row id | Sort by time | TESTED |
| 19 | Dashboard | "No entries" flashes before data loads | Empty list used as loading state | Separate loading state | FIXED |
| 20 | Entry options | Edits made during analysis are overwritten | Final update writes a stale copy | Update only analysis fields on the current row | TESTED |
| 21 | Edit entry | Saving replaces the food items with offline guesses that do not match the totals | Local parser re-run on save | New text re-analyses; changed numbers rescale the items | TESTED, EMULATOR |
| 22 | Adjust macros | Food items still show the old numbers | Only totals updated | Items rescaled to the totals | TESTED, EMULATOR |
| 23 | Adjust macros | Food/Exercise dropdown does not open | `clickable` on a text field never fires | Tap overlay | TESTED |
| 24 | Adjust macros, Edit | Empty or invalid numbers saved as 0; huge values accepted | No validation | Validation with error text | TESTED, EMULATOR |
| 25 | Change date & time | Opens on today instead of the entry's date, so Submit moves the entry | `LocalDate.now()` | Entry's own date | TESTED, EMULATOR |
| 26 | Change date & time | Tapping the date/time fields does nothing; future dates allowed | As 23 | Tap overlay; future dates disabled | TESTED, EMULATOR |
| 27 | Calendar | Days 1-9 save and read under a different key ("5 Dec" vs "05 Dec") | Day not zero-padded | Shared formatter; existing rows repaired in the migration | TESTED, EMULATOR |
| 28 | Calendar | Month/year out of step after "back to today"; future days selectable | Year kept in the composable, month name in the ViewModel | One `YearMonth` in the ViewModel | TESTED, EMULATOR |
| 29 | Calendar, weekly, streak | "First day of week" ignored | Monday hardcoded | Shared week calculation | TESTED, EMULATOR |
| 30 | Saved entries | Bookmark icons do nothing; no way to remove one | Icons not clickable | Save / remove on tap | TESTED, EMULATOR |
| 31 | Saved entries | Recents fill with duplicates; saving twice duplicates | Always inserts | De-duplicate | TESTED |
| 32 | Saved entries | Long list cannot scroll | Plain column above a lazy list | One lazy list | EMULATOR |
| 33 | Saved entries | Re-logging a meal re-guesses it and loses corrections | Only text is stored | Reuse the last analysed values | TESTED, EMULATOR |
| 34 | Daily goals | Opening the screen, clearing a field or typing overwrites goals | Saves on every composition; blanks become 2000 | Save only valid user edits | TESTED, EMULATOR |
| 35 | Daily goals | Percentages always show 50/25/25; need not add to 100 | Not stored or validated | Stored; must total 100 | TESTED, EMULATOR |
| 36 | Goal calculator | Finishing resets macros to 316/158/71 | Default arguments | Grams from the saved percentages | TESTED, EMULATOR |
| 37 | Goal calculator | Recommended weight always "61-74 kg" | Hardcoded | BMI 18.5-24.9 from height; target step moved after height | TESTED, EMULATOR |
| 38 | Goal calculator | Pace too low; impossible goals accepted; pace asked for "maintain" | 1000 instead of 1100 kcal/day per kg/week; no checks | 7700 kcal/kg; validation; steps skipped | TESTED |
| 39 | Goal calculator | False claims ("1 million people", "4.8, 100K+ reviews") | Hardcoded | Removed | TESTED, EMULATOR |
| 40 | Goal calculator | Target weight lost; weight unit ignored | Not passed on | Saved to the profile; unit respected | TESTED, EMULATOR |
| 41 | Weekly summary | "Under budget" counts days with nothing logged, including future days | target × 7 | Only tracked days | TESTED, EMULATOR |
| 42 | Streak | Every number is fake | Hardcoded values | Computed from entries and weight logs | TESTED, EMULATOR |
| 43 | Dashboard | Streak counter always 0 | Stored constant | Computed | TESTED, EMULATOR |
| 44 | Weight | Target always shows 75 | Hardcoded; never reads the profile | Saved target | TESTED, EMULATOR |
| 45 | Weight | Week/Month/Year filter does nothing | Not applied | Filters the chart | EMULATOR |
| 46 | Weight | Chosen time ignored; an old weigh-in becomes the current weight | Timestamp is always "now" | Timestamp from date + time; old rows repaired | TESTED, EMULATOR |
| 47 | Weight | Invalid input saved as 70 or 75; decimals dropped; fake 70 kg shown | Defaults | Validation; "--" when empty | TESTED, EMULATOR |
| 48 | Weight, streak | Weight unit setting ignored | kg hardcoded | kg/lb conversion | TESTED, EMULATOR |
| 49 | Water | Goal setting ignored on the dashboard | `targetCups = 8` | Uses the saved goal | TESTED, EMULATOR |
| 50 | Water | Fast taps lost; liquid unit ignored; 0.25 L rounds to 0.3 L | Stale read-then-write; fixed format | Atomic update; L / fl oz | TESTED, EMULATOR |
| 51 | Settings | Units, week start, water options lost on restart | In memory only | Stored in the database | TESTED, EMULATOR |
| 52 | Settings | "Upgrade to Premium" does nothing | Empty click | Says everything is free | EMULATOR |
| 53 | Settings | Terms and Privacy links do nothing | Empty click | Shows the text | EMULATOR |
| 54 | Settings | Weekly report toggle does nothing | Local state | Stored; real weekly notification | TESTED |
| 55 | Reminders | Toggles do nothing and are not saved | Local state | Stored; real notifications; survive reboot | TESTED, EMULATOR |
| 56 | Account | Name and email not saved; fake address shown | Local state | Stored; email checked | TESTED, EMULATOR |
| 57 | Feedback | Says "Feedback recorded" when nothing was sent | Wrong message | Honest message | FIXED (sending not tried) |
| 58 | Export | CSV ignores date range and options; quotes break rows | No filter or escaping | Shared report builder | TESTED, EMULATOR |
| 59 | Export | PDF drops everything after 20 meals; options ignored | `take(20)`, one page | Multi-page; options applied | EMULATOR |
| 60 | Export | "This Week" covers 8 days; From can be after To; date fields not tappable | Wrong preset; no check | Calendar week; validation; tap overlay | TESTED, EMULATOR |
| 61 | Forms | Fields hidden behind the keyboard | No scrolling | Scroll + IME padding | EMULATOR |
| 62 | Manifest | Microphone permission requested but unused | Leftover | Removed | FIXED |
| 63 | Build | Existing tests do not compile or assert template values | References to code that does not exist | Pointed at the real app | TESTED |
| 64 | Code | Unreachable confirmation card and unused state | Never triggered | Removed | FIXED |
| 65 | Login | Hidden on purpose (README) | - | Left as is | Left as is |
| 66 | Dashboard | Food box text could lag behind fast typing | Fed by an asynchronous flow | Immediate Compose state | FIXED as a precaution. The doubled letters seen on the emulator came from its simulated typing: Android Settings shows them too |
| 67 | Dashboard | Offline: "I had 2 eggs" counted as 1; "2% milk" as 2 | Amount only read at the start of the text | Amount found anywhere; percentages and times ignored | TESTED, EMULATOR |
| 68 | Weight | Chart labels not level with their grid lines; disabled Save looked active | Different paddings; fixed colour | Aligned; greyed out | EMULATOR |
| 70 | Reminders | Android 11 could deliver a reminder hours late | Inexact alarms have a very wide window there | Exact alarms up to Android 11 | PHONE |
| 69 | Phone | Install and test on the phone | - | Installed on a Vivo V2043 (Android 11) | PHONE |
| 71 | Export | Year cut off in From and To on narrow phones | Wide double margins | Smaller margins and date font | PHONE |

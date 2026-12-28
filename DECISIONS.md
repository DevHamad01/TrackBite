# Decisions

1. **Toolchain.** JDK 21 and the SDK live in `D:\Android`; Gradle is pinned to 9.7.1 with a checksum. JDK 21 is what Robolectric needs for API 36. SDK licences were accepted during installation.
2. **Signing.** The project expects `debug.keystore`, which was missing, so a new one was created. It is not in git. An app already on the phone that was signed with another key cannot be updated by this build.
3. **AI model.** `gemini-1.5-flash` is no longer listed by Google. The app asks the alias `gemini-flash-lite-latest` first and `gemini-4-hydrogen` when that is busy, over its quota or gone. With the real key, Flash-Lite answered every request in 1 to 4 seconds; Hydrogen was good but often overloaded, and `gemini-flash-latest` never answered. The key is sent in a header, not in the URL. The key is still inside the APK, so do not share the APK.
4. **When the AI fails.** The entry is still saved, with an offline estimate, a message and an "Offline estimate" label. Saving an inline edit of such an entry, even unchanged, retries the AI. Without a key there is a label but no message each time.
5. **Repeated meals.** Logging text that was already analysed by the AI or corrected by hand copies those numbers, so corrections stick and it works offline.
6. **One settings row.** Goals, percentages, units, reminders and account details are columns of `user_profile`, not a second storage system.
7. **Database version 4.** Versions 1, 2 and 3 all migrate. Version 2 was never committed, so the migration adds only what is missing. It also repairs dates saved without a leading zero and the time of back-dated weigh-ins.
8. **Weekly budget.** Only days with entries count; otherwise the current week always looks far under budget.
9. **Streak.** Consecutive days with an entry. Today does not break it until it is over.
10. **Future dates** cannot be selected or logged to.
11. **Goal calculator.** 7700 kcal per kg, minimum 1200 kcal. Target weight comes after height because the healthy range depends on height. Invented user counts and ratings were removed.
12. **Reminders** are exact up to Android 11. From Android 12 they are inexact (up to an hour late), because exact alarms need a special permission there. All are off by default, the weekly report included, because Android asks for permission first.
13. **Light design only.** The screens use fixed light colours, so dark mode made text unreadable.
14. **Removed.** The microphone permission, the confirmation card that nothing could open, and unused libraries (Firebase, Retrofit, Coil, logging interceptor). The login screen stays hidden, as the README describes.
15. **Input limits.** 20,000 kcal and 5,000 g per entry, 100 cups, 20 to 500 kg.
16. **Tests.** The three template tests checked code that does not exist (`Greeting`, "My Application"). They now check the real app; the screenshot test draws the calorie card.

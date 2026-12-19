# TaskFlow — Full-Featured Android Todo App

A modern Material 3 Jetpack Compose Todo app with:
- **Magic Natural-Language Quick Add**: Type `"Gym tomorrow 7am !high #health every day"` and watch live chips automatically fill in category, priority, date/time, alarm, and repeat.
- **Continuous Pop-up Alarms**: `AlarmRingingService` rings and vibrates continuously for up to 2 minutes (at least 1+ minute) until you **Cancel**, **Snooze 10 min**, or **Mark Done** from the full-screen pop-up (`AlarmPopupActivity`) or heads-up notification. Includes a **Test Alarm (5s)** option in the `⋮` menu.
- **Date & Time Picker + Presets**: Separate Date and Time pickers plus quick presets (**Today Evening**, **Tomorrow 9 AM**, **Weekend**).
- **Modern Dashboard UI**: Gradient focus card with animated completion ring, overdue/today/alarm stats, segmented status tabs, category filter chips, and expandable inline subtasks.
- **Custom Branding**: Custom vector/Canvas TaskFlow emblem, empty-state illustration, and layered app launcher icon.

## Get Your APK via GitHub Actions

1. Upload/push the extracted files to your GitHub repository (if `.github` is hidden in your file picker, keep your existing `.github/workflows/build-apk.yml` on GitHub).
2. Open the **Actions** tab and wait for **Build Android APK** to complete.
3. Download **TodoApp-debug-apk** under **Artifacts**, unzip it, and install `app-debug.apk`.

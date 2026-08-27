# Umbreon Launcher — Instrumented Test Suite

## How Android Testing Works

There are three types of Android tests. Here's how they differ:

### 1. Unit Tests (already written — `tests/test_apk_structure.py`)

| Aspect | Detail |
|---|---|
| **What** | Verifies APK structure, smali package inventory, manifest contents |
| **How** | Pure Python, stdlib `unittest`, no device needed |
| **Run** | `python3 tests/test_apk_structure.py` |
| **Status** | ✅ 14 tests passing |

These are like unit tests for the *build artifacts* — they prove the stripping was done correctly.

### 2. Instrumented Tests — Espresso (`tests/androidTest/`)

| Aspect | Detail |
|---|---|
| **What** | Verifies UI interactions on a real device or emulator |
| **How** | Java/JUnit, runs inside the Android runtime |
| **Run** | `./gradlew connectedAndroidTest` in Android Studio |
| **Status** | 📝 Written, needs Android Studio to execute |

**Espresso** is the standard Android UI testing framework. It's like Selenium for native Android apps:
- `onView(withId(R.id.x)).perform(click())` — find a view, click it
- `onView(withId(R.id.x)).check(matches(isDisplayed()))` — verify it's visible
- `onData(...).inAdapterView(...).atPosition(0).perform(click())` — click item in a list

### 3. UI Automator (`tests/androidTest/LauncherSystemButtonTest.java`)

| Aspect | Detail |
|---|---|
| **What** | Tests system-level interactions (home, back, recents buttons) |
| **How** | UI Automator — drives the device at the system level, not the app |
| **Run** | Same as Espresso: `./gradlew connectedAndroidTest` |
| **Status** | 📝 Written, needs Android Studio to execute |

UI Automator is needed for Espresso can't do: pressing the system home button, back button, and recent apps button. It interacts with the device's system UI, not just the app under test.

## Files

| File | Purpose |
|---|---|
| `tests/androidTest/AndroidManifest.xml` | Test APK manifest |
| `tests/androidTest/build.gradle` | Test module build config |
| `tests/androidTest/java/com/voxel/launcher3/LauncherEspressoTest.java` | 10 Espresso UI tests |
| `tests/androidTest/java/com/voxel/launcher3/LauncherSystemButtonTest.java` | 6 UI Automator system tests |
| `tests/androidTest/java/com/voxel/launcher3/PosesViewActions.java` | Gesture helper (swipe, long-press) |
| `tests/README_TESTS.md` | Full test plan and manual checklist |

## Test Coverage

### Espresso Tests (LauncherEspressoTest.java)

| Test | What it verifies |
|---|---|
| `testHomeScreenIsDisplayed` | Launcher root view is visible |
| `testWorkspaceIsDisplayed` | Home screen workspace is visible |
| `testHotseatIsDisplayed` | Bottom dock is visible |
| `testSwipeUpOpensAppDrawer` | Swipe up opens app drawer |
| `testAppDrawerContainsApps` | AllAppsFragment is in the drawer |
| `testSettingsActivityOpens` | Settings opens from overview panel |
| `testFolderOpens` | Folder icon tap opens folder |
| `testSearchIsAccessible` | Search layout is part of launcher |
| `testOverviewPanelButtonsExist` | Wallpapers/Widgets/Settings buttons exist |

### UI Automator Tests (LauncherSystemButtonTest.java)

| Test | What it verifies |
|---|---|
| `testHomeButtonReturnsToLauncher` | Home button returns to launcher from any app |
| `testBackButtonFromLauncherDoesNothing` | Back button at home screen root does nothing |
| `testRecentAppsShowsNonLauncherApps` | Recents screen shows other apps |
| `testLauncherSurvivesRecentsNavigation` | Launcher survives recents → home cycle |
| `testLauncherNotInRecents` | Launcher doesn't appear in recents (excludeFromRecents=true) |
| `testLauncherSurvivesAppSwitching` | Launcher survives app switching cycle |

## Running the Tests

### Prerequisites

1. Install Android Studio from [developer.android.com/studio](https://developer.android.com/studio)
2. Create an AVD: Pixel 6, Android 14, x86_64
3. Boot the emulator
4. Install the APK: `adb install Umbreon-Launcher-Stripped.apk`
5. Set as default launcher: long-press home → Home settings → "Set as default" → "Always"

### Run

```bash
# In Android Studio, open the project and run:
# View → Tool Windows → Gradle → app → Tasks → connectedAndroidTest

# Or from terminal:
./gradlew connectedAndroidTest

# Run only Espresso tests:
./gradlew connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=\
  com.voxel.launcher3.LauncherEspressoTest

# Run only UI Automator tests:
./gradlew connectedAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=\
  com.voxel.launcher3.LauncherSystemButtonTest
```

### What the tests need from the app

The test APK references these view IDs from the launcher layout:
- `R.id.launcher` — root CoordinatorLayout
- `R.id.workspace` — home screen workspace
- `R.id.hotseat` — bottom dock
- `R.id.all_apps_container` — app drawer container
- `R.id.all_apps_fragment` — app drawer fragment
- `R.id.settings_button` — settings button in overview panel
- `R.id.wallpaper_button` — wallpapers button
- `R.id.widget_button` — widgets button
- `R.id.folder_icon_name` — folder icon label
- `R.id.search_layout` — search bar container
- `R.id.root` — settings activity root view

These are all defined in `res/layout/launcher.xml` and `res/layout/overview_panel.xml`.

## Manual Smoke Test Checklist

Run these on the emulator after installing:

- [ ] APK installs without errors
- [ ] Launcher icon appears in app drawer
- [ ] Tapping launcher icon shows home screen (time, wallpaper, icons visible)
- [ ] Set as default: long-press home → Home settings → "Set as default" → works
- [ ] Home button returns to launcher from any app
- [ ] Back button from launcher does nothing (already at root)
- [ ] Swipe up: app drawer opens with all apps
- [ ] App drawer search: type "Chrome" → Chrome appears
- [ ] Tap Chrome → opens Chrome
- [ ] Home button from Chrome → returns to launcher
- [ ] Recent apps: shows Chrome and launcher
- [ ] Long-press on app icon → shortcut popup appears
- [ ] Long-press on empty home screen → overview panel (Wallpapers/Widgets/Settings) appears
- [ ] Settings button in overview → settings opens
- [ ] Settings: navigate back → returns to launcher
- [ ] Tap an app icon on home screen → opens app
- [ ] Drag app icon to home screen → icon appears
- [ ] Drag app icon to remove target → icon removed
- [ ] Open folder on home screen → folder opens
- [ ] Close folder → returns to home screen
- [ ] Power off → device turns off
- [ ] Power on → launcher appears
- [ ] Uninstall APK → cleanly removes, home screen reverts to default
- [ ] No crashes in logcat during any of the above
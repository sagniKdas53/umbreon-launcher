# Umbreon

A minimal Android home screen, built to be the launcher on a phone you actually use.

No advertisements, no sponsored apps, no "discover" feed, no analytics, no account. Not as a
setting you switch off — the app holds **no network permission at all**, so there is nothing for it
to send anywhere and nothing for it to fetch.

## What it does

- **Home screen** — clock and date over your wallpaper, an optional dock of favourites, and app
  widgets if you want them.
- **App drawer** — swipe up (or down) anywhere on the home screen. Alphabetical grid, with a search
  box that ranks by exact match, prefix, word start, initials (`gm` finds Google Maps), substring
  and finally a loose subsequence, so `clndr` still finds Calendar. Press enter to open the top hit.
- **Widgets** — add, reorder, resize and remove home-screen widgets, including ones that need the
  system bind dialog or their own configuration screen.
- **Long-press an app** — its app shortcuts, pin to dock, hide from drawer, app info, uninstall.
- **Work profile** — apps from a work profile appear with their badge and launch correctly.
- **Icons** — adaptive icons re-masked to the shape you choose (system, circle, rounded, square),
  Android 13 themed (monochrome) icons, and legacy icons normalised onto a plate of their own
  dominant colour so the grid stays even.
- **Themes** — light, dark, or true black for OLED panels, with Material You colours from your
  wallpaper on Android 12+.
- **Backup** — export and restore your settings as a JSON file through the system file picker.

Everything runs in one activity with no background services and no scheduled work: when you are not
looking at the launcher, it is not doing anything.

## What is deliberately absent

| | |
|---|---|
| Network access | The manifest strips `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` and `AD_ID` with `tools:node="remove"`, and `./gradlew verifyNoNetworkPermission` fails the build if any dependency ever adds one back. |
| Runtime permissions | None are requested. The only manifest permission is `BIND_APPWIDGET`, which Android requires of any app that hosts widgets. |
| Trackers | No analytics, crash reporting, or advertising SDKs. The dependency list is AndroidX plus Kotlin coroutines. |
| Dependency metadata | `dependenciesInfo` is disabled, so the APK carries no Google-signed dependency blob. |
| Bloat | R8 in full mode with resource shrinking on release builds; no `QUERY_ALL_PACKAGES`, only a `<queries>` entry for launchable activities. |

## Known limitations

- **Pinned shortcuts and widgets from other apps** ("add to home screen" inside Chrome, Contacts,
  and similar) are not accepted yet. Umbreon has no free-form icon grid to put them on, and
  half-supporting the pin request would be worse than declining it. Add widgets from the launcher's
  own picker instead: long-press the home screen → Widgets.
- **The home screen is a fixed layout**, not a draggable grid: clock, a vertical stack of widgets,
  and a dock. This is deliberate — it is what keeps the launcher small and predictable.
- **No icon packs.** Icon shape, size and themed icons are configurable; third-party icon packs are
  not read.
- **Work-profile pins and hidden apps do not survive a move to another device.** An app is
  identified by its component plus the serial number of the profile it lives in, and that serial is
  assigned by the device that created the profile. Personal-profile entries come through a backup
  restore, a device transfer or a JSON import intact, because the primary user is serial 0
  everywhere; a work-profile entry restored onto a device whose work profile was given a different
  serial simply will not match, and is dropped. Re-pin and re-hide those by hand after a move.
  Fixing this properly needs a profile identity that is portable between devices, which a serial is
  not.

## Requirements

- Android 8.0 (API 26) or newer, including Android 15 and 16.
- Targets API 35, with edge-to-edge, predictive back, adaptive and themed icons, and
  per-profile app loading all handled explicitly rather than left to compatibility modes.

### Toolchain

Pinned to Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Gradle 8.11.1 and `compileSdk` 35 — the
combination this repository is built and verified against in CI. To move to a newer platform,
raise `agp`, `kotlin` and `composeBom` in `gradle/libs.versions.toml` together with `compileSdk`
and `targetSdk` in `app/build.gradle.kts`; AGP 9 also renames the `kotlinOptions` block to
`compilerOptions`.

## Building

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease      # minified; unsigned unless you configure signing
./gradlew testDebugUnitTest lintRelease verifyNoNetworkPermission
```

The debug build installs alongside a release build (its application id ends in `.debug`).

### Signing your own release build

Release builds are unsigned unless you provide a keystore. Create one once:

```bash
keytool -genkey -v -keystore umbreon.jks -alias umbreon \
  -keyalg RSA -keysize 4096 -validity 10000
```

Then either write a `keystore.properties` in the repository root (it is git-ignored):

```properties
storeFile=/absolute/path/to/umbreon.jks
storePassword=…
keyAlias=umbreon
keyPassword=…
```

…or set `UMBREON_STORE_FILE`, `UMBREON_STORE_PASSWORD`, `UMBREON_KEY_ALIAS` and
`UMBREON_KEY_PASSWORD` in the environment. `./gradlew assembleRelease` then produces an installable
APK.

CI builds both variants on every push and uploads them as workflow artifacts; the release APK from
CI is signed only if the four secrets above are configured on the repository.

## Installing

The debug build is signed with the local debug key, so it installs as it comes out of the box. It
carries the `.debug` application id suffix and sits alongside a release install rather than
replacing it.

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

A release build is installable only once signing is configured as described above. Without it
`assembleRelease` leaves `app-release-unsigned.apk`, which Android refuses to install.

```bash
./gradlew assembleRelease
adb install -r app/build/outputs/apk/release/app-release.apk
```

Press home once and choose Umbreon, or open **Settings → Default launcher** from inside the app.

## Layout

```
app/src/main/java/io/github/sagnikdas53/umbreon/
├── UmbreonApp.kt          application singletons
├── HomeActivity.kt        the single activity
├── data/
│   ├── AppEntry.kt        launchable activity + its profile
│   ├── AppRepository.kt   live app list across profiles
│   ├── AppSearch.kt       search ranking (pure Kotlin, unit tested)
│   ├── IconCache.kt       icon rendering, masking and caching
│   ├── LauncherActions.kt launching, app info, uninstall, shortcuts
│   └── Settings.kt        preferences, favourites, hidden apps, widgets
├── widget/                AppWidgetHost lifecycle and the bind/configure flow
└── ui/                    Compose screens
```

## Licence

MIT — see [LICENSE](LICENSE).

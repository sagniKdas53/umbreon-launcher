# Umbreon

A minimal Android home screen, built to be the launcher on a phone you actually use.

No advertisements, no sponsored apps, no "discover" feed, no analytics, no account. Not as a
setting you switch off — the app holds **no network permission at all**, so there is nothing for it
to send anywhere and nothing for it to fetch.

## What it does

- **Home screen** — clock and date over your wallpaper, pages of apps and widgets on a grid you
  set the size of, and an optional dock of favourites. Long-press and drag an app out of the drawer
  to put it on home; long-press and drag anything on home to move it, to another page at the edge,
  onto the dock, or onto Remove.
- **App drawer** — swipe up (or down) anywhere on the home screen. Alphabetical grid or list, with
  an optional letter index and a "frequently used" row (opt-in, counted on the device only). The
  search box ranks by exact match, prefix, word start, initials (`gm` finds Google Maps), substring
  and finally a loose subsequence, so `clndr` still finds Calendar. It can also search hidden apps,
  pinned shortcuts, actions inside apps (the shortcuts apps publish, such as "New tab" or
  "Compose"), system settings pages, a built-in calculator, phone numbers (opened in the dialer,
  never called directly) and, if you grant the permission, your contacts. There is no web search:
  nothing you type leaves the phone.
- **Gestures** — swipes in all four directions, two-finger swipes, pinches, double tap and the
  home button can each open the drawer, search, notifications, quick settings, recent apps, lock
  the screen or launch an app.
- **Dock folders** — group apps into folders on the dock, with a choice of folder shape.
- **Notification badges** — dots or counts on icons, with notification previews in the long-press
  menu (opt-in; read in memory only, never stored).
- **Icon packs** — any ADW/Nova-style icon pack, plus a per-app icon and name override.
- **Pinned shortcuts and widgets** — "add to home screen" from other apps is accepted; pinned
  shortcuts show up in the drawer and in search.
- **Widgets** — a picker grouped by app, with previews and sizes in cells. New widgets take the
  size they ask for; long-press one to move it, or release to resize it by its edges. Ones that
  need the system bind dialog or their own configuration screen work too.
- **Long-press an app** — its app shortcuts, pin to dock, hide from drawer, app info, uninstall.
- **Locked hidden apps** — optionally, hidden apps only show (in search or in settings) after your
  fingerprint, face or screen-lock PIN, through Android's own prompt. They lock again as soon as
  you leave the home screen. While the lock is on, hidden apps also stay off the dock.
- **Work profile** — apps from a work profile appear with their badge and launch correctly.
- **Private Space** (Android 15+) — its own container at the end of the drawer, with lock, unlock
  and install buttons, or tucked away so it only appears when you search for "private". While
  it is locked its apps are not listed or searchable at all, and launches from it are never
  counted.
- **Icons** — adaptive icons re-masked to the shape you choose (system, circle, rounded, square),
  Android 13 themed (monochrome) icons, and legacy icons normalised onto a plate of their own
  dominant colour so the grid stays even.
- **Themes** — light, dark, or true black for OLED panels, with Material You colours from your
  wallpaper on Android 12+.
- **Backup** — pick a folder once and Umbreon writes `umbreon-backup.json` there, by hand or
  automatically a few seconds after any change. You can also export and import a JSON file
  anywhere through the system file picker. Android's own cloud backup is switched off, so the file
  you choose is the only copy. Icons you made from a picture, and a wallpaper set from your photos,
  are kept apart from the JSON: export them as a zip from Settings and import it after the settings.

Everything runs in one activity with no scheduled work. The only services are the optional
notification listener (for badges) and the optional accessibility service (for the lock-screen,
notifications and recents gestures), and both do nothing unless you turn them on.

## What is deliberately absent

| | |
|---|---|
| Network access | The manifest strips `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` and `AD_ID` with `tools:node="remove"`, and `./gradlew verifyNoNetworkPermission` fails the build if any dependency ever adds one back. |
| Permissions | `BIND_APPWIDGET`, which Android requires of any app that hosts widgets, `READ_CONTACTS`, which is requested only when you turn on contact search, `USE_BIOMETRIC`, which lets the optional hidden-apps lock show Android's own fingerprint/PIN prompt (Umbreon only learns whether it succeeded), `ACCESS_HIDDEN_PROFILES`, which Android 15 requires before the default home app may show Private Space, `REQUEST_DELETE_PACKAGES`, which lets Uninstall in an app's menu open Android's own uninstall confirmation, and `SET_WALLPAPER`, used only by Wallpaper from your photos. The build fails if any other permission appears. The notification listener and accessibility service are each enabled by you in system settings, and the accessibility service only performs global actions (lock, notifications, quick settings, recents); it reads no screen content. |
| Cloud backup | `allowBackup` is off and the extraction rules exclude everything. Backups are only the file you write yourself. |
| Trackers | No analytics, crash reporting, or advertising SDKs. The dependency list is AndroidX plus Kotlin coroutines. |
| Dependency metadata | `dependenciesInfo` is disabled, so the APK carries no Google-signed dependency blob. |
| Bloat | R8 in full mode with resource shrinking on release builds; no `QUERY_ALL_PACKAGES`, only a `<queries>` entry for launchable activities. |

## Known limitations

- **Pinned shortcuts live in the drawer**, not on the home grid. Pinned widgets go onto the first
  page with room.
- **The clock stays above the grid** on every page; it is not a movable item.
- **App animations apply when opening apps.** On Android 14 and newer, going back home from
  another app is a cross-task transition that the system animates itself, so the Fade and None
  choices may not change it there.
- **Work-profile pins and hidden apps do not survive a move to another device.** An app is
  identified by its component plus the serial number of the profile it lives in, and that serial is
  assigned by the device that created the profile. Personal-profile entries come through a backup
  JSON import intact, because the primary user is serial 0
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

CI builds both variants on every push and uploads them as workflow artifacts. Those release APKs
are always unsigned: the signing key is only ever used by the release workflow.

### Publishing a release

`.github/workflows/release.yml` runs when a tag such as `v1.0.0` is pushed. The tag must match
`versionName`. It restores the keystore from repository secrets, builds and verifies a signed APK
(with `apksigner` and a check that the packaged manifest has no `INTERNET`), and publishes it with
its SHA-256 as a GitHub release, using `.github/release-notes.md` as the notes. It refuses to
publish an unsigned build. Add these secrets once under **Settings → Secrets and variables →
Actions**:

| Secret | Value |
|---|---|
| `UMBREON_KEYSTORE_BASE64` | `base64 -w0 umbreon.jks` (on macOS: `base64 -i umbreon.jks`) |
| `UMBREON_STORE_PASSWORD` | keystore password |
| `UMBREON_KEY_ALIAS` | key alias, e.g. `umbreon` |
| `UMBREON_KEY_PASSWORD` | key password |
| `PLAY_SERVICE_ACCOUNT_JSON` | optional: Play upload key, see [docs/play-store.md](docs/play-store.md) |

The same run builds a signed App Bundle. With `PLAY_SERVICE_ACCOUNT_JSON` set, it uploads that
bundle to a Google Play testing track after the GitHub release; [docs/play-store.md](docs/play-store.md)
has the one-time Play Console setup. The privacy policy Play links to is
[docs/privacy-policy.md](docs/privacy-policy.md).

Keep `umbreon.jks` and its passwords backed up somewhere safe and never commit them. Every future
update must be signed with the same key, or Android will refuse to install it over the old one.

Running the Release workflow by hand from the Actions tab builds the same signed APK without
publishing anything and attaches it to the run. To keep the release installable on certified phones
once Google's developer verification rolls out (from January 2027), register the package name and
this key as described in [docs/developer-verification.md](docs/developer-verification.md).

## Installing

In India, Play Protect blocks installing Umbreon from a browser or file manager because it asks for
notification access and accessibility. Installing with `adb` is not affected; see
[docs/developer-verification.md](docs/developer-verification.md#1-install-over-adb-for-now).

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

### Phone and tablet quirks

Umbreon is one universal APK with no native code, so it runs on any ABI (arm64-v8a, armeabi-v7a,
x86) from Android 8.0 up, phones and tablets alike. On tablets and in landscape the drawer grid and
dock keep phone-sized cells and centre themselves instead of stretching.

- **Xiaomi / Redmi / Poco (MIUI, HyperOS)** — set it under **Settings → Apps → Default apps → Home
  screen** (MIUI: **Settings → Apps → Manage apps → ⋮ → Default apps**). Older MIUI releases switch
  off full-screen gestures while a third-party launcher is the default, so use the navigation
  buttons there. For notification badges and the lock/recents gestures, set Umbreon's battery
  saver to **No restrictions** and allow **Autostart**, or MIUI may stop the listener and
  accessibility service in the background.
- **Samsung (One UI)** — **Settings → Apps → Choose default apps → Home app**. If gesture
  navigation hides the recents animation, that is One UI's own behaviour with third-party
  launchers.
- **Vivo (Funtouch OS, Origin OS)** — **Settings → Apps → Default apps → Launcher** (on some
  releases **Settings → More settings → Applications → Default apps**). Allow background running
  for Umbreon in **i Manager** if badges stop updating.

## Layout

```
app/src/main/java/io/github/sagnikdas53/umbreon/
├── UmbreonApp.kt          application singletons
├── HomeActivity.kt        the single activity
├── data/
│   ├── AppEntry.kt        launchable activity + its profile
│   ├── AppRepository.kt   live app list across profiles
│   ├── AppSearch.kt       search ranking (pure Kotlin, unit tested)
│   ├── Calculator.kt      the search box's calculator
│   ├── SearchExtras.kt    settings pages and contacts in search
│   ├── Gestures.kt        gesture bindings
│   ├── IconPacks.kt       icon pack parsing
│   ├── IconCache.kt       icon rendering, masking and caching
│   ├── Folders.kt         dock folders
│   ├── PinnedShortcuts.kt shortcuts pinned by other apps
│   ├── FileBackup.kt      backups to a folder you pick
│   ├── UsageStore.kt      on-device launch counts (opt-in)
│   ├── LauncherActions.kt launching, app info, uninstall, shortcuts
│   └── Settings.kt        preferences, favourites, hidden apps, widgets
├── system/                notification badges and the accessibility service
├── widget/                AppWidgetHost lifecycle and the bind/configure flow
└── ui/                    Compose screens
```

## Licence

MIT — see [LICENSE](LICENSE).

# Umbreon Launcher

A de-bloated build of the **Evie Launcher** (`is.shortcut`, v2.14.8-11, by Voxel
Inc.) for sideloading onto a modern Android phone. The ad SDKs, crash reporter
and analytics upload are removed from the bytecode; the news feed is disabled at
both ends; and the packaging problems that make the stock APK awkward to install
in 2026 are fixed.

Everything here is rebuilt from `apk_contents/` by `tools/build.sh`, and the
result is checked by a verifier that refuses to ship an APK with a broken
reference in it.

```
tools/build.sh          # decompile -> strip -> patch -> rebuild -> sign -> verify
python3 -m unittest discover -s tests
```

## What is actually removed

These classes are **deleted from the dex**. Nothing in the surviving code
references them -- that is enforced, not asserted; see *How the strip is kept
safe* below.

| Removed | Classes | Why |
|---|---:|---|
| `com/google/android/gms/internal/ads/` | 1,560 | AdMob's obfuscated runtime -- 15 MB of smali, the single biggest chunk |
| `com/google/android/gms/ads/{internal,formats,mediation}/` | ~200 | AdMob's public surface |
| `com/google/ads/mediation/` | 34 | AdMob mediation adapters |
| `com/google/android/gms/measurement/` + `internal/measurement/` | 381 | Firebase Analytics |
| `com/crashlytics/android/` | 226 | Crashlytics |
| `io/fabric/sdk/android/` | 150 | Fabric, and its own HTTP stack |
| `com/google/firebase/{iid,analytics}/` | ~40 | FCM registration, analytics bridge |

**2,767 classes deleted. `classes.dex` + `classes2.dex` go from 10,651,552 to
8,012,568 bytes -- 2.64 MB, 24.8% smaller.** Class count drops 10,785 -> 8,018.

Three behaviours are switched off by replacing a method body, because the code
that does them is code we keep:

- `AnalyticsHandler.uploadLogs()` -- the POST that ships the event database to
  Evie's servers. Nothing the launcher records leaves the phone.
- `AnalyticsHandler.saveLogToDatabase()` -- so nothing is recorded in the first
  place, rather than merely queued forever.
- `AnalyticsHandler.lambda$loadDeviceInfo$1()` -- read of the Google advertising
  ID.

And six small classes are replaced by no-op **shims** that keep their original
names (`Crashlytics`, `Crashlytics$Builder`, `CrashlyticsCore`,
`CrashlyticsCore$Builder`, `Fabric`, `Kit`). 33 launcher classes call
`Crashlytics.logException(e)` from catch blocks; shimming the class instead of
editing 33 call sites keeps the diff against Evie's own code at zero. `Fabric`
matters more than it looks: `Fabric.with()` reaches `FabricKitsFinder`, which
names `AdView`, and that one edge was what made all 15 MB of AdMob reachable.

## What is disabled but still in the APK

The news feed -- the pane you get by swiping right on the home screen -- is
**unreachable**, but its classes are still in the dex:

| Still present | Classes |
|---|---:|
| `com/evie/sidescreen/` | 815 |
| `com/google/android/exoplayer2/` | 634 |
| `com/aol/` (AOL One video player) | 380 |
| `com/google/android/youtube/player/` | 76 |
| `com/google/firebase/messaging/` | 8 |
| `com/google/android/gms/ads/identifier/` | 6 |

Two things make it dead code:

1. **The manifest no longer declares any of it.** All eight feed activities, the
   FCM listener and token service, the YouTube warmer service, `AdActivity`,
   `FirebaseInitProvider`, `CrashlyticsInitProvider`, the three
   `AppMeasurement*` components and the AOL `TargetUrlActivity` are gone, along
   with the `com.google.android.c2dm.permission.RECEIVE` push permission. Android
   cannot start a component it cannot see, so no feed service wakes on boot and
   no "breaking news" notification can arrive.
2. **`Launcher.hasCustomContentToLeft()` returns false.** That is the launcher's
   own feature flag for the page left of home, and the only caller of
   `populateCustomContentContainer()`. The pane is never built. Swiping right
   just runs out of screens.

**Why not delete it too.** The feed is wired into the app through generated
Dagger code: `DaggerLauncherAppComponent`'s constructor signature takes
`SideScreenContentModule` and `OathPlayerModule`, the `LauncherAppComponent`
interface it implements declares methods returning `TileSettings`,
`PlayerBuilderRequestor` and `exoplayer2.Cache`, and its injector map holds
`const-class` entries for every feed activity -- resolved eagerly at startup.
Cutting that out means hand-rewriting about forty generated classes whose
failure mode is a launcher that force-closes on boot, and static verification
cannot catch a half-initialised object graph. On a phone you actually use, 14 MB
of inert bytecode is a better trade than that risk. It is a deliberate stopping
point, not an oversight.

## What was fixed for modern Android

| Fix | Why it matters |
|---|---|
| `<compatible-screens>` removed | The stock manifest declares support for density 560 only. That is an install-time filter -- on a phone of any other density you get "not compatible with your device". |
| `resources.arsc` stored uncompressed and 4-byte aligned | Android 11+ rejects a compressed resource table for apps targeting API 30+, and mmaps it in place when it is uncompressed. The stock APK deflates it. |
| All 320 PNG entries stored and aligned | Same reason: mapped rather than inflated on every access. |
| API keys removed | The stock manifest carries Voxel's Crashlytics, Google Maps, MapQuest and Facebook app keys. They configure things that no longer exist, and they are somebody else's credentials. |
| `READ_PHONE_STATE` dropped | Its only consumer was the analytics device-info collector. |
| Play install-referrer permission dropped | Attribution signal, nothing else used it. |

The APK is **larger on disk** than the previous build in this repo (7.95 MB vs
6.95 MB) despite carrying 2.64 MB less bytecode. That is the uncompressed
resource table (+1.14 MB) and stored PNGs (+0.19 MB). It is the right trade:
those bytes are mapped, not loaded.

## How the strip is kept safe

Deleting bytecode from an app you have no source for is easy. The failure mode
is a `NoClassDefFoundError` three screens in, on a path you never tested. So the
strip does not decide what to delete by pattern-matching package names:

1. Seed a candidate set from the bloat package list.
2. Shrink it to a fixpoint -- anything a class we keep still names comes back
   out, and so does everything that class needs, transitively.

What survives that is a **closed subgraph**: deleting it cannot leave a dangling
type reference, by construction. Whatever gets pulled back out is reported as
the "boundary", which is how the shim and stub list above was derived.

Then `tools/verify_dex.py` reads the finished APK back and resolves every type
and method reference in it against the classes the APK defines, comparing
against the stock APK so only *new* breakage counts. This is not decoration --
it caught a real bug during this build. D8 names desugared lambdas
`-$$Lambda$SideScreenView$A8gEL...`, the reference regex allowed only word
characters, and the strip deleted 197 lambda classes that surviving code still
called. The APK looked fine. The verifier did not.

## Known limitations

Read this part before installing.

- **32-bit native libraries only.** The APK ships `lib/armeabi-v7a/` (Fresco's
  image pipeline and duktape) and no `arm64-v8a`. On a phone with no 32-bit
  support at all -- Pixel 7 and later, some other recent flagships -- installing
  fails with `INSTALL_FAILED_NO_MATCHING_ABIS`. Rebuilding these needs the
  original C sources, which are not in the APK. Every device that still has a
  32-bit runtime is fine.
- **`targetSdk` is 28.** Android runs it in compatibility mode. Raising it is
  not a manifest edit: API 31+ requires `android:exported` on every component
  with an intent filter, mutability flags on every `PendingIntent`, and scoped
  storage behaviour the launcher's wallpaper picker does not have.
- **v1 (JAR) signature only** in the committed APK, because this build ran
  without the Android build-tools. That is accepted on every Android version for
  an app targeting API 28 -- the v2-or-higher rule introduced in Android 11
  applies to apps targeting API 30+. `tools/build.sh` produces v1+v2+v3
  automatically if `apksigner` is on your PATH.
- **`screenOrientation="portrait"` is left alone** on all 12 activities. Evie
  was designed portrait-only; flipping the flag blind would produce layouts I
  cannot test here.
- The signing key is committed as `umbreon-release.jks` (password `umbreon`) so
  that a rebuild installs *over* your existing copy instead of forcing an
  uninstall and losing your home screen layout. Anyone with this repo can
  therefore sign an APK that upgrades over yours. If that bothers you, delete it
  and let `tools/build.sh` generate your own -- just keep it somewhere safe
  afterwards.

## Installing

1. Copy `Umbreon-Launcher.apk` to the phone.
2. **Settings -> Apps -> Special access -> Install unknown apps**, and allow
   whichever app you are opening it from.
3. Open the APK, install, press Home, pick **Umbreon Launcher**, choose Always.

Self-signed, so it will never come from the Play Store. To go back, install any
other launcher and pick it at the Home prompt.

Smoke test it before you rely on it -- `BUILD.md` has the `adb` commands.

## Repository layout

| Path | What |
|---|---|
| `apk_contents/` | The stock Evie APK, unpacked. The only source of truth; everything else is derived. |
| `tools/` | The build. See `BUILD.md`. |
| `tools/shims/` | Hand-written replacement classes, with a comment each explaining why. |
| `tests/` | 29 tests: the strip algorithm on synthetic trees, plus assertions against the built APK. |
| `Umbreon-Launcher.apk` | The build. |
| `umbreon-release.jks` | Signing key (see above). |

An earlier version of this repo also committed `apktool_output/`, `fresh_apk/`
and `jadx_output/` -- 165 MB of intermediates from a hand-run strip that no
longer matched the shipped APK. They are regenerable (`BUILD.md` says how) and
are in git history if you want them back.

## Attribution

This is a modified build of the Evie Launcher, © Voxel Inc. Evie was withdrawn
from the Play Store; this repository redistributes a modified copy of it without
the original authors' permission, which is a thing to be aware of before putting
it anywhere public. Personal use, at your own risk.

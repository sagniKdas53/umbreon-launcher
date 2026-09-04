# Umbreon Launcher

A de-bloated build of the **Evie Launcher** (`is.shortcut`, v2.14.8-11, by Voxel Inc.) with the news feed, ad SDKs, and crash reporters removed. The result is a smaller, quieter launcher that keeps the core Launcher3 home screen, app drawer, search, wallpapers, settings, and icon packs.

## What was actually stripped

The smali in `apktool_output/smali/` and `apktool_output/smali_classes2/` was edited to remove the following packages. The case study under `.hermes/skills/.../evie-apk-case-study.md` has the full audit, but the removed packages are:

| Package | Notes |
|---|---|
| `com/evie/sidescreen/` and `com/voxel/simplesearchlauncher/sidescreen/` | News feed (the right-swipe pane) |
| `com/google/android/gms/ads/` and `.../ads/lite/` | Google AdMob |
| `com/aol/...` (vtap / oneSDK) | AOL One ad SDK |
| `com/unity3d/ads/`, `com/vungle/` | Unity & Vungle ad SDKs |
| `com/crashlytics/`, `io/fabric/` | Crashlytics / Fabric crash reporting |
| `com/linkedin/` | LinkedIn URL detector |
| `com/google/android/youtube/` | YouTube player service |

The DEX is then rebuilt from this stripped smali tree via `apktool b` and re-signed.

## Measured effect

| Metric | Original (Evie) | Stripped (Umbreon) | Δ |
|---|---|---|---|
| `classes.dex` raw size | 9,097,316 B | 7,673,808 B | **−1.42 MB (−15.6%)** |
| `classes2.dex` raw size | 1,554,236 B | 1,439,128 B | −115 KB (−7.4%) |
| Total APK size | ~6.99 MB | ~6.63 MB | ~−0.4 MB |
| Class count (TYPE_ID table) | 8,782 | 8,782 | 0 (stubs remain) |
| `com/.../sidescreen/` classes | 66 | 11 | −55 (stubs only) |
| `com/crashlytics/` classes | 4 | 4 | 0 (stub classes remain; bodies are no-op) |

**Class count is misleading here.** The stripping happens at the smali/method level — the *class definitions* in the DEX type table still reference the package names (so cross-references in `AndroidManifest.xml`, resource lookups, and any stub classes we left behind still resolve). What disappears is the actual bytecode for the ad/crash/news classes. The 1.4 MB DEX reduction is the honest measurement.

## Files in this repo

| File | What it is |
|---|---|
| `Evie-modern-unsigned.apk` | The original Evie APK, unchanged |
| `Umbreon-Launcher.apk` | First stripped + signed build (same dex as `-v2`, stored with zip deflate) |
| `Umbreon-Launcher-v2.apk` | Re-zipped stripped build (same dex, slightly different compression) — **this is the canonical download** |
| `Umbreon-Launcher-Stripped.apk` | Another re-zip of the same stripped dex |
| `release-key.jks` | The self-signed keystore used to sign all three Umbreon APKs |
| `apk_contents/` | The raw Evie APK contents (the ORIGINAL dex, manifest, resources — pre-strip) |
| `apktool_output/` | Full apktool decompilation. `smali/` + `smali_classes2/` are the **stripped** smali; `build/apk/` contains the rebuilt stripped dex. |
| `fresh_apk/` | Unsigned stripped APK (output of `apktool b`, before signing) |
| `jadx_output/` | jadx Java-source decompilation of the original (for reference reading) |
| `tests/` | 14 stdlib unit tests (`tests/test_apk_structure.py`) + 16 instrumented Espresso/UI Automator tests under `tests/androidTest/` |

## How to install

1. Transfer `Umbreon-Launcher-v2.apk` to your phone (USB, Telegram, etc.)
2. Phone: **Settings → Security → Install unknown apps** for your file manager
3. Open the APK → Install
4. Press Home → pick **Umbreon Launcher** as the default

The APK is self-signed. Play Store will not install it; sideload only.

## How to rebuild from source

See [`BUILD.md`](./BUILD.md) for the full recipe (apktool → baksmali → patch → smali → sign → zipalign).

## What you'll notice

- Swipe right on the home screen → nothing (the news feed is gone)
- No ads anywhere in the launcher
- No "breaking news" push notifications
- Everything else (search, app drawer, wallpaper, settings, icon packs, lock screen) works the same

## Known limitations

These are *not* fixed in any build in this repo:

- `targetSdk` is still 28 (Pie, 2018). Modern Android runs it in compatibility mode.
- `compatible-screens` declaration in the manifest still restricts to density 560; tablets with other densities may need that patched.
- The `screenOrientation="portrait"` locks remain in the manifest (some are smali-patched, some are not).
- The signed APK only supports `armeabi-v7a` — no 64-bit native libs.
- 3 stub classes in `com/voxel/simplesearchlauncher/sidescreen/` remain as harmless dead code (~250 B each).

## License & attribution

This is a reverse-engineered derivative of the Evie Launcher. The original Evie Launcher is © Voxel Inc. and was distributed under terms that I did not preserve during the audit. Use at your own risk; I made this to de-bloat my own phone.

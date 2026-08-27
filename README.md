# Umbreon Launcher — APK Modification & Testing

## Overview

This repository contains the deconstruction, modification, and testing artifacts for a stripped-down version of the "Evie" Android launcher (package: `is.shortcut`, base: `com.voxel.launcher3`).

### Goal
Remove bloat (ad SDKs, crash reporters, news feeds, social integrations) while preserving core launcher functionality.

### Files

| File | Description |
|---|---|
| `Evie-modern-unsigned.apk` | Original unmodified APK (baseline) |
| `Umbreon-Launcher.apk` | Renamed copy of original (no actual rebranding) |
| `Umbreon-Launcher-Stripped.apk` | **Working build** — built from stripped dex, same as original since dex was already stripped at build time |
| `Umbreon-Launcher-v2.apk` | Alternate build variant |
| `release-key.jks` | Self-signed keystore used for signing |
| `apk_contents/` | Unzipped original APK (raw classes.dex, manifest, resources) |
| `apktool_output/` | Full apktool decompilation (smali, resources, manifest) |
| `fresh_apk/` | Re-packaged APK with stripped dex files |
| `jadx_output/` | jadx decompilation (Java sources) |
| `tests/` | Unit tests for APK analysis |

### Build State

The stripping work was done in `apktool_output/build/` (rebuilt dex files) and `fresh_apk/`. The final APKs in the root already use the stripped dex. Key removals confirmed:

- ✅ Crashlytics/Fabric (166 classes)
- ✅ AdMob / Google Ads (234 classes)
- ✅ AOL One ad SDK (433 classes)
- ✅ LinkedIn URL detector
- ✅ YouTube player service
- ✅ Unity/Vungle ad SDKs
- ⚠️ 3 residual sidescreen stub classes remain (harmless dead code)

### Testing

See `tests/` for unit tests. These are static analysis tests — they verify APK structure, smali package inventory, and manifest contents. No Android device or emulator is required.

For runtime testing, use:
- **Android Studio Emulator** (recommended for launcher testing)
- **Genymotion** (lighter alternative)
- **apkpure.com/apk-tester** (cloud-based, no install)
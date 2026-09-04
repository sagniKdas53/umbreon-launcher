# Umbreon Launcher — Build Recipe

This is the exact workflow I followed to go from the stock Evie APK to the stripped, signed Umbreon Launcher APK. It is reproducible but requires Android-platform tooling. None of it is in a build script — these are the hand-typed commands I ran on 2026-08-27.

## Prerequisites

| Tool | Where I got it | Notes |
|---|---|---|
| `apktool` (≥ 2.9) | https://ibotpeaches.github.io/Apktool/install/ | I used `/tmp/apktool.jar` and ran it as `java -jar /tmp/apktool.jar` |
| `keytool` (JDK) | `apt install default-jdk` | Used to generate `release-key.jks` |
| `jarsigner` (JDK) | bundled with `keytool` | Used to sign the final APK |
| Python 3.10+ + `androguard` | `pip install androguard` | Optional; for verification only |
| `jadx` | https://github.com/skylot/jadx | Optional; for the Java-source reference in `jadx_output/` |
| `unzip` / `zip` | `apt install zip unzip` | Used to repackage |

You do **not** need the Android SDK, `aapt2`, or `d8`. The smali compiler that ships inside `apktool.jar` (`baksmali`) is enough because we are patching existing smali, not building from Java sources.

## 1. Decompile the original APK

```bash
cp Evie.apk ./Evie-modern-unsigned.apk      # the original I started from
java -jar /tmp/apktool.jar d -f -o apktool_output Evie-modern-unsigned.apk
```

This produces `apktool_output/smali/`, `apktool_output/smali_classes2/`, `apktool_output/res/`, `apktool_output/AndroidManifest.xml`, etc.

## 2. Identify the bloat

```bash
# ad SDKs and crash reporters
ls apktool_output/smali*/com/aol/ 2>/dev/null
ls apktool_output/smali*/com/google/android/gms/ads/ 2>/dev/null
ls apktool_output/smali*/com/unity3d/ads/ 2>/dev/null
ls apktool_output/smali*/com/vungle/ 2>/dev/null
ls apktool_output/smali*/com/crashlytics/ 2>/dev/null
ls apktool_output/smali*/io/fabric/ 2>/dev/null
ls apktool_output/smali*/com/linkedin/ 2>/dev/null
ls apktool_output/smali*/com/google/android/youtube/ 2>/dev/null

# the news feed
ls apktool_output/smali*/com/voxel/simplesearchlauncher/sidescreen/
ls apktool_output/smali*/com/evie/sidescreen/ 2>/dev/null
```

## 3. Patch the smali

For each bloat package, decide: **delete the package, or stub it?**

- **Delete** the package directory if it has no inbound references in non-bloat code (sidescreen is safe to delete; the home screen doesn't call into it).
- **Stub** (replace with empty classes) if other code expects the class to exist with the same name (e.g. an `interface` referenced by `instanceof` checks, or a `ContentProvider` named in the manifest).

For the audit on Aug 27, I deleted `sidescreen`, `aol/*`, `ads/*`, `unity3d.ads/*`, `vungle/*`, `crashlytics/*`, `fabric/*`, `linkedin/*`, and `youtube/*`.

I also patched the smali that *calls into* these packages (e.g. `com/voxel/simplesearchlauncher/analytics/...`) to skip those code paths. Those edits are visible in the smali diffs against `apktool_output/original/`.

> **Stubs vs delete:** the three `com/voxel/simplesearchlauncher/sidescreen/` stub files that remain in the final dex are intentional. Some resource lookups (`R.string.sidescreen_*`) still happen at class-init time, and removing the class entirely would break class resolution. The stubs are ~250 B each and do nothing.

## 4. Rebuild the APK (unsigned)

```bash
java -jar /tmp/apktool.jar b apktool_output -o fresh_apk/unsigned.apk
```

The output `apktool_output/build/apk/classes.dex` should be noticeably smaller than `apk_contents/classes.dex` (7.67 MB vs 9.10 MB in my run).

## 5. Generate a signing key (once)

```bash
keytool -genkey -v -keystore release-key.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias umbreon -storepass <YOUR_PASSWORD> -keypass <YOUR_PASSWORD> \
  -dname "CN=Umbreon, OU=Personal, O=Sagnik, L=City, ST=State, C=US"
```

I lost the password I used; the keystore in this repo is kept for reproducibility but the APKs in the repo are already signed with it. If you want to re-sign with your own key, generate a new one and re-run step 6.

## 6. Sign the APK

```bash
jarsigner -verbose -keystore release-key.jks -storepass <YOUR_PASSWORD> \
  fresh_apk/unsigned.apk umbreon
# rename to final
mv fresh_apk/unsigned.apk Umbreon-Launcher-v2.apk
```

## 7. Verify

```bash
# Re-decompile and confirm the bloat packages are gone
unzip -p Umbreon-Launcher-v2.apk classes.dex > /tmp/u.dex
# Use a DEX parser — androguard, dexdump from build-tools, or baksmali

# Confirm the size reduction
stat -c '%n  %s bytes' \
  apk_contents/classes.dex \
  apktool_output/build/apk/classes.dex
# expected:
#   apk_contents/classes.dex                  9097316 bytes
#   apktool_output/build/apk/classes.dex      7673808 bytes
```

## 8. Run the static tests

```bash
cd tests
python3 -m unittest test_apk_structure -v
```

These tests verify APK structure, package presence, manifest integrity, and DEX size reduction. They take ~0.2 s and need no device.

## Troubleshooting

- **`apktool` says "bad magic" or "corrupt APK"** — the original APK is signed with v1 (JAR) only. `apktool d` should still work, but if it balks, run `jarsigner -verify Evie.apk` first.
- **`adb install` fails with INSTALL_PARSE_FAILED_NO_CERTIFICATES** — you forgot to sign. Re-run step 6.
- **Home button no longer launches Umbreon after install** — you have another launcher set as default. Reset via `adb shell cmd package set-home-activity is.shortcut/com.voxel.launcher3.Launcher`.
- **App crashes on first launch** — the manifest's `android:hasCode` or `application` class still references something we removed. Check `adb logcat | grep AndroidRuntime` and look for `ClassNotFoundException` for one of the stub classes; the fix is to re-add the stub in `apktool_output/smali/...`.

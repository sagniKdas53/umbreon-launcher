#!/usr/bin/env bash
# Build Umbreon from the stock Evie APK, end to end.
#
#   tools/build.sh [workdir]
#
# Needs: java 11+, python3, apktool (APKTOOL=/path/to/apktool.jar), and the
# Android build-tools zipalign + apksigner if you want a v2/v3 signature.
# Everything else is in this repo.
set -euo pipefail

REPO="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${1:-$REPO/build}"
APKTOOL="${APKTOOL:-$WORK/apktool.jar}"
APKTOOL_VERSION="${APKTOOL_VERSION:-2.12.0}"
KEYSTORE="${KEYSTORE:-$REPO/umbreon-release.jks}"
KEY_ALIAS="${KEY_ALIAS:-umbreon}"
KEY_PASS="${KEY_PASS:-umbreon}"

mkdir -p "$WORK"

step() { printf '\n\033[1m==> %s\033[0m\n' "$*"; }

# --- 0. tooling -------------------------------------------------------------
if [ ! -f "$APKTOOL" ]; then
  step "fetching apktool $APKTOOL_VERSION"
  curl -sSL -o "$APKTOOL" \
    "https://github.com/iBotPeaches/Apktool/releases/download/v${APKTOOL_VERSION}/apktool_${APKTOOL_VERSION}.jar"
fi

# --- 1. the original --------------------------------------------------------
# apk_contents/ is the stock Evie APK unpacked, committed so the build has a
# fixed starting point. resources.arsc goes in uncompressed: Android 11+
# refuses to install an APK whose resource table is deflated.
step "assembling the stock APK from apk_contents/"
ORIG="$WORK/Evie-original.apk"
rm -f "$ORIG"
( cd "$REPO/apk_contents"
  zip -q -X -0 "$ORIG" resources.arsc
  zip -q -X -r -9 "$ORIG" . -x resources.arsc -x 'META-INF/*' )
ls -l "$ORIG" | awk '{print "    " $5 " bytes"}'

# --- 2. decompile -----------------------------------------------------------
step "decompiling"
rm -rf "$WORK/src"
java -jar "$APKTOOL" d -f -q -o "$WORK/src" "$ORIG"

# --- 3. patch ---------------------------------------------------------------
step "installing shims and stubbing bloat entry points"
python3 "$REPO/tools/patch.py" "$WORK/src"

step "computing the closed deletable set"
python3 "$REPO/tools/strip.py" "$WORK/src" --json "$WORK/strip-plan.json"

step "patching the manifest"
python3 "$REPO/tools/patch_manifest.py" "$WORK/src/AndroidManifest.xml"

# --- 4. rebuild -------------------------------------------------------------
step "rebuilding"
UNSIGNED="$WORK/Umbreon-unsigned.apk"
java -jar "$APKTOOL" b -q "$WORK/src" -o "$UNSIGNED"

# --- 5. sign and align -----------------------------------------------------
if [ ! -f "$KEYSTORE" ]; then
  step "generating a signing key"
  keytool -genkeypair -v -keystore "$KEYSTORE" -alias "$KEY_ALIAS" \
    -keyalg RSA -keysize 4096 -validity 10000 \
    -storepass "$KEY_PASS" -keypass "$KEY_PASS" \
    -dname "CN=Umbreon Launcher, OU=Personal, O=Umbreon, C=US" 2>&1 | tail -2
fi

FINAL="$REPO/Umbreon-Launcher.apk"
rm -f "$FINAL"
if command -v apksigner >/dev/null 2>&1; then
  # Best case: the Android build-tools are installed. Align first, because a
  # v2/v3 signature covers the whole file and nothing may move after it.
  step "aligning, then signing v1+v2+v3 with apksigner"
  python3 "$REPO/tools/zipalign.py" "$UNSIGNED" "$WORK/Umbreon-aligned.apk"
  apksigner sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
    --ks-pass "pass:$KEY_PASS" --key-pass "pass:$KEY_PASS" \
    --v1-signing-enabled true --v2-signing-enabled true \
    --v3-signing-enabled true \
    --out "$FINAL" "$WORK/Umbreon-aligned.apk"
  apksigner verify --print-certs "$FINAL" | head -4
else
  # Fallback: a JDK alone. jarsigner can only produce a v1 (JAR) signature.
  # That is accepted on every Android version for an app with targetSdk 28 --
  # the v2-or-higher requirement introduced in Android 11 applies to apps
  # targeting API 30+. Raise the targetSdk and you will need apksigner.
  # Alignment goes *after* v1 signing here: a JAR signature covers entry
  # contents, not offsets, so padding local headers afterwards is safe.
  step "signing v1 with jarsigner, then aligning"
  cp "$UNSIGNED" "$FINAL"
  jarsigner -keystore "$KEYSTORE" -storepass "$KEY_PASS" -keypass "$KEY_PASS" \
    -digestalg SHA-256 -sigalg SHA256withRSA "$FINAL" "$KEY_ALIAS" >/dev/null
  jarsigner -verify "$FINAL" | grep -q 'jar verified' \
    && echo "    v1 signature verified"
  python3 "$REPO/tools/zipalign.py" "$FINAL"
  echo "    note: v1 only. Install Android build-tools for v2+v3."
fi

# --- 6. verify --------------------------------------------------------------
step "verifying the result"
python3 "$REPO/tools/verify_dex.py" "$FINAL" --baseline "$ORIG"
python3 "$REPO/tools/verify_apk.py" "$FINAL"

step "done"
python3 - "$ORIG" "$FINAL" <<'PY'
import sys, zipfile
def dexbytes(p):
    with zipfile.ZipFile(p) as z:
        return sum(z.getinfo(n).file_size for n in z.namelist()
                   if n.startswith('classes') and n.endswith('.dex'))
import os
a, b = sys.argv[1], sys.argv[2]
print(f'    dex   {dexbytes(a):>10,} -> {dexbytes(b):>10,} bytes '
      f'({100*(1-dexbytes(b)/dexbytes(a)):.1f}% smaller)')
print(f'    apk   {os.path.getsize(a):>10,} -> {os.path.getsize(b):>10,} bytes')
print(f'    -> {b}')
PY

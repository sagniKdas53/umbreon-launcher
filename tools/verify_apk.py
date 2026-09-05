#!/usr/bin/env python3
"""Structural checks on a built Umbreon APK.

verify_dex.py answers "will it resolve?". This answers "is it actually
stripped, and will Android install it?" -- the manifest no longer declares the
feed or the ad components, the resource table is laid out the way the platform
needs it, and the APK is signed.

Importable: tests/test_umbreon.py drives the same functions.
"""
import argparse
import os
import struct
import sys
import zipfile

sys.path.insert(0, __file__.rsplit('/', 1)[0])
import zipalign

# Packages that must not appear in the finished dex at all. These are the
# ad-serving, crash-reporting and analytics-transmitting trees -- the ones the
# strip is actually accountable for removing.
FORBIDDEN_PACKAGES = [
    'Lcom/google/android/gms/ads/internal/',   # AdMob runtime
    'Lcom/google/android/gms/ads/formats/',
    'Lcom/google/android/gms/ads/mediation/',
    'Lcom/google/android/gms/internal/ads/',   # 15 MB of obfuscated AdMob
    'Lcom/google/ads/',                        # mediation adapters
    'Lcom/google/android/gms/measurement/',    # Firebase Analytics
    'Lcom/google/android/gms/internal/measurement/',
    'Lcom/crashlytics/android/core/',          # crash upload pipeline
    'Lio/fabric/sdk/android/services/',        # Fabric's network stack
]

# Present but unreachable. The news feed is disabled at both ends -- every feed
# component is gone from the manifest, and Launcher.hasCustomContentToLeft()
# returns false so the pane is never built -- but its classes stay in the dex
# because the generated Dagger graph names them. Counting them here keeps that
# trade-off visible instead of quietly claiming they are gone.
INERT_PACKAGES = [
    'Lcom/evie/sidescreen/',
    'Lcom/google/android/exoplayer2/',
    'Lcom/aol/',
    'Lcom/google/android/youtube/',
    'Lcom/google/firebase/messaging/',
    'Lcom/google/android/gms/ads/identifier/',
]

# Manifest components that must be gone.
FORBIDDEN_COMPONENTS = [
    'com.evie.sidescreen.firebase.MessagingService',
    'com.evie.sidescreen.firebase.TokenService',
    'com.evie.sidescreen.personalize.PersonalizeActivity',
    'com.evie.sidescreen.topicdetail.TopicDetailActivity',
    'com.evie.sidescreen.webviewer.WebViewerActivity',
    'com.google.android.gms.ads.AdActivity',
    'com.google.android.gms.measurement.AppMeasurementService',
    'com.google.android.gms.measurement.AppMeasurementReceiver',
    'com.google.firebase.messaging.FirebaseMessagingService',
    'com.google.firebase.iid.FirebaseInstanceIdService',
    'com.google.firebase.provider.FirebaseInitProvider',
    'com.crashlytics.android.CrashlyticsInitProvider',
    'com.google.android.c2dm.permission.RECEIVE',
    'com.crashlytics.ApiKey',
]

# Components the launcher needs; losing one of these means a broken build.
REQUIRED_COMPONENTS = [
    'com.voxel.launcher3.Launcher',
    'com.voxel.launcher3.LauncherApplication',
    'com.voxel.launcher3.LauncherProvider',
    'com.voxel.simplesearchlauncher.model.AppsInfoProvider',
    'com.voxel.simplesearchlauncher.settings.SettingsActivity',
    'com.voxel.launcher3.WallpaperCropActivity',
]


def axml_strings(data):
    """Every string in a binary AndroidManifest.xml string pool."""
    if struct.unpack_from('<H', data, 0)[0] != 0x0003:
        raise ValueError('not a binary AXML file')
    header_size = struct.unpack_from('<H', data, 2)[0]
    off = header_size
    typ, _hs, _size = struct.unpack_from('<HHI', data, off)
    if typ != 0x0001:
        raise ValueError('expected a string pool chunk')
    count, _styles, flags, strings_start, _ = struct.unpack_from('<5I', data, off + 8)
    utf8 = bool(flags & 0x100)
    base = off + strings_start
    out = []
    for i in range(count):
        so = struct.unpack_from('<I', data, off + 28 + 4 * i)[0] + base
        if utf8:
            n = data[so + 1]
            if n & 0x80:
                n = ((n & 0x7F) << 8) | data[so + 2]
                so += 1
            out.append(data[so + 2:so + 2 + n].decode('utf-8', 'replace'))
        else:
            n = struct.unpack_from('<H', data, so)[0]
            if n & 0x8000:
                n = ((n & 0x7FFF) << 16) | struct.unpack_from('<H', data, so + 2)[0]
                so += 2
            out.append(data[so + 2:so + 2 + 2 * n].decode('utf-16-le', 'replace'))
    return out


def dex_type_strings(apk):
    """Every type descriptor in every dex, concatenated for substring checks."""
    import verify_dex
    names = set()
    for _n, d in verify_dex.load(apk):
        names.update(d.types())
    return names


def shim_classes(shim_dir=None):
    """Descriptors of the classes tools/shims/ replaces.

    These keep their original package names on purpose -- that is the whole
    point of a shim -- so a package-prefix check would flag them as leftover
    bloat. They are empty no-op classes; exempt them by exact name.
    """
    shim_dir = shim_dir or os.path.join(
        os.path.dirname(os.path.abspath(__file__)), 'shims')
    out = set()
    for dirpath, _dirs, files in os.walk(shim_dir):
        for fn in files:
            if fn.endswith('.smali'):
                rel = os.path.relpath(os.path.join(dirpath, fn), shim_dir)
                out.add('L' + rel[:-len('.smali')].replace(os.sep, '/') + ';')
    return out


def check_all(apk):
    """-> list of (ok, label, detail)"""
    results = []

    def add(ok, label, detail=''):
        results.append((ok, label, detail))

    with zipfile.ZipFile(apk) as z:
        names = set(z.namelist())
        manifest = z.read('AndroidManifest.xml')
        arsc = z.getinfo('resources.arsc')
        libs = sorted(n for n in names if n.startswith('lib/'))

    # --- signature ---
    v1 = any(n.startswith('META-INF/') and n.endswith(('.RSA', '.DSA', '.EC'))
             for n in names)
    with open(apk, 'rb') as fh:
        v2 = b'APK Sig Block 42' in fh.read()
    add(v1 or v2, 'APK is signed',
        f'v1={"yes" if v1 else "no"} v2/v3={"yes" if v2 else "no"}')

    # --- resource table layout ---
    # Android 11+ refuses to install an APK whose resources.arsc is compressed,
    # and mmaps it in place, so it also has to be 4-byte aligned.
    add(arsc.compress_type == zipfile.ZIP_STORED,
        'resources.arsc is uncompressed')
    misaligned = zipalign.check(apk)
    add(not misaligned, 'every stored entry is aligned',
        f'{len(misaligned)} misaligned' if misaligned else '')

    # --- manifest ---
    strings = set(axml_strings(manifest))
    still_there = [c for c in FORBIDDEN_COMPONENTS if c in strings]
    add(not still_there, 'no ad/feed/telemetry component declared',
        ', '.join(still_there[:4]))
    missing = [c for c in REQUIRED_COMPONENTS if c not in strings]
    add(not missing, 'launcher components all still declared',
        ', '.join(missing))
    add(not any(s == 'compatible-screens' for s in strings),
        'no <compatible-screens> density lock')

    # --- dex contents ---
    types = dex_type_strings(apk)
    shims = shim_classes()
    leftovers = []
    for pkg in FORBIDDEN_PACKAGES:
        hit = [t for t in types if t.startswith(pkg) and t not in shims]
        if hit:
            leftovers.append(f'{pkg} ({len(hit)})')
    add(not leftovers, 'no ad-serving or telemetry classes in the dex',
        '; '.join(leftovers[:3]))

    inert = []
    for pkg in INERT_PACKAGES:
        n = sum(1 for t in types if t.startswith(pkg))
        if n:
            inert.append(f'{pkg[1:-1]} {n}')
    add(True, 'INERT', '; '.join(inert))

    # --- native ABIs (informational, but the one real device limit) ---
    abis = sorted({n.split('/')[1] for n in libs if n.count('/') > 1})
    add(True, 'native ABIs', ', '.join(abis) or 'none')
    if abis and 'arm64-v8a' not in abis:
        add(True, 'NOTE',
            'ships 32-bit libs only, so this will not install on a '
            '64-bit-only device (Pixel 7 and later)')
    return results


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('apk')
    args = ap.parse_args()
    bad = 0
    for ok, label, detail in check_all(args.apk):
        if label in ('native ABIs', 'NOTE', 'INERT'):
            print(f'  --   {label}: {detail}')
            continue
        mark = 'OK  ' if ok else 'FAIL'
        if not ok:
            bad += 1
        print(f'  {mark} {label}' + (f'  [{detail}]' if detail else ''))
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()

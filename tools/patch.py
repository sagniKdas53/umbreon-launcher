#!/usr/bin/env python3
"""Install shim classes and stub out the launcher's calls into the bloat.

Two kinds of edit, both applied to the apktool source tree before strip.py
runs its reachability pass:

  * SHIMS -- a hand-written smali class replaces the real one. Used where a lot
    of launcher code calls a small, stable API (Crashlytics.logException and
    friends). Replacing the class instead of every call site keeps the diff to
    the launcher's own code at zero.

  * STUBS -- one method in a class we keep gets its body replaced by a default
    return. Used for the handful of methods that exist only to start the news
    feed or ship telemetry.

Every entry carries a note saying why, because six months from now the reason
is the part that will have been forgotten.
"""
import argparse
import os
import re
import shutil
import sys

# (class, method name + descriptor, why)
STUBS = [
    # --- the news feed -----------------------------------------------------
    ('com/voxel/launcher3/Launcher',
     'hasCustomContentToLeft()Z',
     "The launcher's own feature flag for the left-of-home custom content "
     "page. It is the sole guard on populateCustomContentContainer(), so "
     "returning false means the feed pane is never built or added to the "
     "workspace -- swiping right just runs out of screens."),
    ('com/voxel/launcher3/Launcher',
     'populateCustomContentContainer()V',
     "Belt and braces: this is what actually instantiates the feed presenter "
     "and view holder. Nothing calls it once hasCustomContentToLeft() is "
     "false, but leaving a live body around invites it back."),

    # --- telemetry ---------------------------------------------------------
    ('com/voxel/simplesearchlauncher/analytics/AnalyticsHandler',
     'uploadLogs()V',
     "The POST that ships the event database to Evie's servers. With this "
     "empty, nothing the launcher records ever leaves the phone."),
    ('com/voxel/simplesearchlauncher/analytics/AnalyticsHandler',
     'saveLogToDatabase(Lcom/voxel/simplesearchlauncher/analytics/AnalyticsDatabaseHelper$LogType;Lorg/json/JSONObject;)V',
     "Stop recording the events in the first place, so the on-disk analytics "
     "database stays empty rather than merely un-uploaded."),
    ('com/voxel/simplesearchlauncher/analytics/AnalyticsHandler',
     'lambda$loadDeviceInfo$1(Lcom/voxel/simplesearchlauncher/analytics/AnalyticsHandler;)Ljava/lang/String;',
     "Reads the Google advertising ID via AdvertisingIdClient. Returning null "
     "both stops the read and drops the launcher's last reference into "
     "com/google/android/gms/ads/."),

    # --- push registration for the feed ------------------------------------
    ('com/evie/screen/SettingsActivity$3',
     'lambda$onClick$2(Lcom/evie/screen/SettingsActivity$3;Landroid/widget/EditText;Landroid/content/DialogInterface;I)V',
     "Registers the device with Firebase Cloud Messaging so the feed can push "
     "breaking-news notifications. Nothing to register for once the feed is "
     "gone."),
]

RETURN_FOR = {
    'V': ('.locals 0', 'return-void'),
    'Z': ('.locals 1\n    const/4 v0, 0x0', 'return v0'),
    'B': ('.locals 1\n    const/4 v0, 0x0', 'return v0'),
    'S': ('.locals 1\n    const/4 v0, 0x0', 'return v0'),
    'C': ('.locals 1\n    const/4 v0, 0x0', 'return v0'),
    'I': ('.locals 1\n    const/4 v0, 0x0', 'return v0'),
    'F': ('.locals 1\n    const/4 v0, 0x0', 'return v0'),
    'J': ('.locals 2\n    const-wide/16 v0, 0x0', 'return-wide v0'),
    'D': ('.locals 2\n    const-wide/16 v0, 0x0', 'return-wide v0'),
}


def stub_body(descriptor):
    """Default-value body for a method with this descriptor."""
    ret = descriptor.split(')', 1)[1]
    if ret[0] in ('L', '['):
        head, tail = '.locals 1\n    const/4 v0, 0x0', 'return-object v0'
    else:
        head, tail = RETURN_FOR[ret[0]]
    return f'    {head}\n\n    {tail}\n'


def find_class_file(src, cls):
    for tree in ('smali', 'smali_classes2', 'smali_classes3', 'smali_classes4'):
        p = os.path.join(src, tree, cls + '.smali')
        if os.path.exists(p):
            return p
    return None


def apply_stub(src, cls, sig, why, log):
    path = find_class_file(src, cls)
    if path is None:
        log(f'  SKIP  {cls} (class not present)')
        return False
    text = open(path, encoding='utf-8', errors='replace').read()
    name = sig.split('(', 1)[0]
    desc = '(' + sig.split('(', 1)[1]
    pat = re.compile(
        r'^(\.method\s+[^\n]*?\b' + re.escape(name + desc) + r')\n.*?^\.end method\n',
        re.M | re.S)
    m = pat.search(text)
    if not m:
        log(f'  FAIL  {cls}->{sig} not found')
        return False
    replacement = (f'{m.group(1)}\n'
                   f'    # Umbreon: body removed.\n'
                   f'    # {why}\n'
                   f'{stub_body(desc)}.end method\n')
    text = text[:m.start()] + replacement + text[m.end():]
    open(path, 'w', encoding='utf-8').write(text)
    log(f'  stub  {cls}->{name}')
    return True


def install_shims(src, shim_dir, log):
    """Copy each shim over the real class, wherever apktool put it."""
    n = 0
    for dirpath, _dirs, files in os.walk(shim_dir):
        for fn in files:
            if not fn.endswith('.smali'):
                continue
            shim = os.path.join(dirpath, fn)
            cls = os.path.relpath(shim, shim_dir)[:-len('.smali')].replace(os.sep, '/')
            target = find_class_file(src, cls)
            if target is None:
                # class isn't in this APK; drop the shim into the primary tree
                target = os.path.join(src, 'smali', cls + '.smali')
                os.makedirs(os.path.dirname(target), exist_ok=True)
            shutil.copyfile(shim, target)
            log(f'  shim  {cls}')
            n += 1
    return n


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('src', help='apktool output directory')
    ap.add_argument('--shims', default=os.path.join(
        os.path.dirname(os.path.abspath(__file__)), 'shims'))
    args = ap.parse_args()

    def log(msg):
        print(msg)

    print('installing shims:')
    n = install_shims(args.src, args.shims, log)
    print('stubbing methods:')
    ok = sum(apply_stub(args.src, c, s, w, log) for c, s, w in STUBS)
    print(f'\n{n} shims installed, {ok}/{len(STUBS)} stubs applied')
    if ok != len(STUBS):
        sys.exit(1)


if __name__ == '__main__':
    main()

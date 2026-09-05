#!/usr/bin/env python3
"""Dependency-aware bloat removal for the decompiled Evie launcher.

The rule that makes this safe: we only delete a class when *nothing we keep*
still references it. Concretely we seed a candidate set from the bloat package
list, then shrink that set to a fixpoint by pulling back out anything a kept
class points at. What survives the fixpoint is a closed subgraph -- deleting it
cannot leave a dangling type reference behind, so it cannot produce a
NoClassDefFoundError at runtime.

Classes that get pulled back out are the "boundary": bloat we could not delete
because kept code still names it. Those are listed by `--report` so the call
sites can be patched by hand, after which more of the subtree falls away.
"""
import argparse
import json
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import smaliref

# Packages that exist only to serve ads, phone home, or render the news feed.
BLOAT_PREFIXES = [
    # --- the right-swipe news feed and everything it drags in ---
    'com/evie/sidescreen/',
    'com/voxel/simplesearchlauncher/sidescreen/',
    'com/google/android/exoplayer2/',        # video playback, feed-only
    'com/google/android/youtube/',           # feed-only YouTube player
    # --- ad SDKs. The obfuscated `internal` trees are where the bulk lives:
    #     gms/internal/ads alone is 15 MB of smali. ---
    'com/google/android/gms/ads/',
    'com/google/android/gms/internal/ads/',
    'com/google/android/gms/internal/ads_identifier/',
    'com/google/ads/',                       # AdMob mediation adapters
    'com/aol/',                              # AOL One / vtap
    'com/unity3d/',
    'com/vungle/',
    'com/onemobilesdk/',
    'com/mopub/',
    # --- analytics / attribution / crash reporting ---
    'com/google/android/gms/measurement/',
    'com/google/android/gms/internal/measurement/',
    'com/google/android/gms/analytics/',
    'com/google/firebase/analytics/',
    'com/google/firebase/messaging/',        # feed push notifications
    'com/google/firebase/iid/',
    'com/google/android/gms/internal/firebase_messaging/',
    'com/crashlytics/',
    'io/fabric/',
    'com/appsflyer/',
    'com/amplitude/',
    'com/mixpanel/',
]

# Deliberately NOT stripped, despite looking like third-party bloat:
#   com/facebook/*      -- this build only ships Fresco (imagepipeline, drawee,
#                          cache). It is the launcher's image loader, not the
#                          Facebook SDK; there is no appevents/login/share here.
#   com/linkedin/urls   -- a 190 KB offline URL parser that web search uses to
#                          decide whether a query is a URL. No network, no ads.
#   com/google/android/gms/{common,tasks,dynamic,base}
#                       -- plumbing the surviving Play-services entry points
#                          still link against.

# Never delete these, whatever the graph says -- entry points Android itself
# resolves by name, so static reference analysis cannot see the edge.
PROTECTED_PREFIXES = [
    'com/voxel/launcher3/',
    'com/voxel/simplesearchlauncher/',
    'com/evie/screen/',
    'com/evie/common/',
    'com/evie/jigsaw/',
    'androidx/',
    'android/support/',
    'kotlin/',
]


def is_bloat(name):
    return any(name.startswith(p) for p in BLOAT_PREFIXES)


def is_protected(name):
    return any(name.startswith(p) for p in PROTECTED_PREFIXES)


def manifest_components(manifest_path):
    """Class names Android instantiates by name from the manifest."""
    import re
    with open(manifest_path, 'r', encoding='utf-8', errors='replace') as fh:
        text = fh.read()
    pkg = re.search(r'package="([^"]+)"', text)
    pkg = pkg.group(1) if pkg else ''
    out = set()
    for m in re.findall(r'android:name="([^"]+)"', text):
        if m.startswith('.'):
            m = pkg + m
        if '.' in m and not m.startswith('android.'):
            out.add(m.replace('.', '/'))
    return out


def plan(src, report_only=False):
    trees = [os.path.join(src, d) for d in ('smali', 'smali_classes2',
                                            'smali_classes3', 'smali_classes4')]
    trees = [t for t in trees if os.path.isdir(t)]
    defined, refs, soft_refs = smaliref.build_index(trees)

    res_dirs = [os.path.join(src, 'res')]
    res_dirs = [d for d in res_dirs if os.path.isdir(d)]
    res_refs = smaliref.refs_in_resources(res_dirs, defined)

    # Roots that must survive no matter what.
    roots = set()
    roots |= {c for c in defined if is_protected(c)}
    roots |= res_refs
    roots |= manifest_components(os.path.join(src, 'AndroidManifest.xml')) & set(defined)
    # a protected root that is itself bloat (a manifest-declared feed activity,
    # say) is still bloat -- the manifest patch removes the declaration.
    roots = {c for c in roots if not is_bloat(c)}

    # Seed the delete candidates, then shrink to a fixpoint.
    candidates = {c for c in defined if is_bloat(c)}
    while True:
        kept = set(defined) - candidates
        pinned = set()
        for k in kept:
            pinned |= refs[k] & candidates
        pinned |= roots & candidates
        if not pinned:
            break
        candidates -= pinned
        # anything a pinned class needs must also stay
        frontier = set(pinned)
        while frontier:
            nxt = set()
            for c in frontier:
                for r in refs[c] & candidates:
                    nxt.add(r)
            candidates -= nxt
            frontier = nxt

    boundary = {c for c in defined if is_bloat(c)} - candidates
    return defined, refs, soft_refs, candidates, boundary


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('src', help='apktool output directory')
    ap.add_argument('--report', action='store_true', help='print the plan, change nothing')
    ap.add_argument('--json', help='write the plan to this path')
    args = ap.parse_args()

    defined, refs, soft_refs, deletable, boundary = plan(args.src)

    def bytes_of(names):
        return sum(os.path.getsize(defined[n]) for n in names)

    print(f'classes defined        : {len(defined)}')
    print(f'bloat-tagged classes   : {len(deletable) + len(boundary)}')
    print(f'deletable (closed set) : {len(deletable)}  ({bytes_of(deletable)/1e6:.2f} MB smali)')
    print(f'boundary (still named) : {len(boundary)}  ({bytes_of(boundary)/1e6:.2f} MB smali)')

    if boundary:
        print('\n--- boundary: bloat classes kept code still references ---')
        # who is holding each one?
        holders = {}
        kept = set(defined) - deletable
        for k in kept:
            if k in boundary:
                continue
            for r in refs[k] & boundary:
                holders.setdefault(r, set()).add(k)
        for b in sorted(boundary, key=lambda n: -os.path.getsize(defined[n]))[:60]:
            hs = sorted(holders.get(b, ()))[:3]
            print(f'  {b}  <- {", ".join(hs) if hs else "(root/manifest/res)"}')
        if len(boundary) > 60:
            print(f'  ... and {len(boundary) - 60} more')

    lost = {}
    for holder, targets in soft_refs.items():
        if holder in deletable:
            continue
        hit = targets & deletable
        if hit:
            lost[holder] = hit
    if lost:
        print('\n--- reflective (string) lookups that will now miss ---')
        print('    Each is a Class.forName-style probe for an optional SDK.')
        for h in sorted(lost):
            for t in sorted(lost[h]):
                print(f'  {h}  ~> {t}')

    if args.json:
        with open(args.json, 'w') as fh:
            json.dump({'delete': sorted(deletable), 'boundary': sorted(boundary)}, fh, indent=1)

    if not args.report:
        removed = 0
        for name in deletable:
            os.remove(defined[name])
            removed += 1
        # prune empty dirs
        for tree in ('smali', 'smali_classes2', 'smali_classes3', 'smali_classes4'):
            t = os.path.join(args.src, tree)
            if not os.path.isdir(t):
                continue
            for dirpath, dirs, files in os.walk(t, topdown=False):
                if not os.listdir(dirpath) and dirpath != t:
                    os.rmdir(dirpath)
        print(f'\ndeleted {removed} smali files')


if __name__ == '__main__':
    main()

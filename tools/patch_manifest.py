#!/usr/bin/env python3
"""Manifest surgery: drop the stripped components and unblock modern devices.

Removing a component from the manifest is what actually stops Android starting
it. The smali strip makes the APK smaller; this is what makes the launcher
quiet -- no boot receiver waking a news service, no FCM channel to push a
"breaking news" notification down.
"""
import argparse
import re
import sys

# Component android:name prefixes to delete outright.
DROP_COMPONENTS = [
    'com.evie.sidescreen.',                     # every feed activity/service
    'com.google.android.gms.ads.',              # AdActivity
    'com.google.android.gms.measurement.',      # Firebase Analytics service,
                                                # receiver, job service
    'com.google.firebase.iid.',                 # FCM instance-id service
    'com.google.firebase.messaging.',           # FCM listener
    'com.google.firebase.provider.',            # FirebaseInitProvider
    'com.google.firebase.components.',          # component discovery service
    'com.crashlytics.',                         # CrashlyticsInitProvider
    'io.fabric.',
    'com.aol.',                                 # AOL One TargetUrlActivity
]

# <meta-data> keys that only configure things we removed. Left in place they
# are harmless but misleading -- and the ad/crash API keys are somebody's
# credentials, which have no business in a personal build.
DROP_META = [
    'com.crashlytics.ApiKey',
    'com.google.android.gms.ads.',
    'com.facebook.sdk.ApplicationId',
    'com.mapquest.unicorn.ApiKey',
    'com.google.android.geo.API_KEY',
    'com.onemobilesdk.',
    'com.google.firebase.components:',
]

# Deliberately kept: <meta-data android:name="com.google.android.gms.version">.
# GoogleApiAvailability reads it and throws if it is missing, and the surviving
# Play-services entry points (GoogleApiActivity, the sign-in hub) still link
# against that code path.

# Permissions whose only consumer was stripped code.
DROP_PERMISSIONS = [
    # push channel for the feed's breaking-news notifications
    'com.google.android.c2dm.permission.RECEIVE',
    # Play install-referrer, an attribution/analytics signal
    'com.google.android.finsky.permission.BIND_GET_INSTALL_REFERRER_SERVICE',
    # read by the analytics device-info collector, nothing else
    'android.permission.READ_PHONE_STATE',
]


def drop_matching_elements(text, tag, attr, prefixes):
    """Remove <tag ... attr="<prefix>..."> elements, self-closing or paired."""
    removed = []
    out = []
    i = 0
    pat = re.compile(r'<' + tag + r'\b[^>]*?' + attr + r'="([^"]*)"[^>]*?(/?)>')
    while True:
        m = pat.search(text, i)
        if not m:
            out.append(text[i:])
            break
        name = m.group(1)
        if not any(name.startswith(p) or name == p.rstrip('.') for p in prefixes):
            out.append(text[i:m.end()])
            i = m.end()
            continue
        out.append(text[i:m.start()])
        removed.append(name)
        if m.group(2) == '/':
            i = m.end()
        else:
            close = text.find('</' + tag + '>', m.end())
            i = len(text) if close < 0 else close + len(tag) + 3
    return ''.join(out), removed


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('manifest')
    args = ap.parse_args()
    text = open(args.manifest, encoding='utf-8').read()
    report = []

    # 1. The density lock. This is the single most likely reason a stock Evie
    #    APK reports "not compatible with your device": it declares support for
    #    density 560 only, so anything else is filtered out at install time.
    before = text
    text = re.sub(r'\s*<compatible-screens>.*?</compatible-screens>', '', text,
                  flags=re.S)
    if text != before:
        report.append('removed <compatible-screens> (density-560 install lock)')

    # 2. Components, meta-data, permissions.
    for tag in ('activity', 'activity-alias', 'service', 'receiver', 'provider'):
        text, gone = drop_matching_elements(text, tag, 'android:name', DROP_COMPONENTS)
        for g in gone:
            report.append(f'removed <{tag}> {g}')
    text, gone = drop_matching_elements(text, 'meta-data', 'android:name', DROP_META)
    for g in gone:
        report.append(f'removed <meta-data> {g}')
    text, gone = drop_matching_elements(text, 'uses-permission', 'android:name',
                                        DROP_PERMISSIONS)
    for g in gone:
        report.append(f'removed <uses-permission> {g}')

    # tidy the blank lines the removals leave behind
    text = re.sub(r'\n\s*\n+', '\n', text)
    open(args.manifest, 'w', encoding='utf-8').write(text)

    for line in report:
        print('  ' + line)
    print(f'\n{len(report)} manifest edits')
    if not report:
        sys.exit('manifest unchanged -- check the selectors')


if __name__ == '__main__':
    main()

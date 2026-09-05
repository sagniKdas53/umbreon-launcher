# Building Umbreon

One command, from the stock APK to a signed, verified build:

```bash
tools/build.sh
```

It writes `Umbreon-Launcher.apk` in the repo root and exits non-zero if the
verifier finds anything wrong. Intermediates go in `build/` (gitignored); delete
that directory for a clean run.

## What you need

| Tool | Needed for | Notes |
|---|---|---|
| JDK 11+ | apktool, `keytool`, `jarsigner` | `java -version` |
| Python 3.8+ | the strip, the manifest patch, alignment, the verifiers | stdlib only, no pip installs |
| `zip` / `unzip` | reassembling `apk_contents/` | |
| apktool | decompile and rebuild | fetched automatically on first run |
| `zipalign` + `apksigner` | **optional** -- v2+v3 signatures | Android SDK build-tools |

Nothing else. No Android SDK, no Gradle, no `aapt2` install -- apktool bundles
the `aapt2` it needs, and the bytecode work is done on smali, not Java.

### Overrides

```bash
APKTOOL=/path/to/apktool.jar   # skip the download
KEYSTORE=/path/to/your.jks     # sign with your own key
KEY_ALIAS=... KEY_PASS=...
tools/build.sh /tmp/umbreon-build   # put intermediates elsewhere
```

## What the script does

1. **Assemble the stock APK** from `apk_contents/`. `resources.arsc` goes in
   uncompressed and first; everything else is deflated. The old `META-INF/`
   signature is dropped, since we re-sign at the end.
2. **Decompile** with apktool into `build/src/`.
3. **`tools/patch.py`** installs the shims from `tools/shims/` over the real
   classes and replaces six method bodies with default returns. Every entry in
   the `STUBS` table carries a comment saying what it does and why.
4. **`tools/strip.py`** computes the closed deletable set (see *How the strip is
   kept safe* in the README) and deletes it, writing the plan to
   `build/strip-plan.json`. It also prints any reflective string lookup that
   will now miss, so nothing goes quiet without being seen.
5. **`tools/patch_manifest.py`** removes the bloat components, the API keys, the
   dead permissions and the `<compatible-screens>` density lock.
6. **Rebuild** with apktool.
7. **Sign and align.** With `apksigner` on PATH: align, then sign v1+v2+v3.
   Without it: `jarsigner` for v1, then align. The order differs on purpose --
   a v2 signature covers the whole file so nothing may move after it, while a
   v1 JAR signature covers entry contents only, so padding local headers
   afterwards is safe.
8. **Verify** with `tools/verify_dex.py` and `tools/verify_apk.py`.

## Changing what gets stripped

The package lists live at the top of the tools, with the reasoning next to them:

- `tools/strip.py` -> `BLOAT_PREFIXES`, and the note below it recording what is
  deliberately *not* stripped (`com/facebook/*` is Fresco, the image loader, not
  the Facebook SDK; `com/linkedin/urls` is an offline URL parser web search
  uses).
- `tools/patch.py` -> `STUBS`, and `tools/shims/` for replacement classes.
- `tools/patch_manifest.py` -> `DROP_COMPONENTS`, `DROP_META`,
  `DROP_PERMISSIONS`.

After changing a list, re-run the build. If you widened the strip and something
in the launcher still references it, `strip.py` will hold it back rather than
break it -- run with `--report` to see what got held back and who is holding it:

```bash
python3 tools/strip.py build/src --report
```

That "boundary" listing is the tool for deciding what to shim or stub next.

## Verifying by hand

```bash
python3 tools/verify_dex.py Umbreon-Launcher.apk --baseline build/Evie-original.apk
python3 tools/verify_apk.py Umbreon-Launcher.apk
python3 tools/zipalign.py Umbreon-Launcher.apk --check
python3 -m unittest discover -s tests -v
```

`verify_dex.py` is the one that matters. It resolves every type reference and
every method reference against the classes the APK defines, and compares to the
stock APK so only *new* breakage counts -- the stock APK itself has 19
unresolved types (build-time annotations, Conscrypt, Chromecast) that it already
ships without.

## Smoke testing on a device

Static verification proves the APK is internally consistent. It cannot prove the
launcher behaves. Before you make it your default launcher, do this:

```bash
adb install -r Umbreon-Launcher.apk

# watch for crashes while you use it
adb logcat -c && adb logcat AndroidRuntime:E "*:S"

# make it home, then put it back if you don't like it
adb shell cmd package set-home-activity is.shortcut/com.voxel.launcher3.Launcher
```

Worth exercising by hand: open the app drawer, search for an app, search for a
contact, long-press the wallpaper and change it, open Settings, add and resize a
widget, drop an app into a folder, and swipe right from home (you should hit the
edge of the workspace, not a feed).

## Regenerating the reference material

The repo no longer commits the decompiled trees. To get them back:

```bash
tools/build.sh                    # build/src/ is the apktool tree
java -jar build/apktool.jar d -o /tmp/stock build/Evie-original.apk   # unmodified

# Java sources, for reading
jadx -d /tmp/jadx build/Evie-original.apk
```

## Troubleshooting

**`INSTALL_FAILED_NO_MATCHING_ABIS`** -- your phone has no 32-bit runtime. This
build cannot be made to work on it; see *Known limitations* in the README.

**`INSTALL_FAILED_UPDATE_INCOMPATIBLE`** -- you have a copy signed with a
different key. Uninstall first (this loses your home screen layout).

**`INSTALL_PARSE_FAILED_NO_CERTIFICATES`** -- the APK is unsigned. You are
probably installing `build/Umbreon-unsigned.apk` instead of the one in the repo
root.

**apktool fails to rebuild after you edited smali** -- the error names the file
and line. The usual cause is a `.locals` count that no longer matches the
registers a hand-edited body uses; `tools/patch.py` generates these, so if you
hand-edit, count them yourself.

**It installs but force-closes on launch** -- get the stack trace first:

```bash
adb logcat -c && adb shell am start -n is.shortcut/com.voxel.launcher3.Launcher
adb logcat -d AndroidRuntime:E "*:S"
```

A `NoClassDefFoundError` there means the strip removed something reachable that
`verify_dex.py` could not see statically -- almost certainly a reflective lookup.
Add the class's package to `PROTECTED_PREFIXES` in `tools/strip.py` and rebuild,
and please note it in the README so the next person knows.

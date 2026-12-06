The first release of Umbreon, a private home screen for Android that holds no network permission at all.

**Install:** download `umbreon-*.apk` below, open it on the phone and allow installing from your browser or file manager when asked. Then press home and choose Umbreon. You can check the download against the `.sha256` file.

If Play Protect blocks the install (it does in India for any app that can use notification access or accessibility), install from a computer instead with `adb install -r umbreon-*.apk`. Steps are in [docs/developer-verification.md](https://github.com/sagniKdas53/umbreon-launcher/blob/main/docs/developer-verification.md#1-install-over-adb-for-now).

**Works on:** Android 8.0 and newer, phones and tablets, any processor (one universal APK, no native code).

**Setting it as the default home app:**
- Xiaomi, Redmi, Poco (MIUI or HyperOS): Settings → Apps → Default apps → Home screen. On older MIUI, full-screen gestures are switched off while any third-party launcher is the default, so use the buttons there. For badges and the lock/recents gestures, set Umbreon's battery saver to "No restrictions" and allow Autostart.
- Samsung (One UI): Settings → Apps → Choose default apps → Home app.
- Vivo (Funtouch OS): Settings → Apps → Default apps → Launcher (on some versions under More settings → Applications). Allow background running for Umbreon in i Manager if badges stop updating.

**What's in it:** app drawer with fast offline search (apps, shortcuts, settings pages, calculator, and contacts only if you allow it), gestures, dock folders, notification badges (opt-in), icon packs, pinned shortcuts and widgets, light/dark/true-black themes with Material You, and backup to a JSON file in a folder you pick. There are no analytics, ads, crash reporters or cloud backup.

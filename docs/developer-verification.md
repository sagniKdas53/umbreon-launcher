# Release signing and Android developer verification

From January 2027 Google starts blocking installs, on certified Android phones, of apps whose
package name is not registered to a verified developer. The rollout starts with Google Play and
six phone makers' stores and then spreads, country by country over several months, to every
install source. It covers Android 8.0 and newer, which is every phone Umbreon runs on.

Registering ties Umbreon's **package name** and **signing certificate** to your developer account.
It changes nothing inside the app: Umbreon still has no network permission, and the check is
done by Google Play services on the phone when an APK is installed, not by Umbreon.

This page covers, in order:

1. [Installing over adb today](#1-install-over-adb-for-now) (works now and after January)
2. [The signing key](#2-the-signing-key) (you already have it)
3. [Registering with Google](#3-register-with-the-android-developer-console)
4. [Proving you own the key](#4-prove-you-own-the-key-only-if-the-console-asks)
5. [Play Protect's fraud protection](#5-play-protect-fraud-protection-is-a-separate-block), which is a separate block

## 1. Install over adb for now

Google's FAQ says apps installed with `adb` need no registration, now or after January, and
the advanced-flow waiting period does not apply to them. An adb install is also not "sideloaded from the internet",
so Play Protect's India fraud protection (section 5) does not stop it. Every feature, including
notification badges and the accessibility gestures, works the same.

On the phone: **Settings → About phone →** tap **Build number** seven times, then
**Settings → System → Developer options →** turn on **USB debugging** (or **Wireless debugging**
on Android 11+). On the computer, with the [platform tools](https://developer.android.com/tools/releases/platform-tools)
installed:

```bash
# Over USB: plug in, accept the "Allow USB debugging?" prompt on the phone.
adb devices

# Or over Wi-Fi (Android 11+): Developer options → Wireless debugging → Pair device with pairing code.
adb pair 192.168.1.20:37000        # IP:port and code shown on the pairing screen
adb connect 192.168.1.20:41000     # IP:port shown on the main Wireless debugging screen

# Install, or update in place keeping all settings:
adb install -r umbreon-1.0.0.apk
```

Updates must also go through `adb install -r` until the package is registered. You can turn
Developer options off again afterwards (some banking apps want that).

If **Notification access** or **Accessibility** for Umbreon is greyed out with a "Restricted
setting" message (Android 13+), open **Settings → Apps → Umbreon → ⋮ → Allow restricted
settings**, then turn it on.

## 2. The signing key

Umbreon v1.0.0 was signed with the release key you already hold (`umbreon` alias, PKCS12). Its
certificate fingerprint is:

```
SHA-256: 5C:93:7A:65:8F:1D:FF:A5:E4:97:60:28:37:00:29:E3:24:9A:FB:D4:F0:2B:7C:DF:CA:C5:04:88:37:09:1C:47
```

**Keep using this key. Do not make a new one.** Android refuses to update an app signed with a
different key, and Google's FAQ is clear that a lost key cannot be recovered and can no longer
register the package. Keep the `.jks` file and both passwords in two places you control, such as
a password manager and an offline drive.

You can print the fingerprint yourself at any time:

```bash
keytool -list -v -keystore umbreon-release.jks -alias umbreon | grep SHA256
# or from any built APK:
apksigner verify --print-certs umbreon-1.0.0.apk | grep SHA-256
```

Every run of the release workflow also prints it on the run's summary page.

### How the build uses it

`app/build.gradle.kts` signs release builds only when a key is supplied, either through a
git-ignored `keystore.properties` in the repository root or through the environment variables
`UMBREON_STORE_FILE`, `UMBREON_STORE_PASSWORD`, `UMBREON_KEY_ALIAS` and `UMBREON_KEY_PASSWORD`.
The release workflow restores the key from four repository secrets (already set for v1.0.0) and
refuses to publish an unsigned APK:

| Secret | Value |
|---|---|
| `UMBREON_KEYSTORE_BASE64` | `base64 -w0 umbreon-release.jks` (macOS: `base64 -i umbreon-release.jks`) |
| `UMBREON_STORE_PASSWORD` | keystore password |
| `UMBREON_KEY_ALIAS` | `umbreon` |
| `UMBREON_KEY_PASSWORD` | key password |

They live under **[Settings → Secrets and variables → Actions](https://github.com/sagniKdas53/umbreon-launcher/settings/secrets/actions)**.

### Only if you ever start from scratch

For a fork, or if the key were lost before registration (after which the package name must change):

```bash
keytool -genkeypair -v -storetype PKCS12 -keystore umbreon-release.jks -alias umbreon \
  -keyalg RSA -keysize 4096 -validity 10000 -dname "CN=Umbreon"
```

Then replace the four secrets above with the new values.

## 3. Register with the Android Developer Console

Umbreon is only distributed through GitHub, so it uses the
[Android Developer Console](https://android.google.com/developerconsole), not Play Console.

### Pick an account type

| | Limited distribution | Full distribution |
|---|---|---|
| Cost | Free | One-time $25 |
| Identity | Google Account, legal name and address via a payments profile | Government ID check |
| Who can install | Up to **50 devices** whose owners accept your invitation (QR code or link) | Anyone, from any source |
| Change later | Can be upgraded to full | Cannot go back to limited |

**Limited distribution fits** while Umbreon is for your own phones and a few friends. Upgrade to
full distribution if you want strangers downloading the GitHub release to install it normally.

### What you need first

- A Google Account with **2-Step Verification** turned on
- A **Google payments profile** linked to it (this is where the legal name and address come from;
  you are not charged for a limited account)
- A contact email address (Google uses it only to reach you; it is not shown publicly)

### Steps

1. Sign in at the [Android Developer Console](https://android.google.com/developerconsole) and
   create a **limited distribution** account (or full, see above).
2. Open the **Package names** tab and click **Register package name**.
3. Enter `io.github.sagnikdas53.umbreon` and a friendly name such as `Umbreon`, then **Next**.
   Only the release package needs registering. The debug build (`…umbreon.debug`) is installed
   with adb, which needs no registration.
4. Add the key:
   - If the console offers **Add key**, paste the SHA-256 fingerprint from section 2.
   - If it offers **Select key** instead (the package already has installs), pick the fingerprint
     from section 2 from the list, then **Add key**. The console will then ask you to prove you
     own the key: go to section 4.
5. You get an email once it is registered. The **Package names** tab shows the status
   (Registered, Not registered or Draft).
6. **Limited distribution only:** authorize each phone. The console's sharing flow gives a QR code
   or link; open it on the phone, accept the invitation, and that device counts towards the 50.

## 4. Prove you own the key (only if the console asks)

The console shows a short text **snippet** after you click **Upload APK**. It must be packaged at
`assets/adi-registration.properties` inside an APK signed with the Umbreon key. The release
workflow does this for you:

1. Copy the snippet from the console.
2. Add it as a repository secret named **`UMBREON_ADI_REGISTRATION`** under
   [Settings → Secrets and variables → Actions](https://github.com/sagniKdas53/umbreon-launcher/settings/secrets/actions)
   → **New repository secret**.
3. Open [Actions → Release](https://github.com/sagniKdas53/umbreon-launcher/actions/workflows/release.yml),
   click **Run workflow** on `main`. A manual run builds and signs the APK but publishes no release.
4. When the run finishes (about 10 minutes), download the `umbreon-…-signed` artifact from the
   bottom of the run page and unzip it.
5. Back in the console, click **Upload** and choose `umbreon-….apk`.
6. Once the package shows **Registered**, delete the `UMBREON_ADI_REGISTRATION` secret so later
   releases no longer carry the file.

The snippet is a static text file. Umbreon never reads it; Google's console reads it from the
uploaded APK. You can install that APK on your phone too, but there is no need.

**Without GitHub Actions:** put the snippet in `app/src/release/assets/adi-registration.properties`
(git-ignored), set up `keystore.properties` as in section 2, run `./gradlew assembleRelease`, upload
`app/build/outputs/apk/release/app-release.apk`, then delete the snippet file.

## 5. Play Protect fraud protection is a separate block

The "app blocked to protect your device" message you saw when opening the APK from a file manager
in India is Play Protect's **enhanced fraud protection**, which has been live in India since 2024.
It blocks installs from browsers, messaging apps and file managers of any app that asks for
notification access or accessibility, which Umbreon needs for badges and gestures. It is a
different system from developer verification, and Google has not said that registering lifts it.

Ways around it, keeping every feature:

- **Install over adb** (section 1). This is the dependable route.
- Or, for a one-off install from the phone: **Play Store → profile picture → Play Protect →
  ⚙ → turn off "Scan apps with Play Protect"**, install Umbreon, then turn the scan back on
  straight away.

## Sources

- [Android developer verification FAQ](https://developer.android.com/developer-verification/guides/faq)
- [Limited distribution accounts](https://developer.android.com/developer-verification/guides/limited-distribution)
- [Registering apps distributed outside app stores](https://developer.android.com/developer-verification/guides/open-source-app-registration)
- [Expanding Android developer verification in 2027](https://developer.android.com/blog/posts/android-developer-verification-2027) (19 Nov 2026)
- [Registering a package name](https://support.google.com/googleplay/android-developer/answer/16761053)
- [Enhanced fraud protection pilot in India](https://blog.google/intl/en-in/products/launching-enhanced-fraud-protection-pilot-in-india/)

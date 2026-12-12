# Publishing to Google Play

Once this is set up, pushing a tag such as `v1.2.0` builds the signed APK for the GitHub release
**and** uploads a signed App Bundle to a Google Play testing track. Phones that installed Umbreon
from Play then update on their own.

Umbreon itself is unchanged by any of this: it still has no network permission. The upload is done
by the GitHub Actions runner, not by the app.

Steps 1 to 6 are one-time and can only be done by you in [Play Console](https://play.google.com/console).
After that a release is just a version bump and a tag (step 7).

## 1. Create the app in Play Console

**Home → Create app.** App name `Umbreon`, default language English (United States), *App*, *Free*.
Accept the declarations. The package name is fixed by the first bundle you upload, and must be
`io.github.sagnikdas53.umbreon` (the one already registered for developer verification).

## 2. Keep one signing key everywhere (Play App Signing)

Bundles on Play are always re-signed by Google with an *app signing key*. If you let Google create
a new one, the Play build and the GitHub APK are signed differently: Android then refuses to update
one with the other, and you would have to uninstall (losing settings) to switch.

So when Play Console asks, under **Test and release → App integrity → Play app signing**, choose
**Use existing app signing key → Export and upload a key from Java keystore** and follow its steps:
it gives you a `pepk.jar` command to run on your computer against `umbreon-release.jks`, and you
upload the encrypted zip it makes. The same keystore stays your **upload key**, so the CI secrets
you already have (`UMBREON_KEYSTORE_BASE64` and friends) keep working unchanged.

Do this before or during the first upload in step 4; it cannot be changed later.

## 3. Fill in the app content pages

**Policy and programs → App content.** Play will not let a release out until these are done:

| Page | What to answer |
| --- | --- |
| Privacy policy | `https://github.com/sagniKdas53/umbreon-launcher/blob/main/docs/privacy-policy.md` |
| App access | All functionality is available without special access |
| Ads | No ads |
| Content rating | Questionnaire, category *Utility / productivity / other*; answer No throughout |
| Target audience | 18 and over (avoids the Families policy) |
| Data safety | *Does your app collect or share any of the required user data types?* **No.** Nothing leaves the phone, and there is no network permission. Contacts are read on the phone only to show search results. |
| Government apps, financial features, health | No |

**Sensitive permissions and APIs**: Play Console flags these after the first upload; answer them then.

- **Accessibility API.** Umbreon's service is optional and only performs system actions for gestures
  (lock screen, notifications, quick settings, recents). It is *not* an accessibility tool for people
  with disabilities, so the declaration is "uses the AccessibilityService API for another purpose".
  Play asks for a short screen recording showing the in-app disclosure, the person turning the
  service on, and a gesture using it. Play also requires a prominent in-app disclosure, shown
  before Umbreon opens Accessibility settings, that the person must accept: Umbreon shows it
  ("Turn on Umbreon gestures?", with "Agree and continue" / "No thanks") from Settings > Gestures
  and when a gesture needs the service. Record that dialog for the video.
- **Contacts (`READ_CONTACTS`).** Not a restricted permission; covered by the privacy policy and
  the Data safety answers above. It is only asked for when contact search is turned on.
- **`CALL_PHONE`, `REQUEST_DELETE_PACKAGES`, `SET_WALLPAPER`, notification listener, `ACCESS_HIDDEN_PROFILES`.** No declaration form today;
  if Play Console shows one after the upload, fill it in with the feature it is for (one-tap call,
  uninstall from the app menu, setting a wallpaper from your photos, badges, Private Space).

## 4. First upload, by hand

Google's API cannot create the app's first release, so do this one in the browser:

1. GitHub → **Actions → Release → Run workflow** (leave the Play track at `none`).
2. When it finishes, download the `umbreon-<version>-signed` artifact from the run page and unzip it.
3. Play Console → **Test and release → Testing → Internal testing → Create new release**, upload
   `umbreon-<version>.aab`, save and roll out to internal testing.
4. Add yourself (and any testers) under **Testers** with a Google Group or email list, open the
   opt-in link on your phone and install from Play.

If the phone already has the GitHub APK and step 2 kept the same key, Play updates it in place.

## 5. Let GitHub upload releases (service account)

1. In [Google Cloud Console](https://console.cloud.google.com/), create a project (any name), then
   **APIs and services → Library →** enable **Google Play Android Developer API**.
2. **IAM and admin → Service accounts → Create service account** (name e.g. `umbreon-ci`, no roles).
   Open it → **Keys → Add key → Create new key → JSON**. A `.json` file downloads; treat it like a
   password.
3. Play Console → **Users and permissions → Invite new users**, paste the service account's email
   (`…@….iam.gserviceaccount.com`). Under **App permissions** add Umbreon only, with *Release apps to
   testing tracks* (add *Release to production* later if you want CI to do that too). Invite.
4. GitHub → repository **Settings → Secrets and variables → Actions → New repository secret**:
   name `PLAY_SERVICE_ACCOUNT_JSON`, value the whole contents of the JSON file. Then delete the file
   from your computer, or keep it in a password manager.

Optional repository **variables** (same page, *Variables* tab):

- `PLAY_TRACK`: `internal` (default), `alpha` (closed testing), `beta` (open testing) or `production`.
- `PLAY_RELEASE_STATUS`: `completed` (default) or `draft`. If an upload fails with *"Only releases
  with status draft may be created on draft app"*, set it to `draft` until the first release is
  live, and roll the drafts out by hand.

## 6. Getting to production (new personal accounts)

Personal developer accounts created after 13 November 2023 must run a **closed test with at least
12 testers who stay opted in for 14 days in a row** before Play unlocks production
([Google's page](https://support.google.com/googleplay/android-developer/answer/14151465)).

1. **Testing → Closed testing → Alpha → Create release**: promote the internal release, or set
   `PLAY_TRACK=alpha` so CI uploads there.
2. Add 12+ testers (a Google Group is easiest), send them the opt-in link, and keep them opted in.
3. After 14 days, **Dashboard → Apply for production** and answer the questionnaire.

Internal testing (up to 100 testers, no review wait) works for you and friends straight away and
needs none of this.

## 7. Every release after that

1. Bump `versionCode` (by 1) and `versionName` in `app/build.gradle.kts`. Play rejects a
   `versionCode` it has seen before.
2. Edit `.github/play/whatsnew/whatsnew-en-US` (what Play shows under *What's new*, 500 characters
   at most) and `.github/release-notes.md` for GitHub.
3. Merge, then tag: `git tag v1.2.0 && git push origin v1.2.0`.

The Release workflow then publishes the GitHub release with the APK, and uploads the bundle and
its R8 mapping file to the `PLAY_TRACK` track. To move a release to another track (for example
internal to closed testing), use **Promote release** in Play Console. **Run workflow** with a track
picked is only for uploading a version that has not reached Play yet, such as one tagged before
the secret was added.

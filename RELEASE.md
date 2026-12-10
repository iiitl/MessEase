# Releases, Play Store and Updates

MessEase ships through Google Play. This guide covers how to release a version with CI, how the Play Console is set up, the signing keys, and how installed apps get updated.

Read [How installed apps update](#-how-installed-apps-update) before you change the `Update/update` document in Firestore. A wrong value there can leave users stuck on an old version.

- [Releasing with CI](#-releasing-with-ci)
- [Play Console](#-play-console)
- [Signing keys](#-signing-keys)
- [How installed apps update](#-how-installed-apps-update)
- [Common tasks](#-common-tasks)
- [Troubleshooting](#-troubleshooting)

---

## 🚀 Releasing with CI

Releases are built, signed and uploaded by the **Create Android Release (APK & AAB)** workflow (`.github/workflows/release.yml`). Nobody builds a release by hand.

### Running a release

1. Open the repository's **Actions** tab and select **Create Android Release (APK & AAB)**.
2. Click **Run workflow**, keep the branch on `master`, and fill in the inputs:

   | Input | What it does |
   | :--- | :--- |
   | **Version bump type** | `patch` for fixes, `minor` for features, `major` for big changes. The `versionCode` always goes up by 1. |
   | **Play Store Track** | `internal`, `alpha` (closed testing), `beta` (open testing) or `production`. See [Tracks](#tracks). |
   | **In-app update priority** | `0` (default) to `5`. `4` or `5` makes the release a required update for Play installs of v1.4.12 and newer (see [Required Play updates](#2-required-play-updates-v1412-and-newer)). It can only be set here: the Play Console has no field for it. **`4` and `5` are only allowed on `production`**: the workflow refuses them on other tracks (see the warning under Required Play updates). |
   | **Also publish the APK as a GitHub Release** | Leave it off. Releases go to Play only. Tick it only if an APK on GitHub is really needed. |

3. Click **Run workflow**. A run takes about 5 to 10 minutes.

A production release then waits for Google's review, which can take from a few hours to a few days. It reaches users only after approval: check **Publishing overview** in the Play Console.

### What the workflow does

1. **Bumps the version** in `app/build.gradle.kts`: `versionName` by the chosen bump type, `versionCode` by 1. Nothing is committed yet.
2. **Builds** the App Bundle (`.aab`), plus an APK if a GitHub Release was asked for.
3. **Signs** the `.aab` with the upload key. An APK is signed by `.github/scripts/sign-apk-with-rotation.sh` with the legacy key and the upload key (APK key rotation), so GitHub installs of v1.2 and v1.4.x can install it over their app.
4. **Commits and tags** the bump. `master` only takes pull requests, so the workflow commits it on a `release/vX.Y.Z` branch, opens a pull request, merges it, deletes the branch and tags the commit `vX.Y.Z`. A failed build or signing leaves no version behind.
5. **Creates a GitHub Release** with the APK and AAB, only if asked. The release notes list the commits since the previous tag.
6. **Uploads** the `.aab` to the chosen Play track with the chosen in-app update priority, as a completed release.

### `master` is protected

`master` only accepts pull requests, admins included. Force pushes and deleting the branch are blocked. Pull requests need no approvals, so maintainers can merge their own.

The workflow's own bump pull request is opened and merged by `github-actions[bot]`. For that the job has `pull-requests: write`, and **Settings → Actions → General → Allow GitHub Actions to create and approve pull requests** must stay on.

### When a run fails

| Failed step | What to do |
| :--- | :--- |
| Anything before **Commit and Tag Version** | Nothing was changed. Fix the cause and run again. |
| **Commit and Tag Version** | Close any open `chore(release): bump version to …` pull request and delete its `release/vX.Y.Z` branch, then run again. If the bump was already merged, the next run simply takes the next version number. |
| **Upload to Google Play Store** | The bump is already on `master` and tagged. Fix the cause, which is usually something in the Play Console (see [Troubleshooting](#-troubleshooting)), and run again. That release gets the next version number. |

### Secrets

The workflow needs these in **Settings → Secrets and variables → Actions**:

| Secret | What it is |
| :--- | :--- |
| `KEYSTORE_FILE_BASE64` | The upload keystore, base64 encoded (`base64 -w 0 upload.jks`, or plain `base64` on a Mac). Its key is `3A:71…` (see [Signing keys](#-signing-keys)). |
| `KEYSTORE_PASSWORD` | The keystore's password. |
| `KEY_ALIAS` | The key's alias inside the keystore. |
| `KEY_PASSWORD` | The key's password. |
| `LEGACY_KEYSTORE_BASE64` | The keystore that signed v1.2 and older, base64 encoded (alias `androiddebugkey`, password `android`). Only used to sign a GitHub APK. |
| `PLAY_STORE_CREDENTIALS` | The JSON key of the Google Cloud service account that uploads to Play. In the Play Console, under **Users and permissions**, it needs permission to release to the tracks you use. |
| `GOOGLE_SERVICES_JSON_BASE64` | `app/google-services.json` for the Firebase project `messease-b3b3f`, base64 encoded. |
| `MESSEASE_JSON_BASE64` | `app/src/main/res/raw/messease.json`, base64 encoded. The app reads it to send push notifications. **It is not set**: release builds ship an empty file, so notifications sent from the app fail. Don't fill it with a service account key: anyone can unpack that key from a published APK. Sending should move to a server. |

---

## 🏪 Play Console

The app is **MessEase**, package `com.theayushyadav11.MessEase`. The Console moves its menus around from time to time. If a page below isn't where this guide says, search for its name in the Console's search box.

### Tracks

| Track | Who gets it | Notes |
| :--- | :--- | :--- |
| Internal testing (`internal`) | The testers on its email list | The quickest way to try a build on a real phone through Play. |
| Closed testing (`alpha`) | Invited testers | |
| Open testing (`beta`) | Anyone who joins the test | |
| Production (`production`) | Everyone in the selected countries | Google reviews every release. **Production → Countries / regions** must list at least one country, or the upload fails. |

A tester gets the highest version available on any track they belong to.

To move a release to another track, open the track it is on and use **Promote release**. If the release must have an in-app update priority, run the workflow straight to the target track instead, because the Console can't set the priority.

### Pages worth knowing

- **Publishing overview**: what is waiting for Google's review and what has been approved.
- **App integrity → Play app signing**: the app signing key and upload key certificates, and the Digital Asset Links JSON.
- **App bundle explorer**: every uploaded version. Under **Downloads** you can get the **Signed, universal APK** Play built for that version. This is the APK used to move GitHub installs onto Play (see [Common tasks](#-common-tasks)).
- **Users and permissions**: the service account used by the workflow.
- **App content / Data safety**: Play requires a privacy policy and an account deletion page. They are on the `gh-pages` branch and served by GitHub Pages at <https://iiitl.github.io/MessEase/privacy-policy.html> and <https://iiitl.github.io/MessEase/delete-account.html>.

---

## 🔑 Signing keys

Three keys matter. Android installs an update only if it is signed by the installed app's key, or by a key that rotated from it.

| Key | SHA-256 | SHA-1 | Where it is | Used for |
| :--- | :--- | :--- | :--- | :--- |
| **Play's original key** (`CN=Android, O=Google Inc.`) | `59:F6:7B:86:93:30:7B:D0:93:E9:79:9E:79:85:11:BC:4F:98:A0:15:79:95:E1:CF:49:35:A6:0E:EE:6B:0A:9E` | `FF:16:A9:A7:C1:F9:ED:81:A7:B8:0B:56:24:2F:F4:87:E9:A8:C3:50` | Held by Google. It can't be exported. | Play's original app signing key. Every install from Play starts with it. |
| **Upload key / current signing key** (`CN=Ayush Yadav, O=MessEase`) | `3A:71:6F:F4:88:B8:69:07:6C:29:90:56:51:37:FF:24:8D:7B:8B:9A:03:02:C1:59:16:12:11:20:F2:58:C7:6F` | `A0:CF:13:52:EA:4E:DC:67:CF:2D:ED:BB:BF:4F:68:4E:90:A3:1D:90` | `KEYSTORE_FILE_BASE64` | Signs every upload to Play. Since the key upgrade it is also Play's app signing key on Android 13 and newer. GitHub APKs v1.4.0 to v1.4.10 are signed with it. |
| **Legacy key** (`CN=Android Debug`) | `1E:15:BE:23:55:25:CA:D3:E6:25:DE:33:8F:CD:BC:DC:40:ED:B2:9A:F8:CA:F0:52:11:C0:F8:A3:35:87:42:DA` | `54:E4:F0:C0:08:24:7E:08:6C:E2:6D:11:E5:BB:EE:8D:CA:32:EE:B2` | `LEGACY_KEYSTORE_BASE64` | Signed the GitHub APKs of v1.2 and older. |

How they fit together:

- **Play signs what users download.** The app started with a key Google generated (`59:F6`). In December 2026 the app signing key was upgraded to `3A:71` (Play Console → Play app signing → **Upgrade your app signing key**). Since then:
  - On Android 13 and newer, Play signs with `3A:71` plus a proof that `59:F6` rotated to it (APK Signature Scheme v3.1).
  - On Android 12 and older, Play still signs with `59:F6` alone.
- **Play only updates installs that came from Play.** It offers an update only if the installed app's signing history starts with `59:F6`. Every GitHub APK starts with `1E:15` or `3A:71`, so Play shows those installs **Uninstall** but no **Update**.
- **Moving a GitHub install onto Play means uninstalling it and installing from Play** (see [Common tasks](#-common-tasks)). The GitHub v1.4.10 APK, signed with rotation `1E:15 → 3A:71`, is the only APK that installs over every older version. Keep its GitHub Release for anyone who has to move without uninstalling.
- **`3A:71` is now both the upload key and the app signing key.** If it leaks, someone can sign APKs that install over MessEase. Keep it only in the GitHub secret and an offline backup.
- **Firebase must know every key.** In the Firebase project `messease-b3b3f`, the Android app `com.theayushyadav11.MessEase` lists the SHA-1 and SHA-256 of all three keys under **Project settings → Your apps**. Google Sign-In fails for installs whose key isn't listed. The project also has a second, unused Android app called MessEase. Make sure you edit the one with this package name.

---

## 📲 How installed apps update

There are three ways an installed app gets a new version.

### 1. Play auto-update

Installs from Play update in the background on Play's schedule, like any other app. Nothing to do.

### 2. Required Play updates (v1.4.12 and newer)

At launch, the splash screen asks Play whether there is an update. If it was released with an **In-app update priority** of `4` or `5`, Play's full-screen update opens. If the user cancels it, the app closes. If Play fails or doesn't answer within 3 seconds, the app opens normally.

This only works for installs from Play, because Play doesn't answer for GitHub installs. Opening the app from the home-screen widget, a meal reminder or a notification also goes through the splash screen, so the check always runs. Play can take a while to offer a new release to a phone. To test it, clear the Play Store's cache, then open the app.

> **Warning:** a priority can't be changed after upload, and Play counts every version between the installed one and the latest, whatever track it was on. So a priority-5 build on `internal` would force every production user through the update screen at the next production release, even one uploaded at `0`. This is why the workflow refuses `4` and `5` on other tracks. Test this flow with `FakeAppUpdateManager` (see `PlayUpdatesTest`), not with a real upload.

The code is in `utils/PlayUpdates.kt` and `ui/splash/SplashScreen.kt`.

### 3. The update screen (Firestore `Update/update`)

Every version reads the Firestore document `Update/update` at launch. If it decides it is out of date, it shows the update screen.

| Field | Meaning | Current value |
| :--- | :--- | :--- |
| `version` | The version users should be on. | `1.4.10` |
| `url` | Where v1.2, v1.4.0, v1.4.6 and v1.4.7 send users. | The Play Store page |
| `storeUrl` | Optional. Where v1.4.10 and newer send users. If empty, they go to the app's Play Store page. | Not set |

What each installed version does with it:

| Installed version | Shows the update screen when | **Update** opens | **Skip** |
| :--- | :--- | :--- | :--- |
| v1.2, v1.4.0, v1.4.6, v1.4.7 | `version` is anything other than its own version | `url` | No |
| v1.4.1, v1.4.8 | `version` is newer | The Play Store page | No |
| v1.4.9 | `version` is newer and the user hasn't skipped before | The Play Store page | Yes, and it hides every later update too |
| v1.4.10 and newer | `version` is newer, and newer than the version the user skipped | `storeUrl`, or the Play Store page | Yes, for that version only |

Rules for editing the document:

- **Never delete `version` or `url`.** If `version` is missing, every version opens an error screen that only offers Exit. Versions up to v1.4.13 do the same when `url` is missing.
- **Raise `version` only after that version is approved and live in production.** Versions 1.4.1 and 1.4.8 have no Skip and open the Play Store. If Play doesn't have the version yet, their users are stuck on the update screen.
- **Keep `url` on the Play Store page and leave `storeUrl` empty,** so every update button opens Play. Older versions open `url` whenever `version` changes.
- **A GitHub install only sees Uninstall on the Play Store page.** Its users uninstall and install from Play once (see [Common tasks](#-common-tasks)). After that, Play updates them.

### Which APK installs over which

Users are asked to uninstall and install from Play. The table below explains why, and how to move without uninstalling if someone needs to.

| Installed from | Updated by Play? | To move it onto Play without uninstalling, install |
| :--- | :--- | :--- |
| Google Play, any version | Yes | Nothing needed |
| A Play-signed APK (from App bundle explorer) | Yes | Nothing needed |
| GitHub v1.2 or older (`1E:15`) | No | The GitHub v1.4.10 APK first, then a Play-signed APK |
| GitHub v1.4.0 to v1.4.9 (`3A:71`) | No | A Play-signed APK |
| GitHub v1.4.10 (`1E:15 → 3A:71`) | No | A Play-signed APK |

Each step installs over the app and keeps its data, with no uninstall. A Play-signed APK installs over a GitHub install only on Android 13 and newer. On older Android, Play signs with `59:F6` alone, which a GitHub install doesn't recognise.

---

## 🧭 Common tasks

**Ship a normal release.** Run the workflow to `production` with priority `0`. Play installs update on their own. Raising `version` in `Update/update` once the release is live also nudges older installs.

**Ship an urgent fix.** Run the workflow to `production` with priority `4` or `5`, so Play installs of v1.4.12 and newer must update. Once it is approved, raise `version` to it so older versions show the update screen too.

**Move users onto Play.** Ask everyone, whatever version they have, to do this once:

1. Open the Play Store page (<https://play.google.com/store/apps/details?id=com.theayushyadav11.MessEase>).
2. Tap **Uninstall**, then **Install**. If Play shows **Update** instead, the install is already from Play and updating is enough.
3. Open MessEase and log in again. Uninstalling only clears what the app kept on the phone. Everything else is on the server.

To move someone without uninstalling, give them the **Signed, universal APK** from **App bundle explorer → Downloads** (see [Which APK installs over which](#which-apk-installs-over-which)).

**Try a build on a phone.** Run the workflow to `internal` with priority `0` and install the build from Play as a tester. Don't sideload a CI build if you want Play updates on that phone afterwards: only Play-signed APKs keep getting them.

---

## 🔧 Troubleshooting

| Problem | Cause and fix |
| :--- | :--- |
| Play shows **Uninstall** / **Open** but no **Update**, or says the app wasn't installed from Google Play | The install isn't from Play. Tap **Uninstall**, then **Install**, and log in again. |
| "App not installed" or "package conflicts with an existing package" (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`) | The APK's key isn't in the installed app's signing history. For example, v1.2 can't take a Play-signed APK directly: install the GitHub v1.4.10 APK first. |
| Upload fails with "Release in track targeting no countries" | Add countries under **Production → Countries / regions**, then run again. |
| The workflow fails at **Commit and Tag Version** | See [When a run fails](#when-a-run-fails). |
| The required update never appears | Check three things: the install is from Play, it is v1.4.12 or newer, and the release was uploaded with priority `4` or `5`. Play can take a while to offer a release, and clearing the Play Store's cache helps. |

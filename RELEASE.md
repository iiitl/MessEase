# Android Release Guide

This project uses an automated GitHub Actions workflow (`.github/workflows/release.yml`) to gracefully handle version bumping, building, signing, and releasing the Android application to both GitHub Releases and the Google Play Store.

## How It Works

When you manually trigger the **Create Android Release (APK & AAB)** workflow from the GitHub `Actions` tab, it completes the following sequence of operations:

1. **Auto-Versioning**: Parses `app/build.gradle.kts` and dynamically bumps the `versionName` (Patch, Minor, or Major based on your input), whilst incrementing the `versionCode` by 1.
2. **Commit and Tag**: Once the builds are signed (step 4), the modified gradle files are committed via a `github-actions[bot]` user on a `release/vX.Y.Z` branch. `master` only takes pull requests, so the workflow opens one for the bump, merges it, and tags the commit with the new release version. A failed build or signing leaves no version behind.
3. **Build Step**: An unsigned `.apk` (useful for quick side-loading installs) and an unsigned Android App Bundle `.aab` (required by Play Store) are compiled.
4. **App Signing**: Takes those unsigned builds and signs them with the keystores provided as base64 GitHub Secrets. The `.aab` is signed with the upload key through the `r0adkll/sign-android-release` action. The `.apk` is signed by `.github/scripts/sign-apk-with-rotation.sh` with both the old key and the upload key (APK key rotation), so installs signed with either key can update without uninstalling on Android 9 and newer. On Android 7 and 8 only installs of v1.2 and older can.
5. **GitHub Release** (only when **Also publish the APK as a GitHub Release** is ticked): Uses that specific tag name to automatically draft a GitHub Release containing both the signed `.apk` and signed `.aab`. It dynamically generates release notes based on the commits since the last tag. Releases go to Play only by default; the `v1.4.10` GitHub Release must stay, because it is the APK that moves installs of v1.2 and older onto the new key (see *Forcing an Update*).
6. **Play Store Publication**: Pushes the newly signed `.aab` directly to your desired Google Play Console release track, with the chosen in-app update priority.

---

## 🔒 Configuration Requirements

To successfully run this pipeline without any missing keys or Play Store errors, you **must populate the following items** inside your GitHub Repository's **Settings -> Secrets and variables -> Actions** as "Repository secrets":

| Secret Name | Description |
| :--- | :--- |
| `KEYSTORE_FILE_BASE64` | The Base64 encoded string of your Android Keystore (`.jks` or `.keystore`) file. You can generate this by running `base64 -w 0 my-release-key.jks > encoded.txt` locally (or without `-w 0` on Mac). |
| `KEYSTORE_PASSWORD` | The password used to lock your entire Keystore file. |
| `KEY_ALIAS` | The specific alias name given to your App Signing Key inside the keystore. |
| `KEY_PASSWORD` | The password configured specifically for your key alias. |
| `LEGACY_KEYSTORE_BASE64` | The Base64 encoded keystore that signed v1.2 and older (alias `androiddebugkey`, password `android`). The APK is signed with it and the upload key through key rotation, so those installs can update in place. |
| `PLAY_STORE_CREDENTIALS` | The raw JSON payload of your Google Cloud Service Account that has explicitly been granted "Release Manager" permissions on your Google Play Console configuration. |

---

## 🚀 Triggering a Release

Follow these steps to ship a new version:
1. Navigate to the **Actions** tab located under your repository's top navigation bar.
2. On the left sidebar list of Workflows, select **Create Android Release (APK & AAB)**.
3. On the right side of the screen, click the **Run workflow** dropdown button.
4. Choose the specific **Version bump type** (e.g. `minor` if introducing a new feature, `patch` for a bugfix).
5. Choose your target **Play Store Track** (Internal, Alpha, Beta, or Production).
6. Choose the **In-app update priority**, from `0` (default) to `5` (most urgent). `4` or `5` makes the release a required update: Play installs of v1.4.12 and newer show Play's full-screen update when they open and close if it is cancelled (see *Forcing an Update*). The Play Console has no field for it, so it can only be set here.
7. Leave **Also publish the APK as a GitHub Release** unticked unless an APK on GitHub is needed.
8. Click **Run workflow**.

The workflow typically takes 3-10 minutes. Once you see a completely green checkmark, your latest code is securely released!

---

## 📲 Forcing an Update

At launch the app reads the Firestore document `Update/update`:

| Field | Meaning |
| :--- | :--- |
| `version` | The latest version. Older installs show the update screen. Raise it only once that version is live everywhere the links below point to. |
| `url` | Where versions before 1.4.10 send users. Keep it on the `v1.4.10` GitHub APK (`https://github.com/iiitl/MessEase/releases/download/v1.4.10/app-release-unsigned-signed.apk`): installs of v1.2 and older are signed with the old key, and only that APK (signed with key rotation) can update them. From 1.4.10 they update through Play. |
| `storeUrl` | Optional. Where v1.4.10 and newer send users. Defaults to the app's Play Store page. |

Play installs of v1.4.12 and newer are also updated through Play's In-App Updates: a release published with an **In-app update priority** of `4` or `5` shows Play's full-screen update at launch, and the app closes if it is cancelled. Lower priorities leave it to Play's auto-update and the document above. Play only offers this to installs it made, so GitHub APKs still depend on `Update/update`.

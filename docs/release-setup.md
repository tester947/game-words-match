# Publishing setup

The game builds and runs without any of this, using Google's test ads. You need it once, before the first Google Play release.

**Never paste passwords or the signing key into a chat, an issue or a file in this repository.** This repository is public.

## 1. AdMob

1. In [AdMob](https://apps.admob.com), add an Android app. Choose "No" if it is not on Google Play yet.
2. Create three ad units in it: **Banner**, **Interstitial** and **Rewarded**.
3. Copy the app ID (it contains `~`) and the three ad unit IDs (they contain `/`).
4. Under **Privacy & messaging**, create the European regulations message. The app shows it when it is needed.

**On Windows, one script does steps 2 and 3.** With the [GitHub CLI](https://cli.github.com) and Android Studio installed, run this from the repository folder:

```
powershell -ExecutionPolicy Bypass -File scripts\setup-github.ps1
```

It creates the signing key, stores the secrets, and asks for the AdMob IDs and privacy policy link. You can run it again later to fill in anything you skipped. The key and its password are kept in `Documents\WordHuntSigning`. If that folder already has a key, the script uses it. Back the folder up somewhere private.

## 2. Signing key

Google Play needs every release signed with the same key. On your own computer, with Java installed:

```
keytool -genkeypair -v -keystore wordhunt-release.jks -alias wordhunt -keyalg RSA -keysize 4096 -validity 10000
```

Keep `wordhunt-release.jks` and its password somewhere safe and backed up.

## 3. GitHub variables and secrets

Open **Settings > Secrets and variables > Actions** in this repository. AdMob IDs go under **Variables**, because anyone can read them inside a published app. The signing details go under **Secrets**.

| Name | Where | Value |
| --- | --- | --- |
| `ADMOB_APP_ID` | Variable | AdMob app ID, `ca-app-pub-…~…` |
| `ADMOB_BANNER_ID` | Variable | Banner ad unit ID |
| `ADMOB_INTERSTITIAL_ID` | Variable | Interstitial ad unit ID |
| `ADMOB_REWARDED_ID` | Variable | Rewarded ad unit ID |
| `PRIVACY_POLICY_URL` | Variable | Web address of your privacy policy |
| `ADMOB_AGE_TREATMENT` | Variable, optional | `CHILD` (default), `TEEN` or `UNSPECIFIED`. See step 5 |
| `ANDROID_KEYSTORE_BASE64` | Secret | The key file as text (see below) |
| `KEYSTORE_PASSWORD` | Secret | Keystore password |
| `KEY_ALIAS` | Secret | `wordhunt` |
| `KEY_PASSWORD` | Secret | Key password, usually the same as the keystore password |

On Mac or Linux with the [GitHub CLI](https://cli.github.com) installed, `scripts/setup-github.sh` asks for each value and stores it in the right place, including the key file. To do it by hand, turn the key file into text with `base64 -w0 wordhunt-release.jks` on Linux, `base64 -i wordhunt-release.jks` on a Mac, or `[Convert]::ToBase64String([IO.File]::ReadAllBytes("wordhunt-release.jks"))` in Windows PowerShell.

`PLAY_SERVICE_ACCOUNT_JSON` from the blueprint is not used, because this version is uploaded to Google Play by hand.

## 4. Build the release

After the code is on `main`, open **Actions > Release > Run workflow**. It stops with a clear message if a value is missing or is still a test ID. When it finishes, download the `.aab` file from the run and upload it in Play Console.

The app ID is `com.wordhunt.englishmaster`. It can never change after the first upload, so change `applicationId` in `app/build.gradle.kts` before then if you want a different one.

## 5. Google Play Console

- **Premium purchase:** create a one-time product with the ID `premium_ad_free` and set its price. Until it exists, the shop shows "Not available right now".
- **Target audience:** the ads are set up for children by default, which is the safest choice but usually earns less. If you tell Google Play that the game is only for people aged 13 and over, you can set `ADMOB_AGE_TREATMENT` to `TEEN` or `UNSPECIFIED`. The two must match. If you include under-13s, Google's Families policy applies. An app only for children must also drop the advertising ID permission (`com.google.android.gms.permission.AD_ID`), which the ads SDK adds by itself.
- **Privacy policy:** needed for any app with ads.
- **Data safety form:** the game itself sends nothing. Declare what AdMob and Play Billing collect, using Google's published guidance for each.

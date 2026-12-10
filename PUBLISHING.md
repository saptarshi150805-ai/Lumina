# Publishing Lumina

Last checked: December 2026. Rules change. Each fact below names where it came from, so you can recheck it.

## Read this first: what Lumina is, and what it is not

Lumina is a **single-user music player** with an on-device next-song model. Its music comes from three open sources (Openverse, Internet Archive, Jamendo), from files on the user's own phone, and from 30 invented demo songs.

It is **not yet a Spotify-style platform**. Spotify and similar services have things Lumina does not:

- A licensed catalogue of commercial music (signed with labels and publishers, or through a distributor). Open sources do not have songs like "Perfect" by Ed Sheeran, and nothing in this project can legally add them.
- A server: accounts, sync across devices, a shared catalogue, payments, moderation, takedowns.
- Years of listening data. The model here learns from one person on one phone.

What you can honestly publish today is "a free player and discovery app for openly licensed music". That is a real thing, and it can go on Google Play if the steps below are done.

## Step 0: try it on your own phone first

1. Follow "Get the APK" in `README.md` (GitHub Actions is the easiest, no installs).
2. Install `app-debug.apk` and check: search online (Profile > Music sources, add a free Jamendo client ID), play a result, lock the screen and confirm audio keeps playing, import a file in Library > Local files.
3. If search says "Online sources cannot be reached", the sources are refusing requests from the app's `file://` page. That has never been tested on a real phone. Tell me and the fix is to make the requests from the Java side.

Installing over USB with `adb install` needs no Google registration. Installing by tapping a downloaded APK works today, but see the next section.

## Android developer verification (new in 2026)

Google is rolling out identity checks for developers whose apps are installed on certified Android devices. From Android's FAQ (https://developer.android.com/developer-verification/guides/faq):

- Enforcement started **30 September 2026** in selected regions, on certified devices running Android 8 or higher, for participating stores. Global rollout begins in **2027**.
- Sideloaded apps (an APK someone taps to install) were **not** covered by the September 2026 requirement. The page recommends preparing before 2027.
- Installing with **ADB** never needs verification.
- A **limited distribution** account needs no ID and no fee. It lets you share an app with a small set of specific devices (the FAQ says up to 50). It was described as "launching in August".
- Full distribution costs a one-time **US$25** in the Android Developer Console. Organizations need a D-U-N-S number (up to 28 days).
- Power users will get an "advanced flow" to install unverified apps (developer mode, a wait of one day, then confirmation).

What this means for you: sharing the APK file with friends works now, but expect to need a verified developer account or the limited-distribution route during 2027. Google Play distribution needs a registered account anyway.

## Google Play, step by step

1. **Create a Play Console developer account.** One-time US$25 fee. You must be 18 or older. Google may ask for a government ID and a card in your legal name. Source: https://support.google.com/googleplay/android-developer/answer/6112435
2. **Know the testing rule.** A *personal* account created after 13 November 2023 must run a closed test with **at least 12 testers opted in continuously for 14 days** before it can apply for production access. Source: https://support.google.com/googleplay/android-developer/answer/14151465 . That page does not say whether organization accounts are exempt; check the Console. Plan for about three weeks from your first upload to a public listing.
3. **Make a signing key once.** Keep the file and passwords somewhere safe (not in the project):
   `keytool -genkeypair -v -keystore lumina-upload.jks -alias lumina -keyalg RSA -keysize 2048 -validity 10000`
   Use Play App Signing (the Console offers it when you create the app). Your key is then an *upload* key, which Google can reset if you lose it.
4. **Add four GitHub secrets** (repo > Settings > Secrets and variables > Actions): `LUMINA_KEYSTORE_B64` (output of `base64 -w0 lumina-upload.jks`), `LUMINA_KEYSTORE_PASSWORD`, `LUMINA_KEY_ALIAS`, `LUMINA_KEY_PASSWORD`. Optionally `JAMENDO_CLIENT_ID` to bake a Jamendo ID into the build.
5. **Run the "Build APK and AAB" workflow.** It now also makes `app-release.aab`. Play takes the `.aab`, not the APK.
6. **Create the app** in the Console (default language, free app, app name). Upload the `.aab` to **Closed testing**, add 12+ testers (Google Groups or email lists), and send them the opt-in link.
7. **Fill in the app content forms.** The privacy policy link, Data safety, content rating, target audience, ads declaration. Play asks every app to complete the Data safety section; see https://support.google.com/googleplay/android-developer/answer/10787469
8. **Store listing:** short and long description, screenshots (phone), 512x512 icon, 1024x500 feature graphic. Describe the app as it is ("plays openly licensed music"), not as a Spotify rival.
9. After 14 days with 12+ testers, apply for **production access**, upload the same bundle to Production, and roll out.
10. Raise `versionCode` in `app/build.gradle` for every upload. Play needs the target API to be current: this project targets **API 36**, which Play requires for new apps and updates.

## Privacy policy: what to say (true for this build)

Host the text on any public web page (a GitHub Pages page works) and link it in the Console.

- Your song list, playlists, profile (name, artists, genres), listening history, listening time and the model's weights are stored **on the device only**. There is no Lumina server and no account.
- The app contacts **Openverse, Internet Archive and Jamendo** when the user searches or opens genre and artist pages, and loads fonts from **Google Fonts**. Those services see the device's IP address and the search terms. The Jamendo client ID, if used, goes to Jamendo.
- The user's region is guessed from the device time zone and language. No GPS and no location permission.
- Local files the user imports are copied into the app's storage and never uploaded.
- Deleting the app deletes its data.

If you later add accounts, analytics, ads or a server, the policy and the Data safety form must change first.

## Music licensing: the part that decides whether you can go public

- **Jamendo.** Their API is free for **non-commercial** use only. Terms require attribution and a link back, and the API is not designed for storing tracks for offline use. If the app ever shows ads, takes payment or promotes a business, you need a commercial licence from Jamendo. Read their current API terms before launch: https://developer.jamendo.com
- **Openverse.** It indexes Creative Commons and public-domain works. Licences differ per track (BY, BY-SA, NC, ND and so on). The app shows each track's licence and a link to the source. Keep that visible. If you ever monetize, filter out NC (non-commercial) tracks.
- **Internet Archive.** Items carry many licences, some unclear. The app only requests items marked Creative Commons or public domain, but the metadata is uploader-supplied. I could not find a published API terms page to cite. Check https://archive.org/about/terms.php yourself.
- **User's own files.** The app plays what the user imports. That is the user's responsibility, and it should say so in the listing.

## Honest checklist: ready, not ready

Ready:
- The next-song model (see `MODEL.md`) is built, runs on the device in under 2 ms per prediction, and passes its tests.
- The web app passes its four browser test suites.
- The Android wrapper compiles against API stubs (syntax and types only).

Not ready, in this order:
1. **Never built or run on a real phone.** The first build may need small fixes (Gradle versions, a manifest detail, a WebView setting).
2. **Online sources unverified from the app's `file://` origin** (CORS). If blocked, route the requests through Java.
3. **No lock-screen controls or Bluetooth/headset buttons.** A music app is expected to have them. This needs a MediaSession in the native service.
4. **No privacy policy page, store graphics, or developer account yet.**
5. **Licensing for a wider catalogue** (and a server) if you want it to feel like Spotify.
6. **Spotify connection is not built.** It would need your own app registered with Spotify and, as far as I know, a Premium account to play full tracks. I have not checked Spotify's current developer terms (including what you may do with its data and whether a public app needs their approval), so read them before building it.

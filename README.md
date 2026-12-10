# Lumina for Android

A WebView app that loads `app/src/main/assets/index.html`. With internet access it searches Openverse, Internet Archive and Jamendo for openly licensed music (Creative Commons or public domain) and plays it. The song list, profile, playlists, listening stats and the next-song model all live on the device.

**Status: built and tested in a browser, never built or run on a real phone by its author.** The web page passes its own test suites (search, playback, local files, stats, model). The Android wrapper (background playback service, insets, back gesture, signing) compiles against API stubs only. Expect to fix small things on the first real build.

## Get the APK (to try it on your own phone)

**A. GitHub, no installs:** create a GitHub repo, upload this folder's contents to `main`, open Actions > "Build APK" > Run workflow. When it finishes, download the `lumina-builds` artifact, unzip it and install `app-debug.apk` (allow installs from your browser or file manager when asked).

**B. Android Studio:** File > Open this folder, wait for Gradle sync, then Build > Build APK(s). Output: `app/build/outputs/apk/debug/app-debug.apk`.

**C. Command line:** JDK 17 and the Android SDK installed, then `./gradlew assembleDebug`. To put it on a phone over USB: `adb install app/build/outputs/apk/debug/app-debug.apk` (installs over ADB need no developer verification).

## Release builds (for Google Play)

Play needs a signed Android App Bundle (`.aab`), not a debug APK. See `PUBLISHING.md` for the whole path. In short: create an upload key once, add four GitHub secrets (`LUMINA_KEYSTORE_B64`, `LUMINA_KEYSTORE_PASSWORD`, `LUMINA_KEY_ALIAS`, `LUMINA_KEY_PASSWORD`), run "Build APK" again, and the run also produces a signed release APK and `app-release.aab`. Check `.github/workflows/build-apk.yml` for the exact secret names the workflow reads.

## What the Android wrapper adds over the web page

- Foreground media-playback service, so audio keeps playing with the screen off. A notification shows the current song. There are no lock-screen transport buttons yet.
- Edge-to-edge layout with system-bar insets, and the Android back gesture (including Android 14+ predictive back) handled through the page.
- Share button in the player (next to the heart). It opens the phone's share sheet, so the song's text can go to WhatsApp, Instagram, Telegram, Messages, email and any other app that accepts text. Online tracks share the title, artist, licence and a link to the source page. Demo songs and files from the phone share text only; the audio file is never sent.
- Audio file picker for Library > Local files.
- Optional Jamendo client ID baked in at build time: `./gradlew assembleDebug -PjamendoClientId=YOUR_ID` or the `JAMENDO_CLIENT_ID` environment variable (in GitHub, a secret of that name). Without it the user pastes their own in Profile > Music sources.
- Target and compile SDK 36, which Google Play requires for new apps and updates.

## Known gaps

- The song catalogue is 30 invented demo songs (synthesized audio) plus whatever the user searches from the three open sources and imports from the phone. There is no server, no accounts, no sync between devices.
- Playback of web results needs the three sources to allow requests from the app's `file://` page. This is untested in a real WebView. If a source refuses, search shows "Online sources cannot be reached" and the fix is to route requests through the native side.
- Not connected to Spotify.
- Commercial songs (for example "Perfect" by Ed Sheeran) are not in these sources and will not appear.

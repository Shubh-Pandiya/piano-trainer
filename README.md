# Piano Trainer (Android)

A personal, offline-first beginner piano/keyboard trainer for Android. It has a 7-day first-week course of
short (~10 min) active lessons, an audible multi-touch keyboard, and real-keyboard transfer tasks.
There's no app account, and progress is stored on the device. There are no ads and no analytics.

> It aims for fast, *measurable* progress. It can't promise mastery or a fixed timeline.

## What's in it

- **Practice studio:** twelve simplified right-hand arrangements with finger numbers and sargam, easiest first:
  Mary Had a Little Lamb, Twinkle Twinkle Little Star, Alankar 1, Ode to Joy, Jingle Bells (chorus), Alankar 2,
  Brahms' Lullaby, Happy Birthday, Minuet in G (in C), Canon in D (simplified), Für Elise (opening) and Raag Yaman
  aaroh–avroh. Melodies are public domain or traditional; no lyrics are included. Sargam key labels and Hindi
  (हिन्दी) text are optional toggles; a short guide covers swar, saptak, taal and thaat. Sa is anchored to C.
- **Play on a real piano:** tap **Use piano mic** in supported exercises, allow microphone access, and stay
  quiet for the brief noise check. Play one note at a time; the cents readout shows how close it is to standard
  tuning. Start timed runs in a quiet room and follow the visual count-in/beat (the app mutes clicks while
  listening). Use touch for chords. Live mic audio is processed on-device and is not saved or sent anywhere.
  The separate **Record take** control saves one local recording up to two minutes for playback and deletion.
- **Tablet-first practice:** on wide screens, landscape gives you a navigation rail, two-pane dashboard and
  progress screens, and an exercise outline alongside the lesson. Most activities expand the keyboard to
  G2–F5 while find-all exercises keep the same C3–C5 range across devices so the prompts and scoring agree.
- **Week one (Days 1–7):** keyboard geography → finger numbers → right-hand C position → quarter/half/whole
  notes → left-hand C position → an original melody (*Morning Steps*) → C major chords and hand alternation
  (*Echo Walk*) → hands together (*Little Lantern*) → a mixed checkpoint. All the musical examples are original
  and simple.
- **Every session:** a spaced-retrieval warm-up of due skills → new material → an interleaved mix of earlier
  and new skills → a real-keyboard transfer task → a summary, plus "when and where will you practise next?".
- **APP-CHECKED vs SELF-CHECK:** on-screen tasks (find keys, quizzes, untimed and timed playing, beat
  tapping) are scored by the app. Real-keyboard tasks are rated by you and stored separately. The app can't
  see your hands, so it doesn't check posture or which finger you used.
- **Feedback:** wrong notes say which key it should be, which finger to use, and which way to move. Timed runs
  report on-time, off-beat, wrong and missed notes, plus any rushing or dragging tendency.
- **Tempo ladder:** the tempo goes up 6 BPM only after two runs in a row at 90% or better, and drops after a
  run below 70%.
- **Spaced review:** skills use expanding intervals (1, 2, 4, 7, 14, 30 days), driven by your *first-attempt*
  score. A brand-new skill always comes back the next day.
- **Timing calibration:** the steady-beat task estimates how early or late your taps land on the device and
  uses that offset in later timed scores.
- **Progress screen:** first-try vs best score (and BPM) per exercise, skill strength and next review date,
  and session history.
- The in-app "How this app teaches" screen separates well-supported *general* learning evidence (retrieval,
  spacing, feedback, interleaving, implementation intentions) from the smaller *piano-specific* evidence and
  from common teaching practice.

## Install on your tablet or phone (sideload)

No GitHub account or token is needed: the repository and its releases are public.

1. On your device, open the [latest release](https://github.com/Shubh-Pandiya/piano-trainer/releases/latest)
   in any browser.
2. Under **Assets**, download `piano-trainer-v<version>-vc<code>.apk`. Optionally compare its SHA-256 with the
   `.sha256` file and the signing certificate fingerprint in the release notes.
3. Open it. Android asks you to allow "Install unknown apps" for the browser or Files app. Allow it, install,
   then turn the permission off again if you like.
4. On One UI, if Auto Blocker is preventing installation, turn it off temporarily in Settings → Security and
   privacy → Auto Blocker and turn it back on after installation.

Install over the existing release without uninstalling it to keep your progress. Use landscape for the largest
keyboard and the tablet layout. Turn up media volume for the keys and metronome.

**Coming from v1.3.0 or earlier without a token?** Those versions can only check for updates with a saved token,
so install v1.4.0 once by hand (steps above). From v1.4.0 on, updates are found automatically.

## In-app updates

From v1.4.0 the app checks the public releases automatically; no token or account is needed:

- When you open the app or come back to it, at most every 4 hours. If a newer release exists, an
  **Update available — please update** dialog appears with the version and short release notes.
  **Update now** downloads and verifies it, then hands over to Android's install confirmation. **Later**
  hides that version's prompt for 24 hours (a newer version prompts at once). Lessons are never interrupted.
- Once a day in the background (WorkManager, only on a connected network), posting one system notification
  per new version. Tapping it opens the same dialog. Android asks for notification permission once: on the home
  screen after your first finished session, or when you tap **Later**. If you deny it, you still get the
  in-app dialog.
- Offline, or if GitHub's hourly limit for anonymous requests is reached, automatic checks stay quiet and try
  again later. **Settings → App updates → Check now** shows the reason.
- Nothing installs silently. The first in-app install asks you to allow "Install unknown apps" for Piano Trainer.

An **access token is optional** (Settings → App updates). It only raises GitHub's rate limit. If you add one,
create a fine-grained token restricted to `piano-trainer` with **Contents: Read-only** and an expiry. If GitHub
rejects a saved token, the app falls back to the anonymous check.

Debug builds include an adb-only test hook (`DebugUpdateReceiver`, guarded by the `DUMP` permission) that
simulates an available update. Release builds don't contain it.

Security properties:
- An optional token is encrypted with a non-exportable AES-GCM key in the **Android Keystore**, excluded from backups
  and device transfer, and kept out of screenshots on the Settings screen (FLAG_SECURE). The app never logs or
  bundles it.
- Requests go over HTTPS only, cleartext is disabled, and only system CAs are trusted. Redirects are followed
  manually and must stay on an exact allowlist (`api.github.com`, `objects.githubusercontent.com`,
  `release-assets.githubusercontent.com`, `github-releases.githubusercontent.com`). If a token is saved, the
  `Authorization` header is **only** sent to `api.github.com`, never to redirect targets.
- Before handing the file to Android, the app checks that it has the **same package ID**, a **higher version
  code**, and the **same signing certificate** as the installed app, and that the size matches the release
  asset. Android's PackageInstaller verifies the signature again and requires user confirmation
  (`USER_ACTION_REQUIRED`).
- If a token is leaked, revoke it on GitHub. It can only read this one repository's contents.

## Build from source

Requirements: JDK 17+ (built with JDK 21), Android SDK platform 37, and the included Gradle wrapper (Gradle 9.8.2,
AGP 9.3.1). The app uses Material Components and AndroidX. Devices need Android 11 (API 30) or later.

```bash
echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties   # or set ANDROID_HOME
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
# Debug APK: app/build/outputs/apk/debug/app-debug.apk (package com.shubh.pianotrainer.debug)
```

The debug build uses a separate package ID (`.debug`) and the debug key, so it installs alongside the release
app and refuses release updates by design.

### Releases and signing

- Release builds are signed with one **stable** key kept outside the repository at
  `~/.piano-trainer-signing/` (`piano-trainer-release.jks` and `signing.properties`), or wherever
  `PIANO_SIGNING_PROPS` points. **Back this folder up somewhere safe and private.** If it's lost, installed copies
  can't be updated; you'd have to uninstall them, which deletes local progress.
- The certificate fingerprint is pinned in `release-signing-cert.sha256`. `scripts/release.sh` refuses to publish
  an APK signed with any other key, and refuses if the repository isn't public (the app reads releases
  anonymously).
- To release: bump `appVersionCode` (it must increase) and `appVersionName` in `gradle.properties`, commit,
  push, then run `env -u GH_TOKEN -u GITHUB_TOKEN scripts/release.sh` with `gh` signed in as Shubh-Pandiya.

## Project layout

- `app/src/main/java/.../core/`: pure-Java logic (curriculum, session planner, spaced review, tempo ladder,
  scoring, progress storage format, update security policy), all unit-tested in `app/src/test/`.
- `.../ui/`: activities, the keyboard view, the rhythm strip, and offline tone/metronome synthesis
  (SoundPool, generated on device).
- `.../update/`: optional Keystore token vault, allowlisted HTTPS client, and update check, verification and installation.

## Verification status

- Exercised the redesigned onboarding, dashboard, Day 1 through the summary, Day 2 timed play, progress, dark
  mode and rotation on an **Android 17 (API 37) emulator** at tablet dimensions.
- Installed the signed v1.1.0 APK over the published v1.0.0 APK on the emulator via ADB. Lesson completion,
  scores and the saved practice plan were retained.
- Token-free in-app update, end to end on an Android 16 (API 36) emulator at tablet size, against the real public
  v1.4.0 release. The emulator first ran published v1.3.0, then a local, never-published build of the v1.4.0 code
  with version code 5. That build showed the update pop-up and, after a forced daily check, the system
  notification. Update now downloaded and verified the APK and asked for "Install unknown apps", and Android's
  install confirmation followed. The installed APK was byte-identical to the release, and onboarding data was kept.
  The emulator trusted the host's HTTPS-inspection proxy root CA. Without that root, the app correctly refuses
  the intercepted connection.
- Audio latency, touch feel, and One UI specifics (Auto Blocker, edge panels, gesture navigation) have not
  been verified on a physical Galaxy Tab S10 FE+.

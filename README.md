# Piano Trainer (Android)

A personal, offline-first beginner piano/keyboard trainer for Android. It has a 7-day first-week course of
short (~10 min) active lessons, an audible multi-touch keyboard (C3–C5), and real-keyboard transfer tasks.
There's no account, and progress is stored only on the phone. There are no ads and no analytics.

> It aims for fast, *measurable* progress. It can't promise mastery or a fixed timeline.

## What's in it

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
- **Latency calibration:** the steady-beat task measures your phone's touch-plus-audio delay so timing scores
  are fair.
- **Progress screen:** first-try vs best score (and BPM) per exercise, skill strength and next review date,
  and session history.
- The in-app "How this app teaches" screen separates well-supported *general* learning evidence (retrieval,
  spacing, feedback, interleaving, implementation intentions) from the smaller *piano-specific* evidence and
  from common teaching practice.

## Install on your phone (sideload)

1. On the phone, open the private release in the GitHub app or a browser where you're signed in as
   Shubh-Pandiya: `https://github.com/Shubh-Pandiya/piano-trainer/releases`.
2. Download `piano-trainer-v<version>-vc<code>.apk`. Optionally compare its SHA-256 with the `.sha256` file.
3. Open it. Android asks you to allow "Install unknown apps" for the browser or Files app. Allow it, install,
   then turn the permission off again if you like.
4. On One UI, Auto Blocker (Settings → Security and privacy → Auto Blocker) blocks sideloading. Turn it off
   temporarily to install.

Lessons run in landscape. Turn up media volume, because keys and the metronome use the media stream.

## In-app updates (private releases)

1. Create a **fine-grained personal access token** on github.com → Settings → Developer settings →
   Fine-grained tokens:
   - Resource owner: `Shubh-Pandiya`; Repository access: **Only select repositories** → `piano-trainer`
   - Permissions: **Contents: Read-only** (nothing else); expiration of your choice, for example 90 days.
2. In the app: **App updates** → paste the token → **Save token**. Do this on the phone only, and never share
   the token in chats or files.
3. The app checks at most once a day, and only while a token is saved; you can also tap **Check for update**.
   A banner appears on the home screen when an update is available. Updates always use **Download & verify** →
   **Install**, and Android shows its own confirmation. Nothing installs silently.

Security properties:
- The token is encrypted with a non-exportable AES-GCM key in the **Android Keystore**, excluded from backups
  and device transfer, and kept out of screenshots on the Updates screen (FLAG_SECURE). The app never logs or
  bundles it.
- Requests go over HTTPS only, cleartext is disabled, and only system CAs are trusted. Redirects are followed
  manually and must stay on an exact allowlist (`api.github.com`, `objects.githubusercontent.com`,
  `release-assets.githubusercontent.com`, `github-releases.githubusercontent.com`). The `Authorization`
  header is **only** sent to `api.github.com`, never to redirect targets.
- Before handing the file to Android, the app checks that it has the **same package ID**, a **higher version
  code**, and the **same signing certificate** as the installed app, and that the size matches the release
  asset. Android's PackageInstaller verifies the signature again and requires user confirmation
  (`USER_ACTION_REQUIRED`).
- If a token is leaked, revoke it on GitHub. It can only read this one repository's contents.

## Build from source

Requirements: JDK 17+ (built with JDK 21), Android SDK platform 36, and the included Gradle wrapper (Gradle 9.8.2,
AGP 9.3.1). There are no third-party runtime dependencies.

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
  an APK signed with any other key, and refuses if the repository isn't private.
- To release: bump `appVersionCode` (it must increase) and `appVersionName` in `gradle.properties`, commit,
  then run `scripts/release.sh` while logged in to `gh` as Shubh-Pandiya.

## Project layout

- `app/src/main/java/.../core/`: pure-Java logic (curriculum, session planner, spaced review, tempo ladder,
  scoring, progress storage format, update security policy), all unit-tested in `app/src/test/`.
- `.../ui/`: activities, the keyboard view, the rhythm strip, and offline tone/metronome synthesis
  (SoundPool, generated on device).
- `.../update/`: Keystore token vault, allowlisted HTTPS client, and update check, verification and installation.

## Verification status

- Unit tests (16) and Android lint (no errors) pass.
- Manually exercised on an **Android 17 (API 37) emulator** (Pixel-style system image), not on a physical
  Samsung/One UI device: home screen, Day 1 end-to-end (find, quiz, guided and recall play, beat tapping with
  latency calibration, interleaved items, self-check, summary and plan), Day 2 timed play with tempo ladder
  feedback, and the release build's launch and free play.
- The update check's network path was exercised only up to TLS on a network with HTTPS interception, where it
  correctly refused the untrusted certificate. The full download → verify → Android install confirmation flow
  hasn't been run end-to-end yet; it needs a second release (version code 2) and a token on the phone.
- Audio latency, touch feel, and One UI specifics (Auto Blocker, edge panels, gesture navigation) are untested
  on real hardware.

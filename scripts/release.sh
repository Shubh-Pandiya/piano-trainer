#!/usr/bin/env bash
# Builds a signed release APK and publishes it as a GitHub release of the public repository.
# Usage: scripts/release.sh            (uses appVersionName/appVersionCode from gradle.properties)
# Requirements: the stable signing key at ~/.piano-trainer-signing/ (or PIANO_SIGNING_PROPS), gh logged in
# as an account with write access to the repo. Secrets are never written into the repository.
set -euo pipefail
cd "$(dirname "$0")/.."

REPO="Shubh-Pandiya/piano-trainer"
VN=$(grep '^appVersionName=' gradle.properties | cut -d= -f2)
VC=$(grep '^appVersionCode=' gradle.properties | cut -d= -f2)
TAG="v${VN}"
ASSET="piano-trainer-v${VN}-vc${VC}.apk"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
APKSIGNER=$(ls -d "$SDK"/build-tools/*/apksigner | sort -V | tail -1)

# The in-app updater reads releases anonymously, so the repository must stay public.
[ "$(gh repo view "$REPO" --json visibility --jq .visibility)" = "PUBLIC" ] || { echo "Refusing: $REPO is not public; the app can't see its releases." >&2; exit 1; }
if gh release view "$TAG" -R "$REPO" >/dev/null 2>&1; then echo "Release $TAG already exists; bump appVersionName/appVersionCode." >&2; exit 1; fi

./gradlew --quiet clean :app:testDebugUnitTest :app:assembleRelease
APK=app/build/outputs/apk/release/app-release.apk

# Keep ONE signing identity forever, otherwise installed apps can't update.
ACTUAL=$("$APKSIGNER" verify --print-certs "$APK" 2>/dev/null | awk '/Signer #1 certificate SHA-256 digest/{print $NF}')
EXPECTED=$(tr -d '[:space:]' < release-signing-cert.sha256)
[ "$ACTUAL" = "$EXPECTED" ] || { echo "Refusing: APK signer $ACTUAL != pinned $EXPECTED" >&2; exit 1; }

mkdir -p dist
cp "$APK" "dist/$ASSET"
shasum -a 256 "dist/$ASSET" > "dist/$ASSET.sha256"
gh release create "$TAG" -R "$REPO" --title "Piano Trainer $VN" \
  --notes "Sideloadable Android APK (version code $VC). Signing certificate SHA-256: $EXPECTED" \
  "dist/$ASSET" "dist/$ASSET.sha256"
echo "Published $TAG with $ASSET"

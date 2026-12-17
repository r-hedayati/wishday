#!/usr/bin/env bash
# Publishes a GitHub Release with the signed APK, built on this machine so the signing key never
# leaves it. Usage: scripts/release.sh   (reads the version from app/build.gradle.kts)
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -nE 's/^ *versionName = "(.*)"/\1/p' app/build.gradle.kts)
tag="v$version"
apk="app/build/outputs/apk/release/app-release.apk"
asset="build/Wishday-$version.apk"
notes="docs/releases/$tag.md"

[[ -z $(git status --porcelain) ]] || { echo "Commit your changes first." >&2; exit 1; }
[[ -f $notes ]] || { echo "Write the release notes in $notes first." >&2; exit 1; }
! git rev-parse -q --verify "refs/tags/$tag" >/dev/null || { echo "$tag already exists. Raise versionName and versionCode." >&2; exit 1; }
grep -q '^WISHDAY_STORE_FILE=' ~/.gradle/gradle.properties 2>/dev/null \
  || { echo "No personal signing key set (see README). Releases must always use the same key." >&2; exit 1; }

./gradlew -q clean test assembleRelease

apksigner=""
for sdk in "${ANDROID_HOME:-}" "$(sed -nE 's/^sdk.dir=//p' local.properties 2>/dev/null)" "$HOME/Library/Android/sdk"; do
  for tool in "$sdk"/build-tools/*/apksigner; do [[ -x $tool ]] && apksigner=$tool; done
done
[[ -n $apksigner ]] || { echo "apksigner not found: set ANDROID_HOME." >&2; exit 1; }
"$apksigner" verify "$apk"
cert=$("$apksigner" verify --print-certs "$apk" | sed -nE 's/^Signer #1 certificate SHA-256 digest: //p')

mkdir -p build && cp "$apk" "$asset"
sha=$(shasum -a 256 "$asset" | cut -d' ' -f1)

body=$(mktemp)
{
  cat "$notes"
  printf '\n## Check your download\n\n'
  printf 'File SHA-256: `%s`\n\n' "$sha"
  printf 'Signing certificate SHA-256: `%s`\n\n' "$cert"
  printf 'Every Wishday release is signed with this same certificate, so each one installs as an update over the last.\n'
} > "$body"

git tag -a "$tag" -m "Wishday $version"
git push -q origin "$tag"
gh release create "$tag" "$asset" --title "Wishday $version" --notes-file "$body" --latest
rm -f "$body"
echo "Published $tag"

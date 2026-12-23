#!/usr/bin/env bash
# Builds and releases the app if the version in app/version.txt has no release yet.
# Needs: gh with GH_TOKEN, gradle, SIGNING_KEY_BASE64, SIGNING_PASSWORD, GITHUB_SHA.
set -euo pipefail

version=$(tr -d '[:space:]' < app/version.txt)
[[ $version =~ ^[0-9]{1,4}\.[0-9]{1,3}\.[0-9]{1,3}$ ]] || { echo "::error::app/version.txt: write a version such as 1.2.0"; exit 1; }
tags=$(gh release list --limit 1000 --json tagName --jq '.[].tagName')
if grep -qxF "widgets-v$version" <<< "$tags"; then echo "$version: already released"; exit 0; fi

for name in SIGNING_KEY_BASE64 SIGNING_PASSWORD; do
  [[ -n ${!name:-} ]] || { echo "::error::The repository secret $name is missing. See docs/release.md"; exit 1; }
done
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
export SIGNING_FILE="$work/key.p12"
base64 -d <<< "$SIGNING_KEY_BASE64" > "$SIGNING_FILE"

gradle --no-daemon :app:assembleRelease
cp app/build/outputs/apk/release/app-release.apk "$work/widgets-$version.apk"
gh release create "widgets-v$version" "$work/widgets-$version.apk" --target "$GITHUB_SHA" --title "Widgets $version" \
  --notes "To install the app, open widgets-$version.apk on the phone. An installed app finds this version by itself."

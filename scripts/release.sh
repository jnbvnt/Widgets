#!/usr/bin/env bash
# Builds and releases each app whose version.txt has no release yet.
# Needs: gh with GH_TOKEN, gradle, SIGNING_KEY_BASE64, SIGNING_PASSWORD, GITHUB_SHA.
set -euo pipefail

tags=$(gh release list --limit 1000 --json tagName --jq '.[].tagName')
todo=()
for file in apps/*/version.txt; do
  app=$(basename "$(dirname "$file")")
  version=$(tr -d '[:space:]' < "$file")
  [[ $app =~ ^[a-z][a-z0-9]*$ ]] || { echo "::error::apps/$app: use only small letters and digits in the folder name"; exit 1; }
  [[ $version =~ ^[0-9]{1,4}\.[0-9]{1,3}\.[0-9]{1,3}$ ]] || { echo "::error::$file: write a version such as 1.2.0"; exit 1; }
  if grep -qxF "$app-v$version" <<< "$tags"; then echo "$app $version: already released"; else todo+=("$app $version"); fi
done
[[ ${#todo[@]} -gt 0 ]] || exit 0

for name in SIGNING_KEY_BASE64 SIGNING_PASSWORD; do
  [[ -n ${!name:-} ]] || { echo "::error::The repository secret $name is missing. See docs/release.md"; exit 1; }
done
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
export SIGNING_FILE="$work/key.p12"
base64 -d <<< "$SIGNING_KEY_BASE64" > "$SIGNING_FILE"

for line in "${todo[@]}"; do
  read -r app version <<< "$line"
  gradle --no-daemon ":apps:$app:assembleRelease"
  cp "apps/$app/build/outputs/apk/release/$app-release.apk" "$work/$app-$version.apk"
  gh release create "$app-v$version" "$work/$app-$version.apk" --target "$GITHUB_SHA" --title "$app $version" \
    --notes "To install the app, open $app-$version.apk on the phone. An installed app finds this version by itself."
done

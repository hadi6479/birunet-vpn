#!/usr/bin/env bash
# Prepares the ics-openvpn source tree with the BiruNet VPN UI on top.
# Usage: scripts/prepare.sh <path-to-ics-openvpn-checkout>
set -euo pipefail
UP="$1"
HERE="$(cd "$(dirname "$0")/.." && pwd)"
APP_ID="${APP_ID:-com.birunet.vpn}"
VERSION_CODE="${VERSION_CODE:-1}"
VERSION_NAME="${VERSION_NAME:-1.0.0}"

# 1. Our UI replaces the empty "skeleton" flavor
cp -r "$HERE/overlay/." "$UP/"

# 2. App id, version, relaxed lint
G="$UP/main/build.gradle.kts"
sed -i -E "s/^( *)versionCode = [0-9]+/\1applicationId = \"$APP_ID\"\n\1versionCode = $VERSION_CODE/" "$G"
sed -i -E "s/^( *)versionName = \"[^\"]*\"/\1versionName = \"$VERSION_NAME\"/" "$G"
sed -i -E "0,/^( *)lint \{/s//\1lint {\n\1    abortOnError = false\n\1    checkReleaseBuilds = false/" "$G"

sed -i "/versionNameSuffix = \"-o2\"/d" "$G"

grep -n "applicationId\|versionCode\|versionName\|abortOnError" "$G"

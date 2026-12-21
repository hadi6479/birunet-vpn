#!/usr/bin/env bash
# Prepares the ics-openvpn source tree with the Glo VPN UI on top.
# Usage: scripts/prepare.sh <path-to-ics-openvpn-checkout>
set -euo pipefail
UP="$1"
HERE="$(cd "$(dirname "$0")/.." && pwd)"
APP_ID="${APP_ID:-com.glo.vpn}"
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
# Google Play automatic protection needs minSdk 24+
sed -i -E "s/^( *)minSdk = [0-9]+/\1minSdk = 24/" "$G"

# 3. Ads (AdMob + Meta) and Google consent SDK for the Glo VPN UI only
cat >> "$G" <<'DEPS'

dependencies {
    "skeletonImplementation"("com.google.android.gms:play-services-ads:23.6.0")
    "skeletonImplementation"("com.facebook.android:audience-network-sdk:6.18.0")
    "skeletonImplementation"("com.google.android.ump:user-messaging-platform:3.1.0")
}
DEPS

# 4. AdMob App ID (Google test ID unless ADMOB_APP_ID is set)
ADMOB_APP_ID="${ADMOB_APP_ID:-ca-app-pub-3940256099942544~3347511713}"
sed -i "s#__ADMOB_APP_ID__#$ADMOB_APP_ID#" "$UP/main/src/skeleton/AndroidManifest.xml"

grep -n "applicationId\|versionCode\|versionName\|abortOnError\|minSdk" "$G"

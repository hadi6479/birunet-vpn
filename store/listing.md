# Google Play – Glo VPN

**App name (≤30, no "free"):** Glo VPN - Fast & Secure Proxy
**Category:** Tools · **Ads:** Yes · **Price:** Free
**Privacy policy URL:** https://hadi6479.github.io/birunet-vpn/#privacy (enable GitHub Pages: Settings › Pages › Branch `main`, folder `/docs`)

## Short description (80)
Free VPN, many countries. One tap to change your location. Fast & simple.

## Full description
Glo VPN is a free, simple VPN to change your IP location to other countries.

• Many countries, free – public servers from the VPN Gate academic project (University of Tsukuba, Japan)
• Fastest (Auto) – tests servers from your phone and picks the quickest one
• Auto-switch – if a server is slow, the app tries the next one
• Fast mode (split tunnel) – choose which apps use the VPN; other apps keep your normal speed
• Shows your current IP and country, live speed and connection time
• Optional: match your GPS location to the VPN country (requires Developer Options › Mock location app)
• Rocket connect button and dark blue-black design
• 6 languages: English, Bahasa Melayu, Bahasa Indonesia, Thai, Vietnamese, Spanish

**VPN disclosure:** This app uses Android's VpnService to create an encrypted (OpenVPN) tunnel from your device to the VPN server you select. Its core function is to route your traffic through that server so websites see the server's IP address and country. We do not collect, log or sell your browsing activity and we do not use the VPN to modify ad traffic of other apps. Free servers are operated by the VPN Gate project and volunteers.

## Play Console › App content
- **VpnService declaration:** core functionality = VPN (secure device-level tunnel to remote server). Encryption: yes (OpenVPN/TLS). Not used for ad manipulation or data collection. Explain the in-app prominent disclosure shown on first launch.
- **Foreground service:** `specialUse` – (1) the OpenVPN connection service keeps the VPN tunnel running; (2) the optional location-matching service while the user has turned it on. Both are started by the user and show a notification.
- **Ads:** Yes (Google AdMob, Meta Audience Network).
- **Data safety:**
  - Device or other IDs (Advertising ID) – collected by ad SDKs, shared with ad partners, for advertising/analytics/fraud prevention.
  - Approximate location / IP – processed by ad SDKs and the IP-check service (ipwho.is) to show the user's VPN location; not stored by us.
  - App interactions / diagnostics – collected by ad SDKs.
  - Data encrypted in transit: Yes. Users can request deletion: Yes (email).
  - Browsing history / traffic content: NOT collected.
- **Target audience:** 18+ (or 13+), not for children.
- **Content rating:** Utility / no objectionable content.
- **Government apps / financial features / health:** No.
- **Countries:** avoid countries where VPN apps are restricted (e.g. China, UAE, Iran, Russia…). Google Play can block those automatically.

## Before the first upload
1. Add the 4 signing secrets (see README) → push → use the `.aab` from the Release.
2. AdMob: create the app in AdMob → put the App ID in repo variable `ADMOB_APP_ID` (Settings › Secrets and variables › Actions › Variables) → push to rebuild.
3. Admin panel: tap **Glo VPN** title 7× → sign in → enter unit IDs → turn Test mode OFF → SAVE.
4. Firebase rules: add the `glovpn` block (firebase/database.rules.json) → Publish.

## Graphics (in this folder)
- App icon 512×512: `icon-512.png`
- Feature graphic 1024×500: `feature-1024x500.png`
- Phone screenshots (min 2, 1080×1920 or larger): take on the phone – home screen (connected, rocket flying), country list, fast mode, menu/language.

## Release notes (v1.0.7)
First release: free VPN servers in many countries, Fastest (Auto), fast mode (split tunnel), GPS location matching, 6 languages.

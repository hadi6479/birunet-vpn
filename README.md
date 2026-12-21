# Glo VPN

App VPN Android percuma (tema biru-hitam) untuk tukar lokasi/IP ke negara lain.

## Ciri
- **Banyak negara, percuma** – server awam [VPN Gate](https://www.vpngate.net/) (Universiti Tsukuba, Jepun), senarai dikemas kini automatik.
- **Paling laju (Auto)** – app uji kependaman dari telefon anda ke beberapa server dan pilih yang terpantas.
- **Tukar server automatik** – jika server lambat/gagal dalam 22 saat, app cuba server seterusnya.
- **Mod laju (split tunnel)** – pilih app tertentu sahaja (cth. TikTok, Netflix) melalui VPN; app lain kekal guna internet biasa jadi tidak perlahan.
- Paparan lokasi & IP semasa, kelajuan muat turun/naik, pemasa sambungan.

## Bahasa
English (lalai), Bahasa Melayu, Bahasa Indonesia, ไทย, Tiếng Việt, Español — tukar di Menu ⋮ › 🌐 Language. Semua teks UI ada dalam `scripts/i18n.py`; jalankan `python3 scripts/i18n.py` selepas ubah untuk jana semula `res/values*/bn_strings.xml`.

## Iklan & panel admin
AdMob + Facebook (Meta Audience Network) banner (bawah skrin utama) dan interstitial (selepas VPN bersambung, setiap N sambungan + tempoh rehat), dikawal oleh **panel admin tersembunyi** – sama seperti TV Malaysia FreeView / Ovix Player:

1. Di skrin utama, tekan tajuk **Glo VPN** 7 kali dengan cepat.
2. Log masuk dengan akaun admin Firebase yang sama.
3. Ubah tetapan → **SIMPAN UNTUK SEMUA PENGGUNA**.

Admin boleh tetapkan: iklan on/off, mod ujian, rangkaian (AdMob / Facebook / kedua-dua, bergilir/rawak/utama dulu), unit ID, interstitial setiap N sambungan + rehat, interstitial semasa buka app, gesaan / **paksa kemas kini**, notis sekali.

**Firebase (sekali sahaja):** Firebase console › Realtime Database › Rules → tambah blok `glovpn` (lihat `firebase/database.rules.json`) dengan UID admin yang sama → **Publish**.

## Google Play
- Persetujuan VPN (prominent disclosure) dipapar semasa app dibuka kali pertama; borang persetujuan Google (GDPR/UMP) sebelum iklan dimuat.
- Dasar Privasi & Terma dalam app (Menu ⋮) dan di `docs/index.html` → hidupkan GitHub Pages (Settings › Pages › `main` / `docs`) → URL: `https://hadi6479.github.io/birunet-vpn/#privacy`.
- `QUERY_ALL_PACKAGES` dan `READ_EXTERNAL_STORAGE` dibuang (senarai app guna `<queries>`).
- AdMob App ID: tetapkan pemboleh ubah repo `ADMOB_APP_ID` (Settings › Secrets and variables › Actions › **Variables**). Tanpa itu, ID ujian Google digunakan.
- Butiran Play Console (deklarasi VpnService, Data safety, dll.): `store/listing.md`.
- Release mengandungi `.apk` (pasang terus) dan `.aab` (muat naik ke Play).

## Bina APK
APK dibina automatik oleh GitHub Actions setiap kali push ke `main`
(tab **Actions** → artifact, atau tab **Releases**).

Kod ini menambah UI di atas enjin [OpenVPN for Android (ics-openvpn)](https://github.com/schwabe/ics-openvpn)
pada commit yang ditetapkan dalam `.github/workflows/build.yml`. Fail UI ada dalam `overlay/main/src/skeleton/`.

### Kunci tandatangan tetap (disyorkan)
Tanpa secret, APK ditandatangan dengan kunci debug yang berubah setiap build (perlu uninstall sebelum pasang versi baharu).
Tambah secret repo (Settings › Secrets and variables › Actions › **Secrets**): `KEYSTORE_BASE64` (isi fail .jks dalam base64), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` untuk kunci tetap / Google Play.

## Lesen
GNU GPL v2 (sama seperti ics-openvpn dan OpenVPN). Kod sumber mesti kekal terbuka jika app diedarkan.

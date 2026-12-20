# BiruNet VPN

App VPN Android percuma (tema biru-hitam) untuk tukar lokasi/IP ke negara lain.

## Ciri
- **Banyak negara, percuma** – server awam [VPN Gate](https://www.vpngate.net/) (Universiti Tsukuba, Jepun), senarai dikemas kini automatik.
- **Paling laju (Auto)** – app uji kependaman dari telefon anda ke beberapa server dan pilih yang terpantas.
- **Tukar server automatik** – jika server lambat/gagal dalam 22 saat, app cuba server seterusnya.
- **Mod laju (split tunnel)** – pilih app tertentu sahaja (cth. TikTok, Netflix) melalui VPN; app lain kekal guna internet biasa jadi tidak perlahan.
- Paparan lokasi & IP semasa, kelajuan muat turun/naik, pemasa sambungan.

## Bina APK
APK dibina automatik oleh GitHub Actions setiap kali push ke `main`
(tab **Actions** → artifact, atau tab **Releases**).

Kod ini menambah UI di atas enjin [OpenVPN for Android (ics-openvpn)](https://github.com/schwabe/ics-openvpn)
pada commit yang ditetapkan dalam `.github/workflows/build.yml`. Fail UI ada dalam `overlay/main/src/skeleton/`.

### Kunci tandatangan tetap (disyorkan)
Tanpa secret, APK ditandatangan dengan kunci debug yang berubah setiap build (perlu uninstall sebelum pasang versi baharu).
Tambah secret repo `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` untuk kunci tetap / Google Play.

## Lesen
GNU GPL v2 (sama seperti ics-openvpn dan OpenVPN). Kod sumber mesti kekal terbuka jika app diedarkan.

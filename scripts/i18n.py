#!/usr/bin/env python3
"""Single source of the app's UI texts. Run to regenerate res/values*/bn_strings.xml.
Languages: en (default), ms, in (Indonesian), th, vi, es."""
import os
from xml.sax.saxutils import escape

LANGS = ["en", "ms", "in", "th", "vi", "es"]

S = {
"app_name": ["Glo VPN"] * 6,
"tagline": ["Change your location to another country", "Tukar lokasi ke negara lain", "Ubah lokasi ke negara lain",
            "เปลี่ยนตำแหน่งไปประเทศอื่น", "Đổi vị trí sang quốc gia khác", "Cambia tu ubicación a otro país"],
"refresh": ["⟳ Refresh", "⟳ Muat semula", "⟳ Muat ulang", "⟳ รีเฟรช", "⟳ Làm mới", "⟳ Actualizar"],
"not_connected": ["Not connected", "Tidak bersambung", "Tidak terhubung", "ยังไม่ได้เชื่อมต่อ", "Chưa kết nối", "Desconectado"],
"hint_idle": ["TAP THE ROCKET TO CONNECT", "TEKAN ROKET UNTUK SAMBUNG", "KETUK ROKET UNTUK TERHUBUNG",
              "แตะจรวดเพื่อเชื่อมต่อ", "CHẠM TÊN LỬA ĐỂ KẾT NỐI", "TOCA EL COHETE PARA CONECTAR"],
"hint_connecting": ["IGNITION…  TAP TO CANCEL", "ENJIN DIHIDUPKAN…  TEKAN UNTUK BATAL", "MESIN MENYALA…  KETUK UNTUK BATAL",
                    "กำลังจุดระเบิด…  แตะเพื่อยกเลิก", "ĐANG KHỞI ĐỘNG…  CHẠM ĐỂ HỦY", "ENCENDIENDO…  TOCA PARA CANCELAR"],
"hint_connected": ["🚀 LIFT OFF!  TAP TO DISCONNECT", "🚀 TERBANG!  TEKAN UNTUK PUTUSKAN", "🚀 MELUNCUR!  KETUK UNTUK PUTUSKAN",
                   "🚀 ทะยานแล้ว!  แตะเพื่อตัดการเชื่อมต่อ", "🚀 CẤT CÁNH!  CHẠM ĐỂ NGẮT", "🚀 ¡DESPEGUE!  TOCA PARA DESCONECTAR"],
"download": ["↓ Download", "↓ Muat turun", "↓ Unduh", "↓ ดาวน์โหลด", "↓ Tải xuống", "↓ Descarga"],
"upload": ["↑ Upload", "↑ Muat naik", "↑ Unggah", "↑ อัปโหลด", "↑ Tải lên", "↑ Subida"],
"selected_country": ["Selected country", "Negara pilihan", "Negara pilihan", "ประเทศที่เลือก", "Quốc gia đã chọn", "País seleccionado"],
"fastest_auto": ["Fastest (Auto)", "Paling laju (Auto)", "Tercepat (Otomatis)", "เร็วที่สุด (อัตโนมัติ)", "Nhanh nhất (Tự động)", "Más rápido (Auto)"],
"loading_servers": ["Loading server list…", "Memuatkan senarai server…", "Memuat daftar server…", "กำลังโหลดรายชื่อเซิร์ฟเวอร์…",
                    "Đang tải danh sách máy chủ…", "Cargando servidores…"],
"change": ["Change ›", "Tukar ›", "Ganti ›", "เปลี่ยน ›", "Đổi ›", "Cambiar ›"],
"seen_as": ["Your location is seen as", "Lokasi anda dilihat sebagai", "Lokasi Anda terlihat sebagai", "ตำแหน่งของคุณถูกมองเห็นเป็น",
            "Vị trí của bạn hiển thị là", "Tu ubicación se ve como"],
"checking": ["Checking…", "Menyemak…", "Memeriksa…", "กำลังตรวจสอบ…", "Đang kiểm tra…", "Comprobando…"],
"cant_check": ["Couldn't check", "Tidak dapat disemak", "Tidak dapat diperiksa", "ตรวจสอบไม่ได้", "Không kiểm tra được", "No se pudo comprobar"],
"gps_title": ["GPS location follows VPN country", "Lokasi GPS ikut negara VPN", "Lokasi GPS ikut negara VPN",
              "ตำแหน่ง GPS ตามประเทศ VPN", "Vị trí GPS theo quốc gia VPN", "Ubicación GPS según el país VPN"],
"on_upper": ["ON", "HIDUP", "AKTIF", "เปิด", "BẬT", "SÍ"],
"off_upper": ["OFF", "MATI", "MATI", "ปิด", "TẮT", "NO"],
"gps_off_info": ["Off · GPS shows your real location", "Mati · GPS tunjuk lokasi sebenar", "Mati · GPS menunjukkan lokasi asli",
                 "ปิด · GPS แสดงตำแหน่งจริง", "Tắt · GPS hiển thị vị trí thật", "Apagado · el GPS muestra tu ubicación real"],
"gps_active_info": ["Active · GPS at %s", "Aktif · GPS di %s", "Aktif · GPS di %s", "ทำงาน · GPS อยู่ที่ %s", "Đang bật · GPS tại %s", "Activo · GPS en %s"],
"gps_pending_info": ["On · starts when VPN connects", "Hidup · aktif bila VPN bersambung", "Aktif · mulai saat VPN terhubung",
                     "เปิด · เริ่มเมื่อ VPN เชื่อมต่อ", "Bật · bắt đầu khi VPN kết nối", "Activado · empieza al conectar el VPN"],
"fast_mode_title": ["Fast mode (split tunnel)", "Mod laju (split tunnel)", "Mode cepat (split tunnel)", "โหมดเร็ว (split tunnel)",
                    "Chế độ nhanh (split tunnel)", "Modo rápido (split tunnel)"],
"fast_mode": ["Fast mode", "Mod laju", "Mode cepat", "โหมดเร็ว", "Chế độ nhanh", "Modo rápido"],
"all_apps_info": ["All apps use VPN · tap to choose apps", "Semua app melalui VPN · tekan untuk pilih app",
                  "Semua aplikasi lewat VPN · ketuk untuk memilih", "ทุกแอปผ่าน VPN · แตะเพื่อเลือกแอป",
                  "Mọi ứng dụng qua VPN · chạm để chọn", "Todas las apps usan VPN · toca para elegir"],
"apps_selected_info": ["Only %d apps use VPN · other apps stay fast", "Hanya %d app melalui VPN · app lain kekal laju",
                       "Hanya %d aplikasi lewat VPN · lainnya tetap cepat", "เฉพาะ %d แอปผ่าน VPN · แอปอื่นยังเร็ว",
                       "Chỉ %d ứng dụng qua VPN · ứng dụng khác vẫn nhanh", "Solo %d apps usan VPN · las demás siguen rápidas"],
"footer": ["Free servers by VPN Gate (University of Tsukuba, Japan)", "Server percuma oleh VPN Gate (Universiti Tsukuba, Jepun)",
           "Server gratis dari VPN Gate (Universitas Tsukuba, Jepang)", "เซิร์ฟเวอร์ฟรีโดย VPN Gate (มหาวิทยาลัยสึคุบะ ญี่ปุ่น)",
           "Máy chủ miễn phí từ VPN Gate (Đại học Tsukuba, Nhật Bản)", "Servidores gratis de VPN Gate (Universidad de Tsukuba, Japón)"],
"choose_country": ["Choose country", "Pilih negara", "Pilih negara", "เลือกประเทศ", "Chọn quốc gia", "Elegir país"],
"search_country": ["Search country…", "Cari negara…", "Cari negara…", "ค้นหาประเทศ…", "Tìm quốc gia…", "Buscar país…"],
"search_app": ["Search apps…", "Cari app…", "Cari aplikasi…", "ค้นหาแอป…", "Tìm ứng dụng…", "Buscar apps…"],
"loading": ["Loading…", "Memuatkan…", "Memuat…", "กำลังโหลด…", "Đang tải…", "Cargando…"],
"auto_sub": ["Picks the best server automatically", "Pilih server terbaik secara automatik", "Memilih server terbaik otomatis",
             "เลือกเซิร์ฟเวอร์ที่ดีที่สุดให้อัตโนมัติ", "Tự chọn máy chủ tốt nhất", "Elige el mejor servidor automáticamente"],
"best": ["BEST", "TERBAIK", "TERBAIK", "ดีที่สุด", "TỐT NHẤT", "MEJOR"],
"n_servers_free": ["%d free servers", "%d server percuma", "%d server gratis", "เซิร์ฟเวอร์ฟรี %d เครื่อง", "%d máy chủ miễn phí", "%d servidores gratis"],
"empty_servers": ["Server list is empty. Go back and tap Refresh.", "Senarai server kosong. Kembali dan tekan Muat semula.",
                  "Daftar server kosong. Kembali dan ketuk Muat ulang.", "ไม่มีรายชื่อเซิร์ฟเวอร์ กลับไปแล้วแตะรีเฟรช",
                  "Danh sách máy chủ trống. Quay lại và chạm Làm mới.", "La lista está vacía. Vuelve y toca Actualizar."],
"fast_mode_note": ["Choose the apps that need a new location (e.g. TikTok, Netflix). Other apps use your normal internet, so they stay fast.",
                   "Pilih app yang perlu tukar lokasi (cth. TikTok, Netflix). App lain guna internet biasa, jadi tidak perlahan.",
                   "Pilih aplikasi yang perlu lokasi baru (mis. TikTok, Netflix). Aplikasi lain memakai internet biasa, jadi tetap cepat.",
                   "เลือกแอปที่ต้องการเปลี่ยนตำแหน่ง (เช่น TikTok, Netflix) แอปอื่นใช้อินเทอร์เน็ตปกติจึงยังเร็ว",
                   "Chọn ứng dụng cần vị trí mới (vd. TikTok, Netflix). Ứng dụng khác dùng mạng thường nên vẫn nhanh.",
                   "Elige las apps que necesitan otra ubicación (p. ej. TikTok, Netflix). Las demás usan tu internet normal y siguen rápidas."],
"all_apps": ["All apps", "Semua app", "Semua aplikasi", "ทุกแอป", "Mọi ứng dụng", "Todas las apps"],
"selected_apps_only": ["Selected apps only", "App pilihan sahaja", "Aplikasi pilihan saja", "เฉพาะแอปที่เลือก", "Chỉ ứng dụng đã chọn", "Solo apps elegidas"],
"selected_n": ["Selected (%d)", "Pilihan (%d)", "Dipilih (%d)", "เลือกแล้ว (%d)", "Đã chọn (%d)", "Elegidas (%d)"],
"disclosure_title": ["Before you start", "Sebelum mula", "Sebelum mulai", "ก่อนเริ่มใช้งาน", "Trước khi bắt đầu", "Antes de empezar"],
"disclosure_body": [
 "Glo VPN uses Android's VpnService to create an ENCRYPTED VPN tunnel from your phone to the VPN server you choose, so websites see the server's IP address and country.\n\n"
 "• Free servers are provided by the VPN Gate project (University of Tsukuba, Japan) and volunteers — they receive your IP address and may keep connection logs.\n"
 "• We do NOT collect, log or sell your browsing activity.\n"
 "• The location check sends your current IP to ipwho.is to show your country.\n"
 "• The app is free and shows ads (Google AdMob, Meta).\n\n"
 "By tapping \"Agree\" you accept the Privacy Policy and Terms of Use.",
 "Glo VPN menggunakan VpnService Android untuk membina terowong VPN yang DISULITKAN dari telefon anda ke server VPN pilihan anda, supaya laman web melihat IP dan negara server.\n\n"
 "• Server percuma disediakan oleh projek VPN Gate (Universiti Tsukuba, Jepun) dan sukarelawan — mereka menerima IP anda dan mungkin menyimpan log sambungan.\n"
 "• Kami TIDAK mengumpul, merekod atau menjual aktiviti pelayaran anda.\n"
 "• Semakan lokasi menghantar IP semasa ke ipwho.is untuk paparan negara.\n"
 "• App ini percuma dan memaparkan iklan (Google AdMob, Meta).\n\n"
 "Dengan menekan \"Setuju\", anda bersetuju dengan Dasar Privasi dan Terma Penggunaan.",
 "Glo VPN memakai VpnService Android untuk membuat terowong VPN TERENKRIPSI dari ponsel Anda ke server VPN pilihan Anda, sehingga situs melihat IP dan negara server.\n\n"
 "• Server gratis disediakan oleh proyek VPN Gate (Universitas Tsukuba, Jepang) dan relawan — mereka menerima IP Anda dan mungkin menyimpan log koneksi.\n"
 "• Kami TIDAK mengumpulkan, mencatat, atau menjual aktivitas penjelajahan Anda.\n"
 "• Pemeriksaan lokasi mengirim IP Anda saat ini ke ipwho.is untuk menampilkan negara.\n"
 "• Aplikasi ini gratis dan menampilkan iklan (Google AdMob, Meta).\n\n"
 "Dengan mengetuk \"Setuju\", Anda menerima Kebijakan Privasi dan Ketentuan Penggunaan.",
 "Glo VPN ใช้ VpnService ของ Android เพื่อสร้างอุโมงค์ VPN ที่ เข้ารหัส จากโทรศัพท์ของคุณไปยังเซิร์ฟเวอร์ VPN ที่คุณเลือก เว็บไซต์จะเห็น IP และประเทศของเซิร์ฟเวอร์\n\n"
 "• เซิร์ฟเวอร์ฟรีให้บริการโดยโครงการ VPN Gate (มหาวิทยาลัยสึคุบะ ญี่ปุ่น) และอาสาสมัคร ซึ่งจะได้รับ IP ของคุณและอาจเก็บบันทึกการเชื่อมต่อ\n"
 "• เรา ไม่ เก็บ บันทึก หรือขายข้อมูลการท่องเว็บของคุณ\n"
 "• การตรวจตำแหน่งจะส่ง IP ปัจจุบันไปยัง ipwho.is เพื่อแสดงประเทศ\n"
 "• แอปนี้ฟรีและมีโฆษณา (Google AdMob, Meta)\n\n"
 "เมื่อแตะ \"ยอมรับ\" แสดงว่าคุณยอมรับนโยบายความเป็นส่วนตัวและข้อกำหนดการใช้งาน",
 "Glo VPN dùng VpnService của Android để tạo đường hầm VPN được MÃ HÓA từ điện thoại tới máy chủ VPN bạn chọn, để trang web thấy IP và quốc gia của máy chủ.\n\n"
 "• Máy chủ miễn phí do dự án VPN Gate (Đại học Tsukuba, Nhật Bản) và tình nguyện viên cung cấp — họ nhận IP của bạn và có thể lưu nhật ký kết nối.\n"
 "• Chúng tôi KHÔNG thu thập, ghi lại hay bán hoạt động duyệt web của bạn.\n"
 "• Việc kiểm tra vị trí gửi IP hiện tại tới ipwho.is để hiển thị quốc gia.\n"
 "• Ứng dụng miễn phí và có quảng cáo (Google AdMob, Meta).\n\n"
 "Khi chạm \"Đồng ý\", bạn chấp nhận Chính sách quyền riêng tư và Điều khoản sử dụng.",
 "Glo VPN usa VpnService de Android para crear un túnel VPN CIFRADO desde tu teléfono al servidor VPN que elijas, para que los sitios web vean la IP y el país del servidor.\n\n"
 "• Los servidores gratuitos los ofrece el proyecto VPN Gate (Universidad de Tsukuba, Japón) y voluntarios: reciben tu IP y pueden guardar registros de conexión.\n"
 "• NO recopilamos, registramos ni vendemos tu actividad de navegación.\n"
 "• La comprobación de ubicación envía tu IP actual a ipwho.is para mostrar tu país.\n"
 "• La app es gratuita y muestra anuncios (Google AdMob, Meta).\n\n"
 "Al tocar \"Acepto\" aceptas la Política de privacidad y los Términos de uso."],
"agree": ["Agree", "Setuju", "Setuju", "ยอมรับ", "Đồng ý", "Acepto"],
"exit": ["Exit", "Keluar", "Keluar", "ออก", "Thoát", "Salir"],
"privacy_terms": ["Privacy & Terms", "Privasi & Terma", "Privasi & Ketentuan", "ความเป็นส่วนตัวและข้อกำหนด", "Quyền riêng tư & Điều khoản", "Privacidad y términos"],
"privacy": ["Privacy Policy", "Dasar Privasi", "Kebijakan Privasi", "นโยบายความเป็นส่วนตัว", "Chính sách quyền riêng tư", "Política de privacidad"],
"terms": ["Terms of Use", "Terma Penggunaan", "Ketentuan Penggunaan", "ข้อกำหนดการใช้งาน", "Điều khoản sử dụng", "Términos de uso"],
"privacy_options": ["Privacy options (ads)", "Pilihan privasi (iklan)", "Opsi privasi (iklan)", "ตัวเลือกความเป็นส่วนตัว (โฆษณา)",
                    "Tùy chọn quyền riêng tư (quảng cáo)", "Opciones de privacidad (anuncios)"],
"language": ["Language", "Bahasa", "Bahasa", "ภาษา", "Ngôn ngữ", "Idioma"],
"share_app": ["Share app", "Kongsi app", "Bagikan aplikasi", "แชร์แอป", "Chia sẻ ứng dụng", "Compartir app"],
"share_text": ["Glo VPN – free VPN with many countries: %s", "Glo VPN – VPN percuma banyak negara: %s", "Glo VPN – VPN gratis banyak negara: %s",
               "Glo VPN – VPN ฟรีหลายประเทศ: %s", "Glo VPN – VPN miễn phí nhiều quốc gia: %s", "Glo VPN – VPN gratis con muchos países: %s"],
"rate": ["Rate on Google Play", "Nilai di Google Play", "Beri nilai di Google Play", "ให้คะแนนบน Google Play", "Đánh giá trên Google Play", "Valorar en Google Play"],
"contact": ["Contact us", "Hubungi kami", "Hubungi kami", "ติดต่อเรา", "Liên hệ", "Contacto"],
"about": ["About", "Tentang", "Tentang", "เกี่ยวกับ", "Giới thiệu", "Acerca de"],
"about_body": [
 "Free VPN to change your location to other countries.\n\nServers: VPN Gate academic project, University of Tsukuba (Japan).\nVPN engine: OpenVPN for Android (ics-openvpn), GNU GPL v2.\nSource code: github.com/hadi6479/birunet-vpn",
 "VPN percuma untuk tukar lokasi ke negara lain.\n\nServer: projek akademik VPN Gate, Universiti Tsukuba (Jepun).\nEnjin VPN: OpenVPN for Android (ics-openvpn), GNU GPL v2.\nKod sumber: github.com/hadi6479/birunet-vpn",
 "VPN gratis untuk mengubah lokasi ke negara lain.\n\nServer: proyek akademik VPN Gate, Universitas Tsukuba (Jepang).\nMesin VPN: OpenVPN for Android (ics-openvpn), GNU GPL v2.\nKode sumber: github.com/hadi6479/birunet-vpn",
 "VPN ฟรีสำหรับเปลี่ยนตำแหน่งไปประเทศอื่น\n\nเซิร์ฟเวอร์: โครงการวิชาการ VPN Gate มหาวิทยาลัยสึคุบะ (ญี่ปุ่น)\nเอนจิน VPN: OpenVPN for Android (ics-openvpn), GNU GPL v2\nซอร์สโค้ด: github.com/hadi6479/birunet-vpn",
 "VPN miễn phí để đổi vị trí sang quốc gia khác.\n\nMáy chủ: dự án học thuật VPN Gate, Đại học Tsukuba (Nhật Bản).\nNhân VPN: OpenVPN for Android (ics-openvpn), GNU GPL v2.\nMã nguồn: github.com/hadi6479/birunet-vpn",
 "VPN gratis para cambiar tu ubicación a otros países.\n\nServidores: proyecto académico VPN Gate, Universidad de Tsukuba (Japón).\nMotor VPN: OpenVPN for Android (ics-openvpn), GNU GPL v2.\nCódigo fuente: github.com/hadi6479/birunet-vpn"],
"ok": ["OK"] * 6,
"close": ["Close", "Tutup", "Tutup", "ปิด", "Đóng", "Cerrar"],
"update_title": ["New version available", "Versi baharu tersedia", "Versi baru tersedia", "มีเวอร์ชันใหม่", "Có phiên bản mới", "Nueva versión disponible"],
"update_default": ["Please update Glo VPN for the best features and servers.", "Sila kemas kini Glo VPN untuk ciri dan server terbaik.",
                   "Silakan perbarui Glo VPN untuk fitur dan server terbaik.", "โปรดอัปเดต Glo VPN เพื่อฟีเจอร์และเซิร์ฟเวอร์ที่ดีที่สุด",
                   "Vui lòng cập nhật Glo VPN để có tính năng và máy chủ tốt nhất.", "Actualiza Glo VPN para tener las mejores funciones y servidores."],
"update_btn": ["Update", "Kemas kini", "Perbarui", "อัปเดต", "Cập nhật", "Actualizar"],
"later": ["Later", "Nanti", "Nanti", "ภายหลัง", "Để sau", "Más tarde"],
"load_fail": ["Couldn't load servers. Check your internet and tap Refresh.", "Gagal muat server. Semak internet & tekan Muat semula.",
              "Gagal memuat server. Periksa internet dan ketuk Muat ulang.", "โหลดเซิร์ฟเวอร์ไม่ได้ ตรวจสอบอินเทอร์เน็ตแล้วแตะรีเฟรช",
              "Không tải được máy chủ. Kiểm tra mạng và chạm Làm mới.", "No se pudieron cargar los servidores. Revisa internet y toca Actualizar."],
"countries_servers": ["%1$d countries · %2$d free servers", "%1$d negara · %2$d server percuma", "%1$d negara · %2$d server gratis",
                      "%1$d ประเทศ · เซิร์ฟเวอร์ฟรี %2$d เครื่อง", "%1$d quốc gia · %2$d máy chủ miễn phí", "%1$d países · %2$d servidores gratis"],
"ping_info": ["Ping ~%1$d ms · %2$s · %3$d servers", "Ping ~%1$d ms · %2$s · %3$d server", "Ping ~%1$d ms · %2$s · %3$d server",
              "Ping ~%1$d ms · %2$s · %3$d เซิร์ฟเวอร์", "Ping ~%1$d ms · %2$s · %3$d máy chủ", "Ping ~%1$d ms · %2$s · %3$d servidores"],
"no_servers_now": ["No servers for this country right now", "Tiada server untuk negara ini sekarang", "Tidak ada server untuk negara ini sekarang",
                   "ตอนนี้ไม่มีเซิร์ฟเวอร์สำหรับประเทศนี้", "Hiện không có máy chủ cho quốc gia này", "Ahora no hay servidores para este país"],
"list_not_ready": ["Server list not ready yet, please wait…", "Senarai server belum sedia, sila tunggu…", "Daftar server belum siap, tunggu sebentar…",
                   "รายชื่อเซิร์ฟเวอร์ยังไม่พร้อม โปรดรอ…", "Danh sách máy chủ chưa sẵn sàng, vui lòng chờ…", "La lista aún no está lista, espera…"],
"no_servers_pick": ["No servers for this country. Pick another country.", "Tiada server untuk negara ini. Pilih negara lain.",
                    "Tidak ada server untuk negara ini. Pilih negara lain.", "ไม่มีเซิร์ฟเวอร์สำหรับประเทศนี้ เลือกประเทศอื่น",
                    "Không có máy chủ cho quốc gia này. Hãy chọn quốc gia khác.", "No hay servidores para este país. Elige otro."],
"finding_fastest": ["Finding the fastest server…", "Mencari server paling laju…", "Mencari server tercepat…", "กำลังหาเซิร์ฟเวอร์ที่เร็วที่สุด…",
                    "Đang tìm máy chủ nhanh nhất…", "Buscando el servidor más rápido…"],
"connecting_to": ["Connecting to %1$s %2$s (%3$d/%4$d)…", "Menyambung ke %1$s %2$s (%3$d/%4$d)…", "Menghubungkan ke %1$s %2$s (%3$d/%4$d)…",
                  "กำลังเชื่อมต่อ %1$s %2$s (%3$d/%4$d)…", "Đang kết nối %1$s %2$s (%3$d/%4$d)…", "Conectando a %1$s %2$s (%3$d/%4$d)…"],
"connect_failed": ["Connection failed", "Gagal bersambung", "Gagal terhubung", "เชื่อมต่อไม่สำเร็จ", "Kết nối thất bại", "Error de conexión"],
"all_busy": ["All servers in this country are busy. Try another country or tap Refresh.",
             "Semua server negara ini sibuk. Cuba negara lain atau tekan Muat semula.",
             "Semua server negara ini sibuk. Coba negara lain atau ketuk Muat ulang.",
             "เซิร์ฟเวอร์ทั้งหมดของประเทศนี้ไม่ว่าง ลองประเทศอื่นหรือแตะรีเฟรช",
             "Tất cả máy chủ của quốc gia này đang bận. Hãy thử quốc gia khác hoặc chạm Làm mới.",
             "Todos los servidores de este país están ocupados. Prueba otro país o toca Actualizar."],
"vpn_denied": ["VPN permission denied", "Kebenaran VPN ditolak", "Izin VPN ditolak", "ไม่ได้รับอนุญาต VPN", "Quyền VPN bị từ chối", "Permiso de VPN denegado"],
"switching": ["Switching country…", "Menukar negara…", "Mengganti negara…", "กำลังเปลี่ยนประเทศ…", "Đang đổi quốc gia…", "Cambiando de país…"],
"reconnect_apps": ["Reconnect to use the new app settings", "Sambung semula untuk guna tetapan app baharu", "Hubungkan ulang untuk memakai pengaturan baru",
                   "เชื่อมต่อใหม่เพื่อใช้การตั้งค่าแอปใหม่", "Kết nối lại để dùng cài đặt mới", "Vuelve a conectar para usar la nueva configuración"],
"connected_to": ["Connected %s", "Bersambung %s", "Terhubung %s", "เชื่อมต่อแล้ว %s", "Đã kết nối %s", "Conectado %s"],
"server_slow": ["Server slow, trying another…", "Server lambat, cuba server lain…", "Server lambat, mencoba yang lain…",
                "เซิร์ฟเวอร์ช้า กำลังลองเครื่องอื่น…", "Máy chủ chậm, đang thử máy khác…", "Servidor lento, probando otro…"],
"server_rejected": ["Server refused, trying another…", "Server menolak, cuba server lain…", "Server menolak, mencoba yang lain…",
                    "เซิร์ฟเวอร์ปฏิเสธ กำลังลองเครื่องอื่น…", "Máy chủ từ chối, đang thử máy khác…", "El servidor rechazó, probando otro…"],
"no_internet": ["No internet… waiting", "Tiada internet… menunggu", "Tidak ada internet… menunggu", "ไม่มีอินเทอร์เน็ต… กำลังรอ",
                "Không có mạng… đang chờ", "Sin internet… esperando"],
"paused": ["VPN paused", "VPN dijeda", "VPN dijeda", "VPN หยุดชั่วคราว", "VPN tạm dừng", "VPN en pausa"],
"connecting": ["Connecting…", "Menyambung…", "Menghubungkan…", "กำลังเชื่อมต่อ…", "Đang kết nối…", "Conectando…"],
"reconnecting": ["Reconnecting…", "Menyambung semula…", "Menghubungkan ulang…", "กำลังเชื่อมต่อใหม่…", "Đang kết nối lại…", "Reconectando…"],
"mock_help_title": ["Turn on GPS location matching", "Aktifkan lokasi GPS ikut VPN", "Aktifkan lokasi GPS ikut VPN",
                    "เปิดตำแหน่ง GPS ตาม VPN", "Bật vị trí GPS theo VPN", "Activar ubicación GPS según el VPN"],
"mock_help_body": [
 "Android only allows the app selected as \"Mock location app\".\n\n1. Settings → About phone → tap \"Build number\" 7 times to unlock Developer options.\n2. Settings → Developer options → \"Select mock location app\" → choose Glo VPN.\n3. Come back here and turn GPS location matching on again.\n\nTip: turn phone Location off and on if other apps still show the old location.",
 "Android hanya benarkan app yang dipilih sebagai \"Mock location app\".\n\n1. Tetapan → Perihal telefon → tekan \"Nombor binaan\" (Build number) 7 kali untuk buka Developer Options.\n2. Tetapan → Developer Options (Pilihan pembangun) → \"Select mock location app\" → pilih Glo VPN.\n3. Kembali ke sini dan hidupkan semula Lokasi GPS ikut VPN.\n\nTip: matikan dan hidupkan semula Lokasi telefon jika app lain masih tunjuk lokasi lama.",
 "Android hanya mengizinkan aplikasi yang dipilih sebagai \"Mock location app\".\n\n1. Setelan → Tentang ponsel → ketuk \"Nomor bentukan\" (Build number) 7 kali untuk membuka Opsi pengembang.\n2. Setelan → Opsi pengembang → \"Select mock location app\" → pilih Glo VPN.\n3. Kembali ke sini dan aktifkan lagi lokasi GPS ikut VPN.\n\nTips: matikan lalu nyalakan Lokasi ponsel jika aplikasi lain masih menunjukkan lokasi lama.",
 "Android อนุญาตเฉพาะแอปที่เลือกเป็น \"Mock location app\" เท่านั้น\n\n1. การตั้งค่า → เกี่ยวกับโทรศัพท์ → แตะ \"หมายเลขบิลด์\" 7 ครั้งเพื่อเปิดตัวเลือกสำหรับนักพัฒนา\n2. การตั้งค่า → ตัวเลือกสำหรับนักพัฒนา → \"Select mock location app\" → เลือก Glo VPN\n3. กลับมาที่นี่แล้วเปิดตำแหน่ง GPS ตาม VPN อีกครั้ง\n\nเคล็ดลับ: ปิดแล้วเปิดตำแหน่งของโทรศัพท์ใหม่ หากแอปอื่นยังแสดงตำแหน่งเดิม",
 "Android chỉ cho phép ứng dụng được chọn làm \"Mock location app\".\n\n1. Cài đặt → Giới thiệu về điện thoại → chạm \"Số hiệu bản dựng\" 7 lần để mở Tùy chọn nhà phát triển.\n2. Cài đặt → Tùy chọn nhà phát triển → \"Select mock location app\" → chọn Glo VPN.\n3. Quay lại đây và bật lại vị trí GPS theo VPN.\n\nMẹo: tắt rồi bật lại Vị trí nếu ứng dụng khác vẫn hiện vị trí cũ.",
 "Android solo permite la app elegida como \"Mock location app\".\n\n1. Ajustes → Información del teléfono → toca \"Número de compilación\" 7 veces para activar las Opciones de desarrollador.\n2. Ajustes → Opciones de desarrollador → \"Select mock location app\" → elige Glo VPN.\n3. Vuelve aquí y activa de nuevo la ubicación GPS según el VPN.\n\nConsejo: apaga y enciende la Ubicación si otras apps aún muestran la ubicación anterior."],
"open_dev": ["Open Developer options", "Buka Developer Options", "Buka Opsi pengembang", "เปิดตัวเลือกนักพัฒนา", "Mở Tùy chọn nhà phát triển", "Abrir Opciones de desarrollador"],
"mock_channel": ["Location matching", "Penyelarasan lokasi", "Penyesuaian lokasi", "การจับคู่ตำแหน่ง", "Đồng bộ vị trí", "Ajuste de ubicación"],
"gps_notif_text": ["GPS location: %s", "Lokasi GPS: %s", "Lokasi GPS: %s", "ตำแหน่ง GPS: %s", "Vị trí GPS: %s", "Ubicación GPS: %s"],
"stop": ["Stop", "Hentikan", "Hentikan", "หยุด", "Dừng", "Detener"],
}

LANG_NAMES = ["English", "Bahasa Melayu", "Bahasa Indonesia", "ไทย", "Tiếng Việt", "Español"]


def esc(s):
    s = escape(s).replace("\\", "\\\\").replace("'", "\\'").replace('"', '\\"').replace("\n", "\\n")
    if s.startswith("@") or s.startswith("?"):
        s = "\\" + s
    return s


def main():
    res = os.path.join(os.path.dirname(__file__), "..", "overlay", "main", "src", "skeleton", "res")
    for i, lang in enumerate(LANGS):
        d = os.path.join(res, "values" if lang == "en" else "values-" + lang)
        os.makedirs(d, exist_ok=True)
        lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
        for k, v in S.items():
            assert len(v) == len(LANGS), k
            fmt = ' formatted="false"' if ("%" in v[i] and "$" not in v[i] and v[i].count("%") > 1) else ""
            lines.append('    <string name="bn_%s"%s>%s</string>' % (k, fmt, esc(v[i])))
        if lang == "en":
            lines.append('    <string-array name="bn_lang_names">')
            for n in LANG_NAMES:
                lines.append("        <item>%s</item>" % esc(n))
            lines.append("    </string-array>")
            lines.append('    <string-array name="bn_lang_codes" translatable="false">')
            for c in LANGS:
                lines.append("        <item>%s</item>" % c)
            lines.append("    </string-array>")
        lines.append("</resources>")
        with open(os.path.join(d, "bn_strings.xml"), "w", encoding="utf-8") as f:
            f.write("\n".join(lines) + "\n")
    print("generated", len(S), "strings x", len(LANGS), "languages")


if __name__ == "__main__":
    main()

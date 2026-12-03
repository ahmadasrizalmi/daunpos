# DaunPOS (v2.12.2)

DaunPOS adalah aplikasi kasir Android **offline-first** untuk UMKM Indonesia. Aplikasi dibangun menggunakan Kotlin, Jetpack Compose, Room, dan Material 3, dengan antarmuka adaptif untuk **Smartphone** maupun **Tablet (Portrait & Landscape)**.

Fokus produk: **satu aplikasi 3-in-1** untuk mengelola usaha **Kuliner (F&B)**, **Retail/Minimarket**, dan **Jasa/Studio** secara terpisah dalam satu perangkat, dilengkapi konversi **QRIS Statis ke Dinamis + Listener Notifikasi Bank**, **Anti-Fraud Kamera Audit**, serta **Pantau Owner 2-Arah via Telegram (`@daunpos_bot`)**.

## Product positioning

**One app. Multiple businesses. Zero complexity.**

DaunPOS dirancang untuk pemilik yang menjalankan satu atau beberapa usaha berbeda sekaligus—misalnya kedai kopi (F&B), minimarket (Retail), dan studio/barbershop (Jasa)—dari satu perangkat. Setiap usaha memiliki database SQLite/Room, katalog, stok, QRIS, rekening, pajak, dan integrasi Telegram/Webhook masing-masing.

## Fitur Utama

### 1. Kasir 3-in-1 Sesuai Alur Bisnis
| Kategori | Kegunaan | Fitur Spesifik |
| --- | --- | --- |
| **Kuliner (F&B)** | Kedai kopi, bakery, restoran, warung | Take Away / Nomor Meja / Area Pesanan, catatan item dapur, stok opsional, **5 skema promo otomatis** (Diskon %, Potongan Rp, Paket Bundle, Beli X Gratis Y, Harga Member) |
| **Retail & Minimarket** | Toko kelontong, butik, elektronik, grosir | Pelacakan stok otomatis, tier harga (Umum/Member/Grosir/Reseller), **Kamera Barcode Scanner** (ML Kit), **Generator & Cetak Label Barcode Thermal**, katalog barcode offline |
| **Jasa & Studio** | Barbershop, salon, laundry, servis, studio foto | Pembuatan **Invoice Jasa**, **Kalender Jadwal Booking**, penugasan staf, pembayaran **Uang Muka (DP), cicilan, & pelunasan** |

### 2. QRIS Statis ke Dinamis + Notification Listener & Suara Otomatis
- **Konversi QRIS Statis ke Dinamis:** Mengubah kode QRIS statis merchant menjadi QRIS dinamis dengan nominal tagihan otomatis (standar EMVCo / CRC16 valid) sehingga pelanggan cukup scan tanpa mengetik nominal manual dan kasir terhindar dari salah ketik nominal.
- **Notification Listener Pembayaran:** Mendeteksi notifikasi uang masuk secara otomatis dari aplikasi bank & e-wallet (**BYOND Merchant BSI, BSI Merchant, BYOND by BSI, BCA mobile, BRImo, Livin' Mandiri, GoBiz, GoPay, DANA, OVO, SeaBank, Jago, ShopeePay**, dll.) termasuk format BSI tanpa `Rp` / titik ribuan, lengkap dengan aturan kata kunci/pengecualian per aplikasi dan panduan optimasi baterai.
- **Pengumuman Suara Offline (TTS):** Membacakan nominal pembayaran yang masuk secara otomatis tanpa biaya payment gateway. *(Catatan: Listener adalah alat bantu pencocokan notifikasi lokal; pemilik tetap disarankan memverifikasi mutasi resmi bank bila diperlukan.)*

### 3. Keamanan Pemilik & Anti-Fraud Kasir
- **Mode Kasir vs Mode Pemilik:** Area sensitif (Laporan Laba & HPP, Pengaturan QRIS/Rekening, Ubah Harga/Produk, Log Audit) terkunci oleh **PIN Pemilik** terpisah dari PIN Login.
- **Kamera Audit Anti-Kecurangan:** Mengambil foto kamera depan ber-watermark tanggal, jam, pelaku, dan nominal secara otomatis saat terjadi aksi krusial (pembatalan nota, hapus item keranjang, atau salah PIN berulang).
- **Pembatalan Nota (Void) Wajib Alasan:** Setiap pembatalan transaksi memerlukan otorisasi PIN Pemilik dan pengisian alasan pembatalan yang tercatat permanen di **Log Aktivitas & Anti-Kecurangan**.
- **Pemulihan Lupa PIN Anti-Deadlock:** Opsi buka akses atau reset PIN Pemilik melalui **Sidik Jari / Face Unlock / Kunci Layar (Biometrik)**, **Kata Rahasia Pemilik (Offline SHA-256)**, atau **PIN Login**.

### 4. Offline-First + Pantau Owner 2-Arah via Telegram & BYOK Webhook
- **100% Offline-First:** Seluruh transaksi kasir berjalan penuh di perangkat tanpa ketergantungan internet.
- **Pantau Owner 2-Arah (`@daunpos_bot`):** Kirim notifikasi omzet & peringatan void/anti-fraud real-time ke Telegram pemilik, serta tarik laporan on-demand langsung dari Telegram (`/hari_ini`, `/bulan_ini`, `/fraud`, `/export` CSV, `/status`).
- **BYOK Auto-Delivery Webhook:** Pengaturan Webhook URL + API Key per workspace untuk mengirim produk digital otomatis setelah transaksi lunas.

### 5. Perangkat Struk, Laporan & Tampilan Adaptif
- **Printer Thermal & Struk PDF WhatsApp:** Dukungan printer **Bluetooth, USB, dan LAN/Wi-Fi** (58mm & 80mm), kustomisasi header/footer & tarif pajak per toko, serta kirim struk PDF ke WhatsApp dengan template pesan khusus.
- **Laporan Penjualan & Laba Kotor:** Ringkasan omzet, margin, metode pembayaran, tren jam ramai, produk terlaris, riwayat transaksi, dan ekspor CSV.
- **Adaptif Smartphone & Tablet:** Layout teroptimasi untuk HP maupun Tablet (Portrait & Landscape).

## Multi-business workspace

Multi-business adalah fitur inti produk, bukan multi-outlet. Satu pemilik dapat menambahkan beberapa usaha yang memiliki kategori berbeda.

Contoh:
- Kedai Kopi — F&B.
- Toko Elektronik — Retail.
- Barbershop — Jasa.

### Aturan pemisahan
Setiap workspace memiliki:
- Profil, alamat, nomor telepon, dan kategori bisnis.
- Katalog produk/layanan, stok, dan SKU.
- Transaksi, invoice, pembayaran, dan shift.
- QRIS statis dan rekening bank.
- Pajak, pengaturan struk, serta laporan.
- Data pelanggan pada workspace masing-masing. Metadata staf historis tetap dapat dibaca untuk kompatibilitas, tetapi manajemen akun/role staf bukan bagian dari mode personal.

### Arsitektur penyimpanan
- Setiap workspace menggunakan file database Room/SQLite tersendiri.
- Database bisnis dibuat dengan nama file unik berdasarkan business ID.
- Registry workspace dan business ID aktif disimpan terpisah dari database operasional.
- Saat workspace diganti, repository mengalihkan seluruh stream dan operasi ke database milik workspace aktif.
- PIN pemilik disalin saat workspace tambahan dibuat dan perubahan PIN pemilik disinkronkan ke seluruh workspace.
- Satu akun pemilik mengelola seluruh workspace. Workspace bukan akun atau role baru.
- Login kasir/staf dan assignment staf tidak ditampilkan pada alur default personal; metadata staf pada transaksi lama tetap dipertahankan agar histori/struk tidak rusak.
- Printer Bluetooth merupakan konfigurasi perangkat dan tetap dapat digunakan lintas workspace.
- Nomor invoice berjalan per workspace.

Pemisahan database fisik dipilih agar query dan transaksi satu bisnis tidak dapat secara tidak sengaja membaca atau mengubah data bisnis lain.

## Model monetisasi

Dokumen acuan pricing dan monetisasi: [DAUNPOS_PRICING_AND_MONETIZATION_PLAN.md](docs/DAUNPOS_PRICING_AND_MONETIZATION_PLAN.md).

Urutan paket yang disetujui untuk UI dan materi pemasaran: **Free > DaunPOS Plus > DaunPOS Pro > DaunPOS Lifetime**. Lifetime ditampilkan sebagai alternatif sekali bayar pada bagian terpisah setelah tiga paket utama.

| Paket | Harga | Workspace | Ringkasan |
| --- | ---: | ---: | --- |
| Free | Rp0 | 1 | Fitur kasir inti, iklan, branding footer |
| DaunPOS Plus | Rp19.900/bulan atau Rp199.000/tahun | 1 | Bebas iklan + **Pantau Online Telegram 2-Arah** untuk 1 usaha |
| DaunPOS Pro | Rp39.900/bulan atau Rp399.000/tahun | 3 | Multi-business (F&B, Retail, Jasa), bebas iklan, tanpa watermark + **Pantau Online Telegram 2-Arah (3 toko)** |
| Pro Lifetime | Rp300.000 sekali bayar *(promo dari Rp600.000)* | 3 | Lisensi permanen **3 workspace usaha**, bebas iklan, tanpa watermark, & gratis BYOK Webhook |

Add-on:
- **Pantau Online Telegram 2-Arah (Khusus Lifetime):** Rp9.900/bulan atau Rp99.000/tahun.
- **Hapus Watermark Struk (Plus):** Rp3.900/bulan atau Rp39.000/tahun.
- **Tambah Slot Usaha (Pro):** Rp4.900/slot/bulan atau Rp49.000/slot/tahun.

Prinsip monetisasi:
- Data dan riwayat transaksi tidak boleh dihapus ketika subscription berakhir.
- Operasional POS inti tetap offline-first.
- Bug fixes, security fixes, dan compatibility updates tetap diberikan.
- Iklan Free dapat tampil pada halaman yang sering digunakan, tetapi tidak boleh mengganggu checkout, pembayaran QRIS, konfirmasi pembayaran, cetak struk, atau berbagi PDF.
- Lifetime tetap satu workspace, tetap memiliki branding footer, dan tidak otomatis memperoleh fitur baru.
- QRIS existing tidak diubah oleh implementasi monetisasi.
- Google Play Billing, verifikasi pembelian, entitlement, dan AdMob belum dianggap production-ready sebelum implementasi dan QA selesai.

## Teknologi

- Kotlin
- Jetpack Compose dan Material 3
- AndroidX Navigation Compose
- Room 2.6.1 + SQLite
- Kotlin Coroutines dan Flow
- ZXing untuk pemrosesan QR
- Coil Compose
- Android Bluetooth APIs
- Gradle Kotlin DSL
- Java 17

## Struktur proyek

```text
daunpos/
├── app/
│   └── src/
│       ├── main/java/com/daunpos/app/
│       │   ├── data/              # Model, repository, policy, QRIS, laporan
│       │   ├── data/local/        # Room database per workspace dan DAO
│       │   ├── notification/      # Parser dan listener notifikasi pembayaran
│       │   ├── printer/           # Bluetooth dan thermal printer
│       │   └── ui/                # Compose screens, components, theme
│       └── test/                  # Unit tests
├── design/                        # Source desain, preview, aset phone/tablet
├── docs/                          # PRD, arsitektur, QA, panduan UI
├── scripts/                       # Build scripts
├── APP_BUILD.md
└── README.md
```

## Menjalankan proyek

Persyaratan:
- Android Studio yang mendukung Android Gradle Plugin proyek.
- JDK 17.
- Android SDK 35.
- Perangkat/emulator Android API 24 atau lebih baru.

Build debug:

```powershell
.\gradlew.bat :app:assembleDebug
```

Jalankan unit test:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Kompilasi Kotlin:

```powershell
.\gradlew.bat :app:compileDebugKotlin
```

## Status implementasi multi-business

**Status: Beta development**

- [x] Desain konsep multi-workspace dan aturan pemisahan data.
- [x] Registry bisnis dan pengelola workspace.
- [x] Database Room terpisah untuk setiap workspace.
- [x] Switcher workspace di header aplikasi.
- [x] Alur tambah dan edit bisnis.
- [x] Isolasi konfigurasi QRIS, rekening, pajak, dan struk.
- [x] Sinkronisasi kredensial pemilik lintas workspace.
- [x] Smoke test emulator: onboarding, tambah workspace Retail, pindah workspace, isolasi katalog, restart aplikasi, dan autentikasi pemilik.
- [ ] QA regresi penuh untuk QRIS/rekening/struk per workspace, laporan, transaksi jasa, perangkat printer, dan role kasir.
- [ ] Google Play Billing untuk lifetime, slot bisnis, dan subscription.
- [ ] AdMob dengan pembatasan penempatan iklan.

Multi-business sudah dapat digunakan untuk pengembangan dan pengujian lokal. Penambahan workspace saat ini belum dibatasi oleh lisensi karena Google Play Billing belum terhubung. Harga dan batas workspace di atas masih berupa rancangan produk, bukan hak akses pembelian yang sudah aktif.

Status checklist harus diperbarui setelah setiap tahap implementasi dan QA. Fitur yang belum terhubung ke sistem pembelian tidak boleh dipasarkan seolah-olah transaksi lisensinya sudah aktif.

## Catatan pengembangan

Roadmap utama: [DAUNPOS_MASTER_ROADMAP.md](docs/DAUNPOS_MASTER_ROADMAP.md).
Review sprint: [SPRINT_PLAN_REVIEW.md](docs/SPRINT_PLAN_REVIEW.md).
Standar Product Experience QA: [PRODUCT_EXPERIENCE_QA_STANDARD.md](docs/PRODUCT_EXPERIENCE_QA_STANDARD.md).
QA dan bukti visual S6: [QA_VISUAL_AUDIT_2026-11-23.md](docs/QA_VISUAL_AUDIT_2026-11-23.md).

Aplikasi masih dalam tahap pengembangan dan belum production. Database versi pengembangan dapat direset karena belum berisi data merchant. Sebelum production:
1. Hapus destructive migration fallback dan siapkan migrasi Room yang eksplisit.
2. Implementasikan dan uji Google Play Billing serta pemulihan pembelian.
3. Uji backup/restore untuk semua workspace.
4. Uji pemisahan data, pergantian workspace, dan pemulihan setelah aplikasi dihentikan paksa.
5. Audit izin Notification Listener, privasi, dan kebijakan Google Play.
6. Jalankan QA di perangkat Android phone dan tablet.

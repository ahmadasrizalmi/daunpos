# Dokumentasi Resmi DaunPOS (v2.12.0)

> **Aplikasi Kasir Android 3-in-1 (Kuliner, Retail, & Jasa) · Offline-First · Anti-Fraud Kamera Audit · QRIS Suara · Pantau Owner 2-Arah via Telegram (`@daunpos_bot`)**

Dikembangkan oleh **Asri Digital** (`https://asridigital.com/daunpos/`)

---

## Daftar Isi
1. [Ringkasan Produk & Keunggulan Utama](#1-ringkasan-produk--keunggulan-utama)
2. [Onboarding, Multi-Bisnis (3-in-1), & Autentikasi PIN](#2-onboarding-multi-bisnis-3-in-1--autentikasi-pin)
3. [Mode Usaha 1: Kuliner (F&B / Kafe / Bakery)](#3-mode-usaha-1-kuliner-fb--kafe--bakery)
4. [Mode Usaha 2: Retail & Minimarket (Barcode Scanner & Label)](#4-mode-usaha-2-retail--minimarket-barcode-scanner--label)
5. [Mode Usaha 3: Jasa, Studio, & Kalender Booking + DP](#5-mode-usaha-3-jasa-studio--kalender-booking--dp)
6. [QRIS Dinamis, Sumber Notifikasi Bank/Merchant (BSI/BYOND/All Bank) & Suara](#6-qris-dinamis-sumber-notifikasi-bankmerchant-bsibyondall-bank--suara)
7. [Keamanan Pemilik, Anti-Fraud Kamera Audit, Alasan Void, & Recovery PIN](#7-keamanan-pemilik-anti-fraud-kamera-audit-alasan-void--recovery-pin)
8. [Pantau Owner 2-Arah via Telegram (`@daunpos_bot`)](#8-pantau-owner-2-arah-via-telegram-daunpos_bot)
9. [Auto-Kirim Produk Digital (BYOK Webhook / Cloudflare / VPS)](#9-auto-kirim-produk-digital-byok-webhook--cloudflare--vps)
10. [Laporan Penjualan, Profit, & Struk Thermal / WhatsApp](#10-laporan-penjualan-profit--struk-thermal--whatsapp)
11. [Daftar Harga (Pricelist) & Add-on Pantau Online](#11-daftar-harga-pricelist--add-on-pantau-online)

---

## 1. Ringkasan Produk & Keunggulan Utama

**DaunPOS** adalah aplikasi kasir Android native (Kotlin + Jetpack Compose + Room Database) yang dirancang **offline-first** untuk pelaku UMKM Indonesia:

- **3-in-1 Multi-Workspace dalam 1 HP:** Kelola usaha **Kuliner (F&B)**, **Retail/Minimarket**, dan **Jasa/Studio** secara terpisah dalam satu perangkat dengan database lokal masing-masing.
- **QRIS Dinamis + Auto-Verifikasi Notifikasi + Suara Offline:** Mendeteksi pembayaran masuk dari BYOND Merchant BSI, BSI Merchant, BCA, BRI, Mandiri Livin', GoBiz, GoPay, DANA, OVO, SeaBank, Jago, ShopeePay (termasuk format BSI tanpa `Rp` / titik ribuan) lalu membacakan nominalnya secara otomatis.
- **Anti-Fraud & Keamanan Pemilik:** PIN Pemilik terpisah dari PIN Login, pemulihan lupa PIN anti-deadlock via **Sidik Jari / Kunci Layar HP** & **Kata Rahasia Offline**, kolom **Alasan Pembatalan Nota (Void)** wajib isi, serta **Kamera Audit (Selfie ber-watermark)** pada aksi krusial.
- **Pantau Owner 2-Arah via Telegram (`@daunpos_bot`):** Notifikasi transaksi & peringatan void/anti-fraud real-time ke HP pemilik, plus tarik laporan `/hari_ini`, `/bulan_ini`, `/fraud`, dan `/export` CSV kapan saja meski tablet kasir di toko sedang mati.
- **BYOK Auto-Delivery Produk Digital:** Pengaturan Webhook URL + API Key per workspace bisnis untuk mengirim link download produk digital (APK, Ebook, Extension, dll.) secara otomatis saat transaksi lunas.

---

## 2. Onboarding, Multi-Bisnis (3-in-1), & Autentikasi PIN

Saat pertama kali membuka DaunPOS, pemilik langsung diarahkan untuk memilih kategori bisnis, memasukkan profil toko & QRIS, serta membuat PIN keamanan. Pengguna dapat berpindah antar workspace bisnis kapan saja dengan 1 ketukan.

| Onboarding & Setup Toko | Ganti Workspace Multi-Bisnis (3-in-1) |
| :---: | :---: |
| ![Setup Toko](../design/qa-showcase/screenshots/01_onboarding_auth/02_store_setup.png) | ![Multi-Bisnis](../design/qa-showcase/screenshots/01_onboarding_auth/26_switch_business_all3.png) |

---

## 3. Mode Usaha 1: Kuliner (F&B / Kafe / Bakery)

Dirancang khusus untuk kecepatan antrean kedai kopi, bakery, dan rumah makan:
- Pilihan **Take Away / Nomor Meja / Area Pesanan** yang dapat dikustomisasi.
- Tampilan katalog **Grid & List** dengan foto produk, catatan per item, dan **5 skema Promo Otomatis** (Diskon %, Potongan Rp, Paket Bundle, Beli X Gratis Y, Harga Member).
- Pembayaran Tunai (hitung kembalian cepat), QRIS Dinamis, dan Transfer Bank.

| Layar Kasir Kuliner | Pemilihan Meja & Area | Keranjang & Promo Otomatis |
| :---: | :---: | :---: |
| ![Kasir Kuliner](../design/qa-showcase/screenshots/02_bakery_fnb/37_bakery_kasir_grid.png) | ![Pilih Meja](../design/qa-showcase/screenshots/02_bakery_fnb/38_bakery_table_select.png) | ![Keranjang Promo](../design/qa-showcase/screenshots/02_bakery_fnb/39b_bakery_cart_promo_applied.png) |

---

## 4. Mode Usaha 2: Retail & Minimarket (Barcode Scanner & Label)

Dirancang untuk toko kelontong, minimarket, apotek, dan grosir:
- **Pelacakan stok otomatis** (berkurang saat terjual, kembali saat nota dibatalkan).
- **Tier harga pelanggan** (Pelanggan Umum, Member, Grosir, Reseller).
- **Kamera Barcode Scanner** (ML Kit) + **Generator & Cetak Label Barcode Thermal** langsung dari aplikasi.

| Layar Kasir Retail | Scanner Barcode Kamera | Generator Label Barcode |
| :---: | :---: | :---: |
| ![Kasir Retail](../design/qa-showcase/screenshots/03_retail_minimarket/28_retail_kasir_grid.png) | ![Scanner Barcode](../design/qa-showcase/screenshots/03_retail_minimarket/28c_retail_barcode_scanner.png) | ![Generator Barcode](../design/qa-showcase/screenshots/03_retail_minimarket/31c_barcode_generated.png) |

---

## 5. Mode Usaha 3: Jasa, Studio, & Kalender Booking + DP

Cocok untuk studio foto, barbershop, salon, bengkel, laundry, dan jasa kreatif:
- **Pembuatan Invoice Jasa** lengkap dengan nama klien, nomor HP, email, jadwal layanan, dan staf pelaksana.
- Dukungan **Pembayaran Uang Muka (DP) & Pelunasan**.
- **Kalender Jadwal Booking** interaktif untuk memantau antrean layanan harian/bulanan.

| Pembuatan Invoice Jasa | Pembayaran DP via QRIS | Kalender Jadwal Layanan |
| :---: | :---: | :---: |
| ![Invoice Jasa](../design/qa-showcase/screenshots/04_studio_jasa/19_studio_invoice_create.png) | ![DP QRIS](../design/qa-showcase/screenshots/04_studio_jasa/20a_studio_dp_qris.png) | ![Kalender Jasa](../design/qa-showcase/screenshots/04_studio_jasa/22b_studio_kalender_jadwal.png) |

---

## 6. QRIS Dinamis, Sumber Notifikasi Bank/Merchant (BSI/BYOND/All Bank) & Suara

DaunPOS menyediakan layar **Notifikasi Pembayaran & Suara** yang dirancang agar stabil di berbagai HP Android (termasuk Xiaomi MIUI/HyperOS, Samsung OneUI, Oppo ColorOS):

- **Status 3 Indikator:** Status *Akses Notifikasi Android*, tombol *Pulihkan Sekarang* (`forceRebindService`), dan kartu status *Optimasi Baterai* (1 ketuk bypass pembatasan baterai).
- **Daftar Aplikasi Dipantau:** Toggle per aplikasi (BYOND Merchant BSI, BSI Merchant, BYOND by BSI, DANA, BCA mobile, BRImo, GoBiz, GoPay, Jago, Livin' Mandiri, OVO, SeaBank, ShopeePay) + tombol **`+ Tambah`** (App Picker aplikasi terpasang & input **Paket Manual**).
- **Kata Kunci & Pengecualian Per-Aplikasi:** Ketuk nama aplikasi untuk menambah kata kunci khusus atau kata pengecualian.
- **Parser Nominal Cerdas:** Mendukung format standar (`Rp 50.000`, `IDR 25,000.00`) maupun format singkat tanpa `Rp` & tanpa titik ribuan seperti **BYOND Merchant BSI** (`5 diterima BSI, Alhamdulillah`, `10000 diterima BSI, Alhamdulillah`).
- **Pengumuman Suara Offline (TTS):** Membacakan nominal pembayaran yang masuk secara otomatis.

| Layar Pembayaran QRIS Dinamis | Sumber Notifikasi & Optimasi Baterai |
| :---: | :---: |
| ![Pembayaran QRIS](../design/qa-showcase/screenshots/02_bakery_fnb/40_bakery_payment_qris.png) | ![Sumber Notifikasi](../design/qa-showcase/screenshots/05_settings_security_audit/48_settings_notif_sound.png) |

---

## 7. Keamanan Pemilik, Anti-Fraud Kamera Audit, Alasan Void, & Recovery PIN

DaunPOS dirancang khusus untuk mencegah kebocoran keuangan saat kasir dioperasikan oleh karyawan:

1. **Mode Pemilik vs Mode Kasir:** Area krusial (Laporan Keuangan, Pengaturan QRIS/Rekening, Ubah Harga/Produk, Log Audit) terkunci oleh **PIN Pemilik** terpisah.
2. **Alasan Pembatalan Nota (Void) Wajib Diisi:** Setiap pembatalan transaksi memerlukan PIN Pemilik + pilihan/tulisan **Alasan Pembatalan** (*Salah input item*, *Pelanggan ganti pesanan*, *Salah metode bayar*, *Tes transaksi*, atau alasan kustom) yang tercatat permanen di Log Audit.
3. **Kamera Audit Anti-Kecurangan (Selfie ber-Watermark):** Mengambil bukti foto kamera depan ber-watermark tanggal, jam, pelaku, dan nominal saat terjadi aksi krusial (pembatalan nota, hapus item keranjang, percobaan salah PIN berulang).
4. **Pemulihan Lupa PIN Anti-Deadlock (v2.12.0):**
   - **Sidik Jari / Face Unlock / Kunci Layar HP** (1 ketuk verifikasi biometrik Android langsung buka akses atau buat PIN baru).
   - **Kata Rahasia Pemilik (Offline)** (disimpan terenkripsi SHA-256 lokal, ideal untuk tablet kasir tanpa sensor sidik jari).
   - **PIN Login Utama** (opsi cadangan).

| Pengaturan Keamanan Pemilik | Log Aktivitas & Anti-Kecurangan | Bukti Foto Kamera Audit |
| :---: | :---: | :---: |
| ![Keamanan Pemilik](../design/qa-showcase/screenshots/05_settings_security_audit/52_settings_owner_security.png) | ![Log Anti-Fraud](../design/contoh%20fraud%20log/photo_2_2026-11-30_23-42-47.jpg) | ![Bukti Foto Audit](../design/contoh%20fraud%20log/photo_1_2026-11-30_23-42-47.jpg) |

---

## 8. Pantau Owner 2-Arah via Telegram (`@daunpos_bot`)

Pemilik usaha dapat memantau hasil penjualan dan kejadian anti-fraud langsung dari HP pribadi **tanpa perlu memegang tablet kasir di toko** — bahkan saat tablet kasir sedang mati/offline di malam hari.

### Cara Aktivasi (30 Detik, Tanpa Server)
1. Buka bot resmi **`https://t.me/daunpos_bot`** di Telegram Anda (bisa chat pribadi atau Grup Telegram khusus per toko).
2. Ketik **`/kode`** → Bot mengirimkan **Kode Pairing 6 digit** (berlaku 15 menit).
3. Di aplikasi **DaunPOS → Pengaturan → Notifikasi Pembayaran & Suara → Pantau Owner via Telegram**, masukkan kode 6 digit tersebut lalu ketuk **Hubungkan ke Telegram Owner**.
4. Setiap workspace bisnis (bisnis 1, 2, 3) memiliki koneksi Telegram sendiri yang terisolasi.

### Perintah 2-Arah di `@daunpos_bot`
| Perintah | Fungsi |
| :--- | :--- |
| `/kode` | Membuat kode pairing 6 digit untuk menghubungkan toko DaunPOS |
| `/hari_ini` | Rekap omzet hari ini, jumlah nota, breakdown Tunai/QRIS/Transfer, & jumlah void |
| `/bulan_ini` | Rekap omzet bulan berjalan + daftar 5 produk terlaris |
| `/fraud` | Menampilkan log pembatalan nota (beserta alasan) & aktivitas anti-fraud terbaru |
| `/export` | Mengirim file laporan transaksi **CSV / Excel** langsung ke chat Telegram |
| `/status` | Melihat daftar toko yang terhubung |
| `/putus` | Memutuskan koneksi toko dari chat Telegram |

---

## 9. Auto-Kirim Produk Digital (BYOK Webhook / Cloudflare / VPS)

Bagi penjual produk digital (aplikasi APK, e-book, template, kelas online, lisensi software), DaunPOS menyediakan integrasi **BYOK (Bring Your Own Webhook)** terisolasi **per workspace bisnis**:

- Masukkan **Webhook URL (POST)** dan **API Key (`X-API-Key`)** milik server Anda sendiri (Cloudflare Worker, VPS, n8n, atau Make.com) di menu **Notifikasi Pembayaran & Suara**.
- Saat transaksi lunas dan kolom **Email Pembeli** diisi di layar checkout, DaunPOS otomatis mengirimkan payload JSON standar (`order_id`, `customer_email`, `customer_name`, `amount`, `payment_method`, `items`) ke server Anda untuk mengirim link download produk secara otomatis.

![Telegram Monitor dan BYOK Webhook](../design/qa-showcase/screenshots/05_settings_security_audit/48b_settings_telegram_byok.png)

---

## 10. Laporan Penjualan, Profit, & Struk Thermal / WhatsApp

- **Laporan Keuangan Lengkap:** Ringkasan omzet harian/mingguan/bulanan, grafik tren penjualan, breakdown metode bayar, HPP/margin profit, dan detail setiap nota.
- **Struk Thermal Bluetooth (58mm / 80mm):** Kustomisasi logo toko, header/footer, nomor WA, dan pajak.
- **Kirim Struk PDF via WhatsApp:** Template pesan WhatsApp yang dapat diubah per workspace bisnis.

| Laporan Penjualan & Grafik | Struk Digital & Thermal | Kustomisasi Struk |
| :---: | :---: | :---: |
| ![Laporan Penjualan](../design/qa-showcase/screenshots/02_bakery_fnb/42_bakery_reports.png) | ![Struk Sukses](../design/qa-showcase/screenshots/02_bakery_fnb/41_bakery_receipt_success.png) | ![Kustomisasi Struk](../design/qa-showcase/screenshots/05_settings_security_audit/50_settings_receipt_custom.png) |

---

## 11. Daftar Harga (Pricelist) & Add-on Pantau Online

DaunPOS menawarkan pilihan langganan *all-in* (sudah termasuk Pantau Online Telegram 2-Arah) maupun lisensi **Lifetime** sekali bayar:

| Paket | Harga | Cakupan Utama |
| :--- | :--- | :--- |
| **DaunPOS Free** | **Rp0** | 1 Workspace Usaha · Seluruh fitur dasar kasir offline |
| **DaunPOS Plus (+ Online)** | **Rp19.900/bln** · *Rp199.000/thn* | 1 Usaha · 100% Bebas Iklan · **Termasuk Pantau Online Telegram 2-Arah** |
| **DaunPOS Pro (+ Online)** | **Rp39.900/bln** · *Rp399.000/thn* | 3 Usaha (F&B, Retail, Jasa) · Tanpa Watermark · **Termasuk Pantau Online Telegram 2-Arah (3 Toko)** |
| **DaunPOS Pro Lifetime** | ~~Rp600.000~~ **Rp300.000** *(sekali bayar)* | **3 Usaha (F&B, Retail, Jasa)** · Tanpa Watermark · Bebas Iklan Selamanya · Gratis BYOK Webhook |
| **Add-on Pantau Online Telegram 2-Arah** *(Harga Khusus Pemilik Lifetime)* | **Rp9.900/bln** · *Rp99.000/thn* | Aktifkan sinkronisasi cloud, notif omzet & anti-fraud real-time, serta tarik laporan 2-arah via `@daunpos_bot` |

| Layar Daftar Paket (v2.12.0) | Opsi Lifetime + Add-on Pantau Online |
| :---: | :---: |
| ![Pricelist DaunPOS](../design/qa-showcase/screenshots/01_onboarding_auth/44b_pricing_plans.png) | ![Lifetime Add-on Online](../design/qa-showcase/screenshots/01_onboarding_auth/44c_pricing_lifetime_addon.png) |

---

*Dokumentasi ini disusun otomatis dari rilis resmi **DaunPOS v2.12.0** (`release/daunpos-v2.12.0-release.apk`). Untuk dukungan teknis atau pembelian lisensi direct sale, hubungi **halo@asridigital.com** atau kunjungi **https://asridigital.com/daunpos/**.*

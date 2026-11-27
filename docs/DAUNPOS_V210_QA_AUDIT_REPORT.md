# DaunPOS v2.10 — Laporan QA Menyeluruh (UI/UX, Compatibility & Accessibility, Functionality)

**Tanggal Audit:** 27 November 2026  
**Cakupan:** Sprint 1–4 Barcode Suite + Audit Produksi Seluruh Layar Aplikasi  
**Target Build:** `minSdk = 24`, `targetSdk = 35`, `compileSdk = 35` (Android 7.0 – Android 15)

---

## 1. QA UI/UX & Production Polish (Temuan & Perbaikan)

| No | Area / File | Temuan Awal (Tidak Cocok Produksi) | Status & Perbaikan |
| :---: | :--- | :--- | :--- |
| 1 | `PrinterSettingsScreen.kt:1745` | Tombol simulasi testing **`"Uji parser & suara notifikasi"`** (mengirim transfer palsu Rp 25.000 BRImo dari Budi Santoso) tampil terbuka di build produksi. | **FIXED** — Dikunci khusus `if (BuildConfig.DEBUG)` sehingga tidak pernah muncul di APK Release. |
| 2 | `PrinterSettingsScreen.kt:425, 637` & `OperationsManagementScreens.kt:183` | Jargon developer **`(CRUD)`** tampil langsung di judul menu user (`Tipe Pelanggan (CRUD)`, `Meja & Channel Pesanan (CRUD)`, `Template Pesan WhatsApp (CRUD)`). | **FIXED** — Dihapus seluruhnya menjadi label natural UMKM (`Tipe Pelanggan`, `Meja & Area Pesanan`, `Template Pesan WhatsApp`). |
| 3 | `PrinterSettingsScreen.kt:610-611` & `OperationsManagementScreens.kt:768-886` | Jargon teknis **`(TTS)`**, **`Mode Universal (BSI/All)`**, **`Whitelist Bank`**, **`Multi-Skema`**, **`Tes Cetak Struk (Test Print)`**. | **FIXED** — Disederhanakan ke bahasa user-friendly (`Notifikasi Pembayaran & Suara`, `Semua Bank & E-Wallet`, `Bank Terdaftar`, `Promo & Diskon`, `Uji Cetak Struk`, `Coba Suara Notifikasi`). |
| 4 | `OnboardingSplashScreen.kt:188` | Masih tersisa label lama `"Kuliner & F&B"`. | **FIXED** — Diseragamkan menjadi **`Kuliner (F&B)`**. |
| 5 | `BusinessCategoryScreen.kt:308` | Chip fitur di kartu kategori berpotensi wrap ke 2 baris pada layar sempit. | **FIXED** — Dikunci `maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis`. |
| 6 | `OperationsManagementScreens.kt:860, 884` | Warning compiler `Icons.Filled.VolumeUp` deprecated. | **FIXED** — Diperbarui ke `Icons.AutoMirrored.Filled.VolumeUp`. |

---

## 2. QA Compatibility & Accessibility

| Aspek | Hasil Pemeriksaan | Status |
| :--- | :--- | :---: |
| **Android API Compatibility (SDK 24–35)** | `PdfDocument`, `FileProvider`, `ActivityResultContracts.CreateDocument`, CameraX 1.4.0, ML Kit Barcode 17.3.0, ZXing Core 3.5.3 seluruhnya kompatibel penuh dari Android 7.0 hingga Android 15 tanpa permission storage legacy (`WRITE_EXTERNAL_STORAGE`). | **PASS** |
| **Offline-First & Zero Network Dependency** | Seluruh alur transaksi POS, scan barcode lokal, generate Code-128 / EAN-13 internal, render bitmap ZXing, export PDF A4, dan cetak thermal ESC/POS berjalan **100% offline**. Lookup online Open Food Facts & unduh katalog offline bersifat opsional dengan timeout 2.8–3.5 detik dan fallback manual mulus. | **PASS** |
| **Accessibility — Touch Target & Semantics** | `StepperMiniButton` di `BarcodeLabelPrintScreen.kt` diperbesar dari `28.dp` → `36.dp` dengan `contentDescription` eksplisit (`"Kurangi/Tambah jumlah stiker {nama}"`). Tombol aksi utama `DaunPOSButton` konsisten `50.dp` (≥ 48dp standard). | **PASS** |
| **Printer Neutral State (Tanpa Printer Fisik)** | Saat printer Bluetooth belum tersambung pada tab **Thermal Roll 58mm/80mm**, UI menampilkan status abu netral (bukan merah error) dan menonaktifkan tombol cetak thermal secara aman sesuai `DAUNPOS_BRAND_AND_UI_GUIDELINES.md`. | **PASS** |

---

## 3. QA Functionality (Sprint 1 – Sprint 4)

| Sprint | Fitur & Skenario Uji | Verifikasi |
| :--- | :--- | :---: |
| **Sprint 1** | Label `Kuliner (F&B)`, `BarcodePolicy.isEnabled` per kategori, toggle `fnbBarcodeEnabled` per-workspace, scanner kasir & form produk adaptif. | **PASS** (`BusinessCategoryTest`) |
| **Sprint 2** | Anti-duplikat lokal (termasuk fix bug `key(editing?.id)` saat pindah ke Edit Produk), cache lokal, katalog offline TSV/GZ on-demand + redirect/404 handling, parser JSON Open Food/Beauty/Products Facts. | **PASS** (`V210BarcodeSprint2Test`) |
| **Sprint 3** | Generator `Code-128` & `EAN-13 Internal (20...)` valid GS1 check digit & anti-collision, live ZXing bitmap preview, kalkulasi halaman 4 preset A4 (`38×25`, `50×30`, `64×34`, `Tom & Jerry No.103`), dashed cut lines, Share PDF & Simpan PDF via SAF. | **PASS** (`V210BarcodeSprint3Test`) |
| **Sprint 4** | Generator ESC/POS `ThermalPrinter.buildBarcodeLabelBytes` & `buildBarcodeLabelHeaderLines` untuk roll 58mm & 80mm, tab Thermal Roll di `BarcodeLabelPrintScreen`, plus pembersihan seluruh temuan QA produksi. | **PASS** (`V210BarcodeSprint3Test` + `testDebugUnitTest` + `assembleDebug`) |

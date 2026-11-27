# DaunPOS v2.10 — Desain UI/UX, Pipeline Per-Page & Sprint Plan
**Modul:** Barcode Suite, Hybrid Smart Auto-Fill, Generator Internal & Batch Export Stiker A4 / Thermal  
**Kanvas OpenPen:** `D:\9 KANDA\APPS Windows\OpenPen Studio\canvas_state.json` (Frames `v2.10 - 00` s/d `v2.10 - 08`)  
**Salinan Proyek (.pen):** [daunpos_v210_barcode_suite.pen](../design/daunpos_v210_barcode_suite.pen)  
**Prinsip Produk:** *Offline-First · Zero Extra Hardware · Personal/UMKM Friendly · Core POS Free*

---

## 1. Arsitektur End-to-End Pipeline

```mermaid
flowchart LR
    P1["01. Pilih Kategori<br/>Kuliner (F&B) / Retail / Jasa"] --> P2["02. Pengaturan Barcode<br/>Toggle SKU + Format + Katalog Offline"]
    P2 --> P3["03. Form Produk<br/>Scan Kamera / Buat Kode Otomatis"]
    P3 --> P4["04. Smart Scanner<br/>Cek Lokal → Offline ID → Online API → Manual"]
    P4 --> P3
    P3 --> P5["05. POS Kasir Adaptif<br/>Scan Cepat F&B (Bakery) & Retail"]
    P3 --> P6["06. Batch Cetak Label<br/>Pilih Multi-Produk & Qty Stiker"]
    P6 --> P7["07. Layout Kertas<br/>A4 Cutting / Tom & Jerry / Thermal 58mm"]
    P7 --> P8["08. Preview & Output<br/>Share PDF / Simpan / Print Thermal"]
```

---

## 2. Spesifikasi UI/UX & Pipeline Per-Page (8 Layar)

### Page 01 — Pilih Kategori Bisnis (`v210_s01_category`)
- **File target:** `app/src/main/java/com/daunpos/app/data/Models.kt`, `BusinessCategoryScreen.kt`
- **Perubahan UI:**
  - Judul `BusinessCategory.FNB` diubah dari `"Kuliner & F&B"` → **`"Kuliner (F&B)"`**.
  - Subtitle tetap: `"Restoran, kafe, bakery, warung, angkringan"`.
  - Deskripsi & chip fitur menambahkan informasi bahwa mode barcode opsional tersedia untuk bakery/kemasan.
- **Pipeline Data & State:**
  - `BusinessCategory.FNB.id` **tetap `"FNB"`** (zero breaking change untuk database Room, backup JSON, maupun workspace lama).
  - Saat workspace baru dibuat: `barcodeEnabled` di `SettingsStore` otomatis diset `true` untuk `RETAIL`, `false` untuk `FNB` & `SERVICE`.

---

### Page 02 — Pengaturan Barcode & Katalog Offline (`v210_s02_barcode_settings`)
- **Entry point:** Tab Pengaturan / Operasional Workspace → menu **"Barcode & Katalog"**.
- **Komponen UI:**
  1. **Card Mode Barcode Workspace:** Toggle `Aktifkan Mode Barcode / SKU` (disembunyikan khusus kategori `SERVICE`).
  2. **Card Format Barcode Internal:** Pilihan 2 kartu interaktif:
     - **`Code-128`** *(Default, direkomendasikan — ringkas, misal `DP-000142`)*
     - **`EAN-13 Internal`** *(13 digit awalan `20`, valid check digit GS1 in-store)*
     - Field opsional `Awalan Kode (Prefix)` untuk Code-128 (default `DP-`).
  3. **Card Auto-Fill & Katalog Offline:**
     - Toggle `Auto-Fill Online (Open Food Facts)` (default ON, berjalan hanya saat ada internet).
     - Box `Katalog Barcode Indonesia (Offline)`: menampilkan status belum/sudah terunduh, ukuran (~5 MB), jumlah produk, tombol **Unduh / Perbarui / Hapus**.
- **Pipeline Data & State:**
  - `SettingsStore` menyimpan per-workspace: `barcodeEnabled_$bid`, `barcodeFormat_$bid` (`CODE_128` | `EAN_13`), `barcodePrefix_$bid`.
  - App-wide (shared antar workspace): `onlineBarcodeLookupEnabled`, metadata file katalog offline di `context.filesDir/catalog/id_barcode_catalog.db`.
  - Proses download berjalan di `Dispatchers.IO` dengan progress flow (`Idle` → `Downloading(percent)` → `Decompressing` → `Ready(count, updatedAt)` | `Error`).

---

### Page 03 — Form Tambah/Edit Produk + Smart Scan & Generator (`v210_s03_product_form`)
- **File target:** `MenuManagementScreen.kt`
- **Komponen UI:**
  - Field Barcode/SKU tampil berdasarkan **`isBarcodeEnabled`** (bukan lagi `itemLabel == "Barang"`).
  - **Banner Auto-Fill:** Muncul di atas form jika detail baru saja diisi otomatis oleh scanner/generator.
  - **2 Tombol Aksi Cepat:**
    - **`Scan Kamera`** (ikon `Icons.Filled.QrCodeScanner`, menggantikan ikon `Search`).
    - **`Buat Kode`** (ikon `Icons.Filled.AutoAwesome` / `QrCode2`): langsung menghasilkan kode unik yang belum dipakai produk lain di workspace.
  - **Live Barcode Preview Card:** Merender bitmap barcode 1D via `ZXing MultiFormatWriter` secara real-time + tombol mini **`Cetak Label`** (langsung melompat ke Page 07 untuk 1 produk tersebut).
- **Pipeline Data & State:**
  - `BarcodeGenerator.nextCode(existingCodes, format, prefix)`:
    - `CODE_128`: `"{prefix}{6-digit-increment}"` (cek collision terhadap `products.map { it.barcodeSku }`).
    - `EAN_13`: `"20" + 10 digit unik + 1 check digit EAN-13`.
  - `BarcodeBitmapRenderer.render(code, format, widthPx, heightPx)` → `Bitmap` (cached dengan `remember(code, format)` agar tidak lag saat ketik).

---

### Page 04 — Scanner Kamera + Smart Feedback Sheet (`v210_s04_smart_scanner`)
- **File target:** `BarcodeScannerDialog.kt` + modul baru `BarcodeLookupService.kt`
- **Komponen UI:**
  - Fullscreen CameraX + ML Kit viewfinder + tombol Flash ON/OFF.
  - **Bottom Sheet Pintar** saat barcode terbaca di mode Form Produk:
    - **State A (Duplikat Lokal):** Produk sudah ada di katalog toko → tawarkan **`Tambah Stok (+1)`** atau **`Edit Produk`**.
    - **State B (Ketemu di Katalog Offline / Online API):** Tampilkan preview nama, merk, kategori, satuan, badge sumber (`Katalog Offline ID` / `Open Food Facts`) + tombol **`Gunakan Data Ini`**.
    - **State C (Tidak Ditemukan / Offline tanpa katalog):** Tutup scanner, isi kode ke field `barcodeSku`, tampilkan snackbar halus *"Kode tersimpan, silakan lengkapi detail produk"*.
- **Pipeline Lookup Berjenjang (Hybrid):**
  ```mermaid
  flowchart TD
      A["CameraX + ML Kit Scan"] --> B{"Ada di DB Toko?"}
      B -- Ya --> C["Sheet Duplikat: Tambah Stok / Edit"]
      B -- Tidak --> D{"Ada di Cache / Katalog Offline ID?"}
      D -- Ya --> E["Auto-Fill Instan (<50ms, Offline)"]
      D -- Tidak --> F{"Online Lookup ON & Ada Internet?"}
      F -- Ya --> G["Query Open Food Facts → Fallback Beauty/Products (timeout 3.5s)"]
      G -- Ketemu --> H["Simpan ke Cache Lokal → Auto-Fill Form"]
      G -- Tidak Ketemu / Timeout --> I["Fallback Manual (Kode tetap terisi)"]
      F -- Tidak --> I
  ```

---

### Page 05 — POS Kasir Adaptif F&B (Bakery) & Retail (`v210_s05_pos_bakery`)
- **File target:** `POSScreen.kt`
- **Perubahan UI:**
  - Kondisi `isRetail` untuk tombol scan & `BarcodeInputBar` diganti menjadi `isBarcodeEnabled`.
  - Di **Kuliner (F&B)** dengan barcode aktif (misal Bakery): selector **Take Away / Meja** tetap ada, sementara ikon **Scan Barcode** muncul rapi di sisi kanan Search Bar (smartphone) dan `BarcodeInputBar` muncul di tablet.
  - Kartu produk menampilkan kode SKU kecil jika produk memiliki `barcodeSku`.
- **Pipeline Data & State:**
  - `handleBarcodeScan(code)` mencari kecocokan exact pada `product.barcodeSku` → memanggil `vm.addToCart(found)` → menampilkan toast feedback hijau + beep audio.

---

### Page 06 — Cetak Label Barcode: Pilih Produk & Qty (`v210_s06_batch_select`)
- **Entry point:** Tombol **`Cetak Label`** di top bar `MenuManagementScreen` (muncul saat `isBarcodeEnabled == true`).
- **Komponen UI:**
  - Header + chip total (`3 produk · 45 stiker`).
  - Quick Action Pills: `Pilih Semua`, `Samakan dgn Stok`, `Reset`.
  - List produk dengan Checkbox, info nama/harga/SKU, dan stepper `- [qty] +`.
  - Produk yang belum punya barcode menampilkan tombol **`+ Buat Kode`** langsung di barisnya (1 klik generate & langsung terpilih!).
  - Sticky bottom summary: total stiker + estimasi jumlah halaman A4 + tombol **`Atur Kertas & Layout Stiker →`**.
- **Pipeline Data & State:**
  - State `BarcodePrintQueueState`: `Map<productId, copyCount>`.
  - Estimasi halaman dihitung real-time: `ceil(totalStickers / selectedPreset.labelsPerPage)`.

---

### Page 07 — Pengaturan Kertas A4, Preset Ukuran & Isi Label (`v210_s07_paper_layout`)
- **Komponen UI:**
  - **Live Mini Preview 1 Stiker** di bagian atas (real-time update saat toggle isi label diubah).
  - **Segmented Tab Target Cetak:** `Kertas A4 (PDF)` | `Thermal Roll 58mm`.
  - **Preset Ukuran Label A4 (Grid 2×2):**
    | Preset | Ukuran Label | Grid (Kol × Baris) | Total / A4 | Cocok Untuk |
    | :--- | :--- | :---: | :---: | :--- |
    | **Kecil** | `38 × 25 mm` | 5 × 8 | 40 label | Roti satuan, kemasan kecil |
    | **Sedang** *(Default)* | `50 × 30 mm` | 3 × 8 | 24 label | Standar bakery & retail |
    | **Besar** | `64 × 34 mm` | 3 × 7 | 21 label | Nama produk panjang + harga besar |
    | **Tom & Jerry** | `No. 103 (64×32mm)` / `107` / `121` | Preset resmi | Presisi | Kertas label siap tempel |
  - **Opsi Cutting & Isi Label:**
    - Toggle **`Garis Potong (Cut Lines)`** — garis putus-putus halus untuk cutting manual pada kertas stiker A4 polos (Chromo/HVS Stiker).
    - Chip toggle: `Nama Toko`, `Nama Produk`, `Harga Jual`, `Angka Kode`.
- **Pipeline Data & State:**
  - Konversi ukuran milimeter ke PDF PostScript points (`1 mm = 2.83465 pt`, A4 = `595 × 842 pt`).
  - Menyimpan preferensi preset terakhir ke `SettingsStore` agar pencetakan berikutnya tinggal 1 klik.

---

### Page 08 — Preview Lembar A4 + Export PDF & Print Thermal (`v210_s08_pdf_preview`)
- **Komponen UI:**
  - Visualisasi lembar A4 dengan grid stiker & garis potong, navigator halaman (`Hal 1/2`), serta margin bawah tipis *"Dibuat dengan DaunPOS"* untuk Free (hilang otomatis untuk Plus+RemoveBranding / Pro — di luar area stiker sehingga tidak merusak stiker).
  - **3 Aksi Utama:**
    1. **`Share PDF (WhatsApp / Tukang Print)`** via `FileProvider` + Android Share Sheet.
    2. **`Simpan PDF`** ke folder Downloads via `Storage Access Framework` / `MediaStore`.
    3. **`Print / Thermal`**:
       - Mode A4 → Android `PrintManager` (cetak langsung ke printer Wi-Fi/USB).
       - Mode Thermal → kirim bitmap barcode label berurutan ke `BluetoothPrinterManager` via `ThermalPrinter.rasterBitImage` (58mm/80mm).

---

## 3. Rencana Eksekusi Bertahap (4 Sprint → 100%)

| Sprint | Ruang Lingkup & File Utama | Kriteria Selesai (DoD) |
| :--- | :--- | :--- |
| **Sprint 1** | **Kategori & Akses Barcode Fleksibel**<br>`Models.kt`, `SettingsStore.kt`, `DaunPOSViewModel.kt`, `MenuManagementScreen.kt`, `POSScreen.kt`, `OperationsManagementScreens.kt` | • Label `Kuliner (F&B)` tampil di onboarding & pengaturan<br>• Toggle `Aktifkan Barcode / SKU` berfungsi per-workspace<br>• F&B dengan toggle ON bisa input & scan barcode di kasir<br>• Ikon scan pakai `QrCodeScanner` |
| **Sprint 2** | **Smart Scan Auto-Fill (Hybrid)**<br>`BarcodeLookupService.kt`, `OfflineBarcodeCatalog.kt`, `BarcodeScannerDialog.kt`, `scripts/build_id_barcode_catalog.py` | • Deteksi duplikat lokal + aksi cepat tambah stok/edit<br>• Lookup online Open Food/Beauty/Products + cache lokal<br>• Tombol download katalog offline Indonesia di Pengaturan + fallback manual mulus |
| **Sprint 3** | **Barcode Generator & Batch Export PDF A4**<br>`BarcodeGenerator.kt`, `BarcodeLabelPdf.kt`, `BarcodeLabelPrintScreen.kt`, `AppRoutes.kt` | • Generate Code-128 & EAN-13 Internal valid check digit<br>• Live preview barcode ZXing di form produk<br>• Layar batch pilih produk, qty, preset A4 + cut lines<br>• Export PDF multi-halaman + Share/Simpan/Print A4 |
| **Sprint 4** | **Thermal Sticker 58mm/80mm + QA & Unit Tests**<br>`ThermalPrinter.kt`, `BluetoothPrinterManager.kt`, `V210BarcodeFeatureTest.kt` | • Cetak label barcode ke printer thermal Bluetooth 58/80mm<br>• Unit test lengkap (generator, check digit, parser, layout grid, toggle policy)<br>• `./gradlew testDebugUnitTest assembleDebug` hijau 100% |

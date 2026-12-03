# Audit Bug Mode Tablet (Portrait & Landscape) — DaunPOS v2.12.0

Hasil pengujian langsung di **LDPlayer (`1920x1080 @ 280dpi`)** pada dua orientasi:
- **Tablet Portrait (Vertical):** `1080x1920 px` = **`617 dp × 1097 dp`** (`WindowWidthClass.MEDIUM`)
- **Tablet Landscape (Horizontal):** `1920x1080 px` = **`1097 dp × 617 dp`** (`WindowWidthClass.EXPANDED`)

---

## Akar Masalah Utama (Root Cause Arsitektur)

Di `app/src/main/java/com/daunpos/app/ui/theme/Adaptive.kt`:
```kotlin
val Configuration.isTablet: Boolean
    get() = windowWidthClass != WindowWidthClass.COMPACT // true untuk >= 600 dp!
```
Saat ini **seluruh 11 layar** memakai satu flag `isTablet` (`>= 600 dp`) untuk langsung mengaktifkan layout **2-pane / 3-kolom wide** yang sebenarnya didesain untuk **Landscape (`>= 840 dp`)**. Akibatnya:
1. Di **Tablet Portrait (`600–839 dp`)**, layar dipaksa membelah 2–3 kolom sempit → teks meluap, tombol terpotong, pill status terdorong keluar layar.
2. Di **Tablet Landscape (`1097 dp × 617 dp`)**, lebar lega tetapi **tinggi layar pendek (`617 dp`)** & `GridCells.Adaptive(130.dp)` terlalu kecil → tombol `+` kartu produk tergencet jadi garis 1px, tombol bawah terpotong, dan FAB menutupi tombol Edit/Hapus.

---

## Daftar Bug Ditemukan

### A. Bug Kritis di Mode Tablet Portrait (Vertical — `617 dp × 1097 dp`)

| No | Layar & File | Gejala di LDPlayer | Penyebab di Kode | Bukti Screenshot |
|---|---|---|---|---|
| **P1** | **Top Navigation Bar** (`MainScreen.kt:359-480`) | Pill **`Mode Pemilik`** tergencet vertikal (`M / od / e / Pe`). Pill **`Printer belum terhubung`** dan **Avatar Profil `P` (Switch User / Logout)** terdorong **keluar layar kanan** (tidak bisa diklik!). | `Row` tunggal memaksa Logo + 4 Tab + 3 Status Pill masuk ke `617 dp` tanpa responsif `MEDIUM` vs `EXPANDED`. | `docs/tablet-audit/00_current.png` |
| **P2** | **Pricing / Upgrade** (`PricingScreen.kt:403-485`) | **Layout rusak parah**: 3 kartu paket dipaksa sejajar horizontal (`~180 dp`/kartu). Badge `POPULER + ONLINE` gepeng jadi garis hijau 1px; `MULTI-USAHA + ONLINE` membumbung 9 baris vertikal; `sekali bayar` turun 12 baris per huruf; tombol `Langganan DaunPOS Pro` terpotong! | `if (isTablet)` langsung merender 3-column `Row` tanpa mengecek `screenWidthDp >= 840` (`EXPANDED`). | `docs/tablet-audit/04_portrait_pricing.png` |
| **P3** | **POS / Kasir** (`POSScreen.kt:200-303`) | Panel kanan `Pesanan` mengunci lebar **`350.dp`** (hampir 60% layar!), menyisakan panel menu kiri hanya ~250dp (cuma muat 1 kolom kartu produk) dan chip kategori terpotong. | `.width(350.dp)` fixed pada panel keranjang saat `isTablet == true` di `617 dp`. | `docs/tablet-audit/00_current.png` |
| **P4** | **Pengaturan / Settings** (`PrinterSettingsScreen.kt:212-264, 1550`) | Split 2 kolom sempit: nama toko `Roti Senja Bakery` turun 3 baris, tombol **`Ubah Profil Toko & Kategori Usaha` terpotong vertikal** (baris ke-2 jadi titik `.. .`), separuh kiri kosong melompong. | `if (isTablet)` split 2 kolom di `617 dp` + tombol `OutlinedButton` pakai fixed `.height(42.dp)` (`line 1550`). | `docs/tablet-audit/03_portrait_settings.png` |
| **P5** | **Login Screen** (`LoginScreen.kt:188-203`) | Panel brand kiri di-hardcode **`.width(420.dp)`**! Di Tablet Portrait `617 dp`, panel keypad PIN kanan cuma dapat sisa **`197 dp`** → tombol keypad PIN tidak muat / terpotong! | Hardcoded `.width(420.dp)` di `if (isTablet)`. | Audit kode `LoginScreen.kt:198` |
| **P6** | **Laporan / Reports** (`ReportsScreen.kt:761`) | Kartu `Tren Penjualan` dan `Penjualan per Kategori` dipaksa bersebelahan di `617 dp` sehingga judul `Penjualan per Kategori` bertabrakan dengan `4 kategori`. | `if (isTablet)` merender 2 kolom di `MEDIUM` width. | `docs/tablet-audit/01_portrait_reports.png` |
| **P7** | **Payment, Success, TxDetail, Struk** (`PaymentScreen.kt:453`, `SuccessScreen.kt:144`, `TransactionDetailScreen.kt:170`, `ReceiptCustomizationScreen.kt:130`) | Semua memaksa 2 kolom sejajar di `617 dp` (~280dp per kolom), membuat tombol, struk thermal preview, dan form QRIS sangat sempit/wrap. | Menggunakan `if (isTablet)` (`>= 600 dp`) alih-alih `isExpandedWidth` (`>= 840 dp`). | Audit kode |

---

### B. Bug di Mode Tablet Landscape (Horizontal — `1097 dp × 617 dp`)

| No | Layar & File | Gejala di LDPlayer | Penyebab di Kode | Bukti Screenshot |
|---|---|---|---|---|
| **L1** | **POS / Kasir — Kartu Produk** (`POSScreen.kt:279`, `Components.kt:256-283`) | **Tombol `+` di SEMUA kartu produk tergencet jadi garis vertikal 1–2px!** Kasir tidak melihat tombol tambah. | `GridCells.Adaptive(minSize = 130.dp)` membuat 5 kolom sempit (~135dp) + `Text(harga)` di `Components.kt:261` tidak punya `Modifier.weight(1f)` & `maxLines = 1`, sehingga teks `Rp 28.000 / porsi` menabrak & mengecilkan `Box(28.dp)` tombol `+`. | `docs/tablet-audit/12_landscape_pos.png` |
| **L2** | **Manajemen Menu** (`ProductsScreen.kt`) | **Tombol FAB `+` di pojok kanan bawah menutupi tombol Edit (pensil) & Hapus (sampah)** pada item menu di baris bawah. Selain itu list memanjang 100% lebar `1097 dp` dengan ruang kosong besar di tengah. | Kurang bottom `contentPadding` (`88.dp`) pada daftar dan belum memanfaatkan grid 2 kolom / max-width di Landscape. | `docs/tablet-audit/14_landscape_menu.png` |
| **L3** | **Detail Transaksi** (`TransactionDetailScreen.kt:170-260`) | Tombol **`Batalkan Transaksi (Otorisasi Pemilik)`** di kiri bawah terpotong tepi layar (height `617 dp`) dan tidak ada padding bawah ekstra agar jelas bisa di-scroll. | Padding/tinggi Hero Card terlalu besar untuk tinggi landscape `617 dp` & `Column` butuh `contentPadding` / bottom spacer + `navigationBarsPadding()`. | `docs/tablet-audit/16_landscape_txdetail.png` |
| **L4** | **Success & Receipt Customization** (`SuccessScreen.kt:154`, `ReceiptCustomizationScreen.kt:167`) | Di tinggi layar pendek (`617 dp`), panel kiri `SuccessScreen` dan panel kanan `ReceiptPreview` **tidak memiliki `verticalScroll`**, sehingga jika item transaksi banyak / ada kembalian / struk panjang, tombol bawah dan bagian bawah struk terpotong tanpa bisa di-scroll! | `Column` tanpa `.verticalScroll(rememberScrollState())`. | Audit kode |
| **L5** | **Pricing Landscape** (`PricingScreen.kt:406`) | Tinggi ke-3 kartu paket tidak seragam (`Pro Lifetime` lebih panjang karena ada harga coret `Rp600.000`) sehingga tombol CTA tidak sejajar dan terpotong di bawah fold. | `Row` tidak memakai `IntrinsicSize.Max` / alignment merata + jarak vertikal header atas agak boros di tinggi `617 dp`. | `docs/tablet-audit/11_landscape_pricing.png` |
| **L6** | **Minor Data Bug — Laporan Metode Pembayaran** (`ReportsScreen.kt`) | Saat `Transfer = Rp 0`, tampil **`Transfer 1%`** (`QRIS 52%`, `Tunai 47%`, `Transfer 1%`). | Perhitungan sisa persen (`100 - qrisPct - cashPct`) tidak mengecek apakah `transferTotal == 0L`. | `docs/tablet-audit/13_landscape_reports.png` |

---

## Rencana Perbaikan Sistematis

1. **Pisahkan Breakpoint di `Adaptive.kt`:**
   - `isCompact`: `< 600 dp` (HP)
   - `isMedium` / Tablet Portrait: `600..839 dp` → gunakan layout **single-column / centered (`widthIn(max = 720.dp)`)** atau bottom/compact top bar agar tidak pernah gepeng.
   - `isExpanded` / Tablet Landscape: `>= 840 dp` → baru gunakan **Dual-Pane / 3-Column Wide Layout**!
2. **Perbaiki Top Bar `MainScreen.kt`:**
   - Di `EXPANDED (>= 840 dp)`: tampilkan full header (Logo + 4 Tab + Mode Pemilik + Printer + Avatar `P`).
   - Di `MEDIUM (600–839 dp)`: gunakan label ringkas / icon-only untuk status printer & mode (dengan `maxLines = 1, softWrap = false`) atau gunakan **Bottom Navigation Bar** + Top Bar bersih sehingga semua tombol (termasuk Avatar `P`) 100% muat dan tidak ada yang terpotong!
3. **Perbaiki `POSScreen.kt` & `Components.kt`:**
   - Ubah `GridCells.Adaptive(minSize = 175.dp)` (dari `130.dp`) agar kartu produk di Landscape punya 3–4 kolom proporsional.
   - Di `ProductMenuCard` (`Components.kt:261`), beri `Modifier.weight(1f)` + `maxLines = 1, overflow = TextOverflow.Ellipsis` pada teks harga + `Spacer(Modifier.width(6.dp))` agar tombol `+` **selalu bulat sempurna `28.dp`** dan tidak pernah tergencet!
   - Di Tablet Portrait (`600–839 dp`), gunakan layout grid 3 kolom + floating cart bar (seperti HP yang diperluas), bukan split-pane sempit dengan keranjang `350.dp`!
4. **Perbaiki `PricingScreen.kt`, `PrinterSettingsScreen.kt`, `LoginScreen.kt`, `ReportsScreen.kt`, `ProductsScreen.kt`, `PaymentScreen.kt`, `SuccessScreen.kt`, `TransactionDetailScreen.kt`, `ReceiptCustomizationScreen.kt`:**
   - Gunakan `isExpanded` (`>= 840 dp`) untuk semua layout 2-pane / 3-kolom.
   - Ganti fixed `.height(42.dp)` pada tombol `Ubah Profil Toko & Kategori Usaha` menjadi `.heightIn(min = 42.dp)`.
   - Tambahkan `.verticalScroll(rememberScrollState())` di panel-panel Landscape (`SuccessScreen`, `ReceiptCustomizationScreen`, `TransactionDetailScreen` dengan bottom spacer) agar aman di layar landscape pendek (`617 dp`).
   - Tambahkan bottom padding `88.dp` di `ProductsScreen` (dan 2-column grid di Expanded Landscape) agar FAB `+` tidak menutupi tombol Edit/Hapus.
   - Perbaiki bug minor `Transfer 1%` saat `Rp 0` di `ReportsScreen.kt`.


---

### C. Bug Fungsional & Feature Parity (Mode Tablet Tertinggal dari Mode HP)

| No | Layar & File | Bug di Mode Tablet | Perilaku yang Benar (Parity dengan Mode HP) |
|---|---|---|---|
| **F1** | **POS — Semua Produk F&B `Stok Habis` (KRUSIAL!)** (`POSScreen.kt:289`) | Di Tablet, semua produk Kuliner (F&B) tampil **`Stok Habis`** & tidak bisa diklik/dijual, padahal di HP normal! Penyebab: baris 289 hardcode `trackStock = !isService` (untuk F&B = `true`), sedangkan di HP baris 665 memakai `trackStock = trackStock` (`InventoryPolicy.tracksStock(category, fnbTrackStock)`). | Untuk F&B, pelacakan stok bersifat **opsional** (default `false` → tanpa angka stok di Menu & semua produk aktif dijual; jika toggle `Lacak Stok Menu (F&B)` dinyalakan di Pengaturan, baru muncul kolom stok & cek `Stok Habis`). Retail selalu `true`, Jasa selalu `false`. Tablet wajib pakai `trackStock = trackStock`! |
| **F2** | **Top Bar — Avatar Profil `P` Dummy** (`MainScreen.kt:480-482`) | Di kanan atas Tablet ada lingkaran hijau `P` yang tidak ada di HP dan **tidak bisa diklik** (dummy sisa desain lama). | Hapus avatar dummy `P` agar konsisten dengan Mode HP dan menghemat ruang header. |
| **F3** | **Top Bar — Tidak Ada Tombol Ganti Bisnis** (`MainScreen.kt:365-379` vs `553-566`) | Di HP ada tombol pill hijau **`Ganti`** di kanan atas. Di Tablet tombol tersebut hilang (hanya `clickable` tersembunyi di teks nama toko tanpa indikator panah/chip). | Tambahkan tombol pill **`Ganti`** (atau dropdown chip nama bisnis + ikon panah bawah) yang jelas saat `canManageWorkspaces == true`. |
| **F4** | **Pengaturan Tablet Hilang Banyak Fitur HP** (`PrinterSettingsScreen.kt:212-383` vs `558-719`) | Di Tablet **tidak ada** toggle **`Lacak Stok Menu (F&B)`**, **`Mode Barcode / SKU (F&B)`**, **`Format Barcode`**, **`Auto-Fill Barcode Online`**, dan **`Katalog Barcode Indonesia (Offline)`**. Selain itu, saat `QRIS & Rekening Bank (Terkunci PIN)` diklik di Tablet (`line 342`), malah membuka `onEditStoreProfile()` bukan form QRIS/Bank! | Samakan 100% isi Pengaturan Tablet dengan Mode HP (termasuk toggle stok F&B, barcode, katalog offline, dan target klik QRIS/Bank). |
| **F5** | **Fitur POS HP Hilang di Tablet** (`POSScreen.kt:200-445`) | Di Tablet belum ada: tombol **Toggle Grid/List**, **Badge Qty** pada kartu produk yang sudah masuk keranjang, dan tombol **Kamera Scanner Barcode** di search bar. | Tambahkan parity penuh (toggle Grid/List, badge qty, tombol kamera barcode, dan `trackStock = trackStock`). |

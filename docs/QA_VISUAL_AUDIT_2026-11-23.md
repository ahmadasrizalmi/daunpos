# DaunPOS — Visual QA S6

**Tanggal:** 23 November 2026  
**Status:** Partial QA; masih berjalan  
**Perangkat uji:** LDPlayer / Android 9, resolusi 900 × 1600  
**Package:** com.daunpos.app  
**Versi:** 2.3.0 / versionCode 12 (debug build)  
**Workspace testing:** DaunPOS Test Store — Retail & Toko; DaunPOS Jasa Test — Jasa & Layanan

## 1. Ringkasan hasil

Pengujian dilakukan pada aplikasi yang berjalan di LDPlayer. Database aplikasi di-reset karena lingkungan ini khusus development/testing dan tidak berisi data merchant penting.

| Area | Hasil |
|---|---|
| Reset app data | Berhasil; aplikasi kembali ke onboarding |
| Setup Retail dan Jasa | Berhasil membuat dua workspace berbeda |
| MainScreen/header | Perbaikan status bar terverifikasi secara visual |
| Katalog Retail | Produk Laptop test berhasil ditambahkan; stok berkurang setelah transaksi |
| POS Retail | Cart, checkout tunai, receipt, dan manual share berhasil |
| Laporan Retail | Filter Hari Ini/Minggu Ini/Bulan Ini konsisten |
| Invoice Jasa | Invoice #INV-0001 berhasil diterbitkan dengan DP dan pelunasan |
| Status pengerjaan | Menunggu → Dikerjakan → Selesai berhasil |
| Laporan Jasa | Nilai invoice, pembayaran masuk, dan sisa tagihan sesuai |
| Invoice PDF | Berhasil disimpan dan file PDF terverifikasi |
| Manual Share Intent | Android Share Sheet untuk struk dan invoice berhasil dibuka |
| Laporan PDF/CSV | Berhasil disimpan melalui SAF; CSV diperiksa |
| Multi-business | Dua workspace tampil dan data dasar tetap terpisah saat switch |
| QRIS/transfer | Guard konfigurasi belum diisi tampil dengan benar |
| Printer fisik | Belum diuji |

Bukti screenshot dan file ekspor:
- `design/audit/s6-2026-11-23/`
- `design/audit/s6-2026-11-23/exports/`

## 2. Reset dan onboarding testing

- Menjalankan `adb shell pm clear com.daunpos.app`; hasil `Success`.
- Aplikasi kembali ke halaman awal dan onboarding berjalan normal.
- Workspace testing dibuat dengan kategori Retail.
- Untuk mempercepat siklus reset dan pengujian, debug build diberi nilai awal nama toko dan PIN testing melalui `BuildConfig.DEBUG`.
- Nilai awal tersebut hanya aktif pada debug build; release build tetap meminta pengguna membuat PIN sendiri.
- Tidak ada PIN lama yang dipakai atau dipertahankan.

## 3. Hasil pengujian POS Retail

### Setup katalog dan produk

Produk testing:
- Nama: Laptop test.
- Kategori: Elektronik.
- Harga jual: Rp7.500.000.
- Stok awal: 5 pcs.

Hasil:
- Produk berhasil disimpan dan tampil pada Manajemen Barang.
- Produk tampil di halaman Kasir.
- Label stok pada kartu produk menunjukkan sisa 5.
- Header workspace tidak lagi bertumpuk dengan status bar Android.

### Keranjang dan checkout

- Menambahkan Laptop test mengubah cart menjadi 1 item dengan total Rp7.500.000.
- Detail cart menampilkan nama item, kuantitas, subtotal, dan total.
- Halaman pembayaran menampilkan metode Tunai, QRIS, dan Transfer Bank.
- Uang pas mengisi nominal Rp7.500.000.
- Kembalian dihitung Rp0.
- Tombol penyelesaian aktif setelah nominal pembayaran mencukupi.
- Transaksi berhasil disimpan dengan nomor `#INV-0001`.
- Struk menampilkan total, metode Tunai, uang diterima, dan kembalian dengan benar.

Transaksi tersebut adalah data testing yang memang dibuat selama QA, bukan transaksi merchant nyata.

### Receipt sharing

- Tombol Bagikan membuka Android Share Sheet.
- Opsi aplikasi yang ditampilkan oleh emulator antara lain Bluetooth, Messaging, dan Quick Share.
- Ini membuktikan jalur berbagi manual melalui Share Intent berjalan.
- Tidak ada WhatsApp pairing atau pengiriman otomatis.

## 4. Hasil pengujian workspace Jasa dan multi-business

### Setup workspace dan layanan

- Workspace kedua berhasil dibuat sebagai DaunPOS Jasa Test — Jasa & Layanan.
- Workspace Retail tetap tersedia di business switcher.
- Layanan testing Potong Rambut berhasil disimpan pada kategori Salon & Grooming.
- Harga jual Rp50.000 per sesi, harga modal Rp10.000, durasi 30 menit.
- Layanan tampil pada kasir Jasa dengan label durasi dan satuan yang benar.
- Cart Jasa menampilkan 1 sesi, 30 menit, subtotal dan total Rp50.000.

### Invoice, DP, pelunasan, dan status pengerjaan

- Invoice #INV-0001 berhasil diterbitkan untuk Pelanggan Test.
- Nilai invoice Rp50.000, DP awal Rp15.000, sisa tagihan Rp35.000.
- Pembayaran lanjutan Rp35.000 berhasil dicatat; total dibayar menjadi Rp50.000 dan sisa tagihan Rp0.
- Status tagihan berubah menjadi LUNAS.
- Status pengerjaan berhasil berubah dari Menunggu → Dikerjakan → Selesai.
- Tab Invoice menampilkan invoice dengan status LUNAS dan Selesai.

### Laporan Jasa

- Invoice terbit: 1.
- Nilai invoice: Rp50.000.
- Pembayaran masuk: Rp50.000 (dua catatan pembayaran: DP dan pelunasan).
- Sisa tagihan: Rp0.

### Uji dasar isolasi workspace

- Business switcher menampilkan DaunPOS Test Store (Retail) dan DaunPOS Jasa Test (Jasa).
- Setelah berpindah dari Jasa kembali ke Retail, produk Laptop test tetap ada dengan stok 4; invoice Jasa tidak tampil pada workspace Retail.
- Setelah berpindah kembali ke Jasa, invoice #INV-0001 tetap tersedia dengan status LUNAS dan Selesai.
- Ini membuktikan isolasi dasar katalog dan invoice antar-workspace pada alur manual yang diuji; belum menggantikan automated regression untuk semua tabel dan konfigurasi.

## 5. Hasil pengujian laporan dan ekspor

### Laporan

Setelah transaksi #INV-0001:
- Omzet: Rp7.500.000.
- Profit kotor: Rp7.500.000 karena harga modal produk testing dibiarkan Rp0.
- Jumlah transaksi: 1.
- Barang terjual: 1.
- Kategori: Elektronik.
- Filter Hari Ini, Minggu Ini, dan Bulan Ini menampilkan angka yang sama untuk tanggal transaksi pengujian.

### Ekspor PDF

- Memilih Save PDF ke perangkat membuka Android Storage Access Framework.
- File tersimpan sebagai `DaunPOS-Laporan-20261123-0656.pdf`.
- Ukuran file: 36.428 bytes.
- Header file terverifikasi `%PDF-1.4`.
- Trailer file berakhir dengan `%%EOF`.

### Ekspor CSV

- Memilih Save CSV ke perangkat membuka Android Storage Access Framework.
- File tersimpan sebagai `DaunPOS-Laporan-20261123-0656.csv`.
- Ukuran file: 244 bytes.
- Isi file dibaca langsung dan memuat header laporan serta transaksi #INV-0001.
- Nilai total Rp7.500.000, metode Tunai, status SUKSES, dan item Laptop test cocok dengan data pada layar laporan.

### Ekspor invoice Jasa

- Invoice #INV-0001 berhasil disimpan melalui SAF sebagai Invoice-_INV-0001.pdf.
- Ukuran file: 35.718 bytes.
- Header file terverifikasi %PDF-1.4; trailer berakhir dengan %%EOF.
- Android Share Sheet untuk invoice berhasil dibuka.

Bukti file ekspor disimpan di design/audit/s6-2026-11-23/exports/.

**S8 — Export Acceptance: estimasi progres 75%.** Save laporan PDF/CSV dan invoice PDF melalui SAF berhasil. Isi CSV, header PDF, trailer PDF, dan Share Intent untuk invoice telah diverifikasi. Pembukaan PDF pada aplikasi pembaca eksternal dan pengujian file pada beberapa perangkat masih perlu dilakukan.

## 6. Temuan visual dan tindakan

### QA-001 — Header workspace bertumpuk dengan status bar

**Severity:** Major visual issue  
**Status:** <u>Fixed and visually verified</u>

Akar masalah:
- MainActivity mengaktifkan enableEdgeToEdge().
- Custom topBar pada MainScreen sebelumnya tidak menerapkan statusBarsPadding().

Perbaikan:
- Menambahkan statusBarsPadding() pada custom topBar layout phone.
- Menambahkan statusBarsPadding() pada custom topBar layout tablet.

Verifikasi:
- Halaman Kasir Retail setelah setup memperlihatkan status bar terpisah di atas header workspace.
- Halaman Laporan juga memperlihatkan header yang tidak tertimpa jam/ikon status Android.
- Perubahan tidak mengubah alur checkout.

### QA-002 — Chip kategori katalog melewati batas kanan viewport

**Severity:** Minor / needs interaction check  
**Status:** Pending

Pada screenshot Manajemen Barang, chip kategori terakhir terlihat terpotong di tepi kanan. Perlu uji horizontal swipe untuk memastikan chip terakhir dapat dijangkau.

### QA-003 — QRIS dan rekening belum dikonfigurasi

**Severity:** Environment/configuration note  
**Status:** Not a UI defect

QRIS merchant dan rekening bank belum diatur pada workspace testing. Guard untuk kedua metode tampil. Uji pembayaran QRIS/transfer penuh masih menunggu konfigurasi data testing yang valid.

## 7. Validasi build

Perintah:
- `testDebugUnitTest`
- `lintDebug`
- `assembleDebug`

Hasil validasi terakhir setelah perubahan debug seed:
- `BUILD SUCCESSFUL`.
- Unit test: 74 tests, 0 failures, 0 errors, 0 skipped.
- lintDebug berhasil; HTML report menunjukkan 40 warnings.
- assembleDebug berhasil.
- Debug APK berhasil diinstal ulang pada LDPlayer.
- BuildConfig generation aktif melalui `buildFeatures.buildConfig = true`.

## 8. Pengujian yang belum selesai

- Workspace kategori F&B.
- Cicilan bertahap lebih dari satu kali pada invoice Jasa.
- Halaman detail transaksi Retail dan riwayat pembayaran untuk banyak invoice.
- Kustomisasi struk dan preview PDF thermal.
- Printer Bluetooth fisik 58/80 mm dan cash drawer.
- QRIS merchant yang benar-benar dikonfigurasi.
- Transfer dengan rekening yang benar-benar dikonfigurasi.
- Tablet portrait/landscape, split-screen, dan font scale 1.3×/1.5×.
- Perilaku keyboard/IME pada form yang panjang.
- Uji transaksi saat Wi-Fi benar-benar dimatikan. Saat radio Wi-Fi dimatikan dari quick settings, transport ADB LDPlayer ikut terputus; pengujian offline belum boleh dinyatakan lulus.

## 9. Status sprint

- **S6 — Product Experience QA: 45% (re-baselined).** QA Retail end-to-end dan alur Jasa sudah memberi bukti fungsional, tetapi audit UI/UX eksplisit, F&B, hardware, serta matriks perangkat masih berjalan. Standar baru: docs/PRODUCT_EXPERIENCE_QA_STANDARD.md.
- **S7 — Multi-business: 70%.** Dua workspace Retail/Jasa berhasil dibuat, ditukar, dan menunjukkan isolasi dasar katalog/invoice. Automated regression, seluruh konfigurasi, migrasi, serta backup/restore masih pending.
- **S8 — Export Acceptance: 75%.** Laporan PDF/CSV dan invoice PDF berhasil disimpan melalui SAF; isi CSV, header/trailer PDF, serta Share Intent invoice terverifikasi.

Langkah selanjutnya:
1. Lanjutkan QA kategori F&B.
2. Uji cicilan invoice lebih dari satu tahap dan edge cases pembayaran.
3. Uji detail transaksi Retail dan kustomisasi struk.
4. Buka PDF/CSV menggunakan aplikasi eksternal dan uji share pada beberapa aplikasi.
5. Uji perangkat printer fisik jika tersedia.
6. Selesaikan matriks tablet, ukuran layar, dan keyboard.
7. Lakukan uji offline dengan metode yang tidak memutus transport pengujian.
## 10. UI/UX consistency review — 23 November 2026

### QA-004 — Identitas aplikasi tampil dua kali pada halaman Kasir

**Severity:** Minor visual redundancy  
**Status:** <u>Fixed and visually verified</u>

Temuan:
- Header utama MainScreen sudah menampilkan logo DaunPOS dan nama workspace.
- Header internal POSScreen sebelumnya mengulang logo/teks merek dan menampilkan label “Petugas: Pemilik” yang tidak menambah konteks pada mode personal.

Perbaikan:
- Menghapus logo dan teks merek kedua dari header internal POS phone.
- Menghapus label “Petugas: Pemilik”; header fitur cukup menampilkan judul kontekstual “Kasir”.
- Pada POS Jasa, badge “Staf: Umum” dan menu tujuan yang tidak relevan juga disembunyikan; konteks transaksi internal ditetapkan sebagai “Layanan”.
- Informasi workspace dan logo tetap berada di header utama.

Verifikasi:
- Screenshot terbaru design/audit/s6-2026-11-23/s6-service-main-single-brand-final.png.
- Screenshot terbaru menunjukkan logo workspace satu kali, header Kasir tanpa Petugas/Staf, dan tombol printer tetap tersedia.

### QA-005 — Ikon kategori Jasa terlalu spesifik

**Severity:** Minor visual consistency  
**Status:** <u>Fixed and visually verified</u>

Temuan:
- Ikon gunting (ContentCut) memberi kesan bahwa kategori Jasa hanya untuk salon/barbershop.
- Kategori Jasa juga mencakup fotografi, kebersihan, laundry, pijat, servis, konsultasi, dan jasa lainnya.

Perbaikan:
- Mengganti ikon kategori Jasa menjadi Material icon MiscellaneousServices, ikon generik untuk berbagai jenis layanan.
- Menggunakan ikon yang sama secara konsisten pada kartu pemilihan kategori bisnis, tab/navigasi Layanan, dan badge kategori pada kasir.
- Ikon Schedule tetap digunakan hanya untuk informasi estimasi durasi, bukan identitas kategori Jasa.

Verifikasi:
- Screenshot design/audit/s6-2026-11-23/s6-business-category-universal-service-icon.png.
- Screenshot design/audit/s6-2026-11-23/s6-service-workspace-single-brand.png.
- Tidak ada lagi referensi ContentCut pada source Kotlin aplikasi.

### QA-006 — Kategori item terlalu banyak ditentukan aplikasi

**Severity:** UX content completeness  
**Status:** <u>Superseded and corrected</u>

Catatan koreksi:
- Implementasi sebelumnya sempat menambahkan kategori bawaan seperti Fotografi, Kebersihan, Laundry, Pijat & Wellness, serta kategori F&B/Retail.
- Keputusan tersebut tidak sesuai dengan prinsip produk personal yang fleksibel dan justru menjejali pengguna dengan pilihan yang belum tentu diperlukan.
- Seluruh daftar kategori bawaan kini dihapus dari BusinessCategory. Kategori item/menu/layanan bersifat opsional dan hanya berasal dari kategori yang dibuat pengguna.
- Kategori yang sudah tersimpan pada produk/transaksi lama tetap dipertahankan agar histori tidak berubah.
- Subtitle kategori bisnis Jasa juga dibuat netral: “Berbagai usaha berbasis layanan”.

### Prinsip konsistensi ikon

- Ikon pada tingkat kategori bisnis harus menggambarkan kelompok usaha secara umum, bukan satu jenis jasa.
- Ikon spesifik seperti gunting, kamera, mesin cuci, atau alat pijat hanya digunakan pada item/fitur yang benar-benar mewakili aktivitas tersebut, bila kelak diperlukan.
- Ikon kategori yang sama harus konsisten pada onboarding, navigasi, badge, dan tampilan workspace.
- Logo merek ditampilkan satu kali pada header utama; header fitur menggunakan judul dan informasi kontekstual, bukan mengulang identitas merek.

### Validasi build setelah perbaikan UI/UX

- testDebugUnitTest: 74 tests, 0 failures, 0 errors, 0 skipped.
- lintDebug: BUILD SUCCESSFUL; 40 warnings dan 3 informational findings.
- assembleDebug: BUILD SUCCESSFUL.
- Debug APK: app/build/outputs/apk/debug/app-debug.apk (20.006.044 bytes).
- APK berhasil diinstal ulang ke LDPlayer.
- Halaman Kasir Retail/F&B dan Jasa diperiksa setelah login; kategori Jasa dan workspace baru juga berhasil dibuat dan ditampilkan.

**Status S6:** estimasi tetap 65%. Perbaikan ini menambah bukti konsistensi UI/UX, tetapi belum menyelesaikan QA seluruh halaman, matriks tablet, printer fisik, dan edge cases lainnya.
### QA-007 — Placeholder ikon layanan pada katalog dan keranjang

**Severity:** Minor visual consistency  
**Status:** <u>Fixed and visually verified</u>

Temuan:
- Kartu layanan tanpa foto sebelumnya memakai emoji bawaan produk berupa kotak paket, sehingga lebih menyerupai barang retail.
- Baris item pada keranjang layanan juga memakai emoji produk yang sama.

Perbaikan:
- ProductThumbnail sekarang menerima fallback icon generik untuk kategori Jasa.
- Ikon MiscellaneousServices dipakai pada kartu layanan di kasir, daftar Manajemen Layanan, dan baris item di keranjang.
- Foto layanan yang diunggah tetap menjadi prioritas; fallback icon hanya muncul ketika foto tidak tersedia.
- Emoji bawaan produk Retail/F&B tetap dipertahankan.

Verifikasi:
- Screenshot design/audit/s6-2026-11-23/s6-service-management-generic-categories.png.
- Screenshot design/audit/s6-2026-11-23/s6-service-cart-generic-icon.png.
- Layanan testing “Jasa Bersih Rumah” kategori Kebersihan, harga Rp150.000/kunjungan, tampil dengan ikon universal pada kartu dan keranjang.

### QA-008 — Filter kategori tampil tanpa kebutuhan

**Severity:** UX interaction check  
**Status:** <u>Corrected; regression pending on fresh workspace</u>

- Chip “Semua” disembunyikan bila belum ada kategori buatan pengguna.
- Filter hanya muncul setelah item memiliki kategori yang dibuat pengguna.
- Form tambah item menerima kategori kosong; dropdown saran hanya tersedia jika workspace memang sudah memiliki kategori tersimpan.
- Dropdown saran dibatasi tinggi maksimum 240 dp dan dapat discroll.
- Screenshot lama yang menampilkan daftar kategori bawaan tidak lagi mewakili perilaku source terbaru.

### Validasi build final setelah fallback icon layanan

- testDebugUnitTest: 74 tests, 0 failures, 0 errors, 0 skipped.
- lintDebug: BUILD SUCCESSFUL; 40 warnings dan 3 informational findings.
- assembleDebug: BUILD SUCCESSFUL.
- Debug APK final: app/build/outputs/apk/debug/app-debug.apk (20.006.020 bytes; 23 November 2026, 13:15).
- APK final berhasil diinstal ulang ke LDPlayer; halaman Kasir Jasa, kartu layanan, dan keranjang diperiksa secara visual.

## 11. Review UX dari 12 screenshot pengguna — 23 November 2026

Review ini menilai screenshot yang dikirim pengguna (12 gambar). Screenshot diperlakukan sebagai bukti masalah yang dirasakan pengguna. Saat dibandingkan dengan source yang saat ini ada di workspace, beberapa tampilan tampaknya berasal dari revisi/build sebelumnya; karena itu, status perbaikan source tidak boleh otomatis dianggap terverifikasi pada APK yang menghasilkan screenshot tersebut.

### Temuan visual dan usability

| ID | Area | Observasi pada screenshot | Severity |
| --- | --- | --- | --- |
| UX-017 | Header POS/Jasa | Badge “Staf: Umum” dan label petugas membuat mode personal terasa seperti aplikasi multi-role. Menu tujuan Layanan/Pelanggan/Online-Kurir juga tidak relevan bila muncul pada workspace Jasa. | P1 |
| UX-018 | Kartu manajemen layanan | Teks “Stok tidak dilacak” adalah informasi teknis yang tidak perlu bagi pemilik jasa. | P1 |
| UX-019 | Form tambah layanan | Dropdown kategori panjang membuat form terasa dipenuhi preset dan menutupi konteks form. “Umum” juga tidak perlu dipaksakan sebagai kategori. | P1 |
| UX-020 | Pemilih foto | Tombol besar dengan label dua baris mengambil perhatian berlebihan dan mendesak helper text. | P2 |
| UX-021 | Durasi layanan | Label dan dropdown satuan tidak terlihat sebagai satu kelompok field yang seimbang. | P2 |
| UX-022 | Laporan jasa | KPI dan panel ringkasan memiliki hierarki yang kurang tegas; helper text terlalu panjang untuk informasi yang dapat disampaikan lebih ringkas. | P2 |
| UX-023 | Filter katalog | Chip kategori F&B padat; perlu uji scroll, density, dan target sentuh pada lebar compact. | P2 |
| UX-024 | Keranjang jasa | Nama layanan, satuan/kunjungan, catatan, dan kontrol kuantitas belum memiliki hierarki yang cukup jelas. | P2 |
| UX-025 | Ringkasan invoice | Nama pelanggan, jumlah layanan, tanggal, status, total, dan sisa tagihan perlu alignment serta grouping yang konsisten. | P2 |
| UX-026 | Pembayaran DP | Screenshot memperlihatkan preset Tanpa DP/30%/Lunas. Preset 30% bukan aturan universal dan dapat mengarahkan keputusan pengguna. | P1 |
| UX-027 | Metode DP | Kartu metode pembayaran dan field uang diterima tampak padat; kontrol kondisional harus muncul hanya jika DP benar-benar lebih dari nol dan metode memerlukannya. | P2 |
| UX-028 | Preview struk | Preview digital menyerupai output terminal sempit dengan banyak garis pemisah dan ruang kosong; perlu desain dokumen yang lebih mudah dibaca. | P2 |

### Perbandingan screenshot dengan source workspace saat review

- README.md menyatakan mode personal satu pemilik/operator; multi-business adalah beberapa workspace, bukan akun/role. Metadata staf historis boleh dipertahankan, tetapi manajemen role/staf bukan bagian dari default UX personal.
- Models.kt menetapkan defaultProductCategories = emptyList() untuk kategori bisnis. MenuManagementScreen mengambil opsi kategori dari produk yang sudah ada pada workspace, bukan daftar kategori statis pada form. Karena screenshot memperlihatkan daftar kategori panjang, perlu reproduksi pada database baru yang benar-benar kosong dan database lama/seed agar sumber datanya diketahui.
- MenuManagementScreen saat ini menghitung trackStock=false untuk kategori Jasa dan ProductRow hanya menampilkan kategori, unit, serta durasi; tidak menampilkan jumlah stok atau teks “Stok tidak dilacak”. Verifikasi ulang APK terpasang tetap wajib.
- ProductDialog pada source saat ini menggunakan tombol ringkas “Pilih foto”/“Ganti foto” 48 dp, bukan label “Ambil dari galeri” yang terlihat pada screenshot. Tampilan aktual pada lebar 320/360 dp tetap perlu diperiksa.
- ServicePaymentScreen pada source saat ini memulai dpText dengan “0” dan hanya menampilkan metode pembayaran ketika needsPayment=true. Tidak ditemukan preset DP 30% pada potongan source aktif yang diperiksa. Screenshot perlu direproduksi terhadap APK final agar perbedaan build/data dapat dipastikan.
- Source masih menyimpan StoreStaff, staffList, dan metode assignment untuk kompatibilitas/fitur lama. README dan APP_BUILD menyatakan mode personal tidak menampilkan manajemen tim. Audit berikutnya harus menelusuri seluruh entry point UI dan memastikan model legacy tidak bocor menjadi pilihan operasional default.

### Keputusan desain yang harus dipertahankan

1. Workspace baru dimulai dengan katalog dan kategori kosong. Jangan mengisi contoh layanan/produk/menu secara otomatis.
2. Pengguna menambahkan layanan dengan alur minimum: nama, harga, satuan opsional, lalu simpan. Foto, kategori, durasi, deskripsi, dan modal bersifat opsional dan ditampilkan ringkas.
3. Jasa tidak menggunakan stok barang. Jika suatu usaha jasa memerlukan kapasitas/jadwal, itu merupakan fitur kapasitas/booking tersendiri dan tidak boleh disamarkan sebagai stok.
4. Satu pemilik/operator adalah alur default. Staff assignment, shift multi-kasir, dan role tidak tampil kecuali produk secara eksplisit beralih ke mode tim yang dapat diaktifkan pengguna.
5. Pembayaran awal default nol; metode pembayaran dan input uang diterima hanya muncul sesuai nominal dan metode yang dipilih.
6. Desain visual harus mengutamakan ruang kosong yang terukur, teks yang mudah dibaca, aksi primer yang jelas, dan komponen yang proporsional. Hindari menambah kartu, ikon, preset, atau label hanya untuk memenuhi ruang.

**Status:** temuan telah dimasukkan ke Product Experience QA Standard. Belum semua temuan dinyatakan fixed; status harus ditentukan melalui reproduksi pada APK final dan screenshot sesudah perbaikan.


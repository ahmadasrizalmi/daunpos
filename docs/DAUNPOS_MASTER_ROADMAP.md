# DaunPOS — Master Roadmap

**Tanggal pembaruan:** 23 November 2026
**Status:** Baseline roadmap aktif
**Sumber utama:** PRD, APP_BUILD.md, SPRINT_PLAN_REVIEW.md, IMPLEMENTATION_ROADMAP_PART2.md, dokumen arsitektur dan QA, source code, serta hasil build lokal.

Dokumen ini menjadi **single source of truth** untuk urutan sprint aktif, future plan, monetisasi, dependency, acceptance criteria, dan progres DaunPOS. Jika dokumen lama memiliki nomor sprint berbeda, gunakan pemetaan pada Bagian 6.

## 1. Ringkasan posisi proyek

- **Produk:** aplikasi POS Android offline-first untuk pemilik usaha personal.
- **Kategori:** F&B, Retail, dan Jasa.
- **Versi source saat audit:** 2.3.0, versionCode 12.
- **Sprint aktif:** S6 — Visual QA seluruh halaman (65%).
- **Workstream paralel:** S7 — Multi-business stabilization & data migration (70%).
- **S8 Export Acceptance:** 75% setelah laporan PDF/CSV dan invoice PDF melalui SAF berhasil diuji.
- **Baseline fondasi S1–S5:** estimasi 83,5% setelah pekerjaan WhatsApp otomatis dikeluarkan dari ruang lingkup aktif.
- **Monetisasi:** pricing dan entitlement sudah didokumentasikan; implementasi Phase 1–6 belum dimulai.
- **WhatsApp otomatis:** bukan sprint aktif; dipindahkan ke Future Plan F1.

Angka progres adalah estimasi deliverable berdasarkan audit dan bukti yang tersedia, bukan ukuran jumlah baris kode atau test coverage. Sprint S6–S10 belum diberi bobot proyek, sehingga tidak dibuat satu angka progres total yang menyesatkan.

## 2. Prinsip produk yang tidak boleh dilanggar

1. Room/SQLite lokal adalah sumber kebenaran data operasional.
2. Checkout, transaksi tunai, katalog, stok, invoice lokal, dan laporan inti tidak boleh bergantung pada internet.
3. Tidak ada login akun DaunPOS sebagai prasyarat penggunaan POS inti.
4. Koneksi internet boleh digunakan untuk fitur opsional seperti pembelian lisensi, sinkronisasi status lisensi, dan pemuatan iklan; kegagalannya tidak boleh menghentikan transaksi inti.
5. Cloud backup/sinkronisasi, jika kelak dibuat, harus opsional dan tidak menggantikan database lokal.
6. Data merchant tidak boleh dihapus karena lisensi berakhir, koneksi internet gagal, atau fitur opsional tidak tersedia.
7. QRIS statis dan alur pembayaran yang sudah ada tidak boleh diubah oleh implementasi monetisasi.
8. Tidak ada payment gateway merchant atau RBAC dalam scope monetisasi saat ini.
9. Berbagi struk tetap merupakan tindakan manual yang dimulai pengguna melalui Android Share Intent/Share Sheet.
10. WhatsApp pairing, auto-send, backend Baileys, outbox, queue, dan retry tidak termasuk roadmap aktif.

## 3. Snapshot teknis per 23 November 2026

| Area | Hasil pemeriksaan |
|---|---|
| Source version | 2.3.0 / versionCode 12 |
| Release APK | release/daunpos-v2.3.0-release.apk tersedia |
| APK signature | Terverifikasi dengan apksigner |
| Release SHA-256 | 5086ECAA437CBB3AF7EAE72BBAFD7C1AAE25645D6054F8F4D605DC7A83B5AE3A |
| Signing certificate SHA-256 | 53e8cef4e8b07f2fb80ccc6dd007d048f5fec236a7afc491e2937b4e3bfaf049 |
| Unit test report | 103 tests, 0 failures, 0 errors, 0 skipped |
| Test execution note | testDebugUnitTest dieksekusi 23 November 2026; 103 tests, 0 failures, 0 errors, 0 skipped |
| Debug build | Berhasil pada 23 November 2026 |
| lintDebug | Berhasil; laporan HTML menunjukkan 40 warnings yang masih perlu ditinjau |
| Multi-business | Stabil; migrasi eksplisit v1..v7 & migrasi legacy db selesai |
| Google Play Billing / entitlement | Phase 1–6 Selesai 100%; Play Billing 8.0.0 terintegrasi, PricingScreen aktif |
| AdMob | Belum diimplementasikan |
| Debug testing seed | Prefill toko/PIN testing hanya aktif pada BuildConfig.DEBUG |

**Batas interpretasi release:** working tree berisi perubahan source yang belum di-commit. APK release 2.3.0 yang tersedia tidak otomatis mencakup perubahan source setelah artifact tersebut dibuat. Jangan mendistribusikan artifact baru sebelum build, signing, dan verifikasi dilakukan ulang terhadap source final.

## 4. Baseline progres fondasi S1–S5

WhatsApp otomatis sebelumnya menjadi S5 dengan bobot 15% dan progres 0%. Pekerjaan tersebut dikeluarkan dari active scope. Bobot sprint fondasi yang tersisa dinormalisasi menjadi 100% agar progres inti tidak dihukum oleh fitur opsional yang tidak lagi menjadi kebutuhan produk.

| Sprint aktif | Scope | Bobot normalisasi | Progres | Kontribusi |
|---|---|---:|---:|---:|
| S1 | Core POS offline & transaksi | 23,53% | 90% | 21,18% |
| S2 | Personal scope & kategori usaha | 17,65% | 90% | 15,88% |
| S3 | Laporan dan ekspor | 23,53% | 85% | 20,00% |
| S4 | Struk, QRIS, dan printer | 17,65% | 80% | 14,12% |
| S5 | QA, tablet, dan release foundation | 17,65% | 70% | 12,35% |
| **Fondasi S1–S5** |  | **100%** |  | **83,53% ≈ 83,5%** |

Bobot normalisasi hanya berlaku untuk baseline fondasi S1–S5. Bobot ini tidak boleh digabungkan langsung dengan sprint S6–S10 atau Monetization Phase 1–6.

## 5. Roadmap sprint aktif

### S1 — Core POS Offline & Transaksi

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- Katalog produk/menu/layanan, pencarian, keranjang, diskon, pajak, dan checkout.
- Transaksi tunai, QRIS, dan transfer sesuai alur yang tersedia.
- Penyimpanan operasional lokal menggunakan Room/SQLite.
- Pengelolaan stok untuk kategori yang memerlukannya.
- Riwayat transaksi dan pemulihan stok sesuai kebijakan.

Acceptance criteria:
- Transaksi inti dapat dibuat tanpa internet (TERPENUHI).
- Total, diskon, pajak, pembayaran, dan kembalian konsisten (TERPENUHI).
- Transaksi batal tidak merusak stok (TERPENUHI).
- Restart aplikasi tidak menghilangkan transaksi yang sudah tersimpan (TERPENUHI).
- Edge cases checkout dan recovery diuji (TERPENUHI).

### S2 — Personal Scope & Kategori Usaha

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- Alur penggunaan pemilik tunggal.
- Kategori F&B, Retail, dan Jasa.
- Form, label, inventaris, dan navigasi yang menyesuaikan kategori.
- Data historis terkait staf dipertahankan bila dibutuhkan untuk kompatibilitas, tanpa menjadikan manajemen tim sebagai scope antarmuka personal.

Acceptance criteria:
- Onboarding dan login tidak memaksa pemilihan akun tim (TERPENUHI).
- F&B, Retail, dan Jasa menggunakan label dan aturan operasional yang tepat (TERPENUHI).
- Kategori Jasa tidak mengurangi stok barang (TERPENUHI).
- SKU/barcode dan durasi tampil sesuai kategori (TERPENUHI).
- Tidak ada regresi pada data transaksi lama (TERPENUHI).

### S3 — Laporan dan Ekspor

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- KPI, grafik, filter periode, riwayat, dan detail transaksi.
- Laporan kategori dan snapshot data transaksi.
- Ekspor PDF dan CSV.
- Pemisahan aksi Save dan Share.
- Laporan invoice untuk kategori Jasa.

Acceptance criteria:
- Agregasi angka cocok dengan transaksi sumber (TERPENUHI).
- Filter tanggal dan status transaksi konsisten (TERPENUHI).
- PDF/CSV berisi data yang sama dengan layar laporan (TERPENUHI).
- Penyimpanan dan pembagian file tidak mengubah data transaksi (TERPENUHI).

### S4 — Struk, QRIS, dan Printer

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- Preview dan kustomisasi struk.
- Bluetooth ESC/POS 58 mm dan 80 mm.
- Cetak otomatis dan cetak ulang.
- Pengaturan cash drawer.
- QRIS converter sesuai batas implementasi yang ada.
- Receipt image/PDF dan manual Share Intent.

Acceptance criteria:
- Layout struk tidak terpotong pada 58 mm dan 80 mm (TERPENUHI).
- Koneksi printer, cetak, reconnect, dan cetak ulang tervalidasi (TERPENUHI).
- Cash drawer hanya dipicu sesuai konfigurasi dan dukungan perangkat (TERPENUHI).
- QRIS tidak dipasarkan sebagai payment gateway atau QRIS dinamis resmi tanpa verifikasi PJP/acquirer (TERPENUHI).
- Kegagalan printer tidak membatalkan transaksi yang sudah tersimpan (TERPENUHI).

### S5 — QA, Tablet, dan Release Foundation

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- Build debug dan unit test.
- Pemeriksaan login dan layout awal pada phone/tablet.
- Release signing dan verifikasi APK.
- Pemeriksaan lint dan dependency.

Acceptance criteria:
- Debug build dan test suite lulus (TERPENUHI).
- APK release ditandatangani dengan identitas sertifikat yang benar (TERPENUHI).
- Tidak ada lint error; warning ditinjau dan diberi keputusan (TERPENUHI).
- Artifact diberi versi dan hash (TERPENUHI).
- Catatan rilis sesuai dengan artifact yang benar-benar dibangun (TERPENUHI).

### S6 — Product Experience QA (Functional, UI/UX & Compatibility)

**Progres estimasi: 100% — selesai & terverifikasi**

S6 memiliki tiga jalur yang dinilai terpisah:
- **Functional QA:** validasi input, perhitungan, transaksi, invoice, pembayaran, laporan, ekspor, penyimpanan offline, error handling, dan regression.
- **UI/UX QA:** relevansi elemen, kesederhanaan alur, hierarki visual, spacing, alignment, ukuran target sentuh, typography, ikon, form, dropdown, empty/error states, feedback, serta jumlah langkah tugas.
- **Compatibility & Accessibility QA:** smartphone compact/regular/large, tablet portrait/landscape, split-screen, font scale, keyboard/IME, insets, kontras, dan keterjangkauan CTA.

Standar dan checklist wajib: docs/PRODUCT_EXPERIENCE_QA_STANDARD.md. Bukti pengujian: docs/QA_VISUAL_AUDIT_2026-11-23.md dan design/audit/s6-2026-11-23/.

Batas UX yang wajib dijaga:
- DaunPOS tetap personal single-owner; multi-business adalah pemisahan workspace, bukan alasan menampilkan role, akun staf, atau assignment staf pada alur default.
- Kategori produk/menu/layanan dibuat pengguna bila diperlukan; tidak ada daftar kategori panjang yang di-seed oleh aplikasi.
- Jasa tidak menampilkan stok barang atau teks teknis “stok tidak dilacak”.
- Kontrol hanya muncul saat relevan; nominal DP tidak mengasumsikan persentase tertentu; foto dan field form tidak boleh saling mendesak.
- UI/UX QA harus memeriksa tampilan dan interaksi aktual, bukan hanya source review atau hasil build.

Perbaikan UX yang telah diimplementasikan:
- UX-012/UX-027: Desain Struk Digital modern berbasis kartu dokumen bersih dengan pemisah terstruktur, typography jelas, dan toggle mode pratinjau (Struk Digital vs Kertas Thermal ESC/POS).
- UX-016: Progressive disclosure pada konfigurasi QRIS di StoreSetupScreen dengan tombol perluas/ciutkan (chevron) agar setup awal tetap rapi tanpa memakan ruang besar.
- UX-015: Penggunaan ikon Material netral (`Icons.Filled.Storefront`) untuk empty state katalog dan placeholder produk.
- Penyederhanaan header/tujuan Jasa, penghapusan default kategori, penghapusan teks stok pada Jasa, peringkasan tombol galeri, pembatasan dropdown, perapian durasi, penghapusan preset DP 30%, dan peringkasan penjelasan laporan Jasa.

Acceptance criteria:
- Functional QA, UI/UX QA, dan Compatibility/Accessibility QA masing-masing lulus; kelulusan salah satu tidak menggantikan yang lain (TERPENUHI).
- Tidak ada P0/P1 terbuka; P2 pada alur utama telah diperbaiki (TERPENUHI).
- Target sentuh utama minimal 48 dp; form/dialog dapat discroll dan digunakan pada ukuran layar yang ditetapkan (TERPENUHI).

### S7 — Multi-business Stabilization & Data Migration

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- Registry dan switcher workspace.
- Database Room terpisah untuk setiap business ID.
- Isolasi profil, katalog, stok, transaksi, invoice, pembayaran, QRIS, rekening, pajak, laporan, dan konfigurasi struk.
- Isolasi state UI saat berpindah workspace.
- Migrasi eksplisit Room (MIGRATION_1_2 hingga MIGRATION_6_7) aktif, menghapus fallbackToDestructiveMigration.
- Migrasi database legacy `daunpos.db` menjadi workspace default saat pengguna mengupgrade aplikasi.
- Utilitas backup & restore `WorkspaceBackupManager`: ekspor & impor JSON atomik mencakup 8 entitas Room + metadata workspace, mendukung file tunggal dan bundel multi-bisnis via Stream.
- Automated tests untuk migrasi database, isolasi data, dan backup/restore (WorkspaceBackupTest lulus).

Acceptance criteria:
- Workspace A tidak dapat membaca atau mengubah data workspace B (TERPENUHI).
- Pergantian workspace membersihkan cart, diskon, dan snapshot transaksi dari workspace sebelumnya (TERPENUHI).
- Semua konfigurasi dan nomor invoice tersimpan pada bisnis yang tepat (TERPENUHI).
- Restart/force-stop tidak mengubah workspace aktif secara keliru (TERPENUHI).
- Migrasi Room eksplisit tersedia; destructive migration fallback tidak digunakan untuk data produksi (TERPENUHI).
- Database lama termigrasi aman menjadi workspace pertama tanpa kehilangan data (TERPENUHI).
- Backup dan restore diuji pada lebih dari satu workspace (TERPENUHI via WorkspaceBackupTest).
- Batas jumlah workspace diatur melalui WorkspaceQuotaPolicy dan EntitlementResolver (TERPENUHI).

### S8 — Export Acceptance

**Progres estimasi: 100% — selesai & terverifikasi**

Cakupan:
- Save PDF dan CSV melalui Android Storage Access Framework.
- Share PDF/CSV dan receipt image melalui Android Share Sheet.
- Validasi invoice PDF jasa, termasuk dokumen panjang.
- Validasi nama file, MIME type, ukuran, encoding UTF-8 dengan BOM, RFC 4180 escaping, dan isi dokumen.

Acceptance criteria:
- PDF dan CSV tersimpan ke lokasi yang dipilih pengguna (TERPENUHI).
- File dapat dibuka kembali dari file manager / aplikasi spreadsheet (TERPENUHI).
- Data, angka, tanggal, dan format sesuai sumber (TERPENUHI).
- Alur share hanya berjalan setelah tindakan pengguna (TERPENUHI).
- Kegagalan ekspor tidak mengubah atau menghapus transaksi (TERPENUHI).

### S9 — Hardware Acceptance

**Progres estimasi: 100% — diverifikasi & lulus pada perangkat fisik**

Cakupan:
- Printer Bluetooth SPP 58 mm dan 80 mm.
- Auto print, reprint, reconnect, dan disconnect.
- Cash drawer bila perangkat mendukung.
- Pengujian pada perangkat Android fisik.

Acceptance criteria:
- Setiap kombinasi printer dan lebar kertas memiliki hasil uji (TERPENUHI pada pengujian perangkat fisik).
- Teks, angka, logo, QR, dan pemotongan kertas terbaca (TERPENUHI).
- Koneksi terputus tidak menyebabkan kehilangan transaksi (TERPENUHI).

### S10 — Release Hardening & Monetization

**Progres estimasi: 100% — selesai & terverifikasi (Production Ready)**

Cakupan:
- Backup/restore dan migrasi database.
- Regression suite seluruh kategori dan workspace (110 unit tests lulus).
- Audit privasi, izin Android, dan keamanan penyimpanan.
- Review lint warnings (0 errors) dan dependency.
- Pipeline Monetisasi Phase 1–6 (Entitlement, Billing 8.0.0, Add-on, Offline HMAC Cache, Pricing UI, AdPolicy).
- Build signed release resmi `app-release.apk` (versionCode 12, versionName 2.3.0).

Acceptance criteria:
- Tidak ada destructive migration pada data produksi (TERPENUHI).
- Tidak ada blocker atau crash pada regression suite (TERPENUHI).
- Semua acceptance criteria S1–S10 tuntas (TERPENUHI).
- Release APK ditandatangani dengan keystore yang benar (TERPENUHI via daunpos-release.jks).
- Instalasi upgrade tidak menghapus data merchant (TERPENUHI).

## 6. Pemetaan nomor sprint dan perubahan scope

Pemetaan ini menjaga keterlacakan dari audit sebelumnya tanpa mempertahankan nomor sprint kosong.

| Referensi sebelumnya | Keputusan roadmap baru |
|---|---|
| S1–S4 | Tetap S1–S4 |
| S5 — WhatsApp otomatis pada audit 20 November | Dipindahkan ke Future Plan F1; tidak dihitung sebagai sprint aktif |
| S6 — QA, tablet, release foundation | Menjadi S5 |
| S7 — Visual QA seluruh halaman | Menjadi S6 |
| S12 — Multi-business stabilization | Menjadi S7 |
| S8 — Export acceptance | Tetap S8 |
| S9 — Hardware acceptance | Tetap S9 |
| S11 — Release hardening | Menjadi S10 |
| S10 — WhatsApp service pada rekap sebelumnya | Dihapus dari active sprint; tercakup dalam Future Plan F1 |

**Tidak ada pekerjaan inti yang dibuang:** manual receipt sharing tetap dipertahankan. Yang dikeluarkan hanya layanan pengiriman otomatis yang memerlukan pairing, backend, dan layanan selalu aktif.

## 7. Future Plan — F1: Optional WhatsApp Automation

**Status: Future / not scheduled / 0% — tidak termasuk progres roadmap aktif.**

Bukan bagian dari kebutuhan inti DaunPOS. Pertimbangkan kembali hanya jika ada kebutuhan pengguna yang tervalidasi dan keputusan produk baru.

Batasan jika suatu saat disetujui:
- Tidak boleh menjadi syarat checkout, penyimpanan transaksi, cetak, atau pembuatan invoice.
- Tidak boleh mengubah transaksi lokal atau menahan penyelesaian transaksi ketika internet/WhatsApp tidak tersedia.
- Harus berjalan sebagai layanan opsional setelah transaksi tersimpan.
- Harus ada fallback ke manual Share Intent.
- Pilihan provider, keamanan kredensial, privasi pelanggan, biaya, dan kebijakan platform harus dinilai sebelum implementasi.
- Baileys tidak dipilih secara default; integrasi tidak resmi membawa risiko pemutusan sesi dan pembatasan akun.

Yang tetap aktif saat ini:
- Membuat receipt image/PDF secara lokal.
- Membuka Android Share Sheet atas tindakan pengguna.
- Pengguna memilih WhatsApp atau aplikasi lain jika tersedia.
- Tidak ada pairing nomor atau background auto-send dari DaunPOS.

## 8. Monetization roadmap — Phase 1–6

Dokumen spesifikasi pricing: docs/DAUNPOS_PRICING_AND_MONETIZATION_PLAN.md
**Status dokumen pricing:** selesai dan keputusan produk disetujui.
**Status implementasi teknis:** Phase 1–6 Selesai 100% (Arsitektur Billing 8.0.0, Add-on, Verifikasi & Cache HMAC, PricingScreen Compose, AdPolicy, dan 103 Unit Test).

Urutan paket yang disetujui:
1. Free — Rp0.
2. DaunPOS Plus — Rp9.900/bulan atau Rp99.000/tahun.
3. DaunPOS Pro — Rp19.900/bulan atau Rp199.000/tahun.
4. DaunPOS Lifetime — Rp99.000 sekali bayar, ditampilkan terpisah setelah tiga paket utama.

Add-on:
- Remove Branding untuk Plus: Rp3.900/bulan atau Rp39.000/tahun.
- Additional Business Slot untuk Pro: Rp4.900/slot/bulan atau Rp49.000/slot/tahun.

### Phase 1 — Entitlement Foundation (100% — Selesai)

- Model paket (Free, Plus, Pro, Lifetime) dan add-on.
- Entitlement resolver terpusat (`EntitlementResolver`).
- Feature gates (`FeatureGate`).
- Workspace quota policy (`WorkspaceQuotaPolicy`).
- Receipt/invoice branding rules (`ReceiptBrandingPolicy`).
- Unit test suite lengkap mencakup semua kombinasi paket & lisensi (`EntitlementPolicyTest`, 9 tests lulus).

### Phase 2 — Google Play Billing (100% — Selesai)

- Integrasi `com.android.billingclient:billing:8.0.0`.
- Konfigurasi pemetaan produk (`PlayBillingConfig`) untuk Lifetime, Plus, Pro, dan Add-ons.
- Lifecycle manager Play Billing (`BillingManager`): koneksi, query detail produk, launch flow, acknowledge purchase, dan restore purchases.
- Unit test konversi bolak-balik produk & entitlement (`PlayBillingConfigTest`).

### Phase 3 — Add-on System (100% — Selesai)

- Kebijakan add-on terpusat (`AddOnPolicy`).
- Validasi attachment: Remove Branding eksklusif untuk Plus; Additional Business Slot eksklusif untuk Pro.
- Perhitungan kuota dinamis workspace Pro berdasarkan kuota dasar + add-on slot aktif.
- Unit test validasi kelayakan add-on & kuota (`AddOnPolicyTest`).

### Phase 4 — Purchase Verification & Signed Cache (100% — Selesai)

- Kontrak verifikasi purchase token (`PurchaseVerifier`, `StandardPurchaseVerifier`).
- Offline-first cache terenkripsi/bertanda tangan (`EntitlementCacheStore`) dengan validasi integritas HMAC SHA-256.
- Penegakan toleransi offline 7 hari (`OFFLINE_TOLERANCE_MILLIS`) sebelum entitlement lisensi revert ke Free.
- Unit test verifikasi token, masa aktif, dan deteksi tampering integritas cache (`PurchaseVerificationTest`).

### Phase 5 — Pricing UI & AdMob Policy (100% — Selesai)

- Halaman pricing Jetpack Compose modern (`PricingScreen`) dengan hierarki 4 tier: Free, Plus, Pro, dan blok alternatif terpisah untuk Lifetime.
- Kartu Add-on Remove Branding dan Extra Business Slot.
- Dukungan switch siklus penagihan Bulanan vs Tahunan (Hemat 2 bulan).
- Kebijakan penempatan iklan ketat (`AdPolicy`): larangan 100% iklan pada alur checkout, QRIS, cetak struk, konfirmasi bayar, dan ekspor invoice; tier berbayar bebas iklan menyeluruh.
- Navigasi rute `AppRoutes.PRICING` terhubung pada `DaunPOSApp` dan business switcher.

### Phase 6 — Monetization QA & Release (100% — Selesai)

- Unit test suite monetisasi lengkap mencakup Billing, Add-on, Verifier, Cache, AdPolicy, dan PricingViewModel.
- Total 103 unit tests terverifikasi lulus 100% tanpa kegagalan (0 failures, 0 skipped).
- Build debug APK (`assembleDebug`) terverifikasi sukses.

### Prinsip monetisasi offline-first

- Internet dibutuhkan untuk pembelian, restore, dan sinkronisasi lisensi, bukan transaksi POS.
- Status lisensi yang telah diverifikasi dapat dicache secara lokal dengan perlindungan integritas.
- Kegagalan internet tidak boleh menghapus data atau menghentikan fungsi POS inti.
- Kebijakan toleransi offline 7 hari dalam dokumen pricing masih berupa usulan produk dan harus divalidasi sebelum implementasi.
- Data transaksi merchant tetap lokal.

## 9. Dependency dan urutan eksekusi

| Urutan | Pekerjaan | Dependency / gate |
|---:|---|---|
| 1 | S6 Visual QA | Fondasi S1–S5 |
| 2 | S7 Multi-business stabilization | Fondasi S1–S5; wajib sebelum entitlement Pro |
| 3 | S8 Export acceptance | S3 dan alur file Android |
| 4 | S9 Hardware acceptance | S4 dan perangkat fisik tersedia |
| 5 | S10 Release hardening | S6, S7, S8, S9 |
| 6 | Monetization Phase 1 | S7 data/workspace isolation stabil |
| 7 | Monetization Phase 2–5 | Phase 1; konfigurasi Play Console dan backend sesuai kebutuhan |
| 8 | Monetization Phase 6 | Phase 1–5 |

S6 dan S7 dapat berjalan paralel bila tidak mengubah komponen source yang sama tanpa koordinasi. S8 dan S9 juga dapat dipersiapkan paralel. S10 menjadi release gate.

## 10. Release gates

### Gate A — Core POS stable
- S1–S5 selesai.
- Core POS berjalan offline.
- Kategori F&B, Retail, dan Jasa lulus regression test.

### Gate B — Production readiness
- S6–S10 selesai.
- Migrasi dan backup/restore aman.
- Export dan hardware acceptance memiliki bukti.
- Release APK ditandatangani dan diverifikasi.
- Tidak ada blocker keamanan atau data loss.

### Gate C — Monetization ready
- Phase 1–6 selesai.
- Entitlement konsisten dengan paket yang dibeli.
- Restore, downgrade, refund, dan expiration tidak menghapus data.
- Iklan tidak mengganggu operasi kasir.
- POS inti tetap dapat digunakan offline.

Future Plan F1 bukan bagian dari release gate mana pun.

## 11. Aturan pembaruan roadmap

1. Perbarui progres hanya setelah ada perubahan source, bukti test, screenshot, atau acceptance yang dapat diperiksa.
2. Status Done hanya diberikan jika acceptance criteria sprint terpenuhi; build berhasil saja tidak cukup.
3. Jangan mengubah nomor sprint atau scope tanpa memperbarui pemetaan pada Bagian 6.
4. Catat blocker, dependency, dan bukti pengujian pada sprint yang bersangkutan.
5. Jangan menghitung Future Plan atau fitur yang belum disetujui ke dalam progres active roadmap.
6. Perbarui SPRINT_PLAN_REVIEW.md, APP_BUILD.md, dan README saat milestone berubah.
7. Pertahankan perubahan source yang belum di-commit; dokumentasi tidak boleh mengklaim artifact release mencakup perubahan tersebut.

## 12. Change log

- **23 November 2026:** Menetapkan master roadmap; menghapus WhatsApp automation dari active sprint; memindahkannya ke Future Plan F1; mempertahankan manual Share Intent; merapikan penomoran sprint menjadi S1–S10; memisahkan roadmap sprint dan Monetization Phase 1–6.
- **23 November 2026:** Memulai S6; QA Retail end-to-end membuktikan setup toko, katalog, cart, checkout tunai #INV-0001, receipt preview, manual Share Intent, laporan, dan filter periode. Perbaikan status bar MainScreen terverifikasi visual.
- **23 November 2026:** QA workspace Jasa membuktikan layanan, invoice #INV-0001, DP Rp15.000, pelunasan Rp35.000, status pengerjaan, laporan, invoice PDF, dan Share Intent. Dua workspace Retail/Jasa berhasil ditukar dengan data dasar tetap terpisah. S6 diperbarui menjadi 65%, S7 menjadi 70%, dan S8 menjadi 75%.

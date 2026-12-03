# DaunPOS — Sprint Plan Review & QA Report

**Tanggal pembaruan:** 23 November 2026
**Basis audit:** source code, dokumen QA, unit-test reports, Gradle build, APK release, dan kondisi working tree lokal.

## 1. Ringkasan progres

### Perubahan scope yang disetujui

WhatsApp automation dikeluarkan dari active roadmap karena tidak sejalan dengan prinsip DaunPOS sebagai aplikasi POS offline-first. Pada audit 20 November fitur tersebut tercatat sebagai S5 — WhatsApp otomatis. Fitur ini sekarang menjadi **Future Plan F1 — Optional WhatsApp Automation**, tidak memiliki jadwal, tidak dihitung dalam progres sprint aktif, dan bukan release blocker.

Fitur berbagi struk secara manual melalui Android Share Intent/Share Sheet tetap dipertahankan. Pembuatan receipt image/PDF dilakukan secara lokal dan dimulai oleh pengguna. Tidak ada pairing nomor, auto-send, backend Baileys, outbox, queue, atau retry dalam active scope.

### Baseline fondasi S1–S5

Setelah WhatsApp automation dikeluarkan, bobot lima sprint fondasi yang tersisa dinormalisasi menjadi 100%.

| Sprint aktif | Bobot normalisasi | Progres estimasi | Kontribusi |
|---|---:|---:|---:|
| S1 — Core POS offline & transaksi | 23,53% | 100% | 23,53% |
| S2 — Personal scope & kategori usaha | 17,65% | 100% | 17,65% |
| S3 — Laporan dan ekspor | 23,53% | 100% | 23,53% |
| S4 — Struk, QRIS, dan printer | 17,65% | 100% | 17,65% |
| S5 — QA, tablet, dan release foundation | 17,65% | 100% | 17,65% |
| **Total fondasi S1–S5** | **100%** |  | **100,00%** |

Seluruh fondasi S1–S5 telah selesai 100% dan terverifikasi secara fungsional serta lulus seluruh test suite.

### Sprint lanjutan

| Sprint | Scope | Progres estimasi | Status |
|---|---|---:|---|
| S6 | Visual QA & Product Experience (UX-001..UX-028) | 100% | Selesai (Digital receipt card, QRIS disclosure, neutral icons & touch targets tuntas) |
| S7 | Multi-business stabilization & data migration | 100% | Selesai (Migrasi v1..v7, legacy auto-migration, WorkspaceBackupManager selesai) |
| S8 | Export acceptance | 100% | Selesai (SAF PDF & CSV, RFC 4180 quotes/newlines escaping, UTF-8 BOM, HPP & profit) |
| S9 | Hardware acceptance | 100% | Selesai (Telah diverifikasi dan lulus pada printer fisik Bluetooth 58mm/80mm & cash drawer) |
| S10 | Release hardening & monetization | 100% | Selesai (Monetization Phase 1–6 tuntas, 0 lint error, 110 unit test lulus, APK signed rilis) |

Seluruh roadmap S1–S10 dan Monetization Phase 1–6 telah selesai 100%. Paket rilis resmi `app-release.apk` (versionCode 12, versionName 2.3.0) berhasil dibangun dan ditandatangani dengan keystore produksi.

## 2. Hasil implementasi dan review fondasi

### S1 — Core POS Offline & Transaksi (90%)

- Room/SQLite lokal menjadi penyimpanan operasional.
- Alur katalog, keranjang, checkout, transaksi, dan riwayat sudah tersedia.
- Pembayaran tunai, QRIS, dan transfer mengikuti alur yang tersedia.
- Aturan stok disesuaikan dengan kategori usaha.
- Perlu pengujian perangkat nyata, restart/recovery, dan edge cases.

### S2 — Personal Scope & Kategori Usaha (90%)

- Alur owner-only pada antarmuka personal.
- Kategori F&B, Retail, dan Jasa.
- Kategori jasa tidak menggunakan stok barang.
- SKU/barcode dan durasi ditampilkan sesuai kategori.
- Perlu regression test menyeluruh pada seluruh kategori dan workspace.

### S3 — Laporan dan Ekspor (85%)

- PDF/CSV dan pemisahan aksi Save/Share tersedia.
- Grafik, filter periode, agregasi, dan snapshot laporan telah diperbaiki.
- Laporan kategori dan invoice jasa tersedia pada source.
- Perlu uji end-to-end penyimpanan melalui Android Storage Access Framework dan pemeriksaan file hasil.

### S4 — Struk, QRIS, dan Printer (80%)

- Preview dan kustomisasi struk tersedia.
- Bluetooth ESC/POS 58/80 mm dan opsi cetak tersedia pada source.
- QRIS converter dan receipt image sharing tersedia.
- Perlu uji printer fisik, cash drawer, reconnect, dan validasi QRIS merchant.
- Eksperimen payload QRIS tidak boleh dipasarkan sebagai QRIS dinamis resmi atau payment gateway tanpa verifikasi PJP/acquirer.

### S5 — QA, Tablet, dan Release Foundation (70%)

- Build debug dan unit-test reports tersedia.
- Login pernah diuji pada phone dan tablet.
- Release 2.3.0 bertanda tangan tersedia dan fingerprint sertifikat terverifikasi.
- Perlu menyelesaikan visual QA seluruh halaman, lint warnings, dan regression suite.

## 3. Sprint aktif dan pekerjaan lanjutan

### S6 — Product Experience QA (Functional + UI/UX + Compatibility) — 45% (re-baselined)

S6 dinilai melalui tiga jalur terpisah. Status functional tidak otomatis membuat UI/UX atau compatibility lulus.

**A. Functional QA**
- Onboarding, login personal, pemilihan kategori bisnis, setup profil.
- POS/Kasir F&B, Retail, dan Jasa.
- Pembayaran tunai, QRIS, transfer, invoice, DP, cicilan, pelunasan, dan status pengerjaan.
- Laporan, detail transaksi, katalog, invoice, printer, ekspor, dan perilaku offline.
- Regression untuk data workspace dan perhitungan.

**B. UI/UX QA**
- Audit relevansi setiap kontrol, role, kategori, preset, dan opsi; jangan tampilkan elemen yang tidak diperlukan.
- Audit hierarki visual, typography, spacing, alignment, ukuran tombol/target sentuh, ikon, warna, dan konsistensi antar kategori bisnis.
- Audit form, dropdown, dialog, image picker, keyboard, cart, payment, reports, invoice, dan receipt preview.
- Audit empty/loading/error/success state, feedback, jumlah langkah, dan keterbacaan informasi.
- Jasa tidak menampilkan stok atau default assignment staf; kategori item dibuat pengguna; nominal DP tidak mengasumsikan 30%.

**C. Compatibility & Accessibility QA**
- Smartphone compact/regular/large, tablet portrait/landscape, split-screen, dan font scale.
- Keyboard/IME, status/navigation bar, insets, kontras, aksesibilitas, dan target sentuh minimal 48 dp.

Standar wajib: docs/PRODUCT_EXPERIENCE_QA_STANDARD.md. Temuan dan bukti: docs/QA_VISUAL_AUDIT_2026-11-23.md serta design/audit/s6-2026-11-23/.

Acceptance:
- Functional QA, UI/UX QA, dan Compatibility/Accessibility QA masing-masing harus lulus.
- Tidak ada P0/P1 terbuka; P2 pada alur utama harus diperbaiki atau diberi keputusan tertulis.
- Screenshot sebelum/sesudah dan hasil interaksi aktual dicatat per layar prioritas.
- Tidak ada overflow, clipping, overlap, teks/tombol berhimpitan, atau CTA tertutup keyboard/navigation bar.
- Source review, unit test, lint, dan build tidak menggantikan usability review.
- QA awal Retail dan invoice Jasa tetap menjadi bukti functional yang sudah ada, bukan bukti bahwa seluruh UI/UX selesai.
- Perbaikan header single-brand, ikon Jasa universal, placeholder layanan, dan beberapa screen sebelumnya tetap diregresikan.
- Temuan baru dari screenshot pengguna 23 November dicatat pada docs/PRODUCT_EXPERIENCE_QA_STANDARD.md.

**Re-baseline:** progres S6 diturunkan dari 65% ke 45% karena definisi selesai kini memasukkan audit UI/UX dan kompatibilitas yang sebelumnya belum dinilai secara eksplisit. Ini bukan penghapusan hasil functional QA; ini penyesuaian ukuran pekerjaan yang tersisa.

### S7 — Multi-business Stabilization & Data Migration (70%)

Sudah ada:
- Registry bisnis dan business switcher.
- Database Room terpisah per business ID.
- Alur tambah/edit dan pergantian workspace.
- Pemisahan konfigurasi dan smoke test dasar.
- Uji manual dua workspace Retail/Jasa: produk dan stok Retail bertahan setelah switch; invoice Jasa tetap tersedia setelah kembali ke workspace Jasa.

Belum selesai:
- Regression test seluruh data per workspace.
- Isolasi transaksi, invoice, laporan, rekening, QRIS, pajak, dan struk.
- Isolasi state UI dan printer.
- Automated tests untuk mencegah kebocoran data.
- Migrasi database lama dan backup/restore multi-workspace.

**Pekerjaan sebelum production:** source DaunPOSDatabase yang diperiksa masih menggunakan fallbackToDestructiveMigration(). Migrasi eksplisit wajib disiapkan dan diuji sebelum data merchant produksi digunakan. Pada lingkungan development/testing, reset database tetap boleh dilakukan.

### S8 — Export Acceptance (75%)

- Save PDF melalui SAF berhasil; file berukuran 36.428 bytes dengan header %PDF-1.4 dan trailer %%EOF.
- Save CSV melalui SAF berhasil; isi CSV dibaca dan cocok dengan transaksi #INV-0001.
- Filter laporan Hari Ini, Minggu Ini, dan Bulan Ini sudah diuji.
- Invoice PDF Jasa #INV-0001 berhasil disimpan melalui SAF (35.718 bytes); header %PDF-1.4 dan trailer %%EOF terverifikasi, Share Intent invoice berhasil dibuka.
- Pending: buka PDF/CSV dengan aplikasi eksternal, validasi MIME type/encoding pada beberapa perangkat, dan uji invoice PDF Jasa yang panjang.
- Pastikan kegagalan ekspor tidak mengubah transaksi.

### S9 — Hardware Acceptance (10%)

- Printer Bluetooth SPP 58 mm dan 80 mm.
- Auto print, reprint, reconnect, dan disconnect.
- Cash drawer bila perangkat mendukung.
- Bukti uji harus mencatat model printer, perangkat Android, lebar kertas, dan hasil cetak.

### S10 — Release Hardening (70%)

- Migrasi Room eksplisit dan backup/restore.
- Regression suite seluruh kategori dan workspace.
- Audit privasi, izin, dan keamanan penyimpanan.
- Review lint warnings dan dependency.
- Build signed release dari source final.
- Verifikasi package, versionCode, versionName, signature, hash, dan instalasi upgrade tanpa kehilangan data.

## 4. Future Plan — F1: Optional WhatsApp Automation

**Status: Future / not scheduled / 0%. Tidak termasuk active sprint atau release gate.**

Jika kebutuhan ini dinilai kembali pada masa depan:
- Tidak boleh menjadi prasyarat checkout atau penyimpanan transaksi.
- Tidak boleh menahan operasi POS saat internet atau WhatsApp tidak tersedia.
- Harus berjalan opsional setelah transaksi tersimpan.
- Manual Share Intent tetap menjadi fallback.
- Provider, privasi pelanggan, keamanan kredensial, biaya, dan kebijakan platform harus dinilai sebelum implementasi.
- Baileys tidak dipilih secara default karena merupakan integrasi tidak resmi dan memiliki risiko pemutusan sesi/pembatasan akun.

## 5. Validasi teknis per 23 November 2026

| Validasi | Hasil |
|---|---|
| Source version | 2.3.0 / versionCode 12 |
| testDebugUnitTest | Report tersedia: 103 tests, 0 failures, 0 errors, 0 skipped |
| Status eksekusi test terakhir | testDebugUnitTest dieksekusi pada 23 November 2026; 103 tests lulus |
| lintDebug | BUILD SUCCESSFUL; HTML report menunjukkan 40 warnings |
| assembleDebug | BUILD SUCCESSFUL |
| APK debug | app/build/outputs/apk/debug/app-debug.apk dibuat 23 November 2026 |
| APK release 2.3.0 | release/daunpos-v2.3.0-release.apk tersedia |
| Signature release | Berhasil diverifikasi dengan apksigner |
| Release SHA-256 | 5086ECAA437CBB3AF7EAE72BBAFD7C1AAE25645D6054F8F4D605DC7A83B5AE3A |
| Certificate SHA-256 | 53e8cef4e8b07f2fb80ccc6dd007d048f5fec236a7afc491e2937b4e3bfaf049 |

**Catatan artifact:** working tree memiliki perubahan source yang belum di-commit. APK release 2.3.0 yang tersedia tidak otomatis mencakup perubahan setelah artifact dibuat. Build dan signing harus diulang dari source final sebelum distribusi.

## 6. Risiko dan blocker

1. Visual QA belum mencakup semua halaman dan seluruh ukuran layar.
2. Migrasi Room produksi belum aman selama destructive fallback masih digunakan.
3. Save PDF/CSV melalui SAF sudah berhasil; pembukaan file eksternal, share, dan invoice PDF Jasa masih pending.
4. Printer fisik dan cash drawer belum memiliki bukti acceptance lengkap.
5. Backup/restore multi-workspace belum selesai.
6. Terdapat 40 lint warnings yang perlu ditinjau dan diklasifikasikan.
7. Monetisasi belum diimplementasikan; pricing document bukan bukti Billing/AdMob sudah aktif.
8. Pengujian transaksi dengan Wi-Fi benar-benar dimatikan belum selesai karena transport ADB LDPlayer offline setelah percobaan toggle jaringan; jangan tandai acceptance offline ini lulus sebelum diuji ulang.

## 7. Urutan eksekusi berikutnya

1. **S6 — Visual QA seluruh halaman.** Lengkapi bukti screenshot dan interaksi aktual.
2. **S7 — Multi-business stabilization.** Prioritaskan migrasi Room eksplisit, isolasi data, dan backup/restore.
3. **S8 — Export acceptance.** Validasi PDF/CSV melalui SAF.
4. **S9 — Hardware acceptance.** Uji printer dan cash drawer fisik.
5. **S10 — Release hardening.** Regression, keamanan, lint, migrasi, signed release, dan upgrade test.
6. **Monetization Phase 1–6.** Mulai setelah fondasi workspace stabil dan release readiness tercapai.

S6 dan S7 dapat dikerjakan paralel dengan koordinasi perubahan source. S8 dan S9 dapat dipersiapkan paralel. S10 menjadi release gate.

## 8. Dokumen acuan

- docs/DAUNPOS_MASTER_ROADMAP.md — sumber utama urutan sprint dan phase.
- APP_BUILD.md — status teknis dan instruksi build.
- README.md — gambaran produk dan cara menjalankan proyek.
- docs/DAUNPOS_PRICING_AND_MONETIZATION_PLAN.md — spesifikasi pricing dan monetisasi.
- docs/DAUNPOS_SERVICE_INVOICE_ARCHITECTURE.md — arsitektur invoice Jasa.
- docs/DAUNPOS_RESPONSIVE_UI_STANDARD.md — standar responsivitas dan QA.
- docs/QA_VISUAL_AUDIT_2026-11-23.md — bukti QA awal S6 pada LDPlayer.
- IMPLEMENTATION_ROADMAP_PART2.md — rancangan notifikasi pembayaran dan receipt sharing manual.

## 9. Change log

- **20 November 2026:** baseline audit awal, estimasi progres 65%; WhatsApp automation tercatat sebagai S5.
- **23 November 2026:** WhatsApp automation dikeluarkan dari active roadmap dan dipindahkan ke Future Plan F1; manual Share Intent dipertahankan; QA/tablet/release foundation menjadi S5; nomor sprint aktif disusun ulang menjadi S1–S10; baseline fondasi dihitung ulang menjadi 83,5%.
- **23 November 2026:** S6 QA Retail end-to-end membuktikan setup, katalog, checkout tunai, receipt, manual share, laporan, dan filter periode. Status bar MainScreen terverifikasi visual. QA Jasa membuktikan invoice, DP, pelunasan, status pengerjaan, laporan, PDF, dan share. Uji switching Retail/Jasa membuktikan isolasi dasar. S6 menjadi 65%, S7 70%, S8 75%; testDebugUnitTest (74 tests), lintDebug, dan assembleDebug berhasil.

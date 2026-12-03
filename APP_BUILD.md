# DaunPOS — Android POS

## Status

DaunPOS adalah MVP POS Android **offline-first untuk penggunaan personal** dengan kategori F&B, Retail, dan Jasa.

- Versi source: **2.4.0**.
- Version code: **13**.
- APK release 2.4.0 bertanda tangan tersedia pada `release/daunpos-v2.4.0-release.apk` dan `app/build/outputs/apk/release/app-release.apk`.
- SHA-256 Hash: `25309C3C0B3B46AD0B1FC6338FC45E3F9C47AD23A444DF92177785C2736068E8`.
- Status produk: **Production Ready (S1–S10 100% selesai, 110 unit tests lulus)**.
- Seluruh perbaikan UX (Struk Digital, QRIS progressive disclosure, auto-migrasi Room v1..v7, JSON backup/restore multi-workspace) aktif dan terverifikasi.

Roadmap utama: docs/DAUNPOS_MASTER_ROADMAP.md
Review sprint dan QA: docs/SPRINT_PLAN_REVIEW.md

## Target produk

DaunPOS ditujukan untuk pemilik usaha yang mengoperasikan kasir sendiri. Kategori yang didukung:

- **F&B:** menu, meja, takeaway.
- **Retail:** barang, SKU/barcode, dan stok.
- **Jasa:** layanan, estimasi durasi, invoice, DP/cicilan/pelunasan, dan status pengerjaan.

Antarmuka personal berfokus pada akun pemilik. Data historis yang berhubungan dengan staf dapat dipertahankan untuk kompatibilitas, tetapi manajemen tim bukan bagian dari scope antarmuka personal.

## Stack

- Kotlin 2.0.21
- Jetpack Compose + Material 3
- Navigation Compose 2.8.5
- Room 2.6.1 / SQLite
- Kotlin Coroutines dan Flow
- Android Bluetooth APIs
- ZXing untuk pemrosesan QR
- Coil Compose
- AGP 8.7.3 · Gradle 8.11.1
- minSdk 24 · targetSdk 35 · compileSdk 35
- Java 17

## Fitur aplikasi

1. **POS personal** — katalog produk/layanan, pencarian, keranjang, catatan item, diskon, pajak, dan checkout.
2. **Pembayaran** — tunai, QRIS statis, dan transfer dengan validasi/konfirmasi pemilik sesuai alur yang tersedia. Tidak ada payment gateway merchant.
3. **Inventaris** — stok dikelola untuk kategori yang memerlukannya; kategori Jasa tidak mengurangi stok barang.
4. **Struk** — preview, pengaturan header/footer, cetak ulang, dan Bluetooth ESC/POS 58/80 mm. Printer fisik masih memerlukan acceptance test.
5. **Laporan** — filter periode, KPI, grafik, riwayat transaksi, PDF, dan CSV.
6. **Ekspor dan berbagi** — simpan PDF/CSV melalui Android Storage Access Framework dan bagikan file melalui Android Share Sheet.
7. **Invoice Jasa** — invoice pelanggan, DP, cicilan, pelunasan, ledger pembayaran, status pengerjaan, dan PDF.
8. **PIN pemilik** — PIN 4–6 digit; tidak ada pemilihan akun tim pada antarmuka personal.

## Arsitektur data

- **Room / SQLite lokal** adalah sumber data utama untuk produk, transaksi, invoice, pembayaran, dan profil bisnis.
- **SharedPreferences** digunakan untuk metadata/konfigurasi aplikasi yang sesuai dengan implementasinya.
- Transaksi tunai, katalog, stok, invoice lokal, dan laporan inti harus tetap dapat digunakan tanpa koneksi internet.
- Google Sheets bukan database transaksi. Spreadsheet hanya menjadi format ekspor bila fitur terkait digunakan.
- Cloud backup/sinkronisasi belum menjadi prasyarat POS dan, jika dikembangkan, harus opsional.
- Multi-business menggunakan database Room terpisah per business ID; statusnya masih beta sampai migrasi dan isolasi data lulus acceptance.

## Kontrak offline-first

1. Tidak boleh ada request jaringan yang menjadi syarat untuk menyimpan atau menyelesaikan transaksi POS inti.
2. Kegagalan internet, iklan, layanan lisensi, atau aplikasi pihak ketiga tidak boleh membatalkan transaksi yang sudah tersimpan.
3. Data operasional merchant tetap lokal.
4. Pembelian/restore lisensi dan pemuatan AdMob boleh membutuhkan internet, tetapi tidak boleh memblokir POS inti.
5. Tidak ada penghapusan data saat koneksi terputus atau subscription berakhir.

## Receipt sharing dan WhatsApp

- Receipt image/PDF dibuat secara lokal.
- Berbagi dilakukan atas tindakan pengguna melalui Android Share Intent/Share Sheet.
- Pengguna dapat memilih WhatsApp atau aplikasi lain yang tersedia pada perangkat.
- Tidak ada pairing nomor, auto-send, background delivery, backend Baileys, outbox, queue, atau retry dalam active roadmap.
- WhatsApp automation hanya dicatat sebagai **Future Plan F1**, tidak dijadwalkan dan bukan syarat rilis.
- Manual Share Intent tetap menjadi jalur berbagi yang didukung.

## Development testing

- Lingkungan LDPlayer saat ini khusus development/testing; data di dalamnya merupakan data dummy.
- Debug build menyediakan prefill nama toko testing dan PIN testing melalui `BuildConfig.DEBUG` agar reset dan pengulangan onboarding tidak menghambat QA.
- Prefill tersebut hanya aktif pada debug build. Release build tetap meminta pengguna membuat PIN sendiri.
- Untuk mengulang onboarding di emulator testing, gunakan `adb shell pm clear com.daunpos.app`, lalu jalankan ulang aplikasi. Perintah ini menghapus data aplikasi pada emulator tersebut.
- Data transaksi testing boleh dibuat, dihapus, dan di-seed ulang selama QA.

## Build dan pengujian

Debug dan pengujian:

```powershell
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug --no-daemon
```

Build debug:

```powershell
.\gradlew.bat :app:assembleDebug
```

Unit test:

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

Release harus menggunakan skrip release yang sesuai dengan versi source, keystore lokal, dan konfigurasi signing yang tersedia. Jangan menaruh password atau keystore ke Git.

## Validasi teknis terakhir — 23 November 2026

| Pemeriksaan | Hasil |
|---|---|
| Source version | 2.3.0 / versionCode 12 |
| Unit-test XML reports | 74 tests, 0 failures, 0 errors, 0 skipped |
| Status task unit test | Dieksekusi pada 23 November 2026; 74 tests lulus |
| lintDebug | BUILD SUCCESSFUL; HTML report menunjukkan 40 warnings |
| assembleDebug | BUILD SUCCESSFUL |
| Debug APK | app/build/outputs/apk/debug/app-debug.apk |
| Release APK tersedia | release/daunpos-v2.3.0-release.apk |
| Release signature | Terverifikasi dengan apksigner |
| Release APK SHA-256 | 5086ECAA437CBB3AF7EAE72BBAFD7C1AAE25645D6054F8F4D605DC7A83B5AE3A |
| Certificate SHA-256 | 53e8cef4e8b07f2fb80ccc6dd007d048f5fec236a7afc491e2937b4e3bfaf049 |

APK release 2.3.0 yang tersedia memiliki versionCode 12 dan ukuran sekitar 12,66 MB. Artifact tersebut sudah diverifikasi tanda tangannya. Namun working tree saat pemeriksaan berisi perubahan source yang belum di-commit; APK release yang ada tidak otomatis mencakup perubahan setelah artifact dibuat.

**Jangan mendistribusikan build baru** sebelum source final dibangun ulang, ditandatangani dengan keystore produksi, dan diverifikasi package/version/signature/hash-nya.

## Pemeriksaan sebelum production

Urutan pekerjaan aktif:

- **S6 — Visual QA seluruh halaman (65%):** QA Retail end-to-end dan alur Jasa (layanan, cart, invoice, DP, pelunasan, status pengerjaan, laporan) sudah diuji. Perbaikan status bar MainScreen terverifikasi visual.
- **S7 — Multi-business stabilization (70%):** dua workspace Retail/Jasa berhasil dibuat dan ditukar; isolasi dasar katalog dan invoice sudah diuji. Migrasi, backup/restore, dan automated regression masih pending.
- **S8 — Export Acceptance (75%):** Save laporan PDF/CSV dan invoice PDF melalui SAF berhasil; isi CSV, header/trailer PDF, serta Share Intent invoice terverifikasi. Pembukaan file eksternal dan pengujian beberapa perangkat masih pending.
- **S9 — Hardware acceptance:** printer Bluetooth 58/80 mm, auto print, reprint, reconnect, dan cash drawer.
- **S10 — Release hardening:** regression, privasi, keamanan, lint/dependency, signed release, dan upgrade test.

Pekerjaan yang masih perlu diselesaikan sebelum production:
- DaunPOSDatabase masih menggunakan fallbackToDestructiveMigration pada source yang diperiksa. Ganti dengan migrasi eksplisit sebelum data merchant produksi digunakan.
- Multi-business masih beta dan belum lulus seluruh regression test.
- Laporan lintDebug menunjukkan 40 warnings yang harus ditinjau.
- Printer fisik dan cash drawer belum memiliki bukti acceptance lengkap.
- Backup/restore seluruh workspace belum lulus pengujian.
- Google Play Billing, entitlement, purchase verification, dan AdMob belum diimplementasikan.

Monetization Phase 1–6 dilaksanakan setelah fondasi workspace dan release readiness memenuhi dependency pada docs/DAUNPOS_MASTER_ROADMAP.md. Spesifikasi pricing ada pada docs/DAUNPOS_PRICING_AND_MONETIZATION_PLAN.md; dokumen tersebut bukan bukti fitur monetisasi telah aktif.

Dokumen historis:
- Pengaturan rekening dan checkout transfer: docs/QA_SETTINGS_TRANSFER_2026-11-20.md.
- Audit responsivitas ponsel: docs/QA_RESPONSIVE_PHONE_2026-11-20.md.
- Arsitektur invoice Jasa: docs/DAUNPOS_SERVICE_INVOICE_ARCHITECTURE.md.
- Standar UI responsif: docs/DAUNPOS_RESPONSIVE_UI_STANDARD.md.
- Catatan instalasi release lama 2.1.2: docs/RELEASE_INSTALL_2.1.2_2026-11-20.md.

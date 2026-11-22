# DaunPOS 2.1.2 — Catatan Pembaruan Perangkat

Tanggal: 20 November 2026

## Hasil instalasi

- Package: `com.daunpos.app`
- Versi sebelum: `2.1.1` (versionCode 8)
- Versi sesudah: `2.1.2` (versionCode 9)
- Metode: pembaruan langsung menggunakan `adb install -r`
- Hasil pemasangan: `Success`
- APK: `release/daunpos-v2.1.2-release.apk`

## Pemeriksaan data dan aplikasi

- `firstInstallTime` sebelum dan sesudah update tetap `2026-11-20 21:35:32`.
- `lastUpdateTime` sesudah update menjadi `2026-11-20 22:22:13`.
- Tidak menjalankan uninstall, `pm clear`, atau penghapusan data.
- MainActivity berhasil dibuka setelah update.
- Layar masuk pemilik / PIN berhasil dimuat.
- Pemeriksaan logcat setelah peluncuran tidak menemukan `FATAL EXCEPTION` atau `Fatal signal`.
- Instalasi APK dengan `-r` berhasil; ini juga mengonfirmasi tanda tangan APK cocok dengan aplikasi terpasang.

## Batas verifikasi

Pemeriksaan berhenti pada layar masuk PIN. PIN tidak dimasukkan, sehingga dashboard, produk, transaksi, dan konfigurasi toko belum diperiksa dari dalam sesi pengguna. Data aplikasi tidak dihapus selama pembaruan, tetapi pemeriksaan isi data setelah login tetap perlu dilakukan oleh pemilik aplikasi.

## Bukti

- `design/audit/daunpos-2.1.2-post-update.png` — layar awal setelah pembaruan.
- `design/audit/daunpos-login-2.1.2.png` — layar masuk pemilik setelah pembaruan.
- `design/audit/daunpos-login-2.1.2.xml` — hierarki UI layar masuk.

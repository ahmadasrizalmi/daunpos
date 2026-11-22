# DaunPOS — QA Pengaturan & Transfer Bank 2.1.2

Tanggal: 20 November 2026

## Implementasi

1. **Settings text cleanup**
   - Deskripsi QRIS, verifikasi notifikasi, koneksi printer, dan perhitungan pajak dipersingkat.
   - Keterangan lanjutan dipindahkan ke dialog informasi melalui ikon bantuan.
   - Label status dan riwayat notifikasi dipadatkan.

2. **Pengaturan rekening**
   - Menambahkan kolom Nama Bank, Nomor Rekening, dan Atas Nama.
   - Nomor rekening menerima angka saja, panjang 5–30 digit.
   - Nama bank dan pemilik rekening wajib diisi.
   - Data disimpan lokal melalui SettingsStore / SharedPreferences, tanpa koneksi internet.
   - Nilai rekening dimuat kembali saat aplikasi dibuka ulang.

3. **Checkout transfer**
   - Rekening tujuan ditampilkan hanya pada metode Transfer Bank.
   - Tampilan mencakup bank, nomor rekening, nama pemilik, dan nominal tagihan.
   - Jika rekening belum valid/diatur, verifikasi transfer manual dinonaktifkan dan checkout transfer ditolak.
   - Metode Tunai dan QRIS tidak menampilkan informasi rekening.

## Pengujian UI

Perangkat QA: Android 900 × 1600 px, density 320 dpi. Pengujian dilakukan pada package sementara `com.daunpos.app.preview`.

Data uji bersifat dummy:
- Bank: BCA
- Nomor: 55555
- Atas nama: QA

Hasil:
- Form rekening berhasil disimpan.
- Status berubah menjadi "Siap untuk pembayaran transfer".
- Data tetap tersedia setelah aplikasi dihentikan paksa dan dibuka kembali.
- Checkout Transfer Bank menampilkan seluruh informasi rekening dan nominal.
- Checkout Tunai tidak menampilkan data rekening.
- Checkout QRIS tidak menampilkan data rekening.
- Aplikasi preview dihapus setelah pengujian.
- Aplikasi produksi `com.daunpos.app` tidak ditimpa; pada saat verifikasi masih berada di versi 2.1.1 (versionCode 8).

## Screenshot dan bukti uji

- `design/audit/settings-account-card.png` — form rekening
- `design/audit/settings-account-saved.png` — penyimpanan berhasil
- `design/audit/settings-account-persisted.png` — data setelah aplikasi dibuka ulang
- `design/audit/payment-transfer-preview.png` — rekening pada metode transfer
- `design/audit/payment-cash-check.xml` — tidak ada data rekening pada Tunai
- `design/audit/payment-qris-check.xml` — tidak ada data rekening pada QRIS

## Build dan verifikasi

- Versi: 2.1.2
- versionCode: 9
- Unit test: 57 lulus, 0 gagal, 0 error, 0 skipped.
- Lint debug: 0 error, 41 warning.
- `assembleDebug`: berhasil untuk package QA preview.
- `assembleRelease`: berhasil.
- APK release bertanda tangan dan diverifikasi dengan sertifikat yang sama seperti rilis sebelumnya.
- Ukuran APK: 12.54 MB.
- SHA-256: `1AC8D63049DA12D3093137549C3C20A213F83B77AF032AD16C8C68357E38F8E9`.

File release:
`release/daunpos-v2.1.2-release.apk`

Tidak ada transaksi transfer bank sungguhan yang dilakukan selama QA.

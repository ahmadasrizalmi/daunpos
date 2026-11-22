# DaunPOS — Arsitektur Jasa, Invoice, DP, dan Pelunasan

Tanggal: 20 November 2026  
Scope keputusan: Full service management, DP fleksibel, tanpa booking.

## 1. Keputusan produk

Kategori Jasa & Layanan tidak memakai alur struk kasir sebagai dokumen utama. Jasa menggunakan order dan invoice pelanggan. Struk kasir tetap menjadi alur F&B/Retail.

- Full: data pelanggan, invoice, DP/cicilan/pelunasan, status pengerjaan, riwayat pembayaran.
- DP fleksibel: pemilik memasukkan nominal DP sendiri, termasuk 0 (tanpa DP) sampai total invoice.
- Booking tidak termasuk: order baru berstatus Menunggu; tanggal/jam slot tidak dikumpulkan.
- Estimasi durasi per layanan tetap informasi katalog, bukan booking atau jadwal kerja.

## 2. Alur operasional

1. Pemilik memilih satu atau lebih layanan di Kasir.
2. Kasir mengisi nama pelanggan, nomor telepon opsional, dan catatan invoice.
3. Sistem menghitung subtotal, diskon, pajak, dan total.
4. Kasir menentukan DP: nominal bebas, 0, sebagian, atau 100% (langsung lunas).
5. Jika DP > 0, kasir memilih metode pembayaran. Tunai memerlukan uang diterima; QRIS/transfer memerlukan verifikasi manual oleh pemilik melalui PIN setelah memeriksa dana masuk pada aplikasi bank/merchant.
6. Sistem menerbitkan invoice dan mencatat pembayaran awal dalam satu transaksi database.
7. Status kerja dikelola terpisah: Menunggu → Dikerjakan → Selesai. Menunggu/Dikerjakan dapat dibatalkan.
8. Pembayaran tambahan dicatat sebagai Cicilan atau Pelunasan sesuai saldo berjalan.
9. Invoice menampilkan total, akumulasi pembayaran, saldo, status kerja, dan ledger pembayaran.

## 3. Perbedaan dokumen

| Invoice jasa | Bukti pembayaran |
|---|---|
| Dokumen tagihan untuk satu order | Bukti satu penerimaan dana |
| Memiliki nomor invoice dan data pelanggan | Mengacu ke nomor invoice |
| Memuat rincian layanan dan total tagihan | Memuat tanggal, nominal, dan metode pembayaran |
| Menampilkan DP, total dibayar, dan saldo | Menampilkan pembayaran yang baru diterima |
| Dapat tetap belum lunas | Tidak menyatakan invoice lunas kecuali saldo memang 0 |

Invoice PDF dibuat dari snapshot order dan ledger pembayaran. Bukti pembayaran PDF dibuat per entri penerimaan dana dan mengacu pada nomor invoice. Keduanya tidak menggunakan thermal receipt 58/80 mm.

## 4. Model data lokal

Database Room dinaikkan dari versi 5 ke 6 melalui migrasi aditif; transaksi F&B/Retail lama tidak dihapus.

### service_orders
- id: nomor invoice unik
- createdAt
- customerName
- customerPhone
- itemsJson: snapshot layanan, satuan, deskripsi, durasi, harga, jumlah, dan catatan per item
- subtotal, discount, tax, total
- note
- workStatus

### service_payments
- id: UUID pembayaran
- invoiceId: foreign key ke service_orders
- paidAt
- amount
- paymentMethod
- paymentKind: DP / INSTALLMENT / SETTLEMENT
- cashReceived dan changeAmount untuk pembayaran tunai
- note

Pembayaran adalah ledger append-only dari UI; pembayaran lama tidak ditimpa ketika ada cicilan baru. Sisa tagihan dihitung dari total invoice dikurangi seluruh pembayaran.

## 5. Aturan bisnis

- DP awal: 0 <= DP <= total invoice.
- Pembayaran berikutnya: 0 < nominal <= saldo berjalan.
- Tidak boleh ada pembayaran yang membuat total terbayar melebihi invoice.
- DP pertama yang parsial berjenis DP.
- Pembayaran parsial setelah DP berjenis Cicilan.
- Pembayaran yang mencapai saldo 0 berjenis Pelunasan.
- Pembayaran tunai menyimpan uang diterima dan kembalian.
- QRIS/transfer tidak boleh dicatat tanpa verifikasi manual PIN pemilik.
- Transfer membutuhkan rekening usaha terkonfigurasi; QRIS membutuhkan QRIS usaha terkonfigurasi.
- Order dibatalkan tidak menerima pembayaran baru. Ledger historis tetap disimpan; refund belum diotomatisasi.
- Status pengerjaan dan status pembayaran adalah dua status yang berbeda. Order selesai dapat saja masih memiliki saldo, dan invoice lunas tidak otomatis berarti pekerjaan selesai.

## 6. Navigasi

Untuk kategori SERVICE, bottom navigation menjadi:
1. Kasir
2. Invoice
3. Layanan
4. Laporan
5. Pengaturan

Untuk F&B/Retail, navigasi tetap empat tab yang sudah ada. Layar Payment mengalihkan kategori SERVICE ke form penerbitan invoice, bukan PaymentScreen struk POS.

## 7. Implementasi source

- `data/ServiceInvoice.kt`: model, status, dan policy.
- `data/local/ServiceEntities.kt`: entity invoice dan payment.
- `data/local/ServiceDaos.kt`: DAO dan relasi invoice-payment.
- `data/ServiceInvoiceMappers.kt`: snapshot JSON dan mapping Room.
- `data/ServiceInvoicePdf.kt`: pembuat invoice PDF.
- `ui/screens/ServicePaymentScreen.kt`: pembuatan invoice dan DP awal.
- `ui/screens/ServiceManagementScreens.kt`: daftar invoice, detail, pembayaran lanjutan, status kerja, PDF.
- `MainScreen.kt`, `DaunPOSApp.kt`, `AppRoutes.kt`: navigasi kategori jasa.
- `ReportsScreen.kt`: KPI invoice, nilai tagihan, pembayaran masuk, dan saldo invoice.
- `ServiceInvoicePolicyTest.kt`: unit test DP, cicilan, saldo, dan transisi status.

## 8. Batasan yang masih harus diuji

- Uji migrasi Room v5→v6 pada perangkat yang memiliki data lama.
- Uji invoice tanpa DP, DP parsial, DP penuh, cicilan, dan pelunasan.
- Uji pembayaran QRIS/transfer dengan rekening/QRIS nyata; jangan memakai screenshot pelanggan sebagai bukti.
- Uji status kerja dan pembatalan.
- Uji PDF invoice panjang dan share/save pada Android fisik.
- Uji font scale, keyboard, insets, portrait/landscape, dan split-screen.
- Refund DP, pengembalian dana, pajak per jenis jasa, dan invoice revisi/credit note belum masuk scope.
- Laporan jasa saat ini menampilkan invoice terbit, nilai invoice, pembayaran yang masuk dalam periode, dan saldo invoice dari invoice yang diterbitkan pada periode terpilih. Laporan arus kas multi-periode dan export register invoice perlu pengembangan lanjutan.

## 9. Acceptance checklist

- Invoice dibuat tanpa membuat transaksi struk POS.
- DP 0, parsial, dan penuh tersimpan benar.
- Pembayaran lanjutan selalu terhubung ke invoice asal.
- Saldo tidak pernah negatif.
- Status kerja tidak otomatis mengikuti status pembayaran.
- Invoice PDF berbeda secara visual dari struk thermal.
- Navigasi SERVICE memiliki tab Invoice; F&B/Retail tidak berubah.
- Data transaksi F&B/Retail lama tetap dapat dibaca setelah migrasi.

## 10. Validasi build implementasi

Validasi source pada 20 November 2026:
- `testDebugUnitTest`: 63 test lulus, 0 gagal, 0 dilewati.
- `assembleDebug`: berhasil.
- `lintDebug`: 0 error, 41 warning, 3 informational.
- `git diff --check`: lulus.
- Debug artifact: `app/build/outputs/apk/debug/app-debug.apk`, versionName 2.2.0, versionCode 10.
- Signed release APK belum dibuat karena konfigurasi release signing belum tersedia.
- Instalasi pada HP fisik belum terkonfirmasi: percobaan ADB pertama ditolak Android dengan `INSTALL_FAILED_USER_RESTRICTED`; sesudah itu HP tidak lagi muncul di `adb devices` dan proses scrcpy tidak berjalan. Tidak ada data aplikasi yang dihapus.

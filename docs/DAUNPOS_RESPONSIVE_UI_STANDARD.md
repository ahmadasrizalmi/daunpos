# DaunPOS — Responsive UI & Production Readiness Standard

Tanggal: 20 November 2026

## Tujuan

DaunPOS harus mengikuti ruang aplikasi yang benar-benar tersedia, bukan mengunci desain pada satu model ponsel atau menganggap semua perangkat besar sebagai tablet. Layout wajib tetap dapat digunakan pada HP, tablet, foldable, split-screen, dan perubahan ukuran jendela.

## Breakpoint lebar jendela

Mengikuti pendekatan Material adaptive window size classes:

| Kelas | Lebar jendela | Pola UI |
|---|---:|---|
| Compact | < 600 dp | Satu kolom, bottom navigation, konten vertikal |
| Medium | 600–839 dp | Layout adaptif; dua panel bila konten memungkinkan |
| Expanded | >= 840 dp | Navigasi lebar dan multi-pane |

Implementasi: `ui/theme/Adaptive.kt` membaca `Configuration.screenWidthDp`, bukan hanya `smallestScreenWidthDp`, agar split-screen dan freeform window mengikuti ukuran aktual.

## Prinsip layout wajib

1. Semua halaman panjang menggunakan `LazyColumn` atau `verticalScroll` pada area konten, bukan membuat seluruh layar tidak dapat digulir.
2. CTA utama tidak boleh berada di luar jangkauan karena tertutup navigation bar atau keyboard.
3. Form yang menerima input harus menggunakan `imePadding()` atau pola insets setara.
4. Dialog dengan konten panjang harus memiliki area scroll.
5. Tidak boleh memakai lebar/tinggi fisik tetap untuk komponen utama; gunakan `fillMaxWidth`, `weight`, batas maksimum, dan breakpoint.
6. Target sentuh minimum 48 × 48 dp untuk aksi utama dan ikon interaktif.
7. Teks harus dapat membesar mengikuti font scale tanpa clipping atau overlap.
8. Data panjang memakai ellipsis atau wrap yang disengaja; bukan memaksa komponen keluar viewport.
9. Status bar dan navigation bar ditangani melalui WindowInsets, bukan padding angka yang diasumsikan sama pada semua perangkat.
10. Tampilan tablet hanya aktif saat lebar jendela aktual >= 600 dp.

## Pola khusus DaunPOS

- HP: satu kolom, konten dapat scroll, bottom navigation maksimal lima tujuan.
- Tablet: top navigation; daftar dan detail dapat memakai dua panel.
- Service: alur invoice, pembayaran, dan status kerja terpisah dari struk kasir F&B/Retail.
- Invoice: halaman dokumen dengan metadata pelanggan, rincian jasa, nilai tagihan, riwayat pembayaran, DP, dan saldo.
- Bukti pembayaran: catatan untuk satu penerimaan dana; bukan invoice.
- Booking: tidak termasuk scope saat ini. Order jasa dimulai pada status Menunggu dan status kerja diubah manual.

## Matriks pengujian minimum

| Device/window | Ukuran | Wajib diverifikasi |
|---|---|---|
| Android compact phone | 360 × 800 dp | onboarding, POS, payment, invoice, dialog, keyboard |
| Android phone aktual | 393 × 873 dp (Xiaomi 22111317PG) | semua tab, scroll, status/nav bar, portrait |
| Large phone | 430 × 932 dp | kartu, form, bottom navigation |
| Tablet portrait | 800 × 1280 dp | navigasi, dua kolom, invoice PDF preview |
| Tablet landscape | 1280 × 800 dp | split pane, tombol, tabel |
| Split-screen | lebar < 600 dp | fallback ke compact layout |
| Font scale | 1.3× dan 1.5× | label, tombol, form, invoice |

## Kriteria penerimaan

- Tidak ada horizontal overflow atau elemen yang terpotong.
- Tombol simpan/lanjut/terbitkan selalu dapat dijangkau.
- Keyboard tidak menutup field aktif atau CTA tanpa mekanisme scroll.
- Dialog panjang tetap dapat digulir.
- Rotasi dan perubahan lebar jendela tidak menghilangkan state input.
- Invoice dan bukti pembayaran menampilkan angka yang sama dengan ledger pembayaran.
- Pengujian pada emulator bukan pengganti pengujian pada perangkat fisik.

## Batas status

Dokumen ini adalah standar dan matriks QA. Layar hanya dinyatakan lulus setelah screenshot dan interaksi aktual diuji pada perangkat/ukuran yang disebutkan. Build berhasil saja tidak berarti seluruh matriks UI lulus.

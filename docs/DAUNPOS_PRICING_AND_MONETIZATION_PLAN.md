# DaunPOS — Pricing & Monetization Plan

**Versi:** 1.0  
**Tanggal:** 23 November 2026  
**Status:** Product decision approved; implementation pending  
**Pemilik dokumen:** Product / DaunPOS

---

## 1. Tujuan dokumen

Dokumen ini menjadi acuan produk, desain UI, entitlement, implementasi Google Play Billing, AdMob, dan QA untuk monetisasi DaunPOS.

DaunPOS diposisikan sebagai aplikasi POS Android yang ringan, sederhana, offline-first, dan terjangkau untuk pemilik usaha yang mengelola bisnisnya sendiri. Monetisasi harus mendukung keberlanjutan produk tanpa mengganggu kegiatan kasir atau mengorbankan akses pengguna terhadap data mereka.

Prinsip utama:
- Operasional kasir dasar tetap dapat digunakan tanpa subscription.
- Pengguna tidak diwajibkan membuat akun DaunPOS atau selalu terhubung ke internet untuk bertransaksi.
- Data transaksi dan database bisnis tetap tersimpan lokal pada perangkat.
- Tidak ada penghapusan data ketika paket atau subscription berakhir.
- Perbaikan bug, keamanan, dan kompatibilitas tetap menjadi tanggung jawab pemeliharaan produk.
- QRIS statis dan alur pembayaran yang sudah berjalan tidak boleh diubah oleh implementasi monetisasi.
- Produk ditujukan untuk pemilik/pengelola personal; tidak ada penambahan RBAC sebagai bagian dari monetisasi ini.

## 2. Urutan paket dan strategi tampilan harga

Urutan paket yang disetujui:
1. **Free**
2. **DaunPOS Plus**
3. **DaunPOS Pro**
4. **DaunPOS Lifetime**

Urutan ini digunakan pada halaman pricing aplikasi, materi pemasaran, dan dokumen penawaran.

Lifetime ditempatkan terakhir karena biaya awalnya lebih tinggi dibandingkan harga subscription bulanan. Pengguna sebaiknya terlebih dahulu melihat opsi gratis dan opsi berlangganan yang lebih terjangkau.

### Rekomendasi penyajian UI

Tampilkan tiga paket utama terlebih dahulu: Free, Plus, dan Pro. Setelah ketiganya, tampilkan bagian terpisah untuk Lifetime dengan judul:

**Tidak suka berlangganan? Bayar sekali, gunakan selamanya.**

Lifetime tetap terlihat dan mudah ditemukan, tetapi tidak menjadi harga pertama yang dilihat pengguna baru. Jelaskan secara terbuka bahwa Lifetime adalah lisensi sekali bayar untuk cakupan fitur pada saat pembelian, bukan subscription yang mencakup semua fitur baru di masa mendatang.

## 3. Daftar harga yang disetujui

| Paket / Add-on | Bulanan | Tahunan / Sekali bayar |
|---|---:|---:|
| Free | Rp0 | Gratis |
| DaunPOS Plus | Rp9.900 | Rp99.000/tahun |
| DaunPOS Pro | Rp19.900 | Rp199.000/tahun |
| DaunPOS Lifetime | — | Rp99.000 sekali bayar |
| Remove Branding (Plus) | Rp3.900 | Rp39.000/tahun |
| Additional Business Slot (Pro) | Rp4.900 per slot | Rp49.000 per slot/tahun |

Harga di atas merupakan keputusan pricing awal yang akan digunakan untuk rancangan produk. Harga final yang ditagihkan melalui Google Play harus mengikuti harga lokal yang dikonfigurasi di Play Console dan harga produk yang dikembalikan oleh Google Play Billing.

Harga tahunan setara dengan pembayaran sepuluh bulan, sehingga pengguna memperoleh penghematan dua bulan dibandingkan pembayaran bulanan selama dua belas bulan.

## 4. Detail paket

### 4.1 DaunPOS Free — Rp0

Target: pengguna yang ingin mulai menggunakan POS tanpa biaya.

Hak akses:
- Maksimal 1 workspace bisnis.
- Fitur inti kasir dan transaksi.
- Manajemen produk dan layanan sesuai kategori bisnis.
- Pencatatan tunai, transfer, dan QRIS statis sesuai implementasi yang tersedia.
- Notification Listener sesuai izin Android dan persetujuan pengguna.
- Cetak struk thermal.
- Invoice dan ekspor PDF yang tersedia pada fitur inti.
- Riwayat transaksi dan laporan dasar.
- Penyimpanan lokal dan operasional offline.
- AdMob aktif.
- Branding DaunPOS wajib tampil satu baris di footer struk dan invoice.

Pemeliharaan:
- Mendapat perbaikan bug, perbaikan crash, security fixes, dan compatibility updates.
- Tidak otomatis mendapatkan fitur premium baru yang menjadi bagian dari Plus atau Pro.

Tidak ada batas transaksi buatan yang menghalangi kegiatan kasir. Kapasitas penggunaan tetap mengikuti kemampuan penyimpanan perangkat dan batas teknis yang wajar.

### 4.2 DaunPOS Plus — Rp9.900/bulan atau Rp99.000/tahun

Target: pemilik satu bisnis yang ingin menggunakan fitur yang terus berkembang tanpa iklan.

Hak akses:
- Maksimal 1 workspace bisnis.
- Seluruh fitur operasional yang tersedia untuk Plus.
- Update fitur baru selama subscription aktif.
- Bug fixes, security fixes, dan compatibility updates.
- Tanpa AdMob.
- Branding DaunPOS tampil di footer secara default.
- Dapat membeli Add-on Remove Branding.

Plus tidak mencakup multi-business workspace. Pengguna yang membutuhkan tiga atau lebih workspace diarahkan ke Pro.

### 4.3 DaunPOS Pro — Rp19.900/bulan atau Rp199.000/tahun

Target: satu pemilik yang mengelola beberapa bisnis terpisah.

Hak akses:
- Maksimal 3 workspace bisnis termasuk dalam paket.
- Seluruh fitur DaunPOS Plus.
- Database dan data operasional terpisah per workspace.
- Profil, kategori, katalog, stok, transaksi, invoice, QRIS, rekening, konfigurasi struk, dan laporan terpisah per bisnis.
- Update fitur baru selama subscription aktif.
- Tanpa AdMob.
- Remove Branding termasuk tanpa biaya tambahan.
- Dapat membeli Additional Business Slot untuk workspace keempat dan seterusnya.

Pro bukan sistem multi-outlet atau RBAC. Setiap workspace mewakili bisnis yang dikelola oleh pemilik yang sama.

### 4.4 DaunPOS Lifetime — Rp99.000 sekali bayar

Target: pengguna yang tidak ingin membayar subscription berulang.

Hak akses:
- Lisensi sekali bayar untuk 1 workspace bisnis.
- Fitur yang termasuk dalam cakupan lisensi pada tanggal pembelian.
- Tanpa AdMob.
- Operasional offline.
- Bug fixes, security fixes, compatibility updates, dan pemeliharaan fitur yang sudah termasuk dalam lisensi.
- Branding DaunPOS wajib tampil satu baris di footer struk dan invoice.

Batasan:
- Tidak termasuk fitur baru yang dirilis setelah tanggal pembelian.
- Tidak termasuk Remove Branding.
- Tidak termasuk multi-business workspace.
- Fitur baru di luar cakupan lisensi dapat ditawarkan sebagai pembelian terpisah atau melalui upgrade paket, apabila skema produk untuk fitur tersebut sudah ditetapkan.

Perbedaan Lifetime dan subscription harus dijelaskan sebelum pembelian. Lifetime bukan subscription dan tidak boleh dipasarkan seolah-olah mencakup semua fitur baru selamanya.

## 5. Kebijakan branding struk dan invoice

Semua branding DaunPOS yang tampil pada output pelanggan harus berada di footer saja. Tidak boleh ada branding besar di header, branding terpisah di sisi kiri/kanan, atau elemen branding yang bersaing dengan identitas merchant.

Format standar:

**TERIMA KASIH SUDAH BERBELANJA**

Powered by DaunPOS

Ketentuan:
- Maksimal satu baris branding.
- Ukuran kecil dan tidak mengganggu informasi transaksi.
- Posisi paling bawah setelah informasi transaksi dan pesan terima kasih.
- Berlaku konsisten untuk struk thermal dan invoice/dokumen PDF.
- Remove Branding menghilangkan identitas DaunPOS, bukan identitas bisnis merchant.
- Dokumen historis yang sudah diterbitkan tidak perlu diubah ketika entitlement berubah; kebijakan berlaku untuk dokumen yang dibuat setelah perubahan entitlement.

| Paket | Branding |
|---|---|
| Free | Footer wajib |
| Lifetime | Footer wajib |
| Plus | Footer wajib secara default |
| Plus + Remove Branding | Dihilangkan |
| Pro | Dihilangkan; sudah termasuk |

## 6. Add-on

### 6.1 Remove Branding

Harga:
- Rp3.900/bulan.
- Rp39.000/tahun.

Ketersediaan:
- Hanya untuk DaunPOS Plus.
- Sudah termasuk pada DaunPOS Pro.
- Tidak tersedia untuk Free dan Lifetime.

Manfaat:
- Menghapus tulisan Powered by DaunPOS dari struk thermal.
- Menghapus branding DaunPOS dari invoice dan dokumen PDF yang didukung.
- Tidak mengubah nama, logo, alamat, atau identitas merchant.

Ketika add-on berakhir atau dicabut, branding kembali tampil pada dokumen baru. Dokumen historis tidak dimodifikasi.

### 6.2 Additional Business Slot

Harga:
- Rp4.900 per slot/bulan.
- Rp49.000 per slot/tahun.

Ketersediaan:
- Hanya untuk DaunPOS Pro.
- Tiga workspace pertama sudah termasuk.
- Setiap slot tambahan memberikan hak untuk satu workspace tambahan.
- Slot harus aktif agar workspace tambahan dapat digunakan untuk transaksi baru.

Ketika slot berakhir, workspace terkait tidak dihapus. Workspace yang melebihi kuota menjadi read-only sampai pengguna memperpanjang slot atau menyesuaikan jumlah workspace aktif.

## 7. Entitlement matrix

| Hak akses | Free | Plus | Pro | Lifetime |
|---|---|---|---|---|
| Workspace termasuk | 1 | 1 | 3 | 1 |
| Operasional POS inti | Ya | Ya | Ya | Ya |
| Produk dan layanan | Ya | Ya | Ya | Ya |
| QRIS statis existing | Ya | Ya | Ya | Ya |
| Notification Listener | Ya | Ya | Ya | Ya |
| Cetak thermal | Ya | Ya | Ya | Ya |
| Invoice PDF | Ya | Ya | Ya | Ya |
| Laporan dasar | Ya | Ya | Ya | Ya |
| Offline | Ya | Ya | Ya | Ya |
| AdMob | Ya | Tidak | Tidak | Tidak |
| Branding footer | Wajib | Default wajib | Tidak | Wajib |
| Update fitur baru | Tidak | Ya, selama aktif | Ya, selama aktif | Tidak |
| Bug/security/compatibility fixes | Ya | Ya | Ya | Ya |
| Remove Branding | Tidak | Add-on | Termasuk | Tidak |
| Extra workspace | Tidak | Tidak | Add-on | Tidak |

Entitlement menjadi sumber kebenaran tunggal untuk seluruh aplikasi. UI tidak boleh menentukan akses hanya berdasarkan nama paket atau flag lokal yang tersebar.

## 8. Aturan downgrade, expiration, dan pemulihan data

### 8.1 Subscription berakhir

Ketika Plus atau Pro berakhir:
- Data dan database bisnis tidak dihapus.
- Pengguna tidak kehilangan akses untuk melihat riwayat transaksi.
- Workspace yang melebihi kuota paket dasar menjadi read-only.
- Pengguna tetap dapat mengekspor data.
- Pengguna memilih satu workspace yang tetap aktif pada paket dasar.
- Tidak boleh ada transaksi baru pada workspace yang berstatus read-only.
- Jika pengguna memiliki lisensi Lifetime yang valid, entitlement dasar setelah subscription berakhir mengikuti Lifetime.

### 8.2 Pro turun ke Plus

- Pengguna memilih satu workspace untuk tetap aktif.
- Workspace lain menjadi read-only.
- Data seluruh workspace tetap disimpan.
- Jika Additional Business Slot masih aktif, slot hanya berlaku selama paket Pro memenuhi persyaratan produk.

### 8.3 Remove Branding berakhir

- Branding kembali tampil pada struk dan invoice baru.
- Transaksi tidak berubah.
- Dokumen historis tidak diubah.

### 8.4 Additional Business Slot berakhir

- Workspace tambahan menjadi read-only.
- Data tidak dihapus.
- Pengguna dapat memperpanjang slot atau memilih workspace yang masuk kuota.

### 8.5 Status pembayaran subscription
Aplikasi harus membedakan active, grace period, canceled-but-not-expired, account hold, expired, refunded, dan revoked sesuai status resmi Google Play. Jangan menyamakan pembatalan dengan expiration sebelum tanggal akhir masa berbayar.

## 9. Strategi AdMob

### 9.1 Prinsip

Free harus menghasilkan pendapatan dari impresi pada halaman yang sering digunakan. Iklan tidak boleh hanya ditempatkan pada halaman yang jarang dibuka, tetapi juga tidak boleh mengganggu pembayaran atau fungsi inti kasir.

Jenis iklan:
1. Banner Ads sebagai sumber impresi berulang.
2. Native Ads sebagai format pendukung pada slot konten yang jelas.
3. Rewarded Video Ads untuk manfaat tambahan yang dipilih secara sukarela.

Tidak menggunakan interstitial paksa pada alur operasional POS.

### 9.2 Penempatan banner

| Halaman | Penempatan | Aturan |
|---|---|---|
| Dashboard | Banner adaptive pada slot konten | Tampil pada pengguna Free |
| Kasir/katalog | Banner pada area atas katalog | Terpisah dari produk, keranjang, dan tombol bayar |
| Produk | Banner di atas daftar produk | Tidak menyatu dengan item produk |
| Layanan/Jasa | Banner di atas daftar layanan | Tidak menyatu dengan item layanan |
| Riwayat transaksi | Banner di area atas daftar | Tidak menyerupai transaksi |
| Laporan | Banner pada area konten | Tidak menutupi grafik atau kontrol |
| Stok barang | Banner di atas daftar stok | Tidak menyerupai item stok |
| Pengaturan | Banner pada slot konten | Tidak dekat tombol izin atau tindakan penting |

Banner menggunakan slot layout yang stabil agar konten tidak bergeser saat iklan selesai dimuat. Jarak dari tombol dan kontrol interaktif harus cukup untuk mencegah accidental clicks.

### 9.3 Native Ads

Penempatan utama:
- Dashboard, pada slot konten informatif yang terpisah dari statistik dan aktivitas transaksi.

Ketentuan:
- Selalu diberi penanda Iklan atau Sponsored.
- Tampilan harus dapat dibedakan dari konten aplikasi.
- Tidak disisipkan sebagai item transaksi, produk, stok, atau layanan.
- Tidak menyerupai tombol navigasi atau kontrol POS.

### 9.4 Rewarded Video Ads

Rewarded video bersifat opt-in. Pengguna harus memahami manfaat yang diterima sebelum menonton.

Lokasi dan contoh reward:
- Laporan: membuka satu analisis tambahan.
- Analisis produk: membuka insight tambahan satu kali.
- Dashboard: membuka ringkasan performa tambahan.
- Laporan periodik: mengakses laporan tambahan yang tidak termasuk fitur inti.

Rewarded ads tidak boleh:
- Menjadi syarat untuk menyelesaikan transaksi.
- Mengunci fungsi kasir, pembayaran, cetak, atau invoice inti.
- Memberikan Remove Branding permanen.
- Memberikan Lifetime atau workspace permanen.
- Diputar tanpa tindakan sadar dari pengguna.

Jika iklan tidak tersedia atau gagal dimuat, pengguna tidak kehilangan fungsi dasar dan tidak boleh dihukum.

### 9.5 Area tanpa iklan

Tidak menampilkan iklan pada:
- Checkout.
- Pembayaran QRIS.
- Konfirmasi pembayaran.
- Proses pencocokan notifikasi pembayaran.
- Cetak struk.
- Proses berbagi atau ekspor invoice PDF.
- Dialog konfirmasi tindakan penting.

Semua format AdMob dinonaktifkan untuk Lifetime, Plus, dan Pro.

## 10. Arsitektur entitlement dan billing

Gunakan pendekatan entitlement-based architecture. Semua fitur memeriksa hasil entitlement dari satu sumber terpusat.

Komponen yang direncanakan:
- BillingManager: koneksi dan lifecycle Google Play Billing.
- BillingRepository: pembelian, query produk, restore, dan acknowledgement.
- PurchaseVerifier: validasi token pembelian.
- EntitlementRepository: penyimpanan status entitlement.
- EntitlementResolver: menghitung hak akses efektif.
- WorkspaceQuotaManager: mengatur kuota workspace.
- ReceiptBrandingManager: menentukan branding pada output.
- AdManager: menentukan apakah AdMob boleh ditampilkan.
- SubscriptionSyncWorker: sinkronisasi status lisensi.

Entitlement berada pada tingkat pemilik aplikasi, bukan di database masing-masing bisnis. Database operasional tetap terpisah per workspace.

Prioritas entitlement yang direkomendasikan:
1. Pro aktif.
2. Plus aktif.
3. Lifetime valid.
4. Free sebagai fallback.

Jika pengguna memiliki Lifetime dan kemudian berlangganan Plus atau Pro, subscription aktif memberikan hak yang lebih tinggi. Setelah subscription berakhir, hak Lifetime tetap menjadi fallback untuk satu workspace.

### 10.1 Produk Google Play

Katalog produk konseptual:
- DaunPOS Lifetime: one-time non-consumable.
- DaunPOS Plus: subscription bulanan dan tahunan.
- DaunPOS Pro: subscription bulanan dan tahunan.
- Remove Branding: subscription add-on untuk Plus.
- Additional Business Slot: subscription add-on untuk Pro.

Product ID, base plan ID, offer ID, dan konfigurasi add-on final ditetapkan ketika produk dibuat di Play Console. Pastikan implementasi mengikuti dukungan versi Google Play Billing yang digunakan, termasuk aturan periode billing dan kombinasi subscription add-on.

Harga aplikasi harus berasal dari ProductDetails Google Play. Jangan hardcode harga penagihan sebagai sumber kebenaran.

### 10.2 Verifikasi pembelian
Rekomendasi production:
- Verifikasi purchase token melalui backend kecil menggunakan Google Play Developer API.
- Gunakan Real-time Developer Notifications untuk perubahan status subscription.
- Lakukan acknowledgement sesuai ketentuan Google Play.
- Sediakan restore purchase.
- Jangan mempercayai flag SharedPreferences lokal sebagai bukti pembelian.
- Backend hanya menyimpan informasi lisensi yang diperlukan; tidak menerima database transaksi merchant.

## 11. Offline-first dan cache entitlement

Operasional POS harus tetap berjalan tanpa internet.

Ketentuan:
- Transaksi, katalog, dan laporan tetap menggunakan database lokal.
- Tidak perlu login akun DaunPOS.
- Internet diperlukan untuk pembelian, restore, dan sinkronisasi status lisensi.
- Status lisensi yang sudah diverifikasi disimpan secara lokal dengan perlindungan integritas.
- Kebijakan toleransi offline yang diusulkan adalah 7 hari setelah masa berlaku berakhir ketika status belum dapat diverifikasi.
- Setelah toleransi berakhir, entitlement kembali ke paket dasar yang valid.
- Kegagalan koneksi tidak boleh menghapus data atau menghentikan fungsi POS inti.

Tujuh hari merupakan kebijakan produk yang perlu divalidasi melalui QA dan pertimbangan keamanan, bukan grace period resmi Google Play.

## 12. Pengukuran monetisasi

Metrik yang perlu dipantau:
- DAU dan MAU.
- Banner impressions.
- Native impressions.
- Rewarded requests, impressions, dan completions.
- Fill rate.
- eCPM.
- Ad revenue.
- ARPDAU.
- Free-to-paid conversion.
- Lifetime purchase conversion.
- Plus/Pro renewal rate.
- Add-on attach rate.
- Subscription churn.
- Refund dan revoked purchase rate.

Pendapatan iklan dihitung secara aktual dari laporan AdMob. Simulasi impresi dan eCPM tidak boleh dianggap sebagai proyeksi pendapatan pasti.

## 13. Tahapan implementasi

### Fase 1 — Entitlement foundation
- Model paket dan add-on.
- Entitlement resolver.
- Feature gates.
- Workspace quota.
- Branding rules.
- Unit tests untuk kombinasi entitlement.

### Fase 2 — Google Play Billing
- BillingClient.
- Lifetime one-time purchase.
- Plus dan Pro subscriptions.
- Bulanan dan tahunan.
- Purchase acknowledgement.
- Restore purchase.
- Upgrade/downgrade.

### Fase 3 — Add-ons
- Remove Branding untuk Plus.
- Additional Business Slot untuk Pro.
- Validasi kombinasi paket dan add-on.
- Renewal dan expiration add-on.

### Fase 4 — Purchase verification
- Backend verifikasi token.
- Google Play Developer API.
- RTDN.
- Cache entitlement offline.
- Refund dan revoke handling.

### Fase 5 — Monetization UI dan AdMob
- Halaman pricing dengan urutan Free, Plus, Pro, Lifetime.
- Lifetime pada bagian alternatif sekali bayar.
- Pengelolaan paket dan add-on.
- Banner, native, dan rewarded ads.
- Ad-free enforcement untuk paket berbayar.

### Fase 6 — QA dan release
- Pembelian dan restore.
- Renewal, cancellation, expiration.
- Grace period, account hold, refund, dan revoke.
- Downgrade tanpa kehilangan data.
- Workspace quota.
- Branding thermal dan PDF.
- Semua placement AdMob.
- Accidental-click review.
- Uji offline dan restart aplikasi.

## 14. Acceptance criteria

Implementasi monetisasi dianggap siap diuji production apabila:

- Urutan pricing tampil Free, Plus, Pro, Lifetime.
- Lifetime dijelaskan sebagai alternatif sekali bayar, bukan subscription.
- Free memiliki satu workspace, core POS, AdMob, dan branding footer.
- Plus memiliki satu workspace, tanpa iklan, feature updates selama aktif, dan opsi Remove Branding.
- Pro memiliki tiga workspace, tanpa iklan, tanpa branding, dan feature updates selama aktif.
- Lifetime memiliki satu workspace, tanpa iklan, bug/security/compatibility fixes, dan branding footer.
- Add-on hanya aktif untuk paket yang memenuhi syarat.
- Semua output struk/invoice mematuhi entitlement branding.
- Iklan tidak muncul pada checkout, QRIS, konfirmasi pembayaran, cetak, atau berbagi PDF.
- Rewarded ads bersifat sukarela dan tidak mengunci fungsi inti.
- Subscription berakhir tidak menghapus data.
- Operasional POS inti tetap berjalan offline.
- Status pembelian diverifikasi dan dapat dipulihkan.
- Seluruh kombinasi entitlement memiliki unit test dan skenario QA.
## 15. Keputusan yang tidak boleh berubah tanpa persetujuan produk

- QRIS statis dan alur QRIS existing tidak diubah oleh monetisasi.
- Tidak ada payment gateway untuk pembayaran merchant sebagai bagian dari rencana ini.
- Tidak ada RBAC.
- Tidak ada kewajiban login akun DaunPOS.
- Tidak ada penghapusan data ketika lisensi berakhir.
- Lifetime tetap satu bisnis dan tetap menampilkan branding footer.
- Lifetime tetap memperoleh bug fixes, security fixes, dan compatibility updates.
- Lifetime tidak otomatis memperoleh fitur baru.
- Branding hanya tampil di footer.
- DaunPOS Free tetap memiliki fungsi POS inti.
- Tidak ada iklan yang menghalangi proses transaksi.
- Data transaksi tetap lokal dan offline-first.

---

**Dokumen ini adalah spesifikasi produk dan rancangan implementasi.** Pembuatan dokumen tidak berarti Google Play Billing, entitlement, backend lisensi, atau AdMob sudah diimplementasikan. Setiap fase harus diuji dan statusnya diperbarui sebelum fitur dinyatakan siap production.

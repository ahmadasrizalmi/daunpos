# DaunPOS — Product Experience QA Standard

**Status:** Active standard for S6 and every subsequent UI feature  
**Scope:** Offline-first Android POS, personal single-owner operation, multiple business workspaces

## 1. Tujuan

QA DaunPOS tidak hanya membuktikan bahwa fungsi berjalan. Setiap alur harus sekaligus mudah dipahami, efisien, konsisten, dan nyaman digunakan. Unit test, lint, dan build hanya membuktikan aspek teknis tertentu; ketiganya tidak menggantikan pemeriksaan visual dan usability pada perangkat.

Functional QA, UI/UX QA, dan Compatibility/Accessibility QA adalah tiga hasil penilaian terpisah. Sebuah fitur belum boleh dinyatakan selesai hanya karena pengujian fungsionalnya lulus.

## 2. Batas produk yang harus dihormati

- DaunPOS adalah aplikasi offline-first untuk penggunaan personal oleh satu pemilik/operator.
- Multi-business berarti satu pemilik dapat mengelola beberapa workspace bisnis; bukan berarti aplikasi harus menampilkan banyak akun, role, atau pergantian petugas.
- UI utama tidak memaksakan akun kasir, role staf, atau penugasan staf. Metadata historis terkait staf boleh tetap dibaca untuk menjaga kompatibilitas struk/transaksi lama.
- F&B dan Retail dapat menggunakan inventaris. Jasa tidak menampilkan jumlah stok barang atau label teknis bahwa stok tidak dilacak.
- Kategori item bukan daftar baku yang ditentukan aplikasi. Pengguna boleh membuat kategori sendiri saat dibutuhkan, atau membiarkannya kosong.
- Jangan menampilkan data contoh, kategori contoh, atau opsi operasional yang belum dipilih/dikonfigurasi pengguna pada build produksi.
- Fitur online tidak boleh menjadi syarat untuk menyimpan transaksi inti.

## 3. Tiga jalur QA

### 3.1 Functional QA

Periksa:
- Input, validasi, kalkulasi, pembulatan, diskon, pajak, dan total.
- Penyimpanan transaksi dan konsistensi setelah aplikasi ditutup/dibuka.
- Alur produk, layanan, cart, checkout, pembayaran, invoice, DP, cicilan, pelunasan, status pengerjaan, laporan, dan ekspor.
- Perilaku tanpa internet untuk fungsi inti.
- Error handling, pencegahan double-submit, dan pemulihan setelah kegagalan.

### 3.2 UI/UX QA

Periksa:
- **Relevansi:** hanya tampilkan kontrol dan informasi yang diperlukan untuk kategori bisnis dan tugas saat ini.
- **Kesederhanaan:** jangan menampilkan preset, kategori, role, atau pilihan bawaan yang tidak diperlukan. Gunakan progressive disclosure.
- **Hierarki:** judul, informasi utama, detail, dan aksi harus mudah dibedakan.
- **Spacing:** jarak antarlabel, field, card, dan tombol konsisten; tidak berhimpitan atau terlalu renggang.
- **Alignment:** teks, ikon, field, dan tombol sejajar; komponen dalam satu baris memiliki ukuran dan baseline yang masuk akal.
- **Kontrol:** target sentuh ideal minimal 48 dp; label tombol tidak terpotong, membungkus secara janggal, atau mendominasi card.
- **Form:** hanya field yang benar-benar diperlukan yang wajib; field opsional diberi label jelas; keyboard sesuai tipe input.
- **Dropdown/dialog:** tidak menutupi konteks penting tanpa alasan; daftar panjang dibatasi dan dapat discroll; menu mudah ditutup.
- **Ikon:** makna universal dan konsisten; ikon spesifik hanya untuk fungsi yang memang spesifik.
- **Konsistensi:** warna, typography, radius, elevasi, state aktif/nonaktif, dan komponen seragam lintas F&B, Retail, dan Jasa.
- **Feedback:** loading, berhasil, gagal, kosong, dan disabled state jelas tanpa pesan teknis yang tidak dibutuhkan.
- **Efisiensi:** alur tugas tidak menambah langkah atau keputusan yang tidak diperlukan.
- **Offline UX:** pengguna dapat membedakan fitur lokal yang siap digunakan dari fitur eksternal yang memerlukan konfigurasi/koneksi.

### 3.3 Compatibility & Accessibility QA

Uji pada:
- Lebar smartphone compact, regular, dan large (minimal 320, 360, 390, dan 430 dp bila tersedia).
- Tablet portrait dan landscape; split-screen bila didukung.
- Font scale default, 1.3×, dan 1.5×.
- Keyboard/IME terbuka dan tertutup, status bar, navigation bar, dan inset.
- Kontras teks, ukuran teks, label aksesibilitas, dan target sentuh.
- Tidak ada overflow, clipping, komponen tertutup, atau CTA yang tidak dapat dijangkau.

## 4. Aturan desain per kategori

| Area | Aturan UI/UX |
| --- | --- |
| F&B | Kategori menu berasal dari kategori yang dibuat pengguna; opsi meja/takeaway harus relevan dan tidak memenuhi layar. |
| Retail | Stok, SKU/barcode, dan harga modal hanya muncul pada alur barang yang memerlukannya. |
| Jasa | Tidak ada stok barang; tidak ada default staf/role; pelanggan dicatat pada invoice; kategori dan durasi bersifat opsional; satuan layanan dapat disesuaikan. |
| Pembayaran | Nominal DP ditentukan pengguna, bukan diasumsikan 30%; metode pembayaran ditampilkan hanya ketika ada pembayaran yang dicatat. |
| Foto item | Kontrol pilih foto ringkas, jelas, satu baris, dan tidak mendesak field lain. Foto lokal harus tetap dapat digunakan offline. |
| Struk | Preview digital harus mudah dibaca; output ESC/POS boleh mengikuti batasan kertas thermal, tetapi tampilan preview aplikasi tidak boleh menyerupai log/debug terminal tanpa kebutuhan. |

## 5. Severity dan release gate

| Level | Definisi | Keputusan |
| --- | --- | --- |
| P0 — Blocker | Data/transaksi salah, kehilangan data, crash, atau alur inti tidak dapat digunakan. | Wajib diperbaiki sebelum lanjut. |
| P1 — Major | Aksi utama terhalang, informasi menyesatkan, layout rusak, atau pengguna berisiko salah melakukan transaksi. | Wajib diperbaiki sebelum S6 lulus. |
| P2 — Moderate | Friksi usability, redundansi, spacing/alignment buruk, atau komponen terlalu dominan. | Perbaiki sebelum release; pengecualian harus dicatat dan disetujui. |
| P3 — Polish | Penyempurnaan visual minor tanpa dampak berarti pada tugas utama. | Masuk backlog terurut. |

S6 hanya lulus jika:
- Functional QA untuk seluruh alur prioritas lulus.
- Tidak ada P0/P1 yang terbuka.
- P2 pada alur utama sudah diperbaiki atau memiliki keputusan tertulis.
- Setiap layar prioritas memiliki screenshot dan hasil interaksi aktual.
- Matriks perangkat yang disepakati telah dijalankan.
- Unit test/lint/build tidak dipakai sebagai pengganti usability review.

## 6. Format pencatatan temuan

Setiap temuan harus memuat: ID, layar, kategori bisnis, perangkat/resolusi, langkah reproduksi, kondisi aktual, kondisi yang diharapkan, severity, akar masalah, keputusan desain, perubahan kode, screenshot sebelum/sesudah, dan hasil regression test.

## 7. Temuan UI/UX awal dari review pengguna — 23 November 2026

| ID | Temuan | Severity awal | Tindakan |
| --- | --- | --- | --- |
| UX-001 | Default penanda Staf: Umum dan label Petugas: Pemilik membingungkan pada mode personal. | P2 | Disederhanakan pada POS Jasa; metadata historis dipertahankan. |
| UX-002 | Menu tujuan Jasa menampilkan Layanan/Pelanggan/Online-Kurir yang tidak diperlukan pada alur invoice pelanggan. | P2 | Selector disembunyikan pada Jasa; konteks internal ditetapkan sebagai Layanan. |
| UX-003 | Kartu layanan menampilkan teks Stok tidak dilacak. | P2 | Informasi stok dihilangkan dari kartu Jasa. |
| UX-004 | Daftar kategori bawaan terlalu panjang dan tidak sesuai semua usaha. | P1 | Daftar bawaan dihapus; kategori menjadi opsional dan dibuat pengguna. |
| UX-005 | Chip filter tampil meski belum ada kategori buatan pengguna. | P2 | Filter disembunyikan sampai kategori tersedia. |
| UX-006 | Tombol galeri terlalu dominan dan label membungkus. | P2 | Label dipersingkat, satu baris, ikon/thumbnail diperkecil, tinggi kontrol distandarkan. |
| UX-007 | Dropdown kategori panjang menutupi area form. | P2 | Daftar hanya muncul jika ada kategori tersimpan dan tinggi maksimum dibatasi. |
| UX-008 | Field estimasi durasi terlalu panjang dan kontrol satuan tidak seimbang. | P2 | Label dipersingkat dan tinggi field/tombol disejajarkan. |
| UX-009 | Preset DP 0/30%/lunas terlalu mengarahkan dan 30% bukan aturan universal. | P2 | Default DP menjadi 0; pengguna memasukkan nominal kesepakatan sendiri. |
| UX-010 | Card penjelasan laporan jasa mengulang KPI dan terlalu panjang. | P2 | Diganti satu catatan singkat tentang basis tanggal invoice dan pembayaran. |
| UX-011 | Spacing/kerapatan cart, pembayaran, dan form perlu diperiksa pada beberapa ukuran layar. | P2 | Audit interaksi dan screenshot lanjutan. |
| UX-012 | Preview struk digital tampak seperti output terminal. | P2 | Audit terpisah untuk preview layar dan output printer thermal. |
| UX-013 | Daftar meja F&B dan tipe pelanggan Retail masih statis. | P2 | Evaluasi apakah perlu konfigurasi pengguna; jangan menambah opsi tanpa kebutuhan nyata. |
| UX-014 | Hierarki laporan jasa dan empty state perlu diuji dengan data kosong dan data nyata. | P2 | Audit visual dan interaksi lanjutan. |
| UX-015 | Empty catalog dan item tanpa foto memakai emoji/placeholder yang tidak konsisten. | P2 | Gunakan ikon Material netral untuk empty state dan placeholder item; foto unggahan tetap diprioritaskan. |
| UX-016 | Panel QRIS opsional pada setup workspace memakan ruang besar sebelum pengguna siap mengonfigurasi pembayaran. | P2 | Evaluasi progressive disclosure/collapse tanpa menghilangkan akses konfigurasi QRIS. |

## 8. Penerapan dalam workflow pengembangan

Setiap fitur baru/revisi harus memiliki acceptance criteria Functional QA dan UI/UX QA sebelum implementasi. Saat implementasi selesai, lakukan self-review pada smartphone, jalankan functional regression, lakukan visual/usability review, kemudian uji kompatibilitas. Temuan P0/P1 menghentikan promosi fitur ke status selesai. S6 adalah audit menyeluruh; standar ini tetap berlaku pada S7, S8, S9, S10, dan setiap penambahan fitur berikutnya.

## 9. QA gate diperketat berdasarkan review screenshot pengguna — 23 November 2026

Review screenshot pengguna harus diperlakukan sebagai evidence QA, bukan sekadar referensi desain. Functional QA, visual QA, dan usability QA wajib dilakukan pada build dan data yang sama. Screenshot dari build lama tidak boleh dianggap sebagai bukti bahwa perbaikan source terbaru sudah terlihat; setelah setiap perubahan, APK harus dipasang ulang dan layar yang sama diambil ulang.

### 9.1 Aturan operasional mode personal

- README menyatakan DaunPOS digunakan oleh satu akun pemilik/operator dengan beberapa workspace bisnis. UI operasional default tidak boleh memaksa pemilihan role, staf, petugas, atau assignment pegawai.
- Label seperti “Staf: Umum” dan menu tujuan “Layanan / Pelanggan / Online-Kurir” tidak boleh muncul pada alur Jasa bila tidak ada kebutuhan yang disetujui.
- Metadata staf/transaksi lama dan struktur database legacy tidak boleh dihapus secara destruktif. Perubahan difokuskan pada alur UI baru; migrasi/kompatibilitas data harus diuji terpisah.
- Sesi kas/shift atau nama petugas hanya ditampilkan bila pemilik mengaktifkan dan mengonfigurasi fitur tersebut secara eksplisit; bukan default yang memakan ruang.

### 9.2 Model kategori dan katalog

- Tidak ada daftar kategori jasa, retail, atau F&B yang dipaksakan sebagai preset awal pada workspace baru.
- Field kategori bersifat opsional. Pengguna dapat mengetik kategori sendiri; pilihan dropdown hanya berisi kategori yang sebelumnya benar-benar dibuat pada workspace aktif.
- Jika katalog kosong, tampilkan satu empty state yang menjelaskan cara mulai, bukan deretan contoh item/kategori.
- Periksa database pengujian dan onboarding secara terpisah agar data seed/demo tidak disalahartikan sebagai default produk.
- Kategori bawaan pada workspace lama tidak boleh dihapus otomatis tanpa persetujuan/migrasi yang aman.

### 9.3 Standar visual komponen

- Tombol pilih foto harus berupa aksi sekunder yang ringkas. Thumbnail dan tombol tidak boleh membuat deskripsi atau field berikutnya terdesak/terpotong.
- Label dan tombol satu baris jika ruang mencukupi; pada layar sempit, gunakan layout adaptif yang sengaja dirancang, bukan wrapping yang tidak terkontrol.
- Field durasi dan satuan waktu harus tampak sebagai satu kelompok input dengan tinggi, baseline, dan jarak yang konsisten.
- Pembayaran DP tidak boleh menawarkan persentase default seolah-olah aturan bisnis universal. Nominal awal nol; preset hanya boleh ada jika diminta pengguna dan harus dapat dikonfigurasi.
- Hindari mengulang informasi pada kartu KPI, subjudul, panel ringkasan, dan helper text. Satu pesan disampaikan satu kali di lokasi yang paling berguna.
- Struk pada layar menggunakan layout dokumen yang mudah dibaca; representasi printer thermal boleh memakai format monospaced terpisah.
- Menu dropdown tidak boleh menutupi field yang sedang diedit tanpa kebutuhan; daftar panjang harus dibatasi, dapat discroll, dan tidak menghalangi tombol simpan.
- Komponen harus memiliki ukuran yang proporsional pada 320–430 dp. Jangan menggunakan tombol besar hanya untuk membuat tampilan terasa penuh.

### 9.4 Workflow wajib per layar

Untuk setiap layar/alur, QA wajib menyimpan:
1. Screenshot awal pada build yang diuji dan identitas build/commit.
2. Daftar tugas pengguna yang diuji (misalnya tambah jasa, edit, nonaktifkan, buat invoice, catat DP, pelunasan).
3. Temuan visual: hierarchy, spacing, alignment, clipping, wrapping, icon, contrast, density, empty/error/loading state.
4. Temuan usability: jumlah langkah, keputusan yang tidak perlu, istilah yang membingungkan, kontrol yang tidak relevan dengan kategori bisnis.
5. Functional regression yang terkait dengan perubahan UI.
6. Screenshot sesudah perbaikan dari APK yang benar-benar terpasang pada emulator/perangkat.

QA tidak boleh hanya menginspeksi source code atau screenshot statis. Source review dipakai untuk mencari akar masalah; keputusan lulus harus didukung interaksi aktual pada build final.

### 9.5 Temuan tambahan dari screenshot pengguna

| ID | Temuan dari evidence | Severity | Status QA |
| --- | --- | --- | --- |
| UX-017 | Screenshot menunjukkan menu Layanan/Pelanggan/Online-Kurir pada konteks Jasa; konteks ini tidak relevan untuk invoice jasa. | P1 | Perlu reproduksi ulang pada APK final dan hapus dari alur Jasa bila terkonfirmasi. |
| UX-018 | Screenshot kartu layanan menunjukkan teks “Stok tidak dilacak”; istilah teknis ini tidak memberi informasi berguna kepada pemilik jasa. | P1 | Source terbaru sudah membangun metadata jasa tanpa stok; wajib verifikasi APK final pada data layanan baru dan lama. |
| UX-019 | Screenshot dropdown tambah jasa menampilkan banyak kategori termasuk “Umum”; pilihan ini terasa seperti preset wajib. | P1 | Source terbaru membaca kategori dari item yang sudah dibuat; uji workspace baru yang benar-benar kosong untuk memastikan tidak ada seed. |
| UX-020 | Tombol foto pada screenshot terlalu besar dan label membungkus menjadi dua baris sehingga mendesak informasi pendukung. | P2 | Source terbaru memakai tombol “Pilih foto” 48 dp; wajib verifikasi pada lebar 320/360 dp. |
| UX-021 | Input durasi dan satuan tampak seperti dua komponen terpisah dengan hierarki tidak seimbang. | P2 | Perlu redesign satu kelompok input dan screenshot lintas lebar. |
| UX-022 | Laporan jasa menampilkan banyak card KPI dan panel ringkasan dengan ruang serta helper text yang dapat diringkas. | P2 | Perlu evaluasi data kosong dan data nyata; kurangi pengulangan. |
| UX-023 | Chip kategori F&B terlalu padat pada lebar terbatas. | P2 | Uji scroll horizontal, ukuran sentuh, dan state kategori aktif. |
| UX-024 | Kontrol kuantitas dan catatan pada cart jasa perlu prioritas visual yang lebih jelas. | P2 | Uji alur satu dan banyak item; pastikan jumlah/satuan tidak ambigu. |
| UX-025 | Pembayaran DP menampilkan preset 0%, 30%, dan lunas pada screenshot, berisiko mengarahkan nominal tanpa dasar kesepakatan. | P1 | Source terbaru perlu diverifikasi ulang pada APK final; DP harus mengikuti nominal yang disepakati pengguna. |
| UX-026 | Pilihan metode DP dan field uang diterima terlihat padat dan perlu state kondisional yang lebih sederhana. | P2 | Audit ulang untuk DP 0, DP tunai, QRIS, transfer, dan pelunasan. |
| UX-027 | Preview struk digital menyerupai log terminal, terlalu sempit, dan menyisakan ruang kosong besar. | P2 | Pisahkan desain preview layar dari format cetak thermal. |
| UX-028 | Label petugas/role dan data staf muncul meskipun product brief menetapkan mode satu pemilik/operator. | P1 | Audit semua layar dan entry point; pertahankan metadata historis tetapi hilangkan role/staff selector dari default personal UX. |

### 9.6 Release gate S6 yang tidak dapat dinegosiasikan

S6 tidak boleh dinaikkan menjadi 100% hanya karena build/test lulus. Setiap layar prioritas F&B, Retail, dan Jasa harus memiliki status terpisah untuk Functional QA, UI/UX QA, dan Compatibility/Accessibility QA. Semua P0/P1 harus ditutup. P2 pada alur utama harus ditutup atau mendapat keputusan eksplisit. Pengujian minimum mencakup workspace baru tanpa data seed, workspace dengan data lama, katalog kosong, item tanpa foto, layar sempit, keyboard aktif, dan data transaksi nyata hasil uji.


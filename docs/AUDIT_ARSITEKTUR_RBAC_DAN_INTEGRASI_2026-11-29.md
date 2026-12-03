# Deep-Dive Audit: Arsitektur Fitur, RBAC, Owner Lock, Audit Log & Integrasi Antar Halaman — DaunPOS

**Tanggal Audit:** 29 November 2026  
**Versi Codebase:** v2.10.1 (`versionCode = 20`)  
**Tujuan:** Memetakan seluruh celah keamanan, tumpang tindih fitur, ketidakkonsistenan antar halaman (Phone vs Tablet), dan kesiapan *troubleshooting* operasional **sebelum** menambahkan fitur **Kamera Anti-Curang (Selfie Audit Log)**.

---

## Ringkasan Eksekutif

Saat ini DaunPOS berevolusi dari aplikasi **personal/solo use** menjadi aplikasi kasir yang **didelegasikan ke karyawan** (*shared device*). Transisi ini menyisakan **6 kelompok masalah struktural** yang jika tidak dirapikan lebih dulu akan membuat fitur *Selfie Audit Log* berdiri di atas fondasi akses yang bocor:

| # | Area | Tingkat Risiko | Ringkasan Temuan |
|---|------|----------------|------------------|
| 1 | **Dual PIN Terpecah & Tanpa Recovery** | **KRITIS** | Ada 2 sistem PIN berbeda (`verifyOwnerPin` vs `verifyOwnerLockPin`) yang tidak sinkron, tidak ada *recovery* jika lupa PIN Kunci Pemilik, dan gagal PIN login/pembatalan tidak masuk audit log. |
| 2 | **4 dari 7 `ProtectedArea` Tidak Diterapkan** | **KRITIS** | Checkbox `FINANCIAL_REPORTS`, `CANCEL_TRANSACTION`, `PRODUCT_PRICING`, dan `PROMO_DISCOUNT` di layar Keamanan Pemilik **tidak dicek di mana pun**. Area sensitif lain (`Ubah Profil`, `Kustomisasi Struk`, `Upload QRIS di PaymentScreen`) juga bocor. |
| 3 | **RBAC Setengah Jadi (*Zombie Role*)** | **TINGGI** | `UserRole.KASIR` ada di DB & `MainScreen`, tetapi `LoginScreen` mengunci login hanya ke `UserRole.OWNER` dan `vm.logout()` tidak pernah dipanggil di UI. Tidak ada mode "Kunci ke Mode Kasir" maupun identitas siapa yang bertugas. |
| 4 | **Tablet Settings Tertinggal & 0% Terkunci** | **TINGGI** | Layout Tablet di `PrinterSettingsScreen.kt` tidak menampilkan menu Keamanan Pemilik, Log Aktivitas, Notifikasi & Suara, Promo, Meja/Tier, Template WA, maupun Katalog Barcode Offline — serta **tidak menerapkan `runGuarded()` sama sekali**. |
| 5 | **Cakupan `ActivityAuditLogger` Belum Utuh** | **MENENGAH** | `INVOICE_CANCELLED` tidak pernah dipanggil; diskon manual, hapus item/clear cart, edit profil toko, dan gagal `verifyOwnerPin()` tidak tercatat; cetak pertama vs cetak ulang tidak dibedakan; tidak ada nama aktor/kasir. |
| 6 | **Kesiapan Troubleshooting & Backup Tidak Utuh** | **MENENGAH** | `WorkspaceBackupManager` hanya mem-backup tabel Room, tidak mencakup `promo_rules`, `fnb_tables`, `wa_template`, `audit_logs`, `owner_lock_config`, dan file gambar lokal. |

---

## 1. Dual PIN System & Masalah Recovery (KRITIS)

### Temuan di Kode
DaunPOS saat ini memiliki **dua mekanisme PIN Pemilik yang terpisah total**:

1. **PIN Login Pemilik (`verifyOwnerPin`)** — disimpan **per-workspace** di tabel Room `users` (`username = "owner"`):
   * Dipakai di: `LoginScreen.kt:103`, `PaymentScreen.kt:258` (verifikasi manual non-tunai), `ServicePaymentScreen.kt:276`, `ServiceManagementScreens.kt:493`, `TransactionDetailScreen.kt:439` (batal transaksi), `MenuManagementScreen.kt:314` (hapus produk).
   * **Kelemahan:** Saat PIN salah di semua lokasi ini, **`AuditAction.PIN_ACCESS_DENIED` TIDAK dicatat!**

2. **PIN Kunci Pemilik (`verifyOwnerLockPin`)** — disimpan **global** di `SettingsStore` (`daunpos_workspace_registry_v1`):
   * Dipakai **hanya** di `PrinterSettingsScreen.kt:142` (`runGuarded`).
   * Hanya jalur ini yang mencatat `PIN_ACCESS_DENIED` (`DaunPOSViewModel.kt:947-957`).

### Dampak Operasional & Troubleshooting
* Owner bingung karena mengubah PIN di *Keamanan & Kunci Pemilik* tidak mengubah PIN login maupun PIN pembatalan transaksi.
* **Deadlock / Terkunci Permanen:** Jika Owner lupa PIN Kunci Pemilik (`OwnerLockConfig`), tidak ada jalur reset (mis. verifikasi lewat PIN Login Owner utama). Satu-satunya cara keluar di HP adalah *Clear App Data* yang **menghapus seluruh data transaksi & produk**.
* Pada multi-bisnis, PIN Login berbeda per bisnis sedangkan PIN Kunci Pemilik bersifat global.

---

## 2. Matriks Kebocoran `ProtectedArea` (KRITIS)

Berikut audit seluruh 7 area yang ditampilkan sebagai checkbox di `OwnerSecuritySettingsScreen.kt:330-361`:

| `ProtectedArea` | Default Centang | Status Enforcemen Saat Ini | Celah Kebocoran Nyata |
|---|:---:|---|---|
| `PAYMENT_FINANCE` (QRIS & Rekening) | ✅ | **Parsial** (hanya tombol Pengaturan Phone) | 1) Di **Tablet**, `QrisSettingsCard` & `BankAccountSettingsCard` terbuka bebas.<br>2) Di **`PaymentScreen.kt:907`**, kasir bisa mengunggah gambar QRIS baru (`vm.updateStaticQris`) langsung dari layar pembayaran tanpa PIN! |
| `FINANCIAL_REPORTS` (Laporan Laba & HPP) | ✅ | **0% (MATI)** | Tidak dicek di `MainScreen.kt` maupun `ReportsScreen.kt`. Kasir bebas buka omzet, HPP, laba kotor, dan ekspor CSV/PDF. |
| `CANCEL_TRANSACTION` (Pembatalan Nota) | ✅ | **Tidak Sinkron** | `TransactionDetailScreen.kt` selalu memakai `verifyOwnerPin()` (PIN Login), mengabaikan status on/off `OwnerLockConfig` & checkbox ini. |
| `SECURITY_AND_PROFILE` (Profil, PIN & Log) | ✅ | **Parsial** | Hanya mengunci tombol *Keamanan* & *Log Aktivitas* di Phone. **Bocor di:** tombol *Ubah Profil* (`PrinterSettingsScreen.kt:433`), *Business Switcher* (`MainScreen.kt:139`), dan **checkbox ini sendiri bisa di-uncheck** oleh user sehingga Log Aktivitas terbuka untuk kasir! |
| `PRODUCT_PRICING` (Produk, Harga, HPP, Stok) | ❌ | **0% (MATI)** | Tidak dicek di `MenuManagementScreen.kt` maupun toggle *Lacak Stok F&B*. Kasir bebas ubah harga jual, HPP, dan stok. |
| `PROMO_DISCOUNT` (Promo & Diskon) | ❌ | **0% (MATI)** | Tombol *Promo & Diskon* (`PrinterSettingsScreen.kt:458`) tidak memakai `runGuarded`, dan diskon manual di `POSScreen` tidak terkunci. |
| `RECEIPT_AND_NOTIF` (Struk, WA & Notif) | ❌ | **Parsial** | Mengunci *Notifikasi* & *Template WA* di Phone, tetapi **lupa mengunci** *Kustomisasi Tampilan Struk* (`PrinterSettingsScreen.kt:666`, tempat kasir bisa ubah tarif pajak PPN/PB1!). |

---

## 3. RBAC Setengah Jadi (*Personal vs Delegasi Karyawan*)

### Temuan di Kode
* `Models.kt` & `DaunPOSRepository.kt` sudah memiliki `UserRole.OWNER` dan `UserRole.KASIR` (termasuk akun default `"kasir"` di database).
* `MainScreen.kt:125` sudah mengecek `val canManageWorkspaces = currentUser?.role == UserRole.OWNER`.
* **Namun:**
  * `LoginScreen.kt:103` meng-hardcode `vm.login(pinValue, UserRole.OWNER)`.
  * `DaunPOSViewModel.kt:323` punya `logout()`, tetapi **tidak ada tombol Logout / Ganti Mode di seluruh UI**.
  * Akibatnya, aplikasi selalu berjalan dalam mode `OWNER` 100% waktu — tidak ada perbedaan antara "Owner sedang pegang HP" vs "HP sedang dititipkan ke Kasir".

### Model RBAC Ringan yang Paling Tepat untuk DaunPOS (Tanpa Membebani Solo User)
DaunPOS tidak perlu RBAC kompleks ala enterprise (user management 20 role). Yang dibutuhkan UMKM *shared device* adalah **2 Mode Operasi yang Jelas**:
1. **Mode Pemilik (Default untuk Solo User):** Tidak terganggu PIN berulang kali saat Owner sendiri yang berjualan.
2. **Mode Kasir / Delegasi (1-Tap "Kunci ke Mode Kasir" di Top Bar / Pengaturan):**
   * Bisa pilih **Nama Kasir / Shift aktif** (opsional, dari daftar staf atau ketik cepat saat mulai shift) agar setiap transaksi & Audit Log mencatat **siapa pelakunya**.
   * Saat **Mode Kasir** aktif:
     * **Area yang dikunci (`ProtectedArea`) otomatis meminta PIN Pemilik** (dengan *grace session* opsional atau per-aksi).
     * **Log Aktivitas & Pengaturan Keamanan WAJIB terkunci** (tidak bisa di-uncheck saat Mode Kasir aktif).
     * **Kamera Anti-Curang (Selfie Audit Log)** — jika diaktifkan Owner — otomatis aktif memotret aksi krusial & percobaan salah PIN!
   * Kembali ke **Mode Pemilik** cukup masukkan PIN Pemilik 1x.

---

## 4. Tumpang Tindih & Ketidakkonsistenan Antar Halaman

1. **Tablet vs Phone (`PrinterSettingsScreen.kt`):**
   * Phone (`L362-735`) memakai *Grouped Menu Hub* modern yang lengkap (Promo, Meja/Tier, Barcode Offline, Notif & Suara, Template WA, Keamanan Pemilik, Log Aktivitas).
   * Tablet (`L230-294`) masih memakai layout lama yang **kehilangan 7 fitur utama** di atas dan masih menampilkan `BankNotificationListenerCard` versi lama (duplikat dengan `NotifAudioSettingsScreen`).
2. **Duplikasi Pengaturan QRIS:**
   * QRIS bisa diubah dari 3 tempat: `StoreSetupScreen`, `PrinterSettingsScreen -> QrisSettingsCard`, dan langsung dari `PaymentScreen` (unguarded!).
3. **Cakupan `ActivityAuditLogger` yang Bolong:**
   * `AuditAction.INVOICE_CANCELLED` didefinisikan tapi tidak pernah dipanggil.
   * `RECEIPT_PRINTED` tidak membedakan **Cetak Pertama** vs **Cetak Ulang** (reprint).
   * Tidak ada pencatatan untuk: **Hapus Item / Kosongkan Keranjang (`ITEM_VOID` / `CART_CLEAR`)**, **Diskon Manual (`MANUAL_DISCOUNT`)**, **Ubah Profil Toko**, dan **Gagal `verifyOwnerPin()`**.
4. **Backup & Restore (`WorkspaceBackupManager.kt`) Tidak Menyeluruh:**
   * Belum menyimpan `promo_rules`, `fnb_tables`, `retail_tiers`, `wa_template`, `owner_lock_config`, `audit_logs`, maupun file gambar logo/produk lokal.

---

## 5. Rencana Eksekusi Bertahap (Fondasi Dulu → Baru Selfie Audit Log)

Agar implementasi **Selfie Audit Log (Opsi B)** benar-benar kokoh dan tidak menumpuk utang teknis, berikut urutan kerja yang direkomendasikan:

### Tahap 1 — Penyatuan Keamanan, RBAC Ringan & Penutupan Kebocoran (WAJIB sebelum/bersamaan Selfie Audit)
1. **Satukan Verifikasi PIN & Recovery:**
   * Jadikan 1 sumber kebenaran verifikasi PIN Pemilik (jika `OwnerLockConfig` aktif pakai PIN Kunci Pemilik; jika belum diset jatuh ke PIN Login Owner) + catat **semua** kegagalan PIN ke `AuditAction.PIN_ACCESS_DENIED`.
   * Kunci permanen akses **Keamanan & Log Aktivitas** (tidak bisa di-uncheck saat Kunci Pemilik aktif) + sediakan recovery aman via PIN Login Owner jika lupa PIN Kunci Pemilik.
2. **Aktifkan RBAC Ringan ("Mode Kasir / Delegasi"):**
   * Tambah state `isCashierMode` + `activeCashierName` (terhubung ke `MainScreen` Top Bar badge: `Mode Pemilik` / `Mode Kasir · <Nama>`).
   * Ketika Kunci Pemilik aktif (atau Mode Kasir aktif), tegakkan **seluruh 7 `ProtectedArea`** secara konsisten di **Phone & Tablet**:
     * `FINANCIAL_REPORTS` → kunci tab Laporan (tampilkan overlay PIN saat dibuka).
     * `PRODUCT_PRICING` → kunci edit/hapus produk, harga, stok, & toggle Lacak Stok.
     * `PROMO_DISCOUNT` → kunci *Promo & Diskon* & diskon manual di POS.
     * `PAYMENT_FINANCE` → kunci *QRIS & Rekening* + blokir upload QRIS langsung dari `PaymentScreen`.
     * `RECEIPT_AND_NOTIF` → kunci *Kustomisasi Struk*, *Notifikasi & Suara*, dan *Template WA*.
     * `CANCEL_TRANSACTION` → sinkronkan pembatalan transaksi & invoice jasa dengan `OwnerLockConfig` + log `INVOICE_CANCELLED`.
     * `SECURITY_AND_PROFILE` → kunci *Ubah Profil*, *Keamanan Pemilik*, *Log Aktivitas*, dan *Ganti Bisnis*.
3. **Samakan Layout Tablet `PrinterSettingsScreen`** agar seluruh menu (termasuk Keamanan, Log Aktivitas, Notifikasi & Suara, Promo, Meja/Tier, Template WA) tersedia & terjaga `runGuarded` di Tablet juga.
4. **Lengkapi Event `ActivityAuditLogger`:**
   * Tambah field `actorName: String` & `photoPath: String?` di `ActivityAuditEntry`.
   * Tambah aksi `ITEM_VOID`, `MANUAL_DISCOUNT`, `INVOICE_CANCELLED` (dipanggil saat batal invoice jasa), dan bedakan `RECEIPT_PRINTED` vs `RECEIPT_REPRINTED`.

### Tahap 2 — Implementasi Kamera Anti-Curang (*Selfie Audit Log* V1)
1. Buat `AuditCameraManager` (CameraX `LENS_FACING_FRONT`, mutex anti-bentrok Barcode Scanner, warm-up exposure ~400ms, cooldown 3 detik, resolusi 480x640, kompres JPEG 65% ~40 KB di `Dispatchers.IO`).
2. Buat `AuditWatermarkUtils` (watermark timestamp, nama kasir, aksi, nominal langsung ke piksel JPEG).
3. Simpan foto ke `filesDir/audit_logs/YYYY-MM/` + auto-cleanup file > 60 hari saat startup.
4. Tambah pengaturan **opt-in (default OFF)** di `OwnerSecuritySettingsScreen` dengan dialog transparansi Play Store + indikator halus di Top Bar saat aktif + pratinjau foto (zoomable) langsung di `ActivityAuditLogScreen`.

### Tahap 3 — Verifikasi Unit Test & Build APK
* Unit test untuk seluruh aturan `ProtectedArea`, `AuditAction`, `AuditWatermarkUtils`, & auto-cleanup, lalu build APK siap uji coba di HP.

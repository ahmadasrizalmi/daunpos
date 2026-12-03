# Laporan Audit QA: Fungsional, Compatibility & Accessibility — DaunPOS v2.11.0

**Tanggal Audit:** 29 November 2026  
**Versi:** `v2.11.0` (`versionCode = 21`) · `minSdk = 24` · `compileSdk = 35` · `targetSdk = 35`  
**Cakupan:** Seluruh alur POS (F&B, Retail, Jasa), Pembayaran & Notifikasi BSI/Bank, RBAC Mode Pemilik/Kasir, Kamera Anti-Curang (*Selfie Audit Log*), Printer & Ekspor PDF/WA, Kompatibilitas Android 7–15, serta Aksesibilitas (WCAG 2.1 AA & Android TalkBack).

---

## Ringkasan Skor Kesiapan

| Pilar Audit | Skor | Status | Ringkasan |
|---|---:|:---:|---|
| **1. QA Fungsional** | **87 / 100** | **BAIK (Siap Uji Lapangan)** | 141/141 unit test (29 file) **PASS**, build release & `lintVitalRelease` bersih. Ada 4 temuan fungsional menengah (status putus printer saat `IOException`, tab USB/LAN UI-only, cakupan backup prefs/audit, `isMinifyEnabled = false`). |
| **2. Compatibility (Android 7–15 & Layar)** | **84 / 100** | **BAIK** | `ContextCompat.registerReceiver(RECEIVER_EXPORTED)` sudah aman Android 14+, `Adaptive.kt` pakai window width class, `configChanges` rotasi aman. Perlu perhatian di `getParcelableExtra` deprecated, `allowBackup="true"`, `imePadding()` parsial, dan proteksi OEM/Android 15. |
| **3. Accessibility (WCAG 2.1 & TalkBack)** | **66 / 100** | **PERLU PERBAIKAN** | Kontras warna `Amber` (`2.44:1`) & `Danger` pada badge (`3.97:1`) belum lolos WCAG AA (`4.5:1`), beberapa tombol sentuh `< 48dp` (`CircleActionButton` 36–38dp, pill Top Bar ~28dp), serta komponen kustom (`SegmentedGradientBar`, Bottom Bar) belum punya semantik `Role.Tab` / `selected`. |

---

## Pilar 1 — Audit QA Fungsional

### Yang Sudah Kuat & Terverifikasi
* **141 unit test otomatis di 29 file test — 100% PASS** (`./gradlew testDebugUnitTest`), mencakup:
  * `BankNotificationParserTest` (19 test — termasuk BSI Merchant, BYOND, Livin' Merchant, DANA, GoPay, biaya admin Rp 0, promo rejection).
  * `OwnerSecurityAndAuditTest` (4 test — `OwnerLockConfig`, Mode Kasir, Selfie trigger policy, `attachPhoto`, auto-cleanup 60 hari).
  * `POSLogicTest`, `SafetyPoliciesTest`, `InventoryPolicyTest`, `ServiceInvoicePolicyTest`, `QrisConverterTest`, `DynamicQrisConverterTest`, `ReceiptBuilderTest`, `ReportAnalyticsTest`, `WorkspaceBackupTest`, `DatabaseMigrationTest`, `EntitlementPolicyTest`, `PricingViewModelTest`.
* **Isolasi Multi-Workspace:** Setiap bisnis memiliki file Room DB & file `audit_log_<bid>.jsonl` terpisah.
* **RBAC Mode Pemilik ↔ Mode Kasir & 7 `ProtectedArea`:** Sudah konsisten di Phone & Tablet, termasuk pemulihan PIN Kunci Pemilik via PIN Login Owner.
* **Kamera Anti-Curang (*Selfie Audit Log*):** Opt-in transparan, mutex anti-bentrok `BarcodeScannerDialog`, *warm-up exposure* 420 ms, watermark permanen, dan auto-cleanup 60 hari.

### Temuan Fungsional & Risiko Operasional

| ID | Severitas | Lokasi | Temuan | Rekomendasi Perbaikan |
|---|:---:|---|---|---|
| **F-01** | **Menengah** | [BluetoothPrinterManager.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/printer/BluetoothPrinterManager.kt#L180-L194) | Saat `os.write(bytes)` gagal (`IOException` karena printer mati/putus), state `connected` **tidak di-reset ke `false`**. Top bar tetap menampilkan *"Printer · Siap"*. | Di blok `catch (e: IOException)`, panggil `disconnect()` atau set `connected = false` dan tampilkan pesan *"Koneksi printer terputus, hubungkan ulang"*. |
| **F-02** | **Menengah** | [PrinterSettingsScreen.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/screens/PrinterSettingsScreen.kt#L105) | `ConnectionTypeTabs` menampilkan tab **USB** dan **LAN / Wi-Fi**, padahal engine [BluetoothPrinterManager.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/printer/BluetoothPrinterManager.kt) hanya mendukung Bluetooth SPP. | Beri label *"Segera Hadir"* yang eksplisit pada tab USB/LAN atau sembunyikan sementara agar kasir tidak bingung saat menyambungkan printer kabel/LAN. |
| **F-03** | **Menengah** | [WorkspaceBackupManager.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/data/backup/WorkspaceBackupManager.kt#L26-L36) | Backup JSON baru mencakup tabel Room; belum menyertakan `promo_rules`, `fnb_tables`, `retail_tiers`, `wa_template`, `owner_lock_config`, `audit_logs`, dan file gambar lokal (`logoUri`/`photoUri`). | Sertakan metadata `SettingsStore` per-bisnis di payload backup v2 dan beri catatan bahwa foto lokal perlu diunggah ulang bila pindah HP. |
| **F-04** | **Menengah** | [PurchaseVerificationService.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/data/entitlement/PurchaseVerificationService.kt#L24-L55) | `StandardPurchaseVerifier` saat ini baru melakukan validasi struktur lokal tanpa verifikasi server Google Play Developer API. | Sebelum monetisasi Play Store dibuka penuh, hubungkan `PurchaseVerifier` ke Cloud Function / backend verifikasi token Play Billing. |
| **F-05** | **Rendah** | [app/build.gradle.kts](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/build.gradle.kts#L57-L63) | `isMinifyEnabled = false` pada `buildTypes.release` sehingga APK berukuran ~36,9 MB dan kode belum di-shrink/obfuscate oleh R8. | Aktifkan `isMinifyEnabled = true` + `isShrinkResources = true` dengan aturan ProGuard/R8 untuk Room, ML Kit, CameraX, dan Billing (bisa memangkas APK 30–45%). |

---

## Pilar 2 — Audit Compatibility (Android 7–15, Hardware & Layar)

### Matriks Kompatibilitas OS (`minSdk = 24` → `targetSdk = 35`)
* **Android 14 / 15 (`BroadcastReceiver`):** ✅ Sudah memakai `ContextCompat.registerReceiver(..., ContextCompat.RECEIVER_EXPORTED)` di [BluetoothPrinterManager.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/printer/BluetoothPrinterManager.kt#L121).
* **Android 12+ (`BLUETOOTH_SCAN` / `BLUETOOTH_CONNECT`):** ✅ Sudah memiliki `Build.VERSION.SDK_INT >= Build.VERSION_CODES.S` dan `neverForLocation` di [AndroidManifest.xml](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/AndroidManifest.xml#L9-L10).
* **Android 15 Edge-to-Edge:** ✅ `enableEdgeToEdge()` aktif di `MainActivity.kt` dengan `statusBarsPadding()` & `navigationBarsPadding()`.
* **Adaptive Layout (Phone 320dp – Tablet Landscape/Foldable):** ✅ [Adaptive.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/theme/Adaptive.kt#L16-L25) menggunakan `screenWidthDp` (`COMPACT < 600dp`, `MEDIUM 600–839dp`, `EXPANDED >= 840dp`), dan `MainActivity` menangani `configChanges` rotasi tanpa kehilangan tab aktif.

### Temuan Compatibility

| ID | Severitas | Lokasi | Temuan | Rekomendasi Perbaikan |
|---|:---:|---|---|---|
| **C-01** | **Tinggi** | [AndroidManifest.xml](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/AndroidManifest.xml#L23) | `android:allowBackup="true"` tanpa `dataExtractionRules` / `fullBackupContent`. Di Android 12–15, Google Auto Backup bisa mencadangkan/mengembalikan `SharedPreferences` (termasuk hash PIN `owner_lock_config`) atau DB yang tidak sinkron saat reinstall. | Set `android:allowBackup="false"` (karena DaunPOS sudah punya fitur Backup/Restore mandiri) atau tambahkan `android:dataExtractionRules` yang mengecualikan `daunpos_workspace_registry_v1` & `audit_logs`. |
| **C-02** | **Menengah** | [BluetoothPrinterManager.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/printer/BluetoothPrinterManager.kt#L58) | `intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)` *deprecated* sejak Android 13 (API 33) dan memicu warning kompilasi. | Ganti dengan `IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)`. |
| **C-03** | **Menengah** | Form Screens (`imePadding` hanya di 11 lokasi) | Beberapa layar ber-input teks (seperti `OwnerSecurityAndAuditScreens.kt` & `OperationsManagementScreens.kt`) belum memakai `.imePadding()` pada container scroll, sehingga di HP layar kecil (320–360dp) keyboard virtual dapat menutupi kolom bawah. | Tambahkan `.imePadding()` pada `Column` / `LazyColumn` yang memiliki `OutlinedTextField`. |
| **C-04** | **Menengah** | Android 13–15 Sideload & OEM Battery | Untuk APK di luar Play Store, Android 13–15 memblokir *Notification Listener* hingga *"Allow restricted settings"* aktif, dan OEM (HyperOS/ColorOS/OneUI) bisa mematikan service di latar belakang. | Sudah dimitigasi dengan panduan di `NotifAudioSettingsScreen`, *heartbeat* OS, dan tombol *Info Aplikasi*; tambahkan pula deteksi `PowerManager.isIgnoringBatteryOptimizations()` untuk memberi peringatan spesifik bila optimasi baterai masih aktif. |
| **C-05** | **Rendah** | [AndroidManifest.xml](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/AndroidManifest.xml#L14-L20) | Deklarasi `<queries>` untuk WhatsApp & TTS sudah baik; pertimbangkan juga `android:enableOnBackInvokedCallback="true"` untuk animasi *Predictive Back* Android 14–15. | Uji `BackHandler` di `MainScreen.kt` bersama `enableOnBackInvokedCallback="true"` sebelum diaktifkan. |

---

## Pilar 3 — Audit Accessibility (WCAG 2.1 AA & Android TalkBack)

### 3.1 Audit Kontras Warna ([Color.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/theme/Color.kt))

Standar **WCAG 2.1 AA** mensyaratkan rasio kontras minimal **4.5 : 1** untuk teks normal (`< 18sp`) dan **3.0 : 1** untuk teks besar/ikon UI.

| Pasangan Warna | Hex | Rasio Kontras | Status WCAG AA | Pemakaian |
|---|---|---:|:---:|---|
| `Ink` di atas `Surface` | `#1F2937` / `#FFFFFF` | **14.68 : 1** | ✅ AAA | Judul & teks utama |
| `InkSoft` di atas `Surface` | `#667085` / `#FFFFFF` | **5.01 : 1** | ✅ AA | Subtitle & label |
| `InkSoft` di atas `Bg` | `#667085` / `#F5F6F7` | **4.63 : 1** | ✅ AA | Subtitle pada background abu |
| `GreenDeep` di atas `Surface` | `#2F7D32` / `#FFFFFF` | **5.14 : 1** | ✅ AA | Aksi primer & link |
| `GreenDeep` di atas `GreenSoft` | `#2F7D32` / `#F0F7E8` | **4.73 : 1** | ✅ AA | Badge sukses & tab aktif |
| `Danger` di atas `Surface` | `#DC4C4C` / `#FFFFFF` | **4.39 : 1** | ⚠️ Hampir AA | Teks error (perlu digelapkan sedikit) |
| `Danger` di atas `DangerSoft` | `#DC4C4C` / `#FFF0F0` | **3.97 : 1** | ❌ **GAGAL AA** | Badge `Krusial` (10.5sp) di Log Aktivitas |
| `Amber` di atas `Surface` | `#D99121` / `#FFFFFF` | **2.62 : 1** | ❌ **GAGAL AA** | Angka/ikon peringatan |
| `Amber` di atas `AmberSoft` | `#D99121` / `#FFF6E7` | **2.44 : 1** | ❌ **GAGAL AA** | Badge `Peringatan` & status diagnostik notif |
| `White` di sisi kiri `DaunBrandGradientBrush` | `#FFFFFF` / `#9BD449` | **1.86 : 1** | ❌ **GAGAL AA** | Tombol gradien primer & tab aktif `SegmentedGradientBar` |

**Rekomendasi perbaikan warna cepat (tetap menjaga estetika DaunPOS):**
* `Danger`: `#DC4C4C` → **`#C62828`** (kontras di `DangerSoft` naik ke **5.3 : 1**, lulus AA).
* `Amber` (teks/ikon): `#D99121` → **`#9A5B00`** atau tambah token `AmberText = Color(0xFF9A5B00)` (kontras di `AmberSoft` naik ke **5.4 : 1**, lulus AA).
* `DaunBrandGradientBrush` untuk tombol teks putih: mulai dari `#3D8B37` → `#2F7D32` → `#1E5B22` (kontras teks putih ≥ **4.5 : 1** di seluruh lebar tombol).

### 3.2 Audit Touch Target, Screen Reader (TalkBack) & Font Scaling

| ID | Severitas | Lokasi | Temuan | Rekomendasi Perbaikan |
|---|:---:|---|---|---|
| **A-01** | **Tinggi** | [Color.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/theme/Color.kt#L25-L32) | Kontras `Amber` (`2.44:1`), `Danger` pada `DangerSoft` (`3.97:1`), dan teks putih pada ujung kiri `DaunBrandGradientBrush` (`1.86:1`) gagal WCAG AA. | Gelapkan token teks `Amber`, `Danger`, dan ujung terang gradien tombol primer. |
| **A-02** | **Tinggi** | [DaunPOSDesignPrimitives.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/components/DaunPOSDesignPrimitives.kt#L222-L247), [MainScreen.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/MainScreen.kt#L480-L540) | **Touch target `< 48dp`:** `CircleActionButton` default `38.dp` (sering dipanggil `36.dp`), `SegmentedGradientBar` tinggi ~`34.dp`, pill Top Bar (`Pemilik`/`Kasir`/`Ganti`) tinggi ~`28.dp`, dan terdapat 59 elemen `.size(< 44.dp)` di layar UI. | Gunakan `Modifier.minimumInteractiveComponentSize()` atau bungkus dengan hit-area minimal `48.dp` (visual lingkaran tetap boleh `36–38.dp` di dalam box `48.dp`). |
| **A-03** | **Menengah** | [DaunPOSDesignPrimitives.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/components/DaunPOSDesignPrimitives.kt#L174-L219), [MainScreen.kt](file:///D:/9%20KANDA/APPS%20Android/daunpos/app/src/main/java/com/daunpos/app/ui/MainScreen.kt#L565-L610) | **Semantik TalkBack belum lengkap:** Bottom Navigation kustom & `SegmentedGradientBar` memakai `Box`/`Column.clickable` tanpa `Modifier.semantics { selected = active; role = Role.Tab }`, dan `CircleActionButton` tanpa `role = Role.Button`. | Tambahkan `selectable(selected = active, role = Role.Tab, onClick = ...)` pada tab kustom dan `clickable(role = Role.Button)` pada tombol aksi. |
| **A-04** | **Menengah** | Seluruh UI (`80` kemunculan `fontSize = 9–11.sp`) | Banyak teks label/badge menggunakan ukuran `10–11.sp` dengan `maxLines = 1` tanpa `overflow = TextOverflow.Ellipsis`. Pada pengaturan aksesibilitas sistem **Font Scale 1.3x–2.0x**, teks bisa terpotong mendadak (*clipped*). | Minimal `11.sp–12.sp` untuk label informatif, dan selalu sertakan `overflow = TextOverflow.Ellipsis` pada setiap `Text(..., maxLines = 1)`. |
| **A-05** | **Rendah** | `95` ikon dengan `contentDescription = null` | Sebagian besar dekoratif (sudah benar agar TalkBack tidak berisik), namun pastikan ikon tunggal tanpa teks pendamping selalu memiliki `contentDescription` deskriptif. | Pertahankan `null` untuk ikon dekoratif di sebelah teks; audit ikon *standalone* seperti chevron/indikator kamera agar selalu punya label. |

---

## Prioritas Eksekusi Perbaikan (Quick Wins — Estimasi 1 Sesi)

1. **Prioritas 1 (Accessibility + Kontras — Dampak Visual & WCAG Langsung):**
   * Perbaiki kontras `Amber`, `Danger`, dan `DaunBrandGradientBrush` di `Color.kt`.
   * Naikkan hit-target `CircleActionButton`, `SegmentedGradientBar`, & pill Top Bar ke `48.dp` + tambahkan semantik `Role.Tab` / `selected` / `Role.Button`.
2. **Prioritas 2 (Compatibility & Stabilitas Operasional):**
   * Reset `connected = false` pada `IOException` di `BluetoothPrinterManager.kt` + ganti `getParcelableExtra` ke `IntentCompat.getParcelableExtra`.
   * Set `android:allowBackup="false"` di `AndroidManifest.xml`.
   * Tambahkan `.imePadding()` di layar form yang belum memilikinya.
3. **Prioritas 3 (Pra-Rilis Play Store):**
   * Aktifkan R8 (`isMinifyEnabled = true`, `isShrinkResources = true`) + uji menyeluruh.
   * Perluas `WorkspaceBackupManager` agar menyertakan konfigurasi `SettingsStore` per-bisnis.

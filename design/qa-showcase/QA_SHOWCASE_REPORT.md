# DaunPOS — QA UI/UX Showcase & Mock Business Report

**Device / Emulator:** LDPlayer (`emulator-5554`, Android 9 / SDK 28)  
**App:** `com.daunpos.app` (`v2.11.1`, Build 22)  
**Resolusi Screenshot:** `900 × 1600` px (Portrait 9:16 ukuran HP, siap untuk mockup di Goldie)  
**Video End-to-End:** [`qa_e2e_daunpos.mp4`](file:///D:/9%20KANDA/APPS%20Android/daunpos/design/qa-showcase/video/qa_e2e_daunpos.mp4) (13.07 MB)

---

## 1. Tiga Bisnis Mock & Aset QRIS EMVCo

| # | Nama Bisnis | Kategori DaunPOS | Kota & NMID QRIS | Jumlah Item |
|---|---|---|---|---|
| 1 | **Roti Senja Bakery** | Kuliner (F&B) | `BANDUNG` · `ID1020031100001` | 6 menu + foto & harga |
| 2 | **Daun Mart Minimarket** | Retail & Toko | `JAKARTA` · `ID1020031100002` | 6 barang + foto, harga & stok |
| 3 | **Lensa Cerita Studio** | Jasa & Layanan | `JAKARTA` · `ID1020031100003` | 6 layanan + foto & harga |

- Stiker & payload QRIS EMVCo valid (CRC16-CCITT terverifikasi): [`assets/qris/`](file:///D:/9%20KANDA/APPS%20Android/daunpos/design/qa-showcase/assets/qris/qris_strings.txt)
- Foto produk & layanan (termasuk foto hasil Google Flow AI untuk `sabun_cair.jpg` dan seluruh 6 layanan Studio Photo): [`assets/`](file:///D:/9%20KANDA/APPS%20Android/daunpos/design/qa-showcase/assets/)

---

## 2. Daftar Screenshot Terorganisir (70 Screenshot App — `900×1600`)

Seluruh screenshot non-app (file picker Android) dan duplikat sudah dibersihkan. Semua 70 screenshot murni aplikasi DaunPOS kini terorganisir ke dalam 5 subfolder di `screenshots/`:

### A. `01_onboarding_auth/` (13 screenshot) — Onboarding, Setup & Multi-Bisnis
- `00_initial.png` — Splash Onboarding ("Satu Kasir. Tiga Bisnis.")
- `01_onboarding_next.png` — Pilih Kategori Bisnis
- `02_store_setup.png`, `03_setup_qris.png`, `04_setup_pin.png` — Setup Profil Usaha, QRIS EMVCo, & PIN Pemilik
- `05_login_pin.png` — Layar Masuk dengan PIN (`v2.11.1`)
- `10_switch_business_sheet.png`, `26_switch_business_all3.png` — Dialog Ganti Workspace 3 Bisnis
- `11_add_business_cat.png`, `12_retail_setup.png`, `12b_scan_qris.png`, `12c_qris_retail_decoded.png`, `14_studio_setup.png` — Tambah Bisnis ke-2 & ke-3 + Scan Foto QRIS otomatis

### B. `02_bakery_fnb/` (13 screenshot) — Bisnis 1: Roti Senja Bakery (Kuliner F&B)
- `35_bakery_menu_updated.png` — Manajemen Menu (6 menu + foto asli termasuk `Iced Kopi Susu`)
- `36_bakery_kasir_list.png` — Kasir Tampilan **List**
- `37_bakery_kasir_grid.png` — Kasir Tampilan **Thumbnail / Grid**
- `38_bakery_table_select.png` — Pilih Meja & Take Away
- `39_bakery_cart_sheet.png` — Tinjau Pesanan & Catatan Dapur
- `40_bakery_payment_qris.png` — **QRIS Dinamis** (`ROTI SENJA BAKERY`, Rp 53.000)
- `40b_bakery_qris_pin_verify.png` — Verifikasi Pembayaran Manual dengan PIN Pemilik
- `41_bakery_receipt_success.png`, `41b_bakery_receipt_bottom.png` — Transaksi Berhasil & Struk Digital
- `42_bakery_reports.png` — Laporan Penjualan Bakery

### C. `03_retail_minimarket/` (15 screenshot) — Bisnis 2: Daun Mart Minimarket (Retail & Toko)
- `13_retail_menu_full.png` — Manajemen Barang (6 produk + stok)
- `27_retail_kasir_list.png` — Kasir Retail Tampilan **List**
- `28_retail_kasir_grid.png` — Kasir Retail Tampilan **Thumbnail / Grid**
- `28b_retail_customer_tiers.png` — Level Pelanggan (`Pelanggan Umum`, `Member`, `Grosir`, `Reseller`)
- `29_retail_cart_bar.png`, `29b_retail_cart_sheet.png` — Keranjang Belanja Retail
- `30_retail_payment_cash.png`, `30b_retail_cash_change.png` — Pembayaran Tunai & Kembalian Otomatis
- `31_retail_receipt.png`, `31a_retail_receipt_bottom.png` — Struk Pembayaran Retail
- `31b_retail_barcode_labels.png` — Fitur **Cetak Label Barcode**
- `32_retail_reports.png`, `33_retail_settings.png` — Laporan & Pengaturan Retail

### D. `04_studio_jasa/` (14 screenshot) — Bisnis 3: Lensa Cerita Studio (Jasa & Layanan)
- `16_studio_menu_full.png` — Manajemen Layanan (6 paket studio foto dari Google Flow AI)
- `17_studio_kasir_list.png` — Kasir Jasa Tampilan **List**
- `18_studio_kasir_grid.png` — Kasir Jasa Tampilan **Thumbnail / Grid**
- `18b_studio_cart_bar.png` — Tinjau Pesanan Jasa
- `19_studio_invoice_create.png`, `20a_studio_dp_qris.png` — Form Invoice Jasa, Warna Klien (`VIP`), & Skema DP
- `20_studio_payment_qris.png`, `20b_studio_qris_pin_verify.png` — QRIS Dinamis DP Rp 100.000 & Verifikasi PIN
- `21_studio_receipt.png` — Detail Invoice Jasa (`#INV-0001`, status DP & Pelunasan)
- `22_studio_invoice_calendar.png` — Daftar Invoice & Kalender Jadwal Jasa
- `24_studio_reports.png`, `25_studio_settings.png` — Laporan & Pengaturan Jasa

### E. `05_settings_security_audit/` (15 screenshot) — Seluruh Pengaturan, Keamanan Pemilik, & Log Anti-Kecurangan
- `43_bakery_settings_top.png`, `44_bakery_settings_bottom.png` — Menu Pengaturan Lengkap
- `44b_pricing_plans.png`, `44b_pricing_plans_bottom.png` — Halaman Paket Langganan (`Upgrade DaunPOS`)
- `45_settings_tables.png` — Pengaturan Meja & Area Pesanan
- `46_settings_promos.png` — Pengaturan Promo & Diskon
- `47_settings_qris.png`, `47_settings_qris_bottom.png` — Pengaturan QRIS Statis & Rekening Bank
- `48_settings_notif_sound.png`, `48_settings_notif_sound_bottom.png` — Notifikasi Pembayaran & Suara
- `49_settings_printer.png` — Pengaturan Printer Thermal Bluetooth (58mm / 80mm)
- `50_settings_receipt_custom.png`, `50_settings_receipt_custom_bottom.png` — Kustomisasi Tampilan Struk + Live Preview
- `51_settings_whatsapp.png` — Template Pesan WhatsApp
- `52_settings_owner_security.png`, `52_settings_owner_security_bottom.png` — **Keamanan & Kunci Pemilik** + **Kamera Anti-Curang (Selfie Audit Log)**
- `34b_anti_fraud_delete_menu_pin.png` — Otorisasi PIN Pemilik saat Hapus Menu
- `53_audit_log.png` — **Log Aktivitas & Anti-Kecurangan** (catatan permanen transaksi, perubahan produk/harga/stok)

---

## 3. Video Record End-to-End
- File: [`video/qa_e2e_daunpos.mp4`](file:///D:/9%20KANDA/APPS%20Android/daunpos/design/qa-showcase/video/qa_e2e_daunpos.mp4)
- Alur yang terekam: **Login PIN** → **Perpindahan 3 Bisnis** (`Lensa Cerita Studio` → `Daun Mart Minimarket` → `Roti Senja Bakery`) → **Toggle Tampilan List & Thumbnail Grid** → **Tambah Produk ke Keranjang** → **Pembayaran QRIS Dinamis + Verifikasi PIN Pemilik** → **Struk Digital** → **Laporan** → **Pengaturan & Log Aktivitas Anti-Kecurangan**.

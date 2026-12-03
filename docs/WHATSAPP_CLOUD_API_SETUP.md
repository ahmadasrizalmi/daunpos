# Setup WhatsApp Cloud API Resmi (Meta) untuk Auto-Kirim Produk Digital

Alur: DaunPOS (transaksi lunas) → `POST /api/fulfill` di worker `dl.asridigital.com` → worker mengunduh file produk digital → upload ke Meta (`/media`) → kirim template WhatsApp dengan header dokumen ke nomor pelanggan. Token Meta hanya ada di server (secret Cloudflare), tidak pernah di APK.

## 1. Siapkan akun Meta (sekali saja)

1. Buka https://developers.facebook.com → **My Apps → Create App** → pilih use case **WhatsApp / Business** → hubungkan ke Business Portfolio Asri Digital.
2. Di menu **WhatsApp → API Setup** Anda langsung mendapat **nomor tes** + token sementara 24 jam. Nomor tes hanya bisa mengirim ke maks. 5 nomor penerima yang didaftarkan. Pakai untuk gladi malam ini.
3. **Tambah nomor asli** (Add phone number). Nomor tersebut tidak boleh sedang aktif di aplikasi WhatsApp/WA Business di HP. Kalau masih aktif, hapus akunnya dulu dari aplikasi. Verifikasi via SMS/telepon, lalu tunggu review **display name**.
4. Di **WhatsApp Manager → Pengaturan pembayaran**, tambahkan metode pembayaran. Pesan template dari bisnis ditagih per pesan terkirim.
5. Buat token permanen: **Business Settings → Users → System users → Add** (role Admin) → **Assign assets**: app + WhatsApp account (full control) → **Generate token** dengan izin `whatsapp_business_messaging` dan `whatsapp_business_management`, masa berlaku *Never*.
6. Catat **Phone number ID** (bukan nomor HP) dari halaman API Setup.

## 2. Buat template pesan

WhatsApp Manager → **Message templates → Create template**

| Field | Isi |
|---|---|
| Name | `kirim_file_pesanan` |
| Category | Utility (Meta bisa mengubahnya jadi Marketing secara otomatis) |
| Language | Indonesian (`id`) |
| Header | **Document** (upload contoh PDF sebagai sample) |
| Body | `Halo {{1}}, terima kasih sudah berkunjung ke {{2}}. Berikut kami kirimkan {{3}} dalam bentuk file. Silakan simpan agar mudah dibuka kembali.` |
| Footer | `Dikirim otomatis oleh DaunPOS` |

Urutan variabel wajib sama: `{{1}}` nama pelanggan, `{{2}}` nama toko (dari profil toko di DaunPOS), `{{3}}` nama file tanpa ekstensi (mis. "Brosur DaunPOS"). Kalau nama template atau bahasanya lain, ubah `WA_TEMPLATE_NAME` / `WA_TEMPLATE_LANG` di `wrangler.toml`.

## 3. Konfigurasi & deploy worker

```powershell
cd cloudflare-delivery-worker
# isi WA_PHONE_NUMBER_ID di wrangler.toml, lalu:
npx wrangler secret put WA_ACCESS_TOKEN   # tempel System User token
npx wrangler deploy
```

Cek: buka `https://dl.asridigital.com/health` → harus tampil `"whatsapp": { "configured": true, ... }`.

Tes tanpa aplikasi: `https://dl.asridigital.com/admin` → isi API key → kolom **No. WA** → Kirim tes.

## 4. Setting di aplikasi DaunPOS

1. **Pengaturan → Auto-Kirim Produk Digital (BYOK)**: URL `https://dl.asridigital.com/api/fulfill`, API key = `WEBHOOK_API_KEY` worker, aktifkan switch utama dan **Kirim juga via WhatsApp (API Resmi Meta)**. Tekan **Tes Koneksi**: harus muncul "WhatsApp API siap".
2. **Produk → Tambah/Ubah produk** (mis. "Free Cookies"): aktifkan **Produk Digital / Bonus File** → **Pilih File dari HP** (PDF brosur, maks. 20 MB, tersimpan di server) atau tempel link Google Drive yang dibagikan "Siapa saja yang memiliki link".
3. Saat checkout, isi **No. WhatsApp** dan/atau **Email** pelanggan. Status kirim tampil di kartu pengaturan BYOK ("Email ✓ · WhatsApp ✓").

## Catatan penting

- Dokumen WhatsApp hanya menerima PDF, TXT, dan file Office. File gambar/APK/ZIP tetap terkirim lewat email (link download), tetapi ditolak di WhatsApp.
- Maks. 3 file per transaksi dikirim ke WhatsApp.
- Business portfolio baru dibatasi 250 penerima unik per 24 jam untuk pesan yang dimulai bisnis. Cukup untuk pameran; naik otomatis setelah verifikasi bisnis.
- Kalau nomor asli/template belum disetujui saat pameran: matikan switch WhatsApp, email tetap berjalan.
- Worker plan gratis membatasi waktu CPU per request. Untuk file PDF besar (>5 MB) sebaiknya worker di plan berbayar atau kecilkan ukuran brosur.

Referensi: [Template media header](https://developers.facebook.com/documentation/business-messaging/whatsapp/templates/template-media/), [Messaging limits](https://developers.facebook.com/documentation/business-messaging/whatsapp/messaging-limits), [Pricing per message](https://developers.facebook.com/docs/whatsapp/pricing/updates-to-pricing).

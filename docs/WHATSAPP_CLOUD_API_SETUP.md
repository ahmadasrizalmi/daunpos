# WhatsApp Cloud API, Produk Digital, Hasil Jasa & Lisensi APK

Status per v2.13.0. Semua kredensial Meta dan kunci lisensi disimpan sebagai secret Cloudflare, tidak pernah di APK atau repo.

## Konfigurasi yang sudah terpasang

| Item | Nilai |
|---|---|
| Business portfolio | Asri Digital (`142318108590166`) |
| Meta app | asridigital (`1689905178902450`) |
| WhatsApp Business Account | Asri Digital (`2066903433874729`) |
| Nomor pengirim | +62 858-0412-2202, Phone number ID `1401487333058938` |
| System user | Asri Bot (Employee), token tanpa kedaluwarsa, izin `whatsapp_business_messaging` + `whatsapp_business_management` |
| Worker | `dl.asridigital.com` (secret `WA_ACCESS_TOKEN`, `LICENSE_PRIVATE_JWK`) |

Token bisa dicabut kapan saja: Business Settings → System users → Asri Bot → Revoke tokens. Setelah membuat token baru: `npx wrangler secret put WA_ACCESS_TOKEN`.

## Template pesan

| Template | Lampiran | Dipakai untuk |
|---|---|---|
| `kirim_file_pesanan` | PDF | Produk F&B/Retail dengan file PDF |
| `kirim_gambar_pesanan` | JPG/PNG (maks. 5 MB) | Produk F&B/Retail dengan file gambar |
| `hasil_jasa_link` | tanpa lampiran | Jasa: link Google Drive hasil pekerjaan |

Variabel produk: `{{1}}` nama pelanggan, `{{2}}` nama toko, `{{3}}` nama file.
Variabel jasa: `{{1}}` nama pelanggan, `{{2}}` nama layanan, `{{3}}` nama toko, `{{4}}` link + catatan + sisa pembayaran.

Cek status persetujuan: WhatsApp Manager → Message templates. Pesan baru bisa terkirim setelah status **Approved**.

## Wajib diisi pemilik akun

- **Metode pembayaran** di WhatsApp Manager → Payment settings. Tanpa ini pesan template dari bisnis tidak terkirim.

## Cara pakai di aplikasi

1. **Pengaturan → Auto-Kirim Produk Digital**: URL `https://dl.asridigital.com/api/fulfill`, API key = `WEBHOOK_API_KEY`, aktifkan switch utama dan **Kirim juga via WhatsApp**. Tekan **Tes Koneksi**.
2. **F&B / Retail**: di form produk aktifkan **Produk Digital / Bonus File**, pilih PDF/JPG/PNG dari HP atau tempel link Google Drive. File terkirim otomatis saat transaksi lunas ke No. WA / email yang diisi di pembayaran.
3. **Jasa**: buka detail invoice (status Dikerjakan/Selesai) → **Kirim hasil ke pelanggan** → tempel link folder Google Drive (dibagikan "Siapa saja yang memiliki link") + catatan. Bila belum lunas, sisa pembayaran bisa disebutkan otomatis. Status order menjadi Selesai dan waktu kirim tercatat.

## Lisensi APK (sementara, sebelum rilis Play Store)

- Buat kode di `https://dl.asridigital.com/admin` → **Lisensi APK DaunPOS** (nama pembeli, paket, maks. HP).
- Pembeli memasukkan kode saat pertama membuka aplikasi (perlu internet sekali). Kode terikat ke HP tersebut.
- Token lisensi berlaku 30 hari dan diperbarui otomatis saat online. **Reset HP** untuk pindah perangkat, **Nonaktifkan** untuk mencabut.
- Build untuk Play Store tanpa layar lisensi: `./gradlew assembleRelease -PdaunposPlayBuild=true`.

## Batasan

- Business portfolio yang belum diverifikasi: maks. 250 penerima unik per 24 jam untuk pesan dari bisnis.
- Dokumen WhatsApp: PDF/Office. Gambar: JPG/PNG maks. 5 MB.
- Lisensi APK mencegah berbagi APK biasa, tetapi tidak mencegah orang yang membongkar APK secara sengaja.

Referensi: [Template media header](https://developers.facebook.com/documentation/business-messaging/whatsapp/templates/template-media/), [Messaging limits](https://developers.facebook.com/documentation/business-messaging/whatsapp/messaging-limits), [Pricing per message](https://developers.facebook.com/docs/whatsapp/pricing/updates-to-pricing).

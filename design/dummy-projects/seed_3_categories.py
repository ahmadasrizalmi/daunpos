import json
import os
import shutil
import sqlite3
import time
from datetime import datetime, timedelta
import xml.sax.saxutils as saxutils

BASE_DIR = r"D:\9 KANDA\APPS Android\daunpos\dummy-projects"
TMP_DIR = os.path.join(BASE_DIR, "_seed_tmp")
TEMPLATE_DB = os.path.join(TMP_DIR, "template_v9.db")
IMG_PREFIX = "file:///data/data/com.daunpos.app/files/demo_images/"

# Valid EMVCo static QRIS with genuine CRC16 checksum (from QrisConverter.DEMO_SAMPLE_STATIC_QRIS)
VALID_STATIC_QRIS = (
    "00020101021126570011ID.DANA.WWW011893600915302195026202090219502620303UMI"
    "51440014ID.CO.QRIS.WWW0215ID10200219502620303UMI5204581253033605802ID"
    "5918DAUNPOS CAFE RESTO6007BANDUNG61054011562070703A016304F0D1"
)

NOW_MS = int(time.time() * 1000)
DAY_MS = 86400 * 1000

def copy_template(out_path):
    # Ensure WAL is merged into template_v9.db first
    tconn = sqlite3.connect(TEMPLATE_DB)
    tconn.execute("PRAGMA wal_checkpoint(TRUNCATE)")
    tconn.close()
    shutil.copyfile(TEMPLATE_DB, out_path)
    conn = sqlite3.connect(out_path)
    cur = conn.cursor()
    # Keep existing user/staff/pin from template so PIN 2580 keeps working!
    cur.execute("DELETE FROM products")
    cur.execute("DELETE FROM transactions")
    cur.execute("DELETE FROM service_payments")
    cur.execute("DELETE FROM service_orders")
    cur.execute("DELETE FROM store_profile")
    conn.commit()
    return conn

def seed_kuliner():
    out = os.path.join(TMP_DIR, "daunpos_business_demokuliner.db")
    conn = copy_template(out)
    cur = conn.cursor()
    cur.execute("""
        INSERT INTO store_profile (
            id, storeName, businessType, address, phoneNumber, logoUri, taxPercentage,
            staticQrisRaw, merchantNmid, isMultiUserEnabled, isAutoVerificationEnabled,
            isOnboardingCompleted, bankName, bankAccountNumber, bankAccountHolder,
            receiptPaperWidth, receiptAutoPrint, receiptShowLogo, receiptTaxPercentage,
            receiptHeaderLinesJson, receiptFooterText
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, (
        1, "Kopi & Dapur Daun", "FNB",
        "Jl. Kaliurang KM 6,5 No. 18, Sleman, Yogyakarta", "081234567890",
        "/data/data/com.daunpos.app/files/demo_images/store-logo.jpg", 10,
        VALID_STATIC_QRIS, "ID1020021950262", 0, 1, 1,
        "BSI (Bank Syariah Indonesia)", "7198234567", "Ahmad Asri Zalmi",
        58, 1, 1, 10,
        json.dumps(["KOPI & DAPUR DAUN", "Jl. Kaliurang KM 6,5 Yogyakarta", "IG: @kopidapurdaun · 0812-3456-7890"]),
        "Terima kasih sudah mampir! Nikmati kopi hangat setiap hari."
    ))

    products = [
        ("fnb_01", "Es Kopi Susu Gula Aren", "Kopi Signature", 22000, 9500, 1, 50, "KDD-001", 0, "☕", 0xFF2F7D32, IMG_PREFIX + "fnb-kopi-aren.jpg", "Espresso house blend & gula aren organik", "cup"),
        ("fnb_02", "Matcha Oat Latte", "Non-Kopi", 28000, 12000, 1, 40, "KDD-002", 0, "🍵", 0xFF58AE3A, IMG_PREFIX + "fnb-matcha-latte.jpg", "Uji Matcha ceremonial & oat milk", "cup"),
        ("fnb_03", "Spageti Aglio Olio Beef", "Makanan Utama", 36000, 16500, 1, 30, "KDD-003", 0, "🍝", 0xFFD97706, IMG_PREFIX + "fnb-spageti.jpg", "Pasta al dente dengan smoked beef & herbs", "porsi"),
        ("fnb_04", "Butter Croissant", "Pastry", 18000, 8000, 1, 25, "KDD-004", 0, "🥐", 0xFFB45309, IMG_PREFIX + "fnb-croissant.jpg", "Croissant flaky renyah dipanggang segar", "pcs"),
        ("fnb_05", "Cappuccino Hot", "Kopi Signature", 24000, 9000, 1, 45, "KDD-005", 0, "☕", 0xFF3E6B48, IMG_PREFIX + "fnb-kopi-aren.jpg", "Double ristretto dengan microfoam lembut", "cup"),
        ("fnb_06", "Pasta Carbonara Creamy", "Makanan Utama", 38000, 17500, 1, 20, "KDD-006", 0, "🍝", 0xFFCA8A04, IMG_PREFIX + "fnb-spageti.jpg", "Saus krim parmesan & smoked beef", "porsi"),
    ]
    cur.executemany("""
        INSERT INTO products (id, name, category, price, costPrice, available, stock, barcodeSku, durationMinutes, emoji, colorHex, imageUrl, description, unitLabel)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, products)

    txs = [
        ("#INV-0001", NOW_MS - 3600*1000*1, json.dumps([
            {"product":{"id":"fnb_01","name":"Es Kopi Susu Gula Aren","category":"Kopi Signature","price":22000,"available":True,"emoji":"☕","colorHex":4281302322},"quantity":2,"note":"Less sugar"},
            {"product":{"id":"fnb_03","name":"Spageti Aglio Olio Beef","category":"Makanan Utama","price":36000,"available":True,"emoji":"🍝","colorHex":4292441862},"quantity":1,"note":"Pedas sedang"}
        ]), 80000, 0, 8000, 88000, "QRIS", None, None, "SUKSES", "", "Meja 03", "Rina Kartika", "081298765432", "rina@mail.com"),
        ("#INV-0002", NOW_MS - 3600*1000*2, json.dumps([
            {"product":{"id":"fnb_02","name":"Matcha Oat Latte","category":"Non-Kopi","price":28000,"available":True,"emoji":"🍵","colorHex":4283993658},"quantity":2,"note":""},
            {"product":{"id":"fnb_04","name":"Butter Croissant","category":"Pastry","price":18000,"available":True,"emoji":"🥐","colorHex":4290007817},"quantity":2,"note":"Hangatkan"}
        ]), 92000, 0, 9200, 101200, "TUNAI", 110000, 8800, "SUKSES", "", "Meja 01", "Dimas Pratama", "085611223344", ""),
        ("#INV-0003", NOW_MS - 3600*1000*4, json.dumps([
            {"product":{"id":"fnb_01","name":"Es Kopi Susu Gula Aren","category":"Kopi Signature","price":22000,"available":True,"emoji":"☕","colorHex":4281302322},"quantity":3,"note":""}
        ]), 66000, 0, 6600, 72600, "QRIS", None, None, "SUKSES", "", "Take Away", "Nadia Putri", "081355667788", "nadia@mail.com"),
        ("#INV-0004", NOW_MS - DAY_MS, json.dumps([
            {"product":{"id":"fnb_06","name":"Pasta Carbonara Creamy","category":"Makanan Utama","price":38000,"available":True,"emoji":"🍝","colorHex":4291463684},"quantity":2,"note":""},
            {"product":{"id":"fnb_01","name":"Es Kopi Susu Gula Aren","category":"Kopi Signature","price":22000,"available":True,"emoji":"☕","colorHex":4281302322},"quantity":2,"note":""}
        ]), 120000, 0, 12000, 132000, "TRANSFER", None, None, "SUKSES", "", "Meja VIP", "Budi Santoso", "081233445566", ""),
    ]
    cur.executemany("""
        INSERT INTO transactions (id, dateTime, itemsJson, subtotal, discount, tax, total, paymentMethod, cashReceived, change, status, note, tableNumber, customerName, customerPhone, customerEmail)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, txs)
    conn.commit()
    conn.close()
    return out

def seed_retail():
    out = os.path.join(TMP_DIR, "daunpos_business_demoretail.db")
    conn = copy_template(out)
    cur = conn.cursor()
    cur.execute("""
        INSERT INTO store_profile (
            id, storeName, businessType, address, phoneNumber, logoUri, taxPercentage,
            staticQrisRaw, merchantNmid, isMultiUserEnabled, isAutoVerificationEnabled,
            isOnboardingCompleted, bankName, bankAccountNumber, bankAccountHolder,
            receiptPaperWidth, receiptAutoPrint, receiptShowLogo, receiptTaxPercentage,
            receiptHeaderLinesJson, receiptFooterText
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, (
        1, "Asri Mart Retail & Grosir", "RETAIL",
        "Jl. Ringroad Utara No. 88, Depok, Sleman, Yogyakarta", "081398765432",
        "/data/data/com.daunpos.app/files/demo_images/store-logo.jpg", 0,
        VALID_STATIC_QRIS, "ID1020021950262", 0, 1, 1,
        "BCA", "4560918273", "Ahmad Asri Zalmi",
        58, 1, 1, 0,
        json.dumps(["ASRI MART RETAIL & GROSIR", "Jl. Ringroad Utara No. 88 Yogyakarta", "WA: 0813-9876-5432 · Grosir & Member"]),
        "Barang yang sudah dibeli dapat ditukar maks. 2 hari dengan struk."
    ))

    products = [
        ("ret_01", "Kopi Bubuk Robusta 250g", "Minuman", 38000, 27000, 1, 48, "8991002100011", 0, "☕", 0xFF2F7D32, IMG_PREFIX + "retail-kopi-bubuk.jpg", "Kopi robusta roasting medium EAN-13", "pack"),
        ("ret_02", "Minyak Goreng Premium 2L", "Sembako", 36500, 32000, 1, 64, "8991002100028", 0, "🧴", 0xFFD97706, IMG_PREFIX + "retail-minyak-goreng.jpg", "Minyak goreng pouch 2 liter", "pouch"),
        ("ret_03", "Beras Pandan Wangi 5kg", "Sembako", 78000, 68500, 1, 25, "8991002100035", 0, "🌾", 0xFF58AE3A, IMG_PREFIX + "retail-beras.jpg", "Beras pulen wangi kualitas super", "sak"),
        ("ret_04", "Susu UHT Full Cream 1L", "Minuman", 19500, 15800, 1, 80, "8991002100042", 0, "🥛", 0xFF0284C7, IMG_PREFIX + "retail-susu-uht.jpg", "Susu UHT 1 liter (Promo Beli 3 Gratis 1)", "kotak"),
        ("ret_05", "Paket Kopi + Susu Hemat", "Bundling", 55000, 42800, 1, 30, "8991002100059", 0, "🎁", 0xFF15803D, IMG_PREFIX + "retail-kopi-bubuk.jpg", "Paket spesial sarapan keluarga", "paket"),
        ("ret_06", "Beras + Minyak Hemat", "Bundling", 110000, 100500, 1, 18, "8991002100066", 0, "🛒", 0xFF166534, IMG_PREFIX + "retail-beras.jpg", "Paket sembako favorit member", "paket"),
    ]
    cur.executemany("""
        INSERT INTO products (id, name, category, price, costPrice, available, stock, barcodeSku, durationMinutes, emoji, colorHex, imageUrl, description, unitLabel)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, products)

    txs = [
        ("#INV-0001", NOW_MS - 3600*1000*1, json.dumps([
            {"product":{"id":"ret_01","name":"Kopi Bubuk Robusta 250g","category":"Minuman","price":38000,"available":True,"emoji":"☕","colorHex":4281302322},"quantity":2,"note":""},
            {"product":{"id":"ret_04","name":"Susu UHT Full Cream 1L","category":"Minuman","price":19500,"available":True,"emoji":"🥛","colorHex":4278355143},"quantity":3,"note":""}
        ]), 134500, 13450, 0, 121050, "QRIS", None, None, "SUKSES", "Promo Diskon Member 10%", "Member", "Budi Santoso", "081234567800", "budi@mail.com"),
        ("#INV-0002", NOW_MS - 3600*1000*3, json.dumps([
            {"product":{"id":"ret_02","name":"Minyak Goreng Premium 2L","category":"Sembako","price":36500,"available":True,"emoji":"🧴","colorHex":4292441862},"quantity":4,"note":""},
            {"product":{"id":"ret_03","name":"Beras Pandan Wangi 5kg","category":"Sembako","price":78000,"available":True,"emoji":"🌾","colorHex":4283993658},"quantity":2,"note":""}
        ]), 302000, 22000, 0, 280000, "TRANSFER", None, None, "SUKSES", "Harga Grosir Sembako", "Grosir", "Toko Makmur", "081399887766", ""),
    ]
    cur.executemany("""
        INSERT INTO transactions (id, dateTime, itemsJson, subtotal, discount, tax, total, paymentMethod, cashReceived, change, status, note, tableNumber, customerName, customerPhone, customerEmail)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, txs)
    conn.commit()
    conn.close()
    return out

def seed_jasa():
    out = os.path.join(TMP_DIR, "daunpos_business_demojasa.db")
    conn = copy_template(out)
    cur = conn.cursor()
    cur.execute("""
        INSERT INTO store_profile (
            id, storeName, businessType, address, phoneNumber, logoUri, taxPercentage,
            staticQrisRaw, merchantNmid, isMultiUserEnabled, isAutoVerificationEnabled,
            isOnboardingCompleted, bankName, bankAccountNumber, bankAccountHolder,
            receiptPaperWidth, receiptAutoPrint, receiptShowLogo, receiptTaxPercentage,
            receiptHeaderLinesJson, receiptFooterText
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, (
        1, "Asri Service & Digital Studio", "SERVICE",
        "Jl. Palagan Tentara Pelajar No. 42, Sleman, Yogyakarta", "081122334455",
        "/data/data/com.daunpos.app/files/demo_images/store-logo.jpg", 0,
        VALID_STATIC_QRIS, "ID1020021950262", 0, 1, 1,
        "BSI (Bank Syariah Indonesia)", "7198234567", "Ahmad Asri Zalmi",
        58, 0, 1, 0,
        json.dumps(["ASRI SERVICE STUDIO", "Jl. Palagan No. 42 Yogyakarta", "asridigital.com/daunpos · 0811-2233-4455"]),
        "Garansi layanan 14 hari. Simpan invoice PDF ini sebagai bukti resmi."
    ))

    products = [
        ("srv_01", "Cuci AC Split + Cek Freon", "Perawatan AC", 85000, 25000, 1, 0, "SRV-AC01", 60, "❄️", 0xFF0284C7, IMG_PREFIX + "jasa-cuci-ac.jpg", "Pembersihan indoor/outdoor & cek freon", "unit"),
        ("srv_02", "Deep Cleaning Sofa 3 Seat", "Home Cleaning", 240000, 60000, 1, 0, "SRV-CL02", 90, "🛋️", 0xFF2F7D32, IMG_PREFIX + "jasa-cuci-sofa.jpg", "Vakum tungau & cuci basah antibakteri", "paket"),
        ("srv_03", "Landing Page UMKM Pro", "Layanan Digital", 1500000, 400000, 1, 0, "SRV-DG03", 240, "💻", 0xFF15803D, IMG_PREFIX + "jasa-landing-page.jpg", "Website bisnis cepat + tombol WA Order", "proyek"),
        ("srv_04", "Instalasi CCTV 4 Channel", "Teknisi", 650000, 180000, 1, 0, "SRV-IN04", 180, "📹", 0xFF475569, IMG_PREFIX + "jasa-cctv.jpg", "Pemasangan rapi + pantau di HP", "paket"),
    ]
    cur.executemany("""
        INSERT INTO products (id, name, category, price, costPrice, available, stock, barcodeSku, durationMinutes, emoji, colorHex, imageUrl, description, unitLabel)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, products)

    now_dt = datetime.now().replace(hour=10, minute=0, second=0, microsecond=0)
    def day_ms(offset_days, hour=10):
        return int((now_dt + timedelta(days=offset_days)).replace(hour=hour).timestamp() * 1000)

    orders = [
        ("INV-SRV-001", NOW_MS - 3600*1000*4, "Ibu Ratna Wijaya", "081277889900", "ratna@mail.com",
         json.dumps([{"productId":"srv_01","name":"Cuci AC Split + Cek Freon","price":85000,"qty":3,"note":"Lantai 2"}]),
         255000, 0, 0, 255000, "3 unit AC kamar utama & ruang tamu", "IN_PROGRESS",
         day_ms(0, 10), 0xFF1565C0, "Repeat Order", "https://maps.google.com/?q=-7.7470,110.3695"),
        ("INV-SRV-002", NOW_MS - 3600*1000*2, "CV Maju Bersama", "081344556677", "halo@majubersama.id",
         json.dumps([{"productId":"srv_03","name":"Landing Page UMKM Pro","price":1500000,"qty":1,"note":"DP 50% disetujui"}]),
         1500000, 100000, 0, 1400000, "Brief desain & domain asridigital", "PENDING",
         day_ms(0, 14), 0xFFF9A825, "Pelanggan Baru", "https://maps.google.com/?q=-7.7828,110.3670"),
        ("INV-SRV-003", NOW_MS - DAY_MS, "Klinik Sehat Sentosa", "081199887700", "admin@kliniksehat.id",
         json.dumps([{"productId":"srv_04","name":"Instalasi CCTV 4 Channel","price":650000,"qty":1,"note":"Area resepsionis & parkir"}]),
         650000, 0, 0, 650000, "Pemasangan kamera dome 4 titik", "IN_PROGRESS",
         day_ms(2, 9), 0xFFD32F2F, "VIP / Urgent", "https://maps.google.com/?q=-7.7610,110.3785"),
        ("INV-SRV-004", NOW_MS - 2*DAY_MS, "Bapak Hendra Kusuma", "085766554433", "",
         json.dumps([{"productId":"srv_02","name":"Deep Cleaning Sofa 3 Seat","price":240000,"qty":2,"note":"Sofa ruang keluarga"}]),
         480000, 0, 0, 480000, "Kering dalam 3 jam", "DONE",
         day_ms(-1, 13), 0xFF2F7D32, "Selesai", "https://maps.google.com/?q=-7.7956,110.3695"),
    ]
    cur.executemany("""
        INSERT INTO service_orders (id, createdAt, customerName, customerPhone, customerEmail, itemsJson, subtotal, discount, tax, total, note, workStatus, scheduledAt, labelColorHex, labelName, locationMapUrl)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, orders)

    payments = [
        ("PAY-001", "INV-SRV-001", NOW_MS - 3600*1000*3, 255000, "QRIS", "FULL", None, None, "Lunas QRIS BSI"),
        ("PAY-002", "INV-SRV-002", NOW_MS - 3600*1000*1, 700000, "TRANSFER", "DP", None, None, "DP 50% Kickoff"),
        ("PAY-003", "INV-SRV-003", NOW_MS - DAY_MS, 300000, "QRIS", "DP", None, None, "DP Pemasangan"),
        ("PAY-004", "INV-SRV-004", NOW_MS - 2*DAY_MS, 480000, "TUNAI", "FULL", 500000, 20000, "Lunas di lokasi"),
    ]
    cur.executemany("""
        INSERT INTO service_payments (id, invoiceId, paidAt, amount, paymentMethod, paymentKind, cashReceived, changeAmount, note)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
    """, payments)
    conn.commit()
    conn.close()
    return out

def write_prefs(active_id="demokuliner"):
    workspaces = [
        {"id": "demokuliner", "storeName": "Kopi & Dapur Daun", "category": "FNB", "createdAt": NOW_MS - 3000},
        {"id": "demoretail", "storeName": "Asri Mart Retail & Grosir", "category": "RETAIL", "createdAt": NOW_MS - 2000},
        {"id": "demojasa", "storeName": "Asri Service & Digital Studio", "category": "SERVICE", "createdAt": NOW_MS - 1000},
    ]
    promos = [
        {
            "id": "PRM-MEM10", "name": "Diskon Member 10%", "type": "PERCENT_DISCOUNT", "isActive": True,
            "targetCustomerTier": "Member", "targetProductId": "", "targetProductName": "",
            "discountPercent": 10, "discountAmount": 0, "minSpend": 50000,
            "requiredQty": 1, "rewardName": "", "rewardQty": 1, "bundleItems": [], "bundlePrice": 0
        },
        {
            "id": "PRM-BNDL1", "name": "Paket Kopi + Susu Rp50rb", "type": "BUNDLE_PRICE", "isActive": True,
            "targetCustomerTier": "Semua", "targetProductId": "", "targetProductName": "",
            "discountPercent": 0, "discountAmount": 0, "minSpend": 0,
            "requiredQty": 1, "rewardName": "", "rewardQty": 1,
            "bundleItems": [
                {"productId": "ret_01", "productName": "Kopi Bubuk Robusta 250g", "quantity": 1},
                {"productId": "ret_04", "productName": "Susu UHT Full Cream 1L", "quantity": 1}
            ],
            "bundlePrice": 50000
        },
        {
            "id": "PRM-B3G1", "name": "Beli 3 Susu UHT Gratis 1", "type": "BUY_X_GET_Y", "isActive": True,
            "targetCustomerTier": "Semua", "targetProductId": "ret_04", "targetProductName": "Susu UHT Full Cream 1L",
            "discountPercent": 0, "discountAmount": 0, "minSpend": 0,
            "requiredQty": 3, "rewardName": "Susu UHT 250ml Gratis", "rewardQty": 1, "bundleItems": [], "bundlePrice": 0
        },
    ]
    tables = ["Take Away", "Meja 01", "Meja 02", "Meja 03", "Outdoor 01", "Meja VIP"]
    tiers = ["Pelanggan Umum", "Member", "Reseller", "Grosir"]
    wa_tpl = "Halo Kak {nama},\n\nTerima kasih sudah berbelanja di {toko} senilai {total} ({metode}). Berikut terlampir struk digital (PDF) pesanan Anda.\nNo. Struk: {invoice}"

    def esc(s): return saxutils.escape(s)

    xml = f"""<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <string name="business_workspaces">{esc(json.dumps(workspaces))}</string>
    <string name="active_business_id">{esc(active_id)}</string>
    <boolean name="universal_notif_mode" value="true" />
    <boolean name="audio_notif_enabled" value="true" />
    <boolean name="fnb_track_stock_demokuliner" value="false" />
    <string name="fnb_tables_demokuliner">{esc(json.dumps(tables))}</string>
    <string name="retail_tiers_demoretail">{esc(json.dumps(tiers))}</string>
    <string name="promo_rules_demoretail">{esc(json.dumps(promos))}</string>
    <string name="wa_template_demokuliner">{esc(wa_tpl)}</string>
    <string name="wa_template_demoretail">{esc(wa_tpl)}</string>
    <string name="wa_template_demojasa">{esc(wa_tpl)}</string>
    <int name="next_invoice_demokuliner" value="5" />
    <int name="next_invoice_demoretail" value="3" />
    <int name="next_invoice_demojasa" value="5" />
    <boolean name="printer_connected" value="true" />
    <string name="printer_name">RPP02N Thermal 58mm</string>
    <string name="printer_address">DC:0D:30:88:4A:12</string>
    <string name="printer_scan_type">Bluetooth</string>
</map>
"""
    out = os.path.join(TMP_DIR, f"prefs_{active_id}.xml")
    with open(out, "w", encoding="utf-8") as f:
        f.write(xml)
    return out

if __name__ == "__main__":
    print("Seeding 3 category databases...")
    print("Kuliner:", seed_kuliner())
    print("Retail :", seed_retail())
    print("Jasa   :", seed_jasa())
    for bid in ("demokuliner", "demoretail", "demojasa"):
        print("Prefs  :", write_prefs(bid))
    print("DONE!")

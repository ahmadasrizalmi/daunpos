"""
DaunPOS — Generator Katalog Barcode Indonesia Offline (catalog/id_barcode_catalog.tsv.gz)

Mengambil produk-produk populer Indonesia (EAN-13 awalan 899 & merk populer Indonesia)
dari Open Food Facts Search-a-licious API publik, lalu menyimpannya ke format TSV terkompresi
(.tsv.gz) untuk di-host di GitHub agar tombol "Unduh Katalog Offline" di Daun POS langsung bekerja.

Cara pakai:
    python scripts/build_id_barcode_catalog.py --out catalog/id_barcode_catalog.tsv.gz
"""

import argparse
import gzip
import json
import time
import urllib.parse
import urllib.request
from pathlib import Path

SEARCH_URL = "https://search.openfoodfacts.org/search?q={q}&page_size=100&page=1"
HEADERS = {"User-Agent": "DaunPOS-CatalogBuilder/2.10 (https://asridigital.com/daunpos)"}

INDONESIA_QUERIES = [
    "indomie", "mie sedaap", "pop mie", "sari roti", "ultra milk", "indomilk",
    "frisian flag", "bear brand", "milo", "dancow", "yakult", "cimory",
    "teh botol sosro", "teh pucuk", "floridina", "pocari sweat", "aqua",
    "le minerale", "kapal api", "good day", "torabika", "luwak white koffiee",
    "kopiko", "energen", "sariwangi", "bango", "kecap abc", "saus abc",
    "sambal indofood", "royco", "masako", "bimoli", "filma", "sania",
    "chitato", "lays", "qtela", "tango", "nabati", "beng beng", "silverqueen",
    "roma", "biskuat", "oreo", "chocolatos", "gery", "khong guan", "nissin",
    "buavita", "hydro coco", "you c1000", "mizone", "sprite", "fanta", "coca cola",
    "lifebuoy", "pepsodent", "rinso", "sunlight", "mama lemon", "molto",
    "indonesia",
]

# Seed produk ritel & F&B Indonesia paling sering discan (verifikasi EAN-13 valid)
CURATED_SEED = [
    ("8992761136024", "Indomie Goreng Original 85g", "Indofood", "Makanan Instan", "pcs"),
    ("8992761136031", "Indomie Rasa Ayam Bawang 69g", "Indofood", "Makanan Instan", "pcs"),
    ("8992761136017", "Indomie Rasa Soto Mie 70g", "Indofood", "Makanan Instan", "pcs"),
    ("8998866200578", "Mie Sedaap Goreng 90g", "Wings Food", "Makanan Instan", "pcs"),
    ("8999999036812", "Teh Botol Sosro Kotak 250ml", "Sosro", "Minuman", "pcs"),
    ("8996001600269", "Teh Pucuk Harum 350ml", "Mayora", "Minuman", "botol"),
    ("8996001600375", "Le Minerale 600ml", "Mayora", "Minuman", "botol"),
    ("8886008101053", "Aqua Air Mineral 600ml", "Danone Aqua", "Minuman", "botol"),
    ("8998009010101", "Ultra Milk Full Cream 250ml", "Ultra Jaya", "Minuman", "pcs"),
    ("8998009010118", "Ultra Milk Cokelat 250ml", "Ultra Jaya", "Minuman", "pcs"),
    ("8992696404441", "Bear Brand Susu Steril 189ml", "Nestle", "Minuman", "pcs"),
    ("8997035601018", "Pocari Sweat 500ml", "Otsuka", "Minuman", "botol"),
    ("8991002101203", "Kapal Api Special 165g", "Kapal Api", "Kopi & Teh", "pcs"),
    ("8996001410219", "Beng-Beng Wafer Cokelat 25g", "Mayora", "Snack", "pcs"),
    ("8991001100016", "SilverQueen Chunky Bar Cashew 95g", "Ceres", "Snack", "pcs"),
    ("8992772110013", "Sari Roti Tawar Kupas", "Sari Roti", "Bakery", "pcs"),
    ("8999999002497", "Kecap Manis Bango 220ml", "Unilever", "Bumbu Dapur", "pcs"),
    ("8991102221016", "Minyak Goreng Bimoli 1L", "Bimoli", "Sembako", "pcs"),
]


def clean_tsv(value: str) -> str:
    return " ".join((value or "").replace("\t", " ").replace("\r", " ").replace("\n", " ").split()).strip()


def infer_unit(quantity: str) -> str:
    q = (quantity or "").lower()
    if "ml" in q or "liter" in q:
        return "botol"
    if "pack" in q or "pak" in q:
        return "pack"
    if "box" in q or "dus" in q:
        return "box"
    return "pcs"


def build_catalog(out_path: Path):
    seen: dict[str, tuple[str, str, str, str]] = {}
    for code, name, brand, cat, unit in CURATED_SEED:
        seen[code] = (name, brand, cat, unit)

    for idx, q in enumerate(INDONESIA_QUERIES, 1):
        url = SEARCH_URL.format(q=urllib.parse.quote(q))
        req = urllib.request.Request(url, headers=HEADERS)
        try:
            with urllib.request.urlopen(req, timeout=15) as resp:
                data = json.loads(resp.read().decode("utf-8"))
        except Exception as e:
            print(f"[WARN] Query '{q}' gagal: {e}")
            continue

        for p in data.get("hits", []):
            code = clean_tsv(str(p.get("code", ""))).replace(" ", "")
            if len(code) < 8 or not code.isdigit():
                continue
            name = clean_tsv(str(p.get("product_name") or ""))
            if not name:
                continue
            qty = clean_tsv(str(p.get("quantity") or ""))
            if qty and qty.lower() not in name.lower():
                name = f"{name} {qty}"[:80]
            raw_brands = p.get("brands") or ""
            if isinstance(raw_brands, list):
                raw_brands = raw_brands[0] if raw_brands else ""
            brand = clean_tsv(str(raw_brands).split(",")[0])
            raw_cats = p.get("categories_tags") or p.get("categories") or ""
            if isinstance(raw_cats, list):
                raw_cats = raw_cats[0] if raw_cats else ""
            category = clean_tsv(str(raw_cats).split(",")[0].split(":")[-1].replace("-", " ")).title()[:36]
            unit = infer_unit(qty)
            if code not in seen:
                seen[code] = (name, brand, category, unit)

        if idx % 10 == 0 or idx == len(INDONESIA_QUERIES):
            print(f"Progress {idx}/{len(INDONESIA_QUERIES)} queries: total unik = {len(seen)}")
        time.sleep(0.15)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    with gzip.open(out_path, "wt", encoding="utf-8", newline="\n") as gz:
        gz.write("barcode\tname\tbrand\tcategory\tunit\n")
        for code, (name, brand, category, unit) in sorted(seen.items()):
            gz.write(f"{code}\t{name}\t{brand}\t{category}\t{unit}\n")

    size_kb = out_path.stat().st_size / 1024.0
    print(f"SELESAI: {len(seen)} produk Indonesia ditulis ke {out_path} ({size_kb:.1f} KB)")


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--out", type=Path, default=Path("catalog/id_barcode_catalog.tsv.gz"))
    args = parser.parse_args()
    build_catalog(args.out)

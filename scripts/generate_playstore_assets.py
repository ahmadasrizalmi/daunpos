"""
Generate Google Play Store Graphic Assets for Daun POS:
- release/playstore_assets/app_icon_512x512.png
- release/playstore_assets/feature_graphic_1024x500.png
- release/playstore_assets/screenshot_01_onboarding.png .. screenshot_04_barcode.png
"""

from pathlib import Path
from PIL import Image
from playwright.sync_api import sync_playwright

ROOT = Path(r"D:\9 KANDA\APPS Android\daunpos")
OUT_DIR = ROOT / "release" / "playstore_assets"
ICON_SRC = ROOT / "app" / "src" / "main" / "res" / "mipmap-xxxhdpi" / "daunpos_logo.png"


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    # 1. App Icon 512x512 PNG
    if ICON_SRC.exists():
        img = Image.open(ICON_SRC).convert("RGBA")
        icon_512 = img.resize((512, 512), Image.Resampling.LANCZOS)
        icon_512.save(OUT_DIR / "app_icon_512x512.png", "PNG")
        print("Saved: app_icon_512x512.png")

    # 2. Feature Graphic 1024x500 PNG (Daun POS Brand Gradient)
    html = """<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@500;600;700&family=Plus+Jakarta+Sans:wght@700;800&display=swap" rel="stylesheet"/>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body {
    width: 1024px; height: 500px; overflow: hidden;
    background: linear-gradient(135deg, #2F7D32 0%, #226026 55%, #18471B 100%);
    font-family: 'Inter', sans-serif;
    color: #FFFFFF;
    display: flex;
    align-items: center;
    justify-content: space-between;
    padding: 46px 56px;
    position: relative;
  }
  .glow {
    position: absolute; right: -80px; top: -80px;
    width: 480px; height: 480px; border-radius: 50%;
    background: radial-gradient(circle, rgba(155,212,73,0.30) 0%, rgba(155,212,73,0) 70%);
  }
  .left { width: 610px; z-index: 2; display: flex; flex-direction: column; gap: 16px; }
  .badge {
    display: inline-flex; align-items: center; gap: 8px;
    background: rgba(255,255,255,0.14); border: 1px solid rgba(255,255,255,0.24);
    border-radius: 999px; padding: 7px 16px; width: fit-content;
    font-family: 'Plus Jakarta Sans', sans-serif; font-size: 14px; font-weight: 700;
    color: #EBF5E2;
  }
  h1 {
    font-family: 'Plus Jakarta Sans', sans-serif;
    font-size: 56px; font-weight: 800; line-height: 1.06; letter-spacing: -1px;
  }
  .accent { color: #9BD449; }
  p { font-size: 18px; line-height: 1.45; color: #DDECC8; max-width: 560px; }
  .pills { display: flex; flex-wrap: wrap; gap: 8px; margin-top: 4px; }
  .pill {
    background: rgba(255,255,255,0.12); border: 1px solid rgba(221,236,200,0.30);
    border-radius: 999px; padding: 6px 13px;
    font-size: 13px; font-weight: 700; color: #FFFFFF;
  }
  .right {
    z-index: 2; width: 290px;
    background: #FFFFFF; border-radius: 26px; padding: 20px;
    color: #1F2937; box-shadow: 0 24px 60px rgba(0,0,0,0.32);
    display: flex; flex-direction: column; gap: 12px;
  }
  .r-head { display: flex; align-items: center; justify-content: space-between; }
  .r-title { font-family: 'Plus Jakarta Sans', sans-serif; font-size: 15px; font-weight: 800; color: #2F7D32; }
  .r-tag { background: #F0F7E8; color: #2F7D32; font-size: 11px; font-weight: 700; padding: 4px 10px; border-radius: 99px; }
  .r-card { background: #F5F6F7; border-radius: 14px; padding: 12px 14px; display: flex; flex-direction: column; gap: 3px; }
  .r-lbl { font-size: 11px; color: #667085; font-weight: 600; }
  .r-val { font-family: 'Plus Jakarta Sans', sans-serif; font-size: 22px; font-weight: 800; color: #1F2937; }
  .r-green { color: #2F7D32; }
  .r-btn {
    background: linear-gradient(135deg, #9BD449 0%, #58AE3A 50%, #2F7D32 100%);
    color: #FFFFFF; text-align: center; padding: 11px; border-radius: 12px;
    font-family: 'Plus Jakarta Sans', sans-serif; font-size: 13px; font-weight: 800;
  }
</style>
</head>
<body>
  <div class="glow"></div>
  <div class="left">
    <div class="badge">🌿 DAUN POS · APLIKASI KASIR PERSONAL 100% OFFLINE</div>
    <h1>Satu Kasir.<br/><span class="accent">Tiga Bisnis.</span></h1>
    <p>Kelola Kuliner (F&B), Retail, & Jasa dari satu HP. Dilengkapi QRIS Statis ke Dinamis, Generator Barcode, Notifikasi Pembayaran, & Laporan Laba Rugi.</p>
    <div class="pills">
      <div class="pill">QRIS Dinamis</div>
      <div class="pill">Generator Barcode A4</div>
      <div class="pill">Notif Suara</div>
      <div class="pill">Promo & Diskon</div>
      <div class="pill">Laba Rugi & Terlaris</div>
      <div class="pill">Kunci Pemilik & Log</div>
    </div>
  </div>
  <div class="right">
    <div class="r-head">
      <div class="r-title">Daun POS</div>
      <div class="r-tag">100% Offline</div>
    </div>
    <div class="r-card">
      <div class="r-lbl">Omzet Hari Ini</div>
      <div class="r-val">Rp 2.450.000</div>
    </div>
    <div class="r-card" style="background:#F0F7E8;">
      <div class="r-lbl">Laba Kotor (Snapshot HPP)</div>
      <div class="r-val r-green">Rp 1.120.000</div>
    </div>
    <div class="r-btn">Cetak Struk & Stiker Barcode</div>
  </div>
</body>
</html>"""

    with sync_playwright() as p:
        browser = None
        for ch in ("msedge", "chrome", None):
            try:
                browser = p.chromium.launch(channel=ch) if ch else p.chromium.launch()
                break
            except Exception:
                continue
        page = browser.new_page(viewport={"width": 1024, "height": 500}, device_scale_factor=1)
        page.set_content(html, wait_until="networkidle")
        page.wait_for_timeout(300)
        page.screenshot(path=str(OUT_DIR / "feature_graphic_1024x500.png"), type="png")
        browser.close()
        print("Saved: feature_graphic_1024x500.png")

    # 3. Copy clean phone screenshots from LDPlayer QA captures
    qa_dir = ROOT / "docs" / "qa_screenshots_v210"
    picks = [
        ("01_onboarding.png", "screenshot_01_onboarding.png"),
        ("02_business_category.png", "screenshot_02_kategori_bisnis.png"),
        ("08_settings_barcode_on.png", "screenshot_03_barcode_generator.png"),
        ("06_settings_top.png", "screenshot_04_pengaturan_personal.png"),
    ]
    for src_name, dst_name in picks:
        src = qa_dir / src_name
        if src.exists():
            Image.open(src).save(OUT_DIR / dst_name, "PNG")
            print(f"Saved: {dst_name}")


if __name__ == "__main__":
    main()

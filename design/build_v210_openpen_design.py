"""
DaunPOS v2.10 — Barcode, Auto-Fill & Sticker Label Suite
OpenPen Studio (.pen v2.21) Design Generator — STRICT EXISTING DAUNPOS v2.8.1 DESIGN STANDARD

Mengikuti 100% token & komponen asli dari:
- app/src/main/java/com/daunpos/app/ui/theme/Color.kt
- app/src/main/java/com/daunpos/app/ui/components/DaunPOSDesignPrimitives.kt
- app/src/main/java/com/daunpos/app/ui/components/DaunPOSButton.kt
- docs/DAUNPOS_BRAND_AND_UI_GUIDELINES.md

Menghasilkan 9 frame (1 Pipeline Overview + 8 Mobile Screens 390px) dan menyimpannya ke:
1. D:\\9 KANDA\\APPS Windows\\OpenPen Studio\\canvas_state.json
2. D:\\9 KANDA\\APPS Android\\daunpos\\design\\daunpos_v210_barcode_suite.pen
"""

import json
from pathlib import Path

OPENPEN_STATE_PATH = Path(r"D:\9 KANDA\APPS Windows\OpenPen Studio\canvas_state.json")
PROJECT_PEN_PATH = Path(r"D:\9 KANDA\APPS Android\daunpos\design\daunpos_v210_barcode_suite.pen")

# Exact DaunPOS v2.8.1 Color.kt Tokens
C = {
    "green_deep": "#2F7D32",
    "green_mid": "#58AE3A",
    "green_accent": "#93C83E",
    "green_glow": "#9BD449",
    "green_hero_mid": "#226026",
    "green_hero_dark": "#18471B",
    "green_soft": "#F0F7E8",
    "green_tint_selected": "#F3FAF0",
    "green_header_soft": "#EBF5E2",
    "mint": "#DDECC8",
    "ink": "#1F2937",
    "ink_soft": "#667085",
    "line": "#D9DDE2",
    "line_soft": "#E8ECEF",
    "bg": "#F5F6F7",
    "surface": "#FFFFFF",
    "seg_track": "#EAECEF",
    "danger": "#DC4C4C",
    "danger_soft": "#FFF0F0",
    "amber": "#D99121",
    "amber_soft": "#FFF6E7",
    "brand_grad": "linear-gradient(135deg, #9BD449 0%, #58AE3A 50%, #2F7D32 100%)",
    "hero_grad": "linear-gradient(135deg, #2F7D32 0%, #226026 55%, #18471B 100%)",
    "header_grad": "linear-gradient(180deg, #EBF5E2 0%, #F5F6F7 100%)",
}

_id_counter = 0


def uid(prefix: str = "n") -> str:
    global _id_counter
    _id_counter += 1
    return f"v210_{prefix}_{_id_counter:04d}"


def text_node(
    content: str,
    size: int = 13,
    weight: str = "500",
    fill: str = C["ink"],
    font: str = "Inter",
    name: str = "Text",
    width=None,
    align: str | None = None,
):
    node = {
        "type": "text",
        "id": uid("txt"),
        "name": name,
        "content": content,
        "fontFamily": font,
        "fontSize": size,
        "fontWeight": weight,
        "fill": fill,
    }
    if width is not None:
        node["width"] = width
    if align is not None:
        node["textAlign"] = align
    return node


def icon_node(icon: str, size: int = 18, fill: str = C["ink"], name: str | None = None):
    return {
        "type": "icon",
        "id": uid("ico"),
        "name": name or icon,
        "width": size,
        "height": size,
        "icon": icon,
        "library": "lucide",
        "fill": fill,
    }


def rect_node(width: int, height: int, fill: str = C["ink"], corner_radius: int = 0, name: str = "Bar"):
    node = {
        "type": "rectangle",
        "id": uid("rct"),
        "name": name,
        "width": width,
        "height": height,
        "fill": fill,
    }
    if corner_radius:
        node["cornerRadius"] = corner_radius
    return node


def frame_node(
    name: str,
    children=None,
    layout: str | None = "vertical",
    width="fill_container",
    height=None,
    fill=None,
    gradient: str | None = None,
    corner_radius: int | str | None = None,
    padding=None,
    gap: int | None = None,
    stroke=None,
    stroke_width: int | None = None,
    stroke_style: str | None = None,
    shadow: str | None = None,
    justify=None,
    align=None,
    clip: bool | None = None,
    x: int | None = None,
    y: int | None = None,
    node_id: str | None = None,
):
    node = {
        "type": "frame",
        "id": node_id or uid("frm"),
        "name": name,
    }
    if x is not None:
        node["x"] = x
    if y is not None:
        node["y"] = y
    if width is not None:
        node["width"] = width
    if height is not None:
        node["height"] = height
    if clip is not None:
        node["clip"] = clip
    if fill is not None:
        node["fill"] = fill
    if gradient is not None:
        node["gradient"] = gradient
    if corner_radius is not None:
        node["cornerRadius"] = corner_radius
    if stroke is not None:
        node["stroke"] = stroke
        node["strokeWidth"] = stroke_width or 1
    if stroke_style is not None:
        node["strokeStyle"] = stroke_style
    if shadow is not None:
        node["shadow"] = shadow
    if layout is not None:
        node["layout"] = layout
    if gap is not None:
        node["gap"] = gap
    if padding is not None:
        node["padding"] = padding
    if justify is not None:
        node["justifyContent"] = justify
    if align is not None:
        node["alignItems"] = align
    if children is not None:
        node["children"] = children
    return node


# ---------------------------------------------------------------------------
# AUTHENTIC DAUNPOS v2.8.1 DESIGN PRIMITIVES
# ---------------------------------------------------------------------------
def status_bar(dark: bool = False):
    fg = "#FFFFFF" if dark else C["ink"]
    return frame_node(
        "Status Bar",
        layout="horizontal",
        height=40,
        padding=[0, 22],
        justify="space_between",
        align="center",
        children=[
            text_node("9:41", size=13, weight="700", fill=fg, font="Plus Jakarta Sans"),
            frame_node(
                "Status Icons",
                layout="horizontal",
                width=None,
                gap=6,
                align="center",
                children=[
                    icon_node("signal", 13, fg),
                    icon_node("wifi", 13, fg),
                    icon_node("battery-full", 13, fg),
                ],
            ),
        ],
    )


def circle_action_btn(icon: str = "arrow-left", tint: str = C["ink"], size: int = 38):
    return frame_node(
        "CircleActionButton",
        layout="horizontal",
        width=size,
        height=size,
        fill=C["surface"],
        corner_radius=size // 2,
        stroke=C["line_soft"],
        shadow="0 2px 6px rgba(16,24,40,0.07)",
        justify="center",
        align="center",
        children=[icon_node(icon, 18, tint)],
    )


def icon_squircle(icon: str, size: int = 44, icon_size: int = 20, radius: int = 14, use_brand_gradient: bool = False, bg: str = C["green_soft"], tint: str = C["green_deep"]):
    return frame_node(
        "IconSquircle",
        layout="horizontal",
        width=size,
        height=size,
        fill=C["green_deep"] if use_brand_gradient else bg,
        gradient=C["brand_grad"] if use_brand_gradient else None,
        corner_radius=radius,
        justify="center",
        align="center",
        children=[icon_node(icon, icon_size, "#FFFFFF" if use_brand_gradient else tint)],
    )


def soft_pill_badge(label: str, bg: str = C["green_soft"], fg: str = C["green_deep"], stroke: str | None = C["mint"], icon: str | None = None, font_size: int = 10):
    kids = []
    if icon:
        kids.append(icon_node(icon, 11, fg))
    txt = text_node(label, size=font_size, weight="700", fill=fg, font="Plus Jakarta Sans")
    txt["noWrap"] = True
    kids.append(txt)
    return frame_node(
        f"SoftPillBadge: {label}",
        layout="horizontal",
        width=None,
        fill=bg,
        corner_radius=50,
        padding=[4, 9],
        gap=4,
        stroke=stroke,
        align="center",
        children=kids,
    )


def luxury_card(name: str, children, selected: bool = False, padding=None, gap: int = 10, radius: int = 20):
    return frame_node(
        name,
        layout="vertical",
        fill=C["green_tint_selected"] if selected else C["surface"],
        corner_radius=radius,
        padding=padding or [16, 16],
        gap=gap,
        stroke=C["green_deep"] if selected else C["line_soft"],
        stroke_width=2 if selected else 1,
        shadow="0 6px 18px rgba(47,125,50,0.16)" if selected else "0 3px 10px rgba(16,24,40,0.06)",
        children=children,
    )


def daunpos_button(label: str, icon: str | None = None, height: int = 50, radius: int = 14):
    kids = []
    if icon:
        kids.append(icon_node(icon, 17, "#FFFFFF"))
    kids.append(text_node(label, size=14, weight="800", fill="#FFFFFF", font="Plus Jakarta Sans"))
    return frame_node(
        f"DaunPOSButton: {label}",
        layout="horizontal",
        height=height,
        fill=C["green_deep"],
        gradient=C["brand_grad"],
        corner_radius=radius,
        shadow="0 3px 10px rgba(47,125,50,0.25)",
        gap=8,
        justify="center",
        align="center",
        children=kids,
    )


def secondary_button(label: str, icon: str | None = None, height: int = 44, fg: str = C["green_deep"], stroke: str = C["line"]):
    kids = []
    if icon:
        kids.append(icon_node(icon, 15, fg))
    kids.append(text_node(label, size=12, weight="700", fill=fg, font="Plus Jakarta Sans"))
    return frame_node(
        f"SecondaryButton: {label}",
        layout="horizontal",
        height=height,
        fill=C["surface"],
        corner_radius=14,
        stroke=stroke,
        gap=6,
        justify="center",
        align="center",
        children=kids,
    )


def sticky_bottom_dock(children):
    return frame_node(
        "Sticky Bottom CTA Dock",
        layout="vertical",
        fill=C["surface"],
        corner_radius="20px 20px 0 0",
        padding=[14, 20, 18, 20],
        gap=10,
        stroke=C["line_soft"],
        shadow="0 -4px 16px rgba(16,24,40,0.07)",
        children=children,
    )


def white_top_bar(title: str, subtitle: str | None = None, right_widget=None):
    title_col = [text_node(title, size=17, weight="800", fill=C["ink"], font="Plus Jakarta Sans")]
    if subtitle:
        title_col.append(text_node(subtitle, size=11, weight="500", fill=C["ink_soft"]))
    row = [
        frame_node(
            "Back + Titles",
            layout="horizontal",
            width=None,
            gap=12,
            align="center",
            children=[
                circle_action_btn("arrow-left", C["ink"], 36),
                frame_node("Title Stack", layout="vertical", width=None, gap=2, children=title_col),
            ],
        )
    ]
    if right_widget is not None:
        row.append(right_widget)
    return frame_node(
        "White Top App Bar",
        layout="horizontal",
        fill=C["surface"],
        padding=[10, 16],
        stroke=C["line_soft"],
        justify="space_between",
        align="center",
        children=row,
    )


def segmented_gradient_bar(options: list[str], selected: str):
    tabs = []
    tab_w = int((350 - 8 - (len(options) - 1) * 4) / len(options))
    for opt in options:
        active = opt == selected
        tabs.append(
            frame_node(
                f"Seg {opt}",
                layout="horizontal",
                width=tab_w,
                height=36,
                fill=C["green_deep"] if active else None,
                gradient=C["brand_grad"] if active else None,
                corner_radius=50,
                shadow="0 3px 8px rgba(47,125,50,0.25)" if active else None,
                justify="center",
                align="center",
                children=[text_node(opt, size=12, weight="700" if active else "600", fill="#FFFFFF" if active else C["ink_soft"], font="Plus Jakarta Sans")],
            )
        )
    return frame_node(
        "SegmentedGradientBar",
        layout="horizontal",
        fill=C["seg_track"],
        corner_radius=50,
        padding=[4, 4],
        gap=4,
        children=tabs,
    )


def material_switch(is_on: bool = True):
    return frame_node(
        "Switch",
        layout="horizontal",
        width=46,
        height=26,
        fill=C["green_deep"] if is_on else C["line"],
        corner_radius=13,
        padding=[3, 3],
        justify="end" if is_on else "start",
        align="center",
        children=[frame_node("Thumb", layout=None, width=20, height=20, fill="#FFFFFF", corner_radius=10)],
    )


def outlined_field(label: str, value: str, trailing_icon: str | None = None, focused: bool = False):
    inner = [text_node(value, size=13, weight="600", fill=C["ink"])]
    if trailing_icon:
        inner.append(icon_node(trailing_icon, 18, C["green_deep"]))
    return frame_node(
        f"Field: {label}",
        layout="vertical",
        gap=4,
        children=[
            text_node(label, size=11, weight="600", fill=C["green_deep"] if focused else C["ink_soft"]),
            frame_node(
                "Input Box",
                layout="horizontal",
                fill=C["surface"],
                corner_radius=12,
                padding=[11, 12],
                stroke=C["green_deep"] if focused else C["line"],
                stroke_width=2 if focused else 1,
                justify="space_between",
                align="center",
                children=inner,
            ),
        ],
    )


def barcode_visual(code_text: str = "DP-000142", bar_height: int = 38, compact: bool = False):
    pattern = [3, 1, 2, 1, 4, 1, 2, 2, 1, 3, 1, 2, 1, 3, 2, 1, 2, 1, 4, 1, 2, 1, 3, 1, 2, 2, 3]
    if compact:
        pattern = [2, 1, 2, 1, 3, 1, 1, 2, 1, 2, 1, 3, 1, 2, 1, 2, 2, 1, 2]
    bars = [rect_node(w, bar_height, fill=C["ink"] if i % 2 == 0 else "#FFFFFF", name=f"b{i}") for i, w in enumerate(pattern)]
    return frame_node(
        "Barcode Graphic",
        layout="vertical",
        width=None,
        gap=3,
        align="center",
        children=[
            frame_node("Bars", layout="horizontal", width=None, gap=1, align="center", children=bars),
            text_node(code_text, size=9 if compact else 11, weight="700", fill=C["ink"], font="IBM Plex Mono"),
        ],
    )


def bottom_nav_bar(active_key: str = "cashier"):
    tabs = [
        ("cashier", "Kasir", "store"),
        ("reports", "Laporan", "bar-chart-2"),
        ("catalog", "Menu", "utensils"),
        ("settings", "Pengaturan", "settings"),
    ]
    items = []
    for key, label, ic in tabs:
        active = key == active_key
        items.append(
            frame_node(
                f"Nav {label}",
                layout="vertical",
                width=78,
                gap=4,
                align="center",
                children=[
                    frame_node(
                        "Indicator",
                        layout="horizontal",
                        width=52,
                        height=28,
                        fill=C["green_soft"] if active else None,
                        corner_radius=14,
                        justify="center",
                        align="center",
                        children=[icon_node(ic, 18, C["green_deep"] if active else C["ink_soft"])],
                    ),
                    text_node(label, size=10, weight="700" if active else "500", fill=C["green_deep"] if active else C["ink_soft"]),
                ],
            )
        )
    return frame_node(
        "NavigationBar",
        layout="horizontal",
        fill=C["surface"],
        padding=[10, 14, 14, 14],
        stroke=C["line_soft"],
        justify="space_between",
        align="center",
        children=items,
    )


def screen_shell(node_id: str, name: str, x: int, y: int, children, bg: str = C["bg"]):
    return frame_node(
        name,
        node_id=node_id,
        x=x,
        y=y,
        width=390,
        clip=True,
        corner_radius=32,
        fill=bg,
        layout="vertical",
        gap=0,
        children=children,
    )


# ---------------------------------------------------------------------------
# FRAME 0: END-TO-END UX & DATA PIPELINE OVERVIEW MAP
# ---------------------------------------------------------------------------
def build_pipeline_map():
    stages = [
        (
            "SPRINT 1 · KATEGORI & TOGGLE",
            "01–02 · Kuliner (F&B) & Akses Barcode",
            "• Rename 'Kuliner & F&B' → 'Kuliner (F&B)'\n• Toggle per-workspace: Aktifkan Barcode/SKU\n• Default ON (Retail), OFF (F&B — bisa ON utk Bakery)\n• POS Kasir & Form Produk adaptif otomatis",
            C["green_soft"],
            C["green_deep"],
        ),
        (
            "SPRINT 2 · SMART SCAN AUTO-FILL",
            "03–04 · Hybrid Lookup Pipeline",
            "1. Cek DB Toko (anti-duplikat / +stok)\n2. Cek Katalog Offline ID (~5MB on-demand)\n3. Lookup API Open Food/Beauty/Products Facts\n4. Cache lokal + Fallback isi manual mulus",
            "#EEF6FF",
            "#1D4ED8",
        ),
        (
            "SPRINT 3 · GENERATOR & PDF A4",
            "06–07 · Buat Kode & Batch Stiker A4",
            "• Generate Code-128 / EAN-13 Internal (prefix 20)\n• Pilih multi-produk + qty stiker (= stok)\n• Preset 38×25, 50×30, 64×34mm & Tom & Jerry\n• Cut lines putus-putus + Export PDF multi-hal",
            C["amber_soft"],
            C["amber"],
        ),
        (
            "SPRINT 4 · THERMAL & QA",
            "08 · Share, Print A4 & Thermal 58mm",
            "• Preview lembar A4 interaktif + Share WhatsApp\n• Cetak langsung ke Thermal Sticker Roll 58/80mm\n• Footer branding tipis di margin A4 (Free)\n• Unit test generator, parser, grid & QA device",
            "#F3E8FF",
            "#6D28D9",
        ),
    ]

    stage_cards = []
    for idx, (tag, title, body, bg, accent) in enumerate(stages):
        stage_cards.append(
            frame_node(
                f"Stage {idx+1}",
                layout="vertical",
                width=790,
                fill=C["surface"],
                corner_radius=20,
                padding=[16, 18],
                gap=8,
                stroke=C["line_soft"],
                shadow="0 3px 10px rgba(16,24,40,0.06)",
                children=[
                    soft_pill_badge(tag, bg=bg, fg=accent, stroke=None),
                    text_node(title, size=16, weight="800", fill=C["ink"], font="Plus Jakarta Sans"),
                    text_node(body, size=12, weight="500", fill=C["ink_soft"]),
                ],
            )
        )
        if idx < len(stages) - 1:
            stage_cards.append(
                icon_squircle("arrow-right", size=38, icon_size=18, radius=19, use_brand_gradient=True)
            )

    return frame_node(
        "v2.10 - 00 End-to-End UX & Data Pipeline Map",
        node_id="v210_pipeline_header",
        x=3800,
        y=980,
        width=3470,
        fill=C["surface"],
        corner_radius=24,
        padding=[22, 26],
        gap=16,
        stroke=C["mint"],
        stroke_width=2,
        shadow="0 6px 20px rgba(47,125,50,0.10)",
        layout="vertical",
        children=[
            frame_node(
                "Header Row",
                layout="horizontal",
                justify="space_between",
                align="center",
                children=[
                    frame_node(
                        "Title Group",
                        layout="vertical",
                        width=None,
                        gap=4,
                        children=[
                            text_node(
                                "DAUNPOS v2.10 — BARCODE, HYBRID AUTO-FILL & STICKER LABEL SUITE",
                                size=24,
                                weight="800",
                                fill=C["green_deep"],
                                font="Plus Jakarta Sans",
                            ),
                            text_node(
                                "Standar Visual DaunPOS v2.8.1 (#2F7D32 · #9BD449→#2F7D32 Brand Gradient · #F5F6F7 · LuxuryCard · Sticky CTA Dock)",
                                size=13,
                                weight="500",
                                fill=C["ink_soft"],
                            ),
                        ],
                    ),
                    frame_node(
                        "Meta Badges",
                        layout="horizontal",
                        width=None,
                        gap=8,
                        children=[
                            soft_pill_badge("4 Sprint Roadmap", icon="layers"),
                            soft_pill_badge("Core POS (Free)", bg=C["amber_soft"], fg=C["amber"], stroke="#FDE68A", icon="sparkles"),
                            soft_pill_badge("ZXing + ML Kit + PdfDocument", bg=C["bg"], fg=C["ink"], stroke=C["line"], icon="cpu"),
                        ],
                    ),
                ],
            ),
            frame_node("Pipeline Stages Row", layout="horizontal", gap=12, align="center", children=stage_cards),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 1: PILIH KATEGORI BISNIS (1:1 BusinessCategoryScreen.kt)
# ---------------------------------------------------------------------------
def build_screen_01(x: int, y: int):
    def cat_card(title, sub, desc, tags, icon, selected=False):
        return luxury_card(
            f"BusinessCategoryCard: {title}",
            selected=selected,
            gap=9,
            children=[
                frame_node(
                    "Top Row",
                    layout="horizontal",
                    justify="space_between",
                    align="center",
                    children=[
                        frame_node(
                            "Left",
                            layout="horizontal",
                            width=None,
                            gap=12,
                            align="center",
                            children=[
                                icon_squircle(icon, size=46, icon_size=22, radius=14, use_brand_gradient=selected),
                                frame_node(
                                    "Titles",
                                    layout="vertical",
                                    width=215,
                                    gap=2,
                                    children=[
                                        text_node(title, size=16, weight="800", fill=C["ink"], font="Plus Jakarta Sans"),
                                        text_node(sub, size=11, weight="500", fill=C["ink_soft"]),
                                    ],
                                ),
                            ],
                        ),
                        frame_node(
                            "Check Circle",
                            layout="horizontal",
                            width=24,
                            height=24,
                            fill=C["green_deep"] if selected else None,
                            corner_radius=12,
                            stroke=C["line"] if not selected else None,
                            justify="center",
                            align="center",
                            children=[icon_node("check", 14, "#FFFFFF")] if selected else [],
                        ),
                    ],
                ),
                text_node(desc, size=12, weight="400", fill=C["ink_soft"]),
                frame_node(
                    "Chips",
                    layout="horizontal",
                    gap=6,
                    children=[
                        soft_pill_badge(
                            t,
                            bg="#FFFFFF" if selected else C["bg"],
                            fg=C["green_deep"] if selected else C["ink_soft"],
                            stroke=C["mint"] if selected else C["line_soft"],
                        )
                        for t in tags
                    ],
                ),
            ],
        )

    return screen_shell(
        "v210_s01_category",
        "v2.10 - 01 Pilih Kategori Bisnis (Kuliner F&B)",
        x,
        y,
        children=[
            status_bar(),
            frame_node(
                "Scroll Content",
                layout="vertical",
                padding=[6, 20, 16, 20],
                gap=12,
                children=[
                    frame_node(
                        "Step Row",
                        layout="horizontal",
                        gap=12,
                        align="center",
                        children=[
                            circle_action_btn("arrow-left", C["ink"], 38),
                            soft_pill_badge("Langkah 1 dari 2"),
                        ],
                    ),
                    frame_node(
                        "Heading",
                        layout="vertical",
                        gap=4,
                        children=[
                            text_node("Pilih Kategori Bisnis", size=23, weight="800", fill=C["ink"], font="Plus Jakarta Sans"),
                            text_node(
                                "Antarmuka kasir dan alur transaksi otomatis disesuaikan dengan jenis usaha Anda.",
                                size=12,
                                fill=C["ink_soft"],
                            ),
                        ],
                    ),
                    cat_card(
                        "Kuliner (F&B)",
                        "Restoran, kafe, bakery, warung, angkringan",
                        "Kelola menu & kategori, pesanan meja/takeaway, stok, serta opsi barcode untuk bakery atau produk kemasan.",
                        ["Meja & Takeaway", "Stok Menu", "Opsional Barcode"],
                        "utensils",
                        selected=True,
                    ),
                    cat_card(
                        "Retail & Toko",
                        "Kelontong, butik, minimarket, petshop, elektronik",
                        "Kelola barang, scan & buat barcode/SKU untuk input cepat, stok, harga, transaksi, dan laporan penjualan.",
                        ["Scan & Buat SKU", "Stok Barang", "Cetak Stiker"],
                        "store",
                        selected=False,
                    ),
                    cat_card(
                        "Jasa & Layanan",
                        "Berbagai usaha berbasis layanan",
                        "Kelola daftar layanan, terbitkan invoice pelanggan, atur DP dan pelunasan, serta pantau status pengerjaan.",
                        ["Invoice & DP", "Status Pengerjaan", "Pelunasan"],
                        "wrench",
                        selected=False,
                    ),
                ],
            ),
            sticky_bottom_dock([daunpos_button("Lanjutkan ke Setup Profil", icon="arrow-right", height=52)]),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 2: PENGATURAN BARCODE & KATALOG OFFLINE (1:1 OperationsManagementScreens.kt)
# ---------------------------------------------------------------------------
def build_screen_02(x: int, y: int):
    return screen_shell(
        "v210_s02_barcode_settings",
        "v2.10 - 02 Pengaturan Barcode & Katalog Offline",
        x,
        y,
        children=[
            status_bar(),
            white_top_bar("Barcode & Katalog", "Bakery Daun Wangi · Kuliner (F&B)"),
            frame_node(
                "Content",
                layout="vertical",
                padding=[14, 20, 20, 20],
                gap=12,
                children=[
                    luxury_card(
                        "Mode Barcode Workspace",
                        children=[
                            frame_node(
                                "Row Toggle",
                                layout="horizontal",
                                justify="space_between",
                                align="center",
                                children=[
                                    frame_node(
                                        "Left",
                                        layout="horizontal",
                                        width=None,
                                        gap=12,
                                        align="center",
                                        children=[
                                            icon_squircle("scan-barcode", size=40, icon_size=20, radius=12, use_brand_gradient=True),
                                            frame_node(
                                                "Txt",
                                                layout="vertical",
                                                width=200,
                                                gap=2,
                                                children=[
                                                    text_node("Aktifkan Mode Barcode", size=14, weight="700", font="Plus Jakarta Sans"),
                                                    text_node("Scanner kasir & generator SKU di form menu (ideal utk bakery/kemasan).", size=11, fill=C["ink_soft"]),
                                                ],
                                            ),
                                        ],
                                    ),
                                    material_switch(True),
                                ],
                            ),
                        ],
                    ),
                    luxury_card(
                        "Format Barcode Internal",
                        gap=10,
                        children=[
                            text_node("Format Barcode Buatan Sendiri", size=14, weight="700", font="Plus Jakarta Sans"),
                            text_node("Dipakai saat menekan 'Buat Kode' untuk produk racikan sendiri.", size=11, fill=C["ink_soft"]),
                            segmented_gradient_bar(["Code-128 (Ringkas)", "EAN-13 (20...)"], "Code-128 (Ringkas)"),
                            outlined_field("Awalan Kode (Prefix)", "DP-", focused=False),
                        ],
                    ),
                    luxury_card(
                        "Smart Auto-Fill & Katalog Offline",
                        gap=12,
                        children=[
                            frame_node(
                                "Online Lookup Row",
                                layout="horizontal",
                                justify="space_between",
                                align="center",
                                children=[
                                    frame_node(
                                        "Txt",
                                        layout="vertical",
                                        width=255,
                                        gap=2,
                                        children=[
                                            text_node("Auto-Fill Online (Open Food Facts)", size=13, weight="700", font="Plus Jakarta Sans"),
                                            text_node("Otomatis cari nama & kategori saat scan jika online, lalu simpan ke cache.", size=11, fill=C["ink_soft"]),
                                        ],
                                    ),
                                    material_switch(True),
                                ],
                            ),
                            rect_node(318, 1, fill=C["line_soft"], name="Divider"),
                            frame_node(
                                "Offline Header",
                                layout="horizontal",
                                justify="space_between",
                                align="center",
                                children=[
                                    text_node("Katalog Barcode Indonesia (Offline)", size=13, weight="700", font="Plus Jakarta Sans"),
                                    soft_pill_badge("5,4 MB", bg=C["green_soft"], fg=C["green_deep"]),
                                ],
                            ),
                            text_node("Unduh 1 kali untuk auto-fill 42.500+ produk berkode 899 tanpa internet.", size=11, fill=C["ink_soft"]),
                            daunpos_button("Unduh Katalog Offline (~5 MB)", icon="download", height=46),
                        ],
                    ),
                ],
            ),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 3: FORM PRODUK + SMART SCAN + GENERATOR (1:1 MenuManagementScreen.kt)
# ---------------------------------------------------------------------------
def build_screen_03(x: int, y: int):
    return screen_shell(
        "v210_s03_product_form",
        "v2.10 - 03 Form Produk + Smart Scan & Generator",
        x,
        y,
        children=[
            status_bar(),
            white_top_bar("Tambah Menu", "Mode Barcode Aktif"),
            frame_node(
                "Form Content",
                layout="vertical",
                padding=[12, 20, 16, 20],
                gap=11,
                children=[
                    frame_node(
                        "Auto-Fill Notice",
                        layout="horizontal",
                        fill=C["green_soft"],
                        corner_radius=14,
                        padding=[10, 12],
                        gap=8,
                        stroke=C["mint"],
                        align="center",
                        children=[
                            icon_node("sparkles", 16, C["green_deep"]),
                            text_node(
                                "Kode internal dibuat otomatis (Code-128). Lengkapi harga & stok lalu simpan.",
                                size=11,
                                weight="600",
                                fill=C["green_deep"],
                            ),
                        ],
                    ),
                    luxury_card(
                        "Barcode / SKU Section",
                        gap=10,
                        children=[
                            outlined_field("Barcode / SKU (opsional)", "DP-000142", trailing_icon="scan-barcode", focused=True),
                            frame_node(
                                "Quick Actions",
                                layout="horizontal",
                                gap=8,
                                children=[
                                    frame_node("W1", layout="vertical", width=155, children=[secondary_button("Scan Kamera", icon="scan-barcode", height=40)]),
                                    frame_node(
                                        "W2",
                                        layout="vertical",
                                        width=155,
                                        children=[
                                            frame_node(
                                                "Gen Btn",
                                                layout="horizontal",
                                                height=40,
                                                fill=C["green_soft"],
                                                corner_radius=12,
                                                stroke=C["mint"],
                                                gap=6,
                                                justify="center",
                                                align="center",
                                                children=[
                                                    icon_node("sparkles", 14, C["green_deep"]),
                                                    text_node("Buat Kode", size=12, weight="700", fill=C["green_deep"], font="Plus Jakarta Sans"),
                                                ],
                                            )
                                        ],
                                    ),
                                ],
                            ),
                            frame_node(
                                "Live Preview Row",
                                layout="horizontal",
                                fill=C["bg"],
                                corner_radius=12,
                                padding=[10, 12],
                                stroke=C["line_soft"],
                                justify="space_between",
                                align="center",
                                children=[
                                    barcode_visual("DP-000142", bar_height=32, compact=True),
                                    soft_pill_badge("Cetak Label", bg=C["surface"], fg=C["green_deep"], stroke=C["mint"], icon="printer"),
                                ],
                            ),
                        ],
                    ),
                    outlined_field("Nama Menu", "Croissant Butter Premium"),
                    frame_node(
                        "Price Row",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("C1", layout="vertical", width=170, children=[outlined_field("Harga Jual", "Rp 18.000")]),
                            frame_node("C2", layout="vertical", width=170, children=[outlined_field("Harga Modal (HPP)", "Rp 9.500")]),
                        ],
                    ),
                    frame_node(
                        "Stock Row",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("C1", layout="vertical", width=170, children=[outlined_field("Jumlah Stok", "24")]),
                            frame_node("C2", layout="vertical", width=170, children=[outlined_field("Satuan Jual", "pcs")]),
                        ],
                    ),
                ],
            ),
            sticky_bottom_dock([daunpos_button("Simpan Menu", icon="check", height=50)]),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 4: SCANNER KAMERA + SMART AUTO-FILL SHEET (1:1 BarcodeScannerDialog.kt)
# ---------------------------------------------------------------------------
def build_screen_04(x: int, y: int):
    return screen_shell(
        "v210_s04_smart_scanner",
        "v2.10 - 04 Scanner Kamera + Smart Auto-Fill Sheet",
        x,
        y,
        bg="#101713",
        children=[
            status_bar(dark=True),
            frame_node(
                "Scanner Top Bar",
                layout="horizontal",
                padding=[8, 16],
                justify="space_between",
                align="center",
                children=[
                    frame_node(
                        "Left",
                        layout="horizontal",
                        width=None,
                        gap=10,
                        align="center",
                        children=[
                            icon_node("arrow-left", 20, "#FFFFFF"),
                            frame_node(
                                "T",
                                layout="vertical",
                                width=None,
                                gap=1,
                                children=[
                                    text_node("Scan Barcode Produk", size=16, weight="700", fill="#FFFFFF", font="Plus Jakarta Sans"),
                                    text_node("Hybrid Auto-Fill Aktif", size=11, fill="#D8F1D2"),
                                ],
                            ),
                        ],
                    ),
                    frame_node(
                        "Flash Pill",
                        layout="horizontal",
                        width=None,
                        fill="rgba(255,255,255,0.16)",
                        corner_radius=12,
                        padding=[7, 12],
                        gap=5,
                        align="center",
                        children=[
                            icon_node("zap", 14, "#FFFFFF"),
                            text_node("Flash ON", size=12, weight="700", fill="#FFFFFF"),
                        ],
                    ),
                ],
            ),
            frame_node(
                "Viewfinder",
                layout="vertical",
                padding=[28, 24],
                gap=14,
                align="center",
                children=[
                    frame_node(
                        "Scan Box",
                        layout="vertical",
                        width=270,
                        height=160,
                        fill="rgba(255,255,255,0.03)",
                        corner_radius=20,
                        stroke=C["green_glow"],
                        stroke_width=2,
                        justify="center",
                        align="center",
                        children=[rect_node(226, 2, fill=C["green_glow"], name="Laser")],
                    ),
                    text_node("EAN-13 · 8992761136024 terdeteksi", size=12, weight="700", fill=C["green_glow"]),
                ],
            ),
            frame_node(
                "Smart Result Bottom Sheet",
                layout="vertical",
                fill=C["surface"],
                corner_radius="24px 24px 0 0",
                padding=[18, 20, 22, 20],
                gap=12,
                children=[
                    frame_node(
                        "Handle",
                        layout="horizontal",
                        justify="center",
                        children=[rect_node(40, 4, fill=C["line"], corner_radius=2)],
                    ),
                    frame_node(
                        "Sheet Header",
                        layout="horizontal",
                        justify="space_between",
                        align="center",
                        children=[
                            soft_pill_badge("Ditemukan · Katalog Offline ID", icon="database"),
                            text_node("0,04 dtk", size=11, weight="600", fill=C["ink_soft"]),
                        ],
                    ),
                    frame_node(
                        "Product Row",
                        layout="horizontal",
                        gap=12,
                        align="center",
                        children=[
                            icon_squircle("package", size=50, icon_size=24, radius=14),
                            frame_node(
                                "Meta",
                                layout="vertical",
                                width=280,
                                gap=2,
                                children=[
                                    text_node("Indomie Goreng Original 85g", size=15, weight="800", fill=C["ink"], font="Plus Jakarta Sans"),
                                    text_node("SKU: 8992761136024 · Makanan Instan", size=11, fill=C["ink_soft"]),
                                    text_node("Satuan: bungkus · Merk: Indofood", size=11, fill=C["ink_soft"]),
                                ],
                            ),
                        ],
                    ),
                    daunpos_button("Gunakan Data Ini → Lengkapi Harga", icon="check", height=48),
                    frame_node(
                        "Duplicate State Info",
                        layout="horizontal",
                        fill=C["amber_soft"],
                        corner_radius=12,
                        padding=[10, 12],
                        gap=8,
                        stroke="#FDE68A",
                        align="center",
                        children=[
                            icon_node("alert-circle", 16, C["amber"]),
                            text_node(
                                "State Duplikat: Jika SKU sudah terdaftar di toko, sheet menawarkan 'Tambah Stok (+1)' atau 'Edit Produk'.",
                                size=10,
                                weight="600",
                                fill="#92400E",
                            ),
                        ],
                    ),
                ],
            ),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 5: POS KASIR KULINER (BAKERY) + BARCODE (1:1 POSScreen.kt + MainScreen.kt)
# ---------------------------------------------------------------------------
def build_screen_05(x: int, y: int):
    def prod_tile(name, price, sku, stock):
        return luxury_card(
            f"ProductTile: {name}",
            radius=16,
            padding=[12, 12],
            gap=5,
            children=[
                frame_node(
                    "Top",
                    layout="horizontal",
                    justify="space_between",
                    align="center",
                    children=[
                        soft_pill_badge(f"Stok {stock}"),
                        icon_squircle("croissant", size=28, icon_size=14, radius=8),
                    ],
                ),
                text_node(name, size=13, weight="700", fill=C["ink"], font="Plus Jakarta Sans"),
                text_node(sku, size=10, weight="600", fill=C["ink_soft"], font="IBM Plex Mono"),
                text_node(price, size=14, weight="800", fill=C["green_deep"], font="Plus Jakarta Sans"),
            ],
        )

    return screen_shell(
        "v210_s05_pos_bakery",
        "v2.10 - 05 POS Kasir Kuliner (Bakery) + Barcode",
        x,
        y,
        children=[
            status_bar(),
            # MainScreen Top Header
            frame_node(
                "Workspace Header",
                layout="horizontal",
                fill=C["surface"],
                padding=[10, 16],
                stroke=C["line_soft"],
                justify="space_between",
                align="center",
                children=[
                    frame_node(
                        "Brand",
                        layout="horizontal",
                        width=None,
                        gap=10,
                        align="center",
                        children=[
                            icon_squircle("leaf", size=34, icon_size=18, radius=10, use_brand_gradient=True),
                            frame_node(
                                "Store",
                                layout="vertical",
                                width=None,
                                gap=1,
                                children=[
                                    text_node("Bakery Daun Wangi", size=14, weight="800", fill=C["ink"], font="Plus Jakarta Sans"),
                                    text_node("Kuliner (F&B) · Barcode Aktif", size=10, weight="600", fill=C["green_deep"]),
                                ],
                            ),
                        ],
                    ),
                    soft_pill_badge("Take Away", bg=C["bg"], fg=C["ink"], stroke=C["line"], icon="shopping-bag"),
                ],
            ),
            frame_node(
                "POS Content",
                layout="vertical",
                padding=[10, 16, 12, 16],
                gap=10,
                children=[
                    frame_node(
                        "Search + Barcode + Grid Toggle",
                        layout="horizontal",
                        gap=8,
                        align="center",
                        children=[
                            frame_node(
                                "Search Input",
                                layout="horizontal",
                                width=302,
                                height=46,
                                fill=C["surface"],
                                corner_radius=14,
                                padding=[0, 12],
                                stroke=C["green_deep"],
                                justify="space_between",
                                align="center",
                                children=[
                                    frame_node(
                                        "Hint",
                                        layout="horizontal",
                                        width=None,
                                        gap=8,
                                        align="center",
                                        children=[
                                            icon_node("search", 16, C["ink_soft"]),
                                            text_node("Cari menu atau scan barcode...", size=12, fill=C["ink_soft"]),
                                        ],
                                    ),
                                    icon_squircle("scan-barcode", size=32, icon_size=16, radius=9),
                                ],
                            ),
                            frame_node(
                                "Grid Toggle",
                                layout="horizontal",
                                width=46,
                                height=46,
                                fill=C["surface"],
                                corner_radius=14,
                                stroke=C["mint"],
                                justify="center",
                                align="center",
                                children=[icon_node("layout-grid", 19, C["green_deep"])],
                            ),
                        ],
                    ),
                    text_node("✓ Croissant Butter (DP-000142) ditambahkan", size=11, weight="700", fill=C["green_deep"]),
                    frame_node(
                        "Category Chips",
                        layout="horizontal",
                        gap=6,
                        children=[
                            frame_node(
                                "Active Chip",
                                layout="horizontal",
                                width=None,
                                fill=C["green_deep"],
                                gradient=C["brand_grad"],
                                corner_radius=50,
                                padding=[6, 14],
                                children=[text_node("Semua", size=11, weight="700", fill="#FFFFFF", font="Plus Jakarta Sans")],
                            ),
                            soft_pill_badge("Pastry", bg=C["surface"], fg=C["ink"], stroke=C["line_soft"]),
                            soft_pill_badge("Roti Tawar", bg=C["surface"], fg=C["ink"], stroke=C["line_soft"]),
                            soft_pill_badge("Kue Kering", bg=C["surface"], fg=C["ink"], stroke=C["line_soft"]),
                        ],
                    ),
                    frame_node(
                        "Row 1",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("C1", layout="vertical", width=174, children=[prod_tile("Croissant Butter", "Rp 18.000", "DP-000142", 24)]),
                            frame_node("C2", layout="vertical", width=174, children=[prod_tile("Roti Tawar Gandum", "Rp 22.000", "DP-000143", 15)]),
                        ],
                    ),
                    frame_node(
                        "Row 2",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("C1", layout="vertical", width=174, children=[prod_tile("Nastar Toples 500g", "Rp 85.000", "DP-000144", 12)]),
                            frame_node("C2", layout="vertical", width=174, children=[prod_tile("Brownies Fudge", "Rp 45.000", "DP-000145", 9)]),
                        ],
                    ),
                    # Sticky Cart Summary Bar (DaunHeroGradientBrush)
                    frame_node(
                        "Cart Summary Bar",
                        layout="horizontal",
                        fill=C["green_deep"],
                        gradient=C["hero_grad"],
                        corner_radius=16,
                        padding=[12, 16],
                        shadow="0 6px 16px rgba(24,71,27,0.28)",
                        justify="space_between",
                        align="center",
                        children=[
                            frame_node(
                                "Cart Text",
                                layout="vertical",
                                width=None,
                                gap=1,
                                children=[
                                    text_node("Total Pesanan · Take Away", size=10, fill="#DDECC8"),
                                    text_node("Rp 40.000", size=16, weight="800", fill="#FFFFFF", font="Plus Jakarta Sans"),
                                ],
                            ),
                            frame_node(
                                "Pay Pill",
                                layout="horizontal",
                                width=None,
                                fill="#FFFFFF",
                                corner_radius=50,
                                padding=[7, 14],
                                children=[text_node("Bayar →", size=12, weight="800", fill=C["green_deep"], font="Plus Jakarta Sans")],
                            ),
                        ],
                    ),
                ],
            ),
            bottom_nav_bar("cashier"),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 6: CETAK LABEL BARCODE — PILIH PRODUK & QTY
# ---------------------------------------------------------------------------
def build_screen_06(x: int, y: int):
    def item_row(name, price, sku, qty, checked=True, missing_sku=False):
        right_ctrl = (
            soft_pill_badge("+ Buat Kode", bg=C["amber_soft"], fg=C["amber"], stroke="#FDE68A", icon="sparkles")
            if missing_sku
            else frame_node(
                "Stepper",
                layout="horizontal",
                width=None,
                gap=6,
                align="center",
                children=[
                    frame_node("M", layout="horizontal", width=28, height=28, fill=C["bg"], corner_radius=8, stroke=C["line"], justify="center", align="center", children=[text_node("-", size=14, weight="700")]),
                    text_node(str(qty), size=13, weight="800", font="Plus Jakarta Sans"),
                    frame_node("P", layout="horizontal", width=28, height=28, fill=C["green_soft"], corner_radius=8, stroke=C["mint"], justify="center", align="center", children=[text_node("+", size=14, weight="700", fill=C["green_deep"])]),
                ],
            )
        )
        return luxury_card(
            f"Row {name}",
            selected=checked,
            radius=16,
            padding=[12, 14],
            children=[
                frame_node(
                    "Row Inner",
                    layout="horizontal",
                    justify="space_between",
                    align="center",
                    children=[
                        frame_node(
                            "Left",
                            layout="horizontal",
                            width=None,
                            gap=10,
                            align="center",
                            children=[
                                frame_node(
                                    "Check",
                                    layout="horizontal",
                                    width=22,
                                    height=22,
                                    fill=C["green_deep"] if checked else C["surface"],
                                    corner_radius=6,
                                    stroke=C["green_deep"] if checked else C["line"],
                                    justify="center",
                                    align="center",
                                    children=[icon_node("check", 13, "#FFFFFF")] if checked else [],
                                ),
                                frame_node(
                                    "Info",
                                    layout="vertical",
                                    width=178,
                                    gap=2,
                                    children=[
                                        text_node(name, size=13, weight="700", font="Plus Jakarta Sans"),
                                        text_node(f"{price} · {sku}" if not missing_sku else f"{price} · Belum ada SKU", size=11, fill=C["ink_soft"]),
                                    ],
                                ),
                            ],
                        ),
                        right_ctrl,
                    ],
                )
            ],
        )

    return screen_shell(
        "v210_s06_batch_select",
        "v2.10 - 06 Cetak Label — Pilih Produk & Qty",
        x,
        y,
        children=[
            status_bar(),
            white_top_bar("Cetak Label Barcode", "Langkah 1 dari 2 · Pilih produk & jumlah", right_widget=soft_pill_badge("45 stiker", icon="tags")),
            frame_node(
                "Content",
                layout="vertical",
                padding=[12, 20, 16, 20],
                gap=10,
                children=[
                    frame_node(
                        "Quick Actions",
                        layout="horizontal",
                        gap=8,
                        children=[
                            soft_pill_badge("Pilih Semua", bg=C["surface"], fg=C["ink"], stroke=C["line"], icon="check-square"),
                            soft_pill_badge("Samakan dgn Stok", icon="boxes"),
                            soft_pill_badge("Reset", bg=C["surface"], fg=C["ink_soft"], stroke=C["line"]),
                        ],
                    ),
                    item_row("Croissant Butter", "Rp 18.000", "DP-000142", 20, checked=True),
                    item_row("Roti Tawar Gandum", "Rp 22.000", "DP-000143", 15, checked=True),
                    item_row("Nastar Toples 500g", "Rp 85.000", "DP-000144", 10, checked=True),
                    item_row("Brownies Fudge Box", "Rp 45.000", "", 0, checked=False, missing_sku=True),
                    item_row("Kopi Susu Botol 250ml", "Rp 20.000", "DP-000146", 0, checked=False),
                ],
            ),
            sticky_bottom_dock(
                [
                    frame_node(
                        "Summary",
                        layout="horizontal",
                        justify="space_between",
                        align="center",
                        children=[
                            text_node("3 produk terpilih · 45 stiker", size=12, weight="700", fill=C["ink"]),
                            text_node("Est. 2 hal. A4", size=12, weight="700", fill=C["green_deep"]),
                        ],
                    ),
                    daunpos_button("Atur Kertas & Layout Stiker →", icon="sliders-horizontal", height=50),
                ]
            ),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 7: PENGATURAN KERTAS A4, PRESET UKURAN & ISI LABEL
# ---------------------------------------------------------------------------
def build_screen_07(x: int, y: int):
    def size_card(title, dim, info, selected=False):
        return luxury_card(
            f"Size {title}",
            selected=selected,
            radius=16,
            padding=[11, 12],
            gap=4,
            children=[
                frame_node(
                    "Row",
                    layout="horizontal",
                    justify="space_between",
                    align="center",
                    children=[
                        text_node(title, size=13, weight="800", font="Plus Jakarta Sans"),
                        soft_pill_badge(dim, bg="#FFFFFF" if selected else C["bg"], fg=C["green_deep"] if selected else C["ink_soft"], stroke=C["mint"] if selected else C["line_soft"]),
                    ],
                ),
                text_node(info, size=10, fill=C["ink_soft"]),
            ],
        )

    return screen_shell(
        "v210_s07_paper_layout",
        "v2.10 - 07 Pengaturan Kertas A4 & Isi Label",
        x,
        y,
        children=[
            status_bar(),
            white_top_bar("Atur Kertas & Label", "Langkah 2 dari 2 · 45 stiker"),
            frame_node(
                "Content",
                layout="vertical",
                padding=[12, 20, 14, 20],
                gap=11,
                children=[
                    luxury_card(
                        "Live Preview Stiker",
                        gap=8,
                        children=[
                            frame_node(
                                "Header",
                                layout="horizontal",
                                justify="space_between",
                                align="center",
                                children=[
                                    text_node("PREVIEW 1 STIKER (50×30 mm)", size=10, weight="800", fill=C["green_deep"], font="Plus Jakarta Sans"),
                                    soft_pill_badge("Siap Cutting", icon="scissors"),
                                ],
                            ),
                            frame_node(
                                "Sticker Cut Box",
                                layout="vertical",
                                fill=C["surface"],
                                corner_radius=8,
                                padding=[10, 14],
                                gap=3,
                                stroke=C["ink_soft"],
                                stroke_style="dashed",
                                align="center",
                                children=[
                                    text_node("BAKERY DAUN WANGI", size=9, weight="700", fill=C["ink_soft"]),
                                    text_node("Croissant Butter Premium", size=12, weight="800", fill=C["ink"], font="Plus Jakarta Sans"),
                                    barcode_visual("DP-000142", bar_height=28, compact=True),
                                    text_node("Rp 18.000", size=13, weight="800", fill=C["green_deep"], font="Plus Jakarta Sans"),
                                ],
                            ),
                        ],
                    ),
                    segmented_gradient_bar(["Kertas A4 (PDF)", "Thermal Roll 58mm"], "Kertas A4 (PDF)"),
                    text_node("Ukuran Stiker di Kertas A4", size=12, weight="700", font="Plus Jakarta Sans"),
                    frame_node(
                        "Row 1",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("S1", layout="vertical", width=170, children=[size_card("Kecil", "38×25", "40 label/A4 · Roti satuan")]),
                            frame_node("S2", layout="vertical", width=170, children=[size_card("Sedang", "50×30", "24 label/A4 · Standar toko", selected=True)]),
                        ],
                    ),
                    frame_node(
                        "Row 2",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("S3", layout="vertical", width=170, children=[size_card("Besar", "64×34", "21 label/A4 · Nama panjang")]),
                            frame_node("S4", layout="vertical", width=170, children=[size_card("Tom & Jerry", "No.103", "Preset label siap tempel")]),
                        ],
                    ),
                    luxury_card(
                        "Opsi Cutting & Isi Label",
                        gap=10,
                        children=[
                            frame_node(
                                "Cut Lines Row",
                                layout="horizontal",
                                justify="space_between",
                                align="center",
                                children=[
                                    frame_node(
                                        "Txt",
                                        layout="vertical",
                                        width=245,
                                        gap=2,
                                        children=[
                                            text_node("Garis Potong (Cut Lines)", size=13, weight="700", font="Plus Jakarta Sans"),
                                            text_node("Garis putus-putus tipis untuk potong manual di kertas stiker A4 polos.", size=10, fill=C["ink_soft"]),
                                        ],
                                    ),
                                    material_switch(True),
                                ],
                            ),
                            frame_node(
                                "Field Chips",
                                layout="horizontal",
                                gap=6,
                                children=[
                                    soft_pill_badge("✓ Toko"),
                                    soft_pill_badge("✓ Nama"),
                                    soft_pill_badge("✓ Harga"),
                                    soft_pill_badge("✓ Kode"),
                                ],
                            ),
                        ],
                    ),
                ],
            ),
            sticky_bottom_dock([daunpos_button("Preview & Buat PDF (2 Halaman)", icon="file-text", height=50)]),
        ],
    )


# ---------------------------------------------------------------------------
# SCREEN 8: PREVIEW LEMBAR A4 + EXPORT PDF & PRINT THERMAL
# ---------------------------------------------------------------------------
def build_screen_08(x: int, y: int):
    def mini_sticker(title, code, price):
        return frame_node(
            f"Mini {title}",
            layout="vertical",
            width=94,
            fill="#FFFFFF",
            corner_radius=3,
            padding=[5, 4],
            gap=2,
            stroke=C["line"],
            stroke_style="dashed",
            align="center",
            children=[
                text_node(title, size=7, weight="700", fill=C["ink"], font="Plus Jakarta Sans"),
                barcode_visual(code, bar_height=16, compact=True),
                text_node(price, size=8, weight="800", fill=C["green_deep"], font="Plus Jakarta Sans"),
            ],
        )

    grid_rows = []
    for r in range(5):
        item = ("Croissant Butter", "DP-000142", "Rp 18.000") if r < 3 else ("Roti Tawar", "DP-000143", "Rp 22.000")
        grid_rows.append(
            frame_node(
                f"A4 Row {r+1}",
                layout="horizontal",
                gap=6,
                justify="center",
                children=[mini_sticker(*item), mini_sticker(*item), mini_sticker(*item)],
            )
        )

    return screen_shell(
        "v210_s08_pdf_preview",
        "v2.10 - 08 Preview Lembar A4 + Export & Thermal",
        x,
        y,
        children=[
            status_bar(),
            white_top_bar("Preview Lembar Stiker", "A4 · 50×30mm · Cut Lines ON", right_widget=soft_pill_badge("Hal 1/2", icon="file-check")),
            frame_node(
                "Content",
                layout="vertical",
                padding=[12, 20, 14, 20],
                gap=12,
                children=[
                    luxury_card(
                        "A4 Paper Sheet",
                        radius=14,
                        padding=[14, 14],
                        gap=7,
                        children=[
                            *grid_rows,
                            text_node(
                                "Dibuat dengan DaunPOS · daunpos.id (margin bawah, di luar area stiker)",
                                size=8,
                                fill=C["ink_soft"],
                                align="center",
                                width="fill_container",
                            ),
                        ],
                    ),
                    frame_node(
                        "Page Info",
                        layout="horizontal",
                        justify="space_between",
                        align="center",
                        children=[
                            text_node("Total: 45 stiker (2 halaman A4)", size=12, weight="700", fill=C["ink"]),
                            soft_pill_badge("PDF Siap Cetak", icon="check-circle"),
                        ],
                    ),
                ],
            ),
            sticky_bottom_dock(
                [
                    daunpos_button("Share PDF (WhatsApp / Tukang Print)", icon="share-2", height=50),
                    frame_node(
                        "Secondary Row",
                        layout="horizontal",
                        gap=10,
                        children=[
                            frame_node("W1", layout="vertical", width=170, children=[secondary_button("Simpan PDF", icon="download", height=44)]),
                            frame_node("W2", layout="vertical", width=170, children=[secondary_button("Print / Thermal", icon="printer", height=44)]),
                        ],
                    ),
                ]
            ),
        ],
    )


def main():
    screens = [
        build_pipeline_map(),
        build_screen_01(3800, 1290),
        build_screen_02(4240, 1290),
        build_screen_03(4680, 1290),
        build_screen_04(5120, 1290),
        build_screen_05(5560, 1290),
        build_screen_06(6000, 1290),
        build_screen_07(6440, 1290),
        build_screen_08(6880, 1290),
    ]

    if not OPENPEN_STATE_PATH.exists():
        raise FileNotFoundError(f"OpenPen canvas_state.json not found at {OPENPEN_STATE_PATH}")

    with OPENPEN_STATE_PATH.open("r", encoding="utf-8") as f:
        doc = json.load(f)

    existing = [c for c in doc.get("children", []) if not str(c.get("id", "")).startswith("v210_")]
    doc["children"] = existing + screens

    with OPENPEN_STATE_PATH.open("w", encoding="utf-8") as f:
        json.dump(doc, f, ensure_ascii=False, indent=2)

    PROJECT_PEN_PATH.parent.mkdir(parents=True, exist_ok=True)
    standalone = {
        "version": doc.get("version", "2.21"),
        "variables": doc.get("variables", {}),
        "children": screens,
    }
    with PROJECT_PEN_PATH.open("w", encoding="utf-8") as f:
        json.dump(standalone, f, ensure_ascii=False, indent=2)

    print(f"SUCCESS: Rebuilt {len(screens)} v2.10 frames using authentic DaunPOS v2.8.1 standard (total: {len(doc['children'])}).")


if __name__ == "__main__":
    main()

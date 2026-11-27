"""
Render DaunPOS v2.10 OpenPen (.pen) frames to high-resolution JPG mockups
using Playwright Chromium + Pillow.

Output directory:
  D:\\9 KANDA\\APPS Android\\daunpos\\design\\v210_mockups\\
"""

import html
import json
import re
from pathlib import Path
from playwright.sync_api import sync_playwright

PEN_PATH = Path(r"D:\9 KANDA\APPS Android\daunpos\design\daunpos_v210_barcode_suite.pen")
OUT_DIR = Path(r"D:\9 KANDA\APPS Android\daunpos\design\v210_mockups")


def resolve_var(val, variables):
    if not isinstance(val, str):
        return val
    if val.startswith("$"):
        key = val[1:]
        if key in variables:
            return variables[key].get("value", val)
    return val


def padding_css(pad):
    if pad is None:
        return ""
    if isinstance(pad, (int, float)):
        return f"padding:{pad}px;"
    if isinstance(pad, list):
        if len(pad) == 2:
            return f"padding:{pad[0]}px {pad[1]}px;"
        if len(pad) == 4:
            return f"padding:{pad[0]}px {pad[1]}px {pad[2]}px {pad[3]}px;"
    return ""


def render_node(node, variables, is_root=False):
    ntype = node.get("type")

    if ntype == "text":
        content = html.escape(str(node.get("content", ""))).replace("\n", "<br/>")
        fill = resolve_var(node.get("fill", "#14251E"), variables)
        ff = resolve_var(node.get("fontFamily", "Inter"), variables)
        fs = node.get("fontSize", 13)
        fw = node.get("fontWeight", "500")
        w = node.get("width")
        align = node.get("textAlign")
        styles = [
            f"color:{fill}",
            f"font-family:'{ff}', system-ui, -apple-system, sans-serif",
            f"font-size:{fs}px",
            f"font-weight:{fw}",
            "line-height:1.38",
            "word-break:break-word",
        ]
        if w == "fill_container":
            styles.append("width:100%")
        elif isinstance(w, (int, float)):
            styles.append(f"width:{w}px")
        if align:
            styles.append(f"text-align:{align}")
        if node.get("noWrap"):
            styles.append("white-space:nowrap")
        return f'<div style="{";".join(styles)}">{content}</div>'

    if ntype == "icon":
        icon_name = html.escape(str(node.get("icon", "circle")))
        size = node.get("width", 16)
        fill = resolve_var(node.get("fill", "#14251E"), variables)
        return (
            f'<i data-lucide="{icon_name}" '
            f'style="width:{size}px;height:{size}px;color:{fill};flex-shrink:0;display:inline-flex;align-items:center;justify-content:center;"></i>'
        )

    if ntype == "rectangle":
        w = node.get("width", 2)
        h = node.get("height", 20)
        fill = resolve_var(node.get("fill", "#14251E"), variables)
        cr = node.get("cornerRadius", 0)
        return f'<div style="width:{w}px;height:{h}px;background:{fill};border-radius:{cr}px;flex-shrink:0;"></div>'

    # frame
    styles = ["box-sizing:border-box"]
    layout = node.get("layout")
    if layout == "vertical":
        styles.append("display:flex")
        styles.append("flex-direction:column")
    elif layout == "horizontal":
        styles.append("display:flex")
        styles.append("flex-direction:row")
    else:
        styles.append("display:flex")
        styles.append("flex-direction:column")

    w = node.get("width")
    h = node.get("height")
    if w == "fill_container":
        styles.append("width:100%")
    elif isinstance(w, (int, float)):
        styles.append(f"width:{w}px")
        styles.append("flex-shrink:0")

    if isinstance(h, (int, float)):
        styles.append(f"height:{h}px")
        styles.append("flex-shrink:0")

    fill = node.get("fill")
    gradient = node.get("gradient")
    if gradient:
        styles.append(f"background:{gradient}")
    elif fill:
        styles.append(f"background:{resolve_var(fill, variables)}")

    cr = node.get("cornerRadius")
    if cr is not None:
        if isinstance(cr, (int, float)):
            styles.append(f"border-radius:{cr}px")
        else:
            styles.append(f"border-radius:{cr}")

    stroke = node.get("stroke")
    if stroke:
        sw = node.get("strokeWidth", 1)
        ss = node.get("strokeStyle", "solid")
        styles.append(f"border:{sw}px {ss} {resolve_var(stroke, variables)}")

    shadow = node.get("shadow")
    if shadow:
        styles.append(f"box-shadow:{shadow}")

    if node.get("clip"):
        styles.append("overflow:hidden")

    gap = node.get("gap")
    if gap is not None:
        styles.append(f"gap:{gap}px")

    p_css = padding_css(node.get("padding"))
    if p_css:
        styles.append(p_css.rstrip(";"))

    jc = node.get("justifyContent")
    jc_map = {
        "space_between": "space-between",
        "center": "center",
        "end": "flex-end",
        "start": "flex-start",
    }
    if jc in jc_map:
        styles.append(f"justify-content:{jc_map[jc]}")

    ai = node.get("alignItems")
    ai_map = {
        "center": "center",
        "end": "flex-end",
        "start": "flex-start",
    }
    if ai in ai_map:
        styles.append(f"align-items:{ai_map[ai]}")

    if is_root:
        styles.append("box-shadow:0 18px 48px rgba(20,37,30,0.12)")

    children_html = "".join(render_node(ch, variables, is_root=False) for ch in node.get("children", []))
    return f'<div style="{";".join(styles)}">{children_html}</div>'


def wrap_html(body_html: str, bg: str = "#EAEFE8", pad: int = 28):
    return f"""<!DOCTYPE html>
<html lang="id">
<head>
<meta charset="utf-8"/>
<link rel="preconnect" href="https://fonts.googleapis.com"/>
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin/>
<link href="https://fonts.googleapis.com/css2?family=IBM+Plex+Mono:wght@500;600;700&family=Inter:wght@400;500;600;700&family=Plus+Jakarta+Sans:wght@600;700;800&display=swap" rel="stylesheet"/>
<script src="https://unpkg.com/lucide@latest/dist/umd/lucide.min.js"></script>
<style>
  * {{ box-sizing: border-box; margin: 0; padding: 0; }}
  html, body {{
    background: {bg};
    font-family: 'Inter', system-ui, sans-serif;
    -webkit-font-smoothing: antialiased;
    display: inline-block;
  }}
  .stage {{
    padding: {pad}px;
    display: inline-flex;
    flex-direction: column;
    gap: 28px;
  }}
</style>
</head>
<body>
  <div class="stage" id="capture-root">{body_html}</div>
  <script>
    if (window.lucide) {{
      lucide.createIcons({{ attrs: {{ 'stroke-width': 2.1 }} }});
    }}
  </script>
</body>
</html>"""


def slugify(name: str) -> str:
    s = name.lower()
    s = re.sub(r"[^a-z0-9]+", "_", s).strip("_")
    return s


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    with PEN_PATH.open("r", encoding="utf-8") as f:
        doc = json.load(f)

    variables = doc.get("variables", {})
    frames = doc.get("children", [])

    with sync_playwright() as p:
        browser = None
        for ch in ("msedge", "chrome", None):
            try:
                browser = p.chromium.launch(channel=ch) if ch else p.chromium.launch()
                break
            except Exception:
                continue
        if browser is None:
            raise RuntimeError("No Chromium/Edge/Chrome browser found for Playwright")
        page = browser.new_page(viewport={"width": 1600, "height": 1200}, device_scale_factor=2)

        # 1. Render each individual frame
        for frame in frames:
            fid = frame["id"]
            fname = frame["name"]
            out_file = OUT_DIR / f"{slugify(fname)}.jpg"
            body = render_node(frame, variables, is_root=True)
            doc_html = wrap_html(body, bg="#EAEFE8", pad=24)
            page.set_content(doc_html, wait_until="networkidle")
            page.wait_for_timeout(350)
            root = page.locator("#capture-root")
            root.screenshot(path=str(out_file), type="jpeg", quality=94)
            print(f"Saved: {out_file.name}")

        # 2. Render combined Full Board Overview (Pipeline header + 2 rows of 4 phones)
        header_html = render_node(frames[0], variables, is_root=True)
        row1_html = "".join(render_node(f, variables, is_root=True) for f in frames[1:5])
        row2_html = "".join(render_node(f, variables, is_root=True) for f in frames[5:9])
        board_body = f"""
        <div style="display:flex;flex-direction:column;gap:32px;align-items:flex-start;">
          <div style="width:1700px;overflow:hidden;">
            <div style="transform:scale(0.49);transform-origin:top left;width:3470px;height:215px;">
              {header_html}
            </div>
          </div>
          <div style="display:flex;flex-direction:row;gap:36px;align-items:flex-start;">
            {row1_html}
          </div>
          <div style="display:flex;flex-direction:row;gap:36px;align-items:flex-start;">
            {row2_html}
          </div>
        </div>
        """
        board_file = OUT_DIR / "v210_full_board_overview.jpg"
        page2 = browser.new_page(viewport={"width": 1820, "height": 2400}, device_scale_factor=1.5)
        page2.set_content(wrap_html(board_body, bg="#E6ECE4", pad=36), wait_until="networkidle")
        page2.wait_for_timeout(450)
        page2.locator("#capture-root").screenshot(path=str(board_file), type="jpeg", quality=92)
        print(f"Saved: {board_file.name}")

        browser.close()

    print(f"ALL DONE: {len(frames) + 1} JPG files saved to {OUT_DIR}")


if __name__ == "__main__":
    main()

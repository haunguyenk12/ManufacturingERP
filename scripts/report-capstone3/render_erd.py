"""render_erd.py — S4.8: vẽ ERD (SVG + PNG) từ các file DBML trong docs/erd/dbml/.

Đọc đúng file DBML do scripts/generate-dbml-erd.js sinh từ schema thật, nên ảnh không lệch với CSDL. Không gọi dịch vụ ngoài:
SVG tự dựng, PNG chụp bằng Chrome/Edge chế độ headless từ file SVG cục bộ.

  python scripts/report-capstone3/render_erd.py 04-purchasing 07-delivery-billing 08-production-costing

Quy ước vẽ: chỉ vẽ bảng của phân hệ. Khoá ngoại trỏ sang bảng của phân hệ khác ghi thành nhãn "→ bảng" cạnh cột (không vẽ
đường, để sơ đồ không bị đường cắt ngang). Đường nối = khoá ngoại vật lý giữa hai bảng trong phân hệ; "N" ở phía bảng con,
"1" ở phía bảng cha. Năm cột audit (created_at, updated_at, created_by, updated_by, version) gộp thành một dòng ghi chú.
"""
import html
import re
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
DBML_DIR = REPO / "docs" / "erd" / "dbml"
OUT_DIR = REPO / "docs" / "erd" / "png"
AUDIT = {"created_at", "updated_at", "created_by", "updated_by", "version"}
BROWSERS = [r"C:\Program Files\Google\Chrome\Application\chrome.exe",
            r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"]

COL_W, ROW_H, HEAD_H, GAP_X, GAP_Y, PAD = 380, 18, 28, 150, 28, 40
MIN_W = 1100  # room for the legend line


def parse(path):
    tables, refs, cur = {}, [], None
    for line in path.read_text(encoding="utf-8").splitlines():
        m = re.match(r"^Table (\w+)(.*)\{$", line)
        if m:
            cur = {"name": m.group(1), "external": "External reference table" in m.group(2), "cols": [],
                   "in_cols": True}
            tables[cur["name"]] = cur
            continue
        if cur is not None:
            if line == "}":
                cur = None
            elif line.strip() == "" or re.match(r"^  (indexes|checks) \{", line):
                cur["in_cols"] = False
            elif cur["in_cols"]:
                m = re.match(r"^  (\w+) (\"[^\"]+\"|[^\s\[]+(?:\([^)]*\))?)(?: \[(.*)\])?$", line)
                if m:
                    cur["cols"].append({"name": m.group(1), "type": m.group(2).strip('"'),
                                        "pk": bool(m.group(3) and re.search(r"(^|, )pk(,|$)", m.group(3))),
                                        "notnull": bool(m.group(3) and "not null" in m.group(3))})
            continue
        m = re.match(r"^Ref \w+: (\w+)\.\(?([\w, ]+)\)? ([<>-]) (\w+)\.\(?([\w, ]+)\)?", line)
        if m:
            refs.append({"child": m.group(1), "ccol": m.group(2).split(",")[0].strip(), "rel": m.group(3),
                         "parent": m.group(4), "pcol": m.group(5).split(",")[0].strip()})
    return tables, refs


def layout(tables, refs):
    tables = {t: v for t, v in tables.items() if not v["external"]}
    owned = list(tables)
    level = {t: 0 for t in owned}
    for _ in range(len(owned)):           # longest path: a child sits to the right of every owned parent
        for r in refs:
            if r["child"] in level and r["parent"] in level and r["child"] != r["parent"]:
                level[r["child"]] = max(level[r["child"]], level[r["parent"]] + 1)
    columns = {}
    for t, lv in level.items():
        columns.setdefault(lv, []).append(t)
    pos, heights = {}, {}
    for t in tables:
        shown = [c for c in tables[t]["cols"] if c["name"] not in AUDIT]
        tables[t]["shown"] = shown
        tables[t]["audit"] = len(tables[t]["cols"]) - len(shown)
        heights[t] = HEAD_H + ROW_H * (len(shown) + (1 if tables[t]["audit"] else 0)) + 8
    for i, lv in enumerate(sorted(columns)):
        names = columns[lv]
        if i > 0:                          # order a column by the mean height of its parents (fewer crossings)
            def bary(t):
                ys = [pos[r["parent"]][1] for r in refs if r["child"] == t and r["parent"] in pos]
                return sum(ys) / len(ys) if ys else 1e9
            names.sort(key=bary)
        y = PAD + 30
        for t in names:
            pos[t] = (PAD + i * (COL_W + GAP_X), y)
            y += heights[t] + GAP_Y
    width = max(MIN_W, PAD * 2 + len(columns) * COL_W + (len(columns) - 1) * GAP_X)
    height = max(pos[t][1] + heights[t] for t in tables) + PAD
    return pos, heights, width, height


def row_y(tables, pos, t, col):
    names = [c["name"] for c in tables[t]["shown"]]
    i = names.index(col) if col in names else 0
    return pos[t][1] + HEAD_H + ROW_H * i + ROW_H / 2 + 2


def svg(module, tables, refs):
    pos, heights, W, H = layout(tables, refs)
    fk_cols = {(r["child"], r["ccol"]) for r in refs}
    ext_target = {(r["child"], r["ccol"]): r["parent"] for r in refs if tables[r["parent"]]["external"]}
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}" '
           'font-family="Segoe UI, Arial, sans-serif" font-size="12">',
           f'<rect width="{W}" height="{H}" fill="#ffffff"/>',
           f'<text x="{PAD}" y="{PAD}" font-size="18" font-weight="600" fill="#1f2937">ERD — {html.escape(module)} '
           '(PostgreSQL, Flyway V101)</text>']
    for r in refs:                        # edges first, so boxes sit on top
        if r["child"] not in pos or r["parent"] not in pos:
            continue
        cx, cy0 = pos[r["child"]]
        px, py0 = pos[r["parent"]]
        y1, y2 = row_y(tables, pos, r["child"], r["ccol"]), row_y(tables, pos, r["parent"], r["pcol"])
        if r["child"] == r["parent"]:     # self reference: loop on the right side
            x = cx + COL_W
            d = f"M{x},{y1} C{x + 60},{y1} {x + 60},{y2} {x},{y2}"
            lx1, lx2 = x + 6, x + 6
        elif px < cx:
            x1, x2 = cx, px + COL_W
            d = f"M{x1},{y1} C{x1 - 70},{y1} {x2 + 70},{y2} {x2},{y2}"
            lx1, lx2 = x1 - 14, x2 + 6
        else:
            x1, x2 = cx + COL_W, px
            d = f"M{x1},{y1} C{x1 + 70},{y1} {x2 - 70},{y2} {x2},{y2}"
            lx1, lx2 = x1 + 6, x2 - 14
        out.append(f'<path d="{d}" fill="none" stroke="#64748b" stroke-width="1.2" opacity="0.8"/>')
        out.append(f'<text x="{lx1}" y="{y1 - 3}" font-size="10" fill="#475569">{"1" if r["rel"] == "-" else "N"}</text>')
        out.append(f'<text x="{lx2}" y="{y2 - 3}" font-size="10" fill="#475569">1</text>')
    for t, (x, y) in pos.items():
        tb = tables[t]
        ext = False
        out.append(f'<rect x="{x}" y="{y}" width="{COL_W}" height="{heights[t]}" rx="6" fill="#ffffff" '
                   f'stroke="{"#94a3b8" if ext else "#1e3a8a"}" stroke-width="1.4"'
                   f'{" stroke-dasharray=\"5 4\"" if ext else ""}/>')
        out.append(f'<rect x="{x}" y="{y}" width="{COL_W}" height="{HEAD_H}" rx="6" fill="{"#e2e8f0" if ext else "#1e3a8a"}"/>')
        out.append(f'<text x="{x + 10}" y="{y + 19}" font-weight="600" font-size="13" '
                   f'fill="{"#334155" if ext else "#ffffff"}">{html.escape(t)}{"  (other module)" if ext else ""}</text>')
        for i, c in enumerate(tb["shown"]):
            ry = y + HEAD_H + ROW_H * i + 14
            tag = "PK" if c["pk"] else ("FK" if (t, c["name"]) in fk_cols else "")
            if tag:
                out.append(f'<text x="{x + 8}" y="{ry}" font-size="9" font-weight="700" '
                           f'fill="{"#b45309" if tag == "PK" else "#0f766e"}">{tag}</text>')
            weight = ' font-weight="600"' if c["notnull"] else ""
            out.append(f'<text x="{x + 30}" y="{ry}"{weight} fill="#111827">{html.escape(c["name"])}'
                       + (f'<tspan fill="#0f766e" font-weight="400" font-size="10"> → {html.escape(ext_target[(t, c["name"])])}'
                          '</tspan>' if (t, c["name"]) in ext_target else "") + '</text>')
            out.append(f'<text x="{x + COL_W - 8}" y="{ry}" text-anchor="end" fill="#6b7280" font-size="11">'
                       f'{html.escape(c["type"])}</text>')
        if tb["audit"]:
            ry = y + HEAD_H + ROW_H * len(tb["shown"]) + 14
            out.append(f'<text x="{x + 30}" y="{ry}" font-style="italic" fill="#9ca3af" font-size="11">'
                       f'+ {tb["audit"]} audit columns</text>')
    out.append(f'<text x="{PAD}" y="{H - 14}" font-size="11" fill="#6b7280">Bold = NOT NULL · PK = primary key · '
               'FK = physical foreign key · "→ table" = foreign key to a table of another module · '
               'lines = foreign keys inside this module, N/1 = cardinality</text>')
    out.append("</svg>")
    return "\n".join(out), W, H


def to_png(svg_path, png_path, w, h):
    browser = next((b for b in BROWSERS if Path(b).exists()), None)
    if browser is None:
        print("no Chrome/Edge found — SVG only", file=sys.stderr)
        return
    with tempfile.TemporaryDirectory() as profile:
        subprocess.run([browser, "--headless=new", "--disable-gpu", "--hide-scrollbars",
                        f"--user-data-dir={profile}", "--force-device-scale-factor=2",
                        f"--window-size={w},{h}", f"--screenshot={png_path}", svg_path.as_uri()],
                       check=True, capture_output=True)


def main(modules):
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    for module in modules:
        tables, refs = parse(DBML_DIR / f"{module}.dbml")
        text, w, h = svg(module, tables, refs)
        svg_path = OUT_DIR / f"{module}.svg"
        svg_path.write_text(text, encoding="utf-8")
        to_png(svg_path, OUT_DIR / f"{module}.png", w, h)
        owned = sum(not t["external"] for t in tables.values())
        inner = sum(not tables[r["parent"]]["external"] for r in refs)
        print(f"{module}: {owned} tables, {inner} refs drawn, {len(refs) - inner} refs to other modules labelled -> "
              f"{svg_path.name}, {module}.png ({w}x{h})")


if __name__ == "__main__":
    main(sys.argv[1:] or ["04-purchasing", "07-delivery-billing", "08-production-costing"])

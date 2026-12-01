"""render_mermaid.py — kiểm cú pháp và dựng ảnh cho mọi khối ```mermaid trong dàn ý báo cáo.

Chạy hoàn toàn cục bộ: dùng mermaid.min.js có sẵn trên máy (MERMAID_JS) và Chrome/Edge headless. Không gửi nội dung sơ đồ ra
dịch vụ ngoài.

  MERMAID_JS=".../node_modules/mermaid/dist/mermaid.min.js" python scripts/report-capstone3/render_mermaid.py

Kết quả: docs/reports/diagrams/<nn>-<tên>.svg + .png. Tên lấy từ dòng chú thích `%% ...` đầu khối, hoặc tiêu đề mục gần nhất.
Thoát mã 1 nếu có sơ đồ lỗi cú pháp (in thông báo lỗi của mermaid).
"""
import html
import json
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
SOURCE = REPO / "CAPSTONE3_REPORT_OUTLINE.md"
OUT = REPO / "docs" / "reports" / "diagrams"
MERMAID_JS = Path(os.environ.get("MERMAID_JS", ""))
BROWSERS = [r"C:\Program Files\Google\Chrome\Application\chrome.exe",
            r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"]

PAGE = """<!doctype html><html><head><meta charset="utf-8"><title>PENDING</title>
<script src="{js}"></script></head><body style="margin:0;background:#fff">
<pre id="src" style="display:none">{src}</pre><div id="out"></div>
<script>
mermaid.initialize({{startOnLoad:false, theme:'default', securityLevel:'strict',
  fontFamily:'Segoe UI, Arial, sans-serif', flowchart:{{htmlLabels:true}}}});
(async () => {{
  try {{
    const {{svg}} = await mermaid.render('d', document.getElementById('src').textContent);
    document.getElementById('out').innerHTML = svg;
    document.title = 'OK';
  }} catch (e) {{
    document.title = 'ERR';
    document.getElementById('out').textContent = 'MERMAID_ERROR:' + (e && e.message ? e.message : String(e));
  }}
}})();
</script></body></html>"""


def blocks(text):
    heading = "diagram"
    for m in re.finditer(r"^(#{2,5} [^\n]*)$|^```mermaid\n(.*?)^```", text, re.M | re.S):
        if m.group(1):
            heading = m.group(1).lstrip("#").strip()
            continue
        body = m.group(2)
        first = re.search(r"^\s*%%\s*(.+)$", body, re.M)
        name = first.group(1) if first else heading
        yield name, body


def slug(name):
    s = re.sub(r"[^a-z0-9]+", "-", name.lower()).strip("-")
    return s[:50] or "diagram"


def browser():
    b = next((b for b in BROWSERS if Path(b).exists()), None)
    if b is None:
        sys.exit("no Chrome/Edge found")
    return b


def main():
    if not MERMAID_JS.is_file():
        sys.exit("set MERMAID_JS to a local mermaid.min.js")
    OUT.mkdir(parents=True, exist_ok=True)
    errors = 0
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        for i, (name, body) in enumerate(blocks(SOURCE.read_text(encoding="utf-8")), 1):
            page = tmp / f"d{i}.html"
            page.write_text(PAGE.format(js=MERMAID_JS.as_uri(), src=html.escape(body)), encoding="utf-8")
            dom = subprocess.run([browser(), "--headless=new", "--disable-gpu", f"--user-data-dir={tmp / 'p'}",
                                  "--allow-file-access-from-files", "--virtual-time-budget=20000", "--dump-dom",
                                  page.as_uri()], capture_output=True, text=True, encoding="utf-8").stdout
            base = OUT / f"{i:02d}-{slug(name)}"
            if "<title>OK</title>" not in dom:
                errors += 1
                err = re.search(r"MERMAID_ERROR:(.*?)</div>", dom, re.S)
                print(f"FAIL {i:02d} {name}: {html.unescape(err.group(1)).strip()[:400] if err else 'no output'}")
                continue
            svg = re.search(r"(<svg[\s\S]*?</svg>)\s*</div>", dom).group(1)
            base.with_suffix(".svg").write_text(svg, encoding="utf-8")
            vb = re.search(r'viewBox="[-\d.]+ [-\d.]+ ([\d.]+) ([\d.]+)"', svg)
            w, h = (int(float(vb.group(1))) + 20, int(float(vb.group(2))) + 20) if vb else (1600, 1200)
            shot = tmp / f"s{i}.html"
            shot.write_text(f'<!doctype html><html><body style="margin:10px;background:#fff">{svg}</body></html>',
                            encoding="utf-8")
            subprocess.run([browser(), "--headless=new", "--disable-gpu", "--hide-scrollbars",
                            f"--user-data-dir={tmp / 'p'}", "--force-device-scale-factor=2",
                            f"--window-size={w},{h}", f"--screenshot={base.with_suffix('.png')}", shot.as_uri()],
                           check=True, capture_output=True)
            print(f"ok   {i:02d} {name} -> {base.name}.svg/.png ({w}x{h})")
    sys.exit(1 if errors else 0)


if __name__ == "__main__":
    main()

"""draw_uml.py — vẽ hai sơ đồ UML cho báo cáo Capstone 3 (mục 3.4.2 và 3.5) dưới dạng SVG rồi chụp PNG bằng Chrome/Edge headless.

  python scripts/report-capstone3/draw_uml.py

Kết quả: docs/reports/diagrams/uml-use-case.{svg,png} và uml-activity-swimlane.{svg,png}.
Toạ độ đặt tay trong file này (không dùng thư viện bố cục) để kiểm soát chỗ đường nối cắt nhau. Hai hình được chèn rộng
16 cm, nên khung ~1600 px: chữ 20–24 px ra khoảng 6–7 pt khi in.
"""
import subprocess
import math
import tempfile
from html import escape
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
OUT = REPO / "docs" / "reports" / "diagrams"
BROWSERS = [r"C:\Program Files\Google\Chrome\Application\chrome.exe",
            r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"]
FONT = "Segoe UI, Arial, sans-serif"
INK = "#1f2937"
DEFS = f"""<defs>
<marker id="open" viewBox="0 0 14 14" refX="13" refY="7" markerWidth="14" markerHeight="14" orient="auto-start-reverse"
 markerUnits="userSpaceOnUse"><path d="M1,1 L13,7 L1,13" fill="none" stroke="{INK}" stroke-width="2"/></marker>
</defs>"""


def text(x, y, label, size=15, anchor="middle", weight="normal", style=""):
    lines = label.split("\n")
    y0 = y - (len(lines) - 1) * size * 0.6
    spans = "".join(f'<tspan x="{x}" y="{y0 + k * size * 1.2:.1f}">{escape(s)}</tspan>' for k, s in enumerate(lines))
    return (f'<text font-family="{FONT}" font-size="{size}" font-weight="{weight}" text-anchor="{anchor}" '
            f'dominant-baseline="middle" fill="{INK}" {style}>{spans}</text>')


def line(pts, dash=False, arrow=False, width=1.8):
    d = " ".join(f"{x:.1f},{y:.1f}" for x, y in pts)
    extra = (' stroke-dasharray="9,6"' if dash else "") + (' marker-end="url(#open)"' if arrow else "")
    return f'<polyline points="{d}" fill="none" stroke="{INK}" stroke-width="{width}"{extra}/>'


def stack(groups, start, step, gap):
    """Toạ độ y cho từng nhóm use case xếp dọc: cách nhau `step`, giữa hai nhóm thêm `gap`."""
    ys, y = {}, start
    for g in groups:
        for uc in g:
            ys[uc] = y
            y += step
        y += gap
    return ys


# ---------------------------------------------------------------- use case diagram
UC_W = 1560
RX, RY = 182, 50          # oval cột trái / phải
MRX = 125                 # oval cột giữa (chỉ có use case «include» / «extend»)
COL = {"L": 405, "M": 730, "R": 1120}
UC_FONT, ACTOR_FONT = 23, 22

LABELS = {
    "users": "Manage users, roles\nand scopes", "import": "Import master data\nfrom Excel", "audit": "View audit log",
    "so": "Manage and confirm\nsales orders", "inv": "Invoice delivered\nquantities", "pay": "Record customer\npayments",
    "bom": "Maintain BOMs\nand routings", "mrp": "Run MRP", "make": "Convert MAKE\nproposals to work orders",
    "cap": "Review capacity\nand schedule", "buy": "Convert BUY proposals\nto purchase orders", "po": "Manage purchase\norders",
    "iqc": "Inspect incoming\ngoods", "fqc": "Inspect finished\ngoods", "report": "Report operation\noutput and time",
    "release": "Release work order", "overbom": "Approve over-BOM\nmaterial requests",
    "appr": "Approve production\nreceipts", "close": "Calculate cost and\nclose work order", "issue": "Issue material",
    "gr": "Post goods receipts", "prc": "Create production\nreceipts", "dlv": "Deliver finished\ngoods",
    "reserve": "Reserve material", "above": "Issue material\nabove the BOM",
}
LEFT = stack([["users", "import", "audit"], ["so", "inv", "pay"], ["bom", "mrp", "make", "cap"], ["buy", "po"]], 140, 112, 34)
RIGHT = stack([["iqc", "fqc"], ["report"], ["release", "overbom", "appr", "close", "issue"], ["gr", "prc", "dlv"]], 140, 112, 34)
USE_CASES = {**{k: ("L", y) for k, y in LEFT.items()}, **{k: ("R", y) for k, y in RIGHT.items()},
             "reserve": ("M", RIGHT["release"]), "above": ("M", RIGHT["issue"] + 150)}
UC_H = int(max(LEFT.values()) + RY + 60)


def mean(ucs):
    return sum(USE_CASES[u][1] for u in ucs) / len(ucs)


ACTORS = {
    # id: (side, label, use cases, y)
    "admin": ("L", "System\nAdministrator", ["users", "import", "audit"], None),
    "sales": ("L", "Sales Officer", ["so", "inv", "pay"], None),
    "planner": ("L", "Production\nPlanner", ["bom", "mrp", "make", "cap"], None),
    "buyer": ("L", "Purchasing\nOfficer", ["buy", "po"], None),
    "qc": ("R", "QC Inspector", ["iqc", "fqc"], None),
    "worker": ("R", "Production\nWorker", ["report"], None),
    "super": ("R", "Production\nSupervisor", ["release", "overbom", "appr", "close", "issue"], RIGHT["issue"]),
    "director": ("R", "Plant Director", ["overbom", "appr", "close"], RIGHT["appr"]),
    "store": ("R", "Storekeeper", ["issue", "gr", "prc", "dlv"], RIGHT["prc"]),
}
RELATIONS = [("release", "reserve", "«include»"), ("above", "issue", "«extend»")]


def rx_of(col):
    return MRX if col == "M" else RX


def ellipse_edge(cx, cy, rx, px, py):
    dx, dy = px - cx, py - cy
    t = 1 / math.sqrt((dx / rx) ** 2 + (dy / RY) ** 2)
    return cx + dx * t, cy + dy * t


def stick(x, y, label):
    s = [f'<circle cx="{x}" cy="{y - 50}" r="15" fill="#fff" stroke="{INK}" stroke-width="2.4"/>',
         line([(x, y - 35), (x, y + 6)], width=2.4), line([(x - 27, y - 20), (x + 27, y - 20)], width=2.4),
         line([(x - 21, y + 42), (x, y + 6), (x + 21, y + 42)], width=2.4),
         text(x, y + 72 + (12 if "\n" in label else 0), label, size=ACTOR_FONT, weight="600",
              style='stroke="#fff" stroke-width="7" paint-order="stroke"')]
    return "".join(s)


def use_case_svg():
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{UC_W}" height="{UC_H}" viewBox="0 0 {UC_W} {UC_H}">',
           DEFS, f'<rect width="{UC_W}" height="{UC_H}" fill="#fff"/>',
           f'<rect x="190" y="20" width="1150" height="{UC_H - 40}" fill="#fafbfc" stroke="{INK}" stroke-width="2.4"/>',
           text(210, 56, "OmniPlant", size=28, anchor="start", weight="700")]
    ax = {"L": 88, "R": 1470}
    for side, label, ucs, y in ACTORS.values():
        y = y if y is not None else mean(ucs)
        sx = ax[side] + (30 if side == "L" else -30)
        for uc in ucs:
            col, uy = USE_CASES[uc]
            ex = COL[col] - RX if side == "L" else COL[col] + RX   # nối vào đầu mút ngoài: đường không cắt qua oval
            out.append(line([(sx, y - 16), (ex, uy)]))
    for a, b, stereo in RELATIONS:
        (ca, ya), (cb, yb) = USE_CASES[a], USE_CASES[b]
        xa, xb = COL[ca], COL[cb]
        p1 = ellipse_edge(xa, ya, rx_of(ca), xb, yb)
        p2 = ellipse_edge(xb, yb, rx_of(cb), xa, ya)
        out.append(line([p1, p2], dash=True, arrow=True))
        mx, my = (p1[0] + p2[0]) / 2, (p1[1] + p2[1]) / 2
        dx, dy = (0, -22) if ya == yb else (-58, -12)
        out.append(text(mx + dx, my + dy, stereo, size=20, style='font-style="italic"'))
    for uc, (col, y) in USE_CASES.items():
        out.append(f'<ellipse cx="{COL[col]}" cy="{y}" rx="{rx_of(col)}" ry="{RY}" fill="#fff" stroke="{INK}" stroke-width="2"/>')
        out.append(text(COL[col], y, LABELS[uc], size=UC_FONT))
    for side, label, ucs, y in ACTORS.values():
        out.append(stick(ax[side], y if y is not None else mean(ucs), label))
    out.append("</svg>")
    return "".join(out), UC_W, UC_H


# ---------------------------------------------------------------- activity diagram with swimlanes
LANES = ["Sales\nOfficer", "Production\nPlanner", "Purchasing\nOfficer", "Storekeeper", "QC\nInspector",
         "Production\nSupervisor", "Production\nWorker"]
LW, HEAD = 228, 74
BW, BH = 210, 82
ACT_FONT = 21
SW_W = LW * len(LANES)
SMALL_ROWS = {0, 4, 9, 16, 21}            # hàng chỉ có nút nhỏ (bắt đầu, thanh fork/join, kết thúc)
ROW_H = [58 if r in SMALL_ROWS else 104 for r in range(22)]


def lx(lane):
    return lane * LW + LW / 2


def ry(row):
    return HEAD + 14 + sum(ROW_H[:row]) + ROW_H[row] / 2


S, PL, PU, ST, QC, SU, WK = range(7)
NODES = {
    # id: (kind, lane, row, label)  kinds: start, end, flowend, act, dec, bar (lane = (from, to))
    "start": ("start", S, 0, ""),
    "a1": ("act", S, 1, "Create sales\norder"),
    "a2": ("act", S, 2, "Confirm order;\nreserve available\nfinished goods"),
    "d1": ("dec", S, 3, ""),
    "a3": ("act", PL, 3, "Run commercial\nMRP"),
    "f1": ("bar", (PL, PU), 4, ""),
    "a4": ("act", PL, 5, "Convert MAKE\nproposals to\nwork orders"),
    "a5": ("act", PU, 5, "Convert BUY\nproposals to\npurchase orders"),
    "a6": ("act", PL, 6, "Review capacity\nand schedule"),
    "a7": ("act", PU, 6, "Confirm\npurchase order"),
    "a8": ("act", ST, 7, "Post goods\nreceipt (stock\non HOLD)"),
    "a9": ("act", QC, 8, "Inspect incoming\ngoods: accept\nor reject"),
    "j1": ("bar", (PL, SU), 9, ""),
    "a10": ("act", SU, 10, "Reserve all\nmaterial; release\nwork order"),
    "a11": ("act", ST, 11, "Issue material\nby lot (FEFO)"),
    "a12": ("act", WK, 12, "Report good,\nscrap, rework\nand time"),
    "a13": ("act", ST, 13, "Create\nproduction\nreceipt"),
    "a14": ("act", SU, 14, "Approve receipt\n(stock on HOLD)"),
    "a15": ("act", QC, 15, "Inspect\nfinished goods"),
    "f2": ("bar", (ST, SU), 16, ""),
    "m1": ("dec", ST, 17, ""),
    "a16": ("act", SU, 17, "Calculate cost\nand close\nwork order"),
    "fe": ("flowend", SU, 18, ""),
    "a17": ("act", ST, 18, "Deliver\nfinished goods"),
    "a18": ("act", S, 19, "Invoice\ndelivered\nquantity"),
    "a19": ("act", S, 20, "Record\ncustomer\npayment"),
    "end": ("end", S, 21, ""),
}
EDGES = [("start", "a1"), ("a1", "a2"), ("a2", "d1"), ("d1", "a3", "[shortage]"), ("d1", "m1", "[covered by\nreserved\nstock]"),
         ("a3", "f1"), ("f1", "a4"), ("f1", "a5"), ("a4", "a6"), ("a5", "a7"), ("a7", "a8"), ("a8", "a9"),
         ("a6", "j1"), ("a9", "j1"), ("j1", "a10"), ("a10", "a11"), ("a11", "a12"), ("a12", "a13"), ("a13", "a14"),
         ("a14", "a15"), ("a15", "f2"), ("f2", "m1"), ("f2", "a16"), ("a16", "fe"), ("m1", "a17"), ("a17", "a18"),
         ("a18", "a19"), ("a19", "end")]
HALF = {"start": 14, "end": 17, "flowend": 15, "act": BH / 2, "dec": 22, "bar": 5}


def edge_pts(a, b):
    ka, la, ra, _ = NODES[a]
    kb, lb, rb, _ = NODES[b]
    ya, yb = ry(ra), ry(rb)
    if a == "d1" and b == "a3":
        return [(lx(S) + 22, ya), (lx(PL) - BW / 2, yb)]
    if a == "d1" and b == "m1":
        return [(lx(S), ya + 22), (lx(S), yb), (lx(ST) - 22, yb)]
    xa = lx(lb) if ka == "bar" else lx(la)
    xb = lx(la) if kb == "bar" else lx(lb)
    y1, y2 = ya + HALF[ka], yb - HALF[kb]
    if abs(xa - xb) < 1:
        return [(xa, y1), (xb, y2)]
    ym = (y1 + y2) / 2
    return [(xa, y1), (xa, ym), (xb, ym), (xb, y2)]


def swimlane_svg():
    h = int(ry(21) + 50)
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{SW_W}" height="{h}" viewBox="0 0 {SW_W} {h}">', DEFS,
           f'<rect width="{SW_W}" height="{h}" fill="#fff"/>']
    for k, name in enumerate(LANES):
        fill = "#f6f8fa" if k % 2 == 0 else "#ffffff"
        out.append(f'<rect x="{k * LW}" y="0" width="{LW}" height="{h}" fill="{fill}" stroke="{INK}" stroke-width="2"/>')
        out.append(f'<rect x="{k * LW}" y="0" width="{LW}" height="{HEAD}" fill="#e5e9ef" stroke="{INK}" stroke-width="2"/>')
        out.append(text(lx(k), HEAD / 2, name, size=22, weight="700"))
    for e in EDGES:
        pts = edge_pts(e[0], e[1])
        out.append(line(pts, arrow=True))
        if len(e) > 2:
            if e[1] == "a3":
                out.append(text(lx(S) + 22 + 8, pts[0][1] - 22, e[2], size=19, anchor="start", style='font-style="italic"'))
            else:
                out.append(text(pts[0][0] + 12, ry(10), e[2], size=19, anchor="start", style='font-style="italic"'))
    for kind, lane, row, label in NODES.values():
        y = ry(row)
        if kind == "act":
            x = lx(lane)
            out.append(f'<rect x="{x - BW / 2}" y="{y - BH / 2}" width="{BW}" height="{BH}" rx="20" fill="#fff" stroke="{INK}" stroke-width="2"/>')
            out.append(text(x, y, label, size=ACT_FONT))
        elif kind == "dec":
            x = lx(lane)
            out.append(f'<polygon points="{x},{y - 22} {x + 22},{y} {x},{y + 22} {x - 22},{y}" fill="#fff" stroke="{INK}" stroke-width="2"/>')
        elif kind == "bar":
            x1, x2 = lx(lane[0]) - 60, lx(lane[1]) + 60
            out.append(f'<rect x="{x1}" y="{y - 5}" width="{x2 - x1}" height="10" fill="{INK}"/>')
        elif kind == "start":
            out.append(f'<circle cx="{lx(lane)}" cy="{y}" r="14" fill="{INK}"/>')
        elif kind == "end":
            out.append(f'<circle cx="{lx(lane)}" cy="{y}" r="17" fill="#fff" stroke="{INK}" stroke-width="2.4"/>'
                       f'<circle cx="{lx(lane)}" cy="{y}" r="10" fill="{INK}"/>')
        elif kind == "flowend":
            x, r = lx(lane), 15
            d = r * 0.707
            out.append(f'<circle cx="{x}" cy="{y}" r="{r}" fill="#fff" stroke="{INK}" stroke-width="2.4"/>'
                       + line([(x - d, y - d), (x + d, y + d)], width=2.4) + line([(x - d, y + d), (x + d, y - d)], width=2.4))
    out.append("</svg>")
    return "".join(out), SW_W, h


# ---------------------------------------------------------------- sequence diagrams (mục 3.7.2)
# Mỗi bước: ("msg", from, to, label) gọi đồng bộ · ("ret", from, to, label) trả về (nét đứt) · ("self", p, label)
# · ("note", p_from, p_to, label) · ("alt", guard) / ("else", guard) / ("end",) cho khối alt.
SEQ_W, SEQ_FONT, SEQ_HEAD = 1600, 20, 70
HALO = 'stroke="#fff" stroke-width="6" paint-order="stroke"'

SEQUENCES = {
    "uml-sequence-goods-receipt": (
        ["Storekeeper", "QC Inspector", "Web UI", "REST API", "Purchasing\nservice", "Inventory\nservice", "PostgreSQL"],
        [("msg", 0, 2, "Create draft receipt for PO lines"),
         ("msg", 2, 3, "POST /goods-receipts"),
         ("msg", 3, 4, "createDraft: check permission"),
         ("msg", 4, 6, "Insert DRAFT receipt (no stock effect)"),
         ("ret", 3, 2, "201 Created (DRAFT)"),
         ("msg", 0, 2, "Post receipt"),
         ("msg", 2, 3, "POST /goods-receipts/{id}/post\n(expectedVersion, Idempotency-Key)"),
         ("msg", 3, 4, "post: check permission, version, key"),
         ("msg", 4, 6, "Lock PO lines; check open quantity"),
         ("msg", 4, 5, "Receive into a new lot on HOLD"),
         ("msg", 5, 6, "Stock movement and balance (HOLD)"),
         ("msg", 4, 6, "Receipt POSTED; PO status; audit entry"),
         ("ret", 3, 2, "200 OK (POSTED)"),
         ("msg", 1, 2, "Decide accepted / rejected quantity and reason"),
         ("msg", 2, 3, "POST /goods-receipts/{id}/lines/{line}/qc\n(expectedVersion, Idempotency-Key)"),
         ("msg", 3, 4, "decide: check permission, version, key"),
         ("msg", 4, 5, "Split lot: accepted → AVAILABLE,\nrejected → REJECTED"),
         ("msg", 5, 6, "Movements and balances"),
         ("msg", 4, 6, "Immutable quality decision; audit entry"),
         ("ret", 3, 2, "200 OK (decision recorded)"),
         ("note", 5, 6, "Only the accepted child lot is available\nto MRP, reservation and issue")]),
    "uml-sequence-delivery-invoice-payment": (
        ["Storekeeper", "Sales Officer", "REST API", "Delivery\nservice", "Billing\nservice", "Sales\nservice", "PostgreSQL"],
        [("msg", 0, 2, "POST /deliveries (order, source lots, quantities)"),
         ("msg", 2, 3, "create: check permission;\nclaim quantity (no stock effect)"),
         ("msg", 0, 2, "POST /deliveries/{id}/post\n(expectedVersion, Idempotency-Key)"),
         ("msg", 2, 3, "post: check permission, version, key"),
         ("msg", 3, 6, "Lock order line; re-check quota and AVAILABLE\nstock; issue stock; audit entry"),
         ("ret", 2, 0, "200 OK (delivery POSTED)"),
         ("msg", 1, 2, "POST /sales-invoices (posted delivery lines)"),
         ("msg", 2, 4, "create: check permission;\nquantity ≤ delivered − invoiced"),
         ("self", 4, "amount = round((billed + qty) × locked price)\n− amount billed before"),
         ("msg", 1, 2, "POST /sales-invoices/{id}/post\n(expectedVersion, Idempotency-Key)"),
         ("msg", 2, 4, "post: check permission, version, key"),
         ("msg", 4, 6, "Invoice POSTED (receivable); audit entry"),
         ("msg", 1, 2, "POST /customer-payments (allocations), then /post"),
         ("msg", 2, 4, "post: check permission, version, key"),
         ("msg", 4, 6, "Lock invoices; allocation ≤ outstanding;\naudit entry"),
         ("msg", 1, 2, "GET /sales-orders/{id}/fulfillment-summary"),
         ("msg", 2, 5, "Read order progress"),
         ("ret", 5, 2, "QC-accepted, delivered, invoiced, paid"),
         ("ret", 2, 1, "Four separate progress figures")]),
    "uml-sequence-work-order-close": (
        ["Supervisor or\nPlant Director", "REST API", "Production cost\nservice", "Work order\nservice", "PostgreSQL"],
        [("msg", 0, 1, "GET /work-orders/{id}/cost-checklist"),
         ("msg", 1, 2, "Run 11 checks; read source version\n(check permission)"),
         ("ret", 1, 0, "Checklist and source version"),
         ("msg", 0, 1, "POST /work-orders/{id}/cost-runs\n(expectedVersion, sourceVersion, Idempotency-Key)"),
         ("msg", 1, 2, "Calculate preview from the baseline frozen\nat release (check permission, version, key)"),
         ("msg", 2, 4, "Save PREVIEW run (immutable snapshot)"),
         ("ret", 1, 0, "Preview cost"),
         ("msg", 0, 1, "POST /work-orders/{id}/finalize-cost-and-close\n(run, versions, reason, Idempotency-Key)"),
         ("msg", 1, 2, "finalizeAndClose: close right and\ncost-view right; key"),
         ("msg", 2, 4, "Lock work order row; re-check rights\nand version under the lock"),
         ("self", 2, "Recalculate on the server; compare\nwith the preview source"),
         ("alt", "[a check fails or the source changed]"),
         ("ret", 2, 1, "409 CLOSE_BLOCKED / COST_SOURCE_STALE"),
         ("ret", 1, 0, "Refused, with the failing checks"),
         ("else", "[all checks pass]"),
         ("msg", 2, 4, "Run FINALIZED; value-only adjustments"),
         ("msg", 2, 3, "Close work order (same transaction);\naudit entry"),
         ("ret", 1, 0, "200 OK: work order CLOSED"),
         ("end",)]),
}


def sequence_svg(parts, steps):
    n = len(parts)
    gap = (SEQ_W - 220) / (n - 1)
    px = [110 + k * gap for k in range(n)]
    body, y, frags = [], SEQ_HEAD + 50, []
    num = 0

    def label_h(s):
        return s.count("\n") * SEQ_FONT * 1.2

    for st in steps:
        kind = st[0]
        if kind in ("msg", "ret"):
            _, a, b, lab = st
            if kind == "msg":
                num += 1
                lab = f"{num}. {lab}"
            y += label_h(lab) + 56
            x1, x2 = px[a], px[b]
            body.append(line([(x1, y), (x2 + (-3 if x2 > x1 else 3), y)], dash=(kind == "ret"), arrow=True))
            tx = min(x1, x2) + 12
            width = max(len(s) for s in lab.split("\n")) * SEQ_FONT * 0.52
            tx = min(tx, SEQ_W - 12 - width)          # nhãn sát mép phải thì lùi vào trong khung
            ty = y - 14 - label_h(lab)
            body.append(text(tx, ty, lab, size=SEQ_FONT, anchor="start", style=HALO).replace("dominant-baseline=\"middle\"", "dominant-baseline=\"middle\""))
        elif kind == "self":
            _, p, lab = st
            num += 1
            lab = f"{num}. {lab}"
            y += 30
            x = px[p]
            h = 34 + label_h(lab)
            body.append(line([(x, y), (x + 46, y), (x + 46, y + h), (x + 3, y + h)], arrow=True))
            body.append(text(x + 58, y + h / 2, lab, size=SEQ_FONT, anchor="start", style=HALO))
            y += h
        elif kind == "note":
            _, a, b, lab = st
            y += 34
            x1, x2 = px[a] - 95, px[b] + 95
            h = 30 + label_h(lab) + SEQ_FONT
            body.append(f'<path d="M{x1},{y} L{x2 - 18},{y} L{x2},{y + 18} L{x2},{y + h} L{x1},{y + h} Z" fill="#fffbea" stroke="{INK}" stroke-width="1.6"/>'
                        f'<path d="M{x2 - 18},{y} L{x2 - 18},{y + 18} L{x2},{y + 18}" fill="none" stroke="{INK}" stroke-width="1.6"/>')
            body.append(text((x1 + x2) / 2, y + h / 2, lab, size=SEQ_FONT - 1))
            y += h
        elif kind == "alt":
            y += 34
            frags.append({"top": y, "guards": [(y, st[1])], "seps": []})
            y += 20
        elif kind == "else":
            y += 30
            frags[-1]["seps"].append(y)
            frags[-1]["guards"].append((y, st[1]))
            y += 10
        elif kind == "end":
            y += 24
            frags[-1]["bottom"] = y
    h = int(y + 50)
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{SEQ_W}" height="{h}" viewBox="0 0 {SEQ_W} {h}">', DEFS,
           f'<rect width="{SEQ_W}" height="{h}" fill="#fff"/>']
    for x, name in zip(px, parts):
        out.append(line([(x, SEQ_HEAD + 8), (x, h - 20)], dash=True, width=1.4))
    for f in frags:
        x1, x2 = 30, SEQ_W - 30
        out.append(f'<rect x="{x1}" y="{f["top"]}" width="{x2 - x1}" height="{f["bottom"] - f["top"]}" fill="none" stroke="{INK}" stroke-width="1.8"/>')
        out.append(f'<path d="M{x1},{f["top"]} L{x1 + 58},{f["top"]} L{x1 + 58},{f["top"] + 18} L{x1 + 48},{f["top"] + 28} L{x1},{f["top"] + 28} Z" fill="#fff" stroke="{INK}" stroke-width="1.8"/>')
        out.append(text(x1 + 27, f["top"] + 14, "alt", size=SEQ_FONT, weight="700"))
        for sy in f["seps"]:
            out.append(line([(x1, sy), (x2, sy)], dash=True, width=1.6))
        for gy, g in f["guards"]:
            out.append(text(x1 + 70, gy + 15, g, size=SEQ_FONT - 1, anchor="start", style='font-style="italic" ' + HALO))
    out += body
    for x, name in zip(px, parts):
        out.append(f'<rect x="{x - 100}" y="8" width="200" height="{SEQ_HEAD}" fill="#eef1f5" stroke="{INK}" stroke-width="2"/>')
        out.append(text(x, 8 + SEQ_HEAD / 2, name, size=SEQ_FONT + 1, weight="700"))
    out.append("</svg>")
    return "".join(out), SEQ_W, h


# ---------------------------------------------------------------- state machine diagrams (mục 3.7.1)
# Toạ độ đặt tay, luồng chính đi từ trên xuống. Mỗi hình là một dict:
#   states:  id -> (x, y, label[, "derived"])          hộp bo góc; "derived" = viền đứt (trạng thái suy ra, không lưu)
#   pseudo:  id -> (kind, x, y)                         kind: init · final · choice
#   comps:   id -> (x1, y1, x2, y2, title)              trạng thái lồng (composite); dùng được làm đầu/cuối mũi tên
#   edges:   (from, to, label, opts)                    opts: via=[điểm gấp], lab=(x, y, anchor), p1/p2=điểm đầu/cuối cố định
#   notes:   (x, y, w, text, (ax, ay) | None)            hộp ghi chú UML, nét đứt nối tới điểm (ax, ay)
ST_FONT, ST_H = 22, 58


def st_box(label):
    lines = label.split("\n")
    w = max(len(s) for s in lines) * ST_FONT * 0.62 + 44
    return w, ST_H + (len(lines) - 1) * ST_FONT * 1.2


def st_shape(spec, nid):
    """(cx, cy, kind, hw, hh) của một nút."""
    if nid in spec.get("states", {}):
        x, y, label = spec["states"][nid][:3]
        w, h = st_box(label)
        return x, y, "box", w / 2, h / 2
    if nid in spec.get("pseudo", {}):
        kind, x, y = spec["pseudo"][nid]
        r = {"init": 14, "final": 17, "choice": 22}[kind]
        return x, y, ("diamond" if kind == "choice" else "circle"), r, r
    x1, y1, x2, y2, _ = spec["comps"][nid]
    return (x1 + x2) / 2, (y1 + y2) / 2, "box", (x2 - x1) / 2, (y2 - y1) / 2


def st_border(spec, nid, px, py):
    cx, cy, kind, hw, hh = st_shape(spec, nid)
    dx, dy = px - cx, py - cy
    if abs(dx) < 1e-6 and abs(dy) < 1e-6:
        return cx, cy
    if kind == "box":
        t = min(hw / abs(dx) if dx else 1e9, hh / abs(dy) if dy else 1e9)
    elif kind == "diamond":
        t = 1 / (abs(dx) / hw + abs(dy) / hh)
    else:
        t = hw / math.hypot(dx, dy)
    return cx + dx * t, cy + dy * t


def state_svg(spec):
    W, H = spec["size"]
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">', DEFS,
           f'<rect width="{W}" height="{H}" fill="#fff"/>']
    for x1, y1, x2, y2, title in spec.get("comps", {}).values():
        out.append(f'<rect x="{x1}" y="{y1}" width="{x2 - x1}" height="{y2 - y1}" rx="22" fill="#f6f8fa" stroke="{INK}" stroke-width="2"/>')
        out.append(line([(x1, y1 + 44), (x2, y1 + 44)], width=1.6))
        out.append(text(x1 + 22, y1 + 23, title, size=ST_FONT, anchor="start", weight="700"))
    labels = []
    for e in spec["edges"]:
        a, b, lab = e[:3]
        o = e[3] if len(e) > 3 else {}
        via = o.get("via", [])
        ca, cb = st_shape(spec, a)[:2], st_shape(spec, b)[:2]
        p1 = o.get("p1") or st_border(spec, a, *(via[0] if via else cb))
        p2 = o.get("p2") or st_border(spec, b, *(via[-1] if via else ca))
        if a == b:                                   # tự chuyển: vòng nhỏ qua các điểm via
            p1, p2 = o["p1"], o["p2"]
        out.append(line([p1, *via, p2], arrow=True, width=2))
        if lab:
            if "lab" in o:
                lx_, ly_, anc = o["lab"]
            else:
                pts = [p1, *via, p2]
                k = max(range(len(pts) - 1), key=lambda i: math.dist(pts[i], pts[i + 1]))
                lx_, ly_ = (pts[k][0] + pts[k + 1][0]) / 2 + 12, (pts[k][1] + pts[k + 1][1]) / 2
                anc = "start"
            labels.append(text(lx_, ly_, lab, size=ST_FONT - 2, anchor=anc, style=HALO))
    for x, y, w, note, anchor in spec.get("notes", []):
        nl = note.count("\n") + 1
        h = nl * (ST_FONT - 2) * 1.2 + 26
        if anchor:
            out.append(line([(x + w / 2, y + h / 2), anchor], dash=True, width=1.6))
        out.append(f'<path d="M{x},{y} L{x + w - 20},{y} L{x + w},{y + 20} L{x + w},{y + h} L{x},{y + h} Z" fill="#fffbea" stroke="{INK}" stroke-width="1.8"/>'
                   f'<path d="M{x + w - 20},{y} L{x + w - 20},{y + 20} L{x + w},{y + 20}" fill="none" stroke="{INK}" stroke-width="1.8"/>')
        out.append(text(x + w / 2, y + h / 2, note, size=ST_FONT - 2))
    for nid, st in spec.get("states", {}).items():
        x, y, label = st[:3]
        w, h = st_box(label)
        dash = ' stroke-dasharray="8,6"' if len(st) > 3 and st[3] == "derived" else ""
        out.append(f'<rect x="{x - w / 2}" y="{y - h / 2}" width="{w}" height="{h}" rx="18" fill="#eef1f5" stroke="{INK}" stroke-width="2.2"{dash}/>')
        out.append(text(x, y, label, size=ST_FONT, weight="700"))
    for kind, x, y in spec.get("pseudo", {}).values():
        if kind == "init":
            out.append(f'<circle cx="{x}" cy="{y}" r="14" fill="{INK}"/>')
        elif kind == "final":
            out.append(f'<circle cx="{x}" cy="{y}" r="17" fill="#fff" stroke="{INK}" stroke-width="2.4"/><circle cx="{x}" cy="{y}" r="10" fill="{INK}"/>')
        else:
            out.append(f'<polygon points="{x},{y - 22} {x + 22},{y} {x},{y + 22} {x - 22},{y}" fill="#fff" stroke="{INK}" stroke-width="2"/>')
    out += labels
    out.append("</svg>")
    return "".join(out), W, H


STATES = {
    "uml-state-sales-order": {
        "size": (1180, 880),
        "states": {"DRAFT": (430, 150, "DRAFT"), "CONFIRMED": (430, 330, "CONFIRMED"),
                   "INPROD": (190, 530, "IN_PRODUCTION"), "PART": (770, 530, "PARTIALLY_FULFILLED"),
                   "FUL": (430, 730, "FULFILLED"), "CANC": (980, 240, "CANCELLED")},
        "pseudo": {"i": ("init", 430, 40), "f1": ("final", 430, 840), "f2": ("final", 980, 400)},
        "edges": [("i", "DRAFT", "create", {"lab": (450, 88, "start")}),
                  ("DRAFT", "CONFIRMED", "confirm [customer and\nitems active] / create\nplanning demand", {"lab": (412, 240, "end")}),
                  ("DRAFT", "CANC", "cancel", {"lab": (720, 168, "middle")}),
                  ("CONFIRMED", "CANC", "cancel [no open delivery] /\nrelease holds and demand", {"lab": (735, 330, "middle")}),
                  ("CONFIRMED", "INPROD", "work order\nallocated", {"lab": (300, 418, "end")}),
                  ("CONFIRMED", "PART", "QC-accepted output\nallocated", {"lab": (575, 418, "start")}),
                  ("INPROD", "PART", "QC-accepted\noutput allocated", {"lab": (462, 583, "middle")}),
                  ("INPROD", "FUL", "every line fulfilled", {"lab": (285, 645, "end")}),
                  ("PART", "FUL", "every line fulfilled", {"lab": (625, 645, "start")}),
                  ("FUL", "f1", ""), ("CANC", "f2", "")]},
    "uml-state-purchase-order": {
        "size": (1220, 860),
        "states": {"DRAFT": (470, 140, "DRAFT"), "CONF": (470, 320, "CONFIRMED"),
                   "PART": (470, 520, "PARTIALLY_RECEIVED"), "FULL": (470, 720, "FULLY_RECEIVED"),
                   "CANC": (1000, 140, "CANCELLED"), "CLOSED": (1000, 520, "CLOSED")},
        "pseudo": {"i": ("init", 470, 40), "f1": ("final", 1000, 260), "f2": ("final", 1000, 640)},
        "edges": [("i", "DRAFT", ""),
                  ("DRAFT", "CONF", "confirm [every\nline priced]", {"lab": (488, 230, "start")}),
                  ("DRAFT", "CANC", "cancel", {"lab": (760, 120, "middle")}),
                  ("CONF", "CANC", "cancel with reason\n[no draft receipt]", {"lab": (790, 270, "start")}),
                  ("CONF", "PART", "post receipt\n(part)", {"p1": (430, 349), "p2": (430, 491), "lab": (418, 420, "end")}),
                  ("PART", "CONF", "reverse\nreceipt", {"p1": (510, 491), "p2": (510, 349), "lab": (522, 420, "start")}),
                  ("PART", "FULL", "post receipt\n(rest)", {"p1": (430, 549), "p2": (430, 691), "lab": (418, 620, "end")}),
                  ("FULL", "PART", "reverse\nreceipt", {"p1": (510, 691), "p2": (510, 549), "lab": (522, 620, "start")}),
                  ("CONF", "FULL", "post receipt (all)", {"via": [(110, 320), (110, 720)], "lab": (122, 520, "start")}),
                  ("CONF", "CLOSED", "close remainder\nwith reason", {"lab": (790, 400, "start")}),
                  ("PART", "CLOSED", "close remainder\nwith reason", {"lab": (760, 560, "middle")}),
                  ("CANC", "f1", ""), ("CLOSED", "f2", "")]},
    "uml-state-posting-document": {
        "size": (1160, 640),
        "states": {"DRAFT": (330, 160, "DRAFT"), "POSTED": (330, 450, "POSTED"), "CANC": (880, 450, "CANCELLED")},
        "pseudo": {"i": ("init", 330, 40), "f1": ("final", 330, 590), "f2": ("final", 880, 590)},
        "edges": [("i", "DRAFT", "create / claim quantity or amount\n(no stock or money effect)", {"lab": (352, 82, "start")}),
                  ("DRAFT", "DRAFT", "edit\n[version]", {"p1": (274, 140), "via": [(150, 140), (150, 182)], "p2": (274, 182), "lab": (138, 161, "end")}),
                  ("DRAFT", "POSTED", "post [version, within quota,\nduplicate key] / stock or\nreceivable effect, once", {"lab": (312, 305, "end")}),
                  ("DRAFT", "CANC", "cancel with reason /\nrelease the claim", {"lab": (640, 270, "start")}),
                  ("POSTED", "CANC", "reverse (goods receipt only)\n[no QC decision yet]", {"lab": (605, 410, "middle")}),
                  ("POSTED", "f1", ""), ("CANC", "f2", "")]},
    "uml-state-work-order": {
        "size": (1180, 1120),
        "comps": {"NR": (40, 70, 780, 400, "Not released")},
        "states": {"DRAFT": (210, 190, "DRAFT"), "PLANNED": (600, 190, "PLANNED"), "BLOCKED": (405, 330, "BLOCKED"),
                   "REL": (405, 520, "RELEASED"), "INP": (405, 690, "IN_PROGRESS"), "COMP": (405, 860, "COMPLETED"),
                   "CLOSED": (405, 1020, "CLOSED"), "CANC": (1000, 520, "CANCELLED")},
        "pseudo": {"i": ("init", 80, 190), "f1": ("final", 640, 1020), "f2": ("final", 1000, 660)},
        "edges": [("i", "DRAFT", ""),
                  ("DRAFT", "PLANNED", "plan", {"lab": (405, 170, "middle")}),
                  ("DRAFT", "BLOCKED", "release\nrefused", {"lab": (268, 290, "end")}),
                  ("PLANNED", "BLOCKED", "release\nrefused", {"lab": (542, 290, "start")}),
                  ("NR", "REL", "release [100% material\nreserved]", {"p1": (405, 400), "lab": (387, 460, "end")}),
                  ("NR", "CANC", "cancel with reason", {"p1": (780, 235), "via": [(1000, 235)], "lab": (890, 215, "middle")}),
                  ("REL", "CANC", "cancel [nothing issued\nor produced]", {"lab": (712, 485, "middle")}),
                  ("REL", "INP", "first issue, operation input\nor output report", {"lab": (423, 605, "start")}),
                  ("INP", "COMP", "cumulative good = planned,\nor complete production", {"lab": (423, 775, "start")}),
                  ("REL", "COMP", "complete\nproduction\n[operations\nfinished;\nshortfall\nneeds reason\nand approval\nright]",
                   {"via": [(70, 520), (70, 860)], "lab": (84, 690, "start")}),
                  ("COMP", "CLOSED", "finalise cost and close\n[checklist passes]", {"lab": (423, 940, "start")}),
                  ("CLOSED", "f1", ""), ("CANC", "f2", "")],
        "notes": [(830, 80, 320, "Every state inside\n\"Not released\" can be\nreleased or cancelled", None)]},
    "uml-state-material-issue": {
        "size": (1100, 700),
        "states": {"POSTED": (220, 330, "POSTED"), "PEND": (730, 330, "PENDING_APPROVAL"),
                   "REJ": (560, 540, "REJECTED"), "CANC": (920, 540, "CANCELLED")},
        "pseudo": {"i": ("init", 480, 40), "c": ("choice", 480, 140), "f1": ("final", 220, 470),
                   "f2": ("final", 560, 660), "f3": ("final", 920, 660)},
        "edges": [("i", "c", "create issue", {"lab": (498, 88, "start")}),
                  ("c", "POSTED", "[within BOM]", {"p1": (458, 140), "via": [(220, 140)], "lab": (330, 120, "middle")}),
                  ("c", "PEND", "[above BOM]", {"p1": (502, 140), "via": [(730, 140)], "lab": (620, 120, "middle")}),
                  ("PEND", "POSTED", "approve [approval right; own\nrequest needs override right;\nstock re-checked]", {"lab": (475, 252, "middle")}),
                  ("PEND", "REJ", "reject with\nreason", {"lab": (618, 440, "end")}),
                  ("PEND", "CANC", "requester withdraws\nwith reason", {"lab": (842, 440, "start")}),
                  ("POSTED", "f1", ""), ("REJ", "f2", ""), ("CANC", "f3", "")]},
    "uml-state-production-receipt": {
        "size": (1120, 820),
        "states": {"DRAFT": (360, 150, "DRAFT"), "PEND": (360, 360, "PENDING_APPROVAL"),
                   "APPR": (200, 600, "APPROVED"), "REJ": (720, 600, "REJECTED"), "CANC": (900, 255, "CANCELLED")},
        "pseudo": {"i": ("init", 360, 40), "f1": ("final", 200, 760), "f2": ("final", 720, 760), "f3": ("final", 900, 400)},
        "edges": [("i", "DRAFT", "create [within good output\nnot yet received]", {"lab": (380, 84, "start")}),
                  ("DRAFT", "PEND", "submit\n(creator)", {"p1": (310, 179), "p2": (310, 331), "lab": (296, 255, "end")}),
                  ("PEND", "DRAFT", "withdraw with\nreason (creator)", {"p1": (410, 331), "p2": (410, 179), "lab": (424, 255, "start")}),
                  ("DRAFT", "CANC", "cancel with reason\n(creator)", {"lab": (650, 160, "start")}),
                  ("PEND", "CANC", "cancel with reason\n(creator)", {"lab": (690, 345, "start")}),
                  ("PEND", "APPR", "approve / stock\nreceived on HOLD", {"lab": (262, 480, "end")}),
                  ("PEND", "REJ", "reject with\nreason", {"lab": (560, 480, "start")}),
                  ("APPR", "f1", ""), ("REJ", "f2", ""), ("CANC", "f3", "")],
        "notes": [(270, 690, 390, "The quality state of an\nAPPROVED receipt is derived\nfrom its QC decisions\n(next figure)", (262, 629))]},
    "uml-state-production-receipt-quality": {
        "size": (1100, 640),
        "comps": {"A": (20, 20, 1080, 620, "APPROVED: quality state (derived from QC decisions)")},
        "states": {"NS": (550, 140, "NOT_STARTED"), "ACC": (190, 340, "ACCEPTED"), "PART": (550, 340, "PARTIAL"),
                   "REJ": (910, 340, "REJECTED"), "MIX": (550, 540, "MIXED")},
        "pseudo": {"i": ("init", 300, 140)},
        "edges": [("i", "NS", ""),
                  ("NS", "ACC", "all accepted", {"lab": (300, 228, "end")}),
                  ("NS", "PART", "decision,\nquantity still\npending", {"lab": (568, 240, "start")}),
                  ("NS", "REJ", "all rejected", {"lab": (800, 228, "start")}),
                  ("PART", "ACC", "rest accepted,\nnone rejected", {"lab": (380, 300, "middle")}),
                  ("PART", "REJ", "rest rejected,\nnone accepted", {"lab": (720, 300, "middle")}),
                  ("PART", "MIX", "rest decided,\nsome rejected", {"lab": (568, 442, "start")}),
                  ("PART", "PART", "further\ndecision", {"p1": (480, 369), "via": [(480, 430), (440, 430), (440, 369)], "p2": (468, 369), "lab": (428, 440, "end")})]},
    "uml-state-inventory-lot": {
        "size": (1160, 780),
        "states": {"AV": (240, 330, "AVAILABLE"), "HOLD": (760, 330, "HOLD"), "REJ": (760, 560, "REJECTED"),
                   "EXP": (240, 560, "EXPIRED", "derived")},
        "pseudo": {"i": ("init", 500, 40), "c": ("choice", 500, 140)},
        "edges": [("i", "c", "create lot", {"lab": (518, 88, "start")}),
                  ("c", "AV", "[manual inventory\nreceipt]", {"p1": (478, 140), "via": [(240, 140)], "lab": (360, 182, "middle")}),
                  ("c", "HOLD", "[goods receipt posted or\nproduction receipt approved]", {"p1": (522, 140), "via": [(760, 140)], "lab": (630, 182, "middle")}),
                  ("HOLD", "AV", "whole-lot QC accept, or manual\nchange [no QC pending, not expired]", {"p1": (711, 312), "p2": (323, 312), "lab": (517, 270, "middle")}),
                  ("AV", "HOLD", "manual change\n[no reservation]", {"p1": (323, 350), "p2": (711, 350), "lab": (517, 390, "middle")}),
                  ("HOLD", "REJ", "whole-lot\nQC reject", {"lab": (778, 445, "start")}),
                  ("AV", "EXP", "expiry date passes\n(derived when read)", {"lab": (258, 445, "start")})],
        "notes": [(830, 180, 310, "Partial QC creates child\nlots (-A AVAILABLE,\n-R REJECTED); the\nparent stays HOLD", (802, 300)),
                  (60, 660, 520, "Excluded from MRP, reservation, issue and delivery", (240, 589))]},
}


# ---------------------------------------------------------------- deployment diagram (mục 3.13)
def node3d(x, y, w, h, title, body):
    d = 16
    s = [f'<path d="M{x},{y} L{x + d},{y - d} L{x + w + d},{y - d} L{x + w},{y} Z" fill="#dde3ea" stroke="{INK}" stroke-width="2"/>',
         f'<path d="M{x + w},{y} L{x + w + d},{y - d} L{x + w + d},{y + h - d} L{x + w},{y + h} Z" fill="#c9d1db" stroke="{INK}" stroke-width="2"/>',
         f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="#eef1f5" stroke="{INK}" stroke-width="2"/>',
         text(x + w / 2, y + 30, title, size=22, weight="700"),
         text(x + w / 2, y + 58 + (body.count("\n")) * 13, body, size=19)]
    return "".join(s)


def deployment_svg():
    W, H = 1500, 760
    out = [f'<svg xmlns="http://www.w3.org/2000/svg" width="{W}" height="{H}" viewBox="0 0 {W} {H}">', DEFS,
           f'<rect width="{W}" height="{H}" fill="#fff"/>']
    nodes = {
        "browser": (40, 300, 300, 150, "«device» Browser", "User of one\nbusiness role"),
        "vercel": (420, 290, 340, 170, "«cloud» Vercel", "Next.js frontend\nproxy /api/backend"),
        "render": (860, 290, 360, 170, "«cloud» Render", "Docker container\nSpring Boot API (Java 17)\nunder /api"),
        "pg": (700, 590, 300, 130, "«database» PostgreSQL 16", "Business data,\nFlyway schema"),
        "redis": (1080, 590, 300, 130, "«database» Redis 7", "Tokens, sessions,\nrate limits"),
        "smtp": (1060, 60, 320, 130, "«external» SMTP server", "Activation and\npassword codes"),
    }
    labels = []
    links = [("browser", "vercel", "HTTPS", None), ("vercel", "render", "HTTPS", None),
             ("render", "pg", "JDBC", None), ("render", "redis", "Redis protocol", None), ("render", "smtp", "SMTP", None)]
    for a, b, lab, _ in links:
        xa, ya, wa, ha = nodes[a][:4]
        xb, yb, wb, hb = nodes[b][:4]
        ca, cb = (xa + wa / 2, ya + ha / 2), (xb + wb / 2, yb + hb / 2)
        if abs(ca[1] - cb[1]) < 5:
            p1, p2 = (xa + wa + 16, ca[1]), (xb, cb[1])
            lp = ((p1[0] + p2[0]) / 2, ca[1] - 16, "middle")
        elif cb[1] > ca[1]:
            p1, p2 = (cb[0] if xa <= cb[0] <= xa + wa else ca[0] - 60, ya + ha), (cb[0], yb)
            p1 = (min(max(cb[0], xa + 20), xa + wa - 20), ya + ha)
            p2 = (p1[0] if xb <= p1[0] <= xb + wb else cb[0], yb - 16)
            lp = (p1[0] + 10, (p1[1] + p2[1]) / 2, "start")
        else:
            p1 = (min(max(cb[0], xa + 20), xa + wa - 20), ya)
            p2 = (p1[0] if xb <= p1[0] <= xb + wb else cb[0], yb + hb)
            lp = (p1[0] + 10, (p1[1] + p2[1]) / 2, "start")
        out.append(line([p1, p2], arrow=True, width=2))
        labels.append(text(lp[0], lp[1], lab, size=19, anchor=lp[2], style=HALO))
    for x, y, w, h, title, body in nodes.values():
        out.append(node3d(x, y, w, h, title, body))
    out += labels
    out.append("</svg>")
    return "".join(out), W, H


def render(name, svg, w, h):
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / f"{name}.svg").write_text(svg, encoding="utf-8")
    browser = next(b for b in BROWSERS if Path(b).exists())
    with tempfile.TemporaryDirectory() as tmp:
        page = Path(tmp) / "p.html"
        page.write_text(f'<!doctype html><html><body style="margin:0">{svg}</body></html>', encoding="utf-8")
        png = OUT / f"{name}.png"
        subprocess.run([browser, "--headless=new", "--disable-gpu", "--hide-scrollbars", f"--user-data-dir={Path(tmp) / 'p'}",
                        "--force-device-scale-factor=2", f"--window-size={w},{h}", f"--screenshot={png}", page.as_uri()],
                       check=True, capture_output=True, timeout=120)
    print(f"{name}: {w}x{h}")


if __name__ == "__main__":
    import sys
    only = sys.argv[1:]                       # vd: python draw_uml.py uml-state  → chỉ dựng các hình có tên chứa "uml-state"
    jobs = [("uml-use-case", use_case_svg), ("uml-activity-swimlane", swimlane_svg)]
    jobs += [(n, (lambda p=p, s=s: sequence_svg(p, s))) for n, (p, s) in SEQUENCES.items()]
    jobs += [(n, (lambda sp=sp: state_svg(sp))) for n, sp in STATES.items()]
    jobs += [("uml-deployment", deployment_svg)]
    for name, make in jobs:
        if not only or any(o in name for o in only):
            render(name, *make())

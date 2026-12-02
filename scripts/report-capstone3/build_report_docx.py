"""build_report_docx.py — dựng báo cáo Capstone 3 (.docx) từ report/cp3/src/*.md, dùng báo cáo CP2 làm khuôn định dạng.

  python scripts/report-capstone3/build_report_docx.py

Khuôn: file báo cáo CP2 đã nộp ở gốc repo (bìa, kiểu chữ Times New Roman, tiêu đề chương tự đánh số "CHAPTER n.", chú thích
SEQ, mục lục). Bộ dựng giữ bìa và phần đầu của khuôn, thay nội dung, rồi thêm toàn bộ thân bài.

Cú pháp nguồn (Markdown rút gọn):
  # / ## / ###           Heading 1 (chương, tự đánh số) / Heading 2 / Heading 3
  Table: <chú thích>     ngay trên một bảng | … | → chú thích "Table n." + bảng
  ![<chú thích>](<đường dẫn, cho phép *>){width=<cm>}  → ảnh + chú thích "Figure n."
  >> TODO: <ghi chú>     đoạn tô vàng cho nhóm tự chèn/sửa
  - mục                  danh sách gạch đầu dòng;  1. mục → danh sách đánh số
  ``` … ```              khối mã (Consolas)
  @@ABSTRACT, @@ACKNOWLEDGEMENT, @@ABBREVIATIONS   các khối phần đầu (chỉ trong 00-front.md)
  @@REFERENCES, @@REF [n] …, @@APPENDIX, @@APPX <tiêu đề>
Trích dẫn [n] được đánh số lại theo thứ tự xuất hiện đầu tiên (kiểu IEEE); tài liệu không được trích bị bỏ khỏi danh sách.
"""
import copy
import glob
import re
import sys
from pathlib import Path

import docx
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_COLOR_INDEX
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor
from PIL import Image

REPO = Path(__file__).resolve().parents[2]
TEMPLATE = REPO / "CSE 492_OmniPlant ERP Manufacturing_Tran Quoc An_Nguyen Phuc Hau_Dang Cao Cuong_Ha Minh Ngoc.docx"
SRC = REPO / "report" / "cp3" / "src"
OUT = REPO / "report" / "cp3" / "OmniPlant_Capstone_3_Report.docx"
TEXT_WIDTH_CM = 16.0           # A4 21 cm − left 3 cm − right 2 cm
MAX_IMG_HEIGHT_CM = 21.0
BULLET_NUM_ID, NUMBER_NUM_ID = "3", "4"

missing_images = []


# ── citation renumbering ──────────────────────────────────────────────────────
def renumber(body_text, refs):
    order = []
    for m in re.finditer(r"\[(\d+)\](?:\s*[–-]\s*\[(\d+)\])?", body_text):
        a = int(m.group(1)); b = int(m.group(2)) if m.group(2) else a
        for k in range(a, b + 1):
            if k in refs and k not in order:
                order.append(k)
    mapping = {old: i + 1 for i, old in enumerate(order)}
    dropped = sorted(set(refs) - set(order))

    def sub(m):
        a = int(m.group(1)); b = int(m.group(2)) if m.group(2) else a
        news = [mapping[k] for k in range(a, b + 1) if k in mapping]
        if not news:
            return m.group(0)
        if b > a and news == list(range(news[0], news[0] + len(news))):
            return f"[{news[0]}]–[{news[-1]}]"
        return "".join(f"[{n}]" for n in news)
    return sub, mapping, dropped


# ── low-level helpers ─────────────────────────────────────────────────────────
def add_run(p, text, bold=False, italic=False, mono=False, size=None, highlight=None, color=None):
    r = p.add_run(text)
    r.bold = bold or None
    r.italic = italic or None
    if mono:
        r.font.name = "Consolas"
        r._element.rPr.rFonts.set(qn("w:eastAsia"), "Consolas")
        r.font.size = Pt(size or 10)
    elif size:
        r.font.size = Pt(size)
    if highlight:
        r.font.highlight_color = highlight
    if color:
        r.font.color.rgb = color
    return r


def add_inline(p, text, size=None):
    for tok in re.split(r"(\*\*[^*]+\*\*|`[^`]+`|\*[^*]+\*)", text):
        if not tok:
            continue
        if tok.startswith("**"):
            add_run(p, tok[2:-2], bold=True, size=size)
        elif tok.startswith("`"):
            add_run(p, tok[1:-1], mono=True, size=(size - 1 if size else 10.5))
        elif tok.startswith("*") and len(tok) > 2:
            add_run(p, tok[1:-1], italic=True, size=size)
        else:
            add_run(p, tok, size=size)


def set_num(p, num_id, ilvl=0):
    pPr = p._p.get_or_add_pPr()
    numPr = OxmlElement("w:numPr")
    il = OxmlElement("w:ilvl"); il.set(qn("w:val"), str(ilvl))
    ni = OxmlElement("w:numId"); ni.set(qn("w:val"), num_id)
    numPr.append(il); numPr.append(ni)
    pPr.insert(0, numPr) if pPr.find(qn("w:pStyle")) is None else pPr.find(qn("w:pStyle")).addnext(numPr)


def add_field(p, instr, cached):
    r1 = p.add_run(); fc = OxmlElement("w:fldChar"); fc.set(qn("w:fldCharType"), "begin"); r1._r.append(fc)
    r2 = p.add_run(); it = OxmlElement("w:instrText"); it.set(qn("xml:space"), "preserve"); it.text = f" {instr} "
    r2._r.append(it)
    r3 = p.add_run(); fc = OxmlElement("w:fldChar"); fc.set(qn("w:fldCharType"), "separate"); r3._r.append(fc)
    p.add_run(cached)
    r5 = p.add_run(); fc = OxmlElement("w:fldChar"); fc.set(qn("w:fldCharType"), "end"); r5._r.append(fc)


def shade(cell, hex_fill):
    tcPr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd"); shd.set(qn("w:val"), "clear"); shd.set(qn("w:color"), "auto"); shd.set(qn("w:fill"), hex_fill)
    tcPr.append(shd)


def page_break(doc):
    doc.add_paragraph().add_run().add_break(WD_BREAK.PAGE)


# ── document builder ──────────────────────────────────────────────────────────
class Builder:
    def __init__(self, doc, cite_sub):
        self.doc = doc
        self.cite = cite_sub
        self.fig = 0
        self.tab = 0
        self.first_h1 = True

    def c(self, text):
        text = text.replace("✍", "TBD")
        text = re.sub(r"(?:Figure )?\b(FE-\d+[A-Z]?)\b",
                      lambda m: f"Figure {self.labels[m.group(1)]}" if m.group(1) in self.labels else m.group(0), text)
        return re.sub(r"\[(\d+)\](?:\s*[–-]\s*\[(\d+)\])?", self.cite, text)

    def para(self, text, style="Normal"):
        p = self.doc.add_paragraph(style=style)
        add_inline(p, self.c(text))
        return p

    def todo(self, text):
        p = self.doc.add_paragraph(style="Normal")
        p.alignment = WD_ALIGN_PARAGRAPH.LEFT
        add_run(p, "[NHÓM BỔ SUNG] ", bold=True, highlight=WD_COLOR_INDEX.YELLOW, color=RGBColor(0xC0, 0, 0))
        add_run(p, self.c(text), highlight=WD_COLOR_INDEX.YELLOW)  # citations follow the final numbering
        return p

    def heading(self, level, text):
        if level == 1 and not self.first_h1:
            pass  # Heading 1 has page-break-before in the template
        self.first_h1 = False
        return self.doc.add_paragraph(text, style=f"Heading {level}")

    def caption(self, kind, text, keep_next=False):
        p = self.doc.add_paragraph(style="Caption")
        n = self.tab if kind == "Table" else self.fig
        add_run(p, f"{kind} ")
        add_field(p, f"SEQ {kind} \\* ARABIC", str(n))
        add_inline(p, ". " + self.c(text))
        p.paragraph_format.keep_with_next = keep_next
        return p

    def table(self, caption, rows):
        self.tab += 1
        if caption:
            self.caption("Table", caption, keep_next=True)
        header, body = rows[0], rows[1:]
        ncol = len(header)
        t = self.doc.add_table(rows=1 + len(body), cols=ncol)
        t.style = self.doc.styles["Table Grid"]
        size = 9.5 if ncol >= 8 else 10.5
        cm_per_char = 0.205 * size / 10.5
        minw, weight = [], []
        for j in range(ncol):
            cells = [self.c(r[j]) if j < len(r) else "" for r in rows]
            longest = max((len(w) for c_ in cells for w in re.split(r"[\s/]+", c_.replace("**", "")) if w), default=1)
            minw.append(min(6.0, longest * cm_per_char + 0.4))
            weight.append(max(1.0, sum(len(c_) for c_ in cells) / len(cells)))
        if sum(minw) >= TEXT_WIDTH_CM:
            widths_cm = [w * TEXT_WIDTH_CM / sum(minw) for w in minw]
        else:
            desired = [TEXT_WIDTH_CM * w / sum(weight) for w in weight]
            widths_cm = [max(m, d) for m, d in zip(minw, desired)]
            for _ in range(20):  # shrink the flexible columns until the table fits
                over = sum(widths_cm) - TEXT_WIDTH_CM
                if over <= 0.01:
                    break
                flex = [k for k in range(ncol) if widths_cm[k] > minw[k] + 0.01]
                room = sum(widths_cm[k] - minw[k] for k in flex)
                for k in flex:
                    widths_cm[k] -= over * (widths_cm[k] - minw[k]) / room
        widths = [Cm(w) for w in widths_cm]
        for i, r in enumerate(rows):
            for j in range(ncol):
                cell = t.cell(i, j)
                cell.width = widths[j]
                cp = cell.paragraphs[0]
                cp.alignment = WD_ALIGN_PARAGRAPH.LEFT
                cp.paragraph_format.first_line_indent = Cm(0)
                cp.paragraph_format.left_indent = Cm(0)
                cp.paragraph_format.line_spacing = 1.0
                cp.paragraph_format.space_after = Pt(0)
                txt = r[j] if j < len(r) else ""
                if i == 0:
                    add_run(cp, self.c(txt), bold=True, size=size)
                    shade(cell, "D9E2F3")
                else:
                    add_inline(cp, self.c(txt), size=size)
        grid = t._tbl.tblGrid
        for gc, w in zip(grid.findall(qn("w:gridCol")), widths):
            gc.set(qn("w:w"), str(int(w.twips)))
        # repeat header row
        trPr = t.rows[0]._tr.get_or_add_trPr(); h = OxmlElement("w:tblHeader"); h.set(qn("w:val"), "true"); trPr.append(h)
        self.doc.add_paragraph(style="Normal").paragraph_format.space_after = Pt(0)

    def image(self, caption, pattern, width_cm):
        matches = sorted(glob.glob(str(REPO / pattern)))
        if not matches:
            missing_images.append(pattern)
            self.todo(f"Thiếu ảnh: {pattern} — {caption}")
            return
        path = matches[0]
        with Image.open(path) as im:
            w, h = im.size
        width = min(width_cm, TEXT_WIDTH_CM)
        if width * h / w > MAX_IMG_HEIGHT_CM:
            width = MAX_IMG_HEIGHT_CM * w / h
        p = self.doc.add_paragraph(style="Normal")
        p.alignment = WD_ALIGN_PARAGRAPH.CENTER
        p.paragraph_format.keep_with_next = True
        p.paragraph_format.line_spacing = 1.0
        p.add_run().add_picture(path, width=Cm(width))
        self.fig += 1
        self.caption("Figure", LABEL_RE.sub("", caption))

    def code(self, lines):
        for ln in lines:
            p = self.doc.add_paragraph(style="Normal")
            p.alignment = WD_ALIGN_PARAGRAPH.LEFT
            p.paragraph_format.line_spacing = 1.0
            p.paragraph_format.space_after = Pt(0)
            p.paragraph_format.left_indent = Cm(0.5)
            add_run(p, ln if ln else " ", mono=True, size=9)
        self.doc.add_paragraph(style="Normal").paragraph_format.space_after = Pt(0)

    def body(self, text):
        lines = text.split("\n")
        i, pending_caption, numbered = 0, None, False
        while i < len(lines):
            ln = lines[i].rstrip()
            if not ln.strip():
                i += 1; numbered = False; continue
            if ln.startswith("```"):
                j = i + 1; block = []
                while not lines[j].startswith("```"):
                    block.append(lines[j]); j += 1
                self.code(block); i = j + 1; continue
            if ln.startswith("Table: "):
                pending_caption = ln[7:]; i += 1; continue
            if ln.startswith("|"):
                rows = []
                while i < len(lines) and lines[i].startswith("|"):
                    cells = [c.strip() for c in lines[i].strip().strip("|").split("|")]
                    if not all(re.fullmatch(r":?-{3,}:?", c) for c in cells):
                        rows.append(cells)
                    i += 1
                self.table(pending_caption, rows); pending_caption = None; continue
            m = re.match(r"^(#{1,3}) (.+)$", ln)
            if m:
                self.heading(len(m.group(1)), m.group(2).strip()); i += 1; continue
            m = re.match(r"^!\[(.+)\]\((.+?)\)(?:\{width=([\d.]+)\})?$", ln)
            if m:
                self.image(m.group(1), m.group(2), float(m.group(3) or 16)); i += 1; continue
            if ln.startswith(">> TODO"):
                self.todo(ln.split(":", 1)[1].strip() if ":" in ln else ln[3:]); i += 1; continue
            if ln.startswith("@@APPX "):
                self.doc.add_paragraph(ln[7:].strip(), style="Appendix Heading 2"); i += 1; continue
            if ln == "@@APPENDIX":
                p = self.doc.add_paragraph("APPENDIX", style="Title"); p.paragraph_format.page_break_before = True
                i += 1; continue
            if ln.startswith("- "):
                p = self.para(ln[2:]); set_num(p, BULLET_NUM_ID); i += 1; continue
            m = re.match(r"^\d+\. (.+)$", ln)
            if m:
                p = self.para(m.group(1)); set_num(p, NUMBER_NUM_ID); i += 1; continue
            self.para(ln); i += 1


def references_block(doc, refs, mapping):
    p = doc.add_paragraph("REFERENCES", style="Title"); p.paragraph_format.page_break_before = True
    for old, new in sorted(mapping.items(), key=lambda kv: kv[1]):
        rp = doc.add_paragraph(style="Normal")
        rp.alignment = WD_ALIGN_PARAGRAPH.LEFT
        rp.paragraph_format.left_indent = Cm(1.0)
        rp.paragraph_format.first_line_indent = Cm(-1.0)
        add_run(rp, f"[{new}]\t")
        add_inline(rp, refs[old])


# ── template surgery ──────────────────────────────────────────────────────────
def replace_in_runs(paragraph, old, new):
    for r in paragraph.runs:
        if old in r.text:
            r.text = r.text.replace(old, new)
    if old in paragraph.text:  # split across runs: rewrite the first run
        full = paragraph.text.replace(old, new)
        for k, r in enumerate(paragraph.runs):
            r.text = full if k == 0 else ""


def rebuild_front(doc, front):
    body = doc.element.body
    paras = {id(p._p): p for p in doc.paragraphs}
    els = list(body.iterchildren())
    # cover text
    for p in doc.paragraphs[:150]:  # both covers sit before the abstract
        replace_in_runs(p, "Capstone Project 2", "Capstone Project 3")
        if p.text.strip().startswith("Ho Chi Minh City"):
            replace_in_runs(p, "August", "December")

    def title_index(text):
        for k, el in enumerate(els):
            if el.tag == qn("w:p") and id(el) in paras and paras[id(el)].style.name == "Title" \
                    and paras[id(el)].text.strip() == text:
                return k
        raise SystemExit(f"title {text} not found")

    def replace_between(start_title, next_title, new_paras):
        a, b = title_index(start_title), title_index(next_title)
        anchor = els[a]
        # keep a trailing page-break paragraph (if any) right before next title
        victims = []
        for el in els[a + 1:b]:
            if el.tag == qn("w:p") and id(el) in paras and \
                    any(br.get(qn("w:type")) == "page" for br in el.iter(qn("w:br"))) and not paras[id(el)].text.strip():
                continue
            victims.append(el)
        for v in victims:
            body.remove(v)
        for np_ in reversed(new_paras):
            anchor.addnext(np_)

    def mkparas(texts):
        out = []
        for t in texts:
            p = doc.add_paragraph(style="Normal")
            add_inline(p, t)
            out.append(p._p)
        return out

    replace_between("ABSTRACT", "ACKNOWLEDGEMENT", mkparas(front["ABSTRACT"]))
    els = list(body.iterchildren())
    replace_between("ACKNOWLEDGEMENT", "TABLE OF CONTENTS", [])
    els = list(body.iterchildren())
    # acknowledgement paragraphs (TODO lines highlighted)
    ack_anchor = els[title_index("ACKNOWLEDGEMENT")]
    new = []
    for t in front["ACKNOWLEDGEMENT"]:
        p = doc.add_paragraph(style="Normal")
        if t.startswith(">> TODO"):
            add_run(p, "[NHÓM BỔ SUNG] ", bold=True, highlight=WD_COLOR_INDEX.YELLOW, color=RGBColor(0xC0, 0, 0))
            add_run(p, t.split(":", 1)[1].strip(), highlight=WD_COLOR_INDEX.YELLOW)
        else:
            add_inline(p, t)
        new.append(p._p)
    for np_ in reversed(new):
        ack_anchor.addnext(np_)
    els = list(body.iterchildren())

    # TOC / LOF / LOT: replace cached entries with fresh fields
    def field_after(title, instr, hint):
        a = title_index(title)
        k = a + 1
        # remove the cached entries up to the next Title; keep only empty page-break paragraphs
        while k < len(els):
            el = els[k]
            if el.tag == qn("w:p") and id(el) in paras and paras[id(el)].style.name == "Title":
                break
            is_pb = el.tag == qn("w:p") and any(br.get(qn("w:type")) == "page" for br in el.iter(qn("w:br")))
            has_sect = el.find(".//" + qn("w:sectPr")) is not None
            if not ((is_pb and not "".join(t.text or "" for t in el.iter(qn("w:t"))).strip()) or has_sect):
                body.remove(el)
            k += 1
        p = doc.add_paragraph(style="Normal")
        add_field(p, instr, hint)
        els[a].addnext(p._p)

    field_after("TABLE OF CONTENTS", 'TOC \\o "1-3" \\h \\z \\u', "Right-click and choose Update Field to build the table of contents.")
    els = list(body.iterchildren()); paras = {id(p._p): p for p in doc.paragraphs}
    field_after("LIST OF FIGURES", 'TOC \\h \\z \\c "Figure"', "Right-click and choose Update Field to build the list of figures.")
    els = list(body.iterchildren()); paras = {id(p._p): p for p in doc.paragraphs}
    field_after("LIST OF TABLES", 'TOC \\h \\z \\c "Table"', "Right-click and choose Update Field to build the list of tables.")
    els = list(body.iterchildren()); paras = {id(p._p): p for p in doc.paragraphs}

    # abbreviations table: rebuild rows
    t = doc.tables[0]
    while len(t.rows) > 1:
        t._tbl.remove(t.rows[-1]._tr)
    head_w = [c.width for c in t.rows[0].cells]
    for k, (term, meaning) in enumerate(front["ABBREVIATIONS"], 1):
        cells = t.add_row().cells
        for c, v, w in zip(cells, (str(k), term, meaning), head_w):
            c.width = w
            c.paragraphs[0].text = v
            c.paragraphs[0].paragraph_format.first_line_indent = Cm(0)

    # drop everything after the front-matter section break (old chapters), keep the final sectPr
    els = list(body.iterchildren())
    abbr_tbl = t._tbl
    k = els.index(abbr_tbl)
    while k < len(els) and els[k].find(".//" + qn("w:sectPr")) is None:
        k += 1
    for el in els[k + 1:]:
        if el.tag != qn("w:sectPr"):
            body.remove(el)
    final = body.find(qn("w:sectPr"))
    pg = final.find(qn("w:pgNumType"))
    if pg is None:
        pg = OxmlElement("w:pgNumType"); final.append(pg)
    pg.set(qn("w:start"), "1"); pg.set(qn("w:fmt"), "decimal")
    # new paragraphs created by doc.add_paragraph were appended before sectPr: they are inside the moved list already


def parse_front(text):
    out = {"ABSTRACT": [], "ACKNOWLEDGEMENT": [], "ABBREVIATIONS": []}
    cur = None
    for ln in text.split("\n"):
        if ln.startswith("@@"):
            cur = ln[2:].strip(); continue
        if not ln.strip() or cur is None:
            continue
        if cur == "ABBREVIATIONS":
            cells = [c.strip() for c in ln.strip().strip("|").split("|")]
            if cells[0] in ("Term",) or re.fullmatch(r"-+", cells[0]):
                continue
            out[cur].append((cells[0], cells[1]))
        else:
            out[cur].append(ln.strip())
    return out


LABEL_RE = re.compile(r"^(FE-\d+[A-Z]?) — ")


def figure_labels(text):
    """Source captions may start with a label ("FE-07 — ..."); map each label to its figure number."""
    labels = {}
    for k, m in enumerate(re.finditer(r"^!\[(.+)\]\(", text, re.M), start=1):
        lm = LABEL_RE.match(m.group(1))
        if lm:
            labels[lm.group(1)] = k
    return labels


def main():
    files = sorted(SRC.glob("*.md"))
    front = parse_front((SRC / "00-front.md").read_text(encoding="utf-8"))
    chapters = "\n".join(f.read_text(encoding="utf-8") for f in files if f.name != "00-front.md")
    body_text, _, rest = chapters.partition("@@REFERENCES")
    ref_lines, _, appendix = rest.partition("@@APPENDIX")
    refs = {}
    todo_after_refs = []
    for ln in ref_lines.split("\n"):
        m = re.match(r"^@@REF \[(\d+)\] (.+)$", ln)
        if m:
            refs[int(m.group(1))] = m.group(2)
        elif ln.startswith(">> TODO"):
            todo_after_refs.append(ln)
    sub, mapping, dropped = renumber(body_text + "\n" + appendix, refs)
    unknown = sorted({int(x) for x in re.findall(r"\[(\d+)\]", body_text)} - set(refs))

    doc = docx.Document(str(TEMPLATE))
    settings = doc.settings.element
    uf = OxmlElement("w:updateFields"); uf.set(qn("w:val"), "true"); settings.append(uf)
    rebuild_front(doc, front)

    b = Builder(doc, sub)
    b.labels = figure_labels(body_text + "\n" + appendix)
    b.body(body_text)
    references_block(doc, refs, mapping)
    for t in todo_after_refs:
        b.body(t)
    b.body("@@APPENDIX" + appendix)

    # move the final sectPr to the end (python-docx appends before it already; keep as is)
    out = Path(sys.argv[1]) if len(sys.argv) > 1 else OUT  # optional output path, e.g. while the report is open in Word
    out.parent.mkdir(parents=True, exist_ok=True)
    doc.save(str(out))
    print(f"saved {out}")
    print(f"figures {b.fig}, tables {b.tab}, references {len(mapping)} (dropped uncited: {dropped}; unknown cited: {unknown})")
    if missing_images:
        print("MISSING IMAGES:", missing_images)
    print("renumbering:", ", ".join(f"[{o}]→[{n}]" for o, n in sorted(mapping.items(), key=lambda kv: kv[1])))


if __name__ == "__main__":
    sys.exit(main())

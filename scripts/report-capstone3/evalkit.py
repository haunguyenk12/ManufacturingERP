"""evalkit.py — phần dùng chung của authz_matrix.py và perf.py (báo cáo Capstone 3, S2.5a / S2.9a).

Chỉ gọi REST API thật và ĐỌC CSDL qua `docker exec erp-postgres psql` để tra id/phiên bản.
Không ghi SQL. Mọi bằng chứng ghi vào docs/reports/evidence/<ngày>/<loại>/.

Biến môi trường:
  BASE_URL      mặc định http://localhost:18080/api  (backend-eval trong .claude/launch.json)
  EVAL_DB       mặc định manufacturing_erp_eval      (database chỉ dùng để đo, KHÔNG phải DB demo)
  DEMO_PASSWORD mặc định VietWood@2026               (mật khẩu chung của 8 tài khoản trong catalogue.sh)
  ALLOW_WRITES  phải là 1 — cả hai script đều có lời gọi ghi dữ liệu
"""
import datetime as _dt
import hashlib
import json
import os
import platform
import re
import statistics
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
BASE_URL = os.environ.get("BASE_URL", "http://localhost:18080/api").rstrip("/")
EVAL_DB = os.environ.get("EVAL_DB", "manufacturing_erp_eval")
DEMO_PASSWORD = os.environ.get("DEMO_PASSWORD", "VietWood@2026")
PG_CONTAINER = os.environ.get("PG_CONTAINER", "erp-postgres")
PG_USER = os.environ.get("PG_USER", "postgres")
CATALOGUE = REPO / "scripts" / "demo-capstone2" / "catalogue.sh"
MANIFEST = REPO / "demo-capstone2-en-ids.json"

# Database demo dùng cho khách hàng xem — không bao giờ chạy lên nó.
PROTECTED_DBS = {"manufacturing_erp"}


def die(msg):
    print("ERROR: " + msg, file=sys.stderr)
    sys.exit(1)


def guard_writes():
    if os.environ.get("ALLOW_WRITES") != "1":
        die("script này có lời gọi ghi dữ liệu. Chỉ chạy trên database dùng-một-lần và đặt ALLOW_WRITES=1.")
    if EVAL_DB in PROTECTED_DBS:
        die(f"EVAL_DB={EVAL_DB} là database demo — dùng một bản sao (xem README.md).")


# ── CSDL (chỉ đọc) ───────────────────────────────────────────────────────────
def sql(query):
    """Trả về list các dòng, mỗi dòng là list cột (chuỗi)."""
    out = subprocess.run(
        ["docker", "exec", PG_CONTAINER, "psql", "-U", PG_USER, "-d", EVAL_DB, "-tAF", "\x1f", "-c", query],
        capture_output=True, check=True,
    ).stdout.decode("utf-8")
    return [line.split("\x1f") for line in out.splitlines() if line]


def sql_one(query):
    rows = sql(query)
    if len(rows) != 1:
        die(f"mong đợi đúng 1 dòng, nhận {len(rows)}: {query}")
    return rows[0] if len(rows[0]) > 1 else rows[0][0]


# ── HTTP ─────────────────────────────────────────────────────────────────────
class Resp:
    def __init__(self, status, body, ms):
        self.status, self.body, self.ms = status, body, ms

    @property
    def json(self):
        try:
            return json.loads(self.body.decode("utf-8"))
        except ValueError:
            return None

    @property
    def code(self):
        j = self.json
        return j.get("code") if isinstance(j, dict) else None


def request(method, path, token=None, body=None, headers=None):
    """Gửi một request, đo thời gian phía client (perf_counter, ms) từ lúc gửi tới khi đọc hết body."""
    data = None if body is None else json.dumps(body).encode("utf-8")
    req = urllib.request.Request(BASE_URL + path, data=data, method=method)
    if data is not None:
        req.add_header("Content-Type", "application/json; charset=utf-8")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    for k, v in (headers or {}).items():
        req.add_header(k, v)
    t0 = time.perf_counter()
    try:
        with urllib.request.urlopen(req, timeout=120) as r:
            raw = r.read()
            status = r.status
    except urllib.error.HTTPError as e:
        raw = e.read()
        status = e.code
    return Resp(status, raw, (time.perf_counter() - t0) * 1000.0)


def ok(resp, what):
    if not (200 <= resp.status < 300):
        die(f"{what}: HTTP {resp.status} {resp.body[:500]!r}")
    return resp.json["result"]


def login(username):
    r = request("POST", "/auth/v1/login", body={"username": username, "password": DEMO_PASSWORD})
    return ok(r, f"đăng nhập {username}")["accessToken"]


# ── vai trò từ catalogue.sh (nguồn của bộ dữ liệu demo) ─────────────────────
def demo_roles():
    """{roleCode: set(perm)} và [(username, roleCode)] đọc thẳng từ catalogue.sh."""
    text = CATALOGUE.read_text(encoding="utf-8")
    base = re.search(r'^BASE_PERMS="([^"]*)"', text, re.M).group(1)
    role_block = re.search(r'^ROLE_ROWS="\n(.*?)\n"', text, re.M | re.S).group(1)
    roles = {}
    for line in role_block.splitlines():
        if not line.strip():
            continue
        code, _name, _desc, perms = line.split("|", 3)
        roles[code] = set(p for p in perms.replace("$BASE_PERMS", base).split(",") if p)
    user_block = re.search(r"^USER_ROWS='\n(.*?)\n'", text, re.M | re.S).group(1)
    users = [(u, r) for u, _mail, r in (l.split("|") for l in user_block.splitlines() if l.strip())]
    return roles, users


# ── bằng chứng ───────────────────────────────────────────────────────────────
def now_local():
    return _dt.datetime.now().astimezone()


def evidence_dir(kind):
    d = REPO / "docs" / "reports" / "evidence" / now_local().strftime("%Y-%m-%d") / kind
    d.mkdir(parents=True, exist_ok=True)
    return d


def _cmd(args):
    try:
        return subprocess.run(args, capture_output=True, text=True, cwd=REPO).stdout.strip() or \
            subprocess.run(args, capture_output=True, text=True, cwd=REPO).stderr.strip()
    except OSError:
        return "n/a"


def _ram_gb():
    if platform.system() == "Windows":
        out = _cmd(["powershell", "-NoProfile", "-Command",
                    "(Get-CimInstance Win32_ComputerSystem).TotalPhysicalMemory"])
        try:
            return f"{int(out) / 1024 ** 3:.1f} GB"
        except ValueError:
            return "n/a"
    return "n/a"


def _cpu_name():
    if platform.system() == "Windows":
        return _cmd(["powershell", "-NoProfile", "-Command", "(Get-CimInstance Win32_Processor).Name"]) or "n/a"
    return platform.processor() or "n/a"


def write_environment(dirpath, extra=None):
    """Ghi environment.md: commit, jar, máy, CSDL, bộ dữ liệu — để người đọc báo cáo lặp lại được phép đo."""
    jar = REPO / "target" / "manufacturing-0.0.1-SNAPSHOT.jar"
    jar_sha = hashlib.sha256(jar.read_bytes()).hexdigest() if jar.exists() else "n/a"
    jar_time = _dt.datetime.fromtimestamp(jar.stat().st_mtime).astimezone().isoformat(timespec="seconds") \
        if jar.exists() else "n/a"
    dirty_src = _cmd(["git", "status", "--porcelain", "--", "src", "pom.xml"])
    manifest = json.loads(MANIFEST.read_text(encoding="utf-8")) if MANIFEST.exists() else {}
    companies = sql_one("select string_agg(code, ',') from companies")
    counts = {t: sql_one(f"select count(*) from {t}") for t in
              ["items", "bom_headers", "bom_lines", "sales_orders", "work_orders", "purchase_orders",
               "inventory_lots", "stock_movements", "users"]}
    rows = [
        ("Thời điểm chạy", now_local().isoformat(timespec="seconds")),
        ("Git commit", _cmd(["git", "rev-parse", "HEAD"])),
        ("Thay đổi chưa commit trong src/ và pom.xml", "không có" if not dirty_src else dirty_src.replace("\n", "; ")),
        ("Jar", f"target/manufacturing-0.0.1-SNAPSHOT.jar (build {jar_time})"),
        ("SHA-256 jar", jar_sha),
        ("Java", _cmd(["java", "-version"]).splitlines()[0] if _cmd(["java", "-version"]) else "n/a"),
        ("Hệ điều hành", f"{platform.system()} {platform.release()} ({platform.version()})"),
        ("CPU", f"{_cpu_name()} — {os.cpu_count()} luồng"),
        ("RAM", _ram_gb()),
        ("PostgreSQL", sql_one("select version()")),
        ("Database", f"{EVAL_DB} (bản sao nạp từ scripts/demo-capstone2/backups/vietwood-seeded.dump)"),
        ("Migration Flyway mới nhất", sql_one("select max(version::int) from flyway_schema_history where success")),
        ("Bộ dữ liệu", f"{companies} — seedRunId {manifest.get('meta', {}).get('seedRunId', 'n/a')}"),
        ("Cỡ dữ liệu", ", ".join(f"{k}={v}" for k, v in counts.items())),
        ("Backend", f"{BASE_URL} — profile dev, rate limit tắt (--app.rate-limit.enabled=false), "
                    "client và server cùng một máy"),
    ]
    rows += list((extra or {}).items())
    lines = ["# Môi trường chạy", "", "| Mục | Giá trị |", "|---|---|"]
    lines += [f"| {k} | {str(v).replace('|', '/')} |" for k, v in rows]
    (dirpath / "environment.md").write_text("\n".join(lines) + "\n", encoding="utf-8")


def median_ms(values):
    return statistics.median(values) if values else float("nan")


def percentile(values, p):
    """Phân vị theo nearest-rank — đủ cho mẫu nhỏ, không nội suy."""
    if not values:
        return float("nan")
    s = sorted(values)
    k = max(0, min(len(s) - 1, int(round(p / 100.0 * len(s) + 0.5)) - 1))
    return s[k]

"""perf.py — S2.5a: đo thời gian phản hồi phía server trên bộ dữ liệu demo VietWood.

Đo thời gian client quan sát được (gửi request → đọc hết response), client và server cùng một máy,
nên con số gồm cả JSON, HTTP và mạng loopback. Mỗi thao tác: vài lần làm nóng (không tính) rồi N lần đo,
báo trung vị, p90, min, max. Đây KHÔNG phải phép thử tải: một người dùng, gọi tuần tự, dữ liệu nhỏ.

🔴 GHI DỮ LIỆU: tạo lượt MRP và phiếu giao đã ghi sổ (trừ tồn thành phẩm). Chỉ chạy trên database
   dùng-một-lần (xem README.md), không chạy trên database demo.

Biến môi trường thêm (ngoài evalkit.py):
  PERF_RUNS        số lần đo cho các thao tác đọc (mặc định 30)
  PERF_MRP_RUNS    số lần đo chạy MRP (mặc định 10)
  PERF_DELIVERIES  số phiếu giao đo (mặc định 8, tự giảm nếu tồn không đủ)
"""
import csv
import datetime as dt
import os
import uuid

import evalkit as k

RUNS = int(os.environ.get("PERF_RUNS", "30"))
MRP_RUNS = int(os.environ.get("PERF_MRP_RUNS", "10"))
DELIVERIES = int(os.environ.get("PERF_DELIVERIES", "8"))
NS = "PERF-" + dt.datetime.now().strftime("%Y%m%dT%H%M%S")

raw_rows = []
summary = []


def record(op, i, warmup, resp, note=""):
    raw_rows.append(dict(operation=op, iteration=i, warmup=warmup, http=resp.status, ms=round(resp.ms, 2),
                         note=note))
    if not (200 <= resp.status < 300):
        k.die(f"{op} lần {i}: HTTP {resp.status} {resp.body[:400]!r}")


def summarize(op, data, warmups):
    ms = [r["ms"] for r in raw_rows if r["operation"] == op and not r["warmup"]]
    summary.append(dict(operation=op, data=data, warmup=warmups, runs=len(ms), median=k.median_ms(ms),
                        p90=k.percentile(ms, 90), min=min(ms), max=max(ms)))


def measure_get(op, token, path, data, warmups=3, runs=RUNS):
    for i in range(warmups + runs):
        record(op, i + 1, i < warmups, k.request("GET", path, token=token))
    summarize(op, data, warmups)


def main():
    k.guard_writes()
    out = k.evidence_dir("perf")
    co, plant = k.sql_one("select c.company_id, p.plant_id from companies c join plants p using(company_id) "
                          "where c.code='VIETWOOD'")
    wh_fg = k.sql_one(f"select warehouse_id from warehouses where plant_id='{plant}' and code='WH-FG'")
    so = k.sql_one("select sales_order_id from sales_orders where order_no='SO-0001'")
    chair_line = k.sql_one(f"select l.sales_order_line_id from sales_order_lines l join items i using(item_id) "
                           f"where l.sales_order_id='{so}' and i.code='FG-DINING-CHAIR'")
    n_items = k.sql_one("select count(*) from items")
    n_bom = k.sql_one("select count(*) from bom_lines")
    n_wo = k.sql_one(f"select count(*) from work_orders where plant_id='{plant}'")

    planner = k.login("planner")
    sales = k.login("sales")
    storekeeper = k.login("storekeeper")

    # ── P1. Chạy MRP cho mọi dòng nhu cầu OPEN ──
    demands = k.ok(k.request("GET", f"/v1/planning/demands?companyId={co}&plantId={plant}&status=OPEN"
                                    "&page=0&size=100", token=planner), "đọc nhu cầu")["content"]
    demand_ids = [d["planningDemandId"] for d in demands]
    if not demand_ids:
        k.die("không có dòng nhu cầu OPEN — SO-0001 phải ở trạng thái CONFIRMED")
    today = dt.date.today()
    body = {"companyId": co, "plantId": plant, "demandWarehouseId": wh_fg, "horizonStartDate": str(today),
            "horizonEndDate": str(today + dt.timedelta(days=90)), "demandLineIds": demand_ids}
    last_run = None
    for i in range(2 + MRP_RUNS):
        r = k.request("POST", "/v1/planning-runs", token=planner, body=body)
        res = r.json.get("result") or {}
        record("P1 Chạy MRP (POST /v1/planning-runs)", i + 1, i < 2, r,
               f"{res.get('code')} {res.get('status')} WO={res.get('plannedWorkOrders')} "
               f"PR={res.get('plannedPurchaseRecommendations')}")
        last_run = res.get("mrpRunId")
    n_req = k.sql_one(f"select count(*) from mrp_requirement_lines where mrp_run_id='{last_run}'")
    summarize("P1 Chạy MRP (POST /v1/planning-runs)",
              f"{len(demand_ids)} dòng nhu cầu, {n_items} vật tư, {n_bom} dòng BOM, "
              f"{n_req} dòng nhu cầu vật tư/lượt", 2)

    # ── P2–P4. Màn hình đọc ──
    measure_get("P2 Chi tiết lượt MRP — dòng nhu cầu (GET …/requirements)", planner,
                f"/v1/planning-runs/{last_run}/requirements?page=0&size=50", f"{n_req} dòng")
    measure_get("P3 Danh sách lệnh sản xuất (GET …/work-orders)", planner,
                f"/v1/plants/{plant}/work-orders?page=0&size=20", f"{n_wo} lệnh, trang 20")
    measure_get("P4 Chi tiết đơn bán (GET /sales-orders/v1/{id})", sales, f"/sales-orders/v1/{so}",
                "SO-0001, 2 dòng")

    # ── P5. Ghi sổ phiếu giao: mỗi lần tạo một phiếu nháp 1 ghế, chỉ đo lệnh ghi sổ ──
    def free_source():
        src = k.ok(k.request("GET", f"/sales-orders/v1/{so}/lines/{chair_line}/delivery-sources?page=0&size=20",
                             token=storekeeper), "đọc nguồn giao")["content"]
        src = [s for s in src if float(s["availableForLine"]) >= 1]
        return src[0] if src else None

    first = free_source()
    if first is None:
        k.die("không còn ghế nào để giao cho SO-0001")
    n_del = min(DELIVERIES, int(float(first["availableForLine"])) - 1)
    for i in range(1 + n_del):
        s = free_source()
        so_ver = k.ok(k.request("GET", f"/sales-orders/v1/{so}", token=storekeeper), "đọc đơn")["version"]
        created = k.ok(k.request(
            "POST", "/v1/deliveries", token=storekeeper, headers={"Idempotency-Key": f"{NS}-C{i}"},
            body={"salesOrderId": so, "expectedOrderVersion": so_ver, "documentDate": str(today),
                  "note": "perf probe", "lines": [{"salesOrderLineId": chair_line, "sourceKey": s["sourceKey"],
                                                   "quantity": 1}]}), "tạo phiếu giao")
        r = k.request("POST", f"/v1/deliveries/{created['documentId']}/post", token=storekeeper,
                      headers={"Idempotency-Key": f"{NS}-P{i}-{uuid.uuid4().hex[:6]}"},
                      body={"expectedVersion": created["version"]})
        record("P5 Ghi sổ phiếu giao (POST /v1/deliveries/{id}/post)", i + 1, i < 1, r, f"lô {s['lotCode']}")
    summarize("P5 Ghi sổ phiếu giao (POST /v1/deliveries/{id}/post)", "1 dòng, 1 ghế, trừ tồn 1 lô", 1)

    # ── bằng chứng ──
    with open(out / "raw.csv", "w", newline="", encoding="utf-8-sig") as fh:
        w = csv.DictWriter(fh, fieldnames=list(raw_rows[0].keys()))
        w.writeheader()
        w.writerows(raw_rows)
    L = ["# Đo thời gian phản hồi phía server — S2.5a", "",
         f"Chạy lúc {k.now_local().isoformat(timespec='seconds')} trên `{k.BASE_URL}`, database `{k.EVAL_DB}` "
         "(bản sao bộ VietWood). Môi trường: `environment.md`. Từng lần đo: `raw.csv`.", "",
         "| Thao tác | Cỡ dữ liệu | Làm nóng | Số lần đo | Trung vị (ms) | p90 (ms) | Min (ms) | Max (ms) |",
         "|---|---|---|---|---|---|---|---|"]
    for s in summary:
        L.append(f"| {s['operation']} | {s['data']} | {s['warmup']} | {s['runs']} | {s['median']:.1f} | "
                 f"{s['p90']:.1f} | {s['min']:.1f} | {s['max']:.1f} |")
    L += ["", "## Cách đo", "",
          "- Thời gian phía client: từ lúc gửi request tới khi đọc hết response (`time.perf_counter`), mỗi request "
          "mở kết nối HTTP mới. Client và server cùng một máy (loopback), nên không có độ trễ mạng thật.",
          "- Gọi tuần tự, một người dùng. Các lần làm nóng (JIT, cache kết nối CSDL) không tính vào thống kê.",
          "- p90 theo nearest-rank. Với P1 và P5, số lần đo nhỏ nên p90 gần bằng max.",
          "- P5 chỉ đo lệnh ghi sổ: phiếu nháp được tạo ngay trước mỗi lần đo và không tính giờ.",
          "- Đây không phải phép thử tải và không suy ra được thời gian ở dữ liệu lớn hơn hay nhiều người dùng "
          "đồng thời."]
    (out / "summary.md").write_text("\n".join(L) + "\n", encoding="utf-8")
    k.write_environment(out, {"Ghi chú": "perf.py ghi dữ liệu: tạo lượt MRP và phiếu giao đã ghi sổ"})
    for s in summary:
        print(f"{s['operation']}: median {s['median']:.1f} ms (n={s['runs']})")
    print(f"-> {out}")


if __name__ == "__main__":
    main()

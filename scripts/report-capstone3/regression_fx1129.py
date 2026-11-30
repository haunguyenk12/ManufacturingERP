"""regression_fx1129.py — S2.2b: tái hiện hai ca FE báo lỗi (TC-03, TC-25) trên bản sao VietWood với backend hiện tại.

TC-03  MRP thương mại cho đơn 40 bàn khi một vật tư cấp 2 (ván gỗ) còn hàng mua chờ QC. Trước FX-1129 lệnh này trả
       422 BUSINESS_RULE_VIOLATION (khoá ngoại mrp_pending_qc_sources). Kỳ vọng: 201 COMPLETED, nổ đủ các cấp, dòng ván
       ghi lượng chờ QC.
TC-25  Lô thành phẩm CHAIR-L001 quá hạn dùng. Kỳ vọng: bộ lọc status=EXPIRED trả lô (effectiveStatus=EXPIRED),
       AVAILABLE không trả, nguồn giao hàng và MRP không còn tính lô đó là khả dụng.

🔴 GHI DỮ LIỆU (phiếu nhận, đơn bán, lượt MRP) và một câu SQL đặt hạn dùng cho lô — REST API không có đường nào đặt
   expiresAt (cùng lý do với scripts/demo-capstone2/set-lot-expiry.sh). Chỉ chạy trên database dùng-một-lần mới nạp từ
   vietwood-seeded.dump (README.md).
"""
import datetime as dt
import json
import subprocess
import sys

import os

import evalkit as k

# Thư mục bằng chứng và nhãn của lần chạy; đổi khi chạy bản chưa sửa để lấy bằng chứng "trước".
KIND = os.environ.get("EVIDENCE_KIND", "regression-fx1129")
LABEL = os.environ.get("RUN_LABEL", "backend hiện tại")

NS = "TC-" + dt.datetime.now().strftime("%H%M%S")
# FE chạy 20 bàn trên deploy. Trên bản sao VietWood sạch, đơn 20 bàn chỉ thiếu 15 bàn (5 đã có lệnh WO-0002), và kho còn đúng 15 mặt bàn khả dụng, nên không nổ tới cấp 2 (ván gỗ);
# 40 bàn thì mặt bàn thiếu và MRP nổ xuống ván — đúng điều kiện từng gây 422 (nhiều cấp + vật tư cấp dưới chờ QC).
TABLES = 40
transcript = []
checks = []


def step(tc, actor, token, method, path, body=None, idem=None, expect=(200, 201)):
    headers = {"Idempotency-Key": f"{NS}-{idem}"} if idem else None
    r = k.request(method, path, token=token, body=body, headers=headers)
    transcript.append({"tc": tc, "actor": actor, "method": method, "path": path, "idempotencyKey": headers and
                       headers["Idempotency-Key"], "request": body, "http": r.status, "ms": round(r.ms, 1),
                       "response": r.json})
    if r.status not in expect:
        finish(f"{tc}: {method} {path} -> HTTP {r.status} {r.body[:600]!r}")
    return r


def check(tc, what, expected, actual):
    ok = expected == actual
    checks.append({"tc": tc, "check": what, "expected": expected, "actual": actual, "ok": ok})
    print(("PASS " if ok else "FAIL ") + f"{tc} {what}: expected {expected!r}, got {actual!r}")


def main():
    k.guard_writes()
    if k.sql_one("select count(*) from mrp_runs") != "0":
        k.die("database không sạch (đã có lượt MRP) — nạp lại vietwood-seeded.dump trước (README.md)")
    co, plant = k.sql_one("select c.company_id, p.plant_id from companies c join plants p using(company_id) "
                          "where c.code='VIETWOOD'")
    wh = {c: i for i, c in k.sql(f"select warehouse_id, code from warehouses where plant_id='{plant}'")}
    item = {c: i for i, c in k.sql("select item_id, code from items")}
    cus = k.sql_one("select customer_id from customers where code='CUS-AN-PHAT'")
    po = k.sql_one("select purchase_order_id from purchase_orders where purchase_order_no='PO-0002'")
    po_line = k.sql_one(f"select purchase_order_line_id from purchase_order_lines where purchase_order_id='{po}' "
                        f"and item_id='{item['RM-WOOD-PANEL']}'")
    today = dt.date.today()
    tok = {u: k.login(u) for u in ("storekeeper", "inspector", "sales", "planner")}

    # ── TC-03 ────────────────────────────────────────────────────────────────
    panel_available_before = sum(float(b["availableQuantity"]) for b in k.ok(step(
        "TC-03", "storekeeper", tok["storekeeper"], "GET",
        f"/v1/inventory/balances?warehouseId={wh['WH-RM']}&itemId={item['RM-WOOD-PANEL']}&page=0&size=50"),
        "đọc tồn ván")["content"])
    gr = k.ok(step("TC-03", "storekeeper", tok["storekeeper"], "POST", "/v1/goods-receipts",
                   {"purchaseOrderId": po, "receivedDate": str(today), "reference": NS,
                    "notes": "TC-03 regression: 5 wood panels left waiting for purchase QC",
                    "lines": [{"purchaseOrderLineId": po_line, "receivedQuantity": 5}]}, "GR"), "tạo phiếu nhận")
    step("TC-03", "storekeeper", tok["storekeeper"], "POST", f"/v1/goods-receipts/{gr['goodsReceiptId']}/post",
         {"expectedVersion": gr["version"]}, "GRPOST")
    queue = k.ok(step("TC-03", "inspector", tok["inspector"], "GET",
                      f"/v1/purchase-qc?companyId={co}&plantId={plant}&page=0&size=50"), "hàng đợi QC")["content"]
    check("TC-03", "ván gỗ nằm trong hàng đợi QC hàng mua",
          True, any(q.get("itemId") == item["RM-WOOD-PANEL"] for q in queue))

    so = k.ok(step("TC-03", "sales", tok["sales"], "POST", "/sales-orders/v1",
                   {"companyId": co, "plantId": plant, "orderNo": f"SO-{NS}", "customerName": "An Phat Furniture Store",
                    "customerId": cus, "orderDate": str(today), "note": "TC-03 regression: 40 dining tables",
                    "lines": [{"itemId": item["FG-DINING-TABLE"], "orderedQuantity": TABLES,
                               "dueDate": str(today + dt.timedelta(days=14))}]}), "tạo đơn bán")
    step("TC-03", "sales", tok["sales"], "POST", f"/sales-orders/v1/{so['salesOrderId']}/confirm",
         {"expectedVersion": so["version"]})
    so_line = k.sql_one(f"select sales_order_line_id from sales_order_lines where sales_order_id='{so['salesOrderId']}'")

    run_resp = step("TC-03", "planner", tok["planner"], "POST", "/v1/planning-runs/commercial",
                    {"companyId": co, "plantId": plant, "horizonStartDate": str(today),
                     "horizonEndDate": str(today + dt.timedelta(days=19)), "salesOrderLineIds": [so_line],
                     "itemWarehouseMappings": [], "includeRop": False}, "MRP", expect=(201, 422))
    check("TC-03", "HTTP của MRP thương mại", 201, run_resp.status)
    if run_resp.status != 201:
        # Bản chưa sửa (chạy để lấy bằng chứng "trước"): ghi lại phản hồi lỗi rồi sang TC-25.
        check("TC-03", "mã lỗi trả về", None, run_resp.code)
        run, tc03_table = {"code": f"HTTP {run_resp.status} {run_resp.code}"}, []
    else:
        run, tc03_table = run_resp.json["result"], tc03_lines(run_resp.json["result"], tok, item, panel_available_before,
                                                               gr)
    tc25(co, plant, wh, item, tok, today, run, tc03_table)


def tc03_lines(run, tok, item, panel_available_before, gr):
    check("TC-03", "trạng thái lượt MRP", "COMPLETED", run["status"])
    reqs = k.ok(step("TC-03", "planner", tok["planner"], "GET",
                     f"/v1/planning-runs/{run['mrpRunId']}/requirements?page=0&size=100"), "dòng nhu cầu")["content"]
    levels = sorted({r["requirementLevel"] for r in reqs})
    check("TC-03", "các cấp được nổ", [0, 1, 2], levels)
    panel = [r for r in reqs if r["itemId"] == item["RM-WOOD-PANEL"]]
    check("TC-03", "dòng ván gỗ ở cấp 2", [2], sorted({r["requirementLevel"] for r in panel}))
    check("TC-03", "lượng ván chờ QC ghi trên dòng nhu cầu", 5.0, sum(float(r["pendingQcQuantity"] or 0) for r in panel))
    check("TC-03", "khả dụng của ván trong MRP = khả dụng trước khi nhận hàng (5 tấm chờ QC không được cộng vào)",
          panel_available_before, sum(float(r["availableQuantity"]) for r in panel))
    pending = k.ok(step("TC-03", "planner", tok["planner"], "GET",
                        f"/v1/planning-runs/{run['mrpRunId']}/pending-qc-supplies?page=0&size=20"),
                   "nguồn chờ QC")["content"]
    check("TC-03", "nguồn chờ QC trỏ về phiếu nhận vừa ghi sổ", True,
          any(json.dumps(p).find(gr["goodsReceiptId"]) >= 0 for p in pending))
    return [{k_: r[k_] for k_ in ("requirementLevel", "itemSku", "warehouseCode", "grossRequiredQuantity",
                                  "availableQuantity", "openSupplyQuantity", "safetyStockQuantity",
                                  "netRequiredQuantity", "pendingQcQuantity", "supplyType")} for r in reqs]


def tc25(co, plant, wh, item, tok, today, run, tc03_table):
    so1 = k.sql_one("select sales_order_id from sales_orders where order_no='SO-0001'")
    chair_line = k.sql_one(f"select l.sales_order_line_id from sales_order_lines l where l.sales_order_id='{so1}' "
                           f"and l.item_id='{item['FG-DINING-CHAIR']}'")
    lot_id = k.sql_one("select lot_id from inventory_lots where lot_code='CHAIR-L001'")
    fg = wh["WH-FG"]

    def lots(status):
        return [l["lotCode"] for l in k.ok(step("TC-25", "storekeeper", tok["storekeeper"], "GET",
                                                f"/v1/inventory/lots?warehouseId={fg}&status={status}&page=0&size=50"),
                                           "đọc lô")["content"]]

    def sources():
        return [s["lotCode"] for s in k.ok(step("TC-25", "storekeeper", tok["storekeeper"], "GET",
                                                f"/sales-orders/v1/{so1}/lines/{chair_line}/delivery-sources"
                                                "?page=0&size=20"), "nguồn giao")["content"]]

    def chair_available():
        demands = k.ok(step("TC-25", "planner", tok["planner"], "GET",
                            f"/v1/planning/demands?companyId={co}&plantId={plant}&status=OPEN&page=0&size=100"),
                       "nhu cầu")["content"]
        ids = [d["planningDemandId"] for d in demands if d.get("itemId") == item["FG-DINING-CHAIR"]]
        r = k.ok(step("TC-25", "planner", tok["planner"], "POST", "/v1/planning-runs",
                      {"companyId": co, "plantId": plant, "demandWarehouseId": fg, "horizonStartDate": str(today),
                       "horizonEndDate": str(today + dt.timedelta(days=90)), "demandLineIds": ids}), "chạy MRP")
        lines = k.ok(step("TC-25", "planner", tok["planner"], "GET",
                          f"/v1/planning-runs/{r['mrpRunId']}/requirements?page=0&size=100"), "dòng")["content"]
        return sum(float(x["availableQuantity"]) for x in lines
                   if x["itemId"] == item["FG-DINING-CHAIR"] and x["requirementLevel"] == 0)

    before = dict(available=lots("AVAILABLE"), expired=lots("EXPIRED"), sources=sources(), mrp=chair_available())
    expires = (dt.datetime.now(dt.timezone.utc) - dt.timedelta(minutes=1)).replace(microsecond=0)
    subprocess.run(["docker", "exec", k.PG_CONTAINER, "psql", "-U", k.PG_USER, "-d", k.EVAL_DB, "-v", "ON_ERROR_STOP=1",
                    "-c", f"update inventory_lots set expires_at = '{expires.isoformat()}' where lot_id = '{lot_id}'"],
                   check=True, capture_output=True)
    transcript.append({"tc": "TC-25", "actor": "sql", "statement":
                       f"update inventory_lots set expires_at = '{expires.isoformat()}' where lot_code = 'CHAIR-L001'",
                       "why": "REST API has no way to set a lot's expiry (see scripts/demo-capstone2/set-lot-expiry.sh)"})
    detail = k.ok(step("TC-25", "storekeeper", tok["storekeeper"], "GET", f"/v1/inventory/lots/{lot_id}?warehouseId={fg}"), "chi tiết lô")
    after = dict(available=lots("AVAILABLE"), expired=lots("EXPIRED"), sources=sources(), mrp=chair_available())

    check("TC-25", "trước hạn: lô có trong bộ lọc AVAILABLE", True, "CHAIR-L001" in before["available"])
    check("TC-25", "trước hạn: lô có trong nguồn giao của SO-0001", True, "CHAIR-L001" in before["sources"])
    check("TC-25", "trước hạn: MRP tính ghế khả dụng", 10.0, before["mrp"])
    check("TC-25", "sau hạn: bộ lọc EXPIRED trả lô", True, "CHAIR-L001" in after["expired"])
    check("TC-25", "sau hạn: bộ lọc AVAILABLE không trả lô", False, "CHAIR-L001" in after["available"])
    check("TC-25", "sau hạn: chi tiết lô effectiveStatus", "EXPIRED", detail.get("effectiveStatus"))
    check("TC-25", "sau hạn: status lưu giữ nguyên trạng thái QC", "AVAILABLE", detail.get("status"))
    check("TC-25", "sau hạn: lô không còn trong nguồn giao", False, "CHAIR-L001" in after["sources"])
    check("TC-25", "sau hạn: MRP không tính lô hết hạn là khả dụng", 0.0, after["mrp"])

    write_report(run, tc03_table, before, after, detail)
    finish(None)


def write_report(run, tc03_table, before, after, detail):
    out = k.evidence_dir(KIND)
    n_ok = sum(c["ok"] for c in checks)
    L = [f"# Tái hiện TC-03 và TC-25 trên VietWood với {LABEL} — S2.2b", "",
         f"Chạy lúc {k.now_local().isoformat(timespec='seconds')} trên `{k.BASE_URL}`, database `{k.EVAL_DB}` mới nạp từ "
         "`vietwood-seeded.dump`. Môi trường: `environment.md`. Từng request/response: `transcript.jsonl`.", "",
         f"**Kết quả: {n_ok}/{len(checks)} kiểm tra đạt.**", "",
         "| Ca | Kiểm tra | Kỳ vọng | Thực tế | |", "|---|---|---|---|---|"]
    L += [f"| {c['tc']} | {c['check']} | `{c['expected']}` | `{c['actual']}` | {'✅' if c['ok'] else '❌'} |" for c in checks]
    L += ["", f"## TC-03 — lượt `{run['code']}` (MRP thương mại, đơn {TABLES} bàn, 5 tấm ván chờ QC)", "",
          "| Cấp | Vật tư | Kho | Gross | Khả dụng | Nguồn mở | Tồn mục tiêu | Net | Chờ QC | Đề xuất |",
          "|---|---|---|---:|---:|---:|---:|---:|---:|---|"]
    for r in sorted(tc03_table, key=lambda x: (x["requirementLevel"], x["itemSku"])):
        L.append(f"| {r['requirementLevel']} | {r['itemSku']} | {r['warehouseCode']} | {float(r['grossRequiredQuantity']):g} | "
                 f"{float(r['availableQuantity']):g} | {float(r['openSupplyQuantity']):g} | "
                 f"{float(r['safetyStockQuantity']):g} | {float(r['netRequiredQuantity']):g} | "
                 f"{float(r['pendingQcQuantity'] or 0):g} | {r['supplyType'] or ''} |")
    L += ["", "## TC-25 — lô `CHAIR-L001` trước và sau hạn dùng", "",
          "| Đọc | Trước hạn | Sau hạn |", "|---|---|---|",
          f"| `GET /v1/inventory/lots?status=AVAILABLE` (WH-FG) | {before['available']} | {after['available']} |",
          f"| `GET /v1/inventory/lots?status=EXPIRED` (WH-FG) | {before['expired']} | {after['expired']} |",
          f"| Nguồn giao của dòng ghế SO-0001 | {before['sources']} | {after['sources']} |",
          f"| MRP: ghế khả dụng ở cấp 0 | {before['mrp']:g} | {after['mrp']:g} |",
          f"| Chi tiết lô `status` / `effectiveStatus` | — | `{detail.get('status')}` / `{detail.get('effectiveStatus')}` |",
          "", "Hạn dùng được đặt bằng một câu SQL (ghi trong `transcript.jsonl`), vì REST API không có đường nào đặt "
          "`expiresAt` cho lô. Đây cũng là cách `scripts/demo-capstone2/set-lot-expiry.sh` làm.", "",
          "## Phạm vi", "",
          "- Kiểm ở tầng API trên bản sao dữ liệu VietWood, không phải trên deploy mà FE dùng. Ca của FE chỉ đóng khi bản "
          "sửa được triển khai và FE chạy lại trên giao diện.",
          "- TC-03 chạy lại đúng hình dạng request mà FE ghi trong biên bản (`includeRop=false`, `itemWarehouseMappings=[]`, "
          "kỳ 20 ngày). Khác biên bản ở số bàn (40 thay vì 20): trên bản sao sạch, đơn 20 bàn chỉ thiếu 15 bàn và kho "
          "còn đúng 15 mặt bàn khả dụng, nên không nổ tới cấp 2."]
    (out / "report.md").write_text("\n".join(L) + "\n", encoding="utf-8")
    with open(out / "transcript.jsonl", "w", encoding="utf-8") as fh:
        for t in transcript:
            fh.write(json.dumps(t, ensure_ascii=False) + "\n")
    k.write_environment(out, {"Kiểm tra": f"{n_ok}/{len(checks)} đạt"})
    print(f"-> {out}")


def finish(error):
    if error:
        print("ERROR: " + error, file=sys.stderr)
        try:
            out = k.evidence_dir(KIND)
            with open(out / "transcript-failed.jsonl", "w", encoding="utf-8") as fh:
                for t in transcript:
                    fh.write(json.dumps(t, ensure_ascii=False) + "\n")
        finally:
            sys.exit(2)
    sys.exit(0 if all(c["ok"] for c in checks) else 1)


if __name__ == "__main__":
    main()

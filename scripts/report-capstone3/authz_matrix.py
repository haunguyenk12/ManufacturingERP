"""authz_matrix.py — S2.9a: kiểm phân quyền ở tầng API bằng 8 tài khoản demo VietWood.

Mỗi ô = một tài khoản gọi THẲNG một endpoint (bỏ qua giao diện).
  Kỳ vọng: suy ra từ quyền của vai trò trong scripts/demo-capstone2/catalogue.sh và quyền mà
           @PreAuthorize của endpoint đòi hỏi (cột "Quyền cần" bên dưới, chép từ code).
  Thực tế: 403            -> DENIED  (bị chặn ở lớp phân quyền)
           400            -> INCONCLUSIVE (body bị từ chối ở bước validate, trước khi tới lớp phân quyền)
           401 / 5xx      -> ERROR
           còn lại        -> ALLOWED (đã qua lớp phân quyền; 404/409/422 là nghiệp vụ từ chối sau đó)

Để không đổi dữ liệu, các thao tác ghi nhắm vào chứng từ đã ở trạng thái cuối (WO-0001 CLOSED, PO-0001
FULLY_RECEIVED, SO-0001 CONFIRMED…) hoặc vào id không tồn tại, nên người CÓ quyền nhận 404/409/422 chứ
không ghi được gì. Script so số dòng các bảng chính trước/sau để chứng minh điều đó.

Cách chạy: xem README.md cùng thư mục.
"""
import csv
import datetime as dt
import json
import sys

import evalkit as k

NIL = "00000000-0000-4000-8000-000000000000"  # id không tồn tại


def lookup():
    co, plant = k.sql_one("select c.company_id, p.plant_id from companies c join plants p using(company_id) "
                          "where c.code='VIETWOOD'")
    wh_fg = k.sql_one(f"select warehouse_id from warehouses where plant_id='{plant}' and code='WH-FG'")
    wo, wo_ver = k.sql_one("select work_order_id, version from work_orders where work_order_no='WO-0001'")
    pr, pr_ver = k.sql_one(f"select receipt_id, version from production_receipts where work_order_id='{wo}' "
                           "order by created_at limit 1")
    po, po_ver = k.sql_one("select purchase_order_id, version from purchase_orders where purchase_order_no='PO-0001'")
    gr, gr_ver = k.sql_one(f"select goods_receipt_id, version from goods_receipts where purchase_order_id='{po}' "
                           "order by created_at limit 1")
    grl, grl_ver = k.sql_one(f"select goods_receipt_line_id, version from goods_receipt_lines "
                             f"where goods_receipt_id='{gr}' order by goods_receipt_line_id limit 1")
    so, so_ver = k.sql_one("select sales_order_id, version from sales_orders where order_no='SO-0001'")
    sol = k.sql_one(f"select sales_order_line_id from sales_order_lines where sales_order_id='{so}' "
                    "order by line_no limit 1")
    state = {
        "WO-0001": k.sql_one(f"select status from work_orders where work_order_id='{wo}'"),
        "PO-0001": k.sql_one(f"select status from purchase_orders where purchase_order_id='{po}'"),
        "GR": k.sql_one(f"select status from goods_receipts where goods_receipt_id='{gr}'"),
        "PR": k.sql_one(f"select status from production_receipts where receipt_id='{pr}'"),
        "SO-0001": k.sql_one(f"select status from sales_orders where sales_order_id='{so}'"),
    }
    return dict(co=co, plant=plant, wh_fg=wh_fg, wo=wo, wo_ver=int(wo_ver), pr=pr, pr_ver=int(pr_ver), po=po,
                po_ver=int(po_ver), gr=gr, gr_ver=int(gr_ver), grl=grl, grl_ver=int(grl_ver), so=so,
                so_ver=int(so_ver), sol=sol, state=state)


def operations(i):
    """(mã, phân hệ, thao tác, method, path, body, header, quyền cần — biểu thức boolean trên mã quyền)."""
    today = dt.date.today()
    now = dt.datetime.now(dt.timezone.utc).replace(microsecond=0)
    q = f"companyId={i['co']}&plantId={i['plant']}&page=0&size=5"
    return [
        # ── đọc ──
        ("R01", "Work order", "Xem danh sách lệnh sản xuất", "GET",
         f"/v1/plants/{i['plant']}/work-orders?page=0&size=5", None, None, "PERM_WORK_ORDER_READ"),
        ("R02", "Purchasing", "Xem danh sách đơn mua", "GET", f"/v1/purchase-orders?{q}", None, None,
         "PERM_PURCHASE_ORDER_READ"),
        ("R03", "Purchasing", "Xem hàng đợi QC hàng mua", "GET", f"/v1/purchase-qc?{q}", None, None,
         "PERM_PURCHASE_QC_READ"),
        ("R04", "Sales", "Xem danh sách đơn bán", "GET", f"/sales-orders/v1?{q}", None, None,
         "PERM_SALES_ORDER_READ"),
        ("R05", "Planning", "Xem danh sách lượt MRP", "GET", f"/v1/planning-runs?{q}", None, None, "PERM_MRP_READ"),
        ("R06", "Delivery", "Xem danh sách phiếu giao", "GET", f"/v1/deliveries?plantId={i['plant']}&page=0&size=5",
         None, None, "PERM_DELIVERY_READ"),
        ("R07", "Billing", "Xem danh sách hoá đơn", "GET", f"/v1/sales-invoices?plantId={i['plant']}&page=0&size=5",
         None, None, "PERM_SALES_INVOICE_READ"),
        ("R08", "Billing", "Xem danh sách phiếu thu", "GET",
         f"/v1/customer-payments?plantId={i['plant']}&page=0&size=5", None, None, "PERM_CUSTOMER_PAYMENT_READ"),
        ("R09", "Costing", "Xem giá thành một lệnh (WO-0001)", "GET", f"/v1/work-orders/{i['wo']}/production-costs",
         None, None, "PERM_WORK_ORDER_VARIANCE_READ | PERM_PRODUCTION_COST_CALCULATE"),
        ("R10", "Admin", "Xem danh sách người dùng", "GET", "/users/v1?page=0&size=5", None, None,
         "PERM_ACCESS_MANAGE"),
        ("R11", "Admin", "Xem danh sách vai trò", "GET", "/access/v1/roles?page=0&size=5", None, None,
         "PERM_ACCESS_MANAGE"),
        # ── ghi (đích ở trạng thái cuối hoặc id không tồn tại ⇒ người có quyền nhận 404/409/422) ──
        ("W01", "Planning", "Chạy MRP", "POST", "/v1/planning-runs",
         {"companyId": i["co"], "plantId": i["plant"], "demandWarehouseId": i["wh_fg"],
          "horizonStartDate": str(today), "horizonEndDate": str(today + dt.timedelta(days=90)),
          "demandLineIds": [NIL]}, None, "PERM_MRP_RUN"),
        ("W02", "Sales", "Xác nhận đơn bán (SO-0001 đã CONFIRMED)", "POST", f"/sales-orders/v1/{i['so']}/confirm",
         {"expectedVersion": i["so_ver"]}, None, "PERM_SALES_ORDER_MANAGE"),
        ("W03", "Purchasing", "Xác nhận đơn mua (PO-0001 đã FULLY_RECEIVED)", "POST",
         f"/v1/purchase-orders/{i['po']}/confirm", {"expectedVersion": i["po_ver"]}, None,
         "PERM_PURCHASE_ORDER_MANAGE"),
        ("W04", "Purchasing", "Ghi sổ phiếu nhận hàng (đã POSTED)", "POST", f"/v1/goods-receipts/{i['gr']}/post",
         {"expectedVersion": i["gr_ver"]}, None, "PERM_GOODS_RECEIPT_POST"),
        ("W05", "Incoming QC", "Ra quyết định QC hàng mua (dòng đã kiểm xong)", "POST",
         f"/v1/goods-receipts/{i['gr']}/lines/{i['grl']}/qc",
         {"expectedVersion": i["gr_ver"], "acceptedQuantity": 1, "rejectedQuantity": 0, "reason": "authz probe"},
         None, "PERM_PURCHASE_QC_MANAGE"),
        # Đường đóng lệnh cũ (P6). Lệnh phát hành từ G11 có cơ sở chi phí ⇒ đường này trả 409 CLOSE_BLOCKED
        # (B262), phải đi qua W11. Vì vậy planner có quyền gọi nhưng không đóng được lệnh mới.
        ("W06", "Work order", "Đóng lệnh — đường cũ, không chốt giá (WO-0001 đã CLOSED)", "POST", f"/v1/work-orders/{i['wo']}/close", None,
         None, "PERM_WORK_ORDER_MANAGE"),
        ("W07", "Execution", "Duyệt yêu cầu cấp vượt định mức (id không tồn tại)", "POST",
         f"/v1/work-orders/{i['wo']}/material-issues/{NIL}/approve",
         {"expectedWorkOrderVersion": i["wo_ver"], "expectedIssueVersion": 0, "reason": "authz probe"}, None,
         "PERM_MATERIAL_ISSUE_APPROVE"),
        ("W08", "Execution", "Báo sản lượng (WO-0001 đã CLOSED)", "POST",
         f"/v1/work-orders/{i['wo']}/production-executions",
         {"goodQuantity": 1, "scrapQuantity": 0, "reworkQuantity": 0,
          "actualStartedAt": (now - dt.timedelta(hours=1)).isoformat().replace("+00:00", "Z"),
          "actualEndedAt": now.isoformat().replace("+00:00", "Z"), "expectedWorkOrderVersion": i["wo_ver"]},
         "W08", "PERM_PRODUCTION_EXECUTION_MANAGE"),
        ("W09", "Execution", "Duyệt phiếu nhập thành phẩm (đã APPROVED)", "POST",
         f"/v1/work-orders/{i['wo']}/production-receipts/{i['pr']}/approve",
         {"expectedVersion": i["pr_ver"], "expectedWorkOrderVersion": i["wo_ver"]}, None,
         "PERM_PRODUCTION_RECEIPT_APPROVE"),
        ("W10", "Costing", "Tính thử giá thành (WO-0001 đã CLOSED)", "POST", f"/v1/work-orders/{i['wo']}/cost-runs",
         {"expectedVersion": i["wo_ver"], "expectedSourceVersion": "authz-probe"}, "W10",
         "PERM_PRODUCTION_COST_CALCULATE"),
        ("W11", "Costing", "Chốt giá thành và đóng lệnh (WO-0001 đã CLOSED)", "POST",
         f"/v1/work-orders/{i['wo']}/finalize-cost-and-close",
         {"expectedVersion": i["wo_ver"], "expectedSourceVersion": "authz-probe", "runId": NIL,
          "expectedRunVersion": 1, "reason": "authz probe"}, "W11",
         "PERM_WORK_ORDER_CLOSE & (PERM_WORK_ORDER_VARIANCE_READ | PERM_PRODUCTION_COST_CALCULATE)"),
        ("W12", "Delivery", "Lập phiếu giao cho SO-0001 (nguồn hàng không hợp lệ)", "POST", "/v1/deliveries",
         {"salesOrderId": i["so"], "expectedOrderVersion": i["so_ver"], "documentDate": str(today),
          "note": "authz probe", "lines": [{"salesOrderLineId": i["sol"], "sourceKey": "authz-probe", "quantity": 1}]},
         "W12", "PERM_DELIVERY_MANAGE"),
        ("W13", "Billing", "Lập hoá đơn cho SO-0001 (dòng giao không tồn tại)", "POST", "/v1/sales-invoices",
         {"salesOrderId": i["so"], "expectedOrderVersion": i["so_ver"], "billingSnapshotVersion": "authz-probe",
          "documentDate": str(today), "dueDate": str(today + dt.timedelta(days=30)), "note": "authz probe",
          "lines": [{"deliveryLineId": NIL, "quantity": 1}]}, "W13", "PERM_SALES_INVOICE_MANAGE"),
    ]


def expected_allowed(expr, perms):
    tokens = {t: (t in perms) for t in expr.replace("(", " ").replace(")", " ").replace("|", " ")
              .replace("&", " ").split()}
    py = expr.replace("&", " and ").replace("|", " or ")
    for t, v in sorted(tokens.items(), key=lambda kv: -len(kv[0])):
        py = py.replace(t, str(v))
    return eval(py, {"__builtins__": {}}, {})


def classify(status):
    if status == 403:
        return "DENIED"
    if status == 400:
        return "INCONCLUSIVE"
    if status == 401 or status >= 500:
        return "ERROR"
    return "ALLOWED"


WATCHED_TABLES = ["mrp_runs", "deliveries", "sales_invoices", "customer_payments", "production_executions",
                  "production_cost_runs", "material_issues", "purchase_quality_decisions", "stock_movements",
                  "goods_receipts", "work_orders", "sales_orders", "purchase_orders"]


def snapshot(i):
    counts = {t: int(k.sql_one(f"select count(*) from {t}")) for t in WATCHED_TABLES}
    versions = {
        "WO-0001": k.sql_one(f"select status||' v'||version from work_orders where work_order_id='{i['wo']}'"),
        "PO-0001": k.sql_one(f"select status||' v'||version from purchase_orders where purchase_order_id='{i['po']}'"),
        "SO-0001": k.sql_one(f"select status||' v'||version from sales_orders where sales_order_id='{i['so']}'"),
        "GR (PO-0001)": k.sql_one(f"select status||' v'||version from goods_receipts where goods_receipt_id='{i['gr']}'"),
        "PR (WO-0001)": k.sql_one(f"select status||' v'||version from production_receipts where receipt_id='{i['pr']}'"),
    }
    return counts, versions


def main():
    k.guard_writes()
    roles, users = k.demo_roles()
    ids = lookup()
    ops = operations(ids)
    out = k.evidence_dir("authz")
    before = snapshot(ids)

    rows = []
    with open(out / "responses.jsonl", "w", encoding="utf-8") as raw:
        for username, role in users:
            token = k.login(username)
            for op in ops:
                code, module, label, method, path, body, idem, need = op
                headers = {"Idempotency-Key": f"authz-probe-{username}-{idem}"} if idem else None
                r = k.request(method, path, token=token, body=body, headers=headers)
                exp = "ALLOWED" if expected_allowed(need, roles[role]) else "DENIED"
                act = classify(r.status)
                rows.append(dict(op=code, module=module, operation=label, method=method, user=username, role=role,
                                 required=need, expected=exp, http=r.status, api_code=r.code or "", actual=act,
                                 verdict="PASS" if act == exp else "FAIL"))
                raw.write(json.dumps({"op": code, "user": username, "role": role, "method": method, "path": path,
                                      "request": body, "http": r.status,
                                      "response": r.json if r.json is not None else r.body.decode("utf-8", "replace")},
                                     ensure_ascii=False) + "\n")
    after = snapshot(ids)

    # 400 từ một vai trò CÓ quyền, trong khi cùng body đó vai trò khác nhận 403, nghĩa là body đã qua bước
    # validate của controller (nếu không thì mọi vai trò đều nhận 400) — lỗi 400 này do service trả về sau
    # lớp phân quyền, nên tính là ALLOWED.
    denied_ops = {r["op"] for r in rows if r["actual"] == "DENIED"}
    for r in rows:
        if r["actual"] == "INCONCLUSIVE" and r["op"] in denied_ops:
            r["actual"] = "ALLOWED"
            r["verdict"] = "PASS" if r["expected"] == "ALLOWED" else "FAIL"

    with open(out / "results.csv", "w", newline="", encoding="utf-8-sig") as fh:
        w = csv.DictWriter(fh, fieldnames=list(rows[0].keys()))
        w.writeheader()
        w.writerows(rows)

    write_matrix(out, rows, ops, users, ids, before, after)
    k.write_environment(out, {"Số lời gọi": len(rows)})

    fails = [r for r in rows if r["verdict"] != "PASS"]
    print(f"{len(rows)} ô, {len(rows) - len(fails)} PASS, {len(fails)} FAIL -> {out}")
    for r in fails:
        print(f"  FAIL {r['op']} {r['user']}: expected {r['expected']} got {r['actual']} "
              f"(HTTP {r['http']} {r['api_code']})")
    sys.exit(1 if fails or before != after else 0)


def write_matrix(out, rows, ops, users, ids, before, after):
    by = {(r["op"], r["user"]): r for r in rows}
    n_pass = sum(r["verdict"] == "PASS" for r in rows)
    denied = [r for r in rows if r["expected"] == "DENIED"]
    L = ["# Ma trận phân quyền tầng API — S2.9a", "",
         f"Chạy lúc {k.now_local().isoformat(timespec='seconds')} trên `{k.BASE_URL}`, database `{k.EVAL_DB}`. "
         "Môi trường chi tiết: `environment.md`. Từng request/response: `responses.jsonl`. Bảng phẳng: `results.csv`.",
         "",
         f"**Kết quả: {n_pass}/{len(rows)} ô khớp kỳ vọng** — {sum(r['verdict'] == 'PASS' for r in denied)}/"
         f"{len(denied)} lời gọi không có quyền bị từ chối `403 PERMISSION_DENIED`; "
         f"{sum(r['verdict'] == 'PASS' for r in rows if r['expected'] == 'ALLOWED')}/"
         f"{len(rows) - len(denied)} lời gọi có quyền đi qua được lớp phân quyền.",
         "",
         "Kỳ vọng suy ra từ quyền của vai trò trong `scripts/demo-capstone2/catalogue.sh` và biểu thức "
         "`@PreAuthorize` của endpoint (cột *Quyền cần*). Ký hiệu: **✔** có quyền, đã qua lớp phân quyền "
         "(kèm mã HTTP nghiệp vụ trả về sau đó) · **✖** bị từ chối 403 · **⚠** lệch kỳ vọng.", "",
         "| Mã | Phân hệ | Thao tác | Quyền cần | " + " | ".join(u for u, _ in users) + " |",
         "|---|---|---|---|" + "---|" * len(users)]
    for op in ops:
        cells = []
        for u, _ in users:
            r = by[(op[0], u)]
            mark = ("✔ " + str(r["http"])) if r["actual"] == "ALLOWED" else ("✖" if r["actual"] == "DENIED"
                                                                             else r["actual"] + " " + str(r["http"]))
            cells.append(mark if r["verdict"] == "PASS" else "⚠ " + mark)
        L.append(f"| {op[0]} | {op[1]} | {op[2]} | `{op[7]}` | " + " | ".join(cells) + " |")
    L += ["", "Vai trò của từng tài khoản: " + ", ".join(f"`{u}` = {r}" for u, r in users) + ".", "",
          "## Đích của các thao tác ghi", "",
          "Trạng thái lúc chạy: " + ", ".join(f"{k_} = {v}" for k_, v in ids["state"].items()) + ". "
          "Thao tác ghi nhắm vào chứng từ đã ở trạng thái cuối hoặc id không tồn tại, nên tài khoản có quyền "
          "cũng chỉ nhận 404/409/422, không ghi được dữ liệu.", "",
          "## Kiểm tra không đổi dữ liệu", "",
          "| Bảng / chứng từ | Trước | Sau |", "|---|---|---|"]
    for t in WATCHED_TABLES:
        L.append(f"| `{t}` (số dòng) | {before[0][t]} | {after[0][t]} |")
    for d in before[1]:
        L.append(f"| {d} (trạng thái, phiên bản) | {before[1][d]} | {after[1][d]} |")
    L += ["", "**Không đổi.**" if before == after else "**⚠ CÓ THAY ĐỔI — xem các dòng khác nhau ở trên.**", "",
          "## Cách đọc", "",
          "- 403 được trả trước khi service đọc hay ghi bất cứ gì: `@PreAuthorize` chạy trên proxy của service.",
          "- Một ô ✔ chỉ chứng minh lời gọi đã qua lớp phân quyền; việc nghiệp vụ có làm đúng hay không do các "
          "ca TC ở S2.2 chứng minh.",
          "- Body sai định dạng bị từ chối 400 ở bước validate, trước lớp phân quyền; script coi đó là "
          "INCONCLUSIVE, không tính là đạt. Ngoại lệ: nếu cùng body đó vai trò khác nhận 403 thì body đã qua "
          "bước validate, và 400 của vai trò có quyền là do service trả về sau lớp phân quyền (vd. W12, W13: "
          "nguồn hàng hoặc dòng giao không hợp lệ) — tính là ✔."]
    (out / "matrix.md").write_text("\n".join(L) + "\n", encoding="utf-8")


if __name__ == "__main__":
    main()

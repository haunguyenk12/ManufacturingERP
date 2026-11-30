"""scale_mrp.py — S2.6: thời gian chạy MRP khi dữ liệu lớn dần (mặc định 100 / 500 / 1.000 vật tư).

Mỗi mức tạo một bộ vật tư riêng qua REST API thật (tiền tố S<N>-), cùng cấu trúc với bộ VietWood:
  - thành phẩm (FG) = N/20; bán thành phẩm (SFG) = 3 × FG; nguyên vật liệu (RM) = phần còn lại;
  - BOM 3 cấp: mỗi FG gồm 3 SFG riêng + 4 RM; mỗi SFG gồm 4 RM. RM lấy từ chung một kho nguyên liệu nên nhiều nhánh
    dùng chung RM (MRP phải cộng dồn, B25);
  - thiết lập vật tư–kho như VietWood: FG ở WH-FG, SFG ở WH-WIP, RM ở WH-RM có tồn an toàn; không có tồn kho, nên mọi nhu
    cầu đều phải nổ hết các cấp (trường hợp nặng nhất cho phép nổ BOM);
  - một đơn bán gồm mọi FG của mức đó, rồi chạy MRP trên các dòng nhu cầu của đơn.
Đo: 1 lần làm nóng + PERF_MRP_RUNS lần (mặc định 5), lấy trung vị. Các mức chạy lần lượt trên cùng database, nên lúc đo mức
sau, database còn chứa dữ liệu của mức trước (ghi trong báo cáo).

🔴 GHI DỮ LIỆU: chỉ chạy trên database đo vừa nạp lại (reset-eval-db.sh). Đăng nhập admin bằng APP_BOOTSTRAP_ADMIN_PASSWORD
   trong .env (mật khẩu của bản sao lưu demo), không in ra.
"""
import csv
import datetime as dt
import os
import random
import time

import evalkit as k

SCALES = [int(x) for x in os.environ.get("SCALES", "100,500,1000").split(",")]
RUNS = int(os.environ.get("PERF_MRP_RUNS", "5"))


def admin_password():
    for line in (k.REPO / ".env").read_text(encoding="utf-8").splitlines():
        if line.startswith("APP_BOOTSTRAP_ADMIN_PASSWORD="):
            return line.split("=", 1)[1].strip().strip('"')
    k.die("không thấy APP_BOOTSTRAP_ADMIN_PASSWORD trong .env")


def login_admin():
    r = k.request("POST", "/auth/v1/login", body={"username": "admin", "password": admin_password()})
    return k.ok(r, "đăng nhập admin")["accessToken"]


def call(token, method, path, body=None, what=""):
    return k.ok(k.request(method, path, token=token, body=body), what or f"{method} {path}")


def build(scale, ctx, rnd):
    """Tạo vật tư, thiết lập kho và BOM của một mức; trả về danh sách FG và số lời gọi API."""
    admin, co, wh = ctx["admin"], ctx["co"], ctx["wh"]
    n_fg = max(1, scale // 20)
    n_sfg = 3 * n_fg
    n_rm = scale - n_fg - n_sfg
    pfx = f"S{scale}"
    calls = 0

    def item(code, typ):
        nonlocal calls
        calls += 1
        return call(admin, "POST", f"/v1/companies/{co}/items",
                    {"code": code, "name": f"Scale test {code}", "type": typ, "unit": "PCS", "lotTracked": False,
                     "serialTracked": False}, "tạo vật tư")["itemId"]

    def setting(item_id, wcode, supply, output, safety):
        nonlocal calls
        calls += 1
        call(admin, "PUT", "/v1/inventory/item-warehouse-settings",
             {"itemId": item_id, "warehouseId": wh[wcode], "safetyStock": safety, "reorderPoint": safety,
              "leadTimeDays": 5, "purchaseLeadTimeDays": 5, "manufacturingLeadTimeDays": 2,
              "defaultSupply": supply, "defaultOutput": output}, "thiết lập kho")

    def bom(parent_id, comps):
        nonlocal calls
        bid = call(admin, "POST", f"/v1/companies/{co}/boms",
                   {"parentItemId": parent_id, "revision": "A", "description": "Scale test BOM"}, "tạo BOM")["bomId"]
        for i, (cid, qty) in enumerate(comps, 1):
            call(admin, "POST", f"/v1/boms/{bid}/lines",
                 {"componentItemId": cid, "lineNo": i, "quantityPer": qty, "scrapRate": 0}, "dòng BOM")
        call(admin, "POST", f"/v1/boms/{bid}/activate", None, "kích hoạt BOM")
        calls += 2 + len(comps)

    rms = []
    for i in range(n_rm):
        rid = item(f"{pfx}-RM-{i:04d}", "RAW_MATERIAL")
        setting(rid, "WH-RM", True, False, rnd.choice([0, 10, 20, 50]))
        rms.append(rid)
    fgs = []
    for f in range(n_fg):
        sfgs = []
        for s in range(3):
            sid = item(f"{pfx}-SFG-{f:03d}-{s}", "WIP")
            setting(sid, "WH-WIP", True, True, 0)
            bom(sid, [(r, rnd.choice([1, 2, 4])) for r in rnd.sample(rms, 4)])
            sfgs.append(sid)
        fid = item(f"{pfx}-FG-{f:03d}", "FINISHED_GOOD")
        setting(fid, "WH-FG", False, True, 0)
        bom(fid, [(s, 1) for s in sfgs] + [(r, rnd.choice([1, 2, 4, 8])) for r in rnd.sample(rms, 4)])
        fgs.append(fid)
    return fgs, dict(fg=n_fg, sfg=n_sfg, rm=n_rm, bom_lines=n_fg * 7 + n_sfg * 4, api_calls=calls)


def demand_ids(ctx, so_id):
    lines = {l for (l,) in k.sql(f"select sales_order_line_id from sales_order_lines where sales_order_id='{so_id}'")}
    ids, page = [], 0
    while True:
        res = call(ctx["planner"], "GET", f"/v1/planning/demands?companyId={ctx['co']}&plantId={ctx['plant']}"
                                          f"&status=OPEN&page={page}&size=100", None, "đọc nhu cầu")
        ids += [d["planningDemandId"] for d in res["content"] if d.get("referenceId") in lines]
        page += 1
        if page >= res.get("totalPages", 1):
            return ids


def main():
    k.guard_writes()
    out = k.evidence_dir("scale-mrp")
    co, plant = k.sql_one("select c.company_id, p.plant_id from companies c join plants p using(company_id) "
                          "where c.code='VIETWOOD'")
    wh = {c: i for i, c in k.sql(f"select warehouse_id, code from warehouses where plant_id='{plant}'")}
    cus = k.sql_one("select customer_id from customers where code='CUS-AN-PHAT'")
    ctx = dict(co=co, plant=plant, wh=wh, admin=login_admin(), planner=k.login("planner"), sales=k.login("sales"))
    today = dt.date.today()
    raw, summary = [], []

    for scale in SCALES:
        rnd = random.Random(scale)                    # deterministic data for each scale
        t0 = time.perf_counter()
        fgs, shape = build(scale, ctx, rnd)
        build_s = time.perf_counter() - t0
        so = call(ctx["sales"], "POST", "/sales-orders/v1",
                  {"companyId": co, "plantId": plant, "orderNo": f"SO-SCALE-{scale}", "customerName": "An Phat Furniture Store",
                   "customerId": cus, "orderDate": str(today), "note": f"S2.6 scale test, {scale} items",
                   "lines": [{"itemId": f, "orderedQuantity": rnd.choice([5, 10, 20]),
                              "dueDate": str(today + dt.timedelta(days=30))} for f in fgs]}, "tạo đơn")
        call(ctx["sales"], "POST", f"/sales-orders/v1/{so['salesOrderId']}/confirm", {"expectedVersion": so["version"]},
             "xác nhận đơn")
        ids = demand_ids(ctx, so["salesOrderId"])
        body = {"companyId": co, "plantId": plant, "demandWarehouseId": wh["WH-FG"], "horizonStartDate": str(today),
                "horizonEndDate": str(today + dt.timedelta(days=90)), "demandLineIds": ids}
        times, last = [], None
        for i in range(1 + RUNS):
            r = k.request("POST", "/v1/planning-runs", token=ctx["planner"], body=body)
            res = k.ok(r, f"MRP mức {scale}")
            raw.append(dict(scale=scale, iteration=i + 1, warmup=i == 0, http=r.status, ms=round(r.ms, 1),
                            run=res["code"], status=res["status"], plannedWorkOrders=res.get("plannedWorkOrders"),
                            plannedPurchaseRecommendations=res.get("plannedPurchaseRecommendations")))
            if i > 0:
                times.append(r.ms)
            last = res
        lines_ = k.sql(f"select requirement_level, count(*) from mrp_requirement_lines where mrp_run_id='{last['mrpRunId']}' "
                       "group by 1 order by 1")
        n_lines = sum(int(c) for _, c in lines_)
        items_in_db = k.sql_one("select count(*) from items")
        summary.append(dict(scale=scale, **shape, demand_lines=len(ids), items_in_db=items_in_db,
                            requirement_lines=n_lines, by_level=" / ".join(f"cấp {l}: {c}" for l, c in lines_),
                            status=last["status"], work_orders=last.get("plannedWorkOrders"),
                            purchases=last.get("plannedPurchaseRecommendations"), runs=len(times),
                            median=k.median_ms(times), min=min(times), max=max(times), build_s=round(build_s, 1)))
        s = summary[-1]
        print(f"scale {scale}: {s['requirement_lines']} requirement lines, MRP median {s['median']:.0f} ms "
              f"(min {s['min']:.0f}, max {s['max']:.0f}); setup {build_s:.0f} s, {shape['api_calls']} API calls")

    with open(out / "raw.csv", "w", newline="", encoding="utf-8-sig") as fh:
        w = csv.DictWriter(fh, fieldnames=list(raw[0]))
        w.writeheader()
        w.writerows(raw)
    L = ["# MRP trên dữ liệu lớn dần — S2.6", "",
         f"Chạy lúc {k.now_local().isoformat(timespec='seconds')} trên `{k.BASE_URL}`, database `{k.EVAL_DB}` (bản sao VietWood, "
         "thêm dữ liệu sinh qua API). Môi trường: `environment.md`. Từng lần chạy: `raw.csv`.", "",
         "| Mức (vật tư) | FG / SFG / RM | Dòng BOM | Dòng nhu cầu đơn bán | Dòng nhu cầu vật tư của lượt | Kết quả lượt | "
         "Đề xuất SX / mua | Số lần đo | Trung vị MRP | Min – Max |",
         "|---:|---|---:|---:|---|---|---|---:|---:|---|"]
    for s in summary:
        L.append(f"| {s['scale']} | {s['fg']} / {s['sfg']} / {s['rm']} | {s['bom_lines']} | {s['demand_lines']} | "
                 f"{s['requirement_lines']} ({s['by_level']}) | {s['status']} | {s['work_orders']} / {s['purchases']} | "
                 f"{s['runs']} | **{s['median']:.0f} ms** | {s['min']:.0f} – {s['max']:.0f} ms |")
    L += ["", "## Cách dựng dữ liệu", "",
          "- Mọi vật tư, thiết lập kho, BOM, đơn bán đều tạo qua REST API thật (không chèn SQL), giống `seed.sh`.",
          "- BOM 3 cấp: mỗi thành phẩm gồm 3 bán thành phẩm riêng và 4 nguyên vật liệu; mỗi bán thành phẩm gồm 4 nguyên vật liệu. "
          "Nguyên vật liệu chọn ngẫu nhiên (seed cố định theo mức) từ chung một danh sách, nên nhiều nhánh dùng chung vật tư.",
          "- Không có tồn kho cho dữ liệu sinh thêm, nên MRP phải nổ hết mọi cấp cho mọi dòng — trường hợp nặng cho phép nổ BOM.",
          "- Các mức chạy lần lượt trên cùng database; cột \"vật tư trong DB\" dưới đây cho biết tổng số vật tư lúc đo.", "",
          "| Mức | Vật tư trong DB lúc đo | Thời gian dựng dữ liệu | Số lời gọi API để dựng |", "|---:|---:|---:|---:|"]
    L += [f"| {s['scale']} | {s['items_in_db']} | {s['build_s']} s | {s['api_calls']} |" for s in summary]
    L += ["", "## Giới hạn", "",
          "- Một người dùng, gọi tuần tự, client và server cùng máy; không phải phép thử tải đồng thời.",
          "- MRP chạy đồng bộ trong request (quyết định thiết kế ở 3.9); số đo này là thời gian người lập kế hoạch phải chờ."]
    (out / "summary.md").write_text("\n".join(L) + "\n", encoding="utf-8")
    k.write_environment(out, {"Mức đo": ", ".join(map(str, SCALES))})
    print(f"-> {out}")


if __name__ == "__main__":
    main()

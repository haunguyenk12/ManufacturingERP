# Ma trận phân quyền tầng API — S2.9a

Chạy lúc 2026-11-30T12:06:27+07:00 trên `http://localhost:18080/api`, database `manufacturing_erp_eval`. Môi trường chi tiết: `environment.md`. Từng request/response: `responses.jsonl`. Bảng phẳng: `results.csv`.

**Kết quả: 192/192 ô khớp kỳ vọng** — 145/145 lời gọi không có quyền bị từ chối `403 PERMISSION_DENIED`; 47/47 lời gọi có quyền đi qua được lớp phân quyền.

Kỳ vọng suy ra từ quyền của vai trò trong `scripts/demo-capstone2/catalogue.sh` và biểu thức `@PreAuthorize` của endpoint (cột *Quyền cần*). Ký hiệu: **✔** có quyền, đã qua lớp phân quyền (kèm mã HTTP nghiệp vụ trả về sau đó) · **✖** bị từ chối 403 · **⚠** lệch kỳ vọng.

| Mã | Phân hệ | Thao tác | Quyền cần | director | planner | storekeeper | buyer | sales | supervisor | worker | inspector |
|---|---|---|---|---|---|---|---|---|---|---|---|
| R01 | Work order | Xem danh sách lệnh sản xuất | `PERM_WORK_ORDER_READ` | ✔ 200 | ✔ 200 | ✔ 200 | ✖ | ✖ | ✔ 200 | ✔ 200 | ✔ 200 |
| R02 | Purchasing | Xem danh sách đơn mua | `PERM_PURCHASE_ORDER_READ` | ✔ 200 | ✔ 200 | ✔ 200 | ✔ 200 | ✖ | ✖ | ✖ | ✔ 200 |
| R03 | Purchasing | Xem hàng đợi QC hàng mua | `PERM_PURCHASE_QC_READ` | ✔ 200 | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✔ 200 |
| R04 | Sales | Xem danh sách đơn bán | `PERM_SALES_ORDER_READ` | ✔ 200 | ✔ 200 | ✔ 200 | ✖ | ✔ 200 | ✖ | ✖ | ✖ |
| R05 | Planning | Xem danh sách lượt MRP | `PERM_MRP_READ` | ✔ 200 | ✔ 200 | ✖ | ✔ 200 | ✖ | ✖ | ✖ | ✖ |
| R06 | Delivery | Xem danh sách phiếu giao | `PERM_DELIVERY_READ` | ✔ 200 | ✖ | ✔ 200 | ✖ | ✔ 200 | ✖ | ✖ | ✖ |
| R07 | Billing | Xem danh sách hoá đơn | `PERM_SALES_INVOICE_READ` | ✔ 200 | ✖ | ✖ | ✖ | ✔ 200 | ✖ | ✖ | ✖ |
| R08 | Billing | Xem danh sách phiếu thu | `PERM_CUSTOMER_PAYMENT_READ` | ✔ 200 | ✖ | ✖ | ✖ | ✔ 200 | ✖ | ✖ | ✖ |
| R09 | Costing | Xem giá thành một lệnh (WO-0001) | `PERM_WORK_ORDER_VARIANCE_READ | PERM_PRODUCTION_COST_CALCULATE` | ✔ 200 | ✖ | ✖ | ✖ | ✖ | ✔ 200 | ✖ | ✖ |
| R10 | Admin | Xem danh sách người dùng | `PERM_ACCESS_MANAGE` | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ |
| R11 | Admin | Xem danh sách vai trò | `PERM_ACCESS_MANAGE` | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ |
| W01 | Planning | Chạy MRP | `PERM_MRP_RUN` | ✖ | ✔ 404 | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ |
| W02 | Sales | Xác nhận đơn bán (SO-0001 đã CONFIRMED) | `PERM_SALES_ORDER_MANAGE` | ✖ | ✖ | ✖ | ✖ | ✔ 409 | ✖ | ✖ | ✖ |
| W03 | Purchasing | Xác nhận đơn mua (PO-0001 đã FULLY_RECEIVED) | `PERM_PURCHASE_ORDER_MANAGE` | ✖ | ✖ | ✖ | ✔ 409 | ✖ | ✖ | ✖ | ✖ |
| W04 | Purchasing | Ghi sổ phiếu nhận hàng (đã POSTED) | `PERM_GOODS_RECEIPT_POST` | ✖ | ✖ | ✔ 409 | ✖ | ✖ | ✖ | ✖ | ✖ |
| W05 | Incoming QC | Ra quyết định QC hàng mua (dòng đã kiểm xong) | `PERM_PURCHASE_QC_MANAGE` | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✖ | ✔ 409 |
| W06 | Work order | Đóng lệnh — đường cũ, không chốt giá (WO-0001 đã CLOSED) | `PERM_WORK_ORDER_MANAGE` | ✖ | ✔ 409 | ✖ | ✖ | ✖ | ✔ 409 | ✖ | ✖ |
| W07 | Execution | Duyệt yêu cầu cấp vượt định mức (id không tồn tại) | `PERM_MATERIAL_ISSUE_APPROVE` | ✔ 404 | ✖ | ✖ | ✖ | ✖ | ✔ 404 | ✖ | ✖ |
| W08 | Execution | Báo sản lượng (WO-0001 đã CLOSED) | `PERM_PRODUCTION_EXECUTION_MANAGE` | ✖ | ✖ | ✖ | ✖ | ✖ | ✔ 409 | ✔ 409 | ✖ |
| W09 | Execution | Duyệt phiếu nhập thành phẩm (đã APPROVED) | `PERM_PRODUCTION_RECEIPT_APPROVE` | ✔ 409 | ✖ | ✖ | ✖ | ✖ | ✔ 409 | ✖ | ✖ |
| W10 | Costing | Tính thử giá thành (WO-0001 đã CLOSED) | `PERM_PRODUCTION_COST_CALCULATE` | ✖ | ✖ | ✖ | ✖ | ✖ | ✔ 409 | ✖ | ✖ |
| W11 | Costing | Chốt giá thành và đóng lệnh (WO-0001 đã CLOSED) | `PERM_WORK_ORDER_CLOSE & (PERM_WORK_ORDER_VARIANCE_READ | PERM_PRODUCTION_COST_CALCULATE)` | ✔ 404 | ✖ | ✖ | ✖ | ✖ | ✔ 404 | ✖ | ✖ |
| W12 | Delivery | Lập phiếu giao cho SO-0001 (nguồn hàng không hợp lệ) | `PERM_DELIVERY_MANAGE` | ✖ | ✖ | ✔ 400 | ✖ | ✖ | ✖ | ✖ | ✖ |
| W13 | Billing | Lập hoá đơn cho SO-0001 (dòng giao không tồn tại) | `PERM_SALES_INVOICE_MANAGE` | ✖ | ✖ | ✖ | ✖ | ✔ 400 | ✖ | ✖ | ✖ |

Vai trò của từng tài khoản: `director` = PLANT_DIRECTOR, `planner` = PRODUCTION_PLANNER, `storekeeper` = STOREKEEPER, `buyer` = PURCHASING_OFFICER, `sales` = SALES_OFFICER, `supervisor` = PRODUCTION_SUPERVISOR, `worker` = PRODUCTION_WORKER, `inspector` = QC_INSPECTOR.

## Đích của các thao tác ghi

Trạng thái lúc chạy: WO-0001 = CLOSED, PO-0001 = FULLY_RECEIVED, GR = POSTED, PR = APPROVED, SO-0001 = CONFIRMED. Thao tác ghi nhắm vào chứng từ đã ở trạng thái cuối hoặc id không tồn tại, nên tài khoản có quyền cũng chỉ nhận 404/409/422, không ghi được dữ liệu.

## Kiểm tra không đổi dữ liệu

| Bảng / chứng từ | Trước | Sau |
|---|---|---|
| `mrp_runs` (số dòng) | 0 | 0 |
| `deliveries` (số dòng) | 0 | 0 |
| `sales_invoices` (số dòng) | 0 | 0 |
| `customer_payments` (số dòng) | 0 | 0 |
| `production_executions` (số dòng) | 5 | 5 |
| `production_cost_runs` (số dòng) | 1 | 1 |
| `material_issues` (số dòng) | 2 | 2 |
| `purchase_quality_decisions` (số dòng) | 2 | 2 |
| `stock_movements` (số dòng) | 22 | 22 |
| `goods_receipts` (số dòng) | 1 | 1 |
| `work_orders` (số dòng) | 2 | 2 |
| `sales_orders` (số dòng) | 2 | 2 |
| `purchase_orders` (số dòng) | 2 | 2 |
| WO-0001 (trạng thái, phiên bản) | CLOSED v17 | CLOSED v17 |
| PO-0001 (trạng thái, phiên bản) | FULLY_RECEIVED v2 | FULLY_RECEIVED v2 |
| SO-0001 (trạng thái, phiên bản) | CONFIRMED v2 | CONFIRMED v2 |
| GR (PO-0001) (trạng thái, phiên bản) | POSTED v3 | POSTED v3 |
| PR (WO-0001) (trạng thái, phiên bản) | APPROVED v3 | APPROVED v3 |

**Không đổi.**

## Cách đọc

- 403 được trả trước khi service đọc hay ghi bất cứ gì: `@PreAuthorize` chạy trên proxy của service.
- Một ô ✔ chỉ chứng minh lời gọi đã qua lớp phân quyền; việc nghiệp vụ có làm đúng hay không do các ca TC ở S2.2 chứng minh.
- Body sai định dạng bị từ chối 400 ở bước validate, trước lớp phân quyền; script coi đó là INCONCLUSIVE, không tính là đạt. Ngoại lệ: nếu cùng body đó vai trò khác nhận 403 thì body đã qua bước validate, và 400 của vai trò có quyền là do service trả về sau lớp phân quyền (vd. W12, W13: nguồn hàng hoặc dòng giao không hợp lệ) — tính là ✔.

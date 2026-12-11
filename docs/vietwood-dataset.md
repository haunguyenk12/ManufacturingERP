# Dữ liệu trong bộ demo VietWood (`VIETWOOD`)

> Trích trực tiếp từ bản sao lưu `vietwood-crossplant-before-video-2026-12-07.dump` (bản `restore-neon.ps1` nạp mặc định), schema `V101`.
> Chứng từ phát sinh sau khi nạp (đơn mới, lượt MRP, phiếu giao…) **không** có trong file này.
> Cách dựng bộ dữ liệu và mật khẩu: [demo-capstone2-guide.md](demo-capstone2-guide.md).

Tiền tính bằng **VND**. Thời gian theo giờ Việt Nam (UTC+7). Toàn bộ chứng từ gốc được `admin` tạo lúc seed, sáng **27/11/2026**; phần nhà máy Đồng Nai được thêm ngày **30/11/2026**.

## Tóm tắt

| Nhóm | Số lượng | Nhóm | Số lượng |
|---|---:|---|---:|
| Công ty | 1 | Đơn bán | 4 |
| Nhà máy | 2 | Đơn mua | 2 |
| Kho | 6 | Phiếu nhận hàng | 1 |
| Vật tư | 12 | Lệnh sản xuất | 2 |
| BOM / quy trình | 4 / 4 | Phiếu cấp vật tư | 2 |
| Tổ sản xuất | 4 | Phiếu nhập thành phẩm | 1 |
| Nhà cung cấp / khách hàng | 2 / 2 | Lô hàng | 1 |
| Tài khoản / vai trò | 10 / 11 | Phiếu nhập xuất kho | 22 |

**Mục lục:** [1. Tổ chức](#1-tổ-chức) · [2. Tài khoản và quyền](#2-tài-khoản-và-quyền) · [3. Vật tư](#3-vật-tư) · [4. BOM](#4-định-mức-bom) · [5. Xưởng và quy trình](#5-xưởng-và-quy-trình) · [6. Đối tác](#6-đối-tác) · [7. Tồn kho](#7-tồn-kho) · [8. Mua hàng](#8-mua-hàng) · [9. Bán hàng](#9-bán-hàng) · [10. Sản xuất](#10-sản-xuất) · [11. Giá thành](#11-giá-thành) · [12. Nhật ký](#12-nhật-ký-hệ-thống) · [13. Phần chưa có dữ liệu](#13-phần-chưa-có-dữ-liệu)

## 1. Tổ chức

**Công ty:** `VIETWOOD` — VietWood Furniture Co., Ltd.

| Nhà máy | Tên | Múi giờ |
|---|---|---|
| `PLANT-BINHDUONG` | Binh Duong Plant | Asia/Ho_Chi_Minh |
| `PLANT-DONGNAI` | Dong Nai Plant | Asia/Ho_Chi_Minh |

| Kho | Tên | Loại | Nhà máy |
|---|---|---|---|
| `WH-RM` | Raw Materials Warehouse | RAW_MATERIAL | `PLANT-BINHDUONG` |
| `WH-WIP` | Work-in-Progress Warehouse | WIP | `PLANT-BINHDUONG` |
| `WH-FG` | Finished Goods Warehouse | FINISHED_GOODS | `PLANT-BINHDUONG` |
| `WH-QC` | Quality Inspection Warehouse | QUALITY | `PLANT-BINHDUONG` |
| `WH-SCRAP` | Scrap Warehouse | SCRAP | `PLANT-BINHDUONG` |
| `WH-DN-FG` | Dong Nai Finished Goods Warehouse | FINISHED_GOODS | `PLANT-DONGNAI` |

Công ty, nhà máy và kho đều ở trạng thái `ACTIVE`.

**Phạm vi truy cập:**

| Mã | Tên | Loại | Gồm |
|---|---|---|---|
| `GLOBAL_ALL` | Global access | GLOBAL | Toàn hệ thống |
| `SCOPE-PLANT-BINHDUONG` | Entire Binh Duong Plant | PLANT | `PLANT-BINHDUONG` |
| `SCOPE-PLANT-DONGNAI` | Entire Dong Nai Plant | PLANT | `PLANT-DONGNAI` |

## 2. Tài khoản và quyền

| Tài khoản | Email | Vai trò | Phạm vi | Hết hạn |
|---|---|---|---|---|
| `admin` | admin@omniplant.vn | `ADMIN` | `GLOBAL_ALL` | Không |
| `director` | director@vietwood.example | `PLANT_DIRECTOR` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `planner` | planner@vietwood.example | `PRODUCTION_PLANNER` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `storekeeper` | storekeeper@vietwood.example | `STOREKEEPER` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `buyer` | buyer@vietwood.example | `PURCHASING_OFFICER` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `sales` | sales@vietwood.example | `SALES_OFFICER` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `supervisor` | supervisor@vietwood.example | `PRODUCTION_SUPERVISOR` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `worker` | worker@vietwood.example | `PRODUCTION_WORKER` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `inspector` | inspector@vietwood.example | `QC_INSPECTOR` | `SCOPE-PLANT-BINHDUONG` | 27/11/2027 |
| `sales.dongnai` | sales.dongnai@vietwood.example | `SALES_OFFICER` | `SCOPE-PLANT-DONGNAI` | 30/11/2027 |

Tất cả ở trạng thái `ACTIVE`. Ngoài vai trò được gán theo phạm vi ở trên, mỗi tài khoản nghiệp vụ còn mang vai trò nền `OPERATOR` (bảng `user_roles`), riêng `admin` mang `ADMIN`.

| Vai trò | Tên | Loại | Số quyền | Mô tả |
|---|---|---|---:|---|
| `ADMIN` | ADMIN | Hệ thống | 80 | System administrator with full access |
| `MANAGER` | MANAGER | Hệ thống | 77 | Production/inventory manager |
| `OPERATOR` | OPERATOR | Hệ thống | 24 | Shop floor operator with limited access |
| `PLANT_DIRECTOR` | Plant Director | VietWood | 34 | Views every module; approves over-BOM material issues and finished goods receipts; closes work orders |
| `PRODUCTION_PLANNER` | Production Planner | VietWood | 22 | BOMs, routings, MRP runs, supply suggestions, work order creation |
| `STOREKEEPER` | Storekeeper | VietWood | 21 | Goods receipts, material issues and returns, finished goods receipts, stock transfers, deliveries |
| `PURCHASING_OFFICER` | Purchasing Officer | VietWood | 13 | Suppliers, purchase requisitions, purchase orders |
| `SALES_OFFICER` | Sales Officer | VietWood | 16 | Customers, sales orders, selling prices, invoices, payments |
| `PRODUCTION_SUPERVISOR` | Production Supervisor | VietWood | 29 | Runs work orders: reservations, material issues, output reporting, finished goods receipt approval, closing |
| `PRODUCTION_WORKER` | Production Worker | VietWood | 10 | Views work orders and reports operation output; cannot approve or exceed the BOM |
| `QC_INSPECTOR` | QC Inspector | VietWood | 12 | Inspects purchased goods and finished goods; decides lot disposition |

<details>
<summary>Danh sách quyền của từng vai trò (bỏ tiền tố <code>PERM_</code>)</summary>

- **`ADMIN`** (80): `ACCESS_MANAGE`, `AUDIT_READ`, `BOM_MANAGE`, `BOM_READ`, `CAPACITY_MANAGE`, `CAPACITY_READ`, `COSTING_MANAGE`, `COSTING_READ`, `COST_RATE_MANAGE`, `CUSTOMER_MANAGE`, `CUSTOMER_PAYMENT_MANAGE`, `CUSTOMER_PAYMENT_POST`, `CUSTOMER_PAYMENT_READ`, `CUSTOMER_READ`, `DATA_IMPORT_EXECUTE`, `DATA_IMPORT_READ`, `DELIVERY_MANAGE`, `DELIVERY_POST`, `DELIVERY_READ`, `GOODS_RECEIPT_MANAGE`, `GOODS_RECEIPT_POST`, `GOODS_RECEIPT_READ`, `INVENTORY_MANAGE`, `INVENTORY_MOVE`, `INVENTORY_READ`, `ITEM_MANAGE`, `ITEM_READ`, `MATERIAL_ISSUE_APPROVE`, `MATERIAL_ISSUE_MANAGE`, `MATERIAL_ISSUE_OVERRIDE`, `MATERIAL_RESERVATION_MANAGE`, `MATERIAL_RETURN_MANAGE`, `MATERIAL_RETURN_READ`, `MRP_READ`, `MRP_RUN`, `ORG_MANAGE`, `ORG_READ`, `PLANNING_DEMAND_MANAGE`, `PLANNING_DEMAND_READ`, `PLANNING_READ`, `PRODUCTION_COST_CALCULATE`, `PRODUCTION_EXECUTION_MANAGE`, `PRODUCTION_EXECUTION_READ`, `PRODUCTION_QC_READ`, `PRODUCTION_RECEIPT_APPROVE`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_MANAGE`, `PURCHASE_ORDER_READ`, `PURCHASE_QC_MANAGE`, `PURCHASE_QC_READ`, `PURCHASE_REQUISITION_MANAGE`, `PURCHASE_REQUISITION_READ`, `QUALITY_DISPOSITION`, `ROUTING_MANAGE`, `ROUTING_READ`, `SALES_INVOICE_MANAGE`, `SALES_INVOICE_POST`, `SALES_INVOICE_READ`, `SALES_ORDER_MANAGE`, `SALES_ORDER_READ`, `SALES_PRICE_MANAGE`, `SHIFT_MANAGE`, `SHIFT_READ`, `SUPPLIER_MANAGE`, `SUPPLIER_READ`, `SUPPLY_SUGGESTION_MANAGE`, `UOM_MANAGE`, `UOM_READ`, `WIP_MANAGE`, `WIP_READ`, `WORK_CALENDAR_MANAGE`, `WORK_CALENDAR_READ`, `WORK_CENTER_MANAGE`, `WORK_CENTER_READ`, `WORK_ORDER_CLOSE`, `WORK_ORDER_EXECUTE`, `WORK_ORDER_MANAGE`, `WORK_ORDER_READ`, `WORK_ORDER_VARIANCE_READ`
- **`MANAGER`** (77): mọi quyền của `ADMIN`, trừ `ACCESS_MANAGE`, `AUDIT_READ`, `ORG_MANAGE`
- **`OPERATOR`** (24): `BOM_READ`, `CAPACITY_READ`, `GOODS_RECEIPT_POST`, `INVENTORY_MOVE`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_MANAGE`, `MRP_READ`, `ORG_READ`, `PLANNING_DEMAND_READ`, `PRODUCTION_EXECUTION_MANAGE`, `PRODUCTION_EXECUTION_READ`, `PRODUCTION_RECEIPT_MANAGE`, `PURCHASE_ORDER_READ`, `PURCHASE_REQUISITION_READ`, `ROUTING_READ`, `SALES_ORDER_READ`, `SHIFT_READ`, `UOM_READ`, `WIP_MANAGE`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_EXECUTE`, `WORK_ORDER_READ`
- **`PLANT_DIRECTOR`** (34): `BOM_READ`, `CAPACITY_READ`, `COSTING_READ`, `CUSTOMER_PAYMENT_READ`, `CUSTOMER_READ`, `DELIVERY_READ`, `GOODS_RECEIPT_READ`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_APPROVE`, `MATERIAL_RETURN_READ`, `MRP_READ`, `ORG_READ`, `PLANNING_DEMAND_READ`, `PLANNING_READ`, `PRODUCTION_EXECUTION_READ`, `PRODUCTION_QC_READ`, `PRODUCTION_RECEIPT_APPROVE`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_READ`, `PURCHASE_QC_READ`, `PURCHASE_REQUISITION_READ`, `ROUTING_READ`, `SALES_INVOICE_READ`, `SALES_ORDER_READ`, `SHIFT_READ`, `SUPPLIER_READ`, `UOM_READ`, `WIP_READ`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_CLOSE`, `WORK_ORDER_READ`, `WORK_ORDER_VARIANCE_READ`
- **`PRODUCTION_PLANNER`** (22): `BOM_MANAGE`, `BOM_READ`, `CAPACITY_READ`, `INVENTORY_READ`, `ITEM_READ`, `MRP_READ`, `MRP_RUN`, `ORG_READ`, `PLANNING_DEMAND_MANAGE`, `PLANNING_DEMAND_READ`, `PLANNING_READ`, `PURCHASE_ORDER_READ`, `ROUTING_MANAGE`, `ROUTING_READ`, `SALES_ORDER_READ`, `SHIFT_READ`, `SUPPLY_SUGGESTION_MANAGE`, `UOM_READ`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_MANAGE`, `WORK_ORDER_READ`
- **`STOREKEEPER`** (21): `DELIVERY_MANAGE`, `DELIVERY_POST`, `DELIVERY_READ`, `GOODS_RECEIPT_MANAGE`, `GOODS_RECEIPT_POST`, `GOODS_RECEIPT_READ`, `INVENTORY_MANAGE`, `INVENTORY_MOVE`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_MANAGE`, `MATERIAL_RESERVATION_MANAGE`, `MATERIAL_RETURN_MANAGE`, `MATERIAL_RETURN_READ`, `ORG_READ`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_READ`, `SALES_ORDER_READ`, `UOM_READ`, `WORK_ORDER_READ`
- **`PURCHASING_OFFICER`** (13): `GOODS_RECEIPT_READ`, `INVENTORY_READ`, `ITEM_READ`, `MRP_READ`, `ORG_READ`, `PURCHASE_ORDER_MANAGE`, `PURCHASE_ORDER_READ`, `PURCHASE_REQUISITION_MANAGE`, `PURCHASE_REQUISITION_READ`, `SUPPLIER_MANAGE`, `SUPPLIER_READ`, `SUPPLY_SUGGESTION_MANAGE`, `UOM_READ`
- **`SALES_OFFICER`** (16): `CUSTOMER_MANAGE`, `CUSTOMER_PAYMENT_MANAGE`, `CUSTOMER_PAYMENT_POST`, `CUSTOMER_PAYMENT_READ`, `CUSTOMER_READ`, `DELIVERY_READ`, `INVENTORY_READ`, `ITEM_READ`, `ORG_READ`, `SALES_INVOICE_MANAGE`, `SALES_INVOICE_POST`, `SALES_INVOICE_READ`, `SALES_ORDER_MANAGE`, `SALES_ORDER_READ`, `SALES_PRICE_MANAGE`, `UOM_READ`
- **`PRODUCTION_SUPERVISOR`** (29): `BOM_READ`, `CAPACITY_READ`, `COSTING_READ`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_APPROVE`, `MATERIAL_ISSUE_MANAGE`, `MATERIAL_RESERVATION_MANAGE`, `MATERIAL_RETURN_MANAGE`, `MATERIAL_RETURN_READ`, `ORG_READ`, `PRODUCTION_COST_CALCULATE`, `PRODUCTION_EXECUTION_MANAGE`, `PRODUCTION_EXECUTION_READ`, `PRODUCTION_RECEIPT_APPROVE`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_READ`, `ROUTING_READ`, `SHIFT_READ`, `UOM_READ`, `WIP_MANAGE`, `WIP_READ`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_CLOSE`, `WORK_ORDER_EXECUTE`, `WORK_ORDER_MANAGE`, `WORK_ORDER_READ`, `WORK_ORDER_VARIANCE_READ`
- **`PRODUCTION_WORKER`** (10): `BOM_READ`, `INVENTORY_READ`, `ITEM_READ`, `ORG_READ`, `PRODUCTION_EXECUTION_MANAGE`, `PRODUCTION_EXECUTION_READ`, `ROUTING_READ`, `UOM_READ`, `WORK_ORDER_EXECUTE`, `WORK_ORDER_READ`
- **`QC_INSPECTOR`** (12): `GOODS_RECEIPT_READ`, `INVENTORY_READ`, `ITEM_READ`, `ORG_READ`, `PRODUCTION_QC_READ`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_READ`, `PURCHASE_QC_MANAGE`, `PURCHASE_QC_READ`, `QUALITY_DISPOSITION`, `UOM_READ`, `WORK_ORDER_READ`

</details>

## 3. Vật tư

**Đơn vị tính:** `PCS` Piece · `SHEET` Sheet · `LTR` Liter · `KG` Kilogram · `SET` Set (chưa vật tư nào dùng `SET`).

| Mã | Tên | Loại | Đơn vị | Theo lô |
|---|---|---|---|---|
| `FG-DINING-TABLE` | Rubberwood Dining Table, 4 Seats | FINISHED_GOOD | PCS | Có |
| `FG-DINING-CHAIR` | Rubberwood Dining Chair | FINISHED_GOOD | PCS | Có |
| `SFG-TABLE-TOP` | Painted Table Top | WIP | PCS | Không |
| `SFG-CHAIR-FRAME` | Assembled Chair Frame | WIP | PCS | Không |
| `RM-WOOD-PANEL` | Rubberwood Panel 1200x800x25mm | RAW_MATERIAL | SHEET | Không |
| `RM-WOOD-BAR` | Rubberwood Bar 40x40mm, 1m Long | RAW_MATERIAL | PCS | Không |
| `RM-TABLE-LEG` | Turned Wooden Table Leg | RAW_MATERIAL | PCS | Không |
| `RM-CHAIR-SEAT` | Upholstered Chair Seat | RAW_MATERIAL | PCS | Không |
| `RM-HEX-SCREW` | M6 Hex Screw | RAW_MATERIAL | PCS | Không |
| `RM-WOOD-GLUE` | Wood Glue | RAW_MATERIAL | KG | Không |
| `RM-PU-PAINT` | Glossy PU Paint | RAW_MATERIAL | LTR | Không |
| `RM-CARTON-BOX` | Packing Carton Box | RAW_MATERIAL | PCS | Không |

Tất cả `ACTIVE`, không vật tư nào theo serial.

**Thiết lập vật tư – kho:**

| Vật tư | Kho | Tồn an toàn | Điểm đặt hàng | Lead time (ngày) | Kho cấp mặc định | Kho nhập mặc định |
|---|---|---:|---:|---:|---|---|
| `FG-DINING-TABLE` | `WH-FG` | 0 | 0 | 5 | Không | Có |
| `FG-DINING-CHAIR` | `WH-FG` | 0 | 0 | 3 | Không | Có |
| `SFG-TABLE-TOP` | `WH-WIP` | 0 | 0 | 2 | Có | Có |
| `SFG-CHAIR-FRAME` | `WH-WIP` | 0 | 0 | 2 | Có | Có |
| `RM-WOOD-PANEL` | `WH-RM` | 10 | 15 | 10 | Có | Không |
| `RM-WOOD-BAR` | `WH-RM` | 100 | 200 | 10 | Có | Không |
| `RM-TABLE-LEG` | `WH-RM` | 20 | 40 | 7 | Có | Không |
| `RM-CHAIR-SEAT` | `WH-RM` | 20 | 30 | 7 | Có | Không |
| `RM-HEX-SCREW` | `WH-RM` | 200 | 500 | 5 | Có | Không |
| `RM-WOOD-GLUE` | `WH-RM` | 2 | 4 | 5 | Có | Không |
| `RM-PU-PAINT` | `WH-RM` | 10 | 20 | 5 | Có | Không |
| `RM-CARTON-BOX` | `WH-RM` | 50 | 80 | 4 | Có | Không |

## 4. Định mức (BOM)

Bốn BOM, đều bản `A`, phiên bản 1, `ACTIVE`, cho 1 đơn vị sản phẩm; tỷ lệ hao hụt 0%.

| BOM | Dòng | Thành phần | Định mức | Đơn vị |
|---|---:|---|---:|---|
| `FG-DINING-TABLE-A` | 1 | `SFG-TABLE-TOP` | 1 | PCS |
| | 2 | `RM-TABLE-LEG` | 4 | PCS |
| | 3 | `RM-HEX-SCREW` | 8 | PCS |
| | 4 | `RM-CARTON-BOX` | 1 | PCS |
| `FG-DINING-CHAIR-A` | 1 | `SFG-CHAIR-FRAME` | 1 | PCS |
| | 2 | `RM-CHAIR-SEAT` | 1 | PCS |
| | 3 | `RM-PU-PAINT` | 0,1 | LTR |
| | 4 | `RM-CARTON-BOX` | 1 | PCS |
| `SFG-TABLE-TOP-A` | 1 | `RM-WOOD-PANEL` | 1 | SHEET |
| | 2 | `RM-PU-PAINT` | 0,3 | LTR |
| `SFG-CHAIR-FRAME-A` | 1 | `RM-WOOD-BAR` | 6 | PCS |
| | 2 | `RM-HEX-SCREW` | 8 | PCS |
| | 3 | `RM-WOOD-GLUE` | 0,05 | KG |

## 5. Xưởng và quy trình

**Ca:** `SHIFT-DAY`, 08:00–17:00, nghỉ trưa 12:00–13:00. **Lịch:** `CAL-MON-SAT`, thứ Hai đến thứ Bảy, hiệu lực từ 28/09/2026, không có ngày ngoại lệ. Cả hai thuộc Binh Duong.

| Tổ sản xuất | Tên | Loại năng lực | Số đơn vị | Đơn giá nhân công / giờ | Đơn giá chung / giờ |
|---|---|---|---:|---:|---:|
| `WC-CUTTING` | Wood Cutting Team | MACHINE | 2 | 60.000 | 25.000 |
| `WC-PAINTING` | Sanding and Painting Line | LINE | 1 | 65.000 | 30.000 |
| `WC-ASSEMBLY` | Assembly Team | LABOR_TEAM | 3 | 60.000 | 20.000 |
| `WC-PACKING` | Packing Team | LABOR_TEAM | 2 | 45.000 | 15.000 |

Bốn quy trình, đều bản `A`, phiên bản 1, `ACTIVE`:

| Quy trình | Sản phẩm | Thứ tự | Công đoạn | Tổ | Chuẩn bị (phút) | Phút / sản phẩm |
|---|---|---:|---|---|---:|---:|
| `RT-TABLE-TOP` | `SFG-TABLE-TOP` | 10 | Cut panel | `WC-CUTTING` | 15 | 10 |
| | | 20 | Sand and paint | `WC-PAINTING` | 20 | 25 |
| `RT-CHAIR-FRAME` | `SFG-CHAIR-FRAME` | 10 | Cut wood bars | `WC-CUTTING` | 10 | 8 |
| | | 20 | Assemble frame | `WC-ASSEMBLY` | 10 | 15 |
| `RT-DINING-TABLE` | `FG-DINING-TABLE` | 10 | Attach table legs | `WC-ASSEMBLY` | 10 | 20 |
| | | 20 | Pack | `WC-PACKING` | 5 | 5 |
| `RT-DINING-CHAIR` | `FG-DINING-CHAIR` | 10 | Attach seat | `WC-ASSEMBLY` | 10 | 10 |
| | | 20 | Finish painting | `WC-PAINTING` | 15 | 12 |
| | | 30 | Pack | `WC-PACKING` | 5 | 4 |

## 6. Đối tác

| Nhà cung cấp | Tên | Email | Điện thoại | Địa chỉ | Mã số thuế |
|---|---|---|---|---|---|
| `SUP-BINHDUONG-WOOD` | Binh Duong Wood Co., Ltd. | sales@binhduongwood.example | 0274 3800 101 | Song Than Industrial Park, Di An, Binh Duong | 3700000001 |
| `SUP-SAIGON-FITTINGS` | Saigon Furniture Fittings JSC | sales@saigonfittings.example | 028 3822 0202 | 55 Truong Chinh, Tan Binh, Ho Chi Minh City | 0300000002 |

**Vật tư theo nhà cung cấp** (đều là nhà cung cấp ưu tiên, `ACTIVE`):

- `SUP-BINHDUONG-WOOD`: `RM-WOOD-PANEL`, `RM-WOOD-BAR`, `RM-TABLE-LEG`, `RM-CHAIR-SEAT`
- `SUP-SAIGON-FITTINGS`: `RM-HEX-SCREW`, `RM-WOOD-GLUE`, `RM-PU-PAINT`, `RM-CARTON-BOX`

| Khách hàng | Tên | Liên hệ | Điện thoại | Địa chỉ |
|---|---|---|---|---|
| `CUS-AN-PHAT` | An Phat Furniture Store | Ms. Lan | 0909 111 222 | 12 Le Loi, District 1, Ho Chi Minh City |
| `CUS-BLUE-SEA` | Blue Sea Hotel | Mr. Minh | 0236 3888 999 | 88 Vo Nguyen Giap, Da Nang |

## 7. Tồn kho

### 7.1 Tồn hiện tại

Không có số lượng đang giữ chỗ hay đang chờ QC. Các kho `WH-QC`, `WH-SCRAP` và `WH-DN-FG` trống.

| Vật tư | Kho | Lô | Tồn | Đơn vị | Cảnh báo |
|---|---|---|---:|---|---|
| `FG-DINING-CHAIR` | `WH-FG` | `CHAIR-L001` | 10 | PCS | |
| `FG-DINING-TABLE` | `WH-FG` | — | 0 | PCS | Hết hàng |
| `SFG-TABLE-TOP` | `WH-WIP` | — | 15 | PCS | |
| `SFG-CHAIR-FRAME` | `WH-WIP` | — | 30 | PCS | |
| `RM-WOOD-PANEL` | `WH-RM` | — | 30 | SHEET | |
| `RM-WOOD-BAR` | `WH-RM` | — | 600 | PCS | |
| `RM-TABLE-LEG` | `WH-RM` | — | 80 | PCS | |
| `RM-CHAIR-SEAT` | `WH-RM` | — | 90 | PCS | |
| `RM-HEX-SCREW` | `WH-RM` | — | 2.960 | PCS | |
| `RM-WOOD-GLUE` | `WH-RM` | — | 15 | KG | |
| `RM-PU-PAINT` | `WH-RM` | — | 17 | LTR | Dưới điểm đặt hàng (20) |
| `RM-CARTON-BOX` | `WH-RM` | — | 45 | PCS | Dưới tồn an toàn (50) |

### 7.2 Lô

| Lô | Vật tư | Trạng thái | Nhận lúc | Nguồn | Hạn dùng |
|---|---|---|---|---|---|
| `CHAIR-L001` | `FG-DINING-CHAIR` | `AVAILABLE` | 27/11/2026 10:33 | `WO-0001` | Không có |

### 7.3 Lịch sử nhập xuất kho (22 phiếu)

| # | Loại | Vật tư | Kho | Số lượng | Tồn trước → sau | Lý do | Chứng từ |
|---:|---|---|---|---:|---:|---|---|
| 1 | RECEIVE | `SFG-TABLE-TOP` | `WH-WIP` | +20 | 0 → 20 | Opening stock | Tồn đầu kỳ |
| 2 | RECEIVE | `SFG-CHAIR-FRAME` | `WH-WIP` | +40 | 0 → 40 | Opening stock | Tồn đầu kỳ |
| 3 | RECEIVE | `RM-WOOD-PANEL` | `WH-RM` | +30 | 0 → 30 | Opening stock | Tồn đầu kỳ |
| 4 | RECEIVE | `RM-WOOD-BAR` | `WH-RM` | +600 | 0 → 600 | Opening stock | Tồn đầu kỳ |
| 5 | RECEIVE | `RM-TABLE-LEG` | `WH-RM` | +100 | 0 → 100 | Opening stock | Tồn đầu kỳ |
| 6 | RECEIVE | `RM-CHAIR-SEAT` | `WH-RM` | +100 | 0 → 100 | Opening stock | Tồn đầu kỳ |
| 7 | RECEIVE | `RM-HEX-SCREW` | `WH-RM` | +2.000 | 0 → 2.000 | Opening stock | Tồn đầu kỳ |
| 8 | RECEIVE | `RM-WOOD-GLUE` | `WH-RM` | +10 | 0 → 10 | Opening stock | Tồn đầu kỳ |
| 9 | RECEIVE | `RM-PU-PAINT` | `WH-RM` | +18 | 0 → 18 | Opening stock | Tồn đầu kỳ |
| 10 | RECEIVE | `RM-CARTON-BOX` | `WH-RM` | +60 | 0 → 60 | Opening stock | Tồn đầu kỳ |
| 11 | RECEIVE | `RM-HEX-SCREW` | `WH-RM` | +1.000 | 2.000 → 3.000 | Goods received against PO-0001 | `GRN-0001` |
| 12 | RECEIVE | `RM-WOOD-GLUE` | `WH-RM` | +5 | 10 → 15 | Goods received against PO-0001 | `GRN-0001` |
| 13 | ISSUE | `RM-CARTON-BOX` | `WH-RM` | −10 | 60 → 50 | Material issue per BOM | `WO-0001` |
| 14 | ISSUE | `RM-PU-PAINT` | `WH-RM` | −1 | 18 → 17 | Material issue per BOM | `WO-0001` |
| 15 | ISSUE | `RM-CHAIR-SEAT` | `WH-RM` | −10 | 100 → 90 | Material issue per BOM | `WO-0001` |
| 16 | ISSUE | `SFG-CHAIR-FRAME` | `WH-WIP` | −10 | 40 → 30 | Material issue per BOM | `WO-0001` |
| 17 | RECEIVE | `FG-DINING-CHAIR` (`CHAIR-L001`) | `WH-FG` | +10 | 0 → 10 | Finished goods receipt | `WO-0001` |
| 18 | LOT_STATUS_CHANGE | `FG-DINING-CHAIR` (`CHAIR-L001`) | `WH-FG` | 10 | 10 → 10 | Visual inspection passed | `WO-0001` |
| 19 | ISSUE | `RM-CARTON-BOX` | `WH-RM` | −5 | 50 → 45 | Material issue per BOM | `WO-0002` |
| 20 | ISSUE | `RM-HEX-SCREW` | `WH-RM` | −40 | 3.000 → 2.960 | Material issue per BOM | `WO-0002` |
| 21 | ISSUE | `RM-TABLE-LEG` | `WH-RM` | −20 | 100 → 80 | Material issue per BOM | `WO-0002` |
| 22 | ISSUE | `SFG-TABLE-TOP` | `WH-WIP` | −5 | 20 → 15 | Material issue per BOM | `WO-0002` |

## 8. Mua hàng

| Đơn mua | Nhà cung cấp | Kho nhận | Trạng thái | Ngày đặt | Ngày dự kiến | Tổng tiền* |
|---|---|---|---|---|---|---:|
| `PO-0001` | `SUP-SAIGON-FITTINGS` | `WH-RM` | `FULLY_RECEIVED` | 27/11/2026 | 04/12/2026 | 1.400.000 |
| `PO-0002` | `SUP-BINHDUONG-WOOD` | `WH-RM` | `CONFIRMED` | 27/11/2026 | 04/12/2026 | 19.500.000 |

\* Tính từ số lượng × đơn giá.

| Đơn mua | Vật tư | Đặt | Đã nhận | Đơn giá | Thành tiền* |
|---|---|---:|---:|---:|---:|
| `PO-0001` | `RM-HEX-SCREW` | 1.000 | 1.000 | 1.000 | 1.000.000 |
| `PO-0001` | `RM-WOOD-GLUE` | 5 | 5 | 80.000 | 400.000 |
| `PO-0002` | `RM-WOOD-PANEL` | 20 | 0 | 450.000 | 9.000.000 |
| `PO-0002` | `RM-WOOD-BAR` | 300 | 0 | 35.000 | 10.500.000 |

**Phiếu nhận hàng `GRN-0001`:** nhận cho `PO-0001` vào `WH-RM`, ngày 27/11/2026, trạng thái `POSTED`. QC hàng mua đã xong:

| Vật tư | Nhận | QC đạt | QC loại | Lý do |
|---|---:|---:|---:|---|
| `RM-HEX-SCREW` | 1.000 | 1.000 | 0 | Incoming inspection passed |
| `RM-WOOD-GLUE` | 5 | 5 | 0 | Incoming inspection passed |

## 9. Bán hàng

| Đơn bán | Khách hàng | Nhà máy | Trạng thái | Ngày đặt | Ghi chú |
|---|---|---|---|---|---|
| `SO-0001` | `CUS-AN-PHAT` | `PLANT-BINHDUONG` | `CONFIRMED` | 27/11/2026 | Sample sales order |
| `SO-0002` | `CUS-BLUE-SEA` | `PLANT-BINHDUONG` | `DRAFT` | 27/11/2026 | Sample sales order |
| `SO-XPLANT-DN` | `CUS-BLUE-SEA` | `PLANT-DONGNAI` | `DRAFT` | 30/11/2026 | QA cross-plant check (TC-24) |
| `SO-XPLANT-BD` | `CUS-BLUE-SEA` | `PLANT-BINHDUONG` | `DRAFT` | 30/11/2026 | QA cross-plant check (TC-24) |

| Đơn bán | Dòng | Sản phẩm | Đặt | Đã đáp ứng | Đơn giá | Thành tiền* | Ngày giao |
|---|---:|---|---:|---:|---:|---:|---|
| `SO-0001` | 1 | `FG-DINING-TABLE` | 5 | 0 | 3.500.000 | 17.500.000 | 18/12/2026 |
| `SO-0001` | 2 | `FG-DINING-CHAIR` | 20 | 0 | 900.000 | 18.000.000 | 18/12/2026 |
| `SO-0002` | 1 | `FG-DINING-CHAIR` | 30 | 0 | Chưa nhập | — | 27/12/2026 |
| `SO-XPLANT-DN` | 1 | `FG-DINING-CHAIR` | 2 | 0 | Chưa nhập | — | 21/12/2026 |
| `SO-XPLANT-BD` | 1 | `FG-DINING-CHAIR` | 2 | 0 | Chưa nhập | — | 21/12/2026 |

\* Tính từ số lượng × đơn giá. Tổng `SO-0001`: **35.500.000**. Giá được nhập một lần (lần sửa giá số 1).

**Nhu cầu cho MRP** (sinh từ hai dòng `SO-0001`, trạng thái `OPEN`, độ ưu tiên 100): 5 × `FG-DINING-TABLE` và 20 × `FG-DINING-CHAIR`, hạn 18/12/2026. Chưa chạy MRP lần nào.

## 10. Sản xuất

| Lệnh | Sản phẩm | Kế hoạch | Làm đạt | Phế / làm lại | Đã nhập kho | Trạng thái | Kế hoạch từ – đến |
|---|---|---:|---:|---:|---:|---|---|
| `WO-0001` | `FG-DINING-CHAIR` | 10 | 10 | 0 / 0 | 10 | `CLOSED` | 30/11/2026 08:00 – 05/12/2026 08:00 |
| `WO-0002` | `FG-DINING-TABLE` | 5 | 2 | 0 / 0 | 0 | `IN_PROGRESS` | 30/11/2026 08:00 – 05/12/2026 08:00 |

Cả hai xuất ra `WH-FG`. `WO-0001` dùng `FG-DINING-CHAIR-A` và `RT-DINING-CHAIR`; `WO-0002` dùng `FG-DINING-TABLE-A` và `RT-DINING-TABLE`. Không lệnh nào gắn với đơn bán.

### 10.1 Vật tư của lệnh

Giữ chỗ và cấp đủ 100% theo định mức, không có vượt định mức. Mọi phiếu giữ chỗ đã `CONSUMED`.

| Phiếu cấp | Lệnh | Vật tư | Kho | Cần | Đã cấp |
|---|---|---|---|---:|---:|
| `MI-8E186BC3` | `WO-0001` | `SFG-CHAIR-FRAME` | `WH-WIP` | 10 | 10 |
| | | `RM-CHAIR-SEAT` | `WH-RM` | 10 | 10 |
| | | `RM-PU-PAINT` | `WH-RM` | 1 | 1 |
| | | `RM-CARTON-BOX` | `WH-RM` | 10 | 10 |
| `MI-5CC1DCDF` | `WO-0002` | `SFG-TABLE-TOP` | `WH-WIP` | 5 | 5 |
| | | `RM-TABLE-LEG` | `WH-RM` | 20 | 20 |
| | | `RM-HEX-SCREW` | `WH-RM` | 40 | 40 |
| | | `RM-CARTON-BOX` | `WH-RM` | 5 | 5 |

Hai phiếu đều `POSTED`.

### 10.2 Công đoạn của lệnh

| Lệnh | Thứ tự | Công đoạn | Tổ | Lịch dự kiến (30/11/2026) | Trạng thái |
|---|---:|---|---|---|---|
| `WO-0001` | 10 | Attach seat | `WC-ASSEMBLY` | 08:00 – 08:36 | Xong |
| | 20 | Finish painting | `WC-PAINTING` | 08:36 – 10:51 | Xong |
| | 30 | Pack | `WC-PACKING` | 10:51 – 11:14 | Xong |
| `WO-0002` | 10 | Attach table legs | `WC-ASSEMBLY` | 08:00 – 08:36 | Xong |
| | 20 | Pack | `WC-PACKING` | 08:36 – 08:51 | Đang làm (2/5) |

### 10.3 Báo sản lượng

Mỗi phiếu ghi 300 phút, từ 04:33 đến 09:33 ngày 27/11/2026, phế 0, làm lại 0.

| Phiếu | Lệnh | Công đoạn | Đạt |
|---|---|---|---:|
| `PE-317DCD5F` | `WO-0001` | Attach seat | 10 |
| `PE-52E4E5AF` | `WO-0001` | Finish painting | 10 |
| `PE-33584FE7` | `WO-0001` | Pack | 10 |
| `PE-2215496C` | `WO-0002` | Attach table legs | 5 |
| `PE-732A0395` | `WO-0002` | Pack | 2 |

`PE-33584FE7` ghi nhận tiêu hao toàn bộ vật tư của `WO-0001`; `WO-0002` chưa ghi nhận tiêu hao.

### 10.4 Nhập thành phẩm và QC

| Phiếu | Lệnh | Sản phẩm | Lô | Số lượng | Trạng thái | QC đạt / loại | Lý do QC |
|---|---|---|---|---:|---|---|---|
| `PR-0AC67AEC` | `WO-0001` | `FG-DINING-CHAIR` | `CHAIR-L001` | 10 | `APPROVED` | 10 / 0 | Visual inspection passed |

### 10.5 Giao dịch WIP

| Lệnh | Giao dịch | Công đoạn | Số lượng | Chứng từ |
|---|---|---|---:|---|
| `WO-0001` | START | — | — | `WO-0001` |
| | MATERIAL_ISSUED | — | 31 | `MI-8E186BC3` |
| | OUTPUT_COMPLETED | Attach seat | 10 | `PE-317DCD5F` |
| | OUTPUT_COMPLETED | Finish painting | 10 | `PE-52E4E5AF` |
| | OUTPUT_COMPLETED | Pack | 10 | `PE-33584FE7` |
| | OUTPUT_RECEIPTED | — | 10 | `PR-0AC67AEC` |
| `WO-0002` | START | — | — | `WO-0002` |
| | MATERIAL_ISSUED | — | 70 | `MI-5CC1DCDF` |
| | OUTPUT_COMPLETED | Attach table legs | 5 | `PE-2215496C` |
| | OUTPUT_COMPLETED | Pack | 2 | `PE-732A0395` |

## 11. Giá thành

### 11.1 Giá thành chuẩn của vật tư

Nguyên vật liệu chỉ có chi phí vật tư. Bán thành phẩm và thành phẩm chỉ lưu nhân công và chi phí chung của **chính cấp đó**; cột cuối cộng dồn theo BOM.

| Vật tư | Vật tư (lưu) | Nhân công | Chi phí chung | Giá chuẩn cộng dồn* |
|---|---:|---:|---:|---:|
| `RM-WOOD-PANEL` | 450.000 | 0 | 0 | 450.000 |
| `RM-WOOD-BAR` | 35.000 | 0 | 0 | 35.000 |
| `RM-TABLE-LEG` | 120.000 | 0 | 0 | 120.000 |
| `RM-CHAIR-SEAT` | 150.000 | 0 | 0 | 150.000 |
| `RM-HEX-SCREW` | 1.000 | 0 | 0 | 1.000 |
| `RM-WOOD-GLUE` | 80.000 | 0 | 0 | 80.000 |
| `RM-PU-PAINT` | 150.000 | 0 | 0 | 150.000 |
| `RM-CARTON-BOX` | 40.000 | 0 | 0 | 40.000 |
| `SFG-TABLE-TOP` | 0 | 60.000 | 30.000 | 585.000 |
| `SFG-CHAIR-FRAME` | 0 | 50.000 | 25.000 | 297.000 |
| `FG-DINING-TABLE` | 0 | 80.000 | 40.000 | 1.233.000 |
| `FG-DINING-CHAIR` | 0 | 40.000 | 20.000 | 562.000 |

\* Tính từ BOM, không lưu trong cơ sở dữ liệu.

### 11.2 Giá thành kế hoạch, chụp lúc release

| Lệnh | Vật tư | Nhân công | Chi phí chung | Tổng |
|---|---:|---:|---:|---:|
| `WO-0001` | 5.020.000 | 199.791,67 | 85.347,22 | 5.305.138,89 |
| `WO-0002` | 5.565.000 | 47.916,67 | 15.972,22 | 5.628.888,89 |

### 11.3 Giá thành thực tế của `WO-0001`

Lượt tính `CST-2E239412`, trạng thái `FINALIZED`, chốt lúc đóng lệnh (27/11/2026 10:33).

| | Kế hoạch | Thực tế | Chênh lệch |
|---|---:|---:|---:|
| Vật tư | 5.020.000 | 5.020.000 | 0 |
| Nhân công | 199.791,67 | 850.000 | +650.208,33 |
| Chi phí chung | 85.347,22 | 325.000 | +239.652,78 |
| **Tổng** | **5.305.138,89** | **6.195.000** | **+889.861,11 (+16,77%)** |

Giá thành một ghế: **619.500**. Cả 6.195.000 được ghi vào giá trị tồn của lô `CHAIR-L001`. Chênh lệch là do mỗi công đoạn báo 300 phút, tổng 900 phút so với 194,17 phút kế hoạch.

`WO-0002` chưa tính giá thành.

## 12. Nhật ký hệ thống

Nhật ký audit có **350** bản ghi (557 đối tượng, 858 thay đổi), từ 27/11/2026 10:32 đến 07/12/2026 13:58. Phần lớn là các thao tác tạo dữ liệu lúc seed và đăng nhập thử.

## 13. Phần chưa có dữ liệu

Các bảng sau trống, người trình diễn tự tạo trên giao diện:

- **Kế hoạch:** lượt chạy MRP, đề xuất cung ứng, phân bổ lệnh cho đơn bán
- **Mua hàng:** yêu cầu mua hàng (PR)
- **Bán hàng:** phiếu giao, hoá đơn, phiếu thu
- **Kho:** chuyển kho, trả vật tư, số serial
- **Khác:** nhập Excel, ngày ngoại lệ của lịch làm việc

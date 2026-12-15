# Roles & Permissions – Manufacturing ERP

> Tài liệu tham chiếu nhanh về vai trò và quyền hạn trong hệ thống.  
> Cập nhật lần cuối: 2026-11-12 · Stack: Java 17 · Spring Boot 3 · Dynamic RBAC

---

## Tổng quan

Hệ thống có **3 vai trò người dùng** + **1 actor tự động**:

| Vai trò    | Mô tả                                                          |
|------------|----------------------------------------------------------------|
| `ADMIN`    | Quản trị hệ thống, cấu hình tổ chức và kiểm soát truy cập     |
| `MANAGER`  | Quản lý toàn bộ luồng nghiệp vụ, lập kế hoạch và phê duyệt   |
| `OPERATOR` | Thực thi trực tiếp: nhập/xuất kho, sản xuất, mua hàng         |
| `SYSTEM`   | Tự động hóa nội bộ (MRP, cảnh báo, tính variance, audit log)  |

> **Mô hình phân quyền:** Dynamic RBAC — quyền gắn với **scope** (Company / Plant / Warehouse),  
> không hardcode role vào business logic.
>
> 🔴 **[`C2-3`, 2026-08-04] Có HAI cơ chế kiểm quyền khác nhau, dễ nhầm khi test:**
> `@permissionGuard.hasResourceAccess(auth, code, 'COMPANY'|'PLANT'|'WAREHOUSE', id)` đi theo cây
> Company→Plant→Warehouse — role có permission qua **bất kỳ** scope nào phủ resource đó là qua.
> `@permissionGuard.hasPermission(auth, code)` (dùng cho quyền **không có resource cụ thể**: toàn bộ
> `PERM_ORG_READ`/`PERM_ORG_MANAGE`/`PERM_ACCESS_MANAGE`/`PERM_UOM_*`) **chỉ** đọc assignment có
> **`AccessScope.scopeType = GLOBAL`** — role có permission mà scope là `PLANT`/`COMPANY` vẫn bị 403.
> Trong dữ liệu hiện tại **chỉ `admin`** có scope `GLOBAL_ALL`. ⇒ Test tay các quyền nhóm thứ hai
> **phải dùng `admin`**, không dùng account seed `manager.a`/`operator.a` (`dev-seed.sql`, scope
> `PLANT`) — 403 ở đó không có nghĩa là seed permission sai. Chi tiết: `module/uom/CLAUDE.md`.

---

## 🔴 [`C2-5`, 2026-08-04] `V41` — seed đã được sửa cho khớp tài liệu này

**Vấn đề:** từ `V7` tới `V15`, các seed sớm cấp permission cho **riêng `ADMIN`**
(`WHERE r.code = 'ADMIN'`); từ `V17` trở đi mới cấp đủ `IN ('ADMIN','MANAGER','OPERATOR')`. Kết quả:
**12 permission lõi** chỉ `ADMIN` có, trong khi tài liệu này mô tả MANAGER/OPERATOR sử dụng chúng.

**Hệ quả đo được:** login một account `MANAGER` scope PLANT-A rồi gọi
`GET /api/v1/plants/{A}/work-orders` trả **403 `PERMISSION_DENIED` ngay trên plant của chính nó**
⇒ mọi account không phải `admin` đều không mở được các màn hình lõi.

**`V41` cấp thêm** (quyết định của user: **tài liệu này là nguồn, code là chỗ trôi**):

| Role | Permission được cấp thêm ở `V41` |
|---|---|
| `MANAGER` | `PERM_WORK_ORDER_READ` · `PERM_WORK_ORDER_MANAGE` · `PERM_WORK_ORDER_EXECUTE` · `PERM_BOM_READ` · `PERM_BOM_MANAGE` · `PERM_INVENTORY_READ` · `PERM_INVENTORY_MOVE` · `PERM_INVENTORY_MANAGE` · `PERM_ORG_READ` · `PERM_PLANNING_READ` |
| `OPERATOR` | `PERM_WORK_ORDER_READ` · `PERM_WORK_ORDER_EXECUTE` · `PERM_BOM_READ` · `PERM_INVENTORY_READ` · `PERM_INVENTORY_MOVE` · `PERM_ORG_READ` |

**Tập admin-only sau `V41` là ĐÚNG HAI:** `PERM_ORG_MANAGE` và `PERM_ACCESS_MANAGE` — hai quyền "cấu
hình hệ thống" mà mục MANAGER dưới đây loại trừ tường minh (*"MANAGER xem master data nhưng không cấu
hình hệ thống"*). Thêm vào tập này là **quyết định bảo mật**, không phải thủ tục: nó phải sửa đồng thời
ở `FlywayMigrationIT.migrate_v41_leavesNoCorePermissionGrantedToAdminAlone` và ở tài liệu này.

**Ba test canh, ở `FlywayMigrationIT`** (DB thật — `PermissionCatalogTest` **không** thay được: nó chỉ
chứng minh permission **có dòng trong bảng `permissions`**, còn "được cấp cho role nào" nằm ở
`role_permissions`):
- `migrate_v41_leavesNoCorePermissionGrantedToAdminAlone` — không permission nào chỉ superuser dùng được.
- `migrate_v41_grantsManagerTheCorePermissionsTheRolesDocPromises` — checklist dương cho MANAGER.
- `migrate_v41_keepsOperatorOutOfApprovalAndConfigurationPermissions` — separation of duties (cấm).

> ⚠️ **Hai chỗ tài liệu này tự mâu thuẫn, chưa sửa** (ghi ra để người đọc sau không tưởng là lỗi mới):
> 1. **Tên quyền cũ.** Các mục dưới đây còn dùng tên thiết kế ban đầu (`WO_WRITE`, `WO_RELEASE`,
>    `ITEM_READ`, `STOCK_RECEIVE`, `MATERIAL_ISSUE_POST`…) trong khi code dùng `PERM_WORK_ORDER_MANAGE`,
>    `PERM_INVENTORY_MOVE`… Ánh xạ nằm ở `V41` và ở bảng trên; **`PERM_*` trong code là tên thật**.
> 2. **Bảng RACI rộng hơn các mục chi tiết.** RACI cho OPERATOR là `R` ở "Quản lý Item Master" và
>    "Tạo & Release Work Order", nhưng mục OPERATOR **không** liệt kê quyền quản lý item hay tạo WO.
>    `V41` đi theo **các mục chi tiết** (hẹp hơn) + separation of duties, **không** theo RACI: tạo và
>    release work order giữ ở MANAGER. Muốn nới thêm thì đó là quyết định riêng.

---

## FE-4 5C — Item Master permission contract (`V57`)

Item Master không còn dùng chung `PERM_INVENTORY_READ/MANAGE` với tồn kho. Wire contract chính thức:

| Permission | ADMIN | MANAGER | OPERATOR | Phạm vi |
|---|:---:|:---:|:---:|---|
| `PERM_ITEM_READ` | ✅ | ✅ | ✅ | Company hoặc một Plant thuộc Company chứa Item |
| `PERM_ITEM_MANAGE` | ✅ | ✅ | ❌ | Company hoặc một Plant thuộc Company chứa Item |

Item là master data dùng chung cho các Plant trong cùng Company. Vì vậy assignment ở `PLANT-A` được
đọc Item của Company chứa `PLANT-A`, nhưng không mở Item của Company khác. `PERM_INVENTORY_*` tiếp tục
chỉ dùng cho stock balance, lot, movement và item-warehouse setting. `V57` sao chép grant từ hai quyền
Inventory cũ sang hai quyền Item mới để giữ nguyên custom role đã cấu hình trước migration.

---

## 🛡️ ADMIN

**Trách nhiệm:** Cấu hình hệ thống, quản lý tổ chức và kiểm soát truy cập.  
ADMIN **không** can thiệp vào luồng sản xuất hay mua hàng.

### Master Data
| Quyền | Mô tả |
|-------|-------|
| `PERM_ITEM_MANAGE` | Tạo / sửa / activate / vô hiệu Item (vật tư, bán thành phẩm, thành phẩm) |
| `LOT_WRITE` | Quản lý Lot/Batch: trạng thái AVAILABLE · HOLD · REJECTED · EXPIRED |
| `BOM_WRITE` | Tạo / sửa BOM Header & BOM Lines |
| `SUPPLIER_WRITE` | Tạo / sửa Supplier Master và Item Supplier |
| `PERM_CUSTOMER_MANAGE` | Tạo / sửa / activate / deactivate Customer Master (`G2-1`, `V70`). Company-scoped. Grant **sao chép từ `PERM_SUPPLIER_MANAGE`** lúc migrate ⇒ ADMIN + MANAGER, OPERATOR không có |
| `PERM_UOM_MANAGE` | Tạo / sửa / activate / deactivate đơn vị tính (`C2-3`, `V43`). **Global** — không gắn company/plant |

### Organization
| Quyền | Mô tả |
|-------|-------|
| `COMPANY_WRITE` | Tạo / sửa Company |
| `PLANT_WRITE` | Tạo / sửa Plant thuộc Company |
| `WAREHOUSE_WRITE` | Tạo / sửa Warehouse thuộc Plant |

### Security & Access Control
| Quyền | Mô tả |
|-------|-------|
| `AUTH_LOGIN` | Đăng nhập / Đăng xuất / Refresh token |
| `USER_WRITE` | Tạo / sửa / vô hiệu hoá tài khoản người dùng, gán / gỡ role cũ (`/api/users/v1/**`). **[2026-11-12]** Canh bằng `PERM_ACCESS_MANAGE` (trước là `hasRole('ADMIN')`); `GET /api/users/v1/{id}` cho chính chủ đọc tài khoản mình. Mở khoá tài khoản (`/api/admin/users/v1/{id}/unlock`) vẫn là role `ADMIN` |
| `ROLE_WRITE` | Tạo / sửa vai trò và gán permission cho role. **[`C2-4`]** Nay có đủ CRUD + lifecycle: `GET`/`PATCH /access/roles/{id}`, `POST .../activate`, `POST .../deactivate` — role `is_system` (ADMIN/MANAGER/OPERATOR) không deactivate được, kể cả bởi `admin` |
| `SCOPE_WRITE` | Định nghĩa Access Scope (Company / Plant / Warehouse). **[`C2-4`]** Cùng bộ CRUD + lifecycle: `GET`/`PATCH /access/scopes/{id}`, `POST .../activate`, `POST .../deactivate` |
| `USER_ROLE_ASSIGN` | Gán / thu hồi vai trò cho người dùng. **[`C2-4`]** `GET /access/assignments?userId=&roleId=&scopeId=` để tra cứu, cùng quyền `PERM_ACCESS_MANAGE` — không thêm permission mới |
| `AUDIT_LOG_VIEW` | Xem toàn bộ lịch sử audit log |

---

## 📋 MANAGER

**Trách nhiệm:** Quản lý và phê duyệt toàn bộ luồng nghiệp vụ — từ lập kế hoạch đến sản xuất và mua hàng.  
MANAGER **xem** master data nhưng **không cấu hình** hệ thống.

### Authentication
| Quyền | Mô tả |
|-------|-------|
| `AUTH_LOGIN` | Đăng nhập / Đăng xuất / Refresh token |

### Master Data (View & Manage)
| Quyền | Mô tả |
|-------|-------|
| `PERM_ITEM_READ` | Xem danh mục Item của Company |
| `PERM_ITEM_MANAGE` | Tạo / sửa / activate / vô hiệu Item; không cấp cho OPERATOR |
| `BOM_READ` | Xem BOM và cây BOM. **FX-1211:** gán ở Company **hoặc một Plant của Company** đều đọc được; `BOM_MANAGE` vẫn chỉ Company |
| `SUPPLIER_READ` | Xem danh sách nhà cung cấp. **FX-1207:** gán ở Company **hoặc một Plant của Company** đều đọc được (như `PERM_ITEM_READ`, `PERM_CUSTOMER_READ`); `SUPPLIER_MANAGE` vẫn chỉ Company |
| `PERM_CUSTOMER_READ` | Xem danh mục khách hàng của Company (`G2-1`, `V70`, sao chép grant từ `PERM_SUPPLIER_READ`). **FX-1130:** gán ở Company **hoặc một Plant của Company** đều đọc được (như `PERM_ITEM_READ`) |
| `PERM_CUSTOMER_MANAGE` | Tạo / sửa / activate / deactivate khách hàng (`G2-1`, `V70`, sao chép grant từ `PERM_SUPPLIER_MANAGE`) |
| `ORG_READ` | Xem cấu trúc tổ chức (Company / Plant / Warehouse) |
| `PERM_UOM_READ` | Xem danh mục đơn vị tính |
| `PERM_UOM_MANAGE` | Tạo / sửa / activate / deactivate đơn vị tính (`C2-3`, `V43`) |

### Sales
| Quyền | Mô tả |
|-------|-------|
| `PERM_SALES_ORDER_READ` | Xem Sales Order và các dòng đơn hàng (`F3`, `V29`) |
| `PERM_SALES_ORDER_MANAGE` | Tạo / Confirm / Cancel Sales Order. **Confirm sinh independent demand cho MRP**, Cancel huỷ luôn demand còn `OPEN` (`F3`, `V29`). **[`C2-4`]** Cũng gác `PATCH /sales-orders/{id}` — sửa full-replace, chỉ áp dụng đơn `DRAFT` |

### Routing
| Quyền | Mô tả |
|-------|-------|
| `PERM_ROUTING_READ` | Xem routing và danh sách công đoạn (`F4`, `V31`). **FX-1211:** gán ở Company **hoặc một Plant của Company** đều đọc được; `PERM_ROUTING_MANAGE` vẫn chỉ Company |
| `PERM_ROUTING_MANAGE` | Tạo / Activate / Deactivate routing. **Activate deactivate bản `ACTIVE` cũ của cùng item**; routing `ACTIVE` là điều kiện bắt buộc để convert proposal MAKE thành Work Order (`F4`, `V31`) |

### Work Center
| Quyền | Mô tả |
|-------|-------|
| `PERM_WORK_CENTER_READ` | Xem danh sách work center của plant (`C2-6`, `V45`) |
| `PERM_WORK_CENTER_MANAGE` | Tạo / sửa / activate / deactivate work center. Cùng tầng quyền với `PERM_ROUTING_MANAGE` — work center là master data sản xuất, không phải cấu trúc tổ chức (`C2-6`, `V45`) |

### Shift & Work Calendar
| Quyền | Mô tả |
|-------|-------|
| `PERM_SHIFT_READ` | Xem danh sách shift của plant (`C2-7`, `V47`) |
| `PERM_SHIFT_MANAGE` | Tạo / sửa / activate / deactivate shift. Cùng tầng quyền với `PERM_WORK_CENTER_MANAGE` (`C2-7`, `V47`) |
| `PERM_WORK_CALENDAR_READ` | Xem lịch tuần + exception của plant (`C2-7`, `V47`) |
| `PERM_WORK_CALENDAR_MANAGE` | Tạo / sửa / activate / deactivate work calendar. Permission **riêng** với Shift dù cùng module — hai resource tách biệt trên wire (`C2-7`, `V47`) |

### Capacity (CRP tĩnh)
| Quyền | Mô tả |
|-------|-------|
| `PERM_CAPACITY_READ` | Xem Capacity Board (`GET /plants/{plantId}/capacity-board`) (`C2-8`, `V49`) |
| `PERM_CAPACITY_MANAGE` | Điều chỉnh lịch một operation (`POST /work-orders/{id}/operations/{id}/schedule-adjustments`) (`C2-8`, `V49`) |

### Costing
| Quyền | Mô tả |
|-------|-------|
| `PERM_COSTING_READ` | Xem `ItemStandardCost` + `costVariance`/`usageVarianceCost` trên `GET /work-orders/{id}/variance` (`P3`, `V51`) |
| `PERM_COSTING_MANAGE` | Tạo / sửa `ItemStandardCost` (`PUT /companies/{companyId}/items/{itemId}/standard-cost`) (`P3`, `V51`) |

> 🔴 **Khác mọi permission `C2-*` gần đây: OPERATOR không có cả hai quyền này, kể cả `_READ`.**
> `PERM_WORK_ORDER_VARIANCE_READ` (quyền mà cost figures của `P3` gắn vào qua `GET
> /work-orders/{id}/variance`) đã luôn ADMIN+MANAGER only từ `V17` — dữ liệu chi phí được coi là
> nhạy cảm, khác Work Center/Shift (nơi OPERATOR cần đọc để vận hành hàng ngày).

> Endpoint `GET /sales-orders/planning-demands` **không** dùng quyền sales — nó là màn hình của
> planner nên gác bằng `PERM_MRP_RUN` (spec §2.2 gán `PLANNING_RUN` cho endpoint này).

### Audit Logs
| Quyền | Mô tả |
|-------|-------|
| `PERM_AUDIT_READ` | Xem audit trail (`GET /audit-logs`, `GET /audit-logs/{id}`) (`C2-1`, `V55`) |

> 🔴 **ADMIN-only, không cấp cho MANAGER hay OPERATOR** — cùng nhóm nhạy cảm với `PERM_ORG_MANAGE`/
> `PERM_ACCESS_MANAGE` (audit trail lộ IP/user-agent/lịch sử hành động của **mọi** user), khác nhóm
> `PERM_COSTING_READ` (ADMIN+MANAGER). Gác bằng `hasPermission` (kiểm tra global), không
> `hasResourceAccess` — audit trail không thuộc về một company/plant cụ thể.

### Planning & MRP
| Quyền | Mô tả |
|-------|-------|
| `PLANNING_WRITE` | Tạo kế hoạch sản xuất (Production Plan) |
| `MRP_RUN` | Chạy tính toán MRP (Material Requirement Planning) |
| `REQUIREMENT_LINE_READ` | Xem danh sách nhu cầu vật tư sau MRP |
| `SUPPLY_SUGGESTION_APPROVE` | Duyệt / Từ chối gợi ý cung ứng từ MRP |
| `SUGGESTION_TO_WO` | Chuyển gợi ý MRP → Work Order |
| `SUGGESTION_TO_PR` | Chuyển gợi ý MRP → Purchase Requisition |

> **`F5-B` (2026-07-28) đổi đường dẫn, không đổi permission.** `/api/v1/mrp/runs**` →
> `/api/v1/planning-runs**`; `/api/v1/mrp/suggestions/{id}/**` → `/api/v1/supply-suggestions/{id}/**`
> (kể cả `convert-to-purchase-requisition` của module `purchasing`). Chuỗi `PERM_MRP_RUN` /
> `PERM_MRP_READ` / `PERM_SUPPLY_SUGGESTION_MANAGE` giữ nguyên — **không** có migration permission mới.
>
> **`G7a` (2026-10-18) — chuyển đề xuất BUY sang PO cần THÊM `PERM_PURCHASE_ORDER_MANAGE`** trên nhà máy của lượt
> (`POST /v1/planning-runs/{id}/conversions` với entry BUY). Trước đó chỉ cần `PERM_SUPPLY_SUGGESTION_MANAGE`. Không permission mới:
> `ADMIN`/`MANAGER` vốn có cả hai. Các lệnh PO mới của `G7a` (`/drafts`, `PATCH`, `/confirm`, `/close`, `/cancel` có body) đều dùng
> `PERM_PURCHASE_ORDER_MANAGE` sẵn có.

### Purchasing
| Quyền | Mô tả |
|-------|-------|
| `PR_APPROVE` | Duyệt / Từ chối Purchase Requisition |
| `PO_WRITE` | Tạo / Gửi / Hủy Purchase Order |

### Production Control
| Quyền | Mô tả |
|-------|-------|
| `WO_WRITE` | Tạo / Cập nhật Work Order |
| `WO_RELEASE` | Phát lệnh (RELEASED) / Huỷ Work Order |
| `WO_VARIANCE_READ` | Xem sai lệch kế hoạch vs thực tế (Variance) |
| `PERM_MATERIAL_ISSUE_OVERRIDE` | Cấp vật tư **vượt định mức BOM** kèm lý do bắt buộc (Gate 1b) |
| `PERM_MATERIAL_ISSUE_APPROVE` | **Duyệt / từ chối** đề nghị xuất vượt định mức đang chờ (`DEC-09`, `V66`). Đề nghị chỉ **ghi tồn kho lúc được duyệt**; từ chối bắt buộc kèm lý do |
| `PERM_PRODUCTION_RECEIPT_APPROVE` | Duyệt / Từ chối Production Receipt đang chờ (Gate 1c) |
| `PERM_PRODUCTION_RECEIPT_READ` | **[G9a, `V83`]** Xem phiếu nhập thành phẩm: danh sách theo nhà máy (lọc WO/kho/ngày nhận/tìm kiếm), danh sách theo WO, chi tiết, lịch sử, ứng viên. `_MANAGE`/`_APPROVE` vẫn đọc được như trước (không ai mất quyền đọc). ADMIN + MANAGER — OPERATOR không được cấp ngầm |
| `PERM_PRODUCTION_EXECUTION_MANAGE` | Báo cáo sản lượng xưởng (`F5`, `V33`) – MANAGER cũng có để sửa/bổ sung thay ca |
| `PERM_PRODUCTION_EXECUTION_READ` | Xem lịch sử báo cáo sản lượng (`F5`, `V33`) |
| `PERM_WIP_READ` | **[G8d, `V82`]** Xem dở dang: `GET /v1/plants/{P}/wip`, `GET /v1/work-orders/{W}/wip` — vật tư (cấp / đã dùng / đã hoàn / chưa dùng), công đoạn, làm lại chờ, thành phẩm chờ nhập kho. Chỉ đọc, không mở thao tác nào. ADMIN + MANAGER |
| `PERM_MATERIAL_RETURN_READ` | **[G8d, `V82`]** Xem phiếu hoàn vật tư (danh sách theo nhà máy, chi tiết). `_MANAGE` cũng đọc được. ADMIN + MANAGER |
| `PERM_MATERIAL_RETURN_MANAGE` | **[G8d, `V82`]** Hoàn vật tư chưa dùng về đúng kho/lô nguồn của dòng cấp (`POST /v1/work-orders/{W}/material-returns`) + xem ứng viên hoàn. ADMIN + MANAGER — OPERATOR **không** được cấp ngầm (FE Q34) |

### Giao hàng, hoá đơn, thanh toán *(G10, `V86`)*
| Quyền | Mô tả |
|-------|-------|
| `PERM_DELIVERY_READ` | **[G10a]** Xem phiếu giao hàng, ứng viên dòng đơn và nguồn tồn kho. Đọc được bằng bất kỳ quyền nào trong ba quyền giao hàng; **không** thấy giá bán. ADMIN + MANAGER |
| `PERM_DELIVERY_MANAGE` | **[G10a]** Tạo / sửa / huỷ phiếu giao **nháp của chính mình**. Nháp chỉ giữ hạn mức trên dòng đơn, không giữ tồn. ADMIN + MANAGER |
| `PERM_DELIVERY_POST` | **[G10a]** Ghi sổ phiếu giao (xuất kho) — được ghi sổ cả phiếu mình tạo (FE Q28, không duyệt hai cấp). ADMIN + MANAGER |
| `PERM_SALES_INVOICE_READ` | **[G10a]** Xem hoá đơn bán hàng và số dư; cũng mở **giá bán** trên đơn bán. ADMIN + MANAGER |
| `PERM_SALES_INVOICE_MANAGE` | **[G10a]** Tạo / sửa / huỷ hoá đơn nháp của chính mình; mở giá bán. ADMIN + MANAGER |
| `PERM_SALES_INVOICE_POST` | **[G10a]** Ghi sổ hoá đơn; mở giá bán. ADMIN + MANAGER |
| `PERM_CUSTOMER_PAYMENT_READ` | **[G10a]** Xem thanh toán khách hàng và phân bổ; **không** thấy giá dòng đơn (FE Q30). ADMIN + MANAGER |
| `PERM_CUSTOMER_PAYMENT_MANAGE` | **[G10a]** Tạo / sửa / huỷ thanh toán nháp của chính mình. ADMIN + MANAGER |
| `PERM_CUSTOMER_PAYMENT_POST` | **[G10a]** Ghi sổ thanh toán (không chuyển tiền thật). ADMIN + MANAGER |
| `PERM_SALES_PRICE_MANAGE` | **[G10a]** Xem giá bán trên đơn bán và bổ sung giá còn thiếu cho đơn đã xác nhận (`POST /sales-orders/v1/{id}/commercial-prices`); giá đã biết (kể cả 0) khoá. Giá trên đơn **nháp** đi theo `PATCH /{id}/draft` (quyền `PERM_SALES_ORDER_MANAGE`). ADMIN + MANAGER — OPERATOR không được cấp ngầm |

> 🔴 **Ai thấy giá bán trên `GET /sales-orders/v1/{id}`:** chỉ người có `PERM_SALES_PRICE_MANAGE` hoặc một trong ba quyền hoá
> đơn trên nhà máy của đơn. Người chỉ có `PERM_SALES_ORDER_READ` (thủ kho) đọc được đơn nhưng **không có** field `commercial`
> nào trong JSON — vắng mặt, không phải `null` (D6).

### Giá thành sản xuất và đóng lệnh *(G11, `V90`)*

| Permission | Mô tả |
|---|---|
| `PERM_PRODUCTION_COST_CALCULATE` | **[G11b]** Tính thử giá thành của lệnh (`POST /v1/work-orders/{id}/cost-runs`) và **xem** giá thành. ADMIN + MANAGER |
| `PERM_COST_RATE_MANAGE` | **[G11a]** Đặt đơn giá nhân công/chi phí chung theo giờ của trung tâm sản xuất (`PUT /v1/plants/{P}/production-cost-rates/{W}`); xem bảng đơn giá **tối thiểu** (mã, tên, trạng thái, công suất) mà không cần quyền đọc master trung tâm (FE R28). **Không** mở hồ sơ giá thành lệnh. ADMIN + MANAGER |
| `PERM_WORK_ORDER_CLOSE` | **[G11c]** Chốt giá thành và đóng lệnh (`POST /v1/work-orders/{id}/finalize-cost-and-close`) — **chỉ khi kèm** quyền xem giá thành (không đóng mù, FE Q28). Người đã tính được tự chốt (không duyệt hai người, Q29). ADMIN + MANAGER |

> 🔴 **"Xem giá thành" (cost view) = `PERM_WORK_ORDER_VARIANCE_READ` hoặc `PERM_PRODUCTION_COST_CALCULATE`** trên nhà máy của lệnh
> (D6). Checklist đóng lệnh (`GET …/cost-checklist`) và danh sách `mode=close` còn đọc được bằng `PERM_WORK_ORDER_CLOSE`,
> `PERM_WORK_ORDER_READ`, `PERM_WIP_READ` — khi đó **không có** `sourceVersion` và tiền (vắng mặt, không `null`). Giá vốn một
> phiếu giao (`GET /v1/deliveries/{id}/production-cost`) đòi quyền đọc phiếu giao **và** cost view. `PERM_COSTING_*` (`P3`,
> giá chuẩn theo vật tư) **không** mở gì ở đây — hai hệ giá thành khác nghĩa (D2). Đường `POST …/close` cũ vẫn gác bằng
> `PERM_WORK_ORDER_MANAGE` nhưng trả `409 CLOSE_BLOCKED` cho mọi lệnh có cơ sở chi phí (phát hành sau G11, D5).

### Quality Control
| Quyền | Mô tả |
|-------|-------|
| `PERM_PRODUCTION_QC_READ` | **[G9a, `V83`]** Đọc phiếu nhập thành phẩm **đã duyệt** để kiểm tra chất lượng (danh sách, chi tiết, lịch sử). Phiếu nháp/chờ duyệt bị từ chối (403); danh sách trả trang rỗng cho trạng thái khác `APPROVED`. `PERM_QUALITY_DISPOSITION` đọc được theo cùng giới hạn. ADMIN + MANAGER |
| `PERM_QUALITY_DISPOSITION` | QC disposition: giải phóng lot thành phẩm khỏi `HOLD` sang `AVAILABLE` hoặc `REJECTED` (`F2`, `V27`). Nhánh `AVAILABLE` còn tăng `fulfilledQuantity` của Sales Order line được allocate. Áp dụng cho cả output không lot-tracked: phán quyết nằm trên receipt; `AVAILABLE` giải phóng `quality_hold_quantity`, `REJECTED` giữ hàng on-hand nhưng tiếp tục hold. Không thêm permission mới |

### Reports
| Quyền | Mô tả |
|-------|-------|
| `REPORT_INVENTORY_READ` | Xem dashboard tồn kho, cảnh báo hàng thấp |

---

## ⚙️ OPERATOR

**Trách nhiệm:** Thực thi trực tiếp các thao tác kho, sản xuất và nhận hàng mua.  
OPERATOR **không** phê duyệt, **không** cấu hình hệ thống.

### Authentication
| Quyền | Mô tả |
|-------|-------|
| `AUTH_LOGIN` | Đăng nhập / Đăng xuất / Refresh token |

### Sales
| Quyền | Mô tả |
|-------|-------|
| `PERM_SALES_ORDER_READ` | Xem Sales Order để truy nguồn gốc Work Order (`F3`, `V29`). **Không** có `PERM_SALES_ORDER_MANAGE` — confirm/cancel đơn hàng là cam kết thương mại, thuộc MANAGER |

### Routing
| Quyền | Mô tả |
|-------|-------|
| `PERM_ROUTING_READ` | Xem công đoạn của routing đang chạy trên Work Order (`F4`, `V31`). **Không** có `PERM_ROUTING_MANAGE` — routing là master data ràng buộc thứ được phép sản xuất, thuộc MANAGER |

### Work Center
| Quyền | Mô tả |
|-------|-------|
| `PERM_WORK_CENTER_READ` | Xem work center của operation đang chạy (`C2-6`, `V45`). **Không** có `PERM_WORK_CENTER_MANAGE` — tạo/sửa/deactivate work center là cấu hình master data, thuộc MANAGER |

### Shift & Work Calendar
| Quyền | Mô tả |
|-------|-------|
| `PERM_SHIFT_READ` | Xem shift của work center đang chạy (`C2-7`, `V47`). **Không** có `PERM_SHIFT_MANAGE` |
| `PERM_WORK_CALENDAR_READ` | Xem lịch tuần + exception của plant (`C2-7`, `V47`). **Không** có `PERM_WORK_CALENDAR_MANAGE` |

### Capacity (CRP tĩnh)
| Quyền | Mô tả |
|-------|-------|
| `PERM_CAPACITY_READ` | Xem Capacity Board (`C2-8`, `V49`). **Không** có `PERM_CAPACITY_MANAGE` — điều chỉnh lịch operation thuộc MANAGER (gap doc §3.6: "Manager điều chỉnh") |

### UOM
| Quyền | Mô tả |
|-------|-------|
| `PERM_UOM_READ` | Xem danh mục đơn vị tính để hiển thị trên màn hình (`C2-3`, `V43`). **Không** có `PERM_UOM_MANAGE` — tạo/sửa/deactivate đơn vị tính là cấu hình master data, thuộc MANAGER |

### Inventory
| Quyền | Mô tả |
|-------|-------|
| `PERM_ITEM_READ` | Xem Item Master dùng chung của Company chứa Plant được gán |
| `STOCK_BALANCE_READ` | Xem tồn kho, lịch sử movement |
| `STOCK_RECEIVE` | Nhập kho thủ công (RECEIVE movement) |
| `STOCK_ISSUE` | Xuất kho thủ công (ISSUE movement) |
| `STOCK_ADJUST` | Điều chỉnh tồn kho (ADJUST / reversal movement) |

### Purchasing Execution
| Quyền | Mô tả |
|-------|-------|
| `GR_POST` | Đăng nhận hàng (Goods Receipt) → tự động cập nhật tồn kho. **[G7b]** Cũng là quyền post phiếu nhận nháp (`POST /v1/goods-receipts/{id}/post`); hàng vào **vùng chờ kiểm (HOLD)**, chưa dùng được |
| `PERM_GOODS_RECEIPT_READ` | **[G7b, `V77`]** Xem phiếu nhận: danh sách toàn nhà máy, ứng viên PO, chi tiết (chi tiết cũng mở bằng `PERM_PURCHASE_ORDER_READ` như trước). ADMIN + MANAGER |
| `PERM_GOODS_RECEIPT_MANAGE` | **[G7b, `V77`]** Tạo / sửa / huỷ phiếu nhận **nháp** (không đụng tồn kho). Huỷ phiếu **đã post** (đảo nhập `REVERSAL`) vẫn chỉ `PERM_PURCHASE_ORDER_MANAGE`. ADMIN + MANAGER — OPERATOR chưa được cấp |
| `PERM_PURCHASE_QC_READ` | **[G7c, `V78`]** Xem hàng đợi QC mua (`GET /v1/purchase-qc`, theo PLANT). Lịch sử quyết định của một phiếu cũng mở bằng `PERM_GOODS_RECEIPT_READ` hoặc `PERM_PURCHASE_ORDER_READ`. ADMIN + MANAGER |
| `PERM_PURCHASE_QC_MANAGE` | **[G7c, `V78`]** Ghi quyết định QC mua (chấp nhận / loại một phần lượng chờ kiểm) — tách lô con hoặc gỡ vùng chờ, **không** đổi tồn thực tế. ADMIN + MANAGER — OPERATOR **không** được cấp (FE Q24; tách quyền với người nhận hàng) |

### Manufacturing Execution
| Quyền | Mô tả |
|-------|-------|
| `MATERIAL_RESERVE` | Đặt trước vật tư cho Work Order (reservation) |
| `MATERIAL_ISSUE_POST` | Cấp vật tư (Material Issue) → tự động ISSUE movement |
| `WIP_RECORD` | Ghi nhận WIP, phế liệu, làm lại (scrap / rework) |
| `PRODUCTION_RECEIPT_POST` | Tạo Production Receipt (`DRAFT`) và `submit` sang `PENDING_APPROVAL` – chưa vào tồn kho |
| `PERM_PRODUCTION_EXECUTION_MANAGE` | **Báo cáo sản lượng xưởng** (good / scrap / rework) – đây là thao tác làm Work Order tiến triển và `COMPLETED` (`F5`, `V33`) |
| `PERM_PRODUCTION_EXECUTION_READ` | Xem lịch sử báo cáo sản lượng của Work Order (`F5`, `V33`) |
| `WO_VARIANCE_READ` | Xem sai lệch kế hoạch vs thực tế (Variance) |

> **Separation of duties (P1 + F2 + `DEC-09`):** OPERATOR **KHÔNG** có `PERM_MATERIAL_ISSUE_OVERRIDE`,
> **`PERM_MATERIAL_ISSUE_APPROVE`**, `PERM_PRODUCTION_RECEIPT_APPROVE` và `PERM_QUALITY_DISPOSITION`.
> Người xuất/nhập không được tự duyệt phần vượt định mức hoặc thành phẩm của chính mình, và người
> sản xuất không được tự cho hàng của mình qua QC — cả bốn quyền này chỉ cấp cho ADMIN và MANAGER
> (`V24`, `V27`, `V66`).
>
> **FX-1215 (2026-12-14):** ngoài việc tách quyền, hệ thống còn **chặn người tạo Production Receipt tự duyệt phiếu của chính mình**,
> kể cả khi người đó có `PERM_PRODUCTION_RECEIPT_APPROVE` và kể cả ADMIN (`403 PERMISSION_DENIED`). Không đổi quyền nào; vai trò
> có cả `_MANAGE` lẫn `_APPROVE` (vd Production Supervisor trong bộ demo) vẫn duyệt được phiếu do **người khác** tạo.

### Reports
| Quyền | Mô tả |
|-------|-------|
| `REPORT_INVENTORY_READ` | Xem dashboard tồn kho, cảnh báo hàng thấp |

---

## 🤖 SYSTEM (Tự động hóa)

Không phải người dùng – là các **luồng xử lý nội bộ** được kích hoạt tự động.

| Tác vụ tự động | Trigger |
|----------------|---------|
| Thu hồi / Xoay vòng JWT token | Khi refresh token được gọi |
| Kiểm tra Circular Reference BOM | Trước khi Activate BOM |
| Phân rã BOM đa cấp (Explosion) | Khi chạy MRP hoặc tạo Work Order |
| Tính nhu cầu vật tư (MRP) | Khi Manager trigger Run MRP |
| Phát hiện Shortage | Sau khi MRP chạy xong |
| Cập nhật tồn kho (stock_balances) | Sau mỗi RECEIVE / ISSUE / ADJUST movement |
| Tính Variance (planned vs actual) | Sau khi Post Material Issue hoặc Production Receipt |
| Cảnh báo tồn kho thấp | Sau khi stock_balances cập nhật |
| Ghi Audit Log | Sau mỗi thao tác nghiệp vụ quan trọng |

---

## Ma trận RACI tóm tắt

> `R` = Responsible · `A` = Accountable · `C` = Consulted · `I` = Informed

| Thao tác chính                     | ADMIN | MANAGER | OPERATOR | SYSTEM |
|------------------------------------|:-----:|:-------:|:--------:|:------:|
| **Đăng nhập / Logout**             |   A   |    I    |    R     |   R    |
| **Quản lý User & Phân quyền**      |   A   |    C    |    I     |        |
| **Cấu hình tổ chức**               |   A   |    C    |    I     |        |
| **Quản lý Item Master**            |   C   |    A    |    R     |        |
| **Nhập kho (Receive)**             |   I   |    A    |    R     |        |
| **Xuất kho / Cấp vật tư (Issue)**  |   I   |    A    |    R     |        |
| **Điều chỉnh tồn kho (Adjust)**    |   C   |    A    |    R     |        |
| **Cảnh báo tồn kho thấp**          |   I   |    I    |          |   R    |
| **Tạo & Quản lý BOM**              |   I   |    A    |    R     |        |
| **Activate BOM**                   |   I   |    A    |    C     |        |
| **BOM Explosion**                  |       |    A    |    I     |   R    |
| **Tạo & Quản lý Routing**          |   I   |    A    |    I     |        |
| **Activate Routing**               |   I   |    A    |    C     |        |
| **Tạo & Duyệt kế hoạch SX**        |   I   |    A    |    R     |        |
| **Tính nhu cầu vật tư (MRP)**      |       |    A    |    I     |   R    |
| **Phát hiện Shortage**             |       |    A    |    C     |   R    |
| **Tạo & Release Work Order**       |   I   |    A    |    R     |        |
| **Cấp vật tư & Cập nhật WIP**      |   I   |    C    |    R     |        |
| **Báo cáo sản lượng xưởng**        |   I   |    C    |    R     |        |
| **Duyệt xuất vượt định mức**       |   I   |    A    |          |        |
| **Gửi Receipt chờ duyệt**          |   I   |    C    |    R     |        |
| **Duyệt / Từ chối Receipt**        |   I   |    A    |          |        |
| **Tính Variance**                  |       |    A    |    I     |   R    |
| **Quản lý Supplier**               |   C   |    A    |    R     |        |
| **PR & Duyệt mua hàng**            |   I   |    A    |    R     |        |
| **PO & Nhận hàng (GR)**            |   I   |    A    |    R     |        |
| **Báo cáo tổng hợp**               |   I   |    A    |    C     |   R    |
| **Ghi & Xem Audit Log**            |   A   |    C    |          |   R    |

---

## Quy tắc quan trọng

```
✅ Mỗi thao tác có ĐÚNG 1 ô A (Accountable).
✅ SYSTEM không bao giờ là A – con người luôn chịu trách nhiệm cuối cùng.
✅ ADMIN không tham gia luồng sản xuất / mua hàng.
✅ OPERATOR không phê duyệt bất kỳ tài liệu nghiệp vụ nào.
✅ Mọi movement (RECEIVE / ISSUE / ADJUST) phải có Idempotency-Key.
✅ Lot HOLD / REJECTED / EXPIRED không được dùng cho sản xuất.
✅ Chỉ BOM ACTIVE mới được dùng cho Planning / Work Order.
✅ Mỗi item chỉ có ĐÚNG 1 Routing ACTIVE; convert proposal MAKE bắt buộc phải có nó.
✅ Người gửi chứng từ không được là người duyệt chính chứng từ đó.
```

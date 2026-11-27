#!/usr/bin/env bash
# catalogue.sh — mọi mã, tên và số lượng của bộ dữ liệu demo TIẾNG ANH "VietWood Furniture" (DS-2,
# 2026-11-27). Dịch 1-1 từ bộ "Nội thất Gỗ Việt" (DS-1, nhánh main): cùng cấu trúc, số lượng, định mức,
# giá — chỉ đổi mã và tên sang tiếng Anh. Nhìn mã là biết loại:
#   FG-  thành phẩm (finished good)   SFG- bán thành phẩm (semi-finished)   RM- nguyên vật liệu
#   WH-  kho          WC-  tổ sản xuất (work center)      RT-  quy trình công nghệ (routing)
#   SUP- nhà cung cấp CUS- khách hàng      PO-/SO-/WO- đơn mua / đơn bán / lệnh sản xuất
#
# Đổi tên hoặc số lượng thì sửa ở đây và chỉ ở đây. Không có lời gọi HTTP nào trong file này.
# Mã là chữ HOA ASCII (DTO tạo mới ép ^[A-Z0-9._-]+$). Tiền tệ: mọi số tiền đều là ĐỒNG (VND).

# Tiền tố của khoá idempotency và referenceType — không xuất hiện trên màn hình nào.
NS="VW"

# ── tổ chức ──────────────────────────────────────────────────────────────────
CO_CODE="VIETWOOD"
CO_NAME="VietWood Furniture Co., Ltd."

PLANT_CODE="PLANT-BINHDUONG"
PLANT_NAME="Binh Duong Plant"
PLANT_TZ="Asia/Ho_Chi_Minh"

# code|name|type — đủ 5 loại kho mà luồng nhập/QC/phế phẩm dùng tới.
WAREHOUSE_ROWS='
WH-RM|Raw Materials Warehouse|RAW_MATERIAL
WH-WIP|Work-in-Progress Warehouse|WIP
WH-FG|Finished Goods Warehouse|FINISHED_GOODS
WH-QC|Quality Inspection Warehouse|QUALITY
WH-SCRAP|Scrap Warehouse|SCRAP
'
WH_RM="WH-RM"; WH_WIP="WH-WIP"; WH_FG="WH-FG"; WH_QC="WH-QC"; WH_SCRAP="WH-SCRAP"

# ── đơn vị tính (toàn cục) ───────────────────────────────────────────────────
# code|name|description — items.unit phải là một mã ở đây (ItemService.requireActiveUom).
UOM_ROWS='
PCS|Piece|Counted one by one
SHEET|Sheet|Wood panels and boards
LTR|Liter|Paint and liquids
KG|Kilogram|Weight
SET|Set|One set of several parts
'

# ── vật tư ───────────────────────────────────────────────────────────────────
# code|name|type|unit|lotTracked   — chỉ thành phẩm theo lô.
ITEM_ROWS='
FG-DINING-TABLE|Rubberwood Dining Table, 4 Seats|FINISHED_GOOD|PCS|true
FG-DINING-CHAIR|Rubberwood Dining Chair|FINISHED_GOOD|PCS|true
SFG-TABLE-TOP|Painted Table Top|WIP|PCS|false
SFG-CHAIR-FRAME|Assembled Chair Frame|WIP|PCS|false
RM-WOOD-PANEL|Rubberwood Panel 1200x800x25mm|RAW_MATERIAL|SHEET|false
RM-WOOD-BAR|Rubberwood Bar 40x40mm, 1m Long|RAW_MATERIAL|PCS|false
RM-TABLE-LEG|Turned Wooden Table Leg|RAW_MATERIAL|PCS|false
RM-CHAIR-SEAT|Upholstered Chair Seat|RAW_MATERIAL|PCS|false
RM-HEX-SCREW|M6 Hex Screw|RAW_MATERIAL|PCS|false
RM-WOOD-GLUE|Wood Glue|RAW_MATERIAL|KG|false
RM-PU-PAINT|Glossy PU Paint|RAW_MATERIAL|LTR|false
RM-CARTON-BOX|Packing Carton Box|RAW_MATERIAL|PCS|false
'

# ── thiết lập vật tư–kho ─────────────────────────────────────────────────────
# itemCode|warehouseCode|defaultSupply|defaultOutput|safetyStock|reorderPoint|leadTimeDays
# 🔴 Mỗi vật tư ĐÚNG MỘT dòng (nhiều hơn ⇒ MRP trả AMBIGUOUS_WAREHOUSE_POLICY).
# Sơn PU và Thùng carton cố ý rơi dưới điểm đặt hàng sau khi seed xong, để Dashboard có cảnh báo.
IWS_ROWS='
FG-DINING-TABLE|WH-FG|false|true|0|0|5
FG-DINING-CHAIR|WH-FG|false|true|0|0|3
SFG-TABLE-TOP|WH-WIP|true|true|0|0|2
SFG-CHAIR-FRAME|WH-WIP|true|true|0|0|2
RM-WOOD-PANEL|WH-RM|true|false|10|15|10
RM-WOOD-BAR|WH-RM|true|false|100|200|10
RM-TABLE-LEG|WH-RM|true|false|20|40|7
RM-CHAIR-SEAT|WH-RM|true|false|20|30|7
RM-HEX-SCREW|WH-RM|true|false|200|500|5
RM-WOOD-GLUE|WH-RM|true|false|2|4|5
RM-PU-PAINT|WH-RM|true|false|10|20|5
RM-CARTON-BOX|WH-RM|true|false|50|80|4
'

# ── ca, lịch, tổ sản xuất ────────────────────────────────────────────────────
# code|name|start|end|breakStart|breakEnd
SHIFT_ROWS='
SHIFT-DAY|Day Shift 08:00-17:00 (lunch break 12:00-13:00)|08:00|17:00|12:00|13:00
'
# code|name|shiftCodes|weekdays
CALENDAR_ROWS='
CAL-MON-SAT|Monday to Saturday Working Calendar|SHIFT-DAY|MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY
'
CAL_EFFECTIVE_DAYS_AGO=60

# code|name|capacityUnitType|capacityUnits|calendarCode
WC_ROWS='
WC-CUTTING|Wood Cutting Team|MACHINE|2|CAL-MON-SAT
WC-PAINTING|Sanding and Painting Line|LINE|1|CAL-MON-SAT
WC-ASSEMBLY|Assembly Team|LABOR_TEAM|3|CAL-MON-SAT
WC-PACKING|Packing Team|LABOR_TEAM|2|CAL-MON-SAT
'

# ── quy trình công nghệ ──────────────────────────────────────────────────────
# code|version|outputItem|op;op...   với op = sequence:tên:tổ:setupPhút:phút/đơn vị
ROUTING_ROWS='
RT-TABLE-TOP|A|SFG-TABLE-TOP|10:Cut panel:WC-CUTTING:15:10;20:Sand and paint:WC-PAINTING:20:25
RT-CHAIR-FRAME|A|SFG-CHAIR-FRAME|10:Cut wood bars:WC-CUTTING:10:8;20:Assemble frame:WC-ASSEMBLY:10:15
RT-DINING-TABLE|A|FG-DINING-TABLE|10:Attach table legs:WC-ASSEMBLY:10:20;20:Pack:WC-PACKING:5:5
RT-DINING-CHAIR|A|FG-DINING-CHAIR|10:Attach seat:WC-ASSEMBLY:10:10;20:Finish painting:WC-PAINTING:15:12;30:Pack:WC-PACKING:5:4
'

# ── định mức vật tư ──────────────────────────────────────────────────────────
# parentItem|revision|tên định mức|component:qtyPer:scrapRate;...
# 🔴 Thứ tự = thứ tự kích hoạt: BOM con trước, BOM cha sau.
BOM_ROWS='
SFG-TABLE-TOP|A|BOM - Painted Table Top|RM-WOOD-PANEL:1:0;RM-PU-PAINT:0.3:0
SFG-CHAIR-FRAME|A|BOM - Assembled Chair Frame|RM-WOOD-BAR:6:0;RM-HEX-SCREW:8:0;RM-WOOD-GLUE:0.05:0
FG-DINING-TABLE|A|BOM - Dining Table, 4 Seats|SFG-TABLE-TOP:1:0;RM-TABLE-LEG:4:0;RM-HEX-SCREW:8:0;RM-CARTON-BOX:1:0
FG-DINING-CHAIR|A|BOM - Dining Chair|SFG-CHAIR-FRAME:1:0;RM-CHAIR-SEAT:1:0;RM-PU-PAINT:0.1:0;RM-CARTON-BOX:1:0
'

# ── giá thành chuẩn (đồng) ───────────────────────────────────────────────────
# itemCode|materialCost|laborCost|overheadCost
# NVL mang giá mua; BTP/TP chỉ mang nhân công + chung, phần vật tư do BOM cộng lên.
COST_ROWS='
RM-WOOD-PANEL|450000|0|0
RM-WOOD-BAR|35000|0|0
RM-TABLE-LEG|120000|0|0
RM-CHAIR-SEAT|150000|0|0
RM-HEX-SCREW|1000|0|0
RM-WOOD-GLUE|80000|0|0
RM-PU-PAINT|150000|0|0
RM-CARTON-BOX|40000|0|0
SFG-TABLE-TOP|0|60000|30000
SFG-CHAIR-FRAME|0|50000|25000
FG-DINING-TABLE|0|80000|40000
FG-DINING-CHAIR|0|40000|20000
'

# ── đơn giá giờ theo tổ (đồng/giờ) — phải có TRƯỚC khi release lệnh sản xuất ──
# workCenterCode|laborRatePerHour|overheadRatePerHour
COST_RATE_ROWS='
WC-CUTTING|60000|25000
WC-PAINTING|65000|30000
WC-ASSEMBLY|60000|20000
WC-PACKING|45000|15000
'

# ── tồn kho đầu kỳ ───────────────────────────────────────────────────────────
# itemCode|warehouseCode|quantity|lotCode   (lotCode rỗng = không theo lô)
# 🔴 Thành phẩm KHÔNG có tồn đầu kỳ:
#   - FG-DINING-CHAIR: 10 ghế trong kho đến từ WO-0001 (lô CHAIR-L001). Lệnh chỉ chốt giá thành được
#     khi kho đầu ra chưa có tồn của chính sản phẩm đó lúc release (ProductionCostCalculator ⇒
#     VALUATION_UNRECONCILED / POOL_OPENING_STOCK).
#   - FG-DINING-TABLE: không có tồn, chạy MRP cho đơn bán là thấy ngay đề xuất sản xuất.
STOCK_ROWS='
SFG-TABLE-TOP|WH-WIP|20|
SFG-CHAIR-FRAME|WH-WIP|40|
RM-WOOD-PANEL|WH-RM|30|
RM-WOOD-BAR|WH-RM|600|
RM-TABLE-LEG|WH-RM|100|
RM-CHAIR-SEAT|WH-RM|100|
RM-HEX-SCREW|WH-RM|2000|
RM-WOOD-GLUE|WH-RM|10|
RM-PU-PAINT|WH-RM|18|
RM-CARTON-BOX|WH-RM|60|
'

# ── nhà cung cấp ─────────────────────────────────────────────────────────────
# code|name|email|phone|address|taxCode
SUPPLIER_ROWS='
SUP-BINHDUONG-WOOD|Binh Duong Wood Co., Ltd.|sales@binhduongwood.example|0274 3800 101|Song Than Industrial Park, Di An, Binh Duong|3700000001
SUP-SAIGON-FITTINGS|Saigon Furniture Fittings JSC|sales@saigonfittings.example|028 3822 0202|55 Truong Chinh, Tan Binh, Ho Chi Minh City|0300000002
'
# supplierCode|itemCode,itemCode,...
SUPPLIER_ITEM_ROWS='
SUP-BINHDUONG-WOOD|RM-WOOD-PANEL,RM-WOOD-BAR,RM-TABLE-LEG,RM-CHAIR-SEAT
SUP-SAIGON-FITTINGS|RM-HEX-SCREW,RM-WOOD-GLUE,RM-PU-PAINT,RM-CARTON-BOX
'

# ── đơn mua hàng ─────────────────────────────────────────────────────────────
# poNo|supplierCode|finalState|itemCode:qty:unitPrice;...
#   FULLY_RECEIVED = gửi NCC, nhận đủ, QC hàng mua đạt toàn bộ; CONFIRMED = đã gửi, chờ hàng.
PO_ROWS='
PO-0001|SUP-SAIGON-FITTINGS|FULLY_RECEIVED|RM-HEX-SCREW:1000:1000;RM-WOOD-GLUE:5:80000
PO-0002|SUP-BINHDUONG-WOOD|CONFIRMED|RM-WOOD-PANEL:20:450000;RM-WOOD-BAR:300:35000
'

# ── khách hàng ───────────────────────────────────────────────────────────────
# code|name|contactName|phone|address
CUSTOMER_ROWS='
CUS-AN-PHAT|An Phat Furniture Store|Ms. Lan|0909 111 222|12 Le Loi, District 1, Ho Chi Minh City
CUS-BLUE-SEA|Blue Sea Hotel|Mr. Minh|0236 3888 999|88 Vo Nguyen Giap, Da Nang
'

# ── giá bán (đồng) ───────────────────────────────────────────────────────────
SALE_PRICE_ROWS='
FG-DINING-TABLE|3500000
FG-DINING-CHAIR|900000
'

# ── đơn bán hàng ─────────────────────────────────────────────────────────────
# orderNo|customerCode|finalState|dueInDays|itemCode:qty;...   finalState ∈ DRAFT | CONFIRMED
SO_ROWS='
SO-0001|CUS-AN-PHAT|CONFIRMED|21|FG-DINING-TABLE:5;FG-DINING-CHAIR:20
SO-0002|CUS-BLUE-SEA|DRAFT|30|FG-DINING-CHAIR:30
'

# ── lệnh sản xuất ────────────────────────────────────────────────────────────
# woNo|itemCode|qty|finalState|outputLot|goodQtyReported
#   CLOSED      : cấp vật tư → báo đủ sản lượng → nhập kho → QC đạt → chốt giá thành → đóng lệnh
#   IN_PROGRESS : cấp vật tư → mới báo goodQtyReported ở công đoạn cuối, chưa nhập kho
WO_ROWS='
WO-0001|FG-DINING-CHAIR|10|CLOSED|CHAIR-L001|10
WO-0002|FG-DINING-TABLE|5|IN_PROGRESS||2
'
WO_PLANNED_DURATION_DAYS=5

# ── vai trò nghiệp vụ ────────────────────────────────────────────────────────
# code|name|description|PERM_*,PERM_*,...   (vai trò tự định nghĩa, gắn với công ty VIETWOOD)
# Quyền nền của mọi vai trò: xem tổ chức, vật tư, đơn vị tính, tồn kho.
# Mã vai trò cố ý KHÔNG trùng vai trò hệ thống (ADMIN/MANAGER/OPERATOR).
BASE_PERMS="PERM_ORG_READ,PERM_ITEM_READ,PERM_UOM_READ,PERM_INVENTORY_READ"
ROLE_ROWS="
PLANT_DIRECTOR|Plant Director|Views every module; approves over-BOM material issues and finished goods receipts; closes work orders|$BASE_PERMS,PERM_BOM_READ,PERM_ROUTING_READ,PERM_WORK_CENTER_READ,PERM_SHIFT_READ,PERM_WORK_CALENDAR_READ,PERM_CAPACITY_READ,PERM_PLANNING_READ,PERM_PLANNING_DEMAND_READ,PERM_MRP_READ,PERM_SUPPLIER_READ,PERM_CUSTOMER_READ,PERM_PURCHASE_REQUISITION_READ,PERM_PURCHASE_ORDER_READ,PERM_GOODS_RECEIPT_READ,PERM_PURCHASE_QC_READ,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_CLOSE,PERM_WORK_ORDER_VARIANCE_READ,PERM_MATERIAL_ISSUE_APPROVE,PERM_MATERIAL_RETURN_READ,PERM_PRODUCTION_EXECUTION_READ,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_RECEIPT_APPROVE,PERM_PRODUCTION_QC_READ,PERM_WIP_READ,PERM_COSTING_READ,PERM_SALES_ORDER_READ,PERM_DELIVERY_READ,PERM_SALES_INVOICE_READ,PERM_CUSTOMER_PAYMENT_READ
PRODUCTION_PLANNER|Production Planner|BOMs, routings, MRP runs, supply suggestions, work order creation|$BASE_PERMS,PERM_BOM_READ,PERM_BOM_MANAGE,PERM_ROUTING_READ,PERM_ROUTING_MANAGE,PERM_WORK_CENTER_READ,PERM_SHIFT_READ,PERM_WORK_CALENDAR_READ,PERM_CAPACITY_READ,PERM_PLANNING_READ,PERM_PLANNING_DEMAND_READ,PERM_PLANNING_DEMAND_MANAGE,PERM_MRP_READ,PERM_MRP_RUN,PERM_SUPPLY_SUGGESTION_MANAGE,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_MANAGE,PERM_SALES_ORDER_READ,PERM_PURCHASE_ORDER_READ
STOREKEEPER|Storekeeper|Goods receipts, material issues and returns, finished goods receipts, stock transfers, deliveries|$BASE_PERMS,PERM_INVENTORY_MOVE,PERM_INVENTORY_MANAGE,PERM_PURCHASE_ORDER_READ,PERM_GOODS_RECEIPT_READ,PERM_GOODS_RECEIPT_MANAGE,PERM_GOODS_RECEIPT_POST,PERM_WORK_ORDER_READ,PERM_MATERIAL_RESERVATION_MANAGE,PERM_MATERIAL_ISSUE_MANAGE,PERM_MATERIAL_RETURN_READ,PERM_MATERIAL_RETURN_MANAGE,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_RECEIPT_MANAGE,PERM_SALES_ORDER_READ,PERM_DELIVERY_READ,PERM_DELIVERY_MANAGE,PERM_DELIVERY_POST
PURCHASING_OFFICER|Purchasing Officer|Suppliers, purchase requisitions, purchase orders|$BASE_PERMS,PERM_SUPPLIER_READ,PERM_SUPPLIER_MANAGE,PERM_PURCHASE_REQUISITION_READ,PERM_PURCHASE_REQUISITION_MANAGE,PERM_PURCHASE_ORDER_READ,PERM_PURCHASE_ORDER_MANAGE,PERM_GOODS_RECEIPT_READ,PERM_MRP_READ,PERM_SUPPLY_SUGGESTION_MANAGE
SALES_OFFICER|Sales Officer|Customers, sales orders, selling prices, invoices, payments|$BASE_PERMS,PERM_CUSTOMER_READ,PERM_CUSTOMER_MANAGE,PERM_SALES_ORDER_READ,PERM_SALES_ORDER_MANAGE,PERM_SALES_PRICE_MANAGE,PERM_DELIVERY_READ,PERM_SALES_INVOICE_READ,PERM_SALES_INVOICE_MANAGE,PERM_SALES_INVOICE_POST,PERM_CUSTOMER_PAYMENT_READ,PERM_CUSTOMER_PAYMENT_MANAGE,PERM_CUSTOMER_PAYMENT_POST
PRODUCTION_SUPERVISOR|Production Supervisor|Runs work orders: reservations, material issues, output reporting, finished goods receipt approval, closing|$BASE_PERMS,PERM_BOM_READ,PERM_ROUTING_READ,PERM_WORK_CENTER_READ,PERM_SHIFT_READ,PERM_WORK_CALENDAR_READ,PERM_CAPACITY_READ,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_MANAGE,PERM_WORK_ORDER_EXECUTE,PERM_WORK_ORDER_CLOSE,PERM_WORK_ORDER_VARIANCE_READ,PERM_MATERIAL_RESERVATION_MANAGE,PERM_MATERIAL_ISSUE_MANAGE,PERM_MATERIAL_ISSUE_APPROVE,PERM_MATERIAL_RETURN_READ,PERM_MATERIAL_RETURN_MANAGE,PERM_PRODUCTION_EXECUTION_READ,PERM_PRODUCTION_EXECUTION_MANAGE,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_RECEIPT_MANAGE,PERM_PRODUCTION_RECEIPT_APPROVE,PERM_WIP_READ,PERM_WIP_MANAGE,PERM_COSTING_READ,PERM_PRODUCTION_COST_CALCULATE
PRODUCTION_WORKER|Production Worker|Views work orders and reports operation output; cannot approve or exceed the BOM (B37)|$BASE_PERMS,PERM_BOM_READ,PERM_ROUTING_READ,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_EXECUTE,PERM_PRODUCTION_EXECUTION_READ,PERM_PRODUCTION_EXECUTION_MANAGE
QC_INSPECTOR|QC Inspector|Inspects purchased goods and finished goods; decides lot disposition|$BASE_PERMS,PERM_PURCHASE_ORDER_READ,PERM_GOODS_RECEIPT_READ,PERM_PURCHASE_QC_READ,PERM_PURCHASE_QC_MANAGE,PERM_WORK_ORDER_READ,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_QC_READ,PERM_QUALITY_DISPOSITION
"

# ── phạm vi và tài khoản ─────────────────────────────────────────────────────
SCOPE_CODE="SCOPE-PLANT-BINHDUONG"
SCOPE_NAME="Entire Binh Duong Plant"
# 🔴 Quá hạn là MẤT quyền (B32) — để 365 ngày.
ASSIGNMENT_EXPIRY_DAYS=365

# username|email|roleCode
USER_ROWS='
director|director@vietwood.example|PLANT_DIRECTOR
planner|planner@vietwood.example|PRODUCTION_PLANNER
storekeeper|storekeeper@vietwood.example|STOREKEEPER
buyer|buyer@vietwood.example|PURCHASING_OFFICER
sales|sales@vietwood.example|SALES_OFFICER
supervisor|supervisor@vietwood.example|PRODUCTION_SUPERVISOR
worker|worker@vietwood.example|PRODUCTION_WORKER
inspector|inspector@vietwood.example|QC_INSPECTOR
'

# Mật khẩu chung của các tài khoản nghiệp vụ (không phải mật khẩu admin).
DEMO_PASSWORD="${DEMO_PASSWORD:-VietWood@2026}"

# Lô thành phẩm verify.sh dùng khi nhập kho trong luồng nghiệm thu.
DEMO_OUTPUT_LOT="TABLE-TEST01"

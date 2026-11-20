#!/usr/bin/env bash
# catalogue.sh — mọi mã, tên và số lượng của bộ dữ liệu demo "Nội thất Gỗ Việt" (DS-1, 2026-11-20).
#
# Bộ này THAY HẲN bộ D26-/DEMO- (xe đạp, 40 vật tư, tên tiếng Anh). Mục tiêu: ít bản ghi, tên tiếng
# Việt tự giải thích, nhìn mã là biết loại:
#   TP-  thành phẩm      BTP- bán thành phẩm   NVL- nguyên vật liệu
#   KHO- kho             TO-  tổ sản xuất      QT-  quy trình công nghệ
#   NCC- nhà cung cấp    KH-  khách hàng       PO-/DB-/LSX- đơn mua / đơn bán / lệnh sản xuất
#
# Đổi tên hoặc số lượng thì sửa ở đây và chỉ ở đây. Không có lời gọi HTTP nào trong file này.
# Mã là chữ HOA ASCII (DTO tạo mới ép ^[A-Z0-9._-]+$). Tiền tệ: mọi số tiền đều là ĐỒNG.

# Tiền tố của khoá idempotency và referenceType — không xuất hiện trên màn hình nào.
NS="GV"

# ── tổ chức ──────────────────────────────────────────────────────────────────
CO_CODE="GOVIET"
CO_NAME="Công ty TNHH Nội Thất Gỗ Việt"

PLANT_CODE="NM-BINHDUONG"
PLANT_NAME="Nhà máy Bình Dương"
PLANT_TZ="Asia/Ho_Chi_Minh"

# code|name|type — đủ 5 loại kho mà luồng nhập/QC/phế phẩm dùng tới.
WAREHOUSE_ROWS='
KHO-NVL|Kho nguyên vật liệu|RAW_MATERIAL
KHO-BTP|Kho bán thành phẩm|WIP
KHO-TP|Kho thành phẩm|FINISHED_GOODS
KHO-QC|Kho chờ kiểm tra chất lượng|QUALITY
KHO-PHE-PHAM|Kho phế phẩm|SCRAP
'
WH_RM="KHO-NVL"; WH_WIP="KHO-BTP"; WH_FG="KHO-TP"; WH_QC="KHO-QC"; WH_SCRAP="KHO-PHE-PHAM"

# ── đơn vị tính (toàn cục) ───────────────────────────────────────────────────
# code|name|description — items.unit phải là một mã ở đây (ItemService.requireActiveUom).
UOM_ROWS='
CAI|Cái|Đếm từng chiếc
TAM|Tấm|Ván, tấm gỗ
LIT|Lít|Sơn, dung dịch
KG|Kilôgam|Khối lượng
BO|Bộ|Một bộ gồm nhiều chi tiết
'

# ── vật tư ───────────────────────────────────────────────────────────────────
# code|name|type|unit|lotTracked   — chỉ thành phẩm theo lô.
ITEM_ROWS='
TP-BAN-AN|Bàn ăn gỗ cao su 4 chỗ|FINISHED_GOOD|CAI|true
TP-GHE-AN|Ghế ăn gỗ cao su|FINISHED_GOOD|CAI|true
BTP-MAT-BAN|Mặt bàn đã sơn|WIP|CAI|false
BTP-KHUNG-GHE|Khung ghế đã lắp|WIP|CAI|false
NVL-VAN-GO|Ván gỗ cao su 1200x800x25mm|RAW_MATERIAL|TAM|false
NVL-THANH-GO|Thanh gỗ cao su 40x40mm dài 1m|RAW_MATERIAL|CAI|false
NVL-CHAN-BAN|Chân bàn gỗ tiện sẵn|RAW_MATERIAL|CAI|false
NVL-MAT-GHE|Mặt ngồi ghế bọc nệm|RAW_MATERIAL|CAI|false
NVL-OC-VIT|Ốc vít lục giác M6|RAW_MATERIAL|CAI|false
NVL-KEO|Keo dán gỗ|RAW_MATERIAL|KG|false
NVL-SON-PU|Sơn PU bóng|RAW_MATERIAL|LIT|false
NVL-THUNG-CARTON|Thùng carton đóng gói|RAW_MATERIAL|CAI|false
'

# ── thiết lập vật tư–kho ─────────────────────────────────────────────────────
# itemCode|warehouseCode|defaultSupply|defaultOutput|safetyStock|reorderPoint|leadTimeDays
# 🔴 Mỗi vật tư ĐÚNG MỘT dòng (nhiều hơn ⇒ MRP trả AMBIGUOUS_WAREHOUSE_POLICY).
# Sơn PU và Thùng carton cố ý rơi dưới điểm đặt hàng sau khi seed xong, để Dashboard có cảnh báo.
IWS_ROWS='
TP-BAN-AN|KHO-TP|false|true|0|0|5
TP-GHE-AN|KHO-TP|false|true|0|0|3
BTP-MAT-BAN|KHO-BTP|true|true|0|0|2
BTP-KHUNG-GHE|KHO-BTP|true|true|0|0|2
NVL-VAN-GO|KHO-NVL|true|false|10|15|10
NVL-THANH-GO|KHO-NVL|true|false|100|200|10
NVL-CHAN-BAN|KHO-NVL|true|false|20|40|7
NVL-MAT-GHE|KHO-NVL|true|false|20|30|7
NVL-OC-VIT|KHO-NVL|true|false|200|500|5
NVL-KEO|KHO-NVL|true|false|2|4|5
NVL-SON-PU|KHO-NVL|true|false|10|20|5
NVL-THUNG-CARTON|KHO-NVL|true|false|50|80|4
'

# ── ca, lịch, tổ sản xuất ────────────────────────────────────────────────────
# code|name|start|end|breakStart|breakEnd
SHIFT_ROWS='
CA-HANH-CHINH|Ca hành chính 08:00-17:00 (nghỉ trưa 12:00-13:00)|08:00|17:00|12:00|13:00
'
# code|name|shiftCodes|weekdays
CALENDAR_ROWS='
LICH-T2-T7|Lịch làm việc thứ Hai - thứ Bảy|CA-HANH-CHINH|MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY,SATURDAY
'
CAL_EFFECTIVE_DAYS_AGO=60

# code|name|capacityUnitType|capacityUnits|calendarCode
WC_ROWS='
TO-CAT|Tổ cắt gỗ|MACHINE|2|LICH-T2-T7
TO-SON|Tổ chà nhám và sơn|LINE|1|LICH-T2-T7
TO-LAP-RAP|Tổ lắp ráp|LABOR_TEAM|3|LICH-T2-T7
TO-DONG-GOI|Tổ đóng gói|LABOR_TEAM|2|LICH-T2-T7
'

# ── quy trình công nghệ ──────────────────────────────────────────────────────
# code|version|outputItem|op;op...   với op = sequence:tên:tổ:setupPhút:phút/đơn vị
ROUTING_ROWS='
QT-MAT-BAN|A|BTP-MAT-BAN|10:Cắt ván:TO-CAT:15:10;20:Chà nhám và sơn:TO-SON:20:25
QT-KHUNG-GHE|A|BTP-KHUNG-GHE|10:Cắt thanh gỗ:TO-CAT:10:8;20:Lắp khung:TO-LAP-RAP:10:15
QT-BAN-AN|A|TP-BAN-AN|10:Lắp chân bàn:TO-LAP-RAP:10:20;20:Đóng gói:TO-DONG-GOI:5:5
QT-GHE-AN|A|TP-GHE-AN|10:Lắp mặt ngồi:TO-LAP-RAP:10:10;20:Sơn hoàn thiện:TO-SON:15:12;30:Đóng gói:TO-DONG-GOI:5:4
'

# ── định mức vật tư ──────────────────────────────────────────────────────────
# parentItem|revision|tên định mức|component:qtyPer:scrapRate;...
# 🔴 Thứ tự = thứ tự kích hoạt: BOM con trước, BOM cha sau.
BOM_ROWS='
BTP-MAT-BAN|A|Định mức Mặt bàn đã sơn|NVL-VAN-GO:1:0;NVL-SON-PU:0.3:0
BTP-KHUNG-GHE|A|Định mức Khung ghế đã lắp|NVL-THANH-GO:6:0;NVL-OC-VIT:8:0;NVL-KEO:0.05:0
TP-BAN-AN|A|Định mức Bàn ăn gỗ 4 chỗ|BTP-MAT-BAN:1:0;NVL-CHAN-BAN:4:0;NVL-OC-VIT:8:0;NVL-THUNG-CARTON:1:0
TP-GHE-AN|A|Định mức Ghế ăn gỗ|BTP-KHUNG-GHE:1:0;NVL-MAT-GHE:1:0;NVL-SON-PU:0.1:0;NVL-THUNG-CARTON:1:0
'

# ── giá thành chuẩn (đồng) ───────────────────────────────────────────────────
# itemCode|materialCost|laborCost|overheadCost
# NVL mang giá mua; BTP/TP chỉ mang nhân công + chung, phần vật tư do BOM cộng lên.
COST_ROWS='
NVL-VAN-GO|450000|0|0
NVL-THANH-GO|35000|0|0
NVL-CHAN-BAN|120000|0|0
NVL-MAT-GHE|150000|0|0
NVL-OC-VIT|1000|0|0
NVL-KEO|80000|0|0
NVL-SON-PU|150000|0|0
NVL-THUNG-CARTON|40000|0|0
BTP-MAT-BAN|0|60000|30000
BTP-KHUNG-GHE|0|50000|25000
TP-BAN-AN|0|80000|40000
TP-GHE-AN|0|40000|20000
'

# ── đơn giá giờ theo tổ (đồng/giờ) — phải có TRƯỚC khi release lệnh sản xuất ──
# workCenterCode|laborRatePerHour|overheadRatePerHour
COST_RATE_ROWS='
TO-CAT|60000|25000
TO-SON|65000|30000
TO-LAP-RAP|60000|20000
TO-DONG-GOI|45000|15000
'

# ── tồn kho đầu kỳ ───────────────────────────────────────────────────────────
# itemCode|warehouseCode|quantity|lotCode   (lotCode rỗng = không theo lô)
# 🔴 Thành phẩm KHÔNG có tồn đầu kỳ:
#   - TP-GHE-AN: 10 ghế trong kho đến từ LSX-0001 (lô GHE-AN-L001). Lệnh chỉ chốt giá thành được khi
#     kho đầu ra chưa có tồn của chính sản phẩm đó lúc release (ProductionCostCalculator ⇒
#     VALUATION_UNRECONCILED / POOL_OPENING_STOCK).
#   - TP-BAN-AN: không có tồn, chạy MRP cho đơn bán là thấy ngay đề xuất sản xuất.
STOCK_ROWS='
BTP-MAT-BAN|KHO-BTP|20|
BTP-KHUNG-GHE|KHO-BTP|40|
NVL-VAN-GO|KHO-NVL|30|
NVL-THANH-GO|KHO-NVL|600|
NVL-CHAN-BAN|KHO-NVL|100|
NVL-MAT-GHE|KHO-NVL|100|
NVL-OC-VIT|KHO-NVL|2000|
NVL-KEO|KHO-NVL|10|
NVL-SON-PU|KHO-NVL|18|
NVL-THUNG-CARTON|KHO-NVL|60|
'

# ── nhà cung cấp ─────────────────────────────────────────────────────────────
# code|name|email|phone|address|taxCode
SUPPLIER_ROWS='
NCC-GO-BINHDUONG|Công ty TNHH Gỗ Bình Dương|banhang@gobinhduong.example|0274 3800 101|KCN Sóng Thần, Dĩ An, Bình Dương|3700000001
NCC-PHU-LIEU-SG|Công ty CP Phụ liệu Nội thất Sài Gòn|kinhdoanh@phulieusg.example|028 3822 0202|55 Trường Chinh, Tân Bình, TP. Hồ Chí Minh|0300000002
'
# supplierCode|itemCode,itemCode,...
SUPPLIER_ITEM_ROWS='
NCC-GO-BINHDUONG|NVL-VAN-GO,NVL-THANH-GO,NVL-CHAN-BAN,NVL-MAT-GHE
NCC-PHU-LIEU-SG|NVL-OC-VIT,NVL-KEO,NVL-SON-PU,NVL-THUNG-CARTON
'

# ── đơn mua hàng ─────────────────────────────────────────────────────────────
# poNo|supplierCode|finalState|itemCode:qty:unitPrice;...
#   FULLY_RECEIVED = gửi NCC, nhận đủ, QC hàng mua đạt toàn bộ; CONFIRMED = đã gửi, chờ hàng.
PO_ROWS='
PO-0001|NCC-PHU-LIEU-SG|FULLY_RECEIVED|NVL-OC-VIT:1000:1000;NVL-KEO:5:80000
PO-0002|NCC-GO-BINHDUONG|CONFIRMED|NVL-VAN-GO:20:450000;NVL-THANH-GO:300:35000
'

# ── khách hàng ───────────────────────────────────────────────────────────────
# code|name|contactName|phone|address
CUSTOMER_ROWS='
KH-AN-PHAT|Cửa hàng Nội thất An Phát|Chị Lan|0909 111 222|12 Lê Lợi, Quận 1, TP. Hồ Chí Minh
KH-BIEN-XANH|Khách sạn Biển Xanh|Anh Minh|0236 3888 999|88 Võ Nguyên Giáp, Đà Nẵng
'

# ── giá bán (đồng) ───────────────────────────────────────────────────────────
SALE_PRICE_ROWS='
TP-BAN-AN|3500000
TP-GHE-AN|900000
'

# ── đơn bán hàng ─────────────────────────────────────────────────────────────
# orderNo|customerCode|finalState|dueInDays|itemCode:qty;...   finalState ∈ DRAFT | CONFIRMED
SO_ROWS='
DB-0001|KH-AN-PHAT|CONFIRMED|21|TP-BAN-AN:5;TP-GHE-AN:20
DB-0002|KH-BIEN-XANH|DRAFT|30|TP-GHE-AN:30
'

# ── lệnh sản xuất ────────────────────────────────────────────────────────────
# woNo|itemCode|qty|finalState|outputLot|goodQtyReported
#   CLOSED      : cấp vật tư → báo đủ sản lượng → nhập kho → QC đạt → chốt giá thành → đóng lệnh
#   IN_PROGRESS : cấp vật tư → mới báo goodQtyReported ở công đoạn cuối, chưa nhập kho
WO_ROWS='
LSX-0001|TP-GHE-AN|10|CLOSED|GHE-AN-L001|10
LSX-0002|TP-BAN-AN|5|IN_PROGRESS||2
'
WO_PLANNED_DURATION_DAYS=5

# ── vai trò nghiệp vụ ────────────────────────────────────────────────────────
# code|name|description|PERM_*,PERM_*,...   (vai trò tự định nghĩa, gắn với công ty GOVIET)
# Quyền nền của mọi vai trò: xem tổ chức, vật tư, đơn vị tính, tồn kho.
BASE_PERMS="PERM_ORG_READ,PERM_ITEM_READ,PERM_UOM_READ,PERM_INVENTORY_READ"
ROLE_ROWS="
GIAM_DOC|Giám đốc nhà máy|Xem mọi phân hệ, duyệt phiếu xuất vượt định mức và phiếu nhập thành phẩm, đóng lệnh|$BASE_PERMS,PERM_BOM_READ,PERM_ROUTING_READ,PERM_WORK_CENTER_READ,PERM_SHIFT_READ,PERM_WORK_CALENDAR_READ,PERM_CAPACITY_READ,PERM_PLANNING_READ,PERM_PLANNING_DEMAND_READ,PERM_MRP_READ,PERM_SUPPLIER_READ,PERM_CUSTOMER_READ,PERM_PURCHASE_REQUISITION_READ,PERM_PURCHASE_ORDER_READ,PERM_GOODS_RECEIPT_READ,PERM_PURCHASE_QC_READ,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_CLOSE,PERM_WORK_ORDER_VARIANCE_READ,PERM_MATERIAL_ISSUE_APPROVE,PERM_MATERIAL_RETURN_READ,PERM_PRODUCTION_EXECUTION_READ,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_RECEIPT_APPROVE,PERM_PRODUCTION_QC_READ,PERM_WIP_READ,PERM_COSTING_READ,PERM_SALES_ORDER_READ,PERM_DELIVERY_READ,PERM_SALES_INVOICE_READ,PERM_CUSTOMER_PAYMENT_READ
KE_HOACH|Nhân viên kế hoạch|Định mức, quy trình, chạy MRP, đề xuất cung ứng, lập lệnh sản xuất|$BASE_PERMS,PERM_BOM_READ,PERM_BOM_MANAGE,PERM_ROUTING_READ,PERM_ROUTING_MANAGE,PERM_WORK_CENTER_READ,PERM_SHIFT_READ,PERM_WORK_CALENDAR_READ,PERM_CAPACITY_READ,PERM_PLANNING_READ,PERM_PLANNING_DEMAND_READ,PERM_PLANNING_DEMAND_MANAGE,PERM_MRP_READ,PERM_MRP_RUN,PERM_SUPPLY_SUGGESTION_MANAGE,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_MANAGE,PERM_SALES_ORDER_READ,PERM_PURCHASE_ORDER_READ
THU_KHO|Thủ kho|Nhập hàng mua, cấp và nhận lại vật tư cho lệnh, nhập thành phẩm, chuyển kho, giao hàng|$BASE_PERMS,PERM_INVENTORY_MOVE,PERM_INVENTORY_MANAGE,PERM_PURCHASE_ORDER_READ,PERM_GOODS_RECEIPT_READ,PERM_GOODS_RECEIPT_MANAGE,PERM_GOODS_RECEIPT_POST,PERM_WORK_ORDER_READ,PERM_MATERIAL_RESERVATION_MANAGE,PERM_MATERIAL_ISSUE_MANAGE,PERM_MATERIAL_RETURN_READ,PERM_MATERIAL_RETURN_MANAGE,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_RECEIPT_MANAGE,PERM_SALES_ORDER_READ,PERM_DELIVERY_READ,PERM_DELIVERY_MANAGE,PERM_DELIVERY_POST
MUA_HANG|Nhân viên mua hàng|Nhà cung cấp, yêu cầu mua hàng, đơn mua hàng|$BASE_PERMS,PERM_SUPPLIER_READ,PERM_SUPPLIER_MANAGE,PERM_PURCHASE_REQUISITION_READ,PERM_PURCHASE_REQUISITION_MANAGE,PERM_PURCHASE_ORDER_READ,PERM_PURCHASE_ORDER_MANAGE,PERM_GOODS_RECEIPT_READ,PERM_MRP_READ,PERM_SUPPLY_SUGGESTION_MANAGE
BAN_HANG|Nhân viên bán hàng|Khách hàng, đơn bán hàng, giá bán, hoá đơn, thu tiền|$BASE_PERMS,PERM_CUSTOMER_READ,PERM_CUSTOMER_MANAGE,PERM_SALES_ORDER_READ,PERM_SALES_ORDER_MANAGE,PERM_SALES_PRICE_MANAGE,PERM_DELIVERY_READ,PERM_SALES_INVOICE_READ,PERM_SALES_INVOICE_MANAGE,PERM_SALES_INVOICE_POST,PERM_CUSTOMER_PAYMENT_READ,PERM_CUSTOMER_PAYMENT_MANAGE,PERM_CUSTOMER_PAYMENT_POST
QUAN_DOC|Quản đốc xưởng|Điều hành lệnh sản xuất: giữ chỗ, cấp vật tư, báo sản lượng, duyệt nhập thành phẩm, đóng lệnh|$BASE_PERMS,PERM_BOM_READ,PERM_ROUTING_READ,PERM_WORK_CENTER_READ,PERM_SHIFT_READ,PERM_WORK_CALENDAR_READ,PERM_CAPACITY_READ,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_MANAGE,PERM_WORK_ORDER_EXECUTE,PERM_WORK_ORDER_CLOSE,PERM_WORK_ORDER_VARIANCE_READ,PERM_MATERIAL_RESERVATION_MANAGE,PERM_MATERIAL_ISSUE_MANAGE,PERM_MATERIAL_ISSUE_APPROVE,PERM_MATERIAL_RETURN_READ,PERM_MATERIAL_RETURN_MANAGE,PERM_PRODUCTION_EXECUTION_READ,PERM_PRODUCTION_EXECUTION_MANAGE,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_RECEIPT_MANAGE,PERM_PRODUCTION_RECEIPT_APPROVE,PERM_WIP_READ,PERM_WIP_MANAGE,PERM_COSTING_READ,PERM_PRODUCTION_COST_CALCULATE
CONG_NHAN|Công nhân sản xuất|Xem lệnh và báo sản lượng công đoạn; không có quyền duyệt hay vượt định mức (B37)|$BASE_PERMS,PERM_BOM_READ,PERM_ROUTING_READ,PERM_WORK_ORDER_READ,PERM_WORK_ORDER_EXECUTE,PERM_PRODUCTION_EXECUTION_READ,PERM_PRODUCTION_EXECUTION_MANAGE
KCS|Nhân viên KCS|Kiểm tra chất lượng hàng mua và thành phẩm, quyết định xử lý lô|$BASE_PERMS,PERM_PURCHASE_ORDER_READ,PERM_GOODS_RECEIPT_READ,PERM_PURCHASE_QC_READ,PERM_PURCHASE_QC_MANAGE,PERM_WORK_ORDER_READ,PERM_PRODUCTION_RECEIPT_READ,PERM_PRODUCTION_QC_READ,PERM_QUALITY_DISPOSITION
"

# ── phạm vi và tài khoản ─────────────────────────────────────────────────────
SCOPE_CODE="PV-NM-BINHDUONG"
SCOPE_NAME="Toàn bộ Nhà máy Bình Dương"
# 🔴 Quá hạn là MẤT quyền (B32) — để 365 ngày.
ASSIGNMENT_EXPIRY_DAYS=365

# username|email|roleCode
USER_ROWS='
giamdoc|giamdoc@goviet.example|GIAM_DOC
kehoach|kehoach@goviet.example|KE_HOACH
thukho|thukho@goviet.example|THU_KHO
muahang|muahang@goviet.example|MUA_HANG
banhang|banhang@goviet.example|BAN_HANG
quandoc|quandoc@goviet.example|QUAN_DOC
congnhan|congnhan@goviet.example|CONG_NHAN
kcs|kcs@goviet.example|KCS
'

# Mật khẩu chung của các tài khoản nghiệp vụ (không phải mật khẩu admin).
DEMO_PASSWORD="${DEMO_PASSWORD:-GoViet@2026}"

# Lô thành phẩm verify.sh dùng khi nhập kho trong luồng nghiệm thu.
DEMO_OUTPUT_LOT="BAN-AN-KT01"

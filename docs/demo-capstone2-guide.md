# Bộ dữ liệu demo tiếng Anh — "VietWood Furniture" (`VIETWOOD`)

> Phase `DS-2` (2026-11-27), nhánh `feature/DS-2-en-demo-dataset`. Dịch 1-1 bộ "Nội thất Gỗ Việt" (`GOVIET`,
> phase `DS-1`, nhánh `main`): **cùng cấu trúc, số lượng, định mức, giá, chứng từ** — chỉ đổi mã và tên sang
> tiếng Anh. Bản tài liệu của bộ tiếng Việt: `git show main:docs/demo-capstone2-guide.md`.
> Mọi mã, tên, số lượng nằm ở **`scripts/demo-capstone2/catalogue.sh`** — sửa dữ liệu thì chỉ sửa file đó.
> Script dựng: `seed.sh`. Nghiệm thu: `verify.sh`. Sao lưu / nạp lại: `backup-db.sh` / `restore-db.sh`.

Mục tiêu: **ít bản ghi, tên tiếng Anh tự giải thích, nhìn mã là biết loại**. Thông báo của các script vẫn là
tiếng Việt (công cụ nội bộ, không phải dữ liệu).

| Tiền tố | Nghĩa | Tiền tố | Nghĩa |
|---|---|---|---|
| `FG-` | thành phẩm (finished good) | `WC-` | tổ sản xuất (work center) |
| `SFG-` | bán thành phẩm (semi-finished good) | `RT-` | quy trình công nghệ (routing) |
| `RM-` | nguyên vật liệu (raw material) | `SUP-` / `CUS-` | nhà cung cấp / khách hàng |
| `WH-` | kho | `PO-` / `SO-` / `WO-` / `GRN-` | đơn mua / đơn bán / lệnh sản xuất / phiếu nhận hàng |

Mọi số tiền tính bằng **đồng** (`VND`), giữ nguyên như bộ tiếng Việt.

## 1. Tài khoản đăng nhập

Mật khẩu chung của 8 tài khoản nghiệp vụ: **`VietWood@2026`** (đổi qua biến `DEMO_PASSWORD` khi seed).
Tài khoản `admin` do bootstrap của backend cấp; mật khẩu nằm ở `APP_BOOTSTRAP_ADMIN_PASSWORD` trong `.env`.

| Tài khoản | Vai trò (mã) | Làm được gì | Tương ứng bộ tiếng Việt |
|---|---|---|---|
| `director` | Plant Director (`PLANT_DIRECTOR`) | Xem mọi phân hệ; duyệt phiếu xuất vượt định mức, duyệt phiếu nhập thành phẩm, đóng lệnh | `giamdoc` |
| `planner` | Production Planner (`PRODUCTION_PLANNER`) | Định mức, quy trình, chạy MRP, duyệt đề xuất, lập lệnh sản xuất | `kehoach` |
| `storekeeper` | Storekeeper (`STOREKEEPER`) | Tồn kho (xem / chuyển / điều chỉnh), nhập hàng mua, cấp và nhận lại vật tư, nhập thành phẩm, giao hàng | `thukho` |
| `buyer` | Purchasing Officer (`PURCHASING_OFFICER`) | Nhà cung cấp, yêu cầu mua, đơn mua | `muahang` |
| `sales` | Sales Officer (`SALES_OFFICER`) | Khách hàng, đơn bán, giá bán, hoá đơn, thu tiền | `banhang` |
| `supervisor` | Production Supervisor (`PRODUCTION_SUPERVISOR`) | Điều hành lệnh: giữ chỗ, cấp vật tư, báo sản lượng, duyệt nhập thành phẩm, chốt giá thành, đóng lệnh | `quandoc` |
| `worker` | Production Worker (`PRODUCTION_WORKER`) | Xem lệnh, báo sản lượng công đoạn. **Không** duyệt, **không** vượt định mức (`B37`) | `congnhan` |
| `inspector` | QC Inspector (`QC_INSPECTOR`) | QC hàng mua, QC thành phẩm, quyết định xử lý lô | `kcs` |

- 8 vai trò là vai trò **tự định nghĩa** gắn với công ty `VIETWOOD` (mã cố ý không trùng `ADMIN`/`MANAGER`/`OPERATOR`
  hệ thống). Danh sách `PERM_*` đầy đủ: `ROLE_ROWS` trong `catalogue.sh` — giống hệt bộ tiếng Việt. Mọi vai trò có
  quyền nền `ORG_READ`, `ITEM_READ`, `UOM_READ`, `INVENTORY_READ`.
- Mỗi tài khoản được gán vai trò của mình trong phạm vi `SCOPE-PLANT-BINHDUONG` (kiểu PLANT, gồm nhà máy
  Binh Duong ⇒ phủ cả 5 kho và danh mục cấp công ty). Hạn gán 365 ngày — **quá hạn là mất quyền** (`B32`).
- 🔴 Hạn chế có sẵn (không do bộ dữ liệu): `GET /v1/uoms` và `GET /v1/companies` đòi assignment phạm vi `GLOBAL`,
  chỉ `admin` có ⇒ 8 tài khoản trên nhận **403** ở hai endpoint đó (`module/uom/CLAUDE.md`).

## 2. Bộ dữ liệu có gì

**Tổ chức.** Công ty `VIETWOOD` — VietWood Furniture Co., Ltd.; nhà máy `PLANT-BINHDUONG` — Binh Duong Plant
(Asia/Ho_Chi_Minh). 5 kho: `WH-RM` Raw Materials, `WH-WIP` Work-in-Progress, `WH-FG` Finished Goods,
`WH-QC` Quality Inspection, `WH-SCRAP` Scrap.

**Đơn vị tính.** `PCS` Piece, `SHEET` Sheet, `LTR` Liter, `KG` Kilogram, `SET` Set — seed điền cả `nameEn`
(cột `V100`). UOM là master data toàn cục: mã nào đã có thì `seed.sh` dùng lại, không sửa tên.

**12 vật tư, định mức hai cấp:**

```
FG-DINING-TABLE  Rubberwood Dining Table, 4 Seats    FG-DINING-CHAIR  Rubberwood Dining Chair
├─ 1  SFG-TABLE-TOP  Painted Table Top               ├─ 1    SFG-CHAIR-FRAME  Assembled Chair Frame
│     ├─ 1    RM-WOOD-PANEL  Rubberwood Panel        │       ├─ 6    RM-WOOD-BAR   Rubberwood Bar
│     └─ 0.3  RM-PU-PAINT    Glossy PU Paint (L)     │       ├─ 8    RM-HEX-SCREW  M6 Hex Screw
├─ 4  RM-TABLE-LEG   Turned Wooden Table Leg         │       └─ 0.05 RM-WOOD-GLUE  Wood Glue (kg)
├─ 8  RM-HEX-SCREW   M6 Hex Screw                    ├─ 1    RM-CHAIR-SEAT    Upholstered Chair Seat
└─ 1  RM-CARTON-BOX  Packing Carton Box              ├─ 0.1  RM-PU-PAINT      Glossy PU Paint (L)
                                                     └─ 1    RM-CARTON-BOX    Packing Carton Box
```

Chỉ thành phẩm theo lô. Mỗi vật tư có đúng một thiết lập vật tư–kho (`RM-` ở `WH-RM`, `SFG-` ở `WH-WIP`,
`FG-` ở `WH-FG`).

**Xưởng.** Ca `SHIFT-DAY` 08:00–17:00 nghỉ trưa 12:00–13:00; lịch `CAL-MON-SAT`. 4 tổ: `WC-CUTTING` Wood Cutting
Team, `WC-PAINTING` Sanding and Painting Line, `WC-ASSEMBLY` Assembly Team, `WC-PACKING` Packing Team — mỗi tổ có
đơn giá giờ (nhân công + chung).

| Quy trình | Công đoạn |
|---|---|
| `RT-TABLE-TOP` | Cut panel → Sand and paint |
| `RT-CHAIR-FRAME` | Cut wood bars → Assemble frame |
| `RT-DINING-TABLE` | Attach table legs → Pack |
| `RT-DINING-CHAIR` | Attach seat → Finish painting → Pack |

**Đối tác.** NCC `SUP-BINHDUONG-WOOD` Binh Duong Wood Co., Ltd. (ván, thanh gỗ, chân bàn, mặt ghế) và
`SUP-SAIGON-FITTINGS` Saigon Furniture Fittings JSC (ốc vít, keo, sơn, carton). Khách hàng `CUS-AN-PHAT`
(An Phat Furniture Store) và `CUS-BLUE-SEA` (Blue Sea Hotel). Giá bán: Dining Table 3.500.000, Dining Chair 900.000.

**Chứng từ mẫu:**

| Chứng từ | Trạng thái | Ghi chú |
|---|---|---|
| `PO-0001` Saigon Fittings: 1000 ốc vít, 5 kg keo | `FULLY_RECEIVED` | Phiếu nhận `GRN-0001`, QC hàng mua đạt toàn bộ |
| `PO-0002` Binh Duong Wood: 20 tấm ván, 300 thanh gỗ | `CONFIRMED` | Đang chờ hàng |
| `SO-0001` An Phat: 5 bàn + 20 ghế | `CONFIRMED` | Đã có giá |
| `SO-0002` Blue Sea: 30 ghế | `DRAFT` | |
| `WO-0001` 10 Dining Chair | `CLOSED` | Cấp vật tư → báo sản lượng → nhập lô `CHAIR-L001` → QC đạt → chốt giá thành → đóng |
| `WO-0002` 5 Dining Table | `IN_PROGRESS` | Đã cấp vật tư, công đoạn cuối mới báo 2 bàn, chưa nhập kho |

**Tồn kho sau seed (tóm tắt).** Dining Chair 10 (lô `CHAIR-L001`, từ `WO-0001`); Dining Table 0; Table Top 15;
Chair Frame 30; nguyên vật liệu dư cho khoảng 20 bàn / 80 ghế.

**Cảnh báo trên Dashboard** (cố ý): `RM-CARTON-BOX` (45, dưới tồn an toàn 50), `RM-PU-PAINT` (17, dưới điểm
đặt hàng 20), `FG-DINING-TABLE` (0).

Bộ này **không** có: lượt chạy MRP, yêu cầu mua, phiếu giao, hoá đơn, phiếu thu, chuyển kho, kiểm kê,
hạn dùng lô (nội thất không hết hạn — không cần `set-lot-expiry.sh`). Người trình diễn tự tạo trên giao diện.
Các phiếu nhập xuất kho của lượt seed **có** số tồn trước/sau (`V101`), vì seed chạy trên code đã có cột đó.

## 3. Kịch bản trình diễn gợi ý

1. `sales` tạo đơn bán Dining Table cho `CUS-BLUE-SEA`, xác nhận, nhập giá.
2. `planner` chạy MRP cho dòng nhu cầu đó, kho nhu cầu `WH-FG`. MRP trừ phần `WO-0002` còn đang làm (5 bàn),
   đề xuất **sản xuất** phần còn thiếu, và đề xuất **mua** Packing Carton Box vì đang dưới tồn an toàn.
3. `planner` duyệt đề xuất sản xuất ⇒ lệnh sản xuất; giữ chỗ vật tư; release.
4. `storekeeper` cấp vật tư theo định mức.
5. `worker` báo sản lượng từng công đoạn.
6. `storekeeper` nhập kho thành phẩm ⇒ `supervisor` (hoặc `director`) duyệt ⇒ lô ở trạng thái HOLD.
7. `inspector` cho lô AVAILABLE ⇒ đơn bán được đáp ứng.
8. `supervisor` chốt giá thành và đóng lệnh; `director` xem chênh lệch chi phí.

## 4. Dựng lại bộ dữ liệu

### Cách nhanh — nạp bản sao lưu (không gọi API)

```bash
# Backend phải đang TẮT
./scripts/demo-capstone2/restore-db.sh                    # nạp backups/vietwood-seeded.dump (tiếng Anh)
./scripts/demo-capstone2/restore-db.sh goviet-seeded      # nạp bộ tiếng Việt (DS-1)
# rồi khởi động backend bình thường (không cần cờ bootstrap)
```

| File (trong `scripts/demo-capstone2/backups/`) | Bộ dữ liệu | Schema lúc chụp | Chụp ngày |
|---|---|---|---|
| `vietwood-seeded.dump` | Tiếng Anh `VIETWOOD` (DS-2) | `V101` | 2026-11-27 |
| `goviet-seeded.dump` | Tiếng Việt `GOVIET` (DS-1) | `V96` | 2026-11-20 |

Thư mục `backups/*.dump` bị `.gitignore` — **file chỉ nằm trên máy đã seed**, nên tự giữ một bản ở nơi khác.
Cả hai file đều có tài khoản `admin` với mật khẩu `APP_BOOTSTRAP_ADMIN_PASSWORD` trong `.env` của máy đã seed.
Nạp lên Neon (không có `erp-postgres`):
`pg_restore --no-owner --no-privileges -d "<neon-url>" scripts/demo-capstone2/backups/vietwood-seeded.dump`.

### Cách đầy đủ — seed từ cơ sở dữ liệu trắng

Chạy bằng **Git Bash**.

```bash
# 1. Dừng backend, xoá sạch Postgres + Redis (docker compose down -v && up -d)
./scripts/demo-capstone2/reset-db.sh
# 2. Khởi động backend MỘT LẦN với bootstrap admin bật và rate limit tắt
java -jar target/manufacturing-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev \
     --app.bootstrap.admin.enabled=true --app.rate-limit.enabled=false
#    ...đợi log "Administrator 'admin' provisioned"
# 3. Seed (khoảng 90 giây). Cần SPRINGDOC_API_DOCS_ENABLED=true.
ADMIN_PASSWORD=... ./scripts/demo-capstone2/seed.sh
# 4. Dừng backend, khởi động lại bình thường, rồi chụp lại
./scripts/demo-capstone2/backup-db.sh             # ghi backups/vietwood-seeded.dump
```

`seed.sh` từ chối chạy lần hai khi công ty `VIETWOOD` đã tồn tại. Hỏng giữa chừng ⇒ `reset-db.sh` rồi seed lại,
đừng vá tay. Script ghi id mọi thứ đã tạo vào `demo-capstone2-en-ids.json` (bị `.gitignore`; bộ tiếng Việt dùng
`demo-capstone2-ids.json` nên hai manifest không đè nhau).

Preflight cuối `seed.sh` kiểm: số kho / vật tư / định mức / quy trình / tổ ACTIVE, mỗi vật tư đúng một thiết
lập kho, không tồn âm, Dining Chair = 10, `WO-0001` đã chốt giá thành, `SO-0001` đủ giá, không còn hàng mua chờ QC,
và **cả 8 tài khoản đăng nhập được, thấy đúng nhà máy, mang đúng số quyền của vai trò**.
Kết quả 2026-11-27: 31/31 PASS, 87 giây.

## 5. Nghiệm thu luồng đầy đủ — `verify.sh`

`verify.sh` chạy MRP → đề xuất → lệnh → giữ chỗ → release → xuất → sản lượng → nhập kho → QC → đơn đáp ứng.
Nó **ghi dữ liệu không đảo ngược được**, nên quy trình là: sao lưu → chạy → nạp lại.

```bash
./scripts/demo-capstone2/backup-db.sh             # nếu chưa có vietwood-seeded.dump
# tự tạo + xác nhận một đơn bán FG-DINING-TABLE lớn hơn 5 bàn (vd SO-TEST, 10 bàn)
ALLOW_DESTRUCTIVE=1 ADMIN_PASSWORD=... SALES_ORDER_NO=SO-TEST ./scripts/demo-capstone2/verify.sh
# dừng backend
./scripts/demo-capstone2/restore-db.sh
```

Đơn phải **lớn hơn 5 bàn**: MRP trừ phần `WO-0002` còn đang làm, đơn nhỏ hơn thì nhu cầu ròng bằng 0 và
không có gì để sản xuất. Với đơn 10 bàn: net 5, lệnh 5 bàn, xuất 70 đơn vị vật tư, đơn bán `PARTIALLY_FULFILLED`
(phần còn lại trông vào `WO-0002`, lệnh này không nối với đơn). `verify.sh` trên nhánh này đọc manifest tiếng Anh;
muốn nghiệm thu bộ tiếng Việt thì chạy bản `verify.sh` của nhánh `main`.

## 6. Ghi chú kỹ thuật (đã gặp khi dựng, đừng "sửa" ngược)

- **Thành phẩm không có tồn đầu kỳ.** Lệnh chỉ chốt được giá thành khi kho đầu ra **chưa có tồn của chính sản
  phẩm đó** lúc release; có tồn ⇒ `finalize-cost-and-close` trả `VALUATION_UNRECONCILED` / `POOL_OPENING_STOCK`
  (`ProductionCostCalculator`). Vì thế 10 Dining Chair trong kho đến từ `WO-0001`, không phải từ tồn đầu kỳ.
- **Thiết lập vật tư–kho gửi cả ba trường lead time** (`leadTimeDays`, `purchaseLeadTimeDays`,
  `manufacturingLeadTimeDays`). Nhánh `RV-2` (schema `V99`) đổi hợp đồng sang hai lead time bắt buộc; backend bỏ qua
  trường lạ (`fail-on-unknown-properties: false`) nên một script chạy được trên cả hai bản.
- **Bản sao lưu gắn với phiên bản schema.** `vietwood-seeded.dump` chụp trên `V101` ⇒ chỉ nạp cho code có đủ
  `V100`/`V101` (`main` từ `FX-1126`); nạp vào code cũ hơn thì Flyway báo migration lạ và server không lên.
  `goviet-seeded.dump` (`V96`) nạp được cho code mới hơn — Flyway tự nâng lên.
- **`reset-db.sh` làm container `erp-mailpit` hỏng** (nó thuộc profile `mail`, không bị `down` xoá nhưng mất network).
  Sau khi reset, chạy `docker compose --profile mail up -d --force-recreate mailpit`.
- `item.unit` phải là mã UOM đang ACTIVE (`ItemService.requireActiveUom`) — nên đơn vị là `PCS`, không phải "Piece".
- Python trên Windows in ra bằng cp1252: chuỗi JSON in từ `python -c` phải để `ensure_ascii` mặc định.

# Bộ dữ liệu demo — "Nội thất Gỗ Việt" (`GOVIET`)

> Thay hẳn bộ `D26-`/`DEMO-` (xe đạp, 40 vật tư, tên tiếng Anh) từ phase `DS-1` (2026-11-20).
> Mọi mã, tên, số lượng nằm ở **`scripts/demo-capstone2/catalogue.sh`** — sửa dữ liệu thì chỉ sửa file đó.
> Script dựng: `seed.sh`. Nghiệm thu: `verify.sh`. Sao lưu / nạp lại: `backup-db.sh` / `restore-db.sh`.
> Bản tài liệu của bộ cũ: `git show acbdd59:docs/demo-capstone2-guide.md`.

Mục tiêu của bộ này: **ít bản ghi, tên tiếng Việt tự giải thích, nhìn mã là biết loại**.

| Tiền tố | Nghĩa | Tiền tố | Nghĩa |
|---|---|---|---|
| `TP-` | thành phẩm | `TO-` | tổ sản xuất |
| `BTP-` | bán thành phẩm | `QT-` | quy trình công nghệ |
| `NVL-` | nguyên vật liệu | `NCC-` / `KH-` | nhà cung cấp / khách hàng |
| `KHO-` | kho | `PO-` / `DB-` / `LSX-` | đơn mua / đơn bán / lệnh sản xuất |

Mọi số tiền tính bằng **đồng**.

## 1. Tài khoản đăng nhập

Mật khẩu chung của 8 tài khoản nghiệp vụ: **`GoViet@2026`** (đổi qua biến `DEMO_PASSWORD` khi seed).
Tài khoản `admin` do bootstrap của backend cấp; mật khẩu nằm ở `APP_BOOTSTRAP_ADMIN_PASSWORD` trong `.env`.

| Tài khoản | Vai trò (mã) | Làm được gì |
|---|---|---|
| `giamdoc` | Giám đốc nhà máy (`GIAM_DOC`) | Xem mọi phân hệ; duyệt phiếu xuất vượt định mức, duyệt phiếu nhập thành phẩm, đóng lệnh |
| `kehoach` | Nhân viên kế hoạch (`KE_HOACH`) | Định mức, quy trình, chạy MRP, duyệt đề xuất, lập lệnh sản xuất |
| `thukho` | Thủ kho (`THU_KHO`) | Tồn kho (xem / chuyển / điều chỉnh), nhập hàng mua, cấp và nhận lại vật tư, nhập thành phẩm, giao hàng |
| `muahang` | Nhân viên mua hàng (`MUA_HANG`) | Nhà cung cấp, yêu cầu mua, đơn mua |
| `banhang` | Nhân viên bán hàng (`BAN_HANG`) | Khách hàng, đơn bán, giá bán, hoá đơn, thu tiền |
| `quandoc` | Quản đốc xưởng (`QUAN_DOC`) | Điều hành lệnh: giữ chỗ, cấp vật tư, báo sản lượng, duyệt nhập thành phẩm, chốt giá thành, đóng lệnh |
| `congnhan` | Công nhân sản xuất (`CONG_NHAN`) | Xem lệnh, báo sản lượng công đoạn. **Không** duyệt, **không** vượt định mức (`B37`) |
| `kcs` | Nhân viên KCS (`KCS`) | QC hàng mua, QC thành phẩm, quyết định xử lý lô |

- 8 vai trò là vai trò **tự định nghĩa** gắn với công ty `GOVIET` (không dùng `MANAGER`/`OPERATOR` hệ thống).
  Danh sách `PERM_*` đầy đủ của từng vai trò: `ROLE_ROWS` trong `catalogue.sh`. Mọi vai trò có quyền nền
  `ORG_READ`, `ITEM_READ`, `UOM_READ`, `INVENTORY_READ`.
- Mỗi tài khoản được gán vai trò của mình trong phạm vi `PV-NM-BINHDUONG` (kiểu PLANT, gồm nhà máy
  Bình Dương ⇒ phủ cả 5 kho và danh mục cấp công ty). Hạn gán 365 ngày — **quá hạn là mất quyền** (`B32`).
- Đã kiểm chứng: `congnhan` tạo phiếu nhập thành phẩm ⇒ 403; `thukho` tạo đơn bán ⇒ 403; `thukho` xem tồn ⇒ 200.

## 2. Bộ dữ liệu có gì

**Tổ chức.** Công ty `GOVIET` — Công ty TNHH Nội Thất Gỗ Việt; nhà máy `NM-BINHDUONG` — Nhà máy Bình Dương
(Asia/Ho_Chi_Minh). 5 kho: `KHO-NVL` nguyên vật liệu, `KHO-BTP` bán thành phẩm, `KHO-TP` thành phẩm,
`KHO-QC` chờ kiểm tra chất lượng, `KHO-PHE-PHAM` phế phẩm.

**Đơn vị tính.** `CAI` Cái, `TAM` Tấm, `LIT` Lít, `KG` Kilôgam, `BO` Bộ.

**12 vật tư, định mức hai cấp:**

```
TP-BAN-AN  Bàn ăn gỗ cao su 4 chỗ          TP-GHE-AN  Ghế ăn gỗ cao su
├─ 1  BTP-MAT-BAN  Mặt bàn đã sơn           ├─ 1    BTP-KHUNG-GHE  Khung ghế đã lắp
│     ├─ 1    NVL-VAN-GO  Ván gỗ (tấm)       │       ├─ 6    NVL-THANH-GO  Thanh gỗ
│     └─ 0,3  NVL-SON-PU  Sơn PU (lít)       │       ├─ 8    NVL-OC-VIT    Ốc vít M6
├─ 4  NVL-CHAN-BAN  Chân bàn                 │       └─ 0,05 NVL-KEO       Keo dán gỗ (kg)
├─ 8  NVL-OC-VIT    Ốc vít M6                ├─ 1    NVL-MAT-GHE   Mặt ngồi bọc nệm
└─ 1  NVL-THUNG-CARTON                       ├─ 0,1  NVL-SON-PU    Sơn PU (lít)
                                             └─ 1    NVL-THUNG-CARTON
```

Chỉ thành phẩm theo lô. Mỗi vật tư có đúng một thiết lập vật tư–kho (NVL ở `KHO-NVL`, BTP ở `KHO-BTP`, TP ở `KHO-TP`).

**Xưởng.** Ca `CA-HANH-CHINH` 08:00–17:00 nghỉ trưa 12:00–13:00; lịch `LICH-T2-T7`. 4 tổ: `TO-CAT` cắt gỗ,
`TO-SON` chà nhám và sơn, `TO-LAP-RAP` lắp ráp, `TO-DONG-GOI` đóng gói — mỗi tổ có đơn giá giờ (nhân công + chung).

| Quy trình | Công đoạn |
|---|---|
| `QT-MAT-BAN` | Cắt ván → Chà nhám và sơn |
| `QT-KHUNG-GHE` | Cắt thanh gỗ → Lắp khung |
| `QT-BAN-AN` | Lắp chân bàn → Đóng gói |
| `QT-GHE-AN` | Lắp mặt ngồi → Sơn hoàn thiện → Đóng gói |

**Đối tác.** NCC `NCC-GO-BINHDUONG` (ván, thanh gỗ, chân bàn, mặt ghế) và `NCC-PHU-LIEU-SG` (ốc vít, keo,
sơn, carton). Khách hàng `KH-AN-PHAT` (Cửa hàng Nội thất An Phát) và `KH-BIEN-XANH` (Khách sạn Biển Xanh).
Giá bán: Bàn ăn 3.500.000, Ghế ăn 900.000.

**Chứng từ mẫu:**

| Chứng từ | Trạng thái | Ghi chú |
|---|---|---|
| `PO-0001` NCC Phụ liệu: 1000 ốc vít, 5 kg keo | `FULLY_RECEIVED` | Phiếu nhận `PN-0001`, QC hàng mua đạt toàn bộ |
| `PO-0002` NCC Gỗ: 20 tấm ván, 300 thanh gỗ | `CONFIRMED` | Đang chờ hàng |
| `DB-0001` An Phát: 5 bàn + 20 ghế | `CONFIRMED` | Đã có giá |
| `DB-0002` Biển Xanh: 30 ghế | `DRAFT` | |
| `LSX-0001` 10 Ghế ăn | `CLOSED` | Cấp vật tư → báo sản lượng → nhập lô `GHE-AN-L001` → QC đạt → chốt giá thành → đóng |
| `LSX-0002` 5 Bàn ăn | `IN_PROGRESS` | Đã cấp vật tư, công đoạn cuối mới báo 2 bàn, chưa nhập kho |

**Tồn kho sau seed (tóm tắt).** Ghế ăn 10 (lô `GHE-AN-L001`, từ `LSX-0001`); Bàn ăn 0; Mặt bàn 15; Khung ghế 30;
NVL dư cho khoảng 20 bàn / 80 ghế.

**Cảnh báo trên Dashboard** (cố ý): `NVL-THUNG-CARTON` (45, dưới tồn an toàn 50), `NVL-SON-PU` (17, dưới điểm
đặt hàng 20), `TP-BAN-AN` (0).

Bộ này **không** có: lượt chạy MRP, yêu cầu mua, phiếu giao, hoá đơn, phiếu thu, chuyển kho, kiểm kê,
hạn dùng lô (nội thất không hết hạn — không cần `set-lot-expiry.sh`). Người trình diễn tự tạo trên giao diện.

## 3. Kịch bản trình diễn gợi ý

1. `banhang` tạo đơn bán Bàn ăn cho `KH-BIEN-XANH`, xác nhận, nhập giá.
2. `kehoach` chạy MRP cho dòng nhu cầu đó, kho nhu cầu `KHO-TP`. MRP trừ phần `LSX-0002` còn đang làm (5 bàn),
   đề xuất **sản xuất** phần còn thiếu, và đề xuất **mua** Thùng carton vì đang dưới tồn an toàn.
3. `kehoach` duyệt đề xuất sản xuất ⇒ lệnh sản xuất; giữ chỗ vật tư; release.
4. `thukho` cấp vật tư theo định mức.
5. `congnhan` báo sản lượng từng công đoạn.
6. `thukho` nhập kho thành phẩm ⇒ `quandoc` (hoặc `giamdoc`) duyệt ⇒ lô ở trạng thái HOLD.
7. `kcs` cho lô AVAILABLE ⇒ đơn bán được đáp ứng.
8. `quandoc` chốt giá thành và đóng lệnh; `giamdoc` xem chênh lệch chi phí.

## 4. Dựng lại bộ dữ liệu

### Cách nhanh — nạp bản sao lưu (không gọi API)

```bash
# Backend phải đang TẮT
./scripts/demo-capstone2/restore-db.sh            # nạp backups/goviet-seeded.dump
# rồi khởi động backend bình thường (không cần cờ bootstrap)
```

`scripts/demo-capstone2/backups/goviet-seeded.dump` được chụp ngay sau lượt seed DS-1 (2026-11-20).
Thư mục `backups/*.dump` bị `.gitignore` — file chỉ nằm trên máy đã seed. `before-DS-1-2026-11-20.dump` là
cơ sở dữ liệu cũ (bộ `D26-`) trước khi xoá.

### Cách đầy đủ — seed từ cơ sở dữ liệu trắng

Chạy bằng **Git Bash** (PowerShell làm hỏng tiếng Việt).

```bash
# 1. Dừng backend, xoá sạch Postgres + Redis (docker compose down -v && up -d)
./scripts/demo-capstone2/reset-db.sh
# 2. Khởi động backend MỘT LẦN với bootstrap admin bật và rate limit tắt
java -jar target/manufacturing-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev \
     --app.bootstrap.admin.enabled=true --app.rate-limit.enabled=false
#    ...đợi log "Administrator 'admin' provisioned"
# 3. Seed (khoảng 100 giây). Cần SPRINGDOC_API_DOCS_ENABLED=true.
ADMIN_PASSWORD=... ./scripts/demo-capstone2/seed.sh
# 4. Dừng backend, khởi động lại bình thường, rồi chụp lại
./scripts/demo-capstone2/backup-db.sh             # ghi backups/goviet-seeded.dump
```

`seed.sh` từ chối chạy lần hai khi công ty `GOVIET` đã tồn tại. Hỏng giữa chừng ⇒ `reset-db.sh` rồi seed lại,
đừng vá tay. Script ghi id mọi thứ đã tạo vào `demo-capstone2-ids.json` (bị `.gitignore`).

Preflight cuối `seed.sh` kiểm: số kho / vật tư / định mức / quy trình / tổ ACTIVE, mỗi vật tư đúng một thiết
lập kho, không tồn âm, Ghế ăn = 10, `LSX-0001` đã chốt giá thành, `DB-0001` đủ giá, không còn hàng mua chờ QC,
và **cả 8 tài khoản đăng nhập được, thấy đúng nhà máy, mang đúng số quyền của vai trò**.

## 5. Nghiệm thu luồng đầy đủ — `verify.sh`

`verify.sh` chạy MRP → đề xuất → lệnh → giữ chỗ → release → xuất → sản lượng → nhập kho → QC → đơn đáp ứng.
Nó **ghi dữ liệu không đảo ngược được**, nên quy trình là: sao lưu → chạy → nạp lại.

```bash
./scripts/demo-capstone2/backup-db.sh             # nếu chưa có goviet-seeded.dump
# tự tạo + xác nhận một đơn bán TP-BAN-AN lớn hơn 5 bàn (vd DB-KIEMTRA, 10 bàn)
ALLOW_DESTRUCTIVE=1 ADMIN_PASSWORD=... SALES_ORDER_NO=DB-KIEMTRA ./scripts/demo-capstone2/verify.sh
# dừng backend
./scripts/demo-capstone2/restore-db.sh
```

Đơn phải **lớn hơn 5 bàn**: MRP trừ phần `LSX-0002` còn đang làm, đơn nhỏ hơn thì nhu cầu ròng bằng 0 và
không có gì để sản xuất. Với đơn 10 bàn: net 5, lệnh 5 bàn, xuất 70 đơn vị vật tư, đơn bán `PARTIALLY_FULFILLED`
(phần còn lại trông vào `LSX-0002`, lệnh này không nối với đơn). Kết quả 2026-11-20: đạt toàn bộ.

## 6. Ghi chú kỹ thuật (đã gặp khi dựng, đừng "sửa" ngược)

- **Thành phẩm không có tồn đầu kỳ.** Lệnh chỉ chốt được giá thành khi kho đầu ra **chưa có tồn của chính sản
  phẩm đó** lúc release; có tồn ⇒ `finalize-cost-and-close` trả `VALUATION_UNRECONCILED` / `POOL_OPENING_STOCK`
  (`ProductionCostCalculator`). Vì thế 10 Ghế ăn trong kho đến từ `LSX-0001`, không phải từ tồn đầu kỳ.
- **Thiết lập vật tư–kho gửi cả ba trường lead time** (`leadTimeDays`, `purchaseLeadTimeDays`,
  `manufacturingLeadTimeDays`). Nhánh `RV-2` (schema `V99`) đổi hợp đồng sang hai lead time bắt buộc; backend bỏ qua
  trường lạ (`fail-on-unknown-properties: false`) nên một script chạy được trên cả hai bản.
- **Bản sao lưu gắn với phiên bản schema.** `goviet-seeded.dump` chụp trên schema `V96` (nhánh này). Bản chụp trên
  `V99` đổi tên `goviet-seeded-v99.dump`. Nạp dump `V99` rồi chạy code `V96` ⇒ Hibernate báo
  `Schema-validation: missing column [lead_time_days]` và server không lên. Dump `V96` nạp được cho cả hai nhánh
  (Flyway tự nâng lên `V99`).
- **`reset-db.sh` làm container `erp-mailpit` hỏng** (nó thuộc profile `mail`, không bị `down` xoá nhưng mất network).
  Sau khi reset, chạy `docker compose --profile mail up -d --force-recreate mailpit`.
- `item.unit` phải là mã UOM đang ACTIVE (`ItemService.requireActiveUom`) — nên đơn vị là `CAI`, không phải "Cái".
- Python trên Windows in ra bằng cp1252: chuỗi JSON in từ `python -c` phải để `ensure_ascii` mặc định.

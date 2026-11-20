# DS-1 — Bộ dữ liệu demo "Nội thất Gỗ Việt" thay bộ `D26-`/`DEMO-` (2026-11-20)

## Bối cảnh

Bộ demo cũ (`scripts/demo-capstone2/`, namespace `D26-`/`DEMO-`) khó theo dõi: 40 vật tư xe đạp, 9 BOM,
9 quy trình, 8 tổ, tên tiếng Anh, chứng từ ở mọi trạng thái, hai công ty chung một DB. User yêu cầu xoá DB
local và seed một bộ tiếng Việt, ít bản ghi, tên dễ hiểu, có vai trò nghiệp vụ chính, và thay hẳn bộ cũ.

## Đã làm

- `catalogue.sh` viết lại: công ty `GOVIET`, nhà máy `NM-BINHDUONG`, 5 kho, 5 UOM, 12 vật tư (2 TP, 2 BTP,
  8 NVL), 4 BOM hai cấp, 4 quy trình, 1 ca, 1 lịch, 4 tổ, 2 NCC, 2 KH, 2 PO, 2 đơn bán, 2 lệnh sản xuất,
  **8 vai trò tự định nghĩa** (`ROLE_ROWS`) + 8 tài khoản. Chi tiết: `docs/demo-capstone2-guide.md`.
- `seed.sh` gọn lại (1339 → 767 dòng): bỏ `PROFILE` sample/demo và vòng thay namespace; bước 2 tạo vai trò
  công ty + gán quyền theo mã (`GET /access/v1/permissions`, dừng nếu mã sai); bỏ MRP, PR, phiếu giao, hoá
  đơn, thu tiền, chuyển kho, kiểm kê, lô hết hạn; preflight thêm kiểm tra số quyền của từng tài khoản qua `/auth/v1/me`.
- `verify.sh`: mã mới, khẳng định tính theo số thực (net của MRP), chỉ xét đề xuất MAKE.
- `backup-db.sh` / `restore-db.sh`: tên mặc định `goviet-seeded`.
- Không đổi code Java, migration, endpoint ⇒ không đụng `docs/api-guide-for-frontend.md`, không chạy `mvn`.

## Nghiệm thu (2026-11-20, DB local Docker)

| Bước | Kết quả |
|---|---|
| Sao lưu DB cũ | `backups/before-DS-1-2026-11-20.dump` (1,3 MB) |
| `reset-db.sh` → bootstrap admin → `seed.sh` | exit 0, ~98 giây, preflight PASS toàn bộ (PF-01…PF-14, gồm 8 tài khoản × đăng nhập + số quyền) |
| RBAC thủ công | `congnhan` tạo phiếu nhập TP ⇒ 403, `congnhan` sửa tồn ⇒ 403, `thukho` tạo đơn bán ⇒ 403, `thukho` xem tồn ⇒ 200 |
| Dashboard | 12 vật tư; cảnh báo `NVL-THUNG-CARTON` 45, `NVL-SON-PU` 17, `TP-BAN-AN` 0 |
| Sao lưu bộ mới | `backups/goviet-seeded.dump` (684 KB) |
| `verify.sh` (đơn thử 10 bàn) | PASS toàn bộ: net 5, lệnh 5 bàn, xuất 70, lô HOLD → AVAILABLE, đơn `PARTIALLY_FULFILLED`. Sau đó `restore-db.sh` về bản sạch |

## Sự cố gặp khi dựng (đã xử lý trong script)

1. **Jar local build từ `feature/RV-2-master-data`** (schema `V99`), không phải nhánh này (`V96`). RV-2 bắt
   buộc `purchaseLeadTimeDays` + `manufacturingLeadTimeDays` ở thiết lập vật tư–kho ⇒ script gửi cả ba trường
   lead time. **Hệ quả:** DB lên `V99` trong khi IntelliJ chạy code `V96` ⇒ `missing column [lead_time_days]`, server
   không lên. Xử lý cùng ngày: đổi tên bản sao lưu thành `goviet-seeded-v99.dump`, `mvn clean package`, `reset-db.sh`,
   seed lại trên jar `V96` (30/30 PF PASS, 113 giây), chụp `goviet-seeded.dump` mới (schema `V96`).
2. `finalize-cost-and-close` ⇒ `VALUATION_UNRECONCILED / POOL_OPENING_STOCK` khi kho đầu ra có tồn đầu kỳ của
   chính sản phẩm lúc release ⇒ bỏ tồn đầu kỳ thành phẩm; 10 Ghế ăn đến từ `LSX-0001`.
3. `python -c ... ensure_ascii=False` in tiếng Việt qua cp1252 ⇒ `UnicodeEncodeError` ⇒ để mặc định.
4. `reset-db.sh` (`docker compose down -v`) xoá network mà container `erp-mailpit` (profile `mail`) đang trỏ tới ⇒
   `failed to set up container networking`. Sửa bằng `docker compose --profile mail up -d --force-recreate mailpit`.
5. Docker Desktop 4.43.1 không khởi động: socket cũ `%LOCALAPPDATA%\Docker\run\dockerInference` không xoá được
   ⇒ đổi tên thư mục `run` thành `run.stale-<thời điểm>`, Docker tạo lại thư mục mới.

## Hệ quả / lưu ý

- `*.dump` bị `.gitignore`: bản sao lưu chỉ nằm trên máy đã seed.
- Bộ `D26-`/`DEMO-` không còn script dựng; tài liệu cũ xem `git show acbdd59:docs/demo-capstone2-guide.md`.
  Các bản ghi phase cũ nhắc `D26-` là lịch sử, không sửa.
- `qa-bootstrap.sh` / `qa-accounts.sh` (bộ QA riêng) và `scripts/demo/` (VIETBIKE) không đổi.

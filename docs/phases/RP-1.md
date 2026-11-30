# RP-1 — Bằng chứng kiểm quyền API và hiệu năng cho báo cáo Capstone 3 (2026-11-30)

## Bối cảnh

`CAPSTONE3_REPORT_FIX_PLAN.md` giao cho BE hai mục cần số liệu thật: S2.9a (kiểm phân quyền ở tầng API bằng
8 tài khoản demo) và S2.5a (đo hiệu năng phía server). Việc này không đổi code, migration hay API.

## Đã làm

- `scripts/report-capstone3/evalkit.py`: phần dùng chung. Gồm đăng nhập, gọi API có đo giờ, tra id bằng SQL
  chỉ đọc, đọc vai trò từ `scripts/demo-capstone2/catalogue.sh`, ghi `environment.md` (commit, SHA-256 jar,
  máy, PostgreSQL, migration, cỡ dữ liệu).
- `authz_matrix.py`: 8 tài khoản × 24 thao tác (11 đọc, 13 ghi).
  - Kỳ vọng suy ra từ quyền của vai trò và biểu thức `@PreAuthorize` của endpoint.
  - Thao tác ghi nhắm vào chứng từ ở trạng thái cuối hoặc id không tồn tại.
  - Script so số dòng 13 bảng và trạng thái, phiên bản chứng từ trước và sau khi chạy.
- `perf.py`: 5 thao tác — chạy MRP, chi tiết lượt MRP, danh sách lệnh, chi tiết đơn bán, ghi sổ phiếu giao.
  Làm nóng trước khi đo, báo trung vị, p90, min, max.
- `scripts/report-capstone3/README.md`: cách dựng database đo `manufacturing_erp_eval` từ
  `vietwood-seeded.dump`, cách chạy backend ở cổng 18080 và cách chạy lại hai script.

## Kết quả (commit `2048cf4`, bộ VietWood V101)

- Kiểm quyền: **192/192 ô khớp kỳ vọng**, số liệu không đổi.
  - 145 lời gọi của tài khoản không có quyền nhận `403 PERMISSION_DENIED`.
  - 47 lời gọi của tài khoản có quyền đi qua được lớp phân quyền.
- Hiệu năng (trung vị): chạy MRP 102 ms · chi tiết lượt MRP 32 ms · danh sách lệnh 43 ms · chi tiết đơn bán
  39 ms · ghi sổ phiếu giao 53 ms.
  - Đo trên một máy, một người dùng, dữ liệu nhỏ (12 vật tư); không phải phép thử tải.
- Bằng chứng: `docs/reports/evidence/2026-11-30/{authz,perf}/`.

## Hệ quả cần biết

- `400` của vai trò có quyền vẫn tính là đã qua lớp phân quyền khi cùng body đó, vai trò khác nhận `403`:
  body đã qua `@Valid` của controller, nên `400` này do service trả về (W12 nguồn hàng, W13 dòng giao).
- `planner` gọi được đường đóng lệnh cũ `POST /work-orders/{id}/close` (`PERM_WORK_ORDER_MANAGE`). Lệnh có cơ
  sở chi phí bị chặn ở đây bằng `409 CLOSE_BLOCKED` (`B262`) nên không đóng tắt được. Cần nêu khi trình bày
  ma trận.
- Chưa có ô cho lập phiếu thu: bộ VietWood chưa có hoá đơn để gắn vào.
- Hai script đều ghi dữ liệu, nên chỉ chạy khi có `ALLOW_WRITES=1`, và từ chối chạy nếu
  `EVAL_DB=manufacturing_erp`.

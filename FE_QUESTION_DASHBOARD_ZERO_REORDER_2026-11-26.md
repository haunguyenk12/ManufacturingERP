# Xác nhận cảnh báo đặt hàng khi ngưỡng bằng 0

## §0 — Kết luận trong 3 dòng

- **Vấn đề** · Ba dòng có khả dụng, an toàn, ROP và lượng bổ sung bằng 0 vẫn hiện Cần đặt hàng.
- **Ảnh hưởng** · Dashboard tồn kho theo Plant cho người xem kho trong log ngày 26/11.
- **Mức ưu tiên** · P2 · Bảng vẫn mở được, người dùng khó phân biệt cảnh báo tồn thấp và cần đặt hàng.

## §1 — Phạm vi

**Bản v1** · Ngày dự kiến gửi 26/11/2026 · Đối chiếu mã FE tại phiên rà soát 26/11. Chưa xác định commit/build của môi trường chụp ảnh.

**Trong phạm vi** · `GET /api/v1/reports/inventory-dashboard` với `scopeType=PLANT`. Đối chiếu `lowStockCount`, `reorderNeededCount`, `shortageSummary`, `topLowStockLines[].status/availableQuantity/safetyStock/reorderPoint/shortageQuantity`.

**Ngoài phạm vi** · Công thức MRP, tự tạo đề nghị mua, chỉnh thông số kho và số lượng giữ chỗ.

## §2 — Bằng chứng tái hiện

| Bằng chứng | Hiện có |
| --- | --- |
| Request thật (method, URL, headers, body) | Không có. Endpoint trong file dùng để đối chiếu. |
| Response thật (HTTP, envelope và body) | Không có. |
| `X-Trace-Id` của response | Không có. Mã trên UI, nếu có, cần phân biệt với header của lượt GET đang kiểm. |
| Môi trường, giờ cụ thể, bản FE/BE | Log ngày 26/11/2026. Chưa có metadata của lượt gọi và chưa xác minh build BE đang chạy. |
| Bản ghi | `TP-BAN-AN`/`KHO-TP`, `TP-GHE-AN`/`TP-G-P`, `TP-GHE-AN`/`TP-UI2-2411-A` theo ảnh. Chưa có UUID Plant, Item và Warehouse. |

**Đã quan sát** · KPI Dòng tồn kho thấp = 0. Ảnh hiện ba dòng `0/0/0` với badge Cần đặt hàng; carton `73/50/80`, bổ sung 7 và sơn `19.3/10/20`, bổ sung 0.7. FE lấy trạng thái và KPI từ các trường riêng trong aggregate.

**Mong đợi** · Có quy tắc xác định cảnh báo tại ngưỡng 0 và phân biệt rõ hai loại dòng trên Dashboard.

**Thực tế** · Ảnh có badge và số nêu trên. Chưa có payload để xem giá trị chính xác, cấu hình và count cùng lượt.

## §3 — Đầu ra mong đợi

Chỉ cần xác nhận. Nếu ngưỡng 0 tắt cảnh báo, đề xuất ca đối chứng dưới đây. Số là ví dụ kiểm hợp đồng, chưa chạy.

| # | Kết quả để đối chiếu | Endpoint | Chặn FE? |
| --- | --- | --- | --- |
| 1 | `available=0, safety=0, reorder=0` không tạo cảnh báo theo ngưỡng nếu cả hai ngưỡng đang tắt. | GET Dashboard | Có, cách trình bày dòng 0 |
| 2 | `ROP > 0` và `available = ROP` vẫn có thể cảnh báo khi quy tắc là `available <= ROP`. Nếu `shortageQuantity` là khoảng cách tới ROP thì `max(0, ROP - available)`, ví dụ carton `80-73=7` và biên `80-80=0`. | GET Dashboard | Có, nhãn lượng bổ sung |
| 3 | Hai KPI dùng đúng từng count theo Item+Warehouse trong toàn scope; danh sách giới hạn 5 dòng có thể chứa hai loại cảnh báo. | GET Dashboard | Có, nhãn KPI |

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | `code` | FE sẽ hiển thị |
| --- | --- | --- | --- |
| Scope ngoài quyền | 403 | `PERMISSION_DENIED` (OpenAPI lưu trữ) | Báo không có quyền |
| Scope không tồn tại | 404 | `ENTITY_NOT_FOUND` (OpenAPI lưu trữ) | Báo scope không khả dụng |

Giữ envelope hiện hành `{ code, result, message, errors }`.

## §5 — Cần BE xác nhận

**Các mục dưới đây không cần code, chỉ cần trả lời.**

1. `reorderPoint=0` có tắt quy tắc đặt hàng với Item+Warehouse khi không đặt ngưỡng dương? FE nghiêng về Có vì không có lượng mục tiêu cần bù. **CHẶN** cách hiện dòng 0.
2. Với ROP dương, có cảnh báo tại đúng ROP? FE nghiêng về Có theo mô tả bảng dùng điều kiện bằng hoặc dưới ngưỡng. **CHẶN** cách trình bày biên ngưỡng.
3. Hai count có đếm hai nhóm loại trừ nhau theo cùng snapshot và danh sách có thể gồm cả hai? FE nghiêng về Có vì payload tách `lowStockCount` và `reorderNeededCount`. **CHẶN** nhãn KPI.
4. `shortageQuantity` của `REORDER_NEEDED` là khoảng cách đến ROP? FE nghiêng về Có theo hai giá trị 7 và 0.7 trong ảnh. **CHẶN** nhãn cột lượng bổ sung.

## §6 — FE đã tự xử lý

FE đọc các count, trạng thái và số lượng authoritative từ cùng response. FE chưa tự lọc dòng 0 hoặc tính lại KPI từ năm dòng xem trước.

## §7 — Tham chiếu

`Lỗi 2611.pdf`, mục 3. `BE_OPENAPI_2026-10-28.json`, aggregate theo Item+Warehouse và giới hạn dòng xem trước.

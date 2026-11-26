# Bổ sung tên tiếng Việt và tiếng Anh cho đơn vị tính

## §0 — Kết luận trong 3 dòng

- **Vấn đề** · Master đơn vị chỉ có một tên lưu được. UI cần nhập, sửa và đọc lại tên VI/EN độc lập.
- **Ảnh hưởng** · Danh mục Đơn vị tính và nhãn đơn vị trên Dashboard tại môi trường demo/kiểm thử.
- **Mức ưu tiên** · P2 · Màn hình vẫn thao tác được, tên thiếu nghĩa khi đổi ngôn ngữ.

## §1 — Phạm vi

**Bản v1** · Ngày dự kiến gửi 26/11/2026 · Đối chiếu mã FE tại phiên rà soát 26/11. Chưa xác định commit/build của môi trường chụp ảnh.

**Trong phạm vi** · GET/POST `/api/v1/uoms`, GET/PATCH `/api/v1/uoms/{uomId}`, bản ghi cũ và trường `uomCode` trên Dashboard.

**Ngoài phạm vi** · Bản dịch mô tả, đổi mã UOM, quản lý tỷ lệ quy đổi, hoặc đổi dữ liệu chứng từ lịch sử.

## §2 — Bằng chứng tái hiện

| Bằng chứng | Hiện có |
| --- | --- |
| Request thật (method, URL, headers, body) | Không có. Endpoint trong file dùng để đối chiếu. |
| Response thật (HTTP, envelope và body) | Không có. |
| `X-Trace-Id` của response | Không có. Mã trên UI, nếu có, cần phân biệt với header của lượt GET đang kiểm. |
| Môi trường, giờ cụ thể, bản FE/BE | Log ngày 26/11/2026. Chưa có metadata của lượt gọi và chưa xác minh build BE đang chạy. |
| Bản ghi | Ảnh có mã `BO` (Bộ), chưa có `uomId`. |

**Đã quan sát** · Form sửa `BO` có một ô Tên. Dashboard tiếng Anh vẫn dùng mã `CAI`/`LIT`. FE và OpenAPI lưu trữ dùng một `name` cho read/write.

**Mong đợi** · Nhập và đọc lại hai tên đã lưu, UI hiển thị theo locale.

**Thực tế** · Form thể hiện một tên. Chưa có request/response trong log để xác minh build đang chạy.

## §3 — Đầu ra mong đợi

**Đề xuất triển khai** · Giữ URL, mã bất biến, phân trang và quyền hiện hành. Giữ `name` tương thích client cũ. Trả cùng cặp trường trong list/detail và response tạo/sửa. PATCH thiếu trường giữ giá trị hiện tại. Thử bằng fixture `BO / Bộ / Set` trên bản ghi kiểm thử tương đương.

| Field | Kiểu | Nullable | Nguồn giá trị | Dùng ở đâu |
| --- | --- | --- | --- | --- |
| `nameVi` | string | Có với dữ liệu cũ thiếu bản dịch | Tên tiếng Việt do người quản trị nhập | Form, danh mục, nhãn số lượng VI |
| `nameEn` | string | Có với dữ liệu cũ thiếu bản dịch | Tên tiếng Anh do người quản trị nhập | Form, danh mục, nhãn số lượng EN |

| # | Yêu cầu kiểm được | Endpoint | Chặn FE? |
| --- | --- | --- | --- |
| 1 | POST hai tên rồi GET list/detail trả đúng hai tên và cùng mã. | `/api/v1/uoms` | Có, lưu song ngữ |
| 2 | PATCH riêng `nameEn` giữ nguyên `nameVi` và `code`. | `/api/v1/uoms/{uomId}` | Có, sửa song ngữ |
| 3 | Bản ghi cũ còn đọc được `name`. FE dùng tên ngôn ngữ đã chọn, sau đó `name`, sau đó mã. | Hai GET trên | Có, dữ liệu cũ |

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | `code` | FE sẽ hiển thị |
| --- | --- | --- | --- |
| Tên gửi lên không hợp lệ | 400 | `VALIDATION_ERROR` (đề xuất dùng mã hiện hành) | Lỗi theo `errors[].field`, giữ form |
| UOM không tồn tại khi đọc/sửa | 404 | `ENTITY_NOT_FOUND` (đề xuất mapping) | Báo không tìm thấy đơn vị |

Giữ envelope hiện hành `{ code, result, message, errors }`.

## §5 — Cần BE xác nhận

**Các mục dưới đây không cần code, chỉ cần trả lời.**

1. Cho phép bản ghi cũ thiếu một hoặc cả hai bản dịch với `name` hiện hành vẫn khả dụng? FE nghiêng về Có để đọc dữ liệu cũ. **CHẶN** tích hợp khi thiếu quy tắc tương thích.
2. Đọc tên từ danh mục UOM theo `uomCode` cho Dashboard được với role chỉ có quyền đọc kho? FE nghiêng về Có nếu danh mục hiện cấp quyền, để dùng chung dữ liệu. **CHẶN** hiển thị tên Dashboard cho role đó nếu không có nguồn được phép đọc.

## §6 — FE đã tự xử lý

FE hiện giữ mã bất biến và hiển thị UOM code cho số lượng. Chưa thêm trường VI/EN. Nếu quyền Dashboard không cho đọc danh mục, BE/FE chốt nguồn tên từ response Dashboard trước khi sửa tích hợp.

## §7 — Tham chiếu

`Lỗi 2611.pdf`, mục 1, ảnh danh mục và form sửa `BO`. `BE_OPENAPI_2026-10-28.json`, schema UomResponse dùng để đối chiếu bộ trường hiện hành.

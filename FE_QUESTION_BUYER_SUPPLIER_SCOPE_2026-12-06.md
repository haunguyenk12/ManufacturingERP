# Xác nhận phạm vi đọc nhà cung cấp khi lập đơn mua

**Phiên bản v1 · 06/12/2026 · FE_QUESTION**

## §0 — Kết luận

- **Vấn đề** — Buyer được cấp quyền lập đơn mua tại Plant Bình Dương, nhưng truy vấn danh mục nhà cung cấp dùng cho đơn mua trả `403 PERMISSION_DENIED`.
- **Ảnh hưởng** — Trên VietWood demo, Buyer mở được form tạo PO và chọn được dòng BUY trong Commercial MRP. Cả hai luồng cần một nhà cung cấp và không có lựa chọn để hoàn tất form.
- **Ưu tiên P1** — Tạo PO mới và chuyển đề xuất BUY qua giao diện bị chặn. Danh sách PO hiện có vẫn tải được.

## §1 — Phạm vi

- **Trong phạm vi** — Phạm vi đọc Supplier khi tạo PO và chuyển BUY sang PO; `GET /api/v1/companies/{companyId}/suppliers` và các quyền `PERM_SUPPLIER_READ`, `PERM_PURCHASE_ORDER_MANAGE`, `PERM_SUPPLY_SUGGESTION_MANAGE`.
- **Ngoài phạm vi** — Thay đổi quyền sửa danh mục Supplier, tạo PO ở nhà máy khác, quyền nhập hàng/QC và quyền đọc Item. FE sẽ xử lý Item riêng.
- **Môi trường** — VietWood demo, FE `https://omniplant.vercel.app`, phiên kiểm 06/12/2026 lúc 20:42 ICT. Proxy `/api/backend` chuyển tiếp vào BE `/api`. Chưa đọc được SHA của Vercel hoặc revision của Render; nhờ đối chiếu revision phục vụ request theo trace. Chưa có căn cứ xác nhận dịch vụ đang chạy revision mới nhất.
- **Giả định cần xác nhận** — `403` có thể đúng với hợp đồng hiện hành của endpoint danh mục cấp Company. Đây là yêu cầu chốt phạm vi đọc và cấu hình quyền demo.

## §2 — Bằng chứng tái hiện

**Đã kiểm chứng trong cùng lượt.** `buyer`, user ID `ffed270e-7f2d-40e6-a33e-083c9e657e84`, đăng nhập với `PURCHASING_OFFICER` và `OPERATOR`. Hồ sơ có một grant Plant tại Bình Dương. Grant đó có `PERM_SUPPLIER_READ`, `PERM_PURCHASE_ORDER_MANAGE` và `PERM_SUPPLY_SUGGESTION_MANAGE`. Company `VIETWOOD` có ID `13b52063-650e-409f-b653-6e45afaa3785`. Plant `PLANT-BINHDUONG` có ID `938ac61f-afd8-4d4e-bb8d-0e08090fb6cf`. Company ID là ID tài nguyên của truy vấn danh mục. Ca này dùng danh sách, không có Supplier ID riêng.

1. Tại `/manufacturing/purchase-orders`, mở **Create draft**. Ô Supplier bắt buộc chỉ có lựa chọn mặc định. Giao diện chưa gửi GET danh mục Supplier vì kiểm quyền Company trước khi gọi.
2. Từ chính phiên Buyer đó, gọi API đọc danh mục active cho Company và Plant đã chọn. Thời điểm nhận phản hồi **06/12/2026 20:42:33.347 ICT (UTC+7)**.

```http
GET /api/backend/v1/companies/13b52063-650e-409f-b653-6e45afaa3785/suppliers?status=ACTIVE&page=0&size=100&sortBy=code&sortDir=asc HTTP/1.1
Host: omniplant.vercel.app
Authorization: Bearer [REDACTED]
X-Plant-Id: 938ac61f-afd8-4d4e-bb8d-0e08090fb6cf
```

Request không có body. Response thực tế:

```http
HTTP 403
X-Trace-Id: 10e95a1c815944d0

{"code":"PERMISSION_DENIED","message":"Insufficient permissions"}
```

**Mong đợi của nghiệp vụ** — Buyer được cấp quyền hợp lệ cho luồng mua xem được danh mục nhà cung cấp active để chọn trong PO và BUY, trong phạm vi VietWood được duyệt.

**Thực tế** — Endpoint hiện hành trả `403`. Form PO không có Supplier để chọn.

**Đối chiếu UI trước đó** — Trên lượt MRP `RUN-6447F20B`, Buyer chọn được một dòng BUY hợp lệ. Supplier chỉ có lựa chọn mặc định. Lượt này dừng trước khi gửi lệnh chuyển đổi và độc lập với request có trace ở trên.

## §3 — Đầu ra mong đợi

| # | Tiêu chí kiểm được sau khi chốt phạm vi | Endpoint | Chặn FE? |
|---|---|---|---|
| 1 | Với cấu hình Buyer VietWood đã duyệt và ít nhất một Supplier active, truy vấn danh mục trả HTTP 200, `SUCCESS`, `result.content` chứa các dòng active của đúng Company. | `GET /api/v1/companies/{companyId}/suppliers?status=ACTIVE&page=0&size=100` | Có, đối với ô Supplier. |
| 2 | Cùng endpoint trả `403 PERMISSION_DENIED` cho tài khoản thiếu grant đọc Supplier phù hợp. | `GET /api/v1/companies/{companyId}/suppliers` | Có, để kiểm đối chứng âm. |
| 3 | PO và chuyển BUY tiếp tục kiểm quyền nghiệp vụ tại Plant. Cấp riêng quyền đọc danh mục không cấp quyền tạo hoặc chuyển đổi PO ở Plant khác. | `POST /api/v1/purchase-orders`, `POST /api/v1/planning-runs/{id}/conversions` | Có, để nghiệm thu cấu hình quyền. |

**Đang đề xuất** — Nếu chính sách chấp nhận Buyer đọc danh mục VietWood ở cấp Company, ưu tiên cấu hình riêng `PERM_SUPPLIER_READ` cho Company và giữ quyền mua hàng tại Plant. Cần chốt chính sách ở §5 trước khi chọn phương án. **Phần cần BE code ở lượt này** — không có. Nếu chính sách yêu cầu Buyer chỉ có grant Plant, FE sẽ đề xuất riêng một lookup mua hàng theo Plant sau khi thống nhất phạm vi và dữ liệu được trả.

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | `code` mong đợi | FE hiển thị |
|---|---|---|---|
| Có quyền và có Supplier active | 200 | `SUCCESS` | Lựa chọn nhà cung cấp theo danh sách phân trang. |
| Có quyền, danh sách active rỗng | 200 | `SUCCESS` | Thông báo chưa có nhà cung cấp active và khóa lưu nếu Supplier là bắt buộc. |
| Thiếu grant đọc Supplier phù hợp | 403 | `PERMISSION_DENIED` | Thông báo thiếu quyền đọc nhà cung cấp và khóa thao tác phụ thuộc. |

Hình dạng envelope để đối chiếu. Đây là ví dụ hợp đồng, phần §2 chứa phản hồi thật.

```json
{"code":"SUCCESS","result":{"content":[],"page":0,"size":100,"totalElements":0,"totalPages":0},"message":"OK"}
```

## §5 — Cần BE xác nhận

Các mục dưới đây **không cần code, chỉ cần trả lời**.

1. Endpoint danh mục Supplier hiện hành có yêu cầu grant `PERM_SUPPLIER_READ` ở Company hoặc Global không? — FE nghiêng về **có**, vì phiên chỉ có Plant READ nhận `403`. — **CHẶN FE** ở phần Supplier.
2. Chính sách VietWood demo có cho cấp riêng `PERM_SUPPLIER_READ` ở Company cho Buyer để dùng PO và BUY không? — FE nghiêng về **có** nếu phạm vi đọc toàn danh mục VietWood được chấp thuận, với quyền mua hàng giữ ở Plant. — **CHẶN FE** khi chọn lookup.
3. Trace `10e95a1c815944d0` có thuộc revision BE dự kiến dùng để nghiệm thu VietWood không? — FE nghiêng về dùng chính revision được BE xác nhận để kiểm lại hai luồng. — **KHÔNG CHẶN FE** sửa Item và thông báo lỗi.

## §6 — FE đã tự xử lý

FE hiện dùng quyền PO theo Plant để hiện form, scope Company để kiểm danh mục Supplier và bắt buộc `supplierId` hợp lệ trước khi tạo PO hoặc chuyển BUY. Không có thay đổi ứng dụng trong lượt điều tra. FE sẽ xử lý kiểm quyền Item tại Plant và thông báo phân biệt thiếu quyền, lỗi tải và danh mục rỗng sau khi được giao triển khai.

## §7 — Tham chiếu

- `BE_RESPONSE_GD_02_2026-10-14_v2.md` — endpoint danh mục Supplier, `PERM_SUPPLIER_READ` và tham số tìm kiếm/phân trang.
- `BE_RESPONSE_GD_07_2026-10-18.md` — quyền PO theo Plant và điều kiện quyền cho chuyển BUY.

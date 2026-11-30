# Xác nhận phạm vi quyền khách hàng khi lập đơn bán

**Phiên bản v1 · 30/11/2026 · FE_QUESTION**

## §0 — Kết luận

- **Vấn đề** — Tài khoản Sales giới hạn ở Plant Bình Dương đọc được vật tư nhưng không đọc được danh mục khách hàng cấp Company để tạo đơn bán mới.
- **Ảnh hưởng** — Sales demo VietWood mở được màn hình đơn bán và có quyền nghiệp vụ tại plant. Form tạo đơn thiếu lựa chọn khách hàng.
- **Ưu tiên P1** — Luồng tạo đơn mới của tài khoản Sales demo bị chặn. Đọc và sửa đơn nháp hiện có vẫn dùng được trong phạm vi đã kiểm.

## §1 — Phạm vi

- **Trong phạm vi** — Chốt quyền đọc Customer cho tài khoản tạo Sales Order theo plant. Đối chiếu quy tắc của `GET /api/v1/companies/{companyId}/customers` và quyền hiện hành qua `GET /api/auth/v1/me`. `GET /api/v1/companies/{companyId}/items` là đường đối chứng.
- **Ngoài phạm vi** — Sửa logic đăng ký đơn, thay đổi quyền giá, mở rộng quyền tạo đơn sang plant khác, hoặc cấp quyền sửa danh mục.
- **Môi trường** — VietWood demo tại `https://omniplant.vercel.app`. Proxy FE dùng tiền tố `/api/backend` và chuyển tiếp vào Backend `/api`. Mã build deploy và phiên bản dịch vụ không hiển thị trong lượt đo, cần tra theo trace nếu cần.
- **Loại việc** — Xác nhận hợp đồng và cấu hình demo. Các kết quả hiện tại phù hợp với khả năng endpoint Customer đòi scope Company, nên bằng chứng chưa xác lập lỗi triển khai API.

## §2 — Bằng chứng tái hiện

Ngày **30/11/2026, khoảng 17:44 UTC+7**, cùng một phiên test read-only trên deploy. Tài khoản `sales`, user ID `bedc5807-b81d-4d34-8a39-50e122d6df9c`. Công ty `13b52063-650e-409f-b653-6e45afaa3785`. Plant Bình Dương `938ac61f-afd8-4d4e-bb8d-0e08090fb6cf`. Danh mục cấp Company dùng Company ID làm ID tài nguyên. Ca này không đọc một khách hàng bằng ID riêng.

### Quyền thật theo hồ sơ

```http
GET /api/backend/auth/v1/me HTTP/1.1
Host: omniplant.vercel.app
Authorization: Bearer [REDACTED]
```

HTTP **200**, `X-Trace-Id: dfac2610d2d54a8c`. Trích dữ liệu hồ sơ có liên quan, giữ tên trường và các giá trị đã đọc:

```json
{
  "userId": "bedc5807-b81d-4d34-8a39-50e122d6df9c",
  "scopes": [
    {
      "scopeType": "PLANT",
      "companyId": "13b52063-650e-409f-b653-6e45afaa3785",
      "plantId": "938ac61f-afd8-4d4e-bb8d-0e08090fb6cf",
      "plantCode": "PLANT-BINHDUONG",
      "permissions": [
        "PERM_SALES_ORDER_READ",
        "PERM_SALES_ORDER_MANAGE",
        "PERM_CUSTOMER_READ",
        "PERM_ITEM_READ"
      ]
    }
  ]
}
```

Danh sách `permissions` trên được lọc chỉ lấy bốn quyền liên quan. Hồ sơ trả đúng một scope và scope đó là PLANT.

### Customer bị từ chối

```http
GET /api/backend/v1/companies/13b52063-650e-409f-b653-6e45afaa3785/customers?status=ACTIVE&page=0&size=1 HTTP/1.1
Host: omniplant.vercel.app
Authorization: Bearer [REDACTED]
```

HTTP **403**, `X-Trace-Id: 8c6c01b9bbd744ee`. Envelope quan sát được:

```json
{"code":"PERMISSION_DENIED","message":"Insufficient permissions"}
```

- **Mong đợi nghiệp vụ** — Sales demo được cấu hình để lập đơn ở plant có thể lấy danh sách khách hàng hợp lệ của công ty để chọn.
- **Thực tế** — Quyền `PERM_CUSTOMER_READ` trong scope PLANT không đủ cho request ở trên. Nút tạo xuất hiện trong bản deploy đã kiểm trước đó, còn danh mục khách hàng không khả dụng.
- **Giả định cần xác nhận** — Quy tắc 403 là chủ ý của endpoint Company, và tài khoản demo thiếu một gán quyền đọc phù hợp.

### Item đối chứng

```http
GET /api/backend/v1/companies/13b52063-650e-409f-b653-6e45afaa3785/items?status=ACTIVE&page=0&size=1 HTTP/1.1
Host: omniplant.vercel.app
Authorization: Bearer [REDACTED]
```

HTTP **200**, `code=SUCCESS`, `result.totalElements=14`, `X-Trace-Id: 9b739a556b004d27`. Chỉ lưu ba trường tổng hợp, không lưu danh mục trả về. Cả hai GET danh mục đều không có body và không gửi `X-Plant-Id`.

## §3 — Đầu ra mong đợi

| # | Tiêu chí kiểm được | Endpoint | Chặn FE? |
|---|---|---|---|
| 1 | Sau khi cấp đúng quyền đọc, cùng tài khoản và Company ID nhận HTTP 200, `SUCCESS`, danh sách có ít nhất một Customer ACTIVE để chọn trong demo. | GET /api/v1/companies/{companyId}/customers | Chặn tạo đơn mới bằng tài khoản này |
| 2 | Quyền quản lý Sales Order vẫn giới hạn ở Plant Bình Dương. Đọc hoặc ghi đơn ngoài phạm vi vẫn theo chính sách hiện hành. | /api/sales-orders/v1 | Chặn nghiệm thu cấu hình |
| 3 | Người dùng có quyền đọc vật tư hợp lệ theo plant tiếp tục nhận HTTP 200 cho danh mục Item đã đối chứng. | GET /api/v1/companies/{companyId}/items | Không chặn FE đã sửa |

**Đề xuất cấu hình** — Nếu API Customer chủ ý đòi cấp Company hoặc Global, cấp riêng quyền đọc `PERM_CUSTOMER_READ` ở Company VietWood qua vai trò đọc tối thiểu. Giữ vai trò Sales nghiệp vụ theo Plant Bình Dương. Không cần thêm field hay endpoint cho phương án này.

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | Code | FE xử lý |
|---|---:|---|---|
| Thiếu quyền đọc Customer trong scope mà endpoint hỗ trợ | 403 | `PERMISSION_DENIED` | Hiện lý do chưa thể tạo đơn nháp. |
| Có quyền đọc đúng phạm vi | 200 | `SUCCESS` | Nạp trang Customer và cho chọn khách hàng. |
| Company ngoài phạm vi của tài khoản | 403 theo quy tắc đang đề xuất xác nhận | `PERMISSION_DENIED` | Hiện lỗi quyền và giữ dữ liệu form đang nhập nếu có. |

## §5 — Cần BE xác nhận

Các mục dưới đây **không cần code, chỉ cần trả lời**.

1. Endpoint Customer có chủ ý yêu cầu `PERM_CUSTOMER_READ` ở Company phù hợp hoặc Global, kể cả khi tài khoản đã có quyền này ở plant thuộc công ty không? FE nghiêng về **có**, theo 403 đối chứng và ranh giới danh mục Company. **Chặn chốt cấu hình Sales demo.**
2. Có thể cấp riêng quyền đọc Customer ở Company VietWood cho tài khoản demo và giữ quyền quản lý đơn ở Plant Bình Dương không? FE nghiêng về **có**, để đủ quyền chọn khách hàng trong luồng lập đơn. **Chặn nghiệm thu tạo đơn mới của Sales.**

## §6 — FE đã tự xử lý

FE chấp nhận quyền đọc Item hợp lệ theo Plant hoặc Company ở form đơn bán. Nút tạo nháp khóa khi thiếu quyền danh mục cần thiết và hiện lý do. Mở, sửa trường hợp lệ và lưu đơn nháp cũ vẫn khả dụng theo quyền hiện hành với Customer/Item đã lưu. FE tiếp tục áp dụng quyền Company cho Customer trong thời gian chờ xác nhận.

## §7 — Tham chiếu

- `FE_HANDOFF_GD_02_2026-10-12.md` — Mục danh mục Customer mô tả phạm vi Company/Global đề xuất.
- Ba trace trong §2 — Dùng để đối chiếu cùng phiên test VietWood ngày 30/11.

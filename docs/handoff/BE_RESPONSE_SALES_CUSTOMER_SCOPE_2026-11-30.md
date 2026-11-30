# Phản hồi BE: phạm vi quyền đọc khách hàng khi lập đơn bán (`FX-1130`)

Trả lời `FE_QUESTION_SALES_CUSTOMER_SCOPE_2026-11-30.md`. Nhánh `feature/FX-1130-customer-read-scope`.

## Kết luận

FE mô tả đúng: endpoint khách hàng đòi quyền ở cấp Company (hoặc GLOBAL). Tài khoản `sales` của bộ demo được gán ở Plant Bình
Dương nên nhận 403, dù có `PERM_CUSTOMER_READ`. Danh mục vật tư thì khác: gán ở một Plant đã đủ để đọc vật tư của công ty mẹ
(bất biến B110). Hai danh mục cấp công ty dùng hai quy tắc khác nhau, nên tài khoản bán hàng theo nhà máy không lập được đơn mới.

BE **sửa code**, không đổi cấu hình demo. Như vậy mọi nhân viên bán hàng gán theo nhà máy đều dùng được, không riêng tài khoản demo.

## Đã sửa

| Thao tác | Trước | Sau |
| --- | --- | --- |
| `GET /api/v1/companies/{companyId}/customers` | `PERM_CUSTOMER_READ` ở Company / GLOBAL | ở Company **hoặc một Plant của Company đó** / GLOBAL |
| `GET /api/v1/customers/{customerId}` | như trên (qua công ty của khách) | như trên (qua công ty của khách) |
| Tạo, sửa, kích hoạt, ngừng khách hàng | `PERM_CUSTOMER_MANAGE` ở Company / GLOBAL | **không đổi** |
| Đơn bán (`/api/sales-orders/v1`) | theo Plant | **không đổi** |

Không đổi endpoint, DTO hay mã lỗi; không migration, không quyền mới. Người không có quyền ở công ty đó, và cũng không ở plant nào
của nó, vẫn nhận `403 PERMISSION_DENIED`.

## Trả lời §5

| # | Câu hỏi | Trả lời |
| --- | --- | --- |
| 1 | Endpoint Customer có chủ ý đòi quyền ở Company / GLOBAL, kể cả khi tài khoản có quyền ở plant thuộc công ty? | **Trước bản sửa: có**, theo hợp đồng GD02 ("COMPANY C/GLOBAL"). Nhưng quy tắc đó không khớp luồng lập đơn theo nhà máy và lệch với danh mục vật tư, nên **đã đổi** cho thao tác **đọc**. Thao tác ghi vẫn đòi Company |
| 2 | Cấp riêng quyền đọc Customer ở Company cho tài khoản demo? | **Không cần nữa.** `sales` giữ nguyên một phạm vi Plant Bình Dương và đọc được khách hàng của VietWood |

## Đối chiếu §3

| # | Tiêu chí | Kết quả |
| --- | --- | --- |
| 1 | `sales` đọc được khách hàng ACTIVE của công ty | `200`, 2 khách (trace `31c63c482d814aa3`) |
| 2 | Quyền đơn bán vẫn theo Plant | Không đổi code đơn bán. Đã kiểm lại bằng bộ đối chứng khác nhà máy (`sales.dongnai`): đơn Bình Dương vẫn `403` |
| 3 | Danh mục vật tư vẫn `200` | `200`, 12 vật tư (trace `ee1bdc78e925450b`) |

## Kiểm chứng (30/11, backend local có bản sửa, dữ liệu VietWood, gọi qua tunnel)

| Tài khoản (phạm vi) | Thao tác | Kết quả | Trace |
| --- | --- | --- | --- |
| `sales` (Plant Bình Dương) | `GET /v1/companies/{VietWood}/customers?status=ACTIVE` | `200`, 2 khách | `31c63c482d814aa3` |
| `sales` | `GET /v1/companies/{VietWood}/items?status=ACTIVE` | `200`, 12 vật tư | `ee1bdc78e925450b` |
| `sales` | Xem đơn `SO-XPLANT-DN` của Plant Đồng Nai | `403 PERMISSION_DENIED` | `64f5c44971dc4749` |
| `sales.dongnai` (Plant Đồng Nai) | Danh sách khách của VietWood | `200`, 2 khách | `b872c2a795904d2a` |
| `sales.dongnai` | Xem đơn `SO-XPLANT-BD` của Bình Dương | `403 PERMISSION_DENIED` | `684ba904b95b4928` |

Build đầy đủ (`clean verify`): 2421 unit + 376 integration test, 0 lỗi. Kiểm thử đột biến: trả quy tắc đọc về "chỉ Company" ⇒ 2 test
bảo mật đỏ.

## Chưa làm

- **Chưa triển khai lên deploy** `omniplant.vercel.app`. Chờ duyệt nhánh, merge `main`, rồi triển khai.
- **Danh mục nhà cung cấp chưa đổi**, vẫn chỉ đọc theo Company. Nếu Buyer gán theo plant cũng cần chọn nhà cung cấp thì báo BE.

# Phản hồi BE: phạm vi quyền đọc nhà cung cấp khi lập đơn mua (`FX-1207`)

Trả lời `FE_QUESTION_BUYER_SUPPLIER_SCOPE_2026-12-06.md`. Nhánh `feature/FX-1207-supplier-read-scope`.

## Kết luận

FE mô tả đúng: danh mục nhà cung cấp đòi `PERM_SUPPLIER_READ` ở cấp Company (hoặc GLOBAL). `buyer` của bộ demo được gán ở Plant
Bình Dương nên nhận 403, dù có quyền đó. Đây là cùng lỗi đã gặp với khách hàng (`FX-1130`).

BE **sửa code**, không đổi cấu hình demo, theo cùng cách đã làm cho khách hàng. Nhà cung cấp là danh mục của công ty. Buyer ở nhà máy
phải **chọn** được trong danh mục đó để lập PO, còn việc **tạo và sửa** nhà cung cấp vẫn giữ ở cấp Company, để người lập PO không tự
tạo được nhà cung cấp. Mọi Buyer gán theo nhà máy đều dùng được, không riêng tài khoản demo.

## Đã sửa

| Thao tác | Trước | Sau |
| --- | --- | --- |
| `GET /api/v1/companies/{companyId}/suppliers` (và đường cũ `GET /api/v1/suppliers?companyId=`) | `PERM_SUPPLIER_READ` ở Company / GLOBAL | ở Company **hoặc một Plant của Company đó** / GLOBAL |
| `GET /api/v1/suppliers/{supplierId}` | như trên (qua công ty của nhà cung cấp) | như trên (qua công ty của nhà cung cấp) |
| `GET /api/v1/items/{itemId}/suppliers` (nhà cung cấp của vật tư) | như trên (qua công ty của vật tư) | như trên (qua công ty của vật tư) |
| Tạo, sửa, kích hoạt, ngừng nhà cung cấp; gán, sửa, ngừng vật tư–nhà cung cấp | `PERM_SUPPLIER_MANAGE` ở Company / GLOBAL | **không đổi** |
| Tạo PO, chuyển BUY (`POST /api/v1/purchase-orders…`, `POST …/conversions`) | theo Plant | **không đổi** |

Dòng thứ ba BE sửa luôn dù FE chưa hỏi: màn PO hay dùng nó để gợi ý nhà cung cấp của vật tư, sửa riêng danh sách thì FE sẽ vấp 403
ở đó. Không đổi endpoint, DTO hay mã lỗi; không migration, không quyền mới. Người không có quyền ở công ty đó, và cũng không ở plant
nào của nó, vẫn nhận `403 PERMISSION_DENIED`.

## Trả lời §5

| # | Câu hỏi | Trả lời |
| --- | --- | --- |
| 1 | Endpoint danh mục Supplier có yêu cầu grant `PERM_SUPPLIER_READ` ở Company hoặc Global? | **Trước bản sửa: có.** **Sau bản sửa:** grant ở Company, ở một Plant của Company đó, hoặc GLOBAL đều đọc được. Ghi vẫn đòi Company |
| 2 | Cấp riêng `PERM_SUPPLIER_READ` ở Company cho Buyer demo? | **Không cần.** `buyer` giữ nguyên một phạm vi Plant Bình Dương |
| 3 | Trace `10e95a1c815944d0` có thuộc revision dùng để nghiệm thu? | Trace đó là bản **chưa có** bản sửa này (và rất có thể chưa có cả `FX-1130`, vì `FX-1130` cũng chưa triển khai). Kiểm lại sau khi BE báo đã triển khai |

## Đối chiếu §3

| # | Tiêu chí | Trạng thái |
| --- | --- | --- |
| 1 | Buyer đọc được nhà cung cấp ACTIVE của đúng Company | Đã sửa, có test bảo mật; chờ kiểm trên deploy |
| 2 | Tài khoản thiếu grant phù hợp vẫn `403` | Có test (cả nhánh từ chối) |
| 3 | PO và chuyển BUY vẫn kiểm theo Plant | Không đổi code PO / chuyển BUY |

## Kiểm chứng

Test đơn vị và test bảo mật phương thức cho cả ba thao tác đọc, cả nhánh được phép lẫn nhánh từ chối, và một test khẳng định thao
tác ghi vẫn chỉ theo Company. Kiểm thử đột biến: trả ba chỗ đọc về quy tắc "chỉ Company" ⇒ 6 test đỏ. Toàn bộ 2430 test đơn vị
xanh; bộ test tích hợp sẽ chạy lại trước khi merge.

## Chưa làm

- **Chưa kiểm HTTP trên dữ liệu VietWood** và **chưa triển khai lên deploy** `omniplant.vercel.app`. Chờ duyệt nhánh, merge `main`,
  rồi triển khai cùng `FX-1130`.

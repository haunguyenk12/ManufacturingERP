# Bộ thử phân quyền khác nhà máy trên VietWood (TC-24, FIX_PLAN S2.9b / S2.9a)

Trả lời yêu cầu FE ngày 30/11/2026: cần một tài khoản demo **chỉ có quyền ở một nhà máy khác Bình Dương** và **hai chứng từ cùng
loại** trên cùng môi trường VietWood, một thuộc nhà máy của tài khoản đó, một thuộc Bình Dương.

## 1. BE cung cấp gì

Script `scripts/demo-capstone2/qa-cross-plant.sh` thêm vào một VietWood đã seed. Script không xoá gì và không sửa chứng từ có sẵn.

| Thành phần | Giá trị |
| --- | --- |
| Nhà máy mới | `PLANT-DONGNAI` — Dong Nai Plant, kho `WH-DN-FG` |
| Phạm vi | `SCOPE-PLANT-DONGNAI` (kiểu PLANT, chỉ nhà máy Đồng Nai) |
| Tài khoản | **`sales.dongnai`**, mật khẩu chung của bộ demo (`VietWood@2026`), vai trò `SALES_OFFICER`, **chỉ** ở `SCOPE-PLANT-DONGNAI` |
| Chứng từ trong phạm vi | Đơn bán nháp **`SO-XPLANT-DN`** (Đồng Nai): Blue Sea Hotel, 2 × FG-DINING-CHAIR |
| Chứng từ ngoài phạm vi | Đơn bán nháp **`SO-XPLANT-BD`** (Bình Dương): cùng khách, cùng hàng, cùng số lượng |

Vai trò `SALES_OFFICER` là vai trò sẵn có của bộ demo (giống tài khoản `sales`), nên khác biệt duy nhất giữa hai đơn là **nhà máy**.

Chạy lại được: mục nào đã có theo mã thì dùng lại, và mật khẩu của tài khoản đã tồn tại không bị đổi. Sau khi FE xác nhận đơn
`SO-XPLANT-DN`, chạy lại script **không** tạo đơn nháp mới. Nếu cần thử lại thao tác ghi thì đổi `SO_IN_SCOPE` / `SO_OUT_OF_SCOPE`
trong script, hoặc báo BE.

## 2. Kết quả mong đợi (BE đã chạy thử trên bản sao VietWood cục bộ, 30/11)

Đăng nhập `sales.dongnai`: `200`. `GET /api/auth/v1/me` trả đúng một phạm vi (`PLANT-DONGNAI`), `defaultPlantId` là nhà máy Đồng Nai.

| Thao tác (cùng một tài khoản) | `SO-XPLANT-DN` (trong phạm vi) | `SO-XPLANT-BD` (ngoài phạm vi) |
| --- | --- | --- |
| Xem chi tiết `GET /sales-orders/v1/{id}` | `200 SUCCESS` | `403 PERMISSION_DENIED` |
| Danh sách theo nhà máy `GET /sales-orders/v1?companyId=…&plantId=…` | `200` (Đồng Nai) | `403 PERMISSION_DENIED` (Bình Dương) |
| Xác nhận `POST /sales-orders/v1/{id}/confirm` | `200`, đơn thành `CONFIRMED` | `403 PERMISSION_DENIED`, đơn **vẫn `DRAFT`** |

Envelope của ca bị từ chối: `{"code":"PERMISSION_DENIED","message":"Insufficient permissions"}`. Không lộ dữ liệu của đơn.

**Gợi ý kiểm trên giao diện (S2.9b):**

- Bộ chọn nhà máy chỉ có Đồng Nai.
- Danh sách đơn bán không có `SO-XPLANT-BD`.
- Mở thẳng URL chi tiết của `SO-XPLANT-BD` phải hiện trang báo không có quyền, không hiện dữ liệu.
- Nút Xác nhận chỉ chạy được với `SO-XPLANT-DN`.

## 3. Ai chạy trên deploy

Script cần **mật khẩu admin của môi trường VietWood deploy**, nên người giữ mật khẩu đó chạy (BE chưa chạy trên deploy):

```bash
BASE_URL=https://<backend-vietwood>/api ADMIN_PASSWORD='<mật khẩu admin>' ./scripts/demo-capstone2/qa-cross-plant.sh
```

Script in ra `salesOrderId` và `plantId` của hai đơn để FE dùng. Chạy bằng Git Bash.

## 4. Phần BE (S2.9a)

Bảng ở §2 chính là phép kiểm tầng API cho ca "tài khoản khác nhà máy", chạy thẳng API, không qua giao diện. Khi chạy trên deploy, ghi
thêm trace ID của từng dòng làm bằng chứng.

# Bổ sung snapshot tồn thực tế trước và sau biến động

## §0 — Kết luận trong 3 dòng

- **Vấn đề** · Chi tiết Điều chỉnh giảm có hai ô tồn trước/sau trống. Hợp đồng OpenAPI lưu trữ chưa có hai trường snapshot.
- **Ảnh hưởng** · Chi tiết Biến động kho cho người có quyền đọc kho và đối soát cùng kho/vật tư.
- **Mức ưu tiên** · P2 · Lịch sử xem được, hai số đối soát chưa có dữ liệu.

## §1 — Phạm vi

**Bản v2** · 26/11/2026 · Bổ sung bằng chứng GET thực tế vào yêu cầu v1. FE dev đã xác nhận phần hiển thị thiếu dữ liệu. Build BE đang phục vụ request chưa được xác minh.

**Trong phạm vi** · `GET /api/v1/inventory/movements/{movementId}`. Lưu snapshot tại thời điểm ghi movement có thay đổi tồn thực tế, gồm lượng tăng/giảm qua kiểm đếm và điều chỉnh.

**Ngoài phạm vi** · Giá trị tiền, bình quân, thay đổi quy tắc ghi sổ và tính lại số lịch sử thiếu dữ liệu.

## §2 — Bằng chứng tái hiện

| Bằng chứng | Hiện có |
| --- | --- |
| Request thật | `GET /api/backend/v1/inventory/movements/3bc8528d-bdad-44e3-80e4-8352f2b327f1` qua proxy FE, tương ứng `GET /api/v1/inventory/movements/3bc8528d-bdad-44e3-80e4-8352f2b327f1` trên BE. Không có body hoặc `X-Plant-Id`. Thông tin xác thực đã lược. |
| Response thật | HTTP 200, `SUCCESS`. Nội dung sau khi Axios giải mã, định dạng lại để đọc ở dưới. |
| `X-Trace-Id` của response | `5f52e8e1889f4cc0`. Mã biến động trong `result.traceId` và trên UI là `fb21648741c3466f`. |
| Môi trường, giờ cụ thể, bản FE/BE | FE dev localhost:3000, phiên admin, GOVIET / NM-BINHDUONG, đọc lúc 16:44:11 ngày 26/11/2026 (UTC+7). Chưa xác minh build BE đang chạy. |
| Bản ghi | Movement `3bc8528d-bdad-44e3-80e4-8352f2b327f1`, NVL-OC-VIT (`b6ca5d82-71d8-4a9d-a9f7-805573b2dd62`), KHO-NVL (`4af430f4-a67b-46b5-98e5-3e6238351d17`), giảm 40 từ STOCK_COUNT. |

```json
{
  "code": "SUCCESS",
  "result": {
    "movementId": "3bc8528d-bdad-44e3-80e4-8352f2b327f1",
    "itemId": "b6ca5d82-71d8-4a9d-a9f7-805573b2dd62",
    "warehouseId": "4af430f4-a67b-46b5-98e5-3e6238351d17",
    "lotId": null,
    "lotCode": null,
    "movementType": "ADJUST_OUT",
    "direction": "OUT",
    "quantity": "40.000000",
    "reason": "Chưa nhập hàng",
    "referenceType": "STOCK_COUNT",
    "referenceId": null,
    "idempotencyKey": "b4a9a078-4abb-4703-ad91-51a3658fb880",
    "createdAt": "2026-11-26T07:31:51.862427Z",
    "traceId": "fb21648741c3466f",
    "createdBy": "42264687-6295-41b8-9205-540079907820",
    "createdByUsername": "admin"
  },
  "message": "OK"
}
```

**Đã kiểm** · FE hiển thị hai trường nếu payload có. OpenAPI 28/10 schema StockMovementResponse thiếu hai trường. Phản hồi GD04 ghi nhận snapshot cần lưu lúc ghi và từng được hoãn.

**Mong đợi** · Đọc cùng movement trả cặp snapshot nếu đã ghi; lịch sử thiếu có trạng thái chưa có dữ liệu.

**Thực tế** · Response đã kiểm không có `beforeOnHandQuantity` và `afterOnHandQuantity`. FE hiện “Chưa có dữ liệu” cho hai ô. Chưa xác định dữ liệu nguồn có snapshot mà DTO bỏ sót hay chưa lưu snapshot cho bản ghi này.

## §3 — Đầu ra mong đợi

**Đề xuất triển khai** · BE cung cấp hai trường trên GET detail. Nếu bản mới đã có, BE chỉ cần gửi mapping và bản triển khai.

| Field | Kiểu | Nullable | Nguồn giá trị | Dùng ở đâu |
| --- | --- | --- | --- | --- |
| `beforeOnHandQuantity` | decimal chính xác, scale tối đa 6 | Có nếu lịch sử thiếu snapshot | Tồn thực tế theo Item+Warehouse ngay trước tác động của movement | Chi tiết, Trước biến động |
| `afterOnHandQuantity` | decimal chính xác, scale tối đa 6 | Có nếu lịch sử thiếu snapshot | Cùng phạm vi ngay sau tác động, cùng giao dịch ghi movement | Chi tiết, Sau biến động |

| # | Yêu cầu kiểm được | Endpoint | Chặn FE? |
| --- | --- | --- | --- |
| 1 | Với giảm 40 từ tồn 50, `after = before + signedDelta = 50 - 40 = 10`. GET cùng movement trả 50 và 10. Ví dụ là fixture đề xuất. | GET movement detail | Có, hai ô số |
| 2 | Giảm vừa hết tồn trả 0 thật ở `after`; ghi thêm movement khác thì cặp lịch sử đầu tiên vẫn giữ nguyên. | GET movement detail | Có |
| 3 | Bản ghi lịch sử thiếu nguồn snapshot trả null hoặc bỏ field theo chuẩn serializer. FE hiện “Chưa có dữ liệu”. | GET movement detail | Không, FE đã hiển thị trạng thái thiếu dữ liệu |

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | `code` | FE sẽ hiển thị |
| --- | --- | --- | --- |
| Không có movement hoặc không có quyền | Theo hợp đồng hiện hành | Giữ mã hiện hành cho thiếu bản ghi hoặc quyền; chưa có log để xác nhận mapping | Hiện thông báo theo quyền hoặc không tìm thấy |
| Movement có thật nhưng thiếu snapshot lịch sử | 200 | `SUCCESS` theo đề xuất | Không có dữ liệu cho hai ô |

Giữ envelope hiện hành `{ code, result, message, errors }`.

## §5 — Cần BE xác nhận

**Các mục dưới đây không cần code, chỉ cần trả lời.**

1. Hai trường là tồn vật lý tổng của Item+Warehouse kể cả dòng có `lotId`? FE nghiêng về Có theo phạm vi GD04, UI sẽ ghi đúng đơn vị và phạm vi. **CHẶN** nhãn hai ô.
2. Bản ghi lịch sử thiếu snapshot giữ null/omit? FE nghiêng về Có vì không có nguồn đủ tin cậy để suy ngược. **KHÔNG CHẶN** phần hiển thị unknown.

## §6 — FE đã tự xử lý

FE adapter đã giữ hai field khi có và phân biệt số 0 với thiếu. Không có tính toán bù từ tồn hiện tại, delta hoặc một trang lịch sử.

## §7 — Tham chiếu

`FE_REQUEST_MOVEMENT_ON_HAND_SNAPSHOTS_2026-11-26.md`, bản v1 của cùng yêu cầu. `Lỗi 2611.pdf`, mục 9. `BE_RESPONSE_GD_04_2026-10-15.md` §8 về việc hoãn snapshot. `FE_REQUEST_INVENTORY_VALUATION_2026-10-20.md` đã đề cập hai field, file hiện tại thu hẹp về số lượng. `BE_OPENAPI_2026-10-28.json`, schema StockMovementResponse.

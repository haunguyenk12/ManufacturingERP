# Bộ lọc Expired bỏ sót lô đã hết hạn

## §0 — Kết luận

- Vấn đề là API lọc `status=EXPIRED` trả rỗng cho lô có `expiresAt` đã qua. Danh sách không lọc trạng thái vẫn trả lô với `status=AVAILABLE` và khả dụng 0.
- Ảnh hưởng đến Thủ kho khi rà lô hết hạn trên Inventory Lots của demo VietWood. Lệnh xuất trực tiếp đã chặn đúng lô này.
- Ưu tiên P2 vì luồng xuất kho vẫn được bảo vệ, nhưng màn rà soát bỏ sót lô cần xử lý.

## §1 — Phạm vi

**Trong phạm vi.** `GET /api/v1/inventory/lots`, bộ lọc `status=EXPIRED` và cách API biểu diễn trạng thái của lô đã hết hạn trong danh sách.

**Ngoài phạm vi.** Sửa expiry đã lưu, ghi giảm tồn, tự đổi trạng thái QC, đổi chính sách chọn nguồn MRP và nới điều kiện xuất.

**Môi trường.** `https://omniplant.vercel.app`, demo VietWood, `PLANT-BINHDUONG`, quyền Storekeeper, mốc nghiệm thu CP3 ngày 29/11/2026. Hai GET dưới đây đã chạy trên bản đang phục vụ. Mã build BE chưa được xác nhận.

## §2 — Bằng chứng tái hiện

**Đã kiểm chứng.** Lô QA `CP3-QA-1129-EXPIRY-RM`, ID `d694d226-113b-41df-aded-e32489726ff6`, của mã `RM-CP3-QA-1129-KG`, kho `WH-RM`, hết hạn lúc **15:14:36.342 giờ Việt Nam** ngày 29/11/2026. Lúc **15:22:47**, gọi lần lượt hai GET cùng kho và mã tìm kiếm. Mở Inventory Lots trước đó cũng cho kết quả tương tự khi đổi từ **All statuses** sang **Expired**.

```http
GET /api/backend/v1/inventory/lots?warehouseId=123b96b5-cf66-426d-b9de-9500ef54696b&page=0&size=20&search=CP3-QA-1129-EXPIRY-RM&sortBy=updatedAt&sortDir=desc HTTP/1.1
Host: omniplant.vercel.app
Accept: application/json
Authorization: Bearer [redacted]
X-Plant-Id: 938ac61f-afd8-4d4e-bb8d-0e08090fb6cf
```

```http
HTTP 200
Date: Sun, 29 Nov 2026 08:22:47 GMT
X-Trace-Id: d787b40f3a5d4876
```

```json
{
  "code": "SUCCESS",
  "result": {
    "content": [
      {
        "lotId": "d694d226-113b-41df-aded-e32489726ff6",
        "itemId": "16227a73-9ae6-497e-bfa8-fb32c3862ab5",
        "itemCode": "RM-CP3-QA-1129-KG",
        "itemName": "CP3 QA tracked raw material",
        "warehouseId": "123b96b5-cf66-426d-b9de-9500ef54696b",
        "warehouseCode": "WH-RM",
        "warehouseName": "Raw Materials Warehouse",
        "lotCode": "CP3-QA-1129-EXPIRY-RM",
        "status": "AVAILABLE",
        "onHandQuantity": 1.000000,
        "reservedQuantity": 0.000000,
        "availableQuantity": 0,
        "receivedAt": "2026-11-29T08:13:01.229585Z",
        "manufactureDate": "2026-11-29T08:13:01.229585Z",
        "expiresAt": "2026-11-29T08:14:36.342Z",
        "sourceMovementType": "RECEIVE",
        "sourceReferenceType": null,
        "sourceReferenceId": null,
        "sourceAt": "2026-11-29T08:13:01.724649Z",
        "version": 0,
        "createdAt": "2026-11-29T08:13:01.232698Z",
        "updatedAt": "2026-11-29T08:13:01.232698Z",
        "parentLotId": null
      }
    ],
    "page": 0,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "first": true,
    "last": true
  },
  "message": "OK"
}
```

```http
GET /api/backend/v1/inventory/lots?warehouseId=123b96b5-cf66-426d-b9de-9500ef54696b&page=0&size=20&search=CP3-QA-1129-EXPIRY-RM&sortBy=updatedAt&sortDir=desc&status=EXPIRED HTTP/1.1
Host: omniplant.vercel.app
Accept: application/json
Authorization: Bearer [redacted]
X-Plant-Id: 938ac61f-afd8-4d4e-bb8d-0e08090fb6cf
```

```http
HTTP 200
Date: Sun, 29 Nov 2026 08:22:47 GMT
X-Trace-Id: 8147f94a5dc947f4
```

```json
{
  "code": "SUCCESS",
  "result": {
    "content": [],
    "page": 0,
    "size": 20,
    "totalElements": 0,
    "totalPages": 0,
    "first": true,
    "last": true
  },
  "message": "OK"
}
```

- **Mong đợi.** Lọc Expired tìm được đúng lô khi `expiresAt` đã qua, và lô có 1 kg tồn vật lý, 0 kg khả dụng.
- **Thực tế.** Lọc Expired trả 0 dòng. Bỏ điều kiện lọc trả đúng lô với `status=AVAILABLE` và khả dụng 0.

**Đối chứng đã kiểm chứng.** Xuất trực tiếp đúng lô này sau hạn đã trả 409 `LOT_NOT_ELIGIBLE`, trace `36133196ec724f0e` lúc 15:14:53. **Giả định cần BE xác nhận.** Bộ lọc có thể đang dựa trên trạng thái lưu thay vì hạn dùng. Kết quả HTTP chưa xác định được logic bên trong BE.

## §3 — Đầu ra mong đợi

| # | Yêu cầu đề xuất | Endpoint | Chặn FE? |
|---|---|---|---|
| 1 | Khi `expiresAt <= giờ server`, truy vấn §2 với `status=EXPIRED` trả đúng ID lô và `totalElements=1` khi tìm theo mã lô duy nhất. Lô chưa hết hạn không xuất hiện trong truy vấn tương đương. | `GET /api/v1/inventory/lots` | Có, chặn nghiệm thu bộ lọc. |
| 2 | Lô trả về vẫn có `onHandQuantity=1` và `availableQuantity=0`. BE công bố cách suy ra trạng thái hết hạn để FE hiển thị nhãn nhất quán trong cả hai truy vấn. | `GET /api/v1/inventory/lots` | Có, chặn chốt nhãn. |

Ví dụ của ca này, lô có 1 kg tồn và 0 kg giữ chỗ. Khi đã quá hạn, tồn vật lý vẫn là 1 kg và khả dụng bằng 0 kg.

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | `code` | FE hiển thị |
|---|---:|---|---|
| Lọc hợp lệ | 200 | `SUCCESS` | Hiển thị kết quả khớp. Chỉ hiện trạng thái trống khi thực sự không có lô khớp. |
| Xuất trực tiếp lô đã quá hạn | 409 | `LOT_NOT_ELIGIBLE` hiện hành | Báo lô hết hạn, giữ dữ liệu form. |

## §5 — Cần BE xác nhận

**Các mục dưới đây không cần code, chỉ cần trả lời.**

1. `status` của dòng Inventory Lots có chủ đích giữ trạng thái QC đã lưu khi lô hết hạn không? FE nghiêng về giữ trạng thái QC riêng nếu contract hiện dùng nó ở các nơi khác, đồng thời dùng `expiresAt` và kết quả lọc do server đánh giá để thể hiện hạn dùng. **Chặn chốt nhãn FE.**
2. Điều kiện lọc hết hạn dùng mốc `expiresAt <= giờ server` đúng không? FE nghiêng về có để tránh lệch đồng hồ giữa các máy. **Chặn nghiệm thu đúng mốc hạn.**

## §6 — FE đã tự xử lý

FE gửi giá trị bộ lọc đến API và dựng bảng từ kết quả phân trang. Không thể tìm lô bị API bỏ sót chỉ từ trang dữ liệu lọc hiện tại. UI đã đọc lại đúng lô dưới All statuses và test trực tiếp guard xuất. Chưa đổi mã ứng dụng.

## §7 — Tham chiếu

- `FE_REQUEST_EXPIRED_STOCK_GUARDS_2026-10-20.md` ghi các tiêu chí nghiệp vụ liên quan đến lô hết hạn. Phiếu hiện tại có bằng chứng live riêng cho bộ lọc Inventory Lots.

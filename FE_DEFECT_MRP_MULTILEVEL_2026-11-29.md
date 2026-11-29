# MRP thương mại trả 422 cho đơn bàn nhiều cấp

## §0 — Kết luận

- Vấn đề là chạy MRP thương mại cho 20 bàn của `SO-000005` trả 422 và dừng trước khi có kết quả phân rã nhu cầu.
- Ảnh hưởng đến Planner trên màn Material Planning của demo VietWood. Lượt đối chứng cho đơn ghế đã chạy thành công.
- Ưu tiên P1 vì lỗi chặn luồng hoạch định đơn bàn trong ca nghiệm thu.

## §1 — Phạm vi

**Trong phạm vi.** Chạy MRP thương mại và kết quả phân rã BOM của dòng 1 `SO-000005`, mã `FG-DINING-TABLE`, thiếu 20 đơn vị, hạn giao 12/12/2026.

**Ngoài phạm vi.** ROP, lập lịch công suất, chuyển đề xuất thành PO/WO và bộ lọc lô hết hạn.

**Môi trường.** Deploy demo `https://omniplant.vercel.app`, VietWood, `PLANT-BINHDUONG`, quyền Production Planner. Lượt kiểm lại CP3 ngày 29/11/2026. FE xác minh trên bản deploy đang phục vụ thời điểm đó. Commit và phiên bản BE chưa được công bố trên màn kiểm thử.

## §2 — Bằng chứng tái hiện

**Đã kiểm chứng.** Mở Material Planning, chọn **Run commercial MRP**, đặt kỳ 29/11–18/12/2026, chọn dòng 1 `SO-000005`, dùng cấu hình kho mặc định và xác nhận. UI hiển thị `Request violates a data constraint`. Gọi trực tiếp API trên cùng deploy với body dưới đây cũng trả lỗi. ID đơn hàng `5a23ab65-430b-4718-9318-87a9626582a3`.

```http
POST /api/backend/v1/planning-runs/commercial HTTP/1.1
Host: omniplant.vercel.app
Authorization: Bearer [redacted]
Accept: application/json
Content-Type: application/json
X-Plant-Id: 938ac61f-afd8-4d4e-bb8d-0e08090fb6cf
Idempotency-Key: [UUID được tạo cho lượt gọi, không lưu giá trị]
```

```json
{
  "companyId": "13b52063-650e-409f-b653-6e45afaa3785",
  "plantId": "938ac61f-afd8-4d4e-bb8d-0e08090fb6cf",
  "horizonStartDate": "2026-11-29",
  "horizonEndDate": "2026-12-18",
  "salesOrderLineIds": ["81e80342-0df3-4ace-a05d-812cdd171ac8"],
  "includeRop": false,
  "itemWarehouseMappings": []
}
```

```http
HTTP 422
Date: Sun, 29 Nov 2026 08:08:52 GMT
X-Trace-Id: f0393bf93a954c4d
```

Các trường phản hồi được ghi nguyên giá trị dưới đây. Lượt này chỉ lưu các trường đã đọc, nên body đầy đủ cần tra bằng trace.

```json
{
  "code": "BUSINESS_RULE_VIOLATION",
  "message": "Request violates a data constraint"
}
```

- **Mong đợi.** Nếu cấu hình của đơn hợp lệ, lượt MRP hoàn tất và trả kết quả phân rã đến mặt bàn và các vật tư cấp dưới cần bù. Nếu cấu hình thiếu hoặc vi phạm quy tắc, BE chỉ ra bản ghi và điều kiện cần sửa.
- **Thực tế.** HTTP 422 lúc **15:08:52 giờ Việt Nam**, với thông điệp ràng buộc chung và chưa có kết quả phân rã. Lượt UI trước đó chọn WH-FG cho bàn và WH-WIP cho mặt bàn cũng trả cùng thông điệp.

**Giả định cần đối chiếu.** Chưa xác định lỗi nằm ở dữ liệu cấu hình hay ở logic xử lý BOM. Lượt đối chiếu riêng trên `SO-000007` cũng trả cùng mã và thông điệp, trace `f53c3ff76d9f451d` lúc 15:16:51. Chưa xác nhận hai lượt có chung nguyên nhân.

## §3 — Đầu ra mong đợi

| # | Yêu cầu đề xuất | Endpoint | Chặn FE? |
|---|---|---|---|
| 1 | Tra trace, xác định chính xác ràng buộc và dòng dữ liệu hoặc nhánh xử lý làm lượt chạy dừng. Nếu dữ liệu sai, cung cấp thay đổi cấu hình cần thiết. Nếu dữ liệu hợp lệ, sửa nhánh xử lý gây lỗi. | `POST /api/v1/planning-runs/commercial` | Có, chặn nghiệm thu TC-03. |
| 2 | Sau khi xử lý nguyên nhân, chạy lại đúng dòng và kỳ ở §2. Khi thiếu bán thành phẩm, kết quả phải có dòng bán thành phẩm và các vật tư cấp dưới cần bù. Đối chiếu gross, tồn đủ điều kiện và net theo BOM lưu của chính lượt đó. | `POST /api/v1/planning-runs/commercial` và `GET /api/v1/planning-runs/{id}/requirements` | Có, chặn xác nhận phân rã nhiều cấp. |

Ví dụ đối soát đề xuất với vật tư có gross 20, nguồn đủ điều kiện 7 và không có nguồn cung hay điều chỉnh khác thì net phải là 13. Số liệu của đơn bàn cần đối chiếu với snapshot BE của lượt nghiệm thu.

## §4 — Hợp đồng lỗi mong đợi

| Tình huống | HTTP | `code` | FE hiển thị |
|---|---:|---|---|
| Đầu vào vi phạm quy tắc nghiệp vụ đã xác định | 422 | `BUSINESS_RULE_VIOLATION` hiện hành | Lý do có thể xử lý được, gồm dòng đơn, mã hàng hoặc cấu hình gây lỗi khi BE cung cấp được. |

## §5 — Cần BE xác nhận

**Các mục dưới đây không cần code, chỉ cần trả lời.**

1. Dòng đơn ở §2 có đủ điều kiện chạy với cấu hình kho mặc định hiện tại không? FE nghiêng về có vì dòng được trả về ở danh sách nhu cầu lập kế hoạch. Cần BE đối chiếu tối thiểu BOM và cấu hình kho. **Chặn chốt hướng sửa và nghiệm thu.**
2. Bản BE có bản vá cho trace này đã được triển khai lên deploy demo chưa? FE sẽ xác nhận trên build BE chỉ rõ trước khi đóng TC-03. **Không chặn FE code, chặn lịch nghiệm thu.**

## §6 — FE đã tự xử lý

FE kiểm kỳ, dòng đơn và quy tắc mapping trước khi gửi. Đã thử cấu hình kho mặc định và chỉ rõ hai kho trên UI. Đã tái hiện qua API để có trace và giữ nguyên form khi lỗi. Chưa đổi mã ứng dụng.

## §7 — Tham chiếu

**Không có tài liệu giao lỗi trước đó cho trace này.** Mã ca nội bộ TC-03. File này chứa đủ dữ liệu tái hiện và trace để BE đối chiếu.

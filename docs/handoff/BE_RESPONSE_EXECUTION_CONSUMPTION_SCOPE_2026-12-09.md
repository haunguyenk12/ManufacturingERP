# Phản hồi BE: phạm vi vật tư tiêu hao trong báo cáo công đoạn

Trả lời `FE_QUESTION_EXECUTION_CONSUMPTION_SCOPE_2026-12-09.md`. Chỉ trả lời, **không đổi code** — đúng phạm vi FE nêu ở §1.

## Kết luận

Vật tư tiêu hao được thiết kế theo **toàn lệnh sản xuất**, không theo công đoạn. Dữ liệu cũng không có chỗ nào gắn vật tư với công đoạn:
dòng BOM (`bom_lines`) và dòng vật tư của lệnh (`work_order_component_lines`) không có cột công đoạn. Vì vậy FE **không cần và không thể**
lọc vật tư theo bước. Dòng nháp nên được làm mới khi người dùng đổi công đoạn (xem §3).

## Trả lời §5

| # | Câu hỏi | Trả lời |
| --- | --- | --- |
| 1 | WIP MATERIALS là nguồn tiêu hao dùng chung cho toàn WO? | **Có.** `GET /v1/work-orders/{W}/wip?section=MATERIALS` trả mọi dòng cấp `POSTED` của lệnh; `unusedQuantity = issued − consumed − returned` tính trên **từng dòng cấp**, không tách theo công đoạn. Endpoint chỉ có tham số `section`. Truy xuất nguồn của phiếu nhập cũng ghi rõ `materialAttribution = WORK_ORDER_LEVEL` (B233) |
| 2 | POST production executions có từ chối `issueLineId` không thuộc `workOrderOperationId` đã chọn? | **Không**, và sẽ không có, vì không có quan hệ vật tư–công đoạn nào để kiểm. Backend chỉ kiểm theo lệnh (B220), xem bảng dưới |

Các lỗi đã có của `consumption[]` (không có mã mới):

| Điều kiện | HTTP | `code` | Trường trong `errors[]` |
| --- | --- | --- | --- |
| `issueLineId` không phải dòng cấp của chính WO | 422 | `RESOURCE_SCOPE_MISMATCH` | `consumption[i].issueLineId` |
| Phiếu cấp chứa dòng đó chưa `POSTED` | 409 | `STATE_CONFLICT` | `consumption[i].issueLineId` |
| Tổng các mục cùng dòng vượt `đã cấp − đã dùng − đã hoàn` | 409 | `PLANNED_QUANTITY_EXCEEDED` | `consumption[i].quantity` |
| Lệnh báo sản lượng từ trước khi có theo dõi công đoạn (`consumptionKnown = false`) | 409 | `PRODUCTION_INPUT_UNKNOWN` | — |

`i` là vị trí **đầu tiên** của dòng cấp đó trong mảng, vì các mục cùng dòng được cộng lại trước khi so.

## Gợi ý cho FE (§6)

- **Ghi rõ phạm vi trên màn hình**, ví dụ *"Materials issued to this work order"*, để người dùng không hiểu nhầm danh sách là vật tư riêng của bước.
- **Làm mới dòng nháp tiêu hao khi đổi công đoạn.** Backend chấp nhận mọi dòng cấp của lệnh ở mọi công đoạn, nhưng lượng tiêu hao được ghi
  vào **đúng lượt báo** gửi đi. Nháp sơn chọn ở `10 · Attach seat` rồi gửi ở `30 · Pack` sẽ ghi sơn cho lượt đóng gói, và không sửa được
  (lượt báo không có đường sửa/đảo).
- **Ghi tiêu hao không bắt buộc theo từng bước** (mảng rỗng hợp lệ), nhưng muốn đóng lệnh thì phần vật tư chưa dùng phải được ghi tiêu hao
  hoặc hoàn kho: checklist đóng lệnh báo `UNUSED_MATERIAL` nếu còn dư. Ghi toàn bộ ở một bước (vd bước cuối) vẫn hợp lệ.

## Về quan sát "công đoạn 20 và 30 không mở form Report output"

Nhiều khả năng đây là luật thứ tự, không phải lỗi: công đoạn sau chỉ nhận đầu vào khi công đoạn trước **đã kết thúc**
(`OPERATION_SEQUENCE_CONFLICT`, B221), và chỉ báo sản lượng được trên phần đầu vào đã nhận. FE có thể kiểm `status` và các số còn lại
của từng công đoạn ở `GET /v1/work-orders/{W}/operations`. Nếu công đoạn 10 đã kết thúc mà 20 vẫn không báo được, gửi lại kèm
`X-Trace-Id` để BE xem.

## Nếu sau này cần vật tư theo công đoạn

Đó là tính năng mới, không phải sửa lỗi: cần gắn dòng BOM với công đoạn của routing (migration), chụp liên kết đó lên lệnh, rồi mới kiểm
được ở POST và lọc được ở WIP. Hiện chưa có trong kế hoạch.

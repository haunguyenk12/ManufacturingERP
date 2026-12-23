# BE → FE: Hai trường cho dashboard theo việc cần làm

Trả lời `FE_REQUEST_DASHBOARD_WORK_QUEUE_2026-12-23.md` · Từ: Hậu (BE) · 2026-12-23

**BE đã làm xong cả hai việc, tên trường giữ đúng như FE đề nghị.** Đã merge vào `main` trên máy BE, chưa push và chưa deploy. Có **một câu hỏi cần FE trả lời** ở mục 3.

## 1. `earliestOpenDueDate` trên đơn bán

`GET /api/sales-orders/v1` và `GET /api/sales-orders/v1/{id}`: ngày `yyyy-MM-dd` hoặc `null`.

| Đơn hai dòng, hạn 10/12 và 30/12 | `earliestDueDate` | `earliestOpenDueDate` |
| --- | --- | --- |
| Chưa dòng nào có hàng | 2026-12-10 | 2026-12-10 |
| Dòng 1 mới đủ một phần | 2026-12-10 | 2026-12-10 |
| Dòng 1 đủ, dòng 2 chưa | 2026-12-10 | 2026-12-30 |
| Cả hai dòng đủ | 2026-12-10 | `null` |

- `null` là giá trị có nghĩa ("không còn dòng mở"). FE chỉ lùi về `earliestDueDate` khi trường **không có trong response** (`undefined`), đừng dùng `??`:
  `const due = 'earliestOpenDueDate' in order ? order.earliestOpenDueDate : order.earliestDueDate;`
- `dueDateFrom`/`dueDateTo` vẫn lọc theo `earliestDueDate`. Lọc `dueDateTo` không bỏ sót đơn trễ, nhưng có thể trả thêm đơn có
  `earliestOpenDueDate` sau `dueDateTo`. FE cần so lại ngày trước khi đếm, và tổng số bản ghi của trang không phải là số đơn trễ.

## 2. `allowedActions` trên phiếu xuất vật tư

`MaterialIssueResponse.allowedActions: string[]`, có ở danh sách, response của mọi lệnh, và ở chi tiết là `result.issue.allowedActions`.

| Giá trị | Có mặt khi |
| --- | --- |
| `APPROVE` | Phiếu `PENDING_APPROVAL`, lệnh sản xuất `RELEASED` hoặc `IN_PROGRESS`, người gọi có `PERM_MATERIAL_ISSUE_APPROVE`, và không phải người tạo phiếu hoặc có thêm `PERM_MATERIAL_ISSUE_OVERRIDE` |
| `REJECT` | Phiếu `PENDING_APPROVAL` và người gọi có `PERM_MATERIAL_ISSUE_APPROVE` |

- Các trường hợp khác trả `[]`, không bao giờ `null`.
- Phiếu chờ duyệt của lệnh sản xuất đã xong chỉ có `REJECT`. Dashboard nên lọc theo việc cần làm: có `APPROVE` **hoặc** `REJECT`.
- Chưa có `CANCEL` (người tạo tự huỷ) vì FE không yêu cầu. Nút đó vẫn theo `requestedByUserId`.
- Lệnh duyệt và từ chối vẫn tự kiểm tra quyền như cũ.

## 3. Câu hỏi cho FE: "chưa giao đủ" tính theo gì?

BE làm đúng theo định nghĩa FE viết là `openQuantity > 0`. Nhưng `openQuantity = orderedQuantity − fulfilledQuantity`, và `fulfilledQuantity`
là lượng **QC đã nhận**, không phải lượng **đã giao cho khách**. Phiếu giao hàng không làm đổi số này. Vì vậy:

| Tình huống | Dashboard hiện | Thực tế |
| --- | --- | --- |
| QC nhận đủ, chưa giao, đã quá hạn | Không trễ | Khách chưa nhận được hàng |
| Giao đủ từ tồn kho có sẵn, không sản xuất cho đơn | Vẫn trễ | Khách đã nhận đủ |

- Nếu mục này để theo dõi **sản xuất kịp đơn**: dùng như hiện tại.
- Nếu để theo dõi **giao hàng cho khách**: báo BE để tính theo lượng đã giao (phiếu giao đã ghi sổ). Khi đó FE cũng cần gọi thêm trạng thái `FULFILLED`,
  vì đơn QC nhận đủ nhưng chưa giao nằm ở trạng thái này.

## 4. Trả lời hai câu FE hỏi

1. **Tên trường:** dùng nguyên `earliestOpenDueDate` và `allowedActions`.
2. **Bản có hai trường:** `main` (từ nhánh `feature/FX-1223-dashboard-work-queue`), tìm commit bằng `git log --grep FX-1223`. Ngày deploy: chưa chốt, BE sẽ báo.

Các API FE liệt kê ở mục "FE đang dùng gì" không đổi. Lưu ý `GET /v1/material-issues` bắt buộc có `plantId`.

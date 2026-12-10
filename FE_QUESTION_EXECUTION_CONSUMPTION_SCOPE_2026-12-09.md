# Xác nhận phạm vi vật tư tiêu hao trong báo cáo công đoạn

## §0. Kết luận

- **Vấn đề** — Cần xác nhận vật tư đã xuất được phép tiêu hao theo toàn lệnh hay bị giới hạn theo công đoạn.
- **Ảnh hưởng** — Production Execution trên VietWood, công nhân chọn công đoạn và dòng vật tư khi báo cáo.
- **Mức ưu tiên** — P2. Phạm vi chưa rõ làm người dùng dễ nhầm khi chọn vật tư.

## §1. Phạm vi

- **Trong phạm vi** — `GET /v1/work-orders/{workOrderId}/wip?section=MATERIALS`, `GET /v1/work-orders/{workOrderId}/operations` và `POST /v1/work-orders/{workOrderId}/production-executions`. Quan hệ giữa `workOrderOperationId`, `issueLineId`, `componentLineId` và `unusedQuantity`.
- **Ngoài phạm vi** — Thay đổi định mức BOM, sửa lệnh hay lịch sử tiêu hao, sửa quyền, điều chỉnh tồn kho và migration. Chưa yêu cầu BE code.
- **Môi trường** — VietWood Bình Dương, FE tại mốc đối chiếu `main` `06a82ca`. SHA Vercel và revision Render chưa xác định.

## §2. Bằng chứng và giới hạn

| Mảnh | Thông tin |
| --- | --- |
| Request thật | Không thu được bản ghi request từ lượt kiểm UI. Chưa gửi POST báo cáo. |
| Response thật | Không thu được nội dung phản hồi API trực tiếp. Bằng chứng dưới đây lấy từ giao diện deploy. |
| X-Trace-Id | Không có. |
| Môi trường và giờ | `https://omniplant.vercel.app`, VietWood Admin, plant Bình Dương, chiều 09/12/2026 (ICT). Giờ của lượt quay PDF không có. |
| ID bản ghi | WO `MRP-71E69CA822DA`, UUID `6d72cdf0-de74-4f24-aa1b-f25a3d6a0411`. Phiếu `MI-B0E16B7B`, lịch sử `PE-AB48FC4B`. UUID operation và issue line không có. |

**Đã kiểm chứng trong hợp đồng FE tiêu thụ:** WIP đọc theo WO và section MATERIALS. Mỗi dòng có `issueLineId`, `componentLineId` và số `unusedQuantity` khi biết được. DTO mà FE đọc chưa chứa ID công đoạn cho dòng vật tư. POST gửi `workOrderOperationId` cho báo cáo và danh sách các cặp `issueLineId` cùng lượng cho tiêu hao.

**Mong đợi:** Người thao tác hiểu phạm vi vật tư và chỉ ghi tiêu hao của báo cáo đang thực hiện.

**Đã thấy trên deploy:** Trong Production Execution của WO trên, `10 · Attach seat` liệt kê `RM-PU-PAINT` còn `0.2` và `RM-CARTON-BOX` còn `2` từ phiếu trên. Chọn sơn, đổi sang `30 · Pack` rồi về `10 · Attach seat`, dòng nháp sơn vẫn có. Công đoạn 20 và 30 không mở form Report output trên WO này. Không gửi báo cáo nên chưa kiểm chứng được validation Backend hay việc nháp xuất hiện ở hai công đoạn đều báo cáo được.

## §3. Đầu ra mong đợi

| # | Đầu ra kiểm được | Endpoint | Chặn FE |
| --- | --- | --- | --- |
| 1 | Backend chốt danh sách WIP MATERIALS có phạm vi WO hay operation. | GET WIP | Chặn lọc bắt buộc theo công đoạn. |
| 2 | Backend xác nhận có hay không validation theo cặp operation và issue line. Nếu có, nêu khóa nối và mã lỗi đã triển khai. | POST production executions | Chặn phần phản hồi riêng khi dòng sai operation. |

## §4. Hợp đồng lỗi mong đợi

Không đề xuất HTTP status hoặc `code` mới trong tài liệu này. Nếu đã có validation theo công đoạn, cung cấp status, `code` trong envelope và trường lỗi để FE hiển thị thông báo sát nguyên nhân. Chuẩn envelope hiện có là `code`, `message`, `result` và `errors` khi được trả.

## §5. Cần BE xác nhận

Các mục dưới đây **không cần code, chỉ cần trả lời**.

1. WIP MATERIALS có được thiết kế là nguồn tiêu hao dùng chung trong toàn WO không? FE nghiêng về **có**, vì GET hiện không có tham số operation — **chặn lọc cứng theo bước**.
2. POST production executions có từ chối một `issueLineId` của đúng WO vì không thuộc `workOrderOperationId` đã chọn không? FE nghiêng về **chưa có ràng buộc đó**, vì projection hiện chưa cấp quan hệ vật tư và công đoạn — **chặn quy tắc lọc và thông báo lỗi tương ứng**.

## §6. FE đã tự xử lý

FE hiện giới hạn lựa chọn theo dòng có số chưa dùng và gửi ID dòng xuất nguyên gốc. FE có thể sửa hành vi giữ draft khi đổi công đoạn và ghi rõ phạm vi nguồn vật tư ngay trên màn hình. Chưa có thay đổi mã trong lượt lập kế hoạch này.

## §7. Tham chiếu

- **Lỗi FE1.pdf** — Mục 9, ghi nhận cách picker tiêu hao hiển thị khi có bộ chọn công đoạn.
- **BE_RESPONSE_GD_08_2026-10-19.md** — Bối cảnh Work Order và vận hành sản xuất.

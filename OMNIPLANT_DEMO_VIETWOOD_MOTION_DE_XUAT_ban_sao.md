# Đề xuất motion và chú thích cho video demo OmniPlant VietWood

Đi kèm `OMNIPLANT_DEMO_VIETWOOD_KICH_BAN_PHU_DE.md`. Giữ nguyên flow chính (9 cảnh) và mốc dựng 3:30 của file đó;
file này chỉ thêm lớp hình động và chú thích. **Mọi chữ hiện trên video đều tiếng Anh.** Không có thẻ kết.
Chữ trong ngoặc `<…>` điền số thật từ video.

## 1. Thành phần xuyên suốt

| Thành phần | Mô tả | Vị trí |
| --- | --- | --- |
| **Thanh tiến trình** | 5 chặng: *Order · Plan · Produce · Quality · Deliver*. Chặng đang quay sáng, chặng đã qua có dấu ✓, chặng chưa tới mờ. Cảnh 1 → Order; 2–4 → Plan; 5–6 → Produce; 7–8 → Quality (cảnh 8 chuyển sang Deliver khi mở phiếu giao); 9 → cả 5 sáng | Mép trên, cao ≤ 5 % khung hình |
| **Chuỗi chứng từ** | Mỗi khi hệ thống cấp mã, một "thẻ" mã bay từ chỗ mã trên màn hình về chuỗi: `SO` → `MRP` → `WO` → `MI` → `PR` → `Lot` → `DN`. Chỉ hiện 2 giây mỗi lần thêm thẻ rồi thu gọn; hiện đầy đủ ở cảnh 9 | Góc trên phải, dưới thanh tiến trình |
| **Màu trạng thái** | Xanh dương = điểm cần nhìn · Hổ phách = đang chờ (Uncovered, Pending QC) · Xanh lá = đạt / khả dụng · Đỏ = thiếu / bị chặn | Khung viền, nhãn, nền chú thích |
| **Con trỏ** | Phóng to con trỏ, hiệu ứng gợn sóng khi click (xem mục 4 nếu dựng trên video đã quay) | — |

## 2. Quy ước dựng

- **Một chú thích một lúc**, tối đa 6 từ. Hiện bằng mờ dần 0,3 s, giữ ít nhất 2,5 s.
- **Chú thích không vào vùng phụ đề** (18 % dưới cùng) và không che bảng kết quả, mã lô, trạng thái.
- **Zoom tối đa 150 %** (130 % nếu video gốc chỉ 1080p), chuyển động mượt 0,6 s. Không zoom khi con trỏ đang di chuyển nhanh.
- **Tua nhanh** form nhập liệu ×3–4. **Cắt hẳn** màn chờ tải (nối hai đoạn bằng mờ chéo 4 khung hình).
- **Giữ tốc độ thường** ở các con số then chốt và khoảnh khắc hệ thống chặn (cảnh 7).
- **Phông:** *Inter* cho chú thích, thanh tiến trình và thẻ mã.
- **Âm thanh:** nhạc nền nhỏ; tiếng click nhẹ; một âm báo trầm ngắn ở cảnh 7; một âm "đạt" ở cảnh 8.
- **Che thông tin:** làm mờ thanh địa chỉ trình duyệt và tên tài khoản ở góc màn hình nếu không muốn lộ.

## 3. Motion theo cảnh

| Mốc | Cảnh | Motion | Chú thích trên màn hình |
| --- | --- | --- | --- |
| `00:00–00:05` | Mở đầu | Thẻ tiêu đề trên nền mờ của màn Sales Orders: **OmniPlant · VietWood**, dòng phụ *"One order, from demand to delivery"*. Thanh tiến trình trượt vào từ trên | — |
| `00:05–00:15` | 1 · Sales Orders | Tua nhanh form tạo đơn. Khi mở chi tiết đơn: zoom 130 % vào phần đầu đơn. Khung hổ phách quanh `Uncovered = 2`. Thẻ `SO-<mã>` bay về chuỗi | *"No supply yet → needs planning"* |
| `00:15–00:33` | 2 · BOM Tree | Đẩy máy chậm vào cây BOM. Sau khi bung nhánh khung, hiện ba ngoặc nhãn bên trái: *Finished good · Semi-finished · Raw material*. Lần lượt tô sáng định mức của khung (6 thanh gỗ, 8 ốc vít, 0,05 kg keo) | *"Qty per × order qty = material need"* |
| `00:33–00:57` | 3 · Production Estimation (hai lần chạy) | Bộ đếm số chạy lên khi đổi số lượng mục tiêu `<mức đủ>` → `<mức thiếu>`. Nhãn kết luận: xanh lá **Enough**, rồi đỏ **Short** | *"Same product, same warehouses"* |
| `00:57–01:12` | 3 · so sánh | Chia đôi màn hình: trái mức đủ, phải mức thiếu. Khung đỏ quanh dòng vật tư thiếu, khung xanh dương quanh số lượng tối đa | *"Short `<số>` `<vật tư>`"* → *"Max `<số>` chairs from current stock"* |
| `01:12–01:25` | 4 · Material Planning | Tô sáng dòng nhu cầu bằng **đúng màu thẻ `SO`** để người xem nhận ra cùng một đơn. Khung xanh dương quanh đề xuất MAKE `2`. Thẻ `MRP` và `WO-<mã>` (từ `Conversion history`) bay về chuỗi | *"Demand from `SO-<mã>`"* → *"Make 2 → draft work order"* |
| `01:25–01:43` | 5 · Work Orders (BOM, routing) | Lướt dọc sang `Saved bill of materials` rồi `Saved routing`. Đánh số 1-2-3 lên ba công đoạn: lắp mặt ghế → sơn → đóng gói | *"BOM and routing frozen on the order"* |
| `01:43–01:53` | 5 · giữ chỗ, phát hành | Khung quanh bảng vật tư đã giữ theo kho. Nhãn trạng thái của lệnh đổi màu theo từng bước, dừng ở `Released` màu xanh lá | *"Fully reserved → released"* |
| `01:53–02:01` | 6 · Material Issues | Khung xanh lá quanh `Posted`. Thẻ `MI` bay về chuỗi | *"Material actually issued"* |
| `02:01–02:20` | 6 · Production Execution | Quay **một** lần ghi nhận ở tốc độ thường, kèm khung quanh ô tiêu hao. Các công đoạn còn lại tua ×4, kèm bộ đếm góc trái *"Operation 1/3 → 3/3"*. Kết: khung quanh sản lượng đạt `2` và lượng có thể nhập `2` | *"Consumption from the issue"* → *"2 good → 2 to receive"* |
| `02:20–02:28` | 7 · Production Receipts | Thẻ `PR` bay về chuỗi. Nhãn lô màu hổ phách nhấp nháy nhẹ | *"In stock, pending QC"* |
| `02:28–02:37` | 7 · nguồn giao trước QC | **Khoảnh khắc chặn — tốc độ thường, không nhạc.** Làm mờ vùng danh sách nguồn, đặt biểu tượng ổ khoá ở chỗ lô mới lẽ ra xuất hiện. Phát âm báo trầm ngắn. Ghi lại khung hình này để dùng ở cảnh 8 | *"Not QC'd → cannot ship"* |
| `02:37–02:46` | 7 · ghi QC | Khung quanh ô `Accepted quantity = 2` | *"QC decides what is usable"* |
| `02:46–02:55` | 8 · lô khả dụng | Nhãn lô đổi màu hổ phách → xanh lá, khớp đúng lúc trạng thái trên giao diện đổi sang `Available`. Thẻ `Lot <mã>` bay về chuỗi | *"QC passed → available"* |
| `02:55–03:04` | 8 · nguồn giao sau QC | **Ghép hai khung hình cùng góc quay:** đường quét chia đôi màn hình, bên trái là khung hình đã ghi lại ở cảnh 7 (có ổ khoá), bên phải là hiện tại (lô đã có trong nguồn). Giữ 2 giây rồi trở về toàn màn hình | *"Before QC / After QC"* |
| `03:04–03:20` | 8 · Deliveries | Tua nhanh phần điền `2`. Khung xanh lá quanh `Posted`. Thẻ `DN` bay về chuỗi | *"Ship only the QC-passed lot"* |
| `03:20–03:30` | 9 · Sales Orders | Zoom vào phần tổng hợp thực hiện: khung quanh `QC accepted = 2` và `Delivered quantity = 2`. Chuỗi chứng từ mở rộng ra giữa màn hình, các mũi tên sáng lần lượt `SO → MRP → WO → MI → PR → Lot → DN`. Thanh tiến trình sáng cả 5 chặng | *"One order, traced end to end"* |

## 4. Dựng trên video đã quay sẵn

Mọi hiệu ứng ở mục 3 đều là lớp hậu kỳ phủ lên hình, không cần quay lại, trừ các chỗ sau:

| Hiệu ứng | Phụ thuộc vào video gốc | Nếu video gốc không đáp ứng |
| --- | --- | --- |
| Phóng to con trỏ, gợn sóng khi click | Chỉ làm được nếu phần mềm quay lưu con trỏ thành lớp riêng (Screen Studio, Camtasia, FocuSee) | Bỏ phóng to; chỉ đặt tay vòng gợn sóng ở vài cú click quan trọng |
| Zoom 130–150 % | Độ phân giải gốc | Video 1080p xuất 1080p ⇒ giữ ≤ 130 % để chữ không nhoè |
| Ghép trước/sau QC (cảnh 8) | Video có màn nguồn giao **cả trước và sau QC**, cùng kho, cùng vị trí cuộn | Đặt hai ảnh tĩnh cạnh nhau, thu nhỏ còn 48 % mỗi bên, thay cho đường quét |
| Khoảnh khắc chặn (cảnh 7) | Video có quay màn nguồn giao lúc lô còn `Pending QC` | Dùng cảnh kho và nhãn lô đang chờ QC (đúng như kịch bản gốc cho phép), đặt ổ khoá lên nhãn lô |
| Thẻ mã bay về chuỗi | Mã chứng từ hiện rõ trên màn hình ở cảnh tương ứng | Cho thẻ hiện mờ dần tại chỗ chuỗi thay vì bay |
| Chia đôi màn hình cảnh 3 | Có quay **cả hai** kết quả ước tính | Chiếu nối tiếp hai kết quả, mỗi kết quả giữ 4 giây |
| Mốc thời gian mục 3 | Độ dài từng đoạn quay | Co giãn bằng tua nhanh phần nhập liệu; giữ nguyên thứ tự cảnh |
| Làm mờ thanh địa chỉ, tên tài khoản | Màn hình có cuộn hay không | Có cuộn ⇒ dùng tính năng bám theo chuyển động (tracking) của trình dựng |

## 5. Cần kiểm trước khi quay (rút từ lượt chạy thử ngày 07/12)

- **Kho thành phẩm phải có tồn ghế bằng 0.** Bộ VietWood mới seed có sẵn 10 ghế (lô `CHAIR-L001`) ở `WH-FG`. Khi đó MRP sẽ lấy tồn ra đáp ứng đơn 2 ghế và **không** đề xuất sản xuất gì. Ngoài ra, nếu release lệnh khi kho còn ghế thì không chốt giá thành và đóng lệnh được.
- **Confirm đơn không tự giữ chỗ hàng có sẵn**, nên `Uncovered = 2` ở cảnh 1 là đúng khi kho bằng 0.
- **Cảnh 6 phải ghi tiêu hao ở mỗi lần báo sản lượng.** Nếu bỏ qua, checklist đóng lệnh báo vật tư chưa dùng. Chỉ ảnh hưởng nếu bạn chốt giá thành; kịch bản hiện để bước đó là tuỳ chọn.

## 6. Còn chờ bạn quyết

- **Phụ đề:** file kịch bản gốc ghi phụ đề tiếng Việt. Nếu "toàn bộ nội dung là tiếng Anh" gồm cả phụ đề thì cần dịch khối `.srt`.
- **Hiệu ứng ghép trước/sau QC** ở cảnh 8: giữ hay bỏ.

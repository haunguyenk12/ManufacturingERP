# Kịch bản clip demo OmniPlant – Capstone Project 3 (khoảng 3 phút)

## Ý tưởng chính

**"Một đơn hàng đi hết vòng khép kín, vấp phải các rào chắn của hệ thống."**

- **Kể theo một đơn hàng, không kể theo menu.** Khách Blue Sea Hotel đặt 20 ghế ăn (FG-DINING-CHAIR). Toàn clip đi theo đơn này qua từng vai trò, giống chuỗi SO-000002 trong báo cáo (mục 4.3–4.4).
- **Bản đồ tiến độ ở góc màn hình.** Dùng sơ đồ vòng khép kín `docs/reports/slides/capstone-closed-loop.png`. Bước đang demo được làm sáng; cuối clip cả vòng sáng.
- **Ưu tiên các khoảnh khắc "hệ thống nói KHÔNG".** Đây là phần đáng xem nhất, vì cho thấy hệ thống chặn sai sót chứ không chỉ lưu dữ liệu.
- **Tua nhanh phần nhập liệu (2–4 lần), phóng to con số then chốt.** Ví dụ: net requirement của MRP, bốn chỉ số tiến độ đơn hàng.
- **Đổi vai trò bằng cắt cảnh.** Không quay cảnh đăng nhập; lời thoại hoặc phụ đề nói đang là vai trò nào.

## Tài khoản demo và quyền của từng tài khoản

> 🔴 File này có mật khẩu. **Không commit, không gửi công khai.** Nếu bản deploy còn mở sau buổi bảo vệ, nên đổi mật khẩu demo sau khi quay xong.

- **Địa chỉ:** https://omniplant.vercel.app (frontend, Vercel). Backend chạy trên Render.
- **Công ty / nhà máy:** VIETWOOD, plant **Binh Duong** (chọn ở bộ chọn plant sau khi đăng nhập). Giao diện để **English**.
- **Mật khẩu chung của 8 tài khoản nghiệp vụ:** `VietWood@2026`. Đây là giá trị mặc định khi seed bộ VietWood (`DEMO_PASSWORD` trong `scripts/demo-capstone2/catalogue.sh`). Nếu nhóm đã seed với mật khẩu khác thì thay vào đây.
- **Tài khoản `admin`:** không dùng trong clip. Mật khẩu nằm ở biến `APP_BOOTSTRAP_ADMIN_PASSWORD` của môi trường deploy, không ghi vào file này.

| Tài khoản | Vai trò | Dùng ở cảnh | Làm được | **Không** làm được |
|---|---|---|---|---|
| `sales` | Sales Officer, plant Binh Duong | 1, 6 | Tạo, sửa, confirm đơn bán; lập và ghi sổ hoá đơn; ghi nhận thanh toán | Ghi sổ phiếu giao; xem giá mua; mở cấp vật tư, đơn mua |
| `planner` | Production Planner | 2 | Chạy MRP; chuyển đề xuất **MAKE** thành lệnh sản xuất; xem tải công suất | Chuyển đề xuất **BUY** thành đơn mua; duyệt; QC |
| `buyer` | Purchasing Officer | 2–3 | Chuyển đề xuất **BUY** thành đơn mua nháp; confirm đơn mua; quản lý nhà cung cấp | Ghi sổ phiếu nhận hàng; quyết định QC |
| `storekeeper` | Storekeeper | 3, 5, 6 | Tạo và ghi sổ phiếu nhận hàng (vào HOLD); cấp và nhận lại vật tư; tạo phiếu nhập thành phẩm; tạo và ghi sổ phiếu giao | Quyết định QC; duyệt phiếu nhập thành phẩm hoặc yêu cầu vượt định mức |
| `inspector` | QC Inspector | 3, 5 | QC hàng mua; QC thành phẩm (chấp nhận / loại theo số lượng, kèm lý do) | Ghi sổ hoặc duyệt phiếu nhập |
| `supervisor` | Production Supervisor | 4, 5, 7 | Giữ chỗ vật tư; release lệnh; cấp vật tư; duyệt phiếu nhập thành phẩm; tính giá thành và đóng lệnh | Tự duyệt yêu cầu vượt định mức **của chính mình**; QC; bán hàng, mua hàng |
| `worker` | Production Worker | 4 | Xem lệnh; báo sản lượng tốt / phế / làm lại và thời gian từng công đoạn | Duyệt bất cứ gì; cấp vượt định mức |
| `director` | Plant Director | 4 | Duyệt yêu cầu cấp vượt định mức; duyệt phiếu nhập thành phẩm; chốt giá thành và đóng lệnh khi đã có bản tính xem trước; xem mọi phân hệ nghiệp vụ | Tạo chứng từ bán, mua, kho; xem nhật ký audit; tự tính bản xem trước giá thành |
| `sales.dongnai` | Sales Officer, **chỉ plant Dong Nai** | Kết | Mở đơn của Dong Nai (vd `SO-XPLANT-DN`) | Mở đơn của Binh Duong: thấy **"Insufficient permissions"** |

`sales.dongnai` được tạo bằng `scripts/demo-capstone2/qa-cross-plant.sh`, với mật khẩu `QA_USER_PASSWORD` nếu có đặt, nếu không thì dùng chung mật khẩu demo ở trên. Kiểm tra đăng nhập được trước khi quay.

### Hướng dẫn cho Claude khi quay

- **Đánh thức backend trước:** mở trang đăng nhập và chờ cho đến khi đăng nhập được. Render Free ngủ sau 15 phút không có truy cập, và lần gọi đầu mất khoảng một phút.
- **Mỗi cảnh dùng đúng tài khoản ở bảng trên.** Đăng xuất rồi đăng nhập tài khoản khác giữa các cảnh; **không quay** cảnh gõ mật khẩu.
- **Chỉ thao tác trong plant Binh Duong**, trừ cảnh kết với `sales.dongnai`.
- **Ở cảnh kết,** mở đơn Binh Duong vừa tạo ở cảnh 1 bằng đường dẫn trực tiếp (copy URL chi tiết đơn từ phiên `sales`), vì `sales.dongnai` không thấy đơn đó trong danh sách.
- **Không đổi mật khẩu, không sửa vai trò, quyền, người dùng hay danh mục,** và không xoá hoặc huỷ chứng từ có sẵn của bộ VietWood. Chỉ tạo các chứng từ cần cho kịch bản.
- **Khi bị chặn ở chỗ kịch bản muốn bị chặn** (HOLD, release, vượt định mức, khác plant), quay lại thông báo rồi đi tiếp. **Khi bị chặn ở chỗ khác,** dừng lại và báo nhóm, không tìm cách vượt qua.
- **Cấp vượt định mức:** yêu cầu do `supervisor` hoặc `storekeeper` tạo, `director` duyệt. Người tạo không tự duyệt được.
- **Đóng lệnh:** `supervisor` tính bản xem trước giá thành rồi chốt và đóng. Lệnh chỉ đóng được khi QC thành phẩm đã xong và vật tư dư đã trả hết.

## Kịch bản theo cảnh

| Thời gian | Cảnh | Vai trò | Thao tác trên giao diện | Điểm nhấn (phóng to / chú thích) |
|---|---|---|---|---|
| 0:00–0:15 | **Mở đầu** | — | Bản đồ vòng khép kín toàn màn hình, chữ: *"Can the workshop deliver 20 chairs on time?"* | Đặt vấn đề. Không đăng nhập, không lướt menu |
| 0:15–0:35 | **1. Nhận đơn** | Sales Officer | Tạo đơn cho Blue Sea Hotel, 20 ghế × VND 900,000 → Confirm | Hệ thống tự giữ chỗ hàng có sẵn; phần còn thiếu chuyển cho MRP |
| 0:35–0:55 | **2. Lập kế hoạch** | Production Planner → Purchasing Officer | `planner` chạy commercial MRP cho dòng đơn → chuyển đề xuất MAKE thành lệnh sản xuất; `buyer` chuyển đề xuất BUY thành đơn mua → confirm | Phóng to: MAKE 10 ghế, BUY thùng carton; đơn mua đang mở đã được trừ vào nhu cầu |
| 0:55–1:20 | **3. Nhận hàng và QC đầu vào** | Storekeeper → QC Inspector | Nhận hàng theo đơn mua → lô vào **HOLD** → thử cấp lô đó cho sản xuất → **bị chặn** → QC chấp nhận/loại theo số lượng → lô con **AVAILABLE** / **REJECTED** | Rào chắn 1: hàng chưa QC không dùng được |
| 1:20–1:45 | **4. Sản xuất** | Production Supervisor → Production Worker → Plant Director | Thử release lệnh → **bị chặn** vì chưa giữ đủ vật tư → giữ đủ 100% → release → cấp vật tư theo lô → Worker báo sản lượng → yêu cầu cấp vượt định mức → Plant Director duyệt | Rào chắn 2: release cần đủ 100% vật tư. Rào chắn 3: cấp vượt định mức phải được duyệt |
| 1:45–2:05 | **5. Nhập thành phẩm và QC** | Storekeeper → Production Supervisor → QC Inspector | Tạo phiếu nhập thành phẩm → duyệt (HOLD) → QC thành phẩm | Chỉ lô đã QC đạt mới hiện làm nguồn giao hàng |
| 2:05–2:30 | **6. Giao hàng, hoá đơn, thu tiền** | Storekeeper → Sales Officer | Giao 2 lần (vd 4 + 3 ghế) → lập 2 hoá đơn → một khoản thanh toán trả cho cả hai | **Cao trào:** màn hình tiến độ đơn với 4 con số tách riêng (QC đạt, đã giao, đã lập hoá đơn, đã thu) |
| 2:30–2:45 | **7. Giá thành và đóng lệnh** | Production Supervisor | Mở checklist đóng lệnh → tính giá thành → các mục chuyển xanh → chốt và đóng lệnh | Giá thực tế so với kế hoạch; lệnh chuyển **Closed**; đóng lệnh không cần chờ khách trả tiền |
| 2:45–3:00 | **Kết** | Sales Officer (Đồng Nai) | Mở đơn của Bình Dương → **"Insufficient permissions"**; cắt sang bản đồ vòng sáng toàn bộ | Rào chắn 4: phân quyền theo nhà máy. Câu chốt: *"One loop, many roles, a control at every step."* |

## Gợi ý lời thoại (tiếng Anh, mỗi cảnh một câu)

| Cảnh | Lời thoại |
|---|---|
| Mở đầu | *"A hotel orders 20 dining chairs. Let's follow that order through OmniPlant."* |
| 1 | *"The sales officer confirms the order; stock on hand is reserved first, and only the shortfall goes to planning."* |
| 2 | *"MRP plans only what is missing: make ten chairs, buy the cartons, and count the purchase order already on the way."* |
| 3 | *"Received goods wait on hold. Until QC accepts them, nobody can use them."* |
| 4 | *"A work order is released only when all its material is reserved, and an issue above the BOM needs the plant director's approval."* |
| 5 | *"Finished chairs are held again until they pass quality control."* |
| 6 | *"Delivery, invoicing and payment happen in parts, and the order keeps four separate progress figures."* |
| 7 | *"Before closing, the system checks every quantity and freezes the actual cost against the standard."* |
| Kết | *"Every role sees only its own plant. One loop, many roles, a control at every step."* |

## Chuẩn bị trước khi quay

- **Dữ liệu:** dùng bộ VietWood trên bản deploy. Chuẩn bị sẵn những trạng thái cần cho các cảnh rào chắn: lô đang HOLD, lệnh chưa giữ đủ vật tư, đơn của plant Đồng Nai. Quay từng cảnh riêng rồi ghép, để không phải chờ hệ thống.
- **Đánh thức máy chủ:** mở bản deploy vài phút trước khi quay. Render Free ngủ sau 15 phút không có truy cập, và lần gọi đầu mất khoảng một phút.
- **Không quay cảnh gõ mật khẩu.** Chuyển vai trò bằng cắt cảnh.
- **Giao diện tiếng Anh,** cửa sổ 1280 × 720 hoặc lớn hơn, zoom 100%, cho khớp ảnh trong báo cáo.
- **Phụ đề** cho mọi lời thoại, vì giảng viên có thể xem không bật tiếng. Nhạc nền nhỏ.
- **Tua nhanh** phần nhập form (2–4 lần); giữ tốc độ thường ở các khoảnh khắc bị chặn và các con số then chốt.
- **Số chứng từ** khi quay lại sẽ khác các số trong báo cáo (vd không còn là SO-000002). Không cần khớp; chỉ cần đúng luồng.

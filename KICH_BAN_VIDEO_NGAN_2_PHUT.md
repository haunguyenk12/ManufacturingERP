# Kịch bản video ngắn OmniPlant · 2 phút 05 giây

**Ý tưởng:** chỉ quay 5 chức năng cốt lõi, bỏ mọi thao tác nhập liệu. Các bước nối vẫn phải làm, nhưng làm **ngoài hình**.

**Câu chuyện:** khách sạn Blue Sea đặt 20 ghế, kho chỉ có 10. Nhà máy làm thêm 10 ghế, và **một mặt ghế bị rách** ở giữa chừng. Cuối video, chính mặt ghế đó giải thích vì sao giá thành cao hơn kế hoạch.

Chữ trên video dùng tiếng Anh, không có thẻ kết.

## 1. Năm chức năng được làm nổi bật

| Chức năng | Người xem cần hiểu | Cảnh |
|---|---|---|
| **Hoạch định vật tư (MRP)** | Hệ thống tự tính cần làm thêm bao nhiêu | 1 |
| **Giữ vật tư trước khi sản xuất** | Chưa đủ vật tư thì không được bắt đầu | 2 |
| **Duyệt cấp vượt định mức** | Lấy thêm vật tư phải có người khác duyệt | 3 |
| **Kiểm tra chất lượng (QC)** | Có trong kho nhưng chưa đạt QC thì không được giao | 4 |
| **Giá thành thực tế** | Biết lệch bao nhiêu và vì sao | 6 |

## 2. Kịch bản dựng

| Mốc | Cảnh | Hình | Chú thích trên hình | Lời đọc hoặc phụ đề |
|---|---|---|---|---|
| **0:00–0:10** | **0 · Vấn đề** | Kho: `FG-DINING-CHAIR` = 10 (4 giây) → đơn bán 20 ghế đã xác nhận (6 giây) | **20 ordered · 10 in stock** | *Blue Sea Hotel orders twenty dining chairs. The warehouse has only ten.* |
| **0:10–0:38** | **1 · MRP** | Cây BOM của ghế (5 giây) → kết quả MRP, zoom dòng ghế 20 / 10 / 10 (15 giây) → tạo lệnh sản xuất nháp (8 giây) | **Need 20 − Stock 10 = Make 10** | *OmniPlant subtracts the stock, breaks the chair down into its materials, and checks each one. The answer: make ten more. One click creates the work order.* |
| **0:38–0:56** | **2 · Giữ vật tư** | Bấm Release → bị từ chối (6 giây) → Reserve, đủ 4 dòng (6 giây) → Release thành công (6 giây) | 🔴 **Materials not reserved** → 🟢 **Released** | *The supervisor tries to start, and the system says no. Only when every material is reserved can production begin.* |
| **0:56–1:16** | **3 · Sự cố** | Phiếu xuất bổ sung 1 mặt ghế, chờ duyệt (7 giây) → `director` duyệt (5 giây) → báo sản lượng: 10 đạt, 11 mặt ghế đã dùng (8 giây) | 🟠 **1 extra seat → needs approval** | *A seat tears on the line. Taking one more needs the plant director's approval, and the extra seat is recorded against this order.* |
| **1:16–1:38** | **4 · QC** ⭐ | Màn giao hàng: danh sách lô **trống** (7 giây) → QC đạt 10 (6 giây) → màn giao hàng: lô **xuất hiện** (9 giây) | 🔴 **Before QC: cannot ship** → 🟢 **After QC: ready to ship** | *The new chairs are in the warehouse, but they cannot be shipped. Once quality control accepts them, the lot appears.* |
| **1:38–1:48** | **5 · Giao và thu tiền** | Chi tiết đơn: đã giao 20, còn nợ 0 | **20 delivered · VND 18M collected** | *Twenty chairs delivered. Eighteen million dong collected.* |
| **1:48–2:05** | **6 · Giá thành** | Bảng giá thành, zoom dòng vật tư rồi dòng tổng | **+151K over plan · 150K = 1 torn seat** | *The order cost about one hundred fifty-one thousand dong more than planned. Nearly all of it is that one torn seat. OmniPlant shows not just how much, but why.* |

Giữ hình bảng giá thành thêm 2 giây rồi mờ dần về đen.

**Cảnh 4 là cao trào:** đặt hai hình trước và sau QC cạnh nhau 2 giây, tắt nhạc ở hình "trống".

## 3. Cách quay: làm một lượt, chỉ bấm ghi ở chỗ 🎬

Chi tiết từng nút bấm xem các cảnh cùng nội dung trong [KICH_BAN_DEMO_HE_THONG.md](KICH_BAN_DEMO_HE_THONG.md). Mỗi 🎬 lưu thành một clip riêng.

| # | Tài khoản | Việc cần làm | Quay | Dùng ở cảnh |
|---:|---|---|---|---|
| 1 | `storekeeper` | Mở kho, chỉ vào 10 ghế | 🎬 | 0 |
| 2 | `sales` | Tạo đơn: Blue Sea Hotel, 20 `FG-DINING-CHAIR`, đơn giá 900000, ngày cần hôm nay + 14 → Xác nhận | | |
| 3 | `sales` | Mở chi tiết đơn vừa xác nhận | 🎬 | 0 |
| 4 | `planner` | Mở cây BOM của ghế | 🎬 | 1 |
| 5 | `planner` | Chạy Commercial MRP đến hôm nay + 21, **chỉ chọn dòng 20 ghế vừa tạo** → xem kết quả → tạo lệnh 10 ghế | 🎬 | 1 |
| 6 | `storekeeper` | 🔴 **Giao 10 ghế cũ** lô `CHAIR-L001` → Ghi sổ | | |
| 7 | `supervisor` | Release (bị từ chối) → Reserve → Release | 🎬 | 2 |
| 8 | `storekeeper` | Xuất vật tư theo định mức: 10 khung, 10 mặt ghế, 1 lít sơn, 10 thùng → Ghi sổ | | |
| 9 | `storekeeper` | Lập phiếu xuất bổ sung 1 mặt ghế, lý do Damage | 🎬 | 3 |
| 10 | `director` | Duyệt phiếu bổ sung | 🎬 | 3 |
| 11 | `supervisor` | Công đoạn 10: nhận đầu vào 10, ghi đạt 10, **37 phút**, đã dùng 10 khung + 11 mặt ghế → Kết thúc | 🎬 | 3 |
| 12 | `supervisor` | Công đoạn 20: **135 phút**, đã dùng 1 lít sơn → Kết thúc. Công đoạn 30: **23 phút**, đã dùng 10 thùng → Kết thúc | | |
| 13 | `storekeeper` | Lập phiếu nhập 10 ghế vào `WH-FG`, lô `BLUESEA-L001` → Gửi duyệt | | |
| 14 | `supervisor` | Duyệt phiếu nhập | | |
| 15 | `storekeeper` | Mở tạo phiếu giao: danh sách lô trống → thoát, không lưu | 🎬 | 4 |
| 16 | `inspector` | QC: đạt 10, loại 0 | 🎬 | 4 |
| 17 | `storekeeper` | Mở lại tạo phiếu giao: lô đã xuất hiện | 🎬 | 4 |
| 18 | `storekeeper` | Giao 10 ghế mới → Ghi sổ | | |
| 19 | `sales` | Lập hóa đơn cho cả hai phiếu giao → Ghi sổ. Thu 18000000 → Ghi sổ | | |
| 20 | `sales` | Mở chi tiết đơn | 🎬 | 5 |
| 21 | `supervisor` | Tính thử giá thành, mở bảng kế hoạch và thực tế | 🎬 | 6 |

### Bốn điều dễ làm hỏng lượt quay

1. **Bước 6 phải làm trước bước 7.** Sai thứ tự thì không chốt được giá thành.
2. **Bước 11 và 12 phải ghi đủ vật tư và đúng số phút**, giờ bắt đầu và kết thúc đặt trong quá khứ. Sai thì số ở cảnh 6 không khớp.
3. **Dùng `supervisor` để báo sản lượng**, không dùng `worker`.
4. **Bước 20 chỉ zoom vào số đã giao và số còn nợ.** Đơn vẫn hiện "Partially fulfilled" vì trạng thái đó chỉ đếm ghế sản xuất cho đơn; để lộ ra sẽ gây khó hiểu.

Trước khi quay phải nạp lại dữ liệu VietWood sạch. Quay hỏng thì nạp lại rồi quay từ bước 1.

### Số phải thấy ở bước 21

| | Kế hoạch | Thực tế | Chênh lệch |
|---|---:|---:|---:|
| Vật tư | 5.020.000 | 5.170.000 | **+150.000** |
| **Tổng** | **5.305.139** | **5.456.083** | **+150.944** |

## 4. Nếu cần ngắn hơn nữa

Còn khoảng **1 phút 35 giây**: bỏ cảnh 2 và cảnh 5 khỏi bản dựng. Câu chuyện vẫn liền mạch: thiếu hàng → MRP → mặt ghế rách → QC → giá thành.

Không bỏ cảnh 3 nếu vẫn giữ cảnh 6, vì cảnh 3 là nguyên nhân của con số chênh lệch.

## 5. Phạm vi đã kiểm chứng

Các bước và số liệu trên đã chạy thử qua API ngày 10/12/2026, trên một bản sao dữ liệu VietWood sạch. **Chưa chạy trên giao diện**, nên cần kiểm tra trước hai chỗ:

- **Bước 7:** giao diện có thể khóa nút Release thay vì hiện lỗi. Nếu vậy, quay nút bị khóa và giữ nguyên chú thích.
- **Bước 15:** danh sách lô trống có thể hiện thành một dòng thông báo. Quay đúng những gì hiện ra.

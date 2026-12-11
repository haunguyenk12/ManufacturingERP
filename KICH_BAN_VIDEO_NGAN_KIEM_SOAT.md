# Kịch bản video ngắn OmniPlant · 2 phút

**Cách làm:** 8 clip ngắn, mỗi clip giới thiệu **một tính năng cốt lõi**. Các clip không nối thành một câu chuyện, nên có thể quay rời, quay lại từng clip hoặc đổi thứ tự.

Phần lớn quay ngay trên **dữ liệu VietWood có sẵn**, không phải tạo đơn hàng mới. Chữ trên video dùng tiếng Anh, không có thẻ kết.

## 1. Bản dựng

| Mốc | Tính năng | Tên hiện trên hình | Chú thích | Lời đọc hoặc phụ đề |
|---|---|---|---|---|
| 0:00–0:06 | Mở đầu: Dashboard | **OmniPlant** | *Manufacturing, under control* | *OmniPlant runs the factory floor, from planning to quality.* |
| 0:06–0:18 | **1 · Định mức nhiều cấp** | **Multi-level BOM** | *One chair, every part* | *Every product is broken down to its smallest screw.* |
| 0:18–0:33 | **2 · Phát hiện thiếu vật tư** | **Shortage detection** | 🟢 *20: ready* → 🔴 *60: short* | *Can we build twenty? Yes. Sixty? No, and the system shows exactly what is missing.* |
| 0:33–0:51 | **3 · Hoạch định vật tư** | **Material planning** | *Need 20 − Stock 10 = Make 10* | *A customer needs twenty chairs, and ten are in stock. The plan says: make ten more, and buy what runs low.* |
| 0:51–1:07 | **4 · Giữ vật tư trước khi sản xuất** | **Material reservation** | 🔴 *Not reserved* → 🟢 *Released* | *No materials, no start. Work begins only when every part is reserved.* |
| 1:07–1:21 | **5 · Duyệt cấp vượt định mức** | **Approval control** | 🟠 *Over BOM → needs approval* | *Need one part more than planned? The plant director has to approve it.* |
| 1:21–1:39 | **6 · Kiểm tra chất lượng** ⭐ | **Quality gate** | 🔴 *Before QC: cannot ship* → 🟢 *After QC: ready* | *Finished goods are in the warehouse, but they cannot ship. Not until quality control says yes.* |
| 1:39–1:49 | **7 · Phân quyền theo nhà máy** | **Plant-level access** | *Same role · Different plant* | *Same role, different plant, different data.* |
| 1:49–2:00 | **8 · Nhật ký thao tác** | **Audit trail** | *Who · What · When* | *And every decision has a name and a time.* |

**Clip 6 là điểm nhấn:** đặt hai hình trước và sau QC cạnh nhau 2 giây, tắt nhạc ở hình "trống".

**Cần ngắn hơn:** bỏ clip 2 và 7, còn khoảng 1 phút 35 giây.

## 2. Cách quay từng clip

Trước khi quay, nạp lại dữ liệu VietWood sạch. Clip 1, 2, 7 chỉ xem, quay lại bao nhiêu lần cũng được.

### Clip 1 · Định mức nhiều cấp · `planner`

Bill of Materials → mở `FG-DINING-CHAIR`, bản A → Tree View. Dừng ở nhánh `SFG-CHAIR-FRAME` đang bung, thấy thanh gỗ, ốc vít và keo.

### Clip 2 · Phát hiện thiếu vật tư · `planner`

Production Estimation → chọn `FG-DINING-CHAIR`, mọi kho.

1. Nhập **20** → Run Estimation → hình "ready".
2. Nhập **60** → Run Estimation → hình "blocked". Zoom vào dòng thùng carton và cột Shortage (kho chỉ có 45 thùng).

### Clip 3 · Hoạch định vật tư · `planner`

Material Planning → Commercial MRP, từ hôm nay đến hôm nay + 21. **Chỉ chọn dòng 20 ghế của `SO-0001`** → chạy → zoom dòng ghế: cần 20, có 10, làm 10.

*Cuối clip, chuyển dòng ghế thành lệnh sản xuất nháp 10 ghế để dùng cho clip 4.*

### Clip 4 · Giữ vật tư · `supervisor`

Work Orders → mở lệnh nháp 10 ghế (nếu giao diện yêu cầu thì bấm Plan trước).

1. Bấm **Release** → bị từ chối.
2. Bấm **Reserve available materials** → 100%.
3. Bấm **Release** lại → Released.

### Clip 5 · Duyệt vượt định mức · `storekeeper` → `director`

Dùng `WO-0002` đang sản xuất 5 bàn, đã cấp đủ 20 chân bàn.

1. `storekeeper`: Material Issues → phiếu **bổ sung** cho `WO-0002`, thêm **1 `RM-TABLE-LEG`**, lý do Damage → phiếu chờ duyệt.
2. `director`: mở phiếu → Duyệt.

### Clip 6 · Kiểm tra chất lượng ⭐ · `storekeeper` → `inspector` → `storekeeper`

`WO-0002` đã đóng gói xong 2 bàn nhưng chưa nhập kho.

**Chuẩn bị ngoài hình:** `storekeeper` lập phiếu nhập **2 bàn** cho `WO-0002` vào `WH-FG`, lô `TABLE-L001` → Gửi duyệt. `supervisor` duyệt.

1. `storekeeper`: tạo phiếu giao cho `SO-0001`, dòng bàn → danh sách lô **trống**. Thoát, không lưu.
2. `inspector`: QC thành phẩm → đạt 2, loại 0.
3. `storekeeper`: mở lại đúng màn hình đó → lô **xuất hiện**. Thoát, không lưu.

Giữ nguyên kích thước cửa sổ và vị trí cuộn ở bước 1 và 3 để ghép hai hình.

### Clip 7 · Phân quyền theo nhà máy · `sales` và `sales.dongnai`

Mỗi tài khoản mở danh sách đơn bán, cùng kích thước cửa sổ, rồi chia đôi màn hình: Bình Dương có `SO-0001`, Đồng Nai chỉ có `SO-XPLANT-DN`.

### Clip 8 · Nhật ký · `admin`

**Quay sau clip 5 và 6** để có dòng mới. Audit Logs → zoom lần lượt ba dòng (tên thao tác trên giao diện có thể khác):

| Người | Thao tác |
|---|---|
| `storekeeper` | `MATERIAL_ISSUE_POSTED` |
| `director` | `MATERIAL_ISSUE_APPROVED` |
| `inspector` | `PRODUCTION_QC_DECIDED` |

Làm mờ cột địa chỉ IP nếu có.

## 3. Những phần phụ thuộc nhau

Chỉ có hai chỗ, còn lại quay theo thứ tự nào cũng được:

- **Clip 4** cần lệnh nháp tạo ở cuối clip 3.
- **Clip 8** cần quay sau clip 5 và 6.

## 4. Cần thử trước khi quay

Kịch bản này đối chiếu từ mã nguồn và danh sách dữ liệu VietWood, **chưa chạy thử trên giao diện**. Nên thử trước:

- **Clip 4:** nút Release có thể bị khóa thay vì hiện lỗi. Nếu vậy, quay nút bị khóa.
- **Clip 6:** danh sách lô trống có thể hiện thành một dòng thông báo. Quay đúng những gì hiện ra.
- **Clip 8:** Audit Logs có hiện tên người thực hiện không.

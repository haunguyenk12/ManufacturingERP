# Kịch bản demo OmniPlant

**Thời lượng:** khoảng 16 phút · **Bộ dữ liệu:** VietWood, nhà máy Bình Dương · **Hình thức:** thao tác trực tiếp trên hệ thống

## 1. Câu chuyện

> Khách sạn **Blue Sea** đặt **20 ghế ăn**. Kho chỉ còn **10 ghế**. Nhà máy phải giao đủ 20 ghế.

Cả buổi demo đi theo **một đơn hàng duy nhất**: giao ngay 10 ghế có sẵn, sản xuất thêm 10 ghế, giao nốt, thu tiền và chốt giá thành.

**Thông điệp cần người xem nhớ:** hệ thống không chỉ ghi lại dữ liệu, mà **chặn sai sót ở từng bước**. Trong kịch bản có 4 lần hệ thống nói "không":

| | Hệ thống chặn | Cảnh |
|---|---|---|
| 🛑 1 | Chưa giữ đủ vật tư thì không phát hành được lệnh | 5 |
| 🛑 2 | Cấp vật tư vượt định mức phải có người khác duyệt | 6 |
| 🛑 3 | Ghế chưa qua kiểm tra chất lượng thì không giao được | 7 |
| 🛑 4 | Nhân viên nhà máy khác không xem được đơn hàng | 10 |

## 2. Chuẩn bị

### Trước buổi demo một ngày

- [ ] **Nạp lại dữ liệu sạch** bằng `scripts/demo-capstone2/restore-neon.ps1`, rồi khởi động lại backend trên Render. Mỗi lần tập dượt sẽ dùng hết 10 ghế trong kho, nên **tập xong phải nạp lại**.
- [ ] **Tập dượt trọn vẹn một lần trên giao diện.**
- [ ] **Quay sẵn một video dự phòng**, phòng khi mất mạng.

### Trước 30 phút

- [ ] **Đánh thức backend:** mở https://omniplant.vercel.app và chờ đến khi đăng nhập được (lần đầu có thể mất khoảng một phút).
- [ ] **Mở sẵn 8 cửa sổ**, mỗi cửa sổ một hồ sơ trình duyệt riêng, đăng nhập một tài khoản ở bảng dưới và chọn **VIETWOOD · PLANT-BINHDUONG** (riêng `sales.dongnai` chọn PLANT-DONGNAI). Mật khẩu xem ở `docs/demo-capstone2-guide.md`.
- [ ] **Kiểm tra tồn kho** (Kho & vật tư → Kho):

| Vật tư | Kho | Phải có |
|---|---|---:|
| `FG-DINING-CHAIR` – ghế ăn | `WH-FG` | **10** |
| `SFG-CHAIR-FRAME` – khung ghế | `WH-WIP` | 30 |
| `RM-CHAIR-SEAT` – mặt ghế | `WH-RM` | 90 |
| `RM-PU-PAINT` – sơn | `WH-RM` | 17 lít |
| `RM-CARTON-BOX` – thùng carton | `WH-RM` | 45 |

Nếu số khác bảng này, dữ liệu chưa sạch: nạp lại trước khi demo.

### Tài khoản theo cảnh

| Tài khoản | Vai trò | Cảnh |
|---|---|---|
| `sales` | Nhân viên bán hàng | 1, 8 |
| `planner` | Nhân viên kế hoạch | 2 |
| `buyer` | Nhân viên mua hàng | 2, 3 |
| `storekeeper` | Thủ kho | 3, 4, 6, 7, 8 |
| `inspector` | Nhân viên QC | 3, 7 |
| `supervisor` | Quản đốc | 5, 6, 7, 9 |
| `director` | Giám đốc nhà máy | 6 |
| `sales.dongnai` | Bán hàng nhà máy Đồng Nai | 10 |

> **Không dùng `worker`:** tài khoản này báo được sản lượng nhưng không đọc được danh sách vật tư đã cấp, nên không ghi được vật tư đã dùng. Thiếu phần đó thì không đóng được lệnh ở cảnh 9. Dùng `supervisor` thay.

## 3. Kịch bản chi tiết

### Cảnh 0 · Mở đầu (0:00 – 1:00)

**Màn hình:** Dashboard.

> "Thưa thầy cô, khách sạn Blue Sea vừa đặt 20 ghế ăn, nhưng kho chỉ còn 10 ghế. Nhà máy cần trả lời ba câu hỏi: phải làm thêm bao nhiêu, đủ vật tư không, và lúc nào được phép giao. Nhóm em sẽ đi theo đúng đơn hàng này từ lúc nhận đến lúc thu tiền."

---

### Cảnh 1 · Nhận đơn hàng (1:00 – 2:00) · `sales`

**Màn hình:** Bán hàng → Đơn bán hàng (Sales Orders)

1. Tạo nháp: khách **Blue Sea Hotel**, tham chiếu `BLUESEA-DEMO`.
2. Thêm một dòng: `FG-DINING-CHAIR`, số lượng **20**, đơn giá **900000**, ngày cần: hôm nay + 14 ngày.
3. Lưu → **Xác nhận đơn**.

**Phải thấy:** đơn đã xác nhận, tổng tiền **18.000.000 đ**.

> "Nhân viên bán hàng ghi nhận đơn 18 triệu đồng. Ngay khi xác nhận, đơn này trở thành nhu cầu để bộ phận kế hoạch xử lý."

---

### Cảnh 2 · Lập kế hoạch bằng MRP (2:00 – 3:45) · `planner` → `buyer`

**Màn hình:** Hoạch định → Hoạch định vật tư (Material Planning)

1. `planner`: chạy **MRP đơn bán** (Commercial MRP), từ hôm nay đến hôm nay + 21 ngày, **chỉ chọn dòng 20 ghế vừa tạo**.
2. Dừng ở bảng kết quả để giải thích.
3. Chọn dòng ghế → tạo **lệnh sản xuất nháp, 10 ghế**.
4. `buyer`: mở cùng lượt MRP → chọn dòng thùng carton → tạo **đơn mua nháp, 45 thùng**, nhà cung cấp **Saigon Furniture Fittings**.

⚠️ Làm bước 3 và 4 liền nhau. Nếu tồn kho thay đổi ở giữa, lượt MRP có thể hết hiệu lực và phải chạy lại.

**Phải thấy:**

| Vật tư | Cần | Có sẵn | Đề xuất |
|---|---:|---:|---|
| Ghế ăn | 20 | 10 | **Sản xuất 10** |
| Khung ghế | 10 | 30 | Đủ |
| Mặt ghế | 10 | 90 | Đủ |
| Thùng carton | 10 | 45 | **Mua 45** |
| Sơn | 1 lít | 17 lít | Mua 4 lít |

> "MRP trừ 10 ghế có sẵn, nên chỉ đề xuất làm 10 ghế. Từ cấu trúc sản phẩm, hệ thống tính tiếp từng loại vật tư. Riêng thùng carton vẫn đủ cho đơn này, nhưng sau khi dùng sẽ xuống dưới mức tồn tối thiểu 80, nên hệ thống đề nghị mua bù 45 thùng."

---

### Cảnh 3 · Mua hàng và kiểm tra đầu vào (3:45 – 5:45) · `buyer` → `storekeeper` → `inspector`

1. `buyer` – Mua hàng → Đơn mua: mở đơn `PO-MRP-…`, nhập **đơn giá 40000**, lưu → **Xác nhận**. *(Thiếu đơn giá thì không xác nhận được.)*
2. `storekeeper` – Mua hàng → Phiếu nhập hàng mua: tạo phiếu theo đơn trên, nhận **45** → **Ghi sổ**.
3. Mở Kho: chỉ vào **45 thùng đang chờ QC**, chưa tính vào hàng dùng được.
4. `inspector` – Mua hàng → QC hàng mua: **đạt 44, loại 1**, lý do "1 thùng bị móp" → Lưu.

**Phải thấy:** thùng carton dùng được tăng từ **45 lên 89**.

> "Hàng về kho chưa có nghĩa là dùng được. Thủ kho chỉ ghi nhận đã nhận hàng, còn quyết định đạt hay không là của nhân viên QC. Ở đây một thùng bị móp nên bị loại, chỉ 44 thùng được đưa vào sử dụng."

---

### Cảnh 4 · Giao ngay 10 ghế có sẵn (5:45 – 6:30) · `storekeeper`

**Màn hình:** Bán hàng → Giao hàng (Deliveries)

1. Tạo phiếu giao cho đơn vừa tạo, chọn lô **`CHAIR-L001`**, số lượng **10**.
2. Lưu → **Ghi sổ**.

**Phải thấy:** đơn đã giao **10/20**, kho thành phẩm còn **0 ghế**.

> "Khách không phải chờ đủ 20 ghế. Mười ghế có sẵn được giao ngay, và hệ thống ghi rõ chúng thuộc lô nào."

🔴 **Không được bỏ hay dời cảnh này.** Nếu phát hành lệnh khi kho còn ghế cũ thì sẽ không chốt được giá thành ở cảnh 9.

---

### Cảnh 5 · Phát hành lệnh sản xuất (6:30 – 8:00) · `supervisor`

**Màn hình:** Sản xuất → Lệnh sản xuất (Work Orders)

1. Mở lệnh `MRP-…` 10 ghế. Chỉ vào định mức và quy trình đã lưu kèm lệnh.
2. 🛑 Bấm **Phát hành** ngay → **bị từ chối**: *"Cannot release: 4 component(s) not fully reserved"*. *(Giao diện có thể khoá nút thay vì hiện lỗi. Lệnh có thể chuyển sang Blocked, đó là bình thường.)*
3. Bấm **Giữ vật tư** → đủ cả 4 dòng.
4. **Phát hành** lại → thành công.

> "Quản đốc muốn cho chạy ngay, nhưng hệ thống từ chối vì chưa giữ vật tư. Nếu không chặn ở đây, hai lệnh có thể cùng dùng một lô vật tư và xưởng phải dừng giữa chừng. Giữ đủ vật tư xong thì lệnh mới được phát hành."

---

### Cảnh 6 · Cấp vật tư và sản xuất (8:00 – 10:45) · `storekeeper` → `director` → `supervisor`

**Cấp vật tư** – `storekeeper`, Sản xuất → Phiếu xuất vật tư:

1. Lập phiếu xuất cho lệnh, cấp đủ 4 dòng đã giữ: **10 khung, 10 mặt ghế, 1 lít sơn, 10 thùng** → Ghi sổ.
2. 🛑 Một mặt ghế bị rách khi lắp. Lập phiếu xuất **bổ sung**: **1 mặt ghế**, lý do **hư hỏng** (Damage), ghi "Một mặt ghế bị rách khi lắp" → phiếu ở trạng thái **chờ duyệt**.

**Duyệt** – `director`: mở phiếu chờ duyệt → **Duyệt**.

> "Định mức cho 10 ghế chỉ là 10 mặt ghế. Muốn lấy thêm, thủ kho phải nêu lý do và không thể tự duyệt. Phần vượt này sẽ xuất hiện lại trong giá thành."

**Báo sản lượng** – `supervisor`, Sản xuất → Ghi nhận sản xuất. Làm lần lượt ba công đoạn: **Nhận đầu vào 10** → ghi **Đạt 10** kèm vật tư đã dùng → **Kết thúc công đoạn**.

| Công đoạn | Thời gian làm | Vật tư đã dùng |
|---|---|---|
| 10 · Lắp mặt ghế | 37 phút | 10 khung + **11 mặt ghế** (2 dòng: 10 và 1) |
| 20 · Sơn hoàn thiện | 135 phút | 1 lít sơn |
| 30 · Đóng gói | 23 phút | 10 thùng |

⚠️ Nhập giờ bắt đầu và kết thúc **trong quá khứ**, ví dụ 37 phút: 08:00 → 08:37. **Không được bỏ sót vật tư đã dùng**, nếu không sẽ không đóng được lệnh ở cảnh 9.

**Phải thấy:** sau công đoạn 30, lệnh chuyển **Completed**, đạt 10 ghế.

> "Mỗi công đoạn ghi lại số ghế đạt, thời gian và vật tư đã dùng. Công đoạn sau chỉ nhận việc khi công đoạn trước đã kết thúc."

💡 *Để tiết kiệm thời gian: thao tác chậm ở công đoạn 10, hai công đoạn sau làm nhanh.*

---

### Cảnh 7 · Nhập kho và kiểm tra chất lượng (10:45 – 12:15) · `storekeeper` → `supervisor` → `inspector`

1. `storekeeper` – Sản xuất → Nhập thành phẩm: lập phiếu **10 ghế**, kho `WH-FG`, mã lô **`BLUESEA-L001`** → **Gửi duyệt**.
2. `supervisor`: **Duyệt** phiếu.
3. 🛑 `storekeeper` – mở Giao hàng, tạo phiếu cho đơn Blue Sea: **danh sách lô để giao đang trống**. Thoát ra, không lưu.
4. `inspector` – Sản xuất → QC thành phẩm: **đạt 10, loại 0** → Lưu.
5. `storekeeper` – mở lại màn hình giao hàng: lô **`BLUESEA-L001-A1`** đã xuất hiện.

> "Mười ghế đã nằm trong kho, nhưng thủ kho không thể giao vì chưa kiểm tra chất lượng. [Sau QC] Ngay khi QC xác nhận đạt, lô hàng mới xuất hiện để giao."

⭐ **Đây là cao trào của buổi demo.** Dừng 2–3 giây ở cả hai màn hình trước và sau QC.

---

### Cảnh 8 · Giao hàng và thu tiền (12:15 – 13:45) · `storekeeper` → `sales`

1. `storekeeper`: giao **10 ghế** từ lô `BLUESEA-L001-A1` → **Ghi sổ**.
2. `sales` – Bán hàng → Hóa đơn bán hàng: tạo hóa đơn từ **cả hai phiếu giao**, hạn thanh toán hôm nay + 14 ngày → Tính thử → Lưu → **Ghi sổ**.
3. `sales` – Bán hàng → Thanh toán khách hàng: tạo phiếu thu **18000000** cho hóa đơn trên → **Ghi sổ**.
4. Mở lại đơn bán để xem tiến độ.

**Phải thấy:** đã giao **20**, còn thiếu **0**, hóa đơn **18.000.000 đ**, còn nợ **0 đ**.

> "Đơn hàng đã giao đủ và thu đủ tiền. Hóa đơn được lập từ phiếu giao, nên số lượng tính tiền luôn khớp với số hàng đã giao."

---

### Cảnh 9 · Chốt giá thành và đóng lệnh (13:45 – 15:00) · `supervisor`

**Màn hình:** Sản xuất → Giá thành sản xuất, rồi Đóng lệnh sản xuất

1. Mở danh sách kiểm tra của lệnh: chỉ còn thiếu bước tính thử.
2. Bấm **Tính thử**.
3. Nhập lý do "Hoàn tất đơn Blue Sea" → **Chốt giá thành và đóng lệnh**.

**Phải thấy:** lệnh chuyển **Closed**, với các số sau (làm tròn đến đồng):

| | Kế hoạch | Thực tế | Chênh lệch |
|---|---:|---:|---:|
| Vật tư | 5.020.000 | 5.170.000 | **+150.000** |
| Nhân công | 199.792 | 200.500 | +708 |
| Chi phí chung | 85.347 | 85.583 | +236 |
| **Tổng** | **5.305.139** | **5.456.083** | **+150.944** |

> "Giá thành thực tế cao hơn kế hoạch khoảng 151 nghìn đồng. Trong đó 150 nghìn chính là mặt ghế bị rách mà giám đốc đã duyệt ở trên. Người quản lý không chỉ biết lỗ lãi bao nhiêu, mà biết cả vì sao."

---

### Cảnh 10 · Phân quyền và kết thúc (15:00 – 16:00) · `sales.dongnai`

1. Mở danh sách đơn bán: chỉ thấy đơn của Đồng Nai (`SO-XPLANT-DN`).
2. 🛑 Dán đường dẫn đơn Blue Sea vừa tạo → **"Insufficient permissions"**. *(Nếu giao diện không có đường dẫn riêng cho từng đơn, chỉ cần dừng ở bước 1.)*

> "Đây cũng là một nhân viên bán hàng, cùng vai trò, nhưng thuộc nhà máy Đồng Nai, nên không xem được đơn của Bình Dương."

**Lời kết:**

> "Từ một đơn 20 ghế, hệ thống đã trả lời cả ba câu hỏi ban đầu: cần làm thêm 10 ghế, vật tư đủ để làm, và chỉ giao khi đã đạt chất lượng. Nhóm em xin cảm ơn thầy cô."

## 4. Rút gọn còn khoảng 12 phút

| Bỏ | Tiết kiệm | Lưu ý |
|---|---|---|
| Cảnh 3 và đơn mua ở cảnh 2 | 2 phút | Không ảnh hưởng: 45 thùng có sẵn vẫn đủ làm 10 ghế |
| Phần cấp vượt định mức ở cảnh 6 | 1 phút | Công đoạn 10 chỉ ghi 10 mặt ghế; chênh lệch giá thành còn 944 đ, sửa lời nói cảnh 9 |
| Cảnh 10, giữ lời kết | 0,5 phút | |

Không bỏ cảnh **2, 4, 5, 7**.

## 5. Khi gặp sự cố

| Hiện tượng | Nguyên nhân | Cách xử lý |
|---|---|---|
| Trang tải mãi lúc đầu | Backend vừa thức dậy | Chờ khoảng một phút; trong lúc đó nói phần mở đầu |
| MRP ra số khác bảng | Chọn nhầm thêm đơn `SO-0001`, hoặc dữ liệu chưa sạch | Chạy lại, chỉ chọn đơn vừa tạo |
| Không chuyển được đề xuất MRP | Dữ liệu nguồn đã thay đổi sau khi chạy | Chạy MRP mới, chuyển lại ngay |
| `planner` không tạo được đơn mua | Đúng thiết kế: chỉ `buyer` được mua | Chuyển sang `buyer` |
| Công đoạn sau không nhận đầu vào | Chưa kết thúc công đoạn trước | Bấm **Kết thúc công đoạn** ở bước trước |
| Đóng lệnh báo `UNUSED_MATERIAL` | Quên ghi vật tư đã dùng | Không sửa được phần đã báo. Trình bày danh sách kiểm tra như một chốt chặn rồi chuyển cảnh 10 |
| Đóng lệnh báo `POOL_OPENING_STOCK` | Phát hành lệnh trước khi giao 10 ghế cũ | Chỉ trình bày bản tính thử |
| Mất mạng hoặc hệ thống lỗi | | Chuyển sang video dự phòng |

## 6. Câu hỏi có thể gặp

**Vì sao đơn đã giao đủ mà vẫn hiện "Partially fulfilled"?**
Trạng thái đó đếm số ghế **sản xuất cho đơn và đạt QC** (10/20). Số đã giao được theo dõi riêng và đã đủ 20. Mười ghế đầu lấy từ kho nên không tính vào phần sản xuất.

**Vì sao xác nhận đơn mà không giữ luôn hàng?**
Giữ hàng là một bước riêng, để người bán quyết định ưu tiên đơn nào khi hàng có hạn.

**Nếu QC loại một phần lô thì sao?**
Hệ thống tách thành hai lô: phần đạt được giao, phần loại bị khóa. Cảnh 3 cho thấy việc chia số lượng đạt và loại.

**Sửa định mức sau khi đã phát hành lệnh thì lệnh có bị ảnh hưởng không?**
Không. Lệnh giữ bản sao định mức và quy trình tại thời điểm tạo.

**Kế hoạch 5,3 triệu cho 10 ghế, vậy lời bao nhiêu?**
Giá bán 10 ghế là 9 triệu, giá thành thực tế khoảng 5,46 triệu, chênh khoảng 3,54 triệu. Con số này chưa gồm chi phí bán hàng và quản lý.

## 7. Phạm vi đã kiểm chứng

Ngày 10/12/2026, các bước nghiệp vụ từ cảnh 1 đến cảnh 10 đã chạy thử thành công **qua API** trên một bản sao dữ liệu VietWood sạch. Riêng bảng giá thành ở cảnh 9 lấy từ lượt chạy thứ hai, với đúng thời gian và vật tư ghi ở cảnh 6.

**Chưa chạy thử trên giao diện.** Tên menu lấy từ tài liệu và ảnh chụp giao diện trước đó, nên tên nút có thể khác đôi chút. Các mốc thời gian là ước tính, cần chỉnh lại sau lần tập dượt đầu tiên.

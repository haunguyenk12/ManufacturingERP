# Kịch bản quay demo OmniPlant VietWood từ đầu đến cuối

**Một lượt quay, một đơn mới.** Blue Sea Hotel đặt 2 ghế ăn gỗ cao su. Bạn sẽ tạo đơn, xem cấu trúc ghế, thử tính đủ và thiếu vật tư, chạy kế hoạch cho chính đơn đó, sản xuất, kiểm chất lượng và giao đủ 2 ghế.

Giao diện dùng **English**. Video dựng dài **3 phút 30 giây**, dùng phụ đề tiếng Việt. Khi quay cứ thao tác bình thường và giữ mỗi màn kết quả khoảng 3–5 giây. Nếu thuyết trình trực tiếp, có thể mở đầu bằng câu “Nhóm em sẽ dùng một đơn hàng để minh họa cách OmniPlant tính vật tư, theo dõi sản xuất và xác định lô hàng đủ điều kiện giao.”

**Có thể bắt đầu ở Cảnh 1.** Phiên trình duyệt đã mở **Sales Orders** bằng tài khoản demo **admin**, nhà máy **Binh Duong**, giao diện **English**. Bật ứng dụng quay, bấm ghi hình, giữ danh sách 2 giây rồi bấm **Create draft**.

## A. Dữ liệu đã chuẩn bị cho lượt quay

### A1. Giá trị nhập theo từng màn hình

| Dữ liệu | Điền hoặc chọn |
| --- | --- |
| Khách hàng | `CUS-BLUE-SEA` · Blue Sea Hotel |
| Thành phẩm | `FG-DINING-CHAIR` · Rubberwood Dining Chair |
| Số ghế đặt | `2` |
| Đơn giá demo | `900000` VND mỗi ghế, nhập số liền |
| Mã tham chiếu đơn | `DEMO-CNTT-01` |
| Mã lô lúc nhập | `CNTT-01-CHAIR` |
| Kho thành phẩm demo | `WH-FG-DEMO-CNTT-01` · Demo Finished Goods 01 |
| **Order date** | Giữ ngày mặc định của form. Phiên đã kiểm tra hiển thị `12/04/2026` |
| **Due date** | `12/11/2026` theo MM/DD/YYYY, tức 11/12/2026 |
| **Start date** / **End date** của MRP | `12/04/2026` / `12/11/2026` cho lượt quay ngày 04/12 |
| **Received on** / **Document date** | Giữ ngày hôm nay mà form điền sẵn. Lượt quay ngày 04/12 dùng `12/04/2026` |

Nếu quay từ ngày 05 đến 11/12, giữ hạn giao **11/12** và lấy ngày mặc định trên đơn làm **Start date** của MRP. Nếu quay sau 11/12, chọn ngày quay cho **Order date**, **Due date**, **Start date** và **End date**. Cách này cho phép tìm đơn theo một ngày mà không cần cộng ngày.

### A2. Kho, BOM và vật tư đã kiểm tra trên VietWood ngày 04/12/2026

Kho `WH-FG-DEMO-CNTT-01` đã được tạo ở Bình Dương, trạng thái **ACTIVE**, loại **Finished Goods**. Trang **Stock** của kho này báo **No data found**. Cấu hình kho cho SKU ghế đã lưu với **Safety Stock = 0**, **Reorder Point = 0**, **Lead Time = 0**. MRP sẽ dùng kho demo khi bạn chỉ định kho cho dòng ghế ở Cảnh 4.

| SKU | Kho | Available đã thấy | Số nhập ở phiếu xuất và dùng khi ghi tiêu hao |
| --- | --- | ---: | ---: |
| `SFG-CHAIR-FRAME` | `WH-WIP` | `21 PCS` | `2 PCS` |
| `RM-CHAIR-SEAT` | `WH-RM` | `81 PCS` | `2 PCS` |
| `RM-PU-PAINT` | `WH-RM` | `16.1 LTR` | `0.2 LTR` |
| `RM-CARTON-BOX` | `WH-RM` | `37 PCS` | `2 PCS` |

Ghế đang **ACTIVE** và **Lot tracked**. BOM ghế bản **A** đang **ACTIVE**, bốn thành phần trực tiếp có hao hụt **0%**. Nhánh khung có gỗ, vít và keo. Routing **RT-DINING-CHAIR** đang hoạt động, có **10 Attach seat**, **20 Finish painting**, **30 Pack**. Bốn vật tư có giá chuẩn, cả ba trung tâm làm việc có đơn giá nhân công và chi phí chung.

### A3. Hai lần ước tính đã chạy thành công

Ở cả hai lần, dùng **Product / Assembly** `FG-DINING-CHAIR` và **Source Warehouse** **All warehouses in this plant**.

| Lần quay | Nhập Target Quantity | Kết quả đã thấy |
| --- | ---: | --- |
| Đủ | `2` | **Production target is ready**, **Critical shortages = 0**, **Maximum buildable = 37** |
| Thiếu | `38` | **Production target is blocked**, **Critical shortages = 1**, **Maximum buildable = 37** |

Ở mức **38**, dòng **Packing Carton Box** `RM-CARTON-BOX` hiển thị **Required 38**, **Available 37**, **Shortage 1**. Giữ kết quả này khi quay. Mức 38 chỉ dùng ở màn ước tính. Đơn bán và lệnh sản xuất dùng `2`.

### A4. Các mã hệ thống cấp trong lúc quay

| Việc cần ghi | Giá trị thực tế |
| --- | --- |
| SO · đơn bán / RUN · lượt MRP / WO · lệnh | ______ / ______ / ______ |
| MI · phiếu xuất / PR · phiếu nhập | ______ / ______ |
| Lô Available sau QC / CST · lượt tính giá thành / DN · phiếu giao | ______ / ______ / ______ |

## B. Quay và thao tác theo đúng thứ tự

**Bấm bắt đầu quay tại Sales Orders, ngay trước khi bấm Create draft.** Kiểm tra ứng dụng quay đang chạy rồi giữ nguyên danh sách 2 giây trước khi bấm. Có thể dừng giữa các cảnh và quay tiếp trên cùng lượt chứng từ. Các mốc bên dưới dùng khi cắt dựng.

### Cảnh 1 · 00:00–00:15 · Tạo đơn bán 2 ghế

1. Tại **Sales → Sales Orders**, bấm **Create draft**.
2. Chọn **Customer** `CUS-BLUE-SEA` · Blue Sea Hotel. Giữ **Order date** mặc định `12/04/2026` nếu quay ngày 04/12. Điền **Reference** `DEMO-CNTT-01`.
3. Ở dòng hàng, chọn **Item** `FG-DINING-CHAIR`. Nếu form chưa có dòng, bấm **Add line** trước. Điền **Quantity** `2`, **Unit price** `900000` và **Due date** `12/11/2026` theo MM/DD/YYYY. Xem A1 nếu quay sau ngày 11/12.
4. Bấm **Save draft → Yes, proceed**. Ghi mã đơn mới. Mở đúng chi tiết đơn, bấm **Confirm → Yes, proceed**. Khi được hỏi sang kế hoạch, bấm **Stay on Sales Order** để quay hai cảnh tiếp theo trước.
5. Giữ khung hình có mã đơn, **Blue Sea Hotel**, dòng ghế **Ordered = 2** và **Uncovered = 2**. Nếu **Uncovered** khác 2, kiểm tra lại nguồn cung hoặc phân bổ của đơn trước khi tiếp tục.

[Sales Orders](https://omniplant.vercel.app/manufacturing/sales-orders)

### Cảnh 2 · 00:15–00:33 · Mở cây cấu trúc ghế

1. Mở **Bill of Materials** từ menu bên trái. Tìm `FG-DINING-CHAIR` và mở bản **A** có trạng thái **ACTIVE**.
2. Cuộn tới **Tree View**. Trên bản demo đã kiểm tra, các dòng con dưới **Assembled Chair Frame** / `SFG-CHAIR-FRAME` hiện sẵn. Nếu đang thu gọn, bấm mũi tên ở nhánh đó.
3. Giữ màn hình thấy ghế, nhánh khung và các linh kiện nằm dưới khung. Cuộn vừa đủ để đọc được số lượng và đơn vị. Cảnh này chỉ xem dữ liệu.

[Bill of Materials](https://omniplant.vercel.app/manufacturing/bom)

### Cảnh 3 · 00:33–01:12 · Tính lần đủ và lần thiếu

1. Mở **Production Estimation**. Chọn **Product / Assembly** `FG-DINING-CHAIR` và giữ **Source Warehouse** **All warehouses in this plant**.
2. Ở **Target Quantity**, nhập `2`. Bấm **Run Estimation** và giữ cảnh **Production target is ready**.
3. Trở lên form, sửa **Target Quantity** thành `38`. Bấm **Run Estimation** lần nữa.
4. Giữ cảnh **Production target is blocked** và **Maximum buildable = 37**. Cuộn đến **Required vs Available**, dừng ở dòng **Packing Carton Box** có cột **Shortage = 1** hoặc thẻ **Short by 1**.

[Production Estimation](https://omniplant.vercel.app/manufacturing/production-estimation)

### Cảnh 4 · 01:12–01:25 · Chạy MRP cho đúng đơn và tạo lệnh nháp

1. Mở **Planning → Material Planning → Commercial MRP → Run commercial MRP**.
2. Điền **Start date** `12/04/2026` và **End date** `12/11/2026` cho lượt ngày 04/12. Chờ bảng tải. Nhìn cột **Document** và chỉ chọn dòng có mã SO mới, SKU `FG-DINING-CHAIR`, **Uncovered = 2**.
3. Trong **Planning warehouse mappings**, bấm **Add line** cho mỗi cặp **Item → Demand warehouse** dưới đây.

   | Item | Demand warehouse |
   | --- | --- |
   | `FG-DINING-CHAIR` | `WH-FG-DEMO-CNTT-01` |
   | `SFG-CHAIR-FRAME` | `WH-WIP` |
   | `RM-CHAIR-SEAT` | `WH-RM` |
   | `RM-PU-PAINT` | `WH-RM` |
   | `RM-CARTON-BOX` | `WH-RM` |

4. Bấm **Run commercial MRP → Yes, proceed**. Ghi mã **RUN**. Giữ cảnh dòng ghế có đúng kho demo, **Available = 0**, **Net requirement = 2** và đề xuất **Create draft work order**.
5. Trong bảng kết quả MRP, chỉ đánh dấu dòng sản xuất `FG-DINING-CHAIR`. Nếu khung **Convert proposals** có ô **Supplier**, quay lên bảng và bỏ dấu chọn ở hai dòng mua `RM-CARTON-BOX` và `RM-PU-PAINT`. Ô **Supplier** sẽ biến mất khi chỉ còn dòng ghế. Kiểm tra khung chỉ có **FG-DINING-CHAIR · Quantity = 2**, rồi bấm **Convert proposals → Yes, proceed**. Trong **Conversion history**, ghi và mở mã WO vừa sinh. Giữ cảnh lệnh **Draft**. Nếu dòng ghế sai kho hoặc sai lượng, sửa đầu vào và chạy lại trước khi chuyển.

[Material Planning](https://omniplant.vercel.app/manufacturing/planning)

### Cảnh 5 · 01:25–01:53 · Lập kế hoạch, giữ vật tư và phát hành lệnh

1. Trong chi tiết WO vừa mở, kiểm tra **Planned quantity = 2** và kho đầu ra là kho demo. Nếu đóng trang, mở **Production → Work Orders** và tìm lại đúng mã WO đã ghi.
2. Bấm **Plan Work Order → Plan**. Chờ trạng thái **Planned**.
3. Mở **Material reservation**, bấm **Reserve available materials → Reserve**. Chờ **100% reserved**. Đọc 4 dòng ở A2 để đối chiếu lượng và kho. Nếu chưa đủ, kiểm tra tồn đúng kho trước khi phát hành.
4. Bấm **Release Work Order → Release**. Chờ **Released**. Giữ cảnh **Saved bill of materials**, **Saved routing**, bảng giữ vật tư theo kho và trạng thái **Released**. Có thể cuộn chậm và giữ từng phần riêng để khi dựng đọc được chữ.

[Work Orders](https://omniplant.vercel.app/manufacturing/work-orders)

### Cảnh 6 · 01:53–02:20 · Xuất vật tư và hoàn tất ba công đoạn

**6A. Xuất vật tư**

1. Mở **Production → Material Issues → New material issue**. Chọn đúng **Work order** vừa phát hành. Giữ **Issue mode** là **Normal**.
2. Chọn từng SKU trong **Material**, bấm **Add line** ở nguồn đã giữ đúng kho, rồi điền **Quantity**. Nhập `2` khung từ `WH-WIP`, `2` mặt ghế, `0.2` lít sơn và `2` carton từ `WH-RM`. Nếu vật tư theo lô hoặc chia nhiều dòng giữ chỗ, chọn nguồn gắn với WO và ưu tiên một dòng có đủ số lượng. Nếu form chia nguồn, dùng đúng lượng giữ trên mỗi dòng.
3. Bấm **Save material issue → Yes, proceed**. Ghi mã MI. Giữ chi tiết hiển thị **Posted**, đúng mã WO và các dòng vật tư đã xuất.

**6B. Ghi sản lượng lần lượt**

1. Mở **Production → Production Execution** và chọn đúng WO. Làm lần lượt từng dòng trong bảng sau. Hoàn tất một công đoạn rồi mới chọn công đoạn tiếp theo.

   | Operation | Ô sản lượng | Add consumption, chọn dòng của đúng phiếu MI mới |
   | --- | --- | --- |
   | **10 · Attach seat** | **Good** `2`, **Scrap** `0`, **Rework** `0` | `SFG-CHAIR-FRAME` nhập `2`, rồi `RM-CHAIR-SEAT` nhập `2` |
   | **20 · Finish painting** | **Good** `2`, **Scrap** `0`, **Rework** `0` | `RM-PU-PAINT` nhập `0.2` |
   | **30 · Pack** | **Good** `2`, **Scrap** `0`, **Rework** `0` | `RM-CARTON-BOX` nhập `2` |

2. Với **mỗi công đoạn**, đọc tổng **Input** đã nhận. Nếu đang là `0`, nhập `2` vào ô **Input** và bấm **Accept input → Yes, proceed**. Nếu tổng là `1`, nhập thêm `1`. Nếu đã đủ `2`, đi tiếp.
3. Điền **Good**, **Scrap**, **Rework** theo bảng. Sau khi phiếu xuất đã **Posted**, lấy giờ đang hiện trên đồng hồ máy để điền **Start**. Khi đồng hồ chuyển sang phút kế tiếp, chép giờ mới vào **End** rồi bấm lưu. Sang công đoạn khác, lặp lại cách lấy hai mốc theo giờ đang hiện. Mỗi ô chọn ngày quay và kiểm tra **AM/PM** nếu dùng đồng hồ 12 giờ. Có thể cắt bỏ thời gian chờ khi dựng.
4. Bấm **Add consumption** cho từng SKU. Chọn dòng của **đúng mã MI vừa Posted** và điền lượng theo bảng. Nếu cùng SKU có nhiều dòng xuất, phân bổ lượng theo từng nguồn đang còn có thể tiêu hao. Ở bước sơn, đối chiếu `0.2 LTR` với lượng còn trên dòng phiếu xuất trước khi gửi.
5. Bấm **Record output → Yes, proceed**. Đọc **History** để xác nhận vừa ghi **Good = 2** và đúng lượng tiêu hao, rồi bấm **Finish operation → Yes, proceed**. Nếu gửi xong bị lỗi hoặc chờ quá lâu, kiểm tra **History** trước khi bấm lại. Chỉ làm lại thao tác ghi nếu chưa có bản ghi của lần đó.
6. Sau **Pack**, giữ cảnh lịch sử cả ba công đoạn, **Final good = 2** và **Available to receive = 2**. Khi dựng, giữ một thao tác **Record output** thành công, cảnh **MI Posted** và màn tổng hợp cuối.

[Material Issues](https://omniplant.vercel.app/manufacturing/material-issues) · [Production Execution](https://omniplant.vercel.app/manufacturing/production-execution)

### Cảnh 7 · 02:20–02:46 · Nhập kho, quay trạng thái chờ QC rồi ghi quyết định QC

1. Mở **Production → Production Receipts → New receipt**. Chọn WO vừa hoàn tất và kiểm tra **Warehouse** đúng kho demo.
2. Nhập **Quantity** `2`, **Received on** là ngày hôm nay (`12/04/2026` nếu quay ngày 04/12), **Lot** `CNTT-01-CHAIR`. Để trống **Expiry date** nếu form cho phép với mặt hàng này.
3. Bấm **Save draft → Yes, proceed**. Ghi mã PR. Mở chi tiết và bấm **Submit → Yes, proceed**, rồi **Approve → Yes, proceed**. Giữ cảnh phiếu **Approved** và **Pending QC = 2** trước khi ghi quyết định QC.
4. Mở **Sales → Deliveries → Create**, chọn SO mới. Nếu dòng ghế có nút **Choose stock position**, mở để xem. Giữ cảnh danh sách nguồn chưa có lô mới của kho demo. Nếu dòng ghế hoặc nút chưa xuất hiện, quay **Inventory Lots** với đúng mã lô và kho demo, cho thấy lô đang chờ kiểm hoặc giữ chất lượng (**Pending QC** hoặc **Hold** trên màn tương ứng). Đóng form giao và giữ bước lưu phiếu cho Cảnh 8.
5. Mở **Production → Production quality checks**, chọn **Pending QC**, bấm đúng mã PR. Điền **Accepted quantity** `2`, **Rejected quantity** `0`, **Reason** `Demo QC: both chairs passed final inspection.`. Giữ form đã điền vài giây, rồi bấm **Record QC decision → Yes, proceed**.

[Production Receipts](https://omniplant.vercel.app/manufacturing/production-receipts) · [Deliveries](https://omniplant.vercel.app/manufacturing/deliveries) · [Inventory Lots](https://omniplant.vercel.app/manufacturing/inventory-lots) · [Production quality checks](https://omniplant.vercel.app/manufacturing/production-qc)

### Cảnh 8 · 02:46–03:20 · Quay kết quả đạt QC và giao đúng lô

1. Quay kết quả của phiếu PR có **Accepted = 2** và **Pending QC = 0**. Trong chi tiết QC hoặc **Inventory Lots**, tìm dòng **Available** của đúng kho demo. Ghi nguyên mã lô đang hiển thị. Ví dụ lô nhập `CNTT-01-CHAIR` có thể thành lô đạt `CNTT-01-CHAIR-A1`. Dùng mã thật trên màn hình để chọn nguồn giao.
2. Chốt giá thành trước khi giao như lượt VietWood trước. Mở **Production Close**, chọn đúng WO. Kiểm tra **Good output = 2**, **QC accepted = 2**, **Pending QC = 0** và **Close checklist**. Bấm **Calculate preview → Yes, proceed** và ghi mã CST. Khi **Ready to close**, điền **Reason** `VietWood demo: finalize two inspected chairs.` rồi bấm **Finalize cost and close → Yes, proceed**. Chờ **Closed**. Có thể tạm dừng ghi hình ở bước này, rồi tiếp tục khi mở **Deliveries**.
3. Mở lại **Sales → Deliveries → Create** để tải nguồn mới. Chọn **Sales order** theo mã SO mới, điền **Document date** là ngày hôm nay (`12/04/2026` nếu quay ngày 04/12).
4. Tại dòng `FG-DINING-CHAIR`, bấm **Choose stock position**. Dò đồng thời **mã kho demo** và **mã lô Available** vừa ghi, rồi bấm **Add** ở chính dòng đó. Giữ cảnh nguồn giao hiển thị mã lô. Nếu lô chưa thấy, kiểm tra lại kho, trạng thái QC và mã lô sau QC trước khi tiếp tục.
5. Điền **Quantity** `2`. Bấm **Save draft → Yes, proceed** và ghi mã DN. Trên chi tiết DN, bấm **Post document → Yes, proceed**. Giữ khung hình có **Posted**, đúng SO, đúng kho, đúng lô và lượng giao `2`.

[Inventory Lots](https://omniplant.vercel.app/manufacturing/inventory-lots) · [Production Close](https://omniplant.vercel.app/manufacturing/production-close) · [Deliveries](https://omniplant.vercel.app/manufacturing/deliveries)

### Cảnh 9 · 03:20–03:30 · Về lại đơn bán và dừng quay

1. Từ chi tiết DN, bấm mã SO liên kết nếu có. Hoặc mở **Sales → Sales Orders**, tìm đúng mã SO đã ghi ở Cảnh 1 và mở chi tiết.
2. Mở hoặc cuộn tới **Fulfillment progress**. Giữ cảnh **QC accepted = 2**, **Delivered quantity = 2**, **Remaining to deliver = 0** nếu có hiển thị. Cuộn nhẹ tới **Linked documents** để quay mã WO của cùng lượt. Nếu hai phần không vừa một khung hình, giữ từng phần vài giây để dựng hai đoạn liên tiếp.
3. **Bấm dừng quay** sau khi đã thấy số lượng giao và liên kết WO. Lưu file gốc và bảng mã ở A4. Nếu quay nhiều file, đặt tên theo thứ tự `01-Sales-Order` đến `09-Sales-Summary`.

[Sales Orders](https://omniplant.vercel.app/manufacturing/sales-orders)

## Khi cần quay tiếp sau một lỗi

- Nếu dừng giữa chừng, ghi lại cảnh đang làm và mã chứng từ đã có để mở lại đúng bản ghi. Khi bấm lưu mà chưa rõ kết quả, tìm theo mã hoặc tham chiếu rồi kiểm tra trạng thái trước khi thử lại.
- Quay đủ cảnh lô chờ QC và màn xem nguồn giao trước khi bấm **Record QC decision**. Sau khi quyết định QC đã lưu, dùng các khung hình đã ghi cho phần trước QC.
- Khi dựng, lấy mốc theo tên từng cảnh. Rút ngắn phần nhập form và chờ tải. Giữ các kết quả đến khi đọc được tên, mã, số lượng và trạng thái. Nhập tệp phụ đề vào trình dựng và đặt chữ tránh che bảng dữ liệu. [Phụ đề tiếng Việt 3:30](OMNIPLANT_PHU_DE_VIETWOOD_03M30S.srt)

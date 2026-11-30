# MRP trên dữ liệu lớn dần — S2.6

Chạy lúc 2026-11-30T12:42:57+07:00 trên `http://localhost:18080/api`, database `manufacturing_erp_eval` (bản sao VietWood, thêm dữ liệu sinh qua API). Môi trường: `environment.md`. Từng lần chạy: `raw.csv`.

| Mức (vật tư) | FG / SFG / RM | Dòng BOM | Dòng nhu cầu đơn bán | Dòng nhu cầu vật tư của lượt | Kết quả lượt | Đề xuất SX / mua | Số lần đo | Trung vị MRP | Min – Max |
|---:|---|---:|---:|---|---|---|---:|---:|---|
| 100 | 5 / 15 / 80 | 95 | 5 | 100 (cấp 0: 5 / cấp 1: 35 / cấp 2: 60) | COMPLETED | 20 / 80 | 5 | **512 ms** | 482 – 556 ms |
| 500 | 25 / 75 / 400 | 475 | 25 | 500 (cấp 0: 25 / cấp 1: 175 / cấp 2: 300) | COMPLETED | 100 / 400 | 5 | **2340 ms** | 2209 – 2428 ms |
| 1000 | 50 / 150 / 800 | 950 | 50 | 1000 (cấp 0: 50 / cấp 1: 350 / cấp 2: 600) | COMPLETED | 200 / 800 | 5 | **6035 ms** | 5899 – 6428 ms |

## Cách dựng dữ liệu

- Mọi vật tư, thiết lập kho, BOM, đơn bán đều tạo qua REST API thật (không chèn SQL), giống `seed.sh`.
- BOM 3 cấp: mỗi thành phẩm gồm 3 bán thành phẩm riêng và 4 nguyên vật liệu; mỗi bán thành phẩm gồm 4 nguyên vật liệu. Nguyên vật liệu chọn ngẫu nhiên (seed cố định theo mức) từ chung một danh sách, nên nhiều nhánh dùng chung vật tư.
- Không có tồn kho cho dữ liệu sinh thêm, nên MRP phải nổ hết mọi cấp cho mọi dòng — trường hợp nặng cho phép nổ BOM.
- Các mức chạy lần lượt trên cùng database; cột "vật tư trong DB" dưới đây cho biết tổng số vật tư lúc đo.

| Mức | Vật tư trong DB lúc đo | Thời gian dựng dữ liệu | Số lời gọi API để dựng |
|---:|---:|---:|---:|
| 100 | 112 | 15.3 s | 335 |
| 500 | 612 | 57.2 s | 1675 |
| 1000 | 1612 | 103.3 s | 3350 |

## Giới hạn

- Một người dùng, gọi tuần tự, client và server cùng máy; không phải phép thử tải đồng thời.
- MRP chạy đồng bộ trong request (quyết định thiết kế ở 3.9); số đo này là thời gian người lập kế hoạch phải chờ.

## Đọc kết quả

- Số dòng nhu cầu của lượt bằng đúng số nút trong cây BOM đã nổ (mỗi dòng BOM của mỗi cha là một dòng): 1.000 dòng ở mức
  1.000 vật tư. Thời gian tính trên mỗi dòng: 5,1 ms (mức 100) → 4,7 ms (500) → 6,0 ms (1.000).
- Dữ liệu tăng 10 lần thì thời gian tăng khoảng 12 lần (512 ms → 6.035 ms): gần tuyến tính, hơi nhanh hơn ở mức lớn nhất.
- Ở 1.000 vật tư, người lập kế hoạch chờ khoảng 6 giây cho một lượt chạy đồng bộ, vẫn dùng được cho thao tác tương tác. Với
  nhà máy có nhiều nghìn mã và cây BOM sâu hơn, nên chuyển MRP sang chạy nền (best practice P2, hiện chưa làm) và đo lại.
- Kết quả của mọi lượt đều `COMPLETED`; số đề xuất (sản xuất 200, mua 800 ở mức 1.000) đúng bằng số bán thành phẩm và thành phẩm
  cần làm, và số nguyên vật liệu cần mua, vì không có tồn kho.

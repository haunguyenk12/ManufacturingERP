# Đo thời gian phản hồi phía server — S2.5a

Chạy lúc 2026-11-30T12:06:41+07:00 trên `http://localhost:18080/api`, database `manufacturing_erp_eval` (bản sao bộ VietWood). Môi trường: `environment.md`. Từng lần đo: `raw.csv`.

| Thao tác | Cỡ dữ liệu | Làm nóng | Số lần đo | Trung vị (ms) | p90 (ms) | Min (ms) | Max (ms) |
|---|---|---|---|---|---|---|---|
| P1 Chạy MRP (POST /v1/planning-runs) | 2 dòng nhu cầu, 12 vật tư, 13 dòng BOM, 6 dòng nhu cầu vật tư/lượt | 2 | 10 | 102.4 | 128.7 | 69.8 | 128.7 |
| P2 Chi tiết lượt MRP — dòng nhu cầu (GET …/requirements) | 6 dòng | 3 | 30 | 32.1 | 48.0 | 17.4 | 60.2 |
| P3 Danh sách lệnh sản xuất (GET …/work-orders) | 2 lệnh, trang 20 | 3 | 30 | 42.5 | 48.1 | 21.5 | 55.0 |
| P4 Chi tiết đơn bán (GET /sales-orders/v1/{id}) | SO-0001, 2 dòng | 3 | 30 | 39.1 | 48.8 | 16.4 | 55.2 |
| P5 Ghi sổ phiếu giao (POST /v1/deliveries/{id}/post) | 1 dòng, 1 ghế, trừ tồn 1 lô | 1 | 8 | 53.3 | 80.0 | 41.1 | 80.0 |

## Cách đo

- Thời gian phía client: từ lúc gửi request tới khi đọc hết response (`time.perf_counter`), mỗi request mở kết nối HTTP mới. Client và server cùng một máy (loopback), nên không có độ trễ mạng thật.
- Gọi tuần tự, một người dùng. Các lần làm nóng (JIT, cache kết nối CSDL) không tính vào thống kê.
- p90 theo nearest-rank. Với P1 và P5, số lần đo nhỏ nên p90 gần bằng max.
- P5 chỉ đo lệnh ghi sổ: phiếu nháp được tạo ngay trước mỗi lần đo và không tính giờ.
- Đây không phải phép thử tải và không suy ra được thời gian ở dữ liệu lớn hơn hay nhiều người dùng đồng thời.

# Tái hiện TC-03 và TC-25 trên VietWood với backend sau bản sửa FX-1129 (commit 2048cf4) — S2.2b

Chạy lúc 2026-11-30T12:26:29+07:00 trên `http://localhost:18080/api`, database `manufacturing_erp_eval` mới nạp từ `vietwood-seeded.dump`. Môi trường: `environment.md`. Từng request/response: `transcript.jsonl`.

**Kết quả: 17/17 kiểm tra đạt.**

| Ca | Kiểm tra | Kỳ vọng | Thực tế | |
|---|---|---|---|---|
| TC-03 | ván gỗ nằm trong hàng đợi QC hàng mua | `True` | `True` | ✅ |
| TC-03 | HTTP của MRP thương mại | `201` | `201` | ✅ |
| TC-03 | trạng thái lượt MRP | `COMPLETED` | `COMPLETED` | ✅ |
| TC-03 | các cấp được nổ | `[0, 1, 2]` | `[0, 1, 2]` | ✅ |
| TC-03 | dòng ván gỗ ở cấp 2 | `[2]` | `[2]` | ✅ |
| TC-03 | lượng ván chờ QC ghi trên dòng nhu cầu | `5.0` | `5.0` | ✅ |
| TC-03 | khả dụng của ván trong MRP = khả dụng trước khi nhận hàng (5 tấm chờ QC không được cộng vào) | `30.0` | `30.0` | ✅ |
| TC-03 | nguồn chờ QC trỏ về phiếu nhận vừa ghi sổ | `True` | `True` | ✅ |
| TC-25 | trước hạn: lô có trong bộ lọc AVAILABLE | `True` | `True` | ✅ |
| TC-25 | trước hạn: lô có trong nguồn giao của SO-0001 | `True` | `True` | ✅ |
| TC-25 | trước hạn: MRP tính ghế khả dụng | `10.0` | `10.0` | ✅ |
| TC-25 | sau hạn: bộ lọc EXPIRED trả lô | `True` | `True` | ✅ |
| TC-25 | sau hạn: bộ lọc AVAILABLE không trả lô | `False` | `False` | ✅ |
| TC-25 | sau hạn: chi tiết lô effectiveStatus | `EXPIRED` | `EXPIRED` | ✅ |
| TC-25 | sau hạn: status lưu giữ nguyên trạng thái QC | `AVAILABLE` | `AVAILABLE` | ✅ |
| TC-25 | sau hạn: lô không còn trong nguồn giao | `False` | `False` | ✅ |
| TC-25 | sau hạn: MRP không tính lô hết hạn là khả dụng | `0.0` | `0.0` | ✅ |

## TC-03 — lượt `RUN-CE7EC4EC` (MRP thương mại, đơn 40 bàn, 5 tấm ván chờ QC)

| Cấp | Vật tư | Kho | Gross | Khả dụng | Nguồn mở | Tồn mục tiêu | Net | Chờ QC | Đề xuất |
|---|---|---|---:|---:|---:|---:|---:|---:|---|
| 0 | FG-DINING-TABLE | WH-FG | 40 | 0 | 5 | 0 | 35 | 0 | MAKE |
| 1 | RM-CARTON-BOX | WH-RM | 35 | 45 | 0 | 80 | 70 | 0 | BUY |
| 1 | RM-HEX-SCREW | WH-RM | 280 | 2960 | 0 | 500 | 0 | 0 |  |
| 1 | RM-TABLE-LEG | WH-RM | 140 | 80 | 0 | 40 | 100 | 0 | BUY |
| 1 | SFG-TABLE-TOP | WH-WIP | 35 | 15 | 0 | 0 | 20 | 0 | MAKE |
| 2 | RM-PU-PAINT | WH-RM | 6 | 17 | 0 | 20 | 9 | 0 | BUY |
| 2 | RM-WOOD-PANEL | WH-RM | 20 | 30 | 15 | 15 | 0 | 5 |  |

## TC-25 — lô `CHAIR-L001` trước và sau hạn dùng

| Đọc | Trước hạn | Sau hạn |
|---|---|---|
| `GET /v1/inventory/lots?status=AVAILABLE` (WH-FG) | ['CHAIR-L001'] | [] |
| `GET /v1/inventory/lots?status=EXPIRED` (WH-FG) | [] | ['CHAIR-L001'] |
| Nguồn giao của dòng ghế SO-0001 | ['CHAIR-L001'] | [] |
| MRP: ghế khả dụng ở cấp 0 | 10 | 0 |
| Chi tiết lô `status` / `effectiveStatus` | — | `AVAILABLE` / `EXPIRED` |

Hạn dùng được đặt bằng một câu SQL (ghi trong `transcript.jsonl`), vì REST API không có đường nào đặt `expiresAt` cho lô. Đây cũng là cách `scripts/demo-capstone2/set-lot-expiry.sh` làm.

## Phạm vi

- Kiểm ở tầng API trên bản sao dữ liệu VietWood, không phải trên deploy mà FE dùng. Ca của FE chỉ đóng khi bản sửa được triển khai và FE chạy lại trên giao diện.
- TC-03 chạy lại đúng hình dạng request mà FE ghi trong biên bản (`includeRop=false`, `itemWarehouseMappings=[]`, kỳ 20 ngày). Khác biên bản ở số bàn (40 thay vì 20): trên bản sao sạch, đơn 20 bàn chỉ thiếu 15 bàn và kho còn đúng 15 mặt bàn khả dụng, nên không nổ tới cấp 2.

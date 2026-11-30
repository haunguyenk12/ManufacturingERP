# Tái hiện TC-03 và TC-25 trên VietWood với backend trước bản sửa FX-1129 (commit 9efe76d) — S2.2b

Chạy lúc 2026-11-30T12:25:32+07:00 trên `http://localhost:18090/api`, database `manufacturing_erp_eval` mới nạp từ `vietwood-seeded.dump`. Môi trường: `environment.md`. Từng request/response: `transcript.jsonl`.

**Kết quả: 7/12 kiểm tra đạt.**

| Ca | Kiểm tra | Kỳ vọng | Thực tế | |
|---|---|---|---|---|
| TC-03 | ván gỗ nằm trong hàng đợi QC hàng mua | `True` | `True` | ✅ |
| TC-03 | HTTP của MRP thương mại | `201` | `422` | ❌ |
| TC-03 | mã lỗi trả về | `None` | `BUSINESS_RULE_VIOLATION` | ❌ |
| TC-25 | trước hạn: lô có trong bộ lọc AVAILABLE | `True` | `True` | ✅ |
| TC-25 | trước hạn: lô có trong nguồn giao của SO-0001 | `True` | `True` | ✅ |
| TC-25 | trước hạn: MRP tính ghế khả dụng | `10.0` | `10.0` | ✅ |
| TC-25 | sau hạn: bộ lọc EXPIRED trả lô | `True` | `False` | ❌ |
| TC-25 | sau hạn: bộ lọc AVAILABLE không trả lô | `False` | `True` | ❌ |
| TC-25 | sau hạn: chi tiết lô effectiveStatus | `EXPIRED` | `None` | ❌ |
| TC-25 | sau hạn: status lưu giữ nguyên trạng thái QC | `AVAILABLE` | `AVAILABLE` | ✅ |
| TC-25 | sau hạn: lô không còn trong nguồn giao | `False` | `False` | ✅ |
| TC-25 | sau hạn: MRP không tính lô hết hạn là khả dụng | `0.0` | `0.0` | ✅ |

## TC-03 — lượt `HTTP 422 BUSINESS_RULE_VIOLATION` (MRP thương mại, đơn 40 bàn, 5 tấm ván chờ QC)

| Cấp | Vật tư | Kho | Gross | Khả dụng | Nguồn mở | Tồn mục tiêu | Net | Chờ QC | Đề xuất |
|---|---|---|---:|---:|---:|---:|---:|---:|---|

## TC-25 — lô `CHAIR-L001` trước và sau hạn dùng

| Đọc | Trước hạn | Sau hạn |
|---|---|---|
| `GET /v1/inventory/lots?status=AVAILABLE` (WH-FG) | ['CHAIR-L001'] | ['CHAIR-L001'] |
| `GET /v1/inventory/lots?status=EXPIRED` (WH-FG) | [] | [] |
| Nguồn giao của dòng ghế SO-0001 | ['CHAIR-L001'] | [] |
| MRP: ghế khả dụng ở cấp 0 | 10 | 0 |
| Chi tiết lô `status` / `effectiveStatus` | — | `AVAILABLE` / `None` |

Hạn dùng được đặt bằng một câu SQL (ghi trong `transcript.jsonl`), vì REST API không có đường nào đặt `expiresAt` cho lô. Đây cũng là cách `scripts/demo-capstone2/set-lot-expiry.sh` làm.

## Phạm vi

- Kiểm ở tầng API trên bản sao dữ liệu VietWood, không phải trên deploy mà FE dùng. Ca của FE chỉ đóng khi bản sửa được triển khai và FE chạy lại trên giao diện.
- TC-03 chạy lại đúng hình dạng request mà FE ghi trong biên bản (`includeRop=false`, `itemWarehouseMappings=[]`, kỳ 20 ngày). Khác biên bản ở số bàn (40 thay vì 20): trên bản sao sạch, đơn 20 bàn chỉ thiếu 15 bàn và kho còn đúng 15 mặt bàn khả dụng, nên không nổ tới cấp 2.

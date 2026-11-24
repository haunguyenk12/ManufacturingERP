# FX-DU1 — `DELIVERY_UNMATCHED` do đọc phiếu giao toàn thời gian (2026-11-24)

Nguồn: `FE_QUESTION_DELIVERY_UNMATCHED_2026-11-21.md` (WO `DEMO-COST-2111-A`, demo `GOVIET` / `NM-BINHDUONG`).

## Nguyên nhân

`ProductionCostSourceReader.read` lấy dòng giao của pool bằng `DeliveryLookupService.findPostedPoolLines(item, kho)` —
**mọi** phiếu giao `POSTED` của (sản phẩm, kho) từ trước tới nay. Biến động pool thì chỉ lấy từ `baseline.capturedAt`
(D3). Phiếu giao trước phát hành (trong demo: DN-000001 ngày 20/11, lô của lệnh khác) đi vào `CostInputs.deliveries`,
không ghép được phần QC đạt nào của lệnh mới ⇒ `unmatched = true` ⇒ `VALUATION / DELIVERY_UNMATCHED`. Vì không ghép
được nên nó cũng không xuất hiện trong `parts[].deliveries` — đúng chênh lệch FE thấy giữa checklist và allocation.

Phân loại theo §3 I4 của FE: **BE chọn sai phạm vi dữ liệu**. FE không gửi sai ngữ cảnh; dữ liệu nghiệp vụ hợp lệ.

## Sửa

- `DeliveryLineRepository.findPostedByItemAndWarehouseSince` (`d.postedAt >= :since`) +
  `DeliveryLookupService.findPostedPoolLinesSince`.
- `ProductionCostSourceReader`: lệnh có baseline đọc dòng giao từ `baseline.capturedAt` (cùng mốc với biến động pool);
  lệnh không baseline giữ nguyên.
- Không đổi endpoint, DTO, mã lỗi, migration, công thức. `findPostedPoolLines` toàn thời gian vẫn dùng ở
  `ProductionCostCloseService.postCloseShare` (tự lọc theo `finalizedAt`).

## Hệ quả

- `sourceVersion` của lệnh từng bị dính phiếu giao cũ **đổi** (fingerprint bỏ các dòng giao đó) ⇒ lượt tính thử cũ
  thành `COST_SOURCE_STALE`; phải tính thử lại rồi mới chốt. Với `DEMO-COST-2111-A`: tính lại `CALCULATE` → checklist
  dự kiến `READY`.
- Không sửa dữ liệu, không đụng chứng từ đã ghi sổ.

## Kiểm chứng

- Unit: `ProductionCost*Test`, `Delivery*Test`, `WorkOrderServiceTest` — 126 test, 0 lỗi (2026-11-24).
- IT: `DeliveryPostingIT` 11/11 (gồm ca mới `findPostedByItemAndWarehouseSince_leavesOutDeliveriesPostedBeforeTheCutoff`)
  và `ProductionFlowE2EIT` 11/11 xanh (2026-11-24). Chưa chạy `clean verify` toàn bộ.
- Chưa đối chứng live trên BE demo.

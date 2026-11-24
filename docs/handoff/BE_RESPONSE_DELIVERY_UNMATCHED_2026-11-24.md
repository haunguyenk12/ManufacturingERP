# BE trả lời FE: DELIVERY_UNMATCHED khi đóng lệnh sản xuất

**Bản:** v1 · **Ngày:** 24/11/2026 · **Trả lời:** `FE_QUESTION_DELIVERY_UNMATCHED_2026-11-21.md` (v1) · **Mã sửa:** `FX-DU1`.
**Bản ghi:** `DEMO-COST-2111-A` / `9ce36271-82f3-4239-bfc7-c2cb915f14ab`.

## §0 — Kết luận

- **Lỗi BE: lấy sai phạm vi dữ liệu.** FE gọi đúng request, dữ liệu nghiệp vụ hợp lệ.
- Bộ định giá đọc **mọi** phiếu giao đã ghi sổ của cùng (sản phẩm, kho), kể cả các phiếu ghi sổ **trước khi phát hành lệnh**. Phiếu giao cũ mang lô của lệnh khác nên không khớp với phần QC đạt nào của lệnh thử. Kết quả là check trả `DELIVERY_UNMATCHED`.
- **Đã sửa:** chỉ đọc phiếu giao ghi sổ **từ lúc phát hành lệnh**, cùng mốc với biến động kho. Không đổi endpoint, field, mã lỗi hay công thức. **FE không cần đổi code.**
- Bản sửa **chưa deploy** lên BE demo. Sau khi deploy cần **tính thử lại** lệnh rồi mới chốt (§4).

## §1 — Môi trường và mức độ xác minh

| Nội dung | Thông tin |
|---|---|
| Commit sửa | `090b194` (code + test), `f665ff6` (ghi chú), nhánh `feature/DS-1-vn-demo-dataset`; **chưa push** |
| BE demo `26.154.206.236:8080` | **Chưa deploy bản sửa**, chưa xác nhận build đang chạy |
| Cách xác minh | Đọc code + test tự động. **Chưa** truy vấn DB demo, **chưa** gọi lại hai GET trên lệnh thử, nên không có HTTP status, `X-Trace-Id` hay timestamp mới |
| Phiếu giao gây lỗi | **Khả năng cao** là DN-000001 (ghi sổ 20/11, cùng `TP-GHE-AN` / `KHO-TP`). Chưa xác nhận bằng truy vấn, xem cách kiểm ở §2.3 |

## §2 — Nguyên nhân (I1–I3)

### 2.1 Hai nguồn dữ liệu dùng hai khoảng thời gian khác nhau

Theo D3 của GĐ11, kho thành phẩm của lệnh (pool) chỉ tính từ lúc phát hành. Code BE cũ áp dụng không đồng nhất:

| Nguồn | Trước khi sửa | Sau khi sửa |
|---|---|---|
| Biến động kho của pool | Từ lúc phát hành (`baseline.capturedAt`) ✅ | Không đổi |
| Phiếu giao của pool | **Toàn bộ lịch sử** của (sản phẩm, kho) ❌ | Từ lúc phát hành (`postedAt >= capturedAt`) ✅ |

### 2.2 Vì sao checklist trượt nhưng allocation lại `deliveries: []` (I3)

Checklist và allocation dùng **cùng một** kết quả tính cho cùng `sourceVersion`. Khi phân bổ, mỗi dòng giao được gắn vào phần QC **đạt** có **cùng lô**:

1. Lô của phiếu giao cũ thuộc lệnh khác, khác lô `d848d1f7-…` của lệnh thử, nên không gắn được vào phần nào.
2. Còn lại lượng chưa gắn nên cờ "không khớp" bật. Checklist trả `VALUATION` = false với lý do `DELIVERY_UNMATCHED`.
3. Allocation chỉ liệt kê các dòng giao **đã gắn** vào một phần QC. Dòng không gắn được không xuất hiện ở đâu cả, nên `parts[].deliveries` rỗng.

Vì vậy hai Response FE gửi không mâu thuẫn nhau: chúng cùng phản ánh một dòng giao ngoài phạm vi đã bị đưa vào phép kiểm tra.

### 2.3 Cách xác nhận phiếu giao cụ thể trên DB demo (I2)

Chưa chạy trên DB demo. Đây là truy vấn **chỉ đọc**, BE sẽ chạy khi có quyền truy cập DB:

```sql
select d.code, d.delivery_id, l.delivery_line_id, l.lot_id, l.quantity, d.posted_at,
       d.posted_at < b.captured_at as before_release
from delivery_lines l
join deliveries d on d.delivery_id = l.delivery_id
join production_cost_baselines b on b.work_order_id = '9ce36271-82f3-4239-bfc7-c2cb915f14ab'
where l.item_id = '2c9f6f8b-1a02-4c49-b467-ce055919573e'
  and l.warehouse_id = '43d98db4-73e8-4189-aa91-5c15b93fa41f'
  and d.status = 'POSTED'
order by d.posted_at;
```

Kết quả mong đợi: ít nhất một dòng có `before_release = true` và `lot_id` khác `d848d1f7-f63b-4227-a0d5-1365df4abe1d`. Nếu **không** có dòng nào như vậy thì nguyên nhân khác với kết luận này, và BE sẽ điều tra tiếp.

## §3 — Phân loại và xử lý (I4)

- **Nhóm:** BE chọn/ghép sai.
- **Sửa** (`FX-DU1`):
  - Thêm truy vấn đọc phiếu giao của pool theo mốc thời gian (`DeliveryLookupService.findPostedPoolLinesSince`).
  - Bộ đọc nguồn giá thành dùng truy vấn này với mốc `baseline.capturedAt`.
  - Lệnh **không** có cơ sở chi phí (lệnh cũ trước GĐ11) giữ nguyên cách đọc cũ, vì các lệnh này vốn đã bị chặn bởi kiểm tra pool.
- **Không** đổi công thức, guard, quyền, response hay dữ liệu đã ghi sổ. Không chạy SQL ghi.
- **Ảnh hưởng dữ liệu cũ:** không sửa bản ghi nào. Chỉ `sourceVersion` của các lệnh từng bị dính phiếu giao cũ **đổi giá trị** (xem §4).

## §4 — Việc cần làm sau khi BE deploy

1. Đọc lại `GET …/cost-checklist`: `sourceVersion` sẽ **khác** `cs1-1f183eaf454dd1b02660298a7580fdb1`.
2. Lượt tính thử `CST-64E39043` được tính trên nguồn cũ nên đã cũ. Chốt bằng lượt này sẽ nhận `409 COST_SOURCE_STALE`. Đây là hành vi đúng contract, FE đã có nhánh xử lý.
3. Gọi **Tính thử** (`POST …/cost-runs`) với `sourceVersion` mới. Đọc lại checklist: dự kiến `VALUATION` đạt, `readiness = READY`, `allowedActions` có `FINALIZE`/`FINALIZE_CLOSE`.
4. Allocation dự kiến không đổi số liệu: 1 ghế còn kho, giá trị 505916.666666, `deliveries: []`.
5. Chốt bằng `finalize-cost-and-close`, đọc lại WO `CLOSED` và cost run `FINALIZED`.

Nếu bước 3 vẫn trả `DELIVERY_UNMATCHED`, xin gửi lại cặp GET kèm `X-Trace-Id` và HTTP status.

## §5 — Trả lời câu hỏi §5

1. **Lệnh có đóng được khi toàn bộ QC đạt còn trong kho, chưa giao không? — Có.** Giao hàng không phải điều kiện. Phần còn kho được ghi bút toán giá trị khi chốt.
2. **DELIVERY_UNMATCHED có do một dòng giao cụ thể không ghép được không? — Có.** Mã này chỉ phát khi tồn tại dòng giao có lượng chưa gắn được vào phần QC đạt cùng lô. Ở ca này, dòng đó là phiếu giao trước phát hành bị đưa vào nhầm (§2.3).
3. **Phiếu giao trước phát hành có bị loại khi snapshot mở đầu bằng 0 không? — Có, từ bản sửa này.** Quy tắc chính xác: chỉ xét phiếu có `postedAt >= thời điểm chụp cơ sở chi phí lúc phát hành`. Nếu tồn mở đầu khác 0, lệnh vẫn bị chặn `VALUATION_UNRECONCILED` như cũ. Dùng lại cùng kho/sản phẩm cho lệnh demo mới **được**, miễn tồn lúc phát hành bằng 0.
4. **Checklist và allocation cùng `sourceVersion` có dùng chung kết quả đối chiếu không? — Có.** Hai bên chỉ khác nhau ở cách hiển thị (§2.2).
5. **FE có cần đổi request/headers/query không? — Không.**
6. **Build BE có logic GĐ11 đã deploy trên DB chứa WO này không? — Có logic GĐ11** (Response có `sourceVersion`, 11 check), nhưng **chưa có bản sửa `FX-DU1`**. Cần deploy trước khi nghiệm thu lại.

## §6 — Kiểm thử đã chạy

| Test | Kết quả |
|---|---|
| Unit `ProductionCost*Test`, `Delivery*Test`, `WorkOrderServiceTest` | 126/126 xanh |
| `DeliveryPostingIT` (Postgres thật), gồm ca mới: phiếu giao trước mốc bị loại, phiếu đúng mốc được giữ | 11/11 xanh |
| `ProductionFlowE2EIT` (luồng sản xuất → giá thành → chốt qua HTTP) | 11/11 xanh |

Đối chiếu với các ca FE đề xuất ở §3:
- **Ca D** (kho có giao cũ trước phát hành) được phủ ở tầng truy vấn.
- **Ca A–C** dựa trên logic phân bổ có sẵn, không đổi trong bản sửa này.
- **Chưa có** test đầu-cuối dựng đúng tình huống "giao cũ rồi phát hành lệnh mới". Nghiệm thu live trên demo (§4) sẽ là bằng chứng cho ca này.

**Giới hạn:** chưa chạy `clean verify` toàn bộ, chưa gọi API trên BE demo, chưa có trace/timestamp mới.

## §7 — Phần FE còn lại

- Không cần sửa logic.
- Bản dịch `DELIVERY_UNMATCHED` FE đã thêm vẫn nên giữ, vì mã này vẫn hợp lệ khi có phiếu giao thật sự không ghép được (ca C).
- Khi nghiệm thu theo §4, xin lưu Request URL, HTTP status, `X-Trace-Id` và thời điểm của các lần gọi.

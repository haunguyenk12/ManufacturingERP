# PF-2 — Danh sách lệnh sản xuất không còn N+1 (2026-12-15)

Nhánh `feature/PF-2-work-order-list-n1` (từ `main` `5d14d39`). Không migration, không đổi API (response giống hệt từng byte), không
quyền mới, không mã lỗi mới. Bất biến mới **`B293`** ở `module/workorder/CLAUDE.md`.

## Vì sao

Phân tích bảng k6 (`BE-18`) trên Render: mỗi request mất khoảng 99 ms cho đường mạng, phần còn lại là server. Mỗi câu SQL từ Render
tới Neon tốn khoảng 4 ms. Đếm câu SQL từng API trên máy cho thấy `GET /v1/plants/{P}/work-orders` có N+1:

- Câu phân trang không nạp sẵn vật tư thành phẩm và kho đầu ra.
- Mapper (`WorkOrderMapper.toResponse`) đọc từng lệnh: dòng vật tư (1 câu), từng vật tư thành phần, công đoạn (1 câu), vật tư thành
  phẩm, kho.

Dữ liệu demo lúc đo k6 chỉ có 2 lệnh, nên bảng k6 đánh giá API này tốt hơn thực tế.

## Thay đổi

- `WorkOrderRepository.search`: thêm `@EntityGraph({"productItem", "outputWarehouse"})`. Cả hai là association đơn nên không ảnh
  hưởng phân trang (C13). Câu đếm không đổi.
- Thêm `fetchComponentLinesByWorkOrderIdIn` (dòng vật tư + vật tư + kho) và `fetchOperationsByWorkOrderIdIn`: mỗi hàm là một câu
  cho cả trang, khởi tạo collection trên chính các instance trang vừa trả.
  - Hai câu phải tách riêng: cả hai collection là bag, nạp chung sẽ ném `MultipleBagFetchException` (`B86`).
  - `@OrderBy` của collection vẫn áp dụng.
- `WorkOrderService.list` gọi hai hàm trên trước khi map; trang rỗng thì không gọi.

## Nghiệm thu

- `clean verify`: **2446 unit + 377 IT**, xanh (baseline `PF-1` 2444 + 376).
- Test mới:
  - `WorkOrderServiceTest.list_initialisesComponentLinesAndOperationsOfThePageInTwoBatchReads`: mỗi hàm gọi đúng một lần với id của
    cả trang (C15).
  - `WorkOrderServiceTest.list_emptyPage_skipsTheBatchReads`.
  - `WorkOrderRepositoryIT.search_thenBatchReads_initialiseEverythingTheListMapperReads` (R7, Postgres thật): sau trang và hai câu
    nạp, vật tư thành phẩm, kho, dòng vật tư, vật tư thành phần và công đoạn đều đã khởi tạo; tổng số bản ghi của trang vẫn đúng.
    Kiểm đảo ngược: bỏ hai câu nạp thì test đỏ.
- **Đo trên máy**, database `manufacturing_erp_eval`, 20 lệnh tạo qua API (80 dòng vật tư, 50 công đoạn), cùng dữ liệu cho bản trước
  (`main` `5d14d39`) và bản sau:

| | Câu SQL mỗi request | Median (local) |
|---|---:|---:|
| Trước | 61 | 70,0 ms |
| Sau | **13** | **42,7 ms** |

  - Response JSON của hai bản giống hệt từng byte.
  - 13 câu còn lại không phụ thuộc số lệnh trong trang: 6 câu xác thực và phân quyền, 1 câu nhà máy, trang và câu đếm, 4 câu theo lô
    (dòng vật tư, công đoạn, phân bổ đơn bán, giữ tồn).
  - Lô 20 lệnh chỉ dùng 2 sản phẩm, nên vật tư được persistence context giữ lại giữa các lệnh. Với nhiều sản phẩm khác nhau, số câu
    của bản trước còn cao hơn 61.

## Hệ quả

- **Ước tính trên Render, chưa đo:** khoảng 4 ms mỗi câu, nên bớt 48 câu tiết kiệm khoảng 190 ms cho một trang 20 lệnh. Muốn có số
  thật thì merge, deploy, rồi đo lại k6 với dữ liệu có đủ 20 lệnh.
- Chưa sửa: phần kiểm tra quyền lặp lại trong một request (mỗi lần kiểm là một câu). Đây là mục 2 của phân tích, đụng tới phân quyền.

# PF-1 — MRP chọn kho theo cấp BOM, không theo từng vật tư (2026-12-15)

Nhánh `feature/PF-1-mrp-batch-warehouse-resolution` (từ `main` `f26bcc8`). Không migration, không đổi API, không đổi kết quả MRP,
không quyền mới, không mã lỗi mới. Bất biến mới **`B292`** ở `module/planning/CLAUDE.md`.

## Vì sao

Đo MRP trên dữ liệu lớn cho báo cáo (`BE-16`):

- Máy local: 1.000 vật tư mất 6,0 s, 2.000 mất 19,4 s, 5.000 mất 110,3 s. Thời gian tăng theo bình phương số vật tư.
- Render (gói miễn phí): 2.000 vật tư mất 333 s. Ở 5.000, instance khởi động lại sau khoảng 15 phút, và lượt đó kẹt `RUNNING`.

Đo một lượt 2.000 vật tư trên máy (thống kê phiên Hibernate cộng 12 lần chụp stack) cho thấy lượt mất 23,2 s:

| Phần việc | Thời gian |
|---|---:|
| 3.828 lần auto-flush trước truy vấn, tổng cộng dò **14,9 triệu** lượt entity | 13,4 s |
| 3.832 câu SQL lẻ | 4,7 s |
| Ghi kết quả theo lô và flush cuối | 2,3 s |

12/12 lần chụp stack đều nằm trong `MrpCalculationService.expandChildren` → `MrpWarehouseResolutionService.resolve`. Hàm này chạy
hai câu cho **mỗi** vật tư con: danh sách kho của nhà máy (giống nhau cho mọi vật tư) và thiết lập kho của vật tư. Mỗi câu chạy
trong transaction của lượt, nên Hibernate dò lại toàn bộ persistence context trước khi chạy. Context lớn dần trong lượt, và số câu
cũng tăng theo số vật tư, nên chi phí tăng theo bình phương.

## Thay đổi

- `ItemWarehouseSettingRepository.findByItemItemIdInAndWarehousePlantPlantIdAndStatus`: truy vấn mới, đọc thiết lập kho của nhiều
  vật tư trong một câu.
- `ItemLookupService.findActiveWarehouseSettingsInPlant`: nay nhận `Collection<UUID>` thay vì một id. Chỗ gọi duy nhất là bộ chọn kho
  của MRP.
- `MrpWarehouseResolutionService`:
  - Thêm `prepare(plant, itemIds)` trả về `Context`, tốn hai câu. Câu thứ nhất đọc kho của nhà máy (đọc trước, để association
    kho của thiết lập lấy từ persistence context). Câu thứ hai đọc thiết lập của mọi vật tư; câu này bỏ qua khi nhà máy chỉ có
    một kho `ACTIVE`.
  - `resolve(context, item, role)` chọn kho trong bộ nhớ theo đúng bậc thang DEC-03.
  - `resolve(plant, item, role)` vẫn còn, nay gọi qua `prepare`.
- `MrpCalculationService`: mỗi cấp BOM `prepare` một lần cho mọi vật tư con của các BOM trong cấp. Cấp gốc chỉ `prepare` khi có nhu
  cầu đi tới bậc chọn kho cuối (không ánh xạ, không kho nhu cầu, không kho lượt).

## Nghiệm thu

- `clean verify`: **2444 unit + 376 IT**, xanh (baseline `FX-1211` 2441 + 376; thêm 3 test).
  - `MrpCalculationServiceTest.calculate_preparesComponentWarehousesOncePerBomLevel_notOncePerComponent`: `prepare` một lần với
    đủ hai vật tư con, `resolve(plant, …)` không bao giờ được gọi.
  - `MrpWarehouseResolutionServiceTest.prepare_readsEveryItemsSettingsInOneQuery_andResolveAsksNothingMore`
    (`verifyNoMoreInteractions` trên hai repository; thiết lập của vật tư này không lan sang vật tư khác).
  - `MrpWarehouseResolutionServiceTest.prepare_singleActiveWarehouse_skipsTheSettingsQuery`.
  - Hai test cũ sửa theo chữ ký mới, không nới assertion: stub `resolve` của `MrpCalculationServiceTest`, stub repository của
    `MrpWarehouseResolutionServiceTest`.
- **Kết quả không đổi:** so md5 của toàn bộ dòng nhu cầu (vật tư, kho, cấp, mọi cột số lượng, trạng thái, nguồn kho, nguồn thiết
  lập, cha) và của đề xuất (vật tư, kho, loại, lượng, ngày, trạng thái ngoại lệ, mã thông báo, routing) giữa lượt trước và sau khi
  sửa, trên cùng database:
  - 2.000 vật tư: `RUN-07A57806` = `RUN-A2CB248D`.
  - 5.000 vật tư: `RUN-789D17A3` = `RUN-438603C0`.

## Hiệu năng (máy local, database `manufacturing_erp_eval`, cùng dữ liệu `scale_mrp.py`)

| Mức | Trước (median 5 lần) | Sau (median lần 2–6) | Câu SQL mỗi lượt | Auto-flush / entity được dò |
|---:|---:|---:|---:|---:|
| 2.000 | 19.360 ms | **1.149 ms** | 3.832 → 41 | 3.828 / 14,9 triệu → 32 / 107 nghìn |
| 5.000 | 110.321 ms | **2.588 ms** | → 41 | 32 / 269 nghìn |

Lượt đầu sau khi khởi động là 2,3 s, vì JIT chưa nóng. Số câu SQL nay không phụ thuộc số vật tư: chỉ còn vài câu cho mỗi cấp BOM
(BOM, routing, tồn, hàng sắp về, kho), cộng các lô INSERT.

## Hệ quả

- Số đo trên Render ở `BE-16` (2.000 → 333 s; 5.000 → sập) là của bản **trước** PF-1. Muốn có số mới trên Render thì phải merge nhánh
  này, deploy, rồi đo lại bằng `scripts/perf/mrp_scale_remote.py`.
- Phần còn lại của lượt chủ yếu là ghi kết quả. Persistence context vẫn giữ mọi dòng nhu cầu và đề xuất tới khi commit; chưa đo bộ
  nhớ trên Render sau khi sửa.
- Một lượt bị ngắt giữa chừng (server sập) vẫn kẹt `RUNNING`, vì không có cơ chế dọn. PF-1 không xử lý chuyện này.

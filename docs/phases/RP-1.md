# RP-1 — Bằng chứng kiểm quyền API và hiệu năng cho báo cáo Capstone 3 (2026-11-30)

## Bối cảnh

`CAPSTONE3_REPORT_FIX_PLAN.md` giao cho BE hai mục cần số liệu thật: S2.9a (kiểm phân quyền ở tầng API bằng
8 tài khoản demo) và S2.5a (đo hiệu năng phía server). Việc này không đổi code, migration hay API.

## Đã làm

- `scripts/report-capstone3/evalkit.py`: phần dùng chung. Gồm đăng nhập, gọi API có đo giờ, tra id bằng SQL
  chỉ đọc, đọc vai trò từ `scripts/demo-capstone2/catalogue.sh`, ghi `environment.md` (commit, SHA-256 jar,
  máy, PostgreSQL, migration, cỡ dữ liệu).
- `authz_matrix.py`: 8 tài khoản × 24 thao tác (11 đọc, 13 ghi).
  - Kỳ vọng suy ra từ quyền của vai trò và biểu thức `@PreAuthorize` của endpoint.
  - Thao tác ghi nhắm vào chứng từ ở trạng thái cuối hoặc id không tồn tại.
  - Script so số dòng 13 bảng và trạng thái, phiên bản chứng từ trước và sau khi chạy.
- `perf.py`: 5 thao tác — chạy MRP, chi tiết lượt MRP, danh sách lệnh, chi tiết đơn bán, ghi sổ phiếu giao.
  Làm nóng trước khi đo, báo trung vị, p90, min, max.
- `scripts/report-capstone3/README.md`: cách dựng database đo `manufacturing_erp_eval` từ
  `vietwood-seeded.dump`, cách chạy backend ở cổng 18080 và cách chạy lại hai script.

## Kết quả (commit `2048cf4`, bộ VietWood V101)

- Kiểm quyền: **192/192 ô khớp kỳ vọng**, số liệu không đổi.
  - 145 lời gọi của tài khoản không có quyền nhận `403 PERMISSION_DENIED`.
  - 47 lời gọi của tài khoản có quyền đi qua được lớp phân quyền.
- Hiệu năng (trung vị): chạy MRP 102 ms · chi tiết lượt MRP 32 ms · danh sách lệnh 43 ms · chi tiết đơn bán
  39 ms · ghi sổ phiếu giao 53 ms.
  - Đo trên một máy, một người dùng, dữ liệu nhỏ (12 vật tư); không phải phép thử tải.
- Bằng chứng: `docs/reports/evidence/2026-11-30/{authz,perf}/`.

## Hệ quả cần biết

- `400` của vai trò có quyền vẫn tính là đã qua lớp phân quyền khi cùng body đó, vai trò khác nhận `403`:
  body đã qua `@Valid` của controller, nên `400` này do service trả về (W12 nguồn hàng, W13 dòng giao).
- `planner` gọi được đường đóng lệnh cũ `POST /work-orders/{id}/close` (`PERM_WORK_ORDER_MANAGE`). Lệnh có cơ
  sở chi phí bị chặn ở đây bằng `409 CLOSE_BLOCKED` (`B262`) nên không đóng tắt được. Cần nêu khi trình bày
  ma trận.
- Chưa có ô cho lập phiếu thu: bộ VietWood chưa có hoá đơn để gắn vào.
- Hai script đều ghi dữ liệu, nên chỉ chạy khi có `ALLOW_WRITES=1`, và từ chối chạy nếu
  `EVAL_DB=manufacturing_erp`.

## Lượt 2 (2026-11-30, cùng ngày) — phần BE còn lại của kế hoạch báo cáo

Tiến độ từng mục được đánh dấu trong `CAPSTONE3_REPORT_FIX_PLAN.md` mục B1. Kết quả: 11/15 xong, 3 còn bước tay, 1 chưa làm (S2.6).
Bản soạn cho báo cáo nằm ở `docs/reports/capstone3-be/`.

- **S2.3a, S2.4a:** `clean verify` cho 2419 unit + 376 IT, 0 lỗi, 4 phút 51 giây. Độ phủ dòng 75,8 % nếu chỉ tính unit, 84,9 % nếu
  tính cả IT. Thấp: `billing` 14 % unit, `delivery` 22 % unit. Bằng chứng: `evidence/2026-11-30/tests/`.
- **S3.5a:** đọc lịch sử CI qua GitHub REST API. 10 lượt: 8 xanh, 2 đỏ do `AuditLogRepositoryIT` phụ thuộc thứ tự lớp; đã sửa ở
  `a34c2ad`. Bằng chứng: `evidence/2026-11-30/ci/`.
- **S2.2b:** `regression_fx1129.py` chạy lại TC-03 và TC-25 trên VietWood sạch với hai jar.
  - Jar `9efe76d` (trước sửa) tái hiện đúng `422` ở TC-03, khoá ngoại `mrp_pending_qc_sources_requirement_line_id_fkey` có trong
    log. Bộ lọc `EXPIRED` trả rỗng.
  - Jar `2048cf4` (sau sửa) đạt 17/17 kiểm tra.
  - TC-03 dùng 40 bàn thay vì 20: trên bản sao sạch, đơn 20 bàn không nổ tới cấp 2.
- **S4.8:** `scripts/generate-dbml-erd.js` dừng ở V65 nên báo thiếu 32 bảng. Đã thêm `ERD_DB` để đọc database khác, gán 94 bảng vào
  8 phân hệ (thêm `07-delivery-billing`, `08-production-costing`) và sinh lại toàn bộ `docs/erd/dbml/` từ V101.
- **S4.3:** đối chiếu công thức với code, phải sửa dàn ý: gross của linh kiện nổ từ *net* của cấp cha (`B179`); giá thành thực tế
  dùng lượng *tiêu thụ* (`B258`). Ví dụ số RUN-59CB48E9 và WO-0001 khớp từng đơn vị.
- **S4.4a, S4.5, S1.3a, S2.1a, S5.3a, S5.4a:** soạn và đối chiếu với code. Chỗ phải nói rõ:
  - `Idempotency-Key` là tuỳ chọn với đa số lệnh;
  - chỉ bảng audit có trigger chỉ-ghi-thêm (`V68`), sổ biến động kho chỉ-ghi-thêm theo quy tắc ứng dụng (`B1`).
- Thêm `scripts/report-capstone3/reset-eval-db.sh` để dựng lại database đo.
- Worktree `C:/Users/hau12/wt-fx1129-before` (detached `9efe76d`) giữ jar trước sửa. Xoá được bằng
  `git worktree remove C:/Users/hau12/wt-fx1129-before`.

## Lượt 3 (2026-11-30) — ba mục còn lại

Kết quả: 14/15 mục BE xong. S1.3a chỉ còn chờ nhóm chốt ngưỡng hiệu năng.

- **S3.5a:** chụp trang tóm tắt run 46275894256 và danh sách 10 lượt chạy bằng Chrome headless (repo công khai, không đăng nhập):
  `evidence/2026-11-30/ci/*.png`. Trang có 2 cảnh báo: `actions/checkout@v4` và `setup-java@v4` còn chạy trên Node 20.
- **S4.8:** `scripts/report-capstone3/render_erd.py` vẽ SVG + PNG từ DBML, không dùng dịch vụ ngoài, ra `docs/erd/png/`. Mỗi ảnh chỉ
  gồm bảng của phân hệ; khoá ngoại sang phân hệ khác ghi thành nhãn `→ bảng`.
- **S2.6:** `scripts/report-capstone3/scale_mrp.py` sinh dữ liệu qua API thật (BOM 3 cấp; FG = N/20, SFG = 3 × FG). Trung vị MRP:
  - 100 vật tư: 512 ms;
  - 500 vật tư: 2.340 ms;
  - 1.000 vật tư (1.000 dòng nhu cầu): 6.035 ms, tức khoảng 6 ms/dòng, gần tuyến tính.

  Đã cập nhật NFR-04 (thêm ngưỡng ≤ 10 s ở 1.000 vật tư) và hệ quả của quyết định "MRP đồng bộ" ở S4.4a. Bằng chứng:
  `evidence/2026-11-30/scale-mrp/`.

## Lượt 4 (2026-12-01) — dựng bản Word của báo cáo

Nhóm chốt 16 quyết định (ghi ở `CAPSTONE3_REPORT_OUTLINE.md`, khối "Quyết định của nhóm ngày 01/12/2026"). Không đổi code ứng dụng.

- **Nguồn báo cáo:** `report/cp3/src/00-front.md` … `05-conclusion.md` (tiếng Anh, khung theo outline, dùng lại văn của FE).
- **Dựng Word:** `scripts/report-capstone3/build_report_docx.py` lấy file `.docx` Capstone 2 ở thư mục gốc làm mẫu (style, bìa,
  đánh số chương), ra `report/cp3/OmniPlant_Capstone_3_Report.docx`. Tham chiếu được đánh số lại theo thứ tự xuất hiện (IEEE).
- **Cập nhật mục lục và xuất PDF:** `scripts/report-capstone3/update_fields_pdf.ps1` (Word COM). Kết quả: 88 trang, 40 hình, 42 bảng,
  40 tài liệu tham khảo.
- **Sơ đồ:** `render_mermaid.py` vẽ 15 khối Mermaid trong outline ra `docs/reports/diagrams/`, chạy cục bộ, không dùng dịch vụ ngoài.
- **Chỗ chưa có bằng chứng:** đoạn tô vàng "[NHÓM BỔ SUNG]" trong bản Word, chờ nhóm điền.
- **Mục bỏ theo quyết định:** S2.7, S2.8, S5.5 (4c, 5b, 6b).
- **FX-1130:** đã có trên `origin/main` (`765b0c8`). Còn chờ deploy, sau đó FE thử lại tạo đơn bằng tài khoản Sales.

## Lượt 5 (2026-12-01 → 2026-12-02) — sửa báo cáo theo góp ý và ghép bản FE

Chỉ đổi tài liệu, script và ảnh; không đổi code ứng dụng.

- **Sơ đồ vẽ lại:** `scripts/report-capstone3/draw_uml.py` (mới) dựng ra `docs/reports/diagrams/uml-*.png/svg`: use case UML, activity
  swimlane, 3 sequence (không icon), 8 state machine (Production Receipt tách 2 hình), deployment. Toạ độ đặt tay, chữ ~7–8 pt khi in.
- **ERD rút gọn:** `render_erd.py --main` vẽ 9 hình chỉ gồm bảng chính (`docs/erd/png/main-*`); bảng phụ bị lược được liệt kê dưới hình.
- **Nội dung:** bỏ ngày test/deploy và số lượng unit test theo yêu cầu nhóm; môi trường hosted ghi Vercel + Render; ví dụ
  nước ngoài thay bằng nguồn Việt Nam đã kiểm (Cục Thống kê, VnExpress/Atradius, TheLEADER). Lacey Act và EUDR giữ lại vì là quy định thị trường.
- **Checklist `OmniPlant_Capstone3_Report_Fix_Checklist.md`:** đối chiếu từng mục với code. Một số mục dẫn tới sửa báo cáo:
  làm tròn tiền (`InvoicePricing` đồng nguyên, `CostMath` 6 chữ số), nguồn cung lệnh mở (kế hoạch − đã nhập, chỉ RELEASED/IN_PROGRESS),
  quyền thật của các vai trò VietWood (Plant Director không tự chạy bản tính xem trước). Kết quả từng mục ghi ở mục 5b của checklist,
  việc còn lại cho FE/BE ở mục 5c.
- **Ghép bản FE:** chương 4 và Phụ lục A.7 của `report/OmniPlant_Capstone_3_Report_Sales_Checked.docx` được chuyển về
  `report/cp3/src/04-results.md`, `05-conclusion.md`, ảnh ở `report/cp3/assets/fe-2026-12-02/`. Bản kết quả:
  `report/OmniPlant_Capstone_3_Report_Merged.docx` (110 trang, 64 hình, 43 bảng, 39 tài liệu tham khảo).
- **Còn chờ:** BE deploy `FX-1130` lên Render; sau đó FE kiểm lại tạo Sales Order (khung vàng 12a trong báo cáo).

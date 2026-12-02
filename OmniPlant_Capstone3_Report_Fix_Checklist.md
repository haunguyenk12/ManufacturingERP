# OmniPlant – Capstone Project 3: Report Fix Checklist

**Tài liệu rà soát:** `OmniPlant_Capstone_3_Report_Sales_Checked(1).docx`  
**Mục đích:** Hoàn thiện báo cáo trước khi nộp và bảo vệ đồ án.  
**Trạng thái:** Các mục dưới đây là đề xuất từ lần rà soát báo cáo, chưa phải kết quả xác nhận đã sửa trên phần mềm.

## 1. Ưu tiên cao – Cần xử lý trước khi nộp

| ID | Vị trí trong báo cáo | Vấn đề | Công việc cần thực hiện |
|---|---|---|---|
| H01 | 4.7, 4.11, FR-01, TC-01, TC-24, TC-30 | Sales Officer tại Bình Dương không tạo được Sales Order mới trong lần retest gần nhất do thiếu quyền Customer catalog ở cấp company. | Kiểm tra cấu hình quyền; sửa nếu cần; xác nhận tạo và confirm Sales Order bằng đúng role; kiểm tra không truy cập được đơn hàng plant khác; cập nhật kết quả retest. |
| H02 | References | Còn ghi chú nội bộ `[NHÓM BỔ SUNG]`; các nguồn [10], [33], [38] cần được rà soát. | Kiểm tra bản gốc, thông tin thư mục và nội dung trích dẫn; xóa ghi chú sau khi xử lý. Nếu không xác minh được nguồn, thay bằng nguồn phù hợp hoặc điều chỉnh nhận định. |
| H03 | 1.4.2, 2.1, Reference [16] | Nghị định về hóa đơn điện tử chưa thống nhất giữa các phần. | Kiểm tra văn bản hiện hành và đồng bộ số hiệu, tên văn bản, trích dẫn. Báo cáo hiện dùng 123/2020 ở 1.4.2 và 254/2026 ở 2.1. |
| H04 | NFR-08, Table 8, 3.7.3 | Mô tả làm tròn đến đồng nguyên chưa nhất quán với costing có phần thập phân. | Đối chiếu implementation; ghi rõ precision, rounding mode và thời điểm làm tròn riêng cho Invoice, Payment và Production Costing. |
| H05 | 4.3.5, Figure 39 | Actual cost 7,666.67 VND trừ planned cost 3,222.22 VND cho 4,444.45 VND, nhưng báo cáo ghi variance 4,444.44 VND. | Kiểm tra giá trị chưa làm tròn; giải thích sai lệch hiển thị nếu phù hợp hoặc sửa lỗi tính toán nếu có. Không tự đổi số liệu đo. |
| H06 | FR-13, TC-16, C2 | Ví dụ 4 và 3 ghế với giá 900,000 VND không phân biệt được cumulative rounding với làm tròn từng hóa đơn. | Thêm test có phần lẻ, nếu hệ thống hỗ trợ số lượng/đơn giá tương ứng; so sánh tổng partial invoices với single invoice. |
| H07 | 3.7.3, Table 19 | Cần làm rõ scheduled supply của WO-0002 khi đã báo cáo good output. | Kiểm tra thời điểm nhập kho và lượng open supply; xác nhận không double-count giữa available stock và scheduled supply. |
| H08 | 3.7.3, 4.11, 5.3 | Giới hạn costing đối với tồn kho cùng mã sản phẩm từ nhiều Work Order. | Xác minh điều kiện valuation check/close; mô tả chính xác phạm vi management costing và ảnh hưởng khi triển khai thực tế. Không bắt buộc xây dựng lại inventory valuation nếu ngoài scope. |
| H09 | 4.5, 4.7, 4.9, Appendix A.3 | Kết quả acceptance 30/30 PASS cần được phân biệt với lần retest Sales Order mới nhất và các chỉ tiêu performance chưa đạt. | Ghi ngày, build, môi trường và kết quả từng lần kiểm thử; cập nhật mục tiêu Achieved/Partially achieved theo bằng chứng cuối cùng. |

## 2. Ưu tiên trung bình – Hoàn thiện nội dung theo chương

| ID | Vị trí | Công việc cần thực hiện |
|---|---|---|
| M01 | Abstract | Bổ sung kết quả định lượng đã xác nhận: test pass, API permission, backend coverage, MRP performance và chỉ tiêu chưa đạt. |
| M02 | 1.1 | Giải thích đặc trưng SME Discrete Manufacturing: sản phẩm rời rạc, BOM nhiều cấp, routing, sản xuất theo đơn hàng; liên hệ bàn và ghế gỗ. |
| M03 | 1.2 – P4, P5 | Bổ sung ví dụ về cost variance và work-center overload; phân biệt ví dụ mô phỏng với bằng chứng doanh nghiệp thực tế. |
| M04 | 1.3 – O7 | Giới hạn tuyên bố 100% API permission trong phạm vi các trường hợp được kiểm thử. |
| M05 | 1.4.2 | Ghi rõ Customer Returns nếu đó là chức năng ngoài scope, tránh nhầm với Material Return đã triển khai. |
| M06 | 2.5 | Làm rõ lý do chọn phát triển OmniPlant thay vì sử dụng ERPNext/Odoo; không tuyên bố nhanh hơn, rẻ hơn hoặc dễ dùng hơn khi chưa đo. |
| M07 | Table 10 | Làm rõ Java 17 và JDK 21 (target, build, runtime hoặc test); bổ sung Render nếu đúng môi trường triển khai thực tế. |
| M08 | Table 7, Table 11, FR-11, Table 35–36 | Đối chiếu trách nhiệm và quyền thực tế của Plant Director, Production Planner, Purchasing Officer, Production Supervisor; làm rõ audit log, BUY conversion, purchase requisition và approval. |
| M09 | NFR-01 | Phân biệt protected API và public API như login, activation. |
| M10 | 3.7.3 | Giải thích `max(safetyStock, reorderPoint)` là quyết định nghiệp vụ của OmniPlant và cách tránh cộng stock target nhiều lần. |
| M11 | Figure 32 | Bổ sung phép tính đầy đủ của Paint: gross 0.3 L, available 16.1 L, net 4.2 L; giải thích các thành phần thực tế dẫn đến kết quả. |
| M12 | Table 20 | Ghi giá trị thời gian chưa làm tròn hoặc dùng dấu xấp xỉ; giải thích cách tính thời gian, capacity units, labour và overhead. |
| M13 | 3.10, 4.11 | Làm rõ Separation of Duties: phân biệt quyền theo role và quy tắc cấm người tạo tự duyệt; xác minh backend có enforce hay không. |
| M14 | 3.12 | Đồng bộ tiêu chí acceptance với kết quả NFR thực tế; không coi toàn bộ NFR đã đạt nếu còn chỉ tiêu FAIL. |
| M15 | 3.13 | Bổ sung deployment diagram và hướng dẫn tái lập môi trường: frontend, backend, PostgreSQL, Redis, biến môi trường cần thiết (không công khai secret). |
| M16 | Chapter 5 | Cập nhật Conclusion, Future Works và Conditions for a Pilot Deployment theo kết quả đã chốt. |

## 3. Testing – Các công việc cần hoàn thiện

- [ ] **T01 – Functional Testing:** Chạy lại các test bị ảnh hưởng bởi thay đổi trên build cuối; nếu đủ thời gian, regression toàn bộ 30 test cases.
- [ ] **T02 – Automated Testing:** Bổ sung số lượng test pass/fail/skipped của từng suite (backend unit, integration, frontend); lưu kết quả thực tế.
- [ ] **T03 – Performance Testing:** Ghi rõ cấu hình máy, môi trường, phiên bản build, dataset, số lần đo, warm-up, caching và thống kê sử dụng.
- [ ] **T04 – Load Testing (khuyến nghị):** Nếu có thời gian, kiểm thử nhiều người dùng đồng thời; ghi concurrency, throughput, response time và error rate. Nếu chưa làm, nêu rõ giới hạn, không ghi kết quả giả định.
- [ ] **T05 – Security Testing:** Bổ sung matrix đầy đủ hoặc log đã ẩn thông tin nhạy cảm cho 192 lượt gọi API; phân biệt kiểm tra permission layer với thành công của nghiệp vụ. Kiểm tra dữ liệu trước/sau bằng nội dung bản ghi nếu muốn chứng minh không có thay đổi, không chỉ dựa vào số lượng dòng.
- [ ] **T06 – Regression Testing:** Ghi lại defect, nguyên nhân, cách sửa, commit/build và bằng chứng retest, đặc biệt TC-03 và Sales Order.
- [ ] **T07 – Frontend Coverage:** Giữ rõ phạm vi 81.68% line coverage chỉ của bốn file được chọn; không coi là coverage toàn bộ frontend.
- [ ] **T08 – Performance Target:** Giữ kết quả Sales Order Detail 1,135.5 ms so với target 1,000 ms (FAIL) nếu chưa có phép đo mới đáng tin cậy; nếu tối ưu, đo lại theo cùng phương pháp. Không kết luận nguyên nhân chỉ bằng cách so sánh API local với frontend hosted.
- [ ] **T09 – Test Evidence:** Đính kèm ảnh chụp, log, report hoặc đường dẫn bằng chứng, ngày chạy và build/commit tương ứng; tránh chứa thông tin đăng nhập hoặc token.
- [ ] **T10 – Edge Cases:** Kiểm tra cumulative rounding, open WO supply, stock target nhiều demand line, scrap rate, lot hết hạn/HOLD/REJECTED, concurrency và quyền cross-plant theo mức độ rủi ro và phạm vi dự án.

### Số liệu đang được ghi nhận trong báo cáo (cần cập nhật nếu retest)

| Chỉ số | Kết quả được báo cáo |
|---|---|
| Requirement-based acceptance | 29/30 vòng đầu; 30/30 sau khi sửa TC-03 |
| API permission matrix | 192/192 đúng kỳ vọng; 145 bị từ chối và 47 qua permission layer |
| Backend line / branch coverage (gồm integration) | 84.9% / 70.7% |
| Frontend line / branch coverage (4 file) | 81.68% / 70.55% |
| MRP với 1,000 items | Median 6.0 s; target ≤ 10 s |
| Sales Order Detail | Median 1,135.5 ms; target 1,000 ms – FAIL |
| Screen-load targets | 2/3 đạt |
| Achievement of objectives | 7/8 Achieved, 1/8 Partially achieved theo bảng hiện tại |
| External expert/user evaluation | Chưa thực hiện |

### Ví dụ đề xuất cho test cumulative rounding (H06)

Giả sử hệ thống hỗ trợ số lượng theo kg, đơn giá 101 VND/kg, xuất hai hóa đơn cho 0.5 kg mỗi lần, và dùng quy tắc half-up đến đồng nguyên:

| Phương pháp | Invoice 1 | Invoice 2 | Tổng |
|---|---:|---:|---:|
| Independent rounding | 51 | 51 | 102 |
| Cumulative rounding | 51 | 50 | 101 |
| Single invoice (1 kg) | — | — | 101 |

Đây là **kịch bản đề xuất**, chưa phải test đã chạy. Điều chỉnh dữ liệu cho phù hợp với implementation, precision và rounding mode thực tế.

## 4. Hình thức và trình bày

- [ ] **F01:** Kiểm tra thứ tự Appendix (đang thiếu A.5); đánh số lại và cập nhật cross-reference nếu không có nội dung bị bỏ sót.
- [ ] **F02:** Cập nhật Table of Contents, List of Figures, List of Tables và số trang sau khi chỉnh sửa.
- [ ] **F03:** Thống nhất tên thuật ngữ, tên role, document status, ký hiệu FR/NFR/TC và cách viết Work Order, Sales Order, etc.
- [ ] **F04:** Kiểm tra khả năng đọc chữ trong ERD, Use Case, Activity và Sequence Diagram, nhất là khi in.
- [ ] **F05:** Thống nhất định dạng tiền VND, số lượng, dấu thập phân và đơn vị thời gian theo quy tắc nghiệp vụ.
- [ ] **F06:** Rà soát ngữ pháp tiếng Anh, chính tả, cách viết hoa, caption và định dạng References.
- [ ] **F07:** Kiểm tra không còn TODO, ghi chú nội bộ, placeholder, thông tin nhạy cảm hoặc kết quả chưa xác minh.

## 5. Thứ tự thực hiện đề xuất

- [ ] 1. Sửa hoặc xác minh lỗi tạo Sales Order và quyền Customer catalog (H01, M08).
- [ ] 2. Kiểm tra các quy tắc MRP và Costing (H04–H08, M10–M12).
- [ ] 3. Bổ sung test và chạy regression trên phiên bản cuối (T01–T10).
- [ ] 4. Đồng bộ requirements, test results, limitations và achievement of objectives (H09, M04, M09, M13–M14).
- [ ] 5. Hoàn thiện References và thông tin văn bản pháp luật (H02–H03).
- [ ] 6. Hoàn thiện bối cảnh SME, Related Works, architecture và deployment (M02–M03, M05–M07, M15).
- [ ] 7. Cập nhật Abstract và Conclusion sau khi chốt kết quả (M01, M16).
- [ ] 8. Kiểm tra hình thức và xuất bản cuối cùng (F01–F07).

## 5b. Kết quả xử lý (02/12/2026)

**Bản kết quả:** `report/OmniPlant_Capstone_3_Report_Merged.docx` (110 trang, 64 hình, 43 bảng). Bản này ghép hai nguồn:
- **Chương 4 và Phụ lục A.6:** lấy theo bản FE `report/OmniPlant_Capstone_3_Report_Sales_Checked.docx` (hình FE chèn, chuỗi SO-000002).
- **Các phần còn lại:** các bản sửa checklist ở chương 1–3, 5 và References.

Nội dung FE đã được đưa vào file nguồn (`report/cp3/src/04-results.md`, `05-conclusion.md`, ảnh ở `report/cp3/assets/fe-2026-12-02/`), nên build lại sẽ không mất phần của FE. File của FE được giữ nguyên.

Trạng thái: **Đã sửa** · **Giữ** (đúng sẵn) · **Xung đột** (trái quyết định trước của nhóm, không làm) · **Chờ FE/BE** (xem 5c).

| ID | Trạng thái | Đối chiếu và việc đã làm |
|---|---|---|
| H01 | Đã sửa một phần · Chờ FE/BE | Bản sửa BE: `FX-1130`, commit `765b0c8` (test tự động, kiểm trên bản sao VietWood cục bộ), chưa lên Render. Bảng vai trò 4.7 ghi sai "Created a draft sales order" → sửa thành "creating a new draft was disabled". Đoạn 4.7 và dòng hạn chế 4.11 viết lại: nêu nguyên nhân, bản sửa và việc kiểm lại đang chờ. Còn khung vàng 12a |
| H02 | Đã sửa | [10] điều 8.4, 8.5.2, 8.6, 8.7 khớp mục lục ISO 9001:2015; [38] tác giả Jena, Dalal, Tishkin, bản -09 ngày 21/11/2026 (datatracker); [33] URL Redis sang `/docs/latest/`. Đã xoá ghi chú `[NHÓM BỔ SUNG]` ở References |
| H03 | Đã sửa | 1.4.2 dùng Nghị định 254/2026/NĐ-CP, khớp 2.1 và tài liệu tham khảo |
| H04 | Đã sửa | Theo code: hoá đơn và thanh toán đồng nguyên, HALF_UP cộng dồn theo dòng đơn (`InvoicePricing`, cột scale 0); giá thành HALF_UP 6 chữ số, đơn giá và phút 12 chữ số, số trung gian 34 chữ số có nghĩa (`CostMath`). Sửa NFR-08, bảng rủi ro, 3.7.3 |
| H05 | Đã sửa | Bản FE có câu "variance 4,444.44". 4.3.5 thêm giải thích: chênh lệch tính từ số chưa làm tròn (7,666.666667 − 3,222.222222 = 4,444.444445) rồi mới hiển thị 2 chữ số. Số đo giữ nguyên |
| H06 | Đã sửa (không chạy test mới) | Ca phần lẻ đã có test tích hợp BE (`SalesInvoiceIT.partialInvoicesOfAThird_*`, `InvoicePricingTest`). 3.7.3 ghi rõ TC-16 trên giao diện dùng số nguyên; ca phần lẻ do test tự động kiểm |
| H07 | Đã sửa | Theo code: nguồn cung từ lệnh = kế hoạch − đã nhập kho, chỉ tính lệnh RELEASED và IN_PROGRESS. Thêm giải thích WO-0002 dưới bảng MRP: không đếm hai lần |
| H08 | Đã sửa | Quy tắc định giá khớp code. Thêm ảnh hưởng khi triển khai thật vào 4.11 và điều kiện pilot ở 5.3 |
| H09 | Đã sửa một phần · Xung đột | 4.5 tách rõ kết quả 30/30 với phát hiện Sales và chỉ tiêu tải màn hình chưa đạt. **Không** ghi ngày/build, vì nhóm đã yêu cầu bỏ ngày test/deploy. Đã gỡ các ngày FE thêm ở 4.2, 4.7 và chú thích hình capacity |
| M01 | Xung đột | Nhóm đã yêu cầu abstract không có số liệu test |
| M02 | Đã sửa | 1.1 thêm đoạn sản xuất rời rạc theo đơn (bàn, ghế, BOM nhiều cấp, routing) |
| M03 | Đã sửa | P4, P5 thêm ví dụ, ghi rõ "simulated illustration" |
| M04 | Đã sửa | O7 (1.3, 4.9) và NFR-01 giới hạn trong ma trận đã kiểm |
| M05 | Đã sửa | 1.4.2 tách trả hàng của khách với trả vật tư cho lệnh |
| M06 | Đã sửa | 2.5 thêm lý do tự xây thay vì cấu hình ERPNext/Odoo, không tuyên bố hơn |
| M07 | Đã sửa | Java 17 (pom, CI, image Temurin 17 trên Render); test cục bộ có JDK 21. Bảng công nghệ thêm Render |
| M08 | Đã sửa | Đối chiếu `scripts/demo-capstone2/catalogue.sh` và `CostAccess`: Plant Director không đọc audit log, không tự chạy bản tính xem trước (thiếu `PERM_PRODUCTION_COST_CALCULATE`); Purchasing có quyền PR nhưng PR ngoài luồng đánh giá. Sửa bảng vai trò và UC-3 |
| M09 | Đã sửa | NFR-01 nêu các endpoint xác thực công khai |
| M10 | Đã sửa | 3.7.3 giải thích `max(safetyStock, reorderPoint)` và việc chỉ cộng một lần mỗi pool |
| M11 | Đã sửa | 4.3.1: 0,3 + 20,0 − 16,1 = 4,2 L |
| M12 | Đã sửa | 36,67 phút ghi là xấp xỉ (36,666…); bảng ghi rõ hiển thị 2 chữ số |
| M13 | Giữ | Code chặn tự duyệt cấp vượt BOM (`PERM_MATERIAL_ISSUE_OVERRIDE`); phiếu nhập thành phẩm không chặn. 3.4.1 và 4.11 đã mô tả đúng |
| M14 | Đã sửa | 3.12 nêu: mục tiêu trượt chỉ tiêu là "partially achieved" |
| M15 | Đã sửa | 3.13 thêm deployment diagram (Vercel → Render → PostgreSQL, Redis, SMTP) và bảng tên biến môi trường, không ghi giá trị |
| M16 | Đã sửa | 5.3 thêm điều kiện cất thành phẩm và việc kiểm lại Sales; Chapter Summary cập nhật danh mục sơ đồ |
| T02, T03, T09 | Xung đột | Nhóm đã yêu cầu bỏ số lượng unit test và ngày/build |
| T04 | Giữ | Chưa đo tải đồng thời; 4.11 và 5.2 đã nêu là giới hạn |
| T07, T08 | Giữ | Báo cáo ghi đúng phạm vi coverage 4 file và kết quả 1.135,5 ms FAIL |
| T01, T06 | Chờ FE/BE | Kiểm lại Sales và các TC liên quan (5c) |
| T05, T10 | Chưa làm | Không tự thêm kết quả test |
| F01 | Đã sửa | Phụ lục A.6/A.7 của bản FE → A.5/A.6, cập nhật chỗ dẫn chiếu |
| F02 | Đã sửa | Mục lục, danh mục hình, bảng cập nhật bằng Word |
| F04 | Đã sửa | Sơ đồ UML, state, ERD, deployment chữ ~7–8pt khi in |
| F05 | Đã sửa một phần | Thống nhất dạng "VND 619,500"; không còn dấu chấm phân nghìn. Chưa rà toàn bộ đơn vị thời gian |
| F07 | Chờ FE | Còn 1 khung vàng: 12a (kiểm lại Sales). Các khung ảnh đã được FE lấp |
| F03, F06 | Chưa làm riêng | Chưa rà soát toàn văn về thuật ngữ và ngữ pháp |

## 5c. Việc còn lại cho FE (và BE)

| # | Ai | Việc | Kết quả cần gửi | Chỗ cập nhật trong báo cáo |
|---|---|---|---|---|
| 1 | **BE** | Deploy bản có `FX-1130` (commit `765b0c8`) lên Render rồi báo FE. Bản sửa chỉ nới quyền **đọc** danh mục khách hàng cho người dùng theo plant; không có migration, không thêm quyền | Xác nhận đã deploy | Điều kiện cho việc 2 |
| 2 | FE | **Kiểm lại tạo Sales Order** (H01, T01, T06) bằng tài khoản Sales Officer Bình Dương: Create draft → chọn khách và vật tư → lưu → confirm. Sau đó kiểm `sales.dongnai` vẫn bị từ chối đơn của Bình Dương | PASS/FAIL, số đơn SO-…, trace id nếu lỗi, 1 ảnh đơn đã Confirmed | 4.7 (khung vàng 12a, ô Sales Officer trong bảng), 4.5 (đoạn tách 30/30), 4.11, 5.3 |
| 3 | FE | **Chạy lại TC-01, TC-24, TC-30** trên bản deploy cuối (T01), TC-01 phải dùng đúng tài khoản Sales Officer | Bảng TC / kết quả / số chứng từ như A.3 | A.3 (bảng kết quả) |
| 4 | FE *(tuỳ chọn)* | **Đo lại thời gian mở chi tiết Sales Order** (T08), chỉ khi FE đã tối ưu, đúng phương pháp cũ (10 lần, có cache, cùng cửa sổ) | Trung vị và các lần đo | 4.7, 4.9 (O8), 4.11. Không đo lại thì giữ FAIL 1.135,5 ms |
| 5 | FE *(tuỳ chọn)* | **Ảnh có dấu thời gian:** vài ảnh (vd. phiếu trả MR-991371DA, lệnh WO-CP3-QA-WIP-1130) hiện ngày giờ trên màn hình. Báo cáo đã bỏ ngày test/deploy; muốn đồng bộ thì chụp lại hoặc che phần ngày | Ảnh thay thế cùng nội dung | 4.5 |
| 6 | FE | **Xác nhận cách đo thời gian tải** trên Render Free: có bỏ lần gọi đầu khi máy vừa thức dậy (khởi động lại khoảng 1 phút) không | Có/Không | 4.7 (đoạn "Screen load time") |

**Cách gửi thay đổi:** gửi ảnh và kết quả cho người giữ file nguồn để cập nhật `report/cp3/src` rồi build lại. Nếu sửa thẳng trong Word thì sau đó **không** build lại từ Markdown, vì build sẽ ghi đè phần sửa trong Word.

**Quy ước chụp ảnh:** chụp trên bản deploy VietWood, giao diện tiếng Anh, plant Binh Duong, cửa sổ 1280 × 720, zoom 100%; không để lộ mật khẩu, token, email cá nhân.

## 6. Nguyên tắc chốt báo cáo

- Không chuyển FAIL thành PASS nếu chưa có bằng chứng retest.
- Không thay đổi kết quả đo để khớp với mục tiêu; nếu không đạt, ghi rõ giới hạn và hướng cải thiện.
- Phân biệt dữ liệu mô phỏng VietWood với dữ liệu doanh nghiệp thực tế; không tuyên bố đã được người dùng bên ngoài đánh giá.
- Không cần mở rộng toàn bộ scope để xử lý mọi limitation; mô tả trung thực các hạn chế còn tồn tại.
- Các điểm cần đối chiếu code, cấu hình, nguồn pháp lý và log test chưa được xác minh độc lập chỉ từ báo cáo. Cần nhóm xác nhận trước khi thay đổi kết luận kỹ thuật.

# Xác nhận hợp đồng phân quyền toàn hệ thống OmniPlant

**Loại** `FE_QUESTION` · **Bản** v1 · **Ngày soạn** 2026-12-11 · **Đầu mối** Frontend → Backend

## §0 — Kết luận trong 3 dòng

- **Vấn đề** — Cần chốt một ma trận quyền hiệu lực để hồ sơ đăng nhập, API, sidebar, trang và thao tác dùng cùng quy tắc. Ca mở đầu là `planner` không thấy Bill of Materials trên demo VietWood.
- **Ảnh hưởng** — Chưa xác định `planner` có thể thực hiện cảnh BOM theo phân vai video gốc. Các luồng dùng danh mục tham chiếu, luồng chuyển vai trò và kiểm tra hai Plant cần cùng chuẩn đối chiếu trước khi nghiệm thu.
- **Mức ưu tiên** — P1 cho ca Planner/BOM vì chặn một cảnh theo phân vai gốc. Chưa có căn cứ kết luận mức ảnh hưởng của các màn hình khác trên môi trường hiện tại.

## §1 — Phạm vi

**Trong phạm vi**

- Phiên đăng nhập và quyền hiệu lực từ `GET /api/auth/v1/me`, gồm `roles`, `permissions`, `scopes[].scopeType`, `scopes[].companyId`, `scopes[].plantId`, `scopes[].permissions` và `defaultPlantId`. Cần đối chiếu với assignment đang hiệu lực, quy tắc hợp quyền và thay đổi quyền trong phiên.
- Toàn bộ operation trên bản Backend hiện hành mà OmniPlant sử dụng hoặc cung cấp cho FE. Với từng operation, xác nhận ai có quyền, phạm vi gắn vào tài nguyên nào, điều kiện business state, quyền cần cho dữ liệu tham chiếu, quyền theo trường và các trường hợp từ chối. Tách quyền vào trang, quyền lấy danh sách/chi tiết và quyền ghi dữ liệu. Danh sách nhóm và các operation ưu tiên nằm ở §3.
- Đối chiếu cấu hình demo của `admin`, `planner`, `supervisor`, `storekeeper`, `director`, `inspector`, `worker`, `buyer`, `sales`, `sales.dongnai`, kể cả quyền kế thừa qua vai trò nền `OPERATOR` nếu có. Xác nhận `VIETWOOD`, `PLANT-BINHDUONG` và `PLANT-DONGNAI` bằng ID thực của môi trường khi trả lời.

**Ngoài phạm vi**

- Đợt này chỉ xin xác nhận contract và cấu hình hiện hành. Phần cần BE triển khai code **không có**. Việc đề xuất thay đổi code hoặc assignment sẽ thành công việc riêng sau khi hai bên chốt chính sách và bằng chứng.
- Kịch bản video gốc giữ nguyên phân vai. Phạm vi tài liệu là xác nhận quyền tương ứng. Không đề nghị mở rộng scope, tạo tài khoản, thay trạng thái dữ liệu nghiệp vụ, đổi payload hoặc thiết kế lại UI.

**Môi trường** — FE demo VietWood tại `https://omniplant.vercel.app`. Baseline đọc mã FE local `51b557b`. Chưa xác nhận SHA FE đang phục vụ, revision Backend, migration hoặc snapshot seed của deploy hiện tại. Tài liệu vận hành có nhắc seed V101 `vietwood-crossplant-before-video-2026-12-07.dump`. BE xác nhận snapshot thực tế trước khi dùng V101 làm mốc. Trong tài liệu này, đường dẫn HTTP tính từ context `/api` của Backend.

## §2 — Bằng chứng và cách đối chiếu cùng phiên

### Ca A · Planner không thấy Bill of Materials

| Mảnh | Hiện có |
|---|---|
| Request thật | Chưa thu được request `GET /api/auth/v1/me` hoặc request BOM của phiên `planner` đang gặp lệch. |
| Response thật | Chưa có HTTP status, `code` hay response body từ cùng phiên. Mục sidebar vắng không cho biết Backend đã nhận request BOM hay chưa. |
| `X-Trace-Id` | Không có cho ca hiện tại. |
| Môi trường và thời điểm | Người vận hành ghi nhận trên deploy demo trong cuộc trao đổi ngày 2026-12-11, giờ ICT cụ thể chưa có. Lượt FE kiểm tra sau đó thấy trình duyệt ở trang Sign in và không có phiên Planner để tái hiện. |
| ID bản ghi | Chưa có `userId`, assignment ID, companyId, plantId hoặc bomId từ ca thử. Mã tra cứu định hướng là `planner`, `VIETWOOD`, `PLANT-BINHDUONG`, `FG-DINING-CHAIR`, revision `A`. |

**Mong đợi theo kịch bản gốc** — `planner` thấy **Production setup → Bill of Materials** và mở cây BOM ghế bản A.

**Thực tế do người vận hành báo** — `planner` không thấy mục Bill of Materials trên sidebar.

**Đã kiểm chứng từ mã FE** — Sidebar và route danh sách/chi tiết BOM cùng dùng `PERM_BOM_READ` trên tài nguyên Company. FE chấp nhận quyền hiệu lực từ đúng Company hoặc Global. Grant chỉ trên Plant không đạt điều kiện này. Production Estimation dùng cùng mã quyền theo Plant đích. Tên role và việc mã quyền xuất hiện trong danh sách tổng không đủ để FE xác định quyền trên một tài nguyên. Bộ kiểm tra FE liên quan có 35 ca đạt.

**Ghi nhận lịch sử** — Nhật ký FE ngày 2026-12-07 ghi nhận `planner` từng được gán role `CAPACITY_PREVIEW_CATALOG_READ` gồm `PERM_BOM_READ` và `PERM_ROUTING_READ` qua `SCOPE-COMPANY-VIETWOOD`. Cùng lượt đó Planner chạy được Capacity Preview. Dữ liệu này thuộc lượt ngày 07/12, chưa xác nhận assignment còn hiệu lực hoặc đã được giữ lại trên deploy ngày 11/12.

**Giả định cần kiểm** — Ca hiện tại có thể thiếu grant Company hiệu lực, hồ sơ phiên đang cũ, hoặc FE và BE đang dùng khác phạm vi cho cùng operation. Chưa xác định nguyên nhân và chưa ghi nhận lỗi API trong ca này.

### Phép đối chiếu đề xuất

1. Trên đúng bản deploy, ghi revision BE, thời điểm ICT và định danh `planner` / Company / Plant / BOM. Dùng phiên mới, thu `GET /api/auth/v1/me` và bản ghi assignment hiệu lực cùng thời điểm. Giữ các mảng quyền theo scope và che thông tin đăng nhập, token.
2. Dùng cùng actor gọi lần lượt `GET /api/v1/companies/{companyId}/boms`, `GET /api/v1/boms/{bomId}` và `GET /api/v1/boms/{bomId}/tree` cho BOM ghế bản A. Ghi header scope thực gửi, method, URL sau khi thay ID, status, `code`, `X-Trace-Id` và phần response liên quan. Nếu list của Planner bị từ chối, lấy ID BOM từ một phiên đối chứng có quyền rồi dùng chính ID đó để kiểm detail/tree với Planner.
3. Đối chứng cùng operation với một tài khoản đã có grant Company hoặc Global hợp lệ và một tài khoản chỉ có quyền Plant tương ứng, nếu có sẵn. Giữ nguyên Company/BOM đích. Nếu cần fixture bổ sung, ghi đó là ca chưa chạy cho đến khi có môi trường thử phù hợp. Với cách ly Plant, dùng `sales` ở Bình Dương và `sales.dongnai` ở Đồng Nai trên đơn đã xác định ID thật.
4. Đối chiếu policy đã chốt với kết quả cả ba lớp cùng lượt. Nếu API cho đọc với grant Plant nhưng menu và route bị FE chặn thì đưa vào đối chiếu FE. Nếu contract và API đều yêu cầu Company mà phiên thiếu grant Company thì kiểm cấu hình/hiệu lực assignment. Nếu snapshot quyền chứa đúng grant và API vẫn từ chối một call hợp lệ thì kiểm rule Backend theo trace trước khi mở defect.

## §3 — Đầu ra mong đợi

| # | Đầu ra kiểm được | Endpoint hoặc phạm vi | Chặn FE? |
|---|---|---|---|
| O1 | BE cung cấp revision/tag, migration và snapshot seed đang chạy cho deploy được dùng đối chiếu. Các kết quả kiểm ghi môi trường và mốc thời gian cùng lượt. | FE demo VietWood và BE phục vụ demo | Có, với kết luận trên deploy |
| O2 | BE trả một ma trận theo `HTTP method + path` hoặc `operationId` cho toàn bộ operation trong OpenAPI phiên bản đã xác nhận. Mỗi operation có dòng hoặc dẫn chiếu đến policy dùng chung. Operation public ghi rõ `PUBLIC`. | Toàn bộ operation của Backend hiện hành | Có, với việc đồng bộ theo từng nhóm |
| O3 | Mỗi dòng xác định permission logic `ALL`/`ANY` và ngoại lệ role/service nếu có, scope của tài nguyên đích, nguồn xác định scope và yêu cầu header. Các điều kiện business state, quyền phụ thuộc và quyền hiển thị trường nhạy cảm có cột riêng. | Các operation ở O2 và API danh mục đi kèm | Có |
| O4 | BE cung cấp bảng hiệu lực theo tài khoản demo, mỗi dòng có username, role, scope type, mã và ID tài nguyên, trạng thái hoặc thời hạn assignment, kèm mã quyền hiệu lực theo scope. Chỉ gửi dữ liệu quyền cần đối chiếu. | `GET /api/auth/v1/me`, `GET /api/access/v1/assignments` | Có |
| O5 | BE đánh dấu từng ca V01–V08 `ALLOW`, `DENY` hoặc `CHƯA THỬ`, kèm permission/scope và policy nghiệp vụ áp dụng. Các ca đã chạy có status/`code` và trace cùng lượt nếu dịch vụ phát trace. Kèm một ca cách ly Plant và một ca scope sai hoặc thiếu. | Bảng video gốc và §4 | Có, với các cảnh liên quan |
| O6 | BE chỉ rõ nguồn chuẩn mà FE sẽ theo ở các lần đổi quyền sau, gồm định danh phiên bản của ma trận và cách báo thay đổi quyền hoặc scope. | Tài liệu hoặc bản xuất policy hiện hành | Có, với nghiệm thu toàn hệ thống |

**Cột tối thiểu của ma trận BE**

```text
method | path/operationId | auth/public | permissions (ALL/ANY) | role/actor exception
resource scope | scope source | header rule | reference/dependent permissions
business preconditions | field visibility | denial HTTP/code | policy version
```

### Nhóm operation phải có trong ma trận

| Nhóm | Các ranh giới cần mô tả |
|---|---|
| Xác thực, tài khoản, cấu hình quyền | Đăng nhập, refresh, logout, đổi/khôi phục mật khẩu theo hợp đồng hiện hành. User, role, permission catalog, scope, assignment, grant/revoke/expiry, trạng thái khóa tài khoản; quyền đọc và quản lý riêng nếu API phân biệt. |
| Công ty, nhà máy, kho, danh mục | Company/Plant/Warehouse, UOM, Item, Supplier, Customer, cấu hình kho và định mức tồn; master list/detail/write so với quyền tham chiếu trong form hoặc picker. |
| BOM, Routing, năng lực | List/detail/tree, version, draft, copy, activate/deactivate, Estimation, Work Centers, Shifts, Calendars, Capacity Board/Preview và điều chỉnh lịch; tài nguyên Company, Plant và nguồn kho trong cùng phép tính. |
| Tồn kho và truy vết | Dashboard/stock/report, balance/position, lot/movement, receive/issue/adjust/count, transfer, giữ chỗ và lịch sử nguồn. |
| Bán hàng và hoạch định | SO, giá bán, confirm/cancel, giữ nhả thành phẩm, Demand, Standard và Commercial MRP, requirement, chuyển MAKE/BUY, lịch sử/hủy chuyển, đối quyền danh mục và quyền ghi đích. |
| Mua hàng và QC đầu vào | PO, phiếu nhận, ứng viên nhận, post/reverse, duyệt hoặc QC nếu có, xem kết quả theo lô và quyền nhập kho. |
| Sản xuất và QC đầu ra | WO CRUD/lifecycle, readiness/reservation, cấp thường/cấp vượt, approve/reject, operation reports, WIP/consumption/return, phiếu nhập và production QC, truy cập liên kết giữa các chứng từ. |
| Giao hàng và tài chính | Delivery candidate/source/draft/post/cancel; invoice/preview/post/print; payment/allocation/post; quyền xem tiền, công nợ và giá trong projection liên quan. |
| Giá thành và đóng sản xuất | Standard cost, cost rates, baseline, preview/detail/finalize, operational close và financial close; giữ ranh giới giữa quyền vận hành và quyền xem tiền. |
| Nhập dữ liệu, audit và operation còn lại | Template/preview/commit/history và ownership theo loại import; Audit list/detail và trường nhạy cảm; mọi operation có trên OpenAPI hiện hành nhưng chưa nêu tên ở trên. |

### Các ca ưu tiên theo nguyên bản video 8 clip

| Ca | Vai trò trong kịch bản gốc | Operation hoặc việc cần chốt |
|---|---|---|
| V01 · BOM | `planner` | `GET /api/v1/companies/{companyId}/boms`, `GET /api/v1/boms/{bomId}`, `GET /api/v1/boms/{bomId}/tree`. Chốt scope đọc của từng operation cho revision A. |
| V02 · Ước lượng thiếu | `planner` | `POST /api/v1/planning/production-estimates` với đích Plant hoặc Warehouse và `X-Plant-Id` tương ứng, cùng quyền tham chiếu Item/Warehouse. |
| V03 · Commercial MRP | `planner` | `POST /api/v1/planning-runs/commercial`, `POST /api/v1/planning-runs/{runId}/conversions`. Xác nhận riêng quyền đọc Demand/SO, xem kết quả và chuyển requirement MAKE thành WO nháp. Dùng dòng `SO-0001` 20 ghế làm bối cảnh. |
| V04 · Giữ vật tư | `supervisor` | `POST /api/v1/work-orders/{workOrderId}/plan`, `POST /api/v1/work-orders/{workOrderId}/reserve`, `POST /api/v1/work-orders/{workOrderId}/release` trên cùng WO. Xác nhận riêng từng lệnh và việc Release bị chặn do chưa đủ reservation khi actor đã có quyền. FE hiện dùng `PERM_WORK_ORDER_MANAGE` cho Plan/Release và `PERM_MATERIAL_RESERVATION_MANAGE` cho Reserve. |
| V05 · Cấp vượt | `storekeeper` gửi, `director` duyệt | `POST /api/v1/work-orders/{workOrderId}/material-issues` và `POST /api/v1/work-orders/{workOrderId}/material-issues/{issueId}/approve`. Tách quyền xin cấp vượt, xem queue, approve/reject và override nếu có. Dùng `WO-0002`, `RM-TABLE-LEG` là mã tra cứu seed. |
| V06 · QC và nguồn giao | `storekeeper` lập/gửi phiếu và xem nguồn giao, `supervisor` duyệt nhập, `inspector` quyết định QC | `POST /api/v1/work-orders/{workOrderId}/production-receipts`, `POST /api/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/submit`, `POST /api/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/approve`, `POST /api/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/qc-decisions`. Đối chiếu `GET /api/sales-orders/v1/{salesOrderId}/delivery-candidates` và `GET /api/sales-orders/v1/{salesOrderId}/lines/{salesOrderLineId}/delivery-sources`. Xác nhận đích `WH-FG`, tính khả dụng trước/sau QC và quyền đọc nguồn của `storekeeper`. Vai duyệt cần BE xác nhận theo kịch bản gốc. |
| V07 · Hai Plant | `sales`, `sales.dongnai` | `GET /api/sales-orders/v1`, `GET /api/sales-orders/v1/{salesOrderId}` và truy cập chứng từ liên kết. Dùng `SO-0001` ở Bình Dương và `SO-XPLANT-DN` ở Đồng Nai. Cần kiểm mở trực tiếp ID đơn Bình Dương bằng phiên Đồng Nai. |
| V08 · Audit | `admin` | `GET /api/v1/audit-logs` và `GET /api/v1/audit-logs/{auditLogId}`. Chốt scope, action code thực tế và actor ghi cho yêu cầu cấp vượt, duyệt và quyết định QC. |

Cảnh mở đầu dùng Dashboard. Trong ma trận, BE xác nhận quyền đọc các số liệu tổng quan và quyền mở liên kết drill-down riêng.

## §4 — Hợp đồng lỗi cần xác nhận

Các giá trị dưới đây là điểm đối chiếu hoặc đề xuất hiển thị của FE. BE điền status và `code` thực tế, đặc biệt ở các hàng chưa có bằng chứng cùng phiên.

| Tình huống | HTTP cần chốt | `code` cần chốt | FE dự kiến hiển thị |
|---|---|---|---|
| Access token hết hạn tự nhiên | `401` theo nhánh FE hiện dùng | `TOKEN_EXPIRED` | Làm mới phiên theo contract, yêu cầu đăng nhập nếu phiên hết hiệu lực. |
| Chưa đăng nhập, phiên bị thu hồi hoặc khóa | Chốt từng tình huống | BE điền mã từng tình huống và mã nào kết thúc phiên | Hướng dẫn đăng nhập lại hoặc thông báo đúng lý do phiên bị chặn. |
| Có phiên hợp lệ nhưng thiếu quyền operation trên tài nguyên | `403` là mốc đối chiếu | `PERMISSION_DENIED` là mốc FE đang xử lý. Xác nhận ngoại lệ. | Báo thiếu quyền cho thao tác hiện tại, giữ phiên đăng nhập. |
| Đúng permission nhưng bản ghi thuộc Plant khác | BE chốt `403` hoặc `404` theo chính sách không lộ tài nguyên | BE điền mã chính thức cho detail/list/linked source | Báo kết quả phù hợp với quy tắc không tiết lộ dữ liệu ngoài scope. |
| `X-Plant-Id` thiếu khi bắt buộc, hoặc không khớp tài nguyên trong path/query/body | BE chốt riêng cho từng tình huống | BE điền mã tương ứng, gồm endpoint nào cho phép thiếu header | Hướng dẫn chọn đúng Plant hoặc báo ngữ cảnh không khớp. |
| Có quyền nhưng sai trạng thái nghiệp vụ, ví dụ Release khi chưa giữ đủ | BE chốt status của từng operation | BE điền mã readiness/state cụ thể | Hiện điều kiện nghiệp vụ đang chặn ngay ở chứng từ. |
| Actor thiếu quyền xem giá/giá thành nhưng được phép đọc bản ghi | BE xác nhận `200` với redaction hoặc status từ chối theo endpoint | Chốt `SUCCESS` nếu trả projection được che, hoặc mã lỗi thật | Chỉ hiện các trường mà actor có quyền xem, giữ phân biệt giá trị thiếu và số 0. |

Envelope minh họa cấu trúc chung, **không phải response thật**. BE xác nhận khi nào `result`/`errors` được lược bỏ và header nào mang trace.

```json
{
  "code": "SUCCESS",
  "message": "OK",
  "result": {},
  "errors": []
}
```

## §5 — Cần BE xác nhận

Các mục dưới đây **không cần code, chỉ cần trả lời**. Mỗi mục trả lời Có/Không. Nếu trả lời Không, điền hành vi hiện hành hoặc policy thay thế vào dòng ma trận tương ứng.

| # | Câu hỏi đóng | FE nghiêng về | Mức chặn |
|---|---|---|---|
| Q01 | `scopes[].permissions` trong `/api/auth/v1/me` có phải là nguồn quyền theo tài nguyên cho FE không? | Có, dùng cùng bộ quyền hiệu lực với API enforcement. | Chặn |
| Q02 | Quyền chỉ cấp cho Plant có bị loại khi kiểm tài nguyên Company trong API BOM không? | Có theo policy FE hiện tại. Cần BE xác nhận riêng list/detail/tree. | Chặn |
| Q03 | `planner` có được phép đọc BOM Company VietWood trên deploy dùng để quay video không? | Có theo kịch bản demo gốc, bằng grant đọc Company được xác nhận cho đúng actor. | Chặn clip 1 |
| Q04 | Quyền đọc BOM hiệu lực tại Plant có đủ để qua kiểm tra BOM của Production Estimation đặt đích Plant đó không? | Có cho bước kiểm BOM, quyền danh mục phụ thuộc ghi riêng. | Chặn clip 2 |
| Q05 | `defaultPlantId` có chỉ là giá trị chọn Plant mặc định không? | Có, quyền truy cập lấy từ assignment hiệu lực. | Chặn |
| Q06 | Assignment hết hạn hoặc bị thu hồi có bị loại khỏi lần đọc `/api/auth/v1/me` tiếp theo không? | Có, để FE tải lại điều hướng từ quyền mới. | Chặn |
| Q07 | Lệnh API tiếp theo sau khi quyền bị thu hồi có kiểm tra lại quyền hiệu lực không? | Có, để việc thu hồi có tác dụng ở BE. Nếu có độ trễ, ghi rõ giới hạn và tín hiệu cho FE. | Chặn |
| Q08 | API đọc tài nguyên Plant có kiểm quyền theo Plant của bản ghi đích không? | Có, đối chiếu cả list và detail để giữ cách ly hai Plant. | Chặn |
| Q09 | Khi một operation có `X-Plant-Id` và Plant từ tài nguyên đích, Backend có từ chối khi hai giá trị không khớp không? | Có, chốt mã trả về theo đường dẫn. | Chặn |
| Q10 | API tham chiếu dùng trong form có thể có policy đọc riêng so với master list không? | Có, công bố theo operation để FE hiện picker và master đúng quyền. | Chặn |
| Q11 | `supervisor` trong seed video gốc có quyền giữ vật tư trên WO ở Bình Dương không? | Có theo phân vai V04. Cần xác định grant hiệu lực của deploy trước khi quay. | Chặn clip 4 |
| Q12 | `supervisor` trong seed video gốc có quyền duyệt Production Receipt ở Bình Dương không? | Có theo phân vai V06, với điều kiện phiếu đúng trạng thái. | Chặn clip 6 |
| Q13 | Gửi yêu cầu cấp vượt và duyệt yêu cầu có được kiểm bằng hai capability riêng không? | Có, giữ ranh giới giữa `storekeeper` và `director`. | Chặn clip 5 |
| Q14 | Thiếu quyền xem trường nhạy cảm có thể trả projection đã che cho actor vẫn có quyền đọc chứng từ không? | Có ở endpoint hỗ trợ projection, ghi rõ field và điều kiện trong ma trận. | Chặn các màn hình có giá hoặc chi phí |
| Q15 | BE có thể xác nhận ma trận operation gắn với revision đang triển khai làm nguồn chuẩn cho FE đối chiếu không? | Có, dùng một revision chung để xác định khi nào contract và deploy khác nhau. | Chặn nghiệm thu |
| Q16 | Audit có phân biệt mã hành động gửi yêu cầu cấp vượt, duyệt và ghi QC thành phẩm không? | Có, để đối chiếu người làm với đúng quyết định khi dựng clip. | Không chặn FE code, chặn xác nhận nội dung clip 8 nếu thiếu log |

## §6 — FE đã tự xử lý

- Sidebar và route guard lọc quyền theo tài nguyên, dựa vào quyền theo scope từ hồ sơ đăng nhập. BOM list/detail dùng Company context. Các action của WO lấy Plant của chứng từ. Khả năng mở trang và điều kiện hiện hoặc khóa hành động được kiểm riêng.
- FE giới hạn gắn `X-Plant-Id` cho các request được cấu hình Plant scope, xử lý `403` theo mã API và giữ trace nếu có. FE đã có kiểm thử cho sidebar/route khi thiếu grant Company và cho phạm vi Plant/Company/Global.
- Thay đổi code, quyền, dữ liệu nghiệp vụ hoặc lớp phòng vệ mới trong lượt soạn tài liệu **không có**. Sau khi nhận ma trận, FE sẽ đối chiếu từng operation với route, menu, nút và truy vấn phụ thuộc để xác định phần nào cần sửa trên FE hoặc cần mở ca BE riêng.

## §7 — Tham chiếu

- `BE_OPENAPI_2026-10-28.json` — Bản OpenAPI BE đã bàn giao trước đây dùng để đối chiếu tên operation. Dùng bản tương ứng với revision deploy khi nghiệm thu.
- `FE_QUESTION_BUYER_SUPPLIER_SCOPE_2026-12-06.md` — Ca trước đây về scope của quyền đọc danh mục Supplier trong luồng mua. Kết luận của ca đó cần gắn với revision tương ứng.
- `FE_QUESTION_SALES_CUSTOMER_SCOPE_2026-11-30.md` — Ca trước đây về scope Customer trong luồng Sales. Dùng để đối chiếu ranh giới picker và danh mục.
- Kịch bản gốc **Kịch bản video ngắn OmniPlant · 2 phút** — Phân vai liên quan đã được chép vào bảng V01–V08. Các phép kiểm trong tài liệu này có thể thực hiện từ thông tin tại §2 và §3.

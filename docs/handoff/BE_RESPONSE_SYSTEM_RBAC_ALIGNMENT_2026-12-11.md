# Phản hồi BE: phân quyền toàn hệ thống (ma trận 344 API, ca Planner/BOM, 16 câu hỏi, 8 clip)

**Trả lời cho:** `FE_QUESTION_SYSTEM_RBAC_ALIGNMENT_2026-12-11.md` · **Ngày:** 11/12/2026 · **Bản:** v3 (thay v1, v2)
**Mức:** P1 · **Breaking:** Wire KHÔNG có; quyền đọc **nới thêm**, một quyền ghi **siết lại** (§2.4) · **Đổi code:** CÓ ở BE, **chưa deploy** · **Thứ tự deploy:** BE trước, FE sau

> **Khác v2:** BE đã siết đường cũ `component-issues`: `worker` không còn xuất được vật tư (§2.4). Đổi ở §2.4, §7, §8 và một dòng ở 9.7.
>
> **Khác v1:** BE đã làm hướng B (§2.3), nên tài khoản ở nhà máy đọc được BOM và Routing. Ma trận đủ 344 API ở §9. Bốn câu đổi trả lời: Q02, Q03, Q14, Q15.

---

## §0 — Kết luận

**BE đã sửa: `planner` đọc được BOM và Routing.** Quyền đọc gán ở Plant nay mở được dữ liệu của Company chứa Plant đó, giống khách hàng và nhà cung cấp. Tạo, sửa, kích hoạt BOM/Routing vẫn cần quyền ở Company. Code **chưa deploy**: trên demo hiện tại `planner` vẫn nhận `403`.

**FE cần nới điều kiện menu.** Menu đang đòi quyền ở Company nên sau khi BE deploy, mục Bill of Materials vẫn ẩn nếu FE không đổi (§2.3).

| Đầu ra FE xin | Trạng thái | Ở đâu |
|---|---|---|
| O1 · Bản deploy đang chạy | 🟡 Chưa xác nhận được trên deploy; đã có bản dùng để đo | §7 |
| O2 · Ma trận toàn bộ operation | ✅ 344/344 | §9 |
| O3 · Quyền, phạm vi, header, điều kiện | ✅ Có | §9 |
| O4 · Bảng hiệu lực theo tài khoản | ✅ Có, theo bản dữ liệu gốc | §6 |
| O5 · V01–V08 | ✅ Cả 8 ca ALLOW đúng vai (V01 cần bản BE mới) | §3 |
| O6 · Nguồn chuẩn khi đổi quyền | ✅ File này, theo revision ở §7 | §8 |

---

## §1 — Trả lời 16 câu hỏi

| # | Trả lời | Hành vi hiện hành |
|---|---|---|
| Q01 | **Có** | `scopes[].permissions` lấy cùng dữ liệu và cùng điều kiện hiệu lực với API. Ba lưu ý: (1) quyền ở Company **áp dụng xuống mọi Plant** của nó, nhưng `scopes[]` không tự liệt kê các Plant đó; (2) quyền gán theo **kho** không xuất hiện trong `scopes[]`, chỉ có trong `permissions[]`; (3) đừng suy quyền từ `roles[]` (§5.2) |
| Q02 | **Không** *(đổi)* | Sau khi BE deploy: đọc BOM nhận quyền ở Company **hoặc một Plant bất kỳ của Company đó**, giống nhau ở list, detail, tree, version. Trên bản đang deploy: quyền chỉ ở Plant vẫn bị loại |
| Q03 | **Có** *(đổi)* | Sau khi BE deploy, không cần đổi dữ liệu. Trước đó vẫn `403` |
| Q04 | **Không** | Production Estimation **không kiểm tra quyền BOM**. Nó chỉ cần `PERM_PLANNING_READ` trên đúng đích (Company, Plant hoặc kho) trong body. FE đang dùng `PERM_BOM_READ` cho màn này thì cần đổi |
| Q05 | **Có** | Chỉ là giá trị chọn sẵn. Là Plant đầu tiên theo mã Company rồi mã Plant; `null` nếu tài khoản không có grant Plant nào (vd `admin`) |
| Q06 | **Có** | Đã thử cả hai: thu hồi và hết hạn đều mất khỏi lần đọc `/me` tiếp theo |
| Q07 | **Có** | **Không có độ trễ.** Cùng access token, API gọi ngay sau khi thu hồi đã trả `403`. Cấp thêm quyền cũng có tác dụng ngay. Không có tín hiệu đẩy về FE: FE tải lại `/me` khi gặp `403 PERMISSION_DENIED` |
| Q08 | **Có** | List kiểm theo `plantId` gửi lên, detail kiểm theo Plant của bản ghi |
| Q09 | **Không đồng loạt** | Chỉ API **nêu rõ `plantId`** (query, path hoặc body) mới có thể so với header, lệch thì `409 STATE_CONFLICT`. API đi theo ID bản ghi thì **bỏ qua header**. Xem cột Header ở §9 |
| Q10 | **Có** | Ví dụ: đọc BOM, Routing, khách hàng, nhà cung cấp, vật tư được ở Company **hoặc** Plant; ghi BOM, Routing, khách hàng, nhà cung cấp chỉ ở Company |
| Q11 | **Có** | `supervisor` giữ được vật tư (`PERM_MATERIAL_RESERVATION_MANAGE`) |
| Q12 | **Có** | `supervisor` duyệt được phiếu nhập (`PERM_PRODUCTION_RECEIPT_APPROVE`), khi phiếu đang chờ duyệt |
| Q13 | **Có** | Xin: `PERM_MATERIAL_ISSUE_MANAGE`. Duyệt: `PERM_MATERIAL_ISSUE_APPROVE`. Tự duyệt phiếu của chính mình còn cần `PERM_MATERIAL_ISSUE_OVERRIDE`. Lưu ý `supervisor` cũng có quyền duyệt, không riêng `director` |
| Q14 | **Có, ở vài endpoint** *(đổi)* | Đủ danh sách ở §5.3. Ngoại lệ: giá thành của phiếu giao trả `403` chứ không che |
| Q15 | **Một nửa** *(đổi)* | Ma trận đã đủ và gắn với revision ở §7. Revision của deploy vẫn chưa xác nhận |
| Q16 | **Có một phần** | Duyệt và QC có mã riêng. **Xin cấp vượt dùng chung mã `MATERIAL_ISSUE_POSTED` với cấp thường.** Phân biệt bằng mã phiếu: xem V08 ở §3 |

---

## §2 — Ca A: Planner không thấy Bill of Materials

### 2.1 Nguyên nhân

Trong bộ dữ liệu gốc, `planner` có **đúng một** assignment: vai trò Production Planner tại Plant Bình Dương. Vai trò này **có** `PERM_BOM_READ` nhưng chỉ ở phạm vi Plant, trong khi BE bản cũ đòi quyền đó ở Company. Vì vậy FE ẩn mục này là đúng với bản cũ.

Assignment `CAPACITY_PREVIEW_CATALOG_READ` qua `SCOPE-COMPANY-VIETWOOD` mà FE ghi nhận ngày 07/12 **không có** trong bản sao lưu dùng để nạp lại demo. Với bản BE mới thì không cần tới nó.

### 2.2 Các API tham chiếu khác

Đo bằng `GET` trên Plant Bình Dương, **bản BE mới**. ✓ = `200`, ✗ = `403 PERMISSION_DENIED`.

| API | planner | supervisor | storekeeper | director | inspector | worker | buyer | sales |
|---|---|---|---|---|---|---|---|---|
| **BOM**: list, detail, tree, version, BOM hiệu lực của vật tư | **✓** | **✓** | ✗ | **✓** | ✗ | **✓** | ✗ | ✗ |
| **Routing**: list, detail, version | **✓** | **✓** | ✗ | **✓** | ✗ | **✓** | ✗ | ✗ |
| **Capacity Preview** (`POST`) | **✓** | **✓** | ✗ | **✓** | ✗ | ✗ | ✗ | ✗ |
| UOM: list | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| Company: list, detail, list Plant | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| Giá thành chuẩn của vật tư: list | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |
| Vật tư: list | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Plant: detail, list kho | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Nhà cung cấp: list | ✗ | ✗ | ✗ | ✓ | ✗ | ✗ | ✓ | ✗ |
| Khách hàng: list | ✗ | ✗ | ✗ | ✓ | ✗ | ✗ | ✗ | ✓ |
| Work Center, ca, lịch, Capacity Board | ✓ | ✓ | ✗ | ✓ | ✗ | ✗ | ✗ | ✗ |
| Lệnh sản xuất: list | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✗ | ✗ |
| Lượt MRP: list | ✓ | ✗ | ✗ | ✓ | ✗ | ✗ | ✓ | ✗ |
| Đơn bán: list, detail | ✓ | ✗ | ✓ | ✓ | ✗ | ✗ | ✗ | ✓ |
| Đơn bán: ứng viên giao hàng | ✗ | ✗ | ✓ | ✓ | ✗ | ✗ | ✗ | ✓ |
| WIP của lệnh | ✗ | ✓ | ✗ | ✓ | ✗ | ✗ | ✗ | ✗ |
| Phiếu cấp vật tư của lệnh | ✗ | ✓ | ✓ | ✓ | ✗ | ✗ | ✗ | ✗ |
| Audit, assignment, danh sách tài khoản | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ |

Hai điểm FE dễ vướng:

- **`worker` không đọc được WIP** nên không có danh sách vật tư đã cấp để ghi tiêu hao khi báo sản lượng.
- **UOM chỉ đọc được ở Global.** Màn nào gọi danh mục UOM bằng tài khoản Plant sẽ nhận `403`.

### 2.3 Đã làm hướng B — việc của hai bên

| | Trước | Sau |
|---|---|---|
| **Đọc** BOM: list, detail, tree, version, BOM hiệu lực của vật tư | Company hoặc Global | Company, **hoặc một Plant bất kỳ của Company đó**, hoặc Global |
| **Đọc** Routing: list, detail, version | Company hoặc Global | Như trên |
| Phần BOM/Routing của Capacity Preview | Company hoặc Global | Như trên. Bốn quyền năng lực vẫn theo Plant trong path |
| **Ghi** BOM và Routing: tạo, lưu nháp, sao chép, sửa dòng, kích hoạt, ngừng | Company hoặc Global | **Không đổi** |

Đổi quyền đọc không kéo theo dữ liệu mới: response giữ nguyên, không có mã lỗi mới. Vì BOM và Routing là dữ liệu chung của Company, người ở Plant Bình Dương cũng thấy công đoạn dùng Work Center của Plant Đồng Nai.

**FE cần làm:**

- Mục menu, route và nút **xem** BOM/Routing: hiện khi `PERM_BOM_READ` / `PERM_ROUTING_READ` có ở Global, ở Company đang chọn, **hoặc ở bất kỳ Plant nào có `companyId` trùng Company đang chọn**. Giống cách FE đang làm với khách hàng và nhà cung cấp.
- Nút **ghi**: giữ điều kiện Company hoặc Global. `planner` có `PERM_BOM_MANAGE` nhưng chỉ ở Plant nên **không** được hiện nút tạo hay sửa.

**Nếu cần quay trước khi deploy:** dùng `admin`, hoặc gán cho `planner` một vai trò chỉ có `PERM_BOM_READ` và `PERM_ROUTING_READ` ở Company VietWood.

### 2.4 Siết quyền xuất vật tư ở đường cũ

| `POST /api/v1/work-orders/{id}/component-issues` | Trước | Sau |
|---|---|---|
| Quyền cần | `PERM_WORK_ORDER_EXECUTE` | **`PERM_MATERIAL_ISSUE_MANAGE`**, giống đường chính `…/material-issues` |
| `worker` | `200`, xuất kho được | **`403 PERMISSION_DENIED`** |
| `storekeeper` | `403` | `200` |
| `supervisor` | `200` | `200` |

Đây là lỗ hổng: trước đó `worker` bị chặn ở đường chính nhưng vẫn trừ kho được qua đường cũ. Request, response và mã lỗi không đổi.

**FE cần làm:** nếu có màn nào gọi `component-issues`, ẩn/hiện nút theo `PERM_MATERIAL_ISSUE_MANAGE`. Không gọi API này thì không phải làm gì.

---

## §3 — Tám clip video

| Ca | Kết quả | Chi tiết |
|---|---|---|
| **V01 · BOM** | ✅ ALLOW `planner` **trên bản BE mới** | List, detail, tree đều `200`; tạo, sao chép, ngừng BOM → `403`. Bản đang deploy: `403` cả ba API đọc |
| **V02 · Ước lượng** | ✅ ALLOW `planner` | Đích là Plant hoặc kho đều `200`; đích Plant Đồng Nai → `403`. Mục tiêu 60 ghế: tối đa làm được **45**, thiếu **15** thùng carton |
| **V03 · MRP** | ✅ ALLOW `planner` | Chạy MRP và đọc nhu cầu, đơn bán đều được. Dòng `SO-0001`: cần 20, đề xuất làm 10. Chuyển MAKE → `201`; chuyển BUY → `403` (đúng thiết kế, BUY của `buyer`) |
| **V04 · Giữ vật tư** | ✅ ALLOW `supervisor` | Plan `200` → Release sớm `409 STATE_CONFLICT` → Reserve `201` → Release `200`. **Release sớm làm lệnh chuyển sang `BLOCKED`**; sau khi giữ đủ thì Release bình thường |
| **V05 · Cấp vượt** | ✅ ALLOW `storekeeper` xin, `director` duyệt | Gửi không đánh dấu bổ sung → `409 OVER_BOM_APPROVAL_REQUIRED`. Có `supplemental: true` → `201`, trạng thái `PENDING_APPROVAL`. `storekeeper` tự duyệt → `403`. `director` duyệt → `200` |
| **V06 · QC** | ✅ ALLOW đúng phân vai | `storekeeper` lập và gửi, `supervisor` duyệt, `inspector` QC. Nguồn giao **trước QC: 0 lô**; **sau QC: 1 lô `TABLE-L001-A1`, kho `WH-FG`, 2 cái**. `storekeeper` đọc được nguồn giao |
| **V07 · Hai Plant** | ✅ Cách ly đúng | `sales` thấy `SO-0001`, `SO-0002`, `SO-XPLANT-BD`. `sales.dongnai` chỉ thấy `SO-XPLANT-DN`; mở thẳng ID `SO-0001`, ứng viên giao hàng của nó, hay list đơn và phiếu giao Bình Dương đều `403` |
| **V08 · Audit** | ✅ ALLOW `admin` | `planner` và `director` đều `403`: audit cần `PERM_AUDIT_READ` ở **Global** |
| **Dashboard** | ✅ ALLOW | Cần `PERM_INVENTORY_READ` trên phạm vi xem. Đã thử `planner`, `storekeeper`, `sales` ở Plant của mình: `200`; `sales.dongnai` xem Bình Dương: `403`. Liên kết mở sâu theo quyền của API đích |

**Ba dòng audit cho clip 8:**

| Người | `action` | `entityName` |
|---|---|---|
| `storekeeper` | `MATERIAL_ISSUE_POSTED` | `MI-205BF82A` |
| `director` | `MATERIAL_ISSUE_APPROVED` | `MI-205BF82A` (**cùng mã phiếu** với dòng trên) |
| `inspector` | `PRODUCTION_QC_DECIDED` | `PR-C4B9567F` |

Mã phiếu khi quay sẽ khác. Hai điều cần biết:

- **Đừng lọc audit theo Plant hay Company.** Ba loại dòng này không ghi `plantId`/`companyId` (`null`), nên lọc theo Plant ra 0 kết quả. Lọc theo `entityType=MaterialIssue` hoặc `action`.
- Lượt bị từ chối vì thiếu dấu bổ sung cũng ghi audit, với `outcome = FAILURE`. Chọn dòng `SUCCESS`.

---

## §4 — API của 8 clip

Bản v1 có ma trận riêng cho 8 clip. Bảng đó nay **nằm trong §9**; tra theo clip:

| Clip | Nhóm ở §9 |
|---|---|
| 1 · BOM | 9.3 |
| 2 · Ước lượng | 9.3 |
| 3 · MRP | 9.5 |
| 4 · Giữ vật tư, 5 · Cấp vượt | 9.7 |
| 6 · QC | 9.7, nguồn giao ở 9.8 |
| 7 · Hai Plant | 9.5 và 9.8 |
| 8 · Audit | 9.10 |
| Dashboard | 9.4 |

---

## §5 — Hợp đồng lỗi

### 5.1 Mã lỗi

| Tình huống | HTTP | `code` | Đã gọi thử? |
|---|---|---|---|
| Không gửi token | `401` | `AUTHENTICATION_REQUIRED` | Có |
| Token sai định dạng | `401` | `TOKEN_MALFORMED` | Có |
| Access token hết hạn | `401` | `TOKEN_EXPIRED` | Theo code |
| Token cũ sau khi **cùng tài khoản đăng nhập nơi khác** | `401` | `TOKEN_REVOKED` | Có |
| **Tài khoản bị ngừng** (kể cả token còn hạn) | **`403`** | **`ACCOUNT_INACTIVE`** | Có |
| Khóa tạm do đăng nhập sai nhiều lần | `423` | `ACCOUNT_LOCKED` | Theo code |
| Refresh hết hạn / bị dùng lại / quá 30 ngày | `401` | `REFRESH_TOKEN_EXPIRED` / `TOKEN_REUSE_DETECTED` / `SESSION_ABSOLUTE_TIMEOUT` | Theo code |
| Thiếu quyền | `403` | `PERMISSION_DENIED` | Có |
| Bản ghi thuộc Plant khác (đơn bán) | `403` | `PERMISSION_DENIED` | Có |
| ID đơn bán không tồn tại | `403` | `PERMISSION_DENIED` | Có |
| `X-Plant-Id` lệch với `plantId` | `409` | `STATE_CONFLICT` | Có |
| `X-Plant-Id` không phải UUID, ở API có so khớp | `400` | `FIELD_FORMAT_INVALID` | Có |
| Thiếu `X-Plant-Id` | Cho qua | — | Có |
| Release khi chưa giữ đủ | `409` | `STATE_CONFLICT` | Có |
| Cấp vượt không đánh dấu bổ sung | `409` | `OVER_BOM_APPROVAL_REQUIRED` | Có |
| Thiếu quyền xem giá / giá thành | `200` | `SUCCESS` | Có |

**Hai điểm FE cần chú ý:**

- **`403` không phải lúc nào cũng giữ phiên.** `ACCOUNT_INACTIVE` là `403` nhưng phải **kết thúc phiên**. FE rẽ nhánh theo `code`, không theo status.
- **Với đơn bán, "thuộc Plant khác" và "không tồn tại" trả giống hệt nhau**, có chủ đích để không lộ dữ liệu. Không phải API nào cũng vậy: dashboard trả `404` với phạm vi không tồn tại.

**Envelope:** `errors` **vắng mặt** khi không có lỗi theo field, `result` **vắng mặt** khi lỗi. Trace ở header response `X-Trace-Id`.

### 5.2 Mẫu thật

`GET /api/v1/companies/13b52063-650e-409f-b653-6e45afaa3785/boms` bằng `planner`, bản BE mới → `200`, `X-Trace-Id: cd63790f56fe4943`, rút gọn một dòng:

```json
{"code":"SUCCESS","result":{"content":[{"bomId":"93e02c07-2288-48dd-93fb-239af2cc5ed2","parentItemCode":"FG-DINING-CHAIR","revision":"A","status":"ACTIVE"}]}}
```

Cùng API bằng `sales` (không có `PERM_BOM_READ`) → `403`, `X-Trace-Id: d68b70af13dd434d`

```json
{"code":"PERMISSION_DENIED","message":"Insufficient permissions"}
```

`GET /api/auth/v1/me` bằng `planner` → `200`, `X-Trace-Id: 6773e8ea90444d96`. Các mảng quyền rút gọn bằng `…` (mỗi mảng 22 mã):

```json
{
  "code": "SUCCESS",
  "result": {
    "userId": "3b1cd50c-3fca-48e0-9c28-80663c0e0917",
    "username": "planner",
    "email": "planner@vietwood.example",
    "status": "ACTIVE",
    "roles": ["OPERATOR", "PRODUCTION_PLANNER"],
    "permissions": ["PERM_BOM_MANAGE", "PERM_BOM_READ", "…"],
    "scopes": [{
      "scopeType": "PLANT",
      "companyId": "13b52063-650e-409f-b653-6e45afaa3785",
      "companyCode": "VIETWOOD",
      "plantId": "938ac61f-afd8-4d4e-bb8d-0e08090fb6cf",
      "plantCode": "PLANT-BINHDUONG",
      "permissions": ["PERM_BOM_MANAGE", "PERM_BOM_READ", "…"]
    }],
    "defaultPlantId": "938ac61f-afd8-4d4e-bb8d-0e08090fb6cf"
  },
  "message": "OK"
}
```

**`OPERATOR` trong `roles[]` không mang quyền nào.** Đây là vai trò nền gắn với tài khoản, chưa được gán phạm vi. Khi hết mọi assignment, `/me` vẫn trả `200` với `roles: ["OPERATOR"]` nhưng `permissions` và `scopes` rỗng.

### 5.3 Quyền xem tiền

Cần **một trong** các quyền ở cột giữa, trên Plant của chứng từ.

| API | Quyền xem tiền | Khi thiếu |
|---|---|---|
| Đơn bán: chi tiết, tiến độ thực hiện (`fulfillment-summary`) | `PERM_SALES_PRICE_MANAGE`, `PERM_SALES_INVOICE_READ`, `_MANAGE`, `_POST` | `200`, field `commercial` **vắng mặt** (cả ở đơn và ở dòng) |
| Checklist giá thành của lệnh | `PERM_WORK_ORDER_VARIANCE_READ`, `PERM_PRODUCTION_COST_CALCULATE` | `200`, `moneyVisible = false`, `cost = null` |
| Danh sách giá thành của Plant, `mode=close` | Như trên | `200`, dòng vẫn hiện, tiền bị che |
| Giá thành của phiếu giao | Như trên, **cộng** quyền xem phiếu giao | **`403`**, không che |
| Đơn giá trên PO | Không có lớp che | Ai đọc được PO đều thấy giá (đã thử `storekeeper`) |

---

## §6 — Tài khoản demo và quyền hiệu lực

**Company** `VIETWOOD` = `13b52063-650e-409f-b653-6e45afaa3785`
**Plant** `PLANT-BINHDUONG` = `938ac61f-afd8-4d4e-bb8d-0e08090fb6cf` · `PLANT-DONGNAI` = `624b5735-cf2d-41e6-9857-bcad9e0ce599`

Mỗi tài khoản có đúng một assignment, đều `ACTIVE`:

| Tài khoản | Vai trò | Phạm vi | Hết hạn | Số quyền | Assignment ID |
|---|---|---|---|---:|---|
| `admin` | `ADMIN` | Global | Không | 80 | `24061214-9994-4d6f-8efe-299d150527e8` |
| `planner` | `PRODUCTION_PLANNER` | Plant Bình Dương | 27/11/2027 | 22 | `2304565c-743b-400d-b7d8-2067354a07df` |
| `supervisor` | `PRODUCTION_SUPERVISOR` | Plant Bình Dương | 27/11/2027 | 29 | `02ec0a93-84b2-45e8-ae61-1d2e08fd8b61` |
| `storekeeper` | `STOREKEEPER` | Plant Bình Dương | 27/11/2027 | 21 | `139c4056-8b58-4674-b750-f920a77a91d3` |
| `director` | `PLANT_DIRECTOR` | Plant Bình Dương | 27/11/2027 | 34 | `fd8284db-acc1-49c0-a7b6-fcffa2730fa5` |
| `inspector` | `QC_INSPECTOR` | Plant Bình Dương | 27/11/2027 | 12 | `66a87da9-0c22-4288-8b4e-d9ee89056af5` |
| `worker` | `PRODUCTION_WORKER` | Plant Bình Dương | 27/11/2027 | 10 | `71f7dad6-f92d-4d65-a1fc-32b663ba576b` |
| `buyer` | `PURCHASING_OFFICER` | Plant Bình Dương | 27/11/2027 | 13 | `2b50b1e9-96d2-450a-9a96-1a66bfac24e0` |
| `sales` | `SALES_OFFICER` | Plant Bình Dương | 27/11/2027 | 16 | `84ab353e-9de9-4729-bfbc-3079c2effddc` |
| `sales.dongnai` | `SALES_OFFICER` | **Plant Đồng Nai** | 30/11/2027 | 16 | `c416be1d-48b0-4ce8-8423-592594a98be3` |

<details>
<summary>Mã quyền theo vai trò (bỏ tiền tố <code>PERM_</code>)</summary>

- **`PRODUCTION_PLANNER`**: `BOM_MANAGE`, `BOM_READ`, `CAPACITY_READ`, `INVENTORY_READ`, `ITEM_READ`, `MRP_READ`, `MRP_RUN`, `ORG_READ`, `PLANNING_DEMAND_MANAGE`, `PLANNING_DEMAND_READ`, `PLANNING_READ`, `PURCHASE_ORDER_READ`, `ROUTING_MANAGE`, `ROUTING_READ`, `SALES_ORDER_READ`, `SHIFT_READ`, `SUPPLY_SUGGESTION_MANAGE`, `UOM_READ`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_MANAGE`, `WORK_ORDER_READ`
- **`PRODUCTION_SUPERVISOR`**: `BOM_READ`, `CAPACITY_READ`, `COSTING_READ`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_APPROVE`, `MATERIAL_ISSUE_MANAGE`, `MATERIAL_RESERVATION_MANAGE`, `MATERIAL_RETURN_MANAGE`, `MATERIAL_RETURN_READ`, `ORG_READ`, `PRODUCTION_COST_CALCULATE`, `PRODUCTION_EXECUTION_MANAGE`, `PRODUCTION_EXECUTION_READ`, `PRODUCTION_RECEIPT_APPROVE`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_READ`, `ROUTING_READ`, `SHIFT_READ`, `UOM_READ`, `WIP_MANAGE`, `WIP_READ`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_CLOSE`, `WORK_ORDER_EXECUTE`, `WORK_ORDER_MANAGE`, `WORK_ORDER_READ`, `WORK_ORDER_VARIANCE_READ`
- **`STOREKEEPER`**: `DELIVERY_MANAGE`, `DELIVERY_POST`, `DELIVERY_READ`, `GOODS_RECEIPT_MANAGE`, `GOODS_RECEIPT_POST`, `GOODS_RECEIPT_READ`, `INVENTORY_MANAGE`, `INVENTORY_MOVE`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_MANAGE`, `MATERIAL_RESERVATION_MANAGE`, `MATERIAL_RETURN_MANAGE`, `MATERIAL_RETURN_READ`, `ORG_READ`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_READ`, `SALES_ORDER_READ`, `UOM_READ`, `WORK_ORDER_READ`
- **`PLANT_DIRECTOR`**: `BOM_READ`, `CAPACITY_READ`, `COSTING_READ`, `CUSTOMER_PAYMENT_READ`, `CUSTOMER_READ`, `DELIVERY_READ`, `GOODS_RECEIPT_READ`, `INVENTORY_READ`, `ITEM_READ`, `MATERIAL_ISSUE_APPROVE`, `MATERIAL_RETURN_READ`, `MRP_READ`, `ORG_READ`, `PLANNING_DEMAND_READ`, `PLANNING_READ`, `PRODUCTION_EXECUTION_READ`, `PRODUCTION_QC_READ`, `PRODUCTION_RECEIPT_APPROVE`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_READ`, `PURCHASE_QC_READ`, `PURCHASE_REQUISITION_READ`, `ROUTING_READ`, `SALES_INVOICE_READ`, `SALES_ORDER_READ`, `SHIFT_READ`, `SUPPLIER_READ`, `UOM_READ`, `WIP_READ`, `WORK_CALENDAR_READ`, `WORK_CENTER_READ`, `WORK_ORDER_CLOSE`, `WORK_ORDER_READ`, `WORK_ORDER_VARIANCE_READ`
- **`QC_INSPECTOR`**: `GOODS_RECEIPT_READ`, `INVENTORY_READ`, `ITEM_READ`, `ORG_READ`, `PRODUCTION_QC_READ`, `PRODUCTION_RECEIPT_READ`, `PURCHASE_ORDER_READ`, `PURCHASE_QC_MANAGE`, `PURCHASE_QC_READ`, `QUALITY_DISPOSITION`, `UOM_READ`, `WORK_ORDER_READ`
- **`PRODUCTION_WORKER`**: `BOM_READ`, `INVENTORY_READ`, `ITEM_READ`, `ORG_READ`, `PRODUCTION_EXECUTION_MANAGE`, `PRODUCTION_EXECUTION_READ`, `ROUTING_READ`, `UOM_READ`, `WORK_ORDER_EXECUTE`, `WORK_ORDER_READ`
- **`PURCHASING_OFFICER`**: `GOODS_RECEIPT_READ`, `INVENTORY_READ`, `ITEM_READ`, `MRP_READ`, `ORG_READ`, `PURCHASE_ORDER_MANAGE`, `PURCHASE_ORDER_READ`, `PURCHASE_REQUISITION_MANAGE`, `PURCHASE_REQUISITION_READ`, `SUPPLIER_MANAGE`, `SUPPLIER_READ`, `SUPPLY_SUGGESTION_MANAGE`, `UOM_READ`
- **`SALES_OFFICER`**: `CUSTOMER_MANAGE`, `CUSTOMER_PAYMENT_MANAGE`, `CUSTOMER_PAYMENT_POST`, `CUSTOMER_PAYMENT_READ`, `CUSTOMER_READ`, `DELIVERY_READ`, `INVENTORY_READ`, `ITEM_READ`, `ORG_READ`, `SALES_INVOICE_MANAGE`, `SALES_INVOICE_POST`, `SALES_INVOICE_READ`, `SALES_ORDER_MANAGE`, `SALES_ORDER_READ`, `SALES_PRICE_MANAGE`, `UOM_READ`

`ADMIN` đang có 80 quyền ở Global.

</details>

ID chứng từ gốc: `SO-0001` = `587f8d70-9de0-4f91-be2e-addf9ee071b2` · `SO-XPLANT-DN` = `42427b02-34be-47f5-97b7-c21c4b348162` · `WO-0002` = `627f5841-8138-4f76-9f66-8569e4bcfe13` · BOM ghế bản A = `93e02c07-2288-48dd-93fb-239af2cc5ed2`.

---

## §7 — Môi trường và bằng chứng

| | Bản dùng để đo | Deploy demo |
|---|---|---|
| Revision BE | `main` (`b8198d5`) cộng thay đổi `FX-1211` chưa commit | **Chưa xác nhận** |
| Migration | `V101` (không có migration mới) | **Chưa xác nhận** |
| Dữ liệu | `vietwood-crossplant-before-video-2026-12-07.dump` | **Chưa xác nhận** |
| Thời điểm | 11/12/2026, từ 09:12 ICT | — |

**Phiên bản ma trận: `FX-1211` bản v3 (11/12/2026).** Dùng mã này khi đối chiếu.

BE gọi API thật trên một bản sao riêng ở máy BE, đã xóa sau khi đo. **Mọi trace dưới đây thuộc bản sao đó, không tra được trên log của deploy.**

| Ca | Trace |
|---|---|
| V01 · list / detail / tree bằng `planner` → `200` | `cd63790f56fe4943` / `7e721854fbfb485e` / `9b643a50a03848d3` |
| V01 · Routing list / Capacity Preview bằng `planner` → `200` | `b62eb1fe3b8c4c21` / `aafb40a69c9347ab` |
| V01 · sao chép / ngừng BOM bằng `planner` → `403` | `3cdca5dd0bcf46d3` / `eb24b0911bb04d38` |
| V01 · Capacity Preview Plant Đồng Nai bằng `planner` → `403` | `73fe81d444ae46fc` |
| V02 · 20 ghế / 60 ghế → `200` | `4b0f74dad2d540ab` / `3aae60fc3cd44c23` |
| V03 · chạy MRP / MAKE / BUY bị chặn | `d5af917648de4cbb` / `2866b3d5642c431d` / `dfeb629f66f54207` |
| V04 · Release sớm / Reserve / Release | `476d1111154f4ca8` / `0a013226bae141cc` / `9ecdc721350d4dfc` |
| V05 · xin / `storekeeper` tự duyệt bị chặn / `director` duyệt | `f9bf6406ba0a4f87` / `d814efea3ce64c10` / `571c29ee1c8b4887` |
| V06 · nguồn trước QC / QC / nguồn sau QC | `425296cbb8df413b` / `e5792269c39843a1` / `d68e3fba39c947a7` |
| V07 · `sales.dongnai` mở `SO-0001` → `403` | `be671ae423db42bc` |
| V08 · `admin` đọc audit → `200` | `a1532d4be0ed49ff` |
| Header lệch Plant → `409` | `b485e0ddcc5c4d3b` |
| §2.4 · `worker` gọi `component-issues` → `403` | `18e29220e5824535` |
| §2.4 · `storekeeper` / `supervisor` gọi `component-issues` → `200` | `fcffed5790f14a19` / `660d33444d66403f` |
| Q07 · thu hồi rồi gọi lại bằng token cũ → `403` (lượt đo của v1) | `60ecb594b6fc4150` |

**Cách kiểm ma trận §9:**

| Phép thử | Kết quả |
|---|---|
| Gọi 137 API `GET` bằng cả 10 tài khoản (1.370 lượt), so với bảng | Khớp sau khi sửa một dòng sai: giá thành phiếu giao. Hai API xem lượt nhập Excel không so được vì chưa có dữ liệu; một API thiếu tham số lọc nên chỉ kiểm được chiều chặn |
| Gọi các API ghi bằng tài khoản **không** có quyền, body rỗng (1.546 lượt) | **0 lượt ghi trót lọt.** 594 lượt bị chặn `403`, 943 dừng ở kiểm tra dữ liệu `400`, 9 lượt `500` do gửi sai kiểu dữ liệu vào API tải file |

**Chưa nghiệm thu:**

- Không có phép đo nào trên deploy demo, và không thao tác trên giao diện.
- Các mã đánh dấu "Theo code" ở §5.1, và các mã nghiệp vụ ở cột cuối của §9.
- Chiều **được phép** của API ghi, ngoài các ca V01–V08. Quy tắc của chúng lấy từ code.
- 8 API `GET` chưa có dữ liệu để thử: `data-import/batches/{id}`, `import-profiles/{id}`, `import-targets/{type}/fields` và `/template`, `purchase-requisitions/{id}`, `…/allocation-candidates`, `inventory/transfers/{id}`, `material-returns/{id}`.

---

## §8 — Chưa làm và việc tiếp theo

**BE chưa làm (có chủ đích):**

| Mục | Vì sao | Điều kiện |
|---|---|---|
| Deploy bản mới | Chờ duyệt | Người vận hành deploy BE trước, FE sau |
| O1 · Revision của deploy | BE không đo được từ xa | Người vận hành cung cấp commit, migration và bản dữ liệu đang chạy |
| Mở UOM và Company cho tài khoản Plant | Ngoài phạm vi hướng B | FE có màn nào bị vướng thì báo |
| Ba chỗ quyền còn lỏng hơn dự kiến (dưới) | Đổi hành vi hiện hành | Hai bên chốt chính sách |

**Ba chỗ quyền còn lỏng, FE đừng dùng làm căn cứ ẩn/hiện nút:**

- **`worker` lập được phiếu nhập** qua đường cũ `POST /api/v1/work-orders/{id}/output-completions` (theo code), vì chỉ cần `PERM_WORK_ORDER_EXECUTE`. Phiếu vẫn phải chờ duyệt nên chưa vào kho.
- **`buyer` chuyển được MAKE** thành lệnh nháp (đã thử, `201`), vì không cần `PERM_WORK_ORDER_MANAGE`.
- **Chuyển yêu cầu mua thành PO** chỉ cần `PERM_PURCHASE_REQUISITION_MANAGE`, không cần quyền PO (theo code).

**O6 · Cách báo thay đổi quyền:** file này là nguồn chuẩn, gắn với phiên bản ma trận ở §7. Mỗi lần đổi quyền hoặc phạm vi, BE gửi file mới ghi rõ operation, trước/sau và phiên bản.

**Việc FE:**

- [ ] **Bắt buộc:** nới điều kiện xem BOM/Routing, giữ nguyên điều kiện ghi (§2.3). Deploy sau BE.
- [ ] **Bắt buộc:** kiểm tra có màn nào gọi `component-issues` không (§2.4).
- [ ] **Bắt buộc:** coi `403 ACCOUNT_INACTIVE` là kết thúc phiên, kiểm tra FE có đang giữ phiên không.
- [ ] **Nên làm:** Production Estimation đổi điều kiện sang `PERM_PLANNING_READ`.
- [ ] **Nên làm:** rà các màn gọi UOM và Company bằng tài khoản Plant (§2.2).
- [ ] **Nên làm:** clip 8 không lọc audit theo Plant.
- [ ] **Nên làm:** đối chiếu menu, nút và truy vấn với §9.

---

## §9 — Ma trận quyền toàn bộ API (344)

**Cách đọc**

- Đường dẫn bỏ tiền tố `/api`. Mã quyền bỏ tiền tố `PERM_`.
- **Phạm vi:** "Plant của X" nghĩa là BE tự tìm Plant từ bản ghi X. Quyền ở cấp cao hơn luôn đạt: Global ⊃ Company ⊃ Plant ⊃ Kho. "Company" nghĩa là quyền ở Plant **không** đủ. "Company hoặc Plant của nó" nghĩa là chỉ cần một Plant bất kỳ của Company đó.
- **Header:** "So khớp" nghĩa là nếu gửi `X-Plant-Id` thì phải trùng `plantId`, lệch → `409 STATE_CONFLICT`, không gửi thì cho qua. "—" là bỏ qua header.
- **Khi thiếu quyền:** `401` nếu không có token (mọi dòng trừ PUBLIC); còn lại `403 PERMISSION_DENIED`, trừ dòng ghi khác. Tài khoản `admin` (Global) đạt mọi dòng, trừ dòng ghi "chỉ người lập phiếu", "chỉ người xin cấp" hoặc "chỉ người tải lên".
- **Thứ tự kiểm:** body sai → `400` **trước** khi kiểm quyền. Đừng suy ra "có quyền" từ mã `400`.
- **Mã nghiệp vụ dùng chung cho API ghi**, không lặp ở từng dòng: bản ghi đã bị sửa → `CONCURRENT_MODIFICATION`; sai trạng thái → `STATE_CONFLICT`; trùng `Idempotency-Key` khác nội dung → `IDEMPOTENCY_CONFLICT`; danh mục đã ngừng → `RESOURCE_INACTIVE`; dữ liệu khác Company hoặc Plant → `RESOURCE_SCOPE_MISMATCH`. Cột cuối chỉ ghi mã riêng.
- **Danh mục đi kèm:** quyền ghi chứng từ **không** kéo theo quyền đọc danh mục mà form cần (vật tư, khách hàng, nhà cung cấp, kho). Các API danh mục có dòng riêng ở 9.2.

**Nhóm quyền dùng lại** (cần **một trong** các quyền):

| Tên | Gồm |
|---|---|
| **P-CẤP** | `MATERIAL_ISSUE_MANAGE`, `MATERIAL_ISSUE_APPROVE`, `MATERIAL_ISSUE_OVERRIDE` |
| **P-NHẬP** | `PRODUCTION_RECEIPT_READ`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_APPROVE`, `PRODUCTION_QC_READ`, `QUALITY_DISPOSITION` |
| **P-GIAO** | `DELIVERY_READ`, `DELIVERY_MANAGE`, `DELIVERY_POST` |
| **P-HĐ** | `SALES_INVOICE_READ`, `SALES_INVOICE_MANAGE`, `SALES_INVOICE_POST` |
| **P-THU** | `CUSTOMER_PAYMENT_READ`, `CUSTOMER_PAYMENT_MANAGE`, `CUSTOMER_PAYMENT_POST` |
| **P-GIÁ-THÀNH** | `WORK_ORDER_VARIANCE_READ`, `PRODUCTION_COST_CALCULATE` |

Ngoài 344 API này: `/actuator/health` và `/actuator/info` là PUBLIC, phần còn lại của `/actuator` cần role `ADMIN`.

### 9.1 Xác thực, tài khoản, cấu hình quyền (42)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/auth/v1/login` | PUBLIC | — | — |  |
| POST | `/auth/v1/refresh` | PUBLIC | — | — |  |
| POST | `/auth/v1/logout` | Chỉ cần đăng nhập | Chính phiên đang đăng nhập | — | Body cần `tokenId` và `refreshToken` |
| POST | `/auth/v1/logout-all` | Chỉ cần đăng nhập | Chính phiên đang đăng nhập | — |  |
| GET | `/auth/v1/me` | Chỉ cần đăng nhập | Chính phiên đang đăng nhập | — | Mọi quyền áp dụng của mình; đọc cùng nguồn với API |
| POST | `/auth/v1/forgot-password` | PUBLIC | — | — |  |
| POST | `/auth/v1/reset-password` | PUBLIC | — | — |  |
| POST | `/auth/v1/password-challenges` | PUBLIC | — | — |  |
| POST | `/auth/v1/password-challenges/verify` | PUBLIC | — | — |  |
| POST | `/auth/v1/password-challenges/complete` | PUBLIC | — | — |  |
| POST | `/auth/v1/password/change` | Chỉ cần đăng nhập | Chính phiên đang đăng nhập | — |  |
| PATCH | `/admin/users/v1/{userId}/unlock` | Role `ADMIN` | Global | — |  |
| POST | `/admin/users/v1/accounts/commands` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/users/v1` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/users/v1/{userId}` | `ACCESS_MANAGE`, hoặc chính chủ | Global, **hoặc** chính tài khoản đó | — |  |
| POST | `/users/v1` | `ACCESS_MANAGE` | Global | — |  |
| PATCH | `/users/v1/{userId}` | `ACCESS_MANAGE` | Global | — |  |
| DELETE | `/users/v1/{userId}` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/users/v1/{userId}/roles/{roleName}` | `ACCESS_MANAGE` | Global | — |  |
| DELETE | `/users/v1/{userId}/roles/{roleName}` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/roles` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/roles` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/roles/{roleId}` | `ACCESS_MANAGE` | Global | — |  |
| PATCH | `/access/v1/roles/{roleId}` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/roles/{roleId}/activate` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/roles/{roleId}/deactivate` | `ACCESS_MANAGE` | Global | — | Role hệ thống không ngừng được |
| POST | `/access/v1/roles/{roleId}/permissions/{permissionId}` | `ACCESS_MANAGE` | Global | — | Role ngừng hoặc quyền ngừng → `RESOURCE_INACTIVE` |
| DELETE | `/access/v1/roles/{roleId}/permissions/{permissionId}` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/roles/{roleId}/permissions` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/permissions` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/permissions` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/scopes` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/scopes` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/scopes/{scopeId}` | `ACCESS_MANAGE` | Global | — |  |
| PATCH | `/access/v1/scopes/{scopeId}` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/scopes/{scopeId}/activate` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/scopes/{scopeId}/deactivate` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/scopes/{scopeId}/resources` | `ACCESS_MANAGE` | Global | — |  |
| GET | `/access/v1/scopes/{scopeId}/resources` | `ACCESS_MANAGE` | Global | — |  |
| POST | `/access/v1/assignments` | `ACCESS_MANAGE` | Global | — | Role `ADMIN` chỉ gán được ở Global; role và scope phải cùng Company |
| GET | `/access/v1/assignments` | `ACCESS_MANAGE` | Global | — |  |
| DELETE | `/access/v1/assignments/{assignmentId}` | `ACCESS_MANAGE` | Global | — |  |

### 9.2 Công ty, nhà máy, kho, danh mục (51)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| GET | `/v1/companies` | `ORG_READ` | Global | — |  |
| POST | `/v1/companies` | `ORG_MANAGE` | Global | — |  |
| GET | `/v1/companies/{companyId}` | `ORG_READ` | Company (path) | — |  |
| PATCH | `/v1/companies/{companyId}` | `ORG_MANAGE` | Company (path) | — |  |
| DELETE | `/v1/companies/{companyId}` | `ORG_MANAGE` | Company (path) | — |  |
| GET | `/v1/companies/{companyId}/plants` | `ORG_READ` | Company (path) | — |  |
| POST | `/v1/companies/{companyId}/plants` | `ORG_MANAGE` | Company (path) | — |  |
| GET | `/v1/plants/{plantId}` | `ORG_READ` | Plant (path) | — |  |
| PATCH | `/v1/plants/{plantId}` | `ORG_MANAGE` | Plant (path) | — |  |
| DELETE | `/v1/plants/{plantId}` | `ORG_MANAGE` | Plant (path) | — | `ACTIVE_CHILDREN_EXIST` nếu còn kho hoạt động |
| POST | `/v1/plants/{plantId}/activate` | `ORG_MANAGE` | Plant (path) | — |  |
| GET | `/v1/plants/{plantId}/warehouses` | `ORG_READ` | Plant (path) | — |  |
| POST | `/v1/plants/{plantId}/warehouses` | `ORG_MANAGE` | Plant (path) | — |  |
| GET | `/v1/warehouses/{warehouseId}` | `ORG_READ` | Kho (path) | — |  |
| PATCH | `/v1/warehouses/{warehouseId}` | `ORG_MANAGE` | Kho (path) | — |  |
| DELETE | `/v1/warehouses/{warehouseId}` | `ORG_MANAGE` | Kho (path) | — |  |
| POST | `/v1/warehouses/{warehouseId}/activate` | `ORG_MANAGE` | Kho (path) | — |  |
| POST | `/v1/uoms` | `UOM_MANAGE` | Global | — |  |
| GET | `/v1/uoms` | `UOM_READ` | Global | — |  |
| GET | `/v1/uoms/{uomId}` | `UOM_READ` | Global | — |  |
| PATCH | `/v1/uoms/{uomId}` | `UOM_MANAGE` | Global | — |  |
| POST | `/v1/uoms/{uomId}/activate` | `UOM_MANAGE` | Global | — |  |
| POST | `/v1/uoms/{uomId}/deactivate` | `UOM_MANAGE` | Global | — |  |
| POST | `/v1/companies/{companyId}/items` | `ITEM_MANAGE` | Company hoặc Plant của nó | — |  |
| GET | `/v1/companies/{companyId}/items` | `ITEM_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/items/{itemId}` | `ITEM_READ` | Company hoặc Plant của nó | — |  |
| PATCH | `/v1/items/{itemId}` | `ITEM_MANAGE` | Company hoặc Plant của nó | — |  |
| DELETE | `/v1/items/{itemId}` | `ITEM_MANAGE` | Company hoặc Plant của nó | — |  |
| POST | `/v1/items/{itemId}/activate` | `ITEM_MANAGE` | Company hoặc Plant của nó | — |  |
| POST | `/v1/companies/{companyId}/customers` | `CUSTOMER_MANAGE` | Company (path) | — |  |
| GET | `/v1/companies/{companyId}/customers` | `CUSTOMER_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/customers/{customerId}` | `CUSTOMER_READ` | Company hoặc Plant của nó | — |  |
| PATCH | `/v1/customers/{customerId}` | `CUSTOMER_MANAGE` | Company của khách hàng | — |  |
| POST | `/v1/customers/{customerId}/activate` | `CUSTOMER_MANAGE` | Company của khách hàng | — |  |
| POST | `/v1/customers/{customerId}/deactivate` | `CUSTOMER_MANAGE` | Company của khách hàng | — |  |
| POST | `/v1/suppliers` | `SUPPLIER_MANAGE` | Company (body) | — |  |
| GET | `/v1/suppliers` | `SUPPLIER_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/suppliers/{supplierId}` | `SUPPLIER_READ` | Company hoặc Plant của nó | — |  |
| PATCH | `/v1/suppliers/{supplierId}` | `SUPPLIER_MANAGE` | Company của nhà cung cấp | — |  |
| PATCH | `/v1/suppliers/{supplierId}/deactivate` | `SUPPLIER_MANAGE` | Company của nhà cung cấp | — |  |
| POST | `/v1/companies/{companyId}/suppliers` | `SUPPLIER_MANAGE` | Company (path) | — |  |
| GET | `/v1/companies/{companyId}/suppliers` | `SUPPLIER_READ` | Company hoặc Plant của nó | — |  |
| POST | `/v1/suppliers/{supplierId}/activate` | `SUPPLIER_MANAGE` | Company của nhà cung cấp | — |  |
| POST | `/v1/suppliers/{supplierId}/deactivate` | `SUPPLIER_MANAGE` | Company của nhà cung cấp | — |  |
| POST | `/v1/items/{itemId}/suppliers` | `SUPPLIER_MANAGE` | Company của vật tư | — |  |
| GET | `/v1/items/{itemId}/suppliers` | `SUPPLIER_READ` | Company hoặc Plant của nó | — |  |
| PATCH | `/v1/items/{itemId}/suppliers/{itemSupplierId}` | `SUPPLIER_MANAGE` | Company của vật tư | — |  |
| PATCH | `/v1/items/{itemId}/suppliers/{itemSupplierId}/deactivate` | `SUPPLIER_MANAGE` | Company của vật tư | — |  |
| PUT | `/v1/inventory/item-warehouse-settings` | `INVENTORY_MANAGE` | Kho (body) | So khớp | `DEFAULT_CONFLICT` |
| GET | `/v1/inventory/item-warehouse-settings` | `INVENTORY_READ` | Plant hoặc kho (query); không gửi cả hai thì Global | So khớp |  |
| DELETE | `/v1/inventory/item-warehouse-settings/{settingId}` | `INVENTORY_MANAGE` | Kho của thiết lập | So khớp |  |

### 9.3 BOM, Routing, năng lực (50)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/v1/companies/{companyId}/boms` | `BOM_MANAGE` | Company (path) | — |  |
| GET | `/v1/companies/{companyId}/boms` | `BOM_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/boms/{bomId}` | `BOM_READ` | Company hoặc Plant của nó | — |  |
| PATCH | `/v1/boms/{bomId}` | `BOM_MANAGE` | Company của BOM | — |  |
| DELETE | `/v1/boms/{bomId}` | `BOM_MANAGE` | Company của BOM | — |  |
| POST | `/v1/boms/{bomId}/lines` | `BOM_MANAGE` | Company của BOM | — | `BOM_CIRCULAR_REFERENCE` |
| PATCH | `/v1/bom-lines/{lineId}` | `BOM_MANAGE` | Company của BOM | — | `BOM_CIRCULAR_REFERENCE` |
| DELETE | `/v1/bom-lines/{lineId}` | `BOM_MANAGE` | Company của BOM | — |  |
| POST | `/v1/boms/{bomId}/activate` | `BOM_MANAGE` | Company của BOM | — | `DOCUMENT_HAS_NO_LINES`, `EFFECTIVE_DATE_FUTURE` |
| POST | `/v1/boms/{bomId}/deactivate` | Đủ cả: `BOM_READ`, `BOM_MANAGE` | Company của BOM | — | `expectedVersion` bắt buộc |
| PUT | `/v1/companies/{companyId}/bom-drafts` | Đủ cả: `BOM_READ`, `BOM_MANAGE` | Company (path) | — | `BOM_CIRCULAR_REFERENCE` |
| POST | `/v1/boms/{bomId}/copy` | Đủ cả: `BOM_READ`, `BOM_MANAGE` | Company của BOM | — |  |
| GET | `/v1/boms/{bomId}/versions` | `BOM_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/items/{itemId}/active-bom` | `BOM_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/boms/{bomId}/tree` | `BOM_READ` | Company hoặc Plant của nó | — |  |
| POST | `/v1/companies/{companyId}/routings` | `ROUTING_MANAGE` | Company (path) | — |  |
| PUT | `/v1/companies/{companyId}/routing-drafts` | Đủ cả: `ROUTING_READ`, `ROUTING_MANAGE` | Company (path) | — | `OPEN_DRAFT_EXISTS`: mỗi sản phẩm một bản nháp |
| GET | `/v1/companies/{companyId}/routings` | `ROUTING_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/routings/{routingId}` | `ROUTING_READ` | Company hoặc Plant của nó | — |  |
| GET | `/v1/routings/{routingId}/versions` | `ROUTING_READ` | Company hoặc Plant của nó | — |  |
| POST | `/v1/routings/{routingId}/copy` | Đủ cả: `ROUTING_READ`, `ROUTING_MANAGE` | Company của Routing | — | `OPEN_DRAFT_EXISTS`: mỗi sản phẩm một bản nháp |
| POST | `/v1/routings/{routingId}/activate` | `ROUTING_MANAGE` | Company của Routing | — | `DOCUMENT_HAS_NO_LINES`, `EFFECTIVE_DATE_FUTURE` |
| POST | `/v1/routings/{routingId}/deactivate` | Đủ cả: `ROUTING_READ`, `ROUTING_MANAGE` | Company của Routing | — | `expectedVersion` bắt buộc |
| DELETE | `/v1/routings/{routingId}` | `ROUTING_MANAGE` | Company của Routing | — |  |
| POST | `/v1/planning/production-estimates` | `PLANNING_READ` | `scopeType` + `scopeId` (body) | — | Không kiểm quyền BOM. Sản phẩm phải có BOM hiệu lực (`MISSING_BOM`) |
| GET | `/v1/plants/{plantId}/capacity-board` | `CAPACITY_READ` | Plant (path) | — |  |
| GET | `/v1/plants/{plantId}/capacity/loads` | `CAPACITY_READ` | Plant (path) | So khớp |  |
| POST | `/v1/plants/{plantId}/capacity/preview` | Đủ cả: `CAPACITY_READ`, `WORK_CENTER_READ`, `WORK_CALENDAR_READ`, `SHIFT_READ`, `BOM_READ`, `ROUTING_READ` | 4 quyền năng lực: Plant (path). `BOM_READ`, `ROUTING_READ`: Company hoặc Plant của nó | So khớp | `EFFECTIVE_DATE_FUTURE`, `SCHEDULING_UNAVAILABLE` |
| POST | `/v1/work-orders/{workOrderId}/operations/{operationId}/schedule-adjustments` | `CAPACITY_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/plants/{plantId}/work-centers` | `WORK_CENTER_MANAGE` | Plant (path) | — |  |
| GET | `/v1/plants/{plantId}/work-centers` | `WORK_CENTER_READ` | Plant (path) | — |  |
| GET | `/v1/work-centers/{workCenterId}` | `WORK_CENTER_READ` | Plant của Work Center | — |  |
| PATCH | `/v1/work-centers/{workCenterId}` | `WORK_CENTER_MANAGE` | Plant của Work Center | — |  |
| POST | `/v1/work-centers/{workCenterId}/activate` | `WORK_CENTER_MANAGE` | Plant của Work Center | — |  |
| POST | `/v1/work-centers/{workCenterId}/deactivate` | `WORK_CENTER_MANAGE` | Plant của Work Center | — | `REFERENCE_IN_USE` nếu đang được dùng |
| DELETE | `/v1/work-centers/{workCenterId}` | `WORK_CENTER_MANAGE` | Plant của Work Center | — | `REFERENCE_IN_USE` nếu đang được dùng |
| POST | `/v1/plants/{plantId}/shifts` | `SHIFT_MANAGE` | Plant (path) | — |  |
| GET | `/v1/plants/{plantId}/shifts` | `SHIFT_READ` | Plant (path) | — |  |
| GET | `/v1/shifts/{shiftId}` | `SHIFT_READ` | Plant của ca | — |  |
| PATCH | `/v1/shifts/{shiftId}` | `SHIFT_MANAGE` | Plant của ca | — |  |
| POST | `/v1/shifts/{shiftId}/activate` | `SHIFT_MANAGE` | Plant của ca | — |  |
| POST | `/v1/shifts/{shiftId}/deactivate` | `SHIFT_MANAGE` | Plant của ca | — | `REFERENCE_IN_USE` nếu đang được dùng |
| DELETE | `/v1/shifts/{shiftId}` | `SHIFT_MANAGE` | Plant của ca | — | `REFERENCE_IN_USE` nếu đang được dùng |
| POST | `/v1/plants/{plantId}/work-calendars` | `WORK_CALENDAR_MANAGE` | Plant (path) | — |  |
| GET | `/v1/plants/{plantId}/work-calendars` | `WORK_CALENDAR_READ` | Plant (path) | — |  |
| GET | `/v1/work-calendars/{calendarId}` | `WORK_CALENDAR_READ` | Plant của lịch | — |  |
| PATCH | `/v1/work-calendars/{calendarId}` | `WORK_CALENDAR_MANAGE` | Plant của lịch | — |  |
| POST | `/v1/work-calendars/{calendarId}/activate` | `WORK_CALENDAR_MANAGE` | Plant của lịch | — |  |
| POST | `/v1/work-calendars/{calendarId}/deactivate` | `WORK_CALENDAR_MANAGE` | Plant của lịch | — | `REFERENCE_IN_USE` nếu đang được dùng |
| DELETE | `/v1/work-calendars/{calendarId}` | `WORK_CALENDAR_MANAGE` | Plant của lịch | — | `REFERENCE_IN_USE` nếu đang được dùng |

### 9.4 Tồn kho và truy vết (17)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/v1/inventory/receive` | `INVENTORY_MOVE` | Kho (body) | — | `LOT_CODE_ALREADY_EXISTS` |
| POST | `/v1/inventory/issue` | `INVENTORY_MOVE` | Kho (body) | — | `INSUFFICIENT_STOCK`, `LOT_NOT_ELIGIBLE` |
| POST | `/v1/inventory/adjust` | `INVENTORY_MOVE` | Kho (body) | — |  |
| POST | `/v1/inventory/counts` | `INVENTORY_MOVE` | Kho (body) | — | `NO_CHANGE`, `RESERVED_STOCK` |
| GET | `/v1/inventory/balances` | `INVENTORY_READ` | Kho (query) | — |  |
| GET | `/v1/inventory/balances/aggregate` | `INVENTORY_READ` | Kho (query) | — |  |
| GET | `/v1/inventory/movements` | `INVENTORY_READ` | Kho (query) | — |  |
| GET | `/v1/inventory/movements/{movementId}` | `INVENTORY_READ` | Kho của giao dịch | — |  |
| GET | `/v1/inventory/lots` | `INVENTORY_READ` | Kho (query) | — |  |
| GET | `/v1/inventory/lots/{lotId}` | `INVENTORY_READ` | Kho (query); không gửi `warehouseId` thì Company của vật tư | — |  |
| POST | `/v1/inventory/lots/{lotId}/status` | `INVENTORY_MOVE` | Kho trong body **và mọi kho** còn giữ lô | — | `LOT_NOT_ELIGIBLE` |
| GET | `/v1/inventory/reservations` | `INVENTORY_READ` | Kho (query) | — |  |
| GET | `/v1/reports/inventory-dashboard` | `INVENTORY_READ` | `scopeType` + `scopeId` (query) | — | Phạm vi không tồn tại → `404` |
| GET | `/v1/reports/low-stock` | `INVENTORY_READ` | `scopeType` + `scopeId` (query) | — | Phạm vi không tồn tại → `404` |
| POST | `/v1/inventory/transfers` | `INVENTORY_MOVE` | **Cả hai** kho (body) | So khớp |  |
| GET | `/v1/inventory/transfers` | `INVENTORY_READ` | Kho (query), không có thì Plant (query) | So khớp |  |
| GET | `/v1/inventory/transfers/{transferId}` | `INVENTORY_READ` | Một trong hai kho của phiếu | — |  |

### 9.5 Bán hàng và hoạch định (31)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/sales-orders/v1` | `SALES_ORDER_MANAGE` | Plant (body) | So khớp |  |
| POST | `/sales-orders/v1/drafts` | `SALES_ORDER_MANAGE` | Plant (body) | So khớp |  |
| GET | `/sales-orders/v1` | `SALES_ORDER_READ` | Plant (query) | So khớp |  |
| GET | `/sales-orders/v1/planning-demands` | `MRP_RUN` | Plant (query) | So khớp |  |
| GET | `/sales-orders/v1/{salesOrderId}` | `SALES_ORDER_READ` | Plant của đơn bán | — | Giá (`commercial`) vắng mặt nếu thiếu quyền xem giá (§5.3) |
| PATCH | `/sales-orders/v1/{salesOrderId}` | `SALES_ORDER_MANAGE` | Plant của đơn bán | — |  |
| PATCH | `/sales-orders/v1/{salesOrderId}/draft` | `SALES_ORDER_MANAGE` | Plant của đơn bán | — |  |
| POST | `/sales-orders/v1/{salesOrderId}/confirm` | `SALES_ORDER_MANAGE` | Plant của đơn bán | — |  |
| POST | `/sales-orders/v1/{salesOrderId}/cancel` | `SALES_ORDER_MANAGE` | Plant của đơn bán | — |  |
| POST | `/sales-orders/v1/{salesOrderId}/commercial-prices` | `SALES_PRICE_MANAGE` | Plant của đơn bán | — |  |
| GET | `/sales-orders/v1/{salesOrderId}/reservations` | `SALES_ORDER_READ` | Plant của đơn bán | — |  |
| GET | `/sales-orders/v1/{salesOrderId}/lines/{lineId}/allocation-candidates` | `SALES_ORDER_READ` | Plant của đơn bán | — |  |
| POST | `/sales-orders/v1/{salesOrderId}/reservations` | `SALES_ORDER_MANAGE` | Plant của đơn bán | — | `PLANNED_QUANTITY_EXCEEDED` |
| POST | `/sales-orders/v1/{salesOrderId}/reservations/{reservationId}/release` | `SALES_ORDER_MANAGE` | Plant của đơn bán | — |  |
| POST | `/v1/planning/demands` | `PLANNING_DEMAND_MANAGE` | Plant (body) | So khớp |  |
| GET | `/v1/planning/demands` | `PLANNING_DEMAND_READ` | Plant (query) | So khớp |  |
| GET | `/v1/planning/demands/{demandId}` | `PLANNING_DEMAND_READ` | Plant của nhu cầu | — |  |
| PATCH | `/v1/planning/demands/{demandId}/cancel` | `PLANNING_DEMAND_MANAGE` | Plant của nhu cầu | — |  |
| POST | `/v1/planning-runs` | `MRP_RUN` | Plant (body) | So khớp |  |
| POST | `/v1/planning-runs/commercial` | `MRP_RUN` | Plant (body) | So khớp |  |
| GET | `/v1/planning-runs` | `MRP_READ` | Plant (query) | So khớp |  |
| GET | `/v1/planning-runs/{runId}` | `MRP_READ` | Plant của lượt MRP | — |  |
| GET | `/v1/planning-runs/{runId}/requirements` | `MRP_READ` | Plant của lượt MRP | — |  |
| GET | `/v1/planning-runs/{runId}/requirements/{requirementLineId}` | `MRP_READ` | Plant của lượt MRP | — |  |
| POST | `/v1/planning-runs/{runId}/conversions` | `SUPPLY_SUGGESTION_MANAGE` | Plant của lượt MRP | — | MAKE chỉ cần quyền ở cột Quyền; **BUY thêm `PURCHASE_ORDER_MANAGE`** và `supplierId`. `PLANNING_SOURCE_STALE`, `MISSING_BOM`, `MISSING_ROUTING` |
| GET | `/v1/planning-runs/{runId}/conversions` | `MRP_READ` | Plant của lượt MRP | — |  |
| GET | `/v1/planning-runs/{runId}/pending-qc-supplies` | `MRP_READ` | Plant của lượt MRP | — |  |
| GET | `/v1/planning-runs/{runId}/suggestions` | `MRP_READ` | Plant của lượt MRP | — |  |
| POST | `/v1/supply-suggestions/{suggestionId}/approve` | `SUPPLY_SUGGESTION_MANAGE` | Plant của đề xuất | — |  |
| POST | `/v1/supply-suggestions/{suggestionId}/reject` | `SUPPLY_SUGGESTION_MANAGE` | Plant của đề xuất | — |  |
| POST | `/v1/supply-suggestions/{suggestionId}/convert-to-work-order` | `SUPPLY_SUGGESTION_MANAGE` | Plant của đề xuất | — | Không cần `WORK_ORDER_MANAGE`. `MISSING_ROUTING` |

### 9.6 Mua hàng và QC đầu vào (29)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/v1/supply-suggestions/{suggestionId}/convert-to-purchase-requisition` | `PURCHASE_REQUISITION_MANAGE` | Plant của đề xuất | — |  |
| POST | `/v1/purchase-requisitions` | `PURCHASE_REQUISITION_MANAGE` | Plant (body) | — |  |
| GET | `/v1/purchase-requisitions` | `PURCHASE_REQUISITION_READ` | Plant (query) | — |  |
| GET | `/v1/purchase-requisitions/{requisitionId}` | `PURCHASE_REQUISITION_READ` | Plant của PR | — |  |
| POST | `/v1/purchase-requisitions/{requisitionId}/approve` | `PURCHASE_REQUISITION_MANAGE` | Plant của PR | — |  |
| POST | `/v1/purchase-requisitions/{requisitionId}/reject` | `PURCHASE_REQUISITION_MANAGE` | Plant của PR | — |  |
| POST | `/v1/purchase-requisitions/{requisitionId}/cancel` | `PURCHASE_REQUISITION_MANAGE` | Plant của PR | — |  |
| POST | `/v1/purchase-requisitions/{requisitionId}/convert-to-purchase-order` | `PURCHASE_REQUISITION_MANAGE` | Plant của PR | — | Không cần `PURCHASE_ORDER_MANAGE` |
| POST | `/v1/purchase-orders` | `PURCHASE_ORDER_MANAGE` | Plant (body) | — |  |
| POST | `/v1/purchase-orders/drafts` | `PURCHASE_ORDER_MANAGE` | Plant (body) | So khớp |  |
| GET | `/v1/purchase-orders` | `PURCHASE_ORDER_READ` | Plant (query) | So khớp | Đơn giá **không** bị che với người đọc PO |
| GET | `/v1/purchase-orders/{purchaseOrderId}` | `PURCHASE_ORDER_READ` | Plant của PO | — | Đơn giá **không** bị che với người đọc PO |
| PATCH | `/v1/purchase-orders/{purchaseOrderId}` | `PURCHASE_ORDER_MANAGE` | Plant của PO | — | Sửa số lượng/dòng gốc từ kế hoạch → `SOURCE_LOCKED` |
| POST | `/v1/purchase-orders/{purchaseOrderId}/confirm` | `PURCHASE_ORDER_MANAGE` | Plant của PO | — |  |
| POST | `/v1/purchase-orders/{purchaseOrderId}/send` | `PURCHASE_ORDER_MANAGE` | Plant của PO | — |  |
| POST | `/v1/purchase-orders/{purchaseOrderId}/cancel` | `PURCHASE_ORDER_MANAGE` | Plant của PO | — | `PENDING_GOODS_RECEIPT` nếu còn phiếu nhận chưa xử lý |
| POST | `/v1/purchase-orders/{purchaseOrderId}/close` | `PURCHASE_ORDER_MANAGE` | Plant của PO | — | `PENDING_GOODS_RECEIPT` nếu còn phiếu nhận chưa xử lý |
| POST | `/v1/purchase-orders/{purchaseOrderId}/goods-receipts` | `GOODS_RECEIPT_POST` | Plant của PO | — | `LOT_CODE_ALREADY_EXISTS` |
| GET | `/v1/purchase-orders/{purchaseOrderId}/goods-receipts` | `PURCHASE_ORDER_READ` | Plant của PO | — |  |
| GET | `/v1/goods-receipts` | `GOODS_RECEIPT_READ` | Plant (query) | So khớp |  |
| GET | `/v1/goods-receipts/purchase-order-candidates` | `GOODS_RECEIPT_READ` | Plant (query) | So khớp |  |
| POST | `/v1/goods-receipts` | `GOODS_RECEIPT_MANAGE` | Plant của PO (body) | — |  |
| PATCH | `/v1/goods-receipts/{goodsReceiptId}` | `GOODS_RECEIPT_MANAGE` | Plant của phiếu nhận | — |  |
| POST | `/v1/goods-receipts/{goodsReceiptId}/post` | `GOODS_RECEIPT_POST` | Plant của phiếu nhận | — |  |
| POST | `/v1/goods-receipts/{goodsReceiptId}/cancel` | Một trong: `PURCHASE_ORDER_MANAGE`, `GOODS_RECEIPT_MANAGE` | Plant của phiếu nhận | — | Hủy phiếu **đã ghi sổ** bắt buộc `PURCHASE_ORDER_MANAGE` |
| GET | `/v1/goods-receipts/{goodsReceiptId}` | Một trong: `GOODS_RECEIPT_READ`, `PURCHASE_ORDER_READ` | Plant của phiếu nhận | — |  |
| GET | `/v1/purchase-qc` | `PURCHASE_QC_READ` | Plant (query) | So khớp |  |
| POST | `/v1/goods-receipts/{goodsReceiptId}/lines/{goodsReceiptLineId}/qc` | `PURCHASE_QC_MANAGE` | Plant của phiếu nhận | — |  |
| GET | `/v1/goods-receipts/{goodsReceiptId}/quality-decisions` | Một trong: `PURCHASE_QC_READ`, `GOODS_RECEIPT_READ`, `PURCHASE_ORDER_READ` | Plant của phiếu nhận | — |  |

### 9.7 Sản xuất và QC đầu ra (59)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/v1/plants/{plantId}/work-orders` | `WORK_ORDER_MANAGE` | Plant (path) | — |  |
| GET | `/v1/plants/{plantId}/work-orders` | `WORK_ORDER_READ` | Plant (path) | So khớp |  |
| GET | `/v1/work-orders/{workOrderId}` | `WORK_ORDER_READ` | Plant của lệnh | — |  |
| PATCH | `/v1/work-orders/{workOrderId}` | `WORK_ORDER_MANAGE` | Plant của lệnh | — | Sửa phần khóa theo kế hoạch → `SOURCE_LOCKED` |
| POST | `/v1/work-orders/{workOrderId}/schedule-preview` | `WORK_ORDER_READ` | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/material-readiness` | `WORK_ORDER_READ` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/plan` | `WORK_ORDER_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/release` | `WORK_ORDER_MANAGE` | Plant của lệnh | — | Phải giữ đủ 100 % vật tư; thiếu → `409 STATE_CONFLICT` và lệnh chuyển `BLOCKED` |
| POST | `/v1/work-orders/{workOrderId}/cancel` | `WORK_ORDER_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/close` | `WORK_ORDER_MANAGE` | Plant của lệnh | — | Lệnh có giá gốc kế hoạch → `CLOSE_BLOCKED`, dùng `finalize-cost-and-close` |
| POST | `/v1/work-orders/{workOrderId}/component-issues` | `MATERIAL_ISSUE_MANAGE` | Plant của lệnh | — | Đường cũ, siết quyền ở v3 (§2.4). Không xuất vượt định mức được |
| POST | `/v1/work-orders/{workOrderId}/output-completions` | `WORK_ORDER_EXECUTE` | Plant của lệnh | — | Đường cũ; lập phiếu nhập **không** cần `PRODUCTION_RECEIPT_MANAGE` (§8) |
| POST | `/v1/work-orders/{workOrderId}/material-reservations` | `MATERIAL_RESERVATION_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/reserve` | `MATERIAL_RESERVATION_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/release-reservations` | `MATERIAL_RESERVATION_MANAGE` | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/material-reservations` | `MATERIAL_RESERVATION_MANAGE` | Plant của lệnh | — |  |
| DELETE | `/v1/work-orders/{workOrderId}/material-reservations/{reservationId}` | `MATERIAL_RESERVATION_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/material-issues` | `MATERIAL_ISSUE_MANAGE` | Plant của lệnh | — | Vượt định mức cần `supplemental: true` (`OVER_BOM_APPROVAL_REQUIRED`) |
| GET | `/v1/work-orders/{workOrderId}/material-issues` | **P-CẤP** | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/material-issues/{issueId}/approve` | `MATERIAL_ISSUE_APPROVE` | Plant của lệnh | — | Duyệt phiếu của chính mình cần thêm `MATERIAL_ISSUE_OVERRIDE` |
| POST | `/v1/work-orders/{workOrderId}/material-issues/{issueId}/reject` | `MATERIAL_ISSUE_APPROVE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/material-issues/{issueId}/cancel` | `MATERIAL_ISSUE_MANAGE` | Plant của lệnh | — | Chỉ **người xin cấp** |
| GET | `/v1/material-issues/{issueId}` | **P-CẤP** | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/material-issue-candidates` | `MATERIAL_ISSUE_MANAGE` | Plant của lệnh | — |  |
| GET | `/v1/material-issues` | **P-CẤP** | Plant (query) | So khớp |  |
| POST | `/v1/material-issues` | `MATERIAL_ISSUE_MANAGE` | Plant của lệnh (body) | — | Vượt định mức cần `supplemental: true` (`OVER_BOM_APPROVAL_REQUIRED`) |
| GET | `/v1/production-executions/candidates` | `PRODUCTION_EXECUTION_READ` | Plant (query) | So khớp |  |
| GET | `/v1/production-executions` | `PRODUCTION_EXECUTION_READ` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/production-executions` | `PRODUCTION_EXECUTION_MANAGE` | Plant của lệnh | — | `PRODUCTION_INPUT_UNKNOWN`, `OPERATION_SEQUENCE_CONFLICT` |
| GET | `/v1/work-orders/{workOrderId}/production-executions` | `PRODUCTION_EXECUTION_READ` | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/operations` | Một trong: `PRODUCTION_EXECUTION_READ`, `PRODUCTION_EXECUTION_MANAGE` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/operations/{operationId}/input` | `PRODUCTION_EXECUTION_MANAGE` | Plant của lệnh | — | `MATERIAL_ISSUE_REQUIRED`, `OPERATION_SEQUENCE_CONFLICT` |
| POST | `/v1/work-orders/{workOrderId}/operations/{operationId}/finish` | `PRODUCTION_EXECUTION_MANAGE` | Plant của lệnh | — | `OPERATION_SEQUENCE_CONFLICT` |
| POST | `/v1/work-orders/{workOrderId}/complete-production` | `WORK_ORDER_MANAGE` | Plant của lệnh | — | Kết thúc dưới kế hoạch cần thêm `MATERIAL_ISSUE_APPROVE` và lý do (`APPROVAL_REASON_REQUIRED`) |
| POST | `/v1/work-orders/{workOrderId}/wip-transactions` | `WIP_MANAGE` | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/wip-transactions` | `WIP_MANAGE` | Plant của lệnh | — |  |
| GET | `/v1/production-receipts/candidates` | Một trong: `PRODUCTION_RECEIPT_READ`, `PRODUCTION_RECEIPT_MANAGE`, `PRODUCTION_RECEIPT_APPROVE` | Plant (query) | So khớp |  |
| GET | `/v1/production-receipts` | **P-NHẬP** | Plant (query) | So khớp | Người chỉ có quyền QC (không có READ/MANAGE/APPROVE của phiếu nhập) chỉ xem được phiếu **đã duyệt** |
| POST | `/v1/work-orders/{workOrderId}/production-receipts` | `PRODUCTION_RECEIPT_MANAGE` | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/production-receipts` | **P-NHẬP** | Plant của lệnh | — | Người chỉ có quyền QC (không có READ/MANAGE/APPROVE của phiếu nhập) chỉ xem được phiếu **đã duyệt** |
| GET | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}` | **P-NHẬP** | Plant của lệnh | — | Người chỉ có quyền QC (không có READ/MANAGE/APPROVE của phiếu nhập) chỉ xem được phiếu **đã duyệt** |
| GET | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/events` | **P-NHẬP** | Plant của lệnh | — | Người chỉ có quyền QC (không có READ/MANAGE/APPROVE của phiếu nhập) chỉ xem được phiếu **đã duyệt** |
| GET | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/source` | **P-NHẬP** | Plant của lệnh | — | Người chỉ có quyền QC (không có READ/MANAGE/APPROVE của phiếu nhập) chỉ xem được phiếu **đã duyệt** |
| PATCH | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}` | `PRODUCTION_RECEIPT_MANAGE` | Plant của lệnh | — | Chỉ **người lập phiếu** |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/submit` | `PRODUCTION_RECEIPT_MANAGE` | Plant của lệnh | — | Chỉ **người lập phiếu** |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/withdraw` | `PRODUCTION_RECEIPT_MANAGE` | Plant của lệnh | — | Chỉ **người lập phiếu** |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/cancel` | `PRODUCTION_RECEIPT_MANAGE` | Plant của lệnh | — | Chỉ **người lập phiếu** |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/approve` | `PRODUCTION_RECEIPT_APPROVE` | Plant của lệnh | — | Phiếu đang chờ duyệt |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/reject` | `PRODUCTION_RECEIPT_APPROVE` | Plant của lệnh | — | Phiếu đang chờ duyệt |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/qc-decisions` | `QUALITY_DISPOSITION` | Plant của lệnh | — | Phiếu đã duyệt, còn phần chờ QC. `OUTPUT_LOT_NOT_POSTED` |
| GET | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/qc-decisions` | **P-NHẬP** | Plant của lệnh | — | Người chỉ có quyền QC (không có READ/MANAGE/APPROVE của phiếu nhập) chỉ xem được phiếu **đã duyệt** |
| POST | `/v1/work-orders/{workOrderId}/production-receipts/{receiptId}/qc-disposition` | `QUALITY_DISPOSITION` | Plant của lệnh | — | `OUTPUT_LOT_NOT_POSTED`, `LOT_NOT_ELIGIBLE` |
| GET | `/v1/work-orders/{workOrderId}/variance` | `WORK_ORDER_VARIANCE_READ` | Plant của lệnh | — |  |
| GET | `/v1/plants/{plantId}/wip` | `WIP_READ` | Plant (path) | So khớp |  |
| GET | `/v1/work-orders/{workOrderId}/wip` | `WIP_READ` | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/material-returns` | `MATERIAL_RETURN_MANAGE` | Plant của lệnh | — | `PRODUCTION_INPUT_UNKNOWN` |
| GET | `/v1/work-orders/{workOrderId}/material-return-candidates` | `MATERIAL_RETURN_MANAGE` | Plant của lệnh | — |  |
| GET | `/v1/material-returns` | Một trong: `MATERIAL_RETURN_READ`, `MATERIAL_RETURN_MANAGE` | Plant (query) | So khớp |  |
| GET | `/v1/material-returns/{materialReturnId}` | Một trong: `MATERIAL_RETURN_READ`, `MATERIAL_RETURN_MANAGE` | Plant của lệnh | — |  |

### 9.8 Giao hàng và tài chính (29)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| GET | `/v1/deliveries` | **P-GIAO** | Plant (query) | So khớp |  |
| GET | `/v1/deliveries/related` | **P-GIAO** | Plant (query) | So khớp | Gửi đúng một trong `lotId`, `productionReceiptId`, `workOrderId` |
| GET | `/v1/deliveries/{deliveryId}` | **P-GIAO** | Plant của phiếu giao | — |  |
| GET | `/v1/deliveries/{deliveryId}/history` | **P-GIAO** | Plant của phiếu giao | — |  |
| POST | `/v1/deliveries` | `DELIVERY_MANAGE` | Plant của đơn bán (body) | — |  |
| PATCH | `/v1/deliveries/{deliveryId}` | `DELIVERY_MANAGE` | Plant của phiếu giao | — | Chỉ **người lập phiếu** làm được; người khác, kể cả `admin`, → `403` |
| POST | `/v1/deliveries/{deliveryId}/post` | `DELIVERY_POST` | Plant của phiếu giao | — | `LOT_NOT_ELIGIBLE` |
| POST | `/v1/deliveries/{deliveryId}/cancel` | `DELIVERY_MANAGE` | Plant của phiếu giao | — | Chỉ **người lập phiếu** làm được; người khác, kể cả `admin`, → `403` |
| GET | `/sales-orders/v1/{salesOrderId}/delivery-candidates` | **P-GIAO** | Plant của đơn bán | — |  |
| GET | `/sales-orders/v1/{salesOrderId}/lines/{salesOrderLineId}/delivery-sources` | **P-GIAO** | Plant của đơn bán | — |  |
| GET | `/v1/sales-invoices` | **P-HĐ** | Plant (query) | So khớp |  |
| GET | `/v1/sales-invoices/{invoiceId}` | **P-HĐ** | Plant của hóa đơn | — |  |
| GET | `/v1/sales-invoices/{invoiceId}/history` | **P-HĐ** | Plant của hóa đơn | — |  |
| GET | `/v1/sales-invoices/{invoiceId}/payments` | **P-HĐ** **và** **P-THU** | Plant của hóa đơn | — |  |
| POST | `/v1/sales-invoices/preview` | `SALES_INVOICE_MANAGE` | Plant của đơn bán (body) | — | `PRICE_UNKNOWN`, `SOURCE_UNKNOWN` |
| POST | `/v1/sales-invoices` | `SALES_INVOICE_MANAGE` | Plant của đơn bán (body) | — | `PRICE_UNKNOWN`, `SOURCE_UNKNOWN` |
| PATCH | `/v1/sales-invoices/{invoiceId}` | `SALES_INVOICE_MANAGE` | Plant của hóa đơn | — | Chỉ **người lập phiếu** làm được; người khác, kể cả `admin`, → `403` |
| POST | `/v1/sales-invoices/{invoiceId}/post` | `SALES_INVOICE_POST` | Plant của hóa đơn | — | `PRICE_STALE` |
| POST | `/v1/sales-invoices/{invoiceId}/cancel` | `SALES_INVOICE_MANAGE` | Plant của hóa đơn | — | Chỉ **người lập phiếu** làm được; người khác, kể cả `admin`, → `403` |
| GET | `/sales-orders/v1/{salesOrderId}/fulfillment-summary` | `SALES_ORDER_READ` | Plant của đơn bán | — | Giá (`commercial`) vắng mặt nếu thiếu quyền xem giá (§5.3) |
| GET | `/sales-orders/v1/{salesOrderId}/invoice-candidates` | **P-HĐ** | Plant của đơn bán | — |  |
| GET | `/v1/customer-payments` | **P-THU** | Plant (query) | So khớp |  |
| GET | `/v1/customer-payments/invoice-candidates` | **P-THU** | Plant (query) | So khớp |  |
| GET | `/v1/customer-payments/{paymentId}` | **P-THU** | Plant của phiếu thu | — |  |
| GET | `/v1/customer-payments/{paymentId}/history` | **P-THU** | Plant của phiếu thu | — |  |
| POST | `/v1/customer-payments` | `CUSTOMER_PAYMENT_MANAGE` | Plant của **mọi** hóa đơn được phân bổ | — |  |
| PATCH | `/v1/customer-payments/{paymentId}` | `CUSTOMER_PAYMENT_MANAGE` | Plant của phiếu thu | — | Chỉ **người lập phiếu** làm được; người khác, kể cả `admin`, → `403` |
| POST | `/v1/customer-payments/{paymentId}/post` | `CUSTOMER_PAYMENT_POST` | Plant của phiếu thu | — |  |
| POST | `/v1/customer-payments/{paymentId}/cancel` | `CUSTOMER_PAYMENT_MANAGE` | Plant của phiếu thu | — | Chỉ **người lập phiếu** làm được; người khác, kể cả `admin`, → `403` |

### 9.9 Giá thành và đóng sản xuất (16)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| PUT | `/v1/companies/{companyId}/items/{itemId}/standard-cost` | `COSTING_MANAGE` | Company (path) | — |  |
| GET | `/v1/companies/{companyId}/items/{itemId}/standard-cost` | `COSTING_READ` | Company (path) | — |  |
| GET | `/v1/companies/{companyId}/items/standard-costs` | `COSTING_READ` | Company (path) | — |  |
| GET | `/v1/plants/{plantId}/production-cost-rates` | Một trong: `COST_RATE_MANAGE`, `WORK_ORDER_VARIANCE_READ`, `PRODUCTION_COST_CALCULATE` | Plant (path) | So khớp |  |
| PUT | `/v1/plants/{plantId}/production-cost-rates/{workCenterId}` | `COST_RATE_MANAGE` | Plant (path) | So khớp |  |
| GET | `/v1/plants/{plantId}/production-cost-rates/{workCenterId}/history` | Một trong: `COST_RATE_MANAGE`, `WORK_ORDER_VARIANCE_READ`, `PRODUCTION_COST_CALCULATE` | Plant (path) | So khớp |  |
| GET | `/v1/plants/{plantId}/production-costs` | **P-GIÁ-THÀNH** | Plant (path) | So khớp | `mode=close` nhận thêm `WORK_ORDER_CLOSE`, `WORK_ORDER_READ`, `WIP_READ`; người không có P-GIÁ-THÀNH thấy dòng nhưng tiền bị che |
| GET | `/v1/work-orders/{workOrderId}/production-costs` | **P-GIÁ-THÀNH** | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/cost-baseline` | **P-GIÁ-THÀNH** | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/cost-checklist` | Một trong: `WORK_ORDER_VARIANCE_READ`, `PRODUCTION_COST_CALCULATE`, `WORK_ORDER_CLOSE`, `WORK_ORDER_READ`, `WIP_READ` | Plant của lệnh | — | Thiếu P-GIÁ-THÀNH: `moneyVisible = false`, `cost = null` |
| POST | `/v1/work-orders/{workOrderId}/cost-runs` | `PRODUCTION_COST_CALCULATE` | Plant của lệnh | — | `COST_SOURCE_STALE` |
| GET | `/v1/work-orders/{workOrderId}/cost-runs` | **P-GIÁ-THÀNH** | Plant của lệnh | — |  |
| GET | `/v1/work-orders/{workOrderId}/cost-runs/{runId}` | **P-GIÁ-THÀNH** | Plant của lệnh | — |  |
| POST | `/v1/work-orders/{workOrderId}/finalize-cost-and-close` | `WORK_ORDER_CLOSE` **và** **P-GIÁ-THÀNH** | Plant của lệnh | — | `CLOSE_BLOCKED`, `COST_DATA_INCOMPLETE`, `VALUATION_UNRECONCILED`, `COST_SOURCE_STALE` |
| GET | `/v1/deliveries/{deliveryId}/production-cost` | **P-GIAO** | Plant của phiếu giao | — | **Và** **P-GIÁ-THÀNH**; thiếu → `403`, không che |
| GET | `/v1/work-orders/{workOrderId}/cost-runs/{runId}/adjustments` | **P-GIÁ-THÀNH** | Plant của lệnh | — |  |

### 9.10 Nhập dữ liệu và audit (20)

| Method | Path | Quyền | Phạm vi | Header | Điều kiện, ngoại lệ |
|---|---|---|---|---|---|
| POST | `/v1/data-import/batches` | Theo loại dữ liệu | Theo loại dữ liệu, xem dưới bảng | So khớp | Phải gửi `multipart/form-data` |
| POST | `/v1/data-import/batches/{batchId}/commit` | Theo loại dữ liệu | Theo loại dữ liệu, xem dưới bảng | — | Chỉ **người tải lên**; người khác → `404`. `IMPORT_REVALIDATION_FAILED` |
| GET | `/v1/data-import/batches` | Theo loại dữ liệu | Theo loại dữ liệu, xem dưới bảng | So khớp |  |
| GET | `/v1/data-import/batches/{batchId}` | Theo loại dữ liệu | Theo loại dữ liệu, xem dưới bảng | — | Chỉ **người tải lên**; người khác → `404` |
| POST | `/v1/import-runs` | `DATA_IMPORT_EXECUTE` | Company (query) | — | Phải gửi `multipart/form-data` |
| POST | `/v1/import-runs/{runId}/validate` | `DATA_IMPORT_EXECUTE` | Company của lượt nhập | — |  |
| POST | `/v1/import-runs/{runId}/apply` | `DATA_IMPORT_EXECUTE` | Company của lượt nhập | — |  |
| POST | `/v1/import-runs/{runId}/cancel` | `DATA_IMPORT_EXECUTE` | Company của lượt nhập | — |  |
| GET | `/v1/import-runs` | `DATA_IMPORT_READ` | Company (query) | — |  |
| GET | `/v1/import-runs/{runId}` | `DATA_IMPORT_READ` | Company của lượt nhập | — |  |
| GET | `/v1/import-runs/{runId}/rows` | `DATA_IMPORT_READ` | Company của lượt nhập | — |  |
| POST | `/v1/import-profiles` | `DATA_IMPORT_EXECUTE` | Company (body) | — |  |
| GET | `/v1/import-profiles` | `DATA_IMPORT_READ` | Company (query) | — |  |
| GET | `/v1/import-profiles/{profileId}` | `DATA_IMPORT_READ` | Company của mẫu nhập (mẫu chung: Global) | — |  |
| PATCH | `/v1/import-profiles/{profileId}` | `DATA_IMPORT_EXECUTE` | Company của mẫu nhập (mẫu chung: Global) | — |  |
| GET | `/v1/import-targets` | `DATA_IMPORT_READ` | Company (query); không gửi `companyId` thì Global | — |  |
| GET | `/v1/import-targets/{type}/fields` | `DATA_IMPORT_READ` | Company (query); không gửi `companyId` thì Global | — |  |
| GET | `/v1/import-targets/{type}/template` | `DATA_IMPORT_READ` | Company (query); không gửi `companyId` thì Global | — |  |
| GET | `/v1/audit-logs` | `AUDIT_READ` | Global | — |  |
| GET | `/v1/audit-logs/{auditLogId}` | `AUDIT_READ` | Global | — |  |

**Cặp quyền theo loại dữ liệu nhập Excel** (cần đủ cả hai):

| Loại | Quyền | Phạm vi |
|---|---|---|
| `items` | `ITEM_READ` + `ITEM_MANAGE` | Plant |
| `so` | `SALES_ORDER_READ` + `SALES_ORDER_MANAGE` | Plant |
| `customers` | `CUSTOMER_READ` + `CUSTOMER_MANAGE` | Company |
| `suppliers` | `SUPPLIER_READ` + `SUPPLIER_MANAGE` | Company |
| `bom` | `BOM_READ` + `BOM_MANAGE` | Company |

# Đề nghị xác minh DELIVERY_UNMATCHED khi đóng lệnh sản xuất

**Phiên bản:** v1 · **Ngày soạn:** 21/11/2026 · **Loại:** FE_QUESTION — đề nghị điều tra và xác nhận, chưa giao task sửa code BE.  
**Bản ghi chính:** DEMO-COST-2111-A, ID `9ce36271-82f3-4239-bfc7-c2cb915f14ab`.  
**Trạng thái:** Chưa gửi ra ngoài; chưa kết luận lỗi BE. Khi gửi vào ngày khác, đổi ngày tên file tương ứng; nếu đã gửi rồi mới sửa, tăng phiên bản.

## §0 — Kết luận trong 3 dòng

- **Vấn đề:** Checklist của lệnh 1 ghế chỉ trượt `VALUATION / DELIVERY_UNMATCHED`, nhưng phần phân bổ cùng phiên bản nguồn trả một phần QC đạt, còn kho 1 và `deliveries: []`; cần BE chỉ ra dữ liệu giao hàng nào gây trượt.
- **Ảnh hưởng:** Chặn chốt giá thành và đóng lệnh thử trên môi trường demo GOVIET / NM-BINHDUONG; các bước sản xuất, nhập, QC và tính thử đã hoàn thành.
- **Mức ưu tiên:** **P1** — một luồng chốt giá thành không hoàn tất; không phải toàn bộ ERP ngừng hoạt động, chưa đủ bằng chứng khẳng định lỗi xử lý BE.

## §1 — Phạm vi

### Trong phạm vi

- Xác định chính xác điều kiện sinh `DELIVERY_UNMATCHED` cho lệnh nêu trên.
- Đối chiếu dữ liệu mà checklist định giá đọc với dữ liệu phân bổ của cùng lệnh và cùng phiên bản nguồn.
- Phân biệt ba khả năng: sai phạm vi chọn/ghép dữ liệu BE, dữ liệu nghiệp vụ chưa đối soát, hoặc FE gọi/hiển thị sai dữ liệu.
- Endpoint đang có, tính từ context path `/api`:
  - `GET /v1/work-orders/{id}/cost-checklist`.
  - `GET /v1/work-orders/{id}/production-costs?section=allocation&page=0&size=20`.
  - Khi cần đối chứng: `GET /v1/deliveries/related?plantId={plantId}&workOrderId={id}&page=0&size=20`.
- Chỉ kiểm tra điều kiện chốt; chưa thực hiện lại `POST /v1/work-orders/{id}/finalize-cost-and-close` trong đợt hỏi này.

### Ngoài phạm vi

- Không thay công thức giá thành, giá chuẩn vật tư, đơn giá nhân công hoặc quy tắc phân bổ.
- Không thêm endpoint/field, không mở quyền, không bỏ kiểm tra định giá để cho đóng lệnh.
- Không tự sửa dữ liệu kho, xóa/đảo chứng từ, ghép lại phiếu giao hoặc tạo thêm lệnh để che lỗi.
- Không yêu cầu chốt hồi tố giá vốn của DN-000001 bằng lệnh thử mới.
- Không xử lý nhãn tiến độ SO-000001, tồn an toàn MRP hoặc lệnh bàn LSX-0002 trong task này.

### Môi trường và mức độ xác minh

| Nội dung | Thông tin |
|---|---|
| Môi trường nghiệp vụ | Dev/demo, GOVIET / NM-BINHDUONG, tài khoản admin theo báo cáo chạy demo |
| FE URL | `http://localhost:3000` |
| Mốc mã nguồn FE lúc soạn | HEAD `170ca17`, có thay đổi cục bộ chưa commit; không khẳng định đây là toàn bộ phiên bản trình duyệt đã chạy |
| BE origin trong cấu hình FE hiện tại | `http://26.154.206.236:8080`; đọc từ cấu hình, chưa xác minh origin của tiến trình phục vụ đúng hai response được gửi |
| Phiên bản/build BE đang chạy | **Chưa có**; đề nghị BE xác nhận trước khi kết luận hoặc sửa |
| Thời điểm hai request | **Chưa có giờ request chính xác**; người dùng cung cấp hai Response ngày 21/11/2026 |
| Người phụ trách FE/BE | Chưa chỉ định tên; PO chuyển tài liệu này cho người phụ trách BE giá thành |

## §2 — Bằng chứng và cách tái hiện

### 2.1 Phân biệt dữ kiện với giả thuyết

**Đã có trong hai Response do người dùng cung cấp:** cùng WO ID, `workOrderVersion: 17`, `sourceVersion: cs1-1f183eaf454dd1b02660298a7580fdb1`, trạng thái `COMPLETED / BLOCKED`, chỉ cho phép `CALCULATE`. Checklist có 10 điều kiện đạt, một điều kiện định giá trượt do `DELIVERY_UNMATCHED`. Phân bổ trả đúng một phiếu nhập, một phần QC đạt, còn kho 1 ghế, giá trị 505916.666666 VND, không có dòng giao trong phần đó và không còn trang khác.

**Đã quan sát trong lần thao tác trước, chưa kèm payload lịch sử trong tài liệu này:** kho `TP-GHE-AN / KHO-TP` có tồn thực tế và khả dụng 0 trước khi phát hành lệnh thử; lệnh không liên kết đơn bán; màn hình phiếu giao liên quan chưa có dữ liệu. Không coi những quan sát này là bằng chứng truy vấn DB hoặc snapshot tồn lúc phát hành.

**Giả thuyết chưa xác nhận:** bộ định giá có thể lấy phiếu giao lịch sử cùng sản phẩm/kho, hoặc có liên kết delivery–lot–QC bị lệch. Không khẳng định DN-000001 gây lỗi và không khẳng định BE sai chỉ vì `deliveries: []` ở phần phân bổ.

### 2.2 ID bản ghi thật

| Đối tượng | Mã / ID |
|---|---|
| Company GOVIET | `53a70ebf-e249-49f4-8608-58222c7d7d89` |
| Plant NM-BINHDUONG | `18147311-562c-4070-9a3c-c3b64274d01e` |
| WO thử | `DEMO-COST-2111-A` / `9ce36271-82f3-4239-bfc7-c2cb915f14ab` |
| Sản phẩm | `TP-GHE-AN` / `2c9f6f8b-1a02-4c49-b467-ce055919573e` |
| Kho đầu ra | `KHO-TP` / `43d98db4-73e8-4189-aa91-5c15b93fa41f` |
| Phiếu nhập | `PR-DD4F284A` / `e71f392f-517e-4ad7-858d-0ee10649ecf7` |
| Quyết định QC | `24122452-41f1-4d31-a4db-131613255df4` |
| Lô đạt QC | `d848d1f7-f63b-4227-a0d5-1365df4abe1d`, mã theo báo cáo demo `DEMO-COST-2111-A-GHE-A1` |
| Lượt tính thử | `CST-64E39043` / `35e75991-bd83-4fe9-9f5e-0e1b52fb2805`, phiên bản 1 |
| Phiếu cấp vật tư | `MI-17A47BC5`; chưa có UUID trong bằng chứng được cung cấp |

Các timestamp từ dữ liệu nghiệp vụ, **không phải giờ gọi hai GET**:

```text
WO createdAt: 2026-11-21T06:47:45.557904Z (13:47:45.557904, Asia/Ho_Chi_Minh)
Receipt approvedAt: 2026-11-21T06:53:36.380370Z (13:53:36.380370, Asia/Ho_Chi_Minh)
```

### 2.3 Bộ bằng chứng hiện có và phần còn thiếu

| Mảnh bằng chứng | Hiện có / giới hạn |
|---|---|
| Request thật | Người dùng gửi Response sau khi mở các trang tương ứng; **chưa có bản sao Request URL, method và headers thực từ Network**. Mẫu GET dưới đây được dựng theo contract và mã nguồn FE, không trình bày là request wire đã chụp |
| Response thật | Hai nội dung do người dùng dán, đầy đủ ở 2.4 và 2.5; envelope `SUCCESS`; **HTTP status chưa được cung cấp**, không suy ra là 200 từ `SUCCESS` |
| X-Trace-Id | **Chưa có cho cả hai GET**. Không lấy trace của phát hành/nhập/QC/tính thử để thay thế |
| Môi trường và giờ | Có ngữ cảnh demo và ngày nhận Response; thiếu origin tiến trình/build BE được xác minh và giờ request chính xác |
| Record ID | Đủ các ID chính trong bảng 2.2; hai Response cùng WO/version/sourceVersion |

Do thiếu metadata, tài liệu này là **đề nghị điều tra/xác nhận**, chưa phải báo lỗi BE đã đủ chứng cứ. BE có thể bắt đầu bằng truy vấn đọc đúng ID; đề nghị trả trace và timestamp từ lần đối chứng của BE, ghi rõ đó là lần đối chứng mới, không gắn vào Response cũ.

### 2.4 Checklist — nội dung do người dùng cung cấp

**Mẫu gọi để BE đối chứng, không phải request đã chụp:** dùng origin BE đang được kiểm tra, có context `/api`, không gửi qua FE UI.

```http
GET /api/v1/work-orders/9ce36271-82f3-4239-bfc7-c2cb915f14ab/cost-checklist
Authorization: Bearer <tai-khoan-demo-du-quyen-khong-dinh-kem-token>
X-Plant-Id: 18147311-562c-4070-9a3c-c3b64274d01e

Body: không có
```

**Response:** giữ nguyên trường và giá trị người dùng cung cấp; chỉ chuẩn hóa thụt dòng/bỏ escape của chat. HTTP status và trace chưa có.

```json
{
  "code": "SUCCESS",
  "result": {
    "workOrderId": "9ce36271-82f3-4239-bfc7-c2cb915f14ab",
    "workOrderNo": "DEMO-COST-2111-A",
    "status": "COMPLETED",
    "workOrderVersion": 17,
    "readiness": "BLOCKED",
    "moneyVisible": true,
    "allowedActions": ["CALCULATE"],
    "quantities": {
      "plannedQuantity": 1.000000,
      "finalGoodQuantity": 1.000000,
      "productionScrapQuantity": 0.000000,
      "historicalReworkQuantity": 0.000000,
      "shortfallQuantity": 0.000000,
      "approvedReceiptQuantity": 1.000000,
      "qcAcceptedQuantity": 1.000000,
      "qcRejectedQuantity": 0.000000,
      "qcPendingQuantity": 0.000000
    },
    "checks": [
      {"code": "STATE", "ok": true, "reasonCodes": [], "source": null},
      {"code": "OPERATIONS", "ok": true, "reasonCodes": [], "source": null},
      {"code": "ISSUES", "ok": true, "reasonCodes": [], "source": null},
      {"code": "MATERIAL", "ok": true, "reasonCodes": [], "source": null},
      {"code": "RESERVATIONS", "ok": true, "reasonCodes": [], "source": null},
      {"code": "RECEIPTS", "ok": true, "reasonCodes": [], "source": null},
      {"code": "QC", "ok": true, "reasonCodes": [], "source": null},
      {"code": "BASELINE", "ok": true, "reasonCodes": [], "source": null},
      {"code": "COST", "ok": true, "reasonCodes": [], "source": null},
      {
        "code": "VALUATION",
        "ok": false,
        "reasonCodes": ["DELIVERY_UNMATCHED"],
        "source": {
          "type": "WORK_ORDER",
          "id": "9ce36271-82f3-4239-bfc7-c2cb915f14ab",
          "code": null
        }
      },
      {"code": "PREVIEW", "ok": true, "reasonCodes": [], "source": null}
    ],
    "sourceVersion": "cs1-1f183eaf454dd1b02660298a7580fdb1",
    "cost": {
      "planned": {
        "material": 502000.000000,
        "labor": 39291.666667,
        "overhead": 16847.222222,
        "total": 558138.888889
      },
      "actual": {
        "material": 502000.000000,
        "labor": 2833.333333,
        "overhead": 1083.333333,
        "total": 505916.666666
      },
      "variance": -52222.222223,
      "latestRunId": "35e75991-bd83-4fe9-9f5e-0e1b52fb2805",
      "latestRunVersion": 1
    },
    "closed": null
  },
  "message": "OK"
}
```

Mong đợi: BE xác định được dữ liệu/điều kiện cụ thể gây `DELIVERY_UNMATCHED`; nếu phạm vi đối soát thực sự hợp lệ thì mục định giá phải đạt, còn nếu dữ liệu lệch thì chỉ ra đúng nguồn bị lệch.  
Thực tế: chỉ có `source: WORK_ORDER` trỏ về lệnh thử; chưa có ID phiếu giao/dòng giao khiến điều kiện trượt.

### 2.5 Phân bổ — nội dung do người dùng cung cấp

**Mẫu gọi để BE đối chứng, không phải request đã chụp:**

```http
GET /api/v1/work-orders/9ce36271-82f3-4239-bfc7-c2cb915f14ab/production-costs?section=allocation&page=0&size=20
Authorization: Bearer <tai-khoan-demo-du-quyen-khong-dinh-kem-token>
X-Plant-Id: 18147311-562c-4070-9a3c-c3b64274d01e

Body: không có
```

**Response:** giữ nguyên trường và giá trị; chỉ chuẩn hóa cách trình bày. HTTP status và trace chưa có.

```json
{
  "code": "SUCCESS",
  "result": {
    "workOrderId": "9ce36271-82f3-4239-bfc7-c2cb915f14ab",
    "workOrderNo": "DEMO-COST-2111-A",
    "companyId": "53a70ebf-e249-49f4-8608-58222c7d7d89",
    "plantId": "18147311-562c-4070-9a3c-c3b64274d01e",
    "productItemId": "2c9f6f8b-1a02-4c49-b467-ce055919573e",
    "productItemCode": "TP-GHE-AN",
    "productItemName": "Ghế ăn gỗ cao su",
    "outputUom": "CAI",
    "status": "COMPLETED",
    "workOrderVersion": 17,
    "createdAt": "2026-11-21T06:47:45.557904Z",
    "timeZone": "Asia/Ho_Chi_Minh",
    "readiness": "BLOCKED",
    "moneyVisible": true,
    "sourceVersion": "cs1-1f183eaf454dd1b02660298a7580fdb1",
    "allowedActions": ["CALCULATE"],
    "section": "ALLOCATION",
    "data": {
      "content": [
        {
          "receiptId": "e71f392f-517e-4ad7-858d-0ee10649ecf7",
          "receiptCode": "PR-DD4F284A",
          "warehouseId": "43d98db4-73e8-4189-aa91-5c15b93fa41f",
          "approvedAt": "2026-11-21T06:53:36.380370Z",
          "quantity": 1.000000,
          "amount": 505916.666666,
          "parts": [
            {
              "quality": "ACCEPTED",
              "decisionId": "24122452-41f1-4d31-a4db-131613255df4",
              "lotId": "d848d1f7-f63b-4227-a0d5-1365df4abe1d",
              "quantity": 1.000000,
              "amount": 505916.666666,
              "remainingQuantity": 1.000000,
              "remainingValue": 505916.666666,
              "deliveries": []
            }
          ]
        }
      ],
      "page": 0,
      "size": 20,
      "totalElements": 1,
      "totalPages": 1,
      "first": true,
      "last": true
    },
    "closed": null
  },
  "message": "OK"
}
```

Mong đợi: dữ liệu giao hàng được bộ định giá kiểm tra phải giải thích được trong quan hệ với phần nhập/QC này; nếu có giao ngoài phạm vi thì BE chỉ ra ID và quy tắc đưa vào.  
Thực tế: phần phân bổ đầy đủ một trang chỉ có 1 ghế còn kho, `deliveries: []`, trong khi checklist cùng phiên bản nguồn báo `DELIVERY_UNMATCHED`.

### 2.6 Các bước BE kiểm tra trên đúng dữ liệu

1. Xác nhận build/commit BE, DB/môi trường chứa WO; đọc lại hai GET trên với tài khoản đủ quyền. Ghi URL thực, HTTP status, timestamp, X-Trace-Id và body response của mỗi lần gọi. Nếu phiên bản nguồn đổi, ghi rõ thay đổi rồi lấy lại cặp đối chứng; không ghép kết quả khác nguồn như cùng một snapshot.
2. Đọc snapshot/cơ sở lúc phát hành: thời điểm phát hành thực, kho đầu ra, tồn được bộ định giá sử dụng. Phân biệt tồn thực tế, tồn giữ, HOLD và các lô số lượng 0; không chỉ xem tổng khả dụng hiện tại.
3. Tại nhánh sinh `DELIVERY_UNMATCHED`, ghi **các dòng giao thực sự được xét**: deliveryId/code, deliveryLineId, trạng thái, company/plant, item, kho, lot, số lượng và postedAt. Nếu danh sách rỗng, chỉ ra nhánh nào vẫn phát mã này; không giả định luôn phải có deliveryId.
4. Với từng dòng bị trượt, chỉ ra phép ghép đến receipt/QC/lot: ID được dùng, khóa ghép, lượng giao, lượng QC được phân bổ và lượng còn thiếu. Nêu vì sao không khớp: sai nguồn, sai lô, thiếu liên kết, sai phạm vi thời gian hay quy tắc khác.
5. So sánh tập dòng giao của bộ kiểm tra với `parts[].deliveries` trong phân bổ và endpoint related-deliveries. Nếu các tập khác nhau có chủ đích, giải thích quy tắc; nếu không có chủ đích, ghi chênh lệch cụ thể trước khi đề xuất sửa.
6. Kiểm riêng lịch sử cùng sản phẩm/kho trước phát hành, đặc biệt DN-000001 nếu nó thực sự xuất hiện trong tập dữ liệu ở bước 3. DN-000001 đã giao ngày 20/11, lệnh thử tạo ngày 21/11; không được suy ra DN này là nguyên nhân nếu chưa thấy nó được chọn. Lệnh MRP cũ `2220b2a9-232a-47b0-a243-450369aa0521` / MRP-02ABE85D96FD là bản ghi khác, không dùng làm bằng chứng thay lệnh thử.
7. Trả kết luận theo một trong các nhóm: **BE chọn/ghép sai**, **dữ liệu nghiệp vụ không hợp lệ**, **giới hạn contract hiện hành**, **FE gửi sai ngữ cảnh**, hoặc **chưa đủ bằng chứng**. Kèm dữ kiện dẫn đến kết luận, không chỉ trả “đã sửa”.

## §3 — Đầu ra mong đợi

### Cần BE điều tra và trả kết quả — không phải giao triển khai code

| ID | Đầu ra kiểm được | Nguồn kiểm tra | Chặn gì? |
|---|---|---|---|
| I1 | Xác định được build/DB và tái hiện đúng WO; cung cấp cặp GET, trace và timestamp mới | Checklist + allocation | Chặn kết luận nguyên nhân |
| I2 | Liệt kê được tập dòng giao gây trượt, hoặc chỉ ra nhánh lỗi khi tập rỗng; có khóa ghép và lượng đối chiếu | Nhánh DELIVERY_UNMATCHED | Chặn chọn cách xử lý |
| I3 | Giải thích được vì sao cùng nguồn có allocation deliveries rỗng nhưng valuation không đạt | Cùng WO/version/sourceVersion | Chặn nghiệm thu chốt giá thành |
| I4 | Phân loại nguyên nhân và nêu xử lý tối thiểu, ảnh hưởng dữ liệu cũ, có cần FE thay đổi không | Kết quả điều tra | Chặn bước tiếp theo của demo |

**Cần BE code trong bản hỏi này: không có.** Nếu I1–I4 chứng minh lỗi, BE nêu vị trí/phạm vi sửa đề xuất và bằng chứng đối chứng; hai bên chốt task sửa riêng, không tự đổi công thức/guard/response hiện có. Nếu lỗi dữ liệu, đề xuất cách khôi phục có kiểm soát và tác động lên chứng từ đã ghi sổ trước khi thực hiện. Không tự chạy SQL cập nhật/xóa dữ liệu vì tài liệu này.

**Đề xuất kiểm thử sau khi nguyên nhân được xác nhận:**

| Ca | Đầu vào | Kết quả kiểm được |
|---|---|---|
| A | Lệnh đủ điều kiện, pool hợp lệ, QC đạt 1, còn kho 1, không có giao | Không phát DELIVERY_UNMATCHED chỉ vì không có giao; các điều kiện khác đủ thì checklist READY và cho phép finalize theo contract |
| B | Có giao đúng lô QC của chính lệnh | Tổng phần còn kho và phần giao khớp tổng QC/giá trị, checklist phản ánh đúng kết quả đối soát |
| C | Có giao thực sự không ghép được nguồn trong phạm vi hợp lệ | Vẫn chặn định giá; có bằng chứng chỉ ra dòng gây lỗi, không tự phân bổ giá trị sang lô khác |
| D | Kho có lịch sử giao cũ trước phát hành, số lượng mở đầu theo snapshot đã về 0 | Kết quả theo quy tắc D3 được BE xác nhận ở §5; không ngầm mở rộng phạm vi lịch sử mà không giải thích |

Không đề xuất field hoặc endpoint mới trong tài liệu này. Không thay số tiền: hiện vật tư 502000.000000 + nhân công 2833.333333 + chi phí chung 1083.333333 = **505916.666666**; một ghế còn kho mang đúng giá trị đó trong Response phân bổ.

## §4 — Hợp đồng lỗi và hành vi FE cần giữ

| Tình huống | HTTP | Code / trạng thái | FE hiển thị / xử lý |
|---|---|---|---|
| Đọc checklist thành công nhưng chưa đủ điều kiện | Theo contract GET: 200; hai Response cũ chưa có HTTP chứng minh | `SUCCESS`, readiness `BLOCKED`, check VALUATION false, reason DELIVERY_UNMATCHED | Hiện lý do, không cho chốt khi allowedActions chỉ CALCULATE |
| Chốt với nguồn định giá chưa đối soát | 409 theo contract GĐ11; **chưa gọi lại trong ca này** | `VALUATION_UNRECONCILED`; chi tiết theo errors[] mà BE xác nhận | Giữ dữ liệu người dùng, đọc lại checklist, không ép thành READY |
| Nguồn thay đổi sau tính thử | 409 theo contract | `COST_SOURCE_STALE` | Nạp lại dữ liệu và yêu cầu dùng lượt tính hiện hành; không tự chốt lại |
| Sau sửa/đối soát, đủ mọi điều kiện | Theo contract GET/command, xác minh khi nghiệm thu | Checklist READY, có FINALIZE/FINALIZE_CLOSE theo contract; sau lệnh chốt thành công CLOSED/FINALIZED | FE chỉ mở thao tác đúng quyền, đúng nguồn/phiên bản và xác nhận người dùng |

Envelope giữ nguyên chuẩn hiện có. `DELIVERY_UNMATCHED` hiện là **reason code của check**, không phải envelope code trong hai GET. Chưa có response lỗi của lệnh finalize trên lệnh thử này nên không dựng một ví dụ lỗi thành bằng chứng thật.

## §5 — Cần BE xác nhận

**Các mục dưới đây KHÔNG cần code, chỉ cần trả lời từng số.** Nếu câu trả lời là “không”, nêu quy tắc thực tế và ID/bằng chứng liên quan. Không gộp trả lời chung.

1. **Lệnh hợp lệ có thể đóng khi toàn bộ QC đạt vẫn còn trong kho, chưa giao hàng không?** FE nghiêng về **có**, vì GĐ11 có phân bổ phần còn kho và không đặt giao hàng là điều kiện bắt buộc. **Chặn nghiệm thu demo; không chặn FE sửa nhãn.**
2. **DELIVERY_UNMATCHED ở ca này có do ít nhất một dòng giao cụ thể không ghép được phần QC không?** FE nghiêng về **có theo tên mã**; nếu đúng, trả các ID ở I2; nếu không, chỉ rõ nhánh khác phát mã. **Chặn xác định nguyên nhân; không chặn FE code độc lập.**
3. **Phiếu giao hoàn toàn trước thời điểm phát hành được loại khỏi phép ghép giao với phần QC của lệnh mới khi snapshot mở đầu đã bằng 0 không?** FE nghiêng về **có**, theo diễn giải D3 “tồn = 0 lúc phát hành và sau đó chỉ có phiếu của chính lệnh”; nếu không, xác nhận rõ giới hạn tái sử dụng cùng kho/sản phẩm. **Chặn chọn fixture/demo tiếp theo.**
4. **Checklist và allocation cùng sourceVersion có dùng chung kết quả đối chiếu nguồn giao không?** FE nghiêng về **có**, để hai màn hình giải thích cùng quyết định; nếu không, nêu phạm vi từng phép đọc. **Chặn giải thích chênh lệch; không chặn FE nhãn.**
5. **Ca này có cần FE đổi request/headers/query hiện hành không?** FE nghiêng về **không** dựa trên cùng WO/version/sourceVersion và Plant của Response; request thực vẫn cần xác minh. Nếu có, chỉ ra chính xác trường và giá trị sai cần sửa. **Chặn thay đổi FE cho nguyên nhân này.**
6. **Build BE chứa logic GĐ11 hiện hành đã được triển khai trên DB chứa WO này chưa?** FE chưa có dữ kiện để chọn có/không; ưu tiên **xác minh trước khi sửa**, không coi file contract là bằng chứng deployment. **Chặn kết luận lỗi trên bản mới nhất.**

## §6 — FE đã tự kiểm tra và phần FE còn phải làm

### Đã kiểm tra tĩnh trong mã nguồn FE và từ payload

| Hạng mục | Kết quả thực sự đã kiểm |
|---|---|
| Gọi checklist | Dùng WO ID trên URL, GET, không gửi body hoặc tập phiếu giao để FE tự quyết định định giá |
| Gọi allocation | Dùng cùng WO ID, section/page/size; nhận `data.content` theo response, không tự sinh DELIVERY_UNMATCHED |
| Scope | Helper đọc gửi X-Plant-Id từ scope; chưa có capture headers thực của hai lần gọi để xác minh toàn bộ dây truyền |
| Cache | Khóa truy vấn có scope và WO ID; view thêm run/section/page. Đây là kiểm tra code, chưa chứng minh không có cache sai trong mọi runtime |
| Đối chiếu payload | Hai response cùng WO/version17/sourceVersion; allocation trả đúng Company/Plant/sản phẩm; không thấy lệch ID từ nội dung được gửi |
| Nút chốt | FE yêu cầu quyền đóng và allowedActions có FINALIZE/FINALIZE_CLOSE, kiểm lượt tính và phiên bản; command còn kiểm COMPLETED/READY. Với chỉ CALCULATE, không mở nút chốt là đúng |
| Thông báo bị mơ hồ | Đã xác nhận FE thiếu bản dịch DELIVERY_UNMATCHED nên hiện “Chưa xác định”; đã bổ sung VI/EN: “Chưa đối chiếu được phiếu giao hàng với nguồn thành phẩm” / “Delivery cannot be matched to its finished goods source” |
| Giới hạn của sửa FE | Chỉ sửa cách diễn đạt, không sửa readiness/allowedActions, liên kết giao–QC hoặc mở khóa đóng lệnh |

**Frontend có việc cần kiểm tra, nhưng chưa có bằng chứng frontend tạo ra lỗi định giá này.** Không coi “backend trả BLOCKED” là bằng chứng toàn bộ dữ liệu trước đó chắc chắn được FE nhập đúng; vì vậy BE vẫn cần kiểm record/source liên quan ở §2.6.

### FE còn phải kiểm tra khi có kết quả BE

1. Lưu lại Request URL/method, X-Plant-Id thực, HTTP status, X-Trace-Id và thời điểm của hai GET; che Authorization/token. Không ghép trace của giao dịch khác vào ca này.
2. Nạp bản FE có bản dịch mới, xác nhận UI hiển thị DELIVERY_UNMATCHED bằng lời dễ hiểu, không còn “Chưa xác định”; xác nhận đúng WO/Plant và không chọn nhầm snapshot run cũ.
3. Sau kết quả/sửa BE, đọc lại checklist và allocation cùng nguồn. Nếu BE đã trả READY và cho finalize mà UI vẫn chặn, kiểm tiếp quyền, lượt tính được chọn, phiên bản và form FE để xác định blocker cụ thể; không kết luận chỉ từ màu nút.
4. Khi đủ điều kiện và được phép chạy nghiệm thu, FE chốt bằng endpoint đúng contract, đọc lại WO CLOSED và cost run FINALIZED; kiểm bút toán giá trị không làm đổi số lượng. Không báo demo hoàn tất chỉ vì bản dịch đã sửa.

Không có thay đổi công thức/khóa đóng/cache trong đợt soạn này. Không chạy test/browser/API mới chỉ để dựng bằng chứng còn thiếu. Kiểm thử số tiền, JSON và tính nhất quán nội dung của tài liệu là kiểm tra tài liệu, không thay nghiệm thu live.

## §7 — Tham chiếu và cách BE trả lời

- **BE_RESPONSE_GD_11_2026-10-27.md**, §1 D3: quy định pool thành phẩm–kho cô lập, tồn 0 lúc phát hành và giới hạn nguồn sau phát hành. Nội dung liên quan đã diễn giải trong tài liệu này, không yêu cầu BE mở repo FE.
- **BE_RESPONSE_GD_11_2026-10-27.md**, §2/§4/§6: checklist, phân bổ, lỗi định giá và lệnh chốt nguyên tử. Dùng phân biệt reason code của GET với envelope code của command.
- **Hai Response do PO cung cấp ngày 21/11/2026:** đã chép đầy đủ tại §2.4–2.5, là bằng chứng chính của cùng WO/sourceVersion; không có headers/trace đính kèm.
- **OMNIPLANT_DEMO_GOVIET_RUN_2026-11-20.md:** báo cáo thao tác nội bộ FE ngày 20–21/11; các dữ kiện cần cho BE đã đưa vào §1–§2, không bắt BE truy cập file này.

Đề nghị BE trả một bản có: build/DB/thời điểm đối chứng; bảng dòng giao/khóa ghép gây lỗi; kết luận I1–I4; đáp án Q1–Q6; cách xử lý đề xuất; test đã chạy và giới hạn. Nếu kết luận dữ liệu lỗi, nêu bản ghi và quy tắc vi phạm; nếu kết luận FE sai, nêu request/field sai; nếu kết luận BE sai, tách đề xuất sửa khỏi kết quả đã triển khai và bằng chứng đã nghiệm thu. Không yêu cầu thay response API chỉ để đính kèm kết quả điều tra này.

### Rà soát trước khi chuyển cho BE

- Đủ §0–§7, P1, trong/ngoài phạm vi, ID đúng lệnh thử; JSON ở dạng copy được, không có token/mật khẩu.
- Hai payload cùng version/sourceVersion, lượng và tiền khớp; lệnh cũ không được dùng thay record thử.
- Thiếu request wire, HTTP status, X-Trace-Id, giờ request và build BE đã được nêu rõ; **chưa đủ bộ chứng cứ cho FE_DEFECT**.
- Không có yêu cầu BE code hiện tại, field mới hoặc endpoint mới. Giả thuyết lịch sử cùng kho chưa được ghi thành nguyên nhân đã xác minh.
- Có phần FE đã kiểm và cần kiểm; câu hỏi đóng tách riêng; tiêu chí trả lời kiểm được; tin nhắn 4 dòng đi kèm được lưu riêng.
- Ngày gửi và việc đã gửi chưa cần PO xác nhận khi thực sự chuyển tài liệu; tài liệu tạo tại máy không đồng nghĩa đã gửi.

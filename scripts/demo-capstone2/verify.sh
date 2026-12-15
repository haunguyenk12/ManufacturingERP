#!/usr/bin/env bash
# verify.sh — chạy TRỌN luồng nghiệm thu của tài liệu (§11 PF-10..PF-14 + §12 smoke test
# end-to-end 9 bước) trên bộ dữ liệu GOVIET vừa seed (DS-1).
#
# Gợi ý: tạo một đơn bán TP-BAN-AN (Bàn ăn, không có tồn) rồi CONFIRM, truyền số đơn qua SALES_ORDER_NO.
# Cách an toàn: backup-db.sh trước, chạy verify.sh, rồi restore-db.sh để quay về bộ dữ liệu sạch.
#
# 🔴 Bạn phải tự tạo một đơn hàng CONFIRMED trước (đừng dùng DB-0001 của seed), rồi truyền số đơn hàng qua SALES_ORDER_NO. Script tự tra
#    salesOrderId/lineId từ đó, không đọc từ manifest.
#
# 🔴 SCRIPT NÀY GHI DỮ LIỆU VÀ KHÔNG ĐẢO NGƯỢC ĐƯỢC.
#    Nó tạo Planning Run, Work Order, phiếu xuất, phiếu ghi sản lượng, phiếu nhập kho và phán
#    quyết QC cho chính đơn hàng bạn chỉ định — tiêu mất đúng câu chuyện mà người trình bày định
#    diễn trực tiếp (§9: "Không seed Planning Run trước"). Đừng chạy lên đơn hàng bạn định dùng
#    để trình diễn thật.
#
#    Vì vậy quy trình đúng là HAI LƯỢT:
#      lượt 1 (nghiệm thu):  seed.sh -> tự tạo 1 đơn hàng thử -> verify.sh -> đọc PF-10..PF-14
#      xoá sạch:             docker compose down -v && docker compose up -d, khởi động lại backend
#      lượt 2 (bàn giao):    seed.sh -> tự tạo đơn hàng THẬT (không đụng bằng verify.sh)
#
#    Script bắt buộc phải có ALLOW_DESTRUCTIVE=1 để không ai chạy nhầm lên môi trường demo.
#
# Cách dùng:
#   ALLOW_DESTRUCTIVE=1 ADMIN_PASSWORD=... SALES_ORDER_NO=SO-TEST-001 \
#       ./scripts/demo-capstone2/verify.sh

set -euo pipefail

[ "${ALLOW_DESTRUCTIVE:-0}" = "1" ] || {
    echo "TU CHOI CHAY: script nay ghi du lieu khong dao nguoc duoc." >&2
    echo "Chi chay tren co so du lieu dung-mot-lan, va dat ALLOW_DESTRUCTIVE=1." >&2
    exit 1
}

BASE_URL="${BASE_URL:-http://localhost:8080/api}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:?Dat bien ADMIN_PASSWORD}"
SALES_ORDER_NO="${SALES_ORDER_NO:?Dat bien SALES_ORDER_NO = so don hang CONFIRMED ban da tu tao}"

DEMO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$DEMO_DIR/../.." && pwd)"
MANIFEST="${MANIFEST:-$REPO_ROOT/demo-capstone2-en-ids.json}"
EVIDENCE="${EVIDENCE:-$REPO_ROOT/demo-capstone2-en-preflight.json}"

BODY_TMP="$(mktemp)"
trap 'rm -f "$BODY_TMP"' EXIT

. "$REPO_ROOT/scripts/demo/lib/common.sh"
. "$DEMO_DIR/catalogue.sh"

PY=python
command -v "$PY" >/dev/null 2>&1 || PY=python3

[ -f "$MANIFEST" ] || die "không thấy $MANIFEST — chạy seed.sh trước"

# mid KEY.PATH — đọc một id từ manifest do seed.sh ghi ra.
mid() { "$PY" -c "
import json,sys,io,functools
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
d = json.load(open(sys.argv[1], encoding='utf-8'))
print(functools.reduce(lambda n,k: n[k], sys.argv[2].split('.'), d))
" "$MANIFEST" "$1"; }

CO=$(mid company.id)
PLANT=$(mid plant.id)
WH_FG_ID=$(mid "warehouses.$WH_FG")
WH_WIP_ID=$(mid "warehouses.$WH_WIP")
WH_RM_ID=$(mid "warehouses.$WH_RM")

log "Đăng nhập $ADMIN_USERNAME"
TOKEN=$(curl -sS -X POST "$BASE_URL/auth/v1/login" -H "Content-Type: application/json; charset=utf-8" \
    -d "{\"username\":\"$ADMIN_USERNAME\",\"password\":\"$ADMIN_PASSWORD\"}" | rid accessToken)
[ -n "$TOKEN" ] || die "đăng nhập thất bại"

# Sales Order không còn do seed.sh tạo — tra theo SALES_ORDER_NO mà bạn đã tự tạo tay.
# search khớp orderNo; lọc thêm đúng plant để không vô tình bắt nhầm đơn hàng trùng số ở nhà máy khác.
SO_LIST=$(call GET "/sales-orders/v1?companyId=$CO&plantId=$PLANT&search=$SALES_ORDER_NO&page=0&size=20")
SO=$(echo "$SO_LIST" | extract "next((o['salesOrderId'] for o in d['result']['content'] if o['orderNo']=='$SALES_ORDER_NO'), '')")
[ -n "$SO" ] || die "không tìm thấy đơn hàng '$SALES_ORDER_NO' ở nhà máy $PLANT_CODE — tạo nó (và CONFIRM) trước khi chạy verify.sh"
SO_DETAIL=$(call GET "/sales-orders/v1/$SO")
[ "$(echo "$SO_DETAIL" | rid status)" = "CONFIRMED" ] \
    || die "đơn hàng '$SALES_ORDER_NO' chưa CONFIRMED — verify.sh cần đơn đã xác nhận để có PlanningDemand"
SO_LINE=$(echo "$SO_DETAIL" | extract "d['result']['lines'][0]['salesOrderLineId']")
ORD=$(echo "$SO_DETAIL" | extract "'%g' % float(d['result']['lines'][0]['orderedQuantity'])")
[ "$(echo "$SO_DETAIL" | extract "d['result']['lines'][0]['itemId']")" = "$(mid items.FG-DINING-TABLE)" ] \
    || die "dòng đầu của '$SALES_ORDER_NO' phải là FG-DINING-TABLE (số kỳ vọng bên dưới tính theo định mức Dining Table)"
info "dùng đơn hàng $SALES_ORDER_NO ($SO), dòng $SO_LINE, $ORD Bàn ăn"

PF_FAILED=0
pf() {
    if [ "$3" = "$4" ]; then info "$1 PASS — $2"
    else warn "$1 FAIL — $2 (nhận '$3', cần '$4')"; PF_FAILED=$((PF_FAILED + 1)); fi
}

################################################################################
# §15 + PF-10: chạy Planning cho $SALES_ORDER_NO
################################################################################
stage_banner "A. Chạy Planning (PF-10, PF-11, PF-12)"

DEMAND=$(call GET "/v1/planning/demands?companyId=$CO&plantId=$PLANT&status=OPEN&page=0&size=100" \
    | extract "next(x['planningDemandId'] for x in d['result']['content'] if x['referenceId']=='$SO_LINE')")
info "dòng nhu cầu: $DEMAND"

# demandWarehouseId = kho thành phẩm (§15). Nhu cầu cấp 0 lấy kho này; các cấp dưới do chính
# sách DEC-03 (defaultSupply của từng vật tư) quyết định — đó là lý do mọi vật tư phải có thiết lập vật tư-kho.
RUN=$(call POST /v1/planning-runs \
    "{\"companyId\":\"$CO\",\"plantId\":\"$PLANT\",\"demandWarehouseId\":\"$WH_FG_ID\",\"horizonStartDate\":\"$(d_today)\",\"horizonEndDate\":\"$(d_plus 90)\",\"demandLineIds\":[\"$DEMAND\"]}" \
    -H "Idempotency-Key: $NS-VERIFY-RUN")
RUN_ID=$(echo "$RUN" | rid mrpRunId)
RUN_CODE=$(echo "$RUN" | rid code)
info "$RUN_CODE"

pf PF-10 "lượt chạy hoàn tất" "$(echo "$RUN" | rid status)" "COMPLETED"
pf PF-10 "blockedProposals = 0" "$(echo "$RUN" | rid blockedProposals)" "0"
pf PF-10 "plannedWorkOrders = 1" "$(echo "$RUN" | rid plannedWorkOrders)" "1"
# Không khẳng định số đề xuất mua: Thùng carton cố ý nằm dưới tồn an toàn sau seed (để Dashboard có
# cảnh báo), nên MRP thường sinh thêm một đề xuất BUY cho nó — đó là hành vi đúng.
info "đề xuất mua: $(echo "$RUN" | rid plannedPurchaseRecommendations) (vật tư dưới tồn an toàn)"

REQS=$(call GET "/v1/planning-runs/$RUN_ID/requirements?page=0&size=200")
pf PF-11 "không dòng nhu cầu nào BOM_MISSING/INVALID" \
    "$(echo "$REQS" | extract "sum(1 for r in d['result']['content'] if r['requirementStatus'] in ('BOM_MISSING','INVALID'))")" "0"
pf PF-11 "mọi dòng nhu cầu đều phân giải được kho" \
    "$(echo "$REQS" | extract "sum(1 for r in d['result']['content'] if not r.get('warehouseId'))")" "0"
pf PF-04 "mọi dòng nhu cầu dùng settingSource = ITEM_WAREHOUSE" \
    "$(echo "$REQS" | extract "sum(1 for r in d['result']['content'] if r.get('settingSource')!='ITEM_WAREHOUSE')")" "0"
# Bàn ăn không có tồn, nhưng LSX-0002 của seed (5 bàn, đã báo 2) là cung đang mở mà MRP trừ đi —
# nên net = gross - phần cung đó. Đơn thử phải lớn hơn 5 bàn thì mới còn nhu cầu ròng để sản xuất.
LVL0=$(echo "$REQS" | extract "next('%g %g' % (float(r['grossRequiredQuantity']), float(r['netRequiredQuantity'])) for r in d['result']['content'] if r['requirementLevel']==0)")
NET="${LVL0#* }"
pf PF-11 "nhu cầu cấp 0: gross = $ORD" "${LVL0%% *}" "$ORD"
pf PF-11 "nhu cầu cấp 0: net > 0 (đơn thử phải lớn hơn 5 bàn)" "$(num "'yes' if $NET > 0 else 'no'")" "yes"
info "nhu cầu ròng: $NET bàn (gross $ORD trừ cung đang mở của WO-0002)"
pf PF-11 "dòng cấp dưới chưa COVERED chỉ có thể là vật tư mua (BUY)" \
    "$(echo "$REQS" | extract "sum(1 for r in d['result']['content'] if r['requirementLevel']>0 and r['requirementStatus']!='COVERED' and r.get('supplyType','BUY')!='BUY')")" "0"

SUGG=$(call GET "/v1/planning-runs/$RUN_ID/suggestions?page=0&size=100")
# Chỉ xét đề xuất SẢN XUẤT; đề xuất BUY (nếu có) là cho vật tư dưới tồn an toàn.
MAKE_SEL="[s for s in d['result']['content'] if s['supplyType']=='MAKE']"
pf PF-12 "đúng 1 đề xuất MAKE" "$(echo "$SUGG" | extract "len($MAKE_SEL)")" "1"
pf PF-12 "đề xuất MAKE ở trạng thái ngoại lệ READY" "$(echo "$SUGG" | extract "$MAKE_SEL[0]['exceptionState']")" "READY"
pf PF-12 "đề xuất MAKE có kho đầu ra" \
    "$(echo "$SUGG" | extract "'yes' if $MAKE_SEL[0].get('outputWarehouseId') else 'no'")" "yes"
info "thông điệp của đề xuất MAKE: $(echo "$SUGG" | extract "','.join($MAKE_SEL[0]['messages']) or '-'")"

################################################################################
# PF-13 + PF-14: duyệt đề xuất, chuyển thành lệnh sản xuất, giữ chỗ vật tư
################################################################################
stage_banner "B. Đề xuất -> Lệnh sản xuất -> Giữ chỗ (PF-13, PF-14)"

SUGG_ID=$(echo "$SUGG" | extract "$MAKE_SEL[0]['supplySuggestionId']")

call POST "/v1/supply-suggestions/$SUGG_ID/approve" \
    '{"decisionNote":"Duyệt đề xuất sản xuất cho '"$SALES_ORDER_NO"'"}' >/dev/null
info "đề xuất -> APPROVED"

WO_NO="WO-VERIFY-$(date -u +%H%M%S)"
WO=$(call POST "/v1/supply-suggestions/$SUGG_ID/convert-to-work-order" \
    "{\"workOrderNo\":\"$WO_NO\",\"outputWarehouseId\":\"$WH_FG_ID\",\"notes\":\"Sinh từ $RUN_CODE cho $SALES_ORDER_NO\"}" \
    | rid convertedWorkOrderId)
info "lệnh sản xuất: $WO_NO ($WO)"

WO_JSON=$(call GET "/v1/work-orders/$WO")
pf PF-13 "thêm đúng một lệnh sản xuất (ngoài các lệnh của seed)" \
    "$(call GET "/v1/plants/$PLANT/work-orders?page=0&size=50" | extract "d['result']['totalElements']")" \
    "$(( $(echo "$WO_ROWS" | sed '/^[[:space:]]*$/d' | wc -l) + 1 ))"
pf PF-13 "số lượng kế hoạch = $NET" \
    "$(echo "$WO_JSON" | extract "'%g' % float(d['result']['plannedQuantity'])")" "$NET"
pf PF-13 "ảnh chụp quy trình công nghệ không rỗng" \
    "$(echo "$WO_JSON" | extract "d['result'].get('sourceRoutingCode') or 'NULL'")" "RT-DINING-TABLE"

# reserveAutomatically phân giải theo PHẠM VI NHÀ MÁY chứ không theo kho đầu ra của lệnh sản xuất
# — nên vật tư nằm ở KHO-BTP/KHO-NVL vẫn được giữ chỗ dù lệnh sản xuất xuất hàng ra KHO-TP.
wo_cmd "$WO" reserve >/dev/null
READY=$(call GET "/v1/work-orders/$WO/material-readiness")
pf PF-14 "reservedPercent = 100" \
    "$(echo "$READY" | extract "'%g' % float(d['result']['reservedPercent'])")" "100"
pf PF-14 "shortageLineCount = 0" \
    "$(echo "$READY" | extract "d['result']['shortageLineCount']")" "0"
pf PF-14 "ready = true và canRelease = true" \
    "$(echo "$READY" | extract "'%s/%s' % (d['result']['ready'], d['result']['canRelease'])")" "True/True"

################################################################################
# §12: smoke test end-to-end — release, xuất vật tư, ghi sản lượng
################################################################################
stage_banner "C. Sản xuất: release -> xuất vật tư -> ghi sản lượng"

wo_cmd "$WO" release >/dev/null
pf "SMOKE-3" "lệnh sản xuất -> RELEASED" \
    "$(call GET "/v1/work-orders/$WO" | rid status)" "RELEASED"

# Xuất đúng định mức Bàn ăn: mặt bàn 1, chân bàn 4, ốc vít 8, thùng carton 1 — 14 đơn vị mỗi bàn.
# componentLineId và reservationId lấy từ chính lệnh sản xuất — không đoán.
LINES=$(call GET "/v1/work-orders/$WO/material-reservations?page=0&size=50")
ISSUE_LINES=$(echo "$LINES" | "$PY" -c "
import json,sys,io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8')
c = json.loads(sys.stdin.buffer.read().decode('utf-8'))['result']['content']
out = [{'componentLineId': r['componentLineId'],
        'reservationId': r['reservationId'],
        'warehouseId': r['warehouseId'],
        'lotId': r.get('lotId'),
        'quantity': float(r['remainingQuantity']),
        'reason': 'Xuat vat tu theo dinh muc'} for r in c]
print(json.dumps(out))
")
ISSUE=$(call POST "/v1/work-orders/$WO/material-issues" \
    "{\"note\":\"Xuất vật tư theo định mức\",\"expectedWorkOrderVersion\":$(wo_version "$WO"),\"lines\":$ISSUE_LINES}" \
    -H "Idempotency-Key: $NS-VERIFY-ISSUE")
info "phiếu xuất: $(echo "$ISSUE" | rid code)"
pf "SMOKE-4" "xuất đủ 4 dòng thành phần" \
    "$(echo "$ISSUE" | extract "len(d['result']['lines'])")" "4"
pf "SMOKE-4" "tổng lượng xuất = 14 x $NET" \
    "$(echo "$ISSUE" | extract "'%g' % sum(float(l['quantity']) for l in d['result']['lines'])")" "$(num "'%g' % (14 * $NET)")"

# Ghi sản lượng: tốt $NET, phế 0, làm lại 0 (§12 bước 5) — G8c: qua từng công đoạn theo thứ tự,
# mỗi công đoạn nhận đầu vào (công đoạn sau = chuyển giao từ công đoạn trước) rồi mới báo sản lượng.
OPS=$(call GET "/v1/work-orders/$WO/operations" | extract "' '.join(o['workOrderOperationId'] for o in d['result'])")
STEP=0
for OP in $OPS; do
    STEP=$((STEP + 1))
    call POST "/v1/work-orders/$WO/operations/$OP/input" \
        "{\"expectedWorkOrderVersion\":$(wo_version "$WO"),\"quantity\":$NET}" \
        -H "Idempotency-Key: $NS-VERIFY-IN$STEP" >/dev/null
    EXEC=$(call POST "/v1/work-orders/$WO/production-executions" \
        "{\"workOrderOperationId\":\"$OP\",\"goodQuantity\":$NET,\"scrapQuantity\":0,\"reworkQuantity\":0,\"actualStartedAt\":\"$(ts_ago 4)\",\"actualEndedAt\":\"$(ts_ago 1)\",\"notes\":\"Ghi sản lượng ca ngày\",\"expectedWorkOrderVersion\":$(wo_version "$WO")}" \
        -H "Idempotency-Key: $NS-VERIFY-EXEC$STEP")
    call POST "/v1/work-orders/$WO/operations/$OP/finish" \
        "{\"expectedWorkOrderVersion\":$(wo_version "$WO")}" -H "Idempotency-Key: $NS-VERIFY-FIN$STEP" >/dev/null
done
info "phiếu ghi sản lượng (công đoạn cuối): $(echo "$EXEC" | rid code)"
pf "SMOKE-5" "lệnh sản xuất -> COMPLETED (sản lượng tốt chạm kế hoạch)" \
    "$(call GET "/v1/work-orders/$WO" | rid status)" "COMPLETED"

################################################################################
# §12: nhập kho thành phẩm -> HOLD -> QC -> AVAILABLE
################################################################################
stage_banner "D. Nhập kho thành phẩm, duyệt, phán quyết QC"

RCP=$(call POST "/v1/work-orders/$WO/production-receipts" \
    "{\"destinationWarehouseId\":\"$WH_FG_ID\",\"lotNumber\":\"$DEMO_OUTPUT_LOT\",\"quantity\":$NET,\"reason\":\"Nhập kho thành phẩm\",\"note\":\"Phiếu nhập kho trình diễn\",\"expectedWorkOrderVersion\":$(wo_version "$WO"),\"receivedOn\":\"$(plant_today)\"}" \
    -H "Idempotency-Key: $NS-VERIFY-RECEIPT")
RCP_ID=$(echo "$RCP" | rid receiptId)
pf "SMOKE-6" "phiếu nhập kho khởi tạo ở DRAFT" "$(echo "$RCP" | rid status)" "DRAFT"

pf "SMOKE-6" "sau submit -> PENDING_APPROVAL" \
    "$(call POST "/v1/work-orders/$WO/production-receipts/$RCP_ID/submit" "$(rcpt_versions "$WO" "$RCP_ID")" | rid status)" "PENDING_APPROVAL"

# Phản hồi của approve mang luôn lotId và outputLotStatus, nên không phải tra lô theo mã.
# FX-1215 (B228): người tạo phiếu không được tự duyệt, kể cả ADMIN — duyệt bằng tài khoản Giám đốc nhà máy.
APPROVER_TOKEN=$(curl -sS -X POST "$BASE_URL/auth/v1/login" -H "Content-Type: application/json; charset=utf-8" \
    -d "{\"username\":\"director\",\"password\":\"$DEMO_PASSWORD\"}" | rid accessToken)
[ -n "$APPROVER_TOKEN" ] || die "không đăng nhập được director để duyệt phiếu nhập kho thành phẩm"
RCP_BODY=$(rcpt_versions "$WO" "$RCP_ID")
APPROVED=$(TOKEN="$APPROVER_TOKEN" call POST "/v1/work-orders/$WO/production-receipts/$RCP_ID/approve" "$RCP_BODY")
LOT_ID=$(echo "$APPROVED" | rid lotId)
info "phiếu nhập kho -> APPROVED, lô $DEMO_OUTPUT_LOT ($LOT_ID)"

# Bước 7 của §12: lô thành phẩm phải ở HOLD và CHƯA làm tăng tồn khả dụng.
LOT=$(call GET "/v1/inventory/lots/$LOT_ID")
pf "SMOKE-7" "lô $DEMO_OUTPUT_LOT ở trạng thái HOLD" "$(echo "$LOT" | rid status)" "HOLD"
pf "SMOKE-7" "lô đang HOLD báo khả dụng = 0" \
    "$(echo "$LOT" | extract "'%g' % sum(float(b['availableQuantity']) for b in d['result']['balances'])")" "0"
pf "SMOKE-7" "nhưng tồn thực tế vẫn là $NET" \
    "$(echo "$LOT" | extract "'%g' % sum(float(b['onHandQuantity']) for b in d['result']['balances'])")" "$NET"

# Bước 8: QC cho phép xuất -> lô AVAILABLE, tồn Bàn ăn ở KHO-TP = $NET (trước đó bằng 0).
call POST "/v1/work-orders/$WO/production-receipts/$RCP_ID/qc-disposition" \
    '{"result":"AVAILABLE","reason":"Kiểm tra ngoại quan và vận hành đạt yêu cầu"}' >/dev/null
pf "SMOKE-8" "lô -> AVAILABLE" "$(call GET "/v1/inventory/lots/$LOT_ID" | rid status)" "AVAILABLE"
pf "SMOKE-8" "tồn khả dụng Dining Table ở WH-FG = $NET" \
    "$(call GET "/v1/inventory/balances?warehouseId=$WH_FG_ID&itemId=$(mid items.FG-DINING-TABLE)&size=100" \
        | extract "'%g' % sum(float(b['availableQuantity']) for b in d['result']['content'])")" "$NET"

# Bước 9: truy vết ngược SO -> WO -> ảnh chụp BOM/quy trình -> xuất -> sản lượng -> nhập -> lô.
SO_FINAL=$(call GET "/sales-orders/v1/$SO")
# Đơn chỉ FULFILLED khi lệnh của nó phủ trọn số đặt; phần còn lại trông vào LSX-0002 (không nối với đơn).
if [ "$NET" = "$ORD" ]; then SO_EXPECTED=FULFILLED; else SO_EXPECTED=PARTIALLY_FULFILLED; fi
pf "SMOKE-9" "đơn bán hàng -> $SO_EXPECTED sau khi QC giải phóng lô" \
    "$(echo "$SO_FINAL" | rid status)" "$SO_EXPECTED"
pf "SMOKE-9" "số lượng đã đáp ứng = $NET" \
    "$(echo "$SO_FINAL" | extract "'%g' % float(d['result']['lines'][0]['fulfilledQuantity'])")" "$NET"

################################################################################
# Kết luận
################################################################################
stage_banner "Kết quả nghiệm thu"

"$PY" - "$EVIDENCE" "$RUN_ID" "$RUN_CODE" "$WO" "$PF_FAILED" <<'PY'
import json, sys
target, run_id, run_code, wo, failed = sys.argv[1:6]
json.dump({"planningRunId": run_id, "planningRunCode": run_code,
           "workOrderId": wo, "preflightFailures": int(failed)},
          open(target, "w", encoding="utf-8"), indent=2, ensure_ascii=False)
PY
info "đã ghi $EVIDENCE"

if [ "$PF_FAILED" -ne 0 ]; then
    die "$PF_FAILED mục KHÔNG đạt."
fi
log "TOÀN BỘ PF-10..PF-14 và smoke test §12 ĐẠT"
warn "Cơ sở dữ liệu này đã bị tiêu hao — xoá sạch rồi seed lại trước khi bàn giao."

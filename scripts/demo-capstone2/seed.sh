#!/usr/bin/env bash
# seed.sh — dựng bộ dữ liệu demo tiếng Anh "VietWood Furniture" (DS-2) từ cơ sở dữ liệu trắng.
#
# Một công ty, một nhà máy, 5 kho, 12 vật tư, 4 định mức, 4 quy trình, 8 vai trò nghiệp vụ + 8 tài
# khoản, và vài chứng từ mẫu (2 đơn mua, 2 đơn bán, 2 lệnh sản xuất). Dữ liệu nằm ở catalogue.sh.
#
# CHẠY BẰNG GIT BASH (không dùng PowerShell/CMD) — PowerShell 5.1 giải mã UTF-8 sai và ghi chuỗi
# tiếng Việt hỏng vào cơ sở dữ liệu.
#
# QUY TRÌNH ĐẦY ĐỦ (docs/demo-capstone2-guide.md §5)
#   1. Dừng backend, chạy ./scripts/demo-capstone2/reset-db.sh (xoá sạch Postgres + Redis).
#   2. Khởi động backend với APP_BOOTSTRAP_ADMIN_ENABLED=true và rate limit tắt.
#   3. ADMIN_PASSWORD=... ./scripts/demo-capstone2/seed.sh
#   4. Khởi động lại backend bình thường; ./scripts/demo-capstone2/backup-db.sh để chụp lại.
#
# Script dùng MÃ CỐ ĐỊNH nên KHÔNG chạy lại được trên cơ sở dữ liệu đã có công ty VIETWOOD.
# Hỏng giữa chừng thì xoá sạch rồi chạy lại — đừng vá tay.
#
# Mọi thứ đi qua REST API thật, không có câu SQL nào: mã chứng từ, projection tồn kho, @Version và
# nhật ký kiểm toán chỉ đúng khi tầng service thực sự chạy.

set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080/api}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:?Dat bien ADMIN_PASSWORD; script khong co mat khau mac dinh}"

DEMO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$DEMO_DIR/../.." && pwd)"
BODY_TMP="$(mktemp)"
MANIFEST="${MANIFEST:-$REPO_ROOT/demo-capstone2-en-ids.json}"

# Helper dùng chung (call/extract/remember/assert_status...), đã kiểm chứng với API này.
# shellcheck source=../demo/lib/common.sh
. "$REPO_ROOT/scripts/demo/lib/common.sh"
# shellcheck source=catalogue.sh
. "$DEMO_DIR/catalogue.sh"

on_exit() {
    local rc=$?
    rm -f "$BODY_TMP"
    if [ $rc -ne 0 ] && [ "${#RECORD_KEYS[@]}" -gt 0 ]; then
        dump_manifest "$REPO_ROOT/demo-capstone2-en-ids.partial.json" 2>/dev/null || true
        echo "" >&2
        echo "Seed THAT BAI. Nhung gi da kip tao duoc ghi o demo-capstone2-en-ids.partial.json" >&2
        echo "Xoa sach roi chay lai: ./scripts/demo-capstone2/reset-db.sh" >&2
    fi
}
trap on_exit EXIT

START_TS=$(date +%s)

# rows LIST — bỏ dòng trống của một bảng dữ liệu trong catalogue.sh.
rows() { echo "$1" | sed '/^[[:space:]]*$/d'; }
count_rows() { rows "$1" | wc -l | tr -d ' '; }

################################################################################
# 0. Kiểm tra môi trường
################################################################################
stage_banner "0. Kiểm tra môi trường"

[ "${BASH_VERSINFO:-0}" -ge 4 ] || die "cần bash >= 4 (đang chạy ${BASH_VERSION:-?}). Trên Windows hãy dùng Git Bash."
command -v curl >/dev/null 2>&1 || die "không tìm thấy curl trên PATH"

PY=python
command -v "$PY" >/dev/null 2>&1 || PY=python3
command -v "$PY" >/dev/null 2>&1 || die "cần python hoặc python3 trên PATH (script không dùng jq)"
"$PY" -c 'import json,sys' >/dev/null 2>&1 || die "$PY không chạy được"
info "python: $("$PY" -V 2>&1)"

date -u -d '+1 day' +%F >/dev/null 2>&1 \
    || die "cần GNU date (tham số -d). Trên macOS: brew install coreutils rồi dùng gdate."

for f in "$DEMO_DIR"/*.sh; do
    grep -q $'\r' "$f" 2>/dev/null && die "file $f có ký tự xuống dòng CRLF."
done

SEED_RUN_ID="$NS-$(date -u +%Y%m%dT%H%M%SZ)"
note "meta.seedRunId" "$SEED_RUN_ID"
note "meta.generatedAt" "$(ts_now)"
note "meta.gitCommit" "$(git -C "$REPO_ROOT" rev-parse --short HEAD 2>/dev/null || echo unknown)"
remember "meta.baseUrl" "$BASE_URL"

log "Đăng nhập $ADMIN_USERNAME tại $BASE_URL"
LOGIN_RESP=$(curl -sS -X POST "$BASE_URL/auth/v1/login" \
    -H "Content-Type: application/json; charset=utf-8" \
    -d "{\"username\":\"$ADMIN_USERNAME\",\"password\":\"$ADMIN_PASSWORD\"}" 2>&1) \
    || die "không gọi được $BASE_URL/auth/v1/login — backend đã chạy chưa? ($LOGIN_RESP)"
TOKEN=$(echo "$LOGIN_RESP" | rid accessToken 2>/dev/null || true)
[ -n "${TOKEN:-}" ] || { echo "$LOGIN_RESP" >&2; die "đăng nhập thất bại"; }
info "đăng nhập thành công"

# Đối chiếu đường dẫn với OpenAPI runtime: đoán sai một đường dẫn sẽ trả 401 thay vì 404, trông hệt
# như sai mật khẩu. Cần SPRINGDOC_API_DOCS_ENABLED=true trong lúc seed.
log "Đối chiếu đường dẫn với OpenAPI runtime"
OPENAPI_PATHS=$(curl -sS "$BASE_URL/v3/api-docs" -H "Authorization: Bearer $TOKEN" \
    | "$PY" -c "import json,sys; print(' '.join(sorted(json.loads(sys.stdin.buffer.read().decode('utf-8'))['paths'])))") \
    || die "không đọc được $BASE_URL/v3/api-docs"
for required in \
    /v1/companies /v1/companies/{companyId}/plants /v1/plants/{plantId}/warehouses \
    /v1/uoms /v1/companies/{companyId}/items /v1/inventory/item-warehouse-settings \
    /v1/plants/{plantId}/shifts /v1/plants/{plantId}/work-calendars /v1/plants/{plantId}/work-centers \
    /v1/companies/{companyId}/boms /v1/boms/{bomId}/lines /v1/boms/{bomId}/activate \
    /v1/companies/{companyId}/routings /v1/routings/{routingId}/activate \
    /v1/companies/{companyId}/items/{itemId}/standard-cost \
    /v1/plants/{plantId}/production-cost-rates/{workCenterId} \
    /v1/suppliers /v1/items/{itemId}/suppliers \
    /v1/purchase-orders /v1/purchase-orders/{purchaseOrderId}/send \
    /v1/purchase-orders/{purchaseOrderId}/goods-receipts \
    /v1/purchase-qc /v1/goods-receipts/{goodsReceiptId}/lines/{goodsReceiptLineId}/qc \
    /v1/inventory/receive /v1/inventory/balances \
    /v1/companies/{companyId}/customers \
    /sales-orders/v1 /sales-orders/v1/{salesOrderId}/confirm \
    /v1/plants/{plantId}/work-orders /v1/work-orders/{workOrderId}/reserve \
    /v1/work-orders/{workOrderId}/release \
    /v1/work-orders/{workOrderId}/material-issues \
    /v1/work-orders/{workOrderId}/production-executions /v1/work-orders/{workOrderId}/operations \
    /v1/work-orders/{workOrderId}/operations/{operationId}/input \
    /v1/work-orders/{workOrderId}/operations/{operationId}/finish \
    /v1/work-orders/{workOrderId}/production-receipts \
    /v1/work-orders/{workOrderId}/material-return-candidates \
    /v1/work-orders/{workOrderId}/cost-checklist /v1/work-orders/{workOrderId}/cost-runs \
    /v1/work-orders/{workOrderId}/finalize-cost-and-close \
    /users/v1 /access/v1/roles /access/v1/permissions /access/v1/scopes /access/v1/assignments /auth/v1/me
do
    case " $OPENAPI_PATHS " in
        *" $required "*) ;;
        *) die "OpenAPI runtime KHÔNG có đường dẫn '$required' — hợp đồng API đã đổi, cập nhật script trước khi seed." ;;
    esac
done
info "mọi đường dẫn bắt buộc đều có mặt"

EXISTING=$(call GET "/v1/companies?page=0&size=200" \
    | extract "','.join(c['code'] for c in d['result']['content'])")
case ",$EXISTING," in
    *",$CO_CODE,"*)
        warn "DỪNG: công ty $CO_CODE đã tồn tại — bộ dữ liệu đã được seed rồi."
        warn "Xoá sạch bằng ./scripts/demo-capstone2/reset-db.sh, khởi động lại backend, rồi seed lại."
        exit 1 ;;
esac

################################################################################
# 1. Công ty, nhà máy, kho
################################################################################
stage_banner "1. Công ty, nhà máy, kho"

log "Tạo công ty $CO_CODE"
CO=$(call POST /v1/companies "{\"code\":\"$CO_CODE\",\"name\":\"$CO_NAME\"}" | rid companyId)
remember "company.id" "$CO"
note     "company.code" "$CO_CODE"

# Chứng minh chuỗi tiếng Việt sống sót qua shell -> curl -> Spring -> Postgres rồi quay lại.
ECHOED=$(call GET "/v1/companies/$CO" | rid name)
if [ "$ECHOED" != "$CO_NAME" ]; then
    warn "DỪNG: tên bị hỏng mã hoá trên đường truyền."
    warn "    đã gửi : $CO_NAME"
    warn "    nhận về: $ECHOED"
    die  "Chạy script bằng Git Bash và giữ file ở UTF-8 không BOM."
fi
info "UTF-8 round-trip OK: $ECHOED"

PLANT=$(call POST "/v1/companies/$CO/plants" \
    "{\"code\":\"$PLANT_CODE\",\"name\":\"$PLANT_NAME\",\"timezone\":\"$PLANT_TZ\"}" | rid plantId)
remember "plant.id" "$PLANT"
note     "plant.code" "$PLANT_CODE"
info "$PLANT_CODE — $PLANT_NAME"

while IFS='|' read -r wcode wname wtype; do
    [ -z "$wcode" ] && continue
    wid=$(call POST "/v1/plants/$PLANT/warehouses" \
        "{\"code\":\"$wcode\",\"name\":\"$wname\",\"type\":\"$wtype\"}" | rid warehouseId)
    remember "warehouses.$wcode" "$wid"
    info "$wcode — $wname"
done < <(rows "$WAREHOUSE_ROWS")

################################################################################
# 2. Vai trò nghiệp vụ, phạm vi, tài khoản
################################################################################
stage_banner "2. Vai trò nghiệp vụ và tài khoản"

# Bảng mã quyền -> id, đọc hết mọi trang.
declare -A PERM_ID
page=0
while :; do
    PJSON=$(call GET "/access/v1/permissions?page=$page&size=100")
    while IFS='|' read -r pcode pid; do
        [ -n "$pcode" ] && PERM_ID[$pcode]="$pid"
    done < <(echo "$PJSON" | extract "chr(10).join(p['code']+'|'+p['permissionId'] for p in d['result']['content'])" | tr -d '\r')
    [ "$(echo "$PJSON" | extract "d['result']['last']")" = "True" ] && break
    page=$((page + 1))
done
info "${#PERM_ID[@]} quyền trong hệ thống"

while IFS='|' read -r rcode rname rdesc rperms; do
    [ -z "$rcode" ] && continue
    # Kiểm tra mọi mã quyền TRƯỚC khi tạo vai trò — gõ sai một mã thì dừng ngay, không để vai trò thiếu quyền.
    IFS=',' read -ra plist <<<"$rperms"
    for p in "${plist[@]}"; do
        [ -n "${PERM_ID[$p]:-}" ] || die "vai trò $rcode: không có quyền '$p' trong hệ thống"
    done
    roleid=$(call POST /access/v1/roles \
        "{\"companyId\":\"$CO\",\"code\":\"$rcode\",\"name\":\"$rname\",\"description\":\"$rdesc\"}" | rid roleId)
    remember "roles.$rcode" "$roleid"
    for p in "${plist[@]}"; do
        call POST "/access/v1/roles/$roleid/permissions/${PERM_ID[$p]}" >/dev/null
    done
    info "$rcode — $rname (${#plist[@]} quyền)"
done < <(rows "$ROLE_ROWS")

SCOPE=$(call POST /access/v1/scopes \
    "{\"code\":\"$SCOPE_CODE\",\"name\":\"$SCOPE_NAME\",\"scopeType\":\"PLANT\",\"description\":\"All warehouses of $PLANT_NAME\"}" \
    | rid scopeId)
remember "scope.id" "$SCOPE"
# Phạm vi PLANT chỉ nhận tài nguyên PLANT; nhà máy phủ cả 5 kho con và danh mục cấp công ty
# (PermissionGuard.hasCompanyOrPlantAccess).
call POST "/access/v1/scopes/$SCOPE/resources" \
    "{\"resourceType\":\"PLANT\",\"resourceId\":\"$PLANT\"}" >/dev/null
info "phạm vi $SCOPE_CODE — $SCOPE_NAME"

ASSIGNMENT_EXPIRES_AT=$(date -u -d "+$ASSIGNMENT_EXPIRY_DAYS days" +%Y-%m-%dT%H:%M:%SZ)
while IFS='|' read -r uname email rolecode; do
    [ -z "$uname" ] && continue
    uid=$(call POST /users/v1 \
        "{\"username\":\"$uname\",\"email\":\"$email\",\"password\":\"$DEMO_PASSWORD\"}" | rid userId)
    remember "users.$uname.id" "$uid"
    note     "users.$uname.role" "$rolecode"
    call POST /access/v1/assignments \
        "{\"userId\":\"$uid\",\"roleId\":\"${ID[roles.$rolecode]}\",\"scopeId\":\"$SCOPE\",\"expiresAt\":\"$ASSIGNMENT_EXPIRES_AT\"}" >/dev/null
    info "$uname -> $rolecode"
done < <(rows "$USER_ROWS")

################################################################################
# 3. Đơn vị tính
################################################################################
stage_banner "3. Đơn vị tính"

# UOM là master data toàn cục: có sẵn thì dùng lại.
UOMS_JSON=$(call GET "/v1/uoms?page=0&size=100")
while IFS='|' read -r ucode uname udesc; do
    [ -z "$ucode" ] && continue
    found=$(echo "$UOMS_JSON" | extract "next((u['uomId'] for u in d['result']['content'] if u['code']=='$ucode'), '')")
    if [ -n "$found" ]; then
        remember "uoms.$ucode" "$found"
        info "$ucode đã có — dùng lại"
    else
        remember "uoms.$ucode" "$(call POST /v1/uoms \
            "{\"code\":\"$ucode\",\"name\":\"$uname\",\"nameEn\":\"$uname\",\"description\":\"$udesc\"}" | rid uomId)"
        info "$ucode — $uname"
    fi
done < <(rows "$UOM_ROWS")

################################################################################
# 4. Vật tư
################################################################################
stage_banner "4. Danh mục vật tư"

while IFS='|' read -r code name type unit lot; do
    [ -z "$code" ] && continue
    iid=$(call POST "/v1/companies/$CO/items" \
        "{\"code\":\"$code\",\"name\":\"$name\",\"type\":\"$type\",\"unit\":\"$unit\",\"lotTracked\":$lot,\"serialTracked\":false}" \
        | rid itemId)
    remember "items.$code" "$iid"
    info "$code — $name"
done < <(rows "$ITEM_ROWS")

################################################################################
# 5. Thiết lập vật tư–kho
################################################################################
stage_banner "5. Thiết lập vật tư - kho"

# Gửi cả leadTimeDays (trước RV-2) lẫn purchase/manufacturingLeadTimeDays (từ RV-2, bắt buộc): mỗi bản
# backend bỏ qua trường nó không biết (fail-on-unknown-properties: false), nên script chạy được trên cả hai.
while IFS='|' read -r icode wcode dsupply doutput safety rop lead; do
    [ -z "$icode" ] && continue
    call PUT /v1/inventory/item-warehouse-settings \
        "{\"itemId\":\"${ID[items.$icode]}\",\"warehouseId\":\"${ID[warehouses.$wcode]}\",\"safetyStock\":$safety,\"reorderPoint\":$rop,\"leadTimeDays\":$lead,\"purchaseLeadTimeDays\":$lead,\"manufacturingLeadTimeDays\":$lead,\"defaultSupply\":$dsupply,\"defaultOutput\":$doutput}" \
        >/dev/null
done < <(rows "$IWS_ROWS")
info "$(count_rows "$IWS_ROWS") thiết lập"

################################################################################
# 6. Ca, lịch, tổ sản xuất
################################################################################
stage_banner "6. Ca làm việc, lịch, tổ sản xuất"

while IFS='|' read -r scode sname sstart send bstart bend; do
    [ -z "$scode" ] && continue
    if [ -n "$bstart" ]; then breaks="[{\"startTime\":\"$bstart\",\"endTime\":\"$bend\"}]"; else breaks="[]"; fi
    sid=$(call POST "/v1/plants/$PLANT/shifts" \
        "{\"code\":\"$scode\",\"name\":\"$sname\",\"startTime\":\"$sstart\",\"endTime\":\"$send\",\"breaks\":$breaks}" \
        | rid shiftId)
    remember "shifts.$scode" "$sid"
    info "$scode — $sname"
done < <(rows "$SHIFT_ROWS")

while IFS='|' read -r ccode cname cshifts cdays; do
    [ -z "$ccode" ] && continue
    weekly="["; first=1
    IFS=',' read -ra days <<<"$cdays"
    IFS=',' read -ra shiftcodes <<<"$cshifts"
    for wd in "${days[@]}"; do
        for sc in "${shiftcodes[@]}"; do
            [ $first -eq 0 ] && weekly="$weekly,"
            weekly="$weekly{\"weekday\":\"$wd\",\"shiftId\":\"${ID[shifts.$sc]}\"}"
            first=0
        done
    done
    weekly="$weekly]"
    cid=$(call POST "/v1/plants/$PLANT/work-calendars" \
        "{\"code\":\"$ccode\",\"name\":\"$cname\",\"effectiveFrom\":\"$(d_minus $CAL_EFFECTIVE_DAYS_AGO)\",\"weeklyShifts\":$weekly,\"exceptions\":[]}" \
        | rid workCalendarId)
    remember "workCalendars.$ccode" "$cid"
    info "$ccode — $cname"
done < <(rows "$CALENDAR_ROWS")

# Tổ sản xuất tạo trước rồi mới PATCH lịch vào (phụ thuộc vòng WorkCenter -> WorkCalendar -> Shift).
while IFS='|' read -r code name captype capunits calcode; do
    [ -z "$code" ] && continue
    wcid=$(call POST "/v1/plants/$PLANT/work-centers" \
        "{\"code\":\"$code\",\"name\":\"$name\",\"description\":\"$name — $PLANT_NAME\",\"capacityUnitType\":\"$captype\",\"capacityUnits\":$capunits}" \
        | rid workCenterId)
    call PATCH "/v1/work-centers/$wcid" "{\"workCalendarId\":\"${ID[workCalendars.$calcode]}\"}" >/dev/null
    remember "workCenters.$code" "$wcid"
    info "$code — $name"
done < <(rows "$WC_ROWS")

################################################################################
# 7. Định mức vật tư
################################################################################
stage_banner "7. Định mức vật tư (BOM)"

while IFS='|' read -r parent revision bomname lines; do
    [ -z "$parent" ] && continue
    bid=$(call POST "/v1/companies/$CO/boms" \
        "{\"parentItemId\":\"${ID[items.$parent]}\",\"revision\":\"$revision\",\"description\":\"$bomname\"}" \
        | rid bomId)
    remember "boms.$parent" "$bid"
    lineno=1
    IFS=';' read -ra lrows <<<"$lines"
    for l in "${lrows[@]}"; do
        IFS=':' read -r comp qty scrap <<<"$l"
        call POST "/v1/boms/$bid/lines" \
            "{\"componentItemId\":\"${ID[items.$comp]}\",\"lineNo\":$lineno,\"quantityPer\":$qty,\"scrapRate\":$scrap}" \
            >/dev/null
        lineno=$((lineno + 1))
    done
    call POST "/v1/boms/$bid/activate" >/dev/null
    assert_status "/v1/boms/$bid" "ACTIVE"
    info "$bomname — $((lineno - 1)) dòng, ACTIVE"
done < <(rows "$BOM_ROWS")

################################################################################
# 8. Quy trình công nghệ
################################################################################
stage_banner "8. Quy trình công nghệ"

while IFS='|' read -r code version item ops; do
    [ -z "$code" ] && continue
    opjson="["; first=1
    IFS=';' read -ra oplist <<<"$ops"
    for o in "${oplist[@]}"; do
        IFS=':' read -r seq opname wc setup runmin <<<"$o"
        [ $first -eq 0 ] && opjson="$opjson,"
        opjson="$opjson{\"sequence\":$seq,\"name\":\"$opname\",\"workCenterId\":\"${ID[workCenters.$wc]}\",\"setupMinutes\":$setup,\"runMinutesPerUnit\":$runmin}"
        first=0
    done
    opjson="$opjson]"
    rtid=$(call POST "/v1/companies/$CO/routings" \
        "{\"itemId\":\"${ID[items.$item]}\",\"code\":\"$code\",\"version\":\"$version\",\"note\":\"Production routing for $item\",\"operations\":$opjson}" \
        | rid routingId)
    call POST "/v1/routings/$rtid/activate" >/dev/null
    assert_status "/v1/routings/$rtid" "ACTIVE"
    remember "routings.$code" "$rtid"
    info "$code cho $item (${#oplist[@]} công đoạn)"
done < <(rows "$ROUTING_ROWS")

################################################################################
# 9. Giá thành chuẩn và đơn giá giờ
################################################################################
stage_banner "9. Giá thành chuẩn và đơn giá giờ"

while IFS='|' read -r icode mat lab ovh; do
    [ -z "$icode" ] && continue
    call PUT "/v1/companies/$CO/items/${ID[items.$icode]}/standard-cost" \
        "{\"materialCost\":$mat,\"laborCost\":$lab,\"overheadCost\":$ovh}" >/dev/null
done < <(rows "$COST_ROWS")
info "$(count_rows "$COST_ROWS") giá thành chuẩn"

# Lệnh sản xuất chụp đơn giá giờ lúc release ⇒ bước này phải chạy trước mọi lệnh release.
while IFS='|' read -r wcode labor overhead; do
    [ -z "$wcode" ] && continue
    call PUT "/v1/plants/$PLANT/production-cost-rates/${ID[workCenters.$wcode]}" \
        "{\"expectedVersion\":0,\"currency\":\"VND\",\"laborRate\":$labor,\"overheadRate\":$overhead,\"reason\":\"Initial hourly rates\"}" \
        -H "Idempotency-Key: $NS-RATE-$wcode" >/dev/null
done < <(rows "$COST_RATE_ROWS")
info "$(count_rows "$COST_RATE_ROWS") đơn giá giờ theo tổ"

################################################################################
# 10. Nhà cung cấp
################################################################################
stage_banner "10. Nhà cung cấp"

while IFS='|' read -r code name email phone address tax; do
    [ -z "$code" ] && continue
    sid=$(call POST /v1/suppliers \
        "{\"companyId\":\"$CO\",\"code\":\"$code\",\"name\":\"$name\",\"email\":\"$email\",\"phone\":\"$phone\",\"address\":\"$address\",\"taxCode\":\"$tax\"}" \
        | rid supplierId)
    remember "suppliers.$code" "$sid"
    info "$code — $name"
done < <(rows "$SUPPLIER_ROWS")

while IFS='|' read -r scode itemlist; do
    [ -z "$scode" ] && continue
    IFS=',' read -ra items <<<"$itemlist"
    for ic in "${items[@]}"; do
        call POST "/v1/items/${ID[items.$ic]}/suppliers" \
            "{\"supplierId\":\"${ID[suppliers.$scode]}\",\"preferred\":true}" >/dev/null
    done
    info "$scode cung cấp ${#items[@]} vật tư"
done < <(rows "$SUPPLIER_ITEM_ROWS")

################################################################################
# 11. Tồn kho đầu kỳ
################################################################################
stage_banner "11. Tồn kho đầu kỳ"

while IFS='|' read -r icode wcode qty lotcode; do
    [ -z "$icode" ] && continue
    if [ -n "$lotcode" ]; then lotpart="\"lotCode\":\"$lotcode\","; else lotpart=""; fi
    call POST /v1/inventory/receive \
        "{\"itemId\":\"${ID[items.$icode]}\",\"warehouseId\":\"${ID[warehouses.$wcode]}\",$lotpart\"quantity\":$qty,\"reason\":\"Opening stock\",\"referenceType\":\"${NS}_OPENING_STOCK\",\"referenceId\":\"$SEED_RUN_ID\"}" \
        -H "Idempotency-Key: $NS-OPENING-$icode" >/dev/null
    info "$icode: $qty @ $wcode${lotcode:+ (lô $lotcode)}"
done < <(rows "$STOCK_ROWS")

################################################################################
# 12. Đơn mua hàng + QC hàng mua
################################################################################
stage_banner "12. Đơn mua hàng"

while IFS='|' read -r pono supcode state lines; do
    [ -z "$pono" ] && continue
    linejson="["; first=1
    IFS=';' read -ra lrows <<<"$lines"
    for l in "${lrows[@]}"; do
        IFS=':' read -r icode qty price <<<"$l"
        [ $first -eq 0 ] && linejson="$linejson,"
        linejson="$linejson{\"itemId\":\"${ID[items.$icode]}\",\"orderedQuantity\":$qty,\"unitPrice\":$price,\"currencyCode\":\"VND\",\"expectedDate\":\"$(d_plus 7)\"}"
        first=0
    done
    linejson="$linejson]"

    PO_JSON=$(call POST /v1/purchase-orders \
        "{\"companyId\":\"$CO\",\"plantId\":\"$PLANT\",\"warehouseId\":\"${ID[warehouses.$WH_RM]}\",\"supplierId\":\"${ID[suppliers.$supcode]}\",\"purchaseOrderNo\":\"$pono\",\"orderDate\":\"$(d_today)\",\"expectedDate\":\"$(d_plus 7)\",\"note\":\"Sample purchase order\",\"lines\":$linejson}")
    poid=$(echo "$PO_JSON" | rid purchaseOrderId)
    remember "purchaseOrders.$pono" "$poid"
    call POST "/v1/purchase-orders/$poid/send" >/dev/null

    if [ "$state" = "FULLY_RECEIVED" ]; then
        gr_lines=$(echo "$PO_JSON" | "$PY" -c "
import json,sys
c = json.loads(sys.stdin.buffer.read().decode('utf-8'))['result']['lines']
print(json.dumps([{'purchaseOrderLineId': l['purchaseOrderLineId'],
                   'receivedQuantity': float(l['orderedQuantity'])} for l in c]))
")
        call POST "/v1/purchase-orders/$poid/goods-receipts" \
            "{\"receiptNo\":\"GRN-${pono#PO-}\",\"note\":\"Goods received against $pono\",\"lines\":$gr_lines}" \
            -H "Idempotency-Key: $NS-GR-$pono" >/dev/null
    fi
    assert_status "/v1/purchase-orders/$poid" "$state"
    info "$pono ($supcode) -> $state"
done < <(rows "$PO_ROWS")

# Hàng mua vào vùng chờ kiểm; tồn khả dụng chỉ tăng sau khi QC chấp nhận. Ở đây chấp nhận hết.
QC_LINES=$(call GET "/v1/purchase-qc?companyId=$CO&plantId=$PLANT&page=0&size=100" \
    | extract "chr(10).join('|'.join([x['goodsReceiptId'], x['goodsReceiptLineId'], x['itemCode'], str(x['pendingQuantity'])]) for x in d['result']['content'])" | tr -d '\r')
while IFS='|' read -r grid grlid icode pending; do
    [ -z "$grid" ] && continue
    call POST "/v1/goods-receipts/$grid/lines/$grlid/qc" \
        "{\"expectedVersion\":$(call GET "/v1/goods-receipts/$grid" | rid version),\"acceptedQuantity\":$pending,\"rejectedQuantity\":0,\"reason\":\"Incoming inspection passed\"}" \
        -H "Idempotency-Key: $NS-PQC-$grlid" >/dev/null
    info "QC hàng mua $icode: chấp nhận $pending"
done <<<"$QC_LINES"

################################################################################
# 13. Khách hàng + đơn bán hàng
################################################################################
stage_banner "13. Khách hàng và đơn bán hàng"

while IFS='|' read -r code name contact phone address; do
    [ -z "$code" ] && continue
    cusid=$(call POST "/v1/companies/$CO/customers" \
        "{\"code\":\"$code\",\"name\":\"$name\",\"contactName\":\"$contact\",\"phone\":\"$phone\",\"address\":\"$address\"}" \
        | rid customerId)
    remember "customers.$code" "$cusid"
    declare "CUSNAME_${code//-/_}=$name"
    info "$code — $name"
done < <(rows "$CUSTOMER_ROWS")

declare -A SALE_PRICE
while IFS='|' read -r icode price; do
    [ -n "$icode" ] && SALE_PRICE[$icode]="$price"
done < <(rows "$SALE_PRICE_ROWS")

# set_prices SO_ID "itemCode:qty;..." — giá bán cho đơn đã xác nhận (dòng theo thứ tự lineNo).
set_prices() {
    local so_ ver_ ids_ lrows_ pjson="[" i=0 first_=1 l_ icode_
    so_=$(call GET "/sales-orders/v1/$1")
    ver_=$(echo "$so_" | rid version)
    read -ra ids_ <<<"$(echo "$so_" | extract "' '.join(l['salesOrderLineId'] for l in sorted(d['result']['lines'], key=lambda l: l['lineNo']))" | tr -d '\r')"
    IFS=';' read -ra lrows_ <<<"$2"
    for l_ in "${lrows_[@]}"; do
        icode_="${l_%%:*}"
        [ $first_ -eq 0 ] && pjson="$pjson,"
        pjson="$pjson{\"salesOrderLineId\":\"${ids_[$i]}\",\"unitPrice\":${SALE_PRICE[$icode_]}}"
        first_=0; i=$((i + 1))
    done
    call POST "/sales-orders/v1/$1/commercial-prices" "{\"expectedVersion\":$ver_,\"prices\":$pjson]}" \
        -H "Idempotency-Key: $NS-PRICE-$1" >/dev/null
}

while IFS='|' read -r orderno cuscode state duedays lines; do
    [ -z "$orderno" ] && continue
    linejson="["; first=1
    IFS=';' read -ra lrows <<<"$lines"
    for l in "${lrows[@]}"; do
        IFS=':' read -r icode qty <<<"$l"
        [ $first -eq 0 ] && linejson="$linejson,"
        linejson="$linejson{\"itemId\":\"${ID[items.$icode]}\",\"orderedQuantity\":$qty,\"dueDate\":\"$(d_plus "$duedays")\"}"
        first=0
    done
    linejson="$linejson]"
    cusname_var="CUSNAME_${cuscode//-/_}"
    soid=$(call POST /sales-orders/v1 \
        "{\"companyId\":\"$CO\",\"plantId\":\"$PLANT\",\"orderNo\":\"$orderno\",\"customerId\":\"${ID[customers.$cuscode]}\",\"customerName\":\"${!cusname_var}\",\"orderDate\":\"$(d_today)\",\"note\":\"Sample sales order\",\"lines\":$linejson}" \
        | rid salesOrderId)
    remember "salesOrders.$orderno" "$soid"
    if [ "$state" = "CONFIRMED" ]; then
        call POST "/sales-orders/v1/$soid/confirm" >/dev/null
        set_prices "$soid" "$lines"
    fi
    assert_status "/sales-orders/v1/$soid" "$state"
    info "$orderno — ${!cusname_var} -> $state"
done < <(rows "$SO_ROWS")

################################################################################
# 14. Lệnh sản xuất
################################################################################
stage_banner "14. Lệnh sản xuất"

# Kế hoạch bắt đầu 08:00 giờ VN thứ Hai kế tiếp (lịch làm việc nghỉ Chủ nhật).
MONDAY=$(ts_next_monday 01)
MONDAY_END=$(date -u -d "next monday +$WO_PLANNED_DURATION_DAYS days 01:00:00 UTC" +%Y-%m-%dT%H:%M:%SZ)

# issue_all WO_ID KHOÁ — xuất toàn bộ vật tư đang giữ chỗ của lệnh.
issue_all() {
    local wo="$1" key="$2" lines
    lines=$(call GET "/v1/work-orders/$wo/material-reservations?page=0&size=100" | "$PY" -c "
import json,sys
c = json.loads(sys.stdin.buffer.read().decode('utf-8'))['result']['content']
print(json.dumps([{'componentLineId': r['componentLineId'],
                   'reservationId': r['reservationId'],
                   'warehouseId': r['warehouseId'],
                   'lotId': r.get('lotId'),
                   'quantity': float(r['remainingQuantity']),
                   'reason': 'Material issue per BOM'} for r in c]))
")
    call POST "/v1/work-orders/$wo/material-issues" \
        "{\"note\":\"Material issue per BOM\",\"expectedWorkOrderVersion\":$(wo_version "$wo"),\"lines\":$lines}" \
        -H "Idempotency-Key: $key" >/dev/null
}

planned_qty() { call GET "/v1/work-orders/$1" | extract "int(float(d['result']['plannedQuantity']))"; }

# consumption_json WO_ID — ghi toàn bộ vật tư đã xuất mà chưa dùng là đã dùng (cần để chốt giá thành).
consumption_json() {
    call GET "/v1/work-orders/$1/material-return-candidates?page=0&size=100" | "$PY" -c "
import json,sys
c = json.loads(sys.stdin.buffer.read().decode('utf-8'))['result']['content']
print(json.dumps([{'issueLineId': l['issueLineId'], 'quantity': float(l['unusedQuantity'])}
                  for l in c if float(l['unusedQuantity']) > 0]))
"
}

# report_output WO_ID SỐ_LƯỢNG KHOÁ [consume]
# Quy trình tuần tự: các công đoạn trước công đoạn cuối làm đủ kế hoạch; công đoạn cuối báo SỐ_LƯỢNG.
# Công đoạn cuối chỉ kết thúc khi lệnh đã COMPLETED — làm một phần thì lệnh dừng ở IN_PROGRESS.
report_output() {
    local wo="$1" qty="$2" key="$3" ops op n i=0 step planned cons="" opcons
    [ "${4:-}" = "consume" ] && cons=",\"consumption\":$(consumption_json "$wo")"
    ops=$(call GET "/v1/work-orders/$wo/operations" | extract "' '.join(o['workOrderOperationId'] for o in d['result'])" | tr -d '\r')
    n=$(echo "$ops" | wc -w)
    planned=$(planned_qty "$wo")
    for op in $ops; do
        i=$((i + 1))
        step=$planned; opcons=""
        [ "$i" -eq "$n" ] && { step=$qty; opcons="$cons"; }
        call POST "/v1/work-orders/$wo/operations/$op/input" \
            "{\"expectedWorkOrderVersion\":$(wo_version "$wo"),\"quantity\":$step}" \
            -H "Idempotency-Key: $key-IN$i" >/dev/null
        call POST "/v1/work-orders/$wo/production-executions" \
            "{\"workOrderOperationId\":\"$op\",\"goodQuantity\":$step,\"scrapQuantity\":0,\"reworkQuantity\":0,\"actualStartedAt\":\"$(ts_ago 6)\",\"actualEndedAt\":\"$(ts_ago 1)\",\"notes\":\"Output reported on the day shift\",\"expectedWorkOrderVersion\":$(wo_version "$wo")$opcons}" \
            -H "Idempotency-Key: $key-OP$i" >/dev/null
        if [ "$i" -lt "$n" ] || [ "$(call GET "/v1/work-orders/$wo" | rid status)" = "COMPLETED" ]; then
            call POST "/v1/work-orders/$wo/operations/$op/finish" \
                "{\"expectedWorkOrderVersion\":$(wo_version "$wo")}" -H "Idempotency-Key: $key-FIN$i" >/dev/null
        fi
    done
}

# FX-1215 (B228): người tạo phiếu nhập kho thành phẩm không được tự duyệt, kể cả ADMIN. Phiếu do
# $ADMIN_USERNAME tạo nên bước duyệt dùng tài khoản Giám đốc nhà máy (có PERM_PRODUCTION_RECEIPT_APPROVE).
APPROVER_USERNAME=director
APPROVER_TOKEN=$(curl -sS -X POST "$BASE_URL/auth/v1/login" -H "Content-Type: application/json; charset=utf-8" \
    -d "{\"username\":\"$APPROVER_USERNAME\",\"password\":\"$DEMO_PASSWORD\"}" | rid accessToken 2>/dev/null || true)
[ -n "${APPROVER_TOKEN:-}" ] || die "không đăng nhập được $APPROVER_USERNAME để duyệt phiếu nhập kho thành phẩm"

# receipt_and_qc WO_ID SỐ_LƯỢNG LÔ KHOÁ — nhập kho thành phẩm, duyệt, QC cho phép xuất (lô AVAILABLE).
receipt_and_qc() {
    local wo="$1" qty="$2" lot="$3" key="$4" rid_ lotpart=""
    [ -n "$lot" ] && lotpart="\"lotNumber\":\"$lot\","
    rid_=$(call POST "/v1/work-orders/$wo/production-receipts" \
        "{\"destinationWarehouseId\":\"${ID[warehouses.$WH_FG]}\",$lotpart\"quantity\":$qty,\"reason\":\"Finished goods receipt\",\"note\":\"Finished goods receipt\",\"expectedWorkOrderVersion\":$(wo_version "$wo"),\"receivedOn\":\"$(plant_today)\"}" \
        -H "Idempotency-Key: $key" | rid receiptId)
    call POST "/v1/work-orders/$wo/production-receipts/$rid_/submit" "$(rcpt_versions "$wo" "$rid_")" >/dev/null
    local body_
    body_=$(rcpt_versions "$wo" "$rid_")
    TOKEN="$APPROVER_TOKEN" call POST "/v1/work-orders/$wo/production-receipts/$rid_/approve" "$body_" >/dev/null
    call POST "/v1/work-orders/$wo/production-receipts/$rid_/qc-disposition" \
        '{"result":"AVAILABLE","reason":"Visual inspection passed"}' >/dev/null
}

# close_wo WO_ID KHOÁ — tính giá thành rồi chốt giá thành + đóng lệnh trong một giao dịch.
close_wo() {
    local wo="$1" key="$2" ck src ver run runid rv
    ck=$(call GET "/v1/work-orders/$wo/cost-checklist")
    src=$(echo "$ck" | rid sourceVersion)
    ver=$(echo "$ck" | rid workOrderVersion)
    run=$(call POST "/v1/work-orders/$wo/cost-runs" \
        "{\"expectedVersion\":$ver,\"expectedSourceVersion\":\"$src\"}" -H "Idempotency-Key: $key-RUN")
    runid=$(echo "$run" | rid runId)
    rv=$(echo "$run" | rid runVersion)
    ver=$(echo "$run" | rid workOrderVersion)
    call POST "/v1/work-orders/$wo/finalize-cost-and-close" \
        "{\"expectedVersion\":$ver,\"expectedSourceVersion\":\"$src\",\"runId\":\"$runid\",\"expectedRunVersion\":$rv,\"reason\":\"Cost reviewed, closing the work order\"}" \
        -H "Idempotency-Key: $key-FIN" >/dev/null
}

while IFS='|' read -r wono icode qty state lot good; do
    [ -z "$wono" ] && continue
    wo=$(call POST "/v1/plants/$PLANT/work-orders" \
        "{\"workOrderNo\":\"$wono\",\"productItemId\":\"${ID[items.$icode]}\",\"outputWarehouseId\":\"${ID[warehouses.$WH_FG]}\",\"plannedQuantity\":$qty,\"plannedStartAt\":\"$MONDAY\",\"plannedEndAt\":\"$MONDAY_END\",\"notes\":\"Sample work order\"}" \
        | rid workOrderId)
    remember "workOrders.$wono" "$wo"
    wo_cmd "$wo" reserve >/dev/null
    wo_cmd "$wo" release >/dev/null
    issue_all "$wo" "$NS-ISSUE-$wono"
    case "$state" in
        CLOSED)
            report_output "$wo" "$good" "$NS-EXEC-$wono" consume
            receipt_and_qc "$wo" "$good" "$lot" "$NS-RECEIPT-$wono"
            close_wo "$wo" "$NS-CLOSE-$wono" ;;
        IN_PROGRESS)
            report_output "$wo" "$good" "$NS-EXEC-$wono" ;;
        *) die "trạng thái lệnh sản xuất không hỗ trợ: $state" ;;
    esac
    assert_status "/v1/work-orders/$wo" "$state"
    info "$wono ($icode x$qty) -> $state, đã báo $good"
done < <(rows "$WO_ROWS")

################################################################################
# 15. Preflight
################################################################################
stage_banner "15. Preflight"

PF_FAILED=0
pf() {  # pf ID MÔ_TẢ ACTUAL EXPECTED
    if [ "$3" = "$4" ]; then
        info "$1 PASS — $2"
    else
        warn "$1 FAIL — $2 (nhận '$3', cần '$4')"
        PF_FAILED=$((PF_FAILED + 1))
    fi
}

pf PF-01 "kho ACTIVE của nhà máy" \
    "$(call GET "/v1/plants/$PLANT/warehouses?page=0&size=100" \
        | extract "sum(1 for w in d['result']['content'] if w['status']=='ACTIVE')")" "$(count_rows "$WAREHOUSE_ROWS")"

ITEMS_JSON=$(call GET "/v1/companies/$CO/items?page=0&size=100")
pf PF-02 "vật tư ACTIVE" \
    "$(echo "$ITEMS_JSON" | extract "sum(1 for i in d['result']['content'] if i['status']=='ACTIVE')")" "$(count_rows "$ITEM_ROWS")"
pf PF-02 "chỉ thành phẩm theo lô" \
    "$(echo "$ITEMS_JSON" | extract "sum(1 for i in d['result']['content'] if i['lotTracked'])")" \
    "$(rows "$ITEM_ROWS" | grep -c 'true$')"

# GET item-warehouse-settings không lọc theo nhà máy ⇒ cộng theo từng kho.
IWS_ITEM_IDS=""
for wcode in $(rows "$WAREHOUSE_ROWS" | cut -d'|' -f1); do
    IWS_ITEM_IDS="$IWS_ITEM_IDS $(call GET "/v1/inventory/item-warehouse-settings?warehouseId=${ID[warehouses.$wcode]}&page=0&size=100" \
        | extract "' '.join(s['itemId'] for s in d['result']['content'] if s['status']=='ACTIVE')" | tr -d '\r')"
done
pf PF-03 "thiết lập vật tư-kho ACTIVE" "$(echo $IWS_ITEM_IDS | wc -w | tr -d ' ')" "$(count_rows "$IWS_ROWS")"
pf PF-03 "không vật tư nào có quá một thiết lập" \
    "$(echo $IWS_ITEM_IDS | tr ' ' '\n' | sed '/^$/d' | sort | uniq -c | sort -rn | head -1 | awk '{print $1}')" "1"

pf PF-05 "định mức ACTIVE" \
    "$(call GET "/v1/companies/$CO/boms?page=0&size=100" \
        | extract "sum(1 for b in d['result']['content'] if b['status']=='ACTIVE')")" "$(count_rows "$BOM_ROWS")"
pf PF-06 "quy trình ACTIVE" \
    "$(call GET "/v1/companies/$CO/routings?page=0&size=100" \
        | extract "sum(1 for r in d['result']['content'] if r['status']=='ACTIVE')")" "$(count_rows "$ROUTING_ROWS")"
pf PF-07 "tổ sản xuất ACTIVE" \
    "$(call GET "/v1/plants/$PLANT/work-centers?page=0&size=100" \
        | extract "sum(1 for w in d['result']['content'] if w['status']=='ACTIVE')")" "$(count_rows "$WC_ROWS")"
pf PF-08 "không dòng tồn kho nguyên vật liệu nào âm" \
    "$(call GET "/v1/inventory/balances?warehouseId=${ID[warehouses.$WH_RM]}&size=100" \
        | extract "sum(1 for b in d['result']['content'] if float(b['quantity']) < 0)")" "0"

# Tồn thành phẩm ghế = 10 do LSX-0001 nhập (không có tồn đầu kỳ).
pf PF-09 "tồn khả dụng Dining Chair = 10" \
    "$(call GET "/v1/inventory/balances?warehouseId=${ID[warehouses.$WH_FG]}&itemId=${ID[items.FG-DINING-CHAIR]}&size=50" \
        | extract "'%g' % sum(float(b['availableQuantity']) for b in d['result']['content'])")" "10"
pf PF-10 "số lệnh sản xuất" \
    "$(call GET "/v1/plants/$PLANT/work-orders?page=0&size=50" | extract "d['result']['totalElements']")" "$(count_rows "$WO_ROWS")"
pf PF-11 "WO-0001 đã chốt giá thành" \
    "$(call GET "/v1/work-orders/${ID[workOrders.WO-0001]}/cost-runs?page=0&size=10" \
        | extract "'yes' if any(r['state']=='FINALIZED' for r in d['result']['content']) else 'no'")" "yes"
pf PF-12 "SO-0001 không thiếu giá" \
    "$(call GET "/sales-orders/v1/${ID[salesOrders.SO-0001]}" | extract "d['result']['commercial']['missingPriceLineCount']")" "0"
pf PF-13 "không còn dòng hàng mua chờ QC" \
    "$(call GET "/v1/purchase-qc?companyId=$CO&plantId=$PLANT&page=0&size=50" | extract "d['result']['totalElements']")" "0"

# PF-14 RBAC: mỗi tài khoản đăng nhập được, thấy đúng nhà máy, và mang đúng số quyền của vai trò.
check_login() {  # check_login USERNAME ROLECODE
    local resp tok expected
    resp=$(curl -sS -X POST "$BASE_URL/auth/v1/login" -H "Content-Type: application/json; charset=utf-8" \
        -d "{\"username\":\"$1\",\"password\":\"$DEMO_PASSWORD\"}")
    tok=$(echo "$resp" | rid accessToken 2>/dev/null || echo "")
    if [ -z "$tok" ]; then
        pf PF-14 "$1 đăng nhập" "FAIL" "OK"
        return
    fi
    expected=$(rows "$ROLE_ROWS" | awk -F'|' -v r="$2" '$1==r {print $4}' | tr ',' '\n' | sort -u | wc -l | tr -d ' ')
    ME=$(curl -sS "$BASE_URL/auth/v1/me" -H "Authorization: Bearer $tok")
    pf PF-14 "$1 đăng nhập, thấy $PLANT_CODE" \
        "$(echo "$ME" | extract "sum(1 for s in d['result']['scopes'] if s.get('plantCode')=='$PLANT_CODE')")" "1"
    pf PF-14 "$1 mang đủ $expected quyền của $2" \
        "$(echo "$ME" | extract "len(set(d['result']['permissions']))")" "$expected"
}
while IFS='|' read -r uname _ rolecode; do
    [ -z "$uname" ] && continue
    check_login "$uname" "$rolecode"
done < <(rows "$USER_ROWS")

################################################################################
# 16. Manifest + tổng kết
################################################################################
stage_banner "16. Manifest và tổng kết"

note "demo.password" "$DEMO_PASSWORD"
note "preflight.failures" "$PF_FAILED"
dump_manifest "$MANIFEST"
info "đã ghi $MANIFEST"

info "Công ty / nhà máy / kho        : $CO_CODE / $PLANT_CODE / $(count_rows "$WAREHOUSE_ROWS")"
info "Vật tư / định mức / quy trình  : $(count_rows "$ITEM_ROWS") / $(count_rows "$BOM_ROWS") / $(count_rows "$ROUTING_ROWS")"
info "Tổ sản xuất / NCC / khách hàng : $(count_rows "$WC_ROWS") / $(count_rows "$SUPPLIER_ROWS") / $(count_rows "$CUSTOMER_ROWS")"
info "Đơn mua / đơn bán / lệnh SX    : $(count_rows "$PO_ROWS") / $(count_rows "$SO_ROWS") / $(count_rows "$WO_ROWS")"
info "Vai trò / tài khoản            : $(count_rows "$ROLE_ROWS") / $(count_rows "$USER_ROWS") (mật khẩu chung: $DEMO_PASSWORD)"

if [ "$PF_FAILED" -ne 0 ]; then
    die "$PF_FAILED mục preflight KHÔNG đạt — không bàn giao môi trường này."
fi
log "Preflight: PASS toàn bộ"
log "Hoàn tất trong $(( $(date +%s) - START_TS )) giây"

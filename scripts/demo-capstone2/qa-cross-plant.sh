#!/usr/bin/env bash
# qa-cross-plant.sh — bộ thử phân quyền khác nhà máy trên dữ liệu VietWood (FIX_PLAN S2.9b / S2.9a, TC-24).
#
# Thêm vào một VietWood ĐÃ seed (không xoá gì, không sửa chứng từ có sẵn):
#   - nhà máy  PLANT-DONGNAI "Dong Nai Plant" + kho WH-DN-FG
#   - phạm vi  SCOPE-PLANT-DONGNAI (kiểu PLANT, chỉ nhà máy Đồng Nai)
#   - tài khoản sales.dongnai, vai trò SALES_OFFICER, CHỈ ở phạm vi Đồng Nai
#   - hai đơn bán NHÁP cùng loại, cùng khách, cùng hàng:
#       SO-XPLANT-DN  thuộc PLANT-DONGNAI   — trong phạm vi của sales.dongnai
#       SO-XPLANT-BD  thuộc PLANT-BINHDUONG — ngoài phạm vi của sales.dongnai
#
# FE dùng sales.dongnai làm cùng một thao tác trên hai đơn: được phép với SO-XPLANT-DN, bị từ chối với
# SO-XPLANT-BD. Kết quả mong đợi: docs/handoff/BE_RESPONSE_CROSS_PLANT_QA_2026-11-30.md.
#
# Chạy lại được: mục nào đã có theo mã thì dùng lại. Mật khẩu tài khoản đã tồn tại KHÔNG bị đổi.
# Chỉ đi qua REST API (không SQL). Chạy bằng Git Bash.
#
#   BASE_URL=https://<backend>/api ADMIN_PASSWORD=... ./scripts/demo-capstone2/qa-cross-plant.sh
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:8080/api}"
ADMIN_USERNAME="${ADMIN_USERNAME:-admin}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:?Dat bien ADMIN_PASSWORD (mat khau admin cua moi truong VietWood)}"

DEMO_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
REPO_ROOT="$(cd "$DEMO_DIR/../.." && pwd)"
BODY_TMP="$(mktemp)"
trap 'rm -f "$BODY_TMP"' EXIT
PY=python; command -v "$PY" >/dev/null 2>&1 || PY=python3
# shellcheck source=../demo/lib/common.sh
. "$REPO_ROOT/scripts/demo/lib/common.sh"
# shellcheck source=catalogue.sh
. "$DEMO_DIR/catalogue.sh"

# Mặc định cho VietWood. Bộ khác (vd GOVIET) thì ghi đè bằng biến môi trường cùng tên, xem
# docs/handoff/BE_RESPONSE_CROSS_PLANT_QA_2026-11-30.md §5.
CO_CODE="${QA_COMPANY_CODE:-$CO_CODE}"
PLANT_CODE="${QA_SOURCE_PLANT_CODE:-$PLANT_CODE}"
DEMO_PASSWORD="${QA_USER_PASSWORD:-$DEMO_PASSWORD}"
QA_PLANT_CODE="${QA_PLANT_CODE:-PLANT-DONGNAI}"
QA_PLANT_NAME="${QA_PLANT_NAME:-Dong Nai Plant}"
QA_WH_CODE="${QA_WH_CODE:-WH-DN-FG}"
QA_WH_NAME="${QA_WH_NAME:-Dong Nai Finished Goods Warehouse}"
QA_SCOPE_CODE="${QA_SCOPE_CODE:-SCOPE-PLANT-DONGNAI}"
QA_SCOPE_NAME="${QA_SCOPE_NAME:-Entire Dong Nai Plant}"
QA_USER="${QA_USER:-sales.dongnai}"
QA_EMAIL="${QA_EMAIL:-sales.dongnai@vietwood.example}"
QA_ROLE="${QA_ROLE:-SALES_OFFICER}"
SO_IN_SCOPE="${SO_IN_SCOPE:-SO-XPLANT-DN}"
SO_OUT_OF_SCOPE="${SO_OUT_OF_SCOPE:-SO-XPLANT-BD}"
QA_CUSTOMER="${QA_CUSTOMER:-CUS-BLUE-SEA}"
QA_ITEM="${QA_ITEM:-FG-DINING-CHAIR}"

log "Đăng nhập $ADMIN_USERNAME tại $BASE_URL"
TOKEN=$(curl -sS -X POST "$BASE_URL/auth/v1/login" -H "Content-Type: application/json" \
    -d "{\"username\":\"$ADMIN_USERNAME\",\"password\":\"$ADMIN_PASSWORD\"}" | rid accessToken)
[ -n "$TOKEN" ] || die "đăng nhập $ADMIN_USERNAME thất bại"

# first_id PATH EXPR — id đầu tiên khớp biểu thức trên d['result']['content'], rỗng nếu không có.
first_id() { call GET "$1" | extract "next(($2), '')"; }

CO=$(first_id "/v1/companies?page=0&size=200" "c['companyId'] for c in d['result']['content'] if c['code']=='$CO_CODE'")
[ -n "$CO" ] || die "không có công ty $CO_CODE — chạy seed.sh (hoặc nạp vietwood-seeded.dump) trước"
PLANTS="/v1/companies/$CO/plants?page=0&size=100"
BD_PLANT=$(first_id "$PLANTS" "p['plantId'] for p in d['result']['content'] if p['code']=='$PLANT_CODE'")
[ -n "$BD_PLANT" ] || die "không có nhà máy $PLANT_CODE"

# ── 1. Nhà máy Đồng Nai + kho ────────────────────────────────────────────────
DN_PLANT=$(first_id "$PLANTS" "p['plantId'] for p in d['result']['content'] if p['code']=='$QA_PLANT_CODE'")
if [ -z "$DN_PLANT" ]; then
    DN_PLANT=$(call POST "/v1/companies/$CO/plants" \
        "{\"code\":\"$QA_PLANT_CODE\",\"name\":\"$QA_PLANT_NAME\",\"timezone\":\"$PLANT_TZ\"}" | rid plantId)
    info "tạo $QA_PLANT_CODE"
else
    info "dùng lại $QA_PLANT_CODE"
fi
DN_WH=$(first_id "/v1/plants/$DN_PLANT/warehouses?page=0&size=100" \
    "w['warehouseId'] for w in d['result']['content'] if w['code']=='$QA_WH_CODE'")
if [ -z "$DN_WH" ]; then
    DN_WH=$(call POST "/v1/plants/$DN_PLANT/warehouses" \
        "{\"code\":\"$QA_WH_CODE\",\"name\":\"$QA_WH_NAME\",\"type\":\"FINISHED_GOODS\"}" | rid warehouseId)
    info "tạo $QA_WH_CODE"
fi

# ── 2. Phạm vi + tài khoản ───────────────────────────────────────────────────
SCOPE=$(first_id "/access/v1/scopes?page=0&size=100" "s['scopeId'] for s in d['result']['content'] if s['code']=='$QA_SCOPE_CODE'")
if [ -z "$SCOPE" ]; then
    SCOPE=$(call POST /access/v1/scopes \
        "{\"code\":\"$QA_SCOPE_CODE\",\"name\":\"$QA_SCOPE_NAME\",\"scopeType\":\"PLANT\",\"description\":\"QA cross-plant check: only $QA_PLANT_NAME\"}" \
        | rid scopeId)
    call POST "/access/v1/scopes/$SCOPE/resources" "{\"resourceType\":\"PLANT\",\"resourceId\":\"$DN_PLANT\"}" >/dev/null
    info "tạo $QA_SCOPE_CODE"
fi
ROLE=$(first_id "/access/v1/roles?page=0&size=100"     "r['roleId'] for r in d['result']['content'] if r['code']=='$QA_ROLE' and r.get('companyId')=='$CO'")
[ -n "$ROLE" ] || die "không có vai trò $QA_ROLE của $CO_CODE"

# /users/v1 không có bộ lọc; trang 100 dòng mới nhất là đủ cho môi trường demo.
USER_ID=$(first_id "/users/v1?page=0&size=100" "u['userId'] for u in d['result']['content'] if u['username']=='$QA_USER'")
if [ -z "$USER_ID" ]; then
    USER_ID=$(call POST /users/v1 \
        "{\"username\":\"$QA_USER\",\"email\":\"$QA_EMAIL\",\"password\":\"$DEMO_PASSWORD\"}" | rid userId)
    EXPIRES_AT=$(date -u -d "+$ASSIGNMENT_EXPIRY_DAYS days" +%Y-%m-%dT%H:%M:%SZ)
    call POST /access/v1/assignments \
        "{\"userId\":\"$USER_ID\",\"roleId\":\"$ROLE\",\"scopeId\":\"$SCOPE\",\"expiresAt\":\"$EXPIRES_AT\"}" >/dev/null
    info "tạo $QA_USER -> $QA_ROLE @ $QA_SCOPE_CODE"
else
    info "dùng lại $QA_USER (mật khẩu không đổi)"
fi

# ── 3. Hai đơn bán nháp cùng loại ────────────────────────────────────────────
CUS=$(first_id "/v1/companies/$CO/customers?page=0&size=100" "c['customerId'] for c in d['result']['content'] if c['code']=='$QA_CUSTOMER'")
ITEM=$(first_id "/v1/companies/$CO/items?search=$QA_ITEM&page=0&size=20" "i['itemId'] for i in d['result']['content'] if i['code']=='$QA_ITEM'")
[ -n "$CUS" ] && [ -n "$ITEM" ] || die "không có khách $QA_CUSTOMER hoặc vật tư $QA_ITEM"
DUE=$(date -u -d "+21 days" +%F)

so_id() {  # so_id ORDER_NO PLANT_ID
    first_id "/sales-orders/v1?companyId=$CO&plantId=$2&search=$1&page=0&size=20" \
        "s['salesOrderId'] for s in d['result']['content'] if s['orderNo']=='$1'"
}
ensure_so() {  # ensure_so ORDER_NO PLANT_ID
    local id
    id=$(so_id "$1" "$2")
    if [ -z "$id" ]; then
        id=$(call POST /sales-orders/v1 \
            "{\"companyId\":\"$CO\",\"plantId\":\"$2\",\"orderNo\":\"$1\",\"customerId\":\"$CUS\",\"customerName\":\"$QA_CUSTOMER\",\"orderDate\":\"$(date -u +%F)\",\"note\":\"QA cross-plant check (TC-24)\",\"lines\":[{\"itemId\":\"$ITEM\",\"orderedQuantity\":2,\"dueDate\":\"$DUE\"}]}" \
            | rid salesOrderId)
        info "tạo $1"
    else
        info "dùng lại $1"
    fi
    echo "$id"
}
SO_DN=$(ensure_so "$SO_IN_SCOPE" "$DN_PLANT")
SO_BD=$(ensure_so "$SO_OUT_OF_SCOPE" "$BD_PLANT")

cat <<EOF

Bộ thử khác nhà máy đã sẵn sàng:
  tài khoản   : $QA_USER / (DEMO_PASSWORD) — $QA_ROLE, chỉ $QA_PLANT_CODE
  trong phạm vi : $SO_IN_SCOPE  salesOrderId=$SO_DN  plantId=$DN_PLANT
  ngoài phạm vi : $SO_OUT_OF_SCOPE  salesOrderId=$SO_BD  plantId=$BD_PLANT
EOF

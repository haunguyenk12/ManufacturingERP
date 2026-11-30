#!/usr/bin/env bash
# reset-eval-db.sh — dựng lại database đo manufacturing_erp_eval từ bản sao lưu VietWood.
# Không bao giờ đụng database demo manufacturing_erp. Dừng backend-eval trước khi chạy (DROP cần ngắt kết nối).
#   bash scripts/report-capstone3/reset-eval-db.sh
set -euo pipefail
cd "$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DB="${EVAL_DB:-manufacturing_erp_eval}"
[ "$DB" != "manufacturing_erp" ] || { echo "từ chối: $DB là database demo" >&2; exit 1; }
DUMP="scripts/demo-capstone2/backups/vietwood-seeded.dump"
psql_() { docker exec erp-postgres psql -U postgres -d postgres -v ON_ERROR_STOP=1 -c "$1" >/dev/null; }
psql_ "SELECT pg_terminate_backend(pid) FROM pg_stat_activity WHERE datname = '$DB' AND pid <> pg_backend_pid();"
psql_ "DROP DATABASE IF EXISTS \"$DB\";"
psql_ "CREATE DATABASE \"$DB\";"
docker exec -i erp-postgres pg_restore -U postgres -d "$DB" --no-owner --role=postgres < "$DUMP"
echo "==> $DB nạp lại từ $DUMP" >&2

# Script lấy bằng chứng cho báo cáo Capstone 3 (phần BE)

| Script | Mục trong `CAPSTONE3_REPORT_FIX_PLAN.md` | Bằng chứng ghi ra |
|---|---|---|
| `authz_matrix.py` | S2.9a — kiểm phân quyền ở tầng API | `docs/reports/evidence/<ngày>/authz/`: `matrix.md`, `results.csv`, `responses.jsonl`, `environment.md` |
| `perf.py` | S2.5a — đo thời gian phản hồi phía server | `docs/reports/evidence/<ngày>/perf/`: `summary.md`, `raw.csv`, `environment.md` |
| `regression_fx1129.py` | S2.2b — chạy lại TC-03 (MRP nhiều cấp + hàng chờ QC) và TC-25 (lô hết hạn) | `docs/reports/evidence/<ngày>/regression-fx1129/` (hoặc thư mục theo `EVIDENCE_KIND`): `report.md`, `transcript.jsonl`, `environment.md` |
| `scale_mrp.py` | S2.6 — sinh 100 / 500 / 1.000 vật tư qua API (BOM 3 cấp) và đo MRP | `docs/reports/evidence/<ngày>/scale-mrp/`: `summary.md`, `raw.csv`, `environment.md` |
| `render_erd.py` | S4.8 — vẽ ERD (SVG + PNG) từ `docs/erd/dbml/*.dbml` bằng Chrome/Edge headless | `docs/erd/png/` |
| `reset-eval-db.sh` | Dựng lại database đo từ `vietwood-seeded.dump` | — |

`evalkit.py` là phần dùng chung: đăng nhập, gọi API, đo giờ, tra id bằng SQL chỉ đọc, ghi `environment.md`
(commit, SHA-256 của jar, CPU/RAM, PostgreSQL, migration, cỡ dữ liệu).

Cần: Docker (container `erp-postgres`), Java 17+, Python 3, jar đã build (`mvn -DskipTests package`).

## Vì sao chạy trên database riêng

Các script đều ghi dữ liệu:
- `perf.py` tạo lượt MRP và ghi sổ phiếu giao, làm trừ tồn.
- `scale_mrp.py` tạo khoảng 1.600 vật tư, BOM, đơn bán và lượt MRP; đăng nhập `admin` bằng `APP_BOOTSTRAP_ADMIN_PASSWORD`
  trong `.env`. Chạy trên database vừa dựng lại (mã vật tư `S<N>-…` sẽ trùng nếu chạy hai lần).
- `regression_fx1129.py` tạo phiếu nhận, đơn bán, lượt MRP, và đặt hạn dùng cho lô `CHAIR-L001` bằng SQL. Script từ chối chạy
  nếu database đã có lượt MRP.
- `authz_matrix.py` chỉ gửi lời gọi ghi tới chứng từ đã ở trạng thái cuối, rồi tự so số dòng trước và sau.

Database demo `manufacturing_erp` là bộ dữ liệu cho khách xem, nên mọi lần đo chạy trên bản sao
`manufacturing_erp_eval`, nạp từ `scripts/demo-capstone2/backups/vietwood-seeded.dump`. Script từ chối
chạy nếu không đặt `ALLOW_WRITES=1` hoặc nếu `EVAL_DB=manufacturing_erp`.

## Chạy lại từ đầu

1. Dựng lại database đo (xoá bản cũ nếu có):

```bash
docker exec erp-postgres psql -U postgres -d postgres -c 'DROP DATABASE IF EXISTS manufacturing_erp_eval;'
docker exec erp-postgres psql -U postgres -d postgres -c 'CREATE DATABASE manufacturing_erp_eval;'
docker exec -i erp-postgres pg_restore -U postgres -d manufacturing_erp_eval --no-owner --role=postgres \
    < scripts/demo-capstone2/backups/vietwood-seeded.dump
```

2. Chạy backend trỏ vào database đó, ở cổng 18080 và tắt rate limit: dùng cấu hình `backend-eval` trong
   `.claude/launch.json`, hoặc chạy tay:

```bash
java -jar target/manufacturing-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev \
    --spring.datasource.url=jdbc:postgresql://localhost:5434/manufacturing_erp_eval \
    --server.port=18080 --management.server.port=18081 --app.rate-limit.enabled=false
```

3. Chạy kiểm quyền **trước**, vì nó cần dữ liệu còn nguyên như lúc seed. Sau đó mới chạy đo hiệu năng:

```bash
export ALLOW_WRITES=1 PYTHONIOENCODING=utf-8
python scripts/report-capstone3/authz_matrix.py   # exit 0 = mọi ô khớp kỳ vọng và dữ liệu không đổi
python scripts/report-capstone3/perf.py
```

Muốn chạy lại thì quay lại bước 1. `perf.py` đã giao 9 ghế nên lần thứ hai sẽ thiếu tồn.

4. `regression_fx1129.py` cần database sạch riêng: quay lại bước 1, khởi động backend, rồi chạy

```bash
RUN_LABEL="backend sau bản sửa FX-1129" python scripts/report-capstone3/regression_fx1129.py
```

Bằng chứng "trước khi sửa" lấy bằng cách build jar ở commit `9efe76d` trong một worktree riêng, rồi chạy jar đó ở cổng 18090
(cấu hình `backend-eval-before-fx1129`). Sau đó chạy:

```bash
BASE_URL=http://localhost:18090/api EVIDENCE_KIND=regression-fx1129-before-fix     RUN_LABEL="backend trước bản sửa FX-1129 (commit 9efe76d)" python scripts/report-capstone3/regression_fx1129.py
```

`environment.md` ghi commit và jar của *thư mục làm việc hiện tại*. Khi chạy jar của worktree khác, phải sửa các dòng đó cho đúng
jar đã chạy (đã sửa trong `regression-fx1129-before-fix/environment.md`).

## Lưu ý khi đọc kết quả

- **Đăng nhập một phiên:** mỗi lần đăng nhập xoá phiên cũ của tài khoản đó. Database đo có user id riêng,
  nên không đá phiên của database demo. Đừng trỏ `BASE_URL` vào backend FE đang test.
- **Kỳ vọng của ma trận** lấy từ `ROLE_ROWS` trong `scripts/demo-capstone2/catalogue.sh` và cột
  *Quyền cần*, chép từ `@PreAuthorize` của từng service. Ai đổi quyền vai trò hoặc guard thì sửa
  `operations()` trong `authz_matrix.py` cho khớp.
- **Số đo hiệu năng** là thời gian client quan sát trên loopback, một người dùng, dữ liệu nhỏ. Không
  phải phép thử tải.

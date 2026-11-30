# Phần BE cho báo cáo Capstone 3

Bản soạn sẵn để chép vào báo cáo, theo mã mục trong `CAPSTONE3_REPORT_FIX_PLAN.md`. Mọi con số dẫn về bằng chứng trong
`docs/reports/evidence/2026-11-30/`.

| Mục | File soạn | Bằng chứng |
|---|---|---|
| S1.3a NFR · S2.1a kiểm thử 3.12 | `S1.3a-S2.1a-nfr-and-test-strategy.md` | `evidence/…/perf`, `authz`, `tests`, `ci`, `regression-fx1129` |
| S2.2b ca TC không đạt | `S2.2b-failed-tc-investigation.md` | `evidence/…/regression-fx1129`, `regression-fx1129-before-fix` |
| S2.3a test tự động · S2.4a độ phủ | — | `evidence/…/tests/summary.md` |
| S2.5a hiệu năng | — | `evidence/…/perf/summary.md` |
| S2.6 MRP ở 100 / 500 / 1.000 vật tư | — | `evidence/…/scale-mrp/summary.md` |
| S2.9a phân quyền API | — | `evidence/…/authz/matrix.md` |
| S3.5a CI | — | `evidence/…/ci/ci.md`, `ci-run-46275894256.png`, `ci-actions-list.png` |
| S4.3 ba phép tính cốt lõi | `S4.3-core-calculations.md` | dữ liệu VietWood (RUN-59CB48E9, WO-0001) |
| S4.4a quyết định thiết kế · S4.5 bảo mật | `S4.4a-S4.5-design-decisions-security.md` | — |
| S4.8 ERD | — | Ảnh: `docs/erd/png/04-purchasing.png`, `07-delivery-billing.png`, `08-production-costing.png` (kèm SVG); nguồn DBML ở `docs/erd/dbml/` |
| S5.3a, S5.4a đối chiếu CP2 | `S5.3a-S5.4a-cp2-continuity.md` | — |

Script sinh bằng chứng và cách chạy lại: `scripts/report-capstone3/README.md`.

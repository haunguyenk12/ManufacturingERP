# CI của backend — S3.5a

Nguồn: GitHub REST API `GET /repos/haunguyenk12/ManufacturingERP/actions/runs` và `…/runs/{id}/jobs`, đọc lúc
2026-11-30 (`fetched-at.txt`). Phản hồi gốc nằm ở `github-actions-runs.json` và `github-actions-jobs-<id>.json`.

## Workflow

`.github/workflows/ci.yml`, job `verify`:

- Chạy trên `ubuntu-latest`, JDK Temurin 17, có cache Maven, giới hạn 30 phút.
- Kích hoạt khi push lên `main`, `feature/**`, `hotfix/**` và khi mở pull request. `cancel-in-progress` huỷ lượt cũ của cùng nhánh.
- Bước chính `mvn -B -ntp verify`:
  - Surefire chạy unit test.
  - Failsafe chạy integration test `*IT`, với PostgreSQL 16 do Testcontainers dựng trên Docker của runner.
- Khi lỗi, tải báo cáo `surefire-reports` và `failsafe-reports` lên làm artifact, giữ 7 ngày.
- Quyền token: `contents: read`.

## Mười lượt chạy gần nhất (toàn bộ lịch sử từ khi thêm CI ở `RA-1`)

| Run | Nhánh | Commit | Kết quả | Bắt đầu (UTC) | Thời lượng |
|---|---|---|---|---|---|
| 46275894256 | `main` | `2048cf4` FX-1129 | ✅ success | 2026-11-29 15:00 | 4 phút 01 giây |
| 46248613818 | `feature/FX-1129-fe-defects` | `2048cf4` | ✅ success | 2026-11-29 09:41 | 4 phút 48 giây |
| 45935423799 | `main` | `9efe76d` DS-2 | ✅ success | 2026-11-27 03:39 | 4 phút 58 giây |
| 45935263570 | `feature/DS-2-en-demo-dataset` | `9efe76d` | ✅ success | 2026-11-27 03:37 | 4 phút 06 giây |
| 45934014065 | `main` | `bc9da19` FX-1126 | ✅ success | 2026-11-27 03:24 | 4 phút 36 giây |
| 45804198596 | `feature/FX-1126-fe-requests` | `bc9da19` | ✅ success | 2026-11-26 10:44 | 4 phút 19 giây |
| 45799802859 | `feature/FX-1126-fe-requests` | `d580704` | ✅ success | 2026-11-26 10:16 | 4 phút 14 giây |
| 45339898927 | `feature/DS-1-vn-demo-dataset` | `a34c2ad` | ✅ success | 2026-11-24 06:21 | 4 phút 18 giây |
| 45336778870 | `feature/DS-1-vn-demo-dataset` | `2aced32` | ❌ failure | 2026-11-24 05:56 | 3 phút 36 giây |
| 43403145826 | `feature/D8b-absolute-session-timeout` | `e081a1a` | ❌ failure | 2026-11-13 09:39 | 4 phút 22 giây |

**Kết quả:** 8/10 lượt xanh. Mọi lượt từ 24/11 trở đi đều xanh, kể cả lượt mới nhất trên `main` (`2048cf4`).

Lượt mới nhất trên `main`: https://github.com/haunguyenk12/ManufacturingERP/actions/runs/46275894256. Cả 4 bước của job đều
`success`; bước "Upload test reports on failure" được bỏ qua vì không có lỗi.

## Hai lượt đỏ và cách xử lý

- Cả hai lượt đỏ đều hỏng ở bước "Build and test", tức là một test không qua, không phải lỗi biên dịch hay hạ tầng.
- Nguyên nhân ghi trong commit sửa `a34c2ad test(audit): RA-1 — make AuditLogRepositoryIT independent of IT class order`:
  - Mọi lớp IT dùng chung một container Postgres, và `audit_logs` chỉ ghi thêm (trigger `V68`).
  - Trên Linux (CI), `AuditPipelineIT` chạy trước nên để lại một dòng audit. Hai phép tìm không có bộ lọc chọn lọc trong
    `AuditLogRepositoryIT` thấy thêm dòng đó và báo sai.
  - Trên Windows thứ tự ngược lại, nên `verify` ở máy dev vẫn xanh. CI đỏ từ lúc được thêm vào cho tới commit sửa.
  - Cách sửa: kiểm "tổng tăng đúng 2 và chứa cả hai dòng" thay vì đếm tuyệt đối, và neo khoảng thời gian vào một ngày cố định.
- Từ commit sửa trở đi CI xanh liên tục. Lượt đỏ ngày 24/11 (`2aced32`) là commit ngay trước `a34c2ad` trên cùng nhánh, nên
  vẫn mang lỗi cũ.

Nên dùng ví dụ này trong báo cáo: CI bắt được một lỗi kiểm thử mà máy dev không thấy.

## Ảnh chụp

Chụp ngày 30/11/2026 bằng Chrome chế độ headless, không đăng nhập (repo công khai):

- `ci-run-46275894256.png`: trang tóm tắt lượt mới nhất trên `main`, commit `2048cf4`. Status `Success`, total duration `4m 1s`,
  job `verify` xanh.
- `ci-actions-list.png`: danh sách cả 10 lượt chạy, cùng thông tin với bảng ở trên.

Trang tóm tắt có 2 cảnh báo (annotation), không ảnh hưởng kết quả:

- `actions/checkout@v4` và `actions/setup-java@v4` chạy trên Node.js 20, phiên bản GitHub đã ngừng hỗ trợ.
- `setup-java@v4` sẽ không còn được cập nhật.

Nâng lên `setup-java@v5` là việc bảo trì nhỏ, có thể ghi ở hướng phát triển.

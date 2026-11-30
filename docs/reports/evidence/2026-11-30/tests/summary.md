# Test tự động và độ phủ mã của backend — S2.3a, S2.4a

## Lần chạy

| Mục | Giá trị |
|---|---|
| Lệnh | `bash scripts/mvn-summary.sh clean verify`, sau đó `mvn -o jacoco:report` (không `clean`) |
| Bắt đầu – kết thúc | 2026-11-30 12:11:28 → 12:16:22 (+07:00). Maven báo `Total time: 04:51 min` |
| Commit | `2048cf403cfc264265cf57c370449913babbd1d1`, không có thay đổi chưa commit trong `src/` và `pom.xml` |
| Công cụ | Apache Maven 3.9.10 · JDK 21.0.9 (dự án biên dịch cho Java 17) · Docker Engine 28.3.0 · Testcontainers `postgres:16-alpine` |
| Máy | Windows 11 (10.0.26300), Intel Core i7-13620H 16 luồng, 15,8 GB RAM |

## Kết quả

| Bộ test | Phạm vi | Số lớp | Số ca | Đạt | Lỗi | Thời gian chạy test |
|---|---|---:|---:|---:|---:|---:|
| Unit (Surefire) | Service, domain, mapper, validator, method security; repository được mock | 239 | **2419** | 2419 | 0 | 76,8 s |
| Integration (Failsafe, `*IT`) | PostgreSQL 16 thật trong container: JPQL, migration Flyway, `@Version`, `@EntityGraph`, luồng HTTP end-to-end | 46 | **376** | 376 | 0 | 162,9 s |
| CI (GitHub Actions) | Cùng `mvn verify` trên Ubuntu | — | — | — | — | Xem `../ci/ci.md` |

`BUILD SUCCESS`. Số ca lấy theo dòng tổng của Maven (`mvn-verify-summary.log`). Cộng từ báo cáo XML từng lớp (`test-classes.csv`) ra
2418 ca unit, ít hơn 1 ca so với dòng tổng của Maven. Chưa tìm nguyên nhân chênh lệch này; trong báo cáo dùng số của Maven.

So với các lần trước: `FX-1126` 2417 + 374 → `FX-1129` 2419 + 376 → lần này 2419 + 376, không đổi vì từ `FX-1129` tới nay không có
thay đổi code.

## Độ phủ mã (JaCoCo 0.8.12)

| Phạm vi đo | Lệnh (instruction) | Nhánh (branch) | Dòng (line) |
|---|---:|---:|---:|
| Chỉ unit test | 74,6 % | 63,9 % | 75,8 % |
| Unit + integration test | **83,3 %** | **70,7 %** | **84,9 %** |

Tổng 20.110 dòng có thể thực thi. Báo cáo HTML sau `verify` chỉ tính unit test, vì `jacoco:report` gắn vào phase `test`. Số "unit +
integration" lấy từ lần chạy `jacoco:report` thứ hai trên cùng `target/jacoco.exec`, có thêm dữ liệu của Failsafe.

### Theo phân hệ (độ phủ dòng / nhánh)

| Phân hệ | Dòng | Chỉ unit | Unit + IT |
|---|---:|---|---|
| `module/workorder` (lệnh, thực thi, giá thành) | 5.315 | 82,1 % / 67,7 % | 91,5 % / 74,3 % |
| `common` (bảo mật, audit, idempotency) | 2.256 | 72,7 % / 55,6 % | 87,1 % / 69,1 % |
| `module/dataimport` | 1.888 | 84,5 % / 69,5 % | 86,1 % / 71,3 % |
| `module/purchasing` | 1.755 | 78,9 % / 69,0 % | 82,1 % / 72,2 % |
| `module/planning` | 1.614 | 85,1 % / 69,7 % | 88,9 % / 75,1 % |
| `module/inventory` | 1.605 | 84,9 % / 73,0 % | 91,1 % / 77,8 % |
| `module/billing` | 899 | **14,3 % / 16,9 %** | 62,8 % / 50,4 % |
| `module/sales` | 836 | 84,2 % / 75,2 % | 88,0 % / 77,2 % |
| `module/organization` | 782 | 80,4 % / 66,2 % | 81,5 % / 68,2 % |
| `module/bom` | 625 | 54,7 % / 45,4 % | 57,4 % / 48,6 % |
| `module/delivery` | 558 | **21,7 % / 23,1 %** | 54,8 % / 42,4 % |
| `module/auth` | 475 | 87,2 % / 77,2 % | 88,0 % / 77,2 % |
| `module/shift` | 459 | 84,3 % / 75,0 % | 87,4 % / 77,0 % |
| `module/routing` | 388 | 86,3 % / 73,6 % | 86,3 % / 74,3 % |
| `module/user` | 197 | 61,9 % / 61,0 % | 66,0 % / 63,4 % |
| `config` | 184 | 58,2 % / 46,2 % | 79,3 % / 46,2 % |
| `module/workcenter` | 116 | 78,4 % / 68,8 % | 82,8 % / 70,8 % |
| `module/uom` | 77 | 88,3 % / 75,0 % | 92,2 % / 80,0 % |
| `module/costing` | 75 | 86,7 % / 80,0 % | 96,0 % / 100 % |

**Phải ghi thật trong báo cáo:**

- `billing` và `delivery` có độ phủ unit thấp (14 % và 22 %). Hai phân hệ này chủ yếu được kiểm bằng integration test qua HTTP (`SalesInvoiceIT`, các IT giao hàng) chạy trên CSDL thật; cộng cả IT thì lên 63 % và 55 %. Đây là
  điểm yếu nên nêu ở phần giới hạn.
- `bom` thấp nhất trong các phân hệ lõi (57 % dòng).
- Không đặt ngưỡng độ phủ làm điều kiện build (`pom.xml`, quyết định D2): mục tiêu là đo được, không chặn build.

## Tệp trong thư mục này

- `mvn-verify-summary.log`: các dòng `Tests run` của từng lớp và dòng tổng, trích từ log Maven đầy đủ (7,9 MB, không lưu vào repo).
- `test-classes.csv`: từng lớp test, số ca, lỗi, thời gian, đọc từ `target/surefire-reports` và `target/failsafe-reports`.
- `jacoco-unit-only.csv`, `jacoco-unit-and-it.csv`: báo cáo JaCoCo theo lớp, đúng hai lần đo ở trên.

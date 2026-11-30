# Môi trường chạy

| Mục | Giá trị |
|---|---|
| Thời điểm chạy | 2026-11-30T12:25:35+07:00 |
| Git commit của jar đã chạy | `9efe76d` (commit ngay trước bản sửa FX-1129), build trong worktree riêng `C:/Users/hau12/wt-fx1129-before` |
| Thay đổi chưa commit | không có (worktree mới tạo, chỉ build) |
| Jar | `C:/Users/hau12/wt-fx1129-before/target/manufacturing-0.0.1-SNAPSHOT.jar` (build 2026-11-30 12:24, `mvn -o -DskipTests package`) |
| SHA-256 jar | d041bafc8ae6d719cd4550ca401bd177189b8de61e696de72a6091d32e42c503 |
| Java | java version "21.0.9" 2025-10-21 LTS |
| Hệ điều hành | Windows 11 (10.0.26300) |
| CPU | 13th Gen Intel(R) Core(TM) i7-13620H — 16 luồng |
| RAM | 15.8 GB |
| PostgreSQL | PostgreSQL 16.11 on x86_64-pc-linux-musl, compiled by gcc (Alpine 15.2.0) 15.2.0, 64-bit |
| Database | manufacturing_erp_eval (bản sao nạp từ scripts/demo-capstone2/backups/vietwood-seeded.dump) |
| Migration Flyway mới nhất | 101 |
| Bộ dữ liệu | VIETWOOD — seedRunId VW-20261127T033208Z |
| Cỡ dữ liệu | items=12, bom_headers=4, bom_lines=13, sales_orders=3, work_orders=2, purchase_orders=2, inventory_lots=1, stock_movements=23, users=9 |
| Backend | http://localhost:18090/api — profile dev, rate limit tắt (--app.rate-limit.enabled=false), client và server cùng một máy |
| Kiểm tra | 7/12 đạt |

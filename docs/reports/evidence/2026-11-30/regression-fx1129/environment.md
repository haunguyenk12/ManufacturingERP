# Môi trường chạy

| Mục | Giá trị |
|---|---|
| Thời điểm chạy | 2026-11-30T12:26:31+07:00 |
| Git commit | 75e48602659cf636388a9fe9f6ba21056639a222 (so với 2048cf4 — bản sửa FX-1129 — chỉ thêm tài liệu; `git diff 2048cf4 75e4860 -- src pom.xml` rỗng) |
| Thay đổi chưa commit trong src/ và pom.xml | không có |
| Jar | target/manufacturing-0.0.1-SNAPSHOT.jar (build 2026-11-30T12:13:35+07:00) |
| SHA-256 jar | 512eb8a668c216a426fe963047e9614a13cca956f6a980dda93ad681b766ec12 |
| Java | java version "21.0.9" 2025-10-21 LTS |
| Hệ điều hành | Windows 11 (10.0.26300) |
| CPU | 13th Gen Intel(R) Core(TM) i7-13620H — 16 luồng |
| RAM | 15.8 GB |
| PostgreSQL | PostgreSQL 16.11 on x86_64-pc-linux-musl, compiled by gcc (Alpine 15.2.0) 15.2.0, 64-bit |
| Database | manufacturing_erp_eval (bản sao nạp từ scripts/demo-capstone2/backups/vietwood-seeded.dump) |
| Migration Flyway mới nhất | 101 |
| Bộ dữ liệu | VIETWOOD — seedRunId VW-20261127T033208Z |
| Cỡ dữ liệu | items=12, bom_headers=4, bom_lines=13, sales_orders=3, work_orders=2, purchase_orders=2, inventory_lots=1, stock_movements=23, users=9 |
| Backend | http://localhost:18080/api — profile dev, rate limit tắt (--app.rate-limit.enabled=false), client và server cùng một máy |
| Kiểm tra | 17/17 đạt |

# DS-2 — Bộ dữ liệu demo tiếng Anh "VietWood Furniture" (2026-11-27)

## Bối cảnh

User cần một bộ dữ liệu demo tiếng Anh trên nhánh riêng, dựa trên bộ "Nội thất Gỗ Việt" (`DS-1`), tên dễ hiểu,
kèm file sao lưu; bản sao lưu tiếng Việt phải giữ nguyên. Nhánh `feature/DS-2-en-demo-dataset` tạo từ `main`
(`bc9da19`, schema `V101`, không có `RV-1`/`RV-2`).

## Đã làm

- `catalogue.sh` dịch 1-1: cùng số bản ghi, số lượng, định mức, giá (`VND`), trạng thái chứng từ; đổi mã và tên.
  Tiền tố mới: `FG-`/`SFG-`/`RM-` (thay `TP-`/`BTP-`/`NVL-`), `WH-`, `WC-`, `RT-`, `SUP-`, `CUS-`, `SO-`, `WO-`,
  `GRN-`. Công ty `VIETWOOD`, nhà máy `PLANT-BINHDUONG`, UOM `PCS`/`SHEET`/`LTR`/`KG`/`SET`, 8 vai trò
  `PLANT_DIRECTOR`…`QC_INSPECTOR` (không trùng vai trò hệ thống), tài khoản `director`…`inspector`, mật khẩu
  `VietWood@2026`, phạm vi `SCOPE-PLANT-BINHDUONG`. Bảng đối chiếu tài khoản: `docs/demo-capstone2-guide.md §1`.
- `seed.sh`: 16 chuỗi tiếng Việt đi vào DB (note/reason/description trên chứng từ) đổi sang tiếng Anh; tạo UOM gửi
  thêm `nameEn` (cột `V100`); preflight trỏ mã mới; manifest đổi thành `demo-capstone2-en-ids.json` để không đè
  manifest tiếng Việt. Thông báo của script giữ tiếng Việt (công cụ nội bộ, không phải dữ liệu).
- `verify.sh`: mã mới (`FG-DINING-TABLE`, `RT-DINING-TABLE`, `WO-0002`), manifest/evidence tiếng Anh.
- `backup-db.sh` / `restore-db.sh`: tên mặc định `vietwood-seeded`; `restore-db.sh goviet-seeded` vẫn nạp bộ tiếng Việt.
- `.gitignore`: thêm ba file manifest tiếng Anh.
- Không đổi code Java, migration, endpoint ⇒ không đụng `docs/api-guide-for-frontend.md`, không chạy `mvn`.

## Nghiệm thu (2026-11-27, Postgres/Redis/app tạm trong Docker — DB dev không bị đụng)

| Bước | Kết quả |
|---|---|
| Seed trên DB trắng (`V101`, bootstrap admin từ `.env`) | exit 0, 87 giây, preflight **31/31 PASS** (gồm 8 tài khoản × đăng nhập + số quyền) |
| Sao lưu | `backups/vietwood-seeded.dump` (654 KB); `goviet-seeded.dump` giữ nguyên (659 KB, 2026-11-20); manifest tiếng Việt không đổi (so sha1) |
| Nạp lại vào DB mới, app 512 MB không bootstrap | Flyway "up to date", 8 tài khoản + `admin` đăng nhập 200 |
| Quét mọi cột text/jsonb tìm chữ tiếng Việt có dấu | 0 cột |
| Snapshot tồn trên phiếu (`V101`) | 22/22 `stock_movements` có `before/after_on_hand_quantity` |

Chưa chạy `verify.sh` trên bộ tiếng Anh (logic không đổi so với `DS-1`, chỉ đổi mã).

## Hệ quả

- `vietwood-seeded.dump` chụp trên `V101` ⇒ chỉ nạp cho code có `V100`/`V101`. Hai file `.dump` bị `.gitignore`,
  chỉ nằm trên máy đã seed.
- Hai bộ dữ liệu tách theo nhánh: `main` = tiếng Việt (`GOVIET`), nhánh này = tiếng Anh (`VIETWOOD`).
  Đừng nạp hai bộ vào cùng một DB.
- Hạn chế có sẵn, không do bộ dữ liệu: tài khoản phạm vi PLANT nhận 403 ở `GET /v1/uoms` và `GET /v1/companies`
  (cần assignment `GLOBAL`, `module/uom/CLAUDE.md`).

# Badminton Club Project — Team Workflow (SCRUM)

Tài liệu này là quy ước làm việc chung cho repo **badminton-club**: branch naming, commit convention, PR/MR review, Definition of Done và quy định DB changes.

---

## 1) Branch Strategy (BẮT BUỘC)

### 1.1 Nhánh chính
- `main`: luôn ở trạng thái **deployable / chạy được**.
- `develop`: nhánh tích hợp tính năng trong sprint.

**Không push trực tiếp vào `main` và `develop`.**  
Mọi thay đổi phải đi qua Pull Request (PR).

### 1.2 Nhánh theo ticket (chuẩn Sprint)
Mỗi task/ticket trong Sprint Backlog = 1 branch.

**Format**  
`<type>/<ticketId>-<short-title>`

**type hợp lệ**
- `feature/` : chức năng mới
- `fix/`     : sửa lỗi
- `refactor/`: tái cấu trúc (không đổi hành vi)
- `test/`    : thêm/sửa test
- `docs/`    : tài liệu
- `chore/`   : tooling/config/formatting

**Ví dụ**
- `feature/BC-12-book-court`
- `feature/BC-18-membership-renew`
- `fix/BC-22-auth-refresh-token`
- `docs/BC-05-backend-guidelines`
- `chore/BC-30-update-scripts`

### 1.3 Quy tắc tạo branch
- Branch phải xuất phát từ `develop`.
- Tên branch phải có `ticketId` (VD: `BC-12`).
- Một branch chỉ giải quyết **một ticket**.

---

## 2) Commit Convention (BẮT BUỘC)

Dùng chuẩn **Conventional Commits** để trace theo ticket và review dễ.

### 2.1 Format commit
`<type>(<scope>): <message> [BC-xx]`

**type hợp lệ**
- `feat`, `fix`, `refactor`, `test`, `docs`, `chore`, `perf`

**scope khuyến nghị (chọn 1)**
- `backend`, `frontend`, `db`
- hoặc module: `auth`, `booking`, `court`, `club`, `membership`, `maintenance`

### 2.2 Ví dụ commit đúng chuẩn
- `feat(backend-booking): create booking usecase [BC-12]`
- `feat(frontend-booking): add booking form + validation [BC-12]`
- `fix(auth): handle expired refresh token [BC-22]`
- `chore(db): add seed data for courts [BC-07]`
- `docs(backend): update error response spec [BC-05]`

### 2.3 Quy tắc commit
- Commit message **không được** dùng các từ mơ hồ: `update`, `done`, `fix bug`, `final`.
- Commit phải nhỏ, rõ ràng, review được:
  - 1 commit = 1 ý thay đổi chính
- Không commit file thừa (log, build output, node_modules, target...).

---

## 3) Pull Request (PR) Rules (BẮT BUỘC)

### 3.1 PR title
**Format**  
`[BC-xx] <Title>`

Ví dụ: `[BC-12] Booking court API + UI`

### 3.2 PR phải target vào đâu?
- Feature/Fix branch → **merge vào `develop`**
- Chỉ release mới merge `develop` → `main`

### 3.3 PR Template (NỘI DUNG PHẢI CÓ)
PR phải có các mục sau:

- **Ticket**: BC-xx
- **Mục tiêu / User story**
- **Thay đổi chính** (bullet list)
- **Cách test**
  - Backend:
  - Frontend:
- **Ảnh/Video demo** (nếu có UI)
- **Notes / Risk / Migration** (nếu ảnh hưởng DB hoặc breaking change)

### 3.4 Merge strategy
- Merge vào `develop`: **Squash & Merge**
  - Mục tiêu: lịch sử gọn, mỗi PR = 1 commit chuẩn.
- Merge `develop` → `main`: **Merge commit** (giữ mốc release).

---

## 4) Code Review Rules (BẮT BUỘC)

### 4.1 Quy định reviewer
- Mỗi PR phải có **tối thiểu 1 reviewer** approve trước khi merge.
- Người tạo PR **không được tự approve** PR của mình.
- PR chỉ được merge khi:
  - pass build/test (nếu có CI)
  - reviewer approve
  - không còn comment “blocking” chưa xử lý

### 4.2 Review checklist (áp dụng khi review)
- Code sạch, đặt tên rõ ràng, không hardcode secrets
- API response/exception tuân theo chuẩn dự án
- Không break logic module khác
- Có test hợp lý cho phần quan trọng (auth/booking, rule/validation…)
- Frontend: không phá route/state, UI không lỗi cơ bản

---

## 5) Definition of Done (DoD) — ĐIỀU KIỆN ĐƯỢC MERGE

Một ticket được coi là “Done” khi thỏa tất cả:
- [ ] Có PR gắn đúng ticket (BC-xx)
- [ ] PR được review và approve
- [ ] Code build được, chạy được
- [ ] Test cần thiết đã có (hoặc ghi rõ lý do chưa có)
- [ ] Nếu thay đổi DB: tuân thủ mục 6 (DB Changes)
- [ ] Không còn comment “blocking” trong PR

---

## 6) Database Changes Rules (BẮT BUỘC)

Repo có thư mục `scripts/db/`. Mọi thay đổi DB phải theo quy trình sau:

### 6.1 Khi nào được coi là “DB change”
- Đổi schema: tạo/sửa bảng, cột, constraint, index
- Đổi seed data phục vụ test/demo
- Đổi rule liên quan data (ví dụ thêm role mặc định)

### 6.2 Quy định bắt buộc khi có DB change
1) Cập nhật file phù hợp:
- `scripts/db/init.sql` (schema)
- `scripts/db/seed.sql` (data demo)

2) Ghi rõ vào `scripts/db/notes.md` theo format:
`YYYY-MM-DD | BC-xx | <mô tả thay đổi>`

**Ví dụ**
- `2026-02-08 | BC-12 | add booking table + indexes`
- `2026-02-08 | BC-07 | seed courts for demo/testing`

3) Nếu có migration/breaking change:
- Ghi rõ **Risk/Migration** trong PR (mục 3.3)
- Nêu cách chạy script / cách rollback (nếu có)
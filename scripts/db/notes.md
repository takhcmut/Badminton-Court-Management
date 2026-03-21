# DB Review & Change Log (Aligned BA doc v1.2)

## 1) Bối cảnh nghiệp vụ (theo tài liệu nghiệp vụ)

- Hệ thống phục vụ **quản lý sân bãi + quản lý CLB + tổ chức sự kiện/buổi đánh**.
- Có 5 nhóm người dùng chính:
  - **Admin (chủ hệ thống sân / chủ sân)**
  - **Trưởng CLB**
  - **Thành viên CLB**
  - **Người chơi tự do**
  - **Nhân viên sân**
- **Chủ sân = Admin** (không tách một role “Court Owner” riêng).
- Mỗi CLB phải có **ít nhất 1 Trưởng CLB**.
- Trạng thái theo luồng nghiệp vụ:
  - Sân theo thời gian: **Trống → Đã đặt → Đang đánh → Trống** (+ Bảo trì)
  - Sự kiện: **Mở đăng ký → (tự động) Khóa → Đang diễn ra → Hoàn tất**

---

## 2) Những thay đổi chính (so với bản DB trước đó)

### 2.1 Role/Permission: đồng bộ đúng 5 nhóm vai trò
**Trước đây (dễ lệch tài liệu):**
- `global_role`: PLAYER, COURT_OWNER, CLUB_LEADER, STAFF, ADMIN
- `club_member_role`: OWNER, ADMIN, MEMBER

**Sau khi sửa theo tài liệu:**
- `global_role`:
  - `ADMIN`, `CLUB_LEADER`, `CLUB_MEMBER`, `GUEST_PLAYER`, `STAFF`
- `club_member_role`:
  - `LEADER`, `MEMBER`

**Ghi chú:**
- User mới tạo được gán mặc định `GUEST_PLAYER`.
- Khi user được duyệt vào CLB: cấp thêm role `CLUB_MEMBER` (global) + record trong `club_members`.

---

### 2.2 Đảm bảo CLB phải có ít nhất 1 Trưởng CLB
- Bảng `clubs` có `leader_user_id`.
- Trigger `tg_clubs_add_leader_member` tự động insert leader vào `club_members` với role `LEADER`.

---

### 2.3 Trạng thái “Đang đánh” được thể hiện trong booking
Để đúng nghiệp vụ “nhân viên sân cập nhật đang đánh”, schema bổ sung:
- `booking_status` có thêm `IN_PLAY`.

Mapping gợi ý:
- “Đã đặt” = `PENDING`
- “Duyệt” = `CONFIRMED`
- “Đang đánh” = `IN_PLAY`
- “Hoàn tất” = `COMPLETED`
- “Bảo trì” = `courts.status = MAINTENANCE` hoặc `court_blackouts` chặn theo thời gian

---

### 2.4 Events + Chốt buổi
Bổ sung các bảng:
- `events`: event gắn `court_id`, có status theo luồng nghiệp vụ
- `event_participants`: danh sách đăng ký
- `event_expenses`: chi phí phát sinh (cầu, nước…)
- `event_settlements`: snapshot chia tiền sau “Chốt buổi” (lưu before/after round + công nợ)

---

### 2.5 Booking chống trùng giờ vẫn giữ (đúng)
Constraint overlap vẫn dùng `EXCLUDE USING gist`,
và chặn trùng cho các trạng thái “đang chiếm chỗ”:
- `PENDING`, `CONFIRMED`, `IN_PLAY`

---

## 3) Mapping quyền quản lý sân (Admin vs Trưởng CLB vs Staff)

Gợi ý logic (ở tầng service/API):

**User có thể quản lý sân nếu:**
1) Là Admin/chủ sân của địa điểm:
- `courts.owner_user_id = :me` và user có global role `ADMIN`

2) Là Staff được gán quản lý sân:
- có record `court_staff_assignments(court_id, user_id=:me, is_active=true)` và user có global role `STAFF`

**Trưởng CLB không mặc định là chủ sân**.
Nếu cần “CLB quản lý/đặt thường xuyên sân”, dùng `courts.club_id` để gắn sân với CLB và giới hạn logic theo `club_members`.

---

## 4) Note triển khai nhanh (student-friendly)

- DB chỉ giữ “dữ liệu + ràng buộc quan trọng”.
- Các quy tắc thời gian (không đặt quá khứ, auto khóa event đúng giờ, auto chuyển trạng thái...) nên làm ở:
  - backend job/cron
  - hoặc service layer
## 5) Thay đổi booking

- DB tách booking thành order và items để đặt nhiều khoảng thời gian
- Bỏ ràng booked_by_user_id buộc khi is guest là true nhưng cần name và phone thay 

# Thêm Luồng booking

## 1. User tạo booking order

- User tạo **booking order**
- System lưu vào:
  - `booking_orders`
  - `booking_items`
- Publish event:
  - `BookingOrderCreatedEvent`

## 2. Luồng mời người khác

- Booker tạo **invite** cho user khác

### System kiểm tra

- `booking_order` tồn tại
- Người mời đúng là người tạo booking hoặc có quyền
- User được mời tồn tại
- Chưa từng có invite active cho user đó

### Xử lý

- Lưu vào `booking_invites` với status `PENDING`
- Publish event:
  - `BookingInviteRequestedEvent`

## 3. Luồng admin/owner duyệt

- Admin/owner sân xem danh sách invite `PENDING`

### Approve

- Update invite → `APPROVED`
- Thêm vào `booking_participants`
- Publish event:
  - `BookingInviteApprovedEvent`

### Reject

- Update invite → `REJECTED`
- Publish event:
  - `BookingInviteRejectedEvent`

## 4. Luồng cancel

- Booker hoặc người được mời có thể cancel khi đang `PENDING`
- Update invite → `CANCELLED`
- Publish event:
  - `BookingInviteCancelledEvent`

## 6) Thêm reset password code vào bảng auth_users
# Báo Cáo Tổng Hợp Kiểm Thử #007

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-007  
**Ngày:** 02/04/2026 (cập nhật và chuẩn hóa: 04/04/2026)  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Maven Surefire, Postman/Newman, parse_newman.py  
**Phạm vi kiểm thử:** Payment + Booking Invite/Session + Staff Assignment/Tag + Court Schedule Delete, đồng thời chuẩn hóa cấu trúc API test theo `tests/<module>/<function>`

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **ĐẠT** |
| **Unit Tests (Payment + Staff scope)** | **26 đạt, 0 lỗi** |
| **API Tests (Payment Invite Flow)** | **12 đạt, 0 lỗi** |
| **API Tests (Booking Invite/Session)** | **15 đạt, 0 lỗi** |
| **API Tests (Staff Assignment/Tag Flow)** | **13 đạt, 0 lỗi** |
| **API Tests (Staff Query/Assign/Tag)** | **7 đạt, 0 lỗi** |
| **API Tests (Court Schedule Delete)** | **12 đạt, 0 lỗi** |
| **Tổng API Assertions** | **59 đạt, 0 lỗi** |
| **Số collection API đã tổng hợp** | **5 collections** |

---

## 2. Kiểm Thử Đơn Vị (JUnit)

**Lệnh chạy mục tiêu:** `mvn test -Dtest="PaymentControllerTest,VnPayControllerTest,VnpayServiceTest,GetAssignableStaffUsersTest,AssignStaffTagTest"`

### 2.1 Danh sách test files (New + Modified)

1. `backend/src/test/java/com/badmintonclub/modules/payment/api/PaymentControllerTest.java`
2. `backend/src/test/java/com/badmintonclub/modules/payment/api/VnPayControllerTest.java`
3. `backend/src/test/java/com/badmintonclub/modules/payment/application/VnpayServiceTest.java`
4. `backend/src/test/java/com/badmintonclub/modules/staff/application/GetAssignableStaffUsersTest.java`
5. `backend/src/test/java/com/badmintonclub/modules/staff/application/AssignStaffTagTest.java`

### 2.2 Kết quả unit test theo đợt chạy

| Đợt chạy | Phạm vi | Passed | Failed |
|---|---|---:|---:|
| Đợt 1 | `PaymentControllerTest`, `VnPayControllerTest` | 9 | 0 |
| Đợt 2 | `VnpayServiceTest`, `GetAssignableStaffUsersTest`, `AssignStaffTagTest` | 17 | 0 |
| **Tổng** | **5 test classes** | **26** | **0** |

---

## 3. Kiểm Thử API (Postman/Newman)

### 3.1 Tổng Hợp Theo Collection

| # | Collection | File kết quả | Đạt | Lỗi | Nhận xét |
|---|------------|--------------|-----|-----|----------|
| 1 | Payment Invite Flow API Tests | `backend/tests/payment/invite-payment-flow/test_run.json` | 12 | 0 | ĐẠT |
| 2 | Booking Invite and Session API Tests | `backend/tests/booking/invite-session-flow/test_run.json` | 15 | 0 | ĐẠT |
| 3 | Staff Assignment Tag Flow API Tests | `backend/tests/staff/assignment-tag-flow/test_run.json` | 13 | 0 | ĐẠT |
| 4 | Staff Query Assign Tag API Tests | `backend/tests/staff/query-assign-tag/test_run.json` | 7 | 0 | ĐẠT |
| 5 | Court Schedule Delete API Tests | `backend/tests/court/schedule-delete/test_run.json` | 12 | 0 | ĐẠT |

### 3.2 Chi tiết collection đã chuẩn hóa cấu trúc

- Payment: `backend/tests/payment/invite-payment-flow/badminton_payment_invite_flow_test.postman_collection.json`
- Booking: `backend/tests/booking/invite-session-flow/badminton_booking_invite_session_test.postman_collection.json`
- Staff assignment/tag flow: `backend/tests/staff/assignment-tag-flow/badminton_staff_assignment_tag_flow_test.postman_collection.json`
- Staff query/assign/tag (tách riêng từ staff root): `backend/tests/staff/query-assign-tag/badminton_staff_query_assign_tag_test.postman_collection.json`
- Court schedule delete (đã merge thư mục trùng): `backend/tests/court/schedule-delete/badminton_schedule_delete_test.postman_collection.json`

Ghi nhận chuẩn hóa:
- Đã xóa hoàn toàn thư mục `backend/tests/new-apis`.
- Đã bỏ naming `new-apis` khỏi collection tên file và `info.name`.
- Đã di chuyển collection staff nằm ở root về thư mục chức năng riêng `staff/query-assign-tag`.

### 3.3 Cách Chạy Lại API Test

```bash
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/payment/invite-payment-flow/badminton_payment_invite_flow_test.postman_collection.json"
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/booking/invite-session-flow/badminton_booking_invite_session_test.postman_collection.json"
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/staff/assignment-tag-flow/badminton_staff_assignment_tag_flow_test.postman_collection.json"
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/staff/query-assign-tag/badminton_staff_query_assign_tag_test.postman_collection.json"
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/court/schedule-delete/badminton_schedule_delete_test.postman_collection.json"
```

---

## 4. So Sánh Với Báo Cáo #006

| Hạng mục | TSR-006 | TSR-007 (hiện tại) | Đánh giá |
|----------|---------|--------------------|----------|
| Unit test scope | 23 đạt, 0 lỗi (gap class) | 26 đạt, 0 lỗi (payment + staff mở rộng) | Mở rộng thêm nhánh nghiệp vụ |
| API collection theo scope | 1 collection, 15 đạt, 0 lỗi | 5 collections, 59 đạt, 0 lỗi | Tăng mạnh độ phủ API |
| Cấu trúc thư mục test | Bắt đầu chuẩn hóa | Hoàn thiện theo `tests/<module>/<function>` | Đồng nhất naming và vị trí |
| Legacy naming `new-apis` | Còn xuất hiện trong ngữ cảnh cũ | Đã loại bỏ hoàn toàn | Hoàn tất cleanup |

---

## 5. Kết Luận

- Báo cáo #007 đã được chuẩn hóa theo cùng format/section như #004 và #005.
- Đã hoàn thành các yêu cầu cleanup:
  - Bỏ toàn bộ naming `new-apis` ở payment/staff collection.
  - Di chuyển collection staff root vào thư mục chức năng riêng.
  - Đồng bộ lại số liệu theo parser output mới nhất.
- Kết quả cuối:
  - Unit tests: **26 passed, 0 failed**.
  - API tests: **59 passed, 0 failed**.
- Trạng thái báo cáo #007: **ĐẠT**.

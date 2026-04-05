# Báo Cáo Tổng Hợp Kiểm Thử #006

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-006  
**Ngày:** 24/03/2026 (chuẩn hóa lại định dạng: 04/04/2026)  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Maven Surefire, Postman/Newman, parse_newman.py  
**Phạm vi kiểm thử:** Gap testing cho unit tests (Auth/Upload/Court guard) và API booking invite/session

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **ĐẠT** |
| **Unit Tests (Gap scope)** | **23 đạt, 0 lỗi** |
| **API Tests (Booking Invite/Session)** | **15 đạt, 0 lỗi** |
| **Số collection API đã tổng hợp** | **1 collection** |

---

## 2. Kiểm Thử Đơn Vị (JUnit)

**Lệnh chạy mục tiêu:** `mvn test -Dtest="AuthServiceTest,UploadServiceTest,CourtOwnershipGuardTest"`

### 2.1 Danh sách test files đã chạy

1. `backend/src/test/java/com/badmintonclub/modules/auth/application/AuthServiceTest.java`
2. `backend/src/test/java/com/badmintonclub/modules/upload/application/UploadServiceTest.java`
3. `backend/src/test/java/com/badmintonclub/modules/court/application/CourtOwnershipGuardTest.java`

### 2.2 Kết quả theo test class

| Test class | Passed | Failed |
|---|---:|---:|
| AuthServiceTest | 11 | 0 |
| UploadServiceTest | 7 | 0 |
| CourtOwnershipGuardTest | 5 | 0 |
| **Tổng** | **23** | **0** |

---

## 3. Kiểm Thử API (Postman/Newman)

### 3.1 Tổng Hợp Theo Collection

| # | Collection | File kết quả | Đạt | Lỗi | Nhận xét |
|---|------------|--------------|-----|-----|----------|
| 1 | Booking Invite and Session API Tests | `backend/tests/booking/invite-session-flow/test_run.json` | 15 | 0 | ĐẠT |

### 3.2 Chi tiết API collection

- Collection: `backend/tests/booking/invite-session-flow/badminton_booking_invite_session_test.postman_collection.json`
- File kết quả: `backend/tests/booking/invite-session-flow/test_run.json`
- Kết quả: **15/15 assertions đạt, 0 lỗi**.

### 3.3 Cách chạy lại API test

```bash
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/booking/invite-session-flow/badminton_booking_invite_session_test.postman_collection.json"
```

---

## 4. So Sánh Với Báo Cáo #005

| Hạng mục | TSR-005 | TSR-006 (hiện tại) | Đánh giá |
|----------|---------|--------------------|----------|
| Unit test bổ sung theo gap | Chưa tập trung theo gap class | 23 đạt, 0 lỗi | Mở rộng độ phủ business logic |
| API collection theo gap module mới | Chưa có collection invite/session theo chuẩn mới | 15 đạt, 0 lỗi | Mới bổ sung và PASS |
| Tính nhất quán path test | Có path cũ phân tán | Dùng path chức năng `tests/<module>/<function>` | Cải thiện tổ chức test |

---

## 5. Kết Luận

- Đã hoàn thành mục tiêu gap testing cho 3 test class unit quan trọng.
- Đã chuẩn hóa API collection gap theo cấu trúc thư mục chức năng hiện tại.
- Kết quả tổng hợp:
  - Unit: **23 passed, 0 failed**.
  - API: **15 passed, 0 failed**.
- Trạng thái báo cáo #006: **ĐẠT**.

### 5.1 Cách chạy lại nhanh

```bash
cd backend
.\mvnw test "-Dtest=AuthServiceTest,UploadServiceTest,CourtOwnershipGuardTest"
```

```bash
cd ..
c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "c:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/booking/invite-session-flow/badminton_booking_invite_session_test.postman_collection.json"
```

# Báo Cáo Tổng Hợp Kiểm Thử #009

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-009  
**Ngày:** 16/04/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Maven Surefire, Postman/Newman, parse_newman.py  
**Phạm vi kiểm thử:** Club Join Approval Mode + Invitation Lifecycle

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **ĐẠT** |
| **Unit Tests (Club scope đợt này)** | **18 đạt, 0 lỗi** |
| **API Tests (Club Invite Approval Mode)** | **25 đạt, 0 lỗi** |
| **Tổng API Assertions** | **25 đạt, 0 lỗi** |
| **Số collection API đã tổng hợp** | **1 collection** |

Nguồn kết quả chuẩn hóa: backend/tests/club/invite-approval-mode/test_run.json.

---

## 2. Kiểm Thử Đơn Vị (JUnit)

**Lệnh chạy mục tiêu:** .\mvnw.cmd -Dtest="ClubServiceTest,ClubControllerTest" test

### 2.1 Danh sách test files (Modified)

1. backend/src/test/java/com/badmintonclub/modules/club/application/ClubServiceTest.java
2. backend/src/test/java/com/badmintonclub/modules/club/api/ClubControllerTest.java

### 2.2 Kết quả unit test theo đợt chạy

| Đợt chạy | Phạm vi | Passed | Failed |
|---|---|---:|---:|
| Đợt 1 | ClubControllerTest | 9 | 0 |
| Đợt 2 | ClubServiceTest | 9 | 0 |
| **Tổng** | **2 test classes** | **18** | **0** |

---

## 3. Kiểm Thử API (Postman/Newman)

### 3.1 Tổng Hợp Theo Collection

| # | Collection | File kết quả | Đạt | Lỗi | Nhận xét |
|---|------------|--------------|-----|-----|----------|
| 1 | Club Invite Approval Mode API Tests | backend/tests/club/invite-approval-mode/test_run.json | 25 | 0 | ĐẠT |

### 3.2 Chi Tiết Test Case

| # | Test case | HTTP | Endpoint | Kết quả |
|---|-----------|------|----------|---------|
| 1 | Register Manager | POST | /api/auth/register | PASS (chấp nhận 200, 201 hoặc 400) |
| 2 | Register Invitee | POST | /api/auth/register | PASS (chấp nhận 200, 201 hoặc 400) |
| 3 | Register Joiner | POST | /api/auth/register | PASS (chấp nhận 200, 201 hoặc 400) |
| 4 | Register Auto Joiner | POST | /api/auth/register | PASS (chấp nhận 200, 201 hoặc 400) |
| 5 | Login Manager | POST | /api/auth/login | PASS |
| 6 | Login Invitee | POST | /api/auth/login | PASS |
| 7 | Login Joiner | POST | /api/auth/login | PASS |
| 8 | Login Auto Joiner | POST | /api/auth/login | PASS |
| 9 | TC01 - Create club with AUTO_APPROVE_ALL | POST | /api/clubs | PASS |
| 10 | TC02 - Invite member | POST | /api/clubs/{clubId}/members | PASS |
| 11 | TC03 - Accept invitation as invitee | POST | /api/clubs/invitations/{invitationId}/accept | PASS |
| 12 | TC04 - Invite joiner | POST | /api/clubs/{clubId}/members | PASS |
| 13 | TC05 - Decline invitation as joiner | POST | /api/clubs/invitations/{invitationId}/decline | PASS |
| 14 | TC06 - Join request auto approved for joiner | POST | /api/clubs/{clubId}/join-requests | PASS |
| 15 | TC07 - Auto joiner detail shows member permission | GET | /api/clubs/{clubId} | PASS |
| 16 | TC08 - Invalid join approval mode returns 400 | POST | /api/clubs | PASS |
| 17 | Cleanup - Delete test club | DELETE | /api/clubs/{clubId} | PASS |

### 3.3 Kết quả Parser

- totalPass: **25**
- totalFail: **0**
- status: **finished**
- totalTime: **985 ms**

### 3.4 Cách Chạy Lại

C:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/.venv/Scripts/python.exe C:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "C:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/club/invite-approval-mode/badminton_club_invite_approval_mode_test.postman_collection.json"

---

## 4. So Sánh Với Báo Cáo #008

| Hạng mục | TSR-008 | TSR-009 (hiện tại) | Đánh giá |
|----------|---------|--------------------|----------|
| Phạm vi API | Club Profile Fields | Club Join Approval Mode + Invitation Lifecycle | Mở rộng coverage theo thay đổi commit mới |
| Unit tests trong đợt | Không chạy | 18 đạt, 0 lỗi | Bổ sung xác nhận logic service/controller |
| Tổng API Assertions | 17 đạt, 0 lỗi | 25 đạt, 0 lỗi | Đạt 100% trong scope mới |
| Số collection trong báo cáo | 1 | 1 | Báo cáo chuyên biệt theo phạm vi commit |

---

## 5. Kết Luận

- Đã bổ sung và cập nhật unit test cho module Club tương ứng thay đổi mới về join approval mode và invitation flow.
- Đã tạo và hoàn thiện collection API mới tại backend/tests/club/invite-approval-mode/badminton_club_invite_approval_mode_test.postman_collection.json.
- Đã chạy parser bằng target/parse_newman.py và sinh file backend/tests/club/invite-approval-mode/test_run.json.
- Kết quả cuối đợt #009:
  - Unit tests: **18 PASS, 0 FAIL**
  - API assertions: **25 PASS, 0 FAIL**
  - Trạng thái: **ĐẠT**

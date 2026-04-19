# Báo Cáo Tổng Hợp Kiểm Thử #008

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-008  
**Ngày:** 11/04/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Postman/Newman, parse_newman.py  
**Phạm vi kiểm thử:** Club Profile Fields API (create/detail/update/filter-options/explore/validation/cleanup)

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **ĐẠT** |
| **Unit Tests (scope đợt này)** | **Không nằm trong phạm vi chạy** |
| **API Tests (Club Profile Fields)** | **17 đạt, 0 lỗi** |
| **Tổng API Assertions** | **17 đạt, 0 lỗi** |
| **Số collection API đã tổng hợp** | **1 collection** |

Nguồn kết quả chuẩn hóa: `backend/tests/club/profile-fields/test_run.json`.

---

## 2. Kiểm Thử Đơn Vị (JUnit)

Đợt #008 tập trung vào API test collection cho module Club, không chạy thêm JUnit mới trong bước này.

| Hạng mục | Trạng thái |
|---|---|
| Chạy JUnit trong đợt #008 | Không thực hiện |
| Lý do | Yêu cầu hiện tại chỉ định add API test + chạy parse_newman |

---

## 3. Kiểm Thử API (Postman/Newman)

### 3.1 Tổng Hợp Theo Collection

| # | Collection | File kết quả | Đạt | Lỗi | Nhận xét |
|---|------------|--------------|-----|-----|----------|
| 1 | Club Profile Fields API Tests | `backend/tests/club/profile-fields/test_run.json` | 17 | 0 | ĐẠT |

### 3.2 Chi Tiết Test Case

| # | Test case | HTTP | Endpoint | Kết quả |
|---|-----------|------|----------|---------|
| 1 | Register Club Admin | POST | `/api/auth/register` | PASS (chấp nhận 200 hoặc 400) |
| 2 | Login Club Admin | POST | `/api/auth/login` | PASS |
| 3 | TC01 - Create club with profile fields | POST | `/api/clubs` | PASS |
| 4 | TC02 - Get club detail returns profile fields | GET | `/api/clubs/{clubId}` | PASS |
| 5 | TC03 - Update club profile fields | PUT | `/api/clubs/{clubId}` | PASS |
| 6 | TC04 - Get filter options | GET | `/api/clubs/filter-options` | PASS |
| 7 | TC05 - Explore clubs by keyword + district + skill level | GET | `/api/clubs?keyword=...&skillLevel=...&district=...` | PASS |
| 8 | TC06 - Create club validation error (missing district and skill level) | POST | `/api/clubs` | PASS |
| 9 | Cleanup - Delete created club | DELETE | `/api/clubs/{clubId}` | PASS |

### 3.3 Kết quả Parser

- `totalPass`: **17**
- `totalFail`: **0**
- `status`: **finished**
- `totalTime`: **1210 ms**

### 3.4 Cách Chạy Lại

```bash
python C:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/target/parse_newman.py "C:/Users/vieth/Documents/GitHub/QLDAPM-HK252-v2/backend/tests/club/profile-fields/badminton_club_profile_fields_test.postman_collection.json"
```

---

## 4. So Sánh Với Báo Cáo #007

| Hạng mục | TSR-007 | TSR-008 (hiện tại) | Đánh giá |
|----------|---------|--------------------|----------|
| Phạm vi API | Payment + Booking Invite/Session + Staff + Court Schedule Delete | Club Profile Fields | Mở rộng coverage sang module Club |
| Số collection trong báo cáo | 5 | 1 | Báo cáo #008 là đợt test chuyên biệt |
| Tổng API Assertions | 59 đạt, 0 lỗi | 17 đạt, 0 lỗi | Đạt 100% trong scope Club |
| Định dạng thư mục test | `tests/<module>/<function>` | `tests/club/profile-fields` | Đồng nhất convention |

---

## 5. Kết Luận

- Đã bổ sung collection API mới cho Club tại:
  - `backend/tests/club/profile-fields/badminton_club_profile_fields_test.postman_collection.json`
- Đã chạy parser bằng `target/parse_newman.py` và sinh file:
  - `backend/tests/club/profile-fields/test_run.json`
- Kết quả cuối đợt #008:
  - **17 assertions PASS, 0 FAIL**
  - **Trạng thái: ĐẠT**


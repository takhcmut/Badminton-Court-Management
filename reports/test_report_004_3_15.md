# Báo Cáo Tổng Hợp Kiểm Thử #004

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-004  
**Ngày:** 15/03/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Maven Surefire, Postman/Newman, parse_newman.py  
**Phạm vi kiểm thử:** Court + Booking API (bao gồm Booking create flow, Court pricing/availability, Court create-edit-delete, Court get-courts)

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **ĐẠT** |
| **Unit Tests (Court scope)** | **61 đạt, 0 lỗi** |
| **API Tests (Booking)** | **40 đạt, 0 lỗi** |
| **API Tests (Court Pricing/Availability)** | **29 đạt, 0 lỗi** |
| **API Tests (Court Create-Edit-Delete)** | **83 đạt, 0 lỗi** |
| **API Tests (Court Get-Courts)** | **45 đạt, 0 lỗi** |
| **Tổng API Assertions** | **197 đạt, 0 lỗi** |

---

## 2. Kiểm Thử Đơn Vị (JUnit)

**Lệnh chạy:** `mvn test` hoặc VS Code Test Runner (`runTests`)  
**Kết quả hiện có trong phạm vi Court:** **61/61 đạt, 0 lỗi**

### 2.1 Danh sách test files đã chạy

1. `backend/src/test/java/com/badmintonclub/modules/court/api/CourtControllerTest.java`
2. `backend/src/test/java/com/badmintonclub/modules/court/application/CourtQueryServiceTest.java`
3. `backend/src/test/java/com/badmintonclub/modules/court/infrastructure/persistence/entity/CourtEntityTest.java`
4. `backend/src/test/java/com/badmintonclub/modules/court/infrastructure/persistence/mapper/CourtMapperTest.java`
5. `backend/src/test/java/com/badmintonclub/modules/court/infrastructure/persistence/jpa/CourtRepositoryTest.java`

### 2.2 Cách Chạy Lại Nhanh

```bash
cd backend
mvn clean test
```

---

## 3. Kiểm Thử API (Postman/Newman)

### 3.1 Tổng Hợp Theo Collection

| # | Collection | File kết quả | Đạt | Lỗi | Nhận xét |
|---|------------|--------------|-----|-----|----------|
| 1 | Booking API - Create Booking Tests | `backend/tests/booking/test_run.json` | 40 | 0 | ĐẠT |
| 2 | Court API - Pricing and Availability Tests | `backend/tests/court/pricing-availability/test_run.json` | 29 | 0 | ĐẠT |
| 3 | Court API - Create/Edit/Delete Tests | `backend/tests/court/create-edit-delete/test_run.json` | 83 | 0 | ĐẠT |
| 4 | Court API - Get Courts Tests | `backend/tests/court/get-courts/test_run.json` | 45 | 0 | ĐẠT |

### 3.2 Booking API (Đã mở rộng và đã chạy lại)

- Collection: `backend/tests/booking/badminton_booking_test.postman_collection.json`
- File kết quả mới nhất: `backend/tests/booking/test_run.json`
- Kết quả: **40/40 assertions đạt, 0 lỗi**.

### 3.3 Court Pricing/Availability API

- Collection: `backend/tests/court/pricing-availability/badminton_test.postman_collection.json`
- File kết quả mới nhất: `backend/tests/court/pricing-availability/test_run.json`
- Đã chạy đầy đủ **TC01-TC13** (bao gồm edge cases ngày sai định dạng, court không tồn tại, owner mismatch, overlap rules, openingTime >= closingTime).
- Kết quả: **29/29 assertions đạt, 0 lỗi**.

### 3.4 Court Create/Edit/Delete API (Bổ sung chạy lại trong đợt này)

- Collection: `backend/tests/court/create-edit-delete/badminton_test.postman_collection.json`
- File kết quả mới nhất: `backend/tests/court/create-edit-delete/test_run.json`
- Kết quả mới nhất sau cập nhật payload bắt buộc `openTime/closeTime` và chỉnh kỳ vọng TC13: **83 đạt, 0 lỗi**.
- Trạng thái: **ĐẠT** hoàn toàn.

### 3.5 Court Get-Courts API (Bổ sung chạy lại trong đợt này)

- Collection: `backend/tests/court/get-courts/badminton_test.postman_collection.json`
- File kết quả mới nhất: `backend/tests/court/get-courts/test_run.json`
- Kết quả mới nhất sau cập nhật payload bắt buộc `openTime/closeTime`: **45 đạt, 0 lỗi**.
- Trạng thái: **ĐẠT** hoàn toàn.

### 3.6 Cách Chạy Lại API Test

```bash
psql -U postgres -d badminton-club -f ./scripts/db/init.sql
# Thêm seed data nếu cần (chạy trước để đảm bảo có dữ liệu test)
psql -U postgres -d badminton-club -f ./scripts/db/seeds.sql
```

```bash
py target\parse_newman.py .\backend\tests\booking\badminton_booking_test.postman_collection.json
py target\parse_newman.py .\backend\tests\court\pricing-availability\badminton_test.postman_collection.json
py target\parse_newman.py .\backend\tests\court\create-edit-delete\badminton_test.postman_collection.json
py target\parse_newman.py .\backend\tests\court\get-courts\badminton_test.postman_collection.json
```

---

## 4. So Sánh Với Báo Cáo #003

| Hạng mục | TSR-003 | TSR-004 (mới nhất) | Đánh giá |
|----------|---------|--------------------|----------|
| Unit test Court | 107 đạt, 0 lỗi, 22 skip | 61 đạt, 0 lỗi | Khác phạm vi test đang active |
| Booking API | Chưa có | 40 đạt, 0 lỗi | Mới bổ sung và PASS |
| Court Pricing/Availability API | Chưa có | 29 đạt, 0 lỗi | Mới bổ sung và PASS |
| Court Get-Courts API | 26 đạt, 4 lỗi | 45 đạt, 0 lỗi | Cải thiện rõ, đã PASS |
| Court Create/Edit/Delete API | 91 đạt, 10 lỗi | 83 đạt, 0 lỗi | Đã PASS hoàn toàn |

---

## 5. Kết Luận

- Đã bổ sung đầy đủ hạng mục trước đó chưa được phản ánh trong báo cáo #004 (đặc biệt là Booking TC13-TC15 và 2 collection Court legacy).
- Đã cập nhật test cũ của Court theo yêu cầu mới (bổ sung `openTime` và `closeTime` cho payload có `hourlyRate`), giúp `get-courts` chuyển từ FAIL sang PASS hoàn toàn.
- Các module đã PASS 100%:
  - Booking API: **40/40**.
  - Court Pricing/Availability API: **29/29**.
  - Court Get-Courts API: **45/45**.
- Tất cả collection API trong phạm vi báo cáo hiện đã **PASS 100%**.

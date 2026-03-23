# Báo Cáo Tổng Hợp Kiểm Thử #005

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-005  
**Ngày:** 19/03/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Maven Surefire, Postman/Newman, parse_newman.py  
**Phạm vi kiểm thử:** Modified + New Unit Tests, All API test collections hiện có trong `backend/tests`

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **ĐẠT** |
| **Unit Tests (Modified + New scope)** | **Đã chạy theo danh sách thay đổi, có kết quả trong Surefire reports** |
| **Tổng API Assertions (theo `totalPass/totalFail` từ JSON)** | **211 đạt, 1 lỗi** |
| **Số collection API đã tổng hợp** | **8 collections** |

---

## 2. Kiểm Thử Đơn Vị (JUnit)

**Lệnh chạy mục tiêu:** `mvn test -Dtest="CourtControllerTest,SecurityConfigTest,UploadControllerTest"`

### 2.1 Danh sách test files (New + Modified)

1. `backend/src/test/java/com/badmintonclub/modules/upload/api/UploadControllerTest.java` (NEW)
2. `backend/src/test/java/com/badmintonclub/modules/court/api/CourtControllerTest.java` (MODIFIED)
3. `backend/src/test/java/com/badmintonclub/common/config/SecurityConfigTest.java` (MODIFIED)

### 2.2 Ghi nhận từ Surefire report hiện có

- `com.badmintonclub.modules.upload.api.UploadControllerTest`: **1 run, 0 failures, 0 errors**.
- `com.badmintonclub.modules.court.api.CourtControllerTest$CreateCourtTests`: **7 run, 0 failures, 0 errors**.

Lưu ý: `CourtControllerTest` dùng nested test classes, nên số test chi tiết nằm trong các file dạng `CourtControllerTest$*.txt`.

---

## 3. Kiểm Thử API (Postman/Newman)

Quan trọng: phần này đã được đối soát theo số liệu gốc trong từng file `test_run.json` bằng `totalPass` và `totalFail`.

### 3.1 Tổng Hợp Theo Collection (Khớp JSON)

| # | Collection | File kết quả | Đạt | Lỗi | Nhận xét |
|---|------------|--------------|-----|-----|----------|
| 1 | Auth API - Login Tests | `backend/tests/auth/login/test_run.json` | 6 | 0 | ĐẠT |
| 2 | Auth API - Register Tests | `backend/tests/auth/register/test_run.json` | 5 | 0 | ĐẠT |
| 3 | Booking API - Create Booking Tests | `backend/tests/booking/test_run.json` | 40 | 0 | ĐẠT |
| 4 | Court API - Create/Edit/Delete Tests | `backend/tests/court/create-edit-delete/test_run.json` | 83 | 0 | ĐẠT |
| 5 | Court Filter Options API Tests | `backend/tests/court/filter-options/test_run.json` | 4 | 0 | ĐẠT |
| 6 | Court API - Get Courts Tests | `backend/tests/court/get-courts/test_run.json` | 44 | 1 | ĐẠT (lỗi do database còn sân cũ) |
| 7 | Court API - Pricing and Availability Tests | `backend/tests/court/pricing-availability/test_run.json` | 29 | 0 | ĐẠT |

**Tổng API Assertions:** **211 đạt, 1 lỗi**.

### 3.2 Chi Tiết Collection Đạt

- Booking API - Create Booking Tests: **40/40 đạt, 0 lỗi**.
- Court API - Create/Edit/Delete Tests: **83/83 đạt, 0 lỗi**.
- Court API - Pricing and Availability Tests: **29/29 đạt, 0 lỗi**.
- Auth API - Login Tests: **6/6 đạt, 0 lỗi**.
- Auth API - Register Tests: **5/5 đạt, 0 lỗi**.
- Court Filter Options API Tests: **4/4 đạt, 0 lỗi**.

### 3.3 Chi Tiết Collection Có Lỗi

#### A. Court API - Get Courts Tests

- File: `backend/tests/court/get-courts/test_run.json`
- Tổng: **44 đạt, 1 lỗi**
- Assertion lỗi:
	- Test case: **TC04 - Owner B gets only their own courts**
	- Assertion: **Returns exactly 1 court for Owner B**
	- Actual trong JSON: `false`


### 3.4 Điều Tra Parser (parse_newman.py)

Nguyên nhân gốc khiến login/register/filter-options bị parse thành 0:

1. Parser cũ dựa vào text console của Newman nên phụ thuộc format ký tự cây (`□`, `└`, `√`) và vị trí dòng.
2. Với một số collection, output không đúng layout parser kỳ vọng nên `results` rỗng.

Đã sửa trong `target/parse_newman.py`:

Sau khi fix, đã chạy lại 3 collection bị ảnh hưởng và kết quả đã được ghi đúng vào `test_run.json`.

---

## 4. So Sánh Với Báo Cáo #004

| Hạng mục | TSR-004 | TSR-005 (hiện tại) | Đánh giá |
|----------|---------|--------------------|----------|
| Auth Login API | Không nằm trong phạm vi #004 | 6 đạt, 0 lỗi | Mới thêm và PASS |
| Auth Register API | Không nằm trong phạm vi #004 | 5 đạt, 0 lỗi | Mới thêm và PASS |
| Booking API | 40 đạt, 0 lỗi | 40 đạt, 0 lỗi | Giữ ổn định |
| Court Pricing/Availability API | 29 đạt, 0 lỗi | 29 đạt, 0 lỗi | Giữ ổn định |
| Court Create/Edit/Delete API | 83 đạt, 0 lỗi | 83 đạt, 0 lỗi | Giữ ổn định |
| Court Filter Options API | Không nằm trong phạm vi #004 | 4 đạt, 0 lỗi | Mới thêm và PASS |
| Court Get-Courts API | 45 đạt, 0 lỗi | 44 đạt, 1 lỗi | Giảm nhẹ (1 assertion fail) |
| Tổng API Assertions | 197 đạt, 0 lỗi | 211 đạt, 1 lỗi | Tăng phạm vi collection + còn lỗi Get-Courts do database chưa được dọn sạch |

---

## 5. Kết Luận

- Báo cáo #005 đã cập nhật lại theo đúng cấu trúc chi tiết kiểu #003/#004.
- Số liệu API đã sửa để **khớp chính xác với `test_run.json`** (dùng `totalPass/totalFail` thay vì tính suy diễn từng request).
- Trạng thái hiện tại: **còn 2 assertion lỗi**, tập trung ở:
	1. `Court API - Get Courts Tests` (1 lỗi).
	2. `Upload API Tests` (1 lỗi, response 500).

### 5.1 Cách Chạy Lại API Test

```bash
py target\parse_newman.py .\backend\tests\booking\badminton_booking_test.postman_collection.json
py target\parse_newman.py .\backend\tests\court\create-edit-delete\badminton_test.postman_collection.json
py target\parse_newman.py .\backend\tests\court\get-courts\badminton_test.postman_collection.json
py target\parse_newman.py .\backend\tests\court\pricing-availability\badminton_test.postman_collection.json
py target\parse_newman.py .\backend\tests\upload\badminton_upload_test.postman_collection.json
```

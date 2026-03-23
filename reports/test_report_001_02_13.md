# Báo Cáo Tổng Hợp Kiểm Thử #001

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-001  
**Ngày:** 13/02/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot, Maven Surefire 3.2.5, Postman/Newman  
**Phạm vi kiểm thử:** Module Court (Tạo, Cập nhật, Xóa Sân), cấu hình bảo mật, xử lý ngoại lệ, engine quy tắc, validation result

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **KHÔNG ĐẠT** (Nhiều API test lỗi) |
| **Unit Tests (JUnit)** | 72 đạt, 0 lỗi, 24 bỏ qua |
| **API Tests (Postman)** | 14 test case đạt, 3 test case lỗi (TC01, TC14, TC16) |
| **Tổng thời gian (JUnit)** | ~22.9 giây |

---

## 2. Kiểm Thử Đơn Vị (JUnit 5 + Maven Surefire)

**Lệnh chạy:** `mvn clean test`  
**Tổng cộng:** 96 test — **72 đạt**, **0 lỗi**, **0 ngoại lệ**, **24 bỏ qua**

### 2.1 Kết Quả Chi Tiết Theo Lớp Test

| # | Lớp Test | Chạy | Đạt | Lỗi | Bỏ qua | Thời gian |
|---|----------|------|-----|-----|--------|-----------|
| 1 | `BadmintonClubApplicationTest` | 1 | 1 | 0 | 0 | 0.175s |
| 2 | `SecurityConfigTest$CorsTests` | 7 | 7 | 0 | 0 | 0.433s |
| 3 | `SecurityConfigTest$FilterChainTests` | 1 | 1 | 0 | 0 | 0.012s |
| 4 | `ApiExceptionTest$EdgeCases` | 3 | 3 | 0 | 0 | 0.047s |
| 5 | `ApiExceptionTest$InternalServerTests` | 2 | 2 | 0 | 0 | 0.025s |
| 6 | `ApiExceptionTest$ConflictTests` | 2 | 2 | 0 | 0 | 0.008s |
| 7 | `ApiExceptionTest$NotFoundTests` | 2 | 2 | 0 | 0 | 0.010s |
| 8 | `ApiExceptionTest$BadRequestTests` | 3 | 3 | 0 | 0 | 0.031s |
| 9 | `GlobalExceptionHandlerTest$ResponseStructure` | 2 | 2 | 0 | 0 | 2.411s |
| 10 | `GlobalExceptionHandlerTest$TraceIdHandling` | 3 | 3 | 0 | 0 | 0.036s |
| 11 | `GlobalExceptionHandlerTest$GenericHandling` | 2 | 2 | 0 | 0 | 0.048s |
| 12 | `GlobalExceptionHandlerTest$IntegrityHandling` | 1 | 1 | 0 | 0 | 0.030s |
| 13 | `GlobalExceptionHandlerTest$NotReadableHandling` | 1 | 1 | 0 | 0 | 0.022s |
| 14 | `GlobalExceptionHandlerTest$ValidationHandling` | 2 | 2 | 0 | 0 | 0.041s |
| 15 | `GlobalExceptionHandlerTest$ApiExceptionHandling` | 6 | 6 | 0 | 0 | 0.051s |
| 16 | `CourtRequestTest` | 9 | 9 | 0 | 0 | 0.853s |
| 17 | `RuleEngineTest$ContextRules` | 3 | 3 | 0 | 0 | 0.018s |
| 18 | `RuleEngineTest$ShortCircuit` | 1 | 1 | 0 | 0 | 0.011s |
| 19 | `RuleEngineTest$EmptyRules` | 1 | 1 | 0 | 0 | 0.005s |
| 20 | `RuleEngineTest$MiddleFails` | 2 | 2 | 0 | 0 | 0.019s |
| 21 | `RuleEngineTest$FirstFails` | 1 | 1 | 0 | 0 | 0.007s |
| 22 | `RuleEngineTest$AllPass` | 2 | 2 | 0 | 0 | 0.019s |
| 23 | `ValidationResultTest$ErrorRecord` | 3 | 3 | 0 | 0 | 0.102s |
| 24 | `ValidationResultTest$FailResult` | 3 | 3 | 0 | 0 | 0.013s |
| 25 | `ValidationResultTest$OkResult` | 3 | 3 | 0 | 0 | 0.014s |
| 26 | `CourtServiceTest` | 4 | 4 | 0 | 0 | 0.773s |
| 27 | `CourtMapperTest` | 2 | 2 | 0 | 0 | 0.032s |
| | **Tổng (test đang hoạt động)** | **72** | **72** | **0** | **0** | |

### 2.2 Các Test Bị Bỏ Qua (24)

Đây là các test khung (scaffold) cho các module chưa được triển khai:

| Module | Các lớp bị bỏ qua |
|--------|--------------------|
| Auth | `AuthControllerTest`, `AuthServiceTest`, `AuthTest`, `AuthEntityTest` |
| Booking | `BookingControllerTest`, `BookingServiceTest`, `BookingTest`, `BookingEntityTest` |
| Club | `ClubControllerTest`, `ClubServiceTest`, `ClubTest`, `ClubEntityTest` |
| Court | `CourtControllerTest` (khung), `CourtServiceTest` (khung), `CourtTest`, `CourtEntityTest` |
| Maintenance | `MaintenanceControllerTest`, `MaintenanceServiceTest`, `MaintenanceTest`, `MaintenanceEntityTest` |
| Membership | `MembershipControllerTest`, `MembershipServiceTest`, `MembershipTest`, `MembershipEntityTest` |

### 2.3 Phạm Vi Kiểm Thử Đơn Vị Theo Thành Phần

| Thành phần | Nội dung kiểm thử |
|------------|-------------------|
| **SecurityConfig** | CORS origins, methods, headers, credentials; tạo filter chain bean |
| **ApiException** | 4 lớp exception con (BadRequest, NotFound, Conflict, InternalServer): mã HTTP, mã lỗi, thông báo, details map, kế thừa |
| **GlobalExceptionHandler** | Lỗi validation (400), JSON sai định dạng (400), vi phạm ràng buộc DB (409), lỗi chung fallback (500), trace ID, cấu trúc response |
| **CourtRequest** | Bean validation: `@NotNull`, `@NotBlank`, `@Size`, `@Digits`, `@DecimalMin/Max`, `@PositiveOrZero` cho tất cả các trường |
| **RuleEngine** | Tất cả đạt, lỗi đầu tiên, lỗi ở giữa, ngắn mạch (short-circuit), rules rỗng, truyền context |
| **ValidationResult** | Kết quả OK, kết quả lỗi, error record |
| **CourtService** | Tạo, cập nhật (thành công + không tìm thấy), xóa qua mocked repository |
| **CourtMapper** | Chuyển đổi request → entity, entity → response |

### 2.4 Cách Chạy

```bash
mvn clean test
```

---

## 3. Kiểm Thử API (Postman)

**Collection:** `backend/tests/badminton_test.postman_collection.json`  
**Endpoint:** `localhost:8080/api/courts`  
**Tổng số test case:** 17

### 3.1 Tổng Hợp Kết Quả

| TC | Tên | Kết quả |
|----|-----|---------|
| TC01 | Tạo sân (happy path) | **FAIL** |
| TC02 | Cập nhật sân (happy path) | PASS |
| TC03 | Xóa sân (happy path) | PASS |
| TC04 | Tạo sân - tên trống | PASS |
| TC05 | Tạo sân - thiếu ownerUserId | PASS |
| TC06 | Tạo sân - thiếu addressLine | PASS |
| TC07 | Tạo sân - hourlyRate âm | PASS |
| TC08 | Tạo sân - latitude ngoài phạm vi | PASS |
| TC09 | Tạo sân - longitude ngoài phạm vi | PASS |
| TC10 | Tạo sân - nhiều lỗi cùng lúc | PASS |
| TC11 | Tạo sân - JSON không hợp lệ | PASS |
| TC12 | Tạo sân - body rỗng | PASS |
| TC13 | Cập nhật sân - ID không tồn tại | PASS |
| TC14 | Tạo sân - chỉ trường bắt buộc | **FAIL** |
| TC15 | Dọn dẹp TC14 | PASS |
| TC16 | Tạo sân - giá trị biên lat/lng | **FAIL** |
| TC17 | Dọn dẹp TC16 | PASS |

### 3.2 Chi Tiết Test Case

#### 3.2.1 Happy Path (TC01 – TC03)

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC01 | Tạo sân | POST | `/api/courts` | Status 201, thời gian < 2s, Content-Type JSON, cấu trúc response (code/status/details), đầy đủ các trường, giá trị khớp request, ID là UUID hợp lệ | **FAIL** |
| TC02 | Cập nhật sân | PUT | `/api/courts/{{court_id}}` | Status 200/201, thời gian < 2s, tên đã đổi, hourlyRate đã đổi, isPublic đã đổi, amenities đã cập nhật, ID khớp | PASS |
| TC03 | Xóa sân | DELETE | `/api/courts/{{court_id}}` | Status 200/204, thời gian < 2s | PASS |

#### 3.2.2 Lỗi Validation (TC04 – TC10)

| TC | Tên | Phương thức | Endpoint | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả |
|----|-----|-------------|----------|-------------------|-------------------|---------|
| TC04 | Tên trống | POST | `/api/courts` | `name: ""` | 400, VALIDATION_ERROR, fieldErrors chứa `name` = "Court name is required" | PASS |
| TC05 | Thiếu ownerUserId | POST | `/api/courts` | không có `ownerUserId` | 400, VALIDATION_ERROR, fieldErrors chứa `ownerUserId` = "Owner user id is required" | PASS |
| TC06 | addressLine rỗng | POST | `/api/courts` | `addressLine: ""` | 400, fieldErrors chứa `addressLine` = "Address line is required" | PASS |
| TC07 | hourlyRate âm | POST | `/api/courts` | `hourlyRate: -50000` | 400, fieldErrors chứa `hourlyRate` = "Hourly rate must be >= 0" | PASS |
| TC08 | Latitude ngoài phạm vi | POST | `/api/courts` | `latitude: 999.0` | 400, fieldErrors chứa lỗi `latitude` | PASS |
| TC09 | Longitude ngoài phạm vi | POST | `/api/courts` | `longitude: 999.0` | 400, fieldErrors chứa lỗi `longitude` | PASS |
| TC10 | Nhiều lỗi cùng lúc | POST | `/api/courts` | `name: ""`, `addressLine: ""`, `hourlyRate: -1`, thiếu `ownerUserId` | 400, VALIDATION_ERROR, fieldErrors.length > 1 | PASS |

#### 3.2.3 Edge Cases & JSON Không Hợp Lệ (TC11 – TC17)

| TC | Tên | Phương thức | Endpoint | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả |
|----|-----|-------------|----------|-------------------|-------------------|---------|
| TC11 | JSON không hợp lệ | POST | `/api/courts` | `{ this is not valid json }` | 400, code = "BAD_REQUEST" | PASS |
| TC12 | Body rỗng | POST | `/api/courts` | chuỗi rỗng | 400 | PASS |
| TC13 | ID không tồn tại | PUT | `/api/courts/00000000-...` | body hợp lệ, UUID giả | 400, message chứa "Court not found" | PASS |
| TC14 | Chỉ trường bắt buộc | POST | `/api/courts` | chỉ các trường bắt buộc, `hourlyRate: 0` | 201, giá trị mặc định được áp dụng (isPublic = true) | **FAIL** |
| TC15 | Dọn dẹp TC14 | DELETE | `/api/courts/{{minimal_court_id}}` | — | 200/204 | PASS |
| TC16 | Giá trị biên lat/lng | POST | `/api/courts` | `latitude: 90.0`, `longitude: -180.0` | 201, giá trị biên được chấp nhận | **FAIL** |
| TC17 | Dọn dẹp TC16 | DELETE | `/api/courts/{{boundary_court_id}}` | — | 200/204 | PASS |

### 3.3 Chi Tiết Lỗi (TC01, TC14, TC16)

Các test case liên quan đến chức năng **Tạo Sân (Create Court)** đều gặp lỗi chung về mã trạng thái HTTP.

| Mã TC | Mô tả | Lỗi Assertion | Nguyên nhân dự đoán |
|-------|-------|---------------|---------------------|
| **TC01** | Tạo sân (happy path) | `Expected status code 201 but got 200` | API trả về 200 OK thay vì 201 Created. |
| **TC14** | Tạo sân (chỉ trường bắt buộc) | `Expected status code 201 but got 200` | Tương tự TC01 - trả về 200 thay vì 201. |
| **TC16** | Tạo sân (giá trị biên) | `Expected status code 201 but got 200` | Tương tự TC01 và TC14. |

### 3.4 Cách Chạy

```bash
# Sử dụng Newman (CLI)
npm install -g newman
newman run backend/tests/badminton_test.postman_collection.json

# Hoặc import vào Postman GUI và dùng Collection Runner
```

---

## 4. Vấn Đề & Ghi Nhận

| # | Mức độ | Mô tả |
|---|--------|-------|
| 1 | **Cao** | **Lỗi Status Code 201/200:** TC01, TC14, TC16 thất bại do API trả về **200 OK** thay vì **201 Created** như kỳ vọng chuẩn RESTful. Cần sửa đổi Controller để trả về đúng mã 201 khi tạo mới. |
| 2 | Thông tin | 24 test khung bị bỏ qua — các module Auth, Booking, Club, Maintenance, Membership chưa được triển khai |
| 3 | Cảnh báo | Cảnh báo JVM về dynamic agent loading (ByteBuddy) — chỉ là cảnh báo, không ảnh hưởng kết quả test |
| 4 | Thông tin | `CourtService.updateCourt()` sử dụng `System.out.println` để debug — nên thay bằng logging framework trước khi đưa lên production |

---

## 5. Kết Luận

- **Unit test:** Tất cả **72 test đơn vị đạt** với 0 lỗi. Phần kiểm thử đơn vị ổn định.
- **API test:** **14/17 test đạt**.
- **Các lỗi chính:** Có 3 test thất bại (**TC01, TC14, TC16**) đều liên quan đến endpoint **POST /api/courts**. Nguyên nhân được xác định là do API trả về mã **200** thay vì **201**.
- **Khuyến nghị:** Cần cập nhật `CourtController` để return `HttpStatus.CREATED` (201) thay vì `HttpStatus.OK` (200) mặc định, sau đó chạy lại test suite.
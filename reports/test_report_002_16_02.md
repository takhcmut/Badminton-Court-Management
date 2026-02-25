# Báo Cáo Tổng Hợp Kiểm Thử #002

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-002  
**Ngày:** 16/02/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot, Maven Surefire 3.2.5, Postman/Newman  
**Phạm vi kiểm thử:** Module Court (Tạo, Cập nhật, Xóa, Xem Sân cho User/Owner), cấu hình bảo mật, xử lý ngoại lệ, engine quy tắc, validation result

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **KHÔNG ĐẠT** (Một số API test lỗi) |
| **Unit Tests (JUnit)** | 105 đạt, 0 lỗi, 22 bỏ qua |
| **API Tests (Postman)** | 84 test assertion đạt, 9 test assertion lỗi |
| **Tổng thời gian (JUnit)** | ~14.7 giây |

---

## 2. Kiểm Thử Đơn Vị (JUnit 5 + Maven Surefire)

**Lệnh chạy:** `mvn test`  
**Tổng cộng:** 127 test — **105 đạt**, **0 lỗi**, **0 ngoại lệ**, **22 bỏ qua**

### 2.1 Kết Quả Chi Tiết Theo Lớp Test

| # | Lớp Test | Chạy | Đạt | Lỗi | Bỏ qua | Thời gian |
|---|----------|------|-----|-----|--------|-----------|
| 1 | `BadmintonClubApplicationTest` | 1 | 1 | 0 | 0 | 0.100s |
| 2 | `SecurityConfigTest$CorsTests` | 7 | 7 | 0 | 0 | 0.325s |
| 3 | `SecurityConfigTest$FilterChainTests` | 1 | 1 | 0 | 0 | 0.031s |
| 4 | `ApiExceptionTest$EdgeCases` | 3 | 3 | 0 | 0 | 0.038s |
| 5 | `ApiExceptionTest$InternalServerTests` | 2 | 2 | 0 | 0 | 0.016s |
| 6 | `ApiExceptionTest$ConflictTests` | 2 | 2 | 0 | 0 | 0.012s |
| 7 | `ApiExceptionTest$NotFoundTests` | 2 | 2 | 0 | 0 | 0.018s |
| 8 | `ApiExceptionTest$BadRequestTests` | 3 | 3 | 0 | 0 | 0.023s |
| 9 | `GlobalExceptionHandlerTest$ResponseStructure` | 2 | 2 | 0 | 0 | 1.594s |
| 10 | `GlobalExceptionHandlerTest$TraceIdHandling` | 3 | 3 | 0 | 0 | 0.031s |
| 11 | `GlobalExceptionHandlerTest$GenericHandling` | 2 | 2 | 0 | 0 | 0.028s |
| 12 | `GlobalExceptionHandlerTest$IntegrityHandling` | 1 | 1 | 0 | 0 | 0.021s |
| 13 | `GlobalExceptionHandlerTest$NotReadableHandling` | 1 | 1 | 0 | 0 | 0.038s |
| 14 | `GlobalExceptionHandlerTest$ValidationHandling` | 2 | 2 | 0 | 0 | 0.071s |
| 15 | `GlobalExceptionHandlerTest$ApiExceptionHandling` | 6 | 6 | 0 | 0 | 0.074s |
| 16 | `CourtRequestTest` | 9 | 9 | 0 | 0 | 0.583s |
| 17 | `RuleEngineTest$ContextRules` | 3 | 3 | 0 | 0 | 0.021s |
| 18 | `RuleEngineTest$ShortCircuit` | 1 | 1 | 0 | 0 | 0.002s |
| 19 | `RuleEngineTest$EmptyRules` | 1 | 1 | 0 | 0 | 0.006s |
| 20 | `RuleEngineTest$MiddleFails` | 2 | 2 | 0 | 0 | 0.020s |
| 21 | `RuleEngineTest$FirstFails` | 1 | 1 | 0 | 0 | 0.006s |
| 22 | `RuleEngineTest$AllPass` | 2 | 2 | 0 | 0 | 0.009s |
| 23 | `ValidationResultTest$ErrorRecord` | 3 | 3 | 0 | 0 | 0.046s |
| 24 | `ValidationResultTest$FailResult` | 3 | 3 | 0 | 0 | 0.026s |
| 25 | `ValidationResultTest$OkResult` | 3 | 3 | 0 | 0 | 0.021s |
| 26 | `CourtControllerTest$CreateCourtTests` | 7 | 7 | 0 | 0 | 3.578s |
| 27 | `CourtControllerTest$UpdateCourtTests` | 2 | 2 | 0 | 0 | 0.065s |
| 28 | `CourtControllerTest$DeleteCourtTests` | 1 | 1 | 0 | 0 | 0.083s |
| 29 | `CourtControllerTest$GetCourtsForUserTests` | 2 | 2 | 0 | 0 | 0.064s |
| 30 | `CourtControllerTest$GetCourtsForOwnerTests` | 2 | 2 | 0 | 0 | 0.115s |
| 31 | `CourtServiceTest` | 4 | 4 | 0 | 0 | 0.281s |
| 32 | `CourtEntityTest$AllArgsConstructorTests` | 1 | 1 | 0 | 0 | 0.026s |
| 33 | `CourtEntityTest$CourtStatusTests` | 3 | 3 | 0 | 0 | 0.027s |
| 34 | `CourtEntityTest$DefaultValuesTests` | 4 | 4 | 0 | 0 | 0.026s |
| 35 | `CourtEntityTest$LifecycleCallbackTests` | 3 | 3 | 0 | 0 | 0.035s |
| 36 | `CourtEntityTest$SetterGetterTests` | 8 | 8 | 0 | 0 | 0.047s |
| 37 | `CourtMapperTest` | 2 | 2 | 0 | 0 | 0.000s |
| | **Tổng (test đang hoạt động)** | **105** | **105** | **0** | **0** | |

### 2.2 Các Test Bị Bỏ Qua (22)

Đây là các test khung (scaffold) cho các module chưa được triển khai:

| Module | Các lớp bị bỏ qua |
|--------|--------------------|
| Auth | `AuthControllerTest`, `AuthServiceTest`, `AuthTest`, `AuthEntityTest` |
| Booking | `BookingControllerTest`, `BookingServiceTest`, `BookingTest`, `BookingEntityTest` |
| Club | `ClubControllerTest`, `ClubServiceTest`, `ClubTest`, `ClubEntityTest` |
| Court | `CourtTest`, `CourtRepositoryTest` |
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
| **CourtController** | Tạo sân (valid + 6 validation cases), cập nhật (valid + invalid), xóa, lấy danh sách sân cho User (có dữ liệu + rỗng), lấy danh sách sân cho Owner (có dữ liệu + rỗng) |
| **CourtService** | Tạo, cập nhật (thành công + không tìm thấy), xóa qua mocked repository |
| **CourtEntity** | AllArgsConstructor, CourtStatus enum, default values, lifecycle callbacks, setter/getter |
| **CourtMapper** | Chuyển đổi request → entity, entity → response |

### 2.4 Cách Chạy

```bash
mvn clean test
```

---

## 3. Kiểm Thử API (Postman)

**Thư mục:** `backend/tests/court/`  
**Endpoint:** `localhost:8080/api/courts`

### 3.1 Collection A: Create-Edit-Delete Tests

**File Collection:** `backend/tests/court/create-edit-delete/badminton_test.postman_collection.json`  
**File Kết quả:** `Court API - Create-Edit-Delete Tests.postman_test_run.json`  
**Thời gian chạy:** 2026-02-16T08:35:42Z  
**Tổng số test case:** 17 | **Đạt:** 43 assertion | **Lỗi:** 1 assertion

#### Tổng Hợp Kết Quả

| TC | Tên | Kết quả |
|----|-----|---------|
| TC01 | Tạo sân (happy path) | **FAIL** (1 assertion) |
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
| TC14 | Tạo sân - chỉ trường bắt buộc | PASS |
| TC15 | Dọn dẹp TC14 | PASS |
| TC16 | Tạo sân - giá trị biên lat/lng | PASS |
| TC17 | Dọn dẹp TC16 | PASS |

#### Chi Tiết Test Case

##### Happy Path (TC01 – TC03)

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC01 | Tạo sân | POST | `/api/courts` | Status 201, thời gian < 2s, Content-Type JSON, cấu trúc response (code/status/details), đầy đủ các trường, giá trị khớp request, ID là UUID hợp lệ | **FAIL** |
| TC02 | Cập nhật sân | PUT | `/api/courts/{{court_id}}` | Status 200/201, thời gian < 2s, tên đã đổi, hourlyRate đã đổi, isPublic đã đổi, amenities đã cập nhật, ID khớp | PASS |
| TC03 | Xóa sân | DELETE | `/api/courts/{{court_id}}` | Status 200/204, thời gian < 2s | PASS |

##### Lỗi Validation (TC04 – TC12)

| TC | Tên | Phương thức | Endpoint | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả |
|----|-----|-------------|----------|-------------------|-------------------|---------|
| TC04 | Tên trống | POST | `/api/courts` | `name: ""` | 400, VALIDATION_ERROR, fieldErrors chứa `name` | PASS |
| TC05 | Thiếu ownerUserId | POST | `/api/courts` | không có `ownerUserId` | 400, VALIDATION_ERROR, fieldErrors chứa `ownerUserId` | PASS |
| TC06 | addressLine rỗng | POST | `/api/courts` | `addressLine: ""` | 400, fieldErrors chứa `addressLine` | PASS |
| TC07 | hourlyRate âm | POST | `/api/courts` | `hourlyRate: -50000` | 400, fieldErrors chứa `hourlyRate` | PASS |
| TC08 | Latitude ngoài phạm vi | POST | `/api/courts` | `latitude: 999.0` | 400, fieldErrors chứa lỗi `latitude` | PASS |
| TC09 | Longitude ngoài phạm vi | POST | `/api/courts` | `longitude: 999.0` | 400, fieldErrors chứa lỗi `longitude` | PASS |
| TC10 | Nhiều lỗi cùng lúc | POST | `/api/courts` | `name: ""`, `addressLine: ""`, `hourlyRate: -1`, thiếu `ownerUserId` | 400, VALIDATION_ERROR, fieldErrors.length > 1 | PASS |
| TC11 | JSON không hợp lệ | POST | `/api/courts` | `{ this is not valid json }` | 400, code = "BAD_REQUEST" | PASS |
| TC12 | Body rỗng | POST | `/api/courts` | chuỗi rỗng | 400 | PASS |

##### Edge Cases (TC13 – TC17)

| TC | Tên | Phương thức | Endpoint | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả |
|----|-----|-------------|----------|-------------------|-------------------|---------|
| TC13 | ID không tồn tại | PUT | `/api/courts/00000000-...` | body hợp lệ, UUID giả | 400, message chứa "Court not found" | PASS |
| TC14 | Chỉ trường bắt buộc | POST | `/api/courts` | chỉ các trường bắt buộc, `hourlyRate: 0` | 201, giá trị mặc định được áp dụng | PASS |
| TC15 | Dọn dẹp TC14 | DELETE | `/api/courts/{{minimal_court_id}}` | — | 200/204 | PASS |
| TC16 | Giá trị biên lat/lng | POST | `/api/courts` | `latitude: 90.0`, `longitude: -180.0` | 201, giá trị biên được chấp nhận | PASS |
| TC17 | Dọn dẹp TC16 | DELETE | `/api/courts/{{boundary_court_id}}` | — | 200/204 | PASS |

#### Chi Tiết Lỗi (TC01)

| Mã TC | Mô tả | Lỗi Assertion | Nguyên nhân dự đoán |
|-------|-------|---------------|---------------------|
| **TC01** | Tạo sân (happy path) | `Response time < 2s` — Thời gian phản hồi 2541ms > 2000ms | Lần gọi đầu tiên chậm do Spring cold start trên server. Logic API vẫn đúng. |

---

### 3.2 Collection B: Get Courts Tests

**File Collection:** `backend/tests/court/get-courts/badminton_test.postman_collection.json`  
**File Kết quả:** `Court API - Get Courts Tests.postman_test_run.json`  
**Thời gian chạy:** 2026-02-15T05:44:16Z  
**Tổng số test case:** 9 (3 setup + 6 TC) | **Đạt:** 22 assertion | **Lỗi:** 2 assertion

#### Tổng Hợp Kết Quả

| TC | Tên | Kết quả |
|----|-----|---------|
| Setup | Tạo sân cho Owner A (public) | PASS |
| Setup | Tạo sân cho Owner A (private) | PASS |
| Setup | Tạo sân cho Owner B | PASS |
| TC01 | Admin lấy tất cả sân từ mọi owner | **FAIL** (1 assertion) |
| TC02 | Admin thấy sân từ nhiều owner | PASS |
| TC03 | Owner A chỉ lấy sân của mình | PASS |
| TC04 | Owner B chỉ lấy sân của mình | PASS |
| TC05 | Owner không tồn tại trả về danh sách rỗng | PASS |
| TC06 | UUID owner không hợp lệ trả về 400 | **FAIL** |
| Cleanup | Xóa sân Owner A Court 1 | PASS |
| Cleanup | Xóa sân Owner A Court 2 | PASS |
| Cleanup | Xóa sân Owner B | PASS |

#### Chi Tiết Test Case

##### Setup (Tạo dữ liệu)

| Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|-----|-------------|----------|----------|---------|
| Tạo sân Owner A (public) | POST | `/api/courts` | Status 201 | PASS |
| Tạo sân Owner A (private) | POST | `/api/courts` | Status 201 | PASS |
| Tạo sân Owner B | POST | `/api/courts` | Status 201 | PASS |

##### Xem Sân (TC01 – TC06)

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC01 | Admin lấy tất cả sân | GET | `/api/courts` | Status 200, thời gian < 2s, Content-Type JSON, cấu trúc response, ≥ 3 sân | **FAIL** |
| TC02 | Sân từ nhiều owner | GET | `/api/courts` | Status 200, chứa sân Owner A, chứa sân Owner B | PASS |
| TC03 | Owner A chỉ thấy sân mình | GET | `/api/courts/owner/{{ownerA}}` | Status 200, thời gian < 2s, cấu trúc response, đúng 2 sân | PASS |
| TC04 | Owner B chỉ thấy sân mình | GET | `/api/courts/owner/{{ownerB}}` | Status 200, đúng 1 sân | PASS |
| TC05 | Owner không tồn tại | GET | `/api/courts/owner/{{fakeId}}` | Status 200, mảng rỗng | PASS |
| TC06 | UUID không hợp lệ | GET | `/api/courts/owner/invalid-uuid` | Status 400, thời gian < 2s | **FAIL** |

#### Chi Tiết Lỗi (TC01, TC06)

| Mã TC | Mô tả | Lỗi Assertion | Nguyên nhân dự đoán |
|-------|-------|---------------|---------------------|
| **TC01** | Admin lấy tất cả sân | `Returns at least 3 courts (all created)` — Không đủ 3 sân | API GET `/api/courts` chỉ trả về sân public (`isPublic = true`), trong khi test tạo 1 sân private. |
| **TC06** | UUID không hợp lệ | `Status code is 400` — Nhận 500 thay vì 400 | Thiếu xử lý `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler`. |

---

### 3.3 Collection C: Error Handling Tests

**File Collection:** `backend/tests/court/error-handling/badminton_test.postman_collection.json`  
**File Kết quả:** `Court API - Error Handling Tests.postman_test_run.json`  
**Thời gian chạy:** 2026-02-15T05:13:01Z  
**Tổng số test case:** 11 (+ 4 cleanup) | **Đạt:** 19 assertion | **Lỗi:** 6 assertion

#### Tổng Hợp Kết Quả

| TC | Tên | Kết quả |
|----|-----|---------|
| TC01 | Cập nhật sân không tồn tại → 404 | **FAIL** (3 assertion) |
| TC02 | Xóa sân không tồn tại → 404 | **FAIL** (2 assertion) |
| TC03 | UUID không hợp lệ trong path → 400 | **FAIL** (1 assertion) |
| TC04 | JSON body không hợp lệ → 400 | PASS |
| TC05 | Request body rỗng → 400 | PASS |
| TC06 | ownerUserId format sai → 400 | PASS |
| TC07 | Nhiều lỗi validation | PASS |
| TC08 | Tên dài tối đa (200 ký tự) | PASS |
| TC09 | Giá trị biên latitude (90, -90) | PASS |
| TC10 | hourlyRate = 0 (hợp lệ) | PASS |
| TC11 | Amenities JSON phức tạp | PASS |
| Cleanup | Xóa Long name / Boundary / Free / Complex court | PASS |

#### Chi Tiết Test Case

##### Error Cases (TC01 – TC03)

| TC | Tên | Phương thức | Endpoint | Kết quả mong đợi | Thực tế | Kết quả |
|----|-----|-------------|----------|-------------------|---------|---------|
| TC01 | Cập nhật sân không tồn tại | PUT | `/api/courts/00000000-...` | 404, status 404, code NOT_FOUND | 400 Bad Request | **FAIL** |
| TC02 | Xóa sân không tồn tại | DELETE | `/api/courts/00000000-...` | 404, code NOT_FOUND | 200 OK | **FAIL** |
| TC03 | UUID không hợp lệ | PUT | `/api/courts/not-a-valid-uuid` | 400 | 500 Internal Server Error | **FAIL** |

##### Validation & Edge Cases (TC04 – TC11)

| TC | Tên | Phương thức | Endpoint | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả |
|----|-----|-------------|----------|-------------------|-------------------|---------|
| TC04 | JSON không hợp lệ | POST | `/api/courts` | JSON sai cú pháp | 400, BAD_REQUEST | PASS |
| TC05 | Body rỗng | POST | `/api/courts` | rỗng | 400 | PASS |
| TC06 | ownerUserId sai format | POST | `/api/courts` | `ownerUserId: "not-uuid"` | 400 | PASS |
| TC07 | Nhiều lỗi validation | POST | `/api/courts` | nhiều trường sai | 400, VALIDATION_ERROR, nhiều fieldErrors | PASS |
| TC08 | Tên 200 ký tự | POST | `/api/courts` | name dài 200 chars | 201 | PASS |
| TC09 | Latitude biên (90) | POST | `/api/courts` | `latitude: 90` | 201 | PASS |
| TC10 | hourlyRate = 0 | POST | `/api/courts` | `hourlyRate: 0` | 201 | PASS |
| TC11 | Amenities phức tạp | POST | `/api/courts` | JSON lồng phức tạp | 201, amenities lưu đúng | PASS |

#### Chi Tiết Lỗi (TC01, TC02, TC03)

| Mã TC | Mô tả | Lỗi Assertion | Nguyên nhân dự đoán |
|-------|-------|---------------|---------------------|
| **TC01** | Cập nhật sân không tồn tại | `Expected 404 but got 400` | API trả về 400 (BadRequest) thay vì 404 (NotFound). Service ném `BadRequestException` thay vì `NotFoundException`. |
| **TC02** | Xóa sân không tồn tại | `Expected 404 but got 200` | API không kiểm tra sự tồn tại trước khi xóa, luôn trả về 200 OK. |
| **TC03** | UUID không hợp lệ | `Expected 400 but got 500` | Thiếu xử lý `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler`. |

---

### 3.4 Cách Chạy

```bash
# Cho test data vào cơ sở dữ liệu
psql -U postgres -d badminton_club -f scripts/db/test_data.sql
```

```bash
# Sử dụng Newman (CLI)
npm install -g newman
newman run backend/tests/court/create-edit-delete/badminton_test.postman_collection.json
newman run backend/tests/court/get-courts/badminton_test.postman_collection.json
newman run backend/tests/court/error-handling/badminton_test.postman_collection.json

# Hoặc import vào Postman GUI và dùng Collection Runner
```

---

## 4. Vấn Đề & Ghi Nhận

| # | Mức độ | Mô tả |
|---|--------|-------|
| 1 | **Cao** | **UUID không hợp lệ trả 500:** TC03 (Error Handling) và TC06 (Get Courts) — UUID string không hợp lệ gây `500 Internal Server Error` thay vì `400 Bad Request`. Cần thêm xử lý `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler`. |
| 2 | **Cao** | **Xóa sân không tồn tại không trả 404:** TC02 (Error Handling) — `DELETE /api/courts/{id}` luôn trả 200 OK dù sân không tồn tại. Cần thêm kiểm tra tồn tại trong `CourtService.deleteCourt()`. |
| 3 | **Trung bình** | **Cập nhật sân không tồn tại trả 400 thay vì 404:** TC01 (Error Handling) — API trả về `BadRequest` thay vì `NotFound`. Cần sửa exception type trong `CourtService.updateCourt()`. |
| 4 | Thông tin | 22 test khung bị bỏ qua — các module Auth, Booking, Club, Maintenance, Membership chưa được triển khai |
| 5 | Cảnh báo | Cảnh báo JVM về dynamic agent loading (ByteBuddy) — chỉ là cảnh báo, không ảnh hưởng kết quả test |
| 6 | Thông tin | `CourtService.updateCourt()` sử dụng `System.out.println` để debug — nên thay bằng logging framework trước khi đưa lên production |

---

## 5. So Sánh Với Báo Cáo #001 (13/02/2026)

| Chỉ số | TSR-001 (13/02) | TSR-002 (16/02) | Thay đổi |
|--------|-----------------|-----------------|----------|
| Unit Tests đạt | 72 | 105 | +33 ↑ |
| Unit Tests bỏ qua | 24 | 22 | -2 ↓ |
| API Collections | 1 | 3 | +2 ↑ |
| API Assertions đạt | 14 | 84 | +70 ↑ |
| API Assertions lỗi | 3 | 9 | +6 ↑ (phạm vi test mở rộng) |
| Lỗi Create Court 201/200 | Có (TC01, TC14, TC16) | **Đã sửa** | ✓ |
| CourtController Test | Bỏ qua (khung) | 14 test đạt | Mới ↑ |
| CourtEntity Test | Bỏ qua (khung) | 19 test đạt | Mới ↑ |
| View API Tests (User/Owner) | Chưa có | 4 unit + 6 API test | Mới ↑ |

---

## 6. Kết Luận

- **Unit test:** Tất cả **105 test đơn vị đạt** với 0 lỗi (tăng 33 test so với TSR-001). Phần kiểm thử đơn vị ổn định, đã bổ sung test cho `CourtController`, `CourtEntity`, và View APIs.
- **API test:** **84/93 assertion đạt** trên 3 collection (Create-Edit-Delete, Get Courts, Error Handling).
- **Các lỗi chính đã sửa từ TSR-001:** Lỗi status code 201/200 khi tạo sân (TC01, TC14, TC16) đã được khắc phục.
- **Các lỗi còn lại:** UUID không hợp lệ gây 500 (cần xử lý exception), xóa sân không tồn tại không trả 404, cập nhật sân không tồn tại trả 400 thay vì 404.
- **Khuyến nghị:**
  1. Thêm handler cho `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler` để trả 400 khi UUID sai format.
  2. Thêm kiểm tra tồn tại trong `CourtService.deleteCourt()` và ném `NotFoundException`.
  3. Sửa `CourtService.updateCourt()` ném `NotFoundException` thay vì `BadRequestException`.

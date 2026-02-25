# Báo Cáo Tổng Hợp Kiểm Thử #003

**Dự án:** Badminton Club Backend  
**Mã báo cáo:** TSR-003  
**Ngày:** 25/02/2026  
**Người kiểm thử:** Team  
**Phiên bản:** badminton-club-backend 1.0.0  
**Môi trường:** Java 21, Spring Boot 3.3.5, Maven Surefire 3.2.5, Postman/Newman  
**Phạm vi kiểm thử:** Module Court (Tạo, Cập nhật, Xóa, Xem Sân cho User/Owner với phân trang & lọc), cấu hình bảo mật, xử lý ngoại lệ, engine quy tắc, validation result

---

## 1. Tổng Quan

| Chỉ số | Giá trị |
|--------|---------|
| **Kết quả chung** | **KHÔNG ĐẠT** (Một số API test lỗi) |
| **Unit Tests (JUnit)** | 107 đạt, 0 lỗi, 22 bỏ qua |
| **API Tests (Postman)** | 91 test assertion đạt, 10 test assertion lỗi |
| **Tổng thời gian (JUnit)** | ~23.2 giây |

---

## 2. Kiểm Thử Đơn Vị (JUnit 5 + Maven Surefire)

**Lệnh chạy:** `mvn test`  
**Tổng cộng:** 129 test — **107 đạt**, **0 lỗi**, **0 ngoại lệ**, **22 bỏ qua**

### 2.1 Kết Quả Chi Tiết Theo Lớp Test

| # | Lớp Test | Chạy | Đạt | Lỗi | Bỏ qua | Thời gian |
|---|----------|------|-----|-----|--------|-----------|
| 1 | `BadmintonClubApplicationTest` | 1 | 1 | 0 | 0 | 0.200s |
| 2 | `SecurityConfigTest$CorsTests` | 7 | 7 | 0 | 0 | 0.395s |
| 3 | `SecurityConfigTest$FilterChainTests` | 1 | 1 | 0 | 0 | 0.016s |
| 4 | `ApiExceptionTest$BadRequestTests` | 3 | 3 | 0 | 0 | 0.068s |
| 5 | `ApiExceptionTest$ConflictTests` | 2 | 2 | 0 | 0 | 0.000s |
| 6 | `ApiExceptionTest$EdgeCases` | 3 | 3 | 0 | 0 | 0.016s |
| 7 | `ApiExceptionTest$InternalServerTests` | 2 | 2 | 0 | 0 | 0.010s |
| 8 | `ApiExceptionTest$NotFoundTests` | 2 | 2 | 0 | 0 | 0.019s |
| 9 | `GlobalExceptionHandlerTest$ApiExceptionHandling` | 6 | 6 | 0 | 0 | 2.170s |
| 10 | `GlobalExceptionHandlerTest$GenericHandling` | 2 | 2 | 0 | 0 | 0.027s |
| 11 | `GlobalExceptionHandlerTest$IntegrityHandling` | 1 | 1 | 0 | 0 | 0.013s |
| 12 | `GlobalExceptionHandlerTest$NotReadableHandling` | 1 | 1 | 0 | 0 | 0.017s |
| 13 | `GlobalExceptionHandlerTest$ResponseStructure` | 2 | 2 | 0 | 0 | 0.053s |
| 14 | `GlobalExceptionHandlerTest$TraceIdHandling` | 3 | 3 | 0 | 0 | 0.048s |
| 15 | `GlobalExceptionHandlerTest$ValidationHandling` | 2 | 2 | 0 | 0 | 0.061s |
| 16 | `CourtRequestTest` | 9 | 9 | 0 | 0 | 1.004s |
| 17 | `RuleEngineTest$AllPass` | 2 | 2 | 0 | 0 | 0.014s |
| 18 | `RuleEngineTest$ContextRules` | 3 | 3 | 0 | 0 | 0.028s |
| 19 | `RuleEngineTest$EmptyRules` | 1 | 1 | 0 | 0 | 0.018s |
| 20 | `RuleEngineTest$FirstFails` | 1 | 1 | 0 | 0 | 0.013s |
| 21 | `RuleEngineTest$MiddleFails` | 2 | 2 | 0 | 0 | 0.049s |
| 22 | `RuleEngineTest$ShortCircuit` | 1 | 1 | 0 | 0 | 0.087s |
| 23 | `ValidationResultTest$ErrorRecord` | 3 | 3 | 0 | 0 | 0.112s |
| 24 | `ValidationResultTest$FailResult` | 3 | 3 | 0 | 0 | 0.013s |
| 25 | `ValidationResultTest$OkResult` | 3 | 3 | 0 | 0 | 0.066s |
| 26 | `CourtControllerTest$CreateCourtTests` | 7 | 7 | 0 | 0 | 5.247s |
| 27 | `CourtControllerTest$UpdateCourtTests` | 2 | 2 | 0 | 0 | 0.126s |
| 28 | `CourtControllerTest$DeleteCourtTests` | 1 | 1 | 0 | 0 | 0.319s |
| 29 | `CourtControllerTest$GetCourtsForUserTests` | 3 | 3 | 0 | 0 | 0.259s |
| 30 | `CourtControllerTest$GetCourtsForOwnerTests` | 3 | 3 | 0 | 0 | 0.663s |
| 31 | `CourtServiceTest` | 4 | 4 | 0 | 0 | 1.497s |
| 32 | `CourtEntityTest$AllArgsConstructorTests` | 1 | 1 | 0 | 0 | 0.009s |
| 33 | `CourtEntityTest$CourtStatusTests` | 3 | 3 | 0 | 0 | 0.027s |
| 34 | `CourtEntityTest$DefaultValuesTests` | 4 | 4 | 0 | 0 | 0.062s |
| 35 | `CourtEntityTest$LifecycleCallbackTests` | 3 | 3 | 0 | 0 | 0.067s |
| 36 | `CourtEntityTest$SetterGetterTests` | 8 | 8 | 0 | 0 | 0.109s |
| 37 | `CourtMapperTest` | 2 | 2 | 0 | 0 | 0.022s |
| | **Tổng (test đang hoạt động)** | **107** | **107** | **0** | **0** | |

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
| **CourtController** | Tạo sân (valid + 6 validation cases), cập nhật (valid + invalid), xóa, lấy danh sách sân cho User (có dữ liệu + rỗng + lọc), lấy danh sách sân cho Owner (có dữ liệu + rỗng + lọc) — hỗ trợ `PagedResponse` mới |
| **CourtService** | Tạo, cập nhật (thành công + không tìm thấy), xóa qua mocked repository — bao gồm mock `ObjectMapper` cho xử lý amenities |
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
**File Kết quả:** `backend/tests/court/create-edit-delete/test_run.json`  
**Thời gian chạy:** 2026-02-25T03:59:07Z  
**Tổng số test case:** 22 (+ 2 cleanup) | **Đạt:** 65 assertion | **Lỗi:** 6 assertion

#### Tổng Hợp Kết Quả

| TC | Tên | Kết quả |
|----|-----|---------|
| TC01 | Tạo sân (happy path) | PASS |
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
| TC13 | Cập nhật sân - ID không tồn tại | **FAIL** (3 assertion) |
| TC14 | Tạo sân - chỉ trường bắt buộc | PASS |
| TC15 | Dọn dẹp TC14 | PASS |
| TC16 | Tạo sân - giá trị biên lat/lng | PASS |
| TC17 | Dọn dẹp TC16 | PASS |
| TC18 | Xóa sân không tồn tại → 404 | **FAIL** (1 assertion) |
| TC19 | UUID không hợp lệ trong path → 400 | **FAIL** (2 assertion) |
| TC20 | ownerUserId format sai → 400 | PASS |
| TC21 | Tên dài tối đa (200 ký tự) | PASS |
| TC22 | Amenities JSON phức tạp | PASS |
| Cleanup | Dọn dẹp Long name court | — (500, không có assertion) |
| Cleanup | Dọn dẹp Complex court | — (500, không có assertion) |

#### Chi Tiết Test Case

##### Happy Path (TC01 – TC03)

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC01 | Tạo sân | POST | `/api/courts` | Status 201, thời gian < 2s, Content-Type JSON, cấu trúc response (code/status/details), đầy đủ các trường, giá trị khớp request, ID là UUID hợp lệ | PASS |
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

##### Edge Cases & Error Handling (TC13 – TC22)

| TC | Tên | Phương thức | Endpoint | Dữ liệu đầu vào | Kết quả mong đợi | Kết quả |
|----|-----|-------------|----------|-------------------|-------------------|---------|
| TC13 | ID không tồn tại | PUT | `/api/courts/00000000-...` | body hợp lệ, UUID giả | 404, status 404, code NOT_FOUND | **FAIL** (nhận 400) |
| TC14 | Chỉ trường bắt buộc | POST | `/api/courts` | chỉ các trường bắt buộc, `hourlyRate: 0` | 201, giá trị mặc định được áp dụng | PASS |
| TC15 | Dọn dẹp TC14 | DELETE | `/api/courts/{{minimal_court_id}}` | — | 200/204 | PASS |
| TC16 | Giá trị biên lat/lng | POST | `/api/courts` | `latitude: 90.0`, `longitude: -180.0` | 201, giá trị biên được chấp nhận | PASS |
| TC17 | Dọn dẹp TC16 | DELETE | `/api/courts/{{boundary_court_id}}` | — | 200/204 | PASS |
| TC18 | Xóa sân không tồn tại | DELETE | `/api/courts/00000000-...` | — | 404 | **FAIL** (nhận 200) |
| TC19 | UUID không hợp lệ | PUT | `/api/courts/not-a-valid-uuid` | body hợp lệ | 400, BAD_REQUEST | **FAIL** (nhận 500) |
| TC20 | ownerUserId sai format | POST | `/api/courts` | `ownerUserId: "not-uuid"` | 400, BAD_REQUEST | PASS |
| TC21 | Tên 200 ký tự | POST | `/api/courts` | name dài 200 chars | 201, tên được lưu đúng | PASS |
| TC22 | Amenities phức tạp | POST | `/api/courts` | JSON lồng phức tạp | 201, amenities lưu đúng | PASS |

#### Chi Tiết Lỗi (TC13, TC18, TC19)

| Mã TC | Mô tả | Lỗi Assertion | Nguyên nhân dự đoán |
|-------|-------|---------------|---------------------|
| **TC13** | Cập nhật sân không tồn tại | `Status code is 404` — Nhận 400 thay vì 404; `Response status is 404` — nhận 400; `Error code is NOT_FOUND` — nhận BAD_REQUEST | Service ném `BadRequestException` thay vì `NotFoundException`. |
| **TC18** | Xóa sân không tồn tại | `Status code is 404` — Nhận 200 thay vì 404 | API không kiểm tra sự tồn tại trước khi xóa, luôn trả về 200 OK. |
| **TC19** | UUID không hợp lệ trong path | `Status code is 400` — Nhận 500; `Error code is BAD_REQUEST` — nhận 500 | Thiếu xử lý `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler`. |

---

### 3.2 Collection B: Get Courts Tests

**File Collection:** `backend/tests/court/get-courts/badminton_test.postman_collection.json`  
**File Kết quả:** `backend/tests/court/get-courts/test_run.json`  
**Thời gian chạy:** 2026-02-25T03:59:51Z  
**Tổng số test case:** 9 (+ 3 setup + 3 cleanup) | **Đạt:** 26 assertion | **Lỗi:** 4 assertion

#### Tổng Hợp Kết Quả

| TC | Tên | Kết quả |
|----|-----|---------|
| Setup | Tạo sân cho Owner A (public) | PASS |
| Setup | Tạo sân cho Owner A (private) | PASS |
| Setup | Tạo sân cho Owner B | PASS |
| TC01 | Admin lấy tất cả sân từ mọi owner | PASS |
| TC02 | Admin thấy sân từ nhiều owner | **FAIL** (2 assertion) |
| TC03 | Owner A chỉ lấy sân của mình | **FAIL** (1 assertion) |
| TC04 | Owner B chỉ lấy sân của mình | PASS |
| TC05 | Lọc theo trạng thái (ACTIVE) | PASS |
| TC06 | Lọc theo từ khóa | PASS |
| TC07 | Phân trang (Pagination) | PASS |
| TC08 | Owner không tồn tại trả về danh sách rỗng | PASS |
| TC09 | UUID owner không hợp lệ trả về 400 | **FAIL** (1 assertion) |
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

##### Xem Sân (TC01 – TC04)

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC01 | Admin lấy tất cả sân | GET | `/api/courts` | Status 200, thời gian < 2s, Content-Type JSON, cấu trúc PagedResponse, ≥ 3 sân | PASS |
| TC02 | Sân từ nhiều owner | GET | `/api/courts` | Status 200, chứa sân Owner A, chứa sân Owner B | **FAIL** |
| TC03 | Owner A chỉ thấy sân mình | GET | `/api/courts/owner/{{ownerA}}` | Status 200, thời gian < 2s, cấu trúc PagedResponse, đúng 2 sân | **FAIL** |
| TC04 | Owner B chỉ thấy sân mình | GET | `/api/courts/owner/{{ownerB}}` | Status 200, đúng 1 sân | PASS |

##### Lọc & Phân Trang (TC05 – TC07) — **MỚI**

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC05 | Lọc theo trạng thái | GET | `/api/courts/owner/{{ownerA}}?status=ACTIVE` | Status 200, trả về mảng data hợp lệ | PASS |
| TC06 | Lọc theo từ khóa | GET | `/api/courts/owner/{{ownerA}}?keyword=Public` | Status 200, sân khớp từ khóa | PASS |
| TC07 | Phân trang | GET | `/api/courts/owner/{{ownerA}}?page=0&size=1` | Status 200, PagedResponse có data + meta | PASS |

##### Edge Cases (TC08 – TC09)

| TC | Tên | Phương thức | Endpoint | Kiểm tra | Kết quả |
|----|-----|-------------|----------|----------|---------|
| TC08 | Owner không tồn tại | GET | `/api/courts/owner/{{fakeId}}` | Status 200, mảng data rỗng | PASS |
| TC09 | UUID không hợp lệ | GET | `/api/courts/owner/invalid-uuid` | Status 400, thời gian < 2s | **FAIL** |

#### Chi Tiết Lỗi (TC02, TC03, TC09)

| Mã TC | Mô tả | Lỗi Assertion | Nguyên nhân dự đoán |
|-------|-------|---------------|---------------------|
| **TC02** | Admin thấy sân từ nhiều owner | `Contains courts from Owner A` — FAIL; `Contains courts from Owner B` — FAIL | API endpoint `/api/courts` (User view) trả về `CourtUserViewResponse` không chứa trường `ownerUserId`, nên test không thể xác minh sân thuộc owner nào. Cần cập nhật assertion dùng tên sân thay vì `ownerUserId`. |
| **TC03** | Owner A chỉ thấy sân mình | `Returns exactly 2 courts for Owner A` — FAIL | Có thể do dữ liệu tồn tại từ lần chạy trước (cleanup không hoàn chỉnh) hoặc endpoint owner chỉ trả sân có trạng thái ACTIVE. |
| **TC09** | UUID không hợp lệ | `Status code is 400` — Nhận 500 thay vì 400 | Thiếu xử lý `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler`. |

---

### 3.3 Cách Chạy

```bash
# Cho test data vào cơ sở dữ liệu
psql -U postgres -d badminton_club -f scripts/db/test_data.sql
```

```bash
# Khởi động server
cd backend
mvn spring-boot:run

# Sử dụng Newman (CLI)
npm install -g newman
newman run backend/tests/court/create-edit-delete/badminton_test.postman_collection.json
newman run backend/tests/court/get-courts/badminton_test.postman_collection.json

# Hoặc import vào Postman GUI và dùng Collection Runner
```

---

## 4. Vấn Đề & Ghi Nhận

| # | Mức độ | Mô tả |
|---|--------|-------|
| 1 | **Cao** | **UUID không hợp lệ trả 500:** TC19 (Create-Edit-Delete) và TC09 (Get Courts) — UUID string không hợp lệ gây `500 Internal Server Error` thay vì `400 Bad Request`. Cần thêm xử lý `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler`. |
| 2 | **Cao** | **Xóa sân không tồn tại không trả 404:** TC18 (Create-Edit-Delete) — `DELETE /api/courts/{id}` luôn trả 200 OK dù sân không tồn tại. Cần thêm kiểm tra tồn tại trong `CourtService.deleteCourt()`. |
| 3 | **Trung bình** | **Cập nhật sân không tồn tại trả 400 thay vì 404:** TC13 (Create-Edit-Delete) — API trả về `BadRequest` thay vì `NotFound`. Cần sửa exception type trong `CourtService.updateCourt()`. |
| 4 | **Trung bình** | **TC02 Get Courts kiểm tra owner bằng trường không tồn tại:** `CourtUserViewResponse` không chứa `ownerUserId`, assertion cần cập nhật dùng tên sân. |
| 5 | **Thấp** | **TC03 Get Courts sai số lượng sân:** Có thể do dữ liệu dư từ lần chạy trước hoặc logic lọc theo trạng thái. |
| 6 | Thông tin | 22 test khung bị bỏ qua — các module Auth, Booking, Club, Maintenance, Membership chưa được triển khai |
| 7 | Cảnh báo | Cảnh báo JVM về dynamic agent loading (ByteBuddy) — chỉ là cảnh báo, không ảnh hưởng kết quả test |
| 8 | Thông tin | `CourtService.updateCourt()` sử dụng `System.out.println` để debug — nên thay bằng logging framework trước khi đưa lên production |
| 9 | Thông tin | 2 Cleanup requests (Long name court, Complex court) trả 500 do thiếu court ID — không ảnh hưởng assertion nhưng dữ liệu không được dọn dẹp |

---

## 5. So Sánh Với Báo Cáo #002 (16/02/2026)

| Chỉ số | TSR-002 (16/02) | TSR-003 (25/02) | Thay đổi |
|--------|-----------------|-----------------|----------|
| Unit Tests đạt | 105 | 107 | +2 ↑ |
| Unit Tests bỏ qua | 22 | 22 | 0 |
| API Collections | 3 | 2 | -1 ↓ (error-handling gộp vào create-edit-delete) |
| API Test Cases | 37 | 37 | 0 |
| API Assertions đạt | 84 | 91 | +7 ↑ |
| API Assertions lỗi | 9 | 10 | +1 ↑ (phạm vi test mở rộng) |
| Lỗi Create Court response time | Có (TC01) | **Đã sửa** | ✓ |
| CourtController GetUser Tests | 2 test | 3 test (+filter) | +1 ↑ |
| CourtController GetOwner Tests | 2 test | 3 test (+filter) | +1 ↑ |
| Get Courts Filter/Pagination | Chưa có | TC05-TC07 mới | Mới ↑ |
| PagedResponse support | Chưa có | Đã cập nhật (unit + API) | Mới ↑ |
| CourtMapperTest | Chưa có | 2 test mới | Mới ↑ |

### Thay Đổi Chính Từ TSR-002

1. **PagedResponse refactor:** API GET `/api/courts` và GET `/api/courts/owner/{id}` giờ trả về `PagedResponse<T>` thay vì `List<T>`. Response có cấu trúc `{ data: [...], meta: { page, size, totalElements, totalPages, hasNext, hasPrevious } }`.
2. **Search/Filter DTOs mới:** `CourtUserSearchRequest` (keyword, city, district, status) và `CourtOwnerSearchRequest` (keyword, status) cho phép lọc kết quả.
3. **Unit tests cập nhật:** `CourtControllerTest` thêm test lọc theo filter, `CourtServiceTest` thêm mock `ObjectMapper` cho xử lý amenities JSON.
4. **API tests cập nhật:** Assertions trong get-courts collection đã chuyển từ `details[*]` sang `details.data[*]` + `details.meta` cho cấu trúc PagedResponse mới.
5. **Collection hợp nhất:** Error handling tests (TC13, TC18-TC22) đã được gộp vào collection create-edit-delete.
6. **Thêm assertion cho các test case cũ:** Ngoài việc cập nhật cho PagedResponse, một số test case đã được bổ sung thêm assertion để kiểm tra kỹ hơn về cấu trúc response và giá trị cụ thể.

---

## 6. Kết Luận

- **Unit test:** Tất cả **107 test đơn vị đạt** với 0 lỗi (tăng 2 test so với TSR-002). Phần kiểm thử đơn vị ổn định, đã cập nhật cho `PagedResponse` refactor và thêm `CourtMapperTest`.
- **API test:** **91/101 assertion đạt** trên 2 collection (Create-Edit-Delete, Get Courts).
- **Các lỗi còn lại (từ TSR-002):** UUID không hợp lệ gây 500, xóa sân không tồn tại không trả 404, cập nhật sân không tồn tại trả 400 thay vì 404.
- **Lỗi mới:** TC02 Get Courts assertion sai do `CourtUserViewResponse` không có trường `ownerUserId`; TC03 sai số lượng sân.
- **Khuyến nghị:**
  1. Thêm handler cho `MethodArgumentTypeMismatchException` trong `GlobalExceptionHandler` để trả 400 khi UUID sai format.
  2. Thêm kiểm tra tồn tại trong `CourtService.deleteCourt()` và ném `NotFoundException`.
  3. Sửa `CourtService.updateCourt()` ném `NotFoundException` thay vì `BadRequestException`.
  4. Cập nhật TC02 (Get Courts) assertion dùng tên sân thay vì `ownerUserId` để phù hợp với `CourtUserViewResponse`.
  5. Kiểm tra và đảm bảo cleanup hoàn chỉnh giữa các lần chạy API test.

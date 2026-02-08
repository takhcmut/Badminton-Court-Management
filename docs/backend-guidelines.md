## Backend Guidelines - Badminton Club (Spring Boot Maven !)
Tài liệu này là luật bắt buộc để toàn bộ team code đồng nhất.

## 1) Mục tiêu kiến trúc
- Domain không phụ thuộc JPA/DB.
- Code chia theo module nghiệp vụ.
- Mapping dữ liệu đi qua Mapper, không trả Entity ra API.
- DB cập nhật thủ công bằng SQL, Spring Boot không tự tạo/sửa schema.

## 2) Cấu trúc package bắt buộc
- `com.badmintonclub.common`: dùng chung (exception, response, validation, rule, config)
- `com.badmintonclub.modules.<feature>`: theo nghiệp vụ (auth, club, court, booking, membership, maintenance)

## 3) Cấu trúc bắt buộc của mỗi module
Mỗi module phải có đúng các thư mục sau:
- `api/`
- `api/dto/request/`
- `api/dto/response/`
- `application/`
- `application/usecase/`
- `domain/model/`
- `domain/port/`
- `infrastructure/persistence/entity/`
- `infrastructure/persistence/jpa/`
- `infrastructure/persistence/mapper/`
- `infrastructure/persistence/adapter/`

## 4) Luật phụ thuộc (quan trọng nhất)
Luồng phụ thuộc hợp lệ:
- `api` gọi `application`
- `application` dùng `domain`
- `infrastructure` implements `domain/port`

Luật cấm:
- `domain` không import bất kỳ class nào thuộc `infrastructure`
- `domain` không dùng annotation JPA (`@Entity`, `@Table`, ...)
- `api` không gọi `JpaRepository` trực tiếp
- `api` không trả `Entity` ra response
- `application` không dùng `Entity`, chỉ dùng `domain/model`

## 5) Domain Model và Entity
### Domain Model (`domain/model`)
- Là model nghiệp vụ thuần.
- Không có JPA annotations.
- Không phụ thuộc Spring Data.

### Entity (`infrastructure/persistence/entity`)
- Chỉ dùng map DB table (JPA annotations).
- Không chứa business rules.

## 6) Port và Adapter
### Port (`domain/port`)
- Là interface repository.
- Application layer chỉ làm việc với Port.
- Ví dụ: `BookingRepositoryPort`.

### Adapter (`infrastructure/persistence/adapter`)
- Implements Port.
- Dùng `JpaRepository` để query DB.
- Dùng `PersistenceMapper` để chuyển đổi Domain <-> Entity.

## 7) Mapper bắt buộc
### Persistence Mapper
Vị trí: `infrastructure/persistence/mapper`
Nhiệm vụ:
- Map `Domain <-> Entity`

Luật cấm:
- Không truyền `Entity` vào `application` hoặc `domain`.
- Không trả `Entity` ra `api`.

### API DTO Mapping
DTO mapping đặt trong `api` hoặc `application` theo nguyên tắc:
- Request DTO -> Domain input
- Domain output -> Response DTO

Luật cấm:
- Controller không build domain object bằng logic phức tạp.
- Business mapping đặt trong service/usecase.

## 8) Controller rules (api)
Controller bắt buộc:
- Nhận DTO Request và validate bằng `@Valid`
- Gọi `application` (service/usecase)
- Trả `ApiResponse`

Controller bị cấm:
- Thực thi business logic
- Thao tác DB
- try/catch để tự format lỗi

## 9) Application rules (service/usecase)
Application layer bắt buộc:
- Đặt `@Transactional` tại service/usecase cho nghiệp vụ ghi dữ liệu
- Thực thi business rules và gọi RuleEngine
- Chỉ dùng Domain Model và Port

## 10) Common: Exception, Response, Validation, RuleEngine
### Exception
- Lỗi nghiệp vụ ném `ApiException(ErrorCode)`
- `GlobalExceptionHandler` format tất cả lỗi thành `ErrorResponse`

### Response
- Tất cả API trả `ApiResponse<T>`
- API phân trang trả `PageResponse<T>`

### Validation
- DTO request dùng Bean Validation (`@NotNull`, `@NotBlank`, ...)
- Custom validation đặt trong `common/validation`

### RuleEngine
- RuleEngine gom rule và trả `ValidationResult`
- Rule trả lỗi bằng `ValidationError`

## 11) Quy ước đặt tên
- Controller: `XxxController`
- Service: `XxxService`
- UseCase: `VerbNounUseCase` (CreateBookingUseCase, ApproveBookingUseCase)
- Port: `XxxRepositoryPort`
- Adapter: `XxxRepositoryAdapter`
- JPA repo: `XxxJpaRepository`
- Persistence mapper: `XxxPersistenceMapper`
- DTO request: `CreateXxxRequest`, `UpdateXxxRequest`
- DTO response: `XxxResponse`

## 12) Quy tắc DB (cập nhật thủ công)
- SQL nằm trong `scripts/db/`
- `init.sql` là bản tạo schema đầy đủ
- Mọi thay đổi DB ghi vào `scripts/db/notes.md` theo ngày và nội dung thay đổi
- `application.properties` đặt `spring.jpa.hibernate.ddl-auto=validate`
- Không dùng `create` hoặc `update` trong môi trường dùng chung

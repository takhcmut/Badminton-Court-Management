# Badminton Club Manager

**Thiết kế hệ thống và kiến trúc phần mềm chi tiết cho nền tảng quản lý sân cầu lông**

Phiên bản tài liệu: `1.0`  
Định dạng: `Markdown draft theo khung tài liệu kiến trúc của saferoute_vision_api_architecture_v5_revised.pdf`

---

## Tóm tắt điều hành

Badminton Club Manager được định vị là một hệ thống giao dịch nghiệp vụ đa vai trò, không chỉ là một ứng dụng CRUD quản lý sân đơn lẻ. Giá trị cốt lõi của hệ thống nằm ở khả năng kết nối toàn bộ vòng đời vận hành sân cầu lông: quản lý sân, định giá, kiểm tra khung giờ, đặt sân, mời người tham gia, xuất bản suất chơi công khai, tạo thanh toán đặt cọc hoặc chia tiền, check-in bằng QR và xử lý checkout bởi nhân viên vận hành.

Từ góc nhìn kiến trúc, đây là một hệ thống client-server với frontend và backend tách biệt, trong đó frontend chịu trách nhiệm trải nghiệm người dùng theo vai trò, backend là nguồn chân lý cho nghiệp vụ và dữ liệu giao dịch, còn các dịch vụ ngoài như PostgreSQL cloud, VNPay, Cloudinary và email đóng vai trò các thành phần tích hợp hỗ trợ. Điểm đáng chú ý của codebase hiện tại là backend đã được tổ chức theo module nghiệp vụ, có event bus nội bộ, có scheduler cho các luồng hủy tự động, có Dockerfile cho cả frontend/backend và đã có pipeline CI/CD trong Azure DevOps.

Tài liệu này lấy trọng tâm giống format của file mẫu nhưng áp dụng cho bối cảnh thực tế của repo hiện tại. Tài liệu ưu tiên bốn việc: mô tả rõ phạm vi và luồng nghiệp vụ, xác định kiến trúc phù hợp với giai đoạn phát triển của dự án, làm rõ các quyết định thiết kế quan trọng trong backend/frontend/devOps, và chỉ ra cách hệ thống có thể mở rộng mà không phải phá vỡ nền hiện tại.

---

## Mục lục

- [1. Tổng quan hệ thống](#1-tổng-quan-hệ-thống)
- [2. Mô hình hóa hệ thống](#2-mô-hình-hóa-hệ-thống)
- [3. Kiến trúc phần mềm](#3-kiến-trúc-phần-mềm)
- [4. Thiết kế chi tiết](#4-thiết-kế-chi-tiết)
- [5. Phụ lục — Ma trận mở rộng](#5-phụ-lục--ma-trận-mở-rộng)
- [A. Phụ lục — Hồ sơ quyết định kiến trúc (ADR)](#a-phụ-lục--hồ-sơ-quyết-định-kiến-trúc-adr)
- [B. Phụ lục — Dấu vết hiện thực trong repo](#b-phụ-lục--dấu-vết-hiện-thực-trong-repo)

---

## 1. Tổng quan hệ thống

### 1.1. Bối cảnh bài toán

Hệ thống được xây dựng để giải quyết bài toán vận hành sân cầu lông theo hướng số hóa:

- Người chơi cần tìm sân, xem thông tin chi tiết, kiểm tra khả dụng và đặt lịch.
- Chủ sân cần quản lý sân, biểu giá, lịch vận hành và theo dõi booking.
- Nhân viên cần thao tác vận hành tại sân như check-in QR và xử lý thanh toán checkout.
- Hệ thống cần hỗ trợ các tình huống gần thực tế như đặt cọc, chia tiền, mời người tham gia, hủy tự động khi quá hạn.

### 1.2. Định vị hệ thống

Hệ thống nên được định vị là:

- Một nền tảng quản lý và giao dịch booking cho sân cầu lông.
- Một backend giao dịch có nhiều luật nghiệp vụ hơn là một website hiển thị thông tin.
- Một sản phẩm ở mức service-based modular monolith phù hợp cho đồ án, demo, hoặc giai đoạn tăng trưởng đầu tiên.

### 1.3. Mục tiêu hệ thống

Mục tiêu chính:

- Cung cấp trải nghiệm đặt sân và tham gia buổi chơi cho người dùng cuối.
- Hỗ trợ chủ sân vận hành tài nguyên sân, lịch và giá.
- Hỗ trợ nhân viên xử lý quy trình tại điểm vận hành.
- Tạo nền tảng đủ rõ ràng để nhóm phát triển, kiểm thử và triển khai bài bản.

Mục tiêu kiến trúc:

- Dễ chia việc theo module.
- Dễ bảo trì khi nghiệp vụ booking tăng dần.
- Không phụ thuộc hoàn toàn vào máy local của từng thành viên.
- Cho phép tích hợp thanh toán, email, upload ảnh và các tác vụ nền.

### 1.4. Phạm vi hệ thống

#### 1.4.1. Trong phạm vi

- Xác thực người dùng bằng JWT.
- Xem danh sách sân, chi tiết sân, bộ lọc, lịch trống và giá.
- Chủ sân quản lý sân, giá, lịch, ảnh.
- Tạo booking và quản lý booking item/session.
- Mời người chơi, đăng ký tham gia công khai, xác nhận/từ chối tham gia.
- Tạo thanh toán đặt cọc và thanh toán chia tiền qua VNPay.
- Check-in bằng QR và checkout settlement cho staff.
- Upload ảnh sân.
- Scheduler xử lý hủy tự động một số trạng thái quá hạn.

#### 1.4.2. Ngoài phạm vi hiện tại

- Tối ưu định tuyến nhiều chi nhánh hoặc multi-tenant hoàn chỉnh.
- Ledger kế toán đầy đủ, đối soát ngân hàng tự động.
- Message broker chuyên dụng, event streaming quy mô lớn.
- Khả năng autoscaling compute chuyên biệt.
- Observability enterprise đầy đủ với tracing tập trung và alerting đa tầng.

### 1.5. Nhóm chức năng chính

- Nhóm công khai: xem sân, tìm sân, xem giá, xem khả dụng.
- Nhóm người dùng đã đăng nhập: booking, theo dõi booking của tôi, tham gia session, thanh toán.
- Nhóm chủ sân/admin: CRUD sân, quản lý pricing, xem booking theo sân, gán staff.
- Nhóm staff: xem booking trong ngày, scan QR check-in, checkout settlement.
- Nhóm vận hành nền: upload ảnh, gửi email, tạo URL VNPay, scheduler hủy tự động.

### 1.6. Mặt trước, mặt sau và công nghệ chủ đạo

#### 1.6.1. Mặt trước

- `React 19`
- `Vite 7`
- `React Router DOM 7`
- `Axios`
- `Tailwind CSS 4`
- Thư viện QR cho check-in và hiển thị mã

Frontend được tổ chức theo `feature-based structure`, tách `auth`, `booking`, `court`, `payment`, `staff`, cùng với `shared` và `app`.

#### 1.6.2. Mặt sau

- `Java 21`
- `Spring Boot 3.3.5`
- `Spring Web`
- `Spring Security`
- `Spring Data JPA`
- `PostgreSQL`
- `Maven`

Backend được tổ chức theo module nghiệp vụ như `auth`, `court`, `booking`, `payment`, `staff`, `upload`, `schedules`.

#### 1.6.3. Mặt tích hợp và xử lý nền

- `VNPay` cho thanh toán
- `Cloudinary` hoặc local storage cho upload ảnh
- `SMTP Mail` cho email
- `@Scheduled` jobs cho hủy tự động
- `DomainEventBus` nội bộ cho notification/event sau commit

#### 1.6.4. Danh mục công nghệ ở mức tổng quan

| Tầng | Công nghệ chính | Vai trò |
|---|---|---|
| Frontend | React, Vite, Router, Axios | UI và orchestration phía client |
| Backend | Spring Boot, Security, JPA | API, nghiệp vụ, bảo mật |
| Database | PostgreSQL | Nguồn chân lý giao dịch |
| Payment | VNPay | Thanh toán đặt cọc/chia tiền |
| Media | Cloudinary hoặc local upload | Lưu trữ ảnh |
| Email | SMTP | Thông báo qua email |
| CI/CD | Azure Pipelines, GitHub, Render | Build, verify, deploy |
| Container | Docker, docker-compose | Môi trường chạy đóng gói |

### 1.7. Sơ đồ ngữ cảnh tổng quan

```mermaid
flowchart LR
    User[Player / Member]
    Owner[Owner / Admin]
    Staff[Staff]
    FE[Frontend React/Vite]
    API[Backend Spring Boot API]
    DB[(PostgreSQL)]
    Pay[VNPay]
    Upload[Cloudinary / Local Upload]
    Mail[SMTP Mail]
    Sched[Schedulers + Async Tasks]
    CI[Azure Pipelines]
    Deploy[GitHub / Render]

    User --> FE
    Owner --> FE
    Staff --> FE

    FE --> API
    API --> DB
    API --> Pay
    API --> Upload
    API --> Mail
    Sched --> DB
    Sched --> API

    CI --> FE
    CI --> API
    CI --> Deploy
```

### 1.8. Các bên liên quan

- Người chơi: tìm sân, đặt sân, tham gia session, thanh toán.
- Chủ sân/admin: vận hành tài nguyên sân và theo dõi booking.
- Staff: xử lý tại chỗ, xác nhận trạng thái, checkout.
- Nhóm phát triển: mở rộng tính năng, sửa lỗi, bảo trì hệ thống.
- Nhóm vận hành/devOps: build, test, triển khai, quản lý cấu hình môi trường.

### 1.9. Cơ sở tải và ràng buộc dự án

Ràng buộc hiện tại:

- Dự án phát triển trong bối cảnh nhóm học tập/đồ án nên cần ưu tiên tốc độ ra tính năng.
- Hạ tầng cần chạy được cả local và production-like environment.
- Tích hợp thanh toán và email đòi hỏi cấu hình secret rõ ràng.
- Tính nhất quán booking và payment quan trọng hơn scale cực lớn.

Giả định vận hành hợp lý:

- Tải hệ thống chủ yếu ở mức vừa phải.
- Nút thắt chính nằm ở transaction consistency hơn là throughput cực cao.
- Scheduler theo chu kỳ 60 giây là chấp nhận được cho nghiệp vụ quá hạn.

### 1.10. Yêu cầu chức năng

- Đăng ký, đăng nhập, quên mật khẩu, reset mật khẩu.
- Xem sân công khai và bộ lọc.
- Quản lý sân, giá, availability, lịch sân.
- Tạo booking và theo dõi booking theo người dùng/chủ sân.
- Tạo và quản lý lời mời/participation.
- Tạo payment URL, xử lý return từ VNPay.
- Tạo QR check-in và scan QR.
- Tự động hủy booking hoặc participation khi quá hạn.

### 1.11. Yêu cầu phi chức năng

- API có xác thực và phân quyền theo vai trò.
- Dữ liệu giao dịch phải nhất quán ở mức nghiệp vụ.
- Hệ thống build và test được qua CI.
- Secret tách khỏi source code.
- Có khả năng đóng gói container.
- Có cấu trúc code dễ chia module và dễ mở rộng.

---

## 2. Mô hình hóa hệ thống

### 2.1. Danh mục ca sử dụng

| ID | Ca sử dụng | Tác nhân chính |
|---|---|---|
| UC-AUT-01 | Đăng ký tài khoản | Người dùng |
| UC-AUT-02 | Đăng nhập và nhận JWT | Người dùng |
| UC-CRT-01 | Xem danh sách sân và lọc | Người dùng |
| UC-CRT-02 | Xem chi tiết sân, availability và pricing | Người dùng |
| UC-OWN-01 | Tạo/sửa/xóa sân | Admin/Owner |
| UC-OWN-02 | Quản lý giá sân | Admin/Owner |
| UC-OWN-03 | Xem booking theo sân | Admin/Owner |
| UC-STF-01 | Gán staff cho sân | Admin/Owner |
| UC-BKG-01 | Tạo booking order | Người dùng hợp lệ |
| UC-BKG-02 | Xuất bản hoặc ẩn session | Người dùng/Owner/Staff tùy quyền |
| UC-BKG-03 | Mời người tham gia hoặc tạo join request | Người dùng |
| UC-BKG-04 | Xác nhận/từ chối/cancel participation | Người dùng/Staff |
| UC-PAY-01 | Tạo payment đặt cọc | Người dùng |
| UC-PAY-02 | Tạo payment chia tiền participation | Người dùng |
| UC-PAY-03 | Xử lý callback/return từ VNPay | Hệ thống |
| UC-CHK-01 | Tạo QR và scan QR check-in | Staff |
| UC-CHK-02 | Checkout settlement | Staff |
| UC-OPS-01 | Upload ảnh sân | Admin/Staff |
| UC-OPS-02 | Tự động hủy trạng thái quá hạn | Scheduler |

### 2.2. Góc nhìn sử dụng theo vai trò

#### 2.2.1. Người chơi

- Tìm sân và xem thông tin công khai.
- Đặt sân và theo dõi booking của mình.
- Tham gia session công khai hoặc qua lời mời.
- Thực hiện thanh toán khi cần.

#### 2.2.2. Chủ sân / admin

- Tạo và cập nhật tài nguyên sân.
- Quản lý ảnh, biểu giá, lịch vận hành.
- Theo dõi booking trên sân mình quản lý.
- Gán hoặc hủy gán staff.

#### 2.2.3. Staff

- Xem booking trong ngày.
- Scan QR để check-in.
- Thực hiện settlement cuối buổi.

#### 2.2.4. Hệ thống nền

- Gửi notification sau các sự kiện nghiệp vụ.
- Hủy booking quá hạn đặt cọc.
- Hủy participation quá hạn thanh toán.
- Hủy late check-in.

### 2.3. Kịch bản nghiệp vụ trọng tâm

#### 2.3.1. Kịch bản 1: Từ tìm sân đến tạo booking

1. Người dùng mở frontend, duyệt `/courts`.
2. Frontend gọi API lấy danh sách sân, filter và availability.
3. Người dùng chọn sân, ngày giờ và tạo booking.
4. Backend kiểm tra dữ liệu, ghi nhận booking order và booking item.
5. Hệ thống trả lại thông tin booking để người dùng tiếp tục thanh toán hoặc theo dõi.

#### 2.3.2. Kịch bản 2: Từ booking đến payment đặt cọc

1. Người dùng tạo booking cần đặt cọc.
2. Backend tạo giao dịch thanh toán và sinh URL VNPay đã ký.
3. Frontend điều hướng sang VNPay.
4. Sau khi thanh toán, VNPay trả về `return-url`.
5. Backend xác minh chữ ký và cập nhật trạng thái thanh toán/booking.

#### 2.3.3. Kịch bản 3: Từ publication đến chia người chơi

1. Chủ booking publish session.
2. Người dùng khác tạo join request hoặc nhận invite.
3. Chủ booking hoặc staff xác nhận/từ chối participation.
4. Nếu participation cần chia tiền, hệ thống sinh payment share.
5. Scheduler tự động hủy participation đã accept nhưng quá hạn thanh toán.

#### 2.3.4. Kịch bản 4: Từ đến sân đến checkout

1. Staff scan QR check-in cho booking item.
2. Trạng thái booking item chuyển sang `IN_PLAY`.
3. Cuối buổi, staff thực hiện checkout settlement với số tiền cuối cùng.
4. Hệ thống cập nhật payment và trạng thái hoàn tất buổi chơi.

#### 2.3.5. Kịch bản 5: Từ quá hạn đến auto-cancel

1. Scheduler chạy mỗi 60 giây.
2. Hệ thống truy vấn danh sách booking item hoặc participation quá hạn.
3. Processor/service tương ứng thực hiện hủy bất đồng bộ.
4. Trạng thái dữ liệu được cập nhật nhất quán theo rule nghiệp vụ.

### 2.4. Đặc tả ca sử dụng rút gọn

| ID | Mô tả | Kết quả chính |
|---|---|---|
| UC-BKG-01 | Tạo booking | Sinh booking order/item hợp lệ |
| UC-BKG-02 | Publish/unpublish session | Điều khiển khả năng tham gia công khai |
| UC-PAY-01 | Tạo payment đặt cọc | Trả URL VNPay |
| UC-PAY-02 | Tạo payment chia tiền | Trả URL/payment info cho participant |
| UC-CHK-01 | Scan QR check-in | Chuyển item sang `IN_PLAY` |
| UC-CHK-02 | Checkout settlement | Chốt tiền cuối buổi |
| UC-OPS-02 | Auto-cancel | Giảm nợ nghiệp vụ quá hạn |

---

## 3. Kiến trúc phần mềm

### 3.1. Tổng quan kiến trúc

Kiến trúc phù hợp nhất với repo hiện tại là:

- Frontend SPA tách riêng.
- Backend modular monolith theo miền nghiệp vụ.
- Database quan hệ làm nguồn chân lý.
- Tích hợp ngoài qua adapter/service chuyên biệt.
- Event-driven cục bộ bên trong backend cho một số side effect.
- Scheduler nội bộ cho các tiến trình quét quá hạn.

#### 3.1.1. Sơ đồ thành phần tổng quan

```mermaid
flowchart TB
    subgraph Client
      FE[React/Vite Frontend]
    end

    subgraph Backend["Spring Boot Backend"]
      SEC[Security + JWT]
      AUTH[Auth Module]
      COURT[Court Module]
      BOOK[Booking Module]
      PAY[Payment Module]
      STAFF[Staff Module]
      UP[Upload Module]
      SCH[Schedulers]
      EVT[Domain Event Bus]
    end

    subgraph Infra
      DB[(PostgreSQL)]
      VNPAY[VNPay]
      CLOUD[Cloudinary / Local Upload]
      MAIL[SMTP Mail]
    end

    FE --> SEC
    SEC --> AUTH
    SEC --> COURT
    SEC --> BOOK
    SEC --> PAY
    SEC --> STAFF
    SEC --> UP
    BOOK --> EVT
    EVT --> MAIL
    EVT --> STAFF
    COURT --> DB
    BOOK --> DB
    PAY --> DB
    STAFF --> DB
    AUTH --> DB
    UP --> CLOUD
    PAY --> VNPAY
    SCH --> BOOK
    SCH --> DB
```

### 3.2. Các tác nhân điều khiển kiến trúc

Những driver chính của kiến trúc hiện tại:

- Booking và payment cần tính nhất quán cao.
- Nghiệp vụ đa vai trò nhưng chưa cần microservices toàn phần.
- Cần phát triển nhanh, dễ chia việc theo module cho team.
- Có các side effect nền như email, payment callback, scheduler.
- Cần bảo vệ API bằng JWT và role-based access control.

### 3.3. So sánh các phương án kiến trúc ứng viên

| Phương án | Ưu điểm | Nhược điểm | Kết luận |
|---|---|---|---|
| Monolith đơn khối không phân module | Nhanh giai đoạn đầu | Dễ rối, khó mở rộng | Không nên |
| Modular monolith | Cân bằng tốt giữa tốc độ và cấu trúc | Chưa tách scale độc lập từng domain | Phù hợp nhất |
| Microservices toàn phần | Scale và deploy độc lập | Overhead quá lớn cho hiện trạng dự án | Chưa nên chọn |
| Serverless phân mảnh | Triển khai nhanh một số hàm | Khó giữ transaction consistency | Không phù hợp cho core booking |

#### 3.3.1. Lý do không chọn microservices toàn phần

- Domain chưa đủ lớn để biện minh cho chi phí tách service.
- Team cần tốc độ phát triển cao hơn là tối ưu hạ tầng phức tạp.
- Booking, payment và participation còn phụ thuộc transaction tương đối chặt.

#### 3.3.2. Lý do chọn modular monolith

- Vẫn có module rõ ràng theo nghiệp vụ.
- Dễ chạy local, dễ test, dễ CI.
- Giảm độ phức tạp vận hành cho giai đoạn hiện tại.
- Có thể tách dần một số năng lực sau này nếu cần.

### 3.4. Góc nhìn logic

Các module logic chính:

- `auth`: đăng ký, đăng nhập, reset password, current user.
- `court`: quản lý sân, chi tiết, availability, pricing.
- `booking`: booking order, item, session, invites, participation, QR.
- `payment`: tạo payment đặt cọc/chia tiền, xử lý VNPay.
- `staff`: gán staff, truy vấn staff, check-in, checkout.
- `upload`: upload ảnh sân.
- `schedules`: auto-cancel theo rule nghiệp vụ.
- `common`: security, exceptions, response envelope, event bus, config.

### 3.5. Góc nhìn mô-đun và phân rã

#### 3.5.1. Ba plane chính

- `Experience plane`: React frontend, route guard, auth session, API clients.
- `Transaction plane`: Spring Boot API, use case services, repositories, database.
- `Integration & Ops plane`: VNPay, Cloudinary/local upload, email, scheduler, CI/CD.

#### 3.5.2. Hai mặt cắt ngang

- `Security & Identity`: JWT filter, current user facade, role-based authorization.
- `Operational consistency`: scheduler, async executor, domain events, error handling.

### 3.6. Góc nhìn thành phần và kết nối

#### 3.6.1. Các thành phần chính

- Frontend routes và pages theo feature.
- REST controllers theo module.
- Application services cho use case.
- JPA repositories và entities.
- Event listeners cho notification.
- Scheduler processors cho hủy tự động.

#### 3.6.2. Các kiểu kết nối chính

- `Frontend -> Backend`: HTTP/JSON.
- `Backend -> Database`: JPA/PostgreSQL.
- `Backend -> VNPay`: URL signing + callback verification.
- `Backend -> Mail`: SMTP.
- `Backend -> Cloudinary`: HTTP SDK upload.
- `Backend internal`: method call + domain event dispatch sau commit.

#### 3.6.3. Lý do chọn mô hình kết nối hỗn hợp

- Request/response phù hợp cho luồng người dùng trực tiếp.
- Event nội bộ phù hợp cho side effect sau giao dịch.
- Scheduler phù hợp cho rule kiểm tra theo chu kỳ.

### 3.7. Quản lý dữ liệu và ranh giới nhất quán

#### 3.7.1. Phân loại dữ liệu

- Dữ liệu danh mục: sân, ảnh, pricing, metadata.
- Dữ liệu giao dịch: booking order, booking item, invites, participation.
- Dữ liệu thanh toán: payment transaction, payment status.
- Dữ liệu vận hành: QR token, staff assignment, notification event.

#### 3.7.2. Ranh giới nhất quán

Nguồn chân lý nên nằm tại PostgreSQL cho các luồng sau:

- booking order/item
- participation/invite
- payment transaction
- trạng thái check-in/checkout

Các side effect như gửi mail hoặc thông báo nên đi sau khi giao dịch chính đã commit.

#### 3.7.3. Tại sao chọn PostgreSQL

- Phù hợp cho quan hệ booking, court, user, payment.
- Dễ đảm bảo integrity với constraint và transaction.
- Phù hợp hơn NoSQL document store cho nghiệp vụ hiện tại.

### 3.8. Góc nhìn triển khai

#### 3.8.1. Phương án A: local development

- Frontend chạy `vite dev server`.
- Backend chạy Spring Boot.
- PostgreSQL local qua `backend/docker-compose.yml`.
- Secret dùng `.env`.

#### 3.8.2. Phương án B: môi trường production-like hiện tại

- Frontend build static.
- Backend chạy container Java.
- Database dùng PostgreSQL cloud.
- Upload dùng Cloudinary nếu có cấu hình, nếu không fallback local upload.
- Payment đi qua VNPay sandbox/production tùy cấu hình.

#### 3.8.3. Phương án C: triển khai mục tiêu khi scale hơn

- Frontend static tách riêng sau CDN/static hosting.
- Backend API container chạy độc lập.
- DB managed PostgreSQL.
- Worker/scheduler có thể tách thành process riêng nếu cần.
- Object storage/CDN hóa phần media thay cho local upload.

#### 3.8.4. Sơ đồ triển khai tổng quan

```mermaid
flowchart LR
    Dev[Developer]
    Azure[Azure Pipelines]
    GitHub[GitHub Mirror]
    Render[Render Deploy]
    FE[Frontend Static App]
    BE[Backend Container]
    DB[(Managed PostgreSQL)]
    Ext[VNPay / Cloudinary / SMTP]

    Dev --> Azure
    Azure --> GitHub
    GitHub --> Render
    FE --> BE
    BE --> DB
    BE --> Ext
```

#### 3.8.5. Lý do thiết kế triển khai

- Tách frontend/backend giúp rõ vai trò build.
- Container hóa giúp môi trường chạy ổn định hơn.
- Pipeline hiện tại đủ cho verify trước khi đồng bộ deploy.

### 3.9. Kiến trúc bảo mật

Các điểm chính:

- JWT stateless authentication.
- Spring Security với rule theo endpoint và vai trò.
- Tách public endpoint và protected endpoint.
- Secret đưa vào qua biến môi trường.
- VNPay callback được xác minh chữ ký.
- Upload có validate loại file và kích thước.

Nhóm endpoint:

- Public: auth, xem sân công khai, VNPay return, upload public read.
- Protected user: booking, participation, payment create.
- Protected owner/admin: quản trị sân, pricing, staff assignment.
- Protected staff/admin: booking vận hành, scan check-in, settlement.

### 3.10. Khả năng quan sát và vận hành

Nền hiện tại đã có:

- `spring-boot-starter-actuator` ở backend.
- Pipeline build frontend + verify backend.
- Quy ước workflow team và PR trong `docs/team-workflow.md`.

Khuyến nghị bổ sung dần:

- access log chuẩn hóa
- dashboard theo tỷ lệ booking fail/payment fail
- healthcheck rõ cho DB và external integrations
- trace ID cho luồng payment và booking

### 3.11. Nguyên tắc thiết kế và áp dụng SOLID

Nguyên tắc nên giữ:

- Controller mỏng, service xử lý use case.
- Repository chỉ giữ trách nhiệm truy cập dữ liệu.
- Module tách theo miền nghiệp vụ.
- Side effect tách khỏi transaction chính khi hợp lý.

Áp dụng thực tế:

- `SecurityConfig`, `CurrentUserFacade`, `JwtService` giữ vai trò identity rõ ràng.
- `CreateDepositPaymentService`, `SettleCheckoutPayment`, `AssignCourtStaff` là các use case service theo trách nhiệm đơn.
- Event bus nội bộ giúp tách publish event và listener.

### 3.12. Khả năng mở rộng trong tương lai

- Tách scheduler/worker thành process riêng.
- Bổ sung queue cho các luồng async.
- Chuẩn hóa migration bằng Flyway/Liquibase.
- Thêm observability stack đầy đủ.
- Tách payment hoặc notification thành service riêng nếu traffic tăng.

---

## 4. Thiết kế chi tiết

### 4.1. Góc nhìn miền và các aggregate chính

Các aggregate hoặc nhóm thực thể cốt lõi:

- `User`
- `Court`
- `CourtPricingRule`
- `CourtSchedule`
- `BookingOrder`
- `BookingItem`
- `BookingInvite` / `BookingParticipant`
- `PaymentTransaction`
- `BookingQrToken`
- `CourtStaffAssignment`

#### 4.1.1. Court Aggregate

Chịu trách nhiệm:

- thông tin sân
- ownership
- ảnh và pricing liên quan
- trạng thái phục vụ truy vấn công khai và quản trị

#### 4.1.2. Booking Aggregate

Chịu trách nhiệm:

- booking order
- booking item
- player config
- publication
- participant lifecycle

#### 4.1.3. Payment Aggregate

Chịu trách nhiệm:

- giao dịch thanh toán
- loại thanh toán
- trạng thái thanh toán
- liên kết với booking/participation

#### 4.1.4. Staff Operations Aggregate

Chịu trách nhiệm:

- gán staff vào sân
- tagging staff
- check-in
- checkout settlement

### 4.2. Giải thích theo từng cụm miền

#### 4.2.1. Cụm auth và identity

- quản lý user
- JWT
- tìm kiếm user/staff
- reset password qua email

#### 4.2.2. Cụm court management

- CRUD sân
- availability
- pricing rule
- upload ảnh
- thông tin công khai và quản trị

#### 4.2.3. Cụm booking và participation

- tạo booking
- publish/unpublish
- invites
- join requests
- session detail
- booking owner/staff views

#### 4.2.4. Cụm payment và settlement

- tạo payment URL
- verify VNPay return
- settlement cuối buổi
- payment chia tiền

#### 4.2.5. Cụm vận hành nền

- scheduler
- async executor
- event bus
- notification

### 4.3. Thiết kế API chi tiết

#### 4.3.1. Danh mục endpoint chính

Nhóm auth:

- `/api/auth/register`
- `/api/auth/login`
- `/api/auth/forgot-password`
- `/api/auth/reset-password`

Nhóm court:

- `/api/courts`
- `/api/courts/{courtId}`
- `/api/courts/{courtId}/availability`
- `/api/courts/{courtId}/pricing`
- `/api/courts/filter-options`
- `/api/courts/my/*`

Nhóm booking:

- `/api/bookings`
- `/api/booking-orders/me`
- `/api/booking-items/find-player`
- `/api/booking-items/{bookingItemId}/session`
- `/api/booking-items/{bookingItemId}/publish`
- `/api/booking-items/{bookingItemId}/invites`
- `/api/booking-items/participations/*`

Nhóm payment:

- `/api/payments/deposit/create`
- `/api/payments/participations/{participationId}/share/create`
- `/api/payments/vnpay/return`

Nhóm staff:

- `/api/staff/bookings/checkin/scan`
- `/api/staff/bookings/{bookingItemId}/checkout-settlement`
- `/api/courts/{courtId}/staff-assignments`

#### 4.3.2. Thiết kế response

Codebase hiện tại đã có `ApiResponse` cho nhiều endpoint. Hướng chuẩn hóa nên là:

- `code`: mã nghiệp vụ
- `status`: HTTP status
- `details`: payload chính
- lỗi nên có error code rõ, dễ map ra frontend

#### 4.3.3. Quy ước cần giữ

- Endpoint public và protected tách rõ.
- Đầu vào thanh toán luôn đi qua backend để ký URL.
- Những endpoint sinh side effect tiền hoặc trạng thái nên có audit/trace rõ.

### 4.4. Thiết kế dữ liệu chi tiết

#### 4.4.1. Danh mục bảng nghiệp vụ chính

- `users`
- `courts`
- `court_pricing_rules`
- `court_schedules`
- `booking_orders`
- `booking_items`
- `booking_invites`
- `booking_participants`
- `payment_transactions`
- `booking_qr_tokens`
- `court_staff_assignments`

#### 4.4.2. Nguyên tắc dữ liệu

- Trạng thái booking và payment phải có lifecycle rõ.
- Dữ liệu dùng để quyết định checkout hoặc auto-cancel không nên phụ thuộc vào cache tạm.
- Media URL là dữ liệu tham chiếu, không phải nguồn chân lý giao dịch.

### 4.5. Thiết kế luồng booking, payment và check-in

#### 4.5.1. Tạo payment đặt cọc

1. Booking được tạo.
2. Frontend gọi `/api/payments/deposit/create`.
3. Backend sinh transaction reference và ký URL VNPay.
4. Người dùng thanh toán ở cổng VNPay.

#### 4.5.2. Xử lý VNPay return

1. VNPay redirect về return URL.
2. Backend xác minh chữ ký.
3. Hệ thống cập nhật payment status.
4. Booking/participation được chuyển trạng thái phù hợp.

#### 4.5.3. Check-in và checkout settlement

1. Hệ thống sinh hoặc tra QR token.
2. Staff scan QR tại `/api/staff/bookings/checkin/scan`.
3. Booking item chuyển `IN_PLAY`.
4. Cuối buổi staff gửi final amount vào endpoint checkout settlement.

#### 4.5.4. Auto-cancel nền

Có ba luồng đã hiện diện trong repo:

- auto cancel unpaid deposit
- auto cancel late check-in
- auto cancel expired share participation

Các scheduler này chạy theo `fixedDelay = 60000`.

### 4.6. Thiết kế hành vi dựa trên ca sử dụng

#### 4.6.1. Nhóm tìm sân và đặt sân

- ưu tiên response nhanh
- đọc nhiều, ghi ít hơn
- cần filter thuận tiện cho người dùng

#### 4.6.2. Nhóm publish session và tham gia

- cần kiểm soát state transition
- dễ phát sinh race condition nếu nhiều người tham gia cùng lúc
- nên ưu tiên kiểm tra quyền và trạng thái hiện tại trước khi cập nhật

#### 4.6.3. Nhóm payment

- cần chữ ký, timestamp, transaction reference
- cần tách callback logic khỏi UI
- cần log được request/response quan trọng

#### 4.6.4. Nhóm staff operations

- cần độ tin cậy cao vì chạm vào trạng thái vận hành thực tế
- action phải idempotent hoặc ít nhất chống submit lặp ở UI/backend

### 4.7. Xử lý lỗi và chế độ suy giảm

#### 4.7.1. Ma trận suy giảm

| Thành phần lỗi | Cách suy giảm hợp lý |
|---|---|
| Cloudinary unavailable | fallback local upload |
| VNPay config thiếu | chặn tạo payment và trả lỗi cấu hình |
| SMTP lỗi | không làm hỏng transaction chính nếu email là side effect |
| Scheduler lỗi cục bộ | retry ở chu kỳ sau, cần log |
| Frontend không gọi được backend | hiển thị lỗi có hướng xử lý |

#### 4.7.2. Nguyên tắc suy giảm

- Không để side effect phá transaction chính khi không cần thiết.
- Không để payment callback đi đường vòng qua frontend mới cập nhật được dữ liệu.
- Có fallback cho upload thay vì phụ thuộc cứng vào cloud service.

### 4.8. Chiến lược kiểm thử và chất lượng

Codebase đã có:

- test backend theo module
- Postman collections cho nhiều nhóm API
- pipeline `mvnw.cmd clean verify`
- frontend build check qua `npm run build`

Khuyến nghị tiếp theo:

- thêm `npm run lint` vào pipeline
- thêm test tích hợp cho payment callback và check-in flow
- chuẩn hóa test data cho booking edge cases

### 4.9. Định hướng hiện thực và giới hạn có chủ đích

Thiết kế hiện tại chấp nhận:

- modular monolith thay vì phân tán quá sớm
- scheduler polling thay vì message broker phức tạp
- PostgreSQL làm nguồn chân lý duy nhất
- CI/CD tập trung vào build và verify trước, chưa phải enterprise-grade full automation

### 4.10. Các kịch bản chất lượng trọng yếu và phản ứng kiến trúc

#### 4.10.1. Kịch bản 1 — booking tăng nhanh vào giờ cao điểm

Phản ứng:

- giữ transaction booking ngắn
- tối ưu query availability
- cân nhắc index và read model nếu phát sinh bottleneck

#### 4.10.2. Kịch bản 2 — VNPay callback chậm hoặc lỗi

Phản ứng:

- xác minh trạng thái thanh toán ở backend
- log transaction reference
- cho phép retry điều tra thủ công hoặc endpoint nội bộ nếu cần

#### 4.10.3. Kịch bản 3 — upload service ngoài bị lỗi

Phản ứng:

- fallback local upload
- tiếp tục cho phép owner/staff thao tác ở mức chấp nhận được

#### 4.10.4. Kịch bản 4 — scheduler bỏ sót trạng thái quá hạn

Phản ứng:

- quét lại ở chu kỳ sau
- tách processor/service rõ trách nhiệm
- theo dõi log theo booking item hoặc participation id

### 4.11. Rủi ro kiến trúc còn lại

- Một số luồng payment và state transition vẫn cần test tích hợp sâu hơn.
- Chưa thấy migration framework chuyên biệt như Flyway/Liquibase.
- CI hiện tại chưa có quality gate đầy đủ cho frontend lint/test.
- Event bus nội bộ đủ cho hiện tại nhưng chưa thay thế được message infrastructure ở quy mô lớn.

---

## 5. Phụ lục — Ma trận mở rộng

### 5.1. Mở rộng theo quy mô triển khai

| Mức độ | Kiến trúc phù hợp |
|---|---|
| Demo / đồ án | Frontend + backend + PostgreSQL, scheduler nội bộ |
| Small production | Frontend static host + backend container + managed PostgreSQL |
| Medium growth | Tách worker/scheduler, bổ sung Redis/queue, object storage chuẩn hóa |
| Large scale | Tách payment/notification/reporting service, observability tập trung |

### 5.2. Liên hệ giữa kiến trúc và thông điệp sản phẩm

Thông điệp sản phẩm của dự án nên là:

- quản lý sân không chỉ ở lớp thông tin
- booking không chỉ là tạo record
- vận hành thực tế gồm payment, participation, QR check-in và settlement

Kiến trúc được đề xuất hỗ trợ đúng thông điệp đó bằng cách tổ chức hệ thống quanh các luồng giao dịch thực tế.

---

## A. Phụ lục — Hồ sơ quyết định kiến trúc (ADR)

### A.1. ADR-01: Chọn kiến trúc frontend tách riêng khỏi backend

Quyết định:

- frontend React/Vite và backend Spring Boot tách biệt

Lý do:

- dễ chia việc
- deploy linh hoạt
- API trở thành contract rõ ràng

### A.2. ADR-02: Chọn modular monolith cho backend

Quyết định:

- không tách microservice ở giai đoạn hiện tại

Lý do:

- giảm độ phức tạp
- giữ transaction consistency
- phù hợp năng lực vận hành của nhóm

### A.3. ADR-03: Chọn PostgreSQL làm nguồn chân lý giao dịch

Quyết định:

- booking, payment, participation, court management nằm trên PostgreSQL

Lý do:

- quan hệ dữ liệu rõ
- transaction mạnh
- dễ kiểm soát integrity

### A.4. ADR-04: Chọn JWT stateless cho xác thực API

Quyết định:

- backend xác thực theo token và phân quyền theo vai trò

Lý do:

- phù hợp SPA
- đơn giản để scale ngang backend

### A.5. ADR-05: Chọn backend làm điểm duy nhất tạo payment URL

Quyết định:

- frontend không tự ký thanh toán

Lý do:

- giữ secret phía server
- kiểm soát transaction reference và logic nghiệp vụ

### A.6. ADR-06: Chọn scheduler nội bộ cho auto-cancel

Quyết định:

- dùng `@Scheduled` và service/processor thay cho queue phức tạp

Lý do:

- dễ hiện thực
- phù hợp tải hiện tại
- đủ cho rule quét quá hạn theo phút

### A.7. ADR-07: Chọn upload có fallback local

Quyết định:

- ưu tiên Cloudinary nếu cấu hình đủ, fallback local upload nếu không

Lý do:

- giảm phụ thuộc tuyệt đối vào external service
- giúp local dev và demo thuận lợi hơn

### A.8. ADR-08: Chọn CI chính ở Azure Pipelines

Quyết định:

- build frontend và verify backend trong Azure Pipelines, sau đó đồng bộ GitHub để phục vụ deploy

Lý do:

- kiểm soát build tập trung
- bám sát quy trình DevOps hiện có của repo

---

## B. Phụ lục — Dấu vết hiện thực trong repo

Các nhận định trong tài liệu này được neo vào codebase hiện tại:

- `frontend/src/app/routes/AppRoutes.jsx`: sơ đồ route theo vai trò và trang chính.
- `frontend/src/shared/api/http.js`: base URL production-like và adapter mock.
- `backend/src/main/java/com/badmintonclub/common/config/SecurityConfig.java`: phân quyền endpoint.
- `backend/src/main/java/com/badmintonclub/modules/*/api/*Controller.java`: danh mục API nghiệp vụ.
- `backend/src/main/java/com/badmintonclub/modules/schedules/application/*`: scheduler auto-cancel.
- `backend/src/main/java/com/badmintonclub/common/event/SimpleDomainEventBus.java`: event bus nội bộ.
- `backend/src/main/java/com/badmintonclub/modules/upload/application/UploadService.java`: upload với fallback local.
- `azure-pipelines.yml`: CI/CD hiện tại.
- `backend/docker-compose.yml`, `backend/Dockerfile`, `frontend/Dockerfile`: chiến lược đóng gói và local infra.

---

## Kết luận

Tài liệu này giữ trọng tâm và cách tổ chức tương tự file mẫu ở chỗ nó không chỉ liệt kê công nghệ, mà đi từ bối cảnh bài toán đến use case, từ kiến trúc đến triển khai, từ quyết định thiết kế đến giới hạn thực tế. Với dự án badminton-club-manager, lựa chọn hợp lý nhất ở giai đoạn hiện tại là giữ backend theo modular monolith, lấy PostgreSQL làm nguồn chân lý giao dịch, tách frontend thành SPA độc lập, và dùng các tích hợp ngoài như VNPay, Cloudinary, SMTP dưới dạng adapter rõ ràng.

Nếu cần phát triển tiếp, hướng mở rộng phù hợp nhất là bổ sung migration framework, hoàn thiện quality gate trong CI, tăng độ quan sát hệ thống, và chỉ tách service khi một năng lực thực sự trở thành nút thắt vận hành.

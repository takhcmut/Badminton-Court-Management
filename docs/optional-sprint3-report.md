# Sprint 3 Optional Report

## 1. Mục tiêu của phần Optional

Theo yêu cầu trong ảnh đính kèm, phần Optional gồm 2 nội dung:

- Trình bày công nghệ của dự án: Tech Lead phụ trách.
- Trình bày CI/CD của dự án: DevOps phụ trách.

Lưu ý:

- Nhóm có thể không báo cáo phần Optional.
- Tuy nhiên điểm chấm có thể thấp hơn khoảng `0.5 - 1.5` điểm.

Vì vậy, nếu muốn tối ưu điểm số, phần Optional nên được chuẩn bị như một phần bổ sung để chứng minh:

- Nhóm có định hướng kiến trúc rõ ràng.
- Nhóm hiểu công nghệ mình đang dùng, không chỉ làm theo.
- Nhóm có quy trình build, test, deploy đủ bài bản.

---

## 2. Phạm vi nên trình bày khi báo cáo

### 2.1. Phần Tech Lead

Cần trả lời được các câu hỏi sau:

- Dự án đang giải quyết bài toán gì?
- Hệ thống được chia thành các thành phần nào?
- Vì sao nhóm chọn stack công nghệ hiện tại?
- Backend, frontend, database và tích hợp ngoài đang phối hợp với nhau như thế nào?
- Thiết kế hiện tại có hỗ trợ mở rộng, bảo trì và test không?

### 2.2. Phần DevOps

Cần trả lời được các câu hỏi sau:

- Source code đang được quản lý và làm việc nhóm như thế nào?
- Khi code được đẩy lên nhánh chính thì pipeline chạy những bước gì?
- Hệ thống build, test và deploy ra sao?
- Secret và biến môi trường đang được tách khỏi source code như thế nào?
- CI/CD hiện tại mang lại lợi ích gì cho nhóm?

---

## 3. Nội dung Optional đề xuất cho dự án này

### 3.1. Tổng quan hệ thống

Tên dự án: `badminton-club-manager`

Mục tiêu chính của hệ thống:

- Quản lý sân cầu lông và thông tin sân.
- Hỗ trợ booking sân.
- Hỗ trợ chia sẻ suất chơi, mời người tham gia.
- Quản lý thanh toán và check-in.
- Hỗ trợ vai trò người dùng như owner, staff, user.

Hệ thống hiện tại được tổ chức theo mô hình client-server:

- Frontend chịu trách nhiệm giao diện và tương tác người dùng.
- Backend cung cấp REST API, xử lý nghiệp vụ và bảo mật.
- PostgreSQL lưu trữ dữ liệu nghiệp vụ.
- Một số dịch vụ ngoài hỗ trợ upload ảnh, email và thanh toán.

---

### 3.2. Công nghệ dự án

### Frontend

Frontend đang dùng các công nghệ chính:

- `React 19`: xây dựng giao diện theo component.
- `Vite 7`: hỗ trợ môi trường phát triển nhanh và build production.
- `React Router DOM 7`: quản lý điều hướng trang.
- `Axios`: gọi API tới backend.
- `Tailwind CSS 4`: hỗ trợ styling.
- `html5-qrcode`, `qrcode.react`, `react-qr-code`: phục vụ luồng QR/check-in.

Lý do chọn:

- React phù hợp với SPA và dễ chia nhỏ UI theo module.
- Vite cho tốc độ dev nhanh, build gọn.
- Tách riêng frontend giúp nhóm phát triển song song với backend.

### Backend

Backend đang dùng các công nghệ chính:

- `Java 21`
- `Spring Boot 3.3.5`
- `Spring Web`: xây dựng REST API.
- `Spring Security`: xác thực và phân quyền.
- `Spring Data JPA`: truy cập dữ liệu.
- `PostgreSQL`: hệ quản trị cơ sở dữ liệu chính.
- `Maven`: build và quản lý dependency.
- `JUnit / Spring Boot Test / Spring Security Test`: kiểm thử backend.
- `springdoc OpenAPI`: hỗ trợ tài liệu API.
- `JWT`: xác thực theo token.

Lý do chọn:

- Spring Boot phù hợp với dự án quản lý nghiệp vụ tương đối nhiều rule.
- Java + Spring hỗ trợ tốt cho phân tầng rõ ràng, dễ test, dễ mở rộng.
- PostgreSQL mạnh về dữ liệu quan hệ, phù hợp cho booking, user, payment, schedule.

### Dịch vụ và tích hợp ngoài

Hệ thống đang tích hợp thêm:

- `Cloudinary`: upload và lưu trữ ảnh.
- `SMTP mail`: gửi email.
- `VNPAY`: xử lý thanh toán.
- `Neon/PostgreSQL cloud`: cấu hình datasource production đang hướng tới môi trường database cloud.

Ý nghĩa:

- Hệ thống không chỉ là CRUD nội bộ mà đã có các tích hợp gần với môi trường thực tế.

---

### 3.3. Kiến trúc và tổ chức mã nguồn

Repo hiện tại được chia thành các phần chính:

- `frontend/`: mã nguồn giao diện.
- `backend/`: mã nguồn API và nghiệp vụ.
- `scripts/db/`: script khởi tạo và thay đổi dữ liệu.
- `docs/`: tài liệu làm việc nhóm.
- `reports/`: các báo cáo test.

### Kiến trúc backend

Backend được tổ chức theo module nghiệp vụ, ví dụ:

- `auth`
- `booking`
- `court`
- `payment`
- `staff`
- `upload`
- `schedules`

Trong mỗi module đã có xu hướng tách theo lớp:

- `api`: controller nhận request.
- `application`: xử lý use case/nghiệp vụ.
- `domain`: model hoặc DTO nghiệp vụ.
- `infrastructure`: persistence, entity, repository.

Điểm mạnh khi trình bày:

- Phân tầng rõ ràng giúp dễ bảo trì.
- Dễ chia việc theo module cho team.
- Dễ test từng lớp.
- Giảm phụ thuộc chéo giữa controller và persistence.

### Kiến trúc frontend

Frontend đi theo hướng tách feature:

- `features/auth`
- `features/booking`
- `features/court`
- `features/payment`
- `features/staff`
- `shared`
- `app`

Điểm mạnh khi trình bày:

- Dễ phát triển độc lập theo chức năng.
- UI, API client và page được gom theo feature.
- Thuận lợi khi mở rộng thêm vai trò hoặc màn hình mới.

---

### 3.4. Database và dữ liệu

Database hiện tại dùng `PostgreSQL`.

Một số điểm nên nhấn mạnh:

- Dữ liệu quan hệ phù hợp với bài toán user, booking, payment, court, staff.
- Repo có thư mục `scripts/db/` để quản lý script khởi tạo và thay đổi dữ liệu.
- `backend/docker-compose.yml` cho phép dựng nhanh môi trường app + database khi cần chạy local theo container.

Nếu thuyết trình, có thể nói ngắn gọn:

> Nhóm chọn PostgreSQL vì dữ liệu của bài toán có quan hệ rõ ràng, cần đảm bảo tính nhất quán cho booking, thanh toán và lịch sân.

---

### 3.5. Quy trình làm việc nhóm và kiểm soát chất lượng

Ngoài phần code, repo cũng đã có tài liệu quy ước làm việc nhóm trong `docs/team-workflow.md`.

Các điểm đáng nhấn mạnh:

- Có quy ước commit theo `Conventional Commits`.
- Có rule về PR title, reviewer và merge strategy.
- Có Definition of Done để kiểm soát chất lượng đầu ra.
- Có nguyên tắc quản lý thay đổi database trong `scripts/db/`.

Ý nghĩa khi trình bày:

- Nhóm không làm việc theo kiểu mạnh ai nấy code.
- Có quy trình để giảm lỗi khi tích hợp nhiều thành viên.
- DevOps không chỉ là deploy, mà còn là chuẩn hóa cách đưa code vào hệ thống.

### 3.6. CI/CD hiện tại của dự án

Pipeline hiện có trong file `azure-pipelines.yml`.

### Quy trình CI

Khi có code trên nhánh `main` hoặc tạo PR vào `main`, pipeline sẽ chạy:

1. Checkout source code.
2. Dùng `Node 20`.
3. Kiểm tra và cấu hình `Java 21`.
4. Build frontend bằng:
   - `npm ci`
   - `npm run build`
5. Build và test backend bằng:
   - `./mvnw.cmd clean verify`

Ý nghĩa:

- Frontend phải build thành công trước.
- Backend phải pass verify/test trước.
- Nhóm giảm rủi ro đẩy code lỗi lên nhánh chính.

### Quy trình CD

Sau khi pipeline thành công trên `main`, pipeline tiếp tục:

- cấu hình remote GitHub bằng secret
- force push code từ Azure pipeline sang GitHub repository
- mục tiêu là kích hoạt luồng deploy tiếp theo cho môi trường đang dùng với Render

Nói đơn giản:

- Azure DevOps đang làm CI chính.
- GitHub/Render đang đóng vai trò trung gian cho bước deploy production.

### Lợi ích của CI/CD hiện tại

- Tự động hóa build và test.
- Phát hiện lỗi sớm khi tích hợp code.
- Giảm phụ thuộc vào thao tác thủ công.
- Tạo thói quen làm việc gần với quy trình dự án thực tế.

---

### 3.7. Quản lý môi trường và secret

Dự án đã có dấu hiệu tách cấu hình khỏi code thông qua biến môi trường:

- database URL, username, password
- JWT secret
- Cloudinary config
- mail config
- VNPAY config

Điểm nên trình bày:

- Secret không nên hard-code trong source code.
- Ở local có thể dùng `.env`.
- Trên pipeline dùng variable group.
- Khi deploy production, secret được cấu hình theo môi trường chạy.

Đây là một điểm cộng lớn cho phần DevOps vì cho thấy nhóm có ý thức về bảo mật và tách môi trường.

---

### 3.8. Docker và khả năng triển khai

Repo đang có:

- `backend/Dockerfile`
- `frontend/Dockerfile`
- `backend/docker-compose.yml`

Ý nghĩa khi báo cáo:

- Backend có thể đóng gói thành image Java runtime.
- Frontend có thể build thành static files và serve qua Nginx.
- Docker Compose hỗ trợ dựng nhanh môi trường backend + database.

Đây là minh chứng rằng dự án có thể triển khai tương đối chuẩn, không phụ thuộc hoàn toàn vào máy cá nhân của từng thành viên.

---

## 4. Kịch bản trình bày ngắn gọn đề xuất

### 4.1. Phần Tech Lead

Có thể trình bày theo flow 1-2 phút:

1. Dự án của nhóm là hệ thống quản lý câu lạc bộ cầu lông, tập trung vào quản lý sân, booking, thanh toán và vận hành.
2. Về kiến trúc, nhóm tách frontend React/Vite và backend Spring Boot theo mô hình client-server.
3. Backend chia module theo nghiệp vụ như auth, court, booking, payment, staff để dễ phát triển và bảo trì.
4. Database dùng PostgreSQL vì dữ liệu có quan hệ rõ và cần tính nhất quán.
5. Ngoài ra hệ thống còn tích hợp Cloudinary, email và VNPAY để bám sát bài toán thực tế.

### 4.2. Phần DevOps

Có thể trình bày theo flow 1-2 phút:

1. Nhóm dùng Azure DevOps pipeline để tự động hóa build và test.
2. Khi có PR hoặc code lên `main`, pipeline sẽ build frontend bằng Node 20 và verify backend bằng Java 21 + Maven.
3. Nếu pipeline pass, code sẽ được đồng bộ sang GitHub để phục vụ bước deploy qua Render.
4. Secret được quản lý qua biến môi trường và variable group thay vì hard-code trong source.
5. Repo cũng đã có Dockerfile cho cả frontend/backend và docker-compose cho local setup.

---

## 5. Điểm mạnh nên nhấn trong lúc bảo vệ

- Dự án không chỉ có code chức năng mà đã có tổ chức module rõ ràng.
- Có phân tách frontend, backend, database, external services.
- Có CI/CD thật, không chỉ nói lý thuyết.
- Có dùng Docker và biến môi trường.
- Có test backend trong pipeline.
- Có tích hợp dịch vụ ngoài như thanh toán, email, upload ảnh.

---

## 6. Một số giới hạn có thể nói thẳng nếu bị hỏi sâu

Đây là phần nên trả lời trung thực theo góc nhìn kỹ thuật:

- Pipeline hiện tại đang tập trung mạnh vào build và verify, chưa phải một hệ thống enterprise hoàn chỉnh.
- Bước deploy hiện tại còn đi qua GitHub/Render, nên có thể tối ưu thêm trong tương lai.
- Việc quản lý migration DB vẫn đang dựa trên script thủ công trong `scripts/db/`, chưa dùng công cụ migration chuyên biệt như Flyway.
- Có thể mở rộng thêm quality gate như lint frontend, test coverage, security scan, rollback strategy.

Nói như vậy sẽ tạo cảm giác nhóm hiểu rõ hiện trạng kỹ thuật chứ không tô hồng hệ thống.

---

## 7. Checklist chuẩn bị trước khi báo cáo phần Optional

- Mở sẵn `azure-pipelines.yml` để chỉ vào pipeline thật.
- Mở sẵn `backend/pom.xml` để chỉ stack backend.
- Mở sẵn `frontend/package.json` để chỉ stack frontend.
- Mở sẵn `backend/docker-compose.yml` hoặc các `Dockerfile`.
- Chuẩn bị 1 sơ đồ đơn giản: Frontend -> Backend API -> PostgreSQL + Cloudinary + Mail + VNPAY.
- Nếu có thời gian, chụp thêm ảnh pipeline pass để tăng độ thuyết phục.

---

## 8. Kết luận

Phần Optional của nhóm nên được hiểu là phần trình bày năng lực kỹ thuật tổng thể, không chỉ là liệt kê công nghệ.

Mục tiêu khi báo cáo là chứng minh:

- Nhóm biết mình đang dùng công nghệ gì.
- Nhóm có lý do chọn công nghệ.
- Nhóm có quy trình build, test, deploy rõ ràng.
- Dự án có định hướng gần với sản phẩm thật, không chỉ là bài tập code đơn lẻ.

Nếu cần nói gọn trong một câu kết:

> Phần Optional của nhóm thể hiện rằng dự án không chỉ hoàn thành chức năng, mà còn có kiến trúc công nghệ và quy trình CI/CD đủ rõ để phát triển, kiểm thử và triển khai một cách bài bản.

## Frontend Guidelines - Badminton Club (React + Vite)
Tài liệu này là luật bắt buộc để code frontend đồng nhất và không bị lệch cấu trúc.

## 1) Mục tiêu
- File dễ tìm: nhìn tên thư mục là biết code nằm ở đâu.
- Mỗi nghiệp vụ (auth, booking, court...) tự quản lý UI + logic + API của nó.
- Không import chéo giữa các feature.
- API call đi theo 1 chuẩn duy nhất.

## 2) Cấu trúc thư mục chuẩn (bắt buộc)
Cấu trúc dự án luôn giữ đúng:
- src/main.jsx
- src/app/routes/
- src/app/providers/
- src/shared/api/
- src/shared/components/
- src/shared/hooks/
- src/shared/types/
- src/shared/utils/
- src/features/<feature>/

Cây thư mục:
```text
src/
  main.jsx
  app/
    routes/
    providers/
  shared/
    api/
    components/
    hooks/
    types/
    utils/
  features/
    auth/
    club/
    court/
    booking/
    membership/
    maintenance/
## 3) Luật phụ thuộc (quan trọng nhất)

Luồng import hợp lệ:
- `features/*` được import `shared/*`
- `app/*` được import `shared/*` và `features/*`
- `shared/*` không import `features/*`
- `features/<A>` không import `features/<B>`

Luật cấm:
- Không import trực tiếp code giữa các feature.
- Không gọi `axios/fetch` trực tiếp trong component/page.
- Không đặt logic nghiệp vụ trong `app/routes`.

## 4) Giải thích từng phần và luật đặt code

### 4.1 main.jsx

Vai trò:
- Bootstrap ứng dụng (React root)
- Bọc các Provider cấp cao nhất
- Render App

Luật:
- `main.jsx` không chứa UI nghiệp vụ (không viết màn hình ở đây).
- `main.jsx` không gọi API.

Ví dụ nội dung hợp lệ:
- `BrowserRouter`
- `QueryClientProvider`
- `AuthProvider`
- `App` component

### 4.2 app/

`app/` chứa những thứ "toàn ứng dụng" (global) và chỉ global.

#### 4.2.1 app/routes/

Vai trò:
- Khai báo route cho toàn bộ app.
- Chỉ map URL -> Page của feature.

Luật:
- `routes` chỉ điều hướng, không xử lý nghiệp vụ.
- `routes` không gọi API, không xử lý form.

Ví dụ:
- `/login` -> `features/auth/pages/LoginPage.jsx`
- `/courts` -> `features/court/pages/CourtListPage.jsx`

Một route file chỉ nên chứa danh sách routes và các wrapper cần thiết (guard).

#### 4.2.2 app/providers/

Vai trò:
- Nơi đặt global providers (Auth, QueryClient, Theme, Toast...)

Luật:
- Provider không chứa UI nghiệp vụ.
- Provider không gọi API nghiệp vụ (trừ xử lý auth bootstrap nếu có).

Ví dụ: `AuthProvider`

`AuthProvider` quản lý:
- token, user
- login/logout actions
- inject token vào API interceptor (thông qua `shared/api`)

`AuthProvider` không quản lý:
- màn hình login
- form validation của login

### 4.3 shared/

`shared/` là nơi đặt code dùng chung cho từ 2 feature trở lên.

Luật:
- `shared` không chứa logic của riêng một feature.
- `shared` không import `features`.

#### 4.3.1 shared/api/

Vai trò:
- Tạo HTTP client duy nhất (axios instance)
- Interceptors: gắn token, xử lý lỗi chung
- Chuẩn hóa kiểu response

Bắt buộc có:
- `http.js` (axios instance)
- `interceptors.js` (request/response interceptors)
- `api.types.js` (ApiResponse, PageResponse)

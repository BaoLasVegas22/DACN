# JobConnect — Frontend

Frontend dùng **Next.js App Router, React, JavaScript, TanStack Query và Zod**. Hai trang đăng ký và đăng nhập dựa trên `../Mockups/dang-ky.html` và `../Mockups/dang-nhap.html`; CSS và hình minh họa nằm độc lập trong ứng dụng.

## Chạy cục bộ

Yêu cầu Node.js từ 22.18 trở lên và npm.

```sh
cd Frontend
npm ci
npm run dev
```

Mở `http://127.0.0.1:3000/dang-ky` hoặc `http://127.0.0.1:3000/dang-nhap`. Đường dẫn `/` và đường dẫn cũ `/dang-ky.html` chuyển đến `/dang-ky`; `/dang-nhap.html` chuyển đến `/dang-nhap`.

```sh
npm test
npm run build
npm start
```

`npm run build` tạo bản production trong `.next/`; `npm start` chạy bản build đó. Next.js quản lý tài liệu HTML nên frontend không cần file `index.html` thủ công.

## Cấu trúc chính

- `src/app/layout.jsx`: tài liệu gốc, metadata, CSS chung và provider.
- `src/app/providers.jsx`: `QueryClientProvider`; mỗi phiên render có QueryClient riêng, ổn định trong vòng đời component.
- `src/app/dang-ky/page.jsx`: trang đăng ký.
- `src/app/dang-nhap/page.jsx`: trang đăng nhập, có metadata riêng.
- `src/App.jsx`: bố cục dùng chung, liên kết qua lại giữa hai trang và vai trò đang chọn.
- `src/components/RegisterForm.jsx`: biểu mẫu, thao tác mật khẩu và `useMutation`.
- `src/components/LoginForm.jsx`: email, mật khẩu, vai trò và phản hồi đăng nhập.
- `src/registration.js`: schema Zod, kiểm tra biểu mẫu và chuẩn hóa payload.
- `src/registration-mutation.js`: tùy chọn mutation cho dịch vụ đăng ký.
- `src/login.js`, `src/login-mutation.js`: schema và mutation cho đăng nhập.
- `src/styles.css`, `public/images/`: giao diện và hình minh họa.
- `src/auth-api.js`, `src/components/EmailVerification.jsx`: gọi API có CSRF và xác thực email.
- `tests/`: toàn bộ kiểm thử dữ liệu đăng nhập/đăng ký và mutation; chạy bằng `npm test`.

Các file ứng dụng là JavaScript/JSX; không cần TypeScript hay Vite.

## Hành vi biểu mẫu

- Chọn vai trò ứng viên hoặc nhà tuyển dụng; giữ dữ liệu khi đổi vai trò.
- Zod kiểm tra họ tên, email, mật khẩu tối thiểu 6 ký tự theo mockup và mật khẩu xác nhận.
- Hiện/ẩn từng mật khẩu, hỗ trợ bàn phím, mô tả lỗi cho trình đọc màn hình và focus vào trường lỗi đầu tiên.
- TanStack Query quản lý trạng thái gửi qua mutation. Không tự retry yêu cầu tạo tài khoản; nút gửi có khóa chống gửi trùng.
- Mutation bỏ qua dữ liệu trả về của dịch vụ, được reset sau khi hoàn tất và có `gcTime: 0` để không giữ payload chứa mật khẩu sau khi xử lý. Không cấu hình lưu cache xuống bộ nhớ trình duyệt.
- Đăng nhập có ba vai trò theo mockup: ứng viên, nhà tuyển dụng, quản trị viên. Đăng ký chỉ có ứng viên và nhà tuyển dụng. Chọn vai trò trên giao diện không cấp quyền truy cập hệ thống.
- Trang đăng ký có nút “Tiếp tục với Google” và biểu tượng Google lưu cục bộ. Hiện chỉ triển khai giao diện: nút hiển thị thông báo tính năng sắp có, không kiểm tra các ô email/mật khẩu, không tải SDK Google và không gửi dữ liệu. Đăng nhập Google thực tế sẽ được tích hợp khi có cấu hình và dịch vụ xác thực.
- Đăng ký đã kết nối Spring Boot qua proxy `/api/auth/*`: lấy CSRF trong phiên Redis, gửi dữ liệu và hiển thị lỗi theo trường. Sau thành công, cần mở email trong Mailpit và xác thực trước khi đăng nhập.
- API đăng nhập và tài khoản demo chưa được kết nối. Google vẫn chỉ có giao diện như phạm vi đã chọn.

## Kết nối backend

Chạy backend theo hướng dẫn trong `../Backend/README.md`. `App.jsx` truyền service `registerAccount` từ `src/auth-api.js` vào biểu mẫu. Next.js proxy API về `BACKEND_URL` phía server, mặc định `http://127.0.0.1:8081`. Có thể tạo `.env.local` theo `.env.example`, rồi khởi động lại dev server khi đổi URL.

Trang `/xac-thuc-email` đọc token từ fragment của liên kết trong email, xóa fragment khỏi URL và chỉ gửi xác thực khi người dùng bấm nút. Token được gửi trong JSON cùng CSRF, không đi trong đường dẫn HTTP.

`RegisterForm` nhận `onRegister` là hàm bất đồng bộ và `loginHref` là đường dẫn đăng nhập tùy chọn. Hàm `onRegister(payload)` cần reject khi đăng ký thất bại; chỉ khi Promise hoàn tất giao diện mới báo thành công. Tích hợp dịch vụ từ Client Component, không truyền hàm thông thường qua ranh giới Server Component.

Payload gồm `fullName`, `email`, `password`, `accountType` (`candidate` hoặc `employer`), không gồm `confirmPassword`. Các trường danh tính được trim; mật khẩu được giữ nguyên. Zod kiểm tra vai trò và loại bỏ trường không thuộc schema.

Hợp đồng đăng ký đã được triển khai tại `POST /api/auth/register`; xác thực email tại `POST /api/auth/verify-email`. Xem cấu trúc dữ liệu, lỗi và cách chạy MySQL/Redis/Mailpit trong `../Backend/README.md`. Backend kiểm tra dữ liệu và quyền đăng ký vai trò độc lập với frontend.

`LoginForm` nhận `onLogin(payload)` là hàm bất đồng bộ. Payload gồm `email`, `password`, `accountType` (`candidate`, `employer` hoặc `admin`). Hàm tích hợp cần thiết lập phiên đăng nhập theo hợp đồng backend và reject khi xác thực thất bại. Giao diện chỉ thông báo thành công khi Promise hoàn tất; không tự lưu token hoặc mật khẩu. Quyền thực tế phải do backend xác định sau khi kiểm tra thông tin đăng nhập.

## Tài liệu thư viện

- [Next.js App Router](https://nextjs.org/docs/app/getting-started/installation)
- [TanStack Query — Mutations](https://tanstack.com/query/latest/docs/framework/react/guides/mutations)
- [Zod — Schema](https://zod.dev/api)

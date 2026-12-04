# JobConnect — Frontend

Frontend dùng **Next.js App Router, React, JavaScript, TanStack Query và Zod**. Hai trang đăng ký và đăng nhập dựa trên `../Mockups/dang-ky.html` và `../Mockups/dang-nhap.html`; CSS và hình minh họa nằm độc lập trong ứng dụng.

## Chạy cục bộ

Yêu cầu Node.js từ 22.18 trở lên và npm.

```sh
cd Frontend
npm ci
npm run dev
```

Mở `http://127.0.0.1:3000/` để xem trang chủ, `/tim-viec-lam` để tìm việc, `/dang-ky` để đăng ký hoặc `/dang-nhap` để đăng nhập. Đường dẫn cũ `/trang-chu.html` chuyển đến `/`; `/tim-viec-lam.html` chuyển đến `/tim-viec-lam`; `/dang-ky.html` chuyển đến `/dang-ky`; `/dang-nhap.html` chuyển đến `/dang-nhap`.

## Trang chủ

Trang `/` dựa trên `../Mockups/trang-chu.html`, gồm hero tìm kiếm, doanh nghiệp đang tuyển, việc làm, nhóm kỹ năng và lời mời tạo tài khoản. `Home.jsx` dùng TanStack Query để đọc `/api/home` và `/api/jobs`; `jobs-api.js` kiểm tra phản hồi bằng Zod. Next.js proxy các API này về `BACKEND_URL` như phần xác thực.

- Không có dữ liệu tuyển dụng mẫu. Khi database trống, hiển thị số 0 và thông báo chưa có doanh nghiệp/việc làm; lỗi mạng có thông báo riêng và nút thử lại.
- Ô tìm kiếm, nút xem tất cả, doanh nghiệp và nhóm kỹ năng dẫn đến trang `/tim-viec-lam` với bộ lọc trong URL. Các liên kết tìm kiếm cũ ở trang chủ vẫn đọc được.
- Chi tiết mở trong hộp thoại từ API `/api/jobs/{id}`, hỗ trợ đóng bằng Escape và nút đóng. URL có `job=<id>` để mở lại đúng tin.
- Nút lưu gọi PUT/DELETE có CSRF và cookie phiên; danh sách lưu lấy từ backend theo từng tài khoản. Khách được dẫn tới đăng nhập; chỉ ứng viên có quyền lưu việc làm.
- JobBot **AI chỉnh CV** luôn hiển thị ở góc dưới bên phải trang chủ. Ứng viên đăng nhập có thể chọn tin tuyển dụng hoặc dán yêu cầu, dán nội dung CV để nhận bản đề xuất chỉnh câu chữ; kết quả có thể sửa/sao chép và không tự lưu. Backend cần cấu hình `OPENAI_API_KEY`; khi bấm tạo đề xuất, nội dung được gửi tới OpenAI.
- Header đọc phiên hiện tại và liên kết tới tài khoản đã đăng nhập. Logo trên trang xác thực cũng dẫn về trang chủ.
- `home.css` chứa kiểu giao diện riêng; `Brand.jsx` và `CareerIllustration.jsx` dùng chung với các trang xác thực.

Backend đã có API hồ sơ công ty và quản lý tin tuyển dụng cho nhà tuyển dụng. Chi tiết API, cách bật JobBot và dữ liệu kiểm thử xem [Backend/README.md](../Backend/README.md#backend-làm-gì-và-code-nằm-ở-đâu).

## Trang tìm việc làm

`/tim-viec-lam` dựa trên `Mockups/tim-viec-lam.html`. `JobSearch.jsx` gọi `/api/jobs` để lấy kết quả và `/api/jobs/filters` để lấy địa điểm/kỹ năng từ dữ liệu thật.

- Có tìm theo từ khóa/doanh nghiệp/kỹ năng, địa điểm; lọc kinh nghiệm dưới 2 năm, 2–3 năm hoặc từ 4 năm; sắp xếp mới nhất hoặc lương cao. Đổi bộ lọc/sắp xếp sẽ quay lại trang kết quả đầu tiên.
- Các bộ lọc nằm trong query `q`, `location`, `company`, `experience`, `sort`, `page`. Tải lại/chia sẻ URL giữ nguyên lựa chọn. Có nút xóa từng bộ lọc và đặt lại tất cả.
- Phân trang chạy ở backend; thẻ việc làm, hộp thoại chi tiết và lưu/bỏ lưu dùng lại thành phần/logic của trang chủ. `RecruitmentLayout.jsx` và `JobSearchForm.jsx` được dùng chung cho hai trang.
- `jobs.css` bổ sung bố cục sidebar/kết quả, hỗ trợ điện thoại. Bộ lọc có thể thu gọn bằng phần tiêu đề.
- Có trạng thái đang tải, không có dữ liệu, không tìm thấy kết quả và lỗi có thể thử lại. Không tạo dữ liệu tuyển dụng mẫu.

Ví dụ: `/tim-viec-lam?q=Java&location=H%C3%A0%20N%E1%BB%99i&experience=mid&sort=salary`.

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
- `src/components/LoginSession.jsx`: kết nối đăng nhập, kiểm tra phiên khi mở trang và đăng xuất.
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
- Đăng nhập đã kết nối API, chỉ chấp nhận tài khoản đã xác thực email và đúng vai trò. Sau thành công tự chuyển về trang chủ bằng `router.replace('/')`; đăng nhập thất bại giữ nguyên biểu mẫu và hiển thị lỗi. `GET /api/auth/me` khôi phục thông tin khi tải lại trang. Đăng xuất hủy phiên ở backend trước khi xóa thông tin hiển thị.
- Giao diện đăng nhập không có tùy chọn dùng tài khoản demo. Google vẫn chỉ có giao diện như phạm vi đã chọn. Lựa chọn quản trị viên không cấp quyền; database hiện chưa hỗ trợ tạo tài khoản admin.

## Kết nối backend

Chạy backend theo hướng dẫn trong `../Backend/README.md`. `App.jsx` truyền service `registerAccount` từ `src/auth-api.js` vào biểu mẫu. Next.js proxy API về `BACKEND_URL` phía server, mặc định `http://127.0.0.1:8081`. Có thể tạo `.env.local` theo `.env.example`, rồi khởi động lại dev server khi đổi URL.

Trang `/xac-thuc-email` đọc token từ fragment của liên kết trong email, xóa fragment khỏi URL và chỉ gửi xác thực khi người dùng bấm nút. Token được gửi trong JSON cùng CSRF, không đi trong đường dẫn HTTP.

`RegisterForm` nhận `onRegister` là hàm bất đồng bộ và `loginHref` là đường dẫn đăng nhập tùy chọn. Hàm `onRegister(payload)` cần reject khi đăng ký thất bại; chỉ khi Promise hoàn tất giao diện mới báo thành công. Tích hợp dịch vụ từ Client Component, không truyền hàm thông thường qua ranh giới Server Component.

Payload gồm `fullName`, `email`, `password`, `accountType` (`candidate` hoặc `employer`), không gồm `confirmPassword`. Các trường danh tính được trim; mật khẩu được giữ nguyên. Zod kiểm tra vai trò và loại bỏ trường không thuộc schema.

Hợp đồng đăng ký đã được triển khai tại `POST /api/auth/register`; xác thực email tại `POST /api/auth/verify-email`. Xem cấu trúc dữ liệu, lỗi và cách chạy MySQL/Redis/Mailpit trong `../Backend/README.md`. Backend kiểm tra dữ liệu và quyền đăng ký vai trò độc lập với frontend.

`LoginSession` truyền `onLogin(payload)` vào `LoginForm`, gọi `POST /api/auth/login` qua `loginAccount` và cập nhật dữ liệu tài khoản công khai trong TanStack Query. Payload gồm `email`, `password`, `accountType` (`candidate`, `employer` hoặc `admin`). Lỗi sai thông tin, chưa xác thực email và lỗi mạng được hiển thị từ API. Không tự retry đăng nhập; biểu mẫu khóa khi đang gửi và mutation được reset sau khi hoàn tất.

`getCurrentAccount` gọi `GET /api/auth/me`; chưa có phiên/hết phiên trả `null`, lỗi dịch vụ vẫn được báo riêng. `logoutAccount` lấy CSRF mới rồi gọi `POST /api/auth/logout`. Cookie HttpOnly được trình duyệt giữ; không lưu mật khẩu, cookie phiên hoặc token trong localStorage/sessionStorage. Chỉ thông tin công khai được giữ trong query `['auth', 'me']`.

Để thử: đăng ký → mở Mailpit xác thực → đăng nhập đúng vai trò → tự chuyển về trang chủ. Tải lại trang để kiểm tra phiên; bấm tên tài khoản trên header để về `/dang-nhap` và đăng xuất. Trang chủ đã kết nối API; các màn hình quản lý khác trong Mockups chưa được chuyển thành ứng dụng frontend.

## Tài liệu thư viện

- [Next.js App Router](https://nextjs.org/docs/app/getting-started/installation)
- [TanStack Query — Mutations](https://tanstack.com/query/latest/docs/framework/react/guides/mutations)
- [Zod — Schema](https://zod.dev/api)

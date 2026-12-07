# JobConnect — Frontend

Frontend dùng **Next.js App Router, React, JavaScript, TanStack Query và Zod**. Hai trang đăng ký và đăng nhập dựa trên `../Mockups/dang-ky.html` và `../Mockups/dang-nhap.html`; CSS và hình minh họa nằm độc lập trong ứng dụng.

Giao diện tuyển dụng dùng tông xanh đậm–xanh ngọc thống nhất giữa trang chủ, tìm việc và xác thực. Trang chủ có thanh tìm kiếm theo từ khóa/địa điểm, hình CV minh họa, lối tắt khám phá, doanh nghiệp, việc làm và nhóm kỹ năng. CV trong phần đầu trang chỉ là hình trang trí, chưa có chức năng tạo hoặc quản lý CV. Danh sách và số liệu vẫn lấy từ API thật, có trạng thái trống/lỗi riêng; không thêm dữ liệu mẫu vào ứng dụng.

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
- `src/components/LoginSession.jsx`: kết nối đăng nhập, kiểm tra phiên và chuyển người đã đăng nhập tới khu vực tài khoản theo vai trò; đăng xuất ở menu avatar.
- `src/registration.js`: schema Zod, kiểm tra biểu mẫu và chuẩn hóa payload.
- `src/registration-mutation.js`: tùy chọn mutation cho dịch vụ đăng ký.
- `src/login.js`, `src/login-mutation.js`: schema và mutation cho đăng nhập.
- `src/styles.css`, `public/images/`: giao diện và hình minh họa.
- `src/auth-api.js`, `src/components/EmailVerification.jsx`: gọi API có CSRF và xác thực email.
- `tests/`: toàn bộ kiểm thử dữ liệu đăng nhập/đăng ký và mutation; chạy bằng `npm test`.

Các file ứng dụng là JavaScript/JSX; không cần TypeScript hay Vite.

## Hành vi biểu mẫu

- Header của trang đăng nhập và đăng ký không có menu “Trang chủ / Đăng nhập / Tạo tài khoản”; bấm logo JobConnect để về trang chủ. Liên kết chuyển giữa đăng nhập và đăng ký nằm dưới biểu mẫu.
- Chọn vai trò ứng viên hoặc nhà tuyển dụng; giữ dữ liệu khi đổi vai trò.
- Zod kiểm tra họ tên, email, mật khẩu tối thiểu 6 ký tự theo mockup và mật khẩu xác nhận.
- Hiện/ẩn từng mật khẩu, hỗ trợ bàn phím, mô tả lỗi cho trình đọc màn hình và focus vào trường lỗi đầu tiên.
- TanStack Query quản lý trạng thái gửi qua mutation. Không tự retry yêu cầu tạo tài khoản; nút gửi có khóa chống gửi trùng.
- Mutation bỏ qua dữ liệu trả về của dịch vụ, được reset sau khi hoàn tất và có `gcTime: 0` để không giữ payload chứa mật khẩu sau khi xử lý. Không cấu hình lưu cache xuống bộ nhớ trình duyệt.
- Đăng nhập và đăng ký chỉ có hai vai trò: ứng viên và nhà tuyển dụng. Frontend không hiển thị hoặc gửi vai trò quản trị viên. Chọn vai trò trên giao diện không cấp quyền truy cập hệ thống.
- Đăng ký bằng email. Đã bỏ nút Google khi chưa có OAuth thực tế để tránh thao tác không hoạt động.
- Đăng ký đã kết nối Spring Boot qua proxy `/api/auth/*`: lấy CSRF trong phiên Redis, gửi dữ liệu và hiển thị lỗi theo trường. Sau thành công, cần mở email trong Mailpit và xác thực trước khi đăng nhập.
- Đăng nhập đã kết nối API, chỉ chấp nhận tài khoản đã xác thực email và đúng vai trò. Sau thành công tự chuyển về trang chủ bằng `router.replace('/')`; đăng nhập thất bại giữ nguyên biểu mẫu và hiển thị lỗi. `GET /api/auth/me` khôi phục thông tin khi tải lại trang. Đăng xuất hủy phiên ở backend trước khi xóa thông tin hiển thị.
- Giao diện đăng nhập không có tùy chọn dùng tài khoản demo hoặc quản trị viên. Quyền kiểm duyệt được cấu hình riêng ở backend; không đăng ký qua giao diện công khai.

## Kết nối backend

Chạy backend theo hướng dẫn trong `../Backend/README.md`. `App.jsx` truyền service `registerAccount` từ `src/auth-api.js` vào biểu mẫu. Next.js proxy API về `BACKEND_URL` phía server, mặc định `http://127.0.0.1:8081`. Có thể tạo `.env.local` theo `.env.example`, rồi khởi động lại dev server khi đổi URL.

Trang `/xac-thuc-email` đọc token từ fragment của liên kết trong email, xóa fragment khỏi URL và chỉ gửi xác thực khi người dùng bấm nút. Token được gửi trong JSON cùng CSRF, không đi trong đường dẫn HTTP.

`RegisterForm` nhận `onRegister` là hàm bất đồng bộ và `loginHref` là đường dẫn đăng nhập tùy chọn. Hàm `onRegister(payload)` cần reject khi đăng ký thất bại; chỉ khi Promise hoàn tất giao diện mới báo thành công. Tích hợp dịch vụ từ Client Component, không truyền hàm thông thường qua ranh giới Server Component.

Payload gồm `fullName`, `email`, `password`, `accountType` (`candidate` hoặc `employer`), không gồm `confirmPassword`. Các trường danh tính được trim; mật khẩu được giữ nguyên. Zod kiểm tra vai trò và loại bỏ trường không thuộc schema.

Hợp đồng đăng ký đã được triển khai tại `POST /api/auth/register`; xác thực email tại `POST /api/auth/verify-email`. Xem cấu trúc dữ liệu, lỗi và cách chạy MySQL/Redis/Mailpit trong `../Backend/README.md`. Backend kiểm tra dữ liệu và quyền đăng ký vai trò độc lập với frontend.

`LoginSession` truyền `onLogin(payload)` vào `LoginForm`, gọi `POST /api/auth/login` qua `loginAccount` và cập nhật dữ liệu tài khoản công khai trong TanStack Query. Payload gồm `email`, `password`, `accountType` (`candidate` hoặc `employer`). Lỗi sai thông tin, chưa xác thực email và lỗi mạng được hiển thị từ API. Không tự retry đăng nhập; biểu mẫu khóa khi đang gửi và mutation được reset sau khi hoàn tất.

`getCurrentAccount` gọi `GET /api/auth/me`; chưa có phiên/hết phiên trả `null`, lỗi dịch vụ vẫn được báo riêng. `logoutAccount` lấy CSRF mới rồi gọi `POST /api/auth/logout`. Cookie HttpOnly được trình duyệt giữ; không lưu mật khẩu, cookie phiên hoặc token trong localStorage/sessionStorage. Chỉ thông tin công khai được giữ trong query `['auth', 'me']`.

Để thử: đăng ký → mở Mailpit xác thực → đăng nhập đúng vai trò → tự chuyển về trang chủ. Tải lại trang để kiểm tra phiên; bấm tên tài khoản trên header để mở menu hồ sơ, đơn ứng tuyển, lịch phỏng vấn, cài đặt và đăng xuất.

## Tài liệu thư viện

- [Next.js App Router](https://nextjs.org/docs/app/getting-started/installation)
- [TanStack Query — Mutations](https://tanstack.com/query/latest/docs/framework/react/guides/mutations)
- [Zod — Schema](https://zod.dev/api)

## Các màn hình tuyển dụng đã kết nối

| Đường dẫn | Chức năng |
| --- | --- |
| `/tim-viec-lam` | Ngành nghề, lương, kinh nghiệm, cấp bậc, loại công việc và nơi làm việc; bộ lọc giữ trong URL |
| `/viec-lam/[id]` | Chi tiết, ứng tuyển, lưu việc và báo cáo tin; metadata/canonical/JobPosting |
| `/doanh-nghiep/[id]` | Hồ sơ công ty và việc đang tuyển |
| `/tao-cv` | Ba mẫu, bản xem trước, lưu/sửa CV trong tài khoản, in/lưu PDF bằng trình duyệt |
| `/tai-khoan` | Hồ sơ, CV PDF, đơn ứng tuyển, lịch phỏng vấn, việc đã lưu, thông báo, quyền riêng tư |
| `/nha-tuyen-dung` | Tổng quan số liệu thật; menu dọc cho công ty, tin, ứng tuyển, lịch hẹn, hồ sơ công khai và trợ lý DeepSeek |
| `/quan-tri` | Các màn hình riêng: người dùng, kiểm duyệt, danh mục, thống kê/CSV, cấu hình AI và nhật ký; backend kiểm tra quyền |
| `/goi-y-viec-lam` | Gợi ý công việc và trò chuyện DeepSeek từ hồ sơ/CV được chọn, cần đồng ý gửi dữ liệu |
| `/quen-mat-khau`, `/dat-lai-mat-khau` | Email đặt lại mật khẩu thật; gửi lại xác thực qua `?mode=resend` |
| `/huong-dan` | Tìm việc an toàn và cách chia sẻ hồ sơ |

Các danh sách quản lý có nút Trước/Tiếp (100 mục/trang, tìm hồ sơ 50; người dùng/nhật ký/ứng viên so khớp 20). Tin công khai vẫn dùng phân trang của API tìm việc. Sơ đồ trang hiện liệt kê các trang công khai chính; tin chi tiết được tìm qua liên kết danh sách. Đặt `SITE_URL` thành tên miền thực trước khi phát hành để canonical, robots và sitemap đúng.

Proxy trong `next.config.mjs` chuyển tiếp cả `/api/auth`, `/api/home`, `/api/jobs`, `/api/companies` và `/api/recruitment`; khởi động lại dev server hoặc build lại khi đổi `BACKEND_URL`.

CV mặc định vẫn riêng tư cho đến khi ứng viên bật quyền tìm hồ sơ. Công ty chỉ xem bản CV của đơn gửi cho mình, hoặc CV mặc định được cho phép tìm kiếm khi công ty đã xác minh. Bản nháp chưa lưu ở sessionStorage tách theo tài khoản; đăng xuất xóa cache dữ liệu riêng. PDF đã tải lên giữ nguyên khi sửa các ô CV trên website.

Đã tích hợp API DeepSeek phía backend cho gợi ý/so khớp/trò chuyện, mặc định tắt cho đến khi có khóa và ngân sách dương. Frontend không nhận khóa; không có phản hồi AI giả khi chưa cấu hình. Không có OAuth, thanh toán hoặc email nhắc lịch tự động. Thông báo thay đổi đơn/lịch gửi trong website; email dùng cho xác thực và khôi phục tài khoản. Mockups vẫn là demo tách biệt. Xem [đối chiếu mockups, quyền dữ liệu và cấu hình DeepSeek](../docs/MOCKUPS_IMPLEMENTATION.md).

Thông báo của ứng viên nằm trong biểu tượng chuông cạnh avatar trên mọi trang dùng thanh điều hướng chung. Bảng mở ngay tại chỗ với hai mục Chưa đọc / Đã đọc; mục Chưa đọc hiển thị tổng số chưa đọc. Đánh dấu đã đọc chuyển thông báo sang mục Đã đọc và giảm tổng chưa đọc. Mỗi mục mở đơn/lịch liên quan và tải thêm thông báo cũ riêng. Chuông tự kiểm tra cập nhật mỗi 30 giây khi đang xem website và tải lại khi mở; không phải thông báo đẩy của hệ điều hành. Các liên kết cũ `/tai-khoan?tab=notifications` vẫn đọc được lịch sử.

Các liên kết tài khoản trên trang chủ đưa ứng viên tới `/tai-khoan`, nhà tuyển dụng tới `/nha-tuyen-dung`. Người đã có phiên truy cập `/dang-nhap` được chuyển thẳng bằng `router.replace`, không có màn hình xác nhận đăng nhập trung gian. Lần đăng nhập thành công vẫn về trang chủ; đăng xuất dùng menu avatar.

Trong Tài khoản của tôi, menu dọc nằm sát mép trái và ngay dưới thanh đầu trang; nội dung bên phải. Trên điện thoại, menu dọc ở đầu phần tài khoản. Thông tin cá nhân có chọn ảnh đại diện JPG/PNG, xem trước, lưu/đổi/xóa ảnh; ảnh lưu theo tài khoản và cập nhật ở avatar trên header. Việc đổi ảnh không làm mất các ô thông tin cá nhân đang sửa nhưng chưa lưu.

## Tỷ lệ và bố cục giao diện

Giao diện dùng cùng thang chữ cho tiêu đề trang, tiêu đề khối, thẻ thông tin, nhãn và nội dung phụ. Biểu mẫu tài khoản/doanh nghiệp chia hai cột khi đủ rộng, một cột trên điện thoại; phần nội dung dài giới hạn chiều rộng đọc. Menu tài khoản vẫn sát mép trái và dưới header. Trạng thái tải, lỗi và chưa có dữ liệu dùng chung thành phần; trang không tìm thấy nội dung có hướng dẫn bằng tiếng Việt. Ảnh đại diện dùng nút chọn ảnh rõ ràng, cùng thao tác lưu/đổi/xóa hiện có. CSS màn hình của trình tạo CV được tinh chỉnh riêng, bố cục tài liệu A4 và bản in giữ theo mẫu đã chọn.

# JobConnect — Backend

Java 21, Spring Boot 4.1.3, Spring Security, Spring Data JPA, Flyway, MySQL 8.4, Redis 7.4/Spring Session và Mailpit. RustFS tương thích S3 có trong profile Docker `files`; luồng đăng ký hiện chưa nhận tệp.

## Backend làm gì và code nằm ở đâu

Backend cung cấp API cho frontend JobConnect: xác thực tài khoản, tìm việc, hồ sơ ứng viên, tuyển dụng, ứng tuyển, phỏng vấn và quản trị. Controller nhận HTTP; service xử lý nghiệp vụ; repository/entity làm việc với MySQL; DTO định nghĩa dữ liệu vào/ra.

| Thư mục | Công dụng |
| --- | --- |
| `auth/` | Đăng ký, xác thực email, đăng nhập/đăng xuất, phiên người dùng, CSRF và đặt lại mật khẩu. |
| `jobs/` | Danh mục việc làm công khai, tìm kiếm, lưu tin; hồ sơ công ty và quản lý tin của nhà tuyển dụng. |
| `candidate/` | Hồ sơ ứng viên và quản lý CV: thêm liên kết, tải file, tải xuống, chọn mặc định, xóa. |
| `applications/` | Ứng viên nộp/rút đơn; nhà tuyển dụng xem đơn và cập nhật trạng thái. |
| `interviews/` | Tạo, xem, xác nhận/từ chối và hủy lịch phỏng vấn. |
| `ai/` | Gợi ý việc và sàng lọc CV hiện so khớp kỹ năng theo luật; JobBot chỉnh CV dùng OpenAI khi có cấu hình API key. |
| `admin/` | Thống kê, quản lý/kích hoạt tài khoản, kiểm duyệt tin, lưu cấu hình và xem nhật ký. Hiện chưa có API khóa tài khoản. |
| `common/` | Định dạng lỗi API và xử lý ngoại lệ dùng chung. |
| `src/main/resources/db/migration/` | Các migration Flyway tạo/cập nhật schema MySQL. |
| `tests/java/` | Kiểm thử tích hợp backend bằng MySQL, Redis và Mailpit trong Testcontainers. |

### Các nhóm API đã có

| Nhóm | Endpoint chính | Dùng để |
| --- | --- | --- |
| Xác thực | `/api/auth/csrf`, `/api/auth/register`, `/api/auth/verify-email`, `/api/auth/resend-verification`, `/api/auth/login`, `/api/auth/me`, `/api/auth/logout`, `/api/auth/forgot-password`, `/api/auth/reset-password` | Tạo tài khoản, xác minh email, đăng nhập và quản lý phiên/mật khẩu. Các endpoint POST cần CSRF. |
| Việc làm công khai | `/api/home`, `/api/jobs`, `/api/jobs/filters`, `/api/jobs/{id}` | Lấy dữ liệu trang chủ, tìm/lọc/sắp xếp/phân trang và xem chi tiết tin đang tuyển. |
| Lưu việc | `/api/jobs/saved`, `/api/jobs/{id}/saved` | Ứng viên xem danh sách đã lưu, lưu hoặc bỏ lưu. |
| Nhà tuyển dụng | `/api/employer/company`, `/api/employer/jobs` | Xem/cập nhật hồ sơ công ty và tạo, sửa, xóa, xem tin của chính nhà tuyển dụng. |
| Ứng viên | `/api/candidate/profile`, `/api/candidate/cvs` | Đọc/cập nhật hồ sơ và quản lý CV của chính ứng viên. Có API tải CV lên và xuống. |
| Ứng tuyển | `/api/applications`, `/api/applications/jobs/{jobId}`, `/api/applications/employer`, `/api/applications/{id}/status` | Nộp/xem/rút đơn; phía nhà tuyển dụng xem và đổi trạng thái đơn. |
| Phỏng vấn | `/api/interviews` và `/api/interviews/{id}` | Xem lịch, mời phỏng vấn, phản hồi lời mời và hủy lịch theo vai trò. |
| Gợi ý/sàng lọc | `/api/ai/recommendations`, `/api/ai/applications/{id}/screening` | Gợi ý việc và xem mức khớp kỹ năng cho đơn ứng tuyển thuộc nhà tuyển dụng. |
| Trợ lý CV | `POST /api/ai/cv-assistant` | Ứng viên gửi nội dung CV và yêu cầu công việc để nhận bản viết lại đề xuất; không tự lưu CV. Cần cấu hình `OPENAI_API_KEY`. |
| Quản trị | `/api/admin/users`, `/api/admin/moderation/jobs`, `/api/admin/reports`, `/api/admin/config`, `/api/admin/logs` | Xem người dùng/tin/báo cáo, kích hoạt tài khoản, duyệt/ẩn tin, lưu cấu hình và xem nhật ký. Chỉ admin được truy cập. |

Các API có dữ liệu riêng tư kiểm tra vai trò và chủ sở hữu ở backend; frontend không thể tự cấp quyền bằng cách đổi dữ liệu gửi lên. Những thao tác tạo/sửa/xóa dùng phiên cookie và CSRF.

### JobBot hỗ trợ chỉnh CV

Widget JobBot xuất hiện cố định ở góc dưới bên phải trang chủ. Ứng viên đăng nhập có thể chọn tin đang hiển thị hoặc dán yêu cầu công việc, sau đó dán CV để nhận bản đề xuất chỉnh câu chữ. Kết quả chỉ là bản nháp trong trình duyệt; ứng viên có thể sửa/sao chép và cần tự kiểm tra tính chính xác trước khi sử dụng. Backend chỉ cho tài khoản ứng viên gọi API, giới hạn mỗi phần đầu vào 12.000 ký tự và không lưu nội dung CV gửi lên.

Tính năng dùng OpenAI Responses API. Để bật khi chạy Docker:

1. Tạo API key trong [OpenAI Platform](https://platform.openai.com/overview).
2. Thêm key và model tùy chọn vào `Backend/.env`:

   ```dotenv
   OPENAI_API_KEY=your_api_key
   OPENAI_MODEL=gpt-6-luna
   ```

3. Chạy `docker compose up -d --build backend` trong thư mục `Backend`.
4. Đăng nhập bằng tài khoản ứng viên và mở JobBot ở góc dưới bên phải trang chủ.

Không đặt API key trong frontend hoặc commit key lên GitHub. Nội dung CV và tin tuyển dụng chỉ được gửi tới OpenAI khi ứng viên bấm **Tạo đề xuất chỉnh CV**; thao tác này có thể phát sinh phí API. Không có key, widget vẫn hiện nhưng API trả `AI_NOT_CONFIGURED`.

## Chạy bằng Docker Compose

Từ thư mục dự án:

```sh
cd Backend
python3 scripts/init_env.py
docker compose up -d --build
```

Script tạo `.env` chỉ trên máy cá nhân, quyền đọc/ghi `0600`, sinh mật khẩu ngẫu nhiên và không ghi đè cấu hình đã có. Không commit `.env` hoặc đưa các giá trị này vào frontend. `.env.example` mô tả tên biến cần thiết.

| Dịch vụ | Địa chỉ trên máy cá nhân |
| --- | --- |
| API | http://127.0.0.1:8081 |
| MySQL | 127.0.0.1:3308, database/user `jobconnect` |
| Redis | 127.0.0.1:6380 |
| Mailpit xem email | http://127.0.0.1:8026 |
| Mailpit SMTP | 127.0.0.1:1026 |
| RustFS S3, khi bật profile | http://127.0.0.1:9002 |
| RustFS Console, khi bật profile | http://127.0.0.1:9003 |

Các cổng được tách khỏi dự án khác đang dùng 8080, 3307, 6379, 8025 và 9000. Có thể đổi cổng qua `.env`. Các dịch vụ chỉ được xuất ra địa chỉ loopback. Các volume có tên riêng trong project Compose `jobconnect`.

```sh
# Tùy chọn: chạy RustFS để chuẩn bị cho chức năng tệp sau này
docker compose --profile files up -d rustfs

# Xem trạng thái và log riêng backend
docker compose ps
docker compose logs backend

# Dừng container; dữ liệu trong volume vẫn được giữ
docker compose stop
```

Database mới dùng migration `V1__create_registration_tables.sql`, tạo `app_users` và `email_verification_tokens` với khóa chính, khóa ngoại và unique email/token hash. Hibernate chỉ `validate`; Flyway `clean` bị tắt. Không dùng `ddl-auto=create/update` để tự thay schema.

Migration `V2__create_job_catalog.sql` bổ sung `companies`, `job_postings`, `job_skills` và `saved_jobs`. Migration không sửa/xóa bảng tài khoản và không chèn dữ liệu tuyển dụng mẫu. Database local giữ trống các bảng mới, chờ dữ liệu thật.

## API trang chủ và việc làm

Trang chủ frontend ở `/`, lấy dữ liệu thật từ MySQL qua các API dưới đây. Các GET công khai không yêu cầu đăng nhập.

| API | Chức năng |
| --- | --- |
| `GET /api/home` | Số việc làm đang tuyển, số doanh nghiệp đang tuyển, tối đa 6 doanh nghiệp/việc làm, nhóm kỹ năng và địa điểm |
| `GET /api/jobs?q=&location=&company=&experience=&sort=newest&page=0&size=6` | Tìm kiếm, lọc kinh nghiệm và phân trang/sắp xếp việc làm |
| `GET /api/jobs/filters` | Địa điểm và tối đa 6 kỹ năng phổ biến từ các tin còn tuyển |
| `GET /api/jobs/{id}` | Chi tiết công việc còn tuyển |
| `GET /api/jobs/saved` | Các ID việc làm đã lưu của ứng viên đang đăng nhập |
| `PUT /api/jobs/{id}/saved` | Lưu việc làm cho ứng viên hiện tại; gọi lại không tạo bản ghi trùng |
| `DELETE /api/jobs/{id}/saved` | Bỏ lưu việc làm của chính ứng viên hiện tại |

### Dữ liệu trang chủ

`GET /api/home` trả:

```json
{
  "stats": { "jobCount": 0, "companyCount": 0 },
  "companies": [],
  "featuredJobs": [],
  "categories": [
    { "name": "Lập trình Java", "keyword": "Java", "icon": "code", "jobCount": 0 },
    { "name": "Phát triển Frontend", "keyword": "React", "icon": "grid", "jobCount": 0 },
    { "name": "DevOps & Hạ tầng", "keyword": "DevOps", "icon": "sliders", "jobCount": 0 },
    { "name": "Phát triển Backend", "keyword": "Spring Boot", "icon": "file", "jobCount": 0 }
  ],
  "locations": []
}
```

Các nhóm kỹ năng là lối tắt tìm kiếm từ mockup, dùng cùng điều kiện tìm kiếm và đếm với danh sách kết quả. Chỉ tin `published=true` và chưa hết hạn (`expires_at` trống hoặc ở tương lai) được hiển thị/đếm. Doanh nghiệp chỉ xuất hiện khi có tin còn tuyển. Trang chủ ưu tiên `featured=true`, sau đó tin mới nhất và ID giảm dần để thứ tự ổn định. Lỗi database không được chuyển thành danh sách rỗng giả.

### Tìm kiếm và chi tiết

- `q`: tối đa 200 ký tự sau trim, tìm trong chức danh, tên doanh nghiệp và kỹ năng. Các ký tự `%`, `_` được tìm như văn bản, không dùng làm wildcard.
- `location`: tối đa 100 ký tự, lọc địa điểm; `company`: ID doanh nghiệp dương. Có thể kết hợp các điều kiện.
- `experience`: trống để lấy tất cả, `junior` cho yêu cầu dưới 2 năm, `mid` từ 2 đến 3 năm, `senior` từ 4 năm. Có thể kết hợp với từ khóa, địa điểm và doanh nghiệp.
- `sort`: `newest` (mặc định) lấy tin mới nhất; `salary` sắp xếp lương giảm dần theo mức tối thiểu, dùng mức tối đa nếu chỉ có mức tối đa. Tin thỏa thuận không có hai mức lương nằm cuối. Khi bằng nhau, dùng thời gian tạo rồi ID giảm dần để phân trang ổn định. Đây là thứ tự theo dữ liệu tin, không phải điểm gợi ý AI.
- `page`: từ 0 đến 10000; `size`: từ 1 đến 20. Sai tham số trả `400 INVALID_PARAMETERS`.
- Danh sách trả `items`, `totalElements`, `totalPages`, `page`, `size`; danh sách trống là kết quả hợp lệ khi chưa có dữ liệu.
- Mỗi việc làm gồm `id`, `title`, `company` (`id`, `name`, `logoText`), `location`, `employmentType`, `salaryMin`, `salaryMax`, `experienceYears`, `skills`, `createdAt`, `expiresAt`.
- Lương lưu bằng VND/tháng; hai đầu lương có thể trống để biểu thị thỏa thuận. `job_skills.skill_order` bắt đầu từ 0 để giữ thứ tự kỹ năng.
- Chi tiết trả `job` cùng `description`, `requirements`, `benefits` dạng văn bản. Không có tin, tin nháp hoặc hết hạn đều trả `404 JOB_NOT_FOUND`.

`GET /api/jobs/filters` trả `{"locations":[],"skills":[]}` khi chưa có dữ liệu. Địa điểm và kỹ năng chỉ lấy từ tin đang xuất bản/chưa hết hạn. Kỹ năng phổ biến đếm theo số tin khác nhau, tối đa 6 kỹ năng, bằng số lượng thì xếp theo tên. API không đưa vào danh sách những địa điểm/kỹ năng giả từ mockup.

Frontend dùng trang `/tim-viec-lam` cho kết quả tìm kiếm, gồm bộ lọc kinh nghiệm/địa điểm/kỹ năng, sắp xếp và phân trang. Các yêu cầu cũ không có `experience` hoặc `sort` giữ hành vi tìm kiếm và cấu trúc phản hồi như trước. Không cần migration mới cho các bộ lọc này.

### Lưu việc làm

Các API lưu việc làm chỉ dành cho tài khoản ứng viên đã kích hoạt, dùng cookie phiên hiện có. PUT/DELETE phải gửi CSRF mới lấy từ `GET /api/auth/csrf`; frontend tự thực hiện bước này. Không nhận `userId` từ client: backend xác định người dùng từ phiên. Nhà tuyển dụng bị từ chối với HTTP `403`; chưa đăng nhập/hết phiên trả `401`. Không thể lưu tin nháp, tin hết hạn hoặc tin không tồn tại.

API hồ sơ công ty và quản lý tin tuyển dụng đã có tại `/api/employer/company` và `/api/employer/jobs`; chỉ chủ sở hữu đăng nhập mới được thao tác trên dữ liệu của mình. Tin nháp hoặc tin hết hạn không xuất hiện trong danh mục công khai. Không có seed việc làm mẫu tự động. Các fixture kiểm thử chỉ chạy trong Testcontainers và được rollback, không thêm vào MySQL local.

## Chạy frontend và thử toàn bộ luồng

```sh
cd Frontend
npm ci
npm run dev
```

Mở `http://127.0.0.1:3000/dang-ky`, nhập tên, email, mật khẩu và chọn vai trò. Với nhà tuyển dụng, nhập thêm tên pháp lý, mã số doanh nghiệp hoặc mã số thuế và địa chỉ đăng ký. Quản trị viên đối chiếu hồ sơ trong **Kiểm duyệt → Doanh nghiệp chờ xác minh**. Sau khi admin duyệt (hoặc ngay sau khi đăng ký đối với ứng viên), kiểm tra email theo các bước sau.

1. Mở Mailpit tại `http://127.0.0.1:8026`.
2. Mở email “Xác thực email JobConnect” đúng địa chỉ vừa đăng ký.
3. Mở liên kết và bấm **Xác thực email**.
4. Tài khoản chuyển từ `PENDING_VERIFICATION` sang `ACTIVE`.
5. Mở `/dang-nhap`, nhập email, mật khẩu và chọn đúng vai trò đã đăng ký.
6. Sau đăng nhập thành công, frontend tự chuyển về trang chủ. Tải lại trang để kiểm tra phiên vẫn được giữ; bấm tên tài khoản trên header rồi **Đăng xuất** để kết thúc phiên.

Email gửi liên kết về `FRONTEND_URL` (mặc định cổng 3000). Nếu frontend chạy cổng khác, sửa `FRONTEND_URL` trong `Backend/.env` và chạy lại `docker compose up -d backend`. Next.js dùng `BACKEND_URL` phía server (mặc định `http://127.0.0.1:8081`) để proxy `/api/auth/*`; khi đổi URL này cần khởi động lại dev server hoặc build lại frontend.

## Hợp đồng API

### `GET /api/auth/csrf`

Tạo hoặc dùng lại phiên ẩn danh trong Redis. Phản hồi JSON gồm `token` và `headerName` (`X-CSRF-TOKEN`) và cookie phiên `JOBCONNECT_SESSION` có `HttpOnly`, `SameSite=Lax`.

Client phải giữ cookie và gửi CSRF token trong header khi gọi các POST dưới đây. CSRF vẫn được bật; API không dùng JWT và đăng ký không tự đăng nhập.

### `POST /api/auth/register`

Content-Type: `application/json`.

```json
{
  "fullName": "Nguyễn Văn A",
  "email": "ban@example.com",
  "password": "<mat-khau-cua-ban>",
  "accountType": "candidate"
}
```

- `fullName`: bắt buộc, tối đa 150 ký tự, cắt khoảng trắng đầu/cuối.
- `email`: bắt buộc, đúng định dạng, tối đa 254 ký tự. Backend chuẩn hóa trim và lowercase trước khi kiểm tra trùng/lưu.
- `password`: từ 6 đến 1024 ký tự, không chỉ gồm khoảng trắng; giữ nguyên mật khẩu khi băm. Giữ mức tối thiểu 6 ký tự từ giao diện hiện tại.
- `accountType`: chỉ `candidate` hoặc `employer`; không cho tạo quản trị viên qua API công khai.
- Nhà tuyển dụng phải gửi thêm `companyName` (150 ký tự), `registrationNumber` (40) và `companyAddress` (300). Tài khoản mới bắt đầu ở `PENDING_COMPANY_REVIEW`. Admin duyệt để chuyển sang `PENDING_VERIFICATION` và gửi email, hoặc từ chối để chuyển sang `COMPANY_REJECTED`.
- Không nhận hoặc lưu `confirmPassword`; frontend dùng trường này để kiểm tra nhập lại.

Thành công `201 Created`:

```json
{
  "message": "Đăng ký thành công. Vui lòng kiểm tra email để kích hoạt tài khoản.",
  "verificationRequired": true
}
```

Tài khoản vẫn chờ xác thực. Mật khẩu được băm PBKDF2 qua Spring Security `PasswordEncoder`, có salt và định danh phiên bản. Chỉ trả thông báo, không trả mật khẩu/hash/token.

### `POST /api/auth/verify-email`

```json
{ "token": "<ma-tu-lien-ket-email>" }
```

Thành công trả `200` và `message`. Token có 256 bit ngẫu nhiên, lưu SHA-256 hash trong MySQL, thời hạn mặc định 24 giờ (`VERIFICATION_TTL`). Liên kết email dùng fragment `#token=...` để token không đi trong URL HTTP; trang frontend đọc rồi xóa fragment khỏi thanh địa chỉ. Chỉ POST sau khi người dùng bấm xác nhận, tránh kích hoạt tài khoản chỉ vì một trình quét email mở liên kết.

Token chỉ dùng một lần. Hết hạn, sai mã hoặc đã dùng đều bị từ chối. Khóa dòng database bảo vệ trước hai yêu cầu xác thực đồng thời.

### `POST /api/auth/login`

Lấy CSRF bằng `GET /api/auth/csrf` trước, giữ cookie và gửi header CSRF cùng JSON:

```json
{
  "email": "ban@example.com",
  "password": "<mat-khau-da-dang-ky>",
  "accountType": "candidate"
}
```

Thành công trả `200`:

```json
{
  "message": "Đăng nhập thành công.",
  "user": {
    "id": "<id-tai-khoan>",
    "fullName": "Nguyễn Văn A",
    "email": "ban@example.com",
    "accountType": "candidate"
  }
}
```

- Email được trim và so sánh không phân biệt chữ hoa/thường; mật khẩu được giữ nguyên và kiểm tra qua `PasswordEncoder` hiện có.
- Chỉ tài khoản đã xác thực email được đăng nhập. Đúng mật khẩu nhưng chưa xác thực trả `403 EMAIL_NOT_VERIFIED`. Sai mật khẩu, email không tồn tại hoặc chọn sai vai trò đều trả `401 INVALID_CREDENTIALS` với cùng thông báo chung.
- Vai trò phải khớp quyền đọc từ database. Giao diện đăng nhập chỉ có `candidate`/`employer`, tương ứng với các vai trò hiện có trong database; không có lựa chọn đăng nhập quản trị viên hoặc tài khoản admin demo.
- Vai trò phải khớp quyền đọc từ database. `admin` không thể đăng ký công khai; khi `ADMIN_DEMO_ENABLED=true`, backend tự tạo tài khoản quản trị demo từ các biến `ADMIN_DEMO_EMAIL`, `ADMIN_DEMO_PASSWORD` và `ADMIN_DEMO_NAME`.
- Đăng nhập đổi mã phiên để chống session fixation, xóa CSRF cũ và lưu SecurityContext trong phiên Redis. Cookie `JOBCONNECT_SESSION` có `HttpOnly` và `SameSite=Lax`; thời gian chờ phiên là 30 phút không hoạt động.
- Không trả JWT, mật khẩu hoặc password hash; thông tin xác thực được xóa khỏi đối tượng Authentication trước khi lưu phiên.

### `GET /api/auth/me`

Gửi cookie phiên để nhận thông tin tài khoản hiện tại (`id`, `fullName`, `email`, `accountType`) với HTTP `200`. Chưa đăng nhập, phiên hết hạn hoặc đã đăng xuất trả `401 AUTHENTICATION_REQUIRED`. Không cần CSRF cho GET; phản hồi không được cache.

### `POST /api/auth/logout`

Lấy **CSRF mới** bằng `GET /api/auth/csrf` sau đăng nhập, rồi gửi POST cùng cookie và header CSRF. Thành công trả `200` với `{"message":"Đã đăng xuất."}`, hủy phiên Redis và xóa cookie. Thiếu/sai CSRF trả `403`; GET không thực hiện đăng xuất. Frontend tự lấy CSRF trước mỗi POST nên không cần lưu token ở trình duyệt.

### Quên và đặt lại mật khẩu

- `POST /api/auth/forgot-password` nhận `{ "email": "..." }`. Backend trả cùng một thông báo dù email có tồn tại hay không để tránh tiết lộ tài khoản. Với tài khoản đang hoạt động, backend gửi liên kết đặt lại có hạn 30 phút.
- `POST /api/auth/reset-password` nhận `{ "token": "...", "password": "..." }`. Token chỉ dùng một lần; backend lưu hash token và cập nhật password hash khi token hợp lệ.
- Email đặt lại hiện đưa token vào query string của trang `/dat-lai-mat-khau`. Trên môi trường thật cần bảo vệ token trong URL và cấu hình email/HTTPS phù hợp.

### Phản hồi lỗi

```json
{
  "code": "EMAIL_ALREADY_REGISTERED",
  "message": "Email này đã được đăng ký.",
  "fieldErrors": { "email": "Email này đã được đăng ký. Vui lòng dùng email khác." }
}
```

| HTTP | Trường hợp |
| --- | --- |
| 400 | Dữ liệu/JSON không hợp lệ; token sai, hết hạn hoặc đã dùng |
| 401 | Sai email/mật khẩu/vai trò hoặc truy cập endpoint cần đăng nhập khi chưa có phiên hợp lệ |
| 403 | Thiếu/sai CSRF, không đủ quyền hoặc tài khoản chưa xác thực email khi đăng nhập |
| 409 | Email đã tồn tại, kể cả khi hai yêu cầu đăng ký đồng thời |
| 503 | Không gửi được email (rollback đăng ký) hoặc dịch vụ kiểm tra tài khoản không sẵn sàng |
| 500 | Lỗi hệ thống, phản hồi chung không chứa thông tin nội bộ |

Không ghi request body, mật khẩu hay token xác thực vào log ứng dụng.

## Kiểm thử

Cần Java 21, Maven và Docker đang chạy:

```sh
cd Backend
mvn test
mvn package
```

Nếu máy có nhiều JDK, đặt `JAVA_HOME` trỏ đến Java 21. Trên máy hiện tại:

```sh
JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-21.jdk/Contents/Home mvn test
```

Kiểm thử nằm trong `Backend/tests/java`, được cấu hình qua Maven. Testcontainers tạo MySQL 8.4, Redis 7.4 và Mailpit tạm thời; dùng database/container riêng, không xóa dữ liệu Docker Compose. Các ca kiểm tra gồm đăng ký/xác thực, đăng nhập ứng viên/nhà tuyển dụng, tài khoản chưa kích hoạt, sai thông tin/vai trò, chống nâng quyền admin, CSRF, đổi mã phiên, giữ phiên qua yêu cầu mới, xóa credentials khỏi phiên và vô hiệu hóa phiên sau đăng xuất.

Frontend có kiểm thử service gọi API trong `Frontend/tests/auth-api.test.mjs`.

## Phạm vi và giới hạn hiện tại

- Đã có tạo tài khoản, xác thực email, đăng nhập, xem tài khoản hiện tại và đăng xuất. Đã có đổi mật khẩu, khôi phục qua email và gửi lại xác thực; Google OAuth chưa được triển khai. Không tự tạo phiên đăng nhập sau đăng ký hoặc xác thực.
- Đã có tạo tài khoản, xác thực email, gửi lại liên kết, đăng nhập, quên/đặt lại mật khẩu, hồ sơ ứng viên/CV, ứng tuyển, lịch phỏng vấn, hồ sơ công ty, tin tuyển dụng và API quản trị. Google OAuth chưa được triển khai. CV tải lên được lưu cục bộ trong `CV_STORAGE_DIR`; RustFS hiện chỉ là dịch vụ tùy chọn, chưa được tích hợp vào luồng CV.
- Gợi ý việc làm và sàng lọc CV hiện so khớp kỹ năng bằng luật đơn giản; chưa kết nối mô hình AI. Admin có thể kích hoạt tài khoản và duyệt/ẩn tin, nhưng chưa có API khóa tài khoản. Cấu hình mặc định bật admin demo với thông tin đăng nhập trong `application.yml`; Compose hiện chưa truyền các biến `ADMIN_DEMO_*` vào container. Không triển khai cấu hình này ra môi trường dùng chung/production trước khi thay bằng secrets riêng hoặc tắt admin demo.
- `UserDetailsService` đánh dấu tài khoản chờ xác thực là disabled; đăng nhập chỉ báo chưa xác thực sau khi mật khẩu đã được kiểm tra đúng.
- Mailpit chỉ dùng kiểm tra email trên máy cá nhân, không chuyển thư ra Internet.
- SMTP được gửi trong transaction để rollback khi gửi lỗi. Chưa có outbox/retry cho trường hợp SMTP nhận thư nhưng commit database thất bại; cần xử lý trước triển khai production.
- Môi trường hiện tại dùng HTTP loopback. Khi triển khai thật phải cấu hình SMTP, HTTPS, `SESSION_COOKIE_SECURE=true`, miền frontend và giới hạn lạm dụng phù hợp. Đăng ký/đăng nhập/khôi phục đã có rate limiting bằng Redis; cần điều chỉnh cách nhận diện IP proxy trước khi mở công khai.

## Tài liệu chính thức

- [Spring Boot — Spring Session](https://docs.spring.io/spring-boot/4.1/reference/web/spring-session.html)
- [Spring Security — CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
- [Spring Security — Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)
- [Spring Security — Session Management](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html)
- [Spring Security — Logout](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html)

## Luồng tuyển dụng và khôi phục tài khoản

Migration `V3__recruitment_workflows.sql` bổ sung 16 ngành nghề tham chiếu, quyền sở hữu công ty, phân loại tin, hồ sơ ứng viên, CV, đơn, phỏng vấn, thông báo, báo cáo và nhật ký. Trạng thái tài khoản thêm `SUSPENDED`, `credential_version` thu hồi phiên sau đổi mật khẩu. Không chèn tin, tài khoản, CV hoặc hồ sơ mẫu, không xóa dữ liệu cũ. Tin cũ giữ trạng thái xuất bản và mặc định ngành `other`; cần phân loại lại bằng nghiệp vụ khi có chủ sở hữu. Flyway tự chạy khi backend khởi động.

Các API `/api/recruitment/*` dùng phiên Redis và CSRF hiện có. Mọi thao tác ghi kiểm tra vai trò và chủ sở hữu phía server.

| API tương đối | Chức năng |
| --- | --- |
| `GET me`, `PUT profile` | Danh tính, thông tin hồ sơ, quyền tìm kiếm mặc định tắt, tiêu chí thông báo |
| `GET/POST resumes`, `GET/PUT/DELETE resumes/{id}` | CV có cấu trúc, tối đa 50 CV/tài khoản, duy nhất một CV mặc định |
| `POST resumes/upload`, `GET resumes/{id}/file` | PDF tối đa 2 MB; chỉ tải dưới dạng attachment, không có URL công khai |
| `GET/PUT company` | Hồ sơ doanh nghiệp, sửa hồ sơ cần xác minh lại và tạm ẩn các tin đang tuyển |
| `GET/POST jobs`, `PUT jobs/{id}`, `POST jobs/{id}/submit hoặc close` | Tin nháp, gửi duyệt sau xác minh công ty, đóng tin |
| `GET/POST applications`, `PATCH applications/{id}` | Mỗi ứng viên một đơn/tin; rút đơn hoặc chuyển trạng thái theo luồng |
| `GET applications/{id}/resume hoặc file` | Bản sao CV tại thời điểm gửi, không bị sửa/xóa theo CV gốc |
| `POST applications/{id}/interviews`, `GET interviews`, `PATCH interviews/{id}` | Mời, chấp nhận, từ chối hoặc hủy phỏng vấn |
| `GET notifications`, `PATCH notifications/{id}`, `GET notifications/unread-count` | Danh sách phân trang, đánh dấu đã đọc và tổng chưa đọc của chính tài khoản; tổng không giới hạn trong trang đầu |
| `GET candidates?q=...`, `POST reports` | Tìm CV được cho phép bởi công ty đã xác minh; báo cáo tin |
| `GET admin`, `POST admin/companies/{id} hoặc admin/jobs/{id}` | Hàng đợi và quyết định kiểm duyệt |
| `POST admin/reports/{id}/resolve`, `PATCH admin/users/{id}` | Xử lý báo cáo, khóa/mở tài khoản đã xác thực |

API notifications nhận thêm `read=false` cho chưa đọc hoặc `read=true` cho đã đọc; bộ lọc được áp dụng trước phân trang. Không truyền `read` sẽ lấy cả hai trạng thái như trước.

Các GET danh sách jobs/applications/interviews/notifications/admin nhận `page` từ 0, 100 mục/trang; candidates 50 mục/trang. `GET /api/companies/{id}` công khai thông tin công ty và các tin đang tuyển. `GET /api/jobs` giữ hợp đồng cũ và thêm `category`, `level`, `workMode`, `employmentType`, `salaryMin`, `salaryMax`; lương đơn vị VND/tháng, lọc khoảng giao nhau, tin thỏa thuận không khớp bộ lọc lương.

Backend đọc danh sách email quản trị từ `MODERATOR_EMAILS`. Xem [hướng dẫn cấp quyền, kiểm tra qua menu avatar và thu hồi quyền admin](../docs/QUYEN_ADMIN.md).

`POST /api/auth/forgot-password` và `/resend-verification` nhận `{email}` và trả thông báo chung để không tiết lộ tài khoản tồn tại. Email trong Mailpit; khi triển khai phải cấu hình SMTP thật. `POST /api/auth/reset-password` nhận `{token,password}`; token lưu hash, hiệu lực 30 phút, một lần sử dụng. Đổi mật khẩu vô hiệu các phiên cũ. Redis giới hạn tần suất đăng ký, đăng nhập và email khôi phục.

PDF khi tải lên được kiểm tra dung lượng và chữ ký đầu tệp, chưa quét mã độc. Khi người dùng đồng ý phân tích, PDFBox đọc văn bản cục bộ với giới hạn trang/ký tự trước khi DeepSeek nhận ngữ cảnh. Snapshot CV/PDF nằm trong MySQL và cần được tính vào dung lượng sao lưu. Backend có tích hợp DeepSeek, mặc định tắt; không có tự động loại ứng viên.

## Ảnh đại diện ứng viên

Migration V4 chỉ thêm `avatar` và `avatar_version` vào `candidate_profiles`, không thay dữ liệu hồ sơ cũ. `POST /api/recruitment/profile/avatar` nhận multipart `file`; `GET` đọc ảnh hiện tại, `DELETE` xóa ảnh của chính tài khoản. Các thao tác ghi dùng CSRF và chỉ ứng viên được thực hiện. API `/api/recruitment/me` trả `avatarUrl` rỗng khi chưa có ảnh hoặc đường dẫn cùng website kèm phiên bản khi có ảnh.

Ảnh nhận JPG/PNG tối đa 2 MB và 4096 × 4096 điểm ảnh. Backend kiểm tra định dạng/nội dung, cắt giữa, thu nhỏ tối đa 512 × 512 và mã hóa lại JPEG để bỏ dữ liệu thừa/metadata. Ảnh lưu trong MySQL và chỉ truy cập trong phiên của chủ tài khoản, trả `private, no-store` và `nosniff`; không có URL ảnh công khai.


## Hoàn thiện theo Mockups và DeepSeek

Xem [bảng đối chiếu màn hình, dữ liệu và cách bật DeepSeek](../docs/MOCKUPS_IMPLEMENTATION.md). V5/V6 là migration bổ sung cho danh mục và consent/cấu hình/usage AI. Không sửa các migration đã chạy trước đó.

Các API mới đều dưới `/api/recruitment` và kiểm tra tài khoản đang hoạt động:

| API | Phạm vi |
| --- | --- |
| `GET dashboard` | Thống kê, xu hướng, hồ sơ và lịch của công ty đang đăng nhập |
| `GET admin/users`, `PATCH admin/users/{id}/role` | Lọc/phân trang 20 tài khoản, đổi vai trò có kiểm tra dữ liệu đang sở hữu |
| `GET admin/catalog`, `POST admin/catalog`, `PATCH admin/catalog/{type}/{code}` | Ngành nghề/kỹ năng: thêm, ẩn/khôi phục; không xóa dữ liệu tham chiếu |
| `GET admin/statistics`, `GET admin/activity` | Thống kê tổng hợp và lịch sử có người thực hiện, tìm kiếm/phân trang |
| `PATCH applications/{id}/ai-consent` | Chỉ ứng viên sở hữu đơn có quyền cấp/thu hồi consent |
| `GET ai/status`, `GET ai/candidates?jobId=&page=` | Trạng thái AI; danh sách CV của vị trí thuộc công ty để chọn phân tích |
| `POST ai/recommendations`, `POST ai/screening`, `POST ai/chat` | DeepSeek nhận ngữ cảnh đã giới hạn và đồng ý; kiểm tra schema/ID/nguồn kết quả |
| `GET admin/ai`, `PUT admin/ai` | Tình trạng cấu hình, usage và tham số mặc định; không trả hoặc nhận khóa API |

`POST /api/auth/change-password` nhận mật khẩu hiện tại và mật khẩu mới, dùng CSRF, kiểm tra PBKDF2, giới hạn thử sai và tăng credential version để kết thúc các phiên cũ. Giá trị credential không xuất hiện trong `toString` của DTO.

Kiểm thử provider dùng HTTP server cục bộ, không gửi yêu cầu trả phí. Ngân sách tháng và lượt/ngày tính theo UTC, khóa giao dịch chống vượt hạn mức khi gọi đồng thời. Khi không biết usage do timeout/lỗi, khoản dự phòng được giữ lại. Giá ước tính cần được đối chiếu với bảng giá DeepSeek trước khi kích hoạt thực tế.


### Xóa tài khoản ứng viên

Trong **Tài khoản của tôi → Quyền riêng tư và bảo mật → Xóa tài khoản**, ứng viên nhập lại mật khẩu và chọn **Xóa vĩnh viễn**. API `DELETE /api/auth/candidate-account` nhận `{currentPassword}` qua phiên có CSRF và xác định chủ tài khoản từ phiên đăng nhập.

Hệ thống xóa tài khoản, hồ sơ, ảnh đại diện, CV, việc đã lưu, thông báo riêng và các mã khôi phục/xác thực. Các đơn đang xét được rút, các lịch phỏng vấn sắp tới bị hủy. Lịch sử đơn được tách khỏi tài khoản, ẩn danh và gỡ CV đính kèm. Người dùng có thể đăng ký lại bằng email cũ để tạo một tài khoản mới.

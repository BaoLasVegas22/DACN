# JobConnect — API đăng ký và xác thực email

Java 21, Spring Boot 4.1.3, Spring Security, Spring Data JPA, Flyway, MySQL 8.4, Redis 7.4/Spring Session và Mailpit. RustFS tương thích S3 có trong profile Docker `files`; luồng đăng ký hiện chưa nhận tệp.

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

## Chạy frontend và thử toàn bộ luồng

```sh
cd Frontend
npm ci
npm run dev
```

Mở `http://127.0.0.1:3000/dang-ky`, nhập tên, email, mật khẩu và chọn vai trò. Sau khi đăng ký thành công:

1. Mở Mailpit tại `http://127.0.0.1:8026`.
2. Mở email “Xác thực email JobConnect” đúng địa chỉ vừa đăng ký.
3. Mở liên kết và bấm **Xác thực email**.
4. Tài khoản chuyển từ `PENDING_VERIFICATION` sang `ACTIVE`.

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
| 401 | Truy cập endpoint cần đăng nhập |
| 403 | Thiếu/sai CSRF hoặc không đủ quyền |
| 409 | Email đã tồn tại, kể cả khi hai yêu cầu đăng ký đồng thời |
| 503 | Không gửi được email; transaction tài khoản/token được rollback |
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

Kiểm thử nằm trong `Backend/tests/java`, được cấu hình qua Maven. Testcontainers tạo MySQL 8.4, Redis 7.4 và Mailpit tạm thời; dùng database/container riêng, không xóa dữ liệu Docker Compose. Các ca kiểm tra gồm CSRF, cookie phiên, băm mật khẩu, role admin, email trùng/đăng ký đồng thời, gửi SMTP, rollback khi gửi mail lỗi, token hết hạn/dùng lại và xác thực đồng thời.

Frontend có kiểm thử service gọi API trong `Frontend/tests/auth-api.test.mjs`.

## Phạm vi và giới hạn hiện tại

- Đã có tạo tài khoản và xác thực email; API đăng nhập thật, Google OAuth, đổi/quên mật khẩu và gửi lại liên kết xác thực chưa được triển khai. Không tự tạo phiên đăng nhập sau đăng ký hoặc xác thực.
- `UserDetailsService` đánh dấu tài khoản chờ xác thực là disabled, sẵn sàng cho bước đăng nhập sau này.
- Mailpit chỉ dùng kiểm tra email trên máy cá nhân, không chuyển thư ra Internet.
- SMTP được gửi trong transaction để rollback khi gửi lỗi. Chưa có outbox/retry cho trường hợp SMTP nhận thư nhưng commit database thất bại; cần xử lý trước triển khai production.
- Môi trường hiện tại dùng HTTP loopback. Khi triển khai thật phải cấu hình SMTP, HTTPS, `SESSION_COOKIE_SECURE=true`, miền frontend và giới hạn lạm dụng phù hợp. Chưa có rate limiting cho API công khai.

## Tài liệu chính thức

- [Spring Boot — Spring Session](https://docs.spring.io/spring-boot/4.1/reference/web/spring-session.html)
- [Spring Security — CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
- [Spring Security — Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)

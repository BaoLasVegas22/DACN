# DACN
NGHIÊN CỨU VÀ PHÁT TRIỂN HỆ THỐNG TUYỂN DỤNG THÔNG MINH TÍCH HỢP AI HỖ TRỢ NGƯỜI DÙNG

JobConnect gồm bộ mockups tham chiếu và ứng dụng tuyển dụng FE/BE với tài khoản, CV, ứng tuyển/phỏng vấn, nhà tuyển dụng, quản trị và tích hợp DeepSeek chờ cấu hình.

Xem [các màn hình đã tích hợp, API và cấu hình DeepSeek](MOCKUPS_IMPLEMENTATION.md) cho trạng thái hiện tại; các bước cài đặt bên dưới vẫn áp dụng.

Để cấp quyền cho tài khoản ứng viên hoặc nhà tuyển dụng, xem [hướng dẫn cấp và thu hồi quyền admin](QUYEN_ADMIN.md).

## 1. Cấu trúc dự án

```text
DACN/
├── Mockups/        # Các trang HTML/CSS/JavaScript mô phỏng giao diện
├── Frontend/       # Next.js, React, JavaScript, TanStack Query, Zod
├── Backend/        # Java 21, Spring Boot 4, Spring Security, JPA, Flyway
└── docs/           # Hướng dẫn chạy, đặc tả và đối chiếu triển khai
```

Backend dùng MySQL 8.4 để lưu dữ liệu, Redis 7.4/Spring Session để quản lý phiên và Mailpit để kiểm tra email. RustFS tương thích S3 là dịch vụ tùy chọn, chưa được sử dụng trong luồng đăng ký.

## 2. Chuẩn bị môi trường

| Công cụ | Mục đích |
| --- | --- |
| Git | Tải mã nguồn |
| Node.js từ 22.18 trở lên và npm | Cài đặt, chạy frontend |
| Docker và Docker Compose v2 | Chạy backend, MySQL, Redis, Mailpit |
| Python 3 | Tạo cấu hình backend và mở máy chủ xem mockups |
| Java 21 và Maven | Chỉ cần cài trên máy khi chạy kiểm thử backend bằng Maven; Docker đã có JDK/Maven để build backend |

Khởi động Docker Desktop hoặc Docker Engine trước khi chạy các lệnh Docker. Kiểm tra công cụ:

```sh
git --version
node --version
npm --version
python3 --version
docker --version
docker compose version
```

Tải dự án:

```sh
git clone https://github.com/NQuan2702/DACN.git
cd DACN
```

Nếu đã có mã nguồn, mở terminal tại thư mục gốc chứa `Mockups`, `Backend` và `Frontend`. Các bước dưới đây đều ghi rõ thư mục chạy lệnh.

## 3. Sử dụng mockups

Mockups chạy độc lập, không cần cài npm hoặc khởi động backend. Có thể mở trực tiếp `Mockups/index.html` bằng trình duyệt. Để các trang dùng chung dữ liệu phiên ổn định hơn, chạy máy chủ tĩnh từ thư mục gốc:

```sh
python3 -m http.server 5500 --bind 127.0.0.1 --directory Mockups
```

Mở [bộ mockups](http://127.0.0.1:5500/index.html) hoặc [trang chủ tuyển dụng](http://127.0.0.1:5500/trang-chu.html).

- `index.html` liệt kê 19 màn hình cho ứng viên, nhà tuyển dụng và quản trị viên.
- Tại `dang-nhap.html`, chọn vai trò rồi bấm **Dùng tài khoản demo** để trải nghiệm. Các trang dành cho từng vai trò cũng tự mở với tài khoản demo tương ứng.
- Có thể thử tìm việc, lưu việc, ứng tuyển, xem hồ sơ, lọc CV và các màn hình quản trị bằng dữ liệu mẫu.
- Trạng thái demo được lưu trong `sessionStorage` khi trình duyệt cho phép. Để đặt lại, xóa Session Storage của trang trong DevTools rồi tải lại.
- Giữ nguyên thư mục `Mockups/assets/` vì các trang dùng chung CSS và JavaScript trong đó.

Mockups chỉ mô phỏng giao diện và thao tác, không tạo tài khoản thật, không gửi email và không gọi dịch vụ AI thật. Nhấn `Ctrl+C` trong terminal để dừng máy chủ mockups.

## 4. Cài đặt và chạy backend

Mở terminal tại thư mục gốc rồi chạy:

```sh
cd Backend
python3 scripts/init_env.py
docker compose up -d --build
```

Script tạo `Backend/.env` với mật khẩu ngẫu nhiên, chỉ dùng trên máy cá nhân và giữ nguyên file nếu đã tồn tại. Không cần chép mật khẩu mẫu hoặc cài MySQL, Redis, Mailpit riêng. Lần chạy đầu Docker sẽ tải image và build backend nên có thể mất vài phút.

### Bật JobBot chỉnh CV bằng AI

1. Tạo API key trong [OpenAI Platform](https://platform.openai.com/overview).
2. Mở `Backend/.env` vừa được tạo và thêm:

   ```dotenv
   OPENAI_API_KEY=your_api_key
   OPENAI_MODEL=gpt-6-luna
   ```

3. Trong thư mục `Backend`, chạy `docker compose up -d --build backend`.
4. Đăng nhập ứng dụng bằng tài khoản ứng viên; nút **JobBot · AI chỉnh CV** nằm ở góc dưới bên phải trang chủ.

API key chỉ được backend sử dụng. Không đưa key vào frontend hoặc commit lên GitHub. Khi ứng viên bấm tạo đề xuất, nội dung CV và yêu cầu công việc sẽ được gửi tới OpenAI; thao tác có thể phát sinh phí API. Nếu chưa cấu hình key, widget vẫn hiện nhưng chưa thể tạo đề xuất.

Không commit `.env` hoặc đưa thông tin đăng nhập backend vào frontend. Xem các biến cấu hình có sẵn trong [Backend/.env.example](Backend/.env.example).

Kiểm tra trạng thái và log, vẫn trong thư mục `Backend`:

```sh
docker compose ps
docker compose logs --tail=100 backend
curl -i http://127.0.0.1:8081/api/auth/csrf
```

Khi backend sẵn sàng, endpoint CSRF trả HTTP `200` với JSON chứa `token` và `headerName`. Flyway tự tạo các bảng đăng ký trên database mới; không cần nhập SQL thủ công.

| Dịch vụ | Địa chỉ mặc định trên máy cá nhân |
| --- | --- |
| Backend API | `http://127.0.0.1:8081` |
| MySQL | `127.0.0.1:3308`, database và user: `jobconnect` |
| Redis | `127.0.0.1:6380` |
| Mailpit — giao diện đọc email | `http://127.0.0.1:8026` |
| Mailpit — SMTP | `127.0.0.1:1026` |

Mật khẩu MySQL và Redis nằm trong `Backend/.env`. Các cổng ở bảng có thể đổi qua file này. Hướng dẫn API và cấu hình chi tiết nằm trong [Backend/README.md](Backend/README.md).

Nếu cần chạy thêm RustFS, thực hiện trong thư mục `Backend`:

```sh
docker compose --profile files up -d rustfs
```

RustFS mở S3 tại `http://127.0.0.1:9002` và console tại `http://127.0.0.1:9003`; thông tin đăng nhập dùng `S3_ACCESS_KEY` và `S3_SECRET_KEY` trong `.env`.

## 5. Cài đặt và chạy frontend

Giữ backend đang chạy. Mở terminal mới tại thư mục gốc:

```sh
cd Frontend
npm ci
```

Trong lần cài đặt đầu, tạo file cấu hình:

```sh
cp .env.example .env.local
```

Nếu `.env.local` đã tồn tại, giữ cấu hình đang dùng. Giá trị mặc định kết nối backend là:

```dotenv
BACKEND_URL=http://127.0.0.1:8081
```

Khởi động frontend trong thư mục `Frontend`:

```sh
npm run dev
```

| Trang | Đường dẫn |
| --- | --- |
| Trang chủ | [http://127.0.0.1:3000/](http://127.0.0.1:3000/) |
| Tìm việc làm | [http://127.0.0.1:3000/tim-viec-lam](http://127.0.0.1:3000/tim-viec-lam) |
| Đăng ký | [http://127.0.0.1:3000/dang-ky](http://127.0.0.1:3000/dang-ky) |
| Đăng nhập | [http://127.0.0.1:3000/dang-nhap](http://127.0.0.1:3000/dang-nhap) |
| Xác thực email | Mở từ liên kết trong email Mailpit để có mã xác thực |

Next.js chuyển tiếp các yêu cầu `/api/auth/*` đến `BACKEND_URL` ở phía server. Sau khi sửa `.env.local`, khởi động lại frontend. Dùng thống nhất địa chỉ `127.0.0.1` trong hướng dẫn để cookie phiên và liên kết xác thực cùng một host.

Để chạy bản production trên máy cá nhân, dừng dev server bằng `Ctrl+C`, rồi chạy trong `Frontend`:

```sh
npm run build
npm start
```

Chi tiết cấu trúc và hành vi giao diện nằm trong [Frontend/README.md](Frontend/README.md).

## 6. Sử dụng Mailpit và thử đăng ký

Mailpit đã được cài và khởi động cùng backend bằng Docker Compose. Đây là hộp thư kiểm thử trên máy cá nhân; thư gửi từ ứng dụng được giữ trong Mailpit, không gửi đến Gmail hay hộp thư thật.

1. Mở [trang đăng ký frontend](http://127.0.0.1:3000/dang-ky), không dùng trang đăng ký trong `Mockups` cho bước này.
2. Nhập họ tên, một email chưa được đăng ký, mật khẩu và mật khẩu xác nhận; chọn vai trò ứng viên hoặc nhà tuyển dụng.
3. Với nhà tuyển dụng, điền thêm tên pháp lý, mã số doanh nghiệp hoặc mã số thuế và địa chỉ đăng ký. Gửi biểu mẫu và chờ admin [duyệt công ty](QUYEN_ADMIN.md). Với ứng viên, hệ thống gửi email ngay khi đăng ký thành công.
4. Mở [Mailpit](http://127.0.0.1:8026), tìm thư **Xác thực email JobConnect** gửi đến email vừa nhập.
5. Bấm liên kết trong thư để mở trang xác thực trên frontend.
6. Bấm **Xác thực email**. Khi thành công, tài khoản chuyển sang trạng thái hoạt động.

Liên kết xác thực mặc định có hiệu lực 24 giờ và chỉ dùng một lần. Phải giữ frontend và backend đang chạy khi mở liên kết.

Backend trong Docker kết nối SMTP bằng `mailpit:1025` trong mạng Compose. Cổng `127.0.0.1:1026` dành cho ứng dụng chạy trực tiếp trên máy; cổng `8026` dành cho trình duyệt đọc thư, không phải SMTP.

Sau khi xác thực, mở [trang đăng nhập](http://127.0.0.1:3000/dang-nhap), nhập email/mật khẩu và chọn đúng vai trò đã đăng ký. Đăng nhập thành công sẽ tự chuyển về trang chủ; tải lại trang vẫn giữ phiên. Bấm tên tài khoản trên header, rồi **Đăng xuất** để kết thúc phiên ở backend. Sai thông tin/vai trò hoặc chưa xác thực email sẽ bị từ chối và giữ nguyên trang đăng nhập.

Trang chủ `/` đã kết nối API lấy doanh nghiệp, việc làm, nhóm kỹ năng và địa điểm từ MySQL. Có tìm kiếm, phân trang, xem chi tiết và lưu/bỏ lưu việc làm cho ứng viên đăng nhập. Dữ liệu tuyển dụng được để trống chờ dữ liệu thật; không tự chèn dữ liệu mẫu. Khi chưa có tin, trang hiển thị số 0 và trạng thái trống. Xem [API trang chủ](Backend/README.md#api-trang-chủ-và-việc-làm).

Các thao tác tìm kiếm từ trang chủ dẫn sang `/tim-viec-lam`. Trang tìm việc có bộ lọc kinh nghiệm, địa điểm, kỹ năng; sắp xếp mới nhất/lương cao; phân trang, xem chi tiết và lưu việc làm. Bộ lọc được lưu trong URL để tải lại hoặc chia sẻ; không cần thêm dữ liệu mẫu hay đổi schema để dùng trang này.

**Phạm vi hiện tại:** trang chủ, đăng ký, xác thực email, gửi lại email xác thực, đăng nhập, quên/đặt lại mật khẩu, hồ sơ ứng viên/CV, ứng tuyển, lịch phỏng vấn, hồ sơ công ty, tin tuyển dụng, gợi ý việc làm và quản trị đã kết nối API. JobBot trên trang chủ hỗ trợ viết lại CV theo yêu cầu công việc qua OpenAI Responses API khi đã cấu hình `OPENAI_API_KEY`; AI không tự lưu nội dung và ứng viên cần duyệt bản đề xuất. Đăng nhập Google chưa được triển khai; xác thực email chưa tự đăng nhập tài khoản.

## 7. Kiểm thử và dừng dịch vụ

Chạy kiểm thử frontend từ thư mục gốc:

```sh
cd Frontend
npm test
```

Chạy kiểm thử backend trong terminal khác, bắt đầu từ thư mục gốc; cần Java 21, Maven và Docker đang chạy:

```sh
cd Backend
mvn test
```

Kiểm thử nằm trong `Frontend/tests/` và `Backend/tests/java/`. Backend dùng Testcontainers để tạo môi trường kiểm thử riêng.

Dừng frontend hoặc máy chủ mockups bằng `Ctrl+C` trong terminal tương ứng. Dừng các container mà vẫn giữ dữ liệu, thực hiện trong `Backend`:

```sh
docker compose --profile files stop
```

Để chạy lại sau đó, dùng `docker compose up -d` trong `Backend` và `npm run dev` trong `Frontend`. Nếu cần RustFS, chạy lại lệnh bật profile ở mục 4. Tránh dùng `docker compose down -v` khi cần giữ dữ liệu vì tùy chọn `-v` xóa các volume của dự án.

## 8. Xử lý lỗi thường gặp

| Hiện tượng | Cách kiểm tra |
| --- | --- |
| Docker không kết nối được | Khởi động Docker Desktop/Engine rồi thử `docker compose ps` trong `Backend`. |
| Compose báo thiếu mật khẩu | Chạy `python3 scripts/init_env.py` trong `Backend`. Nếu `.env` đã tồn tại nhưng thiếu cấu hình, bổ sung theo `.env.example`; script không ghi đè file có sẵn. |
| Một cổng đã được sử dụng | Đổi cổng dịch vụ tương ứng trong `Backend/.env`, rồi chạy lại `docker compose up -d`. |
| Frontend không gọi được API | Kiểm tra backend sẵn sàng và `BACKEND_URL` trong `Frontend/.env.local` đúng cổng backend; khởi động lại frontend sau khi sửa. |
| Email dẫn đến sai địa chỉ frontend | Sửa `FRONTEND_URL` trong `Backend/.env`, rồi chạy `docker compose up -d backend`. Địa chỉ mặc định là `http://127.0.0.1:3000`; cần khớp cổng frontend thực tế. |
| Không thấy email trong Mailpit | Kiểm tra đã đăng ký thành công, mở đúng hộp thư Mailpit và xem `docker compose logs --tail=100 backend mailpit` trong `Backend`. |
| Email đã tồn tại hoặc liên kết đã dùng/hết hạn | Dùng email khác để thử luồng đăng ký mới; hiện chưa có chức năng gửi lại liên kết xác thực. |

Nếu đổi cổng frontend, có thể chạy `npm run dev -- --port 3001` rồi cập nhật `FRONTEND_URL` tương ứng. Nếu đổi cổng backend, cập nhật cả `BACKEND_URL` của frontend. Cấu hình Docker Compose này phục vụ phát triển trên máy cá nhân; xem các giới hạn trước khi triển khai thật trong [tài liệu backend](Backend/README.md#phạm-vi-và-giới-hạn-hiện-tại).

## 9. Quy trình commit, push và Pull Request

**Bắt buộc: khi có code mới, commit trên nhánh cá nhân cố định của mình, ví dụ `NGUYEN_DINH_NHAT_QUAN_FE`. Các lần làm việc tiếp theo tiếp tục dùng nhánh đó, không tạo nhánh mới cho từng tính năng. Không commit hoặc push trực tiếp lên `main`, kể cả khi chỉ sửa tài liệu hay một lỗi nhỏ. Nhánh `main` chỉ được cập nhật qua Pull Request do một thành viên khác review và merge; người tạo Pull Request không tự merge thay đổi của mình.**

### Bước 1: Chuyển sang nhánh cá nhân cố định

Ví dụ nhánh làm frontend là `NGUYEN_DINH_NHAT_QUAN_FE`. Nếu nhánh đã có trên máy, chỉ cần chuyển sang nhánh đó trước khi sửa code:

```sh
git switch NGUYEN_DINH_NHAT_QUAN_FE
```

Chỉ tạo nhánh một lần nếu chưa tồn tại. Khi thư mục làm việc sạch, cập nhật `main` rồi tạo nhánh:

```sh
git switch main
git pull --ff-only origin main
git switch -c NGUYEN_DINH_NHAT_QUAN_FE
```

Nếu nhánh đã có trên GitHub nhưng chưa có trên máy, dùng `git fetch origin`, rồi `git switch --track origin/NGUYEN_DINH_NHAT_QUAN_FE` để lấy nhánh đó thay vì tạo nhánh mới.

Thay tên nhánh trong các ví dụ bằng nhánh cá nhân được phân công cho bạn. Nếu đã sửa file trên `main` nhưng chưa commit và chưa có nhánh cá nhân, dùng `git switch -c NGUYEN_DINH_NHAT_QUAN_FE` để mang các thay đổi hiện tại sang nhánh mới.

### Bước 2: Commit code mới trên cùng nhánh

Rà soát thay đổi và chạy các kiểm thử/build liên quan theo hướng dẫn ở trên. Chỉ thêm các file thuộc công việc của bạn vào commit, giữ `.env`, mật khẩu và file build ngoài Git.

```sh
git status
git diff
git add duong-dan/file-da-sua
git commit -m "feat: mo ta thay doi"
```

Thay đường dẫn file và nội dung commit bằng giá trị thực tế. Mỗi lần có code mới chỉ cần tiếp tục commit trên nhánh cá nhân đang dùng.

Khi cần đưa code lên GitHub hoặc cập nhật Pull Request, chỉ push nhánh cá nhân:

```sh
git push -u origin NGUYEN_DINH_NHAT_QUAN_FE
```

### Bước 3: Tạo Pull Request và nhờ người khác merge

1. Khi code sẵn sàng và đã push, mở repo trên GitHub, tạo Pull Request với **base: `main`** và **compare: `NGUYEN_DINH_NHAT_QUAN_FE`** (hoặc nhánh cá nhân của bạn).
2. Mô tả những gì đã thay đổi, cách kiểm tra và kết quả kiểm thử/build.
3. Nhờ một thành viên khác review và merge Pull Request; không tự merge Pull Request của mình.
4. Nếu có góp ý, sửa code trên cùng nhánh cá nhân, commit và push lại để cập nhật Pull Request.
5. Sau khi người review chấp thuận và các kiểm tra đạt, người đó thực hiện merge vào `main`.

Sau khi Pull Request được merge, vẫn giữ nhánh cá nhân để dùng cho các lần làm việc tiếp theo. Khi thư mục làm việc sạch và đang ở nhánh cá nhân, cập nhật code mới từ `main` trước khi bắt đầu công việc tiếp theo:

```sh
git fetch origin
git merge origin/main
```

Không dùng `git push origin main` hoặc force push lên `main` để đưa thay đổi vào dự án. Quy trình này áp dụng cho tất cả thành viên và mọi thay đổi mới.

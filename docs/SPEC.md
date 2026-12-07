# JobConnect — Đặc tả yêu cầu hệ thống

Phiên bản yêu cầu gốc: 1.0. Ngày lập: 03/12/2026.

Cập nhật triển khai 04/12/2026: các nhãn hiện trạng trong bản phân tích gốc dưới đây được giữ để đối chiếu yêu cầu, không còn là báo cáo tiến độ mới nhất. Xem [bảng triển khai FE/BE theo Mockups](MOCKUPS_IMPLEMENTATION.md) cho màn hình/API, migration, kiểm thử và phần DeepSeek đang chờ khóa/ngân sách.

Cơ sở: báo cáo phân tích mã nguồn đã được người dùng phê duyệt, source hiện tại và các màn hình trong `Mockups`. Tài liệu này ghi nhận hiện trạng và mô tả chức năng đích; không tự phê duyệt thay đổi nghiệp vụ, API, database hoặc kiến trúc.

## 1. Tổng quan và mục tiêu dự án

JobConnect là website kết nối ứng viên với nhà tuyển dụng, hỗ trợ tìm việc, quản lý hồ sơ và quá trình tuyển dụng, hướng tới phân tích CV và trợ lý tìm việc bằng AI. Người sử dụng gồm khách, ứng viên, nhà tuyển dụng và quản trị viên.

Mục tiêu:

- Ứng viên tìm được tin phù hợp, quản lý CV, ứng tuyển và theo dõi tiến trình.
- Nhà tuyển dụng quản lý thông tin doanh nghiệp, cơ hội việc làm và việc sàng lọc ứng viên.
- Quản trị viên quản lý tài khoản, nội dung, danh mục và theo dõi hoạt động hệ thống.
- AI hỗ trợ so khớp hồ sơ, giải thích mức phù hợp và tư vấn việc làm; phân biệt rõ kết quả thật với dữ liệu minh họa.

Hiện trạng đã xác minh: ứng dụng thật có đăng ký, xác thực email, đăng nhập, đọc phiên, đăng xuất, trang chủ, tìm kiếm, chi tiết và bookmark việc làm. CV, ứng tuyển, phỏng vấn, quản trị và AI chủ yếu mới là demo. Nguồn: [README](../README.md), [Backend README](../Backend/README.md), [Frontend README](../Frontend/README.md), [Mockups](../Mockups/index.html).

### 1.1. Cách đọc trạng thái

| Trạng thái triển khai | Ý nghĩa |
| --- | --- |
| `IMPLEMENTED` | Có luồng frontend/backend và dữ liệu thật trong phạm vi mô tả, xác minh từ source. Không đồng nghĩa đã nghiệm thu runtime/production. |
| `PARTIAL` | Có một phần triển khai hoặc chỉ có giao diện/thao tác demo; phần còn thiếu được nêu rõ. |
| `NOT_STARTED` | Chưa có triển khai thực tế cho chức năng được mô tả. |
| `NEEDS_VERIFICATION` | Chưa đủ bằng chứng để kết luận hành vi/chất lượng đã đáp ứng; cần kiểm tra hoặc quyết định được chỉ rõ. |

Trạng thái triển khai độc lập với căn cứ yêu cầu:

- `SOURCE`: hành vi đã xác minh trong ứng dụng thật; phải bảo toàn khi phát triển tiếp.
- `MOCKUP`: khả năng và thao tác thấy trực tiếp trong demo, chưa chứng minh có backend thật. Không lấy sự đơn giản của demo làm quy tắc bảo mật cho ứng dụng.
- `PROPOSED`: yêu cầu mới, chính sách hoặc cách triển khai chưa được xác nhận. Chỉ được triển khai sau khi được duyệt; không mặc định trở thành yêu cầu bắt buộc.

Mỗi chức năng có mã ổn định, trạng thái, căn cứ, mô tả, điều kiện thực hiện, luồng chính, ngoại lệ và Acceptance Criteria (AC). AC của mục `PARTIAL`/`NOT_STARTED` là điều kiện nghiệm thu trong tương lai, không phải tuyên bố kiểm thử đã đạt. Một chức năng có thể có cả căn cứ `MOCKUP` và phần mở rộng `PROPOSED`; nhãn được đặt ngay tại nội dung mở rộng.

### 1.2. Giới hạn bằng chứng

- Báo cáo được duyệt ghi nhận 54/54 test frontend đạt; các request trong test được giả lập. Không coi đây là bằng chứng kiểm thử end-to-end.
- Backend có 40 phương thức test tích hợp trong hai lớp; chưa được chạy lại trong đợt phân tích/soạn tài liệu này. Không truy vấn database đang chạy để kết luận dữ liệu hiện có.
- So sánh giao diện dựa trên HTML/CSS/JS, chưa kiểm chứng ảnh chụp, trình đọc màn hình, hiệu năng hoặc độ chính xác AI.
- Tài liệu phản ánh cả thay đổi chưa commit trong workspace. Không coi mọi asset local đã tồn tại ở một checkout sạch.

Nguồn: [Frontend tests](../Frontend/tests), [RegistrationApiTest](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java).

## 2. Phạm vi hệ thống

### 2.1. Ranh giới và các nhóm năng lực

| Nhóm | Trách nhiệm | Phụ thuộc nghiệp vụ |
| --- | --- | --- |
| Tài khoản | Đăng ký, xác thực email, phiên đăng nhập | MySQL, Redis, SMTP |
| Danh mục việc làm | Trang chủ, tìm kiếm, chi tiết, bookmark | Công ty/tin; tài khoản đối với bookmark |
| Hồ sơ và CV | Thông tin ứng viên/doanh nghiệp, tài liệu CV | Tài khoản, quyền sở hữu |
| Tuyển dụng | Đăng tin, ứng tuyển, lựa chọn, lịch phỏng vấn | Hồ sơ, tin và CV |
| Quản trị | Người dùng, duyệt nội dung, danh mục, báo cáo | Tài khoản quản trị; dữ liệu các nhóm liên quan |
| AI | Sàng lọc CV, tư vấn và gợi ý việc | Dữ liệu tuyển dụng/hồ sơ; chính sách AI được duyệt |

Đây là phân nhóm yêu cầu, không phải chỉ thị tạo package hoặc thay kiến trúc. Thứ tự xây dựng đề xuất nằm ở mục 12.

### 2.2. Nền tảng kỹ thuật phải được bảo toàn

- Backend monolith Java 21, Spring Boot 4.1.3; module `auth`, `jobs`, `common`; controller → service → repository/entity, trả DTO.
- MySQL 8.4, Flyway; `ddl-auto=validate`, Flyway clean bị tắt. Redis 7.4/Spring Session lưu phiên; mật khẩu PBKDF2, cookie + CSRF; không tự đổi sang JWT.
- Frontend Next.js 16.4.6, React 19.3.0, JavaScript/JSX, TanStack Query 5, Zod 4.6.7, CSS thuần; Next.js proxy API bằng `BACKEND_URL` phía server.
- Mailpit là hộp thư local. RustFS trong profile `files` mới là hạ tầng tùy chọn, chưa có upload CV.
- Mockups chạy độc lập bằng HTML/CSS/JS và `sessionStorage`; không dùng state demo thay database thật.

Nguồn: [pom.xml](../Backend/pom.xml), [package.json](../Frontend/package.json), [application.yml](../Backend/src/main/resources/application.yml), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [compose.yml](../Backend/compose.yml), [next.config.mjs](../Frontend/next.config.mjs).

### 2.3. Dữ liệu và giao diện hiện có

Sáu bảng nghiệp vụ: `app_users`, `email_verification_tokens`, `companies`, `job_postings`, `job_skills`, `saved_jobs`. User có nhiều token và bookmark; công ty có nhiều tin; tin có danh sách kỹ năng và nhiều bookmark. `saved_jobs` nối user với tin, unique theo cặp. User/token dùng UUID chuỗi; công ty/tin/bookmark dùng BIGINT tự tăng. Không đổi loại ID để đồng nhất hình thức.

Chưa có liên kết sở hữu công ty với tài khoản nhà tuyển dụng, bảng CV/đơn/phỏng vấn, vai trò ADMIN trong schema hoặc dữ liệu AI. Migration không seed tin/công ty. Nguồn: [V1](../Backend/src/main/resources/db/migration/V1__create_registration_tables.sql), [V2](../Backend/src/main/resources/db/migration/V2__create_job_catalog.sql), [entity jobs](../Backend/src/main/java/com/jobconnect/jobs/entity).

Năm route thật: `/`, `/tim-viec-lam`, `/dang-ky`, `/dang-nhap`, `/xac-thuc-email`. Chi tiết tin mở trong dialog qua query `job`, chưa có trang chi tiết riêng. Mockups có 19 màn hình và trang mục lục; chưa yêu cầu frontend giống từng pixel hoặc tự thay layout đang có. Nguồn: [App Router](../Frontend/src/app), [JobDetailDialog](../Frontend/src/components/JobDetailDialog.jsx), [Mockups index](../Mockups/index.html).

### 2.4. Hợp đồng API hiện có

| Method và đường dẫn | Chức năng | Điều kiện |
| --- | --- | --- |
| `GET /api/auth/csrf` | Lấy CSRF cho phiên | Công khai |
| `POST /api/auth/register` | Đăng ký | CSRF |
| `POST /api/auth/verify-email` | Xác thực email | CSRF |
| `POST /api/auth/login` | Đăng nhập | CSRF |
| `GET /api/auth/me` | Tài khoản hiện tại | Phiên xác thực |
| `POST /api/auth/logout` | Hủy phiên | CSRF; Spring Security xử lý |
| `GET /api/home` | Trang chủ | Công khai |
| `GET /api/jobs` | Tìm kiếm/phân trang | Công khai |
| `GET /api/jobs/filters` | Địa điểm/kỹ năng đang tuyển | Công khai |
| `GET /api/jobs/{id}` | Chi tiết tin còn tuyển | Công khai |
| `GET /api/jobs/saved` | Mảng ID tin đã lưu | Ứng viên đã kích hoạt |
| `PUT /api/jobs/{id}/saved` | Lưu tin | Ứng viên đã kích hoạt, CSRF |
| `DELETE /api/jobs/{id}/saved` | Bỏ lưu | Ứng viên đã kích hoạt, CSRF |

Các API trên đã có hàm gọi trong frontend; không đồng nghĩa đã chạy kiểm thử tích hợp trình duyệt. Không có API thật cho các nhóm còn lại. Không tự đặt endpoint/schema mới từ tên màn hình. Nguồn: [RegistrationController](../Backend/src/main/java/com/jobconnect/auth/controller/RegistrationController.java), [LoginController](../Backend/src/main/java/com/jobconnect/auth/controller/LoginController.java), [JobCatalogController](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java), [auth-api.js](../Frontend/src/auth-api.js), [jobs-api.js](../Frontend/src/jobs-api.js).

## 3. Vai trò, quyền hạn và chức năng tài khoản

### 3.1. Ma trận quyền

`Có` là quyền trong source; `Mockup` là ý định giao diện chưa được thực thi trên backend; `—` là không có quyền được xác lập. Quản trị viên chưa có tài khoản/role thật.

| Hành động | Khách | Ứng viên | Nhà tuyển dụng | Quản trị viên |
| --- | --- | --- | --- | --- |
| Xem trang chủ, tìm kiếm, chi tiết công khai | Có | Có | Có | Chỉ như khách ở hiện trạng |
| Đăng ký ứng viên/nhà tuyển dụng | Có | Cùng endpoint công khai | Cùng endpoint công khai | Không được tự đăng ký admin |
| Đọc tài khoản hiện tại, đăng xuất | — | Có | Có | Chưa hỗ trợ |
| Lưu/bỏ lưu việc | — | Có, tài khoản ACTIVE | Bị từ chối | Chưa hỗ trợ |
| Hồ sơ cá nhân, CV, ứng tuyển, gợi ý việc | — | Mockup | — | — |
| Công ty, đăng tin, sàng lọc, lịch và dashboard | — | — | Mockup | — |
| Người dùng, kiểm duyệt, danh mục, cấu hình, báo cáo | — | — | — | Mockup |

Không suy ra quyền đọc CV/chat riêng tư từ quyền quản trị. Quyền trên dữ liệu mới cần chốt theo BR-P01 và Q-02. Nguồn: [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [AccountType](../Backend/src/main/java/com/jobconnect/auth/entity/AccountType.java), [Mockups navigation/state](../Mockups/assets/mockups.js).

### AUTH-01 — Đăng ký tài khoản

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [RegisterForm](../Frontend/src/components/RegisterForm.jsx), [RegistrationRequest](../Backend/src/main/java/com/jobconnect/auth/dto/RegistrationRequest.java).
- **Mô tả:** tạo tài khoản ứng viên hoặc nhà tuyển dụng chờ xác thực email.
- **Điều kiện thực hiện:** họ tên/email/mật khẩu hợp lệ; frontend yêu cầu xác nhận mật khẩu; email chưa được dùng; CSRF hợp lệ.
- **Luồng chính:** chọn vai trò → nhập thông tin → kiểm tra form → gửi bốn trường `fullName`, `email`, `password`, `accountType` → lưu tài khoản và token → gửi thư → báo kiểm tra email.
- **Ngoại lệ:** dữ liệu sai trả 400; email trùng 409; CSRF sai 403; gửi thư lỗi 503 và rollback tài khoản/token. Không tự retry tạo tài khoản.
- **Tiêu chí nghiệm thu:** AUTH-01.AC1: đăng ký hợp lệ trả 201, tài khoản `PENDING_VERIFICATION`, không tạo phiên đăng nhập. AUTH-01.AC2: mật khẩu/hash/token không xuất hiện trong response; đăng ký đồng thời cùng email chỉ tạo một tài khoản. Giới hạn trường theo BR-01/02.

### AUTH-02 — Xác thực email

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [EmailVerification](../Frontend/src/components/EmailVerification.jsx), [token repository](../Backend/src/main/java/com/jobconnect/auth/repository/EmailVerificationTokenRepository.java).
- **Mô tả:** kích hoạt tài khoản bằng liên kết nhận trong email.
- **Điều kiện thực hiện:** token hợp lệ, chưa dùng, chưa hết hạn; yêu cầu POST có CSRF.
- **Luồng chính:** mở liên kết có fragment token → frontend đọc và xóa fragment → người dùng bấm xác thực → backend kiểm tra token dưới khóa dòng → đổi tài khoản sang `ACTIVE`, đánh dấu token đã dùng.
- **Ngoại lệ:** thiếu/sai/đã dùng token trả lỗi; hết hạn trả `VERIFICATION_TOKEN_EXPIRED`; lỗi mạng có thể thử lại. Reload sau khi xóa fragment có thể cần mở lại liên kết email; chưa có gửi lại thư.
- **Tiêu chí nghiệm thu:** AUTH-02.AC1: chỉ mở link không kích hoạt; xác nhận hợp lệ trả 200 và chỉ dùng được một lần, kể cả đồng thời. AUTH-02.AC2: không tự đăng nhập; token mặc định 24 giờ và chỉ lưu hash trong DB.

### AUTH-03 — Đăng nhập

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [LoginService](../Backend/src/main/java/com/jobconnect/auth/service/LoginService.java), [LoginController](../Backend/src/main/java/com/jobconnect/auth/controller/LoginController.java), [LoginSession](../Frontend/src/components/LoginSession.jsx).
- **Mô tả:** đăng nhập bằng email, mật khẩu và vai trò ứng viên/nhà tuyển dụng.
- **Điều kiện thực hiện:** tài khoản đã kích hoạt; mật khẩu đúng; vai trò chọn khớp quyền trong DB; CSRF hợp lệ.
- **Luồng chính:** kiểm tra form → lấy CSRF → xác thực mật khẩu/trạng thái/vai trò → đổi session ID, xóa CSRF cũ, lưu SecurityContext Redis → frontend về `/`.
- **Ngoại lệ:** email không có/sai mật khẩu/sai vai trò của tài khoản ACTIVE trả 401 chung; tài khoản pending với đúng mật khẩu trả 403 `EMAIL_NOT_VERIFIED` trước bước so vai trò; hạ tầng xác thực lỗi trả 503.
- **Tiêu chí nghiệm thu:** AUTH-03.AC1: login đúng trả user công khai, không trả JWT/credentials; login sai không chuyển trang hoặc cấp quyền. AUTH-03.AC2: session ID trước/sau login khác nhau, credentials bị xóa khỏi Authentication lưu phiên. Không tự đổi thứ tự kiểm tra nêu trên để khớp mô tả README.

### AUTH-04 — Đọc và duy trì phiên

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [LoginService](../Backend/src/main/java/com/jobconnect/auth/service/LoginService.java), [auth-api.js](../Frontend/src/auth-api.js), [application.yml](../Backend/src/main/resources/application.yml).
- **Mô tả:** hiển thị tài khoản hiện tại khi điều hướng/tải lại trang.
- **Điều kiện thực hiện:** cookie `JOBCONNECT_SESSION` còn hiệu lực, tài khoản ACTIVE.
- **Luồng chính:** frontend gọi `/me` → backend đọc danh tính từ phiên → trả `id`, `fullName`, `email`, `accountType` → cập nhật header.
- **Ngoại lệ:** không có/hết phiên trả 401; frontend coi `AUTHENTICATION_REQUIRED` là chưa đăng nhập, phân biệt với lỗi dịch vụ.
- **Tiêu chí nghiệm thu:** AUTH-04.AC1: tải lại vẫn nhận đúng tài khoản trong phiên; response không cache. AUTH-04.AC2: không lưu mật khẩu/cookie/token vào localStorage/sessionStorage; timeout không hoạt động mặc định 30 phút.

### AUTH-05 — Đăng xuất

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [LoginSession](../Frontend/src/components/LoginSession.jsx).
- **Mô tả:** kết thúc phiên từ màn hình tài khoản tại `/dang-nhap`.
- **Điều kiện thực hiện:** POST gửi cookie và CSRF hợp lệ của phiên hiện tại.
- **Luồng chính:** lấy CSRF mới → gửi logout → hủy phiên/xóa cookie → frontend xóa thông tin tài khoản sau khi nhận thành công.
- **Ngoại lệ:** CSRF sai trả 403; lỗi mạng không được báo đăng xuất thành công; GET không đăng xuất.
- **Tiêu chí nghiệm thu:** AUTH-05.AC1: cookie phiên cũ không đọc được `/me` sau logout. AUTH-05.AC2: CSRF từ trước login không dùng để logout phiên mới.

### AUTH-06 — Đổi mật khẩu

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [hồ sơ ứng viên](../Mockups/ho-so-ung-vien.html), [hồ sơ công ty](../Mockups/ho-so-cong-ty.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** form mật khẩu hiện tại và mật khẩu mới; demo chỉ kiểm tra ô cũ có giá trị, mật khẩu mới ít nhất 6 ký tự rồi báo thành công, chưa thay password hash.
- **Điều kiện thực hiện:** đang ở hồ sơ demo; với ứng dụng thật, xác thực phiên và kiểm tra mật khẩu cũ là yêu cầu bảo mật theo [AGENTS.md](../AGENTS.md).
- **Luồng chính:** nhập mật khẩu cũ/mới → yêu cầu đổi → phản hồi kết quả. Chưa có endpoint thật.
- **Ngoại lệ:** thiếu ô cũ/mật khẩu mới ngắn bị demo từ chối; ứng dụng thật phải từ chối mật khẩu cũ sai. Chính sách hủy phiên khác sau đổi mật khẩu là `PROPOSED`, xem Q-01.
- **Tiêu chí nghiệm thu:** AUTH-06.AC1: backend xác minh mật khẩu cũ và chỉ cập nhật hash khi hợp lệ; đăng nhập mới dùng được mật khẩu mới, không dùng được mật khẩu cũ. AUTH-06.AC2: không báo thành công khi chưa lưu được thay đổi.

### AUTH-07 — Tiếp tục với Google

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `SOURCE` — [RegisterForm](../Frontend/src/components/RegisterForm.jsx), [Frontend README](../Frontend/README.md).
- **Mô tả:** hiện chỉ có nút ở trang đăng ký và thông báo sắp hỗ trợ. OAuth thật, liên kết tài khoản trùng email và chọn vai trò là `PROPOSED`.
- **Điều kiện thực hiện:** để xem thông báo không cần nhập form; OAuth cần chính sách và cấu hình được duyệt tại Q-01.
- **Luồng chính:** bấm nút → hiện thông báo tính năng chưa hỗ trợ; không gọi SDK/dịch vụ Google, không gửi thông tin form.
- **Ngoại lệ:** không được hiểu việc bấm nút là đã tạo tài khoản hoặc đăng nhập.
- **Tiêu chí nghiệm thu:** AUTH-07.AC1: hiện trạng giữ đúng thông báo, không yêu cầu điền email/mật khẩu trước khi bấm Google. AUTH-07.AC2 (`PROPOSED`): OAuth thật chỉ nghiệm thu sau khi chốt liên kết email/vai trò, kiểm thử từ chối quyền và callback không hợp lệ.

### AUTH-08 — Gửi lại email xác thực

- **Trạng thái:** `NOT_STARTED`. **Căn cứ:** `PROPOSED` — khoảng trống được nêu trong [Backend README](../Backend/README.md), chưa có luồng trong ứng dụng.
- **Mô tả:** gửi lại liên kết để tài khoản pending có thể hoàn tất kích hoạt khi liên kết cũ hết hạn hoặc thất lạc.
- **Điều kiện thực hiện:** người dùng yêu cầu qua email; chính sách token cũ/mới, hạn dùng, số lần gửi và phản hồi chống dò tài khoản phải chốt ở Q-01.
- **Luồng chính (`PROPOSED`):** nhập email → kiểm tra điều kiện gửi lại → gửi liên kết → người dùng xác nhận theo AUTH-02; không tự đăng nhập.
- **Ngoại lệ (`PROPOSED`):** email không tồn tại, token sai/hết hạn/đã dùng, quá số lần, SMTP lỗi; phản hồi không tiết lộ dữ liệu nhạy cảm hoặc báo thành công giả.
- **Tiêu chí nghiệm thu (`PROPOSED`):** AUTH-08.AC1: tài khoản pending hết hạn link có đường phục hồi, không tạo thêm tài khoản trùng. AUTH-08.AC2: token cũ/mới, yêu cầu đồng thời và giới hạn gửi tuân thủ chính sách được duyệt; token này không đặt lại được mật khẩu.

### AUTH-09 — Khôi phục mật khẩu đã quên

- **Trạng thái:** `NOT_STARTED`. **Căn cứ:** `PROPOSED` — [Backend README](../Backend/README.md) xác nhận chưa triển khai quên mật khẩu.
- **Mô tả:** đặt lại mật khẩu qua luồng xác minh email riêng, không dùng token kích hoạt làm quyền đổi mật khẩu.
- **Điều kiện thực hiện:** chính sách xác minh danh tính, token, mật khẩu mới và phiên sau phục hồi được duyệt tại Q-01.
- **Luồng chính (`PROPOSED`):** yêu cầu bằng email → nhận liên kết → kiểm tra token → nhập mật khẩu mới/xác nhận → lưu hash → thông báo kết quả; không tự đăng nhập.
- **Ngoại lệ (`PROPOSED`):** email không tồn tại, quá số lần, link sai/hết hạn/đã dùng, mật khẩu mới không hợp lệ, SMTP hoặc DB lỗi; không lộ mật khẩu/hash và không báo lưu thành công giả.
- **Tiêu chí nghiệm thu (`PROPOSED`):** AUTH-09.AC1: chỉ token đúng mục đích mới đặt lại được mật khẩu; sau thành công đăng nhập mới dùng mật khẩu mới. AUTH-09.AC2: token không dùng lại được; phiên cũ và phản hồi chống dò email tuân thủ chính sách được duyệt, không tự thay login hiện tại.

## 4. Yêu cầu chức năng của ứng viên

### PUB-01 — Xem trang chủ và doanh nghiệp đang tuyển

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [Home](../Frontend/src/components/Home.jsx), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).
- **Mô tả:** xem số tin/doanh nghiệp, tối đa 6 doanh nghiệp và 6 tin nổi bật, nhóm kỹ năng và địa điểm; khách cũng được dùng.
- **Điều kiện thực hiện:** không cần đăng nhập; dữ liệu hiển thị theo BR-04.
- **Luồng chính:** mở `/` → tải `/api/home` → chọn công ty/kỹ năng/từ khóa → mở trang tìm việc với query tương ứng.
- **Ngoại lệ:** DB chưa có dữ liệu hiển thị 0/rỗng; lỗi dịch vụ hiển thị lỗi và thử lại, không chèn tin giả.
- **Tiêu chí nghiệm thu:** PUB-01.AC1: số đếm không gồm tin nháp/hết hạn; danh sách ưu tiên featured rồi thời gian tạo và ID giảm dần. PUB-01.AC2: hình CV trang trí không được coi là chức năng quản lý CV.

### CAND-01 — Tìm kiếm, lọc, sắp xếp và phân trang

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [JobSearch](../Frontend/src/components/JobSearch.jsx), [jobs-api.js](../Frontend/src/jobs-api.js), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).
- **Mô tả:** tìm theo chức danh/tên công ty/kỹ năng; lọc địa điểm, công ty, kinh nghiệm; sắp xếp mới nhất hoặc lương. Khách cũng được dùng; chưa có relevance AI.
- **Điều kiện thực hiện:** query đúng giới hạn BR-05/06; chỉ lấy tin còn tuyển.
- **Luồng chính:** nhập/chọn bộ lọc → ghi query URL → gọi `/api/jobs` → hiển thị kết quả/số trang → đổi trang, xóa từng bộ lọc hoặc đặt lại.
- **Ngoại lệ:** tham số sai trả 400; không khớp hiển thị rỗng; trang vượt kết quả có đường về trang đầu; lỗi API có thử lại. Địa điểm/kỹ năng bộ lọc lỗi được báo riêng.
- **Tiêu chí nghiệm thu:** CAND-01.AC1: kết hợp bộ lọc đúng, URL tải lại giữ lựa chọn; đổi bộ lọc/sắp xếp về trang 0. CAND-01.AC2: `%`, `_`, `!` là ký tự tìm kiếm literal; thứ tự và phân trang ổn định với dữ liệu không đổi.

### CAND-02 — Xem chi tiết việc làm

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [JobDetailDialog](../Frontend/src/components/JobDetailDialog.jsx), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).
- **Mô tả:** xem công ty, lương, địa điểm, kinh nghiệm, kỹ năng, mô tả, yêu cầu, quyền lợi và hạn tuyển. Khách cũng được dùng.
- **Điều kiện thực hiện:** ID hợp lệ, tin còn tuyển theo BR-04.
- **Luồng chính:** bấm card → URL có `job=<id>` → tải chi tiết trong dialog → đóng bằng nút/Escape hoặc chọn lưu việc.
- **Ngoại lệ:** tin không có/nháp/hết hạn trả 404 chung; lỗi tải cho phép thử lại. Nút ứng tuyển, bản đồ và trang chi tiết riêng mới có trong Mockups, không thuộc phần IMPLEMENTED.
- **Tiêu chí nghiệm thu:** CAND-02.AC1: mở lại URL đúng tin; thông tin lấy API, không HTML thực thi từ mô tả. CAND-02.AC2: dialog có tên truy cập được, đóng bằng bàn phím; không tiết lộ tin không công khai.

### CAND-03 — Lưu và bỏ lưu việc làm

- **Trạng thái:** `IMPLEMENTED`. **Căn cứ:** `SOURCE` — [bookmark hook](../Frontend/src/use-job-bookmarks.js), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java).
- **Mô tả:** đánh dấu việc quan tâm trên card/dialog, lưu theo tài khoản ở backend.
- **Điều kiện thực hiện:** ứng viên ACTIVE đã đăng nhập; PUT/DELETE có CSRF; lưu mới chỉ với tin còn tuyển.
- **Luồng chính:** đọc ID đã lưu → bấm lưu/bỏ lưu → cập nhật backend → cập nhật trạng thái sau thành công.
- **Ngoại lệ:** khách được dẫn đến login; nhà tuyển dụng bị từ chối; phiên hết hạn/lỗi tải danh sách/lỗi ghi được thông báo, không cập nhật giả.
- **Tiêu chí nghiệm thu:** CAND-03.AC1: lưu/bỏ lưu lặp không tạo trùng hoặc xóa dữ liệu người khác; không nhận userId tùy ý từ client. CAND-03.AC2: tải lại giữ dấu lưu; user khác không thấy bookmark của user trước.

### CAND-04 — Xem danh sách việc đã lưu

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `SOURCE` + `MOCKUP` — [API bookmark](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java), [hồ sơ demo](../Mockups/ho-so-ung-vien.html).
- **Mô tả:** xem tập trung việc quan tâm; hiện API thật chỉ trả ID, frontend chưa có danh sách tập trung; Mockups có savedCard.
- **Điều kiện thực hiện:** ứng viên đăng nhập; quyền truy cập theo CAND-03.
- **Luồng chính:** mở khu vực đã lưu → xem card → mở chi tiết hoặc bỏ lưu.
- **Ngoại lệ:** danh sách rỗng hiển thị hướng dẫn tìm việc; cách hiển thị tin đã hết hạn/ẩn là `PROPOSED`, chưa tự loại khỏi dữ liệu lưu.
- **Tiêu chí nghiệm thu:** CAND-04.AC1: chỉ đọc bookmark của mình và bỏ lưu được. CAND-04.AC2: xử lý tin không còn công khai theo Q-03 trước khi nghiệm thu danh sách thật.

### CAND-05 — Quản lý hồ sơ ứng viên

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [ho-so-ung-vien.html](../Mockups/ho-so-ung-vien.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** họ tên, vị trí mong muốn, số điện thoại, địa điểm, kỹ năng, giới thiệu; xem mức hoàn thiện theo số mục có dữ liệu. Chưa có hồ sơ/API thật.
- **Điều kiện thực hiện:** ứng viên trong demo; ứng dụng thật cần quyền sở hữu, validation theo mục 10; giới hạn từng trường chưa được chốt.
- **Luồng chính:** mở hồ sơ → sửa thông tin → lưu → hiển thị thông tin và mức hoàn thiện mới.
- **Ngoại lệ:** chưa có quy định trường bắt buộc/chuẩn hóa kỹ năng; không tự thay đổi họ tên tài khoản đăng nhập hoặc email khi lưu hồ sơ; đồng bộ này là `PROPOSED` tại Q-03.
- **Tiêu chí nghiệm thu:** CAND-05.AC1: xem/sửa lại được các trường được duyệt; phần trăm hoàn thiện phản ánh dữ liệu đã lưu. CAND-05.AC2: user khác không đọc/sửa hồ sơ ngoài quyền được xác lập; không lấy dữ liệu demo làm hồ sơ thật.

### CAND-06 — Quản lý CV

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [hồ sơ demo](../Mockups/ho-so-ung-vien.html), [mockups.js](../Mockups/assets/mockups.js); hạ tầng [RustFS](../Backend/compose.yml) chưa tích hợp.
- **Mô tả:** danh sách CV, thêm, chọn mặc định và xóa. Nút hiện tại chỉ thêm tên CV mẫu, không nhận file thật.
- **Điều kiện thực hiện:** ứng viên sở hữu CV; định dạng/kích thước/số file phải được duyệt tại Q-04. PDF/DOCX trong demo không chứng minh parser đã hỗ trợ.
- **Luồng chính:** thêm CV → hiển thị danh sách → chọn mặc định hoặc xóa → cập nhật danh sách; demo tự chọn CV đầu nếu xóa CV mặc định mà còn CV khác.
- **Ngoại lệ:** file sai/hỏng/quá giới hạn hoặc lưu thất bại không được báo thành công; xóa CV đã nộp đơn và cơ chế bản chụp hồ sơ là `PROPOSED` tại Q-04.
- **Tiêu chí nghiệm thu:** CAND-06.AC1: file thật được kiểm tra ở backend, chỉ người có quyền tải/xóa; chỉ một CV mặc định tại một thời điểm. CAND-06.AC2: quy tắc thay mặc định giữ hành vi demo; xóa CV gắn đơn chỉ nghiệm thu khi Q-04 được chốt.

### CAND-07 — Ứng tuyển việc làm

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [chi tiết demo](../Mockups/chi-tiet-viec-lam.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** bấm ứng tuyển trên tin và thấy trạng thái đã nộp. Demo chỉ ghi `S.applied`, chưa chọn/gửi file hoặc tạo đơn backend.
- **Điều kiện thực hiện:** demo yêu cầu đăng nhập; quyền chỉ dành cho ứng viên, gắn CV và kiểm tra tin còn tuyển ở thời điểm nộp là `PROPOSED` theo báo cáo, chờ Q-05.
- **Luồng chính:** xem tin → bấm ứng tuyển → demo ghi trạng thái “Đã nộp” và hiện trong danh sách đơn. Luồng chọn CV thật là `PROPOSED`.
- **Ngoại lệ:** khách tới login; nút nộp không còn hiện khi demo đã có đơn. Chính sách ứng tuyển lại/rút đơn và xử lý gửi đồng thời chưa được xác nhận.
- **Tiêu chí nghiệm thu:** CAND-07.AC1: không báo đã nộp nếu backend chưa lưu đơn. CAND-07.AC2 (`PROPOSED`): sau khi duyệt Q-05, đơn thuộc đúng ứng viên/tin/CV; gửi lặp/đồng thời xử lý theo quy tắc trùng đã duyệt và không làm mất dữ liệu.

### CAND-08 — Theo dõi đơn ứng tuyển

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [don-ung-tuyen.html](../Mockups/don-ung-tuyen.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** xem số đơn, danh sách tin/công ty và trạng thái; demo có “Đã nộp”, “Đang xem xét”, chưa có state machine thống nhất.
- **Điều kiện thực hiện:** ứng viên đang xem dữ liệu của mình; không suy ra quyền quản lý đơn người khác từ demo toàn cục.
- **Luồng chính:** mở đơn → đọc danh sách/trạng thái → mở tin liên quan.
- **Ngoại lệ:** chưa có đơn hiển thị trạng thái rỗng; cách xem tin hết hạn và ánh xạ shortlist/loại/mời phỏng vấn sang trạng thái đơn là `PROPOSED` tại Q-05.
- **Tiêu chí nghiệm thu:** CAND-08.AC1: số đếm khớp danh sách đơn của mình, không hiển thị đơn người khác. CAND-08.AC2: các trạng thái và chuyển trạng thái thật phải được duyệt trước khi đồng bộ với EMP-04.

### CAND-09 — Phản hồi lời mời phỏng vấn

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [don-ung-tuyen.html](../Mockups/don-ung-tuyen.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** xem ngày giờ/hình thức; chấp nhận hoặc từ chối lời mời đang chờ.
- **Điều kiện thực hiện:** lời mời thuộc ứng viên; trạng thái “Chờ phản hồi”. Demo đối chiếu bằng tên, không phải định danh bảo mật cho backend.
- **Luồng chính:** xem lời mời → chấp nhận/từ chối → hiển thị “Đã xác nhận”/“Từ chối”.
- **Ngoại lệ:** không có lời mời hiển thị rỗng; đồng thời NTD hủy và ứng viên phản hồi, lịch quá khứ, múi giờ chưa được chốt tại Q-06 (`PROPOSED`).
- **Tiêu chí nghiệm thu:** CAND-09.AC1: chỉ người nhận phản hồi được; hai phía thấy cùng trạng thái đã lưu. CAND-09.AC2: lịch hủy không có nút phản hồi; quy tắc xung đột theo Q-06 trước nghiệm thu thật.

## 5. Yêu cầu chức năng của nhà tuyển dụng

### EMP-01 — Hồ sơ công ty

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `SOURCE` + `MOCKUP` — [Company](../Backend/src/main/java/com/jobconnect/jobs/entity/Company.java), [ho-so-cong-ty.html](../Mockups/ho-so-cong-ty.html).
- **Mô tả:** tên công ty, ngành nghề, quy mô, website, giới thiệu. Entity thật mới có ID, tên và logo chữ; chưa có API cập nhật hoặc chủ sở hữu.
- **Điều kiện thực hiện:** nhà tuyển dụng; quan hệ một/nhiều tài khoản với công ty và điều kiện duyệt là `PROPOSED` tại Q-02.
- **Luồng chính:** mở hồ sơ → nhập/sửa → lưu → xem thông tin cập nhật.
- **Ngoại lệ:** dữ liệu sai hoặc không đủ quyền không được lưu; trùng công ty/website và đổi chủ chưa có chính sách, không tự gộp doanh nghiệp.
- **Tiêu chí nghiệm thu:** EMP-01.AC1: lưu/đọc lại đúng các trường được duyệt, không ghi đè doanh nghiệp khác. EMP-01.AC2: liên kết chủ sở hữu và đồng bộ danh mục công khai phải chốt trước triển khai API.

### EMP-02 — Đăng tin và gửi duyệt

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `SOURCE` + `MOCKUP` — [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java), [đăng tin](../Mockups/dang-tin-tuyen-dung.html), [demo gửi duyệt](../Mockups/assets/mockups-pages.js).
- **Mô tả:** demo nhập chức danh/lương, chọn kỹ năng, gửi tin vào danh sách kiểm duyệt. Chưa tạo `job_postings`; lựa chọn kỹ năng/lương chưa được lưu đầy đủ vào mục duyệt demo.
- **Điều kiện thực hiện:** NTD; demo bắt buộc chức danh/lương. Form thật phải đáp ứng các trường bắt buộc và ràng buộc DB hiện có; cách bổ sung form là `PROPOSED`, xem Q-03.
- **Luồng chính:** nhập tin → chọn kỹ năng → gửi duyệt → xem thông báo đã gửi. Việc duyệt/xuất bản thực tế liên kết ADM-03.
- **Ngoại lệ:** thiếu chức danh/lương bị demo từ chối; lỗi ghi/không có quyền không được báo thành công. Chưa tự áp dụng điều kiện “công ty phải được duyệt mới được đăng”.
- **Tiêu chí nghiệm thu:** EMP-02.AC1: khi làm thật, tin lưu đủ dữ liệu đã nhập, thuộc đúng công ty; không mất lương/kỹ năng giữa form và duyệt. EMP-02.AC2: cơ chế chờ duyệt không tự public tin; ánh xạ sang `published` theo Q-02/03.

### EMP-03 — Quản lý, sửa và đóng tin

- **Trạng thái:** `NOT_STARTED`. **Căn cứ:** `PROPOSED` — khoảng trống trong báo cáo; [dashboard demo](../Mockups/tong-quan-tuyen-dung.html) chưa có luồng sửa/đóng tin đầy đủ.
- **Mô tả:** xem các tin thuộc doanh nghiệp, sửa nội dung và dừng tuyển; không tự cho phép xóa tin hoặc đơn liên quan.
- **Điều kiện thực hiện:** NTD có quyền sở hữu được xác lập; quy tắc sửa tin đã duyệt/cần duyệt lại chờ Q-03.
- **Luồng chính (`PROPOSED`):** mở tin của mình → chọn sửa/đóng → kiểm tra quyền và dữ liệu → lưu → cập nhật khả năng tìm thấy công khai.
- **Ngoại lệ (`PROPOSED`):** ID không thuộc quyền, tin đã đóng, chỉnh sửa đồng thời hoặc đang có đơn; không xóa lịch sử ứng tuyển.
- **Tiêu chí nghiệm thu (`PROPOSED`):** EMP-03.AC1: NTD khác không sửa/đóng tin dù biết ID. EMP-03.AC2: đóng tin dừng tuyển công khai, giữ dữ liệu đơn; sửa tin tuân thủ chính sách duyệt lại đã xác nhận.

### EMP-04 — Xem hồ sơ và quyết định sàng lọc

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [loc-cv-bang-ai.html](../Mockups/loc-cv-bang-ai.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** xem ứng viên/kỹ năng/kinh nghiệm, mở chi tiết, shortlist, đánh dấu mời phỏng vấn hoặc loại; demo dùng danh sách C cố định, chưa gắn đơn thật.
- **Điều kiện thực hiện:** NTD; quyền đọc CV theo tin của mình là `PROPOSED` tại BR-P01, cần quan hệ sở hữu và Q-05.
- **Luồng chính:** mở danh sách/kết quả → đọc hồ sơ và lý do → bấm shortlist/mời/loại → hiển thị quyết định.
- **Ngoại lệ:** chưa có hồ sơ hiển thị rỗng; dấu “Đã mời PV” trong demo không tự tạo lịch ở EMP-05; quy tắc nối hai thao tác là `PROPOSED`.
- **Tiêu chí nghiệm thu:** EMP-04.AC1: quyết định phản ánh thao tác của NTD, không tự quyết định từ điểm AI. EMP-04.AC2 (`PROPOSED`): quyền đọc CV và chuyển trạng thái đơn tuân thủ Q-05; không gắn dữ liệu C mẫu thành hồ sơ ứng tuyển thật.

### EMP-05 — Quản lý lịch phỏng vấn

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [lich-phong-van.html](../Mockups/lich-phong-van.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** chọn ứng viên, ngày giờ, hình thức Google Meet/văn phòng/điện thoại; tạo, xem và hủy lịch. Không có tích hợp tạo phòng Meet.
- **Điều kiện thực hiện:** NTD; demo chỉ yêu cầu ngày giờ và chặn lịch trùng chính xác cùng thời điểm trong danh sách chưa hủy.
- **Luồng chính:** nhập lịch → kiểm tra → tạo “Chờ phản hồi” → ứng viên phản hồi qua CAND-09 → NTD xem hoặc hủy.
- **Ngoại lệ:** thiếu giờ/trùng thời điểm bị demo từ chối; thời lượng, múi giờ, lịch quá khứ và phạm vi kiểm tra trùng chưa chốt tại Q-06 (`PROPOSED`).
- **Tiêu chí nghiệm thu:** EMP-05.AC1: danh sách sắp theo ngày giờ, lịch hủy còn trạng thái, không coi Google Meet là phòng đã được tạo. EMP-05.AC2: quy tắc backend thật được duyệt theo Q-06, không dùng tên ứng viên làm khóa sở hữu.

### EMP-06 — Dashboard tuyển dụng

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [tong-quan-tuyen-dung.html](../Mockups/tong-quan-tuyen-dung.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** số tin, hồ sơ, CV đã sàng lọc, thời gian tiết kiệm, biểu đồ theo vị trí và ứng viên gần đây; số liệu đang cố định hoặc tính từ mẫu.
- **Điều kiện thực hiện:** NTD; định nghĩa kỳ báo cáo và công thức “thời gian tiết kiệm” chưa xác nhận, xem Q-08.
- **Luồng chính:** mở tổng quan → xem chỉ số → sang đăng tin hoặc sàng lọc.
- **Ngoại lệ:** chưa có dữ liệu hiển thị 0/rỗng khi làm thật; chỉ số chưa có phương pháp đo không được thay bằng số mẫu.
- **Tiêu chí nghiệm thu:** EMP-06.AC1: chỉ số thật truy vết được dữ liệu và phạm vi doanh nghiệp; dữ liệu mẫu ghi rõ demo. EMP-06.AC2: chỉ nghiệm thu “thời gian tiết kiệm” sau khi duyệt công thức (`PROPOSED`).

## 6. Yêu cầu chức năng của quản trị viên

Tất cả màn hình dưới đây hiện dùng tài khoản demo. Việc chọn vai trò trên UI không cấp quyền backend. Cơ chế tạo admin đầu tiên và phân quyền thật là ADM-08, chưa được quyết định.

### ADM-01 — Quản lý người dùng và vai trò

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [quan-ly-nguoi-dung.html](../Mockups/quan-ly-nguoi-dung.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** xem tên/email/vai trò/trạng thái, khóa/mở khóa và đổi vai trò. Schema thật chưa có ADMIN hoặc trạng thái khóa.
- **Điều kiện thực hiện:** admin hợp lệ khi có backend; quy tắc cấp admin, tự khóa/hạ quyền và xử lý phiên đang hoạt động là `PROPOSED` tại Q-02.
- **Luồng chính:** mở danh sách → chọn người dùng → đổi trạng thái/vai trò → hiển thị kết quả; demo thêm nhật ký cho thao tác.
- **Ngoại lệ:** không đủ quyền từ chối; tác động tới tin/đơn/CV khi khóa hoặc đổi vai trò chưa có chính sách, không tự xóa dữ liệu.
- **Tiêu chí nghiệm thu:** ADM-01.AC1: chỉ admin thực hiện được trên backend, có nhật ký ai thay đổi ai; không thay quyền chỉ từ giá trị client. ADM-01.AC2: kiểm thử các tình huống Q-02 sau khi duyệt, không ánh xạ “khóa” thành “chờ xác thực email”.

### ADM-02 — Kiểm duyệt doanh nghiệp

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [kiem-duyet.html](../Mockups/kiem-duyet.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** xem công ty chờ, duyệt hoặc từ chối. Demo chỉ đổi trạng thái mục duyệt, không liên kết company thật.
- **Điều kiện thực hiện:** admin; cách tạo hồ sơ chờ và tác động quyền đăng tin chưa chốt Q-02.
- **Luồng chính:** mở danh sách → xem công ty → duyệt/từ chối → cập nhật trạng thái và ghi nhật ký.
- **Ngoại lệ:** xử lý lại mục đã hoàn tất, xử lý đồng thời, yêu cầu lý do từ chối/gửi lại đều chưa có chính sách (`PROPOSED`).
- **Tiêu chí nghiệm thu:** ADM-02.AC1: kết quả gắn đúng doanh nghiệp, không chỉ đổi một dòng demo; người không phải admin bị từ chối. ADM-02.AC2: tác động tới tin/NTD theo Q-02 được duyệt, không tự suy ra quy tắc mới.

### ADM-03 — Kiểm duyệt tin tuyển dụng

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` + nền dữ liệu `SOURCE` — [kiem-duyet.html](../Mockups/kiem-duyet.html), [V2](../Backend/src/main/resources/db/migration/V2__create_job_catalog.sql).
- **Mô tả:** xem tin chờ, duyệt/từ chối; hiện demo không thay cờ `published` trong MySQL.
- **Điều kiện thực hiện:** admin; tin đã được gửi duyệt; mô hình trạng thái và quan hệ với `published` chờ Q-03.
- **Luồng chính:** xem tin → quyết định → cập nhật kết quả và nhật ký; tin được phép xuất bản còn phải thỏa BR-04 mới xuất hiện công khai.
- **Ngoại lệ:** tin đã hết hạn/đang sửa hoặc admin xử lý đồng thời; gỡ tin đã duyệt, lý do từ chối và duyệt lại là `PROPOSED`, không tự thêm thành yêu cầu hiện hành.
- **Tiêu chí nghiệm thu:** ADM-03.AC1: duyệt/từ chối đúng tin và có thể đối chiếu quyết định với khả năng xuất hiện công khai. ADM-03.AC2: không sửa quy tắc đọc BR-04 hoặc công khai tin chờ bằng thao tác giả lập.

### ADM-04 — Xử lý báo cáo vi phạm

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [kiem-duyet.html](../Mockups/kiem-duyet.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** mục quản trị có “Xử lý”/“Bỏ qua” báo cáo mẫu. Chưa có luồng gửi báo cáo của người dùng hoặc nội dung xử lý thực tế.
- **Điều kiện thực hiện:** admin và báo cáo có sẵn; nguồn tạo báo cáo, bằng chứng, hành động với tin/user là `PROPOSED` tại Q-08.
- **Luồng chính:** xem báo cáo → chọn xử lý/bỏ qua → hiển thị trạng thái hoàn tất, ghi nhật ký demo.
- **Ngoại lệ:** không thể suy ra bấm “Xử lý” sẽ xóa tin/khóa user; hành động đó cần được xác nhận riêng.
- **Tiêu chí nghiệm thu:** ADM-04.AC1: lưu được quyết định và người xử lý theo quyền; không tự thực hiện chế tài chưa duyệt. ADM-04.AC2: chỉ nghiệm thu quy trình đầy đủ khi Q-08 có nguồn tiếp nhận và kết quả xử lý rõ.

### ADM-05 — Quản lý danh mục ngành nghề và kỹ năng

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [danh-muc.html](../Mockups/danh-muc.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** liệt kê, thêm, xóa ngành nghề/kỹ năng. Backend hiện dùng chuỗi trong `job_skills`, không có hai bảng danh mục độc lập.
- **Điều kiện thực hiện:** admin; tên thêm không rỗng và chưa có cùng chuỗi trong demo.
- **Luồng chính:** chọn loại → nhập tên → thêm → xem danh sách hoặc xóa mục.
- **Ngoại lệ:** tên rỗng/trùng không thêm; phân biệt hoa thường/dấu và xóa danh mục đã được dùng là `PROPOSED` tại Q-03. Không xóa chuỗi kỹ năng trong tin theo hiệu ứng ngầm.
- **Tiêu chí nghiệm thu:** ADM-05.AC1: thay đổi đúng loại danh mục, không có mục rỗng/trùng theo chính sách đã duyệt. ADM-05.AC2: liên kết danh mục mới với kỹ năng hiện có phải có phương án bảo toàn dữ liệu được duyệt.

### ADM-06 — Xem thống kê hệ thống

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [bao-cao-thong-ke.html](../Mockups/bao-cao-thong-ke.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** chỉ số người dùng/tin/ứng tuyển/doanh nghiệp và biểu đồ theo tháng; hiện toàn bộ là dữ liệu minh họa.
- **Điều kiện thực hiện:** admin; kỳ báo cáo và công thức từng chỉ số chờ Q-08.
- **Luồng chính:** mở thống kê → xem số liệu và biểu đồ theo nguồn/kỳ đã xác lập.
- **Ngoại lệ:** chưa có dữ liệu phải phân biệt với lỗi tổng hợp; không dùng số mẫu để che lỗi hoặc trạng thái rỗng.
- **Tiêu chí nghiệm thu:** ADM-06.AC1: số liệu đối chiếu được với dữ liệu và kỳ báo cáo; không dùng con số cố định. ADM-06.AC2: định nghĩa người dùng/tin/ứng tuyển được đếm và kỳ thời gian phải được duyệt, không tự đưa toàn bộ bản ghi mọi trạng thái vào số đếm.

### ADM-07 — Nhật ký hoạt động

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [nhat-ky-he-thong.html](../Mockups/nhat-ky-he-thong.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** thời gian, người thao tác và hành động; demo hiển thị tối đa 30 dòng từ state, chưa có audit log backend.
- **Điều kiện thực hiện:** admin; danh sách hành động bắt buộc, thời hạn giữ và quyền xem/xuất log chờ Q-08.
- **Luồng chính:** thao tác nghiệp vụ → ghi hoạt động → admin mở nhật ký → xem gần nhất.
- **Ngoại lệ:** log thất bại không được giả vờ đã lưu; việc có chặn thao tác khi audit lỗi là `PROPOSED`, chưa xác nhận.
- **Tiêu chí nghiệm thu:** ADM-07.AC1: dòng log truy ra người/thời điểm/hành động, không chứa mật khẩu/token/CV thô. ADM-07.AC2: giới hạn 30 dòng là giao diện demo, không tự trở thành chính sách xóa lịch sử thật.

### ADM-08 — Cấp tài khoản quản trị đầu tiên

- **Trạng thái:** `NOT_STARTED`. **Căn cứ:** `PROPOSED` — [AccountType](../Backend/src/main/java/com/jobconnect/auth/entity/AccountType.java), [V1](../Backend/src/main/resources/db/migration/V1__create_registration_tables.sql) hiện chỉ có hai vai trò.
- **Mô tả:** thiết lập admin thực sự để bảo vệ các API quản trị; không tái sử dụng đăng nhập demo hoặc cho phép đăng ký admin công khai.
- **Điều kiện thực hiện:** phương thức cấp tài khoản/quản lý bí mật và người được cấp phải được duyệt Q-02.
- **Luồng chính (`PROPOSED`):** người vận hành được phép cấp tài khoản theo quy trình duyệt → admin xác thực → truy cập chức năng quản trị theo quyền.
- **Ngoại lệ (`PROPOSED`):** cấp lặp, thiếu bí mật, mất admin cuối cùng hoặc tài khoản bị khóa; không hardcode mật khẩu hoặc seed tài khoản demo có quyền thật.
- **Tiêu chí nghiệm thu (`PROPOSED`):** ADM-08.AC1: khách/ứng viên/NTD không gọi được nghiệp vụ quản trị; đăng ký công khai vẫn không tạo ADMIN. ADM-08.AC2: quy trình cấp đầu tiên và phục hồi được kiểm chứng trước mở khu vực quản trị.

### ADM-09 — Cấu hình và giám sát AI

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [cau-hinh-ai.html](../Mockups/cau-hinh-ai.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** ngưỡng điểm đạt, trọng số kỹ năng, bật/tắt module và các số liệu yêu cầu/độ trễ/tỷ lệ lỗi/CV đã chấm; hiện chỉ lưu cấu hình trong state demo.
- **Điều kiện thực hiện:** admin; quan hệ cấu hình toàn cục với tiêu chí từng lần chấm và ý nghĩa bật/tắt cần duyệt Q-07.
- **Luồng chính:** chỉnh tham số → lưu → xem phản hồi và chỉ số; trong demo không tác động hàm chấm CV hoặc gọi AI thật.
- **Ngoại lệ:** không được coi trạng thái “Ổn định”/các chỉ số cố định là health check thật; không tự chấm lại hồ sơ cũ khi đổi cấu hình.
- **Tiêu chí nghiệm thu:** ADM-09.AC1: UI không tuyên bố cấu hình đã áp dụng khi backend chưa hỗ trợ. ADM-09.AC2 (`PROPOSED`): cấu hình có tác động đo được, chỉ số có nguồn đo và chính sách áp dụng được duyệt; không dùng state demo làm cấu hình production.

### ADM-10 — Xuất báo cáo

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — nút xuất trong [bao-cao-thong-ke.html](../Mockups/bao-cao-thong-ke.html) và xử lý toast trong [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** tải báo cáo; hiện nút chỉ thông báo “Đã xuất báo cáo (bản demo)”, chưa tạo file.
- **Điều kiện thực hiện:** admin; định dạng, trường dữ liệu, phạm vi/kỳ xuất và giới hạn khối lượng chờ Q-08 (`PROPOSED`).
- **Luồng chính:** xem báo cáo → yêu cầu xuất → kiểm tra quyền/phạm vi → tạo và nhận file khi có triển khai thật.
- **Ngoại lệ:** thiếu dữ liệu, không đủ quyền, quá giới hạn hoặc tạo file thất bại; không báo thành công nếu không có đầu ra thực.
- **Tiêu chí nghiệm thu:** ADM-10.AC1: file tải được và khớp phạm vi dữ liệu được phép, không chỉ có toast. ADM-10.AC2 (`PROPOSED`): nghiệm thu theo định dạng và trường được duyệt, chưa tự chọn CSV/XLSX/PDF.

## 7. Nghiệp vụ AI phân tích và lọc CV

AI hiện tại là mô phỏng có công thức, không phải dịch vụ đọc CV/LLM. Các mục AI-CV-01 đến 04 mô tả thao tác đã có trong Mockups; AI-CV-05 là đề xuất tích hợp thật. Không mặc định chọn nhà cung cấp, model, SDK, hàng đợi hoặc schema kết quả từ tên “AI”.

### AI-CV-01 — Thiết lập tiêu chí sàng lọc

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [loc-cv-bang-ai.html](../Mockups/loc-cv-bang-ai.html), [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** chọn tin, kỹ năng, kinh nghiệm tối thiểu, trọng số kỹ năng/kinh nghiệm và ngưỡng điểm hiển thị.
- **Điều kiện thực hiện:** NTD; danh sách tin/hồ sơ hiện là dữ liệu mẫu. Demo cho kinh nghiệm 0–8 năm, trọng số kỹ năng 10–90% bước 10, ngưỡng hiển thị 0–90 bước 10.
- **Luồng chính:** chọn tin → lấy kỹ năng/kinh nghiệm mẫu của tin → chỉnh tiêu chí → bấm chấm điểm; có nút thêm hồ sơ mẫu từ RES, không upload PDF/DOCX thật.
- **Ngoại lệ:** hết hồ sơ mẫu không thêm được; rỗng kỹ năng không bị demo chặn. Quy tắc validation cho bộ tiêu chí thật phải duyệt Q-07, không dùng range UI làm kiểm soát backend duy nhất.
- **Tiêu chí nghiệm thu:** AI-CV-01.AC1: tiêu chí đang hiển thị đúng giá trị dùng tính điểm demo; thay vị trí cập nhật kỹ năng/kinh nghiệm. AI-CV-01.AC2: thêm hồ sơ mẫu được ghi rõ demo, không báo đã đọc một file CV thật.

### AI-CV-02 — Chấm điểm và lọc hồ sơ mô phỏng

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — `score`, `results`, `runAI` trong [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** tính điểm từ tỷ lệ kỹ năng trùng và mức đáp ứng kinh nghiệm; lọc theo ngưỡng, xếp giảm dần. Không phân tích ngữ nghĩa hoặc trích xuất file.
- **Điều kiện thực hiện:** có danh sách C và tiêu chí AI-CV-01.
- **Luồng chính:** bấm chấm → hiển thị đang xử lý giả lập khoảng 1,3 giây → tính điểm theo BR-D01 → giữ hồ sơ đạt ngưỡng → hiển thị danh sách.
- **Ngoại lệ:** không hồ sơ đạt ngưỡng hiển thị rỗng; rỗng kỹ năng/kinh nghiệm 0 xử lý theo công thức demo. Mô phỏng không có lỗi/timeout AI thật để chứng minh khả năng phục hồi.
- **Tiêu chí nghiệm thu:** AI-CV-02.AC1: cùng dữ liệu/tiêu chí cho cùng điểm theo công thức, đúng ngưỡng và thứ tự. AI-CV-02.AC2: không gắn trạng thái IMPLEMENTED cho phân tích CV thật chỉ vì timer hoàn tất; chọn mô hình chấm thật là Q-07.

### AI-CV-03 — Giải thích kết quả và hỗ trợ quyết định

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — `resRow`, `verdict` trong [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** điểm, nhãn phù hợp, kỹ năng đáp ứng/còn thiếu, so sánh kinh nghiệm, học vấn và thông tin hồ sơ; cung cấp nút shortlist/mời/loại ở EMP-04.
- **Điều kiện thực hiện:** đã chấm; người dùng được phép xem hồ sơ khi có backend thật.
- **Luồng chính:** mở một kết quả → xem lý do → NTD quyết định bằng thao tác riêng → hiển thị nhãn quyết định.
- **Ngoại lệ:** thiếu kỹ năng/học vấn phải phân biệt với dữ liệu không được cung cấp; quy tắc thiếu dữ liệu của AI thật là `PROPOSED`, chưa dùng nhận xét mẫu làm sự thật.
- **Tiêu chí nghiệm thu:** AI-CV-03.AC1: kỹ năng đáp ứng/còn thiếu và kinh nghiệm khớp dữ liệu đầu vào; nhãn demo theo BR-D01. AI-CV-03.AC2: điểm thấp không tự kích hoạt nút loại hoặc tự gửi lời mời.

### AI-CV-04 — Hỏi trợ lý về kết quả sàng lọc

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — `reply`, giao diện screening chat và JobBot trong [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** các câu “Top 3”, “Ai thiếu Docker”, “Tóm tắt”; phản hồi đang là nhánh điều kiện trên dữ liệu mẫu, không phải hội thoại LLM.
- **Điều kiện thực hiện:** NTD; demo yêu cầu chấm trước để trả lời theo kết quả.
- **Luồng chính:** bấm câu gợi ý/nhập câu → thêm tin nhắn → trả phản hồi theo nhánh → xem lịch sử trong phiên demo.
- **Ngoại lệ:** chưa chấm nhắc chấm trước; câu không nhận diện được hướng dẫn câu được hỗ trợ. Truy vấn “ai thiếu kỹ năng” hiện xét cả C, không chỉ danh sách qua ngưỡng; không tự đổi phạm vi này khi mô tả hiện trạng.
- **Tiêu chí nghiệm thu:** AI-CV-04.AC1: top 3/tóm tắt phản ánh kết quả demo; câu không hiểu không bịa hồ sơ. AI-CV-04.AC2 (`PROPOSED`): khi tích hợp thật, chốt phạm vi hồ sơ và quyền chat tại Q-07, không cho NTD hỏi CV ngoài quyền.

### AI-CV-05 — Phân tích CV bằng dịch vụ AI thật

- **Trạng thái:** `NOT_STARTED`. **Căn cứ:** `PROPOSED` — mục tiêu AI của dự án và khoảng trống trong báo cáo; [pom.xml](../Backend/pom.xml) chưa có pipeline/parser/AI client.
- **Mô tả (`PROPOSED`):** trích xuất thông tin CV hợp lệ, so với tin/tiêu chí, lưu điểm và lý do có thể đối chiếu; không thay cơ chế demo mà chưa duyệt cách chấm.
- **Điều kiện thực hiện (`PROPOSED`):** có CV/tin hợp lệ và quyền xử lý; thống nhất mô hình chấm, nhà cung cấp, dữ liệu được gửi, sự đồng ý của ứng viên, quota và chi phí tại Q-04/07.
- **Luồng chính (`PROPOSED`):** tiếp nhận yêu cầu hợp lệ → ghi nhận đang phân tích → đọc/làm sạch và giới hạn nội dung → xử lý AI phía backend → kiểm tra cấu trúc/giới hạn kết quả → lưu kết quả hoặc lỗi → NTD xem lý do. Đề xuất chạy nền, không chặn lưu đơn ứng tuyển.
- **Ngoại lệ (`PROPOSED`):** CV hỏng/scan không đọc được, dịch vụ lỗi/timeout, kết quả không hợp lệ, vượt hạn mức hoặc nội dung CV chứa chỉ thị độc hại; có trạng thái lỗi rõ, không tự gán điểm 0 hoặc làm mất đơn.
- **Tiêu chí nghiệm thu (`PROPOSED`):** AI-CV-05.AC1: xử lý mẫu CV được duyệt, không bịa kỹ năng/kinh nghiệm; đầu ra vượt miền giá trị bị từ chối. AI-CV-05.AC2: có ca timeout, output sai và prompt injection; retry hữu hạn theo cấu hình được duyệt, không phát sinh quyết định loại tự động. Chất lượng chỉ nghiệm thu sau khi có bộ mẫu/nhãn và ngưỡng Q-07.

## 8. Nghiệp vụ trợ lý AI tìm kiếm việc làm

### AI-JOB-01 — Gợi ý việc theo hồ sơ

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — [goi-y-viec-lam.html](../Mockups/goi-y-viec-lam.html), `mySk`, `mt`, `V.ai` trong [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** so khớp kỹ năng hồ sơ với tin mẫu, xếp hạng và hiển thị tối đa bốn gợi ý cùng phần trăm phù hợp.
- **Điều kiện thực hiện:** ứng viên có hồ sơ demo và danh sách J; chưa có API gợi ý cá nhân hóa thật.
- **Luồng chính:** đọc kỹ năng → tính tỷ lệ trùng trên số kỹ năng tin theo BR-D02 → xếp giảm dần → hiển thị kỹ năng khớp và link chi tiết.
- **Ngoại lệ:** hồ sơ chưa có kỹ năng nhắc cập nhật; dữ liệu tin thiếu kỹ năng chưa có quy tắc thật. Không lấy hình “98%” trên trang auth làm kết quả gợi ý.
- **Tiêu chí nghiệm thu:** AI-JOB-01.AC1: điểm demo truy ra phép tính, thay kỹ năng làm thay gợi ý tương ứng. AI-JOB-01.AC2: dữ liệu thật chưa có thì không chèn J mẫu vào frontend; thuật toán gợi ý thật chờ Q-07.

### AI-JOB-02 — Hội thoại tư vấn ứng viên và JobBot

- **Trạng thái:** `PARTIAL`. **Căn cứ:** `MOCKUP` — `reply2`, `breply`, JobBot trong [mockups.js](../Mockups/assets/mockups.js).
- **Mô tả:** hỏi việc phù hợp, việc lương cao và kỹ năng nên học; có chat trong trang gợi ý và widget nổi kéo thả. Khách được hướng dẫn đăng nhập/demo.
- **Điều kiện thực hiện:** demo xác định vai trò; gợi ý cá nhân hóa dùng kỹ năng ứng viên, không thực sự hiểu mọi câu hỏi tự do.
- **Luồng chính:** mở chat → chọn gợi ý/nhập câu → phản hồi theo dữ liệu mẫu → mở tin liên quan hoặc cập nhật hồ sơ.
- **Ngoại lệ:** câu ngoài các nhánh hiện có có thể rơi về gợi ý mặc định; không tuyên bố đây là khả năng hiểu ngôn ngữ của AI thật. Chat NTD thuộc AI-CV-04, không dùng lẫn dữ liệu ứng viên.
- **Tiêu chí nghiệm thu:** AI-JOB-02.AC1: câu trả lời phù hợp dữ liệu mẫu và được render như văn bản; widget hỗ trợ mở bằng bàn phím. AI-JOB-02.AC2: không xem state/lịch sử demo là dữ liệu chat backend đã được lưu.

### AI-JOB-03 — Trợ lý tìm việc trên dữ liệu thật

- **Trạng thái:** `NOT_STARTED`. **Căn cứ:** `PROPOSED` — mục tiêu dự án; có [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java) để đọc tin nhưng chưa có AI/chat backend.
- **Mô tả (`PROPOSED`):** hội thoại tiếng Việt, tìm/gợi ý tin có thật bằng dữ liệu công khai; không bịa công ty, mức lương hoặc link. Có thể dùng lại điều kiện đọc tin hiện tại, chưa quyết định tool calling hay cơ chế tích hợp.
- **Điều kiện thực hiện (`PROPOSED`):** chốt đối tượng được dùng (khách hay chỉ ứng viên), lịch sử chat, quota, model và phạm vi tư vấn tại Q-07.
- **Luồng chính (`PROPOSED`):** nhận câu hỏi → xác định tiêu chí → truy vấn danh mục thật → tạo câu trả lời kèm ID/link kiểm chứng được → lưu lịch sử nếu chính sách cho phép.
- **Ngoại lệ (`PROPOSED`):** không tìm thấy tin, tin hết hạn trước khi mở, lỗi model/API, quá hạn mức, câu ngoài phạm vi hoặc yêu cầu dữ liệu riêng tư; báo rõ giới hạn, không dùng tin mẫu thay thế.
- **Tiêu chí nghiệm thu (`PROPOSED`):** AI-JOB-03.AC1: mọi tin được giới thiệu truy ra nguồn và thỏa BR-04 tại lúc truy vấn; không bịa thông tin khi dữ liệu rỗng. AI-JOB-03.AC2: công cụ/AI không đọc CV/chat của người khác, không sửa tin hoặc quyền tài khoản; kiểm thử prompt injection, timeout và vượt quota sau khi Q-07 được duyệt.

## 9. Business Rules

### 9.1. Quy tắc hiện hành phải bảo toàn (`SOURCE`)

| Mã | Quy tắc | Nguồn |
| --- | --- | --- |
| BR-01 | Họ tên bắt buộc, trim, tối đa 150 ký tự; email bắt buộc, trim/lowercase khi lưu và duy nhất, tối đa 254 ký tự. Chỉ đăng ký `candidate` hoặc `employer`; không nhận `confirmPassword` từ frontend vào payload. | [RegistrationRequest](../Backend/src/main/java/com/jobconnect/auth/dto/RegistrationRequest.java), [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [registration.js](../Frontend/src/registration.js) |
| BR-02 | Mật khẩu 6–1024 ký tự, không chỉ khoảng trắng; giữ khoảng trắng có ý nghĩa, không trim mật khẩu; lưu PBKDF2 có salt. Không tự nâng/giảm độ dài tối thiểu vì yêu cầu mới chưa duyệt. | [RegistrationRequest](../Backend/src/main/java/com/jobconnect/auth/dto/RegistrationRequest.java), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java) |
| BR-03 | Tài khoản mới pending; token email 32 byte ngẫu nhiên, lưu SHA-256, mặc định 24h, dùng một lần. Chỉ ACTIVE đăng nhập; không tự login sau đăng ký/xác thực. Login kiểm tra mật khẩu rồi trạng thái rồi vai trò. `LoginRequest` còn nhận chuỗi admin nhưng role thật không tồn tại; không diễn giải thành hỗ trợ admin. | [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [VerificationTokenService](../Backend/src/main/java/com/jobconnect/auth/service/VerificationTokenService.java), [LoginService](../Backend/src/main/java/com/jobconnect/auth/service/LoginService.java), [LoginRequest](../Backend/src/main/java/com/jobconnect/auth/dto/LoginRequest.java) |
| BR-04 | Tin công khai phải `published=true` và `expires_at` NULL hoặc lớn hơn thời gian hiện tại; bằng thời điểm hiện tại là hết hạn. Công ty chỉ xuất hiện trong danh sách đang tuyển khi có tin như vậy. Trạng thái “đã duyệt” chưa được lưu, không thay thế điều kiện này bằng suy đoán. | [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [CompanyRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/CompanyRepository.java) |
| BR-05 | Từ khóa trim tối đa 200, địa điểm trim tối đa 100; company ID dương; page 0–10000; size 1–20, mặc định 6. Từ khóa tìm trong chức danh/công ty/kỹ năng, không phải mô tả. Ký tự LIKE được escape; địa điểm/công ty là điều kiện kết hợp. | [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [JobCatalogController](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java) |
| BR-06 | Kinh nghiệm junior <2, mid 2–3, senior ≥4 năm. Sort chỉ `newest` hoặc `salary`; salary giảm dần theo min, thiếu min dùng max, thiếu cả hai ở cuối; hòa theo ngày tạo rồi ID giảm dần. Không có relevance AI thật. | [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java) |
| BR-07 | Lương VND/tháng, hai đầu nullable, không âm, max ≥ min khi có cả hai; kinh nghiệm không âm. Kỹ năng là danh sách chuỗi có thứ tự. Nhóm Java/React/DevOps/Spring Boot ở home là lối tắt cố định, không phải danh mục quản trị động. | [V2](../Backend/src/main/resources/db/migration/V2__create_job_catalog.sql), [Backend README](../Backend/README.md), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java) |
| BR-08 | Chỉ CANDIDATE ACTIVE lưu việc; backend lấy người dùng từ phiên. Unique user/job; save lặp không trùng; bỏ lưu chỉ tác động bản ghi của mình. GET saved trả cả ID đã lưu, chưa loại ID tin hết hạn; lưu mới phải kiểm tra tin còn tuyển. | [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java) |
| BR-09 | Phiên Redis, cookie HttpOnly/SameSite=Lax, timeout mặc định 30 phút không hoạt động; login đổi session ID và xóa CSRF cũ. Thao tác ghi có CSRF; logout bằng POST; không dùng JWT. | [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [application.yml](../Backend/src/main/resources/application.yml) |
| BR-10 | Đăng ký trùng email kể cả đồng thời trả 409; SMTP lỗi rollback user/token. SMTP đã gửi nhưng commit DB lỗi vẫn là khoảng trống hiện tại, chưa có retry/outbox. Không coi thư đã gửi là bằng chứng tài khoản đã commit. | [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [Backend README](../Backend/README.md) |
| BR-11 | Danh sách trống và lỗi dịch vụ là hai trạng thái khác nhau; không dùng dữ liệu mẫu thay phản hồi lỗi/rỗng. Lỗi API có `code`, `message`, `fieldErrors`; không trả chi tiết nội bộ hoặc credentials. | [ApiError](../Backend/src/main/java/com/jobconnect/common/ApiError.java), [ApiExceptionHandler](../Backend/src/main/java/com/jobconnect/common/ApiExceptionHandler.java), [auth-api.js](../Frontend/src/auth-api.js), [Home](../Frontend/src/components/Home.jsx) |

### 9.2. Quy tắc chỉ tồn tại trong demo (`MOCKUP`)

| Mã | Hành vi đã xác minh; chưa phải chính sách production |
| --- | --- |
| BR-D01 | Điểm CV = round(100 × [w × tỷ lệ kỹ năng trùng + (1−w) × min(1, năm ứng viên/max(1, năm yêu cầu))]); w = trọng số/100; không chọn kỹ năng thì tỷ lệ kỹ năng là 1. So kỹ năng bằng chuỗi đúng hoa/thường. Nhãn ≥80 “Rất phù hợp”, ≥60 “Phù hợp”, ≥40 “Cân nhắc”, thấp hơn “Chưa phù hợp”. Ngưỡng lọc không phải ngưỡng tự động loại. |
| BR-D02 | Gợi ý việc: round(100 × số kỹ năng của tin trùng kỹ năng ứng viên / số kỹ năng của tin), so không phân biệt hoa/thường. Hồ sơ giả lập và danh sách J không đại diện dữ liệu thật. Chưa có chính sách tin không có kỹ năng. |
| BR-D03 | Xóa CV mặc định tự chọn CV đầu còn lại; CV mẫu chỉ gồm tên và cờ mặc định. “Đã nộp”, shortlist/mời/loại và lời mời phỏng vấn là các phần state riêng; chưa là một state machine thống nhất. |
| BR-D04 | Demo lịch chặn trùng chính xác cùng datetime trong toàn bộ danh sách lịch chưa hủy. Không có thời lượng/phạm vi công ty/múi giờ; không tự suy ra quy tắc chống chồng lịch thật. |
| BR-D05 | Cấu hình admin AI dùng `S.ai`, tiêu chí screening dùng `S.cr`; lưu cấu hình admin không tự cập nhật hàm score. Bật/tắt demo không thực sự tắt mô-đun. Không lấy hai bộ tham số làm cơ chế precedence đã được xác nhận. |

Nguồn cho BR-D01 đến BR-D05: [mockups.js](../Mockups/assets/mockups.js), [mockups-pages.js](../Mockups/assets/mockups-pages.js).

### 9.3. Chính sách mới cần duyệt (`PROPOSED`)

- **BR-P01 — Sở hữu dữ liệu mới:** ứng viên quản lý hồ sơ/CV/đơn của mình; NTD chỉ đọc CV/đơn gắn tin thuộc quyền của mình; admin không mặc nhiên đọc nội dung CV/chat. Ma trận truy cập cụ thể và trường hợp ngoại lệ chờ Q-02/05/07. Không thay quyền bookmark đã có.
- **BR-P02 — Tính nhất quán ứng tuyển:** định danh ứng viên thay cho tên; lưu đơn và liên kết CV an toàn; chống nộp trùng theo chính sách Q-05; lỗi AI không làm mất đơn. Chưa tự ấn định một đơn vĩnh viễn cho một user/tin hoặc cho phép ứng tuyển lại.
- **BR-P03 — Trách nhiệm AI:** AI chỉ gợi ý/giải thích, không tự loại hoặc tự gửi lời mời. Bảo vệ khỏi chỉ thị trong CV/chat; không suy diễn thuộc tính nhạy cảm. Dữ liệu được gửi ra ngoài, sự đồng ý, lưu giữ/xóa và cách đánh giá công bằng phải được duyệt trước tích hợp.
- **BR-P04 — Truy xuất nguồn gợi ý:** trợ lý chỉ giới thiệu tin thật còn công khai, không bịa dữ liệu khi thiếu; công cụ tìm việc chỉ đọc danh mục công khai, không sửa dữ liệu hoặc mở quyền truy cập.

Các BR-P là đề xuất từ khoảng trống của báo cáo, không phải hành vi đã có trong source hoặc đã được phê duyệt chỉ vì xuất hiện trong tài liệu này.

## 10. Yêu cầu phi chức năng và bảo mật

Các yêu cầu bảo toàn của [AGENTS.md](../AGENTS.md) có hiệu lực. Mục có nhãn `PROPOSED` là bổ sung/chỉ tiêu mới cần duyệt. Trạng thái dưới đây đánh giá riêng từng thuộc tính, không thay trạng thái chức năng.

| Mã | Trạng thái và căn cứ | Yêu cầu, ngoại lệ quan trọng và tiêu chí nghiệm thu |
| --- | --- | --- |
| NFR-01 | `IMPLEMENTED` / `SOURCE` | Giữ controller/service/repository và DTO; cấu hình bí mật qua môi trường; không thay stack hoặc hợp đồng API hiện tại. AC: API mục 2.4 vẫn tương thích sau mỗi thay đổi. [AGENTS](../AGENTS.md), [pom](../Backend/pom.xml), [Next config](../Frontend/next.config.mjs). |
| NFR-02 | `IMPLEMENTED` / `SOURCE` | Password hash, token hash, CSRF, đổi session ID, cookie HttpOnly/SameSite và kiểm tra quyền bookmark. AC: từ chối CSRF/role/sở hữu sai; response/Redis Authentication không giữ credentials; không đưa bí mật vào browser storage. [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [auth tests](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java). |
| NFR-03 | `PARTIAL` / `SOURCE` | Validate dữ liệu ở trust boundary, phản hồi lỗi chung, chống SQL injection/XSS. API hiện có đã có validation/query tham số/React render text; module mới chưa có. AC: dữ liệu sai không gây ghi dữ liệu trái phép hoặc trả thông tin nội bộ; kiểm tra cả payload trực tiếp, không chỉ form UI. [DTO auth](../Backend/src/main/java/com/jobconnect/auth/dto), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [ApiExceptionHandler](../Backend/src/main/java/com/jobconnect/common/ApiExceptionHandler.java). |
| NFR-04 | `PARTIAL` / `SOURCE` | Migration Flyway, FK/unique/check, transaction và bảo toàn dữ liệu; không sửa schema phá hủy hoặc xóa dữ liệu tùy ý. AC: đăng ký đồng thời/email token một lần/bookmark lặp đúng; migration tiếp theo có kiểm tra nâng cấp và giải thích tác động, không dùng ddl-auto update. [migration](../Backend/src/main/resources/db/migration), [backend tests](../Backend/tests/java/com/jobconnect). |
| NFR-05 | `NOT_STARTED` / `PROPOSED` | Giới hạn lạm dụng login/đăng ký/gửi thư/AI. AC: có ngưỡng, phạm vi tính, cách khôi phục, trường hợp đồng thời và phản hồi lỗi được duyệt Q-09; không tự chọn số lượt hoặc coi khóa vĩnh viễn là mặc định. [giới hạn hiện tại](../Backend/README.md). |
| NFR-06 | `PARTIAL` / `SOURCE` | Local dùng HTTP loopback/Mailpit; production cần HTTPS, secure cookie và SMTP thực, bí mật không ở frontend. AC: kiểm tra cookie Secure, session và link email qua domain triển khai; không đưa cấu hình local ra Internet nguyên trạng. [application.yml](../Backend/src/main/resources/application.yml), [compose.yml](../Backend/compose.yml), [Backend README](../Backend/README.md). |
| NFR-07 | `NEEDS_VERIFICATION` / `SOURCE`; ngưỡng mới `PROPOSED` | Có label, focus lỗi, skip link, native dialog và CSS responsive; chưa audit trình duyệt/screen reader. AC: thao tác form/dialog/bộ lọc bằng bàn phím, lỗi đọc được, không che nội dung trên viewport được duyệt. Mục tiêu WCAG 2.2 AA và danh sách browser/viewport cần duyệt Q-09. [RegisterForm](../Frontend/src/components/RegisterForm.jsx), [dialog](../Frontend/src/components/JobDetailDialog.jsx), [CSS](../Frontend/src/styles.css). |
| NFR-08 | `NEEDS_VERIFICATION` / `SOURCE`; SLO `PROPOSED` | API giới hạn size, có EntityGraph/batch load nhưng tìm kiếm contains và nhiều count chưa benchmark. AC: đo độ trễ/phân vị với bộ dữ liệu và số người dùng đồng thời được duyệt; chưa ấn định 500ms, uptime hoặc số user. Không tự thêm search engine/cache. [JobPostingRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/JobPostingRepository.java), [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java). |
| NFR-09 | `NOT_STARTED` / `PROPOSED` | Bảo vệ file/CV/chat: kiểm tra nội dung/MIME/kích thước, phân quyền tải, lưu giữ/xóa, sự đồng ý dùng AI và dữ liệu gửi nhà cung cấp. AC: file không hợp lệ/ngoài quyền bị từ chối; kiểm thử xóa và truy cập theo chính sách Q-04/07/09; không đặt CV public chỉ vì RustFS chạy. |
| NFR-10 | `PARTIAL` / `SOURCE`; mở rộng `PROPOSED` | Có thông báo lỗi/tải/rỗng/thử lại, rollback SMTP lỗi; log bất ngờ mới ghi loại exception, chưa có audit backend hoặc phục hồi SMTP-commit. AC: lỗi hạ tầng không biến thành danh sách rỗng/thành công giả; khi triển khai mở rộng, có chẩn đoán không chứa secret/PII, backup/restore và cảnh báo theo Q-08/09. [handler](../Backend/src/main/java/com/jobconnect/common/ApiExceptionHandler.java), [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [Home](../Frontend/src/components/Home.jsx). |
| NFR-11 | `PARTIAL` / `SOURCE` | Có test Node và Spring/Testcontainers, chưa có bằng chứng browser E2E/AI thật. AC: chạy kiểm thử liên quan, báo đúng kết quả và giới hạn; không bỏ test/validation để đạt build. CI/coverage threshold mới là `PROPOSED`, không tự thêm ngưỡng. [Frontend tests](../Frontend/tests), [Backend tests](../Backend/tests/java), [AGENTS](../AGENTS.md). |

## 11. Acceptance Criteria và phương pháp nghiệm thu

### 11.1. Quy tắc nghiệm thu từng chức năng

AC chi tiết đã đặt ngay dưới từng ID ở mục 3–8; các hậu tố `.AC1`, `.AC2` dùng để truy vết tới test/kết quả nghiệm thu. Không đánh dấu hoàn thành chỉ bằng ảnh Mockups hoặc happy path. Với yêu cầu `PROPOSED`, duyệt nghiệp vụ là điều kiện trước khi viết test kỳ vọng/triển khai.

| Nhóm ID | Kịch bản cần xác minh khi nghiệm thu | Bằng chứng hiện có |
| --- | --- | --- |
| AUTH-01 đến AUTH-05 | Thành công, sai dữ liệu, email trùng/đồng thời, token sai/hết hạn/dùng lại, sai mật khẩu/vai trò, pending, thiếu/sai CSRF, đổi session ID, reload, logout | Hai phía có code; [auth frontend tests](../Frontend/tests/auth-api.test.mjs), [RegistrationApiTest](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java). Chưa xác minh runtime trong lần soạn spec. |
| PUB-01; CAND-01 đến CAND-03 | DB mới rỗng, lỗi hạ tầng, tin nháp/hết hạn, biên kinh nghiệm, salary NULL/0/range, literal wildcard, phân trang, URL, bookmark lặp và hai user khác nhau | [jobs-api tests](../Frontend/tests/jobs-api.test.mjs), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java); cần browser integration cho toàn luồng. |
| AUTH-06; CAND-04 đến CAND-09; EMP-01 đến EMP-06 | Lưu/đọc lại dữ liệu thật, đúng quyền/sở hữu, rỗng/lỗi; CV mặc định/xóa, đơn trùng, trạng thái và lịch phản hồi/hủy theo chính sách đã duyệt | Mockups và phần nền entity/API đã ghi từng mục; chưa có bằng chứng luồng hoàn chỉnh. EMP-03 và phần mở rộng khác là PROPOSED. |
| ADM-01 đến ADM-10 | Từ chối khách/ứng viên/NTD, đúng đối tượng kiểm duyệt, quyền admin, audit, thống kê có nguồn và file xuất thật | Demo; chưa có role/API quản trị. ADM-08 là PROPOSED. |
| AI-CV-01 đến AI-CV-04; AI-JOB-01/02 | Phép tính demo, đổi tiêu chí/kỹ năng, rỗng kết quả, chưa chấm, câu hỏi không hiểu, quyết định thủ công và vai trò chat | Công thức/nhánh trong Mockups; chưa có test dịch vụ AI thật. |
| AI-CV-05; AI-JOB-03; AUTH-07 phần OAuth; AUTH-08/09 | Quyền truy cập, dữ liệu thật, lỗi dịch vụ, timeout, replay/callback sai, hạn mức và chất lượng theo bộ mẫu được duyệt | PROPOSED; chưa có triển khai để nghiệm thu. |

### 11.2. Kiểm tra giao diện và dữ liệu

- Dùng Mockups làm nguồn màn hình/thao tác, đồng thời bảo toàn giao diện thật đã được xây. Khác biệt chủ ý: chi tiết dạng dialog; hai vai trò login thật; auth có minh họa khác; kết quả từ API và sort mới nhất. Thay layout, thêm bản đồ hoặc route chi tiết mới cần yêu cầu được duyệt, không coi là sửa lỗi tự động.
- Thử trạng thái đang tải, rỗng, lỗi và thử lại; reload/đổi tài khoản không lộ dữ liệu trước; kiểm tra bàn phím trên viewport được duyệt.
- Fixture chỉ ở môi trường kiểm thử; không đưa dữ liệu J/C/demo vào database hoặc response sản phẩm để che trạng thái rỗng. Đối chiếu số liệu báo cáo với nguồn thật.
- Liên kết email, cookie và proxy phải kiểm thử cùng host/domain. Không dùng việc fetch giả lập thành công để kết luận SMTP/Redis/MySQL hoạt động.

Nguồn: [Frontend README](../Frontend/README.md), [Home](../Frontend/src/components/Home.jsx), [App](../Frontend/src/App.jsx), [Mockups auth](../Mockups/assets/mockups.js), [next.config.mjs](../Frontend/next.config.mjs).

### 11.3. Công cụ và ranh giới kiểm chứng

Các lệnh dưới đây là hướng dẫn cho lần nghiệm thu được cho phép, không phải lệnh đã chạy trong tác vụ tạo file này:

| Mục đích | Thư mục và lệnh | Điều kiện/tác động |
| --- | --- | --- |
| Test frontend | `Frontend`: `npm test` | Dependency đã được cài; HTTP dùng mock trong test. |
| Build frontend | `Frontend`: `npm run build` | Ghi `.next`; không chứng minh backend chạy. |
| Chạy frontend dev | `Frontend`: `npm run dev` | Cần backend/proxy đúng cấu hình để thử tích hợp. |
| Test backend | `Backend`: `mvn test` | Cần Java 21, Maven, Docker; tạo container và ghi DB thử nghiệm riêng. |
| Package backend | `Backend`: `mvn package` | Có thể chạy test/ghi target; không chạy trên dữ liệu thật để thử phá hủy. |
| Xem Mockups | Gốc repo: `python3 -m http.server 5500 --bind 127.0.0.1 --directory Mockups` | Chỉ là demo, không nghiệm thu nghiệp vụ backend. |

Không có script lint được khai báo trong package.json; không bịa lệnh lint. Tuân thủ [AGENTS](../AGENTS.md): luôn validate/giữ lỗi và dữ liệu; hỏi trước với phá hủy dữ liệu, thay kiến trúc/auth, core dependency, production config hoặc API breaking; không commit secrets, tự xóa chức năng hoặc làm yếu test. Quy ước code tiếp tục dùng Java/JSX hiện có, chẳng hạn method `save(String email, Long jobId)` và DTO record hiện tại, không ép thêm mapper/framework chỉ vì tài liệu.

### 11.4. Các quyết định còn mở

Tất cả lựa chọn mới dưới đây là `PROPOSED`; tài liệu không chọn mặc định ngầm. Khi xác nhận, cập nhật đúng ID/rule/AC, giữ phần hiện trạng và không xem việc duyệt báo cáo phân tích là duyệt các lựa chọn này.

| Mã | Cần xác nhận | Ảnh hưởng |
| --- | --- | --- |
| Q-01 | OAuth liên kết email/role; token và hạn mức phục hồi; chính sách phiên sau đổi/đặt lại mật khẩu | AUTH-06/07/08/09 |
| Q-02 | Cách cấp admin, bảo vệ admin cuối, hiệu lực khóa/đổi role với phiên; quan hệ tài khoản–công ty; điều kiện duyệt NTD và quyền đọc dữ liệu riêng | EMP-01/02, ADM-01/02/08, BR-P01 |
| Q-03 | Các trường/giới hạn hồ sơ và tin, đồng bộ tên tài khoản; xung đột tiêu đề 150 ở demo và 200 trong entity, lương bắt buộc demo nhưng nullable trong DB; workflow duyệt/sửa/đóng; danh mục đang được dùng; tin lưu đã ẩn/hết hạn | CAND-04/05, EMP-01/02/03, ADM-03/05 |
| Q-04 | Định dạng thực sự được nhận/đọc, kích thước/số CV, lưu trữ, xóa CV đã nộp và phiên bản CV gắn đơn; có cần OCR hay không | CAND-06, AI-CV-05, NFR-09 |
| Q-05 | Điều kiện nộp đơn, chọn CV, chống trùng/ứng tuyển lại/rút đơn, trạng thái và chuyển trạng thái; quyền đọc CV của NTD; liên hệ giữa đánh dấu mời và tạo lịch | CAND-07/08, EMP-04, BR-P01/02 |
| Q-06 | Múi giờ, thời lượng, phạm vi trùng lịch, ngày quá khứ và xử lý đồng thời hủy/phản hồi; có gửi thông báo thật hay không | CAND-09, EMP-05 |
| Q-07 | Công thức demo hay mô hình AI thật, provider/model, schema/độ chính xác, dữ liệu thiếu, bộ mẫu/nhãn, quota/timeout/retry/chi phí, chấm lại, consent và dữ liệu gửi ngoài; ưu tiên tham số global/từng lần; quyền/lịch sử/phạm vi chatbot | AI-CV-01 đến AI-CV-05, AI-JOB-01 đến AI-JOB-03, ADM-09, BR-P03/04 |
| Q-08 | Nguồn báo cáo vi phạm và chế tài; kỳ/công thức thống kê, thời gian tiết kiệm, file export; hành động audit bắt buộc, retention và lỗi ghi audit | EMP-06, ADM-04/06/07/09/10 |
| Q-09 | Tải dự kiến, ngưỡng rate limit/SLO, browser/viewport, WCAG, triển khai, SMTP, backup/restore, cảnh báo, retention/xóa dữ liệu và ngưỡng kiểm thử | NFR-05 đến NFR-11 |
| Q-10 | Ranh giới MVP, thứ tự các nhóm còn thiếu và các mục chuyển giai đoạn nâng cao | Mục 12 |

## 12. Phạm vi MVP và các tính năng nâng cao

### 12.1. Baseline đã tồn tại

Giữ toàn bộ AUTH-01 đến AUTH-05, PUB-01, CAND-01 đến CAND-03 và các rule `SOURCE`. Đây là nền xác thực/đọc tin/bookmark đã có API, chưa phải MVP tuyển dụng AI hoàn chỉnh. Giữ cả UI Google thông báo chưa hỗ trợ; không gọi đây là OAuth thật. Không được xóa các màn hình Mockups hoặc chức năng hiện có vì chúng chưa nằm trong đề xuất MVP.

### 12.2. MVP tuyển dụng tích hợp AI — `PROPOSED`

Phân kỳ dưới đây là đề xuất từ thứ tự trong báo cáo, chờ Q-10. Đưa một ID vào MVP không tự duyệt các chính sách còn mở hoặc cho phép triển khai schema/API mới.

| Thứ tự đề xuất | Phạm vi theo ID | Điều kiện hoàn thành |
| --- | --- | --- |
| 1 | Giữ baseline; AUTH-06/08/09, NFR-05/06 | Phục hồi tài khoản được duyệt; bảo vệ auth và cấu hình môi trường kiểm chứng được. |
| 2 | EMP-01/02/03, ADM-08 và phần tối thiểu ADM-01/02/03/07 | Có quyền sở hữu, admin thật và vòng đời tin/duyệt được chốt; NTD tạo dữ liệu thật, chỉ tin hợp lệ công khai. |
| 3 | CAND-04/05/06 | Hồ sơ/CV/việc đã lưu sử dụng dữ liệu thật, quyền tải/xóa và dữ liệu liên quan được kiểm tra. |
| 4 | CAND-07/08, EMP-04 | Nộp CV vào tin và quản lý đơn xuyên suốt; quyết định sàng lọc thuộc NTD; quyền sở hữu và chống trùng theo quy tắc được duyệt. |
| 5 | AI-CV-01/02/03 và AI-CV-05, cấu hình/giám sát tối thiểu ADM-09 | Thay mô phỏng bằng cơ chế phân tích được duyệt; kết quả có lý do, xử lý được lỗi và đạt bộ mẫu nghiệm thu. |
| 6 | AI-JOB-01/02/03 | Trợ lý/gợi ý dùng tin thật, phạm vi dữ liệu, hạn mức, lỗi và nguồn gợi ý kiểm chứng được. |

Đề xuất lùi lịch phỏng vấn, báo cáo nâng cao và OAuth khỏi MVP không phải hủy nghiệp vụ trong Mockups. Nếu lịch là điều kiện bắt buộc của MVP, phải cập nhật Q-10 trước khi chốt kế hoạch thực hiện.

### 12.3. Giai đoạn nâng cao — `PROPOSED`

Các chức năng vẫn giữ mô tả/AC ở mục 3–8; chỉ đề xuất thứ tự sau MVP:

- AUTH-07: Google OAuth thật sau khi có chính sách liên kết tài khoản/vai trò.
- CAND-09 và EMP-05: lịch phỏng vấn và phản hồi hoàn chỉnh, thống nhất lịch/hủy/xung đột.
- EMP-06, ADM-06/10: dashboard, thống kê nhiều chỉ số và xuất file sau khi chốt công thức/kỳ báo cáo.
- ADM-04/05: quy trình báo cáo vi phạm và danh mục quản trị sau khi chốt đầu vào/tác động dữ liệu; có thể đưa danh mục vào MVP nếu Q-03 yêu cầu.
- AI-CV-04, phần mở rộng ADM-09: hội thoại sàng lọc và giám sát/cấu hình AI đầy đủ sau khi có pipeline thật.

### 12.4. Ranh giới chưa được xác lập

Chưa có yêu cầu được xác nhận cho thanh toán/gói dịch vụ, ứng dụng mobile riêng, tìm kiếm vector hoặc tự động quyết định tuyển dụng. Không thêm các khả năng đó, không chọn nhà cung cấp AI, không thay session bằng JWT hoặc đổi MySQL/Flyway/Next.js để mở rộng phạm vi. Nếu phát sinh nhu cầu, phải ghi yêu cầu mới là `PROPOSED` và xác nhận trước.

Tài liệu kết thúc ở đặc tả để kiểm duyệt. Chưa có thay đổi source, database, API hoặc cam kết nghiệm thu runtime do việc tạo tài liệu này.

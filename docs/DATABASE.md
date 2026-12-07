# JobConnect — Thiết kế dữ liệu

Phiên bản 1.0 — 03/12/2026.

Cơ sở: [AGENTS](./AGENTS.md), [SPEC](./SPEC.md), [ARCHITECTURE](./ARCHITECTURE.md), toàn bộ [entity auth](../Backend/src/main/java/com/jobconnect/auth/entity), [entity jobs](../Backend/src/main/java/com/jobconnect/jobs/entity), [repository auth](../Backend/src/main/java/com/jobconnect/auth/repository), [repository jobs](../Backend/src/main/java/com/jobconnect/jobs/repository) và hai [migration hiện có](../Backend/src/main/resources/db/migration).

Tài liệu chỉ mô tả schema từ source và đề xuất thiết kế tiếp theo. Không có SQL được thực thi, migration/entity/repository bị sửa hoặc dữ liệu bị xóa. Không truy vấn database đang chạy nên không khẳng định số bản ghi hoặc schema vật lý thực tế đã áp dụng đầy đủ migration.

## 1. Quy ước và phạm vi

- **HIỆN CÓ:** được khai báo trong V1/V2 và entity/repository hiện tại; migration là nguồn chính xác cho kiểu SQL, NULL/default, khóa và constraint.
- **CẬP NHẬT — PROPOSED:** thay đổi đề xuất trên bảng đã tồn tại; chưa có trong migration/source.
- **BỔ SUNG — PROPOSED:** bảng mới đề xuất cho chức năng trong SPEC; không đồng nghĩa đã được duyệt schema hoặc đã triển khai.
- **CÓ ĐIỀU KIỆN — PROPOSED:** chỉ tạo khi nhóm chức năng/chính sách tương ứng được đưa vào phạm vi triển khai. Không tạo toàn bộ bảng để dự phòng.

MySQL 8.4/InnoDB, Flyway; Hibernate `ddl-auto=validate`, `open-in-view=false`, Flyway clean bị tắt. Không chuyển sang PostgreSQL/JSONB, không thay ID hiện tại hoặc dùng Hibernate update để tự sửa schema. Thời gian dùng `DATETIME(6)` theo UTC và Java `Instant`; DATETIME không tự lưu timezone. Nguồn: [application.yml](../Backend/src/main/resources/application.yml), [V1](../Backend/src/main/resources/db/migration/V1__create_registration_tables.sql), [V2](../Backend/src/main/resources/db/migration/V2__create_job_catalog.sql).

Quy ước đọc bảng: `NN` = NOT NULL; `NULL` = được để trống; PK = primary key; FK = foreign key; UK = unique key. Với cột hiện có, không ghi default nghĩa là migration không khai báo default. `BOOLEAN` là cách viết trong migration MySQL, không phải enum Java.

Với phần mới, tên bảng/cột, độ dài VARCHAR, trạng thái và constraint đều là đề xuất kỹ thuật để kiểm duyệt. Không tự biến chúng thành yêu cầu nghiệp vụ đã xác nhận. Các giá trị chưa chốt về sở hữu công ty, workflow tin/đơn, CV, consent, AI/chat và retention vẫn theo Q-01…Q-10 của SPEC.

### 1.1. Kiểu và quy ước cho bảng mới — PROPOSED

| Nội dung | Đề xuất |
| --- | --- |
| PK độc lập mới | `BIGINT` signed, tự tăng, cùng nhóm kiểu với job/company hiện có; hồ sơ một-một có thể dùng user_id làm PK. Không đổi PK UUID cũ. |
| FK tới user | `CHAR(36)` cùng character set/collation với `app_users.id`; không khai báo ASCII FK nếu bảng cha vẫn utf8mb4. |
| FK tới job/company/CV mới | `BIGINT` signed đồng nhất với bảng cha. Không trộn BIGINT unsigned và signed trên cùng quan hệ. |
| Thời gian | `DATETIME(6)`, UTC; timestamp do ứng dụng quản lý, không tự suy ra default CURRENT_TIMESTAMP nếu chưa thiết kế. |
| Payload cấu trúc | MySQL `JSON`; validate cấu trúc/độ dài trong service, không coi JSON hợp lệ là output AI hợp lệ. |
| Token/hash/intent key | Token/UUID do server hoặc client tạo theo contract, hash SHA-256 dạng `CHAR(64)`; so sánh khóa/hash bằng collation phân biệt chính xác như `ascii_bin`. Không áp quy tắc này ngược vào FK user cũ. |
| Văn bản người dùng | utf8mb4; lựa chọn so sánh tên danh mục hoa/thường/dấu chờ Q-03. Không đặt UNIQUE bằng một chuẩn hóa chưa được duyệt. |
| Xóa liên quan | Không thêm ON DELETE CASCADE ngầm. Đề xuất giữ FK hạn chế xóa và xử lý theo chính sách tham chiếu/retention đã duyệt. |

## 2. Danh sách và từ điển bảng HIỆN CÓ

| Bảng | Entity | Migration | Vai trò |
| --- | --- | --- | --- |
| `app_users` | UserAccount; AccountType/AccountStatus | V1 | Danh tính, mật khẩu và trạng thái xác thực. |
| `email_verification_tokens` | EmailVerificationToken | V1 | Token xác thực email đã hash. |
| `companies` | Company | V2 | Công ty tối giản phục vụ danh mục việc làm. |
| `job_postings` | JobPosting | V2 | Tin tuyển dụng và điều kiện công khai. |
| `job_skills` | ElementCollection của JobPosting | V2 | Danh sách kỹ năng theo thứ tự, không có entity độc lập. |
| `saved_jobs` | SavedJob | V2 | Bookmark theo tài khoản và tin. |

Sáu bảng nghiệp vụ được tạo bằng InnoDB/utf8mb4 với collation bảng `utf8mb4_0900_ai_ci`. Riêng `app_users.email` khai báo `utf8mb4_0900_as_cs`. Flyway còn quản lý lịch sử migration nội bộ theo framework; không tính đó là entity nghiệp vụ và không sửa trực tiếp. Phiên/CSRF nằm ở Redis, không có bảng Spring Session trong hai migration này.

### 2.1. `app_users` — HIỆN CÓ

| Trường | Kiểu SQL | NULL/default | Khóa/ràng buộc và ý nghĩa |
| --- | --- | --- | --- |
| id | `CHAR(36)` | NN | PK; Java tạo UUID chuỗi, không AUTO_INCREMENT. |
| full_name | `VARCHAR(150)` | NN | Họ tên tài khoản. |
| email | `VARCHAR(254)` | NN | UK `uk_app_users_email`; collation riêng as_cs. |
| password_hash | `VARCHAR(255)` | NN | PBKDF2 kèm định danh encoder, không mật khẩu thô. |
| account_type | `VARCHAR(16)` | NN | CHECK `ck_app_users_account_type`: CANDIDATE, EMPLOYER. |
| status | `VARCHAR(32)` | NN | CHECK `ck_app_users_status`: PENDING_VERIFICATION, ACTIVE. |
| created_at | `DATETIME(6)` | NN | Thời điểm tạo. |
| email_verified_at | `DATETIME(6)` | NULL | Thời điểm xác thực thành công. |

Repository kiểm tra tồn tại/tìm theo email. Service trim/lowercase trước khi lưu và tra đăng nhập; DB vẫn là nơi bảo vệ unique khi đăng ký đồng thời. CHECK hiện chưa hỗ trợ ADMIN/LOCKED. Không đổi collation email hoặc hợp nhất tài khoản vì sự khác nhau chữ/dấu mà không phân tích dữ liệu. Nguồn: [UserAccount](../Backend/src/main/java/com/jobconnect/auth/entity/UserAccount.java), [UserAccountRepository](../Backend/src/main/java/com/jobconnect/auth/repository/UserAccountRepository.java), [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java).

### 2.2. `email_verification_tokens` — HIỆN CÓ

| Trường | Kiểu SQL | NULL/default | Khóa/ràng buộc và ý nghĩa |
| --- | --- | --- | --- |
| id | `CHAR(36)` | NN | PK; UUID chuỗi. |
| user_id | `CHAR(36)` | NN | FK `fk_verification_token_user` → app_users.id. |
| token_hash | `CHAR(64)` | NN | UK `uk_verification_token_hash`; SHA-256, không raw token. |
| expires_at | `DATETIME(6)` | NN | Hết hạn. |
| used_at | `DATETIME(6)` | NULL | Đã dùng; NULL chưa chứng minh còn hạn. |

Index khai báo: `ix_verification_token_user(user_id)`. Một user có thể có nhiều token ở mức schema; chưa có gửi lại email. Repository tìm token bằng hash với `PESSIMISTIC_WRITE`; service kiểm tra hạn/dùng lại trong transaction. Token ngẫu nhiên 32 byte, TTL mặc định 24h nằm trong cấu hình/service, không phải default SQL. Nguồn: [EmailVerificationToken](../Backend/src/main/java/com/jobconnect/auth/entity/EmailVerificationToken.java), [repository](../Backend/src/main/java/com/jobconnect/auth/repository/EmailVerificationTokenRepository.java), [token service](../Backend/src/main/java/com/jobconnect/auth/service/VerificationTokenService.java).

### 2.3. `companies` — HIỆN CÓ

| Trường | Kiểu SQL | NULL/default | Khóa/ràng buộc và ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| name | `VARCHAR(150)` | NN | Tên công ty; chưa có UNIQUE. |
| logo_text | `VARCHAR(20)` | NN | Chữ đại diện logo, không phải đường dẫn file logo. |

Chưa có owner, website, ngành nghề, quy mô hoặc trạng thái duyệt. Repository chỉ lấy công ty có tin còn tuyển, sắp theo name rồi id. Nguồn: [Company](../Backend/src/main/java/com/jobconnect/jobs/entity/Company.java), [CompanyRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/CompanyRepository.java).

### 2.4. `job_postings` — HIỆN CÓ

| Trường | Kiểu SQL | NULL/default | Khóa/ràng buộc và ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| company_id | `BIGINT` | NN | FK `fk_job_company` → companies.id. |
| title | `VARCHAR(200)` | NN | Chức danh. |
| location | `VARCHAR(100)` | NN | Địa điểm, chưa là FK danh mục. |
| employment_type | `VARCHAR(60)` | NN | Chuỗi loại hình; chưa là enum SQL hoặc FK. |
| salary_min | `BIGINT` | NULL | VND/tháng. |
| salary_max | `BIGINT` | NULL | VND/tháng. |
| experience_years | `INT` | NN, 0 | Kinh nghiệm yêu cầu. |
| description | `TEXT` | NN | Mô tả. |
| requirements | `TEXT` | NN | Yêu cầu. |
| benefits | `TEXT` | NN | Quyền lợi. |
| published | `BOOLEAN` | NN, FALSE | Cờ công khai. |
| featured | `BOOLEAN` | NN, FALSE | Ưu tiên trên home. |
| created_at | `DATETIME(6)` | NN | Ngày tạo. |
| expires_at | `DATETIME(6)` | NULL | NULL không giới hạn hạn tuyển ở luồng đọc. |

CHECK `ck_job_salary`: min/max nếu có phải không âm và max ≥ min khi có cả hai. CHECK `ck_job_experience`: experience_years ≥0. Index khai báo: `ix_job_publication(published,expires_at,featured,created_at)`, `ix_job_location(location)`.

`salaryForSorting` trong entity là `@Formula(coalesce(salary_min,salary_max))`, **không phải cột SQL cần bổ sung**. Luồng đọc chỉ lấy published=true và chưa hết hạn; chưa có trạng thái duyệt/đóng hoặc chủ tài khoản đăng tin. Nguồn: [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java), [JobPostingRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/JobPostingRepository.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).

### 2.5. `job_skills` — HIỆN CÓ

| Trường | Kiểu SQL | NULL/default | Khóa/ràng buộc và ý nghĩa |
| --- | --- | --- | --- |
| job_id | `BIGINT` | NN | PK thành phần; FK `fk_skill_job` → job_postings.id. |
| skill | `VARCHAR(80)` | NN | Tên kỹ năng dạng chuỗi. |
| skill_order | `INT` | NN | PK thành phần, thứ tự danh sách JPA. |

PK `(job_id,skill_order)`; chưa có UNIQUE `(job_id,skill)`, chưa có CHECK skill_order không âm hoặc skill không rỗng. JPA dùng `@ElementCollection`, `@OrderColumn`, `@BatchSize(50)`; thứ tự sử dụng bắt đầu từ 0. Không tự loại chuỗi kỹ năng trùng, đổi order hoặc chuyển bảng này thành quan hệ skill_id. Repository thống kê kỹ năng phổ biến đếm số tin distinct, không đếm mỗi dòng trùng là một tin khác.

Nguồn: [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java), [JobPostingRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/JobPostingRepository.java), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java).

### 2.6. `saved_jobs` — HIỆN CÓ

| Trường | Kiểu SQL | NULL/default | Khóa/ràng buộc và ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| user_id | `CHAR(36)` | NN | FK `fk_saved_user` → app_users.id. |
| job_id | `BIGINT` | NN | FK `fk_saved_job` → job_postings.id. |

UK `uk_saved_user_job(user_id,job_id)`. Entity giữ userId/jobId scalar, không có ManyToOne nhưng DB vẫn có FK. `saveOnce` dùng upsert MySQL, `remove` giới hạn user/job; API saved trả ID sắp theo id giảm dần, không tự lọc tin hết hạn. Schema chưa có created_at; không tự thêm hoặc backfill ngày lưu từ ID thành thời gian giả. Nguồn: [SavedJob](../Backend/src/main/java/com/jobconnect/jobs/entity/SavedJob.java), [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java).

### 2.7. Khóa ngoại và index vật lý

Các FK hiện tại đều không khai báo ON DELETE CASCADE/SET NULL; không coi xóa parent là thao tác xóa dây chuyền đã được cho phép. PK/UK tạo cấu trúc index tương ứng; InnoDB có cơ chế hỗ trợ index cho FK, nhưng tên/index vật lý tự sinh không được xác minh ở database chạy thật trong tài liệu này. Danh sách trên phân biệt index được viết trực tiếp trong migration với giả định về metadata runtime.

## 3. Bảng cần bổ sung và bảng cần cập nhật

### 3.1. BỔ SUNG — PROPOSED

| Bảng đề xuất | Mục đích | Điều kiện và SPEC |
| --- | --- | --- |
| candidate_profiles | Hồ sơ nghề nghiệp, CV mặc định | CAND-05/06, Q-03/04; từ điển mục 4. |
| cv_files | Metadata/version file immutable trong private storage | CAND-06, Q-04; mục 4. |
| applications | Đơn gắn ứng viên, tin, CV tại lúc nộp | CAND-07/08, EMP-04, Q-05; mục 4. |
| cv_analyses | Tác vụ và kết quả phân tích theo từng yêu cầu | AI-CV-05, Q-07; mục 5. |
| chat_sessions | Hội thoại và owner/phạm vi | AI-JOB-03, AI-CV-04 nếu được chọn, Q-07; mục 6. |
| chat_messages | Tin nhắn, lượt hội thoại và trạng thái trả lời | Như trên; mục 6. |
| ai_usage_logs | Mỗi lần gọi provider, token và kết quả đã biết/chưa biết | ADM-09, Q-07/08; mục 5. |
| password_reset_tokens | Token phục hồi tách khỏi token kích hoạt | Có điều kiện: AUTH-09/Q-01; mục 7. |
| job_categories, skills, job_skill_links | Danh mục quản trị và liên kết kỹ năng mới | Có điều kiện: ADM-05/Q-03; không thay job_skills cũ ngay; mục 7. |
| interviews | Lịch và phản hồi dùng chung hai vai trò | Có điều kiện: CAND-09/EMP-05/Q-06; mục 7. |
| moderation_decisions | Lịch sử quyết định duyệt đúng đối tượng/phiên bản | Có điều kiện: ADM-02/03/Q-02/03; mục 7. |
| violation_reports | Báo cáo vi phạm và kết quả xử lý | Có điều kiện: ADM-04/Q-08; mục 7. |
| audit_logs | Actor/action/target cho thao tác nhạy cảm | Có điều kiện: ADM-07/Q-08; mục 7. |
| ai_settings | Tham số AI theo tính năng | Có điều kiện: ADM-09/Q-07; mục 7. |

Đây là 16 bảng mới đề xuất cho phạm vi đầy đủ, không phải yêu cầu tạo 16 bảng trong MVP. Không tạo bảng khác tên để sao chép users/companies/jobs; không thêm warehouse báo cáo hoặc bảng trạng thái UI demo. Số liệu thống kê ban đầu đọc từ bảng nghiệp vụ/usage/audit theo quyền.

### 3.2. CẬP NHẬT — PROPOSED trên bảng hiện có

| Bảng | Cột/constraint đề xuất | Giới hạn triển khai |
| --- | --- | --- |
| app_users | Mở rộng CHECK account_type nhận ADMIN; thêm `locked_at DATETIME(6) NULL`, `locked_reason TEXT NULL` khi làm khóa tài khoản | Giữ CANDIDATE/EMPLOYER và enum status cũ. Không biến ACTIVE thành pending để khóa. Cập nhật Java enum/security/frontend trước khi có record role mới; Q-01/02. |
| companies | `industry VARCHAR(150) NULL`, `company_size VARCHAR(100) NULL`, `website VARCHAR(500) NULL`, `description TEXT NULL`, `verification_status VARCHAR(32) NULL`, `created_at DATETIME(6) NULL`, `updated_at DATETIME(6) NULL`, `row_version BIGINT NN DEFAULT 0` | Trường/giới hạn và trạng thái duyệt đề xuất, chờ Q-02/03. NULL trên record cũ là chưa biết, không tự coi được duyệt. Không UNIQUE company name/website ngầm. |
| companies | Phương án đơn giản **chỉ khi duyệt một chủ cho mỗi công ty**: `owner_user_id CHAR(36) NULL` FK app_users.id; index owner_user_id | Cardinality công ty–tài khoản chưa chốt Q-02. Không UNIQUE owner_user_id trước khi chốt số công ty/user. Nếu cần nhiều thành viên công ty, thay phương án này bằng thiết kế membership được duyệt; không triển khai cả hai mặc định. |
| job_postings | `publication_status VARCHAR(32) NULL`, `updated_at DATETIME(6) NULL`, `row_version BIGINT NN DEFAULT 0`; `category_id BIGINT NULL` FK job_categories.id nếu quản lý danh mục | Q-03 chốt workflow. DRAFT/PENDING/APPROVED/REJECTED/CLOSED là tập trạng thái đề xuất, chưa có trong source. Giữ published/featured/hạn tuyển, không thay điều kiện public bằng suy đoán. |
| job_skills | Không thay cột hiện tại; nếu chuẩn hóa thì thêm bảng job_skill_links bên cạnh | Không rename/drop hoặc tự chuyển chuỗi sang skill_id; mapping/backfill có kiểm chứng, giữ thứ tự và dòng trùng. |
| email_verification_tokens | Chưa cần thay schema chỉ để gửi lại email; có thể tạo token khác và quản lý hiệu lực trong service theo Q-01 | Không xóa lịch sử token hoặc tự thay TTL. Không dùng token này đặt lại mật khẩu. |
| saved_jobs | Giữ nguyên | Chưa có yêu cầu mới cần thêm cột hoặc thay unique/owner. |

Với publication_status, phương án đề xuất là published phản ánh khả năng xuất bản do workflow ghi trong cùng transaction; mọi trạng thái mới không được duyệt/đã đóng không được đặt published=true. Giá trị NULL legacy phải có phương án rà soát/backfill riêng; không đặt toàn bộ tin cũ thành PENDING hoặc APPROVED. Nếu chính sách giữ bản tin đã duyệt trong khi sửa được chọn, cần bổ sung thiết kế phiên bản tin trước migration, không cập nhật nội dung public ngầm.

Các cột timestamps legacy không có nguồn thời gian chính xác được để NULL; không suy ra thời điểm tạo từ AUTO_INCREMENT hoặc gán một thời điểm giả để trình bày là lịch sử thật.

## 4. Thiết kế hồ sơ, CV và đơn ứng tuyển — BỔ SUNG, PROPOSED

### 4.1. `candidate_profiles`

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| user_id | `CHAR(36)` | NN | PK và FK → app_users.id; tối đa một hồ sơ/user. |
| full_name | `VARCHAR(150)` | NULL | Tên hiển thị trên hồ sơ; tách khỏi danh tính tài khoản cho tới khi chốt Q-03. |
| headline | `VARCHAR(200)` | NULL | Vị trí mong muốn/tiêu đề nghề nghiệp. |
| phone | `VARCHAR(30)` | NULL | Chuỗi, không dùng kiểu số làm mất dấu + hoặc số 0 đầu. |
| location | `VARCHAR(100)` | NULL | Địa điểm hồ sơ. |
| skills | `JSON` | NULL | Mảng chuỗi kỹ năng; chưa tạo danh mục normalized ngầm. |
| summary | `TEXT` | NULL | Giới thiệu bản thân. |
| default_cv_id | `BIGINT` | NULL | Tham chiếu CV mặc định theo composite FK bên dưới. |
| created_at | `DATETIME(6)` | NN | Ngày tạo hồ sơ. |
| updated_at | `DATETIME(6)` | NN | Ngày cập nhật. |
| row_version | `BIGINT` | NN, 0 | Chống ghi đè khi cập nhật đồng thời. |

FK `(default_cv_id,user_id)` → `cv_files(id,owner_user_id)` bảo đảm CV mặc định thuộc cùng user; cần UK kỹ thuật `(id,owner_user_id)` ở cv_files và index hỗ trợ trên cột tham chiếu. Default NULL cho phép tạo hồ sơ trước CV. Vai trò CANDIDATE, CV READY và chính sách mặc định vẫn phải kiểm tra ở service; FK không kiểm tra role/trạng thái ở bảng khác.

Một con trỏ default_cv_id tránh nhiều dòng is_default=true khi hai request đồng thời. Trường skills validate JSON array/chuỗi/độ dài ở service; NULL là chưa cung cấp, [] là không có mục. Tên/điện thoại không tự UNIQUE; trường bắt buộc và đồng bộ tên tài khoản vẫn chờ Q-03.

### 4.2. `cv_files`

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK; định danh một lần upload. |
| owner_user_id | `CHAR(36)` | NN | FK → app_users.id. |
| original_name | `VARCHAR(255)` | NN | Tên file đã kiểm tra, chỉ phục vụ hiển thị/download header an toàn. |
| bucket | `VARCHAR(63)` | NN | Tên bucket backend cấu hình, so sánh chính xác bằng ASCII binary. |
| object_key | `VARCHAR(512)` | NN | Key do backend sinh, ASCII binary; không chứa tên/email hoặc path do client điều khiển. |
| content_type | `VARCHAR(100)` | NN | MIME do backend kiểm tra, không tin header client. |
| size_bytes | `BIGINT` | NN | Kích thước file thực, CHECK >0; mức tối đa chờ Q-04. |
| sha256 | `CHAR(64)` | NN | Hash nội dung file thực; không dùng làm quyền truy cập hoặc unique toàn bộ người dùng. |
| storage_status | `VARCHAR(24)` | NN, UPLOADING | Đề xuất UPLOADING/READY/FAILED/DELETE_PENDING/DELETED. |
| error_code | `VARCHAR(60)` | NULL | Mã lỗi kỹ thuật an toàn, không CV thô/stack trace. |
| created_at | `DATETIME(6)` | NN | Ngày tiếp nhận. |
| updated_at | `DATETIME(6)` | NN | Cập nhật trạng thái. |
| deleted_at | `DATETIME(6)` | NULL | Khi thực sự hoàn tất xóa object theo chính sách; không coi là ngày yêu cầu xóa. |
| row_version | `BIGINT` | NN, 0 | Bảo vệ chuyển trạng thái đồng thời. |

Khóa đề xuất: UK `(bucket,object_key)`; UK `(id,owner_user_id)` để làm đích FK cùng chủ; index `(owner_user_id,created_at,id)`, `(storage_status,updated_at,id)` cho danh sách và đối soát upload/xóa. Không UNIQUE sha256 để tránh đồng nhất CV hai người hoặc làm mất hai lần upload hợp lệ.

Phương án tham chiếu là **file immutable**: sau READY không thay object/nội dung/hash tại cùng id; upload bản mới tạo id mới. Metadata được ghi sau khi backend đã kiểm tra nội dung/size/hash, trước ghi object; chỉ chuyển READY sau ghi thành công. Không lưu binary hoặc raw extracted text mặc định trong MySQL; nếu cần cache nội dung trích xuất phải có mục đích, giới hạn và retention được duyệt riêng.

Object nằm trong RustFS/private storage theo ARCHITECTURE, không trong Redis hoặc thư mục public. Giữa DB và object storage không có transaction chung: object ghi thành công nhưng DB lỗi cần đối soát/dọn có kiểm tra tham chiếu; FAILED/UPLOADING không được dùng để nộp đơn hoặc phân tích. Thiết kế immutable và chính sách giữ/xóa CV gắn đơn là đề xuất cần duyệt Q-04, không phải hành vi hiện có.

### 4.3. `applications`

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| job_id | `BIGINT` | NN | FK → job_postings.id. |
| candidate_user_id | `CHAR(36)` | NN | FK → app_users.id. |
| cv_file_id | `BIGINT` | NN | CV immutable tại lúc nộp; composite FK cùng chủ bên dưới. |
| submission_key | `CHAR(36)` | NN | Khóa một ý định nộp, giữ nguyên khi retry; so sánh chính xác. |
| payload_sha256 | `CHAR(64)` | NN | Hash payload chuẩn hóa để từ chối cùng key nhưng nội dung khác. |
| job_snapshot | `JSON` | NN | Snapshot dữ liệu tin công khai được chọn lúc nộp; có schema version trong JSON. |
| status | `VARCHAR(32)` | NN, SUBMITTED | Tập trạng thái đích chờ Q-05; đề xuất SUBMITTED/REVIEWING/SHORTLISTED/REJECTED, chưa áp đặt workflow đầy đủ. |
| ai_consent | `BOOLEAN` | NN, FALSE | Đồng ý cho phân tích CV của đơn này; không coi nộp đơn là tự đồng ý. |
| ai_consent_at | `DATETIME(6)` | NULL | Thời điểm đồng ý. |
| ai_consent_policy_version | `VARCHAR(40)` | NULL | Phiên bản nội dung đồng ý. |
| ai_consent_revoked_at | `DATETIME(6)` | NULL | Khi rút đồng ý nếu chính sách này được duyệt. |
| created_at | `DATETIME(6)` | NN | Thời điểm đơn được lưu; không coi request client thành công khi chưa commit. |
| updated_at | `DATETIME(6)` | NN | Cập nhật trạng thái đơn. |
| row_version | `BIGINT` | NN, 0 | Bảo vệ hai quyết định cùng lúc. |

FK `(cv_file_id,candidate_user_id)` → `cv_files(id,owner_user_id)` ngăn gắn CV người khác ở mức DB; không chỉ FK cv_file_id riêng. UK `(candidate_user_id,submission_key)` chống tạo hai đơn từ cùng ý định; key không phải timestamp/random mới cho từng retry. Index `(job_id,status,created_at,id)` cho NTD và `(candidate_user_id,created_at,id)` cho ứng viên.

**Không mặc định UNIQUE(job_id,candidate_user_id)** trước khi chốt ứng tuyển lại/rút đơn tại Q-05. Nếu nghiệp vụ cho đúng một đơn mỗi cặp thì bổ sung UK bằng migration được duyệt và kiểm tra dữ liệu trước; nếu cho nộp lại cần định nghĩa đợt/lần nộp và ràng buộc tương ứng. Idempotency của một request không thay quy tắc trùng nghiệp vụ giữa hai ý định khác nhau.

### 4.4. Bất biến và thao tác liên quan — PROPOSED

- Nộp đơn kiểm tra candidate ACTIVE, tin còn tuyển và CV READY cùng owner tại service/transaction; FK không thay thế quyền truy cập hoặc điều kiện thời gian. Chốt chính sách tin đóng trong lúc nộp trước triển khai.
- Sau nộp, candidate_user_id/job_id/cv_file_id và job_snapshot được giữ làm chứng cứ đầu vào; đổi CV mặc định không thay CV của đơn cũ. Nếu Q-04/05 cho sửa hồ sơ đã nộp, phải định nghĩa phiên bản và kết quả AI bị thay thế thế nào trước khi cho update.
- Đọc CV theo đơn: ứng viên sở hữu hoặc NTD có quyền với công ty/tin; không cấp quyền chỉ vì biết application id/cv id. Chỉ trạng thái hiện tại của đơn được lưu ở applications; lịch sử chuyển trạng thái đầy đủ không được tuyên bố đã có, có thể ghi audit theo chính sách được duyệt.
- Chọn mặc định khóa/kiểm tra phiên bản hồ sơ; xóa CV mặc định cập nhật con trỏ trong transaction trước thao tác xóa hợp lệ. Chính sách demo chọn CV còn lại không được bỏ qua khi hoàn thiện CAND-06.
- CV có application/FK tham chiếu không được hard-delete hoặc sửa thành file khác tùy ý. Yêu cầu xóa có thể cần tách quyền hiển thị với retention của hồ sơ đã nộp; chốt Q-04/09 trước khi triển khai. Không lấy RESTRICT làm lý do giữ dữ liệu cá nhân vô thời hạn.
- Consent là đề xuất theo Q-07: ai_consent=true cần có thời điểm/policy version; sau rút đồng ý không tiếp tục dùng cờ cũ để chấm. Tác động tới tác vụ đang chạy/kết quả cũ và lưu lịch sử consent nhiều lần phải được duyệt; các cột trên chỉ biểu diễn trạng thái hiện tại và lần đồng ý/rút gần nhất, không là consent ledger đầy đủ.

## 5. Kết quả phân tích CV và usage AI — BỔ SUNG, PROPOSED

### 5.1. `cv_analyses`

Một application có nhiều yêu cầu phân tích/chấm lại; mỗi yêu cầu có một dòng kết quả/trạng thái. Không đặt UNIQUE application_id vì điều đó làm mất lịch sử chấm lại. Retry kỹ thuật của cùng yêu cầu không tạo thêm cv_analyses; mỗi lần gọi provider được ghi riêng tại ai_usage_logs.

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| application_id | `BIGINT` | NN | FK → applications.id; phương án này chỉ phân tích CV đã gắn đơn. |
| requested_by_user_id | `CHAR(36)` | NN | FK → app_users.id; người thực hiện ý định, không nhất thiết là owner CV. |
| request_key | `CHAR(36)` | NN | Khóa ý định chấm/chấm lại; retry dùng lại key. |
| input_fingerprint | `CHAR(64)` | NN | Hash CV content hash + snapshot tin/tiêu chí + parser/prompt/model cấu hình; xác định đầu vào thực. |
| job_snapshot | `JSON` | NN | Tin/phiên bản được dùng cho lần chấm này, không đọc tin đã sửa để giải thích kết quả cũ. |
| criteria_snapshot | `JSON` | NN | Kỹ năng, kinh nghiệm, trọng số, ngưỡng đã áp dụng; không trỏ tới cấu hình mutable hiện tại. |
| provider | `VARCHAR(60)` | NN | Định danh provider từ cấu hình đã duyệt, không hardcode nhà cung cấp. |
| model | `VARCHAR(150)` | NN | Model thực tế được chọn. |
| parser_version | `VARCHAR(40)` | NN | Phiên bản trích xuất. |
| prompt_version | `VARCHAR(40)` | NN | Phiên bản prompt/contract, không phải prompt chứa CV thô. |
| status | `VARCHAR(20)` | NN, QUEUED | Đề xuất QUEUED/PROCESSING/SUCCEEDED/FAILED/UNKNOWN. UNKNOWN khi chưa biết kết quả bên ngoài, không tự retry. |
| match_score | `TINYINT UNSIGNED` | NULL | Đề xuất số nguyên 0–100, CHECK miền; NULL khi chưa có điểm hợp lệ, không giả thành 0. |
| result_json | `JSON` | NULL | Kết quả đã validate/làm sạch; không lưu raw provider response mặc định. |
| error_code | `VARCHAR(60)` | NULL | Mã lỗi, không chứa CV/API key/stack trace. |
| attempt_count | `INT` | NN, 0 | Số lần gọi đã ghi nhận, CHECK ≥0. |
| next_attempt_at | `DATETIME(6)` | NULL | Thời điểm được phép thử tiếp nếu retry hợp lệ. |
| lease_token | `CHAR(36)` | NULL | Token claim tác vụ để chống worker cũ ghi đè worker mới. |
| lease_expires_at | `DATETIME(6)` | NULL | Hạn claim; hết hạn không chứng minh provider chưa xử lý. |
| started_at | `DATETIME(6)` | NULL | Khi bắt đầu xử lý yêu cầu. |
| completed_at | `DATETIME(6)` | NULL | Khi đã kết thúc theo trạng thái được xác định. |
| created_at | `DATETIME(6)` | NN | Lưu ý định trước khi gọi bên ngoài. |
| updated_at | `DATETIME(6)` | NN | Cập nhật kết quả/trạng thái. |
| row_version | `BIGINT` | NN, 0 | Bảo vệ chuyển trạng thái/cập nhật cạnh tranh. |

UK `(application_id,request_key)`, so sánh fingerprint để từ chối cùng key nhưng đầu vào khác. Không UNIQUE input_fingerprint: chấm lại có chủ đích cùng đầu vào là quyết định nghiệp vụ khác, chờ quota/Q-07. Index `(application_id,created_at,id)` và `(status,next_attempt_at,id)`; index lease_expires_at chỉ thêm khi chiến lược phục hồi cần truy vấn theo cột này.

result_json đề xuất có skills_found, strengths, gaps, summary, missing_fields, injection_suspected và schema version. Tập trường/kiểu/độ dài/miền điểm cần duyệt Q-07; không coi tên trường mẫu là model contract đã có. Match_score là giá trị dùng lọc/sort, không lưu bản score khác trong JSON để tránh hai nguồn không nhất quán; nếu provider trả score trong JSON thì kiểm tra/chuẩn hóa trước persist.

SUCCEEDED cần output hợp lệ, điểm nếu hợp đồng yêu cầu và completed_at; FAILED/UNKNOWN không được có điểm giả. Schema CHECK chỉ bảo vệ được miền và tổ hợp cột cùng dòng; service kiểm tra consent, quyền, input bất biến và JSON schema. Phân tích CV ngoài đơn hoặc CV do NTD upload hàng loạt chưa được chốt; không đặt application_id NULL để tự mở thêm quyền đó.

### 5.2. `ai_usage_logs`

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK; một dòng cho một lần gọi provider. |
| user_id | `CHAR(36)` | NN | FK → app_users.id; actor thực hiện yêu cầu. |
| cv_analysis_id | `BIGINT` | NULL | FK → cv_analyses.id, khi phân tích CV. |
| chat_message_id | `BIGINT` | NULL | FK → chat_messages.id, khi tạo câu trả lời assistant. |
| attempt_no | `INT` | NN | Số thứ tự lần gọi của yêu cầu, CHECK >0. |
| feature | `VARCHAR(32)` | NN | Tính năng đã duyệt, ví dụ CV_SCREENING/JOB_SEARCH; không phải quyền truy cập. |
| provider | `VARCHAR(60)` | NN | Provider thực tế. |
| model | `VARCHAR(150)` | NN | Model thực tế. |
| provider_request_id | `VARCHAR(200)` | NULL | Định danh phía provider nếu có; không giả định unique xuyên provider. |
| outcome | `VARCHAR(20)` | NN, PENDING | PENDING/SUCCEEDED/FAILED/UNKNOWN đề xuất; tạo trước khi gọi provider. |
| input_tokens | `BIGINT` | NULL | Token đã được ghi nhận, CHECK ≥0 nếu có; NULL = chưa biết. |
| output_tokens | `BIGINT` | NULL | Như trên. |
| billed_amount | `DECIMAL(18,8)` | NULL | Chỉ số tiền provider xác nhận nếu có, CHECK ≥0; không suy ra chi phí thật từ token thiếu. |
| currency | `CHAR(3)` | NULL | Đi kèm billed_amount nếu có; không mặc định đơn vị tiền. |
| error_code | `VARCHAR(60)` | NULL | Mã lỗi an toàn. |
| started_at | `DATETIME(6)` | NN | Thời điểm ghi nhận trước gọi. |
| completed_at | `DATETIME(6)` | NULL | Khi có kết quả đã xác định. |

CHECK đúng một trong cv_analysis_id/chat_message_id khác NULL; UK `(cv_analysis_id,attempt_no)` và `(chat_message_id,attempt_no)` ngăn ghi hai dòng cho cùng attempt. Index `(user_id,started_at,id)` và `(feature,started_at,id)` phục vụ quota/thống kê khi chính sách được chốt. User/feature phải khớp nguồn yêu cầu ở service; FK không kiểm tra actor có quyền với hồ sơ.

Không lưu API key, prompt/CV/chat nguyên văn vào usage. Dòng UNKNOWN sau timeout cần đối soát, không biến thành FAILED miễn phí hoặc SUCCEEDED. Quota/budget không được kiểm tra chỉ bằng đọc count rồi gọi model vì có race; chính sách reservation/giới hạn đồng thời phải thiết kế khi Q-07/09 được duyệt. Các trường này là nguồn usage, chưa phải sổ kế toán hoặc cơ chế tự tính phí người dùng.

### 5.3. Ghi nhận bền vững và worker — PROPOSED

Yêu cầu phải được lưu bền vững trước khi gọi provider. Nếu trigger nộp đơn được chọn, đề xuất lưu cv_analyses QUEUED trong cùng transaction lưu đơn, rồi worker xử lý sau commit. Trigger thủ công tạo ý định riêng sau kiểm tra quyền/consent. Không giữ transaction DB trong lúc trích xuất hoặc gọi AI.

Claim tác vụ phải nguyên tử; hoàn tất chỉ khi lease_token/phiên bản còn khớp. Giới hạn retry, thời gian lease và cách phục hồi được duyệt theo Q-07; lease hết hạn không cho phép gọi lại mù một request có thể đã được provider tính phí. Không tự ghi điểm thấp/loại đơn khi worker lỗi. Tác vụ/kết quả lưu ở MySQL, Redis Session không phải kho tác vụ AI.

## 6. Lịch sử hội thoại AI — BỔ SUNG, PROPOSED

### 6.1. `chat_sessions`

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| owner_user_id | `CHAR(36)` | NN | FK → app_users.id; phương án lưu lịch sử cho người đã đăng nhập. |
| feature | `VARCHAR(32)` | NN | JOB_SEARCH; CV_SCREENING_CHAT chỉ khi duyệt trợ lý NTD. |
| job_id | `BIGINT` | NULL | FK → job_postings.id; phạm vi tin nếu có chat sàng lọc. |
| title | `VARCHAR(200)` | NULL | Tên hội thoại, không dùng để cấp quyền. |
| context_json | `JSON` | NULL | Bộ lọc/ngữ cảnh được phép, không nhét CV/chat người khác. |
| created_at | `DATETIME(6)` | NN | Tạo phiên hội thoại. |
| updated_at | `DATETIME(6)` | NN | Hoạt động gần nhất. |
| deleted_at | `DATETIME(6)` | NULL | Ẩn/xóa logic theo chính sách được duyệt; không thay purge thực. |
| row_version | `BIGINT` | NN, 0 | Đồng bộ ngữ cảnh và cấp số thứ tự tin nhắn. |

Index `(owner_user_id,updated_at,id)`; job_id cần index hỗ trợ FK nếu chưa được index khác bao phủ. Quyền khách, consent chat và lưu lịch sử chưa chốt Q-07: không tạo user_id giả dùng chung mọi khách hoặc tự cho guest có cùng quyền candidate. Nếu hỗ trợ khách, cần thiết kế danh tính/hạn dùng riêng trước khi nới owner_user_id.

### 6.2. `chat_messages`

| Trường | Kiểu đề xuất | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| session_id | `BIGINT` | NN | FK → chat_sessions.id. |
| sequence_no | `BIGINT` | NN | Thứ tự trong session, CHECK >0. |
| turn_key | `CHAR(36)` | NN | Khóa một lượt gửi, giữ khi retry. |
| request_sha256 | `CHAR(64)` | NN | Hash payload yêu cầu chuẩn hóa; không hash lại theo lịch sử mutable khi retry. |
| role | `VARCHAR(16)` | NN | USER hoặc ASSISTANT; không lưu system prompt vào lịch sử người dùng. |
| content | `MEDIUMTEXT` | NULL | Văn bản; NULL khi assistant chưa trả lời, giới hạn độ dài thực do Q-07 chốt. |
| status | `VARCHAR(20)` | NN | Đề xuất QUEUED/PROCESSING/COMPLETED/FAILED/UNKNOWN; USER được lưu COMPLETED. |
| job_references | `JSON` | NULL | ID/snapshot tối thiểu của tin đã giới thiệu, không là FK hoặc nguồn quyền. |
| error_code | `VARCHAR(60)` | NULL | Mã lỗi an toàn. |
| attempt_count | `INT` | NN, 0 | Số lần gọi cho assistant; CHECK ≥0. |
| next_attempt_at | `DATETIME(6)` | NULL | Retry nếu được phép. |
| lease_token | `CHAR(36)` | NULL | Claim khi dùng xử lý nền, không cần thiết lập cho tin USER. |
| lease_expires_at | `DATETIME(6)` | NULL | Hạn claim. |
| created_at | `DATETIME(6)` | NN | Khi lưu tin/ý định. |
| updated_at | `DATETIME(6)` | NN | Khi cập nhật câu trả lời/trạng thái. |
| completed_at | `DATETIME(6)` | NULL | Khi đã kết thúc; COMPLETED cần có content hợp lệ. |

UK `(session_id,sequence_no)` bảo vệ thứ tự; UK `(session_id,turn_key,role)` cho một tin USER và một tin ASSISTANT mỗi lượt, không phải một dòng mới cho từng chunk streaming. Cấp sequence_no dưới khóa/kiểm tra phiên bản session trong transaction, không lấy MAX+1 bên ngoài khóa. Index `(status,next_attempt_at,id)` nếu worker lấy câu trả lời chờ; index lịch sử theo session đã được UK thứ tự bao phủ, không tạo index trùng không cần thiết.

Ghi tin USER và ý định ASSISTANT trước gọi AI; retry cùng turn_key phải đối chiếu request_sha256 và trả trạng thái/kết quả đã có thay vì tạo lượt tính phí mới. Usage gắn với dòng ASSISTANT, service kiểm tra role này. Job references là bằng chứng lịch sử, không mở quyền đọc tin nháp hoặc bỏ kiểm tra tin hết hạn lúc click.

### 6.3. Giới hạn lưu trữ hội thoại — PROPOSED

Lịch sử lưu MySQL theo owner, không đồng nghĩa gửi toàn bộ lịch sử đó đến provider. Context gửi model phải giới hạn/cắt theo chính sách được duyệt; prompt/config version nằm ở cấu hình hoặc dữ liệu xử lý, không hiển thị như tin USER. Không mặc định lưu tool transcript/raw response chứa dữ liệu riêng tư.

Soft-delete session phải chặn đọc/ghi qua service nhưng chưa xóa messages/usage ở mức DB. Purge thực, sao lưu, audit tối thiểu và usage sau purge cần quy trình retention Q-07/09; không ON DELETE CASCADE để tự xóa mọi bằng chứng. Khi chưa biết kết quả provider, giữ UNKNOWN và đối soát thay vì tự gọi lại. Danh tính session/cookie không thay ownership của chat_sessions.

## 7. Các bảng hỗ trợ — CÓ ĐIỀU KIỆN, PROPOSED

Không bảng nào trong mục này đã tồn tại. Chỉ bổ sung khi chức năng tương ứng và chính sách liên quan được duyệt; không tự mở rộng MVP vì có từ điển dữ liệu dưới đây.

### 7.1. `password_reset_tokens` — AUTH-09, Q-01

| Trường | Kiểu | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `CHAR(36)` | NN | PK; UUID, nhất quán nhóm token hiện có. |
| user_id | `CHAR(36)` | NN | FK → app_users.id. |
| token_hash | `CHAR(64)` | NN | UK; hash token ngẫu nhiên, so sánh chính xác. |
| expires_at | `DATETIME(6)` | NN | Hạn dùng được duyệt; không tự dùng TTL 24h của xác thực email. |
| used_at | `DATETIME(6)` | NULL | Đã dùng một lần. |
| created_at | `DATETIME(6)` | NN | Tạo token. |

Index `(user_id,created_at,id)`. Token reset và token xác thực có handler/phạm vi riêng, không chấp nhận lẫn nhau. Chống dùng lại/đồng thời bằng transaction/khóa hoặc cập nhật có điều kiện; không lưu mật khẩu mới trong token table. Hạn mức yêu cầu và hiệu lực phiên sau reset chờ Q-01; không xóa token cũ để che lịch sử thao tác.

### 7.2. `job_categories`, `skills`, `job_skill_links` — ADM-05, Q-03

| Bảng | Trường | Kiểu | NULL/default và khóa |
| --- | --- | --- | --- |
| job_categories | id | `BIGINT` | NN, AUTO_INCREMENT, PK. |
| job_categories | name | `VARCHAR(100)` | NN; unique theo chuẩn so sánh được duyệt, chưa chọn collation nghiệp vụ ngầm. |
| job_categories | created_at | `DATETIME(6)` | NN. |
| job_categories | updated_at | `DATETIME(6)` | NN. |
| skills | id | `BIGINT` | NN, AUTO_INCREMENT, PK. |
| skills | name | `VARCHAR(80)` | NN; unique theo chuẩn tên/hoa/thường/dấu được duyệt. |
| skills | created_at | `DATETIME(6)` | NN. |
| skills | updated_at | `DATETIME(6)` | NN. |
| job_skill_links | job_id | `BIGINT` | NN, PK thành phần, FK → job_postings.id. |
| job_skill_links | skill_order | `INT` | NN, PK thành phần; CHECK ≥0. |
| job_skill_links | skill_id | `BIGINT` | NN, FK → skills.id; index hỗ trợ FK. |

PK job_skill_links `(job_id,skill_order)` cố ý giữ được hai lần xuất hiện cùng một kỹ năng ở hai vị trí như bảng cũ; không UNIQUE `(job_id,skill_id)` nếu chưa được phép loại trùng. Không tự merge Java/java hoặc tên khác dấu trong backfill. Khóa tên danh mục phải chốt trước viết migration; không hạ từ điển mới xuống ràng buộc chuẩn hóa không rõ nghĩa.

Tên home category hiện là lối tắt tìm kiếm, không đồng nghĩa ngành nghề trong job_categories; không tự map bốn lối tắt thành ngành nghề. Bảng job_skills cũ vẫn nguyên trạng; chỉ chuyển reader/writer sau khi mapping, thứ tự, dòng trùng và thống kê được kiểm chứng. Xóa danh mục đang có FK phải bị chặn hoặc xử lý theo chính sách được duyệt, không xóa tin/kỹ năng cũ theo cascade.

### 7.3. `interviews` — CAND-09/EMP-05, Q-05/06

Phương án tham chiếu dưới đây gắn lịch vào một đơn ứng tuyển. Mockups có thể chọn tên mẫu ngoài luồng đơn; nếu nghiệp vụ cho mời người chưa nộp đơn, phải thiết kế danh tính/quyền và quan hệ khác trước khi dùng schema này, không tự đặt application_id NULL để bỏ quyền.

| Trường | Kiểu | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| application_id | `BIGINT` | NN | FK → applications.id; suy ra candidate/tin/công ty. |
| created_by_user_id | `CHAR(36)` | NN | FK → app_users.id; NTD có quyền. |
| starts_at | `DATETIME(6)` | NN | Instant UTC. |
| ends_at | `DATETIME(6)` | NULL | Nếu có, CHECK > starts_at; thời lượng chờ Q-06. |
| timezone_name | `VARCHAR(64)` | NN | Timezone trình bày/xác nhận lịch; không thay UTC instant. |
| method | `VARCHAR(24)` | NN | Đề xuất GOOGLE_MEET/OFFICE/PHONE theo demo. |
| meeting_details | `TEXT` | NULL | Hướng dẫn/địa điểm/link riêng; không có nghĩa đã tạo phòng Meet tự động. |
| status | `VARCHAR(24)` | NN, PENDING | Đề xuất PENDING/ACCEPTED/DECLINED/CANCELLED. |
| responded_at | `DATETIME(6)` | NULL | Phản hồi ứng viên. |
| cancelled_at | `DATETIME(6)` | NULL | NTD hủy lịch. |
| created_at | `DATETIME(6)` | NN | Tạo. |
| updated_at | `DATETIME(6)` | NN | Cập nhật. |
| row_version | `BIGINT` | NN, 0 | Phản hồi/hủy cạnh tranh. |

Index `(application_id,starts_at,id)` và `(created_by_user_id,starts_at,id)`. Không đặt UNIQUE starts_at toàn hệ thống: đây chỉ là giới hạn demo, không phải quy tắc lịch thật. Chống chồng lịch cần phạm vi/thời lượng và transaction được duyệt, không thể giải quyết đầy đủ bằng unique datetime.

### 7.4. `moderation_decisions` — ADM-02/03, Q-02/03

| Trường | Kiểu | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| company_id | `BIGINT` | NULL | FK → companies.id nếu duyệt doanh nghiệp. |
| job_id | `BIGINT` | NULL | FK → job_postings.id nếu duyệt tin. |
| actor_user_id | `CHAR(36)` | NN | FK → app_users.id; service yêu cầu ADMIN. |
| reviewed_version | `BIGINT` | NN | Phiên bản bản ghi được duyệt, đối chiếu row_version của target. |
| decision | `VARCHAR(24)` | NN | Đề xuất APPROVED/REJECTED; gỡ tin/duyệt lại phải duyệt workflow riêng. |
| reason | `TEXT` | NULL | Yêu cầu bắt buộc/không bắt buộc chờ Q-03. |
| created_at | `DATETIME(6)` | NN | Thời điểm quyết định. |

CHECK đúng một company_id/job_id khác NULL. Index `(company_id,created_at,id)` và `(job_id,created_at,id)`. Lưu lịch sử append-only, không ghi đè quyết định cũ; service kiểm tra target version để không duyệt nhầm nội dung đã thay đổi. Trạng thái hiện tại ở companies/job_postings và bản ghi quyết định cập nhật trong cùng transaction; đây không phải bảng thứ hai độc lập quyết định public.

### 7.5. `violation_reports` — ADM-04, Q-08

| Trường | Kiểu | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| job_id | `BIGINT` | NN | FK → job_postings.id; phương án ban đầu cho báo cáo tin như demo. |
| reporter_user_id | `CHAR(36)` | NULL | FK → app_users.id; NULL không tự cấp quyền gửi báo cáo ẩn danh. |
| description | `TEXT` | NN | Nội dung phản ánh đã validate. |
| status | `VARCHAR(24)` | NN, PENDING | Đề xuất PENDING/RESOLVED/DISMISSED. |
| handled_by_user_id | `CHAR(36)` | NULL | FK → app_users.id; admin xử lý. |
| resolution | `TEXT` | NULL | Kết quả thực tế, không tự hiểu “xử lý” là xóa tin/khóa user. |
| handled_at | `DATETIME(6)` | NULL | Thời điểm xử lý. |
| created_at | `DATETIME(6)` | NN | Tạo. |
| updated_at | `DATETIME(6)` | NN | Cập nhật. |

Index `(status,created_at,id)`, `(job_id,created_at,id)` và index hỗ trợ các FK user. Nguồn tiếp nhận, quyền gửi, bằng chứng và chế tài còn chờ Q-08; không coi việc có bảng là đã có luồng gửi báo cáo. Báo cáo ngoài tin cần thiết kế target rõ và được duyệt trước khi mở rộng.

### 7.6. `audit_logs` — ADM-07, Q-08

| Trường | Kiểu | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| id | `BIGINT` | NN, AUTO_INCREMENT | PK. |
| actor_user_id | `CHAR(36)` | NULL | FK → app_users.id; NULL cho tác vụ hệ thống được phép. |
| action | `VARCHAR(100)` | NN | Mã hành động có danh sách kiểm soát. |
| target_type | `VARCHAR(60)` | NN | Loại đối tượng. |
| target_id | `VARCHAR(64)` | NULL | Định danh target dạng logical reference, **không phải FK đa hình**. |
| detail | `JSON` | NULL | Nội dung tối thiểu đã lọc bí mật/PII, không full row snapshot của CV/chat. |
| correlation_id | `VARCHAR(64)` | NULL | Liên kết request/log nếu được dùng. |
| created_at | `DATETIME(6)` | NN | Thời điểm thao tác. |

Index `(actor_user_id,created_at,id)`, `(target_type,target_id,created_at,id)`; không tạo index cho mọi trường JSON. Audit append-only ở mức ứng dụng/quyền vận hành được thiết kế, không tuyên bố chống sửa tuyệt đối chỉ nhờ bảng. Target reference không bảo đảm target còn tồn tại; FK actor không tự cấp quyền admin. Giới hạn 30 dòng demo chỉ là hiển thị, không phải retention.

### 7.7. `ai_settings` — ADM-09, Q-07

| Trường | Kiểu | NULL/default | Khóa/ý nghĩa |
| --- | --- | --- | --- |
| feature | `VARCHAR(32)` | NN | PK; định danh tính năng. |
| enabled | `BOOLEAN` | NN | Bật/tắt theo chính sách được duyệt; không tự chọn default production. |
| score_threshold | `TINYINT UNSIGNED` | NULL | Nếu dùng cho screening, CHECK 0–100; không áp vào chat tự do. |
| skill_weight_percent | `TINYINT UNSIGNED` | NULL | Nếu dùng công thức trọng số, CHECK 0–100; miền nghiệp vụ cụ thể chờ Q-07. |
| updated_by_user_id | `CHAR(36)` | NN | FK → app_users.id; quyền admin tại service. |
| updated_at | `DATETIME(6)` | NN | Cập nhật. |
| row_version | `BIGINT` | NN, 0 | Chống ghi đè thay đổi. |

Index hỗ trợ FK updated_by_user_id. Không lưu API key trong bảng này; provider/model/quota chưa được quyết định không tự thêm hàng loạt cấu hình dự phòng. Snapshot tham số áp dụng nằm trong cv_analyses, không đọc ngược giá trị ai_settings mới để giải thích điểm cũ. Không seed ngưỡng/trọng số demo thành chính sách thật; precedence toàn cục/từng lần và tác động bật/tắt chờ Q-07.

## 8. Index, constraint và kiểm soát đồng thời

### 8.1. Phân biệt ràng buộc DB với nghiệp vụ

| Quy tắc | Ràng buộc đề xuất / hiện có | Phần service vẫn phải kiểm tra |
| --- | --- | --- |
| Email/token/bookmark hiện tại không trùng | UK đã có trong V1/V2 | Chuẩn hóa email, quyền, hạn token, điều kiện tin. |
| CV mặc định/đơn cùng chủ CV | Composite FK tới cv_files(id,owner_user_id) — PROPOSED | Role, CV READY, quyền tải và chính sách xóa. |
| Cùng ý định không bị thực hiện lại | UK submission/request/turn key — PROPOSED | Payload hash khớp, pending/unknown, phân biệt retry với ý định mới. |
| Một đơn mỗi user/tin | **Chưa quyết định**, không thêm UK này mặc định | Q-05 chốt nộp lại/rút đơn; cần enforce nhất quán và chống đồng thời sau khi duyệt. |
| Trạng thái/score/size/token count hợp lệ | CHECK tập giá trị và miền số khi được duyệt | Chuyển trạng thái hợp lệ, JSON schema, thời điểm và vai trò ở bảng khác. |
| Claim worker và cập nhật cạnh tranh | row_version/lease_token, cập nhật có điều kiện — PROPOSED | Lease hết hạn, tác vụ đã gọi provider, xử lý UNKNOWN và đối soát. |
| Một lịch không chồng lịch khác | Không suy ra từ unique starts_at | Phạm vi NTD/công ty, múi giờ và thời lượng theo Q-06. |
| Chỉ admin duyệt/khóa user | FK actor chỉ bảo đảm user tồn tại | Role/quyền thật, không chỉ hidden button hoặc actor id client gửi. |

CHECK của cột nullable cần được thiết kế cho NULL có chủ đích, chẳng hạn score chưa biết; không dùng CHECK để ép dữ liệu cũ thành giá trị giả. Chỉ kiểm tra cấu trúc/giá trị JSON không giải quyết quyền sở hữu. Các FK/UK phụ trợ composite được nêu trong từng bảng cần có trong migration mới khi triển khai, không bỏ qua vì entity chỉ khai báo scalar ID.

### 8.2. Index theo truy vấn, không thêm hàng loạt

Các index mới đã gắn với mục đích cụ thể trong từ điển từng bảng: owner + thời gian cho lịch sử, target + trạng thái cho xử lý, status + thời điểm retry cho worker. Index FK phải có cột dẫn đầu phù hợp; tránh tạo thêm index đơn đã được PK/UK/composite index bao phủ. Không thêm index JSON hoặc FULLTEXT nếu chưa có truy vấn và đo đạc.

Hiện catalog tìm contains và có count/group; index location/publication không chứng minh mọi truy vấn đã nhanh. JPA EntityGraph/batch load là chiến lược fetch, không phải index DB. Khi có môi trường được phép phải đo kế hoạch truy vấn/tải với dữ liệu đại diện; tác vụ tạo tài liệu này không chạy SQL đo đạc hoặc kiểm tra metadata runtime.

Nguồn truy vấn hiện tại: [JobPostingRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/JobPostingRepository.java), [CompanyRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/CompanyRepository.java), [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).

## 9. Quan hệ và ERD Mermaid

ERD chỉ hiển thị cột khóa và một số cột tiêu biểu; từ điển mục 2–7 mới là danh sách trường/NULL/default đầy đủ. Quan hệ owner/role không được suy ra chỉ từ hình. Sơ đồ đề xuất không phải hiện trạng database.

### 9.1. HIỆN CÓ — Sáu bảng V1/V2

```mermaid
erDiagram
    app_users ||--o{ email_verification_tokens : co_token
    app_users ||--o{ saved_jobs : luu_viec
    companies ||--o{ job_postings : dang_tin
    job_postings ||--o{ job_skills : co_ky_nang
    job_postings ||--o{ saved_jobs : duoc_luu
    app_users {
        char id PK
        varchar email UK
        varchar account_type
        varchar status
    }
    email_verification_tokens {
        char id PK
        char user_id FK
        char token_hash UK
        datetime expires_at
        datetime used_at
    }
    companies {
        bigint id PK
        varchar name
    }
    job_postings {
        bigint id PK
        bigint company_id FK
        boolean published
        datetime expires_at
    }
    job_skills {
        bigint job_id PK, FK
        int skill_order PK
        varchar skill
    }
    saved_jobs {
        bigint id PK
        char user_id FK
        bigint job_id FK
    }
```

Chưa có đường quan hệ user–company trong ERD hiện tại. User–job qua saved_jobs là N:M với unique cặp; không phải ứng tuyển. EmailVerificationToken ManyToOne LAZY; Company của JobPosting ManyToOne LAZY; SavedJob scalar field vẫn có FK ở SQL.

### 9.2. BỔ SUNG — PROPOSED cho CV, đơn và AI/chat

```mermaid
erDiagram
    app_users ||--o| candidate_profiles : ho_so
    app_users ||--o{ cv_files : so_huu
    cv_files o|--o| candidate_profiles : cv_mac_dinh_cung_owner
    app_users ||--o{ applications : ung_tuyen
    job_postings ||--o{ applications : nhan_don
    cv_files ||--o{ applications : cv_luc_nop
    applications ||--o{ cv_analyses : cac_lan_cham
    app_users ||--o{ cv_analyses : yeu_cau_cham
    app_users ||--o{ chat_sessions : so_huu_chat
    job_postings o|--o{ chat_sessions : pham_vi_tuy_chon
    chat_sessions ||--o{ chat_messages : co_tin_nhan
    app_users ||--o{ ai_usage_logs : actor
    cv_analyses o|--o{ ai_usage_logs : lan_goi_cv
    chat_messages o|--o{ ai_usage_logs : lan_goi_chat
    candidate_profiles {
        char user_id PK, FK
        bigint default_cv_id FK
    }
    cv_files {
        bigint id PK
        char owner_user_id FK
        varchar object_key
        varchar storage_status
    }
    applications {
        bigint id PK
        bigint job_id FK
        char candidate_user_id FK
        bigint cv_file_id FK
        char submission_key
    }
    cv_analyses {
        bigint id PK
        bigint application_id FK
        char requested_by_user_id FK
        char request_key
        varchar status
        json result_json
    }
    chat_sessions {
        bigint id PK
        char owner_user_id FK
        bigint job_id FK
    }
    chat_messages {
        bigint id PK
        bigint session_id FK
        char turn_key
        varchar role
    }
    ai_usage_logs {
        bigint id PK
        char user_id FK
        bigint cv_analysis_id FK
        bigint chat_message_id FK
    }
```

Cardinality default CV là 0..1 ở mỗi phía nhờ một hồ sơ/user và FK cùng chủ; một CV có thể được nhiều đơn của chủ đó tham chiếu. Quan hệ cv_analyses/chat_messages tới usage là hai FK nullable với CHECK XOR, không cho một usage thuộc cả hai hoặc không thuộc nguồn nào. Composite FK cùng owner ở hồ sơ/đơn phải đọc kèm mục 4, không được thay bằng các FK đơn chỉ vì hình vẽ rút gọn.

### 9.3. CÓ ĐIỀU KIỆN — PROPOSED cho phần hỗ trợ

```mermaid
erDiagram
    app_users ||--o{ password_reset_tokens : reset
    job_categories o|--o{ job_postings : phan_loai
    job_postings ||--o{ job_skill_links : danh_sach_moi
    skills ||--o{ job_skill_links : ky_nang
    applications ||--o{ interviews : lich_phong_van
    app_users ||--o{ interviews : tao_lich
    companies o|--o{ moderation_decisions : duyet_cong_ty
    job_postings o|--o{ moderation_decisions : duyet_tin
    app_users ||--o{ moderation_decisions : admin_quyet_dinh
    job_postings ||--o{ violation_reports : bi_bao_cao
    app_users o|--o{ violation_reports : nguoi_gui
    app_users o|--o{ violation_reports : nguoi_xu_ly
    app_users o|--o{ audit_logs : actor_tuy_chon
    app_users ||--o{ ai_settings : cap_nhat
```

moderation_decisions có XOR company/job. audit_logs.target_id là logical reference nên không vẽ FK giả tới mọi bảng. Sơ đồ không vẽ owner_user_id của companies thành quan hệ đã chốt; phương án một chủ hay membership vẫn chờ Q-02. Chuẩn hóa kỹ năng trong sơ đồ hỗ trợ không xóa quan hệ job_skills hiện tại.

## 10. Kế hoạch migration — PROPOSED, không thực thi

### 10.1. Nguyên tắc bảo toàn

Giữ nguyên V1/V2 và checksum; không tạo lại database, không dùng clean/ddl-auto update hoặc chỉnh bảng lịch sử Flyway. Migration kế tiếp chỉ được viết sau khi duyệt thiết kế và kiểm tra phiên bản thực tế; số V3… dưới đây là thứ tự tham khảo, không phải file đã tạo hoặc số version đã được giữ chỗ.

Không xóa, rename, đổi PK/FK hoặc ép kiểu dữ liệu cũ để khớp sơ đồ mới. Chọn chiến lược mở rộng → kiểm chứng/backfill có nguồn → chuyển ứng dụng; không tự làm bước xóa cấu trúc cũ trong tài liệu này. Tách schema migration với thao tác backfill cần rà dữ liệu để dễ kiểm soát và khôi phục.

### 10.2. Thứ tự theo phụ thuộc

| Đợt tham khảo | Phạm vi | Điều kiện trước triển khai |
| --- | --- | --- |
| V3+ tài khoản/doanh nghiệp/tin | Các cột nullable/row_version trên bảng cũ; quan hệ owner sau Q-02; mở rộng role khi sẵn sàng | Q-01/02/03; không tự gán owner hoặc duyệt record legacy. |
| Đợt CV/hồ sơ | cv_files trước; candidate_profiles sau, gồm composite FK default CV | Q-03/04; private storage và validation đã có thiết kế; không tạo blob demo. |
| Đợt ứng tuyển | applications và composite FK cùng owner | Q-05: trạng thái, nộp lại/unique nghiệp vụ, CV snapshot/consent; không tự nhập bookmark thành đơn. |
| Đợt AI/chat | cv_analyses, chat_sessions, chat_messages trước; ai_usage_logs sau vì tham chiếu cả hai nguồn | Q-07; contract, task lifecycle, quota/unknown, retention được duyệt. |
| Đợt hỗ trợ chọn lọc | Token reset, danh mục/link mới, moderation, audit, settings, lịch và báo cáo | Theo chức năng MVP được duyệt; category trước category_id FK; application trước interview. |

Không có vòng FK giữa hồ sơ và CV: cv_files tham chiếu app_users; candidate_profiles tham chiếu app_users và cv_files. Nếu chọn một mô hình khác phải kiểm tra lại thứ tự tạo/constraint. Chưa chạy bất kỳ đợt nào trong tác vụ này.

### 10.3. Backfill có kiểm chứng, không suy diễn dữ liệu

- Companies hiện không biết owner/ngày tạo: giữ NULL, lập danh sách cần xác nhận; không gán tất cả công ty cho admin hoặc NTD đầu tiên.
- Tin hiện có published/hạn tuyển nhưng chưa có lịch sử duyệt: bảo toàn khả năng đọc hiện tại khi bổ sung cột; không coi published=true là bằng chứng đã được một admin duyệt. Quyết định chuyển sang workflow mới cần được ghi nhận riêng.
- job_skills được đối chiếu theo từng `(job_id,skill_order)`, giữ chuỗi gốc và trùng lặp; nếu map tên danh mục cần xử lý các trường hợp hoa/thường/dấu trước khi bật unique. Reader/writer mới chỉ chuyển sau khi so khớp danh sách, số tin distinct và thứ tự.
- Không tạo hồ sơ/CV/đơn/điểm AI/chat giả từ Mockups. Không dùng saved_jobs làm applications hoặc biến tên file mẫu thành object đã tồn tại.
- Không đặt cờ consent cho dữ liệu cũ thay người dùng; không gán token count/chi phí NULL thành 0. Timestamp thiếu nguồn vẫn NULL.

### 10.4. Tương thích ứng dụng và rollback

Thêm ADMIN cần thay CHECK bằng ràng buộc mới vẫn chấp nhận đầy đủ role cũ, qua migration mới được duyệt; không sửa V1. Chỉ tạo tài khoản role mới khi Java enum, login/authorization và frontend Zod đọc được nó. Rollback về phiên bản không hiểu ADMIN không tự an toàn; không đổi admin thành employer để né lỗi hoặc làm mất quyền theo dữ liệu.

Khóa tài khoản bằng locked_at cần logic auth/phiên riêng, không chỉ thêm cột; source hiện chỉ kiểm tra ACTIVE nên thêm metadata lock không tự chặn được phiên. Tương tự, thêm publication_status không tự thay truy vấn hiện có: phải rà mọi caller và writer, giữ published/hạn tuyển nhất quán theo workflow được duyệt.

Các cột mới nullable giúp không bắt buộc backfill giả để ứng dụng cũ chạy; không thêm default vào bảng cũ rồi để Hibernate writer cũ âm thầm tạo dữ liệu sai nghĩa. Không đổi NOT NULL/UNIQUE trước khi kiểm tra dữ liệu và tác động lên writer. FK/UK mới cần kiểm thử nâng cấp từ snapshot dữ liệu hiện tại trong môi trường thử nghiệm.

Rollback ưu tiên phiên bản ứng dụng còn tương thích và vô hiệu hóa tính năng mới, giữ bảng/cột/dữ liệu đã ghi. Không cung cấp down migration xóa bảng/cột hoặc xóa hàng để quay về schema cũ. Backup/restore MySQL và object storage cần được kiểm chứng trước migration có dữ liệu thật; restore không được mặc định ghi đè dữ liệu mới phát sinh mà chưa có phương án được duyệt.

### 10.5. Checklist kiểm chứng sau khi được phép triển khai

1. Đối chiếu migration history/schema thật và backup; hiện tài liệu mới xác minh từ file.
2. Tạo môi trường Testcontainers/staging riêng; thử DB mới và đường nâng cấp giữ đủ bản ghi, ID, FK, email/token/bookmark.
3. Chạy test hồi quy auth/catalog và test ràng buộc mới: CV khác owner, default CV cạnh tranh, nộp/chấm/chat retry đồng thời, chuyển trạng thái với row_version và lease cũ.
4. Kiểm tra lỗi object ghi thành công nhưng DB lỗi; xử lý file mồ côi không ảnh hưởng object còn tham chiếu; test xóa có chính sách, không cascade dữ liệu ngoài phạm vi.
5. Kiểm tra query/index trên dữ liệu đại diện, NULL/legacy và JSON sai cấu trúc; không tuyên bố migration hoặc performance đạt khi chỉ đọc DDL.

Nguồn kiểm thử hiện có: [RegistrationApiTest](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java). Chúng chưa được chạy lại trong tác vụ tạo tài liệu này.

## 11. Bảo mật và quyền riêng tư dữ liệu

### 11.1. Phân loại và kiểm soát truy cập

| Dữ liệu | Cách xử lý hiện có/đề xuất |
| --- | --- |
| Tài khoản/password/token | HIỆN CÓ: PBKDF2, token hash, không trả credentials; giữ bí mật DB/Redis trong env. Không chép giá trị secrets vào docs hoặc frontend. |
| CV, hồ sơ, đơn | PROPOSED: private object, metadata owner và FK cùng chủ; mọi đọc/tải/sửa qua service kiểm tra phiên/role/ownership. ID và object key không phải quyền truy cập. |
| Kết quả AI | PROPOSED: cùng quyền với hồ sơ nguồn, kiểm tra dữ liệu gửi ra provider và consent; không log CV thô hoặc raw output chứa PII. Snapshot/JSON chỉ giữ nội dung có mục đích được duyệt. |
| Chat | PROPOSED: owner riêng, giới hạn context gửi model, không tự cho admin đọc hoặc sử dụng transcript vào mục đích khác. Tin tham chiếu đã hết hạn không mở quyền đọc nội dung không công khai. |
| Audit/usage | PROPOSED: ghi tối thiểu, quyền vận hành riêng, log không chứa secrets/CV/chat nguyên văn; usage không là quyền truy cập nội dung. |
| Công ty/tin | Chỉ dữ liệu được cho công khai theo published/hạn tuyển; thông tin owner/reviewer, liên kết phòng họp và khiếu nại không mặc nhiên public. |

FK chỉ bảo đảm tham chiếu, không bảo đảm user ACTIVE, vai trò CANDIDATE/EMPLOYER/ADMIN hoặc quyền công ty. Các kiểm tra đó nằm tại service/authorization; không dựa vào userId/role từ client, tên ứng viên hoặc UI đã ẩn nút.

### 11.2. Giảm dữ liệu và retention — PROPOSED

Không lưu CV binary/raw extraction vào MySQL mặc định, không ghi họ tên/email vào object key, không giữ raw provider request/response trong usage. CV và result/chat JSON vẫn có thể chứa dữ liệu cá nhân; hash không biến mọi dữ liệu thành ẩn danh. Chỉ gửi/giữ dữ liệu cần thiết theo chính sách đã duyệt; không mặc định nhận consent cho cả đời tài khoản vì một lần nộp đơn.

Phải chốt thời hạn giữ CV/đơn/chat/AI/audit/token, yêu cầu xóa và ảnh hưởng backup trước production. Soft-delete hoặc giữ tombstone để bảo toàn FK không đồng nghĩa đã xóa nội dung cá nhân. Quy trình xóa được phép cần kiểm tra object, metadata, snapshot AI/chat và bản sao có liên quan; có bằng chứng hoàn tất/lỗi, không cascade tự động hoặc giữ PII vô hạn vì có FK.

Thiết kế purge có thể cần xóa hoặc làm rỗng nội dung, ẩn danh owner/actor theo chính sách và xử lý phụ thuộc từ con đến cha; đây là công việc tương lai cần duyệt riêng. Không thực hiện xóa, nới FK hoặc backfill ẩn danh trên dữ liệu hiện tại trong tác vụ này. Cũng không tự tạo API export/delete tài khoản từ một ghi chú retention.

### 11.3. Hạ tầng và dữ liệu nhạy cảm

Nguồn cấu hình hiện tại dùng MySQL/Redis mật khẩu, cổng loopback, volume local và private env; chưa phải bằng chứng encryption-at-rest, TLS hoặc backup production đã được bật. Khi triển khai thật cần mạng riêng/quyền DB tối thiểu, HTTPS và đường truyền tới storage/provider phù hợp, bí mật được quản lý, backup có kiểm soát truy cập và thử restore theo Q-09. Không cài/chọn sản phẩm mới trong tài liệu này.

Nguồn: [application.yml](../Backend/src/main/resources/application.yml), [compose.yml](../Backend/compose.yml), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [init_env.py](../Backend/scripts/init_env.py), [ARCHITECTURE](./ARCHITECTURE.md).

### 11.4. Các quyết định cần duyệt trước migration mới

| Quyết định còn mở | Tác động schema |
| --- | --- |
| Q-01/02: token phục hồi, role/lock/phiên, cardinality công ty | Token reset, CHECK role, locked_at; owner đơn hay membership. |
| Q-03: giới hạn hồ sơ/tin, workflow duyệt, ngành nghề/kỹ năng | Độ dài/NULL trường mới, publication_status, decision version, collation/unique danh mục; có cần phiên bản tin hay không. |
| Q-04/05: immutable CV, xóa hồ sơ đã nộp, ứng tuyển lại/trạng thái | CV mặc định/composite FK, snapshot CV/tin, UK trùng nghiệp vụ và khả năng sửa đơn. |
| Q-06: lịch gắn đơn hay mời ngoài đơn, múi giờ/thời lượng | Quan hệ interview, trường thời gian và cơ chế chống chồng lịch. |
| Q-07: consent, contract AI, chấm lại/chat/khách/config | Miền điểm/JSON schema, task state/lease, replay key, owner chat và retention/context. |
| Q-08/09/10: phạm vi quản trị/MVP, báo cáo, vận hành/retention | Những bảng hỗ trợ thực sự cần tạo, index đo được, nguồn cost/audit và quy trình xóa/restore. |

Chỉ sáu bảng ở mục 2 là hiện có trong migration. Mục 3–11 trình bày thiết kế bổ sung/cập nhật để kiểm duyệt, không phải thông báo đã nâng schema. File duy nhất được tạo là `docs/DATABASE.md`; V1/V2, source, SPEC, ARCHITECTURE và database được giữ nguyên trong tác vụ này.

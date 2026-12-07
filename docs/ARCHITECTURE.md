# JobConnect — Kiến trúc hệ thống

Phiên bản: 1.0. Ngày lập: 03/12/2026.

Tài liệu dựa trên [SPEC đã được phê duyệt](./SPEC.md), [AGENTS](./AGENTS.md), [README dự án](./README.md), [Backend README](../Backend/README.md), [Frontend README](../Frontend/README.md) và mã nguồn trong workspace hiện tại, gồm cả thay đổi chưa commit. Mục đích là mô tả hệ thống đang có và hướng mở rộng cần thiết, không triển khai thay đổi.

Quy ước xuyên suốt:

- **HIỆN CÓ:** xác minh trực tiếp từ source/config/test, chưa đồng nghĩa đã chạy kiểm chứng runtime trong lần viết tài liệu này.
- **DEMO:** chỉ có trong Mockups, không phải nghiệp vụ backend hoặc dữ liệu production.
- **PROPOSED:** kiến trúc mở rộng được đề xuất, chưa có trong source; các chính sách còn mở tại Q-01…Q-10 của SPEC vẫn cần quyết định. Việc duyệt SPEC không tự điền đáp án cho các mục này.
- **CẦN KIỂM CHỨNG:** thuộc tính vận hành, hiệu năng hoặc bảo mật chưa có bằng chứng chạy thực tế.

Tài liệu không yêu cầu viết lại các phần đã có, đổi stack, thêm dependency hoặc tạo mọi module đề xuất cùng lúc. Không có API/schema mới nào dưới đây được coi là đã triển khai.

## 1. Kiến trúc tổng thể hệ thống

### 1.1. HIỆN CÓ — Web frontend và backend monolith

```mermaid
flowchart LR
    Browser["Trình duyệt: React và TanStack Query"] -->|"Trang và API cùng origin"| Next["Next.js App Router / proxy"]
    Next -->|"Các đường dẫn API đã cấu hình"| Backend["Spring Boot monolith"]
    Backend -->|"JPA / JDBC và Flyway"| MySQL["MySQL: dữ liệu nghiệp vụ"]
    Backend -->|"Spring Session và CSRF trong phiên"| Redis["Redis: phiên đăng nhập"]
    Backend -->|"SMTP xác thực email"| Mailpit["Mailpit: hộp thư local"]
    Demo["Mockups: HTML / CSS / JavaScript"] --> DemoState["State demo / sessionStorage"]
    RustFS["RustFS profile files: chưa tích hợp nghiệp vụ"]
```

- **Next.js** phục vụ giao diện, routing, metadata, CSS và proxy API; không chứa service truy cập MySQL/Redis hoặc logic tuyển dụng riêng.
- **Spring Boot** là nơi kiểm tra dữ liệu, xác thực/phân quyền, xử lý nghiệp vụ, giao dịch và truy cập hạ tầng.
- **MySQL** lưu tài khoản, token xác thực, công ty, tin tuyển dụng, kỹ năng tin và bookmark. **Redis** lưu phiên, không thay database nghiệp vụ và chưa là hàng đợi AI.
- **Mailpit** nhận email kiểm thử, không chuyển thư tới hộp thư Internet thật. **RustFS** đã có cấu hình chạy tùy chọn nhưng chưa nhận/lưu CV từ ứng dụng.
- **Mockups** độc lập với hai ứng dụng; không có kết nối tới backend. Không nối state demo vào dữ liệu thật để lấp trạng thái rỗng.

Nguồn: [compose.yml](../Backend/compose.yml), [application.yml](../Backend/src/main/resources/application.yml), [Next rewrites](../Frontend/next.config.mjs), [mockups.js](../Mockups/assets/mockups.js), [mockups-pages.js](../Mockups/assets/mockups-pages.js).

### 1.2. PROPOSED — Mở rộng trong cùng kiến trúc

Tiếp tục monolith theo nghiệp vụ và lớp. Bổ sung từng khả năng hồ sơ, CV, ứng tuyển, quản trị và AI bên trong backend; frontend gọi API theo cùng cơ chế proxy/session. Tận dụng MySQL cho metadata/trạng thái, RustFS cho nội dung file nếu được duyệt, Redis cho phiên và công cụ HTTP phía Java khi tích hợp nhà cung cấp AI.

Không đề xuất microservices, broker riêng, vector database, search engine, JWT, SPA framework khác hoặc hệ thống state management mới. Chỉ đánh giá bổ sung khi có yêu cầu và bằng chứng kiến trúc hiện tại không đáp ứng. Định dạng CV/parser, provider/model AI, quy mô và môi trường production vẫn chưa được chọn.

Tham chiếu: SPEC EMP-01…06, CAND-04…09, ADM-01…10, AI-CV-05, AI-JOB-03 và mục 12.

## 2. Công nghệ đang sử dụng

| Thành phần | HIỆN CÓ | Vai trò và giới hạn |
| --- | --- | --- |
| Ngôn ngữ/build backend | Java 21, Maven; Spring Boot parent 4.1.3 | Một ứng dụng JVM, không có các dịch vụ Java độc lập khác. |
| HTTP/backend | Spring MVC, Bean Validation | REST/JSON; request DTO và lỗi theo quy ước hiện có. |
| Xác thực | Spring Security, PBKDF2, Spring Session Data Redis | Cookie + CSRF; không dùng JWT, OAuth thật chưa có. |
| Persistence | Spring Data JPA/Hibernate, MySQL 8.4, Flyway | `ddl-auto=validate`, `open-in-view=false`, Flyway clean bị tắt. |
| Phiên | Redis 7.4 Alpine | Namespace `jobconnect:sessions`, timeout mặc định 30 phút không hoạt động. |
| Email local | Spring Mail, Mailpit v1.32.0 | SMTP gửi thư xác thực; chưa có outbox/retry. |
| Object storage tùy chọn | RustFS 1.0.3, tương thích S3 | Profile `files`, volume riêng; chưa có storage service hoặc API CV. |
| Frontend | Next.js 16.4.6, React/React DOM 19.3.0 | App Router, JavaScript/JSX, CSS thuần; không phải Vite/TypeScript/Tailwind. |
| Server state/form validation | TanStack Query 5, Zod 4.6.7 | Query/mutation, kiểm tra payload và phản hồi API; không lưu cache xuống browser storage. |
| Runtime/package manager FE | Node.js ≥22.18.0, npm và package-lock | Scripts hiện có: dev, build, start, test; chưa có script lint. |
| Kiểm thử | Node Test Runner; Spring Boot Test, MockMvc, Mockito, Testcontainers | Có test logic/API, chưa có bộ browser E2E hoặc đánh giá AI thật. |
| Đóng gói backend | Docker build nhiều stage | Maven/JDK build, JRE 21 runtime, user riêng không phải root. |

Nguồn phiên bản và dependency: [pom.xml](../Backend/pom.xml), [package.json](../Frontend/package.json), [package-lock.json](../Frontend/package-lock.json), [compose.yml](../Backend/compose.yml), [Dockerfile](../Backend/Dockerfile). Việc một công nghệ xuất hiện trong đề xuất không có nghĩa dependency tương ứng đã được cài.

## 3. Cấu trúc thư mục frontend và backend

### 3.1. HIỆN CÓ — Backend

```text
Backend/
├── src/main/java/com/jobconnect/
│   ├── JobConnectApplication.java
│   ├── auth/
│   │   ├── config/       Security, cookie, encoder, Clock và AuthProperties
│   │   ├── controller/   RegistrationController, LoginController
│   │   ├── dto/          Payload, validation, thông tin tài khoản công khai
│   │   ├── entity/       UserAccount, EmailVerificationToken và enum
│   │   ├── repository/   Tài khoản, token
│   │   └── service/      Registration, Login, Token, Mail
│   ├── jobs/
│   │   ├── controller/   JobCatalogController
│   │   ├── dto/          HomeResponse, JobResponse, JobFiltersResponse
│   │   ├── entity/       Company, JobPosting, SavedJob
│   │   ├── repository/   Company, JobPosting, SavedJob
│   │   └── service/      JobCatalogService
│   └── common/           ApiError, ApiException, ApiExceptionHandler
├── src/main/resources/
│   ├── application.yml
│   └── db/migration/     V1 tài khoản/token; V2 danh mục/bookmark
├── tests/java/com/jobconnect/
│   ├── auth/            RegistrationApiTest
│   └── jobs/            HomeApiTest
├── scripts/init_env.py
├── pom.xml
├── compose.yml
└── Dockerfile
```

Test source nằm trong `Backend/tests/java`, được Maven khai báo riêng. Chưa có mapper module; service hiện chuyển entity sang DTO trực tiếp. Không tạo mapper/interface/layer mới chỉ để đồng nhất hình thức. Nguồn: [Backend source](../Backend/src/main/java/com/jobconnect), [pom.xml](../Backend/pom.xml).

### 3.2. HIỆN CÓ — Frontend và tài liệu

```text
Frontend/
├── src/
│   ├── app/                   Layout, Providers và các page App Router
│   │   ├── page.jsx            /
│   │   ├── tim-viec-lam/       /tim-viec-lam
│   │   ├── dang-ky/            /dang-ky
│   │   ├── dang-nhap/          /dang-nhap
│   │   └── xac-thuc-email/     /xac-thuc-email
│   ├── components/            Auth forms, Home, JobSearch, card/dialog, layout
│   ├── auth-api.js            HTTP, CSRF, auth API và AuthApiError
│   ├── jobs-api.js            Hợp đồng jobs, URL filters, formatSalary
│   ├── use-job-bookmarks.js   Phiên và bookmark theo tài khoản
│   ├── registration*.js       Schema/payload và mutation đăng ký
│   ├── login*.js              Schema/payload và mutation đăng nhập
│   ├── App.jsx                Bố cục đăng ký/đăng nhập
│   └── styles.css, home.css, jobs.css
├── public/images/             Logo Google và hình minh họa
├── tests/                     Sáu file test .mjs
├── next.config.mjs
├── jsconfig.json
├── package.json
└── package-lock.json

Mockups/                       19 màn hình, index và assets dùng chung
docs/                          AGENTS.md, README.md, SPEC.md, ARCHITECTURE.md
```

Page của trang chủ/tìm việc đọc `searchParams` rồi truyền vào Client Component. Dữ liệu nghiệp vụ được component gọi qua TanStack Query; chưa có server prefetch/dehydrate cache được triển khai. `Providers` giữ một QueryClient ổn định trong vòng đời component. Chi tiết tin là native dialog với query `job`, chưa có route chi tiết độc lập.

Nguồn: [App Router](../Frontend/src/app), [Providers](../Frontend/src/app/providers.jsx), [Home](../Frontend/src/components/Home.jsx), [JobSearch](../Frontend/src/components/JobSearch.jsx), [JobDetailDialog](../Frontend/src/components/JobDetailDialog.jsx).

### 3.3. PROPOSED — Nguyên tắc mở rộng thư mục

Giữ package gốc `com.jobconnect`, thêm nhóm nghiệp vụ chỉ khi bắt đầu chức năng tương ứng. Trong mỗi nhóm tiếp tục controller/service/repository/entity/dto theo nhu cầu. Không di chuyển `auth`/`jobs` hoặc đổi tên entity/bảng hiện có để khớp một sơ đồ đích.

Frontend bổ sung page và component theo App Router hiện tại, dùng lại Brand, Icon, layout, card/dialog, query provider và HTTP/CSRF. Tên package/page/API của module mới cần thống nhất khi thiết kế chức năng, không được suy ra là đã có từ cây thư mục đề xuất.

## 4. Phân chia module và trách nhiệm

### 4.1. HIỆN CÓ — Module backend

| Module | Trách nhiệm | Không đảm nhiệm |
| --- | --- | --- |
| `auth` | Đăng ký, chuẩn hóa danh tính, password hashing, token/email, xác thực mật khẩu/vai trò/trạng thái, đọc tài khoản, cấu hình Security/Session/CSRF | Hồ sơ nghề nghiệp, quản trị admin, OAuth, phục hồi mật khẩu, quyền đọc CV. |
| `jobs` | Đọc trang chủ/tin/bộ lọc, tìm kiếm/phân trang/sắp xếp, điều kiện công khai, lưu/bỏ lưu theo ứng viên | Đăng/sửa/duyệt tin, sở hữu doanh nghiệp, CV/ứng tuyển hoặc AI. |
| `common` | Kiểu lỗi nghiệp vụ và ánh xạ exception sang JSON/HTTP | Business logic của module khác, AI parser hoặc lớp tích hợp bên ngoài chung chung. |

Logout hiện do `LogoutFilter` của Spring Security xử lý, không có LogoutController riêng. `Clock` UTC được khai báo trong cấu hình auth và dùng cả ở jobs; ghi nhận dependency này, chưa cần refactor vị trí bean.

Nguồn: [auth](../Backend/src/main/java/com/jobconnect/auth), [jobs](../Backend/src/main/java/com/jobconnect/jobs), [common](../Backend/src/main/java/com/jobconnect/common).

### 4.2. HIỆN CÓ — Nhóm frontend

| Nhóm | Trách nhiệm và thành phần dùng chung |
| --- | --- |
| Auth | App, RegisterForm, LoginForm, LoginSession, EmailVerification; Zod schemas và mutation options. |
| Tuyển dụng công khai | Home, JobSearch; RecruitmentLayout, JobSearchForm, JobCard, CompanyLogo, JobDetailDialog. |
| Dữ liệu và phiên | `auth-api.js`, `jobs-api.js`, `use-job-bookmarks.js`; session query `['auth','me']`, bookmark query gắn ID tài khoản. |
| Trình bày | Brand, Icon, CareerIllustration và CSS; hình CV/98% trong minh họa không phải kết quả AI. |
| Mockups | Global state, template và thao tác mô phỏng; không là nguồn quyền hoặc dữ liệu sản phẩm. |

Nguồn: [components](../Frontend/src/components), [auth-api.js](../Frontend/src/auth-api.js), [jobs-api.js](../Frontend/src/jobs-api.js), [bookmark hook](../Frontend/src/use-job-bookmarks.js), [Mockups assets](../Mockups/assets).

### 4.3. PROPOSED — Nhóm nghiệp vụ còn thiếu

Các tên dưới đây mô tả ranh giới trách nhiệm, chưa bắt buộc tạo package tương ứng ngay.

| Nhóm đề xuất | Trách nhiệm | Tái sử dụng và SPEC |
| --- | --- | --- |
| Hồ sơ ứng viên | Hồ sơ, metadata CV, CV mặc định và thao tác file theo chủ sở hữu | `auth` xác định danh tính; storage xử lý nội dung file. CAND-05/06. |
| Doanh nghiệp | Hồ sơ công ty, liên kết tài khoản–công ty và quyền quản lý | Mở rộng Company hiện có, không tạo mô hình công ty thứ hai. EMP-01, Q-02. |
| Quản lý tin | Tạo/sửa/đóng và duyệt tin | Mở rộng `jobs` và JobPosting; dùng lại điều kiện đọc/tìm kiếm. EMP-02/03, ADM-03. |
| Ứng tuyển | Gắn ứng viên, tin, CV; trạng thái đơn, quyền NTD xem và quyết định thủ công | Dùng auth/jobs/hồ sơ; không để AI tự thay quyết định tuyển dụng. CAND-07/08, EMP-04. |
| Phỏng vấn | Tạo/hủy lịch, phản hồi người nhận | Cùng bản ghi/trạng thái cho hai vai trò; không hai hệ thống lịch độc lập. CAND-09, EMP-05, Q-06. |
| Quản trị | Điều phối user, kiểm duyệt, danh mục, thống kê, audit theo quyền admin | Tái sử dụng service nghiệp vụ sở hữu dữ liệu; không truy cập tùy ý mọi CV/chat. ADM-01…10. |
| Storage | Giao tiếp object storage, ghi/đọc/xóa object và metadata kỹ thuật cần thiết | RustFS đã có hạ tầng local; chưa chọn dependency/adapter framework. |
| AI | Đọc/trích xuất và đánh giá CV, trợ lý tìm việc, kiểm tra output, trạng thái xử lý và usage | Chỉ phía backend; dùng lại dữ liệu và điều kiện công khai. AI-CV-05, AI-JOB-03. |

Không tách thêm module user chỉ để sao chép tài khoản khỏi auth. Ranh giới CV metadata, đơn và quyền sở hữu cần chốt theo Q-02/04/05 trước khi chọn entity/migration mới. Những quyết định nghiệp vụ đó không được giải quyết ngầm bằng tên package.

## 5. Quan hệ và dependency giữa các module

### 5.1. HIỆN CÓ — Dependency trực tiếp

```mermaid
flowchart TD
    Views["Home / JobSearch"] --> Bookmarks["useJobBookmarks"]
    Views --> JobsAPI["jobs-api.js"]
    Bookmarks --> JobsAPI
    Bookmarks --> AuthAPI["auth-api.js"]
    JobsAPI --> AuthAPI
    Jobs["Backend jobs"] --> Auth["Backend auth: UserAccountRepository và enums"]
    Jobs --> Common["Backend common"]
    Auth --> Common
```

- Jobs gọi `UserAccountRepository` để kiểm tra ACTIVE/CANDIDATE khi bookmark; quyền có cả ở SecurityFilterChain và service. Không có dependency ngược từ auth vào jobs.
- `jobs-api.js` dùng `request`, `requestWithCsrf`, `AuthApiError` của auth-api; đổi hợp đồng lỗi/HTTP sẽ ảnh hưởng cả trang auth và tuyển dụng.
- Bookmark key gắn user ID; Home và JobSearch dùng chung hook/card/dialog. Không tạo cache bookmark toàn cục dùng chung mọi tài khoản.
- Trình duyệt không trực tiếp truy cập MySQL, Redis hoặc S3. Cookie do trình duyệt quản lý, quyền do backend quyết định; trạng thái React chỉ phục vụ hiển thị.

Nguồn: [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [jobs-api.js](../Frontend/src/jobs-api.js), [use-job-bookmarks.js](../Frontend/src/use-job-bookmarks.js).

### 5.2. PROPOSED — Hướng phụ thuộc khi mở rộng

- Auth tiếp tục sở hữu danh tính/phiên; các nghiệp vụ mới kiểm tra vai trò và sở hữu dữ liệu tại service. Không thêm logic CV/AI vào auth.
- Hồ sơ/CV dùng auth và storage. Ứng tuyển dùng danh tính, tin và tham chiếu CV; việc hiển thị kết quả AI không được làm chức năng đọc/xử lý đơn thủ công phụ thuộc vào AI thành công.
- Jobs tiếp tục sở hữu điều kiện đọc tin công khai. Chatbot dùng lại luồng đọc đó thay vì viết truy vấn “tin hợp lệ” khác; không dùng chatbot làm nguồn quyền truy cập dữ liệu riêng tư.
- Admin là điểm vào có quyền cao để gọi nghiệp vụ được phép, không phải bản sao repository/service của từng module. Ngăn circular dependency bằng cách đặt quy tắc ở module sở hữu dữ liệu, không để service nghiệp vụ gọi ngược controller/admin.
- AI xử lý tác vụ dựa trên danh tính tham chiếu và dữ liệu được phép; việc cập nhật kết quả và frontend đọc kết quả là luồng dữ liệu, không bắt buộc tạo vòng gọi service qua lại.

Phạm vi ảnh hưởng cần rà khi làm thật: thêm role/trạng thái ảnh hưởng auth và Zod; thêm CV/đơn ảnh hưởng FK và quyền tải; đổi workflow tin ảnh hưởng đọc công khai; thêm namespace API ảnh hưởng Next rewrites. Đây là các thay đổi tương lai, không thực hiện trong tài liệu này.

## 6. Luồng xử lý request và response

### 6.1. HIỆN CÓ — Đọc trang chủ, tìm kiếm và chi tiết

```mermaid
sequenceDiagram
    participant UI as React / TanStack Query
    participant NX as Next.js proxy
    participant SEC as Spring Security
    participant API as Controller / Service
    participant DB as MySQL
    UI->>NX: GET API qua cùng origin
    NX->>SEC: Chuyển tiếp đến Spring Boot
    SEC->>API: Cho phép API công khai hoặc kiểm tra quyền
    API->>DB: Repository / Specification
    DB-->>API: Entity / Page
    API-->>NX: DTO JSON hoặc ApiError
    NX-->>UI: HTTP response
    UI->>UI: Zod kiểm tra, hiển thị dữ liệu / rỗng / lỗi
```

Các quy tắc dùng lại:

- Tin công khai: `published=true` và `expires_at` NULL hoặc lớn hơn `Clock.instant()`. Tin nháp/hết hạn/không có trả 404 khi xem chi tiết.
- Search nhận `q`, `location`, `company`, `experience`, `sort`, `page`, `size`. Page 0–10000, size 1–20, mặc định 6; response Page gồm `items`, `totalElements`, `totalPages`, `page`, `size`.
- Tìm từ khóa theo chức danh/công ty/kỹ năng, escape `%`, `_`, `!`; không tự mở rộng sang mô tả hoặc tìm kiếm vector. Junior <2, mid 2–3, senior ≥4 năm.
- Sort lương theo `coalesce(salary_min, salary_max)` giảm dần, NULL ở cuối theo MySQL, sau đó ngày tạo và ID giảm dần; không phải relevance AI. Home ưu tiên featured cho tin; doanh nghiệp đang tuyển sắp theo tên rồi ID.
- Bộ lọc lấy địa điểm từ tin còn tuyển và tối đa 6 kỹ năng phổ biến, đếm theo số tin khác nhau. Home có bốn lối tắt Java/React/DevOps/Spring Boot cố định với số đếm thật, không phải bảng danh mục quản trị.
- `open-in-view=false`: service đọc/ánh xạ DTO trong transaction; danh sách job dùng EntityGraph cho company, kỹ năng có BatchSize 50. Chưa có benchmark để khẳng định đáp ứng tải lớn.

Nguồn: [JobCatalogController](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [repositories](../Backend/src/main/java/com/jobconnect/jobs/repository), [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java).

### 6.2. HIỆN CÓ — Đăng ký và xác thực email

1. Form Zod kiểm tra dữ liệu; payload chỉ có họ tên, email, mật khẩu, vai trò; mật khẩu xác nhận chỉ ở frontend.
2. `requestWithCsrf` gọi GET `/api/auth/csrf` để nhận token/header và giữ cookie phiên ẩn danh, rồi POST JSON qua proxy.
3. Bean Validation kiểm tra request; RegistrationService trim danh tính/lowercase email, kiểm tra trùng, hash mật khẩu, lưu user pending/token hash và gửi SMTP trong transaction.
4. Thành công trả 201 và yêu cầu xác thực. SMTP lỗi rollback cả user/token; không có đăng nhập tự động.
5. Email có link `/xac-thuc-email#token=...`; frontend đọc/xóa fragment, chờ người dùng bấm. POST xác thực khóa dòng token, kiểm tra hạn/dùng lại, đổi tài khoản ACTIVE và đánh dấu token đã dùng.

Unique email bảo vệ đăng ký đồng thời; khóa token bảo vệ dùng một lần. SMTP được chấp nhận nhưng commit DB thất bại vẫn là khoảng trống hiện tại; không mô tả cơ chế gửi lại/outbox như đã có. SPEC AUTH-08/09 chưa có API phục hồi thật.

Nguồn: [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [VerificationMailService](../Backend/src/main/java/com/jobconnect/auth/service/VerificationMailService.java), [token repository](../Backend/src/main/java/com/jobconnect/auth/repository/EmailVerificationTokenRepository.java), [EmailVerification](../Frontend/src/components/EmailVerification.jsx).

### 6.3. HIỆN CÓ — Bookmark và phản hồi lỗi

Frontend đọc `/me`, rồi `/api/jobs/saved` khi là candidate; GET saved trả mảng ID, gồm cả ID tin đã hết hạn. PUT/DELETE lấy CSRF mới, backend xác định user từ phiên và kiểm tra trạng thái/vai trò. Lưu mới yêu cầu tin còn tuyển; `ON DUPLICATE KEY UPDATE` và unique `(user_id,job_id)` làm save lặp không tạo trùng. Bỏ lưu chỉ xóa cặp của user hiện tại. Frontend cập nhật query sau thành công, không báo lưu giả khi request lỗi.

HTTP helper gửi `credentials: same-origin`, `cache: no-store`, phân biệt lỗi mạng, lỗi HTTP và response sai schema. Zod không thay thế kiểm tra backend. Không tự retry login/register/mutation nhạy cảm; mutation reset và `gcTime: 0` hạn chế giữ payload mật khẩu sau xử lý.

Nguồn: [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java), [auth-api.js](../Frontend/src/auth-api.js), [bookmark hook](../Frontend/src/use-job-bookmarks.js), [registration mutation](../Frontend/src/registration-mutation.js), [login mutation](../Frontend/src/login-mutation.js).

### 6.4. Hợp đồng cần bảo toàn

13 tổ hợp method/path hiện có: sáu auth (csrf/register/verify-email/login/me/logout), bảy catalog/bookmark (home/jobs/filters/detail/saved/PUT saved/DELETE saved), được liệt kê tại SPEC mục 2.4 và Backend README. Không thay response wrapper, đổi ID thành kiểu khác hoặc đặt API mới giống hệt chỉ để phục vụ AI/admin.

Proxy chỉ được khai báo cho `/api/auth/:path*`, `/api/home`, `/api/jobs/:path*`. Namespace CV/admin/chat mới phải được bổ sung có kiểm tra khi triển khai, không tự đi qua proxy hiện tại. Redirect URL cũ chỉ có `/trang-chu.html`, `/tim-viec-lam.html`, `/dang-ky.html`, `/dang-nhap.html`; không có redirect toàn bộ Mockups.

Nguồn: [Backend README](../Backend/README.md), [next.config.mjs](../Frontend/next.config.mjs), [DTO jobs](../Backend/src/main/java/com/jobconnect/jobs/dto).

## 7. Kiến trúc authentication và authorization

### 7.1. HIỆN CÓ — Session và xác thực

```mermaid
sequenceDiagram
    participant UI as Trình duyệt qua Next.js
    participant Auth as Spring Security / LoginService
    participant DB as MySQL
    participant R as Redis Session
    UI->>Auth: GET csrf
    Auth->>R: Tạo / dùng phiên ẩn danh và CSRF
    Auth-->>UI: Cookie và token CSRF
    UI->>Auth: POST login, cookie, CSRF, credentials
    Auth->>DB: Tìm user và đối chiếu password hash
    Auth->>Auth: Kiểm tra trạng thái rồi vai trò
    Auth->>R: Đổi ID, xóa CSRF cũ, lưu SecurityContext
    Auth-->>UI: User công khai, không JWT / credentials
    UI->>Auth: GET me với cookie mới
    Auth->>R: Đọc phiên xác thực
    Auth->>DB: Kiểm tra user ACTIVE, tạo DTO
    Auth-->>UI: Thông tin tài khoản
```

- UserDetailsService đọc tài khoản theo email chuẩn hóa; DaoAuthenticationProvider kiểm tra PBKDF2, rồi kiểm tra account flags. Tài khoản pending với đúng mật khẩu trả `EMAIL_NOT_VERIFIED` trước bước so vai trò; không đổi thứ tự này chỉ vì README mô tả ngắn hơn.
- PasswordEncoder hiện dùng định danh `pbkdf2@SpringSecurity_v5_8`; mật khẩu 6–1024 ký tự, không chỉ khoảng trắng và không trim mật khẩu. Role thật chỉ `CANDIDATE`/`EMPLOYER`.
- SessionAuthenticationStrategy phối hợp đổi session ID và xóa CSRF cũ. Controller tạo và lưu SecurityContext rõ ràng qua HttpSessionSecurityContextRepository; credentials bị loại khỏi Authentication trước khi lưu theo cơ chế provider và có test kiểm tra.
- Cookie `JOBCONNECT_SESSION`: path `/`, HttpOnly, SameSite=Lax; Secure mặc định false cho local, cấu hình qua `SESSION_COOKIE_SECURE`. Không có JWT/access token lưu frontend.
- LogoutFilter xử lý POST có CSRF, hủy phiên và xóa cookie; GET logout bị từ chối. Frontend chỉ xóa thông tin tài khoản sau logout thành công.

Nguồn: [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [LoginController](../Backend/src/main/java/com/jobconnect/auth/controller/LoginController.java), [LoginService](../Backend/src/main/java/com/jobconnect/auth/service/LoginService.java), [application.yml](../Backend/src/main/resources/application.yml), [auth tests](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java).

### 7.2. HIỆN CÓ — Phân quyền và ranh giới tin cậy

| Tài nguyên/thao tác | Cơ chế |
| --- | --- |
| CSRF, đăng ký, xác thực email, login | Cho phép công khai, các POST vẫn kiểm tra CSRF. |
| GET home/jobs/filters/detail | Cho phép công khai; service giới hạn dữ liệu tin còn tuyển. |
| GET/PUT/DELETE bookmark | Security yêu cầu CANDIDATE; service đọc lại user ACTIVE/CANDIDATE và giới hạn owner. PUT/DELETE có CSRF. |
| GET me | Yêu cầu xác thực; service kiểm tra ACTIVE. |
| Request khác | Security yêu cầu xác thực; không suy ra đã có controller hoặc quyền nghiệp vụ tương ứng. |

Cookie/session là nguồn xác thực; giá trị role trong form không cấp quyền. Backend không bật Basic/form login hoặc request cache; không có cấu hình CORS riêng, frontend gọi cùng origin qua proxy. Việc đổi sang mô hình browser gọi API khác origin cần thiết kế cookie/CORS/CSRF riêng, chưa được áp dụng.

### 7.3. PROPOSED — Mở rộng admin và quyền sở hữu

Mở rộng cùng cơ chế session, không tạo hệ auth thứ hai. Trước khi có admin thật cần đồng bộ AccountType/check constraint, cấp tài khoản đầu tiên, UserDetails/authorities, route bảo vệ, frontend login và Zod của response `/me`; hiện frontend chỉ chấp nhận candidate/employer nên chỉ thêm role vào DB là chưa đủ. Không cho đăng ký ADMIN qua API công khai.

Khi có khóa/đổi role hoặc đổi/khôi phục mật khẩu, cần chốt chính sách phiên đang hoạt động. SecurityContext có authority đã lưu; không giả định thay DB sẽ tự cập nhật mọi phiên. Bổ sung kiểm tra role và quyền sở hữu ở service cho công ty/tin/CV/đơn; admin không tự động có quyền đọc CV/chat. Quyền/ngoại lệ cụ thể theo Q-01/02/05/07, không được suy ra từ việc ẩn nút frontend.

Nguồn hiện trạng: [AccountType](../Backend/src/main/java/com/jobconnect/auth/entity/AccountType.java), [V1](../Backend/src/main/resources/db/migration/V1__create_registration_tables.sql), [login schema](../Frontend/src/login.js), [auth response schema](../Frontend/src/auth-api.js). Tham chiếu SPEC ADM-08, BR-P01 và các câu hỏi liên quan.

## 8. Kiến trúc lưu trữ CV

### 8.1. HIỆN CÓ và DEMO

Chưa có endpoint multipart, entity CV, metadata file, parser tài liệu, storage service hoặc logic tải CV thật. RustFS có service và volume trong Compose nhưng chỉ khởi động khi bật profile `files`; ứng dụng backend chưa có cấu hình kết nối S3 hoặc mã dùng credentials S3. Không có bucket/quyền private được ứng dụng tạo hoặc kiểm chứng.

Mockups giữ tên CV và cờ mặc định trong state/sessionStorage; nút thêm CV chỉ thêm mẫu, không đọc PDF/DOCX. Vì vậy không suy ra giới hạn dung lượng, định dạng hợp lệ, khả năng OCR, độ bền lưu trữ hay quyền tải từ demo.

Nguồn: [compose.yml](../Backend/compose.yml), [application.yml](../Backend/src/main/resources/application.yml), [pom.xml](../Backend/pom.xml), [hồ sơ demo](../Mockups/ho-so-ung-vien.html), [mockups.js](../Mockups/assets/mockups.js). Tham chiếu SPEC CAND-06, Q-04, NFR-09.

### 8.2. PROPOSED — Metadata ở MySQL, nội dung ở object storage

Ưu tiên tái sử dụng RustFS cho local thay vì thêm hệ thống lưu file mới. MySQL lưu định danh CV, chủ sở hữu, tên gốc an toàn, object key nội bộ, loại/kích thước file và trạng thái sẵn sàng; nội dung file lưu trong bucket private. Đây là mô hình dữ liệu khái niệm, không phải migration/tên bảng đã được chốt. Cấu hình endpoint/bucket/credentials ở backend; không truyền access key/secret xuống frontend hoặc đặt trong URL tải.

Phân chia trách nhiệm:

- **Controller:** nhận multipart/cookie/CSRF, kiểm tra cấu trúc và giới hạn request; không quyết định userId từ payload.
- **Service hồ sơ/CV:** xác định owner từ phiên, kiểm tra file theo chính sách được duyệt, quản lý metadata và CV mặc định.
- **Storage:** giao tiếp RustFS, sinh object key do server kiểm soát; không dùng đường dẫn hoặc tên file người dùng làm vị trí lưu tùy ý.
- **Service ứng tuyển:** xác định CV nào gắn với đơn và quyền NTD tải CV của đơn. Storage không tự cấp quyền chỉ vì biết object key.
- **Frontend:** quản lý upload/progress/lỗi và ID CV; không coi đường dẫn object là thông tin xác thực hoặc nguồn quyền.

Các chi tiết định dạng/MIME/parser, kích thước/số file, CV mặc định, OCR, lưu giữ/xóa và phiên bản hồ sơ gắn đơn vẫn chờ Q-04/05. Không tự ấn định PDF-only, 5 MB hoặc nhà cung cấp storage production.

### 8.3. PROPOSED — Luồng upload và tải

```mermaid
sequenceDiagram
    participant UI as Frontend qua Next.js
    participant CV as CV service trong backend
    participant DB as MySQL metadata
    participant S3 as RustFS private
    UI->>CV: Multipart, cookie và CSRF
    CV->>CV: Kiểm tra phiên, quyền, nội dung và giới hạn file
    CV->>DB: Ghi nhận ý định / metadata chưa sẵn sàng
    CV->>S3: Ghi object bằng key do server sinh
    S3-->>CV: Kết quả ghi
    CV->>DB: Đánh dấu sẵn sàng sau khi ghi thành công
    CV-->>UI: ID CV và metadata được phép
    UI->>CV: Yêu cầu tải bằng ID CV / tham chiếu đơn
    CV->>DB: Kiểm tra owner / quyền đọc theo đơn
    CV->>S3: Đọc object nếu được phép
    S3-->>CV: Nội dung file
    CV-->>UI: Stream file với header tải an toàn
```

Hướng tối thiểu ban đầu là upload/download qua backend để dùng cùng session và kiểm tra quyền. Presigned URL/direct upload chỉ đánh giá khi có nhu cầu và chính sách hạn dùng/quyền rõ; chưa là kiến trúc mặc định.

Helper `requestWithCsrf` hiện JSON.stringify payload và đặt Content-Type JSON, chưa dùng trực tiếp cho FormData; `request` hiện đọc response bằng JSON nên cũng chưa phù hợp tải binary. Luồng file mới cần dùng lại cơ chế CSRF/cookie, gửi multipart đúng định dạng và đọc Blob/stream khi tải; để trình duyệt đặt multipart boundary, không đặt file vào JSON. Next rewrites mới, giới hạn kích thước/thời gian và streaming xuyên proxy cần được kiểm chứng khi triển khai, không được giả định đã hỗ trợ bởi các route auth/jobs hiện tại.

Không trả metadata sẵn sàng nếu object chưa ghi thành công. Tải phải kiểm tra quyền trước khi đọc object, không phục vụ bucket public/static directory. File được tải như attachment với tên/header an toàn; kiểm tra loại/nội dung phía backend, không chỉ phần mở rộng client.

### 8.4. PROPOSED — Tính nhất quán và xóa dữ liệu

MySQL và object storage không có transaction nguyên tử chung. Không giữ transaction/row lock dài trong khi upload hoặc gọi parser/AI. Nếu ghi object thành công nhưng cập nhật DB lỗi, cần ghi nhận/đối soát để dọn object mồ côi; nếu object lỗi thì metadata không được chuyển sang sẵn sàng. Việc dọn phải kiểm tra tham chiếu, không xóa nhầm file còn được đơn sử dụng.

Xóa CV mặc định, xóa CV đã nộp, lưu bản chụp CV cho đơn và quyền xem sau khi tin đóng chưa được quyết định; không dùng xóa object trực tiếp làm mặc định. Sau khi duyệt chính sách, cần xử lý xóa lặp, lỗi storage và bản ghi đang phân tích, bảo toàn tham chiếu/khả năng kiểm chứng kết quả AI. Không lưu binary CV trong Redis/session hoặc TanStack Query cache lâu dài.

## 9. Kiến trúc tích hợp AI

### 9.1. DEMO — Công thức và câu trả lời theo nhánh

- `score()` tính điểm từ kỹ năng trùng và kinh nghiệm; `results()` lọc theo ngưỡng/xếp giảm dần; `runAI()` chỉ trì hoãn bằng timer.
- `reply()` trả top 3, thiếu kỹ năng và tóm tắt hồ sơ; `reply2()` gợi ý việc/lương/kỹ năng học thêm từ mảng mẫu.
- `S.ai` của cấu hình admin chưa điều khiển `S.cr` của screening. Các chỉ số request/độ trễ/chi phí không có telemetry thật.
- Không có model client, PDF extraction, phân tích nền, lịch sử chat backend hoặc usage records. Không chuyển các công thức/ngưỡng demo thành hợp đồng model thật mà chưa duyệt Q-07.

Nguồn: [mockups.js](../Mockups/assets/mockups.js), [mockups-pages.js](../Mockups/assets/mockups-pages.js), [pom.xml](../Backend/pom.xml). Tham chiếu SPEC AI-CV-01…05, AI-JOB-01…03, ADM-09 và BR-D01…05.

### 9.2. PROPOSED — Tích hợp phía backend trong monolith

```mermaid
flowchart TD
    CVAPI["Yêu cầu phân tích đã xác thực"] --> State["MySQL: yêu cầu và trạng thái bền vững"]
    State --> Worker["Tác vụ nền có giới hạn trong backend"]
    Worker --> Input["CV / tin / tiêu chí và phiên bản được phép"]
    Input --> Clean["Trích xuất, giới hạn, làm sạch theo chính sách"]
    Clean --> Model["Dịch vụ AI qua HTTP phía backend"]
    Model --> Validate["Kiểm tra cấu trúc và nội dung output"]
    Validate --> Result["MySQL: kết quả hoặc lỗi và usage"]
    Result --> UI["API đọc kết quả theo quyền"]
    Chat["Trợ lý tìm việc phía backend"] --> Catalog["Luồng đọc danh mục jobs hiện có"]
    Catalog --> Chat
    Chat --> Model
```

Nhà cung cấp/model, thư viện parser và cách gọi model chưa chốt. Ưu tiên khả năng HTTP trong stack backend hiện có trước khi đánh giá SDK/framework mới. Model được cấu hình phía server; AI key không ở Next public env/browser. Chưa có Spring AI, broker hoặc worker service riêng được yêu cầu; không thêm chúng chỉ để có lớp trung gian.

### 9.3. PROPOSED — Phân tích CV và quản lý tác vụ

1. **Tiếp nhận:** kiểm tra phiên/quyền, CV đã sẵn sàng, tin/tiêu chí hợp lệ và điều kiện đồng ý xử lý. Trigger từ nộp đơn hay NTD bấm chấm phải chốt Q-07; không tự thực hiện cả hai và tính phí hai lần.
2. **Ghi nhận:** lưu ý định xử lý trước khi thực thi, gắn tham chiếu phiên bản CV/tin/tiêu chí. Đề xuất các trạng thái chờ, đang xử lý, thành công, thất bại; enum/tên trường cụ thể chưa được chốt.
3. **Thực thi sau commit:** tác vụ nền trong cùng backend nhận công việc có giới hạn; trích xuất nội dung bằng parser được duyệt, giới hạn dung lượng/text/context, giảm dữ liệu nhạy cảm theo chính sách trước khi gửi ngoài.
4. **Gọi model ngoài transaction DB dài:** timeout, giới hạn đầu vào/đầu ra, quota và retry hữu hạn. Không retry mù khi chưa biết yêu cầu phía provider đã được tính phí hay chưa; lưu trạng thái đủ để phân biệt thành công, thất bại và kết quả chưa biết.
5. **Kiểm tra output:** kết quả AI là dữ liệu không tin cậy, phải qua schema và kiểm tra miền giá trị/độ dài trước lưu hoặc hiển thị. Điểm, trường bắt buộc, dữ liệu thiếu, lý do và bằng chứng cần chốt; không tự dùng JSON/schema từ nhà cung cấp làm hợp đồng nội bộ.
6. **Lưu và trả kết quả:** kết quả/lỗi liên kết đúng phiên bản đầu vào, ghi usage đã loại dữ liệu nhạy cảm. API đọc kiểm tra quyền giống hồ sơ nguồn; frontend có pending/error/retry theo quyền, không chuyển lỗi thành điểm 0.

MySQL lưu trạng thái tác vụ để có khả năng tiếp tục/đối soát sau restart. Chỉ dùng tác vụ in-memory hoặc gọi `@Async` sau commit mà không lưu ý định sẽ có nguy cơ mất việc khi process dừng; không coi đó là đủ cho mục tiêu bền vững. Cách claim công việc, phục hồi tác vụ dở và chống chạy đồng thời cần thiết kế/kiểm thử trước triển khai; không bắt buộc thêm message broker để giải quyết ngay.

Phân biệt gửi lặp cùng một yêu cầu với yêu cầu chấm lại hợp lệ; không tạo khóa chống trùng chỉ từ user hoặc ngẫu nhiên theo từng lần thử. Chính sách chấm lại/sửa tin/thay CV, phiên bản model, thời hạn giữ và chi phí vẫn chờ Q-04/05/07. Kết quả AI không tự đổi trạng thái đơn thành loại hoặc tự gửi lời mời; đơn được lưu và NTD vẫn xử lý thủ công khi AI lỗi/tắt.

### 9.4. PROPOSED — Trợ lý tìm kiếm việc làm

Trợ lý nhận câu hỏi ở backend, xác định tiêu chí được hỗ trợ, gọi khả năng đọc jobs rồi tạo câu trả lời có ID/link và dữ liệu nguồn kiểm chứng được. Ưu tiên dùng lại service tìm kiếm/chi tiết và DTO hiện tại; không viết điều kiện “tin còn tuyển” thứ hai hoặc cho model tạo SQL tùy ý.

- Công cụ đọc chỉ được lấy tin công khai theo cùng `published`/hạn tuyển, giới hạn page/size; không truy cập repository CV, chat riêng hoặc thao tác ghi/admin.
- Model đề xuất tham số vẫn phải validate ở ranh giới công cụ; không cho phép URL tùy ý hoặc gọi API nội bộ khác theo chỉ thị người dùng/CV.
- Phân biệt tiêu chí hiện có với tiêu chí chưa hỗ trợ. API hiện chưa có lọc mức lương tối thiểu/loại hình/ngành nghề; không khẳng định đã lọc đúng những tiêu chí đó chỉ vì model hiểu câu hỏi. Mở rộng truy vấn nếu được duyệt, không đổi hợp đồng tìm kiếm cũ.
- Sort lương hiện có dùng min rồi fallback max; chatbot demo chọn max khi hỏi lương cao nhất. Q-07 phải quyết định ngữ nghĩa chatbot; không đổi sort catalog để khớp demo ngầm.
- Không có tin thì trả rõ không tìm thấy; không dùng J mẫu. Tin có thể hết hạn sau khi gợi ý; khi mở chi tiết vẫn áp dụng kiểm tra hiện tại.
- Duy trì ngữ cảnh nhiều lượt, quyền khách/ứng viên, lưu lịch sử, xóa lịch sử, hạn mức và phạm vi tư vấn cần chốt Q-07. Nếu lưu chat, phải gắn owner và giới hạn dữ liệu/context; không dùng sessionStorage của Mockups hoặc Redis Session làm mặc định kho lịch sử lâu dài.

Frontend dùng query/mutation hiện có để gửi và đọc trạng thái; polling là phương án đơn giản có thể đánh giá khi có tác vụ nền. Streaming/SSE chưa được chọn; chỉ bổ sung nếu có nhu cầu được duyệt và kiểm chứng proxy/timeout. Khi model không sẵn sàng, tìm kiếm truyền thống vẫn hoạt động độc lập.

### 9.5. PROPOSED — Điều kiện trước tích hợp thật

| Quyết định | Ràng buộc từ SPEC / kết quả cần chốt |
| --- | --- |
| Dữ liệu vào/ra và chất lượng | Q-04/07: định dạng CV đọc được, bộ mẫu/nhãn, miền điểm/schema, ngưỡng chất lượng; không nghiệm thu AI thật bằng AC phép tính demo. |
| Quyền và riêng tư | BR-P01/03, Q-02/05/07: dữ liệu được gửi provider, consent, quyền NTD/admin, dữ liệu thiếu/nhạy cảm và retention. |
| Tác vụ và chi phí | Q-07/09: trigger, chấm lại, chống gửi trùng, quota, timeout/retry, xử lý restart và giới hạn đồng thời. |
| Cấu hình | ADM-09, BR-D05, Q-07: tham số toàn cục so với từng lần chấm, bật/tắt tác động yêu cầu mới/tác vụ đang chạy/kết quả cũ thế nào. |
| Trợ lý | AI-JOB-03, Q-07: phạm vi câu hỏi, ngữ cảnh, quyền khách, nguồn tin và lịch sử; khả năng tìm tin không đồng nghĩa được đọc dữ liệu riêng tư. |

## 10. Xử lý ngoại lệ, logging và bảo mật

### 10.1. HIỆN CÓ — Hợp đồng lỗi và quan sát

Backend dùng `ApiException` cho lỗi nghiệp vụ, `ApiError(code,message,fieldErrors)` cho JSON lỗi; RestControllerAdvice xử lý validation, JSON sai, tham số sai kiểu, media type, method và lỗi bất ngờ. Lỗi SecurityFilterChain được xử lý bằng authentication entry point/access denied handler riêng theo cùng cấu trúc. Không có response wrapper mới bao ngoài mọi dữ liệu.

| HTTP | Hành vi hiện có |
| --- | --- |
| 400 | Validation, JSON/tham số sai, token xác thực sai/hết hạn/đã dùng. |
| 401 | Chưa xác thực hoặc credentials/vai trò không hợp lệ theo thứ tự kiểm tra login; `/me` không có user ACTIVE. |
| 403 | CSRF sai, thiếu quyền; tài khoản pending với đúng mật khẩu khi login. |
| 404 | Chi tiết/lưu tin nháp, hết hạn hoặc không tồn tại; không phân biệt lý do cho client. |
| 409 | Email đã được đăng ký, kể cả đồng thời. |
| 415 / 405 | Media type hoặc method không được hỗ trợ tại handler tương ứng. |
| 503 | SMTP gửi thất bại hoặc dịch vụ xác thực không sẵn sàng trong các nhánh đã xử lý. |
| 500 | Lỗi bất ngờ, trả thông báo chung không kèm nội bộ. |

Frontend chuyển lỗi thành thông báo phù hợp và cho thử lại đọc dữ liệu; 401 `AUTHENTICATION_REQUIRED` của `/me` được coi là chưa có phiên, không coi mọi lỗi mạng/server là logout. Response thành công sai schema vẫn bị từ chối; không hiển thị thành công chỉ dựa vào status 2xx nếu dữ liệu không hợp lệ.

Logging ứng dụng hiện chỉ ghi loại exception ở nhánh lỗi bất ngờ, không có stack trace/context đầy đủ; chưa có audit nghiệp vụ backend, metrics, tracing, actuator/health endpoint riêng hoặc dashboard vận hành thật. DTO nhạy cảm che `toString`; không có log request body/mật khẩu/token trong các luồng hiện tại đã rà.

Nguồn: [ApiError](../Backend/src/main/java/com/jobconnect/common/ApiError.java), [ApiExceptionHandler](../Backend/src/main/java/com/jobconnect/common/ApiExceptionHandler.java), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [auth-api.js](../Frontend/src/auth-api.js), [Home](../Frontend/src/components/Home.jsx).

### 10.2. HIỆN CÓ — Kiểm soát bảo mật và giới hạn

- Validation frontend/backend, password hash PBKDF2, token ngẫu nhiên 256 bit chỉ lưu SHA-256, email unique và token khóa dòng; không trả credentials trong DTO.
- Truy vấn JPA/SQL dùng tham số, LIKE escape; React hiển thị nội dung chi tiết như văn bản, không render HTML từ mô tả tin.
- Cookie/session và CSRF theo mục 7. Quyền bookmark được kiểm tra tại filter và service; lựa chọn role UI không cấp quyền.
- `init_env.py` sinh mật khẩu local ngẫu nhiên, tạo `.env` bằng quyền 0600 và không ghi đè; Git/Docker ignore bí mật và build output. Không đọc/chép giá trị bí mật vào tài liệu.
- Compose xuất cổng trên loopback, MySQL/Redis có mật khẩu, Redis bật append-only, dữ liệu có volume; backend container dùng user riêng. Đây là cấu hình local, không chứng minh bảo mật production.
- Chưa có rate limit cho auth, API file/AI hay phân quyền doanh nghiệp/đơn; các module này chưa được triển khai. Cookie Secure mặc định false. Không suy diễn có lỗ hổng đọc CV đang hoạt động khi chưa có API CV; bảo vệ CV là điều kiện cho bước xây mới.

Nguồn: [token service](../Backend/src/main/java/com/jobconnect/auth/service/VerificationTokenService.java), [DTO auth](../Backend/src/main/java/com/jobconnect/auth/dto), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [init_env.py](../Backend/scripts/init_env.py), [.gitignore](../.gitignore), [Docker ignore](../Backend/.dockerignore), [compose.yml](../Backend/compose.yml).

### 10.3. PROPOSED — Mở rộng quan sát và bảo vệ

Giữ cấu trúc lỗi hiện có cho API mới; định nghĩa lỗi trạng thái file/tác vụ AI và xung đột nghiệp vụ khi thiết kế contract, không tự đổi mọi lỗi thành 500 hoặc thêm wrapper khác. Validation/kiểm tra quyền không được bỏ qua để demo chạy được.

Đề xuất bổ sung correlation ID và log có đủ nguyên nhân để chẩn đoán, audit actor/action/target cho quản trị và thay đổi nhạy cảm, metrics timeout/lỗi/độ trễ/quota AI đã loại nội dung riêng tư. Không log mật khẩu, token, CV thô hoặc lịch sử chat đầy đủ; usage không thay audit. Phạm vi audit bắt buộc, retention, cảnh báo và xử lý audit lỗi chờ Q-08/09.

Rate limit auth/gửi thư/AI, kiểm tra file, chính sách dữ liệu cá nhân và HTTPS/secure cookie là hạng mục cần hoàn thiện trước mở chức năng tương ứng ra ngoài local. Ngưỡng cụ thể, SMTP production và cơ chế sao lưu/khôi phục cần duyệt; không tự chọn số lượt hay SLO chưa có yêu cầu.

SMTP hiện ở trong transaction: trước production cần giải quyết tình huống gửi thư thành công nhưng DB commit thất bại. Gửi lại có kiểm soát và lưu ý định gửi là các phương án đề xuất; chưa có outbox, scheduler hoặc retry đảm bảo giao thư trong ứng dụng hiện tại.

## 11. Chiến lược kiểm thử và triển khai

### 11.1. HIỆN CÓ — Các lớp kiểm thử

| Lớp | Bằng chứng source | Phạm vi và giới hạn |
| --- | --- | --- |
| Frontend logic/API | Sáu file `.test.mjs`, Node Test Runner | Schema, payload, query URL, salary, CSRF/cookie, lỗi và mutation cleanup; fetch được mock, không xác nhận backend hay DOM/browser. |
| Backend auth | RegistrationApiTest: 25 phương thức test | MySQL/Redis/Mailpit qua Testcontainers, MockMvc: đăng ký/xác thực, đồng thời, SMTP rollback, login/session/CSRF/logout và chống nâng quyền. |
| Backend catalog | HomeApiTest: 15 phương thức test | MySQL/Redis qua Testcontainers, fixture transaction: dữ liệu rỗng, điều kiện công khai, filter/sort/page, wildcard literal và bookmark theo user. |
| Browser/AI | Chưa có bộ kiểm thử tự động tương ứng trong repo | Chưa chứng minh responsive, screen reader, E2E hay chất lượng model thật bằng các test nêu trên. |

Nguồn: [Frontend tests](../Frontend/tests), [RegistrationApiTest](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java), [pom.xml](../Backend/pom.xml).

Báo cáo phân tích trước đã ghi nhận 54/54 test frontend đạt; đó là kết quả lịch sử được SPEC ghi lại, không phải kết quả chạy mới của tài liệu này. Backend, browser và AI không được chạy kiểm chứng trong tác vụ chỉ tạo Markdown.

### 11.2. PROPOSED — Kiểm chứng theo từng phần mở rộng

- Giữ test hiện có như kiểm tra hồi quy, không viết lại auth/catalog/bookmark vì thêm module mới. Bổ sung test nhỏ cho logic mới có rủi ro, ưu tiên transaction, quyền sở hữu, đồng thời và lỗi hạ tầng.
- Với admin: kiểm tra cấp/login/me/logout, role payload/response, phiên sau khóa/đổi role và từ chối candidate/employer; test quyền API, không chỉ menu UI.
- Với CV/đơn: file sai/hỏng/quá giới hạn, tải trái quyền, upload DB/storage lỗi từng bước, xóa có tham chiếu, CV mặc định, phiên bản CV gắn đơn và yêu cầu nộp trùng.
- Với AI: test pipeline bằng response provider giả lập cho success/output sai/timeout/retry; test restart/tác vụ trùng và lỗi AI không làm mất đơn. Đánh giá model thật bằng bộ mẫu/nhãn/ngưỡng được duyệt, tách khỏi kiểm thử cấu trúc response; kiểm tra prompt injection và truy cập công cụ ngoài quyền.
- Với chatbot: tin có nguồn/đã hết hạn/rỗng, ngữ cảnh nhiều lượt, định nghĩa lương/tiêu chí lọc, quota và cách xử lý dữ liệu thiếu; không dùng câu trả lời nghe hợp lý làm bằng chứng đúng dữ liệu.
- Với UI: luồng đăng ký → email → login → reload → bookmark → logout; sau này thêm CV/ứng tuyển/NTD/admin. Kiểm tra bàn phím, focus dialog/form, tải/rỗng/lỗi trên browser/viewport được duyệt. Chưa chọn/cài browser testing dependency.

AC của SPEC là nguồn truy vết; phần demo và phần nghiệm thu thật phải được phân biệt khi triển khai. NFR hiệu năng, accessibility, chất lượng AI và ranh giới MVP còn chờ Q-07/09/10; không đặt coverage %, thời gian đáp ứng hoặc số user chưa được xác nhận.

### 11.3. HIỆN CÓ — Đóng gói và môi trường local

Backend Dockerfile build với Maven 3.9.11/JDK 21, tạo JAR rồi chạy trên Temurin 21 JRE. Stage build chỉ copy `pom.xml`/`src` và dùng `-Dmaven.test.skip=true`; build image không chứng minh test đã chạy. Compose chạy backend/MySQL/Redis/Mailpit; backend đợi MySQL/Redis healthy, Mailpit chỉ cần service started. Chưa có health check backend riêng.

Frontend chạy bằng npm dev hoặc build/start, chưa có Dockerfile/deployment manifest riêng cho frontend. Không thấy pipeline CI/CD được khai báo trong các file dự án đã rà; không mô tả tự động build/test/deploy như đã hoạt động.

| Dịch vụ | Host local mặc định | Địa chỉ trong Compose khi backend kết nối |
| --- | --- | --- |
| Next.js | `127.0.0.1:3000` | Chạy ngoài Compose hiện tại; dùng BACKEND_URL tới host backend. |
| Spring Boot | `127.0.0.1:8081` | Cổng ứng dụng 8081. |
| MySQL | `127.0.0.1:3308` | `mysql:3306`, database/user `jobconnect`. |
| Redis | `127.0.0.1:6380` | `redis:6379`. |
| Mailpit SMTP / UI | `127.0.0.1:1026` / `127.0.0.1:8026` | Backend gửi SMTP tới `mailpit:1025`, không phải cổng UI. |
| RustFS S3 / console | `127.0.0.1:9002` / `127.0.0.1:9003` | Nếu bật profile: `rustfs:9000` / console 9001; backend chưa cấu hình sử dụng. |

MySQL, Redis và RustFS có named volume trong project Compose `jobconnect`. Dừng dịch vụ không đồng nghĩa xóa dữ liệu; không dùng `down -v` khi cần giữ volume. Flyway chạy migration khi ứng dụng khởi động, Hibernate chỉ validate; không coi việc chạy ứng dụng là thao tác chỉ đọc với database mới.

Nguồn: [Dockerfile](../Backend/Dockerfile), [compose.yml](../Backend/compose.yml), [application.yml](../Backend/src/main/resources/application.yml), [Frontend scripts](../Frontend/package.json), [README chạy local](./README.md).

### 11.4. Các lệnh đã có trong dự án

Chạy từ gốc repository hoặc thư mục được chỉ rõ dưới đây. Đây là hướng dẫn cho lần triển khai/kiểm thử được cho phép, không phải lệnh đã thực thi để viết tài liệu này. Không cần cài thêm dependency để đọc tài liệu.

| Mục đích | Thư mục | Lệnh | Tác động |
| --- | --- | --- | --- |
| Tạo cấu hình local lần đầu | Backend | `python3 scripts/init_env.py` | Tạo .env nếu chưa có, không ghi đè. |
| Chạy backend/hạ tầng | Backend | `docker compose up -d --build` | Build/chạy container, có thể chạy migration trên DB đích. |
| Bật object storage | Backend | `docker compose --profile files up -d rustfs` | Chỉ bật RustFS, không tự tạo chức năng CV. |
| Chạy frontend | Frontend | `npm run dev` | Next dev server, cần dependency đã cài và backend sẵn sàng để gọi API. |
| Test frontend | Frontend | `npm test` | Chạy logic/API mock hiện có. |
| Build/chạy FE production local | Frontend | `npm run build`, sau đó `npm start` | Ghi .next rồi chạy server; không phải deploy lên production. |
| Test/package backend | Backend | `mvn test` hoặc `mvn package` | Cần JDK 21/Maven/Docker; test tạo container và DB riêng, ghi target. |
| Xem Mockups | Gốc repository | `python3 -m http.server 5500 --bind 127.0.0.1 --directory Mockups` | Server tĩnh demo, không kết nối backend. |

### 11.5. PROPOSED — Triển khai production và tiến hóa dữ liệu

Giữ một frontend và một backend monolith làm phương án ban đầu; chưa có bằng chứng cần nhiều instance. HTTPS/reverse proxy, domain, cấu hình cookie Secure, SMTP thật, bí mật, backup và giám sát phải được cấu hình/kiểm chứng trước production. Không công khai các cổng database/Redis/Mailpit/console storage; giữ dữ liệu CV private. Nhà cung cấp/host production chưa được chọn.

Nếu triển khai nhiều instance, phiên dùng Redis chung; không coi Redis Session đã giải quyết rate limit phân tán, claim tác vụ AI hoặc tính nhất quán file. Các cơ chế đó phải dùng trạng thái chung và được kiểm tra đồng thời riêng. Thiết kế worker/rate limit cần đi cùng tải thực tế, không tự thêm hạ tầng chỉ vì khả năng mở rộng giả định.

Mỗi phần mới được kiểm thử trong môi trường riêng trước khi phát hành. Migration mới đi tiếp V1/V2, bảo toàn ID/FK/dữ liệu và giải thích tác động; không sửa migration cũ hoặc dùng ddl-auto update để đưa schema mới vào. Thay đổi API ưu tiên bổ sung có tương thích; nâng role admin phải rà cả consumer Zod, không chỉ Java enum.

Kế hoạch rollback ưu tiên đưa phiên bản ứng dụng tương thích trở lại, không tự chạy SQL xóa bảng/cột hoặc rollback migration phá dữ liệu. Kiểm tra backup/restore MySQL và object storage khi có CV, cùng khả năng truy vết bản ghi–file–kết quả AI. CI/CD có thể bổ sung sau khi được duyệt; trong khi chưa có CI, build image không thay thế bước test riêng và review theo quy định dự án.

### 11.6. Các điểm cần chốt trước khi xây phần đề xuất

| Nội dung | Nguồn quyết định trong SPEC | Ảnh hưởng kiến trúc |
| --- | --- | --- |
| Admin login/cấp quyền, khóa tài khoản, hiệu lực phiên | AUTH-03…09, ADM-01/08, Q-01/02 | Security, DB constraints, role response schema và UI entry point; giữ session hiện tại. |
| Chủ sở hữu công ty và vòng đời tin | EMP-01…03, ADM-02/03, Q-02/03 | Quan hệ account/company/job, kiểm tra ownership, điều kiện public, workflow duyệt và migration. |
| CV và đơn ứng tuyển | CAND-06…08, EMP-04, Q-04/05 | Metadata/object, phiên bản hoặc bản chụp CV, xóa có tham chiếu, chống trùng và trạng thái đơn. |
| Phỏng vấn | CAND-09, EMP-05, Q-06 | Định danh người nhận, datetime/múi giờ, xung đột/hủy; không tích hợp tạo Google Meet ngầm. |
| AI và chat | AI-CV-05, AI-JOB-03, ADM-09, Q-07 | Provider/parser, contract, tác vụ nền, quota, dữ liệu gửi ra ngoài và quyền/lịch sử. |
| Vận hành/MVP | NFR-05…11, ADM-06/07/10, Q-08/09/10 | Log/retention, thông số tải, môi trường, SLO, backup và phạm vi phát hành. |

Các điểm còn mở không chặn việc mô tả kiến trúc hiện tại, nhưng không được biến thành mặc định triển khai. Chỉ file kiến trúc này được tạo; source, SPEC, cấu hình, dependency và database không được thay đổi trong tác vụ này.

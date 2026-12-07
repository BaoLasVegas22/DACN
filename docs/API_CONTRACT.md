# JobConnect — API Contract

Phiên bản 1.0 — 03/12/2026.

Cơ sở: [AGENTS](./AGENTS.md), [SPEC](./SPEC.md), [ARCHITECTURE](./ARCHITECTURE.md), [DATABASE](./DATABASE.md), toàn bộ [controller auth](../Backend/src/main/java/com/jobconnect/auth/controller), [controller jobs](../Backend/src/main/java/com/jobconnect/jobs/controller), [DTO auth](../Backend/src/main/java/com/jobconnect/auth/dto), [DTO jobs](../Backend/src/main/java/com/jobconnect/jobs/dto), [service backend](../Backend/src/main/java/com/jobconnect), [auth-api.js](../Frontend/src/auth-api.js) và [jobs-api.js](../Frontend/src/jobs-api.js).

## 1. Phạm vi và cách đọc

- **HIỆN CÓ / IMPLEMENTED:** contract xác minh từ source, gồm 13 tổ hợp method/path. Không đồng nghĩa đã kiểm thử runtime trong tác vụ này.
- **CẦN TRIỂN KHAI / PROPOSED:** phương án method/path, DTO, validation và status cho API chưa có controller/service thật. Tất cả nội dung đề xuất cần được duyệt trước khi viết code, kể cả khi chức năng tương ứng đã có trong Mockups.
- **NEEDS_VERIFICATION:** quyết định nghiệp vụ hoặc chi tiết contract còn thiếu bằng chứng; ghi rõ Q-01…Q-10 của SPEC. Không lấy một ví dụ JSON làm quyết định thay thế.

Trạng thái chức năng `PARTIAL` trong SPEC có thể chỉ là demo; trạng thái API mới tương ứng vẫn là chưa triển khai. Không có API CV, application, company management, recruiter, admin hoặc AI thật trong source hiện tại. Không dựng API cho state demo, không đổi đường dẫn/response của 13 API hiện có.

Các ví dụ dùng dữ liệu minh họa, không phải dữ liệu đọc từ database; mật khẩu/token mẫu không phải bí mật đang hoạt động. `—` ở cột request nghĩa là không có body/query/path ngoài những gì đường dẫn đã thể hiện. Với bảng endpoint đề xuất, schema response và validation dùng các định nghĩa chung ở mục 2 và các nhóm tương ứng; không cần suy từ tên bảng SQL.

### 1.1. Transport và phiên HIỆN CÓ

| Nội dung | Contract hiện hành |
| --- | --- |
| Base path | `/api`; frontend gọi cùng origin Next.js. Backend local mặc định `http://127.0.0.1:8081`; không hardcode địa chỉ này trong browser. |
| Proxy | Chỉ khai báo `/api/auth/:path*`, `/api/home`, `/api/jobs/:path*`. Namespace mới cần bổ sung cấu hình khi triển khai. |
| JSON | Request auth dùng `Content-Type: application/json`; response thành công trả trực tiếp DTO/map/mảng, không có wrapper `data`. |
| Cookie | `JOBCONNECT_SESSION`, path `/`, HttpOnly, SameSite=Lax; Secure theo `SESSION_COOKIE_SECURE`, mặc định false cho local. Timeout không hoạt động 30 phút. Không có bearer/JWT. |
| CSRF | `GET /api/auth/csrf` nhận token gắn phiên; thao tác ghi gửi cookie và header được trả về, hiện là `X-CSRF-TOKEN`. POST công khai vẫn cần CSRF. |
| Sau login/logout | Login đổi session ID và xóa CSRF cũ; lấy CSRF mới cho thao tác tiếp theo. Logout hủy phiên/xóa cookie. |
| Client HTTP | `credentials: same-origin`, `cache: no-store`; không dùng localStorage/sessionStorage lưu credentials hoặc cookie. |
| Kiểu dữ liệu hiện có | UUID user là string; job/company ID và salary là JSON number; thời gian Instant là chuỗi ISO-8601 UTC, nullable đúng DTO. |

Nguồn: [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [application.yml](../Backend/src/main/resources/application.yml), [Next config](../Frontend/next.config.mjs), [HTTP helper](../Frontend/src/auth-api.js).

Trình tự browser: GET csrf giữ cookie → POST login cùng cookie/header → nhận cookie mới → GET me → GET csrf mới trước PUT/POST/DELETE tiếp theo. Role trong request login chỉ là lựa chọn cần đối chiếu, không cấp quyền. Không nhận owner/userId từ client thay danh tính trong phiên.

### 1.2. Phân quyền ký hiệu

| Ký hiệu | Ý nghĩa |
| --- | --- |
| PUBLIC | Không bắt buộc đăng nhập; request ghi vẫn cần CSRF. |
| AUTH | Phiên xác thực hợp lệ; `/me` đọc lại trạng thái ACTIVE. |
| CAND | Ứng viên ACTIVE; với API mới chỉ dữ liệu thuộc chính mình. |
| EMP | NTD ACTIVE và quyền công ty/tin/đơn được kiểm tra ở service; phần ownership này là PROPOSED, chờ Q-02/05. |
| ADM | Admin thật được cấp theo quy trình được duyệt; chưa có role/schema/admin auth thực tế. Không mặc định có quyền đọc CV/chat. |

Security hiện bảo vệ bookmark bằng CANDIDATE tại filter và service. Các URL chưa khai báo controller không trở thành API hợp lệ chỉ vì `anyRequest().authenticated()`. CSRF có thể bị từ chối trước authorization: request ghi thiếu CSRF có thể trả 403 thay vì 401. Khi liệt kê lỗi dưới đây không hàm ý thứ tự kiểm tra khác source.

## 2. Error response và quy ước bổ sung

### 2.1. Error response HIỆN CÓ

Mọi lỗi được xử lý bởi ApiExceptionHandler hoặc security handler có dạng:

```json
{
  "code": "VALIDATION_FAILED",
  "message": "Vui lòng kiểm tra thông tin đã nhập.",
  "fieldErrors": {"email": "Địa chỉ email không đúng định dạng."}
}
```

`code`, `message`: string; `fieldErrors`: object ánh xạ tên field → string, thường `{}`. Không có `error` wrapper, stack trace hoặc giá trị mật khẩu bị từ chối. Bean Validation chỉ lấy một thông báo đầu tiên cho từng field, không cam kết thứ tự field/message khi nhiều constraint cùng sai.

| HTTP | code hiện có | Khi nào |
| --- | --- | --- |
| 400 | VALIDATION_FAILED | Request DTO không thỏa Bean Validation. |
| 400 | INVALID_JSON | JSON không đọc được hoặc body bắt buộc không đọc được. |
| 400 | INVALID_PARAMETERS | Sai kiểu path/query hoặc vi phạm validation tìm kiếm/bỏ lưu. |
| 400 | INVALID_VERIFICATION_TOKEN | Token không tồn tại/đã dùng; sai định dạng DTO dùng VALIDATION_FAILED. |
| 400 | VERIFICATION_TOKEN_EXPIRED | Token tồn tại nhưng hết hạn. |
| 401 | INVALID_CREDENTIALS | Login sai email/mật khẩu/vai trò theo thứ tự kiểm tra hiện hành. |
| 401 | AUTHENTICATION_REQUIRED | Thiếu/hết phiên; `/me` hoặc bookmark không còn user ACTIVE. |
| 403 | EMAIL_NOT_VERIFIED | Login đúng mật khẩu nhưng tài khoản pending; kiểm tra trước so vai trò. |
| 403 | CSRF_INVALID | Token thiếu/sai hoặc không thuộc phiên. |
| 403 | ACCESS_DENIED | Thiếu quyền, ví dụ employer gọi bookmark. |
| 404 | JOB_NOT_FOUND | Tin không tồn tại/nháp/hết hạn khi đọc chi tiết hoặc lưu. |
| 409 | EMAIL_ALREADY_REGISTERED | Email đã được đăng ký, fieldErrors.email có hướng dẫn. |
| 405 | METHOD_NOT_ALLOWED | Method không được MVC handler hỗ trợ, nếu request đã qua security. |
| 415 | UNSUPPORTED_MEDIA_TYPE | Media type không được handler hỗ trợ. |
| 503 | MAIL_UNAVAILABLE | Lỗi gửi SMTP được xử lý khi đăng ký; rollback user/token. |
| 503 | AUTHENTICATION_UNAVAILABLE | AuthenticationServiceException trong login. |
| 500 | INTERNAL_ERROR | Lỗi bất ngờ được advice xử lý, thông báo chung. |

Không bảo đảm mọi lỗi ngoài MVC, lỗi proxy, URL không tồn tại hoặc hạ tầng đều có cùng JSON/status; các trường hợp này **NEEDS_VERIFICATION**. Không mô tả toàn bộ lỗi Redis/DB thành 503 vì source chưa ánh xạ như vậy. Hiện chưa có rate limit/429.

Nguồn: [ApiError](../Backend/src/main/java/com/jobconnect/common/ApiError.java), [ApiExceptionHandler](../Backend/src/main/java/com/jobconnect/common/ApiExceptionHandler.java), [LoginService](../Backend/src/main/java/com/jobconnect/auth/service/LoginService.java), [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).

### 2.2. Quy ước CHỈ cho API PROPOSED

| Nội dung | Contract đề xuất |
| --- | --- |
| Response | Trả DTO trực tiếp; dùng lại `Message={message:string}` và `Page<T>={items:T[],totalElements:integer>=0,totalPages:integer>=0,page:integer,size:integer}`. Không đổi API cũ sang wrapper. |
| Pagination `P` | page mặc định 0, miền 0–10000; size mặc định 6, miền 1–20. Trang vượt kết quả trả 200 với items=[]; tổng phần tử tính sau filter trước phân trang. Đây là đề xuất tái dùng giới hạn catalog. |
| Sort/filter | Chỉ nhận allowlist từng endpoint; không nhận tên cột SQL hoặc expression từ client. Thiếu filter nghĩa là toàn bộ dữ liệu trong quyền. Các enum trạng thái dưới đây vẫn chờ Q tương ứng. |
| ID | Giữ jobId/companyId cũ là number nguyên dương an toàn trong JS; UUID user là string. ID BIGINT **mới** (CV/application/analysis/chat/interview/audit…) đề xuất là string thập phân dương để không mất độ chính xác; không đổi ID của API hiện có. Quyết định biểu diễn này cần duyệt trước code. |
| Path | `{jobId}`, `{companyId}` là BIGINT hiện có; `{userId}` là UUID; các ID mới là chuỗi thập phân theo hàng trên. Validate cú pháp/phạm vi trước truy vấn; không dùng tên ứng viên làm ID. |
| Ngày/số | Thời gian ISO-8601 UTC; lịch có timezone IANA riêng. Version là integer không âm; giới hạn số/chuỗi kiểm tra trước persist. Tiền VND/tháng ở API mới giữ JSON number nhưng đề xuất kiểm tra miền số nguyên an toàn JS; schema salary hiện tại chưa có kiểm tra `.safe()` như ID. |
| PATCH | Chỉ cập nhật field được khai báo; bỏ field = giữ nguyên; null = xóa chỉ khi field cho phép NULL. version bắt buộc để chống ghi đè; stale trả 409 VERSION_CONFLICT. Không nhận role/owner/status tùy ý qua profile PATCH. |
| Input | API mới từ chối field/filter/sort không hỗ trợ bằng 400; không khẳng định API cũ đã từ chối mọi field lạ. Các giới hạn TEXT/JSON/số phần tử chưa chốt phải đóng trước nghiệm thu. |
| Error | Giữ `{code,message,fieldErrors}`. Lỗi mới dùng 400 VALIDATION_FAILED/INVALID_PARAMETERS, 401 AUTHENTICATION_REQUIRED, 403 ACCESS_DENIED/CSRF_INVALID; 404 RESOURCE_NOT_FOUND; 409 VERSION_CONFLICT/INVALID_STATE/RESOURCE_IN_USE/IDEMPOTENCY_KEY_REUSED; 413 FILE_TOO_LARGE; 415 UNSUPPORTED_MEDIA_TYPE; 429 RATE_LIMITED; 503 SERVICE_UNAVAILABLE; 500 INTERNAL_ERROR. Tất cả code mới là PROPOSED. |
| Quyền private | Cần CAND/EMP/ADM rõ ở mỗi API; đề xuất trả 404 RESOURCE_NOT_FOUND cho ID private ngoài phạm vi để không tiết lộ tồn tại, 403 cho sai role. Chưa thay behavior bookmark cũ. |
| Cache | Dữ liệu tài khoản/CV/đơn/chat/kết quả AI đề xuất `Cache-Control: no-store`; không public cache nội dung theo cookie. |

**Lỗi chung `E`:** mọi API mới có thể trả 400/401/403/500 theo các điều kiện trên; API PUBLIC không cần 401 cho thiếu phiên. Các lỗi đặc thù và thành công được ghi theo từng endpoint. 405/415 còn phụ thuộc handler/security. 429 chỉ có sau khi triển khai chính sách Q-01/07/09; không đưa số lượt hoặc Retry-After cố định chưa được duyệt.

**Chống retry gây trùng — PROPOSED:** chỉ API tạo đơn, phân tích và lượt chat được chỉ định nhận `Idempotency-Key` UUID, client tạo một lần cho một ý định và giữ qua retry. Server lưu key/hash dưới unique constraint trong DATABASE: submission_key, request_key hoặc turn_key; không cho client gửi hash để thay việc kiểm chứng server. Cùng key khác payload trả 409 IDEMPOTENCY_KEY_REUSED. Với phân tích còn đối chiếu snapshot/fingerprint đã lưu; đổi đầu vào cần ý định chấm lại được cho phép. Trùng đang xử lý trả lại cùng resource/trạng thái (202), đã xong trả 200; không gọi provider lần nữa. Thời hạn lưu key phải bao phủ chuỗi retry được duyệt. Các POST khác không mặc nhiên an toàn để tự retry.

## 3. Authentication

### 3.1. HIỆN CÓ — 6 API

Nguồn contract: [RegistrationController](../Backend/src/main/java/com/jobconnect/auth/controller/RegistrationController.java), [LoginController](../Backend/src/main/java/com/jobconnect/auth/controller/LoginController.java), [DTO auth](../Backend/src/main/java/com/jobconnect/auth/dto), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java).

| ID / SPEC | Method và endpoint | Request, quyền | Response thành công | Lỗi đặc thù |
| --- | --- | --- | --- | --- |
| AUTH-E01 / AUTH-01…05 | `GET /api/auth/csrf` | PUBLIC; không body/query/path | 200 `{token:string,headerName:"X-CSRF-TOKEN"}`; có thể tạo phiên ẩn danh | Hạ tầng/lỗi chưa ánh xạ: xem 2.1. |
| AUTH-E02 / AUTH-01 | `POST /api/auth/register` | PUBLIC + CSRF; RegistrationInput bên dưới | 201 `{message:string,verificationRequired:true}` | 400 validation/JSON; 409 EMAIL_ALREADY_REGISTERED; 503 MAIL_UNAVAILABLE. |
| AUTH-E03 / AUTH-02 | `POST /api/auth/verify-email` | PUBLIC + CSRF; `{token:string}` | 200 `{message:string}` | 400 validation, INVALID_VERIFICATION_TOKEN hoặc VERIFICATION_TOKEN_EXPIRED. |
| AUTH-E04 / AUTH-03 | `POST /api/auth/login` | PUBLIC + CSRF; LoginInput bên dưới | 200 `{message:string,user:AuthenticatedUser}` và session cookie | 400 validation; 401 INVALID_CREDENTIALS; 403 EMAIL_NOT_VERIFIED; 503 AUTHENTICATION_UNAVAILABLE. |
| AUTH-E05 / AUTH-04 | `GET /api/auth/me` | AUTH; không body/query/path | 200 `AuthenticatedUser` | 401 AUTHENTICATION_REQUIRED. |
| AUTH-E06 / AUTH-05 | `POST /api/auth/logout` | Cookie + CSRF; không body bắt buộc, frontend gửi `{}` | 200 `{message:"Đã đăng xuất."}` | 403 CSRF_INVALID; GET không logout, phiên đã xác thực GET nhận 403. Không cam kết GET là 405. |

Các API ghi còn có lỗi CSRF và error chung mục 2.1. Logout do LogoutFilter xử lý, không có DTO/controller riêng hoặc điều kiện phải đang authenticated tại handler logout; phiên ẩn danh có CSRF hợp lệ cũng có thể kết thúc. Không đặt lại yêu cầu 401 cho logout khác source.

| Input/DTO | Field | Kiểu, bắt buộc và validation HIỆN CÓ |
| --- | --- | --- |
| RegistrationInput | fullName | string bắt buộc, trim, không rỗng, tối đa 150 ký tự. |
| RegistrationInput / LoginInput | email | string bắt buộc, trim, tối đa 254; @Email và pattern `^[^\s@]+@[^\s@]+\.[^\s@]+$`; service lowercase khi lưu/xác thực. |
| RegistrationInput / LoginInput | password | string bắt buộc, 6–1024, không chỉ khoảng trắng; không trim mật khẩu. |
| RegistrationInput | accountType | string chính xác `candidate` hoặc `employer`. confirmPassword chỉ frontend, không thuộc request DTO. |
| LoginInput | accountType | Backend DTO nhận `candidate`, `employer`, `admin`; frontend chỉ nhận hai giá trị đầu. ADMIN chưa có trong entity/CHECK; đây không phải login admin đã hoạt động. |
| VerificationInput | token | string bắt buộc, đúng 43 ký tự thuộc `[A-Za-z0-9_-]`; không nhận raw token qua query GET API. |
| AuthenticatedUser | id, fullName, email, accountType | Bốn string; accountType trả lowercase candidate/employer hiện tại. Không password/hash/token. |

Email/token/password response không được suy thêm từ entity. Không tự login sau register/verify. Login kiểm tra mật khẩu → trạng thái → role; pending với mật khẩu đúng nhưng chọn sai role vẫn có thể nhận EMAIL_NOT_VERIFIED theo source.

Ví dụ AUTH-E01, 200 (token mẫu chỉ minh họa):

```json
{"token":"csrf-token-minh-hoa","headerName":"X-CSRF-TOKEN"}
```

Ví dụ AUTH-E02 request → 201:

```json
{"fullName":"Nguyễn Văn An","email":"an@example.com","password":"ExamplePass123!","accountType":"candidate"}
```

```json
{"message":"Đăng ký thành công. Vui lòng kiểm tra email để kích hoạt tài khoản.","verificationRequired":true}
```

Ví dụ AUTH-E03 request → 200:

```json
{"token":"AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"}
```

```json
{"message":"Email đã được xác thực. Bạn có thể đăng nhập ngay."}
```

Email dùng trang `/xac-thuc-email#token=…`; frontend đọc/xóa fragment rồi POST khi người dùng bấm, không dùng GET để kích hoạt.

Ví dụ AUTH-E04 request → 200:

```json
{"email":"an@example.com","password":"ExamplePass123!","accountType":"candidate"}
```

```json
{"message":"Đăng nhập thành công.","user":{"id":"4d6bfc7b-2353-4d39-a930-6bf116a29e75","fullName":"Nguyễn Văn An","email":"an@example.com","accountType":"candidate"}}
```

AUTH-E05 trả trực tiếp object `user` trong ví dụ trên. AUTH-E06 request `{}` → 200:

```json
{"message":"Đã đăng xuất."}
```

Frontend đã tích hợp cả sáu: requestWithCsrf/registerAccount/verifyEmail/loginAccount/getCurrentAccount/logoutAccount trong [auth-api.js](../Frontend/src/auth-api.js). getCurrentAccount chuyển lỗi code AUTHENTICATION_REQUIRED từ `/me` thành null (backend hiện trả 401 cho code này); helper không lưu HTTP status vào AuthApiError. Lỗi mạng/server vẫn là lỗi. Không tự retry register/login vì response bị mất chưa chứng minh thao tác chưa commit.

NETWORK_ERROR, SERVER_ERROR, INVALID_CSRF_RESPONSE, INVALID_RESPONSE và INVALID_PARAMETERS có thể do frontend tự tạo khi lỗi mạng, JSON/schema hoặc input không hợp lệ; không coi chúng đều là error response HTTP của backend. Frontend kiểm tra schema cả response 2xx; status thành công không đủ nếu body sai định dạng.

### 3.2. CẦN TRIỂN KHAI — PROPOSED

Tất cả endpoint dưới đây chưa tồn tại; có lỗi E và CSRF cho thao tác ghi. Không trả credential/token trong response. Nguồn yêu cầu: SPEC AUTH-06…09, Q-01; DATABASE password_reset_tokens.

| ID / SPEC | Method và endpoint | Request / validation / quyền | Response và status | Ngoại lệ cần xử lý |
| --- | --- | --- | --- | --- |
| AUTH-P01 / AUTH-06 | `POST /api/auth/change-password` | AUTH; `{currentPassword:string,newPassword:string}`; giữ rule password 6–1024, kiểm tra hash mật khẩu cũ; không nhận email/userId | 200 Message | 400 CURRENT_PASSWORD_INVALID đề xuất; 409 xung đột nếu áp dụng; chính sách hủy phiên khác chờ Q-01. |
| AUTH-P02 / AUTH-08 | `POST /api/auth/resend-verification` | PUBLIC; `{email:string}` theo rule email hiện tại | 202 Message trung tính ghi nhận yêu cầu | 429 khi có rate limit; 503 theo chính sách gửi mail; không phân biệt email không có/đã active bằng response thông thường. Token cũ/mới chờ Q-01. |
| AUTH-P03 / AUTH-09 | `POST /api/auth/forgot-password` | PUBLIC; `{email:string}` | 202 Message trung tính | Như resend; token reset tách mục đích/TTL khỏi kích hoạt, không tự cấp phiên. |
| AUTH-P04 / AUTH-09 | `POST /api/auth/reset-password` | PUBLIC; `{token:string,newPassword:string}`; token opaque đúng định dạng được duyệt Q-01, password theo rule hiện tại | 200 Message | 400 RESET_TOKEN_INVALID hoặc RESET_TOKEN_EXPIRED đề xuất; một lần, chống đồng thời; hiệu lực phiên cũ chờ Q-01. |

Ví dụ AUTH-P01 request `{"currentPassword":"ExamplePass123!","newPassword":"NewExamplePass456!"}` → 200 `{"message":"Mật khẩu đã được cập nhật."}`. AUTH-P02/03 request `{"email":"an@example.com"}` → 202 `{"message":"Đã tiếp nhận yêu cầu. Vui lòng kiểm tra email nếu tài khoản đủ điều kiện."}`. Đây là xác nhận tiếp nhận, không khẳng định email đã giao. AUTH-P04 request `{"token":"reset-token-minh-hoa","newPassword":"NewExamplePass456!"}` → 200 `{"message":"Mật khẩu đã được đặt lại. Vui lòng đăng nhập."}`; token ví dụ không quy định độ dài thực tế.

**AUTH-07 OAuth — PROPOSED / NEEDS_VERIFICATION:** dự kiến luồng redirect `GET /api/auth/oauth2/google` → 302 tới provider và `GET /api/auth/oauth2/google/callback` nhận code/state hoặc error → 302 về trang được phép. Không body JSON thành công, không trả JWT. Đường dẫn/callback có thể phải theo cấu hình Spring Security khi được duyệt; chưa có SDK/config/provider contract. Phải chốt role trước/sau OAuth, state/CSRF riêng của OAuth, account linking, email verified và xử lý từ chối quyền tại Q-01; không nhận redirect URL tự do hoặc dùng GET đổi tài khoản không kiểm soát. Nút Google hiện chỉ báo chưa hỗ trợ; không sửa thành gọi hai URL này trong tác vụ tài liệu.

## 4. Candidate

### 4.1. Bookmark HIỆN CÓ — 3 API

Nguồn: [JobCatalogController](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java), [bookmark hook](../Frontend/src/use-job-bookmarks.js).

| ID / SPEC | Method và endpoint | Request / quyền / validation | Response | Lỗi đặc thù |
| --- | --- | --- | --- | --- |
| CAND-E01 / CAND-03/04 | `GET /api/jobs/saved` | CAND; không query/body; user lấy từ phiên | 200 `number[]`, sắp ID bookmark giảm dần, không phải job ID giảm dần | 401/403. Không pagination/filter/sort. |
| CAND-E02 / CAND-03 | `PUT /api/jobs/{id}/saved` | CAND + CSRF; path Long; không body bắt buộc; tin phải còn tuyển | 200 `{"message":"Đã lưu việc làm."}` kể cả đã lưu | 404 JOB_NOT_FOUND kể cả ID số không có/không dương; sai kiểu path 400. |
| CAND-E03 / CAND-03 | `DELETE /api/jobs/{id}/saved` | CAND + CSRF; path Long >0; không body bắt buộc | 200 `{"message":"Đã bỏ lưu việc làm."}` kể cả chưa lưu hoặc tin không tồn tại | 400 INVALID_PARAMETERS khi ID <1/sai kiểu; không bắt buộc tin còn tuyển. |

GET trả cả ID đã lưu có tin hết hạn/ẩn, ví dụ `[12,7]` hoặc `[]`; không đổi thành mảng job hoặc tự lọc mất bookmark. PUT không nhận userId và upsert chống trùng; DELETE chỉ xóa bookmark chính mình. Tính lặp an toàn của PUT còn phụ thuộc tin vẫn còn tuyển ở lần gọi sau; không cam kết retry sau khi tin hết hạn vẫn 200.

Frontend có getSavedJobIds/setJobSaved, phục vụ card/dialog; chưa có danh sách card tập trung hoàn chỉnh.

### 4.2. Hồ sơ và danh sách lưu CẦN TRIỂN KHAI — PROPOSED

`CandidateProfile={userId:UUID,fullName:string|null,headline:string|null,phone:string|null,location:string|null,skills:string[]|null,summary:string|null,defaultCvId:newId|null,completionPercent:integer 0..100,createdAt:instant,updatedAt:instant,version:integer}`. completionPercent là giá trị tính, không là cột SQL; tập trường/mẫu số phải chốt theo CAND-05/Q-03.

`SavedJobView={jobId:legacyId,availability:"ACTIVE"|"UNAVAILABLE",job:Job|null}`: với tin không công khai chỉ trả ID và unavailable, không lộ title/nội dung; không tự xóa bookmark. Đây là **phương án chờ Q-03**, không thay GET /api/jobs/saved.

| ID / SPEC | Method và endpoint | Input / quyền / validation | Response, status; ngoài lỗi E |
| --- | --- | --- | --- |
| CAND-P01 / CAND-05 | `GET /api/candidate/profile` | CAND; — | 200 CandidateProfile; 404 nếu chưa tạo hồ sơ. |
| CAND-P02 / CAND-05 | `PUT /api/candidate/profile` | CAND; tạo lần đầu bằng toàn bộ field hồ sơ cho phép, chưa có version | 201 CandidateProfile; 409 nếu đã có; không cho PUT ghi đè hồ sơ tồn tại. |
| CAND-P03 / CAND-05 | `PATCH /api/candidate/profile` | CAND; các field fullName/headline/phone/location/skills/summary và version, ít nhất một field cập nhật | 200 CandidateProfile; 404/409 version. Không đổi email/tên auth ngầm. |
| CAND-P04 / CAND-04 | `GET /api/candidate/saved-jobs` | CAND; P; sort cố định theo saved_jobs.id desc; chưa có filter | 200 Page<SavedJobView>; Q-03 quyết định cách hiển thị UNAVAILABLE. |

Giới hạn trường tham chiếu DATABASE: fullName≤150, headline≤200, phone≤30, location≤100; skills là mảng chuỗi, summary TEXT. Những field này nullable theo thiết kế đề xuất; rule bắt buộc, số kỹ năng/độ dài từng kỹ năng, giới hạn summary và công thức hoàn thiện **NEEDS_VERIFICATION Q-03**. Không cho gửi defaultCvId qua profile chung; dùng API CV mặc định mục 8 để kiểm tra owner/READY. PUT tạo hồ sơ nhận sáu trường đầy đủ kể cả null, không nhận userId/createdAt/completionPercent.

Ví dụ CAND-P02 request:

```json
{"fullName":"Nguyễn Văn An","headline":"Java Developer","phone":"0900000000","location":"Hà Nội","skills":["Java","Spring Boot"],"summary":"Phát triển ứng dụng backend."}
```

Ví dụ CAND-P03 request `{"headline":"Backend Developer","version":0}` → 200 (completionPercent chỉ minh họa công thức sau khi duyệt):

```json
{"userId":"4d6bfc7b-2353-4d39-a930-6bf116a29e75","fullName":"Nguyễn Văn An","headline":"Backend Developer","phone":"0900000000","location":"Hà Nội","skills":["Java","Spring Boot"],"summary":"Phát triển ứng dụng backend.","defaultCvId":null,"completionPercent":100,"createdAt":"2026-12-03T02:00:00Z","updatedAt":"2026-12-03T02:10:00Z","version":1}
```

Ví dụ CAND-P04, 200: `{"items":[{"jobId":7,"availability":"UNAVAILABLE","job":null}],"totalElements":1,"totalPages":1,"page":0,"size":6}`.

Ứng viên đọc đơn/lịch qua nhóm Application mục 9; gợi ý/chat qua nhóm AI mục 11. Không tạo endpoint thứ hai chứa cùng dữ liệu chỉ để đặt dưới candidate.

## 5. Recruiter — CẦN TRIỂN KHAI, PROPOSED

Chưa có controller/DTO/service recruiter. Nguồn yêu cầu: SPEC EMP-01…06, EMP-04 liên kết CAND-08; [DATABASE](./DATABASE.md) mục 3/4/7. Tất cả endpoint sau yêu cầu EMP, lỗi E; dữ liệu bị giới hạn bằng quan hệ user–company được duyệt Q-02, không bằng companyId do client tự nhận sở hữu.

| ID / SPEC | Method và endpoint | Request / pagination/filter/sort | Response và lỗi đặc thù |
| --- | --- | --- | --- |
| REC-P01 / EMP-01 | `GET /api/recruiter/companies` | P; không filter; name asc, id asc | 200 Page<CompanyPrivate>; chỉ công ty có quyền. Không giả định mỗi user chỉ có một công ty. |
| REC-P02 / EMP-03 | `GET /api/recruiter/jobs` | P; companyId legacy tùy chọn; publicationStatus tùy chọn theo Q-03; createdAt desc, id desc | 200 Page<ManagedJob>; 404 company ngoài quyền nếu chỉ định. |
| REC-P03 / EMP-04 | `GET /api/recruiter/jobs/{jobId}/applications` | P; status tùy chọn theo Q-05; mặc định createdAt desc,id desc | 200 Page<RecruiterApplication>; 404 tin ngoài quyền. Lọc/xếp theo điểm chỉ sau khi chốt chọn lần phân tích nào ở Q-07, không tự dùng điểm cũ. |
| REC-P04 / EMP-06 | `GET /api/recruiter/dashboard` | companyId tùy chọn; from/to instant bắt buộc, from<to; phạm vi [from,to) | 200 DashboardReport; 404 company ngoài quyền. Q-08 chốt metrics/kỳ, không trả số “tiết kiệm thời gian” giả. |

CompanyPrivate/ManagedJob ở mục 6/7; RecruiterApplication ở mục 9; DashboardReport ở mục 10. Không có API đọc toàn bộ hồ sơ ứng viên không gắn đơn/tin được phép. Shortlist/loại qua API quyết định Application; tạo lịch qua cùng bản ghi interview. Đánh dấu “mời” không mặc nhiên tạo lịch hoặc gửi thông báo.

Ví dụ REC-P01 `GET /api/recruiter/companies?page=0&size=6` → 200 page chứa CompanyPrivate. REC-P02 `GET /api/recruiter/jobs?companyId=3&publicationStatus=PENDING` → 200:

```json
{"items":[],"totalElements":0,"totalPages":0,"page":0,"size":6}
```

REC-P03 dùng cùng cấu trúc page với items là RecruiterApplication, không trả dữ liệu C mẫu khi chưa có đơn. Ví dụ REC-P04 `GET /api/recruiter/dashboard?companyId=3&from=2026-12-01T00%3A00%3A00Z&to=2027-01-01T00%3A00%3A00Z` trả ví dụ report ở mục 10.4 sau khi metric definitions được duyệt.

## 6. Company — CẦN TRIỂN KHAI, PROPOSED

HIỆN CÓ chỉ có CompanySummary lồng trong home/job; không có API công ty độc lập. Không thêm public company detail từ tên Mockups vì chưa có yêu cầu trang công ty công khai. EMP-01 cần API tạo/đọc/sửa hồ sơ; quyền và cách liên kết công ty có sẵn phải chốt Q-02, không cho NTD nhận công ty bằng cách nhập đúng tên.

`CompanyInput={name:string,industry:string|null,companySize:string|null,website:string|null,description:string|null}`. Theo DATABASE đề xuất: name trim không rỗng≤150, industry≤150, companySize≤100, website≤500; URL website chỉ http/https, không dùng làm địa chỉ backend tự fetch. Description TEXT và giới hạn request phải chốt Q-03. Không UNIQUE name/website ngầm. LogoText bắt buộc trong DB hiện có; đề xuất backend sinh chữ đại diện≤20 từ name khi tạo, không thêm upload logo.

`CompanyPrivate={id:legacyId,name:string,logoText:string,industry:string|null,companySize:string|null,website:string|null,description:string|null,verificationStatus:string|null,createdAt:instant|null,updatedAt:instant|null,version:integer}`. NULL legacy là chưa biết; không giả là đã duyệt. Không trả danh sách thành viên/chủ vì cardinality chưa chốt.

| ID / SPEC | Method và endpoint | Request / quyền | Response và status; ngoài lỗi E |
| --- | --- | --- | --- |
| COM-P01 / EMP-01 | `POST /api/companies` | EMP; CompanyInput, đủ năm field kể cả nullable; server liên kết người tạo theo chính sách Q-02 | 201 CompanyPrivate; 409 nếu có xung đột nghiệp vụ đã được duyệt, không tự gộp tên trùng. |
| COM-P02 / EMP-01 | `GET /api/companies/{companyId}` | EMP có quyền; — | 200 CompanyPrivate; 404 ngoài quyền/không có. |
| COM-P03 / EMP-01 | `PATCH /api/companies/{companyId}` | EMP có quyền + CSRF; một phần CompanyInput + version | 200 CompanyPrivate; 404/409 version hoặc trạng thái không cho sửa. |

Không tự tạo API xóa công ty/chuyển chủ/mời thành viên. Điều kiện công ty được duyệt mới đăng tin, thay hồ sơ có cần duyệt lại và ngày khởi tạo legacy đều chờ Q-02/03.

Ví dụ COM-P01 request → 201:

```json
{"name":"Công ty Ví dụ","industry":"Phần mềm","companySize":"50–100","website":"https://example.com","description":"Phát triển sản phẩm số."}
```

```json
{"id":3,"name":"Công ty Ví dụ","logoText":"CV","industry":"Phần mềm","companySize":"50–100","website":"https://example.com","description":"Phát triển sản phẩm số.","verificationStatus":"PENDING","createdAt":"2026-12-03T02:00:00Z","updatedAt":"2026-12-03T02:00:00Z","version":0}
```

PENDING là trạng thái đề xuất minh họa; chưa chốt việc mọi hồ sơ mới tự vào hàng chờ. COM-P03 request `{"website":"https://example.org","version":0}` → 200 CompanyPrivate mới version=1; COM-P02 trả cùng schema. POST tạo công ty chưa có unique intent key trong DATABASE, không tự retry khi mất response; cần đối soát danh sách/quy trình Q-02.

## 7. Job

### 7.1. HIỆN CÓ — 4 API công khai

Nguồn: [JobCatalogController](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [DTO jobs](../Backend/src/main/java/com/jobconnect/jobs/dto), [jobs-api.js](../Frontend/src/jobs-api.js).

| ID / SPEC | Method và endpoint | Request | Response | Lỗi đặc thù |
| --- | --- | --- | --- | --- |
| JOB-E01 / PUB-01 | `GET /api/home` | PUBLIC; không query/body/path | 200 Home | Lỗi chung mục 2.1. |
| JOB-E02 / CAND-01 | `GET /api/jobs` | PUBLIC; query ở bảng sau, không body | 200 Page<Job> | 400 INVALID_PARAMETERS. |
| JOB-E03 / CAND-01 | `GET /api/jobs/filters` | PUBLIC; không query/body/path | 200 `{locations:string[],skills:string[]}` | Lỗi chung. |
| JOB-E04 / CAND-02 | `GET /api/jobs/{id}` | PUBLIC; path Long, không query/body | 200 JobDetail | 400 sai kiểu; 404 JOB_NOT_FOUND với tin không public/hết hạn/không có, kể cả ID không dương. |

| Query JOB-E02 | Kiểu/default | Validation và ngữ nghĩa chính xác |
| --- | --- | --- |
| q | string, `""` | Trim≤200; contains chức danh/tên công ty/từng kỹ năng; không tìm mô tả. Escape `%`, `_`, `!` như ký tự literal; so sánh chịu ảnh hưởng collation DB. |
| location | string, `""` | Trim≤100; bằng địa điểm, kết hợp AND với filter khác. Không tìm địa điểm gần đúng/khoảng cách. |
| company | Long, không có mặc định | Nếu có phải >0; filter theo company.id. Công ty không có/không có tin khớp trả page rỗng, không 404. |
| page | int, 0 | 0–10000, chỉ số bắt đầu từ 0. |
| size | int, 6 | 1–20. |
| experience | string, `""` | Trim≤10; `""`, junior (<2), mid (2–3), senior (≥4 năm). |
| sort | string, newest | Trim≤10; newest hoặc salary. Newest: createdAt desc,id desc. Salary: coalesce(salaryMin,salaryMax) desc, sau đó createdAt desc,id desc; thiếu cả hai ở cuối theo MySQL. Không sort theo salaryMax trước hoặc relevance AI. |

Không có query lọc mức lương tối thiểu/tối đa, loại hình, category hoặc skills riêng. Kỹ năng gợi ý được đưa vào q. Không cam kết xử lý query lặp/trùng hoặc mọi tham số lạ bị từ chối vì source chưa định nghĩa contract đó. Frontend tạo URL bằng jobSearchParams; readJobSearch hiện cố định size=6 khi đọc route.

| DTO HIỆN CÓ | Response body đầy đủ |
| --- | --- |
| CompanySummary | `{id:number,name:string,logoText:string}` |
| Job | `{id:number,title:string,company:CompanySummary,location:string,employmentType:string,salaryMin:number|null,salaryMax:number|null,experienceYears:integer,skills:string[],createdAt:instant,expiresAt:instant|null}` |
| JobDetail | `{job:Job,description:string,requirements:string,benefits:string}` |
| Page<Job> | `{items:Job[],totalElements:integer,totalPages:integer,page:integer,size:integer}` |
| Home | `{stats:{jobCount:integer,companyCount:integer},companies:CompanySummary[],featuredJobs:Job[],categories:{name:string,keyword:string,icon:string,jobCount:integer}[],locations:string[]}` |

Chỉ `published=true` và expiresAt NULL hoặc > thời điểm truy vấn được đọc công khai. Home companies tối đa 6 sắp name asc,id asc; featuredJobs tối đa 6 ưu tiên featured desc,createdAt desc,id desc, có thể gồm tin không featured. Categories là bốn lối tắt cố định, số đếm thật; không phải danh mục admin. Locations distinct sắp alphabet; filters.skills loại chuỗi trim rỗng, tối đa 6, xếp số tin distinct giảm dần rồi tên kỹ năng tăng dần. Không có pagination cho home/filters.

Ví dụ JOB-E01 200 khi chưa có dữ liệu:

```json
{"stats":{"jobCount":0,"companyCount":0},"companies":[],"featuredJobs":[],"categories":[{"name":"Lập trình Java","keyword":"Java","icon":"code","jobCount":0},{"name":"Phát triển Frontend","keyword":"React","icon":"grid","jobCount":0},{"name":"DevOps & Hạ tầng","keyword":"DevOps","icon":"sliders","jobCount":0},{"name":"Phát triển Backend","keyword":"Spring Boot","icon":"file","jobCount":0}],"locations":[]}
```

Ví dụ JOB-E02 `GET /api/jobs?q=Java&location=H%C3%A0%20N%E1%BB%99i&company=3&experience=mid&sort=salary&page=0&size=6` → 200:

```json
{"items":[{"id":12,"title":"Java Developer","company":{"id":3,"name":"Công ty Ví dụ","logoText":"CV"},"location":"Hà Nội","employmentType":"Toàn thời gian","salaryMin":20000000,"salaryMax":30000000,"experienceYears":2,"skills":["Java","Spring Boot"],"createdAt":"2026-12-03T02:00:00Z","expiresAt":"2027-01-03T02:00:00Z"}],"totalElements":1,"totalPages":1,"page":0,"size":6}
```

JOB-E03 200 `{"locations":["Hà Nội"],"skills":["Java","Spring Boot"]}`. JOB-E04 `GET /api/jobs/12` → 200:

```json
{"job":{"id":12,"title":"Java Developer","company":{"id":3,"name":"Công ty Ví dụ","logoText":"CV"},"location":"Hà Nội","employmentType":"Toàn thời gian","salaryMin":20000000,"salaryMax":30000000,"experienceYears":2,"skills":["Java","Spring Boot"],"createdAt":"2026-12-03T02:00:00Z","expiresAt":"2027-01-03T02:00:00Z"},"description":"Phát triển backend.","requirements":"Có kinh nghiệm Java.","benefits":"Đào tạo chuyên môn."}
```

Không có kết quả: 200 page items=[]; tin unavailable: 404 `{"code":"JOB_NOT_FOUND","message":"Việc làm không còn được tuyển hoặc không tồn tại.","fieldErrors":{}}`. Nội dung description/requirements/benefits là text, frontend không render HTML tùy ý. Tất cả bốn endpoint đã có getHome/getJobs/getJobFilters/getJob; chi tiết mở dialog qua query UI `job`, query này không phải parameter của GET detail API.

### 7.2. Quản lý tin CẦN TRIỂN KHAI — PROPOSED

Nguồn SPEC EMP-02/03, ADM-03, Q-02/03; DATABASE mục 3.2. Tất cả API sau yêu cầu EMP có quyền company/job, CSRF khi ghi và lỗi E.

`JobInput={title:string,location:string,employmentType:string,salaryMin:number|null,salaryMax:number|null,experienceYears:integer,description:string,requirements:string,benefits:string,skills:string[],expiresAt:instant|null}`. Title trim không rỗng≤200 (demo 150 chưa áp thành rule), location≤100 và employmentType≤60 không rỗng; salary không âm và max≥min nếu đủ hai đầu, được null theo DB; experienceYears≥0. Description/requirements/benefits là string bắt buộc theo schema, yêu cầu không rỗng/giới hạn text, số skill và hạn tuyển phải chốt Q-03. Skill≤80 theo bảng cũ, giữ thứ tự/trùng chuỗi nếu chưa duyệt chuẩn hóa. categoryId tùy chọn chỉ thêm sau khi có bảng danh mục, không bắt buộc payload mới phụ thuộc danh mục chưa triển khai.

`ManagedJob={job:Job,description:string,requirements:string,benefits:string,published:boolean,featured:boolean,publicationStatus:string|null,updatedAt:instant|null,version:integer}`. Không cho client tự ghi published/featured/companyId qua PATCH. `publicationStatus` đề xuất DRAFT/PENDING/APPROVED/REJECTED/CLOSED, không phải enum đã có. Tiêu chí chuyển trạng thái, bản sửa có cần duyệt lại và xử lý legacy phải chốt trước code.

| ID / SPEC | Method và endpoint | Input | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| JOB-P01 / EMP-02 | `POST /api/companies/{companyId}/jobs` | JobInput; tạo tin DRAFT theo phương án workflow đề xuất | 201 ManagedJob; 404 company ngoài quyền; 409 nếu điều kiện đăng tin chưa đạt theo chính sách được duyệt. |
| JOB-P02 / EMP-03 | `GET /api/recruiter/jobs/{jobId}` | —; không dùng public detail để mở tin nháp | 200 ManagedJob; 404 ngoài quyền/không có. |
| JOB-P03 / EMP-03 | `PATCH /api/recruiter/jobs/{jobId}` | Một phần JobInput + version | 200 ManagedJob; 404/409 version hoặc chuyển trạng thái không hợp lệ. |
| JOB-P04 / EMP-02 | `POST /api/recruiter/jobs/{jobId}/submit` | `{version:integer}`; tin đủ field trước gửi duyệt | 200 ManagedJob với PENDING; 404/409. Không tự xuất bản. |
| JOB-P05 / EMP-03 | `POST /api/recruiter/jobs/{jobId}/close` | `{version:integer}` | 200 ManagedJob, published=false; 404/409. Không xóa đơn/lịch/file. |

POST tạo tin chưa có intent-key trong DATABASE, không tự retry khi mất response. Các action submit/close cần kiểm tra trạng thái/version trong transaction; không dùng như lệnh toggle khi retry. Endpoint DELETE job không được đề xuất vì SPEC chỉ yêu cầu đóng và bảo toàn lịch sử.

Ví dụ JOB-P01 request:

```json
{"title":"Java Developer","location":"Hà Nội","employmentType":"Toàn thời gian","salaryMin":20000000,"salaryMax":30000000,"experienceYears":2,"description":"Phát triển backend.","requirements":"Có kinh nghiệm Java.","benefits":"Đào tạo chuyên môn.","skills":["Java","Spring Boot"],"expiresAt":"2027-01-03T02:00:00Z"}
```

Response 201 là ManagedJob, job có schema Job ở mục 7.1, publicationStatus=DRAFT, published=false, version=0. JOB-P03 request `{"title":"Backend Java Developer","version":0}` → 200 ManagedJob version=1; JOB-P04 request `{"version":1}` → 200 ManagedJob PENDING/version=2; JOB-P05 dùng version hiện tại và trả CLOSED/published=false nếu workflow cho phép. Các trạng thái ví dụ là PROPOSED.

## 8. CV — CẦN TRIỂN KHAI, PROPOSED

Nguồn: SPEC CAND-06/Q-04, [ARCHITECTURE mục 8](./ARCHITECTURE.md), [DATABASE mục 4](./DATABASE.md). Chưa có multipart/download API hoặc storage client trong source. Tất cả API owner sau yêu cầu CAND, lỗi E; NTD tải file theo đơn tại mục 9, không gọi endpoint owner với userId tùy ý.

`CvFile={id:newId,originalName:string,contentType:string,sizeBytes:integer>0,storageStatus:"UPLOADING"|"READY"|"FAILED"|"DELETE_PENDING"|"DELETED",isDefault:boolean,createdAt:instant,updatedAt:instant,errorCode:string|null,version:integer}`. isDefault tính từ hồ sơ, không tạo cột thứ hai; version ánh xạ row_version để client gửi precondition khi xóa. Không trả bucket/objectKey/credentials hoặc raw extracted text. File immutable: upload mới tạo ID mới, không thay nội dung đã READY tại cùng ID.

| ID / SPEC | Method và endpoint | Request / validation / pagination | Response và status; ngoài lỗi E |
| --- | --- | --- | --- |
| CV-P01 / CAND-06 | `GET /api/cvs` | P; createdAt desc,id desc; không filter; owner lấy từ phiên | 200 Page<CvFile>; phạm vi file đã xóa/ẩn theo Q-04. |
| CV-P02 / CAND-06 | `POST /api/cvs` | multipart/form-data, đúng một part `file` binary; CSRF; không JSON/base64/userId/key | 201 CvFile READY sau lưu object và metadata thành công; 413 FILE_TOO_LARGE, 415 loại không hỗ trợ, 400 FILE_INVALID, 503 storage. |
| CV-P03 / CAND-06 | `GET /api/cvs/{cvId}` | —; owner | 200 CvFile; 404. Cho phép đối soát metadata trạng thái đã tồn tại. |
| CV-P04 / CAND-06 | `GET /api/cvs/{cvId}/content` | —; owner, chỉ READY | 200 binary đúng MIME, Content-Disposition attachment với filename an toàn; 404, 409 INVALID_STATE hoặc 503 storage. Không JSON thành công. |
| CV-P05 / CAND-06 | `PUT /api/candidate/default-cv` | `{cvId:newId,version:integer}`; CSRF; version của profile, file READY cùng owner | 200 CandidateProfile; 404,409 version/trạng thái. Nếu chưa có profile cần hoàn tất hồ sơ theo Q-03/04. |
| CV-P06 / CAND-06 | `DELETE /api/cvs/{cvId}` | query version bắt buộc, version của CvFile; CSRF; không body | 202 CvFile DELETE_PENDING nếu cần xóa nền; 200 CvFile DELETED nếu đã hoàn tất; 404,409 version/RESOURCE_IN_USE. Không 204 với body. |

Giới hạn định dạng thực sự đọc được, dung lượng/tổng số file, file scan/OCR, chống nội dung độc hại, giới hạn proxy và các trường validation chưa chốt Q-04/09. Không tự chọn PDF-only/5 MB hoặc tuyên bố DOCX đã được hỗ trợ. Kiểm tra nội dung/MIME/tên file ở backend; không chỉ extension. Không trả 201 READY khi storage mới UPLOADING/FAILED. Upload không có intent-key trong DATABASE nên không tự retry file khi mất response; cần đối soát trước, nếu cần dedupe bền vững phải duyệt thêm thiết kế.

CV-P06 chỉ triển khai sau khi duyệt chính sách CV gắn đơn/AI/retention. Có thể từ chối xóa file đang được tham chiếu bằng 409; không coi đó là chính sách giữ PII vĩnh viễn. Nếu xóa CV mặc định được phép, cập nhật con trỏ sang CV còn lại theo hành vi demo trong transaction có kiểm soát phiên bản hồ sơ; trả status xóa không có nghĩa mọi bản sao/snapshot đã purge. Lặp DELETE cùng version cũ có thể nhận 409, không được tuyên bố đã xóa object nếu chưa hoàn tất.

Ví dụ CV-P02: part `file` có filename `CV-An.pdf`, MIME/nội dung phải hợp lệ theo chính sách được duyệt. Không có JSON request cho binary. Response minh họa 201:

```json
{"id":"21","originalName":"CV-An.pdf","contentType":"application/pdf","sizeBytes":123456,"storageStatus":"READY","isDefault":false,"createdAt":"2026-12-03T03:00:00Z","updatedAt":"2026-12-03T03:00:00Z","errorCode":null,"version":1}
```

CV-P01 page chứa CvFile; CV-P03 trả object trên. CV-P05 request `{"cvId":"21","version":1}` → 200 CandidateProfile defaultCvId="21",version=2 (version của profile, khác version file). CV-P06 `DELETE /api/cvs/21?version=1` → 202 CvFile storageStatus=DELETE_PENDING và version mới; cần định nghĩa tác động isDefault sau chuyển trạng thái theo Q-04. CV-P04 thành công là byte stream; lỗi trước khi bắt đầu stream dùng ApiError, lỗi giữa stream không thể đổi sang JSON 200 giả.

Frontend khi triển khai: helper requestWithCsrf đang JSON.stringify/đặt JSON Content-Type, request đang đọc JSON. Phải lấy lại CSRF/cookie nhưng gửi FormData để browser tự đặt boundary và đọc Blob/stream cho download; không dùng hai helper nguyên trạng cho file. Không thêm presigned URL/direct upload/SSE trong contract này.

## 9. Application và phỏng vấn — CẦN TRIỂN KHAI, PROPOSED

Nguồn: SPEC CAND-07/08/09, EMP-04/05, Q-04/05/06; DATABASE applications/interviews. Quyền chỉ candidate nộp với CV, trạng thái, nộp lại/rút đơn và khả năng xem sau đóng tin vẫn là chính sách cần duyệt. Không có API rút/xóa đơn được tự thêm từ ý tưởng CRUD.

### 9.1. DTO và validation đề xuất

| Schema | Field và kiểu |
| --- | --- |
| ApplyInput | `{jobId:legacyId,cvId:newId,aiConsent:boolean,consentPolicyVersion:string|null}`; job/CV phải hợp lệ, READY cùng owner; consent=true cần policy version đúng chính sách backend đang cung cấp. Không nhận candidateUserId/status/score/snapshot từ client. |
| Application | `{id:newId,jobId:legacyId,candidateUserId:UUID,cvId:newId,status:string,jobSnapshot:{schemaVersion:integer,job:Job},aiConsent:{granted:boolean,grantedAt:instant|null,policyVersion:string|null,revokedAt:instant|null},createdAt:instant,updatedAt:instant,version:integer}`. Job snapshot giới hạn dữ liệu công khai lúc nộp; không là quyền mở tin nháp về sau. |
| RecruiterApplication | Application cộng `candidate:{userId:UUID,fullName:string,headline:string|null}` và `cv:{id:newId,originalName:string,contentType:string,sizeBytes:integer}`. Candidate là thông tin hiện tại được phép, không tuyên bố hồ sơ đã có snapshot đầy đủ; CV tham chiếu bản immutable lúc nộp. |
| InterviewInput | `{startsAt:instant,endsAt:instant|null,timezoneName:string,method:string,meetingDetails:string|null}`; method đề xuất GOOGLE_MEET/OFFICE/PHONE; nếu endsAt có thì >startsAt. Timezone hợp lệ IANA≤64. Meeting details là TEXT có giới hạn cần duyệt. |
| Interview | InterviewInput cộng `{id:newId,applicationId:newId,status:string,createdAt:instant,updatedAt:instant,respondedAt:instant|null,cancelledAt:instant|null,version:integer}`. Trạng thái đề xuất PENDING/ACCEPTED/DECLINED/CANCELLED. |

Application status đề xuất SUBMITTED/REVIEWING/SHORTLISTED/REJECTED; không trộn vào interview status hoặc coi AI thấp là REJECTED. Quy tắc transition và các label UI chờ Q-05. SnapshotCV là tham chiếu file immutable được đề xuất trong DATABASE, không phải tự copy text CV vào mỗi response. AiConsent chỉ trạng thái hiện tại/lần gần nhất; lịch sử nhiều lần chưa được thiết kế thành ledger.

### 9.2. Endpoint đơn

Tất cả có lỗi E; thao tác ghi có CSRF.

| ID / SPEC | Method và endpoint | Input / quyền / filter | Response; lỗi đặc thù |
| --- | --- | --- | --- |
| APP-P01 / CAND-07 | `POST /api/applications` | CAND; ApplyInput; Idempotency-Key bắt buộc | 201 Application khi tạo; 200 cùng Application khi replay đã commit; 404 job/CV không hợp lệ trong phạm vi; 409 trạng thái/trùng key/policy nộp lại; không đợi AI thành công. |
| APP-P02 / CAND-08 | `GET /api/applications` | CAND; P; status tùy chọn; createdAt desc,id desc | 200 Page<Application> của mình. Tổng đơn thể hiện totalElements đúng phạm vi filter, không mặc định là tổng mọi trạng thái. |
| APP-P03 / CAND-08, EMP-04 | `GET /api/applications/{applicationId}` | CAND sở hữu hoặc EMP có quyền tin; — | 200 Application cho CAND, RecruiterApplication cho EMP; hai projection được mô tả rõ theo quyền; 404. Không cấp ADM mặc định. |
| APP-P04 / EMP-04 | `PATCH /api/applications/{applicationId}/status` | EMP có quyền; `{status:string,version:integer}`; allowlist transition Q-05, không nhận AI score | 200 RecruiterApplication; 404/409 transition/version; shortlist/loại là quyết định con người. |
| APP-P05 / EMP-04 | `GET /api/applications/{applicationId}/cv/content` | EMP có quyền hoặc CAND sở hữu đơn; — | 200 attachment binary; 404,409 CV không READY,503 storage. Không dùng GET CV owner để vượt quyền. |
| APP-P06 / BR-P03, Q-07 | `PATCH /api/applications/{applicationId}/ai-consent` | CAND sở hữu; `{granted:boolean,policyVersion:string|null,version:integer}`; granted=true cần policy hợp lệ | 200 Application; 404/409 version/policy/trạng thái. NTD không thay consent của ứng viên. |

ConsentPolicyVersion trong ApplyInput không được tự động chấp nhận chỉ vì client gửi string. Trước triển khai phải có nội dung/version chính sách hiển thị đáng tin cậy và quy tắc chấp nhận/rút Q-07; tài liệu không tự tạo hệ quản lý nội dung pháp lý hoặc coi đồng ý với điều khoản chung là consent AI.

Idempotency APP-P01 bảo vệ cùng ý định; **không tự đặt unique(jobId,candidateId)**. Hai key khác nhau cùng tin phải tuân thủ Q-05 về ứng tuyển lại, không suy rằng cả hai đều được chấp nhận. CV mặc định đổi sau nộp không sửa cvId của đơn. Nếu chọn auto AI trigger, lưu intent AI trong cùng transaction đơn, worker sau commit; không tính phí hai lần vì đồng thời auto trigger và nút chấm.

Ví dụ APP-P01 header `Idempotency-Key: 65cdf0a0-f797-4dbe-a937-369a99aa9a55`, request → 201:

```json
{"jobId":12,"cvId":"21","aiConsent":false,"consentPolicyVersion":null}
```

```json
{"id":"31","jobId":12,"candidateUserId":"4d6bfc7b-2353-4d39-a930-6bf116a29e75","cvId":"21","status":"SUBMITTED","jobSnapshot":{"schemaVersion":1,"job":{"id":12,"title":"Java Developer","company":{"id":3,"name":"Công ty Ví dụ","logoText":"CV"},"location":"Hà Nội","employmentType":"Toàn thời gian","salaryMin":20000000,"salaryMax":30000000,"experienceYears":2,"skills":["Java","Spring Boot"],"createdAt":"2026-12-03T02:00:00Z","expiresAt":"2027-01-03T02:00:00Z"}},"aiConsent":{"granted":false,"grantedAt":null,"policyVersion":null,"revokedAt":null},"createdAt":"2026-12-03T03:10:00Z","updatedAt":"2026-12-03T03:10:00Z","version":0}
```

APP-P02 `GET /api/applications?status=SUBMITTED&page=0&size=6` trả Page<Application>. APP-P04 request `{"status":"SHORTLISTED","version":0}` trả RecruiterApplication status mới/version=1 nếu transition được duyệt. APP-P06 ví dụ `{"granted":true,"policyVersion":"ai-policy-example-v1","version":1}` chỉ được chấp nhận nếu đúng policy server; response cập nhật consent timestamp/version, không do client cung cấp timestamp.

### 9.3. Endpoint phỏng vấn có điều kiện

| ID / SPEC | Method và endpoint | Input / quyền / pagination | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| INT-P01 / CAND-09, EMP-05 | `GET /api/interviews` | CAND/EMP theo người nhận/tin có quyền; P, status/from/to tùy chọn; từ/to nếu đủ phải from<to; lọc startsAt thuộc [from,to); startsAt asc,id asc | 200 Page<Interview>. Không đọc theo tên người nhận. |
| INT-P02 / EMP-05 | `POST /api/applications/{applicationId}/interviews` | EMP có quyền; InterviewInput + CSRF | 201 Interview PENDING; 404,409 INTERVIEW_CONFLICT nếu vi phạm chính sách trùng được duyệt. |
| INT-P03 / CAND-09 | `PATCH /api/interviews/{interviewId}/response` | CAND nhận lời mời; `{response:"ACCEPTED"|"DECLINED",version:integer}` + CSRF | 200 Interview; 404/409 version/không còn PENDING. |
| INT-P04 / EMP-05 | `POST /api/interviews/{interviewId}/cancel` | EMP có quyền; `{version:integer}` + CSRF | 200 Interview CANCELLED; 404/409. Giữ bản ghi lịch. |

Phương án gắn đơn cần duyệt Q-06; không tự cho mời ngoài đơn bằng applicationId null. Quy tắc lịch quá khứ/thời lượng/phạm vi trùng/hủy cạnh tranh phải được duyệt; không UNIQUE startsAt toàn hệ thống. Chọn GOOGLE_MEET chỉ ghi hình thức/link được phép, không tự tạo phòng hoặc gửi email/SMS. POST tạo lịch chưa có intent-key trong DATABASE, không tự retry có thể tạo hai lời mời.

Ví dụ INT-P02 request → 201:

```json
{"startsAt":"2026-12-10T02:00:00Z","endsAt":"2026-12-10T03:00:00Z","timezoneName":"Asia/Ho_Chi_Minh","method":"PHONE","meetingDetails":"Bộ phận tuyển dụng sẽ gọi theo thông tin liên hệ đã xác nhận."}
```

```json
{"id":"41","applicationId":"31","startsAt":"2026-12-10T02:00:00Z","endsAt":"2026-12-10T03:00:00Z","timezoneName":"Asia/Ho_Chi_Minh","method":"PHONE","meetingDetails":"Bộ phận tuyển dụng sẽ gọi theo thông tin liên hệ đã xác nhận.","status":"PENDING","createdAt":"2026-12-03T04:00:00Z","updatedAt":"2026-12-03T04:00:00Z","respondedAt":null,"cancelledAt":null,"version":0}
```

INT-P03 request `{"response":"ACCEPTED","version":0}` → 200 cùng Interview status=ACCEPTED/respondedAt có giá trị/version=1. INT-P04 request `{"version":1}` → 200 CANCELLED/cancelledAt có giá trị/version=2 nếu workflow cho phép.

## 10. Admin — CẦN TRIỂN KHAI, PROPOSED

Không có endpoint nhóm này hoặc ADMIN thật. Trước triển khai cần ADM-08/Q-02 và đồng bộ schema/enum/security/frontend; không tạo API bootstrap admin công khai. Mọi endpoint dưới đây yêu cầu ADM, CSRF cho ghi, lỗi E. Quyền xem danh sách user không tự cấp quyền đọc file CV hoặc transcript chat.

### 10.1. Người dùng và kiểm duyệt

| Schema | Field và kiểu đề xuất |
| --- | --- |
| AdminUser | `{id:UUID,fullName:string,email:string,accountType:"candidate"|"employer"|"admin",status:"PENDING_VERIFICATION"|"ACTIVE",lockedAt:instant|null,createdAt:instant}`; không password_hash/token. Khóa là metadata riêng, không đổi status thành pending. |
| ModerationDecision | `{id:newId,targetType:"COMPANY"|"JOB",targetId:string,actorUserId:UUID,reviewedVersion:integer,decision:"APPROVED"|"REJECTED",reason:string|null,createdAt:instant}`; targetId chuỗi biểu diễn ID legacy trong projection decision, không đổi ID Company/Job. |
| ViolationReport | `{id:newId,jobId:legacyId,reporterUserId:UUID|null,description:string,status:"PENDING"|"RESOLVED"|"DISMISSED",handledByUserId:UUID|null,resolution:string|null,handledAt:instant|null,createdAt:instant,updatedAt:instant}`; trường reporter chỉ trong quyền xử lý được duyệt. |

| ID / SPEC | Method và endpoint | Request / pagination/filter/sort | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| ADM-P01 / ADM-01 | `GET /api/admin/users` | P; q trim≤254 tìm contains tên/email, accountType/status/locked tùy chọn; createdAt desc,id desc | 200 Page<AdminUser>. Filter locked boolean không suy từ pending. |
| ADM-P02 / ADM-01 | `PATCH /api/admin/users/{userId}` | `{expected:{accountType:string,lockedAt:instant|null},accountType?:string,locked?:boolean,reason?:string}`; ít nhất một thay đổi; role allowlist trên | 200 AdminUser; 404/409 state conflict. Khóa dòng và đối chiếu expected trước update; app_users chưa có row_version trong DATABASE. |
| ADM-P03 / ADM-02 | `GET /api/admin/companies` | P; verificationStatus tùy chọn; createdAt desc,id desc, NULL legacy sau cùng | 200 Page<CompanyPrivate>. Giá trị filter trạng thái chờ Q-02/03. |
| ADM-P04 / ADM-02 | `POST /api/admin/companies/{companyId}/decisions` | `{decision:"APPROVED"|"REJECTED",reason:string|null,version:integer}` | 201 ModerationDecision; 404/409 version/state. Ghi decision + trạng thái cùng transaction. |
| ADM-P05 / ADM-03 | `GET /api/admin/jobs` | P; publicationStatus/companyId tùy chọn; createdAt desc,id desc | 200 Page<ManagedJob>, gồm tin chờ theo quyền; không gọi public jobs để xem nháp. |
| ADM-P06 / ADM-03 | `POST /api/admin/jobs/{jobId}/decisions` | Như ADM-P04, version của job được xem xét | 201 ModerationDecision; 404/409 version/state. Published theo workflow được duyệt, hết hạn vẫn không public. |
| ADM-P07 / ADM-04 | `GET /api/admin/violation-reports` | P; status tùy chọn; createdAt desc,id desc | 200 Page<ViolationReport>. Nguồn tiếp nhận báo cáo còn Q-08. |
| ADM-P08 / ADM-04 | `PATCH /api/admin/violation-reports/{reportId}` | `{expectedStatus:"PENDING",status:"RESOLVED"|"DISMISSED",resolution:string|null}`; khóa/kiểm tra trạng thái nguyên tử | 200 ViolationReport; 404/409. Không tự xóa tin/khóa người dùng khi resolve. |

expected ở ADM-P02 là precondition kỹ thuật đề xuất vì thiết kế DB chưa có version user; không trả version giả. Nó chỉ so trạng thái hiện tại được khai báo, không là lịch sử version đầy đủ. Cần chốt tự khóa/hạ quyền/admin cuối cùng và phiên authority cũ Q-02; một PATCH role không tự thu hồi mọi phiên. ADM-P04/06 POST quyết định không tự retry khi mất response; cập nhật có điều kiện và kiểm chứng trạng thái hiện tại tránh tạo quyết định cạnh tranh.

Ví dụ ADM-P02 request `{"expected":{"accountType":"employer","lockedAt":null},"locked":true,"reason":"Lý do đã được xác minh theo quy trình quản trị."}` → 200 AdminUser cùng status ACTIVE, lockedAt timestamp mới. ADM-P04/06 request `{"decision":"APPROVED","reason":null,"version":2}` → 201:

```json
{"id":"61","targetType":"JOB","targetId":"12","actorUserId":"ad280c75-2ed5-4052-8487-34b3cad707c0","reviewedVersion":2,"decision":"APPROVED","reason":null,"createdAt":"2026-12-03T04:10:00Z"}
```

ADM-P08 request `{"expectedStatus":"PENDING","status":"DISMISSED","resolution":"Không đủ bằng chứng theo quy trình đã duyệt."}` → 200 ViolationReport trạng thái DISMISSED, actor/time do server ghi. Rule lý do bắt buộc, scope báo cáo và chế tài đều cần Q-03/08, không suy từ toast demo.

### 10.2. Danh mục

`CatalogItem={id:newId,name:string,createdAt:instant,updatedAt:instant}`. Các endpoint có lỗi E, quyền ADM. Tên trim không rỗng; category≤100, skill≤80 theo DATABASE; chuẩn UNIQUE hoa/thường/dấu và xóa khi đang dùng chờ Q-03. Hai loại tách bảng, không chấp nhận type tùy ý làm tên bảng SQL.

| ID / SPEC | Method và endpoint | Request / query | Response; lỗi đặc thù |
| --- | --- | --- | --- |
| ADM-P09 / ADM-05 | `GET /api/admin/job-categories` | P; q≤100 tùy chọn; name asc,id asc | 200 Page<CatalogItem>. |
| ADM-P10 / ADM-05 | `POST /api/admin/job-categories` | `{name:string}` | 201 CatalogItem; 409 DUPLICATE_NAME theo policy được duyệt. |
| ADM-P11 / ADM-05 | `DELETE /api/admin/job-categories/{categoryId}` | — | 200 Message; 404/409 RESOURCE_IN_USE. Không cascade xóa tin. |
| ADM-P12 / ADM-05 | `GET /api/admin/skills` | P; q≤80 tùy chọn; name asc,id asc | 200 Page<CatalogItem>. |
| ADM-P13 / ADM-05 | `POST /api/admin/skills` | `{name:string}` | 201 CatalogItem; 409 DUPLICATE_NAME. |
| ADM-P14 / ADM-05 | `DELETE /api/admin/skills/{skillId}` | — | 200 Message; 404/409 RESOURCE_IN_USE. Không xóa chuỗi trong job_skills cũ. |

Ví dụ POST skill `{"name":"Java"}` → 201 `{"id":"71","name":"Java","createdAt":"2026-12-03T04:15:00Z","updatedAt":"2026-12-03T04:15:00Z"}`; POST category `{"name":"Phát triển phần mềm"}` trả cùng schema. GET trả Page<CatalogItem>; DELETE thành công `{"message":"Đã xóa mục danh mục."}`. POST tạo danh mục không mặc nhiên idempotent, unique tên không thay khóa ý định trước khi chuẩn tên được duyệt.

### 10.3. Audit, AI settings và giám sát

| Schema | Field và kiểu đề xuất |
| --- | --- |
| AuditLog | `{id:newId,actorUserId:UUID|null,action:string,targetType:string,targetId:string|null,detail:object|null,correlationId:string|null,createdAt:instant}`; detail đã lọc PII/secrets, không raw row CV/chat. |
| AiSetting | `{feature:"CV_SCREENING"|"JOB_SEARCH",enabled:boolean,scoreThreshold:integer|null,skillWeightPercent:integer|null,updatedByUserId:UUID,updatedAt:instant,version:integer}`; threshold/weight 0–100 nếu có, chat không nhận field score. Đây là miền đề xuất cần chốt Q-07, không thay range demo ngầm. |
| AiUsage | `{id:newId,userId:UUID,analysisId:newId|null,chatMessageId:newId|null,attemptNo:integer,feature:string,provider:string,model:string,outcome:"PENDING"|"SUCCEEDED"|"FAILED"|"UNKNOWN",inputTokens:integer|null,outputTokens:integer|null,billedAmount:string|null,currency:string|null,startedAt:instant,completedAt:instant|null,errorCode:string|null}`. Amount DECIMAL biểu diễn string giữ độ chính xác; không tự tính thành hóa đơn. |

| ID / SPEC | Method và endpoint | Request / pagination/filter/sort | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| ADM-P15 / ADM-07 | `GET /api/admin/audit-logs` | P; actorUserId/action/targetType/targetId/from/to tùy chọn; createdAt desc,id desc | 200 Page<AuditLog>; validation field theo độ dài DATABASE, from<to nếu đủ hai đầu. |
| ADM-P16 / ADM-09 | `GET /api/admin/ai/settings` | —; số feature hữu hạn được cấu hình, không phải danh sách vô hạn | 200 AiSetting[]. Không tự seed giá trị demo. |
| ADM-P17 / ADM-09 | `PATCH /api/admin/ai/settings/{feature}` | `{enabled?:boolean,scoreThreshold?:integer|null,skillWeightPercent?:integer|null,version:integer}`; ít nhất một thay đổi | 200 AiSetting; 404/409 version; global/per-analysis precedence và tác động tắt chờ Q-07. |
| ADM-P18 / ADM-09 | `GET /api/admin/ai/usage` | P; feature/outcome/from/to tùy chọn; startedAt desc,id desc | 200 Page<AiUsage>; không đọc raw chat/CV thông qua endpoint usage. |
| ADM-P19 / ADM-09 | `GET /api/admin/ai/metrics` | from/to bắt buộc [from,to), feature tùy chọn | 200 DashboardReport; metric latency/error denominator, phạm vi attempts UNKNOWN cần chốt Q-07/08. Không phải health endpoint đã có. |

Ví dụ ADM-P17 `PATCH /api/admin/ai/settings/CV_SCREENING` request `{"enabled":false,"version":0}` → 200:

```json
{"feature":"CV_SCREENING","enabled":false,"scoreThreshold":null,"skillWeightPercent":null,"updatedByUserId":"ad280c75-2ed5-4052-8487-34b3cad707c0","updatedAt":"2026-12-03T04:20:00Z","version":1}
```

ADM-P15 ví dụ item JSON `{"id":"81","actorUserId":"ad280c75-2ed5-4052-8487-34b3cad707c0","action":"JOB_APPROVED","targetType":"JOB","targetId":"12","detail":{"reviewedVersion":2},"correlationId":null,"createdAt":"2026-12-03T04:10:00Z"}`. Đây là audit tối thiểu, không khóa schema detail thành mọi thuộc tính database. ADM-P18 dùng AiUsage, token/chi phí chưa biết giữ null, không trả 0 giả.

### 10.4. Dashboard, thống kê và xuất file — PROPOSED / NEEDS_VERIFICATION

`DashboardReport={from:instant,to:instant,metrics:{key:string,value:number|null,unit:string,state:"AVAILABLE"|"UNDEFINED"|"UNAVAILABLE"}[],series:{key:string,buckets:{from:instant,to:instant,value:number|null}[]}[]}`. Chốt allowlist key, công thức, kỳ/bucket/múi giờ và nguồn dữ liệu trước triển khai Q-08. UNDEFINED là metric chưa có định nghĩa, UNAVAILABLE là thiếu kết quả đo; không giả 0, không dùng response thiếu số liệu để che lỗi toàn dịch vụ (lỗi đó trả 503/500). Không coi tên metric ví dụ là công thức đã duyệt.

| ID / SPEC | Method và endpoint | Request / quyền | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| ADM-P20 / ADM-06 | `GET /api/admin/statistics` | ADM; from/to bắt buộc, [from,to), from<to; không pagination vì tập metrics hữu hạn | 200 DashboardReport; giới hạn khoảng thời gian/bucket chờ Q-08/09. |
| ADM-P21 / ADM-10 | `GET /api/admin/statistics/export` | ADM; from/to, format bắt buộc theo allowlist sẽ được duyệt; không body | 200 file attachment MIME theo format; 400 format/kỳ sai, 503 tạo file lỗi. Không JSON thành công hoặc toast giả. |

Ví dụ report cho REC-P04/ADM-P19/20 sau khi metric được duyệt:

```json
{"from":"2026-12-01T00:00:00Z","to":"2027-01-01T00:00:00Z","metrics":[{"key":"applicationsCreated","value":0,"unit":"count","state":"AVAILABLE"},{"key":"timeSaved","value":null,"unit":"duration","state":"UNDEFINED"}],"series":[]}
```

REC-P04 chỉ phạm vi công ty được phép, ADM-P19 chỉ phạm vi AI, ADM-P20 theo định nghĩa toàn hệ thống. **ADM-P21 chưa chốt contract file:** format/encoding/header cột/trường PII/giới hạn khối lượng hoặc có cần xử lý nền phải được duyệt Q-08/09; không tự chọn CSV/XLSX/PDF. Không đưa ví dụ JSON thay byte file. Luồng synchronous stream là phương án ban đầu, chưa có endpoint export-job hay quyền xuất raw CV/chat/audit mặc định.

## 11. AI — CẦN TRIỂN KHAI, PROPOSED

Source chưa có AI controller, DTO, provider client, parser hoặc lịch sử chat thật. Các handler trong Mockups là mô phỏng, không là endpoint HTTP. Nguồn yêu cầu: SPEC AI-CV-01…05, AI-JOB-01…03, ADM-09/Q-07; [ARCHITECTURE mục 9](./ARCHITECTURE.md), [DATABASE mục 5/6](./DATABASE.md).

### 11.1. Phân tích/lọc CV

| Schema | Field và validation đề xuất |
| --- | --- |
| Criteria | `{skills:string[],minExperienceYears:integer>=0,skillWeightPercent:integer 0..100,scoreThreshold:integer 0..100}`; giới hạn skill, trọng số kinh nghiệm phụ thuộc, range/step và trường thật chờ Q-07. Không tự đưa range demo vào backend hoặc cho gửi prompt tùy ý. |
| AnalysisInput | `{applicationId:newId,criteria:Criteria}`; EMP có quyền tin/đơn, CV READY, consent và quota hợp lệ. Model/provider/parser/prompt do backend chọn, không nhận URL/key/model tùy ý từ client. |
| AnalysisResult | `{schemaVersion:integer,skillsFound:string[],strengths:string[],gaps:string[],summary:string,missingFields:string[],injectionSuspected:boolean}`; ví dụ camelCase cho JSON persist/output, phải thống nhất mapper/schema trong triển khai. Tên snake_case trong DATABASE là mô tả khái niệm, chưa phải contract provider. |
| Analysis | `{id:newId,applicationId:newId,status:"QUEUED"|"PROCESSING"|"SUCCEEDED"|"FAILED"|"UNKNOWN",matchScore:integer 0..100|null,result:AnalysisResult|null,criteriaSnapshot:Criteria,jobSnapshot:{schemaVersion:integer,job:Job},provider:string,model:string,parserVersion:string,promptVersion:string,errorCode:string|null,createdAt:instant,startedAt:instant|null,completedAt:instant|null}`. Không trả lease token/raw prompt/CV/request provider. |
| ScreeningResult | `{applicationId:newId,analysis:Analysis}`; đọc kết quả trong phạm vi job, không biến result thành quyết định tuyển dụng. |

Miền điểm, trường bắt buộc, bằng chứng và chất lượng model là **NEEDS_VERIFICATION Q-07**. Kết quả thiếu dữ liệu phải nêu missingFields, không bịa kỹ năng/học vấn. Điểm/result chỉ công khai sau validate; lỗi provider không trả matchScore=0 giả. Không dùng prompt/CV để thực thi chỉ thị, truy vấn SQL hoặc mở thêm quyền công cụ.

| ID / SPEC | Method và endpoint | Input / quyền / pagination/filter/sort | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| AI-P01 / AI-CV-01/05 | `POST /api/ai/cv-analyses` | EMP; AnalysisInput + CSRF; Idempotency-Key bắt buộc | 202 Analysis QUEUED/PROCESSING + Location tới AI-P02; replay đang xử lý cùng ID 202, đã kết thúc 200. 404 đơn ngoài quyền,409 CV/consent/trùng key/state,429 quota,503 module/provider chưa sẵn sàng trước tiếp nhận. |
| AI-P02 / AI-CV-03/05 | `GET /api/ai/cv-analyses/{analysisId}` | EMP có quyền hồ sơ nguồn; — | 200 Analysis kể cả FAILED/UNKNOWN; 404 ngoài quyền/không có. Lỗi tác vụ không tự là HTTP 500 của request đọc thành công. |
| AI-P03 / AI-CV-03/05 | `GET /api/ai/cv-analyses` | EMP; applicationId bắt buộc; P; createdAt desc,id desc | 200 Page<Analysis>; 404 đơn ngoài quyền. Không ghi đè lịch sử chấm lại. |
| AI-P04 / AI-CV-02/03 | `GET /api/ai/jobs/{jobId}/screening-results` | EMP có quyền; P; minScore integer 0–100 tùy chọn; sort=score mặc định, hoặc newest | 200 Page<ScreeningResult>; 404. Score desc rồi analysis.createdAt desc,id desc; newest chỉ hai tiêu chí sau. |

**Phạm vi AI-P04 cần duyệt Q-07:** phương án chọn lần phân tích gần nhất theo createdAt/id cho mỗi đơn; không chọn điểm cao nhất để che thất bại. Có minScore thì chỉ SUCCEEDED có score hợp lệ≥ngưỡng; không có minScore trả cả trạng thái lần mới nhất, score NULL ở cuối khi sort=score. Tổng sau lọc. Các snapshot tiêu chí/model có thể khác nhau; không nghiệm thu bảng xếp hạng so sánh nhiều ứng viên trước khi chốt tính tương đương tiêu chí/model. Không triển khai trộn các lần chấm như cùng một bộ tiêu chí chỉ vì endpoint có sort.

Không tự cho NTD upload batch CV ngoài đơn hoặc candidate chạy cùng endpoint: DATABASE hiện đề xuất application_id NN. Muốn thêm batch/screening run cần thiết kế riêng được duyệt, không tạo API song song giả lập. Auto trigger khi nộp đơn/thủ công/chấm lại chỉ được chọn theo Q-07; không tự chạy tất cả. Không có API trả quyết định loại tự động.

Ví dụ AI-P01 header `Idempotency-Key: 8c0f20f8-a57e-4d8a-a1c5-9928cc15f2f7`, request:

```json
{"applicationId":"31","criteria":{"skills":["Java","Spring Boot"],"minExperienceYears":2,"skillWeightPercent":70,"scoreThreshold":60}}
```

Response 202 minh họa; provider/model là placeholder để tránh chọn nhà cung cấp:

```json
{"id":"91","applicationId":"31","status":"QUEUED","matchScore":null,"result":null,"criteriaSnapshot":{"skills":["Java","Spring Boot"],"minExperienceYears":2,"skillWeightPercent":70,"scoreThreshold":60},"jobSnapshot":{"schemaVersion":1,"job":{"id":12,"title":"Java Developer","company":{"id":3,"name":"Công ty Ví dụ","logoText":"CV"},"location":"Hà Nội","employmentType":"Toàn thời gian","salaryMin":20000000,"salaryMax":30000000,"experienceYears":2,"skills":["Java","Spring Boot"],"createdAt":"2026-12-03T02:00:00Z","expiresAt":"2027-01-03T02:00:00Z"}},"provider":"configured-provider","model":"configured-model","parserVersion":"example-v1","promptVersion":"example-v1","errorCode":null,"createdAt":"2026-12-03T04:30:00Z","startedAt":null,"completedAt":null}
```

AI-P02 trả cùng schema sau khi hoàn tất; result ví dụ hợp lệ về hình dạng, không phải bằng chứng chất lượng AI:

```json
{"schemaVersion":1,"skillsFound":["Java"],"strengths":["Có bằng chứng về Java trong hồ sơ."],"gaps":["Chưa có bằng chứng về Spring Boot."],"summary":"Cần xác minh thêm kinh nghiệm framework.","missingFields":["education"],"injectionSuspected":false}
```

Nếu không xác định kết quả sau timeout: Analysis.status=UNKNOWN, errorCode an toàn, result/score=null; API đọc vẫn 200. Không tự POST lại bằng key mới để né UNKNOWN/quota. Retry kỹ thuật hữu hạn ghi từng usage attempt, claim có lease và xử lý ngoài transaction dài; lease hết hạn không chứng minh provider chưa tính phí.

### 11.2. Gợi ý việc theo hồ sơ

`Recommendation={job:Job,matchScore:integer 0..100|null,matchedSkills:string[],reason:string|null,algorithmVersion:string}`. Thuật toán có thể tái dùng so khớp kỹ năng nếu được duyệt, không tự coi là LLM; không áp ngầm công thức demo hoặc tính điểm khi tin không có kỹ năng chưa có rule.

| ID / SPEC | Method và endpoint | Input / quyền / pagination | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| AI-P05 / AI-JOB-01 | `GET /api/ai/job-recommendations` | CAND; P, không nhận userId; rank matchScore desc,job.createdAt desc,job.id desc theo thuật toán được duyệt | 200 Page<Recommendation>; 409 PROFILE_INCOMPLETE nếu thiếu đầu vào cần thiết theo Q-07. Chỉ tin còn public. |

UI có thể gửi size=4 để giữ tối đa bốn card như demo. Ví dụ `GET /api/ai/job-recommendations?page=0&size=4` trả page items chứa Recommendation; khi không có tin phù hợp trả 200 items=[] cùng tổng đúng, không chèn J mẫu. Profile thiếu là trường hợp khác không có kết quả. Thực thi model có phí nếu được chọn cần thiết kế intent/cache/quota phù hợp trước code; endpoint GET không tự được phép gọi AI có phí không giới hạn mỗi reload.

### 11.3. Hội thoại tìm việc và trợ lý sàng lọc

Phương án lưu lịch sử yêu cầu đăng nhập, chờ Q-07 về quyền khách/consent/retention. JOB_SEARCH dùng CAND; CV_SCREENING_CHAT dùng EMP với job và hồ sơ được phép. Không cấp quyền guest bằng user giả hoặc mặc định cho admin đọc chat. Với screening, phải kiểm tra lại quyền job/hồ sơ mỗi lần đọc/gửi, không chỉ quyền owner hội thoại khi quan hệ công ty đã thay đổi.

| Schema | Field và kiểu đề xuất |
| --- | --- |
| ChatSessionInput | `{feature:"JOB_SEARCH"|"CV_SCREENING_CHAT",title:string|null,jobId:legacyId|null}`. title≤200; JOB_SEARCH không dùng job scope riêng; CV_SCREENING_CHAT cần job thuộc quyền. Không nhận ownerUserId/context raw của model. |
| ChatSession | ChatSessionInput cộng `{id:newId,createdAt:instant,updatedAt:instant,version:integer}`. Không trả system prompt. |
| ChatMessageInput | `{content:string}` không rỗng; length/context/token limit chờ Q-07/09; không nhận role=SYSTEM/ASSISTANT hoặc tool URL. |
| ChatMessage | `{id:newId,sessionId:newId,sequenceNo:integer>0,turnKey:UUID,role:"USER"|"ASSISTANT",content:string|null,status:"QUEUED"|"PROCESSING"|"COMPLETED"|"FAILED"|"UNKNOWN",jobReferences:{jobId:legacyId}[]|null,errorCode:string|null,createdAt:instant,updatedAt:instant,completedAt:instant|null}`. references chỉ ID đã truy ra nguồn; xem tin vẫn qua API public. |
| ChatTurn | `{userMessage:ChatMessage,assistantMessage:ChatMessage}`; mỗi key một USER và một ASSISTANT. Chunk streaming không tạo message riêng. |

| ID / SPEC | Method và endpoint | Input / quyền / pagination/filter/sort | Response; ngoài lỗi E |
| --- | --- | --- | --- |
| AI-P06 / AI-JOB-02/03, AI-CV-04 | `POST /api/ai/chat-sessions` | CAND/EMP theo feature; ChatSessionInput + CSRF | 201 ChatSession; 404 job ngoài quyền,409 tính năng chưa đủ điều kiện. Không gọi model chỉ vì tạo session. |
| AI-P07 / các ID trên | `GET /api/ai/chat-sessions` | Owner; P; feature tùy chọn theo quyền, updatedAt desc,id desc | 200 Page<ChatSession>; không trả session đã soft-delete. |
| AI-P08 / các ID trên | `GET /api/ai/chat-sessions/{sessionId}` | Owner và quyền feature/scope còn hợp lệ; — | 200 ChatSession; 404. |
| AI-P09 / các ID trên | `GET /api/ai/chat-sessions/{sessionId}/messages` | Owner + scope; P; sequenceNo asc cố định | 200 Page<ChatMessage>; 404. Lưu toàn bộ lịch sử không đồng nghĩa gửi hết đến provider. |
| AI-P10 / các ID trên | `POST /api/ai/chat-sessions/{sessionId}/messages` | Owner + scope; ChatMessageInput + CSRF; Idempotency-Key bắt buộc | 202 ChatTurn đang trả lời + Location tới AI-P11; replay còn xử lý 202, kết thúc 200. 404/409 key/state,429 quota,503 trước tiếp nhận. |
| AI-P11 / các ID trên | `GET /api/ai/chat-sessions/{sessionId}/messages/{messageId}` | Owner + scope; message phải thuộc session | 200 ChatMessage kể cả FAILED/UNKNOWN; 404. Poll đúng assistantMessage.id trả ở AI-P10. |
| AI-P12 / Q-07/09 | `DELETE /api/ai/chat-sessions/{sessionId}` | Owner + scope, query version bắt buộc; CSRF; chỉ sau duyệt lịch sử/xóa | 200 Message ẩn hội thoại; 404/409 version. Không cam kết đã purge messages/usage/backup. |

POST tạo session chưa có idempotency-key bền vững, không tự retry khi mất response. POST message dùng key làm turnKey, cấp sequence dưới khóa session, lưu USER + ASSISTANT intent trước provider. Cùng key khác content trả 409; không hash lại request theo lịch sử đã thay đổi rồi coi retry cũ thành ý định mới. Tác động soft-delete khi assistant đang chạy cần chốt Q-07/09 trước API xóa.

Ví dụ AI-P06 request → 201:

```json
{"feature":"JOB_SEARCH","title":"Tìm việc Java ở Hà Nội","jobId":null}
```

```json
{"id":"101","feature":"JOB_SEARCH","title":"Tìm việc Java ở Hà Nội","jobId":null,"createdAt":"2026-12-03T05:00:00Z","updatedAt":"2026-12-03T05:00:00Z","version":0}
```

Ví dụ AI-P10 header `Idempotency-Key: a3798c07-bab3-4ab2-947d-001e67189d55`, request → 202:

```json
{"content":"Tìm việc Java ở Hà Nội yêu cầu 2 năm kinh nghiệm."}
```

```json
{"userMessage":{"id":"111","sessionId":"101","sequenceNo":1,"turnKey":"a3798c07-bab3-4ab2-947d-001e67189d55","role":"USER","content":"Tìm việc Java ở Hà Nội yêu cầu 2 năm kinh nghiệm.","status":"COMPLETED","jobReferences":null,"errorCode":null,"createdAt":"2026-12-03T05:01:00Z","updatedAt":"2026-12-03T05:01:00Z","completedAt":"2026-12-03T05:01:00Z"},"assistantMessage":{"id":"112","sessionId":"101","sequenceNo":2,"turnKey":"a3798c07-bab3-4ab2-947d-001e67189d55","role":"ASSISTANT","content":null,"status":"QUEUED","jobReferences":null,"errorCode":null,"createdAt":"2026-12-03T05:01:00Z","updatedAt":"2026-12-03T05:01:00Z","completedAt":null}}
```

AI-P11 `GET /api/ai/chat-sessions/101/messages/112` sau hoàn tất → 200:

```json
{"id":"112","sessionId":"101","sequenceNo":2,"turnKey":"a3798c07-bab3-4ab2-947d-001e67189d55","role":"ASSISTANT","content":"Có tin Java Developer tại Hà Nội yêu cầu 2 năm kinh nghiệm. Bạn có thể mở tin để xem chi tiết.","status":"COMPLETED","jobReferences":[{"jobId":12}],"errorCode":null,"createdAt":"2026-12-03T05:01:00Z","updatedAt":"2026-12-03T05:01:05Z","completedAt":"2026-12-03T05:01:05Z"}
```

Đây chỉ minh họa response khi có nguồn thật tương ứng. Không có tin thì nói không tìm thấy, references=[]; không dùng mẫu để thay nguồn. Tin phải còn public lúc truy vấn; khi click có thể 404 do hết hạn. Ngữ nghĩa kinh nghiệm `mid` catalog là khoảng 2–3, không đúng mọi câu hỏi “tối thiểu 2”; catalog chưa lọc mức lương tối thiểu/loại hình/ngành nghề. Trợ lý phải nêu giới hạn/tiêu chí đã áp dụng, không khẳng định lọc chính xác điều API hiện tại chưa hỗ trợ hoặc tự đổi sort salary.

Chat NTD “Top 3/ai thiếu kỹ năng/tóm tắt” chỉ đọc kết quả và CV được phép, phạm vi trước/sau lọc phải chốt Q-07. Không lấy phạm vi toàn C trong demo làm quyền đọc mọi hồ sơ. AI/công cụ không sửa tin, đơn, role hay tự gửi lời mời.

## 12. Tương thích, các khoảng trống và ảnh hưởng frontend

Tài liệu này **không thay đổi API hiện có**. Các nhu cầu dưới đây là đề xuất bổ sung hoặc vấn đề cần quyết định, chưa thực hiện.

| Nội dung cần xử lý | Lý do và phương án | Ảnh hưởng frontend khi triển khai |
| --- | --- | --- |
| Trang việc đã lưu cần card | Giữ GET /api/jobs/saved trả ID; thêm CAND-P04 sau Q-03 thay vì đổi mảng thành object. Không N+1 lấy detail cho tin không còn public rồi làm mất bookmark. | Thêm schema/query trang tập trung; hook card cũ dùng API ID tiếp tục hoạt động. |
| ADMIN | LoginRequest nhận admin nhưng entity/CHECK và Zod không hỗ trợ; đồng bộ có kiểm soát, không tạo auth thứ hai hoặc public register admin. | Sửa loginAccountTypeSchema, authenticatedUserSchema, entry point và cache theo quyền khi được duyệt; role mới trước Zod sẽ gây INVALID_RESPONSE. |
| ID BIGINT | API cũ dùng number, frontend kiểm tra positive safe integer cho job/company IDs; full BIGINT có thể vượt Number.MAX_SAFE_INTEGER. Giữ hiện trạng, đánh giá riêng nếu dữ liệu tiến tới miền đó. ID bảng mới đề xuất string. | Chỉ schema/route của resource mới dùng newId string; không tự đổi getJob/setJobSaved hoặc Job.company.id sang string. Chuyển ID cũ là breaking change cần duyệt/migration consumer riêng. |
| Phân trang | Giữ zero-based và Page hiện có, không đổi sang page=1/data.pagination. GET saved/home/filters không tự thêm pagination. | Tái dùng quy ước hiện tại cho page mới; messages sort tăng theo sequence, không giả thứ tự mới nhất. |
| JSON/file/202 | Helper chỉ JSON; request() đọc JSON và không phân biệt DTO riêng cho 202, schema mới phải hiểu pending. | FormData + CSRF cho upload, Blob cho download/export; poll status AI bằng query, dừng khi terminal/không còn quyền; không parse byte stream như JSON. |
| Namespace mới | Next chưa proxy candidate/recruiter/companies/cvs/applications/interviews/admin/ai. | Bổ sung rewrites lúc triển khai và kiểm thử cookie/CSRF xuyên proxy; không gọi trực tiếp địa chỉ backend từ browser. |
| Tin nháp/duyệt/đóng | published/hạn tuyển là rule public hiện có; private management API riêng, workflow mới cần nhất quán. | Không dùng getJob public để chỉnh sửa tin nháp; invalidation catalog/detail khi được duyệt/xuất bản/đóng theo quyền. |
| Lỗi endpoint cũ | Không ép 405 cho GET logout hoặc 400 cho ID âm detail/save khác source; một số lỗi proxy/hạ tầng chưa theo ApiError. | Giữ errorSchema/fallback SERVER_ERROR, getCurrentAccount chỉ null khi AUTHENTICATION_REQUIRED; kiểm thử nhánh HTTP/schema sai. |
| Retry/mất response | POST auth/upload/create company/job/interview chưa có intent storage; AI/app/chat mới cần key bền vững. | Không tự retry thao tác ghi nhạy cảm. Key tạo theo ý định, không tạo lại mỗi click retry hoặc reuse giữa hai ý định hợp lệ. |
| CV quyền riêng tư | Bucket private, ownership qua service; việc admin xem usage không cho đọc CV/chat. | Không cache file/thông tin người trước sau đổi tài khoản; không hiển thị object key/presigned URL như quyền lâu dài. |
| Chỉ số/chất lượng AI | Formulas, file export và contract model chưa duyệt, demo không đủ bằng chứng. | Không hiện thành công/điểm/metrics cố định khi pending, lỗi hoặc chưa đo; render output như dữ liệu không tin cậy. |

Nguồn consumer: [auth-api.js](../Frontend/src/auth-api.js), [jobs-api.js](../Frontend/src/jobs-api.js), [login.js](../Frontend/src/login.js), [use-job-bookmarks.js](../Frontend/src/use-job-bookmarks.js), [JobDetailDialog](../Frontend/src/components/JobDetailDialog.jsx), [Next config](../Frontend/next.config.mjs).

### 12.1. Những quyết định chặn contract production

| SPEC | Cần chốt trước code/nghiệm thu |
| --- | --- |
| Q-01 | OAuth/callback/account linking; reset token format/TTL, resend/rate limit và hiệu lực phiên sau đổi/khôi phục mật khẩu. Không mặc định dùng token verify làm reset. |
| Q-02 | Cấp admin/role lock/phiên, admin cuối cùng, cardinality công ty, quyền quản lý và điều kiện công ty được duyệt. |
| Q-03 | Bắt buộc/độ dài hồ sơ và TEXT, completeness; title150 demo/200 SQL, salary bắt buộc demo/nullable SQL; publication transitions/phiên bản tin, danh mục và tin lưu unavailable. |
| Q-04/05 | File formats/size/count/parser/OCR, immutable/delete/retention; quyền nộp/chọn CV/nộp lại/rút, trạng thái đơn và quyền xem sau đóng tin. |
| Q-06 | Liên kết lịch, timezone/thời lượng, xung đột/quá khứ, hủy/phản hồi và thông báo; không tự tích hợp Meet. |
| Q-07 | Provider/model/output/score/criteria/evidence và chất lượng; consent/policy UI, trigger/chấm lại/quota/UNKNOWN, định nghĩa bảng xếp hạng; khách/chat/history/context/giới hạn và config precedence. |
| Q-08/09/10 | Metrics/công thức/thời gian/kỳ, nguồn report/action audit/export; retention/purge/backup/security/rate limit và phạm vi MVP. |

Các mục NEEDS_VERIFICATION không ngăn hoàn tất bản contract để review, nhưng chưa đủ làm cam kết endpoint production. Không điền số dung lượng/rate limit, loại export hoặc nhà cung cấp AI chưa được xác nhận.

### 12.2. Truy vết phạm vi SPEC

| Chức năng SPEC | Nhóm contract |
| --- | --- |
| AUTH-01…05 | AUTH-E01…06; giữ source. |
| AUTH-06/08/09, AUTH-07 | AUTH-P01…04; OAuth ở 3.2 còn cần xác minh. |
| PUB-01, CAND-01/02/03 | JOB-E01…04, CAND-E01…03; không xây lại. |
| CAND-04/05/06 | CAND-P01…04, CV-P01…06. |
| CAND-07/08, EMP-04 | APP-P01…06, REC-P03 và API đọc phân tích. |
| CAND-09, EMP-05 | INT-P01…04 dùng chung dữ liệu. |
| EMP-01/02/03/06 | COM-P01…03, JOB-P01…05, REC-P01/02/04. |
| ADM-01…05 | ADM-P01…14; chưa thêm API gửi báo cáo vi phạm từ người dùng vì nguồn chưa chốt. |
| ADM-06/07/09/10 | ADM-P15…21 và DashboardReport. |
| ADM-08 | Quy trình cấp admin có kiểm soát Q-02; không endpoint đăng ký/cấp admin công khai. |
| AI-CV-01…05 | AI-P01…04 và feature CV_SCREENING_CHAT. |
| AI-JOB-01…03 | AI-P05…12 và feature JOB_SEARCH. |

## 13. Kiểm chứng và giới hạn

Đã đối chiếu ba controller, toàn bộ DTO auth/jobs, security logout, service validation/errors và hai API service frontend; rà lời gọi HTTP để không bỏ endpoint đang dùng. Tham chiếu thêm [RegistrationApiTest](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java), [frontend API tests](../Frontend/tests) là bằng chứng test trong source, không phải kết quả chạy mới.

Khi triển khai cần contract test giữ 13 method/path, JSON/nullability/status hiện hành; test 401/403/CSRF trước authorization, safe integer, page/filter/sort và tin hết hạn. Với API mới cần test owner/role/version, retry/key/payload khác, file MIME/size/storage lỗi, snapshot/consent, provider timeout/UNKNOWN, chat scope và AI không tự quyết định đơn. Kiểm tra proxy/browser cần chạy với backend thật trong môi trường riêng, không coi fetch mock là bằng chứng E2E.

Tác vụ chỉ tạo `docs/API_CONTRACT.md`; không sửa source, SPEC/ARCHITECTURE/DATABASE, dependency, migration hoặc database; không khởi động ứng dụng/chạy SQL/gửi email/gọi provider. Chưa chạy test ứng dụng hoặc request runtime. Mọi schema/API PROPOSED vẫn cần duyệt trước triển khai.

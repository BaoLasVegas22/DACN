# JobConnect — Lộ trình hoàn thiện dự án

Phiên bản 1.0 — 04/12/2026.

Đã đối chiếu toàn bộ tài liệu hiện có trong `docs`: [AGENTS](./AGENTS.md), [README](./README.md), [SPEC](./SPEC.md), [ARCHITECTURE](./ARCHITECTURE.md), [DATABASE](./DATABASE.md), [API_CONTRACT](./API_CONTRACT.md), [AI_DESIGN](./AI_DESIGN.md), cùng controller, service, entity/migration, HTTP client, route và cấu hình hiện tại.

## 1. Cơ sở và nguyên tắc thực hiện

Lộ trình ưu tiên **tuyển dụng thủ công hoàn chỉnh → AI hỗ trợ → tính năng nâng cao**. Mỗi phase tạo một phần có thể nghiệm thu trên hệ thống đã đạt các dependency, không phải xây toàn bộ database rồi mới API/frontend. Roadmap là đề xuất thứ tự công việc; không tự phê duyệt các chính sách còn mở hoặc cho phép triển khai ngay.

- **IMPLEMENTED / SOURCE:** đã có trong source, chỉ bảo toàn và kiểm thử hồi quy; không đưa lại vào backlog xây mới.
- **PARTIAL / DEMO:** có nền entity/API hoặc Mockups, nhưng phần được chỉ rõ còn thiếu phải tích hợp thật.
- **PLANNED — PROPOSED:** trạng thái của mọi phase mới dưới đây. Không đồng nghĩa chức năng đã làm, nghiệp vụ đã chốt hoặc test đã đạt.
- **NEEDS_VERIFICATION:** cần kiểm chứng runtime hoặc quyết định tại Q-01…Q-10 của SPEC. Chỉ chặn phần phụ thuộc quyết định đó, không chặn toàn dự án vì provider AI chưa chọn.

Giữ Java 21/Spring Boot monolith, MySQL/Flyway, Redis Session/cookie/CSRF, Next.js/React/JavaScript, TanStack Query/Zod/CSS hiện có. Không đổi JWT, stack, package manager hoặc thiết kế tổng thể UI. Tái sử dụng entity/services/components trước khi tạo mới.

Không đặt deadline/số tuần khi chưa có nhân lực, phạm vi Q-10 và ngưỡng nghiệm thu. Số thứ tự thể hiện ưu tiên; dependency bắt buộc nằm ở mục 3. Việc cùng có thể bắt đầu không phải chỉ thị chia agent hoặc tự thực hiện nhiều nhánh Git.

### 1.1. Baseline không xây lại

| Phần đã có | Bằng chứng source | Việc còn lại trong roadmap |
| --- | --- | --- |
| AUTH-01…05: đăng ký, xác thực email, login, đọc phiên, logout | [controller auth](../Backend/src/main/java/com/jobconnect/auth/controller), [RegistrationService](../Backend/src/main/java/com/jobconnect/auth/service/RegistrationService.java), [LoginService](../Backend/src/main/java/com/jobconnect/auth/service/LoginService.java), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [auth-api.js](../Frontend/src/auth-api.js) | Hồi quy; chỉ thêm đổi/khôi phục mật khẩu, resend và admin khi đến phase tương ứng. |
| PUB-01, CAND-01/02: home, tìm/lọc/sort/page, chi tiết dialog | [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [Home](../Frontend/src/components/Home.jsx), [JobSearch](../Frontend/src/components/JobSearch.jsx), [JobDetailDialog](../Frontend/src/components/JobDetailDialog.jsx) | Giữ điều kiện published/hạn tuyển, Page zero-based và response; không dựng search engine hoặc trang chi tiết khác để phục vụ AI. |
| CAND-03: lưu/bỏ lưu theo ứng viên | [JobCatalogController](../Backend/src/main/java/com/jobconnect/jobs/controller/JobCatalogController.java), [SavedJobRepository](../Backend/src/main/java/com/jobconnect/jobs/repository/SavedJobRepository.java), [bookmark hook](../Frontend/src/use-job-bookmarks.js) | Giữ API mảng ID, unique user/job và CSRF. CAND-04 chỉ bổ sung danh sách card tập trung, không xây lại bookmark. |
| Nền dữ liệu và lỗi | [V1](../Backend/src/main/resources/db/migration/V1__create_registration_tables.sql), [V2](../Backend/src/main/resources/db/migration/V2__create_job_catalog.sql), [ApiError](../Backend/src/main/java/com/jobconnect/common/ApiError.java), [ApiExceptionHandler](../Backend/src/main/java/com/jobconnect/common/ApiExceptionHandler.java) | Mở rộng bằng migration mới; không đổi PK/ID hoặc thêm response wrapper làm hỏng consumer cũ. |
| Hạ tầng local và HTTP client | [compose.yml](../Backend/compose.yml), [Next rewrites](../Frontend/next.config.mjs), [jobs-api.js](../Frontend/src/jobs-api.js), [Providers](../Frontend/src/app/providers.jsx) | Bổ sung đúng namespace/protocol của tính năng mới; RustFS mới là tùy chọn, chưa là CV hoạt động. |

Baseline hiện có **13 tổ hợp method/path**, ba controller và logout do Spring Security xử lý; sáu bảng nghiệp vụ, hai migration V1/V2. Chưa có ADMIN trong AccountType/CHECK, quan hệ owner công ty, CV/đơn/lịch/AI backend. Login DTO có nhận chuỗi admin nhưng frontend Zod và schema chưa hỗ trợ role thật. Mockups có 19 màn hình độc lập, không chứng minh chức năng backend đã hoàn tất.

Nguồn: [AccountType](../Backend/src/main/java/com/jobconnect/auth/entity/AccountType.java), [login.js](../Frontend/src/login.js), [API_CONTRACT mục 3/4/7](./API_CONTRACT.md), [Mockups](../Mockups/index.html). Runtime, dữ liệu database thật và kết quả test chưa được kiểm chứng trong tác vụ lập roadmap.

## 2. Phạm vi MVP và mốc bàn giao

Phân kỳ dưới đây là **PROPOSED, cần Q-10**; bám SPEC mục 12 và yêu cầu ưu tiên tuyển dụng cơ bản. Không hủy chức năng trong Mockups vì được để sang nâng cao.

| Mốc | Phase cần đạt | Kết quả bàn giao |
| --- | --- | --- |
| M-BASE | P00 | Baseline được kiểm chứng trong môi trường thử riêng và các quyết định trước phase đầu được chốt; không xây lại auth/catalog/bookmark. |
| M-BASIC — MVP tuyển dụng cơ bản | P01…P06 và M-BASE | NTD có công ty/tin đúng quyền, admin duyệt, ứng viên quản lý CV/nộp đơn/theo dõi; NTD xem CV và quyết định thủ công. Không cần provider AI để hoàn thành. |
| M-AI — MVP đồ án tích hợp AI | P07…P10 và M-BASIC | AI-CV có bằng chứng và NTD kiểm duyệt; gợi ý kỹ năng và chatbot tìm việc có nguồn/lịch sử. Tắt AI không phá tuyển dụng thủ công. |
| M-RELEASE | P11 và M-AI | Kiểm thử tích hợp, môi trường bàn giao, backup/restore và giới hạn vận hành được kiểm chứng theo phạm vi đã duyệt. Nếu công khai Internet, phải đạt các yêu cầu production tương ứng trước mở truy cập. |
| Nâng cao | A01…A05 chọn theo Q-10 | Lịch phỏng vấn, danh mục/báo cáo vi phạm, dashboard/export, OAuth, chat sàng lọc và cấu hình/giám sát AI đầy đủ. |

Không gọi M-BASIC là “đã có AI” hoặc coi M-AI đạt chỉ vì provider giả lập trả JSON. M-BASIC là mốc nghiệm thu tuyển dụng độc lập trong môi trường được phép, không tự khẳng định đã đủ điều kiện production. Bảo mật/quyền/CV private phải có ngay trong từng phase, không đợi P11.

## 3. Dependency giữa các phase

| Phase | Dependency bắt buộc | Quyết định trước công việc liên quan |
| --- | --- | --- |
| P00 — Kiểm chứng baseline và chốt phạm vi | Không | Q-10, phương pháp test và danh sách Q cần chốt theo phase. |
| P01 — Phục hồi và bảo vệ tài khoản | P00 | Q-01; ngưỡng/chính sách auth ở Q-09. |
| P02 — Admin, quyền và audit tối thiểu | P00 | Q-01/02 về hiệu lực phiên/role, Q-08 phần audit bắt buộc. |
| P03 — Công ty và kiểm duyệt | P02 | Q-02/03: cardinality, owner, hồ sơ, điều kiện duyệt. |
| P04 — Vòng đời tin tuyển dụng | P03 | Q-03 và tác động duyệt công ty Q-02. |
| P05 — Hồ sơ, CV và danh sách đã lưu | P00 | Q-03/04, retention/file privacy ở Q-09. |
| P06 — Ứng tuyển và xử lý thủ công | P01, P04, P05 | Q-04/05; snapshot JD và chính sách consent khi chưa bật AI. |
| P07 — Tác vụ/contract/kiểm soát AI | M-BASIC, tức P06 với toàn bộ dependency | Q-07/09, các khoảng trống AI_DESIGN mục 12. |
| P08 — Phân tích CV thật và nhiều CV | P07 | Parser/model/dữ liệu/bộ mẫu/rubric Q-04/07/09. |
| P09 — Gợi ý việc theo kỹ năng | M-BASIC | Q-07 về chuẩn hóa, thuật toán, dữ liệu thiếu. Không cần P08. |
| P10 — Chatbot tìm việc và lịch sử | P07, P09 | Q-07/09 về intent/history/consent/giới hạn. Không cần kết quả CV ở P08. |
| P11 — Bàn giao MVP tích hợp | P08, P10 | Môi trường, tải, backup, release Q-09 và phạm vi Q-10. |
| A01 — Lịch phỏng vấn | M-BASIC | Q-05/06; không phụ thuộc AI. |
| A02 — Danh mục và báo cáo vi phạm | P02 | Q-03/08; phối hợp writer tin nếu liên kết danh mục. |
| A03 — Dashboard, thống kê, xuất báo cáo | M-BASIC; thêm P07/P08 cho chỉ số AI được chọn | Q-08/09: kỳ, công thức, nguồn và format. |
| A04 — Google OAuth | P01 | Q-01 về linking/role/callback/phiên. |
| A05 — Chat sàng lọc và AI nâng cao | P08, P10 | Q-07/09 về phạm vi hồ sơ, cấu hình, chất lượng/chi phí. |

```mermaid
flowchart TD
    P00["P00: Baseline / quyết định"] --> P01["P01: Tài khoản"]
    P00 --> P02["P02: Admin / audit"]
    P00 --> P05["P05: Hồ sơ / CV / đã lưu"]
    P02 --> P03["P03: Công ty"]
    P03 --> P04["P04: Tin / kiểm duyệt"]
    P01 --> P06["P06: Ứng tuyển thủ công — M-BASIC"]
    P04 --> P06
    P05 --> P06
    P06 --> P07["P07: Tác vụ AI / contract / provider giả lập"]
    P06 --> P09["P09: Gợi ý kỹ năng"]
    P07 --> P08["P08: AI-CV thật"]
    P07 --> P10["P10: Chatbot / history"]
    P09 --> P10
    P08 --> P11["P11: Nghiệm thu / bàn giao"]
    P10 --> P11
    P06 --> A01["A01: Lịch phỏng vấn"]
    P02 --> A02["A02: Danh mục / vi phạm"]
    P06 --> A03["A03: Dashboard / export"]
    P01 --> A04["A04: OAuth"]
    P08 --> A05["A05: Chat sàng lọc / AI nâng cao"]
    P10 --> A05
```

Sơ đồ lược bỏ điều kiện Q và dependency có điều kiện của A03; bảng phía trên là căn cứ đầy đủ. P01/P02/P05 có thể chuẩn bị độc lập khi điều kiện riêng đủ. A01 có thể ưu tiên ngay sau M-BASIC nếu Q-10 đưa lịch vào MVP; A02 phần danh mục phải chuyển lên trước writer tin nếu Q-03 xác nhận category/skill catalog là bắt buộc. Không coi phase nâng cao là dependency ẩn chặn toàn MVP.

## 4. Quy ước nghiệm thu độc lập

Mỗi phase sử dụng snapshot phiên bản đã đạt dependency và fixture riêng trong môi trường thử nghiệm: tài khoản theo role, công ty/tin, file CV tổng hợp được phép. Fixture không được chèn thành dữ liệu sản phẩm hoặc thay response rỗng/lỗi. Không cần chờ phase sau cung cấp dữ liệu để test phase hiện tại.

Mỗi tiểu việc là một luồng kiểm chứng được từ API tới UI; trước code xác định file/caller/schema/test thực sự ảnh hưởng, chia nhỏ tiếp nếu quá lớn. Schema → DTO/API → client Zod/proxy → UI → test là thứ tự trong tiểu việc, không phải tách toàn dự án thành các tầng làm một lần.

**Điều kiện hoàn thành chung G0 cho mọi phase triển khai:**

1. AC của phase và AC tương ứng trong SPEC có kết quả quan sát được; chức năng có tải/rỗng/lỗi/không đủ quyền, không chỉ happy path.
2. Test liên quan và build phù hợp được chạy/ghi nhận trong môi trường riêng; kiểm tra browser cho UI, không coi fetch mock là E2E. Chưa chạy được thì ghi thiếu bằng chứng, không đánh dấu hoàn tất.
3. 13 API baseline còn tương thích; bảo toàn session/CSRF, ownership, response/error, page/sort và dữ liệu cũ. Cache/query tách theo user, không lộ dữ liệu khi đổi tài khoản.
4. Migration mới có test DB mới và đường nâng cấp giữ ID/FK/bản ghi; không sửa V1/V2, không clean/drop/seed demo. Không chọn toàn bộ 16 bảng đề xuất để tạo một lượt.
5. Kết quả review ghi rõ phạm vi đã làm/chưa làm, rủi ro và cách thử lại. Git/PR theo README trên nhánh cá nhân, người khác review/merge khi được yêu cầu; không tự commit/push/merge từ roadmap.

“Kiểm thử độc lập” nghĩa là phase hiện tại có thể chạy với dependency đã cố định và dữ liệu thử riêng, **không** nghĩa là bỏ qua auth/database hoặc chứng minh E2E bằng mock toàn bộ hệ thống.

## 5. Các phase hoàn thiện MVP

### P00 — Kiểm chứng baseline và chốt phạm vi

**Mục tiêu/phạm vi:** có mốc đối chiếu đáng tin trước thay đổi; phân biệt hoàn thành trong source với test runtime chưa chạy. Đây là kiểm chứng/chốt quyết định, không viết lại tính năng hiện có. **Dependency:** không.

**Frontend:** kiểm tra năm route thật, auth/session/header, search/dialog/bookmark và thông báo Google chưa hỗ trợ; xác nhận API schemas/proxy đang dùng. Không đổi layout để giống Mockups từng pixel.

**Backend:** kiểm chứng baseline auth/catalog trong môi trường riêng, xác định migration history/backup được phép và các khoảng trống owner/admin/CV/đơn. Không dùng database thật làm fixture hoặc khởi động ứng dụng với giả định Flyway là chỉ đọc.

**Tiểu việc:** P00.1 lập ma trận 13 API/source/tests; P00.2 chốt M-BASIC/M-AI và Q cần cho phase tiếp theo; P00.3 xác định bộ dữ liệu thử, browser/môi trường và cách lưu bằng chứng. Không yêu cầu giải quyết mọi chi tiết provider trước P01…P06.

**Kiểm thử độc lập:** test hiện có + smoke browser trong môi trường được phép; catalog có thể dùng fixture ở test cho trường hợp có dữ liệu, đồng thời kiểm tra database rỗng trả 0/[] thật.

**Tiêu chí nghiệm thu:** P00.AC1 có baseline/API/test và kết quả thực tế hoặc điểm chưa chạy rõ ràng; AC2 không nhầm UI/demo thành backend; AC3 các quyết định chưa chốt có phase bị chặn cụ thể, chỉ bắt đầu triển khai phase khi điều kiện của nó đủ.

**Căn cứ:** [SPEC mục 1/2/11](./SPEC.md), [README](./README.md), [Frontend tests](../Frontend/tests), [Backend tests](../Backend/tests/java).

### P01 — Phục hồi và bảo vệ tài khoản

**Mục tiêu/phạm vi:** AUTH-06/08/09 và phần auth NFR-05/06/10; bổ sung đổi mật khẩu, resend, quên/reset mật khẩu. Giữ AUTH-01…05. **Dependency:** P00; Q-01 và ngưỡng/chính sách Q-09 được duyệt.

**Frontend:** P01.1 form đổi mật khẩu cho người đã đăng nhập, có đường truy cập độc lập khi trang hồ sơ P05 chưa có; P01.2 resend ở ngữ cảnh link hết hạn; P01.3 yêu cầu quên/reset mật khẩu. Dùng lại form/helper/mutation cleanup, không tự retry credentials và không chờ OAuth.

**Backend:** xác minh mật khẩu cũ; token reset riêng có hash/hạn/dùng một lần; resend không tạo tài khoản trùng; rate limit/response chống dò theo chính sách. Chốt hiệu lực phiên sau thay mật khẩu; xử lý/kiểm chứng rủi ro SMTP đã gửi nhưng commit DB lỗi, không giả định rollback DB thu hồi được email.

**Dữ liệu/API:** password_reset_tokens và API AUTH-P01…04 đã đề xuất; giữ token verify riêng. Migration/cấu hình chỉ phần đã duyệt, không tự tạo admin hoặc đổi PBKDF2.

**Kiểm thử độc lập:** tài khoản ACTIVE/PENDING, Mailpit và token thử có kiểm soát; test link sai/hết hạn/dùng đồng thời, SMTP lỗi, mật khẩu cũ sai, CSRF, quota và phiên cũ theo policy. Không cần công ty/CV/AI.

**Tiêu chí nghiệm thu:** P01.AC1 đổi/reset đúng mới cập nhật hash, không lộ password/token; AC2 resend/reset không tạo tài khoản hoặc dùng chéo token, giao diện không báo gửi/lưu thành công giả; AC3 phiên/rate limit và lỗi SMTP-commit có hành vi được duyệt, auth baseline hồi quy đạt G0.

**Căn cứ:** [SPEC AUTH-06/08/09](./SPEC.md), [API_CONTRACT mục 3.2](./API_CONTRACT.md), [auth service](../Backend/src/main/java/com/jobconnect/auth/service).

### P02 — Admin thật, kiểm soát quyền và audit tối thiểu

**Mục tiêu/phạm vi:** ADM-08, phần tối thiểu ADM-01/07 để bảo vệ và truy vết quản trị. **Dependency:** P00; Q-02, policy phiên Q-01/02 và audit Q-08. Ưu tiên sau P01 nhưng không cần code phục hồi mật khẩu để test role admin.

**Frontend:** P02.1 bổ sung admin vào login/response Zod và route/menu quản trị theo quyền; P02.2 danh sách user với khóa/mở khóa/đổi role trong policy đã duyệt; P02.3 đọc nhật ký tối thiểu có phân trang. Không cấp quyền từ role do UI tự chọn.

**Backend:** mở rộng enum/CHECK theo migration mới; quy trình cấp admin đầu tiên có kiểm soát, không public register admin/hardcode demo; bảo vệ API admin và kiểm tra phiên khi khóa/đổi role. Audit actor/action/target cho thao tác nhạy cảm; bảo vệ admin cuối/tự hạ quyền theo quyết định Q-02.

**Dữ liệu/API:** app_users bổ sung đã duyệt, audit_logs; ADM-P01/02/15. Theo API đề xuất user chưa có row_version: cần precondition/khóa phù hợp, không trả version giả hoặc lấy ACTIVE/pending làm trạng thái khóa.

**Kiểm thử độc lập:** fixture hai admin, candidate/employer, user pending; endpoint admin chưa có nghiệp vụ công ty vẫn có thể test user/audit. Test gọi trực tiếp bằng role sai, khóa/đổi role với phiên đang hoạt động, race và actor/log không chứa secrets.

**Tiêu chí nghiệm thu:** P02.AC1 admin dùng cùng auth/session và user thường không tạo/gọi được quyền quản trị; AC2 thay đổi role/lock có tác dụng phiên đúng policy và ghi audit thật; AC3 frontend đọc được admin mà không phá candidate/employer, đạt G0. Danh mục/báo cáo nâng cao chưa là điều kiện phase này.

**Căn cứ:** [AccountType](../Backend/src/main/java/com/jobconnect/auth/entity/AccountType.java), [SecurityConfiguration](../Backend/src/main/java/com/jobconnect/auth/config/SecurityConfiguration.java), [API_CONTRACT mục 10.1/10.3](./API_CONTRACT.md).

### P03 — Hồ sơ, sở hữu và kiểm duyệt công ty

**Mục tiêu/phạm vi:** EMP-01, ADM-02 và quan hệ user–company; NTD quản lý doanh nghiệp thật. **Dependency:** P02; Q-02/03 chốt một/nhiều công ty, thành viên/owner và workflow duyệt.

**Frontend:** P03.1 NTD tạo/chọn/đọc/sửa công ty có quyền; P03.2 admin xem hồ sơ chờ và duyệt/từ chối có phản hồi thật. Form theo Mockups nhưng không giả định một tài khoản luôn chỉ có một công ty.

**Backend:** mở rộng Company hiện có, liên kết quyền đã duyệt, validate/update có precondition/version; trạng thái duyệt và decision/audit cùng transaction. Không cho nhận công ty có sẵn bằng cách nhập đúng tên; không tự gán owner/ngày tạo hoặc approve dữ liệu legacy.

**Dữ liệu/API:** companies, quan hệ owner/membership theo phương án được duyệt, moderation_decisions; COM-P01…03, REC-P01, ADM-P03/04. Không xây mô hình company thứ hai hoặc public company page chưa có yêu cầu.

**Kiểm thử độc lập:** hai NTD với công ty khác nhau, admin, record legacy chưa rõ owner; test đọc/sửa/duyệt trái quyền, quyết định cạnh tranh và dữ liệu trùng tên. Không cần đăng tin hoặc đơn để nghiệm thu.

**Tiêu chí nghiệm thu:** P03.AC1 lưu/đọc lại đủ field và đúng phạm vi quyền; AC2 duyệt/từ chối đúng phiên bản, không mặc định legacy là đã duyệt; AC3 điều kiện công ty đối với đăng tin được chốt và kiểm thử, không tự suy ra luật mới; đạt G0.

**Căn cứ:** [Company](../Backend/src/main/java/com/jobconnect/jobs/entity/Company.java), [DATABASE mục 3/7](./DATABASE.md), [SPEC EMP-01/ADM-02](./SPEC.md).

### P04 — Đăng, duyệt, sửa và đóng tin tuyển dụng

**Mục tiêu/phạm vi:** EMP-02/03, ADM-03; dữ liệu thật đi từ NTD qua kiểm duyệt tới catalog đã có. **Dependency:** P03; Q-03 về fields/workflow/sửa sau duyệt và điều kiện công ty Q-02.

**Frontend:** P04.1 form tin đủ trường bắt buộc hiện có và gửi duyệt; P04.2 danh sách/quản lý/sửa/đóng tin của mình; P04.3 admin xem tin chờ/duyệt/từ chối. Card/search/detail hiện có đọc kết quả sau xuất bản, không dựng lại.

**Backend:** tái sử dụng JobPosting, kiểm tra quyền company/job; thêm vòng đời tin/version, giữ published/hạn tuyển đồng bộ trong transaction. Tạo/sửa đủ title/location/employmentType/description/requirements/benefits/skills/lương/kinh nghiệm; không tự ép lương nullable thành bắt buộc hoặc title 200 thành 150 chỉ vì demo.

**Dữ liệu/API:** mở rộng job_postings theo DATABASE, decision/audit; JOB-P01…05, REC-P02, ADM-P05/06. Nếu category bắt buộc thì hoàn thành tiểu luồng danh mục A02 trước writer này; nếu chưa duyệt thì giữ chuỗi kỹ năng có thứ tự, không tự chuẩn hóa schema.

**Kiểm thử độc lập:** công ty đã có quyền/duyệt theo policy, admin và bộ tin draft/pending/public/expired; tạo → gửi duyệt → public → sửa/đóng với phiên bản đúng/sai. Fixture không cần ứng viên đã nộp đơn.

**Tiêu chí nghiệm thu:** P04.AC1 không mất lương/kỹ năng, không sửa/đóng tin công ty khác; AC2 tin chờ/từ chối/đóng không bị public, rule expires_at hiện tại giữ đúng; AC3 tin hợp lệ thấy ở home/search/detail thật, legacy không bị đổi workflow hàng loạt, không xóa tin/đơn để đóng; đạt G0.

**Căn cứ:** [JobPosting](../Backend/src/main/java/com/jobconnect/jobs/entity/JobPosting.java), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java), [API_CONTRACT mục 7](./API_CONTRACT.md).

### P05 — Hồ sơ ứng viên, CV thật và danh sách việc đã lưu

**Mục tiêu/phạm vi:** CAND-04/05/06, phần file NFR-09; người dùng quản lý hồ sơ và file thật, chưa cần AI/đơn. **Dependency:** P00; Q-03/04/09. Có thể chuẩn bị độc lập nhánh công ty/tin với fixture catalog baseline.

**Frontend:** P05.1 hồ sơ và mức hoàn thiện theo dữ liệu đã lưu; P05.2 upload/list/download/default/delete CV có trạng thái thật; P05.3 trang việc đã lưu dùng bookmark đang có. Tái dùng layout/card, không đổi GET saved từ ID sang object. Upload FormData có CSRF, download Blob/stream thay helper JSON nguyên trạng.

**Backend:** metadata owner và storage private, validation MIME/nội dung/size/count đã duyệt; nội dung immutable, status READY chỉ sau ghi object thành công. CV mặc định cùng owner, xử lý đổi mặc định/xóa lỗi có đối soát DB–storage. Danh sách saved phân biệt unavailable theo policy, không làm mất bookmark hoặc lộ tin nháp.

**Dữ liệu/API:** cv_files trước candidate_profiles do FK default_cv_id, sau đó constraint/index cần thiết; CAND-P01…04, CV-P01…06. Chỉ hai bảng/quan hệ cho phase này, chưa tạo applications hoặc pipeline AI. File parser phục vụ AI chưa được coi là hoàn tất vì upload thành công.

**Kiểm thử độc lập:** hai ứng viên, file tổng hợp hợp lệ/hỏng/vượt giới hạn, storage lỗi ở từng bước, saved job public/ẩn/hết hạn. Test default cạnh tranh, cross-owner, attachment header, xóa/đối soát và reload/đổi user. Chưa có đơn nên chưa cho phép suy chính sách xóa file đã nộp là hoàn tất.

**Tiêu chí nghiệm thu:** P05.AC1 hồ sơ/CV/default đọc lại đúng, không đồng bộ tên/email tài khoản ngầm; AC2 chỉ owner tải/xóa được, không public bucket, không báo READY khi object lỗi; AC3 saved list dùng dữ liệu thật và quyền cũ, helper/proxy hỗ trợ đúng file, đạt G0. Chính sách CV có đơn phải sẵn sàng cho P06 và được test bổ sung ở đó.

**Căn cứ:** [ARCHITECTURE mục 8](./ARCHITECTURE.md), [DATABASE mục 4](./DATABASE.md), [API_CONTRACT mục 4/8](./API_CONTRACT.md).

### P06 — Ứng tuyển, theo dõi và xử lý hồ sơ thủ công

**Mục tiêu/phạm vi:** CAND-07/08, EMP-04 và mốc M-BASIC; NTD xử lý hồ sơ không phụ thuộc AI. **Dependency:** P01, P04, P05; Q-04/05 và phần snapshot/consent trước AI được duyệt.

**Frontend:** P06.1 ứng viên chọn CV/nộp vào tin, thấy kết quả server; P06.2 danh sách/trạng thái đơn của mình; P06.3 NTD xem đơn/CV đúng tin, shortlist/xem xét/loại thủ công theo state machine. Không dùng điểm, C mẫu hoặc badge “đã mời” để giả hồ sơ thật/lịch đã tạo.

**Backend:** tạo đơn cùng CV immutable đúng owner, kiểm tra tin còn tuyển tại nộp, lưu snapshot/version đầu vào và xử lý idempotency. Quy tắc nộp lại/trùng/rút/chuyển trạng thái theo Q-05, không tự đặt UNIQUE candidate/job vĩnh viễn. Kiểm tra NTD có quyền tin trước đọc CV/đơn; optimistic precondition/transaction khi quyết định và audit đã duyệt.

**Dữ liệu/API:** applications/composite FK và snapshot tin có version, API APP-P01…05/REC-P03. Snapshot nội bộ cần giữ JD chuyên môn nếu đã duyệt để tránh mất nguồn về sau; public Job DTO không đổi. Chưa gọi AI: consent mặc định false, timestamps/policy NULL theo DATABASE, không coi nộp đơn là đồng ý và không bắt đồng ý AI để nộp thủ công. APP-P06 bật opt-in/rút consent sau policy ở P07.

**Kiểm thử độc lập:** dùng ứng viên/NTD/admin và dữ liệu từ dependency hoặc fixture tương đương; chạy cả chuỗi công ty → tin → duyệt → CV → nộp → đọc CV → quyết định. Provider không cấu hình hoặc bị tắt hoàn toàn. Test tin đóng trong lúc nộp, cùng key khác payload, nộp hai ý định, CV khác owner, xóa CV có tham chiếu và hai quyết định đồng thời.

**Tiêu chí nghiệm thu:** P06.AC1 đơn chỉ báo thành công sau commit, đúng candidate/job/CV, retry không tạo lặp cùng ý định; AC2 hai phía thấy cùng trạng thái đã lưu, đúng quyền tải, CV mặc định đổi không sửa đơn cũ; AC3 việc hết hạn/đóng và retention không làm mất lịch sử, luồng thủ công hoạt động với AI tắt; đạt G0 và AC chức năng để công nhận M-BASIC.

**Căn cứ:** [SPEC CAND-07/08, EMP-04](./SPEC.md), [DATABASE applications](./DATABASE.md), [API_CONTRACT mục 9](./API_CONTRACT.md), [AI_DESIGN mục 3/12](./AI_DESIGN.md).

### P07 — Contract, tác vụ và kiểm soát AI với provider giả lập

**Mục tiêu/phạm vi:** nền xử lý bền vững cho hai module, consent và phần tối thiểu ADM-09; chưa nghiệm thu AI thật. **Dependency:** M-BASIC; Q-07/09 đủ cho input/output/quyền/intent/retention/hạn mức. Provider/parser thật phải được chọn trước P08/P10, không cần gọi thật để test phase này.

**Frontend:** P07.1 hiển thị/ghi nhận consent theo policy được duyệt, có thể rút lại; P07.2 component trạng thái phân tích/poll/error/UNKNOWN và cấu hình tối thiểu cho admin. Trong môi trường thử có thể dùng API/provider giả lập; sản phẩm chưa tích hợp model phải ghi đúng chưa hỗ trợ, không báo “AI thật đã xong”.

**Backend:** P07.3 intent/key/hash, worker cùng backend có giới hạn, claim/lease/version, snapshot, usage/quota nguyên tử, timeout/retry/UNKNOWN và lỗi theo contract. Kiểm tra lại role/owner/consent khi xử lý, không giữ transaction qua provider; cấu hình module/secret phía server. Không dùng Redis Session làm kho task hoặc thêm broker.

**Dữ liệu/API:** cv_analyses, chat_sessions/chat_messages, ai_usage_logs và ai_settings tối thiểu khi ADM-09 được chọn. Theo DATABASE, tạo cả hai bảng chat cha trước FK usage dùng chung; đây là dependency dữ liệu, **không mở chatbot hoặc tạo lịch sử giả ở phase này**. Chỉ tạo nhóm bảng AI cần dùng, không toàn bộ bảng hỗ trợ nâng cao.

Chốt schema Result V2/evidence, JD snapshot đầy đủ, metadata/rubric/asOf và expectedJobVersion/comparisonKey được AI_DESIGN mục 12 đề xuất trước khi triển khai phần liên quan. Tương ứng cập nhật contract được duyệt trong lần triển khai sau; roadmap không coi API_CONTRACT hiện đã có các field mới đó. API phạm vi: AI-P01…03, APP-P06, phần ADM-P16…19 tối thiểu theo dữ liệu thực có.

**Kiểm thử độc lập:** provider giả lập success/refusal/JSON sai/quote giả/timeout và restart; fixture đơn/CV/JD từ M-BASIC. Test duplicate cùng key, khác payload, quyền/consent thay đổi, worker cũ, quota cạnh tranh, DB lỗi sau call. Không gọi provider thật, không cần P08/P10.

**Tiêu chí nghiệm thu:** P07.AC1 intent không mất sau restart và replay không thêm call; AC2 UNKNOWN không retry mù/điểm 0, usage giữ dữ kiện chưa biết NULL, kiểm soát quota/state đúng; AC3 tắt module không phá M-BASIC, consent/role/private data và schema/poll đạt G0. Kết quả phase này không đủ công nhận AI-CV-05/AI-JOB-03 hoàn tất.

**Căn cứ:** [DATABASE mục 5/6](./DATABASE.md), [AI_DESIGN mục 5…8/12](./AI_DESIGN.md), [API_CONTRACT mục 9/11/12](./API_CONTRACT.md).

### P08 — Phân tích CV thật, bằng chứng và nhiều CV

**Mục tiêu/phạm vi:** AI-CV-01/02/03/05, NTD kiểm duyệt; không tự động loại ứng viên. **Dependency:** P07; Q-04/07/09 về parser/provider/model, dữ liệu gửi ngoài, bộ mẫu/ngưỡng và rubric. Không để OCR hoặc import CV ngoài đơn trở thành điều kiện ẩn của MVP.

**Frontend:** P08.1 một CV: xem skills/kinh nghiệm/criteria/evidence, chỗ chưa xác minh và CV gốc; P08.2 chọn nhiều đơn và tiến độ thật, phân biệt tiếp nhận/thành công/lỗi; P08.3 filter/sort kết quả theo rubric/phiên bản được duyệt, quyết định shortlist/loại vẫn qua thao tác thủ công P06.

**Backend:** parser có giới hạn, kiểm tra bytes/hash, trích text/locator và giảm PII; tích hợp provider qua HTTP phù hợp stack, validate cấu trúc + ngữ nghĩa/bằng chứng. Không dùng đặc điểm cá nhân không liên quan, không suy unknown thành thiếu năng lực. Snapshot JD/criteria/model/rubric; một intent/prompt cho một CV, không trộn ứng viên vào cùng context.

**Dữ liệu/API:** dùng dữ liệu P07, AI-P01…04 và Result version được duyệt. Thứ tự tiểu việc: pipeline một CV → đánh giá/guardrails → nhiều CV với cùng expected JD version/criteria và comparisonKey phù hợp. Không thêm batch/ZIP endpoint hoặc bảng review mới khi chưa chốt yêu cầu.

**Kiểm thử độc lập:** CV/JD tổng hợp hoặc đã được phép, tập nhãn giữ riêng; chạy model thật có giới hạn sau test provider giả lập. Test scan/hỏng/quá giới hạn, dates chồng nhau, injection, PII, thiếu evidence, tiêu chí không liên quan, các CV chỉ khác đặc điểm cá nhân, lỗi từng file và quota của nhóm. Không cần chatbot hoặc lịch phỏng vấn.

**Tiêu chí nghiệm thu:** P08.AC1 kết quả có bằng chứng đối chiếu được và đạt ngưỡng chất lượng được duyệt, parser/model sai không tạo score giả; AC2 nhiều CV không mất đơn/kết quả khác, không xếp chung rubric khác, NTD vẫn xem người bị filter/UNKNOWN; AC3 không có worker/model tự reject/shortlist/mời, chi phí/consent/quyền đạt G0. Nếu điểm là phần bắt buộc MVP mà rubric chưa chốt thì AI-CV-02 chưa nghiệm thu, không đánh dấu hoàn tất chỉ vì có summary/LLM response.

**Căn cứ:** [AI_DESIGN mục 3/5/9/10](./AI_DESIGN.md), [SPEC AI-CV và EMP-04](./SPEC.md), [Mockup screening](../Mockups/loc-cv-bang-ai.html).

### P09 — Gợi ý việc theo kỹ năng từ dữ liệu thật

**Mục tiêu/phạm vi:** AI-JOB-01 và phần gợi ý giải thích được; ưu tiên thuật toán xác định không có call LLM cho mỗi GET. **Dependency:** M-BASIC và Q-07 về chuẩn hóa/rubric/gợi ý thiếu dữ liệu; không cần P07/P08 để nghiệm thu chức năng này.

**Frontend:** P09.1 danh sách gợi ý với kỹ năng khớp/lý do/điểm có nghĩa rõ, link mở detail hiện có; P09.2 thiếu skills/không có tin/lỗi riêng, refresh khi hồ sơ đổi. Tái sử dụng JobCard/dialog, không lấy số “98%” minh họa hoặc J mẫu làm kết quả.

**Backend:** đọc hồ sơ chính user và tin public, dùng lại điều kiện catalog; normalization/version và cách tính được duyệt. Tập tính/rank/page và total phải đúng phạm vi thuật toán, không lấy sáu tin đầu rồi gọi là top toàn hệ thống. Định nghĩa score NULL/tin không có kỹ năng; không thêm salary/category/remote filter bằng suy đoán.

**Dữ liệu/API:** hồ sơ/job hiện có sau M-BASIC; AI-P05, algorithmVersion trong response. Không cần provider, thêm bảng embedding hoặc lưu lại toàn bộ Job vào cache; nếu dùng cache phải theo owner/profileVersion/thuật toán và kiểm tra public hiện tại.

**Kiểm thử độc lập:** fixture skills/tin gồm trùng kỹ năng, alias, không skill, hết hạn, hòa điểm và nhiều trang. So kết quả/rank/total/lý do với tính toán đã duyệt; đổi user/profile không dùng cache cũ, không cần CV phân tích.

**Tiêu chí nghiệm thu:** P09.AC1 matchedSkills/điểm/lý do truy ra dữ liệu, ghi rõ đó là mức khớp không phải xác suất tuyển; AC2 chỉ giới thiệu tin thật/public, thiếu profile/tin khác với lỗi; AC3 không phát sinh call model trên GET và catalog baseline giữ nguyên, đạt G0.

**Căn cứ:** [AI_DESIGN mục 4.3](./AI_DESIGN.md), [API_CONTRACT AI-P05](./API_CONTRACT.md), [JobCatalogService](../Backend/src/main/java/com/jobconnect/jobs/service/JobCatalogService.java).

### P10 — Chatbot tìm việc, ý định và lịch sử hội thoại

**Mục tiêu/phạm vi:** AI-JOB-02/03 cho JOB_SEARCH, lịch sử đúng owner; không lẫn chat NTD. **Dependency:** P07, P09; provider/model, policy/history/context và giới hạn Q-07/09 đã chốt. Không phụ thuộc phân tích CV P08.

**Frontend:** P10.1 tạo/chọn hội thoại, gửi/đọc lại message theo sequence; P10.2 pending/error/UNKNOWN, làm rõ/thay filter và card nguồn; P10.3 xóa lịch sử theo policy nếu được chọn. Dùng key theo ý định, không retry bằng key mới khi mất response, không giả history trong sessionStorage.

**Backend:** LLM chỉ nhận diện JobIntent; validate field/enum/SET/CLEAR và giới hạn trước gọi service search/gợi ý. Backend dựng nội dung từ DTO thật, không cho model viết SQL/gọi URL/tool ghi hoặc bịa tin/lương/link. Giữ context có cấu trúc, giới hạn lịch sử gửi model, khóa session/turn chống hai lượt dùng nhầm context; role/owner kiểm tra mọi đọc/gửi.

**Dữ liệu/API:** chat/usage từ P07; AI-P06…12 theo scope đã duyệt. Giữ ngữ nghĩa catalog: mid là 2–3, salary không phải max salary; câu yêu cầu filter chưa có phải được làm rõ/công khai giới hạn. Tạo session không tự gọi provider; GET/poll không tạo phí mới.

**Kiểm thử độc lập:** catalog/profile/hội thoại fixture, provider intent giả lập và tập câu thật giữ riêng. Test nhiều lượt SET/CLEAR, minimum experience/lương/remote chưa hỗ trợ, không có tin, tin hết hạn sau lượt trước, hai user/session, injection và xóa khi đang xử lý. Provider CV không cần hoạt động.

**Tiêu chí nghiệm thu:** P10.AC1 ý định/filter đúng trên bộ mẫu/ngưỡng được duyệt, câu mơ hồ không bị áp filter sai im lặng; AC2 mọi claim tuyển dụng/reference/link lấy từ nguồn thật, dữ liệu rỗng/NULL không bị điền giả; AC3 history/context/replay/quota/private scope và các lỗi đạt G0, tắt chatbot không ảnh hưởng search thông thường.

**Căn cứ:** [AI_DESIGN mục 4/5/6/7](./AI_DESIGN.md), [API_CONTRACT mục 11.3](./API_CONTRACT.md), [jobs-api.js](../Frontend/src/jobs-api.js).

### P11 — Kiểm chứng tích hợp và bàn giao MVP

**Mục tiêu/phạm vi:** M-AI/M-RELEASE, NFR-06…11 theo phạm vi đã duyệt; không bổ sung tính năng nghiệp vụ để kéo dài nghiệm thu. **Dependency:** P08, P10 cùng toàn bộ dependency; quyết định môi trường/tải/retention/backup Q-09 và phạm vi Q-10.

**Frontend:** kiểm tra luồng candidate/NTD/admin, bàn phím/focus/đọc lỗi và responsive trên browser/viewport được duyệt; build/start, proxy cookie/CSRF, upload/download và cache khi đổi user. Không đổi thiết kế tổng thể để đạt một ảnh Mockups.

**Backend:** kiểm tra migration/upgrade/rollback ứng dụng tương thích, backup/restore MySQL + object storage, trạng thái tác vụ/usage sau phục hồi, chẩn đoán không chứa PII. Nếu public: HTTPS/Secure cookie/domain/SMTP thật/bí mật/mạng private theo môi trường đã chọn; không đưa Compose local lên Internet nguyên trạng. CI nếu được chọn chỉ tự động hóa các check đã rõ, không là lý do bỏ test thủ công.

**Tiểu việc:** P11.1 E2E toàn luồng và AI-off/provider lỗi; P11.2 tải/parser/model/cost và giới hạn đã duyệt; P11.3 restore/rollback có dữ liệu thử và hướng dẫn đối soát UNKNOWN; P11.4 review bằng chứng, tài liệu chạy và phạm vi còn lại.

**Kiểm thử độc lập:** môi trường riêng từ phiên bản đạt P08/P10, dữ liệu thử được phép và cấu hình release. Chạy lại M-BASIC với AI tắt, rồi AI hoạt động/lỗi/quota hết; phục hồi bản sao vào môi trường trống, không ghi đè database hiện tại hoặc test xóa trên dữ liệu thật.

**Tiêu chí nghiệm thu:** P11.AC1 các AC MVP đã duyệt có bằng chứng test/build/browser/model riêng, không có chức năng bắt buộc vẫn là demo; AC2 tuyển dụng thủ công không phụ thuộc AI và dữ liệu cũ còn đủ sau upgrade/restore thử; AC3 cấu hình môi trường, quyền, retention, giới hạn hiệu năng/chi phí và giới hạn vận hành công khai rõ. Không gọi “production ready” nếu chỉ nghiệm thu local.

**Căn cứ:** [ARCHITECTURE mục 11](./ARCHITECTURE.md), [SPEC NFR](./SPEC.md), [DATABASE mục 10/11](./DATABASE.md), [AI_DESIGN mục 9/10](./AI_DESIGN.md).

## 6. Các phase nâng cao — PROPOSED

### A01 — Lịch phỏng vấn và phản hồi hai phía

**Mục tiêu/phạm vi:** CAND-09/EMP-05 hoàn chỉnh; không cần AI. **Dependency:** M-BASIC; Q-05/06 về liên kết đơn, timezone/thời lượng/chồng lịch, ngày quá khứ và hủy/phản hồi đồng thời.

**Frontend:** A01.1 NTD tạo/xem/hủy lịch; A01.2 ứng viên xem và chấp nhận/từ chối lời mời của mình, hai phía thấy cùng trạng thái. Không đối chiếu bằng tên hoặc tự tuyên bố phòng Meet/email đã được tạo/gửi.

**Backend:** interviews gắn đơn theo phương án được duyệt, xác định candidate/job/company từ quan hệ; validate thời gian/phạm vi trùng, precondition/transaction khi cancel/respond. INT-P01…04; không UNIQUE startsAt toàn hệ thống hoặc tự mở luồng mời ngoài đơn chưa được duyệt.

**Kiểm thử độc lập:** đơn/role fixture, đồng hồ kiểm soát, timezone khác và race phản hồi/hủy; không gọi model hoặc dịch vụ Meet. Nếu thông báo thật được đưa vào scope thì phải test delivery/lỗi riêng, không chỉ toast.

**Tiêu chí nghiệm thu:** A01.AC1 đúng người nhận/người quản lý và lịch đã lưu; AC2 thời gian/xung đột đúng Q-06, hủy giữ bản ghi và ngừng cho phản hồi theo policy; AC3 không đồng nhất badge mời với lịch thật, đạt G0. Nếu Q-10 yêu cầu lịch trong MVP, đưa phase này vào điều kiện M-BASIC/M-RELEASE trước triển khai.

**Căn cứ:** [API_CONTRACT mục 9.3](./API_CONTRACT.md), [DATABASE interviews](./DATABASE.md), [Mockups lịch](../Mockups/lich-phong-van.html).

### A02 — Danh mục chuyên môn và xử lý báo cáo vi phạm

**Mục tiêu/phạm vi:** ADM-04/05; chia A02.1 danh mục và A02.2 báo cáo thành hai tiểu luồng độc lập. **Dependency:** P02; Q-03/08, có fixture job V2 đủ để test ngay cả khi writer P04 chưa làm. Nếu danh mục là bắt buộc cho đăng tin thì hoàn thành A02.1 trước P04, không chờ A02.2.

**Frontend:** quản lý ngành nghề/kỹ năng theo loại, validation/rỗng/trùng/đang dùng; màn hình admin đọc/xử lý/bỏ qua báo cáo. Luồng tiếp nhận báo cáo của người dùng chỉ xây sau khi nguồn/quyền/nội dung được duyệt Q-08, không tự thêm một form gửi báo cáo chưa có contract.

**Backend:** job_categories/skills/job_skill_links nếu được chọn, mapping bảo toàn job_skills/thứ tự/dòng trùng; rule unique hoa/thường/dấu và xóa khi tham chiếu. violation_reports có nguồn tiếp nhận thực được chốt, trạng thái/người xử lý/audit; resolve không tự khóa user/xóa tin. ADM-P07…14; contract tiếp nhận còn thiếu phải được duyệt trước code đó.

**Kiểm thử độc lập:** admin/role sai, danh mục trùng khác dấu/case và đang được job tham chiếu; báo cáo pending/hai admin xử lý đồng thời, nguồn được duyệt. Fixture cho test admin không tự chứng minh sản phẩm đã có đường nhận báo cáo.

**Tiêu chí nghiệm thu:** A02.AC1 danh mục dùng dữ liệu thật và không mất kỹ năng/tin cũ; AC2 báo cáo được tiếp nhận/xử lý đúng quyền và đúng chế tài đã duyệt; AC3 mỗi tiểu luồng có G0 riêng. Chưa chốt/triển khai nguồn tiếp nhận thì ADM-04 chỉ hoàn thành phần admin, không đánh dấu toàn quy trình hoàn tất.

**Căn cứ:** [SPEC ADM-04/05](./SPEC.md), [DATABASE mục 7](./DATABASE.md), [API_CONTRACT mục 10.1/10.2](./API_CONTRACT.md).

### A03 — Dashboard, thống kê và xuất báo cáo

**Mục tiêu/phạm vi:** EMP-06, ADM-06/10; ADM-09 metrics đầy đủ nếu chọn. **Dependency:** M-BASIC, Q-08/09; chỉ số AI cần P07/P08 và nguồn usage phù hợp. Chỉ số tuyển dụng thủ công không phải đợi AI.

**Frontend:** A03.1 dashboard NTD đúng công ty/kỳ; A03.2 admin thống kê đúng định nghĩa; A03.3 nhận file export thật/hiển thị lỗi và trạng thái chưa có phép đo. Không chuyển số cố định trong demo thành KPI.

**Backend:** query tổng hợp đúng nguồn/phạm vi/trạng thái/kỳ, không thêm warehouse khi chưa cần. Chốt công thức thời gian tiết kiệm, mẫu số tỷ lệ lỗi, bucket/timezone, format/encoding/trường PII/khối lượng export; REC-P04, ADM-P19…21 theo phần đã duyệt. Export chưa chốt format không được tự chọn CSV/XLSX/PDF rồi coi là yêu cầu đã xác nhận.

**Kiểm thử độc lập:** fixture biết chính xác số user/job/đơn trong và ngoài kỳ, nhiều công ty, trạng thái và timezone; nếu metric AI thì thêm usage success/failed/UNKNOWN/NULL. So file/đếm với nguồn, test ngoài quyền, dữ liệu rỗng và lỗi query/file.

**Tiêu chí nghiệm thu:** A03.AC1 từng metric/file đối chiếu được và không lộ dữ liệu ngoài quyền; AC2 thiếu định nghĩa/measurement khác với 0 và lỗi hệ thống, không công nhận metric chưa có công thức; AC3 file tải được đúng format/phạm vi và đạt G0. Có thể nghiệm thu phần KPI đã duyệt, ghi phần chưa đạt thay vì coi cả dashboard hoàn tất.

**Căn cứ:** [API_CONTRACT DashboardReport/export](./API_CONTRACT.md), [SPEC EMP-06/ADM-06/09/10](./SPEC.md).

### A04 — Đăng nhập Google OAuth

**Mục tiêu/phạm vi:** AUTH-07 phần OAuth thật, giữ auth credentials/session đã có. **Dependency:** P01; Q-01 về provider config/callback/state, role, linking email/tài khoản, user từ chối quyền và hiệu lực phiên.

**Frontend:** nút Google chỉ chuyển sang luồng thật sau backend sẵn sàng; chọn role/linking theo nghiệp vụ được duyệt, callback báo kết quả/lỗi đúng. Không thay hai role auth cũ hoặc buộc điền credentials chỉ để nhấn Google.

**Backend:** tích hợp OAuth theo cấu hình/contract được duyệt, giữ session/CSRF phù hợp từng luồng; xác minh identity/claims/state và liên kết tài khoản có unique email an toàn. Không cấp ADMIN, không bỏ CSRF cho toàn bộ API hoặc tự đổi JWT. Endpoint OAuth trong API_CONTRACT còn NEEDS_VERIFICATION, phải đối chiếu cấu hình thực trước triển khai.

**Kiểm thử độc lập:** provider mô phỏng cho callback sai/state sai/link trùng/role sai/từ chối; lần kiểm thử provider thật riêng có phép. Không cần CV, AI hoặc lịch phỏng vấn.

**Tiêu chí nghiệm thu:** A04.AC1 người dùng đúng identity/role, account linking không chiếm tài khoản; AC2 lỗi/từ chối không tạo phiên hoặc account giả và credential login cũ vẫn hoạt động; AC3 không đưa provider token/secret vào browser storage, đạt G0.

**Căn cứ:** [SPEC AUTH-07/Q-01](./SPEC.md), [API_CONTRACT mục 3.2](./API_CONTRACT.md), [RegisterForm](../Frontend/src/components/RegisterForm.jsx).

### A05 — Trợ lý sàng lọc và quản trị AI nâng cao

**Mục tiêu/phạm vi:** AI-CV-04, phần mở rộng ADM-09; không tự thêm OCR/vector search hoặc quyết định tuyển dụng tự động. **Dependency:** P08, P10; Q-07/09 về phạm vi hồ sơ, bộ tiêu chí, config precedence, đánh giá chất lượng và chi phí.

**Frontend:** A05.1 chat NTD “Top 3/thiếu kỹ năng/tóm tắt” gắn tin/lần chấm có nguồn; A05.2 cấu hình/metrics AI đầy đủ theo phép đo thật, phân biệt bật/tắt với tác vụ đã chạy/kết quả cũ. Không hiển thị cờ “NTD đã xác nhận kết quả AI” khi chưa có schema/API review record.

**Backend:** feature CV_SCREENING_CHAT dùng lại lịch sử/task nhưng kiểm tra owner/job/application/consent, chỉ đọc hồ sơ được phép, cùng tiêu chí khi so sánh. Config/usage và precedence được snapshot, không đổi điểm cũ khi đổi threshold. Budget tiền cứng/nhiều instance hoặc review record nếu có yêu cầu cần thiết kế được duyệt riêng, không giả usage hiện tại đã là hệ thống billing.

**Kiểm thử độc lập:** tập phân tích đã biết, mixed rubric/version, hồ sơ trong/ngoài quyền, role bị thu hồi, consent rút, chưa chấm và model lỗi; provider giả lập + bộ câu thật riêng. Không phụ thuộc OAuth/lịch/report export.

**Tiêu chí nghiệm thu:** A05.AC1 câu trả lời có nguồn và phạm vi rõ, không dùng toàn C demo làm quyền đọc toàn hệ thống; AC2 không chấm lẫn phiên bản/không tự reject hoặc mời, dữ liệu CV/chat không lộ qua metrics; AC3 thay config có tác động được chứng minh và retry/quota/UNKNOWN đạt G0.

**Căn cứ:** [AI_DESIGN mục 3.5/4/8/12](./AI_DESIGN.md), [SPEC AI-CV-04/ADM-09](./SPEC.md).

## 7. Thứ tự dữ liệu và các điểm kiểm soát kỹ thuật

Đây là kế hoạch cho các lần triển khai được phép trong tương lai, không là migration/SQL đã tạo hoặc chạy.

| Phase | Phần dữ liệu tối thiểu | Điểm kiểm soát |
| --- | --- | --- |
| P01 | Token reset; token verify hiện có giữ riêng | Không sửa V1 hoặc lạm dụng token kích hoạt để đổi mật khẩu; TTL/rate/phiên được duyệt. |
| P02 | Role ADMIN/lock đã chốt; audit_logs | Java/schema/Zod/security cùng hiểu role mới trước khi có record ADMIN. Rollback sang enum cũ không tự an toàn; không hạ role người dùng để né lỗi. |
| P03 | Company fields/ownership và moderation_decisions | Legacy owner/date/status chưa rõ giữ NULL và xác nhận có nguồn; không gán mọi công ty cho admin/NTD đầu tiên. |
| P04 | Job workflow/version; giữ skills hiện có | published/hạn tuyển nhất quán, không coi published legacy là bằng chứng đã được duyệt; không ép đổi strings sang skill FK. |
| P05 | cv_files → candidate_profiles và composite FK mặc định | File owner thuộc app_users; không có vòng FK profile–CV. DB/storage không có transaction chung nên cần đối soát và kiểm tra tham chiếu. |
| P06 | applications sau user/job/CV | Composite FK cùng owner, snapshot, intent key; chống trùng request khác với quy tắc ứng tuyển lại. Không chuyển saved_jobs thành đơn. |
| P07 | cv_analyses và chat_sessions → chat_messages → ai_usage_logs; settings tối thiểu | Đủ bảng cha trước hai FK nullable/XOR của usage. Không tự xóa FK hoặc tạo usage thiếu nguồn để né thứ tự. |
| P08/P10 | Dùng bảng P07 và JSON schema/metadata có version | Không overwrite kết quả cũ/chuyển NULL thành score=0; snapshot chuyên môn/locator và payload provider không bị lẫn. |
| A01/A02 | interviews sau applications; category/skill trước link/category_id; violation_reports sau job/user | Chỉ tạo phần được chọn. Khi danh mục chuyển lên sớm phải phối hợp migration/writer P04; giữ thứ tự/dòng kỹ năng gốc. |
| A03/A05 | Ưu tiên query/dữ liệu có nguồn đã tồn tại | Không tạo warehouse, bảng text/embedding hoặc hệ billing vì mockup có dashboard. Phần cần schema mới phải được duyệt riêng. |

Mỗi thay đổi tương lai dùng migration mới theo version thực tế trong nhánh dự án, không giữ chỗ số V3/V4 cho các phase có thể thay thứ tự. Test đường nâng cấp với bản sao dữ liệu; rollback ưu tiên ứng dụng còn tương thích và giữ dữ liệu, không down migration drop cột/bảng. Timestamps legacy không có nguồn vẫn NULL; không seed demo hoặc consent thay người dùng.

Mỗi namespace candidate/recruiter/companies/cvs/applications/interviews/admin/ai mới cần Next rewrites khi triển khai. API/DTO mới phải có Zod/client/authorization tương ứng trước gắn nút UI; GET saved/Page/error/ID legacy không bị đổi âm thầm. Không tạo lại HTTP/auth helper, chỉ mở rộng đúng nhu cầu file/protocol của phase.

Nguồn: [DATABASE mục 3/10](./DATABASE.md), [API_CONTRACT mục 12](./API_CONTRACT.md), [Next config](../Frontend/next.config.mjs).

## 8. Rủi ro kỹ thuật và cách kiểm soát

Mức độ là đánh giá cho việc triển khai tương lai, không khẳng định lỗ hổng đang khai thác hoặc lỗi runtime đã xảy ra.

| ID / mức | Rủi ro và tác động | Cách xử lý / phase sở hữu |
| --- | --- | --- |
| R01 — Cao | Xem PROPOSED/schema/demo là yêu cầu đã chốt; triển khai thừa hoặc làm lại phần có sẵn | P00 lập baseline/decision gates; mọi phase truy vết SPEC, API/source ưu tiên cho hiện trạng; chưa chốt thì hoãn phần liên quan. |
| R02 — Cao | Thêm ADMIN/lock chỉ ở DB, frontend không parse hoặc phiên cũ còn authority | P02 đồng bộ enum/CHECK/Zod/filter/service, test phiên trước/sau đổi role/lock và rollback tương thích. Không công khai admin bootstrap. |
| R03 — Cao | Thiếu owner công ty, đoán quan hệ qua tên/ID từ client làm lộ CV/đơn | P03 chốt cardinality và owner; P04/P06/P08/P10/A05 kiểm tra quyền ở service/worker mọi lần đọc/ghi. |
| R04 — Cao | Workflow mới làm public tin pending/closed hoặc đổi hành vi tin legacy | P04 giữ predicate public hiện có, transaction với decision, version khi sửa/duyệt; test legacy/hết hạn/đồng thời. |
| R05 — Cao | File public, giả MIME, object mồ côi, xóa CV phá đơn/AI | P05 validation/private storage/hash/status/đối soát; P06 retention/composite FK, P08 parser/evidence; test DB/storage lỗi từng bước. |
| R06 — Cao | Race nộp/đánh giá/worker tạo trùng hoặc retry request đã được tính phí | P06 key/hash + unique theo intent; P07 claim/lease/usage/quota nguyên tử và UNKNOWN; P08/P10 không tự đổi key hoặc gọi provider khi poll. |
| R07 — Cao | AI bịa kỹ năng/kinh nghiệm/việc làm, dùng thuộc tính cá nhân hoặc tự loại | P08 evidence/criteria/rubric có version và NTD quyết định; P10 câu trả lời dựng từ DTO thật; bộ mẫu an toàn/riêng tư và kiểm thử phản chứng. |
| R08 — Cao | Contract bằng chứng/JD snapshot/batch version chưa đủ, kết quả không tái kiểm chứng | P07 chốt các khoảng trống AI_DESIGN mục 12 trước code; P08 kiểm tra expectedJobVersion/comparisonKey, không so full fingerprint chứa CV hash như cùng input. |
| R09 — Cao | Source đã có test nhưng chưa có bằng chứng E2E/model/migration thật | Mỗi phase có fixture và AC độc lập; P11 tổng hợp browser/upgrade/restore/model thật có phép, không thay bằng số test lịch sử. |
| R10 — Cao | SMTP được chấp nhận rồi commit DB lỗi, hoặc nhầm Mailpit local là gửi thư thật | P01 chốt/kiểm thử hành vi phục hồi; giải pháp giao thư bền vững nếu cần phải duyệt thiết kế, không giả outbox đã tồn tại. P11 xác minh domain/SMTP production trước public. |
| R11 — Vừa | JSON-only helper/proxy không hỗ trợ file, schema role/ID mới lệch frontend | P02/P05 và mỗi namespace mới test Zod/cookie/CSRF/FormData/Blob xuyên Next; giữ ID legacy number, ID mới theo contract đã duyệt; không chuyển kiểu mọi ID tùy tiện. |
| R12 — Cao | Restore chỉ MySQL hoặc chỉ object storage; restart/rollback mất dấu task/provider cost | Backup/restore nhất quán theo quan hệ ở P05/P06/P07/P11; phục hồi vào môi trường riêng, giữ UNKNOWN khi thiếu bằng chứng và không tự replay intent có thể đã gọi. |
| R13 — Vừa | Contains/count/skills ranking/queue làm tăng tải; nhiều CV làm chat chờ | P04/P09/P11 đo bằng dữ liệu đại diện; P07/P08 giới hạn input/task/worker, lập lịch có giới hạn. Chỉ tối ưu theo đo đạc, chưa thêm search engine/broker/cache toàn cục. |
| R14 — Cao | Redaction/cache/history vẫn giữ PII; thu hồi quyền/consent không được phản ánh | P05/P06/P07/P10 policy và kiểm tra lại, cache theo owner/version, không raw CV/chat trong log/usage; P11 test retention/backup, không coi soft-delete là purge. |
| R15 — Vừa | Các phase sửa chung auth, migrations hoặc HTTP helper không phối hợp | Bắt đầu khi contract/dependency đủ, review thay đổi chung tuần tự; không giữ số migration trước, không ghi đè công việc dở hoặc làm yếu test để tích hợp. |

## 9. Câu hỏi cần quyết định theo đúng thời điểm

| Q trong SPEC | Chốt trước | Nội dung chính |
| --- | --- | --- |
| Q-01 | P01/P02; phần OAuth trước A04 | Token phục hồi/resend, mật khẩu/phiên, linking/callback. |
| Q-02 | P02/P03 rồi quyền liên quan ở P04/P06 | Admin đầu/cuối, lock/role với phiên, cardinality user–company và điều kiện duyệt. |
| Q-03 | P03/P04/P05; danh mục trước A02.1 hoặc writer cần nó | Fields/giới hạn, title/lương, publication workflow, skill normalization và saved unavailable. |
| Q-04 | P05/P06; parser/OCR trước P08 | Format/size/count, file immutable/xóa có tham chiếu và định dạng thật sự phân tích được. Storage chấp nhận một format không tự chứng minh AI parser hỗ trợ nó. |
| Q-05 | P06; quan hệ lịch trước A01 | Điều kiện ứng tuyển, nộp lại/rút/state/NTD access, xử lý CV và đơn khi tin đóng. |
| Q-06 | A01 | Thời lượng/timezone/trùng/hủy/phản hồi/thông báo; không cần chốt để nghiệm thu ứng tuyển thủ công nếu lịch chưa ở MVP. |
| Q-07 | P07/P08/P09/P10/A05 theo phần chức năng | Schema/provider/model/rubric/chất lượng, consent/dữ liệu gửi ngoài, quota/retry/UNKNOWN, context/history/config. |
| Q-08 | Audit tối thiểu P02/P03/P04/P06; báo cáo trước A02/A03/A05 | Actor/actions bắt buộc và audit lỗi; nguồn vi phạm/chế tài, công thức/kỳ/format và metric có nguồn. |
| Q-09 | Trong từng phase có rủi ro; release tại P11 | Ngưỡng auth/file/AI, môi trường/browser/tải, backup/restore/retention và điều kiện public. Không trì hoãn bảo mật tới cuối. |
| Q-10 | P00; rà lại khi thay phạm vi | Xác nhận M-BASIC/M-AI/nâng cao và nội dung bắt buộc; đưa lịch/danh mục lên sớm nếu được xác nhận, không tự xóa backlog. |

Ghi quyết định vào tài liệu gốc liên quan trong nhiệm vụ được phép sau này, trước code của phần bị ảnh hưởng; giữ source truth và không tự chỉnh hàng loạt docs trong tác vụ roadmap. Các ví dụ API/Result V2 trong tài liệu chưa thay thế câu trả lời cho Q.

## 10. Truy vết toàn bộ chức năng SPEC

| ID chức năng | Tình trạng đã xác minh / phần cần làm | Phase |
| --- | --- | --- |
| AUTH-01, AUTH-02, AUTH-03, AUTH-04, AUTH-05 | IMPLEMENTED: bảo toàn, không xây lại | P00 kiểm chứng; hồi quy mọi phase liên quan. |
| PUB-01, CAND-01, CAND-02, CAND-03 | IMPLEMENTED: catalog/detail/bookmark giữ contract | P00 kiểm chứng; P04/P05/P09/P10 tích hợp qua phần đã có. |
| AUTH-06 | Form demo, chưa có đổi hash thật | P01. |
| AUTH-08, AUTH-09 | NOT_STARTED / PROPOSED | P01. |
| AUTH-07 | Nút chưa hỗ trợ vẫn giữ; OAuth thật chưa có | A04. |
| ADM-08 | Chưa có admin thật/cơ chế cấp | P02. |
| ADM-01, ADM-07 | Demo quản trị; cần quyền thật/lock/role/audit | Tối thiểu P02, mở rộng theo scope và audit của các phase sau. |
| EMP-01, ADM-02 | Company entity tối giản, chưa có owner/cập nhật/duyệt | P03. |
| EMP-02, EMP-03, ADM-03 | Có nền job/catalog; chưa có authoring/manage/moderate thật | P04; không xây lại catalog. |
| CAND-04, CAND-05, CAND-06 | Saved chỉ ID; profile/CV còn demo | P05; bổ sung test CV có đơn tại P06. |
| CAND-07, CAND-08, EMP-04 | Chưa có đơn/state/NTD đọc CV/ra quyết định thật | P06; AI chỉ hỗ trợ thêm ở P08. |
| ADM-09 | Cấu hình/metrics demo | Tối thiểu P07/P08/P10; phần đầy đủ A03/A05. |
| AI-CV-01, AI-CV-02, AI-CV-03, AI-CV-05 | Tiêu chí/điểm/giải thích demo, pipeline thật chưa bắt đầu | P07 nền tảng; P08 thật/bằng chứng/chất lượng. |
| AI-JOB-01 | Matching trên dữ liệu mẫu | P09 với dữ liệu thật/thuật toán được duyệt. |
| AI-JOB-02, AI-JOB-03 | Chat demo theo nhánh; chưa có LLM/history backend | P07 nền tảng; P10 thật. |
| CAND-09, EMP-05 | Lịch/phản hồi demo | A01; chuyển lên nếu Q-10 yêu cầu. |
| ADM-04, ADM-05 | Báo cáo/danh mục demo, chưa có bảng/nguồn thật | A02, phần danh mục chuyển lên khi P04 cần. |
| EMP-06, ADM-06, ADM-10 | Dashboard/statistics/export demo | A03. |
| AI-CV-04 | Screening chat dùng hồ sơ mẫu | A05. |

NFR-01/02 tiếp tục bảo toàn; NFR-03/04/09/10/11 kiểm tra ngay ở phase có thay đổi; NFR-05 làm theo auth P01 và AI P07…P10; NFR-06/07/08 được kiểm chứng theo tính năng/môi trường và tổng hợp P11. Không dồn validation/ownership/migration test thành một bước sửa cuối dự án.

“Đạt phase” không tự đổi toàn bộ ID PARTIAL thành IMPLEMENTED nếu phase chỉ làm phạm vi tối thiểu: lưu rõ AC/endpoint/tiểu luồng đã đạt và phần còn thiếu. Ví dụ metrics chưa có công thức, source báo cáo chưa có, điểm chưa có rubric hoặc provider vẫn giả lập thì phải giữ phần tương ứng chưa hoàn thành.

## 11. Công cụ kiểm chứng và giới hạn của roadmap

Các lệnh dưới đây đã có trong repository hoặc dựa trên test class hiện hữu; dành cho lần triển khai/kiểm thử được phép, **không phải lệnh đã chạy trong tác vụ này**.

| Kiểm chứng | Thư mục / lệnh | Giới hạn |
| --- | --- | --- |
| Frontend logic/API mock | `Frontend`: `npm test` | Không chứng minh browser/proxy/backend thật. |
| Frontend build | `Frontend`: `npm run build` | Tạo `.next`; cần dependency đã có và cấu hình môi trường phù hợp. |
| Backend auth hiện tại | `Backend`: `mvn -Dtest=RegistrationApiTest test` | Cần JDK 21/Maven/Docker; Testcontainers ghi DB thử nghiệm riêng. |
| Backend catalog hiện tại | `Backend`: `mvn -Dtest=HomeApiTest test` | Kiểm tra catalog/bookmark; không chứng minh module mới. |
| Backend đầy đủ khi thêm module | `Backend`: `mvn test` / `mvn package` | Thêm test theo chức năng/rủi ro, giữ test cũ; không suy image build đã chạy test vì Dockerfile hiện skip test. |
| Browser/model/restore | Theo kịch bản của phase, môi trường/dữ liệu được duyệt | Chưa có bộ browser/AI tự động hiện hữu để nhận là đã pass; công cụ mới nếu cần đánh giá riêng, không cài theo roadmap này. |

Nguồn: [package.json](../Frontend/package.json), [pom.xml](../Backend/pom.xml), [Dockerfile](../Backend/Dockerfile), [RegistrationApiTest](../Backend/tests/java/com/jobconnect/auth/RegistrationApiTest.java), [HomeApiTest](../Backend/tests/java/com/jobconnect/jobs/HomeApiTest.java). Chưa có script lint trong package.json; không thêm lệnh/check hoặc coverage threshold giả vào điều kiện hoàn tất.

Lộ trình được lập từ tài liệu và source, không từ kiểm tra database/runtime production. Chưa chạy test/build/browser/model hoặc migration trong tác vụ này; kết quả test lịch sử không được dùng như kết quả mới. Chỉ tạo `docs/ROADMAP.md`, không sửa code/tài liệu khác, cài dependency, thực thi SQL, thay database hoặc commit/push Git.

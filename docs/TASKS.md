# JobConnect — Backlog task triển khai

Phiên bản 1.0 — 04/12/2026.

Cơ sở: [AGENTS](./AGENTS.md), [README](./README.md), [SPEC](./SPEC.md), [ARCHITECTURE](./ARCHITECTURE.md), [DATABASE](./DATABASE.md), [API_CONTRACT](./API_CONTRACT.md), [AI_DESIGN](./AI_DESIGN.md) và [ROADMAP](./ROADMAP.md). Đã đối chiếu cấu trúc source, controller/entity/migration, HTTP client và test hiện hữu để dự kiến phạm vi file.

## Quy ước sử dụng và trạng thái

Đây là danh sách **154 task chưa thực hiện** thuộc 17 phase ROADMAP; phase A02 tách hai nhóm để đặt dependency danh mục trước writer nếu cần. Không có task nào được bắt đầu, review hay hoàn thành trong tác vụ lập tài liệu này. Tên nhiệm vụ nằm sau Task ID ở mỗi heading; các trường bên dưới là contract của từng task.

- Tất cả task ban đầu là **TODO**: backlog, không đồng nghĩa sẵn sàng code. Chỉ chọn khi dependency đã đạt, gate nghiệp vụ được xác nhận và phạm vi nằm trong phiên làm việc được cho phép.
- Workflow: TODO → IN_PROGRESS → REVIEW → DONE; BLOCKED dùng khi có trở ngại cụ thể, ghi lý do/gate cần gỡ. Chỉ DONE sau AC/test/review thật, không vì file đã được tạo hoặc test mock trả 200.
- Trạng thái task độc lập với IMPLEMENTED/PARTIAL trong SPEC. Những chức năng baseline đã có không có task xây lại; P00 chỉ kiểm chứng. Trước khi lấy một task phải đọc lại source: đã có đủ thì tái sử dụng/kiểm chứng, không tạo bản sao.
- Toàn bộ đường dẫn, DTO/module mới, migration/API chưa tồn tại là **PROPOSED**. Việc duyệt tài liệu tổng thể không tự trả lời Q-01…Q-10; không tự thay nghiệp vụ/contract cũ hoặc lựa chọn phương án cardinality/provider/format chưa chốt.
- **P0:** quyền, an toàn dữ liệu, transaction/contract/gate bàn giao; **P1:** chức năng MVP; **P2:** nâng cao/tùy chọn. Ưu tiên chỉ có nghĩa trong nhánh đã chọn, không vượt dependency hoặc tự kéo OAuth/AI trước tuyển dụng cơ bản.
- ID là tham chiếu ổn định, không phải số thứ tự thực thi. Danh sách đã sắp theo dependency; một ID số nhỏ có thể nằm sau ID số lớn nếu dùng kết quả của nó. Danh mục nâng cao có thể được đưa vào MVP khi DG-JOB xác nhận; nếu không thì không thực thi chỉ vì nó nằm sớm trong tài liệu.

**Giữ baseline:** AUTH-01/02/03/04/05, PUB-01, CAND-01/02/03; 13 method/path và sáu bảng V1/V2 đã có. Giữ session/CSRF, error {code,message,fieldErrors}, Page zero-based, GET saved number[], kiểu ID legacy và predicate public published/hạn tuyển. Không seed demo, sửa migration cũ hoặc tái dựng search/bookmark/auth vì thêm module mới.

## Điều kiện đầu vào nghiệp vụ (DG)

DG là điều kiện bên ngoài task code, **không phải task đã thực hiện**. Chỉ coi đạt khi quyết định cụ thể được người có thẩm quyền xác nhận và ghi vào tài liệu liên quan trong nhiệm vụ được phép. Chưa có đủ xác nhận trong tài liệu thì task vẫn TODO nhưng chưa được chọn thực thi; không tự bỏ dependency.

| Gate | Căn cứ | Quyết định cần có |
| --- | --- | --- |
| DG-AUTH | Q-01/Q-09 | Token/reset/resend, TTL, rate/atomicity, phiên sau đổi password và hành vi phục hồi SMTP–commit. |
| DG-ADMIN | Q-01/02/08 | Admin đầu/cuối, cấp/đổi role/khóa, hiệu lực phiên, audit bắt buộc và lỗi audit. |
| DG-COMPANY | Q-02/03 | Owner đơn hay membership/cardinality, hồ sơ và workflow duyệt; chọn một phương án mapping trước P03-02. |
| DG-JOB | Q-02/03 | Field/giới hạn/lương nullable, workflow/sửa/đóng/legacy; danh mục nào bắt buộc cho writer. |
| DG-CATALOG | Q-03 | Unique hoa/thường/dấu, xóa khi tham chiếu, mapping/backfill và scope category/skill/link được chọn. |
| DG-PROFILE | Q-03 | Field/bắt buộc/completeness, đồng bộ tên và saved unavailable không lộ tin private. |
| DG-CV | Q-04/09 | Format/size/count, SDK/parser validation nếu cần, private storage, immutable/default/delete/retention. |
| DG-APPLICATION | Q-04/05 | Điều kiện nộp/nộp lại/rút/state/NTD access, race tin đóng, snapshot chuyên môn và consent false khi chưa mở AI. |
| DG-AI | Q-07/09; AI_DESIGN mục 12 | Result V2/evidence/JD snapshot/version/rubric/asOf, consent, trigger, quota/retry/UNKNOWN, lịch sử và enabled/config rules tối thiểu. |
| DG-LLM | Q-07 | Một provider/model/HTTP protocol được duyệt, secrets, dữ liệu gửi/retention, structured output, timeout/billing semantics; chọn trước mapping, chưa cần gọi thật. |
| DG-CV-AI | Q-04/07/09 | Parser/provider scope thực đọc được, rubric chuyên môn, bộ nhãn/threshold/chi phí và quyền chạy eval thật. |
| DG-RECOMMEND | Q-07 | Alias/version, thuật toán và phạm vi rank/page, skill thiếu/trống/score NULL; không gọi GET model có phí. |
| DG-CHAT | Q-07/09 | Intent/unsupported filters, candidate/guest, consent/history/context/limits, xóa khi processing và đánh giá model thật. |
| DG-RELEASE | Q-09/10 | Môi trường local/public, browser/viewport/tải, privacy/backup/restore, tiêu chí và dữ liệu nghiệm thu. |
| DG-CI | NFR-11; tùy chọn | Chỉ là điều kiện nếu chọn CI; runner/Docker/secrets/check hiện hữu, không coverage/ngưỡng tự đặt. |
| DG-INTERVIEW | Q-05/06 | Liên kết đơn, timezone/duration/trùng/quá khứ, response/cancel race, thông báo thật có trong scope hay không. |
| DG-REPORT | Q-08 | Nguồn/đối tượng/contract intake vi phạm và chế tài; cập nhật API_CONTRACT được duyệt trước endpoint mới. |
| DG-STATS | Q-08/09 | Công thức/kỳ/mẫu số/nguồn metrics, format/encoding/cột/PII/khối lượng export, không chọn format ngầm. |
| DG-OAUTH | Q-01 | Provider-subject/linking/email/role/callback/state, credential/OAuth-only/password_hash NN; cập nhật DATABASE/API trước thêm schema chưa có trong danh sách bảng. |
| DG-AI-ADV | Q-07/09 | Phạm vi screening chat, comparisonKey/nguồn, config precedence và chỉ số có phép đo; không tự thêm review record/billing/OCR. |

Dependency có “nếu được chọn” là nhánh tùy scope: CP-CAT chỉ chặn P04 khi danh mục tương ứng bắt buộc; DG-CI chỉ chọn P11-07 nếu scope có CI. Không tự đánh dấu task nâng cao DONE để vượt checkpoint. Nếu quyết định mới làm task vượt một luồng nhỏ hoặc quá nhiều file, phải tách lại trước code và cập nhật dependency; không giấu scope phát sinh trong một task cũ.

## File dự kiến và phạm vi kiểm chứng

Các alias là đường dẫn tương đối từ gốc repository. Root package mới chỉ là dự kiến theo nghiệp vụ trong monolith; nếu source khi triển khai có thành phần tương đương phải dùng lại, không tạo layer/interface hoặc di chuyển code chỉ để khớp tên ở đây. Mỗi task dự kiến tối đa khoảng 5 file; file conditional chỉ thuộc phương án được chọn, không tạo cả hai.

| Alias | Đường dẫn |
| --- | --- |
| D | docs |
| F / FT | Frontend/src / Frontend/tests |
| AU / J | Backend/src/main/java/com/jobconnect/auth / Backend/src/main/java/com/jobconnect/jobs |
| AD / CA / CV | Backend/src/main/java/com/jobconnect/admin / candidate / cv (ba package riêng dưới com/jobconnect, mới dự kiến) |
| AP / AI | Backend/src/main/java/com/jobconnect/applications / Backend/src/main/java/com/jobconnect/ai (mới dự kiến) |
| CT / IV / RP | Backend/src/main/java/com/jobconnect/catalog / interviews / reports (ba package riêng dưới com/jobconnect, mới dự kiến) |
| BT | Backend/tests/java/com/jobconnect |
| M | Backend/src/main/resources/db/migration |

“Tạo dự kiến” là file chưa có tại lúc lập danh sách; “Sửa sau …” là file sẽ do task trước tạo, không tạo file thứ hai. Vnext là placeholder: chọn số Flyway thực tế khi triển khai/ghép nhánh, không giữ chỗ version và không sửa V1/V2. Không có file liệt kê bên dưới nào được tạo/sửa bởi yêu cầu hiện tại ngoài TASKS.md.

**Điều kiện chung cho AC:** áp dụng G0 của ROADMAP, giữ quyền/validation/error và dữ liệu; không báo thành công nếu chưa commit; task migration test DB mới/upgrade với dữ liệu cũ. Mỗi task có kịch bản riêng dưới Test Cases; kết quả kỳ vọng theo AC/contract đã duyệt, đặc biệt nhánh 401/403/404/409/quota/UNKNOWN. Lỗi an toàn không được bỏ qua để đạt chỉ số trung bình. Sau 2–3 task đã review trong một phase cần chạy lại checks liên quan và rà scope chung trước tiếp tục; checkpoint cuối phase còn yêu cầu AC đầu-cuối của ROADMAP.

| Phạm vi task | Kiểm chứng khi được phép triển khai |
| --- | --- |
| Backend | Unit/API/schema test tương ứng tại BT; mẫu lệnh từ Backend: mvn -Dtest=<ClassTest> test sau khi class đã có; mvn test/package cho hồi quy phù hợp. JDK 21/Maven/Docker/Testcontainers theo repo. |
| Frontend | Từ Frontend: npm test và npm run build theo phạm vi; FT/*.mjs kiểm tra logic/schema/fetch mock bằng Node Test Runner, không tự chứng minh DOM/browser. Case thao tác/focus/layout phải thử browser thật hoặc automation được duyệt riêng. |
| FE+BE / nghiệm thu | API/browser thật trên môi trường dependency đã cố định, fixture tổng hợp có phép; chỉ bật eval/provider thật khi dữ liệu/chi phí được cho phép. Không dùng database hiện tại làm fixture. |
| P00 kiểm chứng | Đọc source/chạy checks hiện hữu trong lần làm việc được cho phép, ghi bằng chứng; không viết test mirror hoặc rebuild tính năng đã có. |

Không cài dependency hoặc framework test theo tài liệu này. Không bịa script lint/coverage/browser; repo hiện có npm test/build và Maven tests. Eval thật opt-in không phải cách bỏ/skip test cũ. File/fixture giả chỉ ở test, không vào response sản phẩm.

## Chỉ mục và checkpoint

Checkpoint CP là gate nghiệm thu, không phải task đã DONE. Nó chỉ đạt khi mọi task cần cho scope được chọn đã DONE/review và AC phase/G0 đạt. Các task ngoài phạm vi vẫn TODO và được ghi rõ, không được tính là đã triển khai. M-BASIC = CP-P06 với toàn bộ dependency; M-AI cần CP-P08 và CP-P10 (đã bao hàm CP-P07/CP-P09); bàn giao theo CP-P11.

| Nhóm theo thứ tự dependency | Số task | Checkpoint |
| --- | --- | --- |
| P00 — Kiểm chứng baseline (không triển khai lại chức năng) | 3 | CP-P00 |
| P01 — Phục hồi và bảo vệ tài khoản | 11 | CP-P01 |
| P02 — Admin, phiên và audit tối thiểu | 12 | CP-P02 |
| A02 — Danh mục, nhánh có thể cần trước P04 | 7 | CP-CAT |
| P03 — Công ty và kiểm duyệt | 9 | CP-P03 |
| P04 — Vòng đời tin tuyển dụng | 11 | CP-P04 |
| P05 — Hồ sơ, CV và việc đã lưu | 16 | CP-P05 |
| P06 — Ứng tuyển thủ công / M-BASIC | 11 | CP-P06 |
| P09 — Gợi ý kỹ năng, độc lập pipeline CV | 4 | CP-P09 |
| P07 — Nền tác vụ và contract AI, provider test giả lập | 18 | CP-P07 |
| P08 — Phân tích CV thật / nhiều CV | 8 | CP-P08 |
| P10 — Chatbot tìm việc / lịch sử | 9 | CP-P10 |
| P11 — Kiểm chứng và bàn giao | 7 | CP-P11 |
| A01 — Lịch phỏng vấn (nâng cao nếu chưa chọn vào MVP) | 7 | CP-A01 |
| A02 — Báo cáo vi phạm (nhánh sau) | 6 | CP-A02 |
| A03 — Dashboard / thống kê / xuất file | 7 | CP-A03 |
| A04 — Google OAuth | 4 | CP-A04 |
| A05 — Chat sàng lọc / quản trị AI đầy đủ | 4 | CP-A05 |

## P00 — Kiểm chứng baseline (không triển khai lại chức năng)

### P00-01 — Kiểm chứng frontend baseline

- **Mô tả:** Chạy kiểm tra hiện hữu và smoke browser trong môi trường riêng; không viết lại tính năng đã có.
- **Yêu cầu nghiệp vụ:** AUTH-01, AUTH-02, AUTH-03, AUTH-04, AUTH-05, PUB-01, CAND-01, CAND-02, CAND-03.
- **Phạm vi:** Frontend.
- **Dependency:** Không.
- **File dự kiến tạo/sửa:** Đọc: `F/auth-api.js`; Đọc: `F/jobs-api.js`; Đọc: `FT/*.test.mjs`.
- **Acceptance Criteria:** Có bằng chứng route/session/search/dialog/bookmark; phân biệt lỗi với dữ liệu rỗng.
- **Test Cases:** Login–reload–bookmark–logout; catalog rỗng; lỗi mạng không báo logout/thành công giả.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P00-02 — Kiểm chứng backend và schema baseline

- **Mô tả:** Xác nhận 13 method/path, sáu bảng và kết quả test hiện có; chỉ dùng DB thử nghiệm.
- **Yêu cầu nghiệp vụ:** NFR-01, NFR-02, NFR-04, NFR-11.
- **Phạm vi:** Backend.
- **Dependency:** Không.
- **File dự kiến tạo/sửa:** Đọc: `BT/auth/RegistrationApiTest.java`; Đọc: `BT/jobs/HomeApiTest.java`; Đọc: `M/V1__create_registration_tables.sql`; Đọc: `M/V2__create_job_catalog.sql`.
- **Acceptance Criteria:** Ghi rõ test đã/chưa chạy; không sửa V1/V2 hoặc dữ liệu sản phẩm.
- **Test Cases:** CSRF/token một lần; saved lặp; public/expired; DB trống trả 0/[] thật.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P00-03 — Chốt phạm vi và ma trận quyết định trước code

- **Mô tả:** Ghi nhận quyết định được người có thẩm quyền xác nhận; không tự điền các chính sách còn mở.
- **Yêu cầu nghiệp vụ:** Q-01…Q-10; ROADMAP P00.
- **Phạm vi:** Frontend + Backend.
- **Dependency:** `P00-01`, `P00-02`.
- **File dự kiến tạo/sửa:** Sửa: `D/SPEC.md`; Sửa: `D/ROADMAP.md`; Sửa: `D/API_CONTRACT.md`.
- **Acceptance Criteria:** M-BASIC/M-AI rõ phạm vi; gate chưa chốt gắn đúng task; không nâng demo thành IMPLEMENTED.
- **Test Cases:** Đối chiếu đủ 43 chức năng; API cũ không đổi; câu hỏi provider không chặn công việc auth độc lập.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

**Checkpoint `CP-P00` — chưa thực hiện:** các task được chọn trong nhóm (P00-01, P00-02, P00-03) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P01 — Phục hồi và bảo vệ tài khoản

### P01-01 — Tạo dữ liệu token reset riêng

- **Mô tả:** Thêm schema/entity/repository token hash, expiry và usedAt; chưa mở endpoint.
- **Yêu cầu nghiệp vụ:** AUTH-09; DATABASE password_reset_tokens.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P00`, `DG-AUTH`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__password_reset_tokens.sql`; Tạo dự kiến: `AU/entity/PasswordResetToken.java`; Tạo dự kiến: `AU/repository/PasswordResetTokenRepository.java`; Tạo dự kiến: `BT/auth/PasswordResetTokenTest.java`.
- **Acceptance Criteria:** FK/unique đúng và giữ dữ liệu V1/V2; token reset không được handler verify chấp nhận.
- **Test Cases:** DB mới/nâng cấp; hash trùng; token khác mục đích; khóa dùng đồng thời.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P01-02 — API đổi mật khẩu đã xác thực

- **Mô tả:** Xác minh mật khẩu cũ, lưu hash mới và thực thi policy phiên DG-AUTH.
- **Yêu cầu nghiệp vụ:** AUTH-06; AUTH-P01.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P00`, `DG-AUTH`.
- **File dự kiến tạo/sửa:** Sửa: `AU/controller/LoginController.java`; Tạo dự kiến: `AU/service/PasswordChangeService.java`; Tạo dự kiến: `AU/dto/PasswordChangeRequest.java`; Tạo dự kiến: `BT/auth/PasswordChangeApiTest.java`.
- **Acceptance Criteria:** Chỉ chính user đổi được; không trim password; không trả/log credentials.
- **Test Cases:** Mật khẩu cũ sai; mới 6/1024 ký tự và chỉ trắng; thiếu CSRF; phiên khác theo policy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P01-03 — Giao diện đổi mật khẩu độc lập trang hồ sơ

- **Mô tả:** Thêm form và đường truy cập cho user đã login, không đợi P05.
- **Yêu cầu nghiệp vụ:** AUTH-06.
- **Phạm vi:** Frontend.
- **Dependency:** `P01-02`.
- **File dự kiến tạo/sửa:** Sửa: `F/auth-api.js`; Tạo dự kiến: `F/components/PasswordChangeForm.jsx`; Tạo dự kiến: `F/app/tai-khoan/bao-mat/page.jsx`; Tạo dự kiến: `FT/password-change.test.mjs`; Sửa: `F/components/LoginSession.jsx`.
- **Acceptance Criteria:** Validate trước gửi; chỉ báo thành công sau API; xóa dữ liệu nhạy cảm khỏi form sau xử lý.
- **Test Cases:** Sai password cũ; 401/403; response sai schema; không tự retry POST.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P01-04 — API gửi lại email xác thực

- **Mô tả:** Dùng lại token/mail hiện có theo policy token cũ/mới; response trung tính.
- **Yêu cầu nghiệp vụ:** AUTH-08; AUTH-P02.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P00`, `DG-AUTH`.
- **File dự kiến tạo/sửa:** Sửa: `AU/controller/RegistrationController.java`; Sửa: `AU/service/RegistrationService.java`; Sửa: `AU/service/VerificationMailService.java`; Tạo dự kiến: `AU/dto/EmailActionRequest.java`; Tạo dự kiến: `BT/auth/ResendVerificationTest.java`.
- **Acceptance Criteria:** Không tạo user trùng; không tiết lộ account ACTIVE/không có qua response thông thường.
- **Test Cases:** Pending/hết hạn; ACTIVE/email lạ; hai resend; SMTP lỗi; token cũ theo DG-AUTH.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P01-05 — Giao diện gửi lại liên kết

- **Mô tả:** Hiển thị yêu cầu resend tại ngữ cảnh phù hợp, giữ verify POST hiện tại.
- **Yêu cầu nghiệp vụ:** AUTH-08.
- **Phạm vi:** Frontend.
- **Dependency:** `P01-04`.
- **File dự kiến tạo/sửa:** Sửa: `F/auth-api.js`; Sửa: `F/components/EmailVerification.jsx`; Tạo dự kiến: `F/components/ResendVerificationForm.jsx`; Tạo dự kiến: `FT/resend-verification.test.mjs`.
- **Acceptance Criteria:** Thông báo tiếp nhận khác giao thư; có tải/lỗi/quota, không tự login.
- **Test Cases:** Link hết hạn; email không hợp lệ; 429/503; response sai schema.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P01-06 — API yêu cầu khôi phục mật khẩu

- **Mô tả:** Tạo token reset riêng và gửi link theo DG-AUTH; dùng lại EmailActionRequest.
- **Yêu cầu nghiệp vụ:** AUTH-09; AUTH-P03.
- **Phạm vi:** Backend.
- **Dependency:** `P01-01`, `P01-04`.
- **File dự kiến tạo/sửa:** Sửa: `AU/controller/RegistrationController.java`; Tạo dự kiến: `AU/service/PasswordResetService.java`; Sửa: `AU/service/VerificationMailService.java`; Tạo dự kiến: `BT/auth/ForgotPasswordTest.java`.
- **Acceptance Criteria:** Phản hồi chống dò tài khoản; token/password không nằm trong response/log.
- **Test Cases:** Email ACTIVE/lạ/pending theo policy; SMTP lỗi; yêu cầu liên tiếp; thiếu CSRF.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P01-07 — API dùng token đặt lại mật khẩu

- **Mô tả:** Kiểm tra token mục đích/expiry/used trong transaction rồi đổi hash và policy phiên.
- **Yêu cầu nghiệp vụ:** AUTH-09; AUTH-P04.
- **Phạm vi:** Backend.
- **Dependency:** `P01-06`.
- **File dự kiến tạo/sửa:** Sửa: `AU/controller/RegistrationController.java`; Sửa sau P01-06: `AU/service/PasswordResetService.java`; Tạo dự kiến: `AU/dto/PasswordResetRequest.java`; Tạo dự kiến: `BT/auth/ResetPasswordTest.java`.
- **Acceptance Criteria:** Token chỉ dùng một lần; không tự login; không chấp nhận token kích hoạt.
- **Test Cases:** Sai/hết hạn/dùng lại; hai reset đồng thời; password sai miền; verify token bị từ chối.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P01-08 — Giao diện yêu cầu quên mật khẩu

- **Mô tả:** Nhập email/gửi yêu cầu và thông báo trung tính, không coi là đã đặt lại mật khẩu.
- **Yêu cầu nghiệp vụ:** AUTH-09.
- **Phạm vi:** Frontend.
- **Dependency:** `P01-06`.
- **File dự kiến tạo/sửa:** Sửa: `F/auth-api.js`; Tạo dự kiến: `F/components/ForgotPasswordForm.jsx`; Tạo dự kiến: `F/app/quen-mat-khau/page.jsx`; Tạo dự kiến: `FT/forgot-password.test.mjs`.
- **Acceptance Criteria:** Validate trước gửi; không dò account; không tự retry gửi mail.
- **Test Cases:** Email sai; 429/503; response schema sai; không tự login.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P01-09 — Giới hạn lạm dụng API tài khoản

- **Mô tả:** Áp dụng ngưỡng/phạm vi đã duyệt bằng trạng thái chung phù hợp stack, không đổi session namespace.
- **Yêu cầu nghiệp vụ:** NFR-05; Q-01/Q-09.
- **Phạm vi:** Backend.
- **Dependency:** `P01-04`, `P01-06`, `DG-AUTH`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AU/service/AuthRateLimitService.java`; Sửa: `AU/config/SecurityConfiguration.java`; Sửa: `AU/controller/RegistrationController.java`; Sửa: `AU/controller/LoginController.java`; Tạo dự kiến: `BT/auth/AuthRateLimitTest.java`.
- **Acceptance Criteria:** Admission nguyên tử, lỗi đúng policy; hết hạn mức không khóa vĩnh viễn tài khoản.
- **Test Cases:** Nhiều request đồng thời; hết cửa sổ; IP/user theo policy; hạ tầng limit lỗi không bỏ qua bảo vệ.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P01-10 — Kiểm chứng biên SMTP và commit

- **Mô tả:** Kiểm thử fault injection và ghi cách phục hồi DG-AUTH, không tự thêm outbox khi chưa duyệt.
- **Yêu cầu nghiệp vụ:** AUTH-01, AUTH-08, AUTH-09; NFR-10.
- **Phạm vi:** Backend.
- **Dependency:** `P01-07`, `P01-09`, `DG-AUTH`.
- **File dự kiến tạo/sửa:** Sửa: `BT/auth/RegistrationApiTest.java`; Tạo dự kiến: `BT/auth/PasswordRecoveryFailureTest.java`; Sửa: `Backend/README.md`.
- **Acceptance Criteria:** SMTP lỗi/commit lỗi có kết quả và đường phục hồi rõ; không báo email đã giao hay user đã commit giả.
- **Test Cases:** SMTP fail rollback; SMTP nhận rồi commit fail; retry người dùng không tạo user trùng.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P01-11 — Giao diện dùng link đặt lại mật khẩu

- **Mô tả:** Đọc token theo contract, nhập password/confirm và POST reset có CSRF.
- **Yêu cầu nghiệp vụ:** AUTH-09.
- **Phạm vi:** Frontend.
- **Dependency:** `P01-07`, `P01-08`.
- **File dự kiến tạo/sửa:** Sửa: `F/auth-api.js`; Tạo dự kiến: `F/components/ResetPasswordForm.jsx`; Tạo dự kiến: `F/app/dat-lai-mat-khau/page.jsx`; Tạo dự kiến: `FT/reset-password.test.mjs`.
- **Acceptance Criteria:** Chỉ báo lưu sau server; token/password không persist browser storage; không tự login.
- **Test Cases:** Token sai/hết hạn/dùng lại; confirm sai; reload sau xóa token; lỗi không báo success.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P01` — chưa thực hiện:** các task được chọn trong nhóm (P01-01, P01-02, P01-03, P01-04, P01-05, P01-06, P01-07, P01-08, P01-09, P01-10, P01-11) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P02 — Admin, phiên và audit tối thiểu

### P02-01 — Mở rộng dữ liệu role và khóa tài khoản

- **Mô tả:** Thêm ADMIN và lock metadata theo policy, chưa tạo tài khoản admin.
- **Yêu cầu nghiệp vụ:** ADM-01, ADM-08; DATABASE app_users.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P00`, `DG-ADMIN`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__admin_account_fields.sql`; Sửa: `AU/entity/AccountType.java`; Sửa: `AU/entity/UserAccount.java`; Tạo dự kiến: `BT/auth/AccountUpgradeTest.java`.
- **Acceptance Criteria:** Giữ role/status cũ và mọi ID; khóa không biến ACTIVE thành pending; client chưa sẵn sàng thì chưa cấp role mới.
- **Test Cases:** Nâng cấp V1/V2; đọc user cũ; constraint role; không seed mật khẩu demo.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-02 — Kiểm tra lại phiên khi user bị khóa/đổi role

- **Mô tả:** Áp dụng policy phiên đã duyệt cho request đang hoạt động, không chỉ thêm cột DB.
- **Yêu cầu nghiệp vụ:** ADM-01; Q-01/Q-02.
- **Phạm vi:** Backend.
- **Dependency:** `P02-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AU/config/AccountSessionFilter.java`; Sửa: `AU/config/SecurityConfiguration.java`; Sửa: `AU/service/LoginService.java`; Tạo dự kiến: `BT/auth/AccountSessionPolicyTest.java`.
- **Acceptance Criteria:** Phiên quyền cũ không vượt lock/role mới; auth thường và CSRF giữ hành vi.
- **Test Cases:** Khóa khi đang login; đổi role; user bị mất; logout/CSRF và candidate/employer hồi quy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-03 — Frontend hiểu role admin thật

- **Mô tả:** Thêm lựa chọn/parse admin theo contract; không sửa public registration nhận admin.
- **Yêu cầu nghiệp vụ:** ADM-08; AUTH-03/AUTH-04.
- **Phạm vi:** Frontend.
- **Dependency:** `P02-01`.
- **File dự kiến tạo/sửa:** Sửa: `F/login.js`; Sửa: `F/auth-api.js`; Sửa: `F/components/LoginForm.jsx`; Sửa: `FT/login.test.mjs`; Sửa: `FT/auth-api.test.mjs`.
- **Acceptance Criteria:** Login/me đọc đúng role; credential flow hai role cũ giữ nguyên.
- **Test Cases:** Response admin; role giả; register admin không gửi được; 401/503 không bị coi chung logout.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-05 — Tạo dữ liệu audit tối thiểu

- **Mô tả:** Tạo actor/action/target/detail tối thiểu theo scope được duyệt.
- **Yêu cầu nghiệp vụ:** ADM-07; DATABASE audit_logs.
- **Phạm vi:** Backend.
- **Dependency:** `P02-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__audit_logs.sql`; Tạo dự kiến: `AD/entity/AuditLog.java`; Tạo dự kiến: `AD/repository/AuditLogRepository.java`; Tạo dự kiến: `BT/admin/AuditStorageTest.java`.
- **Acceptance Criteria:** Không raw CV/chat/password/token; FK actor nullable cho hệ thống theo policy.
- **Test Cases:** Nâng cấp giữ user; actor không có; detail sai/nhạy cảm bị validator xử lý.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-06 — Dịch vụ ghi audit đã lọc nội dung

- **Mô tả:** Ghi hoạt động quản trị nội bộ; xử lý lỗi audit theo DG-ADMIN.
- **Yêu cầu nghiệp vụ:** ADM-01, ADM-07.
- **Phạm vi:** Backend.
- **Dependency:** `P02-05`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/service/AuditService.java`; Tạo dự kiến: `BT/admin/AuditServiceTest.java`.
- **Acceptance Criteria:** Actor lấy từ backend; audit không là API cho client tự ghi chứng cứ; lỗi không bị nuốt.
- **Test Cases:** Actor hệ thống/user; loại secrets; ghi DB lỗi theo policy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-04 — Cấp admin đầu tiên bằng quy trình vận hành

- **Mô tả:** Lối vận hành opt-in đã duyệt, không endpoint công khai hoặc secret mặc định.
- **Yêu cầu nghiệp vụ:** ADM-08.
- **Phạm vi:** Backend.
- **Dependency:** `P02-02`, `P02-03`, `P02-06`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AU/AdminBootstrapCommand.java`; Tạo dự kiến: `AU/service/AdminBootstrapService.java`; Tạo dự kiến: `BT/auth/AdminBootstrapTest.java`; Sửa: `Backend/README.md`.
- **Acceptance Criteria:** Cấp lặp an toàn; không có credentials trong log/argv/frontend; không tự tạo admin khi startup thường.
- **Test Cases:** Thiếu secret; chạy lặp; người vận hành không đủ điều kiện; app khởi động bình thường không seed.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-07 — API danh sách người dùng quản trị

- **Mô tả:** Danh sách có page/filter allowlist và dữ liệu công khai cho admin.
- **Yêu cầu nghiệp vụ:** ADM-01; ADM-P01.
- **Phạm vi:** Backend.
- **Dependency:** `P02-04`, `P02-06`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminUserController.java`; Tạo dự kiến: `AD/service/AdminUserService.java`; Tạo dự kiến: `AD/dto/AdminUserResponse.java`; Tạo dự kiến: `BT/admin/AdminUserReadTest.java`.
- **Acceptance Criteria:** Chỉ ADMIN; không password/token; tổng và sort đúng filter.
- **Test Cases:** Candidate/employer/khách; filter role/status/locked; page rỗng; query sai.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-08 — API khóa và mở khóa tài khoản

- **Mô tả:** Áp dụng expected-state/khóa dòng và bảo vệ admin cuối theo policy.
- **Yêu cầu nghiệp vụ:** ADM-01; ADM-P02.
- **Phạm vi:** Backend.
- **Dependency:** `P02-07`.
- **File dự kiến tạo/sửa:** Sửa sau P02-07: `AD/controller/AdminUserController.java`; Sửa sau P02-07: `AD/service/AdminUserService.java`; Tạo dự kiến: `AD/dto/AdminUserChangeRequest.java`; Tạo dự kiến: `BT/admin/AdminUserLockTest.java`.
- **Acceptance Criteria:** Thay đổi có audit và hiệu lực phiên; không version giả cho app_users.
- **Test Cases:** Expected state cũ; tự khóa/admin cuối; hai admin cạnh tranh; sai quyền.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-09 — API đổi vai trò được kiểm soát

- **Mô tả:** Thêm nhánh đổi role với giới hạn và tác động dữ liệu theo DG-ADMIN.
- **Yêu cầu nghiệp vụ:** ADM-01; ADM-P02.
- **Phạm vi:** Backend.
- **Dependency:** `P02-08`.
- **File dự kiến tạo/sửa:** Sửa sau P02-07: `AD/service/AdminUserService.java`; Sửa sau P02-08: `AD/dto/AdminUserChangeRequest.java`; Tạo dự kiến: `BT/admin/AdminUserRoleTest.java`.
- **Acceptance Criteria:** Không tự xóa công ty/đơn khi đổi role; policy admin cuối và phiên được thực thi.
- **Test Cases:** Nâng/hạ quyền; role không hợp lệ; lock đồng thời; audit đúng actor.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P02-10 — Giao diện quản lý user admin

- **Mô tả:** Client/schema, admin proxy và UI list/lock/role; không dựa vào ẩn nút làm quyền.
- **Yêu cầu nghiệp vụ:** ADM-01.
- **Phạm vi:** Frontend.
- **Dependency:** `P02-09`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/admin-api.js`; Tạo dự kiến: `F/components/AdminUsers.jsx`; Tạo dự kiến: `F/app/admin/nguoi-dung/page.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/admin-users.test.mjs`.
- **Acceptance Criteria:** Payload expected đúng và refresh sau thành công; đủ trạng thái rỗng/lỗi/403.
- **Test Cases:** Stale 409; gọi quyền sai; role mới parse đúng; đổi user không giữ data admin.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P02-11 — API đọc nhật ký quản trị

- **Mô tả:** Đọc audit đã lọc theo page/actor/target/thời gian được phép.
- **Yêu cầu nghiệp vụ:** ADM-07; ADM-P15.
- **Phạm vi:** Backend.
- **Dependency:** `P02-06`, `P02-07`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminAuditController.java`; Sửa sau P02-06: `AD/service/AuditService.java`; Tạo dự kiến: `AD/dto/AuditResponse.java`; Tạo dự kiến: `BT/admin/AuditReadTest.java`.
- **Acceptance Criteria:** Sort/time-range/tổng đúng; không trả secrets/detail ngoài scope.
- **Test Cases:** User thường; thời gian sai; không có log; detail an toàn.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P02-12 — Giao diện nhật ký tối thiểu

- **Mô tả:** Hiển thị log backend có phân trang, không dùng state 30 dòng demo làm retention.
- **Yêu cầu nghiệp vụ:** ADM-07.
- **Phạm vi:** Frontend.
- **Dependency:** `P02-10`, `P02-11`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Tạo dự kiến: `F/components/AdminAuditLog.jsx`; Tạo dự kiến: `F/app/admin/nhat-ky/page.jsx`; Tạo dự kiến: `FT/admin-audit.test.mjs`.
- **Acceptance Criteria:** Actor/time/action đọc được; lỗi khác rỗng; không thêm chức năng xóa log.
- **Test Cases:** Nhiều trang; API lỗi; ngoài quyền; payload chứa text được render an toàn.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P02` — chưa thực hiện:** các task được chọn trong nhóm (P02-01, P02-02, P02-03, P02-04, P02-05, P02-06, P02-07, P02-08, P02-09, P02-10, P02-11, P02-12) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## A02 — Danh mục, nhánh có thể cần trước P04

Nâng cao, đặt sớm vì DG-JOB có thể xác nhận danh mục bắt buộc cho tin. Chỉ chọn task cần thiết; không tự đưa toàn A02 vào MVP. Tiếp nhận báo cáo nằm ở nhóm A02 phía sau.

### A02-01 — Dữ liệu ngành nghề và liên kết tin tùy scope

- **Mô tả:** Tạo danh mục; category_id chỉ bổ sung khi scope đã duyệt, không seed bốn shortcut home.
- **Yêu cầu nghiệp vụ:** ADM-05; Q-03.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P02`, `DG-CATALOG`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__job_categories.sql`; Tạo dự kiến: `CT/entity/JobCategory.java`; Tạo dự kiến: `CT/repository/JobCategoryRepository.java`; Sửa: `J/entity/JobPosting.java`; Tạo dự kiến: `BT/catalog/CategoryStorageTest.java`.
- **Acceptance Criteria:** Unique/collation theo policy; FK không cascade; Job API cũ vẫn đọc được.
- **Test Cases:** Tên khác dấu/case; category đang dùng; upgrade giữ skills/jobs.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-02 — Dữ liệu danh mục kỹ năng

- **Mô tả:** Tạo skills riêng, chưa thay job_skills.
- **Yêu cầu nghiệp vụ:** ADM-05.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P02`, `DG-CATALOG`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__skills_catalog.sql`; Tạo dự kiến: `CT/entity/Skill.java`; Tạo dự kiến: `CT/repository/SkillRepository.java`; Tạo dự kiến: `BT/catalog/SkillStorageTest.java`.
- **Acceptance Criteria:** Giữ độ dài/unique được duyệt và không gộp Java/java tự ý.
- **Test Cases:** Trùng theo collation; tên rỗng; dữ liệu cũ không đổi.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-03 — API quản lý ngành nghề

- **Mô tả:** List/tạo/xóa ngành nghề với DTO riêng, role và lỗi theo contract.
- **Yêu cầu nghiệp vụ:** ADM-05; ADM-P09…11.
- **Phạm vi:** Backend.
- **Dependency:** `A02-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CT/controller/AdminCategoryController.java`; Tạo dự kiến: `CT/service/CategoryService.java`; Tạo dự kiến: `CT/dto/CategoryResponse.java`; Tạo dự kiến: `BT/catalog/CategoryApiTest.java`; Tạo dự kiến: `CT/dto/CategoryRequest.java`.
- **Acceptance Criteria:** Chỉ admin; page/unique đúng; đang tham chiếu trả conflict.
- **Test Cases:** Role sai; duplicate; xóa đang dùng; page rỗng/query sai.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-04 — API quản lý kỹ năng

- **Mô tả:** CRUD tối thiểu cho skill, không xóa chuỗi đang nằm trong tin cũ.
- **Yêu cầu nghiệp vụ:** ADM-05; ADM-P12…14.
- **Phạm vi:** Backend.
- **Dependency:** `A02-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CT/controller/AdminSkillController.java`; Tạo dự kiến: `CT/service/SkillService.java`; Tạo dự kiến: `CT/dto/SkillResponse.java`; Tạo dự kiến: `BT/catalog/SkillApiTest.java`; Tạo dự kiến: `CT/dto/SkillRequest.java`.
- **Acceptance Criteria:** Role/unique/reference đúng, response ID mới theo contract.
- **Test Cases:** Tên rỗng/trùng; role sai; skill có FK; empty list.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-05 — Liên kết và backfill kỹ năng bảo toàn dữ liệu

- **Mô tả:** Tạo bridge và mapping có kiểm chứng theo từng job/order; chưa xóa reader cũ.
- **Yêu cầu nghiệp vụ:** ADM-05; DATABASE job_skill_links.
- **Phạm vi:** Backend.
- **Dependency:** `A02-02`, `DG-CATALOG`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__job_skill_links.sql`; Tạo dự kiến: `CT/service/SkillLinkBackfill.java`; Tạo dự kiến: `BT/catalog/SkillLinkBackfillTest.java`.
- **Acceptance Criteria:** Giữ chuỗi gốc/thứ tự/dòng trùng; trường hợp không map được có báo cáo, không đoán.
- **Test Cases:** Java/java; kỹ năng trùng hai vị trí; chạy lại; không sửa job_skills.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-06 — Giao diện danh mục ngành nghề

- **Mô tả:** Form/list/xóa ngành nghề, không sửa kỹ năng hoặc trường khác.
- **Yêu cầu nghiệp vụ:** ADM-05.
- **Phạm vi:** Frontend.
- **Dependency:** `A02-03`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Tạo dự kiến: `F/components/AdminCategories.jsx`; Tạo dự kiến: `F/app/admin/danh-muc/nganh-nghe/page.jsx`; Tạo dự kiến: `FT/admin-categories.test.mjs`.
- **Acceptance Criteria:** Tên/unique/reference theo policy; server thành công mới refresh.
- **Test Cases:** 403; 409; page/rỗng/lỗi; text chứa HTML render an toàn.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-13 — Giao diện danh mục kỹ năng

- **Mô tả:** Quản lý kỹ năng riêng, giữ dữ liệu kỹ năng tin cũ khi xóa không hợp lệ.
- **Yêu cầu nghiệp vụ:** ADM-05.
- **Phạm vi:** Frontend.
- **Dependency:** `A02-04`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Tạo dự kiến: `F/components/AdminSkills.jsx`; Tạo dự kiến: `F/app/admin/danh-muc/ky-nang/page.jsx`; Tạo dự kiến: `FT/admin-skills.test.mjs`.
- **Acceptance Criteria:** Lỗi trùng/đang dùng rõ; không tự merge hoặc xóa job_skills.
- **Test Cases:** Role sai; collation trùng; delete conflict; rỗng/lỗi và text an toàn.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-CAT` — chưa thực hiện:** các task được chọn trong nhóm (A02-01, A02-02, A02-03, A02-04, A02-05, A02-06, A02-13) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt. Category bắt buộc chỉ cần A02-01/A02-03/A02-06; thêm A02-02/A02-04/A02-05/A02-13 khi skill/link tương ứng được chọn. Các task ngoài scope giữ TODO, không chặn writer không cần chúng.

## P03 — Công ty và kiểm duyệt

### P03-01 — Mở rộng hồ sơ công ty hiện có

- **Mô tả:** Thêm field nullable/version, không tạo Company thứ hai.
- **Yêu cầu nghiệp vụ:** EMP-01; DATABASE companies.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P02`, `DG-COMPANY`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__company_profile.sql`; Sửa: `J/entity/Company.java`; Tạo dự kiến: `BT/jobs/CompanyUpgradeTest.java`.
- **Acceptance Criteria:** Record legacy giữ owner/date/status chưa biết; không tự approve hoặc fake timestamp.
- **Test Cases:** Nâng cấp dữ liệu cũ; logo_text NN; name trùng không tự merge.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P03-02 — Mapping dữ liệu sở hữu công ty

- **Mô tả:** Chỉ tạo mapping của phương án cardinality đã chốt ở DG-COMPANY, không làm cả hai.
- **Yêu cầu nghiệp vụ:** EMP-01; DATABASE quan hệ user–company.
- **Phạm vi:** Backend.
- **Dependency:** `P03-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__company_access.sql`; Theo phương án đã duyệt: `J/entity/Company.java (owner đơn) hoặc J/entity/CompanyMembership.java (membership)`; Tạo dự kiến: `J/repository/CompanyMembershipRepository.java (chỉ membership)`; Tạo dự kiến: `BT/jobs/CompanyOwnershipSchemaTest.java`.
- **Acceptance Criteria:** Đúng cardinality/FK/unique được duyệt; legacy không bị gán chủ giả; chỉ một phương án owner/membership.
- **Test Cases:** User FK không có; owner legacy NULL; membership trùng theo policy; upgrade không tự nhận công ty.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P03-06 — Dữ liệu lịch sử quyết định kiểm duyệt

- **Mô tả:** Thêm history XOR company/job, actor/version; parent job đã có từ V2.
- **Yêu cầu nghiệp vụ:** ADM-02, ADM-03.
- **Phạm vi:** Backend.
- **Dependency:** `P03-01`, `P02-06`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__moderation_decisions.sql`; Tạo dự kiến: `AD/entity/ModerationDecision.java`; Tạo dự kiến: `AD/repository/ModerationDecisionRepository.java`; Tạo dự kiến: `BT/admin/ModerationStorageTest.java`.
- **Acceptance Criteria:** Đúng một target; không ghi đè decision cũ hoặc cascade dữ liệu.
- **Test Cases:** Cả hai target/null cả hai; FK sai; upgrade company/job giữ nguyên.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P03-09 — Dịch vụ quyền công ty dùng chung

- **Mô tả:** Kiểm tra actor/công ty theo mapping đã duyệt; dùng cho các writer/read private.
- **Yêu cầu nghiệp vụ:** EMP-01; BR-P01.
- **Phạm vi:** Backend.
- **Dependency:** `P03-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `J/service/CompanyAccessService.java`; Sửa: `J/repository/CompanyRepository.java`; Tạo dự kiến: `BT/jobs/CompanyAccessTest.java`.
- **Acceptance Criteria:** Không nhận quyền từ tên/companyId client; thu hồi mapping có hiệu lực theo policy.
- **Test Cases:** Hai employer; owner NULL; member bị thu hồi; actor sai role.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P03-03 — API tạo và đọc hồ sơ công ty có quyền

- **Mô tả:** Tạo công ty liên kết actor và đọc/list trong phạm vi được phép.
- **Yêu cầu nghiệp vụ:** EMP-01; COM-P01/02, REC-P01.
- **Phạm vi:** Backend.
- **Dependency:** `P03-09`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `J/controller/CompanyController.java`; Tạo dự kiến: `J/service/CompanyManagementService.java`; Tạo dự kiến: `J/dto/CompanyProfileResponse.java`; Tạo dự kiến: `J/dto/CompanyCreateRequest.java`; Tạo dự kiến: `BT/jobs/CompanyCreateReadTest.java`.
- **Acceptance Criteria:** Dữ liệu đủ theo contract, logoText do server tạo; không chiếm công ty theo tên.
- **Test Cases:** Tạo hợp lệ; input sai; tên giống; GET/list ngoài quyền; replay POST không auto retry.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P03-04 — API cập nhật hồ sơ công ty

- **Mô tả:** PATCH phân biệt bỏ field/null và precondition version; xử lý duyệt lại theo policy.
- **Yêu cầu nghiệp vụ:** EMP-01; COM-P03.
- **Phạm vi:** Backend.
- **Dependency:** `P03-03`.
- **File dự kiến tạo/sửa:** Sửa sau P03-03: `J/controller/CompanyController.java`; Sửa sau P03-03: `J/service/CompanyManagementService.java`; Tạo dự kiến: `J/dto/CompanyPatchRequest.java`; Tạo dự kiến: `BT/jobs/CompanyUpdateTest.java`.
- **Acceptance Criteria:** Không ghi đè company khác; version stale không mất update; có audit khi được yêu cầu.
- **Test Cases:** Null/absent; website không hợp lệ; 409; race hai lần sửa.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P03-05 — Giao diện hồ sơ và chọn công ty

- **Mô tả:** Client/schema/proxy, tạo/chọn/sửa công ty không giả định luôn một công ty.
- **Yêu cầu nghiệp vụ:** EMP-01.
- **Phạm vi:** Frontend.
- **Dependency:** `P03-04`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/company-api.js`; Tạo dự kiến: `F/components/CompanyProfile.jsx`; Tạo dự kiến: `F/app/nha-tuyen-dung/cong-ty/page.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/company-profile.test.mjs`.
- **Acceptance Criteria:** Chỉ data thật, version đúng; đủ empty/loading/error/403.
- **Test Cases:** Employer nhiều/không công ty; 409; URL invalid; đổi account không giữ data cũ.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P03-07 — API kiểm duyệt công ty

- **Mô tả:** List hàng chờ và duyệt/từ chối đúng version, state/decision/audit cùng transaction.
- **Yêu cầu nghiệp vụ:** ADM-02; ADM-P03/04.
- **Phạm vi:** Backend.
- **Dependency:** `P03-04`, `P03-06`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminCompanyController.java`; Sửa sau P03-03: `J/service/CompanyManagementService.java`; Tạo dự kiến: `AD/dto/ModerationRequest.java`; Tạo dự kiến: `BT/admin/CompanyModerationTest.java`.
- **Acceptance Criteria:** Chỉ admin; version cũ conflict; không coi legacy NULL là approved.
- **Test Cases:** Hai admin; employer gọi; reject/resubmit theo policy; DB lỗi rollback cả state/decision.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P03-08 — Giao diện kiểm duyệt công ty

- **Mô tả:** Xem hồ sơ và gửi decision có version từ record đang đọc.
- **Yêu cầu nghiệp vụ:** ADM-02.
- **Phạm vi:** Frontend.
- **Dependency:** `P03-05`, `P03-07`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Tạo dự kiến: `F/components/CompanyModeration.jsx`; Tạo dự kiến: `F/app/admin/cong-ty/page.jsx`; Tạo dự kiến: `FT/company-moderation.test.mjs`.
- **Acceptance Criteria:** Chỉ hiển thị trạng thái đã commit; 409 yêu cầu tải lại, không đổi toast giả.
- **Test Cases:** Empty queue; 403; stale; reject lý do theo policy.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P03` — chưa thực hiện:** các task được chọn trong nhóm (P03-01, P03-02, P03-03, P03-04, P03-05, P03-06, P03-07, P03-08, P03-09) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P04 — Vòng đời tin tuyển dụng

### P04-01 — Dữ liệu workflow tin và version

- **Mô tả:** Thêm trạng thái/updatedAt/version; public vẫn dùng published/hạn tuyển.
- **Yêu cầu nghiệp vụ:** EMP-02, EMP-03, ADM-03.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P03`, `DG-JOB`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__job_publication_workflow.sql`; Sửa: `J/entity/JobPosting.java`; Tạo dự kiến: `BT/jobs/JobWorkflowStorageTest.java`.
- **Acceptance Criteria:** Không tự map toàn bộ legacy thành PENDING/APPROVED hoặc xóa tin.
- **Test Cases:** Legacy published; expiry bằng now; migration giữ salary/order/IDs.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P04-02 — API tạo tin nháp đủ dữ liệu

- **Mô tả:** Tạo draft thuộc company có quyền, nhận đủ field DB và danh mục chỉ khi đã chọn.
- **Yêu cầu nghiệp vụ:** EMP-02; JOB-P01.
- **Phạm vi:** Backend.
- **Dependency:** `P04-01`, `CP-CAT` nếu được chọn.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `J/controller/RecruiterJobController.java`; Tạo dự kiến: `J/service/JobManagementService.java`; Tạo dự kiến: `J/dto/JobWriteRequest.java`; Tạo dự kiến: `J/dto/ManagedJobResponse.java`; Tạo dự kiến: `BT/jobs/JobDraftTest.java`.
- **Acceptance Criteria:** Không public khi tạo; không mất skills/lương; giữ nullable/độ dài đã duyệt.
- **Test Cases:** Company ngoài quyền; salary range sai; field thiếu; kỹ năng có thứ tự/trùng.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P04-03 — API đọc danh sách và chi tiết quản lý tin

- **Mô tả:** Đọc cả draft/private trong phạm vi NTD; không dùng public detail để sửa draft.
- **Yêu cầu nghiệp vụ:** EMP-03; REC-P02, JOB-P02.
- **Phạm vi:** Backend.
- **Dependency:** `P04-02`.
- **File dự kiến tạo/sửa:** Sửa sau P04-02: `J/controller/RecruiterJobController.java`; Sửa sau P04-02: `J/service/JobManagementService.java`; Tạo dự kiến: `BT/jobs/RecruiterJobReadTest.java`.
- **Acceptance Criteria:** Page/filter/sort đúng; user khác không xem tin private.
- **Test Cases:** Draft/closed/expired; company filter ngoài quyền; trang rỗng; public API vẫn 404 draft.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P04-04 — API sửa tin có version

- **Mô tả:** PATCH field cho phép, không nhận published/featured/owner tùy ý.
- **Yêu cầu nghiệp vụ:** EMP-03; JOB-P03.
- **Phạm vi:** Backend.
- **Dependency:** `P04-03`.
- **File dự kiến tạo/sửa:** Sửa sau P04-02: `J/controller/RecruiterJobController.java`; Sửa sau P04-02: `J/service/JobManagementService.java`; Tạo dự kiến: `J/dto/JobPatchRequest.java`; Tạo dự kiến: `BT/jobs/JobEditTest.java`.
- **Acceptance Criteria:** Không mất update; sửa đã duyệt theo policy, không public nội dung chưa được phép.
- **Test Cases:** Version stale; absent/null; tin ngoài quyền; sửa skills/salary giữ dữ liệu.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P04-05 — API gửi duyệt tin

- **Mô tả:** Chuyển trạng thái theo workflow khi dữ liệu đủ, không toggle publish.
- **Yêu cầu nghiệp vụ:** EMP-02; JOB-P04.
- **Phạm vi:** Backend.
- **Dependency:** `P04-04`.
- **File dự kiến tạo/sửa:** Sửa sau P04-02: `J/controller/RecruiterJobController.java`; Sửa sau P04-02: `J/service/JobManagementService.java`; Tạo dự kiến: `BT/jobs/JobSubmitTest.java`; Tạo dự kiến: `J/dto/JobActionRequest.java`.
- **Acceptance Criteria:** Submit atomically với version/audit; pending không public.
- **Test Cases:** Submit lặp/stale; draft thiếu trường; công ty chưa đủ điều kiện theo policy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P04-06 — API đóng tin không xóa lịch sử

- **Mô tả:** Dừng tuyển qua state/published, không DELETE tin.
- **Yêu cầu nghiệp vụ:** EMP-03; JOB-P05.
- **Phạm vi:** Backend.
- **Dependency:** `P04-05`.
- **File dự kiến tạo/sửa:** Sửa sau P04-02: `J/controller/RecruiterJobController.java`; Sửa sau P04-02: `J/service/JobManagementService.java`; Tạo dự kiến: `BT/jobs/JobCloseTest.java`.
- **Acceptance Criteria:** Catalog không trả tin đã đóng; thao tác đúng owner/version và giữ record.
- **Test Cases:** Close lặp theo policy; ngoài quyền; expires NULL; đồng thời sửa/đóng.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P04-07 — API kiểm duyệt tin

- **Mô tả:** Admin đọc tin chờ và decision đúng bản; dùng lại ModerationRequest/history.
- **Yêu cầu nghiệp vụ:** ADM-03; ADM-P05/06.
- **Phạm vi:** Backend.
- **Dependency:** `P04-05`, `P03-07`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminJobController.java`; Sửa sau P04-02: `J/service/JobManagementService.java`; Tạo dự kiến: `BT/admin/JobModerationTest.java`.
- **Acceptance Criteria:** State/decision/audit nhất quán; approve không vượt expiry.
- **Test Cases:** Approve/reject cạnh tranh; version cũ; expiry; lỗi DB không public nửa chừng.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P04-08 — Giao diện danh sách tin NTD

- **Mô tả:** Client/schema/proxy và danh sách quản lý, không thay catalog công khai.
- **Yêu cầu nghiệp vụ:** EMP-03.
- **Phạm vi:** Frontend.
- **Dependency:** `P04-03`, `P03-05`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/recruiter-jobs-api.js`; Tạo dự kiến: `F/components/RecruiterJobs.jsx`; Tạo dự kiến: `F/app/nha-tuyen-dung/tin/page.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/recruiter-jobs.test.mjs`.
- **Acceptance Criteria:** Tin private chỉ hiển thị trong scope; filter/page và trạng thái đúng.
- **Test Cases:** Không có công ty; 401/403/404; filter giữ đúng; đổi user xóa cache.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P04-09 — Giao diện soạn và sửa nội dung tin

- **Mô tả:** Form create/edit dùng chung DTO đã duyệt, tách action submit/close sang P04-11.
- **Yêu cầu nghiệp vụ:** EMP-02, EMP-03.
- **Phạm vi:** Frontend.
- **Dependency:** `P04-04`, `P04-08`.
- **File dự kiến tạo/sửa:** Sửa sau P04-08: `F/recruiter-jobs-api.js`; Tạo dự kiến: `F/components/JobEditor.jsx`; Tạo dự kiến: `F/app/nha-tuyen-dung/tin/[id]/page.jsx`; Tạo dự kiến: `FT/job-editor.test.mjs`; Tạo dự kiến: `F/app/nha-tuyen-dung/tin/moi/page.jsx`.
- **Acceptance Criteria:** Giữ đầy đủ nội dung/skills, server success mới cập nhật; 409 không ghi đè.
- **Test Cases:** Salary nullable/range; title limits; stale; thiếu field; không auto retry tạo tin.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P04-10 — Giao diện admin duyệt tin

- **Mô tả:** Queue/detail/decision thật; kiểm tra tin public qua card/detail hiện có.
- **Yêu cầu nghiệp vụ:** ADM-03.
- **Phạm vi:** Frontend.
- **Dependency:** `P04-07`, `P02-10`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Tạo dự kiến: `F/components/JobModeration.jsx`; Tạo dự kiến: `F/app/admin/tin/page.jsx`; Tạo dự kiến: `FT/job-moderation.test.mjs`.
- **Acceptance Criteria:** Decision dùng version đang xem; không đổi UI thành approved khi lỗi.
- **Test Cases:** Empty; reject; 409; approved nhưng hết hạn vẫn không hiện public.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P04-11 — Giao diện gửi duyệt và đóng tin

- **Mô tả:** Actions dùng version hiện tại và phản hồi state thật, không toggle published phía client.
- **Yêu cầu nghiệp vụ:** EMP-02, EMP-03.
- **Phạm vi:** Frontend.
- **Dependency:** `P04-05`, `P04-06`, `P04-09`.
- **File dự kiến tạo/sửa:** Sửa sau P04-08: `F/recruiter-jobs-api.js`; Sửa sau P04-08: `F/components/RecruiterJobs.jsx`; Sửa sau P04-09: `F/components/JobEditor.jsx`; Tạo dự kiến: `FT/job-actions.test.mjs`.
- **Acceptance Criteria:** Chờ duyệt/closed đúng sau server; 409 yêu cầu tải lại; không xóa record.
- **Test Cases:** Submit lỗi; close lặp/stale; quyền sai; tin closed không còn trên catalog.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P04` — chưa thực hiện:** các task được chọn trong nhóm (P04-01, P04-02, P04-03, P04-04, P04-05, P04-06, P04-07, P04-08, P04-09, P04-10, P04-11) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P05 — Hồ sơ, CV và việc đã lưu

### P05-01 — Dữ liệu metadata CV immutable

- **Mô tả:** Metadata status/hash/object key/owner và UK kỹ thuật cho composite FK.
- **Yêu cầu nghiệp vụ:** CAND-06; DATABASE cv_files.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P00`, `DG-CV`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__cv_files.sql`; Tạo dự kiến: `CV/entity/CvFile.java`; Tạo dự kiến: `CV/repository/CvFileRepository.java`; Tạo dự kiến: `BT/cv/CvStorageSchemaTest.java`.
- **Acceptance Criteria:** Giữ kiểu FK user; không lưu binary/raw CV vào SQL; trạng thái/size hợp lệ.
- **Test Cases:** FK sai; owner khác; duplicate object key; hash không unique toàn user.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-02 — Dữ liệu hồ sơ và FK CV mặc định

- **Mô tả:** User PK 1:1, default_cv composite FK cùng owner; CV metadata có trước profile.
- **Yêu cầu nghiệp vụ:** CAND-05, CAND-06.
- **Phạm vi:** Backend.
- **Dependency:** `P05-01`, `DG-PROFILE`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__candidate_profiles.sql`; Tạo dự kiến: `CA/entity/CandidateProfile.java`; Tạo dự kiến: `CA/repository/CandidateProfileRepository.java`; Tạo dự kiến: `BT/candidate/ProfileSchemaTest.java`.
- **Acceptance Criteria:** NULL mặc định được phép; không có vòng FK; không đồng bộ tên auth tự ý.
- **Test Cases:** Default CV người khác; profile trùng user; null/array skills; upgrade users.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-03 — API tạo, đọc và cập nhật hồ sơ

- **Mô tả:** Tối đa một profile, whitelist field/version và completeness theo policy.
- **Yêu cầu nghiệp vụ:** CAND-05; CAND-P01…03.
- **Phạm vi:** Backend.
- **Dependency:** `P05-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CA/controller/CandidateProfileController.java`; Tạo dự kiến: `CA/service/CandidateProfileService.java`; Tạo dự kiến: `CA/dto/CandidateProfileResponse.java`; Tạo dự kiến: `CA/dto/CandidateProfileRequest.java`; Tạo dự kiến: `BT/candidate/ProfileApiTest.java`.
- **Acceptance Criteria:** Owner từ phiên; cấm đổi email/role/defaultCV qua PATCH chung.
- **Test Cases:** GET chưa có; tạo lặp; absent/null; stale; role sai.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P05-04 — Giao diện hồ sơ ứng viên

- **Mô tả:** Client/schema/proxy và form hồ sơ thật, không dùng state demo.
- **Yêu cầu nghiệp vụ:** CAND-05.
- **Phạm vi:** Frontend.
- **Dependency:** `P05-03`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/candidate-api.js`; Tạo dự kiến: `F/components/CandidateProfile.jsx`; Tạo dự kiến: `F/app/ung-vien/ho-so/page.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/candidate-profile.test.mjs`.
- **Acceptance Criteria:** Percent tính từ dữ liệu lưu; 409 không mất input; không đổi fullName auth ngầm.
- **Test Cases:** Skills rỗng/null; lỗi save; 401; đổi user không lộ hồ sơ trước.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P05-05 — Kết nối object storage private

- **Mô tả:** Tái dùng RustFS/S3 đã chọn, config backend/secret env và quyền private.
- **Yêu cầu nghiệp vụ:** CAND-06; NFR-09.
- **Phạm vi:** Backend.
- **Dependency:** `P05-01`, `DG-CV`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CV/service/CvStorageService.java`; Tạo dự kiến: `CV/config/CvStorageConfiguration.java`; Sửa: `Backend/src/main/resources/application.yml`; Sửa: `Backend/pom.xml (chỉ nếu dependency đã được duyệt)`; Tạo dự kiến: `BT/cv/PrivateStorageTest.java`.
- **Acceptance Criteria:** Không key/secret/frontend URL public; read/write/delete chỉ key do server tạo.
- **Test Cases:** Bucket/object đọc trực tiếp bị chặn; storage timeout; secret thiếu không chạy giả.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-06 — Kiểm tra file CV tại trust boundary

- **Mô tả:** Kiểm nội dung/MIME/size/count/name/hash đúng format được duyệt; không suy đã có OCR.
- **Yêu cầu nghiệp vụ:** CAND-06; Q-04.
- **Phạm vi:** Backend.
- **Dependency:** `P05-01`, `DG-CV`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CV/service/CvFileValidator.java`; Tạo dự kiến: `BT/cv/CvFileValidatorTest.java`.
- **Acceptance Criteria:** Reject file không hợp lệ trước READY; tên download an toàn; hash từ bytes thật.
- **Test Cases:** MIME giả; path traversal/header injection; rỗng/quá size; file hỏng/password theo policy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-07 — API upload CV và trạng thái lưu

- **Mô tả:** Nhận một multipart file, ghi metadata/object/READY ngoài transaction dài.
- **Yêu cầu nghiệp vụ:** CAND-06; CV-P02.
- **Phạm vi:** Backend.
- **Dependency:** `P05-02`, `P05-05`, `P05-06`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CV/controller/CvController.java`; Tạo dự kiến: `CV/service/CvService.java`; Tạo dự kiến: `CV/dto/CvResponse.java`; Tạo dự kiến: `BT/cv/CvUploadTest.java`.
- **Acceptance Criteria:** Chỉ owner ACTIVE; 201 chỉ khi object+metadata sẵn sàng; không tự retry upload.
- **Test Cases:** Thiếu CSRF; role sai; DB lỗi sau object; object lỗi; không fake READY.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-08 — API danh sách và metadata CV

- **Mô tả:** List/page/get CV owner, isDefault từ profile, không trả object key.
- **Yêu cầu nghiệp vụ:** CAND-06; CV-P01/03.
- **Phạm vi:** Backend.
- **Dependency:** `P05-07`.
- **File dự kiến tạo/sửa:** Sửa sau P05-07: `CV/controller/CvController.java`; Sửa sau P05-07: `CV/service/CvService.java`; Tạo dự kiến: `BT/cv/CvReadTest.java`.
- **Acceptance Criteria:** Version/status đúng; không expose CV khác hoặc raw extraction.
- **Test Cases:** Cross-user; page; status FAILED/READY; không có file.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P05-09 — API tải CV của owner

- **Mô tả:** Stream attachment sau xác minh owner/READY, lỗi trước stream là ApiError.
- **Yêu cầu nghiệp vụ:** CAND-06; CV-P04.
- **Phạm vi:** Backend.
- **Dependency:** `P05-08`.
- **File dự kiến tạo/sửa:** Sửa sau P05-07: `CV/controller/CvController.java`; Sửa sau P05-07: `CV/service/CvService.java`; Tạo dự kiến: `BT/cv/CvDownloadTest.java`.
- **Acceptance Criteria:** Không public URL; tên/MIME an toàn; stream lỗi không báo JSON 200 thành công giả.
- **Test Cases:** Cross-user; file chưa READY; storage lỗi; filename unicode/header độc hại.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-10 — API chọn CV mặc định

- **Mô tả:** Con trỏ profile/version bảo đảm một default, CV READY cùng owner.
- **Yêu cầu nghiệp vụ:** CAND-06; CV-P05.
- **Phạm vi:** Backend.
- **Dependency:** `P05-03`, `P05-08`.
- **File dự kiến tạo/sửa:** Sửa sau P05-03: `CA/controller/CandidateProfileController.java`; Sửa sau P05-03: `CA/service/CandidateProfileService.java`; Tạo dự kiến: `CA/dto/DefaultCvRequest.java`; Tạo dự kiến: `BT/candidate/DefaultCvTest.java`.
- **Acceptance Criteria:** Hai request không tạo hai default; lỗi version không đổi con trỏ.
- **Test Cases:** CV người khác; FAILED; hai lựa chọn đồng thời; profile chưa có.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-11 — API yêu cầu xóa CV

- **Mô tả:** Kiểm owner/version, default/retention rồi ghi DELETE_PENDING hoặc trạng thái thực.
- **Yêu cầu nghiệp vụ:** CAND-06; CV-P06.
- **Phạm vi:** Backend.
- **Dependency:** `P05-09`, `P05-10`.
- **File dự kiến tạo/sửa:** Sửa sau P05-07: `CV/controller/CvController.java`; Sửa sau P05-07: `CV/service/CvService.java`; Tạo dự kiến: `BT/cv/CvDeleteIntentTest.java`.
- **Acceptance Criteria:** Không xóa object trước kiểm tra tham chiếu; 202 khác hoàn tất xóa.
- **Test Cases:** Default còn CV khác; stale; role sai; delete lặp theo state.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-12 — Đối soát upload/xóa và file mồ côi

- **Mô tả:** Dọn/đối soát có giới hạn, giữ tombstone/trạng thái phù hợp; không phụ thuộc worker AI tương lai.
- **Yêu cầu nghiệp vụ:** CAND-06; NFR-09/NFR-10.
- **Phạm vi:** Backend.
- **Dependency:** `P05-11`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `CV/service/CvReconciler.java`; Sửa sau P05-01: `CV/repository/CvFileRepository.java`; Tạo dự kiến: `BT/cv/CvReconciliationTest.java`.
- **Acceptance Criteria:** Không xóa file còn tham chiếu; storage lỗi retry hữu hạn theo policy; deletedAt là hoàn tất thật.
- **Test Cases:** Object thành công/DB fail; DB thành công/object fail; default đổi khi reconcile; chạy lặp.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P05-13 — Client và giao diện upload CV

- **Mô tả:** Component upload lấy CSRF/cookie, gửi FormData để browser đặt boundary; mount hồ sơ ở P05-14.
- **Yêu cầu nghiệp vụ:** CAND-06.
- **Phạm vi:** Frontend.
- **Dependency:** `P05-07`, `P05-04`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/cv-api.js`; Tạo dự kiến: `F/components/CvUploadForm.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/cv-upload.test.mjs`.
- **Acceptance Criteria:** Không JSON hóa file hoặc báo READY từ timer; xử lý 413/415/503.
- **Test Cases:** File sai; boundary; abort/mất response không tự upload lại; JSON response sai.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P05-14 — Giao diện danh sách/default/download/delete CV

- **Mô tả:** Tích hợp actions CV, Blob download và refresh profile/default sau server.
- **Yêu cầu nghiệp vụ:** CAND-06.
- **Phạm vi:** Frontend.
- **Dependency:** `P05-08`, `P05-09`, `P05-10`, `P05-12`, `P05-13`.
- **File dự kiến tạo/sửa:** Sửa sau P05-13: `F/cv-api.js`; Tạo dự kiến: `F/components/CvManager.jsx`; Sửa sau P05-04: `F/components/CandidateProfile.jsx`; Tạo dự kiến: `FT/cv-manager.test.mjs`.
- **Acceptance Criteria:** Status/delete pending rõ; profile version khác file version; đủ rỗng/lỗi.
- **Test Cases:** Hai tab đổi default; 409; storage fail; cross-user cache; Blob thay JSON.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P05-15 — API card việc đã lưu giữ contract cũ

- **Mô tả:** Bổ sung page card theo bookmark ID-order, unavailable chỉ lộ ID theo policy.
- **Yêu cầu nghiệp vụ:** CAND-04; CAND-P04.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P00`, `DG-PROFILE`.
- **File dự kiến tạo/sửa:** Sửa: `J/controller/JobCatalogController.java`; Sửa: `J/service/JobCatalogService.java`; Tạo dự kiến: `J/dto/SavedJobView.java`; Tạo dự kiến: `BT/jobs/SavedJobsPageTest.java`.
- **Acceptance Criteria:** GET /api/jobs/saved vẫn number[]; không mất bookmark/tiết lộ draft.
- **Test Cases:** Expired/hidden; hai user; nhiều trang; unsave từ API cũ.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P05-16 — Trang việc đã lưu tập trung

- **Mô tả:** Tái dùng card/bookmark, xử lý UNAVAILABLE theo contract.
- **Yêu cầu nghiệp vụ:** CAND-04.
- **Phạm vi:** Frontend.
- **Dependency:** `P05-15`, `P05-04`.
- **File dự kiến tạo/sửa:** Sửa sau P05-04: `F/candidate-api.js`; Tạo dự kiến: `F/components/SavedJobs.jsx`; Tạo dự kiến: `F/app/ung-vien/da-luu/page.jsx`; Tạo dự kiến: `FT/saved-jobs-page.test.mjs`.
- **Acceptance Criteria:** Empty/unavailable/error khác nhau; không N+1 GET detail để làm mất tin đã lưu.
- **Test Cases:** Bỏ lưu; expired 404 khi mở; pagination; logout/đổi user.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P05` — chưa thực hiện:** các task được chọn trong nhóm (P05-01, P05-02, P05-03, P05-04, P05-05, P05-06, P05-07, P05-08, P05-09, P05-10, P05-11, P05-12, P05-13, P05-14, P05-15, P05-16) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P06 — Ứng tuyển thủ công / M-BASIC

### P06-01 — Dữ liệu đơn ứng tuyển và snapshot

- **Mô tả:** Đơn gắn user/job/CV cùng owner, snapshot có version và intent key; consent false/NULL.
- **Yêu cầu nghiệp vụ:** CAND-07, CAND-08; DATABASE applications.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P01`, `CP-P04`, `CP-P05`, `DG-APPLICATION`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__applications.sql`; Tạo dự kiến: `AP/entity/Application.java`; Tạo dự kiến: `AP/repository/ApplicationRepository.java`; Tạo dự kiến: `BT/applications/ApplicationSchemaTest.java`.
- **Acceptance Criteria:** Không unique candidate/job khi chưa được duyệt; FK bảo toàn dữ liệu; không fake consent.
- **Test Cases:** CV khác owner; key trùng; upgrade; không chuyển bookmark thành đơn.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P06-02 — Bảo vệ CV đã được đơn tham chiếu

- **Mô tả:** Bổ sung guard tham chiếu trước xóa object/đổi nội dung, không tạo vòng gọi service.
- **Yêu cầu nghiệp vụ:** CAND-06, CAND-07; Q-04/Q-05.
- **Phạm vi:** Backend.
- **Dependency:** `P06-01`.
- **File dự kiến tạo/sửa:** Sửa sau P05-07: `CV/service/CvService.java`; Sửa sau P05-12: `CV/service/CvReconciler.java`; Sửa sau P06-01: `AP/repository/ApplicationRepository.java`; Tạo dự kiến: `BT/cv/AppliedCvRetentionTest.java`.
- **Acceptance Criteria:** Đơn cũ giữ file đúng theo retention; xóa không được phá FK/object âm thầm.
- **Test Cases:** Delete CV có đơn; default đổi; reconcile cạnh tranh; policy purge được phép không giữ PII vô hạn.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P06-03 — API nộp đơn có idempotency

- **Mô tả:** Kiểm candidate/job active/CV READY, lưu snapshot đúng; chưa chạy AI hoặc yêu cầu consent true.
- **Yêu cầu nghiệp vụ:** CAND-07; APP-P01.
- **Phạm vi:** Backend.
- **Dependency:** `P06-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AP/controller/ApplicationController.java`; Tạo dự kiến: `AP/service/ApplicationService.java`; Tạo dự kiến: `AP/dto/ApplyRequest.java`; Tạo dự kiến: `AP/dto/ApplicationResponse.java`; Tạo dự kiến: `BT/applications/ApplyApiTest.java`.
- **Acceptance Criteria:** 201 chỉ sau commit; cùng key/hash replay; key khác tuân rule ứng tuyển lại.
- **Test Cases:** Mất response/retry; key khác body; tin đóng; CV khác owner; true consent khi policy chưa mở bị xử lý rõ.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P06-04 — API ứng viên đọc đơn của mình

- **Mô tả:** List/detail có status/page và snapshot được phép; tổng sau filter.
- **Yêu cầu nghiệp vụ:** CAND-08; APP-P02/03.
- **Phạm vi:** Backend.
- **Dependency:** `P06-03`.
- **File dự kiến tạo/sửa:** Sửa sau P06-03: `AP/controller/ApplicationController.java`; Tạo dự kiến: `AP/service/ApplicationQueryService.java`; Tạo dự kiến: `BT/applications/CandidateApplicationReadTest.java`.
- **Acceptance Criteria:** Không lộ đơn người khác; status từ DB, không state demo.
- **Test Cases:** Hai candidate; page/rỗng; tin đóng; role sai; query sai.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P06-05 — API nhà tuyển dụng đọc hồ sơ theo tin

- **Mô tả:** List theo job và detail projection NTD có quyền; không API kho CV toàn hệ thống.
- **Yêu cầu nghiệp vụ:** EMP-04; REC-P03, APP-P03.
- **Phạm vi:** Backend.
- **Dependency:** `P06-04`.
- **File dự kiến tạo/sửa:** Sửa sau P04-02: `J/controller/RecruiterJobController.java`; Sửa sau P06-04: `AP/service/ApplicationQueryService.java`; Tạo dự kiến: `AP/dto/RecruiterApplicationResponse.java`; Tạo dự kiến: `BT/applications/RecruiterApplicationsTest.java`.
- **Acceptance Criteria:** Job/company ownership kiểm ở backend; dữ liệu current profile khác snapshot CV rõ.
- **Test Cases:** Employer khác công ty; role bị thu hồi; không đơn; phiên cũ; detail candidate vẫn đúng projection.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P06-06 — API quyết định trạng thái thủ công

- **Mô tả:** Chỉ người có quyền chuyển state/version theo DG-APPLICATION, ghi audit.
- **Yêu cầu nghiệp vụ:** EMP-04; APP-P04.
- **Phạm vi:** Backend.
- **Dependency:** `P06-05`.
- **File dự kiến tạo/sửa:** Sửa sau P06-03: `AP/controller/ApplicationController.java`; Sửa sau P06-03: `AP/service/ApplicationService.java`; Tạo dự kiến: `AP/dto/ApplicationDecisionRequest.java`; Tạo dự kiến: `BT/applications/ApplicationDecisionTest.java`.
- **Acceptance Criteria:** Không có AI score điều khiển state; không tự tạo lịch khi badge mời.
- **Test Cases:** Stale/race; transition sai; role/công ty sai; audit fail policy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P06-07 — API tải CV theo quyền đơn

- **Mô tả:** Candidate sở hữu hoặc NTD đúng job tải file gắn đơn, không dùng CV owner API để vượt quyền.
- **Yêu cầu nghiệp vụ:** EMP-04; APP-P05.
- **Phạm vi:** Backend.
- **Dependency:** `P06-05`, `P05-09`.
- **File dự kiến tạo/sửa:** Sửa sau P06-03: `AP/controller/ApplicationController.java`; Sửa sau P06-04: `AP/service/ApplicationQueryService.java`; Tạo dự kiến: `BT/applications/ApplicationCvDownloadTest.java`.
- **Acceptance Criteria:** Đúng immutable CV khi default đã đổi; MIME/attachment/status an toàn.
- **Test Cases:** Ngoài công ty; CV không READY; storage fail; trực tiếp CV owner endpoint vẫn chặn NTD.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P06-08 — Giao diện chọn CV và nộp đơn

- **Mô tả:** Thêm luồng apply trong detail hiện có, chọn CV READY và giữ key theo ý định.
- **Yêu cầu nghiệp vụ:** CAND-07.
- **Phạm vi:** Frontend.
- **Dependency:** `P06-03`, `P05-14`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/application-api.js`; Tạo dự kiến: `F/components/ApplyDialog.jsx`; Sửa: `F/components/JobDetailDialog.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/apply.test.mjs`.
- **Acceptance Criteria:** Không báo đã nộp trước server; AI chưa mở thì không ép đồng ý AI.
- **Test Cases:** Chưa login; thiếu CV; 409/404; retry cùng key; response sai schema.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P06-09 — Giao diện theo dõi đơn ứng viên

- **Mô tả:** Page/filter trạng thái và mở tin/snapshot theo policy.
- **Yêu cầu nghiệp vụ:** CAND-08.
- **Phạm vi:** Frontend.
- **Dependency:** `P06-04`, `P06-08`.
- **File dự kiến tạo/sửa:** Sửa sau P06-08: `F/application-api.js`; Tạo dự kiến: `F/components/CandidateApplications.jsx`; Tạo dự kiến: `F/app/ung-vien/don/page.jsx`; Tạo dự kiến: `FT/candidate-applications.test.mjs`.
- **Acceptance Criteria:** Tổng/status đúng user; tin unavailable không làm mất đơn.
- **Test Cases:** Empty; nhiều trang; tin hết hạn; 401; đổi user/cached data.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P06-10 — Giao diện NTD đọc CV và quyết định

- **Mô tả:** Danh sách theo tin, xem CV/download, quyết định version; không cần AI.
- **Yêu cầu nghiệp vụ:** EMP-04.
- **Phạm vi:** Frontend.
- **Dependency:** `P06-06`, `P06-07`, `P04-08`.
- **File dự kiến tạo/sửa:** Sửa sau P06-08: `F/application-api.js`; Tạo dự kiến: `F/components/RecruiterApplications.jsx`; Tạo dự kiến: `F/app/nha-tuyen-dung/tin/[id]/ho-so/page.jsx`; Tạo dự kiến: `FT/recruiter-applications.test.mjs`.
- **Acceptance Criteria:** Server commit mới đổi state; thiếu quyền/409 không sửa giả; shortlist khác lịch.
- **Test Cases:** NTD ngoài quyền; hai tab; download lỗi; không có hồ sơ; không model vẫn thao tác được.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P06-11 — Nghiệm thu chuỗi tuyển dụng thủ công

- **Mô tả:** Chạy flow với AI tắt: công ty/tin/duyệt/CV/nộp/đọc/quyết định; browser theo kịch bản.
- **Yêu cầu nghiệp vụ:** M-BASIC; AUTH-01…05; EMP-01…04; CAND-04…08.
- **Phạm vi:** Frontend + Backend.
- **Dependency:** `P06-09`, `P06-10`, `P06-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `BT/applications/ManualRecruitmentFlowTest.java`; Sửa: `D/ROADMAP.md (bằng chứng nghiệm thu)`.
- **Acceptance Criteria:** Chứng cứ API/browser thật và hồi quy baseline; không có dependency provider.
- **Test Cases:** Candidate/NTD/admin; tin đóng lúc nộp; retention; retry; logout/đổi user.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

**Checkpoint `CP-P06` — chưa thực hiện:** các task được chọn trong nhóm (P06-01, P06-02, P06-03, P06-04, P06-05, P06-06, P06-07, P06-08, P06-09, P06-10, P06-11) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt. Đây là M-BASIC: cả dependency P01/P04/P05 đã đạt và tuyển dụng thủ công hoạt động khi AI tắt; trước mọi task P07/P08/P09/P10.

## P09 — Gợi ý kỹ năng, độc lập pipeline CV

Nhánh không dùng LLM được xếp sau M-BASIC và trước CV thật; chuẩn hóa dùng lại trong P08. Nền tác vụ P07 không phụ thuộc nhánh này.

### P09-01 — Chuẩn hóa kỹ năng có version

- **Mô tả:** Hàm chuẩn hóa/alias được duyệt dùng cho gợi ý và đối chiếu chuyên môn; không sửa DB cũ.
- **Yêu cầu nghiệp vụ:** AI-JOB-01; AI-CV-01; DG-RECOMMEND.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P06`, `DG-RECOMMEND`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `J/service/SkillNormalizer.java`; Tạo dự kiến: `BT/jobs/SkillNormalizerTest.java`.
- **Acceptance Criteria:** Không JavaScript→Java, không tự merge tên; version cố định cho đầu vào.
- **Test Cases:** C++/C#/Java/JavaScript; unicode/case; alias chưa duyệt; skills trùng.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P09-02 — API gợi ý kỹ năng trên tin public

- **Mô tả:** Xét đúng tập tin public, tính/rank/page theo rubric và matchedSkills; không gọi LLM.
- **Yêu cầu nghiệp vụ:** AI-JOB-01; AI-P05.
- **Phạm vi:** Backend.
- **Dependency:** `P09-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `J/service/JobRecommendationService.java`; Tạo dự kiến: `AI/controller/JobRecommendationController.java`; Tạo dự kiến: `AI/dto/RecommendationResponse.java`; Sửa: `J/service/JobCatalogService.java`; Tạo dự kiến: `BT/jobs/JobRecommendationTest.java`.
- **Acceptance Criteria:** Total/sort đúng phạm vi; thiếu profile/skills khác rỗng; dữ liệu nghề nghiệp có nguồn.
- **Test Cases:** Tin không skills; expired; hòa điểm/nhiều trang; không quét giới hạn rồi giả top toàn hệ thống.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P09-03 — Client gợi ý và namespace AI

- **Mô tả:** Schema recommendation/Page và proxy /api/ai, tái dùng request/error helper.
- **Yêu cầu nghiệp vụ:** AI-JOB-01.
- **Phạm vi:** Frontend.
- **Dependency:** `P09-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/ai-api.js`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/recommendations-api.test.mjs`.
- **Acceptance Criteria:** Giữ kiểu legacy Job ID; algorithmVersion/NULL đúng; không tạo provider call khi GET.
- **Test Cases:** Sai schema; 409 profile thiếu; network; page/filter sai.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P09-04 — Trang gợi ý việc có lý do

- **Mô tả:** Dùng card/dialog hiện có, matchedSkills/lý do và điểm có nghĩa rõ.
- **Yêu cầu nghiệp vụ:** AI-JOB-01.
- **Phạm vi:** Frontend.
- **Dependency:** `P09-03`, `P05-04`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/components/JobRecommendations.jsx`; Tạo dự kiến: `F/app/ung-vien/goi-y/page.jsx`; Tạo dự kiến: `FT/recommendations.test.mjs`.
- **Acceptance Criteria:** Không chèn J mẫu/98%; cập nhật khi profile đổi; không gọi score là xác suất tuyển.
- **Test Cases:** Thiếu skills; tin rỗng/không skills; 404 khi click; đổi user và cache.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P09` — chưa thực hiện:** các task được chọn trong nhóm (P09-01, P09-02, P09-03, P09-04) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P07 — Nền tác vụ và contract AI, provider test giả lập

### P07-01 — Dữ liệu intent phân tích CV

- **Mô tả:** Trạng thái/key/fingerprint/snapshot/lease/version cho một application; chưa gọi model.
- **Yêu cầu nghiệp vụ:** AI-CV-05; DATABASE cv_analyses.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P06`, `DG-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__cv_analyses.sql`; Tạo dự kiến: `AI/entity/CvAnalysis.java`; Tạo dự kiến: `AI/repository/CvAnalysisRepository.java`; Tạo dự kiến: `BT/ai/CvAnalysisStorageTest.java`.
- **Acceptance Criteria:** Unique app/request key; score nullable; giữ lịch sử chấm lại, không unique application.
- **Test Cases:** Key trùng; score sai; FK; nâng cấp đơn cũ không tạo điểm/consent.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-02 — Dữ liệu hội thoại có owner

- **Mô tả:** Metadata owner/feature/job scope/context/version, chưa mở chatbot.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03; DATABASE chat_sessions.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P06`, `DG-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__chat_sessions.sql`; Tạo dự kiến: `AI/entity/ChatSession.java`; Tạo dự kiến: `AI/repository/ChatSessionRepository.java`; Tạo dự kiến: `BT/ai/ChatSessionStorageTest.java`.
- **Acceptance Criteria:** Không user giả cho guest; feature/owner và soft-delete theo contract.
- **Test Cases:** Owner FK; job nullable; role/scope fixture; upgrade giữ task CV.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-03 — Dữ liệu tin nhắn và lượt idempotent

- **Mô tả:** Sequence/key/role/status/lease; một USER và ASSISTANT cho một turn.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03; DATABASE chat_messages.
- **Phạm vi:** Backend.
- **Dependency:** `P07-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__chat_messages.sql`; Tạo dự kiến: `AI/entity/ChatMessage.java`; Tạo dự kiến: `AI/repository/ChatMessageRepository.java`; Tạo dự kiến: `BT/ai/ChatMessageStorageTest.java`.
- **Acceptance Criteria:** UK session/sequence và session/key/role; content NULL chỉ khi state cho phép.
- **Test Cases:** Sequence trùng; cùng key hai role hợp lệ; message khác session; trạng thái sai.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-04 — Dữ liệu usage từng lần gọi

- **Mô tả:** Usage sau đủ hai parent, FK XOR và attempt unique; không raw prompt.
- **Yêu cầu nghiệp vụ:** ADM-09; DATABASE ai_usage_logs.
- **Phạm vi:** Backend.
- **Dependency:** `P07-01`, `P07-03`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__ai_usage_logs.sql`; Tạo dự kiến: `AI/entity/AiUsageLog.java`; Tạo dự kiến: `AI/repository/AiUsageRepository.java`; Tạo dự kiến: `BT/ai/AiUsageStorageTest.java`.
- **Acceptance Criteria:** Token/amount chưa biết NULL; đúng một nguồn; amount chỉ provider xác nhận.
- **Test Cases:** Cả hai/không source; attempt lặp; UNKNOWN; FK; upgrade giữ dữ liệu.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-05 — Dữ liệu cấu hình AI tối thiểu

- **Mô tả:** Schema/entity/repository cho feature và config đã duyệt, không secret/seed demo.
- **Yêu cầu nghiệp vụ:** ADM-09; ADM-P16/17.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P06`, `DG-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__ai_settings.sql`; Tạo dự kiến: `AI/entity/AiSetting.java`; Tạo dự kiến: `AI/repository/AiSettingsRepository.java`; Tạo dự kiến: `BT/ai/AiSettingsStorageTest.java`.
- **Acceptance Criteria:** PK/FK/range/NULL đúng; không secret/default demo; role được kiểm ở API P07-18.
- **Test Cases:** Feature trùng; threshold/weight ngoài miền; enabled thiếu; actor FK sai; upgrade giữ usage.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-06 — API consent AI của đơn

- **Mô tả:** Candidate xác nhận/rút với policy version server; NTD không cấp thay.
- **Yêu cầu nghiệp vụ:** BR-P03; APP-P06.
- **Phạm vi:** Backend.
- **Dependency:** `P07-01`, `DG-AI`.
- **File dự kiến tạo/sửa:** Sửa sau P06-03: `AP/controller/ApplicationController.java`; Sửa sau P06-03: `AP/service/ApplicationService.java`; Tạo dự kiến: `AP/dto/AiConsentRequest.java`; Tạo dự kiến: `BT/applications/AiConsentTest.java`.
- **Acceptance Criteria:** Consent thời điểm/policy do backend ghi; false không chặn nộp thủ công.
- **Test Cases:** Policy sai; user khác/NTD; version cũ; rút lúc đang xử lý theo policy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-07 — Giao diện consent theo đơn

- **Mô tả:** Hiển thị đúng policy và quyền từ chối/rút đã duyệt; không checkbox đồng ý ngầm.
- **Yêu cầu nghiệp vụ:** BR-P03; APP-P06.
- **Phạm vi:** Frontend.
- **Dependency:** `P07-06`, `P06-09`.
- **File dự kiến tạo/sửa:** Sửa sau P06-08: `F/application-api.js`; Tạo dự kiến: `F/components/ApplicationAiConsent.jsx`; Sửa sau P06-09: `F/components/CandidateApplications.jsx`; Tạo dự kiến: `FT/ai-consent.test.mjs`.
- **Acceptance Criteria:** Opt-in chỉ sau server; không bắt consent để apply; đọc được trạng thái hiện tại.
- **Test Cases:** Từ chối/rút; 409 policy/version; save lỗi; user khác.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P07-08 — DTO V2 và validator bằng chứng

- **Mô tả:** Schema version/facts/criteria/evidence và metadata nội bộ, không đổi string[] cũ thành object[] ngầm.
- **Yêu cầu nghiệp vụ:** AI-CV-01, AI-CV-03, AI-CV-05; AI_DESIGN mục 12.
- **Phạm vi:** Backend.
- **Dependency:** `P07-01`, `DG-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/dto/CvAnalysisResult.java`; Tạo dự kiến: `AI/service/CvResultValidator.java`; Tạo dự kiến: `BT/ai/CvResultValidatorTest.java`.
- **Acceptance Criteria:** Strict cấu trúc/giới hạn; reference/span hợp lệ; hash/raw prompt không tự trả API.
- **Test Cases:** JSON dở/field lạ; span UTF-16; source sai; NOT_EVIDENCED không quote; PII trong output.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-10 — Ranh giới HTTP provider có timeout

- **Mô tả:** Concrete HTTP transport cấu hình server, test endpoint giả lập; mapping provider thật ở P08/P10, không framework/SDK mặc định.
- **Yêu cầu nghiệp vụ:** AI-CV-05, AI-JOB-03; NFR-09.
- **Phạm vi:** Backend.
- **Dependency:** `P07-08`, `DG-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/LlmClient.java`; Tạo dự kiến: `AI/config/LlmConfiguration.java`; Tạo dự kiến: `BT/ai/LlmTransportTest.java`.
- **Acceptance Criteria:** Connect/read/body limits; không retry ẩn; URL/key server-only; AI tắt/thiếu config không làm ngừng M-BASIC, yêu cầu AI báo chưa sẵn sàng.
- **Test Cases:** Timeout trước/sau gửi; response quá lớn; refusal; key thiếu; HTTP server test có kiểm soát.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-11 — Admission quota và usage nguyên tử

- **Mô tả:** Khóa actor/phạm vi đã duyệt, đếm PENDING/UNKNOWN và persist attempt trước call.
- **Yêu cầu nghiệp vụ:** ADM-09; AI_DESIGN kiểm soát chi phí.
- **Phạm vi:** Backend.
- **Dependency:** `P07-04`, `P07-10`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/AiCallAdmissionService.java`; Sửa sau P07-04: `AI/repository/AiUsageRepository.java`; Sửa: `AU/repository/UserAccountRepository.java`; Tạo dự kiến: `BT/ai/AiAdmissionTest.java`.
- **Acceptance Criteria:** Không count-then-send race; không gọi khi usage chưa commit; tiền estimate không ghi billed_amount.
- **Test Cases:** Hai task cùng actor; quota hết; UNKNOWN sau restart; DB lỗi; replay không chiếm call mới.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-14 — API đọc usage tối thiểu

- **Mô tả:** Page/filter usage thật, không endpoint lộ transcript/CV.
- **Yêu cầu nghiệp vụ:** ADM-09; ADM-P18.
- **Phạm vi:** Backend.
- **Dependency:** `P07-11`, `P02-07`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminAiUsageController.java`; Tạo dự kiến: `AI/service/AiUsageQueryService.java`; Tạo dự kiến: `AI/dto/AiUsageResponse.java`; Tạo dự kiến: `BT/ai/AiUsageReadTest.java`.
- **Acceptance Criteria:** Chỉ admin vận hành theo scope; UNKNOWN/token/amount NULL giữ nguyên.
- **Test Cases:** Role sai; filter/kỳ sai; pending/unknown; không lộ raw payload.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P07-17 — Mapping một provider dùng chung cho hai module

- **Mô tả:** Mapping protocol provider đã duyệt và contract test với HTTP giả lập; chưa gọi model thật/CV thật.
- **Yêu cầu nghiệp vụ:** AI-CV-05, AI-JOB-03; DG-LLM.
- **Phạm vi:** Backend.
- **Dependency:** `P07-10`, `DG-LLM`.
- **File dự kiến tạo/sửa:** Sửa sau P07-10: `AI/service/LlmClient.java`; Sửa sau P07-10: `AI/config/LlmConfiguration.java`; Tạo dự kiến: `BT/ai/LlmProviderContractTest.java`.
- **Acceptance Criteria:** Secret/endpoint server-only; usage thực và refusal/truncation đúng; không fallback model tốn phí tự ý.
- **Test Cases:** Provider mock contract; refusal/truncation; timeout/429/5xx; schema strict theo hỗ trợ thực, không SDK retry ẩn.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-18 — API đọc và sửa settings AI tối thiểu

- **Mô tả:** Service qua repository, endpoint admin giữ secret bên ngoài; snapshot rules đã chọn.
- **Yêu cầu nghiệp vụ:** ADM-09; ADM-P16/17.
- **Phạm vi:** Backend.
- **Dependency:** `P07-05`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/AiSettingsService.java`; Tạo dự kiến: `AD/controller/AdminAiSettingsController.java`; Tạo dự kiến: `AD/dto/AiSettingsResponse.java`; Tạo dự kiến: `AD/dto/AiSettingsRequest.java`; Tạo dự kiến: `BT/ai/AiSettingsApiTest.java`.
- **Acceptance Criteria:** Version/role/field whitelist đúng; chat không nhận score field; không tự chấm lại dữ liệu cũ.
- **Test Cases:** Stale; role sai; bật/tắt; score/weight sai; DB lỗi không báo saved.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-09 — Snapshot và API nhận/đọc intent CV

- **Mô tả:** Chụp CV/JD/criteria/version/asOf, key/hash và owner; nhận QUEUED/đọc history, chưa giả phân tích xong.
- **Yêu cầu nghiệp vụ:** AI-CV-05; AI-P01…03.
- **Phạm vi:** Backend.
- **Dependency:** `P07-18`, `P07-06`, `P07-08`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/controller/CvAnalysisController.java`; Tạo dự kiến: `AI/service/CvAnalysisService.java`; Tạo dự kiến: `AI/dto/CvAnalysisRequest.java`; Tạo dự kiến: `AI/dto/CvAnalysisResponse.java`; Tạo dự kiến: `BT/ai/CvAnalysisIntentTest.java`.
- **Acceptance Criteria:** JD đủ description/requirements nội bộ; expectedJobVersion; replay/payload khác đúng; module chưa sẵn sàng báo rõ.
- **Test Cases:** Cùng key/khác body; quyền/consent; JD đổi; GET FAILED/UNKNOWN trả resource, không score 0.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-12 — Worker CV claim và hoàn tất có điều kiện

- **Mô tả:** Bộ điều phối nhận một intent đã commit, gọi processor được stub trong test; production không bật AI thật trước P08.
- **Yêu cầu nghiệp vụ:** AI-CV-05; DATABASE lease/state.
- **Phạm vi:** Backend.
- **Dependency:** `P07-09`, `P07-11`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/AiTaskWorker.java`; Sửa sau P07-01: `AI/repository/CvAnalysisRepository.java`; Sửa sau P07-09: `AI/service/CvAnalysisService.java`; Tạo dự kiến: `BT/ai/CvWorkerTest.java`.
- **Acceptance Criteria:** Bounded concurrency/queue, không transaction qua provider; lease cũ không ghi đè; output phải validate.
- **Test Cases:** Hai claim; provider fake success/invalid; rollback result; queue limit; cơ bản AI-off không đổi.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-13 — Phục hồi task CV và kết quả chưa biết

- **Mô tả:** Phân biệt lỗi trước gửi, đã gửi chưa rõ và DB fail sau response; retry lưu/đối soát theo dữ kiện.
- **Yêu cầu nghiệp vụ:** AI-CV-05; UNKNOWN/timeout.
- **Phạm vi:** Backend.
- **Dependency:** `P07-12`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/AiTaskRecoveryService.java`; Sửa sau P07-12: `AI/service/AiTaskWorker.java`; Tạo dự kiến: `BT/ai/AiTaskRecoveryTest.java`.
- **Acceptance Criteria:** UNKNOWN không tự QUEUED; retry hữu hạn; giữ usage có phí khi output sai.
- **Test Cases:** Crash trước/sau send; lease hết; response muộn; DB commit fail; không gọi lại bằng key mới.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P07-15 — Client và component trạng thái phân tích

- **Mô tả:** Parse intent/resource và poll state; component thử với provider giả lập, không công bố AI thật.
- **Yêu cầu nghiệp vụ:** AI-CV-05.
- **Phạm vi:** Frontend.
- **Dependency:** `P07-09`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/cv-analysis-api.js`; Tạo dự kiến: `F/components/CvAnalysisStatus.jsx`; Tạo dự kiến: `FT/cv-analysis-status.test.mjs`.
- **Acceptance Criteria:** Dừng poll đúng; 202 khác SUCCEEDED; UNKNOWN/lỗi không score=0; key theo ý định.
- **Test Cases:** Stale auth; malformed result; pending→failed; replay key; rời trang dừng poll.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P07-16 — Giao diện settings và usage AI tối thiểu

- **Mô tả:** Settings/version và bảng usage thật, chưa tạo KPI/health chưa có nguồn.
- **Yêu cầu nghiệp vụ:** ADM-09.
- **Phạm vi:** Frontend.
- **Dependency:** `P07-18`, `P07-14`, `P02-10`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Tạo dự kiến: `F/components/AdminAiSettings.jsx`; Tạo dự kiến: `F/app/admin/ai/page.jsx`; Tạo dự kiến: `FT/admin-ai-settings.test.mjs`.
- **Acceptance Criteria:** Lưu theo server; tắt/bật không fake task; không hiển thị phí NULL thành 0.
- **Test Cases:** 409; role sai; usage rỗng/UNKNOWN; API lỗi khác metrics=0.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

**Checkpoint `CP-P07` — chưa thực hiện:** các task được chọn trong nhóm (P07-01, P07-02, P07-03, P07-04, P07-05, P07-06, P07-07, P07-08, P07-09, P07-10, P07-11, P07-12, P07-13, P07-14, P07-15, P07-16, P07-17, P07-18) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P08 — Phân tích CV thật / nhiều CV

### P08-01 — Parser CV có giới hạn và locator

- **Mô tả:** Parse format đã chọn, kiểm hash/bytes, gán block/page/offset; không tải URL trong file.
- **Yêu cầu nghiệp vụ:** AI-CV-05; Q-04.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P07`, `DG-CV-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/CvTextExtractor.java`; Tạo dự kiến: `AI/dto/DocumentBlock.java`; Sửa: `Backend/pom.xml (chỉ parser đã duyệt)`; Tạo dự kiến: `BT/ai/CvTextExtractorTest.java`.
- **Acceptance Criteria:** Giới hạn tài nguyên được kiểm chứng; scan/hỏng/unsupported không là thiếu năng lực.
- **Test Cases:** Text/multi-column; file password/scan; size/page limit; hash mismatch; không tạo page giả.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P08-02 — Giảm dữ liệu cá nhân trước provider

- **Mô tả:** Lọc PII/ảnh/thông tin không liên quan khỏi nguồn gửi; giữ mapping locator phiên bản.
- **Yêu cầu nghiệp vụ:** BR-P03; yêu cầu không dùng thuộc tính ngoài công việc.
- **Phạm vi:** Backend.
- **Dependency:** `P08-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/ProfessionalInputFilter.java`; Tạo dự kiến: `BT/ai/ProfessionalInputFilterTest.java`.
- **Acceptance Criteria:** Rubric/payload chỉ chuyên môn; không coi regex hoặc injectionSuspected=false là đủ bảo đảm.
- **Test Cases:** Tên/email lẫn dự án; tuổi/giới tính; C++/C# không mất; quote sau chuẩn hóa còn đối chiếu.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P08-04 — Chuẩn hóa kinh nghiệm và rubric chuyên môn

- **Mô tả:** Xác minh facts/criteria, hợp khoảng thời gian và tính rubric xác định khi đã duyệt.
- **Yêu cầu nghiệp vụ:** AI-CV-01, AI-CV-02, AI-CV-03.
- **Phạm vi:** Backend.
- **Dependency:** `P08-02`, `P09-01`, `DG-CV-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/ProfessionalAssessmentService.java`; Tạo dự kiến: `AI/dto/AssessmentCriteria.java`; Tạo dự kiến: `BT/ai/ProfessionalAssessmentTest.java`.
- **Acceptance Criteria:** Không đếm chồng, không suy tuổi; unknown→NULL, criteria thiếu chưa tự thành 100%; không dùng model score.
- **Test Cases:** Khoảng giao nhau; đến nay/asOf; thiếu tháng; NOT_EVIDENCED; chỉ đổi tên/tuổi không đổi features/rubric.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P08-05 — Nối pipeline CV thật vào worker

- **Mô tả:** Một CV/intent qua parse/filter/model/validate/persist; kiểm lại consent/quyền trước gửi và công khai.
- **Yêu cầu nghiệp vụ:** AI-CV-05.
- **Phạm vi:** Backend.
- **Dependency:** `P07-17`, `P08-02`, `P08-04`, `P07-13`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/CvAnalysisProcessor.java`; Sửa sau P07-12: `AI/service/AiTaskWorker.java`; Sửa sau P07-09: `AI/service/CvAnalysisService.java`; Tạo dự kiến: `BT/ai/CvPipelineTest.java`.
- **Acceptance Criteria:** Không mất đơn; lỗi/injection không tự reject; result/usage cùng dữ kiện thực.
- **Test Cases:** Rút consent lúc chạy; role bị thu hồi; invalid evidence; provider success nhưng result fail; reload không gọi lại.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P08-06 — API kết quả theo tin và bộ tiêu chí

- **Mô tả:** Chọn lần mới nhất theo rule đã duyệt, filter/sort/page và kiểm comparisonKey.
- **Yêu cầu nghiệp vụ:** AI-CV-02, AI-CV-03; AI-P04.
- **Phạm vi:** Backend.
- **Dependency:** `P08-05`.
- **File dự kiến tạo/sửa:** Sửa sau P07-09: `AI/controller/CvAnalysisController.java`; Tạo dự kiến: `AI/service/ScreeningResultsService.java`; Tạo dự kiến: `AI/dto/ScreeningResultResponse.java`; Tạo dự kiến: `BT/ai/ScreeningResultsTest.java`.
- **Acceptance Criteria:** Không trộn rubric/JD/model khác hoặc chọn score cao nhất để che lỗi; NULL không ngụ ý năng lực kém.
- **Test Cases:** Mixed version; failed mới hơn success; minScore; tie/page; job ngoài quyền.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P08-07 — Giao diện giải thích và bằng chứng CV

- **Mô tả:** Mở tiêu chí/facts/quote/giới hạn và CV theo đơn; không sửa quyết định thủ công thành auto.
- **Yêu cầu nghiệp vụ:** AI-CV-01, AI-CV-03; EMP-04.
- **Phạm vi:** Frontend.
- **Dependency:** `P08-06`, `P07-15`, `P06-10`.
- **File dự kiến tạo/sửa:** Sửa sau P07-15: `F/cv-analysis-api.js`; Tạo dự kiến: `F/components/CvAnalysisDetail.jsx`; Sửa sau P06-10: `F/components/RecruiterApplications.jsx`; Tạo dự kiến: `FT/cv-analysis-detail.test.mjs`.
- **Acceptance Criteria:** V1/V2 projection đúng; thiếu evidence/score rõ; private hash/prompt không xuất hiện.
- **Test Cases:** Quote không hợp lệ; NULL; FAILED/UNKNOWN; CV download lỗi; HTML output không chạy.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P08-08 — Giao diện xử lý nhiều CV bằng intent riêng

- **Mô tả:** Nhóm theo job/criteria/expected version, key mỗi đơn và gửi giới hạn; không endpoint ZIP mới.
- **Yêu cầu nghiệp vụ:** AI-CV-02, AI-CV-05; yêu cầu nhiều CV.
- **Phạm vi:** Frontend.
- **Dependency:** `P08-07`, `P07-09`.
- **File dự kiến tạo/sửa:** Sửa sau P07-15: `F/cv-analysis-api.js`; Tạo dự kiến: `F/components/BulkCvAnalysis.jsx`; Sửa sau P06-10: `F/components/RecruiterApplications.jsx`; Tạo dự kiến: `FT/bulk-cv-analysis.test.mjs`.
- **Acceptance Criteria:** Tiến độ tiếp nhận/thành công/lỗi tách biệt; mất tab đọc history trước chấm mới.
- **Test Cases:** JD đổi giữa request; một file lỗi; quota; click retry cùng key; mixed rubric không xếp chung.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P08-09 — Đánh giá chất lượng và an toàn AI-CV

- **Mô tả:** Bộ nhãn giữ riêng và chạy provider thật opt-in có phép; không thay test mock bằng lời khẳng định.
- **Yêu cầu nghiệp vụ:** AI-CV-01…05; AID-EVAL-01.
- **Phạm vi:** Backend.
- **Dependency:** `P08-05`, `P08-06`, `DG-CV-AI`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `BT/ai/CvEvaluationTest.java`; Tạo dự kiến: `Backend/tests/resources/ai/cv-cases.json`; Sửa: `D/AI_DESIGN.md (bằng chứng/ngưỡng được duyệt)`.
- **Acceptance Criteria:** Ghi model/prompt/parser/version, chỉ số/biến thiên/cost và lỗi; chưa đạt ngưỡng chưa DONE.
- **Test Cases:** Precision/recall/evidence; injection tiếng Việt/Anh; counterfactual; file scan; thiếu dữ liệu.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

**Checkpoint `CP-P08` — chưa thực hiện:** các task được chọn trong nhóm (P08-01, P08-02, P08-04, P08-05, P08-06, P08-07, P08-08, P08-09) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P10 — Chatbot tìm việc / lịch sử

### P10-01 — DTO và validator ý định tìm việc

- **Mô tả:** Allowlist intent/SET/CLEAR/enum/limits; không nhận SQL/tool URL/role model tự tạo.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P07`, `CP-P09`, `DG-CHAT`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/dto/JobIntent.java`; Tạo dự kiến: `AI/service/JobIntentValidator.java`; Tạo dự kiến: `BT/ai/JobIntentTest.java`.
- **Acceptance Criteria:** Field trùng/không hỗ trợ từ chối; unsupported constraints không bị giấu.
- **Test Cases:** Mid khác ≥2; minimum salary/remote; q nhiều từ không tự OR; clear location khác keep.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P10-02 — API tạo và đọc session JOB_SEARCH

- **Mô tả:** Owner/feature từ phiên; session metadata không gọi LLM khi tạo.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03; AI-P06…08.
- **Phạm vi:** Backend.
- **Dependency:** `P10-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/controller/ChatController.java`; Tạo dự kiến: `AI/service/ChatService.java`; Tạo dự kiến: `AI/dto/ChatSessionResponse.java`; Tạo dự kiến: `AI/dto/ChatSessionRequest.java`; Tạo dự kiến: `BT/ai/ChatSessionApiTest.java`.
- **Acceptance Criteria:** CAND scope được duyệt, không user giả hoặc admin đọc mọi transcript; list đúng owner.
- **Test Cases:** Hai user; deleted; feature sai; tạo không phát usage; page/sort.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P10-03 — API nhận lượt chat và đọc trạng thái message

- **Mô tả:** Khóa session, kiểm key/hash trước busy/quota, cấp sequence và USER/ASSISTANT intent.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03; AI-P10/11.
- **Phạm vi:** Backend.
- **Dependency:** `P10-02`.
- **File dự kiến tạo/sửa:** Sửa sau P10-02: `AI/controller/ChatController.java`; Sửa sau P10-02: `AI/service/ChatService.java`; Tạo dự kiến: `AI/dto/ChatMessageRequest.java`; Tạo dự kiến: `AI/dto/ChatTurnResponse.java`; Tạo dự kiến: `BT/ai/ChatTurnTest.java`.
- **Acceptance Criteria:** Một lượt đang xử lý/session theo policy; retry không thêm model call; message thuộc đúng session.
- **Test Cases:** Cùng key/khác body; hai key lúc busy; sequence race; poll user khác; content quá dài.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P10-04 — API history và soft-delete hội thoại

- **Mô tả:** History sequence asc/page; delete version chỉ sau policy được duyệt, không giả purge.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03; AI-P09/12.
- **Phạm vi:** Backend.
- **Dependency:** `P10-03`.
- **File dự kiến tạo/sửa:** Sửa sau P10-02: `AI/controller/ChatController.java`; Sửa sau P10-02: `AI/service/ChatService.java`; Tạo dự kiến: `BT/ai/ChatHistoryTest.java`.
- **Acceptance Criteria:** Soft-delete chặn đọc/gửi; late result không hiện lại; usage theo retention.
- **Test Cases:** Cross-user; stale; delete lúc processing; nhiều trang; không cascade mọi bằng chứng.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P10-05 — Truy vấn và dựng phản hồi từ dữ liệu thật

- **Mô tả:** Thực thi filter hợp lệ bằng service jobs và template facts; không call LLM thứ hai để sáng tác tin.
- **Yêu cầu nghiệp vụ:** AI-JOB-01, AI-JOB-03; BR-P04.
- **Phạm vi:** Backend.
- **Dependency:** `P10-01`, `P09-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/JobSearchAssistantService.java`; Tạo dự kiến: `AI/service/JobReplyBuilder.java`; Sửa: `J/service/JobCatalogService.java`; Tạo dự kiến: `BT/ai/JobAssistantReplyTest.java`.
- **Acceptance Criteria:** Mọi lương/company/link từ DTO public; không SQL tùy ý, không bịa khi NULL/rỗng.
- **Test Cases:** Tin hết hạn; minimum filter chưa hỗ trợ; salary sort semantics; links ID; giải thích matchedSkills.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P10-06 — Worker chat dùng admission và giới hạn chung

- **Mô tả:** Luân phiên CV/chat bounded, LLM chỉ nhận intent; persist context hợp lệ và result/usage.
- **Yêu cầu nghiệp vụ:** AI-JOB-03; AI_DESIGN worker/history.
- **Phạm vi:** Backend.
- **Dependency:** `P10-03`, `P10-04`, `P10-05`, `P07-17`.
- **File dự kiến tạo/sửa:** Sửa sau P07-12: `AI/service/AiTaskWorker.java`; Tạo dự kiến: `AI/service/ChatProcessor.java`; Sửa sau P07-03: `AI/repository/ChatMessageRepository.java`; Tạo dự kiến: `BT/ai/ChatWorkerTest.java`.
- **Acceptance Criteria:** Không gửi hết history; quota chung, UNKNOWN không retry mù, không lẫn context CV/user.
- **Test Cases:** Restart; revoked/deleted; quota; output intent invalid; CV queue lớn không độc chiếm.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P10-07 — Client chat và schema lịch sử

- **Mô tả:** Schema session/message/turn, key lifecycle và poll; tái dùng error/credentials.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03.
- **Phạm vi:** Frontend.
- **Dependency:** `P10-04`, `P10-06`, `P09-03`.
- **File dự kiến tạo/sửa:** Sửa sau P09-03: `F/ai-api.js`; Tạo dự kiến: `FT/chat-api.test.mjs`.
- **Acceptance Criteria:** Không đưa token/PII vào storage; GET/refresh không tạo call; status FAILED/UNKNOWN rõ.
- **Test Cases:** 202/replay200; malformed; busy409; 401; dừng poll đúng.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P10-08 — Giao diện chatbot và history theo owner

- **Mô tả:** Gửi/đọc/làm rõ/thay filter và card thật; reload từ server, không state demo.
- **Yêu cầu nghiệp vụ:** AI-JOB-02, AI-JOB-03.
- **Phạm vi:** Frontend.
- **Dependency:** `P10-07`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/components/JobChat.jsx`; Tạo dự kiến: `F/components/ChatHistory.jsx`; Tạo dự kiến: `F/app/ung-vien/tro-ly/page.jsx`; Tạo dự kiến: `FT/job-chat.test.mjs`.
- **Acceptance Criteria:** Bàn phím/loading/error; không optimistic câu trả lời bịa; logout/đổi user xóa cache riêng.
- **Test Cases:** SET/CLEAR nhiều lượt; empty; deleted; 409/429; card hết hạn khi click.
- **Ưu tiên:** P1.
- **Trạng thái:** TODO.

### P10-09 — Đánh giá ý định, nguồn và privacy chatbot

- **Mô tả:** Tập câu giữ riêng + đa lượt/tấn công, model thật chạy opt-in có kiểm soát.
- **Yêu cầu nghiệp vụ:** AI-JOB-03; AID-JOB-01/02, AID-CHAT-01.
- **Phạm vi:** Backend.
- **Dependency:** `P10-06`, `DG-CHAT`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `BT/ai/JobIntentEvaluationTest.java`; Tạo dự kiến: `Backend/tests/resources/ai/job-intent-cases.json`; Sửa: `D/AI_DESIGN.md (kết quả đánh giá)`.
- **Acceptance Criteria:** Ghi ngưỡng/phiên bản/kết quả thực; facts không lấy kiến thức model; không leak.
- **Test Cases:** Tiếng Việt/Anh; câu mơ hồ; injection nhiều lượt; cross-company/user; false location/experience mapping.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

**Checkpoint `CP-P10` — chưa thực hiện:** các task được chọn trong nhóm (P10-01, P10-02, P10-03, P10-04, P10-05, P10-06, P10-07, P10-08, P10-09) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## P11 — Kiểm chứng và bàn giao

### P11-01 — Nghiệm thu browser theo role và AI-off

- **Mô tả:** Chạy browser thật theo kịch bản đã duyệt; tự động hóa chỉ bằng công cụ được duyệt riêng.
- **Yêu cầu nghiệp vụ:** NFR-07, NFR-11; M-AI.
- **Phạm vi:** Frontend.
- **Dependency:** `CP-P08`, `CP-P10`, `DG-RELEASE`.
- **File dự kiến tạo/sửa:** Sửa: `D/ROADMAP.md (kết quả nghiệm thu)`; Tạo dự kiến: `FT/release-api-regression.test.mjs (chỉ nếu có ca thiếu)`.
- **Acceptance Criteria:** Bằng chứng keyboard/focus/viewport/role/cache thật, không coi API mock là E2E.
- **Test Cases:** Candidate→apply; NTD→review; admin→approve; AI-off; đổi user; mạng/proxy lỗi.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P11-02 — Kiểm chứng nâng cấp và restore liên kết dữ liệu

- **Mô tả:** Thử DB mới/upgrade và restore MySQL+objects vào môi trường trống, không DB hiện tại.
- **Yêu cầu nghiệp vụ:** NFR-04, NFR-09, NFR-10.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P08`, `CP-P10`, `DG-RELEASE`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `BT/release/UpgradeRestoreTest.java`; Sửa: `D/DATABASE.md (quy trình/kết quả)`.
- **Acceptance Criteria:** ID/FK/đơn/CV/evidence còn đối chiếu; UNKNOWN không replay mù sau restore.
- **Test Cases:** Mất một object; snapshot không đồng bộ; task pending; rollback app tương thích; dữ liệu legacy.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P11-03 — Đo giới hạn tải, parser và chi phí MVP

- **Mô tả:** Đo trên dữ liệu/số user được duyệt và giới hạn rõ, không tự đặt SLO mới.
- **Yêu cầu nghiệp vụ:** NFR-08; ADM-09; Q-09.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P08`, `CP-P10`, `DG-RELEASE`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `BT/release/CapacityCheckTest.java`; Sửa: `D/AI_DESIGN.md (kết quả đo)`.
- **Acceptance Criteria:** Ghi phân vị/call/token/queue/retry với version; không dùng tiền NULL=0.
- **Test Cases:** Contains/count nhiều trang; nhiều CV/chat; quá input/quota; ngừng đúng deadline.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P11-04 — Cấu hình backend môi trường bàn giao

- **Mô tả:** Cấu hình được duyệt: secret placeholders, HTTPS/Secure cookie/SMTP/private network nếu public.
- **Yêu cầu nghiệp vụ:** NFR-06, NFR-10.
- **Phạm vi:** Backend.
- **Dependency:** `P11-02`, `DG-RELEASE`.
- **File dự kiến tạo/sửa:** Sửa: `Backend/src/main/resources/application.yml`; Sửa: `Backend/.env.example`; Sửa: `Backend/README.md`.
- **Acceptance Criteria:** Không hardcode secrets, không biến local Mailpit/Compose thành production giả; có hướng dẫn đối soát.
- **Test Cases:** Cookie domain/Secure; SMTP thật có phép; thiếu config fail rõ; DB/console không public.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P11-05 — Xác minh frontend qua domain/proxy release

- **Mô tả:** Build/start và kiểm tra same-origin cookies/CSRF/file streaming trên môi trường đã chọn.
- **Yêu cầu nghiệp vụ:** NFR-06, NFR-07.
- **Phạm vi:** Frontend.
- **Dependency:** `P11-01`, `P11-04`.
- **File dự kiến tạo/sửa:** Sửa: `Frontend/next.config.mjs`; Sửa: `Frontend/.env.example`; Sửa: `Frontend/README.md`.
- **Acceptance Criteria:** Không backend URL/secret public; redirect/auth/upload/download đúng domain.
- **Test Cases:** Link email khác domain; multipart/Blob; CSRF sau login; response proxy không phải JSON.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P11-06 — Chốt bằng chứng bàn giao và phạm vi còn lại

- **Mô tả:** Tổng hợp kết quả và các AC chưa đạt; không nâng demo/optional thành DONE.
- **Yêu cầu nghiệp vụ:** M-RELEASE; NFR-11.
- **Phạm vi:** Frontend + Backend.
- **Dependency:** `P11-01`, `P11-02`, `P11-03`, `P11-04`, `P11-05`.
- **File dự kiến tạo/sửa:** Sửa: `D/ROADMAP.md`; Sửa: `D/README.md`.
- **Acceptance Criteria:** M-BASIC vẫn chạy AI-off; chỉ phạm vi đã đo được công nhận; ghi rõ local/public.
- **Test Cases:** Đối chiếu AC 43 chức năng theo phạm vi; model mock khác model thật; restore có kết quả.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### P11-07 — Tự động hóa check đã có nếu scope chọn CI

- **Mô tả:** Chỉ triển khai khi DG-CI xác nhận, chạy test/build hiện có không đổi threshold/test cho xanh.
- **Yêu cầu nghiệp vụ:** NFR-11 (PROPOSED).
- **Phạm vi:** Frontend + Backend.
- **Dependency:** `P11-06`, `DG-CI` nếu được chọn.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `.github/workflows/verify.yml`; Sửa: `D/README.md`.
- **Acceptance Criteria:** Không commit secrets; build image không thay test; không thêm coverage mục tiêu chưa duyệt.
- **Test Cases:** PR check pass/fail; Docker/Testcontainers availability; log không chứa .env.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-P11` — chưa thực hiện:** các task được chọn trong nhóm (P11-01, P11-02, P11-03, P11-04, P11-05, P11-06, P11-07) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt. P11-07 chỉ được tính nếu chọn DG-CI. Không công nhận production chỉ từ smoke local.

## A01 — Lịch phỏng vấn (nâng cao nếu chưa chọn vào MVP)

### A01-01 — Dữ liệu lịch phỏng vấn

- **Mô tả:** Gắn application/creator, UTC/timezone/state/version; không mời ngoài đơn chưa được duyệt.
- **Yêu cầu nghiệp vụ:** CAND-09, EMP-05; DATABASE interviews.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P06`, `DG-INTERVIEW`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__interviews.sql`; Tạo dự kiến: `IV/entity/Interview.java`; Tạo dự kiến: `IV/repository/InterviewRepository.java`; Tạo dự kiến: `BT/interviews/InterviewStorageTest.java`.
- **Acceptance Criteria:** Không unique startsAt toàn hệ thống; endsAt/startsAt theo policy.
- **Test Cases:** FK; thời lượng sai; nhiều công ty cùng giờ; state/version.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A01-02 — API tạo lời mời phỏng vấn

- **Mô tả:** NTD đúng tin tạo lịch, kiểm timezone/trùng/phạm vi đã chốt; không tạo Meet giả.
- **Yêu cầu nghiệp vụ:** EMP-05; INT-P02.
- **Phạm vi:** Backend.
- **Dependency:** `A01-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `IV/controller/InterviewController.java`; Tạo dự kiến: `IV/service/InterviewService.java`; Tạo dự kiến: `IV/dto/InterviewRequest.java`; Tạo dự kiến: `IV/dto/InterviewResponse.java`; Tạo dự kiến: `BT/interviews/CreateInterviewTest.java`.
- **Acceptance Criteria:** Lịch PENDING commit thật; không tự đổi đơn hoặc gửi email ngoài scope.
- **Test Cases:** Ngày quá khứ; overlap; ngoài quyền; POST mất response không auto tạo lặp.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A01-03 — API đọc lịch theo quyền hai phía

- **Mô tả:** Page/filter/sort theo người nhận hoặc job scope của NTD.
- **Yêu cầu nghiệp vụ:** CAND-09, EMP-05; INT-P01.
- **Phạm vi:** Backend.
- **Dependency:** `A01-02`.
- **File dự kiến tạo/sửa:** Sửa sau A01-02: `IV/controller/InterviewController.java`; Sửa sau A01-02: `IV/service/InterviewService.java`; Tạo dự kiến: `BT/interviews/ReadInterviewTest.java`.
- **Acceptance Criteria:** Không đọc bằng tên; total/time range đúng, không public meeting details.
- **Test Cases:** User trùng tên; ngoài công ty; nhiều trang; timezone/range sai.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A01-04 — API ứng viên phản hồi lời mời

- **Mô tả:** Chỉ người nhận ACCEPTED/DECLINED khi state/version cho phép.
- **Yêu cầu nghiệp vụ:** CAND-09; INT-P03.
- **Phạm vi:** Backend.
- **Dependency:** `A01-03`.
- **File dự kiến tạo/sửa:** Sửa sau A01-02: `IV/controller/InterviewController.java`; Sửa sau A01-02: `IV/service/InterviewService.java`; Tạo dự kiến: `IV/dto/InterviewActionRequest.java`; Tạo dự kiến: `BT/interviews/RespondInterviewTest.java`.
- **Acceptance Criteria:** Không sửa lịch người khác; actor/time backend; hai phía cùng state.
- **Test Cases:** Cancel race; stale; lời mời hết điều kiện; user khác; CSRF.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A01-05 — API NTD hủy lịch

- **Mô tả:** Hủy đúng scope/version, giữ lịch và audit theo policy.
- **Yêu cầu nghiệp vụ:** EMP-05; INT-P04.
- **Phạm vi:** Backend.
- **Dependency:** `A01-04`.
- **File dự kiến tạo/sửa:** Sửa sau A01-02: `IV/controller/InterviewController.java`; Sửa sau A01-02: `IV/service/InterviewService.java`; Tạo dự kiến: `BT/interviews/CancelInterviewTest.java`.
- **Acceptance Criteria:** Không xóa record; phản hồi sau hủy bị chặn theo state machine.
- **Test Cases:** Hủy lặp; response race; NTD khác; giữ lịch đã hủy trong history.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A01-06 — Giao diện lịch của NTD

- **Mô tả:** Client/proxy/create/list/cancel theo version, hiển thị timezone rõ.
- **Yêu cầu nghiệp vụ:** EMP-05.
- **Phạm vi:** Frontend.
- **Dependency:** `A01-03`, `A01-05`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/interview-api.js`; Tạo dự kiến: `F/components/RecruiterInterviews.jsx`; Tạo dự kiến: `F/app/nha-tuyen-dung/lich/page.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/recruiter-interviews.test.mjs`.
- **Acceptance Criteria:** Không coi hình thức Meet là phòng đã được tạo; errors/409 không thay state giả.
- **Test Cases:** Overlap; timezone; empty; cancel409; link text an toàn.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A01-07 — Giao diện lời mời của ứng viên

- **Mô tả:** Đọc lời mời và phản hồi từ trang đơn, không đối chiếu bằng tên.
- **Yêu cầu nghiệp vụ:** CAND-09.
- **Phạm vi:** Frontend.
- **Dependency:** `A01-04`, `A01-06`, `P06-09`.
- **File dự kiến tạo/sửa:** Sửa sau A01-06: `F/interview-api.js`; Tạo dự kiến: `F/components/CandidateInterviews.jsx`; Sửa sau P06-09: `F/components/CandidateApplications.jsx`; Tạo dự kiến: `FT/candidate-interviews.test.mjs`.
- **Acceptance Criteria:** Chỉ invitation của mình; hủy không có action theo policy; trạng thái hai phía cập nhật.
- **Test Cases:** User cùng tên; canceled; hai tab/stale; đổi user cache; 403.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-A01` — chưa thực hiện:** các task được chọn trong nhóm (A01-01, A01-02, A01-03, A01-04, A01-05, A01-06, A01-07) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## A02 — Báo cáo vi phạm (nhánh sau)

### A02-07 — Dữ liệu báo cáo vi phạm có nguồn

- **Mô tả:** Lưu target job, reporter/handler và state, không giả resolve là khóa user.
- **Yêu cầu nghiệp vụ:** ADM-04; DATABASE violation_reports.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P02`, `DG-REPORT`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__violation_reports.sql`; Tạo dự kiến: `AD/entity/ViolationReport.java`; Tạo dự kiến: `AD/repository/ViolationReportRepository.java`; Tạo dự kiến: `BT/admin/ViolationStorageTest.java`.
- **Acceptance Criteria:** FK/status đúng; không cascade; nullable reporter không tự cấp anonymous API.
- **Test Cases:** Job sai; PENDING/handled fields; migration giữ job/user.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-08 — API tiếp nhận báo cáo theo contract được duyệt

- **Mô tả:** Chỉ làm sau DG-REPORT chốt đối tượng gửi/nguồn/endpoint và cập nhật API_CONTRACT; tên file là dự kiến.
- **Yêu cầu nghiệp vụ:** ADM-04; Q-08 (PROPOSED).
- **Phạm vi:** Backend.
- **Dependency:** `A02-07`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/ViolationIntakeController.java`; Tạo dự kiến: `AD/service/ViolationReportService.java`; Tạo dự kiến: `AD/dto/ViolationIntakeRequest.java`; Tạo dự kiến: `BT/admin/ViolationIntakeTest.java`.
- **Acceptance Criteria:** Report có nguồn thật/validation/giới hạn đã duyệt; không auto chế tài.
- **Test Cases:** Thiếu bằng chứng/field; role/guest theo policy; spam limit; target ngoài phạm vi.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-09 — API admin xử lý báo cáo vi phạm

- **Mô tả:** List/filter và xử lý/bỏ qua với expected state, handler/time/audit.
- **Yêu cầu nghiệp vụ:** ADM-04; ADM-P07/08.
- **Phạm vi:** Backend.
- **Dependency:** `A02-08`, `P02-06`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminViolationController.java`; Sửa sau A02-08: `AD/service/ViolationReportService.java`; Tạo dự kiến: `AD/dto/ViolationResponse.java`; Tạo dự kiến: `BT/admin/ViolationHandlingTest.java`.
- **Acceptance Criteria:** Hai admin không ghi đè; xử lý không tự DELETE job/lock user.
- **Test Cases:** Expected PENDING cũ; role sai; resolve/dismiss; empty; audit fail theo policy.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-10 — Giao diện admin xử lý báo cáo

- **Mô tả:** List/filter/resolve/dismiss theo expected state; chưa gắn form tiếp nhận.
- **Yêu cầu nghiệp vụ:** ADM-04; DG-REPORT.
- **Phạm vi:** Frontend.
- **Dependency:** `A02-09`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/report-api.js`; Tạo dự kiến: `F/components/AdminViolations.jsx`; Tạo dự kiến: `FT/admin-violations.test.mjs`.
- **Acceptance Criteria:** Không chỉ toast; chỉ server thành công mới cập nhật; chế tài đúng scope.
- **Test Cases:** 403/409; lỗi khác empty; text độc hại; resolve không tự DELETE/lock.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-12 — Giao diện gửi báo cáo theo nguồn đã duyệt

- **Mô tả:** Form đúng đối tượng/fields/endpoint đã được chốt, không tự mở anonymous intake.
- **Yêu cầu nghiệp vụ:** ADM-04; DG-REPORT (PROPOSED).
- **Phạm vi:** Frontend.
- **Dependency:** `A02-08`, `DG-REPORT`.
- **File dự kiến tạo/sửa:** Sửa sau A02-10: `F/report-api.js`; Tạo dự kiến: `F/components/ViolationReportForm.jsx`; Sửa: `Frontend/next.config.mjs`; Tạo dự kiến: `FT/violation-intake.test.mjs`.
- **Acceptance Criteria:** Chỉ server nhận mới báo tiếp nhận; lỗi/quota và dữ liệu gửi đúng scope.
- **Test Cases:** Role/guest policy; 429; input thiếu; network; response không phải JSON.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A02-11 — Gắn luồng báo cáo vào giao diện được chọn

- **Mô tả:** Gắn đúng entry point đã duyệt, không đổi thiết kế/nút không liên quan.
- **Yêu cầu nghiệp vụ:** ADM-04; DG-REPORT.
- **Phạm vi:** Frontend.
- **Dependency:** `A02-10`, `A02-12`.
- **File dự kiến tạo/sửa:** Sửa: `F/components/JobDetailDialog.jsx (chỉ nếu intake từ tin)`; Tạo dự kiến: `F/app/admin/vi-pham/page.jsx`; Tạo dự kiến: `FT/violation-routes.test.mjs`.
- **Acceptance Criteria:** Truy cập theo role; form/action từ task trước hoạt động với API thật.
- **Test Cases:** Mở từ tin; không role; reload admin; report lỗi không mất dialog.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-A02` — chưa thực hiện:** các task được chọn trong nhóm (A02-07, A02-08, A02-09, A02-10, A02-11, A02-12) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt. Khi scope gồm danh mục, nghiệm thu thêm nhánh CP-CAT tương ứng; nguồn tiếp nhận chưa có thì ADM-04 chưa hoàn chỉnh.

## A03 — Dashboard / thống kê / xuất file

### A03-01 — API dashboard tuyển dụng theo công ty

- **Mô tả:** Tổng hợp kỳ/phạm vi/định nghĩa đã duyệt, không warehouse.
- **Yêu cầu nghiệp vụ:** EMP-06; REC-P04.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P06`, `DG-STATS`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `RP/controller/RecruiterDashboardController.java`; Tạo dự kiến: `RP/service/RecruiterDashboardService.java`; Tạo dự kiến: `RP/dto/DashboardReport.java`; Tạo dự kiến: `BT/reports/RecruiterDashboardTest.java`.
- **Acceptance Criteria:** Chỉ company có quyền; UNKNOWN metric không fake 0; time range rõ.
- **Test Cases:** Nhiều công ty; biên kỳ; trạng thái khác nhau; không data; query lỗi.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A03-02 — Giao diện dashboard NTD

- **Mô tả:** KPI/biểu đồ từ dữ liệu thật có kỳ, không giữ số mẫu.
- **Yêu cầu nghiệp vụ:** EMP-06.
- **Phạm vi:** Frontend.
- **Dependency:** `A03-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `F/reports-api.js`; Tạo dự kiến: `F/components/RecruiterDashboard.jsx`; Tạo dự kiến: `F/app/nha-tuyen-dung/tong-quan/page.jsx`; Tạo dự kiến: `FT/recruiter-dashboard.test.mjs`.
- **Acceptance Criteria:** Undefined/unavailable khác 0; không nói thời gian tiết kiệm khi chưa có phép đo.
- **Test Cases:** Kỳ rỗng; 403; metric null; thay company; API error.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A03-03 — API thống kê admin theo định nghĩa

- **Mô tả:** Dùng DashboardReport, query đúng nguồn/trạng thái/bucket theo DG-STATS.
- **Yêu cầu nghiệp vụ:** ADM-06; ADM-P20.
- **Phạm vi:** Backend.
- **Dependency:** `A03-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `RP/controller/AdminStatisticsController.java`; Tạo dự kiến: `RP/service/AdminStatisticsService.java`; Tạo dự kiến: `BT/reports/AdminStatisticsTest.java`.
- **Acceptance Criteria:** Role admin, totals đối chiếu được; không tạo metric tự nghĩ.
- **Test Cases:** Biên UTC/timezone; status loại trừ; null measurement; role sai.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A03-04 — Giao diện thống kê admin

- **Mô tả:** Kỳ/bucket/charts từ contract, loading/error/undefined đúng.
- **Yêu cầu nghiệp vụ:** ADM-06.
- **Phạm vi:** Frontend.
- **Dependency:** `A03-03`, `A03-02`.
- **File dự kiến tạo/sửa:** Sửa sau A03-02: `F/reports-api.js`; Tạo dự kiến: `F/components/AdminStatistics.jsx`; Tạo dự kiến: `F/app/admin/thong-ke/page.jsx`; Tạo dự kiến: `FT/admin-statistics.test.mjs`.
- **Acceptance Criteria:** Không chèn fixed counts khi server lỗi; dữ liệu ngoài scope không hiển thị.
- **Test Cases:** Rỗng; lỗi query; metric null; kỳ không hợp lệ.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A03-05 — API xuất file báo cáo giới hạn scope

- **Mô tả:** Tạo đúng format/encoding/cột/PII/khối lượng đã duyệt, không tự chọn CSV/XLSX/PDF.
- **Yêu cầu nghiệp vụ:** ADM-10; ADM-P21.
- **Phạm vi:** Backend.
- **Dependency:** `A03-03`, `DG-STATS`.
- **File dự kiến tạo/sửa:** Sửa sau A03-03: `RP/controller/AdminStatisticsController.java`; Tạo dự kiến: `RP/service/ReportExportService.java`; Tạo dự kiến: `BT/reports/ReportExportTest.java`; Sửa: `Backend/pom.xml (chỉ format cần dependency đã duyệt)`.
- **Acceptance Criteria:** File tải thật, attachment an toàn; không export CV/chat hoặc data trái quyền.
- **Test Cases:** Format sai; scope/role sai; giới hạn khối lượng; tạo file lỗi/cleanup.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A03-06 — Giao diện tải file báo cáo

- **Mô tả:** Blob/stream thay JSON helper, thông báo đúng khi có file.
- **Yêu cầu nghiệp vụ:** ADM-10.
- **Phạm vi:** Frontend.
- **Dependency:** `A03-04`, `A03-05`.
- **File dự kiến tạo/sửa:** Sửa sau A03-02: `F/reports-api.js`; Sửa sau A03-04: `F/components/AdminStatistics.jsx`; Tạo dự kiến: `FT/report-export.test.mjs`.
- **Acceptance Criteria:** Không toast đã xuất trước kết quả; tên/type theo response đã kiểm tra.
- **Test Cases:** JSON error trước file; network fail; file MIME; bấm lặp theo policy.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A03-07 — API metrics AI có nguồn usage

- **Mô tả:** Tách queue/call duration, request/attempt, failed/UNKNOWN theo mẫu số đã duyệt.
- **Yêu cầu nghiệp vụ:** ADM-09; ADM-P19.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P08`, `CP-P07`, `DG-STATS`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AD/controller/AdminAiMetricsController.java`; Tạo dự kiến: `AI/service/AiMetricsService.java`; Tạo dự kiến: `BT/ai/AiMetricsTest.java`.
- **Acceptance Criteria:** Không health/kpi cố định; token/amount NULL không thành 0; role admin.
- **Test Cases:** Retry nhiều attempts; pending/unknown; window biên; thiếu latency; quyền sai.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-A03` — chưa thực hiện:** các task được chọn trong nhóm (A03-01, A03-02, A03-03, A03-04, A03-05, A03-06, A03-07) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## A04 — Google OAuth

### A04-01 — Dữ liệu liên kết identity OAuth theo thiết kế đã chốt

- **Mô tả:** Model provider-subject/user và tương tác password_hash NN phải được duyệt/cập nhật DATABASE trước code; không chỉ tin email.
- **Yêu cầu nghiệp vụ:** AUTH-07; Q-01 (PROPOSED).
- **Phạm vi:** Backend.
- **Dependency:** `CP-P01`, `DG-OAUTH`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `M/Vnext__external_identity_mapping.sql`; Tạo dự kiến: `AU/entity/ExternalIdentity.java`; Tạo dự kiến: `AU/repository/ExternalIdentityRepository.java`; Sửa: `AU/entity/UserAccount.java (chỉ theo mapping được duyệt)`; Tạo dự kiến: `BT/auth/ExternalIdentityStorageTest.java`.
- **Acceptance Criteria:** Identity unique đúng provider/subject, không phá credential users; không hash/password giả mặc định.
- **Test Cases:** Provider subject trùng; account email đã có; upgrade; OAuth-only theo policy credential đã duyệt.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A04-02 — Liên kết hoặc tạo tài khoản OAuth đúng policy

- **Mô tả:** Áp dụng verified claims/role/linking đã duyệt, không cấp admin hoặc auto chiếm account.
- **Yêu cầu nghiệp vụ:** AUTH-07.
- **Phạm vi:** Backend.
- **Dependency:** `A04-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AU/service/OAuthAccountService.java`; Sửa: `AU/service/LoginService.java`; Tạo dự kiến: `BT/auth/OAuthLinkingTest.java`.
- **Acceptance Criteria:** Email trùng không tự liên kết ngoài policy; password login cũ giữ; không mất dữ liệu user.
- **Test Cases:** Verified/unverified; email trùng; role sai; đổi provider identity; OAuth-only credential login.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A04-03 — Luồng OAuth callback và phiên

- **Mô tả:** Protocol adapter/callback theo provider/library được duyệt, giữ session và kiểm soát state/redirect.
- **Yêu cầu nghiệp vụ:** AUTH-07; API OAuth NEEDS_VERIFICATION.
- **Phạm vi:** Backend.
- **Dependency:** `A04-02`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AU/config/GoogleOAuthConfiguration.java`; Sửa: `AU/config/SecurityConfiguration.java`; Tạo dự kiến: `AU/service/OAuthLoginHandler.java`; Sửa: `Backend/pom.xml (chỉ dependency đã duyệt)`; Tạo dự kiến: `BT/auth/OAuthCallbackTest.java`.
- **Acceptance Criteria:** Không disable CSRF toàn cục/JWT; callback sai không tạo phiên/role.
- **Test Cases:** State/callback giả; từ chối quyền; issuer/audience/claims theo protocol; redirect không cho phép.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A04-04 — Giao diện tiếp tục với Google thật

- **Mô tả:** Thay thông báo chưa hỗ trợ khi backend sẵn sàng, lựa chọn role/linking đúng policy.
- **Yêu cầu nghiệp vụ:** AUTH-07.
- **Phạm vi:** Frontend.
- **Dependency:** `A04-03`.
- **File dự kiến tạo/sửa:** Sửa: `F/components/RegisterForm.jsx`; Sửa: `F/components/LoginForm.jsx`; Tạo dự kiến: `F/app/xac-thuc-google/page.jsx (nếu callback UI đã duyệt)`; Tạo dự kiến: `FT/google-login.test.mjs`.
- **Acceptance Criteria:** Không buộc điền credentials cho OAuth; không browser storage token; errors không fake success.
- **Test Cases:** Provider deny; link conflict; role; credential flow baseline hồi quy.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-A04` — chưa thực hiện:** các task được chọn trong nhóm (A04-01, A04-02, A04-03, A04-04) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## A05 — Chat sàng lọc / quản trị AI đầy đủ

### A05-01 — Ý định trợ lý sàng lọc giới hạn phạm vi

- **Mô tả:** Top/thiếu kỹ năng/tóm tắt trên scope job đã chọn, không free SQL/cross-CV tools.
- **Yêu cầu nghiệp vụ:** AI-CV-04.
- **Phạm vi:** Backend.
- **Dependency:** `CP-P08`, `CP-P10`, `DG-AI-ADV`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/dto/ScreeningIntent.java`; Tạo dự kiến: `AI/service/ScreeningIntentValidator.java`; Tạo dự kiến: `BT/ai/ScreeningIntentTest.java`.
- **Acceptance Criteria:** Intent hợp lệ và threshold/phạm vi rõ; role employer không là quyền mọi CV.
- **Test Cases:** Chưa chấm; intent lạ; yêu cầu job khác; mixed criteria.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A05-02 — Backend trả lời từ kết quả sàng lọc đã phép

- **Mô tả:** Routing feature NTD, truy lại quyền/consent/analysis/comparisonKey; không đưa nhiều raw CV vào prompt.
- **Yêu cầu nghiệp vụ:** AI-CV-04; BR-P01/03.
- **Phạm vi:** Backend.
- **Dependency:** `A05-01`.
- **File dự kiến tạo/sửa:** Tạo dự kiến: `AI/service/ScreeningChatService.java`; Sửa sau P10-06: `AI/service/ChatProcessor.java`; Sửa sau P10-02: `AI/service/ChatService.java`; Tạo dự kiến: `BT/ai/ScreeningChatScopeTest.java`.
- **Acceptance Criteria:** Mọi nhận định gắn nguồn; không tự quyết định; quyền thu hồi chặn cả history/scope mới.
- **Test Cases:** Rút consent; đổi owner; top mixed model; thiếu evidence; user khác; injection.
- **Ưu tiên:** P0.
- **Trạng thái:** TODO.

### A05-03 — Giao diện chat sàng lọc có nguồn

- **Mô tả:** Dùng history/client sẵn có, scope riêng job và links nguồn; không làm lại chatbot candidate.
- **Yêu cầu nghiệp vụ:** AI-CV-04.
- **Phạm vi:** Frontend.
- **Dependency:** `A05-02`.
- **File dự kiến tạo/sửa:** Sửa sau P09-03: `F/ai-api.js`; Tạo dự kiến: `F/components/ScreeningChat.jsx`; Sửa sau P06-10: `F/components/RecruiterApplications.jsx`; Tạo dự kiến: `FT/screening-chat.test.mjs`.
- **Acceptance Criteria:** Không lẫn feature/cache; không hiển thị câu trả lời như quyết định tuyển dụng.
- **Test Cases:** 403/404; chưa chấm; source unavailable; scope trước/sau filter đã duyệt.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

### A05-04 — Giao diện quản trị AI đầy đủ theo phép đo

- **Mô tả:** Bổ sung charts/mẫu số/giới hạn và giải thích cấu hình hiệu lực đã duyệt; giữ enabled/version/usage đã có.
- **Yêu cầu nghiệp vụ:** ADM-09.
- **Phạm vi:** Frontend.
- **Dependency:** `A03-07`, `P07-16`, `DG-AI-ADV`.
- **File dự kiến tạo/sửa:** Sửa sau P02-10: `F/admin-api.js`; Sửa sau P07-16: `F/components/AdminAiSettings.jsx`; Tạo dự kiến: `F/components/AdminAiMetrics.jsx`; Tạo dự kiến: `FT/admin-ai-metrics.test.mjs`.
- **Acceptance Criteria:** Không health fake, không tự chấm lại kết quả khi sửa config, không leak CV/chat.
- **Test Cases:** NULL/UNKNOWN; metric window; config lỗi/stale; quyền sai; giải thích precedence theo server/policy.
- **Ưu tiên:** P2.
- **Trạng thái:** TODO.

**Checkpoint `CP-A05` — chưa thực hiện:** các task được chọn trong nhóm (A05-01, A05-02, A05-03, A05-04) phải đạt AC/Test Cases, G0 và AC phase trong ROADMAP. Không sửa TODO thành DONE để bỏ qua công việc chưa chọn/chưa đạt.

## Truy vết SPEC và phạm vi chưa được tự mở rộng

| Chức năng | Task/nhóm phụ trách |
| --- | --- |
| AUTH-01, AUTH-02, AUTH-03, AUTH-04, AUTH-05 | P00-01/P00-02 kiểm chứng; không xây lại. |
| PUB-01, CAND-01, CAND-02, CAND-03 | P00 kiểm chứng; catalog/card/bookmark tái dùng ở P04/P05/P09/P10. |
| AUTH-06 | P01-02/P01-03. |
| AUTH-08 | P01-04/P01-05, giới hạn P01-09. |
| AUTH-09 | P01-01/P01-06/P01-07/P01-08/P01-11; biên thư P01-10. |
| AUTH-07 | A04-01…04; UI hiện báo chưa hỗ trợ được giữ tới khi backend thật sẵn sàng. |
| ADM-08 | P02-01…04 và audit P02-05/06; bootstrap sau đủ dependency. |
| ADM-01, ADM-07 | P02-02/P02-05…12; role/lock không là pending và không chỉ ẩn menu. |
| EMP-01, ADM-02 | P03-01…09 (thực hiện theo dependency, không chỉ số ID). |
| EMP-02, EMP-03, ADM-03 | P04-01…11. |
| CAND-04 | P05-15/P05-16, giữ saved API cũ. |
| CAND-05, CAND-06 | P05-01…14, bổ sung retention có đơn P06-02. |
| CAND-07, CAND-08, EMP-04 | P06-01…11; manual trước AI. |
| ADM-09 | P07-04/P07-05/P07-11/P07-14/P07-16/P07-18, A03-07/A05-04 mở rộng. |
| AI-CV-01, AI-CV-02, AI-CV-03, AI-CV-05 | P07 schema/task, P08 pipeline/evidence/rubric/many-CV/evaluation; P09-01 chuẩn hóa dùng chung. |
| AI-JOB-01 | P09-01…04. |
| AI-JOB-02, AI-JOB-03 | P07 task/chat/transport dùng chung, P10-01…09; không phụ thuộc P08. |
| CAND-09, EMP-05 | A01-01…07; nâng vào MVP chỉ khi Q-10 xác nhận. |
| ADM-04 | A02-07…12, gồm nguồn intake phải được duyệt. |
| ADM-05 | A02-01…06/A02-13; chỉ phần được chọn chặn writer khi bắt buộc. |
| EMP-06, ADM-06, ADM-10 | A03-01…06; metric AI A03-07 khi có nguồn. |
| AI-CV-04 | A05-01…03. |

Không tự thêm payment/mobile/vector DB/OCR/import CV ngoài đơn, bảng billing hoặc review record chưa được chọn. Nếu DG-OAUTH/DG-REPORT hay quyết định khác mở schema/API chưa có trong DATABASE/API_CONTRACT, phải phê duyệt và cập nhật đúng tài liệu trước task code; không coi tên file dự kiến ở đây là quyết định nghiệp vụ đã duyệt.

NFR-01/02 bảo toàn; NFR-03/04/09/10/11 kiểm tra ở từng task có rủi ro, không dồn cuối dự án; NFR-05 theo P01-09 và P07-11; NFR-06/07/08 kiểm chứng theo task/UI và P11. “Mẫu số chưa chốt”, “model còn giả lập”, “nguồn báo cáo chưa có” hay “score chưa có rubric” phải được ghi là chưa đạt phần tương ứng, không đánh dấu cả chức năng DONE.

## Giới hạn của lần lập backlog

Chỉ tạo docs/TASKS.md. Không thực hiện bất kỳ task nào, không sửa source/tài liệu khác, cài dependency, chạy test/build/SQL/provider, thay database hoặc commit/push. Các Test Cases/AC là việc cần kiểm chứng sau này, không phải kết quả đã chạy. Tất cả 154 task giữ TODO; không có task IN_PROGRESS/REVIEW/DONE hoặc checkpoint nào được công nhận đã đạt trong lần lập tài liệu này.

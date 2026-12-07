# JobConnect: tuyển dụng đa ngành

User-approved scope: implement the recommendations from the preceding product review, preserving the current stack, authentication and existing data. No paid services, copying competitor assets or automatic candidate rejection.

## Contracts and build order

1. Extend the existing catalog with canonical industry reference data, salary/level/employment/work-mode filters and public company detail. Existing API fields and URLs remain valid.
2. Add an owned recruitment workspace: candidate profile and private resumes; employer-owned companies, postings and applications; moderator review and reports. Use the current session and CSRF protection. Resume snapshots belong to submitted applications and cannot change when a resume is edited.
3. Add candidate CV editor, applications/interviews/saved jobs, employer workspace, moderation, notifications and account navigation to the real frontend. Preserve existing green visual language and accessible native controls.
4. Add individual job pages with metadata and JobPosting, account recovery/resend verification and abuse throttling.
5. Update mockup labels and remove misleading AI or success claims; document supported functionality and verify the complete workflow.

New schema is additive through Flyway V3. New resume PDF uploads are limited to 2 MB and served only as attachments to the owner or the employer receiving an application. Discoverability is opt-in. Moderation access is assigned by server configuration, never by a public registration role. No existing database rows are deleted or rewritten.

## Verification

- node --test Frontend/tests/*.test.mjs; node --test Mockups/tests/*.test.mjs
- mvn test in Backend with disposable Testcontainers MySQL/Redis.
- npm run build in Frontend.
- Chrome: candidate and employer access, responsive search/CV/application flows, print output, ownership rejection, account recovery.

## Verified implementation

- Backend: 50 tests passed, including MySQL/Redis/Mailpit integration, private PDF access/snapshot retention, company/job approval, interview confirmation, recovery/session revocation, pagination and redacted recovery credentials.
- Frontend + mockups: 69 JavaScript tests passed; Next production build passed with all routes, robots and sitemap.
- Chrome against an isolated QA stack: candidate login, save CV and print PDF, submit application, employer read snapshot/update status/invite, candidate accept, moderator queues/approve posting, employer create/submit posting, PDF upload through proxy, company canonical metadata, real local email recovery, matching auth layout, and 320/768/1440 px overflow checks. No uncaught runtime exceptions in successful runs.
- Fixed issues found during verification: MySQL LocalDateTime conversion, API proxy routes, editable comma-separated skills, recovery token preservation under development StrictMode, stale bookmark details, and terminal application interview cancellation.
- Backend local rebuilt and migrated without sample data. QA accounts/postings remained in disposable QA containers, removed after verification.
- Limits: no load test, malware scanning, external SMTP delivery or production deployment. Sitemap lists core public pages; individual jobs are linked from the catalog. In-app notifications only; no scheduled reminder service, OAuth or AI model. Before release set moderator emails, SITE_URL and real mail delivery. IP rate limits currently group users behind the same backend proxy address; tune trusted proxy handling before a public rollout.

Production build preview is running at http://127.0.0.1:3000 against the updated local backend. Public routes, robots/sitemap, proxy CSRF, private 401 response and missing job 404 were smoke-tested successfully. Temporary QA credentials and JAR were removed.

## Visual refinement pass

Authorized: review and balance proportions across the existing website. Retain the green recruitment identity, left/top account menu, working avatar and notification filters. Priorities: common 32/24/20/16/14px type hierarchy; readable line lengths; 44px+ controls; 8px spacing rhythm; two-column desktop forms where related fields fit; restrained borders and consistent empty/loading/error cards. Candidate, employer, moderation, authentication, catalog, company/job detail and CV editor all receive runtime checks. The CV document and print output keep their paper layout.

Reference search returned generic flat web-app guidance; use its readable widths, consistency and accessible controls, adapting to the existing green palette rather than its generic conversion layout. Visual fixtures are isolated and read-only, never seeded into the project database.

Verified: 74 JavaScript tests passed and the Next production build passed. Chrome reviewed 23 routes at 320, 375, 768, 1024 and 1440px (115 cases), with no horizontal overflow, uncaught runtime errors or unexpected alerts. Targeted checks covered all three CV templates, preview/print PDF, two-column/single-column job forms with required validation, empty applications, error retry, avatar upload/replacement/deletion and preserving unsaved fields, and read/unread notification sections. Browser fixtures were intercepted; no QA records were written to the real database. A final spacing adjustment removed stacked margins above authentication forms. Other browser engines, physical devices and load testing remain outside this visual pass.

## Mockups → integrated FE/BE completion

Source: the user's explicit request to implement FE/BE from all mockups, existing `docs/SPEC.md` capability IDs EMP-06, ADM-01/05/06/07/09/10, AI-CV and AI-JOB, and the subsequent selection of DeepSeek. The monthly API budget is undecided: implement the integration and its UI, but leave provider calls disabled until server-side credentials and a positive budget are configured. No paid API calls during implementation.

Capability map and build order:

1. **Workspace data**: real employer dashboard; filtered/paginated administrator users and activity; real six-month statistics and aggregate CSV export. Reuse recruitment ownership/moderator checks, repository and audit log.
2. **Catalog management**: administrator adds and archives/restores industries and skills. Archive rather than delete referenced records; historical jobs and applications remain readable. Additive Flyway migration only.
3. **Workspace UI**: vertical employer/admin navigation, dedicated screens matching mockup hierarchy, real metrics/charts, company/profile completion, guided posting, interview/application controls. Keep candidate menu flush to the left/header and current avatar/notification behavior.
4. **Account security**: current-password change with existing PBKDF2 encoder, CSRF, throttling and credential-version session revocation; accessible form for both roles.
5. **DeepSeek**: server-only HTTP client; explicit consent before sending scoped CV/job information; JSON result validation; no model-selected database operations, automatic rejection or invented job links; timeouts and no automatic retries; monthly budget reservation with persistent usage accounting. Candidate job recommendations/chat and employer screening/chat use only authorized records. Admin sees configuration readiness and real usage, never the secret. Model defaults to documented `deepseek-flash`, configurable on server. No fake successful AI output when unconfigured.
6. **Finish**: update documentation and route/mockup coverage map; test contracts, permissions, budget/concurrency and provider failures with a local HTTP stub; run full tests/build; verify browser flows and 320/768/1024/1440px layouts against an isolated QA stack. Preserve main database and user's dev server.

New schema is additive. API extensions keep existing endpoints/response fields working. User roles remain candidate/employer; moderator access remains a server allowlist. Role changes cannot grant moderator rights, modify the current administrator, or strand existing owned recruitment data. No external OCR or additional paid service is introduced. Apache PDFBox 3.0.8 extracts text locally from existing PDF CVs (2 MB, at most 20 pages, bounded extracted text); scanned/unreadable PDFs require structured fields. Known contact fields are redacted before the consented AI request.

Implementation checkpoint: workspace endpoints and FE compile; 16 recruitment tests passed before AI changes; DeepSeek local HTTP client (4), budget/concurrency plus scoped AI API (6), and PDF text (3) passed. A compatibility regression found Jackson 3 rejects an omitted new primitive boolean: application AI consent now uses a nullable DTO input normalized to false. Focused compatibility checks are running. Credentials and budget remain unset; no real provider requests.

Current verification checkpoint: full backend suite passed 73 tests (auth 27, catalog 15, recruitment 17, recovery redaction 1, DeepSeek HTTP 4, PDF text 3, AI budgets/scoped API 6). JavaScript suite has 82 tests passing. FE production build passed with all new screens. Follow-up archive semantics and preserving the actual PDF download flag are under focused verification. QA project `jobcv-mockups-qa` uses only its own MySQL 3309, Redis 6381, Mailpit 1027/8027; frontend copy `/private/tmp/jobcv-mockups-qa/frontend` runs webpack dev 3109 and will use backend 9084. User dev 3001 and main Docker project unchanged so far. Main preview 3000 is stopped while building; restart after final build.


## Final mockup implementation verification

- 75 backend tests passed in the full suite, plus the additional real HTTP timeout test; all 76 current backend tests have passing results, zero failures/errors/skips. 82 frontend/mockup JavaScript tests and the final Next production build passed.
- Chrome checked 35 screens across guest/candidate/employer/moderator at 320/375/768/1024/1440px: 175 cases, zero document overflow, uncaught runtime exceptions or API 5xx responses. Auth and recruitment/admin reads used the real isolated QA backend.
- Real browser writes: profile and CV save/preview/PDF, application, candidate AI consent revoke/grant, employer snapshot access/review/shortlist, native interview date entry and invite, candidate acceptance, catalog add/archive/restore, CSV download, AI settings and joined audit, password failure/success/session clearing and old/new login. AI result/chat UI used explicitly intercepted provider responses; backend DeepSeek request/response, budgets, ownership, consent, evidence validation and invalid IDs used a local HTTP stub. No paid provider call occurred.
- Final sweep completed removal of saved jobs directly from the account list, including closed/missing jobs. A targeted Chrome test reproduced the absent action before the change and passed afterwards, including refetched empty state and 320px layout. Existing bookmark API/CSRF/ownership tests remain passing.
- Main backend image rebuilt; only the local backend service was replaced, existing database/Redis/file volumes preserved. Flyway applied V5 and V6 successfully. Final public/proxy/private-401/404 smoke checks passed on 3000. User dev server 3001 remained running. QA frontend/backend, containers and volumes were stopped/removed and temporary QA credentials deleted.
- DeepSeek remains disabled, with no API key or positive budget configured, per the user's undecided budget. Live provider credentials, quality/cost calibration on real CVs, Safari/Firefox, physical devices and load testing were not checked. SMTP remains local Mailpit until separately configured.

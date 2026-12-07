package com.jobconnect.auth;

import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.auth.service.VerificationTokenService;
import jakarta.servlet.http.Cookie;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.SessionRepository;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="app.moderator-emails=reviewer@example.test")
@AutoConfigureMockMvc
@Testcontainers
class RegistrationApiTest {
    @Container static final MySQLContainer mysql = new MySQLContainer(DockerImageName.parse("mysql:8.4"));
    @Container @SuppressWarnings("resource") static final GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);
    @Container @SuppressWarnings("resource") static final GenericContainer<?> mailpit = new GenericContainer<>(DockerImageName.parse("axllent/mailpit:v1.32.0")).withExposedPorts(1025, 8025);

    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> mysql.getJdbcUrl()
                + (mysql.getJdbcUrl().contains("?") ? "&" : "?") + "connectionTimeZone=UTC");
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
        registry.add("spring.mail.host", mailpit::getHost);
        registry.add("spring.mail.port", () -> mailpit.getMappedPort(1025));
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired UserAccountRepository users;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired VerificationTokenService tokenService;
    @Autowired UserDetailsService userDetails;
    @Autowired JdbcTemplate jdbc;
    @Autowired StringRedisTemplate redisTemplate;
    @Autowired SessionRepository<?> sessions;
    @MockitoSpyBean JavaMailSender mailSender;

    private static final String PASSWORD = "registration-test-password";
    private record CsrfSession(Cookie cookie, String token, String headerName) {}

    private CsrfSession csrf() throws Exception {
        var result = mvc.perform(get("/api/auth/csrf")).andExpect(status().isOk()).andReturn();
        var body = mapper.readTree(result.getResponse().getContentAsString());
        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("HttpOnly");
        String cookiePair = setCookie.substring(0, setCookie.indexOf(';'));
        int separator = cookiePair.indexOf('=');
        return new CsrfSession(new Cookie(cookiePair.substring(0, separator), cookiePair.substring(separator + 1)),
                body.get("token").asString(), body.get("headerName").asString());
    }

    private String email() { return "user-" + UUID.randomUUID() + "@example.com"; }

    private Map<String, String> payload(String email, String role) {
        var fields = new HashMap<>(Map.of("fullName", "Nguyễn Văn A", "email", email, "password", PASSWORD, "accountType", role));
        if (role.equals("employer")) fields.putAll(Map.of("companyName","Công ty tuyển dụng","registrationNumber","0123456789","companyAddress","12 Nguyễn Huệ"));
        return fields;
    }

    private MvcResult register(Map<String, String> body) throws Exception {
        var session = csrf();
        return mvc.perform(post("/api/auth/register").cookie(session.cookie())
                .header(session.headerName(), session.token()).contentType("application/json")
                .content(mapper.writeValueAsString(body))).andReturn();
    }

    private String mailedToken(String email) {
        var captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender, atLeastOnce()).send(captor.capture());
        var mail = captor.getAllValues().stream().filter(message -> Arrays.asList(message.getTo()).contains(email)).findFirst().orElseThrow();
        assertThat(mail.getText()).doesNotContain(PASSWORD);
        var matcher = Pattern.compile("/xac-thuc-email#token=([A-Za-z0-9_-]{43})").matcher(mail.getText());
        assertThat(matcher.find()).isTrue();
        return matcher.group(1);
    }

    private MvcResult verifyToken(String token) throws Exception {
        var session = csrf();
        return mvc.perform(post("/api/auth/verify-email").cookie(session.cookie()).header(session.headerName(), session.token())
                .contentType("application/json").content(mapper.writeValueAsString(Map.of("token", token)))).andReturn();
    }

    @Test void createsPendingAccountHashesPasswordAndSendsRealSmtpMail() throws Exception {
        String email = email();
        var result = register(payload(" " + email.toUpperCase(Locale.ROOT) + " ", "candidate"));
        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        assertThat(result.getResponse().getContentAsString()).contains("\"verificationRequired\":true").doesNotContain(PASSWORD, "passwordHash", "token");
        var user = users.findByEmail(email).orElseThrow();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.PENDING_VERIFICATION);
        assertThat(user.getAccountType()).isEqualTo(AccountType.CANDIDATE);
        assertThat(user.getPasswordHash()).isNotEqualTo(PASSWORD).startsWith("{pbkdf2@SpringSecurity_v5_8}");
        assertThat(passwordEncoder.matches(PASSWORD, user.getPasswordHash())).isTrue();
        assertThat(userDetails.loadUserByUsername(email).isEnabled()).isFalse();
        String token = mailedToken(email);
        String storedHash = jdbc.queryForObject("SELECT token_hash FROM email_verification_tokens WHERE user_id = ?", String.class, user.getId());
        assertThat(storedHash).isEqualTo(tokenService.hash(token)).isNotEqualTo(token);
        assertThat(redisTemplate.keys("jobconnect:sessions:*")).isNotEmpty();
    }

    private long companyId(String email) {
        return jdbc.queryForObject("SELECT c.id FROM companies c JOIN app_users u ON u.id=c.owner_id WHERE u.email=?",Long.class,email);
    }

    private MvcResult reviewCompany(long id, boolean approve) throws Exception {
        String reviewer = "reviewer@example.test";
        if (!users.existsByEmail(reviewer)) {
            var admin = new com.jobconnect.auth.entity.UserAccount("Admin",reviewer,"unused",AccountType.CANDIDATE,java.time.Instant.now());
            admin.verifyEmail(java.time.Instant.now());
            users.saveAndFlush(admin);
        }
        return mvc.perform(post("/api/recruitment/admin/companies/"+id).with(user(reviewer))
                .with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf())
                .contentType("application/json").content(mapper.writeValueAsString(Map.of("approved",approve,"note","Đã đối chiếu")))).andReturn();
    }

    @Test void employerNeedsCompanyApprovalBeforeReceivingAnyActivationEmail() throws Exception {
        String email = email();
        var incomplete = payload(email,"employer"); incomplete.remove("registrationNumber");
        assertThat(register(incomplete).getResponse().getStatus()).isEqualTo(400);
        assertThat(users.existsByEmail(email)).isFalse();
        assertThat(register(payload(email,"employer")).getResponse().getStatus()).isEqualTo(201);
        var id = companyId(email);
        assertThat(users.findByEmail(email).orElseThrow().getStatus()).isEqualTo(AccountStatus.PENDING_COMPANY_REVIEW);
        assertThat(login(csrf(),email,PASSWORD,"employer").getResponse().getContentAsString()).contains("COMPANY_REVIEW_PENDING");
        var session = csrf();
        mvc.perform(post("/api/auth/resend-verification").cookie(session.cookie()).header(session.headerName(),session.token())
                .contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email)))).andExpect(status().is2xxSuccessful());
        verify(mailSender,never()).send(any(SimpleMailMessage.class));
        mvc.perform(get("/api/companies/"+id)).andExpect(status().isNotFound());

        doThrow(new MailSendException("temporary failure")).doCallRealMethod().when(mailSender).send(any(SimpleMailMessage.class));
        assertThat(reviewCompany(id,true).getResponse().getStatus()).isEqualTo(503);
        assertThat(users.findByEmail(email).orElseThrow().getStatus()).isEqualTo(AccountStatus.PENDING_COMPANY_REVIEW);
        assertThat(jdbc.queryForObject("SELECT verified FROM companies WHERE id=?",Boolean.class,id)).isFalse();
        clearInvocations(mailSender);
        assertThat(reviewCompany(id,true).getResponse().getStatus()).isEqualTo(200);
        assertThat(reviewCompany(id,true).getResponse().getStatus()).isEqualTo(400);
        verify(mailSender,times(1)).send(any(SimpleMailMessage.class));
        assertThat(users.findByEmail(email).orElseThrow().getStatus()).isEqualTo(AccountStatus.PENDING_VERIFICATION);
        assertThat(login(csrf(),email,PASSWORD,"employer").getResponse().getStatus()).isEqualTo(403);
        assertThat(verifyToken(mailedToken(email)).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(csrf(),email,PASSWORD,"employer").getResponse().getStatus()).isEqualTo(200);
    }

    @Test void rejectedEmployerReceivesNoActivationAndCannotSignIn() throws Exception {
        String email=email();
        assertThat(register(payload(email,"employer")).getResponse().getStatus()).isEqualTo(201);
        assertThat(reviewCompany(companyId(email),false).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(csrf(),email,PASSWORD,"employer").getResponse().getContentAsString()).contains("COMPANY_REJECTED");
        verify(mailSender,never()).send(any(SimpleMailMessage.class));
    }

    @Test void rejectsDuplicateEmailRegardlessOfCase() throws Exception {
        String email = email();
        assertThat(register(payload(email, "candidate")).getResponse().getStatus()).isEqualTo(201);
        var result = register(payload(email.toUpperCase(Locale.ROOT), "employer"));
        assertThat(result.getResponse().getStatus()).isEqualTo(409);
        assertThat(result.getResponse().getContentAsString()).contains("EMAIL_ALREADY_REGISTERED", "\"email\"").doesNotContain(PASSWORD);
    }

    @Test void rejectsPublicAdminRegistration() throws Exception {
        String email = email();
        var result = register(payload(email, "admin"));
        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("accountType");
        assertThat(users.existsByEmail(email)).isFalse();
        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test void validatesFieldsWithoutEchoingRejectedPassword() throws Exception {
        var result = register(Map.of("fullName", " ", "email", "bad-email", "password", "12345", "accountType", "candidate"));
        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("fullName", "email", "password").doesNotContain("12345");
    }

    @Test void requiresCsrfForRegistration() throws Exception {
        mvc.perform(post("/api/auth/register").contentType("application/json").content(mapper.writeValueAsString(payload(email(), "candidate"))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
    }

    @Test void rejectsTokenFromAnotherSession() throws Exception {
        var first = csrf();
        var second = csrf();
        mvc.perform(post("/api/auth/register").cookie(second.cookie()).header(first.headerName(), first.token())
                .contentType("application/json").content(mapper.writeValueAsString(payload(email(), "candidate"))))
                .andExpect(status().isForbidden());
    }

    @Test void activatesAccountOnlyOnce() throws Exception {
        String email = email();
        assertThat(register(payload(email, "candidate")).getResponse().getStatus()).isEqualTo(201);
        String token = mailedToken(email);
        assertThat(verifyToken(token).getResponse().getStatus()).isEqualTo(200);
        var user = users.findByEmail(email).orElseThrow();
        assertThat(user.getStatus()).isEqualTo(AccountStatus.ACTIVE);
        assertThat(user.getEmailVerifiedAt()).isNotNull();
        assertThat(userDetails.loadUserByUsername(email).isEnabled()).isTrue();
        assertThat(verifyToken(token).getResponse().getStatus()).isEqualTo(400);
    }

    @Test void expiredLinkDoesNotActivateAccount() throws Exception {
        String email = email();
        assertThat(register(payload(email, "candidate")).getResponse().getStatus()).isEqualTo(201);
        String token = mailedToken(email);
        int updated = jdbc.update("UPDATE email_verification_tokens SET expires_at = DATE_SUB(UTC_TIMESTAMP(6), INTERVAL 1 SECOND) WHERE token_hash = ?", tokenService.hash(token));
        assertThat(updated).isEqualTo(1);
        var result = verifyToken(token);
        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("VERIFICATION_TOKEN_EXPIRED");
        assertThat(users.findByEmail(email).orElseThrow().getStatus()).isEqualTo(AccountStatus.PENDING_VERIFICATION);
    }

    @Test void rejectsUnknownVerificationToken() throws Exception {
        assertThat(verifyToken("A".repeat(43)).getResponse().getStatus()).isEqualTo(400);
    }

    @Test void requiresCsrfForVerification() throws Exception {
        mvc.perform(post("/api/auth/verify-email").contentType("application/json").content(mapper.writeValueAsString(Map.of("token", "A".repeat(43)))))
                .andExpect(status().isForbidden());
    }

    @Test void smtpFailureRollsBackAccountAndToken() throws Exception {
        String email = email();
        long tokensBefore = jdbc.queryForObject("SELECT COUNT(*) FROM email_verification_tokens", Long.class);
        doThrow(new MailSendException("Test SMTP failure")).when(mailSender).send(any(SimpleMailMessage.class));
        var result = register(payload(email, "candidate"));
        assertThat(result.getResponse().getStatus()).isEqualTo(503);
        assertThat(result.getResponse().getContentAsString()).contains("MAIL_UNAVAILABLE");
        assertThat(users.existsByEmail(email)).isFalse();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM email_verification_tokens", Long.class)).isEqualTo(tokensBefore);
    }

    @Test void concurrentRegistrationsCreateOneAccount() throws Exception {
        String email = email();
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> call = () -> register(payload(email, "candidate")).getResponse().getStatus();
            var first = executor.submit(call);
            var second = executor.submit(call);
            assertThat(List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS))).containsExactlyInAnyOrder(201, 409);
        }
        assertThat(users.existsByEmail(email)).isTrue();
        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test void concurrentVerificationConsumesTokenOnce() throws Exception {
        String email = email();
        assertThat(register(payload(email, "candidate")).getResponse().getStatus()).isEqualTo(201);
        String token = mailedToken(email);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Integer> call = () -> verifyToken(token).getResponse().getStatus();
            var first = executor.submit(call);
            var second = executor.submit(call);
            assertThat(List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS))).containsExactlyInAnyOrder(200, 400);
        }
    }

    @Test void registrationDoesNotAutomaticallyAuthenticateSession() throws Exception {
        var session = csrf();
        mvc.perform(post("/api/auth/register").cookie(session.cookie()).header(session.headerName(), session.token())
                .contentType("application/json").content(mapper.writeValueAsString(payload(email(), "candidate"))))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/private").cookie(session.cookie())).andExpect(status().isUnauthorized());
    }

    private String activeAccount(String role) throws Exception {
        String email = email();
        assertThat(register(payload(email, role)).getResponse().getStatus()).isEqualTo(201);
        if (role.equals("employer")) assertThat(reviewCompany(companyId(email),true).getResponse().getStatus()).isEqualTo(200);
        assertThat(verifyToken(mailedToken(email)).getResponse().getStatus()).isEqualTo(200);
        return email;
    }

    private MvcResult login(CsrfSession session, String email, String password, String role) throws Exception {
        return mvc.perform(post("/api/auth/login").cookie(session.cookie()).header(session.headerName(), session.token())
                .contentType("application/json").content(mapper.writeValueAsString(
                        Map.of("email", email, "password", password, "accountType", role)))).andReturn();
    }

    private Cookie sessionCookie(MvcResult result) {
        String header = result.getResponse().getHeaders("Set-Cookie").stream()
                .filter(value -> value.startsWith("JOBCONNECT_SESSION=")).findFirst().orElseThrow();
        return new Cookie("JOBCONNECT_SESSION", header.substring(header.indexOf('=') + 1, header.indexOf(';')));
    }

    @Test void loginPersistsRedisSessionRotatesCookieAndNeverStoresCredentials() throws Exception {
        String email = activeAccount("candidate");
        var anonymous = csrf();
        var result = login(anonymous, " " + email.toUpperCase(Locale.ROOT) + " ", PASSWORD, "candidate");
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        var body = mapper.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("user").get("email").asString()).isEqualTo(email);
        assertThat(body.get("user").get("accountType").asString()).isEqualTo("candidate");
        assertThat(result.getResponse().getContentAsString()).doesNotContain(PASSWORD, "passwordHash", "token");
        var authenticated = sessionCookie(result);
        assertThat(authenticated.getValue()).isNotEqualTo(anonymous.cookie().getValue());
        assertThat(result.getResponse().getHeader("Set-Cookie")).contains("HttpOnly", "SameSite=Lax");
        String sessionId = new String(Base64.getDecoder().decode(authenticated.getValue()), StandardCharsets.UTF_8);
        var storedSession = sessions.findById(sessionId);
        assertThat(storedSession).isNotNull();
        var context = (SecurityContext) storedSession.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        assertThat(context.getAuthentication().getCredentials()).isNull();
        assertThat(((UserDetails) context.getAuthentication().getPrincipal()).getPassword()).isNull();
        mvc.perform(get("/api/auth/me").cookie(authenticated)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email)).andExpect(jsonPath("$.fullName").value("Nguyễn Văn A"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        mvc.perform(get("/api/auth/me").cookie(anonymous.cookie())).andExpect(status().isUnauthorized());
    }

    @Test void supportsEmployerLoginWithoutGrantingAdminRole() throws Exception {
        String email = activeAccount("employer");
        var result = login(csrf(), email, PASSWORD, "employer");
        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        mvc.perform(get("/api/auth/me").cookie(sessionCookie(result))).andExpect(status().isOk())
                .andExpect(jsonPath("$.accountType").value("employer"));
    }

    @Test void wrongPasswordAndUnknownEmailHaveSameSafeErrorAndNoAuthenticatedSession() throws Exception {
        String email = activeAccount("candidate");
        var session = csrf();
        var wrong = login(session, email, "incorrect-password", "candidate");
        var unknown = login(csrf(), email(), "incorrect-password", "candidate");
        assertThat(wrong.getResponse().getStatus()).isEqualTo(401);
        assertThat(unknown.getResponse().getStatus()).isEqualTo(401);
        assertThat(wrong.getResponse().getContentAsString()).isEqualTo(unknown.getResponse().getContentAsString())
                .contains("INVALID_CREDENTIALS").doesNotContain("incorrect-password", email);
        mvc.perform(get("/api/auth/me").cookie(session.cookie())).andExpect(status().isUnauthorized());
    }

    @Test void unverifiedAccountCannotLogInAndStatusIsNotRevealedForWrongPassword() throws Exception {
        String email = email();
        assertThat(register(payload(email, "candidate")).getResponse().getStatus()).isEqualTo(201);
        var session = csrf();
        var correct = login(session, email, PASSWORD, "candidate");
        assertThat(correct.getResponse().getStatus()).isEqualTo(403);
        assertThat(correct.getResponse().getContentAsString()).contains("EMAIL_NOT_VERIFIED");
        var wrong = login(session, email, "incorrect-password", "candidate");
        assertThat(wrong.getResponse().getStatus()).isEqualTo(401);
        assertThat(wrong.getResponse().getContentAsString()).contains("INVALID_CREDENTIALS").doesNotContain("EMAIL_NOT_VERIFIED");
        mvc.perform(get("/api/auth/me").cookie(session.cookie())).andExpect(status().isUnauthorized());
    }

    @Test void selectingAnotherRoleCannotAuthenticateOrEscalatePrivileges() throws Exception {
        String email = activeAccount("candidate");
        for (String role : List.of("employer", "admin")) {
            var session = csrf();
            var result = login(session, email, PASSWORD, role);
            assertThat(result.getResponse().getStatus()).isEqualTo(401);
            assertThat(result.getResponse().getContentAsString()).contains("INVALID_CREDENTIALS");
            mvc.perform(get("/api/auth/me").cookie(session.cookie())).andExpect(status().isUnauthorized());
        }
    }

    @Test void loginRequiresCsrfTokenAndMatchingSession() throws Exception {
        String json = mapper.writeValueAsString(Map.of("email", email(), "password", PASSWORD, "accountType", "candidate"));
        mvc.perform(post("/api/auth/login").contentType("application/json").content(json))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        var first = csrf();
        var second = csrf();
        mvc.perform(post("/api/auth/login").cookie(second.cookie()).header(first.headerName(), first.token())
                .contentType("application/json").content(json)).andExpect(status().isForbidden());
    }

    @Test void loginValidatesInputWithoutEchoingPassword() throws Exception {
        var result = login(csrf(), "bad-email", "12345", "superadmin");
        assertThat(result.getResponse().getStatus()).isEqualTo(400);
        assertThat(result.getResponse().getContentAsString()).contains("email", "password", "accountType").doesNotContain("12345");
        var session = csrf();
        mvc.perform(post("/api/auth/login").cookie(session.cookie()).header(session.headerName(), session.token())
                .contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test void currentAccountRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTHENTICATION_REQUIRED"));
    }

    @Test void logoutNeedsFreshCsrfThenInvalidatesAuthenticatedSession() throws Exception {
        var anonymous = csrf();
        var loggedIn = login(anonymous, activeAccount("candidate"), PASSWORD, "candidate");
        assertThat(loggedIn.getResponse().getStatus()).isEqualTo(200);
        var authenticated = sessionCookie(loggedIn);
        mvc.perform(post("/api/auth/logout").cookie(authenticated)).andExpect(status().isForbidden());
        mvc.perform(post("/api/auth/logout").cookie(authenticated).header(anonymous.headerName(), anonymous.token()))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        var refreshed = mvc.perform(get("/api/auth/csrf").cookie(authenticated)).andExpect(status().isOk()).andReturn();
        var fresh = mapper.readTree(refreshed.getResponse().getContentAsString());
        mvc.perform(get("/api/auth/logout").cookie(authenticated)).andExpect(status().isForbidden());
        mvc.perform(get("/api/auth/me").cookie(authenticated)).andExpect(status().isOk());
        mvc.perform(post("/api/auth/logout").cookie(authenticated)
                        .header(fresh.get("headerName").asString(), fresh.get("token").asString()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.message").value("Đã đăng xuất."))
                .andExpect(header().string("Set-Cookie", org.hamcrest.Matchers.containsString("Max-Age=0")));
        mvc.perform(get("/api/auth/me").cookie(authenticated)).andExpect(status().isUnauthorized());
        assertThat(login(csrf(), mapper.readTree(loggedIn.getResponse().getContentAsString()).get("user").get("email").asString(),
                PASSWORD, "candidate").getResponse().getStatus()).isEqualTo(200);
    }

    @Test void loginPreservesSignificantPasswordWhitespace() throws Exception {
        String email = email();
        String password = " " + PASSWORD + " ";
        var body = new HashMap<>(payload(email, "candidate"));
        body.put("password", password);
        assertThat(register(body).getResponse().getStatus()).isEqualTo(201);
        assertThat(verifyToken(mailedToken(email)).getResponse().getStatus()).isEqualTo(200);
        assertThat(login(csrf(), email, PASSWORD, "candidate").getResponse().getStatus()).isEqualTo(401);
        assertThat(login(csrf(), email, password, "candidate").getResponse().getStatus()).isEqualTo(200);
    }

    @Test void deletedCandidateSessionsCannotAccessANewAccountUsingTheSameEmail() throws Exception {
        String email=email();
        var first=new com.jobconnect.auth.entity.UserAccount("Ứng viên",email,passwordEncoder.encode(PASSWORD),AccountType.CANDIDATE,java.time.Instant.now());
        first.verifyEmail(java.time.Instant.now());
        users.saveAndFlush(first);
        var current=sessionCookie(login(csrf(),email,PASSWORD,"candidate"));
        var other=sessionCookie(login(csrf(),email,PASSWORD,"candidate"));
        var csrfResponse=mvc.perform(get("/api/auth/csrf").cookie(current)).andReturn().getResponse();
        var csrfToken=mapper.readTree(csrfResponse.getContentAsString());
        mvc.perform(delete("/api/auth/candidate-account").cookie(current).header(csrfToken.get("headerName").stringValue(),csrfToken.get("token").stringValue())
                .contentType("application/json").content(mapper.writeValueAsString(Map.of("currentPassword",PASSWORD)))).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").cookie(current)).andExpect(status().isUnauthorized());
        var replacement=new com.jobconnect.auth.entity.UserAccount("Tài khoản mới",email,passwordEncoder.encode(PASSWORD),AccountType.CANDIDATE,java.time.Instant.now());
        replacement.verifyEmail(java.time.Instant.now());
        users.saveAndFlush(replacement);
        mvc.perform(get("/api/auth/me").cookie(other)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").cookie(sessionCookie(login(csrf(),email,PASSWORD,"candidate"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(replacement.getId()));
    }
    @Test void passwordRecoveryUsesSingleUseTokensAndRevokesOldSessions() throws Exception {
        String email=activeAccount("candidate");
        var logged=login(csrf(),email,PASSWORD,"candidate");
        assertThat(logged.getResponse().getStatus()).isEqualTo(200);
        var cookie=sessionCookie(logged);var anonymous=csrf();
        mvc.perform(post("/api/auth/forgot-password").cookie(anonymous.cookie()).header(anonymous.headerName(),anonymous.token()).contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email)))).andExpect(status().isOk());
        var captor=ArgumentCaptor.forClass(SimpleMailMessage.class);verify(mailSender,atLeastOnce()).send(captor.capture());
        var mail=captor.getAllValues().stream().filter(m->m.getSubject().equals("Đặt lại mật khẩu JobConnect")).findFirst().orElseThrow();
        var matcher=Pattern.compile("/dat-lai-mat-khau#token=([A-Za-z0-9_-]{43})").matcher(mail.getText());assertThat(matcher.find()).isTrue();String token=matcher.group(1);
        var reset=csrf();var body=mapper.writeValueAsString(Map.of("token",token,"password","new-test-password"));
        mvc.perform(post("/api/auth/reset-password").cookie(reset.cookie()).header(reset.headerName(),reset.token()).contentType("application/json").content(body)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").cookie(cookie)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/reset-password").cookie(reset.cookie()).header(reset.headerName(),reset.token()).contentType("application/json").content(body)).andExpect(status().isBadRequest());
        assertThat(login(csrf(),email,PASSWORD,"candidate").getResponse().getStatus()).isEqualTo(401);
        assertThat(login(csrf(),email,"new-test-password","candidate").getResponse().getStatus()).isEqualTo(200);
    }
    @Test void unknownAndKnownRecoveryEmailsReturnSameMessageAndResendProducesUsableVerification() throws Exception {
        String email=email();assertThat(register(payload(email,"candidate")).getResponse().getStatus()).isEqualTo(201);
        var a=csrf();var known=mvc.perform(post("/api/auth/resend-verification").cookie(a.cookie()).header(a.headerName(),a.token()).contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email)))).andExpect(status().isOk()).andReturn();
        var b=csrf();var unknown=mvc.perform(post("/api/auth/resend-verification").cookie(b.cookie()).header(b.headerName(),b.token()).contentType("application/json").content(mapper.writeValueAsString(Map.of("email",email())))).andExpect(status().isOk()).andReturn();
        assertThat(known.getResponse().getContentAsString()).isEqualTo(unknown.getResponse().getContentAsString());
        var captor=ArgumentCaptor.forClass(SimpleMailMessage.class);verify(mailSender,atLeastOnce()).send(captor.capture());
        var mail=captor.getAllValues().stream().filter(m->Arrays.asList(m.getTo()).contains(email)).reduce((x,y)->y).orElseThrow();
        var token=Pattern.compile("/xac-thuc-email#token=([A-Za-z0-9_-]{43})").matcher(mail.getText());assertThat(token.find()).isTrue();
        assertThat(verifyToken(token.group(1)).getResponse().getStatus()).isEqualTo(200);
    }
}

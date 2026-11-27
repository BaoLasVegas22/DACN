package com.jobconnect.auth;

import com.jobconnect.auth.entity.AccountStatus;
import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.auth.service.VerificationTokenService;
import jakarta.servlet.http.Cookie;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;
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

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class RegistrationApiTest {
    @Container static final MySQLContainer mysql = new MySQLContainer(DockerImageName.parse("mysql:8.4"));
    @Container static final GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);
    @Container static final GenericContainer<?> mailpit = new GenericContainer<>(DockerImageName.parse("axllent/mailpit:v1.32.0")).withExposedPorts(1025, 8025);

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
                body.get("token").asText(), body.get("headerName").asText());
    }

    private String email() { return "user-" + UUID.randomUUID() + "@example.com"; }

    private Map<String, String> payload(String email, String role) {
        return Map.of("fullName", "Nguyễn Văn A", "email", email, "password", PASSWORD, "accountType", role);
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

    @Test void supportsEmployerRegistration() throws Exception {
        String email = email();
        assertThat(register(payload(email, "employer")).getResponse().getStatus()).isEqualTo(201);
        assertThat(users.findByEmail(email).orElseThrow().getAccountType()).isEqualTo(AccountType.EMPLOYER);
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
}

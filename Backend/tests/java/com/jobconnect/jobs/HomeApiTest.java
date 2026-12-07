package com.jobconnect.jobs;

import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.auth.entity.UserAccount;
import com.jobconnect.auth.repository.UserAccountRepository;
import java.sql.Timestamp;
import java.time.Instant;
import jakarta.servlet.http.Cookie;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class HomeApiTest {
    @Container static final MySQLContainer mysql = new MySQLContainer(DockerImageName.parse("mysql:8.4"));
    @Container @SuppressWarnings("resource") static final GenericContainer<?> redis = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);

    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", () -> mysql.getJdbcUrl()
                + (mysql.getJdbcUrl().contains("?") ? "&" : "?") + "connectionTimeZone=UTC");
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        registry.add("spring.data.redis.password", () -> "");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired UserAccountRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired ObjectMapper mapper;
    @Autowired EntityManager entityManager;
    private static final String PASSWORD = "home-api-test-password";
    private record Session(Cookie cookie, String token, String header) {}

    private Cookie responseCookie(org.springframework.test.web.servlet.MvcResult result) {
        String header = result.getResponse().getHeaders("Set-Cookie").stream()
                .filter(value -> value.startsWith("JOBCONNECT_SESSION=")).findFirst().orElseThrow();
        return new Cookie("JOBCONNECT_SESSION", header.substring(header.indexOf('=') + 1, header.indexOf(';')));
    }

    private Session csrf(Cookie cookie) throws Exception {
        var request = get("/api/auth/csrf");
        if (cookie != null) request.cookie(cookie);
        var response = mvc.perform(request).andExpect(status().isOk()).andReturn();
        var body = mapper.readTree(response.getResponse().getContentAsString());
        return new Session(cookie == null ? responseCookie(response) : cookie, body.get("token").asString(), body.get("headerName").asString());
    }

    private Session login(String email, String role) throws Exception {
        var anonymous = csrf(null);
        var response = mvc.perform(post("/api/auth/login").cookie(anonymous.cookie()).header(anonymous.header(), anonymous.token())
                        .contentType("application/json").content(mapper.writeValueAsString(java.util.Map.of(
                                "email", email, "password", PASSWORD, "accountType", role))))
                .andExpect(status().isOk()).andReturn();
        return csrf(responseCookie(response));
    }

    // Fixtures are transaction-scoped to disposable Testcontainers; application startup inserts no recruitment data.
    private void catalog() {
        jdbc.update("INSERT INTO companies(id, name, logo_text) VALUES (1, 'Công ty kiểm thử A', 'A'), (2, 'Công ty kiểm thử B', 'B'), (3, 'Công ty ẩn', 'C')");
        job(1, 1, "Java Developer", "Hà Nội", true, false, true);
        job(2, 1, "React Developer", "TP.HCM", true, false, false);
        job(3, 2, "DevOps Engineer", "Hà Nội", true, false, false);
        job(4, 3, "Java draft", "Đà Nẵng", false, false, true);
        job(5, 3, "Java expired", "Đà Nẵng", true, true, true);
        jdbc.update("INSERT INTO job_skills(job_id, skill, skill_order) VALUES (1, 'Java', 0), (1, 'Spring Boot', 1), (2, 'React', 0), (3, 'Docker', 0), (4, 'Java', 0), (5, 'Java', 0)");
    }

    private void job(long id, long company, String title, String location, boolean published, boolean expired, boolean featured) {
        jdbc.update("INSERT INTO job_postings(id, company_id, title, location, employment_type, salary_min, salary_max, experience_years, description, requirements, benefits, published, featured, created_at, expires_at) VALUES (?, ?, ?, ?, 'Toàn thời gian', 10000000, 20000000, 2, 'Mô tả kiểm thử', 'Yêu cầu kiểm thử', 'Quyền lợi kiểm thử', ?, ?, ?, ?)",
                id, company, title, location, published, featured, Timestamp.from(Instant.now().minusSeconds(3600)),
                Timestamp.from(Instant.now().plusSeconds(expired ? -86400 : 86400)));
    }

    private void account(String email, AccountType type, boolean active) {
        var account = new UserAccount("Tài khoản kiểm thử", email, encoder.encode(PASSWORD), type, Instant.now());
        if (active) account.verifyEmail(Instant.now());
        users.saveAndFlush(account);
    }

    @Test void emptyDatabaseReturnsHonestZeroCountsWithoutSeeding() throws Exception {
        mvc.perform(get("/api/home")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.jobCount").value(0)).andExpect(jsonPath("$.stats.companyCount").value(0))
                .andExpect(jsonPath("$.companies").isEmpty()).andExpect(jsonPath("$.featuredJobs").isEmpty())
                .andExpect(jsonPath("$.locations").isEmpty()).andExpect(jsonPath("$.categories[0].jobCount").value(0));
        mvc.perform(get("/api/jobs")).andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0)).andExpect(jsonPath("$.totalPages").value(0));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM companies", Long.class)).isZero();
    }

    @Test void publicHomeCountsOnlyActiveJobsAndHiringCompaniesAndOrdersFeaturedFirst() throws Exception {
        catalog();
        mvc.perform(get("/api/home")).andExpect(status().isOk())
                .andExpect(jsonPath("$.stats.jobCount").value(3)).andExpect(jsonPath("$.stats.companyCount").value(2))
                .andExpect(jsonPath("$.companies.length()").value(2)).andExpect(jsonPath("$.featuredJobs[0].id").value(1))
                .andExpect(jsonPath("$.featuredJobs.length()").value(3)).andExpect(jsonPath("$.locations.length()").value(2))
                .andExpect(jsonPath("$.categories[?(@.code == 'other')].jobCount").value(org.hamcrest.Matchers.contains(3)))
                .andExpect(jsonPath("$.categories.length()").value(16))
                .andExpect(jsonPath("$.categories[?(@.code == 'marketing')].jobCount").value(org.hamcrest.Matchers.contains(0)))
                .andExpect(jsonPath("$.categories[?(@.code == 'sales')].jobCount").value(org.hamcrest.Matchers.contains(0)));
    }

    @Test void searchMatchesTitleCompanyAndSkillsWithoutDuplicateJobs() throws Exception {
        catalog();
        for (String query : new String[]{" java ", "SPRING BOOT"}) {
            mvc.perform(get("/api/jobs").param("q", query)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.items[0].id").value(1));
        }
        mvc.perform(get("/api/jobs").param("q", "kiểm thử A")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test void searchCombinesLocationCompanyAndKeywordWithStablePagination() throws Exception {
        catalog();
        mvc.perform(get("/api/jobs").param("location", "Hà Nội").param("company", "1").param("q", "Java"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/jobs").param("size", "1").param("page", "1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.page").value(1)).andExpect(jsonPath("$.items[0].id").value(2));
        mvc.perform(get("/api/jobs").param("page", "5")).andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
    }

    @Test void publicFilterOptionsAreEmptyUntilRealJobsExist() throws Exception {
        mvc.perform(get("/api/jobs/filters")).andExpect(status().isOk())
                .andExpect(jsonPath("$.locations").isEmpty()).andExpect(jsonPath("$.skills").isEmpty());
    }

    @Test void filterOptionsUseOnlyActiveJobsAndRankDistinctJobSkills() throws Exception {
        catalog();
        jdbc.update("INSERT INTO job_skills(job_id, skill, skill_order) VALUES (1, 'Java', 2), (2, 'Java', 1), (4, 'Hidden skill', 1), (5, 'Expired skill', 1)");
        mvc.perform(get("/api/jobs/filters")).andExpect(status().isOk())
                .andExpect(jsonPath("$.locations.length()").value(2))
                .andExpect(jsonPath("$.skills[0]").value("Java"))
                .andExpect(jsonPath("$.skills.length()").value(4))
                .andExpect(jsonPath("$.skills", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Hidden skill"))))
                .andExpect(jsonPath("$.skills", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("Expired skill"))));
    }

    @Test void experienceFiltersIncludeExactBoundariesAndComposeWithOtherFilters() throws Exception {
        catalog();
        job(6, 1, "Junior Java", "Hà Nội", true, false, false);
        job(7, 1, "Middle Java", "Hà Nội", true, false, false);
        job(8, 2, "Senior Platform", "Hà Nội", true, false, false);
        jdbc.update("UPDATE job_postings SET experience_years = CASE id WHEN 1 THEN 1 WHEN 2 THEN 2 WHEN 3 THEN 4 WHEN 6 THEN 0 WHEN 7 THEN 3 WHEN 8 THEN 6 ELSE experience_years END");
        String[] levels = {"junior", "mid", "senior"};
        Integer[][] ids = {{1, 6}, {2, 7}, {3, 8}};
        for (int i = 0; i < levels.length; i++) {
            mvc.perform(get("/api/jobs").param("experience", levels[i]).param("size", "20"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                    .andExpect(jsonPath("$.items[*].id", org.hamcrest.Matchers.containsInAnyOrder(ids[i])));
        }
        mvc.perform(get("/api/jobs").param("experience", "senior").param("q", "DevOps").param("location", "Hà Nội").param("company", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.items[0].id").value(3));
    }

    @Test void salarySortingHandlesRangesNullAndZeroAndStaysStableAcrossPages() throws Exception {
        catalog();
        job(6, 1, "Negotiated salary", "Hà Nội", true, false, false);
        job(7, 1, "Zero salary", "Hà Nội", true, false, false);
        job(8, 1, "Equal lower bound", "Hà Nội", true, false, false);
        jdbc.update("UPDATE job_postings SET salary_min = 30000000, salary_max = 45000000 WHERE id IN (1, 8)");
        jdbc.update("UPDATE job_postings SET created_at = '2026-01-01 00:00:00' WHERE id IN (1, 8)");
        jdbc.update("UPDATE job_postings SET salary_min = NULL, salary_max = 20000000 WHERE id = 3");
        jdbc.update("UPDATE job_postings SET salary_min = NULL, salary_max = NULL WHERE id = 6");
        jdbc.update("UPDATE job_postings SET salary_min = 0, salary_max = 0 WHERE id = 7");
        Integer[][] expected = {{8, 1}, {3, 2}, {7, 6}};
        for (int page = 0; page < expected.length; page++) {
            mvc.perform(get("/api/jobs").param("sort", "salary").param("page", String.valueOf(page)).param("size", "2"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(6))
                    .andExpect(jsonPath("$.items[0].id").value(expected[page][0]))
                    .andExpect(jsonPath("$.items[1].id").value(expected[page][1]));
        }
    }

    @Test void wildcardAndSqlLikeInputAreLiteralSearchText() throws Exception {
        catalog();
        for (String query : new String[]{"%", "_", "!", "' OR 1=1 --"}) {
            mvc.perform(get("/api/jobs").param("q", query)).andExpect(status().isOk()).andExpect(jsonPath("$.items").isEmpty());
        }
        job(6, 1, "100% Remote", "Hà Nội", true, false, false);
        mvc.perform(get("/api/jobs").param("q", "%")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.items[0].id").value(6));
    }

    @Test void validatesSearchParametersAndReturnsJsonErrors() throws Exception {
        for (String[] parameter : new String[][]{{"q", "a".repeat(201)}, {"location", "a".repeat(101)}, {"size", "21"},
                {"size", "0"}, {"page", "-1"}, {"page", "10001"}, {"page", "invalid"}, {"company", "0"}, {"company", "invalid"},
                {"experience", "expert"}, {"experience", "a".repeat(11)}, {"sort", "relevance"}, {"sort", "salary;DROP TABLE jobs"}}) {
            mvc.perform(get("/api/jobs").param(parameter[0], parameter[1])).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_PARAMETERS"));
        }
        mvc.perform(get("/api/jobs/not-a-number")).andExpect(status().isBadRequest());
    }

    @Test void detailIsPublicButDraftExpiredAndUnknownJobsAreNotDisclosed() throws Exception {
        catalog();
        mvc.perform(get("/api/jobs/1")).andExpect(status().isOk()).andExpect(jsonPath("$.job.skills[1]").value("Spring Boot"))
                .andExpect(jsonPath("$.description").value("Mô tả kiểm thử"))
                .andExpect(jsonPath("$.job.company.name").value("Công ty kiểm thử A"));
        for (String id : new String[]{"4", "5", "999"}) {
            mvc.perform(get("/api/jobs/" + id)).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("JOB_NOT_FOUND"));
        }
    }

    @Test void savedJobsArePrivateAndMutationsRequireCsrf() throws Exception {
        mvc.perform(get("/api/jobs/saved")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/jobs/1/saved")).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("CSRF_INVALID"));
        mvc.perform(delete("/api/jobs/1/saved")).andExpect(status().isForbidden());
    }

    @Test
    void savesIdempotentlyAndOnlyChangesTheCurrentUsersBookmarks() throws Exception {
        catalog();
        account("candidate@example.com", AccountType.CANDIDATE, true);
        account("other@example.com", AccountType.CANDIDATE, true);
        var first = login("candidate@example.com", "candidate");
        var other = login("other@example.com", "candidate");
        mvc.perform(get("/api/jobs/saved").cookie(first.cookie())).andExpect(status().isOk()).andExpect(content().json("[]"));
        for (int i = 0; i < 2; i++) mvc.perform(put("/api/jobs/1/saved").cookie(first.cookie()).header(first.header(), first.token())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM saved_jobs", Long.class)).isEqualTo(1);
        mvc.perform(get("/api/jobs/saved").cookie(first.cookie())).andExpect(status().isOk()).andExpect(content().json("[1]"));
        mvc.perform(get("/api/jobs/saved").cookie(other.cookie()))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        mvc.perform(delete("/api/jobs/1/saved").cookie(other.cookie()).header(other.header(), other.token())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM saved_jobs", Long.class)).isEqualTo(1);
        for (int i = 0; i < 2; i++) mvc.perform(delete("/api/jobs/1/saved").cookie(first.cookie()).header(first.header(), first.token())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM saved_jobs", Long.class)).isZero();
    }

    @Test
    void employerCannotSaveOrReadCandidateBookmarks() throws Exception {
        account("employer@example.com", AccountType.EMPLOYER, true);
        var session = login("employer@example.com", "employer");
        mvc.perform(get("/api/jobs/saved").cookie(session.cookie())).andExpect(status().isForbidden());
        mvc.perform(put("/api/jobs/1/saved").cookie(session.cookie()).header(session.header(), session.token())).andExpect(status().isForbidden());
    }

    @Test
    void cannotSaveUnavailableJobsAndInactiveAccountsAreRejected() throws Exception {
        catalog();
        account("candidate@example.com", AccountType.CANDIDATE, true);
        var session = login("candidate@example.com", "candidate");
        for (String id : new String[]{"4", "5", "999"}) {
            mvc.perform(put("/api/jobs/" + id + "/saved").cookie(session.cookie()).header(session.header(), session.token())).andExpect(status().isNotFound());
        }
        jdbc.update("UPDATE app_users SET status = 'PENDING_VERIFICATION' WHERE email = ?", "candidate@example.com");
        entityManager.clear();
        mvc.perform(get("/api/jobs/saved").cookie(session.cookie()))
                .andExpect(status().isUnauthorized());
    }
}

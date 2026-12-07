package com.jobconnect.recruitment.service;

import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(properties={"app.ai.enabled=true","app.ai.api-key=test-key","app.ai.monthly-budget-usd=0.05"})
@Testcontainers @AutoConfigureMockMvc @Import(AiBudgetTest.LocalProvider.class)
class AiBudgetTest {
 static final AtomicInteger calls=new AtomicInteger();static final AtomicReference<String> reply=new AtomicReference<>("{}");static final AtomicReference<String> sent=new AtomicReference<>();
 static final HttpServer provider=startProvider();
 static HttpServer startProvider(){try{var server=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);server.createContext("/chat/completions",exchange->{calls.incrementAndGet();sent.set(new String(exchange.getRequestBody().readAllBytes(),StandardCharsets.UTF_8));var body=new ObjectMapper().writeValueAsBytes(Map.of("choices",List.of(Map.of("finish_reason","stop","message",Map.of("content",reply.get()))),"usage",Map.of("prompt_tokens",100,"completion_tokens",100)));exchange.sendResponseHeaders(200,body.length);try(var stream=exchange.getResponseBody()){stream.write(body);}});server.start();return server;}catch(java.io.IOException e){throw new ExceptionInInitializerError(e);}}
 @TestConfiguration static class LocalProvider {@Bean @Primary DeepSeekClient localClient(AiProperties props,ObjectMapper json){return new DeepSeekClient(props,json,URI.create("http://127.0.0.1:"+provider.getAddress().getPort()+"/chat/completions"),Duration.ofSeconds(2));}}
 @AfterAll static void stopProvider(){provider.stop(0);}
 @Container static final MySQLContainer mysql=new MySQLContainer(DockerImageName.parse("mysql:8.4"));
 @SuppressWarnings("resource") // Testcontainers closes this field after the test class.
 @Container static final GenericContainer<?> redis=new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);
 @DynamicPropertySource static void properties(DynamicPropertyRegistry r){r.add("spring.datasource.url",()->mysql.getJdbcUrl()+"?connectionTimeZone=UTC");r.add("spring.datasource.username",mysql::getUsername);r.add("spring.datasource.password",mysql::getPassword);r.add("spring.data.redis.host",redis::getHost);r.add("spring.data.redis.port",()->redis.getMappedPort(6379));r.add("spring.data.redis.password",()->"");}
 @Autowired AiBudgetService budget;@Autowired JdbcTemplate jdbc;@Autowired UserAccountRepository users;@Autowired MockMvc mvc;@Autowired ObjectMapper json;@Autowired com.jobconnect.recruitment.repository.RecruitmentRepository db;
 @BeforeEach void clear(){jdbc.update("DELETE FROM ai_requests");jdbc.update("DELETE FROM ai_monthly_usage");jdbc.update("UPDATE ai_settings SET enabled=TRUE WHERE id=1");calls.set(0);reply.set("{}");}
 String account(){var user=new UserAccount("AI test",UUID.randomUUID()+"@example.test","unused",AccountType.CANDIDATE,Instant.now());user.verifyEmail(Instant.now());return users.saveAndFlush(user).getId();}
 @Test void concurrentUsersCannotOverspendTheMonthlyBudget()throws Exception{
  List<String> owners=new ArrayList<>();for(int i=0;i<8;i++)owners.add(account());List<Future<Boolean>> futures=new ArrayList<>();
  try(var executor=Executors.newFixedThreadPool(8)){for(String owner:owners)futures.add(executor.submit(()->{try{budget.reserve(owner,"chat",100000,4096);return true;}catch(ApiException e){return false;}}));}
  int accepted=0;for(var future:futures)if(future.get())accepted++;
  assertThat(accepted).isEqualTo(1);assertThat(jdbc.queryForObject("SELECT committed_usd FROM ai_monthly_usage",BigDecimal.class)).isLessThanOrEqualTo(new BigDecimal("0.05"));
 }
 @Test void successSettlesUsageWhileUncertainFailuresKeepTheirReservation(){
  String first=budget.reserve(account(),"chat",100000,4096);budget.succeeded(first,new DeepSeekClient.Completion("{}",20,10));
  assertThat(jdbc.queryForObject("SELECT committed_usd FROM ai_monthly_usage",BigDecimal.class)).isLessThan(new BigDecimal("0.001"));
  String second=budget.reserve(account(),"screening",100000,4096);BigDecimal before=jdbc.queryForObject("SELECT committed_usd FROM ai_monthly_usage",BigDecimal.class);budget.failed(second);
  assertThat(jdbc.queryForObject("SELECT committed_usd FROM ai_monthly_usage",BigDecimal.class)).isEqualByComparingTo(before);
  assertThat(jdbc.queryForObject("SELECT status FROM ai_requests WHERE id=?",String.class,second)).isEqualTo("failed");
 }
 @Test void aUserCannotStartOverlappingRequests(){String owner=account();budget.reserve(owner,"chat",500,500);assertThatThrownBy(()->budget.reserve(owner,"chat",500,500)).isInstanceOf(ApiException.class);}
 String email(String id){return jdbc.queryForObject("SELECT email FROM app_users WHERE id=?",String.class,id);}
 long job(String employer){
  long company=db.insert("INSERT INTO companies(name,logo_text,owner_id,verified) VALUES('AI Company','AI',?,TRUE)",employer);
  long job=db.insert("INSERT INTO job_postings(company_id,title,location,employment_type,description,requirements,benefits,experience_years,published,created_at,expires_at) VALUES(?,'Marketing specialist','Hà Nội','Toàn thời gian','Lead campaigns','Marketing','Benefits',2,TRUE,NOW(),DATE_ADD(NOW(),INTERVAL 30 DAY))",company);
  jdbc.update("INSERT INTO job_skills(job_id,skill,skill_order) VALUES(?,'Marketing',0)",job);return job;
 }
 String employer(){String id=account();jdbc.update("UPDATE app_users SET account_type='EMPLOYER' WHERE id=?",id);return id;}
 long application(String candidate,long job,boolean consent){
  var payload=Map.of("name","Private Name","email",email(candidate),"phone","0901234567","title","Marketing","experience","Led campaigns","skills","Marketing");
  return db.insert("INSERT INTO applications(user_id,job_id,full_name,phone,message,resume_snapshot,status,created_at,updated_at,ai_consent) VALUES(?,?,'Private Name','0901234567','',?,'submitted',NOW(),NOW(),?)",candidate,job,json.writeValueAsString(payload),consent);
 }
 @Test void screeningUsesOnlyConsentingOwnedSnapshotsAndNeverChangesHiringState()throws Exception{
  String owner=employer(),candidate=account(),stranger=employer();long job=job(owner),app=application(candidate,job,true);
  reply.set(json.writeValueAsString(Map.of("answer","Có dữ liệu tham khảo","items",List.of(Map.of("applicationId",app,"score",80,"summary","Có kinh nghiệm triển khai chiến dịch","matchedSkills",List.of("Marketing"),"missingSkills",List.of(),"questions",List.of("Bạn đo hiệu quả chiến dịch như thế nào?"),"evidence",List.of("Led campaigns"))))));
  String request=json.writeValueAsString(Map.of("consent",true,"jobId",job,"applicationIds",List.of(app)));
  mvc.perform(post("/api/recruitment/ai/screening").with(user(email(stranger))).with(csrf()).contentType("application/json").content(request)).andExpect(status().isNotFound());assertThat(calls.get()).isZero();
  mvc.perform(post("/api/recruitment/ai/screening").with(user(email(owner))).with(csrf()).contentType("application/json").content(request)).andExpect(status().isOk()).andExpect(jsonPath("$.data.items[0].score").value(80));
  assertThat(sent.get()).doesNotContain("Private Name",email(candidate),"0901234567");assertThat(jdbc.queryForObject("SELECT status FROM applications WHERE id=?",String.class,app)).isEqualTo("submitted");
  jdbc.update("UPDATE applications SET ai_consent=FALSE WHERE id=?",app);
  mvc.perform(post("/api/recruitment/ai/screening").with(user(email(owner))).with(csrf()).contentType("application/json").content(request)).andExpect(status().isForbidden());assertThat(calls.get()).isEqualTo(1);
 }
 @Test void inventedJobIdsAndUnsupportedCvEvidenceAreRejected()throws Exception{
  String candidate=account(),owner=employer();long job=job(owner);jdbc.update("INSERT INTO candidate_profiles(user_id,title,skills) VALUES(?,'Marketing','Marketing')",candidate);
  reply.set("{\"answer\":\"Gợi ý\",\"items\":[{\"jobId\":999999999,\"score\":99,\"reason\":\"Việc không tồn tại\"}]}");
  mvc.perform(post("/api/recruitment/ai/recommendations").with(user(email(candidate))).with(csrf()).contentType("application/json").content("{\"consent\":true}")).andExpect(status().isBadGateway());
  long app=application(candidate,job,true);reply.set(json.writeValueAsString(Map.of("answer","Kết quả","items",List.of(Map.of("applicationId",app,"score",80,"summary","Mô tả","matchedSkills",List.of("Marketing"),"missingSkills",List.of(),"questions",List.of(),"evidence",List.of("Invented employer experience"))))));
  mvc.perform(post("/api/recruitment/ai/screening").with(user(email(owner))).with(csrf()).contentType("application/json").content(json.writeValueAsString(Map.of("consent",true,"jobId",job,"applicationIds",List.of(app))))).andExpect(status().isBadGateway());
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM ai_requests WHERE status='failed'",Integer.class)).isEqualTo(2);
 }
 @Test void candidateChatLinksOnlyExistingPublicJobs()throws Exception{
  String candidate=account(),owner=employer();long job=job(owner);reply.set(json.writeValueAsString(Map.of("answer","Bạn có thể xem việc đang tuyển","jobIds",List.of(job))));
  mvc.perform(post("/api/recruitment/ai/chat").with(user(email(candidate))).with(csrf()).contentType("application/json").content("{\"consent\":true,\"message\":\"Tìm việc Marketing\"}")).andExpect(status().isOk()).andExpect(jsonPath("$.data.jobs[0].id").value(job));
 }
}

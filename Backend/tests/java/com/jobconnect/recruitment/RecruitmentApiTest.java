package com.jobconnect.recruitment;

import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.UserAccountRepository;
import java.time.Instant;
import java.util.*;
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
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.mysql.MySQLContainer;
import org.testcontainers.utility.DockerImageName;
import tools.jackson.databind.ObjectMapper;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties="app.moderator-emails=moderator@example.test")
@AutoConfigureMockMvc @Testcontainers @Transactional
class RecruitmentApiTest {
 @Container static final MySQLContainer mysql=new MySQLContainer(DockerImageName.parse("mysql:8.4"));
 @SuppressWarnings("resource") // Testcontainers closes this field after the test class.
 @Container static final GenericContainer<?> redis=new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);
 @DynamicPropertySource static void properties(DynamicPropertyRegistry r){
  r.add("spring.datasource.url",()->mysql.getJdbcUrl()+"?connectionTimeZone=UTC");r.add("spring.datasource.username",mysql::getUsername);r.add("spring.datasource.password",mysql::getPassword);
  r.add("spring.data.redis.host",redis::getHost);r.add("spring.data.redis.port",()->redis.getMappedPort(6379));r.add("spring.data.redis.password",()->"");
 }
 @Autowired MockMvc mvc; @Autowired JdbcTemplate jdbc; @Autowired UserAccountRepository users; @Autowired PasswordEncoder encoder; @Autowired ObjectMapper mapper;
 String account(String email,AccountType type){var u=new UserAccount("Tài khoản kiểm thử",email,encoder.encode("test-password"),type,Instant.now());u.verifyEmail(Instant.now());return users.saveAndFlush(u).getId();}
 Map<String,Object> resume(){return Map.ofEntries(Map.entry("label","CV Marketing"),Map.entry("template","modern"),Map.entry("name","Nguyễn Minh Anh"),Map.entry("title","Marketing"),Map.entry("email","candidate@example.test"),Map.entry("phone","0901234567"),Map.entry("location","Hà Nội"),Map.entry("summary","Nội dung CV"),Map.entry("experience","Công ty A"),Map.entry("education","Đại học"),Map.entry("skills","Viết nội dung"),Map.entry("isDefault",true));}
 long job(String owner,boolean cvRequired){
  jdbc.update("INSERT INTO companies(id,name,logo_text,owner_id,verified) VALUES(100,'Công ty A','A',?,TRUE)",owner);
  jdbc.update("INSERT INTO job_postings(id,company_id,title,location,employment_type,category_code,job_level,work_mode,cv_required,experience_years,description,requirements,benefits,published,created_at,expires_at) VALUES(100,100,'Chuyên viên Marketing','Hà Nội','Toàn thời gian','marketing','staff','hybrid',?,0,'Mô tả','Yêu cầu','Quyền lợi',TRUE,NOW(),DATE_ADD(NOW(),INTERVAL 30 DAY))",cvRequired);return 100;
 }
 @Test void candidateCanApplyOnceAndOnlyOwnerEmployerReadsSnapshot()throws Exception{
  account("candidate@example.test",AccountType.CANDIDATE);String owner=account("employer@example.test",AccountType.EMPLOYER);account("stranger@example.test",AccountType.EMPLOYER);job(owner,true);
  var cv=mvc.perform(post("/api/recruitment/resumes").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(resume()))).andExpect(status().isCreated()).andReturn();
  long cvId=mapper.readTree(cv.getResponse().getContentAsString()).get("id").asLong();
  var apply=Map.of("jobId",100,"resumeId",cvId,"fullName","Nguyễn Minh Anh","phone","0901234567","message","Xin ứng tuyển");
  var result=mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(apply))).andExpect(status().isCreated()).andReturn();
  long id=mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(apply))).andExpect(status().isConflict());
  mvc.perform(get("/api/recruitment/applications/"+id+"/resume").with(user("stranger@example.test"))).andExpect(status().isNotFound());
  mvc.perform(delete("/api/recruitment/resumes/"+cvId).with(user("candidate@example.test")).with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/applications/"+id+"/resume").with(user("employer@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Nguyễn Minh Anh"));
  mvc.perform(patch("/api/recruitment/applications/"+id).with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"status\":\"hired\"}")).andExpect(status().isForbidden());
 }
 @Test void nonCvJobsAcceptShortApplicationsButAnotherCandidatesResumeIsRejected()throws Exception{
  account("candidate@example.test",AccountType.CANDIDATE);account("other@example.test",AccountType.CANDIDATE);String owner=account("employer@example.test",AccountType.EMPLOYER);job(owner,false);
  var result=mvc.perform(post("/api/recruitment/resumes").with(user("other@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(resume()))).andReturn();
  long id=mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("jobId",100,"resumeId",id,"fullName","Ứng viên","phone","0901234567")))).andExpect(status().isNotFound());
  mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"jobId\":100,\"fullName\":\"Ứng viên\",\"phone\":\"0901234567\"}")).andExpect(status().isCreated());
 }
 @Test void companyAndJobMustBeReviewedBeforePublicationAndAdminCannotBeSelfAssigned()throws Exception{
  account("employer@example.test",AccountType.EMPLOYER);account("moderator@example.test",AccountType.EMPLOYER);
  mvc.perform(get("/api/recruitment/admin").with(user("employer@example.test"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/recruitment/admin").with(user("moderator@example.test"))).andExpect(status().isOk());
  var company=Map.of("name","Công ty kiểm thử","logoText","CT","industry","Marketing","size","10–50 nhân viên","address","Hà Nội","website","https://example.com","introduction","Giới thiệu doanh nghiệp");
  var result=mvc.perform(put("/api/recruitment/company").with(user("employer@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(company))).andExpect(status().isOk()).andReturn();
  long id=mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
  assertThat(jdbc.queryForObject("SELECT verified FROM companies WHERE id=?",Boolean.class,id)).isFalse();
  mvc.perform(post("/api/recruitment/admin/companies/"+id).with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"approved\":true}")).andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT verified FROM companies WHERE id=?",Boolean.class,id)).isTrue();
 }

 @Test void reviewedPostingFlowsThroughApplicationInterviewAndNotifications() throws Exception {
  account("candidate@example.test",AccountType.CANDIDATE);String owner=account("employer@example.test",AccountType.EMPLOYER);account("moderator@example.test",AccountType.EMPLOYER);
  jdbc.update("INSERT INTO companies(id,name,logo_text,owner_id,verified) VALUES(101,'Công ty A','A',?,TRUE)",owner);
  var posting=new LinkedHashMap<String,Object>();posting.put("title","Chuyên viên Marketing");posting.put("location","Hà Nội");posting.put("employmentType","Toàn thời gian");posting.put("salaryMin",10000000);posting.put("salaryMax",20000000);posting.put("experienceYears",0);posting.put("category","marketing");posting.put("level","staff");posting.put("workMode","hybrid");posting.put("cvRequired",false);posting.put("skills",List.of("Viết nội dung"));posting.put("description","Mô tả công việc");posting.put("requirements","Yêu cầu");posting.put("benefits","Quyền lợi");posting.put("expiresAt",Instant.now().plusSeconds(86400).toString());
  var created=mvc.perform(post("/api/recruitment/jobs").with(user("employer@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(posting))).andExpect(status().isCreated()).andReturn();
  long jobId=mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(get("/api/jobs/"+jobId)).andExpect(status().isNotFound());
  mvc.perform(post("/api/recruitment/jobs/"+jobId+"/submit").with(user("employer@example.test")).with(csrf())).andExpect(status().isOk());
  mvc.perform(post("/api/recruitment/admin/jobs/"+jobId).with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"approved\":true}")).andExpect(status().isOk());
  mvc.perform(get("/api/jobs").param("category","marketing").param("workMode","hybrid").param("salaryMin","15000000")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1));
  mvc.perform(get("/api/jobs").param("category","sales")).andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
  var applied=mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("jobId",jobId,"fullName","Ứng viên","phone","0901234567")))).andExpect(status().isCreated()).andReturn();
  long id=mapper.readTree(applied.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(patch("/api/recruitment/applications/"+id).with(user("employer@example.test")).with(csrf()).contentType("application/json").content("{\"status\":\"reviewing\"}")).andExpect(status().isOk());
  var interview=mvc.perform(post("/api/recruitment/applications/"+id+"/interviews").with(user("employer@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("startsAt",Instant.now().plusSeconds(7200).toString(),"location","Văn phòng Hà Nội","note","Mang theo hồ sơ")))).andExpect(status().isOk()).andReturn();
  long interviewId=mapper.readTree(interview.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(patch("/api/recruitment/interviews/"+interviewId).with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"status\":\"accepted\"}")).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/interviews").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$[0].status").value("accepted"));
  mvc.perform(get("/api/recruitment/notifications").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
 }
 @Test void resumesStayPrivateUnlessExplicitlyDiscoverableAndDefaultIsUnique() throws Exception {
  String candidate=account("candidate@example.test",AccountType.CANDIDATE);String employer=account("employer@example.test",AccountType.EMPLOYER);
  jdbc.update("INSERT INTO companies(name,logo_text,owner_id,verified) VALUES('Công ty A','A',?,TRUE)",employer);
  var first=mvc.perform(post("/api/recruitment/resumes").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(resume()))).andExpect(status().isCreated()).andReturn();
  long id=mapper.readTree(first.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(get("/api/recruitment/resumes/"+id).with(user("employer@example.test"))).andExpect(status().isNotFound());
  mvc.perform(get("/api/recruitment/candidates").with(user("employer@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
  jdbc.update("INSERT INTO candidate_profiles(user_id,searchable) VALUES(?,TRUE)",candidate);
  mvc.perform(get("/api/recruitment/resumes/"+id).with(user("employer@example.test"))).andExpect(status().isOk());
  mvc.perform(post("/api/recruitment/resumes").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(resume()))).andExpect(status().isCreated());
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM resumes WHERE user_id=? AND is_default=TRUE",Integer.class,candidate)).isEqualTo(1);
 }
 @Test void notificationPagesKeepOlderItemsReachableAndRejectInvalidPages()throws Exception{
  String owner=account("candidate@example.test",AccountType.CANDIDATE);
  for(int i=0;i<101;i++)jdbc.update("INSERT INTO notifications(user_id,message,target_type,target_id,created_at) VALUES(?,?,'job',1,NOW())",owner,"Thông báo "+i);
  mvc.perform(get("/api/recruitment/notifications").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(100));
  mvc.perform(get("/api/recruitment/notifications").param("page","1").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].message").value("Thông báo 0"));
  mvc.perform(get("/api/recruitment/notifications").param("page","-1").with(user("candidate@example.test"))).andExpect(status().isBadRequest());
 }

 @Test void pdfUploadsAreBoundedPrivateAndApplicationKeepsTheSubmittedFile()throws Exception{
  account("candidate@example.test",AccountType.CANDIDATE);String employer=account("employer@example.test",AccountType.EMPLOYER);account("stranger@example.test",AccountType.CANDIDATE);job(employer,true);
  var invalid=new org.springframework.mock.web.MockMultipartFile("file","cv.pdf","application/pdf","not a PDF".getBytes(java.nio.charset.StandardCharsets.UTF_8));
  mvc.perform(multipart("/api/recruitment/resumes/upload").file(invalid).with(user("candidate@example.test")).with(csrf())).andExpect(status().isBadRequest());
  var oversized=new org.springframework.mock.web.MockMultipartFile("file","cv.pdf","application/pdf",new byte[2*1024*1024+1]);
  mvc.perform(multipart("/api/recruitment/resumes/upload").file(oversized).with(user("candidate@example.test")).with(csrf())).andExpect(status().isBadRequest());
  byte[] bytes="%PDF-1.4\n%%EOF\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
  var file=new org.springframework.mock.web.MockMultipartFile("file","cv.pdf","application/pdf",bytes);
  var uploaded=mvc.perform(multipart("/api/recruitment/resumes/upload").file(file).with(user("candidate@example.test")).with(csrf())).andExpect(status().isCreated()).andExpect(jsonPath("$.hasPdf").value(true)).andReturn();
  long resumeId=mapper.readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(get("/api/recruitment/resumes/"+resumeId+"/file").with(user("stranger@example.test"))).andExpect(status().isNotFound());
  mvc.perform(get("/api/recruitment/resumes/"+resumeId+"/file").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(header().string("X-Content-Type-Options","nosniff")).andExpect(content().bytes(bytes));
  var applied=mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("jobId",100,"resumeId",resumeId,"fullName","Ứng viên","phone","0901234567")))).andExpect(status().isCreated()).andReturn();
  long applicationId=mapper.readTree(applied.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(delete("/api/recruitment/resumes/"+resumeId).with(user("candidate@example.test")).with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/applications/"+applicationId+"/file").with(user("employer@example.test"))).andExpect(status().isOk()).andExpect(content().bytes(bytes));
 }

 @Test void unreadNotificationCountIsOwnedAndUpdatesOnlyForTheRecipient()throws Exception{
  String candidate=account("candidate@example.test",AccountType.CANDIDATE);String stranger=account("stranger@example.test",AccountType.CANDIDATE);
  for(int i=0;i<101;i++)jdbc.update("INSERT INTO notifications(user_id,message,target_type,target_id,created_at) VALUES(?,'Thông báo','job',1,NOW())",candidate);
  jdbc.update("INSERT INTO notifications(user_id,message,target_type,target_id,created_at) VALUES(?,'Riêng tư','job',1,NOW())",stranger);
  long id=jdbc.queryForObject("SELECT MIN(id) FROM notifications WHERE user_id=?",Long.class,candidate);
  mvc.perform(get("/api/recruitment/notifications/unread-count")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/recruitment/notifications/unread-count").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.count").value(101));
  mvc.perform(patch("/api/recruitment/notifications/"+id).with(user("stranger@example.test")).with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/notifications/unread-count").with(user("candidate@example.test"))).andExpect(jsonPath("$.count").value(101));
  mvc.perform(patch("/api/recruitment/notifications/"+id).with(user("candidate@example.test")).with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/notifications/unread-count").with(user("candidate@example.test"))).andExpect(jsonPath("$.count").value(100));
  mvc.perform(get("/api/recruitment/notifications/unread-count").with(user("stranger@example.test"))).andExpect(jsonPath("$.count").value(1));
 }

 @Test void notificationReadFilterRunsBeforePaginationAndKeepsOwnership()throws Exception{
  String owner=account("candidate@example.test",AccountType.CANDIDATE);String other=account("other@example.test",AccountType.CANDIDATE);
  jdbc.update("INSERT INTO notifications(user_id,message,target_type,target_id,created_at,is_read) VALUES(?,'Chưa đọc cũ','job',1,NOW(),FALSE)",owner);
  long id=jdbc.queryForObject("SELECT id FROM notifications WHERE user_id=?",Long.class,owner);
  for(int i=0;i<101;i++)jdbc.update("INSERT INTO notifications(user_id,message,target_type,target_id,created_at,is_read) VALUES(?,'Đã đọc','job',1,NOW(),TRUE)",owner);
  jdbc.update("INSERT INTO notifications(user_id,message,target_type,target_id,created_at,is_read) VALUES(?,'Riêng tư','job',1,NOW(),FALSE)",other);
  mvc.perform(get("/api/recruitment/notifications").param("read","false").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(id));
  mvc.perform(get("/api/recruitment/notifications").param("read","true").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(100));
  mvc.perform(get("/api/recruitment/notifications").param("read","true").param("page","1").with(user("candidate@example.test"))).andExpect(jsonPath("$.length()").value(1));
  mvc.perform(patch("/api/recruitment/notifications/"+id).with(user("candidate@example.test")).with(csrf())).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/notifications").param("read","false").with(user("candidate@example.test"))).andExpect(jsonPath("$.length()").value(0));
  mvc.perform(get("/api/recruitment/notifications").param("read","true").param("page","1").with(user("candidate@example.test"))).andExpect(jsonPath("$.length()").value(2));
 }

 @Test void candidateAvatarIsStoredPrivatelyAndCanBeReplacedAndDeleted()throws Exception{
  account("candidate@example.test",AccountType.CANDIDATE);account("other@example.test",AccountType.CANDIDATE);account("employer@example.test",AccountType.EMPLOYER);
  var image=new java.awt.image.BufferedImage(80,50,java.awt.image.BufferedImage.TYPE_INT_RGB);
  var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",bytes);
  var file=new org.springframework.mock.web.MockMultipartFile("file","avatar.png","image/png",bytes.toByteArray());
  mvc.perform(multipart("/api/recruitment/profile/avatar").file(file).with(user("candidate@example.test"))).andExpect(status().isForbidden());
  mvc.perform(multipart("/api/recruitment/profile/avatar").file(file).with(user("employer@example.test")).with(csrf())).andExpect(status().isForbidden());
  mvc.perform(multipart("/api/recruitment/profile/avatar").file(file).with(user("candidate@example.test")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.avatarUrl").value("/api/recruitment/profile/avatar?v=1"));
  var loaded=mvc.perform(get("/api/recruitment/profile/avatar").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(content().contentType("image/jpeg")).andExpect(header().string("Cache-Control",org.hamcrest.Matchers.containsString("no-store"))).andReturn();
  var stored=javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(loaded.getResponse().getContentAsByteArray()));
  assertThat(stored.getWidth()).isEqualTo(50);assertThat(stored.getHeight()).isEqualTo(50);
  mvc.perform(get("/api/recruitment/profile/avatar").with(user("other@example.test"))).andExpect(status().isNotFound());
  mvc.perform(get("/api/recruitment/profile/avatar")).andExpect(status().isUnauthorized());
  mvc.perform(multipart("/api/recruitment/profile/avatar").file(file).with(user("candidate@example.test")).with(csrf())).andExpect(jsonPath("$.avatarUrl").value("/api/recruitment/profile/avatar?v=2"));
  mvc.perform(get("/api/recruitment/me").with(user("candidate@example.test"))).andExpect(jsonPath("$.avatarUrl").value("/api/recruitment/profile/avatar?v=2"));
  mvc.perform(delete("/api/recruitment/profile/avatar").with(user("candidate@example.test")).with(csrf())).andExpect(status().isOk()).andExpect(jsonPath("$.avatarUrl").value(""));
  mvc.perform(get("/api/recruitment/profile/avatar").with(user("candidate@example.test"))).andExpect(status().isNotFound());
 }
 @Test void avatarRejectsDisguisedFilesOversizedFilesAndOversizedDimensions()throws Exception{
  account("candidate@example.test",AccountType.CANDIDATE);
  for(byte[] bytes:List.of("<svg xmlns='http://www.w3.org/2000/svg'></svg>".getBytes(java.nio.charset.StandardCharsets.UTF_8),new byte[2*1024*1024+1])){
   var file=new org.springframework.mock.web.MockMultipartFile("file","avatar.jpg","image/jpeg",bytes);
   mvc.perform(multipart("/api/recruitment/profile/avatar").file(file).with(user("candidate@example.test")).with(csrf())).andExpect(status().isBadRequest());
  }
  var image=new java.awt.image.BufferedImage(4097,1,java.awt.image.BufferedImage.TYPE_INT_RGB);var bytes=new java.io.ByteArrayOutputStream();javax.imageio.ImageIO.write(image,"png",bytes);
  mvc.perform(multipart("/api/recruitment/profile/avatar").file(new org.springframework.mock.web.MockMultipartFile("file","wide.png","image/png",bytes.toByteArray())).with(user("candidate@example.test")).with(csrf())).andExpect(status().isBadRequest());
 }

 @Test void onlyCandidatesCanDeleteTheirOwnAccountAndTheirApplicationsBecomeAnonymous()throws Exception{
  String email="candidate@example.test";
  String candidate=account(email,AccountType.CANDIDATE);
  String other=account("other@example.test",AccountType.CANDIDATE);
  String employer=account("employer@example.test",AccountType.EMPLOYER);
  long job=job(employer,false);
  jdbc.update("INSERT INTO applications(user_id,job_id,full_name,phone,message,resume_snapshot,pdf_snapshot,status,created_at,updated_at,ai_consent) VALUES(?,?,'Tên riêng','123','Thư riêng','{}',X'01','shortlisted',NOW(),NOW(),TRUE)",candidate,job);
  long app=jdbc.queryForObject("SELECT id FROM applications WHERE user_id=?",Long.class,candidate);
  jdbc.update("INSERT INTO interviews(application_id,starts_at,location,note,status) VALUES(?,DATE_ADD(NOW(),INTERVAL 1 DAY),'VP','','accepted')",app);
  jdbc.update("INSERT INTO candidate_profiles(user_id,avatar) VALUES(?,X'01')",candidate);
  jdbc.update("INSERT INTO resumes(user_id,name,payload,updated_at) VALUES(?,'CV','{}',NOW())",candidate);
  jdbc.update("INSERT INTO saved_jobs(user_id,job_id) VALUES(?,?),(?,?)",candidate,job,other,job);
  jdbc.update("INSERT INTO recruitment_audit(user_id,action,target_id,created_at) VALUES(?,'application.submitted',?,NOW())",candidate,String.valueOf(app));
  String path="/api/auth/candidate-account", body=mapper.writeValueAsString(Map.of("currentPassword","test-password"));
  mvc.perform(delete(path).with(user(email)).contentType("application/json").content(body)).andExpect(status().isForbidden());
  mvc.perform(delete(path).with(user("employer@example.test")).with(csrf()).contentType("application/json").content(body)).andExpect(status().isForbidden());
  mvc.perform(delete(path).with(user(email)).with(csrf()).contentType("application/json").content("{\"currentPassword\":\"wrong\"}")).andExpect(status().isBadRequest());
  assertThat(jdbc.queryForObject("SELECT status FROM applications WHERE id=?",String.class,app)).isEqualTo("shortlisted");
  mvc.perform(delete(path).with(user(email)).with(csrf()).contentType("application/json").content(body)).andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM app_users WHERE id=?",Integer.class,candidate)).isZero();
  for(String table:List.of("saved_jobs","candidate_profiles","resumes"))assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM "+table+" WHERE user_id=?",Integer.class,candidate)).isZero();
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM saved_jobs WHERE user_id=?",Integer.class,other)).isOne();
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM applications WHERE id=? AND user_id IS NULL AND full_name='Ứng viên đã xóa tài khoản' AND phone='' AND message='' AND status='withdrawn' AND resume_snapshot IS NULL AND pdf_snapshot IS NULL AND ai_consent=FALSE",Integer.class,app)).isOne();
  assertThat(jdbc.queryForObject("SELECT status FROM interviews WHERE application_id=?",String.class,app)).isEqualTo("cancelled");
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM notifications WHERE user_id=? AND target_id=?",Integer.class,employer,app)).isOne();
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM recruitment_audit WHERE user_id IS NULL AND target_id=?",Integer.class,String.valueOf(app))).isOne();
 }
 @Test void currentPasswordIsRequiredAndChangingItRevokesOldCredentials()throws Exception{
  String id=account("candidate@example.test",AccountType.CANDIDATE);
  mvc.perform(post("/api/auth/change-password").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"currentPassword\":\"wrong-password\",\"password\":\"new-password\"}")).andExpect(status().isBadRequest());
  assertThat(jdbc.queryForObject("SELECT credential_version FROM app_users WHERE id=?",Integer.class,id)).isZero();
  mvc.perform(post("/api/auth/change-password").with(user("candidate@example.test")).contentType("application/json").content("{\"currentPassword\":\"test-password\",\"password\":\"new-password\"}")).andExpect(status().isForbidden());
  mvc.perform(post("/api/auth/change-password").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"currentPassword\":\"test-password\",\"password\":\"  new-password  \"}")).andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT credential_version FROM app_users WHERE id=?",Integer.class,id)).isEqualTo(1);
  assertThat(encoder.matches("  new-password  ",jdbc.queryForObject("SELECT password_hash FROM app_users WHERE id=?",String.class,id))).isTrue();
 }
 @Test void aiCannotRunUntilConfiguredAndCandidateControlsApplicationConsent()throws Exception{
  account("candidate@example.test",AccountType.CANDIDATE);String owner=account("employer@example.test",AccountType.EMPLOYER);job(owner,false);
  mvc.perform(get("/api/recruitment/ai/status").with(user("candidate@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.available").value(false));
  mvc.perform(post("/api/recruitment/ai/recommendations").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"consent\":true}")).andExpect(status().isServiceUnavailable());
  mvc.perform(post("/api/recruitment/ai/chat").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"consent\":false,\"message\":\"Gợi ý việc làm\"}")).andExpect(status().isBadRequest());
  var result=mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"jobId\":100,\"fullName\":\"Ứng viên\",\"phone\":\"0901234567\"}")).andExpect(status().isCreated()).andReturn();
  long id=mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
  mvc.perform(patch("/api/recruitment/applications/"+id+"/ai-consent").with(user("employer@example.test")).with(csrf()).contentType("application/json").content("{\"enabled\":true}")).andExpect(status().isForbidden());
  account("stranger@example.test",AccountType.CANDIDATE);
  mvc.perform(patch("/api/recruitment/applications/"+id+"/ai-consent").with(user("stranger@example.test")).with(csrf()).contentType("application/json").content("{\"enabled\":true}")).andExpect(status().isNotFound());
  mvc.perform(patch("/api/recruitment/applications/"+id+"/ai-consent").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"enabled\":true}")).andExpect(status().isOk());
  mvc.perform(get("/api/recruitment/applications").with(user("candidate@example.test"))).andExpect(jsonPath("$[0].aiConsent").value(true));
 }
 @Test void roleChangesCannotGrantAdminRightsOrStrandExistingRecruitmentData()throws Exception{
  account("moderator@example.test",AccountType.EMPLOYER);String candidate=account("candidate@example.test",AccountType.CANDIDATE);
  mvc.perform(patch("/api/recruitment/admin/users/"+candidate+"/role").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"accountType\":\"admin\"}")).andExpect(status().isBadRequest());
  jdbc.update("INSERT INTO candidate_profiles(user_id,title) VALUES(?,'Marketing')",candidate);
  mvc.perform(patch("/api/recruitment/admin/users/"+candidate+"/role").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"accountType\":\"employer\"}")).andExpect(status().isBadRequest());
  String empty=account("empty@example.test",AccountType.CANDIDATE);
  mvc.perform(patch("/api/recruitment/admin/users/"+empty+"/role").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"accountType\":\"employer\"}")).andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT credential_version FROM app_users WHERE id=?",Integer.class,empty)).isEqualTo(1);
 }
 @Test void employerDashboardCountsOnlyOwnedRecruitmentData()throws Exception{
  String owner=account("employer@example.test",AccountType.EMPLOYER);account("stranger@example.test",AccountType.EMPLOYER);account("candidate@example.test",AccountType.CANDIDATE);job(owner,false);
  mvc.perform(post("/api/recruitment/applications").with(user("candidate@example.test")).with(csrf()).contentType("application/json").content("{\"jobId\":100,\"fullName\":\"Ứng viên\",\"phone\":\"0901234567\"}")).andExpect(status().isCreated());
  mvc.perform(get("/api/recruitment/dashboard").with(user("candidate@example.test"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/recruitment/dashboard").with(user("employer@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.totals.liveJobs").value(1)).andExpect(jsonPath("$.totals.applications").value(1)).andExpect(jsonPath("$.monthly.length()").value(6)).andExpect(jsonPath("$.recent[0].fullName").value("Ứng viên"));
  mvc.perform(get("/api/recruitment/dashboard").with(user("stranger@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.totals.applications").value(0)).andExpect(jsonPath("$.recent.length()").value(0));
 }
 @Test void moderatorCanManageCatalogWithoutDeletingJobHistory()throws Exception{
  account("moderator@example.test",AccountType.EMPLOYER);String owner=account("employer@example.test",AccountType.EMPLOYER);job(owner,false);
  mvc.perform(get("/api/recruitment/admin/catalog").with(user("employer@example.test"))).andExpect(status().isForbidden());
  var created=mvc.perform(post("/api/recruitment/admin/catalog").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"type\":\"category\",\"name\":\"Dịch vụ khách hàng\"}")).andExpect(status().isCreated()).andReturn();
  String code=mapper.readTree(created.getResponse().getContentAsString()).get("code").stringValue();
  mvc.perform(post("/api/recruitment/admin/catalog").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"type\":\"category\",\"name\":\"dịch vụ khách hàng\"}")).andExpect(status().isConflict());
  mvc.perform(patch("/api/recruitment/admin/catalog/category/"+code).with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"enabled\":false}")).andExpect(status().isOk());
  assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM job_categories WHERE code=?",Integer.class,code)).isEqualTo(1);
  mvc.perform(post("/api/recruitment/admin/catalog").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"type\":\"skill\",\"name\":\"Chăm sóc khách hàng\"}")).andExpect(status().isCreated());
  mvc.perform(get("/api/recruitment/admin/catalog").with(user("moderator@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.skills.length()").value(1));
  mvc.perform(get("/api/jobs/100")).andExpect(status().isOk());
  mvc.perform(post("/api/recruitment/admin/catalog").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(Map.of("type","skill","name","x".repeat(81))))).andExpect(status().isBadRequest());
  mvc.perform(patch("/api/recruitment/admin/catalog/category/marketing").with(user("moderator@example.test")).with(csrf()).contentType("application/json").content("{\"enabled\":false}")).andExpect(status().isOk());
  mvc.perform(get("/api/jobs/filters")).andExpect(status().isOk()).andExpect(jsonPath("$.categories[?(@.code=='marketing')].active").value(org.hamcrest.Matchers.contains(false)));
  var posting=new LinkedHashMap<String,Object>();posting.put("title","Marketing");posting.put("location","Hà Nội");posting.put("employmentType","Toàn thời gian");posting.put("experienceYears",0);posting.put("category","marketing");posting.put("level","staff");posting.put("workMode","onsite");posting.put("cvRequired",false);posting.put("skills",List.of());posting.put("description","Mô tả");posting.put("requirements","Yêu cầu");posting.put("benefits","Quyền lợi");posting.put("expiresAt",Instant.now().plusSeconds(864000).toString());
  mvc.perform(post("/api/recruitment/jobs").with(user("employer@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(posting))).andExpect(status().isBadRequest());
  mvc.perform(put("/api/recruitment/jobs/100").with(user("employer@example.test")).with(csrf()).contentType("application/json").content(mapper.writeValueAsString(posting))).andExpect(status().isOk());
 }
 @Test void administratorStatisticsUsersAndActivityUseRealDataAndValidatedFilters()throws Exception{
  String moderator=account("moderator@example.test",AccountType.EMPLOYER);account("candidate@example.test",AccountType.CANDIDATE);String employer=account("employer@example.test",AccountType.EMPLOYER);job(employer,false);
  jdbc.update("INSERT INTO recruitment_audit(user_id,action,target_id,created_at) VALUES(?,'job.saved','100',NOW())",moderator);
  mvc.perform(get("/api/recruitment/admin/statistics").with(user("candidate@example.test"))).andExpect(status().isForbidden());
  mvc.perform(get("/api/recruitment/admin/statistics").with(user("moderator@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.totals.users").value(3)).andExpect(jsonPath("$.totals.liveJobs").value(1)).andExpect(jsonPath("$.monthly.length()").value(6));
  mvc.perform(get("/api/recruitment/admin/users").param("q","candidate@").param("accountType","candidate").with(user("moderator@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.items[0].email").value("candidate@example.test"));
  mvc.perform(get("/api/recruitment/admin/users").param("page","-1").with(user("moderator@example.test"))).andExpect(status().isBadRequest());
  mvc.perform(get("/api/recruitment/admin/users").param("status","invalid").with(user("moderator@example.test"))).andExpect(status().isBadRequest());
  mvc.perform(get("/api/recruitment/admin/activity").with(user("moderator@example.test"))).andExpect(status().isOk()).andExpect(jsonPath("$.items[0].fullName").value("Tài khoản kiểm thử")).andExpect(jsonPath("$.total").value(1));
 }

}

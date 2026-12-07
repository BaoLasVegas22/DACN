package com.jobconnect.recruitment.service;

import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.service.RegistrationService;
import com.jobconnect.auth.repository.UserAccountRepository;
import com.jobconnect.common.ApiException;
import com.jobconnect.recruitment.dto.RecruitmentRequests.*;
import com.jobconnect.recruitment.repository.RecruitmentRepository;
import java.time.*;
import java.sql.Timestamp;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service @Transactional
public class RecruitmentService {
 private final RegistrationService registration;
 private final RecruitmentRepository db; private final UserAccountRepository users; private final ObjectMapper json; private final Set<String> moderators;
 public RecruitmentService(RecruitmentRepository db,UserAccountRepository users,ObjectMapper json,@Value("${app.moderator-emails:}") String emails,RegistrationService registration){
  this.registration=registration;
  this.db=db;this.users=users;this.json=json;moderators=new HashSet<>();for(String e:emails.split(","))if(!e.isBlank())moderators.add(e.trim().toLowerCase(Locale.ROOT));
 }
 private ApiException error(HttpStatus status,String code,String message){return new ApiException(status,code,message);}
 private ApiException missing(){return error(HttpStatus.NOT_FOUND,"NOT_FOUND","Không tìm thấy dữ liệu hoặc bạn không có quyền truy cập.");}
 private void require(boolean condition,String message){if(!condition)throw error(HttpStatus.BAD_REQUEST,"INVALID_PARAMETERS",message);}
 UserAccount account(String email){return users.findByEmail(email).filter(u->u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->error(HttpStatus.UNAUTHORIZED,"AUTHENTICATION_REQUIRED","Vui lòng đăng nhập."));}
 UserAccount role(String email,AccountType type){var u=account(email);if(u.getAccountType()!=type)throw error(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Tài khoản không có quyền thực hiện thao tác này.");return u;}
 private int offset(int page,int size){require(page>=0&&page<=10000,"Trang không hợp lệ.");return page*size;}
 public boolean moderator(String email){return moderators.contains(email.toLowerCase(Locale.ROOT));}
 UserAccount admin(String email){var u=account(email);if(!moderator(email))throw error(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Chỉ quản trị viên được truy cập.");return u;}
 private String text(String s){return s==null?"":s.trim();}
 private long number(Map<String,Object> row,String key){return ((Number)row.get(key)).longValue();}
 private boolean flag(Map<String,Object> row,String key){Object v=row.get(key);return Boolean.TRUE.equals(v)||(v instanceof Number n&&n.intValue()!=0);}
 void audit(UserAccount u,String action,Object id){db.insert("INSERT INTO recruitment_audit(user_id,action,target_id,created_at) VALUES(?,?,?,?)",u.getId(),action,id.toString(),Instant.now());}
 private void notify(String user,String message,String type,long id){db.insert("INSERT INTO notifications(user_id,message,target_type,target_id,created_at) VALUES(?,?,?,?,?)",user,message,type,id,Instant.now());}
 public Map<String,Object> me(String email){
  var u=account(email);var result=new LinkedHashMap<String,Object>();result.put("id",u.getId());result.put("fullName",u.getFullName());result.put("email",u.getEmail());result.put("accountType",u.getAccountType().name().toLowerCase(Locale.ROOT));result.put("moderator",moderator(email));result.put("avatarUrl","");
  result.putAll(db.find("SELECT IF(avatar IS NULL,'',CONCAT('/api/recruitment/profile/avatar?v=',avatar_version)) AS avatarUrl,title,phone,location,COALESCE(summary,'') AS summary,COALESCE(skills,'') AS skills,searchable,job_alerts AS jobAlerts,alert_category AS alertCategory,alert_location AS alertLocation,alert_keyword AS alertKeyword FROM candidate_profiles WHERE user_id=?",u.getId()).orElse(Map.of("title","","phone","","location","","summary","","skills","","searchable",false,"jobAlerts",false,"alertCategory","","alertLocation","","alertKeyword","")));
  return result;
 }
 public Map<String,Object> profile(String email,Profile p){
  var u=role(email,AccountType.CANDIDATE);require(!p.fullName().isBlank(),"Vui lòng nhập họ tên.");
  if(!text(p.alertCategory()).isEmpty())category(p.alertCategory());
  db.update("UPDATE app_users SET full_name=? WHERE id=?",p.fullName().trim(),u.getId());
  db.update("INSERT INTO candidate_profiles(user_id,title,phone,location,summary,skills,searchable,job_alerts,alert_category,alert_location,alert_keyword) VALUES(?,?,?,?,?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE title=VALUES(title),phone=VALUES(phone),location=VALUES(location),summary=VALUES(summary),skills=VALUES(skills),searchable=VALUES(searchable),job_alerts=VALUES(job_alerts),alert_category=VALUES(alert_category),alert_location=VALUES(alert_location),alert_keyword=VALUES(alert_keyword)",u.getId(),text(p.title()),text(p.phone()),text(p.location()),text(p.summary()),text(p.skills()),p.searchable(),p.jobAlerts(),text(p.alertCategory()),text(p.alertLocation()),text(p.alertKeyword()));
  // JPA's identity map still holds the old name until the next request.
  var result=me(email);result.put("fullName",p.fullName().trim());return result;
 }
 public Map<String,Object> saveAvatar(String email,MultipartFile file){
  var u=role(email,AccountType.CANDIDATE);
  require(file.getSize()>0&&file.getSize()<=2*1024*1024,"Ảnh đại diện không được vượt quá 2 MB.");
  byte[] image=avatarImage(file);
  db.update("INSERT INTO candidate_profiles(user_id,avatar,avatar_version) VALUES(?,?,1) ON DUPLICATE KEY UPDATE avatar=VALUES(avatar),avatar_version=avatar_version+1",u.getId(),image);
  return me(email);
 }
 public Map<String,Object> deleteAvatar(String email){
  var u=role(email,AccountType.CANDIDATE);
  db.update("UPDATE candidate_profiles SET avatar=NULL,avatar_version=avatar_version+1 WHERE user_id=?",u.getId());
  return me(email);
 }
 public byte[] avatar(String email){
  var u=role(email,AccountType.CANDIDATE);
  return db.find("SELECT avatar FROM candidate_profiles WHERE user_id=? AND avatar IS NOT NULL",u.getId()).map(row->(byte[])row.get("avatar")).orElseThrow(()->error(HttpStatus.NOT_FOUND,"AVATAR_NOT_FOUND","Bạn chưa có ảnh đại diện."));
 }
 private byte[] avatarImage(MultipartFile file){
  try(var source=file.getInputStream();var input=javax.imageio.ImageIO.createImageInputStream(source)){
   require(input!=null,"Chọn ảnh JPG hoặc PNG hợp lệ.");
   var readers=javax.imageio.ImageIO.getImageReaders(input);
   require(readers.hasNext(),"Chọn ảnh JPG hoặc PNG hợp lệ.");
   var reader=readers.next();
   try{
    require(List.of("jpeg","jpg","png").contains(reader.getFormatName().toLowerCase(Locale.ROOT)),"Chỉ hỗ trợ ảnh JPG hoặc PNG.");
    reader.setInput(input,true,true);
    int width=reader.getWidth(0),height=reader.getHeight(0);
    require(width>0&&height>0&&width<=4096&&height<=4096,"Kích thước ảnh tối đa 4096 × 4096 điểm ảnh.");
    var image=reader.read(0);
    require(image!=null,"Không thể đọc ảnh. Hãy chọn ảnh khác.");
    int square=Math.min(width,height),edge=Math.min(512,square),x=(width-square)/2,y=(height-square)/2;
    var normalized=new java.awt.image.BufferedImage(edge,edge,java.awt.image.BufferedImage.TYPE_INT_RGB);
    var graphics=normalized.createGraphics();
    try{
     graphics.setColor(java.awt.Color.WHITE);graphics.fillRect(0,0,edge,edge);
     graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
     graphics.drawImage(image,0,0,edge,edge,x,y,x+square,y+square,null);
    }finally{graphics.dispose();}
    var output=new java.io.ByteArrayOutputStream();
    require(javax.imageio.ImageIO.write(normalized,"jpeg",output),"Không thể xử lý ảnh. Hãy chọn ảnh khác.");
    return output.toByteArray();
   }finally{reader.dispose();}
  }catch(java.io.IOException|IllegalArgumentException e){throw error(HttpStatus.BAD_REQUEST,"INVALID_AVATAR","Ảnh không hợp lệ hoặc bị hỏng. Hãy chọn ảnh JPG/PNG khác.");}
 }
 public List<Map<String,Object>> resumes(String email){var u=role(email,AccountType.CANDIDATE);return db.list("SELECT id,name AS label,is_default AS isDefault,(pdf IS NOT NULL) AS hasPdf,updated_at AS updatedAt FROM resumes WHERE user_id=? ORDER BY is_default DESC,updated_at DESC,id DESC LIMIT 50",u.getId());}
 private Map<String,Object> ownedResume(UserAccount u,long id){return db.find("SELECT id,user_id,payload,is_default,pdf FROM resumes WHERE id=? AND user_id=? FOR UPDATE",id,u.getId()).orElseThrow(this::missing);}
 public Map<String,Object> resume(String email,long id){
  var u=account(email);var r=db.find("SELECT r.payload,r.pdf IS NOT NULL AS hasPdf,r.is_default AS isDefault,r.name AS label FROM resumes r LEFT JOIN candidate_profiles p ON p.user_id=r.user_id WHERE r.id=? AND (r.user_id=? OR (p.searchable=TRUE AND r.is_default=TRUE AND EXISTS(SELECT 1 FROM companies c WHERE c.owner_id=? AND c.verified=TRUE)))",id,u.getId(),u.getAccountType()==AccountType.EMPLOYER?u.getId():"").orElseThrow(this::missing);
  var result=new LinkedHashMap<>(json.readValue((String)r.get("payload"),new TypeReference<Map<String,Object>>() {}));result.put("id",id);result.put("hasPdf",r.get("hasPdf"));result.put("isDefault",r.get("isDefault"));result.put("label",r.get("label"));return result;
 }
 public Map<String,Object> saveResume(String email,Long id,Resume cv){
  var u=role(email,AccountType.CANDIDATE);
  // Lock the account so simultaneous saves cannot create two default resumes.
  db.find("SELECT id FROM app_users WHERE id=? FOR UPDATE",u.getId()).orElseThrow(this::missing);
  if(id!=null)ownedResume(u,id);
  var existing=resumes(email);require(id!=null||existing.size()<50,"Bạn có thể lưu tối đa 50 CV.");
  boolean isDefault=cv.isDefault()||existing.isEmpty()||(id!=null&&flag(ownedResume(u,id),"is_default"));
  if(isDefault)db.update("UPDATE resumes SET is_default=FALSE WHERE user_id=?",u.getId());
  if(id==null)id=db.insert("INSERT INTO resumes(user_id,name,payload,is_default,updated_at) VALUES(?,?,?,?,?)",u.getId(),cv.label().trim(),json.writeValueAsString(cv),isDefault,Instant.now());
  else db.update("UPDATE resumes SET name=?,payload=?,is_default=?,updated_at=? WHERE id=? AND user_id=?",cv.label().trim(),json.writeValueAsString(cv),isDefault,Timestamp.from(Instant.now()),id,u.getId());
  return resume(email,id);
 }
 public void deleteResume(String email,long id){var u=role(email,AccountType.CANDIDATE);db.find("SELECT id FROM app_users WHERE id=? FOR UPDATE",u.getId());boolean wasDefault=flag(ownedResume(u,id),"is_default");db.update("DELETE FROM resumes WHERE id=? AND user_id=?",id,u.getId());if(wasDefault)db.update("UPDATE resumes SET is_default=TRUE WHERE user_id=? ORDER BY updated_at DESC,id DESC LIMIT 1",u.getId());}
 public Map<String,Object> upload(String email,MultipartFile file){
  var u=role(email,AccountType.CANDIDATE);require(file.getSize()>5&&file.getSize()<=2*1024*1024,"CV phải là PDF và không quá 2 MB.");
  byte[] bytes;try{bytes=file.getBytes();}catch(java.io.IOException e){throw error(HttpStatus.BAD_REQUEST,"INVALID_FILE","Không thể đọc tệp CV.");}
  require(new String(bytes,0,5,java.nio.charset.StandardCharsets.US_ASCII).equals("%PDF-"),"Chỉ chấp nhận tệp PDF hợp lệ.");
  var cv=new Resume("CV PDF","modern",u.getFullName(),"Hồ sơ ứng tuyển",u.getEmail(),"","","","","","",false);
  var saved=saveResume(email,null,cv);db.update("UPDATE resumes SET pdf=? WHERE id=?",bytes,saved.get("id"));return resume(email,number(saved,"id"));
 }
 public byte[] resumeFile(String email,long id){resume(email,id);return (byte[])db.find("SELECT pdf FROM resumes WHERE id=?",id).orElseThrow(this::missing).get("pdf");}
 public Map<String,Object> company(String email){var u=role(email,AccountType.EMPLOYER);return db.find("SELECT id,name,logo_text AS logoText,industry,size,address,website,COALESCE(introduction,'') AS introduction,verified,review_status AS reviewStatus,review_note AS reviewNote FROM companies WHERE owner_id=?",u.getId()).orElse(null);}
 public Map<String,Object> saveCompany(String email,Company c){
  var u=role(email,AccountType.EMPLOYER);require(text(c.website()).isEmpty()||text(c.website()).matches("https?://[^\\s]+"),"Website phải bắt đầu bằng http:// hoặc https://.");
  db.find("SELECT id FROM app_users WHERE id=? FOR UPDATE",u.getId());var owned=company(email);
  if(owned==null)db.insert("INSERT INTO companies(owner_id,name,logo_text,industry,size,address,website,introduction,verified) VALUES(?,?,?,?,?,?,?,?,FALSE)",u.getId(),c.name().trim(),c.logoText().trim(),c.industry().trim(),c.size().trim(),c.address().trim(),text(c.website()),c.introduction().trim());
  else {db.update("UPDATE companies SET name=?,logo_text=?,industry=?,size=?,address=?,website=?,introduction=?,verified=FALSE,review_status='submitted',review_note='' WHERE owner_id=?",c.name().trim(),c.logoText().trim(),c.industry().trim(),c.size().trim(),c.address().trim(),text(c.website()),c.introduction().trim(),u.getId());db.update("UPDATE job_postings SET published=FALSE,review_status='submitted' WHERE company_id=? AND published=TRUE",owned.get("id"));}
  audit(u,"company.submitted",company(email).get("id"));return company(email);
 }
 private Map<String,Object> ownedJob(String email,long id){var u=role(email,AccountType.EMPLOYER);return db.find("SELECT j.*,c.owner_id,c.verified FROM job_postings j JOIN companies c ON c.id=j.company_id WHERE j.id=? AND c.owner_id=? FOR UPDATE",id,u.getId()).orElseThrow(this::missing);}
 public List<Map<String,Object>> jobs(String email,int page){
  int start=offset(page,100);var u=role(email,AccountType.EMPLOYER);
  var rows=db.list("SELECT j.id,j.title,j.location,j.category_code AS category,j.employment_type AS employmentType,j.job_level AS level,j.work_mode AS workMode,j.salary_min AS salaryMin,j.salary_max AS salaryMax,j.experience_years AS experienceYears,j.description,j.requirements,j.benefits,j.cv_required AS cvRequired,j.published,j.review_status AS reviewStatus,j.review_note AS reviewNote,j.expires_at AS expiresAt,(SELECT COUNT(*) FROM applications a WHERE a.job_id=j.id) AS applicationCount FROM job_postings j JOIN companies c ON c.id=j.company_id WHERE c.owner_id=? ORDER BY j.created_at DESC,j.id DESC LIMIT 100 OFFSET ?",u.getId(),start);
  if(rows.isEmpty())return rows;
  var placeholders=String.join(",",Collections.nCopies(rows.size(),"?"));
  var skills=db.list("SELECT job_id,skill FROM job_skills WHERE job_id IN ("+placeholders+") ORDER BY skill_order",rows.stream().map(r->r.get("id")).toArray());
  for(var row:rows)row.put("skills",skills.stream().filter(skill->skill.get("job_id").equals(row.get("id"))).map(skill->skill.get("skill")).toList());
  return rows;
 }

 private void category(String code){require(db.find("SELECT code FROM job_categories WHERE code=?",code).isPresent(),"Ngành nghề không hợp lệ.");}
 public Map<String,Object> saveJob(String email,Long id,Posting p){
  var u=role(email,AccountType.EMPLOYER);var c=company(email);require(c!=null,"Vui lòng tạo hồ sơ công ty trước.");category(p.category());
  boolean activeCategory=flag(db.find("SELECT active FROM job_categories WHERE code=?",p.category()).orElseThrow(this::missing),"active");
  require(activeCategory||(id!=null&&p.category().equals(ownedJob(email,id).get("category_code"))),"Ngành nghề này đang được ẩn. Hãy chọn ngành nghề đang hoạt động.");
  require(p.salaryMin()==null||p.salaryMax()==null||p.salaryMin()<=p.salaryMax(),"Khoảng lương không hợp lệ.");
  if(id==null)id=db.insert("INSERT INTO job_postings(company_id,title,location,employment_type,salary_min,salary_max,experience_years,description,requirements,benefits,published,featured,created_at,expires_at,category_code,job_level,work_mode,cv_required,review_status) VALUES(?,?,?,?,?,?,?,?,?,?,FALSE,FALSE,?,?,?,?,?,?,'draft')",c.get("id"),p.title().trim(),p.location().trim(),p.employmentType(),p.salaryMin(),p.salaryMax(),p.experienceYears(),p.description().trim(),p.requirements().trim(),p.benefits().trim(),Instant.now(),Timestamp.from(p.expiresAt()),p.category(),p.level(),p.workMode(),p.cvRequired());
  else {ownedJob(email,id);db.update("UPDATE job_postings SET title=?,location=?,employment_type=?,salary_min=?,salary_max=?,experience_years=?,description=?,requirements=?,benefits=?,published=FALSE,review_status='draft',review_note='',expires_at=?,category_code=?,job_level=?,work_mode=?,cv_required=? WHERE id=?",p.title().trim(),p.location().trim(),p.employmentType(),p.salaryMin(),p.salaryMax(),p.experienceYears(),p.description().trim(),p.requirements().trim(),p.benefits().trim(),Timestamp.from(p.expiresAt()),p.category(),p.level(),p.workMode(),p.cvRequired(),id);db.update("DELETE FROM job_skills WHERE job_id=?",id);}
  int order=0;for(String skill:p.skills())db.update("INSERT INTO job_skills(job_id,skill,skill_order) VALUES(?,?,?)",id,skill.trim(),order++);
  audit(u,"job.saved",id);return Map.of("id",id);
 }
 public void jobAction(String email,long id,boolean submit){var j=ownedJob(email,id);if(submit){require(flag(j,"verified"),"Công ty cần được xác minh trước khi gửi duyệt tin.");require(Instant.parse(j.get("expires_at").toString()).isAfter(Instant.now()),"Tin đã hết hạn.");}db.update("UPDATE job_postings SET published=FALSE,review_status=? WHERE id=?",submit?"submitted":"closed",id);audit(account(email),submit?"job.submitted":"job.closed",id);}
 public Map<String,Object> apply(String email,Apply a){
  var u=role(email,AccountType.CANDIDATE);
  var j=db.find("SELECT j.id,j.cv_required,c.owner_id FROM job_postings j JOIN companies c ON c.id=j.company_id WHERE j.id=? AND j.published=TRUE AND (j.expires_at IS NULL OR j.expires_at>?) FOR UPDATE",a.jobId(),Timestamp.from(Instant.now())).orElseThrow(this::missing);
  require(a.resumeId()!=null||!flag(j,"cv_required"),"Vui lòng chọn CV để ứng tuyển công việc này.");
  String snapshot=null;byte[] pdf=null;if(a.resumeId()!=null){var cv=ownedResume(u,a.resumeId());snapshot=(String)cv.get("payload");pdf=(byte[])cv.get("pdf");}
  long id;try{id=db.insert("INSERT INTO applications(user_id,job_id,full_name,phone,message,resume_snapshot,pdf_snapshot,status,created_at,updated_at,ai_consent) VALUES(?,?,?,?,?,?,?,'submitted',?,?,?)",u.getId(),a.jobId(),a.fullName().trim(),a.phone().trim(),text(a.message()),snapshot,pdf,Instant.now(),Instant.now(),a.aiConsent());}catch(DuplicateKeyException e){throw error(HttpStatus.CONFLICT,"ALREADY_APPLIED","Bạn đã ứng tuyển công việc này. Xem lại trong Đơn ứng tuyển.");}
  if(j.get("owner_id")!=null)notify(j.get("owner_id").toString(),"Bạn có hồ sơ ứng tuyển mới.","application",id);
  audit(u,"application.submitted",id);return Map.of("id",id,"message","Đã gửi đơn ứng tuyển.");
 }
 private Map<String,Object> application(String email,long id){var u=account(email);return db.find("SELECT a.*,c.owner_id,j.title AS jobTitle FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE a.id=? AND (a.user_id=? OR c.owner_id=?) FOR UPDATE",id,u.getId(),u.getId()).orElseThrow(this::missing);}
 public List<Map<String,Object>> applications(String email,int page){int start=offset(page,100);var u=account(email);return db.list("SELECT a.id,a.job_id AS jobId,j.title AS jobTitle,c.name AS company,a.full_name AS fullName,a.phone,a.message,a.status,a.ai_consent AS aiConsent,a.created_at AS createdAt,(a.resume_snapshot IS NOT NULL) AS hasResume,(a.pdf_snapshot IS NOT NULL) AS hasPdf FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE "+(u.getAccountType()==AccountType.CANDIDATE?"a.user_id=?":"c.owner_id=?")+" ORDER BY a.created_at DESC,a.id DESC LIMIT 100 OFFSET ?",u.getId(),start);}
 public void applicationConsent(String email,long id,boolean enabled){var u=role(email,AccountType.CANDIDATE);if(db.update("UPDATE applications SET ai_consent=? WHERE id=? AND user_id=?",enabled,id,u.getId())!=1)throw missing();audit(u,enabled?"application.ai_consent_granted":"application.ai_consent_revoked",id);}
 public Map<String,Object> applicationResume(String email,long id){var a=application(email,id);if(a.get("resume_snapshot")==null)return null;return json.readValue((String)a.get("resume_snapshot"),new TypeReference<Map<String,Object>>() {});}
 public byte[] applicationFile(String email,long id){return (byte[])application(email,id).get("pdf_snapshot");}
 public void applicationStatus(String email,long id,String next){
  var u=account(email);var a=application(email,id);String current=(String)a.get("status");boolean candidate=u.getId().equals(a.get("user_id"));
  if(candidate){if(!next.equals("withdrawn"))throw error(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Ứng viên chỉ có thể rút đơn.");require(!List.of("hired","rejected","withdrawn").contains(current),"Đơn không thể rút ở trạng thái hiện tại.");}
  else {var transitions=Map.of("submitted",List.of("reviewing","shortlisted","rejected"),"reviewing",List.of("shortlisted","rejected"),"shortlisted",List.of("hired","rejected"));require(transitions.getOrDefault(current,List.of()).contains(next),"Không thể chuyển trạng thái như yêu cầu.");}
  db.update("UPDATE applications SET status=?,updated_at=? WHERE id=?",next,Timestamp.from(Instant.now()),id);
  if(candidate||next.equals("rejected")||next.equals("hired"))db.update("UPDATE interviews SET status='cancelled' WHERE application_id=? AND status IN ('pending','accepted')",id);
  String target=candidate?Objects.toString(a.get("owner_id"),""):(String)a.get("user_id");if(!target.isEmpty())notify(target,"Đơn ứng tuyển đã chuyển sang trạng thái: "+Map.of("withdrawn","Đã rút","reviewing","Đang xem xét","shortlisted","Đã chọn","rejected","Chưa phù hợp","hired","Đã tuyển").get(next),"application",id);audit(u,"application."+next,id);
 }
 public Map<String,Object> interview(String email,long applicationId,Interview r){
  var u=role(email,AccountType.EMPLOYER);var a=application(email,applicationId);require(u.getId().equals(a.get("owner_id")),"Bạn không sở hữu tin tuyển dụng này.");require(List.of("reviewing","shortlisted").contains(a.get("status")),"Hãy xem xét hoặc chọn hồ sơ trước khi mời phỏng vấn.");
  long id=db.insert("INSERT INTO interviews(application_id,starts_at,location,note,status) VALUES(?,?,?,?,'pending')",applicationId,Timestamp.from(r.startsAt()),r.location().trim(),text(r.note()));notify(a.get("user_id").toString(),"Bạn có lời mời phỏng vấn mới.","interview",id);audit(u,"interview.created",id);return Map.of("id",id);
 }
 public List<Map<String,Object>> interviews(String email,int page){int start=offset(page,100);var u=account(email);return db.list("SELECT i.id,i.application_id AS applicationId,j.title AS jobTitle,c.name AS company,a.full_name AS fullName,i.starts_at AS startsAt,i.location,i.note,i.status FROM interviews i JOIN applications a ON a.id=i.application_id JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE "+(u.getAccountType()==AccountType.CANDIDATE?"a.user_id=?":"c.owner_id=?")+" ORDER BY i.starts_at DESC,i.id DESC LIMIT 100 OFFSET ?",u.getId(),start);}
 public void interviewStatus(String email,long id,String next){var u=account(email);var i=db.find("SELECT application_id,status FROM interviews WHERE id=? FOR UPDATE",id).orElseThrow(this::missing);var a=application(email,number(i,"application_id"));boolean candidate=u.getId().equals(a.get("user_id"));require(candidate?List.of("accepted","declined").contains(next):next.equals("cancelled"),"Phản hồi phỏng vấn không hợp lệ.");require(candidate?i.get("status").equals("pending"):List.of("pending","accepted").contains(i.get("status")),"Lịch phỏng vấn đã được phản hồi hoặc hủy.");db.update("UPDATE interviews SET status=? WHERE id=?",next,id);String target=Objects.toString(a.get(candidate?"owner_id":"user_id"),"");if(!target.isEmpty())notify(target,"Lịch phỏng vấn đã được cập nhật: "+Map.of("accepted","Đã xác nhận","declined","Đã từ chối","cancelled","Đã hủy").get(next),"interview",id);audit(u,"interview."+next,id);}
 public List<Map<String,Object>> notifications(String email,int page,Boolean read){int start=offset(page,100);var u=account(email);return db.list("SELECT id,message,target_type AS targetType,target_id AS targetId,is_read AS isRead,created_at AS createdAt FROM notifications WHERE user_id=? AND (? IS NULL OR is_read=?) ORDER BY created_at DESC,id DESC LIMIT 100 OFFSET ?",u.getId(),read,read,start);}
 public long unreadNotifications(String email){var u=account(email);return number(db.find("SELECT COUNT(*) AS count FROM notifications WHERE user_id=? AND is_read=FALSE",u.getId()).orElseThrow(this::missing),"count");}
 public void readNotification(String email,long id){var u=account(email);db.update("UPDATE notifications SET is_read=TRUE WHERE id=? AND user_id=?",id,u.getId());}
 public void report(String email,Report r){var u=account(email);require(db.find("SELECT id FROM job_postings WHERE id=? AND published=TRUE",r.jobId()).isPresent(),"Tin tuyển dụng không tồn tại.");try{db.insert("INSERT INTO job_reports(user_id,job_id,reason,created_at) VALUES(?,?,?,?)",u.getId(),r.jobId(),r.reason().trim(),Instant.now());}catch(DuplicateKeyException e){throw error(HttpStatus.CONFLICT,"ALREADY_REPORTED","Bạn đã báo cáo tin này.");}}
 public List<Map<String,Object>> candidates(String email,String keyword,int page){int start=offset(page,50);role(email,AccountType.EMPLOYER);var c=company(email);require(c!=null&&flag(c,"verified"),"Công ty cần được xác minh để tìm hồ sơ công khai.");require(keyword.length()<=100,"Từ khóa quá dài.");return db.list("SELECT u.full_name AS fullName,p.title,p.location,COALESCE(p.skills,'') AS skills,COALESCE(p.summary,'') AS summary,r.id AS resumeId FROM candidate_profiles p JOIN app_users u ON u.id=p.user_id JOIN resumes r ON r.user_id=u.id AND r.is_default=TRUE WHERE p.searchable=TRUE AND u.status='ACTIVE' AND (LOCATE(LOWER(?),LOWER(CONCAT(p.title,' ',COALESCE(p.skills,''))))>0) ORDER BY r.updated_at DESC,r.id DESC LIMIT 50 OFFSET ?",keyword.trim(),start);}
 public Map<String,Object> moderation(String email,int page){admin(email);int start=offset(page,100);return Map.of(
  "companies",db.list("SELECT c.id,c.name,c.industry,c.address,c.website,c.introduction,c.registration_number AS registrationNumber,u.full_name AS contactName,u.email AS contactEmail,u.status AS accountStatus FROM companies c JOIN app_users u ON u.id=c.owner_id WHERE c.verified=FALSE AND c.review_status='submitted' ORDER BY c.id DESC LIMIT 100 OFFSET ?",start),
  "jobs",db.list("SELECT j.id,j.title,c.name AS company,j.description,j.requirements,j.benefits,j.review_note AS reviewNote FROM job_postings j JOIN companies c ON c.id=j.company_id WHERE j.review_status='submitted' ORDER BY j.id DESC LIMIT 100 OFFSET ?",start),
  "reports",db.list("SELECT r.id,r.job_id AS jobId,j.title,r.reason,r.status FROM job_reports r JOIN job_postings j ON j.id=r.job_id WHERE r.status='open' ORDER BY r.id DESC LIMIT 100 OFFSET ?",start),
  "users",db.list("SELECT id,full_name AS fullName,email,account_type AS accountType,status FROM app_users ORDER BY created_at DESC,id DESC LIMIT 100 OFFSET ?",start),
  "audit",db.list("SELECT action,target_id AS targetId,created_at AS createdAt FROM recruitment_audit ORDER BY id DESC LIMIT 100 OFFSET ?",start));}
 public void reviewCompany(String email,long id,Review r){var u=admin(email);var c=db.find("SELECT owner_id,review_status FROM companies WHERE id=? AND owner_id IS NOT NULL FOR UPDATE",id).orElseThrow(this::missing);
  var owner=users.lockById(c.get("owner_id").toString()).orElseThrow(this::missing);
  if(owner.getEmailVerifiedAt()==null)require("submitted".equals(c.get("review_status")), "Hồ sơ công ty này đã được xử lý.");
  if(owner.getStatus()==AccountStatus.PENDING_COMPANY_REVIEW){
   owner.reviewCompanyRegistration(r.approved());
   if(r.approved())registration.sendActivation(owner);
  }
  db.update("UPDATE companies SET verified=?,review_status=?,review_note=? WHERE id=?",r.approved(),r.approved()?"approved":"rejected",text(r.note()),id);if(!r.approved())db.update("UPDATE job_postings SET published=FALSE,review_status='rejected',review_note=? WHERE company_id=?",text(r.note()),id);notify(c.get("owner_id").toString(),r.approved()?"Hồ sơ công ty đã được xác minh.":"Hồ sơ công ty cần được cập nhật. "+text(r.note()),"company",id);audit(u,r.approved()?"company.verified":"company.rejected",id);}
 public void reviewJob(String email,long id,Review r){
  var u=admin(email);var j=db.find("SELECT j.*,c.verified,c.owner_id FROM job_postings j JOIN companies c ON c.id=j.company_id WHERE j.id=? FOR UPDATE",id).orElseThrow(this::missing);
  if(r.approved()){require(j.get("review_status").equals("submitted"),"Chỉ tin đã gửi duyệt mới có thể xuất bản.");require(flag(j,"verified"),"Công ty chưa được xác minh.");require(j.get("expires_at")!=null&&Instant.parse(j.get("expires_at").toString()).isAfter(Instant.now()),"Tin đã hết hạn.");}
  db.update("UPDATE job_postings SET published=?,review_status=?,review_note=? WHERE id=?",r.approved(),r.approved()?"published":"rejected",text(r.note()),id);
  if(j.get("owner_id")!=null)notify(j.get("owner_id").toString(),r.approved()?"Tin tuyển dụng đã được xuất bản.":"Tin tuyển dụng chưa được duyệt. "+text(r.note()),"job",id);
  if(r.approved())for(var p:db.list("SELECT user_id FROM candidate_profiles WHERE job_alerts=TRUE AND (alert_category='' OR alert_category=?) AND (alert_location='' OR alert_location=?) AND (alert_keyword='' OR LOCATE(LOWER(alert_keyword),LOWER(?))>0)",j.get("category_code"),j.get("location"),j.get("title")))notify(p.get("user_id").toString(),"Việc làm mới: "+j.get("title"),"job",id);
  audit(u,r.approved()?"job.published":"job.rejected",id);
 }
 public void resolveReport(String email,long id){var u=admin(email);require(db.update("UPDATE job_reports SET status='resolved' WHERE id=? AND status='open'",id)==1,"Báo cáo đã được xử lý hoặc không tồn tại.");audit(u,"report.resolved",id);}
 public void enableUser(String email,String id,boolean enabled){var u=admin(email);require(!u.getId().equals(id),"Không thể tự khóa tài khoản quản trị.");require(db.update("UPDATE app_users SET status=? WHERE id=? AND email_verified_at IS NOT NULL",enabled?"ACTIVE":"SUSPENDED",id)==1,"Chỉ thay đổi trạng thái tài khoản đã xác thực.");audit(u,enabled?"user.enabled":"user.suspended",id);}
}

package com.jobconnect.recruitment.service;

import com.jobconnect.auth.entity.AccountType;
import com.jobconnect.common.ApiException;
import com.jobconnect.recruitment.repository.RecruitmentRepository;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service @Transactional
public class WorkspaceService {
 private final RecruitmentService access;
 private final RecruitmentRepository db;
 public WorkspaceService(RecruitmentService access,RecruitmentRepository db){this.access=access;this.db=db;}
 private ApiException invalid(String message){return new ApiException(HttpStatus.BAD_REQUEST,"INVALID_PARAMETERS",message);}
 private String clean(String value){String text=value==null?"":value.trim();if(text.length()>100)throw invalid("Nhập tối đa 100 ký tự.");return text;}
 private long count(String sql,Object...args){return ((Number)db.find(sql,args).orElseThrow().values().iterator().next()).longValue();}
 private int offset(int page){if(page<0||page>10000)throw invalid("Trang không hợp lệ.");return page*20;}
 private Map<String,Object> page(List<Map<String,Object>> items,long total,int page){return Map.of("items",items,"total",total,"totalPages",(total+19)/20,"page",page,"size",20);}
 private List<Map<String,Object>> monthly(String owner){
  YearMonth first=YearMonth.now(ZoneOffset.UTC).minusMonths(5);
  String scope=owner==null?"":" AND c.owner_id=?";
  var args=new ArrayList<Object>();args.add(Timestamp.from(first.atDay(1).atStartOfDay(ZoneOffset.UTC).toInstant()));if(owner!=null)args.add(owner);
  var rows=db.list("SELECT DATE_FORMAT(a.created_at,'%Y-%m') AS month,COUNT(*) AS applications FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE a.created_at>=?"+scope+" GROUP BY month",args.toArray());
  var result=new ArrayList<Map<String,Object>>();
  for(int i=0;i<6;i++){String month=first.plusMonths(i).toString();long total=rows.stream().filter(r->month.equals(r.get("month"))).mapToLong(r->((Number)r.get("applications")).longValue()).sum();result.add(Map.of("month",month,"applications",total));}
  return result;
 }
 @Transactional(readOnly=true) public Map<String,Object> dashboard(String email){
  String owner=access.role(email,AccountType.EMPLOYER).getId();var now=Timestamp.from(Instant.now());
  var totals=Map.of("liveJobs",count("SELECT COUNT(*) FROM job_postings j JOIN companies c ON c.id=j.company_id WHERE c.owner_id=? AND j.published=TRUE AND (j.expires_at IS NULL OR j.expires_at>?)",owner,now),
   "applications",count("SELECT COUNT(*) FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE c.owner_id=?",owner),
   "shortlisted",count("SELECT COUNT(*) FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE c.owner_id=? AND a.status='shortlisted'",owner),
   "upcoming",count("SELECT COUNT(*) FROM interviews i JOIN applications a ON a.id=i.application_id JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE c.owner_id=? AND i.starts_at>=? AND i.status IN ('pending','accepted')",owner,now));
  var byJob=db.list("SELECT j.id,j.title,COUNT(a.id) AS applications FROM job_postings j JOIN companies c ON c.id=j.company_id LEFT JOIN applications a ON a.job_id=j.id WHERE c.owner_id=? GROUP BY j.id,j.title ORDER BY applications DESC,j.id DESC LIMIT 5",owner);
  var recent=db.list("SELECT a.id,a.full_name AS fullName,j.title AS jobTitle,a.status,a.created_at AS createdAt FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE c.owner_id=? ORDER BY a.created_at DESC,a.id DESC LIMIT 5",owner);
  var upcoming=db.list("SELECT i.id,a.full_name AS fullName,j.title AS jobTitle,i.starts_at AS startsAt,i.location,i.status FROM interviews i JOIN applications a ON a.id=i.application_id JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id WHERE c.owner_id=? AND i.starts_at>=? AND i.status IN ('pending','accepted') ORDER BY i.starts_at,i.id LIMIT 5",owner,now);
  return Map.of("totals",totals,"monthly",monthly(owner),"byJob",byJob,"recent",recent,"upcoming",upcoming);
 }
 @Transactional(readOnly=true) public Map<String,Object> statistics(String email){
  access.admin(email);var now=Timestamp.from(Instant.now());
  var totals=Map.of("users",count("SELECT COUNT(*) FROM app_users"),"liveJobs",count("SELECT COUNT(*) FROM job_postings WHERE published=TRUE AND (expires_at IS NULL OR expires_at>?)",now),"applications",count("SELECT COUNT(*) FROM applications"),"companies",count("SELECT COUNT(*) FROM companies WHERE verified=TRUE"));
  return Map.of("totals",totals,"monthly",monthly(null),"statuses",db.list("SELECT status,COUNT(*) AS count FROM applications GROUP BY status ORDER BY status"),"generatedAt",Instant.now().toString());
 }
 @Transactional(readOnly=true) public Map<String,Object> users(String email,String query,String state,String type,int page){
  access.admin(email);int start=offset(page);String q=clean(query),status=clean(state).toUpperCase(Locale.ROOT),role=clean(type).toUpperCase(Locale.ROOT);
  if(!List.of("","ACTIVE","SUSPENDED","PENDING_VERIFICATION","PENDING_COMPANY_REVIEW","COMPANY_REJECTED").contains(status)||!List.of("","CANDIDATE","EMPLOYER").contains(role))throw invalid("Bộ lọc tài khoản không hợp lệ.");
  String where=" WHERE LOCATE(LOWER(?),LOWER(CONCAT(full_name,' ',email)))>0 AND (?='' OR status=?) AND (?='' OR account_type=?)";
  var args=new Object[]{q,status,status,role,role};long total=count("SELECT COUNT(*) FROM app_users"+where,args);
  var parameters=new ArrayList<>(Arrays.asList(args));parameters.add(start);
  var rows=db.list("SELECT id,full_name AS fullName,email,account_type AS accountType,status,created_at AS createdAt FROM app_users"+where+" ORDER BY created_at DESC,id DESC LIMIT 20 OFFSET ?",parameters.toArray());
  rows.forEach(row->row.put("moderator",access.moderator((String)row.get("email"))));return page(rows,total,page);
 }
 @Transactional(readOnly=true) public Map<String,Object> activity(String email,String query,int page){
  access.admin(email);int start=offset(page);String q=clean(query);String from=" FROM recruitment_audit a LEFT JOIN app_users u ON u.id=a.user_id WHERE LOCATE(LOWER(?),LOWER(CONCAT(COALESCE(u.full_name,'Tài khoản đã xóa'),' ',a.action,' ',a.target_id)))>0";
  return page(db.list("SELECT a.id,COALESCE(u.full_name,'Tài khoản đã xóa') AS fullName,a.action,a.target_id AS targetId,a.created_at AS createdAt"+from+" ORDER BY a.id DESC LIMIT 20 OFFSET ?",q,start),count("SELECT COUNT(*)"+from,q),page);
 }
 @Transactional(readOnly=true) public Map<String,Object> catalog(String email){access.admin(email);return Map.of("categories",db.list("SELECT code,name,active FROM job_categories ORDER BY name"),"skills",db.list("SELECT code,name,active FROM recruitment_skills ORDER BY name"));}
 private String table(String type){return switch(type){case "category"->"job_categories";case "skill"->"recruitment_skills";default->throw invalid("Loại danh mục không hợp lệ.");};}
 public Map<String,String> addCatalog(String email,String type,String rawName){
  var user=access.admin(email);String name=clean(rawName),table=table(type);if(name.isBlank())throw invalid("Nhập tên danh mục.");if(type.equals("skill")&&name.length()>80)throw invalid("Tên kỹ năng không được vượt quá 80 ký tự.");
  db.find("SELECT id FROM recruitment_catalog_lock WHERE id=1 FOR UPDATE").orElseThrow();
  if(count("SELECT COUNT(*) FROM "+table+" WHERE name=?",name)>0)throw new ApiException(HttpStatus.CONFLICT,"DUPLICATE_CATALOG","Tên này đã tồn tại. Bạn có thể khôi phục mục đang ẩn.");
  String code=UUID.randomUUID().toString();db.update("INSERT INTO "+table+"(code,name) VALUES(?,?)",code,name);access.audit(user,"catalog.created",code);return Map.of("code",code);
 }
 public void catalogState(String email,String type,String code,boolean enabled){
  var user=access.admin(email);String table=table(type);if(code.length()>40)throw invalid("Mã danh mục không hợp lệ.");
  if(db.update("UPDATE "+table+" SET active=? WHERE code=?",enabled,code)!=1)throw new ApiException(HttpStatus.NOT_FOUND,"NOT_FOUND","Không tìm thấy danh mục.");access.audit(user,enabled?"catalog.restored":"catalog.archived",code);
 }
 public void changeRole(String email,String id,String type){
  var user=access.admin(email);String role=type.toUpperCase(Locale.ROOT);if(!List.of("CANDIDATE","EMPLOYER").contains(role))throw invalid("Vai trò không hợp lệ.");
  var target=db.find("SELECT email FROM app_users WHERE id=? FOR UPDATE",id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"NOT_FOUND","Không tìm thấy tài khoản."));
  if(user.getId().equals(id)||access.moderator((String)target.get("email")))throw invalid("Không thể thay đổi vai trò tài khoản quản trị.");
  long records=count("SELECT (SELECT COUNT(*) FROM companies WHERE owner_id=?)+(SELECT COUNT(*) FROM candidate_profiles WHERE user_id=?)+(SELECT COUNT(*) FROM resumes WHERE user_id=?)+(SELECT COUNT(*) FROM applications WHERE user_id=?)+(SELECT COUNT(*) FROM saved_jobs WHERE user_id=?)",id,id,id,id,id);
  if(records>0)throw invalid("Tài khoản đã có hồ sơ hoặc dữ liệu tuyển dụng. Không thể đổi vai trò để tránh mất quyền truy cập dữ liệu.");
  db.update("UPDATE app_users SET account_type=?,credential_version=credential_version+1 WHERE id=?",role,id);access.audit(user,"user.role_changed",id);
 }
}

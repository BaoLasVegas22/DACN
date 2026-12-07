package com.jobconnect.recruitment.service;

import com.jobconnect.common.ApiException;
import com.jobconnect.recruitment.repository.RecruitmentRepository;
import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class AiBudgetService {
 private final RecruitmentRepository db;private final AiProperties properties;
 public AiBudgetService(RecruitmentRepository db,AiProperties properties){this.db=db;this.properties=properties;}
 private boolean flag(Object value){return Boolean.TRUE.equals(value)||(value instanceof Number n&&n.intValue()!=0);}
 public Map<String,Object> settings(){return db.find("SELECT enabled,skill_weight AS skillWeight,display_threshold AS displayThreshold FROM ai_settings WHERE id=1").orElseThrow();}
 public String period(){return YearMonth.now(ZoneOffset.UTC).toString();}
 public Map<String,Object> status(){
  var settings=settings();String reason=!properties.enabled()?"Chức năng AI chưa được bật trên máy chủ.":properties.apiKey()==null||properties.apiKey().isBlank()?"Chưa cấu hình khóa API DeepSeek.":properties.monthlyBudgetUsd().signum()<=0?"Chưa cấu hình ngân sách AI hàng tháng.":!flag(settings.get("enabled"))?"Quản trị viên đang tạm dừng chức năng AI.":"";
  var result=new LinkedHashMap<String,Object>(settings);result.put("available",reason.isEmpty());result.put("reason",reason);result.put("provider","DeepSeek");result.put("model",properties.model());result.put("dailyLimit",properties.dailyRequestsPerUser());return result;
 }
 public long usedToday(String owner){return ((Number)db.find("SELECT COUNT(*) AS count FROM ai_requests WHERE user_id=? AND created_at>=?",owner,Timestamp.from(LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant())).orElseThrow().get("count")).longValue();}
 public Map<String,Object> adminStatus(){
  var result=new LinkedHashMap<String,Object>(status());result.put("serverEnabled",properties.enabled());result.put("keyConfigured",properties.apiKey()!=null&&!properties.apiKey().isBlank());result.put("monthlyBudgetUsd",properties.monthlyBudgetUsd());result.put("period",period());
  result.put("committedUsd",db.find("SELECT committed_usd AS value FROM ai_monthly_usage WHERE period=?",period()).map(row->row.get("value")).orElse(BigDecimal.ZERO));
  result.putAll(db.find("SELECT COUNT(*) AS requests,COALESCE(SUM(status='failed'),0) AS failed,COALESCE(SUM(status='pending'),0) AS pending,COALESCE(SUM(charged_usd),0) AS chargedUsd,COALESCE(SUM(prompt_tokens),0) AS promptTokens,COALESCE(SUM(completion_tokens),0) AS completionTokens FROM ai_requests WHERE period=?",period()).orElseThrow());return result;
 }
 @Transactional(propagation=Propagation.REQUIRES_NEW) public String reserve(String owner,String kind,int inputBound,int outputLimit){
  var state=status();if(!Boolean.TRUE.equals(state.get("available")))throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"AI_NOT_CONFIGURED",(String)state.get("reason"));
  if(inputBound<0||inputBound>200000||outputLimit<1||outputLimit>4096)throw new ApiException(HttpStatus.BAD_REQUEST,"AI_INPUT_TOO_LARGE","Nội dung AI quá dài.");
  db.find("SELECT id FROM app_users WHERE id=? FOR UPDATE",owner).orElseThrow();
  if(usedToday(owner)>=properties.dailyRequestsPerUser())throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"AI_DAILY_LIMIT","Bạn đã dùng hết lượt AI trong ngày (UTC). Hãy quay lại vào ngày mai.");
  var inFlight=db.find("SELECT id FROM ai_requests WHERE user_id=? AND status='pending' AND created_at>? LIMIT 1",owner,Timestamp.from(Instant.now().minusSeconds(120)));
  if(inFlight.isPresent())throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"AI_IN_PROGRESS","Một yêu cầu AI của bạn đang được xử lý. Hãy đợi kết quả trước khi gửi tiếp.");
  BigDecimal reserved=properties.cost(inputBound,outputLimit);String period=period();
  db.update("INSERT INTO ai_monthly_usage(period) VALUES(?) ON DUPLICATE KEY UPDATE period=VALUES(period)",period);
  if(db.update("UPDATE ai_monthly_usage SET committed_usd=committed_usd+? WHERE period=? AND committed_usd+?<=?",reserved,period,reserved,properties.monthlyBudgetUsd())!=1)throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,"AI_BUDGET_EXHAUSTED","Hạn mức ngân sách AI còn lại không đủ cho yêu cầu này. Vui lòng liên hệ quản trị viên.");
  String id=UUID.randomUUID().toString();db.update("INSERT INTO ai_requests(id,user_id,period,kind,reserved_usd,created_at) VALUES(?,?,?,?,?,?)",id,owner,period,kind,reserved,Timestamp.from(Instant.now()));return id;
 }
 @Transactional(propagation=Propagation.REQUIRES_NEW) public void succeeded(String id,DeepSeekClient.Completion usage){
  var row=db.find("SELECT period,reserved_usd,status FROM ai_requests WHERE id=? FOR UPDATE",id).orElseThrow();if(!row.get("status").equals("pending"))return;
  BigDecimal cost=properties.cost(usage.promptTokens(),usage.completionTokens());BigDecimal reserved=(BigDecimal)row.get("reserved_usd");
  if(cost.compareTo(reserved)>0)throw new ApiException(HttpStatus.BAD_GATEWAY,"AI_INVALID_USAGE","Thông tin sử dụng AI chưa hợp lệ.");
  db.update("UPDATE ai_monthly_usage SET committed_usd=committed_usd-?+? WHERE period=?",reserved,cost,row.get("period"));
  db.update("UPDATE ai_requests SET status='completed',charged_usd=?,prompt_tokens=?,completion_tokens=?,finished_at=? WHERE id=?",cost,usage.promptTokens(),usage.completionTokens(),Timestamp.from(Instant.now()),id);
 }
 @Transactional(propagation=Propagation.REQUIRES_NEW) public void failed(String id){
  // A timeout can still be billed by the provider; keep the reserved amount when usage is unknown.
  db.update("UPDATE ai_requests SET status='failed',finished_at=? WHERE id=?",Timestamp.from(Instant.now()),id);
 }
 @Transactional public void saveSettings(boolean enabled,int weight,int threshold){db.update("UPDATE ai_settings SET enabled=?,skill_weight=?,display_threshold=? WHERE id=1",enabled,weight,threshold);}
}

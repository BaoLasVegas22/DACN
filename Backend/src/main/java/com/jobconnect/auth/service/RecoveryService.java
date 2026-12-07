package com.jobconnect.auth.service;

import com.jobconnect.auth.config.AuthProperties;
import com.jobconnect.auth.entity.*;
import com.jobconnect.auth.repository.*;
import com.jobconnect.common.ApiException;
import com.jobconnect.recruitment.repository.RecruitmentRepository;
import java.time.*;
import java.sql.Timestamp;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class RecoveryService {
 private final UserAccountRepository users;private final EmailVerificationTokenRepository verification;
 private final VerificationTokenService tokens;private final VerificationMailService verificationMail;
 private final JavaMailSender mail;private final PasswordEncoder encoder;private final AuthProperties properties;private final RecruitmentRepository db;private final AuthRateLimiter limiter;
 public RecoveryService(UserAccountRepository users,EmailVerificationTokenRepository verification,VerificationTokenService tokens,VerificationMailService verificationMail,JavaMailSender mail,PasswordEncoder encoder,AuthProperties properties,RecruitmentRepository db,AuthRateLimiter limiter){this.users=users;this.verification=verification;this.tokens=tokens;this.verificationMail=verificationMail;this.mail=mail;this.encoder=encoder;this.properties=properties;this.db=db;this.limiter=limiter;}
 @Transactional public void request(String rawEmail,boolean resend,String ip){
  String email=rawEmail.trim().toLowerCase(Locale.ROOT);limiter.limit("recovery-ip:"+ip,30,Duration.ofHours(1));limiter.limit("recovery-email:"+email,5,Duration.ofHours(1));
  var user=users.findByEmail(email);if(user.isEmpty())return;var u=user.get();
  if(resend){if(u.getStatus()!=AccountStatus.PENDING_VERIFICATION)return;String raw=tokens.generate();verification.saveAndFlush(new EmailVerificationToken(u,tokens.hash(raw),Instant.now().plus(properties.verificationTtl())));verificationMail.send(u,raw);return;}
  if(u.getStatus()!=AccountStatus.ACTIVE)return;
  String raw=tokens.generate();db.update("UPDATE account_recovery_tokens SET used_at=? WHERE user_id=? AND used_at IS NULL",Timestamp.from(Instant.now()),u.getId());
  db.update("DELETE FROM account_recovery_tokens WHERE expires_at<?",Timestamp.from(Instant.now().minus(Duration.ofDays(1))));
  db.update("INSERT INTO account_recovery_tokens(token_hash,user_id,purpose,expires_at) VALUES(?,?,'reset',?)",tokens.hash(raw),u.getId(),Timestamp.from(Instant.now().plus(Duration.ofMinutes(30))));
  String link=UriComponentsBuilder.fromUri(properties.frontendUrl()).path("/dat-lai-mat-khau").fragment("token="+raw).build().toUriString();
  var message=new SimpleMailMessage();message.setFrom(properties.mailFrom());message.setTo(email);message.setSubject("Đặt lại mật khẩu JobConnect");message.setText("Mở liên kết sau để đặt lại mật khẩu (hiệu lực 30 phút, chỉ sử dụng một lần):\n"+link+"\nNếu bạn không yêu cầu, hãy bỏ qua email này.");
  try{mail.send(message);}catch(MailException e){throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE,"MAIL_UNAVAILABLE","Chưa thể gửi email. Vui lòng thử lại sau.");}
 }
 @Transactional public void reset(String token,String password){
  var row=db.find("SELECT t.user_id,t.expires_at,t.used_at,u.status FROM account_recovery_tokens t JOIN app_users u ON u.id=t.user_id WHERE t.token_hash=? AND t.purpose='reset' FOR UPDATE",tokens.hash(token)).orElseThrow(this::invalid);
  if(row.get("used_at")!=null||!Instant.parse(row.get("expires_at").toString()).isAfter(Instant.now())||!row.get("status").equals("ACTIVE"))throw invalid();
  db.update("UPDATE app_users SET password_hash=?,credential_version=credential_version+1 WHERE id=?",encoder.encode(password),row.get("user_id"));
  db.update("UPDATE account_recovery_tokens SET used_at=? WHERE token_hash=?",Timestamp.from(Instant.now()),tokens.hash(token));
 }
 @Transactional public void changePassword(String email,String currentPassword,String password){
  var user=users.findByEmail(email).filter(u->u.getStatus()==AccountStatus.ACTIVE).orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"AUTHENTICATION_REQUIRED","Vui lòng đăng nhập."));
  limiter.limit("password-change:"+user.getId(),10,Duration.ofHours(1));
  var row=db.find("SELECT password_hash FROM app_users WHERE id=? FOR UPDATE",user.getId()).orElseThrow();
  if(!encoder.matches(currentPassword,(String)row.get("password_hash")))throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_CURRENT_PASSWORD","Mật khẩu hiện tại chưa đúng.");
  db.update("UPDATE app_users SET password_hash=?,credential_version=credential_version+1 WHERE id=?",encoder.encode(password),user.getId());
  db.update("UPDATE account_recovery_tokens SET used_at=? WHERE user_id=? AND used_at IS NULL",Timestamp.from(Instant.now()),user.getId());
  db.insert("INSERT INTO recruitment_audit(user_id,action,target_id,created_at) VALUES(?,'account.password_changed',?,?)",user.getId(),user.getId(),Instant.now());
 }
 @Transactional
 public void deleteCandidateAccount(String email,String currentPassword){
  var account=db.find("SELECT id,password_hash,account_type,status FROM app_users WHERE email=? FOR UPDATE",email)
      .orElseThrow(()->new ApiException(HttpStatus.UNAUTHORIZED,"AUTHENTICATION_REQUIRED","Vui lòng đăng nhập."));
  if(!"ACTIVE".equals(account.get("status")) || !"CANDIDATE".equals(account.get("account_type")))
   throw new ApiException(HttpStatus.FORBIDDEN,"ACCESS_DENIED","Chỉ ứng viên đang hoạt động có thể xóa tài khoản của mình.");
  String id=(String)account.get("id");
  limiter.limit("delete-account:"+id,10,Duration.ofHours(1));
  if(!encoder.matches(currentPassword,(String)account.get("password_hash")))
   throw new ApiException(HttpStatus.BAD_REQUEST,"INVALID_CURRENT_PASSWORD","Mật khẩu hiện tại chưa đúng.");

  db.update("""
      INSERT INTO notifications(user_id,message,target_type,target_id,created_at)
      SELECT c.owner_id,'Ứng viên đã rút đơn do xóa tài khoản.','application',a.id,UTC_TIMESTAMP(6)
      FROM applications a JOIN job_postings j ON j.id=a.job_id JOIN companies c ON c.id=j.company_id
      WHERE a.user_id=? AND c.owner_id IS NOT NULL AND a.status IN ('submitted','reviewing','shortlisted')
      """,id);
  db.update("""
      UPDATE interviews i JOIN applications a ON a.id=i.application_id SET i.status='cancelled'
      WHERE a.user_id=? AND i.status IN ('pending','accepted') AND i.starts_at>=UTC_TIMESTAMP(6)
      """,id);
  db.update("""
      UPDATE applications SET full_name='Ứng viên đã xóa tài khoản',phone='',message='',resume_snapshot=NULL,
      pdf_snapshot=NULL,ai_consent=FALSE,updated_at=UTC_TIMESTAMP(6),
      status=CASE WHEN status IN ('submitted','reviewing','shortlisted') THEN 'withdrawn' ELSE status END
      WHERE user_id=?
      """,id);
  db.update("DELETE FROM candidate_profiles WHERE user_id=?",id);
  db.update("DELETE FROM resumes WHERE user_id=?",id);
  db.update("DELETE FROM saved_jobs WHERE user_id=?",id);
  db.update("DELETE FROM notifications WHERE user_id=?",id);
  db.update("DELETE FROM email_verification_tokens WHERE user_id=?",id);
  db.update("DELETE FROM account_recovery_tokens WHERE user_id=?",id);
  db.update("DELETE FROM app_users WHERE id=?",id);
 }
 private ApiException invalid(){return new ApiException(HttpStatus.BAD_REQUEST,"INVALID_RESET_TOKEN","Liên kết đặt lại mật khẩu không hợp lệ, hết hạn hoặc đã được sử dụng.");}
}

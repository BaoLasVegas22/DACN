package com.jobconnect.auth.controller;
import com.jobconnect.auth.service.RecoveryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.Map;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/auth")
public class RecoveryController {
 private final RecoveryService service;
 public RecoveryController(RecoveryService service){this.service=service;}
 public record Email(@NotBlank @jakarta.validation.constraints.Email @Size(max=254) String email){}
 public record Reset(@Pattern(regexp="[A-Za-z0-9_-]{43}") @NotNull String token,@NotBlank @Size(min=6,max=128) String password){
  @Override public String toString(){return "Reset[REDACTED]";}
 }
 public record ChangePassword(@NotBlank @Size(max=1024) String currentPassword,@NotBlank @Size(min=6,max=1024) String password){
  @Override public String toString(){return "ChangePassword[REDACTED]";}
 }
 public record DeleteAccount(@NotBlank @Size(max=1024) String currentPassword){
  @Override public String toString(){return "DeleteAccount[REDACTED]";}
 }
 @DeleteMapping("/candidate-account") public Object deleteCandidate(java.security.Principal principal,@Valid @RequestBody DeleteAccount body,HttpServletRequest request){
  service.deleteCandidateAccount(principal.getName(),body.currentPassword());
  endSession(request);
  return Map.of("message","Đã xóa tài khoản ứng viên.");
 }
 @PostMapping("/forgot-password") public Object forgot(@Valid @RequestBody Email body,HttpServletRequest request){service.request(body.email(),false,request.getRemoteAddr());return accepted();}
 @PostMapping("/resend-verification") public Object resend(@Valid @RequestBody Email body,HttpServletRequest request){service.request(body.email(),true,request.getRemoteAddr());return accepted();}
 @PostMapping("/reset-password") public Object reset(@Valid @RequestBody Reset body){service.reset(body.token(),body.password());return Map.of("message","Mật khẩu đã được cập nhật. Vui lòng đăng nhập lại.");}
 @PostMapping("/change-password") public Object change(java.security.Principal principal,@Valid @RequestBody ChangePassword body,HttpServletRequest request){
  service.changePassword(principal.getName(),body.currentPassword(),body.password());
  endSession(request);
  return Map.of("message","Đã đổi mật khẩu và kết thúc các phiên cũ. Vui lòng đăng nhập lại.");
 }
 private void endSession(HttpServletRequest request){
  var session=request.getSession(false);if(session!=null)session.invalidate();org.springframework.security.core.context.SecurityContextHolder.clearContext();
 }
 private Object accepted(){return Map.of("message","Nếu email phù hợp với yêu cầu, bạn sẽ nhận được thư hướng dẫn. Vui lòng kiểm tra hộp thư.");}
}

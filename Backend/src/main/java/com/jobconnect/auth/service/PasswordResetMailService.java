package com.jobconnect.auth.service;
import com.jobconnect.auth.config.AuthProperties;
import com.jobconnect.auth.entity.UserAccount;
import com.jobconnect.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.*;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;
@Service
public class PasswordResetMailService {
    private final JavaMailSender sender; private final AuthProperties properties;
    public PasswordResetMailService(JavaMailSender sender, AuthProperties properties) { this.sender = sender; this.properties = properties; }
    public void send(UserAccount user, String token) { var url = UriComponentsBuilder.fromUri(properties.frontendUrl()).path("/dat-lai-mat-khau").queryParam("token", token).build().toUriString(); var mail = new SimpleMailMessage(); mail.setFrom(properties.mailFrom()); mail.setTo(user.getEmail()); mail.setSubject("Đặt lại mật khẩu JobConnect"); mail.setText("Xin chào " + user.getFullName() + ",\n\nMở liên kết sau để đặt lại mật khẩu:\n" + url + "\n\nLiên kết có hiệu lực trong 30 phút và chỉ dùng một lần."); try { sender.send(mail); } catch (MailException ex) { throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MAIL_UNAVAILABLE", "Chưa thể gửi email đặt lại mật khẩu."); } }
}

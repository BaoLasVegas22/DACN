package com.jobconnect.auth.service;

import com.jobconnect.auth.config.AuthProperties;
import com.jobconnect.auth.entity.UserAccount;
import com.jobconnect.common.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class VerificationMailService {
    private final JavaMailSender mailSender;
    private final AuthProperties properties;

    public VerificationMailService(JavaMailSender mailSender, AuthProperties properties) {
        this.mailSender = mailSender;
        this.properties = properties;
    }

    public void send(UserAccount user, String token) {
        // A URL fragment keeps the token out of HTTP access logs and referrer headers.
        String url = UriComponentsBuilder.fromUri(properties.frontendUrl())
                .path("/xac-thuc-email").fragment("token=" + token).build().toUriString();
        SimpleMailMessage mail = new SimpleMailMessage();
        mail.setFrom(properties.mailFrom());
        mail.setTo(user.getEmail());
        mail.setSubject("Xác thực email JobConnect");
        mail.setText("Xin chào " + user.getFullName() + ",\n\n"
                + (user.getAccountType() == com.jobconnect.auth.entity.AccountType.EMPLOYER ? "Bạn có thể kích hoạt tài khoản nhà tuyển dụng.\n" : "")
                + "Vui lòng mở liên kết sau và chọn Xác thực email để kích hoạt tài khoản:\n"
                + url + "\n\nLiên kết có hiệu lực trong " + properties.verificationTtl().toHours()
                + " giờ và chỉ sử dụng một lần.\nNếu bạn không đăng ký tài khoản, hãy bỏ qua email này.");
        try {
            mailSender.send(mail);
        } catch (MailException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "MAIL_UNAVAILABLE",
                    "Chưa thể gửi email xác thực. Vui lòng thử lại sau.");
        }
    }
}

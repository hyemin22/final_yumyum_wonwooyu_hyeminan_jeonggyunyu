package com.yumyum.backend.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

// 비밀번호 재설정 링크 메일을 발송한다. 로컬/데모는 Mailpit(localhost:1025)으로 가고,
// 실제 발송은 spring.mail.* 를 운영 SMTP로 바꾸면 코드 변경 없이 전환된다.
@Component
public class PasswordResetMailer {

    private final JavaMailSender mailSender;
    private final String from;
    private final String frontendBaseUrl;

    public PasswordResetMailer(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String from,
            @Value("${app.frontend-base-url}") String frontendBaseUrl) {
        this.mailSender = mailSender;
        this.from = from;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    // 원본 토큰은 메일 링크로만 전달한다(DB엔 해시만 저장).
    // 경로는 프론트 재설정 화면 라우트(/auth/reset?token=, EmailResetPage.vue)와 일치시킨다.
    public void sendResetLink(String email, String rawToken) {
        String link = frontendBaseUrl + "/auth/reset?token="
                + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("[냠냠] 비밀번호 재설정 안내");
        message.setText(
                "아래 링크에서 비밀번호를 재설정하세요. 링크는 일정 시간 후 만료되며 1회만 사용할 수 있습니다.\n\n"
                        + link + "\n\n"
                        + "본인이 요청하지 않았다면 이 메일을 무시하세요.");
        mailSender.send(message);
    }
}

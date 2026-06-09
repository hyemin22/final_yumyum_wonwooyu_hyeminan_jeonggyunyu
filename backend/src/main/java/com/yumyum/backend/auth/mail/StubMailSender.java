package com.yumyum.backend.auth.mail;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class StubMailSender implements MailSender {

    @Override
    public void sendPasswordReset(String to, String resetToken) {
        log.info("[STUB] 비밀번호 재설정 메일 발송 → {} / token={}", to, resetToken);
    }
}

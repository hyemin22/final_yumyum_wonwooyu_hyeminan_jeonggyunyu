package com.yumyum.backend.auth.mail;

public interface MailSender {
    void sendPasswordReset(String to, String resetToken);
}

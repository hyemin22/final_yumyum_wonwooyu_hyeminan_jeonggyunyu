package com.yumyum.backend.auth.service;

import com.icegreen.greenmail.junit5.GreenMailExtension;
import com.icegreen.greenmail.util.ServerSetupTest;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// 비밀번호 재설정 end-to-end 검증: forgot → 실제 SMTP로 메일 발송 → 메일 본문의 토큰 추출
// → reset → 비밀번호 교체·토큰 소진·세션 폐기까지 실 DB로 확인한다.
// 메일 수신은 인메모리 SMTP(GreenMail)로 받는다(Mailpit과 동일한 SMTP 발신 경로를 그대로 탄다).
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/password-reset-e2e-schema.sql",
        "classpath:sql/password-reset-e2e-data.sql"
})
class PasswordResetEmailIntegrationTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("password_reset_e2e_test")
                    .withUsername("test")
                    .withPassword("test");

    // 인메모리 SMTP — 기본 포트 3025로 메일을 받는다.
    @RegisterExtension
    static final GreenMailExtension GREEN_MAIL = new GreenMailExtension(ServerSetupTest.SMTP);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
        // 비밀번호 재설정 메일을 GreenMail(127.0.0.1:3025)로 보낸다.
        registry.add("spring.mail.host", () -> "127.0.0.1");
        registry.add("spring.mail.port", () -> ServerSetupTest.SMTP.getPort());
        registry.add("jwt.secret",
                () -> "test-jwt-secret-key-which-is-at-least-32-bytes-long-for-hs256");
        registry.add("aws.s3.access-key", () -> "test");
        registry.add("aws.s3.secret-key", () -> "test");
    }

    @MockitoBean
    private S3Client s3Client;
    @MockitoBean
    private S3Presigner s3Presigner;

    @Autowired
    private PasswordService passwordService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("forgot → 메일 발송 → 토큰으로 reset → 비번 교체·세션 폐기·토큰 1회용")
    void forgotThenReset_endToEnd() throws Exception {
        assertThat(refreshCount()).isEqualTo(1L); // 살아있는 세션 1건

        // 1) forgot — 가입 이메일이면 재설정 링크 메일이 실제 SMTP로 발송된다.
        passwordService.forgotPassword("user@nyam.com");

        // 2) 메일 수신 확인 + 본문에서 1회용 토큰 추출.
        assertThat(GREEN_MAIL.waitForIncomingEmail(5000, 1)).isTrue();
        MimeMessage received = GREEN_MAIL.getReceivedMessages()[0];
        assertThat(received.getAllRecipients()[0].toString()).isEqualTo("user@nyam.com");
        // getContent()는 전송 인코딩(quoted-printable)을 디코딩해 원문 텍스트를 돌려준다.
        String token = extractToken(received.getContent().toString());

        // 3) reset — 메일로 받은 토큰으로 새 비밀번호 설정.
        passwordService.resetPassword(token, "newpass123");

        // 4) 검증: 비밀번호가 실제로 교체됐고, 기존 세션은 폐기됐다.
        String newHash = jdbcTemplate.queryForObject(
                "SELECT password_hash FROM auth_identity WHERE user_id = 1 AND provider = 'email'",
                String.class);
        assertThat(passwordEncoder.matches("newpass123", newHash)).isTrue();
        assertThat(refreshCount()).isZero(); // 재설정 시 세션 전부 폐기

        // 5) 같은 토큰 재사용은 1회용이라 거부된다.
        assertThatThrownBy(() -> passwordService.resetPassword(token, "another123"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_RESET_TOKEN);
    }

    private Long refreshCount() {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refresh_token WHERE user_id = 1", Long.class);
    }

    private String extractToken(String body) {
        assertThat(body).contains("http://localhost:5173/auth/reset?token=");
        Matcher matcher = Pattern.compile("/auth/reset\\?token=([A-Za-z0-9-]+)").matcher(body);
        assertThat(matcher.find()).as("메일 본문에 reset 토큰 링크가 있어야 한다").isTrue();
        return matcher.group(1);
    }
}

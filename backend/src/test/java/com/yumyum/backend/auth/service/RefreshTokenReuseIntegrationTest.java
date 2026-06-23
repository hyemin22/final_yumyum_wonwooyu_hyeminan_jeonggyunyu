package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

// reuse 탐지 폐기가 "호출자 트랜잭션 롤백에도 실제 DB에 커밋되는지"를 검증한다.
// 목 단위테스트(verify)는 호출 여부만 보고 롤백 미커밋을 못 잡으므로 이 통합테스트가 필수다.
// @SpringBootTest는 기본 비트랜잭션 → 각 조회가 "커밋된 상태"만 보므로, 롤백된 변경과 커밋된 변경을 구분한다.
// (만약 폐기가 REQUIRES_NEW로 분리돼 있지 않으면 tokenRefresh 트랜잭션 롤백에 함께 사라져 after != 0으로 실패한다.)
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/refresh-token-schema.sql",
        "classpath:sql/refresh-token-data.sql"
})
class RefreshTokenReuseIntegrationTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("refresh_token_reuse_test")
                    .withUsername("test")
                    .withPassword("test");

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
        // 테스트 전용 값 — 커밋된 시크릿에 의존하지 않는다.
        registry.add("jwt.secret",
                () -> "test-jwt-secret-key-which-is-at-least-32-bytes-long-for-hs256");
        registry.add("aws.s3.access-key", () -> "test");
        registry.add("aws.s3.secret-key", () -> "test");
    }

    // S3 빈은 boot 시 자격증명 검증으로 컨텍스트 로딩을 막으므로 목으로 대체(이 테스트와 무관).
    @MockitoBean
    private S3Client s3Client;
    @MockitoBean
    private S3Presigner s3Presigner;

    @Autowired
    private AuthService authService;
    @Autowired
    private JwtProvider jwtProvider;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("회전된 토큰 재사용 시 family 폐기가 롤백되지 않고 실제 커밋된다")
    void reuse_revokesFamily_committedDespiteRollback() {
        Long userId = 1L;
        String familyId = "fam-reuse-1";

        Long before = countFamily(familyId);
        assertThat(before).isEqualTo(1L); // 살아있는 형제(현재) 토큰 1건

        // DB에 없는(=이미 회전된) refresh를 재사용 — 서명·exp는 유효, family_id는 동일.
        String reused = jwtProvider.createRefreshToken(userId, familyId);
        TokenRefreshRequest req = new TokenRefreshRequest();
        req.setRefresh(reused);

        assertThatThrownBy(() -> authService.tokenRefresh(req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);

        // 핵심: 거부 예외로 tokenRefresh 트랜잭션이 롤백돼도 REQUIRES_NEW 폐기는 커밋돼 살아남는다.
        assertThat(countFamily(familyId)).isZero();
    }

    private Long countFamily(String familyId) {
        return jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM refresh_token WHERE family_id = ?", Long.class, familyId);
    }
}

package com.yumyum.backend.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtProviderTest {

    private JwtProvider jwtProvider;

    private static final String SECRET = "nyamnyam-jwt-secret-key-for-test-must-be-long-enough-256bits";
    private static final long ACCESS_EXPIRY = 3_600_000L;   // 1시간
    private static final long REFRESH_EXPIRY = 604_800_000L; // 7일

    @BeforeEach
    void setUp() {
        jwtProvider = new JwtProvider();
        ReflectionTestUtils.setField(jwtProvider, "secret", SECRET);
        ReflectionTestUtils.setField(jwtProvider, "accessExpiryMs", ACCESS_EXPIRY);
        ReflectionTestUtils.setField(jwtProvider, "refreshExpiryMs", REFRESH_EXPIRY);
    }

    @Test
    @DisplayName("access 토큰 생성 후 userId 추출 성공")
    void createAccessToken_extractUserId() {
        Long userId = 42L;

        String token = jwtProvider.createAccessToken(userId);
        Long extracted = jwtProvider.extractUserId(token);

        assertThat(extracted).isEqualTo(userId);
    }

    @Test
    @DisplayName("refresh 토큰 생성 후 userId 추출 성공")
    void createRefreshToken_extractUserId() {
        Long userId = 7L;

        String token = jwtProvider.createRefreshToken(userId, "fam-1");
        Long extracted = jwtProvider.extractUserId(token);

        assertThat(extracted).isEqualTo(userId);
    }

    @Test
    @DisplayName("refresh 토큰의 family_id claim은 createRefreshToken에 넘긴 값과 같다")
    void createRefreshToken_hasFamilyIdClaim() {
        String token = jwtProvider.createRefreshToken(1L, "fam-abc");

        Claims claims = jwtProvider.getClaims(token);

        assertThat(claims.get("family_id", String.class)).isEqualTo("fam-abc");
    }

    @Test
    @DisplayName("access 토큰에는 family_id claim이 없다")
    void accessToken_hasNoFamilyIdClaim() {
        String token = jwtProvider.createAccessToken(1L);

        Claims claims = jwtProvider.getClaims(token);

        assertThat(claims.get("family_id", String.class)).isNull();
    }

    @Test
    @DisplayName("같은 family_id로 회전해도 토큰 값(jti)은 매번 다르다")
    void createRefreshToken_sameFamilyId_tokensAreDifferent() {
        String first = jwtProvider.createRefreshToken(1L, "fam-1");
        String second = jwtProvider.createRefreshToken(1L, "fam-1");

        assertThat(first).isNotEqualTo(second);
        assertThat(jwtProvider.getClaims(first).get("family_id", String.class))
                .isEqualTo(jwtProvider.getClaims(second).get("family_id", String.class));
    }

    @Test
    @DisplayName("access 토큰의 type claim은 'access'")
    void accessToken_hasAccessTypeClaim() {
        String token = jwtProvider.createAccessToken(1L);

        Claims claims = jwtProvider.getClaims(token);

        assertThat(claims.get("type", String.class)).isEqualTo("access");
    }

    @Test
    @DisplayName("refresh 토큰의 type claim은 'refresh'")
    void refreshToken_hasRefreshTypeClaim() {
        String token = jwtProvider.createRefreshToken(1L, "fam-1");

        Claims claims = jwtProvider.getClaims(token);

        assertThat(claims.get("type", String.class)).isEqualTo("refresh");
    }

    @Test
    @DisplayName("만료된 토큰은 ExpiredJwtException 발생")
    void expiredToken_throwsExpiredJwtException() {
        ReflectionTestUtils.setField(jwtProvider, "accessExpiryMs", -1L);
        String expiredToken = jwtProvider.createAccessToken(1L);

        assertThatThrownBy(() -> jwtProvider.getClaims(expiredToken))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("위조된 토큰은 JwtException 발생")
    void tamperedToken_throwsJwtException() {
        String token = jwtProvider.createAccessToken(1L) + "tampered";

        assertThatThrownBy(() -> jwtProvider.getClaims(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("같은 userId로 연속 발급한 refresh 토큰은 서로 다름 (jti 보장)")
    void createRefreshToken_sameUser_tokensAreDifferent() {
        String first = jwtProvider.createRefreshToken(1L, "fam-1");
        String second = jwtProvider.createRefreshToken(1L, "fam-1");

        assertThat(first).isNotEqualTo(second);
    }

    @Test
    @DisplayName("같은 userId로 연속 발급한 access 토큰은 서로 다름 (jti 보장)")
    void createAccessToken_sameUser_tokensAreDifferent() {
        String first = jwtProvider.createAccessToken(1L);
        String second = jwtProvider.createAccessToken(1L);

        assertThat(first).isNotEqualTo(second);
    }
}

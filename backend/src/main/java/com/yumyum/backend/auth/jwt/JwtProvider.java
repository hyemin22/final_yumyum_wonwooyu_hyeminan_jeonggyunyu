package com.yumyum.backend.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtProvider {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-expiry-ms}")
    private long accessExpiryMs;

    @Value("${jwt.refresh-expiry-ms}")
    private long refreshExpiryMs;

    @Value("${jwt.restore-expiry-ms}")
    private long restoreExpiryMs;

    @PostConstruct
    void validateSecret() {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "jwt.secret must be at least 32 bytes for HS256, got " +
                    secret.getBytes(StandardCharsets.UTF_8).length + " bytes");
        }
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String createAccessToken(Long userId) {
        return buildToken(userId, "access", accessExpiryMs, null);
    }

    // familyId는 로그인 1회를 식별하며 회전(rotation)에도 그대로 유지된다 — 로그아웃이
    // 회전마다 바뀌는 token_hash 대신 이 값으로 family 전체를 지목할 수 있게 한다 (#36)
    public String createRefreshToken(Long userId, String familyId) {
        return buildToken(userId, "refresh", refreshExpiryMs, familyId);
    }

    // 탈퇴 유예기간 내 계정 복구 확인용 단기 ticket — family 없음, 짧은 만료(기본 10분).
    // type="restore"로 access/refresh와 구분해, 복구 확정(/auth/restore) 외 용도로 재사용되지 않게 한다.
    public String createRestoreToken(Long userId) {
        return buildToken(userId, "restore", restoreExpiryMs, null);
    }

    private String buildToken(Long userId, String type, long expiryMs, String familyId) {
        var builder = Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("type", type)
                .id(UUID.randomUUID().toString()) // 동일 유저·동일 초 중복 발급 시 token_hash 충돌 방지
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiryMs));
        if (familyId != null) {
            builder.claim("family_id", familyId);
        }
        return builder.signWith(key()).compact();
    }

    public Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(key())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Long extractUserId(String token) {
        return Long.parseLong(getClaims(token).getSubject());
    }

    public long getRefreshExpiryMs() {
        return refreshExpiryMs;
    }
}

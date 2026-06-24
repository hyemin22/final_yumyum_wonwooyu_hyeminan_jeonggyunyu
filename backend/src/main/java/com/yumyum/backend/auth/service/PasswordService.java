package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.domain.AuthIdentity;
import com.yumyum.backend.auth.domain.PasswordResetToken;
import com.yumyum.backend.auth.event.PasswordResetRequestedEvent;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
import com.yumyum.backend.auth.mapper.PasswordResetTokenMapper;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

// 비밀번호 변경(로그인 상태) / 재설정(forgot·reset) 처리.
// 비밀번호가 바뀌면(변경·재설정 모두) 해당 유저의 모든 refresh 토큰을 폐기해 기존 세션을 무효화한다.
@Service
@Transactional
public class PasswordService {

    private static final String EMAIL_PROVIDER = "email";
    private static final int MIN_PASSWORD_LENGTH = 8;

    private final AuthIdentityMapper authIdentityMapper;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final long tokenTtlMinutes;

    public PasswordService(
            AuthIdentityMapper authIdentityMapper,
            PasswordResetTokenMapper passwordResetTokenMapper,
            RefreshTokenMapper refreshTokenMapper,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher,
            @Value("${app.password-reset.token-ttl-minutes}") long tokenTtlMinutes) {
        this.authIdentityMapper = authIdentityMapper;
        this.passwordResetTokenMapper = passwordResetTokenMapper;
        this.refreshTokenMapper = refreshTokenMapper;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.tokenTtlMinutes = tokenTtlMinutes;
    }

    // 로그인 상태 변경 — 현재 비밀번호 재확인 후 교체. 카카오 전용 계정은 비밀번호가 없어 거부한다.
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        AuthIdentity identity = authIdentityMapper.findByUserIdAndProvider(userId, EMAIL_PROVIDER);
        if (identity == null || identity.getPasswordHash() == null) {
            throw new BusinessException(ErrorCode.PASSWORD_LOGIN_NOT_SET);
        }
        if (!passwordEncoder.matches(currentPassword, identity.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_PASSWORD);
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_NEW_PASSWORD);
        }
        applyNewPassword(userId, newPassword);
    }

    // 재설정 1단계 — 이메일 존재 여부를 노출하지 않기 위해 항상 정상 종료한다(계정 열거 방지).
    // 가입된 이메일이면 1회용 토큰을 만들어 메일(Mailpit)로 재설정 링크를 보낸다.
    // 비밀번호가 없는 계정(카카오 전용 등)은 재설정 대상이 아니므로 조용히 종료한다(메일 발송 없음).
    public void forgotPassword(String email) {
        AuthIdentity identity = authIdentityMapper.findByProviderAndEmail(EMAIL_PROVIDER, email);
        if (identity == null || identity.getPasswordHash() == null) {
            return;
        }

        // 직전 토큰을 모두 정리해 활성 토큰을 하나로 유지한다(사용·미사용 무관).
        passwordResetTokenMapper.deleteByUserId(identity.getUserId());

        // 원본 토큰은 메일 링크로만 전달, DB엔 해시만 저장.
        String rawToken = UUID.randomUUID().toString();
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(identity.getUserId());
        token.setTokenHash(hash(rawToken));
        token.setExpiresAt(LocalDateTime.now().plusMinutes(tokenTtlMinutes));
        passwordResetTokenMapper.insert(token);

        // 메일은 트랜잭션 커밋 이후(AFTER_COMMIT)에 보낸다 — 커밋이 롤백되면 메일만 가는 상황을 막는다.
        eventPublisher.publishEvent(new PasswordResetRequestedEvent(email, rawToken));
    }

    // 재설정 2단계 — 토큰 검증(미사용·미만료) 후 비밀번호 교체. 토큰은 1회용으로 소진한다.
    public void resetPassword(String rawToken, String newPassword) {
        String tokenHash = hash(rawToken);
        PasswordResetToken token = passwordResetTokenMapper.findUsableByHash(tokenHash);
        if (token == null) {
            throw new BusinessException(ErrorCode.INVALID_RESET_TOKEN);
        }
        // atomic 소진 — 동시 요청 시 한 쪽만 통과(affected rows == 0이면 이미 사용/만료).
        if (passwordResetTokenMapper.consume(tokenHash) == 0) {
            throw new BusinessException(ErrorCode.INVALID_RESET_TOKEN);
        }
        applyNewPassword(token.getUserId(), newPassword);
    }

    // 비밀번호 해시 교체 + 기존 세션(refresh) 전부 폐기.
    private void applyNewPassword(Long userId, String newPassword) {
        authIdentityMapper.updatePasswordHash(
                userId, EMAIL_PROVIDER, passwordEncoder.encode(newPassword));
        refreshTokenMapper.deleteByUserId(userId);
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}

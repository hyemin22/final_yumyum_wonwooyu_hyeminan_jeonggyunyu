package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.domain.AuthIdentity;
import com.yumyum.backend.auth.domain.PasswordResetToken;
import com.yumyum.backend.auth.domain.RefreshToken;
import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.dto.EmailLoginRequest;
import com.yumyum.backend.auth.dto.EmailSignupRequest;
import com.yumyum.backend.auth.dto.ForgotPasswordRequest;
import com.yumyum.backend.auth.dto.KakaoLoginRequest;
import com.yumyum.backend.auth.dto.ResetPasswordRequest;
import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.auth.kakao.KakaoClient;
import com.yumyum.backend.auth.kakao.KakaoRegistrationHelper;
import com.yumyum.backend.auth.kakao.KakaoUserInfo;
import com.yumyum.backend.auth.mail.MailSender;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
import com.yumyum.backend.auth.mapper.PasswordResetTokenMapper;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.dao.DataIntegrityViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserMapper userMapper;
    private final AuthIdentityMapper authIdentityMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final PasswordResetTokenMapper passwordResetTokenMapper;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;
    private final KakaoClient kakaoClient;
    private final KakaoRegistrationHelper kakaoRegistrationHelper;
    private final MailSender mailSender;

    public AuthTokenResponse kakaoLogin(KakaoLoginRequest req) {
        // 프론트에서 받은 code로 카카오 서버에서 직접 유저 정보 조회 (Authorization Code Flow)
        // KakaoClient.getUserInfo가 응답 검증(null/id 누락)까지 책임짐 — 여기선 정상 응답만 가정
        KakaoUserInfo kakaoUser = kakaoClient.getUserInfo(req.getCode(), req.getRedirectUri());
        String providerUid = String.valueOf(kakaoUser.getId());

        // 카카오 uid로 기존 가입 여부 확인
        AuthIdentity identity = authIdentityMapper.findByProviderAndProviderUid("kakao", providerUid);

        if (identity == null) {
            try {
                // REQUIRES_NEW 트랜잭션으로 분리 — 충돌 시 users·auth_identity 함께 롤백 (orphan 방지)
                User newUser = kakaoRegistrationHelper.register(
                        kakaoNickname(kakaoUser), providerUid, kakaoUser.getEmail());
                return issueTokens(newUser.getId(), false);
            } catch (DataIntegrityViolationException e) {
                // REQUIRES_NEW로 재조회 — 외부 트랜잭션 스냅샷(REPEATABLE READ) 우회
                identity = kakaoRegistrationHelper.findExistingIdentity("kakao", providerUid);
                if (identity == null) throw new BusinessException(ErrorCode.INVALID_TOKEN);
            }
        }

        // 기존 유저 로그인 — 탈퇴 유예기간 내(deleted_at IS NOT NULL)라면 계정 복구 후 로그인
        User user = restoreIfSoftDeleted(identity.getUserId());
        return issueTokens(user.getId(), user.getIsOnboarded());
    }

    public AuthTokenResponse emailSignup(EmailSignupRequest req) {
        // UNIQUE(provider, email) 제약이 있지만 명시적 중복 체크로 409 선반환 (DB 에러 전에 처리)
        if (authIdentityMapper.findByProviderAndEmail("email", req.getEmail()) != null) {
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATE);
        }

        User user = new User();
        user.setNickname(emailPrefix(req.getEmail()));
        user.setIsOnboarded(false);
        userMapper.insert(user);

        AuthIdentity identity = new AuthIdentity();
        identity.setUserId(user.getId());
        identity.setProvider("email");
        identity.setEmail(req.getEmail());
        identity.setPasswordHash(passwordEncoder.encode(req.getPassword())); // BCrypt 해싱

        try {
            authIdentityMapper.insert(identity);
        } catch (DataIntegrityViolationException e) {
            // 선조회 후 동시 요청이 끼어든 경우 — @Transactional이 rollback 처리
            throw new BusinessException(ErrorCode.EMAIL_DUPLICATE);
        }

        // 가입 즉시 로그인 처리
        return issueTokens(user.getId(), false);
    }

    public AuthTokenResponse emailLogin(EmailLoginRequest req) {
        AuthIdentity identity = authIdentityMapper.findByProviderAndEmail("email", req.getEmail());
        if (identity == null || !passwordEncoder.matches(req.getPassword(), identity.getPasswordHash())) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        // 탈퇴 유예기간 내(deleted_at IS NOT NULL)라면 계정 복구 후 로그인
        User user = restoreIfSoftDeleted(identity.getUserId());
        return issueTokens(user.getId(), user.getIsOnboarded());
    }

    public AuthTokenResponse tokenRefresh(TokenRefreshRequest req) {
        // JWT 서명·만료 검증
        Claims claims;
        try {
            claims = jwtProvider.getClaims(req.getRefresh());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        // access 토큰을 refresh 엔드포인트에 잘못 보내는 경우 차단
        if (!"refresh".equals(claims.get("type", String.class))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        // DB에서 토큰 조회 (만료된 토큰은 expires_at > NOW() 조건으로 이미 걸러짐)
        RefreshToken stored = refreshTokenMapper.findByToken(hash(req.getRefresh()));
        if (stored == null) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        // JWT subject와 DB user_id 교차검증 — DB 이상 상태에서 다른 유저 세션 생성 방지
        Long userId = Long.parseLong(claims.getSubject());
        if (!stored.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        // atomic DELETE로 1회용 보장 — 동시 요청 시 한 쪽만 통과 (affected rows == 0이면 이미 소비됨)
        if (refreshTokenMapper.consume(hash(req.getRefresh())) == 0) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        User user = userMapper.findById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        // 기존 토큰 삭제 + 새 토큰 쌍 발급 (rotation)
        return issueTokens(userId, user.getIsOnboarded());
    }

    public void logout(Long userId, String refreshToken) {
        // userId 조건을 함께 걸어 다른 유저의 토큰을 폐기하는 것을 방지
        refreshTokenMapper.deleteByTokenAndUserId(hash(refreshToken), userId);
    }

    // 이메일 provider가 없거나 존재하지 않는 이메일이어도 200을 반환 — 이메일 존재 여부를 노출하지 않음
    public void forgotPassword(ForgotPasswordRequest request) {
        AuthIdentity identity = authIdentityMapper.findByProviderAndEmail("email", request.getEmail());
        if (identity == null) {
            return;
        }

        // 기존 미사용 토큰 전부 무효화 후 새 토큰 발급
        passwordResetTokenMapper.deleteByUserId(identity.getUserId());
        String rawToken = generateSecureToken();
        PasswordResetToken prt = new PasswordResetToken();
        prt.setUserId(identity.getUserId());
        prt.setTokenHash(hash(rawToken));
        prt.setExpiresAt(LocalDateTime.now().plusHours(1));
        passwordResetTokenMapper.insert(prt);

        mailSender.sendPasswordReset(request.getEmail(), rawToken);
    }

    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = hash(request.getResetToken());
        PasswordResetToken prt = passwordResetTokenMapper.findByTokenHash(tokenHash);

        if (prt == null || prt.getUsedAt() != null || prt.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.INVALID_RESET_TOKEN);
        }

        AuthIdentity identity = authIdentityMapper.findByUserId(prt.getUserId());
        if (identity == null) {
            throw new BusinessException(ErrorCode.INVALID_RESET_TOKEN);
        }

        identity.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        authIdentityMapper.updatePasswordHash(identity);

        passwordResetTokenMapper.markUsed(tokenHash);
        // 비밀번호 변경 후 기존 세션 전체 무효화
        refreshTokenMapper.deleteByUserId(prt.getUserId());
    }

    // 비밀번호 검증·카카오 OAuth로 본인 확인이 끝난 뒤 호출 — 탈퇴 유예기간 중(deleted_at IS NOT NULL)이면
    // 계정 복구(deleted_at = NULL) 후 반환. 본인 확인 없는 가입 경로에서 복구를 처리하면
    // 이메일만 알아도 타인이 탈퇴 계정을 가로챌 수 있어, 반드시 인증된 로그인 흐름에서만 수행한다
    private User restoreIfSoftDeleted(Long userId) {
        User user = userMapper.findByIdIncludingDeleted(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getDeletedAt() != null) {
            if (user.getDeletedAt().isBefore(LocalDateTime.now().minusDays(30))) {
                throw new BusinessException(ErrorCode.USER_NOT_FOUND);
            }
            userMapper.restore(userId);
            user.setDeletedAt(null);
        }
        return user;
    }

    private AuthTokenResponse issueTokens(Long userId, boolean isOnboarded) {
        String access = jwtProvider.createAccessToken(userId);
        String refresh = jwtProvider.createRefreshToken(userId);

        // DB에는 해시만 저장 — 원본 JWT는 응답으로만 내보내고 서버에 남기지 않음
        LocalDateTime expiresAt = LocalDateTime.now()
                .plusSeconds(jwtProvider.getRefreshExpiryMs() / 1000);

        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setTokenHash(hash(refresh));
        rt.setExpiresAt(expiresAt);
        refreshTokenMapper.insert(rt);

        return new AuthTokenResponse(access, refresh, isOnboarded);
    }

    private String generateSecureToken() {
        byte[] bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

    private String emailPrefix(String email) {
        int atIdx = email.indexOf('@');
        return email.substring(0, Math.min(atIdx, 50));
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private String kakaoNickname(KakaoUserInfo kakaoUser) {
        String email = kakaoUser.getEmail();
        if (email != null && email.contains("@")) {
            return emailPrefix(email);
        }
        String uid = String.valueOf(kakaoUser.getId());
        return "kakao_" + uid.substring(Math.max(0, uid.length() - 6));
    }
}

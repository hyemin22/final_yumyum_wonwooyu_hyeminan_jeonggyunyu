package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.domain.AuthIdentity;
import com.yumyum.backend.auth.domain.RefreshToken;
import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.dto.EmailLoginRequest;
import com.yumyum.backend.auth.dto.EmailSignupRequest;
import com.yumyum.backend.auth.dto.KakaoLoginRequest;
import com.yumyum.backend.auth.dto.RestoreRequest;
import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.exception.AccountPendingRestoreException;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.auth.kakao.KakaoClient;
import com.yumyum.backend.auth.kakao.KakaoRegistrationHelper;
import com.yumyum.backend.auth.kakao.KakaoUserInfo;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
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
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    private final UserMapper userMapper;
    private final AuthIdentityMapper authIdentityMapper;
    private final RefreshTokenMapper refreshTokenMapper;
    private final RefreshTokenRevoker refreshTokenRevoker;
    private final JwtProvider jwtProvider;
    private final PasswordEncoder passwordEncoder;
    private final KakaoClient kakaoClient;
    private final KakaoRegistrationHelper kakaoRegistrationHelper;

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

        // 기존 유저 로그인 — 탈퇴 유예기간 내(deleted_at IS NOT NULL)면 복구 ticket을 던져 확인을 받는다
        User user = resolveLoginUser(identity.getUserId());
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

        // 탈퇴 유예기간 내(deleted_at IS NOT NULL)면 복구 ticket을 던져 확인을 받는다
        User user = resolveLoginUser(identity.getUserId());
        return issueTokens(user.getId(), user.getIsOnboarded());
    }

    // 탈퇴 유예기간 내 계정 복구를 사용자가 확인한 뒤 호출 — kakaoLogin/emailLogin이
    // 던진 AccountPendingRestoreException의 restore_token을 그대로 받는다.
    public AuthTokenResponse confirmRestore(RestoreRequest req) {
        Claims claims;
        try {
            claims = jwtProvider.getClaims(req.getRestoreToken());
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        if (!"restore".equals(claims.get("type", String.class))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        Long userId = Long.parseLong(claims.getSubject());
        User user = userMapper.findByIdIncludingDeleted(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getDeletedAt() != null) {
            if (user.getDeletedAt().isBefore(LocalDateTime.now().minusDays(30))) {
                throw new BusinessException(ErrorCode.USER_NOT_FOUND);
            }
            userMapper.restore(userId);
        }
        // deletedAt == null이면 이미 복구된 상태(중복 confirm) — 멱등하게 그냥 토큰을 발급한다
        return issueTokens(userId, user.getIsOnboarded());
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

        Long userId = Long.parseLong(claims.getSubject());

        // DB에서 토큰 조회 (만료된 토큰은 expires_at > NOW() 조건으로 이미 걸러짐)
        RefreshToken stored = refreshTokenMapper.findByToken(hash(req.getRefresh()));
        if (stored == null) {
            // 서명·만료(exp)는 통과했는데 DB에 없음 = 이미 회전돼 소비된 refresh의 재사용 → 탈취 의심.
            // 같은 family 전체를 폐기해 공격자가 들고 있는 회전 토큰과 피해자 세션을 함께 무효화한다
            // (RTR reuse 탐지, #36). family_id·userId 모두 같은 서명 JWT에서 나오므로 타 유저 family는
            // 지목 불가. consume()==0(동일 유효 토큰의 동시 요청 race)은 정상이라 여기서 폐기하지 않는다.
            // 폐기는 REQUIRES_NEW 빈으로 분리한다 — 아래 throw로 이 메서드 트랜잭션이 롤백돼도
            // 독립 트랜잭션에서 먼저 커밋돼 살아남아야 reuse 탐지가 실제로 동작한다.
            String familyId = claims.get("family_id", String.class);
            if (familyId != null) {
                refreshTokenRevoker.revokeFamily(familyId, userId);
            }
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        // JWT subject와 DB user_id 교차검증 — DB 이상 상태에서 다른 유저 세션 생성 방지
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
        // 기존 토큰 삭제 + 새 토큰 쌍 발급 (rotation) — familyId는 그대로 물려준다
        return issueTokens(userId, user.getIsOnboarded(), stored.getFamilyId());
    }

    // bearer 불요 — refresh 토큰 자체(서명 검증 JWT)로 본인 확인 후 폐기한다.
    // access가 만료돼도 refresh가 유효하면 로그아웃이 가능해야 하기 때문.
    // family_id(JWT claim)로 폐기한다 — DB 조회 없이 클라가 들고 있는 refresh의 claim만으로
    // 지목 가능하고, 그 값이 회전(rotation)으로 이미 DB에서 사라진 stale 토큰이어도 family_id는
    // 회전 전후 동일해 family 전체(=동시에 회전된 최신 토큰까지)가 함께 폐기된다 (#36).
    public void logout(String refreshToken) {
        Claims claims;
        try {
            claims = jwtProvider.getClaims(refreshToken);
        } catch (JwtException | IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }
        if (!"refresh".equals(claims.get("type", String.class))) {
            throw new BusinessException(ErrorCode.INVALID_TOKEN);
        }

        Long userId = Long.parseLong(claims.getSubject());
        String familyId = claims.get("family_id", String.class);
        if (familyId == null) {
            // 배포 이전 발급된 refresh는 family_id claim이 없다 → deleteByFamilyId(null)은 0행 no-op라
            // 로그아웃해도 세션이 남는다. legacy 구간 가드로 해당 유저의 전체 refresh를 폐기한다.
            refreshTokenMapper.deleteByUserId(userId);
            return;
        }
        // userId 조건을 함께 걸어 다른 유저의 family를 폐기하는 것을 방지
        refreshTokenMapper.deleteByFamilyId(familyId, userId);
    }

    // 비밀번호 검증·카카오 OAuth로 본인 확인이 끝난 뒤 호출. 탈퇴 유예기간 중(deleted_at IS NOT NULL)이면
    // 더 이상 자동 복구하지 않고, 복구 ticket을 담아 AccountPendingRestoreException을 던져
    // 사용자가 명시적으로 동의한 뒤에만(POST /auth/restore) 복구가 이뤄지게 한다(#확인없는 자동복구 제거).
    // 본인 확인 없는 가입 경로에서 복구를 처리하면 이메일만 알아도 타인이 탈퇴 계정을 가로챌 수 있어,
    // 반드시 인증된 로그인 흐름에서만 이 메서드를 호출한다.
    private User resolveLoginUser(Long userId) {
        User user = userMapper.findByIdIncludingDeleted(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.USER_NOT_FOUND);
        }
        if (user.getDeletedAt() != null) {
            if (user.getDeletedAt().isBefore(LocalDateTime.now().minusDays(30))) {
                throw new BusinessException(ErrorCode.USER_NOT_FOUND);
            }
            throw new AccountPendingRestoreException(jwtProvider.createRestoreToken(userId));
        }
        return user;
    }

    // 새 로그인(카카오·이메일 가입·로그인) — 새 family를 시작한다
    private AuthTokenResponse issueTokens(Long userId, boolean isOnboarded) {
        return issueTokens(userId, isOnboarded, UUID.randomUUID().toString());
    }

    // 회전(tokenRefresh)은 기존 family를 그대로 물려받아 호출한다
    private AuthTokenResponse issueTokens(Long userId, boolean isOnboarded, String familyId) {
        String access = jwtProvider.createAccessToken(userId);
        String refresh = jwtProvider.createRefreshToken(userId, familyId);

        // DB에는 해시만 저장 — 원본 JWT는 응답으로만 내보내고 서버에 남기지 않음
        LocalDateTime expiresAt = LocalDateTime.now()
                .plusSeconds(jwtProvider.getRefreshExpiryMs() / 1000);

        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setTokenHash(hash(refresh));
        rt.setFamilyId(familyId);
        rt.setExpiresAt(expiresAt);
        refreshTokenMapper.insert(rt);

        return new AuthTokenResponse(access, refresh, isOnboarded);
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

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
import com.yumyum.backend.auth.kakao.KakaoClient;
import com.yumyum.backend.auth.kakao.KakaoRegistrationHelper;
import com.yumyum.backend.auth.kakao.KakaoUserInfo;
import com.yumyum.backend.auth.mail.MailSender;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
import com.yumyum.backend.auth.mapper.PasswordResetTokenMapper;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserMapper userMapper;
    @Mock AuthIdentityMapper authIdentityMapper;
    @Mock RefreshTokenMapper refreshTokenMapper;
    @Mock PasswordResetTokenMapper passwordResetTokenMapper;
    @Mock JwtProvider jwtProvider;
    @Mock PasswordEncoder passwordEncoder;
    @Mock KakaoClient kakaoClient;
    @Mock KakaoRegistrationHelper kakaoRegistrationHelper;
    @Mock MailSender mailSender;
    @Mock Claims claims;

    @InjectMocks AuthService authService;

    // ─── kakaoLogin ───────────────────────────────────────────────────────

    @Test
    void kakaoLogin_신규가입_성공() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(12345L, "kakao@example.com");
        User newUser = user(1L, false);
        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "12345")).thenReturn(null);
        when(kakaoRegistrationHelper.register(any(), eq("12345"), eq("kakao@example.com"))).thenReturn(newUser);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        assertThat(result.isOnboarded()).isFalse();
        verify(kakaoRegistrationHelper).register(any(), eq("12345"), eq("kakao@example.com"));
    }

    @Test
    void kakaoLogin_기존유저_로그인_성공() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(12345L, "kakao@example.com");
        AuthIdentity existing = authIdentity(1L, "12345", "kakao");
        User user = user(1L, true);

        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "12345")).thenReturn(existing);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(user);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback"));

        assertThat(result.isOnboarded()).isTrue();
        verify(userMapper, never()).insert(any());
        verify(userMapper, never()).restore(any());
    }

    @Test
    void kakaoLogin_탈퇴유예기간_재로그인시_계정복구() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(12345L, "kakao@example.com");
        AuthIdentity existing = authIdentity(1L, "12345", "kakao");
        User softDeleted = user(1L, true, LocalDateTime.now().minusDays(3));

        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "12345")).thenReturn(existing);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(softDeleted);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        verify(userMapper).restore(1L);
    }

    @Test
    void kakaoLogin_탈퇴30일초과_복구거부() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(12345L, "kakao@example.com");
        AuthIdentity existing = authIdentity(1L, "12345", "kakao");
        User expired = user(1L, true, LocalDateTime.now().minusDays(31));

        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "12345")).thenReturn(existing);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(expired);

        assertThatThrownBy(() -> authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
        verify(userMapper, never()).restore(any());
    }

    @Test
    void kakaoLogin_이메일없는_카카오유저_신규가입() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(99999L, null);
        User newUser = user(2L, false);
        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "99999")).thenReturn(null);
        when(kakaoRegistrationHelper.register(any(), eq("99999"), isNull())).thenReturn(newUser);
        when(jwtProvider.createAccessToken(2L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(2L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        verify(kakaoRegistrationHelper).register(argThat(n -> n.startsWith("kakao_")), eq("99999"), isNull());
    }

    @Test
    void kakaoLogin_동시가입_충돌후_기존계정으로_로그인() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(12345L, "kakao@example.com");
        AuthIdentity existing = authIdentity(1L, "12345", "kakao");
        User user = user(1L, false);

        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "12345")).thenReturn(null);
        when(kakaoRegistrationHelper.register(any(), eq("12345"), eq("kakao@example.com")))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("uk_provider_uid"));
        when(kakaoRegistrationHelper.findExistingIdentity("kakao", "12345")).thenReturn(existing);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(user);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        verify(kakaoRegistrationHelper).findExistingIdentity("kakao", "12345");
    }

    @Test
    void kakaoLogin_유효하지않은_코드_401() {
        when(kakaoClient.getUserInfo("bad-code", "http://localhost:3000/callback"))
                .thenThrow(new BusinessException(ErrorCode.INVALID_TOKEN));

        assertThatThrownBy(() -> authService.kakaoLogin(kakaoRequest("bad-code", "http://localhost:3000/callback")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    // ─── emailSignup ───────────────────────────────────────────────────────

    @Test
    void emailSignup_성공() {
        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(null);
        doAnswer(inv -> { ((User) inv.getArgument(0)).setId(1L); return null; })
                .when(userMapper).insert(any(User.class));
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);
        when(passwordEncoder.encode(anyString())).thenReturn("hashed");

        AuthTokenResponse result = authService.emailSignup(signupRequest("test@example.com", "password"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        assertThat(result.getRefresh()).isEqualTo("refresh-token");
        assertThat(result.isOnboarded()).isFalse();
        verify(userMapper).insert(any(User.class));
        verify(authIdentityMapper).insert(any(AuthIdentity.class));
        verify(refreshTokenMapper).insert(any(RefreshToken.class));
    }

    @Test
    void emailSignup_이메일중복_409() {
        AuthIdentity existing = new AuthIdentity();
        when(authIdentityMapper.findByProviderAndEmail("email", "dup@example.com")).thenReturn(existing);

        assertThatThrownBy(() -> authService.emailSignup(signupRequest("dup@example.com", "password")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.EMAIL_DUPLICATE);
    }

    // ─── emailLogin ────────────────────────────────────────────────────────

    @Test
    void emailLogin_성공() {
        AuthIdentity identity = authIdentity(1L, "hashed");
        User user = user(1L, true);

        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(identity);
        when(passwordEncoder.matches("password", "hashed")).thenReturn(true);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(user);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.emailLogin(loginRequest("test@example.com", "password"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        assertThat(result.isOnboarded()).isTrue();
        verify(userMapper, never()).restore(any());
    }

    @Test
    void emailLogin_탈퇴유예기간_재로그인시_계정복구() {
        AuthIdentity identity = authIdentity(1L, "hashed");
        User softDeleted = user(1L, true, LocalDateTime.now().minusDays(10));

        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(identity);
        when(passwordEncoder.matches("password", "hashed")).thenReturn(true);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(softDeleted);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.emailLogin(loginRequest("test@example.com", "password"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        verify(userMapper).restore(1L);
    }

    @Test
    void emailLogin_탈퇴30일초과_복구거부() {
        AuthIdentity identity = authIdentity(1L, "hashed");
        User expired = user(1L, true, LocalDateTime.now().minusDays(31));

        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(identity);
        when(passwordEncoder.matches("password", "hashed")).thenReturn(true);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(expired);

        assertThatThrownBy(() -> authService.emailLogin(loginRequest("test@example.com", "password")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
        verify(userMapper, never()).restore(any());
    }

    @Test
    void emailLogin_계정없음_401() {
        when(authIdentityMapper.findByProviderAndEmail("email", "none@example.com")).thenReturn(null);

        assertThatThrownBy(() -> authService.emailLogin(loginRequest("none@example.com", "password")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    @Test
    void emailLogin_비밀번호틀림_401() {
        AuthIdentity identity = authIdentity(1L, "hashed");
        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(identity);
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThatThrownBy(() -> authService.emailLogin(loginRequest("test@example.com", "wrong")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_CREDENTIALS);
    }

    // ─── tokenRefresh ──────────────────────────────────────────────────────

    @Test
    void tokenRefresh_성공() {
        RefreshToken stored = storedRefreshToken(1L, "old-refresh");
        User user = user(1L, false);

        when(jwtProvider.getClaims("old-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(refreshTokenMapper.findByToken(hash("old-refresh"))).thenReturn(stored);
        when(refreshTokenMapper.consume(hash("old-refresh"))).thenReturn(1);
        when(userMapper.findById(1L)).thenReturn(user);
        when(jwtProvider.createAccessToken(1L)).thenReturn("new-access");
        when(jwtProvider.createRefreshToken(1L)).thenReturn("new-refresh");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.tokenRefresh(refreshRequest("old-refresh"));

        assertThat(result.getAccess()).isEqualTo("new-access");
        assertThat(result.getRefresh()).isEqualTo("new-refresh");
        verify(refreshTokenMapper).consume(hash("old-refresh"));
        verify(refreshTokenMapper).insert(any(RefreshToken.class));
    }

    @Test
    void tokenRefresh_잘못된JWT_401() {
        when(jwtProvider.getClaims("bad-token")).thenThrow(new JwtException("invalid"));

        assertThatThrownBy(() -> authService.tokenRefresh(refreshRequest("bad-token")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    void tokenRefresh_DB에없는토큰_401() {
        when(jwtProvider.getClaims("revoked")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(refreshTokenMapper.findByToken(hash("revoked"))).thenReturn(null);

        assertThatThrownBy(() -> authService.tokenRefresh(refreshRequest("revoked")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    void tokenRefresh_userId불일치_401() {
        RefreshToken stored = storedRefreshToken(2L, "stolen-refresh"); // userId=2
        when(jwtProvider.getClaims("stolen-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1"); // JWT는 userId=1
        when(refreshTokenMapper.findByToken(hash("stolen-refresh"))).thenReturn(stored);

        assertThatThrownBy(() -> authService.tokenRefresh(refreshRequest("stolen-refresh")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    @Test
    void tokenRefresh_동시요청_두번째는_401() {
        RefreshToken stored = storedRefreshToken(1L, "raced-refresh");
        when(jwtProvider.getClaims("raced-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(refreshTokenMapper.findByToken(hash("raced-refresh"))).thenReturn(stored);
        when(refreshTokenMapper.consume(hash("raced-refresh"))).thenReturn(0); // 이미 소비됨

        assertThatThrownBy(() -> authService.tokenRefresh(refreshRequest("raced-refresh")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    // ─── logout ────────────────────────────────────────────────────────────

    @Test
    void logout_성공() {
        authService.logout(1L, "some-refresh-token");
        verify(refreshTokenMapper).deleteByTokenAndUserId(hash("some-refresh-token"), 1L);
    }

    // ─── 헬퍼 ──────────────────────────────────────────────────────────────

    private EmailSignupRequest signupRequest(String email, String password) {
        EmailSignupRequest req = new EmailSignupRequest();
        req.setEmail(email);
        req.setPassword(password);
        req.setAgreeTerms(true);
        return req;
    }

    private EmailLoginRequest loginRequest(String email, String password) {
        EmailLoginRequest req = new EmailLoginRequest();
        req.setEmail(email);
        req.setPassword(password);
        return req;
    }

    private AuthIdentity authIdentity(Long userId, String hash) {
        AuthIdentity ai = new AuthIdentity();
        ai.setUserId(userId);
        ai.setProvider("email");
        ai.setPasswordHash(hash);
        return ai;
    }

    private AuthIdentity authIdentity(Long userId, String providerUid, String provider) {
        AuthIdentity ai = new AuthIdentity();
        ai.setUserId(userId);
        ai.setProvider(provider);
        ai.setProviderUid(providerUid);
        return ai;
    }

    private KakaoLoginRequest kakaoRequest(String code, String redirectUri) {
        KakaoLoginRequest req = new KakaoLoginRequest();
        req.setCode(code);
        req.setRedirectUri(redirectUri);
        return req;
    }

    private KakaoUserInfo kakaoUserInfo(Long id, String email) {
        KakaoUserInfo info = new KakaoUserInfo();
        info.setId(id);
        if (email != null) {
            KakaoUserInfo.KakaoAccount account = new KakaoUserInfo.KakaoAccount();
            account.setEmail(email);
            info.setKakaoAccount(account);
        }
        return info;
    }

    private User user(Long id, boolean onboarded) {
        User u = new User();
        u.setId(id);
        u.setIsOnboarded(onboarded);
        return u;
    }

    private User user(Long id, boolean onboarded, LocalDateTime deletedAt) {
        User u = user(id, onboarded);
        u.setDeletedAt(deletedAt);
        return u;
    }

    private TokenRefreshRequest refreshRequest(String token) {
        TokenRefreshRequest req = new TokenRefreshRequest();
        req.setRefresh(token);
        return req;
    }

    private RefreshToken storedRefreshToken(Long userId, String token) {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setTokenHash(token);
        rt.setExpiresAt(LocalDateTime.now().plusDays(7));
        return rt;
    }

    // ── 비밀번호 재설정 ──────────────────────────────────────────

    @Test
    void forgotPassword_이메일없으면_조용히_무시() {
        when(authIdentityMapper.findByProviderAndEmail("email", "none@example.com")).thenReturn(null);

        authService.forgotPassword(forgotRequest("none@example.com"));

        verify(passwordResetTokenMapper, never()).insert(any());
        verify(mailSender, never()).sendPasswordReset(any(), any());
    }

    @Test
    void forgotPassword_이메일있으면_기존토큰삭제_후_새토큰저장_및_메일발송() {
        AuthIdentity identity = authIdentity(1L, "hashed");
        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(identity);

        authService.forgotPassword(forgotRequest("test@example.com"));

        verify(passwordResetTokenMapper).deleteByUserId(1L);
        verify(passwordResetTokenMapper).insert(any());
        verify(mailSender).sendPasswordReset(eq("test@example.com"), anyString());
    }

    @Test
    void resetPassword_유효한토큰_비밀번호변경_및_세션무효화() {
        String rawToken = "validtoken";
        AuthIdentity identity = authIdentity(1L, "oldhash");
        identity.setId(10L);
        PasswordResetToken prt = passwordResetToken(1L, hash(rawToken), LocalDateTime.now().plusHours(1), null);

        when(passwordResetTokenMapper.findByTokenHash(hash(rawToken))).thenReturn(prt);
        when(authIdentityMapper.findByUserId(1L)).thenReturn(identity);
        when(passwordEncoder.encode("newpassword1")).thenReturn("newhash");

        authService.resetPassword(resetRequest(rawToken, "newpassword1"));

        verify(authIdentityMapper).updatePasswordHash(argThat(ai -> "newhash".equals(ai.getPasswordHash())));
        verify(passwordResetTokenMapper).markUsed(hash(rawToken));
        verify(refreshTokenMapper).deleteByUserId(1L);
    }

    @Test
    void resetPassword_이미사용된토큰_예외() {
        String rawToken = "usedtoken";
        PasswordResetToken prt = passwordResetToken(1L, hash(rawToken), LocalDateTime.now().plusHours(1), LocalDateTime.now().minusMinutes(5));

        when(passwordResetTokenMapper.findByTokenHash(hash(rawToken))).thenReturn(prt);

        assertThatThrownBy(() -> authService.resetPassword(resetRequest(rawToken, "newpassword1")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_RESET_TOKEN);
        verify(authIdentityMapper, never()).updatePasswordHash(any());
    }

    @Test
    void resetPassword_만료된토큰_예외() {
        String rawToken = "expiredtoken";
        PasswordResetToken prt = passwordResetToken(1L, hash(rawToken), LocalDateTime.now().minusSeconds(1), null);

        when(passwordResetTokenMapper.findByTokenHash(hash(rawToken))).thenReturn(prt);

        assertThatThrownBy(() -> authService.resetPassword(resetRequest(rawToken, "newpassword1")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_RESET_TOKEN);
    }

    @Test
    void resetPassword_존재하지않는토큰_예외() {
        when(passwordResetTokenMapper.findByTokenHash(any())).thenReturn(null);

        assertThatThrownBy(() -> authService.resetPassword(resetRequest("ghosttoken", "newpassword1")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_RESET_TOKEN);
    }

    private ForgotPasswordRequest forgotRequest(String email) {
        ForgotPasswordRequest req = new ForgotPasswordRequest();
        req.setEmail(email);
        return req;
    }

    private ResetPasswordRequest resetRequest(String token, String newPassword) {
        ResetPasswordRequest req = new ResetPasswordRequest();
        req.setResetToken(token);
        req.setNewPassword(newPassword);
        return req;
    }

    private PasswordResetToken passwordResetToken(Long userId, String tokenHash, LocalDateTime expiresAt, LocalDateTime usedAt) {
        PasswordResetToken prt = new PasswordResetToken();
        prt.setUserId(userId);
        prt.setTokenHash(tokenHash);
        prt.setExpiresAt(expiresAt);
        prt.setUsedAt(usedAt);
        return prt;
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(raw.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : bytes) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

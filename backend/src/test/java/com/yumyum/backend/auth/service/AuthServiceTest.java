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
import com.yumyum.backend.auth.kakao.KakaoClient;
import com.yumyum.backend.auth.kakao.KakaoRegistrationHelper;
import com.yumyum.backend.auth.kakao.KakaoUserInfo;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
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
    @Mock RefreshTokenRevoker refreshTokenRevoker;
    @Mock JwtProvider jwtProvider;
    @Mock PasswordEncoder passwordEncoder;
    @Mock KakaoClient kakaoClient;
    @Mock KakaoRegistrationHelper kakaoRegistrationHelper;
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
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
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
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback"));

        assertThat(result.isOnboarded()).isTrue();
        verify(userMapper, never()).insert(any());
        verify(userMapper, never()).restore(any());
    }

    // 탈퇴 유예기간 내 계정은 더 이상 로그인 즉시 자동 복구되지 않는다 — 복구 ticket을 담은
    // AccountPendingRestoreException을 던져 사용자 확인(POST /auth/restore)을 기다린다.
    @Test
    void kakaoLogin_탈퇴유예기간_재로그인시_복구ticket발급() {
        KakaoUserInfo kakaoUser = kakaoUserInfo(12345L, "kakao@example.com");
        AuthIdentity existing = authIdentity(1L, "12345", "kakao");
        User softDeleted = user(1L, true, LocalDateTime.now().minusDays(3));

        when(kakaoClient.getUserInfo("auth-code", "http://localhost:3000/callback")).thenReturn(kakaoUser);
        when(authIdentityMapper.findByProviderAndProviderUid("kakao", "12345")).thenReturn(existing);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(softDeleted);
        when(jwtProvider.createRestoreToken(1L)).thenReturn("restore-ticket");

        assertThatThrownBy(() -> authService.kakaoLogin(kakaoRequest("auth-code", "http://localhost:3000/callback")))
                .isInstanceOf(AccountPendingRestoreException.class)
                .extracting(e -> ((AccountPendingRestoreException) e).getRestoreToken())
                .isEqualTo("restore-ticket");
        verify(userMapper, never()).restore(any());
        verify(jwtProvider, never()).createAccessToken(any());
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
        when(jwtProvider.createRefreshToken(eq(2L), anyString())).thenReturn("refresh-token");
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
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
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
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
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
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.emailLogin(loginRequest("test@example.com", "password"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        assertThat(result.isOnboarded()).isTrue();
        verify(userMapper, never()).restore(any());
    }

    // 탈퇴 유예기간 내 계정은 더 이상 로그인 즉시 자동 복구되지 않는다 — 복구 ticket을 담은
    // AccountPendingRestoreException을 던져 사용자 확인(POST /auth/restore)을 기다린다.
    @Test
    void emailLogin_탈퇴유예기간_재로그인시_복구ticket발급() {
        AuthIdentity identity = authIdentity(1L, "hashed");
        User softDeleted = user(1L, true, LocalDateTime.now().minusDays(10));

        when(authIdentityMapper.findByProviderAndEmail("email", "test@example.com")).thenReturn(identity);
        when(passwordEncoder.matches("password", "hashed")).thenReturn(true);
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(softDeleted);
        when(jwtProvider.createRestoreToken(1L)).thenReturn("restore-ticket");

        assertThatThrownBy(() -> authService.emailLogin(loginRequest("test@example.com", "password")))
                .isInstanceOf(AccountPendingRestoreException.class)
                .extracting(e -> ((AccountPendingRestoreException) e).getRestoreToken())
                .isEqualTo("restore-ticket");
        verify(userMapper, never()).restore(any());
        verify(jwtProvider, never()).createAccessToken(any());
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

    // ─── confirmRestore ────────────────────────────────────────────────────
    // 로그인이 던진 AccountPendingRestoreException의 restore_token을 사용자 확인 후 보내는 흐름

    @Test
    void confirmRestore_유예기간내_복구후_토큰발급() {
        User softDeleted = user(1L, true, LocalDateTime.now().minusDays(3));

        when(jwtProvider.getClaims("restore-ticket")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("restore");
        when(claims.getSubject()).thenReturn("1");
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(softDeleted);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.confirmRestore(restoreRequest("restore-ticket"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        verify(userMapper).restore(1L);
    }

    @Test
    void confirmRestore_30일초과_USER_NOT_FOUND() {
        User expired = user(1L, true, LocalDateTime.now().minusDays(31));

        when(jwtProvider.getClaims("restore-ticket")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("restore");
        when(claims.getSubject()).thenReturn("1");
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(expired);

        assertThatThrownBy(() -> authService.confirmRestore(restoreRequest("restore-ticket")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.USER_NOT_FOUND);
        verify(userMapper, never()).restore(any());
    }

    // 같은 ticket으로 중복 confirm(이미 복구된 상태)해도 에러 없이 멱등하게 토큰만 다시 발급한다
    @Test
    void confirmRestore_이미복구된계정_중복confirm_멱등하게_토큰발급() {
        User alreadyRestored = user(1L, true);

        when(jwtProvider.getClaims("restore-ticket")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("restore");
        when(claims.getSubject()).thenReturn("1");
        when(userMapper.findByIdIncludingDeleted(1L)).thenReturn(alreadyRestored);
        when(jwtProvider.createAccessToken(1L)).thenReturn("access-token");
        when(jwtProvider.createRefreshToken(eq(1L), anyString())).thenReturn("refresh-token");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.confirmRestore(restoreRequest("restore-ticket"));

        assertThat(result.getAccess()).isEqualTo("access-token");
        verify(userMapper, never()).restore(any());
    }

    @Test
    void confirmRestore_유효하지않은ticket_INVALID_TOKEN() {
        when(jwtProvider.getClaims("garbage")).thenThrow(new JwtException("invalid"));

        assertThatThrownBy(() -> authService.confirmRestore(restoreRequest("garbage")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    // access/refresh 토큰을 restore 엔드포인트에 오용하는 것을 차단
    @Test
    void confirmRestore_access토큰을_restore자리에보냄_INVALID_TOKEN() {
        when(jwtProvider.getClaims("access-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");

        assertThatThrownBy(() -> authService.confirmRestore(restoreRequest("access-token")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
        verify(userMapper, never()).findByIdIncludingDeleted(any());
    }

    // ─── tokenRefresh ──────────────────────────────────────────────────────

    @Test
    void tokenRefresh_성공() {
        RefreshToken stored = storedRefreshToken(1L, "old-refresh", "fam-1");
        User user = user(1L, false);

        when(jwtProvider.getClaims("old-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(refreshTokenMapper.findByToken(hash("old-refresh"))).thenReturn(stored);
        when(refreshTokenMapper.consume(hash("old-refresh"))).thenReturn(1);
        when(userMapper.findById(1L)).thenReturn(user);
        when(jwtProvider.createAccessToken(1L)).thenReturn("new-access");
        when(jwtProvider.createRefreshToken(1L, "fam-1")).thenReturn("new-refresh");
        when(jwtProvider.getRefreshExpiryMs()).thenReturn(604800000L);

        AuthTokenResponse result = authService.tokenRefresh(refreshRequest("old-refresh"));

        assertThat(result.getAccess()).isEqualTo("new-access");
        assertThat(result.getRefresh()).isEqualTo("new-refresh");
        verify(refreshTokenMapper).consume(hash("old-refresh"));
        // 회전돼도 family_id는 그대로 물려받는다 — 로그아웃이 추적해야 할 값이 안 바뀌게 하는 핵심
        verify(refreshTokenMapper).insert(argThat(rt -> "fam-1".equals(rt.getFamilyId())));
    }

    @Test
    void tokenRefresh_잘못된JWT_401() {
        when(jwtProvider.getClaims("bad-token")).thenThrow(new JwtException("invalid"));

        assertThatThrownBy(() -> authService.tokenRefresh(refreshRequest("bad-token")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);
    }

    // 서명·만료(exp)는 유효한데 DB에 없음 = 이미 회전돼 소비된 refresh의 재사용 → 탈취 의심.
    // 같은 family 전체를 폐기(reuse 탐지)하고 INVALID_TOKEN을 던진다 (#36)
    @Test
    void tokenRefresh_회전된토큰재사용_family폐기_401() {
        when(jwtProvider.getClaims("reused")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("family_id", String.class)).thenReturn("fam-1");
        when(refreshTokenMapper.findByToken(hash("reused"))).thenReturn(null);

        assertThatThrownBy(() -> authService.tokenRefresh(refreshRequest("reused")))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);

        // 폐기는 REQUIRES_NEW 별도 빈으로 위임돼야 한다 — throw로 인한 롤백과 분리해 실제 커밋되도록
        verify(refreshTokenRevoker).revokeFamily("fam-1", 1L);
        verify(refreshTokenMapper, never()).consume(any());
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

        // consume()==0은 동일 유효 토큰의 동시 요청 race(정상 케이스) — reuse 탐지와 달리 family를 폐기하면 안 된다
        verify(refreshTokenRevoker, never()).revokeFamily(any(), any());
    }

    // ─── logout ────────────────────────────────────────────────────────────
    // bearer 불요 — refresh 토큰 자체(서명 검증 JWT)로 본인 확인 후 폐기한다.
    // family_id(JWT claim)로 폐기한다 — DB 조회(findByToken) 없이 지목 가능해야 함 (#36)

    @Test
    void logout_성공() {
        when(jwtProvider.getClaims("some-refresh-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("family_id", String.class)).thenReturn("fam-1");

        authService.logout("some-refresh-token");

        verify(refreshTokenMapper).deleteByFamilyId("fam-1", 1L);
        // DB에서 "정확한 현재 토큰 값"을 조회할 필요가 없다 — family_id는 JWT claim에서 바로 나온다
        verify(refreshTokenMapper, never()).findByToken(any());
    }

    // 회전(rotation)으로 클라가 들고 있는 refresh가 이미 DB에서 사라진 stale 값이어도, family_id는
    // 회전 전후 동일하므로 같은 결과로 폐기된다 (방금 회전된 최신 토큰까지 함께 삭제)
    @Test
    void logout_회전으로_stale해진_refresh도_family_id로_폐기() {
        when(jwtProvider.getClaims("stale-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("family_id", String.class)).thenReturn("fam-1");

        authService.logout("stale-refresh");

        verify(refreshTokenMapper).deleteByFamilyId("fam-1", 1L);
    }

    // 배포 이전 발급된 refresh는 family_id claim이 없다(null) → deleteByFamilyId(null)은 0행 no-op라
    // 로그아웃해도 세션이 남는 버그를 막기 위해 유저 전체 refresh를 폐기한다 (legacy 가드, #36)
    @Test
    void logout_family_id없는_legacy토큰_유저전체폐기() {
        when(jwtProvider.getClaims("legacy-refresh")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("refresh");
        when(claims.getSubject()).thenReturn("1");
        when(claims.get("family_id", String.class)).thenReturn(null);

        authService.logout("legacy-refresh");

        verify(refreshTokenMapper).deleteByUserId(1L);
        verify(refreshTokenMapper, never()).deleteByFamilyId(any(), any());
    }

    // 서명 검증 실패(위조·깨진 JWT) → INVALID_TOKEN, 폐기 시도 안 함
    @Test
    void logout_유효하지않은JWT_INVALID_TOKEN() {
        when(jwtProvider.getClaims("garbage")).thenThrow(new JwtException("invalid"));

        assertThatThrownBy(() -> authService.logout("garbage"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);

        verify(refreshTokenMapper, never()).deleteByFamilyId(any(), any());
    }

    // access 토큰을 refresh 자리에 잘못 넣어 보낸 경우 → INVALID_TOKEN, 폐기 시도 안 함
    @Test
    void logout_access토큰을refresh자리에보냄_INVALID_TOKEN() {
        when(jwtProvider.getClaims("access-token")).thenReturn(claims);
        when(claims.get("type", String.class)).thenReturn("access");

        assertThatThrownBy(() -> authService.logout("access-token"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_TOKEN);

        verify(refreshTokenMapper, never()).deleteByFamilyId(any(), any());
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

    private RestoreRequest restoreRequest(String restoreToken) {
        RestoreRequest req = new RestoreRequest();
        req.setRestoreToken(restoreToken);
        return req;
    }

    private RefreshToken storedRefreshToken(Long userId, String token) {
        return storedRefreshToken(userId, token, "fam-default");
    }

    private RefreshToken storedRefreshToken(Long userId, String token, String familyId) {
        RefreshToken rt = new RefreshToken();
        rt.setUserId(userId);
        rt.setTokenHash(token);
        rt.setFamilyId(familyId);
        rt.setExpiresAt(LocalDateTime.now().plusDays(7));
        return rt;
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

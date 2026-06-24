package com.yumyum.backend.auth.service;

import com.yumyum.backend.auth.domain.AuthIdentity;
import com.yumyum.backend.auth.domain.PasswordResetToken;
import com.yumyum.backend.auth.event.PasswordResetRequestedEvent;
import com.yumyum.backend.auth.mapper.AuthIdentityMapper;
import com.yumyum.backend.auth.mapper.PasswordResetTokenMapper;
import com.yumyum.backend.auth.mapper.RefreshTokenMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PasswordServiceTest {

    @Mock AuthIdentityMapper authIdentityMapper;
    @Mock PasswordResetTokenMapper passwordResetTokenMapper;
    @Mock RefreshTokenMapper refreshTokenMapper;
    @Mock PasswordEncoder passwordEncoder;
    @Mock ApplicationEventPublisher eventPublisher;

    private PasswordService passwordService;

    private PasswordService service() {
        return new PasswordService(
                authIdentityMapper, passwordResetTokenMapper, refreshTokenMapper,
                passwordEncoder, eventPublisher, 30L);
    }

    // ─── changePassword ──────────────────────────────────────────────────────

    @Test
    void changePassword_성공_비번교체_세션폐기() {
        passwordService = service();
        AuthIdentity identity = emailIdentity(1L, "old-hash");
        when(authIdentityMapper.findByUserIdAndProvider(1L, "email")).thenReturn(identity);
        when(passwordEncoder.matches("current", "old-hash")).thenReturn(true);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        passwordService.changePassword(1L, "current", "new-password");

        verify(authIdentityMapper).updatePasswordHash(1L, "email", "new-hash");
        verify(refreshTokenMapper).deleteByUserId(1L); // 변경 시 기존 세션 폐기
    }

    @Test
    void changePassword_현재비번불일치_INVALID_PASSWORD() {
        passwordService = service();
        when(authIdentityMapper.findByUserIdAndProvider(1L, "email"))
                .thenReturn(emailIdentity(1L, "old-hash"));
        when(passwordEncoder.matches("wrong", "old-hash")).thenReturn(false);

        // 401이 아닌 422(INVALID_PASSWORD) — 전역 인터셉터의 refresh→로그아웃 경로를 타지 않게 한다.
        assertThatThrownBy(() -> passwordService.changePassword(1L, "wrong", "new-password"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_PASSWORD);

        verify(authIdentityMapper, never()).updatePasswordHash(any(), any(), any());
        verify(refreshTokenMapper, never()).deleteByUserId(any());
    }

    @Test
    void changePassword_새비번_8자미만_INVALID_NEW_PASSWORD() {
        passwordService = service();
        when(authIdentityMapper.findByUserIdAndProvider(1L, "email"))
                .thenReturn(emailIdentity(1L, "old-hash"));
        when(passwordEncoder.matches("current", "old-hash")).thenReturn(true);

        assertThatThrownBy(() -> passwordService.changePassword(1L, "current", "short"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_NEW_PASSWORD);

        verify(authIdentityMapper, never()).updatePasswordHash(any(), any(), any());
        verify(refreshTokenMapper, never()).deleteByUserId(any());
    }

    @Test
    void changePassword_카카오전용계정_PASSWORD_LOGIN_NOT_SET() {
        passwordService = service();
        when(authIdentityMapper.findByUserIdAndProvider(1L, "email")).thenReturn(null);

        assertThatThrownBy(() -> passwordService.changePassword(1L, "current", "new-password"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.PASSWORD_LOGIN_NOT_SET);

        verify(authIdentityMapper, never()).updatePasswordHash(any(), any(), any());
    }

    // ─── forgotPassword ──────────────────────────────────────────────────────

    @Test
    void forgotPassword_가입된이메일_토큰생성_메일발송() {
        passwordService = service();
        when(authIdentityMapper.findByProviderAndEmail("email", "user@nyam.com"))
                .thenReturn(emailIdentity(7L, "hash"));

        passwordService.forgotPassword("user@nyam.com");

        verify(passwordResetTokenMapper).deleteByUserId(7L); // 직전 토큰 모두 정리(사용·미사용 무관)
        ArgumentCaptor<PasswordResetToken> captor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenMapper).insert(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(7L);
        assertThat(captor.getValue().getTokenHash()).hasSize(64); // SHA-256 hex
        assertThat(captor.getValue().getExpiresAt()).isNotNull();
        // 메일은 직접 발송하지 않고 이벤트로 위임한다(실제 발송은 커밋 이후 리스너에서).
        ArgumentCaptor<PasswordResetRequestedEvent> eventCaptor =
                ArgumentCaptor.forClass(PasswordResetRequestedEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        assertThat(eventCaptor.getValue().email()).isEqualTo("user@nyam.com");
        assertThat(eventCaptor.getValue().rawToken()).isNotBlank();
    }

    @Test
    void forgotPassword_미가입이메일_무음종료_메일없음() {
        passwordService = service();
        when(authIdentityMapper.findByProviderAndEmail("email", "nobody@nyam.com"))
                .thenReturn(null);

        passwordService.forgotPassword("nobody@nyam.com"); // 예외 없이 정상 종료(계정 열거 방지)

        verify(passwordResetTokenMapper, never()).insert(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void forgotPassword_비밀번호없는계정_무음종료_메일없음() {
        passwordService = service();
        // 카카오 전용 등 password_hash가 없는 계정은 재설정 대상이 아니다(토큰·메일 없음).
        when(authIdentityMapper.findByProviderAndEmail("email", "kakao@nyam.com"))
                .thenReturn(emailIdentity(9L, null));

        passwordService.forgotPassword("kakao@nyam.com");

        verify(passwordResetTokenMapper, never()).insert(any());
        verify(eventPublisher, never()).publishEvent(any());
    }

    // ─── resetPassword ───────────────────────────────────────────────────────

    @Test
    void resetPassword_유효토큰_비번교체_토큰소진_세션폐기() {
        passwordService = service();
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(7L);
        when(passwordResetTokenMapper.findUsableByHash(anyString())).thenReturn(token);
        when(passwordResetTokenMapper.consume(anyString())).thenReturn(1);
        when(passwordEncoder.encode("new-password")).thenReturn("new-hash");

        passwordService.resetPassword("raw-token", "new-password");

        verify(passwordResetTokenMapper).consume(anyString());
        verify(authIdentityMapper).updatePasswordHash(7L, "email", "new-hash");
        verify(refreshTokenMapper).deleteByUserId(7L);
    }

    @Test
    void resetPassword_없는_만료_토큰_INVALID_RESET_TOKEN() {
        passwordService = service();
        when(passwordResetTokenMapper.findUsableByHash(anyString())).thenReturn(null);

        assertThatThrownBy(() -> passwordService.resetPassword("bad", "new-password"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_RESET_TOKEN);

        verify(authIdentityMapper, never()).updatePasswordHash(any(), any(), any());
    }

    @Test
    void resetPassword_동시소진_두번째는_INVALID_RESET_TOKEN() {
        passwordService = service();
        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(7L);
        when(passwordResetTokenMapper.findUsableByHash(anyString())).thenReturn(token);
        when(passwordResetTokenMapper.consume(anyString())).thenReturn(0); // 이미 소진됨

        assertThatThrownBy(() -> passwordService.resetPassword("raw", "new-password"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_RESET_TOKEN);

        verify(authIdentityMapper, never()).updatePasswordHash(any(), any(), any());
        verify(refreshTokenMapper, never()).deleteByUserId(any());
    }

    private AuthIdentity emailIdentity(Long userId, String passwordHash) {
        AuthIdentity identity = new AuthIdentity();
        identity.setUserId(userId);
        identity.setProvider("email");
        identity.setPasswordHash(passwordHash);
        return identity;
    }
}

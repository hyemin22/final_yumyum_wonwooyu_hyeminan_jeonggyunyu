package com.yumyum.backend.auth.controller;

import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.exception.AccountPendingRestoreException;
import com.yumyum.backend.auth.jwt.JwtProvider;
import com.yumyum.backend.auth.service.AuthService;
import com.yumyum.backend.auth.service.PasswordService;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.common.exception.GlobalExceptionHandler;
import com.yumyum.backend.config.SecurityConfig;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean AuthService authService;
    @MockitoBean JwtProvider jwtProvider;
    @MockitoBean PasswordService passwordService;

    private static final AuthTokenResponse TOKEN_RESPONSE =
            new AuthTokenResponse("access-token", "refresh-token", false);

    // ─── kakaoLogin ───────────────────────────────────────────────────────

    @Test
    @DisplayName("카카오 로그인/가입 성공 → 200 + 토큰 반환")
    void kakaoLogin_성공_200() throws Exception {
        when(authService.kakaoLogin(any())).thenReturn(TOKEN_RESPONSE);

        mockMvc.perform(post("/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"auth-code\",\"redirect_uri\":\"http://localhost:3000/callback\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access").value("access-token"))
                .andExpect(jsonPath("$.refresh").value("refresh-token"))
                .andExpect(jsonPath("$.is_onboarded").value(false));
    }

    @Test
    @DisplayName("유효하지 않은 카카오 코드 → 401 INVALID_TOKEN")
    void kakaoLogin_유효하지않은코드_401() throws Exception {
        when(authService.kakaoLogin(any()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_TOKEN));

        mockMvc.perform(post("/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"bad-code\",\"redirect_uri\":\"http://localhost:3000/callback\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    @DisplayName("탈퇴 유예기간 계정으로 카카오 로그인 → 409 ACCOUNT_PENDING_RESTORE + restore_token")
    void kakaoLogin_탈퇴유예기간계정_409_복구ticket반환() throws Exception {
        when(authService.kakaoLogin(any()))
                .thenThrow(new AccountPendingRestoreException("restore-ticket"));

        mockMvc.perform(post("/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"auth-code\",\"redirect_uri\":\"http://localhost:3000/callback\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ACCOUNT_PENDING_RESTORE"))
                .andExpect(jsonPath("$.restore_token").value("restore-ticket"));
    }

    @Test
    @DisplayName("code 비어있음 → 400 INVALID_INPUT")
    void kakaoLogin_코드없음_400() throws Exception {
        mockMvc.perform(post("/auth/kakao")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"\",\"redirect_uri\":\"http://localhost:3000/callback\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── emailSignup ───────────────────────────────────────────────────────

    @Test
    @DisplayName("이메일 회원가입 성공 → 201 + 토큰 반환")
    void emailSignup_성공_201() throws Exception {
        when(authService.emailSignup(any())).thenReturn(TOKEN_RESPONSE);

        mockMvc.perform(post("/auth/email/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"secret123\",\"agree_terms\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.access").value("access-token"))
                .andExpect(jsonPath("$.refresh").value("refresh-token"))
                .andExpect(jsonPath("$.is_onboarded").value(false));
    }

    @Test
    @DisplayName("이메일 형식 오류 → 400 INVALID_INPUT")
    void emailSignup_이메일형식오류_400() throws Exception {
        mockMvc.perform(post("/auth/email/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"secret123\",\"agree_terms\":true}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("약관 미동의 → 400 INVALID_INPUT")
    void emailSignup_약관미동의_400() throws Exception {
        mockMvc.perform(post("/auth/email/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"secret123\",\"agree_terms\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    @Test
    @DisplayName("이메일 중복 → 409 EMAIL_DUPLICATE")
    void emailSignup_이메일중복_409() throws Exception {
        when(authService.emailSignup(any()))
                .thenThrow(new BusinessException(ErrorCode.EMAIL_DUPLICATE));

        mockMvc.perform(post("/auth/email/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dup@example.com\",\"password\":\"secret123\",\"agree_terms\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_DUPLICATE"));
    }

    // ─── emailLogin ────────────────────────────────────────────────────────

    @Test
    @DisplayName("이메일 로그인 성공 → 200 + 토큰 반환")
    void emailLogin_성공_200() throws Exception {
        when(authService.emailLogin(any())).thenReturn(TOKEN_RESPONSE);

        mockMvc.perform(post("/auth/email/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access").value("access-token"))
                .andExpect(jsonPath("$.refresh").value("refresh-token"));
    }

    @Test
    @DisplayName("자격증명 오류 → 401 INVALID_CREDENTIALS")
    void emailLogin_자격증명오류_401() throws Exception {
        when(authService.emailLogin(any()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        mockMvc.perform(post("/auth/email/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));
    }

    @Test
    @DisplayName("password 비어있음 → 400 INVALID_INPUT")
    void emailLogin_유효성실패_400() throws Exception {
        mockMvc.perform(post("/auth/email/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"test@example.com\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── restore ───────────────────────────────────────────────────────────
    // 로그인이 던진 409 ACCOUNT_PENDING_RESTORE의 restore_token을 사용자 확인 후 보내는 흐름

    @Test
    @DisplayName("복구 ticket 확정 성공 → 200 + 토큰 반환")
    void restore_성공_200() throws Exception {
        when(authService.confirmRestore(any())).thenReturn(TOKEN_RESPONSE);

        mockMvc.perform(post("/auth/restore")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restore_token\":\"restore-ticket\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access").value("access-token"))
                .andExpect(jsonPath("$.refresh").value("refresh-token"));
    }

    @Test
    @DisplayName("유효하지 않은 restore_token → 401 INVALID_TOKEN")
    void restore_유효하지않은ticket_401() throws Exception {
        when(authService.confirmRestore(any()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_TOKEN));

        mockMvc.perform(post("/auth/restore")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restore_token\":\"garbage\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    @DisplayName("restore_token 비어있음 → 400 INVALID_INPUT")
    void restore_토큰없음_400() throws Exception {
        mockMvc.perform(post("/auth/restore")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"restore_token\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ─── tokenRefresh ──────────────────────────────────────────────────────

    @Test
    @DisplayName("토큰 재발급 성공 → 200 + 새 토큰 반환")
    void tokenRefresh_성공_200() throws Exception {
        when(authService.tokenRefresh(any())).thenReturn(TOKEN_RESPONSE);

        mockMvc.perform(post("/auth/token/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refresh\":\"old-refresh-token\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.access").value("access-token"))
                .andExpect(jsonPath("$.refresh").value("refresh-token"));
    }

    @Test
    @DisplayName("유효하지 않은 refresh 토큰 → 401 INVALID_TOKEN")
    void tokenRefresh_잘못된토큰_401() throws Exception {
        when(authService.tokenRefresh(any()))
                .thenThrow(new BusinessException(ErrorCode.INVALID_TOKEN));

        mockMvc.perform(post("/auth/token/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refresh\":\"bad-token\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    // ─── logout ────────────────────────────────────────────────────────────
    // bearer 불요 — refresh 토큰 자체로 본인 확인 후 폐기한다(AuthService.logout).

    @Test
    @DisplayName("Authorization 헤더 없이 로그아웃 → 204, authService.logout(refresh) 호출 검증")
    void logout_헤더없이_성공_204() throws Exception {
        mockMvc.perform(post("/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refresh\":\"some-refresh-token\"}"))
                .andExpect(status().isNoContent());

        verify(authService).logout("some-refresh-token");
    }

    @Test
    @DisplayName("만료된 access 토큰을 굳이 같이 보내도 → 401 (JwtAuthFilter가 경로와 무관하게 처리)")
    void logout_만료된access를첨부해도_401() throws Exception {
        // permitAll이라도 JwtAuthFilter는 첨부된 bearer를 경로 불문 먼저 검증한다 —
        // 그래서 클라이언트가 만료된 access를 안 보내는 게 중요하다(별도 FE 수정 사항).
        when(jwtProvider.getClaims("expired-token")).thenThrow(ExpiredJwtException.class);

        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer expired-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refresh\":\"some-refresh-token\"}"))
                .andExpect(status().isUnauthorized());

        verify(authService, never()).logout(any());
    }

    @Test
    @DisplayName("유효한 access 토큰을 같이 보내도 logout 자체엔 영향 없음 → 204")
    void logout_유효한access를첨부해도_성공_204() throws Exception {
        Claims mockClaims = mock(Claims.class);
        when(jwtProvider.getClaims("valid-access")).thenReturn(mockClaims);
        when(mockClaims.get("type", String.class)).thenReturn("access");
        when(mockClaims.getSubject()).thenReturn("1");

        mockMvc.perform(post("/auth/logout")
                        .header("Authorization", "Bearer valid-access")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refresh\":\"some-refresh-token\"}"))
                .andExpect(status().isNoContent());

        verify(authService).logout("some-refresh-token");
    }
}

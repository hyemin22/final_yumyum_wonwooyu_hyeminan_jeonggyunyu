package com.yumyum.backend.auth.controller;

import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.dto.EmailLoginRequest;
import com.yumyum.backend.auth.dto.EmailSignupRequest;
import com.yumyum.backend.auth.dto.KakaoLoginRequest;
import com.yumyum.backend.auth.dto.LogoutRequest;
import com.yumyum.backend.auth.dto.PasswordForgotRequest;
import com.yumyum.backend.auth.dto.PasswordResetRequest;
import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.service.AuthService;
import com.yumyum.backend.auth.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final PasswordService passwordService;

    @PostMapping("/kakao")
    public ResponseEntity<AuthTokenResponse> kakaoLogin(@Valid @RequestBody KakaoLoginRequest request) {
        return ResponseEntity.ok(authService.kakaoLogin(request));
    }

    @PostMapping("/email/signup")
    public ResponseEntity<AuthTokenResponse> emailSignup(@Valid @RequestBody EmailSignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.emailSignup(request));
    }

    @PostMapping("/email/login")
    public ResponseEntity<AuthTokenResponse> emailLogin(@Valid @RequestBody EmailLoginRequest request) {
        return ResponseEntity.ok(authService.emailLogin(request));
    }

    @PostMapping("/token/refresh")
    public ResponseEntity<AuthTokenResponse> tokenRefresh(@Valid @RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(authService.tokenRefresh(request));
    }

    // bearer 불요 — refresh 토큰 자체(서명 검증된 JWT)로 본인 확인 후 폐기한다.
    // access가 만료됐어도 refresh가 유효하면 로그아웃(서버 측 세션 폐기)이 가능해야 한다.
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.getRefresh());
        return ResponseEntity.noContent().build();
    }

    // 비밀번호 재설정 1단계 — 가입 여부와 무관하게 항상 204(계정 열거 방지).
    // 가입된 이메일이면 재설정 링크 메일을 보낸다.
    @PostMapping("/password/forgot")
    public ResponseEntity<Void> passwordForgot(@Valid @RequestBody PasswordForgotRequest request) {
        passwordService.forgotPassword(request.getEmail());
        return ResponseEntity.noContent().build();
    }

    // 비밀번호 재설정 2단계 — 메일 링크의 1회용 토큰으로 새 비밀번호 설정.
    // 성공 시 해당 유저의 기존 세션(refresh)이 모두 폐기된다.
    @PostMapping("/password/reset")
    public ResponseEntity<Void> passwordReset(@Valid @RequestBody PasswordResetRequest request) {
        passwordService.resetPassword(request.getResetToken(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}

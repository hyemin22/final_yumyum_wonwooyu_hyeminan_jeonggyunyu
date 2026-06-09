package com.yumyum.backend.auth.controller;

import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.dto.EmailLoginRequest;
import com.yumyum.backend.auth.dto.EmailSignupRequest;
import com.yumyum.backend.auth.dto.ForgotPasswordRequest;
import com.yumyum.backend.auth.dto.KakaoLoginRequest;
import com.yumyum.backend.auth.dto.LogoutRequest;
import com.yumyum.backend.auth.dto.ResetPasswordRequest;
import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증·계정")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "카카오 OAuth 로그인·가입",
               description = "Authorization Code Flow — 프론트는 code만 전달. 탈퇴 유예기간(30일) 내 계정이면 자동 복구 후 로그인.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공"),
            @ApiResponse(responseCode = "401", description = "유효하지 않은 카카오 코드")
    })
    @PostMapping("/kakao")
    public ResponseEntity<AuthTokenResponse> kakaoLogin(@Valid @RequestBody KakaoLoginRequest request) {
        return ResponseEntity.ok(authService.kakaoLogin(request));
    }

    @Operation(summary = "이메일 회원가입", description = "가입 즉시 로그인 처리. 이메일 중복 시 409.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "가입 성공"),
            @ApiResponse(responseCode = "400", description = "유효성 검사 실패 (이메일 형식, 비밀번호 8자 미만, 약관 미동의)"),
            @ApiResponse(responseCode = "409", description = "이미 가입된 이메일")
    })
    @PostMapping("/email/signup")
    public ResponseEntity<AuthTokenResponse> emailSignup(@Valid @RequestBody EmailSignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.emailSignup(request));
    }

    @Operation(summary = "이메일 로그인", description = "탈퇴 유예기간(30일) 내 계정이면 자동 복구 후 로그인.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "로그인 성공"),
            @ApiResponse(responseCode = "401", description = "이메일 또는 비밀번호 불일치")
    })
    @PostMapping("/email/login")
    public ResponseEntity<AuthTokenResponse> emailLogin(@Valid @RequestBody EmailLoginRequest request) {
        return ResponseEntity.ok(authService.emailLogin(request));
    }

    @Operation(summary = "access 토큰 재발급",
               description = "refresh 토큰 rotation — 기존 refresh 토큰은 즉시 폐기되고 새 쌍 발급.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "재발급 성공"),
            @ApiResponse(responseCode = "401", description = "유효하지 않거나 만료된 refresh 토큰")
    })
    @PostMapping("/token/refresh")
    public ResponseEntity<AuthTokenResponse> tokenRefresh(@Valid @RequestBody TokenRefreshRequest request) {
        return ResponseEntity.ok(authService.tokenRefresh(request));
    }

    @Operation(summary = "로그아웃", description = "전달한 refresh 토큰만 폐기. 다른 기기 세션은 유지.")
    @ApiResponse(responseCode = "204", description = "로그아웃 성공")
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@AuthenticationPrincipal Long userId,
                                       @Valid @RequestBody LogoutRequest request) {
        authService.logout(userId, request.getRefresh());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "비밀번호 재설정 메일 발송",
               description = "이메일 미존재 시에도 항상 204 반환 (이메일 열거 공격 방지). 토큰 유효시간 1시간.")
    @ApiResponse(responseCode = "204", description = "발송 완료 (이메일 미존재 시에도 동일)")
    @PostMapping("/password/forgot")
    public ResponseEntity<Void> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        authService.forgotPassword(request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "비밀번호 재설정",
               description = "성공 시 해당 유저의 모든 refresh 토큰 폐기 (전 기기 로그아웃).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "변경 완료"),
            @ApiResponse(responseCode = "400", description = "토큰이 유효하지 않거나 만료됨 (이미 사용됨 포함)")
    })
    @PostMapping("/password/reset")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }
}

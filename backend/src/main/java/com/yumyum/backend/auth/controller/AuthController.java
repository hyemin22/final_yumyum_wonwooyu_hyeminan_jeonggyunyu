package com.yumyum.backend.auth.controller;

import com.yumyum.backend.auth.dto.AuthTokenResponse;
import com.yumyum.backend.auth.dto.ChangePasswordRequest;
import com.yumyum.backend.auth.dto.EmailLoginRequest;
import com.yumyum.backend.auth.dto.EmailSignupRequest;
import com.yumyum.backend.auth.dto.KakaoLoginRequest;
import com.yumyum.backend.auth.dto.LogoutRequest;
import com.yumyum.backend.auth.dto.PasswordForgotRequest;
import com.yumyum.backend.auth.dto.PasswordResetRequest;
import com.yumyum.backend.auth.dto.RestoreRequest;
import com.yumyum.backend.auth.dto.TokenRefreshRequest;
import com.yumyum.backend.auth.service.AuthService;
import com.yumyum.backend.auth.service.PasswordService;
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

@Tag(name = "인증")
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

    @Operation(
            summary = "탈퇴 유예기간 계정 복구 확정",
            description = "로그인(/auth/kakao, /auth/email/login) 시 탈퇴 유예기간(30일) 내 계정이 발견되면 "
                    + "자동 복구하지 않고 409(ACCOUNT_PENDING_RESTORE) 응답의 restore_token을 내려준다. "
                    + "사용자가 복구에 동의했을 때만 이 엔드포인트로 그 ticket을 보내 실제 복구(deleted_at = NULL)와 "
                    + "토큰 발급을 확정한다.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "복구 확정 + 로그인 토큰 발급"),
            @ApiResponse(responseCode = "401", description = "유효하지 않거나 만료된 restore_token(INVALID_TOKEN)"),
            @ApiResponse(responseCode = "404", description = "유예기간(30일) 초과로 이미 정리된 계정(USER_NOT_FOUND)")
    })
    @PostMapping("/restore")
    public ResponseEntity<AuthTokenResponse> restore(@Valid @RequestBody RestoreRequest request) {
        return ResponseEntity.ok(authService.confirmRestore(request));
    }

    // bearer 불요 — refresh 토큰 자체(서명 검증된 JWT)로 본인 확인 후 폐기한다.
    // access가 만료됐어도 refresh가 유효하면 로그아웃(서버 측 세션 폐기)이 가능해야 한다.
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        authService.logout(request.getRefresh());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "비밀번호 변경(로그인 상태)",
            description = "로그인 상태에서 현재 비밀번호 확인 후 새 비밀번호로 변경한다. "
                    + "성공 시 기존 모든 세션(refresh)이 폐기돼 재로그인이 필요하다. "
                    + "현재 비밀번호 불일치는 401이 아니라 422(INVALID_PASSWORD)로 응답한다 — "
                    + "전역 인터셉터가 보호 경로 401을 세션 만료로 보고 refresh→로그아웃을 태우므로 단순 오타가 강제 로그아웃이 되기 때문이다. "
                    + "카카오 전용 계정(비밀번호 미설정)은 409.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "변경 성공(기존 세션 전부 폐기)"),
            @ApiResponse(responseCode = "401", description = "미인증(Bearer 토큰 없음·만료)"),
            @ApiResponse(responseCode = "409", description = "비밀번호 로그인이 설정되지 않은 계정(PASSWORD_LOGIN_NOT_SET)"),
            @ApiResponse(responseCode = "422", description = "현재 비밀번호 불일치(INVALID_PASSWORD) 또는 새 비밀번호 형식 오류(INVALID_NEW_PASSWORD)")
    })
    @SecurityRequirement(name = "bearerAuth")
    @PostMapping("/password/change")
    public ResponseEntity<Void> passwordChange(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        passwordService.changePassword(
                userId, request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "비밀번호 재설정 링크 발송",
            description = "가입한 이메일로 1회용 재설정 링크를 보낸다. 계정 열거(존재 여부 노출)를 막기 위해 "
                    + "가입/미가입과 무관하게 항상 204를 반환한다(미가입이면 메일을 보내지 않음). "
                    + "토큰 원본은 메일 링크에만 담기고 DB에는 SHA-256 해시만 저장하며, 짧은 만료·1회용이다. "
                    + "로컬/데모 환경에서는 Mailpit UI(http://localhost:8025)에서 발송 메일을 확인한다.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "요청 접수(가입 여부와 무관하게 동일 응답)"),
            @ApiResponse(responseCode = "400", description = "이메일 형식 오류")
    })
    @PostMapping("/password/forgot")
    public ResponseEntity<Void> passwordForgot(@Valid @RequestBody PasswordForgotRequest request) {
        passwordService.forgotPassword(request.getEmail());
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "비밀번호 재설정 실행",
            description = "재설정 메일 링크의 1회용 토큰으로 새 비밀번호를 설정한다. 토큰은 검증 후 즉시 소진(1회용)되며, "
                    + "성공 시 해당 사용자의 모든 refresh 토큰이 폐기돼 기존 세션이 전부 무효화된다(재로그인 필요).")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "재설정 성공"),
            @ApiResponse(responseCode = "400", description = "유효하지 않거나 만료·사용된 토큰(INVALID_RESET_TOKEN) 또는 비밀번호 형식 오류")
    })
    @PostMapping("/password/reset")
    public ResponseEntity<Void> passwordReset(@Valid @RequestBody PasswordResetRequest request) {
        passwordService.resetPassword(request.getResetToken(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}

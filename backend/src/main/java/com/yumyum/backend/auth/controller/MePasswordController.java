package com.yumyum.backend.auth.controller;

import com.yumyum.backend.auth.dto.ChangePasswordRequest;
import com.yumyum.backend.auth.service.PasswordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "인증")
@RestController
@RequestMapping("/me/password")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class MePasswordController {

    private final PasswordService passwordService;

    @Operation(
            summary = "비밀번호 변경",
            description = "로그인 상태에서 현재 비밀번호 확인 후 새 비밀번호로 변경한다. "
                    + "변경 성공 시 기존 모든 세션(refresh)이 폐기돼 재로그인이 필요하다. "
                    + "카카오 전용 계정(비밀번호 미설정)은 409.")
    @PatchMapping
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody ChangePasswordRequest request) {
        passwordService.changePassword(
                userId, request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}

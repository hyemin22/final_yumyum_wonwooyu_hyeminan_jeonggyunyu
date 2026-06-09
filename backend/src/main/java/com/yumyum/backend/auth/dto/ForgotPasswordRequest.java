package com.yumyum.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "비밀번호 재설정 메일 발송 요청")
public class ForgotPasswordRequest {

    @NotBlank
    @Email
    @Schema(description = "가입한 이메일 주소", example = "user@example.com")
    private String email;
}

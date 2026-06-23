package com.yumyum.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "비밀번호 재설정 링크 발송 요청")
@Getter
@Setter
@NoArgsConstructor
public class PasswordForgotRequest {

    @Schema(description = "가입한 이메일 주소", example = "user@nyam.com", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Email
    private String email;
}

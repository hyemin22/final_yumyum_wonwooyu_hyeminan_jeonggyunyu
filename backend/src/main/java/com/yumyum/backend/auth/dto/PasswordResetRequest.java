package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "비밀번호 재설정 실행 요청")
@Getter
@Setter
@NoArgsConstructor
public class PasswordResetRequest {

    @Schema(description = "재설정 메일 링크에 담긴 1회용 토큰", example = "550e8400-e29b-41d4-a716-446655440000", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @JsonProperty("reset_token")
    private String resetToken;

    @Schema(description = "새 비밀번호(8자 이상)", example = "newpass123", minLength = 8, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(min = 8)
    @JsonProperty("new_password")
    private String newPassword;
}

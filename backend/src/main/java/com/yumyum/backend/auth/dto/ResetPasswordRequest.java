package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "비밀번호 재설정 요청")
public class ResetPasswordRequest {

    @NotBlank
    @JsonProperty("reset_token")
    @Schema(description = "메일로 수신한 재설정 토큰", example = "a3f1...")
    private String resetToken;

    @NotBlank
    @Size(min = 8)
    @JsonProperty("new_password")
    @Schema(description = "새 비밀번호 (최소 8자)", example = "newPass123")
    private String newPassword;
}

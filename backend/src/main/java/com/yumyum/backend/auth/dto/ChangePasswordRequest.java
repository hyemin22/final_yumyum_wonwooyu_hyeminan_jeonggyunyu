package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Schema(description = "비밀번호 변경 요청(로그인 상태)")
@Getter
@Setter
@NoArgsConstructor
public class ChangePasswordRequest {

    @Schema(description = "현재 비밀번호", example = "oldpass123", requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @JsonProperty("current_password")
    private String currentPassword;

    @Schema(description = "새 비밀번호(8자 이상)", example = "newpass123", minLength = 8, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @Size(min = 8)
    @JsonProperty("new_password")
    private String newPassword;
}

package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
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

    // 길이(8자 미만) 검증은 서비스에서 INVALID_NEW_PASSWORD(422)로 처리한다.
    // @Size를 두면 422가 아닌 400(INVALID_INPUT)으로 떨어져 FE 계약(422 INVALID_NEW_PASSWORD)과 어긋난다.
    @Schema(description = "새 비밀번호(8자 이상)", example = "newpass123", minLength = 8, requiredMode = Schema.RequiredMode.REQUIRED)
    @NotBlank
    @JsonProperty("new_password")
    private String newPassword;
}

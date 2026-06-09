package com.yumyum.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "access 토큰 재발급 요청")
public class TokenRefreshRequest {

    @NotBlank
    @Schema(description = "보유 중인 refresh 토큰")
    private String refresh;
}

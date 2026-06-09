package com.yumyum.backend.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "로그아웃 요청")
public class LogoutRequest {

    @NotBlank
    @Schema(description = "폐기할 refresh 토큰")
    private String refresh;
}

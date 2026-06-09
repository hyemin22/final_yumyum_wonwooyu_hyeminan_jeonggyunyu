package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "인증 토큰 응답")
public class AuthTokenResponse {

    @Schema(description = "JWT access 토큰 (Authorization: Bearer 헤더에 사용)")
    private String access;

    @Schema(description = "JWT refresh 토큰 (재발급 시 사용)")
    private String refresh;

    @JsonProperty("is_onboarded")
    @Schema(description = "온보딩 완료 여부. false이면 온보딩 화면으로 이동")
    private boolean onboarded;
}

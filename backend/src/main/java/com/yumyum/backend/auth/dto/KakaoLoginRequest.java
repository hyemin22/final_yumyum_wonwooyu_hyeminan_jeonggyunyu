package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "카카오 OAuth 로그인 요청")
public class KakaoLoginRequest {

    @NotBlank
    @Schema(description = "카카오 인가 코드", example = "abc123")
    private String code;

    @NotBlank
    @JsonProperty("redirect_uri")
    @Schema(description = "카카오 앱 등록 redirect URI", example = "https://example.com/oauth/kakao")
    private String redirectUri;
}

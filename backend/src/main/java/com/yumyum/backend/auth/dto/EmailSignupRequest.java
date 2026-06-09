package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "이메일 회원가입 요청")
public class EmailSignupRequest {

    @NotBlank
    @Email
    @Schema(description = "이메일 주소", example = "user@example.com")
    private String email;

    @NotBlank
    @Size(min = 8)
    @Schema(description = "비밀번호 (최소 8자)", example = "password123")
    private String password;

    @AssertTrue(message = "약관에 동의해야 합니다")
    @JsonProperty("agree_terms")
    @Schema(description = "이용약관 동의 여부 (true 필수)", example = "true")
    private boolean agreeTerms;
}

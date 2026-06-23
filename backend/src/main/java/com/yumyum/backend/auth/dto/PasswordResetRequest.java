package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PasswordResetRequest {

    @NotBlank
    @JsonProperty("reset_token")
    private String resetToken;

    @NotBlank
    @Size(min = 8)
    @JsonProperty("new_password")
    private String newPassword;
}

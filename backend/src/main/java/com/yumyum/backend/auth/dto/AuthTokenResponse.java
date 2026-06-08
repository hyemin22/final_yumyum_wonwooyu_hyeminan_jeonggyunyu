package com.yumyum.backend.auth.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthTokenResponse {
    private String access;
    private String refresh;
    @JsonProperty("is_onboarded")
    private boolean onboarded;
}

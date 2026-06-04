package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateProfileRequest {

    @Size(min = 1, max = 50)
    private String nickname;

    @JsonProperty("avatar_url")
    @Size(max = 2000)
    private String avatarUrl;
}

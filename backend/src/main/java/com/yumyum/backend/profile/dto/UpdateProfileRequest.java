package com.yumyum.backend.profile.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "닉네임·아바타 수정 요청 (수정할 필드만 포함)")
public class UpdateProfileRequest {

    @Size(min = 1, max = 50)
    @Schema(description = "닉네임 (1~50자)", example = "냠냠이")
    private String nickname;

    @JsonProperty("avatar_url")
    @Size(max = 2000)
    @Schema(description = "프로필 사진 URL", example = "https://cdn.example.com/avatar.jpg")
    private String avatarUrl;
}

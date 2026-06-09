package com.yumyum.backend.profile.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
@Schema(description = "아바타 업로드 응답")
public class AvatarResponse {

    @Schema(description = "S3 pre-signed URL (유효시간 60분). 이 URL을 PATCH /me의 avatar_url에 사용하지 말고, 내부적으로 key가 저장됨.")
    private final String url;
}

package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeDetail;
import lombok.Getter;

@Getter
public class RecipeUploaderResponse {

    private final Long id;
    private final String nickname;

    @JsonProperty("avatar_url")
    private final String avatarUrl;

    // 레시피 업로더의 공개 프로필 정보를 응답으로 구성한다.
    public RecipeUploaderResponse(RecipeDetail recipe) {
        this.id = recipe.getUploaderId();
        this.nickname = recipe.getUploaderNickname();
        this.avatarUrl = recipe.getUploaderAvatarUrl();
    }
}

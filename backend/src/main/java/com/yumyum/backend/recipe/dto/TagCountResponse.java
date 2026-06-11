package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.TagCount;
import lombok.Getter;

@Getter
public class TagCountResponse {

    private final Long id;
    private final String name;

    @JsonProperty("recipe_count")
    private final Long recipeCount;

    // 태그별 공개 레시피 집계 결과를 응답으로 변환한다
    public TagCountResponse(TagCount tag) {
        this.id = tag.getId();
        this.name = tag.getName();
        this.recipeCount = tag.getRecipeCount();
    }
}

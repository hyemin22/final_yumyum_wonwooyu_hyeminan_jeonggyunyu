package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** GET /my-recipes/{recipeId}/status 폴링 응답. */
@Getter
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RecipeImportStatusResponse {

    /** processing / review / live / failed */
    private final String status;

    /**
     * 세부 진행 단계. 처리 중에만 존재하는 휘발성 값.
     * transcript → ai → (완료시 null)
     */
    private final String stage;
}

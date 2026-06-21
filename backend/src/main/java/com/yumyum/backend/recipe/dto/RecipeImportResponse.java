package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;

/** POST /my-recipes/import 즉시 반환 응답. */
@Getter
@AllArgsConstructor
public class RecipeImportResponse {

    @JsonProperty("recipe_id")
    private final Long recipeId;

    private final String status;
}

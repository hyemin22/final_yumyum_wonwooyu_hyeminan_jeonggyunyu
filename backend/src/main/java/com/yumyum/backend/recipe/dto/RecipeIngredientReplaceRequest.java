package com.yumyum.backend.recipe.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class RecipeIngredientReplaceRequest {

    @NotNull
    @Valid
    private List<@NotNull RecipeIngredientItemRequest> items;
}

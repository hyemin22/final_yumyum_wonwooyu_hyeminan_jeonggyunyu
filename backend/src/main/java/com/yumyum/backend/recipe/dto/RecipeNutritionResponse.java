package com.yumyum.backend.recipe.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yumyum.backend.recipe.query.RecipeDetail;
import lombok.Getter;

@Getter
public class RecipeNutritionResponse {

    private final Integer kcal;

    @JsonProperty("carb_g")
    private final Float carbG;

    @JsonProperty("protein_g")
    private final Float proteinG;

    @JsonProperty("fat_g")
    private final Float fatG;

    // 레시피 전체 분량의 예상 영양성분 합계를 응답으로 구성한다.
    public RecipeNutritionResponse(RecipeDetail recipe) {
        this.kcal = recipe.getKcal();
        this.carbG = recipe.getCarbG();
        this.proteinG = recipe.getProteinG();
        this.fatG = recipe.getFatG();
    }
}

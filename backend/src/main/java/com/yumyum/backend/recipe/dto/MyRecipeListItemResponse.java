package com.yumyum.backend.recipe.dto;

import com.yumyum.backend.recipe.query.MyRecipeListItem;
import lombok.Getter;

import java.util.List;

// 피드 카드 응답(RecipeListItemResponse)에 import status를 더한 내 영상 목록 항목.
@Getter
public class MyRecipeListItemResponse extends RecipeListItemResponse {

    private final String status;

    public MyRecipeListItemResponse(MyRecipeListItem recipe, List<String> tags) {
        super(recipe, tags);
        this.status = recipe.getStatus();
    }
}

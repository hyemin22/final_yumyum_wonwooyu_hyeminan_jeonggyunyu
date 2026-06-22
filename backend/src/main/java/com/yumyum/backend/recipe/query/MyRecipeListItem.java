package com.yumyum.backend.recipe.query;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// 내 영상(import한 레시피) 목록 항목 — 피드 카드와 동일하되 import status를 추가로 가진다.
@Getter
@Setter
@NoArgsConstructor
public class MyRecipeListItem extends RecipeListItem {

    private String status;
}

package com.yumyum.backend.recipe.extract;

/**
 * GMS가 자막에서 추출한 재료 한 항목.
 * orderIdx는 RecipeImportResultWriter가 리스트 순서로 채운다.
 */
public record ExtractedIngredient(String name, String amount, String unit) {
}

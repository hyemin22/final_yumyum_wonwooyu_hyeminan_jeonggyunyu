package com.yumyum.backend.recipe.extract;

/**
 * GMS가 자막에서 추출한 조리 단계 한 항목.
 * orderIdx는 RecipeImportResultWriter가 리스트 순서로 채운다.
 */
public record ExtractedStep(String text, Integer startSec, Integer endSec) {
}

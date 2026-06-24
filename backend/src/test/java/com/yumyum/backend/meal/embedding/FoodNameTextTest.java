package com.yumyum.backend.meal.embedding;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class FoodNameTextTest {

    @Test
    @DisplayName("분류 접두사를 떼고 메뉴명만 남긴다")
    void forEmbedding_stripsCategoryPrefix() {
        assertThat(FoodNameText.forEmbedding("떡볶이_매콤 떡볶이")).isEqualTo("매콤 떡볶이");
        assertThat(FoodNameText.forEmbedding("라떼_그린민트 초콜릿 핫(HOT)")).isEqualTo("그린민트 초콜릿 핫(HOT)");
    }

    @Test
    @DisplayName("'_'가 없으면 원본 그대로 둔다")
    void forEmbedding_noUnderscore_keepsOriginal() {
        assertThat(FoodNameText.forEmbedding("콩조림")).isEqualTo("콩조림");
    }

    @Test
    @DisplayName("메뉴명이 비면(접두사만 있으면) 원본으로 폴백한다")
    void forEmbedding_emptyMenu_fallsBackToOriginal() {
        assertThat(FoodNameText.forEmbedding("떡볶이_")).isEqualTo("떡볶이_");
        assertThat(FoodNameText.forEmbedding("떡볶이_   ")).isEqualTo("떡볶이_   ");
    }

    @Test
    @DisplayName("첫 '_'만 기준으로 자른다(메뉴명에 '_'가 또 있어도 유지)")
    void forEmbedding_splitsOnFirstUnderscore() {
        assertThat(FoodNameText.forEmbedding("분류_메뉴_부가")).isEqualTo("메뉴_부가");
    }

    @Test
    @DisplayName("null은 null 그대로")
    void forEmbedding_null() {
        assertThat(FoodNameText.forEmbedding(null)).isNull();
    }
}

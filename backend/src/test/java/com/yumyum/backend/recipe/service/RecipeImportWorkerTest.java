package com.yumyum.backend.recipe.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RecipeImportWorkerTest {

    // GMS 제목이 있으면 그걸 그대로 쓴다
    @Test
    @DisplayName("GMS 제목이 non-blank → GMS 제목 사용")
    void resolveTitle_usesGmsTitle() {
        assertThat(RecipeImportWorker.resolveTitle("된장찌개", "원본 영상 제목"))
                .isEqualTo("된장찌개");
    }

    // GMS 제목이 null이면 파이썬(yt-dlp) 메타 제목으로 폴백한다
    @Test
    @DisplayName("GMS 제목 null → 파이썬 메타 제목으로 폴백")
    void resolveTitle_nullFallsBackToTranscriptTitle() {
        assertThat(RecipeImportWorker.resolveTitle(null, "원본 영상 제목"))
                .isEqualTo("원본 영상 제목");
    }

    // GMS 제목이 빈 문자열("")이어도 null과 동일하게 폴백한다 — null 체크만으로는 안 걸러지던 버그
    @Test
    @DisplayName("GMS 제목이 빈 문자열 → 파이썬 메타 제목으로 폴백")
    void resolveTitle_blankFallsBackToTranscriptTitle() {
        assertThat(RecipeImportWorker.resolveTitle("", "원본 영상 제목"))
                .isEqualTo("원본 영상 제목");
        assertThat(RecipeImportWorker.resolveTitle("   ", "원본 영상 제목"))
                .isEqualTo("원본 영상 제목");
    }

    // 둘 다 비어있으면 기본값으로 떨어진다
    @Test
    @DisplayName("GMS·파이썬 제목 둘 다 비어있음 → 기본값")
    void resolveTitle_bothBlank_defaultsToPlaceholder() {
        assertThat(RecipeImportWorker.resolveTitle(null, null)).isEqualTo("제목 없음");
        assertThat(RecipeImportWorker.resolveTitle("", "  ")).isEqualTo("제목 없음");
    }
}

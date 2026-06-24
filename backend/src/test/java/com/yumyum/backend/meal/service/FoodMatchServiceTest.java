package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.analyzer.EstimatedFoodItem;
import com.yumyum.backend.meal.embedding.EmbeddingClient;
import com.yumyum.backend.meal.embedding.FoodEmbeddingIndex;
import com.yumyum.backend.meal.embedding.FoodMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FoodMatchServiceTest {

    @Mock EmbeddingClient embeddingClient;
    @Mock FoodEmbeddingIndex foodEmbeddingIndex;

    FoodMatchService service;

    private EstimatedFoodItem item(String name) {
        return new EstimatedFoodItem(name, 100f, 100, 10f, 10f, 10f);
    }

    @BeforeEach
    void setUp() {
        service = new FoodMatchService(embeddingClient, foodEmbeddingIndex, 0.55);
    }

    @Test
    @DisplayName("인덱스가 준비 안 됐으면 임베딩 호출 없이 전부 null")
    void matchAll_indexNotReady() {
        when(foodEmbeddingIndex.isReady()).thenReturn(false);

        List<Long> result = service.matchAll(List.of(item("김치찌개"), item("된장국")));

        assertThat(result).containsExactly(null, null);
        verifyNoInteractions(embeddingClient);
    }

    @Test
    @DisplayName("항목별로 임계값 이상 매칭은 food_id, 미만은 null")
    void matchAll_threshold() {
        when(foodEmbeddingIndex.isReady()).thenReturn(true);
        float[] v1 = {1f, 0f};
        float[] v2 = {0f, 1f};
        when(embeddingClient.embed(List.of("김치찌개", "정체불명")))
                .thenReturn(List.of(v1, v2));
        when(foodEmbeddingIndex.best(eq(v1), anyDouble()))
                .thenReturn(Optional.of(new FoodMatch(7L, 0.8)));
        when(foodEmbeddingIndex.best(eq(v2), anyDouble()))
                .thenReturn(Optional.empty());

        List<Long> result = service.matchAll(List.of(item("김치찌개"), item("정체불명")));

        assertThat(result).containsExactly(7L, null);
    }

    @Test
    @DisplayName("임베딩 호출이 실패해도 예외 없이 전부 null")
    void matchAll_embeddingFails() {
        when(foodEmbeddingIndex.isReady()).thenReturn(true);
        when(embeddingClient.embed(any(List.class))).thenThrow(new RuntimeException("게이트웨이 오류"));

        List<Long> result = service.matchAll(List.of(item("김치찌개")));

        assertThat(result).containsExactly((Long) null);
    }

    @Test
    @DisplayName("빈 항목이면 빈 리스트")
    void matchAll_empty() {
        assertThat(service.matchAll(List.of())).isEmpty();
        verifyNoInteractions(embeddingClient);
    }
}

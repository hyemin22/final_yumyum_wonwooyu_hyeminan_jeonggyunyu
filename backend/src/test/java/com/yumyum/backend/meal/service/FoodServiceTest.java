package com.yumyum.backend.meal.service;

import com.yumyum.backend.meal.domain.Food;
import com.yumyum.backend.meal.dto.FoodSearchResponse;
import com.yumyum.backend.meal.embedding.EmbeddingClient;
import com.yumyum.backend.meal.embedding.FoodEmbeddingIndex;
import com.yumyum.backend.meal.embedding.FoodMatch;
import com.yumyum.backend.meal.mapper.FoodMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FoodServiceTest {

    @Mock FoodMapper foodMapper;
    @Mock EmbeddingClient embeddingClient;
    @Mock FoodEmbeddingIndex foodEmbeddingIndex;

    FoodService service;

    private Food food(long id, String name) {
        Food f = new Food();
        f.setId(id);
        f.setName(name);
        return f;
    }

    @BeforeEach
    void setUp() {
        service = new FoodService(foodMapper, embeddingClient, foodEmbeddingIndex, 0.30);
    }

    @Test
    @DisplayName("prefix 결과가 페이지를 채우면 부분일치·임베딩 호출 없이 그대로 반환")
    void search_prefixSufficient_noEmbedding() {
        when(foodMapper.search("닭", null, 2))
                .thenReturn(List.of(food(1L, "닭가슴살"), food(2L, "닭갈비")));

        FoodSearchResponse response = service.search("닭", null, 2);

        assertThat(response.getFoods()).extracting("id").containsExactly(1L, 2L);
        assertThat(response.getNextCursor()).isNull();
        verify(foodMapper, never()).searchContains(any(), any(), anyInt());
        verifyNoInteractions(embeddingClient);
        verify(foodEmbeddingIndex, never()).search(any(), anyInt(), anyDouble());
    }

    @Test
    @DisplayName("prefix가 못 채운 자리는 부분일치(LIKE '%q%')로 먼저 채우고, 시맨틱은 호출하지 않는다")
    void search_containsFillsBeforeSemantic() {
        when(foodMapper.search("매콤", null, 3)).thenReturn(List.of());
        when(foodMapper.searchContains("매콤", List.of(), 3))
                .thenReturn(List.of(food(9026L, "떡볶이_매콤 떡볶이"), food(9027L, "떡볶이_매콤 치즈 떡볶이")));

        FoodSearchResponse response = service.search("매콤", null, 3);

        assertThat(response.getFoods()).extracting("id").containsExactly(9026L, 9027L);
        verifyNoInteractions(embeddingClient);
        verify(foodEmbeddingIndex, never()).search(any(), anyInt(), anyDouble());
    }

    @Test
    @DisplayName("prefix가 부족하면 시맨틱으로 보충(점수순), 중복 제거")
    void search_semanticFill() {
        when(foodMapper.search("김치", null, 3)).thenReturn(List.of(food(1L, "김치찌개")));
        when(foodMapper.searchContains("김치", List.of(1L), 2)).thenReturn(List.of());
        when(foodEmbeddingIndex.isReady()).thenReturn(true);
        float[] qv = {1f, 0f};
        when(embeddingClient.embed("김치")).thenReturn(qv);
        when(foodEmbeddingIndex.search(eq(qv), anyInt(), eq(0.30)))
                .thenReturn(List.of(new FoodMatch(1L, 0.99), new FoodMatch(2L, 0.8), new FoodMatch(3L, 0.7)));
        when(foodMapper.findByIds(List.of(2L, 3L)))
                .thenReturn(List.of(food(3L, "배추김치"), food(2L, "김치만두")));

        FoodSearchResponse response = service.search("김치", null, 3);

        // prefix(1) + 시맨틱 보충(2,3) — exclude된 1은 시맨틱에서 빠지고, findByIds 순서와 무관하게 점수순(2,3) 유지
        assertThat(response.getFoods()).extracting("id").containsExactly(1L, 2L, 3L);
        assertThat(response.getNextCursor()).isNull();
    }

    @Test
    @DisplayName("임베딩 호출 실패 시 prefix 결과만으로 응답(검색은 막히지 않음)")
    void search_embeddingFailure_fallsBackToPrefix() {
        when(foodMapper.search("김치", null, 3)).thenReturn(List.of(food(1L, "김치찌개")));
        when(foodMapper.searchContains("김치", List.of(1L), 2)).thenReturn(List.of());
        when(foodEmbeddingIndex.isReady()).thenReturn(true);
        when(embeddingClient.embed("김치")).thenThrow(new RuntimeException("게이트웨이 오류"));

        FoodSearchResponse response = service.search("김치", null, 3);

        assertThat(response.getFoods()).extracting("id").containsExactly(1L);
        verify(foodMapper, never()).findByIds(any());
    }

    @Test
    @DisplayName("인덱스가 준비 안 됐으면 prefix·부분일치 결과만 반환")
    void search_indexNotReady() {
        when(foodMapper.search("김치", null, 3)).thenReturn(List.of(food(1L, "김치찌개")));
        when(foodMapper.searchContains("김치", List.of(1L), 2)).thenReturn(List.of());
        when(foodEmbeddingIndex.isReady()).thenReturn(false);

        FoodSearchResponse response = service.search("김치", null, 3);

        assertThat(response.getFoods()).extracting("id").containsExactly(1L);
        verifyNoInteractions(embeddingClient);
    }
}

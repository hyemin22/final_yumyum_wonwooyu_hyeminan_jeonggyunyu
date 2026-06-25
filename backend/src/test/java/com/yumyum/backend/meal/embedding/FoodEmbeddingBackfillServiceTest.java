package com.yumyum.backend.meal.embedding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.meal.mapper.FoodEmbeddingMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import org.mockito.InOrder;

@ExtendWith(MockitoExtension.class)
class FoodEmbeddingBackfillServiceTest {

    @Mock FoodEmbeddingMapper foodEmbeddingMapper;
    @Mock EmbeddingClient embeddingClient;
    @Mock FoodEmbeddingIndex foodEmbeddingIndex;

    FoodEmbeddingBackfillService service;

    private FoodEmbeddingTarget target(long id, String name) {
        FoodEmbeddingTarget t = new FoodEmbeddingTarget();
        t.setId(id);
        t.setName(name);
        return t;
    }

    @BeforeEach
    void setUp() {
        service = new FoodEmbeddingBackfillService(
                foodEmbeddingMapper, embeddingClient, foodEmbeddingIndex, new ObjectMapper());
    }

    // GMS 게이트웨이의 랜덤 5xx 같은 일시 오류는 같은 배치를 재시도하면 성공할 수 있다.
    @Test
    @DisplayName("배치 호출이 일시적으로 실패해도 재시도로 흡수해 적재를 완료한다")
    void backfillMissing_일시적실패후재시도성공() {
        List<FoodEmbeddingTarget> batch = List.of(target(1L, "김치찌개"), target(2L, "된장국"));
        when(foodEmbeddingMapper.findFoodsWithoutEmbedding(anyInt()))
                .thenReturn(batch)
                .thenReturn(List.of());
        when(embeddingClient.embed(List.of("김치찌개", "된장국")))
                .thenThrow(new RuntimeException("일시적 게이트웨이 오류"))
                .thenReturn(List.of(new float[]{1f, 0f}, new float[]{0f, 1f}));
        when(embeddingClient.model()).thenReturn("text-embedding-3-small");
        when(embeddingClient.dimensions()).thenReturn(256);

        int total = service.backfillMissing();

        assertThat(total).isEqualTo(2);
        verify(embeddingClient, times(2)).embed(List.of("김치찌개", "된장국"));
        verify(foodEmbeddingMapper).upsert(eq(1L), any(), anyInt(), any());
        verify(foodEmbeddingMapper).upsert(eq(2L), any(), anyInt(), any());
        verify(foodEmbeddingIndex).reload();
    }

    // 분류 접두사가 붙은 이름은 메뉴명만 떼어 임베딩한다("떡볶이_매콤 떡볶이"→"매콤 떡볶이").
    @Test
    @DisplayName("임베딩 호출에는 분류 접두사를 뗀 메뉴명을 넘긴다")
    void backfillMissing_분류접두사제거후임베딩() {
        List<FoodEmbeddingTarget> batch = List.of(target(1L, "떡볶이_매콤 떡볶이"), target(2L, "콩조림"));
        when(foodEmbeddingMapper.findFoodsWithoutEmbedding(anyInt()))
                .thenReturn(batch)
                .thenReturn(List.of());
        when(embeddingClient.embed(List.of("매콤 떡볶이", "콩조림")))
                .thenReturn(List.of(new float[]{1f, 0f}, new float[]{0f, 1f}));
        when(embeddingClient.model()).thenReturn("text-embedding-3-small");
        when(embeddingClient.dimensions()).thenReturn(1536);

        int total = service.backfillMissing();

        assertThat(total).isEqualTo(2);
        verify(embeddingClient).embed(List.of("매콤 떡볶이", "콩조림"));
        verify(foodEmbeddingMapper).upsert(eq(1L), any(), anyInt(), any());
        verify(foodEmbeddingMapper).upsert(eq(2L), any(), anyInt(), any());
        verify(foodEmbeddingIndex).reload();
    }

    // reembedAll은 전체 삭제 후 backfillMissing을 호출해 현재 model/dims로 전건 재생성한다.
    @Test
    @DisplayName("reembedAll은 deleteAll이 백필 앞에 호출되어 전건 재생성한다")
    void reembedAll_전체삭제후백필() {
        List<FoodEmbeddingTarget> batch = List.of(target(1L, "김치찌개"));
        when(foodEmbeddingMapper.findFoodsWithoutEmbedding(anyInt()))
                .thenReturn(batch)
                .thenReturn(List.of());
        when(embeddingClient.embed(List.of("김치찌개")))
                .thenReturn(List.of(new float[]{1f, 0f}));
        when(embeddingClient.model()).thenReturn("text-embedding-3-small");
        when(embeddingClient.dimensions()).thenReturn(1536);

        int total = service.reembedAll();

        assertThat(total).isEqualTo(1);
        // deleteAll이 백필(findFoodsWithoutEmbedding) 앞에 실행됨을 순서 검증.
        InOrder order = inOrder(foodEmbeddingMapper);
        order.verify(foodEmbeddingMapper).deleteAll();
        order.verify(foodEmbeddingMapper).findFoodsWithoutEmbedding(anyInt());
        verify(foodEmbeddingMapper).upsert(eq(1L), any(), anyInt(), any());
        verify(foodEmbeddingIndex).reload();
    }

    // 재시도를 모두 소진하면 더 이상 진행하지 않는다(이미 적재된 이전 배치는 멱등이라 유지됨).
    @Test
    @DisplayName("재시도를 모두 소진하면 예외를 던지고 해당 배치는 적재하지 않는다")
    void backfillMissing_재시도소진() {
        List<FoodEmbeddingTarget> batch = List.of(target(1L, "김치찌개"));
        when(foodEmbeddingMapper.findFoodsWithoutEmbedding(anyInt())).thenReturn(batch);
        when(embeddingClient.embed(List.of("김치찌개")))
                .thenThrow(new RuntimeException("게이트웨이 오류"));

        assertThatThrownBy(() -> service.backfillMissing())
                .isInstanceOf(RuntimeException.class);

        verify(embeddingClient, times(3)).embed(List.of("김치찌개"));
        verify(foodEmbeddingMapper, never()).upsert(any(), any(), anyInt(), any());
        verify(foodEmbeddingIndex, never()).reload();
    }
}

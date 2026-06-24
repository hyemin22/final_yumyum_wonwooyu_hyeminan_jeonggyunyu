package com.yumyum.backend.meal.embedding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.meal.mapper.FoodEmbeddingMapper;
import org.apache.ibatis.session.ResultContext;
import org.apache.ibatis.session.ResultHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FoodEmbeddingIndexTest {

    @Mock FoodEmbeddingMapper foodEmbeddingMapper;

    FoodEmbeddingIndex index;

    private FoodEmbeddingRow row(long foodId, String embedding) {
        FoodEmbeddingRow r = new FoodEmbeddingRow();
        r.setFoodId(foodId);
        r.setEmbedding(embedding);
        return r;
    }

    // fetchStream(handler)는 실제로는 MyBatis가 행마다 ResultContext를 만들어 handler를 호출한다.
    // 여기서는 그 흐름을 흉내내, 주어진 행들로 handler를 순서대로 호출하도록 스텁한다(dims는 전체 reload용).
    @SuppressWarnings("unchecked")
    private void stubRows(List<FoodEmbeddingRow> rows, int dims) {
        when(foodEmbeddingMapper.countAll()).thenReturn(rows.size());
        when(foodEmbeddingMapper.getDimensions()).thenReturn(dims);
        doAnswer(invocation -> {
            ResultHandler<FoodEmbeddingRow> handler = invocation.getArgument(0);
            for (FoodEmbeddingRow row : rows) {
                ResultContext<FoodEmbeddingRow> context = mock(ResultContext.class);
                when(context.getResultObject()).thenReturn(row);
                handler.handleResult(context);
            }
            return null;
        }).when(foodEmbeddingMapper).fetchStream(any());
    }

    @BeforeEach
    void setUp() {
        index = new FoodEmbeddingIndex(foodEmbeddingMapper, new ObjectMapper());
    }

    @Test
    @DisplayName("reload 전엔 비어 있고, reload 후 isReady=true")
    void reload_populatesIndex() {
        assertThat(index.isReady()).isFalse();

        stubRows(List.of(
                row(1L, "[1.0, 0.0]"),
                row(2L, "[0.0, 1.0]")), 2);
        index.reload();

        assertThat(index.isReady()).isTrue();
        assertThat(index.size()).isEqualTo(2);
    }

    @Test
    @DisplayName("search — 질의 방향과 가장 가까운 음식이 1순위, 점수 내림차순")
    void search_ranksByCosine() {
        stubRows(List.of(
                row(1L, "[1.0, 0.0]"),     // x축
                row(2L, "[0.0, 1.0]"),     // y축
                row(3L, "[1.0, 1.0]")), 2);   // 대각선
        index.reload();

        // x축에 가까운 질의 → food 1이 1순위
        List<FoodMatch> top = index.search(new float[]{0.9f, 0.1f}, 3, 0.0);

        assertThat(top).extracting(FoodMatch::foodId).containsExactly(1L, 3L, 2L);
        assertThat(top.get(0).score()).isGreaterThan(top.get(1).score());
    }

    @Test
    @DisplayName("search — minScore 미만은 제외")
    void search_filtersByMinScore() {
        stubRows(List.of(
                row(1L, "[1.0, 0.0]"),
                row(2L, "[0.0, 1.0]")), 2);   // 질의와 직교 → 코사인 0
        index.reload();

        List<FoodMatch> top = index.search(new float[]{1.0f, 0.0f}, 10, 0.5);

        assertThat(top).extracting(FoodMatch::foodId).containsExactly(1L);
    }

    @Test
    @DisplayName("best — 임계값 이상이면 최고점, 미만이면 비어 있음")
    void best_threshold() {
        stubRows(List.of(
                row(1L, "[1.0, 0.0]")), 2);
        index.reload();

        assertThat(index.best(new float[]{1.0f, 0.0f}, 0.9).map(FoodMatch::foodId)).contains(1L);
        assertThat(index.best(new float[]{0.0f, 1.0f}, 0.5)).isEmpty();
    }
}

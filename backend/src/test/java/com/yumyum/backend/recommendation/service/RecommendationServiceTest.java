package com.yumyum.backend.recommendation.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recommendation.mapper.RecommendationMapper;
import com.yumyum.backend.recommendation.query.RecommendationQuery;
import com.yumyum.backend.recommendation.support.DeficitKeywordResolver;
import com.yumyum.backend.recommendation.support.DeficitMacro;
import com.yumyum.backend.recommendation.support.RecommendationCursor;
import com.yumyum.backend.recommendation.support.RecommendationCursorCodec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {

    @Mock RecommendationMapper recommendationMapper;
    @Mock RecipeMapper recipeMapper;
    @Mock DeficitKeywordResolver deficitKeywordResolver;
    @Mock RecommendationCursorCodec recommendationCursorCodec;
    @InjectMocks RecommendationService recommendationService;

    // 부족 매크로를 산정할 수 없으면(콜드스타트 등) 인기순 폴백으로 조회한다.
    @Test
    @DisplayName("부족 매크로 없음(콜드스타트) → 인기순 폴백 조회")
    void getRecommendations_매크로없음_폴백조회() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(null);
        when(recommendationMapper.findPopularFallback(any()))
                .thenReturn(List.of(recipe(1L, 30)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, null, null, null, null, null, null, null);

        verify(recommendationMapper).findPopularFallback(any());
        verify(recommendationMapper, never()).findRecommendedRecipes(any());
    }

    // 부족 매크로가 있으면 해당 매크로로 추천 쿼리를 호출한다.
    @Test
    @DisplayName("부족 매크로 있음 → 해당 매크로로 조회")
    void getRecommendations_매크로있음_매크로로조회() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(DeficitMacro.PROTEIN);
        when(recommendationMapper.findRecommendedRecipes(any()))
                .thenReturn(List.of(recipe(1L, 30)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, null, null, null, null, null, null, null);

        ArgumentCaptor<RecommendationQuery> captor = ArgumentCaptor.forClass(RecommendationQuery.class);
        verify(recommendationMapper).findRecommendedRecipes(captor.capture());
        assertThat(captor.getValue().getMacro()).isEqualTo("PROTEIN");
    }

    // 매크로 매칭 결과가 0건이면 같은 페이지에서 인기순 폴백으로 전환한다.
    @Test
    @DisplayName("매크로 매칭 0건 → 인기순 폴백으로 전환")
    void getRecommendations_매크로매칭0건_폴백전환() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(DeficitMacro.PROTEIN);
        when(recommendationMapper.findRecommendedRecipes(any())).thenReturn(List.of());
        when(recommendationMapper.findPopularFallback(any()))
                .thenReturn(List.of(recipe(2L, 40)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());

        RecipeListResponse result = recommendationService.getRecommendations(
                1L, null, null, null, null, null, null, null);

        verify(recommendationMapper).findRecommendedRecipes(any());
        verify(recommendationMapper).findPopularFallback(any());
        assertThat(result.getItems()).hasSize(1);
    }

    // 요청 sort가 매퍼 쿼리에 그대로 전달되고, 다음 페이지 커서에도 담긴다(latest 기준값=createdAt).
    @Test
    @DisplayName("sort=latest → 쿼리·커서에 정렬 전달")
    void getRecommendations_sort_쿼리와커서에전달() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(null);
        when(recommendationMapper.findPopularFallback(any()))
                .thenReturn(List.of(recipe(2L, 20), recipe(1L, 10)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());
        when(recommendationCursorCodec.encode(any())).thenReturn("encoded");

        recommendationService.getRecommendations(1L, null, null, null, "latest", null, null, 1);

        ArgumentCaptor<RecommendationQuery> queryCaptor = ArgumentCaptor.forClass(RecommendationQuery.class);
        verify(recommendationMapper).findPopularFallback(queryCaptor.capture());
        assertThat(queryCaptor.getValue().getSort()).isEqualTo("latest");

        ArgumentCaptor<RecommendationCursor> cursorCaptor = ArgumentCaptor.forClass(RecommendationCursor.class);
        verify(recommendationCursorCodec).encode(cursorCaptor.capture());
        assertThat(cursorCaptor.getValue().getSort()).isEqualTo("latest");
    }

    // 허용되지 않는 sort 값은 400으로 거부한다.
    @Test
    @DisplayName("sort 허용값 외 → INVALID_INPUT")
    void getRecommendations_sort_허용값외_예외() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, null, null, null, "best", null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // window=daily면 오늘 1일 기준 resolveMacro()를 사용하고, 7일 기준 resolveMacro7Day()는 호출하지 않는다.
    @Test
    @DisplayName("window=daily → 오늘 1일 기준 resolveMacro 사용")
    void getRecommendations_window_daily_resolveMacro사용() {
        when(deficitKeywordResolver.resolveMacro(1L)).thenReturn(DeficitMacro.PROTEIN);
        when(recommendationMapper.findRecommendedRecipes(any()))
                .thenReturn(List.of(recipe(1L, 30)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, null, null, null, null, "daily", null, null);

        verify(deficitKeywordResolver).resolveMacro(1L);
        verify(deficitKeywordResolver, never()).resolveMacro7Day(any());
    }

    // window를 비우거나 weekly로 보내면(기본값) 기존 동작과 동일하게 resolveMacro7Day()를 사용한다.
    @Test
    @DisplayName("window=weekly(또는 미지정) → 최근 7일 기준 resolveMacro7Day 사용")
    void getRecommendations_window_weekly_resolveMacro7Day사용() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(null);
        when(recommendationMapper.findPopularFallback(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, null, null, null, null, "weekly", null, null);

        verify(deficitKeywordResolver).resolveMacro7Day(1L);
        verify(deficitKeywordResolver, never()).resolveMacro(any());
    }

    // 허용되지 않는 window 값은 400으로 거부한다.
    @Test
    @DisplayName("window 허용값 외 → INVALID_INPUT")
    void getRecommendations_window_허용값외_예외() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, null, null, null, null, "monthly", null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 2페이지 이후에는 1페이지에서 결정한 폴백 모드를 커서로 신뢰해 매크로 재산정 없이 폴백만 조회한다.
    @Test
    @DisplayName("폴백 모드 커서 → 매크로 재산정 없이 폴백 조회만 수행")
    void getRecommendations_폴백커서_재산정없이폴백조회() {
        RecommendationCursor cursor = new RecommendationCursor();
        cursor.setSort("popular");
        cursor.setSaveCount(40);
        cursor.setId(2L);
        cursor.setFallback(true);
        when(recommendationCursorCodec.decode("cursor")).thenReturn(cursor);
        when(recommendationMapper.findPopularFallback(any()))
                .thenReturn(List.of(recipe(1L, 30)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, null, null, null, null, null, "cursor", null);

        verify(recommendationMapper).findPopularFallback(any());
        verify(recommendationMapper, never()).findRecommendedRecipes(any());
        verify(deficitKeywordResolver, never()).resolveMacro(any());
    }

    // 매크로 매칭 모드 커서는 1페이지에서 결정한 매크로를 그대로 신뢰해 재산정 없이 그 매크로로만 조회한다.
    @Test
    @DisplayName("매크로 모드 커서 → 매크로 재산정 없이 커서의 매크로로 조회")
    void getRecommendations_매크로모드커서_재산정없이커서매크로로조회() {
        RecommendationCursor cursor = new RecommendationCursor();
        cursor.setSort("popular");
        cursor.setSaveCount(40);
        cursor.setId(2L);
        cursor.setFallback(false);
        cursor.setMacro("PROTEIN");
        when(recommendationCursorCodec.decode("cursor")).thenReturn(cursor);
        when(recommendationMapper.findRecommendedRecipes(any()))
                .thenReturn(List.of(recipe(1L, 30)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, null, null, null, null, null, "cursor", null);

        ArgumentCaptor<RecommendationQuery> captor = ArgumentCaptor.forClass(RecommendationQuery.class);
        verify(recommendationMapper).findRecommendedRecipes(captor.capture());
        assertThat(captor.getValue().getMacro()).isEqualTo("PROTEIN");
        verify(deficitKeywordResolver, never()).resolveMacro(any());
    }

    // 폴백 모드가 아닌 커서에 유효하지 않은 매크로 값이 담겨 있으면(변조 등) 400으로 거부한다.
    @Test
    @DisplayName("커서 매크로 값 불량 → INVALID_INPUT")
    void getRecommendations_커서매크로불량_예외() {
        RecommendationCursor cursor = new RecommendationCursor();
        cursor.setSort("popular");
        cursor.setSaveCount(40);
        cursor.setId(2L);
        cursor.setFallback(false);
        cursor.setMacro("INVALID");
        when(recommendationCursorCodec.decode("cursor")).thenReturn(cursor);

        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, null, null, null, null, null, "cursor", null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // exclude는 쉼표 구분과 반복 파라미터를 모두 지원해 ID 목록으로 파싱된다.
    @Test
    @DisplayName("exclude 파싱 → 쉼표·반복 파라미터 모두 ID 목록으로 변환")
    void getRecommendations_exclude_파싱() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(null);
        when(recommendationMapper.findPopularFallback(any())).thenReturn(List.of());

        recommendationService.getRecommendations(
                1L, null, null, List.of("1,2", "3"), null, null, null, null);

        ArgumentCaptor<RecommendationQuery> captor = ArgumentCaptor.forClass(RecommendationQuery.class);
        verify(recommendationMapper).findPopularFallback(captor.capture());
        assertThat(captor.getValue().getExcludeRecipeIds()).containsExactly(1L, 2L, 3L);
    }

    // exclude에 숫자로 변환할 수 없는 값이 있으면 400으로 거부한다.
    @Test
    @DisplayName("exclude 파싱 실패 → INVALID_INPUT")
    void getRecommendations_exclude_숫자아님_예외() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, null, null, List.of("abc"), null, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // limit이 1~100 범위를 벗어나면 400으로 거부한다.
    @Test
    @DisplayName("limit 범위 초과 → INVALID_INPUT")
    void getRecommendations_limit범위초과_예외() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, null, null, null, null, null, null, 101))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // max_minutes는 §5 화이트리스트(15/30/60)를 강요하지 않고 임의의 양수를 허용한다.
    @Test
    @DisplayName("max_minutes 임의 양수 → 화이트리스트 없이 허용")
    void getRecommendations_maxMinutes_임의값허용() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(null);
        when(recommendationMapper.findPopularFallback(any())).thenReturn(List.of());

        recommendationService.getRecommendations(1L, 45, null, null, null, null, null, null);

        ArgumentCaptor<RecommendationQuery> captor = ArgumentCaptor.forClass(RecommendationQuery.class);
        verify(recommendationMapper).findPopularFallback(captor.capture());
        assertThat(captor.getValue().getMaxMinutes()).isEqualTo(45);
    }

    // max_minutes가 0 이하면 400으로 거부한다.
    @Test
    @DisplayName("max_minutes 0 이하 → INVALID_INPUT")
    void getRecommendations_maxMinutes_0이하_예외() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, 0, null, null, null, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 허용되지 않는 난이도 값은 400으로 거부한다.
    @Test
    @DisplayName("difficulty 허용값 외 → INVALID_INPUT")
    void getRecommendations_difficulty_허용값외_예외() {
        assertThatThrownBy(() -> recommendationService.getRecommendations(
                1L, null, "very-hard", null, null, null, null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 다음 페이지가 있으면 over-fetch한 마지막 항목을 제거하고, 결정된 모드(fallback)를 커서에 담아 인코딩한다.
    @Test
    @DisplayName("다음 페이지 존재 → over-fetch 제거 후 fallback 플래그를 담은 커서 인코딩")
    void getRecommendations_다음페이지존재_폴백플래그포함커서인코딩() {
        when(deficitKeywordResolver.resolveMacro7Day(1L)).thenReturn(null);
        // limit=2 요청 → limit+1=3건을 over-fetch해 hasNext를 판정한다.
        when(recommendationMapper.findPopularFallback(any()))
                .thenReturn(List.of(recipe(3L, 30), recipe(2L, 20), recipe(1L, 10)));
        when(recipeMapper.findTagsByRecipeIds(any())).thenReturn(List.of());
        when(recommendationCursorCodec.encode(any())).thenReturn("encoded-cursor");

        RecipeListResponse result = recommendationService.getRecommendations(
                1L, null, null, null, null, null, null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getNextCursor()).isEqualTo("encoded-cursor");

        ArgumentCaptor<RecommendationCursor> cursorCaptor =
                ArgumentCaptor.forClass(RecommendationCursor.class);
        verify(recommendationCursorCodec).encode(cursorCaptor.capture());
        assertThat(cursorCaptor.getValue().getId()).isEqualTo(2L);
        assertThat(cursorCaptor.getValue().getSaveCount()).isEqualTo(20);
        assertThat(cursorCaptor.getValue().isFallback()).isTrue();
    }

    private RecipeListItem recipe(Long id, Integer saveCount) {
        RecipeListItem item = new RecipeListItem();
        item.setId(id);
        item.setTitle("레시피" + id);
        item.setSaveCount(saveCount);
        return item;
    }
}

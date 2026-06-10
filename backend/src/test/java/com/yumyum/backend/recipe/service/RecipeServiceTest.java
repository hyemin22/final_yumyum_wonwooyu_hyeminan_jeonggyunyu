package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.support.RecipeCursor;
import com.yumyum.backend.recipe.support.RecipeCursorCodec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

    @Mock RecipeMapper recipeMapper;
    @Mock RecipeCursorCodec recipeCursorCodec;
    @InjectMocks RecipeService recipeService;

    // 기본 조건으로 공개 레시피 목록을 최신순 조회한다
    @Test
    @DisplayName("레시피 목록 기본 조회 — 최신순·25개 요청")
    void getRecipes_기본조회() {
        RecipeListItem recipe = recipe(1L, "김치볶음밥");
        when(recipeMapper.findPublicRecipes(any()))
                .thenReturn(List.of(recipe));
        when(recipeMapper.findTagsByRecipeIds(List.of(1L)))
                .thenReturn(List.of(tag(1L, "한식")));

        RecipeListResponse result = recipeService.getRecipes(
                null, null, null, null, null, null);

        ArgumentCaptor<RecipeListQuery> captor =
                ArgumentCaptor.forClass(RecipeListQuery.class);
        verify(recipeMapper).findPublicRecipes(captor.capture());

        RecipeListQuery query = captor.getValue();
        assertThat(query.getSort()).isEqualTo("latest");
        assertThat(query.getLimit()).isEqualTo(25);
        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getTags())
                .containsExactly("한식");
        assertThat(result.getNextCursor()).isNull();
    }

    // 쉼표 및 반복 형식으로 전달된 필터의 공백과 중복을 제거한다
    @Test
    @DisplayName("태그·난이도 필터 정규화")
    void getRecipes_필터정규화() {
        when(recipeMapper.findPublicRecipes(any()))
                .thenReturn(List.of());

        recipeService.getRecipes(
                List.of("한식, 고단백", "한식"),
                List.of("easy,medium", "easy"),
                30,
                "latest",
                null,
                24);

        ArgumentCaptor<RecipeListQuery> captor =
                ArgumentCaptor.forClass(RecipeListQuery.class);
        verify(recipeMapper).findPublicRecipes(captor.capture());

        assertThat(captor.getValue().getTags())
                .containsExactly("한식", "고단백");
        assertThat(captor.getValue().getDifficulties())
                .containsExactly("easy", "medium");
    }

    // limit보다 한 건 더 조회되면 마지막 노출 항목을 기준으로 다음 커서를 만든다
    @Test
    @DisplayName("다음 페이지 존재 — 초과 항목 제거 및 커서 생성")
    void getRecipes_다음페이지_커서생성() {
        RecipeListItem first = recipe(3L, "첫 번째");
        RecipeListItem second = recipe(2L, "두 번째");
        RecipeListItem extra = recipe(1L, "다음 페이지 항목");

        when(recipeMapper.findPublicRecipes(any()))
                .thenReturn(List.of(first, second, extra));
        when(recipeMapper.findTagsByRecipeIds(List.of(3L, 2L)))
                .thenReturn(List.of());
        when(recipeCursorCodec.encode(any()))
                .thenReturn("next-cursor");

        RecipeListResponse result = recipeService.getRecipes(
                null, null, null, "latest", null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getNextCursor()).isEqualTo("next-cursor");

        ArgumentCaptor<RecipeCursor> cursorCaptor =
                ArgumentCaptor.forClass(RecipeCursor.class);
        verify(recipeCursorCodec).encode(cursorCaptor.capture());

        RecipeCursor cursor = cursorCaptor.getValue();
        assertThat(cursor.getSort()).isEqualTo("latest");
        assertThat(cursor.getId()).isEqualTo(2L);
        assertThat(cursor.getCreatedAt())
                .isEqualTo(second.getCreatedAt());
    }

    // 조회 결과가 비어 있으면 태그 조회와 다음 커서 생성을 생략한다
    @Test
    @DisplayName("빈 레시피 목록 반환")
    void getRecipes_빈목록() {
        when(recipeMapper.findPublicRecipes(any()))
                .thenReturn(List.of());

        RecipeListResponse result = recipeService.getRecipes(
                null, null, null, "latest", null, 24);

        assertThat(result.getItems()).isEmpty();
        assertThat(result.getNextCursor()).isNull();
        verify(recipeMapper, never()).findTagsByRecipeIds(any());
        verify(recipeCursorCodec, never()).encode(any());
    }

    // 지원하지 않는 정렬값은 매퍼 호출 전에 거부한다
    @Test
    @DisplayName("지원하지 않는 정렬값 → INVALID_INPUT")
    void getRecipes_잘못된정렬값() {
        assertInvalidInput(() -> recipeService.getRecipes(
                null, null, null, "recommended", null, 24));

        verifyNoInteractions(recipeMapper);
    }

    // 정의되지 않은 난이도는 매퍼 호출 전에 거부한다
    @Test
    @DisplayName("지원하지 않는 난이도 → INVALID_INPUT")
    void getRecipes_잘못된난이도() {
        assertInvalidInput(() -> recipeService.getRecipes(
                null, List.of("expert"), null,
                "latest", null, 24));

        verifyNoInteractions(recipeMapper);
    }

    // 화면에서 제공하지 않는 조리시간 조건은 거부한다
    @Test
    @DisplayName("지원하지 않는 조리시간 → INVALID_INPUT")
    void getRecipes_잘못된조리시간() {
        assertInvalidInput(() -> recipeService.getRecipes(
                null, null, 20, "latest", null, 24));

        verifyNoInteractions(recipeMapper);
    }

    // 페이지 크기는 1 이상 60 이하만 허용한다
    @Test
    @DisplayName("페이지 크기 범위 초과 → INVALID_INPUT")
    void getRecipes_limit초과() {
        assertInvalidInput(() -> recipeService.getRecipes(
                null, null, null, "latest", null, 61));

        verifyNoInteractions(recipeMapper);
    }

    // 다른 정렬 방식에서 발급된 커서는 재사용할 수 없다
    @Test
    @DisplayName("정렬 방식과 커서 불일치 → INVALID_INPUT")
    void getRecipes_커서정렬불일치() {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("popular");
        cursor.setId(10L);
        cursor.setSaveCount(100);

        when(recipeCursorCodec.decode("cursor"))
                .thenReturn(cursor);

        assertInvalidInput(() -> recipeService.getRecipes(
                null, null, null, "latest", "cursor", 24));

        verifyNoInteractions(recipeMapper);
    }

    // 필수 정렬 기준값이 누락된 커서는 거부한다
    @Test
    @DisplayName("최신순 커서의 생성시각 누락 → INVALID_INPUT")
    void getRecipes_커서기준값누락() {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort("latest");
        cursor.setId(10L);

        when(recipeCursorCodec.decode("cursor"))
                .thenReturn(cursor);

        assertInvalidInput(() -> recipeService.getRecipes(
                null, null, null, "latest", "cursor", 24));

        verifyNoInteractions(recipeMapper);
    }

    private RecipeListItem recipe(Long id, String title) {
        RecipeListItem recipe = new RecipeListItem();
        recipe.setId(id);
        recipe.setTitle(title);
        recipe.setSource("youtube");
        recipe.setSaveCount(10);
        recipe.setCreatedAt(LocalDateTime.of(
                2026, 6, 10, 12, 0).plusSeconds(id));
        return recipe;
    }

    private RecipeTagRow tag(Long recipeId, String tagName) {
        RecipeTagRow row = new RecipeTagRow();
        row.setRecipeId(recipeId);
        row.setTagName(tagName);
        return row;
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }
}

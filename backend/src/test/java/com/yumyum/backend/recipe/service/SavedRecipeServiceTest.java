package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.dto.RecipeSaveResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.SavedRecipeMapper;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.query.SavedRecipeListItem;
import com.yumyum.backend.recipe.query.SavedRecipeListQuery;
import com.yumyum.backend.recipe.support.SavedRecipeCursor;
import com.yumyum.backend.recipe.support.SavedRecipeCursorCodec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SavedRecipeServiceTest {

    @Mock SavedRecipeMapper savedRecipeMapper;
    @Mock RecipeMapper recipeMapper;
    @Mock SavedRecipeCursorCodec savedRecipeCursorCodec;
    @InjectMocks SavedRecipeService savedRecipeService;

    // 처음 저장한 레시피의 저장 관계와 저장 수를 함께 증가시킨다.
    @Test
    @DisplayName("레시피 최초 저장 성공")
    void saveRecipe_firstSave_incrementsCount() {
        when(savedRecipeMapper.findLiveRecipeSaveCountForUpdate(1L))
                .thenReturn(10);
        when(savedRecipeMapper.insertSavedRecipe(3L, 1L))
                .thenReturn(1);

        RecipeSaveResponse result =
                savedRecipeService.saveRecipe(3L, 1L);

        assertThat(result.isSaved()).isTrue();
        assertThat(result.getSaveCount()).isEqualTo(11);
        verify(savedRecipeMapper).incrementRecipeSaveCount(1L);

        InOrder order = inOrder(savedRecipeMapper);
        order.verify(savedRecipeMapper)
                .findLiveRecipeSaveCountForUpdate(1L);
        order.verify(savedRecipeMapper)
                .insertSavedRecipe(3L, 1L);
        order.verify(savedRecipeMapper)
                .incrementRecipeSaveCount(1L);
    }

    // 중복 저장은 성공 응답을 반환하고 저장 수를 변경하지 않는다.
    @Test
    @DisplayName("중복 저장 멱등 성공")
    void saveRecipe_duplicate_doesNotIncrementCount() {
        when(savedRecipeMapper.findLiveRecipeSaveCountForUpdate(1L))
                .thenReturn(10);
        when(savedRecipeMapper.insertSavedRecipe(3L, 1L))
                .thenReturn(0);

        RecipeSaveResponse result =
                savedRecipeService.saveRecipe(3L, 1L);

        assertThat(result.isSaved()).isTrue();
        assertThat(result.getSaveCount()).isEqualTo(10);
        verify(savedRecipeMapper, never())
                .incrementRecipeSaveCount(anyLong());
    }

    // 저장 관계가 삭제된 경우 레시피 저장 수를 함께 감소시킨다.
    @Test
    @DisplayName("레시피 저장 취소 성공")
    void cancelRecipeSave_savedRecipe_decrementsCount() {
        when(savedRecipeMapper.findLiveRecipeSaveCountForUpdate(1L))
                .thenReturn(10);
        when(savedRecipeMapper.deleteSavedRecipe(3L, 1L))
                .thenReturn(1);

        RecipeSaveResponse result =
                savedRecipeService.cancelRecipeSave(3L, 1L);

        assertThat(result.isSaved()).isFalse();
        assertThat(result.getSaveCount()).isEqualTo(9);
        verify(savedRecipeMapper).decrementRecipeSaveCount(1L);
    }

    // 미저장 레시피 취소는 성공 응답을 반환하고 저장 수를 변경하지 않는다.
    @Test
    @DisplayName("미저장 취소 멱등 성공")
    void cancelRecipeSave_notSaved_doesNotDecrementCount() {
        when(savedRecipeMapper.findLiveRecipeSaveCountForUpdate(1L))
                .thenReturn(10);
        when(savedRecipeMapper.deleteSavedRecipe(3L, 1L))
                .thenReturn(0);

        RecipeSaveResponse result =
                savedRecipeService.cancelRecipeSave(3L, 1L);

        assertThat(result.isSaved()).isFalse();
        assertThat(result.getSaveCount()).isEqualTo(10);
        verify(savedRecipeMapper, never())
                .decrementRecipeSaveCount(anyLong());
    }

    // 공개 레시피가 없으면 저장 관계를 변경하지 않고 레시피 없음 예외를 발생시킨다.
    @Test
    @DisplayName("저장 대상 live 레시피 없음 → RECIPE_NOT_FOUND")
    void saveRecipe_liveRecipeNotFound() {
        when(savedRecipeMapper.findLiveRecipeSaveCountForUpdate(1L))
                .thenReturn(null);

        assertRecipeNotFound(() ->
                savedRecipeService.saveRecipe(3L, 1L));

        verify(savedRecipeMapper, never())
                .insertSavedRecipe(anyLong(), anyLong());
    }

    // 기본 조건으로 최근 저장순 목록을 limit보다 한 건 더 조회한다.
    @Test
    @DisplayName("저장 목록 기본 조회")
    void getSavedRecipes_defaultCondition() {
        when(savedRecipeMapper.findSavedRecipes(any()))
                .thenReturn(List.of());

        RecipeListResponse result =
                savedRecipeService.getSavedRecipes(
                        3L, null, null, null);

        ArgumentCaptor<SavedRecipeListQuery> captor =
                ArgumentCaptor.forClass(SavedRecipeListQuery.class);
        verify(savedRecipeMapper).findSavedRecipes(captor.capture());

        SavedRecipeListQuery query = captor.getValue();
        assertThat(query.getUserId()).isEqualTo(3L);
        assertThat(query.getSort()).isEqualTo("recent");
        assertThat(query.getLimit()).isEqualTo(25);
        assertThat(result.getItems()).isEmpty();
        assertThat(result.getNextCursor()).isNull();
        verify(recipeMapper, never()).findTagsByRecipeIds(any());
    }

    // 현재 페이지 항목의 태그를 레시피 ID별로 조립한다.
    @Test
    @DisplayName("저장 목록 태그 조립")
    void getSavedRecipes_mapsTags() {
        SavedRecipeListItem recipe = recipe(1L, 10);
        when(savedRecipeMapper.findSavedRecipes(any()))
                .thenReturn(List.of(recipe));
        when(recipeMapper.findTagsByRecipeIds(List.of(1L)))
                .thenReturn(List.of(
                        tag(1L, "한식"),
                        tag(1L, "고단백")));

        RecipeListResponse result =
                savedRecipeService.getSavedRecipes(
                        3L, "recent", null, 24);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getTags())
                .containsExactly("한식", "고단백");
    }

    // 초과 조회 항목을 제거하고 마지막 노출 항목으로 다음 커서를 만든다.
    @Test
    @DisplayName("저장 목록 다음 커서 생성")
    void getSavedRecipes_hasNextPage() {
        SavedRecipeListItem first = recipe(3L, 30);
        SavedRecipeListItem second = recipe(2L, 20);
        SavedRecipeListItem extra = recipe(1L, 10);

        when(savedRecipeMapper.findSavedRecipes(any()))
                .thenReturn(List.of(first, second, extra));
        when(recipeMapper.findTagsByRecipeIds(List.of(3L, 2L)))
                .thenReturn(List.of());
        when(savedRecipeCursorCodec.encode(any()))
                .thenReturn("next-cursor");

        RecipeListResponse result =
                savedRecipeService.getSavedRecipes(
                        3L, "popular", null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getNextCursor())
                .isEqualTo("next-cursor");

        ArgumentCaptor<SavedRecipeCursor> captor =
                ArgumentCaptor.forClass(SavedRecipeCursor.class);
        verify(savedRecipeCursorCodec).encode(captor.capture());

        assertThat(captor.getValue().getSort())
                .isEqualTo("popular");
        assertThat(captor.getValue().getRecipeId())
                .isEqualTo(2L);
        assertThat(captor.getValue().getSaveCount())
                .isEqualTo(20);
    }

    // 조리시간이 없는 마지막 항목도 다음 페이지 커서로 생성한다.
    @Test
    @DisplayName("조리시간 미등록 커서 생성")
    void getSavedRecipes_shortestNullCursor() {
        SavedRecipeListItem recipe = recipe(2L, 10);
        recipe.setCookMinutes(null);
        SavedRecipeListItem extra = recipe(1L, 5);

        when(savedRecipeMapper.findSavedRecipes(any()))
                .thenReturn(List.of(recipe, extra));
        when(recipeMapper.findTagsByRecipeIds(List.of(2L)))
                .thenReturn(List.of());

        savedRecipeService.getSavedRecipes(
                3L, "shortest", null, 1);

        ArgumentCaptor<SavedRecipeCursor> captor =
                ArgumentCaptor.forClass(SavedRecipeCursor.class);
        verify(savedRecipeCursorCodec).encode(captor.capture());

        assertThat(captor.getValue().getCookMinutes()).isNull();
        assertThat(captor.getValue().getRecipeId()).isEqualTo(2L);
    }

    // 지원하지 않는 저장 목록 정렬값은 매퍼 호출 전에 거부한다.
    @Test
    @DisplayName("잘못된 저장 목록 정렬 → INVALID_INPUT")
    void getSavedRecipes_invalidSort() {
        assertInvalidInput(() ->
                savedRecipeService.getSavedRecipes(
                        3L, "latest", null, 24));

        verifyNoInteractions(savedRecipeMapper);
    }

    // 저장 목록 페이지 크기는 1 이상 60 이하만 허용한다.
    @Test
    @DisplayName("저장 목록 limit 초과 → INVALID_INPUT")
    void getSavedRecipes_invalidLimit() {
        assertInvalidInput(() ->
                savedRecipeService.getSavedRecipes(
                        3L, "recent", null, 61));

        verifyNoInteractions(savedRecipeMapper);
    }

    // 다른 정렬에서 발급한 커서는 저장 목록 조회에 사용할 수 없다.
    @Test
    @DisplayName("저장 목록 커서 정렬 불일치 → INVALID_INPUT")
    void getSavedRecipes_cursorSortMismatch() {
        SavedRecipeCursor cursor = new SavedRecipeCursor();
        cursor.setSort("popular");
        cursor.setRecipeId(1L);
        cursor.setSaveCount(10);

        when(savedRecipeCursorCodec.decode("cursor"))
                .thenReturn(cursor);

        assertInvalidInput(() ->
                savedRecipeService.getSavedRecipes(
                        3L, "recent", "cursor", 24));

        verify(savedRecipeMapper, never())
                .findSavedRecipes(any());
    }

    // 최근 저장순 커서에 저장 시각이 없으면 잘못된 요청으로 처리한다.
    @Test
    @DisplayName("최근 저장순 커서 기준값 누락 → INVALID_INPUT")
    void getSavedRecipes_recentCursorMissingSavedAt() {
        SavedRecipeCursor cursor = new SavedRecipeCursor();
        cursor.setSort("recent");
        cursor.setRecipeId(1L);

        when(savedRecipeCursorCodec.decode("cursor"))
                .thenReturn(cursor);

        assertInvalidInput(() ->
                savedRecipeService.getSavedRecipes(
                        3L, "recent", "cursor", 24));
    }

    // 테스트용 저장 레시피 조회 항목을 생성한다.
    private SavedRecipeListItem recipe(Long id, int saveCount) {
        SavedRecipeListItem recipe = new SavedRecipeListItem();
        recipe.setId(id);
        recipe.setTitle("저장 레시피 " + id);
        recipe.setSource("youtube");
        recipe.setSaveCount(saveCount);
        recipe.setCookMinutes(15);
        recipe.setCreatedAt(LocalDateTime.of(
                2026, 6, 10, 12, 0));
        recipe.setSavedAt(LocalDateTime.of(
                2026, 6, 11, 12, 0).plusSeconds(id));
        return recipe;
    }

    // 테스트용 레시피 태그 조회 행을 생성한다.
    private RecipeTagRow tag(Long recipeId, String name) {
        RecipeTagRow tag = new RecipeTagRow();
        tag.setRecipeId(recipeId);
        tag.setTagName(name);
        return tag;
    }

    // 잘못된 입력 예외와 오류 코드를 함께 검증한다.
    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e ->
                        ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    // 레시피 없음 예외와 오류 코드를 함께 검증한다.
    private void assertRecipeNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e ->
                        ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND);
    }
}

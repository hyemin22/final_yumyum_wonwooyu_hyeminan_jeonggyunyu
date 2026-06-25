package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.MyRecipeListResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.query.MyRecipeListItem;
import com.yumyum.backend.recipe.query.MyRecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.support.MyRecipeCursor;
import com.yumyum.backend.recipe.support.MyRecipeCursorCodec;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MyRecipeListServiceTest {

    @Mock RecipeMapper recipeMapper;
    @Mock MyRecipeCursorCodec myRecipeCursorCodec;
    @InjectMocks MyRecipeListService myRecipeListService;

    // 기본 조건은 사용자 id로 limit보다 한 건 더 조회하고, 빈 결과면 태그를 조회하지 않는다.
    @Test
    @DisplayName("내 영상 목록 기본 조회")
    void getMyRecipes_defaultCondition() {
        when(recipeMapper.findRecipesByUploader(any())).thenReturn(List.of());

        MyRecipeListResponse result =
                myRecipeListService.getMyRecipes(3L, "recent", null, null);

        ArgumentCaptor<MyRecipeListQuery> captor =
                ArgumentCaptor.forClass(MyRecipeListQuery.class);
        verify(recipeMapper).findRecipesByUploader(captor.capture());

        assertThat(captor.getValue().getUserId()).isEqualTo(3L);
        assertThat(captor.getValue().getLimit()).isEqualTo(21);
        assertThat(captor.getValue().getCursor()).isNull();
        assertThat(result.getItems()).isEmpty();
        assertThat(result.getNextCursor()).isNull();
        verify(recipeMapper, never()).findTagsByRecipeIds(any());
    }

    // 항목에 import status와 태그를 함께 매핑한다.
    @Test
    @DisplayName("내 영상 목록 status·태그 매핑")
    void getMyRecipes_mapsStatusAndTags() {
        when(recipeMapper.findRecipesByUploader(any()))
                .thenReturn(List.of(recipe(1L, "live")));
        when(recipeMapper.findTagsByRecipeIds(List.of(1L)))
                .thenReturn(List.of(tag(1L, "한식"), tag(1L, "고단백")));

        MyRecipeListResponse result =
                myRecipeListService.getMyRecipes(3L, "recent", null, 24);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getStatus()).isEqualTo("live");
        assertThat(result.getItems().get(0).getTags())
                .containsExactly("한식", "고단백");
    }

    // 초과 조회분을 제거하고 마지막 노출 항목 id로 다음 커서를 만든다.
    @Test
    @DisplayName("내 영상 목록 다음 커서 생성")
    void getMyRecipes_hasNextPage() {
        when(recipeMapper.findRecipesByUploader(any()))
                .thenReturn(List.of(
                        recipe(5L, "live"),
                        recipe(4L, "live"),
                        recipe(3L, "live")));
        when(recipeMapper.findTagsByRecipeIds(List.of(5L, 4L)))
                .thenReturn(List.of());
        when(myRecipeCursorCodec.encode(any())).thenReturn("next-cursor");

        MyRecipeListResponse result =
                myRecipeListService.getMyRecipes(3L, "recent", null, 2);

        assertThat(result.getItems()).hasSize(2);
        assertThat(result.getNextCursor()).isEqualTo("next-cursor");

        ArgumentCaptor<MyRecipeCursor> captor =
                ArgumentCaptor.forClass(MyRecipeCursor.class);
        verify(myRecipeCursorCodec).encode(captor.capture());
        assertThat(captor.getValue().getRecipeId()).isEqualTo(4L);
    }

    // 페이지 크기는 1 이상 100 이하만 허용한다.
    @Test
    @DisplayName("내 영상 목록 limit 초과 → INVALID_INPUT")
    void getMyRecipes_invalidLimit() {
        assertInvalidInput(() ->
                myRecipeListService.getMyRecipes(3L, "recent", null, 101));
        verifyNoInteractions(recipeMapper);
    }

    // recipeId가 없는 커서는 첫 페이지 반복 조회를 막기 위해 거부한다.
    @Test
    @DisplayName("내 영상 목록 커서 기준값 누락 → INVALID_INPUT")
    void getMyRecipes_invalidCursor() {
        MyRecipeCursor cursor = new MyRecipeCursor();
        cursor.setSort("recent");
        when(myRecipeCursorCodec.decode("cursor")).thenReturn(cursor);

        assertInvalidInput(() ->
                myRecipeListService.getMyRecipes(3L, "recent", "cursor", 24));
        verify(recipeMapper, never()).findRecipesByUploader(any());
    }

    // 개수 조회는 매퍼 결과를 그대로 반환한다.
    @Test
    @DisplayName("내 영상 개수 조회")
    void countMyRecipes_delegates() {
        when(recipeMapper.countRecipesByUploader(3L)).thenReturn(7L);
        assertThat(myRecipeListService.countMyRecipes(3L)).isEqualTo(7L);
    }

    private MyRecipeListItem recipe(Long id, String status) {
        MyRecipeListItem recipe = new MyRecipeListItem();
        recipe.setId(id);
        recipe.setTitle("내 영상 " + id);
        recipe.setSource("youtube");
        recipe.setSaveCount(0);
        recipe.setStatus(status);
        return recipe;
    }

    private RecipeTagRow tag(Long recipeId, String name) {
        RecipeTagRow tag = new RecipeTagRow();
        tag.setRecipeId(recipeId);
        tag.setTagName(name);
        return tag;
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }
}

package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeChapterListResponse;
import com.yumyum.backend.recipe.dto.RecipeDetailResponse;
import com.yumyum.backend.recipe.dto.RecipeIngredientItemRequest;
import com.yumyum.backend.recipe.dto.RecipeIngredientReplaceRequest;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.dto.RecipeMetaUpdateRequest;
import com.yumyum.backend.recipe.dto.RecipeNutritionUpdateRequest;
import com.yumyum.backend.recipe.dto.RecipeSearchResponse;
import com.yumyum.backend.recipe.dto.RecipeStepItemRequest;
import com.yumyum.backend.recipe.dto.RecipeStepReplaceRequest;
import com.yumyum.backend.recipe.dto.RecipeSuggestionListResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.TagMapper;
import com.yumyum.backend.recipe.query.RecipeChapter;
import com.yumyum.backend.recipe.query.RecipeDetail;
import com.yumyum.backend.recipe.query.RecipeIngredient;
import com.yumyum.backend.recipe.query.RecipeIngredientReplaceRow;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeSearchQuery;
import com.yumyum.backend.recipe.query.RecipeStep;
import com.yumyum.backend.recipe.query.RecipeStepReplaceRow;
import com.yumyum.backend.recipe.query.RecipeSuggestion;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.query.TagCount;
import com.yumyum.backend.recipe.support.RecipeCursor;
import com.yumyum.backend.recipe.support.RecipeCursorCodec;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

    @Mock RecipeMapper recipeMapper;
    @Mock TagMapper tagMapper;
    @Mock RecipeCursorCodec recipeCursorCodec;
    @InjectMocks RecipeService recipeService;

    private static final Long USER_ID = 1L;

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

    // 검색어와 필터를 적용해 검색 결과, 전체 개수, 관련 태그를 조립한다
    @Test
    @DisplayName("레시피 검색 성공 — 결과 개수와 관련 태그 포함")
    void searchRecipes_성공() {
        RecipeListItem recipe = recipe(1L, "김치찌개");
        TagCount relatedTag = tagCount(3L, "집밥", 5L);

        when(recipeMapper.searchPublicRecipes(any()))
                .thenReturn(List.of(recipe));
        when(recipeMapper.findTagsByRecipeIds(List.of(1L)))
                .thenReturn(List.of(tag(1L, "한식")));
        when(recipeMapper.countPublicRecipes(any()))
                .thenReturn(12L);
        when(recipeMapper.findRelatedTags(any()))
                .thenReturn(List.of(relatedTag));

        RecipeSearchResponse result = recipeService.searchRecipes(
                " 김치 ",
                List.of("한식"),
                List.of("easy,medium"),
                30,
                "latest",
                null,
                24);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getMatchCount()).isEqualTo(12L);
        assertThat(result.getRelatedTags()).hasSize(1);
        assertThat(result.getRelatedTags().get(0).getName())
                .isEqualTo("집밥");

        ArgumentCaptor<RecipeSearchQuery> captor =
                ArgumentCaptor.forClass(RecipeSearchQuery.class);
        verify(recipeMapper).searchPublicRecipes(captor.capture());

        RecipeSearchQuery query = captor.getValue();
        assertThat(query.getKeyword()).isEqualTo("김치");
        assertThat(query.getTags()).containsExactly("한식");
        assertThat(query.getDifficulties())
                .containsExactly("easy", "medium");
        assertThat(query.getLimit()).isEqualTo(25);
    }

    // LIKE 와일드카드 문자가 검색 범위를 넓히지 않도록 escape한다
    @Test
    @DisplayName("검색어 LIKE 특수문자 escape")
    void searchRecipes_Like문자_escape() {
        when(recipeMapper.searchPublicRecipes(any()))
                .thenReturn(List.of());
        when(recipeMapper.countPublicRecipes(any()))
                .thenReturn(0L);
        when(recipeMapper.findRelatedTags(any()))
                .thenReturn(List.of());

        recipeService.searchRecipes(
                "50%_할인\\레시피",
                null, null, null,
                "latest", null, 24);

        ArgumentCaptor<RecipeSearchQuery> captor =
                ArgumentCaptor.forClass(RecipeSearchQuery.class);
        verify(recipeMapper).searchPublicRecipes(captor.capture());

        assertThat(captor.getValue().getKeyword())
                .isEqualTo("50\\%\\_할인\\\\레시피");
    }

    // 공백만 있는 검색어는 매퍼 호출 전에 거부한다
    @Test
    @DisplayName("빈 검색어 → INVALID_INPUT")
    void searchRecipes_빈검색어() {
        assertInvalidInput(() -> recipeService.searchRecipes(
                "   ", null, null, null,
                "latest", null, 24));

        verifyNoInteractions(recipeMapper);
    }

    // 100자를 초과하는 검색어는 거부한다
    @Test
    @DisplayName("검색어 100자 초과 → INVALID_INPUT")
    void searchRecipes_검색어초과() {
        assertInvalidInput(() -> recipeService.searchRecipes(
                "가".repeat(101), null, null, null,
                "latest", null, 24));

        verifyNoInteractions(recipeMapper);
    }

    // 자동완성은 기본 5개를 요청하고 조회 결과를 응답으로 변환한다
    @Test
    @DisplayName("제목 자동완성 기본 조회")
    void getSuggestions_기본조회() {
        RecipeSuggestion suggestion = suggestion(
                "초간단 김치찌개", 12L);

        when(recipeMapper.findTitleSuggestions("김치", 5))
                .thenReturn(List.of(suggestion));

        RecipeSuggestionListResponse result =
                recipeService.getSuggestions(" 김치 ", null);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getKeyword())
                .isEqualTo("초간단 김치찌개");
        assertThat(result.getItems().get(0).getMatchCount())
                .isEqualTo(12L);
    }

    // 자동완성 개수는 최대 10개까지만 허용한다
    @Test
    @DisplayName("자동완성 limit 초과 → INVALID_INPUT")
    void getSuggestions_limit초과() {
        assertInvalidInput(() ->
                recipeService.getSuggestions("김치", 11));

        verifyNoInteractions(recipeMapper);
    }

    // 비로그인 사용자는 공개 레시피를 조회하며 저장·소유 상태는 모두 false로 받는다.
    @Test
    @DisplayName("비로그인 공개 레시피 상세 조회")
    void getRecipeDetail_비로그인_공개조회() {
        RecipeDetail recipe = detail(1L, 7L, "live");
        when(recipeMapper.findRecipeDetail(1L)).thenReturn(recipe);
        when(recipeMapper.findTagNamesByRecipeId(1L))
                .thenReturn(List.of("한식"));
        when(recipeMapper.findIngredientsByRecipeId(1L))
                .thenReturn(List.of(ingredient()));
        when(recipeMapper.findStepsByRecipeId(1L))
                .thenReturn(List.of(step()));

        RecipeDetailResponse result =
                recipeService.getRecipeDetail(1L, null);

        assertThat(result.isSaved()).isFalse();
        assertThat(result.isOwner()).isFalse();
        assertThat(result.getTags()).containsExactly("한식");
        assertThat(result.getIngredients()).hasSize(1);
        assertThat(result.getSteps()).hasSize(1);
        verify(recipeMapper, never())
                .existsSavedRecipe(anyLong(), anyLong());
    }

    // 로그인 사용자가 저장한 공개 레시피를 조회하면 사용자 기준 저장 상태를 반환한다.
    @Test
    @DisplayName("로그인 사용자의 저장된 공개 레시피 상세 조회")
    void getRecipeDetail_로그인_저장상태조회() {
        RecipeDetail recipe = detail(1L, 7L, "live");
        when(recipeMapper.findRecipeDetail(1L)).thenReturn(recipe);
        when(recipeMapper.existsSavedRecipe(3L, 1L))
                .thenReturn(true);
        when(recipeMapper.findTagNamesByRecipeId(1L))
                .thenReturn(List.of());
        when(recipeMapper.findIngredientsByRecipeId(1L))
                .thenReturn(List.of());
        when(recipeMapper.findStepsByRecipeId(1L))
                .thenReturn(List.of());

        RecipeDetailResponse result =
                recipeService.getRecipeDetail(1L, 3L);

        assertThat(result.isSaved()).isTrue();
        assertThat(result.isOwner()).isFalse();
    }

    // OWNER는 공개 전 상태의 레시피를 조회하고 생성 전 하위 데이터는 빈 배열로 받는다.
    @Test
    @DisplayName("OWNER 비공개 상태 상세 조회")
    void getRecipeDetail_OWNER_비공개조회() {
        for (String status : List.of(
                "processing", "review", "failed")) {
            reset(recipeMapper);
            RecipeDetail recipe = detail(1L, 3L, status);
            when(recipeMapper.findRecipeDetail(1L))
                    .thenReturn(recipe);
            when(recipeMapper.findTagNamesByRecipeId(1L))
                    .thenReturn(List.of());
            when(recipeMapper.findIngredientsByRecipeId(1L))
                    .thenReturn(List.of());
            when(recipeMapper.findStepsByRecipeId(1L))
                    .thenReturn(List.of());

            RecipeDetailResponse result =
                    recipeService.getRecipeDetail(1L, 3L);

            assertThat(result.isOwner()).isTrue();
            assertThat(result.getTags()).isEmpty();
            assertThat(result.getIngredients()).isEmpty();
            assertThat(result.getSteps()).isEmpty();
        }
    }

    // 비로그인 사용자와 다른 사용자는 비공개 레시피의 존재 여부를 확인할 수 없다.
    @Test
    @DisplayName("비공개 레시피 비OWNER 접근 → RECIPE_NOT_FOUND")
    void getRecipeDetail_비공개_비OWNER_거부() {
        for (Long userId : new Long[]{null, 9L}) {
            reset(recipeMapper);
            when(recipeMapper.findRecipeDetail(1L))
                    .thenReturn(detail(1L, 3L, "review"));

            assertRecipeNotFound(() ->
                    recipeService.getRecipeDetail(1L, userId));

            verify(recipeMapper, never())
                    .findTagNamesByRecipeId(anyLong());
            verify(recipeMapper, never())
                    .findIngredientsByRecipeId(anyLong());
            verify(recipeMapper, never())
                    .findStepsByRecipeId(anyLong());
        }
    }

    // 존재하지 않는 레시피 상세 요청은 공통 레시피 없음 예외로 처리한다.
    @Test
    @DisplayName("존재하지 않는 레시피 상세 조회 → RECIPE_NOT_FOUND")
    void getRecipeDetail_존재하지않음() {
        when(recipeMapper.findRecipeDetail(99L))
                .thenReturn(null);

        assertRecipeNotFound(() ->
                recipeService.getRecipeDetail(99L, null));
    }

    // 공개 레시피의 챕터 조회 결과를 응답 DTO 목록으로 변환한다.
    @Test
    @DisplayName("공개 레시피 챕터 조회")
    void getRecipeChapters_공개조회() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));
        when(recipeMapper.findChaptersByRecipeId(1L))
                .thenReturn(List.of(chapter()));

        RecipeChapterListResponse result =
                recipeService.getRecipeChapters(1L, null);

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).getStartSec())
                .isEqualTo(0);
        assertThat(result.getItems().get(0).getEndSec())
                .isEqualTo(35);
    }

    // OWNER는 공개 전 상태인 레시피의 영상 챕터를 조회할 수 있다.
    @Test
    @DisplayName("OWNER 비공개 레시피 챕터 조회")
    void getRecipeChapters_OWNER_비공개조회() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));
        when(recipeMapper.findChaptersByRecipeId(1L))
                .thenReturn(List.of());

        RecipeChapterListResponse result =
                recipeService.getRecipeChapters(1L, 3L);

        assertThat(result.getItems()).isEmpty();
    }

    // 다른 사용자는 비공개 레시피의 챕터를 조회할 수 없다.
    @Test
    @DisplayName("비공개 레시피 챕터 비OWNER 접근 → RECIPE_NOT_FOUND")
    void getRecipeChapters_비공개_비OWNER_거부() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "processing"));

        assertRecipeNotFound(() ->
                recipeService.getRecipeChapters(1L, 9L));

        verify(recipeMapper, never())
                .findChaptersByRecipeId(anyLong());
    }

    // OWNER는 processing, review, live 상태에서 제목을 수정할 수 있다.
    @ParameterizedTest
    @ValueSource(strings = {"processing", "review", "live"})
    @DisplayName("OWNER 수정 가능 상태의 레시피 제목 수정")
    void updateRecipeMeta_수정가능상태(String status) {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, status));

        RecipeMetaUpdateRequest request =
                new RecipeMetaUpdateRequest();
        request.setTitle("  초간단 덮밥  ");

        recipeService.updateRecipeMeta(1L, 3L, request);

        verify(recipeMapper)
                .updateRecipeTitle(1L, "초간단 덮밥");
        verify(recipeMapper, never())
                .deleteRecipeTags(anyLong());
    }

    // 비OWNER는 레시피의 존재 여부를 알 수 없도록 수정 요청을 404로 처리한다.
    @Test
    @DisplayName("비OWNER 레시피 메타 수정 → RECIPE_NOT_FOUND")
    void updateRecipeMeta_비OWNER_거부() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        RecipeMetaUpdateRequest request =
                metaRequest("수정 제목", null);

        assertRecipeNotFound(() ->
                recipeService.updateRecipeMeta(1L, 9L, request));

        verify(recipeMapper, never())
                .updateRecipeTitle(anyLong(), anyString());
    }

    // failed 상태와 존재하지 않는 레시피는 수정 가능한 대상으로 노출하지 않는다.
    @Test
    @DisplayName("failed 또는 미존재 레시피 메타 수정 → RECIPE_NOT_FOUND")
    void updateRecipeMeta_수정불가능레시피_거부() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "failed"));
        when(recipeMapper.findRecipeDetail(99L))
                .thenReturn(null);
        RecipeMetaUpdateRequest request =
                metaRequest("수정 제목", null);

        assertRecipeNotFound(() ->
                recipeService.updateRecipeMeta(1L, 3L, request));
        assertRecipeNotFound(() ->
                recipeService.updateRecipeMeta(99L, 3L, request));
    }

    // 태그의 공백과 중복을 제거한 뒤 기존 연결을 요청 목록으로 전체 교체한다.
    @Test
    @DisplayName("레시피 태그 정규화 및 전체 교체")
    void updateRecipeMeta_태그전체교체() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));
        when(tagMapper.findTagIdsByNames(
                List.of("한식", "고단백")))
                .thenReturn(List.of(10L, 11L));

        RecipeMetaUpdateRequest request = metaRequest(
                null,
                List.of(" 한식 ", "고단백", "한식"));

        recipeService.updateRecipeMeta(1L, 3L, request);

        InOrder order = inOrder(recipeMapper, tagMapper);
        order.verify(recipeMapper).deleteRecipeTags(1L);
        order.verify(tagMapper).insertIgnoreTags(
                List.of("한식", "고단백"));
        order.verify(tagMapper).findTagIdsByNames(
                List.of("한식", "고단백"));
        order.verify(recipeMapper).insertRecipeTags(
                1L, List.of(10L, 11L));
    }

    // 태그 대소문자를 구분하지 않고 중복을 제거하며 첫 번째 입력 표기를 유지한다.
    @Test
    @DisplayName("태그 대소문자 중복 정리 후 첫 입력 표기 유지")
    void updateRecipeMeta_duplicateTagsIgnoreCase_keepsFirstValue() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));
        when(tagMapper.findTagIdsByNames(
                List.of("Vegan", "한식")))
                .thenReturn(List.of(10L, 11L));

        RecipeMetaUpdateRequest request = metaRequest(
                null,
                List.of(" Vegan ", "vegan", "VEGAN", "한식"));

        recipeService.updateRecipeMeta(1L, 3L, request);

        verify(tagMapper).insertIgnoreTags(
                List.of("Vegan", "한식"));
        verify(tagMapper).findTagIdsByNames(
                List.of("Vegan", "한식"));
        verify(recipeMapper).insertRecipeTags(
                1L, List.of(10L, 11L));
    }

    // 빈 태그 목록은 기존 태그 연결만 제거하고 새 태그를 생성하지 않는다.
    @Test
    @DisplayName("레시피 태그 전체 제거")
    void updateRecipeMeta_태그전체제거() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));
        RecipeMetaUpdateRequest request =
                metaRequest(null, List.of());

        recipeService.updateRecipeMeta(1L, 3L, request);

        verify(recipeMapper).deleteRecipeTags(1L);
        verifyNoInteractions(tagMapper);
    }

    // 수정 필드가 없거나 제목과 태그가 유효하지 않으면 매퍼 수정 전에 거부한다.
    @Test
    @DisplayName("빈 메타 요청과 잘못된 제목·태그 → INVALID_INPUT")
    void updateRecipeMeta_잘못된입력() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        assertInvalidInput(() -> recipeService.updateRecipeMeta(
                1L, 3L, new RecipeMetaUpdateRequest()));
        assertInvalidInput(() -> recipeService.updateRecipeMeta(
                1L, 3L, metaRequest("   ", null)));
        assertInvalidInput(() -> recipeService.updateRecipeMeta(
                1L, 3L, metaRequest(null, List.of("   "))));

        verify(recipeMapper, never())
                .updateRecipeTitle(anyLong(), anyString());
        verify(recipeMapper, never())
                .deleteRecipeTags(anyLong());
    }

    // OWNER는 영양성분 중 전달한 일부 필드만 수정 요청으로 전달할 수 있다.
    @Test
    @DisplayName("레시피 영양성분 일부 수정")
    void updateRecipeNutrition_일부수정() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));
        RecipeNutritionUpdateRequest request =
                new RecipeNutritionUpdateRequest();
        request.setProteinG(32.0F);

        recipeService.updateRecipeNutrition(
                1L, 3L, request);

        verify(recipeMapper)
                .updateRecipeNutrition(1L, request);
    }

    // 영양 필드가 없거나 실수 값이 유한하지 않으면 수정 요청을 거부한다.
    @Test
    @DisplayName("빈 영양 요청과 NaN·무한대 → INVALID_INPUT")
    void updateRecipeNutrition_잘못된입력() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        RecipeNutritionUpdateRequest nan =
                nutritionRequest(Float.NaN);
        RecipeNutritionUpdateRequest positiveInfinity =
                nutritionRequest(Float.POSITIVE_INFINITY);
        RecipeNutritionUpdateRequest negativeInfinity =
                nutritionRequest(Float.NEGATIVE_INFINITY);

        assertInvalidInput(() -> recipeService.updateRecipeNutrition(
                1L, 3L, new RecipeNutritionUpdateRequest()));
        assertInvalidInput(() -> recipeService.updateRecipeNutrition(
                1L, 3L, nan));
        assertInvalidInput(() -> recipeService.updateRecipeNutrition(
                1L, 3L, positiveInfinity));
        assertInvalidInput(() -> recipeService.updateRecipeNutrition(
                1L, 3L, negativeInfinity));

        verify(recipeMapper, never())
                .updateRecipeNutrition(anyLong(), any());
    }

    // 재료를 정규화하고 배열 순서대로 표시 순번을 부여해 전체 교체한다.
    @Test
    @DisplayName("재료 일괄 교체 성공")
    void replaceRecipeIngredients_success() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));
        RecipeIngredientReplaceRequest request =
                ingredientRequest(
                        ingredientItem(
                                " 닭가슴살 ", 150.0F, " g "),
                        ingredientItem(
                                "양파", null, "   "));

        recipeService.replaceRecipeIngredients(
                1L, 3L, request);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RecipeIngredientReplaceRow>> captor =
                ArgumentCaptor.forClass(List.class);
        InOrder order = inOrder(recipeMapper);
        order.verify(recipeMapper)
                .deleteRecipeIngredients(1L);
        order.verify(recipeMapper)
                .insertRecipeIngredients(eq(1L), captor.capture());

        assertThat(captor.getValue())
                .extracting(
                        RecipeIngredientReplaceRow::getName,
                        RecipeIngredientReplaceRow::getAmount,
                        RecipeIngredientReplaceRow::getUnit,
                        RecipeIngredientReplaceRow::getOrderIdx)
                .containsExactly(
                        tuple("닭가슴살", 150.0F, "g", 1),
                        tuple("양파", null, null, 2));
    }

    // 빈 재료 배열은 기존 재료만 삭제하고 새 행을 생성하지 않는다.
    @Test
    @DisplayName("빈 재료 배열 → 전체 삭제")
    void replaceRecipeIngredients_emptyItems_deletesAll() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        recipeService.replaceRecipeIngredients(
                1L, 3L, ingredientRequest());

        verify(recipeMapper).deleteRecipeIngredients(1L);
        verify(recipeMapper, never())
                .insertRecipeIngredients(
                        anyLong(), anyList());
    }

    // 0 이하, NaN, 무한대 수량은 기존 재료 삭제 전에 거부한다.
    @ParameterizedTest
    @MethodSource("invalidAmounts")
    @DisplayName("잘못된 재료 수량 → INVALID_INPUT")
    void replaceRecipeIngredients_invalidAmount_throwsInvalidInput(
            Float amount) {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));
        RecipeIngredientReplaceRequest request =
                ingredientRequest(
                        ingredientItem(
                                "닭가슴살", amount, "g"));

        assertInvalidInput(() ->
                recipeService.replaceRecipeIngredients(
                        1L, 3L, request));

        verify(recipeMapper, never())
                .deleteRecipeIngredients(anyLong());
    }

    // 잘못된 재료 이름·단위·null 항목은 기존 재료 삭제 전에 거부한다.
    @Test
    @DisplayName("잘못된 재료 항목 → INVALID_INPUT")
    void replaceRecipeIngredients_invalidItem_throwsInvalidInput() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        assertInvalidInput(() ->
                recipeService.replaceRecipeIngredients(
                        1L, 3L,
                        ingredientRequest(
                                ingredientItem(
                                        "   ", 1.0F, "g"))));
        assertInvalidInput(() ->
                recipeService.replaceRecipeIngredients(
                        1L, 3L,
                        ingredientRequest(
                                ingredientItem(
                                        "재료", 1.0F,
                                        "가".repeat(21)))));
        assertInvalidInput(() ->
                recipeService.replaceRecipeIngredients(
                        1L, 3L,
                        ingredientRequest(
                                (RecipeIngredientItemRequest) null)));

        verify(recipeMapper, never())
                .deleteRecipeIngredients(anyLong());
    }

    // 조리 단계 문구를 정규화하고 배열 순서대로 표시 순번을 부여한다.
    @Test
    @DisplayName("조리 단계 일괄 교체 성공")
    void replaceRecipeSteps_success_assignsOrderIndexes() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "processing"));
        RecipeStepReplaceRequest request =
                stepRequest(
                        stepItem(" 재료를 손질한다. "),
                        stepItem("팬에서 볶는다."));

        recipeService.replaceRecipeSteps(1L, 3L, request);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<RecipeStepReplaceRow>> captor =
                ArgumentCaptor.forClass(List.class);
        InOrder order = inOrder(recipeMapper);
        order.verify(recipeMapper).deleteRecipeSteps(1L);
        order.verify(recipeMapper)
                .insertRecipeSteps(eq(1L), captor.capture());

        assertThat(captor.getValue())
                .extracting(
                        RecipeStepReplaceRow::getText,
                        RecipeStepReplaceRow::getOrderIdx)
                .containsExactly(
                        tuple("재료를 손질한다.", 1),
                        tuple("팬에서 볶는다.", 2));
    }

    // 빈 조리 단계 배열은 기존 단계만 삭제하고 새 행을 생성하지 않는다.
    @Test
    @DisplayName("빈 조리 단계 배열 → 전체 삭제")
    void replaceRecipeSteps_emptyItems_deletesAll() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));

        recipeService.replaceRecipeSteps(
                1L, 3L, stepRequest());

        verify(recipeMapper).deleteRecipeSteps(1L);
        verify(recipeMapper, never())
                .insertRecipeSteps(anyLong(), anyList());
    }

    // 비OWNER, failed 상태, 미존재 레시피는 재료·단계 수정 대상으로 노출하지 않는다.
    @Test
    @DisplayName("수정 불가능한 재료·단계 요청 → RECIPE_NOT_FOUND")
    void replaceRecipeItems_notEditable_throwsRecipeNotFound() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));
        when(recipeMapper.findRecipeDetail(2L))
                .thenReturn(detail(2L, 3L, "failed"));
        when(recipeMapper.findRecipeDetail(99L))
                .thenReturn(null);

        assertRecipeNotFound(() ->
                recipeService.replaceRecipeIngredients(
                        1L, 9L, ingredientRequest()));
        assertRecipeNotFound(() ->
                recipeService.replaceRecipeSteps(
                        2L, 3L, stepRequest()));
        assertRecipeNotFound(() ->
                recipeService.replaceRecipeSteps(
                        99L, 3L, stepRequest()));
    }

    // 빈 문구, 길이 초과, null 단계 항목은 기존 단계 삭제 전에 거부한다.
    @Test
    @DisplayName("잘못된 조리 단계 항목 → INVALID_INPUT")
    void replaceRecipeSteps_invalidItem_throwsInvalidInput() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        assertInvalidInput(() ->
                recipeService.replaceRecipeSteps(
                        1L, 3L, stepRequest(
                                stepItem("   "))));
        assertInvalidInput(() ->
                recipeService.replaceRecipeSteps(
                        1L, 3L, stepRequest(
                                stepItem("가".repeat(1001)))));
        assertInvalidInput(() ->
                recipeService.replaceRecipeSteps(
                        1L, 3L, stepRequest(
                                (RecipeStepItemRequest) null)));

        verify(recipeMapper, never())
                .deleteRecipeSteps(anyLong());
    }

    // OWNER는 레시피 상태와 관계없이 하드 삭제할 수 있다.
    @ParameterizedTest
    @ValueSource(strings = {
            "processing", "review", "live", "failed"
    })
    @DisplayName("OWNER 모든 상태 레시피 삭제 성공")
    void deleteRecipe_owner_deletesAllStatuses(String status) {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, status));

        recipeService.deleteRecipe(1L, 3L);

        verify(recipeMapper).deleteRecipe(1L);
    }

    // 비OWNER는 레시피 존재 여부를 알 수 없도록 404로 처리한다.
    @Test
    @DisplayName("비OWNER 레시피 삭제 → RECIPE_NOT_FOUND")
    void deleteRecipe_nonOwner_throwsRecipeNotFound() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "live"));

        assertRecipeNotFound(() ->
                recipeService.deleteRecipe(1L, 9L));

        verify(recipeMapper, never())
                .deleteRecipe(anyLong());
    }

    // 존재하지 않는 레시피는 공통 레시피 없음 예외로 처리한다.
    @Test
    @DisplayName("존재하지 않는 레시피 삭제 → RECIPE_NOT_FOUND")
    void deleteRecipe_notFound_throwsRecipeNotFound() {
        when(recipeMapper.findRecipeDetail(99L))
                .thenReturn(null);

        assertRecipeNotFound(() ->
                recipeService.deleteRecipe(99L, 3L));

        verify(recipeMapper, never())
                .deleteRecipe(anyLong());
    }

    // 인증 사용자 ID가 없으면 삭제를 허용하지 않는다.
    @Test
    @DisplayName("인증 사용자 없는 레시피 삭제 → RECIPE_NOT_FOUND")
    void deleteRecipe_nullUser_throwsRecipeNotFound() {
        when(recipeMapper.findRecipeDetail(1L))
                .thenReturn(detail(1L, 3L, "review"));

        assertRecipeNotFound(() ->
                recipeService.deleteRecipe(1L, null));

        verify(recipeMapper, never())
                .deleteRecipe(anyLong());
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

    private TagCount tagCount(Long id, String name, Long recipeCount) {
        TagCount tag = new TagCount();
        tag.setId(id);
        tag.setName(name);
        tag.setRecipeCount(recipeCount);
        return tag;
    }

    private RecipeSuggestion suggestion(String keyword, Long matchCount) {
        RecipeSuggestion suggestion = new RecipeSuggestion();
        suggestion.setKeyword(keyword);
        suggestion.setMatchCount(matchCount);
        return suggestion;
    }

    private RecipeDetail detail(
            Long id,
            Long uploaderUserId,
            String status) {
        RecipeDetail recipe = new RecipeDetail();
        recipe.setId(id);
        recipe.setUploaderUserId(uploaderUserId);
        recipe.setTitle("닭가슴살 데리야끼 덮밥");
        recipe.setSource("youtube");
        recipe.setSourceUrl("https://youtube.com/example");
        recipe.setStatus(status);
        recipe.setKcal(480);
        recipe.setProteinG(32.0F);
        recipe.setSaveCount(142);
        recipe.setCreatedAt(LocalDateTime.of(
                2026, 6, 10, 10, 30));
        recipe.setUpdatedAt(LocalDateTime.of(
                2026, 6, 10, 10, 35));
        return recipe;
    }

    private RecipeMetaUpdateRequest metaRequest(
            String title,
            List<String> tags) {
        RecipeMetaUpdateRequest request =
                new RecipeMetaUpdateRequest();
        request.setTitle(title);
        request.setTags(tags);
        return request;
    }

    private RecipeNutritionUpdateRequest nutritionRequest(
            Float proteinG) {
        RecipeNutritionUpdateRequest request =
                new RecipeNutritionUpdateRequest();
        request.setProteinG(proteinG);
        return request;
    }

    private RecipeIngredientReplaceRequest ingredientRequest(
            RecipeIngredientItemRequest... items) {
        RecipeIngredientReplaceRequest request =
                new RecipeIngredientReplaceRequest();
        request.setItems(Arrays.asList(items));
        return request;
    }

    private RecipeIngredientItemRequest ingredientItem(
            String name,
            Float amount,
            String unit) {
        RecipeIngredientItemRequest item =
                new RecipeIngredientItemRequest();
        item.setName(name);
        item.setAmount(amount);
        item.setUnit(unit);
        return item;
    }

    private RecipeStepReplaceRequest stepRequest(
            RecipeStepItemRequest... items) {
        RecipeStepReplaceRequest request =
                new RecipeStepReplaceRequest();
        request.setItems(Arrays.asList(items));
        return request;
    }

    private RecipeStepItemRequest stepItem(String text) {
        RecipeStepItemRequest item =
                new RecipeStepItemRequest();
        item.setText(text);
        return item;
    }

    private static Stream<Float> invalidAmounts() {
        return Stream.of(
                0.0F,
                -1.0F,
                Float.NaN,
                Float.POSITIVE_INFINITY,
                Float.NEGATIVE_INFINITY);
    }

    private RecipeIngredient ingredient() {
        RecipeIngredient ingredient = new RecipeIngredient();
        ingredient.setId(1L);
        ingredient.setName("닭가슴살");
        ingredient.setAmount(150.0F);
        ingredient.setUnit("g");
        ingredient.setOrderIdx(1);
        return ingredient;
    }

    private RecipeStep step() {
        RecipeStep step = new RecipeStep();
        step.setId(1L);
        step.setOrderIdx(1);
        step.setText("닭가슴살을 한입 크기로 자른다.");
        return step;
    }

    private RecipeChapter chapter() {
        RecipeChapter chapter = new RecipeChapter();
        chapter.setId(1L);
        chapter.setOrderIdx(1);
        chapter.setStartSec(0);
        chapter.setEndSec(35);
        chapter.setTitle("닭가슴살 손질");
        chapter.setThumbnailUrl(
                "https://example.com/chapter.jpg");
        return chapter;
    }

    private void assertInvalidInput(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
    }

    private void assertRecipeNotFound(Runnable action) {
        assertThatThrownBy(action::run)
                .isInstanceOf(BusinessException.class)
                .extracting(e ->
                        ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND);
    }

    // ---- publishRecipe ----

    // review → live 성공
    @Test
    @DisplayName("publishRecipe — review 상태 → live로 갱신")
    void publishRecipe_success() {
        when(recipeMapper.findRecipeDetail(1L)).thenReturn(detail(1L, USER_ID, "review"));

        recipeService.publishRecipe(1L, USER_ID);

        verify(recipeMapper).updateRecipeStatus(1L, "live");
    }

    // review가 아닌 상태(processing)에서 호출하면 RECIPE_NOT_PUBLISHABLE(409) 반환
    @Test
    @DisplayName("publishRecipe — processing 상태 → RECIPE_NOT_PUBLISHABLE")
    void publishRecipe_notReview() {
        when(recipeMapper.findRecipeDetail(1L)).thenReturn(detail(1L, USER_ID, "processing"));

        assertThatThrownBy(() -> recipeService.publishRecipe(1L, USER_ID))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_NOT_PUBLISHABLE);

        verify(recipeMapper, never()).updateRecipeStatus(any(), any());
    }

    // live 상태에서 다시 publish를 시도하면 RECIPE_NOT_PUBLISHABLE 반환
    @Test
    @DisplayName("publishRecipe — 이미 live 상태 → RECIPE_NOT_PUBLISHABLE")
    void publishRecipe_alreadyLive() {
        when(recipeMapper.findRecipeDetail(1L)).thenReturn(detail(1L, USER_ID, "live"));

        assertThatThrownBy(() -> recipeService.publishRecipe(1L, USER_ID))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_NOT_PUBLISHABLE);
    }

    // 다른 사용자의 레시피는 RECIPE_NOT_FOUND 반환 (존재 노출 방지)
    @Test
    @DisplayName("publishRecipe — 다른 사용자 레시피 → RECIPE_NOT_FOUND")
    void publishRecipe_notOwner() {
        when(recipeMapper.findRecipeDetail(1L)).thenReturn(detail(1L, 99L, "review"));

        assertRecipeNotFound(() -> recipeService.publishRecipe(1L, USER_ID));
    }
}

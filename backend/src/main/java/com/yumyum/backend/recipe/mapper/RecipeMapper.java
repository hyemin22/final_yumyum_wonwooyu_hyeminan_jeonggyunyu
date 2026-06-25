package com.yumyum.backend.recipe.mapper;

import com.yumyum.backend.recipe.domain.Recipe;
import com.yumyum.backend.recipe.dto.RecipeNutritionUpdateRequest;
import com.yumyum.backend.recipe.query.RecipeChapter;
import com.yumyum.backend.recipe.query.RecipeDetail;
import com.yumyum.backend.recipe.query.RecipeIngredient;
import com.yumyum.backend.recipe.query.RecipeIngredientReplaceRow;
import com.yumyum.backend.recipe.query.MyRecipeListItem;
import com.yumyum.backend.recipe.query.MyRecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeSearchQuery;
import com.yumyum.backend.recipe.query.RecipeStep;
import com.yumyum.backend.recipe.query.RecipeStepReplaceRow;
import com.yumyum.backend.recipe.query.RecipeSuggestion;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.query.TagCount;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RecipeMapper {

    // 공개 상태인 레시피를 필터·정렬·커서 조건에 따라 조회한다
    List<RecipeListItem> findPublicRecipes(RecipeListQuery query);

    // 로그인 사용자가 import한 영상(레시피)을 최신순·커서 조건으로 조회한다. 모든 status 포함.
    List<MyRecipeListItem> findRecipesByUploader(MyRecipeListQuery query);

    // 로그인 사용자가 import한 영상(레시피)의 총 개수를 조회한다.
    long countRecipesByUploader(@Param("userId") Long userId);

    // 목록에 포함된 레시피의 태그를 한 번에 조회한다
    List<RecipeTagRow> findTagsByRecipeIds(@Param("recipeIds") List<Long> recipeIds);

    // 제목과 필터 조건에 맞는 공개 레시피를 조회한다
    List<RecipeListItem> searchPublicRecipes(RecipeSearchQuery query);

    // 커서와 페이지 크기를 제외한 전체 검색 결과 수를 조회한다
    long countPublicRecipes(RecipeSearchQuery query);

    // 전체 검색 결과에서 선택하지 않은 관련 태그를 조회한다
    List<TagCount> findRelatedTags(RecipeSearchQuery query);

    // 입력 문구를 포함하는 실제 공개 레시피 제목을 조회한다
    List<RecipeSuggestion> findTitleSuggestions(
            @Param("keyword") String keyword,
            @Param("limit") int limit);

    // 레시피 상세 정보와 삭제되지 않은 업로더 정보를 조회한다.
    RecipeDetail findRecipeDetail(Long recipeId);

    // 레시피에 연결된 태그 이름을 조회한다.
    List<String> findTagNamesByRecipeId(Long recipeId);

    // 레시피 재료를 표시 순서대로 조회한다.
    List<RecipeIngredient> findIngredientsByRecipeId(Long recipeId);

    // 레시피 조리 단계를 표시 순서대로 조회한다.
    List<RecipeStep> findStepsByRecipeId(Long recipeId);

    // 레시피 영상 챕터를 재생 순서대로 조회한다.
    List<RecipeChapter> findChaptersByRecipeId(Long recipeId);

    // 사용자가 해당 레시피를 저장했는지 확인한다.
    boolean existsSavedRecipe(
            @Param("userId") Long userId,
            @Param("recipeId") Long recipeId);

    // 레시피 제목을 수정한다.
    void updateRecipeTitle(
            @Param("recipeId") Long recipeId,
            @Param("title") String title);

    // 레시피 전체 분량의 예상 영양성분 중 전달된 값을 수정한다.
    void updateRecipeNutrition(
            @Param("recipeId") Long recipeId,
            @Param("request") RecipeNutritionUpdateRequest request);

    // 레시피에 연결된 기존 태그를 모두 제거한다.
    void deleteRecipeTags(Long recipeId);

    // 레시피와 태그의 연결을 일괄 생성한다.
    void insertRecipeTags(
            @Param("recipeId") Long recipeId,
            @Param("tagIds") List<Long> tagIds);

    // 레시피의 기존 재료를 모두 제거한다.
    void deleteRecipeIngredients(Long recipeId);

    // 레시피 재료를 표시 순서와 함께 일괄 생성한다.
    void insertRecipeIngredients(
            @Param("recipeId") Long recipeId,
            @Param("items") List<RecipeIngredientReplaceRow> items);

    // 레시피의 기존 조리 단계를 모두 제거한다.
    void deleteRecipeSteps(Long recipeId);

    /** 레시피 조리 단계를 표시 순서와 함께 일괄 생성한다 */
    void insertRecipeSteps(@Param("recipeId") Long recipeId, @Param("items") List<RecipeStepReplaceRow> items);

    /** 레시피 챕터를 삭제한다 */
    void deleteRecipeChapters(Long recipeId);

    /** 레시피 챕터를 일괄 생성한다 */
    void insertRecipeChapters(@Param("recipeId") Long recipeId, @Param("items") List<com.yumyum.backend.recipe.query.RecipeChapterReplaceRow> items);

    // 레시피를 삭제하며 FK cascade로 연결 데이터를 함께 제거한다.
    void deleteRecipe(Long recipeId);

    // 영상 import 시 레시피 행을 생성하고 생성된 id를 채운다.
    void insertRecipe(Recipe recipe);

    // 레시피 상태(status)를 갱신한다.
    void updateRecipeStatus(@Param("recipeId") Long recipeId, @Param("status") String status);

    // 동일 source_url의 기존 레시피 상세를 조회한다 (재import 가능 여부 판단용. 없으면 null).
    RecipeDetail findRecipeDetailBySourceUrl(String sourceUrl);

    // import 완료 후 메타·영양 정보를 일괄 갱신한다. status='processing'인 행만 갱신하며
    // (이미 failed/마감된 행을 늦게 도착한 결과가 덮어쓰지 않도록), 실제 갱신된 행 수를 반환한다.
    int updateRecipeImportResult(Recipe recipe);

    // 서버 재시작 등으로 워커가 유실돼 일정 시간 이상 processing에 머문 레시피를 failed로 일괄 처리한다.
    int failStaleProcessingRecipes(@Param("thresholdMinutes") int thresholdMinutes);

    // import 실패 처리. status='processing'인 행만 failed로 바꾸며(이미 정리 스케줄러가
    // failed로 바꿨거나 다른 워커가 review로 완료한 행은 건너뜀), 실제 갱신된 행 수를 반환한다.
    int markImportFailed(Long recipeId);
}

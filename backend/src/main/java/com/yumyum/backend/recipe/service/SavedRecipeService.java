package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeListItemResponse;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.dto.RecipeSaveResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.SavedRecipeMapper;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.query.SavedRecipeListItem;
import com.yumyum.backend.recipe.query.SavedRecipeListQuery;
import com.yumyum.backend.recipe.support.SavedRecipeCursor;
import com.yumyum.backend.recipe.support.SavedRecipeCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SavedRecipeService {

    private static final int DEFAULT_LIMIT = 24;
    private static final int MAX_LIMIT = 60;

    private static final Set<String> ALLOWED_SORTS =
            Set.of("recent", "popular", "shortest");

    private final SavedRecipeMapper savedRecipeMapper;
    private final RecipeMapper recipeMapper;
    private final SavedRecipeCursorCodec savedRecipeCursorCodec;

    // 공개 레시피를 저장하고 실제로 저장 관계가 생성된 경우에만 저장 수를 증가시킨다.
    @Transactional
    public RecipeSaveResponse saveRecipe(
            Long userId,
            Long recipeId) {
        int saveCount = findLiveRecipeSaveCount(recipeId);
        int insertedRows =
                savedRecipeMapper.insertSavedRecipe(userId, recipeId);

        if (insertedRows == 1) {
            savedRecipeMapper.incrementRecipeSaveCount(recipeId);
            saveCount++;
        }

        return new RecipeSaveResponse(true, saveCount);
    }

    // 공개 레시피의 저장 관계를 삭제하고 실제로 삭제된 경우에만 저장 수를 감소시킨다.
    @Transactional
    public RecipeSaveResponse cancelRecipeSave(
            Long userId,
            Long recipeId) {
        int saveCount = findLiveRecipeSaveCount(recipeId);
        int deletedRows =
                savedRecipeMapper.deleteSavedRecipe(userId, recipeId);

        if (deletedRows == 1) {
            savedRecipeMapper.decrementRecipeSaveCount(recipeId);
            saveCount = Math.max(saveCount - 1, 0);
        }

        return new RecipeSaveResponse(false, saveCount);
    }

    // 로그인 사용자가 저장한 공개 레시피를 정렬하고 다음 페이지 커서를 생성한다.
    @Transactional(readOnly = true)
    public RecipeListResponse getSavedRecipes(
            Long userId,
            String sort,
            String encodedCursor,
            Integer requestedLimit) {

        String normalizedSort = normalizeSort(sort);
        int limit = validateLimit(requestedLimit);
        SavedRecipeCursor cursor =
                savedRecipeCursorCodec.decode(encodedCursor);

        validateCursor(cursor, normalizedSort);

        List<SavedRecipeListItem> recipes =
                new ArrayList<>(savedRecipeMapper.findSavedRecipes(
                        new SavedRecipeListQuery(
                                userId,
                                normalizedSort,
                                cursor,
                                limit + 1)));

        boolean hasNext = recipes.size() > limit;
        if (hasNext) {
            recipes.remove(recipes.size() - 1);
        }

        Map<Long, List<String>> tagsByRecipeId =
                findTagsByRecipeId(recipes);

        List<RecipeListItemResponse> items = recipes.stream()
                .map(recipe -> new RecipeListItemResponse(
                        recipe,
                        tagsByRecipeId.getOrDefault(
                                recipe.getId(), List.of())))
                .toList();

        String nextCursor = hasNext && !recipes.isEmpty()
                ? savedRecipeCursorCodec.encode(
                        createCursor(
                                normalizedSort,
                                recipes.get(recipes.size() - 1)))
                : null;

        return new RecipeListResponse(items, nextCursor);
    }

    // 사용자가 저장한 공개 레시피의 총 개수를 조회한다(마이 요약용).
    @Transactional(readOnly = true)
    public long countSavedRecipes(Long userId) {
        return savedRecipeMapper.countByUser(userId);
    }

    // 공개 상태인 레시피를 잠금 조회하고 존재하지 않으면 레시피 없음 예외를 발생시킨다.
    private int findLiveRecipeSaveCount(Long recipeId) {
        Integer saveCount =
                savedRecipeMapper.findLiveRecipeSaveCountForUpdate(recipeId);

        if (saveCount == null) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }
        return saveCount;
    }

    // 저장 목록 정렬값을 정규화하고 지원하지 않는 값은 거부한다.
    private String normalizeSort(String sort) {
        String normalized = sort == null || sort.isBlank()
                ? "recent"
                : sort.trim().toLowerCase();

        if (!ALLOWED_SORTS.contains(normalized)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    // 저장 목록 페이지 크기가 허용 범위인지 검증한다.
    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null
                ? DEFAULT_LIMIT
                : requestedLimit;

        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 저장 목록 커서가 현재 정렬 방식에 필요한 값을 포함하는지 검증한다.
    private void validateCursor(
            SavedRecipeCursor cursor,
            String sort) {
        if (cursor == null) {
            return;
        }

        if (cursor.getRecipeId() == null
                || !sort.equals(cursor.getSort())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        boolean valid = switch (sort) {
            case "recent" -> cursor.getSavedAt() != null;
            case "popular" -> cursor.getSaveCount() != null;
            case "shortest" -> true;
            default -> false;
        };

        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 저장 목록에 포함된 레시피의 태그를 한 번에 조회해 ID별로 묶는다.
    private Map<Long, List<String>> findTagsByRecipeId(
            List<SavedRecipeListItem> recipes) {
        if (recipes.isEmpty()) {
            return Map.of();
        }

        List<Long> recipeIds = recipes.stream()
                .map(SavedRecipeListItem::getId)
                .toList();

        return recipeMapper.findTagsByRecipeIds(recipeIds).stream()
                .collect(Collectors.groupingBy(
                        RecipeTagRow::getRecipeId,
                        Collectors.mapping(
                                RecipeTagRow::getTagName,
                                Collectors.toList())));
    }

    // 마지막 저장 레시피의 정렬 기준값으로 다음 페이지 커서를 만든다.
    private SavedRecipeCursor createCursor(
            String sort,
            SavedRecipeListItem recipe) {
        SavedRecipeCursor cursor = new SavedRecipeCursor();
        cursor.setSort(sort);
        cursor.setRecipeId(recipe.getId());

        switch (sort) {
            case "recent" -> cursor.setSavedAt(recipe.getSavedAt());
            case "popular" ->
                    cursor.setSaveCount(recipe.getSaveCount());
            case "shortest" ->
                    cursor.setCookMinutes(recipe.getCookMinutes());
            default -> throw new IllegalStateException(
                    "지원하지 않는 저장 목록 정렬 방식입니다");
        }

        return cursor;
    }
}

package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.MyRecipeListItemResponse;
import com.yumyum.backend.recipe.dto.MyRecipeListResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.query.MyRecipeListItem;
import com.yumyum.backend.recipe.query.MyRecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.support.MyRecipeCursor;
import com.yumyum.backend.recipe.support.MyRecipeCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MyRecipeListService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private static final java.util.Set<String> ALLOWED_SORTS =
            java.util.Set.of("recent", "popular", "shortest");

    private final RecipeMapper recipeMapper;
    private final MyRecipeCursorCodec myRecipeCursorCodec;

    // 로그인 사용자가 게시 완료(live)한 영상(레시피)을 페이지네이션 조회한다.
    // 마이페이지 탭은 도메인 공통으로 완료 상태만 노출한다(사진=done, 저장=live) — 처리중/실패 import는 import 화면에서 관리.
    public MyRecipeListResponse getMyRecipes(
            Long userId,
            String sort,
            String encodedCursor,
            Integer requestedLimit) {

        String normalizedSort = normalizeSort(sort);
        int limit = validateLimit(requestedLimit);
        MyRecipeCursor cursor = myRecipeCursorCodec.decode(encodedCursor);
        
        validateCursor(cursor, normalizedSort);

        List<MyRecipeListItem> recipes = new ArrayList<>(
                recipeMapper.findRecipesByUploader(
                        new MyRecipeListQuery(userId, normalizedSort, cursor, limit + 1)));

        boolean hasNext = recipes.size() > limit;
        if (hasNext) {
            recipes.remove(recipes.size() - 1);
        }

        Map<Long, List<String>> tagsByRecipeId = findTagsByRecipeId(recipes);

        List<MyRecipeListItemResponse> items = recipes.stream()
                .map(recipe -> new MyRecipeListItemResponse(
                        recipe,
                        tagsByRecipeId.getOrDefault(recipe.getId(), List.of())))
                .toList();

        String nextCursor = hasNext && !recipes.isEmpty()
                ? myRecipeCursorCodec.encode(createCursor(normalizedSort, recipes.get(recipes.size() - 1)))
                : null;

        return new MyRecipeListResponse(items, nextCursor);
    }

    // 로그인 사용자가 게시 완료(live)한 영상(레시피)의 총 개수를 조회한다(마이 요약용).
    public long countMyRecipes(Long userId) {
        return recipeMapper.countRecipesByUploader(userId);
    }

    private String normalizeSort(String sort) {
        String normalized = sort == null || sort.isBlank()
                ? "recent"
                : sort.trim().toLowerCase();

        if (!ALLOWED_SORTS.contains(normalized)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 빈/recipeId 없는(또는 0 이하) 커서는 첫 페이지 반복 조회를 막기 위해 거부한다.
    private void validateCursor(MyRecipeCursor cursor, String sort) {
        if (cursor == null) {
            return;
        }
        if (cursor.getRecipeId() == null || cursor.getRecipeId() <= 0 || !sort.equals(cursor.getSort())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        boolean valid = switch (sort) {
            case "recent" -> cursor.getCreatedAt() != null;
            case "popular" -> cursor.getSaveCount() != null;
            case "shortest" -> true;
            default -> false;
        };

        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 목록에 포함된 레시피의 태그를 한 번에 조회해 ID별로 묶는다(N+1 방지).
    private Map<Long, List<String>> findTagsByRecipeId(List<MyRecipeListItem> recipes) {
        if (recipes.isEmpty()) {
            return Map.of();
        }
        List<Long> recipeIds = recipes.stream()
                .map(MyRecipeListItem::getId)
                .toList();

        return recipeMapper.findTagsByRecipeIds(recipeIds).stream()
                .collect(Collectors.groupingBy(
                        RecipeTagRow::getRecipeId,
                        Collectors.mapping(
                                RecipeTagRow::getTagName,
                                Collectors.toList())));
    }

    private MyRecipeCursor createCursor(String sort, MyRecipeListItem recipe) {
        MyRecipeCursor cursor = new MyRecipeCursor();
        cursor.setSort(sort);
        cursor.setRecipeId(recipe.getId());

        switch (sort) {
            case "recent" -> cursor.setCreatedAt(recipe.getCreatedAt());
            case "popular" -> cursor.setSaveCount(recipe.getSaveCount());
            case "shortest" -> cursor.setCookMinutes(recipe.getCookMinutes());
            default -> throw new IllegalStateException("지원하지 않는 정렬 방식입니다");
        }

        return cursor;
    }
}

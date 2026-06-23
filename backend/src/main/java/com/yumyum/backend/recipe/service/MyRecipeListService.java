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

    private final RecipeMapper recipeMapper;
    private final MyRecipeCursorCodec myRecipeCursorCodec;

    // 로그인 사용자가 게시 완료(live)한 영상(레시피)을 최신순으로 페이지네이션 조회한다.
    // 마이페이지 탭은 도메인 공통으로 완료 상태만 노출한다(사진=done, 저장=live) — 처리중/실패 import는 import 화면에서 관리.
    public MyRecipeListResponse getMyRecipes(
            Long userId,
            String encodedCursor,
            Integer requestedLimit) {

        int limit = validateLimit(requestedLimit);
        MyRecipeCursor cursor = myRecipeCursorCodec.decode(encodedCursor);
        validateCursor(cursor);

        List<MyRecipeListItem> recipes = new ArrayList<>(
                recipeMapper.findRecipesByUploader(
                        new MyRecipeListQuery(userId, cursor, limit + 1)));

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
                ? myRecipeCursorCodec.encode(createCursor(recipes.get(recipes.size() - 1)))
                : null;

        return new MyRecipeListResponse(items, nextCursor);
    }

    // 로그인 사용자가 게시 완료(live)한 영상(레시피)의 총 개수를 조회한다(마이 요약용).
    public long countMyRecipes(Long userId) {
        return recipeMapper.countRecipesByUploader(userId);
    }

    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 빈/recipeId 없는(또는 0 이하) 커서는 첫 페이지 반복 조회를 막기 위해 거부한다.
    private void validateCursor(MyRecipeCursor cursor) {
        if (cursor == null) {
            return;
        }
        if (cursor.getRecipeId() == null || cursor.getRecipeId() <= 0) {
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

    private MyRecipeCursor createCursor(MyRecipeListItem recipe) {
        MyRecipeCursor cursor = new MyRecipeCursor();
        cursor.setRecipeId(recipe.getId());
        return cursor;
    }
}

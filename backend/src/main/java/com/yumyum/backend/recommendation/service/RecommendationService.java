package com.yumyum.backend.recommendation.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeListItemResponse;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recommendation.mapper.RecommendationMapper;
import com.yumyum.backend.recommendation.query.RecommendationQuery;
import com.yumyum.backend.recommendation.support.DeficitKeywordResolver;
import com.yumyum.backend.recommendation.support.RecommendationCursor;
import com.yumyum.backend.recommendation.support.RecommendationCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    private static final Set<String> ALLOWED_DIFFICULTIES = Set.of("easy", "medium", "hard");

    private final RecommendationMapper recommendationMapper;
    private final RecipeMapper recipeMapper;
    private final DeficitKeywordResolver deficitKeywordResolver;
    private final RecommendationCursorCodec recommendationCursorCodec;

    // 오늘 부족한 매크로 기반 키워드로 공개 레시피를 추천하고, 매칭 결과가 없거나
    // 콜드스타트(목표 미설정·오늘 기록 없음)면 인기순 공개 레시피로 폴백한다.
    public RecipeListResponse getRecommendations(
            Long userId,
            Integer maxMinutes,
            String difficulty,
            List<String> exclude,
            String encodedCursor,
            Integer requestedLimit) {

        int limit = validateLimit(requestedLimit);
        validateMaxMinutes(maxMinutes);
        validateDifficulty(difficulty);
        List<Long> excludeIds = parseExclude(exclude);

        RecommendationCursor cursor = recommendationCursorCodec.decode(encodedCursor);
        validateCursor(cursor);

        boolean fallback;
        String keyword;
        List<RecipeListItem> queried;

        if (cursor != null) {
            // 2페이지 이후 — 1페이지에서 결정한 모드와 키워드를 그대로 신뢰한다(재산정 X).
            // 페이지마다 부족 매크로를 다시 산정하면 정렬 기준(키워드 매칭 여부)이 페이지 중간에
            // 바뀌어 keyset pagination이 깨진다.
            fallback = cursor.isFallback();
            keyword = fallback ? null : cursor.getKeyword();
            queried = query(keyword, excludeIds, maxMinutes, difficulty, cursor, limit, fallback);
        } else {
            // 1페이지 — 부족 매크로 키워드를 산정해 모드를 결정한다.
            keyword = deficitKeywordResolver.resolve(userId);
            fallback = keyword == null;
            queried = query(keyword, excludeIds, maxMinutes, difficulty, null, limit, fallback);

            if (!fallback && queried.isEmpty()) {
                // 키워드 매칭 결과가 0건이면 인기순으로 전환한다(태그가 자유 텍스트라 매칭이 비는 경우 대비).
                fallback = true;
                keyword = null;
                queried = query(null, excludeIds, maxMinutes, difficulty, null, limit, true);
            }
        }

        return buildPage(queried, limit, fallback, keyword);
    }

    private List<RecipeListItem> query(
            String keyword,
            List<Long> excludeIds,
            Integer maxMinutes,
            String difficulty,
            RecommendationCursor cursor,
            int limit,
            boolean fallback) {

        RecommendationQuery query = new RecommendationQuery(
                keyword, excludeIds, maxMinutes, difficulty, cursor, limit + 1);

        return fallback
                ? recommendationMapper.findPopularFallback(query)
                : recommendationMapper.findRecommendedRecipes(query);
    }

    // 초과 조회 항목을 제거하고 태그 목록과 다음 페이지 커서(폴백 모드·키워드 포함)를 조립한다.
    private RecipeListResponse buildPage(
            List<RecipeListItem> queriedRecipes, int limit, boolean fallback, String keyword) {
        List<RecipeListItem> pageRecipes = new ArrayList<>(queriedRecipes);
        boolean hasNext = pageRecipes.size() > limit;
        if (hasNext) {
            pageRecipes.remove(pageRecipes.size() - 1);
        }

        Map<Long, List<String>> tagsByRecipeId = findTagsByRecipeId(pageRecipes);
        List<RecipeListItemResponse> items = pageRecipes.stream()
                .map(recipe -> new RecipeListItemResponse(
                        recipe,
                        tagsByRecipeId.getOrDefault(recipe.getId(), List.of())))
                .toList();

        String nextCursor = hasNext && !pageRecipes.isEmpty()
                ? recommendationCursorCodec.encode(
                        createCursor(pageRecipes.get(pageRecipes.size() - 1), fallback, keyword))
                : null;

        return new RecipeListResponse(items, nextCursor);
    }

    private RecommendationCursor createCursor(RecipeListItem recipe, boolean fallback, String keyword) {
        RecommendationCursor cursor = new RecommendationCursor();
        cursor.setSaveCount(recipe.getSaveCount());
        cursor.setId(recipe.getId());
        cursor.setFallback(fallback);
        cursor.setKeyword(keyword);
        return cursor;
    }

    // 조회된 레시피들의 태그를 한 번에 조회해 레시피 ID별 목록으로 묶는다(RecipeService와 동일 패턴).
    private Map<Long, List<String>> findTagsByRecipeId(List<RecipeListItem> recipes) {
        if (recipes.isEmpty()) {
            return Map.of();
        }

        List<Long> recipeIds = recipes.stream()
                .map(RecipeListItem::getId)
                .toList();

        return recipeMapper.findTagsByRecipeIds(recipeIds).stream()
                .collect(Collectors.groupingBy(
                        RecipeTagRow::getRecipeId,
                        Collectors.mapping(
                                RecipeTagRow::getTagName,
                                Collectors.toList())));
    }

    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 추천의 max_minutes는 §5 레시피 피드의 15/30/60 화이트리스트를 강요하지 않고 임의의 양수를 허용한다.
    private void validateMaxMinutes(Integer maxMinutes) {
        if (maxMinutes != null && maxMinutes <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private void validateDifficulty(String difficulty) {
        if (difficulty != null && !ALLOWED_DIFFICULTIES.contains(difficulty)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 쉼표 구분과 반복 파라미터를 모두 지원해 제외할 레시피 ID 목록을 파싱한다.
    private List<Long> parseExclude(List<String> exclude) {
        if (exclude == null || exclude.isEmpty()) {
            return List.of();
        }

        LinkedHashSet<Long> excludeIds = new LinkedHashSet<>();
        for (String raw : exclude) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            for (String token : raw.split(",")) {
                String trimmed = token.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                try {
                    excludeIds.add(Long.parseLong(trimmed));
                } catch (NumberFormatException e) {
                    throw new BusinessException(ErrorCode.INVALID_INPUT);
                }
            }
        }
        return List.copyOf(excludeIds);
    }

    private void validateCursor(RecommendationCursor cursor) {
        if (cursor == null) {
            return;
        }
        if (cursor.getSaveCount() == null || cursor.getId() == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
}

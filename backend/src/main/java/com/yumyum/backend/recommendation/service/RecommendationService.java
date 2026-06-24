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
import com.yumyum.backend.recommendation.support.DeficitMacro;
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
    private static final Set<String> ALLOWED_SORTS = Set.of("latest", "popular", "shortest");
    // 추천의 기존 동작(인기순)을 유지하는 기본 정렬 — 공개 피드(RecipeService)의 기본 latest와 다름.
    private static final String DEFAULT_SORT = "popular";

    private static final Set<String> ALLOWED_WINDOWS = Set.of("daily", "weekly");
    // 기존 동작(최근 7일 평균) 유지 — 홈 화면은 ?window=daily로 오늘 1일 기준을 요청한다.
    private static final String DEFAULT_WINDOW = "weekly";

    private final RecommendationMapper recommendationMapper;
    private final RecipeMapper recipeMapper;
    private final DeficitKeywordResolver deficitKeywordResolver;
    private final RecommendationCursorCodec recommendationCursorCodec;

    // window=weekly(기본)는 최근 7일 평균, window=daily는 오늘 1일 기준으로 가장 부족한 매크로를 구해
    // 그 매크로가 지배 매크로(kcal 기여 최대)인 공개 레시피를 추천하고, 매칭 결과가 없거나 콜드스타트
    // (목표 미설정·해당 기간 기록 없음)면 인기순 공개 레시피로 폴백한다.
    public RecipeListResponse getRecommendations(
            Long userId,
            Integer maxMinutes,
            String difficulty,
            List<String> exclude,
            String sort,
            String window,
            String encodedCursor,
            Integer requestedLimit) {

        int limit = validateLimit(requestedLimit);
        validateMaxMinutes(maxMinutes);
        validateDifficulty(difficulty);
        List<Long> excludeIds = parseExclude(exclude);

        RecommendationCursor cursor = recommendationCursorCodec.decode(encodedCursor);
        validateCursor(cursor);

        String effectiveSort;
        boolean fallback;
        DeficitMacro macro;
        List<RecipeListItem> queried;

        if (cursor != null) {
            // 2페이지 이후 — 1페이지에서 결정한 정렬·모드·매크로를 그대로 신뢰한다(재산정 X).
            // 페이지마다 정렬이나 매크로 매칭 여부가 바뀌면 keyset pagination이 중간에 깨진다.
            // window은 1페이지에서만 의미가 있어(어떤 메서드로 매크로를 구할지) 2페이지+에서는 무시한다.
            effectiveSort = cursor.getSort();
            fallback = cursor.isFallback();
            macro = fallback ? null : DeficitMacro.valueOf(cursor.getMacro());
            queried = query(macro, excludeIds, maxMinutes, difficulty, effectiveSort, cursor, limit, fallback);
        } else {
            // 1페이지 — 요청 정렬을 확정하고, window에 따라 1일/7일 기준으로 부족 매크로를 산정해 모드를 결정한다.
            effectiveSort = normalizeSort(sort);
            String effectiveWindow = normalizeWindow(window);
            macro = "daily".equals(effectiveWindow)
                    ? deficitKeywordResolver.resolveMacro(userId)
                    : deficitKeywordResolver.resolveMacro7Day(userId);
            fallback = macro == null;
            queried = query(macro, excludeIds, maxMinutes, difficulty, effectiveSort, null, limit, fallback);

            if (!fallback && queried.isEmpty()) {
                // 매크로 매칭 결과가 0건이면 폴백(공개 레시피 풀)으로 전환한다(정렬은 그대로 유지).
                fallback = true;
                macro = null;
                queried = query(null, excludeIds, maxMinutes, difficulty, effectiveSort, null, limit, true);
            }
        }

        return buildPage(queried, limit, fallback, macro, effectiveSort);
    }

    private List<RecipeListItem> query(
            DeficitMacro macro,
            List<Long> excludeIds,
            Integer maxMinutes,
            String difficulty,
            String sort,
            RecommendationCursor cursor,
            int limit,
            boolean fallback) {

        RecommendationQuery query = new RecommendationQuery(
                macro == null ? null : macro.name(), excludeIds, maxMinutes, difficulty, sort, cursor, limit + 1);

        return fallback
                ? recommendationMapper.findPopularFallback(query)
                : recommendationMapper.findRecommendedRecipes(query);
    }

    // 초과 조회 항목을 제거하고 태그 목록과 다음 페이지 커서(정렬·폴백 모드·부족 매크로 포함)를 조립한다.
    private RecipeListResponse buildPage(
            List<RecipeListItem> queriedRecipes, int limit, boolean fallback, DeficitMacro macro, String sort) {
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
                        createCursor(pageRecipes.get(pageRecipes.size() - 1), fallback, macro, sort))
                : null;

        return new RecipeListResponse(items, nextCursor);
    }

    // 마지막 레시피의 정렬 기준값으로 다음 페이지 커서를 만든다(sort별 keyset 컬럼만 채움).
    private RecommendationCursor createCursor(
            RecipeListItem recipe, boolean fallback, DeficitMacro macro, String sort) {
        RecommendationCursor cursor = new RecommendationCursor();
        cursor.setSort(sort);
        cursor.setId(recipe.getId());

        switch (sort) {
            case "latest" -> cursor.setCreatedAt(recipe.getCreatedAt());
            case "popular" -> cursor.setSaveCount(recipe.getSaveCount());
            case "shortest" -> cursor.setCookMinutes(recipe.getCookMinutes());
            default -> throw new IllegalStateException("지원하지 않는 추천 정렬 방식입니다");
        }

        cursor.setFallback(fallback);
        cursor.setMacro(macro == null ? null : macro.name());
        return cursor;
    }

    private String normalizeSort(String sort) {
        String normalized = sort == null || sort.isBlank()
                ? DEFAULT_SORT
                : sort.trim().toLowerCase();

        if (!ALLOWED_SORTS.contains(normalized)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    private String normalizeWindow(String window) {
        String normalized = window == null || window.isBlank()
                ? DEFAULT_WINDOW
                : window.trim().toLowerCase();

        if (!ALLOWED_WINDOWS.contains(normalized)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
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

    // 서버가 발급한 커서가 정렬 방식에 필요한 keyset 값을 갖췄는지 검증한다(RecipeService와 동일 규칙).
    private void validateCursor(RecommendationCursor cursor) {
        if (cursor == null) {
            return;
        }
        if (cursor.getId() == null
                || cursor.getSort() == null
                || !ALLOWED_SORTS.contains(cursor.getSort())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        boolean valid = switch (cursor.getSort()) {
            case "latest" -> cursor.getCreatedAt() != null;
            case "popular" -> cursor.getSaveCount() != null;
            case "shortest" -> true; // cook_minutes는 NULL 구간(마지막 페이지)이 정상이라 검사 제외
            default -> false;
        };

        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 폴백 모드가 아닌데 macro가 DeficitMacro 값이 아니면(클라이언트가 변조한 커서) 400으로 거부한다.
        // valueOf()가 IllegalArgumentException(500)을 던지기 전에 미리 막는다.
        if (!cursor.isFallback() && !isValidMacro(cursor.getMacro())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private boolean isValidMacro(String macro) {
        if (macro == null) {
            return false;
        }
        try {
            DeficitMacro.valueOf(macro);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}

package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.dto.RecipeChapterListResponse;
import com.yumyum.backend.recipe.dto.RecipeChapterResponse;
import com.yumyum.backend.recipe.dto.RecipeDetailResponse;
import com.yumyum.backend.recipe.dto.RecipeIngredientItemRequest;
import com.yumyum.backend.recipe.dto.RecipeIngredientReplaceRequest;
import com.yumyum.backend.recipe.dto.RecipeListItemResponse;
import com.yumyum.backend.recipe.dto.RecipeListResponse;
import com.yumyum.backend.recipe.dto.RecipeMetaUpdateRequest;
import com.yumyum.backend.recipe.dto.RecipeNutritionUpdateRequest;
import com.yumyum.backend.recipe.dto.RecipeSearchResponse;
import com.yumyum.backend.recipe.dto.RecipeStepItemRequest;
import com.yumyum.backend.recipe.dto.RecipeStepReplaceRequest;
import com.yumyum.backend.recipe.dto.RecipeSuggestionListResponse;
import com.yumyum.backend.recipe.dto.RecipeSuggestionResponse;
import com.yumyum.backend.recipe.dto.TagCountResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.TagMapper;
import com.yumyum.backend.recipe.query.RecipeDetail;
import com.yumyum.backend.recipe.query.RecipeIngredientReplaceRow;
import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recipe.query.RecipeListQuery;
import com.yumyum.backend.recipe.query.RecipeSearchQuery;
import com.yumyum.backend.recipe.query.RecipeStepReplaceRow;
import com.yumyum.backend.recipe.query.RecipeTagRow;
import com.yumyum.backend.recipe.support.RecipeCursor;
import com.yumyum.backend.recipe.support.RecipeCursorCodec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecipeService {

    private static final int DEFAULT_LIMIT = 24;
    private static final int MAX_LIMIT = 60;
    private static final int DEFAULT_SUGGESTION_LIMIT = 5;
    private static final int MAX_SUGGESTION_LIMIT = 10;

    private static final Set<String> ALLOWED_SORTS =
            Set.of("latest", "popular", "shortest");

    private static final Set<String> ALLOWED_DIFFICULTIES =
            Set.of("easy", "medium", "hard");

    private static final Set<Integer> ALLOWED_MAX_MINUTES =
            Set.of(15, 30, 60);

    private final RecipeMapper recipeMapper;
    private final TagMapper tagMapper;
    private final RecipeCursorCodec recipeCursorCodec;

    // 공개 레시피를 필터·정렬 조건에 따라 조회하고 다음 페이지 커서를 생성한다
    public RecipeListResponse getRecipes(
            List<String> tags,
            List<String> difficulties,
            Integer maxMinutes,
            String sort,
            String encodedCursor,
            Integer requestedLimit) {

        RecipeQueryCondition condition = validateCondition(
                tags, difficulties, maxMinutes,
                sort, encodedCursor, requestedLimit);

        RecipeListQuery query = new RecipeListQuery(
                condition.getTags(),
                condition.getDifficulties(),
                condition.getMaxMinutes(),
                condition.getSort(),
                condition.getCursor(),
                condition.getLimit() + 1
        );

        RecipePageResult page = buildPage(
                recipeMapper.findPublicRecipes(query),
                condition.getLimit(),
                condition.getSort());

        return new RecipeListResponse(page.getItems(), page.getNextCursor());
    }

    // 제목 검색과 필터 조건을 적용해 공개 레시피와 관련 태그를 조회한다
    public RecipeSearchResponse searchRecipes(
            String keyword,
            List<String> tags,
            List<String> difficulties,
            Integer maxMinutes,
            String sort,
            String encodedCursor,
            Integer requestedLimit) {

        String normalizedKeyword = validateKeyword(keyword);
        RecipeQueryCondition condition = validateCondition(
                tags, difficulties, maxMinutes,
                sort, encodedCursor, requestedLimit);

        RecipeSearchQuery query = new RecipeSearchQuery(
                escapeLike(normalizedKeyword),
                condition.getTags(),
                condition.getDifficulties(),
                condition.getMaxMinutes(),
                condition.getSort(),
                condition.getCursor(),
                condition.getLimit() + 1);

        RecipePageResult page = buildPage(
                recipeMapper.searchPublicRecipes(query),
                condition.getLimit(),
                condition.getSort());

        long matchCount = recipeMapper.countPublicRecipes(query);
        List<TagCountResponse> relatedTags = recipeMapper.findRelatedTags(query).stream()
                .map(TagCountResponse::new)
                .toList();

        return new RecipeSearchResponse(
                page.getItems(),
                matchCount,
                relatedTags,
                page.getNextCursor());
    }

    // 입력 문구와 일치하는 공개 레시피 제목 자동완성 목록을 조회한다
    public RecipeSuggestionListResponse getSuggestions(
            String keyword,
            Integer requestedLimit) {

        String normalizedKeyword = validateKeyword(keyword);
        int limit = validateSuggestionLimit(requestedLimit);

        List<RecipeSuggestionResponse> items = recipeMapper.findTitleSuggestions(
                        escapeLike(normalizedKeyword), limit).stream()
                .map(RecipeSuggestionResponse::new)
                .toList();

        return new RecipeSuggestionListResponse(items);
    }

    // 접근 가능한 레시피의 상세 데이터와 사용자별 저장·소유 상태를 구성한다.
    public RecipeDetailResponse getRecipeDetail(Long recipeId, Long userId) {
        RecipeDetail recipe = findAccessibleRecipe(recipeId, userId);
        boolean owner = isOwner(recipe, userId);
        boolean saved = userId != null
                && recipeMapper.existsSavedRecipe(userId, recipeId);

        return new RecipeDetailResponse(
                recipe,
                recipeMapper.findTagNamesByRecipeId(recipeId),
                recipeMapper.findIngredientsByRecipeId(recipeId),
                recipeMapper.findStepsByRecipeId(recipeId),
                saved,
                owner);
    }

    // 접근 가능한 레시피의 영상 챕터를 재생 순서대로 조회한다.
    public RecipeChapterListResponse getRecipeChapters(
            Long recipeId,
            Long userId) {
        findAccessibleRecipe(recipeId, userId);

        List<RecipeChapterResponse> items =
                recipeMapper.findChaptersByRecipeId(recipeId).stream()
                        .map(RecipeChapterResponse::new)
                        .toList();

        return new RecipeChapterListResponse(items);
    }

    // OWNER가 수정 가능한 상태의 레시피 제목과 태그 연결을 변경한다.
    @Transactional
    public void updateRecipeMeta(
            Long recipeId,
            Long userId,
            RecipeMetaUpdateRequest request) {
        findEditableRecipe(recipeId, userId);

        String title = normalizeTitle(request.getTitle());
        List<String> tags = normalizeTags(request.getTags());
        if (title == null && tags == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        if (title != null) {
            recipeMapper.updateRecipeTitle(recipeId, title);
        }
        if (tags != null) {
            replaceRecipeTags(recipeId, tags);
        }
    }

    // OWNER가 수정 가능한 레시피의 전체 분량 예상 영양성분을 변경한다.
    @Transactional
    public void updateRecipeNutrition(
            Long recipeId,
            Long userId,
            RecipeNutritionUpdateRequest request) {
        findEditableRecipe(recipeId, userId);
        validateNutritionRequest(request);
        recipeMapper.updateRecipeNutrition(recipeId, request);
    }

    // OWNER가 수정 가능한 레시피의 재료를 요청 배열로 전체 교체한다.
    @Transactional
    public void replaceRecipeIngredients(
            Long recipeId,
            Long userId,
            RecipeIngredientReplaceRequest request) {
        findEditableRecipe(recipeId, userId);
        List<RecipeIngredientReplaceRow> rows =
                normalizeIngredients(request.getItems());

        recipeMapper.deleteRecipeIngredients(recipeId);
        if (!rows.isEmpty()) {
            recipeMapper.insertRecipeIngredients(recipeId, rows);
        }
    }

    // OWNER가 수정 가능한 레시피의 조리 단계를 요청 배열로 전체 교체한다.
    @Transactional
    public void replaceRecipeSteps(
            Long recipeId,
            Long userId,
            RecipeStepReplaceRequest request) {
        findEditableRecipe(recipeId, userId);
        List<RecipeStepReplaceRow> rows =
                normalizeSteps(request.getItems());

        recipeMapper.deleteRecipeSteps(recipeId);
        if (!rows.isEmpty()) {
            recipeMapper.insertRecipeSteps(recipeId, rows);
        }
    }

    // OWNER 여부를 확인한 뒤 레시피를 하드 삭제한다.
    @Transactional
    public void deleteRecipe(Long recipeId, Long userId) {
        RecipeDetail recipe = recipeMapper.findRecipeDetail(recipeId);
        if (recipe == null
                || userId == null
                || !userId.equals(recipe.getUploaderUserId())) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }

        recipeMapper.deleteRecipe(recipeId);
    }

    // 재료의 공백과 실수값을 검증하고 배열 순서로 표시 순번을 부여한다.
    private List<RecipeIngredientReplaceRow> normalizeIngredients(
            List<RecipeIngredientItemRequest> items) {
        List<RecipeIngredientReplaceRow> rows = new ArrayList<>();

        for (int index = 0; index < items.size(); index++) {
            RecipeIngredientItemRequest item = items.get(index);
            if (item == null || item.getName() == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

            String name = item.getName().trim();
            String unit = normalizeOptionalUnit(item.getUnit());
            Float amount = item.getAmount();

            if (name.isEmpty()
                    || name.length() > 100
                    || (amount != null
                    && (!Float.isFinite(amount) || amount <= 0))) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

            rows.add(new RecipeIngredientReplaceRow(
                    name, amount, unit, index + 1));
        }
        return List.copyOf(rows);
    }

    // 선택 단위의 공백을 제거하고 빈 값은 미등록 값으로 변환한다.
    private String normalizeOptionalUnit(String unit) {
        if (unit == null) {
            return null;
        }

        String normalized = unit.trim();
        if (normalized.isEmpty()) {
            return null;
        }
        if (normalized.length() > 20) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    // 조리 단계의 공백을 검증하고 배열 순서로 표시 순번을 부여한다.
    private List<RecipeStepReplaceRow> normalizeSteps(
            List<RecipeStepItemRequest> items) {
        List<RecipeStepReplaceRow> rows = new ArrayList<>();

        for (int index = 0; index < items.size(); index++) {
            RecipeStepItemRequest item = items.get(index);
            if (item == null || item.getText() == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

            String text = item.getText().trim();
            if (text.isEmpty() || text.length() > 1000) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

            rows.add(new RecipeStepReplaceRow(
                    text, index + 1));
        }
        return List.copyOf(rows);
    }

    // 레시피의 소유권과 수정 가능한 상태를 확인한다.
    private RecipeDetail findEditableRecipe(
            Long recipeId,
            Long userId) {
        RecipeDetail recipe = recipeMapper.findRecipeDetail(recipeId);
        boolean editable = recipe != null
                && userId != null
                && userId.equals(recipe.getUploaderUserId())
                && Set.of("processing", "review", "live")
                        .contains(recipe.getStatus());

        if (!editable) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }
        return recipe;
    }

    // 제목의 앞뒤 공백을 제거하고 빈 문자열과 최대 길이를 검증한다.
    private String normalizeTitle(String title) {
        if (title == null) {
            return null;
        }

        String normalized = title.trim();
        if (normalized.isEmpty() || normalized.length() > 255) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    // 태그의 앞뒤 공백과 대소문자 중복을 제거하고 이름 길이를 검증한다.
    private List<String> normalizeTags(List<String> tags) {
        if (tags == null) {
            return null;
        }

        Map<String, String> normalized = new LinkedHashMap<>();
        for (String tag : tags) {
            if (tag == null) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

            String name = tag.trim();
            if (name.isEmpty() || name.length() > 50) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

            String comparisonKey = name.toLowerCase(Locale.ROOT);
            normalized.putIfAbsent(comparisonKey, name);
        }
        return List.copyOf(normalized.values());
    }

    // 영양 수정 요청에 필드가 존재하고 모든 실수 값이 유한한지 검증한다.
    private void validateNutritionRequest(
            RecipeNutritionUpdateRequest request) {
        boolean empty = request.getKcal() == null
                && request.getCarbG() == null
                && request.getProteinG() == null
                && request.getFatG() == null;
        boolean finite = isFinite(request.getCarbG())
                && isFinite(request.getProteinG())
                && isFinite(request.getFatG());

        if (empty || !finite) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 값이 없거나 NaN과 무한대가 아닌 유한한 실수인지 확인한다.
    private boolean isFinite(Float value) {
        return value == null || Float.isFinite(value);
    }

    // 요청 태그를 생성하거나 재사용해 레시피 태그 연결을 전체 교체한다.
    private void replaceRecipeTags(
            Long recipeId,
            List<String> tagNames) {
        recipeMapper.deleteRecipeTags(recipeId);
        if (tagNames.isEmpty()) {
            return;
        }

        tagMapper.insertIgnoreTags(tagNames);
        List<Long> tagIds = tagMapper.findTagIdsByNames(tagNames);
        recipeMapper.insertRecipeTags(recipeId, tagIds);
    }

    // 존재 여부와 공개 상태를 함께 검사하고 접근할 수 없는 경우 동일한 404를 반환한다.
    private RecipeDetail findAccessibleRecipe(Long recipeId, Long userId) {
        RecipeDetail recipe = recipeMapper.findRecipeDetail(recipeId);
        if (recipe == null) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }

        boolean accessible = "live".equals(recipe.getStatus())
                || isOwner(recipe, userId);
        if (!accessible) {
            // 비공개 레시피의 존재 여부가 다른 사용자에게 노출되지 않도록 404로 처리한다.
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }

        return recipe;
    }

    // 현재 로그인 사용자가 레시피를 업로드한 소유자인지 확인한다.
    private boolean isOwner(RecipeDetail recipe, Long userId) {
        return userId != null
                && userId.equals(recipe.getUploaderUserId());
    }

    // 목록과 검색에서 사용하는 필터·정렬·커서 조건을 검증하고 정규화한다
    private RecipeQueryCondition validateCondition(
            List<String> tags,
            List<String> difficulties,
            Integer maxMinutes,
            String sort,
            String encodedCursor,
            Integer requestedLimit) {

        String normalizedSort = normalizeSort(sort);
        int limit = validateLimit(requestedLimit);
        List<String> normalizedTags = normalizeValues(tags);
        List<String> normalizedDifficulties = normalizeValues(difficulties);

        validateDifficulties(normalizedDifficulties);
        validateMaxMinutes(maxMinutes);

        RecipeCursor cursor = recipeCursorCodec.decode(encodedCursor);
        validateCursor(cursor, normalizedSort);

        return new RecipeQueryCondition(
                normalizedTags,
                normalizedDifficulties,
                maxMinutes,
                normalizedSort,
                cursor,
                limit);
    }

    // 초과 조회 항목을 제거하고 태그 목록과 다음 페이지 커서를 조립한다
    private RecipePageResult buildPage(
            List<RecipeListItem> queriedRecipes,
            int limit,
            String sort) {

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
                ? recipeCursorCodec.encode(
                        createCursor(sort, pageRecipes.get(pageRecipes.size() - 1)))
                : null;

        return new RecipePageResult(items, nextCursor);
    }

    // 정렬값이 없으면 최신순을 적용하고 지원하지 않는 값은 거부한다
    private String normalizeSort(String sort) {
        String normalized = sort == null || sort.isBlank()
                ? "latest"
                : sort.trim().toLowerCase();

        if (!ALLOWED_SORTS.contains(normalized)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    // 페이지 크기가 허용 범위인지 검증하고 값이 없으면 기본 크기를 적용한다
    private int validateLimit(Integer requestedLimit) {
        int limit = requestedLimit == null ? DEFAULT_LIMIT : requestedLimit;
        if (limit < 1 || limit > MAX_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 검색어의 앞뒤 공백을 제거하고 1자 이상 100자 이하인지 검증한다
    private String validateKeyword(String keyword) {
        if (keyword == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        String normalized = keyword.trim();
        if (normalized.isEmpty() || normalized.length() > 100) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return normalized;
    }

    // LIKE 검색에서 %, _, 역슬래시가 와일드카드로 동작하지 않도록 변환한다
    private String escapeLike(String keyword) {
        return keyword
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }

    // 자동완성 개수가 1개 이상 10개 이하인지 검증한다
    private int validateSuggestionLimit(Integer requestedLimit) {
        int limit = requestedLimit == null
                ? DEFAULT_SUGGESTION_LIMIT
                : requestedLimit;

        if (limit < 1 || limit > MAX_SUGGESTION_LIMIT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        return limit;
    }

    // 쉼표 구분과 반복 파라미터를 모두 지원하도록 값을 분리하고 중복을 제거한다
    private List<String> normalizeValues(List<String> values) {
        if (values == null || values.isEmpty()) {
            return List.of();
        }

        LinkedHashSet<String> normalized = values.stream()
                .filter(value -> value != null && !value.isBlank())
                .flatMap(value -> List.of(value.split(",")).stream())
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));

        return List.copyOf(normalized);
    }

    // 난이도 필터가 easy, medium, hard 중 하나로만 구성되었는지 검증한다
    private void validateDifficulties(List<String> difficulties) {
        if (!ALLOWED_DIFFICULTIES.containsAll(difficulties)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 조리시간 필터가 화면에서 제공하는 15분, 30분, 60분 조건인지 검증한다
    private void validateMaxMinutes(Integer maxMinutes) {
        if (maxMinutes != null && !ALLOWED_MAX_MINUTES.contains(maxMinutes)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 전달받은 커서가 현재 정렬 방식에 필요한 값과 일치하는지 검증한다
    private void validateCursor(RecipeCursor cursor, String sort) {
        if (cursor == null) {
            return;
        }
        if (cursor.getId() == null || !sort.equals(cursor.getSort())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        boolean valid = switch (sort) {
            case "latest" -> cursor.getCreatedAt() != null;
            case "popular" -> cursor.getSaveCount() != null;
            case "shortest" -> true;
            default -> false;
        };

        if (!valid) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // 조회된 레시피들의 태그를 한 번에 조회해 레시피 ID별 목록으로 묶는다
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

    // 마지막 레시피의 정렬 기준값으로 다음 페이지 조회용 커서를 만든다
    private RecipeCursor createCursor(String sort, RecipeListItem recipe) {
        RecipeCursor cursor = new RecipeCursor();
        cursor.setSort(sort);
        cursor.setId(recipe.getId());

        switch (sort) {
            case "latest" -> cursor.setCreatedAt(recipe.getCreatedAt());
            case "popular" -> cursor.setSaveCount(recipe.getSaveCount());
            case "shortest" -> cursor.setCookMinutes(recipe.getCookMinutes());
            default -> throw new IllegalStateException("지원하지 않는 레시피 정렬 방식입니다");
        }

        return cursor;
    }

    // review 상태인 내 레시피를 게시(live)한다.
    // review가 아닌 상태에서 호출하면 409로 거부한다.
    @Transactional
    public void publishRecipe(Long recipeId, Long userId) {
        RecipeDetail recipe = recipeMapper.findRecipeDetail(recipeId);

        // 존재하지 않거나 소유자가 아니면 존재 자체를 노출하지 않기 위해 404를 반환한다.
        if (recipe == null || !isOwner(recipe, userId)) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }

        // review 상태만 게시 가능하다.
        if (!"review".equals(recipe.getStatus())) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_PUBLISHABLE);
        }

        recipeMapper.updateRecipeStatus(recipeId, "live");
    }
}

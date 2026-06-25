package com.yumyum.backend.recipe.service;

import com.yumyum.backend.recipe.domain.Recipe;
import com.yumyum.backend.recipe.extract.ExtractedIngredient;
import com.yumyum.backend.recipe.extract.ExtractedStep;
import com.yumyum.backend.recipe.extract.RecipeExtraction;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.TagMapper;
import com.yumyum.backend.recipe.query.RecipeIngredientReplaceRow;
import com.yumyum.backend.recipe.query.RecipeStepReplaceRow;
import com.yumyum.backend.recipe.query.RecipeChapterReplaceRow;
import com.yumyum.backend.recipe.youtube.TranscriptChapter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * import 결과를 DB에 반영하는 컴포넌트.
 * RecipeImportWorker(@Async, 트랜잭션X)가 호출하고, 이 클래스가 별도 @Transactional로 처리한다.
 * MealAnalysisResultWriter 패턴을 그대로 따른다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecipeImportResultWriter {

    // GMS 출력은 길이가 보장되지 않으므로, DB 컬럼 길이(schema.sql)에 맞춰 저장 직전 잘라낸다.
    // 한 필드가 너무 길다는 이유로 DataIntegrityViolationException이 터져 레시피 전체가
    // failed로 떨어지는 것을 막기 위한 방어 로직.
    private static final int TITLE_MAX = 255;            // recipe.title
    private static final int INGREDIENT_NAME_MAX = 100;  // recipe_ingredient.name
    private static final int INGREDIENT_UNIT_MAX = 20;   // recipe_ingredient.unit
    private static final int STEP_TEXT_MAX = 1000;       // recipe_step.text
    private static final int TAG_NAME_MAX = 50;           // tag.name

    private final RecipeMapper recipeMapper;
    private final TagMapper tagMapper;

    /**
     * 추출 성공: 메타·영양 갱신 + 재료/단계/태그 저장 + status="review".
     */
    @Transactional
    public void saveResult(Long recipeId, RecipeExtraction extraction) {
        // 1) 메타·영양 일괄 갱신
        Recipe update = new Recipe();
        update.setId(recipeId);
        update.setTitle(truncate(extraction.title(), TITLE_MAX));
        update.setThumbnailUrl(extraction.thumbnailUrl());
        update.setDurationSec(extraction.durationSec());
        update.setKcal(extraction.kcal());
        update.setCarbG(extraction.carbG());
        update.setProteinG(extraction.proteinG());
        update.setFatG(extraction.fatG());
        update.setCookMinutes(extraction.cookMinutes());
        update.setDifficulty(extraction.difficulty());
        update.setStatus("review");

        // status='processing'인 행만 갱신된다 — 정리 스케줄러가 이미 failed로 정리한 뒤
        // 늦게 도착한 결과라면 0건 갱신되므로, 재료·단계·태그까지 쓰지 않고 결과를 버린다.
        int affected = recipeMapper.updateRecipeImportResult(update);
        if (affected == 0) {
            log.warn("이미 종료(failed 등) 처리된 레시피에 늦게 도착한 import 결과를 버림: recipeId={}", recipeId);
            return;
        }

        // 2) 재료 교체 (기존 행 제거 후 새로 삽입)
        recipeMapper.deleteRecipeIngredients(recipeId);
        if (extraction.ingredients() != null && !extraction.ingredients().isEmpty()) {
            List<RecipeIngredientReplaceRow> ingredientRows = toIngredientRows(extraction.ingredients());
            recipeMapper.insertRecipeIngredients(recipeId, ingredientRows);
        }

        // 3) 조리 단계 교체
        recipeMapper.deleteRecipeSteps(recipeId);
        if (extraction.steps() != null && !extraction.steps().isEmpty()) {
            List<RecipeStepReplaceRow> stepRows = toStepRows(extraction.steps());
            recipeMapper.insertRecipeSteps(recipeId, stepRows);
        }

        // 3-1) 조리 챕터 교체
        recipeMapper.deleteRecipeChapters(recipeId);
        if (extraction.chapters() != null && !extraction.chapters().isEmpty()) {
            List<RecipeChapterReplaceRow> chapterRows = toChapterRows(extraction.chapters());
            recipeMapper.insertRecipeChapters(recipeId, chapterRows);
        }

        // 4) 태그 교체 (insertIgnore → findIds → insert)
        recipeMapper.deleteRecipeTags(recipeId);
        if (extraction.tags() != null && !extraction.tags().isEmpty()) {
            // insert와 조회에 같은(truncate된) 문자열을 써야 한다 — 다르면 조회 키가 안 맞아 태그가 누락된다.
            List<String> tagNames = extraction.tags().stream()
                    .map(tag -> truncate(tag, TAG_NAME_MAX))
                    .toList();
            tagMapper.insertIgnoreTags(tagNames);
            List<Long> tagIds = tagMapper.findTagIdsByNames(tagNames);
            if (!tagIds.isEmpty()) {
                recipeMapper.insertRecipeTags(recipeId, tagIds);
            }
        }
    }

    /**
     * 추출 실패: status='processing'인 행만 failed로 갱신한다.
     * 이미 정리 스케줄러나 다른 워커가 상태를 바꿔놓은 경우는 조용히 건너뛴다.
     */
    @Transactional
    public void markFailed(Long recipeId) {
        int affected = recipeMapper.markImportFailed(recipeId);
        if (affected == 0) {
            log.info("이미 종료 처리된 레시피라 failed 처리를 건너뜀: recipeId={}", recipeId);
        }
    }

    private List<RecipeIngredientReplaceRow> toIngredientRows(List<ExtractedIngredient> ingredients) {
        List<RecipeIngredientReplaceRow> rows = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            ExtractedIngredient src = ingredients.get(i);
            // amount는 GMS가 숫자 문자열로 반환하므로 Float으로 파싱한다.
            // 파싱 불가(예: "적당량")이면 null 처리한다.
            Float amount = parseAmountOrNull(src.amount());
            rows.add(new RecipeIngredientReplaceRow(
                    truncate(src.name(), INGREDIENT_NAME_MAX), amount, truncate(src.unit(), INGREDIENT_UNIT_MAX), i + 1));
        }
        return rows;
    }

    private List<RecipeStepReplaceRow> toStepRows(List<ExtractedStep> steps) {
        List<RecipeStepReplaceRow> rows = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            rows.add(new RecipeStepReplaceRow(truncate(steps.get(i).text(), STEP_TEXT_MAX), i + 1));
        }
        return rows;
    }

    private List<RecipeChapterReplaceRow> toChapterRows(List<com.yumyum.backend.recipe.youtube.TranscriptChapter> chapters) {
        List<RecipeChapterReplaceRow> rows = new ArrayList<>();
        for (int i = 0; i < chapters.size(); i++) {
            com.yumyum.backend.recipe.youtube.TranscriptChapter c = chapters.get(i);
            rows.add(new RecipeChapterReplaceRow(i + 1, c.getStartSec(), c.getEndSec(), truncate(c.getTitle(), TITLE_MAX), null));
        }
        return rows;
    }

    /** null-safe — value가 maxLen을 넘으면 잘라낸다. DB 컬럼 길이 초과로 인한 INSERT 실패를 방지한다. */
    private static String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }

    private Float parseAmountOrNull(String amount) {
        if (amount == null || amount.isBlank()) {
            return null;
        }
        try {
            return Float.parseFloat(amount.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

package com.yumyum.backend.recipe.service;

import com.yumyum.backend.recipe.domain.Recipe;
import com.yumyum.backend.recipe.extract.ExtractedIngredient;
import com.yumyum.backend.recipe.extract.ExtractedStep;
import com.yumyum.backend.recipe.extract.RecipeExtraction;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.TagMapper;
import com.yumyum.backend.recipe.query.RecipeIngredientReplaceRow;
import com.yumyum.backend.recipe.query.RecipeStepReplaceRow;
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
        update.setTitle(extraction.title());
        update.setThumbnailUrl(extraction.thumbnailUrl());
        update.setDurationSec(extraction.durationSec());
        update.setKcal(extraction.kcal());
        update.setCarbG(extraction.carbG());
        update.setProteinG(extraction.proteinG());
        update.setFatG(extraction.fatG());
        update.setCookMinutes(extraction.cookMinutes());
        update.setDifficulty(extraction.difficulty());
        update.setStatus("review");
        recipeMapper.updateRecipeImportResult(update);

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

        // 4) 태그 교체 (insertIgnore → findIds → insert)
        recipeMapper.deleteRecipeTags(recipeId);
        if (extraction.tags() != null && !extraction.tags().isEmpty()) {
            tagMapper.insertIgnoreTags(extraction.tags());
            List<Long> tagIds = tagMapper.findTagIdsByNames(extraction.tags());
            if (!tagIds.isEmpty()) {
                recipeMapper.insertRecipeTags(recipeId, tagIds);
            }
        }
    }

    /**
     * 추출 실패: status="failed"로 갱신한다.
     */
    @Transactional
    public void markFailed(Long recipeId) {
        recipeMapper.updateRecipeStatus(recipeId, "failed");
    }

    private List<RecipeIngredientReplaceRow> toIngredientRows(List<ExtractedIngredient> ingredients) {
        List<RecipeIngredientReplaceRow> rows = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            ExtractedIngredient src = ingredients.get(i);
            // amount는 GMS가 숫자 문자열로 반환하므로 Float으로 파싱한다.
            // 파싱 불가(예: "적당량")이면 null 처리한다.
            Float amount = parseAmountOrNull(src.amount());
            rows.add(new RecipeIngredientReplaceRow(src.name(), amount, src.unit(), i));
        }
        return rows;
    }

    private List<RecipeStepReplaceRow> toStepRows(List<ExtractedStep> steps) {
        List<RecipeStepReplaceRow> rows = new ArrayList<>();
        for (int i = 0; i < steps.size(); i++) {
            rows.add(new RecipeStepReplaceRow(steps.get(i).text(), i));
        }
        return rows;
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

package com.yumyum.backend.recipe.service;

import com.yumyum.backend.recipe.domain.Recipe;
import com.yumyum.backend.recipe.extract.ExtractedIngredient;
import com.yumyum.backend.recipe.extract.ExtractedStep;
import com.yumyum.backend.recipe.extract.RecipeExtraction;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.mapper.TagMapper;
import com.yumyum.backend.recipe.query.RecipeIngredientReplaceRow;
import com.yumyum.backend.recipe.query.RecipeStepReplaceRow;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeImportResultWriterTest {

    @Mock RecipeMapper recipeMapper;
    @Mock TagMapper tagMapper;
    @InjectMocks RecipeImportResultWriter writer;

    private static final Long RECIPE_ID = 10L;

    // 추출 성공 — 메타·영양 갱신 + 재료/단계/태그 저장 + status="review"
    @Test
    @DisplayName("saveResult — 메타·영양 갱신, 재료·단계·태그 저장, status=review")
    void saveResult_success() {
        when(tagMapper.findTagIdsByNames(anyList())).thenReturn(List.of(1L, 2L));

        RecipeExtraction extraction = new RecipeExtraction(
                "된장찌개",
                "https://thumbnail/1.jpg",
                600,
                400,
                40f,
                20f,
                15f,
                30,
                "easy",
                List.of("한식", "국"),
                List.of(
                        new ExtractedIngredient("된장", "2", "T"),
                        new ExtractedIngredient("두부", "100", "g")),
                List.of(
                        new ExtractedStep("냄비에 물을 끓인다."),
                        new ExtractedStep("된장을 풀고 두부를 넣는다."))
        );

        writer.saveResult(RECIPE_ID, extraction);

        // 메타·영양 갱신 검증
        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);
        verify(recipeMapper).updateRecipeImportResult(recipeCaptor.capture());
        Recipe updated = recipeCaptor.getValue();
        assertThat(updated.getId()).isEqualTo(RECIPE_ID);
        assertThat(updated.getTitle()).isEqualTo("된장찌개");
        assertThat(updated.getStatus()).isEqualTo("review");
        assertThat(updated.getKcal()).isEqualTo(400);
        assertThat(updated.getDifficulty()).isEqualTo("easy");

        // 재료 교체 검증: delete 후 insert
        verify(recipeMapper).deleteRecipeIngredients(RECIPE_ID);
        ArgumentCaptor<List<RecipeIngredientReplaceRow>> ingCaptor = ArgumentCaptor.forClass(List.class);
        verify(recipeMapper).insertRecipeIngredients(eq(RECIPE_ID), ingCaptor.capture());
        assertThat(ingCaptor.getValue()).hasSize(2);
        assertThat(ingCaptor.getValue().get(0).getName()).isEqualTo("된장");
        assertThat(ingCaptor.getValue().get(0).getOrderIdx()).isEqualTo(0);
        assertThat(ingCaptor.getValue().get(1).getOrderIdx()).isEqualTo(1);

        // 단계 교체 검증
        verify(recipeMapper).deleteRecipeSteps(RECIPE_ID);
        ArgumentCaptor<List<RecipeStepReplaceRow>> stepCaptor = ArgumentCaptor.forClass(List.class);
        verify(recipeMapper).insertRecipeSteps(eq(RECIPE_ID), stepCaptor.capture());
        assertThat(stepCaptor.getValue()).hasSize(2);
        assertThat(stepCaptor.getValue().get(0).getText()).isEqualTo("냄비에 물을 끓인다.");

        // 태그: insertIgnore → findIds → insertRecipeTags
        verify(tagMapper).insertIgnoreTags(List.of("한식", "국"));
        verify(tagMapper).findTagIdsByNames(List.of("한식", "국"));
        verify(recipeMapper).insertRecipeTags(RECIPE_ID, List.of(1L, 2L));
    }

    // amount가 숫자가 아닌 문자열이면 null로 저장된다
    @Test
    @DisplayName("saveResult — amount 파싱 불가 시 null 허용")
    void saveResult_nonNumericAmount() {
        RecipeExtraction extraction = new RecipeExtraction(
                "레시피", null, null,
                null, null, null, null,
                null, "medium",
                List.of(),
                List.of(new ExtractedIngredient("소금", "적당량", "pinch")),
                List.of()
        );

        writer.saveResult(RECIPE_ID, extraction);

        ArgumentCaptor<List<RecipeIngredientReplaceRow>> captor = ArgumentCaptor.forClass(List.class);
        verify(recipeMapper).insertRecipeIngredients(eq(RECIPE_ID), captor.capture());
        assertThat(captor.getValue().get(0).getAmount()).isNull();
    }

    // 추출 실패 — status="failed"
    @Test
    @DisplayName("markFailed → status=failed")
    void markFailed() {
        writer.markFailed(RECIPE_ID);
        verify(recipeMapper).updateRecipeStatus(RECIPE_ID, "failed");
    }

    // GMS 출력이 DB 컬럼 길이를 넘으면 INSERT 실패(DataIntegrityViolationException)로
    // 레시피 전체가 failed로 떨어지는 대신, 저장 직전 컬럼 길이에 맞게 잘라낸다.
    @Test
    @DisplayName("saveResult — title/재료명/단위/단계문구/태그가 DB 컬럼 길이 초과 시 truncate")
    void saveResult_truncatesOversizedFields() {
        when(tagMapper.findTagIdsByNames(anyList())).thenReturn(List.of(1L));

        String longTitle = "가".repeat(300);       // recipe.title VARCHAR(255)
        String longName = "나".repeat(150);         // recipe_ingredient.name VARCHAR(100)
        String longUnit = "다".repeat(30);          // recipe_ingredient.unit VARCHAR(20)
        String longStepText = "라".repeat(1200);    // recipe_step.text VARCHAR(1000)
        String longTag = "마".repeat(60);            // tag.name VARCHAR(50)

        RecipeExtraction extraction = new RecipeExtraction(
                longTitle, null, null,
                null, null, null, null,
                null, "medium",
                List.of(longTag),
                List.of(new ExtractedIngredient(longName, "1", longUnit)),
                List.of(new ExtractedStep(longStepText))
        );

        writer.saveResult(RECIPE_ID, extraction);

        ArgumentCaptor<Recipe> recipeCaptor = ArgumentCaptor.forClass(Recipe.class);
        verify(recipeMapper).updateRecipeImportResult(recipeCaptor.capture());
        assertThat(recipeCaptor.getValue().getTitle()).hasSize(255);

        ArgumentCaptor<List<RecipeIngredientReplaceRow>> ingCaptor = ArgumentCaptor.forClass(List.class);
        verify(recipeMapper).insertRecipeIngredients(eq(RECIPE_ID), ingCaptor.capture());
        assertThat(ingCaptor.getValue().get(0).getName()).hasSize(100);
        assertThat(ingCaptor.getValue().get(0).getUnit()).hasSize(20);

        ArgumentCaptor<List<RecipeStepReplaceRow>> stepCaptor = ArgumentCaptor.forClass(List.class);
        verify(recipeMapper).insertRecipeSteps(eq(RECIPE_ID), stepCaptor.capture());
        assertThat(stepCaptor.getValue().get(0).getText()).hasSize(1000);

        // insert와 조회에 동일한(잘려진) 태그 문자열을 써야 한다 — 다르면 조회가 누락된다.
        String truncatedTag = longTag.substring(0, 50);
        verify(tagMapper).insertIgnoreTags(List.of(truncatedTag));
        verify(tagMapper).findTagIdsByNames(List.of(truncatedTag));
    }
}

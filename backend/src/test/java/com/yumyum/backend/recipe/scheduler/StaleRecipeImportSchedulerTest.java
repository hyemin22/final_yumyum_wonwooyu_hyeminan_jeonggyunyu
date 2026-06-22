package com.yumyum.backend.recipe.scheduler;

import com.yumyum.backend.recipe.mapper.RecipeMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StaleRecipeImportSchedulerTest {

    @Mock RecipeMapper recipeMapper;
    @InjectMocks StaleRecipeImportScheduler scheduler;

    // 10분 임계값으로 정지된 processing 레시피를 failed로 정리한다
    @Test
    @DisplayName("failStaleProcessingRecipes — 10분 임계값으로 mapper 호출")
    void failStaleProcessingRecipes_delegatesWithThreshold() {
        when(recipeMapper.failStaleProcessingRecipes(10)).thenReturn(2);

        scheduler.failStaleProcessingRecipes();

        verify(recipeMapper).failStaleProcessingRecipes(10);
    }
}

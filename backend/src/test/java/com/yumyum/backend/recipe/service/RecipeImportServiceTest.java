package com.yumyum.backend.recipe.service;

import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recipe.domain.Recipe;
import com.yumyum.backend.recipe.dto.RecipeImportRequest;
import com.yumyum.backend.recipe.dto.RecipeImportResponse;
import com.yumyum.backend.recipe.dto.RecipeImportStatusResponse;
import com.yumyum.backend.recipe.mapper.RecipeMapper;
import com.yumyum.backend.recipe.progress.RecipeImportProgress;
import com.yumyum.backend.recipe.query.RecipeDetail;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecipeImportServiceTest {

    @Mock RecipeMapper recipeMapper;
    @Mock RecipeImportWorker recipeImportWorker;
    @Mock RecipeImportProgress progress;
    @InjectMocks RecipeImportService service;

    private static final Long USER_ID = 1L;

    // 정상 import 요청 — recipe INSERT + 즉시 {recipe_id, "processing"} 반환
    @Test
    @DisplayName("import 성공 → processing 상태 즉시 반환")
    void importRecipe_success() {
        when(recipeMapper.existsBySourceUrl(anyString())).thenReturn(false);
        doAnswer(inv -> {
            inv.getArgument(0, Recipe.class).setId(10L);
            return null;
        }).when(recipeMapper).insertRecipe(any(Recipe.class));

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=abc");
        RecipeImportResponse response = service.importRecipe(USER_ID, request);

        assertThat(response.getRecipeId()).isEqualTo(10L);
        assertThat(response.getStatus()).isEqualTo("processing");

        // insertRecipe 호출 검증
        ArgumentCaptor<Recipe> captor = ArgumentCaptor.forClass(Recipe.class);
        verify(recipeMapper).insertRecipe(captor.capture());
        Recipe inserted = captor.getValue();
        assertThat(inserted.getStatus()).isEqualTo("processing");
        assertThat(inserted.getSource()).isEqualTo("youtube");
        assertThat(inserted.getSourceUrl()).isEqualTo("https://youtube.com/watch?v=abc");
        assertThat(inserted.getUploaderUserId()).isEqualTo(USER_ID);
    }

    // youtube 외 소스는 INVALID_INPUT(400)으로 거부한다
    @Test
    @DisplayName("instagram 소스 → INVALID_INPUT")
    void importRecipe_unsupportedSource() {
        RecipeImportRequest request = request("instagram", "https://www.instagram.com/reel/xxx/");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);

        verifyNoInteractions(recipeMapper);
    }

    // 동일 URL이 이미 존재하면 RECIPE_URL_DUPLICATE(409)로 거부한다
    @Test
    @DisplayName("중복 URL → RECIPE_URL_DUPLICATE")
    void importRecipe_duplicateUrl() {
        when(recipeMapper.existsBySourceUrl("https://youtube.com/watch?v=dup")).thenReturn(true);

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=dup");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_URL_DUPLICATE);

        verify(recipeMapper, never()).insertRecipe(any());
    }

    // 상태 조회 — DB status + 캐시 stage 합산 반환
    @Test
    @DisplayName("상태 조회 → status + stage 반환")
    void getImportStatus_success() {
        RecipeDetail detail = new RecipeDetail();
        detail.setId(10L);
        detail.setUploaderUserId(USER_ID);
        detail.setStatus("processing");
        when(recipeMapper.findRecipeDetail(10L)).thenReturn(detail);
        when(progress.getStage(10L)).thenReturn("ai");

        RecipeImportStatusResponse response = service.getImportStatus(USER_ID, 10L);

        assertThat(response.getStatus()).isEqualTo("processing");
        assertThat(response.getStage()).isEqualTo("ai");
    }

    // 다른 사용자의 레시피 조회는 RECIPE_NOT_FOUND(404)로 거부한다
    @Test
    @DisplayName("다른 사용자 레시피 상태 조회 → RECIPE_NOT_FOUND")
    void getImportStatus_notOwner() {
        RecipeDetail detail = new RecipeDetail();
        detail.setId(10L);
        detail.setUploaderUserId(99L);  // 다른 사용자
        detail.setStatus("processing");
        when(recipeMapper.findRecipeDetail(10L)).thenReturn(detail);

        assertThatThrownBy(() -> service.getImportStatus(USER_ID, 10L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_NOT_FOUND);
    }

    // ---- helpers ----

    private RecipeImportRequest request(String source, String url) {
        RecipeImportRequest request = new RecipeImportRequest();
        request.setSource(source);
        request.setSourceUrl(url);
        return request;
    }
}

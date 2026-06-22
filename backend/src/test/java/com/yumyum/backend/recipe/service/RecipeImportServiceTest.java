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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;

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
        when(recipeMapper.findRecipeDetailBySourceUrl(anyString())).thenReturn(null);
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

    // 허용된 유튜브 호스트가 아닌 URL은 SSRF 방지를 위해 INVALID_INPUT(400)으로 거부한다.
    // 패턴(v=, /embed/ 등)만 맞으면 통과되던 문제 — 임의 호스트로 서버 요청을 유도할 수 있었음.
    @Test
    @DisplayName("허용되지 않은 호스트 URL → INVALID_INPUT (SSRF 방지)")
    void importRecipe_disallowedHost_rejectsForSsrf() {
        RecipeImportRequest request = request("youtube", "https://evil.example.com/embed/aaaaaaaaaaa");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);

        verifyNoInteractions(recipeMapper);
    }

    // https가 아닌 스킴(http 등)도 거부한다
    @Test
    @DisplayName("https가 아닌 스킴 URL → INVALID_INPUT")
    void importRecipe_nonHttpsScheme_rejected() {
        RecipeImportRequest request = request("youtube", "http://www.youtube.com/watch?v=abcdefghijk");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);

        verifyNoInteractions(recipeMapper);
    }

    // 동일 URL의 기존 레시피가 review/live 등 종료된 성공 상태면 RECIPE_URL_DUPLICATE(409)로 거부한다
    @Test
    @DisplayName("중복 URL(이미 성공한 레시피) → RECIPE_URL_DUPLICATE")
    void importRecipe_duplicateUrl() {
        RecipeDetail existing = new RecipeDetail();
        existing.setId(5L);
        existing.setUploaderUserId(USER_ID);
        existing.setStatus("review");
        when(recipeMapper.findRecipeDetailBySourceUrl("https://youtube.com/watch?v=dup")).thenReturn(existing);

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=dup");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_URL_DUPLICATE);

        verify(recipeMapper, never()).deleteRecipe(any());
        verify(recipeMapper, never()).insertRecipe(any());
    }

    // 동일 URL의 기존 레시피가 다른 사용자 소유의 failed라면, 본인 게 아니므로 409로 거부한다
    @Test
    @DisplayName("중복 URL(다른 사용자의 failed 레시피) → RECIPE_URL_DUPLICATE")
    void importRecipe_othersFailedUrl_stillDuplicate() {
        RecipeDetail existing = new RecipeDetail();
        existing.setId(5L);
        existing.setUploaderUserId(99L);  // 다른 사용자
        existing.setStatus("failed");
        when(recipeMapper.findRecipeDetailBySourceUrl("https://youtube.com/watch?v=dup")).thenReturn(existing);

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=dup");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_URL_DUPLICATE);

        verify(recipeMapper, never()).deleteRecipe(any());
        verify(recipeMapper, never()).insertRecipe(any());
    }

    // 본인 소유의 failed 레시피는 재시도를 허용한다 — 기존 행을 지우고 새로 INSERT한다.
    // (정리 스케줄러가 멈춘 작업을 failed로 바꿔놔도 사용자가 같은 URL을 다시 시도할 수 있어야 함)
    @Test
    @DisplayName("본인 소유 failed 레시피 재시도 → 기존 행 삭제 후 재등록")
    void importRecipe_ownFailedUrl_retriesByDeletingAndReinserting() {
        RecipeDetail existing = new RecipeDetail();
        existing.setId(5L);
        existing.setUploaderUserId(USER_ID);
        existing.setStatus("failed");
        when(recipeMapper.findRecipeDetailBySourceUrl("https://youtube.com/watch?v=retry")).thenReturn(existing);
        doAnswer(inv -> {
            inv.getArgument(0, Recipe.class).setId(11L);
            return null;
        }).when(recipeMapper).insertRecipe(any(Recipe.class));

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=retry");
        RecipeImportResponse response = service.importRecipe(USER_ID, request);

        assertThat(response.getRecipeId()).isEqualTo(11L);
        assertThat(response.getStatus()).isEqualTo("processing");
        verify(recipeMapper).deleteRecipe(5L);
        verify(recipeMapper).insertRecipe(any(Recipe.class));
    }

    // findRecipeDetailBySourceUrl 체크를 통과한 뒤에도 동시 요청이 race해 INSERT에서
    // DB UNIQUE 제약(uk_recipe_source_url)에 걸리는 경우 — 500이 아니라 동일하게 409로 변환돼야 한다.
    @Test
    @DisplayName("동시 요청 레이스로 INSERT가 UNIQUE 제약 위반 → RECIPE_URL_DUPLICATE(409)")
    void importRecipe_raceOnInsert_convertsToDuplicateUrl() {
        when(recipeMapper.findRecipeDetailBySourceUrl(anyString())).thenReturn(null);
        doThrow(new DuplicateKeyException("uk_recipe_source_url"))
                .when(recipeMapper).insertRecipe(any(Recipe.class));

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=race");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RECIPE_URL_DUPLICATE);

        verifyNoInteractions(recipeImportWorker);
    }

    // insertRecipe에서 UNIQUE 위반이 아닌 다른 DataIntegrityViolationException(예: 컬럼 길이
    // 초과)이 나면, 중복 URL(409)로 잘못 변환하지 않고 그대로 전파해야 한다(→ 500).
    @Test
    @DisplayName("INSERT가 UNIQUE 위반이 아닌 다른 무결성 오류 → 409로 변환하지 않고 그대로 전파")
    void importRecipe_nonDuplicateIntegrityViolation_propagatesAsIs() {
        when(recipeMapper.findRecipeDetailBySourceUrl(anyString())).thenReturn(null);
        doThrow(new DataIntegrityViolationException("Data too long for column"))
                .when(recipeMapper).insertRecipe(any(Recipe.class));

        RecipeImportRequest request = request("youtube", "https://youtube.com/watch?v=toolong");

        assertThatThrownBy(() -> service.importRecipe(USER_ID, request))
                .isInstanceOf(DataIntegrityViolationException.class)
                .isNotInstanceOf(BusinessException.class);

        verifyNoInteractions(recipeImportWorker);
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

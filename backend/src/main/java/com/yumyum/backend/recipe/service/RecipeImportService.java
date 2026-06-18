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
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class RecipeImportService {

    // transcript-service(파이썬)도 동일하게 검증하지만, SSRF 방지를 위해 여기서도
    // 1차로 거부한다 — 허용 호스트가 아닌 URL은 recipe 행조차 만들지 않는다.
    private static final Set<String> ALLOWED_YOUTUBE_HOSTS =
            Set.of("youtube.com", "www.youtube.com", "m.youtube.com", "youtu.be");

    private final RecipeMapper recipeMapper;
    private final RecipeImportWorker recipeImportWorker;
    private final RecipeImportProgress progress;

    /**
     * 영상 링크를 받아 recipe 행을 생성하고 백그라운드 import를 트리거한다.
     * MealService.registerMeal()의 ASYNC 패턴을 그대로 미러링한다.
     *
     * @return {recipe_id, status:"processing"} — 클라이언트가 /status 폴링 시작
     */
    public RecipeImportResponse importRecipe(Long userId, RecipeImportRequest request) {
        // 현재는 youtube만 지원한다. instagram 등 미지원 소스는 400으로 거부.
        if (!"youtube".equals(request.getSource())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // https + 허용된 유튜브 호스트가 아니면 400으로 거부한다 (SSRF 방지).
        if (!isAllowedYoutubeUrl(request.getSourceUrl())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 같은 URL의 기존 레시피가 있으면 처리한다.
        // 본인 소유의 failed 레시피라면 재시도를 허용 — 기존 행을 지우고 새로 만든다.
        // (status='processing'으로 아직 진행 중이거나, review/live로 이미 성공했거나,
        //  다른 사람 소유라면 그대로 409.)
        RecipeDetail existing = recipeMapper.findRecipeDetailBySourceUrl(request.getSourceUrl());
        if (existing != null) {
            boolean ownFailedRetry = "failed".equals(existing.getStatus())
                    && userId.equals(existing.getUploaderUserId());
            if (!ownFailedRetry) {
                throw new BusinessException(ErrorCode.RECIPE_URL_DUPLICATE);
            }
            recipeMapper.deleteRecipe(existing.getId());
        }

        // recipe 행 생성 — 임시 제목, status=processing.
        Recipe recipe = new Recipe();
        recipe.setUploaderUserId(userId);
        recipe.setSource(request.getSource());
        recipe.setSourceUrl(request.getSourceUrl());
        recipe.setTitle("(분석 중)");
        recipe.setStatus("processing");
        // 위 조회(findRecipeDetailBySourceUrl)와 이 INSERT는 원자적이지 않다 — 동시 요청이
        // race하면 DB의 uk_recipe_source_url UNIQUE 제약이 막아주므로, 그 경우도 동일하게 409로 변환한다.
        // DuplicateKeyException만 잡는다 — 그 외 DataIntegrityViolationException(예: 컬럼 길이
        // 초과 등 다른 원인)까지 전부 "중복 URL"로 잘못 변환하지 않기 위함.
        try {
            recipeMapper.insertRecipe(recipe);
        } catch (DuplicateKeyException e) {
            throw new BusinessException(ErrorCode.RECIPE_URL_DUPLICATE);
        }

        Long recipeId = recipe.getId();

        // INSERT가 커밋된 후 @Async 워커를 실행한다.
        // 커밋 전에 호출하면 워커가 findById로 이 row를 찾지 못함.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    recipeImportWorker.run(recipeId, request.getSourceUrl());
                }
            });
        } else {
            recipeImportWorker.run(recipeId, request.getSourceUrl());
        }

        return new RecipeImportResponse(recipeId, "processing");
    }

    /**
     * import 진행 상태를 조회한다.
     * status는 DB에서, stage(세부 단계)는 in-memory 캐시에서 읽는다.
     */
    @Transactional(readOnly = true)
    public RecipeImportStatusResponse getImportStatus(Long userId, Long recipeId) {
        // 소유권 확인: 없거나 다른 유저면 404
        RecipeDetail detail = recipeMapper.findRecipeDetail(recipeId);
        if (detail == null || !detail.getUploaderUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.RECIPE_NOT_FOUND);
        }

        String stage = progress.getStage(recipeId);
        return new RecipeImportStatusResponse(detail.getStatus(), stage);
    }

    private boolean isAllowedYoutubeUrl(String url) {
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            return "https".equalsIgnoreCase(uri.getScheme())
                    && host != null
                    && ALLOWED_YOUTUBE_HOSTS.contains(host.toLowerCase());
        } catch (URISyntaxException e) {
            return false;
        }
    }
}

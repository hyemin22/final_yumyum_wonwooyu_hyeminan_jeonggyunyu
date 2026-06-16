package com.yumyum.backend.recipe.service;

import com.yumyum.backend.recipe.extract.RecipeExtraction;
import com.yumyum.backend.recipe.extract.RecipeExtractor;
import com.yumyum.backend.recipe.progress.RecipeImportProgress;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 영상 import 비동기 워커.
 *
 * 트랜잭션을 들고 있지 않는다 — MealAnalysisService와 동일한 이유:
 *   워커가 트랜잭션을 들면 markFailed()의 UPDATE가
 *   자식 행 INSERT 잠금과 교착할 수 있다.
 *
 * 흐름: (Phase 3 이전) StubRecipeExtractor 바로 호출 → saveResult
 *       (Phase 3 이후) TranscriptClient → RecipeExtractor(GMS) → saveResult / markFailed
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecipeImportWorker {

    private final RecipeExtractor recipeExtractor;
    private final RecipeImportResultWriter resultWriter;
    private final RecipeImportProgress progress;

    @Async
    public void run(Long recipeId, String sourceUrl) {
        try {
            // Phase 3에서 TranscriptClient 호출로 교체된다.
            // 현재는 스텁 자막으로 추출기를 바로 호출한다.
            progress.setStage(recipeId, "ai");
            String stubTranscript = "(stub) 재료: 돼지고기 200g, 간장 2T. 1. 볶는다. 2. 담는다.";
            String stubTitle = "(stub)";
            RecipeExtraction extraction = recipeExtractor.extract(stubTranscript, stubTitle);

            resultWriter.saveResult(recipeId, extraction);
        } catch (Exception e) {
            log.error("레시피 import 실패: recipeId={}", recipeId, e);
            resultWriter.markFailed(recipeId);
        } finally {
            progress.clear(recipeId);
        }
    }
}

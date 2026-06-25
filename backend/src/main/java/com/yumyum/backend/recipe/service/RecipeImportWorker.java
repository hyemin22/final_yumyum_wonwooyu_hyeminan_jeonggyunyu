package com.yumyum.backend.recipe.service;

import com.yumyum.backend.recipe.extract.RecipeExtraction;
import com.yumyum.backend.recipe.extract.RecipeExtractor;
import com.yumyum.backend.recipe.progress.RecipeImportProgress;
import com.yumyum.backend.recipe.youtube.TranscriptClient;
import com.yumyum.backend.recipe.youtube.TranscriptResult;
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
    private final TranscriptClient transcriptClient;

    @Async
    public void run(Long recipeId, String sourceUrl) {
        try {
            // 1) 파이썬 게이트웨이에서 자막 + 메타데이터 수집
            progress.setStage(recipeId, "transcript");
            TranscriptResult transcript = transcriptClient.extract(sourceUrl);

            // 자막이 비어있으면 실패 처리 (no_captions와 동일 처리)
            if (transcript.getTranscript() == null || transcript.getTranscript().isBlank()) {
                log.info("자막 본문이 비어있음: recipeId={}", recipeId);
                resultWriter.markFailed(recipeId);
                return;
            }

            // 2) GMS로 레시피 추출
            progress.setStage(recipeId, "ai");
            RecipeExtraction extraction = recipeExtractor.extract(
                    transcript.getTranscript(), transcript.getTitle());

            // 추출 결과에 트랜스크립트에서 받은 메타데이터를 덮어쓴다
            // (GMS는 메타를 알 수 없으므로 파이썬에서 받은 값이 우선)
            java.util.List<com.yumyum.backend.recipe.youtube.TranscriptChapter> finalChapters = transcript.getChapters();
            if (finalChapters == null || finalChapters.isEmpty()) {
                finalChapters = new java.util.ArrayList<>();
                for (com.yumyum.backend.recipe.extract.ExtractedStep step : extraction.steps()) {
                    if (step.startSec() != null && step.startSec() > 0) {
                        com.yumyum.backend.recipe.youtube.TranscriptChapter c = new com.yumyum.backend.recipe.youtube.TranscriptChapter();
                        c.setStartSec(step.startSec());
                        c.setEndSec(step.endSec() != null ? step.endSec() : step.startSec() + 10);
                        c.setTitle(step.text());
                        finalChapters.add(c);
                    }
                }
            }

            RecipeExtraction withMeta = new RecipeExtraction(
                    resolveTitle(extraction.title(), transcript.getTitle()),
                    transcript.getThumbnailUrl(),
                    transcript.getDurationSec(),
                    extraction.kcal(),
                    extraction.carbG(),
                    extraction.proteinG(),
                    extraction.fatG(),
                    extraction.cookMinutes(),
                    extraction.difficulty(),
                    extraction.tags(),
                    extraction.ingredients(),
                    extraction.steps(),
                    finalChapters
            );

            resultWriter.saveResult(recipeId, withMeta);

        } catch (TranscriptClient.NoCaptionsException e) {
            log.info("자막 없는 영상으로 import 실패: recipeId={}", recipeId);
            resultWriter.markFailed(recipeId);
        } catch (Exception e) {
            log.error("레시피 import 실패: recipeId={}", recipeId, e);
            resultWriter.markFailed(recipeId);
        } finally {
            progress.clear(recipeId);
        }
    }

    /**
     * GMS 추출 제목 → 파이썬(yt-dlp) 메타 제목 → 기본값 순으로 첫 non-blank 값을 고른다.
     * GMS가 null 대신 빈 문자열("")을 줄 수 있어 null 체크만으로는 걸러지지 않는다.
     */
    static String resolveTitle(String gmsTitle, String fallbackTitle) {
        if (gmsTitle != null && !gmsTitle.isBlank()) {
            return gmsTitle;
        }
        if (fallbackTitle != null && !fallbackTitle.isBlank()) {
            return fallbackTitle;
        }
        return "제목 없음";
    }
}

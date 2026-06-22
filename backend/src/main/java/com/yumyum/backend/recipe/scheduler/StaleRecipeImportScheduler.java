package com.yumyum.backend.recipe.scheduler;

import com.yumyum.backend.recipe.mapper.RecipeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * 서버 재시작 등으로 @Async 워커(RecipeImportWorker)가 유실돼
 * processing 상태에 영원히 멈춘 레시피를 정리한다.
 * RefreshTokenCleanupScheduler와 동일한 패턴. 자동 재시도는 하지 않는다 —
 * 사용자가 다시 import를 시도해야 한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StaleRecipeImportScheduler {

    private static final int STALE_THRESHOLD_MINUTES = 10;

    private final RecipeMapper recipeMapper;

    @Scheduled(cron = "0 */5 * * * *")
    @Transactional
    public void failStaleProcessingRecipes() {
        int affected = recipeMapper.failStaleProcessingRecipes(STALE_THRESHOLD_MINUTES);
        if (affected > 0) {
            log.info("정지된 processing 레시피 {}건을 failed로 정리함", affected);
        }
    }
}

package com.yumyum.backend.recipe.progress;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;

/**
 * import 파이프라인의 세부 진행 단계(stage)를 메모리에 보관한다.
 * DB에 저장하지 않는 휘발성 정보이며, 서버 재시작 시 초기화된다.
 * stage 값: "transcript" → "ai" → (완료 후 제거)
 *
 * CLAUDE.md 설계 규약:
 *   세부 진행단계(stage)는 DB 미저장 휘발성 진행률, 캐시에서 읽어 표시만.
 */
@Component
public class RecipeImportProgress {

    private final ConcurrentHashMap<Long, String> stages = new ConcurrentHashMap<>();

    /** 현재 stage를 저장한다. */
    public void setStage(Long recipeId, String stage) {
        stages.put(recipeId, stage);
    }

    /** 현재 stage를 조회한다. 없으면 null. */
    public String getStage(Long recipeId) {
        return stages.get(recipeId);
    }

    /** 완료(성공·실패) 후 메모리에서 제거한다. */
    public void clear(Long recipeId) {
        stages.remove(recipeId);
    }
}

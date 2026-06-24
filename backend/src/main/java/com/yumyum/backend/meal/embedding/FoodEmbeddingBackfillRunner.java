package com.yumyum.backend.meal.embedding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

// food.embedding.backfill-on-startup=true 일 때만 등록되어, 기동 직후 임베딩 백필을 1회 수행한다.
// 백필은 외부 호출이 많아 느릴 수 있으나 멱등하므로, 평소엔 false로 두고 신규 음식 적재 후에만 켠다.
// 백필 실패가 기동을 막지 않도록 예외를 삼킨다(인덱스는 비어 있어도 검색이 prefix로 동작).
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "food.embedding.backfill-on-startup", havingValue = "true")
public class FoodEmbeddingBackfillRunner implements ApplicationRunner {

    private final FoodEmbeddingBackfillService backfillService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            backfillService.backfillMissing();
        } catch (Exception e) {
            log.error("기동 시 음식 임베딩 백필 실패", e);
        }
    }
}

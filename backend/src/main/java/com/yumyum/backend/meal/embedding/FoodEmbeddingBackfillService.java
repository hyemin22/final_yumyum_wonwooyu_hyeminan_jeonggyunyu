package com.yumyum.backend.meal.embedding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.meal.mapper.FoodEmbeddingMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

// 임베딩이 없는 음식을 배치로 임베딩해 food_embedding에 적재한다.
// 한 번 적재되면 ON DUPLICATE KEY로 멱등하며, 이미 임베딩이 있는 음식은 대상에서 빠진다.
// 19,495건 풀시드 기준 BATCH=128이면 약 150회 호출로 끝난다.
@Slf4j
@Service
@RequiredArgsConstructor
public class FoodEmbeddingBackfillService {

    private static final int BATCH_SIZE = 128;
    private static final int MAX_ATTEMPTS = 3;
    private static final long RETRY_BACKOFF_MS = 200L;

    private final FoodEmbeddingMapper foodEmbeddingMapper;
    private final EmbeddingClient embeddingClient;
    private final FoodEmbeddingIndex foodEmbeddingIndex;
    private final ObjectMapper objectMapper;

    // 전체 재생성(모델·차원 변경 시): 기존 행을 모두 삭제한 뒤 backfillMissing으로 전건 재임베딩한다.
    // food_embedding 전체가 "누락"이 되어 현재 model/dims 기준으로 재생성된다 — 정합성 갭 해소.
    public int reembedAll() {
        log.info("음식 임베딩 전체 삭제 후 재생성");
        foodEmbeddingMapper.deleteAll();
        return backfillMissing();
    }

    // 누락 음식을 모두 임베딩한 뒤 인덱스를 갱신한다. 적재 건수를 반환한다.
    // 배치 하나가 게이트웨이 일시 오류(5xx 등)로 실패해도 재시도로 흡수하고, 끝까지 실패한
    // 배치가 있으면 그 지점에서 멈춘다 — 이미 적재된 배치는 멱등(upsert)이라 다음 실행에서 이어진다.
    public int backfillMissing() {
        long remaining = foodEmbeddingMapper.countMissing();
        log.info("음식 임베딩 백필 시작: 누락 {}건", remaining);

        int total = 0;
        while (true) {
            List<FoodEmbeddingTarget> batch =
                    foodEmbeddingMapper.findFoodsWithoutEmbedding(BATCH_SIZE);
            if (batch.isEmpty()) {
                break;
            }

            // 이름을 그대로가 아니라 분류 접두사를 뗀 메뉴명("떡볶이_매콤 떡볶이"→"매콤 떡볶이")으로 임베딩한다.
            List<float[]> vectors = embedWithRetry(
                    batch.stream()
                            .map(t -> FoodNameText.forEmbedding(t.getName()))
                            .toList());

            for (int i = 0; i < batch.size(); i++) {
                foodEmbeddingMapper.upsert(
                        batch.get(i).getId(),
                        embeddingClient.model(),
                        embeddingClient.dimensions(),
                        toJson(vectors.get(i)));
            }

            total += batch.size();
            log.info("음식 임베딩 백필 진행: {}건 적재", total);

            // 한 배치가 BATCH_SIZE보다 작으면 마지막 페이지다.
            if (batch.size() < BATCH_SIZE) {
                break;
            }
        }

        foodEmbeddingIndex.reload();
        log.info("음식 임베딩 백필 완료: 총 {}건 적재", total);
        return total;
    }

    // 게이트웨이 일시 오류(랜덤 500 등)가 전체 백필을 막지 않도록 같은 배치를 몇 번 더 시도한다.
    private List<float[]> embedWithRetry(List<String> names) {
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                return embeddingClient.embed(names);
            } catch (RuntimeException e) {
                if (attempt == MAX_ATTEMPTS) {
                    throw e;
                }
                long backoffMs = RETRY_BACKOFF_MS * attempt;
                log.warn("음식 임베딩 배치 호출 실패, {}ms 후 재시도합니다(시도 {}/{})",
                        backoffMs, attempt, MAX_ATTEMPTS, e);
                sleep(backoffMs);
            }
        }
        throw new IllegalStateException("unreachable");
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("백필 재시도 대기 중 인터럽트", e);
        }
    }

    private String toJson(float[] vector) {
        try {
            return objectMapper.writeValueAsString(vector);
        } catch (Exception e) {
            // float[] 직렬화는 실패할 이유가 없으나, 체크 예외를 런타임으로 승격해 호출부를 단순화한다.
            throw new IllegalStateException("임베딩 벡터 직렬화 실패", e);
        }
    }
}

package com.yumyum.backend.meal.embedding;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.stereotype.Component;

// --app.task=embedding-backfill 로 기동했을 때만 등록되는 1회성 배치 진입점.
// 백필이 끝나면 컨텍스트를 닫고 종료한다(exit 0 성공 / exit 1 실패).
// 서빙 백엔드 재시작 없이 단독으로 실행할 수 있어 라이프사이클 결합을 없앤다.
//
// 실행:
//   docker compose run --rm backend \
//     --app.task=embedding-backfill \
//     --spring.main.web-application-type=none
//
// 전체 재생성(모델/차원 변경 후):
//   docker compose run --rm backend \
//     --app.task=embedding-backfill \
//     --app.embedding.mode=full \
//     --spring.main.web-application-type=none
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.task", havingValue = "embedding-backfill")
public class EmbeddingBackfillTask implements ApplicationRunner {

    private final FoodEmbeddingBackfillService backfillService;
    private final ConfigurableApplicationContext context;

    @Value("${app.embedding.mode:missing}")
    private String mode;

    @Override
    public void run(ApplicationArguments args) {
        final int exitCode;
        try {
            if ("full".equalsIgnoreCase(mode)) {
                log.info("음식 임베딩 전체 재생성 시작(mode=full)");
                int count = backfillService.reembedAll();
                log.info("음식 임베딩 전체 재생성 완료: {}건", count);
            } else {
                log.info("음식 임베딩 백필 시작(mode=missing)");
                int count = backfillService.backfillMissing();
                log.info("음식 임베딩 백필 완료: {}건 적재", count);
            }
            exitCode = 0;
        } catch (Exception e) {
            log.error("음식 임베딩 잡 실패", e);
            // @Scheduled 스레드가 비데몬이라 web=none만으론 JVM이 종료되지 않으므로 명시 종료.
            System.exit(SpringApplication.exit(context, () -> 1));
            return; // unreachable — compiler requires
        }
        System.exit(SpringApplication.exit(context, () -> exitCode));
    }
}

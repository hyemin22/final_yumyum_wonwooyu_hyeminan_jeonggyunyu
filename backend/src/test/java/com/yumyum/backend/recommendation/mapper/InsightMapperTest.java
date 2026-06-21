package com.yumyum.backend.recommendation.mapper;

import com.yumyum.backend.recommendation.domain.Insight;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/recommendation-mapper-schema.sql",
        "classpath:sql/recommendation-mapper-data.sql"
})
class InsightMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("insight_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private InsightMapper insightMapper;

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    // 캐시가 없는 사용자·범위 조합은 null을 반환한다.
    @Test
    @DisplayName("캐시 없음 → null 반환")
    void findByUserAndScope_noCache_returnsNull() {
        Insight result = insightMapper.findByUserAndScope(1L, "daily");

        assertThat(result).isNull();
    }

    // 처음 upsert하면 새 캐시 행이 생성되고 동일 내용을 조회할 수 있다.
    @Test
    @DisplayName("최초 upsert → 새 캐시 행 생성")
    void upsert_firstCall_insertsNewRow() {
        Insight insight = new Insight();
        insight.setUserId(1L);
        insight.setScope("daily");
        insight.setContent("{\"keywords\":[\"고단백\"]}");
        insight.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));

        insightMapper.upsert(insight);
        Insight result = insightMapper.findByUserAndScope(1L, "daily");

        assertThat(result.getContent()).isEqualTo("{\"keywords\":[\"고단백\"]}");
    }

    // 같은 사용자·범위로 다시 upsert하면 PK 충돌 없이 내용만 갱신된다.
    @Test
    @DisplayName("재upsert → 행 추가 없이 content만 갱신")
    void upsert_secondCall_updatesContentInPlace() {
        Insight first = new Insight();
        first.setUserId(1L);
        first.setScope("daily");
        first.setContent("old");
        first.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        insightMapper.upsert(first);

        Insight second = new Insight();
        second.setUserId(1L);
        second.setScope("daily");
        second.setContent("new");
        second.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        insightMapper.upsert(second);

        Insight result = insightMapper.findByUserAndScope(1L, "daily");

        assertThat(result.getContent()).isEqualTo("new");
    }

    // content가 직전과 동일해도 updated_at은 새로 넘긴 값으로 갱신된다
    // (DB의 ON UPDATE CURRENT_TIMESTAMP는 변경된 컬럼이 없으면 발동하지 않으므로 명시적으로 써야 한다).
    @Test
    @DisplayName("재upsert(동일 content) → updated_at도 새 값으로 갱신")
    void upsert_동일content_재호출_updatedAt갱신() {
        LocalDateTime firstUpdatedAt = LocalDateTime.of(2026, 6, 20, 0, 0);
        LocalDateTime secondUpdatedAt = firstUpdatedAt.plusHours(9);

        Insight first = new Insight();
        first.setUserId(1L);
        first.setScope("daily");
        first.setContent("same");
        first.setUpdatedAt(firstUpdatedAt);
        insightMapper.upsert(first);

        Insight second = new Insight();
        second.setUserId(1L);
        second.setScope("daily");
        second.setContent("same");
        second.setUpdatedAt(secondUpdatedAt);
        insightMapper.upsert(second);

        Insight result = insightMapper.findByUserAndScope(1L, "daily");

        assertThat(result.getUpdatedAt()).isEqualTo(secondUpdatedAt);
    }
}

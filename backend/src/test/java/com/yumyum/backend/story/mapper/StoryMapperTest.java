package com.yumyum.backend.story.mapper;

import com.yumyum.backend.story.domain.Story;
import com.yumyum.backend.story.domain.StoryMeal;
import com.yumyum.backend.story.query.StoryPhotoRow;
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

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/story-mapper-schema.sql",
        "classpath:sql/story-mapper-data.sql"
})
class StoryMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("story_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private StoryMapper storyMapper;

    // Testcontainers가 실행한 MySQL 접속 정보를 테스트 데이터소스에 등록한다.
    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    // 단건 조회가 합계 스냅샷 컬럼을 모두 매핑한다.
    @Test
    @DisplayName("findById → 합계 스냅샷 컬럼 매핑")
    void findById_mapsSnapshot() {
        Story story = storyMapper.findById(1L);

        assertThat(story.getUserId()).isEqualTo(3L);
        assertThat(story.getKind()).isEqualTo("today");
        assertThat(story.getStoryDate()).isEqualTo(LocalDate.of(2026, 6, 14));
        assertThat(story.getTotalKcal()).isEqualTo(640);
        assertThat(story.getCarbG()).isEqualTo(70f);
        assertThat(story.getProteinG()).isEqualTo(30f);
        assertThat(story.getFatG()).isEqualTo(15f);
    }

    // 목록은 id 내림차순이며 커서(id 미만) 조건이 적용된다.
    @Test
    @DisplayName("findByUser → id 내림차순 + 커서 필터")
    void findByUser_orderAndCursor() {
        assertThat(storyMapper.findByUser(3L, null, 10))
                .extracting(Story::getId).containsExactly(2L, 1L);

        assertThat(storyMapper.findByUser(3L, 2L, 10))
                .extracting(Story::getId).containsExactly(1L);
    }

    // 여러 스토리의 사진을 끼니 photo_url과 함께 순서대로 묶어 조회한다.
    @Test
    @DisplayName("findPhotosByStoryIds → 끼니 조인 + order_idx 순서")
    void findPhotosByStoryIds_joinsInOrder() {
        List<StoryPhotoRow> rows = storyMapper.findPhotosByStoryIds(List.of(1L, 2L));

        assertThat(rows)
                .extracting(StoryPhotoRow::getStoryId, StoryPhotoRow::getMealEntryId,
                        StoryPhotoRow::getPhotoKey, StoryPhotoRow::getOrderIdx)
                .containsExactly(
                        tuple(1L, 2L, "meals/m2.jpg", 0),
                        tuple(1L, 1L, "meals/m1.jpg", 1),
                        tuple(2L, 3L, "meals/m3.jpg", 0));
    }

    // insert가 생성 키를 채우고, story_meal 일괄 insert까지 왕복 조회로 확인된다.
    @Test
    @DisplayName("insert + insertStoryMeals → 생성 키·왕복 조회")
    void insertAndStoryMeals_roundTrip() {
        Story story = new Story();
        story.setUserId(3L);
        story.setKind("weekly");
        story.setStoryDate(LocalDate.of(2026, 6, 16));
        story.setTotalKcal(500);
        story.setCarbG(50f);
        story.setProteinG(25f);
        story.setFatG(15f);
        storyMapper.insert(story);

        assertThat(story.getId()).isNotNull();
        storyMapper.insertStoryMeals(story.getId(), List.of(new StoryMeal(3L, 0)));

        Story loaded = storyMapper.findById(story.getId());
        assertThat(loaded.getKind()).isEqualTo("weekly");
        assertThat(loaded.getTotalKcal()).isEqualTo(500);

        assertThat(storyMapper.findPhotosByStoryIds(List.of(story.getId())))
                .extracting(StoryPhotoRow::getMealEntryId, StoryPhotoRow::getPhotoKey)
                .containsExactly(tuple(3L, "meals/m3.jpg"));
    }

    // 스토리 삭제 시 story_meal이 FK CASCADE로 함께 제거된다.
    @Test
    @DisplayName("delete → story_meal FK CASCADE 동반 삭제")
    void delete_cascadesStoryMeal() {
        storyMapper.delete(1L);

        assertThat(storyMapper.findById(1L)).isNull();
        assertThat(storyMapper.findPhotosByStoryIds(List.of(1L))).isEmpty();
    }

    // 사용자별 스토리 총 개수를 센다.
    @Test
    @DisplayName("countByUser → 사용자 스토리 개수")
    void countByUser_countsUserStories() {
        assertThat(storyMapper.countByUser(3L)).isEqualTo(2L);
        assertThat(storyMapper.countByUser(99L)).isEqualTo(0L);
    }
}

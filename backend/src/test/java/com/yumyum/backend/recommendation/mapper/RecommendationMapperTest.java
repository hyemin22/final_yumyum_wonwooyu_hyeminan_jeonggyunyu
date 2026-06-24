package com.yumyum.backend.recommendation.mapper;

import com.yumyum.backend.recipe.query.RecipeListItem;
import com.yumyum.backend.recommendation.query.RecommendationQuery;
import com.yumyum.backend.recommendation.support.RecommendationCursor;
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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers(disabledWithoutDocker = true)
@Sql(scripts = {
        "classpath:sql/recommendation-mapper-schema.sql",
        "classpath:sql/recommendation-mapper-data.sql"
})
class RecommendationMapperTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("recommendation_mapper_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private RecommendationMapper recommendationMapper;

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("spring.datasource.driver-class-name", MYSQL::getDriverClassName);
    }

    // 부족 매크로가 지배 매크로(kcal 기여 최대)인 공개 레시피만 인기순으로 조회한다(review 상태 제외).
    @Test
    @DisplayName("단백질 지배 매칭 → 단백질이 지배 매크로인 공개 레시피를 인기순으로 조회")
    void findRecommendedRecipes_protein_returnsProteinDominantRecipesByPopularity() {
        RecommendationQuery query = new RecommendationQuery(
                "PROTEIN", null, null, null, "popular", null, 20);

        List<RecipeListItem> result = recommendationMapper.findRecommendedRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(2L, 3L, 1L, 6L);
    }

    // 탄수화물이 지배 매크로인 레시피만 매칭된다(단백질 지배 레시피는 제외).
    @Test
    @DisplayName("탄수화물 지배 매칭 → 탄수화물이 지배 매크로인 공개 레시피만 조회")
    void findRecommendedRecipes_carb_returnsCarbDominantRecipe() {
        RecommendationQuery query = new RecommendationQuery(
                "CARB", null, null, null, "popular", null, 20);

        List<RecipeListItem> result = recommendationMapper.findRecommendedRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(4L);
    }

    // exclude 목록에 포함된 레시피는 지배 매크로 매칭 결과에서도 제외한다.
    @Test
    @DisplayName("exclude 필터 → 제외 목록의 레시피는 결과에서 빠짐")
    void findRecommendedRecipes_exclude_removesExcludedRecipes() {
        RecommendationQuery query = new RecommendationQuery(
                "PROTEIN", List.of(2L), null, null, "popular", null, 20);

        List<RecipeListItem> result = recommendationMapper.findRecommendedRecipes(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L, 1L, 6L);
    }

    // 매크로 없이 조회하면 매크로 컬럼이 NULL인 레시피(id 7)까지 포함해 공개 레시피 전체를 인기순으로 조회한다(폴백 모드).
    @Test
    @DisplayName("폴백 조회 → 매크로 매칭 없이 공개 레시피 전체를 인기순으로 조회")
    void findPopularFallback_returnsAllLiveRecipesByPopularity() {
        RecommendationQuery query = new RecommendationQuery(
                null, null, null, null, "popular", null, 20);

        List<RecipeListItem> result = recommendationMapper.findPopularFallback(query);

        // save_count: 4=50, 2=30, 3=20, 7=15, 1=10, 6=5
        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(4L, 2L, 3L, 7L, 1L, 6L);
    }

    // sort=latest → 게시일(created_at) 내림차순으로 조회한다.
    @Test
    @DisplayName("폴백 조회 sort=latest → 최신순(created_at DESC)")
    void findPopularFallback_latest_ordersByCreatedAt() {
        RecommendationQuery query = new RecommendationQuery(
                null, null, null, null, "latest", null, 20);

        List<RecipeListItem> result = recommendationMapper.findPopularFallback(query);

        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(7L, 6L, 4L, 3L, 2L, 1L);
    }

    // sort=shortest → 조리시간 오름차순(동률은 id DESC, NULL은 마지막)으로 조회한다.
    @Test
    @DisplayName("폴백 조회 sort=shortest → 조리시간 짧은 순")
    void findPopularFallback_shortest_ordersByCookMinutes() {
        RecommendationQuery query = new RecommendationQuery(
                null, null, null, null, "shortest", null, 20);

        List<RecipeListItem> result = recommendationMapper.findPopularFallback(query);

        // cook_minutes: 3=5, 1=15, 6=20, 7=25, 2=30, 4=30 → ASC, 30 동률은 id DESC(4 먼저)
        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L, 1L, 6L, 7L, 4L, 2L);
    }

    // 저장 수와 ID로 구성된 커서 이후의 레시피만 폴백 조회에서 가져온다.
    @Test
    @DisplayName("폴백 조회 커서 → 동일 저장 수의 다음 ID부터 조회")
    void findPopularFallback_cursor_returnsNextRecipes() {
        RecommendationCursor cursor = new RecommendationCursor();
        cursor.setSort("popular");
        cursor.setSaveCount(30);
        cursor.setId(2L);
        cursor.setFallback(true);

        RecommendationQuery query = new RecommendationQuery(
                null, null, null, null, "popular", cursor, 20);

        List<RecipeListItem> result = recommendationMapper.findPopularFallback(query);

        // save_count<30(또는 =30이고 id<2)인 레시피: 3=20, 7=15, 1=10, 6=5
        assertThat(result)
                .extracting(RecipeListItem::getId)
                .containsExactly(3L, 7L, 1L, 6L);
    }
}

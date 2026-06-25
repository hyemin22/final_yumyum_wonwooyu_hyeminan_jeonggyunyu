package com.yumyum.backend.recommendation.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.recommendation.ai.InsightResult;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.recommendation.dto.RecommendationKeywordsResponse;
import com.yumyum.backend.recommendation.support.WeeklyBalanceCalculator;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RecommendationKeywordServiceTest {

    @Mock InsightService insightService;
    @Mock StatisticsMapper statisticsMapper;
    @Mock UserMapper userMapper;

    private RecommendationKeywordService keywordService;

    @BeforeEach
    void setUp() {
        // WeeklyBalanceCalculator는 산출 동작을 그대로 검증하기 위해 실제 인스턴스를 쓴다.
        keywordService = new RecommendationKeywordService(
                insightService, statisticsMapper, userMapper, new WeeklyBalanceCalculator());
    }

    // keywords·insight는 InsightService의 weekly row를 그대로 위임받아 반환한다(중복 GMS 호출 없음).
    @Test
    @DisplayName("weekly row 위임 → keywords·insight·generated_at 그대로 반환")
    void getKeywords_delegatesToWeeklyRow() {
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());
        when(insightService.ensureWeekly(1L)).thenReturn(new InsightService.WeeklyInsight(
                new InsightResult(List.of("고단백", "두부"), "단백질이 부족해요"),
                LocalDateTime.of(2026, 6, 24, 9, 0)));

        RecommendationKeywordsResponse response = keywordService.getKeywords(1L);

        assertThat(response.getKeywords()).containsExactly("고단백", "두부");
        assertThat(response.getInsight()).isEqualTo("단백질이 부족해요");
        assertThat(response.getGeneratedAt()).isEqualTo(LocalDateTime.of(2026, 6, 24, 9, 0));
    }

    // 목표·최근 7일 기록이 있으면 탄·단·지 balance를 산출해 응답에 포함한다(weekly row 캐시 적중 여부와 무관).
    @Test
    @DisplayName("목표·기록 있음 → 탄·단·지 balance 산출 포함")
    void getKeywords_balance_산출포함() {
        when(insightService.ensureWeekly(1L)).thenReturn(new InsightService.WeeklyInsight(
                new InsightResult(List.of("고단백"), "단백질이 부족해요"),
                LocalDateTime.of(2026, 6, 24, 9, 0)));

        User user = new User();
        user.setTargetKcal(2000);
        user.setMacroCarbPct(50);    // 목표 탄수 250g
        user.setMacroProteinPct(30); // 목표 단백 150g
        user.setMacroFatPct(20);     // 목표 지방 ≈44.4g
        when(userMapper.findById(1L)).thenReturn(user);

        DailySummary day = new DailySummary();
        day.setCarbG(125f);    // 50% → 부족
        day.setProteinG(150f); // 100% → 충분
        day.setFatG(31f);      // ≈70% → 보통
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of(day));

        RecommendationKeywordsResponse response = keywordService.getKeywords(1L);

        assertThat(response.getBalance())
                .extracting(NutritionBalanceItem::getLabel, NutritionBalanceItem::getPercent, NutritionBalanceItem::getStatus)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("탄수화물", 50, "부족"),
                        org.assertj.core.groups.Tuple.tuple("단백질", 100, "충분"),
                        org.assertj.core.groups.Tuple.tuple("지방", 70, "보통"));
    }

    // 목표 미설정·기록 없음이면 balance는 빈 배열이다(FE가 카드를 숨기게 됨).
    @Test
    @DisplayName("목표 미설정 → balance 빈 배열")
    void getKeywords_목표미설정_balance빈배열() {
        when(insightService.ensureWeekly(1L)).thenReturn(new InsightService.WeeklyInsight(
                new InsightResult(List.of(), "아직 기록이 부족해요"),
                LocalDateTime.of(2026, 6, 24, 9, 0)));
        when(userMapper.findById(1L)).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());

        RecommendationKeywordsResponse response = keywordService.getKeywords(1L);

        assertThat(response.getBalance()).isEmpty();
    }
}

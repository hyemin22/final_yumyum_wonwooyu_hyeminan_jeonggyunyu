package com.yumyum.backend.recommendation.service;

import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.recommendation.dto.RecommendationKeywordsResponse;
import com.yumyum.backend.recommendation.support.WeeklyBalanceCalculator;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RecommendationKeywordService {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    private final InsightService insightService;
    private final StatisticsMapper statisticsMapper;
    private final UserMapper userMapper;
    private final WeeklyBalanceCalculator weeklyBalanceCalculator;

    // 오늘 추천 키워드 + 이번 주 인사이트 + 이번 주 영양 밸런스를 반환한다.
    // keywords·insight는 InsightService의 scope=weekly row를 공유한다(홈·마이페이지와 같은 GMS 결과, 중복 호출 방지).
    // balance는 최근 7일 기록으로 매 호출 산출한다(당일 식사 추가가 즉시 반영돼야 하므로 캐시하지 않는다).
    public RecommendationKeywordsResponse getKeywords(Long userId) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        List<DailySummary> last7Days = statisticsMapper.findDailySummaries(
                userId, today.minusDays(6), today);
        List<NutritionBalanceItem> balance =
                weeklyBalanceCalculator.compute(userMapper.findById(userId), last7Days);

        InsightService.WeeklyInsight weekly = insightService.ensureWeekly(userId);

        return new RecommendationKeywordsResponse(
                weekly.result().getKeywords(),
                weekly.result().getInsight(),
                balance,
                weekly.generatedAt());
    }
}

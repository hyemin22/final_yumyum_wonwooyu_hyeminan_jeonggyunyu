package com.yumyum.backend.recommendation.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recommendation.ai.NutritionInsightAdvisor;
import com.yumyum.backend.recommendation.ai.NutritionInsightContext;
import com.yumyum.backend.recommendation.ai.NutritionInsightResult;
import com.yumyum.backend.recommendation.domain.Insight;
import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.mapper.InsightMapper;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

// 홈·마이페이지용 일·주·월 영양 인사이트를 GMS 1회 호출로 생성하고 사용자당 하루 1회 캐싱한다.
// 추천 인사이트(RecommendationKeywordService)와 같은 insight 테이블을 쓰되 scope='nutrition'으로 분리한다.
@Service
@RequiredArgsConstructor
public class NutritionInsightService {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");
    private static final String SCOPE_NUTRITION = "nutrition";

    // 전 기간 기록이 없을 때 GMS 호출 없이 내려줄 안내 문구.
    private static final String NO_DATA_DAILY = "오늘은 아직 기록이 없어요. 한 끼만 기록해도 분석해 드릴게요.";
    private static final String NO_DATA_WEEKLY = "이번 주 기록이 부족해요. 며칠 기록하면 주간 패턴을 알려드릴게요.";
    private static final String NO_DATA_MONTHLY = "이번 달 기록이 부족해요. 꾸준히 기록하면 월간 경향을 분석해 드릴게요.";

    private final InsightMapper insightMapper;
    private final NutritionInsightAdvisor nutritionInsightAdvisor;
    private final StatisticsMapper statisticsMapper;
    private final ObjectMapper objectMapper;

    // 오늘(Asia/Seoul) 생성된 캐시가 있으면 그대로, 없으면 GMS로 새로 생성해 캐싱한다.
    public NutritionInsightResponse getInsight(Long userId) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        Insight cached = insightMapper.findByUserAndScope(userId, SCOPE_NUTRITION);
        if (cached != null && isToday(cached, today)) {
            return toResponse(cached);
        }

        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        LocalDate monthStart = today.withDayOfMonth(1);
        LocalDate earliest = weekStart.isBefore(monthStart) ? weekStart : monthStart;

        // 이번 주 시작·이번 달 시작 중 이른 날부터 오늘까지의 일별 요약을 한 번에 조회한다(day < end 라 +1).
        List<DailySummary> all = statisticsMapper.findDailySummaries(userId, earliest, today.plusDays(1));

        // 전 기간 기록이 전혀 없으면 GMS 호출·캐시 없이 안내 문구만 반환한다(끼니 기록 후 바로 재생성되도록).
        if (all.isEmpty()) {
            return new NutritionInsightResponse(
                    NO_DATA_DAILY, NO_DATA_WEEKLY, NO_DATA_MONTHLY, LocalDateTime.now(SEOUL_ZONE));
        }

        List<DailySummary> todaySummaries = all.stream()
                .filter(s -> s.getDay().isEqual(today)).toList();
        List<DailySummary> weekSummaries = all.stream()
                .filter(s -> !s.getDay().isBefore(weekStart)).toList();
        List<DailySummary> monthSummaries = all.stream()
                .filter(s -> !s.getDay().isBefore(monthStart)).toList();

        // GMS 호출은 트랜잭션 밖에서 수행한다(느린 외부 호출을 짧은 DB 트랜잭션과 분리).
        NutritionInsightResult result = nutritionInsightAdvisor.generate(new NutritionInsightContext(
                today, weekStart, monthStart, todaySummaries, weekSummaries, monthSummaries));

        // 캐시 upsert는 단일 statement라 별도 트랜잭션 경계가 필요 없다.
        // updated_at은 DB가 UTC로 다루므로, 캐시 히트 시와 generated_at이 어긋나지 않게 UTC로 채운다.
        Insight insight = new Insight();
        insight.setUserId(userId);
        insight.setScope(SCOPE_NUTRITION);
        insight.setContent(serialize(result));
        insight.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        insightMapper.upsert(insight);

        return toResponse(insight);
    }

    // datasource가 serverTimezone=UTC라 updated_at은 UTC 시각 — Seoul 날짜 경계로 변환해 비교한다.
    private boolean isToday(Insight insight, LocalDate today) {
        if (insight.getUpdatedAt() == null) {
            return false;
        }
        return toSeoulDateTime(insight.getUpdatedAt()).toLocalDate().isEqual(today);
    }

    private LocalDateTime toSeoulDateTime(LocalDateTime utcDateTime) {
        return utcDateTime.atZone(ZoneOffset.UTC)
                .withZoneSameInstant(SEOUL_ZONE)
                .toLocalDateTime();
    }

    private String serialize(NutritionInsightResult result) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                    "daily", result.getDaily(),
                    "weekly", result.getWeekly(),
                    "monthly", result.getMonthly()));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    private NutritionInsightResponse toResponse(Insight insight) {
        Map<String, String> content;
        try {
            content = objectMapper.readValue(insight.getContent(), new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
        return new NutritionInsightResponse(
                content.get("daily"),
                content.get("weekly"),
                content.get("monthly"),
                toSeoulDateTime(insight.getUpdatedAt()));
    }
}

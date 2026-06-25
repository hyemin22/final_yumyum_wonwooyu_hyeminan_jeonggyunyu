package com.yumyum.backend.recommendation.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recommendation.ai.GmsInsightAdvisor;
import com.yumyum.backend.recommendation.ai.InsightContext;
import com.yumyum.backend.recommendation.ai.InsightResult;
import com.yumyum.backend.recommendation.ai.PeriodInsightAdvisor;
import com.yumyum.backend.recommendation.domain.Insight;
import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.mapper.InsightMapper;
import com.yumyum.backend.recommendation.support.DeficitKeywordResolver;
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
import java.util.Objects;
import java.util.stream.Stream;

// 홈(daily)·추천탭(weekly)·마이페이지(monthly)용 영양 인사이트를 scope별 3개 row로 관리한다
// (insight 테이블 스키마 주석 "scope: daily, weekly, monthly" 원안).
// 과거 한 row(JSON blob, scope=nutrition)로 합쳤던 것과, 추천탭이 scope=daily에 따로 저장하던
// 7일 분석(실제로는 daily가 아니었음)을 모두 정리해 scope=weekly 하나로 흡수했다.
@Service
@RequiredArgsConstructor
public class InsightService {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");
    private static final String SCOPE_DAILY = "daily";
    private static final String SCOPE_WEEKLY = "weekly";
    private static final String SCOPE_MONTHLY = "monthly";

    // 해당 기간 기록이 없을 때 GMS 호출 없이 내려줄 안내 문구(캐시하지 않음 — 기록 추가 후 바로 재생성되도록).
    private static final String NO_DATA_DAILY = "오늘은 아직 기록이 없어요. 한 끼만 기록해도 분석해 드릴게요.";
    private static final String NO_DATA_WEEKLY = "이번 주 기록이 부족해요. 며칠 기록하면 주간 패턴을 알려드릴게요.";
    private static final String NO_DATA_MONTHLY = "이번 달 기록이 부족해요. 꾸준히 기록하면 월간 경향을 분석해 드릴게요.";

    private final InsightMapper insightMapper;
    private final PeriodInsightAdvisor periodInsightAdvisor;
    private final GmsInsightAdvisor gmsInsightAdvisor;
    private final DeficitKeywordResolver deficitKeywordResolver;
    private final StatisticsMapper statisticsMapper;
    private final ObjectMapper objectMapper;

    // 홈·마이페이지용 — 일/주/월 인사이트를 한 번에 반환한다(scope별 독립 캐시).
    public NutritionInsightResponse getInsights(Long userId) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        PeriodEntry daily = ensureDaily(userId, today);
        WeeklyEntry weekly = ensureWeeklyEntry(userId, today);
        PeriodEntry monthly = ensureMonthly(userId, today);

        LocalDateTime generatedAt = Stream.of(daily.updatedAtUtc(), weekly.updatedAtUtc(), monthly.updatedAtUtc())
                .filter(Objects::nonNull)
                .max(LocalDateTime::compareTo)
                .map(this::toSeoulDateTime)
                .orElse(LocalDateTime.now(SEOUL_ZONE));

        return new NutritionInsightResponse(
                daily.text(), weekly.result().getInsight(), monthly.text(), generatedAt);
    }

    // 추천탭용 — weekly row(insight+keywords)를 공유한다(홈·마이페이지와 같은 GMS 호출 결과 재사용, 중복 호출 방지).
    public WeeklyInsight ensureWeekly(Long userId) {
        WeeklyEntry entry = ensureWeeklyEntry(userId, LocalDate.now(SEOUL_ZONE));
        LocalDateTime generatedAt = entry.updatedAtUtc() == null
                ? LocalDateTime.now(SEOUL_ZONE)
                : toSeoulDateTime(entry.updatedAtUtc());
        return new WeeklyInsight(entry.result(), generatedAt);
    }

    // 끼니 분석 완료 직후 daily row를 강제로 다시 생성한다(베스트 에포트 — 실패해도 끼니 분석 결과는 그대로 유지).
    public void regenerateDaily(Long userId) {
        generateDaily(userId, LocalDate.now(SEOUL_ZONE));
    }

    private PeriodEntry ensureDaily(Long userId, LocalDate today) {
        Insight cached = insightMapper.findByUserAndScope(userId, SCOPE_DAILY);
        if (cached != null && isToday(cached, today)) {
            return new PeriodEntry(parseText(cached.getContent()), cached.getUpdatedAt());
        }
        return generateDaily(userId, today);
    }

    private PeriodEntry generateDaily(Long userId, LocalDate today) {
        List<DailySummary> todaySummaries = statisticsMapper.findDailySummaries(userId, today, today.plusDays(1));
        if (todaySummaries.isEmpty()) {
            return new PeriodEntry(NO_DATA_DAILY, null);
        }

        String insight = periodInsightAdvisor.generate("오늘 (" + today + ")", todaySummaries);
        Insight saved = upsertText(userId, SCOPE_DAILY, insight);
        return new PeriodEntry(insight, saved.getUpdatedAt());
    }

    private PeriodEntry ensureMonthly(Long userId, LocalDate today) {
        Insight cached = insightMapper.findByUserAndScope(userId, SCOPE_MONTHLY);
        if (cached != null && isToday(cached, today)) {
            return new PeriodEntry(parseText(cached.getContent()), cached.getUpdatedAt());
        }

        // 오늘 데이터는 아직 진행 중이라 제외하고, 이번 달 1일~어제까지만 본다(end 배타적 — day < today).
        LocalDate monthStart = today.withDayOfMonth(1);
        List<DailySummary> monthSummaries = statisticsMapper.findDailySummaries(userId, monthStart, today);
        if (monthSummaries.isEmpty()) {
            return new PeriodEntry(NO_DATA_MONTHLY, null);
        }

        String label = "이번 달 (" + monthStart + " ~ " + today.minusDays(1) + ")";
        String insight = periodInsightAdvisor.generate(label, monthSummaries);
        Insight saved = upsertText(userId, SCOPE_MONTHLY, insight);
        return new PeriodEntry(insight, saved.getUpdatedAt());
    }

    private WeeklyEntry ensureWeeklyEntry(Long userId, LocalDate today) {
        Insight cached = insightMapper.findByUserAndScope(userId, SCOPE_WEEKLY);
        if (cached != null && isToday(cached, today)) {
            return new WeeklyEntry(parseWeekly(cached.getContent()), cached.getUpdatedAt());
        }

        // 오늘 데이터는 아직 진행 중이라 제외하고, 이번 주 월요일~어제까지만 본다(end 배타적 — day < today).
        LocalDate weekStart = today.with(DayOfWeek.MONDAY);
        List<DailySummary> weekSummaries = statisticsMapper.findDailySummaries(userId, weekStart, today);
        if (weekSummaries.isEmpty()) {
            return new WeeklyEntry(new InsightResult(List.of(), NO_DATA_WEEKLY), null);
        }

        // keywords는 오늘 기준 부족 매크로에서 도출한다(주간 인사이트 창과는 별개 — DeficitKeywordResolver 주석 참고).
        String deficitKeyword = deficitKeywordResolver.resolve(userId);
        InsightResult result = gmsInsightAdvisor.generate(new InsightContext(weekSummaries, deficitKeyword));

        Insight insight = new Insight();
        insight.setUserId(userId);
        insight.setScope(SCOPE_WEEKLY);
        insight.setContent(serializeWeekly(result));
        insight.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        insightMapper.upsert(insight);

        return new WeeklyEntry(result, insight.getUpdatedAt());
    }

    private Insight upsertText(Long userId, String scope, String text) {
        Insight insight = new Insight();
        insight.setUserId(userId);
        insight.setScope(scope);
        insight.setContent(serializeText(text));
        insight.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        insightMapper.upsert(insight);
        return insight;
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

    private String serializeText(String insightText) {
        try {
            return objectMapper.writeValueAsString(Map.of("insight", insightText));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    private String serializeWeekly(InsightResult result) {
        try {
            return objectMapper.writeValueAsString(
                    Map.of("insight", result.getInsight(), "keywords", result.getKeywords()));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    private String parseText(String content) {
        try {
            Map<String, String> parsed = objectMapper.readValue(content, new TypeReference<Map<String, String>>() {});
            return parsed.get("insight");
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    @SuppressWarnings("unchecked")
    private InsightResult parseWeekly(String content) {
        try {
            Map<String, Object> parsed = objectMapper.readValue(content, new TypeReference<Map<String, Object>>() {});
            List<String> keywords = (List<String>) parsed.getOrDefault("keywords", List.of());
            String insight = (String) parsed.get("insight");
            return new InsightResult(keywords, insight);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    private record PeriodEntry(String text, LocalDateTime updatedAtUtc) {}

    private record WeeklyEntry(InsightResult result, LocalDateTime updatedAtUtc) {}

    // 추천탭(RecommendationKeywordService)에 넘기는 weekly row 스냅샷 — insight+keywords와 그 생성 시각(Seoul).
    public record WeeklyInsight(InsightResult result, LocalDateTime generatedAt) {}
}

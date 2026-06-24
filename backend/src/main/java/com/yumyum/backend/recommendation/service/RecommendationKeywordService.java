package com.yumyum.backend.recommendation.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recommendation.ai.GmsInsightAdvisor;
import com.yumyum.backend.recommendation.ai.InsightContext;
import com.yumyum.backend.recommendation.ai.InsightResult;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.recommendation.dto.RecommendationKeywordsResponse;
import com.yumyum.backend.recommendation.domain.Insight;
import com.yumyum.backend.recommendation.mapper.InsightMapper;
import com.yumyum.backend.recommendation.support.DeficitKeywordResolver;
import com.yumyum.backend.recommendation.support.WeeklyBalanceCalculator;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecommendationKeywordService {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");
    private static final String SCOPE_DAILY = "daily";

    private final InsightMapper insightMapper;
    private final GmsInsightAdvisor gmsInsightAdvisor;
    private final StatisticsMapper statisticsMapper;
    private final DeficitKeywordResolver deficitKeywordResolver;
    private final UserMapper userMapper;
    private final WeeklyBalanceCalculator weeklyBalanceCalculator;
    private final ObjectMapper objectMapper;

    // 오늘 추천 키워드 + 지난 7일 인사이트 + 이번 주 영양 밸런스를 반환한다.
    // keywords·insight는 하루 1회만 GMS로 생성해 캐싱하고, balance는 현재 주간 기록으로 매 호출 산출한다
    // (당일 식사 추가가 즉시 반영돼야 하므로 캐시하지 않는다).
    public RecommendationKeywordsResponse getKeywords(Long userId) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        // balance용 지난 7일 통계·사용자 목표는 캐시 적중 여부와 무관하게 항상 조회한다.
        List<DailySummary> last7Days = statisticsMapper.findDailySummaries(
                userId, today.minusDays(6), today);
        List<NutritionBalanceItem> balance =
                weeklyBalanceCalculator.compute(userMapper.findById(userId), last7Days);

        Insight cached = insightMapper.findByUserAndScope(userId, SCOPE_DAILY);
        if (cached != null && isToday(cached, today)) {
            return toResponse(cached, balance);
        }

        // GMS 호출은 트랜잭션 밖에서 수행한다(§9 챗봇과 동일 — 느린 외부 호출을 짧은 DB 트랜잭션과 분리).
        String deficitKeyword = deficitKeywordResolver.resolve(userId);
        InsightResult result = gmsInsightAdvisor.generate(new InsightContext(last7Days, deficitKeyword));

        // 캐시 upsert는 단일 statement라 별도 트랜잭션 경계가 필요 없다.
        // updated_at은 DB의 ON UPDATE CURRENT_TIMESTAMP(UTC)로 채워지므로, 응답에 쓸 근사치도
        // 같은 UTC 기준으로 잡아야 한다 — 여기서 Seoul 시각을 넣으면 캐시 히트로 다시 읽었을 때와
        // generated_at이 9시간 어긋나는 값을 반환하게 된다.
        Insight insight = new Insight();
        insight.setUserId(userId);
        insight.setScope(SCOPE_DAILY);
        insight.setContent(serialize(result));
        insight.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        insightMapper.upsert(insight);

        return toResponse(insight, balance);
    }

    // datasource가 serverTimezone=UTC라 DB에서 읽은(또는 위에서 UTC로 채운) updated_at은 UTC 시각이다.
    // Seoul 날짜 경계로 변환해 비교해야 자정 부근에서 하루 차이로 잘못 캐시 적중하는 것을 막는다.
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

    private String serialize(InsightResult result) {
        try {
            return objectMapper.writeValueAsString(
                    Map.of("keywords", result.getKeywords(), "insight", result.getInsight()));
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }
    }

    @SuppressWarnings("unchecked")
    private RecommendationKeywordsResponse toResponse(Insight insight, List<NutritionBalanceItem> balance) {
        Map<String, Object> content;
        try {
            content = objectMapper.readValue(insight.getContent(), new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.AI_RESPONSE_FAILED);
        }

        return new RecommendationKeywordsResponse(
                (List<String>) content.get("keywords"),
                (String) content.get("insight"),
                balance,
                toSeoulDateTime(insight.getUpdatedAt()));
    }
}

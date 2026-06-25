package com.yumyum.backend.recommendation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recommendation.ai.GmsInsightAdvisor;
import com.yumyum.backend.recommendation.ai.InsightResult;
import com.yumyum.backend.recommendation.ai.PeriodInsightAdvisor;
import com.yumyum.backend.recommendation.domain.Insight;
import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.mapper.InsightMapper;
import com.yumyum.backend.recommendation.support.DeficitKeywordResolver;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InsightServiceTest {

    @Mock InsightMapper insightMapper;
    @Mock PeriodInsightAdvisor periodInsightAdvisor;
    @Mock GmsInsightAdvisor gmsInsightAdvisor;
    @Mock DeficitKeywordResolver deficitKeywordResolver;
    @Mock StatisticsMapper statisticsMapper;

    private InsightService service;

    @BeforeEach
    void setUp() {
        // ObjectMapper는 직렬화·역직렬화 동작을 그대로 검증하기 위해 실제 인스턴스를 쓴다.
        service = new InsightService(
                insightMapper, periodInsightAdvisor, gmsInsightAdvisor, deficitKeywordResolver,
                statisticsMapper, new ObjectMapper());
    }

    // ── getInsights (daily/weekly/monthly 한 번에) ──────────────────────────

    @Test
    @DisplayName("getInsights — 세 scope 모두 오늘 캐시 있음 → GMS 미호출, 캐시 반환")
    void getInsights_allCachedToday() {
        stubCached(insightMapper, "daily", "{\"insight\":\"오늘\"}");
        stubCached(insightMapper, "weekly", "{\"insight\":\"주간\",\"keywords\":[\"고단백\"]}");
        stubCached(insightMapper, "monthly", "{\"insight\":\"월간\"}");

        NutritionInsightResponse response = service.getInsights(1L);

        assertThat(response.getDaily()).isEqualTo("오늘");
        assertThat(response.getWeekly()).isEqualTo("주간");
        assertThat(response.getMonthly()).isEqualTo("월간");
        verify(periodInsightAdvisor, never()).generate(any(), any());
        verify(gmsInsightAdvisor, never()).generate(any());
        verify(insightMapper, never()).upsert(any());
    }

    // ── daily ──────────────────────────────────────────────────────────────

    @Test
    @DisplayName("daily 캐시 없음 + 오늘 기록 있음 → GMS 호출 후 upsert")
    void daily_cacheMiss_generates() {
        when(insightMapper.findByUserAndScope(1L, "daily")).thenReturn(null);
        when(insightMapper.findByUserAndScope(1L, "weekly")).thenReturn(null);
        when(insightMapper.findByUserAndScope(1L, "monthly")).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());
        when(statisticsMapper.findDailySummaries(eq(1L), eq(LocalDate.now(SEOUL)), eq(LocalDate.now(SEOUL).plusDays(1))))
                .thenReturn(List.of(summary()));
        when(periodInsightAdvisor.generate(anyString(), any())).thenReturn("오늘 좋아요");

        NutritionInsightResponse response = service.getInsights(1L);

        assertThat(response.getDaily()).isEqualTo("오늘 좋아요");
        verify(insightMapper).upsert(argThatScope("daily"));
    }

    @Test
    @DisplayName("daily 기록 전혀 없음 → GMS·upsert 미호출, 안내 문구")
    void daily_noData() {
        when(insightMapper.findByUserAndScope(any(), any())).thenReturn(null);
        when(statisticsMapper.findDailySummaries(any(), any(), any())).thenReturn(List.of());

        NutritionInsightResponse response = service.getInsights(1L);

        assertThat(response.getDaily()).contains("기록");
        verify(periodInsightAdvisor, never()).generate(any(), any());
    }

    @Test
    @DisplayName("regenerateDaily — 캐시 조회 없이 항상 GMS로 다시 생성한다(끼니 분석 완료 트리거)")
    void regenerateDaily_bypassesFreshCache() {
        when(statisticsMapper.findDailySummaries(eq(1L), eq(LocalDate.now(SEOUL)), eq(LocalDate.now(SEOUL).plusDays(1))))
                .thenReturn(List.of(summary()));
        when(periodInsightAdvisor.generate(anyString(), any())).thenReturn("새로 반영됨");

        service.regenerateDaily(1L);

        verify(periodInsightAdvisor, times(1)).generate(anyString(), any());
        verify(insightMapper, never()).findByUserAndScope(any(), any());
        verify(insightMapper).upsert(argThatScope("daily"));
    }

    // ── weekly ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("weekly 캐시 없음 + 이번 주(어제까지) 기록 있음 → GMS 호출 후 upsert, keywords 포함")
    void weekly_cacheMiss_generates() {
        when(insightMapper.findByUserAndScope(any(), any())).thenReturn(null);
        when(statisticsMapper.findDailySummaries(any(), any(), any())).thenReturn(List.of(summary()));
        when(deficitKeywordResolver.resolve(1L)).thenReturn("고단백");
        when(gmsInsightAdvisor.generate(any()))
                .thenReturn(new InsightResult(List.of("고단백", "두부"), "이번 주 부족해요"));

        InsightService.WeeklyInsight weekly = service.ensureWeekly(1L);

        assertThat(weekly.result().getInsight()).isEqualTo("이번 주 부족해요");
        assertThat(weekly.result().getKeywords()).containsExactly("고단백", "두부");
        verify(insightMapper).upsert(argThatScope("weekly"));
    }

    @Test
    @DisplayName("weekly 이번 주 기록 없음(월요일 등) → GMS 미호출, keywords 빈 배열, 안내 문구")
    void weekly_noData() {
        when(insightMapper.findByUserAndScope(any(), any())).thenReturn(null);
        when(statisticsMapper.findDailySummaries(any(), any(), any())).thenReturn(List.of());

        InsightService.WeeklyInsight weekly = service.ensureWeekly(1L);

        assertThat(weekly.result().getInsight()).contains("기록");
        assertThat(weekly.result().getKeywords()).isEmpty();
        verify(gmsInsightAdvisor, never()).generate(any());
        verify(insightMapper, never()).upsert(any());
    }

    @Test
    @DisplayName("weekly GMS 실패 → 예외 전파, upsert 미호출")
    void weekly_gmsFails() {
        when(insightMapper.findByUserAndScope(any(), any())).thenReturn(null);
        when(statisticsMapper.findDailySummaries(any(), any(), any())).thenReturn(List.of(summary()));
        when(deficitKeywordResolver.resolve(1L)).thenReturn(null);
        when(gmsInsightAdvisor.generate(any()))
                .thenThrow(new BusinessException(ErrorCode.AI_RESPONSE_FAILED));

        assertThatThrownBy(() -> service.ensureWeekly(1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);

        verify(insightMapper, never()).upsert(any());
    }

    // ── monthly ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("monthly 기록 전혀 없음 → GMS·upsert 미호출, 안내 문구")
    void monthly_noData() {
        when(insightMapper.findByUserAndScope(any(), any())).thenReturn(null);
        when(statisticsMapper.findDailySummaries(any(), any(), any())).thenReturn(List.of());

        NutritionInsightResponse response = service.getInsights(1L);

        assertThat(response.getMonthly()).contains("기록");
    }

    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");

    private void stubCached(InsightMapper mapper, String scope, String content) {
        Insight cached = new Insight();
        cached.setUserId(1L);
        cached.setScope(scope);
        cached.setContent(content);
        cached.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        when(mapper.findByUserAndScope(1L, scope)).thenReturn(cached);
    }

    private Insight argThatScope(String scope) {
        return org.mockito.ArgumentMatchers.argThat(i -> i != null && scope.equals(i.getScope()));
    }

    private DailySummary summary() {
        DailySummary s = new DailySummary();
        s.setDay(LocalDate.now(SEOUL));
        s.setKcalTotal(1800);
        s.setCarbG(200f);
        s.setProteinG(60f);
        s.setFatG(50f);
        return s;
    }
}

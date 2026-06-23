package com.yumyum.backend.recommendation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recommendation.ai.NutritionInsightAdvisor;
import com.yumyum.backend.recommendation.ai.NutritionInsightResult;
import com.yumyum.backend.recommendation.domain.Insight;
import com.yumyum.backend.recommendation.dto.NutritionInsightResponse;
import com.yumyum.backend.recommendation.mapper.InsightMapper;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NutritionInsightServiceTest {

    @Mock InsightMapper insightMapper;
    @Mock NutritionInsightAdvisor nutritionInsightAdvisor;
    @Mock StatisticsMapper statisticsMapper;

    private NutritionInsightService service;

    @BeforeEach
    void setUp() {
        // ObjectMapper는 직렬화·역직렬화 동작을 그대로 검증하기 위해 실제 인스턴스를 쓴다.
        service = new NutritionInsightService(
                insightMapper, nutritionInsightAdvisor, statisticsMapper, new ObjectMapper());
    }

    // 오늘(Asia/Seoul) 갱신된 캐시가 있으면 GMS를 호출하지 않고 캐시 내용을 그대로 반환한다.
    @Test
    @DisplayName("오늘 캐시 있음 → GMS 미호출, 캐시 반환")
    void getInsight_cachedToday() {
        Insight cached = new Insight();
        cached.setUserId(1L);
        cached.setScope("nutrition");
        cached.setContent("{\"daily\":\"오늘\",\"weekly\":\"주간\",\"monthly\":\"월간\"}");
        cached.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        when(insightMapper.findByUserAndScope(1L, "nutrition")).thenReturn(cached);

        NutritionInsightResponse response = service.getInsight(1L);

        assertThat(response.getDaily()).isEqualTo("오늘");
        assertThat(response.getWeekly()).isEqualTo("주간");
        assertThat(response.getMonthly()).isEqualTo("월간");
        verify(nutritionInsightAdvisor, never()).generate(any());
        verify(insightMapper, never()).upsert(any());
    }

    // 캐시가 없고 기록이 있으면 GMS로 생성하고 결과를 캐시에 저장한다.
    @Test
    @DisplayName("캐시 없음 + 기록 있음 → GMS 호출 후 upsert")
    void getInsight_cacheMiss_generates() {
        when(insightMapper.findByUserAndScope(1L, "nutrition")).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any()))
                .thenReturn(List.of(summaryToday()));
        when(nutritionInsightAdvisor.generate(any()))
                .thenReturn(new NutritionInsightResult("D", "W", "M"));

        NutritionInsightResponse response = service.getInsight(1L);

        assertThat(response.getDaily()).isEqualTo("D");
        assertThat(response.getMonthly()).isEqualTo("M");
        verify(insightMapper).upsert(any());
    }

    // 전 기간 기록이 없으면 GMS·캐시 없이 안내 문구를 반환한다.
    @Test
    @DisplayName("기록 전혀 없음 → GMS·upsert 미호출, 안내 문구")
    void getInsight_noData() {
        when(insightMapper.findByUserAndScope(1L, "nutrition")).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());

        NutritionInsightResponse response = service.getInsight(1L);

        assertThat(response.getDaily()).contains("기록");
        assertThat(response.getWeekly()).contains("기록");
        assertThat(response.getMonthly()).contains("기록");
        verify(nutritionInsightAdvisor, never()).generate(any());
        verify(insightMapper, never()).upsert(any());
    }

    // GMS 호출이 실패하면 예외가 그대로 전파되고 캐시에 저장하지 않는다.
    @Test
    @DisplayName("GMS 실패 → 예외 전파, upsert 미호출")
    void getInsight_gmsFails() {
        when(insightMapper.findByUserAndScope(1L, "nutrition")).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any()))
                .thenReturn(List.of(summaryToday()));
        when(nutritionInsightAdvisor.generate(any()))
                .thenThrow(new BusinessException(ErrorCode.AI_RESPONSE_FAILED));

        assertThatThrownBy(() -> service.getInsight(1L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);

        verify(insightMapper, never()).upsert(any());
    }

    private DailySummary summaryToday() {
        DailySummary s = new DailySummary();
        s.setDay(LocalDate.now(ZoneId.of("Asia/Seoul")));
        s.setKcalTotal(1800);
        s.setCarbG(200f);
        s.setProteinG(60f);
        s.setFatG(50f);
        return s;
    }
}

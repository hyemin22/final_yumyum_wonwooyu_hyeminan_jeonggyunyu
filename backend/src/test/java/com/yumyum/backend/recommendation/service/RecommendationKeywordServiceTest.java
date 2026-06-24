package com.yumyum.backend.recommendation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.common.exception.BusinessException;
import com.yumyum.backend.common.exception.ErrorCode;
import com.yumyum.backend.recommendation.ai.GmsInsightAdvisor;
import com.yumyum.backend.recommendation.ai.InsightResult;
import com.yumyum.backend.recommendation.domain.Insight;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.recommendation.dto.RecommendationKeywordsResponse;
import com.yumyum.backend.recommendation.mapper.InsightMapper;
import com.yumyum.backend.recommendation.support.DeficitKeywordResolver;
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
class RecommendationKeywordServiceTest {

    @Mock InsightMapper insightMapper;
    @Mock GmsInsightAdvisor gmsInsightAdvisor;
    @Mock StatisticsMapper statisticsMapper;
    @Mock DeficitKeywordResolver deficitKeywordResolver;
    @Mock UserMapper userMapper;

    private RecommendationKeywordService keywordService;

    @BeforeEach
    void setUp() {
        // ObjectMapper·WeeklyBalanceCalculator는 직렬화·산출 동작을 그대로 검증하기 위해 실제 인스턴스를 쓴다.
        keywordService = new RecommendationKeywordService(
                insightMapper, gmsInsightAdvisor, statisticsMapper,
                deficitKeywordResolver, userMapper, new WeeklyBalanceCalculator(), new ObjectMapper());
    }

    // 오늘(Asia/Seoul) 갱신된 캐시가 있으면 GMS를 호출하지 않고 캐시 내용을 그대로 반환한다.
    @Test
    @DisplayName("오늘 캐시 있음 → GMS 미호출, 캐시 내용 반환")
    void getKeywords_오늘캐시있음_GMS미호출() {
        Insight cached = new Insight();
        cached.setUserId(1L);
        cached.setScope("daily");
        cached.setContent("{\"keywords\":[\"고단백\"],\"insight\":\"단백질이 부족해요\"}");
        cached.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        when(insightMapper.findByUserAndScope(1L, "daily")).thenReturn(cached);

        RecommendationKeywordsResponse response = keywordService.getKeywords(1L);

        assertThat(response.getKeywords()).containsExactly("고단백");
        assertThat(response.getInsight()).isEqualTo("단백질이 부족해요");
        verify(gmsInsightAdvisor, never()).generate(any());
        verify(insightMapper, never()).upsert(any());
    }

    // 캐시가 없으면 7일 통계와 부족 키워드를 모아 GMS를 호출하고, 결과를 캐시에 저장한다.
    @Test
    @DisplayName("캐시 없음 → GMS 호출 후 upsert")
    void getKeywords_캐시없음_GMS호출후upsert() {
        when(insightMapper.findByUserAndScope(1L, "daily")).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());
        when(deficitKeywordResolver.resolve(1L)).thenReturn("고단백");
        when(gmsInsightAdvisor.generate(any()))
                .thenReturn(new InsightResult(List.of("고단백", "두부"), "단백질이 부족해요"));

        RecommendationKeywordsResponse response = keywordService.getKeywords(1L);

        assertThat(response.getKeywords()).containsExactly("고단백", "두부");
        assertThat(response.getInsight()).isEqualTo("단백질이 부족해요");
        verify(insightMapper).upsert(any());
    }

    // 캐시가 어제(Asia/Seoul 기준) 갱신된 것이면 만료된 것으로 보고 다시 생성한다.
    @Test
    @DisplayName("캐시 만료(어제) → GMS 재호출")
    void getKeywords_캐시만료_GMS재호출() {
        Insight stale = new Insight();
        stale.setContent("{\"keywords\":[\"old\"],\"insight\":\"old\"}");
        stale.setUpdatedAt(LocalDateTime.now(ZoneId.of("Asia/Seoul")).minusDays(1)
                .atZone(ZoneId.of("Asia/Seoul")).withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime());
        when(insightMapper.findByUserAndScope(1L, "daily")).thenReturn(stale);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());
        when(deficitKeywordResolver.resolve(1L)).thenReturn(null);
        when(gmsInsightAdvisor.generate(any()))
                .thenReturn(new InsightResult(List.of("새키워드"), "새 인사이트"));

        RecommendationKeywordsResponse response = keywordService.getKeywords(1L);

        assertThat(response.getKeywords()).containsExactly("새키워드");
        verify(gmsInsightAdvisor).generate(any());
        verify(insightMapper).upsert(any());
    }

    // GMS 호출이 실패하면 예외가 그대로 전파되고 캐시에는 저장되지 않는다.
    @Test
    @DisplayName("GMS 실패 → 예외 전파, upsert 미호출")
    void getKeywords_GMS실패_upsert미호출() {
        when(insightMapper.findByUserAndScope(1L, "daily")).thenReturn(null);
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any())).thenReturn(List.of());
        when(deficitKeywordResolver.resolve(1L)).thenReturn(null);
        when(gmsInsightAdvisor.generate(any()))
                .thenThrow(new BusinessException(ErrorCode.AI_RESPONSE_FAILED));

        assertThatThrownBy(() -> keywordService.getKeywords(1L))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.AI_RESPONSE_FAILED);

        verify(insightMapper, never()).upsert(any());
    }

    // 목표·지난 7일 기록이 있으면 탄·단·지 밸런스를 산출해 응답에 포함한다(캐시 적중 경로로 GMS 분리).
    @Test
    @DisplayName("목표·기록 있음 → 탄·단·지 balance 산출 포함")
    void getKeywords_balance_산출포함() {
        Insight cached = new Insight();
        cached.setContent("{\"keywords\":[\"고단백\"],\"insight\":\"단백질이 부족해요\"}");
        cached.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        when(insightMapper.findByUserAndScope(1L, "daily")).thenReturn(cached);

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
        verify(gmsInsightAdvisor, never()).generate(any());
    }
}

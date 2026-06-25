package com.yumyum.backend.recommendation.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeficitKeywordResolverTest {

    @Mock UserMapper userMapper;
    @Mock StatisticsMapper statisticsMapper;
    @InjectMocks DeficitKeywordResolver resolver;

    // 목표(target_kcal·매크로 퍼센트)가 하나라도 비어 있으면 부족분을 계산할 수 없어 null을 반환한다.
    @Test
    @DisplayName("목표 미설정 → null")
    void resolve_목표미설정_null() {
        when(userMapper.findById(1L)).thenReturn(new User());

        String keyword = resolver.resolve(1L);

        assertThat(keyword).isNull();
    }

    // soft-delete 등으로 사용자를 찾을 수 없으면 콜드스타트와 동일하게 null을 반환한다.
    @Test
    @DisplayName("사용자 없음 → null")
    void resolve_사용자없음_null() {
        when(userMapper.findById(1L)).thenReturn(null);

        String keyword = resolver.resolve(1L);

        assertThat(keyword).isNull();
    }

    // 목표는 있지만 오늘 일간 통계가 없으면(미기록) null을 반환한다.
    @Test
    @DisplayName("오늘 기록 없음 → null")
    void resolve_오늘기록없음_null() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummary(any(), any()))
                .thenReturn(null);

        String keyword = resolver.resolve(1L);

        assertThat(keyword).isNull();
    }

    // 목표 그램(탄250/단125/지55.6g) 대비 부족률이 가장 큰 매크로(단백질)의 키워드를 반환한다.
    @Test
    @DisplayName("단백질 부족률이 가장 큼 → 고단백")
    void resolve_단백질부족최대_고단백() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummary(any(), any()))
                .thenReturn(dailySummary(100f, 10f, 50f));

        String keyword = resolver.resolve(1L);

        assertThat(keyword).isEqualTo(DeficitKeywordResolver.KEYWORD_PROTEIN);
    }

    // 모든 매크로를 목표치 이상 섭취했으면 부족분이 없어 null을 반환한다(폴백 유도).
    @Test
    @DisplayName("모든 매크로 목표 충족 → null")
    void resolve_모두충족_null() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummary(any(), any()))
                .thenReturn(dailySummary(300f, 200f, 100f));

        String keyword = resolver.resolve(1L);

        assertThat(keyword).isNull();
    }

    // 부족률이 동률이면 carb > protein > fat 순으로 결정적으로 고른다.
    @Test
    @DisplayName("부족률 동률 → carb 우선")
    void resolve_동률_carb우선() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        // 목표 대비 정확히 절반씩 섭취 → 세 매크로 모두 부족률 0.5로 동률
        when(statisticsMapper.findDailySummary(any(), any()))
                .thenReturn(dailySummary(125f, 62.5f, 27.8f));

        String keyword = resolver.resolve(1L);

        assertThat(keyword).isEqualTo(DeficitKeywordResolver.KEYWORD_CARB);
    }

    // resolveMacro()는 레시피 매칭(매크로 함량 필터)이 쓰는 enum을 반환한다 — resolve()는 이 값의 키워드로 위임한다.
    @Test
    @DisplayName("resolveMacro → 단백질 부족률 최대 시 DeficitMacro.PROTEIN")
    void resolveMacro_단백질부족최대_PROTEIN() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummary(any(), any()))
                .thenReturn(dailySummary(100f, 10f, 50f));

        DeficitMacro macro = resolver.resolveMacro(1L);

        assertThat(macro).isEqualTo(DeficitMacro.PROTEIN);
    }

    // 콜드스타트(목표 미설정)에서도 resolveMacro()는 resolve()와 동일하게 null을 반환한다.
    @Test
    @DisplayName("resolveMacro → 목표 미설정 시 null")
    void resolveMacro_목표미설정_null() {
        when(userMapper.findById(1L)).thenReturn(new User());

        DeficitMacro macro = resolver.resolveMacro(1L);

        assertThat(macro).isNull();
    }

    // 모든 매크로를 충족했으면 resolveMacro()도 null을 반환해 폴백을 유도한다.
    @Test
    @DisplayName("resolveMacro → 모든 매크로 목표 충족 시 null")
    void resolveMacro_모두충족_null() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummary(any(), any()))
                .thenReturn(dailySummary(300f, 200f, 100f));

        DeficitMacro macro = resolver.resolveMacro(1L);

        assertThat(macro).isNull();
    }

    // resolveMacro7Day()는 최근 7일 평균 섭취 기준으로 부족 매크로를 구한다(레시피 매칭/recommendations가 사용).
    @Test
    @DisplayName("resolveMacro7Day → 최근 7일 평균 단백질 부족률 최대 시 PROTEIN")
    void resolveMacro7Day_단백질부족최대_PROTEIN() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any()))
                .thenReturn(List.of(
                        dailySummary(100f, 10f, 50f),
                        dailySummary(100f, 10f, 50f)));

        DeficitMacro macro = resolver.resolveMacro7Day(1L);

        assertThat(macro).isEqualTo(DeficitMacro.PROTEIN);
    }

    // 이번 주 기록이 전혀 없으면(콜드스타트) null을 반환해 폴백을 유도한다.
    @Test
    @DisplayName("resolveMacro7Day → 이번 주 기록 없음 시 null")
    void resolveMacro7Day_기록없음_null() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any()))
                .thenReturn(List.of());

        DeficitMacro macro = resolver.resolveMacro7Day(1L);

        assertThat(macro).isNull();
    }

    // 콜드스타트(목표 미설정)면 통계 조회 없이 바로 null을 반환한다.
    @Test
    @DisplayName("resolveMacro7Day → 목표 미설정 시 null")
    void resolveMacro7Day_목표미설정_null() {
        when(userMapper.findById(1L)).thenReturn(new User());

        DeficitMacro macro = resolver.resolveMacro7Day(1L);

        assertThat(macro).isNull();
    }

    // 기록일 수로 나눈 평균과 비교한다 — 기록이 적은 날(빈 날)을 0으로 끼우지 않는다.
    @Test
    @DisplayName("resolveMacro7Day → 기록 2일치 평균으로 비교(빈 날 0 끼움 없음)")
    void resolveMacro7Day_평균계산_기록일수로나눔() {
        when(userMapper.findById(1L)).thenReturn(goalUser());
        // 목표 그램(탄250/단125/지55.6g)의 절반씩 평균 섭취 → 세 매크로 모두 부족률 동률 → carb 우선
        when(statisticsMapper.findDailySummaries(eq(1L), any(), any()))
                .thenReturn(List.of(
                        dailySummary(125f, 62.5f, 27.8f),
                        dailySummary(125f, 62.5f, 27.8f)));

        DeficitMacro macro = resolver.resolveMacro7Day(1L);

        assertThat(macro).isEqualTo(DeficitMacro.CARB);
    }

    private User goalUser() {
        User user = new User();
        user.setTargetKcal(2000);
        user.setMacroCarbPct(50);
        user.setMacroProteinPct(25);
        user.setMacroFatPct(25);
        return user;
    }

    private DailySummary dailySummary(float carbG, float proteinG, float fatG) {
        DailySummary summary = new DailySummary();
        summary.setCarbG(carbG);
        summary.setProteinG(proteinG);
        summary.setFatG(fatG);
        return summary;
    }
}

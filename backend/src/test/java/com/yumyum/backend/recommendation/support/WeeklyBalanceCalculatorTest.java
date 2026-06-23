package com.yumyum.backend.recommendation.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.statistics.domain.DailySummary;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class WeeklyBalanceCalculatorTest {

    private final WeeklyBalanceCalculator calculator = new WeeklyBalanceCalculator();

    // 목표 2000kcal·탄50/단30/지20% → 목표 g 탄250·단150·지≈44.4.
    // 부족(<70)·충분(≥100)·보통(70~99) 세 상태가 각각 나오는 값으로 검증한다.
    @Test
    @DisplayName("탄·단·지 달성률·상태 산출")
    void compute_returnsPercentAndStatus() {
        User user = goalUser(2000, 50, 30, 20);
        DailySummary day = summary(125f, 150f, 31f); // 50%/100%/≈70%

        List<NutritionBalanceItem> result = calculator.compute(user, List.of(day));

        assertThat(result)
                .extracting(NutritionBalanceItem::getLabel, NutritionBalanceItem::getPercent, NutritionBalanceItem::getStatus)
                .containsExactly(
                        tuple("탄수화물", 50, "부족"),
                        tuple("단백질", 100, "충분"),
                        tuple("지방", 70, "보통"));
    }

    // 평균은 기록일 수로 나눈다 — 2일 기록이면 합계의 절반이 일평균이 된다.
    @Test
    @DisplayName("여러 날 기록 → 기록일 수로 나눈 일평균으로 산출")
    void compute_averagesOverRecordedDays() {
        User user = goalUser(2000, 50, 30, 20);
        List<DailySummary> days = List.of(
                summary(250f, 150f, 44f),
                summary(0f, 0f, 0f)); // 평균 탄125(50%)·단75(50%)·지22(≈50%)

        List<NutritionBalanceItem> result = calculator.compute(user, days);

        assertThat(result)
                .extracting(NutritionBalanceItem::getLabel, NutritionBalanceItem::getStatus)
                .containsExactly(
                        tuple("탄수화물", "부족"),
                        tuple("단백질", "부족"),
                        tuple("지방", "부족"));
    }

    // 70%는 보통, 69%는 부족 — 경계 검증(단백질만 보면 됨).
    @Test
    @DisplayName("임계값 경계 — 70%=보통, 그 미만=부족")
    void compute_thresholdBoundary() {
        User user = goalUser(2000, 50, 30, 20); // 단백 목표 150g

        assertThat(calculator.compute(user, List.of(summary(0f, 105f, 0f))))  // 70%
                .filteredOn(item -> item.getLabel().equals("단백질"))
                .extracting(NutritionBalanceItem::getStatus)
                .containsExactly("보통");

        assertThat(calculator.compute(user, List.of(summary(0f, 103f, 0f))))  // ≈68.7%→69
                .filteredOn(item -> item.getLabel().equals("단백질"))
                .extracting(NutritionBalanceItem::getStatus)
                .containsExactly("부족");
    }

    @Test
    @DisplayName("목표 미설정 → 빈 배열")
    void compute_noGoal_returnsEmpty() {
        User noGoal = new User(); // target_kcal·macro_* 모두 null

        assertThat(calculator.compute(noGoal, List.of(summary(100f, 100f, 100f)))).isEmpty();
    }

    @Test
    @DisplayName("기록 없음 → 빈 배열")
    void compute_noRecords_returnsEmpty() {
        assertThat(calculator.compute(goalUser(2000, 50, 30, 20), List.of())).isEmpty();
    }

    @Test
    @DisplayName("user null → 빈 배열")
    void compute_nullUser_returnsEmpty() {
        assertThat(calculator.compute(null, List.of(summary(100f, 100f, 100f)))).isEmpty();
    }

    private User goalUser(int targetKcal, int carbPct, int proteinPct, int fatPct) {
        User user = new User();
        user.setTargetKcal(targetKcal);
        user.setMacroCarbPct(carbPct);
        user.setMacroProteinPct(proteinPct);
        user.setMacroFatPct(fatPct);
        return user;
    }

    private DailySummary summary(float carbG, float proteinG, float fatG) {
        DailySummary s = new DailySummary();
        s.setCarbG(carbG);
        s.setProteinG(proteinG);
        s.setFatG(fatG);
        return s;
    }
}

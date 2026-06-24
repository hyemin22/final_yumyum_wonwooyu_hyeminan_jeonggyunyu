package com.yumyum.backend.statistics.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.statistics.query.NutritionAggregate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class BalanceScoreCalculatorTest {

    private final BalanceScoreCalculator calculator =
            new BalanceScoreCalculator();

    // 목표 칼로리와 목표 영양소 비율을 정확히 충족하면 만점을 반환한다.
    @Test
    @DisplayName("목표 칼로리와 탄단지 비율 충족 → 100점")
    void calculate_exactGoal_returns100() {
        User user = goalUser(2000, 50, 25, 25);
        NutritionAggregate nutrition =
                nutrition(1, 2000, 250f, 125f, 55.55556f);

        Integer score = calculator.calculate(nutrition, user);

        assertThat(score).isEqualTo(100);
    }

    // 식사 기록이 없으면 목표가 있어도 점수를 계산하지 않는다.
    @Test
    @DisplayName("완료 식사 없음 → 점수 null")
    void calculate_noMeals_returnsNull() {
        Integer score = calculator.calculate(
                nutrition(0, 0, 0, 0, 0),
                goalUser(2000, 50, 25, 25));

        assertThat(score).isNull();
    }

    // 목표 중 하나라도 설정되지 않았으면 목표 비교 점수를 계산하지 않는다.
    @Test
    @DisplayName("목표 미설정 → 점수 null")
    void calculate_incompleteGoal_returnsNull() {
        User user = new User();
        user.setTargetKcal(2000);

        Integer score = calculator.calculate(
                nutrition(1, 1800, 200, 100, 50),
                user);

        assertThat(score).isNull();
    }

    // 목표 편차가 허용 범위를 넘더라도 최종 점수는 0 미만으로 내려가지 않는다.
    @Test
    @DisplayName("목표와 큰 편차 → 0점 아래로 내려가지 않음")
    void calculate_largeDifference_clampsAtZero() {
        Integer score = calculator.calculate(
                nutrition(1, 5000, 0, 0, 500),
                goalUser(1200, 70, 20, 10));

        assertThat(score).isBetween(0, 100);
    }

    // 총 칼로리가 달라도 매크로 비율이 동일하면 균형 점수가 같아야 한다.
    @Test
    @DisplayName("같은 매크로 비율 + 다른 총 칼로리 → 균형 점수 동일")
    void calculate_sameMacroRatioDifferentKcal_returnsSameScore() {
        User user = goalUser(2000, 50, 25, 25);
        // 목표의 절반 칼로리지만 비율은 동일
        NutritionAggregate small =
                nutrition(1, 1000, 125f, 62.5f, 27.78f);
        // 목표의 두 배 칼로리지만 비율은 동일
        NutritionAggregate large =
                nutrition(1, 4000, 500f, 250f, 111.11f);

        assertThat(calculator.calculate(small, user))
                .isEqualTo(calculator.calculate(large, user));
    }

    // 같은 칼로리라도 매크로 비율이 다르면 균형 점수가 달라야 한다.
    @Test
    @DisplayName("같은 칼로리 + 다른 매크로 비율 → 균형 점수 상이")
    void calculate_sameKcalDifferentMacroRatio_returnsDifferentScore() {
        User user = goalUser(2000, 50, 25, 25);
        // 목표 비율에 정확히 부합 → 만점
        NutritionAggregate perfect =
                nutrition(1, 2000, 250f, 125f, 55.55556f);
        // 탄수화물 과다, 단백질·지방 부족 → 감점
        NutritionAggregate imbalanced =
                nutrition(1, 2000, 400f, 40f, 22.2f);

        assertThat(calculator.calculate(perfect, user))
                .isGreaterThan(calculator.calculate(imbalanced, user));
    }

    // 계산 테스트에 사용할 사용자 목표를 구성한다.
    private User goalUser(
            int targetKcal,
            int carbPct,
            int proteinPct,
            int fatPct) {
        User user = new User();
        user.setTargetKcal(targetKcal);
        user.setMacroCarbPct(carbPct);
        user.setMacroProteinPct(proteinPct);
        user.setMacroFatPct(fatPct);
        return user;
    }

    // 계산 테스트에 사용할 일간 영양 합계를 구성한다.
    private NutritionAggregate nutrition(
            int mealCount,
            int kcal,
            float carbG,
            float proteinG,
            float fatG) {
        NutritionAggregate nutrition = new NutritionAggregate();
        nutrition.setMealCount(mealCount);
        nutrition.setKcalTotal(kcal);
        nutrition.setCarbG(carbG);
        nutrition.setProteinG(proteinG);
        nutrition.setFatG(fatG);
        return nutrition;
    }
}

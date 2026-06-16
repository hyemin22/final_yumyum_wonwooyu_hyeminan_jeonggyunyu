package com.yumyum.backend.statistics.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.statistics.query.NutritionAggregate;
import org.springframework.stereotype.Component;

@Component
public class BalanceScoreCalculator {

    private static final double KCAL_SCORE_WEIGHT = 40;
    private static final double MACRO_SCORE_WEIGHT = 20;
    private static final double KCAL_TOLERANCE_RATIO = 0.5;
    private static final double MACRO_TOLERANCE_PERCENTAGE_POINT = 25;

    // 일간 섭취량과 현재 사용자 목표를 비교해 0~100점의 균형 점수를 계산한다.
    public Integer calculate(NutritionAggregate nutrition, User user) {
        if (nutrition.getMealCount() == 0 || !hasCompleteGoal(user)) {
            return null;
        }

        double carbKcal = nutrition.getCarbG() * 4;
        double proteinKcal = nutrition.getProteinG() * 4;
        double fatKcal = nutrition.getFatG() * 9;
        double macroKcal = carbKcal + proteinKcal + fatKcal;

        double score = calculateKcalScore(
                nutrition.getKcalTotal(), user.getTargetKcal());
        score += calculateMacroScore(
                calculateRatio(carbKcal, macroKcal),
                user.getMacroCarbPct());
        score += calculateMacroScore(
                calculateRatio(proteinKcal, macroKcal),
                user.getMacroProteinPct());
        score += calculateMacroScore(
                calculateRatio(fatKcal, macroKcal),
                user.getMacroFatPct());

        return (int) Math.round(Math.max(0, Math.min(100, score)));
    }

    // 점수 계산에 필요한 목표값이 모두 설정됐는지 확인한다.
    private boolean hasCompleteGoal(User user) {
        return user != null
                && user.getTargetKcal() != null
                && user.getTargetKcal() > 0
                && user.getMacroCarbPct() != null
                && user.getMacroProteinPct() != null
                && user.getMacroFatPct() != null;
    }

    // 영양소 열량이 전체 탄단지 열량에서 차지하는 비율을 계산한다.
    private double calculateRatio(double nutrientKcal, double macroKcal) {
        return macroKcal == 0 ? 0 : nutrientKcal / macroKcal * 100;
    }

    // 목표 칼로리와의 차이를 기준으로 최대 40점을 계산한다.
    private double calculateKcalScore(int actual, int target) {
        double tolerance = target * KCAL_TOLERANCE_RATIO;
        return KCAL_SCORE_WEIGHT
                * Math.max(0, 1 - Math.abs(actual - target) / tolerance);
    }

    // 목표 영양소 비율과의 차이를 기준으로 최대 20점을 계산한다.
    private double calculateMacroScore(double actual, int target) {
        return MACRO_SCORE_WEIGHT * Math.max(
                0,
                1 - Math.abs(actual - target)
                        / MACRO_TOLERANCE_PERCENTAGE_POINT);
    }
}

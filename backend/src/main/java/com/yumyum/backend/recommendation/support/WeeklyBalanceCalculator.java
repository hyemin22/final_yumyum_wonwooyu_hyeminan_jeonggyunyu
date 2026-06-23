package com.yumyum.backend.recommendation.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.recommendation.dto.NutritionBalanceItem;
import com.yumyum.backend.statistics.domain.DailySummary;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

// 이번 주(지난 7일) 탄·단·지 섭취 평균을 사용자 목표 그램과 비교해 달성률·상태를 산출한다.
// - 평균은 기록일 수(recorded days)로 나눈다(통계 월평균 규약과 동일 — 빈 날을 0으로 끼우지 않음).
// - 목표 그램: 목표 kcal × 매크로 비율 ÷ g당 kcal(탄·단 4, 지 9).
// - 목표 미설정·기록 없음이면 빈 배열을 반환해 FE가 카드를 숨기게 한다.
@Component
public class WeeklyBalanceCalculator {

    private static final double CARB_KCAL_PER_G = 4.0;
    private static final double PROTEIN_KCAL_PER_G = 4.0;
    private static final double FAT_KCAL_PER_G = 9.0;

    private static final int SUFFICIENT_PERCENT = 100; // 이상 → 충분
    private static final int MODERATE_PERCENT = 70;    // 이상 → 보통, 미만 → 부족

    public List<NutritionBalanceItem> compute(User user, List<DailySummary> last7Days) {
        if (!hasGoal(user) || last7Days.isEmpty()) {
            return List.of();
        }

        int days = last7Days.size();
        int targetKcal = user.getTargetKcal();

        List<NutritionBalanceItem> items = new ArrayList<>();
        addItem(items, "탄수화물",
                average(last7Days, DailySummary::getCarbG, days),
                targetGrams(targetKcal, user.getMacroCarbPct(), CARB_KCAL_PER_G));
        addItem(items, "단백질",
                average(last7Days, DailySummary::getProteinG, days),
                targetGrams(targetKcal, user.getMacroProteinPct(), PROTEIN_KCAL_PER_G));
        addItem(items, "지방",
                average(last7Days, DailySummary::getFatG, days),
                targetGrams(targetKcal, user.getMacroFatPct(), FAT_KCAL_PER_G));
        return items;
    }

    private void addItem(List<NutritionBalanceItem> items, String label, double avgGrams, double targetGrams) {
        if (targetGrams <= 0) {
            return; // 목표 비율이 0이면 산출 불가 — 해당 영양소는 생략
        }
        int percent = (int) Math.round(avgGrams / targetGrams * 100);
        items.add(new NutritionBalanceItem(label, percent, status(percent)));
    }

    private String status(int percent) {
        if (percent >= SUFFICIENT_PERCENT) {
            return "충분";
        }
        if (percent >= MODERATE_PERCENT) {
            return "보통";
        }
        return "부족";
    }

    private double targetGrams(int targetKcal, int macroPct, double kcalPerGram) {
        return targetKcal * (macroPct / 100.0) / kcalPerGram;
    }

    private double average(List<DailySummary> days, ToDoubleFunction<DailySummary> field, int count) {
        return days.stream().mapToDouble(field).sum() / count;
    }

    private boolean hasGoal(User user) {
        return user != null
                && user.getTargetKcal() != null && user.getTargetKcal() > 0
                && user.getMacroCarbPct() != null
                && user.getMacroProteinPct() != null
                && user.getMacroFatPct() != null;
    }
}

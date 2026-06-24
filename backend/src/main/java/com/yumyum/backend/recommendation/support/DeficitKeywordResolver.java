package com.yumyum.backend.recommendation.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.ToDoubleFunction;

// 섭취 매크로와 목표 그램을 비교해 가장 부족한 매크로를 구한다. 목표 미설정이면 null.
// resolveMacro()는 오늘(1일) 기준, resolveMacro7Day()는 최근 7일 평균 기준이다.
// RecommendationService(레시피 추천 /recommendations)는 resolveMacro7Day()를, RecommendationKeywordService
// (GMS 인사이트 입력 /recommendations/keywords)는 resolve()(오늘 기준 한글 키워드)를 사용한다.
// 홈 화면의 1일 기준 추천(향후 연동)은 resolveMacro()를 재사용한다.
@Component
@RequiredArgsConstructor
public class DeficitKeywordResolver {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");
    private static final int WEEKLY_WINDOW_DAYS = 7;

    public static final String KEYWORD_CARB = DeficitMacro.CARB.getKeyword();
    public static final String KEYWORD_PROTEIN = DeficitMacro.PROTEIN.getKeyword();
    public static final String KEYWORD_FAT = DeficitMacro.FAT.getKeyword();

    private final UserMapper userMapper;
    private final StatisticsMapper statisticsMapper;

    // GMS 인사이트 입력용 한글 키워드(오늘 기준). 내부적으로 resolveMacro()에 위임한다.
    public String resolve(Long userId) {
        DeficitMacro macro = resolveMacro(userId);
        return macro == null ? null : macro.getKeyword();
    }

    // 오늘(Asia/Seoul) 섭취 기준 — 콜드스타트(목표 미설정 또는 오늘 기록 없음)면 null.
    public DeficitMacro resolveMacro(Long userId) {
        User user = userMapper.findById(userId);
        if (!hasGoal(user)) {
            return null;
        }

        DailySummary today = statisticsMapper.findDailySummary(userId, LocalDate.now(SEOUL_ZONE));
        if (today == null) {
            return null;
        }

        return pickDeficitMacro(user, today.getCarbG(), today.getProteinG(), today.getFatG());
    }

    // 최근 7일(오늘 포함) 평균 섭취 기준 — 기록일 수로 나눈 평균과 비교한다(빈 날을 0으로 끼우지 않음,
    // WeeklyBalanceCalculator와 동일 규약). 이번 주 기록이 전혀 없으면(콜드스타트) null.
    public DeficitMacro resolveMacro7Day(Long userId) {
        User user = userMapper.findById(userId);
        if (!hasGoal(user)) {
            return null;
        }

        LocalDate today = LocalDate.now(SEOUL_ZONE);
        List<DailySummary> last7Days = statisticsMapper.findDailySummaries(
                userId, today.minusDays(WEEKLY_WINDOW_DAYS - 1), today);
        if (last7Days.isEmpty()) {
            return null;
        }

        double avgCarbG = average(last7Days, DailySummary::getCarbG);
        double avgProteinG = average(last7Days, DailySummary::getProteinG);
        double avgFatG = average(last7Days, DailySummary::getFatG);

        return pickDeficitMacro(user, avgCarbG, avgProteinG, avgFatG);
    }

    private DeficitMacro pickDeficitMacro(User user, double carbG, double proteinG, double fatG) {
        double goalCarbG = user.getTargetKcal() * user.getMacroCarbPct() / 100.0 / 4;
        double goalProteinG = user.getTargetKcal() * user.getMacroProteinPct() / 100.0 / 4;
        double goalFatG = user.getTargetKcal() * user.getMacroFatPct() / 100.0 / 9;

        double carbRatio = deficitRatio(goalCarbG, carbG);
        double proteinRatio = deficitRatio(goalProteinG, proteinG);
        double fatRatio = deficitRatio(goalFatG, fatG);

        // 동률·전부 충족 시 carb > protein > fat 순으로 결정적으로 고른다.
        if (carbRatio <= 0 && proteinRatio <= 0 && fatRatio <= 0) {
            return null;
        }
        if (carbRatio >= proteinRatio && carbRatio >= fatRatio) {
            return DeficitMacro.CARB;
        }
        if (proteinRatio >= fatRatio) {
            return DeficitMacro.PROTEIN;
        }
        return DeficitMacro.FAT;
    }

    private boolean hasGoal(User user) {
        return user != null
                && user.getTargetKcal() != null
                && user.getMacroCarbPct() != null
                && user.getMacroProteinPct() != null
                && user.getMacroFatPct() != null;
    }

    private double average(List<DailySummary> days, ToDoubleFunction<DailySummary> field) {
        return days.stream().mapToDouble(field).average().orElse(0);
    }

    // 목표 그램 대비 부족분의 상대 비율을 구한다(이미 초과했으면 0).
    private double deficitRatio(double goalG, double consumedG) {
        if (goalG <= 0) {
            return 0;
        }
        double deficit = Math.max(0, goalG - consumedG);
        return deficit / goalG;
    }
}

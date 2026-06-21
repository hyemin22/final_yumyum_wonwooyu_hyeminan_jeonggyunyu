package com.yumyum.backend.recommendation.support;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;

// 오늘(Asia/Seoul) 섭취 매크로와 목표 그램을 비교해 가장 부족한 매크로의 추천 키워드를 구한다.
// 목표 미설정 또는 오늘 기록이 없으면(콜드스타트) null을 반환한다.
// RecommendationService(키워드 매칭 필터)와 RecommendationKeywordService(GMS 인사이트 입력)가 공통으로 사용한다.
@Component
@RequiredArgsConstructor
public class DeficitKeywordResolver {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    public static final String KEYWORD_CARB = "탄수";
    public static final String KEYWORD_PROTEIN = "고단백";
    public static final String KEYWORD_FAT = "지방";

    private final UserMapper userMapper;
    private final StatisticsMapper statisticsMapper;

    public String resolve(Long userId) {
        User user = userMapper.findById(userId);
        if (user == null
                || user.getTargetKcal() == null
                || user.getMacroCarbPct() == null
                || user.getMacroProteinPct() == null
                || user.getMacroFatPct() == null) {
            return null;
        }

        DailySummary today = statisticsMapper.findDailySummary(userId, LocalDate.now(SEOUL_ZONE));
        if (today == null) {
            return null;
        }

        double goalCarbG = user.getTargetKcal() * user.getMacroCarbPct() / 100.0 / 4;
        double goalProteinG = user.getTargetKcal() * user.getMacroProteinPct() / 100.0 / 4;
        double goalFatG = user.getTargetKcal() * user.getMacroFatPct() / 100.0 / 9;

        double carbRatio = deficitRatio(goalCarbG, today.getCarbG());
        double proteinRatio = deficitRatio(goalProteinG, today.getProteinG());
        double fatRatio = deficitRatio(goalFatG, today.getFatG());

        // 동률·전부 충족 시 carb > protein > fat 순으로 결정적으로 고른다.
        if (carbRatio <= 0 && proteinRatio <= 0 && fatRatio <= 0) {
            return null;
        }
        if (carbRatio >= proteinRatio && carbRatio >= fatRatio) {
            return KEYWORD_CARB;
        }
        if (proteinRatio >= fatRatio) {
            return KEYWORD_PROTEIN;
        }
        return KEYWORD_FAT;
    }

    // 목표 그램 대비 부족분의 상대 비율을 구한다(이미 초과했으면 0).
    private double deficitRatio(double goalG, float consumedG) {
        if (goalG <= 0) {
            return 0;
        }
        double deficit = Math.max(0, goalG - consumedG);
        return deficit / goalG;
    }
}

package com.yumyum.backend.statistics.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import com.yumyum.backend.statistics.query.NutritionAggregate;
import com.yumyum.backend.statistics.support.BalanceScoreCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Transactional
public class SummaryAggregationService {

    private final StatisticsMapper statisticsMapper;
    private final UserMapper userMapper;
    private final BalanceScoreCalculator balanceScoreCalculator;

    // 변경된 날짜의 일간 통계를 원본 식사 데이터에서 다시 계산한다.
    public void recalculateForDate(Long userId, LocalDate date) {
        recalculateDailySummary(userId, date);
    }

    // 사용자 목표 변경 후 분석 완료 식사가 있는 모든 날짜의 통계를 다시 계산한다.
    // Recalculates every completed meal date when a user sets a complete goal for the first time.
    public void recalculateForUser(Long userId) {
        statisticsMapper.findDoneMealDates(userId)
                .forEach(date -> recalculateForDate(userId, date));
    }

    // 분석 완료 식사를 합산해 일간 통계를 갱신한다.
    private void recalculateDailySummary(Long userId, LocalDate date) {
        NutritionAggregate aggregate = statisticsMapper.aggregateDailyMeals(
                userId,
                date.atStartOfDay(),
                date.plusDays(1).atStartOfDay());

        if (aggregate == null || aggregate.getMealCount() == 0) {
            statisticsMapper.deleteDailySummary(userId, date);
            return;
        }

        User user = userMapper.findById(userId);

        DailySummary summary = new DailySummary();
        summary.setUserId(userId);
        summary.setDay(date);
        summary.setKcalTotal(aggregate.getKcalTotal());
        summary.setCarbG(aggregate.getCarbG());
        summary.setProteinG(aggregate.getProteinG());
        summary.setFatG(aggregate.getFatG());
        summary.setBalanceScore(
                balanceScoreCalculator.calculate(aggregate, user));

        statisticsMapper.upsertDailySummary(summary);
    }
}

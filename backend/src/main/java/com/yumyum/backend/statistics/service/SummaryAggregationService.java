package com.yumyum.backend.statistics.service;

import com.yumyum.backend.auth.domain.User;
import com.yumyum.backend.auth.mapper.UserMapper;
import com.yumyum.backend.statistics.domain.DailySummary;
import com.yumyum.backend.statistics.domain.MonthlySummary;
import com.yumyum.backend.statistics.domain.WeeklySummary;
import com.yumyum.backend.statistics.mapper.StatisticsMapper;
import com.yumyum.backend.statistics.query.NutritionAggregate;
import com.yumyum.backend.statistics.support.BalanceScoreCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;

@Service
@RequiredArgsConstructor
@Transactional
public class SummaryAggregationService {

    private final StatisticsMapper statisticsMapper;
    private final UserMapper userMapper;
    private final BalanceScoreCalculator balanceScoreCalculator;

    // 변경된 날짜와 그 날짜가 속한 주·월 통계를 원본 데이터에서 다시 계산한다.
    public void recalculateForDate(Long userId, LocalDate date) {
        recalculateDailySummary(userId, date);
        recalculateWeeklySummary(
                userId,
                date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
        recalculateMonthlySummary(userId, YearMonth.from(date));
    }

    // 사용자 목표 변경 후 분석 완료 식사가 있는 모든 날짜의 통계를 다시 계산한다.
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

    // 해당 주의 일간 통계를 합산하고 일간 점수 평균을 저장한다.
    private void recalculateWeeklySummary(
            Long userId,
            LocalDate weekStart) {
        WeeklySummary summary = statisticsMapper.aggregateWeeklySummary(
                userId, weekStart, weekStart.plusDays(7));

        if (summary == null) {
            statisticsMapper.deleteWeeklySummary(userId, weekStart);
            return;
        }

        summary.setUserId(userId);
        summary.setWeekStart(weekStart);
        statisticsMapper.upsertWeeklySummary(summary);
    }

    // 해당 월의 일간 통계를 합산하고 일간 점수 평균을 저장한다.
    private void recalculateMonthlySummary(
            Long userId,
            YearMonth yearMonth) {
        LocalDate monthStart = yearMonth.atDay(1);
        MonthlySummary summary = statisticsMapper.aggregateMonthlySummary(
                userId, monthStart, monthStart.plusMonths(1));

        if (summary == null) {
            statisticsMapper.deleteMonthlySummary(
                    userId,
                    yearMonth.getYear(),
                    yearMonth.getMonthValue());
            return;
        }

        summary.setUserId(userId);
        summary.setYear(yearMonth.getYear());
        summary.setMonth(yearMonth.getMonthValue());
        statisticsMapper.upsertMonthlySummary(summary);
    }
}
